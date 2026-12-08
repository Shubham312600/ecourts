package com.example.ui.components

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    ORIGINAL("Original", "Raw");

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
 * Pure pixel buffer result so the denoising / wave-stripping / formatting algorithm is
 * decoupled from Android Bitmap internals and fully deterministic.
 */
data class CleanedCaptchaPixels(
    val pixels: IntArray,
    val width: Int,
    val height: Int,
    val removedNoiseRatio: Float
)

/**
 * On-device visual readability & formatting processor tailored for official eCourts & High Court
 * Securimage CAPTCHAs. Automatically strips wavy horizontal crossing lines, stray outer tails,
 * and speckles while preserving every character stroke intact, then lays out the cleaned
 * characters cleanly spaced on a crisp high-contrast white reading strip for effortless manual typing.
 */
object CaptchaClarityProcessor {

    private const val INK_R = 10
    private const val INK_G = 26
    private const val INK_B = 62

    // Ultra-light baseline guide color so characters sit in a neat formatted reading strip
    private const val GUIDE_R = 226
    private const val GUIDE_G = 235
    private const val GUIDE_B = 247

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

            // Smooth 2x-3x upscale with crisp contrast curve so formatted characters are razor-sharp
            val targetScale = when {
                cleaned.height < 78 -> 3
                cleaned.height < 135 -> 2
                else -> 1
            }
            if (targetScale == 1) {
                baseOut
            } else {
                val upW = cleaned.width * targetScale
                val upH = cleaned.height * targetScale
                val scaled = Bitmap.createScaledBitmap(baseOut, upW, upH, true)
                baseOut.recycle()
                applyCrispContrastCurve(scaled, strong = mode == CaptchaCleanMode.STRONG)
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

        val strong = mode == CaptchaCleanMode.STRONG

        // Stage 1: Alpha-composited luminance relative to border background
        val lum = IntArray(total)
        for (i in 0 until total) {
            val c = srcPixels[i]
            val a = (c ushr 24) and 0xFF
            val r0 = (c ushr 16) and 0xFF
            val g0 = (c ushr 8) and 0xFF
            val b0 = c and 0xFF
            val r = if (a >= 250) r0 else ((r0 * a + 255 * (255 - a)) / 255)
            val g = if (a >= 250) g0 else ((g0 * a + 255 * (255 - a)) / 255)
            val b = if (a >= 250) b0 else ((b0 * a + 255 * (255 - a)) / 255)
            lum[i] = (r * 77 + g * 150 + b * 29) ushr 8
        }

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
        val threshold = max(18, (p90Dark * if (strong) 0.25f else 0.22f).toInt())

        val initialMask = BooleanArray(total) { dark[it] >= threshold }
        val initialInkCount = initialMask.count { it }
        if (initialInkCount < 16) {
            return CleanedCaptchaPixels(srcPixels.copyOf(), width, height, 0f)
        }

        val heightScale = (height / 64f).coerceIn(0.82f, 2.4f)
        val charH = estimateCharacterHeight(initialMask, width, height)

        // Stage 2: Detect whether this CAPTCHA actually contains crossing waves/lines or noise.
        // Clean no-line CAPTCHAs (e.g. `9krrp8`) MUST NOT undergo destructive wave-bridge stripping
        // so letter overhangs like the top hook of `r`, `f`, `t`, `7`, `c` stay 100% crisp and intact.
        val hasCrossingLines = detectCrossingLines(
            mask = initialMask,
            width = width,
            height = height,
            charH = charH,
            heightScale = heightScale
        )

        val finalMask: BooleanArray = if (!hasCrossingLines) {
            // Lossless glyph preservation: only remove tiny isolated background dust dots (1-5px)
            val dustMaxArea = max(4, min(9, (width * height) / 3200))
            val dustCleaned = pruneTinyDustOnly(
                mask = initialMask,
                width = width,
                height = height,
                maxDustArea = dustMaxArea
            )
            if (dustCleaned.count { it } >= (initialInkCount * 0.70f).toInt()) dustCleaned else initialMask
        } else {
            val speckleMinArea = max(
                if (strong) 16 else 10,
                ((width * height) / if (strong) 820 else 1250)
            )

            // Stage 2b: Suppress noticeably lighter grey/tinted secondary crossing lines
            val afterToneFilter = suppressLighterCrossingInk(
                mask = initialMask,
                dark = dark,
                width = width,
                height = height,
                p90Dark = p90Dark,
                maxWaveThick = max(4, ((if (strong) 4.8f else 3.8f) * heightScale).toInt())
            )

            // Stage 3: Overhang-safe wave-bridge & wide outer-tail removal
            val (afterWaveStrip, erasedByWave) = stripWavyCrossingLinesAndTails(
                mask = afterToneFilter,
                width = width,
                height = height,
                charH = charH,
                heightScale = heightScale,
                strongMode = strong
            )

            // Stage 4: Connected-component cleanup of severed crossing dashes & speckles
            val afterComponents = pruneNoiseComponents(
                mask = afterWaveStrip,
                width = width,
                height = height,
                charH = charH,
                minSpeckleArea = speckleMinArea,
                maxLineAvgThickness = (if (strong) 3.2f else 2.5f) * heightScale,
                preserveDotsAboveText = true
            )

            // Stage 5: In Strong mode, trim lingering thin crossing wisps ONLY adjacent to
            // previously erased wave junctions so untouched letter strokes never erode.
            val afterFineStrip = if (strong) {
                trimResidualWaveSpurs(
                    mask = afterComponents,
                    erasedWaveMask = erasedByWave,
                    width = width,
                    height = height
                )
            } else {
                afterComponents
            }

            val postCleaned = pruneNoiseComponents(
                mask = afterFineStrip,
                width = width,
                height = height,
                charH = charH,
                minSpeckleArea = max(7, (speckleMinArea * 0.72f).toInt()),
                maxLineAvgThickness = (if (strong) 2.6f else 2.1f) * heightScale,
                preserveDotsAboveText = true
            )

            // Safety guard: never erase an ultra-thin CAPTCHA font
            val postInkCount = postCleaned.count { it }
            when {
                postInkCount >= (initialInkCount * 0.24f).toInt() && postInkCount >= 24 -> postCleaned
                else -> {
                    val waveInk = afterComponents.count { it }
                    when {
                        waveInk >= (initialInkCount * 0.28f).toInt() && waveInk >= 24 -> afterComponents
                        else -> pruneTinyDustOnly(
                            mask = initialMask,
                            width = width,
                            height = height,
                            maxDustArea = max(5, speckleMinArea / 2)
                        )
                    }
                }
            }
        }

        // Stage 6: Crisp formatted layout — auto-crop, separate clean inter-character segments,
        // apply distinct breathing space & contrast for Clean vs Strong modes
        return renderFormattedCaptcha(
            finalMask = finalMask,
            dark = dark,
            width = width,
            height = height,
            threshold = threshold,
            p90Dark = p90Dark,
            initialInkCount = initialInkCount,
            charH = charH,
            strongMode = strong,
            hadCrossingLines = hasCrossingLines
        )
    }

