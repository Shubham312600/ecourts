package com.example.shortcuts

import com.example.data.AppCustomizationConfig
import com.example.data.AppCustomizationEngine
import com.example.data.AppWorkspaceMode
import com.example.data.CourtTier
import com.example.data.DrawerDestination
import com.example.data.SavedCase
import com.example.data.SettingsSection
import com.example.data.VehicleDrawerDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortcutEngineTest {

    @Test
    fun defaultBuiltInsCoverAllCoreActionsAndWorkspaceSwitch() {
        val defaults = ShortcutEngine.defaultBuiltInShortcuts(userId = "uid_1", nowMillis = 1000L)
        assertEquals(9, defaults.size)

        val ids = defaults.map { it.id }.toSet()
        assertTrue(ShortcutEngine.ID_CAUSE_LIST_TODAY in ids)
        assertTrue(ShortcutEngine.ID_INSTANT_CNR in ids)
        assertTrue(ShortcutEngine.ID_AI_VOICE in ids)
        assertTrue(ShortcutEngine.ID_TODAY_DOCKET in ids)
        assertTrue(ShortcutEngine.ID_LEGAL_DRAFT in ids)
        assertTrue(ShortcutEngine.ID_IPC_TO_BNS in ids)
        assertTrue(ShortcutEngine.ID_VEHICLE_RC in ids)
        assertTrue(ShortcutEngine.ID_VEHICLE_CHALLAN in ids)
        assertTrue(ShortcutEngine.ID_SWITCH_WORKSPACE in ids)
    }

    @Test
    fun ensureDefaultsMergedRespectsDeletedBuiltIns() {
        val deleted = setOf(ShortcutEngine.ID_LEGAL_DRAFT, ShortcutEngine.ID_VEHICLE_RC)
        val merged = ShortcutEngine.ensureDefaultsMerged(
            existing = emptyList(),
            userId = "uid_1",
            deletedBuiltInIds = deleted
        )
        assertEquals(7, merged.size)
        assertFalse(merged.any { it.id == ShortcutEngine.ID_LEGAL_DRAFT })
        assertFalse(merged.any { it.id == ShortcutEngine.ID_VEHICLE_RC })
    }

    @Test
    fun unlimitedCourtPresetsWorkAcrossDistrictSupremeAndHighTiers() {
        var list = ShortcutEngine.defaultBuiltInShortcuts("uid_1", 1000L)
        val districtPreset = ShortcutEngine.createCourtPresetShortcut(
            userId = "uid_1",
            courtTier = CourtTier.DISTRICT_COURT,
            stateName = "Haryana",
            districtName = "Palwal",
            complexName = "District Court Palwal",
            courtHallName = "1 - Shri Amit Sharma (CJM)"
        )
        val supremePreset = ShortcutEngine.createCourtPresetShortcut(
            userId = "uid_1",
            courtTier = CourtTier.SUPREME_COURT,
            stateName = "Supreme Court of India",
            districtName = "New Delhi",
            complexName = "Main Building",
            courtHallName = "Court No. 1 - Chief Justice Bench"
        )
        val highPreset = ShortcutEngine.createCourtPresetShortcut(
            userId = "uid_1",
            courtTier = CourtTier.HIGH_COURT,
            stateName = "Punjab and Haryana High Court",
            districtName = "Chandigarh Bench",
            complexName = "Main High Court",
            courtHallName = "Court Room 12"
        )

        list = ShortcutEngine.addOrUpdateShortcut(list, districtPreset, nowMillis = 2000L)
        list = ShortcutEngine.addOrUpdateShortcut(list, supremePreset, nowMillis = 2001L)
        list = ShortcutEngine.addOrUpdateShortcut(list, highPreset, nowMillis = 2002L)

        val presets = list.filter { it.category == ShortcutCategory.COURT_PRESET }
        assertEquals(3, presets.size)
        assertEquals(CourtTier.DISTRICT_COURT, presets[0].resolvedCourtTier)
        assertEquals(CourtTier.SUPREME_COURT, presets[1].resolvedCourtTier)
        assertEquals(CourtTier.HIGH_COURT, presets[2].resolvedCourtTier)
        assertEquals("Palwal", presets[0].districtName)
        assertEquals("Court Room 12", presets[2].courtHallName)
    }

    @Test
    fun pinnedCaseAndCustomAiPromptShortcutsAreCreatedCleanly() {
        val sampleCase = SavedCase(
            id = "case_101",
            userId = "uid_1",
            caseNumber = "CS/450/2025",
            cnrNumber = "HRPL010012342025",
            title = "Ramesh Kumar vs State of Haryana",
            courtTier = CourtTier.DISTRICT_COURT.name,
            state = "Haryana",
            district = "Palwal",
            nextHearingDate = "2026-12-18"
        )
        val pinnedCase = ShortcutEngine.createPinnedCaseShortcut("uid_1", sampleCase)
        assertEquals(ShortcutCategory.PINNED_CASE, pinnedCase.category)
        assertEquals(ShortcutActionKind.PINNED_CASE, pinnedCase.actionKind)
        assertEquals("case_101", pinnedCase.caseId)
        assertEquals("HRPL010012342025", pinnedCase.caseCnr)

        val aiPrompt = ShortcutEngine.createCustomAiPromptShortcut(
            userId = "uid_1",
            title = "Bail Draft Prompt",
            prompt = "Draft regular bail application under BNSS Section 483 for Palwal court",
            autoStartVoice = false
        )
        assertEquals(ShortcutActionKind.AI_PROMPT, aiPrompt.actionKind)
        assertFalse(aiPrompt.autoStartVoice)

        val aiVoice = ShortcutEngine.createCustomAiPromptShortcut(
            userId = "uid_1",
            title = "Instant Voice Query",
            prompt = "",
            autoStartVoice = true
        )
        assertEquals(ShortcutActionKind.AI_VOICE_QUERY, aiVoice.actionKind)
        assertTrue(aiVoice.autoStartVoice)
    }

    @Test
    fun reorderToggleRenameAndTopLauncherSelectionWorkDeterministically() {
        var list = ShortcutEngine.defaultBuiltInShortcuts("uid_1", 1000L)
        list = ShortcutEngine.toggleEnabled(list, ShortcutEngine.ID_CAUSE_LIST_TODAY, enabled = false, nowMillis = 2000L)
        list = ShortcutEngine.renameShortcut(list, ShortcutEngine.ID_INSTANT_CNR, "Fast CNR", "16-char CNR", nowMillis = 2100L)
        list = ShortcutEngine.moveShortcut(list, ShortcutEngine.ID_TODAY_DOCKET, delta = -2, nowMillis = 2200L)

        val topLauncher = ShortcutEngine.topLauncherShortcuts(list, maxCount = 4)
        assertEquals(4, topLauncher.size)
        assertFalse(topLauncher.any { it.id == ShortcutEngine.ID_CAUSE_LIST_TODAY })
        assertEquals(ShortcutEngine.ID_TODAY_DOCKET, topLauncher[0].id)
        assertEquals("Fast CNR", topLauncher[1].title)
    }

    @Test
    fun speedDialPrioritizesActiveWorkspaceShortcuts() {
        val list = ShortcutEngine.defaultBuiltInShortcuts("uid_1", 1000L)
        val vehicleDial = ShortcutEngine.speedDialShortcuts(list, AppWorkspaceMode.VEHICLE_INFO, maxCount = 3)
        assertEquals(3, vehicleDial.size)
        assertTrue(vehicleDial.all { it.matchesWorkspace(AppWorkspaceMode.VEHICLE_INFO) })

        val ecourtsDial = ShortcutEngine.speedDialShortcuts(list, AppWorkspaceMode.ECOURTS, maxCount = 4)
        assertEquals(4, ecourtsDial.size)
        assertTrue(ecourtsDial.all { it.matchesWorkspace(AppWorkspaceMode.ECOURTS) })
    }

    @Test
    fun commandPaletteSearchesShortcutsAndSavedCasesWithFuzzyRanking() {
        val list = ShortcutEngine.defaultBuiltInShortcuts("uid_1", 1000L)
        val savedCases = listOf(
            SavedCase(
                id = "c_1",
                userId = "uid_1",
                caseNumber = "CRM-M/9001/2026",
                cnrNumber = "PHHC010998872026",
                title = "Suresh Verma vs State of Punjab",
                state = "Punjab",
                district = "Chandigarh"
            )
        )

        val caseHits = ShortcutEngine.searchCommandPalette(
            query = "Suresh PHHC",
            shortcuts = list,
            savedCases = savedCases,
            filter = CommandPaletteFilter.ALL,
            activeWorkspace = AppWorkspaceMode.ECOURTS
        )
        assertEquals(1, caseHits.size)
        assertTrue(caseHits.first().isFromSavedCase)
        assertEquals("c_1", caseHits.first().shortcut.caseId)

        val vehicleHits = ShortcutEngine.searchCommandPalette(
            query = "challan",
            shortcuts = list,
            savedCases = savedCases,
            filter = CommandPaletteFilter.EVEHICLE,
            activeWorkspace = AppWorkspaceMode.VEHICLE_INFO
        )
        assertTrue(vehicleHits.any { it.shortcut.id == ShortcutEngine.ID_VEHICLE_CHALLAN })
    }

    @Test
    fun cloudMergePrefersNewerUpdatedTimestampAndPreservesLocalOnlyItems() {
        val local = listOf(
            AppShortcut(id = "a", title = "Local Older", updatedAtMillis = 100L, sortOrder = 0),
            AppShortcut(id = "b", title = "Local Newer", updatedAtMillis = 500L, sortOrder = 1),
            AppShortcut(id = "local_only", title = "Only Local", updatedAtMillis = 200L, sortOrder = 2)
        )
        val remote = listOf(
            AppShortcut(id = "a", title = "Cloud Newer", updatedAtMillis = 300L, sortOrder = 0),
            AppShortcut(id = "b", title = "Cloud Older", updatedAtMillis = 250L, sortOrder = 1),
            AppShortcut(id = "cloud_only", title = "Only Cloud", updatedAtMillis = 400L, sortOrder = 3)
        )

        val merged = ShortcutEngine.mergeWithCloud(local, remote)
        val byId = merged.associateBy { it.id }
        assertEquals(4, merged.size)
        assertEquals("Cloud Newer", byId["a"]?.title)
        assertEquals("Local Newer", byId["b"]?.title)
        assertEquals("Only Local", byId["local_only"]?.title)
        assertEquals("Only Cloud", byId["cloud_only"]?.title)
    }

    @Test
    fun jsonAndFirestoreSerializationRoundTripPreservesAllFields() {
        val preset = ShortcutEngine.createCourtPresetShortcut(
            userId = "uid_42",
            courtTier = CourtTier.HIGH_COURT,
            stateName = "Delhi High Court",
            districtName = "Principal Bench",
            complexName = "Main Building",
            courtHallName = "Court No. 5",
            customTitle = "Delhi HC Morning Bench",
            nowMillis = 5555L
        )
        val json = ShortcutEngine.serializeShortcuts(listOf(preset))
        val decoded = ShortcutEngine.deserializeShortcuts(json, defaultUserId = "uid_42")
        assertEquals(1, decoded.size)
        assertEquals(preset.title, decoded[0].title)
        assertEquals(preset.courtTier, decoded[0].courtTier)
        assertEquals(preset.complexName, decoded[0].complexName)
        assertEquals(preset.courtHallName, decoded[0].courtHallName)

        val fsMap = ShortcutEngine.toFirestoreMap(preset, uid = "uid_42")
        val fromFs = ShortcutEngine.fromFirestoreMap(preset.id, fsMap, uid = "uid_42")
        assertNotNull(fromFs)
        assertEquals(preset.title, fromFs!!.title)
        assertEquals(preset.courtTier, fromFs.courtTier)
        assertEquals(preset.stateName, fromFs.stateName)
        assertEquals(preset.courtHallName, fromFs.courtHallName)
    }

    @Test
    fun appCustomizationEnginePersistsAndResetsSmartShortcutSettings() {
        val custom = AppCustomizationConfig(
            floatingShortcutBubbleEnabled = false,
            floatingBubbleOnRightEdge = false,
            floatingBubbleVerticalFraction = 0.35f,
            shortcutCloudSyncEnabled = false,
            launcherShortcutsSyncEnabled = false,
            quickSettingsTileMode = QuickSettingsTileMode.AI_VOICE.name
        )
        val serialized = AppCustomizationEngine.serialize(custom)
        val restored = requireNotNull(AppCustomizationEngine.deserialize(serialized))

        assertFalse(restored.floatingShortcutBubbleEnabled)
        assertFalse(restored.floatingBubbleOnRightEdge)
        assertEquals(0.35f, restored.floatingBubbleVerticalFraction, 0.001f)
        assertFalse(restored.shortcutCloudSyncEnabled)
        assertFalse(restored.launcherShortcutsSyncEnabled)
        assertEquals(QuickSettingsTileMode.AI_VOICE.name, restored.quickSettingsTileMode)

        val reset = AppCustomizationEngine.resetSection(restored, SettingsSection.SMART_SHORTCUTS)
        assertTrue(reset.floatingShortcutBubbleEnabled)
        assertTrue(reset.floatingBubbleOnRightEdge)
        assertEquals(0.72f, reset.floatingBubbleVerticalFraction, 0.001f)
        assertTrue(reset.shortcutCloudSyncEnabled)
        assertTrue(reset.launcherShortcutsSyncEnabled)
        assertEquals(QuickSettingsTileMode.COMMAND_PALETTE.name, reset.quickSettingsTileMode)

        // Ensure Shortcut Manager is visible in both default drawers
        val defaultConfig = AppCustomizationConfig()
        assertTrue(AppCustomizationEngine.isDrawerItemVisible(defaultConfig, DrawerDestination.SHORTCUT_MANAGER))
        assertTrue(AppCustomizationEngine.isVehicleDrawerItemVisible(defaultConfig, VehicleDrawerDestination.SHORTCUT_MANAGER))
    }
}
