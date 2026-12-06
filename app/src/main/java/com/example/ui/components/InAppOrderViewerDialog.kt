package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ActiveOrderViewerState
import com.example.data.CaseHistoryRecord
import com.example.data.InterimOrderEntry
import com.example.pdf.CourtOrderPdfExporter
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldGrant
import com.example.ui.theme.JudicialNavy
import com.example.ui.theme.OnJudicialNavy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val ReaderCanvasDark = Color(0xFF141821)
private val ReaderBarDark = Color(0xFF1C2331)

@Composable
fun InAppOrderViewerDialog(
    state: ActiveOrderViewerState,
    onClose: () -> Unit,
    onDownload: () -> Unit,
    onRetry: () -> Unit,
    onSwitchOrder: (InterimOrderEntry) -> Unit,
    onExplainOrderWithAi: (CaseHistoryRecord, InterimOrderEntry) -> Unit,
    onNotify: (String) -> Unit,
    lowGlareMode: Boolean = false,
    onToggleLowGlare: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    var renderedPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isRenderingPages by remember { mutableStateOf(false) }
    var renderError by remember { mutableStateOf<String?>(null) }
    var isLowGlare by remember(lowGlareMode) { mutableStateOf(lowGlareMode) }
    val lowGlareColorFilter = remember {
        // Warm matte parchment filter: cuts harsh courtroom PDF glare while keeping black ink razor sharp
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.86f, 0f, 0f, 0f, 8f,
                    0f, 0.82f, 0f, 0f, 6f,
                    0f, 0f, 0.72f, 0f, 4f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    var zoomScale by remember(state.cacheKey) { mutableFloatStateOf(1f) }
    var panOffset by remember(state.cacheKey) { mutableStateOf(Offset.Zero) }
    val scrollState = rememberScrollState()

    val parsedShareUri = remember(state.shareUriString) {
        state.shareUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
    }
    val sortedOrders = remember(state.record.interimOrders) {
        state.record.interimOrders.sortedByDescending { it.orderNumber }
    }

    LaunchedEffect(state.cacheKey, state.pdfBytes?.size) {
        val bytes = state.pdfBytes
        if (bytes == null || bytes.isEmpty()) {
            renderedPages = emptyList()
            isRenderingPages = false
            renderError = null
            return@LaunchedEffect
        }
        isRenderingPages = true
        renderError = null
        val bitmaps = withContext(Dispatchers.IO) {
            CourtOrderPdfExporter.renderPdfBytesToBitmaps(
                context = context.applicationContext,
                pdfBytes = bytes,
                maxPages = 20,
                maxWidthPx = 1600
            )
        }
        // Let NativeAllocationRegistry reclaim prior Bitmaps safely once RenderThread finishes drawing
        renderedPages = bitmaps
        isRenderingPages = false
        if (bitmaps.isEmpty()) {
            renderError = "Could not render PDF pages. You can still download or share this order."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            renderedPages = emptyList()
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onClose)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ReaderCanvasDark)
                .testTag("in_app_order_viewer_dialog")
        ) {
            // Top Judicial Navy Reader App Bar
            Surface(
                color = JudicialNavy,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("order_viewer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Close Order Viewer",
                            tint = OnJudicialNavy
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Order #${state.order.orderNumber}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = OnJudicialNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (state.isOfficialPdf) {
                                    EmeraldGrant.copy(alpha = 0.24f)
                                } else {
                                    BurnishedGold.copy(alpha = 0.24f)
                                }
                            ) {
                                Text(
                                    text = if (state.isOfficialPdf) "Official PDF" else "Order Sheet",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (state.isOfficialPdf) Color(0xFF6EE7B7) else BurnishedGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = listOf(
                                state.record.registrationNumber.ifBlank { state.record.cnrNumber },
                                state.order.orderDate
                            ).filter { it.isNotBlank() }.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = OnJudicialNavy.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = {
                            val next = !isLowGlare
                            isLowGlare = next
                            onToggleLowGlare(next)
                            onNotify(if (next) "Low-Glare Courtroom Mode enabled" else "Standard bright PDF view enabled")
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("order_viewer_low_glare_button")
                    ) {
                        Icon(
                            imageVector = if (isLowGlare) Icons.Filled.Brightness7 else Icons.Filled.Brightness4,
                            contentDescription = if (isLowGlare) "Disable Low-Glare Mode" else "Enable Low-Glare Courtroom Mode",
                            tint = if (isLowGlare) BurnishedGold else OnJudicialNavy
                        )
                    }

                    IconButton(
                        onClick = onDownload,
                        enabled = !state.isLoading && !state.isDownloading && state.pdfBytes != null,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("order_viewer_download_button")
                    ) {
                        if (state.isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = BurnishedGold
                            )
                        } else if (!state.downloadedLocation.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Saved to Downloads (tap to save again)",
                                tint = Color(0xFF6EE7B7)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = "Download Order PDF to phone",
                                tint = BurnishedGold
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (parsedShareUri != null) {
                                val shared = CourtOrderPdfExporter.sharePdf(
                                    context = context,
                                    pdfUri = parsedShareUri,
                                    subject = "Court Order #${state.order.orderNumber} - ${state.record.registrationNumber} (${state.order.orderDate})"
                                )
                                if (!shared) onNotify("No app available to share this PDF.")
                            } else {
                                onNotify("Order PDF is still loading.")
                            }
                        },
                        enabled = parsedShareUri != null,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("order_viewer_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share Order PDF",
                            tint = OnJudicialNavy
                        )
                    }
                }
            }

            // Main Dark Document Reading Canvas with Pinch & Double-Tap Zoom
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
            ) {
                val viewportWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val viewportHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

                when {
                    state.isLoading || isRenderingPages -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = BurnishedGold)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (state.isLoading) {
                                    "Fetching official court order #${state.order.orderNumber}…"
                                } else {
                                    "Rendering order pages…"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Viewing inside app — nothing is downloaded until you tap Download",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.62f)
                            )
                        }
                    }

                    !state.errorMessage.isNullOrBlank() || !renderError.isNullOrBlank() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = "Error loading order",
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = state.errorMessage ?: renderError.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onRetry,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BurnishedGold,
                                    contentColor = JudicialNavy
                                ),
                                modifier = Modifier.testTag("order_viewer_retry_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry Loading Order")
                            }
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(state.cacheKey) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (zoomScale > 1.15f) {
                                                zoomScale = 1f
                                                panOffset = Offset.Zero
                                            } else {
                                                zoomScale = 2.2f
                                            }
                                        }
                                    )
                                }
                                .pointerInput(state.cacheKey) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        do {
                                            val event = awaitPointerEvent()
                                            val pointerCount = event.changes.count { it.pressed }
                                            if (pointerCount >= 2 || zoomScale > 1.02f) {
                                                val zoomChange = event.calculateZoom()
                                                val panChange = event.calculatePan()
                                                val newScale = (zoomScale * zoomChange).coerceIn(1f, 3.5f)
                                                if (newScale <= 1.01f) {
                                                    zoomScale = 1f
                                                    panOffset = Offset.Zero
                                                } else {
                                                    val maxX = (viewportWidthPx * (newScale - 1f)) / 2f
                                                    val maxY = (viewportHeightPx * (newScale - 1f)) / 2f
                                                    val updatedX = (panOffset.x + panChange.x).coerceIn(-maxX, maxX)
                                                    val updatedY = (panOffset.y + panChange.y).coerceIn(-maxY, maxY)
                                                    zoomScale = newScale
                                                    panOffset = Offset(updatedX, updatedY)
                                                }
                                                if (pointerCount >= 2 || zoomScale > 1.02f) {
                                                    event.changes.forEach { change ->
                                                        if (change.position != change.previousPosition) {
                                                            change.consume()
                                                        }
                                                    }
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState, enabled = zoomScale <= 1.05f)
                                    .graphicsLayer {
                                        scaleX = zoomScale
                                        scaleY = zoomScale
                                        translationX = panOffset.x
                                        translationY = panOffset.y
                                    }
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                renderedPages.forEachIndexed { index, bitmap ->
                                    if (bitmap.isRecycled) return@forEachIndexed
                                    val aspectRatio = (bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f))
                                        .coerceIn(0.45f, 1.8f)
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isLowGlare) Color(0xFFE0D6C1) else Color.White,
                                        shadowElevation = 6.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            Image(
                                                bitmap = bitmap.asImageBitmap(),
                                                contentDescription = "Court Order Page ${index + 1} of ${renderedPages.size}",
                                                contentScale = ContentScale.FillWidth,
                                                colorFilter = if (isLowGlare) lowGlareColorFilter else null,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(aspectRatio)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = JudicialNavy.copy(alpha = 0.82f),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(8.dp)
                                            ) {
                                                Text(
                                                    text = "Page ${index + 1} / ${renderedPages.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = OnJudicialNavy,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(60.dp))
                            }

                            // Floating Zoom Pill (Bottom-Right)
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = ReaderBarDark.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            val next = (zoomScale - 0.4f).coerceAtLeast(1f)
                                            zoomScale = next
                                            if (next <= 1.01f) panOffset = Offset.Zero
                                        },
                                        enabled = zoomScale > 1.01f,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("order_viewer_zoom_out_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Remove,
                                            contentDescription = "Zoom out",
                                            tint = if (zoomScale > 1.01f) Color.White else Color.White.copy(alpha = 0.35f)
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        },
                                        color = Color.Transparent,
                                        modifier = Modifier.testTag("order_viewer_zoom_reset_button")
                                    ) {
                                        Text(
                                            text = "${(zoomScale * 100f).roundToInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = BurnishedGold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            zoomScale = (zoomScale + 0.4f).coerceAtMost(3.5f)
                                        },
                                        enabled = zoomScale < 3.45f,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("order_viewer_zoom_in_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Zoom in",
                                            tint = if (zoomScale < 3.45f) Color.White else Color.White.copy(alpha = 0.35f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Control Bar: Download Status + Order Switcher + Action Row
            Surface(
                color = ReaderBarDark,
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!state.downloadedLocation.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(EmeraldGrant.copy(alpha = 0.18f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF6EE7B7),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Saved to ${state.downloadedLocation}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFA7F3D0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (sortedOrders.size > 1) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(
                                count = sortedOrders.size,
                                key = { idx ->
                                    val item = sortedOrders[idx]
                                    "viewer_order_${item.orderNumber}_${item.orderDate}_$idx"
                                }
                            ) { idx ->
                                val item = sortedOrders[idx]
                                val isSelected = item.orderNumber == state.order.orderNumber
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (!isSelected) onSwitchOrder(item)
                                    },
                                    label = {
                                        Text(
                                            text = "Order #${item.orderNumber} • ${item.orderDate}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color.White.copy(alpha = 0.08f),
                                        labelColor = Color.White.copy(alpha = 0.85f),
                                        selectedContainerColor = BurnishedGold,
                                        selectedLabelColor = JudicialNavy
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) BurnishedGold else Color.White.copy(alpha = 0.2f)
                                    ),
                                    modifier = Modifier.testTag("order_viewer_switch_${item.orderNumber}")
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isSaved = !state.downloadedLocation.isNullOrBlank()
                        Button(
                            onClick = onDownload,
                            enabled = !state.isLoading && !state.isDownloading && state.pdfBytes != null,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSaved) EmeraldGrant else BurnishedGold,
                                contentColor = if (isSaved) Color.White else JudicialNavy
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("order_viewer_bottom_download_button")
                        ) {
                            if (state.isDownloading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = JudicialNavy
                                )
                            } else {
                                Icon(
                                    imageVector = if (isSaved) Icons.Filled.CheckCircle else Icons.Filled.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    state.isDownloading -> "Saving…"
                                    isSaved -> "Saved to Downloads"
                                    else -> "Download PDF"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (state.openedFromCaseHistory) {
                            OutlinedButton(
                                onClick = {
                                    onClose()
                                    onExplainOrderWithAi(state.record, state.order)
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = BurnishedGold
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("order_viewer_explain_ai_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Explain AI",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
