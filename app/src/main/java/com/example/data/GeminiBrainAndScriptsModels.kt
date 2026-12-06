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

enum class SettingsSection(
    val title: String,
    val subtitle: String,
    val isCoreAppSection: Boolean
) {
    AI_CHAT("AI Chat", "Judge, Full-Screen, History, Voice & Persona", true),
    CASE_STATUS("Case Status", "Show/Hide 10 Search Modes & Live Portal", true),
    CAUSE_LIST("Cause List", "Auto-Switch, Quick Dates, Inline Search & AI Brief", true),
    MY_CASES("My Cases", "Calendar, Holidays, Brief, Grouping & Bulk Tools", true),
    SIDEBAR_DRAWER("Sidebar Drawer & Slider Bar", "Rearrange order, group & hide sidebar items", false),
    DRIVE_AND_VAULT("Google Drive & Local Case Vault", "Cloud backup, Drive 403 fix, folder & Import/Export", false),
    ALARMS_AND_WIDGETS("Alarms, Reminders & Home Widgets", "Auto hearing alarms & 5 live home screen widgets", false),
    THEME_AND_DISPLAY("Theme, Font & Courtroom Glare", "Dark mode, reading font, glare mode & court defaults", false),
    SCRIPTS_MEMORY_DEV("Scripts, AI Memory & Dev Tools", "Gemini API key, Memory Bank, Scripts & Debug HUD", false)
}

enum class DrawerGroup(val label: String) {
    ADVOCATE_TOOLS("Advocate Tools"),
    AI_AUTOMATION("AI & Automation"),
    DATA_AND_BACKUP("Data & Backup"),
    APP_AND_INFO("App & Info")
}

enum class DrawerPreset(val label: String, val subtitle: String) {
    ORGANIZED("Organized (Recommended)", "Core Advocate & AI tools in sidebar; secondary tools in Settings"),
    ESSENTIAL("Minimal Sidebar", "Only Legal Drafting, Law Converter & Settings"),
    SHOW_ALL("Show All 15 Items", "Restore all tools, backup & info links to sidebar")
}

val DEFAULT_DRAWER_ORDER: List<String> = listOf(
    DrawerDestination.LEGAL_DRAFTING.name,
    DrawerDestination.LAW_CONVERTER.name,
    DrawerDestination.LIMITATION_CALCULATOR.name,
    DrawerDestination.COURT_COMPLEX_LOCATOR.name,
    DrawerDestination.AI_MEMORY.name,
    DrawerDestination.APP_SCRIPTS.name,
    DrawerDestination.SETTINGS.name,
    DrawerDestination.IMPORT.name,
    DrawerDestination.EXPORT.name,
    DrawerDestination.PERSONALIZE.name,
    DrawerDestination.HELP.name,
    DrawerDestination.PRIVACY_POLICY.name,
    DrawerDestination.DISCLAIMER.name,
    DrawerDestination.CONTACT_US.name,
    DrawerDestination.MORE.name
)

val DEFAULT_HIDDEN_DRAWER_DESTINATIONS: Set<String> = setOf(
    DrawerDestination.IMPORT.name,
    DrawerDestination.EXPORT.name,
    DrawerDestination.PERSONALIZE.name,
    DrawerDestination.HELP.name,
    DrawerDestination.PRIVACY_POLICY.name,
    DrawerDestination.DISCLAIMER.name,
    DrawerDestination.CONTACT_US.name,
    DrawerDestination.MORE.name
)

/**
 * Master App Customization, Visibility Toggles & Developer/Debug Configuration.
 * Every single toggle directly controls live app features, UI controls, tabs, drawer items, and AI behavior.
 */
