package com.example.ui.components

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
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
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LocalSettingsStore
import com.example.extensions.ocr.CaptchaBoundsRegistry
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JudicialNavy
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Visual clarity modes for displaying live government CAPTCHA images cleanly
 * to the human user (manual reading & typing — never bypasses verification).
 */
enum class CaptchaCleanMode(val label: String, val shortLabel: String) {
    CLEAN("AI Clean", "Clean"),
    STRONG("Ultra Clean", "Ultra"),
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
 * Pure pixel buffer result so the denoising / diagonal-slash / wave-stripping / formatting
 * algorithm is decoupled from Android Bitmap internals and 100% JVM unit-testable.
 */
data class CleanedCaptchaPixels(
    val pixels: IntArray,
    val width: Int,
    val height: Int,
    val removedNoiseRatio: Float,
    val strippedStraightLines: Int = 0,
    val strippedWavyLines: Boolean = false,
    val dualToneLineSuppressed: Boolean = false,
    val characterSegmentCount: Int = 0
)

/**
 * Fast deterministic quality grading used both to auto-retry broken/unreadable CAPTCHAs
 * at fetch time and to surface subtle visual clarity hints to the user.
 */
data class CaptchaQualityReport(
    val isCorruptedOrBlank: Boolean,
    val isSevereClutter: Boolean,
    val linesDetected: Int,
    val removedNoiseRatio: Float,
    val characterSegments: Int,
    val clarityBadge: String
)

private data class DetectedStraightLine(
    val angleRad: Float,
    val dx: Float,
    val dy: Float,
    val nx: Float,
    val ny: Float,
    val rho: Float,
    val tStart: Int,
    val tEnd: Int,
    val runLen: Int,
    val lineLum: Int,
    val score: Int
)

internal data class EnhancedCaptchaBundle(
    val bitmap: Bitmap,
    val report: CaptchaQualityReport
)

/**
 * On-device intelligent visual restoration & readability processor tailored for official
 * eCourts (District & High Court), Virtual Traffic Court, Parivahan e-Challan, Vahan RC,
 * PUCC, and Sarathi DL CAPTCHAs.
 *
 * Strips:
 * 1. Straight & slanted diagonal strikethrough slashes (`/` `\` `-`) of ANY ink color (darker,
 *    lighter, colored, or identical to the letters) via multi-angle Radon/Hough line detection
 *    with intersection-preserving stroke healing.
 * 2. Dual-tone & colored crossing lines (e.g., Securimage dark slashes over lighter gray letters
 *    or light/colored lines over dark text).
 * 3. Wavy/sinusoidal horizontal crossing ribbons (`~69ia79--`) and stray outer tails.
 * 4. Severed diagonal stubs, dashes, and background speckles while protecting `i`/`j` dots and
 *    real glyph overhangs (`r`, `f`, `t`, `7`, `c`).
 *
 * Renders the restored glyphs in crisp high-contrast deep navy on pure white with clean character
 * spacing, plus optional per-character magnified breakdown slices for effortless human reading.
 */
object CaptchaClarityProcessor {

    private const val INK_R = 10
    private const val INK_G = 26
    private const val INK_B = 62

    // Ultra-light baseline guide color so characters sit in a neat formatted reading strip
    private const val GUIDE_R = 226
    private const val GUIDE_G = 235
    private const val GUIDE_B = 247

    private const val PIXEL_WHITE: Int = -1 // 0xFFFFFFFF

    private fun packRgb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    private val SCAN_ANGLES_DEG: IntArray = buildList {
        for (deg in -74..74 step 2) {
            add(deg)
        }
    }.toIntArray()

    private val SCAN_COS = FloatArray(SCAN_ANGLES_DEG.size) { i ->
        cos(SCAN_ANGLES_DEG[i] * PI / 180.0).toFloat()
    }
    private val SCAN_SIN = FloatArray(SCAN_ANGLES_DEG.size) { i ->
        sin(SCAN_ANGLES_DEG[i] * PI / 180.0).toFloat()
    }

    fun enhanceBitmap(source: Bitmap, mode: CaptchaCleanMode): Bitmap {
        if (mode == CaptchaCleanMode.ORIGINAL) return source
        if (source.width < 12 || source.height < 12) return source

        return runCatching {
            val (rawPixels, w, h) = extractArgbPixels(source)
            val cleaned = cleanPixels(rawPixels, w, h, mode)
            renderScaledBitmap(cleaned, strong = mode == CaptchaCleanMode.STRONG)
        }.getOrElse { source }
    }

    internal fun enhanceBitmapWithReport(source: Bitmap, mode: CaptchaCleanMode): EnhancedCaptchaBundle {
        if (source.width < 12 || source.height < 12) {
            return EnhancedCaptchaBundle(
                bitmap = source,
                report = CaptchaQualityReport(
                    isCorruptedOrBlank = true,
                    isSevereClutter = true,
                    linesDetected = 0,
                    removedNoiseRatio = 0f,
                    characterSegments = 0,
                    clarityBadge = "Tap refresh for clearer CAPTCHA"
                )
            )
        }
        return runCatching {
            val (rawPixels, w, h) = extractArgbPixels(source)
            val effectiveMode = if (mode == CaptchaCleanMode.ORIGINAL) CaptchaCleanMode.CLEAN else mode
            val cleaned = cleanPixels(rawPixels, w, h, effectiveMode)
            val report = buildQualityReport(rawPixels, w, h, cleaned)
            val outBmp = if (mode == CaptchaCleanMode.ORIGINAL) {
                source
            } else {
                renderScaledBitmap(cleaned, strong = mode == CaptchaCleanMode.STRONG)
            }
            EnhancedCaptchaBundle(bitmap = outBmp, report = report)
        }.getOrElse {
            EnhancedCaptchaBundle(
                bitmap = source,
                report = CaptchaQualityReport(
                    isCorruptedOrBlank = false,
                    isSevereClutter = false,
                    linesDetected = 0,
                    removedNoiseRatio = 0f,
                    characterSegments = 0,
                    clarityBadge = "AI Clean ready"
                )
            )
        }
    }

    /**
     * Evaluates raw CAPTCHA bitmap quality so network fetchers can automatically re-fetch once
     * if the server returns a blank, corrupted, or severely obscured CAPTCHA image.
     */
    fun assessBitmap(source: Bitmap?): CaptchaQualityReport {
        if (source == null || source.isRecycled || source.width < 16 || source.height < 14) {
            return CaptchaQualityReport(
                isCorruptedOrBlank = true,
                isSevereClutter = true,
                linesDetected = 0,
                removedNoiseRatio = 0f,
                characterSegments = 0,
                clarityBadge = "Corrupted CAPTCHA"
            )
        }
        return runCatching {
            val (rawPixels, w, h) = extractArgbPixels(source)
            assessPixels(rawPixels, w, h)
        }.getOrElse {
            CaptchaQualityReport(
                isCorruptedOrBlank = false,
                isSevereClutter = false,
                linesDetected = 0,
                removedNoiseRatio = 0f,
                characterSegments = 0,
                clarityBadge = "Live CAPTCHA"
            )
        }
    }

    fun assessPixels(srcPixels: IntArray, width: Int, height: Int): CaptchaQualityReport {
        val total = width * height
        if (width < 16 || height < 14 || srcPixels.size < total) {
            return CaptchaQualityReport(
                isCorruptedOrBlank = true,
                isSevereClutter = true,
                linesDetected = 0,
                removedNoiseRatio = 0f,
                characterSegments = 0,
                clarityBadge = "Invalid image"
            )
        }
        val cleaned = cleanPixels(srcPixels, width, height, CaptchaCleanMode.CLEAN)
        return buildQualityReport(srcPixels, width, height, cleaned)
    }

