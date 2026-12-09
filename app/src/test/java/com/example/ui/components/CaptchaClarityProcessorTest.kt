package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

class CaptchaClarityProcessorTest {

    private fun rgb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    private fun drawRect(buf: IntArray, w: Int, h: Int, x0: Int, y0: Int, x1: Int, y1: Int, color: Int) {
        for (y in y0.coerceAtLeast(0)..y1.coerceAtMost(h - 1)) {
            val row = y * w
            for (x in x0.coerceAtLeast(0)..x1.coerceAtMost(w - 1)) {
                buf[row + x] = color
            }
        }
    }

    private fun drawLine(
        buf: IntArray,
        w: Int,
        h: Int,
        x0: Int,
        y0: Int,
        x1: Int,
        y1: Int,
        thickness: Int,
        color: Int
    ) {
        val steps = maxOf(abs(x1 - x0), abs(y1 - y0), 1) * 2
        val r = (thickness - 1) / 2
        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val cx = (x0 + (x1 - x0) * t).roundToInt()
            val cy = (y0 + (y1 - y0) * t).roundToInt()
            for (dy in -r..r) {
                for (dx in -r..r) {
                    val px = cx + dx
                    val py = cy + dy
                    if (px in 0 until w && py in 0 until h) {
                        buf[py * w + px] = color
                    }
                }
            }
        }
    }

    private fun drawBlockCharacters(buf: IntArray, w: Int, h: Int, color: Int, count: Int = 5) {
        // Draw crisp synthetic block-letter glyphs (H, U, L, E, H ...) with thick 7px strokes
        val startX = 28
        val spacing = 44
        val topY = 30
        val botY = 78
        for (i in 0 until count) {
            val bx = startX + i * spacing
            // Left vertical stem
            drawRect(buf, w, h, bx, topY, bx + 6, botY, color)
            // Right vertical stem
            drawRect(buf, w, h, bx + 20, topY, bx + 26, botY, color)
            when (i % 3) {
                0 -> drawRect(buf, w, h, bx, (topY + botY) / 2 - 3, bx + 26, (topY + botY) / 2 + 3, color) // H
                1 -> drawRect(buf, w, h, bx, botY - 6, bx + 26, botY, color) // U
                else -> {
                    drawRect(buf, w, h, bx, topY, bx + 26, topY + 6, color)
                    drawRect(buf, w, h, bx, botY - 6, bx + 26, botY, color)
                }
            }
        }
    }

    private fun countDarkPixels(pixels: IntArray, lumCeiling: Int = 185): Int {
        var count = 0
        for (c in pixels) {
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val lum = (r * 77 + g * 150 + b * 29) ushr 8
            if (lum < lumCeiling) count++
        }
        return count
    }

    @Test
    fun stripsDarkerDiagonalSlashesOverLighterGrayLetters() {
        val w = 280
        val h = 110
        val white = rgb(255, 255, 255)
        val letterGray = rgb(168, 168, 168) // Exact eCourts Securimage lighter gray text
        val slashDark = rgb(105, 105, 105)  // Darker thin diagonal slashes

        val pixels = IntArray(w * h) { white }
        drawBlockCharacters(pixels, w, h, letterGray, count = 5)
        // 3 diagonal `/` slashes spanning above and below the text band
        drawLine(pixels, w, h, 35, 96, 120, 12, thickness = 3, color = slashDark)
        drawLine(pixels, w, h, 105, 96, 190, 12, thickness = 3, color = slashDark)
        drawLine(pixels, w, h, 175, 96, 260, 12, thickness = 3, color = slashDark)

        val cleaned = CaptchaClarityProcessor.cleanPixels(pixels, w, h, CaptchaCleanMode.CLEAN)

        assertTrue(
            "Expected dual-tone or straight slash removal to trigger",
            cleaned.dualToneLineSuppressed || cleaned.strippedStraightLines > 0
        )
        assertTrue(
            "Expected substantial character ink preserved after stripping slashes",
            countDarkPixels(cleaned.pixels) > 1200
        )
        assertTrue(
            "Expected cleanly separated character segments (${cleaned.characterSegmentCount})",
            cleaned.characterSegmentCount >= 4
        )
    }

    @Test
    fun stripsSameColorDiagonalSlashesWhilePreservingLetters() {
        val w = 280
        val h = 110
        val white = rgb(255, 255, 255)
        val sameInk = rgb(70, 70, 70)

        val pixels = IntArray(w * h) { white }
        drawBlockCharacters(pixels, w, h, sameInk, count = 5)
        // Same-color `/` and `\` crossing slashes
        drawLine(pixels, w, h, 24, 96, 130, 10, thickness = 3, color = sameInk)
        drawLine(pixels, w, h, 140, 10, 246, 96, thickness = 3, color = sameInk)

        val cleaned = CaptchaClarityProcessor.cleanPixels(pixels, w, h, CaptchaCleanMode.CLEAN)

        assertTrue(
            "Expected Radon/Hough straight-line remover to detect diagonal slashes (found ${cleaned.strippedStraightLines})",
            cleaned.strippedStraightLines >= 1
        )
        assertTrue(
            "Expected character glyphs preserved after straight-line removal",
            countDarkPixels(cleaned.pixels) > 1200
        )
    }

    @Test
    fun stripsHorizontalWavyCrossingRibbon() {
        val w = 280
        val h = 100
        val white = rgb(255, 255, 255)
        val ink = rgb(55, 55, 55)

        val pixels = IntArray(w * h) { white }
        drawBlockCharacters(pixels, w, h, ink, count = 5)

        // Draw sinusoidal horizontal wave spanning full width across characters
        for (x in 8 until w - 8) {
            val y = (52 + sin(x * 0.08) * 6.0).roundToInt()
            for (dy in -1..1) {
                val py = (y + dy).coerceIn(0, h - 1)
                pixels[py * w + x] = ink
            }
        }

        val cleaned = CaptchaClarityProcessor.cleanPixels(pixels, w, h, CaptchaCleanMode.STRONG)

        assertTrue(
            "Expected wavy or crossing-line cleanup to activate",
            cleaned.strippedWavyLines || cleaned.strippedStraightLines > 0
        )
        assertTrue(
            "Expected characters to remain clearly visible",
            countDarkPixels(cleaned.pixels) > 1100
        )
    }

    @Test
    fun preservesCleanLineFreeCaptchaAndSegmentsCharacters() {
        val w = 280
        val h = 100
        val white = rgb(255, 255, 255)
        val ink = rgb(45, 55, 80)

        val pixels = IntArray(w * h) { white }
        drawBlockCharacters(pixels, w, h, ink, count = 5)

        val cleaned = CaptchaClarityProcessor.cleanPixels(pixels, w, h, CaptchaCleanMode.CLEAN)
        val slices = CaptchaClarityProcessor.segmentCharacterSlicesPixels(
            cleaned.pixels,
            cleaned.width,
            cleaned.height
        )

        assertEquals(5, cleaned.characterSegmentCount)
        assertEquals(5, slices.size)
        assertTrue("Clean CAPTCHA should lose minimal ink", cleaned.removedNoiseRatio < 0.15f)
    }

    @Test
    fun assessPixelsDetectsBlankOrCorruptedCaptcha() {
        val w = 160
        val h = 60
        val blank = IntArray(w * h) { rgb(255, 255, 255) }
        val reportBlank = CaptchaClarityProcessor.assessPixels(blank, w, h)
        assertTrue(reportBlank.isCorruptedOrBlank)

        val valid = IntArray(280 * 100) { rgb(255, 255, 255) }
        drawBlockCharacters(valid, 280, 100, rgb(60, 60, 60), count = 5)
        val reportValid = CaptchaClarityProcessor.assessPixels(valid, 280, 100)
        assertFalse(reportValid.isCorruptedOrBlank)
        assertFalse(reportValid.isSevereClutter)
    }

    @Test
    fun realUserScreenshotSecurimageSlashesAreStrippedCleanly() {
        val cropFile = File("/tmp/raw_captcha_crop.png")
        if (!cropFile.exists()) return

        val img = ImageIO.read(cropFile) ?: return
        val w = img.width
        val h = img.height
        val raw = IntArray(w * h)
        img.getRGB(0, 0, w, h, raw, 0, w)

        val clean = CaptchaClarityProcessor.cleanPixels(raw, w, h, CaptchaCleanMode.CLEAN)
        val strong = CaptchaClarityProcessor.cleanPixels(raw, w, h, CaptchaCleanMode.STRONG)
        val report = CaptchaClarityProcessor.assessPixels(raw, w, h)
        val slices = CaptchaClarityProcessor.segmentCharacterSlicesPixels(clean.pixels, clean.width, clean.height)

        assertFalse("Real eCourts CAPTCHA should not be flagged blank", report.isCorruptedOrBlank)
        assertTrue(
            "Expected diagonal slashes to be stripped on real eCourts screenshot " +
                "(dualTone=${clean.dualToneLineSuppressed}, straight=${clean.strippedStraightLines}, wavy=${clean.strippedWavyLines})",
            clean.dualToneLineSuppressed || clean.strippedStraightLines > 0
        )
        assertTrue(
            "Expected cleaned character ink preserved",
            countDarkPixels(clean.pixels) > 1500
        )
        assertTrue(
            "Expected character slices extracted (got ${slices.size})",
            slices.size >= 4
        )

        val dumpDir = System.getProperty("captcha.dumpDir") ?: System.getenv("CAPTCHA_DUMP_DIR")
        if (!dumpDir.isNullOrBlank()) {
            fun savePng(pixels: IntArray, pw: Int, ph: Int, name: String) {
                val out = BufferedImage(pw, ph, BufferedImage.TYPE_INT_ARGB)
                out.setRGB(0, 0, pw, ph, pixels, 0, pw)
                ImageIO.write(out, "png", File(dumpDir, name))
            }
            savePng(clean.pixels, clean.width, clean.height, "captcha_after_clean.png")
            savePng(strong.pixels, strong.width, strong.height, "captcha_after_strong.png")
            if (slices.isNotEmpty()) {
                val gap = 10
                val totalW = slices.sumOf { it.width } + gap * (slices.size + 1)
                val maxH = slices.maxOf { it.height } + 20
                val strip = BufferedImage(totalW, maxH, BufferedImage.TYPE_INT_ARGB)
                val g = strip.createGraphics()
                g.color = java.awt.Color(235, 241, 250)
                g.fillRect(0, 0, totalW, maxH)
                var curX = gap
                for (slice in slices) {
                    val sb = BufferedImage(slice.width, slice.height, BufferedImage.TYPE_INT_ARGB)
                    sb.setRGB(0, 0, slice.width, slice.height, slice.pixels, 0, slice.width)
                    g.drawImage(sb, curX, 10, null)
                    curX += slice.width + gap
                }
                g.dispose()
                ImageIO.write(strip, "png", File(dumpDir, "captcha_slices_strip.png"))
            }
        }
    }
}