    /**
     * Distinguishes CAPTCHAs that actually contain crossing waves/lines/dashes (e.g. `~69ia79--`)
     * from clean, line-free CAPTCHAs (e.g. `9krrp8`).
     */
    private fun detectCrossingLines(
        mask: BooleanArray,
        width: Int,
        height: Int,
        charH: Int,
        heightScale: Float
    ): Boolean {
        val total = width * height
        val visited = BooleanArray(total)
        val queue = IntArray(total)

        val maxWaveThick = max(4, (4.3f * heightScale).toInt())
        val mergedBlobMinW = max(28, (charH * 1.75f).toInt())
        val standaloneLineMinW = max(12, (charH * 0.55f).toInt())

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
                cSize++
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
            val avgVertThick = cSize.toFloat() / max(1, bw).toFloat()

            // Signal 1: Multiple characters fused together into one wide super-blob by a crossing wave
            if (bw >= mergedBlobMinW && bh >= max(12, (charH * 0.50f).toInt())) {
                return true
            }
            // Signal 2: Standalone wide thin crossing line/dash/squiggle (e.g. `--` or `~`)
            if (bw >= standaloneLineMinW &&
                avgVertThick <= maxWaveThick + 0.4f &&
                bh <= max(10, (charH * 0.42f).toInt())
            ) {
                return true
            }
        }

        // Signal 3: Check for wide outer tails or true two-sided thin bridges between tall character columns
        val colSpan = IntArray(width)
        for (x in 0 until width) {
            var mn = height
            var mx = -1
            for (y in 0 until height) {
                if (mask[y * width + x]) {
                    if (y < mn) mn = y
                    if (y > mx) mx = y
                }
            }
            if (mx >= mn) colSpan[x] = mx - mn + 1
        }
        val maxBridgeSpan = min(max(maxWaveThick + 1, (charH * 0.30f).toInt()), maxWaveThick + 3)
        val tallCharMinSpan = max(maxBridgeSpan + 4, (charH * 0.54f).toInt())

