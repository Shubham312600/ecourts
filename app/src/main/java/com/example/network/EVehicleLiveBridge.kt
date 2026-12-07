package com.example.network

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import com.example.data.LiveChallanRecord
import com.example.data.LiveDlRecord
import com.example.data.LivePuccRecord
import com.example.data.LiveVahanRcRecord
import com.example.data.NativeVehicleServiceTab
import com.example.data.isValidLiveChallanRecord
import com.example.data.normalizeIndianPlate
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
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val EVEHICLE_BRIDGE_TAG = "EVehicleLiveBridge"
private const val EVEHICLE_PAGE_TIMEOUT_MS = 28_000L
private const val EVEHICLE_JS_TIMEOUT_MS = 25_000L

data class VehicleCaptchaSessionResult(
    val ok: Boolean,
    val captchaBitmap: Bitmap? = null,
    val requiresChassisOrEngine: Boolean = false,
    val portalNote: String? = null,
    val errorMessage: String? = null
)

data class VehicleChallanFetchResult(
    val ok: Boolean,
    val challans: List<LiveChallanRecord> = emptyList(),
    val message: String = "",
    val errorMessage: String? = null,
    val needsFreshCaptcha: Boolean = false,
    val requiresChassisOrEngine: Boolean = false
)

data class VehicleRcFetchResult(
    val ok: Boolean,
    val record: LiveVahanRcRecord? = null,
    val message: String = "",
    val errorMessage: String? = null,
    val needsFreshCaptcha: Boolean = false
)

data class VehiclePuccFetchResult(
    val ok: Boolean,
    val record: LivePuccRecord? = null,
    val message: String = "",
    val errorMessage: String? = null,
    val needsFreshCaptcha: Boolean = false
)

data class VehicleDlFetchResult(
    val ok: Boolean,
    val record: LiveDlRecord? = null,
    val message: String = "",
    val errorMessage: String? = null,
    val needsFreshCaptcha: Boolean = false
)

/**
 * Completely invisible, offscreen headless Chromium bridge for official Indian MoRTH / Parivahan /
 * Virtual Traffic Court portals. Never displays a visible WebView — fetches live CAPTCHAs,
 * submits queries in the exact same browser session, and parses structured native Kotlin records
 * (e-Challans, Vahan RC, PUCC, Virtual Court Challans, Sarathi DL) directly for native UI & eVehicle AI.
 */
