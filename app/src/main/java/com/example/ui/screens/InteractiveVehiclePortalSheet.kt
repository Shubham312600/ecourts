package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.ui.platform.LocalContext
import com.example.data.NativeVehicleServiceTab
import com.example.data.normalizeIndianPlate
import com.example.network.EVehicleLiveBridge
import org.json.JSONObject

data class InteractiveVehiclePortalRequest(
    val service: NativeVehicleServiceTab,
    val title: String,
    val url: String,
    val plateNumber: String = "",
    val last5Chassis: String = "",
    val dlNumber: String = "",
    val dlDob: String = ""
)

fun officialPortalRequestFor(
    service: NativeVehicleServiceTab,
    plateNumber: String = "",
    last5Chassis: String = "",
    dlNumber: String = "",
    dlDob: String = ""
): InteractiveVehiclePortalRequest = when (service) {
    NativeVehicleServiceTab.ECHALLAN -> InteractiveVehiclePortalRequest(
        service = service,
        title = "Official Parivahan e-Challan",
        url = "https://echallan.parivahan.gov.in/index/accused-challan",
        plateNumber = plateNumber,
        last5Chassis = last5Chassis,
        dlNumber = dlNumber
    )
    NativeVehicleServiceTab.VAHAN_RC -> InteractiveVehiclePortalRequest(
        service = service,
        title = "Official Vahan Citizen RC Search",
        url = "https://vahan.parivahan.gov.in/nrservices/faces/user/citizen/citizenlogin.xhtml",
        plateNumber = plateNumber
    )
    NativeVehicleServiceTab.PUCC -> InteractiveVehiclePortalRequest(
        service = service,
        title = "Official Parivahan PUCC Check",
        url = "https://puc.parivahan.gov.in/puc/views/PucCertificate.xhtml",
        plateNumber = plateNumber,
        last5Chassis = last5Chassis
    )
    NativeVehicleServiceTab.VIRTUAL_COURT -> InteractiveVehiclePortalRequest(
        service = service,
        title = "Official eCourts Virtual Traffic Court",
        url = "https://vcourts.gov.in/virtualcourt/",
        plateNumber = plateNumber
    )
    NativeVehicleServiceTab.DRIVING_LICENCE -> InteractiveVehiclePortalRequest(
        service = service,
        title = "Official Sarathi Parivahan DL",
        url = "https://sarathi.parivahan.gov.in/sarathiservice/stateSelection.do",
        dlNumber = dlNumber,
        dlDob = dlDob
    )
    NativeVehicleServiceTab.FASTAG -> InteractiveVehiclePortalRequest(
        service = service,
        title = "Official NHAI / IHMCL FASTag",
        url = "https://ihmcl.co.in/fastag/",
        plateNumber = plateNumber
    )
}

