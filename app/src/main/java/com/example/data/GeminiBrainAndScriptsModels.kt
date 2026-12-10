package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Adaptive Gemini Brain response persona styles selectable in Settings, Memory Bank, or via AI chat.
 */
enum class AiPersonaStyle(val label: String, val shortHint: String, val systemDirective: String) {
    ADVOCATE_PRO(
        label = "Advocate Pro",
        shortHint = "Sharp courtroom style, statutory citations & tables",
        systemDirective = "Respond as a Senior Indian High Court Advocate: crisp courtroom terminology, accurate BNS/BNSS/BSA & IPC/CrPC/CPC citations, structured Markdown tables, and ready-to-file precision."
    ),
    SIMPLE_LITIGANT(
        label = "Simple & Clear",
        shortHint = "Plain English with every legal term explained simply",
        systemDirective = "Explain everything in crystal-clear, everyday plain English suitable for a litigant. Avoid jargon or immediately explain every legal term in 1 short sentence."
    ),
    EXECUTIVE_BRIEF(
        label = "Executive Brief",
        shortHint = "Ultra-concise bullet points & action items",
        systemDirective = "Be ultra-concise and action-oriented. Lead with the exact answer or date in 1 line, followed by tight bullet points or a compact table."
    ),
    DEEP_RESEARCH(
        label = "Deep Research",
        shortHint = "Comprehensive legal & general reasoning with precedents",
        systemDirective = "Provide thorough, deeply reasoned analysis covering statutory provisions, procedural nuances, landmark principles, practical strategy, and step-by-step checklists."
    ),
    HINGLISH_BILINGUAL(
        label = "English + Hindi",
        shortHint = "Bilingual explanations for easy client sharing",
        systemDirective = "Give every key explanation in clear English followed by a concise Hindi/Hinglish summary so it can be shared directly with clients."
    )
}

enum class AiMemoryCategory(val label: String) {
    PREFERENCE("Preference"),
    IDENTITY("Identity & Chamber"),
    COURT_JURISDICTION("Court & Jurisdiction"),
    STYLE_RULE("AI Style Rule"),
    CASE_FACT("Case & Client Fact"),
    WORKFLOW("Workflow Rule")
}

/**
 * Persistent long-term memory item stored for the Gemini Brain so preferences, advocate identity,
 * drafting rules, and user instructions adaptively persist across sessions.
 */
data class AiMemoryItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val category: AiMemoryCategory = AiMemoryCategory.PREFERENCE,
    val isPinned: Boolean = false,
    val isActive: Boolean = true,
    val source: String = "USER", // "USER", "AI", or "AUTO"
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

val DEFAULT_DRAWER_ORDER: List<String> = listOf(
    DrawerDestination.LEGAL_DRAFTING.name,
    DrawerDestination.LAW_CONVERTER.name,
    DrawerDestination.LIMITATION_CALCULATOR.name,
    DrawerDestination.COURT_COMPLEX_LOCATOR.name,
    DrawerDestination.SHORTCUT_MANAGER.name,
    DrawerDestination.AI_MEMORY.name,
    DrawerDestination.APP_SCRIPTS.name,
    DrawerDestination.IMPORT.name,
    DrawerDestination.EXPORT.name,
    DrawerDestination.SETTINGS.name,
    DrawerDestination.PERSONALIZE.name,
    DrawerDestination.HELP.name,
    DrawerDestination.PRIVACY_POLICY.name,
    DrawerDestination.DISCLAIMER.name,
    DrawerDestination.CONTACT_US.name,
    DrawerDestination.MORE.name
)

val DEFAULT_HIDDEN_DRAWER_DESTINATIONS: Set<String> = setOf(
    DrawerDestination.PERSONALIZE.name,
    DrawerDestination.PRIVACY_POLICY.name,
    DrawerDestination.DISCLAIMER.name,
    DrawerDestination.CONTACT_US.name,
    DrawerDestination.MORE.name
)

enum class DrawerGroup(val label: String) {
    ADVOCATE_TOOLS("Advocate Tools"),
    AI_AUTOMATION("AI & Automation"),
    DATA_AND_BACKUP("Data & Backup"),
    APP_AND_INFO("App & Info")
}

enum class DrawerPreset(val label: String, val subtitle: String) {
    ORGANIZED("Organized (Recommended)", "Core advocate tools, AI studio & Settings neatly grouped"),
    ESSENTIAL("Essential Only", "Ultra-clean sidebar with Legal Drafting, Law Converter & Settings"),
    SHOW_ALL("Show All Items", "Display every sidebar destination grouped by category")
}

enum class SettingsSection(val title: String, val subtitle: String) {
    AI_CHAT("AI Assistant", "Banner, controls, voice, persona & Gemini Brain"),
    CASE_STATUS("Case Status", "Search modes, CNR detector & live portal shortcut"),
    CAUSE_LIST("Cause List", "Auto-switch, quick date chips, search & AI brief"),
    MY_CASES("My Cases", "Calendar view, holidays, morning brief & bulk tools"),
    SIDEBAR_DRAWER("Sidebar & Drawer", "Presets, section headers, visibility & item order"),
    DRIVE_AND_VAULT("Google Drive & Vault", "Cloud backup, Error 403 fix, local folder & JSON"),
    ALARMS_AND_WIDGETS("Alarms & Widgets", "Automatic hearing alarms & 5 home screen widgets"),
    SMART_SHORTCUTS("Smart Shortcuts", "Floating dock, Command Palette, cloud sync & Quick Tile"),
    THEME_AND_DISPLAY("Theme & Display", "Light/Dark mode, low-glare PDF, font size & motion"),
    SCRIPTS_MEMORY_DEV("AI Engine, Scripts & Dev", "Personal Gemini key, memory, extensions & debug HUD")
}

/**
 * Master App Customization & Developer/Debug Toggle Configuration.
 * Every single toggle directly controls live app features, UI motion, AI behavior, and debug telemetry.
 */
