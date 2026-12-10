package com.example.network

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.Log
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.CourtTier
import com.example.data.ECourtsOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "ECourtsWebViewBridge"
private const val PAGE_LOAD_TIMEOUT_MS = 30_000L
private const val JS_CALL_TIMEOUT_MS = 26_000L

enum class ECourtsPortalRoute(val tier: CourtTier, val url: String, val label: String) {
    DISTRICT_CAUSE_LIST(
        tier = CourtTier.DISTRICT_COURT,
        url = "https://services.ecourts.gov.in/ecourtindia_v6/?p=cause_list/",
        label = "District Cause List (?p=cause_list/)"
    ),
    DISTRICT_CASE_STATUS(
        tier = CourtTier.DISTRICT_COURT,
        url = "https://services.ecourts.gov.in/ecourtindia_v6/?p=casestatus/index",
        label = "District Case Status (?p=casestatus/index)"
    ),
    DISTRICT_CNR_HOME(
        tier = CourtTier.DISTRICT_COURT,
        url = "https://services.ecourts.gov.in/ecourtindia_v6/?p=home/index",
        label = "District CNR Search (?p=home/index)"
    ),
    HIGH_COURT_MAIN(
        tier = CourtTier.HIGH_COURT,
        url = "https://hcservices.ecourts.gov.in/hcservices/main.php",
        label = "High Court (hcservices/main.php)"
    ),
    SUPREME_COURT_MAIN(
        tier = CourtTier.SUPREME_COURT,
        url = "https://www.sci.gov.in/case-status-case-no/",
        label = "Supreme Court of India (sci.gov.in)"
    ),
    SUPREME_COURT_CAUSE_LIST(
        tier = CourtTier.SUPREME_COURT,
        url = "https://www.sci.gov.in/cause-list/",
        label = "Supreme Court Cause List (sci.gov.in/cause-list)"
    )
}

data class WebViewTokenMeta(
    val appToken: String = "",
    val tokenSource: String = "None",
    val tokenVersion: Int = 0,
    val cookieHeader: String = "",
    val activeRoute: ECourtsPortalRoute? = null,
    val serverTodayDisplay: String = "",
    val antiBotHeaders: Map<String, String> = emptyMap()
)

data class WebViewDropdownPayload(
    val options: List<ECourtsOption>,
    val meta: WebViewTokenMeta = WebViewTokenMeta(),
    val diagnostic: String = ""
) {
    val appToken: String get() = meta.appToken
    val cookieHeader: String get() = meta.cookieHeader
}

data class WebViewRawPayload(
    val rawText: String,
    val meta: WebViewTokenMeta = WebViewTokenMeta(),
    val viaNativeHandler: Boolean = false,
    val alertMessage: String? = null
) {
    val appToken: String get() = meta.appToken
    val cookieHeader: String get() = meta.cookieHeader
}

data class WebViewBinaryPayload(
    val bytes: ByteArray,
    val meta: WebViewTokenMeta = WebViewTokenMeta()
) {
    val appToken: String get() = meta.appToken
    val cookieHeader: String get() = meta.cookieHeader
}

/**
 * Unified, mutex-serialized headless Chromium WebView bridge for official eCourts India portals.
 *
 * Installs a live network-boundary XHR + fetch token interceptor on every loaded portal route so
 * every server-rotated `app_token` is captured immediately (eliminating stale token drift), aligns
 * the browser page to the active screen's official route, invokes native portal submission handlers
 * when available, and captures live CAPTCHA images from the exact same PHP session.
 */
