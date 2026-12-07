package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.LivePortalRequest
import com.example.data.LivePortalSection
import com.example.data.VehiclePortalKind
import com.example.pdf.CourtOrderPdfExporter
import com.example.pdf.SavedPdfResult
import com.example.ui.theme.LocalECourtsColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveGovtPortalScreen(
    request: LivePortalRequest,
    onClose: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ecColors = LocalECourtsColors.current

    var activeSection by remember(request) { mutableStateOf(request.section) }
    var currentUrl by remember(request) { mutableStateOf(request.url) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var downloadedPdf by remember { mutableStateOf<SavedPdfResult?>(null) }
    var isDownloadingPdf by remember { mutableStateOf(false) }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onClose()
        }
    }

    fun isSafeHttpUrl(raw: String?): Boolean {
        val scheme = runCatching { Uri.parse(raw.orEmpty()).scheme?.lowercase() }.getOrNull()
        return scheme == "http" || scheme == "https"
    }

    fun triggerPdfDownload(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?) {
        if (url.startsWith("blob:", ignoreCase = true)) {
            if (isSafeHttpUrl(currentUrl)) {
                onShowMessage("Opening PDF in external browser for blob download…")
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
                }
            } else {
                onShowMessage("Cannot download from unsupported URL.")
            }
            return
        }
        if (!isSafeHttpUrl(url)) {
            onShowMessage("Blocked unsupported download link.")
            return
        }
        scope.launch {
            isDownloadingPdf = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val cookies = CookieManager.getInstance().getCookie(url)
                    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 20_000
                        readTimeout = 25_000
                        instanceFollowRedirects = true
                        if (!cookies.isNullOrBlank()) {
                            setRequestProperty("Cookie", cookies)
                        }
                        if (!userAgent.isNullOrBlank()) {
                            setRequestProperty("User-Agent", userAgent)
                        }
                        setRequestProperty("Referer", currentUrl)
                    }
                    val bytes = try {
                        val status = connection.responseCode
                        if (status !in 200..299) {
                            error("Government server returned HTTP $status")
                        }
                        connection.inputStream.use { it.readBytes() }
                    } finally {
                        connection.disconnect()
                    }
                    if (bytes.isEmpty()) {
                        error("Downloaded PDF was empty.")
                    }
                    val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType ?: "application/pdf")
                    CourtOrderPdfExporter.savePdfBytesToDownloads(context, guessedName, bytes)
                }
            }
            isDownloadingPdf = false
            result.onSuccess { saved ->
                downloadedPdf = saved
                onShowMessage("Saved official PDF to ${saved.displayLocation}")
            }.onFailure { err ->
                onShowMessage("Download failed (${err.localizedMessage ?: "error"}). Opening in browser…")
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        // Official Portal Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("live_portal_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Close Live Govt Portal"
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = ecColors.orderLinkGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Official Govt eCourts Portal",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = currentUrl.removePrefix("https://"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { webViewRef?.goBack() },
                        enabled = canGoBack,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Page Back",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { webViewRef?.goForward() },
                        enabled = canGoForward,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Page Forward",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { webViewRef?.reload() },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("live_portal_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reload Portal",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (isSafeHttpUrl(currentUrl)) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
                                }.onFailure {
                                    onShowMessage("Could not launch external browser.")
                                }
                            } else {
                                onShowMessage("Unsupported portal URL.")
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("live_portal_external_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInNew,
                            contentDescription = "Open in External Browser",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Quick Govt Section Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (request.isVehiclePortal) {
                        VehiclePortalKind.entries.forEach { vKind ->
                            FilterChip(
                                selected = currentUrl.contains(vKind.url.removePrefix("https://").substringBefore("/"), ignoreCase = true) ||
                                    currentUrl == vKind.url,
                                onClick = {
                                    currentUrl = vKind.url
                                    webViewRef?.loadUrl(vKind.url)
                                },
                                label = {
                                    Text(
                                        text = vKind.title,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ecColors.cyanAccent,
                                    selectedLabelColor = ecColors.onCyanAccent
                                ),
                                modifier = Modifier.testTag("live_vehicle_portal_chip_${vKind.name.lowercase()}")
                            )
                        }
                    } else {
                        LivePortalSection.entries.forEach { section ->
                            FilterChip(
                                selected = activeSection == section,
                                onClick = {
                                    activeSection = section
                                    currentUrl = section.url
                                    webViewRef?.loadUrl(section.url)
                                },
                                label = {
                                    Text(
                                        text = section.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ecColors.cyanAccent,
                                    selectedLabelColor = ecColors.onCyanAccent
                                ),
                                modifier = Modifier.testTag("live_portal_chip_${section.name.lowercase()}")
                            )
                        }
                    }
                }

                // Pre-filled Query Copy Banner when launched from a specific search/case
                request.queryHint?.takeIf { it.isNotBlank() }?.let { hint ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Query ready: $hint",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("eCourts Search Query", hint))
                                    onShowMessage("Copied \"$hint\" for pasting into eCourts portal.")
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy Query",
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                if (isLoading || isDownloadingPdf) {
                    LinearProgressIndicator(
                        progress = { if (isDownloadingPdf) 0.75f else (loadProgress / 100f).coerceIn(0.05f, 1f) },
                        color = ecColors.cyanAccent,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Downloaded PDF Action Banner
        downloadedPdf?.let { pdf ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = ecColors.orderLinkGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Official PDF Downloaded",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = pdf.displayLocation,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                if (!CourtOrderPdfExporter.openPdf(context, pdf.shareUri)) {
                                    onShowMessage("No PDF viewer app found on this device.")
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ecColors.cyanAccent,
                                contentColor = ecColors.onCyanAccent
                            ),
                            modifier = Modifier.heightIn(min = 36.dp)
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        IconButton(
                            onClick = {
                                CourtOrderPdfExporter.sharePdf(context, pdf.shareUri, pdf.fileName)
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share PDF", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Embedded Official Government Portal WebView with full-touch ownership for smooth scrolling
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("live_govt_portal_webview"),
                factory = { ctx ->
                    PortalScrollWebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        isVerticalScrollBarEnabled = true
                        isHorizontalScrollBarEnabled = true
                        isScrollbarFadingEnabled = true
                        overScrollMode = View.OVER_SCROLL_ALWAYS
                        isNestedScrollingEnabled = false
                        setLayerType(View.LAYER_TYPE_HARDWARE, null)

                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            builtInZoomControls = true
                            displayZoomControls = false
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            allowFileAccess = false
                            allowContentAccess = true
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                                isLoading = newProgress < 100
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                                if (!url.isNullOrBlank()) currentUrl = url
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                if (!url.isNullOrBlank()) currentUrl = url
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                            }

                            override fun shouldOverrideUrlLoading(view: WebView?, req: WebResourceRequest?): Boolean {
                                val target = req?.url?.toString() ?: return false
                                if (!isSafeHttpUrl(target)) {
                                    return true
                                }
                                if (target.lowercase().contains(".pdf") || target.lowercase().contains("display_pdf")) {
                                    triggerPdfDownload(target, settings.userAgentString, null, "application/pdf")
                                    return true
                                }
                                return false
                            }
                        }
                        setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                            triggerPdfDownload(url, userAgent, contentDisposition, mimeType)
                        })
                        loadUrl(request.url)
                        webViewRef = this
                    }
                },
                update = { view ->
                    webViewRef = view
                },
                onRelease = { view ->
                    view.stopLoading()
                    view.destroy()
                    if (webViewRef === view) {
                        webViewRef = null
                    }
                }
            )
        }
    }
}

/**
 * Custom WebView that prevents parent Compose containers (such as ModalNavigationDrawer)
 * from intercepting vertical/horizontal scroll and fling touch gestures inside the portal.
 */
private class PortalScrollWebView(context: Context) : WebView(context) {
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_MOVE -> {
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return super.onTouchEvent(event)
    }
}
