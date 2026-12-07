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
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "ECourtsWebViewBridge"
private const val PAGE_LOAD_TIMEOUT_MS = 35_000L
private const val JS_CALL_TIMEOUT_MS = 30_000L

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
    )
}

data class WebViewTokenMeta(
    val appToken: String = "",
    val tokenSource: String = "None",
    val tokenVersion: Int = 0,
    val cookieHeader: String = "",
    val activeRoute: ECourtsPortalRoute? = null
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
    private val pendingCallbacks = ConcurrentHashMap<String, CancellableContinuation<String>>()

    private var webView: WebView? = null
    private var loadedRoute: ECourtsPortalRoute? = null
    private var pageReady: Boolean = false
    @Volatile
    private var pageLoadContinuation: CancellableContinuation<Unit>? = null

    private inner class JsBridge {
        @JavascriptInterface
        fun onResult(requestId: String, payloadJson: String) {
            val cont = pendingCallbacks.remove(requestId)
            if (cont != null && cont.isActive) {
                runCatching { cont.resume(payloadJson) }
            }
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
        ensureRouteLoadedLocked(route, forceReload = false)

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
                    var stateSel = document.getElementById('sess_state_code');
                    var distSel = document.getElementById('sess_dist_code');
                    var compSel = document.getElementById('court_complex_code');
                    if (stateSel) { ensureOpt(stateSel, $safeState); stateSel.value = $safeState; }
                    if (distSel) { ensureOpt(distSel, $safeDist); distSel.value = $safeDist; }
                    if (compSel) { ensureOpt(compSel, $safeRawComplex); compSel.value = $safeRawComplex; }

                    var found = findTargetPane();
                    var pane = found.pane || document;
                    var tabEl = found.tabEl;
                    // Only click the tab if it is NOT already active (avoid mid-submit token/CAPTCHA resets)
                    if (tabEl && !tabEl.classList.contains('active')) {
                        try { tabEl.click(); } catch (ignore) {}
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
                            el.value = val;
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
                            inp.value = capVal;
                            filledCap = true;
                        }
                    }
                    if (!filledCap) {
                        var anyCap = document.querySelector('input[id*="captcha"], input[name*="captcha"]');
                        if (anyCap) anyCap.value = capVal;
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

                    // 5. Find the real submit button inside active pane FIRST, then explicit selectors / native functions
                    var chosenBtn = null;
                    if (pane !== document && pane.querySelector) {
                        chosenBtn = pane.querySelector('button[onclick*="submit"], input[type="button"][onclick*="submit"], button.btn-primary, button[type="submit"]');
                    }
                    if (!chosenBtn) {
                        var btnSelectors = $submitBtnsJson;
                        for (var b = 0; b < btnSelectors.length; b++) {
                            var candidate = document.querySelector(btnSelectors[b]);
                            if (candidate) { chosenBtn = candidate; break; }
                        }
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
                        function triggerFallbackIfNoNetwork() {
                            if (done || fallbackTriggered) return;
                            var modalMsg = readVisibleValidationModal();
                            if (modalMsg) {
                                finish({ ok: true, rawText: '', alertMessage: modalMsg, viaNative: true });
                                return;
                            }
                            var nowReq = (window.__ecourtsTotalRequests || 0);
                            if (nowReq > prevTotalReq) {
                                // A real XHR fired; give it a moment more rather than double-submitting
                                fallbackTriggered = true;
                                setTimeout(function() {
                                    if (!done) fallbackFetch(pane);
                                }, 1800);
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
                                finish({ ok: true, rawText: '', alertMessage: cleaned, viaNative: true });
                            } else {
                                triggerFallbackIfNoNetwork();
                            }
                        };

                        function readRenderedResultsDom() {
                            var resultIds = ['dispTable', 'res_party', 'showList1', 'showList2', 'showList', 'res_case', 'res_filing', 'res_fir', 'res_adv', 'res_act', 'res_casetype', 'res_caveat'];
                            for (var ri = 0; ri < resultIds.length; ri++) {
                                var rEl = document.getElementById(resultIds[ri]);
                                if (rEl) {
                                    var rHtml = rEl.innerHTML || '';
                                    if (rHtml.length > 80 && (rHtml.toLowerCase().indexOf('viewhistory') !== -1 || rHtml.toLowerCase().indexOf('<tr') !== -1)) {
                                        return rHtml;
                                    }
                                }
                            }
                            return '';
                        }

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
                                    lower.indexOf('case details') !== -1;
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
                function finish(obj) {
                    if (done) return;
                    done = true;
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = obj.appToken || tInfo.token || '';
                    obj.tokenSource = tInfo.source || 'None';
                    obj.tokenVersion = tInfo.version || 0;
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                }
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
                        function runFetch() {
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
                                var domNow = readDistOptions();
                                if (countValid(domNow) > 0 && (!txt || txt.toLowerCase().indexOf('<option') === -1)) {
                                    finish({ ok: true, options: domNow });
                                } else {
                                    finish({ ok: true, rawText: txt });
                                }
                            }).catch(function(err) {
                                var domNow = readDistOptions();
                                if (countValid(domNow) > 0) {
                                    finish({ ok: true, options: domNow });
                                } else {
                                    finish({ ok: false, error: 'Fetch failed: ' + String(err) });
                                }
                            });
                        }
                        if (window.__ecourtsWaitIdle) {
                            window.__ecourtsWaitIdle(1600, function() {
                                var domNow = readDistOptions();
                                if (countValid(domNow) > 0) {
                                    finish({ ok: true, options: domNow });
                                } else {
                                    runFetch();
                                }
                            });
                        } else {
                            runFetch();
                        }
                    }

                    if (stateSel && distSel) {
                        distSel.innerHTML = '<option value="0">Select District</option>';
                        stateSel.value = $safeState;
                        var prevReqCount = window.__ecourtsTotalRequests || 0;
                        try {
                            if (typeof fillDistrict === 'function') {
                                fillDistrict($safeState);
                            } else if (window.jQuery) {
                                window.jQuery(stateSel).val($safeState).trigger('change');
                            } else {
                                stateSel.dispatchEvent(new Event('change', { bubbles: true }));
                            }
                        } catch (ignore) {
                            stateSel.dispatchEvent(new Event('change', { bubbles: true }));
                        }

                        var attempts = 0;
                        var timer = setInterval(function() {
                            attempts++;
                            var opts = readDistOptions();
                            if (countValid(opts) > 0) {
                                clearInterval(timer);
                                finish({ ok: true, options: opts });
                                return;
                            }
                            var activeReq = window.__ecourtsActiveRequests || 0;
                            var maxAttempts = activeReq > 0 ? 60 : 44;
                            // If nothing fired any XHR after 2s, try change event once
                            if (attempts === 8 && (window.__ecourtsTotalRequests || 0) === prevReqCount) {
                                try { stateSel.dispatchEvent(new Event('change', { bubbles: true })); } catch (ignore) {}
                            }
                            if (attempts >= maxAttempts) {
                                clearInterval(timer);
                                fallbackFetch();
                            }
                        }, 250);
                    } else {
                        fallbackFetch();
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
                var params = new URLSearchParams();
                params.append('action_code', 'fillBench');
                params.append('state_code', $safeState);
                params.append('ajax_req', 'true');
                fetch('cases_qry/index_qry.php', {
                    method: 'POST',
                    credentials: 'include',
                    headers: {
                        'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                        'X-Requested-With': 'XMLHttpRequest'
                    },
                    body: params.toString()
                }).then(function(r) { return r.text(); }).then(function(txt) {
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, rawText: txt, appToken: '', tokenSource: 'None', tokenVersion: 0 }));
                }).catch(function(err) {
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(err) }));
                });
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
                function finish(obj) {
                    if (done) return;
                    done = true;
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = obj.appToken || tInfo.token || '';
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

                    function hasValidComplexOptionHtml(txt) {
                        if (!txt || typeof txt !== 'string') return false;
                        var matches = txt.match(/<option[^>]*value\s*=\s*['"]?([^'"\s>]+)['"]?[^>]*>/gi) || [];
                        var valid = 0;
                        for (var i = 0; i < matches.length; i++) {
                            var m = matches[i].match(/value\s*=\s*['"]?([^'"\s>]+)['"]?/i);
                            if (m && m[1] && m[1] !== '0' && m[1] !== '') valid++;
                        }
                        return valid > 0;
                    }

                    function postComplexFetch(allowPrimeDistrict) {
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
                            var domNow = readCompOptions();
                            if (countValid(domNow) > 0 && !hasValidComplexOptionHtml(txt)) {
                                finish({ ok: true, options: domNow });
                                return;
                            }
                            if (!hasValidComplexOptionHtml(txt) && allowPrimeDistrict) {
                                // Re-prime PHP session state_code via fillDistrict, then retry fillcomplex with rotated token
                                var t2 = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                                var dp = new URLSearchParams();
                                dp.append('state_code', $safeState);
                                dp.append('ajax_req', 'true');
                                if (t2.token) dp.append('app_token', t2.token);
                                fetch('?p=casestatus/fillDistrict', {
                                    method: 'POST',
                                    credentials: 'include',
                                    headers: {
                                        'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                                        'X-Requested-With': 'XMLHttpRequest'
                                    },
                                    body: dp.toString()
                                }).then(function(r2) { return r2.text(); }).then(function(dtxt) {
                                    if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                                        var fresh2 = window.__ecourtsExtractToken(dtxt);
                                        if (fresh2) window.__ecourtsRecordToken(fresh2, 'Fetch-Live', '?p=casestatus/fillDistrict');
                                    }
                                    postComplexFetch(false);
                                }).catch(function() {
                                    finish({ ok: true, rawText: txt });
                                });
                            } else {
                                finish({ ok: true, rawText: txt });
                            }
                        }).catch(function(err) {
                            var domNow = readCompOptions();
                            if (countValid(domNow) > 0) {
                                finish({ ok: true, options: domNow });
                            } else {
                                finish({ ok: false, error: 'Fetch failed: ' + String(err) });
                            }
                        });
                    }

                    function fallbackFetch() {
                        if (window.__ecourtsWaitIdle) {
                            window.__ecourtsWaitIdle(1600, function() {
                                var domNow = readCompOptions();
                                if (countValid(domNow) > 0) {
                                    finish({ ok: true, options: domNow });
                                } else {
                                    postComplexFetch(true);
                                }
                            });
                        } else {
                            postComplexFetch(true);
                        }
                    }

                    if (stateSel && distSel && compSel) {
                        ensureOpt(stateSel, $safeState);
                        stateSel.value = $safeState;
                        ensureOpt(distSel, $safeDist);
                        distSel.value = $safeDist;
                        compSel.innerHTML = '<option value="0">Select Court Complex</option>';
                        var prevReqCount = window.__ecourtsTotalRequests || 0;
                        try {
                            if (typeof fillCourtComplex === 'function') {
                                fillCourtComplex($safeDist);
                            } else if (typeof fillcomplex === 'function') {
                                fillcomplex($safeDist);
                            } else if (window.jQuery) {
                                window.jQuery(distSel).val($safeDist).trigger('change');
                            } else {
                                distSel.dispatchEvent(new Event('change', { bubbles: true }));
                            }
                        } catch (ignore) {
                            distSel.dispatchEvent(new Event('change', { bubbles: true }));
                        }

                        var attempts = 0;
                        var timer = setInterval(function() {
                            attempts++;
                            var opts = readCompOptions();
                            if (countValid(opts) > 0) {
                                clearInterval(timer);
                                finish({ ok: true, options: opts });
                                return;
                            }
                            var activeReq = window.__ecourtsActiveRequests || 0;
                            var maxAttempts = activeReq > 0 ? 60 : 44;
                            if (attempts === 8 && (window.__ecourtsTotalRequests || 0) === prevReqCount) {
                                try {
                                    if (window.jQuery) window.jQuery(distSel).val($safeDist).trigger('change');
                                    else distSel.dispatchEvent(new Event('change', { bubbles: true }));
                                } catch (ignore) {}
                            }
                            if (attempts >= maxAttempts) {
                                clearInterval(timer);
                                fallbackFetch();
                            }
                        }, 250);
                    } else {
                        fallbackFetch();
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
        val complexOnly = JSONObject.quote(parts.getOrElse(0) { complexRawCode }.trim())
        val estPart = parts.getOrElse(1) { "" }.trim()
        val estFlag = parts.getOrElse(2) { "" }.trim().uppercase()
        val primaryEstCode = JSONObject.quote(if (estFlag == "N" || estPart.isBlank()) "null" else estPart)
        val secondaryEstCode = JSONObject.quote(if (estFlag == "N") "" else estPart)

        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                function finish(obj) {
                    if (done) return;
                    done = true;
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = obj.appToken || tInfo.token || '';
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

                function readCourtOptions() {
                    var s = document.getElementById('CL_court_no') || document.querySelector('select[name="CL_court_no"]');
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

                function doFetch(estVal, retryWithAlt) {
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                    var sp = new URLSearchParams();
                    sp.append('state_code', $safeState);
                    sp.append('dist_code', $safeDist);
                    sp.append('court_complex_code', $complexOnly);
                    sp.append('est_code', estVal);
                    sp.append('search_act', 'undefined');
                    sp.append('ajax_req', 'true');
                    if (tInfo.token) sp.append('app_token', tInfo.token);
                    fetch('?p=cause_list/fillCauseList', {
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
                            if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', '?p=cause_list/fillCauseList');
                        }
                        var hasOption = txt && txt.toLowerCase().indexOf('<option') !== -1;
                        if (!hasOption && retryWithAlt && estVal !== $secondaryEstCode) {
                            doFetch($secondaryEstCode, false);
                        } else {
                            finish({ ok: true, rawText: txt });
                        }
                    }).catch(function(err) {
                        finish({ ok: false, error: 'Fetch failed: ' + String(err) });
                    });
                }

                try {
                    var stateSel = document.getElementById('sess_state_code');
                    var distSel = document.getElementById('sess_dist_code');
                    var compSel = document.getElementById('court_complex_code');
                    var courtSel = document.getElementById('CL_court_no') || document.querySelector('select[name="CL_court_no"]');

                    if (stateSel && distSel && compSel && courtSel) {
                        ensureOpt(stateSel, $safeState);
                        stateSel.value = $safeState;
                        ensureOpt(distSel, $safeDist);
                        distSel.value = $safeDist;
                        ensureOpt(compSel, $safeRawComplex);
                        compSel.value = $safeRawComplex;
                        courtSel.innerHTML = '<option value="0">Select Court Name</option>';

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

                        var triggeredEst = false;
                        var attempts = 0;
                        var timer = setInterval(function() {
                            attempts++;
                            var opts = readCourtOptions();
                            if (countSelectable(opts) > 0) {
                                clearInterval(timer);
                                finish({ ok: true, options: opts });
                                return;
                            }
                            if (!triggeredEst && attempts >= 5) {
                                var estSel = document.getElementById('court_est_code');
                                if (estSel && estSel.options && estSel.options.length > 1) {
                                    for (var j = 0; j < estSel.options.length; j++) {
                                        var ev = (estSel.options[j].value || '').trim();
                                        if (ev && ev !== '0') {
                                            triggeredEst = true;
                                            estSel.value = ev;
                                            estSel.dispatchEvent(new Event('change', { bubbles: true }));
                                            break;
                                        }
                                    }
                                }
                            }
                            if (attempts >= 18) {
                                clearInterval(timer);
                                doFetch($primaryEstCode, true);
                            }
                        }, 250);
                    } else {
                        doFetch($primaryEstCode, true);
                    }
                } catch (e) {
                    finish({ ok: false, error: String(e) });
                }
            })();
        """.trimIndent()
        parseBridgeResponse(route, executeJs(js), includeHeaders = true)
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
        captchaCode: String
    ): WebViewRawPayload = bridgeMutex.withLock {
        val route = ECourtsPortalRoute.DISTRICT_CAUSE_LIST
        ensureRouteLoadedLocked(route, forceReload = false)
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
        val safeCicri = JSONObject.quote(cicri)
        val safeCaptcha = JSONObject.quote(captchaCode.trim())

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
                function fallbackFetch() {
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                    var sp = new URLSearchParams();
                    sp.append('CL_court_no', $safeCourtCode);
                    sp.append('causelist_date', $safeDate);
                    sp.append('cause_list_captcha_code', $safeCaptcha);
                    sp.append('court_name_txt', $safeCourtLabel);
                    sp.append('state_code', $safeState);
                    sp.append('dist_code', $safeDist);
                    sp.append('court_complex_code', $safeComplexOnly);
                    sp.append('est_code', $safeEstCode);
                    sp.append('cicri', $safeCicri);
                    sp.append('selprevdays', '0');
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

                try {
                    var stateSel = document.getElementById('sess_state_code');
                    var distSel = document.getElementById('sess_dist_code');
                    var compSel = document.getElementById('court_complex_code');
                    var courtSel = document.getElementById('CL_court_no') || document.querySelector('select[name="CL_court_no"]');
                    var dateInput = document.getElementById('causelist_date') || document.querySelector('input[name="causelist_date"]');
                    var capInput = document.getElementById('cause_list_captcha_code') || document.querySelector('input[name="cause_list_captcha_code"]');

                    if (stateSel) { ensureOpt(stateSel, $safeState); stateSel.value = $safeState; }
                    if (distSel) { ensureOpt(distSel, $safeDist); distSel.value = $safeDist; }
                    if (compSel) { ensureOpt(compSel, $safeRawComplex); compSel.value = $safeRawComplex; }
                    if (courtSel) { ensureOpt(courtSel, $safeCourtCode, $safeCourtLabel); courtSel.value = $safeCourtCode; }
                    if (dateInput) { dateInput.value = $safeDate; }
                    if (capInput) { capInput.value = $safeCaptcha; }

                    var canInvokeNative = (typeof submit_causelist === 'function') || (typeof submitCauseList === 'function');
                    if (canInvokeNative && Array.isArray(window.__ecourtsCaptureQueue)) {
                        var fallbackTimer = setTimeout(function() {
                            if (!done) fallbackFetch();
                        }, 3500);

                        window.__ecourtsCaptureQueue.push({
                            matchSubstr: 'submitCauseList',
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
            throw IOException(obj.optString("error", "Cause List submission failed in browser session."))
        }
        CookieManager.getInstance().flush()
        WebViewRawPayload(
            rawText = obj.optString("rawText"),
            meta = extractMetaFromJson(route, obj),
            viaNativeHandler = obj.optBoolean("viaNative", false)
        )
    }

    /**
     * Submits a 16-character District CNR lookup natively on the official `?p=home/index` route,
     * intercepting the exact raw XHR response (`searchByCNR` / `search_cnr`), portal modal/alert
     * errors, and DOM-rendered history containers (`#history_cnr` / `#cnrResults`).
     */
    suspend fun submitDistrictCnrNative(
        cino: String,
        captchaCode: String
    ): WebViewRawPayload = bridgeMutex.withLock {
        val route = ECourtsPortalRoute.DISTRICT_CNR_HOME
        ensureRouteLoadedLocked(route, forceReload = false)
        val safeCino = JSONObject.quote(cino.trim().uppercase())
        val safeCaptcha = JSONObject.quote(captchaCode.trim())

        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                var origAlert = window.alert;
                var captureEntries = [];
                var fallbackTimer = null;
                var domPollTimer = null;
                var fallbackTriggered = false;

                function cleanup() {
                    if (fallbackTimer) { clearTimeout(fallbackTimer); fallbackTimer = null; }
                    if (domPollTimer) { clearInterval(domPollTimer); domPollTimer = null; }
                    try { window.alert = origAlert; } catch (ignore) {}
                    try {
                        if (Array.isArray(window.__ecourtsCaptureQueue) && captureEntries.length) {
                            window.__ecourtsCaptureQueue = window.__ecourtsCaptureQueue.filter(function(item) {
                                return captureEntries.indexOf(item) === -1;
                            });
                        }
                    } catch (ignore) {}
                }

                function finish(obj) {
                    if (done) return;
                    done = true;
                    cleanup();
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = tInfo.token || '';
                    obj.tokenSource = tInfo.source || 'None';
                    obj.tokenVersion = tInfo.version || 0;
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                }

                function setInputVal(el, val) {
                    if (!el) return;
                    try {
                        var proto = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');
                        if (proto && proto.set) {
                            proto.set.call(el, val);
                        } else {
                            el.value = val;
                        }
                    } catch (ignore) {
                        el.value = val;
                    }
                    try { el.dispatchEvent(new Event('input', { bubbles: true })); } catch (ignore) {}
                    try { el.dispatchEvent(new Event('change', { bubbles: true })); } catch (ignore) {}
                    try { el.dispatchEvent(new Event('keyup', { bubbles: true })); } catch (ignore) {}
                    if (window.jQuery) {
                        try { window.jQuery(el).val(val).trigger('input').trigger('change'); } catch (ignore) {}
                    }
                }

                function isElementActuallyVisible(el) {
                    if (!el) return false;
                    var cur = el;
                    while (cur && cur.nodeType === 1) {
                        var st = window.getComputedStyle ? window.getComputedStyle(cur) : null;
                        if (st && (st.display === 'none' || st.visibility === 'hidden' || parseFloat(st.opacity || '1') === 0)) {
                            return false;
                        }
                        if (cur.classList && cur.classList.contains('modal')) {
                            var modalOpen = cur.classList.contains('show') || cur.classList.contains('in') || (st && st.display === 'block');
                            if (!modalOpen) return false;
                        }
                        cur = cur.parentElement;
                    }
                    return true;
                }

                function clearPreviousErrorsAndModals() {
                    try {
                        var modalIds = ['validateError', 'errorModel', 'alertModal'];
                        for (var m = 0; m < modalIds.length; m++) {
                            var mod = document.getElementById(modalIds[m]);
                            if (!mod) continue;
                            if (window.jQuery && window.jQuery(mod).modal) {
                                try { window.jQuery(mod).modal('hide'); } catch (ignore) {}
                            }
                            mod.classList.remove('show', 'in');
                            mod.style.display = 'none';
                            var body = mod.querySelector('.modal-body');
                            if (body) body.innerHTML = '';
                        }
                        var openModals = document.querySelectorAll('.modal.show, .modal.in');
                        for (var om = 0; om < openModals.length; om++) {
                            if (window.jQuery && window.jQuery(openModals[om]).modal) {
                                try { window.jQuery(openModals[om]).modal('hide'); } catch (ignore) {}
                            }
                            openModals[om].classList.remove('show', 'in');
                            openModals[om].style.display = 'none';
                            var ob = openModals[om].querySelector('.modal-body');
                            if (ob) ob.innerHTML = '';
                        }
                        var backdrops = document.querySelectorAll('.modal-backdrop');
                        for (var bd = 0; bd < backdrops.length; bd++) {
                            if (backdrops[bd].parentNode) backdrops[bd].parentNode.removeChild(backdrops[bd]);
                        }
                        var errEls = document.querySelectorAll('#errSpan, #cnr_error, .alert-danger');
                        for (var ee = 0; ee < errEls.length; ee++) {
                            errEls[ee].innerHTML = '';
                        }
                    } catch (ignore) {}
                }

                function readModalOrAlertError() {
                    try {
                        var selectors = [
                            '#validateError .modal-body',
                            '#errorModel .modal-body',
                            '.modal.show .modal-body',
                            '.modal.in .modal-body',
                            '#errSpan',
                            '#cnr_error',
                            '.alert-danger'
                        ];
                        for (var i = 0; i < selectors.length; i++) {
                            var el = document.querySelector(selectors[i]);
                            if (!el || !isElementActuallyVisible(el)) continue;
                            var txt = (el.textContent || el.innerText || '').replace(/\s+/g, ' ').trim();
                            if (txt && txt.length >= 4 && txt.length <= 260) {
                                var low = txt.toLowerCase();
                                if (low.indexOf('captcha') !== -1 ||
                                    low.indexOf('cnr') !== -1 ||
                                    low.indexOf('record') !== -1 ||
                                    low.indexOf('does not exist') !== -1 ||
                                    low.indexOf('invalid') !== -1 ||
                                    low.indexOf('valid 16') !== -1 ||
                                    low.indexOf('not found') !== -1) {
                                    return txt;
                                }
                            }
                        }
                    } catch (ignore) {}
                    return '';
                }

                function readRenderedCnrHistoryHtml() {
                    try {
                        var ids = ['history_cnr', 'cnrResults', 'caseHistoryDiv', 'Cnr_History', 'res_cnr', 'showList'];
                        for (var i = 0; i < ids.length; i++) {
                            var el = document.getElementById(ids[i]);
                            if (el) {
                                var h = el.innerHTML || '';
                                if (h.indexOf('Case Details') !== -1 ||
                                    h.indexOf('Filing Number') !== -1 ||
                                    h.indexOf('Registration Number') !== -1 ||
                                    h.indexOf('Petitioner and Advocate') !== -1) {
                                    return h;
                                }
                            }
                        }
                    } catch (ignore) {}
                    return '';
                }

                function discoverCnrCaptchaInputs(cnrForm) {
                    var found = [];
                    var seen = [];
                    function addIfValid(el) {
                        if (!el || seen.indexOf(el) !== -1) return;
                        var t = (el.type || '').toLowerCase();
                        if (t === 'hidden' || t === 'radio' || t === 'checkbox' || t === 'button' || t === 'submit') return;
                        seen.push(el);
                        found.push(el);
                    }
                    var scopes = cnrForm ? [cnrForm, document] : [document];
                    for (var s = 0; s < scopes.length; s++) {
                        var sc = scopes[s];
                        if (!sc || !sc.querySelectorAll) continue;
                        var explicit = sc.querySelectorAll('#fcaptcha_code, input[name="fcaptcha_code"], #captcha_code, input[name="captcha_code"], #cnr_captcha_code');
                        for (var e = 0; e < explicit.length; e++) addIfValid(explicit[e]);
                        var allInputs = sc.querySelectorAll('input');
                        for (var i = 0; i < allInputs.length; i++) {
                            var inp = allInputs[i];
                            var sig = ((inp.id || '') + ' ' + (inp.name || '') + ' ' + (inp.placeholder || '')).toLowerCase();
                            if (sig.indexOf('captcha') !== -1) addIfValid(inp);
                        }
                        if (found.length > 0) break;
                    }
                    return found;
                }

                function buildCnrFormBody(discoveredCapName) {
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '' };
                    var sp = new URLSearchParams();
                    var capParamName = discoveredCapName || 'fcaptcha_code';
                    try {
                        var cinoEl = document.getElementById('cino') || document.querySelector('input[name="cino"]');
                        var form = cinoEl ? cinoEl.closest('form') : null;
                        if (form) {
                            var hidden = form.querySelectorAll('input[type="hidden"]');
                            for (var i = 0; i < hidden.length; i++) {
                                var nm = hidden[i].name || '';
                                if (nm && nm !== 'app_token' && nm !== 'cino' && nm !== capParamName && nm !== 'fcaptcha_code' && hidden[i].value) {
                                    sp.append(nm, hidden[i].value);
                                }
                            }
                        }
                    } catch (ignore) {}
                    sp.append('cino', $safeCino);
                    sp.append(capParamName, $safeCaptcha);
                    if (capParamName !== 'fcaptcha_code') {
                        sp.append('fcaptcha_code', $safeCaptcha);
                    }
                    sp.append('ajax_req', 'true');
                    if (tInfo.token) sp.append('app_token', tInfo.token);
                    return sp.toString();
                }

                function postEndpoint(endpoint, capParamName, onDone) {
                    fetch(endpoint, {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: buildCnrFormBody(capParamName)
                    }).then(function(r) {
                        return r.text().then(function(txt) { return { status: r.status, txt: txt }; });
                    }).then(function(res) {
                        if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                            var fresh = window.__ecourtsExtractToken(res.txt);
                            if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', endpoint);
                        }
                        onDone(null, res);
                    }).catch(function(err) {
                        onDone(err, null);
                    });
                }

                function fallbackFetch(capParamName) {
                    var modalErr = readModalOrAlertError();
                    if (modalErr) {
                        finish({ ok: true, rawText: '', viaNative: true, alertMessage: modalErr });
                        return;
                    }
                    var domHtml = readRenderedCnrHistoryHtml();
                    if (domHtml) {
                        finish({ ok: true, rawText: domHtml, viaNative: true });
                        return;
                    }
                    postEndpoint('?p=cnr_status/searchByCNR', capParamName, function(err, res) {
                        if (err) {
                            postEndpoint('?p=home/search_cnr', capParamName, function(err2, res2) {
                                if (err2) {
                                    finish({ ok: false, error: String(err2) });
                                } else {
                                    finish({ ok: true, rawText: (res2 && res2.txt) || '', viaNative: false });
                                }
                            });
                            return;
                        }
                        var txt = (res && res.txt) || '';
                        var looksEmptyOr404 = !txt.trim() || (res && res.status >= 400);
                        if (looksEmptyOr404) {
                            postEndpoint('?p=home/search_cnr', capParamName, function(err2, res2) {
                                if (!err2 && res2 && res2.txt && res2.txt.trim()) {
                                    finish({ ok: true, rawText: res2.txt, viaNative: false });
                                } else {
                                    finish({ ok: true, rawText: txt, viaNative: false });
                                }
                            });
                        } else {
                            finish({ ok: true, rawText: txt, viaNative: false });
                        }
                    });
                }

                try {
                    window.alert = function(msg) {
                        var text = String(msg || '').trim();
                        if (text) {
                            finish({ ok: true, rawText: '', viaNative: true, alertMessage: text });
                        }
                    };

                    // Dismiss & clear any previous modals, error alerts, and rendered CNR results
                    clearPreviousErrorsAndModals();
                    ['history_cnr', 'cnrResults', 'caseHistoryDiv', 'Cnr_History'].forEach(function(id) {
                        try {
                            var el = document.getElementById(id);
                            if (el) el.innerHTML = '';
                        } catch (ignore) {}
                    });

                    // Mark current CAPTCHA <img> as consumed so post-submit refresh can tell if portal injected a brand-new div_captcha
                    try {
                        var curCapImgs = document.querySelectorAll('#captcha_image, img[src*="securimage"]');
                        for (var ci = 0; ci < curCapImgs.length; ci++) {
                            curCapImgs[ci].dataset.ecConsumed = '1';
                        }
                    } catch (ignore) {}

                    var cinoInput = document.getElementById('cino') || document.querySelector('input[name="cino"]');
                    var cnrForm = cinoInput ? cinoInput.closest('form') : null;
                    var capInputs = discoverCnrCaptchaInputs(cnrForm);
                    var primaryCapInput = capInputs.length > 0 ? capInputs[0] : null;
                    var discoveredCapName = (primaryCapInput && primaryCapInput.name) ? primaryCapInput.name : 'fcaptcha_code';

                    var searchBtn = (cnrForm && (
                        cnrForm.querySelector('#searchbtn') ||
                        cnrForm.querySelector('button[onclick*="searchCNR"], button[onclick*="searchByCNR"], input[onclick*="searchCNR"], button[type="submit"]')
                    )) || document.getElementById('searchbtn') ||
                        document.querySelector('button[onclick*="searchCNR"], button[onclick*="searchByCNR"], input[onclick*="searchCNR"]');

                    if (cinoInput) setInputVal(cinoInput, $safeCino);
                    for (var k = 0; k < capInputs.length; k++) {
                        setInputVal(capInputs[k], $safeCaptcha);
                    }

                    var canInvokeNative = (cinoInput && primaryCapInput && (
                        searchBtn ||
                        typeof searchCNR === 'function' ||
                        typeof searchByCNR === 'function' ||
                        typeof funSearchCNR === 'function'
                    ));
                    if (canInvokeNative && Array.isArray(window.__ecourtsCaptureQueue)) {
                        var prevTotalReq = (window.__ecourtsTotalRequests || 0);

                        function handleFallbackTimeout() {
                            if (done || fallbackTriggered) return;
                            var mErr = readModalOrAlertError();
                            if (mErr) {
                                finish({ ok: true, rawText: '', viaNative: true, alertMessage: mErr });
                                return;
                            }
                            var dHtml = readRenderedCnrHistoryHtml();
                            if (dHtml) {
                                finish({ ok: true, rawText: dHtml, viaNative: true });
                                return;
                            }
                            var nowReq = (window.__ecourtsTotalRequests || 0);
                            if (nowReq > prevTotalReq) {
                                // Native XHR ALREADY fired — NEVER double-POST an already-consumed CAPTCHA; give it extra time!
                                fallbackTriggered = true;
                                fallbackTimer = setTimeout(function() {
                                    if (done) return;
                                    var lateErr = readModalOrAlertError();
                                    if (lateErr) {
                                        finish({ ok: true, rawText: '', viaNative: true, alertMessage: lateErr });
                                        return;
                                    }
                                    var lateHtml = readRenderedCnrHistoryHtml();
                                    if (lateHtml) {
                                        finish({ ok: true, rawText: lateHtml, viaNative: true });
                                        return;
                                    }
                                    finish({ ok: false, error: 'eCourts CNR request timed out waiting for server response. Tap Refresh and try again.' });
                                }, 9000);
                                return;
                            }
                            fallbackTriggered = true;
                            fallbackFetch(discoveredCapName);
                        }

                        fallbackTimer = setTimeout(handleFallbackTimeout, 5000);

                        var pollTicks = 0;
                        domPollTimer = setInterval(function() {
                            if (done) return;
                            pollTicks++;
                            var dHtml = readRenderedCnrHistoryHtml();
                            if (dHtml) {
                                finish({ ok: true, rawText: dHtml, viaNative: true });
                                return;
                            }
                            // Only read visible modal errors after XHRs settle (never preempt an in-flight XHR response!)
                            if (pollTicks >= 3 && (window.__ecourtsActiveRequests || 0) <= 0) {
                                var mErr = readModalOrAlertError();
                                if (mErr) {
                                    finish({ ok: true, rawText: '', viaNative: true, alertMessage: mErr });
                                    return;
                                }
                            }
                            if (pollTicks > 65) {
                                clearInterval(domPollTimer);
                                domPollTimer = null;
                            }
                        }, 200);

                        var captureEntry = {
                            matchAny: ['searchbycnr', 'search_cnr', 'cnr_status', 'home/search'],
                            excludeSubstr: ['securimage', 'captcha', 'fill', 'set_data'],
                            resolve: function(res) {
                                var rawTxt = (res && res.text) || '';
                                finish({
                                    ok: true,
                                    rawText: rawTxt,
                                    viaNative: true,
                                    alertMessage: null
                                });
                            }
                        };
                        captureEntries.push(captureEntry);
                        window.__ecourtsCaptureQueue.push(captureEntry);

                        try {
                            if (searchBtn) {
                                searchBtn.click();
                            } else if (typeof searchCNR === 'function') {
                                searchCNR();
                            } else if (typeof searchByCNR === 'function') {
                                searchByCNR();
                            } else {
                                funSearchCNR();
                            }
                        } catch (invokeErr) {
                            fallbackFetch(discoveredCapName);
                        }
                    } else {
                        fallbackFetch(discoveredCapName);
                    }
                } catch (e) {
                    fallbackFetch('fcaptcha_code');
                }
            })();
        """.trimIndent()

        val obj = JSONObject(executeJs(js))
        if (!obj.optBoolean("ok", false)) {
            throw IOException(obj.optString("error", "CNR lookup failed in browser session."))
        }
        CookieManager.getInstance().flush()
        val alertMsg = obj.optString("alertMessage").takeIf { it.isNotBlank() && it != "null" }
        WebViewRawPayload(
            rawText = obj.optString("rawText"),
            meta = extractMetaFromJson(route, obj),
            viaNativeHandler = obj.optBoolean("viaNative", false),
            alertMessage = alertMsg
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
        val estPart = parts.getOrElse(1) { "" }.trim()
        val estFlag = parts.getOrElse(2) { "" }.trim().uppercase()

        val estCandidates = linkedSetOf<String>().apply {
            if (estFlag == "N") {
                add("null")
                if (estPart.isNotBlank()) add(estPart)
                add("")
            } else {
                if (estPart.isNotBlank()) add(estPart)
                add("null")
                add("")
            }
        }.toList()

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
                function finish(obj) {
                    if (done) return;
                    done = true;
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    obj.appToken = obj.appToken || tInfo.token || '';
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
                var selectIds = $selectIdsJson;
                var tabIds = $tabIdsJson;
                var nativeFns = $nativeFnNamesJson;
                var estCandidates = $estCandidatesJson;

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

                function countValid(arr) {
                    var c = 0;
                    for (var i = 0; i < arr.length; i++) {
                        var v = (arr[i].code || '').trim();
                        var l = (arr[i].label || '').toLowerCase();
                        if (!arr[i].disabled && v && v !== '0' && l.indexOf('select') !== 0 && l !== 'all') c++;
                    }
                    return c;
                }

                function tryFetchSequence(idx, lastText) {
                    if (idx >= estCandidates.length) {
                        finish({ ok: true, rawText: lastText || '' });
                        return;
                    }
                    var estVal = estCandidates[idx];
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
                        if (window.__ecourtsExtractToken && window.__ecourtsRecordToken) {
                            var fresh = window.__ecourtsExtractToken(txt);
                            if (fresh) window.__ecourtsRecordToken(fresh, 'Fetch-Live', $safeEndpoint);
                        }
                        var lower = (txt || '').toLowerCase();
                        var hasRealOptions = lower.indexOf('<option') !== -1 && (txt.match(/<option/gi) || []).length > 1;
                        if (hasRealOptions) {
                            finish({ ok: true, rawText: txt });
                        } else {
                            tryFetchSequence(idx + 1, txt || lastText);
                        }
                    }).catch(function(err) {
                        if (idx + 1 < estCandidates.length) {
                            tryFetchSequence(idx + 1, lastText);
                        } else {
                            finish({ ok: false, error: 'Fetch failed: ' + String(err) });
                        }
                    });
                }

                try {
                    var stateSel = document.getElementById('sess_state_code');
                    var distSel = document.getElementById('sess_dist_code');
                    var compSel = document.getElementById('court_complex_code');

                    if ($skipDomBecauseSearchAct) {
                        tryFetchSequence(0, '');
                        return;
                    }

                    if (stateSel && distSel && compSel) {
                        ensureOpt(stateSel, $safeState);
                        stateSel.value = $safeState;
                        ensureOpt(distSel, $safeDist);
                        distSel.value = $safeDist;
                        ensureOpt(compSel, $safeRawComplex);
                        compSel.value = $safeRawComplex;

                        // Clear stale target options before triggering portal JS
                        for (var k = 0; k < selectIds.length; k++) {
                            var ts = document.getElementById(selectIds[k]);
                            if (ts) ts.innerHTML = '<option value="0">Select</option>';
                        }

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

                        var clickedTab = false;
                        var calledNative = false;
                        var attempts = 0;
                        var timer = setInterval(function() {
                            attempts++;
                            var opts = readTargetOptions();
                            if (countValid(opts) > 0) {
                                clearInterval(timer);
                                finish({ ok: true, options: opts });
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
                            if (attempts >= 14) {
                                clearInterval(timer);
                                tryFetchSequence(0, '');
                            }
                        }, 250);
                    } else {
                        tryFetchSequence(0, '');
                    }
                } catch (e) {
                    tryFetchSequence(0, '');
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
                var captureEntry = null;
                var fallbackTimer = null;
                function finish(obj) {
                    if (done) return;
                    done = true;
                    if (fallbackTimer) { clearTimeout(fallbackTimer); fallbackTimer = null; }
                    try {
                        if (captureEntry && Array.isArray(window.__ecourtsCaptureQueue)) {
                            window.__ecourtsCaptureQueue = window.__ecourtsCaptureQueue.filter(function(item) {
                                return item !== captureEntry;
                            });
                        }
                    } catch (ignore) {}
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
                        fallbackTimer = setTimeout(function() {
                            if (!done) fallbackPost();
                        }, 3200);
                        captureEntry = {
                            matchSubstr: 'display_pdf',
                            resolve: function(res) {
                                finish({ ok: true, rawText: res.text || '', viaNative: true });
                            }
                        };
                        window.__ecourtsCaptureQueue.push(captureEntry);
                        try {
                            (new Function(rawClick))();
                        } catch (invokeErr) {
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
        preferredRoute: ECourtsPortalRoute? = null,
        preferExistingDomCaptcha: Boolean = false
    ): WebViewBinaryPayload = bridgeMutex.withLock {
        val route = preferredRoute ?: activeRouteFor(tier)
        ensureRouteLoadedLocked(route, forceReload = false)
        val urlsJson = if (tier == CourtTier.DISTRICT_COURT) {
            "['vendor/securimage/securimage_show.php', 'securimage/securimage_show.php']"
        } else {
            "['securimage/securimage_show.php', 'vendor/securimage/securimage_show.php']"
        }
        val preferDomFlag = if (preferExistingDomCaptcha) "true" else "false"
        val isCnrRouteFlag = if (route == ECourtsPortalRoute.DISTRICT_CNR_HOME) "true" else "false"
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var preferDom = $preferDomFlag;
                var isCnrRoute = $isCnrRouteFlag;
                var defaultUrls = $urlsJson.slice();

                function findPrimaryCaptchaImg() {
                    try {
                        if (isCnrRoute) {
                            var cinoEl = document.getElementById('cino') || document.querySelector('input[name="cino"]');
                            var form = cinoEl ? cinoEl.closest('form') : null;
                            if (form) {
                                var formImg = form.querySelector('#captcha_image, img[src*="securimage"], img[id*="captcha"]');
                                if (formImg) return formImg;
                            }
                        }
                        var imgs = document.querySelectorAll('#captcha_image, img[src*="securimage"], img[id*="captcha"]');
                        for (var i = 0; i < imgs.length; i++) {
                            var el = imgs[i];
                            var st = window.getComputedStyle ? window.getComputedStyle(el) : null;
                            if (!st || (st.display !== 'none' && st.visibility !== 'hidden')) {
                                return el;
                            }
                        }
                        return document.getElementById('captcha_image') || document.querySelector('img[src*="securimage"]');
                    } catch (ignore) {
                        return null;
                    }
                }

                function recordOrigSrc(imgEl) {
                    if (!imgEl || !imgEl.getAttribute) return '';
                    var attrSrc = (imgEl.getAttribute('src') || '').trim();
                    if (attrSrc && attrSrc.indexOf('data:') !== 0) {
                        imgEl.dataset.ecOrigSrc = attrSrc;
                        window.__ecourtsOrigCaptchaSrc = attrSrc;
                        return attrSrc;
                    }
                    return (imgEl.dataset && imgEl.dataset.ecOrigSrc) || window.__ecourtsOrigCaptchaSrc || '';
                }

                function buildCacheBustedUrl(rawUrl) {
                    var ts = Date.now() + '_' + Math.floor(Math.random() * 10000);
                    if (!rawUrl) return '';
                    try {
                        var u = new URL(rawUrl, window.location.href);
                        var kept = new URLSearchParams();
                        u.searchParams.forEach(function(val, key) {
                            // Preserve named params like namespace=... while dropping bare/old cachebusters
                            if (key && val && key !== '_ec_ts' && key !== 'sid' && !/^[0-9._]+$/.test(key)) {
                                kept.append(key, val);
                            }
                        });
                        kept.set('_ec_ts', ts);
                        return u.origin + u.pathname + '?' + kept.toString();
                    } catch (ignore) {
                        var base = rawUrl.split('?')[0];
                        return base + '?_ec_ts=' + ts;
                    }
                }

                function returnSuccess(dataUrl) {
                    var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({
                        ok: true,
                        dataUrl: dataUrl,
                        appToken: tInfo.token || '',
                        tokenSource: tInfo.source || 'None',
                        tokenVersion: tInfo.version || 0
                    }));
                }

                function tryCaptureDomImageViaCanvas(imgEl) {
                    try {
                        if (!imgEl || !imgEl.complete || !imgEl.naturalWidth || imgEl.naturalWidth < 20 || imgEl.naturalHeight < 12) {
                            return '';
                        }
                        var canvas = document.createElement('canvas');
                        canvas.width = imgEl.naturalWidth;
                        canvas.height = imgEl.naturalHeight;
                        var ctx = canvas.getContext('2d');
                        if (!ctx) return '';
                        ctx.drawImage(imgEl, 0, 0);
                        var dUrl = canvas.toDataURL('image/png');
                        if (dUrl && dUrl.indexOf('base64,') !== -1 && dUrl.length > 350) {
                            return dUrl;
                        }
                    } catch (ignore) {}
                    return '';
                }

                function fetchFreshFromServer(domImg) {
                    var candidates = defaultUrls.slice();
                    var savedSrc = recordOrigSrc(domImg);
                    if (savedSrc && savedSrc.indexOf('data:') !== 0) {
                        candidates.unshift(savedSrc);
                    }
                    var idx = 0;
                    function tryNext() {
                        if (idx >= candidates.length) {
                            ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Could not load CAPTCHA image from official eCourts server.' }));
                            return;
                        }
                        var rawCandidate = candidates[idx++];
                        var url = buildCacheBustedUrl(rawCandidate);
                        fetch(url, {
                            method: 'GET',
                            credentials: 'include',
                            cache: 'no-store'
                        }).then(function(resp) {
                            if (!resp.ok) throw new Error('HTTP ' + resp.status);
                            return resp.blob();
                        }).then(function(blob) {
                            if (!blob || blob.size < 150) throw new Error('Empty image payload');
                            var reader = new FileReader();
                            reader.onloadend = function() {
                                var dataUrl = reader.result || '';
                                if (typeof dataUrl === 'string' && dataUrl.indexOf('base64,') !== -1) {
                                    try {
                                        var targetImg = findPrimaryCaptchaImg() || domImg;
                                        if (targetImg) {
                                            recordOrigSrc(targetImg);
                                            targetImg.src = dataUrl;
                                            targetImg.dataset.ecConsumed = '1';
                                        }
                                    } catch (ignore) {}
                                    returnSuccess(dataUrl);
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
                }

                function waitForAllCaptchaImagesSettled(cb) {
                    var start = Date.now();
                    function check() {
                        var docDone = document.readyState === 'complete';
                        var imgs = document.querySelectorAll('#captcha_image, img[src*="securimage"]');
                        var allDone = true;
                        for (var i = 0; i < imgs.length; i++) {
                            var im = imgs[i];
                            if (!im.complete) {
                                allDone = false;
                                break;
                            }
                        }
                        if ((docDone && allDone) || (Date.now() - start >= 4500)) {
                            cb();
                            return;
                        }
                        setTimeout(check, 100);
                    }
                    // Brief initial delay when preferDom is true so any just-returned div_captcha HTML finishes inserting its <img>
                    setTimeout(check, preferDom ? 260 : 60);
                }

                function runAfterIdle() {
                    waitForAllCaptchaImagesSettled(function() {
                        var domImg = findPrimaryCaptchaImg();
                        recordOrigSrc(domImg);
                        if (preferDom && domImg && domImg.dataset.ecConsumed !== '1') {
                            var captured = tryCaptureDomImageViaCanvas(domImg);
                            if (captured) {
                                domImg.dataset.ecConsumed = '1';
                                returnSuccess(captured);
                                return;
                            }
                        }
                        fetchFreshFromServer(domImg);
                    });
                }

                if (typeof window.__ecourtsWaitIdle === 'function') {
                    window.__ecourtsWaitIdle(2000, runAfterIdle);
                } else {
                    runAfterIdle();
                }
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
        route: ECourtsPortalRoute = activeRouteFor(CourtTier.DISTRICT_COURT)
    ): WebViewRawPayload = bridgeMutex.withLock {
        ensureRouteLoadedLocked(route, forceReload = false)
        executeDistrictRawLocked(route, endpoint, params)
    }

    suspend fun postHighCourtRawViaWebView(
        params: Map<String, String>
    ): WebViewRawPayload = bridgeMutex.withLock {
        ensureRouteLoadedLocked(ECourtsPortalRoute.HIGH_COURT_MAIN, forceReload = false)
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
                if (cont.isActive) {
                    runCatching { cont.resumeWithException(IOException("Bridge destroyed")) }
                }
            }
            pendingCallbacks.clear()
            pageLoadContinuation?.let { cont ->
                pageLoadContinuation = null
                if (cont.isActive) {
                    runCatching { cont.resumeWithException(IOException("Bridge destroyed")) }
                }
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
                    sp.append('ajax_req', 'true');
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

    private suspend fun ensureRouteLoadedLocked(route: ECourtsPortalRoute, forceReload: Boolean) {
        if (!forceReload && pageReady && loadedRoute == route && webView != null) {
            val alive = runCatching { isRouteDomReady(route) }.getOrDefault(false)
            if (alive) {
                installNetworkInterceptorLocked()
                return
            }
        }

        val firstLoadOk = runCatching {
            loadUrlAndWait(route)
            waitForRouteDomReady(route, maxAttempts = 45)
        }.getOrDefault(false)

        if (!firstLoadOk) {
            // Preserve WAF/session cookies first via a soft reload before destroying WebView.
            Log.w(TAG, "Initial WebView load slow/incomplete for ${route.label}; attempting cookie-preserving soft reload.")
            val softRetryOk = runCatching {
                loadUrlAndWait(route)
                waitForRouteDomReady(route, maxAttempts = 45)
            }.getOrDefault(false)

            if (!softRetryOk) {
                Log.w(TAG, "Soft reload did not become ready for ${route.label}; resetting WebView and retrying once.")
                resetWebViewOnMain()
                val hardRetryOk = runCatching {
                    loadUrlAndWait(route)
                    waitForRouteDomReady(route, maxAttempts = 45)
                }.getOrDefault(false)
                if (!hardRetryOk) {
                    pageReady = false
                    resetWebViewOnMain()
                    throw IOException("Official eCourts portal did not finish loading (WAF/network delay). Tap Retry.")
                }
            }
        }

        // Install the live XHR/fetch token interceptor immediately — NEVER issue destructive background page GETs!
        installNetworkInterceptorLocked()
        pageReady = true
    }

    private suspend fun resetWebViewOnMain() {
        withContext(Dispatchers.Main) {
            pendingCallbacks.values.forEach { cont ->
                if (cont.isActive) {
                    runCatching { cont.resumeWithException(IOException("WebView session reset")) }
                }
            }
            pendingCallbacks.clear()
            pageLoadContinuation?.let { cont ->
                pageLoadContinuation = null
                if (cont.isActive) {
                    runCatching { cont.resumeWithException(IOException("WebView session reset")) }
                }
            }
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
        withTimeout(PAGE_LOAD_TIMEOUT_MS) {
            withContext(Dispatchers.Main) {
                suspendCancellableCoroutine<Unit> { cont ->
                    val wv = getOrCreateWebViewOnMain()
                    pageReady = false
                    loadedRoute = route
                    pageLoadContinuation = cont
                    cont.invokeOnCancellation {
                        if (pageLoadContinuation === cont) {
                            pageLoadContinuation = null
                        }
                    }
                    wv.stopLoading()
                    wv.loadUrl(route.url)
                }
            }
        }
    }

    private suspend fun waitForRouteDomReady(route: ECourtsPortalRoute, maxAttempts: Int): Boolean {
        for (attempt in 0 until maxAttempts) {
            val ready = runCatching { isRouteDomReady(route) }.getOrDefault(false)
            if (ready) return true
            delay(400L)
        }
        return false
    }

    private suspend fun isRouteDomReady(route: ECourtsPortalRoute): Boolean {
        val expr = if (route == ECourtsPortalRoute.DISTRICT_CNR_HOME) {
            "(function(){try{var c=document.getElementById('cino')||document.querySelector('input[name=\"cino\"]');var k=document.getElementById('fcaptcha_code')||document.querySelector('input[name=\"fcaptcha_code\"]');return !!(c||k);}catch(e){return false;}})()"
        } else {
            "(function(){try{var s=document.getElementById('sess_state_code')||document.getElementById('state_code')||document.querySelector('select[name*=\"state\"]');return !!(s&&s.options&&s.options.length>1);}catch(e){return false;}})()"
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
                                if (trimmed.charAt(0) === '{') {
                                    var obj = JSON.parse(trimmed);
                                    if (obj && obj.app_token && obj.app_token !== 'undefined' && obj.app_token !== 'null') {
                                        tok = String(obj.app_token).trim();
                                    }
                                }
                            } catch (ignore) {}
                            if (!tok) {
                                var m = txt.match(/["']?app_token["']?\s*[:=]\s*["']([a-zA-Z0-9_-]{8,})["']/);
                                if (m && m[1]) tok = m[1].trim();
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

                        window.__ecourtsExtractToken = extractTokenFromText;
                        window.__ecourtsRecordToken = recordLiveToken;
                        window.__ecourtsGetLiveToken = function() {
                            if (window.__ecourtsTokenState && window.__ecourtsTokenState.version > 0 && window.__ecourtsTokenState.token) {
                                return {
                                    token: window.__ecourtsTokenState.token,
                                    source: window.__ecourtsTokenState.source,
                                    version: window.__ecourtsTokenState.version
                                };
                            }
                            var el = document.getElementById('app_token') || document.querySelector('input[name="app_token"]');
                            if (el && el.value && el.value !== 'undefined' && el.value !== 'null' && el.value.length > 6) {
                                return { token: el.value.trim(), source: 'DOM-Input', version: window.__ecourtsTokenState.version };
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

                        var origOpen = XMLHttpRequest.prototype.open;
                        var origSend = XMLHttpRequest.prototype.send;
                        XMLHttpRequest.prototype.open = function(method, url) {
                            this.__ecUrl = String(url || '');
                            return origOpen.apply(this, arguments);
                        };
                        XMLHttpRequest.prototype.send = function(body) {
                            var xhr = this;
                            var counted = false;
                            var urlStr = xhr.__ecUrl || '';
                            if (urlStr.indexOf('securimage') === -1) {
                                counted = true;
                                window.__ecourtsActiveRequests = (window.__ecourtsActiveRequests || 0) + 1;
                                window.__ecourtsTotalRequests = (window.__ecourtsTotalRequests || 0) + 1;
                            }
                            xhr.addEventListener('load', function() {
                                try {
                                    var txt = (xhr.responseType === '' || xhr.responseType === 'text') ? (xhr.responseText || '') : '';
                                    window.__ecourtsTokenState.lastUrl = xhr.__ecUrl || '';
                                    window.__ecourtsTokenState.lastStatus = xhr.status || 0;
                                    var tok = extractTokenFromText(txt);
                                    if (tok) {
                                        recordLiveToken(tok, 'XHR-Live', xhr.__ecUrl);
                                    }
                                    notifyCaptures(xhr.__ecUrl, xhr.status || 0, txt);
                                } catch (ignore) {}
                            });
                            xhr.addEventListener('loadend', function() {
                                if (counted) {
                                    window.__ecourtsActiveRequests = Math.max(0, (window.__ecourtsActiveRequests || 1) - 1);
                                }
                            });
                            return origSend.apply(this, arguments);
                        };

                        if (typeof window.fetch === 'function') {
                            var origFetch = window.fetch;
                            window.fetch = function(input, init) {
                                var urlStr = (typeof input === 'string') ? input : (input && input.url ? input.url : '');
                                var counted = urlStr.indexOf('securimage') === -1;
                                if (counted) {
                                    window.__ecourtsActiveRequests = (window.__ecourtsActiveRequests || 0) + 1;
                                    window.__ecourtsTotalRequests = (window.__ecourtsTotalRequests || 0) + 1;
                                }
                                return origFetch.apply(this, arguments).then(function(resp) {
                                    try {
                                        var ct = (resp.headers && resp.headers.get('content-type')) || '';
                                        if (ct.indexOf('image/') === -1 && ct.indexOf('pdf') === -1 && ct.indexOf('octet-stream') === -1) {
                                            resp.clone().text().then(function(txt) {
                                                var tok = extractTokenFromText(txt);
                                                if (tok) recordLiveToken(tok, 'Fetch-Live', urlStr);
                                                notifyCaptures(urlStr, resp.status || 0, txt);
                                            }).catch(function() {}).finally(function() {
                                                if (counted) {
                                                    window.__ecourtsActiveRequests = Math.max(0, (window.__ecourtsActiveRequests || 1) - 1);
                                                }
                                            });
                                        } else if (counted) {
                                            window.__ecourtsActiveRequests = Math.max(0, (window.__ecourtsActiveRequests || 1) - 1);
                                        }
                                    } catch (ignore) {
                                        if (counted) {
                                            window.__ecourtsActiveRequests = Math.max(0, (window.__ecourtsActiveRequests || 1) - 1);
                                        }
                                    }
                                    return resp;
                                }, function(err) {
                                    if (counted) {
                                        window.__ecourtsActiveRequests = Math.max(0, (window.__ecourtsActiveRequests || 1) - 1);
                                    }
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
                    var latest = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({
                        ok: true,
                        appToken: latest.token || '',
                        tokenSource: latest.source || 'None',
                        tokenVersion: latest.version || 0
                    }));
                } catch (e) {
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(e) }));
                }
            })();
        """.trimIndent()
        runCatching { executeJs(js, timeoutMs = 5_000L) }
    }

    private suspend fun readTokenMetaLocked(route: ECourtsPortalRoute): WebViewTokenMeta {
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var tInfo = window.__ecourtsGetLiveToken ? window.__ecourtsGetLiveToken() : { token: '', source: 'None', version: 0 };
                ECourtsAndroidBridge.onResult(reqId, JSON.stringify({
                    ok: true,
                    appToken: tInfo.token || '',
                    tokenSource: tInfo.source || 'None',
                    tokenVersion: tInfo.version || 0
                }));
            })();
        """.trimIndent()
        val obj = runCatching { JSONObject(executeJs(js, timeoutMs = 4_000L)) }.getOrNull()
        return if (obj != null) extractMetaFromJson(route, obj) else WebViewTokenMeta(activeRoute = route)
    }

    private fun extractMetaFromJson(route: ECourtsPortalRoute, obj: JSONObject): WebViewTokenMeta =
        WebViewTokenMeta(
            appToken = obj.optString("appToken").trim(),
            tokenSource = obj.optString("tokenSource", "None").ifBlank { "None" },
            tokenVersion = obj.optInt("tokenVersion", 0),
            cookieHeader = getCookiesForRoute(route),
            activeRoute = route
        )

    @SuppressLint("SetJavaScriptEnabled")
    private fun getOrCreateWebViewOnMain(): WebView {
        webView?.let { return it }
        val wv = WebView(appContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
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
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                    return scheme != "http" && scheme != "https"
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (url.isNullOrBlank() || url.equals("about:blank", ignoreCase = true)) {
                        return
                    }
                    CookieManager.getInstance().flush()
                    val cont = pageLoadContinuation
                    pageLoadContinuation = null
                    if (cont != null && cont.isActive) {
                        runCatching { cont.resume(Unit) }
                    }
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
                        if (cont != null && cont.isActive) {
                            runCatching {
                                cont.resumeWithException(
                                    IOException("WebView page load failed: ${error?.description ?: "Network error"}")
                                )
                            }
                        }
                    }
                }
            }
        }
        webView = wv
        return wv
    }

    private suspend fun executeJs(scriptTemplate: String, timeoutMs: Long = JS_CALL_TIMEOUT_MS): String =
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
        val trimmed = rawText.trim()
        if (!trimmed.startsWith("{")) {
            val lower = trimmed.lowercase()
            if ("invalid request" in lower || "session expired" in lower) {
                throw IOException("eCourts session expired (Invalid Request). Tap Retry Sync.")
            }
            return trimmed
        }
        return runCatching {
            val json = JSONObject(trimmed)
            val err = json.optString("errormsg").ifBlank { json.optString("error") }.trim()
            val candidateKeys = listOf(
                "dist_list", "district_list", "complex_list", "cause_list",
                "court_list", "casetype_list", "case_type_list", "police_st_list",
                "police_station_list", "act_list", "data_list", "con", "html"
            )
            for (k in candidateKeys) {
                val v = json.optString(k)
                if (v.isNotBlank()) return@runCatching v
            }
            val keyIter = json.keys()
            while (keyIter.hasNext()) {
                val k = keyIter.next()
                val v = json.optString(k)
                if (v.contains("<option", ignoreCase = true)) return@runCatching v
            }
            if (err.isNotBlank()) {
                throw IOException(ECourtsHtmlParser.unescapeInline(err))
            }
            trimmed
        }.getOrElse { ex ->
            if (ex is IOException) throw ex
            trimmed
        }
    }
}
