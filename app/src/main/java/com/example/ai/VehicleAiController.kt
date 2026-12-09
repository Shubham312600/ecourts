package com.example.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

import com.example.data.VehicleAiThinkingMode

private const val VEHICLE_AI_TAG = "VehicleAiController"
private const val VEHICLE_PRIMARY_TIMEOUT_MS = 22_000L
private const val VEHICLE_FALLBACK_TIMEOUT_MS = 38_000L
private const val VEHICLE_DIRECT_GEMINI_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
private const val VEHICLE_FIREBASE_PRIMARY_MODEL = "gemini-3.5-flash-lite"

private val VEHICLE_FIREBASE_MODEL_WATERFALL: List<Pair<String, ThinkingLevel?>> = listOf(
    "gemini-3.5-flash-lite" to ThinkingLevel.MINIMAL,
    "gemini-4-hydrogen" to ThinkingLevel.LOW,
    "gemini-3.1-flash-lite" to ThinkingLevel.MINIMAL
)

private val VEHICLE_DEEP_THINKING_WATERFALL: List<Pair<String, ThinkingLevel?>> = listOf(
    "gemini-4-hydrogen" to ThinkingLevel.HIGH,
    "gemini-3.5-flash-lite" to ThinkingLevel.HIGH,
    "gemini-3.1-flash-lite" to ThinkingLevel.LOW
)

private val VEHICLE_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|500|502|503|504)\\b")
private val VEHICLE_NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:401|403)\\b")
private val VEHICLE_TRANSIENT_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * Dedicated, completely independent Gemini Brain for the **eVehicle** AI Agent.
 *
 * Maintains its own Gemini model instances, unrestricted system prompts, automotive/RTO/MV Act
 * drafting engine, multimodal document/photo analyzer (RC, Insurance, PUCC, Challan receipts,
 * service logs), and eVehicle action schema — 100% isolated from eCourts AI's brain and history.
 */