    /**
     * Segments the cleaned CAPTCHA into individual zoomed character tiles for the Magnifier
     * breakdown strip so users can inspect ambiguous letters (`v`/`u`, `9`/`g`, `l`/`1`, `k`/`x`)
     * one by one at large scale.
     */
    fun extractCharacterSlices(source: Bitmap, mode: CaptchaCleanMode): List<Bitmap> {
        if (source.width < 16 || source.height < 14) return emptyList()
        return runCatching {
            val (rawPixels, w, h) = extractArgbPixels(source)
            val effectiveMode = if (mode == CaptchaCleanMode.ORIGINAL) CaptchaCleanMode.CLEAN else mode
            val cleaned = cleanPixels(rawPixels, w, h, effectiveMode)
            val slices = segmentCharacterSlicesPixels(cleaned.pixels, cleaned.width, cleaned.height)
            slices.map { slice ->
                val bmp = Bitmap.createBitmap(slice.width, slice.height, Bitmap.Config.ARGB_8888)
                bmp.setPixels(slice.pixels, 0, slice.width, 0, 0, slice.width, slice.height)
                val targetH = 112
                val scale = (targetH.toFloat() / max(1, slice.height).toFloat()).coerceIn(1f, 4f)
                val outW = max(24, (slice.width * scale).roundToInt())
                val outH = max(24, (slice.height * scale).roundToInt())
                val scaled = Bitmap.createScaledBitmap(bmp, outW, outH, true)
                if (scaled !== bmp) bmp.recycle()
                applyCrispContrastCurve(scaled, strong = effectiveMode == CaptchaCleanMode.STRONG)
                scaled
            }
        }.getOrDefault(emptyList())
    }

    private fun extractArgbPixels(source: Bitmap): Triple<IntArray, Int, Int> {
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
        return Triple(rawPixels, w, h)
    }

    private fun renderScaledBitmap(cleaned: CleanedCaptchaPixels, strong: Boolean): Bitmap {
        val baseOut = Bitmap.createBitmap(cleaned.width, cleaned.height, Bitmap.Config.ARGB_8888)
        baseOut.setPixels(cleaned.pixels, 0, cleaned.width, 0, 0, cleaned.width, cleaned.height)

        val targetScale = when {
            cleaned.height < 78 -> 3
            cleaned.height < 135 -> 2
            else -> 1
        }
        return if (targetScale == 1) {
            baseOut
        } else {
            val upW = cleaned.width * targetScale
            val upH = cleaned.height * targetScale
            val scaled = Bitmap.createScaledBitmap(baseOut, upW, upH, true)
            baseOut.recycle()
            applyCrispContrastCurve(scaled, strong = strong)
            scaled
        }
    }

