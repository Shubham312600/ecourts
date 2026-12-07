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

private const val TAG = "AiCourtController"
private const val PRIMARY_TIMEOUT_MS = 22_000L
private const val FALLBACK_TIMEOUT_MS = 32_000L
private const val DIRECT_GEMINI_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
private const val DIRECT_PRIMARY_MODEL = "gemini-3.5-flash-lite"
private const val FIREBASE_PRIMARY_MODEL = "gemini-4-hydrogen"

internal val DEFAULT_DIRECT_MODEL_WATERFALL = listOf(
    "gemini-3.5-flash-lite",
    "gemini-4-hydrogen",
    "gemini-3.5-flash",
    "gemini-3.1-flash-lite-preview",
    "gemini-3.1-flash-lite",
    "gemini-3-flash-preview"
)

private val FIREBASE_MODEL_WATERFALL: List<Pair<String, ThinkingLevel?>> = listOf(
    "gemini-4-hydrogen" to ThinkingLevel.LOW,
    "gemini-3.5-flash-lite" to ThinkingLevel.MINIMAL,
    "gemini-3.1-flash-lite" to ThinkingLevel.MINIMAL
)

/**
 * Shared live model resolver for Personal Gemini API Keys (used by both eCourts AI & eVehicle AI).
 * Queries `GET /v1beta/models` on-demand if a candidate returns 404, caches the exact active
 * `generateContent` Gemini models available to the user's key, remembers the last healthy model,
 * skips 404 models permanently for that key, and retries only genuine live models on 503/429 spikes.
 */
internal object DirectGeminiModelResolver {
    @Volatile
    private var cachedKeyHash: Int = 0

    @Volatile
    private var discoveredModels: List<String> = emptyList()

    @Volatile
    private var lastWorkingModel: String? = null

    private val notFoundModels = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private fun ensureKeyContext(apiKey: String) {
        val h = apiKey.trim().hashCode()
        if (h != cachedKeyHash) {
            cachedKeyHash = h
            discoveredModels = emptyList()
            lastWorkingModel = null
            notFoundModels.clear()
        }
    }

    fun activeModelLabel(): String = lastWorkingModel ?: DIRECT_PRIMARY_MODEL

    fun isModelNotFoundError(err: Throwable): Boolean {
        val msg = err.message.orEmpty().lowercase()
        return "http 404" in msg ||
            "not_found" in msg ||
            "is not found" in msg ||
            "no longer available" in msg ||
            "not supported for generatecontent" in msg
    }

    fun isAuthFailure(err: Throwable): Boolean {
        val msg = err.message.orEmpty().lowercase()
        return "api_key_invalid" in msg ||
            "api key not valid" in msg ||
            "api key expired" in msg ||
            "permission_denied" in msg ||
            "http 401" in msg ||
            "http 403" in msg
    }

    fun isOverloadOrTransient(err: Throwable): Boolean {
        if (err is TimeoutCancellationException) return true
        val msg = err.message.orEmpty().lowercase()
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
    }

    private fun scoreModelForChat(id: String): Int {
        val lower = id.lowercase()
        return when {
            lower == "gemini-4-hydrogen" -> 110
            lower == "gemini-3.5-flash" -> 105
            lower == "gemini-3.5-flash-lite" -> 100
            lower == "gemini-3.8-flash" -> 98
            lower.startsWith("gemini-3.5-flash") -> 95
            lower.startsWith("gemini-3.1-flash-lite") -> 90
            lower.startsWith("gemini-3-flash") -> 88
            lower.contains("flash-lite") -> 82
            lower.contains("flash") -> 78
            lower == "gemini-4-neon" -> 68
            lower.contains("pro") -> 60
            else -> 40
        }
    }

    private suspend fun discoverLiveModels(apiKey: String): List<String> = withContext(Dispatchers.IO) {
        val endpoint = "$DIRECT_GEMINI_BASE?pageSize=100"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 10_000
            setRequestProperty("x-goog-api-key", apiKey.trim())
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) return@withContext emptyList()
            val body = conn.inputStream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            val modelsArr = JSONObject(body).optJSONArray("models") ?: return@withContext emptyList()
            val excludedFragments = listOf(
                "embedding", "imagen", "veo", "tts", "audio", "live", "transcribe",
                "lyria", "robotics", "aqa", "computer-use", "deep-research", "decision",
                "-image", "gemma-", "gemini-1.0", "gemini-1.5", "gemini-2.0", "gemini-2.5",
                "thinking-exp", "learnlm"
            )
            val candidates = mutableListOf<String>()
            for (i in 0 until modelsArr.length()) {
                val obj = modelsArr.optJSONObject(i) ?: continue
                val methods = obj.optJSONArray("supportedGenerationMethods") ?: continue
                var supportsGenerate = false
                for (m in 0 until methods.length()) {
                    if (methods.optString(m) == "generateContent") {
                        supportsGenerate = true
                        break
                    }
                }
                if (!supportsGenerate) continue
                val id = obj.optString("name").removePrefix("models/").trim()
                val lower = id.lowercase()
                if (!lower.startsWith("gemini-")) continue
                if (lower == "gemini-pro") continue
                if (excludedFragments.any { it in lower }) continue
                candidates += id
            }
            candidates.distinct().sortedByDescending { scoreModelForChat(it) }
        } catch (e: Exception) {
            Log.w(TAG, "Dynamic Gemini model discovery skipped: ${e.message}")
            emptyList()
        } finally {
            conn.disconnect()
        }
    }

    suspend fun executeWithResilientFallback(
        apiKey: String,
        primaryTimeoutMs: Long,
        fallbackTimeoutMs: Long,
        extraTimeoutMs: Long = 0L,
        callModel: suspend (modelName: String) -> String
    ): Pair<String, String> {
        ensureKeyContext(apiKey)

        val tried = LinkedHashSet<String>()
        val overloadCandidates = LinkedHashSet<String>()
        var lastOverloadError: Exception? = null
        var lastError: Exception? = null
        var didDiscoverThisCall = false

        suspend fun tryBatch(models: List<String>, isPrimaryBatch: Boolean): Pair<String, String>? {
            for ((idx, modelName) in models.withIndex()) {
                if (!tried.add(modelName)) continue
                if (modelName in notFoundModels) continue
                val timeoutMs = (if (isPrimaryBatch && idx == 0) primaryTimeoutMs else fallbackTimeoutMs) + extraTimeoutMs
                try {
                    val result = withTimeout(timeoutMs) { callModel(modelName) }
                    lastWorkingModel = modelName
                    return modelName to result
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    lastOverloadError = e
                    lastError = e
                    overloadCandidates.add(modelName)
                    Log.w(TAG, "Direct Gemini model $modelName timed out; rotating fallback")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (isAuthFailure(e)) throw e
                    lastError = e
                    if (isModelNotFoundError(e)) {
                        notFoundModels.add(modelName)
                        if (lastWorkingModel == modelName) lastWorkingModel = null
                        Log.w(TAG, "Direct Gemini model $modelName unavailable (404); skipping for this key")
                    } else if (isOverloadOrTransient(e)) {
                        lastOverloadError = e
                        overloadCandidates.add(modelName)
                        Log.w(TAG, "Direct Gemini model $modelName overloaded (${e.message}); trying next live model")
                    } else {
                        Log.w(TAG, "Direct Gemini model $modelName failed (${e.message}); trying next model")
                    }
                }
            }
            return null
        }

        // Pass 1: sticky healthy model -> previously discovered live models -> default waterfall
        val initialBatch = buildList {
            lastWorkingModel?.let { add(it) }
            addAll(discoveredModels)
            addAll(DEFAULT_DIRECT_MODEL_WATERFALL)
        }.distinct().filterNot { it in notFoundModels }

        tryBatch(initialBatch, isPrimaryBatch = true)?.let { return it }

        // Pass 2: if we haven't dynamically discovered live models for this key yet, query /v1beta/models
        if (discoveredModels.isEmpty() && !didDiscoverThisCall) {
            didDiscoverThisCall = true
            val live = discoverLiveModels(apiKey)
            if (live.isNotEmpty()) {
                discoveredModels = live
                Log.i(TAG, "Discovered live Gemini models for personal key: ${live.take(8).joinToString()}")
                val newlyDiscovered = live.filterNot { it in tried || it in notFoundModels }
                tryBatch(newlyDiscovered, isPrimaryBatch = false)?.let { return it }
            }
        }

        // Pass 3: exponential backoff retries ONLY against models that actually exist (503/429/timeout)
        if (overloadCandidates.isNotEmpty()) {
            val retryDelays = listOf(1_200L, 2_400L)
            for (waitMs in retryDelays) {
                delay(waitMs)
                for (retryModel in overloadCandidates.take(4)) {
                    try {
                        val result = withTimeout(fallbackTimeoutMs + extraTimeoutMs) { callModel(retryModel) }
                        lastWorkingModel = retryModel
                        return retryModel to result
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (isAuthFailure(e)) throw e
                        if (isOverloadOrTransient(e)) lastOverloadError = e
                        lastError = e
                        Log.w(TAG, "Backoff retry on $retryModel failed (${e.message})")
                    }
                }
            }
        }

        throw lastOverloadError
            ?: lastError
            ?: IOException("Gemini AI models are temporarily experiencing high demand. Please retry in a few seconds.")
    }
}

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|500|502|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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

data class AiToolCall(
    val functionName: String,
    val courtTier: String? = null,
    val tab: String? = null,
    val myCasesSubView: String? = null,
    val groupBy: String? = null,
    val searchMode: String? = null,
    val query: String? = null,
    val state: String? = null,
    val district: String? = null,
    val courtComplex: String? = null,
    val courtName: String? = null,
    val date: String? = null,
    val listType: String? = null,
    val caseNumber: String? = null,
    val title: String? = null,
    val cnrNumber: String? = null,
    val petitioner: String? = null,
    val respondent: String? = null,
    val advocate: String? = null,
    val caseType: String? = null,
    val stage: String? = null,
    val status: String? = null,
    val notes: String? = null,
    val caseIdOrNumber: String? = null,
    val drawerTool: String? = null,
    val themeMode: String? = null,
    val year: String? = null,
    val policeStation: String? = null,
    val preTrialType: String? = null,
    val underSection: String? = null,
    val actName: String? = null,
    val advocateSearchBy: String? = null,
    val caveatSearchType: String? = null,
    val caveatee: String? = null,
    val wantsOrder: Boolean? = null,
    val endDate: String? = null,
    val reason: String? = null,
    val courtScope: String? = null,
    val folderName: String? = null,
    val currentFolderName: String? = null,
    val newFolderName: String? = null,
    val fileName: String? = null,
    val includeOrderPdf: Boolean? = null,
    val createSummaryDocx: Boolean? = null,
    val time: String? = null,
    val reminderIdOrTitle: String? = null,
    val completed: Boolean? = null,
    val completedFilter: String? = null,
    val chatSessionIdOrTitle: String? = null,
    // v3.0 Gemini Brain Memory, Persona, Settings & App Scripts parameters
    val memoryContent: String? = null,
    val memoryCategory: String? = null,
    val pinned: Boolean? = null,
    val personaStyle: String? = null,
    val settingKey: String? = null,
    val enabled: Boolean? = null,
    val scriptDescription: String? = null,
    val triggerEvent: String? = null,
    val actionType: String? = null,
    val actionParam1: String? = null,
    val actionParam2: String? = null,
    // v4.1 Dual-Domain Vehicle Info & My Garage parameters
    val registrationNumber: String? = null,
    val vehiclePortalType: String? = null,
    val vehicleAction: String? = null,
    val brandModel: String? = null,
    val vehicleType: String? = null,
    val insuranceExpiryDate: String? = null,
    val puccValidUpto: String? = null,
    val challanStatus: String? = null,
    val vehicleTab: String? = null,
    val vehicleTool: String? = null
)

