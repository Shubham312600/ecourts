package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.LocalSettingsStore
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JudicialNavy
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Visual clarity modes for displaying live eCourts CAPTCHA images cleanly
 * to the human user (manual reading & typing — never bypasses verification).
 */
enum class CaptchaCleanMode(val label: String, val shortLabel: String) {
    CLEAN("Clean View", "Clean"),
    STRONG("Extra Clean", "Strong"),
    ORIGINAL("Original", "Original");

    fun next(): CaptchaCleanMode = when (this) {
        CLEAN -> STRONG
        STRONG -> ORIGINAL
        ORIGINAL -> CLEAN
    }

    companion object {
        fun fromStored(raw: String): CaptchaCleanMode =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: CLEAN
    }
}

/**
 * Pure pixel buffer result so the denoising / line-removal algorithm is decoupled
 * from Android Bitmap internals and fully deterministic.
 */
data class CleanedCaptchaPixels(
    val pixels: IntArray,
    val width: Int,
    val height: Int,
    val removedNoiseRatio: Float
)

/**
 * On-device visual readability processor tailored for official eCourts & High Court CAPTCHAs.
 *
 * Strips thin crossing arcs, random slash lines, and stray speckles using:
 * 1. Adaptive background luminance estimation + foreground ink segmentation.
 * 2. Connected-component pruning of speckles and standalone thin crossing lines
 *    (while preserving i/j tittles directly above vertical letter stems).
 * 3. Multi-directional stroke-thickness hysteresis filtering (removes 1-2px crossing lines
 *    that touch characters while preserving full character strokes & smooth curves).
 * 4. Safety fallback so ultra-thin fonts are never erased.
 * 5. Tight auto-crop with clean padding + smooth 2x anti-aliased high-contrast rendering
 *    in crisp deep navy ink on pure white.
 */
object CaptchaClarityProcessor {

    private const val INK_R = 10
    private const val INK_G = 28
    private const val INK_B = 64

    fun enhanceBitmap(source: Bitmap, mode: CaptchaCleanMode): Bitmap {
        if (mode == CaptchaCleanMode.ORIGINAL) return source
        if (source.width < 12 || source.height < 12) return source

        return runCatching {
            val working = if (source.config == Bitmap.Config.ARGB_8888) {
                source
            } else {
                source.copy(Bitmap.Config.ARGB_8888, false) ?: source
            }
            val w = working.width
            val h = working.height
            val rawPixels = IntArray(w * h)
            working.getPixels(rawPixels, 0, w, 0, 0, w, h)
            if (working !== source) {
                working.recycle()
            }

            val cleaned = cleanPixels(rawPixels, w, h, mode)
            val baseOut = Bitmap.createBitmap(cleaned.width, cleaned.height, Bitmap.Config.ARGB_8888)
            baseOut.setPixels(cleaned.pixels, 0, cleaned.width, 0, 0, cleaned.width, cleaned.height)

            // Smooth 2x upscale with crisp contrast curve so text is razor-sharp even in Zoom view
            val targetScale = if (cleaned.height < 110) 2 else 1
            if (targetScale == 1) {
                baseOut
            } else {
                val upW = cleaned.width * targetScale
                val upH = cleaned.height * targetScale
                val scaled = Bitmap.createScaledBitmap(baseOut, upW, upH, true)
                baseOut.recycle()
                applyCrispContrastCurve(scaled)
                scaled
            }
        }.getOrElse { source }
    }