class EVehicleLiveBridge(private val appContext: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val bridgeMutex = Mutex()
    private val pendingCallbacks = ConcurrentHashMap<String, CancellableContinuation<String>>()

    private var webView: WebView? = null
    private var loadedService: NativeVehicleServiceTab? = null
    private var loadedUrl: String = ""
    @Volatile
    private var pageLoadContinuation: CancellableContinuation<Unit>? = null

    fun destroy() {
        pendingCallbacks.values.forEach { cont ->
            if (cont.isActive) {
                runCatching { cont.cancel() }
            }
        }
        pendingCallbacks.clear()
        pageLoadContinuation?.let { cont ->
            if (cont.isActive) runCatching { cont.cancel() }
        }
        pageLoadContinuation = null
        loadedService = null
        loadedUrl = ""
        val cleanup = {
            val wv = webView
            webView = null
            if (wv != null) {
                runCatching {
                    wv.stopLoading()
                    wv.removeJavascriptInterface("EVehicleAndroidBridge")
                    wv.destroy()
                }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) cleanup() else mainHandler.post(cleanup)
    }

    private inner class JsBridge {
        @JavascriptInterface
        fun onResult(requestId: String, payloadJson: String) {
            val cont = pendingCallbacks.remove(requestId)
            if (cont != null && cont.isActive) {
                runCatching { cont.resume(payloadJson) }
            }
        }
    }

    private fun portalUrlFor(service: NativeVehicleServiceTab): String = when (service) {
        NativeVehicleServiceTab.ECHALLAN -> "https://echallan.parivahan.gov.in/index/accused-challan"
        NativeVehicleServiceTab.VAHAN_RC -> "https://vahan.parivahan.gov.in/nrservices/faces/user/citizen/searchstatus.xhtml"
        NativeVehicleServiceTab.PUCC -> "https://puc.parivahan.gov.in/puc/views/PucCertificate.xhtml"
        NativeVehicleServiceTab.VIRTUAL_COURT -> "https://vcourts.gov.in/virtualcourt/"
        NativeVehicleServiceTab.DRIVING_LICENCE -> "https://parivahan.gov.in/rcdlstatus/?pur_cd=101"
        NativeVehicleServiceTab.FASTAG -> "https://ihmcl.co.in/fastag/"
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun ensureWebViewOnMain(): WebView = withContext(Dispatchers.Main) {
        webView?.let { return@withContext it }
        val wv = WebView(appContext.applicationContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.loadsImagesAutomatically = true
            settings.blockNetworkImage = false
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.userAgentString =
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            addJavascriptInterface(JsBridge(), "EVehicleAndroidBridge")
            // Layout offscreen so government JS forms & CAPTCHA images render with real bounds
            layout(0, 0, 1080, 1920)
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
                    loadedUrl = url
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
                    if (request?.isForMainFrame == true) {
                        val cont = pageLoadContinuation
                        pageLoadContinuation = null
                        if (cont != null && cont.isActive) {
                            runCatching {
                                cont.resumeWithException(
                                    IllegalStateException("Portal load error: ${error?.description ?: "Network unavailable"}")
                                )
                            }
                        }
                    }
                }
            }
        }
        webView = wv
        wv
    }

    private suspend fun loadPageLocked(service: NativeVehicleServiceTab, forceReload: Boolean) {
        val wv = ensureWebViewOnMain()
        val targetUrl = portalUrlFor(service)
        if (!forceReload && loadedService == service && loadedUrl.isNotBlank()) {
            return
        }
        withTimeout(EVEHICLE_PAGE_TIMEOUT_MS) {
            suspendCancellableCoroutine<Unit> { cont ->
                pageLoadContinuation = cont
                mainHandler.post {
                    wv.stopLoading()
                    wv.loadUrl(targetUrl)
                }
                cont.invokeOnCancellation {
                    if (pageLoadContinuation === cont) pageLoadContinuation = null
                }
            }
        }
        loadedService = service
        delay(650)
    }

    private suspend fun evalBridgeJsLocked(jsTemplateWithReqId: String): JSONObject {
        val wv = ensureWebViewOnMain()
        val reqId = UUID.randomUUID().toString()
        val quotedReqId = JSONObject.quote(reqId)
        val innerScript = jsTemplateWithReqId.replace("%REQ_ID%", quotedReqId)
        val script = """
            try {
                $innerScript
            } catch (__evErr) {
                try {
                    EVehicleAndroidBridge.onResult($quotedReqId, JSON.stringify({
                        ok: false,
                        error: 'Portal script error: ' + String(__evErr && __evErr.message ? __evErr.message : __evErr),
                        needsFreshCaptcha: true
                    }));
                } catch (_e2) {}
            }
        """.trimIndent()
        val raw = withTimeout(EVEHICLE_JS_TIMEOUT_MS) {
            suspendCancellableCoroutine<String> { cont ->
                pendingCallbacks[reqId] = cont
                mainHandler.post {
                    wv.evaluateJavascript(script, null)
                }
                cont.invokeOnCancellation {
                    pendingCallbacks.remove(reqId)
                }
            }
        }
        return runCatching { JSONObject(raw) }.getOrElse {
            JSONObject().apply {
                put("ok", false)
                put("error", "Unexpected portal response format.")
            }
        }
    }

    private fun decodeDataUrlBitmap(dataUrl: String?): Bitmap? {
        if (dataUrl.isNullOrBlank()) return null
        val b64 = dataUrl.substringAfter("base64,", dataUrl).trim()
        if (b64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private val sharedCaptchaHelperJs = """
        function __evFindCaptchaEl() {
            var selectors = [
                'img#captcha_image', 'img#captchaImg', 'img#capimg', 'img#captcha',
                'img[id*="captcha" i]', 'img[id*="cap" i]', 'img[src*="captcha" i]',
                'img[src*="securimage" i]', 'img[src*="jcaptcha" i]', 'img[alt*="captcha" i]',
                'img[class*="captcha" i]', 'canvas[id*="captcha" i]', 'canvas[class*="captcha" i]'
            ];
            for (var i = 0; i < selectors.length; i++) {
                var nodes = document.querySelectorAll(selectors[i]);
                for (var j = 0; j < nodes.length; j++) {
                    var el = nodes[j];
                    var rect = el.getBoundingClientRect ? el.getBoundingClientRect() : { width: 100, height: 30 };
                    var style = window.getComputedStyle ? window.getComputedStyle(el) : null;
                    if (style && (style.display === 'none' || style.visibility === 'hidden')) continue;
                    if (el.tagName === 'CANVAS' && el.width > 20 && el.height > 10) return el;
                    if (el.tagName === 'IMG' && (el.naturalWidth > 20 || rect.width > 20 || (el.src && el.src.length > 8))) return el;
                }
            }
            return null;
        }
        function __evCaptureElementToDataUrl(el, cb) {
            if (!el) { cb(''); return; }
            try {
                if (el.tagName === 'CANVAS') {
                    cb(el.toDataURL('image/png'));
                    return;
                }
                var w = el.naturalWidth || el.width || 180;
                var h = el.naturalHeight || el.height || 55;
                var c = document.createElement('canvas');
                c.width = w;
                c.height = h;
                var ctx = c.getContext('2d');
                ctx.fillStyle = '#FFFFFF';
                ctx.fillRect(0, 0, w, h);
                ctx.drawImage(el, 0, 0, w, h);
                var dataUrl = c.toDataURL('image/png');
                if (dataUrl && dataUrl.length > 100) { cb(dataUrl); return; }
            } catch (e) {}
            try {
                if (el.src) {
                    fetch(el.src, { credentials: 'include' })
                        .then(function(r) { return r.blob(); })
                        .then(function(blob) {
                            var reader = new FileReader();
                            reader.onloadend = function() { cb(reader.result || ''); };
                            reader.readAsDataURL(blob);
                        })
                        .catch(function() { cb(''); });
                    return;
                }
            } catch (e2) {}
            cb('');
        }
        function __evSetInputValue(el, val) {
            if (!el) return;
            try {
                el.focus();
                var proto = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');
                if (proto && proto.set) proto.set.call(el, val);
                else el.value = val;
                el.dispatchEvent(new Event('input', { bubbles: true }));
                el.dispatchEvent(new Event('change', { bubbles: true }));
                el.dispatchEvent(new KeyboardEvent('keyup', { bubbles: true }));
                el.blur();
            } catch (e) { el.value = val; }
        }
    """.trimIndent()

    // =========================================================================
    // 1. PARIVAHAN TRAFFIC e-CHALLAN (echallan.parivahan.gov.in)
    // =========================================================================

    suspend fun prepareEChallanSession(
        searchMode: String = "VEHICLE",
        forceReload: Boolean = true
    ): VehicleCaptchaSessionResult = bridgeMutex.withLock {
        return try {
            loadPageLocked(NativeVehicleServiceTab.ECHALLAN, forceReload = forceReload)
            val safeMode = JSONObject.quote(searchMode.uppercase())
            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedCaptchaHelperJs
                    var mode = $safeMode;
                    try {
                        var labels = document.querySelectorAll('label, input[type="radio"], a, button');
                        for (var i = 0; i < labels.length; i++) {
                            var el = labels[i];
                            var txt = ((el.textContent || el.innerText || el.value || el.id || '') + '').toLowerCase();
                            var match = (mode === 'VEHICLE' && (txt.indexOf('vehicle') !== -1 || txt.indexOf('rc') !== -1)) ||
                                        (mode === 'CHALLAN' && txt.indexOf('challan') !== -1) ||
                                        (mode === 'DL' && (txt.indexOf('dl') !== -1 || txt.indexOf('licence') !== -1 || txt.indexOf('license') !== -1));
                            if (match && (el.tagName === 'INPUT' || el.tagName === 'LABEL')) {
                                el.click();
                                break;
                            }
                        }
                    } catch (ignore) {}
                    var attempts = 0;
                    function pollCaptcha() {
                        attempts++;
                        var cap = __evFindCaptchaEl();
                        var hasChassis = !!document.querySelector('input[id*="chassis" i], input[name*="chassis" i], input[placeholder*="chassis" i], input[id*="engine" i], input[placeholder*="engine" i]');
                        var bodyTxt = (document.body ? (document.body.innerText || '') : '').toLowerCase();
                        var note = '';
                        if (bodyTxt.indexOf('otp') !== -1 && !cap) {
                            note = 'Parivahan e-Challan is requesting mobile OTP verification right now.';
                        }
                        if (cap && (cap.tagName === 'CANVAS' || (cap.complete && cap.naturalWidth > 20))) {
                            __evCaptureElementToDataUrl(cap, function(dataUrl) {
                                EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                    ok: !!dataUrl,
                                    captchaDataUrl: dataUrl,
                                    requiresChassis: hasChassis || mode === 'VEHICLE',
                                    portalNote: note,
                                    error: dataUrl ? '' : 'Could not decode e-Challan CAPTCHA image.'
                                }));
                            });
                            return;
                        }
                        if (attempts < 22) {
                            setTimeout(pollCaptcha, 250);
                        } else {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false,
                                requiresChassis: hasChassis || mode === 'VEHICLE',
                                portalNote: note,
                                error: note || 'Parivahan e-Challan CAPTCHA did not appear (government server slow or under maintenance). Tap Refresh to retry.'
                            }));
                        }
                    }
                    setTimeout(pollCaptcha, 350);
                })();
            """.trimIndent()
            val obj = evalBridgeJsLocked(js)
            val bmp = decodeDataUrlBitmap(obj.optString("captchaDataUrl"))
            VehicleCaptchaSessionResult(
                ok = obj.optBoolean("ok", false) && bmp != null,
                captchaBitmap = bmp,
                requiresChassisOrEngine = obj.optBoolean("requiresChassis", searchMode.equals("VEHICLE", true)),
                portalNote = obj.optString("portalNote").takeIf { it.isNotBlank() },
                errorMessage = obj.optString("error").takeIf { it.isNotBlank() }
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "prepareEChallanSession failed", e)
            VehicleCaptchaSessionResult(
                ok = false,
                requiresChassisOrEngine = searchMode.equals("VEHICLE", true),
                errorMessage = "Parivahan e-Challan connection failed: ${e.message ?: "Network error"}"
            )
        }
    }

    suspend fun submitEChallanSession(
        searchMode: String,
        registrationNumber: String,
        challanNumber: String,
        dlNumber: String,
        last5ChassisOrEngine: String,
        captchaText: String
    ): VehicleChallanFetchResult = bridgeMutex.withLock {
        return try {
            if (loadedService != NativeVehicleServiceTab.ECHALLAN) {
                return VehicleChallanFetchResult(
                    ok = false,
                    errorMessage = "Session expired. Refreshing live e-Challan CAPTCHA…",
                    needsFreshCaptcha = true
                )
            }
            val cleanPlate = normalizeIndianPlate(registrationNumber)
            val safeMode = JSONObject.quote(searchMode.uppercase())
            val safePlate = JSONObject.quote(cleanPlate)
            val safeChallan = JSONObject.quote(challanNumber.trim())
            val safeDl = JSONObject.quote(dlNumber.trim().uppercase())
            val safeLast5 = JSONObject.quote(last5ChassisOrEngine.trim().uppercase())
            val safeCaptcha = JSONObject.quote(captchaText.trim())

            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedCaptchaHelperJs
                    var mode = $safeMode;
                    var plate = $safePlate;
                    var challanNo = $safeChallan;
                    var dlNo = $safeDl;
                    var last5 = $safeLast5;
                    var capVal = $safeCaptcha;

                    function findVisible(selectors) {
                        for (var i = 0; i < selectors.length; i++) {
                            var list = document.querySelectorAll(selectors[i]);
                            for (var j = 0; j < list.length; j++) {
                                var el = list[j];
                                var st = window.getComputedStyle ? window.getComputedStyle(el) : null;
                                if (st && (st.display === 'none' || st.visibility === 'hidden')) continue;
                                if (!el.disabled) return el;
                            }
                        }
                        return null;
                    }

                    if (mode === 'VEHICLE') {
                        var vIn = findVisible(['#vehicle_number', 'input[name*="vehicle" i]', 'input[id*="vehicle" i]', 'input[placeholder*="vehicle" i]', 'input[placeholder*="reg" i]']);
                        __evSetInputValue(vIn, plate);
                        if (last5) {
                            var cIn = findVisible(['#chassis_number', '#engine_number', 'input[name*="chassis" i]', 'input[id*="chassis" i]', 'input[placeholder*="chassis" i]', 'input[placeholder*="engine" i]']);
                            __evSetInputValue(cIn, last5);
                        }
                    } else if (mode === 'CHALLAN') {
                        var chIn = findVisible(['#challan_number', 'input[name*="challan" i]', 'input[id*="challan" i]', 'input[placeholder*="challan" i]']);
                        __evSetInputValue(chIn, challanNo);
                    } else if (mode === 'DL') {
                        var dlIn = findVisible(['#dl_number', 'input[name*="dl" i]', 'input[id*="dl" i]', 'input[placeholder*="dl" i]', 'input[placeholder*="licence" i]']);
                        __evSetInputValue(dlIn, dlNo);
                    }

                    var capIn = findVisible(['#captcha', 'input[name*="captcha" i]', 'input[id*="captcha" i]', 'input[placeholder*="captcha" i]']);
                    __evSetInputValue(capIn, capVal);

                    var btn = findVisible(['#get_detail', 'button[type="submit"]', 'input[type="submit"]']);
                    if (!btn) {
                        var btns = document.querySelectorAll('button, input[type="button"], a.btn');
                        for (var b = 0; b < btns.length; b++) {
                            var t = (btns[b].textContent || btns[b].value || '').toLowerCase();
                            if (t.indexOf('get detail') !== -1 || t.indexOf('submit') !== -1 || t.indexOf('search') !== -1) {
                                btn = btns[b];
                                break;
                            }
                        }
                    }
                    if (!btn) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            ok: false, error: 'Could not locate Get Detail button on e-Challan portal.', needsFreshCaptcha: true
                        }));
                        return;
                    }
                    btn.click();

                    var checks = 0;
                    function inspectDom() {
                        checks++;
                        var bodyText = (document.body ? (document.body.innerText || '') : '').replace(/\s+/g, ' ').trim();
                        var lower = bodyText.toLowerCase();

                        // 1. Check for tables with genuine challan rows (skip hidden/datepicker calendars)
                        function isCalendarOrHiddenTable(tbl, hdrs) {
                            if (!tbl) return true;
                            try {
                                var cs = window.getComputedStyle(tbl);
                                if (cs && (cs.display === 'none' || cs.visibility === 'hidden' || cs.opacity === '0')) return true;
                            } catch (e) {}
                            if (tbl.offsetParent === null && tbl.offsetWidth === 0 && tbl.offsetHeight === 0) return true;
                            var cur = tbl;
                            for (var depth = 0; depth < 6 && cur; depth++) {
                                var meta = ((cur.className || '') + ' ' + (cur.id || '')).toLowerCase();
                                if (/datepicker|calendar|datetime|ui-datepicker|flatpickr|pikaday|month|year-picker/.test(meta)) return true;
                                cur = cur.parentElement;
                            }
                            var weekdayHits = 0;
                            for (var i = 0; i < hdrs.length; i++) {
                                if (/^(su|mo|tu|we|th|fr|sa|sun|mon|tue|wed|thu|fri|sat)$/.test(hdrs[i])) weekdayHits++;
                            }
                            return weekdayHits >= 4;
                        }
                        function looksLikeCalendarRow(cells) {
                            var nonEmpty = 0, dayNums = 0;
                            for (var i = 0; i < cells.length; i++) {
                                var v = (cells[i] || '').trim();
                                if (!v) continue;
                                nonEmpty++;
                                if (/^\d{1,2}$/.test(v) && parseInt(v, 10) >= 1 && parseInt(v, 10) <= 31) dayNums++;
                            }
                            return nonEmpty >= 4 && dayNums >= Math.ceil(nonEmpty * 0.7);
                        }
                        var rowsOut = [];
                        var tables = document.querySelectorAll('table');
                        for (var ti = 0; ti < tables.length; ti++) {
                            var headers = [];
                            var ths = tables[ti].querySelectorAll('thead th, tr:first-child th');
                            for (var hi = 0; hi < ths.length; hi++) {
                                headers.push((ths[hi].innerText || '').trim().toLowerCase());
                            }
                            if (isCalendarOrHiddenTable(tables[ti], headers)) continue;
                            var headerBlob = headers.join(' ');
                            var hasChallanHeader = /challan|violator|accused|amount|fine|offence|offense|status|rc|dl|cnr|case|court|receipt|payment/.test(headerBlob);
                            var trs = tables[ti].querySelectorAll('tbody tr');
                            if (trs.length === 0) trs = tables[ti].querySelectorAll('tr');
                            for (var ri = 0; ri < trs.length; ri++) {
                                var tds = trs[ri].querySelectorAll('td');
                                if (tds.length < 4) continue;
                                var cells = [];
                                for (var ci = 0; ci < tds.length; ci++) {
                                    cells.push((tds[ci].innerText || '').replace(/\s+/g, ' ').trim());
                                }
                                if (looksLikeCalendarRow(cells)) continue;
                                var joined = cells.join(' ');
                                var joinedLower = joined.toLowerCase();
                                if (joinedLower.indexOf('no record') !== -1 || joinedLower.indexOf('not found') !== -1) continue;
                                var hasChallanToken = /[A-Z]{2}[A-Z0-9]{4,}\d{3,}/i.test(joined) || /\d{2,4}[-/]\d{2}[-/]\d{2,4}/.test(joined) || /pending|dispos|paid|court|challan/i.test(joined);
                                if (!hasChallanHeader && !hasChallanToken) continue;
                                rowsOut.push({ headers: headers, cells: cells });
                            }
                        }
                        if (rowsOut.length > 0) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: true, rows: rowsOut, message: 'Fetched ' + rowsOut.length + ' live challan record(s) from Parivahan.'
                            }));
                            return;
                        }

                        // 2. Check for explicit no-challan / error messages
                        if (lower.indexOf('challan not found') !== -1 || lower.indexOf('no challan found') !== -1 || lower.indexOf('no record found') !== -1) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: true, rows: [], message: 'No pending challans found on official Parivahan e-Challan!'
                            }));
                            return;
                        }
                        if (lower.indexOf('invalid captcha') !== -1 || lower.indexOf('captcha mismatch') !== -1 || lower.indexOf('enter valid captcha') !== -1 || lower.indexOf('wrong captcha') !== -1) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false, error: 'Invalid CAPTCHA entered. Please enter the new CAPTCHA.', needsFreshCaptcha: true
                            }));
                            return;
                        }
                        if (lower.indexOf('chassis') !== -1 && (lower.indexOf('not match') !== -1 || lower.indexOf('invalid') !== -1 || lower.indexOf('enter') !== -1 || lower.indexOf('required') !== -1)) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false, error: 'Parivahan requires the exact last 5 characters of Chassis or Engine Number (printed on your RC card).', requiresChassis: true, needsFreshCaptcha: true
                            }));
                            return;
                        }
                        if (lower.indexOf('otp') !== -1 && (lower.indexOf('enter otp') !== -1 || lower.indexOf('sent to') !== -1 || lower.indexOf('verify otp') !== -1)) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false, error: 'Parivahan requested mobile OTP verification on this lookup. Try checking by Challan Number or Virtual Traffic Court.', needsFreshCaptcha: false
                            }));
                            return;
                        }

                        if (checks < 26) {
                            setTimeout(inspectDom, 350);
                        } else {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false,
                                error: 'Parivahan e-Challan did not return a result table in time. Verify Vehicle No., last 5 Chassis/Engine digits, and CAPTCHA.',
                                needsFreshCaptcha: true
                            }));
                        }
                    }
                    setTimeout(inspectDom, 800);
                })();
            """.trimIndent()

            val obj = evalBridgeJsLocked(js)
            val ok = obj.optBoolean("ok", false)
            val parsed = parseChallanRowsJson(
                rowsArr = obj.optJSONArray("rows"),
                fallbackPlate = cleanPlate,
                sourcePortal = "Parivahan e-Challan"
            )
            VehicleChallanFetchResult(
                ok = ok,
                challans = parsed,
                message = obj.optString("message"),
                errorMessage = obj.optString("error").takeIf { it.isNotBlank() },
                needsFreshCaptcha = obj.optBoolean("needsFreshCaptcha", false),
                requiresChassisOrEngine = obj.optBoolean("requiresChassis", false)
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "submitEChallanSession failed", e)
            VehicleChallanFetchResult(
                ok = false,
                errorMessage = "e-Challan submission failed: ${e.message ?: "Network error"}",
                needsFreshCaptcha = true
            )
        }
    }

    // =========================================================================
    // 2. PARIVAHAN VAHAN RC STATUS (vahan.parivahan.gov.in)
    // =========================================================================

    suspend fun prepareVahanRcSession(forceReload: Boolean = true): VehicleCaptchaSessionResult = bridgeMutex.withLock {
        return try {
            loadPageLocked(NativeVehicleServiceTab.VAHAN_RC, forceReload = forceReload)
            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedCaptchaHelperJs
                    var attempts = 0;
                    function poll() {
                        attempts++;
                        var urlNow = (window.location.href || '').toLowerCase();
                        var bodyTxt = (document.body ? (document.body.innerText || '') : '').toLowerCase();
                        var isLoginGate = urlNow.indexOf('citizenlogin') !== -1 ||
                            (bodyTxt.indexOf('mobile number') !== -1 && bodyTxt.indexOf('enter mobile') !== -1 && !document.querySelector('input[id*="regn" i]'));
                        var cap = __evFindCaptchaEl();
                        if (isLoginGate) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false,
                                portalNote: 'MoRTH Vahan Citizen Search currently requires citizen mobile login on Parivahan servers. Your instant RTO decode, My Garage RC Vault, Live e-Challan, and Live PUCC verification remain fully available inside eVehicle!',
                                error: 'Vahan Citizen RC portal requires citizen mobile OTP login on government servers.'
                            }));
                            return;
                        }
                        if (cap && (cap.tagName === 'CANVAS' || (cap.complete && cap.naturalWidth > 20))) {
                            __evCaptureElementToDataUrl(cap, function(dataUrl) {
                                EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                    ok: !!dataUrl,
                                    captchaDataUrl: dataUrl,
                                    error: dataUrl ? '' : 'Could not decode Vahan CAPTCHA image.'
                                }));
                            });
                            return;
                        }
                        if (attempts < 20) {
                            setTimeout(poll, 250);
                        } else {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false,
                                portalNote: 'Parivahan Vahan server is currently slow or gated behind citizen login.',
                                error: 'Vahan RC CAPTCHA could not be loaded right now. Tap Refresh to retry.'
                            }));
                        }
                    }
                    setTimeout(poll, 350);
                })();
            """.trimIndent()
            val obj = evalBridgeJsLocked(js)
            val bmp = decodeDataUrlBitmap(obj.optString("captchaDataUrl"))
            VehicleCaptchaSessionResult(
                ok = obj.optBoolean("ok", false) && bmp != null,
                captchaBitmap = bmp,
                portalNote = obj.optString("portalNote").takeIf { it.isNotBlank() },
                errorMessage = obj.optString("error").takeIf { it.isNotBlank() }
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "prepareVahanRcSession failed", e)
            VehicleCaptchaSessionResult(
                ok = false,
                errorMessage = "Parivahan Vahan connection failed: ${e.message ?: "Network error"}"
            )
        }
    }

    suspend fun submitVahanRcSession(
        registrationNumber: String,
        captchaText: String
    ): VehicleRcFetchResult = bridgeMutex.withLock {
        return try {
            if (loadedService != NativeVehicleServiceTab.VAHAN_RC) {
                return VehicleRcFetchResult(
                    ok = false,
                    errorMessage = "Session expired. Refreshing Vahan CAPTCHA…",
                    needsFreshCaptcha = true
                )
            }
            val cleanPlate = normalizeIndianPlate(registrationNumber)
            val prefix = if (cleanPlate.length > 4) cleanPlate.dropLast(4) else cleanPlate
            val last4 = if (cleanPlate.length > 4) cleanPlate.takeLast(4) else ""

            val safePlate = JSONObject.quote(cleanPlate)
            val safePrefix = JSONObject.quote(prefix)
            val safeLast4 = JSONObject.quote(last4)
            val safeCaptcha = JSONObject.quote(captchaText.trim())

            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedCaptchaHelperJs
                    var plate = $safePlate;
                    var prefix = $safePrefix;
                    var last4 = $safeLast4;
                    var capVal = $safeCaptcha;

                    var r1 = document.querySelector('input[id*="regn_no1" i], input[name*="regn_no1" i]');
                    var r2 = document.querySelector('input[id*="regn_no2" i], input[name*="regn_no2" i]');
                    if (r1 && r2) {
                        __evSetInputValue(r1, prefix);
                        __evSetInputValue(r2, last4);
                    } else {
                        var single = document.querySelector('input[id*="regn" i], input[name*="regn" i], input[placeholder*="vehicle" i]');
                        __evSetInputValue(single, plate);
                    }
                    var capIn = document.querySelector('input[id*="captcha" i], input[name*="captcha" i], input[id*="txt_ALPHA_NUMERIC" i]');
                    __evSetInputValue(capIn, capVal);

                    var btn = document.querySelector('button[id*="vahan" i], button[type="submit"], input[type="submit"]');
                    if (!btn) {
                        var btns = document.querySelectorAll('button, input[type="button"]');
                        for (var i = 0; i < btns.length; i++) {
                            var t = (btns[i].textContent || btns[i].value || '').toLowerCase();
                            if (t.indexOf('search') !== -1 || t.indexOf('vahan') !== -1 || t.indexOf('submit') !== -1) {
                                btn = btns[i];
                                break;
                            }
                        }
                    }
                    if (!btn) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Could not locate Vahan Search button.', needsFreshCaptcha: true }));
                        return;
                    }
                    btn.click();

                    var checks = 0;
                    function inspect() {
                        checks++;
                        var text = (document.body ? (document.body.innerText || '') : '').replace(/\s+/g, ' ');
                        var lower = text.toLowerCase();
                        if (lower.indexOf('verification code') !== -1 && (lower.indexOf('mismatch') !== -1 || lower.indexOf('invalid') !== -1)) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Invalid CAPTCHA. Please try again.', needsFreshCaptcha: true }));
                            return;
                        }
                        if (lower.indexOf('not found') !== -1 || lower.indexOf('no record') !== -1) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Vehicle registration number not found on Vahan portal.', needsFreshCaptcha: false }));
                            return;
                        }
                        var kv = {};
                        var trs = document.querySelectorAll('table tr');
                        for (var r = 0; r < trs.length; r++) {
                            var cells = trs[r].querySelectorAll('td, th');
                            for (var c = 0; c + 1 < cells.length; c += 2) {
                                var k = (cells[c].innerText || '').replace(/[:\s]+/g, ' ').trim();
                                var v = (cells[c + 1].innerText || '').replace(/\s+/g, ' ').trim();
                                if (k && v && k.length < 50 && v.length < 180) kv[k] = v;
                            }
                        }
                        var keys = Object.keys(kv);
                        if (keys.length >= 3 && (lower.indexOf('owner') !== -1 || lower.indexOf('maker') !== -1 || lower.indexOf('fuel') !== -1 || lower.indexOf('fitness') !== -1)) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, fields: kv }));
                            return;
                        }
                        if (checks < 24) {
                            setTimeout(inspect, 350);
                        } else {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false, error: 'Vahan RC details did not load in time. Please refresh CAPTCHA and retry.', needsFreshCaptcha: true
                            }));
                        }
                    }
                    setTimeout(inspect, 900);
                })();
            """.trimIndent()

            val obj = evalBridgeJsLocked(js)
            if (!obj.optBoolean("ok", false)) {
                return VehicleRcFetchResult(
                    ok = false,
                    errorMessage = obj.optString("error", "Could not fetch Vahan RC details."),
                    needsFreshCaptcha = obj.optBoolean("needsFreshCaptcha", true)
                )
            }
            val fieldsObj = obj.optJSONObject("fields") ?: JSONObject()
            val map = linkedMapOf<String, String>()
            val it = fieldsObj.keys()
            while (it.hasNext()) {
                val k = it.next()
                map[k.lowercase()] = fieldsObj.optString(k).trim()
            }
            fun pick(vararg needles: String): String =
                map.entries.firstOrNull { (k, v) -> v.isNotBlank() && needles.any { k.contains(it) } }?.value.orEmpty()

            val rec = LiveVahanRcRecord(
                registrationNumber = cleanPlate,
                ownerName = pick("owner name", "owner"),
                makerModel = pick("maker / model", "maker", "model"),
                vehicleClass = pick("vehicle class", "class"),
                fuelType = pick("fuel"),
                emissionNorms = pick("emission", "norms"),
                rtoOffice = pick("registering authority", "rto"),
                registrationDate = pick("registration date", "regn date"),
                fitnessValidUpto = pick("fitness", "regn upto", "valid upto"),
                mvTaxValidUpto = pick("mv tax", "tax upto"),
                insuranceCompany = pick("insurance company", "insurer"),
                insurancePolicyNo = pick("policy"),
                insuranceValidUpto = pick("insurance upto", "insurance valid"),
                puccValidUpto = pick("pucc upto", "puc upto", "pucc valid"),
                puccNumber = pick("pucc no", "puc no"),
                rcStatus = pick("rc status", "status").ifBlank { "ACTIVE" },
                financer = pick("financer", "hypothecation"),
                chassisMasked = pick("chassis"),
                engineMasked = pick("engine"),
                fetchedAtMillis = System.currentTimeMillis()
            )
            VehicleRcFetchResult(
                ok = true,
                record = rec,
                message = "Live Vahan RC details fetched for $cleanPlate."
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "submitVahanRcSession failed", e)
            VehicleRcFetchResult(
                ok = false,
                errorMessage = "Vahan RC lookup failed: ${e.message ?: "Network error"}",
                needsFreshCaptcha = true
            )
        }
    }

    // =========================================================================
    // 3. PARIVAHAN PUCC CERTIFICATE (puc.parivahan.gov.in)
    // =========================================================================

    suspend fun preparePuccSession(forceReload: Boolean = true): VehicleCaptchaSessionResult = bridgeMutex.withLock {
        return try {
            loadPageLocked(NativeVehicleServiceTab.PUCC, forceReload = forceReload)
            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedCaptchaHelperJs
                    var attempts = 0;
                    function poll() {
                        attempts++;
                        var cap = __evFindCaptchaEl();
                        if (cap && (cap.tagName === 'CANVAS' || (cap.complete && cap.naturalWidth > 20))) {
                            __evCaptureElementToDataUrl(cap, function(dataUrl) {
                                EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                    ok: !!dataUrl,
                                    captchaDataUrl: dataUrl,
                                    requiresChassis: true,
                                    error: dataUrl ? '' : 'Could not decode PUCC CAPTCHA image.'
                                }));
                            });
                            return;
                        }
                        if (attempts < 22) {
                            setTimeout(poll, 250);
                        } else {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false,
                                requiresChassis: true,
                                error: 'Parivahan PUCC CAPTCHA did not load. Tap Refresh to retry.'
                            }));
                        }
                    }
                    setTimeout(poll, 350);
                })();
            """.trimIndent()
            val obj = evalBridgeJsLocked(js)
            val bmp = decodeDataUrlBitmap(obj.optString("captchaDataUrl"))
            VehicleCaptchaSessionResult(
                ok = obj.optBoolean("ok", false) && bmp != null,
                captchaBitmap = bmp,
                requiresChassisOrEngine = true,
                errorMessage = obj.optString("error").takeIf { it.isNotBlank() }
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "preparePuccSession failed", e)
            VehicleCaptchaSessionResult(
                ok = false,
                requiresChassisOrEngine = true,
                errorMessage = "Parivahan PUCC connection failed: ${e.message ?: "Network error"}"
            )
        }
    }

    suspend fun submitPuccSession(
        registrationNumber: String,
        last5Chassis: String,
        captchaText: String
    ): VehiclePuccFetchResult = bridgeMutex.withLock {
        return try {
            if (loadedService != NativeVehicleServiceTab.PUCC) {
                return VehiclePuccFetchResult(
                    ok = false,
                    errorMessage = "PUCC session expired. Refreshing CAPTCHA…",
                    needsFreshCaptcha = true
                )
            }
            val cleanPlate = normalizeIndianPlate(registrationNumber)
            val safePlate = JSONObject.quote(cleanPlate)
            val safeLast5 = JSONObject.quote(last5Chassis.trim().uppercase())
            val safeCaptcha = JSONObject.quote(captchaText.trim())

            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedCaptchaHelperJs
                    var plate = $safePlate;
                    var last5 = $safeLast5;
                    var capVal = $safeCaptcha;

                    var inputs = Array.prototype.slice.call(document.querySelectorAll('input[type="text"], input:not([type])')).filter(function(el) {
                        var st = window.getComputedStyle ? window.getComputedStyle(el) : null;
                        return !el.disabled && (!st || (st.display !== 'none' && st.visibility !== 'hidden'));
                    });
                    var regIn = document.querySelector('input[id*="reg" i], input[name*="reg" i]') || inputs[0];
                    var chIn = document.querySelector('input[id*="chasi" i], input[id*="chassis" i], input[name*="chasi" i]')
                        || inputs.filter(function(el) { return el !== regIn; })[0];
                    var capIn = document.querySelector('input[id*="cap" i], input[name*="cap" i], input[placeholder*="captcha" i]');
                    if (!capIn || capIn === regIn || capIn === chIn) {
                        var remPuc = inputs.filter(function(el) { return el !== regIn && el !== chIn; });
                        capIn = remPuc[remPuc.length - 1] || null;
                    }

                    __evSetInputValue(regIn, plate);
                    __evSetInputValue(chIn, last5);
                    __evSetInputValue(capIn, capVal);

                    var btn = document.querySelector('button[type="submit"], input[type="submit"]');
                    if (!btn) {
                        var btns = document.querySelectorAll('button, input[type="button"]');
                        for (var i = 0; i < btns.length; i++) {
                            var t = (btns[i].textContent || btns[i].value || '').toLowerCase();
                            if (t.indexOf('puc') !== -1 || t.indexOf('detail') !== -1 || t.indexOf('submit') !== -1) {
                                btn = btns[i];
                                break;
                            }
                        }
                    }
                    if (!btn) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Could not find PUC Details submit button.', needsFreshCaptcha: true }));
                        return;
                    }
                    btn.click();

                    var checks = 0;
                    function inspect() {
                        checks++;
                        var text = (document.body ? (document.body.innerText || '') : '').replace(/\s+/g, ' ');
                        var lower = text.toLowerCase();
                        if (lower.indexOf('invalid captcha') !== -1 || lower.indexOf('wrong captcha') !== -1 || lower.indexOf('captcha does not match') !== -1) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Invalid CAPTCHA entered. Please enter the new CAPTCHA.', needsFreshCaptcha: true }));
                            return;
                        }
                        if (lower.indexOf('no record') !== -1 || lower.indexOf('not found') !== -1 || lower.indexOf('invalid chassis') !== -1) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'No PUCC certificate matched that Registration No. & Last 5 Chassis digits.', needsFreshCaptcha: true }));
                            return;
                        }
                        var kv = {};
                        var trs = document.querySelectorAll('table tr');
                        for (var r = 0; r < trs.length; r++) {
                            var cells = trs[r].querySelectorAll('td, th');
                            for (var c = 0; c + 1 < cells.length; c += 2) {
                                var k = (cells[c].innerText || '').replace(/[:\s]+/g, ' ').trim();
                                var v = (cells[c + 1].innerText || '').replace(/\s+/g, ' ').trim();
                                if (k && v && k.length < 50 && v.length < 160) kv[k] = v;
                            }
                        }
                        if (Object.keys(kv).length >= 2 && (lower.indexOf('valid upto') !== -1 || lower.indexOf('certificate') !== -1 || lower.indexOf('emission') !== -1)) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, fields: kv }));
                            return;
                        }
                        if (checks < 24) {
                            setTimeout(inspect, 350);
                        } else {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false, error: 'PUCC portal timed out waiting for certificate details. Verify last 5 Chassis digits and CAPTCHA.', needsFreshCaptcha: true
                            }));
                        }
                    }
                    setTimeout(inspect, 900);
                })();
            """.trimIndent()

            val obj = evalBridgeJsLocked(js)
            if (!obj.optBoolean("ok", false)) {
                return VehiclePuccFetchResult(
                    ok = false,
                    errorMessage = obj.optString("error", "Could not fetch PUCC certificate."),
                    needsFreshCaptcha = obj.optBoolean("needsFreshCaptcha", true)
                )
            }
            val fieldsObj = obj.optJSONObject("fields") ?: JSONObject()
            val map = linkedMapOf<String, String>()
            val it = fieldsObj.keys()
            while (it.hasNext()) {
                val k = it.next()
                map[k.lowercase()] = fieldsObj.optString(k).trim()
            }
            fun pick(vararg needles: String): String =
                map.entries.firstOrNull { (k, v) -> v.isNotBlank() && needles.any { k.contains(it) } }?.value.orEmpty()

            val rec = LivePuccRecord(
                registrationNumber = cleanPlate,
                certificateNumber = pick("certificate", "pucc no", "puc no"),
                testDate = pick("test date", "date of testing", "issue"),
                validUpto = pick("valid upto", "valid till", "validity", "expiry"),
                fuelType = pick("fuel"),
                emissionNorms = pick("norms", "emission", "bharat"),
                centreName = pick("centre", "center", "station"),
                status = pick("status").ifBlank { "Valid" },
                readingsSummary = map.entries
                    .filter { (k, _) -> k.contains("co") || k.contains("hc") || k.contains("smoke") || k.contains("rpm") }
                    .joinToString(" · ") { "${it.key.uppercase()}: ${it.value}" },
                fetchedAtMillis = System.currentTimeMillis()
            )
            VehiclePuccFetchResult(
                ok = true,
                record = rec,
                message = "Live PUCC certificate fetched for $cleanPlate."
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "submitPuccSession failed", e)
            VehiclePuccFetchResult(
                ok = false,
                errorMessage = "PUCC lookup failed: ${e.message ?: "Network error"}",
                needsFreshCaptcha = true
            )
        }
    }

    // =========================================================================
    // 4. eCOURTS VIRTUAL TRAFFIC COURT (vcourts.gov.in/virtualcourt/)
    // =========================================================================

    suspend fun prepareVirtualCourtSession(
        stateName: String = "Haryana",
        forceReload: Boolean = true
    ): VehicleCaptchaSessionResult = bridgeMutex.withLock {
        return try {
            loadPageLocked(NativeVehicleServiceTab.VIRTUAL_COURT, forceReload = forceReload)
            val safeState = JSONObject.quote(stateName.trim())

            // Phase 1: If on department selection landing page, select the target state & click Proceed,
            // waiting cleanly for the resulting page navigation so JS timers are never destroyed mid-flight.
            val navCheckJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    var targetState = ($safeState || 'Haryana').toLowerCase();
                    var deptSel = document.querySelector('select#fstate_code, select[name*="state" i], select');
                    if (deptSel && deptSel.options && deptSel.options.length > 2) {
                        var matchedIdx = -1;
                        for (var i = 0; i < deptSel.options.length; i++) {
                            var txt = (deptSel.options[i].text || '').toLowerCase();
                            if (txt.indexOf(targetState) !== -1 && (txt.indexOf('traffic') !== -1 || txt.indexOf('notice') !== -1 || txt.indexOf('transport') !== -1)) {
                                matchedIdx = i;
                                break;
                            }
                        }
                        if (matchedIdx === -1) {
                            for (var j = 0; j < deptSel.options.length; j++) {
                                if ((deptSel.options[j].text || '').toLowerCase().indexOf(targetState) !== -1) {
                                    matchedIdx = j;
                                    break;
                                }
                            }
                        }
                        if (matchedIdx > 0) {
                            deptSel.selectedIndex = matchedIdx;
                            deptSel.dispatchEvent(new Event('change', { bubbles: true }));
                            var proc = document.querySelector('button[type="submit"], input[type="submit"], a.btn');
                            if (!proc) {
                                var bs = document.querySelectorAll('button, a, input[type="button"]');
                                for (var b = 0; b < bs.length; b++) {
                                    if ((bs[b].textContent || bs[b].value || '').toLowerCase().indexOf('proceed') !== -1) {
                                        proc = bs[b];
                                        break;
                                    }
                                }
                            }
                            if (proc) {
                                EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, navigated: true }));
                                setTimeout(function() { proc.click(); }, 80);
                                return;
                            }
                        }
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, navigated: false }));
                })();
            """.trimIndent()
            val phase1 = evalBridgeJsLocked(navCheckJs)
            if (phase1.optBoolean("navigated", false)) {
                runCatching {
                    withTimeout(14_000L) {
                        suspendCancellableCoroutine<Unit> { cont ->
                            pageLoadContinuation = cont
                            cont.invokeOnCancellation {
                                if (pageLoadContinuation === cont) pageLoadContinuation = null
                            }
                        }
                    }
                }
                delay(700)
            }

            // Phase 2: Select Vehicle Number tab on the loaded Virtual Court page & capture live CAPTCHA
            val captureJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedCaptchaHelperJs
                    var tabClicked = false;
                    var attempts = 0;

                    function step() {
                        attempts++;
                        if (!tabClicked) {
                            var links = document.querySelectorAll('a, button, li');
                            for (var l = 0; l < links.length; l++) {
                                var lt = (links[l].textContent || '').toLowerCase();
                                if (lt.indexOf('vehicle number') !== -1 || lt.indexOf('challan / vehicle') !== -1) {
                                    tabClicked = true;
                                    links[l].click();
                                    setTimeout(step, 650);
                                    return;
                                }
                            }
                        }
                        var cap = __evFindCaptchaEl();
                        if (cap && (cap.tagName === 'CANVAS' || (cap.complete && cap.naturalWidth > 20))) {
                            __evCaptureElementToDataUrl(cap, function(dataUrl) {
                                EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                    ok: !!dataUrl,
                                    captchaDataUrl: dataUrl,
                                    error: dataUrl ? '' : 'Could not decode Virtual Court CAPTCHA.'
                                }));
                            });
                            return;
                        }
                        if (attempts < 24) {
                            setTimeout(step, 350);
                        } else {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false,
                                error: 'Virtual Traffic Court CAPTCHA did not load for ' + $safeState + '. Tap Refresh or switch State.'
                            }));
                        }
                    }
                    setTimeout(step, 400);
                })();
            """.trimIndent()
            val obj = evalBridgeJsLocked(captureJs)
            val bmp = decodeDataUrlBitmap(obj.optString("captchaDataUrl"))
            VehicleCaptchaSessionResult(
                ok = obj.optBoolean("ok", false) && bmp != null,
                captchaBitmap = bmp,
                errorMessage = obj.optString("error").takeIf { it.isNotBlank() }
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "prepareVirtualCourtSession failed", e)
            VehicleCaptchaSessionResult(
                ok = false,
                errorMessage = "Virtual Court connection failed: ${e.message ?: "Network error"}"
            )
        }
    }

    suspend fun submitVirtualCourtSession(
        registrationNumber: String,
        challanNumber: String,
        captchaText: String
    ): VehicleChallanFetchResult = bridgeMutex.withLock {
        return try {
            if (loadedService != NativeVehicleServiceTab.VIRTUAL_COURT) {
                return VehicleChallanFetchResult(
                    ok = false,
                    errorMessage = "Virtual Court session expired. Refreshing CAPTCHA…",
                    needsFreshCaptcha = true
                )
            }
            val queryVal = normalizeIndianPlate(registrationNumber).ifBlank { challanNumber.trim() }
            val safeQuery = JSONObject.quote(queryVal)
            val safeCaptcha = JSONObject.quote(captchaText.trim())

            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedCaptchaHelperJs
                    var q = $safeQuery;
                    var capVal = $safeCaptcha;

                    var inputs = Array.prototype.slice.call(document.querySelectorAll('input[type="text"], input:not([type])')).filter(function(el) {
                        var st = window.getComputedStyle ? window.getComputedStyle(el) : null;
                        return !el.disabled && (!st || (st.display !== 'none' && st.visibility !== 'hidden'));
                    });
                    var qIn = document.querySelector('input[id*="vehicle" i], input[name*="vehicle" i], input[id*="challan" i], input[placeholder*="vehicle" i]') || inputs[0];
                    var capIn = document.querySelector('input[id*="captcha" i], input[name*="captcha" i]') || inputs[inputs.length - 1];
                    __evSetInputValue(qIn, q);
                    __evSetInputValue(capIn, capVal);

                    var btn = document.querySelector('button[type="submit"], input[type="submit"]');
                    if (!btn) {
                        var bs = document.querySelectorAll('button, input[type="button"]');
                        for (var i = 0; i < bs.length; i++) {
                            var t = (bs[i].textContent || bs[i].value || '').toLowerCase();
                            if (t.indexOf('submit') !== -1 || t.indexOf('search') !== -1) { btn = bs[i]; break; }
                        }
                    }
                    if (!btn) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Could not find Virtual Court Submit button.', needsFreshCaptcha: true }));
                        return;
                    }
                    btn.click();

                    var checks = 0;
                    function inspect() {
                        checks++;
                        var text = (document.body ? (document.body.innerText || '') : '').replace(/\s+/g, ' ');
                        var lower = text.toLowerCase();
                        if (lower.indexOf('invalid captcha') !== -1 || lower.indexOf('wrong captcha') !== -1) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Invalid CAPTCHA entered. Please enter the new CAPTCHA.', needsFreshCaptcha: true }));
                            return;
                        }
                        if (lower.indexOf('record not found') !== -1 || lower.indexOf('no record found') !== -1 || lower.indexOf('no case found') !== -1) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, rows: [], message: 'No pending Virtual Traffic Court challans found for ' + q + '!' }));
                            return;
                        }
                        var rowsOut = [];
                        var tables = document.querySelectorAll('table');
                        for (var ti = 0; ti < tables.length; ti++) {
                            var tbl = tables[ti];
                            try {
                                var cs = window.getComputedStyle(tbl);
                                if (cs && (cs.display === 'none' || cs.visibility === 'hidden')) continue;
                            } catch (e) {}
                            if (tbl.offsetParent === null && tbl.offsetWidth === 0 && tbl.offsetHeight === 0) continue;
                            var headers = [];
                            var ths = tbl.querySelectorAll('thead th, tr:first-child th');
                            for (var hi = 0; hi < ths.length; hi++) headers.push((ths[hi].innerText || '').trim().toLowerCase());
                            var weekdayHits = 0;
                            for (var wi = 0; wi < headers.length; wi++) {
                                if (/^(su|mo|tu|we|th|fr|sa|sun|mon|tue|wed|thu|fri|sat)$/.test(headers[wi])) weekdayHits++;
                            }
                            if (weekdayHits >= 4) continue;
                            var trs = tbl.querySelectorAll('tbody tr');
                            for (var ri = 0; ri < trs.length; ri++) {
                                var tds = trs[ri].querySelectorAll('td');
                                if (tds.length < 3) continue;
                                var cells = [];
                                var nonEmpty = 0, dayNums = 0;
                                for (var ci = 0; ci < tds.length; ci++) {
                                    var v = (tds[ci].innerText || '').replace(/\s+/g, ' ').trim();
                                    cells.push(v);
                                    if (v) {
                                        nonEmpty++;
                                        if (/^\d{1,2}$/.test(v) && parseInt(v, 10) >= 1 && parseInt(v, 10) <= 31) dayNums++;
                                    }
                                }
                                if (nonEmpty >= 4 && dayNums >= Math.ceil(nonEmpty * 0.7)) continue;
                                var joinedLower = cells.join(' ').toLowerCase();
                                if (joinedLower.indexOf('no record') !== -1 || joinedLower.indexOf('not found') !== -1) continue;
                                rowsOut.push({ headers: headers, cells: cells });
                            }
                        }
                        if (rowsOut.length > 0) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: true, rows: rowsOut, message: 'Fetched ' + rowsOut.length + ' Virtual Traffic Court record(s).'
                            }));
                            return;
                        }
                        if (checks < 24) {
                            setTimeout(inspect, 350);
                        } else {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false, error: 'Virtual Court search timed out. Please refresh CAPTCHA and retry.', needsFreshCaptcha: true
                            }));
                        }
                    }
                    setTimeout(inspect, 900);
                })();
            """.trimIndent()
            val obj = evalBridgeJsLocked(js)
            val parsed = parseChallanRowsJson(
                rowsArr = obj.optJSONArray("rows"),
                fallbackPlate = normalizeIndianPlate(registrationNumber),
                sourcePortal = "Virtual Traffic Court"
            )
            VehicleChallanFetchResult(
                ok = obj.optBoolean("ok", false),
                challans = parsed,
                message = obj.optString("message"),
                errorMessage = obj.optString("error").takeIf { it.isNotBlank() },
                needsFreshCaptcha = obj.optBoolean("needsFreshCaptcha", false)
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "submitVirtualCourtSession failed", e)
            VehicleChallanFetchResult(
                ok = false,
                errorMessage = "Virtual Court lookup failed: ${e.message ?: "Network error"}",
                needsFreshCaptcha = true
            )
        }
    }

    // =========================================================================
    // 5. SARATHI DRIVING LICENCE STATUS (parivahan.gov.in/rcdlstatus/?pur_cd=101)
    // =========================================================================

    suspend fun prepareSarathiDlSession(forceReload: Boolean = true): VehicleCaptchaSessionResult = bridgeMutex.withLock {
        return try {
            loadPageLocked(NativeVehicleServiceTab.DRIVING_LICENCE, forceReload = forceReload)
            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedCaptchaHelperJs
                    var attempts = 0;
                    function poll() {
                        attempts++;
                        var cap = __evFindCaptchaEl();
                        if (cap && (cap.tagName === 'CANVAS' || (cap.complete && cap.naturalWidth > 20))) {
                            __evCaptureElementToDataUrl(cap, function(dataUrl) {
                                EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                    ok: !!dataUrl,
                                    captchaDataUrl: dataUrl,
                                    error: dataUrl ? '' : 'Could not decode Sarathi DL CAPTCHA.'
                                }));
                            });
                            return;
                        }
                        if (attempts < 22) {
                            setTimeout(poll, 250);
                        } else {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false, error: 'Sarathi DL CAPTCHA did not load. Tap Refresh to retry.'
                            }));
                        }
                    }
                    setTimeout(poll, 350);
                })();
            """.trimIndent()
            val obj = evalBridgeJsLocked(js)
            val bmp = decodeDataUrlBitmap(obj.optString("captchaDataUrl"))
            VehicleCaptchaSessionResult(
                ok = obj.optBoolean("ok", false) && bmp != null,
                captchaBitmap = bmp,
                errorMessage = obj.optString("error").takeIf { it.isNotBlank() }
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "prepareSarathiDlSession failed", e)
            VehicleCaptchaSessionResult(
                ok = false,
                errorMessage = "Sarathi DL connection failed: ${e.message ?: "Network error"}"
            )
        }
    }

    suspend fun submitSarathiDlSession(
        dlNumber: String,
        dobDdMmYyyy: String,
        captchaText: String
    ): VehicleDlFetchResult = bridgeMutex.withLock {
        return try {
            if (loadedService != NativeVehicleServiceTab.DRIVING_LICENCE) {
                return VehicleDlFetchResult(
                    ok = false,
                    errorMessage = "Sarathi session expired. Refreshing CAPTCHA…",
                    needsFreshCaptcha = true
                )
            }
            val cleanDl = dlNumber.trim().uppercase()
            val safeDl = JSONObject.quote(cleanDl)
            val safeDob = JSONObject.quote(dobDdMmYyyy.trim())
            val safeCaptcha = JSONObject.quote(captchaText.trim())

            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedCaptchaHelperJs
                    var dlNo = $safeDl;
                    var dob = $safeDob;
                    var capVal = $safeCaptcha;

                    var visibleInputs = Array.prototype.slice.call(document.querySelectorAll('input[type="text"], input:not([type])')).filter(function(el) {
                        var st = window.getComputedStyle ? window.getComputedStyle(el) : null;
                        return !el.disabled && (!st || (st.display !== 'none' && st.visibility !== 'hidden'));
                    });
                    var dlIn = document.querySelector('input[id*="dlno" i], input[name*="dlno" i], input[placeholder*="dl" i]') || visibleInputs[0];
                    var dobIn = document.querySelector('input[id*="dob" i], input[name*="dob" i], input[placeholder*="dd-mm-yyyy" i]')
                        || visibleInputs.filter(function(el) { return el !== dlIn; })[0];
                    var capIn = document.querySelector('input[id*="captcha" i], input[name*="captcha" i], input[placeholder*="verification" i], input[placeholder*="captcha" i]');
                    if (!capIn || capIn === dlIn || capIn === dobIn) {
                        var remDl = visibleInputs.filter(function(el) { return el !== dlIn && el !== dobIn; });
                        capIn = remDl[remDl.length - 1] || null;
                    }
                    __evSetInputValue(dlIn, dlNo);
                    __evSetInputValue(dobIn, dob);
                    __evSetInputValue(capIn, capVal);

                    var btn = document.querySelector('button[type="submit"], input[type="submit"]');
                    if (!btn) {
                        var bs = document.querySelectorAll('button, input[type="button"]');
                        for (var i = 0; i < bs.length; i++) {
                            var t = (bs[i].textContent || bs[i].value || '').toLowerCase();
                            if (t.indexOf('check status') !== -1 || t.indexOf('submit') !== -1) { btn = bs[i]; break; }
                        }
                    }
                    if (!btn) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Could not locate Check Status button on Sarathi.', needsFreshCaptcha: true }));
                        return;
                    }
                    btn.click();

                    var checks = 0;
                    function inspect() {
                        checks++;
                        var text = (document.body ? (document.body.innerText || '') : '').replace(/\s+/g, ' ');
                        var lower = text.toLowerCase();
                        if (lower.indexOf('invalid captcha') !== -1 || lower.indexOf('verification code') !== -1 && lower.indexOf('match') !== -1) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Invalid CAPTCHA entered. Please retry.', needsFreshCaptcha: true }));
                            return;
                        }
                        if (lower.indexOf('no record') !== -1 || lower.indexOf('not found') !== -1 || lower.indexOf('invalid dl') !== -1) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: false, error: 'Driving Licence record not found for given DL No. and DOB (DD-MM-YYYY).', needsFreshCaptcha: true }));
                            return;
                        }
                        var kv = {};
                        var trs = document.querySelectorAll('table tr');
                        for (var r = 0; r < trs.length; r++) {
                            var cells = trs[r].querySelectorAll('td, th');
                            for (var c = 0; c + 1 < cells.length; c += 2) {
                                var k = (cells[c].innerText || '').replace(/[:\s]+/g, ' ').trim();
                                var v = (cells[c + 1].innerText || '').replace(/\s+/g, ' ').trim();
                                if (k && v && k.length < 50 && v.length < 160) kv[k] = v;
                            }
                        }
                        if (Object.keys(kv).length >= 2 && (lower.indexOf('holder') !== -1 || lower.indexOf('current status') !== -1 || lower.indexOf('non-transport') !== -1)) {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, fields: kv }));
                            return;
                        }
                        if (checks < 24) {
                            setTimeout(inspect, 350);
                        } else {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false, error: 'Sarathi DL portal timed out. Verify DL number, DOB (DD-MM-YYYY), and CAPTCHA.', needsFreshCaptcha: true
                            }));
                        }
                    }
                    setTimeout(inspect, 900);
                })();
            """.trimIndent()
            val obj = evalBridgeJsLocked(js)
            if (!obj.optBoolean("ok", false)) {
                return VehicleDlFetchResult(
                    ok = false,
                    errorMessage = obj.optString("error", "Could not fetch Sarathi DL status."),
                    needsFreshCaptcha = obj.optBoolean("needsFreshCaptcha", true)
                )
            }
            val fieldsObj = obj.optJSONObject("fields") ?: JSONObject()
            val map = linkedMapOf<String, String>()
            val it = fieldsObj.keys()
            while (it.hasNext()) {
                val k = it.next()
                map[k.lowercase()] = fieldsObj.optString(k).trim()
            }
            fun pick(vararg needles: String): String =
                map.entries.firstOrNull { (k, v) -> v.isNotBlank() && needles.any { k.contains(it) } }?.value.orEmpty()

            val rec = LiveDlRecord(
                dlNumber = cleanDl,
                holderName = pick("holder", "name"),
                dobInput = dobDdMmYyyy.trim(),
                issueDate = pick("date of issue", "issue"),
                nonTransportValidUpto = pick("non-transport", "nt valid", "valid upto"),
                transportValidUpto = pick("transport"),
                rtoOffice = pick("last transaction", "rto", "licensing authority"),
                vehicleClasses = pick("class of vehicle", "cov", "vehicle class"),
                status = pick("current status", "status").ifBlank { "ACTIVE" },
                fetchedAtMillis = System.currentTimeMillis()
            )
            VehicleDlFetchResult(
                ok = true,
                record = rec,
                message = "Live Driving Licence details fetched for $cleanDl."
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "submitSarathiDlSession failed", e)
            VehicleDlFetchResult(
                ok = false,
                errorMessage = "Sarathi DL lookup failed: ${e.message ?: "Network error"}",
                needsFreshCaptcha = true
            )
        }
    }

    private fun parseChallanRowsJson(
        rowsArr: JSONArray?,
        fallbackPlate: String,
        sourcePortal: String
    ): List<LiveChallanRecord> {
        if (rowsArr == null) return emptyList()
        val weekdayTokens = setOf("su", "mo", "tu", "we", "th", "fr", "sa", "sun", "mon", "tue", "wed", "thu", "fri", "sat")
        return buildList {
            for (i in 0 until rowsArr.length()) {
                val rowObj = rowsArr.optJSONObject(i) ?: continue
                val headersArr = rowObj.optJSONArray("headers") ?: JSONArray()
                val cellsArr = rowObj.optJSONArray("cells") ?: JSONArray()
                val headers = (0 until headersArr.length()).map { headersArr.optString(it).trim().lowercase() }
                val cells = (0 until cellsArr.length()).map { cellsArr.optString(it).trim() }
                if (cells.isEmpty()) continue

                // Reject calendar/datepicker tables & rows (e.g. Su Mo Tu We Th Fr Sa / 1..31 grids)
                if (headers.count { it in weekdayTokens } >= 4) continue
                val nonEmptyCells = cells.filter { it.isNotBlank() }
                val dayNumCount = nonEmptyCells.count { c ->
                    val n = c.toIntOrNull()
                    n != null && n in 1..31 && c.length <= 2
                }
                if (nonEmptyCells.size >= 4 && dayNumCount >= (nonEmptyCells.size * 0.7).toInt()) continue

                fun cellMatching(vararg keys: String): String {
                    val idx = headers.indexOfFirst { h -> keys.any { h.contains(it) } }
                    return if (idx in cells.indices) cells[idx] else ""
                }

                val explicitChallanNo = cellMatching("challan no", "challan number", "cnr", "case no")
                val patternChallanNo = cells.firstOrNull {
                    Regex("^[A-Z]{2}[A-Z0-9\\-/]{5,}$", RegexOption.IGNORE_CASE).matches(it) ||
                        Regex("[A-Z]{2}[0-9]{6,}", RegexOption.IGNORE_CASE).containsMatchIn(it) ||
                        Regex("^\\d{8,}$").matches(it)
                }.orEmpty()
                val challanNo = explicitChallanNo.ifBlank { patternChallanNo }
                if (challanNo.isBlank()) continue

                val violator = cellMatching("violator", "accused", "party", "name", "owner")
                    .ifBlank {
                        cells.firstOrNull { c ->
                            c != challanNo && c.length >= 3 && c.any { it.isLetter() } &&
                                !Regex("\\d{2,4}[-/]\\d{2}[-/]\\d{2,4}").containsMatchIn(c)
                        }.orEmpty()
                    }
                val vehicleOrDl = cellMatching("dl/rc", "vehicle", "rc no", "reg")
                    .ifBlank { fallbackPlate }
                val date = cellMatching("date", "time")
                    .ifBlank { cells.firstOrNull { Regex("\\d{2,4}[-/]\\d{2}[-/]\\d{2,4}").containsMatchIn(it) }.orEmpty() }
                val stateOrRto = cellMatching("state", "rto", "district")
                val place = cellMatching("place", "location", "court")
                val offence = cellMatching("offence", "offense", "violation", "reason")
                    .ifBlank { "Traffic Violation ($sourcePortal)" }
                val section = cellMatching("section", "act")
                val amountRaw = cellMatching("amount", "fine", "fee", "rs")
                    .ifBlank {
                        cells.firstOrNull {
                            it != challanNo &&
                                Regex("^(?:₹|Rs\\.?\\s*)?\\d{2,6}(?:\\.\\d{1,2})?$").matches(it.replace(",", ""))
                        }.orEmpty()
                    }
                val fineAmount = Regex("\\d+").find(amountRaw.replace(",", ""))?.value?.toIntOrNull() ?: 0
                val statusRaw = cellMatching("status", "payment", "dispos")
                    .ifBlank { if (sourcePortal.contains("Virtual", true)) "Sent to Virtual Court" else "Pending" }
                val lowerStatus = statusRaw.lowercase()
                val isPending = !(lowerStatus.contains("dispos") || lowerStatus.contains("paid") || lowerStatus.contains("settled") || lowerStatus.contains("closed"))
                val courtName = cellMatching("court")

                val record = LiveChallanRecord(
                    challanNumber = challanNo,
                    vehicleNumber = normalizeIndianPlate(vehicleOrDl).ifBlank { fallbackPlate },
                    violatorName = violator,
                    challanDate = date,
                    offence = offence,
                    section = section,
                    place = place,
                    stateOrRto = stateOrRto,
                    fineAmountInr = fineAmount,
                    status = statusRaw.ifBlank { if (isPending) "Pending" else "Disposed" },
                    isPending = isPending,
                    courtName = courtName,
                    sourcePortal = sourcePortal,
                    fetchedAtMillis = System.currentTimeMillis()
                )
                if (isValidLiveChallanRecord(record)) {
                    add(record)
                }
            }
        }
    }
}