        var leftTall = width
        var rightTall = -1
        for (x in 0 until width) {
            if (colSpan[x] >= tallCharMinSpan) {
                if (x < leftTall) leftTall = x
                if (x > rightTall) rightTall = x
            }
        }
        if (rightTall >= leftTall) {
            val minTailW = max(8, (charH * 0.36f).toInt())
            var leftTailCols = 0
            for (x in 0 until max(0, leftTall - 2)) {
                if (colSpan[x] in 1..maxBridgeSpan + 2) leftTailCols++
            }
            var rightTailCols = 0
            for (x in min(width, rightTall + 3) until width) {
                if (colSpan[x] in 1..maxBridgeSpan + 2) rightTailCols++
            }
            if (leftTailCols >= minTailW || rightTailCols >= minTailW) {
                return true
            }

            // Count true two-sided thin bridges connecting two tall glyphs with NO gap on either side
            var trueBridgeCount = 0
            var x = leftTall
            while (x <= rightTall) {
                if (colSpan[x] in 1..maxBridgeSpan) {
                    val runStart = x
                    while (x <= rightTall && colSpan[x] in 1..maxBridgeSpan) x++
                    val runEnd = x - 1
                    val runLen = runEnd - runStart + 1
                    val leftIsTall = runStart > 0 && colSpan[runStart - 1] >= tallCharMinSpan
                    val rightIsTall = runEnd + 1 < width && colSpan[runEnd + 1] >= tallCharMinSpan
                    if (leftIsTall && rightIsTall && runLen >= 2) {
                        trueBridgeCount++
                    }
                } else {
                    x++
                }
            }
            if (trueBridgeCount >= 2) {
                return true
            }
        }

