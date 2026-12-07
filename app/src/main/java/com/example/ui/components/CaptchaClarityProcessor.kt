package com.example.ui.components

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

            // Smooth 2x-3x upscale with crisp S-curve contrast so formatted characters are razor-sharp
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

        val strong = mode == CaptchaCleanMode.STRONG

        // Stage 1: Alpha-composited luminance & RGB color distance relative to border background
        val lum = IntArray(total)
        val rr = IntArray(total)
        val gg = IntArray(total)
        val bb = IntArray(total)
        for (i in 0 until total) {
            val c = srcPixels[i]
            val a = (c ushr 24) and 0xFF
            val r0 = (c ushr 16) and 0xFF
            val g0 = (c ushr 8) and 0xFF
            val b0 = c and 0xFF
            val r = if (a >= 250) r0 else ((r0 * a + 255 * (255 - a)) / 255)
            val g = if (a >= 250) g0 else ((g0 * a + 255 * (255 - a)) / 255)
            val b = if (a >= 250) b0 else ((b0 * a + 255 * (255 - a)) / 255)
            rr[i] = r
            gg[i] = g
            bb[i] = b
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
        val threshold = max(22, (p90Dark * if (strong) 0.36f else 0.28f).toInt())

        val initialMask = BooleanArray(total) { dark[it] >= threshold }
        val initialInkCount = initialMask.count { it }
        if (initialInkCount < 16) {
            return CleanedCaptchaPixels(srcPixels.copyOf(), width, height, 0f)
        }

        val heightScale = (height / 64f).coerceIn(0.82f, 2.4f)
        val speckleMinArea = max(
            if (strong) 18 else 12,
            ((width * height) / if (strong) 760 else 1080)
        )

        // Estimate the dominant character height (75th percentile of active column vertical spans)
        val charH = estimateCharacterHeight(initialMask, width, height)

        // Stage 2: Suppress lighter secondary-ink crossing lines (common when portal draws grey/colored arcs over dark text)
        val afterToneFilter = suppressLighterCrossingInk(
            mask = initialMask,
            dark = dark,
            width = width,
            height = height,
            p90Dark = p90Dark,
            maxWaveThick = max(4, ((if (strong) 5.0f else 4.2f) * heightScale).toInt())
        )

        // Stage 3: Wave-bridge, stray outer tail (~ / --), and sinusoidal crossing-ribbon removal
        val afterWaveStrip = stripWavyCrossingLinesAndTails(
            mask = afterToneFilter,
            width = width,
            height = height,
            charH = charH,
            heightScale = heightScale,
            strongMode = strong
        )

        // Stage 4: Connected-component cleanup of severed fragments, speckles & stray dashes
        // (preserving i/j tittles directly above vertical letter stems)
        val afterComponents = pruneNoiseComponents(
            mask = afterWaveStrip,
            width = width,
            height = height,
            charH = charH,
            minSpeckleArea = speckleMinArea,
            maxLineAvgThickness = (if (strong) 3.4f else 2.8f) * heightScale,
            preserveDotsAboveText = true
        )

        // Stage 5: Fine 1-2px residual hair/arc cleanup around remaining glyph silhouettes
        val afterFineStrip = stripThinCrossingHairs(
            mask = afterComponents,
            width = width,
            height = height,
            strongMode = strong
        )

        val postCleaned = pruneNoiseComponents(
            mask = afterFineStrip,
            width = width,
            height = height,
            charH = charH,
            minSpeckleArea = max(9, (speckleMinArea * 0.78f).toInt()),
            maxLineAvgThickness = (if (strong) 2.7f else 2.3f) * heightScale,
            preserveDotsAboveText = true
        )

        // Safety guard: never erase an ultra-thin CAPTCHA font
        val postInkCount = postCleaned.count { it }
        val finalMask = when {
            postInkCount >= (initialInkCount * 0.22f).toInt() && postInkCount >= 24 -> postCleaned
            else -> {
                val waveInk = afterComponents.count { it }
                when {
                    waveInk >= (initialInkCount * 0.25f).toInt() && waveInk >= 24 -> afterComponents
                    else -> {
                        val basic = pruneNoiseComponents(
                            mask = initialMask,
                            width = width,
                            height = height,
                            charH = charH,
                            minSpeckleArea = max(8, speckleMinArea / 2),
                            maxLineAvgThickness = 2.0f * heightScale,
                            preserveDotsAboveText = true
                        )
                        if (basic.count { it } >= 20) basic else initialMask
                    }
                }
            }
        }

        // Stage 6: Proper formatted layout — auto-crop, detect clean inter-character valleys,
        // add crisp breathing space between characters, and render onto a neat high-contrast reading strip
        return renderFormattedCaptcha(
            finalMask = finalMask,
            dark = dark,
            width = width,
            height = height,
            threshold = threshold,
            p90Dark = p90Dark,
            initialInkCount = initialInkCount,
            charH = charH
        )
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
        if (p90Dark < 130) return mask
        val out = mask.copyOf()
        val secondaryCeiling = (p90Dark * 0.56f).toInt()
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
        // Only keep tone filtering if it didn't collapse low-contrast text
        val kept = out.count { it }
        val orig = mask.count { it }
        return if (kept >= (orig * 0.40f).toInt()) out else mask
    }

    /**
     * Targets thick 2-5px horizontal / sinusoidal crossing waves (like Securimage's `~69ia79--`)
     * without breaking real character strokes:
     * 1. Detects pure wave-bridge columns & stray outer tails where vertical column span is tiny
     *    relative to `charH`.
     * 2. Traces horizontal/gently-sloped thin-vertical-run (`vRun <= maxWaveThick`) ribbons that
     *    attach directly to those wave bridges or stretch wider than a single character — erasing
     *    the wave right up to each character's vertical stem while leaving stems (`vRun > maxWaveThick`)
     *    100% solid and unbroken!
     */
    private fun stripWavyCrossingLinesAndTails(
        mask: BooleanArray,
        width: Int,
        height: Int,
        charH: Int,
        heightScale: Float,
        strongMode: Boolean
    ): BooleanArray {
        val total = width * height
        val out = mask.copyOf()

        val maxWaveThick = if (strongMode) {
            max(5, (5.2f * heightScale).toInt())
        } else {
            max(4, (4.3f * heightScale).toInt())
        }
        val maxBridgeSpan = min(
            max(maxWaveThick + 2, (charH * if (strongMode) 0.40f else 0.34f).toInt()),
            maxWaveThick + 5
        )
        val tallCharMinSpan = max(maxBridgeSpan + 3, (charH * 0.52f).toInt())

        // Per-column vertical span & bounding Y
        val colSpan = IntArray(width)
        val colMinY = IntArray(width) { height }
        val colMaxY = IntArray(width) { -1 }
        val colInkCount = IntArray(width)
        for (x in 0 until width) {
            var mn = height
            var mx = -1
            var cnt = 0
            for (y in 0 until height) {
                if (mask[y * width + x]) {
                    if (y < mn) mn = y
                    if (y > mx) mx = y
                    cnt++
                }
            }
            if (mx >= mn) {
                colSpan[x] = mx - mn + 1
                colMinY[x] = mn
                colMaxY[x] = mx
                colInkCount[x] = cnt
            }
        }

        // Find the outermost genuine tall character columns (leftCharBound .. rightCharBound)
        // Everything outside these bounds that never reaches tallCharMinSpan is a stray tail (~ or --)!
        var leftCharBound = width
        var rightCharBound = -1
        for (x in 0 until width) {
            if (colSpan[x] >= tallCharMinSpan) {
                if (x < leftCharBound) leftCharBound = x
                if (x > rightCharBound) rightCharBound = x
            }
        }
        // Allow 3px shoulder around real tall columns for thin curved letter edges (like left curve of 6/c)
        val safeLeft = max(0, leftCharBound - 3)
        val safeRight = min(width - 1, rightCharBound + 3)

        // Identify pure wave-bridge columns (between characters) & outer tail columns
        val isWaveCol = BooleanArray(width)
        if (rightCharBound >= leftCharBound) {
            // 1) Outer tails strictly outside the tall character band
            for (x in 0 until width) {
                if (colSpan[x] > 0 && (x < safeLeft || x > safeRight) && colSpan[x] <= maxBridgeSpan + 2) {
                    isWaveCol[x] = true
                }
            }
            // 2) Contiguous low-span inter-character bridges inside the character band
            var x = safeLeft
            while (x <= safeRight) {
                if (colSpan[x] in 1..maxBridgeSpan) {
                    val runStart = x
                    while (x <= safeRight && colSpan[x] in 1..maxBridgeSpan) x++
                    val runEnd = x - 1
                    val runLen = runEnd - runStart + 1
                    // Either >= 2 cols wide OR touches an empty column on one side (clean bridge break)
                    val touchesGap = (runStart > 0 && colSpan[runStart - 1] == 0) ||
                        (runEnd + 1 < width && colSpan[runEnd + 1] == 0)
                    if (runLen >= 2 || touchesGap) {
                        for (cx in runStart..runEnd) {
                            isWaveCol[cx] = true
                        }
                    }
                } else {
                    x++
                }
            }
        }

        // Precompute vertical run length for every foreground pixel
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

        // Mark thin-vertical-run candidate pixels (`vRun <= maxWaveThick`)
        val isThinVert = BooleanArray(total) { idx ->
            mask[idx] && vRuns[idx] in 1..maxWaveThick
        }

        // Seed wave pixels:
        //  (A) All foreground pixels in pure wave/tail columns (with vRun <= maxWaveThick + 1)
        //  (B) Any isolated thin vertical run sitting in open vertical space (gap >= 4px above AND below,
        //      and not a compact i/j tittle above a vertical stem)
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

        // Flood-trace thin-vertical-run ribbons connected horizontally/diagonally to wave seeds!
        // Because vertical character stems have `vRun > maxWaveThick`, the flood stops IMMEDIATELY
        // at every character stem wall, cleanly removing the wavy crossing line right up to the letter
        // without punching holes in any letter!
        val waveToErase = isWaveSeed.copyOf()
        val queue = IntArray(total)
        var qHead = 0
        var qTail = 0
        for (i in 0 until total) {
            if (isWaveSeed[i]) {
                queue[qTail++] = i
            }
        }

        // Track horizontal reach from the nearest wave seed so we don't accidentally walk
        // through a genuine horizontal glyph bar far from a crossing bridge
        val distFromSeed = IntArray(total) { if (isWaveSeed[it]) 0 else Int.MAX_VALUE }
        val maxPenetration = if (strongMode) max(14, (charH * 0.72f).toInt()) else max(10, (charH * 0.55f).toInt())

        while (qHead < qTail) {
            val cur = queue[qHead++]
            val curDist = distFromSeed[cur]
            if (curDist >= maxPenetration) continue
            val cx = cur % width
            val cy = cur / width

            // Only step horizontally or gently diagonally (±1px in Y) along the wave path
            val y0 = max(0, cy - 1)
            val y1 = min(height - 1, cy + 1)
            val x0 = max(0, cx - 1)
            val x1 = min(width - 1, cx + 1)
            for (nx in x0..x1) {
                for (ny in y0..y1) {
                    if (nx == cx && ny == cy) continue
                    val nIdx = ny * width + nx
                    if (!isThinVert[nIdx] || waveToErase[nIdx]) continue

                    // Protect top/bottom glyph caps (like the top bar of '7' or base of '2')
                    // unless the pixel is still in an inter-character/outer wave column or clearly mid-height
                    val colH = colSpan[nx]
                    val inTallCol = colH >= tallCharMinSpan
                    if (inTallCol) {
                        val relY = (ny - colMinY[nx]).toFloat() / max(1, colH).toFloat()
                        val atExtremeCap = relY < 0.14f || relY > 0.86f
                        if (atExtremeCap && curDist > 3) continue
                    }

                    waveToErase[nIdx] = true
                    distFromSeed[nIdx] = curDist + 1
                    queue[qTail++] = nIdx
                }
            }
        }

        // Second pass: catch long standalone thin-vertical-run horizontal crossing bars
        // that traverse open cavities across multiple characters without hitting an outer tail
        val visitedBand = BooleanArray(total)
        val bandPixels = IntArray(total)
        val longWaveMinW = max(16, (charH * if (strongMode) 0.92f else 1.10f).toInt())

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
            if (bw >= longWaveMinW && avgVRun <= maxWaveThick - 0.3f && bh <= max(10, (charH * 0.50f).toInt())) {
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
        return out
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

            // Standalone crossing line, severed dash (-), or squiggle (~)
            val isStandaloneHorizontalLine = bw >= max(10, width / 12) &&
                avgVertThickness <= maxLineAvgThickness &&
                (bboxFill < 0.42f || bh <= max(7, (charH * 0.30f).toInt()))
            val isSeveredFlatStub = bh <= max(7, (charH * 0.28f).toInt()) &&
                bw >= bh &&
                !isTittleOfIorJ
            val isStandaloneVerticalLine = bh >= max(16, height / 3) &&
                avgHorizThickness <= (maxLineAvgThickness * 0.72f) &&
                bboxFill < 0.24f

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
     * Gentle secondary pass that trims lingering 1-2px hairline wisps protruding off glyph edges
     * while preserving full smooth letter curves and 2px crossbars inside character cores.
     */
    private fun stripThinCrossingHairs(
        mask: BooleanArray,
        width: Int,
        height: Int,
        strongMode: Boolean
    ): BooleanArray {
        val total = width * height
        val core = BooleanArray(total)
        val thickness = IntArray(total)
        val density5 = IntArray(total)

        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val idx = row + x
                if (!mask[idx]) continue

                val hRun = measureRun(mask, width, height, x, y, 1, 0, 10)
                val vRun = measureRun(mask, width, height, x, y, 0, 1, 10)
                val d1Run = measureRun(mask, width, height, x, y, 1, 1, 10)
                val d2Run = measureRun(mask, width, height, x, y, 1, -1, 10)
                val minThick = minOf(hRun, vRun, d1Run, d2Run)
                thickness[idx] = minThick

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
                    (minThick >= 3 && n5 >= 11) || (minThick >= 2 && n3 >= 7 && n5 >= 14)
                } else {
                    minThick >= 3 || (minThick >= 2 && n3 >= 6 && n5 >= 11)
                }
                if (isCore) {
                    core[idx] = true
                }
            }
        }

        val out = core.copyOf()
        val maxRecoverDist = if (strongMode) 1 else 2
        val minRecoverN5 = if (strongMode) 10 else 8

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

    /**
     * Renders the cleaned glyphs in a proper, cleanly-spaced visual format:
     * - Tightly crops empty margins
     * - Detects clean inter-character horizontal gaps and inserts subtle breathing space (+4px)
     *   so tightly packed characters (e.g. `69ia79`) separate clearly for effortless human reading
     * - Places characters centered above an ultra-faint alignment guide on crisp pure white
     */
    private fun renderFormattedCaptcha(
        finalMask: BooleanArray,
        dark: IntArray,
        width: Int,
        height: Int,
        threshold: Int,
        p90Dark: Int,
        initialInkCount: Int,
        charH: Int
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

        // Insert a clean +4px breathing gap between distinct character segments (when 2..8 segments found)
        val extraCharGap = if (segments.size in 2..8) max(3, (charH * 0.16f).toInt().coerceAtMost(6)) else 0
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

        val maxDarkNorm = max(threshold + 20, p90Dark).toFloat()

        fun copyColumn(srcX: Int, dstX: Int) {
            for (y in minY..maxY) {
                val dstY = (y - minY) + padY
                val dstIdx = dstY * outW + dstX
                val srcIdx = y * width + srcX
                if (finalMask[srcIdx]) {
                    val strength = ((dark[srcIdx] - threshold * 0.42f) / max(1f, maxDarkNorm - threshold * 0.42f))
                        .coerceIn(0.84f, 1.0f)
                    outPixels[dstIdx] = blendNavyOnWhite(strength)
                } else {
                    var adj = 0
                    if (srcX > 0 && finalMask[srcIdx - 1]) adj++
                    if (srcX + 1 < width && finalMask[srcIdx + 1]) adj++
                    if (y > 0 && finalMask[srcIdx - width]) adj++
                    if (y + 1 < height && finalMask[srcIdx + width]) adj++
                    if (adj >= 2 && dark[srcIdx] >= threshold * 0.45f) {
                        val edgeAlpha = (0.28f + 0.14f * adj).coerceAtMost(0.72f)
                        outPixels[dstIdx] = blendNavyOnWhite(edgeAlpha)
                    } else if (adj == 1 && dark[srcIdx] >= threshold * 0.68f) {
                        outPixels[dstIdx] = blendNavyOnWhite(0.24f)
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
                lum > 234 -> AndroidColor.WHITE
                lum < 98 -> AndroidColor.rgb(INK_R, INK_G, INK_B)
                else -> {
                    val t = ((234 - lum).toFloat() / (234 - 98).toFloat()).coerceIn(0f, 1f)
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
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
