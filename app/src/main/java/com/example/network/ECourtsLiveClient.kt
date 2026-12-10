package com.example.network

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.webkit.CookieManager
import com.example.data.AdvocateSearchBy
import com.example.data.AppTab
import com.example.data.CaseHistoryRecord
import com.example.data.CaseSearchMode
import com.example.data.CaseStatusFilter
import com.example.data.CaseStatusSearchParams
import com.example.data.CauseListEntry
import com.example.data.CauseListType
import com.example.data.CaveatSearchType
import com.example.data.CourtTier
import com.example.data.DirectoryCaseRecord
import com.example.data.ECourtsOption
import com.example.data.IndianCourtDirectory
import com.example.data.InterimOrderEntry
import com.example.data.LiveCaseHistoryArgs
import com.example.data.PreTrialType
import com.example.ui.components.CaptchaClarityProcessor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "ECourtsLiveClient"

private const val DC_BASE = "https://services.ecourts.gov.in/ecourtindia_v6/"
private const val HC_BASE = "https://hcservices.ecourts.gov.in/hcservices/"
private const val USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"
private const val CONNECT_TIMEOUT_MS = 16_000
private const val READ_TIMEOUT_MS = 22_000

class ECourtsSessionResetException(message: String) : IOException(message)

data class LiveCaseStatusOutcome(
    val records: List<DirectoryCaseRecord> = emptyList(),
    val directHistory: CaseHistoryRecord? = null,
    val serverNotice: String? = null
)

data class ECourtsSessionDiagnostics(
    val tierLabel: String = "District Court",
    val activeRoute: String = "Not connected",
    val transportMode: String = "Headless Browser (Primary)",
    val tokenStatus: String = "Pending",
    val tokenPrefix: String = "None",
    val tokenSource: String = "None",
    val tokenRotationCount: Int = 0,
    val cookiesStatus: String = "None",
    val captchaBinding: String = "Not loaded",
    val lastRequestSummary: String = "Idle",
    val serverTodayIso: String? = null
)

/**
 * Unified, mutex-serialized live client connected directly to official Indian Government eCourts servers:
 *  - District Courts: https://services.ecourts.gov.in/ecourtindia_v6/
 *  - High Courts: https://hcservices.ecourts.gov.in/hcservices/
 *
 * Uses [ECourtsWebViewBridge] (route-aligned headless Chromium session with live XHR/fetch token
 * interception) as the PRIMARY transport, with automatic serialized direct HTTP fallback.
 */