data class AppCustomizationConfig(
    // 1. Gemini Brain & AI Chat Controls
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

    // 2. Main Tab Visibility (hiding removes tab from bottom bar/rail AND blocks AI from opening it)
    val hiddenTabs: Set<String> = emptySet(),

    // 3. Case Status Visibility & Smart Lookup
    val hiddenCaseSearchModes: Set<String> = emptySet(),
    val showCaseStatusLivePortalButton: Boolean = true,
    val smartPartyQueryCleaner: Boolean = true,
    val checkSavedCasesBeforeLiveLookup: Boolean = true,
    val smartClipboardCnrDetector: Boolean = true,

    // 4. Cause List Visibility & Smart Automation
    val smartCivilCriminalAutoSwitch: Boolean = true,
    val showCauseListLivePortalButton: Boolean = true,
    val showCauseListQuickDateChips: Boolean = true,
    val showCauseListInlineSearch: Boolean = true,
    val showCauseListAiBriefButton: Boolean = true,

    // 5. My Cases Visibility
    val showMyCasesCalendarView: Boolean = true,
    val showMyCasesHolidayManager: Boolean = true,
    val showMyCasesGroupingToggle: Boolean = true,
    val showMyCasesBulkActions: Boolean = true,
    val showMyCasesMorningBrief: Boolean = true,
    val showMyCasesAdvocateTools: Boolean = true,

    // 6. Sidebar Drawer ("Slider Bar") Visibility, Custom Order & Grouping
    val hiddenDrawerDestinations: Set<String> = DEFAULT_HIDDEN_DRAWER_DESTINATIONS,
    val drawerOrder: List<String> = DEFAULT_DRAWER_ORDER,
    val drawerGroupedSections: Boolean = true,

    // 7. UI, Visuals & Motion
    val judicialAnimationsEnabled: Boolean = true,
    val richAiTablesAndColorsEnabled: Boolean = true,
    val compactChatBubbles: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,

    // 8. Developer & Debug Mode
    val developerModeEnabled: Boolean = false,
    val showAiToolCallBadges: Boolean = true,
    val showLiveDebugHud: Boolean = false,
    val verboseSyncDiagnostics: Boolean = false,
    val appScriptsEngineEnabled: Boolean = true,

    // 9. One-Tap Minimal Mode & Cloud Sync Timestamp
    val minimalModeEnabled: Boolean = false,
    val preMinimalSnapshotJson: String? = null,
    val configUpdatedAtMillis: Long = 0L
)

/**
 * Target screens where a script's custom UI buttons or trigger conditions can attach.
 */
enum class ScriptUiTarget(val label: String) {
    ALL_SCREENS("All Screens"),
    AI("AI Assistant"),
    CASE_STATUS("Case Status"),
    CAUSE_LIST("Cause List"),
    MY_CASES("My Cases"),
    CASE_HISTORY("Case History")
}

/**
 * Placement slots for dynamically injected script UI buttons.
 */
enum class ScriptUiButtonSlot(val label: String) {
    TOP_RIBBON("Top Action Strip"),
    FLOATING_BAR("Floating Bottom Bar")
}

/**
 * A custom UI button injected onto one or more app screens by an App Extension Script.
 */
data class ScriptUiButtonConfig(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val iconTag: String = "bolt",
    val targetScreen: ScriptUiTarget = ScriptUiTarget.ALL_SCREENS,
    val slot: ScriptUiButtonSlot = ScriptUiButtonSlot.TOP_RIBBON,
    val accentHex: String = "#1D4ED8",
    val onClickCode: String = "",
    val scriptId: String = "",
    val isRuntimeDynamic: Boolean = false
)

/**
 * Custom conditional trigger rules that control when an automatic script fires.
 */
data class ScriptTriggerCondition(
    val targetScreen: ScriptUiTarget = ScriptUiTarget.ALL_SCREENS,
    val textContains: String = "",
    val regexPattern: String = "",
    val fieldPath: String = "",
    val fieldEquals: String = "",
    val intervalSeconds: Int = 0,
    val cooldownSeconds: Int = 5
) {
    fun hasCustomFilter(): Boolean =
        targetScreen != ScriptUiTarget.ALL_SCREENS ||
            textContains.isNotBlank() ||
            regexPattern.isNotBlank() ||
            fieldPath.isNotBlank() ||
            intervalSeconds > 0
}

/**
 * Events inside eCourts AI that can trigger Chrome-extension-style App Scripts automatically.
 */
