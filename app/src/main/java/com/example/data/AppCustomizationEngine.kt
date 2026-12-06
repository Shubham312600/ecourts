package com.example.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure deterministic engine managing all Settings Hub visibility toggles,
 * anti-lockout safeguards, sidebar drawer reordering/presets, Minimal Mode snapshot/restore,
 * per-section resets, and JSON serialization for local + Firestore cloud sync.
 */
object AppCustomizationEngine {

    private val allTabNames: Set<String> = AppTab.entries.map { it.name }.toSet()
    private val allSearchModeNames: Set<String> = CaseSearchMode.entries.map { it.name }.toSet()
    private val allDrawerNames: Set<String> = DrawerDestination.entries.map { it.name }.toSet()

    fun sanitize(config: AppCustomizationConfig): AppCustomizationConfig {
        val validHiddenTabs = config.hiddenTabs.filter { it in allTabNames }.toMutableSet()
        // Safeguard: never allow hiding all 4 main tabs
        if (validHiddenTabs.size >= AppTab.entries.size) {
            validHiddenTabs.remove(AppTab.AI.name)
        }

        val validHiddenModes = config.hiddenCaseSearchModes.filter { it in allSearchModeNames }.toMutableSet()
        // Safeguard: never allow hiding all 10 Case Status search modes
        if (validHiddenModes.size >= CaseSearchMode.entries.size) {
            validHiddenModes.remove(CaseSearchMode.CNR_NUMBER.name)
        }

        val validHiddenDrawer = config.hiddenDrawerDestinations
            .filter { it in allDrawerNames && it != DrawerDestination.SETTINGS.name }
            .toSet()

        val normalizedOrder = normalizedDrawerOrder(config.drawerOrder)

        return config.copy(
            hiddenTabs = validHiddenTabs,
            hiddenCaseSearchModes = validHiddenModes,
            hiddenDrawerDestinations = validHiddenDrawer,
            drawerOrder = normalizedOrder
        )
    }

    // --- Main Tabs ---

    fun isTabEnabled(config: AppCustomizationConfig, tab: AppTab): Boolean =
        tab.name !in config.hiddenTabs

    fun visibleTabs(config: AppCustomizationConfig): List<AppTab> {
        val list = AppTab.entries.filter { it.name !in config.hiddenTabs }
        return if (list.isEmpty()) listOf(AppTab.AI) else list
    }

    fun firstVisibleTab(config: AppCustomizationConfig): AppTab =
        visibleTabs(config).first()

    fun canHideTab(config: AppCustomizationConfig, tab: AppTab): Boolean {
        if (!isTabEnabled(config, tab)) return true
        return visibleTabs(config).size > 1
    }

    fun setTabEnabled(config: AppCustomizationConfig, tab: AppTab, enabled: Boolean): AppCustomizationConfig {
        if (!enabled && !canHideTab(config, tab)) return config
        val next = config.hiddenTabs.toMutableSet()
        if (enabled) next.remove(tab.name) else next.add(tab.name)
        return sanitize(config.copy(hiddenTabs = next, configUpdatedAtMillis = System.currentTimeMillis()))
    }

    // --- Case Status Search Modes ---

    fun isSearchModeEnabled(config: AppCustomizationConfig, mode: CaseSearchMode): Boolean =
        mode.name !in config.hiddenCaseSearchModes

    fun visibleSearchModes(config: AppCustomizationConfig): List<CaseSearchMode> {
        val list = CaseSearchMode.entries.filter { it.name !in config.hiddenCaseSearchModes }
        return if (list.isEmpty()) listOf(CaseSearchMode.CNR_NUMBER) else list
    }

    fun canHideSearchMode(config: AppCustomizationConfig, mode: CaseSearchMode): Boolean {
        if (!isSearchModeEnabled(config, mode)) return true
        return visibleSearchModes(config).size > 1
    }