        return false
    }

    /**
     * Ultra-safe dust remover for clean no-line CAPTCHAs: drops only tiny disconnected 1..maxDustArea
     * speckles while preserving every character stroke and every i/j dot above a stem.
     */
    private fun pruneTinyDustOnly(
        mask: BooleanArray,
        width: Int,
        height: Int,
        maxDustArea: Int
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

            if (cSize <= maxDustArea) {
                val bw = maxX - minX + 1
                val bh = maxY - minY + 1
                val isTittle = bw <= 9 && bh <= 9 &&
                    hasVerticalStemDirectlyBelow(mask, width, height, minX, maxX, maxY)
                if (!isTittle) {
                    for (i in 0 until cSize) {
                        out[compPixels[i]] = false
                    }
                }
            }
        }
        return out
    }

    private fun estimateCharacterHeight(mask: BooleanArray, width: Int, height: Int): Int {
        val spans = IntArray(width)
        var count = 0
        for (x in 0 until width) {
            var minY = height
            var maxY = -1
            for (y in 0 until height) {
                if (mask[y * width + x]) {
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
            if (maxY >= minY) {
                spans[count++] = maxY - minY + 1
            }
        }
        if (count == 0) return max(18, (height * 0.45f).toInt())
        spans.sort(0, count)
        return spans[(count * 72 / 100).coerceIn(0, count - 1)].coerceIn(14, height)
    }

    /**
     * When a portal draws crossing lines in noticeably lighter grey/tinted ink than the dark
     * primary characters, drop pixels that are BOTH significantly lighter than primary ink
     * AND vertically thin (`vRun <= maxWaveThick`).
     */
    private fun suppressLighterCrossingInk(
        mask: BooleanArray,
        dark: IntArray,
        width: Int,
        height: Int,
        p90Dark: Int,
        maxWaveThick: Int
    ): BooleanArray {
        if (p90Dark < 135) return mask
        val out = mask.copyOf()
        val secondaryCeiling = (p90Dark * 0.54f).toInt()
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val idx = row + x
                if (!mask[idx]) continue
                if (dark[idx] < secondaryCeiling) {
                    val vRun = measureRun(mask, width, height, x, y, 0, 1, maxWaveThick + 3)
                    if (vRun <= maxWaveThick) {
                        out[idx] = false
                    }
                }
            }
        }
        val kept = out.count { it }
        val orig = mask.count { it }
        return if (kept >= (orig * 0.42f).toInt()) out else mask
    }

    /**
     * Targets horizontal / sinusoidal crossing waves (like Securimage's `~69ia79--`)
     * WITHOUT chopping off real character overhangs (`r`, `f`, `t`, `7`, `c`, `L`):
     * 1. Inter-character wave bridges MUST connect tall character ink on BOTH left AND right
     *    (NEVER a one-sided cantilever touching an empty white gap!).
     * 2. Outer wave tails (`~` or `--`) must extend continuously at least `minOuterTailW` pixels
     *    outside the outermost tall character columns.
     * 3. Flood-tracing stops immediately at vertical character stems (`vRun > maxWaveThick`) and
     *    strictly protects top/bottom glyph caps (`relY < 0.22` or `relY > 0.80`).
     */
    private fun stripWavyCrossingLinesAndTails(
        mask: BooleanArray,
        width: Int,
        height: Int,
        charH: Int,
        heightScale: Float,
        strongMode: Boolean
    ): Pair<BooleanArray, BooleanArray> {
        val total = width * height
        val out = mask.copyOf()

        val maxWaveThick = if (strongMode) {
            max(4, (4.8f * heightScale).toInt())
        } else {
            max(3, (3.8f * heightScale).toInt())
        }
        val maxBridgeSpan = min(
            max(maxWaveThick + 1, (charH * if (strongMode) 0.36f else 0.30f).toInt()),
            maxWaveThick + 4
        )
        val tallCharMinSpan = max(maxBridgeSpan + 3, (charH * 0.52f).toInt())

        val colSpan = IntArray(width)
        val colMinY = IntArray(width) { height }
        val colMaxY = IntArray(width) { -1 }
        for (x in 0 until width) {
            var mn = height
            var mx = -1
            for (y in 0 until height) {
                if (mask[y * width + x]) {
                    if (y < mn) mn = y
                    if (y > mx) mx = y
                }
            }
            if (mx >= mn) {
                colSpan[x] = mx - mn + 1
                colMinY[x] = mn
                colMaxY[x] = mx
            }
        }

        var leftCharBound = width
        var rightCharBound = -1
        for (x in 0 until width) {
            if (colSpan[x] >= tallCharMinSpan) {
                if (x < leftCharBound) leftCharBound = x
                if (x > rightCharBound) rightCharBound = x
            }
        }
        val shoulder = max(4, (charH * 0.14f).toInt())
        val safeLeft = max(0, leftCharBound - shoulder)
        val safeRight = min(width - 1, rightCharBound + shoulder)

        val isWaveCol = BooleanArray(width)
        if (rightCharBound >= leftCharBound) {
            // 1) Long outer tails strictly outside the tall character band + shoulder
            val minOuterTailW = max(7, (charH * 0.28f).toInt())
            var lx = 0
            while (lx < safeLeft) {
                if (colSpan[lx] in 1..maxBridgeSpan + 2) {
                    val s = lx
                    while (lx < safeLeft && colSpan[lx] in 1..maxBridgeSpan + 2) lx++
                    if (lx - s >= minOuterTailW) {
                        for (cx in s until lx) isWaveCol[cx] = true
                    }
                } else lx++
            }
            var rx = safeRight + 1
            while (rx < width) {
                if (colSpan[rx] in 1..maxBridgeSpan + 2) {
                    val s = rx
                    while (rx < width && colSpan[rx] in 1..maxBridgeSpan + 2) rx++
                    if (rx - s >= minOuterTailW) {
                        for (cx in s until rx) isWaveCol[cx] = true
                    }
                } else rx++
            }

            // 2) TRUE two-sided inter-character bridges ONLY (must be bounded by non-empty taller ink on BOTH sides!)
            //    This NEVER marks one-sided overhangs like `r`, `f`, `t`, `7`, `c` next to white gaps!
            var x = safeLeft
            while (x <= safeRight) {
                if (colSpan[x] in 1..maxBridgeSpan) {
                    val runStart = x
                    while (x <= safeRight && colSpan[x] in 1..maxBridgeSpan) x++
                    val runEnd = x - 1
                    val leftConnected = runStart > 0 && colSpan[runStart - 1] > maxBridgeSpan
                    val rightConnected = runEnd + 1 < width && colSpan[runEnd + 1] > maxBridgeSpan
                    if (leftConnected && rightConnected) {
                        // Also check that the bridge sits in the mid-band or clearly connects two distinct stems
                        val bridgeSpanMax = (runStart..runEnd).maxOf { colSpan[it] }
                        if (bridgeSpanMax <= maxWaveThick + 2) {
                            for (cx in runStart..runEnd) {
                                isWaveCol[cx] = true
                            }
                        }
                    }
                } else {
                    x++
                }
            }
        }

        val vRuns = IntArray(total)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val idx = row + x
                if (mask[idx]) {
                    vRuns[idx] = measureRun(mask, width, height, x, y, 0, 1, maxWaveThick + 4)
                }
            }
        }

        val isThinVert = BooleanArray(total) { idx ->
            mask[idx] && vRuns[idx] in 1..maxWaveThick
        }

        val isWaveSeed = BooleanArray(total)
        for (x in 0 until width) {
            if (isWaveCol[x]) {
                for (y in 0 until height) {
                    val idx = y * width + x
                    if (mask[idx] && vRuns[idx] <= maxWaveThick + 1) {
                        isWaveSeed[idx] = true
                    }
                }
            }
        }

        val waveToErase = isWaveSeed.copyOf()
        val queue = IntArray(total)
        var qHead = 0
        var qTail = 0
        for (i in 0 until total) {
            if (isWaveSeed[i]) {
                queue[qTail++] = i
            }
        }

        val distFromSeed = IntArray(total) { if (isWaveSeed[it]) 0 else Int.MAX_VALUE }
        val maxPenetration = if (strongMode) max(12, (charH * 0.65f).toInt()) else max(8, (charH * 0.45f).toInt())

        while (qHead < qTail) {
            val cur = queue[qHead++]
            val curDist = distFromSeed[cur]
            if (curDist >= maxPenetration) continue
            val cx = cur % width
            val cy = cur / width

            val y0 = max(0, cy - 1)
            val y1 = min(height - 1, cy + 1)
            val x0 = max(0, cx - 1)
            val x1 = min(width - 1, cx + 1)
            for (nx in x0..x1) {
                for (ny in y0..y1) {
                    if (nx == cx && ny == cy) continue
                    val nIdx = ny * width + nx
                    if (!isThinVert[nIdx] || waveToErase[nIdx]) continue

                    val colH = colSpan[nx]
                    val inTallCol = colH >= tallCharMinSpan
                    if (inTallCol) {
                        val relY = (ny - colMinY[nx]).toFloat() / max(1, colH).toFloat()
                        val atGlyphCap = relY < 0.22f || relY > 0.80f
                        if (atGlyphCap && curDist > 2) continue
                    }

                    waveToErase[nIdx] = true
                    distFromSeed[nIdx] = curDist + 1
                    queue[qTail++] = nIdx
                }
            }
        }

        // Second pass: catch long standalone horizontal crossing ribbons spanning wider than a character
        val visitedBand = BooleanArray(total)
        val bandPixels = IntArray(total)
        val longWaveMinW = max(18, (charH * if (strongMode) 0.98f else 1.20f).toInt())

        for (start in 0 until total) {
            if (!isThinVert[start] || waveToErase[start] || visitedBand[start]) continue
            var bHead = 0
            var bTail = 0
            var bSize = 0
            queue[bTail++] = start
            visitedBand[start] = true

            var bMinX = start % width
            var bMaxX = bMinX
            var bMinY = start / width
            var bMaxY = bMinY
            var thinSum = 0

            while (bHead < bTail) {
                val cur = queue[bHead++]
                bandPixels[bSize++] = cur
                val cx = cur % width
                val cy = cur / width
                if (cx < bMinX) bMinX = cx
                if (cx > bMaxX) bMaxX = cx
                if (cy < bMinY) bMinY = cy
                if (cy > bMaxY) bMaxY = cy
                thinSum += vRuns[cur]

                val y0 = max(0, cy - 1)
                val y1 = min(height - 1, cy + 1)
                val x0 = max(0, cx - 1)
                val x1 = min(width - 1, cx + 1)
                for (ny in y0..y1) {
                    val nRow = ny * width
                    for (nx in x0..x1) {
                        val nIdx = nRow + nx
                        if (isThinVert[nIdx] && !waveToErase[nIdx] && !visitedBand[nIdx]) {
                            visitedBand[nIdx] = true
                            queue[bTail++] = nIdx
                        }
                    }
                }
            }

            val bw = bMaxX - bMinX + 1
            val bh = bMaxY - bMinY + 1
            val avgVRun = thinSum.toFloat() / max(1, bSize).toFloat()
            if (bw >= longWaveMinW && avgVRun <= maxWaveThick - 0.35f && bh <= max(10, (charH * 0.45f).toInt())) {
                for (i in 0 until bSize) {
                    waveToErase[bandPixels[i]] = true
                }
            }
        }

        for (i in 0 until total) {
            if (waveToErase[i]) {
                out[i] = false
            }
        }
        return out to waveToErase
    }

    private fun pruneNoiseComponents(
        mask: BooleanArray,
        width: Int,
        height: Int,
        charH: Int,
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
                bw <= 9 && bh <= 9 &&
                cSize >= 4 &&
                hasVerticalStemDirectlyBelow(mask, width, height, minX, maxX, maxY)

            // Standalone crossing line, severed flat dash (-), or squiggle (~)
            val isStandaloneHorizontalLine = bw >= max(11, width / 11) &&
                avgVertThickness <= maxLineAvgThickness &&
                (bboxFill < 0.42f || bh <= max(6, (charH * 0.28f).toInt()))
            val isSeveredFlatStub = bh <= max(6, (charH * 0.24f).toInt()) &&
                bw >= (bh * 1.35f).toInt() &&
                !isTittleOfIorJ
            val isStandaloneVerticalLine = bh >= max(16, height / 3) &&
                avgHorizThickness <= (maxLineAvgThickness * 0.70f) &&
                bboxFill < 0.22f

            val shouldDrop = ((isTinyDot || isSeveredFlatStub) && !isTittleOfIorJ) ||
                isStandaloneHorizontalLine ||
                isStandaloneVerticalLine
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
        val searchYEnd = min(height - 1, maxY + 12)
        if (searchYStart > searchYEnd) return false
        val xStart = max(0, minX - 2)
        val xEnd = min(width - 1, maxX + 2)
        var hits = 0
        for (y in searchYStart..searchYEnd) {
            val row = y * width
            for (x in xStart..xEnd) {
                if (mask[row + x]) hits++
            }
        }
        return hits >= 6
    }

    /**
     * Strong-mode-only surgical pass: trims 1-2px residual hair spurs ONLY within 3px of
     * pixels already identified as crossing-wave junctions, leaving untouched glyph strokes intact.
     */
    private fun trimResidualWaveSpurs(
        mask: BooleanArray,
        erasedWaveMask: BooleanArray,
        width: Int,
        height: Int
    ): BooleanArray {
        val out = mask.copyOf()
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val idx = row + x
                if (!mask[idx]) continue

                var nearErasedWave = false
                val wy0 = max(0, y - 3)
                val wy1 = min(height - 1, y + 3)
                val wx0 = max(0, x - 3)
                val wx1 = min(width - 1, x + 3)
                waveLoop@ for (ny in wy0..wy1) {
                    val nRow = ny * width
                    for (nx in wx0..wx1) {
                        if (erasedWaveMask[nRow + nx]) {
                            nearErasedWave = true
                            break@waveLoop
                        }
                    }
                }
                if (!nearErasedWave) continue

                val vRun = measureRun(mask, width, height, x, y, 0, 1, 6)
                val hRun = measureRun(mask, width, height, x, y, 1, 0, 6)
                if (vRun <= 2 && hRun <= 4) {
                    var n5 = 0
                    val y0 = max(0, y - 2)
                    val y1 = min(height - 1, y + 2)
                    val x0 = max(0, x - 2)
                    val x1 = min(width - 1, x + 2)
                    for (ny in y0..y1) {
                        val nRow = ny * width
                        for (nx in x0..x1) {
                            if (mask[nRow + nx]) n5++
                        }
                    }
                    if (n5 <= 10) {
                        out[idx] = false
                    }
                }
            }
        }
        return out
    }

    /**
     * Renders the cleaned glyphs in a crisp, properly formatted strip:
     * - Tightly crops empty margins
     * - Preserves original smooth anti-aliased edges so characters like `9krrp8` stay razor-sharp
     * - Clean mode: subtle natural breathing space (+4px) & balanced crisp navy ink
     * - Strong mode: wider character separation (+8px) & bold high-contrast ink for effortless reading
     */
    private fun renderFormattedCaptcha(
        finalMask: BooleanArray,
        dark: IntArray,
        width: Int,
        height: Int,
        threshold: Int,
        p90Dark: Int,
        initialInkCount: Int,
        charH: Int,
        strongMode: Boolean,
        hadCrossingLines: Boolean
    ): CleanedCaptchaPixels {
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
            return CleanedCaptchaPixels(IntArray(width * height) { AndroidColor.WHITE }, width, height, 0f)
        }

        // Group horizontally separated character segments so we can add uniform readable spacing
        val colCounts = IntArray(width)
        for (x in minX..maxX) {
            var cnt = 0
            for (y in minY..maxY) {
                if (finalMask[y * width + x]) cnt++
            }
            colCounts[x] = cnt
        }

        val segments = mutableListOf<IntRange>()
        var segStart = -1
        for (x in minX..maxX) {
            if (colCounts[x] > 0) {
                if (segStart == -1) segStart = x
            } else if (segStart != -1) {
                segments.add(segStart until x)
                segStart = -1
            }
        }
        if (segStart != -1) {
            segments.add(segStart..maxX)
        }

        // Distinct breathing gap between Clean (+4px) and Strong (+8px) when multiple characters are separated
        val extraCharGap = if (segments.size in 2..9) {
            if (strongMode) {
                max(6, (charH * 0.24f).toInt().coerceAtMost(10))
            } else {
                max(3, (charH * 0.13f).toInt().coerceAtMost(5))
            }
        } else {
            0
        }
        val contentW = if (extraCharGap > 0) {
            segments.sumOf { it.last - it.first + 1 } + (segments.size - 1) * extraCharGap
        } else {
            maxX - minX + 1
        }
        val textH = maxY - minY + 1
        val padX = max(14, (contentW * 0.12f).toInt())
        val padY = max(9, (textH * 0.24f).toInt())
        val outW = contentW + padX * 2
        val outH = textH + padY * 2

        val outPixels = IntArray(outW * outH) { AndroidColor.WHITE }

        // Draw an ultra-light horizontal reading baseline just below the character strip
        val guideY = min(outH - 3, padY + textH + max(2, padY / 3))
        val guideColor = AndroidColor.rgb(GUIDE_R, GUIDE_G, GUIDE_B)
        for (gx in max(6, padX - 6) until min(outW - 6, outW - padX + 6)) {
            if ((gx / 2) % 2 == 0) {
                outPixels[guideY * outW + gx] = guideColor
            }
        }

        val maxDarkNorm = max(threshold + 18, p90Dark).toFloat()
        val floorDark = (threshold * if (strongMode) 0.35f else 0.48f)

        fun copyColumn(srcX: Int, dstX: Int) {
            for (y in minY..maxY) {
                val dstY = (y - minY) + padY
                val dstIdx = dstY * outW + dstX
                val srcIdx = y * width + srcX
                if (finalMask[srcIdx]) {
                    val norm = ((dark[srcIdx] - floorDark) / max(1f, maxDarkNorm - floorDark)).coerceIn(0f, 1f)
                    val inkAlpha = if (strongMode) {
                        (0.78f + 0.22f * norm).coerceIn(0.78f, 1.0f)
                    } else if (!hadCrossingLines) {
                        // Faithful anti-aliased rendering for clean CAPTCHAs (crisp curves, zero bloating)
                        (0.45f + 0.55f * norm).coerceIn(0.45f, 1.0f)
                    } else {
                        (0.72f + 0.28f * norm).coerceIn(0.72f, 1.0f)
                    }
                    outPixels[dstIdx] = blendNavyOnWhite(inkAlpha)
                } else {
                    var adj = 0
                    if (srcX > 0 && finalMask[srcIdx - 1]) adj++
                    if (srcX + 1 < width && finalMask[srcIdx + 1]) adj++
                    if (y > 0 && finalMask[srcIdx - width]) adj++
                    if (y + 1 < height && finalMask[srcIdx + width]) adj++
                    if (adj >= 1 && dark[srcIdx] >= threshold * 0.38f) {
                        val normEdge = (dark[srcIdx].toFloat() / max(1f, maxDarkNorm)).coerceIn(0f, 1f)
                        val edgeAlpha = if (strongMode) {
                            (0.24f + 0.48f * normEdge).coerceAtMost(0.72f)
                        } else {
                            (0.14f + 0.42f * normEdge).coerceAtMost(0.55f)
                        }
                        outPixels[dstIdx] = blendNavyOnWhite(edgeAlpha)
                    }
                }
            }
        }

        if (extraCharGap > 0) {
            var dstCursor = padX
            segments.forEachIndexed { idx, range ->
                for (srcX in range) {
                    copyColumn(srcX, dstCursor++)
                }
                if (idx < segments.lastIndex) {
                    dstCursor += extraCharGap
                }
            }
        } else {
            for (srcX in minX..maxX) {
                copyColumn(srcX, (srcX - minX) + padX)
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

    private fun applyCrispContrastCurve(bitmap: Bitmap, strong: Boolean = false) {
        val w = bitmap.width
        val h = bitmap.height
        val px = IntArray(w * h)
        bitmap.getPixels(px, 0, w, 0, 0, w, h)
        val whiteFloor = if (strong) 226 else 238
        val inkCeil = if (strong) 132 else 90
        for (i in px.indices) {
            val c = px[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val lum = (r * 77 + g * 150 + b * 29) ushr 8
            px[i] = when {
                lum > whiteFloor -> AndroidColor.WHITE
                lum < inkCeil -> AndroidColor.rgb(INK_R, INK_G, INK_B)
                else -> {
                    val t = ((whiteFloor - lum).toFloat() / (whiteFloor - inkCeil).toFloat()).coerceIn(0f, 1f)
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
 * Automatically displays live eCourts CAPTCHAs with wavy crossing lines & stray marks stripped
 * and characters cleanly spaced/formatted for effortless human reading, with 1-tap switching
 * between Clean / Strong / Raw and a tap-to-zoom Magnifier.
 */
@Composable
fun ClearCaptchaDisplaySection(
    captchaBitmap: Bitmap?,
    isLoading: Boolean,
    loadingMessage: String = "Loading CAPTCHA…",
    emptyMessage: String = "Tap refresh to load CAPTCHA",
    onRefreshCaptcha: () -> Unit,
    refreshEnabled: Boolean = true,
    boxHeight: Dp = 76.dp,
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

    val displayBitmap by produceState<Bitmap?>(
        initialValue = captchaBitmap,
        key1 = captchaBitmap,
        key2 = cleanMode
    ) {
        value = if (captchaBitmap == null) {
            null
        } else if (cleanMode == CaptchaCleanMode.ORIGINAL) {
            captchaBitmap
        } else {
            withContext(Dispatchers.Default) {
                CaptchaClarityProcessor.enhanceBitmap(captchaBitmap, cleanMode)
            }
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
                shape = RoundedCornerShape(14.dp),
                color = PureWhite,
                border = BorderStroke(
                    width = 1.2.dp,
                    color = if (cleanMode != CaptchaCleanMode.ORIGINAL && captchaBitmap != null) {
                        ElectricBlue.copy(alpha = 0.50f)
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
                    val currentBitmap = displayBitmap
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

                        currentBitmap != null -> {
                            Image(
                                bitmap = currentBitmap.asImageBitmap(),
                                contentDescription = "Live eCourts CAPTCHA (${cleanMode.label})",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        else -> {
                            Text(
                                text = emptyMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF475467),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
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

        // Single-line, zero-wrap clarity toolbar (Clean / Strong / Raw + Zoom)
        if (captchaBitmap != null && !isLoading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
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
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                maxLines = 1,
                                softWrap = false,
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

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.9.dp, ecColors.cardBorder),
                    modifier = Modifier
                        .clickable { showMagnifier = true }
                        .testTag("${testTagPrefix}_zoom_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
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
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp,
                            maxLines = 1,
                            softWrap = false,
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
    val cleanedBitmap by produceState<Bitmap>(
        initialValue = rawBitmap,
        key1 = rawBitmap,
        key2 = selectedMode
    ) {
        val effective = if (selectedMode == CaptchaCleanMode.ORIGINAL) CaptchaCleanMode.CLEAN else selectedMode
        value = withContext(Dispatchers.Default) {
            CaptchaClarityProcessor.enhanceBitmap(rawBitmap, effective)
        }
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
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                    text = "Crossing lines stripped & characters formatted clearly",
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
                        .height(114.dp)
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
                                    maxLines = 1,
                                    softWrap = false,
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

/**
 * Compact 1-tap clipboard paste button positioned beside manual CAPTCHA text fields.
 */
@Composable
fun CaptchaPasteSideButton(
    onPasteText: (String) -> Unit,
    enabled: Boolean = true,
    testTagName: String = "captcha_paste_side_button",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (ecColors.isDark) Color(0xFF132D5E) else Color(0xFFEAF3FF),
        border = BorderStroke(1.dp, if (enabled) RoyalBlue.copy(alpha = 0.55f) else ecColors.cardBorder),
        modifier = modifier
            .height(54.dp)
            .clickable(enabled = enabled) {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clip = if (cm?.hasPrimaryClip() == true) cm.primaryClip else null
                val raw = if (clip != null && clip.itemCount > 0) {
                    clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                } else {
                    ""
                }
                val cleaned = raw.replace(Regex("[\\r\\n]+"), " ").trim().take(64)
                if (cleaned.isNotEmpty()) {
                    onPasteText(cleaned)
                } else {
                    android.widget.Toast.makeText(
                        context,
                        "Clipboard is empty",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.ContentPaste,
                contentDescription = "Paste from clipboard",
                tint = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Paste",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