class ECourtsLiveClient(
    private val webViewBridge: ECourtsWebViewBridge? = null
) {

    private class TierSession(val baseUrl: String) {
        val cookies = ConcurrentHashMap<String, String>()
        val mutex = Mutex()
        @Volatile
        var appToken: String = ""
        @Volatile
        var bootstrapped: Boolean = false
        @Volatile
        var cachedStates: List<ECourtsOption> = emptyList()
        @Volatile
        var lastCaptchaFromWebView: Boolean = false
        @Volatile
        var lastCaptchaRoute: ECourtsPortalRoute? = null
        @Volatile
        var serverTodayIso: String? = null
        @Volatile
        var lastCauseListCascadeKey: String = ""
        @Volatile
        var lastCaseStatusCascadeKey: String = ""
        @Volatile
        var componentsJsUrl: String = "${DC_BASE}js/components.js"
        @Volatile
        var antiBotDelimeter: String = ""
        @Volatile
        var antiBotHeaderSpec: Map<String, String?> = emptyMap()
        @Volatile
        var capturedAntiBotHeaders: Map<String, String> = emptyMap()
    }

    private suspend inline fun <T> runCancellableCatching(crossinline block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private val dcSession = TierSession(DC_BASE)
    private val hcSession = TierSession(HC_BASE)
    private val scSession = TierSession(SupremeCourtLiveClient.SCI_BASE + "/")

    private val _sessionDiagnostics = MutableStateFlow(ECourtsSessionDiagnostics())
    val sessionDiagnostics: StateFlow<ECourtsSessionDiagnostics> = _sessionDiagnostics.asStateFlow()

    private fun sessionFor(tier: CourtTier): TierSession = when (tier) {
        CourtTier.DISTRICT_COURT -> dcSession
        CourtTier.HIGH_COURT -> hcSession
        CourtTier.SUPREME_COURT -> scSession
    }

    fun release() {
        webViewBridge?.destroy()
    }

    /**
     * Ensures the headless browser session is aligned to [route].
     * Returns `true` if the active route changed (meaning a fresh CAPTCHA should be loaded).
     */
    suspend fun alignRoute(route: ECourtsPortalRoute): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            if (route.tier == CourtTier.SUPREME_COURT) {
                val changed = scSession.lastCaptchaRoute != route
                scSession.bootstrapped = true
                _sessionDiagnostics.update { prev ->
                    prev.copy(
                        tierLabel = CourtTier.SUPREME_COURT.label,
                        activeRoute = route.label,
                        transportMode = "Direct Official SCI HTTPS",
                        tokenStatus = "Synced (sci.gov.in)",
                        tokenSource = "Direct-SCI",
                        lastRequestSummary = "Route aligned -> ${route.label}"
                    )
                }
                return@runCatching changed
            }
            val bridge = webViewBridge ?: return@runCatching false
            val previous = bridge.currentRoute()
            val meta = bridge.ensureRoute(route, forceReload = false)
            if (previous != route && route.tier == CourtTier.DISTRICT_COURT) {
                dcSession.lastCauseListCascadeKey = ""
                dcSession.lastCaseStatusCascadeKey = ""
            }
            absorbBridgeMeta(route.tier, meta, "Route aligned -> ${route.label}", transport = "Headless Browser (Primary)")
            previous != route
        }
    }

    fun isCaptchaBoundToRoute(tier: CourtTier, expectedRoute: ECourtsPortalRoute): Boolean {
        val session = sessionFor(tier)
        if (tier == CourtTier.SUPREME_COURT) {
            return session.lastCaptchaRoute == expectedRoute
        }
        if (!session.lastCaptchaFromWebView) return false
        return session.lastCaptchaRoute == expectedRoute
    }

    /**
     * Prepares and binds the official eCourts session specifically for an AI Command Center lookup:
     * aligns (or reloads on recovery) the target route, binds State -> District -> Court Complex
     * (`set_data`) on District Case Status so PHP `$_SESSION` matches the confirmed court, and
     * waits for all token-rotating XHRs to reach quiescence.
     */
    suspend fun prepareAiLookupSession(
        tier: CourtTier,
        route: ECourtsPortalRoute,
        stateCode: String,
        distCode: String,
        complexRawCode: String,
        forceReset: Boolean = false,
        mode: CaseSearchMode? = null
    ): Result<WebViewTokenMeta> = withContext(Dispatchers.IO) {
        runCatching {
            if (tier == CourtTier.SUPREME_COURT) {
                scSession.bootstrapped = true
                _sessionDiagnostics.update { prev ->
                    prev.copy(
                        tierLabel = tier.label,
                        activeRoute = route.label,
                        transportMode = "Direct Official SCI HTTPS",
                        tokenStatus = "Synced (sci.gov.in)",
                        lastRequestSummary = "AI Session Synced -> ${route.label}"
                    )
                }
                return@runCatching WebViewTokenMeta(activeRoute = route)
            }
            val bridge = webViewBridge ?: return@runCatching WebViewTokenMeta(activeRoute = route)
            val (tabIds, tabLabel) = mode?.let { districtTabInfoForMode(it) } ?: (emptyList<String>() to "")
            val meta = if (route == ECourtsPortalRoute.DISTRICT_CASE_STATUS &&
                stateCode.isNotBlank() &&
                distCode.isNotBlank() &&
                complexRawCode.isNotBlank()
            ) {
                bridge.bindDistrictCaseStatusSession(
                    stateCode = stateCode,
                    distCode = distCode,
                    complexRawCode = complexRawCode,
                    forceReload = forceReset,
                    targetTabIds = tabIds,
                    targetTabLabel = tabLabel
                )
            } else {
                bridge.ensureRoute(route, forceReload = forceReset)
                bridge.waitForNetworkIdle(route)
            }
            absorbBridgeMeta(
                tier = tier,
                meta = meta,
                requestSummary = if (forceReset) "AI Session Re-synced -> ${route.label}" else "AI Session Synced -> ${route.label}",
                transport = "Headless Browser (Primary)"
            )
            meta
        }
    }

    suspend fun waitForAiSessionIdle(tier: CourtTier, route: ECourtsPortalRoute): Result<WebViewTokenMeta> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (tier == CourtTier.SUPREME_COURT) {
                    return@runCatching WebViewTokenMeta(activeRoute = route)
                }
                val bridge = webViewBridge ?: return@runCatching WebViewTokenMeta(activeRoute = route)
                val meta = bridge.waitForNetworkIdle(route)
                absorbBridgeMeta(tier, meta, "AI Session Settled -> ${route.label}")
                meta
            }
        }

    private fun maskToken(token: String): String {
        val t = token.trim()
        if (t.isBlank()) return "None"
        return if (t.length <= 10) t else "${t.take(6)}…${t.takeLast(4)}"
    }

    private fun summarizeCookies(session: TierSession): String {
        if (session.cookies.isEmpty()) return "None"
        return session.cookies.keys.sorted().joinToString(", ")
    }

    private fun absorbBridgeMeta(
        tier: CourtTier,
        meta: WebViewTokenMeta,
        requestSummary: String,
        transport: String = "Headless Browser (Primary)",
        captchaBindingOverride: String? = null
    ) {
        val session = sessionFor(tier)
        if (meta.appToken.isNotBlank()) {
            session.appToken = meta.appToken
        }
        if (meta.cookieHeader.isNotBlank()) {
            meta.cookieHeader.split(";").forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val name = pair.substring(0, idx).trim()
                    val value = pair.substring(idx + 1).trim()
                    if (name.isNotBlank()) {
                        session.cookies[name] = value
                    }
                }
            }
        }
        if (meta.antiBotHeaders.isNotEmpty() && tier == CourtTier.DISTRICT_COURT) {
            val filtered = DistrictAntiBotHeaders.filterCapturedAntiBotHeaders(meta.antiBotHeaders)
            if (filtered.isNotEmpty()) {
                session.capturedAntiBotHeaders = filtered
            }
        }
        val parsedServerIso = parseServerDateToIso(meta.serverTodayDisplay)
        if (!parsedServerIso.isNullOrBlank()) {
            session.serverTodayIso = parsedServerIso
        }
        val tokenStatus = when {
            tier == CourtTier.HIGH_COURT -> "High Court (Cookie Session)"
            meta.appToken.isNotBlank() -> "Synced"
            else -> "Waiting for token"
        }
        _sessionDiagnostics.update { prev ->
            prev.copy(
                tierLabel = tier.label,
                activeRoute = meta.activeRoute?.label ?: prev.activeRoute,
                transportMode = transport,
                tokenStatus = tokenStatus,
                tokenPrefix = maskToken(meta.appToken.ifBlank { session.appToken }),
                tokenSource = meta.tokenSource,
                tokenRotationCount = meta.tokenVersion,
                cookiesStatus = summarizeCookies(session),
                captchaBinding = captchaBindingOverride ?: prev.captchaBinding,
                lastRequestSummary = requestSummary,
                serverTodayIso = parsedServerIso ?: session.serverTodayIso ?: prev.serverTodayIso
            )
        }
    }

    private fun recordHttpDiagnostics(
        tier: CourtTier,
        summary: String,
        captchaBindingOverride: String? = null
    ) {
        val session = sessionFor(tier)
        _sessionDiagnostics.update { prev ->
            prev.copy(
                tierLabel = tier.label,
                transportMode = "Direct HTTP (Fallback)",
                tokenStatus = if (tier == CourtTier.HIGH_COURT) "High Court (Cookie Session)" else if (session.appToken.isNotBlank()) "Synced (HTTP)" else "Missing",
                tokenPrefix = maskToken(session.appToken),
                tokenSource = "HTTP-Fallback",
                cookiesStatus = summarizeCookies(session),
                captchaBinding = captchaBindingOverride ?: prev.captchaBinding,
                lastRequestSummary = summary
            )
        }
    }

    private fun recordDiagnosticError(tier: CourtTier, summary: String) {
        _sessionDiagnostics.update { prev ->
            prev.copy(
                tierLabel = tier.label,
                lastRequestSummary = summary
            )
        }
    }

    suspend fun fetchStates(
        tier: CourtTier,
        preferredRoute: ECourtsPortalRoute? = null,
        forceRefresh: Boolean = false
    ): Result<List<ECourtsOption>> = withContext(Dispatchers.IO) {
        runCancellableCatching {
            if (tier == CourtTier.SUPREME_COURT) {
                val states = SupremeCourtLiveClient.defaultStates()
                scSession.cachedStates = states
                scSession.bootstrapped = true
                _sessionDiagnostics.update { prev ->
                    prev.copy(
                        tierLabel = tier.label,
                        transportMode = "Direct Official SCI HTTPS",
                        tokenStatus = "Synced (sci.gov.in)",
                        lastRequestSummary = "Supreme Court ready (sci.gov.in)"
                    )
                }
                return@runCancellableCatching states
            }
            val session = sessionFor(tier)
            if (!forceRefresh && session.bootstrapped && session.cachedStates.isNotEmpty()) {
                return@runCancellableCatching session.cachedStates
            }

            var primaryErr: Throwable? = null
            val bridge = webViewBridge
            if (bridge != null) {
                val routesToTry = if (tier == CourtTier.DISTRICT_COURT) {
                    val primaryRoute = preferredRoute ?: ECourtsPortalRoute.DISTRICT_CAUSE_LIST
                    val altRoute = if (primaryRoute == ECourtsPortalRoute.DISTRICT_CASE_STATUS) {
                        ECourtsPortalRoute.DISTRICT_CAUSE_LIST
                    } else {
                        ECourtsPortalRoute.DISTRICT_CASE_STATUS
                    }
                    listOf(primaryRoute, altRoute)
                } else {
                    listOf(ECourtsPortalRoute.HIGH_COURT_MAIN)
                }
                for (route in routesToTry) {
                    try {
                        val payload = bridge.fetchStates(tier, routeOverride = route, forceReload = forceRefresh)
                        absorbBridgeMeta(tier, payload.meta, "fetchStates -> OK (${payload.options.size})")
                        if (payload.options.isNotEmpty()) {
                            session.cachedStates = payload.options
                            session.bootstrapped = true
                            return@runCancellableCatching payload.options
                        }
                        primaryErr = IOException("Official eCourts returned 0 states in browser session.")
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        primaryErr = e
                        recordDiagnosticError(tier, "fetchStates (WebView ${route.label}) -> ${e.message}")
                        Log.w(TAG, "Primary WebView fetchStates failed on ${route.label}: ${e.message}")
                        if (isTimeoutError(e)) break
                    }
                }
            }

            try {
                bootstrapSessionHttp(tier, force = true, absorbWebViewSession = (bridge == null))
                recordHttpDiagnostics(tier, "fetchStates -> OK (${session.cachedStates.size})")
                if (session.cachedStates.isNotEmpty()) {
                    return@runCancellableCatching session.cachedStates
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "HTTP fallback fetchStates failed for ${tier.label}: ${e.message}")
                if (primaryErr == null) primaryErr = e
            }

            throw primaryErr ?: IOException("Official eCourts server returned an empty state list. Please tap Refresh.")
        }
    }

    suspend fun fetchDistricts(
        tier: CourtTier,
        stateCode: String,
        preferredRoute: ECourtsPortalRoute? = null
    ): Result<List<ECourtsOption>> = withContext(Dispatchers.IO) {
        runCancellableCatching {
            if (tier == CourtTier.SUPREME_COURT) {
                return@runCancellableCatching SupremeCourtLiveClient.defaultDistricts()
            }
            var primaryErr: Throwable? = null
            val bridge = webViewBridge
            if (bridge != null) {
                val routesToTry = if (tier == CourtTier.DISTRICT_COURT) {
                    val primary = preferredRoute ?: ECourtsPortalRoute.DISTRICT_CAUSE_LIST
                    val alt = if (primary == ECourtsPortalRoute.DISTRICT_CASE_STATUS) {
                        ECourtsPortalRoute.DISTRICT_CAUSE_LIST
                    } else {
                        ECourtsPortalRoute.DISTRICT_CASE_STATUS
                    }
                    listOf(primary, alt)
                } else {
                    listOf(ECourtsPortalRoute.HIGH_COURT_MAIN)
                }
                for (route in routesToTry) {
                    try {
                        val payload = runDropdownWithSessionRecovery(tier, route) {
                            bridge.fetchDistricts(tier, stateCode, routeOverride = route)
                        }
                        absorbBridgeMeta(tier, payload.meta, "fillDistrict -> OK (${payload.options.size})")
                        if (payload.options.isNotEmpty()) {
                            return@runCancellableCatching payload.options
                        }
                        val targetNoun = if (tier == CourtTier.HIGH_COURT) "High Court benches" else "districts"
                        primaryErr = IOException("Official eCourts returned 0 $targetNoun.")
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        primaryErr = e
                        recordDiagnosticError(tier, "fillDistrict (${route.label}) -> ${e.message}")
                        Log.w(TAG, "Primary WebView fetchDistricts failed for state=$stateCode on ${route.label}: ${e.message}")
                        if (isTimeoutError(e)) break
                    }
                }
            }

            try {
                bootstrapSessionHttp(tier, force = true, absorbWebViewSession = (bridge == null))
                val list = if (tier == CourtTier.DISTRICT_COURT) {
                    val body = postDistrictAjaxHttp(
                        endpoint = "?p=casestatus/fillDistrict",
                        params = mapOf("state_code" to stateCode)
                    )
                    val html = extractDropdownHtmlOrThrow(body, "dist_list", "district_list", "data_list", "con", "html")
                    ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = false)
                } else {
                    val body = postHighCourtAjaxHttp(
                        params = mapOf(
                            "action_code" to "fillBench",
                            "state_code" to stateCode,
                            "appFlag" to "web"
                        )
                    )
                    ECourtsHtmlParser.parseHighCourtOptionResponse(body, includeHeaders = false)
                }
                if (list.isNotEmpty()) {
                    recordHttpDiagnostics(tier, "fillDistrict -> OK (${list.size})")
                    return@runCancellableCatching list
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "HTTP fallback fetchDistricts failed: ${e.message}")
                if (primaryErr == null) primaryErr = e
            }

            val targetNoun = if (tier == CourtTier.HIGH_COURT) "High Court benches" else "districts"
            throw primaryErr ?: IOException("Could not load $targetNoun from official eCourts server. Tap Retry Sync.")
        }
    }

    suspend fun fetchComplexes(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        preferredRoute: ECourtsPortalRoute? = null
    ): Result<List<ECourtsOption>> = withContext(Dispatchers.IO) {
        runCancellableCatching {
            if (tier == CourtTier.SUPREME_COURT) {
                return@runCancellableCatching SupremeCourtLiveClient.defaultComplexes()
            }
            if (tier == CourtTier.HIGH_COURT) {
                return@runCancellableCatching listOf(ECourtsOption(code = distCode, label = "Selected High Court Bench", isHeader = false))
            }
            var primaryErr: Throwable? = null
            val bridge = webViewBridge
            if (bridge != null) {
                val primary = preferredRoute ?: ECourtsPortalRoute.DISTRICT_CAUSE_LIST
                val alt = if (primary == ECourtsPortalRoute.DISTRICT_CASE_STATUS) {
                    ECourtsPortalRoute.DISTRICT_CAUSE_LIST
                } else {
                    ECourtsPortalRoute.DISTRICT_CASE_STATUS
                }
                for (route in listOf(primary, alt)) {
                    try {
                        val payload = runDropdownWithSessionRecovery(tier, route) {
                            bridge.fetchComplexes(tier, stateCode, distCode, routeOverride = route)
                        }
                        absorbBridgeMeta(tier, payload.meta, "fillcomplex -> OK (${payload.options.size})")
                        if (payload.options.isNotEmpty()) {
                            when (route) {
                                ECourtsPortalRoute.DISTRICT_CAUSE_LIST ->
                                    dcSession.lastCauseListCascadeKey = "$stateCode|$distCode"
                                ECourtsPortalRoute.DISTRICT_CASE_STATUS ->
                                    dcSession.lastCaseStatusCascadeKey = "$stateCode|$distCode"
                                else -> Unit
                            }
                            return@runCancellableCatching payload.options
                        }
                        primaryErr = IOException("Official eCourts returned 0 court complexes.")
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        primaryErr = e
                        recordDiagnosticError(tier, "fillcomplex (${route.label}) -> ${e.message}")
                        Log.w(TAG, "Primary WebView fetchComplexes failed for dist=$distCode on ${route.label}: ${e.message}")
                        if (isTimeoutError(e)) break
                    }
                }
            }

            try {
                bootstrapSessionHttp(tier, force = true, absorbWebViewSession = (bridge == null))
                runCatching {
                    postDistrictAjaxHttp(
                        endpoint = "?p=casestatus/fillDistrict",
                        params = mapOf("state_code" to stateCode),
                        allowRetryOnSessionError = false
                    )
                }
                val body = postDistrictAjaxHttp(
                    endpoint = "?p=casestatus/fillcomplex",
                    params = mapOf("state_code" to stateCode, "dist_code" to distCode)
                )
                val html = extractDropdownHtmlOrThrow(body, "complex_list", "data_list", "con", "html")
                val list = ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = false)
                if (list.isNotEmpty()) {
                    recordHttpDiagnostics(tier, "fillcomplex -> OK (${list.size})")
                    return@runCancellableCatching list
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "HTTP fallback fetchComplexes failed: ${e.message}")
                if (primaryErr == null) primaryErr = e
            }

            throw primaryErr ?: IOException("Could not load court complexes from official eCourts server. Tap Retry Sync.")
        }
    }

    suspend fun fetchCauseListCourts(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        complexRawCode: String
    ): Result<List<ECourtsOption>> = withContext(Dispatchers.IO) {
        runCancellableCatching {
            if (tier == CourtTier.SUPREME_COURT) {
                val courts = SupremeCourtLiveClient.fetchCauseListCourts()
                val selectableCount = courts.count { !it.isHeader }
                _sessionDiagnostics.update { prev ->
                    prev.copy(
                        tierLabel = tier.label,
                        activeRoute = ECourtsPortalRoute.SUPREME_COURT_CAUSE_LIST.label,
                        transportMode = "Direct Official SCI HTTPS",
                        tokenStatus = "Synced (sci.gov.in)",
                        lastRequestSummary = "SCI Cause List Roster -> OK ($selectableCount courts & judges)"
                    )
                }
                return@runCancellableCatching courts
            }
            var primaryErr: Throwable? = null
            val bridge = webViewBridge
            val causeRoute = if (tier == CourtTier.HIGH_COURT) {
                ECourtsPortalRoute.HIGH_COURT_MAIN
            } else {
                ECourtsPortalRoute.DISTRICT_CAUSE_LIST
            }
            if (bridge != null) {
                try {
                    val expectedCascadeKey = "$stateCode|$distCode"
                    var effectiveComplexCode = complexRawCode

                    // If we switched routes (e.g. from Case Status or CNR) or haven't hydrated
                    // State -> District -> Complex on ?p=cause_list/ yet, run the authentic cascade
                    // first so PHP $_SESSION and DOM options match the live Cause List page.
                    if (tier == CourtTier.DISTRICT_COURT &&
                        (bridge.currentRoute() != ECourtsPortalRoute.DISTRICT_CAUSE_LIST ||
                            dcSession.lastCauseListCascadeKey != expectedCascadeKey)
                    ) {
                        effectiveComplexCode = hydrateDistrictCauseListCascade(
                            bridge = bridge,
                            stateCode = stateCode,
                            distCode = distCode,
                            complexRawCode = complexRawCode,
                            forceReset = false
                        )
                    }

                    val payload = try {
                        bridge.fetchCauseListCourts(tier, stateCode, distCode, effectiveComplexCode)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        if (tier == CourtTier.DISTRICT_COURT && isRecoverableDropdownSessionError(e.message) && !isTimeoutError(e)) {
                            Log.w(
                                TAG,
                                "Cause List courts session rejected (${e.message}); resetting ?p=cause_list/ and replaying State -> District -> Complex cascade."
                            )
                            val refreshedComplex = hydrateDistrictCauseListCascade(
                                bridge = bridge,
                                stateCode = stateCode,
                                distCode = distCode,
                                complexRawCode = complexRawCode,
                                forceReset = true
                            )
                            bridge.fetchCauseListCourts(tier, stateCode, distCode, refreshedComplex)
                        } else if (isRecoverableDropdownSessionError(e.message) && !isTimeoutError(e)) {
                            val resetMeta = bridge.resetSession(tier, routeOverride = causeRoute)
                            absorbBridgeMeta(tier, resetMeta, "Session reset -> retrying fillCauseList")
                            bridge.fetchCauseListCourts(tier, stateCode, distCode, effectiveComplexCode)
                        } else {
                            throw e
                        }
                    }

                    var selectableCount = payload.options.count { !it.isHeader }
                    if (selectableCount > 0) {
                        absorbBridgeMeta(tier, payload.meta, "fillCauseList -> OK ($selectableCount courts)")
                        return@runCancellableCatching payload.options
                    }

                    // If 0 courts came back on District Cause List, do one clean full-cascade replay before failing
                    if (tier == CourtTier.DISTRICT_COURT) {
                        val refreshedComplex = hydrateDistrictCauseListCascade(
                            bridge = bridge,
                            stateCode = stateCode,
                            distCode = distCode,
                            complexRawCode = complexRawCode,
                            forceReset = true
                        )
                        val retryPayload = bridge.fetchCauseListCourts(tier, stateCode, distCode, refreshedComplex)
                        selectableCount = retryPayload.options.count { !it.isHeader }
                        absorbBridgeMeta(tier, retryPayload.meta, "fillCauseList (retry) -> OK ($selectableCount courts)")
                        if (selectableCount > 0) {
                            return@runCancellableCatching retryPayload.options
                        }
                    }

                    primaryErr = IOException("Official eCourts returned 0 court/judge names for this complex.")
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    primaryErr = e
                    recordDiagnosticError(tier, "fillCauseList -> ${e.message}")
                    Log.w(TAG, "Primary WebView fetchCauseListCourts failed: ${e.message}")
                    if (isTimeoutError(e)) {
                        throw e
                    }
                }
            }

            val (complexCode, _) = parseComplexRawCode(complexRawCode)
            try {
                // Use an isolated fresh HTTP session on fallback so we never clobber the WebView's PHPSESSID token
                bootstrapSessionHttp(tier, force = true, absorbWebViewSession = (bridge == null))
                val list = if (tier == CourtTier.DISTRICT_COURT) {
                    // Hydrate District & Complex in this HTTP session so PHP $_SESSION is initialized
                    runCatching {
                        postDistrictAjaxHttp(
                            endpoint = "?p=casestatus/fillDistrict",
                            params = mapOf("state_code" to stateCode),
                            allowRetryOnSessionError = false
                        )
                    }
                    val refreshedComplexRaw = runCatching {
                        val compBody = postDistrictAjaxHttp(
                            endpoint = "?p=casestatus/fillcomplex",
                            params = mapOf("state_code" to stateCode, "dist_code" to distCode),
                            allowRetryOnSessionError = false
                        )
                        val compHtml = extractDropdownHtmlOrThrow(compBody, "complex_list", "data_list", "con", "html")
                        val compOpts = ECourtsHtmlParser.parseSelectOptions(compHtml, includeHeaders = false)
                        resolveRefreshedComplexCode(complexRawCode, compOpts)
                    }.getOrDefault(complexRawCode)

                    val (httpComplexCode, _) = parseComplexRawCode(refreshedComplexRaw)
                    val bareComplex = httpComplexCode.ifBlank { complexCode }
                    val estCandidates = buildCauseListEstCodeCandidates(refreshedComplexRaw).take(3)
                    var parsed: List<ECourtsOption> = emptyList()
                    var lastHttpErr: Exception? = null
                    runCatching {
                        postDistrictAjaxHttp(
                            endpoint = "?p=casestatus/set_data",
                            params = mapOf(
                                "complex_code" to refreshedComplexRaw,
                                "selected_state_code" to stateCode,
                                "selected_dist_code" to distCode,
                                "selected_est_code" to (estCandidates.firstOrNull().orEmpty()),
                                "state_code" to stateCode,
                                "dist_code" to distCode,
                                "court_complex_code" to bareComplex,
                                "est_code" to (estCandidates.firstOrNull().orEmpty())
                            ),
                            allowRetryOnSessionError = false
                        )
                    }
                    for (estCandidate in estCandidates) {
                        try {
                            val body = postDistrictAjaxHttp(
                                endpoint = "?p=cause_list/fillCauseList",
                                params = mapOf(
                                    "state_code" to stateCode,
                                    "dist_code" to distCode,
                                    "court_complex_code" to bareComplex,
                                    "est_code" to estCandidate,
                                    "search_act" to ""
                                ),
                                allowRetryOnSessionError = false
                            )
                            val html = extractDropdownHtmlOrThrow(body, "cause_list", "court_list", "data_list", "con", "html")
                            val opts = ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = true)
                            if (opts.any { !it.isHeader }) {
                                parsed = opts
                                break
                            }
                        } catch (ex: Exception) {
                            if (ex is CancellationException) throw ex
                            lastHttpErr = ex
                            if (isRecoverableDropdownSessionError(ex.message)) {
                                break
                            }
                        }
                    }
                    if (parsed.isEmpty() && lastHttpErr != null) throw lastHttpErr
                    parsed
                } else {
                    val body = postHighCourtAjaxHttp(
                        params = mapOf(
                            "action_code" to "fillCauselist",
                            "state_code" to stateCode,
                            "court_code" to distCode
                        )
                    )
                    ECourtsHtmlParser.parseHighCourtOptionResponse(body, includeHeaders = true)
                }
                if (list.any { !it.isHeader }) {
                    recordHttpDiagnostics(tier, "fillCauseList -> OK (${list.count { !it.isHeader }} courts)")
                    return@runCancellableCatching list
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "HTTP fallback fetchCauseListCourts failed: ${e.message}")
                if (primaryErr == null) primaryErr = e
            }

            throw primaryErr ?: IOException("Could not load court/judge names from official eCourts server. Tap Retry Sync.")
        }
    }

    private suspend fun hydrateDistrictCauseListCascade(
        bridge: ECourtsWebViewBridge,
        stateCode: String,
        distCode: String,
        complexRawCode: String,
        forceReset: Boolean
    ): String {
        val causeRoute = ECourtsPortalRoute.DISTRICT_CAUSE_LIST
        if (forceReset) {
            dcSession.lastCauseListCascadeKey = ""
            val resetMeta = bridge.resetSession(CourtTier.DISTRICT_COURT, routeOverride = causeRoute)
            absorbBridgeMeta(CourtTier.DISTRICT_COURT, resetMeta, "Session reset -> replaying Cause List cascade")
        } else {
            val alignMeta = bridge.ensureRoute(causeRoute, forceReload = false)
            absorbBridgeMeta(CourtTier.DISTRICT_COURT, alignMeta, "Hydrating Cause List cascade")
        }
        val distPayload = bridge.fetchDistricts(CourtTier.DISTRICT_COURT, stateCode, routeOverride = causeRoute)
        absorbBridgeMeta(CourtTier.DISTRICT_COURT, distPayload.meta, "Cascade fillDistrict -> OK (${distPayload.options.size})")
        val compPayload = bridge.fetchComplexes(CourtTier.DISTRICT_COURT, stateCode, distCode, routeOverride = causeRoute)
        absorbBridgeMeta(CourtTier.DISTRICT_COURT, compPayload.meta, "Cascade fillcomplex -> OK (${compPayload.options.size})")
        if (compPayload.options.isNotEmpty()) {
            dcSession.lastCauseListCascadeKey = "$stateCode|$distCode"
        }
        return resolveRefreshedComplexCode(complexRawCode, compPayload.options)
    }

    private suspend fun hydrateDistrictCaseStatusCascade(
        bridge: ECourtsWebViewBridge,
        stateCode: String,
        distCode: String,
        complexRawCode: String,
        forceReset: Boolean
    ): String {
        val csRoute = ECourtsPortalRoute.DISTRICT_CASE_STATUS
        if (forceReset) {
            dcSession.lastCaseStatusCascadeKey = ""
            val resetMeta = bridge.resetSession(CourtTier.DISTRICT_COURT, routeOverride = csRoute)
            absorbBridgeMeta(CourtTier.DISTRICT_COURT, resetMeta, "Session reset -> replaying Case Status cascade")
        } else {
            val alignMeta = bridge.ensureRoute(csRoute, forceReload = false)
            absorbBridgeMeta(CourtTier.DISTRICT_COURT, alignMeta, "Hydrating Case Status cascade")
        }
        val distPayload = bridge.fetchDistricts(CourtTier.DISTRICT_COURT, stateCode, routeOverride = csRoute)
        absorbBridgeMeta(CourtTier.DISTRICT_COURT, distPayload.meta, "Case Status fillDistrict -> OK (${distPayload.options.size})")
        val compPayload = bridge.fetchComplexes(CourtTier.DISTRICT_COURT, stateCode, distCode, routeOverride = csRoute)
        absorbBridgeMeta(CourtTier.DISTRICT_COURT, compPayload.meta, "Case Status fillcomplex -> OK (${compPayload.options.size})")
        if (compPayload.options.isNotEmpty()) {
            dcSession.lastCaseStatusCascadeKey = "$stateCode|$distCode"
        }
        return resolveRefreshedComplexCode(complexRawCode, compPayload.options)
    }

    private suspend fun fetchDistrictCaseStatusDropdownViaHttpFallback(
        endpoint: String,
        stateCode: String,
        distCode: String,
        complexRawCode: String,
        extraParams: Map<String, String>,
        jsonKeys: Array<String>,
        absorbWebViewSession: Boolean
    ): List<ECourtsOption> {
        val (complexCode, _) = parseComplexRawCode(complexRawCode)
        bootstrapSessionHttp(CourtTier.DISTRICT_COURT, force = true, absorbWebViewSession = absorbWebViewSession)
        runCatching {
            postDistrictAjaxHttp(
                endpoint = "?p=casestatus/fillDistrict",
                params = mapOf("state_code" to stateCode),
                allowRetryOnSessionError = false
            )
        }
        val refreshedComplexRaw = runCatching {
            val compBody = postDistrictAjaxHttp(
                endpoint = "?p=casestatus/fillcomplex",
                params = mapOf("state_code" to stateCode, "dist_code" to distCode),
                allowRetryOnSessionError = false
            )
            val compHtml = extractDropdownHtmlOrThrow(compBody, "complex_list", "data_list", "con", "html")
            val compOpts = ECourtsHtmlParser.parseSelectOptions(compHtml, includeHeaders = false)
            resolveRefreshedComplexCode(complexRawCode, compOpts)
        }.getOrDefault(complexRawCode)

        val (httpComplexCode, _) = parseComplexRawCode(refreshedComplexRaw)
        val estCandidates = buildCauseListEstCodeCandidates(refreshedComplexRaw)
        var parsed: List<ECourtsOption> = emptyList()
        var lastHttpErr: Exception? = null
        for (estCandidate in estCandidates) {
            try {
                val params = linkedMapOf(
                    "state_code" to stateCode,
                    "dist_code" to distCode,
                    "court_complex_code" to httpComplexCode.ifBlank { complexCode },
                    "est_code" to estCandidate
                ).apply { putAll(extraParams) }
                val body = postDistrictAjaxHttp(
                    endpoint = endpoint,
                    params = params,
                    allowRetryOnSessionError = false
                )
                val html = extractDropdownHtmlOrThrow(body, *jsonKeys)
                val opts = ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = false)
                if (opts.isNotEmpty()) {
                    parsed = opts
                    break
                }
            } catch (ex: Exception) {
                if (ex is CancellationException) throw ex
                lastHttpErr = ex
                if (isRecoverableDropdownSessionError(ex.message)) break
            }
        }
        if (parsed.isEmpty() && lastHttpErr != null) throw lastHttpErr
        return parsed
    }

    suspend fun fetchCaseTypes(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        complexRawCode: String
    ): Result<List<ECourtsOption>> = withContext(Dispatchers.IO) {
        runCancellableCatching {
            if (tier == CourtTier.SUPREME_COURT) {
                val types = SupremeCourtLiveClient.fetchCaseTypes()
                _sessionDiagnostics.update { prev ->
                    prev.copy(
                        tierLabel = tier.label,
                        activeRoute = ECourtsPortalRoute.SUPREME_COURT_MAIN.label,
                        transportMode = "Direct Official SCI HTTPS",
                        tokenStatus = "Synced (sci.gov.in)",
                        lastRequestSummary = "SCI Case Types -> OK (${types.size})"
                    )
                }
                return@runCancellableCatching types
            }
            var primaryErr: Throwable? = null
            val bridge = webViewBridge
            if (bridge != null) {
                try {
                    val expectedCascadeKey = "$stateCode|$distCode"
                    var effectiveComplexCode = complexRawCode
                    if (tier == CourtTier.DISTRICT_COURT &&
                        (bridge.currentRoute() != ECourtsPortalRoute.DISTRICT_CASE_STATUS ||
                            dcSession.lastCaseStatusCascadeKey != expectedCascadeKey)
                    ) {
                        effectiveComplexCode = hydrateDistrictCaseStatusCascade(
                            bridge = bridge,
                            stateCode = stateCode,
                            distCode = distCode,
                            complexRawCode = complexRawCode,
                            forceReset = false
                        )
                    }
                    val payload = try {
                        bridge.fetchCaseStatusDropdownViaDom(
                            tier = tier,
                            dropdownType = ECourtsWebViewBridge.CaseStatusDropdownType.CASE_TYPE,
                            stateCode = stateCode,
                            distCode = distCode,
                            complexRawCode = effectiveComplexCode
                        )
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        if (tier == CourtTier.DISTRICT_COURT && isRecoverableDropdownSessionError(e.message) && !isTimeoutError(e)) {
                            val refreshed = hydrateDistrictCaseStatusCascade(bridge, stateCode, distCode, complexRawCode, forceReset = true)
                            bridge.fetchCaseStatusDropdownViaDom(
                                tier = tier,
                                dropdownType = ECourtsWebViewBridge.CaseStatusDropdownType.CASE_TYPE,
                                stateCode = stateCode,
                                distCode = distCode,
                                complexRawCode = refreshed
                            )
                        } else {
                            throw e
                        }
                    }
                    absorbBridgeMeta(tier, payload.meta, "fillCaseType -> OK (${payload.options.size})")
                    if (payload.options.isNotEmpty()) return@runCancellableCatching payload.options
                    primaryErr = IOException("Official eCourts returned 0 case types for this complex.")
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    primaryErr = e
                    recordDiagnosticError(tier, "fillCaseType -> ${e.message}")
                    Log.w(TAG, "Primary WebView fetchCaseTypes failed: ${e.message}")
                }
            }

            try {
                val list = if (tier == CourtTier.DISTRICT_COURT) {
                    fetchDistrictCaseStatusDropdownViaHttpFallback(
                        endpoint = "?p=casestatus/fillCaseType",
                        stateCode = stateCode,
                        distCode = distCode,
                        complexRawCode = complexRawCode,
                        extraParams = mapOf("search_type" to "c_no"),
                        jsonKeys = arrayOf("casetype_list", "case_type_list", "data_list", "con", "html"),
                        absorbWebViewSession = (bridge == null)
                    )
                } else {
                    ensureBootstrappedHttp(tier)
                    val body = postHighCourtAjaxHttp(
                        params = mapOf(
                            "action_code" to "fillCaseType",
                            "state_code" to stateCode,
                            "court_code" to distCode
                        )
                    )
                    ECourtsHtmlParser.parseHighCourtOptionResponse(body, includeHeaders = false)
                }
                if (list.isNotEmpty()) {
                    recordHttpDiagnostics(tier, "fillCaseType -> OK (${list.size})")
                    return@runCancellableCatching list
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "HTTP fallback fetchCaseTypes failed: ${e.message}")
                if (primaryErr == null) primaryErr = e
            }
            throw primaryErr ?: IOException("Could not load case types from official eCourts server. Tap Retry Sync.")
        }
    }

    suspend fun fetchPoliceStations(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        complexRawCode: String
    ): Result<List<ECourtsOption>> = withContext(Dispatchers.IO) {
        runCancellableCatching {
            if (tier == CourtTier.HIGH_COURT || tier == CourtTier.SUPREME_COURT) return@runCancellableCatching emptyList()
            var primaryErr: Throwable? = null
            val bridge = webViewBridge
            if (bridge != null) {
                try {
                    val expectedCascadeKey = "$stateCode|$distCode"
                    var effectiveComplexCode = complexRawCode
                    if (bridge.currentRoute() != ECourtsPortalRoute.DISTRICT_CASE_STATUS ||
                        dcSession.lastCaseStatusCascadeKey != expectedCascadeKey
                    ) {
                        effectiveComplexCode = hydrateDistrictCaseStatusCascade(
                            bridge = bridge,
                            stateCode = stateCode,
                            distCode = distCode,
                            complexRawCode = complexRawCode,
                            forceReset = false
                        )
                    }
                    val payload = try {
                        bridge.fetchCaseStatusDropdownViaDom(
                            tier = tier,
                            dropdownType = ECourtsWebViewBridge.CaseStatusDropdownType.POLICE_STATION,
                            stateCode = stateCode,
                            distCode = distCode,
                            complexRawCode = effectiveComplexCode
                        )
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        if (isRecoverableDropdownSessionError(e.message) && !isTimeoutError(e)) {
                            val refreshed = hydrateDistrictCaseStatusCascade(bridge, stateCode, distCode, complexRawCode, forceReset = true)
                            bridge.fetchCaseStatusDropdownViaDom(
                                tier = tier,
                                dropdownType = ECourtsWebViewBridge.CaseStatusDropdownType.POLICE_STATION,
                                stateCode = stateCode,
                                distCode = distCode,
                                complexRawCode = refreshed
                            )
                        } else {
                            throw e
                        }
                    }
                    absorbBridgeMeta(tier, payload.meta, "fillPoliceStation -> OK (${payload.options.size})")
                    if (payload.options.isNotEmpty()) return@runCancellableCatching payload.options
                    primaryErr = IOException("Official eCourts returned 0 police stations for this complex.")
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    primaryErr = e
                    recordDiagnosticError(tier, "fillPoliceStation -> ${e.message}")
                    Log.w(TAG, "Primary WebView fetchPoliceStations failed: ${e.message}")
                }
            }

            try {
                val list = fetchDistrictCaseStatusDropdownViaHttpFallback(
                    endpoint = "?p=casestatus/fillPoliceStation",
                    stateCode = stateCode,
                    distCode = distCode,
                    complexRawCode = complexRawCode,
                    extraParams = emptyMap(),
                    jsonKeys = arrayOf("police_st_list", "police_station_list", "data_list", "con", "html"),
                    absorbWebViewSession = (bridge == null)
                )
                if (list.isNotEmpty()) {
                    recordHttpDiagnostics(tier, "fillPoliceStation -> OK (${list.size})")
                    return@runCancellableCatching list
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "HTTP fallback fetchPoliceStations failed: ${e.message}")
                if (primaryErr == null) primaryErr = e
            }
            throw primaryErr ?: IOException("Could not load police stations from official eCourts server. Tap Retry Sync.")
        }
    }

    suspend fun fetchActs(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        complexRawCode: String,
        searchText: String = ""
    ): Result<List<ECourtsOption>> = withContext(Dispatchers.IO) {
        runCancellableCatching {
            if (tier == CourtTier.HIGH_COURT || tier == CourtTier.SUPREME_COURT) return@runCancellableCatching emptyList()
            var primaryErr: Throwable? = null
            val bridge = webViewBridge
            if (bridge != null) {
                try {
                    val expectedCascadeKey = "$stateCode|$distCode"
                    var effectiveComplexCode = complexRawCode
                    if (bridge.currentRoute() != ECourtsPortalRoute.DISTRICT_CASE_STATUS ||
                        dcSession.lastCaseStatusCascadeKey != expectedCascadeKey
                    ) {
                        effectiveComplexCode = hydrateDistrictCaseStatusCascade(
                            bridge = bridge,
                            stateCode = stateCode,
                            distCode = distCode,
                            complexRawCode = complexRawCode,
                            forceReset = false
                        )
                    }
                    val payload = try {
                        bridge.fetchCaseStatusDropdownViaDom(
                            tier = tier,
                            dropdownType = ECourtsWebViewBridge.CaseStatusDropdownType.ACT,
                            stateCode = stateCode,
                            distCode = distCode,
                            complexRawCode = effectiveComplexCode,
                            searchActText = searchText
                        )
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        if (isRecoverableDropdownSessionError(e.message) && !isTimeoutError(e)) {
                            val refreshed = hydrateDistrictCaseStatusCascade(bridge, stateCode, distCode, complexRawCode, forceReset = true)
                            bridge.fetchCaseStatusDropdownViaDom(
                                tier = tier,
                                dropdownType = ECourtsWebViewBridge.CaseStatusDropdownType.ACT,
                                stateCode = stateCode,
                                distCode = distCode,
                                complexRawCode = refreshed,
                                searchActText = searchText
                            )
                        } else {
                            throw e
                        }
                    }
                    absorbBridgeMeta(tier, payload.meta, "fillActType -> OK (${payload.options.size})")
                    if (payload.options.isNotEmpty() || searchText.isNotBlank()) return@runCancellableCatching payload.options
                    primaryErr = IOException("Official eCourts returned 0 acts for this complex.")
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    primaryErr = e
                    recordDiagnosticError(tier, "fillActType -> ${e.message}")
                    Log.w(TAG, "Primary WebView fetchActs failed: ${e.message}")
                }
            }

            try {
                val list = fetchDistrictCaseStatusDropdownViaHttpFallback(
                    endpoint = "?p=casestatus/fillActType",
                    stateCode = stateCode,
                    distCode = distCode,
                    complexRawCode = complexRawCode,
                    extraParams = mapOf("search_act" to searchText),
                    jsonKeys = arrayOf("act_list", "data_list", "con", "html"),
                    absorbWebViewSession = (bridge == null)
                )
                if (list.isNotEmpty() || searchText.isNotBlank()) {
                    recordHttpDiagnostics(tier, "fillActType -> OK (${list.size})")
                    return@runCancellableCatching list
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "HTTP fallback fetchActs failed: ${e.message}")
                if (primaryErr == null) primaryErr = e
            }
            if (searchText.isNotBlank() && primaryErr == null) return@runCancellableCatching emptyList()
            throw primaryErr ?: IOException("Could not load acts from official eCourts server. Tap Retry Sync.")
        }
    }

    suspend fun fetchCaptchaBitmap(
        tier: CourtTier,
        preferredRoute: ECourtsPortalRoute? = null,
        searchMode: CaseSearchMode? = null
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCancellableCatching {
            if (tier == CourtTier.SUPREME_COURT) {
                val pagePath = if (preferredRoute == ECourtsPortalRoute.SUPREME_COURT_CAUSE_LIST) {
                    SupremeCourtLiveClient.PATH_CAUSE_LIST
                } else {
                    SupremeCourtLiveClient.pagePathForSearchMode(searchMode)
                }
                val bytes = SupremeCourtLiveClient.fetchCaptchaBytes(pagePath)
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    ?: throw IOException("Could not decode Supreme Court CAPTCHA image. Please tap Refresh.")
                scSession.lastCaptchaFromWebView = false
                scSession.lastCaptchaRoute = preferredRoute ?: ECourtsPortalRoute.SUPREME_COURT_MAIN
                _sessionDiagnostics.update { prev ->
                    prev.copy(
                        tierLabel = tier.label,
                        activeRoute = (preferredRoute ?: ECourtsPortalRoute.SUPREME_COURT_MAIN).label,
                        transportMode = "Direct Official SCI HTTPS",
                        tokenStatus = "Synced (sci.gov.in)",
                        captchaBinding = "Bound to sci.gov.in$pagePath",
                        lastRequestSummary = "SCI CAPTCHA -> OK ($pagePath)"
                    )
                }
                return@runCancellableCatching bitmap
            }
            val session = sessionFor(tier)
            var primaryErr: Throwable? = null

            val bridge = webViewBridge
            if (bridge != null) {
                for (attempt in 0..1) {
                    try {
                        if (attempt == 1) {
                            Log.w(TAG, "Retrying WebView CAPTCHA after resetting session on ${preferredRoute?.label ?: tier.label}")
                            val resetMeta = bridge.resetSession(tier, routeOverride = preferredRoute)
                            absorbBridgeMeta(tier, resetMeta, "CAPTCHA -> session refreshed")
                        }
                        var payload = bridge.fetchCaptchaBytes(tier, preferredRoute = preferredRoute)
                        var bitmap = BitmapFactory.decodeByteArray(payload.bytes, 0, payload.bytes.size)
                        if (bitmap != null) {
                            // Prioritize very easy-to-read CAPTCHAs (minimal slashes crossing letters).
                            // IMPORTANT: eCourts PHP Securimage overwrites $_SESSION on each fetch, so we
                            // stop immediately once an easy CAPTCHA arrives and ALWAYS return the latest
                            // fetched valid bitmap so it 100% matches the live server session!
                            var quality = CaptchaClarityProcessor.assessBitmap(bitmap)
                            var easyRetries = 0
                            while ((!quality.isEasyToRead || quality.isCorruptedOrBlank || quality.isSevereClutter) && easyRetries < 2) {
                                easyRetries++
                                Log.i(
                                    TAG,
                                    "CAPTCHA readability ${quality.readabilityScore}/100 (${quality.clarityBadge}); fetching easier CAPTCHA (try ${easyRetries + 1}/3)"
                                )
                                val retryPayload = runCancellableCatching {
                                    bridge.fetchCaptchaBytes(tier, preferredRoute = preferredRoute)
                                }.getOrNull() ?: break
                                val retryBmp = BitmapFactory.decodeByteArray(retryPayload.bytes, 0, retryPayload.bytes.size)
                                    ?: break
                                val retryQuality = CaptchaClarityProcessor.assessBitmap(retryBmp)
                                if (!retryQuality.isCorruptedOrBlank) {
                                    payload = retryPayload
                                    bitmap = retryBmp
                                    quality = retryQuality
                                }
                            }
                            session.lastCaptchaFromWebView = true
                            session.lastCaptchaRoute = payload.meta.activeRoute
                            absorbBridgeMeta(
                                tier = tier,
                                meta = payload.meta,
                                requestSummary = "CAPTCHA -> OK (WebView, clarity ${quality.readabilityScore}%)",
                                captchaBindingOverride = "Bound to ${payload.meta.activeRoute?.label ?: "Browser"}"
                            )
                            return@runCancellableCatching bitmap
                        }
                        primaryErr = IOException("Could not decode CAPTCHA bitmap from browser session.")
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        primaryErr = e
                        recordDiagnosticError(tier, "CAPTCHA (WebView attempt ${attempt + 1}) -> ${e.message}")
                        Log.w(TAG, "WebView CAPTCHA fetch attempt ${attempt + 1} failed: ${e.message}")
                        if (isTimeoutError(e)) break
                    }
                }
            }

            try {
                ensureBootstrappedHttp(tier)
                val ts = System.currentTimeMillis()
                val candidateUrls = if (tier == CourtTier.DISTRICT_COURT) {
                    listOf(
                        "${DC_BASE}vendor/securimage/securimage_show.php?$ts",
                        "${DC_BASE}securimage/securimage_show.php?$ts"
                    )
                } else {
                    listOf(
                        "${HC_BASE}securimage/securimage_show.php?$ts",
                        "${HC_BASE}vendor/securimage/securimage_show.php?$ts"
                    )
                }

                session.mutex.withLock {
                    absorbWebViewCookies(session)
                    var lastError: Throwable? = primaryErr
                    for (url in candidateUrls) {
                        try {
                            val bytes = executeGetBytes(session, url, isHtmlPage = false)
                            var bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bitmap != null) {
                                var quality = CaptchaClarityProcessor.assessBitmap(bitmap)
                                var easyRetries = 0
                                while ((!quality.isEasyToRead || quality.isCorruptedOrBlank || quality.isSevereClutter) && easyRetries < 2) {
                                    easyRetries++
                                    val retryUrl = url.substringBefore("?") + "?${System.currentTimeMillis() + easyRetries * 17L}"
                                    val retryBmp = runCancellableCatching {
                                        val retryBytes = executeGetBytes(session, retryUrl, isHtmlPage = false)
                                        BitmapFactory.decodeByteArray(retryBytes, 0, retryBytes.size)
                                    }.getOrNull() ?: break
                                    val retryQuality = CaptchaClarityProcessor.assessBitmap(retryBmp)
                                    if (!retryQuality.isCorruptedOrBlank) {
                                        bitmap = retryBmp
                                        quality = retryQuality
                                    }
                                }
                                session.lastCaptchaFromWebView = false
                                session.lastCaptchaRoute = null
                                recordHttpDiagnostics(
                                    tier = tier,
                                    summary = "CAPTCHA -> OK (HTTP Fallback, clarity ${quality.readabilityScore}%)",
                                    captchaBindingOverride = "Bound to Direct HTTP"
                                )
                                return@runCancellableCatching bitmap
                            }
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            lastError = e
                            Log.w(TAG, "HTTP CAPTCHA attempt failed for $url: ${e.message}")
                        }
                    }
                    throw lastError ?: IOException("Could not decode live CAPTCHA image from eCourts server.")
                }
            } catch (httpErr: Exception) {
                throw formatCaptchaFetchError(httpErr, primaryErr)
            }
        }
    }

    suspend fun submitCauseList(
        tier: CourtTier,
        state: String,
        stateCode: String,
        district: String,
        distCode: String,
        courtComplex: String,
        complexRawCode: String,
        courtLabel: String,
        courtCode: String,
        dateIso: String,
        listType: CauseListType,
        captchaCode: String
    ): Result<List<CauseListEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val session = sessionFor(tier)
            val cleanCaptcha = sanitizeCaptchaInput(captchaCode)
            val displayDate = IndianCourtDirectory.formatIsoToDisplayDate(dateIso)
            val cicri = if (listType == CauseListType.CRIMINAL) "cri" else "civ"

            if (tier == CourtTier.SUPREME_COURT) {
                val entries = SupremeCourtLiveClient.submitCauseList(
                    courtCodeRaw = courtCode,
                    courtLabel = courtLabel,
                    dateIso = dateIso,
                    listType = listType,
                    captchaCode = cleanCaptcha
                )
                _sessionDiagnostics.update {
                    it.copy(
                        tierLabel = tier.label,
                        lastRequestSummary = "SCI Cause List -> OK (${entries.size} rows)"
                    )
                }
                return@runCatching entries
            }

            if (tier == CourtTier.DISTRICT_COURT) {
                val (complexCode, estCode) = parseComplexRawCode(complexRawCode)
                val bridge = webViewBridge
                val selPrevDays = computeCauseListSelPrevDays(dateIso, session.serverTodayIso)
                val raw = if (bridge != null && session.lastCaptchaFromWebView) {
                    validateCaptchaRouteBinding(session.lastCaptchaRoute, ECourtsPortalRoute.DISTRICT_CAUSE_LIST)
                    val res = bridge.submitDistrictCauseListNative(
                        stateCode = stateCode,
                        distCode = distCode,
                        complexRawCode = complexRawCode,
                        courtCode = courtCode,
                        courtLabel = courtLabel,
                        displayDate = displayDate,
                        cicri = cicri,
                        captchaCode = cleanCaptcha,
                        dateIso = dateIso,
                        selPrevDays = selPrevDays
                    )
                    val modeTag = if (res.viaNativeHandler) "Native" else "Fetch"
                    absorbBridgeMeta(tier, res.meta, "submitCauseList ($modeTag) -> received")
                    if (!res.alertMessage.isNullOrBlank()) {
                        val normalized = normalizePortalAlertError(res.alertMessage)
                        if (isOneMonthWindowMessage(normalized.message)) {
                            throw normalizeCauseListOneMonthError(
                                rawMsg = normalized.message.orEmpty(),
                                requestedDateIso = dateIso,
                                serverTodayIso = session.serverTodayIso
                            )
                        }
                        throw normalized
                    }
                    checkDistrictSubmissionSessionOrThrow(res.rawText, ECourtsPortalRoute.DISTRICT_CAUSE_LIST)
                    res.rawText
                } else {
                    ensureBootstrappedHttp(tier)
                    val freshSelPrevDays = computeCauseListSelPrevDays(dateIso, session.serverTodayIso)
                    postDistrictAjaxHttp(
                        endpoint = "?p=cause_list/submitCauseList",
                        params = mapOf(
                            "CL_court_no" to courtCode,
                            "causelist_date" to displayDate,
                            "cause_list_captcha_code" to cleanCaptcha,
                            "court_name_txt" to courtLabel,
                            "state_code" to stateCode,
                            "dist_code" to distCode,
                            "court_complex_code" to complexCode,
                            "est_code" to estCode,
                            "cicri" to cicri,
                            "selprevdays" to freshSelPrevDays
                        ),
                        allowRetryOnSessionError = false
                    )
                }

                val html = try {
                    unwrapAjaxResponseOrThrow(raw, "case_data", "data_list", "con", "html")
                } catch (e: IOException) {
                    if (isOneMonthWindowMessage(e.message)) {
                        throw normalizeCauseListOneMonthError(
                            rawMsg = e.message.orEmpty(),
                            requestedDateIso = dateIso,
                            serverTodayIso = session.serverTodayIso
                        )
                    }
                    throw e
                }
                val entries = ECourtsHtmlParser.parseCauseListHtml(
                    html = html,
                    tier = tier,
                    state = state,
                    stateCode = stateCode,
                    district = district,
                    distCode = distCode,
                    courtComplex = courtComplex,
                    complexCode = complexCode,
                    courtLabel = courtLabel,
                    dateIso = dateIso,
                    listType = listType
                )
                _sessionDiagnostics.update { it.copy(lastRequestSummary = "submitCauseList -> OK (${entries.size} rows)") }
                entries
            } else {
                if (webViewBridge != null && session.lastCaptchaFromWebView) {
                    validateCaptchaRouteBinding(session.lastCaptchaRoute, ECourtsPortalRoute.HIGH_COURT_MAIN)
                }
                val params = mapOf(
                    "action_code" to "showCauseList",
                    "state_code" to stateCode,
                    "court_code" to distCode,
                    "causelist_dt" to displayDate,
                    "court_no" to courtCode,
                    "flag" to cicri,
                    "captcha" to cleanCaptcha
                )
                val raw = submitHighCourtPayload(
                    params = params,
                    preferWebView = shouldUseWebViewForCaptchaSubmit(
                        lastCaptchaFromWebView = session.lastCaptchaFromWebView,
                        hasWebViewBridge = webViewBridge != null
                    ),
                    requireLiveSession = session.lastCaptchaFromWebView
                )
                val html = unwrapAjaxResponseOrThrow(raw, "case_data", "con", "data_list", "html")
                val entries = ECourtsHtmlParser.parseCauseListHtml(
                    html = html,
                    tier = tier,
                    state = state,
                    stateCode = stateCode,
                    district = district,
                    distCode = distCode,
                    courtComplex = courtComplex,
                    complexCode = distCode,
                    courtLabel = courtLabel,
                    dateIso = dateIso,
                    listType = listType
                )
                _sessionDiagnostics.update { it.copy(lastRequestSummary = "showCauseList -> OK (${entries.size} rows)") }
                entries
            }
        }
    }

    suspend fun submitCaseStatus(
        params: CaseStatusSearchParams,
        stateCode: String,
        distCode: String,
        complexRawCode: String,
        caseTypeCode: String,
        policeStationCode: String,
        actCode: String,
        captchaCode: String,
        useNativeCaseStatusForAi: Boolean = false
    ): Result<LiveCaseStatusOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val session = sessionFor(params.courtTier)
            val captcha = sanitizeCaptchaInput(captchaCode)
            val statusFlag = when (params.statusFilter) {
                CaseStatusFilter.PENDING -> "Pending"
                CaseStatusFilter.DISPOSED -> "Disposed"
                CaseStatusFilter.BOTH -> "Both"
            }

            if (params.courtTier == CourtTier.SUPREME_COURT) {
                val outcome = SupremeCourtLiveClient.submitCaseStatus(
                    params = params,
                    caseTypeCode = caseTypeCode,
                    captchaCode = captcha
                )
                val summary = if (outcome.directHistory != null) {
                    "SCI ${params.mode.name} -> OK (Full Case History)"
                } else {
                    "SCI ${params.mode.name} -> OK (${outcome.records.size} rows)"
                }
                _sessionDiagnostics.update {
                    it.copy(
                        tierLabel = CourtTier.SUPREME_COURT.label,
                        transportMode = "Direct Official SCI HTTPS",
                        lastRequestSummary = summary
                    )
                }
                return@runCatching outcome
            }

            if (params.courtTier == CourtTier.DISTRICT_COURT) {
                val bridge = webViewBridge
                if (params.mode == CaseSearchMode.CNR_NUMBER && bridge != null && session.lastCaptchaFromWebView) {
                    validateCaptchaRouteBinding(session.lastCaptchaRoute, ECourtsPortalRoute.DISTRICT_CNR_HOME)
                    val cnrClean = params.query.trim().uppercase()
                    val res = bridge.submitDistrictCnrNative(
                        cino = cnrClean,
                        captchaCode = captcha
                    )
                    val modeTag = if (res.viaNativeHandler) "Native" else "Fetch"
                    absorbBridgeMeta(CourtTier.DISTRICT_COURT, res.meta, "searchByCNR ($modeTag) -> received")
                    if (!res.alertMessage.isNullOrBlank()) {
                        throw normalizePortalAlertError(res.alertMessage)
                    }
                    checkDistrictSubmissionSessionOrThrow(res.rawText, ECourtsPortalRoute.DISTRICT_CNR_HOME)
                    val html = unwrapAjaxResponseOrThrow(
                        res.rawText,
                        "casetype_list",
                        "case_data",
                        "cnr_data",
                        "data_list",
                        "res_data",
                        "con",
                        "html",
                        "data"
                    )
                    val fullHistory = ECourtsHtmlParser.parseFullCaseHistoryHtml(
                        html = html,
                        tier = params.courtTier,
                        state = params.state,
                        district = params.district,
                        courtComplex = params.courtComplex,
                        fallbackCaseNumber = cnrClean,
                        fallbackCnr = cnrClean
                    )
                    if (!ECourtsHtmlParser.hasMeaningfulCaseHistory(html, fullHistory, cnrClean)) {
                        val visibleSnippet = ECourtsHtmlParser.unescapeInline(html).take(180).trim()
                        throw IOException(
                            if (visibleSnippet.isNotBlank() && !visibleSnippet.contains("captcha", ignoreCase = true)) {
                                visibleSnippet
                            } else {
                                "Official eCourts did not return case details for CNR $cnrClean. Please check the CNR number, enter the refreshed CAPTCHA, and try again."
                            }
                        )
                    }
                    _sessionDiagnostics.update { it.copy(lastRequestSummary = "searchByCNR -> OK") }
                    return@runCatching LiveCaseStatusOutcome(directHistory = fullHistory)
                }

                val cleanedQueryForNumeric = if (params.mode in setOf(
                        CaseSearchMode.CASE_NUMBER,
                        CaseSearchMode.FILING_NUMBER,
                        CaseSearchMode.FIR_NUMBER,
                        CaseSearchMode.PRE_TRIAL_APPLICATION
                    )
                ) {
                    val rawQ = params.query.trim()
                    val slashMatch = Regex("(\\d+)\\s*/\\s*(\\d{4})").find(rawQ)
                    slashMatch?.groupValues?.getOrNull(1)
                        ?: Regex("\\b(\\d{1,7})\\b").find(rawQ)?.groupValues?.getOrNull(1)?.takeIf { rawQ.any { ch -> ch.isLetter() || ch == '/' } }
                        ?: rawQ
                } else {
                    params.query.trim()
                }
                val sanitizedParams = if (cleanedQueryForNumeric != params.query.trim()) {
                    params.copy(query = cleanedQueryForNumeric)
                } else {
                    params
                }

                val (complexCode, estCode) = parseComplexRawCode(complexRawCode)
                val common = linkedMapOf(
                    "state_code" to stateCode,
                    "dist_code" to distCode,
                    "court_complex_code" to complexCode,
                    "est_code" to estCode
                )

                val (endpoint, payload) = when (sanitizedParams.mode) {
                    CaseSearchMode.CNR_NUMBER -> "?p=cnr_status/searchByCNR" to linkedMapOf(
                        "cino" to sanitizedParams.query.trim().uppercase(),
                        "fcaptcha_code" to captcha
                    )

                    CaseSearchMode.CASE_NUMBER -> "?p=casestatus/submitCaseNo" to (common + mapOf(
                        "case_type" to caseTypeCode,
                        "search_case_no" to sanitizedParams.query.trim(),
                        "rgyear" to sanitizedParams.year.trim(),
                        "case_captcha_code" to captcha,
                        "fcaptcha_code" to captcha
                    ))

                    CaseSearchMode.PARTY_NAME -> "?p=casestatus/submitPartyName" to (common + mapOf(
                        "petres_name" to sanitizedParams.query.trim(),
                        "rgyearP" to sanitizedParams.year.trim(),
                        "f" to statusFlag,
                        "radP" to statusFlag,
                        "fcaptcha_code" to captcha
                    ))

                    CaseSearchMode.FILING_NUMBER -> "?p=casestatus/submitFilingNo" to (common + mapOf(
                        "filing_no" to sanitizedParams.query.trim(),
                        "filyear" to sanitizedParams.year.trim(),
                        "file_captcha_code" to captcha,
                        "fcaptcha_code" to captcha
                    ))

                    CaseSearchMode.FIR_NUMBER -> "?p=casestatus/submitFirNo" to (common + mapOf(
                        "police_st_code" to policeStationCode,
                        "fir_no" to sanitizedParams.query.trim(),
                        "firyear" to sanitizedParams.year.trim(),
                        "rgyear" to sanitizedParams.year.trim(),
                        "f" to statusFlag,
                        "radFir" to statusFlag,
                        "fir_captcha_code" to captcha,
                        "fcaptcha_code" to captcha
                    ))

                    CaseSearchMode.ADVOCATE -> {
                        val advMode = when (sanitizedParams.advocateSearchBy) {
                            AdvocateSearchBy.ADVOCATE_NAME -> "1"
                            AdvocateSearchBy.BAR_CODE -> "2"
                            AdvocateSearchBy.DATE_CASE_LIST -> "3"
                        }
                        "?p=casestatus/submitAdvName" to (common + mapOf(
                            "radAdvt" to advMode,
                            "advocate_name" to if (sanitizedParams.advocateSearchBy == AdvocateSearchBy.ADVOCATE_NAME) sanitizedParams.query.trim() else "",
                            "adv_bar_code" to if (sanitizedParams.advocateSearchBy == AdvocateSearchBy.BAR_CODE) sanitizedParams.query.trim() else "",
                            "adv_date" to if (sanitizedParams.advocateSearchBy == AdvocateSearchBy.DATE_CASE_LIST) sanitizedParams.advocateDateIso.trim() else "",
                            "f" to statusFlag,
                            "adv_captcha_code" to captcha,
                            "fcaptcha_code" to captcha
                        ))
                    }

                    CaseSearchMode.ACT -> "?p=casestatus/submitAct" to (common + mapOf(
                        "actcode" to actCode,
                        "under_sec" to sanitizedParams.underSection.trim(),
                        "f" to statusFlag,
                        "act_captcha_code" to captcha,
                        "fcaptcha_code" to captcha
                    ))

                    CaseSearchMode.CASE_TYPE -> "?p=casestatus/submitCaseType" to (common + mapOf(
                        "case_type" to caseTypeCode,
                        "case_type_2" to caseTypeCode,
                        "search_year" to sanitizedParams.year.trim(),
                        "f" to statusFlag,
                        "ct_captcha_code" to captcha,
                        "fcaptcha_code" to captcha
                    ))

                    CaseSearchMode.CAVEAT -> {
                        val cavFlag = when (sanitizedParams.caveatSearchType) {
                            CaveatSearchType.ANYWHERE -> "anywhere"
                            CaveatSearchType.STARTING_WITH -> "start"
                            CaveatSearchType.SUBORDINATE_COURT -> "subcourt"
                            CaveatSearchType.CAVEAT_NUMBER -> "cavno"
                        }
                        "?p=casestatus/submitCaveat" to (common + mapOf(
                            "caveat_search_type" to cavFlag,
                            "caveator_name" to sanitizedParams.query.trim(),
                            "caveatee_name" to sanitizedParams.caveatee.trim(),
                            "cav_captcha_code" to captcha,
                            "fcaptcha_code" to captcha
                        ))
                    }

                    CaseSearchMode.PRE_TRIAL_APPLICATION -> {
                        val ptCode = when (sanitizedParams.preTrialType) {
                            PreTrialType.REMAND -> "R"
                            PreTrialType.BAIL -> "B"
                            PreTrialType.APPLICATION -> "A"
                        }
                        "?p=casestatus/submitPreTrial" to (common + mapOf(
                            "police_st_code" to policeStationCode,
                            "fir_type" to sanitizedParams.firType.label,
                            "fir_no" to sanitizedParams.query.trim(),
                            "firyear" to sanitizedParams.year.trim(),
                            "pre_trial_type" to ptCode,
                            "pt_captcha_code" to captcha,
                            "fcaptcha_code" to captcha
                        ))
                    }
                }

                val targetRoute = if (sanitizedParams.mode == CaseSearchMode.CNR_NUMBER) {
                    ECourtsPortalRoute.DISTRICT_CNR_HOME
                } else {
                    ECourtsPortalRoute.DISTRICT_CASE_STATUS
                }
                if (bridge != null && session.lastCaptchaFromWebView) {
                    validateCaptchaRouteBinding(session.lastCaptchaRoute, targetRoute)
                }
                val raw = if (useNativeCaseStatusForAi &&
                    sanitizedParams.mode != CaseSearchMode.CNR_NUMBER &&
                    bridge != null &&
                    session.lastCaptchaFromWebView
                ) {
                    val nativeSpec = buildDistrictCaseStatusNativeSpec(
                        params = sanitizedParams,
                        caseTypeCode = caseTypeCode,
                        policeStationCode = policeStationCode,
                        actCode = actCode,
                        statusFlag = statusFlag,
                        captcha = captcha
                    )
                    val res = bridge.submitDistrictCaseStatusNative(
                        stateCode = stateCode,
                        distCode = distCode,
                        complexRawCode = complexRawCode,
                        endpoint = endpoint,
                        fallbackParams = payload,
                        tabMenuIds = nativeSpec.tabMenuIds,
                        targetTabLabel = nativeSpec.tabLabel,
                        domFieldValues = nativeSpec.domFieldValues,
                        radioSelectors = nativeSpec.radioSelectors,
                        nativeFnNames = nativeSpec.nativeFnNames,
                        submitButtonSelectors = nativeSpec.submitButtonSelectors,
                        responseMatchSubstr = nativeSpec.responseMatchSubstr,
                        captchaCode = captcha,
                        primaryQuery = sanitizedParams.query.trim(),
                        yearValue = sanitizedParams.year.trim(),
                        statusFlag = statusFlag
                    )
                    val modeTag = if (res.viaNativeHandler) "Native" else "Fetch"
                    absorbBridgeMeta(CourtTier.DISTRICT_COURT, res.meta, "${sanitizedParams.mode.name} ($modeTag) -> received")
                    if (!res.alertMessage.isNullOrBlank()) {
                        throw normalizePortalAlertError(res.alertMessage)
                    }
                    checkDistrictSubmissionSessionOrThrow(res.rawText, targetRoute)
                    res.rawText
                } else {
                    submitDistrictPayload(
                        endpoint = endpoint,
                        params = payload,
                        preferWebView = shouldUseWebViewForCaptchaSubmit(
                            lastCaptchaFromWebView = session.lastCaptchaFromWebView,
                            hasWebViewBridge = webViewBridge != null
                        ),
                        route = targetRoute,
                        requireLiveSession = session.lastCaptchaFromWebView
                    )
                }
                val html = unwrapAjaxResponseOrThrow(
                    raw,
                    "party_data",
                    "casetype_list",
                    "case_data",
                    "fir_data",
                    "filing_data",
                    "adv_data",
                    "act_data",
                    "caveat_data",
                    "cnr_data",
                    "data_list",
                    "res_data",
                    "disp_data",
                    "case_status",
                    "con",
                    "html",
                    "data"
                )

                if (sanitizedParams.mode == CaseSearchMode.CNR_NUMBER ||
                    (html.contains("Case Details", true) && html.contains("CNR Number", true) && !html.contains("viewHistory(", true))
                ) {
                    val fallbackKey = sanitizedParams.query.trim()
                    val fullHistory = ECourtsHtmlParser.parseFullCaseHistoryHtml(
                        html = html,
                        tier = sanitizedParams.courtTier,
                        state = sanitizedParams.state,
                        district = sanitizedParams.district,
                        courtComplex = sanitizedParams.courtComplex,
                        fallbackCaseNumber = fallbackKey,
                        fallbackCnr = fallbackKey.uppercase()
                    )
                    if (!ECourtsHtmlParser.hasMeaningfulCaseHistory(html, fullHistory, fallbackKey)) {
                        val visibleSnippet = ECourtsHtmlParser.unescapeInline(html).take(180).trim()
                        throw IOException(
                            if (visibleSnippet.isNotBlank() && !visibleSnippet.contains("captcha", ignoreCase = true)) {
                                visibleSnippet
                            } else {
                                "Official eCourts did not return case details for this query. Please check the inputs, enter the refreshed CAPTCHA, and try again."
                            }
                        )
                    }
                    _sessionDiagnostics.update { it.copy(lastRequestSummary = "${sanitizedParams.mode.name} -> OK (History)") }
                    return@runCatching LiveCaseStatusOutcome(directHistory = fullHistory)
                }

                val records = ECourtsHtmlParser.parseCaseStatusTableHtml(
                    html = html,
                    tier = sanitizedParams.courtTier,
                    state = params.state,
                    stateCode = stateCode,
                    district = params.district,
                    distCode = distCode,
                    courtComplex = params.courtComplex,
                    complexCode = complexCode
                )
                _sessionDiagnostics.update { it.copy(lastRequestSummary = "${params.mode.name} -> OK (${records.size} rows)") }
                LiveCaseStatusOutcome(records = records)
            } else {
                val hcParams = if (params.mode == CaseSearchMode.CNR_NUMBER) {
                    mapOf(
                        "action_code" to "searchByCNR",
                        "cino" to params.query.trim().uppercase(),
                        "captcha" to captcha
                    )
                } else {
                    mapOf(
                        "action_code" to "showRecords",
                        "state_code" to stateCode,
                        "court_code" to distCode,
                        "case_type" to caseTypeCode,
                        "case_no" to params.query.trim(),
                        "rgyear" to params.year.trim(),
                        "petres_name" to params.query.trim(),
                        "f" to statusFlag,
                        "captcha" to captcha
                    )
                }
                if (webViewBridge != null && session.lastCaptchaFromWebView) {
                    validateCaptchaRouteBinding(session.lastCaptchaRoute, ECourtsPortalRoute.HIGH_COURT_MAIN)
                }
                val raw = submitHighCourtPayload(
                    params = hcParams,
                    preferWebView = shouldUseWebViewForCaptchaSubmit(
                        lastCaptchaFromWebView = session.lastCaptchaFromWebView,
                        hasWebViewBridge = webViewBridge != null
                    ),
                    requireLiveSession = session.lastCaptchaFromWebView
                )
                val html = unwrapAjaxResponseOrThrow(raw, "case_data", "con", "data_list", "html")
                if (params.mode == CaseSearchMode.CNR_NUMBER && html.contains("Case Details", true)) {
                    val fullHistory = ECourtsHtmlParser.parseFullCaseHistoryHtml(
                        html = html,
                        tier = params.courtTier,
                        state = params.state,
                        district = params.district,
                        courtComplex = params.courtComplex,
                        fallbackCaseNumber = params.query.trim(),
                        fallbackCnr = params.query.trim().uppercase()
                    )
                    return@runCatching LiveCaseStatusOutcome(directHistory = fullHistory)
                }
                val records = ECourtsHtmlParser.parseCaseStatusTableHtml(
                    html = html,
                    tier = params.courtTier,
                    state = params.state,
                    stateCode = stateCode,
                    district = params.district,
                    distCode = distCode,
                    courtComplex = params.courtComplex,
                    complexCode = distCode
                )
                LiveCaseStatusOutcome(records = records)
            }
        }
    }

    suspend fun fetchCaseHistory(
        args: LiveCaseHistoryArgs,
        state: String,
        district: String,
        courtComplex: String,
        fallbackCaseNumber: String
    ): Result<CaseHistoryRecord> = withContext(Dispatchers.IO) {
        runCatching {
            if (args.tier == CourtTier.SUPREME_COURT) {
                val diaryPair = SupremeCourtLiveClient.parseDiaryInput(args.caseNo, "")
                    ?: SupremeCourtLiveClient.parseSupremeCourtCnrToDiary(args.cino)
                    ?: SupremeCourtLiveClient.parseDiaryInput(fallbackCaseNumber, "")
                    ?: throw IOException("Could not determine Supreme Court Diary No./Year for ${fallbackCaseNumber.ifBlank { args.cino }}.")
                val history = SupremeCourtLiveClient.fetchCaseHistoryByDiary(diaryPair.first, diaryPair.second)
                _sessionDiagnostics.update {
                    it.copy(
                        tierLabel = CourtTier.SUPREME_COURT.label,
                        lastRequestSummary = "SCI Case History -> OK (${history.interimOrders.size} orders)"
                    )
                }
                return@runCatching history
            }
            val html = if (args.tier == CourtTier.DISTRICT_COURT) {
                val bridge = webViewBridge
                val params = mapOf(
                    "court_code" to args.courtCode,
                    "state_code" to args.stateCode,
                    "dist_code" to args.distCode,
                    "court_complex_code" to args.courtComplexCode,
                    "case_no" to args.caseNo,
                    "cino" to args.cino,
                    "hideparty" to args.hideParty,
                    "search_flag" to args.searchFlag,
                    "search_by" to args.searchBy
                )
                val nativeHtml = if (bridge != null) {
                    runCatching {
                        val res = bridge.fetchDistrictCaseHistoryNative(
                            rawOnClickJs = args.rawOnClickJs,
                            stateCode = args.stateCode,
                            distCode = args.distCode,
                            complexCode = args.courtComplexCode,
                            courtCode = args.courtCode,
                            caseNo = args.caseNo,
                            cino = args.cino,
                            hideParty = args.hideParty,
                            searchFlag = args.searchFlag,
                            searchBy = args.searchBy
                        )
                        absorbBridgeMeta(
                            CourtTier.DISTRICT_COURT,
                            res.meta,
                            "viewHistory (${if (res.viaNativeHandler) "Native" else "Fetch"}) -> received"
                        )
                        unwrapAjaxResponseOrThrow(res.rawText, "data_list", "case_data", "con", "html")
                    }.getOrNull()
                } else null

                if (!nativeHtml.isNullOrBlank() &&
                    (nativeHtml.contains("<table", true) || nativeHtml.contains("Case Details", true) || nativeHtml.contains("CNR", true))
                ) {
                    nativeHtml
                } else {
                    val raw = submitDistrictPayload(
                        endpoint = "?p=home/viewHistory",
                        params = params,
                        preferWebView = bridge != null,
                        route = bridge?.currentRoute()?.takeIf { it.tier == CourtTier.DISTRICT_COURT }
                            ?: ECourtsPortalRoute.DISTRICT_CASE_STATUS
                    )
                    unwrapAjaxResponseOrThrow(raw, "data_list", "case_data", "con", "html")
                }
            } else {
                val raw = submitHighCourtPayload(
                    params = mapOf(
                        "action_code" to "viewHistory",
                        "state_code" to args.stateCode,
                        "court_code" to args.distCode,
                        "case_no" to args.caseNo,
                        "cino" to args.cino
                    ),
                    preferWebView = webViewBridge != null
                )
                unwrapAjaxResponseOrThrow(raw, "data_list", "con", "case_data", "html")
            }

            val parsedHistory = ECourtsHtmlParser.parseFullCaseHistoryHtml(
                html = html,
                tier = args.tier,
                state = state,
                district = district,
                courtComplex = courtComplex,
                fallbackCaseNumber = fallbackCaseNumber,
                fallbackCnr = args.cino
            )
            if (!ECourtsHtmlParser.hasMeaningfulCaseHistory(html, parsedHistory, fallbackCaseNumber)) {
                throw IOException("Official eCourts did not return full case history details for ${fallbackCaseNumber.ifBlank { args.cino }}. Please retry.")
            }
            parsedHistory
        }
    }

    suspend fun downloadOfficialOrderPdf(
        tier: CourtTier,
        order: InterimOrderEntry
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val session = sessionFor(tier)
            val bridge = webViewBridge

            val directHref = order.livePdfUrl?.trim()
            if (!directHref.isNullOrBlank()) {
                val resolvedUrl = if (directHref.startsWith("http", ignoreCase = true)) {
                    directHref
                } else {
                    session.baseUrl + directHref.removePrefix("/")
                }
                if (bridge != null && tier != CourtTier.SUPREME_COURT) {
                    val bin = runCatching { bridge.fetchBinaryViaWebView(tier, resolvedUrl) }.getOrNull()
                    if (bin != null && looksLikePdf(bin.bytes)) return@runCatching bin.bytes
                }
                val bytes = session.mutex.withLock { executeGetBytes(session, resolvedUrl) }
                if (looksLikePdf(bytes)) return@runCatching bytes
            }

            if (tier == CourtTier.DISTRICT_COURT && (order.livePdfParams.isNotEmpty() || !order.livePdfOnClick.isNullOrBlank())) {
                val params = linkedMapOf<String, String>()
                order.livePdfParams.forEach { (k, v) ->
                    if (!k.startsWith("arg") && k.isNotBlank()) params[k] = v
                }
                if (params.isEmpty()) {
                    order.livePdfParams["arg0"]?.let { params["normal_v"] = it }
                    order.livePdfParams["arg1"]?.let { params["case_val"] = it }
                    order.livePdfParams["arg2"]?.let { params["court_code"] = it }
                    order.livePdfParams["arg3"]?.let { params["filename"] = it }
                    order.livePdfParams["arg4"]?.let { params["appFlag"] = it }
                }

                val response = if (bridge != null) {
                    val res = bridge.resolveDistrictOrderPdfViaWebView(
                        onclickJs = order.livePdfOnClick,
                        params = params
                    )
                    absorbBridgeMeta(tier, res.meta, "display_pdf -> resolved")
                    res.rawText
                } else {
                    submitDistrictPayload(
                        endpoint = "?p=home/display_pdf",
                        params = params,
                        preferWebView = false,
                        route = ECourtsPortalRoute.DISTRICT_CASE_STATUS
                    )
                }

                val pdfPath = extractOrderPdfPathFromResponse(session, response)
                if (!pdfPath.isNullOrBlank()) {
                    val fullUrl = if (pdfPath.startsWith("http", true)) {
                        pdfPath
                    } else {
                        DC_BASE + pdfPath.removePrefix("/")
                    }
                    if (bridge != null) {
                        val bin = runCatching { bridge.fetchBinaryViaWebView(tier, fullUrl) }.getOrNull()
                        if (bin != null && looksLikePdf(bin.bytes)) return@runCatching bin.bytes
                    }
                    val pdfBytes = session.mutex.withLock { executeGetBytes(session, fullUrl) }
                    if (looksLikePdf(pdfBytes)) return@runCatching pdfBytes
                }
            }

            throw IOException("Official server PDF link was unavailable for this order.")
        }
    }

    private fun extractOrderPdfPathFromResponse(session: TierSession, response: String): String? {
        val trimmed = response.trim()
        if (trimmed.isBlank()) return null

        if (trimmed.startsWith("{")) {
            runCatching {
                val json = JSONObject(trimmed)
                updateTokenFromJson(session, json)
                val direct = listOf("order", "pdf_url", "filename", "file", "url", "path")
                    .firstNotNullOfOrNull { key ->
                        json.optString(key).trim().takeIf { it.isNotBlank() && it != "null" }
                    }
                if (!direct.isNullOrBlank()) return direct
            }
        }

        // Handle HTML response embedding <object data="reports/...pdf">, <iframe src="...pdf">, or raw path
        val htmlPdfRegex = Regex(
            """(?:data|src|href)\s*=\s*["']([^"']*\.pdf[^"']*)["']|(reports/[A-Za-z0-9_./-]+\.pdf)""",
            RegexOption.IGNORE_CASE
        )
        htmlPdfRegex.find(trimmed)?.let { m ->
            val found = m.groupValues.drop(1).firstOrNull { it.isNotBlank() }
            if (!found.isNullOrBlank()) return found
        }
        return null
    }

    private suspend fun runDropdownWithSessionRecovery(
        tier: CourtTier,
        routeOverride: ECourtsPortalRoute?,
        block: suspend () -> WebViewDropdownPayload
    ): WebViewDropdownPayload {
        return try {
            block()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            if (webViewBridge != null && isRecoverableDropdownSessionError(e.message) && !isTimeoutError(e)) {
                Log.w(TAG, "Dropdown session/WAF error on ${tier.label} (${e.message}); resetting WebView session once.")
                if (tier == CourtTier.DISTRICT_COURT) {
                    dcSession.lastCauseListCascadeKey = ""
                    dcSession.lastCaseStatusCascadeKey = ""
                }
                val resetMeta = webViewBridge.resetSession(tier, routeOverride = routeOverride)
                absorbBridgeMeta(tier, resetMeta, "Session reset -> retrying dropdown")
                block()
            } else {
                throw e
            }
        }
    }

    private data class DistrictNativeSubmitSpec(
        val tabMenuIds: List<String>,
        val tabLabel: String,
        val domFieldValues: Map<String, String>,
        val radioSelectors: List<Pair<String, String>>,
        val nativeFnNames: List<String>,
        val submitButtonSelectors: List<String>,
        val responseMatchSubstr: String
    )

    private fun districtTabInfoForMode(mode: CaseSearchMode): Pair<List<String>, String> = when (mode) {
        CaseSearchMode.CASE_NUMBER -> listOf("casenumber-tabMenu", "caseNo-tabMenu") to "Case Number"
        CaseSearchMode.PARTY_NAME -> listOf("partyname-tabMenu", "party-tabMenu") to "Party Name"
        CaseSearchMode.FILING_NUMBER -> listOf("filingnumber-tabMenu", "filing-tabMenu") to "Filing Number"
        CaseSearchMode.FIR_NUMBER -> listOf("firnumber-tabMenu", "fir-tabMenu") to "FIR Number"
        CaseSearchMode.ADVOCATE -> listOf("advocate-tabMenu", "adv-tabMenu") to "Advocate"
        CaseSearchMode.ACT -> listOf("act-tabMenu", "acttype-tabMenu") to "Act"
        CaseSearchMode.CASE_TYPE -> listOf("casetype-tabMenu", "caseType-tabMenu") to "Case Type"
        CaseSearchMode.CAVEAT -> listOf("caveat-tabMenu") to "Caveat"
        CaseSearchMode.PRE_TRIAL_APPLICATION -> listOf("pretrial-tabMenu", "preTrial-tabMenu") to "Pre Trial"
        CaseSearchMode.CNR_NUMBER -> emptyList<String>() to ""
    }

    private fun buildDistrictCaseStatusNativeSpec(
        params: CaseStatusSearchParams,
        caseTypeCode: String,
        policeStationCode: String,
        actCode: String,
        statusFlag: String,
        captcha: String
    ): DistrictNativeSubmitSpec = when (params.mode) {
        CaseSearchMode.CASE_NUMBER -> DistrictNativeSubmitSpec(
            tabMenuIds = listOf("casenumber-tabMenu", "caseNo-tabMenu"),
            tabLabel = "Case Number",
            domFieldValues = mapOf(
                "case_type" to caseTypeCode,
                "search_case_no" to params.query.trim(),
                "rgyear" to params.year.trim(),
                "case_captcha_code" to captcha
            ),
            radioSelectors = emptyList(),
            nativeFnNames = listOf("submitCaseNo"),
            submitButtonSelectors = listOf("#caseNoTab button[onclick*='submitCaseNo']", "button[onclick*='submitCaseNo']"),
            responseMatchSubstr = "submitCaseNo"
        )

        CaseSearchMode.PARTY_NAME -> DistrictNativeSubmitSpec(
            tabMenuIds = listOf("partyname-tabMenu", "party-tabMenu"),
            tabLabel = "Party Name",
            domFieldValues = mapOf(
                "petres_name" to params.query.trim(),
                "rgyearP" to params.year.trim(),
                "fcaptcha_code" to captcha
            ),
            radioSelectors = listOf("radP" to statusFlag, "f" to statusFlag, "rad_status" to statusFlag),
            nativeFnNames = listOf("submitPartyName"),
            submitButtonSelectors = listOf("button[onclick*='submitPartyName']"),
            responseMatchSubstr = "submitPartyName"
        )

        CaseSearchMode.FILING_NUMBER -> DistrictNativeSubmitSpec(
            tabMenuIds = listOf("filingnumber-tabMenu", "filing-tabMenu"),
            tabLabel = "Filing Number",
            domFieldValues = mapOf(
                "filing_no" to params.query.trim(),
                "filyear" to params.year.trim(),
                "file_captcha_code" to captcha
            ),
            radioSelectors = emptyList(),
            nativeFnNames = listOf("submitFilingNo"),
            submitButtonSelectors = listOf("button[onclick*='submitFilingNo']"),
            responseMatchSubstr = "submitFilingNo"
        )

        CaseSearchMode.FIR_NUMBER -> DistrictNativeSubmitSpec(
            tabMenuIds = listOf("firnumber-tabMenu", "fir-tabMenu"),
            tabLabel = "FIR Number",
            domFieldValues = mapOf(
                "police_st_code" to policeStationCode,
                "fir_no" to params.query.trim(),
                "firyear" to params.year.trim(),
                "fir_captcha_code" to captcha
            ),
            radioSelectors = listOf("f" to statusFlag, "rad_status" to statusFlag),
            nativeFnNames = listOf("submitFirNo"),
            submitButtonSelectors = listOf("button[onclick*='submitFirNo']"),
            responseMatchSubstr = "submitFirNo"
        )

        CaseSearchMode.ADVOCATE -> {
            val advMode = when (params.advocateSearchBy) {
                AdvocateSearchBy.ADVOCATE_NAME -> "1"
                AdvocateSearchBy.BAR_CODE -> "2"
                AdvocateSearchBy.DATE_CASE_LIST -> "3"
            }
            DistrictNativeSubmitSpec(
                tabMenuIds = listOf("advocate-tabMenu", "adv-tabMenu"),
                tabLabel = "Advocate",
                domFieldValues = mapOf(
                    "advocate_name" to if (params.advocateSearchBy == AdvocateSearchBy.ADVOCATE_NAME) params.query.trim() else "",
                    "adv_bar_code" to if (params.advocateSearchBy == AdvocateSearchBy.BAR_CODE) params.query.trim() else "",
                    "adv_date" to if (params.advocateSearchBy == AdvocateSearchBy.DATE_CASE_LIST) params.advocateDateIso.trim() else "",
                    "adv_captcha_code" to captcha
                ),
                radioSelectors = listOf("radAdvt" to advMode, "f" to statusFlag),
                nativeFnNames = listOf("submitAdvName"),
                submitButtonSelectors = listOf("button[onclick*='submitAdvName']"),
                responseMatchSubstr = "submitAdvName"
            )
        }

        CaseSearchMode.ACT -> DistrictNativeSubmitSpec(
            tabMenuIds = listOf("act-tabMenu", "acttype-tabMenu"),
            tabLabel = "Act",
            domFieldValues = mapOf(
                "actcode" to actCode,
                "under_sec" to params.underSection.trim(),
                "act_captcha_code" to captcha
            ),
            radioSelectors = listOf("f" to statusFlag),
            nativeFnNames = listOf("submitAct"),
            submitButtonSelectors = listOf("button[onclick*='submitAct']"),
            responseMatchSubstr = "submitAct"
        )

        CaseSearchMode.CASE_TYPE -> DistrictNativeSubmitSpec(
            tabMenuIds = listOf("casetype-tabMenu", "caseType-tabMenu"),
            tabLabel = "Case Type",
            domFieldValues = mapOf(
                "case_type_2" to caseTypeCode,
                "case_type" to caseTypeCode,
                "search_year" to params.year.trim(),
                "ct_captcha_code" to captcha
            ),
            radioSelectors = listOf("f" to statusFlag),
            nativeFnNames = listOf("submitCaseType"),
            submitButtonSelectors = listOf("button[onclick*='submitCaseType']"),
            responseMatchSubstr = "submitCaseType"
        )

        CaseSearchMode.CAVEAT -> {
            val cavFlag = when (params.caveatSearchType) {
                CaveatSearchType.ANYWHERE -> "anywhere"
                CaveatSearchType.STARTING_WITH -> "start"
                CaveatSearchType.SUBORDINATE_COURT -> "subcourt"
                CaveatSearchType.CAVEAT_NUMBER -> "cavno"
            }
            DistrictNativeSubmitSpec(
                tabMenuIds = listOf("caveat-tabMenu"),
                tabLabel = "Caveat",
                domFieldValues = mapOf(
                    "caveator_name" to params.query.trim(),
                    "caveatee_name" to params.caveatee.trim(),
                    "cav_captcha_code" to captcha
                ),
                radioSelectors = listOf("caveat_search_type" to cavFlag),
                nativeFnNames = listOf("submitCaveat"),
                submitButtonSelectors = listOf("button[onclick*='submitCaveat']"),
                responseMatchSubstr = "submitCaveat"
            )
        }

        CaseSearchMode.PRE_TRIAL_APPLICATION -> {
            val ptCode = when (params.preTrialType) {
                PreTrialType.REMAND -> "R"
                PreTrialType.BAIL -> "B"
                PreTrialType.APPLICATION -> "A"
            }
            DistrictNativeSubmitSpec(
                tabMenuIds = listOf("pretrial-tabMenu", "preTrial-tabMenu"),
                tabLabel = "Pre Trial",
                domFieldValues = mapOf(
                    "police_st_code" to policeStationCode,
                    "fir_type" to params.firType.label,
                    "fir_no" to params.query.trim(),
                    "firyear" to params.year.trim(),
                    "pt_captcha_code" to captcha
                ),
                radioSelectors = listOf("pre_trial_type" to ptCode),
                nativeFnNames = listOf("submitPreTrial"),
                submitButtonSelectors = listOf("button[onclick*='submitPreTrial']"),
                responseMatchSubstr = "submitPreTrial"
            )
        }

        CaseSearchMode.CNR_NUMBER -> DistrictNativeSubmitSpec(
            tabMenuIds = emptyList(),
            tabLabel = "",
            domFieldValues = emptyMap(),
            radioSelectors = emptyList(),
            nativeFnNames = emptyList(),
            submitButtonSelectors = emptyList(),
            responseMatchSubstr = "searchByCNR"
        )
    }

    private suspend fun checkDistrictSubmissionSessionOrThrow(rawText: String, route: ECourtsPortalRoute) {
        val lower = rawText.lowercase()
        if ("invalid request" in lower || "session expired" in lower) {
            val bridge = webViewBridge
            if (bridge != null) {
                val meta = runCatching { bridge.resetSession(CourtTier.DISTRICT_COURT, routeOverride = route) }.getOrNull()
                if (meta != null) {
                    absorbBridgeMeta(CourtTier.DISTRICT_COURT, meta, "Server rejected token -> session reset")
                }
            }
            throw ECourtsSessionResetException("eCourts session refreshed after token reset. Please enter the new CAPTCHA and submit again.")
        }
    }

    private suspend fun submitDistrictPayload(
        endpoint: String,
        params: Map<String, String>,
        preferWebView: Boolean,
        route: ECourtsPortalRoute,
        requireLiveSession: Boolean = false
    ): String {
        val bridge = webViewBridge
        if (preferWebView && bridge != null) {
            val res = bridge.postDistrictRawViaWebView(
                endpoint = endpoint,
                params = params,
                route = route,
                requireLiveSession = requireLiveSession
            )
            absorbBridgeMeta(CourtTier.DISTRICT_COURT, res.meta, "$endpoint -> received")
            checkDistrictSubmissionSessionOrThrow(res.rawText, route)
            return res.rawText
        }
        ensureBootstrappedHttp(CourtTier.DISTRICT_COURT)
        return postDistrictAjaxHttp(endpoint = endpoint, params = params, allowRetryOnSessionError = false)
    }

    private suspend fun submitHighCourtPayload(
        params: Map<String, String>,
        preferWebView: Boolean,
        requireLiveSession: Boolean = false
    ): String {
        val bridge = webViewBridge
        if (preferWebView && bridge != null) {
            val res = bridge.postHighCourtRawViaWebView(
                params = params,
                requireLiveSession = requireLiveSession
            )
            absorbBridgeMeta(CourtTier.HIGH_COURT, res.meta, "HC ${params["action_code"]} -> received")
            return res.rawText
        }
        ensureBootstrappedHttp(CourtTier.HIGH_COURT)
        return postHighCourtAjaxHttp(params)
    }

    private fun looksLikePdf(bytes: ByteArray): Boolean =
        bytes.size > 8 && bytes[0] == '%'.code.toByte() && bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() && bytes[3] == 'F'.code.toByte()

    private suspend fun ensureBootstrappedHttp(tier: CourtTier) {
        val session = sessionFor(tier)
        if (!session.bootstrapped || (tier == CourtTier.DISTRICT_COURT && session.appToken.isBlank())) {
            bootstrapSessionHttp(tier, force = false)
        }
    }

    private suspend fun bootstrapSessionHttp(
        tier: CourtTier,
        force: Boolean,
        absorbWebViewSession: Boolean = true
    ) {
        val session = sessionFor(tier)
        session.mutex.withLock {
            if (!force && session.bootstrapped && (tier == CourtTier.HIGH_COURT || session.appToken.isNotBlank())) {
                return
            }
            if (force && !absorbWebViewSession) {
                session.cookies.clear()
                session.appToken = ""
            } else if (absorbWebViewSession) {
                absorbWebViewCookies(session)
            }
            val urlsToTry = if (tier == CourtTier.DISTRICT_COURT) {
                listOf("${DC_BASE}?p=cause_list/", "${DC_BASE}?p=casestatus/index")
            } else {
                listOf("${HC_BASE}main.php")
            }
            var lastError: Throwable? = null
            var loadedHtml = ""
            for (url in urlsToTry) {
                try {
                    val html = executeGetString(session, url)
                    loadedHtml = html
                    val token = ECourtsHtmlParser.extractAppToken(html)
                    if (!token.isNullOrBlank()) {
                        session.appToken = token
                    }
                    if (tier == CourtTier.DISTRICT_COURT) {
                        refreshDistrictAntiBotHeadersLocked(session, homeHtml = html, forceBust = force)
                        if (session.appToken.isBlank()) {
                            runCatching {
                                val initHeaders = DistrictAntiBotHeaders.buildRequestHeaders(
                                    delimeter = session.antiBotDelimeter,
                                    spec = session.antiBotHeaderSpec,
                                    capturedLiveHeaders = session.capturedAntiBotHeaders
                                )
                                val resp = executePostForm(
                                    session = session,
                                    url = "${DC_BASE}?p=casestatus/getCaptcha",
                                    params = mapOf("ajax_req" to "true"),
                                    referer = "${DC_BASE}?p=cause_list/",
                                    extraHeaders = initHeaders
                                )
                                ECourtsHtmlParser.extractAppToken(resp)?.let { fresh ->
                                    session.appToken = fresh
                                }
                            }
                        }
                    }
                    val selectHtml = ECourtsHtmlParser.extractSelectBlockById(html, "sess_state_code")
                        .ifBlank { ECourtsHtmlParser.extractSelectBlockById(html, "state_code") }
                    val states = ECourtsHtmlParser.parseSelectOptions(selectHtml, includeHeaders = false)
                    if (states.isNotEmpty()) {
                        session.cachedStates = states
                        session.bootstrapped = true
                        Log.d(
                            TAG,
                            "HTTP Bootstrapped ${tier.label} via $url: ${states.size} states, tokenPresent=${session.appToken.isNotBlank()}, antiBotHeaders=${session.antiBotHeaderSpec.size + session.capturedAntiBotHeaders.size}, cookies=${session.cookies.keys}"
                        )
                        return
                    }
                } catch (e: Exception) {
                    lastError = e
                    Log.w(TAG, "HTTP bootstrap attempt failed for $url: ${e.message}")
                }
            }
            if (tier == CourtTier.DISTRICT_COURT && session.antiBotDelimeter.isBlank() && session.capturedAntiBotHeaders.isEmpty()) {
                refreshDistrictAntiBotHeadersLocked(session, homeHtml = loadedHtml, forceBust = force)
            }
            if (session.cachedStates.isEmpty() && lastError != null) {
                throw lastError
            }
            session.bootstrapped = true
        }
    }

    private fun refreshDistrictAntiBotHeadersLocked(
        session: TierSession,
        homeHtml: String = "",
        forceBust: Boolean = false
    ): Boolean {
        val prevSnapshot = DistrictAntiBotHeaders.buildRequestHeaders(
            delimeter = session.antiBotDelimeter,
            spec = session.antiBotHeaderSpec,
            capturedLiveHeaders = session.capturedAntiBotHeaders
        )
        val resolvedUrl = if (homeHtml.isNotBlank()) {
            DistrictAntiBotHeaders.resolveComponentsJsUrl(homeHtml, DC_BASE).also {
                session.componentsJsUrl = it
            }
        } else {
            session.componentsJsUrl.ifBlank { "${DC_BASE}js/components.js" }
        }
        val fetchUrl = if (forceBust) {
            val sep = if ('?' in resolvedUrl) "&" else "?"
            "$resolvedUrl${sep}_cb=${System.currentTimeMillis()}"
        } else {
            resolvedUrl
        }
        if (forceBust) {
            session.capturedAntiBotHeaders = emptyMap()
        }
        runCatching {
            val jsSource = executeGetString(session, fetchUrl)
            val parsedSpec = DistrictAntiBotHeaders.parseAjaxHeaderSpec(jsSource)
            if (parsedSpec.isNotEmpty()) {
                session.antiBotHeaderSpec = parsedSpec
            }
            val parsedDelimeter = DistrictAntiBotHeaders.parseDelimeter(jsSource)
            if (parsedDelimeter.isNotBlank()) {
                session.antiBotDelimeter = parsedDelimeter
            }
        }.onFailure { err ->
            Log.w(TAG, "Could not fetch District components.js ($fetchUrl): ${err.message}")
        }
        val nextSnapshot = DistrictAntiBotHeaders.buildRequestHeaders(
            delimeter = session.antiBotDelimeter,
            spec = session.antiBotHeaderSpec,
            capturedLiveHeaders = session.capturedAntiBotHeaders
        )
        return nextSnapshot.isNotEmpty() && nextSnapshot != prevSnapshot
    }

    private suspend fun postDistrictAjaxHttp(
        endpoint: String,
        params: Map<String, String>,
        allowRetryOnSessionError: Boolean = true
    ): String {
        val session = dcSession
        val response = session.mutex.withLock {
            if (session.antiBotDelimeter.isBlank() && session.capturedAntiBotHeaders.isEmpty()) {
                refreshDistrictAntiBotHeadersLocked(session)
            }
            val antiBotHeaders = DistrictAntiBotHeaders.buildRequestHeaders(
                delimeter = session.antiBotDelimeter,
                spec = session.antiBotHeaderSpec,
                capturedLiveHeaders = session.capturedAntiBotHeaders
            )
            val fullParams = linkedMapOf<String, String>().apply {
                putAll(params)
                put("ajax_req", "true")
                if (session.appToken.isNotBlank()) {
                    put("app_token", session.appToken)
                }
            }
            val resp = executePostForm(
                session = session,
                url = DC_BASE + endpoint.removePrefix("/"),
                params = fullParams,
                referer = "${DC_BASE}?p=cause_list/",
                extraHeaders = antiBotHeaders
            )
            ECourtsHtmlParser.extractAppToken(resp)?.let { fresh ->
                session.appToken = fresh
            }
            resp
        }

        val lower = response.lowercase()
        if (allowRetryOnSessionError && ("invalid request" in lower || "session expired" in lower)) {
            Log.w(TAG, "District HTTP request rejected on $endpoint — refreshing anti-bot headers / session once.")
            val headersRotated = session.mutex.withLock {
                refreshDistrictAntiBotHeadersLocked(session, forceBust = true)
            }
            if (!headersRotated) {
                bootstrapSessionHttp(CourtTier.DISTRICT_COURT, force = true, absorbWebViewSession = false)
            }
            return postDistrictAjaxHttp(endpoint, params, allowRetryOnSessionError = false)
        }
        return response
    }

    private suspend fun postHighCourtAjaxHttp(params: Map<String, String>): String {
        val session = hcSession
        return session.mutex.withLock {
            val fullParams = linkedMapOf<String, String>().apply {
                putAll(params)
                putIfAbsent("appFlag", "web")
                putIfAbsent("ajax_req", "true")
            }
            executePostForm(
                session = session,
                url = "${HC_BASE}cases_qry/index_qry.php",
                params = fullParams,
                referer = "${HC_BASE}main.php"
            )
        }
    }

    private fun extractDropdownHtmlOrThrow(raw: String, vararg keys: String): String {
        val (html, freshToken) = extractDropdownHtmlFromPayload(raw, *keys)
        if (!freshToken.isNullOrBlank()) {
            dcSession.appToken = freshToken
        }
        return html
    }

    private fun unwrapAjaxResponseOrThrow(raw: String, vararg dataKeys: String): String {
        val (html, freshToken) = unwrapAjaxPayload(raw, *dataKeys)
        if (!freshToken.isNullOrBlank()) {
            dcSession.appToken = freshToken
        }
        return html
    }

    private fun checkPlainTextServerError(text: String) {
        checkPlainTextPortalError(text)
    }

    companion object {
        private val IGNORED_AJAX_KEYS = setOf(
            "errormsg", "error", "app_token", "status", "message", "msg",
            "div_captcha", "captcha_div", "captcha", "captcha_html", "captcha_img",
            "modal_html", "alert", "token", "csrf_token"
        )

        private fun isCaptchaWidgetHtmlOnly(candidate: String): Boolean {
            val lower = candidate.lowercase()
            val mentionsCaptcha = "securimage" in lower || "captcha_image" in lower || "fcaptcha_code" in lower
            val hasRealCaseContent = "case details" in lower ||
                "viewhistory" in lower ||
                "<tr" in lower ||
                "petitioner and advocate" in lower ||
                "cnr number" in lower
            return mentionsCaptcha && !hasRealCaseContent
        }

        internal fun unwrapAjaxPayload(raw: String, vararg dataKeys: String): Pair<String, String?> {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) {
                throw IOException("Official eCourts returned an empty response. Please refresh CAPTCHA and try again.")
            }
            if (!trimmed.startsWith("{")) {
                checkPlainTextPortalError(trimmed)
                return trimmed to null
            }
            val json = JSONObject(trimmed)
            val freshToken = json.optString("app_token").trim().takeIf { it.isNotBlank() && it != "null" }

            val errormsg = json.optString("errormsg")
                .ifBlank { json.optString("error") }
                .ifBlank { json.optString("error_msg") }
                .trim()
                .takeIf { it != "null" }
                .orEmpty()

            val rawStatus = json.opt("status")
            val isFailureStatus = when (rawStatus) {
                null -> false
                is Number -> rawStatus.toInt() == 0
                is Boolean -> !rawStatus
                is String -> rawStatus.trim().equals("0", true) || rawStatus.trim().equals("false", true)
                else -> false
            }

            var dataHtml = dataKeys.firstNotNullOfOrNull { key ->
                json.optString(key)
                    .trim()
                    .takeIf { it.isNotBlank() && it != "null" && !isCaptchaWidgetHtmlOnly(it) }
            }.orEmpty()

            // Dynamic fallback: eCourts endpoints sometimes return HTML under mode-specific JSON keys
            // (e.g. party_data, case_list, disp_data, etc.). Strictly skip captcha/error/token keys!
            if (dataHtml.isBlank()) {
                val iter = json.keys()
                while (iter.hasNext()) {
                    val k = iter.next()
                    val kLower = k.lowercase()
                    if (kLower in IGNORED_AJAX_KEYS || "captcha" in kLower || "error" in kLower || "token" in kLower) {
                        continue
                    }
                    val candidate = json.optString(k).trim()
                    if (candidate.isNotBlank() && candidate != "null" &&
                        !isCaptchaWidgetHtmlOnly(candidate) &&
                        (candidate.contains("<table", ignoreCase = true) ||
                            candidate.contains("<tr", ignoreCase = true) ||
                            candidate.contains("viewHistory", ignoreCase = true) ||
                            candidate.contains("Case Details", ignoreCase = true) ||
                            candidate.contains("<div", ignoreCase = true))
                    ) {
                        dataHtml = candidate
                        break
                    }
                }
            }

            if (errormsg.isNotBlank() && (isFailureStatus || dataHtml.isBlank())) {
                val cleaned = ECourtsHtmlParser.unescapeInline(errormsg)
                checkPlainTextPortalError(cleaned)
                throw IOException(cleaned)
            }
            if (isFailureStatus && dataHtml.isBlank()) {
                throw IOException("Official eCourts rejected the request. Please verify the CAPTCHA code and try again.")
            }
            if (dataHtml.isBlank()) {
                if (json.has("div_captcha") || json.has("captcha_div")) {
                    throw IOException("Invalid CAPTCHA code. Please enter the refreshed CAPTCHA and try again.")
                }
                throw IOException("Official eCourts returned no case data for this search. Please check your inputs and try again.")
            }
            checkPlainTextPortalError(dataHtml)
            return dataHtml to freshToken
        }

        internal fun shouldUseWebViewForCaptchaSubmit(
            lastCaptchaFromWebView: Boolean,
            hasWebViewBridge: Boolean
        ): Boolean = lastCaptchaFromWebView && hasWebViewBridge

        internal fun sanitizeCaptchaInput(raw: String): String =
            raw.replace(Regex("\\s+"), "")

        internal fun validateCaptchaRouteBinding(
            lastCaptchaRoute: ECourtsPortalRoute?,
            expectedRoute: ECourtsPortalRoute
        ) {
            if (lastCaptchaRoute != null && lastCaptchaRoute != expectedRoute) {
                throw ECourtsSessionResetException(
                    "CAPTCHA belonged to ${lastCaptchaRoute.label} instead of ${expectedRoute.label}. Reloading a fresh bound CAPTCHA — please enter it and submit again."
                )
            }
        }

        internal fun normalizePortalAlertError(rawAlert: String): IOException {
            val cleaned = ECourtsHtmlParser.unescapeInline(rawAlert).trim()
            val lower = cleaned.lowercase()
            return when {
                "invalid request" in lower || "session expired" in lower || "token" in lower && "invalid" in lower ->
                    ECourtsSessionResetException("eCourts session expired. Reloading a fresh CAPTCHA — please enter it and submit again.")
                "invalid captcha" in lower || "captcha does not match" in lower || "wrong captcha" in lower || "enter valid captcha" in lower || "please enter captcha" in lower ->
                    IOException("Invalid CAPTCHA code. Please enter the refreshed CAPTCHA carefully (exact characters) and try again.")
                "record not found" in lower || "no record found" in lower || "no records found" in lower ->
                    IOException("No records found on official eCourts server for this selection.")
                "does not exist" in lower || "invalid cnr" in lower ->
                    IOException("No case found matching that CNR number on official eCourts.")
                cleaned.isNotBlank() -> IOException(cleaned)
                else -> IOException("Official eCourts rejected the request. Please enter the refreshed CAPTCHA and try again.")
            }
        }

        internal fun checkPlainTextPortalError(text: String) {
            val lower = text.lowercase()
            when {
                "invalid captcha" in lower || "captcha does not match" in lower || "wrong captcha" in lower || "enter valid captcha" in lower ->
                    throw IOException("Invalid CAPTCHA code. Please enter the refreshed CAPTCHA carefully (exact characters) and try again.")
                "invalid request" in lower || "session expired" in lower ->
                    throw ECourtsSessionResetException("eCourts session expired. Reloading a fresh CAPTCHA — please enter it and submit again.")
                ("record not found" in lower || "no record found" in lower || "no records found" in lower) && !lower.contains("<tr") ->
                    throw IOException("No records found on official eCourts server for this selection.")
                "this case code does not exists" in lower || "does not exist" in lower || "invalid cnr" in lower ->
                    throw IOException("No case found matching that CNR number on official eCourts.")
            }
        }

        internal fun formatCaptchaFetchError(httpErr: Throwable?, primaryErr: Throwable?): IOException {
            val raw = (httpErr?.message ?: primaryErr?.message).orEmpty()
            val lower = raw.lowercase()
            return when {
                "http 405" in lower || "http 403" in lower -> IOException(
                    "Official eCourts firewall temporarily blocked the CAPTCHA request (HTTP ${if ("405" in lower) "405" else "403"}). Tap Refresh CAPTCHA to retry via live browser session."
                )
                "waf" in lower || "did not finish loading" in lower -> IOException(
                    "Official eCourts portal is responding slowly right now. Tap Refresh CAPTCHA to retry."
                )
                raw.isNotBlank() -> IOException(raw)
                else -> IOException("Could not load live CAPTCHA image from official eCourts server. Tap Refresh to try again.")
            }
        }

        private val IST_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
        private val ISO_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

        internal fun parseServerDateToIso(rawServerDate: String?): String? {
            val trimmed = rawServerDate?.trim().orEmpty()
            if (trimmed.isBlank()) return null
            val iso = IndianCourtDirectory.formatDisplayToIsoDate(trimmed)
            return iso.takeIf { it.isNotBlank() }
        }

        internal fun computeCauseListSelPrevDays(
            requestedDateIso: String,
            referenceTodayIso: String? = null
        ): String {
            val requested = runCatching { LocalDate.parse(requestedDateIso.trim(), ISO_DATE_FMT) }.getOrNull()
                ?: return "0"
            val reference = referenceTodayIso?.trim()?.takeIf { it.isNotBlank() }
                ?.let { runCatching { LocalDate.parse(it, ISO_DATE_FMT) }.getOrNull() }
                ?: LocalDate.now(IST_ZONE)
            return if (requested.isBefore(reference)) "1" else "0"
        }

        internal fun isWithinCauseListOneMonthWindow(
            requestedDateIso: String,
            referenceTodayIso: String? = null
        ): Boolean {
            val requested = runCatching { LocalDate.parse(requestedDateIso.trim(), ISO_DATE_FMT) }.getOrNull()
                ?: return true
            val reference = referenceTodayIso?.trim()?.takeIf { it.isNotBlank() }
                ?.let { runCatching { LocalDate.parse(it, ISO_DATE_FMT) }.getOrNull() }
                ?: LocalDate.now(IST_ZONE)
            val earliest = reference.minusMonths(1)
            val latest = reference.plusMonths(1)
            return !requested.isBefore(earliest) && !requested.isAfter(latest)
        }

        internal fun isOneMonthWindowMessage(rawMsg: String?): Boolean {
            val low = rawMsg?.lowercase().orEmpty()
            return "1 month" in low || "one month" in low || "month allowed" in low
        }

        internal fun normalizeCauseListOneMonthError(
            rawMsg: String,
            requestedDateIso: String,
            serverTodayIso: String?
        ): IOException {
            val reqDisplay = IndianCourtDirectory.formatIsoToDisplayDate(requestedDateIso)
            val srvIso = serverTodayIso?.trim()?.takeIf { it.isNotBlank() }
            if (srvIso != null) {
                val srvDisplay = IndianCourtDirectory.formatIsoToDisplayDate(srvIso)
                val reqDate = runCatching { LocalDate.parse(requestedDateIso.trim(), ISO_DATE_FMT) }.getOrNull()
                val srvDate = runCatching { LocalDate.parse(srvIso, ISO_DATE_FMT) }.getOrNull()
                if (reqDate != null && srvDate != null) {
                    val daysDiff = kotlin.math.abs(ChronoUnit.DAYS.between(srvDate, reqDate))
                    if (daysDiff > 31) {
                        return IOException(
                            "eCourts server date is $srvDisplay (selected date $reqDisplay is $daysDiff days away — official portal allows only ±1 month). Tap \"Use Server Date ($srvDisplay)\" above and retry."
                        )
                    }
                    return IOException(
                        "Official eCourts server rejected $reqDisplay (\"Selection only upto 1 month allowed.\"). Server date is $srvDisplay — try refreshing CAPTCHA or selecting today's date ($srvDisplay)."
                    )
                }
            }
            return IOException(
                rawMsg.ifBlank { "Selection only upto 1 month allowed." } +
                    " Ensure your device date matches today's IST date and pick a Cause List date within 1 month."
            )
        }

        internal fun buildCauseListEstCodeCandidates(
            complexRawCode: String,
            domSelectedEstCode: String = ""
        ): List<String> {
            val parts = complexRawCode.split("@")
            val estPart = parts.getOrElse(1) { "" }.trim()
            val estFlag = parts.getOrElse(2) { "" }.trim().uppercase()
            val firstIndividualEst = estPart
                .split(",")
                .map { it.trim() }
                .firstOrNull { it.isNotBlank() && it != "0" }
                .orEmpty()

            return linkedSetOf<String>().apply {
                val domClean = domSelectedEstCode.trim()
                if (domClean.isNotBlank() && domClean != "0") {
                    add(domClean)
                }
                when (estFlag) {
                    "N" -> {
                        // Live services.ecourts.gov.in accepts "" first for @N complexes (e.g. Palwal 1140064@1,2,3@N)
                        add("")
                        add("null")
                        if (firstIndividualEst.isNotBlank()) add(firstIndividualEst)
                        if (estPart.isNotBlank()) add(estPart)
                    }
                    "Y" -> {
                        if (firstIndividualEst.isNotBlank()) add(firstIndividualEst)
                        if (estPart.isNotBlank()) add(estPart)
                        add("")
                        add("null")
                    }
                    else -> {
                        if (estPart.isNotBlank()) add(estPart)
                        add("")
                        add("null")
                    }
                }
            }.toList()
        }

        /**
         * Enforces the global sync priority:
         * 1. District Court (max priority — always syncs first on launch)
         * 2. Supreme Court
         * 3. High Court
         */
        internal fun resolveStartupSyncTier(): CourtTier = CourtTier.DISTRICT_COURT

        internal fun sortTiersBySyncPriority(tiers: Collection<CourtTier>): List<CourtTier> =
            tiers.distinct().sortedBy { it.syncPriority }

        internal fun resolveRefreshedComplexCode(
            requestedRawCode: String,
            refreshedComplexes: List<ECourtsOption>
        ): String {
            val requested = requestedRawCode.trim()
            if (requested.isBlank() || refreshedComplexes.isEmpty()) return requested
            refreshedComplexes.firstOrNull { it.code.trim() == requested }?.let { return it.code.trim() }
            val prefix = requested.substringBefore("@").trim()
            if (prefix.isNotBlank()) {
                refreshedComplexes.firstOrNull { opt ->
                    val code = opt.code.trim()
                    code == prefix || code.startsWith("$prefix@")
                }?.let { return it.code.trim() }
            }
            return requested
        }

        internal fun preferredDropdownRouteForTab(
            tier: CourtTier,
            activeTab: AppTab,
            aiRouteOverride: ECourtsPortalRoute? = null
        ): ECourtsPortalRoute = when (tier) {
            CourtTier.HIGH_COURT -> ECourtsPortalRoute.HIGH_COURT_MAIN
            CourtTier.SUPREME_COURT -> if (activeTab == AppTab.CAUSE_LIST) {
                ECourtsPortalRoute.SUPREME_COURT_CAUSE_LIST
            } else {
                ECourtsPortalRoute.SUPREME_COURT_MAIN
            }
            CourtTier.DISTRICT_COURT -> when (activeTab) {
                AppTab.AI -> aiRouteOverride?.takeIf {
                    it == ECourtsPortalRoute.DISTRICT_CASE_STATUS || it == ECourtsPortalRoute.DISTRICT_CAUSE_LIST
                } ?: ECourtsPortalRoute.DISTRICT_CAUSE_LIST
                AppTab.CASE_STATUS -> ECourtsPortalRoute.DISTRICT_CASE_STATUS
                else -> ECourtsPortalRoute.DISTRICT_CAUSE_LIST
            }
        }

        internal fun shouldFetchCauseListCourtsOnComplexChange(activeTab: AppTab): Boolean =
            activeTab == AppTab.CAUSE_LIST

        internal fun isTimeoutError(err: Throwable?): Boolean {
            if (err == null) return false
            if (err is java.net.SocketTimeoutException) return true
            val msg = err.localizedMessage.orEmpty().lowercase()
            return "timed out" in msg ||
                "timeout" in msg ||
                "did not finish loading" in msg
        }

        internal fun isRecoverableDropdownSessionError(message: String?): Boolean {
            val msg = message.orEmpty().lowercase()
            return "invalid request" in msg ||
                "session expired" in msg ||
                "something wrong" in msg ||
                "http 405" in msg ||
                "http 403" in msg ||
                "waf" in msg ||
                "did not finish loading" in msg ||
                "timed out" in msg ||
                "timeout" in msg
        }

        internal fun extractDropdownHtmlFromPayload(
            raw: String,
            vararg keys: String
        ): Pair<String, String?> {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) {
                throw IOException("Official eCourts returned an empty dropdown response.")
            }
            val jsonStart = trimmed.indexOf('{')
            val jsonCandidate = if (jsonStart >= 0 && trimmed.endsWith("}")) {
                trimmed.substring(jsonStart)
            } else {
                null
            }
            if (jsonCandidate == null) {
                val lower = trimmed.lowercase()
                if ("invalid request" in lower || "session expired" in lower || "something wrong" in lower) {
                    throw IOException("eCourts session expired (Invalid Request). Tap Retry Live Sync.")
                }
                return trimmed to null
            }

            val json = runCatching { JSONObject(jsonCandidate) }.getOrNull()
                ?: return trimmed to null
            val freshToken = if (json.isNull("app_token")) {
                null
            } else {
                json.optString("app_token").trim().takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
            }

            for (key in keys) {
                if (!json.isNull(key)) {
                    val value = json.optString(key).trim()
                    if (value.isNotBlank() && !value.equals("null", ignoreCase = true)) {
                        return value to freshToken
                    }
                }
            }
            val keyIter = json.keys()
            while (keyIter.hasNext()) {
                val k = keyIter.next()
                if (json.isNull(k)) continue
                val v = json.optString(k).trim()
                if (v.contains("<option", ignoreCase = true)) {
                    return v to freshToken
                }
            }
            val errormsg = listOf("errormsg", "error", "error_msg")
                .firstNotNullOfOrNull { key ->
                    if (json.isNull(key)) null
                    else json.optString(key).trim().takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                }
                .orEmpty()
            if (errormsg.isNotBlank()) {
                throw IOException(ECourtsHtmlParser.unescapeInline(errormsg))
            }
            if (!json.isNull("status") && json.optInt("status", 1) == 0) {
                throw IOException("eCourts server rejected the dropdown request (status=0).")
            }
            return trimmed to freshToken
        }

        internal fun formatDropdownSyncError(err: Throwable, subject: String): String {
            val raw = err.localizedMessage?.trim().orEmpty()
            val lower = raw.lowercase()
            return when {
                "invalid request" in lower || "something wrong" in lower || "session expired" in lower ->
                    "eCourts server session expired while loading $subject. Tap Retry Live Sync to reconnect."
                "http 405" in lower || "http 403" in lower ->
                    "Official eCourts firewall temporarily blocked loading $subject. Tap Retry Live Sync."
                "timed out" in lower || "timeout" in lower || "waf" in lower || "did not finish loading" in lower ->
                    "Official eCourts server took too long to respond while loading $subject. Tap Retry Live Sync."
                raw.isNotBlank() ->
                    "Failed to load $subject: $raw"
                else ->
                    "Failed to load $subject: Network error"
            }
        }
    }

    private fun updateTokenFromJson(session: TierSession, json: JSONObject) {
        val token = json.optString("app_token").trim()
        if (token.isNotBlank()) {
            session.appToken = token
        }
    }

    private fun parseComplexRawCode(rawCode: String): Pair<String, String> {
        val parts = rawCode.split("@")
        val complexCode = parts.getOrElse(0) { rawCode }.trim()
        val estPart = parts.getOrElse(1) { "" }.trim()
        val flag = parts.getOrElse(2) { "" }.trim().uppercase()
        val estCode = if (flag == "N" || estPart.isBlank()) "null" else estPart
        return complexCode to estCode
    }

    private fun absorbWebViewCookies(session: TierSession) {
        runCatching {
            val cookieStr = CookieManager.getInstance().getCookie(session.baseUrl).orEmpty()
            if (cookieStr.isBlank()) return
            cookieStr.split(";").forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val name = pair.substring(0, idx).trim()
                    val value = pair.substring(idx + 1).trim()
                    if (name.isNotBlank()) {
                        session.cookies[name] = value
                    }
                }
            }
        }
    }

    private fun executeGetString(session: TierSession, urlString: String): String {
        val bytes = executeGetBytes(session, urlString, isHtmlPage = true)
        return String(bytes, StandardCharsets.UTF_8)
    }

    private fun executeGetBytes(
        session: TierSession,
        urlString: String,
        isHtmlPage: Boolean = false
    ): ByteArray {
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty(
                "Accept",
                if (isHtmlPage) {
                    "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8"
                } else {
                    "image/avif,image/webp,image/apng,image/png,image/*,*/*;q=0.8"
                }
            )
            setRequestProperty("Accept-Language", "en-IN,en;q=0.9")
            if (isHtmlPage) {
                setRequestProperty("Upgrade-Insecure-Requests", "1")
                setRequestProperty("Sec-Fetch-Dest", "document")
                setRequestProperty("Sec-Fetch-Mode", "navigate")
            } else {
                setRequestProperty("Sec-Fetch-Dest", "image")
                setRequestProperty("Sec-Fetch-Mode", "no-cors")
            }
            setRequestProperty("Sec-Fetch-Site", "same-origin")
            setRequestProperty("Referer", session.baseUrl)
            attachCookies(session, this)
        }
        return try {
            val code = conn.responseCode
            storeCookies(session, conn)
            val serverDateMillis = conn.date
            if (serverDateMillis > 0L) {
                val srvIso = runCatching {
                    Instant.ofEpochMilli(serverDateMillis).atZone(IST_ZONE).toLocalDate().format(ISO_DATE_FMT)
                }.getOrNull()
                if (!srvIso.isNullOrBlank()) {
                    session.serverTodayIso = srvIso
                    _sessionDiagnostics.update { it.copy(serverTodayIso = srvIso) }
                }
            }
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val data = stream?.use { readAllBytes(it) } ?: ByteArray(0)
            if (code !in 200..299) {
                throw IOException("eCourts server returned HTTP $code")
            }
            data
        } finally {
            conn.disconnect()
        }
    }

    private fun executePostForm(
        session: TierSession,
        url: String,
        params: Map<String, String>,
        referer: String,
        extraHeaders: Map<String, String> = emptyMap()
    ): String {
        val targetUrl = URL(url)
        val encodedBody = params.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        val bodyBytes = encodedBody.toByteArray(StandardCharsets.UTF_8)

        val conn = (targetUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            setRequestProperty("Accept", "application/json, text/javascript, */*; q=0.01")
            setRequestProperty("X-Requested-With", "XMLHttpRequest")
            setRequestProperty("Referer", referer)
            setRequestProperty("Origin", "${targetUrl.protocol}://${targetUrl.host}")
            setRequestProperty("Content-Length", bodyBytes.size.toString())
            extraHeaders.forEach { (headerName, headerValue) ->
                if (headerName.isNotBlank() && headerValue.isNotBlank()) {
                    setRequestProperty(headerName, headerValue)
                }
            }
            attachCookies(session, this)
        }

        return try {
            conn.outputStream.use { out ->
                out.write(bodyBytes)
                out.flush()
            }
            val code = conn.responseCode
            storeCookies(session, conn)
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bytes = stream?.use { readAllBytes(it) } ?: ByteArray(0)
            val text = String(bytes, StandardCharsets.UTF_8)
            if (code !in 200..299) {
                throw IOException("eCourts server returned HTTP $code")
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    private fun attachCookies(session: TierSession, conn: HttpURLConnection) {
        if (session.cookies.isEmpty()) return
        val cookieHeader = session.cookies.entries.joinToString("; ") { (k, v) -> "$k=$v" }
        if (cookieHeader.isNotBlank()) {
            conn.setRequestProperty("Cookie", cookieHeader)
        }
    }

    private fun storeCookies(session: TierSession, conn: HttpURLConnection) {
        runCatching {
            conn.headerFields.forEach { (key, values) ->
                if (key != null && key.equals("Set-Cookie", ignoreCase = true) && values != null) {
                    values.forEach { rawCookie ->
                        val pair = rawCookie.substringBefore(";").trim()
                        val eqIdx = pair.indexOf('=')
                        if (eqIdx > 0) {
                            val name = pair.substring(0, eqIdx).trim()
                            val value = pair.substring(eqIdx + 1).trim()
                            if (name.isNotBlank()) {
                                if (value.equals("deleted", ignoreCase = true)) {
                                    session.cookies.remove(name)
                                } else {
                                    session.cookies[name] = value
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun readAllBytes(input: java.io.InputStream): ByteArray {
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(8192)
        while (true) {
            val count = input.read(chunk)
            if (count <= 0) break
            buffer.write(chunk, 0, count)
        }
        return buffer.toByteArray()
    }
}