    fun cleanPixels(
        srcPixels: IntArray,
        width: Int,
        height: Int,
        mode: CaptchaCleanMode
    ): CleanedCaptchaPixels {
        val total = width * height
        if (mode == CaptchaCleanMode.ORIGINAL || total == 0 || srcPixels.size < total) {
            return CleanedCaptchaPixels(srcPixels.copyOf(), width, height, 0f)
        }

        // Step 1: Grayscale luminance (alpha-composited over pure white)
        val lum = IntArray(total)
        for (i in 0 until total) {
            val c = srcPixels[i]
            val a = (c ushr 24) and 0xFF
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val gray = (r * 77 + g * 150 + b * 29) ushr 8
            lum[i] = if (a >= 250) gray else ((gray * a + 255 * (255 - a)) / 255)
        }

        // Estimate background luminance from image border (75th percentile handles border marks)
        val borderSamples = IntArray(width * 2 + height * 2)
        var bIdx = 0
        for (x in 0 until width) {
            borderSamples[bIdx++] = lum[x]
            borderSamples[bIdx++] = lum[(height - 1) * width + x]
        }
        for (y in 0 until height) {
            borderSamples[bIdx++] = lum[y * width]
            borderSamples[bIdx++] = lum[y * width + (width - 1)]
        }
        borderSamples.sort(0, bIdx)
        val bgLum = borderSamples[(bIdx * 3 / 4).coerceIn(0, max(0, bIdx - 1))].coerceAtLeast(180)

        // Darkness map relative to background
        val dark = IntArray(total)
        val darkHist = IntArray(256)
        var nonBgCount = 0
        for (i in 0 until total) {
            val d = (bgLum - lum[i]).coerceIn(0, 255)
            dark[i] = d
            if (d >= 16) {
                darkHist[d]++
                nonBgCount++
            }
        }
        if (nonBgCount < 18) {
            return CleanedCaptchaPixels(srcPixels.copyOf(), width, height, 0f)
        }

        // Find 90th percentile of foreground darkness for adaptive binarization
        val p90Target = (nonBgCount * 90) / 100
        var acc = 0
        var p90Dark = 100
        for (d in 16..255) {
            acc += darkHist[d]
            if (acc >= p90Target) {
                p90Dark = d
                break
            }
        }
        val threshold = max(22, (p90Dark * if (mode == CaptchaCleanMode.STRONG) 0.34f else 0.27f).toInt())

        val initialMask = BooleanArray(total) { dark[it] >= threshold }
        val initialInkCount = initialMask.count { it }
        if (initialInkCount < 16) {
            return CleanedCaptchaPixels(srcPixels.copyOf(), width, height, 0f)
        }

        // Resolution-aware stroke thresholds (tuned to standard ~50-80px tall eCourts CAPTCHAs)
        val heightScale = (height / 64f).coerceIn(0.85f, 2.4f)
        val speckleMinArea = max(
            if (mode == CaptchaCleanMode.STRONG) 16 else 11,
            ((width * height) / if (mode == CaptchaCleanMode.STRONG) 820 else 1150)
        )

        // Step 2: Remove standalone specks and standalone thin crossing lines via connected components
        val afterComponents = pruneNoiseComponents(
            mask = initialMask,
            width = width,
            height = height,
            minSpeckleArea = speckleMinArea,
            maxLineAvgThickness = (if (mode == CaptchaCleanMode.STRONG) 2.55f else 2.20f) * heightScale,
            preserveDotsAboveText = true
        )

        // Step 3: Multi-directional stroke-thickness hysteresis to strip thin crossing lines
        // even where they intersect or graze actual characters
        val coreMinThickness = if (mode == CaptchaCleanMode.STRONG) {
            max(3, (3.2f * heightScale).toInt())
        } else {
            max(3, (2.6f * heightScale).toInt())
        }
        val afterStrokeStrip = stripThinCrossingLines(
            mask = afterComponents,
            width = width,
            height = height,
            coreMinThickness = coreMinThickness,
            strongMode = mode == CaptchaCleanMode.STRONG
        )

        // Step 4: Sweep tiny disconnected stubs left over after severing crossing arcs
        val postCleaned = pruneNoiseComponents(
            mask = afterStrokeStrip,
            width = width,
            height = height,
            minSpeckleArea = max(9, (speckleMinArea * 0.78f).toInt()),
            maxLineAvgThickness = 2.0f * heightScale,
            preserveDotsAboveText = true
        )

        // Safety guard: if an unusual ultra-thin CAPTCHA font loses too much ink, fall back to
        // gentle speckle removal + high-contrast sharpen so text is never erased!
        val postInkCount = postCleaned.count { it }
        val finalMask = if (postInkCount >= (initialInkCount * 0.24f).toInt() && postInkCount >= 24) {
            postCleaned
        } else {
            val compInk = afterComponents.count { it }
            if (compInk >= (initialInkCount * 0.30f).toInt()) afterComponents else initialMask
        }

        // Step 5: Compute tight bounding box of cleaned text for crisp auto-crop zoom
        var minX = width
        var maxX = -1
        var minY = height
        var maxY = -1
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                if (finalMask[row + x]) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < minX || maxY < minY) {
            return CleanedCaptchaPixels(srcPixels.copyOf(), width, height, 0f)
        }