data class AppCustomizationConfig(
    // 1. Gemini Brain & AI Intelligence
    val fullGeminiBrainMode: Boolean = true,
    val adaptiveMemoryEnabled: Boolean = true,
    val autoLearnPreferences: Boolean = true,
    val inlineDocxPdfPreviewEnabled: Boolean = true,
    val streamingResponsesEnabled: Boolean = true,
    val quickActionChipsEnabled: Boolean = true,
    val autoSaveChatHistory: Boolean = true,
    val aiPersonaStyle: AiPersonaStyle = AiPersonaStyle.ADVOCATE_PRO,
    val showAiFullScreenButton: Boolean = true,
    val showAiHistoryControls: Boolean = true,
    val showAiVoiceButton: Boolean = true,
    val showAiAttachmentButton: Boolean = true,
    val showAiJudgeBanner: Boolean = true,

    // 2. Court, Tabs & Smart Automation
    val syncDistrictCourtEnabled: Boolean = true,
    val syncSupremeCourtEnabled: Boolean = true,
    val syncHighCourtEnabled: Boolean = true,
    val hiddenTabs: Set<String> = emptySet(),
    val hiddenCaseSearchModes: Set<String> = emptySet(),
    val showCaseStatusLivePortalButton: Boolean = true,
    val smartCivilCriminalAutoSwitch: Boolean = true,
    val smartPartyQueryCleaner: Boolean = true,
    val checkSavedCasesBeforeLiveLookup: Boolean = true,
    val smartClipboardCnrDetector: Boolean = true,
    val showCauseListLivePortalButton: Boolean = true,
    val showCauseListQuickDateChips: Boolean = true,
    val showCauseListInlineSearch: Boolean = true,
    val showCauseListAiBriefButton: Boolean = true,
    val showMyCasesCalendarView: Boolean = true,
    val showMyCasesHolidayManager: Boolean = true,
    val showMyCasesGroupingToggle: Boolean = true,
    val showMyCasesBulkActions: Boolean = true,
    val showMyCasesMorningBrief: Boolean = true,
    val showMyCasesAdvocateTools: Boolean = true,

    // 3. Sidebar Drawer & Minimal Mode
    val hiddenDrawerDestinations: Set<String> = DEFAULT_HIDDEN_DRAWER_DESTINATIONS,
    val drawerOrder: List<String> = DEFAULT_DRAWER_ORDER,
    val drawerGroupedSections: Boolean = true,
    val minimalModeEnabled: Boolean = false,
    val preMinimalSnapshotJson: String? = null,
    val configUpdatedAtMillis: Long = 0L,

    // 4. UI, Visuals & Motion
    val judicialAnimationsEnabled: Boolean = true,
    val richAiTablesAndColorsEnabled: Boolean = true,
    val compactChatBubbles: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,

    // 5. Developer & Debug Mode
    val developerModeEnabled: Boolean = false,
    val showAiToolCallBadges: Boolean = true,
    val showLiveDebugHud: Boolean = false,
    val verboseSyncDiagnostics: Boolean = false,
    val appScriptsEngineEnabled: Boolean = true,

    // 6. eVehicle Workspace — Tabs, Sections, AI, Live Portals & Left Drawer
    val hiddenVehicleTabs: Set<String> = emptySet(),
    val showVehicleHomeCarousel: Boolean = true,
    val showVehicleHomePlateSearch: Boolean = true,
    val showVehicleHomeTopFeatures: Boolean = true,
    val showVehicleHomeGarageSummary: Boolean = true,
    val showVehicleHomeAiPromo: Boolean = true,
    val showVehicleTopBarCity: Boolean = true,
    val showVehicleTopBarGaragePill: Boolean = true,
    val showVehicleInsuranceHero: Boolean = true,
    val showVehicleInsuranceQuickCards: Boolean = true,
    val showVehicleInsuranceGaragePolicies: Boolean = true,
    val showVehicleInsuranceGuides: Boolean = true,
    val showGaragePodiumShowcase: Boolean = true,
    val showGarageQuickActionPills: Boolean = true,
    val showGarageAlertsSubTab: Boolean = true,
    val showGarageDocumentsSubTab: Boolean = true,
    val autoSyncLiveVehicleToGarage: Boolean = true,
    val showServicesExclusiveCards: Boolean = true,
    val showServicesOtherTools: Boolean = true,
    val showServicesCarsGrid: Boolean = true,
    val showServicesTwoWheelersGrid: Boolean = true,
    val showVehicleAiHeroBanner: Boolean = true,
    val showVehicleAiHistoryBar: Boolean = true,
    val showVehicleAiThinkingBar: Boolean = true,
    val showVehicleAiQuickChips: Boolean = true,
    val showVehicleAiVoiceButton: Boolean = true,
    val showVehicleAiAttachmentButton: Boolean = true,
    val showVehicleAiFullScreenButton: Boolean = true,
    val vehicleShowCaptchaPasteButton: Boolean = true,
    val vehicleShowInteractivePortalSync: Boolean = true,
    val vehicleAutoCacheLiveFetches: Boolean = true,
    val vehicleShowVirtualCourtShortcuts: Boolean = true,
    val vehicleAllowManualEntryFallback: Boolean = true,
    val hiddenVehicleDrawerDestinations: Set<String> = DEFAULT_HIDDEN_VEHICLE_DRAWER_DESTINATIONS,
    val vehicleDrawerOrder: List<String> = DEFAULT_VEHICLE_DRAWER_ORDER,
    val vehicleDrawerGroupedSections: Boolean = true,
    val vehicleMinimalModeEnabled: Boolean = false,
    val preVehicleMinimalSnapshotJson: String? = null,

    // 7. Smart Shortcuts Suite (v4.2.0) — Right Drawer, Hand-Drawn Signs, Launcher Sync, Cloud Sync & Quick Tile
    val floatingShortcutBubbleEnabled: Boolean = true,
    val floatingBubbleOnRightEdge: Boolean = true,
    val floatingBubbleVerticalFraction: Float = 0.72f,
    val rightDrawerSignPadAtBottom: Boolean = false,
    val shortcutCloudSyncEnabled: Boolean = true,
    val launcherShortcutsSyncEnabled: Boolean = true,
    val quickSettingsTileMode: String = "COMMAND_PALETTE"
)

const val EXTENSION_ENGINE_API_VERSION = "2.0"
const val EXTENSION_SCHEMA_VERSION_CURRENT = 2

/**
 * Granular capability permissions for eCourts AI Scripts & Extensions Engine 2.0.
 * Extensions must only request the capabilities they actually use; users can grant or revoke individually.
 */
enum class ExtensionPermission(
    val label: String,
    val description: String,
    val isSensitive: Boolean = false
) {
    SCREEN_READ(
        label = "Read Active Screen",
        description = "Read visible text, case numbers, dates, and tab metadata inside eCourts AI."
    ),
    IMAGE_READ(
        label = "Read App Images",
        description = "Access authorized user-attached document images (never CAPTCHA images or other apps).",
        isSensitive = true
    ),
    OCR_PROCESS(
        label = "On-Device OCR",
        description = "Run local ML Kit text recognition on authorized app-owned document images.",
        isSensitive = true
    ),
    APP_INPUT_WRITE(
        label = "Populate App Inputs",
        description = "Suggest or populate non-CAPTCHA search/prompt fields with explicit user confirmation.",
        isSensitive = true
    ),
    NOTIFICATION_DISPLAY(
        label = "Display Alerts & UI",
        description = "Show in-app snackbars, confirmation prompts, and custom UI shortcut buttons."
    ),
    CASE_DATA_READ(
        label = "Read Case & Cause List Data",
        description = "Read saved case summaries, hearing dates, and loaded cause list counts."
    ),
    REMINDER_CREATE(
        label = "Create Reminders",
        description = "Schedule court hearing or preparation reminders inside the app."
    ),
    AI_REQUEST(
        label = "Run Gemini AI Tasks",
        description = "Dispatch prompts or append custom instructions to the in-app Gemini Brain."
    ),
    NETWORK_STATUS_READ(
        label = "Read Network Status",
        description = "Observe online/offline connectivity state inside eCourts AI."
    )
}

/**
 * Execution & reliability tuning parameters for v2 extension workflows.
 */
data class ExtensionConfiguration(
    val timeoutMs: Long = 15_000L,
    val maxRetries: Int = 0,
    val retryDelayMs: Long = 500L,
    val debounceMs: Long = 350L,
    val priority: Int = 50,
    val customSettings: Map<String, String> = emptyMap()
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("timeoutMs", timeoutMs.coerceIn(1_000L, 120_000L))
        put("maxRetries", maxRetries.coerceIn(0, 5))
        put("retryDelayMs", retryDelayMs.coerceIn(100L, 10_000L))
        put("debounceMs", debounceMs.coerceIn(0L, 10_000L))
        put("priority", priority.coerceIn(0, 100))
        if (customSettings.isNotEmpty()) {
            val cs = JSONObject()
            customSettings.forEach { (k, v) -> cs.put(k, v) }
            put("customSettings", cs)
        }
    }

    companion object {
        fun fromJsonObject(obj: JSONObject?): ExtensionConfiguration {
            if (obj == null) return ExtensionConfiguration()
            val customMap = linkedMapOf<String, String>()
            val cs = obj.optJSONObject("customSettings")
            if (cs != null) {
                val keys = cs.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    customMap[k] = cs.optString(k)
                }
            }
            return ExtensionConfiguration(
                timeoutMs = obj.optLong("timeoutMs", 15_000L).coerceIn(1_000L, 120_000L),
                maxRetries = obj.optInt("maxRetries", 0).coerceIn(0, 5),
                retryDelayMs = obj.optLong("retryDelayMs", 500L).coerceIn(100L, 10_000L),
                debounceMs = obj.optLong("debounceMs", 350L).coerceIn(0L, 10_000L),
                priority = obj.optInt("priority", 50).coerceIn(0, 100),
                customSettings = customMap
            )
        }
    }
}

/**
 * Events inside eCourts AI that can trigger Chrome-extension-style App Scripts automatically.
 * Preserves all v1 enum identifiers for strict backward compatibility while adding v2 lifecycle events.
 */