    fun setSearchModeEnabled(
        config: AppCustomizationConfig,
        mode: CaseSearchMode,
        enabled: Boolean
    ): AppCustomizationConfig {
        if (!enabled && !canHideSearchMode(config, mode)) return config
        val next = config.hiddenCaseSearchModes.toMutableSet()
        if (enabled) next.remove(mode.name) else next.add(mode.name)
        return sanitize(
            config.copy(
                hiddenCaseSearchModes = next,
                configUpdatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    // --- Sidebar Drawer ("Slider Bar") ---

    fun drawerGroupFor(dest: DrawerDestination): DrawerGroup = when (dest) {
        DrawerDestination.LEGAL_DRAFTING,
        DrawerDestination.LAW_CONVERTER,
        DrawerDestination.LIMITATION_CALCULATOR,
        DrawerDestination.COURT_COMPLEX_LOCATOR -> DrawerGroup.ADVOCATE_TOOLS

        DrawerDestination.AI_MEMORY,
        DrawerDestination.APP_SCRIPTS -> DrawerGroup.AI_AUTOMATION

        DrawerDestination.IMPORT,
        DrawerDestination.EXPORT -> DrawerGroup.DATA_AND_BACKUP

        DrawerDestination.SETTINGS,
        DrawerDestination.PERSONALIZE,
        DrawerDestination.HELP,
        DrawerDestination.PRIVACY_POLICY,
        DrawerDestination.DISCLAIMER,
        DrawerDestination.CONTACT_US,
        DrawerDestination.MORE -> DrawerGroup.APP_AND_INFO
    }

    fun normalizedDrawerOrder(order: List<String>): List<String> {
        val seen = LinkedHashSet<String>()
        order.forEach { name ->
            if (name in allDrawerNames) seen.add(name)
        }
        DEFAULT_DRAWER_ORDER.forEach { name ->
            if (name in allDrawerNames) seen.add(name)
        }
        DrawerDestination.entries.forEach { seen.add(it.name) }
        return seen.toList()
    }

    fun orderedDrawerDestinations(config: AppCustomizationConfig): List<DrawerDestination> {
        val lookup = DrawerDestination.entries.associateBy { it.name }
        return normalizedDrawerOrder(config.drawerOrder).mapNotNull { lookup[it] }
    }

    fun isDrawerItemVisible(config: AppCustomizationConfig, dest: DrawerDestination): Boolean =
        dest == DrawerDestination.SETTINGS || dest.name !in config.hiddenDrawerDestinations

    fun visibleDrawerItems(config: AppCustomizationConfig): List<DrawerDestination> =
        orderedDrawerDestinations(config).filter { isDrawerItemVisible(config, it) }

    fun setDrawerItemVisible(
        config: AppCustomizationConfig,
        dest: DrawerDestination,
        visible: Boolean
    ): AppCustomizationConfig {
        if (dest == DrawerDestination.SETTINGS) return config
        val next = config.hiddenDrawerDestinations.toMutableSet()
        if (visible) next.remove(dest.name) else next.add(dest.name)
        return sanitize(
            config.copy(
                hiddenDrawerDestinations = next,
                configUpdatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun moveDrawerItem(
        config: AppCustomizationConfig,
        dest: DrawerDestination,
        delta: Int
    ): AppCustomizationConfig {
        if (delta == 0) return config
        val list = normalizedDrawerOrder(config.drawerOrder).toMutableList()
        val idx = list.indexOf(dest.name)
        if (idx < 0) return config
        val targetIdx = (idx + delta).coerceIn(0, list.lastIndex)
        if (targetIdx == idx) return config
        val item = list.removeAt(idx)
        list.add(targetIdx, item)
        return sanitize(
            config.copy(
                drawerOrder = list,
                configUpdatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun applyDrawerPreset(config: AppCustomizationConfig, preset: DrawerPreset): AppCustomizationConfig {
        val (hidden, grouped) = when (preset) {
            DrawerPreset.ORGANIZED -> DEFAULT_HIDDEN_DRAWER_DESTINATIONS to true
            DrawerPreset.ESSENTIAL -> {
                val keep = setOf(
                    DrawerDestination.LEGAL_DRAFTING.name,
                    DrawerDestination.LAW_CONVERTER.name,
                    DrawerDestination.SETTINGS.name
                )
                (allDrawerNames - keep) to false
            }
            DrawerPreset.SHOW_ALL -> emptySet<String>() to true
        }
        return sanitize(
            config.copy(
                hiddenDrawerDestinations = hidden,
                drawerOrder = DEFAULT_DRAWER_ORDER,
                drawerGroupedSections = grouped,
                configUpdatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    // --- One-Tap Minimal Mode (Snapshot & Restore) ---

    fun setMinimalMode(config: AppCustomizationConfig, enabled: Boolean): AppCustomizationConfig {
        val now = System.currentTimeMillis()
        if (enabled) {
            if (config.minimalModeEnabled) return config
            val snapshot = serialize(config.copy(minimalModeEnabled = false, preMinimalSnapshotJson = null))
            val essentialDrawerKeep = setOf(
                DrawerDestination.LEGAL_DRAFTING.name,
                DrawerDestination.LAW_CONVERTER.name,
                DrawerDestination.SETTINGS.name
            )
            return sanitize(
                config.copy(
                    minimalModeEnabled = true,
                    preMinimalSnapshotJson = snapshot,
                    quickActionChipsEnabled = false,
                    showAiJudgeBanner = false,
                    showCaseStatusLivePortalButton = false,
                    showCauseListLivePortalButton = false,
                    showCauseListQuickDateChips = false,
                    showCauseListAiBriefButton = false,
                    showMyCasesMorningBrief = false,
                    showMyCasesAdvocateTools = false,
                    showMyCasesHolidayManager = false,
                    hiddenDrawerDestinations = allDrawerNames - essentialDrawerKeep,
                    drawerGroupedSections = false,
                    showLiveDebugHud = false,
                    configUpdatedAtMillis = now
                )
            )
        } else {
            val snapshotJson = config.preMinimalSnapshotJson
            val restored = if (!snapshotJson.isNullOrBlank()) {
                deserialize(snapshotJson) ?: AppCustomizationConfig()
            } else {
                config.copy(
                    quickActionChipsEnabled = true,
                    showAiJudgeBanner = true,
                    showCaseStatusLivePortalButton = true,
                    showCauseListLivePortalButton = true,
                    showCauseListQuickDateChips = true,
                    showCauseListAiBriefButton = true,
                    showMyCasesMorningBrief = true,
                    showMyCasesAdvocateTools = true,
                    showMyCasesHolidayManager = true,
                    hiddenDrawerDestinations = DEFAULT_HIDDEN_DRAWER_DESTINATIONS,
                    drawerGroupedSections = true
                )
            }
            return sanitize(
                restored.copy(
                    minimalModeEnabled = false,
                    preMinimalSnapshotJson = null,
                    configUpdatedAtMillis = now
                )
            )
        }
    }

    // --- Per-Section Reset ---

    fun resetSection(config: AppCustomizationConfig, section: SettingsSection): AppCustomizationConfig {
        val def = AppCustomizationConfig()
        val now = System.currentTimeMillis()
        val updated = when (section) {
            SettingsSection.AI_CHAT -> config.copy(
                hiddenTabs = config.hiddenTabs - AppTab.AI.name,
                fullGeminiBrainMode = def.fullGeminiBrainMode,
                adaptiveMemoryEnabled = def.adaptiveMemoryEnabled,
                autoLearnPreferences = def.autoLearnPreferences,
                inlineDocxPdfPreviewEnabled = def.inlineDocxPdfPreviewEnabled,
                streamingResponsesEnabled = def.streamingResponsesEnabled,
                quickActionChipsEnabled = def.quickActionChipsEnabled,
                autoSaveChatHistory = def.autoSaveChatHistory,
                aiPersonaStyle = def.aiPersonaStyle,
                showAiFullScreenButton = def.showAiFullScreenButton,
                showAiHistoryControls = def.showAiHistoryControls,
                showAiVoiceButton = def.showAiVoiceButton,
                showAiAttachmentButton = def.showAiAttachmentButton,
                showAiJudgeBanner = def.showAiJudgeBanner,
                richAiTablesAndColorsEnabled = def.richAiTablesAndColorsEnabled,
                compactChatBubbles = def.compactChatBubbles,
                configUpdatedAtMillis = now
            )

            SettingsSection.CASE_STATUS -> config.copy(
                hiddenTabs = config.hiddenTabs - AppTab.CASE_STATUS.name,
                hiddenCaseSearchModes = emptySet(),
                showCaseStatusLivePortalButton = def.showCaseStatusLivePortalButton,
                smartPartyQueryCleaner = def.smartPartyQueryCleaner,
                checkSavedCasesBeforeLiveLookup = def.checkSavedCasesBeforeLiveLookup,
                smartClipboardCnrDetector = def.smartClipboardCnrDetector,
                configUpdatedAtMillis = now
            )

            SettingsSection.CAUSE_LIST -> config.copy(
                hiddenTabs = config.hiddenTabs - AppTab.CAUSE_LIST.name,
                smartCivilCriminalAutoSwitch = def.smartCivilCriminalAutoSwitch,
                showCauseListLivePortalButton = def.showCauseListLivePortalButton,
                showCauseListQuickDateChips = def.showCauseListQuickDateChips,
                showCauseListInlineSearch = def.showCauseListInlineSearch,
                showCauseListAiBriefButton = def.showCauseListAiBriefButton,
                configUpdatedAtMillis = now
            )

            SettingsSection.MY_CASES -> config.copy(
                hiddenTabs = config.hiddenTabs - AppTab.MY_CASES.name,
                showMyCasesCalendarView = def.showMyCasesCalendarView,
                showMyCasesHolidayManager = def.showMyCasesHolidayManager,
                showMyCasesGroupingToggle = def.showMyCasesGroupingToggle,
                showMyCasesBulkActions = def.showMyCasesBulkActions,
                showMyCasesMorningBrief = def.showMyCasesMorningBrief,
                showMyCasesAdvocateTools = def.showMyCasesAdvocateTools,
                configUpdatedAtMillis = now
            )

            SettingsSection.SIDEBAR_DRAWER -> config.copy(
                hiddenDrawerDestinations = DEFAULT_HIDDEN_DRAWER_DESTINATIONS,
                drawerOrder = DEFAULT_DRAWER_ORDER,
                drawerGroupedSections = true,
                configUpdatedAtMillis = now
            )

            SettingsSection.THEME_AND_DISPLAY -> config.copy(
                judicialAnimationsEnabled = def.judicialAnimationsEnabled,
                hapticFeedbackEnabled = def.hapticFeedbackEnabled,
                compactChatBubbles = def.compactChatBubbles,
                configUpdatedAtMillis = now
            )

            SettingsSection.SCRIPTS_MEMORY_DEV -> config.copy(
                developerModeEnabled = def.developerModeEnabled,
                showAiToolCallBadges = def.showAiToolCallBadges,
                showLiveDebugHud = def.showLiveDebugHud,
                verboseSyncDiagnostics = def.verboseSyncDiagnostics,
                appScriptsEngineEnabled = def.appScriptsEngineEnabled,
                configUpdatedAtMillis = now
            )

            SettingsSection.DRIVE_AND_VAULT,
            SettingsSection.ALARMS_AND_WIDGETS -> config.copy(configUpdatedAtMillis = now)
        }
        return sanitize(updated)
    }

    // --- JSON Serialization for Local + Firestore Cloud Sync ---

    fun serialize(config: AppCustomizationConfig): String {
        val clean = sanitize(config)
        return JSONObject().apply {
            put("v", 4)
            put("fullGeminiBrainMode", clean.fullGeminiBrainMode)
            put("adaptiveMemoryEnabled", clean.adaptiveMemoryEnabled)
            put("autoLearnPreferences", clean.autoLearnPreferences)
            put("inlineDocxPdfPreviewEnabled", clean.inlineDocxPdfPreviewEnabled)
            put("streamingResponsesEnabled", clean.streamingResponsesEnabled)
            put("quickActionChipsEnabled", clean.quickActionChipsEnabled)
            put("autoSaveChatHistory", clean.autoSaveChatHistory)
            put("aiPersonaStyle", clean.aiPersonaStyle.name)
            put("showAiFullScreenButton", clean.showAiFullScreenButton)
            put("showAiHistoryControls", clean.showAiHistoryControls)
            put("showAiVoiceButton", clean.showAiVoiceButton)
            put("showAiAttachmentButton", clean.showAiAttachmentButton)
            put("showAiJudgeBanner", clean.showAiJudgeBanner)

            put("hiddenTabs", JSONArray(clean.hiddenTabs.toList()))
            put("hiddenCaseSearchModes", JSONArray(clean.hiddenCaseSearchModes.toList()))
            put("showCaseStatusLivePortalButton", clean.showCaseStatusLivePortalButton)
            put("smartPartyQueryCleaner", clean.smartPartyQueryCleaner)
            put("checkSavedCasesBeforeLiveLookup", clean.checkSavedCasesBeforeLiveLookup)
            put("smartClipboardCnrDetector", clean.smartClipboardCnrDetector)

            put("smartCivilCriminalAutoSwitch", clean.smartCivilCriminalAutoSwitch)
            put("showCauseListLivePortalButton", clean.showCauseListLivePortalButton)
            put("showCauseListQuickDateChips", clean.showCauseListQuickDateChips)
            put("showCauseListInlineSearch", clean.showCauseListInlineSearch)
            put("showCauseListAiBriefButton", clean.showCauseListAiBriefButton)

            put("showMyCasesCalendarView", clean.showMyCasesCalendarView)
            put("showMyCasesHolidayManager", clean.showMyCasesHolidayManager)
            put("showMyCasesGroupingToggle", clean.showMyCasesGroupingToggle)
            put("showMyCasesBulkActions", clean.showMyCasesBulkActions)
            put("showMyCasesMorningBrief", clean.showMyCasesMorningBrief)
            put("showMyCasesAdvocateTools", clean.showMyCasesAdvocateTools)

            put("hiddenDrawerDestinations", JSONArray(clean.hiddenDrawerDestinations.toList()))
            put("drawerOrder", JSONArray(clean.drawerOrder))
            put("drawerGroupedSections", clean.drawerGroupedSections)

            put("judicialAnimationsEnabled", clean.judicialAnimationsEnabled)
            put("richAiTablesAndColorsEnabled", clean.richAiTablesAndColorsEnabled)
            put("compactChatBubbles", clean.compactChatBubbles)
            put("hapticFeedbackEnabled", clean.hapticFeedbackEnabled)

            put("developerModeEnabled", clean.developerModeEnabled)
            put("showAiToolCallBadges", clean.showAiToolCallBadges)
            put("showLiveDebugHud", clean.showLiveDebugHud)
            put("verboseSyncDiagnostics", clean.verboseSyncDiagnostics)
            put("appScriptsEngineEnabled", clean.appScriptsEngineEnabled)

            put("minimalModeEnabled", clean.minimalModeEnabled)
            if (!clean.preMinimalSnapshotJson.isNullOrBlank()) {
                put("preMinimalSnapshotJson", clean.preMinimalSnapshotJson)
            }
            put("configUpdatedAtMillis", clean.configUpdatedAtMillis)
        }.toString()
    }

    fun deserialize(rawJson: String?): AppCustomizationConfig? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(rawJson)
            val def = AppCustomizationConfig()
            val personaRaw = obj.optString("aiPersonaStyle", def.aiPersonaStyle.name)
            val persona = AiPersonaStyle.entries.firstOrNull { it.name == personaRaw }
                ?: def.aiPersonaStyle

            val hiddenTabs = readStringSet(obj.optJSONArray("hiddenTabs"), def.hiddenTabs)
            val hiddenModes = readStringSet(obj.optJSONArray("hiddenCaseSearchModes"), def.hiddenCaseSearchModes)
            val hiddenDrawer = readStringSet(obj.optJSONArray("hiddenDrawerDestinations"), def.hiddenDrawerDestinations)
            val drawerOrder = readStringList(obj.optJSONArray("drawerOrder"), def.drawerOrder)

            sanitize(
                AppCustomizationConfig(
                    fullGeminiBrainMode = obj.optBoolean("fullGeminiBrainMode", def.fullGeminiBrainMode),
                    adaptiveMemoryEnabled = obj.optBoolean("adaptiveMemoryEnabled", def.adaptiveMemoryEnabled),
                    autoLearnPreferences = obj.optBoolean("autoLearnPreferences", def.autoLearnPreferences),
                    inlineDocxPdfPreviewEnabled = obj.optBoolean("inlineDocxPdfPreviewEnabled", def.inlineDocxPdfPreviewEnabled),
                    streamingResponsesEnabled = obj.optBoolean("streamingResponsesEnabled", def.streamingResponsesEnabled),
                    quickActionChipsEnabled = obj.optBoolean("quickActionChipsEnabled", def.quickActionChipsEnabled),
                    autoSaveChatHistory = obj.optBoolean("autoSaveChatHistory", def.autoSaveChatHistory),
                    aiPersonaStyle = persona,
                    showAiFullScreenButton = obj.optBoolean("showAiFullScreenButton", def.showAiFullScreenButton),
                    showAiHistoryControls = obj.optBoolean("showAiHistoryControls", def.showAiHistoryControls),
                    showAiVoiceButton = obj.optBoolean("showAiVoiceButton", def.showAiVoiceButton),
                    showAiAttachmentButton = obj.optBoolean("showAiAttachmentButton", def.showAiAttachmentButton),
                    showAiJudgeBanner = obj.optBoolean("showAiJudgeBanner", def.showAiJudgeBanner),
                    hiddenTabs = hiddenTabs,
                    hiddenCaseSearchModes = hiddenModes,
                    showCaseStatusLivePortalButton = obj.optBoolean("showCaseStatusLivePortalButton", def.showCaseStatusLivePortalButton),
                    smartPartyQueryCleaner = obj.optBoolean("smartPartyQueryCleaner", def.smartPartyQueryCleaner),
                    checkSavedCasesBeforeLiveLookup = obj.optBoolean("checkSavedCasesBeforeLiveLookup", def.checkSavedCasesBeforeLiveLookup),
                    smartClipboardCnrDetector = obj.optBoolean("smartClipboardCnrDetector", def.smartClipboardCnrDetector),
                    smartCivilCriminalAutoSwitch = obj.optBoolean("smartCivilCriminalAutoSwitch", def.smartCivilCriminalAutoSwitch),
                    showCauseListLivePortalButton = obj.optBoolean("showCauseListLivePortalButton", def.showCauseListLivePortalButton),
                    showCauseListQuickDateChips = obj.optBoolean("showCauseListQuickDateChips", def.showCauseListQuickDateChips),
                    showCauseListInlineSearch = obj.optBoolean("showCauseListInlineSearch", def.showCauseListInlineSearch),
                    showCauseListAiBriefButton = obj.optBoolean("showCauseListAiBriefButton", def.showCauseListAiBriefButton),
                    showMyCasesCalendarView = obj.optBoolean("showMyCasesCalendarView", def.showMyCasesCalendarView),
                    showMyCasesHolidayManager = obj.optBoolean("showMyCasesHolidayManager", def.showMyCasesHolidayManager),
                    showMyCasesGroupingToggle = obj.optBoolean("showMyCasesGroupingToggle", def.showMyCasesGroupingToggle),
                    showMyCasesBulkActions = obj.optBoolean("showMyCasesBulkActions", def.showMyCasesBulkActions),
                    showMyCasesMorningBrief = obj.optBoolean("showMyCasesMorningBrief", def.showMyCasesMorningBrief),
                    showMyCasesAdvocateTools = obj.optBoolean("showMyCasesAdvocateTools", def.showMyCasesAdvocateTools),
                    hiddenDrawerDestinations = hiddenDrawer,
                    drawerOrder = drawerOrder,
                    drawerGroupedSections = obj.optBoolean("drawerGroupedSections", def.drawerGroupedSections),
                    judicialAnimationsEnabled = obj.optBoolean("judicialAnimationsEnabled", def.judicialAnimationsEnabled),
                    richAiTablesAndColorsEnabled = obj.optBoolean("richAiTablesAndColorsEnabled", def.richAiTablesAndColorsEnabled),
                    compactChatBubbles = obj.optBoolean("compactChatBubbles", def.compactChatBubbles),
                    hapticFeedbackEnabled = obj.optBoolean("hapticFeedbackEnabled", def.hapticFeedbackEnabled),
                    developerModeEnabled = obj.optBoolean("developerModeEnabled", def.developerModeEnabled),
                    showAiToolCallBadges = obj.optBoolean("showAiToolCallBadges", def.showAiToolCallBadges),
                    showLiveDebugHud = obj.optBoolean("showLiveDebugHud", def.showLiveDebugHud),
                    verboseSyncDiagnostics = obj.optBoolean("verboseSyncDiagnostics", def.verboseSyncDiagnostics),
                    appScriptsEngineEnabled = obj.optBoolean("appScriptsEngineEnabled", def.appScriptsEngineEnabled),
                    minimalModeEnabled = obj.optBoolean("minimalModeEnabled", false),
                    preMinimalSnapshotJson = obj.optString("preMinimalSnapshotJson", "").takeIf { it.isNotBlank() },
                    configUpdatedAtMillis = obj.optLong("configUpdatedAtMillis", 0L)
                )
            )
        }.getOrNull()
    }

    private fun readStringSet(arr: JSONArray?, fallback: Set<String>): Set<String> {
        if (arr == null) return fallback
        val out = LinkedHashSet<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "").trim()
            if (s.isNotEmpty()) out.add(s)
        }
        return out
    }

    private fun readStringList(arr: JSONArray?, fallback: List<String>): List<String> {
        if (arr == null) return fallback
        val out = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "").trim()
            if (s.isNotEmpty()) out.add(s)
        }
        return out
    }
}