        val textW = maxX - minX + 1
        val textH = maxY - minY + 1
        val padX = max(10, (textW * 0.11f).toInt())
        val padY = max(8, (textH * 0.22f).toInt())
        val outW = textW + padX * 2
        val outH = textH + padY * 2

        // Step 6: Render smooth, high-contrast deep navy text onto pure crisp white
        val outPixels = IntArray(outW * outH) { AndroidColor.WHITE }
        val maxDarkNorm = max(threshold + 20, p90Dark).toFloat()

        for (y in minY..maxY) {
            val dstY = (y - minY) + padY
            val dstRow = dstY * outW
            val srcRow = y * width
            for (x in minX..maxX) {
                val idx = srcRow + x
                val dstX = (x - minX) + padX
                if (finalMask[idx]) {
                    // Core ink pixel: solid dark judicial navy for razor-sharp readability
                    val strength = ((dark[idx] - threshold * 0.45f) / max(1f, maxDarkNorm - threshold * 0.45f))
                        .coerceIn(0.78f, 1.0f)
                    outPixels[dstRow + dstX] = blendNavyOnWhite(strength)
                } else {
                    // Gentle 4-neighbor anti-aliasing ONLY on pixels touching cleaned text edges
                    // that already carried real ink darkness (keeps edges smooth without bringing lines back)
                    var adj = 0
                    if (x > 0 && finalMask[idx - 1]) adj++
                    if (x + 1 < width && finalMask[idx + 1]) adj++
                    if (y > 0 && finalMask[idx - width]) adj++
                    if (y + 1 < height && finalMask[idx + width]) adj++
                    if (adj >= 2 && dark[idx] >= threshold * 0.45f) {
                        val edgeAlpha = (0.28f + 0.14f * adj).coerceAtMost(0.70f)
                        outPixels[dstRow + dstX] = blendNavyOnWhite(edgeAlpha)
                    } else if (adj == 1 && dark[idx] >= threshold * 0.65f) {
                        outPixels[dstRow + dstX] = blendNavyOnWhite(0.26f)
                    }
                }
            }
        }

