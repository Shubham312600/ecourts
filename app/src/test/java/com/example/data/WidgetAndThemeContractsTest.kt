package com.example.data

import com.example.ai.AiToolCall
import com.example.ui.components.SmartActionLauncherState
import com.example.ui.theme.DarkExtendedColors
import com.example.ui.theme.LightExtendedColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import androidx.compose.ui.graphics.Color

class WidgetAndThemeContractsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun widgetDocketSnapshot_roundTripsSavedCasesAndQuickScripts() {
        val store = LocalUserDataStore.forDirectory(tempFolder.newFolder("widget_store"))
        val upcoming = CachedHearingAlarmTarget(
            caseId = "case-1",
            caseNumber = "CS/101/2026",
            title = "Sharma vs State",
            nextHearingDateIso = "2026-12-10",
            courtHall = "Court Room 4",
            stage = "Arguments",
            cnrNumber = "HRPL010105672026",
            status = "PENDING",
            hasUnreadChangeAlert = true
        )
        val undated = CachedHearingAlarmTarget(
            caseId = "case-2",
            caseNumber = "CR/202/2025",
            title = "State vs Verma",
            nextHearingDateIso = "",
            courtHall = "Sessions Court",
            stage = "Disposed",
            cnrNumber = "DLCT010012342025",
            status = "DISPOSED",
            hasUnreadChangeAlert = false
        )
        val script = WidgetQuickScriptItem(
            id = "script-1",
            name = "Morning Cause List Brief",
            iconTag = "radar",
            isBuiltInFallback = false,
            fallbackAction = ""
        )
        val fallbackScript = WidgetQuickScriptItem(
            id = "fallback-ai",
            name = "Ask AI",
            iconTag = "bolt",
            isBuiltInFallback = true,
            fallbackAction = "OPEN_AI"
        )

        val snapshot = WidgetDocketSnapshot(
            updatedDateIso = "2026-12-07",
            todaysHearingsCount = 1,
            pendingRemindersCount = 2,
            totalSavedCasesCount = 2,
            nextHearingTitle = "CS/101/2026 • Sharma vs State",
            nextHearingSubtitle = "2026-12-10 • Court Room 4 • Arguments",
            nextReminderTitle = "File Vakalatnama",
            nextReminderTimeLabel = "09:30 AM",
            upcomingHearings = listOf(upcoming),
            savedCasesSummary = listOf(upcoming, undated),
            quickScripts = listOf(script, fallbackScript)
        )

        store.saveWidgetDocketSnapshot(snapshot)
        val loaded = store.loadWidgetDocketSnapshot()

        assertEquals(1, loaded.upcomingHearings.size)
        assertEquals("HRPL010105672026", loaded.upcomingHearings.first().cnrNumber)
        assertEquals("PENDING", loaded.upcomingHearings.first().status)
        assertTrue(loaded.upcomingHearings.first().hasUnreadChangeAlert)

        assertEquals(2, loaded.savedCasesSummary.size)
        assertEquals("case-2", loaded.savedCasesSummary[1].caseId)
        assertEquals("DISPOSED", loaded.savedCasesSummary[1].status)
        assertFalse(loaded.savedCasesSummary[1].hasUnreadChangeAlert)

        assertEquals(2, loaded.quickScripts.size)
        assertEquals("Morning Cause List Brief", loaded.quickScripts[0].name)
        assertTrue(loaded.quickScripts[1].isBuiltInFallback)
        assertEquals("OPEN_AI", loaded.quickScripts[1].fallbackAction)
    }

    @Test
    fun pinnedCaseWidget_savesCyclesAndRemovesPinnedCaseIds() {
        val store = LocalUserDataStore.forDirectory(tempFolder.newFolder("pinned_store"))
        val caseA = CachedHearingAlarmTarget(
            caseId = "case-a",
            caseNumber = "CS/1/2026",
            title = "Case A",
            nextHearingDateIso = "2026-12-10",
            cnrNumber = "CNR0000000000001"
        )
        val caseB = CachedHearingAlarmTarget(
            caseId = "case-b",
            caseNumber = "CS/2/2026",
            title = "Case B",
            nextHearingDateIso = "2026-12-11",
            cnrNumber = "CNR0000000000002"
        )
        store.saveWidgetDocketSnapshot(
            WidgetDocketSnapshot(savedCasesSummary = listOf(caseA, caseB))
        )

        val widgetId = 77
        assertNull(store.getPinnedCaseIdForWidget(widgetId))

        store.savePinnedCaseIdForWidget(widgetId, "case-a")
        assertEquals("case-a", store.getPinnedCaseIdForWidget(widgetId))

        // 1-arg cycle reads from savedCasesSummary
        assertEquals("case-b", store.cyclePinnedCaseForWidget(widgetId))
        assertEquals("case-b", store.getPinnedCaseIdForWidget(widgetId))

        // 2-arg cycle with List<CachedHearingAlarmTarget> wraps back to case-a
        assertEquals("case-a", store.cyclePinnedCaseForWidget(widgetId, listOf(caseA, caseB)))

        // 2-arg cycle with List<String> advances to case-b
        assertEquals("case-b", store.cyclePinnedCaseForWidget(widgetId, listOf("case-a", "case-b")))

        store.removePinnedCaseIdForWidget(widgetId)
        assertNull(store.getPinnedCaseIdForWidget(widgetId))
    }

    @Test
    fun extendedThemeColors_andAiToolCallContractsArePresent() {
        listOf(LightExtendedColors, DarkExtendedColors).forEach { extended ->
            assertNotEquals(Color.Unspecified, extended.primaryText)
            assertNotEquals(Color.Unspecified, extended.secondaryText)
            assertNotEquals(Color.Unspecified, extended.cardSurface)
            assertNotEquals(Color.Unspecified, extended.surfaceVariant)
        }

        val vehicleToolCall = AiToolCall(
            functionName = "lookupVehicle",
            registrationNumber = "MH12AB1234",
            vehiclePortalType = "VAHAN_RC",
            challanNumber = "CH123456",
            rtoCode = "MH12"
        )
        assertEquals("MH12AB1234", vehicleToolCall.registrationNumber)
        assertEquals("VAHAN_RC", vehicleToolCall.vehiclePortalType)
        assertEquals("CH123456", vehicleToolCall.challanNumber)
        assertEquals("MH12", vehicleToolCall.rtoCode)

        val smartState = SmartActionLauncherState(
            audioAutoReadEnabled = true,
            audioSpeechRate = 1.15f,
            voiceLanguageTag = "en-IN"
        )
        assertTrue(smartState.audioAutoReadEnabled)
        assertEquals(1.15f, smartState.audioSpeechRate, 0.001f)
        assertEquals("en-IN", smartState.voiceLanguageTag)
    }
}