class ECourtsWebViewBridge(private val appContext: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val bridgeMutex = Mutex()
    private val pendingCallbacks = ConcurrentHashMap<String, Continuation<String>>()

    private var webView: WebView? = null
    private var loadedRoute: ECourtsPortalRoute? = null
    private var pageReady: Boolean = false
    private var pageLoadContinuation: Continuation<Unit>? = null

    private inner class JsBridge {
        @JavascriptInterface
        fun onResult(requestId: String, payloadJson: String) {
            pendingCallbacks.remove(requestId)?.resume(payloadJson)
        }
    }

    fun currentRoute(): ECourtsPortalRoute? = loadedRoute

    suspend fun ensureRoute(route: ECourtsPortalRoute, forceReload: Boolean = false): WebViewTokenMeta =
        bridgeMutex.withLock {
            ensureRouteLoadedLocked(route, forceReload = forceReload)
            readTokenMetaLocked(route)
        }

    /**
     * Explicitly binds the confirmed State -> District -> Court Complex (`set_data`) into the live
     * `?p=casestatus/index` PHP session and waits for all triggered portal XHRs (and `app_token`
     * rotations) to reach complete quiescence before a CAPTCHA is fetched.
     */
    suspend fun bindDistrictCaseStatusSession(
        stateCode: String,
        distCode: String,
        complexRawCode: String,
        forceReload: Boolean = false,
        targetTabIds: List<String> = emptyList(),
        targetTabLabel: String = ""
    ): WebViewTokenMeta = bridgeMutex.withLock {
        val route = ECourtsPortalRoute.DISTRICT_CASE_STATUS
        ensureRouteLoadedLocked(route, forceReload = forceReload)

        val parts = complexRawCode.split("@")
        val complexOnly = parts.getOrElse(0) { complexRawCode }.trim()
        val estPart = parts.getOrElse(1) { "" }.trim()
        val estFlag = parts.getOrElse(2) { "" }.trim().uppercase()
        val estCode = if (estFlag == "N" || estPart.isBlank()) "null" else estPart

        val safeState = JSONObject.quote(stateCode)
        val safeDist = JSONObject.quote(distCode)
        val safeRawComplex = JSONObject.quote(complexRawCode)
        val safeComplexOnly = JSONObject.quote(complexOnly)
        val safeEstCode = JSONObject.quote(estCode)
        val tabIdsJson = JSONArray(targetTabIds).toString()
        val safeTabLabel = JSONObject.quote(targetTabLabel)

        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                function finish() {
                    if (done) return;
                    done = true;
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({
                        ok: true,
                        appToken: tInfo.token || '',
                        tokenSource: tInfo.source || 'None',
                        tokenVersion: tInfo.version || 0
                    }));
                }
                function ensureOpt(sel, val) {
                    if (!sel || !val) return;
                    for (var i = 0; i < sel.options.length; i++) {
                        if (sel.options[i].value == val) return;
                    }
                    var opt = document.createElement('option');
                    opt.value = val;
                    opt.text = val;
                    sel.appendChild(opt);
                }
                function activateTargetTabIfNeeded() {
                    try {
                        var ids = $tabIdsJson;
                        var label = ($safeTabLabel || '').toLowerCase().trim();
                        var chosen = null;
                        for (var i = 0; i < ids.length; i++) {
                            var el = document.getElementById(ids[i]);
                            if (el) { chosen = el; break; }
                        }
                        if (!chosen && label) {
                            var candidates = document.querySelectorAll('button, a, li');
                            for (var j = 0; j < candidates.length; j++) {
                                var c = candidates[j];
                                var txt = (c.textContent || c.innerText || '').replace(/\s+/g, ' ').trim().toLowerCase();
                                var isTab = c.getAttribute('data-bs-toggle') === 'tab' ||
                                    c.getAttribute('data-toggle') === 'tab' ||
                                    c.getAttribute('role') === 'tab' ||
                                    (c.id && c.id.toLowerCase().indexOf('tab') !== -1);
                                if (isTab && txt && (txt === label || txt.indexOf(label) !== -1)) {
                                    chosen = c;
                                    break;
                                }
                            }
                        }
                        if (chosen && !chosen.classList.contains('active')) {
                            chosen.click();
                        }
                    } catch (ignore) {}
                }
                function settleAndFinish() {
                    function afterFirstIdle() {
                        activateTargetTabIfNeeded();
                        setTimeout(function() {
                            if (typeof window.__ecourtsWaitIdle === 'function') {
                                window.__ecourtsWaitIdle(1800, finish);
                            } else {
                                finish();
                            }
                        }, 200);
                    }
                    if (typeof window.__ecourtsWaitIdle === 'function') {
                        window.__ecourtsWaitIdle(2600, afterFirstIdle);
                    } else {
                        setTimeout(afterFirstIdle, 400);
                    }
                }
                function postSetDataFallback() {
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                    var sp = new URLSearchParams();
                    sp.append('complex_code', $safeRawComplex);
                    sp.append('selected_state_code', $safeState);
                    sp.append('selected_dist_code', $safeDist);
                    sp.append('selected_est_code', $safeEstCode);
                    sp.append('state_code', $safeState);
                    sp.append('dist_code', $safeDist);
                    sp.append('court_complex_code', $safeComplexOnly);
                    sp.append('est_code', $safeEstCode);
                    sp.append('ajax_req', 'true');
                    if (tInfo.token) sp.append('app_token', tInfo.token);
                    fetch('?p=casestatus/set_data', {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: sp.toString()
                    }).then(function(r) { return r.text(); }).then(function(txt) {
                        if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                            var fresh = window.__ecourtsExtractToken(txt);
                            if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', '?p=casestatus/set_data');
                        }
                        settleAndFinish();
                    }).catch(function() {
                        settleAndFinish();
                    });
                }
                try {
                    var stateSel = document.getElementById('sess_state_code');
                    var distSel = document.getElementById('sess_dist_code');
                    var compSel = document.getElementById('court_complex_code');
                    var prevCount = (window.__ecourtsTotalRequests || 0);

                    if (stateSel && distSel && compSel) {
                        ensureOpt(stateSel, $safeState);
                        stateSel.value = $safeState;
                        ensureOpt(distSel, $safeDist);
                        distSel.value = $safeDist;
                        ensureOpt(compSel, $safeRawComplex);
                        compSel.value = $safeRawComplex;

                        try {
                            if (typeof set_data === 'function') {
                                set_data();
                            } else if (typeof get_est_code === 'function') {
                                get_est_code();
                            } else {
                                compSel.dispatchEvent(new Event('change', { bubbles: true }));
                            }
                        } catch (ignore) {
                            compSel.dispatchEvent(new Event('change', { bubbles: true }));
                        }

                        setTimeout(function() {
                            var estSel = document.getElementById('court_est_code');
                            if (estSel && estSel.options && estSel.options.length > 1) {
                                var targetEst = $safeEstCode;
                                if (targetEst && targetEst !== 'null') {
                                    ensureOpt(estSel, targetEst);
                                    estSel.value = targetEst;
                                    estSel.dispatchEvent(new Event('change', { bubbles: true }));
                                } else {
                                    for (var j = 0; j < estSel.options.length; j++) {
                                        var ev = (estSel.options[j].value || '').trim();
                                        if (ev && ev !== '0') {
                                            estSel.value = ev;
                                            estSel.dispatchEvent(new Event('change', { bubbles: true }));
                                            break;
                                        }
                                    }
                                }
                            }
                            var afterCount = (window.__ecourtsTotalRequests || 0);
                            if (afterCount === prevCount) {
                                postSetDataFallback();
                            } else {
                                settleAndFinish();
                            }
                        }, 450);
                    } else {
                        postSetDataFallback();
                    }
                } catch (e) {
                    postSetDataFallback();
                }
            })();
        """.trimIndent()

        val obj = runCatching { JSONObject(executeJs(js, timeoutMs = 14_000L)) }.getOrNull()
        CookieManager.getInstance().flush()
        if (obj != null) extractMetaFromJson(route, obj) else readTokenMetaLocked(route)
    }

    suspend fun waitForNetworkIdle(route: ECourtsPortalRoute, maxWaitMs: Long = 2200L): WebViewTokenMeta =
        bridgeMutex.withLock {
            ensureRouteLoadedLocked(route, forceReload = false)
            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    function done() {
                        var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({
                            ok: true,
                            appToken: tInfo.token || '',
                            tokenSource: tInfo.source || 'None',
                            tokenVersion: tInfo.version || 0
                        }));
                    }
                    if (typeof window.__ecourtsWaitIdle === 'function') {
                        window.__ecourtsWaitIdle($maxWaitMs, done);
                    } else {
                        done();
                    }
                })();
            """.trimIndent()
            val obj = runCatching { JSONObject(executeJs(js, timeoutMs = maxWaitMs + 3_000L)) }.getOrNull()
            if (obj != null) extractMetaFromJson(route, obj) else readTokenMetaLocked(route)
        }

    /**
     * Submits any of the 9 non-CNR District Case Status search modes natively through the official
     * `?p=casestatus/index` DOM form & portal JS handlers, capturing the exact XHR response off the
     * wire. Seamlessly falls back to token-verified same-origin `fetch()` if native invocation does
     * not fire an XHR.
     */
    suspend fun submitDistrictCaseStatusNative(
        stateCode: String,
        distCode: String,
        complexRawCode: String,
        endpoint: String,
        fallbackParams: Map<String, String>,
        tabMenuIds: List<String>,
        targetTabLabel: String,
        domFieldValues: Map<String, String>,
        radioSelectors: List<Pair<String, String>>,
        nativeFnNames: List<String>,
        submitButtonSelectors: List<String>,
        responseMatchSubstr: String,
        captchaCode: String,
        primaryQuery: String,
        yearValue: String,
        statusFlag: String
    ): WebViewRawPayload = bridgeMutex.withLock {
        val route = ECourtsPortalRoute.DISTRICT_CASE_STATUS
        val routeReloaded = ensureRouteLoadedLocked(route, forceReload = false)
        if (routeReloaded) {
            throw ECourtsSessionResetException(
                "eCourts Case Status page reloaded and generated a new CAPTCHA. Please enter the refreshed CAPTCHA and submit again."
            )
        }

        val safeState = JSONObject.quote(stateCode)
        val safeDist = JSONObject.quote(distCode)
        val safeRawComplex = JSONObject.quote(complexRawCode)
        val safeEndpoint = JSONObject.quote(endpoint)
        val safeMatch = JSONObject.quote(responseMatchSubstr)
        val safeTabLabel = JSONObject.quote(targetTabLabel)
        val safeCaptcha = JSONObject.quote(captchaCode.trim())
        val safePrimary = JSONObject.quote(primaryQuery.trim())
        val safeYear = JSONObject.quote(yearValue.trim())
        val safeStatusFlag = JSONObject.quote(statusFlag.trim())
        val fallbackParamsJson = JSONObject(fallbackParams).toString()
        val tabIdsJson = JSONArray(tabMenuIds).toString()
        val domValuesJson = JSONObject(domFieldValues).toString()
        val radioJson = JSONArray().apply {
            radioSelectors.forEach { (name, value) ->
                put(JSONObject().put("name", name).put("value", value))
            }
        }.toString()
        val nativeFnsJson = JSONArray(nativeFnNames).toString()
        val submitBtnsJson = JSONArray(submitButtonSelectors).toString()

        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                var origAlert = window.alert;
                function restoreAlert() {
                    try { window.alert = origAlert; } catch (ignore) {}
                }
                function finish(obj) {
                    if (done) return;
                    done = true;
                    restoreAlert();
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = tInfo.token || '';
                    obj.tokenSource = tInfo.source || 'None';
                    obj.tokenVersion = tInfo.version || 0;
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                }
                function ensureOpt(sel, val) {
                    if (!sel || !val) return;
                    for (var i = 0; i < sel.options.length; i++) {
                        if (sel.options[i].value == val) return;
                    }
                    var opt = document.createElement('option');
                    opt.value = val;
                    opt.text = val;
                    sel.appendChild(opt);
                }
                function findTargetPane() {
                    var ids = $tabIdsJson;
                    var label = ($safeTabLabel || '').toLowerCase().trim();
                    var tabEl = null;
                    for (var i = 0; i < ids.length; i++) {
                        var el = document.getElementById(ids[i]);
                        if (el) { tabEl = el; break; }
                    }
                    if (!tabEl && label) {
                        var tabs = document.querySelectorAll('button, a, li');
                        for (var j = 0; j < tabs.length; j++) {
                            var c = tabs[j];
                            var txt = (c.textContent || c.innerText || '').replace(/\s+/g, ' ').trim().toLowerCase();
                            var isTab = c.getAttribute('data-bs-toggle') === 'tab' ||
                                c.getAttribute('data-toggle') === 'tab' ||
                                c.getAttribute('role') === 'tab' ||
                                (c.id && c.id.toLowerCase().indexOf('tab') !== -1);
                            if (isTab && txt && (txt === label || txt.indexOf(label) !== -1)) {
                                tabEl = c;
                                break;
                            }
                        }
                    }
                    if (tabEl) {
                        var targetSel = tabEl.getAttribute('data-bs-target') ||
                            tabEl.getAttribute('data-target') ||
                            tabEl.getAttribute('href') || '';
                        if (targetSel && targetSel.indexOf('#') !== -1) {
                            var paneId = targetSel.substring(targetSel.indexOf('#') + 1).trim();
                            var pane = document.getElementById(paneId);
                            if (pane) return { tabEl: tabEl, pane: pane };
                        }
                        var aria = tabEl.getAttribute('aria-controls');
                        if (aria) {
                            var ariaPane = document.getElementById(aria);
                            if (ariaPane) return { tabEl: tabEl, pane: ariaPane };
                        }
                    }
                    var activePane = document.querySelector('.tab-pane.active.show, .tab-pane.active');
                    if (activePane) return { tabEl: tabEl, pane: activePane };
                    return { tabEl: tabEl, pane: document };
                }

                function harvestPaneParams(pane, baseObj) {
                    var merged = {};
                    Object.keys(baseObj).forEach(function(k) { merged[k] = baseObj[k]; });
                    if (pane && pane.querySelectorAll) {
                        var inputs = pane.querySelectorAll('input, select');
                        for (var i = 0; i < inputs.length; i++) {
                            var inp = inputs[i];
                            var nm = inp.name || inp.id || '';
                            if (!nm) continue;
                            if (inp.type === 'radio' || inp.type === 'checkbox') {
                                if (inp.checked && inp.value) merged[nm] = inp.value;
                            } else if (inp.type !== 'button' && inp.type !== 'submit' && inp.value) {
                                if (!merged[nm]) merged[nm] = inp.value;
                            }
                        }
                    }
                    return merged;
                }

                function fallbackFetch(pane) {
                    var merged = harvestPaneParams(pane, $fallbackParamsJson);
                    var sp = new URLSearchParams();
                    Object.keys(merged).forEach(function(k) { sp.append(k, merged[k]); });
                    sp.append('ajax_req', 'true');
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                    if (tInfo.token) sp.append('app_token', tInfo.token);
                    fetch($safeEndpoint, {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: sp.toString()
                    }).then(function(r) {
                        return r.text().then(function(txt) { return { status: r.status, txt: txt }; });
                    }).then(function(res) {
                        if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                            var fresh = window.__ecourtsExtractToken(res.txt);
                            if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', $safeEndpoint);
                        }
                        finish({ ok: true, rawText: res.txt || '', viaNative: false });
                    }).catch(function(err) {
                        finish({ ok: false, error: String(err) });
                    });
                }

                function clearStaleValidationModals() {
                    var ids = ['validateError', 'errMsg', 'error_msg', 'modal_err'];
                    for (var i = 0; i < ids.length; i++) {
                        var el = document.getElementById(ids[i]);
                        if (el) {
                            try {
                                el.style.display = 'none';
                                el.classList.remove('show');
                                el.innerHTML = '';
                            } catch (ignore) {}
                        }
                    }
                }

                function setFieldValue(el, val) {
                    if (!el) return;
                    el.value = val;
                    try {
                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                    } catch (ignore) {}
                    try {
                        if (window.jQuery) window.jQuery(el).val(val).trigger('input').trigger('change');
                    } catch (ignore) {}
                }

                function readVisibleValidationModal() {
                    var ids = ['validateError', 'errMsg', 'error_msg', 'modal_err'];
                    for (var i = 0; i < ids.length; i++) {
                        var el = document.getElementById(ids[i]);
                        if (el && el.offsetParent !== null) {
                            var txt = (el.textContent || el.innerText || '').replace(/\s+/g, ' ').trim();
                            if (txt.length > 3 && txt.length < 240) return txt;
                        }
                    }
                    return '';
                }

                try {
                    clearStaleValidationModals();
                    var stateSel = document.getElementById('sess_state_code');
                    var distSel = document.getElementById('sess_dist_code');
                    var compSel = document.getElementById('court_complex_code');
                    if (stateSel) { ensureOpt(stateSel, $safeState); stateSel.value = $safeState; }
                    if (distSel) { ensureOpt(distSel, $safeDist); distSel.value = $safeDist; }
                    if (compSel) { ensureOpt(compSel, $safeRawComplex); compSel.value = $safeRawComplex; }

                    var found = findTargetPane();
                    var pane = found.pane || document;
                    var tabEl = found.tabEl;
                    // Activate the tab pane visually WITHOUT firing tabEl.click() mid-submit
                    // (clicking tabs on eCourts v6 can trigger an async CAPTCHA/dropdown reload that invalidates the user's typed CAPTCHA)
                    if (pane && pane !== document && pane.classList && !pane.classList.contains('active')) {
                        try {
                            var allPanes = document.querySelectorAll('.tab-pane');
                            for (var tp = 0; tp < allPanes.length; tp++) {
                                allPanes[tp].classList.remove('active', 'show');
                            }
                            pane.classList.add('active', 'show');
                            if (tabEl && tabEl.classList) tabEl.classList.add('active');
                        } catch (ignore) {}
                    }

                    // 1. Populate explicit official DOM inputs & selects inside active pane first, then document
                    var fieldMap = $domValuesJson;
                    var populatedCount = 0;
                    Object.keys(fieldMap).forEach(function(key) {
                        var val = fieldMap[key];
                        var el = (pane !== document && pane.querySelector('#' + key + ', [name="' + key + '"]')) ||
                            document.getElementById(key) ||
                            document.querySelector('[name="' + key + '"]');
                        if (!el) return;
                        if (el.tagName && el.tagName.toLowerCase() === 'select') {
                            ensureOpt(el, val);
                            el.value = val;
                        } else {
                            setFieldValue(el, val);
                        }
                        populatedCount++;
                    });

                    // 2. Always discover & populate the active pane's real CAPTCHA input regardless of exact ID
                    var capVal = $safeCaptcha;
                    var paneInputs = pane.querySelectorAll ? pane.querySelectorAll('input') : [];
                    var filledCap = false;
                    for (var ci = 0; ci < paneInputs.length; ci++) {
                        var inp = paneInputs[ci];
                        if (inp.type === 'hidden' || inp.type === 'radio' || inp.type === 'checkbox' || inp.type === 'button' || inp.type === 'submit') continue;
                        var sig = ((inp.id || '') + ' ' + (inp.name || '') + ' ' + (inp.placeholder || '')).toLowerCase();
                        if (sig.indexOf('captcha') !== -1) {
                            setFieldValue(inp, capVal);
                            filledCap = true;
                        }
                    }
                    if (!filledCap) {
                        var anyCap = document.querySelector('input[id*="captcha"], input[name*="captcha"]');
                        if (anyCap) setFieldValue(anyCap, capVal);
                    }

                    // 3. Smart fallback fill for primary query & year inside active pane if exact ID differed
                    var pVal = $safePrimary;
                    var yVal = $safeYear;
                    for (var pi = 0; pi < paneInputs.length; pi++) {
                        var piEl = paneInputs[pi];
                        if (piEl.type === 'hidden' || piEl.type === 'radio' || piEl.type === 'checkbox' || piEl.type === 'button' || piEl.type === 'submit') continue;
                        var pSig = ((piEl.id || '') + ' ' + (piEl.name || '') + ' ' + (piEl.placeholder || '')).toLowerCase();
                        if (pSig.indexOf('captcha') !== -1) continue;
                        if (yVal && pSig.indexOf('year') !== -1 && !piEl.value) {
                            piEl.value = yVal;
                        } else if (pVal && !piEl.value && (
                            pSig.indexOf('name') !== -1 ||
                            pSig.indexOf('filing') !== -1 ||
                            pSig.indexOf('fir_no') !== -1 ||
                            pSig.indexOf('firno') !== -1 ||
                            pSig.indexOf('case_no') !== -1 ||
                            pSig.indexOf('caseno') !== -1 ||
                            pSig.indexOf('bar') !== -1 ||
                            pSig.indexOf('caveat') !== -1
                        )) {
                            piEl.value = pVal;
                        }
                    }

                    // 4. Apply radio selections (Pending / Disposed / Both, Advocate search type, etc.)
                    var radios = $radioJson;
                    var matchedRadio = false;
                    for (var r = 0; r < radios.length; r++) {
                        var rItem = radios[r];
                        var rValLower = (rItem.value || '').toLowerCase();
                        var rShort = rValLower ? rValLower.charAt(0) : '';
                        var candidates = pane.querySelectorAll ? pane.querySelectorAll('input[type="radio"]') : [];
                        for (var rc = 0; rc < candidates.length; rc++) {
                            var rad = candidates[rc];
                            var radVal = (rad.value || '').toLowerCase();
                            var radName = (rad.name || '').toLowerCase();
                            if ((radName === (rItem.name || '').toLowerCase() || rItem.name === 'f') &&
                                (radVal === rValLower || radVal === rShort)) {
                                rad.checked = true;
                                matchedRadio = true;
                            }
                        }
                    }
                    if (!matchedRadio && $safeStatusFlag) {
                        var sfLower = $safeStatusFlag.toLowerCase();
                        var sfChar = sfLower.charAt(0);
                        var allRadios = pane.querySelectorAll ? pane.querySelectorAll('input[type="radio"]') : [];
                        for (var ar = 0; ar < allRadios.length; ar++) {
                            var arVal = (allRadios[ar].value || '').toLowerCase();
                            if (arVal === sfLower || arVal === sfChar) {
                                allRadios[ar].checked = true;
                            }
                        }
                    }

                    // 5. Find explicit submit button/handler FIRST so we never accidentally click a Reset button
                    var chosenBtn = null;
                    var btnSelectors = $submitBtnsJson;
                    for (var b = 0; b < btnSelectors.length; b++) {
                        var candidate = (pane !== document && pane.querySelector && pane.querySelector(btnSelectors[b])) ||
                            document.querySelector(btnSelectors[b]);
                        if (candidate) { chosenBtn = candidate; break; }
                    }
                    if (!chosenBtn && pane !== document && pane.querySelector) {
                        chosenBtn = pane.querySelector('button[onclick*="submit"], input[type="button"][onclick*="submit"], button[type="submit"]');
                    }
                    var chosenFn = null;
                    var nativeFns = $nativeFnsJson;
                    for (var f = 0; f < nativeFns.length; f++) {
                        if (typeof window[nativeFns[f]] === 'function') {
                            chosenFn = window[nativeFns[f]];
                            break;
                        }
                    }

                    if ((chosenBtn || chosenFn) && Array.isArray(window.__ecourtsCaptureQueue)) {
                        var prevTotalReq = (window.__ecourtsTotalRequests || 0);
                        var fallbackTriggered = false;
                        function readRenderedResultsDom() {
                            var resultIds = ['dispTable', 'res_party', 'showList1', 'showList2', 'showList', 'res_case', 'res_filing', 'res_fir', 'res_adv', 'res_act', 'res_casetype', 'res_caveat', 'history_cnr'];
                            for (var ri = 0; ri < resultIds.length; ri++) {
                                var rEl = document.getElementById(resultIds[ri]);
                                if (rEl) {
                                    var rHtml = rEl.innerHTML || '';
                                    if (rHtml.length > 80 && (rHtml.toLowerCase().indexOf('viewhistory') !== -1 || rHtml.toLowerCase().indexOf('<tr') !== -1 || rHtml.toLowerCase().indexOf('case details') !== -1)) {
                                        return rHtml;
                                    }
                                }
                            }
                            return '';
                        }
                        function triggerFallbackIfNoNetwork() {
                            if (done || fallbackTriggered) return;
                            var modalMsg = readVisibleValidationModal();
                            if (modalMsg) {
                                finish({ ok: true, rawText: '', alertMessage: modalMsg, viaNative: true });
                                return;
                            }
                            var nowReq = (window.__ecourtsTotalRequests || 0);
                            if (nowReq > prevTotalReq) {
                                // A real XHR already left the browser; NEVER double-submit with a spent CAPTCHA!
                                // Wait longer for slow eCourts servers and inspect DOM/modal if needed.
                                fallbackTriggered = true;
                                setTimeout(function() {
                                    if (done) return;
                                    var lateModal = readVisibleValidationModal();
                                    if (lateModal) {
                                        finish({ ok: true, rawText: '', alertMessage: lateModal, viaNative: true });
                                        return;
                                    }
                                    var domHtml = readRenderedResultsDom();
                                    if (domHtml) {
                                        finish({ ok: true, rawText: domHtml, viaNative: true });
                                    } else {
                                        finish({ ok: false, error: 'eCourts server took too long to respond. Please refresh CAPTCHA and try again.' });
                                    }
                                }, 9000);
                                return;
                            }
                            fallbackTriggered = true;
                            fallbackFetch(pane);
                        }
                        var fallbackTimer = setTimeout(triggerFallbackIfNoNetwork, 3600);
                        window.alert = function(msg) {
                            clearTimeout(fallbackTimer);
                            var cleaned = String(msg || '').trim();
                            if (cleaned) {
                                // Defer briefly so xhr.load finishes delivering raw JSON & rotated app_token first
                                setTimeout(function() {
                                    if (!done) {
                                        finish({ ok: true, rawText: '', alertMessage: cleaned, viaNative: true });
                                    }
                                }, 90);
                            } else {
                                triggerFallbackIfNoNetwork();
                            }
                        };

                        // Clear stale capture listeners before registering this submission
                        window.__ecourtsCaptureQueue = [];
                        window.__ecourtsCaptureQueue.push({
                            matchAny: [$safeMatch, 'casestatus/submit', 'submit'],
                            excludeSubstr: ['securimage', 'fill', 'set_data', 'captcha'],
                            resolve: function(res) {
                                clearTimeout(fallbackTimer);
                                var txt = res.text || '';
                                var lower = txt.toLowerCase();
                                var hasRowsOrError = lower.indexOf('<tr') !== -1 ||
                                    lower.indexOf('viewhistory') !== -1 ||
                                    lower.indexOf('invalid') !== -1 ||
                                    lower.indexOf('errormsg') !== -1 ||
                                    lower.indexOf('case details') !== -1 ||
                                    lower.indexOf('record not found') !== -1 ||
                                    lower.indexOf('no record') !== -1;
                                if (hasRowsOrError) {
                                    finish({ ok: true, rawText: txt, viaNative: true });
                                } else {
                                    setTimeout(function() {
                                        var domHtml = readRenderedResultsDom();
                                        finish({ ok: true, rawText: domHtml || txt, viaNative: true });
                                    }, 450);
                                }
                            }
                        });

                        try {
                            if (chosenBtn) {
                                chosenBtn.click();
                            } else if (chosenFn) {
                                chosenFn();
                            }
                        } catch (invokeErr) {
                            clearTimeout(fallbackTimer);
                            fallbackFetch(pane);
                        }
                    } else {
                        fallbackFetch(pane);
                    }
                } catch (e) {
                    fallbackFetch(document);
                }
            })();
        """.trimIndent()

        val obj = JSONObject(executeJs(js))
        if (!obj.optBoolean("ok", false)) {
            throw IOException(obj.optString("error", "Case Status submission failed in browser session."))
        }
        CookieManager.getInstance().flush()
        WebViewRawPayload(
            rawText = obj.optString("rawText"),
            meta = extractMetaFromJson(route, obj),
            viaNativeHandler = obj.optBoolean("viaNative", false),
            alertMessage = obj.optString("alertMessage").takeIf { it.isNotBlank() }
        )
    }

    /**
     * Executes eCourts's verbatim `viewHistory(...)` onclick handler inside the live WebView session
     * so all 11 sections (including Hearing History & Interim/Final Orders PDF links) load with the
     * exact server-bound `app_token` and session cookies. Falls back cleanly to reading the rendered
     * DOM container or posting to `?p=home/viewHistory`.
     */
    suspend fun fetchDistrictCaseHistoryNative(
        rawOnClickJs: String?,
        stateCode: String,
        distCode: String,
        complexCode: String,
        courtCode: String,
        caseNo: String,
        cino: String,
        hideParty: String,
        searchFlag: String,
        searchBy: String
    ): WebViewRawPayload = bridgeMutex.withLock {
        val route = currentRoute()?.takeIf { it.tier == CourtTier.DISTRICT_COURT }
            ?: ECourtsPortalRoute.DISTRICT_CASE_STATUS
        ensureRouteLoadedLocked(route, forceReload = false)

        val safeRawJs = JSONObject.quote(rawOnClickJs?.trim().orEmpty())
        val safeState = JSONObject.quote(stateCode)
        val safeDist = JSONObject.quote(distCode)
        val safeComplex = JSONObject.quote(complexCode)
        val safeCourt = JSONObject.quote(courtCode)
        val safeCaseNo = JSONObject.quote(caseNo)
        val safeCino = JSONObject.quote(cino)
        val safeHideParty = JSONObject.quote(hideParty)
        val safeSearchFlag = JSONObject.quote(searchFlag)
        val safeSearchBy = JSONObject.quote(searchBy)

        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                function finish(obj) {
                    if (done) return;
                    done = true;
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = tInfo.token || '';
                    obj.tokenSource = tInfo.source || 'None';
                    obj.tokenVersion = tInfo.version || 0;
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                }

                function readRenderedHistoryDom() {
                    var ids = ['secondpage', 'CScaseNumber', 'CSpartyName', 'CSact', 'caseHistoryDiv', 'history_cnr', 'div_history'];
                    for (var i = 0; i < ids.length; i++) {
                        var el = document.getElementById(ids[i]);
                        if (el) {
                            var h = el.innerHTML || '';
                            if (h.length > 400 && (h.indexOf('Case Details') !== -1 || h.indexOf('CNR Number') !== -1 || h.indexOf('order_table') !== -1)) {
                                return h;
                            }
                        }
                    }
                    return '';
                }

                function fallbackFetch() {
                    var rendered = readRenderedHistoryDom();
                    if (rendered) {
                        finish({ ok: true, rawText: rendered, viaNative: true });
                        return;
                    }
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                    var sp = new URLSearchParams();
                    sp.append('court_code', $safeCourt);
                    sp.append('state_code', $safeState);
                    sp.append('dist_code', $safeDist);
                    sp.append('court_complex_code', $safeComplex);
                    sp.append('case_no', $safeCaseNo);
                    sp.append('cino', $safeCino);
                    sp.append('hideparty', $safeHideParty);
                    sp.append('search_flag', $safeSearchFlag);
                    sp.append('search_by', $safeSearchBy);
                    sp.append('ajax_req', 'true');
                    if (tInfo.token) sp.append('app_token', tInfo.token);
                    fetch('?p=home/viewHistory', {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: sp.toString()
                    }).then(function(r) { return r.text(); }).then(function(txt) {
                        if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                            var fresh = window.__ecourtsExtractToken(txt);
                            if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', '?p=home/viewHistory');
                        }
                        finish({ ok: true, rawText: txt || '', viaNative: false });
                    }).catch(function(err) {
                        finish({ ok: false, error: String(err) });
                    });
                }

                try {
                    var rawCall = $safeRawJs;
                    var canInvoke = (typeof window.viewHistory === 'function') && Array.isArray(window.__ecourtsCaptureQueue);
                    if (canInvoke) {
                        var fbTimer = setTimeout(fallbackFetch, 3800);
                        window.__ecourtsCaptureQueue.push({
                            matchAny: ['viewHistory', 'view_history', 'caseHistory'],
                            excludeSubstr: ['securimage', 'captcha'],
                            resolve: function(res) {
                                clearTimeout(fbTimer);
                                finish({ ok: true, rawText: res.text || '', viaNative: true });
                            }
                        });
                        try {
                            if (rawCall && rawCall.indexOf('viewHistory') !== -1) {
                                (new Function(rawCall))();
                            } else {
                                window.viewHistory($safeCaseNo, $safeCino, $safeCourt, $safeHideParty, $safeSearchFlag, $safeState, $safeDist, $safeComplex, $safeSearchBy);
                            }
                        } catch (invokeErr) {
                            clearTimeout(fbTimer);
                            fallbackFetch();
                        }
                    } else {
                        fallbackFetch();
                    }
                } catch (e) {
                    fallbackFetch();
                }
            })();
        """.trimIndent()

        val obj = JSONObject(executeJs(js))
        if (!obj.optBoolean("ok", false)) {
            throw IOException(obj.optString("error", "Case History lookup failed in browser session."))
        }
        CookieManager.getInstance().flush()
        WebViewRawPayload(
            rawText = obj.optString("rawText"),
            meta = extractMetaFromJson(route, obj),
            viaNativeHandler = obj.optBoolean("viaNative", false)
        )
    }

    suspend fun fetchStates(
        tier: CourtTier,
        routeOverride: ECourtsPortalRoute? = null,
        forceReload: Boolean = false
    ): WebViewDropdownPayload = bridgeMutex.withLock {
        val route = routeOverride ?: defaultStateRouteFor(tier)
        ensureRouteLoadedLocked(route, forceReload)
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                try {
                    var sel = document.getElementById('sess_state_code') || document.getElementById('state_code') || document.querySelector('select[name*="state"]');
                    var opts = [];
                    if (sel) {
                        for (var i = 0; i < sel.options.length; i++) {
                            var o = sel.options[i];
                            opts.push({ code: o.value || '', label: (o.textContent || o.innerText || '').trim(), disabled: !!o.disabled });
                        }
                    }
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({
                        ok: true,
                        options: opts,
                        appToken: tInfo.token || '',
                        tokenSource: tInfo.source || 'None',
                        tokenVersion: tInfo.version || 0,
                        html: sel ? sel.innerHTML : ''
                    }));
                } catch (e) {
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(e) }));
                }
            })();
        """.trimIndent()
        parseBridgeResponse(route, executeJs(js), includeHeaders = false)
    }

    suspend fun fetchDistricts(
        tier: CourtTier,
        stateCode: String,
        routeOverride: ECourtsPortalRoute? = null
    ): WebViewDropdownPayload = bridgeMutex.withLock {
        val route = routeOverride ?: activeDropdownRouteFor(tier)
        ensureRouteLoadedLocked(route, forceReload = false)
        val safeState = JSONObject.quote(stateCode)
        val js = if (tier == CourtTier.DISTRICT_COURT) {
            """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                var pollTimer = null;
                var deadlineTimer = null;
                function finish(obj) {
                    if (done) return;
                    done = true;
                    if (pollTimer) { clearInterval(pollTimer); pollTimer = null; }
                    if (deadlineTimer) { clearTimeout(deadlineTimer); deadlineTimer = null; }
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = obj.appToken || tInfo.token || '';
                    obj.tokenSource = tInfo.source || 'None';
                    obj.tokenVersion = tInfo.version || 0;
                    obj.antiBotHeaders = window.__ecourtsGetAntiBotHeaders ? window.__ecourtsGetAntiBotHeaders() : {};
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                }
                deadlineTimer = setTimeout(function() {
                    var optsNow = [];
                    try {
                        var s = document.getElementById('sess_dist_code') || document.getElementById('dist_code');
                        if (s) {
                            for (var i = 0; i < s.options.length; i++) {
                                var o = s.options[i];
                                optsNow.push({ code: o.value || '', label: (o.textContent || o.innerText || '').trim(), disabled: !!o.disabled });
                            }
                        }
                    } catch (ignore) {}
                    if (optsNow.length > 1) {
                        finish({ ok: true, options: optsNow });
                    } else {
                        finish({ ok: false, error: 'District list request timed out in browser session.' });
                    }
                }, 17000);
                try {
                    var stateSel = document.getElementById('sess_state_code') || document.getElementById('state_code');
                    var distSel = document.getElementById('sess_dist_code') || document.getElementById('dist_code');

                    function readDistOptions() {
                        var s = document.getElementById('sess_dist_code') || document.getElementById('dist_code');
                        if (!s) return [];
                        var arr = [];
                        for (var i = 0; i < s.options.length; i++) {
                            var o = s.options[i];
                            arr.push({ code: o.value || '', label: (o.textContent || o.innerText || '').trim(), disabled: !!o.disabled });
                        }
                        return arr;
                    }

                    function countValid(arr) {
                        var c = 0;
                        for (var i = 0; i < arr.length; i++) {
                            var v = (arr[i].code || '').trim();
                            var l = (arr[i].label || '').toLowerCase();
                            if (v && v !== '0' && l.indexOf('select') !== 0) c++;
                        }
                        return c;
                    }

                    function fallbackFetch() {
                        if (done) return;
                        var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                        var params = new URLSearchParams();
                        params.append('state_code', $safeState);
                        params.append('ajax_req', 'true');
                        if (tInfo.token) params.append('app_token', tInfo.token);
                        fetch('?p=casestatus/fillDistrict', {
                            method: 'POST',
                            credentials: 'include',
                            headers: {
                                'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                                'X-Requested-With': 'XMLHttpRequest'
                            },
                            body: params.toString()
                        }).then(function(r) { return r.text(); }).then(function(txt) {
                            if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                                var fresh = window.__ecourtsExtractToken(txt);
                                if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', '?p=casestatus/fillDistrict');
                            }
                            finish({ ok: true, rawText: txt });
                        }).catch(function(err) {
                            finish({ ok: false, error: 'Fetch failed: ' + String(err) });
                        });
                    }

                    function runTrigger() {
                        if (done) return;
                        if (stateSel && distSel) {
                            distSel.innerHTML = '<option value="0">Select District</option>';
                            stateSel.value = $safeState;
                            try {
                                if (typeof fillDistrict === 'function') {
                                    fillDistrict($safeState);
                                } else {
                                    stateSel.dispatchEvent(new Event('change', { bubbles: true }));
                                }
                            } catch (ignore) {
                                stateSel.dispatchEvent(new Event('change', { bubbles: true }));
                            }

                            var attempts = 0;
                            pollTimer = setInterval(function() {
                                if (done) { clearInterval(pollTimer); pollTimer = null; return; }
                                attempts++;
                                var opts = readDistOptions();
                                if (countValid(opts) > 0) {
                                    clearInterval(pollTimer);
                                    pollTimer = null;
                                    finish({ ok: true, options: opts });
                                } else if (attempts >= 14) {
                                    clearInterval(pollTimer);
                                    pollTimer = null;
                                    fallbackFetch();
                                }
                            }, 250);
                        } else {
                            fallbackFetch();
                        }
                    }

                    if (typeof window.__ecourtsWaitIdle === 'function') {
                        window.__ecourtsWaitIdle(900, runTrigger);
                    } else {
                        runTrigger();
                    }
                } catch (e) {
                    finish({ ok: false, error: String(e) });
                }
            })();
            """.trimIndent()
        } else {
            """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                var pollTimer = null;
                var deadlineTimer = null;
                var capturedBenchText = '';
                function finish(obj) {
                    if (done) return;
                    done = true;
                    if (pollTimer) { clearInterval(pollTimer); pollTimer = null; }
                    if (deadlineTimer) { clearTimeout(deadlineTimer); deadlineTimer = null; }
                    if (Array.isArray(window.__ecourtsCaptureQueue)) {
                        window.__ecourtsCaptureQueue = window.__ecourtsCaptureQueue.filter(function(item) {
                            return !item || item.ownerId !== reqId;
                        });
                    }
                    obj.appToken = obj.appToken || '';
                    obj.tokenSource = obj.tokenSource || 'None';
                    obj.tokenVersion = obj.tokenVersion || 0;
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                }

                function findBenchSelect() {
                    return document.getElementById('court_complex_code') ||
                        document.querySelector('select[name="court_complex_code"]') ||
                        document.getElementById('court_code') ||
                        document.querySelector('select[name="court_code"]') ||
                        document.getElementById('bench_code') ||
                        document.querySelector('select[name="bench_code"]');
                }

                function readBenchOptions() {
                    var s = findBenchSelect();
                    if (!s || !s.options) return [];
                    var arr = [];
                    for (var i = 0; i < s.options.length; i++) {
                        var o = s.options[i];
                        arr.push({ code: (o.value || '').trim(), label: (o.textContent || o.innerText || '').trim(), disabled: !!o.disabled });
                    }
                    return arr;
                }

                function countSelectableBenches(arr) {
                    var c = 0;
                    for (var i = 0; i < arr.length; i++) {
                        var v = (arr[i].code || '').trim();
                        var l = (arr[i].label || '').toLowerCase();
                        if (!arr[i].disabled && v && v !== '0' && l && l.indexOf('select') !== 0 && l.indexOf('---') !== 0) c++;
                    }
                    return c;
                }

                function hasBenchPayload(txt) {
                    if (!txt) return false;
                    var t = String(txt).trim();
                    return t.indexOf('~') !== -1 || t.toLowerCase().indexOf('<option') !== -1;
                }

                function postFillBenchFallback(withAjaxReq) {
                    var params = new URLSearchParams();
                    params.append('action_code', 'fillBench');
                    params.append('state_code', $safeState);
                    params.append('appFlag', 'web');
                    if (withAjaxReq) params.append('ajax_req', 'true');
                    return fetch('cases_qry/index_qry.php', {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: params.toString()
                    }).then(function(r) { return r.text(); });
                }

                function runFetchFallbacks() {
                    if (done) return;
                    var optsNow = readBenchOptions();
                    if (countSelectableBenches(optsNow) > 0) {
                        finish({ ok: true, options: optsNow });
                        return;
                    }
                    if (hasBenchPayload(capturedBenchText)) {
                        finish({ ok: true, rawText: capturedBenchText });
                        return;
                    }
                    postFillBenchFallback(true).then(function(txt) {
                        if (done) return;
                        if (hasBenchPayload(txt)) {
                            finish({ ok: true, rawText: txt });
                            return;
                        }
                        return postFillBenchFallback(false).then(function(txt2) {
                            if (done) return;
                            finish({ ok: true, rawText: txt2 || txt || '' });
                        });
                    }).catch(function(err) {
                        if (done) return;
                        if (hasBenchPayload(capturedBenchText)) {
                            finish({ ok: true, rawText: capturedBenchText });
                        } else {
                            finish({ ok: false, error: String(err) });
                        }
                    });
                }

                deadlineTimer = setTimeout(function() {
                    var optsNow = readBenchOptions();
                    if (countSelectableBenches(optsNow) > 0) {
                        finish({ ok: true, options: optsNow });
                    } else if (hasBenchPayload(capturedBenchText)) {
                        finish({ ok: true, rawText: capturedBenchText });
                    } else {
                        finish({ ok: false, error: 'High Court bench request timed out in browser session.' });
                    }
                }, 18500);

                try {
                    if (Array.isArray(window.__ecourtsCaptureQueue)) {
                        window.__ecourtsCaptureQueue.push({
                            ownerId: reqId,
                            matchAny: ['index_qry.php', 'fillbench'],
                            excludeSubstr: ['securimage', 'captcha'],
                            resolve: function(res) {
                                var txt = (res && res.text) ? String(res.text) : '';
                                if (hasBenchPayload(txt)) {
                                    capturedBenchText = txt;
                                    setTimeout(function() {
                                        if (done) return;
                                        var optsNow = readBenchOptions();
                                        if (countSelectableBenches(optsNow) > 0) {
                                            finish({ ok: true, options: optsNow });
                                        } else {
                                            finish({ ok: true, rawText: txt });
                                        }
                                    }, 120);
                                }
                            }
                        });
                    }

                    var stateSel = document.getElementById('sess_state_code') || document.querySelector('select[name="sess_state_code"]');
                    var benchSel = findBenchSelect();
                    if (stateSel && benchSel) {
                        var foundOpt = false;
                        for (var i = 0; i < stateSel.options.length; i++) {
                            if (String(stateSel.options[i].value || '').trim() === String($safeState)) {
                                foundOpt = true;
                                break;
                            }
                        }
                        if (!foundOpt) {
                            var o = document.createElement('option');
                            o.value = $safeState;
                            o.text = $safeState;
                            stateSel.appendChild(o);
                        }
                        stateSel.value = $safeState;
                        benchSel.innerHTML = '<option value="0">Select Bench</option>';

                        var reqBefore = (window.__ecourtsTotalRequests || 0);
                        try { stateSel.dispatchEvent(new Event('change', { bubbles: true })); } catch (ignore) {}

                        setTimeout(function() {
                            if (done) return;
                            if (countSelectableBenches(readBenchOptions()) > 0) {
                                finish({ ok: true, options: readBenchOptions() });
                                return;
                            }
                            if ((window.__ecourtsTotalRequests || 0) === reqBefore) {
                                try {
                                    if (typeof fillBench === 'function') fillBench();
                                    else if (window.jQuery) window.jQuery(stateSel).val($safeState).trigger('change');
                                } catch (ignore) {}
                            }
                        }, 180);

                        var attempts = 0;
                        pollTimer = setInterval(function() {
                            if (done) {
                                clearInterval(pollTimer);
                                pollTimer = null;
                                return;
                            }
                            attempts++;
                            var opts = readBenchOptions();
                            if (countSelectableBenches(opts) > 0) {
                                clearInterval(pollTimer);
                                pollTimer = null;
                                finish({ ok: true, options: opts });
                                return;
                            }
                            var activeReq = (window.__ecourtsActiveRequests || 0);
                            var maxAttempts = activeReq > 0 ? 22 : 12;
                            if (attempts >= maxAttempts) {
                                clearInterval(pollTimer);
                                pollTimer = null;
                                runFetchFallbacks();
                            }
                        }, 220);
                    } else {
                        runFetchFallbacks();
                    }
                } catch (e) {
                    runFetchFallbacks();
                }
            })();
            """.trimIndent()
        }
        parseBridgeResponse(route, executeJs(js), includeHeaders = false)
    }

    suspend fun fetchComplexes(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        routeOverride: ECourtsPortalRoute? = null
    ): WebViewDropdownPayload = bridgeMutex.withLock {
        val route = routeOverride ?: activeDropdownRouteFor(tier)
        ensureRouteLoadedLocked(route, forceReload = false)
        val safeState = JSONObject.quote(stateCode)
        val safeDist = JSONObject.quote(distCode)
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                var pollTimer = null;
                var deadlineTimer = null;
                function finish(obj) {
                    if (done) return;
                    done = true;
                    if (pollTimer) { clearInterval(pollTimer); pollTimer = null; }
                    if (deadlineTimer) { clearTimeout(deadlineTimer); deadlineTimer = null; }
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = obj.appToken || tInfo.token || '';
                    obj.tokenSource = tInfo.source || 'None';
                    obj.tokenVersion = tInfo.version || 0;
                    obj.antiBotHeaders = window.__ecourtsGetAntiBotHeaders ? window.__ecourtsGetAntiBotHeaders() : {};
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                }
                deadlineTimer = setTimeout(function() {
                    var optsNow = [];
                    try {
                        var s = document.getElementById('court_complex_code');
                        if (s) {
                            for (var i = 0; i < s.options.length; i++) {
                                var o = s.options[i];
                                optsNow.push({ code: o.value || '', label: (o.textContent || o.innerText || '').trim(), disabled: !!o.disabled });
                            }
                        }
                    } catch (ignore) {}
                    if (optsNow.length > 1) {
                        finish({ ok: true, options: optsNow });
                    } else {
                        finish({ ok: false, error: 'Court complex list request timed out in browser session.' });
                    }
                }, 17000);
                function ensureOpt(sel, val) {
                    if (!sel || !val) return;
                    for (var i = 0; i < sel.options.length; i++) {
                        if (sel.options[i].value == val) return;
                    }
                    var opt = document.createElement('option');
                    opt.value = val;
                    opt.text = val;
                    sel.appendChild(opt);
                }
                try {
                    var stateSel = document.getElementById('sess_state_code');
                    var distSel = document.getElementById('sess_dist_code');
                    var compSel = document.getElementById('court_complex_code');

                    function readCompOptions() {
                        var s = document.getElementById('court_complex_code');
                        if (!s) return [];
                        var arr = [];
                        for (var i = 0; i < s.options.length; i++) {
                            var o = s.options[i];
                            arr.push({ code: o.value || '', label: (o.textContent || o.innerText || '').trim(), disabled: !!o.disabled });
                        }
                        return arr;
                    }

                    function countValid(arr) {
                        var c = 0;
                        for (var i = 0; i < arr.length; i++) {
                            var v = (arr[i].code || '').trim();
                            var l = (arr[i].label || '').toLowerCase();
                            if (v && v !== '0' && l.indexOf('select') !== 0) c++;
                        }
                        return c;
                    }

                    function fallbackFetch() {
                        if (done) return;
                        var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                        var params = new URLSearchParams();
                        params.append('state_code', $safeState);
                        params.append('dist_code', $safeDist);
                        params.append('ajax_req', 'true');
                        if (tInfo.token) params.append('app_token', tInfo.token);
                        fetch('?p=casestatus/fillcomplex', {
                            method: 'POST',
                            credentials: 'include',
                            headers: {
                                'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                                'X-Requested-With': 'XMLHttpRequest'
                            },
                            body: params.toString()
                        }).then(function(r) { return r.text(); }).then(function(txt) {
                            if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                                var fresh = window.__ecourtsExtractToken(txt);
                                if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', '?p=casestatus/fillcomplex');
                            }
                            finish({ ok: true, rawText: txt });
                        }).catch(function(err) {
                            finish({ ok: false, error: 'Fetch failed: ' + String(err) });
                        });
                    }

                    function runTrigger() {
                        if (done) return;
                        if (stateSel && distSel && compSel) {
                            ensureOpt(stateSel, $safeState);
                            stateSel.value = $safeState;
                            ensureOpt(distSel, $safeDist);
                            distSel.value = $safeDist;
                            compSel.innerHTML = '<option value="0">Select Court Complex</option>';
                            try {
                                if (typeof fillCourtComplex === 'function') {
                                    fillCourtComplex($safeDist);
                                } else {
                                    distSel.dispatchEvent(new Event('change', { bubbles: true }));
                                }
                            } catch (ignore) {
                                distSel.dispatchEvent(new Event('change', { bubbles: true }));
                            }

                            var attempts = 0;
                            pollTimer = setInterval(function() {
                                if (done) { clearInterval(pollTimer); pollTimer = null; return; }
                                attempts++;
                                var opts = readCompOptions();
                                if (countValid(opts) > 0) {
                                    clearInterval(pollTimer);
                                    pollTimer = null;
                                    finish({ ok: true, options: opts });
                                } else if (attempts >= 14) {
                                    clearInterval(pollTimer);
                                    pollTimer = null;
                                    fallbackFetch();
                                }
                            }, 250);
                        } else {
                            fallbackFetch();
                        }
                    }

                    if (typeof window.__ecourtsWaitIdle === 'function') {
                        window.__ecourtsWaitIdle(900, runTrigger);
                    } else {
                        runTrigger();
                    }
                } catch (e) {
                    finish({ ok: false, error: String(e) });
                }
            })();
        """.trimIndent()
        parseBridgeResponse(route, executeJs(js), includeHeaders = false)
    }

    /**
     * Fetches the live Court / Judge roster on the official Cause List route (`?p=cause_list/`).
     * Drives the portal's own DOM complex change handler (`set_data` / `get_est_code`) so
     * establishment flags (`@N` / `@Y`) and server token rotations stay 100% authentic.
     */
    suspend fun fetchCauseListCourts(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        complexRawCode: String
    ): WebViewDropdownPayload = bridgeMutex.withLock {
        val route = if (tier == CourtTier.HIGH_COURT) {
            ECourtsPortalRoute.HIGH_COURT_MAIN
        } else {
            ECourtsPortalRoute.DISTRICT_CAUSE_LIST
        }
        ensureRouteLoadedLocked(route, forceReload = false)
        if (tier == CourtTier.HIGH_COURT) {
            return@withLock executeHighCourtAjaxLocked(
                params = mapOf(
                    "action_code" to "fillCauselist",
                    "state_code" to stateCode,
                    "court_code" to distCode
                ),
                includeHeaders = true
            )
        }

        val safeState = JSONObject.quote(stateCode)
        val safeDist = JSONObject.quote(distCode)
        val safeRawComplex = JSONObject.quote(complexRawCode)
        val parts = complexRawCode.split("@")
        val complexOnlyRaw = parts.getOrElse(0) { complexRawCode }.trim()
        val complexOnly = JSONObject.quote(complexOnlyRaw)
        val estCandidatesJson = JSONArray(
            ECourtsLiveClient.buildCauseListEstCodeCandidates(complexRawCode)
        ).toString()

        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                var pollTimer = null;
                var deadlineTimer = null;
                var capturedInvalidErrorText = '';
                function finish(obj) {
                    if (done) return;
                    done = true;
                    if (pollTimer) { clearInterval(pollTimer); pollTimer = null; }
                    if (deadlineTimer) { clearTimeout(deadlineTimer); deadlineTimer = null; }
                    if (typeof window.__ecourtsRemoveCaptureOwner === 'function') {
                        window.__ecourtsRemoveCaptureOwner(reqId);
                    }
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = obj.appToken || tInfo.token || '';
                    obj.tokenSource = tInfo.source || 'None';
                    obj.tokenVersion = tInfo.version || 0;
                    var di = document.getElementById('causelist_date') || document.querySelector('input[name="causelist_date"]');
                    obj.serverTodayDisplay = di ? ((di.getAttribute('value') || di.defaultValue || di.value || '').trim()) : '';
                    obj.antiBotHeaders = window.__ecourtsGetAntiBotHeaders ? window.__ecourtsGetAntiBotHeaders() : {};
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                }
                function ensureOpt(sel, val) {
                    if (!sel || !val) return;
                    for (var i = 0; i < sel.options.length; i++) {
                        if (sel.options[i].value == val) return;
                    }
                    var opt = document.createElement('option');
                    opt.value = val;
                    opt.text = val;
                    sel.appendChild(opt);
                }
                function selectMatchingComplexOption(sel, rawCode, complexPrefix) {
                    if (!sel) return rawCode;
                    for (var i = 0; i < sel.options.length; i++) {
                        if (sel.options[i].value === rawCode) {
                            sel.selectedIndex = i;
                            return sel.options[i].value;
                        }
                    }
                    if (complexPrefix) {
                        var prefixWithAt = complexPrefix + '@';
                        for (var j = 0; j < sel.options.length; j++) {
                            var v = sel.options[j].value || '';
                            if (v === complexPrefix || v.indexOf(prefixWithAt) === 0) {
                                sel.selectedIndex = j;
                                return v;
                            }
                        }
                    }
                    ensureOpt(sel, rawCode);
                    sel.value = rawCode;
                    return rawCode;
                }

                function findCourtSelect() {
                    var direct = document.getElementById('CL_court_no') ||
                        document.querySelector('select[name="CL_court_no"]') ||
                        document.getElementById('court_no') ||
                        document.querySelector('select[name="court_no"]') ||
                        document.getElementById('court_name') ||
                        document.querySelector('select[name="court_name"]');
                    if (direct) return direct;
                    var allSelects = document.querySelectorAll('select');
                    for (var i = 0; i < allSelects.length; i++) {
                        var s = allSelects[i];
                        var idName = ((s.id || '') + ' ' + (s.name || '')).toLowerCase();
                        if (idName.indexOf('state') !== -1 || idName.indexOf('dist') !== -1 ||
                            idName.indexOf('complex') !== -1 || idName.indexOf('est') !== -1) {
                            continue;
                        }
                        var firstText = (s.options && s.options.length > 0)
                            ? (s.options[0].textContent || s.options[0].innerText || '').toLowerCase()
                            : '';
                        if (idName.indexOf('court') !== -1 || firstText.indexOf('court') !== -1 || firstText.indexOf('judge') !== -1) {
                            return s;
                        }
                    }
                    return null;
                }

                function readCourtOptions() {
                    var s = findCourtSelect();
                    if (!s) return [];
                    var arr = [];
                    for (var i = 0; i < s.options.length; i++) {
                        var o = s.options[i];
                        arr.push({ code: o.value || '', label: (o.textContent || o.innerText || '').trim(), disabled: !!o.disabled });
                    }
                    return arr;
                }

                function countSelectable(arr) {
                    var c = 0;
                    for (var i = 0; i < arr.length; i++) {
                        var v = (arr[i].code || '').trim();
                        var l = (arr[i].label || '').toLowerCase();
                        if (!arr[i].disabled && v && v !== '0' && l.indexOf('select') !== 0 && l.indexOf('---') !== 0) c++;
                    }
                    return c;
                }

                deadlineTimer = setTimeout(function() {
                    var optsNow = readCourtOptions();
                    if (countSelectable(optsNow) > 0) {
                        finish({ ok: true, options: optsNow });
                    } else if (capturedInvalidErrorText) {
                        finish({ ok: true, rawText: capturedInvalidErrorText });
                    } else {
                        finish({ ok: false, error: 'Court/judge roster request timed out in browser session.' });
                    }
                }, 25000);

                function isSessionInvalidText(txt) {
                    var low = String(txt || '').toLowerCase();
                    return low.indexOf('invalid request') !== -1 || low.indexOf('session expired') !== -1;
                }

                function extractOptionHtmlFromPayload(txt) {
                    if (!txt) return '';
                    var raw = String(txt).trim();
                    var jsonStart = raw.indexOf('{');
                    if (jsonStart !== -1 && raw.lastIndexOf('}') > jsonStart) {
                        try {
                            var parsed = JSON.parse(raw.substring(jsonStart, raw.lastIndexOf('}') + 1));
                            if (parsed && typeof parsed === 'object') {
                                var keys = ['cause_list', 'court_list', 'data_list', 'con', 'html'];
                                for (var k = 0; k < keys.length; k++) {
                                    var val = parsed[keys[k]];
                                    if (typeof val === 'string' && val.toLowerCase().indexOf('<option') !== -1) {
                                        return val;
                                    }
                                }
                                var allKeys = Object.keys(parsed);
                                for (var m = 0; m < allKeys.length; m++) {
                                    var candidate = parsed[allKeys[m]];
                                    if (typeof candidate === 'string' && candidate.toLowerCase().indexOf('<option') !== -1) {
                                        return candidate;
                                    }
                                }
                            }
                        } catch (ignore) {}
                    }
                    return raw;
                }

                function hasSelectableOptionHtml(txt) {
                    var html = extractOptionHtmlFromPayload(txt);
                    if (!html) return false;
                    var lower = html.toLowerCase();
                    if (lower.indexOf('<option') === -1) return false;
                    var matches = html.match(/<option\b[^>]*>[\s\S]*?<\/option>/gi) || [];
                    for (var i = 0; i < matches.length; i++) {
                        var tag = matches[i];
                        if (/\bdisabled\b/i.test(tag)) continue;
                        var valMatch = tag.match(/value\s*=\s*["']([^"']*)["']/i);
                        var v = valMatch ? (valMatch[1] || '').trim() : '';
                        var label = tag.replace(/<[^>]+>/g, '').trim().toLowerCase();
                        if (v && v !== '0' && label.indexOf('select') !== 0 && label.indexOf('---') !== 0) {
                            return true;
                        }
                    }
                    return false;
                }

                function buildEstCandidatesWithDom() {
                    var list = [];
                    var seen = {};
                    function add(v) {
                        var s = (v === null || v === undefined) ? '' : String(v).trim();
                        if (!seen[s]) { seen[s] = true; list.push(s); }
                    }
                    var estSel = document.getElementById('court_est_code') || document.querySelector('select[name="court_est_code"]');
                    if (estSel) {
                        var curVal = (estSel.value || '').trim();
                        if (curVal && curVal !== '0') add(curVal);
                        if (estSel.options) {
                            for (var i = 0; i < estSel.options.length; i++) {
                                var ov = (estSel.options[i].value || '').trim();
                                if (ov && ov !== '0') { add(ov); break; }
                            }
                        }
                    }
                    var baseCandidates = $estCandidatesJson;
                    for (var k = 0; k < baseCandidates.length; k++) {
                        add(baseCandidates[k]);
                    }
                    return list.slice(0, 3);
                }

                function postDirectFetch(estVal, onDone, onErr) {
                    var settled = false;
                    var attemptTimer = null;
                    var controller = (typeof AbortController !== 'undefined') ? new AbortController() : null;
                    function finishSuccess(txt) {
                        if (settled) return;
                        settled = true;
                        if (attemptTimer) { clearTimeout(attemptTimer); attemptTimer = null; }
                        onDone(txt);
                    }
                    function finishFailure(err) {
                        if (settled) return;
                        settled = true;
                        if (attemptTimer) { clearTimeout(attemptTimer); attemptTimer = null; }
                        onErr(err);
                    }

                    // Always read the latest rotated app_token right before dispatching each attempt
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                    var sp = new URLSearchParams();
                    sp.append('state_code', $safeState);
                    sp.append('dist_code', $safeDist);
                    sp.append('court_complex_code', $complexOnly);
                    sp.append('est_code', estVal);
                    sp.append('search_act', '');
                    sp.append('ajax_req', 'true');
                    if (tInfo.token) sp.append('app_token', tInfo.token);

                    attemptTimer = setTimeout(function() {
                        try { if (controller) controller.abort(); } catch (ignore) {}
                        finishFailure(new Error('fillCauseList attempt timed out for est_code=' + estVal));
                    }, 5500);

                    var fetchOpts = {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'Accept': 'application/json, text/javascript, */*; q=0.01',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: sp.toString()
                    };
                    if (controller && controller.signal) {
                        fetchOpts.signal = controller.signal;
                    }

                    fetch('?p=cause_list/fillCauseList', fetchOpts)
                        .then(function(r) { return r.text(); })
                        .then(function(txt) { finishSuccess(txt || ''); })
                        .catch(function(err) { finishFailure(err); });
                }

                function doFetchSequence(candidates, idx, lastText) {
                    if (done) return;
                    // Re-check DOM in case a slightly delayed portal XHR already populated #CL_court_no
                    var domOpts = readCourtOptions();
                    if (countSelectable(domOpts) > 0) {
                        finish({ ok: true, options: domOpts });
                        return;
                    }
                    if (idx >= candidates.length) {
                        finish({ ok: true, rawText: lastText || capturedInvalidErrorText || '' });
                        return;
                    }
                    var estVal = candidates[idx];
                    postDirectFetch(estVal, function(txt) {
                        if (done) return;
                        var fresh = '';
                        if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                            fresh = window.__ecourtsExtractToken(txt) || '';
                            if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', '?p=cause_list/fillCauseList');
                        }
                        if (hasSelectableOptionHtml(txt)) {
                            finish({ ok: true, rawText: txt });
                            return;
                        }
                        if (isSessionInvalidText(txt) && !fresh) {
                            finish({ ok: true, rawText: txt });
                            return;
                        }
                        doFetchSequence(candidates, idx + 1, txt || lastText);
                    }, function(err) {
                        if (done) return;
                        if (idx + 1 < candidates.length) {
                            doFetchSequence(candidates, idx + 1, lastText);
                        } else {
                            finish({ ok: false, error: 'Fetch failed: ' + String(err) });
                        }
                    });
                }

                function startManualFetchAfterIdle(forceRefreshAntiBot) {
                    if (done) return;
                    var runFetch = function() {
                        if (done) return;
                        var domOpts = readCourtOptions();
                        if (countSelectable(domOpts) > 0) {
                            finish({ ok: true, options: domOpts });
                            return;
                        }
                        var prep = (typeof window.__ecourtsEnsureAntiBotHeaders === 'function')
                            ? window.__ecourtsEnsureAntiBotHeaders(!!forceRefreshAntiBot)
                            : Promise.resolve({});
                        prep.then(function() {
                            if (!done) {
                                doFetchSequence(buildEstCandidatesWithDom(), 0, capturedInvalidErrorText || '');
                            }
                        }).catch(function() {
                            if (!done) {
                                doFetchSequence(buildEstCandidatesWithDom(), 0, capturedInvalidErrorText || '');
                            }
                        });
                    };
                    if (typeof window.__ecourtsWaitIdle === 'function') {
                        window.__ecourtsWaitIdle(1400, runFetch);
                    } else {
                        runFetch();
                    }
                }

                function triggerComplexSelection() {
                    if (done) return;
                    try {
                        var stateSel = document.getElementById('sess_state_code');
                        var distSel = document.getElementById('sess_dist_code');
                        var compSel = document.getElementById('court_complex_code');
                        var courtSel = findCourtSelect();

                        if (stateSel && distSel && compSel && courtSel) {
                            ensureOpt(stateSel, $safeState);
                            stateSel.value = $safeState;
                            ensureOpt(distSel, $safeDist);
                            distSel.value = $safeDist;
                            var effectiveCompVal = selectMatchingComplexOption(compSel, $safeRawComplex, $complexOnly);
                            courtSel.innerHTML = '<option value="0">Select Court Name</option>';

                            var fillCauseListSeen = false;
                            var explicitFillCalled = false;
                            if (Array.isArray(window.__ecourtsCaptureQueue)) {
                                window.__ecourtsCaptureQueue.push({
                                    ownerId: reqId,
                                    matchAny: ['cause_list/fillcauselist', 'fillcauselist'],
                                    excludeSubstr: ['securimage', 'captcha'],
                                    resolve: function(res) {
                                        fillCauseListSeen = true;
                                        var txt = (res && res.text) ? String(res.text) : '';
                                        if (hasSelectableOptionHtml(txt)) {
                                            setTimeout(function() {
                                                if (done) return;
                                                var optsNow = readCourtOptions();
                                                if (countSelectable(optsNow) > 0) {
                                                    finish({ ok: true, options: optsNow });
                                                } else {
                                                    finish({ ok: true, rawText: txt });
                                                }
                                            }, 100);
                                        } else if (isSessionInvalidText(txt)) {
                                            capturedInvalidErrorText = txt;
                                        }
                                    }
                                });
                            }

                            // 1. Trigger the official DOM element's real onchange handler FIRST
                            var reqBefore = (window.__ecourtsTotalRequests || 0);
                            try {
                                compSel.dispatchEvent(new Event('change', { bubbles: true }));
                            } catch (ignore) {}

                            // 2. If native change did not start any portal XHR, invoke the portal handler explicitly
                            setTimeout(function() {
                                if (done || fillCauseListSeen) return;
                                if (countSelectable(readCourtOptions()) > 0) {
                                    finish({ ok: true, options: readCourtOptions() });
                                    return;
                                }
                                if ((window.__ecourtsTotalRequests || 0) === reqBefore) {
                                    try {
                                        if (typeof funFortabVisibility === 'function') {
                                            funFortabVisibility(effectiveCompVal);
                                        } else if (typeof get_est_code === 'function') {
                                            get_est_code(effectiveCompVal);
                                        } else if (window.jQuery) {
                                            window.jQuery(compSel).val(effectiveCompVal).trigger('change');
                                        }
                                    } catch (ignore) {}
                                }
                            }, 200);

                            var triggeredEst = false;
                            var attempts = 0;
                            pollTimer = setInterval(function() {
                                if (done) {
                                    clearInterval(pollTimer);
                                    pollTimer = null;
                                    return;
                                }
                                attempts++;
                                var opts = readCourtOptions();
                                if (countSelectable(opts) > 0) {
                                    clearInterval(pollTimer);
                                    pollTimer = null;
                                    finish({ ok: true, options: opts });
                                    return;
                                }
                                var activeReq = (window.__ecourtsActiveRequests || 0);
                                if (capturedInvalidErrorText && activeReq === 0 && attempts >= 3) {
                                    clearInterval(pollTimer);
                                    pollTimer = null;
                                    startManualFetchAfterIdle(true);
                                    return;
                                }
                                if (!triggeredEst && activeReq === 0 && attempts >= 3) {
                                    var estSel = document.getElementById('court_est_code') || document.querySelector('select[name="court_est_code"]');
                                    if (estSel && estSel.options && estSel.options.length > 1) {
                                        for (var j = 0; j < estSel.options.length; j++) {
                                            var ev = (estSel.options[j].value || '').trim();
                                            if (ev && ev !== '0') {
                                                triggeredEst = true;
                                                estSel.value = ev;
                                                try { estSel.dispatchEvent(new Event('change', { bubbles: true })); } catch (ignore) {}
                                                setTimeout(function() {
                                                    if (!done && !fillCauseListSeen && (window.__ecourtsActiveRequests || 0) === 0 && countSelectable(readCourtOptions()) === 0) {
                                                        try {
                                                            if (typeof fillCauseList === 'function') fillCauseList(ev);
                                                            else if (window.jQuery) window.jQuery(estSel).val(ev).trigger('change');
                                                        } catch (ignore) {}
                                                    }
                                                }, 220);
                                                break;
                                            }
                                        }
                                    } else if (!explicitFillCalled && !fillCauseListSeen && attempts >= 4 && typeof fillCauseList === 'function') {
                                        // Only invoke fillCauseList() once all in-flight set_data requests have settled!
                                        explicitFillCalled = true;
                                        try {
                                            var compParts = String(effectiveCompVal || '').split('@');
                                            var flag = (compParts.length > 2) ? compParts[2].toUpperCase() : '';
                                            fillCauseList(flag === 'N' ? 'null' : '');
                                        } catch (ignore) {}
                                    }
                                }
                                // Wait patiently while portal XHRs are active (up to 7s) so we never race rotating PHP app_token
                                var maxPollAttempts = activeReq > 0 ? 28 : 14;
                                if (attempts >= maxPollAttempts) {
                                    clearInterval(pollTimer);
                                    pollTimer = null;
                                    startManualFetchAfterIdle(false);
                                }
                            }, 250);
                        } else {
                            startManualFetchAfterIdle(false);
                        }
                    } catch (e) {
                        finish({ ok: false, error: String(e) });
                    }
                }

                // Wait for any in-flight fillDistrict / fillCourtComplex XHR to settle before touching #court_complex_code
                if (typeof window.__ecourtsWaitIdle === 'function') {
                    window.__ecourtsWaitIdle(1000, triggerComplexSelection);
                } else {
                    triggerComplexSelection();
                }
            })();
        """.trimIndent()
        parseBridgeResponse(route, executeJs(js, timeoutMs = 30_000L), includeHeaders = true)
    }

    /**
     * Submits the live District Cause List through the official `?p=cause_list/` portal DOM
     * (`submit_causelist('civ' | 'cri')`), intercepting the exact raw XHR response of
     * `?p=cause_list/submitCauseList` off the wire. Falls back seamlessly to verified same-origin
     * `fetch()` with the live XHR-intercepted `app_token` if the portal JS does not emit an XHR.
     */
    suspend fun submitDistrictCauseListNative(
        stateCode: String,
        distCode: String,
        complexRawCode: String,
        courtCode: String,
        courtLabel: String,
        displayDate: String,
        cicri: String,
        captchaCode: String,
        dateIso: String = "",
        selPrevDays: String = "0"
    ): WebViewRawPayload = bridgeMutex.withLock {
        val route = ECourtsPortalRoute.DISTRICT_CAUSE_LIST
        val routeReloaded = ensureRouteLoadedLocked(route, forceReload = false)
        if (routeReloaded) {
            throw ECourtsSessionResetException(
                "eCourts Cause List page reloaded and generated a new CAPTCHA. Please enter the refreshed CAPTCHA and submit again."
            )
        }
        val parts = complexRawCode.split("@")
        val complexOnly = parts.getOrElse(0) { complexRawCode }.trim()
        val estPart = parts.getOrElse(1) { "" }.trim()
        val estFlag = parts.getOrElse(2) { "" }.trim().uppercase()
        val estCode = if (estFlag == "N" || estPart.isBlank()) "null" else estPart

        val safeState = JSONObject.quote(stateCode)
        val safeDist = JSONObject.quote(distCode)
        val safeRawComplex = JSONObject.quote(complexRawCode)
        val safeComplexOnly = JSONObject.quote(complexOnly)
        val safeEstCode = JSONObject.quote(estCode)
        val safeCourtCode = JSONObject.quote(courtCode)
        val safeCourtLabel = JSONObject.quote(courtLabel)
        val safeDate = JSONObject.quote(displayDate)
        val safeDateIso = JSONObject.quote(dateIso.trim())
        val safeSelPrevDays = JSONObject.quote(if (selPrevDays.trim() == "1") "1" else "0")
        val safeCicri = JSONObject.quote(cicri)
        val safeCaptcha = JSONObject.quote(captchaCode.trim())

        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                var origAlert = window.alert;
                var capturedServerToday = '';
                function restoreAlert() {
                    try { window.alert = origAlert; } catch (ignore) {}
                }
                function finish(obj) {
                    if (done) return;
                    done = true;
                    restoreAlert();
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = tInfo.token || '';
                    obj.tokenSource = tInfo.source || 'None';
                    obj.tokenVersion = tInfo.version || 0;
                    obj.serverTodayDisplay = capturedServerToday || '';
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                }
                function clearStaleValidationModals() {
                    var ids = ['validateError', 'errMsg', 'error_msg', 'modal_err'];
                    for (var i = 0; i < ids.length; i++) {
                        var el = document.getElementById(ids[i]);
                        if (el) {
                            try {
                                el.style.display = 'none';
                                el.classList.remove('show');
                                var body = el.querySelector('.modal-body') || el;
                                if (body) body.textContent = '';
                            } catch (ignore) {}
                        }
                    }
                }
                function readVisibleValidationModal() {
                    var ids = ['validateError', 'errMsg', 'error_msg', 'modal_err'];
                    for (var i = 0; i < ids.length; i++) {
                        var el = document.getElementById(ids[i]);
                        if (el && el.offsetParent !== null) {
                            var txt = (el.textContent || el.innerText || '').replace(/\s+/g, ' ').trim();
                            if (txt.length > 3 && txt.length < 240) return txt;
                        }
                    }
                    return '';
                }
                function readRenderedCauseListDom() {
                    var ids = ['res_cause_list', 'showList', 'dispTable', 'cause_list_data', 'caseHistoryDiv'];
                    for (var ri = 0; ri < ids.length; ri++) {
                        var rEl = document.getElementById(ids[ri]);
                        if (rEl) {
                            var rHtml = rEl.innerHTML || '';
                            var rLower = rHtml.toLowerCase();
                            if (rHtml.length > 80 && (rLower.indexOf('<tr') !== -1 || rLower.indexOf('viewhistory') !== -1 || rLower.indexOf('record not found') !== -1)) {
                                return rHtml;
                            }
                        }
                    }
                    return '';
                }
                function ensureOpt(sel, val, label) {
                    if (!sel || !val) return;
                    for (var i = 0; i < sel.options.length; i++) {
                        if (sel.options[i].value == val) return;
                    }
                    var opt = document.createElement('option');
                    opt.value = val;
                    opt.text = label || val;
                    sel.appendChild(opt);
                }
                function pad2(n) { return n < 10 ? ('0' + n) : String(n); }
                function parseYmdFromIsoOrDisplay(isoStr, dispStr) {
                    var m = /^(\d{4})-(\d{1,2})-(\d{1,2})$/.exec((isoStr || '').trim());
                    if (m) return { y: parseInt(m[1], 10), m: parseInt(m[2], 10), d: parseInt(m[3], 10) };
                    var d = /^(\d{1,2})[-\/](\d{1,2})[-\/](\d{4})$/.exec((dispStr || '').trim());
                    if (d) return { y: parseInt(d[3], 10), m: parseInt(d[2], 10), d: parseInt(d[1], 10) };
                    return null;
                }
                function formatForPortalInput(ymd, dateInput, serverDefault) {
                    if (!ymd) return $safeDate;
                    var fmt = ((dateInput && (dateInput.getAttribute('data-date-format') || dateInput.getAttribute('placeholder'))) || '').toLowerCase();
                    if (fmt.indexOf('yyyy-mm-dd') !== -1 || /^\d{4}-\d{2}-\d{2}$/.test(serverDefault)) {
                        return ymd.y + '-' + pad2(ymd.m) + '-' + pad2(ymd.d);
                    }
                    if (fmt.indexOf('dd/mm/yyyy') !== -1 || /^\d{2}\/\d{2}\/\d{4}$/.test(serverDefault)) {
                        return pad2(ymd.d) + '/' + pad2(ymd.m) + '/' + ymd.y;
                    }
                    return pad2(ymd.d) + '-' + pad2(ymd.m) + '-' + ymd.y;
                }
                function computeEffectiveSelPrevDays(ymd, serverDefault, fallbackVal) {
                    var srv = parseYmdFromIsoOrDisplay('', serverDefault);
                    if (!srv && /^\d{4}-\d{2}-\d{2}$/.test(serverDefault)) {
                        srv = parseYmdFromIsoOrDisplay(serverDefault, '');
                    }
                    if (ymd && srv) {
                        var reqKey = ymd.y * 10000 + ymd.m * 100 + ymd.d;
                        var srvKey = srv.y * 10000 + srv.m * 100 + srv.d;
                        return reqKey < srvKey ? '1' : '0';
                    }
                    return fallbackVal || '0';
                }
                function isOneMonthValidationMsg(msg) {
                    var low = String(msg || '').toLowerCase();
                    return low.indexOf('1 month') !== -1 || low.indexOf('one month') !== -1 || low.indexOf('month allowed') !== -1;
                }

                var reqYmd = parseYmdFromIsoOrDisplay($safeDateIso, $safeDate);
                var effectiveDateStr = $safeDate;
                var effectiveSelPrevDays = $safeSelPrevDays;

                function fallbackFetch(overrideSelPrevDays) {
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                    var sp = new URLSearchParams();
                    sp.append('CL_court_no', $safeCourtCode);
                    sp.append('causelist_date', effectiveDateStr);
                    sp.append('cause_list_captcha_code', $safeCaptcha);
                    sp.append('court_name_txt', $safeCourtLabel);
                    sp.append('state_code', $safeState);
                    sp.append('dist_code', $safeDist);
                    sp.append('court_complex_code', $safeComplexOnly);
                    sp.append('est_code', $safeEstCode);
                    sp.append('cicri', $safeCicri);
                    sp.append('selprevdays', (overrideSelPrevDays !== undefined && overrideSelPrevDays !== null) ? String(overrideSelPrevDays) : effectiveSelPrevDays);
                    sp.append('ajax_req', 'true');
                    if (tInfo.token) sp.append('app_token', tInfo.token);
                    fetch('?p=cause_list/submitCauseList', {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: sp.toString()
                    }).then(function(r) { return r.text(); }).then(function(txt) {
                        if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                            var fresh = window.__ecourtsExtractToken(txt);
                            if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', '?p=cause_list/submitCauseList');
                        }
                        finish({ ok: true, rawText: txt, viaNative: false });
                    }).catch(function(err) {
                        finish({ ok: false, error: String(err) });
                    });
                }

                function setFieldValue(el, val) {
                    if (!el) return;
                    el.value = val;
                    try {
                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                    } catch (ignore) {}
                    try {
                        if (window.jQuery) window.jQuery(el).val(val).trigger('input').trigger('change');
                    } catch (ignore) {}
                }

                function setCauseListDateSafely(dateEl, formattedVal, ymd) {
                    if (!dateEl) return;
                    var existing = (dateEl.value || '').trim();
                    if (existing === formattedVal) {
                        // Already matches server-rendered value; avoid firing synthetic change events
                        // that can trigger buggy dd-mm-yyyy -> mm-dd-yyyy JS re-parsing.
                        return;
                    }
                    dateEl.value = formattedVal;
                    try {
                        if (ymd && window.jQuery && typeof window.jQuery(dateEl).datepicker === 'function') {
                            window.jQuery(dateEl).datepicker('setDate', new Date(ymd.y, ymd.m - 1, ymd.d));
                            // Re-assert exact formatted string in case datepicker locale differs
                            if ((dateEl.value || '').trim() !== formattedVal) {
                                dateEl.value = formattedVal;
                            }
                        }
                    } catch (ignore) {}
                    try {
                        dateEl.dispatchEvent(new Event('input', { bubbles: true }));
                    } catch (ignore) {}
                }

                try {
                    clearStaleValidationModals();

                    var stateSel = document.getElementById('sess_state_code');
                    var distSel = document.getElementById('sess_dist_code');
                    var compSel = document.getElementById('court_complex_code');
                    var courtSel = document.getElementById('CL_court_no') || document.querySelector('select[name="CL_court_no"]');
                    var dateInput = document.getElementById('causelist_date') || document.querySelector('input[name="causelist_date"]');
                    var capInput = document.getElementById('cause_list_captcha_code') || document.querySelector('input[name="cause_list_captcha_code"]');

                    if (dateInput) {
                        capturedServerToday = (dateInput.getAttribute('value') || dateInput.defaultValue || '').trim();
                        effectiveDateStr = formatForPortalInput(reqYmd, dateInput, capturedServerToday);
                        effectiveSelPrevDays = computeEffectiveSelPrevDays(reqYmd, capturedServerToday, $safeSelPrevDays);
                    }

                    // Sync selprevdays DOM input(s) if present on the portal form
                    var prevEls = document.querySelectorAll('#selprevdays, input[name="selprevdays"]');
                    for (var pi = 0; pi < prevEls.length; pi++) {
                        var pe = prevEls[pi];
                        try {
                            if (pe.type === 'radio') {
                                pe.checked = (String(pe.value) === String(effectiveSelPrevDays));
                            } else if (pe.type === 'checkbox') {
                                pe.checked = (String(effectiveSelPrevDays) === '1');
                            } else {
                                pe.value = effectiveSelPrevDays;
                            }
                        } catch (ignore) {}
                    }

                    if (stateSel) { ensureOpt(stateSel, $safeState); stateSel.value = $safeState; }
                    if (distSel) { ensureOpt(distSel, $safeDist); distSel.value = $safeDist; }
                    if (compSel) { ensureOpt(compSel, $safeRawComplex); compSel.value = $safeRawComplex; }
                    if (courtSel) { ensureOpt(courtSel, $safeCourtCode, $safeCourtLabel); courtSel.value = $safeCourtCode; }
                    if (dateInput) { setCauseListDateSafely(dateInput, effectiveDateStr, reqYmd); }
                    if (capInput) { setFieldValue(capInput, $safeCaptcha); }

                    var canInvokeNative = (typeof submit_causelist === 'function') || (typeof submitCauseList === 'function');
                    if (canInvokeNative && Array.isArray(window.__ecourtsCaptureQueue)) {
                        var prevTotalReq = (window.__ecourtsTotalRequests || 0);
                        var fallbackTriggered = false;
                        function bypassClientMonthAlertOrFinish(msg) {
                            var nowReq = (window.__ecourtsTotalRequests || 0);
                            if (isOneMonthValidationMsg(msg) && nowReq <= prevTotalReq && !fallbackTriggered) {
                                // Pure client-side JS date-picker validation misfire (no XHR sent, CAPTCHA still unspent).
                                // Clear stale modal and submit directly to official ?p=cause_list/submitCauseList!
                                fallbackTriggered = true;
                                clearStaleValidationModals();
                                restoreAlert();
                                fallbackFetch(effectiveSelPrevDays);
                                return;
                            }
                            finish({ ok: true, rawText: '', alertMessage: msg, viaNative: true });
                        }
                        function handleCauseListTimeout() {
                            if (done || fallbackTriggered) return;
                            var modalMsg = readVisibleValidationModal();
                            if (modalMsg) {
                                bypassClientMonthAlertOrFinish(modalMsg);
                                return;
                            }
                            var nowReq = (window.__ecourtsTotalRequests || 0);
                            if (nowReq > prevTotalReq) {
                                // Native Cause List request is already in flight — NEVER double-submit with a spent CAPTCHA!
                                fallbackTriggered = true;
                                setTimeout(function() {
                                    if (done) return;
                                    var lateModal = readVisibleValidationModal();
                                    if (lateModal) {
                                        finish({ ok: true, rawText: '', alertMessage: lateModal, viaNative: true });
                                        return;
                                    }
                                    var domHtml = readRenderedCauseListDom();
                                    if (domHtml) {
                                        finish({ ok: true, rawText: domHtml, viaNative: true });
                                    } else {
                                        finish({ ok: false, error: 'eCourts Cause List server took too long to respond. Please refresh CAPTCHA and try again.' });
                                    }
                                }, 9000);
                                return;
                            }
                            fallbackTriggered = true;
                            fallbackFetch(effectiveSelPrevDays);
                        }

                        var fallbackTimer = setTimeout(handleCauseListTimeout, 3600);
                        window.alert = function(msg) {
                            clearTimeout(fallbackTimer);
                            var cleaned = String(msg || '').trim();
                            if (cleaned) {
                                setTimeout(function() {
                                    if (!done) {
                                        bypassClientMonthAlertOrFinish(cleaned);
                                    }
                                }, 90);
                            } else {
                                handleCauseListTimeout();
                            }
                        };

                        window.__ecourtsCaptureQueue = [];
                        window.__ecourtsCaptureQueue.push({
                            matchAny: ['submitCauseList', 'cause_list/submit'],
                            excludeSubstr: ['securimage', 'captcha', 'fill'],
                            resolve: function(res) {
                                clearTimeout(fallbackTimer);
                                finish({ ok: true, rawText: res.text || '', viaNative: true });
                            }
                        });

                        try {
                            if (typeof submit_causelist === 'function') {
                                submit_causelist($safeCicri);
                            } else {
                                submitCauseList($safeCicri);
                            }
                        } catch (invokeErr) {
                            clearTimeout(fallbackTimer);
                            fallbackFetch(effectiveSelPrevDays);
                        }
                    } else {
                        fallbackFetch(effectiveSelPrevDays);
                    }
                } catch (e) {
                    fallbackFetch(effectiveSelPrevDays);
                }
            })();
        """.trimIndent()

        val obj = JSONObject(executeJs(js))
        if (!obj.optBoolean("ok", false)) {
            throw IOException(obj.optString("error", "Cause List submission failed in browser session."))
        }
        CookieManager.getInstance().flush()
        WebViewRawPayload(
            rawText = obj.optString("rawText"),
            meta = extractMetaFromJson(route, obj),
            viaNativeHandler = obj.optBoolean("viaNative", false),
            alertMessage = obj.optString("alertMessage").takeIf { it.isNotBlank() }
        )
    }

    /**
     * Submits a 16-character District CNR lookup natively on the official `?p=home/index` route,
     * intercepting the exact raw XHR response (`searchByCNR` / `search_cnr`) off the wire.
     */
    suspend fun submitDistrictCnrNative(
        cino: String,
        captchaCode: String
    ): WebViewRawPayload = bridgeMutex.withLock {
        val route = ECourtsPortalRoute.DISTRICT_CNR_HOME
        val routeReloaded = ensureRouteLoadedLocked(route, forceReload = false)
        if (routeReloaded) {
            throw ECourtsSessionResetException(
                "CNR session reloaded on eCourts (?p=home/index). Please enter the refreshed CAPTCHA and submit again."
            )
        }
        val safeCino = JSONObject.quote(cino.trim().uppercase())
        val safeCaptcha = JSONObject.quote(captchaCode.trim())

        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                var origAlert = window.alert;
                function restoreAlert() {
                    try { window.alert = origAlert; } catch (ignore) {}
                }
                function finish(obj) {
                    if (done) return;
                    done = true;
                    restoreAlert();
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = tInfo.token || '';
                    obj.tokenSource = tInfo.source || 'None';
                    obj.tokenVersion = tInfo.version || 0;
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                }
                function clearStaleValidationModals() {
                    var ids = ['validateError', 'errMsg', 'error_msg', 'modal_err'];
                    for (var i = 0; i < ids.length; i++) {
                        var el = document.getElementById(ids[i]);
                        if (el) {
                            try {
                                el.style.display = 'none';
                                el.classList.remove('show');
                                var body = el.querySelector('.modal-body') || el;
                                if (body) body.textContent = '';
                            } catch (ignore) {}
                        }
                    }
                }
                function readVisibleValidationModal() {
                    var ids = ['validateError', 'errMsg', 'error_msg', 'modal_err'];
                    for (var i = 0; i < ids.length; i++) {
                        var el = document.getElementById(ids[i]);
                        if (el && el.offsetParent !== null) {
                            var txt = (el.textContent || el.innerText || '').replace(/\s+/g, ' ').trim();
                            if (txt.length > 3 && txt.length < 240) return txt;
                        }
                    }
                    return '';
                }
                function readRenderedCnrDom() {
                    var resultIds = ['history_cnr', 'cnr_res', 'res_cnr', 'cnrResults', 'caseHistoryDiv', 'showList'];
                    for (var ri = 0; ri < resultIds.length; ri++) {
                        var rEl = document.getElementById(resultIds[ri]);
                        if (rEl) {
                            var rHtml = rEl.innerHTML || '';
                            var rLower = rHtml.toLowerCase();
                            if (rHtml.length > 100 && (rLower.indexOf('case details') !== -1 || rLower.indexOf('petitioner') !== -1 || rLower.indexOf('<table') !== -1)) {
                                return rHtml;
                            }
                        }
                    }
                    return '';
                }
                function setInputValue(el, val) {
                    if (!el) return;
                    try {
                        el.value = val;
                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));
                        if (window.jQuery) {
                            window.jQuery(el).val(val).trigger('input').trigger('change');
                        }
                    } catch (ignore) {
                        try { el.value = val; } catch (ignore2) {}
                    }
                }
                function fallbackFetch() {
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                    var sp = new URLSearchParams();
                    var cinoEl = document.getElementById('cino') || document.querySelector('input[name="cino"]');
                    var cnrForm = cinoEl ? cinoEl.closest('form') : null;
                    if (cnrForm) {
                        var hiddenInputs = cnrForm.querySelectorAll('input[type="hidden"]');
                        for (var hi = 0; hi < hiddenInputs.length; hi++) {
                            var hName = hiddenInputs[hi].name || hiddenInputs[hi].id || '';
                            var hVal = hiddenInputs[hi].value || '';
                            if (hName && hVal && hName !== 'app_token' && hName !== 'cino' && hName !== 'fcaptcha_code') {
                                sp.append(hName, hVal);
                            }
                        }
                    }
                    sp.append('cino', $safeCino);
                    sp.append('fcaptcha_code', $safeCaptcha);
                    sp.append('ajax_req', 'true');
                    if (tInfo.token) sp.append('app_token', tInfo.token);
                    fetch('?p=cnr_status/searchByCNR', {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: sp.toString()
                    }).then(function(r) { return r.text(); }).then(function(txt) {
                        if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                            var fresh = window.__ecourtsExtractToken(txt);
                            if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', '?p=cnr_status/searchByCNR');
                        }
                        finish({ ok: true, rawText: txt, viaNative: false });
                    }).catch(function(err) {
                        finish({ ok: false, error: String(err) });
                    });
                }

                try {
                    clearStaleValidationModals();

                    var cinoInput = document.getElementById('cino') || document.querySelector('input[name="cino"]');
                    var cnrForm = cinoInput ? cinoInput.closest('form') : null;
                    var capInput = (cnrForm && (cnrForm.querySelector('#fcaptcha_code, input[name="fcaptcha_code"], input[id*="captcha"], input[name*="captcha"]'))) ||
                        document.getElementById('fcaptcha_code') ||
                        document.querySelector('input[name="fcaptcha_code"]');
                    var searchBtn = (cnrForm && cnrForm.querySelector('#searchbtn, button[onclick*="searchByCNR"], button[onclick*="funSearchCNR"]')) ||
                        document.getElementById('searchbtn');

                    setInputValue(cinoInput, $safeCino);
                    setInputValue(capInput, $safeCaptcha);
                    // Populate any other visible captcha text input inside the CNR form so native handlers never read an empty duplicate field
                    if (cnrForm) {
                        var formCaps = cnrForm.querySelectorAll('input[id*="captcha"], input[name*="captcha"]');
                        for (var fc = 0; fc < formCaps.length; fc++) {
                            var fEl = formCaps[fc];
                            if (fEl.type !== 'hidden' && fEl.type !== 'button' && fEl.type !== 'submit') {
                                setInputValue(fEl, $safeCaptcha);
                            }
                        }
                    }

                    var canInvokeNative = (cinoInput && capInput && (searchBtn || typeof searchByCNR === 'function' || typeof funSearchCNR === 'function'));
                    if (canInvokeNative && Array.isArray(window.__ecourtsCaptureQueue)) {
                        var prevTotalReq = (window.__ecourtsTotalRequests || 0);
                        var fallbackTriggered = false;
                        function handleCnrTimeout() {
                            if (done || fallbackTriggered) return;
                            var modalMsg = readVisibleValidationModal();
                            if (modalMsg) {
                                finish({ ok: true, rawText: '', alertMessage: modalMsg, viaNative: true });
                                return;
                            }
                            var nowReq = (window.__ecourtsTotalRequests || 0);
                            if (nowReq > prevTotalReq) {
                                // Native CNR request is already in flight — do NOT double-submit with a spent CAPTCHA!
                                fallbackTriggered = true;
                                setTimeout(function() {
                                    if (done) return;
                                    var lateModal = readVisibleValidationModal();
                                    if (lateModal) {
                                        finish({ ok: true, rawText: '', alertMessage: lateModal, viaNative: true });
                                        return;
                                    }
                                    var domHtml = readRenderedCnrDom();
                                    if (domHtml) {
                                        finish({ ok: true, rawText: domHtml, viaNative: true });
                                    } else {
                                        finish({ ok: false, error: 'eCourts CNR server took too long to respond. Please refresh CAPTCHA and try again.' });
                                    }
                                }, 9000);
                                return;
                            }
                            fallbackTriggered = true;
                            fallbackFetch();
                        }
                        var fallbackTimer = setTimeout(handleCnrTimeout, 3600);
                        window.alert = function(msg) {
                            clearTimeout(fallbackTimer);
                            var cleaned = String(msg || '').trim();
                            if (cleaned) {
                                // Defer 90ms so xhr.load can deliver the raw JSON (with rotated app_token) first when available
                                setTimeout(function() {
                                    if (!done) {
                                        finish({ ok: true, rawText: '', alertMessage: cleaned, viaNative: true });
                                    }
                                }, 90);
                            } else {
                                handleCnrTimeout();
                            }
                        };

                        window.__ecourtsCaptureQueue = [];
                        window.__ecourtsCaptureQueue.push({
                            matchAny: ['searchByCNR', 'search_cnr', 'cnr_status'],
                            excludeSubstr: ['securimage', 'captcha'],
                            resolve: function(res) {
                                clearTimeout(fallbackTimer);
                                var txt = res.text || '';
                                var lower = txt.toLowerCase();
                                var hasMeaningfulOrErr = lower.indexOf('case details') !== -1 ||
                                    lower.indexOf('casetype_list') !== -1 ||
                                    lower.indexOf('case_data') !== -1 ||
                                    lower.indexOf('errormsg') !== -1 ||
                                    lower.indexOf('invalid') !== -1 ||
                                    lower.indexOf('does not exist') !== -1;
                                if (hasMeaningfulOrErr) {
                                    finish({ ok: true, rawText: txt, viaNative: true });
                                } else {
                                    setTimeout(function() {
                                        var domHtml = readRenderedCnrDom();
                                        finish({ ok: true, rawText: domHtml || txt, viaNative: true });
                                    }, 450);
                                }
                            }
                        });

                        try {
                            if (searchBtn) {
                                searchBtn.click();
                            } else if (typeof searchByCNR === 'function') {
                                searchByCNR();
                            } else {
                                funSearchCNR();
                            }
                        } catch (invokeErr) {
                            clearTimeout(fallbackTimer);
                            fallbackFetch();
                        }
                    } else {
                        fallbackFetch();
                    }
                } catch (e) {
                    fallbackFetch();
                }
            })();
        """.trimIndent()

        val obj = JSONObject(executeJs(js))
        if (!obj.optBoolean("ok", false)) {
            throw IOException(obj.optString("error", "CNR lookup failed in browser session."))
        }
        CookieManager.getInstance().flush()
        WebViewRawPayload(
            rawText = obj.optString("rawText"),
            meta = extractMetaFromJson(route, obj),
            viaNativeHandler = obj.optBoolean("viaNative", false),
            alertMessage = obj.optString("alertMessage").takeIf { it.isNotBlank() }
        )
    }

    enum class CaseStatusDropdownType {
        CASE_TYPE,
        POLICE_STATION,
        ACT
    }

    /**
     * Loads Case Type, Police Station, or Act options on the official `?p=casestatus/index` route.
     * Drives the portal's own State -> District -> Court Complex DOM selects and native tab/loader
     * callbacks first, then falls back cleanly across establishment-code variants (`estPart`, `null`, `""`)
     * using the live XHR-intercepted `app_token`.
     */
    suspend fun fetchCaseStatusDropdownViaDom(
        tier: CourtTier,
        dropdownType: CaseStatusDropdownType,
        stateCode: String,
        distCode: String,
        complexRawCode: String,
        searchActText: String = ""
    ): WebViewDropdownPayload = bridgeMutex.withLock {
        if (tier == CourtTier.HIGH_COURT) {
            if (dropdownType == CaseStatusDropdownType.CASE_TYPE) {
                ensureRouteLoadedLocked(ECourtsPortalRoute.HIGH_COURT_MAIN, forceReload = false)
                return@withLock executeHighCourtAjaxLocked(
                    params = mapOf(
                        "action_code" to "fillCaseType",
                        "state_code" to stateCode,
                        "court_code" to distCode
                    ),
                    includeHeaders = false
                )
            }
            return@withLock WebViewDropdownPayload(
                options = emptyList(),
                meta = WebViewTokenMeta(activeRoute = ECourtsPortalRoute.HIGH_COURT_MAIN),
                diagnostic = "hc-unsupported"
            )
        }

        val route = ECourtsPortalRoute.DISTRICT_CASE_STATUS
        ensureRouteLoadedLocked(route, forceReload = false)

        val parts = complexRawCode.split("@")
        val complexOnly = parts.getOrElse(0) { complexRawCode }.trim()
        val estCandidates = ECourtsLiveClient.buildCauseListEstCodeCandidates(complexRawCode)

        val selectIdsJson = when (dropdownType) {
            CaseStatusDropdownType.CASE_TYPE -> "['case_type', 'case_type_2', 'case_type_id']"
            CaseStatusDropdownType.POLICE_STATION -> "['police_st_code', 'police_station', 'police_st_code_1']"
            CaseStatusDropdownType.ACT -> "['actcode', 'act_code', 'act_type']"
        }
        val tabIdsJson = when (dropdownType) {
            CaseStatusDropdownType.CASE_TYPE -> "['casenumber-tabMenu', 'casetype-tabMenu', 'caseNo-tabMenu']"
            CaseStatusDropdownType.POLICE_STATION -> "['firnumber-tabMenu', 'fir-tabMenu']"
            CaseStatusDropdownType.ACT -> "['act-tabMenu', 'acttype-tabMenu']"
        }
        val endpoint = when (dropdownType) {
            CaseStatusDropdownType.CASE_TYPE -> "?p=casestatus/fillCaseType"
            CaseStatusDropdownType.POLICE_STATION -> "?p=casestatus/fillPoliceStation"
            CaseStatusDropdownType.ACT -> "?p=casestatus/fillActType"
        }
        val captureMatchJson = when (dropdownType) {
            CaseStatusDropdownType.CASE_TYPE -> "['casestatus/fillcasetype', 'fillcasetype']"
            CaseStatusDropdownType.POLICE_STATION -> "['casestatus/fillpolicestation', 'fillpolicestation']"
            CaseStatusDropdownType.ACT -> "['casestatus/fillacttype', 'fillacttype']"
        }
        val extraParamKey = when (dropdownType) {
            CaseStatusDropdownType.CASE_TYPE -> "search_type"
            CaseStatusDropdownType.POLICE_STATION -> ""
            CaseStatusDropdownType.ACT -> "search_act"
        }
        val extraParamVal = when (dropdownType) {
            CaseStatusDropdownType.CASE_TYPE -> "c_no"
            CaseStatusDropdownType.POLICE_STATION -> ""
            CaseStatusDropdownType.ACT -> searchActText
        }
        val nativeFnNamesJson = when (dropdownType) {
            CaseStatusDropdownType.CASE_TYPE -> "['fillCaseType', 'getCaseType']"
            CaseStatusDropdownType.POLICE_STATION -> "['fillPoliceStation', 'getPoliceStation']"
            CaseStatusDropdownType.ACT -> "['fillActType', 'getActType']"
        }

        val safeState = JSONObject.quote(stateCode)
        val safeDist = JSONObject.quote(distCode)
        val safeRawComplex = JSONObject.quote(complexRawCode)
        val safeComplexOnly = JSONObject.quote(complexOnly)
        val safeEndpoint = JSONObject.quote(endpoint)
        val safeExtraKey = JSONObject.quote(extraParamKey)
        val safeExtraVal = JSONObject.quote(extraParamVal)
        val estCandidatesJson = JSONArray(estCandidates).toString()
        val skipDomBecauseSearchAct = dropdownType == CaseStatusDropdownType.ACT && searchActText.isNotBlank()

        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                var pollTimer = null;
                var deadlineTimer = null;
                var capturedInvalidErrorText = '';
                function finish(obj) {
                    if (done) return;
                    done = true;
                    if (pollTimer) { clearInterval(pollTimer); pollTimer = null; }
                    if (deadlineTimer) { clearTimeout(deadlineTimer); deadlineTimer = null; }
                    if (typeof window.__ecourtsRemoveCaptureOwner === 'function') {
                        window.__ecourtsRemoveCaptureOwner(reqId);
                    }
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = obj.appToken || tInfo.token || '';
                    obj.tokenSource = tInfo.source || 'None';
                    obj.tokenVersion = tInfo.version || 0;
                    obj.antiBotHeaders = window.__ecourtsGetAntiBotHeaders ? window.__ecourtsGetAntiBotHeaders() : {};
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                }
                function ensureOpt(sel, val) {
                    if (!sel || !val) return;
                    for (var i = 0; i < sel.options.length; i++) {
                        if (sel.options[i].value == val) return;
                    }
                    var opt = document.createElement('option');
                    opt.value = val;
                    opt.text = val;
                    sel.appendChild(opt);
                }
                function selectMatchingComplexOption(sel, rawCode, complexPrefix) {
                    if (!sel) return rawCode;
                    for (var i = 0; i < sel.options.length; i++) {
                        if (sel.options[i].value === rawCode) {
                            sel.selectedIndex = i;
                            return sel.options[i].value;
                        }
                    }
                    if (complexPrefix) {
                        var prefixWithAt = complexPrefix + '@';
                        for (var j = 0; j < sel.options.length; j++) {
                            var v = sel.options[j].value || '';
                            if (v === complexPrefix || v.indexOf(prefixWithAt) === 0) {
                                sel.selectedIndex = j;
                                return v;
                            }
                        }
                    }
                    ensureOpt(sel, rawCode);
                    sel.value = rawCode;
                    return rawCode;
                }
                var selectIds = $selectIdsJson;
                var tabIds = $tabIdsJson;
                var nativeFns = $nativeFnNamesJson;
                var baseEstCandidates = $estCandidatesJson;

                function countValid(arr) {
                    var c = 0;
                    for (var i = 0; i < arr.length; i++) {
                        var v = (arr[i].code || '').trim();
                        var l = (arr[i].label || '').toLowerCase();
                        if (!arr[i].disabled && v && v !== '0' && l.indexOf('select') !== 0 && l !== 'all') c++;
                    }
                    return c;
                }

                function readTargetOptions() {
                    for (var k = 0; k < selectIds.length; k++) {
                        var s = document.getElementById(selectIds[k]) || document.querySelector('select[name="' + selectIds[k] + '"]');
                        if (s && s.options && s.options.length > 0) {
                            var arr = [];
                            for (var i = 0; i < s.options.length; i++) {
                                var o = s.options[i];
                                arr.push({ code: o.value || '', label: (o.textContent || o.innerText || '').trim(), disabled: !!o.disabled });
                            }
                            if (countValid(arr) > 0) return arr;
                        }
                    }
                    return [];
                }

                function isSessionInvalidText(txt) {
                    var low = String(txt || '').toLowerCase();
                    return low.indexOf('invalid request') !== -1 || low.indexOf('session expired') !== -1;
                }

                function hasRealOptionsHtml(txt) {
                    if (!txt) return false;
                    var lower = String(txt).toLowerCase();
                    if (lower.indexOf('<option') === -1) return false;
                    return (String(txt).match(/<option\b/gi) || []).length > 1;
                }

                function buildEstCandidatesWithDom() {
                    var list = [];
                    var seen = {};
                    function add(v) {
                        var s = (v === null || v === undefined) ? '' : String(v).trim();
                        if (!seen[s]) { seen[s] = true; list.push(s); }
                    }
                    var estSel = document.getElementById('court_est_code') || document.querySelector('select[name="court_est_code"]');
                    if (estSel) {
                        var curVal = (estSel.value || '').trim();
                        if (curVal && curVal !== '0') add(curVal);
                        if (estSel.options) {
                            for (var i = 0; i < estSel.options.length; i++) {
                                var ov = (estSel.options[i].value || '').trim();
                                if (ov && ov !== '0') { add(ov); break; }
                            }
                        }
                    }
                    for (var k = 0; k < baseEstCandidates.length; k++) {
                        add(baseEstCandidates[k]);
                    }
                    return list;
                }

                deadlineTimer = setTimeout(function() {
                    var optsNow = readTargetOptions();
                    if (countValid(optsNow) > 0) {
                        finish({ ok: true, options: optsNow });
                    } else if (capturedInvalidErrorText) {
                        finish({ ok: true, rawText: capturedInvalidErrorText });
                    } else {
                        finish({ ok: false, error: 'Dropdown request timed out in browser session.' });
                    }
                }, 18500);

                function tryFetchSequence(candidates, idx, lastText) {
                    if (done) return;
                    var domOpts = readTargetOptions();
                    if (countValid(domOpts) > 0) {
                        finish({ ok: true, options: domOpts });
                        return;
                    }
                    if (idx >= candidates.length) {
                        finish({ ok: true, rawText: lastText || capturedInvalidErrorText || '' });
                        return;
                    }
                    var estVal = candidates[idx];
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                    var sp = new URLSearchParams();
                    sp.append('state_code', $safeState);
                    sp.append('dist_code', $safeDist);
                    sp.append('court_complex_code', $safeComplexOnly);
                    sp.append('est_code', estVal);
                    if ($safeExtraKey) sp.append($safeExtraKey, $safeExtraVal);
                    sp.append('ajax_req', 'true');
                    if (tInfo.token) sp.append('app_token', tInfo.token);

                    fetch($safeEndpoint, {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: sp.toString()
                    }).then(function(r) { return r.text(); }).then(function(txt) {
                        var fresh = '';
                        if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                            fresh = window.__ecourtsExtractToken(txt) || '';
                            if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', $safeEndpoint);
                        }
                        if (hasRealOptionsHtml(txt)) {
                            finish({ ok: true, rawText: txt });
                            return;
                        }
                        if (isSessionInvalidText(txt) && !fresh) {
                            finish({ ok: true, rawText: txt });
                            return;
                        }
                        tryFetchSequence(candidates, idx + 1, txt || lastText);
                    }).catch(function(err) {
                        if (idx + 1 < candidates.length) {
                            tryFetchSequence(candidates, idx + 1, lastText);
                        } else {
                            finish({ ok: false, error: 'Fetch failed: ' + String(err) });
                        }
                    });
                }

                function startManualFetchAfterIdle(forceRefreshAntiBot) {
                    if (done) return;
                    var runFetch = function() {
                        if (done) return;
                        var domOpts = readTargetOptions();
                        if (countValid(domOpts) > 0) {
                            finish({ ok: true, options: domOpts });
                            return;
                        }
                        var prep = (typeof window.__ecourtsEnsureAntiBotHeaders === 'function')
                            ? window.__ecourtsEnsureAntiBotHeaders(!!forceRefreshAntiBot)
                            : Promise.resolve({});
                        prep.then(function() {
                            if (!done) {
                                tryFetchSequence(buildEstCandidatesWithDom(), 0, capturedInvalidErrorText || '');
                            }
                        }).catch(function() {
                            if (!done) {
                                tryFetchSequence(buildEstCandidatesWithDom(), 0, capturedInvalidErrorText || '');
                            }
                        });
                    };
                    if (typeof window.__ecourtsWaitIdle === 'function') {
                        window.__ecourtsWaitIdle(700, runFetch);
                    } else {
                        runFetch();
                    }
                }

                function runDomFlow() {
                    if (done) return;
                    try {
                        var stateSel = document.getElementById('sess_state_code');
                        var distSel = document.getElementById('sess_dist_code');
                        var compSel = document.getElementById('court_complex_code');

                        if ($skipDomBecauseSearchAct) {
                            startManualFetchAfterIdle(false);
                            return;
                        }

                        if (stateSel && distSel && compSel) {
                            ensureOpt(stateSel, $safeState);
                            stateSel.value = $safeState;
                            ensureOpt(distSel, $safeDist);
                            distSel.value = $safeDist;
                            var effectiveCompVal = selectMatchingComplexOption(compSel, $safeRawComplex, $safeComplexOnly);

                            // Clear stale target options before triggering portal JS
                            for (var k = 0; k < selectIds.length; k++) {
                                var ts = document.getElementById(selectIds[k]);
                                if (ts) ts.innerHTML = '<option value="0">Select</option>';
                            }

                            if (Array.isArray(window.__ecourtsCaptureQueue)) {
                                window.__ecourtsCaptureQueue.push({
                                    ownerId: reqId,
                                    matchAny: $captureMatchJson,
                                    excludeSubstr: ['securimage', 'captcha'],
                                    resolve: function(res) {
                                        var txt = (res && res.text) ? String(res.text) : '';
                                        if (hasRealOptionsHtml(txt)) {
                                            setTimeout(function() {
                                                if (done) return;
                                                var optsNow = readTargetOptions();
                                                if (countValid(optsNow) > 0) {
                                                    finish({ ok: true, options: optsNow });
                                                } else {
                                                    finish({ ok: true, rawText: txt });
                                                }
                                            }, 120);
                                        } else if (isSessionInvalidText(txt)) {
                                            capturedInvalidErrorText = txt;
                                        }
                                    }
                                });
                            }

                            var reqBefore = (window.__ecourtsTotalRequests || 0);
                            try {
                                compSel.dispatchEvent(new Event('change', { bubbles: true }));
                            } catch (ignore) {}

                            setTimeout(function() {
                                if (done) return;
                                if (countValid(readTargetOptions()) > 0) {
                                    finish({ ok: true, options: readTargetOptions() });
                                    return;
                                }
                                if ((window.__ecourtsTotalRequests || 0) === reqBefore) {
                                    try {
                                        if (window.jQuery) {
                                            window.jQuery(compSel).val(effectiveCompVal).trigger('change');
                                        } else if (typeof set_data === 'function') {
                                            set_data();
                                        } else if (typeof get_est_code === 'function') {
                                            get_est_code(effectiveCompVal);
                                        }
                                    } catch (ignore) {}
                                }
                            }, 160);

                            var clickedTab = false;
                            var calledNative = false;
                            var attempts = 0;
                            pollTimer = setInterval(function() {
                                if (done) { clearInterval(pollTimer); pollTimer = null; return; }
                                attempts++;
                                var opts = readTargetOptions();
                                if (countValid(opts) > 0) {
                                    clearInterval(pollTimer);
                                    pollTimer = null;
                                    finish({ ok: true, options: opts });
                                    return;
                                }
                                if (capturedInvalidErrorText && attempts >= 3) {
                                    clearInterval(pollTimer);
                                    pollTimer = null;
                                    startManualFetchAfterIdle(true);
                                    return;
                                }
                                if (!clickedTab && attempts === 3) {
                                    clickedTab = true;
                                    for (var t = 0; t < tabIds.length; t++) {
                                        var tabEl = document.getElementById(tabIds[t]);
                                        if (tabEl) {
                                            try { tabEl.click(); } catch (ignore) {}
                                            break;
                                        }
                                    }
                                }
                                if (!calledNative && attempts === 6) {
                                    calledNative = true;
                                    var estSel = document.getElementById('court_est_code');
                                    if (estSel && estSel.options && estSel.options.length > 1) {
                                        for (var j = 0; j < estSel.options.length; j++) {
                                            var ev = (estSel.options[j].value || '').trim();
                                            if (ev && ev !== '0') {
                                                estSel.value = ev;
                                                estSel.dispatchEvent(new Event('change', { bubbles: true }));
                                                break;
                                            }
                                        }
                                    }
                                    for (var f = 0; f < nativeFns.length; f++) {
                                        var fn = window[nativeFns[f]];
                                        if (typeof fn === 'function') {
                                            try { fn(); } catch (ignore) {}
                                            break;
                                        }
                                    }
                                }
                                if (attempts >= 12) {
                                    clearInterval(pollTimer);
                                    pollTimer = null;
                                    startManualFetchAfterIdle(false);
                                }
                            }, 250);
                        } else {
                            startManualFetchAfterIdle(false);
                        }
                    } catch (e) {
                        startManualFetchAfterIdle(false);
                    }
                }

                if (typeof window.__ecourtsWaitIdle === 'function') {
                    window.__ecourtsWaitIdle(900, runDomFlow);
                } else {
                    runDomFlow();
                }
            })();
        """.trimIndent()
        parseBridgeResponse(route, executeJs(js), includeHeaders = false)
    }

    /**
     * Invokes or mirrors official eCourts `displayPdf(...)` inside the authenticated WebView session
     * so court-signed Order PDFs resolve cleanly with the exact PHP session cookies and live `app_token`.
     */
    suspend fun resolveDistrictOrderPdfViaWebView(
        onclickJs: String?,
        params: Map<String, String>
    ): WebViewRawPayload = bridgeMutex.withLock {
        val route = activeRouteFor(CourtTier.DISTRICT_COURT)
        ensureRouteLoadedLocked(route, forceReload = false)
        val safeOnClick = JSONObject.quote(onclickJs.orEmpty())
        val paramsJson = JSONObject(params).toString()

        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                function finish(obj) {
                    if (done) return;
                    done = true;
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = tInfo.token || '';
                    obj.tokenSource = tInfo.source || 'None';
                    obj.tokenVersion = tInfo.version || 0;
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                }
                function fallbackPost() {
                    var pObj = $paramsJson;
                    var sp = new URLSearchParams();
                    Object.keys(pObj).forEach(function(k) { sp.append(k, pObj[k]); });
                    sp.append('ajax_req', 'true');
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                    if (tInfo.token) sp.append('app_token', tInfo.token);
                    fetch('?p=home/display_pdf', {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: sp.toString()
                    }).then(function(r) { return r.text(); }).then(function(txt) {
                        if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                            var fresh = window.__ecourtsExtractToken(txt);
                            if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', '?p=home/display_pdf');
                        }
                        finish({ ok: true, rawText: txt, viaNative: false });
                    }).catch(function(err) {
                        finish({ ok: false, error: String(err) });
                    });
                }

                try {
                    var rawClick = $safeOnClick;
                    var canRunClick = rawClick && (rawClick.indexOf('displayPdf(') !== -1 || rawClick.indexOf('display_pdf(') !== -1) &&
                        (typeof displayPdf === 'function' || typeof display_pdf === 'function') &&
                        Array.isArray(window.__ecourtsCaptureQueue);

                    if (canRunClick) {
                        var timer = setTimeout(function() {
                            if (!done) fallbackPost();
                        }, 3200);
                        window.__ecourtsCaptureQueue.push({
                            matchSubstr: 'display_pdf',
                            resolve: function(res) {
                                clearTimeout(timer);
                                finish({ ok: true, rawText: res.text || '', viaNative: true });
                            }
                        });
                        try {
                            (new Function(rawClick))();
                        } catch (invokeErr) {
                            clearTimeout(timer);
                            fallbackPost();
                        }
                    } else {
                        fallbackPost();
                    }
                } catch (e) {
                    fallbackPost();
                }
            })();
        """.trimIndent()

        val obj = JSONObject(executeJs(js))
        if (!obj.optBoolean("ok", false)) {
            throw IOException(obj.optString("error", "Could not resolve official order PDF link."))
        }
        CookieManager.getInstance().flush()
        WebViewRawPayload(
            rawText = obj.optString("rawText"),
            meta = extractMetaFromJson(route, obj),
            viaNativeHandler = obj.optBoolean("viaNative", false)
        )
    }

    suspend fun fetchDistrictAjaxViaWebView(
        endpoint: String,
        params: Map<String, String>,
        includeHeaders: Boolean,
        route: ECourtsPortalRoute = ECourtsPortalRoute.DISTRICT_CASE_STATUS
    ): WebViewDropdownPayload = bridgeMutex.withLock {
        ensureRouteLoadedLocked(route, forceReload = false)
        val rawPayload = executeDistrictRawLocked(route, endpoint, params)
        parseRawTextIntoDropdown(route, rawPayload, includeHeaders)
    }

    suspend fun fetchHighCourtAjaxViaWebView(
        params: Map<String, String>,
        includeHeaders: Boolean
    ): WebViewDropdownPayload = bridgeMutex.withLock {
        ensureRouteLoadedLocked(ECourtsPortalRoute.HIGH_COURT_MAIN, forceReload = false)
        executeHighCourtAjaxLocked(params, includeHeaders)
    }

    /**
     * Fetches a fresh live CAPTCHA image inside the EXACT active Chromium WebView session
     * (`credentials: 'include'`) without switching away from the currently loaded route,
     * preserving the live `app_token` and guaranteeing 100% cookie parity with submission.
     */
    suspend fun fetchCaptchaBytes(
        tier: CourtTier,
        preferredRoute: ECourtsPortalRoute? = null
    ): WebViewBinaryPayload = bridgeMutex.withLock {
        val route = preferredRoute ?: activeRouteFor(tier)
        ensureRouteLoadedLocked(route, forceReload = false)
        val urlsJson = if (tier == CourtTier.DISTRICT_COURT) {
            "['vendor/securimage/securimage_show.php', 'securimage/securimage_show.php']"
        } else {
            "['securimage/securimage_show.php', 'vendor/securimage/securimage_show.php']"
        }
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var fallbackCandidates = $urlsJson;

                function findActiveCaptchaImages() {
                    var list = [];
                    var imgs = document.querySelectorAll('img#captcha_image, img[id*="captcha"], img[src*="securimage"]');
                    for (var i = 0; i < imgs.length; i++) {
                        list.push(imgs[i]);
                    }
                    return list;
                }

                function buildCandidatesFromDom() {
                    var out = [];
                    var seen = {};
                    function pushUnique(baseUrl) {
                        if (!baseUrl || seen[baseUrl]) return;
                        seen[baseUrl] = true;
                        out.push(baseUrl);
                    }
                    function collectFromImg(imgEl) {
                        var rawSrc = imgEl.getAttribute('src') || imgEl.src || '';
                        if (!rawSrc || rawSrc.indexOf('data:') === 0) return;
                        if (rawSrc.toLowerCase().indexOf('securimage') !== -1 || rawSrc.toLowerCase().indexOf('captcha') !== -1) {
                            try {
                                var resolved = new URL(rawSrc, window.location.href);
                                // Preserve any server-required query params (e.g. namespace) while stripping pure numeric cache-busters
                                var kept = [];
                                resolved.searchParams.forEach(function(v, k) {
                                    if (k && !/^[0-9._-]+$/.test(k) && k !== '_t' && k !== 'sid' && k !== 'rand') {
                                        kept.push(encodeURIComponent(k) + '=' + encodeURIComponent(v));
                                    }
                                });
                                var cleanBase = resolved.pathname + (kept.length > 0 ? '?' + kept.join('&') : '');
                                pushUnique(cleanBase);
                            } catch (ignore) {}
                        }
                    }
                    var imgs = findActiveCaptchaImages();
                    // Prioritize visible CAPTCHA images (active tab) before hidden inactive-tab images
                    for (var i = 0; i < imgs.length; i++) {
                        if (imgs[i].offsetParent !== null) collectFromImg(imgs[i]);
                    }
                    for (var k = 0; k < imgs.length; k++) {
                        if (imgs[k].offsetParent === null) collectFromImg(imgs[k]);
                    }
                    for (var j = 0; j < fallbackCandidates.length; j++) {
                        pushUnique(fallbackCandidates[j]);
                    }
                    return out;
                }

                function syncDomCaptchaImgs(dataUrl) {
                    try {
                        var imgs = findActiveCaptchaImages();
                        for (var i = 0; i < imgs.length; i++) {
                            if (imgs[i].offsetParent !== null || imgs[i].id === 'captcha_image') {
                                imgs[i].src = dataUrl;
                            }
                        }
                    } catch (ignore) {}
                }

                function waitForDomCaptchaImgsSettled(maxWaitMs, cb) {
                    var start = Date.now();
                    function poll() {
                        var imgs = findActiveCaptchaImages();
                        var pending = false;
                        for (var i = 0; i < imgs.length; i++) {
                            var s = imgs[i].getAttribute('src') || '';
                            if (s && s.indexOf('data:') !== 0 && !imgs[i].complete) {
                                pending = true;
                                break;
                            }
                        }
                        if (!pending || (Date.now() - start) >= maxWaitMs) {
                            cb();
                            return;
                        }
                        setTimeout(poll, 100);
                    }
                    poll();
                }

                function extractImgToDataUrl(imgEl) {
                    try {
                        if (!imgEl || !imgEl.complete) return '';
                        var w = imgEl.naturalWidth || imgEl.width || 0;
                        var h = imgEl.naturalHeight || imgEl.height || 0;
                        if (w < 30 || h < 14) return '';
                        var canvas = document.createElement('canvas');
                        canvas.width = w;
                        canvas.height = h;
                        var ctx = canvas.getContext('2d');
                        if (!ctx) return '';
                        ctx.fillStyle = '#FFFFFF';
                        ctx.fillRect(0, 0, w, h);
                        ctx.drawImage(imgEl, 0, 0, w, h);
                        var url = canvas.toDataURL('image/png');
                        if (url && url.indexOf('data:image/png;base64,') === 0 && url.length > 260) {
                            return url;
                        }
                    } catch (ignore) {}
                    return '';
                }

                function finishWithDataUrl(dataUrl) {
                    syncDomCaptchaImgs(dataUrl);
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({
                        ok: true,
                        dataUrl: dataUrl,
                        appToken: tInfo.token || '',
                        tokenSource: tInfo.source || 'None',
                        tokenVersion: tInfo.version || 0
                    }));
                }

                function loadViaImageElementFallback(candidates, doneCb) {
                    var idx = 0;
                    function nextImg() {
                        if (idx >= candidates.length) {
                            // Last resort: capture any already-rendered live CAPTCHA <img> from the DOM via Canvas
                            var existingImgs = findActiveCaptchaImages();
                            for (var ei = 0; ei < existingImgs.length; ei++) {
                                var existingData = extractImgToDataUrl(existingImgs[ei]);
                                if (existingData) {
                                    doneCb(existingData);
                                    return;
                                }
                            }
                            doneCb('');
                            return;
                        }
                        var base = candidates[idx++];
                        var sep = base.indexOf('?') !== -1 ? '&' : '?';
                        var url = base + sep + Date.now() + '_' + Math.floor(Math.random() * 10000);
                        var probe = new Image();
                        var settled = false;
                        var timer = setTimeout(function() {
                            if (settled) return;
                            settled = true;
                            nextImg();
                        }, 6000);
                        probe.onload = function() {
                            if (settled) return;
                            settled = true;
                            clearTimeout(timer);
                            var dataUrl = extractImgToDataUrl(probe);
                            if (dataUrl) {
                                doneCb(dataUrl);
                            } else {
                                nextImg();
                            }
                        };
                        probe.onerror = function() {
                            if (settled) return;
                            settled = true;
                            clearTimeout(timer);
                            nextImg();
                        };
                        probe.src = url;
                    }
                    nextImg();
                }

                function startFetch() {
                    waitForDomCaptchaImgsSettled(1600, function() {
                        var candidates = buildCandidatesFromDom();
                        var idx = 0;
                        function tryNext() {
                            if (idx >= candidates.length) {
                                // Direct fetch() blocked (e.g. HTTP 405/403 WAF rule) -> retry via native <img> + Canvas pipeline
                                loadViaImageElementFallback(candidates, function(canvasDataUrl) {
                                    if (canvasDataUrl) {
                                        finishWithDataUrl(canvasDataUrl);
                                    } else {
                                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Could not load CAPTCHA image from official eCourts server.' }));
                                    }
                                });
                                return;
                            }
                            var base = candidates[idx++];
                            var sep = base.indexOf('?') !== -1 ? '&' : '?';
                            var url = base + sep + Date.now() + '_' + Math.floor(Math.random() * 10000);
                            fetch(url, {
                                method: 'GET',
                                credentials: 'include',
                                cache: 'no-store'
                            }).then(function(resp) {
                                if (!resp.ok) throw new Error('HTTP ' + resp.status);
                                var ct = (resp.headers && resp.headers.get('content-type') || '').toLowerCase();
                                if (ct && ct.indexOf('text/html') !== -1) {
                                    throw new Error('Server returned HTML instead of CAPTCHA image');
                                }
                                if (ct && ct.indexOf('image/') === -1 && ct.indexOf('octet-stream') === -1) {
                                    throw new Error('Unexpected CAPTCHA content-type: ' + ct);
                                }
                                return resp.blob();
                            }).then(function(blob) {
                                if (!blob || blob.size < 150) throw new Error('Empty image payload');
                                var bType = (blob.type || '').toLowerCase();
                                if (bType && bType.indexOf('text/') === 0) {
                                    throw new Error('Non-image CAPTCHA blob: ' + bType);
                                }
                                var reader = new FileReader();
                                reader.onloadend = function() {
                                    var dataUrl = reader.result || '';
                                    if (typeof dataUrl === 'string' &&
                                        dataUrl.indexOf('base64,') !== -1 &&
                                        (dataUrl.indexOf('data:image/') === 0 || dataUrl.indexOf('data:application/octet-stream') === 0)) {
                                        finishWithDataUrl(dataUrl);
                                    } else {
                                        tryNext();
                                    }
                                };
                                reader.onerror = function() { tryNext(); };
                                reader.readAsDataURL(blob);
                            }).catch(function() {
                                tryNext();
                            });
                        }
                        tryNext();
                    });
                }

                function waitForDocReadyThenStart() {
                    if (document.readyState === 'complete') {
                        if (typeof window.__ecourtsWaitIdle === 'function') {
                            window.__ecourtsWaitIdle(1400, startFetch);
                        } else {
                            startFetch();
                        }
                    } else {
                        var docStart = Date.now();
                        var docTimer = setInterval(function() {
                            if (document.readyState === 'complete' || (Date.now() - docStart) >= 1500) {
                                clearInterval(docTimer);
                                if (typeof window.__ecourtsWaitIdle === 'function') {
                                    window.__ecourtsWaitIdle(1400, startFetch);
                                } else {
                                    startFetch();
                                }
                            }
                        }, 90);
                    }
                }
                waitForDocReadyThenStart();
            })();
        """.trimIndent()

        val obj = JSONObject(executeJs(js))
        if (!obj.optBoolean("ok", false)) {
            throw IOException(obj.optString("error", "Failed to load live CAPTCHA via browser session."))
        }
        val b64 = obj.optString("dataUrl").substringAfter("base64,", "")
        if (b64.isBlank()) {
            throw IOException("Official eCourts returned an unreadable CAPTCHA image.")
        }
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        CookieManager.getInstance().flush()
        WebViewBinaryPayload(
            bytes = bytes,
            meta = extractMetaFromJson(route, obj)
        )
    }

    suspend fun postDistrictRawViaWebView(
        endpoint: String,
        params: Map<String, String>,
        route: ECourtsPortalRoute = activeRouteFor(CourtTier.DISTRICT_COURT),
        requireLiveSession: Boolean = false
    ): WebViewRawPayload = bridgeMutex.withLock {
        val routeReloaded = ensureRouteLoadedLocked(route, forceReload = false)
        if (requireLiveSession && routeReloaded) {
            throw ECourtsSessionResetException(
                "eCourts ${route.label} page reloaded and generated a new CAPTCHA. Please enter the refreshed CAPTCHA and submit again."
            )
        }
        executeDistrictRawLocked(route, endpoint, params)
    }

    suspend fun postHighCourtRawViaWebView(
        params: Map<String, String>,
        requireLiveSession: Boolean = false
    ): WebViewRawPayload = bridgeMutex.withLock {
        val routeReloaded = ensureRouteLoadedLocked(ECourtsPortalRoute.HIGH_COURT_MAIN, forceReload = false)
        if (requireLiveSession && routeReloaded) {
            throw ECourtsSessionResetException(
                "High Court eCourts page reloaded and generated a new CAPTCHA. Please enter the refreshed CAPTCHA and submit again."
            )
        }
        executeHighCourtRawLocked(params)
    }

    suspend fun fetchBinaryViaWebView(tier: CourtTier, relativeOrAbsoluteUrl: String): WebViewBinaryPayload =
        bridgeMutex.withLock {
            val route = activeRouteFor(tier)
            ensureRouteLoadedLocked(route, forceReload = false)
            val safeUrl = JSONObject.quote(relativeOrAbsoluteUrl)
            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    fetch($safeUrl, {
                        method: 'GET',
                        credentials: 'include',
                        cache: 'no-store'
                    }).then(function(resp) {
                        if (!resp.ok) throw new Error('HTTP ' + resp.status);
                        return resp.blob();
                    }).then(function(blob) {
                        var reader = new FileReader();
                        reader.onloadend = function() {
                            var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                            ECourtsAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: true,
                                dataUrl: reader.result || '',
                                appToken: tInfo.token || '',
                                tokenSource: tInfo.source || 'None',
                                tokenVersion: tInfo.version || 0
                            }));
                        };
                        reader.onerror = function() {
                            ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Failed reading binary stream' }));
                        };
                        reader.readAsDataURL(blob);
                    }).catch(function(err) {
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(err) }));
                    });
                })();
            """.trimIndent()

            val obj = JSONObject(executeJs(js))
            if (!obj.optBoolean("ok", false)) {
                throw IOException(obj.optString("error", "Binary download failed in browser session."))
            }
            val b64 = obj.optString("dataUrl").substringAfter("base64,", "")
            if (b64.isBlank()) throw IOException("Empty binary payload from official server.")
            WebViewBinaryPayload(
                bytes = Base64.decode(b64, Base64.DEFAULT),
                meta = extractMetaFromJson(route, obj)
            )
        }

    suspend fun resetSession(tier: CourtTier, routeOverride: ECourtsPortalRoute? = null): WebViewTokenMeta =
        bridgeMutex.withLock {
            val route = routeOverride ?: activeRouteFor(tier)
            ensureRouteLoadedLocked(route, forceReload = true)
            readTokenMetaLocked(route)
        }

    fun getCookiesForRoute(route: ECourtsPortalRoute): String =
        runCatching { CookieManager.getInstance().getCookie(route.url).orEmpty() }.getOrDefault("")

    fun destroy() {
        mainHandler.post {
            pendingCallbacks.values.forEach { cont ->
                runCatching { cont.resumeWithException(IOException("Bridge destroyed")) }
            }
            pendingCallbacks.clear()
            pageLoadContinuation?.let {
                pageLoadContinuation = null
                runCatching { it.resumeWithException(IOException("Bridge destroyed")) }
            }
            runCatching {
                webView?.stopLoading()
                webView?.destroy()
            }
            webView = null
            pageReady = false
            loadedRoute = null
        }
    }

    private fun defaultStateRouteFor(tier: CourtTier): ECourtsPortalRoute =
        if (tier == CourtTier.HIGH_COURT) ECourtsPortalRoute.HIGH_COURT_MAIN else ECourtsPortalRoute.DISTRICT_CAUSE_LIST

    private fun activeDropdownRouteFor(tier: CourtTier): ECourtsPortalRoute {
        if (tier == CourtTier.HIGH_COURT) return ECourtsPortalRoute.HIGH_COURT_MAIN
        val current = loadedRoute
        return if (current == ECourtsPortalRoute.DISTRICT_CASE_STATUS || current == ECourtsPortalRoute.DISTRICT_CAUSE_LIST) {
            current
        } else {
            ECourtsPortalRoute.DISTRICT_CAUSE_LIST
        }
    }

    private fun activeRouteFor(tier: CourtTier): ECourtsPortalRoute {
        if (tier == CourtTier.HIGH_COURT) return ECourtsPortalRoute.HIGH_COURT_MAIN
        val current = loadedRoute
        return if (current != null && current.tier == CourtTier.DISTRICT_COURT) {
            current
        } else {
            ECourtsPortalRoute.DISTRICT_CAUSE_LIST
        }
    }

    private suspend fun executeDistrictRawLocked(
        route: ECourtsPortalRoute,
        endpoint: String,
        params: Map<String, String>
    ): WebViewRawPayload {
        val paramsJson = JSONObject(params).toString()
        val safeEndpoint = JSONObject.quote(endpoint)
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                try {
                    var pObj = $paramsJson;
                    var sp = new URLSearchParams();
                    Object.keys(pObj).forEach(function(k) { sp.append(k, pObj[k]); });
                    sp.append('ajax_req', 'true');
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                    if (tInfo.token) sp.append('app_token', tInfo.token);
                    fetch($safeEndpoint, {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: sp.toString()
                    }).then(function(r) {
                        return r.text().then(function(txt) { return { status: r.status, txt: txt }; });
                    }).then(function(res) {
                        if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                            var fresh = window.__ecourtsExtractToken(res.txt);
                            if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', $safeEndpoint);
                        }
                        var latest = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                        if (res.status >= 400 && !res.txt) {
                            ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'eCourts server returned HTTP ' + res.status }));
                        } else {
                            ECourtsAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: true,
                                rawText: res.txt,
                                appToken: latest.token || '',
                                tokenSource: latest.source || 'None',
                                tokenVersion: latest.version || 0
                            }));
                        }
                    }).catch(function(err) {
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(err) }));
                    });
                } catch (e) {
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(e) }));
                }
            })();
        """.trimIndent()
        val obj = JSONObject(executeJs(js))
        if (!obj.optBoolean("ok", false)) {
            throw IOException(obj.optString("error", "Headless eCourts POST request failed."))
        }
        CookieManager.getInstance().flush()
        return WebViewRawPayload(
            rawText = obj.optString("rawText"),
            meta = extractMetaFromJson(route, obj)
        )
    }

    private suspend fun executeHighCourtRawLocked(params: Map<String, String>): WebViewRawPayload {
        val paramsJson = JSONObject(params).toString()
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                try {
                    var pObj = $paramsJson;
                    var sp = new URLSearchParams();
                    Object.keys(pObj).forEach(function(k) { sp.append(k, pObj[k]); });
                    if (!sp.has('appFlag')) sp.append('appFlag', 'web');
                    if (!sp.has('ajax_req')) sp.append('ajax_req', 'true');
                    fetch('cases_qry/index_qry.php', {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: sp.toString()
                    }).then(function(r) {
                        return r.text().then(function(txt) { return { status: r.status, txt: txt }; });
                    }).then(function(res) {
                        if (res.status >= 400 && !res.txt) {
                            ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'High Court server returned HTTP ' + res.status }));
                        } else {
                            ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, rawText: res.txt, appToken: '', tokenSource: 'None', tokenVersion: 0 }));
                        }
                    }).catch(function(err) {
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(err) }));
                    });
                } catch (e) {
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(e) }));
                }
            })();
        """.trimIndent()
        val obj = JSONObject(executeJs(js))
        if (!obj.optBoolean("ok", false)) {
            throw IOException(obj.optString("error", "Headless High Court request failed."))
        }
        CookieManager.getInstance().flush()
        return WebViewRawPayload(
            rawText = obj.optString("rawText"),
            meta = extractMetaFromJson(ECourtsPortalRoute.HIGH_COURT_MAIN, obj)
        )
    }

    private suspend fun executeHighCourtAjaxLocked(
        params: Map<String, String>,
        includeHeaders: Boolean
    ): WebViewDropdownPayload {
        val raw = executeHighCourtRawLocked(params)
        return parseRawTextIntoDropdown(ECourtsPortalRoute.HIGH_COURT_MAIN, raw, includeHeaders)
    }

    private suspend fun ensureRouteLoadedLocked(route: ECourtsPortalRoute, forceReload: Boolean): Boolean {
        if (!forceReload && pageReady && loadedRoute == route && webView != null) {
            val alive = runCatching { isRouteDomReady(route) }.getOrDefault(false)
            if (alive) {
                installNetworkInterceptorLocked()
                return false
            }
        }

        val firstLoadOk = runCatching {
            loadUrlAndWait(route)
            waitForRouteDomReady(route, maxAttempts = 36)
        }.getOrDefault(false)

        if (!firstLoadOk) {
            // First try a soft reload on the SAME WebView so any WAF clearance cookie just earned is preserved!
            Log.w(TAG, "Initial WebView load did not become ready for ${route.label}; soft-reloading with existing cookies.")
            val softReloadOk = runCatching {
                loadUrlAndWait(route)
                waitForRouteDomReady(route, maxAttempts = 30)
            }.getOrDefault(false)

            if (!softReloadOk) {
                Log.w(TAG, "Soft reload did not become ready for ${route.label}; resetting WebView and retrying once.")
                resetWebViewOnMain()
                val retryOk = runCatching {
                    loadUrlAndWait(route)
                    waitForRouteDomReady(route, maxAttempts = 36)
                }.getOrDefault(false)
                if (!retryOk) {
                    pageReady = false
                    resetWebViewOnMain()
                    throw IOException("Official eCourts portal did not finish loading (WAF/network delay). Tap Retry.")
                }
            }
        }

        // Install the live XHR/fetch token interceptor immediately — NEVER issue destructive background page GETs!
        installNetworkInterceptorLocked()
        pageReady = true
        return true
    }

    private suspend fun resetWebViewOnMain() {
        withContext(Dispatchers.Main) {
            pageLoadContinuation = null
            pageReady = false
            loadedRoute = null
            runCatching {
                webView?.stopLoading()
                webView?.destroy()
            }
            webView = null
        }
    }

    private suspend fun loadUrlAndWait(route: ECourtsPortalRoute) {
        try {
            withTimeout(PAGE_LOAD_TIMEOUT_MS) {
                // Start navigation on Main thread, then race onPageFinished against live DOM readiness
                // so a slow NIC banner/font/analytics asset NEVER stalls an already-interactive eCourts page!
                withContext(Dispatchers.Main) {
                    val wv = getOrCreateWebViewOnMain()
                    pageReady = false
                    loadedRoute = route
                    wv.stopLoading()
                    wv.loadUrl(route.url)
                }
                coroutineScope {
                    var finished = false
                    val pageFinishedDeferred = async(Dispatchers.Main) {
                        suspendCancellableCoroutine<Unit> { cont ->
                            pageLoadContinuation = cont
                            cont.invokeOnCancellation {
                                if (pageLoadContinuation === cont) {
                                    pageLoadContinuation = null
                                }
                            }
                        }
                    }
                    val startMs = System.currentTimeMillis()
                    try {
                        while (!finished && (System.currentTimeMillis() - startMs) < PAGE_LOAD_TIMEOUT_MS - 1_000L) {
                            if (pageFinishedDeferred.isCompleted) {
                                // Propagate genuine main-frame network errors if DOM isn't ready
                                val domAlreadyOk = runCatching { isRouteDomReady(route) }.getOrDefault(false)
                                if (!domAlreadyOk) {
                                    pageFinishedDeferred.await()
                                }
                                finished = true
                                break
                            }
                            if ((System.currentTimeMillis() - startMs) >= 1_200L) {
                                val elapsed = System.currentTimeMillis() - startMs
                                // For District Court, wait up to 6.5s for js/components.js & portal handlers so
                                // rotating anti-bot headers and fillDistrict/get_est_code are ready before interaction.
                                val requireScripts = route.tier == CourtTier.DISTRICT_COURT && elapsed < 6_500L
                                val domReady = runCatching {
                                    isRouteDomReady(route, requireScriptsReady = requireScripts)
                                }.getOrDefault(false)
                                if (domReady) {
                                    CookieManager.getInstance().flush()
                                    finished = true
                                    break
                                }
                            }
                            delay(450L)
                        }
                    } finally {
                        pageFinishedDeferred.cancel()
                        withContext(Dispatchers.Main) {
                            pageLoadContinuation = null
                        }
                    }
                }
            }
        } catch (t: TimeoutCancellationException) {
            throw SocketTimeoutException("Official eCourts portal (${route.label}) did not finish loading in time.")
        }
    }

    private suspend fun waitForRouteDomReady(route: ECourtsPortalRoute, maxAttempts: Int): Boolean {
        for (attempt in 0 until maxAttempts) {
            val requireScripts = route.tier == CourtTier.DISTRICT_COURT && attempt < 12
            val ready = runCatching { isRouteDomReady(route, requireScriptsReady = requireScripts) }.getOrDefault(false)
            if (ready) return true
            delay(350L)
        }
        return false
    }

    private suspend fun isRouteDomReady(route: ECourtsPortalRoute, requireScriptsReady: Boolean = false): Boolean {
        val scriptGate = if (requireScriptsReady && route.tier == CourtTier.DISTRICT_COURT) {
            "(document.readyState==='complete'||typeof window.ajaxCall==='function'||typeof window.fillDistrict==='function'||typeof window.delimeter==='string')"
        } else {
            "true"
        }
        val expr = if (route == ECourtsPortalRoute.DISTRICT_CNR_HOME) {
            "(function(){try{var c=document.getElementById('cino')||document.querySelector('input[name=\"cino\"]');var k=document.getElementById('fcaptcha_code')||document.querySelector('input[name=\"fcaptcha_code\"]');return !!((c||k)&&$scriptGate);}catch(e){return false;}})()"
        } else {
            "(function(){try{if(!($scriptGate))return false;var s=document.getElementById('sess_state_code')||document.getElementById('state_code')||document.querySelector('select[name*=\"state\"]');if(s&&s.options&&s.options.length>1)return true;var img=document.querySelector('img#captcha_image, img[src*=\"securimage\"]');var sel=document.querySelector('select');return !!(img&&sel);}catch(e){return false;}})()"
        }
        return withTimeout(2_500L) {
            withContext(Dispatchers.Main) {
                suspendCancellableCoroutine { cont ->
                    val wv = webView
                    if (wv == null) {
                        cont.resume(false)
                        return@suspendCancellableCoroutine
                    }
                    wv.evaluateJavascript(expr) { raw ->
                        if (cont.isActive) {
                            cont.resume(raw?.trim()?.equals("true", ignoreCase = true) == true)
                        }
                    }
                }
            }
        }
    }

    private suspend fun installNetworkInterceptorLocked() {
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                try {
                    if (!window.__ecourtsHookInstalled) {
                        window.__ecourtsHookInstalled = true;
                        window.__ecourtsTokenState = {
                            token: '',
                            version: 0,
                            source: 'None',
                            lastUrl: '',
                            lastStatus: 0
                        };
                        window.__ecourtsCaptureQueue = [];
                        window.__ecourtsActiveRequests = 0;
                        window.__ecourtsTotalRequests = 0;

                        window.__ecourtsWaitIdle = function(maxWaitMs, cb) {
                            var start = Date.now();
                            var quietTicks = 0;
                            var maxMs = maxWaitMs || 2000;
                            function check() {
                                if ((window.__ecourtsActiveRequests || 0) <= 0) {
                                    quietTicks++;
                                    if (quietTicks >= 2) {
                                        try { cb(); } catch (ignore) {}
                                        return;
                                    }
                                } else {
                                    quietTicks = 0;
                                }
                                if (Date.now() - start >= maxMs) {
                                    try { cb(); } catch (ignore) {}
                                    return;
                                }
                                setTimeout(check, 110);
                            }
                            check();
                        };

                        function extractTokenFromText(txt) {
                            if (!txt || typeof txt !== 'string') return '';
                            var tok = '';
                            try {
                                var trimmed = txt.trim();
                                var jsonStart = trimmed.indexOf('{');
                                if (jsonStart !== -1) {
                                    var obj = JSON.parse(trimmed.substring(jsonStart));
                                    if (obj && obj.app_token && obj.app_token !== 'undefined' && obj.app_token !== 'null') {
                                        tok = String(obj.app_token).trim();
                                    }
                                }
                            } catch (ignore) {}
                            if (!tok) {
                                var m = txt.match(/["']?app_token["']?\s*[:=]\s*["']([a-zA-Z0-9_-]{8,})["']/);
                                if (m && m[1]) tok = m[1].trim();
                            }
                            if (!tok && txt.toLowerCase().indexOf('invalid request') === -1) {
                                var qm = txt.match(/[?&]app_token=([a-zA-Z0-9_-]{8,})/);
                                if (qm && qm[1]) tok = qm[1].trim();
                            }
                            return tok;
                        }

                        function recordLiveToken(tok, src, url) {
                            if (!tok || tok === 'undefined' || tok === 'null' || tok.length < 6) return;
                            if (tok !== window.__ecourtsTokenState.token) {
                                window.__ecourtsTokenState.version++;
                            }
                            window.__ecourtsTokenState.token = tok;
                            window.__ecourtsTokenState.source = src;
                            if (url) window.__ecourtsTokenState.lastUrl = String(url);
                            try { window.app_token = tok; } catch (ignore) {}
                            var inputs = document.querySelectorAll('#app_token, input[name="app_token"]');
                            for (var i = 0; i < inputs.length; i++) {
                                inputs[i].value = tok;
                            }
                            var links = document.querySelectorAll('a[href*="app_token="]');
                            for (var j = 0; j < links.length; j++) {
                                try {
                                    links[j].href = links[j].href.replace(/([?&]app_token=)[^&#]+/, '$1' + encodeURIComponent(tok));
                                } catch (ignore) {}
                            }
                        }

                        function notifyCaptures(url, status, txt) {
                            var u = String(url || '');
                            var uLower = u.toLowerCase();
                            var remaining = [];
                            for (var i = 0; i < window.__ecourtsCaptureQueue.length; i++) {
                                var item = window.__ecourtsCaptureQueue[i];
                                var excluded = false;
                                if (Array.isArray(item.excludeSubstr)) {
                                    for (var ex = 0; ex < item.excludeSubstr.length; ex++) {
                                        var exVal = String(item.excludeSubstr[ex] || '').toLowerCase();
                                        if (exVal && uLower.indexOf(exVal) !== -1) { excluded = true; break; }
                                    }
                                }
                                var matched = false;
                                if (!excluded) {
                                    if (Array.isArray(item.matchAny) && item.matchAny.length > 0) {
                                        for (var m = 0; m < item.matchAny.length; m++) {
                                            var mv = String(item.matchAny[m] || '').toLowerCase();
                                            if (mv && uLower.indexOf(mv) !== -1) { matched = true; break; }
                                        }
                                    } else if (item.matchSubstr) {
                                        matched = uLower.indexOf(String(item.matchSubstr).toLowerCase()) !== -1;
                                    }
                                }
                                if (matched) {
                                    try { item.resolve({ url: u, status: status, text: txt || '' }); } catch (ignore) {}
                                } else {
                                    remaining.push(item);
                                }
                            }
                            window.__ecourtsCaptureQueue = remaining;
                        }

                        window.__ecourtsRemoveCaptureOwner = function(ownerId) {
                            if (!ownerId || !Array.isArray(window.__ecourtsCaptureQueue)) return;
                            window.__ecourtsCaptureQueue = window.__ecourtsCaptureQueue.filter(function(item) {
                                return item && item.ownerId !== ownerId;
                            });
                        };

                        window.__ecourtsExtractToken = extractTokenFromText;
                        window.__ecourtsRecordToken = recordLiveToken;
                        window.__ecourtsGetLiveToken = function() {
                            var el = document.getElementById('app_token') || document.querySelector('input[name="app_token"]');
                            var domTok = (el && el.value && el.value !== 'undefined' && el.value !== 'null' && el.value.length > 6)
                                ? el.value.trim() : '';
                            if (window.__ecourtsTokenState && window.__ecourtsTokenState.version > 0 && window.__ecourtsTokenState.token) {
                                if (domTok && domTok !== window.__ecourtsTokenState.token) {
                                    window.__ecourtsTokenState.token = domTok;
                                    window.__ecourtsTokenState.source = 'DOM-Sync';
                                    window.__ecourtsTokenState.version++;
                                }
                                return {
                                    token: window.__ecourtsTokenState.token,
                                    source: window.__ecourtsTokenState.source,
                                    version: window.__ecourtsTokenState.version
                                };
                            }
                            if (domTok) {
                                return { token: domTok, source: 'DOM-Input', version: window.__ecourtsTokenState.version };
                            }
                            if (typeof window.app_token === 'string' && window.app_token.length > 6 && window.app_token !== 'undefined') {
                                return { token: window.app_token.trim(), source: 'Window-Var', version: window.__ecourtsTokenState.version };
                            }
                            var links = document.querySelectorAll('a[href*="app_token="]');
                            for (var i = 0; i < links.length; i++) {
                                var m = links[i].href.match(/[?&]app_token=([a-zA-Z0-9_-]{8,})/);
                                if (m && m[1]) {
                                    return { token: m[1].trim(), source: 'DOM-Link', version: window.__ecourtsTokenState.version };
                                }
                            }
                            var htmlMatch = document.documentElement.innerHTML.match(/["']?app_token["']?\s*[:=]\s*["']([a-zA-Z0-9_-]{12,})["']/);
                            if (htmlMatch && htmlMatch[1]) {
                                return { token: htmlMatch[1].trim(), source: 'DOM-Script', version: window.__ecourtsTokenState.version };
                            }
                            return { token: '', source: 'None', version: 0 };
                        };

                        window.__ecourtsCapturedAntiBotHeaders = {};
                        window.__ecourtsParsedAntiBotHeaders = {};
                        window.__ecourtsAntiBotLoaded = false;
                        window.__ecourtsAntiBotPromise = null;

                        var ignoredCapturedHeaderSet = {
                            'accept': true,
                            'accept-encoding': true,
                            'accept-language': true,
                            'authorization': true,
                            'cache-control': true,
                            'connection': true,
                            'content-length': true,
                            'content-type': true,
                            'cookie': true,
                            'host': true,
                            'origin': true,
                            'pragma': true,
                            'referer': true,
                            'user-agent': true,
                            'x-requested-with': true
                        };

                        function isDistrictPortalHost() {
                            try {
                                return (location.hostname || '').toLowerCase().indexOf('services.ecourts.gov.in') !== -1;
                            } catch (e) {
                                return false;
                            }
                        }

                        function parseComponentsJsAntiBot(jsText) {
                            var out = {};
                            if (!jsText || typeof jsText !== 'string') return out;
                            var dm = jsText.match(/(?:var|let|const)\s+delimeter\s*=\s*["']([^"']+)["']/);
                            var secret = (dm && dm[1]) ? dm[1].trim() : ((typeof window.delimeter === 'string' && window.delimeter.trim()) ? window.delimeter.trim() : '');
                            var blockRe = /headers\s*:\s*\{([^{}]*)\}/g;
                            var entryRe = /(?:["']([A-Za-z0-9_-]+)["']|([A-Za-z_][A-Za-z0-9_-]*))\s*:\s*(?:["']([^"']*)["']|([A-Za-z_][A-Za-z0-9_]*))/g;
                            var bm;
                            var foundSpec = null;
                            while ((bm = blockRe.exec(jsText)) !== null) {
                                var block = bm[1] || '';
                                var spec = {};
                                var hasSecretRef = false;
                                var em;
                                entryRe.lastIndex = 0;
                                while ((em = entryRe.exec(block)) !== null) {
                                    var key = (em[1] || em[2] || '').trim();
                                    var lit = em[3];
                                    var ident = (em[4] || '').trim();
                                    if (!key) continue;
                                    if (!ident) {
                                        spec[key] = lit || '';
                                    } else if (ident === 'delimeter') {
                                        spec[key] = null;
                                        hasSecretRef = true;
                                    }
                                }
                                if (hasSecretRef) {
                                    foundSpec = spec;
                                    break;
                                }
                            }
                            if (foundSpec) {
                                Object.keys(foundSpec).forEach(function(k) {
                                    var v = (foundSpec[k] === null) ? secret : foundSpec[k];
                                    if (v) out[k] = v;
                                });
                            } else if (secret) {
                                out['delimeter'] = secret;
                                out['Xgy786trbsd7y'] = secret;
                            }
                            return out;
                        }

                        function getEffectiveAntiBotHeaders() {
                            var merged = {};
                            var parsed = window.__ecourtsParsedAntiBotHeaders || {};
                            Object.keys(parsed).forEach(function(k) {
                                if (parsed[k]) merged[k] = parsed[k];
                            });
                            var captured = window.__ecourtsCapturedAntiBotHeaders || {};
                            Object.keys(captured).forEach(function(k) {
                                if (captured[k]) merged[k] = captured[k];
                            });
                            if (Object.keys(merged).length === 0 && typeof window.delimeter === 'string' && window.delimeter.trim()) {
                                var sec = window.delimeter.trim();
                                merged['delimeter'] = sec;
                                merged['Xgy786trbsd7y'] = sec;
                            }
                            return merged;
                        }

                        window.__ecourtsGetAntiBotHeaders = getEffectiveAntiBotHeaders;

                        var rawOrigFetch = (typeof window.fetch === 'function') ? window.fetch.bind(window) : null;

                        function resolveComponentsJsUrl(forceBust) {
                            var src = 'js/components.js';
                            try {
                                var scripts = document.querySelectorAll('script[src*="components.js"]');
                                for (var i = 0; i < scripts.length; i++) {
                                    var s = scripts[i].getAttribute('src') || scripts[i].src || '';
                                    if (s) { src = s; break; }
                                }
                            } catch (ignore) {}
                            if (forceBust) {
                                var sep = src.indexOf('?') !== -1 ? '&' : '?';
                                src = src + sep + '_cb=' + Date.now();
                            }
                            return src;
                        }

                        function fetchWithTimeout(fetchFn, input, init, timeoutMs) {
                            var ms = timeoutMs || 9000;
                            var nextInit = {};
                            if (init) {
                                Object.keys(init).forEach(function(k) { nextInit[k] = init[k]; });
                            }
                            var ctrl = (typeof AbortController === 'function') ? new AbortController() : null;
                            if (ctrl && !nextInit.signal) {
                                nextInit.signal = ctrl.signal;
                            }
                            return new Promise(function(resolve, reject) {
                                var settled = false;
                                var t = setTimeout(function() {
                                    if (settled) return;
                                    settled = true;
                                    try { if (ctrl) ctrl.abort(); } catch (ignore) {}
                                    reject(new Error('Fetch timed out after ' + ms + 'ms'));
                                }, ms);
                                Promise.resolve(fetchFn(input, nextInit)).then(function(res) {
                                    if (settled) return;
                                    settled = true;
                                    clearTimeout(t);
                                    resolve(res);
                                }, function(err) {
                                    if (settled) return;
                                    settled = true;
                                    clearTimeout(t);
                                    reject(err);
                                });
                            });
                        }

                        function readResponseTextWithTimeout(resp, timeoutMs) {
                            var ms = timeoutMs || 4500;
                            return new Promise(function(resolve, reject) {
                                var settled = false;
                                var t = setTimeout(function() {
                                    if (settled) return;
                                    settled = true;
                                    reject(new Error('Response read timed out'));
                                }, ms);
                                resp.clone().text().then(function(txt) {
                                    if (settled) return;
                                    settled = true;
                                    clearTimeout(t);
                                    resolve(txt);
                                }, function(err) {
                                    if (settled) return;
                                    settled = true;
                                    clearTimeout(t);
                                    reject(err);
                                });
                            });
                        }

                        function ensureAntiBotHeaders(forceRefresh) {
                            if (!isDistrictPortalHost() || !rawOrigFetch) {
                                return Promise.resolve(getEffectiveAntiBotHeaders());
                            }
                            var existing = getEffectiveAntiBotHeaders();
                            if (!forceRefresh && window.__ecourtsAntiBotLoaded && Object.keys(existing).length > 0) {
                                return Promise.resolve(existing);
                            }
                            if (!forceRefresh && window.__ecourtsAntiBotPromise) {
                                return window.__ecourtsAntiBotPromise;
                            }
                            if (forceRefresh) {
                                window.__ecourtsCapturedAntiBotHeaders = {};
                            }
                            var url = resolveComponentsJsUrl(!!forceRefresh);
                            var p = fetchWithTimeout(rawOrigFetch, url, {
                                method: 'GET',
                                credentials: 'include',
                                cache: 'no-store'
                            }, 4500).then(function(r) {
                                return r.ok ? r.text() : '';
                            }).then(function(jsText) {
                                var parsed = parseComponentsJsAntiBot(jsText);
                                if (Object.keys(parsed).length > 0) {
                                    window.__ecourtsParsedAntiBotHeaders = parsed;
                                    window.__ecourtsAntiBotLoaded = true;
                                }
                                window.__ecourtsAntiBotPromise = null;
                                return getEffectiveAntiBotHeaders();
                            }).catch(function() {
                                window.__ecourtsAntiBotPromise = null;
                                return getEffectiveAntiBotHeaders();
                            });
                            window.__ecourtsAntiBotPromise = p;
                            return p;
                        }

                        window.__ecourtsEnsureAntiBotHeaders = ensureAntiBotHeaders;

                        var origOpen = XMLHttpRequest.prototype.open;
                        var origSend = XMLHttpRequest.prototype.send;
                        var origSetRequestHeader = XMLHttpRequest.prototype.setRequestHeader;
                        XMLHttpRequest.prototype.open = function(method, url) {
                            this.__ecUrl = String(url || '');
                            return origOpen.apply(this, arguments);
                        };
                        XMLHttpRequest.prototype.setRequestHeader = function(name, value) {
                            try {
                                var n = String(name || '').trim();
                                var v = String(value || '').trim();
                                if (n && v && !ignoredCapturedHeaderSet[n.toLowerCase()] && isDistrictPortalHost()) {
                                    window.__ecourtsCapturedAntiBotHeaders[n] = v;
                                    window.__ecourtsAntiBotLoaded = true;
                                }
                            } catch (ignore) {}
                            return origSetRequestHeader.apply(this, arguments);
                        };
                        XMLHttpRequest.prototype.send = function(body) {
                            var xhr = this;
                            var counted = false;
                            var urlStr = xhr.__ecUrl || '';
                            var releaseTimer = null;
                            function releaseXhrActive() {
                                if (releaseTimer) { clearTimeout(releaseTimer); releaseTimer = null; }
                                if (counted) {
                                    window.__ecourtsActiveRequests = Math.max(0, (window.__ecourtsActiveRequests || 1) - 1);
                                    counted = false;
                                }
                            }
                            if (urlStr.indexOf('securimage') === -1) {
                                counted = true;
                                window.__ecourtsActiveRequests = (window.__ecourtsActiveRequests || 0) + 1;
                                window.__ecourtsTotalRequests = (window.__ecourtsTotalRequests || 0) + 1;
                                releaseTimer = setTimeout(releaseXhrActive, 11000);
                            }
                            xhr.addEventListener('load', function() {
                                try {
                                    var txt = '';
                                    if (xhr.responseType === '' || xhr.responseType === 'text') {
                                        txt = xhr.responseText || '';
                                    } else if (xhr.responseType === 'json' && xhr.response != null) {
                                        txt = JSON.stringify(xhr.response);
                                    }
                                    window.__ecourtsTokenState.lastUrl = xhr.__ecUrl || '';
                                    window.__ecourtsTokenState.lastStatus = xhr.status || 0;
                                    var tok = extractTokenFromText(txt);
                                    if (tok) {
                                        recordLiveToken(tok, 'XHR-Live', xhr.__ecUrl);
                                    }
                                    notifyCaptures(xhr.__ecUrl, xhr.status || 0, txt);
                                } catch (ignore) {}
                            });
                            xhr.addEventListener('loadend', releaseXhrActive);
                            return origSend.apply(this, arguments);
                        };

                        function buildMergedFetchInit(origInit, antiBotMap, updateBodyToken) {
                            var nextInit = {};
                            if (origInit) {
                                Object.keys(origInit).forEach(function(k) { nextInit[k] = origInit[k]; });
                            }
                            var hdrs = {};
                            if (origInit && origInit.headers) {
                                if (typeof origInit.headers.forEach === 'function') {
                                    origInit.headers.forEach(function(v, k) { hdrs[k] = v; });
                                } else {
                                    Object.keys(origInit.headers).forEach(function(k) { hdrs[k] = origInit.headers[k]; });
                                }
                            }
                            Object.keys(antiBotMap || {}).forEach(function(k) {
                                if (antiBotMap[k]) hdrs[k] = antiBotMap[k];
                            });
                            nextInit.headers = hdrs;
                            if (updateBodyToken && typeof nextInit.body === 'string') {
                                var latestTok = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken().token : '';
                                if (latestTok) {
                                    if (/(?:^|&)app_token=/.test(nextInit.body)) {
                                        nextInit.body = nextInit.body.replace(/((?:^|&)app_token=)[^&]*/, '$1' + encodeURIComponent(latestTok));
                                    } else {
                                        nextInit.body = nextInit.body + '&app_token=' + encodeURIComponent(latestTok);
                                    }
                                }
                            }
                            return nextInit;
                        }

                        if (typeof window.fetch === 'function') {
                            var origFetch = window.fetch.bind(window);
                            window.fetch = function(input, init) {
                                var urlStr = (typeof input === 'string') ? input : (input && input.url ? input.url : '');
                                var methodStr = (init && init.method) ? String(init.method).toUpperCase() : 'GET';
                                var isDistrictAjaxPost = isDistrictPortalHost() &&
                                    methodStr === 'POST' &&
                                    urlStr.indexOf('?p=') !== -1 &&
                                    urlStr.indexOf('securimage') === -1 &&
                                    urlStr.indexOf('components.js') === -1;
                                var counted = urlStr.indexOf('securimage') === -1 && urlStr.indexOf('components.js') === -1;
                                var safetyReleaseTimer = null;
                                function releaseActive() {
                                    if (safetyReleaseTimer) { clearTimeout(safetyReleaseTimer); safetyReleaseTimer = null; }
                                    if (counted) {
                                        window.__ecourtsActiveRequests = Math.max(0, (window.__ecourtsActiveRequests || 1) - 1);
                                        counted = false;
                                    }
                                }
                                if (counted) {
                                    window.__ecourtsActiveRequests = (window.__ecourtsActiveRequests || 0) + 1;
                                    window.__ecourtsTotalRequests = (window.__ecourtsTotalRequests || 0) + 1;
                                    safetyReleaseTimer = setTimeout(releaseActive, 11000);
                                }

                                if (isDistrictAjaxPost) {
                                    return ensureAntiBotHeaders(false).then(function(antiBotMap) {
                                        var beforeSnap = JSON.stringify(antiBotMap || {});
                                        var mergedInit = buildMergedFetchInit(init, antiBotMap, false);
                                        return fetchWithTimeout(origFetch, input, mergedInit, 9000).then(function(resp) {
                                            var ct = (resp.headers && resp.headers.get('content-type')) || '';
                                            if (ct.indexOf('image/') !== -1 || ct.indexOf('pdf') !== -1 || ct.indexOf('octet-stream') !== -1) {
                                                releaseActive();
                                                return resp;
                                            }
                                            return readResponseTextWithTimeout(resp, 4500).then(function(txt) {
                                                var tok = extractTokenFromText(txt);
                                                if (tok) recordLiveToken(tok, 'Fetch-Live', urlStr);
                                                var lowerTxt = String(txt || '').toLowerCase();
                                                if (lowerTxt.indexOf('invalid request') !== -1) {
                                                    return ensureAntiBotHeaders(true).then(function(refreshedMap) {
                                                        var afterSnap = JSON.stringify(refreshedMap || {});
                                                        if (Object.keys(refreshedMap || {}).length > 0 && (afterSnap !== beforeSnap || !!tok)) {
                                                            var retryInit = buildMergedFetchInit(init, refreshedMap, true);
                                                            return fetchWithTimeout(origFetch, input, retryInit, 8500).then(function(retryResp) {
                                                                return readResponseTextWithTimeout(retryResp, 4500).then(function(retryTxt) {
                                                                    var retryTok = extractTokenFromText(retryTxt);
                                                                    if (retryTok) recordLiveToken(retryTok, 'Fetch-Live', urlStr);
                                                                    notifyCaptures(urlStr, retryResp.status || 0, retryTxt);
                                                                    releaseActive();
                                                                    return retryResp;
                                                                }).catch(function() {
                                                                    releaseActive();
                                                                    return retryResp;
                                                                });
                                                            }).catch(function() {
                                                                notifyCaptures(urlStr, resp.status || 0, txt);
                                                                releaseActive();
                                                                return resp;
                                                            });
                                                        }
                                                        notifyCaptures(urlStr, resp.status || 0, txt);
                                                        releaseActive();
                                                        return resp;
                                                    });
                                                }
                                                notifyCaptures(urlStr, resp.status || 0, txt);
                                                releaseActive();
                                                return resp;
                                            }).catch(function() {
                                                releaseActive();
                                                return resp;
                                            });
                                        });
                                    }).catch(function(err) {
                                        releaseActive();
                                        throw err;
                                    });
                                }

                                return fetchWithTimeout(origFetch, input, init, 10000).then(function(resp) {
                                    try {
                                        var ct = (resp.headers && resp.headers.get('content-type')) || '';
                                        if (ct.indexOf('image/') === -1 && ct.indexOf('pdf') === -1 && ct.indexOf('octet-stream') === -1) {
                                            readResponseTextWithTimeout(resp, 4500).then(function(txt) {
                                                var tok = extractTokenFromText(txt);
                                                if (tok) recordLiveToken(tok, 'Fetch-Live', urlStr);
                                                notifyCaptures(urlStr, resp.status || 0, txt);
                                            }).catch(function() {}).finally(releaseActive);
                                        } else {
                                            releaseActive();
                                        }
                                    } catch (ignore) {
                                        releaseActive();
                                    }
                                    return resp;
                                }, function(err) {
                                    releaseActive();
                                    throw err;
                                });
                            };
                        }

                        var initInfo = window.__ecourtsGetLiveToken();
                        if (initInfo && initInfo.token) {
                            window.__ecourtsTokenState.token = initInfo.token;
                            window.__ecourtsTokenState.source = initInfo.source;
                        }
                    }
                    var warmSent = false;
                    function sendWarmResult(antiBot) {
                        if (warmSent) return;
                        warmSent = true;
                        var latest = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({
                            ok: true,
                            appToken: latest.token || '',
                            tokenSource: latest.source || 'None',
                            tokenVersion: latest.version || 0,
                            antiBotHeaders: antiBot || (window.__ecourtsGetAntiBotHeaders ? window.__ecourtsGetAntiBotHeaders() : {})
                        }));
                    }
                    var warmTimer = setTimeout(function() { sendWarmResult(null); }, 4800);
                    var warmPromise = (typeof window.__ecourtsEnsureAntiBotHeaders === 'function')
                        ? window.__ecourtsEnsureAntiBotHeaders(false)
                        : Promise.resolve({});
                    warmPromise.then(function(antiBot) {
                        clearTimeout(warmTimer);
                        sendWarmResult(antiBot);
                    }).catch(function() {
                        clearTimeout(warmTimer);
                        sendWarmResult(null);
                    });
                } catch (e) {
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(e) }));
                }
            })();
        """.trimIndent()
        runCatching { executeJs(js, timeoutMs = 8_000L) }
    }

    private suspend fun readTokenMetaLocked(route: ECourtsPortalRoute): WebViewTokenMeta {
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                var di = document.getElementById('causelist_date') || document.querySelector('input[name="causelist_date"]');
                var serverToday = di ? ((di.getAttribute('value') || di.defaultValue || di.value || '').trim()) : '';
                var antiBot = window.__ecourtsGetAntiBotHeaders ? window.__ecourtsGetAntiBotHeaders() : {};
                ECourtsAndroidBridge.onResult(reqId, JSON.stringify({
                    ok: true,
                    appToken: tInfo.token || '',
                    tokenSource: tInfo.source || 'None',
                    tokenVersion: tInfo.version || 0,
                    serverTodayDisplay: serverToday,
                    antiBotHeaders: antiBot
                }));
            })();
        """.trimIndent()
        val obj = runCatching { JSONObject(executeJs(js, timeoutMs = 4_000L)) }.getOrNull()
        return if (obj != null) extractMetaFromJson(route, obj) else WebViewTokenMeta(activeRoute = route)
    }

    private fun extractMetaFromJson(route: ECourtsPortalRoute, obj: JSONObject): WebViewTokenMeta {
        val antiBotMap = linkedMapOf<String, String>()
        val hdrObj = obj.optJSONObject("antiBotHeaders")
        if (hdrObj != null) {
            val iter = hdrObj.keys()
            while (iter.hasNext()) {
                val k = iter.next()
                val v = hdrObj.optString(k).trim()
                if (k.isNotBlank() && v.isNotBlank()) {
                    antiBotMap[k] = v
                }
            }
        }
        return WebViewTokenMeta(
            appToken = obj.optString("appToken").trim(),
            tokenSource = obj.optString("tokenSource", "None").ifBlank { "None" },
            tokenVersion = obj.optInt("tokenVersion", 0),
            cookieHeader = getCookiesForRoute(route),
            activeRoute = route,
            serverTodayDisplay = obj.optString("serverTodayDisplay").trim(),
            antiBotHeaders = antiBotMap
        )
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun getOrCreateWebViewOnMain(): WebView {
        webView?.let { return it }
        val wv = WebView(appContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.loadsImagesAutomatically = true
            settings.blockNetworkImage = false
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            addJavascriptInterface(JsBridge(), "ECourtsAndroidBridge")
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (url.isNullOrBlank() || url.equals("about:blank", ignoreCase = true)) {
                        return
                    }
                    CookieManager.getInstance().flush()
                    val cont = pageLoadContinuation
                    pageLoadContinuation = null
                    cont?.resume(Unit)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true && error?.errorCode != WebViewClient.ERROR_UNKNOWN) {
                        val cont = pageLoadContinuation
                        pageLoadContinuation = null
                        cont?.resumeWithException(
                            IOException("WebView page load failed: ${error?.description ?: "Network error"}")
                        )
                    }
                }
            }
        }
        webView = wv
        return wv
    }

    private suspend fun executeJs(scriptTemplate: String, timeoutMs: Long = JS_CALL_TIMEOUT_MS): String =
        try {
            withTimeout(timeoutMs) {
                val reqId = UUID.randomUUID().toString()
                val finalScript = scriptTemplate.replace("%REQ_ID%", JSONObject.quote(reqId))
                withContext(Dispatchers.Main) {
                    suspendCancellableCoroutine { cont ->
                        val wv = webView
                        if (wv == null) {
                            cont.resumeWithException(IOException("Headless WebView is not initialized."))
                            return@suspendCancellableCoroutine
                        }
                        pendingCallbacks[reqId] = cont
                        cont.invokeOnCancellation { pendingCallbacks.remove(reqId) }
                        wv.evaluateJavascript(finalScript, null)
                    }
                }
            }
        } catch (t: TimeoutCancellationException) {
            throw SocketTimeoutException("Official eCourts browser request timed out after ${timeoutMs / 1000}s.")
        }

    private fun parseRawTextIntoDropdown(
        route: ECourtsPortalRoute,
        raw: WebViewRawPayload,
        includeHeaders: Boolean
    ): WebViewDropdownPayload {
        val rawText = raw.rawText.trim()
        if (rawText.isBlank()) {
            return WebViewDropdownPayload(
                options = emptyList(),
                meta = raw.meta,
                diagnostic = "empty-raw"
            )
        }
        val token = raw.appToken.ifBlank { ECourtsHtmlParser.extractAppToken(rawText).orEmpty() }
        val updatedMeta = raw.meta.copy(appToken = token)
        val parsedOptions = if (route.tier == CourtTier.HIGH_COURT) {
            ECourtsHtmlParser.parseHighCourtOptionResponse(rawText, includeHeaders = includeHeaders)
        } else {
            val htmlSnippet = extractHtmlFromPossibleJson(rawText)
            ECourtsHtmlParser.parseSelectOptions(htmlSnippet, includeHeaders = includeHeaders)
        }
        return WebViewDropdownPayload(
            options = parsedOptions,
            meta = updatedMeta,
            diagnostic = "fetch:${parsedOptions.size}"
        )
    }

    private fun parseBridgeResponse(
        route: ECourtsPortalRoute,
        payloadJson: String,
        includeHeaders: Boolean
    ): WebViewDropdownPayload {
        val obj = JSONObject(payloadJson)
        if (!obj.optBoolean("ok", false)) {
            throw IOException(obj.optString("error", "Headless eCourts bridge request failed."))
        }
        var meta = extractMetaFromJson(route, obj)

        // 1. Structured options read directly from live DOM <select>
        val optionsArr: JSONArray? = obj.optJSONArray("options")
        if (optionsArr != null && optionsArr.length() > 0) {
            val out = mutableListOf<ECourtsOption>()
            val seen = mutableSetOf<String>()
            for (i in 0 until optionsArr.length()) {
                val item = optionsArr.optJSONObject(i) ?: continue
                val code = item.optString("code").trim()
                val label = ECourtsHtmlParser.unescapeInline(item.optString("label"))
                val disabled = item.optBoolean("disabled", false)
                if (label.isBlank()) continue
                val lower = label.lowercase()
                val isPlaceholder = lower.startsWith("select ") ||
                    lower == "select" ||
                    lower == "--select--" ||
                    lower == "all" ||
                    (code == "0" && !disabled && !label.startsWith("-"))
                if (isPlaceholder) continue
                val isHeader = disabled || code.isBlank() || code == "0" || label.startsWith("---")
                if (isHeader) {
                    if (includeHeaders && seen.add("H:$label")) {
                        out.add(ECourtsOption(code = "", label = label, isHeader = true))
                    }
                } else if (seen.add("$code|$label")) {
                    out.add(ECourtsOption(code = code, label = label, isHeader = false))
                }
            }
            if (out.isNotEmpty()) {
                return WebViewDropdownPayload(
                    options = out,
                    meta = meta,
                    diagnostic = "dom:${out.size}"
                )
            }
        }

        // 2. Raw text / JSON returned from same-origin fetch()
        val rawText = obj.optString("rawText").ifBlank { obj.optString("html") }.trim()
        if (rawText.isBlank()) {
            return WebViewDropdownPayload(
                options = emptyList(),
                meta = meta,
                diagnostic = "empty-raw"
            )
        }

        if (meta.appToken.isBlank()) {
            val extracted = ECourtsHtmlParser.extractAppToken(rawText).orEmpty()
            if (extracted.isNotBlank()) meta = meta.copy(appToken = extracted)
        }

        val parsedOptions = if (route.tier == CourtTier.HIGH_COURT) {
            ECourtsHtmlParser.parseHighCourtOptionResponse(rawText, includeHeaders = includeHeaders)
        } else {
            val htmlSnippet = extractHtmlFromPossibleJson(rawText)
            ECourtsHtmlParser.parseSelectOptions(htmlSnippet, includeHeaders = includeHeaders)
        }

        Log.d(
            TAG,
            "Bridge parsed ${parsedOptions.size} option(s) on ${route.label}, tokenSrc=${meta.tokenSource}, v=${meta.tokenVersion}"
        )
        return WebViewDropdownPayload(
            options = parsedOptions,
            meta = meta,
            diagnostic = "fetch:${parsedOptions.size}"
        )
    }

    private fun extractHtmlFromPossibleJson(rawText: String): String {
        val (html, _) = ECourtsLiveClient.extractDropdownHtmlFromPayload(
            rawText,
            "dist_list", "district_list", "complex_list", "cause_list",
            "court_list", "casetype_list", "case_type_list", "police_st_list",
            "police_station_list", "act_list", "data_list", "con", "html"
        )
        return html
    }
}