        val finalInkCount = finalMask.count { it }
        val removedRatio = ((initialInkCount - finalInkCount).coerceAtLeast(0)).toFloat() / initialInkCount.toFloat()
        return CleanedCaptchaPixels(
            pixels = outPixels,
            width = outW,
            height = outH,
            removedNoiseRatio = removedRatio
        )
    }

    private fun pruneNoiseComponents(
        mask: BooleanArray,
        width: Int,
        height: Int,
        minSpeckleArea: Int,
        maxLineAvgThickness: Float,
        preserveDotsAboveText: Boolean
    ): BooleanArray {
        val total = width * height
        val visited = BooleanArray(total)
        val out = mask.copyOf()
        val queue = IntArray(total)
        val compPixels = IntArray(total)

        for (start in 0 until total) {
            if (!mask[start] || visited[start]) continue
            var qHead = 0
            var qTail = 0
            var cSize = 0
            queue[qTail++] = start
            visited[start] = true

            var minX = start % width
            var maxX = minX
            var minY = start / width
            var maxY = minY

            while (qHead < qTail) {
                val cur = queue[qHead++]
                compPixels[cSize++] = cur
                val cx = cur % width
                val cy = cur / width
                if (cx < minX) minX = cx
                if (cx > maxX) maxX = cx
                if (cy < minY) minY = cy
                if (cy > maxY) maxY = cy

                val y0 = max(0, cy - 1)
                val y1 = min(height - 1, cy + 1)
                val x0 = max(0, cx - 1)
                val x1 = min(width - 1, cx + 1)
                for (ny in y0..y1) {
                    val nRow = ny * width
                    for (nx in x0..x1) {
                        val nIdx = nRow + nx
                        if (mask[nIdx] && !visited[nIdx]) {
                            visited[nIdx] = true
                            queue[qTail++] = nIdx
                        }
                    }
                }
            }

            val bw = maxX - minX + 1
            val bh = maxY - minY + 1
            val avgVertThickness = cSize.toFloat() / bw.toFloat()
            val avgHorizThickness = cSize.toFloat() / bh.toFloat()
            val bboxFill = cSize.toFloat() / max(1, bw * bh).toFloat()

            val isTinyDot = cSize < minSpeckleArea
            val isTittleOfIorJ = preserveDotsAboveText &&
                isTinyDot &&
                cSize >= 4 &&
                bw <= 8 && bh <= 8 &&
                hasVerticalStemDirectlyBelow(mask, width, height, minX, maxX, maxY)

            // Standalone thin crossing line: wide & thin vertically, OR tall & thin horizontally with very low fill
            val isStandaloneHorizontalLine = bw >= max(14, width / 8) && avgVertThickness <= maxLineAvgThickness && bboxFill < 0.26f
            val isStandaloneVerticalLine = bh >= max(16, height / 3) && avgHorizThickness <= (maxLineAvgThickness * 0.85f) && bboxFill < 0.24f

            val shouldDrop = (isTinyDot && !isTittleOfIorJ) || isStandaloneHorizontalLine || isStandaloneVerticalLine
            if (shouldDrop) {
                for (i in 0 until cSize) {
                    out[compPixels[i]] = false
                }
            }
        }
        return out
    }

    private fun hasVerticalStemDirectlyBelow(
        mask: BooleanArray,
        width: Int,
        height: Int,
        minX: Int,
        maxX: Int,
        maxY: Int
    ): Boolean {
        val searchYStart = maxY + 2
        val searchYEnd = min(height - 1, maxY + 11)
        if (searchYStart > searchYEnd) return false
        val xStart = max(0, minX - 1)
        val xEnd = min(width - 1, maxX + 1)
        var hits = 0
        for (y in searchYStart..searchYEnd) {
            val row = y * width
            for (x in xStart..xEnd) {
                if (mask[row + x]) hits++
            }
        }
        return hits >= 6
    }

    private fun stripThinCrossingLines(
        mask: BooleanArray,
        width: Int,
        height: Int,
        coreMinThickness: Int,
        strongMode: Boolean
    ): BooleanArray {
        val total = width * height
        val core = BooleanArray(total)
        val thickness = IntArray(total)
        val density5 = IntArray(total)

        // Measure 4-axis local thickness + 5x5 density for each foreground pixel
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val idx = row + x
                if (!mask[idx]) continue

                val hRun = measureRun(mask, width, height, x, y, 1, 0, 12)
                val vRun = measureRun(mask, width, height, x, y, 0, 1, 12)
                val d1Run = measureRun(mask, width, height, x, y, 1, 1, 12)
                val d2Run = measureRun(mask, width, height, x, y, 1, -1, 12)
                val minThick = minOf(hRun, vRun, d1Run, d2Run)
                thickness[idx] = minThick

                // Count foreground pixels in 3x3 and 5x5 windows
                var n3 = 0
                var n5 = 0
                val y0 = max(0, y - 2)
                val y1 = min(height - 1, y + 2)
                val x0 = max(0, x - 2)
                val x1 = min(width - 1, x + 2)
                for (ny in y0..y1) {
                    val nRow = ny * width
                    val dy = abs(ny - y)
                    for (nx in x0..x1) {
                        if (mask[nRow + nx]) {
                            n5++
                            if (dy <= 1 && abs(nx - x) <= 1) n3++
                        }
                    }
                }
                density5[idx] = n5

                val isCore = if (strongMode) {
                    (minThick >= coreMinThickness && n5 >= 13) || (minThick >= 2 && n3 >= 8 && n5 >= 17)
                } else {
                    minThick >= coreMinThickness || (minThick >= 2 && n3 >= 7 && n5 >= 14)
                }
                if (isCore) {
                    core[idx] = true
                }
            }
        }

        // Hysteresis recovery: keep smooth 2px letter edges & crossbars within 2px of solid letter cores,
        // while leaving 1px crossing arcs and extended thin lines completely stripped away.
        val out = core.copyOf()
        val maxRecoverDist = if (strongMode) 1 else 2
        val minRecoverN5 = if (strongMode) 12 else 9

        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val idx = row + x
                if (!mask[idx] || core[idx]) continue
                if (thickness[idx] < 2 || density5[idx] < minRecoverN5) continue

                var nearCore = false
                val y0 = max(0, y - maxRecoverDist)
                val y1 = min(height - 1, y + maxRecoverDist)
                val x0 = max(0, x - maxRecoverDist)
                val x1 = min(width - 1, x + maxRecoverDist)
                loop@ for (ny in y0..y1) {
                    val nRow = ny * width
                    for (nx in x0..x1) {
                        if (core[nRow + nx]) {
                            nearCore = true
                            break@loop
                        }
                    }
                }
                if (nearCore) {
                    out[idx] = true
                }
            }
        }
        return out
    }

    private fun measureRun(
        mask: BooleanArray,
        width: Int,
        height: Int,
        startX: Int,
        startY: Int,
        dx: Int,
        dy: Int,
        maxCap: Int
    ): Int {
        var count = 1
        var x = startX + dx
        var y = startY + dy
        while (count < maxCap && x in 0 until width && y in 0 until height && mask[y * width + x]) {
            count++
            x += dx
            y += dy
        }
        x = startX - dx
        y = startY - dy
        while (count < maxCap && x in 0 until width && y in 0 until height && mask[y * width + x]) {
            count++
            x -= dx
            y -= dy
        }
        return count
    }

    private fun blendNavyOnWhite(inkAlpha: Float): Int {
        val a = inkAlpha.coerceIn(0f, 1f)
        val inv = 1f - a
        val r = (INK_R * a + 255f * inv).toInt().coerceIn(0, 255)
        val g = (INK_G * a + 255f * inv).toInt().coerceIn(0, 255)
        val b = (INK_B * a + 255f * inv).toInt().coerceIn(0, 255)
        return AndroidColor.argb(255, r, g, b)
    }

    private fun applyCrispContrastCurve(bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        val px = IntArray(w * h)
        bitmap.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val c = px[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val lum = (r * 77 + g * 150 + b * 29) ushr 8
            px[i] = when {
                lum > 232 -> AndroidColor.WHITE
                lum < 95 -> AndroidColor.rgb(INK_R, INK_G, INK_B)
                else -> {
                    // Steep smoothstep S-curve for razor-crisp anti-aliased glyph edges
                    val t = ((232 - lum).toFloat() / (232 - 95).toFloat()).coerceIn(0f, 1f)
                    val s = t * t * (3f - 2f * t)
                    blendNavyOnWhite(s)
                }
            }
        }
        bitmap.setPixels(px, 0, w, 0, 0, w, h)
    }
}