enum class ScriptTriggerEvent(val label: String, val badge: String, val description: String) {
    MANUAL_QUICK_BUTTON(
        label = "Manual / Quick Button",
        badge = "Quick Action",
        description = "Runs on demand from AI Chat, Scripts Studio, or its custom UI buttons."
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
    ON_SCREEN_DATA_CHANGED(
        label = "On Screen View Change",
        badge = "Screen Watch",
        description = "Fires automatically whenever visible screen data updates and matches your custom trigger rule."
    ),
    ON_SEARCH_RESULTS_LOADED(
        label = "When Search Results Load",
        badge = "Search Results",
        description = "Fires immediately after live Case Status search results appear on screen."
    ),
    ON_CASE_OPENED(
        label = "When Case Opened",
        badge = "Case Opened",
        description = "Fires automatically whenever you open a case detail or full Case History view."
    ),
    ON_BEFORE_AI_PROMPT(
        label = "Before AI Prompt",
        badge = "Prompt Hook",
        description = "Injects custom instructions or rules into Gemini Brain before answering."
    ),
    ON_AFTER_AI_RESPONSE(
        label = "After AI Reply",
        badge = "Post-AI Hook",
        description = "Triggers follow-up actions automatically after Gemini finishes replying."
    ),
    ON_CASE_SAVED(
        label = "When Case Saved",
        badge = "Case Saved",
        description = "Fires automatically whenever a new case is added to My Cases."
    ),
    ON_CAUSE_LIST_LOADED(
        label = "When Cause List Loads",
        badge = "Cause List",
        description = "Fires immediately after live eCourts Cause List entries finish syncing."
    ),
    ON_CIVIL_CRIMINAL_SWITCH(
        label = "On Civil / Criminal Switch",
        badge = "Court Switch",
        description = "Fires whenever the Civil/Criminal Cause List switches courts."
    ),
    ON_INTERVAL_TIMER(
        label = "Auto Interval Timer",
        badge = "Timer",
        description = "Runs automatically on a repeating timer interval (minimum 15 seconds) while the app is open."
    ),
    CUSTOM_RULE_MATCH(
        label = "Custom Rule Trigger",
        badge = "Custom Rule",
        description = "Fires automatically whenever the current screen matches your text, regex, or field selector condition."
    )
}

/**
 * Sandboxed actions that an App Extension Script can execute inside eCourts AI.
 */
enum class ScriptActionType(
    val label: String,
    val param1Hint: String,
    val param2Hint: String = "",
    val param3Hint: String = ""
) {
    RUN_CUSTOM_JS(
        label = "Run Custom JS Code",
        param1Hint = "JavaScript code using screen.select(), screen.getText(), ui.addButton(), ui.showResult(), clipboard.copy(), app.askAi(), storage"
    ),
    EXTRACT_SCREEN_INFO(
        label = "Select Screen Info",
        param1Hint = "Selector (e.g. activeCase.cnr, causeList.entries[*].caseNumber, regex:[A-Z]{4}\\d{12}, @label:Stage)",
        param2Hint = "Action: SHOW, COPY, or ASK_AI",
        param3Hint = "Optional title or AI prompt prefix"
    ),
    ADD_UI_BUTTON(
        label = "Add UI Button",
        param1Hint = "Button label (e.g. Copy Screen CNRs)",
        param2Hint = "Target screen: ALL_SCREENS, AI, CASE_STATUS, CAUSE_LIST, MY_CASES, CASE_HISTORY",
        param3Hint = "Optional JS code to run on tap"
    ),
    COPY_TO_CLIPBOARD(
        label = "Copy to Clipboard",
        param1Hint = "Text or selector template (supports {{selected}}, {{court}}, {{case_number}}, {{screen_text}})"
    ),
    RUN_AI_PROMPT(
        label = "Run Gemini AI Task",
        param1Hint = "AI prompt template (supports {{today}}, {{court}}, {{district}}, {{case_number}}, {{selected}}, {{saved_count}})"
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
        param1Hint = "Message text (supports {{court}}, {{case_number}}, {{selected}}, {{list_type}}, {{saved_count}})"
    ),
    SUMMARIZE_CAUSE_LIST(
        label = "AI Summarize Cause List",
        param1Hint = "Optional focus instruction (e.g. 'Highlight criminal bail & evidence stages')"
    )
}

data class ScriptActionStep(
    val type: ScriptActionType,
    val param1: String = "",
    val param2: String = "",
    val param3: String = ""
)

data class AppExtensionScript(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val trigger: ScriptTriggerEvent = ScriptTriggerEvent.MANUAL_QUICK_BUTTON,
    val triggerCondition: ScriptTriggerCondition = ScriptTriggerCondition(),
    val customCode: String = "",
    val uiButtons: List<ScriptUiButtonConfig> = emptyList(),
    val actions: List<ScriptActionStep> = emptyList(),
    val scriptStorageJson: String = "{}",
    val enabled: Boolean = true,
    val isBuiltIn: Boolean = false,
    val iconTag: String = "bolt",
    val runCount: Int = 0,
    val lastRunAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ScriptExecutionLog(
    val id: String = UUID.randomUUID().toString(),
    val scriptId: String,
    val scriptName: String,
    val triggerLabel: String,
    val summary: String,
    val consoleOutput: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
    val success: Boolean = true
)

data class ScriptResultPopup(
    val title: String,
    val content: String,
    val scriptName: String
)

data class LiveDebugTelemetry(
    val lastAiLatencyMs: Long = 0L,
    val lastEventLabel: String = "Ready",
    val lastCourtSwitchNote: String? = null,
    val totalScriptRuns: Int = 0
)

/**
 * Built-in Chrome-extension-style starter scripts installed out of the box in eCourts AI.
 */
fun defaultBuiltInAppScripts(): List<AppExtensionScript> = listOf(
    AppExtensionScript(
        id = "builtin_screen_cnr_extractor",
        name = "Screen CNR & Case Extractor",
        description = "Adds a custom 'Extract CNRs' UI button on Case Status, Cause List, My Cases & Case History. Runs custom JS to read the screen view, select all visible CNRs/case numbers, and copy them.",
        trigger = ScriptTriggerEvent.MANUAL_QUICK_BUTTON,
        customCode = """
            const cnrs = screen.select("regex:[A-Z]{4}[0-9]{12}");
            const causeCases = screen.select("causeList.entries[*].caseNumber");
            const searchCases = screen.select("search.results[*].caseNumber");
            const activeCnr = screen.select("activeCase.cnr");
            const unique = Array.from(new Set(
              [].concat(activeCnr || [], cnrs || [], causeCases || [], searchCases || [])
                .filter(Boolean)
            ));
            console.log("Screen:", screen.getState().activeScreen, "Items found:", unique.length);
            if (unique.length === 0) {
              ui.toast("No CNRs or case numbers visible on this screen right now.");
              return "0 items";
            }
            const output = unique.join("\n");
            clipboard.copy(output);
            ui.showResult("Extracted From " + screen.getState().activeScreen + " (" + unique.length + ")", output);
            return "Extracted & copied " + unique.length + " item(s)";
        """.trimIndent(),
        uiButtons = listOf(
            ScriptUiButtonConfig(
                id = "btn_extract_screen_cnrs",
                label = "Extract Screen CNRs",
                iconTag = "copy",
                targetScreen = ScriptUiTarget.ALL_SCREENS,
                slot = ScriptUiButtonSlot.TOP_RIBBON,
                accentHex = "#0EA5E9",
                scriptId = "builtin_screen_cnr_extractor"
            )
        ),
        enabled = true,
        isBuiltIn = true,
        iconTag = "code"
    ),
    AppExtensionScript(
        id = "builtin_urgent_stage_watchdog",
        name = "Urgent Stage Auto-Watchdog",
        description = "Custom rule trigger: automatically scans visible screen data for Bail, Judgment, or Stay mentions and alerts you with the matched cases.",
        trigger = ScriptTriggerEvent.CUSTOM_RULE_MATCH,
        triggerCondition = ScriptTriggerCondition(
            targetScreen = ScriptUiTarget.CAUSE_LIST,
            regexPattern = "(?i)\\b(bail|judgment|final arguments|stay|urgent)\\b",
            cooldownSeconds = 20
        ),
        customCode = """
            const state = screen.getState();
            const entries = (state.causeList && state.causeList.entries) ? state.causeList.entries : [];
            const urgent = entries.filter(e =>
              /(bail|judgment|final|stay|urgent)/i.test((e.stage || "") + " " + (e.purpose || "") + " " + (e.parties || ""))
            );
            console.log("Urgent watchdog matched:", urgent.length, "of", entries.length);
            if (urgent.length > 0) {
              const preview = urgent.slice(0, 3).map(e => "#" + e.serialNo + " " + e.caseNumber).join(", ");
              ui.toast("Urgent Watchdog: " + urgent.length + " priority item(s) — " + preview);
              return "Flagged " + urgent.length + " urgent entries";
            }
            return "No urgent entries";
        """.trimIndent(),
        enabled = true,
        isBuiltIn = true,
        iconTag = "radar"
    ),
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
        iconTag = "alarm"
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
        iconTag = "radar"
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
        iconTag = "brief"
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
        iconTag = "translate"
    ),
    AppExtensionScript(
        id = "builtin_quick_pr_draft",
        name = "1-Tap PR Bond & Application",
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
        iconTag = "draft"
    )
)

// --- JSON Serialization Helpers for Import / Export & Local Persistence ---

fun ScriptUiButtonConfig.toJsonObject(): JSONObject = JSONObject().apply {
    put("id", id)
    put("label", label)
    put("iconTag", iconTag)
    put("targetScreen", targetScreen.name)
    put("slot", slot.name)
    put("accentHex", accentHex)
    if (onClickCode.isNotBlank()) put("onClickCode", onClickCode)
    if (scriptId.isNotBlank()) put("scriptId", scriptId)
}

fun parseScriptUiButtonObject(obj: JSONObject, fallbackScriptId: String = ""): ScriptUiButtonConfig {
    val target = ScriptUiTarget.entries.firstOrNull {
        it.name.equals(obj.optString("targetScreen"), ignoreCase = true) ||
            it.name.equals(obj.optString("screen"), ignoreCase = true)
    } ?: ScriptUiTarget.ALL_SCREENS
    val slot = ScriptUiButtonSlot.entries.firstOrNull {
        it.name.equals(obj.optString("slot"), ignoreCase = true)
    } ?: ScriptUiButtonSlot.TOP_RIBBON
    val rawAccent = obj.optString("accentHex").ifBlank { obj.optString("color") }.trim()
    val safeAccent = if (Regex("^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$").matches(rawAccent)) rawAccent else "#1D4ED8"
    return ScriptUiButtonConfig(
        id = obj.optString("id").trim().ifBlank { UUID.randomUUID().toString() },
        label = obj.optString("label").trim().ifBlank { "Run Script" }.take(32),
        iconTag = obj.optString("iconTag").ifBlank { obj.optString("icon") }.trim().ifBlank { "bolt" },
        targetScreen = target,
        slot = slot,
        accentHex = safeAccent,
        onClickCode = obj.optString("onClickCode").ifBlank { obj.optString("code") },
        scriptId = obj.optString("scriptId").trim().ifBlank { fallbackScriptId }
    )
}

fun ScriptTriggerCondition.toJsonObject(): JSONObject = JSONObject().apply {
    put("targetScreen", targetScreen.name)
    if (textContains.isNotBlank()) put("textContains", textContains)
    if (regexPattern.isNotBlank()) put("regexPattern", regexPattern)
    if (fieldPath.isNotBlank()) put("fieldPath", fieldPath)
    if (fieldEquals.isNotBlank()) put("fieldEquals", fieldEquals)
    if (intervalSeconds > 0) put("intervalSeconds", intervalSeconds)
    put("cooldownSeconds", cooldownSeconds)
}

fun parseScriptTriggerConditionObject(obj: JSONObject?): ScriptTriggerCondition {
    if (obj == null) return ScriptTriggerCondition()
    val target = ScriptUiTarget.entries.firstOrNull {
        it.name.equals(obj.optString("targetScreen"), ignoreCase = true)
    } ?: ScriptUiTarget.ALL_SCREENS
    return ScriptTriggerCondition(
        targetScreen = target,
        textContains = obj.optString("textContains"),
        regexPattern = obj.optString("regexPattern"),
        fieldPath = obj.optString("fieldPath"),
        fieldEquals = obj.optString("fieldEquals"),
        intervalSeconds = obj.optInt("intervalSeconds", 0).coerceAtLeast(0),
        cooldownSeconds = obj.optInt("cooldownSeconds", 5).coerceIn(0, 3600)
    )
}

fun AppExtensionScript.toJsonObject(): JSONObject = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("description", description)
    put("trigger", trigger.name)
    put("triggerCondition", triggerCondition.toJsonObject())
    if (customCode.isNotBlank()) put("customCode", customCode)
    if (uiButtons.isNotEmpty()) {
        val btnArr = JSONArray()
        uiButtons.forEach { btnArr.put(it.toJsonObject()) }
        put("uiButtons", btnArr)
    }
    if (scriptStorageJson.isNotBlank() && scriptStorageJson != "{}") {
        put("scriptStorageJson", scriptStorageJson)
    }
    put("enabled", enabled)
    put("isBuiltIn", isBuiltIn)
    put("iconTag", iconTag)
    put("runCount", runCount)
    if (lastRunAtMillis != null) put("lastRunAtMillis", lastRunAtMillis)
    put("createdAtMillis", createdAtMillis)
    val stepsArr = JSONArray()
    actions.forEach { step ->
        stepsArr.put(
            JSONObject().apply {
                put("type", step.type.name)
                put("param1", step.param1)
                if (step.param2.isNotBlank()) put("param2", step.param2)
                if (step.param3.isNotBlank()) put("param3", step.param3)
            }
        )
    }
    put("actions", stepsArr)
}