    private fun buildQualityReport(
        srcPixels: IntArray,
        width: Int,
        height: Int,
        cleaned: CleanedCaptchaPixels
    ): CaptchaQualityReport {
        val total = width * height
        var nonWhite = 0
        var lumMin = 255
        var lumMax = 0
        for (i in 0 until total) {
            val c = srcPixels[i]
            val a = (c ushr 24) and 0xFF
            val r0 = (c ushr 16) and 0xFF
            val g0 = (c ushr 8) and 0xFF
            val b0 = c and 0xFF
            val r = if (a >= 250) r0 else ((r0 * a + 255 * (255 - a)) / 255)
            val g = if (a >= 250) g0 else ((g0 * a + 255 * (255 - a)) / 255)
            val b = if (a >= 250) b0 else ((b0 * a + 255 * (255 - a)) / 255)
            val lum = (r * 77 + g * 150 + b * 29) ushr 8
            if (lum < lumMin) lumMin = lum
            if (lum > lumMax) lumMax = lum
            if (lum < 232) nonWhite++
        }
        val contrastRange = lumMax - lumMin
        val isBlank = nonWhite < 24 || contrastRange < 18

        // Count ink left in cleaned output
        var cleanedInk = 0
        for (p in cleaned.pixels) {
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            val lum = (r * 77 + g * 150 + b * 29) ushr 8
            if (lum < 210) cleanedInk++
        }
        val cleanedInkRatio = cleanedInk.toFloat() / max(1, cleaned.pixels.size).toFloat()
        val linesDetected = cleaned.strippedStraightLines +
            (if (cleaned.strippedWavyLines) 1 else 0) +
            (if (cleaned.dualToneLineSuppressed && cleaned.strippedStraightLines == 0) 1 else 0)

        val isSevereClutter = isBlank ||
            cleanedInk < 30 ||
            cleanedInkRatio > 0.62f ||
            (cleaned.removedNoiseRatio > 0.72f && cleaned.characterSegmentCount <= 1)

        val badge = when {
            isBlank -> "Image blank — tap Refresh"
            isSevereClutter -> "Heavy distortion — tap Refresh"
            cleaned.strippedStraightLines >= 2 -> "${cleaned.strippedStraightLines} crossing lines cleared"
            cleaned.strippedStraightLines == 1 -> "Crossing line cleared"
            cleaned.dualToneLineSuppressed -> "Overlay lines cleared"
            cleaned.strippedWavyLines -> "Wave noise cleared"
            else -> "AI Clean active"
        }

        return CaptchaQualityReport(
            isCorruptedOrBlank = isBlank,
            isSevereClutter = isSevereClutter,
            linesDetected = linesDetected,
            removedNoiseRatio = cleaned.removedNoiseRatio,
            characterSegments = cleaned.characterSegmentCount,
            clarityBadge = badge
        )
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

        // Stage 1: Alpha-composited luminance & RGB chroma relative to border background
        val lum = IntArray(total)
        val chroma = IntArray(total)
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
            chroma[i] = max(r, max(g, b)) - min(r, min(g, b))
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
        val threshold = max(18, (p90Dark * if (strong) 0.24f else 0.21f).toInt())

        val initialMask = BooleanArray(total) { dark[it] >= threshold }
        val initialInkCount = initialMask.count { it }
        if (initialInkCount < 16) {
            return CleanedCaptchaPixels(srcPixels.copyOf(), width, height, 0f)
        }

        val heightScale = (height / 64f).coerceIn(0.82f, 2.8f)
        val charH = estimateCharacterHeight(initialMask, width, height)
        val workingDark = dark.copyOf()
        val erasedAnyLine = BooleanArray(total)

        // Stage 2: Dual-tone & colored crossing-line separation.
        // Handles BOTH:
        // - Darker thin lines drawn over lighter thicker characters (eCourts Securimage `/ / /` over `kv9vfv`)
        // - Lighter thin lines drawn over darker characters
        // - Colored crossing lines drawn over neutral gray/dark characters
        val dualToneResult = suppressDistinctToneCrossingInk(
            mask = initialMask,
            lum = lum,
            dark = workingDark,
            chroma = chroma,
            width = width,
            height = height,
            bgLum = bgLum,
            threshold = threshold,
            maxLineThick = max(4, ((if (strong) 5.2f else 4.5f) * heightScale).toInt()),
            erasedOut = erasedAnyLine
        )
        var workingMask = dualToneResult.mask
        val dualToneSuppressed = dualToneResult.suppressed

        // Stage 3: Multi-angle Radon/Hough straight & slanted diagonal slash line remover.
        // Strips diagonal `/` `\`, angled, and straight horizontal crossing lines EVEN when the
        // lines share the exact same color as the characters, preserving intersections cleanly!
        val straightResult = stripStraightCrossingLines(
            mask = workingMask,
            lum = lum,
            dark = workingDark,
            width = width,
            height = height,
            charH = charH,
            heightScale = heightScale,
            strongMode = strong,
            erasedOut = erasedAnyLine
        )
        workingMask = straightResult.mask
        val strippedStraightLines = straightResult.linesRemoved

        // Stage 3b: Strip tiny 1-2px anti-aliased fringe left right along erased slash paths
        if (dualToneSuppressed || strippedStraightLines > 0) {
            workingMask = stripErasedLineHalos(
                mask = workingMask,
                erasedLineMask = erasedAnyLine,
                dark = workingDark,
                width = width,
                height = height,
                bodyDark = dualToneResult.bodyDark.coerceAtLeast(threshold + 14),
                strongMode = strong
            )
        }

        // Stage 4: Check for remaining horizontal / sinusoidal crossing waves & stray tails
        val hasWavyLines = detectCrossingLines(
            mask = workingMask,
            width = width,
            height = height,
            charH = charH,
            heightScale = heightScale
        )

        var strippedWavy = false
        val speckleMinArea = max(
            if (strong) 16 else 10,
            ((width * height) / if (strong) 820 else 1250)
        )

        if (hasWavyLines) {
            strippedWavy = true
            val afterLighterWave = suppressLighterCrossingInk(
                mask = workingMask,
                dark = workingDark,
                width = width,
                height = height,
                p90Dark = p90Dark,
                maxWaveThick = max(4, ((if (strong) 4.8f else 3.8f) * heightScale).toInt())
            )
            val (afterWaveStrip, erasedByWave) = stripWavyCrossingLinesAndTails(
                mask = afterLighterWave,
                width = width,
                height = height,
                charH = charH,
                heightScale = heightScale,
                strongMode = strong
            )
            for (i in 0 until total) {
                if (erasedByWave[i]) erasedAnyLine[i] = true
            }
            workingMask = afterWaveStrip
        }

        // Stage 5: Connected-component cleanup of severed diagonal stubs, dashes, and speckles
        val hadAnyCrossingArtifact = dualToneSuppressed || strippedStraightLines > 0 || strippedWavy
        val finalMask: BooleanArray = if (!hadAnyCrossingArtifact) {
            val dustMaxArea = max(4, min(9, (width * height) / 3200))
            val dustCleaned = pruneTinyDustOnly(
                mask = workingMask,
                width = width,
                height = height,
                maxDustArea = dustMaxArea
            )
            if (dustCleaned.count { it } >= (initialInkCount * 0.70f).toInt()) dustCleaned else workingMask
        } else {
            val afterComponents = pruneNoiseComponents(
                mask = workingMask,
                width = width,
                height = height,
                charH = charH,
                minSpeckleArea = speckleMinArea,
                maxLineAvgThickness = (if (strong) 3.4f else 2.7f) * heightScale,
                preserveDotsAboveText = true
            )

            // Trim lingering 1-2px residual spurs ONLY adjacent to erased line/wave junctions
            val afterSpurs = trimResidualWaveSpurs(
                mask = afterComponents,
                erasedWaveMask = erasedAnyLine,
                width = width,
                height = height,
                aggressive = strong
            )

            val postCleaned = pruneNoiseComponents(
                mask = afterSpurs,
                width = width,
                height = height,
                charH = charH,
                minSpeckleArea = max(7, (speckleMinArea * 0.72f).toInt()),
                maxLineAvgThickness = (if (strong) 2.8f else 2.2f) * heightScale,
                preserveDotsAboveText = true
            )

            // Heal tiny 1-2px notches right where an erased crossing line intersected a character
            val healed = healErasedLineCrossings(
                mask = postCleaned,
                erasedLineMask = erasedAnyLine,
                dark = workingDark,
                width = width,
                height = height,
                fillDark = dualToneResult.bodyDark.coerceAtLeast(threshold + 24)
            )

            // Safety guard: never wipe out an ultra-thin CAPTCHA font
            val healedInkCount = healed.count { it }
            when {
                healedInkCount >= (initialInkCount * 0.22f).toInt() && healedInkCount >= 24 -> healed
                else -> {
                    val compInk = afterComponents.count { it }
                    when {
                        compInk >= (initialInkCount * 0.26f).toInt() && compInk >= 24 -> afterComponents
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

        // Recompute effective p90Dark on remaining character pixels so lighter letters render BOLD & CRISP!
        val effectiveP90Dark = computeMaskP90Dark(finalMask, workingDark, p90Dark)

        // Stage 6: Crisp formatted layout — auto-crop, separate clean inter-character segments,
        // apply distinct breathing space & contrast for AI Clean vs Ultra modes
        return renderFormattedCaptcha(
            finalMask = finalMask,
            dark = workingDark,
            width = width,
            height = height,
            threshold = threshold,
            p90Dark = effectiveP90Dark,
            initialInkCount = initialInkCount,
            charH = charH,
            strongMode = strong,
            hadCrossingLines = hadAnyCrossingArtifact,
            strippedStraightLines = strippedStraightLines,
            strippedWavyLines = strippedWavy,
            dualToneLineSuppressed = dualToneSuppressed
        )
    }

    private data class DualToneResult(
        val mask: BooleanArray,
        val suppressed: Boolean,
        val bodyDark: Int
    )

    /**
     * Detects when crossing lines are drawn in a distinct ink tone from the characters:
     * 1. Colored crossing lines over neutral gray/black letters (or vice versa)
     * 2. Bimodal luminance split where a thinner minority ink peak overlays thicker character ink
     *    — including DARKER slashes over LIGHTER gray letters (exact eCourts Securimage pattern!).
     *
     * Pixels where the line crosses directly through a character (character ink present on BOTH
     * opposite sides perpendicular to the crossing) are preserved & recolored to the character tone
     * so letters remain 100% solid and unbroken.
     */
    private fun suppressDistinctToneCrossingInk(
        mask: BooleanArray,
        lum: IntArray,
        dark: IntArray,
        chroma: IntArray,
        width: Int,
        height: Int,
        bgLum: Int,
        threshold: Int,
        maxLineThick: Int,
        erasedOut: BooleanArray
    ): DualToneResult {
        val total = width * height
        val inkCount = mask.count { it }
        if (inkCount < 60) {
            return DualToneResult(mask, false, 110)
        }

        // Compute median dark value of all ink pixels as fallback bodyDark
        val lumHist = IntArray(256)
        var highChromaCount = 0
        var lowChromaCount = 0
        for (i in 0 until total) {
            if (!mask[i]) continue
            lumHist[lum[i].coerceIn(0, 255)]++
            if (chroma[i] >= 46) highChromaCount++
            if (chroma[i] <= 22) lowChromaCount++
        }

        val maxInkLum = (bgLum - threshold).coerceIn(40, 240)
        var lineInkCandidate: BooleanArray? = null
        var bodyDarkEstimate = (bgLum - 110).coerceIn(50, 200)

        // Sub-case A: Colored lines over grayscale text (or grayscale lines over colored text)
        if (highChromaCount >= (inkCount * 0.06f).toInt() &&
            lowChromaCount >= (inkCount * 0.25f).toInt()
        ) {
            val highMask = BooleanArray(total) { mask[it] && chroma[it] >= 40 }
            val lowMask = BooleanArray(total) { mask[it] && chroma[it] < 40 }
            val highThin = estimateMedianMinThickness(highMask, width, height, maxLineThick + 6)
            val lowThin = estimateMedianMinThickness(lowMask, width, height, maxLineThick + 6)
            if (highThin <= maxLineThick && highThin + 1.2f < lowThin) {
                lineInkCandidate = highMask
                bodyDarkEstimate = computeMaskMedianDark(lowMask, dark, bodyDarkEstimate)
            } else if (lowThin <= maxLineThick && lowThin + 1.2f < highThin && lowChromaCount < highChromaCount) {
                lineInkCandidate = lowMask
                bodyDarkEstimate = computeMaskMedianDark(highMask, dark, bodyDarkEstimate)
            }
        }

        // Sub-case B: Bimodal luminance split (e.g. dark slashes lum 100-120 vs lighter letters lum 160-180)
        if (lineInkCandidate == null) {
            val smooth = FloatArray(256)
            for (l in 0..maxInkLum) {
                var sum = 0f
                var cnt = 0
                for (k in max(0, l - 3)..min(maxInkLum, l + 3)) {
                    sum += lumHist[k]
                    cnt++
                }
                smooth[l] = sum / max(1, cnt)
            }

            // Find primary peak
            var peak1 = 0
            var peak1Val = 0f
            for (l in 0..maxInkLum) {
                if (smooth[l] > peak1Val) {
                    peak1Val = smooth[l]
                    peak1 = l
                }
            }

            // Find strongest secondary peak at least 26 luminance units away with a valley between them
            var bestPeak2 = -1
            var bestPeak2Val = 0f
            var bestValley = -1
            for (l in 0..maxInkLum) {
                if (abs(l - peak1) < 26) continue
                val v = smooth[l]
                if (v < peak1Val * 0.08f) continue
                // Local maximum check
                val leftV = if (l > 0) smooth[l - 1] else 0f
                val rightV = if (l < maxInkLum) smooth[l + 1] else 0f
                if (v < leftV || v < rightV) continue

                val lo = min(peak1, l)
                val hi = max(peak1, l)
                var minValleyVal = Float.MAX_VALUE
                var minValleyPos = (lo + hi) / 2
                for (m in (lo + 4)..(hi - 4)) {
                    if (smooth[m] < minValleyVal) {
                        minValleyVal = smooth[m]
                        minValleyPos = m
                    }
                }
                val smallerPeak = min(peak1Val, v)
                if (minValleyVal <= smallerPeak * 0.62f && v > bestPeak2Val) {
                    bestPeak2Val = v
                    bestPeak2 = l
                    bestValley = minValleyPos
                }
            }

            if (bestPeak2 != -1 && bestValley != -1) {
                val p2IsDarker = bestPeak2 < peak1
                val secondaryMask = BooleanArray(total) { i ->
                    if (!mask[i]) false
                    else if (p2IsDarker) lum[i] <= bestValley else lum[i] >= bestValley
                }
                val primaryMask = BooleanArray(total) { i ->
                    mask[i] && !secondaryMask[i]
                }
                val secCount = secondaryMask.count { it }
                val priCount = primaryMask.count { it }
                if (secCount >= max(24, (inkCount * 0.05f).toInt()) &&
                    priCount >= max(40, (inkCount * 0.35f).toInt()) &&
                    secCount <= (priCount * 0.72f).toInt()
                ) {
                    val secThick = estimateMedianMinThickness(secondaryMask, width, height, maxLineThick + 6)
                    val priThick = estimateMedianMinThickness(primaryMask, width, height, maxLineThick + 6)
                    // Confirm the minority luminance cluster is genuinely thinner than the character body!
                    if (secThick <= maxLineThick + 0.8f && secThick < priThick * 0.86f) {
                        lineInkCandidate = secondaryMask
                        bodyDarkEstimate = computeMaskMedianDark(primaryMask, dark, bodyDarkEstimate)
                    }
                }
            }
        }

        val lineMask = lineInkCandidate ?: return DualToneResult(
            mask = mask,
            suppressed = false,
            bodyDark = computeMaskMedianDark(mask, dark, bodyDarkEstimate)
        )

        val bodyMask = BooleanArray(total) { mask[it] && !lineMask[it] }
        val out = mask.copyOf()
        val bridgeRadius = (maxLineThick / 2 + 2).coerceIn(3, 6)
        var erasedCount = 0

        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val idx = row + x
                if (!lineMask[idx]) continue

                // Check if this line pixel sits directly inside a character-body stroke
                // (continuous through lineMask into bodyMask on opposite sides — NEVER jumping white gaps!)
                if (bridgesBodyAcrossCrossing(bodyMask, lineMask, width, height, x, y, bridgeRadius)) {
                    // Preserve the letter pixel and normalize its darkness to match the character body!
                    out[idx] = true
                    dark[idx] = bodyDarkEstimate
                } else {
                    out[idx] = false
                    erasedOut[idx] = true
                    erasedCount++
                }
            }
        }

        // Clean 1-2px anti-aliased gradient pixels sitting between the erased line and background
        // (pixels NOT belonging to a solid character body that directly touch erased line pixels)
        if (erasedCount > 0) {
            val secondPassErase = BooleanArray(total)
            for (y in 0 until height) {
                val row = y * width
                for (x in 0 until width) {
                    val idx = row + x
                    if (!out[idx] || !bodyMask[idx]) continue
                    if (dark[idx] >= (bodyDarkEstimate * 0.78f).toInt()) continue
                    if (!touchesTrue(erasedOut, width, height, x, y, 2)) continue
                    val minRun = minFourDirRun(out, width, height, x, y, 6)
                    if (minRun <= 2 && !bridgesBodyAcrossCrossing(bodyMask, out, width, height, x, y, 3)) {
                        secondPassErase[idx] = true
                    }
                }
            }
            for (i in 0 until total) {
                if (secondPassErase[i]) {
                    out[i] = false
                    erasedOut[i] = true
                }
            }
        }

        val kept = out.count { it }
        return if (erasedCount >= 18 && kept >= (inkCount * 0.30f).toInt()) {
            DualToneResult(mask = out, suppressed = true, bodyDark = bodyDarkEstimate)
        } else {
            DualToneResult(mask = mask, suppressed = false, bodyDark = bodyDarkEstimate)
        }
    }

    private data class StraightLineStripResult(
        val mask: BooleanArray,
        val linesRemoved: Int
    )

    /**
     * Multi-angle Radon/Hough straight & slanted diagonal crossing line remover.
     * Detects random straight/diagonal strikethrough slashes (`/`, `\`, `-`) across angles
     * `-74°..+74°` (protecting vertical letter stems near `±90°`), erases open segments, and
     * preserves character strokes wherever a slash crosses through a glyph.
     */
    private fun stripStraightCrossingLines(
        mask: BooleanArray,
        lum: IntArray,
        dark: IntArray,
        width: Int,
        height: Int,
        charH: Int,
        heightScale: Float,
        strongMode: Boolean,
        erasedOut: BooleanArray
    ): StraightLineStripResult {
        val total = width * height
        val inkCount = mask.count { it }
        if (inkCount < 32) return StraightLineStripResult(mask, 0)

        val maxSlashThick = if (strongMode) {
            max(4, (3.6f * heightScale).toInt().coerceAtMost(7))
        } else {
            max(4, (3.2f * heightScale).toInt().coerceAtMost(6))
        }
        val minLineLen = max(24, (charH * if (strongMode) 0.88f else 0.92f).toInt())
        val longLineOverrideLen = max(34, (charH * 1.15f).toInt())

        // Collect all foreground coordinates once for fast Radon accumulation
        val inkXs = IntArray(inkCount)
        val inkYs = IntArray(inkCount)
        var k = 0
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                if (mask[row + x]) {
                    inkXs[k] = x
                    inkYs[k] = y
                    k++
                }
            }
        }

        // Estimate dense vertical text band (top..bottom where thick letter ink sits)
        val rowCounts = IntArray(height)
        for (i in 0 until k) rowCounts[inkYs[i]]++
        val maxRowCount = rowCounts.maxOrNull() ?: 1
        var textTopY = 0
        while (textTopY < height - 1 && rowCounts[textTopY] < (maxRowCount * 0.28f).toInt()) textTopY++
        var textBotY = height - 1
        while (textBotY > textTopY && rowCounts[textBotY] < (maxRowCount * 0.28f).toInt()) textBotY--

        val maxDiag = (kotlin.math.hypot(width.toDouble(), height.toDouble()).toInt() + 4)
        val rhoOffset = maxDiag
        val accSize = maxDiag * 2 + 2
        val accumulator = IntArray(accSize)

        val candidates = mutableListOf<DetectedStraightLine>()

        for (aIdx in SCAN_ANGLES_DEG.indices) {
            val dx = SCAN_COS[aIdx]
            val dy = SCAN_SIN[aIdx]
            val nx = -dy
            val ny = dx

            accumulator.fill(0)
            for (i in 0 until k) {
                val rho = (inkXs[i] * nx + inkYs[i] * ny).roundToInt() + rhoOffset
                if (rho in 0 until accSize) {
                    accumulator[rho]++
                }
            }

            // Pick top local peaks in rho for this angle
            val minAccThreshold = max(18, (minLineLen * 0.78f).toInt())
            for (rBin in 2 until accSize - 2) {
                val votes = accumulator[rBin]
                if (votes < minAccThreshold) continue
                if (votes < accumulator[rBin - 1] || votes < accumulator[rBin + 1]) continue

                val rhoVal = (rBin - rhoOffset).toFloat()
                // Scan along the exact line `p(t) = rho * n + t * d`
                val tMin = -maxDiag
                val tMax = maxDiag

                var runStart = Int.MIN_VALUE
                var runEnd = Int.MIN_VALUE
                var gap = 0
                var bestStart = 0
                var bestEnd = -1
                var bestLen = 0

                for (t in tMin..tMax) {
                    val fx = rhoVal * nx + t * dx
                    val fy = rhoVal * ny + t * dy
                    val ix = fx.roundToInt()
                    val iy = fy.roundToInt()
                    if (ix !in 0 until width || iy !in 0 until height) {
                        if (runStart != Int.MIN_VALUE) {
                            val len = runEnd - runStart + 1
                            if (len > bestLen) {
                                bestLen = len
                                bestStart = runStart
                                bestEnd = runEnd
                            }
                            runStart = Int.MIN_VALUE
                        }
                        continue
                    }

                    // Check pixel or immediate ±1px normal neighbor (handles sub-pixel rasterization)
                    var hit = mask[iy * width + ix]
                    if (!hit) {
                        val ix1 = (fx + nx).roundToInt()
                        val iy1 = (fy + ny).roundToInt()
                        if (ix1 in 0 until width && iy1 in 0 until height && mask[iy1 * width + ix1]) {
                            hit = true
                        }
                    }
                    if (!hit) {
                        val ix2 = (fx - nx).roundToInt()
                        val iy2 = (fy - ny).roundToInt()
                        if (ix2 in 0 until width && iy2 in 0 until height && mask[iy2 * width + ix2]) {
                            hit = true
                        }
                    }

                    if (hit) {
                        if (runStart == Int.MIN_VALUE) runStart = t
                        runEnd = t
                        gap = 0
                    } else if (runStart != Int.MIN_VALUE) {
                        gap++
                        if (gap > 2) {
                            val len = runEnd - runStart + 1
                            if (len > bestLen) {
                                bestLen = len
                                bestStart = runStart
                                bestEnd = runEnd
                            }
                            runStart = Int.MIN_VALUE
                            gap = 0
                        }
                    }
                }
                if (runStart != Int.MIN_VALUE) {
                    val len = runEnd - runStart + 1
                    if (len > bestLen) {
                        bestLen = len
                        bestStart = runStart
                        bestEnd = runEnd
                    }
                }

                if (bestLen < minLineLen) continue

                // Verify thin perpendicular cross-section along open parts of the line!
                var thinSamples = 0
                var protrudingSamples = 0
                var lumSum = 0
                var lumCnt = 0
                val probeMax = maxSlashThick + 6

                for (t in bestStart..bestEnd) {
                    val fx = rhoVal * nx + t * dx
                    val fy = rhoVal * ny + t * dy
                    val ix = fx.roundToInt()
                    val iy = fy.roundToInt()
                    if (ix !in 0 until width || iy !in 0 until height) continue

                    val perpW = measureFloatNormalRun(mask, width, height, fx, fy, nx, ny, probeMax)
                    if (perpW in 1..maxSlashThick) {
                        thinSamples++
                        if (mask[iy * width + ix]) {
                            lumSum += lum[iy * width + ix]
                            lumCnt++
                        }
                        if (iy < textTopY + 3 || iy > textBotY - 3) {
                            protrudingSamples++
                        }
                    }
                }

                val thinRatio = thinSamples.toFloat() / max(1, bestLen).toFloat()
                val minThinRatio = if (strongMode) 0.30f else 0.35f
                val qualifies = thinRatio >= minThinRatio &&
                    (bestLen >= longLineOverrideLen || protrudingSamples >= max(5, (charH * 0.14f).toInt()))

                if (qualifies) {
                    val avgLineLum = if (lumCnt > 0) lumSum / lumCnt else 100
                    val score = (bestLen * 2) + (thinSamples * 3) + (protrudingSamples * 4)
                    candidates.add(
                        DetectedStraightLine(
                            angleRad = (SCAN_ANGLES_DEG[aIdx] * PI / 180.0).toFloat(),
                            dx = dx,
                            dy = dy,
                            nx = nx,
                            ny = ny,
                            rho = rhoVal,
                            tStart = bestStart,
                            tEnd = bestEnd,
                            runLen = bestLen,
                            lineLum = avgLineLum,
                            score = score
                        )
                    )
                }
            }
        }

        if (candidates.isEmpty()) {
            return StraightLineStripResult(mask, 0)
        }

        // Non-maximum suppression: select up to 8 distinct crossing lines
        candidates.sortByDescending { it.score }
        val selected = mutableListOf<DetectedStraightLine>()
        val angleMergeRad = (8.0 * PI / 180.0).toFloat()
        val rhoMergePx = max(6f, maxSlashThick * 1.4f)

        for (cand in candidates) {
            val duplicate = selected.any { existing ->
                abs(existing.angleRad - cand.angleRad) <= angleMergeRad &&
                    abs(existing.rho - cand.rho) <= rhoMergePx
            }
            if (!duplicate) {
                selected.add(cand)
                if (selected.size >= 8) break
            }
        }

        if (selected.isEmpty()) {
            return StraightLineStripResult(mask, 0)
        }

        val out = mask.copyOf()
        val halfBand = (maxSlashThick / 2) + 1
        var linesActuallyErased = 0

        for (line in selected) {
            var lineErasedPixels = 0
            for (t in line.tStart..line.tEnd) {
                val fx = line.rho * line.nx + t * line.dx
                val fy = line.rho * line.ny + t * line.dy
                val perpW = measureFloatNormalRun(mask, width, height, fx, fy, line.nx, line.ny, maxSlashThick + 6)
                if (perpW == 0) continue

                // Check for solid letter ink OUTSIDE the thin line band on BOTH normal sides
                var hasPosSideInk = false
                var hasNegSideInk = false
                for (p in (halfBand + 1)..(halfBand + 3)) {
                    val px = (fx + p * line.nx).roundToInt()
                    val py = (fy + p * line.ny).roundToInt()
                    if (px in 0 until width && py in 0 until height && mask[py * width + px]) {
                        hasPosSideInk = true
                        break
                    }
                }
                for (p in (halfBand + 1)..(halfBand + 3)) {
                    val px = (fx - p * line.nx).roundToInt()
                    val py = (fy - p * line.ny).roundToInt()
                    if (px in 0 until width && py in 0 until height && mask[py * width + px]) {
                        hasNegSideInk = true
                        break
                    }
                }

                // If character strokes support BOTH perpendicular sides, this is a true crossing
                // intersection — keep the letter stroke 100% intact!
                if (hasPosSideInk && hasNegSideInk) {
                    continue
                }

                // Open slash segment (or grazing outer edge): erase the thin line band
                if (perpW <= maxSlashThick + 2 || (!hasPosSideInk && !hasNegSideInk)) {
                    for (p in -halfBand..halfBand) {
                        val px = (fx + p * line.nx).roundToInt()
                        val py = (fy + p * line.ny).roundToInt()
                        if (px in 0 until width && py in 0 until height) {
                            val idx = py * width + px
                            if (out[idx]) {
                                out[idx] = false
                                erasedOut[idx] = true
                                lineErasedPixels++
                            }
                        }
                    }
                }
            }
            if (lineErasedPixels >= 10) {
                linesActuallyErased++
            }
        }

        val remainingInk = out.count { it }
        return if (remainingInk >= (inkCount * 0.25f).toInt() && linesActuallyErased > 0) {
            StraightLineStripResult(mask = out, linesRemoved = linesActuallyErased)
        } else {
            StraightLineStripResult(mask = mask, linesRemoved = 0)
        }
    }