/**
 * Shared Clear CAPTCHA renderer used across AI Chat Lookup, Case Status, and Cause List.
 *
 * Defaults to Clean View (crossing lines & noise marks removed, auto-cropped and sharpened)
 * with instant 1-tap switching between Clean / Strong / Original and tap-to-zoom Magnifier.
 */
@Composable
fun ClearCaptchaDisplaySection(
    captchaBitmap: Bitmap?,
    isLoading: Boolean,
    loadingMessage: String = "Loading CAPTCHA…",
    emptyMessage: String = "Tap refresh to load CAPTCHA",
    onRefreshCaptcha: () -> Unit,
    refreshEnabled: Boolean = true,
    boxHeight: Dp = 64.dp,
    testTagPrefix: String = "clear_captcha",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settingsStore = remember(context) { LocalSettingsStore(context) }
    val ecColors = LocalECourtsColors.current

    var cleanMode by remember {
        mutableStateOf(CaptchaCleanMode.fromStored(settingsStore.getCaptchaCleanMode()))
    }
    var showMagnifier by remember { mutableStateOf(false) }

    val displayBitmap = remember(captchaBitmap, cleanMode) {
        if (captchaBitmap == null) {
            null
        } else {
            CaptchaClarityProcessor.enhanceBitmap(captchaBitmap, cleanMode)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PureWhite,
                border = BorderStroke(
                    width = 1.1.dp,
                    color = if (cleanMode != CaptchaCleanMode.ORIGINAL && captchaBitmap != null) {
                        ElectricBlue.copy(alpha = 0.45f)
                    } else {
                        ecColors.cardBorder
                    }
                ),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(boxHeight)
                    .clickable(enabled = !isLoading && captchaBitmap != null) {
                        showMagnifier = true
                    }
                    .testTag("${testTagPrefix}_image_box")
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = RoyalBlue
                                )
                                Text(
                                    text = loadingMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF344054),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        displayBitmap != null -> {
                            Image(
                                bitmap = displayBitmap.asImageBitmap(),
                                contentDescription = "Live eCourts CAPTCHA (${cleanMode.label})",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }

                        else -> {
                            Text(
                                text = emptyMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF475467)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = Color(0xFFFAF6E8),
                border = BorderStroke(1.dp, ecColors.cardBorder),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .size(48.dp)
                    .clickable(enabled = refreshEnabled && !isLoading, onClick = onRefreshCaptcha)
                    .testTag("${testTagPrefix}_refresh_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh CAPTCHA",
                        tint = DeepJudicialNavy,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Compact Clean View clarity toolbar (Clean / Strong / Original + Zoom Magnifier)
        if (captchaBitmap != null && !isLoading) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CaptchaCleanMode.entries.forEach { mode ->
                    val selected = cleanMode == mode
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) {
                            if (ecColors.isDark) ElectricBlue.copy(alpha = 0.28f) else Color(0xFFEAF3FF)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (selected) 1.15.dp else 0.9.dp,
                            color = if (selected) {
                                if (ecColors.isDark) CyanHighlight.copy(alpha = 0.85f) else RoyalBlue
                            } else {
                                ecColors.cardBorder
                            }
                        ),
                        modifier = Modifier
                            .clickable {
                                cleanMode = mode
                                settingsStore.saveCaptchaCleanMode(mode.name)
                            }
                            .testTag("${testTagPrefix}_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (mode == CaptchaCleanMode.ORIGINAL) {
                                    Icons.Filled.Visibility
                                } else {
                                    Icons.Filled.AutoFixHigh
                                },
                                contentDescription = null,
                                tint = if (selected) {
                                    if (ecColors.isDark) CyanHighlight else RoyalBlue
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = mode.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) {
                                    if (ecColors.isDark) PureWhite else DeepJudicialNavy
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.9.dp, ecColors.cardBorder),
                    modifier = Modifier
                        .clickable { showMagnifier = true }
                        .testTag("${testTagPrefix}_zoom_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ZoomIn,
                            contentDescription = "Zoom CAPTCHA",
                            tint = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Zoom",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                        )
                    }
                }
            }
        }
    }

    if (showMagnifier && captchaBitmap != null) {
        CaptchaMagnifierDialog(
            rawBitmap = captchaBitmap,
            selectedMode = cleanMode,
            onSelectMode = { mode ->
                cleanMode = mode
                settingsStore.saveCaptchaCleanMode(mode.name)
            },
            onRefreshCaptcha = onRefreshCaptcha,
            refreshEnabled = refreshEnabled && !isLoading,
            onDismiss = { showMagnifier = false }
        )
    }
}