fun parseAppExtensionScriptJson(rawJson: String): Result<AppExtensionScript> = runCatching {
    val obj = JSONObject(rawJson.trim())
    parseAppExtensionScriptObject(obj)
}

fun parseAppExtensionScriptObject(obj: JSONObject): AppExtensionScript {
    val resolvedId = obj.optString("id").trim().ifBlank { UUID.randomUUID().toString() }
    val name = obj.optString("name").trim().ifBlank { "Custom App Script" }
    val desc = obj.optString("description").trim().ifBlank { "Custom automation extension." }
    val trigger = ScriptTriggerEvent.entries.firstOrNull {
        it.name.equals(obj.optString("trigger"), ignoreCase = true)
    } ?: ScriptTriggerEvent.MANUAL_QUICK_BUTTON
    val triggerCondition = parseScriptTriggerConditionObject(obj.optJSONObject("triggerCondition"))
    val customCode = obj.optString("customCode").ifBlank { obj.optString("code") }
    val buttonsArr = obj.optJSONArray("uiButtons")
    val uiButtons = buildList {
        if (buttonsArr != null) {
            for (i in 0 until buttonsArr.length()) {
                val bObj = buttonsArr.optJSONObject(i) ?: continue
                add(parseScriptUiButtonObject(bObj, fallbackScriptId = resolvedId))
            }
        }
    }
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
                        param3 = sObj.optString("param3")
                    )
                )
            }
        }
    }
    val storageRaw = obj.optString("scriptStorageJson").trim().ifBlank { "{}" }
    val safeStorage = runCatching { JSONObject(storageRaw).toString() }.getOrElse { "{}" }

    return AppExtensionScript(
        id = resolvedId,
        name = name,
        description = desc,
        trigger = trigger,
        triggerCondition = triggerCondition,
        customCode = customCode,
        uiButtons = uiButtons,
        actions = steps,
        scriptStorageJson = safeStorage,
        enabled = obj.optBoolean("enabled", true),
        isBuiltIn = obj.optBoolean("isBuiltIn", false),
        iconTag = obj.optString("iconTag", "bolt").ifBlank { "bolt" },
        runCount = obj.optInt("runCount", 0),
        lastRunAtMillis = if (obj.has("lastRunAtMillis") && !obj.isNull("lastRunAtMillis")) {
            obj.optLong("lastRunAtMillis")
        } else null,
        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
    )
}
