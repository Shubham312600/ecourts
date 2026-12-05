package com.example.ai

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
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

private const val TAG = "AiCourtController"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val DIRECT_GEMINI_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
private const val DIRECT_PRIMARY_MODEL = "gemini-3.5-flash-lite"
private const val DIRECT_FALLBACK_MODEL = "gemini-3.8-flash"
private const val FIREBASE_PRIMARY_MODEL = "gemini-3.5-flash-lite"
private const val FIREBASE_FALLBACK_MODEL = "gemini-4-hydrogen"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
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
    val underSection: String? = null
)

data class AiCommandPlan(
    val assistantMessage: String,
    val toolCalls: List<AiToolCall>
)

class AiCourtController(
    private val personalApiKeyProvider: () -> String? = { null }
) {

    fun activeEngineLabel(): String {
        val key = personalApiKeyProvider()?.trim().orEmpty()
        return if (key.isNotBlank()) {
            "Personal Gemini API Key ($DIRECT_PRIMARY_MODEL)"
        } else {
            "Firebase AI Logic ($FIREBASE_PRIMARY_MODEL)"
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
        "openCaseHistory"
    )

    private val plannerSystemPromptText = """
        You are eCourts AI, the full-app intelligent controller embedded inside the eCourts AI Android app for Indian District Courts and High Courts.
        All court rosters, cause lists, and case status lookups connect LIVE to official Indian government eCourts servers (services.ecourts.gov.in and hcservices.ecourts.gov.in).

        Available functions you can call in `toolCalls` (chain multiple in order when requested):
        1. switchCourtTier(courtTier): Switch global top-bar mode between DISTRICT_COURT and HIGH_COURT.
        2. navigateToTab(tab): Jump to AI, CASE_STATUS, CAUSE_LIST, or MY_CASES.
        3. openMyCasesView(myCasesSubView, groupBy?, date?): Open CALENDAR or MY_CASES sub-view, optionally set DATE_WISE or DISTRICT_WISE, or jump to a specific YYYY-MM-DD calendar date.
        4. searchCaseStatus(searchMode, query, state?, district?, courtComplex?, caseType?, policeStation?, preTrialType?, underSection?, year?, status?, courtTier?): Sync live eCourts dropdowns and open the selected Case Status search mode (CASE_NUMBER, PARTY_NAME, FILING_NUMBER, FIR_NUMBER, ADVOCATE, ACT, CASE_TYPE, CAVEAT, PRE_TRIAL_APPLICATION, or CNR_NUMBER) ready for live CAPTCHA submission.
        5. fetchCauseList(listType, state?, district?, courtComplex?, courtName?, date?, courtTier?): Sync live eCourts jurisdiction/judges and open Cause List (CIVIL or CRIMINAL) for the requested court and date, or summarize the currently loaded live cause list.
        6. getMyCases(query?, date?, courtTier?): Inspect/filter the user's cloud-saved cases (e.g. today's hearings, undated cases, or search by party/number).
        7. addCaseToMyCases(caseNumber, title, courtTier?, state?, district?, cnrNumber?, petitioner?, respondent?, advocate?, caseType?, date?, stage?, status?, notes?): Save a new case to the user's cloud Firestore docket (use `date` as nextHearingDate YYYY-MM-DD).
        8. updateCaseDetails(caseIdOrNumber, date?, stage?, status?, notes?): Update an existing saved case's next hearing date, stage, status, or notes.
        9. deleteCaseFromMyCases(caseIdOrNumber): Delete a saved case matching the case ID, case number, or title.
        10. syncMyCases(): Trigger an immediate cloud sync refresh of My Cases.
        11. openDrawerTool(drawerTool): Open IMPORT, EXPORT, SETTINGS, PERSONALIZE, COURT_COMPLEX_LOCATOR, HELP, PRIVACY_POLICY, DISCLAIMER, CONTACT_US, or MORE.
        12. locateCourtComplex(state?, district?, query?): Open the Court Complex Locator filtered to that query.
        13. updatePersonalization(courtTier?, state?, district?, courtComplex?, themeMode?): Save default court jurisdiction or Light/Dark/System theme to Firestore preferences.
        14. openCaseHistory(caseIdOrNumber?, cnrNumber?, query?): Open the full 9-section Case History screen for a currently loaded live case or saved case matching that number, CNR, or party name.

        Rules:
        - Always prefer executing real app functions over telling the user to tap manually.
        - Keep `assistantMessage` crisp, authoritative, and natural (2-4 sentences).
        - Never invent fake cases, fake judge names, or fake database IDs; only reference real data from the live context provided.
        - Use ISO dates (YYYY-MM-DD) computed relative to the Current Date in the live context.
    """.trimIndent()

    private val summarizerSystemPromptText =
        "You are eCourts AI. Summarize the executed app actions and real data results clearly and concisely for an advocate or litigant. Never fabricate facts not present in the tool results. Keep it crisp, structured, and under 120 words."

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
                values = listOf("PENDING", "DISPOSED"),
                description = "Case status."
            ),
            "notes" to Schema.string(description = "Case notes."),
            "caseIdOrNumber" to Schema.string(description = "Existing case ID, case number, or title fragment to update or delete."),
            "drawerTool" to Schema.enumeration(
                values = listOf(
                    "IMPORT", "EXPORT", "SETTINGS", "PERSONALIZE",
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
            "underSection" to Schema.string(description = "Section number when searching by Act.")
        ),
        optionalProperties = listOf(
            "courtTier", "tab", "myCasesSubView", "groupBy", "searchMode", "query",
            "state", "district", "courtComplex", "courtName", "date", "listType",
            "caseNumber", "title", "cnrNumber", "petitioner", "respondent", "advocate",
            "caseType", "stage", "status", "notes", "caseIdOrNumber", "drawerTool",
            "themeMode", "year", "policeStation", "preTrialType", "underSection"
        )
    )

    private val commandPlanSchema = Schema.obj(
        properties = mapOf(
            "assistantMessage" to Schema.string(
                description = "Concise, helpful legal-assistant response explaining what actions are being taken or answering the user's question."
            ),
            "toolCalls" to Schema.array(
                items = toolCallSchema,
                description = "Ordered list of app functions to execute immediately. Empty array only if purely conversational."
            )
        )
    )

    private val plannerSystemInstruction: Content = content { text(plannerSystemPromptText) }
    private val summarizerSystemInstruction: Content = content { text(summarizerSystemPromptText) }

    private fun plannerConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = commandPlanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlannerModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FIREBASE_PRIMARY_MODEL,
            generationConfig = plannerConfig(ThinkingLevel.MINIMAL),
            systemInstruction = plannerSystemInstruction
        )
    }

    private val fallbackPlannerModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FIREBASE_FALLBACK_MODEL,
            generationConfig = plannerConfig(ThinkingLevel.LOW),
            systemInstruction = plannerSystemInstruction
        )
    }

    private fun createSummarizerModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = summarizerSystemInstruction
        )

    private val primarySummarizerModel: GenerativeModel by lazy {
        createSummarizerModel(FIREBASE_PRIMARY_MODEL, ThinkingLevel.MINIMAL)
    }

    private val fallbackSummarizerModel: GenerativeModel by lazy {
        createSummarizerModel(FIREBASE_FALLBACK_MODEL, ThinkingLevel.LOW)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || "appcheck" in message || "too many attempts" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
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
            runWithFallback(primaryPlannerModel, fallbackPlannerModel) { model ->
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

        return runWithFallback(primarySummarizerModel, fallbackSummarizerModel) { model ->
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
     * On-demand connection check triggered only when the user taps "Test AI Connection"
     * in Settings or Diagnostics. Never invoked automatically.
     */
    suspend fun testConnection(): Result<String> = runCatching {
        val personalKey = personalApiKeyProvider()?.trim().orEmpty()
        if (personalKey.isNotBlank()) {
            val reply = callDirectGeminiApi(
                apiKey = personalKey,
                modelName = DIRECT_PRIMARY_MODEL,
                systemInstructionText = "Reply briefly with OK.",
                contentsArray = JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", "Connection check. Reply OK.")))
                ),
                jsonResponseSchema = null
            )
            "Connected via Personal Gemini API Key ($DIRECT_PRIMARY_MODEL): ${reply.take(60)}"
        } else {
            val response = withTimeout(PRIMARY_TIMEOUT_MS) {
                primarySummarizerModel.generateContent("Reply with OK.")
            }
            val text = response.text.orEmpty().trim().ifBlank { "OK" }
            "Connected via Firebase AI Logic ($FIREBASE_PRIMARY_MODEL): ${text.take(60)}"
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
        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                callDirectGeminiApi(
                    apiKey = apiKey,
                    modelName = DIRECT_PRIMARY_MODEL,
                    systemInstructionText = plannerSystemPromptText,
                    contentsArray = contentsArray,
                    jsonResponseSchema = schemaJson
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message.orEmpty().lowercase()
            if ("api key" in msg || "401" in msg || "403" in msg || "invalid" in msg) {
                throw e
            }
            Log.w(TAG, "Direct primary model failed (${e.message}); trying $DIRECT_FALLBACK_MODEL")
            withTimeout(FALLBACK_TIMEOUT_MS) {
                callDirectGeminiApi(
                    apiKey = apiKey,
                    modelName = DIRECT_FALLBACK_MODEL,
                    systemInstructionText = plannerSystemPromptText,
                    contentsArray = contentsArray,
                    jsonResponseSchema = schemaJson
                )
            }
        }
    }

    private suspend fun summarizeWithPersonalApiKey(apiKey: String, prompt: String): String {
        val contentsArray = JSONArray().put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
        )
        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                callDirectGeminiApi(
                    apiKey = apiKey,
                    modelName = DIRECT_PRIMARY_MODEL,
                    systemInstructionText = summarizerSystemPromptText,
                    contentsArray = contentsArray,
                    jsonResponseSchema = null
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            withTimeout(FALLBACK_TIMEOUT_MS) {
                callDirectGeminiApi(
                    apiKey = apiKey,
                    modelName = DIRECT_FALLBACK_MODEL,
                    systemInstructionText = summarizerSystemPromptText,
                    contentsArray = contentsArray,
                    jsonResponseSchema = null
                )
            }
        }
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
            val genCfg = JSONObject().put("maxOutputTokens", 4096)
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
            connectTimeout = 18_000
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
                throw IOException(parsedErr.ifBlank { "Gemini API returned HTTP $code" })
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
            put("status", enumSchema(listOf("PENDING", "DISPOSED"), "Case status."))
            put("notes", stringSchema("Case notes."))
            put("caseIdOrNumber", stringSchema("Existing case ID, case number, or title."))
            put(
                "drawerTool",
                enumSchema(
                    listOf(
                        "IMPORT", "EXPORT", "SETTINGS", "PERSONALIZE",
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
                    .put("assistantMessage", stringSchema("Concise legal-assistant reply."))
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
        val json = JSONObject(cleaned)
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
                        underSection = obj.optString("underSection").takeIf { it.isNotBlank() }
                    )
                )
            }
        }
        return AiCommandPlan(assistantMessage = message, toolCalls = calls)
    }
}