@Composable
private fun CaptchaMagnifierDialog(
    rawBitmap: Bitmap,
    selectedMode: CaptchaCleanMode,
    onSelectMode: (CaptchaCleanMode) -> Unit,
    onRefreshCaptcha: () -> Unit,
    refreshEnabled: Boolean,
    onDismiss: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val cleanedBitmap = remember(rawBitmap, selectedMode) {
        val effective = if (selectedMode == CaptchaCleanMode.ORIGINAL) CaptchaCleanMode.CLEAN else selectedMode
        CaptchaClarityProcessor.enhanceBitmap(rawBitmap, effective)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoFixHigh,
                        contentDescription = null,
                        tint = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Clear CAPTCHA Viewer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close viewer",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Crossing lines & background marks removed",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Large crisp cleaned CAPTCHA preview
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.5.dp, ElectricBlue.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                ) {
                    Image(
                        bitmap = cleanedBitmap.asImageBitmap(),
                        contentDescription = "Enlarged Clean CAPTCHA",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    )
                }

                // Clean strength switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(CaptchaCleanMode.CLEAN, CaptchaCleanMode.STRONG).forEach { mode ->
                        val active = (selectedMode == mode) ||
                            (selectedMode == CaptchaCleanMode.ORIGINAL && mode == CaptchaCleanMode.CLEAN)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) JudicialNavy else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectMode(mode) }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Original reference strip for quick comparison on tricky letters
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Original eCourts image (for comparison)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, ecColors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    ) {
                        Image(
                            bitmap = rawBitmap.asImageBitmap(),
                            contentDescription = "Original eCourts CAPTCHA",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onRefreshCaptcha,
                enabled = refreshEnabled
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("New CAPTCHA")
            }
        }
    )
}
