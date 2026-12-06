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

    // 2. Court & Smart Automation
    val smartCivilCriminalAutoSwitch: Boolean = true,
    val smartPartyQueryCleaner: Boolean = true,
    val checkSavedCasesBeforeLiveLookup: Boolean = true,
    val smartClipboardCnrDetector: Boolean = true,

    // 3. UI, Visuals & Motion
    val judicialAnimationsEnabled: Boolean = true,
    val richAiTablesAndColorsEnabled: Boolean = true,
    val compactChatBubbles: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,

    // 4. Developer & Debug Mode
    val developerModeEnabled: Boolean = false,
    val showAiToolCallBadges: Boolean = true,
    val showLiveDebugHud: Boolean = false,
    val verboseSyncDiagnostics: Boolean = false,
    val appScriptsEngineEnabled: Boolean = true
)

/**
 * Events inside eCourts AI that can trigger Chrome-extension-style App Scripts automatically.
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
    ON_SCREEN_CHANGE(
        label = "When Screen View Changes",
        badge = "Screen Watch",
        description = "Reads the active screen view automatically whenever content or tabs change."
    ),
    ON_TEXT_MATCH_ON_SCREEN(
        label = "When Screen Text Matches",
        badge = "Screen Match",
        description = "Auto-triggers whenever the live screen contains your condition keyword or pattern."
    ),
    ON_TIMER_INTERVAL(
        label = "Auto-Run Interval",
        badge = "Auto Timer",
        description = "Runs automatically on a periodic schedule while the app is open."
    )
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
 */
enum class ScriptActionType(
    val label: String,
    val param1Hint: String,
    val param2Hint: String = "",
    val param3Hint: String = ""
) {
    RUN_AI_PROMPT(
        label = "Run Gemini AI Task",
        param1Hint = "AI prompt template (supports {{today}}, {{court}}, {{screen_selected}}, {{screen_text}}, {{saved_count}})"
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
        param1Hint = "Message text (supports {{court}}, {{screen_selected}}, {{case_number}}, {{saved_count}})"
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
    val conditionExpression: String = "",
    val customCode: String = "",
    val actions: List<ScriptActionStep> = emptyList(),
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
    val timestampMillis: Long = System.currentTimeMillis(),
    val success: Boolean = true
)

data class LiveDebugTelemetry(
    val lastAiLatencyMs: Long = 0L,
    val lastEventLabel: String = "Ready",
    val lastCourtSwitchNote: String? = null,
    val totalScriptRuns: Int = 0
)

/**
 * Built-in Chrome-extension-style starter scripts installed out of the box in eCourts AI v3.0.0.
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
        iconTag = "draft"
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
        iconTag = "radar"
    )
)

// --- JSON Serialization Helpers for Import / Export & Local Persistence ---

fun AppExtensionScript.toJsonObject(): JSONObject = JSONObject().apply {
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
                        param3 = sObj.optString("param3")
                    )
                )
            }
        }
    }
    return AppExtensionScript(
        id = obj.optString("id").trim().ifBlank { UUID.randomUUID().toString() },
        name = name,
        description = desc,
        trigger = trigger,
        conditionExpression = obj.optString("conditionExpression").trim(),
        customCode = obj.optString("customCode").trim(),
        actions = steps,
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