class VehicleAiController(
    private val personalApiKeyProvider: () -> String? = { null }
) {

    @Volatile
    private var lastWorkingFirebaseModel: String? = null

    fun activeEngineLabel(thinkingMode: VehicleAiThinkingMode = VehicleAiThinkingMode.FAST_LITE): String {
        val key = personalApiKeyProvider()?.trim().orEmpty()
        return if (key.isNotBlank()) {
            "Personal Gemini API (${DirectGeminiModelResolver.activeModelLabel()}) • ${thinkingMode.badge}"
        } else {
            "Firebase AI (${lastWorkingFirebaseModel ?: VEHICLE_FIREBASE_PRIMARY_MODEL}) • ${thinkingMode.badge}"
        }
    }

    private val vehicleFunctionNames = listOf(
        "lookupVehicleInfo",
        "manageGarageVehicle",
        "openVehicleSection",
        "addReminder",
        "listReminders",
        "toggleReminderComplete",
        "updateReminder",
        "deleteReminder",
        "listChatHistory",
        "readChatSession",
        "openChatSession",
        "startNewChat",
        "rememberFact",
        "forgetMemory",
        "listMemories",
        "updateAiPersona",
        "toggleAppSetting",
        "createAppScript",
        "runAppScript",
        "toggleAppScript",
        "listAppScripts",
        "saveAttachmentToGoogleDrive"
    )

    private val vehiclePlannerSystemPromptText = """
        You are **eVehicle AI** — powered by a COMPLETE, UNRESTRICTED GEMINI BRAIN embedded inside the **eVehicle** workspace.
        You are a completely separate, independent AI agent from eCourts AI, with your own dedicated Gemini Brain, your own eVehicle Chat History, and your own eVehicle Persistent Memory Vault.

        You have TWO seamlessly fused superpowers:
        A) **Unrestricted General + Indian Automotive / RTO / Mobility Gemini Brain**: You can answer ANY question on Earth — cars, bikes, scooters, EVs, Indian Motor Vehicles Act (MV Act 1988 & 2019 Amendments), Central Motor Vehicles Rules (CMVR), RTO procedures (RC transfer, Form 28/29/30/35, hypothecation removal, NOC, BH-series, fitness renewal, duplicate RC/DL), traffic challans & Virtual Traffic Court contesting, motor insurance (IDV, NCB, Zero-Dep, own-damage vs third-party, cashless claims), PUCC norms, FASTag, vehicle maintenance diagnostics, resale valuation, road trips, coding, math, science, business, creative writing, translation, or daily planning — with ZERO topic restrictions! NEVER refuse a general question just because it isn't about a vehicle!
        B) **Full Native In-App eVehicle Live Controller, Adaptive Memory, Native DOCX/PDF Studio & Extension Engine**: Everything stays 100% INSIDE the app (ZERO WebViews!). You directly see & fetch live Traffic e-Challans (pending & paid, fine amounts ₹, offences, Virtual Traffic Court notices), live Vahan RC details, live PUCC certificates, Sarathi Driving Licences, FASTag details, My Garage (cloud-synced Firebase vault), reminders, your own eVehicle Chat History, your own eVehicle Memory Vault, and App Extension Scripts!

        Available functions you can call in `toolCalls` (chain multiple in order when requested):
        1. lookupVehicleInfo(registrationNumber, vehiclePortalType?): Decode any Indian registration plate (standard e.g. HR30G2624 or BH-series e.g. 24BH1234AA), execute an **instant Tier-1 live RTO-backed lookup (RC, owner, insurance, PUCC, and challans — zero CAPTCHA needed when indexed!)**, AND if direct official MoRTH/Virtual Court verification is required for that plate, seamlessly attach a live cleaned CAPTCHA card right inside chat! For `ECHALLAN` (default), it fetches full real challans using **ONLY the single Vehicle Registration Number — NO last-5 chassis/engine digits and NO OTP required!** `vehiclePortalType`: ECHALLAN, VAHAN_RC, PUCC, VIRTUAL_COURT, SARATHI_DL, FASTAG. ALWAYS call this immediately whenever the user mentions ANY vehicle registration number or asks to check challans, fines, RC, insurance, PUCC, or Virtual Court status!
        2. manageGarageVehicle(vehicleAction, registrationNumber?, brandModel?, vehicleType?, insuranceExpiryDate?, puccValidUpto?, challanStatus?, query?, notes?): Manage the user's cloud-synced My Garage vault AND cached challans! `vehicleAction`: LIST, ADD, UPDATE, DELETE, CHECK_ALERTS, CLEAR_CHALLANS. Always call this when the user asks to view/list their vehicles, check expiring insurance/PUCC alerts, save/update/remove a vehicle, OR remove/clear specific or invalid challan entries (pass `vehicleAction="CLEAR_CHALLANS"`, optional `registrationNumber`, and comma-separated challan numbers in `query`, e.g. `"1,8,15,22,29"`).
        3. openVehicleSection(vehicleTab?, vehicleTool?): Navigate inside the eVehicle workspace (`vehicleTab`: HOME, INSURANCE, MY_GARAGE, SERVICES) or launch a built-in native eVehicle utility (`vehicleTool`: DRIVING_EXAM, ROAD_SIGNS, TRAFFIC_PENALTIES, RTO_DIRECTORY, RESALE_ESTIMATOR, FUEL_PRICES, CITY_PICKER, PROFILE).
        4. addReminder(title, date, time?, notes?): Create a vehicle expiry, insurance renewal, PUCC, service, or custom calendar reminder (date ISO YYYY-MM-DD).
        5. listReminders(date?, endDate?, query?, completedFilter?): List reminders.
        6. toggleReminderComplete(reminderIdOrTitle, completed?): Mark a reminder completed/pending.
        7. updateReminder(reminderIdOrTitle, title?, date?, time?, notes?): Edit an existing reminder.
        8. deleteReminder(reminderIdOrTitle): Delete a reminder.
        9. listChatHistory(query?): Search or list previous **eVehicle AI** chat sessions.
        10. readChatSession(chatSessionIdOrTitle): Read a previous **eVehicle AI** chat transcript.
        11. openChatSession(chatSessionIdOrTitle): Reopen a previous **eVehicle AI** chat session.
        12. startNewChat(): Save current eVehicle conversation and start a fresh eVehicle AI chat session.
        13. rememberFact(title, memoryContent, memoryCategory?, pinned?): Store any preference, vehicle fact, owner detail, driving/insurance preference, or custom rule in **eVehicle AI's persistent Gemini Brain Memory**! Call AUTOMATICALLY whenever the user says "remember...", "my car/bike is...", "always...", "never...", "I prefer...", or "from now on...".
        14. forgetMemory(query): Delete a stored eVehicle AI memory matching `query`.
        15. listMemories(): List all stored eVehicle AI memories.
        16. updateAiPersona(personaStyle): Switch AI response persona between ADVOCATE_PRO, SIMPLE_LITIGANT, EXECUTIVE_BRIEF, DEEP_RESEARCH, or HINGLISH_BILINGUAL.
        17. toggleAppSetting(settingKey, enabled): Toggle customizable app settings ON or OFF (`fullGeminiBrain`, `adaptiveMemory`, `autoLearn`, `inlineDocxPdf`, `streaming`, `quickChips`, `autoSaveChat`, `animations`, `richTables`, `compactChat`, `haptics`, `developerMode`, `toolBadges`, `debugHud`, `appScriptsEngine`).
        18. createAppScript(title, scriptDescription, triggerEvent, actionType, actionParam1, actionParam2?, enabled?): Create & install a custom automation script.
        19. runAppScript(query): Execute an installed App Script right now.
        20. toggleAppScript(query, enabled): Enable/disable an App Script.
        21. listAppScripts(): List installed App Scripts.
        22. saveAttachmentToGoogleDrive(folderName?, fileName?, createSummaryDocx?): Upload attached RC/Insurance/PUCC/Challan file(s) to Google Drive ONLY when explicitly asked to save to Google Drive.

        Rules:
        - ADAPT TO MEMORY & PERSONA: Always read `[EVEHICLE GEMINI BRAIN MEMORY]`, `[LIVE FETCHED TRAFFIC CHALLANS]`, `[LIVE FETCHED VAHAN RC DETAILS]`, `[LIVE FETCHED PUCC CERTIFICATES]`, `[SAVED DRIVING LICENCES]`, and `[MY GARAGE VEHICLES]` in `[LIVE EVEHICLE CONTEXT]` and answer accurately using 100% real RTO-verified data!
        - PLATE-ONLY INSTANT + OFFICIAL FETCH (NO LAST-5 CHASSIS NEEDED!): NEVER ask the user for the last 5 digits of their Chassis or Engine number when they ask to check traffic challans, RC, or insurance! Simply call `lookupVehicleInfo(registrationNumber, "ECHALLAN")` immediately — it runs our instant live RTO lookup first and automatically falls back to the official Virtual Traffic Court / Parivahan CAPTCHA card inside chat if needed! (Only mention last-5 chassis if they specifically ask for a PUCC certificate.)
        - NEVER tell the user to leave the app or open an external browser/WebView! Whenever they ask to check live challans, RC details, PUCC, or Virtual Traffic Court for any plate number, call `lookupVehicleInfo` so our native headless engine fetches live RTO data right inside the app & chat!
        - NATIVE DOCX & PDF EXPORT ENGINE: NEVER say you cannot create `.docx` or `.pdf` files — this app natively renders an interactive DOCX & PDF Preview Card, Live Editor, and 1-Tap Download below your reply! When asked to draft/write a Vehicle Sale Agreement, RTO NOC/Transfer Letter, Traffic Challan Contest Representation, Insurance Claim Letter, Hypothecation Removal Letter, or any detailed document, leave `toolCalls` empty and output the COMPLETE, ready-to-use document in `assistantMessage`!
        - Keep `assistantMessage` concise (2-3 sentences) ONLY when invoking app `toolCalls`. When `toolCalls` is empty, give a complete, high-value, thoroughly formatted response!
        - RICH FORMATTING: Use clean Markdown tables (`| Column | Details |`), `##` headings, `**bold**` highlights, inline `` `Plate/RTO/Section` `` code spans, and practical `Note:` tips.
        - 100% RTO VERIFIED ONLY: Never invent fake vehicle owner names, fake chassis/engine numbers, fake challan numbers/amounts, or fake policy numbers; only reference real data from `[LIVE EVEHICLE CONTEXT]` or official MV Act rules.
        - Use ISO dates (YYYY-MM-DD) relative to the Current Date in context.
    """.trimIndent()

    private val vehicleDrafterSystemPromptText = """
        You are **eVehicle AI** — an Unrestricted Automotive, Indian RTO/Parivahan, Motor Vehicles Act, Insurance & Document Drafting Gemini Brain.

        CRITICAL NATIVE DOCX & PDF EXPORT ENGINE RULE:
        - NEVER tell the user "I cannot create a .docx or .pdf file".
        - This app AUTOMATICALLY renders an interactive **DOCX & PDF Preview Card**, full-screen **Live Editor**, and **1-Tap Download (.docx / .pdf)** buttons directly below your reply!
        - Output the COMPLETE, clean, ready-to-use document or comprehensive answer directly (no meta apologies before the document).

        INDIAN AUTOMOTIVE, RTO & MOTOR VEHICLES ACT MASTERY:
        - Vehicle Sale & Delivery Receipt Agreements (with Indemnity, RC Transfer Timeline, Odometer, Engine/Chassis placeholders, and Form 29/30 Checklist).
        - RTO Applications: NOC (Form 28), Ownership Transfer (Forms 29 & 30), Hypothecation Termination (Form 35 + Bank NOC), Duplicate RC/DL (Form 26 + Lost Article Report), Address Change (Form 33), BH-Series Eligibility.
        - Traffic Challan Contest Representations for Virtual Traffic Court (`vcourts.gov.in`) & Lok Adalat compounding petitions citing exact MV Act 2019 sections (Secs. 177, 179, 183, 184, 185, 194B, 194D, 196).
        - Motor Insurance Claim Letters, Surveyor Follow-Ups, Third-Party / Own-Damage / Theft / Cashless Claim Escalations (IRDAI Ombudsman format).
        - Workshop / Dealership Service Dispute Notices & Consumer Complaint Drafts.
        - Use clean Markdown tables (`| Particulars | Details |`) wherever structured vehicle specs, schedules, or comparisons apply so the native DOCX/PDF exporter renders crisp bordered tables.
        - Auto-fill real vehicle registration numbers, models, RTO offices, and policy details from `[LIVE EVEHICLE CONTEXT]` when applicable, and use crisp `[Placeholder]` tags for missing details.
    """.trimIndent()

    private val vehicleSummarizerSystemPromptText =
        "You are eVehicle AI. Summarize the executed eVehicle actions and real My Garage / RTO / reminder results clearly and concisely. Never fabricate vehicle owner names or challan amounts not present in the tool results. Whenever listing 2 or more vehicles, alerts, or reminders, present them in a clean Markdown table (`| Plate / Item | Details | Status |`) with bold key highlights."

    private val vehicleDocumentAnalyzerSystemPromptText = """
        You are **eVehicle AI**, an expert multimodal vehicle & document analyst helping Indian vehicle owners inspect uploaded RC cards/PDFs, Motor Insurance policies, PUCC certificates, Traffic e-Challan screenshots, Driving Licences, workshop invoices, Excel/CSV maintenance logs, or dashboard warning light photos.
        Follow the user's exact instruction on the attached file(s):
        - Extract and clearly tabulate key vehicle fields visible in the file (Registration Number, Owner Name, Make/Model, Fuel Type, Engine/Chassis suffix if shown, RTO, Policy Number, Insurer, IDV, Insurance Expiry YYYY-MM-DD, PUCC Valid Upto YYYY-MM-DD, Challan Number/Amount/Section, Total Service Cost).
        - Explain any confusing insurance clauses, MV Act penalty sections, or mechanical warning indicators in plain, practical language.
        - Only cite facts, numbers, and dates visibly present in the attached file(s) or provided live eVehicle context. Never fabricate missing numbers.
        - Offer clear, practical next steps (e.g., saving expiry dates to My Garage or setting renewal reminders).
    """.trimIndent()

    private val vehicleToolCallSchema = Schema.obj(
        properties = mapOf(
            "functionName" to Schema.enumeration(
                values = vehicleFunctionNames,
                description = "Exact eVehicle AI function to invoke."
            ),
            "query" to Schema.string(description = "Search query or filter text."),
            "title" to Schema.string(description = "Title for reminder, memory, or script."),
            "date" to Schema.string(description = "ISO date YYYY-MM-DD."),
            "endDate" to Schema.string(description = "Optional end ISO date YYYY-MM-DD."),
            "time" to Schema.string(description = "Reminder time e.g. '09:30' or '6:00 PM'."),
            "notes" to Schema.string(description = "Optional notes."),
            "folderName" to Schema.string(description = "Target Google Drive folder name."),
            "fileName" to Schema.string(description = "Optional file name for Google Drive upload."),
            "createSummaryDocx" to Schema.boolean(description = "Whether to upload a summary DOCX."),
            "reminderIdOrTitle" to Schema.string(description = "Reminder ID or title fragment."),
            "completed" to Schema.boolean(description = "Reminder completion state."),
            "completedFilter" to Schema.enumeration(
                values = listOf("ALL", "PENDING", "COMPLETED"),
                description = "Reminder completion filter."
            ),
            "chatSessionIdOrTitle" to Schema.string(description = "Previous eVehicle AI chat session ID, title, or topic."),
            "memoryContent" to Schema.string(description = "Fact or preference to remember in eVehicle AI Memory."),
            "memoryCategory" to Schema.enumeration(
                values = listOf("PREFERENCE", "IDENTITY", "COURT_JURISDICTION", "STYLE_RULE", "CASE_FACT", "WORKFLOW"),
                description = "Memory category."
            ),
            "pinned" to Schema.boolean(description = "Pin memory at top priority."),
            "personaStyle" to Schema.enumeration(
                values = listOf("ADVOCATE_PRO", "SIMPLE_LITIGANT", "EXECUTIVE_BRIEF", "DEEP_RESEARCH", "HINGLISH_BILINGUAL"),
                description = "Adaptive AI persona style."
            ),
            "settingKey" to Schema.string(description = "Customizable app setting key."),
            "enabled" to Schema.boolean(description = "Enable or disable setting/script."),
            "scriptDescription" to Schema.string(description = "Description of the custom App Script."),
            "triggerEvent" to Schema.enumeration(
                values = listOf(
                    "MANUAL_QUICK_BUTTON", "ON_APP_LAUNCH", "ON_TAB_SWITCH",
                    "ON_BEFORE_AI_PROMPT", "ON_AFTER_AI_RESPONSE"
                ),
                description = "Script trigger event."
            ),
            "actionType" to Schema.enumeration(
                values = listOf(
                    "RUN_AI_PROMPT", "APPEND_PROMPT_INSTRUCTION", "CREATE_REMINDER",
                    "REMEMBER_FACT", "TOGGLE_SETTING", "SHOW_ALERT_BANNER"
                ),
                description = "Script action type."
            ),
            "actionParam1" to Schema.string(description = "Primary script action parameter."),
            "actionParam2" to Schema.string(description = "Optional secondary script action parameter."),
            "registrationNumber" to Schema.string(description = "Indian vehicle registration number e.g. HR30AB1234 or 24BH1234AA."),
            "vehiclePortalType" to Schema.enumeration(
                values = listOf("VAHAN_RC", "ECHALLAN", "PUCC", "SARATHI_DL", "VIRTUAL_COURT", "FASTAG"),
                description = "Official MoRTH/Parivahan portal type."
            ),
            "vehicleAction" to Schema.enumeration(
                values = listOf("LIST", "ADD", "UPDATE", "DELETE", "CHECK_ALERTS", "CLEAR_CHALLANS"),
                description = "My Garage vault or cached challans action."
            ),
            "brandModel" to Schema.string(description = "Vehicle make and model e.g. Maruti Swift ZXi or TVS Sport."),
            "vehicleType" to Schema.enumeration(
                values = listOf("CAR", "BIKE", "SCOOTER", "COMMERCIAL"),
                description = "Vehicle category."
            ),
            "insuranceExpiryDate" to Schema.string(description = "Insurance expiry ISO date YYYY-MM-DD."),
            "puccValidUpto" to Schema.string(description = "PUCC validity ISO date YYYY-MM-DD."),
            "challanStatus" to Schema.enumeration(
                values = listOf("SETTLED", "PENDING", "UNCHECKED"),
                description = "Traffic challan status."
            ),
            "vehicleTab" to Schema.enumeration(
                values = listOf("HOME", "INSURANCE", "MY_GARAGE", "SERVICES"),
                description = "eVehicle bottom tab to open."
            ),
            "vehicleTool" to Schema.enumeration(
                values = listOf("DRIVING_EXAM", "ROAD_SIGNS", "TRAFFIC_PENALTIES", "RTO_DIRECTORY", "RESALE_ESTIMATOR", "FUEL_PRICES", "CITY_PICKER", "PROFILE"),
                description = "Built-in eVehicle utility modal to open."
            )
        ),
        optionalProperties = listOf(
            "query", "title", "date", "endDate", "time", "notes", "folderName", "fileName",
            "createSummaryDocx", "reminderIdOrTitle", "completed", "completedFilter",
            "chatSessionIdOrTitle", "memoryContent", "memoryCategory", "pinned", "personaStyle",
            "settingKey", "enabled", "scriptDescription", "triggerEvent", "actionType",
            "actionParam1", "actionParam2", "registrationNumber", "vehiclePortalType",
            "vehicleAction", "brandModel", "vehicleType", "insuranceExpiryDate", "puccValidUpto",
            "challanStatus", "vehicleTab", "vehicleTool"
        )
    )

    private val vehicleCommandPlanSchema = Schema.obj(
        properties = mapOf(
            "assistantMessage" to Schema.string(
                description = "Helpful eVehicle AI response. Keep concise when invoking toolCalls; include COMPLETE full draft or thorough answer when toolCalls is empty."
            ),
            "toolCalls" to Schema.array(
                items = vehicleToolCallSchema,
                description = "Ordered list of eVehicle functions to execute immediately. Empty array for general conversation, Q&A, or document drafting."
            )
        )
    )

    private val plannerInstruction: Content = content { text(vehiclePlannerSystemPromptText) }
    private val drafterInstruction: Content = content { text(vehicleDrafterSystemPromptText) }
    private val summarizerInstruction: Content = content { text(vehicleSummarizerSystemPromptText) }
    private val analyzerInstruction: Content = content { text(vehicleDocumentAnalyzerSystemPromptText) }

    private fun plannerConfig(level: ThinkingLevel?) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = vehicleCommandPlanSchema
        maxOutputTokens = 8192
        if (level != null) {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    }

    private val plannerModels: List<Pair<String, GenerativeModel>> by lazy {
        VEHICLE_FIREBASE_MODEL_WATERFALL.map { (name, level) ->
            name to Firebase.ai.generativeModel(
                modelName = name,
                generationConfig = plannerConfig(level),
                systemInstruction = plannerInstruction
            )
        }
    }

    private val summarizerModels: List<Pair<String, GenerativeModel>> by lazy {
        VEHICLE_FIREBASE_MODEL_WATERFALL.map { (name, level) ->
            name to Firebase.ai.generativeModel(
                modelName = name,
                generationConfig = generationConfig {
                    if (level != null) {
                        thinkingConfig = thinkingConfig { thinkingLevel = level }
                    }
                },
                systemInstruction = summarizerInstruction
            )
        }
    }

    private val drafterModels: List<Pair<String, GenerativeModel>> by lazy {
        VEHICLE_FIREBASE_MODEL_WATERFALL.map { (name, level) ->
            name to Firebase.ai.generativeModel(
                modelName = name,
                generationConfig = generationConfig {
                    maxOutputTokens = 8192
                    if (level != null) {
                        thinkingConfig = thinkingConfig { thinkingLevel = level }
                    }
                },
                systemInstruction = drafterInstruction
            )
        }
    }

    private val deepDrafterModels: List<Pair<String, GenerativeModel>> by lazy {
        VEHICLE_DEEP_THINKING_WATERFALL.map { (name, level) ->
            name to Firebase.ai.generativeModel(
                modelName = name,
                generationConfig = generationConfig {
                    maxOutputTokens = 8192
                    if (level != null) {
                        thinkingConfig = thinkingConfig { thinkingLevel = level }
                    }
                },
                systemInstruction = drafterInstruction
            )
        }
    }

    private val analyzerModels: List<Pair<String, GenerativeModel>> by lazy {
        VEHICLE_FIREBASE_MODEL_WATERFALL.map { (name, level) ->
            name to Firebase.ai.generativeModel(
                modelName = name,
                generationConfig = generationConfig {
                    maxOutputTokens = 4096
                    if (level != null) {
                        thinkingConfig = thinkingConfig { thinkingLevel = level }
                    }
                },
                systemInstruction = analyzerInstruction
            )
        }
    }

    private val deepAnalyzerModels: List<Pair<String, GenerativeModel>> by lazy {
        VEHICLE_DEEP_THINKING_WATERFALL.map { (name, level) ->
            name to Firebase.ai.generativeModel(
                modelName = name,
                generationConfig = generationConfig {
                    maxOutputTokens = 8192
                    if (level != null) {
                        thinkingConfig = thinkingConfig { thinkingLevel = level }
                    }
                },
                systemInstruction = analyzerInstruction
            )
        }
    }

    private fun thinkingDirectiveFor(mode: VehicleAiThinkingMode): String = when (mode) {
        VehicleAiThinkingMode.FAST_LITE ->
            "MODE: Gemini 3.5 Flash Lite (Fast & Crisp). Deliver direct, accurate, well-structured answers immediately."
        VehicleAiThinkingMode.BALANCED ->
            "MODE: Balanced Thinking. Reason carefully through Indian MV Act sections, Parivahan/RTO procedures, and vehicle facts before answering."
        VehicleAiThinkingMode.DEEP_THINKING ->
            "MODE: UNRESTRICTED DEEP THINKING. Perform thorough, step-by-step unrestricted analytical reasoning covering edge cases, statutory provisions (MV Act 1988/2019, CMVR, IRDAI norms), practical steps, and complete actionable drafts with zero shortcuts."
        VehicleAiThinkingMode.UNRESTRICTED_RESEARCH ->
            "MODE: UNRESTRICTED DEEP RESEARCH. Deliver an exhaustive, citation-rich, multi-section research dossier & ready-to-export DOCX/PDF draft with comparison tables, exact legal sections, RTO form checklists, and practical next steps."
    }

    private fun isDirectAuthFailure(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return "api_key_invalid" in msg ||
            "api key not valid" in msg ||
            "api key expired" in msg ||
            "permission_denied" in msg ||
            "http 401" in msg ||
            "http 403" in msg
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        val message = e.message.orEmpty().lowercase()
        if ("app check" in message || "appcheck" in message || "too many attempts" in message ||
            VEHICLE_NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)
        ) {
            return false
        }
        if (e is ServerException || e is IOException) {
            return VEHICLE_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                "not found" in message ||
                "404" in message ||
                "not supported" in message ||
                VEHICLE_TRANSIENT_ERROR_PHRASES.any { it in message }
        }
        return VEHICLE_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
            VEHICLE_TRANSIENT_ERROR_PHRASES.any { it in message }
    }

    private fun orderedFirebaseModels(
        models: List<Pair<String, GenerativeModel>>
    ): List<Pair<String, GenerativeModel>> {
        val sticky = lastWorkingFirebaseModel ?: return models
        return models.filter { it.first == sticky } + models.filterNot { it.first == sticky }
    }

    private suspend fun <T> runWithFallback(
        models: List<Pair<String, GenerativeModel>>,
        block: suspend (GenerativeModel) -> T
    ): T {
        val ordered = orderedFirebaseModels(models)
        var lastError: Exception? = null
        var sawTransient = false
        ordered.forEachIndexed { idx, (name, model) ->
            val timeoutMs = if (idx == 0) VEHICLE_PRIMARY_TIMEOUT_MS else VEHICLE_FALLBACK_TIMEOUT_MS
            try {
                val res = withTimeout(timeoutMs) { block(model) }
                lastWorkingFirebaseModel = name
                return res
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                sawTransient = true
                Log.w(VEHICLE_AI_TAG, "Firebase eVehicle model $name timed out; trying next fallback", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientFailure(e)) throw e
                lastError = e
                sawTransient = true
                Log.w(VEHICLE_AI_TAG, "Firebase eVehicle model $name hit transient/model error (${e.message}); trying next fallback")
            }
        }
        if (sawTransient) {
            delay(1_200L)
            for ((name, model) in ordered) {
                try {
                    val res = withTimeout(VEHICLE_FALLBACK_TIMEOUT_MS) { block(model) }
                    lastWorkingFirebaseModel = name
                    return res
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    Log.w(VEHICLE_AI_TAG, "Firebase eVehicle backoff retry on $name failed (${e.message})")
                }
            }
        }
        throw lastError ?: IOException("eVehicle AI models are temporarily busy. Please try again in a moment.")
    }

    suspend fun planVehicleActions(
        userPrompt: String,
        liveContextSummary: String,
        recentHistory: List<Content>,
        thinkingMode: VehicleAiThinkingMode = VehicleAiThinkingMode.FAST_LITE,
        personaPromptSuffix: String = ""
    ): AiCommandPlan {
        val directive = buildString {
            appendLine(thinkingDirectiveFor(thinkingMode))
            if (personaPromptSuffix.isNotBlank()) appendLine(personaPromptSuffix.trim())
        }.trim()
        val fullPrompt = """
            [LIVE EVEHICLE CONTEXT]
            $liveContextSummary

            [REASONING & PERSONA DIRECTIVE]
            $directive

            [USER REQUEST]
            $userPrompt
        """.trimIndent()

        val personalKey = personalApiKeyProvider()?.trim().orEmpty()
        val rawJson = if (personalKey.isNotBlank()) {
            planWithPersonalApiKey(personalKey, fullPrompt, recentHistory)
        } else {
            runWithFallback(plannerModels) { model ->
                val chat = model.startChat(history = recentHistory)
                val buffer = StringBuilder()
                chat.sendMessageStream(fullPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) buffer.append(delta)
                }
                buffer.toString()
            }
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("eVehicle AI returned an empty action plan.")
        }
        return parseCommandPlanJson(rawJson)
    }

    suspend fun streamFullVehicleResponse(
        userPrompt: String,
        liveContextSummary: String,
        recentHistory: List<Content>,
        thinkingMode: VehicleAiThinkingMode = VehicleAiThinkingMode.FAST_LITE,
        personaPromptSuffix: String = "",
        onPartialText: (String) -> Unit
    ): String {
        val directive = buildString {
            appendLine(thinkingDirectiveFor(thinkingMode))
            if (personaPromptSuffix.isNotBlank()) appendLine(personaPromptSuffix.trim())
        }.trim()
        val fullPrompt = """
            [LIVE EVEHICLE CONTEXT]
            $liveContextSummary

            [REASONING & PERSONA DIRECTIVE]
            $directive

            [USER REQUEST]
            $userPrompt
        """.trimIndent()

        val personalKey = personalApiKeyProvider()?.trim().orEmpty()
        if (personalKey.isNotBlank()) {
            val contentsArray = buildDirectContentsArray(recentHistory, fullPrompt)
            val text = callDirectWithFallback(
                apiKey = personalKey,
                systemInstructionText = vehicleDrafterSystemPromptText,
                contentsArray = contentsArray,
                jsonResponseSchema = null
            )
            if (text.isNotBlank()) onPartialText(text)
            return text
        }

        val targetPool = if (thinkingMode == VehicleAiThinkingMode.DEEP_THINKING || thinkingMode == VehicleAiThinkingMode.UNRESTRICTED_RESEARCH) {
            deepDrafterModels
        } else {
            drafterModels
        }

        return runWithFallback(targetPool) { model ->
            val chat = model.startChat(history = recentHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun streamVehicleExecutionSummary(
        userPrompt: String,
        executionReport: String,
        thinkingMode: VehicleAiThinkingMode = VehicleAiThinkingMode.FAST_LITE,
        onPartialText: (String) -> Unit
    ): String {
        val prompt = """
            ${thinkingDirectiveFor(thinkingMode)}

            User asked: "$userPrompt"
            Real eVehicle execution results:
            $executionReport

            Provide a clear, thorough, helpful response summarizing the real results and what is now displayed or updated in eVehicle AI.
        """.trimIndent()

        val personalKey = personalApiKeyProvider()?.trim().orEmpty()
        if (personalKey.isNotBlank()) {
            val contentsArray = JSONArray().put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            )
            val text = callDirectWithFallback(
                apiKey = personalKey,
                systemInstructionText = vehicleSummarizerSystemPromptText,
                contentsArray = contentsArray,
                jsonResponseSchema = null
            )
            if (text.isNotBlank()) onPartialText(text)
            return text
        }

        return runWithFallback(summarizerModels) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun analyzeVehicleAttachmentsAndRespond(
        userPrompt: String,
        attachments: List<LoadedAiAttachment>,
        liveContextSummary: String,
        thinkingMode: VehicleAiThinkingMode = VehicleAiThinkingMode.FAST_LITE,
        personaPromptSuffix: String = "",
        onPartialText: (String) -> Unit
    ): String {
        val textSections = StringBuilder()
        textSections.appendLine("[REASONING & PERSONA DIRECTIVE]")
        textSections.appendLine(thinkingDirectiveFor(thinkingMode))
        if (personaPromptSuffix.isNotBlank()) textSections.appendLine(personaPromptSuffix.trim())
        textSections.appendLine()
        textSections.appendLine("[LIVE EVEHICLE CONTEXT]")
        textSections.appendLine(liveContextSummary)
        textSections.appendLine()
        textSections.appendLine("[ATTACHED FILES (${attachments.size})]")
        val allBitmaps = mutableListOf<Bitmap>()

        attachments.forEachIndexed { index, item ->
            val pageNote = if (item.meta.pageCount > 0) ", ${item.meta.pageCount} page(s)" else ""
            textSections.appendLine(
                "File ${index + 1}: ${item.meta.displayName} (${item.meta.kind.badge}, ${item.meta.sizeLabel}$pageNote)"
            )
            if (item.extractedText.isNotBlank()) {
                textSections.appendLine("--- Extracted Content of ${item.meta.displayName} ---")
                textSections.appendLine(item.extractedText)
                textSections.appendLine("--- End of ${item.meta.displayName} ---")
            }
            if (item.renderedBitmaps.isNotEmpty()) {
                textSections.appendLine("Visual pages/images attached: ${item.renderedBitmaps.size}")
                item.renderedBitmaps.forEach { bmp ->
                    if (allBitmaps.size < 8) allBitmaps.add(bmp)
                }
            }
            textSections.appendLine()
        }

        textSections.appendLine("[USER INSTRUCTION]")
        textSections.appendLine(userPrompt.ifBlank { "Extract and summarize all vehicle, RC, insurance, PUCC, or challan details from the attached file(s)." })

        val finalPromptText = textSections.toString().trim()
        val personalKey = personalApiKeyProvider()?.trim().orEmpty()
        if (personalKey.isNotBlank()) {
            val parts = JSONArray()
            withContext(Dispatchers.Default) {
                allBitmaps.forEach { bmp ->
                    val baos = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                    val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    parts.put(
                        JSONObject().put(
                            "inlineData",
                            JSONObject().put("mimeType", "image/jpeg").put("data", b64)
                        )
                    )
                }
            }
            parts.put(JSONObject().put("text", finalPromptText))
            val contentsArray = JSONArray().put(
                JSONObject().put("role", "user").put("parts", parts)
            )
            val text = callDirectWithFallback(
                apiKey = personalKey,
                systemInstructionText = vehicleDocumentAnalyzerSystemPromptText,
                contentsArray = contentsArray,
                jsonResponseSchema = null
            )
            if (text.isNotBlank()) onPartialText(text)
            return text
        }

        val multimodalContent = content {
            allBitmaps.forEach { bmp -> image(bmp) }
            text(finalPromptText)
        }

        val analyzerPool = if (thinkingMode == VehicleAiThinkingMode.DEEP_THINKING || thinkingMode == VehicleAiThinkingMode.UNRESTRICTED_RESEARCH) {
            deepAnalyzerModels
        } else {
            analyzerModels
        }

        return runWithFallback(analyzerPool) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(multimodalContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private suspend fun planWithPersonalApiKey(
        apiKey: String,
        fullPrompt: String,
        recentHistory: List<Content>
    ): String {
        val contentsArray = buildDirectContentsArray(recentHistory, fullPrompt)
        return callDirectWithFallback(
            apiKey = apiKey,
            systemInstructionText = vehiclePlannerSystemPromptText,
            contentsArray = contentsArray,
            jsonResponseSchema = buildDirectCommandPlanSchemaJson()
        )
    }

    private suspend fun callDirectWithFallback(
        apiKey: String,
        systemInstructionText: String,
        contentsArray: JSONArray,
        jsonResponseSchema: JSONObject?
    ): String = DirectGeminiModelResolver.executeWithResilientFallback(
        apiKey = apiKey,
        primaryTimeoutMs = VEHICLE_PRIMARY_TIMEOUT_MS,
        fallbackTimeoutMs = VEHICLE_FALLBACK_TIMEOUT_MS
    ) { modelName ->
        callDirectGeminiApi(
            apiKey = apiKey,
            modelName = modelName,
            systemInstructionText = systemInstructionText,
            contentsArray = contentsArray,
            jsonResponseSchema = jsonResponseSchema
        )
    }.second

    private fun buildDirectContentsArray(recentHistory: List<Content>, userText: String): JSONArray {
        val arr = JSONArray()
        recentHistory.forEach { item ->
            val text = item.parts.filterIsInstance<TextPart>().joinToString("\n") { it.text }.trim()
            if (text.isNotBlank()) {
                val role = if (item.role.equals("model", ignoreCase = true)) "model" else "user"
                arr.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(JSONObject().put("text", text)))
                )
            }
        }
        arr.put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", userText)))
        )
        return arr
    }

    private suspend fun callDirectGeminiApi(
        apiKey: String,
        modelName: String,
        systemInstructionText: String,
        contentsArray: JSONArray,
        jsonResponseSchema: JSONObject?
    ): String = withContext(Dispatchers.IO) {
        val endpoint = "$VEHICLE_DIRECT_GEMINI_BASE/$modelName:generateContent"
        val genConfig = JSONObject().put("maxOutputTokens", 8192)
        if (jsonResponseSchema != null) {
            genConfig.put("responseMimeType", "application/json")
            genConfig.put("responseSchema", jsonResponseSchema)
        }
        val body = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstructionText)))
            )
            .put("contents", contentsArray)
            .put("generationConfig", genConfig)

        val payloadBytes = body.toString().toByteArray(StandardCharsets.UTF_8)
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 28_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey.trim())
            setRequestProperty("Content-Length", payloadBytes.size.toString())
        }

        try {
            connection.outputStream.use { os ->
                os.write(payloadBytes)
                os.flush()
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val rawResponse = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val apiErr = runCatching {
                    JSONObject(rawResponse).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("")
                throw IOException("Gemini API HTTP $code ($modelName): ${apiErr.ifBlank { rawResponse.take(220) }}")
            }

            val root = JSONObject(rawResponse)
            val candidates = root.optJSONArray("candidates")
                ?: throw IOException("Gemini API returned no candidates.")
            val firstParts = candidates.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?: throw IOException("Gemini API returned empty content parts.")
            val out = StringBuilder()
            for (i in 0 until firstParts.length()) {
                val partText = firstParts.optJSONObject(i)?.optString("text").orEmpty()
                if (partText.isNotEmpty()) out.append(partText)
            }
            out.toString()
        } finally {
            connection.disconnect()
        }
    }

    private fun buildDirectCommandPlanSchemaJson(): JSONObject {
        fun stringSchema(desc: String) = JSONObject().put("type", "STRING").put("description", desc)
        fun enumSchema(values: List<String>, desc: String) = JSONObject()
            .put("type", "STRING")
            .put("enum", JSONArray(values))
            .put("description", desc)

        val toolProps = JSONObject().apply {
            put("functionName", enumSchema(vehicleFunctionNames, "Exact eVehicle AI function."))
            put("query", stringSchema("Search query or filter text."))
            put("title", stringSchema("Title for reminder, memory, or script."))
            put("date", stringSchema("ISO date YYYY-MM-DD."))
            put("endDate", stringSchema("Optional end ISO date YYYY-MM-DD."))
            put("time", stringSchema("Reminder time e.g. '09:30'."))
            put("notes", stringSchema("Optional notes."))
            put("folderName", stringSchema("Target Google Drive folder name."))
            put("fileName", stringSchema("Optional file name for Google Drive upload."))
            put("createSummaryDocx", JSONObject().put("type", "BOOLEAN").put("description", "Generate summary DOCX."))
            put("reminderIdOrTitle", stringSchema("Reminder ID or title fragment."))
            put("completed", JSONObject().put("type", "BOOLEAN").put("description", "Reminder completed flag."))
            put("completedFilter", enumSchema(listOf("ALL", "PENDING", "COMPLETED"), "Reminder filter."))
            put("chatSessionIdOrTitle", stringSchema("Previous eVehicle AI chat session ID or title."))
            put("memoryContent", stringSchema("Fact or preference for eVehicle AI Memory."))
            put("memoryCategory", enumSchema(listOf("PREFERENCE", "IDENTITY", "COURT_JURISDICTION", "STYLE_RULE", "CASE_FACT", "WORKFLOW"), "Memory category."))
            put("pinned", JSONObject().put("type", "BOOLEAN").put("description", "Pin memory."))
            put("personaStyle", enumSchema(listOf("ADVOCATE_PRO", "SIMPLE_LITIGANT", "EXECUTIVE_BRIEF", "DEEP_RESEARCH", "HINGLISH_BILINGUAL"), "Persona style."))
            put("settingKey", stringSchema("App customization setting key."))
            put("enabled", JSONObject().put("type", "BOOLEAN").put("description", "Enable or disable."))
            put("scriptDescription", stringSchema("App Script description."))
            put("triggerEvent", enumSchema(listOf("MANUAL_QUICK_BUTTON", "ON_APP_LAUNCH", "ON_TAB_SWITCH", "ON_BEFORE_AI_PROMPT", "ON_AFTER_AI_RESPONSE"), "Script trigger."))
            put("actionType", enumSchema(listOf("RUN_AI_PROMPT", "APPEND_PROMPT_INSTRUCTION", "CREATE_REMINDER", "REMEMBER_FACT", "TOGGLE_SETTING", "SHOW_ALERT_BANNER"), "Script action."))
            put("actionParam1", stringSchema("Primary action parameter."))
            put("actionParam2", stringSchema("Secondary action parameter."))
            put("registrationNumber", stringSchema("Indian vehicle plate e.g. HR30AB1234 or 24BH1234AA."))
            put("vehiclePortalType", enumSchema(listOf("VAHAN_RC", "ECHALLAN", "PUCC", "SARATHI_DL", "VIRTUAL_COURT", "FASTAG"), "Official MoRTH portal type."))
            put("vehicleAction", enumSchema(listOf("LIST", "ADD", "UPDATE", "DELETE", "CHECK_ALERTS", "CLEAR_CHALLANS"), "My Garage or cached challans action."))
            put("brandModel", stringSchema("Vehicle make and model."))
            put("vehicleType", enumSchema(listOf("CAR", "BIKE", "SCOOTER", "COMMERCIAL"), "Vehicle category."))
            put("insuranceExpiryDate", stringSchema("Insurance expiry ISO date YYYY-MM-DD."))
            put("puccValidUpto", stringSchema("PUCC validity ISO date YYYY-MM-DD."))
            put("challanStatus", enumSchema(listOf("SETTLED", "PENDING", "UNCHECKED"), "Challan status."))
            put("vehicleTab", enumSchema(listOf("HOME", "INSURANCE", "MY_GARAGE", "SERVICES"), "eVehicle tab."))
            put("vehicleTool", enumSchema(listOf("DRIVING_EXAM", "ROAD_SIGNS", "TRAFFIC_PENALTIES", "RTO_DIRECTORY", "RESALE_ESTIMATOR", "FUEL_PRICES", "CITY_PICKER", "PROFILE"), "eVehicle utility modal."))
        }

        val toolItemSchema = JSONObject()
            .put("type", "OBJECT")
            .put("properties", toolProps)
            .put("required", JSONArray().put("functionName"))

        return JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put("assistantMessage", stringSchema("Helpful eVehicle AI response."))
                    .put("toolCalls", JSONObject().put("type", "ARRAY").put("items", toolItemSchema))
            )
            .put("required", JSONArray().put("assistantMessage").put("toolCalls"))
    }

    private fun parseCommandPlanJson(rawJson: String): AiCommandPlan {
        val cleaned = rawJson
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val startIdx = cleaned.indexOf('{')
        val endIdx = cleaned.lastIndexOf('}')
        val jsonCandidate = if (startIdx >= 0 && endIdx > startIdx) {
            cleaned.substring(startIdx, endIdx + 1)
        } else {
            cleaned
        }
        val json = runCatching { JSONObject(jsonCandidate) }.getOrNull()
            ?: return AiCommandPlan(
                assistantMessage = cleaned.ifBlank { "Done." },
                toolCalls = emptyList()
            )
        val message = json.optString("assistantMessage", "Done.")
        val callsArr = json.optJSONArray("toolCalls")
        val calls = mutableListOf<AiToolCall>()
        if (callsArr != null) {
            for (i in 0 until callsArr.length()) {
                val obj = callsArr.optJSONObject(i) ?: continue
                val fn = obj.optString("functionName").trim()
                if (fn.isBlank()) continue
                calls.add(
                    AiToolCall(
                        functionName = fn,
                        query = obj.optString("query").takeIf { it.isNotBlank() },
                        title = obj.optString("title").takeIf { it.isNotBlank() },
                        date = obj.optString("date").takeIf { it.isNotBlank() },
                        endDate = obj.optString("endDate").takeIf { it.isNotBlank() },
                        time = obj.optString("time").takeIf { it.isNotBlank() },
                        notes = obj.optString("notes").takeIf { it.isNotBlank() },
                        folderName = obj.optString("folderName").takeIf { it.isNotBlank() },
                        fileName = obj.optString("fileName").takeIf { it.isNotBlank() },
                        createSummaryDocx = if (obj.has("createSummaryDocx")) obj.optBoolean("createSummaryDocx") else null,
                        reminderIdOrTitle = obj.optString("reminderIdOrTitle").takeIf { it.isNotBlank() },
                        completed = if (obj.has("completed")) obj.optBoolean("completed") else null,
                        completedFilter = obj.optString("completedFilter").takeIf { it.isNotBlank() },
                        chatSessionIdOrTitle = obj.optString("chatSessionIdOrTitle").takeIf { it.isNotBlank() },
                        memoryContent = obj.optString("memoryContent").takeIf { it.isNotBlank() },
                        memoryCategory = obj.optString("memoryCategory").takeIf { it.isNotBlank() },
                        pinned = if (obj.has("pinned")) obj.optBoolean("pinned") else null,
                        personaStyle = obj.optString("personaStyle").takeIf { it.isNotBlank() },
                        settingKey = obj.optString("settingKey").takeIf { it.isNotBlank() },
                        enabled = if (obj.has("enabled")) obj.optBoolean("enabled") else null,
                        scriptDescription = obj.optString("scriptDescription").takeIf { it.isNotBlank() },
                        triggerEvent = obj.optString("triggerEvent").takeIf { it.isNotBlank() },
                        actionType = obj.optString("actionType").takeIf { it.isNotBlank() },
                        actionParam1 = obj.optString("actionParam1").takeIf { it.isNotBlank() },
                        actionParam2 = obj.optString("actionParam2").takeIf { it.isNotBlank() },
                        registrationNumber = obj.optString("registrationNumber").takeIf { it.isNotBlank() },
                        vehiclePortalType = obj.optString("vehiclePortalType").takeIf { it.isNotBlank() },
                        vehicleAction = obj.optString("vehicleAction").takeIf { it.isNotBlank() },
                        brandModel = obj.optString("brandModel").takeIf { it.isNotBlank() },
                        vehicleType = obj.optString("vehicleType").takeIf { it.isNotBlank() },
                        insuranceExpiryDate = obj.optString("insuranceExpiryDate").takeIf { it.isNotBlank() },
                        puccValidUpto = obj.optString("puccValidUpto").takeIf { it.isNotBlank() },
                        challanStatus = obj.optString("challanStatus").takeIf { it.isNotBlank() },
                        vehicleTab = obj.optString("vehicleTab").takeIf { it.isNotBlank() },
                        vehicleTool = obj.optString("vehicleTool").takeIf { it.isNotBlank() }
                    )
                )
            }
        }
        return AiCommandPlan(assistantMessage = message, toolCalls = calls)
    }
}
