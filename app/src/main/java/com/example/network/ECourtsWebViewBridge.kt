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
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "ECourtsWebViewBridge"
private const val DC_CAUSE_LIST_URL = "https://services.ecourts.gov.in/ecourtindia_v6/?p=cause_list/"
private const val HC_MAIN_URL = "https://hcservices.ecourts.gov.in/hcservices/main.php"
private const val PAGE_LOAD_TIMEOUT_MS = 26_000L
private const val JS_CALL_TIMEOUT_MS = 22_000L

data class WebViewDropdownPayload(
    val options: List<ECourtsOption>,
    val appToken: String = "",
    val cookieHeader: String = "",
    val diagnostic: String = ""
)

data class WebViewRawPayload(
    val rawText: String,
    val appToken: String = "",
    val cookieHeader: String = ""
)

data class WebViewBinaryPayload(
    val bytes: ByteArray,
    val appToken: String = "",
    val cookieHeader: String = ""
)

/**
 * Unified, mutex-serialized headless Chromium WebView session for official eCourts India portals.
 *
 * Serves as the primary live transport for both District Courts (`services.ecourts.gov.in`) and
 * High Courts (`hcservices.ecourts.gov.in`) so WAF/405 JS interstitials resolve cleanly, single-use
 * rotating `app_token` values stay strictly synchronized across requests, and live CAPTCHAs share
 * the exact same PHP session cookie as every Cause List, Case Status, and CNR submission.
 */