enum class ScriptTriggerEvent(val label: String, val badge: String, val description: String) {
    MANUAL_QUICK_BUTTON(
        label = "Manual / AI Quick Chip",
        badge = "Quick Action",
        description = "Adds a 1-tap extension chip inside AI Chat and Scripts Studio."
    ),
    ON_APP_LAUNCH(
        label = "On App Launch",
        badge = "App Launch",
        description = "Runs automatically when eCourts AI starts."
    ),
    ON_TAB_SWITCH(
        label = "On Tab Switch",
        badge = "Tab Switch",
        description = "Triggers whenever you switch between AI, Case Status, Cause List, and My Cases."
    ),
    ON_TAB_CHANGED(
        label = "On Tab Changed (v2)",
        badge = "Tab Changed",
        description = "Fires reliably whenever the active bottom navigation tab changes."
    ),
    ON_BEFORE_AI_PROMPT(
        label = "Before AI Prompt",
        badge = "Prompt Hook",
        description = "Injects custom instructions or rules into Gemini Brain before answering."
    ),
    ON_AI_PROMPT(
        label = "On AI Prompt (v2)",
        badge = "AI Prompt",
        description = "Fires whenever a prompt is submitted to the in-app Gemini assistant."
    ),
    ON_AFTER_AI_RESPONSE(
        label = "After AI Reply",
        badge = "Post-AI Hook",
        description = "Triggers follow-up actions automatically after Gemini finishes replying."
    ),
    ON_AI_RESPONSE(
        label = "On AI Response (v2)",
        badge = "AI Response",
        description = "Fires when a Gemini AI response completes."
    ),
    ON_CASE_SAVED(
        label = "When Case Saved",
        badge = "Case Saved",
        description = "Fires automatically whenever a new case is added to My Cases."
    ),
    ON_CASE_UPDATED(
        label = "When Case Updated",
        badge = "Case Updated",
        description = "Fires automatically when an existing saved case is updated."
    ),
    ON_CAUSE_LIST_LOADED(
        label = "When Cause List Loads",
        badge = "Cause List",
        description = "Fires immediately after live eCourts Cause List entries finish syncing."
    ),
    ON_CAUSE_LIST_REFRESHED(
        label = "When Cause List Refreshes",
        badge = "List Refresh",
        description = "Fires whenever an already-loaded Cause List is refreshed with updated entries."
    ),
    ON_CIVIL_CRIMINAL_SWITCH(
        label = "On Civil / Criminal Switch",
        badge = "Court Switch",
        description = "Fires whenever the Civil/Criminal Cause List switches courts."
    ),
    ON_SCREEN_CHANGE(
        label = "When Screen View Changes",
        badge = "Screen Watch",
        description = "Reads the active screen view automatically whenever content or tabs change."
    ),
    ON_SCREEN_CHANGED(
        label = "On Screen Changed (v2)",
        badge = "Screen Changed",
        description = "Fires whenever the active screen, drawer tool, or case history view changes."
    ),
    ON_TEXT_MATCH_ON_SCREEN(
        label = "When Screen Text Matches",
        badge = "Screen Match",
        description = "Auto-triggers whenever the live screen contains your condition keyword or pattern."
    ),
    ON_CAPTCHA_LOADED(
        label = "On CAPTCHA Ready (Lifecycle)",
        badge = "CAPTCHA Ready",
        description = "Notifies extensions that a portal CAPTCHA is ready for manual human entry (image/text protected)."
    ),
    ON_CAPTCHA_REFRESHED(
        label = "On CAPTCHA Refreshed (Lifecycle)",
        badge = "CAPTCHA Refresh",
        description = "Notifies extensions that the portal CAPTCHA was refreshed for manual human entry."
    ),
    ON_SEARCH_STARTED(
        label = "On Search Started",
        badge = "Search Start",
        description = "Fires when a live Case Status or Cause List search begins."
    ),
    ON_SEARCH_COMPLETED(
        label = "On Search Completed",
        badge = "Search Done",
        description = "Fires when a live Case Status or Cause List search returns results."
    ),
    ON_SEARCH_FAILED(
        label = "On Search Failed",
        badge = "Search Error",
        description = "Fires when a live search fails due to network or portal errors."
    ),
    ON_INPUT_CHANGED(
        label = "On Search Input Changed",
        badge = "Input Watch",
        description = "Fires (debounced) when non-CAPTCHA search query inputs change."
    ),
    ON_NETWORK_STATUS_CHANGED(
        label = "On Network Status Changed",
        badge = "Network Watch",
        description = "Fires whenever device internet connectivity transitions between online and offline."
    ),
    ON_TIMER_INTERVAL(
        label = "Auto-Run Interval",
        badge = "Auto Timer",
        description = "Runs automatically on a periodic schedule while the app is open."
    ),
    ON_INTERVAL_TIMER(
        label = "Interval Timer",
        badge = "Interval",
        description = "Runs periodically on the configured interval in seconds."
    ),
    ON_SCREEN_DATA_CHANGED(
        label = "On Screen Data Changed",
        badge = "Screen Data",
        description = "Fires when structured data on the active screen updates."
    ),
    ON_SEARCH_RESULTS_LOADED(
        label = "On Search Results Loaded",
        badge = "Results Ready",
        description = "Fires when Case Status or live search results finish loading."
    ),
    ON_CASE_OPENED(
        label = "On Case Opened",
        badge = "Case Opened",
        description = "Fires whenever you open a case history detail screen."
    ),
    CUSTOM_RULE_MATCH(
        label = "Custom Rule Match",
        badge = "Custom Rule",
        description = "Fires whenever custom screen text, regex, or field selector rules match."
    );

    /**
     * Returns equivalent event aliases so both legacy v1 triggers and v2 triggers fire seamlessly.
     */
    fun equivalentTriggers(): Set<ScriptTriggerEvent> = when (this) {
        ON_TAB_SWITCH, ON_TAB_CHANGED -> setOf(ON_TAB_SWITCH, ON_TAB_CHANGED)
        ON_SCREEN_CHANGE, ON_SCREEN_CHANGED -> setOf(ON_SCREEN_CHANGE, ON_SCREEN_CHANGED)
        ON_BEFORE_AI_PROMPT, ON_AI_PROMPT -> setOf(ON_BEFORE_AI_PROMPT, ON_AI_PROMPT)
        ON_AFTER_AI_RESPONSE, ON_AI_RESPONSE -> setOf(ON_AFTER_AI_RESPONSE, ON_AI_RESPONSE)
        else -> setOf(this)
    }
}

/**
 * Placement zones where an App Extension Script can inject real interactive buttons into the UI.
 */
enum class DynamicUiButtonPlacement(val label: String) {
    AI_QUICK_BAR("AI Quick Bar"),
    FLOATING_DOCK("Floating App Dock"),
    SCREEN_HEADER("Top Screen Bar")
}

data class InjectedUiButton(
    val id: String = UUID.randomUUID().toString(),
    val scriptId: String,
    val label: String,
    val actionPayload: String,
    val placement: DynamicUiButtonPlacement = DynamicUiButtonPlacement.FLOATING_DOCK,
    val iconTag: String = "bolt"
)

enum class ScriptUiTarget(val label: String) {
    ALL_SCREENS("All Screens"),
    AI_CHAT("AI Assistant"),
    CASE_STATUS("Case Status"),
    CAUSE_LIST("Cause List"),
    MY_CASES("My Cases"),
    CASE_HISTORY("Case History"),
    VEHICLE_HUB("eVehicle Hub"),
    DRAWER_TOOL("Tools & Settings")
}

data class ScriptTriggerCondition(
    val targetScreen: ScriptUiTarget = ScriptUiTarget.ALL_SCREENS,
    val textContains: String = "",
    val regexPattern: String = "",
    val fieldPath: String = "",
    val fieldEquals: String = "",
    val cooldownSeconds: Int = 5,
    val intervalSeconds: Int = 60
) {
    fun hasCustomFilter(): Boolean =
        targetScreen != ScriptUiTarget.ALL_SCREENS ||
            textContains.isNotBlank() ||
            regexPattern.isNotBlank() ||
            fieldPath.isNotBlank()
}

data class ScriptUiButtonConfig(
    val id: String = UUID.randomUUID().toString(),
    val scriptId: String = "",
    val label: String = "Run Script",
    val iconTag: String = "bolt",
    val accentHex: String = "#1D4ED8",
    val targetScreen: ScriptUiTarget = ScriptUiTarget.ALL_SCREENS,
    val actionCode: String = "",
    val isRuntimeDynamic: Boolean = false
)

data class ScriptResultPopup(
    val title: String,
    val content: String,
    val scriptName: String
)

fun parseScriptUiButtonObject(obj: JSONObject, fallbackScriptId: String = ""): ScriptUiButtonConfig {
    val targetRaw = obj.optString("targetScreen", obj.optString("screen", "ALL_SCREENS")).trim()
    val target = ScriptUiTarget.entries.firstOrNull { it.name.equals(targetRaw, ignoreCase = true) }
        ?: ScriptUiTarget.ALL_SCREENS
    return ScriptUiButtonConfig(
        id = obj.optString("id").trim().ifBlank { UUID.randomUUID().toString() },
        scriptId = obj.optString("scriptId").trim().ifBlank { fallbackScriptId },
        label = obj.optString("label", obj.optString("text", "Action")).trim().ifBlank { "Action" },
        iconTag = obj.optString("icon", obj.optString("iconTag", "bolt")).trim().ifBlank { "bolt" },
        accentHex = obj.optString("accentHex", obj.optString("color", "#1D4ED8")).trim().ifBlank { "#1D4ED8" },
        targetScreen = target,
        actionCode = obj.optString("actionCode", obj.optString("onClick", obj.optString("prompt", ""))).trim(),
        isRuntimeDynamic = obj.optBoolean("isRuntimeDynamic", false)
    )
}

/**
 * Live structured snapshot of everything currently visible on screen so scripts can read
 * and select specific information (CNRs, Case Numbers, Dates, Parties, Cause List rows, AI replies).
 */