/**
 * Full-screen interactive official government portal session with live XHR/fetch interception,
 * 1-tap auto-fill for vehicle plate / chassis / DL, real OTP login support (for Vahan RC / e-Challan),
 * and instant "Extract & Sync Live Data to eVehicle" back into the native eVehicle UI & My Garage.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InteractiveVehiclePortalDialog(
    request: InteractiveVehiclePortalRequest,
    extractionStatus: String?,
    extractionError: String?,
    onExtractPayload: (NativeVehicleServiceTab, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf(request.url) }
    var pageLoading by remember { mutableStateOf(true) }
    var isExtracting by remember { mutableStateOf(false) }
    var localHint by remember { mutableStateOf<String?>(null) }

    val cleanPlate = normalizeIndianPlate(request.plateNumber)

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
                webViewRef = null
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFFF6F8FC)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF1A47D6), Color(0xFF2F64F6))
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = request.title,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFFA7F3D0),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = currentUrl.removePrefix("https://").removePrefix("http://"),
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = { webViewRef?.reload() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = Color.White)
                        }
                    }
                }

                if (pageLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = Color(0xFF2563EB),
                        trackColor = Color(0xFFDBEAFE)
                    )
                }

                // Helpful guidance + Auto-Fill bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFEFF6FF)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = localHint
                                ?: extractionError
                                ?: extractionStatus
                                ?: "Complete CAPTCHA or OTP on the official portal, then tap Sync Live Data below.",
                            fontSize = 12.sp,
                            color = if (extractionError != null) Color(0xFFB91C1C) else Color(0xFF1E3A8A),
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        OutlinedButton(
                            onClick = {
                                val wv = webViewRef ?: return@OutlinedButton
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = if (cm?.hasPrimaryClip() == true) cm.primaryClip else null
                                val raw = if (clip != null && clip.itemCount > 0) {
                                    clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                } else {
                                    ""
                                }
                                val pasted = raw.replace(Regex("[\\r\\n]+"), " ").trim().take(64)
                                if (pasted.isEmpty()) {
                                    localHint = "Clipboard is empty."
                                    return@OutlinedButton
                                }
                                val safeText = JSONObject.quote(pasted)
                                val pasteJs = """
                                    (function() {
                                        var target = document.activeElement;
                                        var isEditable = target && (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA') && !target.disabled && target.type !== 'hidden';
                                        if (!isEditable) {
                                            target = document.querySelector('input[id*="captcha" i], input[name*="captcha" i], input[placeholder*="captcha" i], input[id*="txt_ALPHA" i], input[id*="otp" i], input[name*="otp" i]');
                                        }
                                        if (!target) return 'NONE';
                                        target.focus();
                                        target.value = $safeText;
                                        target.dispatchEvent(new Event('input', { bubbles: true }));
                                        target.dispatchEvent(new Event('change', { bubbles: true }));
                                        return 'PASTED';
                                    })();
                                """.trimIndent()
                                wv.evaluateJavascript(pasteJs) { res ->
                                    localHint = if (res?.contains("PASTED") == true) {
                                        "Pasted clipboard text into portal field."
                                    } else {
                                        "Tap the CAPTCHA or input box first, then tap Paste."
                                    }
                                }
                            },
                            shape = CircleShape,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = "Paste", modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Paste", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (cleanPlate.isNotBlank() || request.dlNumber.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val wv = webViewRef ?: return@OutlinedButton
                                    val safePlate = JSONObject.quote(cleanPlate)
                                    val safeCh = JSONObject.quote(request.last5Chassis.trim().uppercase())
                                    val safeDl = JSONObject.quote(request.dlNumber.trim().uppercase())
                                    val fillJs = """
                                        (function() {
                                            function setVal(selList, val) {
                                                if (!val) return false;
                                                for (var i = 0; i < selList.length; i++) {
                                                    var el = document.querySelector(selList[i]);
                                                    if (el && !el.disabled && el.type !== 'hidden') {
                                                        el.focus();
                                                        el.value = val;
                                                        el.dispatchEvent(new Event('input', { bubbles: true }));
                                                        el.dispatchEvent(new Event('change', { bubbles: true }));
                                                        return true;
                                                    }
                                                }
                                                return false;
                                            }
                                            var filled = false;
                                            if ($safePlate) {
                                                filled = setVal(['#vehicle_number', 'input[id*="regn" i]', 'input[name*="regn" i]', 'input[id*="vehicle" i]', 'input[name*="vehicle" i]', 'input[placeholder*="vehicle" i]', 'input[placeholder*="reg" i]'], $safePlate) || filled;
                                            }
                                            if ($safeCh) {
                                                filled = setVal(['#chassis_number', '#engine_number', 'input[id*="chassis" i]', 'input[name*="chassis" i]', 'input[placeholder*="chassis" i]'], $safeCh) || filled;
                                            }
                                            if ($safeDl) {
                                                filled = setVal(['#dl_number', 'input[id*="dlno" i]', 'input[name*="dlno" i]', 'input[placeholder*="dl" i]'], $safeDl) || filled;
                                            }
                                            return filled ? 'FILLED' : 'NONE';
                                        })();
                                    """.trimIndent()
                                    wv.evaluateJavascript(fillJs) { res ->
                                        localHint = if (res?.contains("FILLED") == true) {
                                            "Auto-filled ${cleanPlate.ifBlank { request.dlNumber }}. Enter CAPTCHA/OTP and search."
                                        } else {
                                            "Navigate to the search form first, then tap Auto-Fill."
                                        }
                                    }
                                },
                                shape = CircleShape,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Auto-Fill", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Live Interactive Official WebView
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadsImagesAutomatically = true
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    req: WebResourceRequest?
                                ): Boolean {
                                    val scheme = req?.url?.scheme?.lowercase().orEmpty()
                                    return scheme != "http" && scheme != "https"
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                    pageLoading = true
                                    if (!url.isNullOrBlank()) currentUrl = url
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    pageLoading = false
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    view?.evaluateJavascript(EVehicleLiveBridge.SHARED_XHR_HOOK_JS, null)
                                }
                            }
                            webViewRef = this
                            loadUrl(request.url)
                        }
                    }
                )

                // Persistent Extract & Sync footer
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    shadowElevation = 10.dp,
                    color = Color.White
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                val wv = webViewRef ?: return@Button
                                isExtracting = true
                                localHint = "Reading live official data from portal…"
                                wv.evaluateJavascript(EVehicleLiveBridge.SHARED_INTERACTIVE_EXTRACT_JS) { raw ->
                                    isExtracting = false
                                    // evaluateJavascript wraps string returns as JSON strings ("{...}")
                                    val decoded = runCatching {
                                        if (raw.isNullOrBlank() || raw == "null") ""
                                        else JSONObject("{\"v\":$raw}").optString("v")
                                    }.getOrDefault("")
                                    onExtractPayload(
                                        request.service,
                                        decoded,
                                        cleanPlate,
                                        request.dlNumber,
                                        request.dlDob
                                    )
                                }
                            },
                            enabled = !isExtracting,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8))
                        ) {
                            if (isExtracting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Extracting Live Data…", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Extract & Sync Live Data to eVehicle",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
