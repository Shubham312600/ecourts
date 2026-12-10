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
    private val allVehicleTabNames: Set<String> = VehicleTab.entries.map { it.name }.toSet()
    private val allVehicleDrawerNames: Set<String> = VehicleDrawerDestination.entries.map { it.name }.toSet()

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

        val validHiddenVehicleTabs = config.hiddenVehicleTabs.filter { it in allVehicleTabNames }.toMutableSet()
        if (validHiddenVehicleTabs.size >= VehicleTab.entries.size) {
            validHiddenVehicleTabs.remove(VehicleTab.HOME.name)
        }
        val validHiddenVehicleDrawer = config.hiddenVehicleDrawerDestinations
            .filter { it in allVehicleDrawerNames && it != VehicleDrawerDestination.SETTINGS.name }
            .toSet()
        val normalizedVehicleOrder = normalizedVehicleDrawerOrder(config.vehicleDrawerOrder)

        return config.copy(
            hiddenTabs = validHiddenTabs,
            hiddenCaseSearchModes = validHiddenModes,
            hiddenDrawerDestinations = validHiddenDrawer,
            drawerOrder = normalizedOrder,
            hiddenVehicleTabs = validHiddenVehicleTabs,
            hiddenVehicleDrawerDestinations = validHiddenVehicleDrawer,
            vehicleDrawerOrder = normalizedVehicleOrder
        )
    }

    // --- Per-Court Live Sync Toggles (Priority: District -> Supreme -> High) ---

    fun isCourtTierSyncEnabled(config: AppCustomizationConfig, tier: CourtTier): Boolean = when (tier) {
        CourtTier.DISTRICT_COURT -> config.syncDistrictCourtEnabled
        CourtTier.SUPREME_COURT -> config.syncSupremeCourtEnabled
        CourtTier.HIGH_COURT -> config.syncHighCourtEnabled
    }

    fun setCourtTierSyncEnabled(
        config: AppCustomizationConfig,
        tier: CourtTier,
        enabled: Boolean
    ): AppCustomizationConfig {
        val now = System.currentTimeMillis()
        val updated = when (tier) {
            CourtTier.DISTRICT_COURT -> config.copy(syncDistrictCourtEnabled = enabled, configUpdatedAtMillis = now)
            CourtTier.SUPREME_COURT -> config.copy(syncSupremeCourtEnabled = enabled, configUpdatedAtMillis = now)
            CourtTier.HIGH_COURT -> config.copy(syncHighCourtEnabled = enabled, configUpdatedAtMillis = now)
        }
        return sanitize(updated)
    }

    fun enabledCourtSyncTiers(config: AppCustomizationConfig): List<CourtTier> =
        CourtTier.SYNC_PRIORITY_ORDER.filter { isCourtTierSyncEnabled(config, it) }

    fun preferredStartupSyncTier(config: AppCustomizationConfig): CourtTier? =
        enabledCourtSyncTiers(config).firstOrNull()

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

        DrawerDestination.SHORTCUT_MANAGER,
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
                syncDistrictCourtEnabled = def.syncDistrictCourtEnabled,
                syncSupremeCourtEnabled = def.syncSupremeCourtEnabled,
                syncHighCourtEnabled = def.syncHighCourtEnabled,
                hiddenTabs = config.hiddenTabs - AppTab.CASE_STATUS.name,
                hiddenCaseSearchModes = emptySet(),
                showCaseStatusLivePortalButton = def.showCaseStatusLivePortalButton,
                smartPartyQueryCleaner = def.smartPartyQueryCleaner,
                checkSavedCasesBeforeLiveLookup = def.checkSavedCasesBeforeLiveLookup,
                smartClipboardCnrDetector = def.smartClipboardCnrDetector,
                configUpdatedAtMillis = now
            )

            SettingsSection.CAUSE_LIST -> config.copy(
                syncDistrictCourtEnabled = def.syncDistrictCourtEnabled,
                syncSupremeCourtEnabled = def.syncSupremeCourtEnabled,
                syncHighCourtEnabled = def.syncHighCourtEnabled,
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

            SettingsSection.SMART_SHORTCUTS -> config.copy(
                floatingShortcutBubbleEnabled = def.floatingShortcutBubbleEnabled,
                floatingBubbleOnRightEdge = def.floatingBubbleOnRightEdge,
                floatingBubbleVerticalFraction = def.floatingBubbleVerticalFraction,
                rightDrawerSignPadAtBottom = def.rightDrawerSignPadAtBottom,
                shortcutCloudSyncEnabled = def.shortcutCloudSyncEnabled,
                launcherShortcutsSyncEnabled = def.launcherShortcutsSyncEnabled,
                quickSettingsTileMode = def.quickSettingsTileMode,
                configUpdatedAtMillis = now
            )

            SettingsSection.DRIVE_AND_VAULT,
            SettingsSection.ALARMS_AND_WIDGETS -> config.copy(configUpdatedAtMillis = now)
        }
        return sanitize(updated)
    }

    // --- eVehicle Tabs, Sidebar Drawer, Minimal Mode & Per-Section Resets ---

    fun isVehicleTabEnabled(config: AppCustomizationConfig, tab: VehicleTab): Boolean =
        tab.name !in config.hiddenVehicleTabs

    fun visibleVehicleTabs(config: AppCustomizationConfig): List<VehicleTab> {
        val list = VehicleTab.entries.filter { it.name !in config.hiddenVehicleTabs }
        return if (list.isEmpty()) listOf(VehicleTab.HOME) else list
    }

    fun canHideVehicleTab(config: AppCustomizationConfig, tab: VehicleTab): Boolean {
        if (!isVehicleTabEnabled(config, tab)) return true
        return visibleVehicleTabs(config).size > 1
    }

    fun setVehicleTabEnabled(
        config: AppCustomizationConfig,
        tab: VehicleTab,
        enabled: Boolean
    ): AppCustomizationConfig {
        if (!enabled && !canHideVehicleTab(config, tab)) return config
        val next = config.hiddenVehicleTabs.toMutableSet()
        if (enabled) next.remove(tab.name) else next.add(tab.name)
        return sanitize(config.copy(hiddenVehicleTabs = next, configUpdatedAtMillis = System.currentTimeMillis()))
    }

    fun vehicleDrawerGroupFor(dest: VehicleDrawerDestination): VehicleDrawerGroup = when (dest) {
        VehicleDrawerDestination.LIVE_CHALLAN,
        VehicleDrawerDestination.VAHAN_RC,
        VehicleDrawerDestination.PUCC_CHECK,
        VehicleDrawerDestination.VIRTUAL_COURT,
        VehicleDrawerDestination.FASTAG_HUB,
        VehicleDrawerDestination.SARATHI_DL -> VehicleDrawerGroup.LIVE_TOOLS

        VehicleDrawerDestination.DRIVING_EXAM,
        VehicleDrawerDestination.ROAD_SIGNS,
        VehicleDrawerDestination.TRAFFIC_PENALTIES,
        VehicleDrawerDestination.RTO_DIRECTORY,
        VehicleDrawerDestination.RESALE_ESTIMATOR,
        VehicleDrawerDestination.FUEL_PRICES -> VehicleDrawerGroup.RTO_REFERENCE

        VehicleDrawerDestination.VEHICLE_AI_CHAT,
        VehicleDrawerDestination.SHORTCUT_MANAGER,
        VehicleDrawerDestination.AI_MEMORY,
        VehicleDrawerDestination.APP_SCRIPTS -> VehicleDrawerGroup.AI_AUTOMATION

        VehicleDrawerDestination.SETTINGS,
        VehicleDrawerDestination.REMINDERS,
        VehicleDrawerDestination.CITY_SELECTOR,
        VehicleDrawerDestination.PROFILE -> VehicleDrawerGroup.APP_AND_SETTINGS
    }

    fun normalizedVehicleDrawerOrder(order: List<String>): List<String> {
        val seen = LinkedHashSet<String>()
        order.forEach { name ->
            if (name in allVehicleDrawerNames) seen.add(name)
        }
        DEFAULT_VEHICLE_DRAWER_ORDER.forEach { name ->
            if (name in allVehicleDrawerNames) seen.add(name)
        }
        VehicleDrawerDestination.entries.forEach { seen.add(it.name) }
        return seen.toList()
    }

    fun orderedVehicleDrawerDestinations(config: AppCustomizationConfig): List<VehicleDrawerDestination> {
        val lookup = VehicleDrawerDestination.entries.associateBy { it.name }
        return normalizedVehicleDrawerOrder(config.vehicleDrawerOrder).mapNotNull { lookup[it] }
    }

    fun isVehicleDrawerItemVisible(config: AppCustomizationConfig, dest: VehicleDrawerDestination): Boolean =
        dest == VehicleDrawerDestination.SETTINGS || dest.name !in config.hiddenVehicleDrawerDestinations

    fun visibleVehicleDrawerItems(config: AppCustomizationConfig): List<VehicleDrawerDestination> =
        orderedVehicleDrawerDestinations(config).filter { isVehicleDrawerItemVisible(config, it) }

    fun setVehicleDrawerItemVisible(
        config: AppCustomizationConfig,
        dest: VehicleDrawerDestination,
        visible: Boolean
    ): AppCustomizationConfig {
        if (dest == VehicleDrawerDestination.SETTINGS) return config
        val next = config.hiddenVehicleDrawerDestinations.toMutableSet()
        if (visible) next.remove(dest.name) else next.add(dest.name)
        return sanitize(
            config.copy(
                hiddenVehicleDrawerDestinations = next,
                configUpdatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun moveVehicleDrawerItem(
        config: AppCustomizationConfig,
        dest: VehicleDrawerDestination,
        delta: Int
    ): AppCustomizationConfig {
        if (delta == 0) return config
        val list = normalizedVehicleDrawerOrder(config.vehicleDrawerOrder).toMutableList()
        val idx = list.indexOf(dest.name)
        if (idx < 0) return config
        val targetIdx = (idx + delta).coerceIn(0, list.lastIndex)
        if (targetIdx == idx) return config
        val item = list.removeAt(idx)
        list.add(targetIdx, item)
        return sanitize(
            config.copy(
                vehicleDrawerOrder = list,
                configUpdatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun applyVehicleDrawerPreset(config: AppCustomizationConfig, preset: DrawerPreset): AppCustomizationConfig {
        val (hidden, grouped) = when (preset) {
            DrawerPreset.ORGANIZED -> DEFAULT_HIDDEN_VEHICLE_DRAWER_DESTINATIONS to true
            DrawerPreset.ESSENTIAL -> {
                val keep = setOf(
                    VehicleDrawerDestination.LIVE_CHALLAN.name,
                    VehicleDrawerDestination.VAHAN_RC.name,
                    VehicleDrawerDestination.VEHICLE_AI_CHAT.name,
                    VehicleDrawerDestination.SETTINGS.name
                )
                (allVehicleDrawerNames - keep) to false
            }
            DrawerPreset.SHOW_ALL -> emptySet<String>() to true
        }
        return sanitize(
            config.copy(
                hiddenVehicleDrawerDestinations = hidden,
                vehicleDrawerOrder = DEFAULT_VEHICLE_DRAWER_ORDER,
                vehicleDrawerGroupedSections = grouped,
                configUpdatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun setVehicleMinimalMode(config: AppCustomizationConfig, enabled: Boolean): AppCustomizationConfig {
        val now = System.currentTimeMillis()
        if (enabled) {
            if (config.vehicleMinimalModeEnabled) return config
            val snapshot = serialize(
                config.copy(vehicleMinimalModeEnabled = false, preVehicleMinimalSnapshotJson = null)
            )
            val keepDrawer = setOf(
                VehicleDrawerDestination.LIVE_CHALLAN.name,
                VehicleDrawerDestination.VAHAN_RC.name,
                VehicleDrawerDestination.VEHICLE_AI_CHAT.name,
                VehicleDrawerDestination.SETTINGS.name
            )
            return sanitize(
                config.copy(
                    vehicleMinimalModeEnabled = true,
                    preVehicleMinimalSnapshotJson = snapshot,
                    showVehicleHomeCarousel = false,
                    showVehicleHomeAiPromo = false,
                    showVehicleInsuranceHero = false,
                    showVehicleInsuranceGuides = false,
                    showGaragePodiumShowcase = false,
                    showServicesTwoWheelersGrid = false,
                    showVehicleAiHeroBanner = false,
                    showVehicleAiQuickChips = false,
                    hiddenVehicleDrawerDestinations = allVehicleDrawerNames - keepDrawer,
                    vehicleDrawerGroupedSections = false,
                    configUpdatedAtMillis = now
                )
            )
        } else {
            val snapshotJson = config.preVehicleMinimalSnapshotJson
            val restored = if (!snapshotJson.isNullOrBlank()) {
                deserialize(snapshotJson) ?: AppCustomizationConfig()
            } else {
                val def = AppCustomizationConfig()
                config.copy(
                    showVehicleHomeCarousel = def.showVehicleHomeCarousel,
                    showVehicleHomeAiPromo = def.showVehicleHomeAiPromo,
                    showVehicleInsuranceHero = def.showVehicleInsuranceHero,
                    showVehicleInsuranceGuides = def.showVehicleInsuranceGuides,
                    showGaragePodiumShowcase = def.showGaragePodiumShowcase,
                    showServicesTwoWheelersGrid = def.showServicesTwoWheelersGrid,
                    showVehicleAiHeroBanner = def.showVehicleAiHeroBanner,
                    showVehicleAiQuickChips = def.showVehicleAiQuickChips,
                    hiddenVehicleDrawerDestinations = DEFAULT_HIDDEN_VEHICLE_DRAWER_DESTINATIONS,
                    vehicleDrawerGroupedSections = true
                )
            }
            return sanitize(
                restored.copy(
                    vehicleMinimalModeEnabled = false,
                    preVehicleMinimalSnapshotJson = null,
                    configUpdatedAtMillis = now
                )
            )
        }
    }

    fun resetVehicleSection(
        config: AppCustomizationConfig,
        section: VehicleSettingsSection
    ): AppCustomizationConfig {
        val def = AppCustomizationConfig()
        val now = System.currentTimeMillis()
        val updated = when (section) {
            VehicleSettingsSection.HOME_DASHBOARD -> config.copy(
                hiddenVehicleTabs = config.hiddenVehicleTabs - VehicleTab.HOME.name,
                showVehicleHomeCarousel = def.showVehicleHomeCarousel,
                showVehicleHomePlateSearch = def.showVehicleHomePlateSearch,
                showVehicleHomeTopFeatures = def.showVehicleHomeTopFeatures,
                showVehicleHomeGarageSummary = def.showVehicleHomeGarageSummary,
                showVehicleHomeAiPromo = def.showVehicleHomeAiPromo,
                showVehicleTopBarCity = def.showVehicleTopBarCity,
                showVehicleTopBarGaragePill = def.showVehicleTopBarGaragePill,
                configUpdatedAtMillis = now
            )

            VehicleSettingsSection.INSURANCE -> config.copy(
                hiddenVehicleTabs = config.hiddenVehicleTabs - VehicleTab.INSURANCE.name,
                showVehicleInsuranceHero = def.showVehicleInsuranceHero,
                showVehicleInsuranceQuickCards = def.showVehicleInsuranceQuickCards,
                showVehicleInsuranceGaragePolicies = def.showVehicleInsuranceGaragePolicies,
                showVehicleInsuranceGuides = def.showVehicleInsuranceGuides,
                configUpdatedAtMillis = now
            )

            VehicleSettingsSection.MY_GARAGE -> config.copy(
                hiddenVehicleTabs = config.hiddenVehicleTabs - VehicleTab.MY_GARAGE.name,
                showGaragePodiumShowcase = def.showGaragePodiumShowcase,
                showGarageQuickActionPills = def.showGarageQuickActionPills,
                showGarageAlertsSubTab = def.showGarageAlertsSubTab,
                showGarageDocumentsSubTab = def.showGarageDocumentsSubTab,
                autoSyncLiveVehicleToGarage = def.autoSyncLiveVehicleToGarage,
                configUpdatedAtMillis = now
            )

            VehicleSettingsSection.SERVICES -> config.copy(
                hiddenVehicleTabs = config.hiddenVehicleTabs - VehicleTab.SERVICES.name,
                showServicesExclusiveCards = def.showServicesExclusiveCards,
                showServicesOtherTools = def.showServicesOtherTools,
                showServicesCarsGrid = def.showServicesCarsGrid,
                showServicesTwoWheelersGrid = def.showServicesTwoWheelersGrid,
                configUpdatedAtMillis = now
            )

            VehicleSettingsSection.VEHICLE_AI -> config.copy(
                hiddenVehicleTabs = config.hiddenVehicleTabs - VehicleTab.AI.name,
                showVehicleAiHeroBanner = def.showVehicleAiHeroBanner,
                showVehicleAiHistoryBar = def.showVehicleAiHistoryBar,
                showVehicleAiThinkingBar = def.showVehicleAiThinkingBar,
                showVehicleAiQuickChips = def.showVehicleAiQuickChips,
                showVehicleAiVoiceButton = def.showVehicleAiVoiceButton,
                showVehicleAiAttachmentButton = def.showVehicleAiAttachmentButton,
                showVehicleAiFullScreenButton = def.showVehicleAiFullScreenButton,
                fullGeminiBrainMode = def.fullGeminiBrainMode,
                adaptiveMemoryEnabled = def.adaptiveMemoryEnabled,
                streamingResponsesEnabled = def.streamingResponsesEnabled,
                autoSaveChatHistory = def.autoSaveChatHistory,
                showAiToolCallBadges = def.showAiToolCallBadges,
                configUpdatedAtMillis = now
            )

            VehicleSettingsSection.LIVE_PORTALS_CAPTCHA -> config.copy(
                vehicleShowCaptchaPasteButton = def.vehicleShowCaptchaPasteButton,
                vehicleShowInteractivePortalSync = def.vehicleShowInteractivePortalSync,
                vehicleAutoCacheLiveFetches = def.vehicleAutoCacheLiveFetches,
                vehicleShowVirtualCourtShortcuts = def.vehicleShowVirtualCourtShortcuts,
                vehicleAllowManualEntryFallback = def.vehicleAllowManualEntryFallback,
                configUpdatedAtMillis = now
            )

            VehicleSettingsSection.SIDEBAR_DRAWER -> config.copy(
                hiddenVehicleDrawerDestinations = DEFAULT_HIDDEN_VEHICLE_DRAWER_DESTINATIONS,
                vehicleDrawerOrder = DEFAULT_VEHICLE_DRAWER_ORDER,
                vehicleDrawerGroupedSections = true,
                configUpdatedAtMillis = now
            )

            VehicleSettingsSection.DISPLAY_ALERTS_SYSTEM -> config.copy(
                judicialAnimationsEnabled = def.judicialAnimationsEnabled,
                hapticFeedbackEnabled = def.hapticFeedbackEnabled,
                developerModeEnabled = def.developerModeEnabled,
                appScriptsEngineEnabled = def.appScriptsEngineEnabled,
                configUpdatedAtMillis = now
            )
        }
        return sanitize(updated)
    }

    fun resetAllVehicleSettings(config: AppCustomizationConfig): AppCustomizationConfig {
        val def = AppCustomizationConfig()
        return sanitize(
            config.copy(
                hiddenVehicleTabs = def.hiddenVehicleTabs,
                showVehicleHomeCarousel = def.showVehicleHomeCarousel,
                showVehicleHomePlateSearch = def.showVehicleHomePlateSearch,
                showVehicleHomeTopFeatures = def.showVehicleHomeTopFeatures,
                showVehicleHomeGarageSummary = def.showVehicleHomeGarageSummary,
                showVehicleHomeAiPromo = def.showVehicleHomeAiPromo,
                showVehicleTopBarCity = def.showVehicleTopBarCity,
                showVehicleTopBarGaragePill = def.showVehicleTopBarGaragePill,
                showVehicleInsuranceHero = def.showVehicleInsuranceHero,
                showVehicleInsuranceQuickCards = def.showVehicleInsuranceQuickCards,
                showVehicleInsuranceGaragePolicies = def.showVehicleInsuranceGaragePolicies,
                showVehicleInsuranceGuides = def.showVehicleInsuranceGuides,
                showGaragePodiumShowcase = def.showGaragePodiumShowcase,
                showGarageQuickActionPills = def.showGarageQuickActionPills,
                showGarageAlertsSubTab = def.showGarageAlertsSubTab,
                showGarageDocumentsSubTab = def.showGarageDocumentsSubTab,
                autoSyncLiveVehicleToGarage = def.autoSyncLiveVehicleToGarage,
                showServicesExclusiveCards = def.showServicesExclusiveCards,
                showServicesOtherTools = def.showServicesOtherTools,
                showServicesCarsGrid = def.showServicesCarsGrid,
                showServicesTwoWheelersGrid = def.showServicesTwoWheelersGrid,
                showVehicleAiHeroBanner = def.showVehicleAiHeroBanner,
                showVehicleAiHistoryBar = def.showVehicleAiHistoryBar,
                showVehicleAiThinkingBar = def.showVehicleAiThinkingBar,
                showVehicleAiQuickChips = def.showVehicleAiQuickChips,
                showVehicleAiVoiceButton = def.showVehicleAiVoiceButton,
                showVehicleAiAttachmentButton = def.showVehicleAiAttachmentButton,
                showVehicleAiFullScreenButton = def.showVehicleAiFullScreenButton,
                vehicleShowCaptchaPasteButton = def.vehicleShowCaptchaPasteButton,
                vehicleShowInteractivePortalSync = def.vehicleShowInteractivePortalSync,
                vehicleAutoCacheLiveFetches = def.vehicleAutoCacheLiveFetches,
                vehicleShowVirtualCourtShortcuts = def.vehicleShowVirtualCourtShortcuts,
                vehicleAllowManualEntryFallback = def.vehicleAllowManualEntryFallback,
                hiddenVehicleDrawerDestinations = DEFAULT_HIDDEN_VEHICLE_DRAWER_DESTINATIONS,
                vehicleDrawerOrder = DEFAULT_VEHICLE_DRAWER_ORDER,
                vehicleDrawerGroupedSections = true,
                vehicleMinimalModeEnabled = false,
                preVehicleMinimalSnapshotJson = null,
                configUpdatedAtMillis = System.currentTimeMillis()
            )
        )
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

            put("syncDistrictCourtEnabled", clean.syncDistrictCourtEnabled)
            put("syncSupremeCourtEnabled", clean.syncSupremeCourtEnabled)
            put("syncHighCourtEnabled", clean.syncHighCourtEnabled)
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
            put("hiddenVehicleTabs", JSONArray(clean.hiddenVehicleTabs.toList()))
            put("showVehicleHomeCarousel", clean.showVehicleHomeCarousel)
            put("showVehicleHomePlateSearch", clean.showVehicleHomePlateSearch)
            put("showVehicleHomeTopFeatures", clean.showVehicleHomeTopFeatures)
            put("showVehicleHomeGarageSummary", clean.showVehicleHomeGarageSummary)
            put("showVehicleHomeAiPromo", clean.showVehicleHomeAiPromo)
            put("showVehicleTopBarCity", clean.showVehicleTopBarCity)
            put("showVehicleTopBarGaragePill", clean.showVehicleTopBarGaragePill)
            put("showVehicleInsuranceHero", clean.showVehicleInsuranceHero)
            put("showVehicleInsuranceQuickCards", clean.showVehicleInsuranceQuickCards)
            put("showVehicleInsuranceGaragePolicies", clean.showVehicleInsuranceGaragePolicies)
            put("showVehicleInsuranceGuides", clean.showVehicleInsuranceGuides)
            put("showGaragePodiumShowcase", clean.showGaragePodiumShowcase)
            put("showGarageQuickActionPills", clean.showGarageQuickActionPills)
            put("showGarageAlertsSubTab", clean.showGarageAlertsSubTab)
            put("showGarageDocumentsSubTab", clean.showGarageDocumentsSubTab)
            put("autoSyncLiveVehicleToGarage", clean.autoSyncLiveVehicleToGarage)
            put("showServicesExclusiveCards", clean.showServicesExclusiveCards)
            put("showServicesOtherTools", clean.showServicesOtherTools)
            put("showServicesCarsGrid", clean.showServicesCarsGrid)
            put("showServicesTwoWheelersGrid", clean.showServicesTwoWheelersGrid)
            put("showVehicleAiHeroBanner", clean.showVehicleAiHeroBanner)
            put("showVehicleAiHistoryBar", clean.showVehicleAiHistoryBar)
            put("showVehicleAiThinkingBar", clean.showVehicleAiThinkingBar)
            put("showVehicleAiQuickChips", clean.showVehicleAiQuickChips)
            put("showVehicleAiVoiceButton", clean.showVehicleAiVoiceButton)
            put("showVehicleAiAttachmentButton", clean.showVehicleAiAttachmentButton)
            put("showVehicleAiFullScreenButton", clean.showVehicleAiFullScreenButton)
            put("vehicleShowCaptchaPasteButton", clean.vehicleShowCaptchaPasteButton)
            put("vehicleShowInteractivePortalSync", clean.vehicleShowInteractivePortalSync)
            put("vehicleAutoCacheLiveFetches", clean.vehicleAutoCacheLiveFetches)
            put("vehicleShowVirtualCourtShortcuts", clean.vehicleShowVirtualCourtShortcuts)
            put("vehicleAllowManualEntryFallback", clean.vehicleAllowManualEntryFallback)
            put("hiddenVehicleDrawerDestinations", JSONArray(clean.hiddenVehicleDrawerDestinations.toList()))
            put("vehicleDrawerOrder", JSONArray(clean.vehicleDrawerOrder))
            put("vehicleDrawerGroupedSections", clean.vehicleDrawerGroupedSections)
            put("vehicleMinimalModeEnabled", clean.vehicleMinimalModeEnabled)
            if (!clean.preVehicleMinimalSnapshotJson.isNullOrBlank()) {
                put("preVehicleMinimalSnapshotJson", clean.preVehicleMinimalSnapshotJson)
            }
            put("floatingShortcutBubbleEnabled", clean.floatingShortcutBubbleEnabled)
            put("floatingBubbleOnRightEdge", clean.floatingBubbleOnRightEdge)
            put("floatingBubbleVerticalFraction", clean.floatingBubbleVerticalFraction.toDouble())
            put("rightDrawerSignPadAtBottom", clean.rightDrawerSignPadAtBottom)
            put("shortcutCloudSyncEnabled", clean.shortcutCloudSyncEnabled)
            put("launcherShortcutsSyncEnabled", clean.launcherShortcutsSyncEnabled)
            put("quickSettingsTileMode", clean.quickSettingsTileMode)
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
            val hiddenVehicleTabs = readStringSet(obj.optJSONArray("hiddenVehicleTabs"), def.hiddenVehicleTabs)
            val hiddenVehicleDrawer = readStringSet(
                obj.optJSONArray("hiddenVehicleDrawerDestinations"),
                def.hiddenVehicleDrawerDestinations
            )
            val vehicleDrawerOrder = readStringList(obj.optJSONArray("vehicleDrawerOrder"), def.vehicleDrawerOrder)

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
                    syncDistrictCourtEnabled = obj.optBoolean("syncDistrictCourtEnabled", def.syncDistrictCourtEnabled),
                    syncSupremeCourtEnabled = obj.optBoolean("syncSupremeCourtEnabled", def.syncSupremeCourtEnabled),
                    syncHighCourtEnabled = obj.optBoolean("syncHighCourtEnabled", def.syncHighCourtEnabled),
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
                    preMinimalSnapshotJson = if (obj.isNull("preMinimalSnapshotJson")) {
                        null
                    } else {
                        obj.optString("preMinimalSnapshotJson", "").trim().takeIf {
                            it.isNotBlank() && !it.equals("null", ignoreCase = true)
                        }
                    },
                    hiddenVehicleTabs = hiddenVehicleTabs,
                    showVehicleHomeCarousel = obj.optBoolean("showVehicleHomeCarousel", def.showVehicleHomeCarousel),
                    showVehicleHomePlateSearch = obj.optBoolean("showVehicleHomePlateSearch", def.showVehicleHomePlateSearch),
                    showVehicleHomeTopFeatures = obj.optBoolean("showVehicleHomeTopFeatures", def.showVehicleHomeTopFeatures),
                    showVehicleHomeGarageSummary = obj.optBoolean("showVehicleHomeGarageSummary", def.showVehicleHomeGarageSummary),
                    showVehicleHomeAiPromo = obj.optBoolean("showVehicleHomeAiPromo", def.showVehicleHomeAiPromo),
                    showVehicleTopBarCity = obj.optBoolean("showVehicleTopBarCity", def.showVehicleTopBarCity),
                    showVehicleTopBarGaragePill = obj.optBoolean("showVehicleTopBarGaragePill", def.showVehicleTopBarGaragePill),
                    showVehicleInsuranceHero = obj.optBoolean("showVehicleInsuranceHero", def.showVehicleInsuranceHero),
                    showVehicleInsuranceQuickCards = obj.optBoolean("showVehicleInsuranceQuickCards", def.showVehicleInsuranceQuickCards),
                    showVehicleInsuranceGaragePolicies = obj.optBoolean("showVehicleInsuranceGaragePolicies", def.showVehicleInsuranceGaragePolicies),
                    showVehicleInsuranceGuides = obj.optBoolean("showVehicleInsuranceGuides", def.showVehicleInsuranceGuides),
                    showGaragePodiumShowcase = obj.optBoolean("showGaragePodiumShowcase", def.showGaragePodiumShowcase),
                    showGarageQuickActionPills = obj.optBoolean("showGarageQuickActionPills", def.showGarageQuickActionPills),
                    showGarageAlertsSubTab = obj.optBoolean("showGarageAlertsSubTab", def.showGarageAlertsSubTab),
                    showGarageDocumentsSubTab = obj.optBoolean("showGarageDocumentsSubTab", def.showGarageDocumentsSubTab),
                    autoSyncLiveVehicleToGarage = obj.optBoolean("autoSyncLiveVehicleToGarage", def.autoSyncLiveVehicleToGarage),
                    showServicesExclusiveCards = obj.optBoolean("showServicesExclusiveCards", def.showServicesExclusiveCards),
                    showServicesOtherTools = obj.optBoolean("showServicesOtherTools", def.showServicesOtherTools),
                    showServicesCarsGrid = obj.optBoolean("showServicesCarsGrid", def.showServicesCarsGrid),
                    showServicesTwoWheelersGrid = obj.optBoolean("showServicesTwoWheelersGrid", def.showServicesTwoWheelersGrid),
                    showVehicleAiHeroBanner = obj.optBoolean("showVehicleAiHeroBanner", def.showVehicleAiHeroBanner),
                    showVehicleAiHistoryBar = obj.optBoolean("showVehicleAiHistoryBar", def.showVehicleAiHistoryBar),
                    showVehicleAiThinkingBar = obj.optBoolean("showVehicleAiThinkingBar", def.showVehicleAiThinkingBar),
                    showVehicleAiQuickChips = obj.optBoolean("showVehicleAiQuickChips", def.showVehicleAiQuickChips),
                    showVehicleAiVoiceButton = obj.optBoolean("showVehicleAiVoiceButton", def.showVehicleAiVoiceButton),
                    showVehicleAiAttachmentButton = obj.optBoolean("showVehicleAiAttachmentButton", def.showVehicleAiAttachmentButton),
                    showVehicleAiFullScreenButton = obj.optBoolean("showVehicleAiFullScreenButton", def.showVehicleAiFullScreenButton),
                    vehicleShowCaptchaPasteButton = obj.optBoolean("vehicleShowCaptchaPasteButton", def.vehicleShowCaptchaPasteButton),
                    vehicleShowInteractivePortalSync = obj.optBoolean("vehicleShowInteractivePortalSync", def.vehicleShowInteractivePortalSync),
                    vehicleAutoCacheLiveFetches = obj.optBoolean("vehicleAutoCacheLiveFetches", def.vehicleAutoCacheLiveFetches),
                    vehicleShowVirtualCourtShortcuts = obj.optBoolean("vehicleShowVirtualCourtShortcuts", def.vehicleShowVirtualCourtShortcuts),
                    vehicleAllowManualEntryFallback = obj.optBoolean("vehicleAllowManualEntryFallback", def.vehicleAllowManualEntryFallback),
                    hiddenVehicleDrawerDestinations = hiddenVehicleDrawer,
                    vehicleDrawerOrder = vehicleDrawerOrder,
                    vehicleDrawerGroupedSections = obj.optBoolean("vehicleDrawerGroupedSections", def.vehicleDrawerGroupedSections),
                    vehicleMinimalModeEnabled = obj.optBoolean("vehicleMinimalModeEnabled", false),
                    preVehicleMinimalSnapshotJson = if (obj.isNull("preVehicleMinimalSnapshotJson")) {
                        null
                    } else {
                        obj.optString("preVehicleMinimalSnapshotJson", "").trim().takeIf {
                            it.isNotBlank() && !it.equals("null", ignoreCase = true)
                        }
                    },
                    floatingShortcutBubbleEnabled = obj.optBoolean("floatingShortcutBubbleEnabled", def.floatingShortcutBubbleEnabled),
                    floatingBubbleOnRightEdge = obj.optBoolean("floatingBubbleOnRightEdge", def.floatingBubbleOnRightEdge),
                    floatingBubbleVerticalFraction = obj.optDouble("floatingBubbleVerticalFraction", def.floatingBubbleVerticalFraction.toDouble()).toFloat().coerceIn(0.12f, 0.88f),
                    rightDrawerSignPadAtBottom = obj.optBoolean("rightDrawerSignPadAtBottom", def.rightDrawerSignPadAtBottom),
                    shortcutCloudSyncEnabled = obj.optBoolean("shortcutCloudSyncEnabled", def.shortcutCloudSyncEnabled),
                    launcherShortcutsSyncEnabled = obj.optBoolean("launcherShortcutsSyncEnabled", def.launcherShortcutsSyncEnabled),
                    quickSettingsTileMode = if (obj.isNull("quickSettingsTileMode")) {
                        def.quickSettingsTileMode
                    } else {
                        obj.optString("quickSettingsTileMode", def.quickSettingsTileMode)
                            .trim()
                            .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                            ?: def.quickSettingsTileMode
                    },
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