class ECourtsWebViewBridge(private val appContext: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val bridgeMutex = Mutex()
    private val pendingCallbacks = ConcurrentHashMap<String, Continuation<String>>()

    private var webView: WebView? = null
    private var loadedTier: CourtTier? = null
    private var pageReady: Boolean = false
    private var pageLoadContinuation: Continuation<Unit>? = null

    private inner class JsBridge {
        @JavascriptInterface
        fun onResult(requestId: String, payloadJson: String) {
            pendingCallbacks.remove(requestId)?.resume(payloadJson)
        }
    }

    suspend fun fetchStates(tier: CourtTier, forceReload: Boolean = false): WebViewDropdownPayload =
        bridgeMutex.withLock {
            ensurePageLoaded(tier, forceReload)
            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    ${jsTokenHelpers()}
                    try {
                        var sel = document.getElementById('sess_state_code') || document.getElementById('state_code') || document.querySelector('select[name*="state"]');
                        var opts = [];
                        if (sel) {
                            for (var i = 0; i < sel.options.length; i++) {
                                var o = sel.options[i];
                                opts.push({ code: o.value || '', label: (o.textContent || o.innerText || '').trim(), disabled: !!o.disabled });
                            }
                        }
                        var token = getTok();
                        if (token) setTok(token);
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, options: opts, appToken: token || '', html: sel ? sel.innerHTML : '' }));
                    } catch (e) {
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(e) }));
                    }
                })();
            """.trimIndent()
            parseBridgeResponse(tier, executeJs(js), includeHeaders = false)
        }

    suspend fun fetchDistricts(tier: CourtTier, stateCode: String): WebViewDropdownPayload =
        bridgeMutex.withLock {
            ensurePageLoaded(tier, forceReload = false)
            val safeState = JSONObject.quote(stateCode)
            val js = if (tier == CourtTier.DISTRICT_COURT) {
                """
                (function() {
                    var reqId = %REQ_ID%;
                    var done = false;
                    ${jsTokenHelpers()}
                    function finish(obj) {
                        if (done) return;
                        done = true;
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
                            var freshToken = getTok();
                            var params = new URLSearchParams();
                            params.append('state_code', $safeState);
                            params.append('ajax_req', 'true');
                            if (freshToken) params.append('app_token', freshToken);
                            fetch('?p=casestatus/fillDistrict', {
                                method: 'POST',
                                credentials: 'include',
                                headers: {
                                    'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                                    'X-Requested-With': 'XMLHttpRequest'
                                },
                                body: params.toString()
                            }).then(function(r) { return r.text(); }).then(function(txt) {
                                var updatedTok = syncTokFromText(txt) || getTok();
                                finish({ ok: true, rawText: txt, appToken: updatedTok });
                            }).catch(function(err) {
                                finish({ ok: false, error: 'Fetch failed: ' + String(err) });
                            });
                        }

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
                            var timer = setInterval(function() {
                                attempts++;
                                var opts = readDistOptions();
                                if (countValid(opts) > 0) {
                                    clearInterval(timer);
                                    var tok = getTok();
                                    if (tok) setTok(tok);
                                    finish({ ok: true, options: opts, appToken: tok });
                                } else if (attempts >= 18) {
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
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, rawText: txt, appToken: '' }));
                    }).catch(function(err) {
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(err) }));
                    });
                })();
                """.trimIndent()
            }
            parseBridgeResponse(tier, executeJs(js), includeHeaders = false)
        }

    suspend fun fetchComplexes(
        tier: CourtTier,
        stateCode: String,
        distCode: String
    ): WebViewDropdownPayload = bridgeMutex.withLock {
        ensurePageLoaded(tier, forceReload = false)
        val safeState = JSONObject.quote(stateCode)
        val safeDist = JSONObject.quote(distCode)
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                var done = false;
                ${jsTokenHelpers()}
                function finish(obj) {
                    if (done) return;
                    done = true;
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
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
                        var freshToken = getTok();
                        var params = new URLSearchParams();
                        params.append('state_code', $safeState);
                        params.append('dist_code', $safeDist);
                        params.append('ajax_req', 'true');
                        if (freshToken) params.append('app_token', freshToken);
                        fetch('?p=casestatus/fillcomplex', {
                            method: 'POST',
                            credentials: 'include',
                            headers: {
                                'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                                'X-Requested-With': 'XMLHttpRequest'
                            },
                            body: params.toString()
                        }).then(function(r) { return r.text(); }).then(function(txt) {
                            var updatedTok = syncTokFromText(txt) || getTok();
                            finish({ ok: true, rawText: txt, appToken: updatedTok });
                        }).catch(function(err) {
                            finish({ ok: false, error: 'Fetch failed: ' + String(err) });
                        });
                    }

                    if (stateSel && distSel && compSel) {
                        stateSel.value = $safeState;
                        ensureSelectOption(distSel, $safeDist);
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
                        var timer = setInterval(function() {
                            attempts++;
                            var opts = readCompOptions();
                            if (countValid(opts) > 0) {
                                clearInterval(timer);
                                var tok = getTok();
                                if (tok) setTok(tok);
                                finish({ ok: true, options: opts, appToken: tok });
                            } else if (attempts >= 18) {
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
        parseBridgeResponse(tier, executeJs(js), includeHeaders = false)
    }

    /**
     * Fetches the live Court / Judge roster for a selected Court Complex.
     * On District Courts, drives the official `?p=cause_list/` DOM `#court_complex_code` change
     * flow first (which natively handles `@N`/`@Y` establishment flags and `#court_est_code`),
     * then falls back to same-origin `fetch('?p=cause_list/fillCauseList')` with synchronized
     * rolling `app_token`.
     */
    suspend fun fetchCauseListCourts(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        complexRawCode: String
    ): WebViewDropdownPayload = bridgeMutex.withLock {
        ensurePageLoaded(tier, forceReload = false)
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
                ${jsTokenHelpers()}
                function finish(obj) {
                    if (done) return;
                    done = true;
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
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

                function doFetch(estVal, retryWithEmpty) {
                    var tok = getTok();
                    var sp = new URLSearchParams();
                    sp.append('state_code', $safeState);
                    sp.append('dist_code', $safeDist);
                    sp.append('court_complex_code', $complexOnly);
                    sp.append('est_code', estVal);
                    sp.append('search_act', 'undefined');
                    sp.append('ajax_req', 'true');
                    if (tok) sp.append('app_token', tok);
                    fetch('?p=cause_list/fillCauseList', {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: sp.toString()
                    }).then(function(r) { return r.text(); }).then(function(txt) {
                        var newTok = syncTokFromText(txt) || getTok();
                        var hasOption = txt && txt.toLowerCase().indexOf('<option') !== -1;
                        if (!hasOption && retryWithEmpty && estVal !== $secondaryEstCode) {
                            doFetch($secondaryEstCode, false);
                        } else {
                            finish({ ok: true, rawText: txt, appToken: newTok });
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
                        ensureSelectOption(stateSel, $safeState);
                        stateSel.value = $safeState;
                        ensureSelectOption(distSel, $safeDist);
                        distSel.value = $safeDist;
                        ensureSelectOption(compSel, $safeRawComplex);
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
                                var tok = getTok();
                                if (tok) setTok(tok);
                                finish({ ok: true, options: opts, appToken: tok });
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
        parseBridgeResponse(CourtTier.DISTRICT_COURT, executeJs(js), includeHeaders = true)
    }

    suspend fun fetchDistrictAjaxViaWebView(
        endpoint: String,
        params: Map<String, String>,
        includeHeaders: Boolean
    ): WebViewDropdownPayload = bridgeMutex.withLock {
        ensurePageLoaded(CourtTier.DISTRICT_COURT, forceReload = false)
        val rawPayload = executeDistrictRawLocked(endpoint, params)
        parseRawTextIntoDropdown(CourtTier.DISTRICT_COURT, rawPayload, includeHeaders)
    }

    suspend fun fetchHighCourtAjaxViaWebView(
        params: Map<String, String>,
        includeHeaders: Boolean
    ): WebViewDropdownPayload = bridgeMutex.withLock {
        ensurePageLoaded(CourtTier.HIGH_COURT, forceReload = false)
        executeHighCourtAjaxLocked(params, includeHeaders)
    }

    /**
     * Fetches a fresh live CAPTCHA image inside the EXACT same Chromium WebView session
     * (`credentials: 'include'`) and returns raw PNG/JPEG bytes so cookie parity with
     * Cause List, Case Status, and CNR submissions is 100% guaranteed.
     */
    suspend fun fetchCaptchaBytes(tier: CourtTier): WebViewBinaryPayload = bridgeMutex.withLock {
        ensurePageLoaded(tier, forceReload = false)
        val urlsJson = if (tier == CourtTier.DISTRICT_COURT) {
            "['vendor/securimage/securimage_show.php', 'securimage/securimage_show.php']"
        } else {
            "['securimage/securimage_show.php', 'vendor/securimage/securimage_show.php']"
        }
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                ${jsTokenHelpers()}
                var candidates = $urlsJson;
                var idx = 0;
                function tryNext() {
                    if (idx >= candidates.length) {
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Could not load CAPTCHA image from official eCourts server.' }));
                        return;
                    }
                    var url = candidates[idx++] + '?' + Date.now() + '_' + Math.floor(Math.random() * 10000);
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
                                ECourtsAndroidBridge.onResult(reqId, JSON.stringify({
                                    ok: true,
                                    dataUrl: dataUrl,
                                    appToken: getTok()
                                }));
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
            })();
        """.trimIndent()

        val responseJson = executeJs(js)
        val obj = JSONObject(responseJson)
        if (!obj.optBoolean("ok", false)) {
            throw IOException(obj.optString("error", "Failed to load live CAPTCHA via browser session."))
        }
        val dataUrl = obj.optString("dataUrl")
        val b64 = dataUrl.substringAfter("base64,", "")
        if (b64.isBlank()) {
            throw IOException("Official eCourts returned an unreadable CAPTCHA image.")
        }
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        CookieManager.getInstance().flush()
        WebViewBinaryPayload(
            bytes = bytes,
            appToken = obj.optString("appToken").trim(),
            cookieHeader = getCookiesForTier(tier)
        )
    }

    /**
     * Posts a live form/AJAX request to District eCourts inside the same Chromium session,
     * automatically attaching the live rolling `app_token` and synchronizing the rotated token
     * from the server response back into the DOM.
     */
    suspend fun postDistrictRawViaWebView(
        endpoint: String,
        params: Map<String, String>
    ): WebViewRawPayload = bridgeMutex.withLock {
        ensurePageLoaded(CourtTier.DISTRICT_COURT, forceReload = false)
        executeDistrictRawLocked(endpoint, params)
    }

    /**
     * Posts a live form/AJAX request to High Court eCourts inside the same Chromium session.
     */
    suspend fun postHighCourtRawViaWebView(
        params: Map<String, String>
    ): WebViewRawPayload = bridgeMutex.withLock {
        ensurePageLoaded(CourtTier.HIGH_COURT, forceReload = false)
        executeHighCourtRawLocked(params)
    }

    /**
     * Downloads a binary asset (such as a signed official order PDF) inside the authenticated
     * Chromium session.
     */
    suspend fun fetchBinaryViaWebView(tier: CourtTier, relativeOrAbsoluteUrl: String): WebViewBinaryPayload =
        bridgeMutex.withLock {
            ensurePageLoaded(tier, forceReload = false)
            val safeUrl = JSONObject.quote(relativeOrAbsoluteUrl)
            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    ${jsTokenHelpers()}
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
                            ECourtsAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: true,
                                dataUrl: reader.result || '',
                                appToken: getTok()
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
                appToken = obj.optString("appToken").trim(),
                cookieHeader = getCookiesForTier(tier)
            )
        }

    /**
     * Forces a clean reload of the active tier's official eCourts page (e.g. if the server
     * reports an expired PHP session).
     */
    suspend fun resetSession(tier: CourtTier) = bridgeMutex.withLock {
        ensurePageLoaded(tier, forceReload = true)
    }

    fun getCookiesForTier(tier: CourtTier): String {
        val url = if (tier == CourtTier.HIGH_COURT) HC_MAIN_URL else DC_CAUSE_LIST_URL
        return runCatching { CookieManager.getInstance().getCookie(url).orEmpty() }.getOrDefault("")
    }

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
            loadedTier = null
        }
    }

    private suspend fun executeDistrictRawLocked(
        endpoint: String,
        params: Map<String, String>
    ): WebViewRawPayload {
        val paramsJson = JSONObject(params).toString()
        val safeEndpoint = JSONObject.quote(endpoint)
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                ${jsTokenHelpers()}
                try {
                    var pObj = $paramsJson;
                    var sp = new URLSearchParams();
                    Object.keys(pObj).forEach(function(k) { sp.append(k, pObj[k]); });
                    sp.append('ajax_req', 'true');
                    var tok = getTok();
                    if (tok) sp.append('app_token', tok);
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
                        var newTok = syncTokFromText(res.txt) || getTok();
                        if (res.status >= 400 && !res.txt) {
                            ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'eCourts server returned HTTP ' + res.status }));
                        } else {
                            ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, rawText: res.txt, appToken: newTok }));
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
            appToken = obj.optString("appToken").trim(),
            cookieHeader = getCookiesForTier(CourtTier.DISTRICT_COURT)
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
                            ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, rawText: res.txt, appToken: '' }));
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
            appToken = "",
            cookieHeader = getCookiesForTier(CourtTier.HIGH_COURT)
        )
    }

    private suspend fun executeHighCourtAjaxLocked(
        params: Map<String, String>,
        includeHeaders: Boolean
    ): WebViewDropdownPayload {
        val raw = executeHighCourtRawLocked(params)
        return parseRawTextIntoDropdown(CourtTier.HIGH_COURT, raw, includeHeaders)
    }

    private suspend fun ensurePageLoaded(tier: CourtTier, forceReload: Boolean) {
        if (!forceReload && pageReady && loadedTier == tier && webView != null) {
            // Quick sanity check that the DOM still has the live portal
            val alive = runCatching { isPortalDomReady() }.getOrDefault(false)
            if (alive) return
        }
        val targetUrl = if (tier == CourtTier.HIGH_COURT) HC_MAIN_URL else DC_CAUSE_LIST_URL
        loadUrlAndWait(tier, targetUrl)

        // Wait for WAF / HTTP 405 JS interstitials to settle and render the real portal DOM
        val readyAfterInitial = waitForPortalDomReady(maxAttempts = 18)
        if (!readyAfterInitial) {
            Log.w(TAG, "Initial WebView page did not expose #sess_state_code for ${tier.label}; reloading once.")
            loadUrlAndWait(tier, targetUrl)
            val readyAfterReload = waitForPortalDomReady(maxAttempts = 18)
            if (!readyAfterReload) {
                pageReady = false
                throw IOException("Official eCourts portal did not finish loading (WAF/network delay). Tap Retry.")
            }
        }

        // On District Court, make sure we have a valid live app_token stored in DOM/window
        if (tier == CourtTier.DISTRICT_COURT) {
            ensureDistrictAppTokenPresent()
        }
        pageReady = true
    }

    private suspend fun loadUrlAndWait(tier: CourtTier, targetUrl: String) {
        withTimeout(PAGE_LOAD_TIMEOUT_MS) {
            withContext(Dispatchers.Main) {
                suspendCancellableCoroutine<Unit> { cont ->
                    val wv = getOrCreateWebViewOnMain()
                    pageReady = false
                    loadedTier = tier
                    pageLoadContinuation = cont
                    cont.invokeOnCancellation {
                        if (pageLoadContinuation === cont) {
                            pageLoadContinuation = null
                        }
                    }
                    wv.loadUrl(targetUrl)
                }
            }
        }
    }

    private suspend fun waitForPortalDomReady(maxAttempts: Int): Boolean {
        for (attempt in 0 until maxAttempts) {
            val ready = runCatching { isPortalDomReady() }.getOrDefault(false)
            if (ready) return true
            delay(350L)
        }
        return false
    }

    private suspend fun isPortalDomReady(): Boolean {
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                try {
                    var sel = document.getElementById('sess_state_code') || document.getElementById('state_code') || document.querySelector('select[name*="state"]');
                    var count = sel && sel.options ? sel.options.length : 0;
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ready: count > 1, count: count }));
                } catch (e) {
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ready: false, count: 0 }));
                }
            })();
        """.trimIndent()
        val res = JSONObject(executeJs(js, timeoutMs = 4_000L))
        return res.optBoolean("ready", false)
    }

    private suspend fun ensureDistrictAppTokenPresent() {
        val js = """
            (function() {
                var reqId = %REQ_ID%;
                ${jsTokenHelpers()}
                var existing = getTok();
                if (existing) {
                    setTok(existing);
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, appToken: existing }));
                    return;
                }
                fetch('?p=casestatus/index', { credentials: 'include' })
                    .then(function(r) { return r.text(); })
                    .then(function(txt) {
                        var tok = syncTokFromText(txt) || getTok();
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, appToken: tok }));
                    })
                    .catch(function() {
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, appToken: '' }));
                    });
            })();
        """.trimIndent()
        runCatching { executeJs(js, timeoutMs = 8_000L) }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun getOrCreateWebViewOnMain(): WebView {
        webView?.let { return it }
        val wv = WebView(appContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.loadsImagesAutomatically = false
            settings.blockNetworkImage = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            addJavascriptInterface(JsBridge(), "ECourtsAndroidBridge")
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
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
                    if (request?.isForMainFrame == true) {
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
        tier: CourtTier,
        raw: WebViewRawPayload,
        includeHeaders: Boolean
    ): WebViewDropdownPayload {
        val rawText = raw.rawText.trim()
        if (rawText.isBlank()) {
            return WebViewDropdownPayload(
                options = emptyList(),
                appToken = raw.appToken,
                cookieHeader = raw.cookieHeader,
                diagnostic = "empty-raw"
            )
        }
        val token = raw.appToken.ifBlank { ECourtsHtmlParser.extractAppToken(rawText).orEmpty() }
        val parsedOptions = if (tier == CourtTier.HIGH_COURT) {
            ECourtsHtmlParser.parseHighCourtOptionResponse(rawText, includeHeaders = includeHeaders)
        } else {
            val htmlSnippet = extractHtmlFromPossibleJson(rawText)
            ECourtsHtmlParser.parseSelectOptions(htmlSnippet, includeHeaders = includeHeaders)
        }
        return WebViewDropdownPayload(
            options = parsedOptions,
            appToken = token,
            cookieHeader = raw.cookieHeader,
            diagnostic = "fetch:${parsedOptions.size}"
        )
    }

    private fun parseBridgeResponse(
        tier: CourtTier,
        payloadJson: String,
        includeHeaders: Boolean
    ): WebViewDropdownPayload {
        val obj = JSONObject(payloadJson)
        if (!obj.optBoolean("ok", false)) {
            throw IOException(obj.optString("error", "Headless eCourts bridge request failed."))
        }
        val cookieHeader = getCookiesForTier(tier)
        var appToken = obj.optString("appToken").trim()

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
                    appToken = appToken,
                    cookieHeader = cookieHeader,
                    diagnostic = "dom:${out.size}"
                )
            }
        }

        // 2. Raw text / JSON returned from same-origin fetch()
        val rawText = obj.optString("rawText").ifBlank { obj.optString("html") }.trim()
        if (rawText.isBlank()) {
            return WebViewDropdownPayload(
                options = emptyList(),
                appToken = appToken,
                cookieHeader = cookieHeader,
                diagnostic = "empty-raw"
            )
        }

        if (appToken.isBlank()) {
            appToken = ECourtsHtmlParser.extractAppToken(rawText).orEmpty()
        }

        val parsedOptions = if (tier == CourtTier.HIGH_COURT) {
            ECourtsHtmlParser.parseHighCourtOptionResponse(rawText, includeHeaders = includeHeaders)
        } else {
            val htmlSnippet = extractHtmlFromPossibleJson(rawText)
            ECourtsHtmlParser.parseSelectOptions(htmlSnippet, includeHeaders = includeHeaders)
        }

        Log.d(TAG, "Bridge parsed ${parsedOptions.size} option(s) for ${tier.label}, tokenPresent=${appToken.isNotBlank()}")
        return WebViewDropdownPayload(
            options = parsedOptions,
            appToken = appToken,
            cookieHeader = cookieHeader,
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

    private fun jsTokenHelpers(): String = """
        function ensureSelectOption(sel, val) {
            if (!sel || !val) return;
            for (var i = 0; i < sel.options.length; i++) {
                if (sel.options[i].value == val) return;
            }
            var opt = document.createElement('option');
            opt.value = val;
            opt.text = val;
            sel.appendChild(opt);
        }
        function setTok(t) {
            if (!t || t === 'undefined' || t === 'null') return;
            window.__ecourtsAppToken = t;
            try { window.app_token = t; } catch (ignore) {}
            var inputs = document.querySelectorAll('#app_token, input[name="app_token"]');
            for (var i = 0; i < inputs.length; i++) {
                inputs[i].value = t;
            }
        }
        function getTok() {
            var el = document.getElementById('app_token') || document.querySelector('input[name="app_token"]');
            if (el && el.value && el.value !== 'undefined' && el.value !== 'null') return el.value;
            if (typeof window.__ecourtsAppToken === 'string' && window.__ecourtsAppToken.length > 6) return window.__ecourtsAppToken;
            if (typeof window.app_token === 'string' && window.app_token.length > 6) return window.app_token;
            var links = document.querySelectorAll('a[href*="app_token="]');
            for (var i = 0; i < links.length; i++) {
                var m = links[i].href.match(/[?&]app_token=([a-zA-Z0-9_-]{8,})/);
                if (m && m[1]) return m[1];
            }
            var htmlMatch = document.documentElement.innerHTML.match(/app_token["']?\s*[:=]\s*["']([a-zA-Z0-9_-]{12,})["']/);
            if (htmlMatch && htmlMatch[1]) return htmlMatch[1];
            return '';
        }
        function syncTokFromText(txt) {
            if (!txt) return '';
            var found = '';
            try {
                var p = JSON.parse(txt);
                if (p && p.app_token && p.app_token !== 'undefined') found = String(p.app_token);
            } catch (ignore) {}
            if (!found) {
                var m = txt.match(/app_token["']?\s*[:=]\s*["']([a-zA-Z0-9_-]{8,})["']/);
                if (m && m[1]) found = m[1];
            }
            if (found) setTok(found);
            return found;
        }
    """.trimIndent()
}