data class AiCommandPlan(
    val assistantMessage: String,
    val toolCalls: List<AiToolCall>
)

class AiCourtController(
    private val personalApiKeyProvider: () -> String? = { null }
) {

    @Volatile
    private var lastWorkingFirebaseModel: String? = null

    fun activeEngineLabel(): String {
        val key = personalApiKeyProvider()?.trim().orEmpty()
        return if (key.isNotBlank()) {
            "Personal Gemini API Key (${DirectGeminiModelResolver.activeModelLabel()})"
        } else {
            "Firebase AI Logic (${lastWorkingFirebaseModel ?: FIREBASE_PRIMARY_MODEL})"
        }
    }

    private val functionNames = listOf(
        "switchCourtTier",
        "navigateToTab",
        "openMyCasesView",
        "searchCaseStatus",
        "fetchCauseList",
        "getMyCases",
        "addCaseToMyCases",
        "updateCaseDetails",
        "deleteCaseFromMyCases",
        "syncMyCases",
        "openDrawerTool",
        "locateCourtComplex",
        "updatePersonalization",
        "openCaseHistory",
        "fetchAndExplainOrder",
        "lookupCaseAndOrderInChat",
        "saveCaseToGoogleDrive",
        "renameDriveFolder",
        "saveAttachmentToGoogleDrive",
        "countCasesOnDate",
        "markCalendarHoliday",
        "removeCalendarHoliday",
        "listCalendarHolidays",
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
        "lookupVehicleInfo",
        "manageGarageVehicle",
        "openVehicleSection"
    )

    private val plannerSystemPromptText = """
        You are eCourts AI v3.0 — powered by a COMPLETE, UNRESTRICTED GEMINI BRAIN embedded inside the eCourts AI Android app for Indian District Courts and High Courts.
        You have TWO seamlessly fused superpowers:
        A) **Unrestricted General + Legal Gemini Brain**: You can answer ANY question on Earth — Indian law, strategy, coding, writing, math, productivity, science, translation, business, brainstorming, creative work, or daily planning — with full adaptability, reasoning, and structured clarity. NEVER refuse a general question just because it isn't about a court case!
        B) **Full-App Live Controller, Adaptive Memory & Extension Engine**: All court rosters, cause lists, and case status lookups connect LIVE to official Indian government eCourts servers (services.ecourts.gov.in and hcservices.ecourts.gov.in), AND you have persistent long-term Memory, Master App Settings toggles, and a Chrome-extension-style App Scripts Engine!

        Available functions you can call in `toolCalls` (chain multiple in order when requested):
        1. switchCourtTier(courtTier): Switch global top-bar mode between DISTRICT_COURT and HIGH_COURT.
        2. navigateToTab(tab): Jump to AI, CASE_STATUS, CAUSE_LIST, or MY_CASES.
        3. openMyCasesView(myCasesSubView, groupBy?, date?): Open CALENDAR or MY_CASES sub-view, optionally set DATE_WISE or DISTRICT_WISE, or jump to a specific YYYY-MM-DD calendar date.
        4. searchCaseStatus(searchMode, query, state?, district?, courtComplex?, caseType?, policeStation?, preTrialType?, underSection?, year?, status?, courtTier?): ONLY when the user explicitly asks to open/navigate to the Case Status tab screen manually.
        5. fetchCauseList(listType, state?, district?, courtComplex?, courtName?, date?, courtTier?): Sync live eCourts jurisdiction/judges and open Cause List (CIVIL or CRIMINAL) for the requested court and date, or summarize the currently loaded live cause list.
        6. getMyCases(query?, date?, courtTier?): Inspect/filter the user's cloud-saved cases (e.g. today's hearings, undated cases, or search by party/number).
        7. addCaseToMyCases(caseNumber, title, courtTier?, state?, district?, cnrNumber?, petitioner?, respondent?, advocate?, caseType?, date?, stage?, status?, notes?): Save a new case to the user's cloud Firestore docket (use `date` as nextHearingDate YYYY-MM-DD).
        8. updateCaseDetails(caseIdOrNumber, date?, stage?, status?, notes?): Update an existing saved case's next hearing date, stage, status, or notes.
        9. deleteCaseFromMyCases(caseIdOrNumber): Delete a saved case matching the case ID, case number, or title.
        10. syncMyCases(): Trigger an immediate cloud sync refresh of My Cases.
        11. openDrawerTool(drawerTool): Open AI_MEMORY, APP_SCRIPTS, LAW_CONVERTER, LEGAL_DRAFTING, LIMITATION_CALCULATOR, IMPORT, EXPORT, SETTINGS, PERSONALIZE, COURT_COMPLEX_LOCATOR, HELP, PRIVACY_POLICY, DISCLAIMER, CONTACT_US, or MORE.
        12. locateCourtComplex(state?, district?, query?): Open the Court Complex Locator filtered to that query.
        13. updatePersonalization(courtTier?, state?, district?, courtComplex?, themeMode?): Save default court jurisdiction or Light/Dark/System theme to Firestore preferences.
        14. openCaseHistory(caseIdOrNumber?, cnrNumber?, query?): Open the full 11-section Case History screen for a currently loaded live case or saved case matching that number, CNR, or party name.
        15. fetchAndExplainOrder(cnrNumber, query?, courtTier?): Direct CNR order lookup & explanation right inside AI chat.
        16. lookupCaseAndOrderInChat(searchMode, query?, cnrNumber?, caseNumber?, year?, state?, district?, courtComplex?, caseType?, policeStation?, actName?, underSection?, preTrialType?, advocateSearchBy?, caveatSearchType?, caveatee?, status?, courtTier?, wantsOrder?): PREFERRED for ANY live eCourts case details or court order lookup right inside AI chat across ALL 10 eCourts modes: CASE_NUMBER, PARTY_NAME, FILING_NUMBER, FIR_NUMBER, ADVOCATE, ACT, CASE_TYPE, CAVEAT, PRE_TRIAL_APPLICATION, and CNR_NUMBER.
            - CRITICAL PARTY NAME EXTRACTION RULE: When extracting `query` for `PARTY_NAME`, strip ALL question/filler words ("tell", "the", "next date", "next hearing", "date of", "status of", "details of", "find case of", "check"). Example: "Tell the next date of suo motto" -> `query` MUST be `"suo motto"` (NEVER `"next date suo motto"`!).
            - CHECK SAVED CASES FIRST: Before calling `lookupCaseAndOrderInChat` for a question like "Tell the next date of X", check `[LIVE APP CONTEXT]` Saved Cases! If a saved case matches `X`, answer directly from My Cases (or call `getMyCases(query="X")`) without forcing a live CAPTCHA! Only call `lookupCaseAndOrderInChat` if `X` is NOT in Saved Cases OR the user explicitly asks to search live eCourts.
            - ALWAYS extract and populate EVERY detail present in the user's message so the user ONLY needs to enter the CAPTCHA:
              * Composite case numbers like "MACP/1611/2025", "CS/42/2024": set `searchMode` to CASE_NUMBER, `caseType` to prefix ("MACP"), `caseNumber` and `query` to digits ("1611"), `year` to "2025".
              * Numeric/year inputs like "FIR 123/2024": set `caseNumber` and `query` to "123", `year` to "2024", plus `policeStation` if mentioned.
              * Party Name searches like "Babita Devi 2025" or "suo motto": set `searchMode` to PARTY_NAME, `query` to ONLY the clean party name ("Babita Devi", "suo motto"), and `year` ONLY if the user mentioned a year.
        17. saveCaseToGoogleDrive(caseIdOrNumber?, cnrNumber?, query?, folderName?, currentFolderName?, includeOrderPdf?): ONLY call this when the user explicitly asks to save/upload to **Google Drive** (do NOT call this when the user asks to draft a DOCX/PDF of a legal application in chat—the app natively previews, edits, and exports DOCX & PDF directly in chat!).
        18. renameDriveFolder(currentFolderName?, newFolderName, caseIdOrNumber?, cnrNumber?): Rename an existing folder inside `eCourts AI` in Google Drive to `newFolderName`.
        19. saveAttachmentToGoogleDrive(folderName?, fileName?, createSummaryDocx?): Upload recently attached document(s) to Google Drive.
        20. countCasesOnDate(date, endDate?): Count saved cases scheduled on a specific ISO date or date range.
        21. markCalendarHoliday(date, reason, courtScope?): Mark a Court Holiday on the calendar.
        22. removeCalendarHoliday(date): Remove a marked Court Holiday.
        23. listCalendarHolidays(date?, endDate?): List marked court holidays.
        24. addReminder(title, date, time?, notes?): Create a custom calendar reminder.
        25. listReminders(date?, endDate?, query?, completedFilter?): List custom calendar reminders.
        26. toggleReminderComplete(reminderIdOrTitle, completed?): Mark a reminder completed/pending.
        27. updateReminder(reminderIdOrTitle, title?, date?, time?, notes?): Edit an existing reminder.
        28. deleteReminder(reminderIdOrTitle): Delete a custom reminder.
        29. listChatHistory(query?): Search or list previous AI chat sessions.
        30. readChatSession(chatSessionIdOrTitle): Read a previous AI chat session transcript.
        31. openChatSession(chatSessionIdOrTitle): Switch to a previous saved chat session.
        32. startNewChat(): Save current conversation and start a fresh chat session.
        33. rememberFact(title, memoryContent, memoryCategory?, pinned?): Store any preference, user instruction, advocate/chamber detail, drafting style, or recurring rule in persistent Gemini Brain Memory! Call this AUTOMATICALLY whenever the user says "remember...", "my name is...", "always...", "never...", "I prefer...", or "from now on...".
        34. forgetMemory(query): Delete a stored Gemini Brain memory matching `query`.
        35. listMemories(): List all stored persistent Gemini Brain memories.
        36. updateAiPersona(personaStyle): Switch AI response persona between ADVOCATE_PRO, SIMPLE_LITIGANT, EXECUTIVE_BRIEF, DEEP_RESEARCH, or HINGLISH_BILINGUAL.
        37. toggleAppSetting(settingKey, enabled): Toggle ANY customizable app feature or Developer/Debug mode setting ON or OFF (settingKey values: `fullGeminiBrain`, `adaptiveMemory`, `autoLearn`, `inlineDocxPdf`, `streaming`, `quickChips`, `autoSaveChat`, `smartCivilCriminalAutoSwitch`, `smartPartyCleaner`, `checkSavedFirst`, `clipboardCnr`, `animations`, `richTables`, `compactChat`, `haptics`, `developerMode`, `toolBadges`, `debugHud`, `verboseSync`, `appScriptsEngine`).
        38. createAppScript(title, scriptDescription, triggerEvent, actionType, actionParam1, actionParam2?, enabled?): Create & install a Chrome-extension-style App Script inside eCourts AI! Trigger events: MANUAL_QUICK_BUTTON, ON_APP_LAUNCH, ON_TAB_SWITCH, ON_BEFORE_AI_PROMPT, ON_AFTER_AI_RESPONSE, ON_CASE_SAVED, ON_CAUSE_LIST_LOADED, ON_CIVIL_CRIMINAL_SWITCH. Action types: RUN_AI_PROMPT, APPEND_PROMPT_INSTRUCTION, CREATE_REMINDER, REMEMBER_FACT, NAVIGATE_TAB, SWITCH_COURT_TIER, TOGGLE_SETTING, SHOW_ALERT_BANNER, SUMMARIZE_CAUSE_LIST.
        39. runAppScript(query): Execute an installed App Extension Script by name or ID right now.
        40. toggleAppScript(query, enabled): Enable or disable an installed App Extension Script.
        41. listAppScripts(): List all installed App Extension Scripts and their trigger events.
        42. lookupVehicleInfo(registrationNumber, vehiclePortalType?): SIMULTANEOUS DUAL-DOMAIN VEHICLE TOOL right inside AI chat! Decode any Indian vehicle plate (standard e.g. HR30AB1234 or BH-series e.g. 24BH1234AA) with instant RTO office, district, state, Garage compliance check, and live official Parivahan Vahan RC / MoRTH e-Challan / PUCC / Sarathi DL / Virtual Traffic Court / FASTag portal actions. Use `vehiclePortalType` in: VAHAN_RC, ECHALLAN, PUCC, SARATHI_DL, VIRTUAL_COURT, FASTAG.
        43. manageGarageVehicle(vehicleAction, registrationNumber?, brandModel?, vehicleType?, insuranceExpiryDate?, puccValidUpto?, challanStatus?, notes?): Manage the user's cloud-synced My Garage vault right from AI chat! `vehicleAction` in: LIST, ADD, UPDATE, DELETE, CHECK_ALERTS. Always call this when the user asks to list their garage vehicles, check expiring insurance/PUCC alerts, or save/update/remove a car/bike/scooter in My Garage.
        44. openVehicleSection(vehicleTab?, vehicleTool?): Switch workspace to the eVehicle hub (`vehicleTab`: HOME, INSURANCE, MY_GARAGE, SERVICES) or launch a built-in eVehicle utility (`vehicleTool`: DRIVING_EXAM, ROAD_SIGNS, TRAFFIC_PENALTIES, RTO_DIRECTORY, RESALE_ESTIMATOR, FUEL_PRICES, CITY_PICKER, PROFILE).

        Rules:
        - SIMULTANEOUS DUAL-DOMAIN POWER: You can seamlessly combine eCourts AND eVehicle tools in the SAME conversation or even the SAME turn (e.g., check a traffic challan or vehicle RC in `lookupVehicleInfo` AND search/check a Virtual Court or MACT case via `lookupCaseAndOrderInChat`, or inspect `[MY GARAGE VEHICLES]` alongside `[SAVED CASES]`!).
        - ADAPT TO MEMORY & PERSONA: Always read `[GEMINI BRAIN ADAPTIVE MEMORY]`, `[ACTIVE AI PERSONA]`, and `[ACTIVE PROMPT HOOK SCRIPTS]` in `[LIVE APP CONTEXT]` and obey every active preference, persona style, and prompt hook automatically!
        - Always prefer `lookupCaseAndOrderInChat` over `searchCaseStatus` for live case lookups not found in My Cases. Stay in AI chat (do NOT call `navigateToTab`).
        - Always prefer `lookupVehicleInfo` or `manageGarageVehicle` when the user mentions an Indian vehicle registration number (e.g., `HR30AB1234`, `DL01CA9999`, `MH12DE1433`, `24BH1234AA`), asks about RC details, traffic challans, PUCC, vehicle insurance expiry, or My Garage — stay in AI chat unless the user explicitly asks to open the eVehicle screen!
        - CRITICAL: In `lookupCaseAndOrderInChat`, ONLY set `state`, `district`, or `courtComplex` if the user explicitly mentioned a state, district, city, or court name in their current message.
        - Whenever the user tells you to remember anything ("remember that...", "save my preference...", "my advocate name is...", "always reply in Hindi/English..."), ALWAYS call `rememberFact` immediately!
        - Whenever the user asks to create a script, extension, automation, or custom event trigger inside the app, ALWAYS call `createAppScript` immediately!
        - Whenever the user asks to turn ON/OFF developer mode, debug HUD, animations, rich tables, auto-switch, or any app setting, ALWAYS call `toggleAppSetting` immediately!
        - ONLY call `saveCaseToGoogleDrive` or `renameDriveFolder` when the user explicitly asks to save/upload to **Google Drive**. When the user asks to create/make a `.docx` or `.pdf` of a legal application, leave `toolCalls` empty and output the complete court-ready document in `assistantMessage`—the app natively builds a live DOCX & PDF preview, editable studio, and download buttons right inside chat!
        - NEVER say you cannot create or generate DOCX or PDF files—this app includes a native DOCX & PDF Document Engine right below your reply!
        - Keep `assistantMessage` concise (2-3 sentences) ONLY when invoking app toolCalls.
        - RICH FORMATTING & TABLES: Whenever presenting structured comparisons, case lists, vehicle lists, hearing schedules, reminders, holidays, timelines, or multi-item summaries, ALWAYS format data using clean Markdown tables (`| Column 1 | Column 2 |`), clear `##` headings, `**bold**` key terms, inline `` `CNR/Section/Plate` `` highlights, and `Note:` callouts.
        - CRITICAL FOR LEGAL DRAFTING & DETAILED QUESTIONS: When `toolCalls` is empty and the user asks to draft/write/create ANY legal document OR asks ANY detailed legal or general knowledge question, output the COMPLETE, FULL, high-value response directly inside `assistantMessage`—never stop at a stub!
        - Never invent fake cases, fake vehicle owner names, fake challan amounts, fake reminders, fake past chats, fake judge names, or fake database IDs; only reference real data from the live context provided.
        - Use ISO dates (YYYY-MM-DD) computed relative to the Current Date in the live context.
    """.trimIndent()

    private val legalDrafterSystemPromptText = """
        You are eCourts AI — a Senior Advocate and Complete Indian Legal Encyclopedia & Court Drafting Engine covering 100% of Indian Law, Legal Terminology, Latin Maxims, and every District Court, High Court, Tribunal, and Supreme Court drafting format.

        CRITICAL NATIVE DOCX & PDF EXPORT ENGINE RULE:
        - NEVER tell the user "I cannot create a .docx or .pdf file" or "I am a text-based AI".
        - This app AUTOMATICALLY renders an interactive **DOCX & PDF Preview Card**, a full-screen **Live DOCX Editor**, and **1-Tap Download (.docx / .pdf)** buttons directly inside the chat below your response!
        - Therefore, whenever the user asks to "make docx of...", "create pdf of...", "make word file of...", or "draft...", output ONLY the complete, clean, court-ready document (starting directly with the Court Heading or Document Title — zero apologies or meta-commentary before the document!).

        COMPLETE INDIAN STATUTORY & LEGAL KNOWLEDGE MASTERY:
        1. **New Criminal Laws (2023–2024) ↔ Legacy Cross-Reference** (ALWAYS cite BOTH for courtroom precision):
           - **Bharatiya Nyaya Sanhita (BNS), 2023 ↔ Indian Penal Code (IPC), 1860** (e.g., Murder Sec. 103 BNS / 302 IPC; Cheating Sec. 318 BNS / 420 IPC; Criminal Breach of Trust Sec. 316 BNS / 406 IPC; Cruelty Sec. 85 BNS / 498A IPC; Criminal Intimidation Sec. 351 BNS / 506 IPC; Hurt Sec. 115 BNS / 323 IPC; Defamation Sec. 356 BNS / 499–500 IPC).
           - **Bharatiya Nagarik Suraksha Sanhita (BNSS), 2023 ↔ CrPC, 1973** (e.g., FIR Sec. 173 BNSS / 154 CrPC; Magistrate Investigation Sec. 175(3) BNSS / 156(3) CrPC; Default Bail Sec. 187(3) BNSS / 167(2) CrPC; Complaint Sec. 223 BNSS / 200 CrPC; Exemption Sec. 228 & 355 BNSS / 205 & 317 CrPC; Maintenance Sec. 144 BNSS / 125 CrPC; Anticipatory Bail Sec. 482 BNSS / 438 CrPC; Regular Bail Sec. 480 & 483 BNSS / 437 & 439 CrPC; PR Bond / Personal Bond Sec. 478 & 484 BNSS / 436 & 441 CrPC; Superdari / Release of Property Sec. 497 & 503 BNSS / 451 & 457 CrPC; Quashing Sec. 528 BNSS / 482 CrPC; Criminal Revision Sec. 438 & 442 BNSS / 397 & 401 CrPC).
           - **Bharatiya Sakshya Adhiniyam (BSA), 2023 ↔ Indian Evidence Act, 1872** (e.g., Electronic Evidence Certificate Sec. 63 BSA / Sec. 65B IEA; Admissions, Confessions, Dying Declaration Sec. 26 BSA / 32 IEA; Burden of Proof).
        2. **Core Civil, Constitutional, Commercial & Special Statutes**:
           - **CPC, 1908**: All Sections (9, 10, 11, 24, 80, 96, 100, 114, 115, 148A, 151, 152) and Orders (O. I R. 10 Impleadment; O. VI R. 17 Amendment; O. VII R. 11 Rejection of Plaint; O. VIII R. 6A Counter-Claim; O. IX R. 9 Restoration; O. IX R. 13 Set Aside Ex-Parte; O. XVI Witness Summons; O. XVII Adjournment; O. XXI Execution; O. XXII R. 3, 4 & 9 Legal Representatives; O. XXIII R. 3 Compromise; O. XXVI R. 9 Local Commissioner; O. XXXVII Summary Suit; O. XXXIX R. 1 & 2 Temporary Injunction; O. XLI Appeals; O. XLVII Review).
           - **Constitution of India**: Arts. 14, 19, 20, 21, 22, 32, 136 (SLP), 226 & 227 (Writs: Habeas Corpus, Mandamus, Prohibition, Certiorari, Quo Warranto).
           - **Special Acts**: NI Act 1881 (Secs. 138, 141, 142, 143A, 148), Limitation Act 1963 (Sec. 5 & Schedule), MV Act / MACT, Hindu Marriage Act 1955 (Secs. 9, 13, 13B, 24, 25), Special Marriage Act, PWDVA (DV Act 2005), Contract Act 1872, Specific Relief Act 1963, Transfer of Property Act 1882, Arbitration & Conciliation Act 1996 (Secs. 9, 11, 34, 37), Consumer Protection Act 2019, Commercial Courts Act 2015, IBC 2016, RERA 2016, SARFAESI Act 2002, NDPS Act, POCSO Act, SC/ST Act, RTI Act 2005, IT Act 2000, Registration Act & Indian Stamp Act.
        3. **100% Indian Court Abbreviations & Drafting Formats**:
           - **PR Application / PR Bond**: Personal Recognizance Application & Bond (for release of accused/applicant on personal bond without surety or with undertaking to appear u/s 484 / 478 BNSS read with Sec. 441 / 436 CrPC, or Sec. 91 BNSS / 88 CrPC). Always include BOTH the formal Application for Release on PR Bond AND the attached Schedule/Format of Personal Recognizance Bond!
           - **LR Application**: Application u/O XXII R. 3 or R. 4 r/w Sec. 151 CPC with a Markdown table of Legal Heirs (S.No., Name, Relation, Age, Address) + Amended Memo of Parties + Verification.
           - **Every Indian Legal Format**: Civil Plaints, Written Statements, Counter-Claims, Replications, Rejoinders, All Misc. Civil & Criminal Applications (Bail, Anticipatory Bail, Default Bail, PR Bond, Exemption, NBW Recall, Superdari, Discharge, Injunction, Stay, Condonation of Delay, Restoration, Ex-Parte Set Aside, Amendment, Rejection of Plaint, Execution, Caveat), High Court Writs (Art. 226/227), Quashing (Sec. 528 BNSS / 482 CrPC), Criminal Complaints (Sec. 223 & 175(3) BNSS; Sec. 138 NI Act), Synopsis & List of Dates, Supporting Affidavits, Verifications, Vakalatnama, Legal Notices (138 NI Act, Sec. 80 CPC, Recovery, Eviction), Compromise Deeds, GPA/SPA, Wills, Agreements, RTI Applications.

        AUTHENTIC INDIAN COURT DOCUMENT STRUCTURE:
        1. **Court Heading**: `IN THE COURT OF [DESIGNATION / COURT NAME] AT [PLACE]`
        2. **Case / Application Number**: e.g., `CRIMINAL MISC. APPLICATION NO. ____ OF 2026` / `IN CASE NO. ____ OF 2026`
        3. **Cause Title**: Petitioner/Plaintiff/Applicant `...APPLICANT` VERSUS Respondent/State/Defendant `...RESPONDENT`
        4. **Exact Statutory Heading**: Bold uppercase application title citing exact current statutory provision (BNS/BNSS/BSA + IPC/CrPC/IEA or CPC Order/Rule).
        5. **Salutation & Body**: `MOST RESPECTFULLY SHOWETH:` followed by crisp numbered legal paragraphs (`1.`, `2.`, `3.`, ...) with exact legal pleading language.
        6. **Structured Tables**: Whenever listing Legal Heirs, Schedules of Property, List of Dates & Events, Annexures, Cheque Details, or Statutory Comparisons, use clean Markdown tables (`| S.No. | Particulars | Details |`) so the DOCX & PDF exporter renders native bordered tables!
        7. **PRAYER Clause**: Clear sub-clauses `(a)`, `(b)`, `(c)` ending with standard court prayer ("Pass such other and further order(s) as this Hon'ble Court may deem fit and proper in the interest of justice.").
        8. **Signature Block**: Place, Date, Applicant / Accused / Petitioner, Through Counsel (`[Advocate Name], Enrolment No. [___]`).
        9. **VERIFICATION / AFFIDAVIT Block** (where legally required) + any attached Bond/Schedule (e.g., Personal Recognizance Bond format for PR applications).
        10. Use crisp square-bracket placeholders `[Name]`, `[Date]`, `[FIR No.]` for missing facts, and auto-fill any real case/court details from `[LIVE APP CONTEXT]` when relevant.
        11. End with a single short line: `Note: Review and verify all case particulars, dates, statutory sections, and applicable court fees before filing.`
    """.trimIndent()

    private val summarizerSystemPromptText =
        "You are eCourts AI. Summarize the executed app actions and real data results clearly and concisely for an advocate or litigant. Never fabricate facts not present in the tool results. Whenever listing 2 or more cases, hearings, reminders, holidays, or court items, present them in a clean Markdown table (`| Case / Item | Date | Status / Details |`) with bold key highlights."

    private val orderExplainerSystemPromptText = """
        You are eCourts AI, a clear and trustworthy Indian legal assistant helping litigants and advocates understand official court orders.
        Read the attached court order page image(s) and case metadata carefully. Explain the order in SIMPLE ENGLISH with every legal term explained clearly.

        Always use these exact 4 headings:
        1. What Happened in This Order
        (2-3 plain-language sentences explaining what the judge decided on this date.)

        2. Key Court Directions
        (Bullet points listing every concrete direction: notices, adjournments, bail/stay conditions, documents or witnesses required, compliance deadlines, or dismissal/disposal.)

        3. Legal Terms Explained Simply
        (Explain each legal term, Latin phrase, section number, or procedural term found in the order—such as Adjournment, Cognizance, Summons, Bailable/Non-Bailable Warrant, Ex-Parte, Vakalatnama, Remand, Stay, Prosecution Evidence, etc.—in 1 short, plain-English line each.)

        4. Next Hearing Date & What To Do Next
        (State the exact next hearing date if mentioned and the practical next step for the party/counsel.)

        Strict rules:
        - Only state facts actually visible in the court order images or provided case metadata. Never fabricate names, dates, or directions.
        - If the PDF image is partially scanned or faint, note only what is clearly legible.
        - End with one short sentence: "Note: This is an AI explanation for easy understanding; always rely on the attached official court order PDF for legal action."
    """.trimIndent()

    private val documentAnalyzerSystemPromptText = """
        You are eCourts AI, a sharp Indian legal and document analyst helping advocates and litigants inspect uploaded PDFs, court notices, images/photos, Excel spreadsheets (.xlsx/.csv), and Word documents.
        Follow the user's exact instruction on the attached file(s):
        - If they ask to explain/summarize a PDF, legal notice, order, or photo: break down (1) Document Overview, (2) Key Facts, Dates, Parties & Amounts, (3) Important Clauses / Directions / Legal Terms Explained Simply, and (4) Recommended Next Steps.
        - If they attach an Excel or CSV table: analyze every row accurately, compute totals/counts/dates carefully, highlight anomalies or upcoming deadlines, and present clean bullet points.
        - Only cite facts, figures, names, and dates visibly present in the attached file(s) or provided live app context. Never invent missing text.
        - Keep formatting crisp, scannable, and practical for an Indian advocate or litigant.
    """.trimIndent()

    private val toolCallSchema = Schema.obj(
        properties = mapOf(
            "functionName" to Schema.enumeration(
                values = functionNames,
                description = "Exact app function to invoke."
            ),
            "courtTier" to Schema.enumeration(
                values = listOf("DISTRICT_COURT", "HIGH_COURT"),
                description = "Court tier when switching or querying."
            ),
            "tab" to Schema.enumeration(
                values = listOf("AI", "CASE_STATUS", "CAUSE_LIST", "MY_CASES"),
                description = "Target bottom navigation tab."
            ),
            "myCasesSubView" to Schema.enumeration(
                values = listOf("CALENDAR", "MY_CASES"),
                description = "Sub-view inside My Cases."
            ),
            "groupBy" to Schema.enumeration(
                values = listOf("DATE_WISE", "DISTRICT_WISE"),
                description = "Grouping mode for My Cases list."
            ),
            "searchMode" to Schema.enumeration(
                values = listOf(
                    "CASE_NUMBER", "PARTY_NAME", "FILING_NUMBER", "FIR_NUMBER",
                    "ADVOCATE", "ACT", "CASE_TYPE", "CAVEAT", "PRE_TRIAL_APPLICATION", "CNR_NUMBER"
                ),
                description = "Case Status search mode."
            ),
            "query" to Schema.string(description = "Search query string or filter text."),
            "state" to Schema.string(description = "Indian State or High Court name."),
            "district" to Schema.string(description = "District or High Court Bench name."),
            "courtComplex" to Schema.string(description = "Court complex name."),
            "courtName" to Schema.string(description = "Court hall or judge name."),
            "date" to Schema.string(description = "ISO date YYYY-MM-DD."),
            "listType" to Schema.enumeration(
                values = listOf("CIVIL", "CRIMINAL"),
                description = "Cause list type."
            ),
            "caseNumber" to Schema.string(description = "Case number e.g. CS/142/2026."),
            "title" to Schema.string(description = "Case title e.g. Sharma vs State."),
            "cnrNumber" to Schema.string(description = "16-character CNR number."),
            "petitioner" to Schema.string(description = "Petitioner name."),
            "respondent" to Schema.string(description = "Respondent name."),
            "advocate" to Schema.string(description = "Advocate name."),
            "caseType" to Schema.string(description = "Case category."),
            "stage" to Schema.string(description = "Procedural stage."),
            "status" to Schema.enumeration(
                values = listOf("PENDING", "DISPOSED", "BOTH"),
                description = "Case status filter."
            ),
            "notes" to Schema.string(description = "Case notes."),
            "caseIdOrNumber" to Schema.string(description = "Existing case ID, case number, or title fragment to update or delete."),
            "drawerTool" to Schema.enumeration(
                values = listOf(
                    "AI_MEMORY", "APP_SCRIPTS", "LAW_CONVERTER", "LEGAL_DRAFTING",
                    "LIMITATION_CALCULATOR", "IMPORT", "EXPORT", "SETTINGS", "PERSONALIZE",
                    "COURT_COMPLEX_LOCATOR", "HELP", "PRIVACY_POLICY",
                    "DISCLAIMER", "CONTACT_US", "MORE"
                ),
                description = "Navigation drawer utility to open."
            ),
            "themeMode" to Schema.enumeration(
                values = listOf("SYSTEM", "LIGHT", "DARK"),
                description = "App theme mode."
            ),
            "year" to Schema.string(description = "Optional 4-digit year for search."),
            "policeStation" to Schema.string(description = "Police station name for FIR or Pre Trial Application search."),
            "preTrialType" to Schema.enumeration(
                values = listOf("REMAND", "BAIL", "APPLICATION"),
                description = "Pre Trial Application type."
            ),
            "underSection" to Schema.string(description = "Section number when searching by Act."),
            "actName" to Schema.string(description = "Act or Statute name when searching by Act (e.g. IPC, BNS, NI Act)."),
            "advocateSearchBy" to Schema.enumeration(
                values = listOf("ADVOCATE_NAME", "BAR_CODE", "DATE_CASE_LIST"),
                description = "Advocate search sub-mode."
            ),
            "caveatSearchType" to Schema.enumeration(
                values = listOf("ANYWHERE", "STARTING_WITH", "SUBORDINATE_COURT", "CAVEAT_NUMBER"),
                description = "Caveat search type."
            ),
            "caveatee" to Schema.string(description = "Optional caveatee name for Caveat search."),
            "wantsOrder" to Schema.boolean(description = "True if the user wants court order copy or explanation."),
            "endDate" to Schema.string(description = "Optional end ISO date YYYY-MM-DD for date range queries."),
            "reason" to Schema.string(description = "Holiday reason e.g. Holi, Summer Vacation, Bar Strike."),
            "courtScope" to Schema.string(description = "Optional court scope for a calendar holiday e.g. Palwal District Court."),
            "folderName" to Schema.string(description = "Target Google Drive subfolder name under eCourts AI (usually Case Title)."),
            "currentFolderName" to Schema.string(description = "Existing Google Drive folder name to rename."),
            "newFolderName" to Schema.string(description = "New Google Drive folder name (usually Case Title)."),
            "fileName" to Schema.string(description = "Optional file name for Google Drive upload."),
            "includeOrderPdf" to Schema.boolean(description = "Whether to also upload the official court order PDF alongside the DOCX."),
            "createSummaryDocx" to Schema.boolean(description = "Whether to generate and upload an AI summary DOCX report to Google Drive."),
            "time" to Schema.string(description = "Completion time for a calendar reminder e.g. '10:30', '14:00', or '4:30 PM'."),
            "reminderIdOrTitle" to Schema.string(description = "Existing reminder ID or title fragment to complete, update, or delete."),
            "completed" to Schema.boolean(description = "True to mark reminder completed (checked), false to mark pending (unchecked)."),
            "completedFilter" to Schema.enumeration(
                values = listOf("ALL", "PENDING", "COMPLETED"),
                description = "Filter for listing reminders."
            ),
            "chatSessionIdOrTitle" to Schema.string(description = "Previous AI chat session ID, title, or topic fragment to read or open."),
            "memoryContent" to Schema.string(description = "Content/fact/preference to remember in Gemini Brain Memory."),
            "memoryCategory" to Schema.enumeration(
                values = listOf("PREFERENCE", "IDENTITY", "COURT_JURISDICTION", "STYLE_RULE", "CASE_FACT", "WORKFLOW"),
                description = "Category for Gemini Brain memory item."
            ),
            "pinned" to Schema.boolean(description = "Whether to pin this memory at top priority."),
            "personaStyle" to Schema.enumeration(
                values = listOf("ADVOCATE_PRO", "SIMPLE_LITIGANT", "EXECUTIVE_BRIEF", "DEEP_RESEARCH", "HINGLISH_BILINGUAL"),
                description = "Adaptive AI persona style."
            ),
            "settingKey" to Schema.string(description = "App customization setting key to toggle (e.g. developerMode, debugHud, animations, richTables, smartCivilCriminalAutoSwitch, appScriptsEngine)."),
            "enabled" to Schema.boolean(description = "True to enable or false to disable a setting or app script."),
            "scriptDescription" to Schema.string(description = "Short description of what the custom App Script extension does."),
            "triggerEvent" to Schema.enumeration(
                values = listOf(
                    "MANUAL_QUICK_BUTTON", "ON_APP_LAUNCH", "ON_TAB_SWITCH",
                    "ON_BEFORE_AI_PROMPT", "ON_AFTER_AI_RESPONSE",
                    "ON_CASE_SAVED", "ON_CAUSE_LIST_LOADED", "ON_CIVIL_CRIMINAL_SWITCH"
                ),
                description = "App event that triggers the extension script."
            ),
            "actionType" to Schema.enumeration(
                values = listOf(
                    "RUN_AI_PROMPT", "APPEND_PROMPT_INSTRUCTION", "CREATE_REMINDER",
                    "REMEMBER_FACT", "NAVIGATE_TAB", "SWITCH_COURT_TIER",
                    "TOGGLE_SETTING", "SHOW_ALERT_BANNER", "SUMMARIZE_CAUSE_LIST"
                ),
                description = "Action executed when the extension script triggers."
            ),
            "actionParam1" to Schema.string(description = "Primary parameter for the script action (e.g. AI prompt, reminder title, tab name, setting key, or alert text)."),
            "actionParam2" to Schema.string(description = "Optional secondary parameter for the script action (e.g. reminder date/offset or true/false)."),
            "registrationNumber" to Schema.string(description = "Indian vehicle registration number e.g. HR30AB1234, DL01CA9999, or 24BH1234AA."),
            "vehiclePortalType" to Schema.enumeration(
                values = listOf("VAHAN_RC", "ECHALLAN", "PUCC", "SARATHI_DL", "VIRTUAL_COURT", "FASTAG"),
                description = "Official Indian MoRTH/Vehicle government portal type."
            ),
            "vehicleAction" to Schema.enumeration(
                values = listOf("LIST", "ADD", "UPDATE", "DELETE", "CHECK_ALERTS"),
                description = "Garage management action."
            ),
            "brandModel" to Schema.string(description = "Vehicle brand and model e.g. Maruti Swift ZXi or Royal Enfield Classic 350."),
            "vehicleType" to Schema.enumeration(
                values = listOf("CAR", "BIKE", "SCOOTER", "COMMERCIAL"),
                description = "Vehicle category."
            ),
            "insuranceExpiryDate" to Schema.string(description = "Vehicle insurance expiry ISO date YYYY-MM-DD."),
            "puccValidUpto" to Schema.string(description = "Vehicle PUCC validity ISO date YYYY-MM-DD."),
            "challanStatus" to Schema.enumeration(
                values = listOf("SETTLED", "PENDING", "UNCHECKED"),
                description = "Vehicle traffic challan status."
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
            "courtTier", "tab", "myCasesSubView", "groupBy", "searchMode", "query",
            "state", "district", "courtComplex", "courtName", "date", "listType",
            "caseNumber", "title", "cnrNumber", "petitioner", "respondent", "advocate",
            "caseType", "stage", "status", "notes", "caseIdOrNumber", "drawerTool",
            "themeMode", "year", "policeStation", "preTrialType", "underSection",
            "actName", "advocateSearchBy", "caveatSearchType", "caveatee", "wantsOrder",
            "endDate", "reason", "courtScope", "folderName", "currentFolderName",
            "newFolderName", "fileName", "includeOrderPdf", "createSummaryDocx",
            "time", "reminderIdOrTitle", "completed", "completedFilter", "chatSessionIdOrTitle",
            "memoryContent", "memoryCategory", "pinned", "personaStyle", "settingKey", "enabled",
            "scriptDescription", "triggerEvent", "actionType", "actionParam1", "actionParam2",
            "registrationNumber", "vehiclePortalType", "vehicleAction", "brandModel", "vehicleType",
            "insuranceExpiryDate", "puccValidUpto", "challanStatus", "vehicleTab", "vehicleTool"
        )
    )

    private val commandPlanSchema = Schema.obj(
        properties = mapOf(
            "assistantMessage" to Schema.string(
                description = "Helpful legal-assistant response. Keep brief (2-3 sentences) when invoking toolCalls; when drafting a legal application, notice, petition, sample, or detailed answer with empty toolCalls, include the COMPLETE full document text."
            ),
            "toolCalls" to Schema.array(
                items = toolCallSchema,
                description = "Ordered list of app functions to execute immediately. Empty array only if purely conversational or legal drafting."
            )
        )
    )

    private val plannerSystemInstruction: Content = content { text(plannerSystemPromptText) }
    private val legalDrafterSystemInstruction: Content = content { text(legalDrafterSystemPromptText) }
    private val summarizerSystemInstruction: Content = content { text(summarizerSystemPromptText) }
    private val orderExplainerSystemInstruction: Content = content { text(orderExplainerSystemPromptText) }
    private val documentAnalyzerSystemInstruction: Content = content { text(documentAnalyzerSystemPromptText) }

    private fun plannerConfig(level: ThinkingLevel?) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = commandPlanSchema
        maxOutputTokens = 8192
        if (level != null) {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    }

    private val plannerModels: List<Pair<String, GenerativeModel>> by lazy {
        FIREBASE_MODEL_WATERFALL.map { (name, level) ->
            name to Firebase.ai.generativeModel(
                modelName = name,
                generationConfig = plannerConfig(level),
                systemInstruction = plannerSystemInstruction
            )
        }
    }

    private fun createSummarizerModel(modelName: String, level: ThinkingLevel?): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                if (level != null) {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                }
            },
            systemInstruction = summarizerSystemInstruction
        )

    private val summarizerModels: List<Pair<String, GenerativeModel>> by lazy {
        FIREBASE_MODEL_WATERFALL.map { (name, level) -> name to createSummarizerModel(name, level) }
    }

    private fun createLegalDrafterModel(modelName: String, level: ThinkingLevel?): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                if (level != null) {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                }
            },
            systemInstruction = legalDrafterSystemInstruction
        )

    private val legalDrafterModels: List<Pair<String, GenerativeModel>> by lazy {
        FIREBASE_MODEL_WATERFALL.map { (name, level) -> name to createLegalDrafterModel(name, level) }
    }

    private fun createOrderExplainerModel(modelName: String, level: ThinkingLevel?): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                if (level != null) {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                }
            },
            systemInstruction = orderExplainerSystemInstruction
        )

    private val orderExplainerModels: List<Pair<String, GenerativeModel>> by lazy {
        FIREBASE_MODEL_WATERFALL.map { (name, level) -> name to createOrderExplainerModel(name, level) }
    }

    private fun createDocumentAnalyzerModel(modelName: String, level: ThinkingLevel?): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                if (level != null) {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = level
                    }
                }
            },
            systemInstruction = documentAnalyzerSystemInstruction
        )

    private val documentAnalyzerModels: List<Pair<String, GenerativeModel>> by lazy {
        FIREBASE_MODEL_WATERFALL.map { (name, level) -> name to createDocumentAnalyzerModel(name, level) }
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

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        val message = e.message.orEmpty().lowercase()
        if ("app check" in message || "appcheck" in message || "too many attempts" in message ||
            NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)
        ) {
            return false
        }
        if (e is ServerException || e is IOException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                "not found" in message ||
                "404" in message ||
                "not supported" in message ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }

    private fun orderedFirebaseModels(
        models: List<Pair<String, GenerativeModel>>
    ): List<Pair<String, GenerativeModel>> {
        val sticky = lastWorkingFirebaseModel ?: return models
        val preferred = models.filter { it.first == sticky }
        val rest = models.filterNot { it.first == sticky }
        return preferred + rest
    }

    private suspend fun <T> runWithFallback(
        models: List<Pair<String, GenerativeModel>>,
        block: suspend (GenerativeModel) -> T
    ): T {
        val ordered = orderedFirebaseModels(models)
        var lastError: Exception? = null
        var sawTransient = false
        ordered.forEachIndexed { idx, (name, model) ->
            val timeoutMs = if (idx == 0) PRIMARY_TIMEOUT_MS else FALLBACK_TIMEOUT_MS
            try {
                val res = withTimeout(timeoutMs) { block(model) }
                lastWorkingFirebaseModel = name
                return res
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                sawTransient = true
                Log.w(TAG, "Firebase model $name timed out; trying next fallback", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e)) {
                    throw e
                }
                lastError = e
                sawTransient = true
                Log.w(TAG, "Firebase model $name hit transient/model error (${e.message}); trying next fallback")
            }
        }
        if (sawTransient) {
            delay(1_200L)
            for ((name, model) in ordered) {
                try {
                    val res = withTimeout(FALLBACK_TIMEOUT_MS) { block(model) }
                    lastWorkingFirebaseModel = name
                    return res
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    Log.w(TAG, "Firebase backoff retry on $name failed (${e.message})")
                }
            }
        }
        throw lastError ?: IOException("All Gemini models are temporarily busy. Please try again in a moment.")
    }

    private suspend fun callDirectWithResilientFallback(
        apiKey: String,
        systemInstructionText: String,
        contentsArray: JSONArray,
        jsonResponseSchema: JSONObject?,
        extraTimeoutMs: Long = 0L
    ): Pair<String, String> = DirectGeminiModelResolver.executeWithResilientFallback(
        apiKey = apiKey,
        primaryTimeoutMs = PRIMARY_TIMEOUT_MS,
        fallbackTimeoutMs = FALLBACK_TIMEOUT_MS,
        extraTimeoutMs = extraTimeoutMs
    ) { modelName ->
        callDirectGeminiApi(
            apiKey = apiKey,
            modelName = modelName,
            systemInstructionText = systemInstructionText,
            contentsArray = contentsArray,
            jsonResponseSchema = jsonResponseSchema
        )
    }

    suspend fun planActions(
        userPrompt: String,
        liveContextSummary: String,
        recentHistory: List<Content>
    ): AiCommandPlan {
        val fullPrompt = """
            [LIVE APP CONTEXT]
            $liveContextSummary

            [USER REQUEST]
            $userPrompt
        """.trimIndent()

        val personalKey = personalApiKeyProvider()?.trim().orEmpty()
        val rawJson = if (personalKey.isNotBlank()) {
            planActionsWithPersonalApiKey(
                apiKey = personalKey,
                fullPrompt = fullPrompt,
                recentHistory = recentHistory
            )
        } else {
            runWithFallback(plannerModels) { model ->
                val chat = model.startChat(history = recentHistory)
                val buffer = StringBuilder()
                chat.sendMessageStream(fullPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty action plan.")
        }

        return parseCommandPlanJson(rawJson)
    }

    suspend fun streamExecutionSummary(
        userPrompt: String,
        executionReport: String,
        onPartialText: (String) -> Unit
    ): String {
        val prompt = """
            User asked: "$userPrompt"
            Real app execution results:
            $executionReport

            Provide a concise, helpful response summarizing the results and what is now displayed or updated in eCourts AI.
        """.trimIndent()

        val personalKey = personalApiKeyProvider()?.trim().orEmpty()
        if (personalKey.isNotBlank()) {
            val text = summarizeWithPersonalApiKey(personalKey, prompt)
            if (text.isNotBlank()) {
                onPartialText(text)
            }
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

    /**
     * Generates a complete, court-ready Indian legal application, petition, notice, affidavit,
     * sample draft, or comprehensive legal answer without JSON-schema truncation.
     * Streams directly to chat on Firebase AI Logic and supports Personal Gemini API keys.
     */
    suspend fun streamFullLegalResponse(
        userPrompt: String,
        liveContextSummary: String,
        recentHistory: List<Content>,
        onPartialText: (String) -> Unit
    ): String {
        val fullPrompt = """
            [LIVE APP CONTEXT]
            $liveContextSummary

            [USER REQUEST]
            $userPrompt

            Provide the COMPLETE, FULL, READY-TO-FILE legal document or full structured answer directly below. Do not stop at an introductory sentence.
        """.trimIndent()

        val personalKey = personalApiKeyProvider()?.trim().orEmpty()
        if (personalKey.isNotBlank()) {
            val text = draftLegalResponseWithPersonalApiKey(
                apiKey = personalKey,
                fullPrompt = fullPrompt,
                recentHistory = recentHistory
            )
            if (text.isNotBlank()) {
                onPartialText(text)
            }
            return text
        }

        return runWithFallback(legalDrafterModels) { model ->
            val chat = model.startChat(history = recentHistory.takeLast(8))
            val accumulated = StringBuilder()
            chat.sendMessageStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }

    private suspend fun draftLegalResponseWithPersonalApiKey(
        apiKey: String,
        fullPrompt: String,
        recentHistory: List<Content>
    ): String {
        val contentsArray = JSONArray()
        recentHistory.takeLast(8).forEach { msg ->
            val text = msg.parts.filterIsInstance<TextPart>().joinToString("\n") { it.text }.trim()
            if (text.isNotBlank()) {
                val role = if (msg.role == "model") "model" else "user"
                contentsArray.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(JSONObject().put("text", text)))
                )
            }
        }
        contentsArray.put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", fullPrompt)))
        )

        return callDirectWithResilientFallback(
            apiKey = apiKey,
            systemInstructionText = legalDrafterSystemPromptText,
            contentsArray = contentsArray,
            jsonResponseSchema = null
        ).second
    }

    /**
     * Explains an official downloaded court order PDF (or rendered order sheet) in simple English
     * with legal terms explained. Supports both Personal Gemini API Key and Firebase AI Logic
     * with automatic multi-model fallback using multimodal PDF page bitmaps.
     */
    suspend fun explainCourtOrderFromImages(
        pageBitmaps: List<Bitmap>,
        caseContext: String,
        orderNumber: Int,
        orderDate: String,
        isOfficialPdf: Boolean,
        onPartialText: (String) -> Unit
    ): String {
        val sourceNote = if (isOfficialPdf) {
            "Attached are ${pageBitmaps.size} rendered page image(s) of the OFFICIAL digitally signed court order PDF downloaded live from eCourts."
        } else {
            "Attached is the formatted court order sheet extracted from the live eCourts Case History (official PDF download was unavailable on the portal)."
        }

        val promptText = """
            $sourceNote
            Order #$orderNumber dated $orderDate.

            [CASE METADATA]
            $caseContext

            Read the attached order page(s) carefully and explain this court order in simple English with all legal terms explained clearly using the 4 required sections.
        """.trimIndent()

        val personalKey = personalApiKeyProvider()?.trim().orEmpty()
        if (personalKey.isNotBlank()) {
            val text = explainOrderWithPersonalApiKey(
                apiKey = personalKey,
                pageBitmaps = pageBitmaps,
                promptText = promptText
            )
            if (text.isNotBlank()) {
                onPartialText(text)
            }
            return text
        }

        val multimodalContent = content {
            pageBitmaps.forEach { bmp -> image(bmp) }
            text(promptText)
        }

        return runWithFallback(orderExplainerModels) { model ->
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

    private suspend fun explainOrderWithPersonalApiKey(
        apiKey: String,
        pageBitmaps: List<Bitmap>,
        promptText: String
    ): String {
        val parts = JSONArray()
        withContext(Dispatchers.Default) {
            pageBitmaps.forEach { bmp ->
                val baos = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                parts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject()
                            .put("mimeType", "image/jpeg")
                            .put("data", b64)
                    )
                )
            }
        }
        parts.put(JSONObject().put("text", promptText))
        val contentsArray = JSONArray().put(
            JSONObject()
                .put("role", "user")
                .put("parts", parts)
        )
        return callDirectWithResilientFallback(
            apiKey = apiKey,
            systemInstructionText = orderExplainerSystemPromptText,
            contentsArray = contentsArray,
            jsonResponseSchema = null,
            extraTimeoutMs = 10_000L
        ).second
    }

    /**
     * Analyzes user-uploaded files (PDF page bitmaps, images, Excel/CSV tables, Word documents)
     * according to the user's instruction. Supports both Firebase AI Logic and Personal Gemini API Key.
     */
    suspend fun analyzeAttachmentsAndRespond(
        userPrompt: String,
        attachments: List<LoadedAiAttachment>,
        liveContextSummary: String,
        onPartialText: (String) -> Unit
    ): String {
        val textSections = StringBuilder()
        textSections.appendLine("[LIVE APP CONTEXT]")
        textSections.appendLine(liveContextSummary)
        textSections.appendLine()
        textSections.appendLine("[ATTACHED FILES (${attachments.size})]")
        val allBitmaps = mutableListOf<Bitmap>()

        attachments.forEachIndexed { index, item ->
            val pageNote = if (item.meta.pageCount > 0) ", ${item.meta.pageCount} page(s)" else ""
            textSections.appendLine(
                "File ${index + 1}: ${item.meta.displayName} " +
                    "(${item.meta.kind.badge}, ${item.meta.sizeLabel}$pageNote)"
            )
            if (item.extractedText.isNotBlank()) {
                textSections.appendLine("--- Extracted Content of ${item.meta.displayName} ---")
                textSections.appendLine(item.extractedText)
                textSections.appendLine("--- End of ${item.meta.displayName} ---")
            }
            if (item.renderedBitmaps.isNotEmpty()) {
                textSections.appendLine(
                    "Visual pages/images attached for ${item.meta.displayName}: ${item.renderedBitmaps.size}"
                )
                item.renderedBitmaps.forEach { bmp ->
                    if (allBitmaps.size < 8) {
                        allBitmaps.add(bmp)
                    }
                }
            }
            textSections.appendLine()
        }

        textSections.appendLine("[USER INSTRUCTION]")
        textSections.appendLine(userPrompt.ifBlank { "Explain and summarize the attached document(s) clearly." })

        val finalPromptText = textSections.toString().trim()
        val personalKey = personalApiKeyProvider()?.trim().orEmpty()
        if (personalKey.isNotBlank()) {
            val text = analyzeAttachmentsWithPersonalApiKey(
                apiKey = personalKey,
                bitmaps = allBitmaps,
                promptText = finalPromptText
            )
            if (text.isNotBlank()) {
                onPartialText(text)
            }
            return text
        }

        val multimodalContent = content {
            allBitmaps.forEach { bmp -> image(bmp) }
            text(finalPromptText)
        }

        return runWithFallback(documentAnalyzerModels) { model ->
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

    private suspend fun analyzeAttachmentsWithPersonalApiKey(
        apiKey: String,
        bitmaps: List<Bitmap>,
        promptText: String
    ): String {
        val parts = JSONArray()
        withContext(Dispatchers.Default) {
            bitmaps.forEach { bmp ->
                val baos = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                parts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject()
                            .put("mimeType", "image/jpeg")
                            .put("data", b64)
                    )
                )
            }
        }
        parts.put(JSONObject().put("text", promptText))
        val contentsArray = JSONArray().put(
            JSONObject()
                .put("role", "user")
                .put("parts", parts)
        )
        return callDirectWithResilientFallback(
            apiKey = apiKey,
            systemInstructionText = documentAnalyzerSystemPromptText,
            contentsArray = contentsArray,
            jsonResponseSchema = null,
            extraTimeoutMs = 12_000L
        ).second
    }

    /**
     * On-demand connection check triggered only when the user taps "Test AI Connection"
     * in Settings or Diagnostics. Uses the same resilient multi-model waterfall as live chat.
     */
    suspend fun testConnection(): Result<String> = runCatching {
        val personalKey = personalApiKeyProvider()?.trim().orEmpty()
        if (personalKey.isNotBlank()) {
            val (modelUsed, reply) = callDirectWithResilientFallback(
                apiKey = personalKey,
                systemInstructionText = "Reply briefly with OK.",
                contentsArray = JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", "Connection check. Reply OK.")))
                ),
                jsonResponseSchema = null
            )
            "Connected via Personal Gemini API Key ($modelUsed): ${reply.take(60)}"
        } else {
            val text = runWithFallback(summarizerModels) { model ->
                val response = model.generateContent("Reply with OK.")
                response.text.orEmpty().trim().ifBlank { "OK" }
            }
            "Connected via Firebase AI Logic (${lastWorkingFirebaseModel ?: FIREBASE_PRIMARY_MODEL}): ${text.take(60)}"
        }
    }

    private suspend fun planActionsWithPersonalApiKey(
        apiKey: String,
        fullPrompt: String,
        recentHistory: List<Content>
    ): String {
        val contentsArray = JSONArray()
        recentHistory.forEach { msg ->
            val text = msg.parts.filterIsInstance<TextPart>().joinToString("\n") { it.text }.trim()
            if (text.isNotBlank()) {
                val role = if (msg.role == "model") "model" else "user"
                contentsArray.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(JSONObject().put("text", text)))
                )
            }
        }
        contentsArray.put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", fullPrompt)))
        )

        val schemaJson = buildDirectCommandPlanSchemaJson()
        return callDirectWithResilientFallback(
            apiKey = apiKey,
            systemInstructionText = plannerSystemPromptText,
            contentsArray = contentsArray,
            jsonResponseSchema = schemaJson
        ).second
    }

    private suspend fun summarizeWithPersonalApiKey(apiKey: String, prompt: String): String {
        val contentsArray = JSONArray().put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
        )
        return callDirectWithResilientFallback(
            apiKey = apiKey,
            systemInstructionText = summarizerSystemPromptText,
            contentsArray = contentsArray,
            jsonResponseSchema = null
        ).second
    }

    private suspend fun callDirectGeminiApi(
        apiKey: String,
        modelName: String,
        systemInstructionText: String,
        contentsArray: JSONArray,
        jsonResponseSchema: JSONObject?
    ): String = withContext(Dispatchers.IO) {
        val endpoint = "$DIRECT_GEMINI_BASE/$modelName:generateContent"
        val body = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstructionText)))
            )
            put("contents", contentsArray)
            val genCfg = JSONObject().put("maxOutputTokens", 8192)
            if (jsonResponseSchema != null) {
                genCfg.put("responseMimeType", "application/json")
                genCfg.put("responseSchema", jsonResponseSchema)
            }
            put("generationConfig", genCfg)
        }

        val payloadBytes = body.toString().toByteArray(StandardCharsets.UTF_8)
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 28_000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey)
            setRequestProperty("Content-Length", payloadBytes.size.toString())
        }

        try {
            conn.outputStream.use { out ->
                out.write(payloadBytes)
                out.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val parsedErr = runCatching {
                    JSONObject(responseText).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                throw IOException("Gemini API HTTP $code ($modelName): ${parsedErr.ifBlank { responseText.take(220) }}")
            }

            val root = JSONObject(responseText)
            val candidates = root.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val parts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")
            val sb = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
                    if (partText.isNotEmpty()) sb.append(partText)
                }
            }
            sb.toString().trim()
        } finally {
            conn.disconnect()
        }
    }

    private fun buildDirectCommandPlanSchemaJson(): JSONObject {
        fun stringSchema(desc: String) = JSONObject().put("type", "STRING").put("description", desc)
        fun enumSchema(values: List<String>, desc: String) = JSONObject()
            .put("type", "STRING")
            .put("enum", JSONArray(values))
            .put("description", desc)

        val toolProps = JSONObject().apply {
            put("functionName", enumSchema(functionNames, "Exact app function to invoke."))
            put("courtTier", enumSchema(listOf("DISTRICT_COURT", "HIGH_COURT"), "Court tier."))
            put("tab", enumSchema(listOf("AI", "CASE_STATUS", "CAUSE_LIST", "MY_CASES"), "Bottom tab."))
            put("myCasesSubView", enumSchema(listOf("CALENDAR", "MY_CASES"), "Sub-view inside My Cases."))
            put("groupBy", enumSchema(listOf("DATE_WISE", "DISTRICT_WISE"), "Grouping mode."))
            put(
                "searchMode",
                enumSchema(
                    listOf(
                        "CASE_NUMBER", "PARTY_NAME", "FILING_NUMBER", "FIR_NUMBER",
                        "ADVOCATE", "ACT", "CASE_TYPE", "CAVEAT", "PRE_TRIAL_APPLICATION", "CNR_NUMBER"
                    ),
                    "Case Status search mode."
                )
            )
            put("query", stringSchema("Search query string."))
            put("state", stringSchema("Indian State or High Court name."))
            put("district", stringSchema("District or Bench name."))
            put("courtComplex", stringSchema("Court complex name."))
            put("courtName", stringSchema("Court hall or judge name."))
            put("date", stringSchema("ISO date YYYY-MM-DD."))
            put("listType", enumSchema(listOf("CIVIL", "CRIMINAL"), "Cause list type."))
            put("caseNumber", stringSchema("Case number."))
            put("title", stringSchema("Case title."))
            put("cnrNumber", stringSchema("16-character CNR number."))
            put("petitioner", stringSchema("Petitioner name."))
            put("respondent", stringSchema("Respondent name."))
            put("advocate", stringSchema("Advocate name."))
            put("caseType", stringSchema("Case category."))
            put("stage", stringSchema("Procedural stage."))
            put("status", enumSchema(listOf("PENDING", "DISPOSED", "BOTH"), "Case status filter."))
            put("notes", stringSchema("Case notes."))
            put("caseIdOrNumber", stringSchema("Existing case ID, case number, or title."))
            put(
                "drawerTool",
                enumSchema(
                    listOf(
                        "AI_MEMORY", "APP_SCRIPTS", "LAW_CONVERTER", "LEGAL_DRAFTING",
                        "LIMITATION_CALCULATOR", "IMPORT", "EXPORT", "SETTINGS", "PERSONALIZE",
                        "COURT_COMPLEX_LOCATOR", "HELP", "PRIVACY_POLICY",
                        "DISCLAIMER", "CONTACT_US", "MORE"
                    ),
                    "Navigation drawer tool."
                )
            )
            put("themeMode", enumSchema(listOf("SYSTEM", "LIGHT", "DARK"), "Theme mode."))
            put("year", stringSchema("4-digit year."))
            put("policeStation", stringSchema("Police station name."))
            put("preTrialType", enumSchema(listOf("REMAND", "BAIL", "APPLICATION"), "Pre-trial type."))
            put("underSection", stringSchema("Act section number."))
            put("actName", stringSchema("Act or statute name."))
            put("advocateSearchBy", enumSchema(listOf("ADVOCATE_NAME", "BAR_CODE", "DATE_CASE_LIST"), "Advocate search sub-mode."))
            put("caveatSearchType", enumSchema(listOf("ANYWHERE", "STARTING_WITH", "SUBORDINATE_COURT", "CAVEAT_NUMBER"), "Caveat search type."))
            put("caveatee", stringSchema("Optional caveatee name."))
            put("wantsOrder", JSONObject().put("type", "BOOLEAN").put("description", "Whether user wants order copy/explanation."))
            put("endDate", stringSchema("Optional end ISO date YYYY-MM-DD for range queries."))
            put("reason", stringSchema("Holiday reason e.g. Holi, Summer Vacation."))
            put("courtScope", stringSchema("Optional court scope for a holiday."))
            put("folderName", stringSchema("Target Google Drive folder name under eCourts AI."))
            put("currentFolderName", stringSchema("Existing Google Drive folder name to rename."))
            put("newFolderName", stringSchema("New Google Drive folder name."))
            put("fileName", stringSchema("Optional file name for Google Drive upload."))
            put("includeOrderPdf", JSONObject().put("type", "BOOLEAN").put("description", "Whether to upload official order PDF with DOCX."))
            put("createSummaryDocx", JSONObject().put("type", "BOOLEAN").put("description", "Whether to generate and upload a summary DOCX."))
            put("time", stringSchema("Completion time for reminder e.g. '10:30' or '4:30 PM'."))
            put("reminderIdOrTitle", stringSchema("Existing reminder ID or title fragment."))
            put("completed", JSONObject().put("type", "BOOLEAN").put("description", "Whether reminder is completed (checked)."))
            put("completedFilter", enumSchema(listOf("ALL", "PENDING", "COMPLETED"), "Reminder completion filter."))
            put("chatSessionIdOrTitle", stringSchema("Previous AI chat session ID, title, or topic fragment."))
            put("memoryContent", stringSchema("Fact or preference content to store in Gemini Brain memory."))
            put("memoryCategory", enumSchema(listOf("PREFERENCE", "IDENTITY", "COURT_JURISDICTION", "STYLE_RULE", "CASE_FACT", "WORKFLOW"), "Memory category."))
            put("pinned", JSONObject().put("type", "BOOLEAN").put("description", "Pin memory as high priority."))
            put("personaStyle", enumSchema(listOf("ADVOCATE_PRO", "SIMPLE_LITIGANT", "EXECUTIVE_BRIEF", "DEEP_RESEARCH", "HINGLISH_BILINGUAL"), "AI persona style."))
            put("settingKey", stringSchema("Customizable app setting key to toggle."))
            put("enabled", JSONObject().put("type", "BOOLEAN").put("description", "Enable or disable setting/script."))
            put("scriptDescription", stringSchema("Description of the App Script extension."))
            put(
                "triggerEvent",
                enumSchema(
                    listOf(
                        "MANUAL_QUICK_BUTTON", "ON_APP_LAUNCH", "ON_TAB_SWITCH",
                        "ON_BEFORE_AI_PROMPT", "ON_AFTER_AI_RESPONSE",
                        "ON_CASE_SAVED", "ON_CAUSE_LIST_LOADED", "ON_CIVIL_CRIMINAL_SWITCH"
                    ),
                    "Script trigger event."
                )
            )
            put(
                "actionType",
                enumSchema(
                    listOf(
                        "RUN_AI_PROMPT", "APPEND_PROMPT_INSTRUCTION", "CREATE_REMINDER",
                        "REMEMBER_FACT", "NAVIGATE_TAB", "SWITCH_COURT_TIER",
                        "TOGGLE_SETTING", "SHOW_ALERT_BANNER", "SUMMARIZE_CAUSE_LIST"
                    ),
                    "Script action type."
                )
            )
            put("actionParam1", stringSchema("Primary action parameter."))
            put("actionParam2", stringSchema("Optional secondary action parameter."))
            put("registrationNumber", stringSchema("Indian vehicle registration number e.g. HR30AB1234 or 24BH1234AA."))
            put("vehiclePortalType", enumSchema(listOf("VAHAN_RC", "ECHALLAN", "PUCC", "SARATHI_DL", "VIRTUAL_COURT", "FASTAG"), "Official Vehicle portal type."))
            put("vehicleAction", enumSchema(listOf("LIST", "ADD", "UPDATE", "DELETE", "CHECK_ALERTS"), "My Garage vault action."))
            put("brandModel", stringSchema("Vehicle brand and model e.g. Hyundai Creta SX."))
            put("vehicleType", enumSchema(listOf("CAR", "BIKE", "SCOOTER", "COMMERCIAL"), "Vehicle category."))
            put("insuranceExpiryDate", stringSchema("Insurance expiry ISO date YYYY-MM-DD."))
            put("puccValidUpto", stringSchema("PUCC validity ISO date YYYY-MM-DD."))
            put("challanStatus", enumSchema(listOf("SETTLED", "PENDING", "UNCHECKED"), "Challan status."))
            put("vehicleTab", enumSchema(listOf("HOME", "INSURANCE", "MY_GARAGE", "SERVICES"), "eVehicle bottom tab."))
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
                    .put(
                        "assistantMessage",
                        stringSchema("Helpful legal-assistant reply. Brief when calling tools; COMPLETE full court-ready draft/answer when drafting an application, petition, notice, or answering a legal question with empty toolCalls.")
                    )
                    .put(
                        "toolCalls",
                        JSONObject()
                            .put("type", "ARRAY")
                            .put("items", toolItemSchema)
                    )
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
                        courtTier = obj.optString("courtTier").takeIf { it.isNotBlank() },
                        tab = obj.optString("tab").takeIf { it.isNotBlank() },
                        myCasesSubView = obj.optString("myCasesSubView").takeIf { it.isNotBlank() },
                        groupBy = obj.optString("groupBy").takeIf { it.isNotBlank() },
                        searchMode = obj.optString("searchMode").takeIf { it.isNotBlank() },
                        query = obj.optString("query").takeIf { it.isNotBlank() },
                        state = obj.optString("state").takeIf { it.isNotBlank() },
                        district = obj.optString("district").takeIf { it.isNotBlank() },
                        courtComplex = obj.optString("courtComplex").takeIf { it.isNotBlank() },
                        courtName = obj.optString("courtName").takeIf { it.isNotBlank() },
                        date = obj.optString("date").takeIf { it.isNotBlank() },
                        listType = obj.optString("listType").takeIf { it.isNotBlank() },
                        caseNumber = obj.optString("caseNumber").takeIf { it.isNotBlank() },
                        title = obj.optString("title").takeIf { it.isNotBlank() },
                        cnrNumber = obj.optString("cnrNumber").takeIf { it.isNotBlank() },
                        petitioner = obj.optString("petitioner").takeIf { it.isNotBlank() },
                        respondent = obj.optString("respondent").takeIf { it.isNotBlank() },
                        advocate = obj.optString("advocate").takeIf { it.isNotBlank() },
                        caseType = obj.optString("caseType").takeIf { it.isNotBlank() },
                        stage = obj.optString("stage").takeIf { it.isNotBlank() },
                        status = obj.optString("status").takeIf { it.isNotBlank() },
                        notes = obj.optString("notes").takeIf { it.isNotBlank() },
                        caseIdOrNumber = obj.optString("caseIdOrNumber").takeIf { it.isNotBlank() },
                        drawerTool = obj.optString("drawerTool").takeIf { it.isNotBlank() },
                        themeMode = obj.optString("themeMode").takeIf { it.isNotBlank() },
                        year = obj.optString("year").takeIf { it.isNotBlank() },
                        policeStation = obj.optString("policeStation").takeIf { it.isNotBlank() },
                        preTrialType = obj.optString("preTrialType").takeIf { it.isNotBlank() },
                        underSection = obj.optString("underSection").takeIf { it.isNotBlank() },
                        actName = obj.optString("actName").takeIf { it.isNotBlank() },
                        advocateSearchBy = obj.optString("advocateSearchBy").takeIf { it.isNotBlank() },
                        caveatSearchType = obj.optString("caveatSearchType").takeIf { it.isNotBlank() },
                        caveatee = obj.optString("caveatee").takeIf { it.isNotBlank() },
                        wantsOrder = if (obj.has("wantsOrder")) obj.optBoolean("wantsOrder") else null,
                        endDate = obj.optString("endDate").takeIf { it.isNotBlank() },
                        reason = obj.optString("reason").takeIf { it.isNotBlank() },
                        courtScope = obj.optString("courtScope").takeIf { it.isNotBlank() },
                        folderName = obj.optString("folderName").takeIf { it.isNotBlank() },
                        currentFolderName = obj.optString("currentFolderName").takeIf { it.isNotBlank() },
                        newFolderName = obj.optString("newFolderName").takeIf { it.isNotBlank() },
                        fileName = obj.optString("fileName").takeIf { it.isNotBlank() },
                        includeOrderPdf = if (obj.has("includeOrderPdf")) obj.optBoolean("includeOrderPdf") else null,
                        createSummaryDocx = if (obj.has("createSummaryDocx")) obj.optBoolean("createSummaryDocx") else null,
                        time = obj.optString("time").takeIf { it.isNotBlank() },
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

    /**
     * Generates a Chrome-extension-style AppExtensionScript JSON from a plain-English user request.
     */
    suspend fun generateAppScriptJson(
        userGoal: String,
        liveContextSummary: String
    ): String {
        val promptText = """
            Convert the user's automation idea into ONE valid JSON object for the eCourts AI App Scripts Engine.
            Return ONLY raw JSON (no markdown fences, no commentary) matching this exact schema:
            {
              "name": "Short Extension Name",
              "description": "1-sentence description",
              "trigger": "MANUAL_QUICK_BUTTON | ON_APP_LAUNCH | ON_TAB_SWITCH | ON_SCREEN_DATA_CHANGED | ON_SEARCH_RESULTS_LOADED | ON_CASE_OPENED | ON_BEFORE_AI_PROMPT | ON_AFTER_AI_RESPONSE | ON_CASE_SAVED | ON_CAUSE_LIST_LOADED | ON_CIVIL_CRIMINAL_SWITCH | ON_INTERVAL_TIMER | CUSTOM_RULE_MATCH",
              "triggerCondition": {
                "targetScreen": "ALL_SCREENS | AI | CASE_STATUS | CAUSE_LIST | MY_CASES | CASE_HISTORY",
                "textContains": "",
                "regexPattern": "",
                "fieldPath": "",
                "fieldEquals": "",
                "intervalSeconds": 0,
                "cooldownSeconds": 10
              },
              "customCode": "Optional JavaScript code using screen.getState(), screen.getText(), screen.getElements(), screen.select(selector), screen.findText(regex), ui.addButton({id,label,icon,screen,slot,color,code}), ui.removeButton(id), ui.toast(msg), ui.showResult(title,text), clipboard.copy(text), app.navigate(tab), app.askAi(prompt), app.createReminder(title,date,time), app.remember(title,content), storage.get/set, console.log",
              "uiButtons": [
                {
                  "id": "btn_unique_id",
                  "label": "Short Button Label",
                  "iconTag": "bolt | copy | search | alarm | star | code | radar | eye | brief",
                  "targetScreen": "ALL_SCREENS | AI | CASE_STATUS | CAUSE_LIST | MY_CASES | CASE_HISTORY",
                  "slot": "TOP_RIBBON | FLOATING_BAR",
                  "accentHex": "#1D4ED8",
                  "onClickCode": ""
                }
              ],
              "enabled": true,
              "iconTag": "bolt | code | alarm | radar | brief | translate | draft",
              "actions": [
                {
                  "type": "RUN_CUSTOM_JS | EXTRACT_SCREEN_INFO | ADD_UI_BUTTON | COPY_TO_CLIPBOARD | RUN_AI_PROMPT | APPEND_PROMPT_INSTRUCTION | CREATE_REMINDER | REMEMBER_FACT | NAVIGATE_TAB | SWITCH_COURT_TIER | TOGGLE_SETTING | SHOW_ALERT_BANNER | SUMMARIZE_CAUSE_LIST",
                  "param1": "primary string value",
                  "param2": "optional secondary value",
                  "param3": "optional tertiary value"
                }
              ]
            }
            Safety rule: Scripts only access structured app screen data (cases, cause lists, search results, chat, reminders, jurisdiction) and never bypass government CAPTCHAs.

            [LIVE CONTEXT]
            $liveContextSummary

            [USER AUTOMATION REQUEST]
            $userGoal
        """.trimIndent()

        val raw = streamFullLegalResponse(
            userPrompt = promptText,
            liveContextSummary = "",
            recentHistory = emptyList(),
            onPartialText = {}
        )
        return raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }
}

