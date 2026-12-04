package com.example.network

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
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
private const val PAGE_LOAD_TIMEOUT_MS = 22_000L
private const val JS_CALL_TIMEOUT_MS = 18_000L

data class WebViewDropdownPayload(
    val options: List<ECourtsOption>,
    val appToken: String = "",
    val cookieHeader: String = "",
    val diagnostic: String = ""
)

/**
 * Off-screen headless Chromium WebView bridge for official eCourts India portals.
 *
 * Used automatically whenever direct HTTP AJAX calls encounter portal CSRF/WAF/cookie checks
 * or JS-computed `app_token` rotation. Executes real same-origin portal dropdown scripts and
 * `fetch()` calls inside the live Chromium session, then shares the verified cookies and
 * `app_token` back to [ECourtsLiveClient].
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
            val selectId = if (tier == CourtTier.DISTRICT_COURT) "sess_state_code" else "sess_state_code"
            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    try {
                        var sel = document.getElementById('$selectId') || document.getElementById('state_code') || document.querySelector('select[name*="state"]');
                        var opts = [];
                        if (sel) {
                            for (var i = 0; i < sel.options.length; i++) {
                                var o = sel.options[i];
                                opts.push({ code: o.value || '', label: (o.textContent || o.innerText || '').trim(), disabled: !!o.disabled });
                            }
                        }
                        var token = ${jsExtractTokenExpr()};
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
                    function finish(obj) {
                        if (done) return;
                        done = true;
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                    }
                    try {
                        var stateSel = document.getElementById('sess_state_code') || document.getElementById('state_code');
                        var distSel = document.getElementById('sess_dist_code') || document.getElementById('dist_code');
                        var token = ${jsExtractTokenExpr()};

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
                            var freshToken = ${jsExtractTokenExpr()} || token || '';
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
                                var updatedTok = ${jsExtractTokenExpr()} || freshToken;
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
                                    finish({ ok: true, options: opts, appToken: ${jsExtractTokenExpr()} || token || '' });
                                } else if (attempts >= 16) {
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
                function finish(obj) {
                    if (done) return;
                    done = true;
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify(obj));
                }
                try {
                    var stateSel = document.getElementById('sess_state_code');
                    var distSel = document.getElementById('sess_dist_code');
                    var compSel = document.getElementById('court_complex_code');
                    var token = ${jsExtractTokenExpr()};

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
                        var freshToken = ${jsExtractTokenExpr()} || token || '';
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
                            finish({ ok: true, rawText: txt, appToken: ${jsExtractTokenExpr()} || freshToken });
                        }).catch(function(err) {
                            finish({ ok: false, error: 'Fetch failed: ' + String(err) });
                        });
                    }

                    if (stateSel && distSel && compSel) {
                        stateSel.value = $safeState;
                        var hasDist = false;
                        for (var i = 0; i < distSel.options.length; i++) {
                            if (distSel.options[i].value == $safeDist) { hasDist = true; break; }
                        }
                        if (!hasDist) {
                            var opt = document.createElement('option');
                            opt.value = $safeDist;
                            opt.text = $safeDist;
                            distSel.appendChild(opt);
                        }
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
                                finish({ ok: true, options: opts, appToken: ${jsExtractTokenExpr()} || token || '' });
                            } else if (attempts >= 16) {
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

    suspend fun fetchDistrictAjaxViaWebView(
        endpoint: String,
        params: Map<String, String>,
        includeHeaders: Boolean
    ): WebViewDropdownPayload = bridgeMutex.withLock {
        ensurePageLoaded(CourtTier.DISTRICT_COURT, forceReload = false)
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
                    var tok = ${jsExtractTokenExpr()};
                    if (tok) sp.append('app_token', tok);
                    fetch($safeEndpoint, {
                        method: 'POST',
                        credentials: 'include',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                            'X-Requested-With': 'XMLHttpRequest'
                        },
                        body: sp.toString()
                    }).then(function(r) { return r.text(); }).then(function(txt) {
                        var newTok = tok;
                        try {
                            var parsed = JSON.parse(txt);
                            if (parsed && parsed.app_token) newTok = parsed.app_token;
                        } catch (ignore) {}
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, rawText: txt, appToken: newTok || '' }));
                    }).catch(function(err) {
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(err) }));
                    });
                } catch (e) {
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(e) }));
                }
            })();
        """.trimIndent()
        parseBridgeResponse(CourtTier.DISTRICT_COURT, executeJs(js), includeHeaders = includeHeaders)
    }

    suspend fun fetchHighCourtAjaxViaWebView(
        params: Map<String, String>,
        includeHeaders: Boolean
    ): WebViewDropdownPayload = bridgeMutex.withLock {
        ensurePageLoaded(CourtTier.HIGH_COURT, forceReload = false)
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
                    }).then(function(r) { return r.text(); }).then(function(txt) {
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, rawText: txt, appToken: '' }));
                    }).catch(function(err) {
                        ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(err) }));
                    });
                } catch (e) {
                    ECourtsAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: String(e) }));
                }
            })();
        """.trimIndent()
        parseBridgeResponse(CourtTier.HIGH_COURT, executeJs(js), includeHeaders = includeHeaders)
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

    private suspend fun ensurePageLoaded(tier: CourtTier, forceReload: Boolean) {
        if (!forceReload && pageReady && loadedTier == tier && webView != null) {
            return
        }
        val targetUrl = if (tier == CourtTier.HIGH_COURT) HC_MAIN_URL else DC_CAUSE_LIST_URL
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
                    pageReady = true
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

    private suspend fun executeJs(scriptTemplate: String): String = withTimeout(JS_CALL_TIMEOUT_MS) {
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
        if (!trimmed.startsWith("{")) return trimmed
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
            if (err.isNotBlank()) {
                throw IOException(ECourtsHtmlParser.unescapeInline(err))
            }
            trimmed
        }.getOrElse { ex ->
            if (ex is IOException) throw ex
            trimmed
        }
    }

    private fun jsExtractTokenExpr(): String = """
        (function() {
            var el = document.getElementById('app_token') || document.querySelector('input[name="app_token"]');
            if (el && el.value && el.value !== 'undefined') return el.value;
            if (typeof window.app_token === 'string' && window.app_token.length > 6) return window.app_token;
            var links = document.querySelectorAll('a[href*="app_token="]');
            for (var i = 0; i < links.length; i++) {
                var m = links[i].href.match(/[?&]app_token=([a-zA-Z0-9_-]{8,})/);
                if (m && m[1]) return m[1];
            }
            var htmlMatch = document.documentElement.innerHTML.match(/app_token["']?\s*[:=]\s*["']([a-zA-Z0-9_-]{12,})["']/);
            if (htmlMatch && htmlMatch[1]) return htmlMatch[1];
            return '';
        })()
    """.trimIndent()
}
