package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.AppCustomizationConfig
import com.example.data.AppCustomizationEngine
import com.example.data.CasesRepository
import com.example.data.CasesRepository.Companion.optCleanString
import com.example.ui.theme.AppTypography
import com.example.ui.theme.BurnishedGoldDark
import com.example.ui.theme.CrispWhiteSurface
import com.example.ui.theme.DarkGoldSecondary
import com.example.ui.theme.DarkNavyPrimary
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LightJudicialBackground
import com.example.ui.theme.MidnightInk
import com.example.ui.theme.MutedSteelText
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SecondaryInk
import com.example.ui.theme.SoftIceText
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.scaledTypography
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ThemeAndParsingBugFixTest {

    private fun relativeLuminance(color: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    @Test
    fun scaledTypography_appliesClampedScaleProportionally() {
        val identity = scaledTypography(AppTypography, 1.0f)
        assertEquals(AppTypography.bodyLarge.fontSize.value, identity.bodyLarge.fontSize.value, 0.001f)

        val large = scaledTypography(AppTypography, 1.25f)
        assertEquals(AppTypography.bodyLarge.fontSize.value * 1.25f, large.bodyLarge.fontSize.value, 0.01f)
        assertEquals(AppTypography.labelSmall.lineHeight.value * 1.25f, large.labelSmall.lineHeight.value, 0.01f)

        val clampedLow = scaledTypography(AppTypography, 0.25f)
        assertEquals(AppTypography.bodyMedium.fontSize.value * 0.85f, clampedLow.bodyMedium.fontSize.value, 0.01f)

        val clampedHigh = scaledTypography(AppTypography, 2.5f)
        assertEquals(AppTypography.titleLarge.fontSize.value * 1.40f, clampedHigh.titleLarge.fontSize.value, 0.01f)
    }

    @Test
    fun lightPalette_meetsWcagAaContrastOnSurfaces() {
        assertTrue("PrimaryInk on White >= 12:1", contrastRatio(PrimaryInk, CrispWhiteSurface) >= 12.0)
        assertTrue("SecondaryInk on LightBg >= 4.5:1", contrastRatio(SecondaryInk, LightJudicialBackground) >= 4.5)
        assertTrue("RoyalBlue on White >= 4.5:1", contrastRatio(RoyalBlue, CrispWhiteSurface) >= 4.5)
        assertTrue("BurnishedGoldDark on White >= 4.5:1", contrastRatio(BurnishedGoldDark, CrispWhiteSurface) >= 4.5)
        assertTrue("SuccessGreen on White >= 4.5:1", contrastRatio(SuccessGreen, CrispWhiteSurface) >= 4.5)
        assertTrue("ErrorRed on White >= 4.5:1", contrastRatio(ErrorRed, CrispWhiteSurface) >= 4.5)
    }

    @Test
    fun darkPalette_meetsWcagAaContrastOnDeepSlateAndMidnight() {
        assertTrue("SoftIceText on MidnightInk >= 14:1", contrastRatio(SoftIceText, MidnightInk) >= 14.0)
        assertTrue("MutedSteelText on DeepSlate >= 7:1", contrastRatio(MutedSteelText, DeepSlateSurface) >= 7.0)
        assertTrue("DarkNavyPrimary on DeepSlate >= 7:1", contrastRatio(DarkNavyPrimary, DeepSlateSurface) >= 7.0)
        assertTrue("DarkGoldSecondary on DeepSlate >= 9:1", contrastRatio(DarkGoldSecondary, DeepSlateSurface) >= 9.0)
    }

    @Test
    fun optCleanString_eliminatesJsonNullAndLiteralNullStrings() {
        val obj = JSONObject(
            """
            {
              "jsonNull": null,
              "literalNull": "null",
              "literalUpperNull": "  NULL  ",
              "blank": "   ",
              "valid": "  HRPL01-000123-2026  "
            }
            """.trimIndent()
        )
        assertNull(obj.optCleanString("missing"))
        assertNull(obj.optCleanString("jsonNull"))
        assertNull(obj.optCleanString("literalNull"))
        assertNull(obj.optCleanString("literalUpperNull"))
        assertNull(obj.optCleanString("blank"))
        assertEquals("HRPL01-000123-2026", obj.optCleanString("valid"))
    }

    @Test
    fun parseSerializedMessagesJson_sanitizesNullStringsInActionsAndText() {
        val raw = """
            [
              {
                "id": "m1",
                "isUser": false,
                "text": "Order ready",
                "actions": [
                  {
                    "toolName": "open_tab",
                    "label": "Open Cause List",
                    "detail": null,
                    "targetTab": "null"
                  }
                ]
              },
              {
                "id": "null",
                "isUser": true,
                "text": "Should be ignored"
              }
            ]
        """.trimIndent()

        val parsed = CasesRepository.parseSerializedMessagesJson(raw, 12345L)
        assertEquals(1, parsed.size)
        assertEquals("m1", parsed[0].id)
        assertEquals(1, parsed[0].actions.size)
        assertEquals("", parsed[0].actions[0].detail)
        assertNull(parsed[0].actions[0].targetTab)
    }

    @Test
    fun appCustomizationEngine_deserializeSanitizesNullStrings() {
        val raw = """
            {
              "preMinimalSnapshotJson": null,
              "preVehicleMinimalSnapshotJson": "null",
              "quickSettingsTileMode": null
            }
        """.trimIndent()
        val parsed = AppCustomizationEngine.deserialize(raw)
        assertNotNull(parsed)
        assertNull(parsed!!.preMinimalSnapshotJson)
        assertNull(parsed.preVehicleMinimalSnapshotJson)
        assertEquals(AppCustomizationConfig().quickSettingsTileMode, parsed.quickSettingsTileMode)
    }
}