    /**
     * Removes faint 1-2px anti-aliased halo pixels left directly bordering erased crossing lines.
     */
    private fun stripErasedLineHalos(
        mask: BooleanArray,
        erasedLineMask: BooleanArray,
        dark: IntArray,
        width: Int,
        height: Int,
        bodyDark: Int,
        strongMode: Boolean
    ): BooleanArray {
        val total = width * height
        val out = mask.copyOf()
        val haloCeiling = (bodyDark * if (strongMode) 0.72f else 0.58f).toInt()
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val idx = row + x
                if (!mask[idx]) continue
                if (dark[idx] > haloCeiling) continue
                if (!touchesTrue(erasedLineMask, width, height, x, y, 2)) continue
                val minRun = minFourDirRun(mask, width, height, x, y, 5)
                if (minRun <= 2) {
                    out[idx] = false
                }
            }
        }
        return out
    }

    /**
     * Heals tiny 1-2px micro-notches right where an erased crossing line intersected a character
     * stroke, ONLY when solid character ink sits on opposite sides across the erased pixel.
     */
    private fun healErasedLineCrossings(
        mask: BooleanArray,
        erasedLineMask: BooleanArray,
        dark: IntArray,
        width: Int,
        height: Int,
        fillDark: Int
    ): BooleanArray {
        val out = mask.copyOf()
        for (y in 2 until height - 2) {
            val row = y * width
            for (x in 2 until width - 2) {
                val idx = row + x
                if (mask[idx] || !erasedLineMask[idx]) continue
                if (bridgesBodyAcrossCrossing(mask, erasedLineMask, width, height, x, y, 2)) {
                    out[idx] = true
                    if (dark[idx] < fillDark) {
                        dark[idx] = fillDark
                    }
                }
            }
        }
        return out
    }

    /**
     * Returns true ONLY when pixel (x, y) sits inside a continuous crossing band ([crossingMask])
     * that directly touches [bodyMask] on BOTH opposite sides along an axis WITHOUT stepping over
     * any white background pixel. Prevents preserving diagonal slashes across narrow gaps between
     * adjacent letters (e.g. `v` and `f`) while 100% preserving every true letter intersection.
     */
    private fun bridgesBodyAcrossCrossing(
        bodyMask: BooleanArray,
        crossingMask: BooleanArray,
        width: Int,
        height: Int,
        x: Int,
        y: Int,
        maxRadius: Int
    ): Boolean {
        val dirs = arrayOf(
            intArrayOf(0, 1),
            intArrayOf(1, 0),
            intArrayOf(1, 1),
            intArrayOf(1, -1)
        )
        for (dir in dirs) {
            val dx = dir[0]
            val dy = dir[1]
            var posDist = -1
            for (step in 1..maxRadius) {
                val nx = x + dx * step
                val ny = y + dy * step
                if (nx !in 0 until width || ny !in 0 until height) break
                val nIdx = ny * width + nx
                if (bodyMask[nIdx]) {
                    posDist = step
                    break
                }
                if (!crossingMask[nIdx]) break // Hit white background — not a true intersection!
            }
            if (posDist == -1) continue
            var negDist = -1
            for (step in 1..maxRadius) {
                val nx = x - dx * step
                val ny = y - dy * step
                if (nx !in 0 until width || ny !in 0 until height) break
                val nIdx = ny * width + nx
                if (bodyMask[nIdx]) {
                    negDist = step
                    break
                }
                if (!crossingMask[nIdx]) break // Hit white background — not a true intersection!
            }
            if (negDist != -1 && (posDist + negDist) <= maxRadius + 2) {
                return true
            }
        }
        return false
    }

    private fun touchesTrue(
        mask: BooleanArray,
        width: Int,
        height: Int,
        x: Int,
        y: Int,
        radius: Int
    ): Boolean {
        val y0 = max(0, y - radius)
        val y1 = min(height - 1, y + radius)
        val x0 = max(0, x - radius)
        val x1 = min(width - 1, x + radius)
        for (ny in y0..y1) {
            val row = ny * width
            for (nx in x0..x1) {
                if (mask[row + nx]) return true
            }
        }
        return false
    }

    private fun measureFloatNormalRun(
        mask: BooleanArray,
        width: Int,
        height: Int,
        fx: Float,
        fy: Float,
        nx: Float,
        ny: Float,
        maxCap: Int
    ): Int {
        val cx = fx.roundToInt()
        val cy = fy.roundToInt()
        if (cx !in 0 until width || cy !in 0 until height) return 0
        var count = if (mask[cy * width + cx]) 1 else 0
        var step = 1
        while (count < maxCap && step <= maxCap) {
            val px = (fx + step * nx).roundToInt()
            val py = (fy + step * ny).roundToInt()
            if (px !in 0 until width || py !in 0 until height || !mask[py * width + px]) break
            count++
            step++
        }
        step = 1
        while (count < maxCap && step <= maxCap) {
            val px = (fx - step * nx).roundToInt()
            val py = (fy - step * ny).roundToInt()
            if (px !in 0 until width || py !in 0 until height || !mask[py * width + px]) break
            count++
            step++
        }
        return count
    }

    private fun minFourDirRun(
        mask: BooleanArray,
        width: Int,
        height: Int,
        x: Int,
        y: Int,
        cap: Int
    ): Int {
        val h = measureRun(mask, width, height, x, y, 1, 0, cap)
        val v = measureRun(mask, width, height, x, y, 0, 1, cap)
        val d1 = measureRun(mask, width, height, x, y, 1, 1, cap)
        val d2 = measureRun(mask, width, height, x, y, 1, -1, cap)
        return min(min(h, v), min(d1, d2))
    }

    private fun estimateMedianMinThickness(
        mask: BooleanArray,
        width: Int,
        height: Int,
        cap: Int
    ): Float {
        val samples = IntArray(400)
        var count = 0
        val stride = max(1, (width * height) / 2500)
        var idx = 0
        val total = width * height
        while (idx < total && count < samples.size) {
            if (mask[idx]) {
                val x = idx % width
                val y = idx / width
                samples[count++] = minFourDirRun(mask, width, height, x, y, cap)
            }
            idx += stride
        }
        if (count == 0) return cap.toFloat()
        samples.sort(0, count)
        return samples[count / 2].toFloat()
    }

    private fun computeMaskMedianDark(mask: BooleanArray, dark: IntArray, fallback: Int): Int {
        val hist = IntArray(256)
        var count = 0
        for (i in mask.indices) {
            if (mask[i]) {
                hist[dark[i].coerceIn(0, 255)]++
                count++
            }
        }
        if (count == 0) return fallback
        val half = count / 2
        var acc = 0
        for (d in 0..255) {
            acc += hist[d]
            if (acc >= half) return d
        }
        return fallback
    }

    private fun computeMaskP90Dark(mask: BooleanArray, dark: IntArray, fallback: Int): Int {
        val hist = IntArray(256)
        var count = 0
        for (i in mask.indices) {
            if (mask[i]) {
                hist[dark[i].coerceIn(0, 255)]++
                count++
            }
        }
        if (count == 0) return fallback
        val target = (count * 90) / 100
        var acc = 0
        for (d in 0..255) {
            acc += hist[d]
            if (acc >= target) return max(36, d)
        }
        return fallback
    }

    /**
     * Distinguishes CAPTCHAs that still contain horizontal/sinusoidal crossing waves/dashes
     * (e.g. `~69ia79--`) from clean, line-free CAPTCHAs (e.g. `9krrp8`).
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

            var x = safeLeft
            while (x <= safeRight) {
                if (colSpan[x] in 1..maxBridgeSpan) {
                    val runStart = x
                    while (x <= safeRight && colSpan[x] in 1..maxBridgeSpan) x++
                    val runEnd = x - 1
                    val leftConnected = runStart > 0 && colSpan[runStart - 1] > maxBridgeSpan
                    val rightConnected = runEnd + 1 < width && colSpan[runEnd + 1] > maxBridgeSpan
                    if (leftConnected && rightConnected) {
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
            val diagLen = kotlin.math.hypot(bw.toDouble(), bh.toDouble()).toFloat().coerceAtLeast(1f)
            val avgDiagThickness = cSize.toFloat() / diagLen
            val bboxFill = cSize.toFloat() / max(1, bw * bh).toFloat()

            val isTinyDot = cSize < minSpeckleArea
            val isTittleOfIorJ = preserveDotsAboveText &&
                bw <= 10 && bh <= 10 &&
                cSize >= 4 &&
                hasVerticalStemDirectlyBelow(mask, width, height, minX, maxX, maxY)

            // Standalone crossing line, severed flat dash (-), squiggle (~), or severed diagonal slash stub
            val isStandaloneHorizontalLine = bw >= max(11, width / 11) &&
                avgVertThickness <= maxLineAvgThickness &&
                (bboxFill < 0.42f || bh <= max(6, (charH * 0.28f).toInt()))
            val isSeveredFlatStub = bh <= max(6, (charH * 0.24f).toInt()) &&
                bw >= (bh * 1.35f).toInt() &&
                !isTittleOfIorJ
            val isStandaloneVerticalLine = bh >= max(16, height / 3) &&
                avgHorizThickness <= (maxLineAvgThickness * 0.70f) &&
                bboxFill < 0.22f
            val isSeveredDiagonalStub = bw >= 8 && bh >= 8 &&
                bh < (charH * 0.62f).toInt() &&
                avgDiagThickness <= (maxLineAvgThickness * 0.95f) &&
                bboxFill < 0.30f &&
                !isTittleOfIorJ

            val shouldDrop = ((isTinyDot || isSeveredFlatStub || isSeveredDiagonalStub) && !isTittleOfIorJ) ||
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
        val searchYEnd = min(height - 1, maxY + 14)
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

    private fun trimResidualWaveSpurs(
        mask: BooleanArray,
        erasedWaveMask: BooleanArray,
        width: Int,
        height: Int,
        aggressive: Boolean
    ): BooleanArray {
        val out = mask.copyOf()
        val radius = if (aggressive) 3 else 2
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val idx = row + x
                if (!mask[idx]) continue
                if (!touchesTrue(erasedWaveMask, width, height, x, y, radius)) continue

                val minRun = minFourDirRun(mask, width, height, x, y, 6)
                val maxSpurRun = if (aggressive) 2 else 1
                if (minRun <= maxSpurRun) {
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
                    if (n5 <= if (aggressive) 11 else 8) {
                        out[idx] = false
                    }
                }
            }
        }
        return out
    }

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
        hadCrossingLines: Boolean,
        strippedStraightLines: Int,
        strippedWavyLines: Boolean,
        dualToneLineSuppressed: Boolean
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
            return CleanedCaptchaPixels(
                pixels = IntArray(width * height) { PIXEL_WHITE },
                width = width,
                height = height,
                removedNoiseRatio = 0f,
                strippedStraightLines = strippedStraightLines,
                strippedWavyLines = strippedWavyLines,
                dualToneLineSuppressed = dualToneLineSuppressed,
                characterSegmentCount = 0
            )
        }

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

        val extraCharGap = if (segments.size in 2..10) {
            if (strongMode) {
                max(6, (charH * 0.24f).toInt().coerceAtMost(12))
            } else {
                max(4, (charH * 0.14f).toInt().coerceAtMost(7))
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

        val outPixels = IntArray(outW * outH) { PIXEL_WHITE }

        val guideY = min(outH - 3, padY + textH + max(2, padY / 3))
        val guideColor = packRgb(GUIDE_R, GUIDE_G, GUIDE_B)
        for (gx in max(6, padX - 6) until min(outW - 6, outW - padX + 6)) {
            if ((gx / 2) % 2 == 0) {
                outPixels[guideY * outW + gx] = guideColor
            }
        }

        val maxDarkNorm = max(threshold + 16, p90Dark).toFloat()
        val floorDark = (threshold * if (strongMode) 0.35f else 0.46f)

        fun copyColumn(srcX: Int, dstX: Int) {
            for (y in minY..maxY) {
                val dstY = (y - minY) + padY
                val dstIdx = dstY * outW + dstX
                val srcIdx = y * width + srcX
                if (finalMask[srcIdx]) {
                    val norm = ((dark[srcIdx] - floorDark) / max(1f, maxDarkNorm - floorDark)).coerceIn(0f, 1f)
                    val inkAlpha = if (strongMode) {
                        (0.84f + 0.16f * norm).coerceIn(0.84f, 1.0f)
                    } else if (!hadCrossingLines) {
                        (0.50f + 0.50f * norm).coerceIn(0.50f, 1.0f)
                    } else {
                        (0.78f + 0.22f * norm).coerceIn(0.78f, 1.0f)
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
            removedNoiseRatio = removedRatio,
            strippedStraightLines = strippedStraightLines,
            strippedWavyLines = strippedWavyLines,
            dualToneLineSuppressed = dualToneLineSuppressed,
            characterSegmentCount = segments.size
        )
    }

    internal data class CharSlicePixels(
        val pixels: IntArray,
        val width: Int,
        val height: Int
    )

    internal fun segmentCharacterSlicesPixels(
        cleanedPixels: IntArray,
        width: Int,
        height: Int
    ): List<CharSlicePixels> {
        if (width < 12 || height < 12) return emptyList()
        // Exclude bottom dotted guide line by checking ink luminance < 195
        val colCounts = IntArray(width)
        var inkMinY = height
        var inkMaxY = -1
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                val c = cleanedPixels[row + x]
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val lum = (r * 77 + g * 150 + b * 29) ushr 8
                if (lum < 195) {
                    colCounts[x]++
                    if (y < inkMinY) inkMinY = y
                    if (y > inkMaxY) inkMaxY = y
                }
            }
        }
        if (inkMaxY <= inkMinY) return emptyList()

        val rawRanges = mutableListOf<IntRange>()
        var s = -1
        for (x in 0 until width) {
            if (colCounts[x] > 0) {
                if (s == -1) s = x
            } else if (s != -1) {
                if (x - s >= 3) rawRanges.add(s until x)
                s = -1
            }
        }
        if (s != -1 && width - s >= 3) rawRanges.add(s until width)
        if (rawRanges.isEmpty()) return emptyList()

        // Split wide touching-character clusters at their deepest interior vertical valley
        val textH = (inkMaxY - inkMinY + 1).coerceAtLeast(12)
        val splitRanges = mutableListOf<IntRange>()
        for (range in rawRanges) {
            splitWideRangeRecursively(range, colCounts, textH, splitRanges, depth = 0)
        }

        val capped = splitRanges.take(10)
        val pad = max(4, textH / 6)
        return capped.map { range ->
            val rw = range.last - range.first + 1
            val rh = textH
            val outW = rw + pad * 2
            val outH = rh + pad * 2
            val buf = IntArray(outW * outH) { PIXEL_WHITE }
            for (y in inkMinY..inkMaxY) {
                val dstY = (y - inkMinY) + pad
                for (x in range) {
                    val dstX = (x - range.first) + pad
                    buf[dstY * outW + dstX] = cleanedPixels[y * width + x]
                }
            }
            CharSlicePixels(buf, outW, outH)
        }
    }

    private fun splitWideRangeRecursively(
        range: IntRange,
        colCounts: IntArray,
        textH: Int,
        out: MutableList<IntRange>,
        depth: Int
    ) {
        val w = range.last - range.first + 1
        if (depth >= 3 || w <= (textH * 1.18f).toInt()) {
            out.add(range)
            return
        }
        val margin = max(4, (w * 0.25f).toInt())
        val searchStart = range.first + margin
        val searchEnd = range.last - margin
        if (searchStart >= searchEnd) {
            out.add(range)
            return
        }
        var minCol = searchStart
        var minVal = Int.MAX_VALUE
        for (x in searchStart..searchEnd) {
            if (colCounts[x] < minVal) {
                minVal = colCounts[x]
                minCol = x
            }
        }
        val peakVal = (range.first..range.last).maxOf { colCounts[it] }.coerceAtLeast(1)
        if (minVal <= (peakVal * 0.45f).toInt()) {
            splitWideRangeRecursively(range.first..minCol, colCounts, textH, out, depth + 1)
            splitWideRangeRecursively((minCol + 1)..range.last, colCounts, textH, out, depth + 1)
        } else {
            out.add(range)
        }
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
        return packRgb(r, g, b)
    }

    private fun applyCrispContrastCurve(bitmap: Bitmap, strong: Boolean = false) {
        val w = bitmap.width
        val h = bitmap.height
        val px = IntArray(w * h)
        bitmap.getPixels(px, 0, w, 0, 0, w, h)
        val whiteFloor = if (strong) 224 else 238
        val inkCeil = if (strong) 138 else 96
        for (i in px.indices) {
            val c = px[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val lum = (r * 77 + g * 150 + b * 29) ushr 8
            px[i] = when {
                lum > whiteFloor -> PIXEL_WHITE
                lum < inkCeil -> packRgb(INK_R, INK_G, INK_B)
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
 * Shared Clear CAPTCHA renderer used app-wide across Cause List, Case Status (District & High Court),
 * eCourts AI Chat Inline Lookup, eVehicle Live Control Center, and eVehicle AI Chat.
 *
 * Automatically strips diagonal slashes, horizontal crossing waves, dual-tone lines, and speckles,
 * formats characters clearly for effortless human reading, provides 1-tap switching between
 * Clean / Ultra / Raw + tap-to-zoom Magnifier with per-character breakdown, and registers exact
 * window bounds in [CaptchaBoundsRegistry] when [boundsRegistryKey] is provided.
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
    refreshButtonTestTag: String? = null,
    boundsRegistryKey: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settingsStore = remember(context) { LocalSettingsStore(context) }
    val ecColors = LocalECourtsColors.current

    var cleanMode by remember {
        mutableStateOf(CaptchaCleanMode.fromStored(settingsStore.getCaptchaCleanMode()))
    }
    var showMagnifier by remember { mutableStateOf(false) }

    if (!boundsRegistryKey.isNullOrBlank()) {
        DisposableEffect(boundsRegistryKey) {
            onDispose {
                CaptchaBoundsRegistry.unregister(boundsRegistryKey)
            }
        }
    }

    val enhancedBundle by produceState<EnhancedCaptchaBundle?>(
        initialValue = captchaBitmap?.let {
            EnhancedCaptchaBundle(
                bitmap = it,
                report = CaptchaQualityReport(
                    isCorruptedOrBlank = false,
                    isSevereClutter = false,
                    linesDetected = 0,
                    removedNoiseRatio = 0f,
                    characterSegments = 0,
                    clarityBadge = "Enhancing…"
                )
            )
        },
        key1 = captchaBitmap,
        key2 = cleanMode
    ) {
        value = if (captchaBitmap == null) {
            null
        } else {
            withContext(Dispatchers.Default) {
                CaptchaClarityProcessor.enhanceBitmapWithReport(captchaBitmap, cleanMode)
            }
        }
    }

    val displayBitmap = enhancedBundle?.bitmap ?: captchaBitmap
    val qualityReport = enhancedBundle?.report

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val boxModifier = Modifier
                .weight(1f)
                .height(boxHeight)
                .then(
                    if (!boundsRegistryKey.isNullOrBlank()) {
                        Modifier.onGloballyPositioned { coords ->
                            val rect = coords.boundsInWindow()
                            CaptchaBoundsRegistry.register(
                                key = boundsRegistryKey,
                                left = rect.left,
                                top = rect.top,
                                right = rect.right,
                                bottom = rect.bottom
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .clickable(enabled = !isLoading && captchaBitmap != null) {
                    showMagnifier = true
                }
                .testTag("${testTagPrefix}_image_box")

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PureWhite,
                border = BorderStroke(
                    width = if (cleanMode != CaptchaCleanMode.ORIGINAL && captchaBitmap != null) 1.5.dp else 1.2.dp,
                    color = if (cleanMode != CaptchaCleanMode.ORIGINAL && captchaBitmap != null) {
                        ElectricBlue.copy(alpha = 0.65f)
                    } else {
                        Color(0xFF94A3B8)
                    }
                ),
                shadowElevation = 2.dp,
                modifier = boxModifier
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
                                contentDescription = "Live CAPTCHA (${cleanMode.label})",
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
                    .testTag(refreshButtonTestTag ?: "${testTagPrefix}_refresh_button")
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

        // Single-line, zero-wrap AI clarity toolbar (Clean / Ultra / Raw + Zoom + live line-strip badge)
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
                                imageVector = when (mode) {
                                    CaptchaCleanMode.ORIGINAL -> Icons.Filled.Visibility
                                    CaptchaCleanMode.CLEAN -> Icons.Filled.AutoAwesome
                                    CaptchaCleanMode.STRONG -> Icons.Filled.AutoFixHigh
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
                            contentDescription = "Zoom & Split CAPTCHA",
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

                if (qualityReport != null && cleanMode != CaptchaCleanMode.ORIGINAL && qualityReport.linesDetected > 0) {
                    Text(
                        text = qualityReport.clarityBadge,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        softWrap = false,
                        fontWeight = FontWeight.SemiBold,
                        color = if (qualityReport.isSevereClutter) {
                            Color(0xFFD97706)
                        } else if (ecColors.isDark) {
                            Color(0xFF4ADE80)
                        } else {
                            Color(0xFF15803D)
                        },
                        modifier = Modifier.padding(start = 2.dp)
                    )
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
    val effectiveMode = if (selectedMode == CaptchaCleanMode.ORIGINAL) CaptchaCleanMode.CLEAN else selectedMode

    val cleanedBundle by produceState<EnhancedCaptchaBundle>(
        initialValue = EnhancedCaptchaBundle(
            bitmap = rawBitmap,
            report = CaptchaQualityReport(false, false, 0, 0f, 0, "AI Clean active")
        ),
        key1 = rawBitmap,
        key2 = effectiveMode
    ) {
        value = withContext(Dispatchers.Default) {
            CaptchaClarityProcessor.enhanceBitmapWithReport(rawBitmap, effectiveMode)
        }
    }

    val charSlices by produceState<List<Bitmap>>(
        initialValue = emptyList(),
        key1 = rawBitmap,
        key2 = effectiveMode
    ) {
        value = withContext(Dispatchers.Default) {
            CaptchaClarityProcessor.extractCharacterSlices(rawBitmap, effectiveMode)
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
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "AI Clear CAPTCHA Viewer",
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
                    text = "${cleanedBundle.report.clarityBadge} • Diagonal slashes & crossing waves stripped for clear manual reading",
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
                        .height(112.dp)
                ) {
                    Image(
                        bitmap = cleanedBundle.bitmap.asImageBitmap(),
                        contentDescription = "Enlarged Clean CAPTCHA",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    )
                }

                // Letter-by-letter zoomed breakdown strip
                if (charSlices.size >= 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Letter-by-Letter Zoom (${charSlices.size} segments)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            charSlices.forEachIndexed { idx, sliceBmp ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = PureWhite,
                                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f)),
                                    modifier = Modifier.size(width = 50.dp, height = 64.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Image(
                                            bitmap = sliceBmp.asImageBitmap(),
                                            contentDescription = "Character ${idx + 1}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                        )
                                        Text(
                                            text = "#${idx + 1}",
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                }
                            }
                        }
                    }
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
                        text = "Original portal image (for comparison)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, ecColors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Image(
                            bitmap = rawBitmap.asImageBitmap(),
                            contentDescription = "Original CAPTCHA",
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
