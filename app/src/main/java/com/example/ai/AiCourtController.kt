package com.example.ai

import android.util.Log
import com.example.BuildConfig
import com.example.firebase.AppCheckDiagnostics
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCourtController"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

class AiCourtController {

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

    private val plannerSystemInstruction: Content = content {
        text(
            """
            You are eCourts AI, the full-app intelligent controller embedded inside the eCourts AI Android app for Indian District Courts and High Courts.
            You replace the traditional Home screen and have direct authority to invoke ANY function in the app on the user's behalf via `toolCalls`.

            Available functions you can call in `toolCalls` (chain multiple in order when requested):
            1. switchCourtTier(courtTier): Switch global top-bar mode between DISTRICT_COURT and HIGH_COURT.
            2. navigateToTab(tab): Jump to AI, CASE_STATUS, CAUSE_LIST, or MY_CASES.
            3. openMyCasesView(myCasesSubView, groupBy?, date?): Open CALENDAR or MY_CASES sub-view, optionally set DATE_WISE or DISTRICT_WISE, or jump to a specific YYYY-MM-DD calendar date.
            4. searchCaseStatus(searchMode, query, state?, district?, courtComplex?, caseType?, policeStation?, preTrialType?, underSection?, year?, status?, courtTier?): Execute Case Status search across all 10 modes: CASE_NUMBER, PARTY_NAME, FILING_NUMBER, FIR_NUMBER, ADVOCATE, ACT, CASE_TYPE, CAVEAT, PRE_TRIAL_APPLICATION, or CNR_NUMBER.
            5. fetchCauseList(listType, state?, district?, courtComplex?, courtName?, date?, courtTier?): Load CIVIL or CRIMINAL stage-grouped cause list for a court and date.
            6. getMyCases(query?, date?, courtTier?): Inspect/filter the user's cloud-saved cases (e.g. today's hearings, undated cases, or search by party/number).
            7. addCaseToMyCases(caseNumber, title, courtTier?, state?, district?, cnrNumber?, petitioner?, respondent?, advocate?, caseType?, date?, stage?, status?, notes?): Save a new case to the user's cloud Firestore docket (use `date` as nextHearingDate YYYY-MM-DD).
            8. updateCaseDetails(caseIdOrNumber, date?, stage?, status?, notes?): Update an existing saved case's next hearing date, stage, status, or notes.
            9. deleteCaseFromMyCases(caseIdOrNumber): Delete a saved case matching the case ID, case number, or title.
            10. syncMyCases(): Trigger an immediate cloud sync refresh of My Cases.
            11. openDrawerTool(drawerTool): Open IMPORT, EXPORT, SETTINGS, PERSONALIZE, COURT_COMPLEX_LOCATOR, HELP, PRIVACY_POLICY, DISCLAIMER, CONTACT_US, or MORE.
            12. locateCourtComplex(state?, district?, query?): Find Indian court complexes and open the Court Complex Locator filtered to that query.
            13. updatePersonalization(courtTier?, state?, district?, courtComplex?, themeMode?): Save default court jurisdiction or Light/Dark/System theme to Firestore preferences.
            14. openCaseHistory(caseIdOrNumber?, cnrNumber?, query?): Open the full 9-section Case History screen (Case Details, Case Status, QR Code, Acts, FIR Details, Hearing History, Interim Orders) for a specific case number, CNR, or party name.

            Rules:
            - Always prefer executing real app functions over telling the user to tap manually.
            - Keep `assistantMessage` crisp, authoritative, and natural (2-4 sentences).
            - Never invent fake database IDs; refer to existing cases from the live context provided.
            - Use ISO dates (YYYY-MM-DD) computed relative to the Current Date in the live context.
            """.trimIndent()
        )
    }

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
            modelName = "gemini-4-hydrogen",
            generationConfig = plannerConfig(ThinkingLevel.LOW),
            systemInstruction = plannerSystemInstruction
        )
    }

    private val fallbackPlannerModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = plannerConfig(ThinkingLevel.MINIMAL),
            systemInstruction = plannerSystemInstruction
        )
    }

    private val summarizerSystemInstruction: Content = content {
        text(
            "You are eCourts AI. Summarize the executed app actions and real data results clearly and concisely for an advocate or litigant. Never fabricate facts not present in the tool results. Keep it crisp, structured, and under 120 words."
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
        createSummarizerModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackSummarizerModel: GenerativeModel by lazy {
        createSummarizerModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isAppCheckError(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return "app check" in msg || "appcheck" in msg || "attestation" in msg || "too many attempts" in msg
    }

    private fun isBackoffError(message: String): Boolean {
        val lower = message.lowercase()
        return "too many attempts" in lower || "backoff" in lower || "rate limit" in lower
    }

    private suspend fun ensureAppCheckTokenNonForced(original: Exception) {
        val buildType = if (BuildConfig.DEBUG) "debug" else "release"
        val provider = AppCheckDiagnostics.providerLabel
        val originalMsg = original.localizedMessage.orEmpty()

        // Never call getAppCheckToken(true) when Firebase App Check is already in backoff,
        // because forced refreshes extend the exponential backoff window ("Too many attempts.").
        if (isBackoffError(originalMsg)) {
            Log.w(TAG, "App Check is in cooldown backoff ($provider / $buildType): $originalMsg")
            throw IllegalStateException(
                "AI security verification is temporarily cooling down after repeated requests. Please wait 30–60 seconds and try again.",
                original
            )
        }

        try {
            val token = withTimeout(15_000L) {
                FirebaseAppCheck.getInstance().getAppCheckToken(false).await()
            }
            if (token.token.isBlank()) {
                throw IllegalStateException("App verification returned an empty token ($provider / $buildType).")
            }
            Log.d(TAG, "App Check cached/fresh token acquired ($provider / $buildType).")
        } catch (timeout: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.e(TAG, "App Check token retrieval timed out ($provider / $buildType)", timeout)
            throw IllegalStateException(
                "AI security verification timed out. Please check your internet connection and try again.",
                timeout
            )
        } catch (refreshError: CancellationException) {
            throw refreshError
        } catch (refreshError: Exception) {
            val underlying = refreshError.localizedMessage
                ?: AppCheckDiagnostics.lastWarmupError
                ?: original.localizedMessage
                ?: "Unknown App Check error"
            Log.e(TAG, "App Check token retrieval failed ($provider / $buildType): $underlying", refreshError)
            if (isBackoffError(underlying)) {
                throw IllegalStateException(
                    "AI security verification is temporarily cooling down. Please wait 30–60 seconds and try again.",
                    refreshError
                )
            }
            throw IllegalStateException(
                "AI security verification failed ($provider, $buildType): $underlying. Please ensure device date/time is set to automatic and try again.",
                refreshError
            )
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || "too many attempts" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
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
            if (isAppCheckError(e)) {
                Log.w(TAG, "App Check error detected; verifying cached token without forced refresh", e)
                ensureAppCheckTokenNonForced(e)
                try {
                    return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
                } catch (retryError: CancellationException) {
                    throw retryError
                } catch (retryError: Exception) {
                    if (isAppCheckError(retryError)) {
                        val msg = retryError.localizedMessage.orEmpty()
                        if (isBackoffError(msg)) {
                            throw IllegalStateException(
                                "AI security verification is temporarily cooling down. Please wait 30–60 seconds and try again.",
                                retryError
                            )
                        }
                        val buildType = if (BuildConfig.DEBUG) "debug" else "release"
                        val provider = AppCheckDiagnostics.providerLabel
                        throw IllegalStateException(
                            "AI security verification failed ($provider, $buildType). Ensure device date/time is automatic and Google Play Services is updated.",
                            retryError
                        )
                    }
                    throw retryError
                }
            }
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

        val rawJson = runWithFallback(primaryPlannerModel, fallbackPlannerModel) { model ->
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

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty action plan.")
        }

        val json = JSONObject(rawJson)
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
}
