package com.example.data

import com.example.network.ECourtsLiveClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatCloudSyncAndCustomizationTest {

    @Test
    fun serializeMessagesJsonSafe_producesValidJsonWithinByteLimitAndRoundTripsActions() {
        val hugeMessages = (1..24).map { idx ->
            AiChatMessage(
                id = "msg_$idx",
                isUser = idx % 2 == 1,
                text = "Sample case and vehicle analysis #$idx " + "अधिनियम ".repeat(400),
                actions = if (idx % 2 == 0) {
                    listOf(
                        ExecutedAction(
                            toolName = "fetchChallan",
                            label = "Fetched Live Challan #$idx",
                            detail = "Verified HR30AB1234"
                        )
                    )
                } else {
                    emptyList()
                },
                timestampMillis = 1_700_000_000_000L + idx
            )
        }

        val maxBytes = 24_000
        val encoded = CasesRepository.serializeMessagesJsonSafe(hugeMessages, maxBytes = maxBytes)
        assertTrue(
            "Encoded JSON UTF-8 size (${encoded.toByteArray(Charsets.UTF_8).size}) must be <= $maxBytes",
            encoded.toByteArray(Charsets.UTF_8).size <= maxBytes
        )

        val parsed = CasesRepository.parseSerializedMessagesJson(encoded, fallbackTime = 1_700_000_000_000L)
        assertTrue("Parsed messages should not be empty", parsed.isNotEmpty())
        assertEquals("msg_24", parsed.last().id)
        val msgWithAction = parsed.firstOrNull { it.actions.isNotEmpty() }
        assertNotNull("Actions should survive JSON round-trip", msgWithAction)
        assertTrue(msgWithAction!!.actions.first().label.startsWith("Fetched Live Challan"))
    }

    @Test
    fun cloudVehicleChatSessionIds_followFirestoreRulePatternAndPartitionCleanly() {
        val ruleRegex = Regex("^[a-zA-Z0-9_\\-]{1,120}$")
        val raw = "my weird/session id! with spaces & unicode 🚀 " + "x".repeat(140)
        val vehicleId = CasesRepository.toCloudVehicleChatSessionId(raw)

        assertTrue("Vehicle session ID must satisfy Firestore rule regex: $vehicleId", ruleRegex.matches(vehicleId))
        assertTrue("Vehicle session ID must be identified as vehicle session", CasesRepository.isVehicleChatSessionId(vehicleId))
        assertFalse(
            "Standard eCourts session ID must not be misclassified as vehicle session",
            CasesRepository.isVehicleChatSessionId(CasesRepository.sanitizeCloudSessionId("court_session_123"))
        )
    }

    @Test
    fun formatCaptchaFetchError_returnsActionableMessagesForHttp405AndWaf() {
        val err405 = ECourtsLiveClient.formatCaptchaFetchError(
            httpErr = IllegalStateException("eCourts server returned HTTP 405"),
            primaryErr = null
        )
        val msg405 = err405.message.orEmpty()
        assertTrue(msg405.contains("Refresh", ignoreCase = true))
        assertTrue(msg405.contains("firewall", ignoreCase = true))

        val errWaf = ECourtsLiveClient.formatCaptchaFetchError(
            httpErr = null,
            primaryErr = IllegalStateException("Official eCourts portal did not finish loading (WAF/network delay)")
        )
        val msgWaf = errWaf.message.orEmpty()
        assertTrue(msgWaf.contains("Refresh", ignoreCase = true))
    }

    @Test
    fun causeListDateHelpers_computeSelPrevDaysAndOneMonthWindowAccurately() {
        // Same day & future date -> selprevdays = "0"
        assertEquals("0", ECourtsLiveClient.computeCauseListSelPrevDays("2026-12-08", "2026-12-08"))
        assertEquals("0", ECourtsLiveClient.computeCauseListSelPrevDays("2026-12-15", "2026-12-08"))
        // Past date -> selprevdays = "1"
        assertEquals("1", ECourtsLiveClient.computeCauseListSelPrevDays("2026-12-01", "2026-12-08"))

        // Within ±1 month window
        assertTrue(ECourtsLiveClient.isWithinCauseListOneMonthWindow("2026-12-08", "2026-12-08"))
        assertTrue(ECourtsLiveClient.isWithinCauseListOneMonthWindow("2026-11-15", "2026-12-08"))
        assertTrue(ECourtsLiveClient.isWithinCauseListOneMonthWindow("2027-01-05", "2026-12-08"))

        // Outside ±1 month window
        assertFalse(ECourtsLiveClient.isWithinCauseListOneMonthWindow("2026-12-08", "2026-04-08"))
        assertFalse(ECourtsLiveClient.isWithinCauseListOneMonthWindow("2026-08-12", "2026-12-08"))

        // Server date parsing (dd-MM-yyyy & dd/MM/yyyy & yyyy-MM-dd)
        assertEquals("2026-12-08", ECourtsLiveClient.parseServerDateToIso("08-12-2026"))
        assertEquals("2026-12-08", ECourtsLiveClient.parseServerDateToIso("08/12/2026"))
        assertEquals("2026-12-08", ECourtsLiveClient.parseServerDateToIso("2026-12-08"))

        // Normalized 1-month error mentions server date clearly when skewed
        val skewedErr = ECourtsLiveClient.normalizeCauseListOneMonthError(
            rawMsg = "Selection only upto 1 month allowed.",
            requestedDateIso = "2026-12-08",
            serverTodayIso = "2026-04-08"
        )
        assertTrue(skewedErr.message.orEmpty().contains("08-04-2026"))
        assertTrue(skewedErr.message.orEmpty().contains("Use Server Date"))
    }

    @Test
    fun vehicleCustomization_enforcesAntiLockoutAndMinimalModeSnapshotRestore() {
        var cfg = AppCustomizationConfig()

        // Try hiding all 5 eVehicle tabs -> last visible tab must be protected
        VehicleTab.entries.forEach { tab ->
            cfg = AppCustomizationEngine.setVehicleTabEnabled(cfg, tab, false)
        }
        assertEquals(1, AppCustomizationEngine.visibleVehicleTabs(cfg).size)

        // eVehicle Settings must always stay visible in left drawer
        cfg = AppCustomizationEngine.setVehicleDrawerItemVisible(cfg, VehicleDrawerDestination.SETTINGS, false)
        assertTrue(AppCustomizationEngine.isVehicleDrawerItemVisible(cfg, VehicleDrawerDestination.SETTINGS))

        // Customize a specific toggle, enter Minimal Mode, then disable Minimal Mode -> exact restoration
        cfg = cfg.copy(
            showVehicleHomeCarousel = true,
            showVehicleHomeTopFeatures = false,
            vehicleShowCaptchaPasteButton = false
        )
        val minimal = AppCustomizationEngine.setVehicleMinimalMode(cfg, true)
        assertTrue(minimal.vehicleMinimalModeEnabled)
        assertFalse(minimal.showVehicleHomeCarousel)
        assertFalse(minimal.showVehicleAiHeroBanner)

        val restored = AppCustomizationEngine.setVehicleMinimalMode(minimal, false)
        assertFalse(restored.vehicleMinimalModeEnabled)
        assertTrue(restored.showVehicleHomeCarousel)
        assertFalse(restored.showVehicleHomeTopFeatures)
        assertFalse(restored.vehicleShowCaptchaPasteButton)

        // JSON serialization round-trip preserves all eVehicle toggles & drawer order
        val reordered = AppCustomizationEngine.moveVehicleDrawerItem(restored, VehicleDrawerDestination.SETTINGS, -2)
        val json = AppCustomizationEngine.serialize(reordered)
        val decoded = AppCustomizationEngine.deserialize(json)
        assertNotNull(decoded)
        assertEquals(reordered.showVehicleHomeTopFeatures, decoded!!.showVehicleHomeTopFeatures)
        assertEquals(reordered.vehicleShowCaptchaPasteButton, decoded.vehicleShowCaptchaPasteButton)
        assertEquals(reordered.vehicleDrawerOrder, decoded.vehicleDrawerOrder)
        assertEquals(reordered.hiddenVehicleTabs, decoded.hiddenVehicleTabs)

        // Reset all eVehicle settings restores defaults
        val reset = AppCustomizationEngine.resetAllVehicleSettings(decoded)
        assertTrue(reset.showVehicleHomeCarousel)
        assertTrue(reset.showVehicleHomeTopFeatures)
        assertTrue(reset.vehicleShowCaptchaPasteButton)
        assertTrue(reset.hiddenVehicleTabs.isEmpty())
        assertEquals(DEFAULT_VEHICLE_DRAWER_ORDER, reset.vehicleDrawerOrder)
    }
}