data class ScreenViewSnapshot(
    val activeScreenName: String = "AI Command Center",
    val activeTabName: String = "AI",
    val courtHeader: String = "",
    val visibleText: String = "",
    val cnrNumbers: List<String> = emptyList(),
    val caseNumbers: List<String> = emptyList(),
    val dates: List<String> = emptyList(),
    val parties: List<String> = emptyList(),
    val causeListSummary: String = "",
    val latestAiReply: String = "",
    val capturedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Safe sandboxed actions that an App Extension Script can execute inside eCourts AI.
 * Preserves all 12 v1 actions and adds 13 Engine 2.0 modular actions.
 */
enum class ScriptActionType(
    val label: String,
    val param1Hint: String,
    val param2Hint: String = "",
    val param3Hint: String = ""
) {
    // --- Existing v1 Actions (100% preserved) ---
    RUN_AI_PROMPT(
        label = "Run Gemini AI Task",
        param1Hint = "AI prompt template (supports {{today}}, {{court}}, {{screen_selected}}, {{ocr_result}}, {{saved_count}})"
    ),
    RUN_CUSTOM_CODE(
        label = "Run Custom Script Code",
        param1Hint = "Mini-script DSL: let c = screen.select(\"CNR_NUMBERS\"); ui.toast(c); ai.ask(\"Analyze \" + c)"
    ),
    READ_SCREEN_SELECT(
        label = "Read & Select Screen Info",
        param1Hint = "Selector: CNR_NUMBERS, CASE_NUMBERS, NEXT_DATES, PARTIES, CAUSE_LIST_ROWS, LATEST_AI_REPLY, ALL_TEXT, REGEX:<pat>, CONTAINS:<word>",
        param2Hint = "Variable name (default: screen_selected)"
    ),
    ADD_UI_BUTTON(
        label = "Add Custom UI Button",
        param1Hint = "Button label (e.g. 'Extract CNRs')",
        param2Hint = "Placement: FLOATING_DOCK, AI_QUICK_BAR, or SCREEN_HEADER",
        param3Hint = "Action code or AI prompt to run on tap"
    ),
    APPEND_PROMPT_INSTRUCTION(
        label = "Inject AI Brain Rule",
        param1Hint = "Instruction appended to Gemini (e.g. 'Always add a short Hindi summary at the end.')"
    ),
    CREATE_REMINDER(
        label = "Auto-Create Reminder",
        param1Hint = "Reminder title (e.g. 'Prepare file for {{case_number}}')",
        param2Hint = "Date ISO or offset (e.g. 'TODAY', 'TOMORROW', 'HEARING_MINUS_1', or '2026-12-10')",
        param3Hint = "Time 24h (e.g. '09:00')"
    ),
    REMEMBER_FACT(
        label = "Save to Gemini Memory",
        param1Hint = "Memory title",
        param2Hint = "Memory content / preference"
    ),
    NAVIGATE_TAB(
        label = "Navigate to Tab",
        param1Hint = "AI, CASE_STATUS, CAUSE_LIST, or MY_CASES"
    ),
    SWITCH_COURT_TIER(
        label = "Switch Court Tier",
        param1Hint = "DISTRICT_COURT or HIGH_COURT"
    ),
    TOGGLE_SETTING(
        label = "Toggle App Setting",
        param1Hint = "Setting key (e.g. developerMode, animations, richTables, smartAutoSwitch, debugHud)",
        param2Hint = "true or false"
    ),
    SHOW_ALERT_BANNER(
        label = "Show In-App Alert",
        param1Hint = "Message text (supports {{court}}, {{screen_selected}}, {{ocr_result}}, {{case_number}}, {{saved_count}})"
    ),
    SUMMARIZE_CAUSE_LIST(
        label = "AI Summarize Cause List",
        param1Hint = "Optional focus instruction (e.g. 'Highlight criminal bail & evidence stages')"
    ),

    // --- New Engine 2.0 Modular Actions ---
    READ_IMAGE(
        label = "Read App or Screen Image",
        param1Hint = "Source: SCREEN_VIEW (active screen, CAPTCHA masked), LATEST_ATTACHMENT, or ATTACHMENT_INDEX:0",
        param2Hint = "Output variable prefix (default: image)"
    ),
    CAPTURE_SCREEN_OCR(
        label = "Live Screen Image OCR",
        param1Hint = "Preprocess preset: DOCUMENT_ENHANCE, GRAYSCALE_HIGH_CONTRAST, or RAW (CAPTCHA masked)",
        param2Hint = "Max attempts (1-3, default 1)",
        param3Hint = "Output variable (default: screen_ocr_text)"
    ),
    OCR_PREPROCESS_IMAGE(
        label = "Preprocess Document Image",
        param1Hint = "Preset: DOCUMENT_ENHANCE, GRAYSCALE_HIGH_CONTRAST, SCALE_2X, or DENOISE",
        param2Hint = "Contrast factor (e.g. 1.35)",
        param3Hint = "Scale factor (e.g. 1.5)"
    ),
    OCR_RECOGNIZE(
        label = "Run Local ML Kit OCR",
        param1Hint = "Source: SCREEN_VIEW, LATEST_ATTACHMENT, or PREPROCESSED (local on-device only)",
        param2Hint = "Max attempts (1-3, default 1)",
        param3Hint = "Output variable (default: ocr_result)"
    ),
    OCR_GET_RESULT(
        label = "Get OCR Text Result",
        param1Hint = "Filter: FULL_TEXT, FIRST_LINE, LINES_CONTAINING:<word>, or REGEX:<pattern>",
        param2Hint = "Variable name (default: ocr_result)"
    ),
    OCR_GET_CONFIDENCE(
        label = "Get OCR Confidence Metadata",
        param1Hint = "Variable name (default: ocr_confidence)"
    ),
    WAIT_FOR_SCREEN_STATE(
        label = "Wait for Screen State",
        param1Hint = "Target screen or tab (e.g. AI, CASE_STATUS, CAUSE_LIST, MY_CASES)",
        param2Hint = "Timeout ms (e.g. 3000)"
    ),
    OBSERVE_IMAGE_CHANGE(
        label = "Check Attachment Image Change",
        param1Hint = "Source: LATEST_ATTACHMENT or SCREEN_VIEW",
        param2Hint = "Variable name for image hash (default: image_hash)"
    ),
    SET_APP_INPUT(
        label = "Set App Input Field",
        param1Hint = "Target: AI_PROMPT, CASE_STATUS_QUERY, CNR_INPUT, PARTY_NAME, FIR_NUMBER, SEARCH_YEAR, UNDER_SECTION, CAUSE_LIST_SEARCH, CAUSE_LIST_DATE, MY_CASES_SEARCH, LOCATOR_QUERY, AI_LOOKUP_QUERY (CAPTCHA blocked)",
        param2Hint = "Value template (e.g. {{screen_ocr_text}}, {{screen_selected}}, {{ocr_result}})",
        param3Hint = "Confirmation prompt message (or DIRECT to fill immediately)"
    ),
    PASTE_FROM_CLIPBOARD(
        label = "Paste Clipboard to App Input",
        param1Hint = "Target: AI_PROMPT, CASE_STATUS_QUERY, CNR_INPUT, PARTY_NAME, FIR_NUMBER, MY_CASES_SEARCH, CAUSE_LIST_SEARCH, LOCATOR_QUERY, etc. (CAPTCHA blocked)",
        param2Hint = "Mode: DIRECT (instant paste) or CONFIRM (ask user first)",
        param3Hint = "Optional fallback value if clipboard is empty"
    ),
    SHOW_CONFIRMATION(
        label = "Show User Confirmation",
        param1Hint = "Confirmation title",
        param2Hint = "Message / suggested value to review",
        param3Hint = "Output variable for confirmed/edited text (default: confirmed_value)"
    ),
    COPY_RESULT(
        label = "Copy Result to Clipboard",
        param1Hint = "Text or variable template to copy (e.g. {{screen_ocr_text}}, {{ocr_result}}, {{screen_selected}})",
        param2Hint = "Clipboard label (default: eCourts Extension Result)"
    ),
    CANCEL_WORKFLOW(
        label = "Cancel Workflow",
        param1Hint = "Optional cancellation reason"
    ),
    LOG_EXECUTION(
        label = "Write Audit Log Entry",
        param1Hint = "Log message template (supports {{today}}, {{screen_ocr_text}}, {{ocr_result}}, {{last_output}})"
    ),
    HANDLE_ACTION_ERROR(
        label = "Handle Previous Error",
        param1Hint = "Fallback message or recovery action note (supports {{last_error}})",
        param2Hint = "Mode: SHOW_BANNER, LOG_ONLY, or ABORT"
    )
}

data class ScriptActionStep(
    val type: ScriptActionType,
    val param1: String = "",
    val param2: String = "",
    val param3: String = "",
    val delayBeforeMs: Long = 0L,
    val condition: String = "",
    val continueOnError: Boolean = false
)

data class AppExtensionScript(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val trigger: ScriptTriggerEvent = ScriptTriggerEvent.MANUAL_QUICK_BUTTON,
    val conditionExpression: String = "",
    val customCode: String = "",
    val actions: List<ScriptActionStep> = emptyList(),
    val enabled: Boolean = true,
    val isBuiltIn: Boolean = false,
    val iconTag: String = "bolt",
    val runCount: Int = 0,
    val lastRunAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    // Engine 2.0 versioned schema fields (all defaulted for 100% v1 backward compatibility)
    val schemaVersion: Int = EXTENSION_SCHEMA_VERSION_CURRENT,
    val permissions: Set<ExtensionPermission> = emptySet(),
    val grantedPermissions: Set<ExtensionPermission> = emptySet(),
    val configuration: ExtensionConfiguration = ExtensionConfiguration(),
    val dependencies: List<String> = emptyList(),
    val triggerCondition: ScriptTriggerCondition = ScriptTriggerCondition()
) {
    /**
     * Effective permissions needed by this script (declared + inferred from its steps/code).
     */
    fun requiredPermissions(): Set<ExtensionPermission> =
        permissions + inferRequiredPermissionsForScript(actions, customCode, trigger)

    /**
     * Permissions required by this extension that are not currently granted.
     */
    fun missingPermissions(): Set<ExtensionPermission> =
        requiredPermissions() - grantedPermissions
}

data class ActionStepExecutionRecord(
    val stepIndex: Int,
    val actionType: String,
    val status: String, // "OK", "SKIPPED", "DENIED", "FAILED", "CANCELLED"
    val outputSummary: String,
    val durationMs: Long,
    val errorDetail: String? = null
)

data class ScriptExecutionLog(
    val id: String = UUID.randomUUID().toString(),
    val scriptId: String,
    val scriptName: String,
    val triggerLabel: String,
    val summary: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val success: Boolean = true,
    val durationMs: Long = 0L,
    val stepRecords: List<ActionStepExecutionRecord> = emptyList(),
    val errorDetail: String? = null,
    val eventId: String = ""
)

data class ExtensionAuditEntry(
    val id: String = UUID.randomUUID().toString(),
    val scriptId: String,
    val scriptName: String,
    val category: String, // "PERMISSION", "EVENT", "WORKFLOW", "SECURITY", "MIGRATION"
    val action: String,
    val detail: String,
    val allowed: Boolean = true,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class PendingExtensionConfirmation(
    val requestId: String = UUID.randomUUID().toString(),
    val scriptId: String,
    val scriptName: String,
    val title: String,
    val message: String,
    val editableValue: String = "",
    val allowEditing: Boolean = true,
    val targetInputLabel: String? = null
)

data class ActiveWorkflowStatus(
    val runId: String,
    val scriptId: String,
    val scriptName: String,
    val triggerLabel: String,
    val currentStepIndex: Int = 0,
    val totalSteps: Int = 0,
    val currentActionLabel: String = "Starting…",
    val startedAtMillis: Long = System.currentTimeMillis()
)

data class ExtensionValidationResult(
    val isValid: Boolean,
    val detectedSchemaVersion: Int,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val requiredPermissions: Set<ExtensionPermission> = emptySet(),
    val missingDependencies: List<String> = emptyList(),
    val parsedScript: AppExtensionScript? = null
)

data class ExtensionMigrationReport(
    val scriptId: String,
    val fromVersion: Int,
    val toVersion: Int,
    val migrated: Boolean,
    val notes: List<String> = emptyList()
)

data class LiveDebugTelemetry(
    val lastAiLatencyMs: Long = 0L,
    val lastEventLabel: String = "Ready",
    val lastCourtSwitchNote: String? = null,
    val totalScriptRuns: Int = 0
)

/**
 * Infers the exact minimal set of ExtensionPermissions required by a script's actions, DSL code, and trigger.
 */
fun inferRequiredPermissionsForScript(
    actions: List<ScriptActionStep>,
    customCode: String,
    trigger: ScriptTriggerEvent
): Set<ExtensionPermission> = buildSet {
    if (trigger == ScriptTriggerEvent.ON_SCREEN_CHANGE ||
        trigger == ScriptTriggerEvent.ON_SCREEN_CHANGED ||
        trigger == ScriptTriggerEvent.ON_TEXT_MATCH_ON_SCREEN
    ) {
        add(ExtensionPermission.SCREEN_READ)
    }
    if (trigger == ScriptTriggerEvent.ON_NETWORK_STATUS_CHANGED) {
        add(ExtensionPermission.NETWORK_STATUS_READ)
    }
    if (trigger == ScriptTriggerEvent.ON_CASE_SAVED ||
        trigger == ScriptTriggerEvent.ON_CASE_UPDATED ||
        trigger == ScriptTriggerEvent.ON_CAUSE_LIST_LOADED ||
        trigger == ScriptTriggerEvent.ON_CAUSE_LIST_REFRESHED
    ) {
        add(ExtensionPermission.CASE_DATA_READ)
    }

    actions.forEach { step ->
        when (step.type) {
            ScriptActionType.READ_SCREEN_SELECT,
            ScriptActionType.WAIT_FOR_SCREEN_STATE -> add(ExtensionPermission.SCREEN_READ)
            ScriptActionType.READ_IMAGE,
            ScriptActionType.OCR_PREPROCESS_IMAGE,
            ScriptActionType.OBSERVE_IMAGE_CHANGE -> add(ExtensionPermission.IMAGE_READ)
            ScriptActionType.CAPTURE_SCREEN_OCR -> {
                add(ExtensionPermission.SCREEN_READ)
                add(ExtensionPermission.IMAGE_READ)
                add(ExtensionPermission.OCR_PROCESS)
            }
            ScriptActionType.OCR_RECOGNIZE,
            ScriptActionType.OCR_GET_RESULT,
            ScriptActionType.OCR_GET_CONFIDENCE -> {
                add(ExtensionPermission.IMAGE_READ)
                add(ExtensionPermission.OCR_PROCESS)
            }
            ScriptActionType.SET_APP_INPUT,
            ScriptActionType.PASTE_FROM_CLIPBOARD -> add(ExtensionPermission.APP_INPUT_WRITE)
            ScriptActionType.SHOW_ALERT_BANNER,
            ScriptActionType.SHOW_CONFIRMATION,
            ScriptActionType.ADD_UI_BUTTON,
            ScriptActionType.COPY_RESULT -> add(ExtensionPermission.NOTIFICATION_DISPLAY)
            ScriptActionType.CREATE_REMINDER -> add(ExtensionPermission.REMINDER_CREATE)
            ScriptActionType.RUN_AI_PROMPT,
            ScriptActionType.APPEND_PROMPT_INSTRUCTION,
            ScriptActionType.REMEMBER_FACT,
            ScriptActionType.SUMMARIZE_CAUSE_LIST -> add(ExtensionPermission.AI_REQUEST)
            ScriptActionType.RUN_CUSTOM_CODE -> {
                addAll(inferPermissionsFromDslCode(step.param1))
            }
            ScriptActionType.NAVIGATE_TAB,
            ScriptActionType.SWITCH_COURT_TIER,
            ScriptActionType.TOGGLE_SETTING,
            ScriptActionType.CANCEL_WORKFLOW,
            ScriptActionType.LOG_EXECUTION,
            ScriptActionType.HANDLE_ACTION_ERROR -> Unit
        }
    }

    if (customCode.isNotBlank()) {
        addAll(inferPermissionsFromDslCode(customCode))
    }
}

fun inferPermissionsFromDslCode(code: String): Set<ExtensionPermission> = buildSet {
    val lower = code.lowercase()
    if (lower.contains("screen.")) add(ExtensionPermission.SCREEN_READ)
    if (lower.contains("screen.ocr")) {
        add(ExtensionPermission.SCREEN_READ)
        add(ExtensionPermission.IMAGE_READ)
        add(ExtensionPermission.OCR_PROCESS)
    }
    if (lower.contains("image.")) add(ExtensionPermission.IMAGE_READ)
    if (lower.contains("ocr.")) {
        add(ExtensionPermission.IMAGE_READ)
        add(ExtensionPermission.OCR_PROCESS)
    }
    if (lower.contains("input.set") || lower.contains("input.paste")) add(ExtensionPermission.APP_INPUT_WRITE)
    if (lower.contains("ui.toast") || lower.contains("ui.addbutton") || lower.contains("alert(") || lower.contains("confirm(") || lower.contains("clipboard.copy")) {
        add(ExtensionPermission.NOTIFICATION_DISPLAY)
    }
    if (lower.contains("ai.ask") || lower.contains("memory.save")) add(ExtensionPermission.AI_REQUEST)
    if (lower.contains("reminder.add")) add(ExtensionPermission.REMINDER_CREATE)
}

/**
 * Built-in Chrome-extension-style starter scripts installed out of the box in eCourts AI v3.0 / Engine 2.0.
 */
fun defaultBuiltInAppScripts(): List<AppExtensionScript> = listOf(
    AppExtensionScript(
        id = "builtin_auto_hearing_reminder",
        name = "Auto Hearing Reminder Guard",
        description = "Whenever you save a new case, automatically schedules a 09:00 AM preparation reminder on the day before its hearing date.",
        trigger = ScriptTriggerEvent.ON_CASE_SAVED,
        actions = listOf(
            ScriptActionStep(
                type = ScriptActionType.CREATE_REMINDER,
                param1 = "Prepare file & brief: {{case_number}} ({{case_title}})",
                param2 = "HEARING_MINUS_1",
                param3 = "09:00"
            ),
            ScriptActionStep(
                type = ScriptActionType.SHOW_ALERT_BANNER,
                param1 = "Extension auto-scheduled prep reminder for {{case_number}}."
            )
        ),
        enabled = true,
        isBuiltIn = true,
        iconTag = "alarm",
        schemaVersion = EXTENSION_SCHEMA_VERSION_CURRENT,
        permissions = setOf(
            ExtensionPermission.CASE_DATA_READ,
            ExtensionPermission.REMINDER_CREATE,
            ExtensionPermission.NOTIFICATION_DISPLAY
        ),
        grantedPermissions = setOf(
            ExtensionPermission.CASE_DATA_READ,
            ExtensionPermission.REMINDER_CREATE,
            ExtensionPermission.NOTIFICATION_DISPLAY
        ),
        configuration = ExtensionConfiguration(priority = 80)
    ),
    AppExtensionScript(
        id = "builtin_cause_list_scanner",
        name = "Cause List Match Notifier",
        description = "Fires automatically after a live Cause List syncs and alerts you with the court, list type, and entry count.",
        trigger = ScriptTriggerEvent.ON_CAUSE_LIST_LOADED,
        actions = listOf(
            ScriptActionStep(
                type = ScriptActionType.SHOW_ALERT_BANNER,
                param1 = "Script Scanner: {{cause_list_count}} {{list_type}} cases loaded for {{court}}."
            )
        ),
        enabled = true,
        isBuiltIn = true,
        iconTag = "radar",
        schemaVersion = EXTENSION_SCHEMA_VERSION_CURRENT,
        permissions = setOf(
            ExtensionPermission.CASE_DATA_READ,
            ExtensionPermission.NOTIFICATION_DISPLAY
        ),
        grantedPermissions = setOf(
            ExtensionPermission.CASE_DATA_READ,
            ExtensionPermission.NOTIFICATION_DISPLAY
        ),
        configuration = ExtensionConfiguration(priority = 70)
    ),
    AppExtensionScript(
        id = "builtin_morning_brief",
        name = "Morning Courtroom Brief",
        description = "One-tap AI extension that creates a structured table of today's hearings, pending reminders, and top action priorities.",
        trigger = ScriptTriggerEvent.MANUAL_QUICK_BUTTON,
        actions = listOf(
            ScriptActionStep(
                type = ScriptActionType.NAVIGATE_TAB,
                param1 = "AI"
            ),
            ScriptActionStep(
                type = ScriptActionType.RUN_AI_PROMPT,
                param1 = "Give me my complete Morning Courtroom Brief for {{today}} in {{district}}, {{state}}: summarize today's hearings from my {{saved_count}} saved cases, pending reminders, and top 3 priorities in a clean table."
            )
        ),
        enabled = true,
        isBuiltIn = true,
        iconTag = "brief",
        schemaVersion = EXTENSION_SCHEMA_VERSION_CURRENT,
        permissions = setOf(
            ExtensionPermission.CASE_DATA_READ,
            ExtensionPermission.AI_REQUEST
        ),
        grantedPermissions = setOf(
            ExtensionPermission.CASE_DATA_READ,
            ExtensionPermission.AI_REQUEST
        ),
        configuration = ExtensionConfiguration(priority = 90)
    ),
    AppExtensionScript(
        id = "builtin_bilingual_hook",
        name = "Bilingual Hindi + English Hook",
        description = "Prompt-hook extension: when toggled ON, makes Gemini Brain append a simple Hindi summary at the bottom of every reply.",
        trigger = ScriptTriggerEvent.ON_BEFORE_AI_PROMPT,
        actions = listOf(
            ScriptActionStep(
                type = ScriptActionType.APPEND_PROMPT_INSTRUCTION,
                param1 = "After the English response, also include a concise 3-bullet 'Saral Hindi Summary (सरल हिंदी सारांश)' section for easy client sharing."
            )
        ),
        enabled = false,
        isBuiltIn = true,
        iconTag = "translate",
        schemaVersion = EXTENSION_SCHEMA_VERSION_CURRENT,
        permissions = setOf(ExtensionPermission.AI_REQUEST),
        grantedPermissions = setOf(ExtensionPermission.AI_REQUEST),
        configuration = ExtensionConfiguration(priority = 60)
    ),
    AppExtensionScript(
        id = "builtin_quick_pr_draft",
        name = "1-Tap PR Bond & Adj.",
        description = "One-tap extension that opens AI Chat and drafts a court-ready Personal Recognizance (PR) Application + Bond ready for DOCX/PDF download.",
        trigger = ScriptTriggerEvent.MANUAL_QUICK_BUTTON,
        actions = listOf(
            ScriptActionStep(
                type = ScriptActionType.NAVIGATE_TAB,
                param1 = "AI"
            ),
            ScriptActionStep(
                type = ScriptActionType.RUN_AI_PROMPT,
                param1 = "Draft a complete, court-ready Personal Recognizance (PR) Bond Application with attached Personal Recognizance Bond schedule for {{court}}, {{district}}, {{state}} in DOCX-ready format."
            )
        ),
        enabled = true,
        isBuiltIn = true,
        iconTag = "draft",
        schemaVersion = EXTENSION_SCHEMA_VERSION_CURRENT,
        permissions = setOf(ExtensionPermission.AI_REQUEST),
        grantedPermissions = setOf(ExtensionPermission.AI_REQUEST),
        configuration = ExtensionConfiguration(priority = 85)
    ),
    AppExtensionScript(
        id = "builtin_screen_cnr_extractor",
        name = "Screen Info & CNR Scanner",
        description = "Reads whatever is currently visible on the app screen, selects all CNRs, Case Numbers & Dates via custom script code, and summarizes them with Gemini AI.",
        trigger = ScriptTriggerEvent.MANUAL_QUICK_BUTTON,
        customCode = """
let cnrs = screen.select("CNR_NUMBERS")
let cases = screen.select("CASE_NUMBERS")
let dates = screen.select("NEXT_DATES")
ui.toast("Screen scan: CNRs=" + cnrs + " | Cases=" + cases)
ai.ask("Analyze these items selected live from my current screen ({{screen_name}}):\nCNRs: " + cnrs + "\nCase Numbers: " + cases + "\nDates: " + dates + "\nGive a crisp action table.")
        """.trimIndent(),
        actions = listOf(
            ScriptActionStep(
                type = ScriptActionType.READ_SCREEN_SELECT,
                param1 = "CNR_NUMBERS",
                param2 = "screen_selected"
            )
        ),
        enabled = true,
        isBuiltIn = true,
        iconTag = "radar",
        schemaVersion = EXTENSION_SCHEMA_VERSION_CURRENT,
        permissions = setOf(
            ExtensionPermission.SCREEN_READ,
            ExtensionPermission.NOTIFICATION_DISPLAY,
            ExtensionPermission.AI_REQUEST
        ),
        grantedPermissions = setOf(
            ExtensionPermission.SCREEN_READ,
            ExtensionPermission.NOTIFICATION_DISPLAY,
            ExtensionPermission.AI_REQUEST
        ),
        configuration = ExtensionConfiguration(priority = 75)
    ),
    AppExtensionScript(
        id = "builtin_local_document_ocr",
        name = "Document Attachment Local OCR",
        description = "Runs offline on-device ML Kit OCR on your latest attached court order, notice, or FIR photo, extracts text locally, and logs recognition quality.",
        trigger = ScriptTriggerEvent.MANUAL_QUICK_BUTTON,
        actions = listOf(
            ScriptActionStep(
                type = ScriptActionType.READ_IMAGE,
                param1 = "LATEST_ATTACHMENT",
                param2 = "image"
            ),
            ScriptActionStep(
                type = ScriptActionType.OCR_PREPROCESS_IMAGE,
                param1 = "DOCUMENT_ENHANCE",
                param2 = "1.3",
                param3 = "1.25"
            ),
            ScriptActionStep(
                type = ScriptActionType.OCR_RECOGNIZE,
                param1 = "PREPROCESSED",
                param2 = "2",
                param3 = "ocr_result"
            ),
            ScriptActionStep(
                type = ScriptActionType.OCR_GET_CONFIDENCE,
                param1 = "ocr_confidence"
            ),
            ScriptActionStep(
                type = ScriptActionType.LOG_EXECUTION,
                param1 = "Local OCR extracted text ({{ocr_confidence}})"
            ),
            ScriptActionStep(
                type = ScriptActionType.COPY_RESULT,
                param1 = "{{ocr_result}}",
                param2 = "Scanned Legal Document Text"
            ),
            ScriptActionStep(
                type = ScriptActionType.SHOW_ALERT_BANNER,
                param1 = "Local OCR complete ({{ocr_confidence}}). Copied recognized text to clipboard."
            )
        ),
        enabled = true,
        isBuiltIn = true,
        iconTag = "ocr",
        schemaVersion = EXTENSION_SCHEMA_VERSION_CURRENT,
        permissions = setOf(
            ExtensionPermission.IMAGE_READ,
            ExtensionPermission.OCR_PROCESS,
            ExtensionPermission.NOTIFICATION_DISPLAY
        ),
        grantedPermissions = setOf(
            ExtensionPermission.IMAGE_READ,
            ExtensionPermission.OCR_PROCESS,
            ExtensionPermission.NOTIFICATION_DISPLAY
        ),
        configuration = ExtensionConfiguration(timeoutMs = 20_000L, maxRetries = 1, priority = 72)
    ),
    AppExtensionScript(
        id = "builtin_v2_screen_ocr_paste",
        name = "Screen Image OCR & Copy/Paste",
        description = "Captures the live app screen (with CAPTCHA regions automatically masked), runs on-device ML Kit OCR, copies recognized text to clipboard, and pastes it into AI Command input or Case Search.",
        trigger = ScriptTriggerEvent.MANUAL_QUICK_BUTTON,
        actions = listOf(
            ScriptActionStep(
                type = ScriptActionType.CAPTURE_SCREEN_OCR,
                param1 = "DOCUMENT_ENHANCE",
                param2 = "1",
                param3 = "screen_ocr_text"
            ),
            ScriptActionStep(
                type = ScriptActionType.COPY_RESULT,
                param1 = "{{screen_ocr_text}}",
                param2 = "Live Screen OCR Text"
            ),
            ScriptActionStep(
                type = ScriptActionType.PASTE_FROM_CLIPBOARD,
                param1 = "AI_PROMPT",
                param2 = "DIRECT",
                param3 = "{{screen_ocr_text}}"
            ),
            ScriptActionStep(
                type = ScriptActionType.SHOW_ALERT_BANNER,
                param1 = "Screen OCR complete ({{ocr_confidence}}): copied to clipboard & pasted to AI Command bar."
            )
        ),
        enabled = true,
        isBuiltIn = true,
        iconTag = "ocr",
        schemaVersion = EXTENSION_SCHEMA_VERSION_CURRENT,
        permissions = setOf(
            ExtensionPermission.SCREEN_READ,
            ExtensionPermission.IMAGE_READ,
            ExtensionPermission.OCR_PROCESS,
            ExtensionPermission.APP_INPUT_WRITE,
            ExtensionPermission.NOTIFICATION_DISPLAY
        ),
        grantedPermissions = setOf(
            ExtensionPermission.SCREEN_READ,
            ExtensionPermission.IMAGE_READ,
            ExtensionPermission.OCR_PROCESS,
            ExtensionPermission.APP_INPUT_WRITE,
            ExtensionPermission.NOTIFICATION_DISPLAY
        ),
        configuration = ExtensionConfiguration(timeoutMs = 20_000L, maxRetries = 1, priority = 74)
    )
)

// --- JSON Serialization, Versioned Migration, Validation & Backup/Restore Helpers ---

fun AppExtensionScript.toJsonObject(): JSONObject = JSONObject().apply {
    put("schemaVersion", schemaVersion.coerceAtLeast(1))
    put("id", id)
    put("name", name)
    put("description", description)
    put("trigger", trigger.name)
    if (conditionExpression.isNotBlank()) put("conditionExpression", conditionExpression)
    if (customCode.isNotBlank()) put("customCode", customCode)
    put("enabled", enabled)
    put("isBuiltIn", isBuiltIn)
    put("iconTag", iconTag)
    put("runCount", runCount)
    if (lastRunAtMillis != null) put("lastRunAtMillis", lastRunAtMillis)
    put("createdAtMillis", createdAtMillis)

    val reqPerms = requiredPermissions()
    val permsArr = JSONArray()
    reqPerms.sortedBy { it.name }.forEach { permsArr.put(it.name) }
    put("permissions", permsArr)

    val grantedArr = JSONArray()
    grantedPermissions.sortedBy { it.name }.forEach { grantedArr.put(it.name) }
    put("grantedPermissions", grantedArr)

    put("configuration", configuration.toJsonObject())

    if (dependencies.isNotEmpty()) {
        val depsArr = JSONArray()
        dependencies.forEach { depsArr.put(it) }
        put("dependencies", depsArr)
    }

    val stepsArr = JSONArray()
    actions.forEach { step ->
        stepsArr.put(
            JSONObject().apply {
                put("type", step.type.name)
                put("param1", step.param1)
                if (step.param2.isNotBlank()) put("param2", step.param2)
                if (step.param3.isNotBlank()) put("param3", step.param3)
                if (step.delayBeforeMs > 0L) put("delayBeforeMs", step.delayBeforeMs)
                if (step.condition.isNotBlank()) put("condition", step.condition)
                if (step.continueOnError) put("continueOnError", true)
            }
        )
    }
    put("actions", stepsArr)
}

fun parseAppExtensionScriptJson(rawJson: String): Result<AppExtensionScript> = runCatching {
    val validation = validateExtensionJson(rawJson)
    if (!validation.isValid || validation.parsedScript == null) {
        throw IllegalArgumentException(validation.errors.joinToString("; ").ifBlank { "Invalid extension JSON" })
    }
    validation.parsedScript
}

/**
 * Validates imported v1 or v2 extension JSON before installation and returns structured diagnostics.
 */
fun validateExtensionJson(
    rawJson: String,
    installedScriptIds: Set<String> = emptySet()
): ExtensionValidationResult {
    val trimmed = rawJson.trim()
    if (trimmed.isBlank()) {
        return ExtensionValidationResult(
            isValid = false,
            detectedSchemaVersion = 0,
            errors = listOf("JSON input is empty.")
        )
    }
    val obj = runCatching { JSONObject(trimmed) }.getOrElse { err ->
        return ExtensionValidationResult(
            isValid = false,
            detectedSchemaVersion = 0,
            errors = listOf("Malformed JSON syntax: ${err.localizedMessage ?: "unexpected token"}")
        )
    }

    val errors = mutableListOf<String>()
    val warnings = mutableListOf<String>()
    val detectedVersion = if (obj.has("schemaVersion")) obj.optInt("schemaVersion", 1) else 1
    if (detectedVersion < 1 || detectedVersion > EXTENSION_SCHEMA_VERSION_CURRENT) {
        errors.add("Unsupported schemaVersion '$detectedVersion'. Supported versions: 1..$EXTENSION_SCHEMA_VERSION_CURRENT.")
    }

    val name = obj.optString("name").trim()
    if (name.isBlank()) {
        errors.add("Missing required 'name' field.")
    }

    val rawTrigger = obj.optString("trigger").trim()
    if (rawTrigger.isNotBlank() && ScriptTriggerEvent.entries.none { it.name.equals(rawTrigger, ignoreCase = true) }) {
        errors.add("Unsupported trigger event '$rawTrigger'.")
    }

    val actionsArr = obj.optJSONArray("actions")
    val customCode = obj.optString("customCode").trim()
    if ((actionsArr == null || actionsArr.length() == 0) && customCode.isBlank()) {
        errors.add("Extension must define at least one action in 'actions' or non-empty 'customCode'.")
    }

    if (actionsArr != null) {
        for (i in 0 until actionsArr.length()) {
            val sObj = actionsArr.optJSONObject(i)
            if (sObj == null) {
                errors.add("Action at index $i is not a valid JSON object.")
                continue
            }
            val rawType = sObj.optString("type").trim()
            val parsedType = ScriptActionType.entries.firstOrNull { it.name.equals(rawType, ignoreCase = true) }
            if (parsedType == null) {
                errors.add("Unsupported action type '$rawType' at step ${i + 1}.")
            } else {
                // Guardrail check: reject extensions attempting to target CAPTCHA via OCR/input actions
                val p1 = sObj.optString("param1").lowercase()
                if ((parsedType == ScriptActionType.READ_IMAGE ||
                        parsedType == ScriptActionType.OCR_RECOGNIZE ||
                        parsedType == ScriptActionType.SET_APP_INPUT ||
                        parsedType == ScriptActionType.PASTE_FROM_CLIPBOARD) &&
                    p1.contains("captcha")
                ) {
                    errors.add("Step ${i + 1} (${parsedType.name}) targets a protected CAPTCHA resource, which is not permitted.")
                }
            }
        }
    }

    val permsArr = obj.optJSONArray("permissions")
    if (permsArr != null) {
        for (i in 0 until permsArr.length()) {
            val pName = permsArr.optString(i).trim()
            if (pName.isNotBlank() && ExtensionPermission.entries.none { it.name.equals(pName, ignoreCase = true) }) {
                warnings.add("Unknown permission '$pName' ignored.")
            }
        }
    }

    if (detectedVersion < EXTENSION_SCHEMA_VERSION_CURRENT) {
        warnings.add("Legacy schema v$detectedVersion detected — will auto-migrate to v$EXTENSION_SCHEMA_VERSION_CURRENT.")
    }

    if (errors.isNotEmpty()) {
        return ExtensionValidationResult(
            isValid = false,
            detectedSchemaVersion = detectedVersion,
            errors = errors,
            warnings = warnings
        )
    }

    val (migratedScript, migrationReport) = migrateExtensionScriptObject(obj, autoGrantLegacyV1 = detectedVersion < 2)
    warnings.addAll(migrationReport.notes)

    val missingDeps = migratedScript.dependencies.filter { dep ->
        dep.isNotBlank() && installedScriptIds.isNotEmpty() && dep !in installedScriptIds
    }
    if (missingDeps.isNotEmpty()) {
        warnings.add("Missing dependencies: ${missingDeps.joinToString(", ")}")
    }

    return ExtensionValidationResult(
        isValid = true,
        detectedSchemaVersion = detectedVersion,
        errors = emptyList(),
        warnings = warnings.distinct(),
        requiredPermissions = migratedScript.requiredPermissions(),
        missingDependencies = missingDeps,
        parsedScript = migratedScript
    )
}

/**
 * Backward-compatible parser & automatic v1 -> v2 migrator for local persistence and imports.
 */
fun parseAppExtensionScriptObject(obj: JSONObject): AppExtensionScript =
    migrateExtensionScriptObject(obj, autoGrantLegacyV1 = true).first

fun migrateExtensionScriptObject(
    obj: JSONObject,
    autoGrantLegacyV1: Boolean = true
): Pair<AppExtensionScript, ExtensionMigrationReport> {
    val fromVersion = if (obj.has("schemaVersion")) obj.optInt("schemaVersion", 1) else 1
    val notes = mutableListOf<String>()

    val name = obj.optString("name").trim().ifBlank { "Custom App Script" }
    val desc = obj.optString("description").trim().ifBlank { "Custom automation extension." }
    val trigger = ScriptTriggerEvent.entries.firstOrNull {
        it.name.equals(obj.optString("trigger"), ignoreCase = true)
    } ?: ScriptTriggerEvent.MANUAL_QUICK_BUTTON

    val actionsArr = obj.optJSONArray("actions")
    val steps = buildList {
        if (actionsArr != null) {
            for (i in 0 until actionsArr.length()) {
                val sObj = actionsArr.optJSONObject(i) ?: continue
                val type = ScriptActionType.entries.firstOrNull {
                    it.name.equals(sObj.optString("type"), ignoreCase = true)
                } ?: continue
                add(
                    ScriptActionStep(
                        type = type,
                        param1 = sObj.optString("param1"),
                        param2 = sObj.optString("param2"),
                        param3 = sObj.optString("param3"),
                        delayBeforeMs = sObj.optLong("delayBeforeMs", 0L).coerceIn(0L, 30_000L),
                        condition = sObj.optString("condition").trim(),
                        continueOnError = sObj.optBoolean("continueOnError", false)
                    )
                )
            }
        }
    }

    val customCode = obj.optString("customCode").trim()
    val declaredPerms = buildSet {
        val pArr = obj.optJSONArray("permissions")
        if (pArr != null) {
            for (i in 0 until pArr.length()) {
                val pName = pArr.optString(i).trim()
                ExtensionPermission.entries.firstOrNull { it.name.equals(pName, ignoreCase = true) }?.let { add(it) }
            }
        }
    }
    val inferredPerms = inferRequiredPermissionsForScript(steps, customCode, trigger)
    val effectiveDeclaredPerms = declaredPerms + inferredPerms

    val hasExplicitGrantedField = obj.has("grantedPermissions")
    val grantedPerms = if (hasExplicitGrantedField) {
        buildSet {
            val gArr = obj.optJSONArray("grantedPermissions")
            if (gArr != null) {
                for (i in 0 until gArr.length()) {
                    val pName = gArr.optString(i).trim()
                    ExtensionPermission.entries.firstOrNull { it.name.equals(pName, ignoreCase = true) }?.let { add(it) }
                }
            }
        }
    } else if (fromVersion < 2 && autoGrantLegacyV1) {
        notes.add("Auto-granted ${effectiveDeclaredPerms.size} inferred permission(s) for legacy v1 script compatibility.")
        effectiveDeclaredPerms
    } else {
        // Non-sensitive permissions default-granted on fresh v2 import unless revoked; sensitive permissions require review
        effectiveDeclaredPerms.filterNot { it.isSensitive }.toSet()
    }

    val deps = buildList {
        val dArr = obj.optJSONArray("dependencies")
        if (dArr != null) {
            for (i in 0 until dArr.length()) {
                val dep = dArr.optString(i).trim()
                if (dep.isNotBlank()) add(dep)
            }
        }
    }

    val config = ExtensionConfiguration.fromJsonObject(obj.optJSONObject("configuration"))
    val scriptId = obj.optString("id").trim().ifBlank { UUID.randomUUID().toString() }

    val migrated = fromVersion < EXTENSION_SCHEMA_VERSION_CURRENT
    if (migrated) {
        notes.add("Migrated extension '$name' from schema v$fromVersion to v$EXTENSION_SCHEMA_VERSION_CURRENT.")
    }

    val script = AppExtensionScript(
        id = scriptId,
        name = name,
        description = desc,
        trigger = trigger,
        conditionExpression = obj.optString("conditionExpression").trim(),
        customCode = customCode,
        actions = steps,
        enabled = obj.optBoolean("enabled", true),
        isBuiltIn = obj.optBoolean("isBuiltIn", false),
        iconTag = obj.optString("iconTag", "bolt").ifBlank { "bolt" },
        runCount = obj.optInt("runCount", 0),
        lastRunAtMillis = if (obj.has("lastRunAtMillis") && !obj.isNull("lastRunAtMillis")) {
            obj.optLong("lastRunAtMillis")
        } else null,
        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
        schemaVersion = EXTENSION_SCHEMA_VERSION_CURRENT,
        permissions = effectiveDeclaredPerms,
        grantedPermissions = grantedPerms,
        configuration = config,
        dependencies = deps
    )

    return script to ExtensionMigrationReport(
        scriptId = scriptId,
        fromVersion = fromVersion,
        toVersion = EXTENSION_SCHEMA_VERSION_CURRENT,
        migrated = migrated,
        notes = notes
    )
}

/**
 * Exports all installed extensions into a versioned backup bundle JSON string.
 */
fun exportExtensionsBackupJson(scripts: List<AppExtensionScript>): String {
    val root = JSONObject().apply {
        put("bundleType", "ecourts_ai_extensions_backup")
        put("engineApiVersion", EXTENSION_ENGINE_API_VERSION)
        put("schemaVersion", EXTENSION_SCHEMA_VERSION_CURRENT)
        put("exportedAtMillis", System.currentTimeMillis())
        val arr = JSONArray()
        scripts.forEach { arr.put(it.toJsonObject()) }
        put("extensions", arr)
    }
    return root.toString(2)
}

/**
 * Restores extensions from either a v2 backup bundle JSON or a plain JSON array of scripts.
 */
fun importExtensionsBackupJson(rawJson: String): Result<List<AppExtensionScript>> = runCatching {
    val trimmed = rawJson.trim()
    val arr: JSONArray = when {
        trimmed.startsWith("[") -> JSONArray(trimmed)
        trimmed.startsWith("{") -> {
            val root = JSONObject(trimmed)
            root.optJSONArray("extensions")
                ?: throw IllegalArgumentException("Backup JSON is missing 'extensions' array.")
        }
        else -> throw IllegalArgumentException("Backup JSON must be an object or array.")
    }
    buildList {
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val validation = validateExtensionJson(item.toString())
            if (validation.isValid && validation.parsedScript != null) {
                add(validation.parsedScript)
            } else {
                throw IllegalArgumentException("Extension #${i + 1}: ${validation.errors.joinToString("; ")}")
            }
        }
    }
}

