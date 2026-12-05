package com.example.network

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.data.AdvocateSearchBy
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
import kotlinx.coroutines.Dispatchers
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
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "ECourtsLiveClient"

private const val DC_BASE = "https://services.ecourts.gov.in/ecourtindia_v6/"
private const val HC_BASE = "https://hcservices.ecourts.gov.in/hcservices/"
private const val USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
private const val CONNECT_TIMEOUT_MS = 18_000
private const val READ_TIMEOUT_MS = 25_000

data class LiveCaseStatusOutcome(
    val records: List<DirectoryCaseRecord> = emptyList(),
    val directHistory: CaseHistoryRecord? = null,
    val serverNotice: String? = null
)

/**
 * Unified, mutex-serialized live client connected directly to official Indian Government eCourts servers:
 *  - District Courts: https://services.ecourts.gov.in/ecourtindia_v6/
 *  - High Courts: https://hcservices.ecourts.gov.in/hcservices/
 *
 * Uses [ECourtsWebViewBridge] (built-in headless Chromium session) as the PRIMARY transport so
 * WAF/HTTP-405 checks resolve cleanly, single-use rotating `app_token` values stay synchronized,
 * and live CAPTCHA images share the exact same PHP session cookie as Cause List, Case Status, and
 * CNR submissions. Falls back automatically to serialized direct HTTP when needed.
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
    }

    private val dcSession = TierSession(DC_BASE)
    private val hcSession = TierSession(HC_BASE)

    private fun sessionFor(tier: CourtTier): TierSession =
        if (tier == CourtTier.HIGH_COURT) hcSession else dcSession

    fun release() {
        webViewBridge?.destroy()
    }

    private fun absorbBridgeCookiesAndToken(tier: CourtTier, appToken: String, cookieHeader: String) {
        val session = sessionFor(tier)
        if (appToken.isNotBlank()) {
            session.appToken = appToken
        }
        if (cookieHeader.isNotBlank()) {
            cookieHeader.split(";").forEach { pair ->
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

    suspend fun fetchStates(tier: CourtTier, forceRefresh: Boolean = false): Result<List<ECourtsOption>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val session = sessionFor(tier)
                if (!forceRefresh && session.bootstrapped && session.cachedStates.isNotEmpty()) {
                    return@runCatching session.cachedStates
                }

                var primaryErr: Throwable? = null
                val bridge = webViewBridge
                if (bridge != null) {
                    try {
                        val payload = bridge.fetchStates(tier, forceReload = forceRefresh)
                        absorbBridgeCookiesAndToken(tier, payload.appToken, payload.cookieHeader)
                        if (payload.options.isNotEmpty()) {
                            session.cachedStates = payload.options
                            session.bootstrapped = true
                            return@runCatching payload.options
                        }
                        primaryErr = IOException("Official eCourts returned 0 states in browser session.")
                    } catch (e: Exception) {
                        primaryErr = e
                        Log.w(TAG, "Primary WebView fetchStates failed for ${tier.label}: ${e.message}")
                    }
                }

                // Fallback to serialized direct HTTP
                try {
                    bootstrapSessionHttp(tier, force = true)
                    if (session.cachedStates.isNotEmpty()) {
                        return@runCatching session.cachedStates
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "HTTP fallback fetchStates failed for ${tier.label}: ${e.message}")
                    if (primaryErr == null) primaryErr = e
                }

                throw primaryErr ?: IOException("Official eCourts server returned an empty state list. Please tap Refresh.")
            }
        }

    suspend fun fetchDistricts(tier: CourtTier, stateCode: String): Result<List<ECourtsOption>> =
        withContext(Dispatchers.IO) {
            runCatching {
                var primaryErr: Throwable? = null
                val bridge = webViewBridge
                if (bridge != null) {
                    try {
                        val payload = runDropdownWithSessionRecovery(tier) {
                            bridge.fetchDistricts(tier, stateCode)
                        }
                        absorbBridgeCookiesAndToken(tier, payload.appToken, payload.cookieHeader)
                        if (payload.options.isNotEmpty()) {
                            return@runCatching payload.options
                        }
                        primaryErr = IOException("Official eCourts returned 0 districts.")
                    } catch (e: Exception) {
                        primaryErr = e
                        Log.w(TAG, "Primary WebView fetchDistricts failed for state=$stateCode: ${e.message}")
                    }
                }

                // Fallback to serialized direct HTTP
                try {
                    ensureBootstrappedHttp(tier)
                    val list = if (tier == CourtTier.DISTRICT_COURT) {
                        val body = postDistrictAjaxHttp(
                            endpoint = "?p=casestatus/fillDistrict",
                            params = mapOf("state_code" to stateCode)
                        )
                        val html = extractDropdownHtmlOrThrow(body, "dist_list", "district_list", "data_list", "con", "html")
                        ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = false)
                    } else {
                        val body = postHighCourtAjaxHttp(
                            params = mapOf("action_code" to "fillBench", "state_code" to stateCode)
                        )
                        ECourtsHtmlParser.parseHighCourtOptionResponse(body, includeHeaders = false)
                    }
                    if (list.isNotEmpty()) return@runCatching list
                } catch (e: Exception) {
                    Log.w(TAG, "HTTP fallback fetchDistricts failed: ${e.message}")
                    if (primaryErr == null) primaryErr = e
                }

                throw primaryErr ?: IOException("Could not load districts from official eCourts server. Tap Retry Sync.")
            }
        }

    suspend fun fetchComplexes(
        tier: CourtTier,
        stateCode: String,
        distCode: String
    ): Result<List<ECourtsOption>> = withContext(Dispatchers.IO) {
        runCatching {
            if (tier == CourtTier.HIGH_COURT) {
                return@runCatching listOf(ECourtsOption(code = distCode, label = "Selected High Court Bench", isHeader = false))
            }
            var primaryErr: Throwable? = null
            val bridge = webViewBridge
            if (bridge != null) {
                try {
                    val payload = runDropdownWithSessionRecovery(tier) {
                        bridge.fetchComplexes(tier, stateCode, distCode)
                    }
                    absorbBridgeCookiesAndToken(tier, payload.appToken, payload.cookieHeader)
                    if (payload.options.isNotEmpty()) {
                        return@runCatching payload.options
                    }
                    primaryErr = IOException("Official eCourts returned 0 court complexes.")
                } catch (e: Exception) {
                    primaryErr = e
                    Log.w(TAG, "Primary WebView fetchComplexes failed for dist=$distCode: ${e.message}")
                }
            }

            // Fallback to serialized direct HTTP
            try {
                ensureBootstrappedHttp(tier)
                val body = postDistrictAjaxHttp(
                    endpoint = "?p=casestatus/fillcomplex",
                    params = mapOf("state_code" to stateCode, "dist_code" to distCode)
                )
                val html = extractDropdownHtmlOrThrow(body, "complex_list", "data_list", "con", "html")
                val list = ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = false)
                if (list.isNotEmpty()) return@runCatching list
            } catch (e: Exception) {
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
        runCatching {
            var primaryErr: Throwable? = null
            val bridge = webViewBridge
            if (bridge != null) {
                try {
                    val payload = runDropdownWithSessionRecovery(tier) {
                        bridge.fetchCauseListCourts(tier, stateCode, distCode, complexRawCode)
                    }
                    absorbBridgeCookiesAndToken(tier, payload.appToken, payload.cookieHeader)
                    if (payload.options.any { !it.isHeader }) {
                        return@runCatching payload.options
                    }
                    primaryErr = IOException("Official eCourts returned 0 court/judge names for this complex.")
                } catch (e: Exception) {
                    primaryErr = e
                    Log.w(TAG, "Primary WebView fetchCauseListCourts failed: ${e.message}")
                }
            }

            // Fallback to serialized direct HTTP
            val (complexCode, estCode) = parseComplexRawCode(complexRawCode)
            try {
                ensureBootstrappedHttp(tier)
                val list = if (tier == CourtTier.DISTRICT_COURT) {
                    val body = postDistrictAjaxHttp(
                        endpoint = "?p=cause_list/fillCauseList",
                        params = mapOf(
                            "state_code" to stateCode,
                            "dist_code" to distCode,
                            "court_complex_code" to complexCode,
                            "est_code" to estCode,
                            "search_act" to "undefined"
                        )
                    )
                    val html = extractDropdownHtmlOrThrow(body, "cause_list", "court_list", "data_list", "con", "html")
                    ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = true)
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
                if (list.any { !it.isHeader }) return@runCatching list
            } catch (e: Exception) {
                Log.w(TAG, "HTTP fallback fetchCauseListCourts failed: ${e.message}")
                if (primaryErr == null) primaryErr = e
            }

            throw primaryErr ?: IOException("Could not load court/judge names from official eCourts server. Tap Retry Sync.")
        }
    }

    suspend fun fetchCaseTypes(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        complexRawCode: String
    ): Result<List<ECourtsOption>> = withContext(Dispatchers.IO) {
        runCatching {
            val (complexCode, estCode) = parseComplexRawCode(complexRawCode)
            val bridge = webViewBridge
            if (bridge != null) {
                try {
                    val payload = if (tier == CourtTier.DISTRICT_COURT) {
                        bridge.fetchDistrictAjaxViaWebView(
                            endpoint = "?p=casestatus/fillCaseType",
                            params = mapOf(
                                "state_code" to stateCode,
                                "dist_code" to distCode,
                                "court_complex_code" to complexCode,
                                "est_code" to estCode,
                                "search_type" to "c_no"
                            ),
                            includeHeaders = false
                        )
                    } else {
                        bridge.fetchHighCourtAjaxViaWebView(
                            params = mapOf(
                                "action_code" to "fillCaseType",
                                "state_code" to stateCode,
                                "court_code" to distCode
                            ),
                            includeHeaders = false
                        )
                    }
                    absorbBridgeCookiesAndToken(tier, payload.appToken, payload.cookieHeader)
                    if (payload.options.isNotEmpty()) return@runCatching payload.options
                } catch (e: Exception) {
                    Log.w(TAG, "Primary WebView fetchCaseTypes failed: ${e.message}")
                }
            }

            try {
                ensureBootstrappedHttp(tier)
                val list = if (tier == CourtTier.DISTRICT_COURT) {
                    val body = postDistrictAjaxHttp(
                        endpoint = "?p=casestatus/fillCaseType",
                        params = mapOf(
                            "state_code" to stateCode,
                            "dist_code" to distCode,
                            "court_complex_code" to complexCode,
                            "est_code" to estCode,
                            "search_type" to "c_no"
                        )
                    )
                    val html = extractDropdownHtmlOrThrow(body, "casetype_list", "case_type_list", "data_list", "con")
                    ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = false)
                } else {
                    val body = postHighCourtAjaxHttp(
                        params = mapOf(
                            "action_code" to "fillCaseType",
                            "state_code" to stateCode,
                            "court_code" to distCode
                        )
                    )
                    ECourtsHtmlParser.parseHighCourtOptionResponse(body, includeHeaders = false)
                }
                return@runCatching list
            } catch (e: Exception) {
                Log.w(TAG, "HTTP fallback fetchCaseTypes failed: ${e.message}")
            }
            emptyList()
        }
    }

    suspend fun fetchPoliceStations(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        complexRawCode: String
    ): Result<List<ECourtsOption>> = withContext(Dispatchers.IO) {
        runCatching {
            if (tier == CourtTier.HIGH_COURT) return@runCatching emptyList()
            val (complexCode, estCode) = parseComplexRawCode(complexRawCode)
            val bridge = webViewBridge
            if (bridge != null) {
                try {
                    val payload = bridge.fetchDistrictAjaxViaWebView(
                        endpoint = "?p=casestatus/fillPoliceStation",
                        params = mapOf(
                            "state_code" to stateCode,
                            "dist_code" to distCode,
                            "court_complex_code" to complexCode,
                            "est_code" to estCode
                        ),
                        includeHeaders = false
                    )
                    absorbBridgeCookiesAndToken(tier, payload.appToken, payload.cookieHeader)
                    if (payload.options.isNotEmpty()) return@runCatching payload.options
                } catch (e: Exception) {
                    Log.w(TAG, "Primary WebView fetchPoliceStations failed: ${e.message}")
                }
            }

            try {
                ensureBootstrappedHttp(tier)
                val body = postDistrictAjaxHttp(
                    endpoint = "?p=casestatus/fillPoliceStation",
                    params = mapOf(
                        "state_code" to stateCode,
                        "dist_code" to distCode,
                        "court_complex_code" to complexCode,
                        "est_code" to estCode
                    )
                )
                val html = extractDropdownHtmlOrThrow(body, "police_st_list", "police_station_list", "data_list", "con")
                return@runCatching ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = false)
            } catch (e: Exception) {
                Log.w(TAG, "HTTP fallback fetchPoliceStations failed: ${e.message}")
            }
            emptyList()
        }
    }

    suspend fun fetchActs(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        complexRawCode: String,
        searchText: String = ""
    ): Result<List<ECourtsOption>> = withContext(Dispatchers.IO) {
        runCatching {
            if (tier == CourtTier.HIGH_COURT) return@runCatching emptyList()
            val (complexCode, estCode) = parseComplexRawCode(complexRawCode)
            val bridge = webViewBridge
            if (bridge != null) {
                try {
                    val payload = bridge.fetchDistrictAjaxViaWebView(
                        endpoint = "?p=casestatus/fillActType",
                        params = mapOf(
                            "state_code" to stateCode,
                            "dist_code" to distCode,
                            "court_complex_code" to complexCode,
                            "est_code" to estCode,
                            "search_act" to searchText
                        ),
                        includeHeaders = false
                    )
                    absorbBridgeCookiesAndToken(tier, payload.appToken, payload.cookieHeader)
                    if (payload.options.isNotEmpty()) return@runCatching payload.options
                } catch (e: Exception) {
                    Log.w(TAG, "Primary WebView fetchActs failed: ${e.message}")
                }
            }

            try {
                ensureBootstrappedHttp(tier)
                val body = postDistrictAjaxHttp(
                    endpoint = "?p=casestatus/fillActType",
                    params = mapOf(
                        "state_code" to stateCode,
                        "dist_code" to distCode,
                        "court_complex_code" to complexCode,
                        "est_code" to estCode,
                        "search_act" to searchText
                    )
                )
                val html = extractDropdownHtmlOrThrow(body, "act_list", "data_list", "con")
                return@runCatching ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = false)
            } catch (e: Exception) {
                Log.w(TAG, "HTTP fallback fetchActs failed: ${e.message}")
            }
            emptyList()
        }
    }

    suspend fun fetchCaptchaBitmap(tier: CourtTier): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val session = sessionFor(tier)
            var primaryErr: Throwable? = null

            // Primary: capture CAPTCHA inside the exact same headless Chromium session
            val bridge = webViewBridge
            if (bridge != null) {
                try {
                    val payload = bridge.fetchCaptchaBytes(tier)
                    absorbBridgeCookiesAndToken(tier, payload.appToken, payload.cookieHeader)
                    val bitmap = BitmapFactory.decodeByteArray(payload.bytes, 0, payload.bytes.size)
                    if (bitmap != null) {
                        session.lastCaptchaFromWebView = true
                        return@runCatching bitmap
                    }
                    primaryErr = IOException("Could not decode CAPTCHA bitmap from browser session.")
                } catch (e: Exception) {
                    primaryErr = e
                    Log.w(TAG, "Primary WebView CAPTCHA fetch failed: ${e.message}")
                }
            }

            // Fallback: serialized direct HTTP CAPTCHA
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
                var lastError: Throwable? = primaryErr
                for (url in candidateUrls) {
                    try {
                        val bytes = executeGetBytes(session, url)
                        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (bitmap != null) {
                            session.lastCaptchaFromWebView = false
                            return@runCatching bitmap
                        }
                    } catch (e: Exception) {
                        lastError = e
                        Log.w(TAG, "HTTP CAPTCHA attempt failed for $url: ${e.message}")
                    }
                }
                throw lastError ?: IOException("Could not decode live CAPTCHA image from eCourts server.")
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
            val displayDate = IndianCourtDirectory.formatIsoToDisplayDate(dateIso)
            val cicri = if (listType == CauseListType.CRIMINAL) "cri" else "civ"

            if (tier == CourtTier.DISTRICT_COURT) {
                val (complexCode, estCode) = parseComplexRawCode(complexRawCode)
                val params = mapOf(
                    "CL_court_no" to courtCode,
                    "causelist_date" to displayDate,
                    "cause_list_captcha_code" to captchaCode.trim(),
                    "court_name_txt" to courtLabel,
                    "state_code" to stateCode,
                    "dist_code" to distCode,
                    "court_complex_code" to complexCode,
                    "est_code" to estCode,
                    "cicri" to cicri,
                    "selprevdays" to "0"
                )
                val raw = submitDistrictPayload(
                    endpoint = "?p=cause_list/submitCauseList",
                    params = params,
                    preferWebView = session.lastCaptchaFromWebView || webViewBridge != null
                )
                val html = unwrapAjaxResponseOrThrow(raw, "case_data", "data_list", "con", "html")
                ECourtsHtmlParser.parseCauseListHtml(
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
            } else {
                val params = mapOf(
                    "action_code" to "showCauseList",
                    "state_code" to stateCode,
                    "court_code" to distCode,
                    "causelist_dt" to displayDate,
                    "court_no" to courtCode,
                    "flag" to cicri,
                    "captcha" to captchaCode.trim()
                )
                val raw = submitHighCourtPayload(
                    params = params,
                    preferWebView = session.lastCaptchaFromWebView || webViewBridge != null
                )
                val html = unwrapAjaxResponseOrThrow(raw, "case_data", "con", "data_list", "html")
                ECourtsHtmlParser.parseCauseListHtml(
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
        captchaCode: String
    ): Result<LiveCaseStatusOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val session = sessionFor(params.courtTier)
            val captcha = captchaCode.trim()
            val statusFlag = when (params.statusFilter) {
                CaseStatusFilter.PENDING -> "Pending"
                CaseStatusFilter.DISPOSED -> "Disposed"
                CaseStatusFilter.BOTH -> "Both"
            }

            if (params.courtTier == CourtTier.DISTRICT_COURT) {
                val (complexCode, estCode) = parseComplexRawCode(complexRawCode)
                val common = linkedMapOf(
                    "state_code" to stateCode,
                    "dist_code" to distCode,
                    "court_complex_code" to complexCode,
                    "est_code" to estCode
                )

                val (endpoint, payload) = when (params.mode) {
                    // Official eCourts India v6 CNR lookup endpoint
                    CaseSearchMode.CNR_NUMBER -> "?p=cnr_status/searchByCNR" to linkedMapOf(
                        "cino" to params.query.trim().uppercase(),
                        "fcaptcha_code" to captcha
                    )

                    CaseSearchMode.CASE_NUMBER -> "?p=casestatus/submitCaseNo" to (common + mapOf(
                        "case_type" to caseTypeCode,
                        "search_case_no" to params.query.trim(),
                        "rgyear" to params.year.trim(),
                        "case_captcha_code" to captcha
                    ))

                    CaseSearchMode.PARTY_NAME -> "?p=casestatus/submitPartyName" to (common + mapOf(
                        "petres_name" to params.query.trim(),
                        "rgyearP" to params.year.trim(),
                        "f" to statusFlag,
                        "fcaptcha_code" to captcha
                    ))

                    CaseSearchMode.FILING_NUMBER -> "?p=casestatus/submitFilingNo" to (common + mapOf(
                        "filing_no" to params.query.trim(),
                        "filyear" to params.year.trim(),
                        "file_captcha_code" to captcha
                    ))

                    CaseSearchMode.FIR_NUMBER -> "?p=casestatus/submitFirNo" to (common + mapOf(
                        "police_st_code" to policeStationCode,
                        "fir_no" to params.query.trim(),
                        "firyear" to params.year.trim(),
                        "f" to statusFlag,
                        "fir_captcha_code" to captcha
                    ))

                    CaseSearchMode.ADVOCATE -> {
                        val advMode = when (params.advocateSearchBy) {
                            AdvocateSearchBy.ADVOCATE_NAME -> "1"
                            AdvocateSearchBy.BAR_CODE -> "2"
                            AdvocateSearchBy.DATE_CASE_LIST -> "3"
                        }
                        "?p=casestatus/submitAdvName" to (common + mapOf(
                            "radAdvt" to advMode,
                            "advocate_name" to if (params.advocateSearchBy == AdvocateSearchBy.ADVOCATE_NAME) params.query.trim() else "",
                            "adv_bar_code" to if (params.advocateSearchBy == AdvocateSearchBy.BAR_CODE) params.query.trim() else "",
                            "adv_date" to if (params.advocateSearchBy == AdvocateSearchBy.DATE_CASE_LIST) params.advocateDateIso.trim() else "",
                            "f" to statusFlag,
                            "adv_captcha_code" to captcha
                        ))
                    }

                    CaseSearchMode.ACT -> "?p=casestatus/submitAct" to (common + mapOf(
                        "actcode" to actCode,
                        "under_sec" to params.underSection.trim(),
                        "f" to statusFlag,
                        "act_captcha_code" to captcha
                    ))

                    CaseSearchMode.CASE_TYPE -> "?p=casestatus/submitCaseType" to (common + mapOf(
                        "case_type" to caseTypeCode,
                        "search_year" to params.year.trim(),
                        "f" to statusFlag,
                        "ct_captcha_code" to captcha
                    ))

                    CaseSearchMode.CAVEAT -> {
                        val cavFlag = when (params.caveatSearchType) {
                            CaveatSearchType.ANYWHERE -> "anywhere"
                            CaveatSearchType.STARTING_WITH -> "start"
                            CaveatSearchType.SUBORDINATE_COURT -> "subcourt"
                            CaveatSearchType.CAVEAT_NUMBER -> "cavno"
                        }
                        "?p=casestatus/submitCaveat" to (common + mapOf(
                            "caveat_search_type" to cavFlag,
                            "caveator_name" to params.query.trim(),
                            "caveatee_name" to params.caveatee.trim(),
                            "cav_captcha_code" to captcha
                        ))
                    }

                    CaseSearchMode.PRE_TRIAL_APPLICATION -> {
                        val ptCode = when (params.preTrialType) {
                            PreTrialType.REMAND -> "R"
                            PreTrialType.BAIL -> "B"
                            PreTrialType.APPLICATION -> "A"
                        }
                        "?p=casestatus/submitPreTrial" to (common + mapOf(
                            "police_st_code" to policeStationCode,
                            "fir_type" to params.firType.label,
                            "fir_no" to params.query.trim(),
                            "firyear" to params.year.trim(),
                            "pre_trial_type" to ptCode,
                            "pt_captcha_code" to captcha
                        ))
                    }
                }

                val raw = submitDistrictPayload(
                    endpoint = endpoint,
                    params = payload,
                    preferWebView = session.lastCaptchaFromWebView || webViewBridge != null
                )
                val html = unwrapAjaxResponseOrThrow(raw, "casetype_list", "case_data", "data_list", "con", "html")

                if (params.mode == CaseSearchMode.CNR_NUMBER ||
                    (html.contains("Case Details", true) && html.contains("CNR Number", true) && !html.contains("viewHistory(", true))
                ) {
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
                    complexCode = complexCode
                )
                LiveCaseStatusOutcome(records = records)
            } else {
                // High Court live search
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
                val raw = submitHighCourtPayload(
                    params = hcParams,
                    preferWebView = session.lastCaptchaFromWebView || webViewBridge != null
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
            val html = if (args.tier == CourtTier.DISTRICT_COURT) {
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
                val raw = submitDistrictPayload(
                    endpoint = "?p=home/viewHistory",
                    params = params,
                    preferWebView = webViewBridge != null
                )
                unwrapAjaxResponseOrThrow(raw, "data_list", "case_data", "con", "html")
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

            ECourtsHtmlParser.parseFullCaseHistoryHtml(
                html = html,
                tier = args.tier,
                state = state,
                district = district,
                courtComplex = courtComplex,
                fallbackCaseNumber = fallbackCaseNumber,
                fallbackCnr = args.cino
            )
        }
    }

    suspend fun downloadOfficialOrderPdf(
        tier: CourtTier,
        order: InterimOrderEntry
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val session = sessionFor(tier)
            val bridge = webViewBridge

            // 1. Direct PDF href if present
            val directHref = order.livePdfUrl?.trim()
            if (!directHref.isNullOrBlank()) {
                val resolvedUrl = if (directHref.startsWith("http", ignoreCase = true)) {
                    directHref
                } else {
                    session.baseUrl + directHref.removePrefix("/")
                }
                if (bridge != null) {
                    val bin = runCatching { bridge.fetchBinaryViaWebView(tier, resolvedUrl) }.getOrNull()
                    if (bin != null && looksLikePdf(bin.bytes)) return@runCatching bin.bytes
                }
                val bytes = session.mutex.withLock { executeGetBytes(session, resolvedUrl) }
                if (looksLikePdf(bytes)) return@runCatching bytes
            }

            // 2. Official eCourts display_pdf AJAX endpoint
            if (tier == CourtTier.DISTRICT_COURT && order.livePdfParams.isNotEmpty()) {
                val params = linkedMapOf<String, String>()
                order.livePdfParams.forEach { (k, v) ->
                    if (!k.startsWith("arg")) params[k] = v
                }
                if (params.isEmpty()) {
                    order.livePdfParams["arg0"]?.let { params["normal_v"] = it }
                    order.livePdfParams["arg1"]?.let { params["case_val"] = it }
                    order.livePdfParams["arg2"]?.let { params["court_code"] = it }
                    order.livePdfParams["arg3"]?.let { params["filename"] = it }
                    order.livePdfParams["arg4"]?.let { params["appFlag"] = it }
                }
                val response = submitDistrictPayload(
                    endpoint = "?p=home/display_pdf",
                    params = params,
                    preferWebView = bridge != null
                )
                val trimmed = response.trim()
                if (trimmed.startsWith("{")) {
                    val json = JSONObject(trimmed)
                    updateTokenFromJson(session, json)
                    val orderPath = json.optString("order").ifBlank { json.optString("pdf_url") }
                    if (orderPath.isNotBlank()) {
                        val fullUrl = if (orderPath.startsWith("http", true)) {
                            orderPath
                        } else {
                            DC_BASE + orderPath.removePrefix("/")
                        }
                        if (bridge != null) {
                            val bin = runCatching { bridge.fetchBinaryViaWebView(tier, fullUrl) }.getOrNull()
                            if (bin != null && looksLikePdf(bin.bytes)) return@runCatching bin.bytes
                        }
                        val pdfBytes = session.mutex.withLock { executeGetBytes(session, fullUrl) }
                        if (looksLikePdf(pdfBytes)) return@runCatching pdfBytes
                    }
                }
            }

            throw IOException("Official server PDF link was unavailable for this order.")
        }
    }

    private suspend fun runDropdownWithSessionRecovery(
        tier: CourtTier,
        block: suspend () -> WebViewDropdownPayload
    ): WebViewDropdownPayload {
        return try {
            block()
        } catch (e: Exception) {
            val msg = e.message.orEmpty().lowercase()
            if (webViewBridge != null && ("invalid request" in msg || "session expired" in msg)) {
                Log.w(TAG, "Dropdown session expired on ${tier.label}; resetting WebView session once.")
                webViewBridge.resetSession(tier)
                block()
            } else {
                throw e
            }
        }
    }

    private suspend fun submitDistrictPayload(
        endpoint: String,
        params: Map<String, String>,
        preferWebView: Boolean
    ): String {
        val bridge = webViewBridge
        if (preferWebView && bridge != null) {
            val res = bridge.postDistrictRawViaWebView(endpoint, params)
            absorbBridgeCookiesAndToken(CourtTier.DISTRICT_COURT, res.appToken, res.cookieHeader)
            val lower = res.rawText.lowercase()
            if ("invalid request" in lower || "session expired" in lower) {
                // Re-sync the session cleanly for the next CAPTCHA refresh, and throw a clear message
                runCatching { bridge.resetSession(CourtTier.DISTRICT_COURT) }
                throw IOException("eCourts session refreshed after token reset. Please enter the new CAPTCHA and submit again.")
            }
            return res.rawText
        }
        ensureBootstrappedHttp(CourtTier.DISTRICT_COURT)
        return postDistrictAjaxHttp(endpoint = endpoint, params = params, allowRetryOnSessionError = false)
    }

    private suspend fun submitHighCourtPayload(
        params: Map<String, String>,
        preferWebView: Boolean
    ): String {
        val bridge = webViewBridge
        if (preferWebView && bridge != null) {
            val res = bridge.postHighCourtRawViaWebView(params)
            absorbBridgeCookiesAndToken(CourtTier.HIGH_COURT, res.appToken, res.cookieHeader)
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

    private suspend fun bootstrapSessionHttp(tier: CourtTier, force: Boolean) {
        val session = sessionFor(tier)
        session.mutex.withLock {
            if (!force && session.bootstrapped && (tier == CourtTier.HIGH_COURT || session.appToken.isNotBlank())) {
                return
            }
            val url = if (tier == CourtTier.DISTRICT_COURT) {
                "${DC_BASE}?p=cause_list/"
            } else {
                "${HC_BASE}main.php"
            }
            val html = executeGetString(session, url)
            var token = ECourtsHtmlParser.extractAppToken(html)
            if (tier == CourtTier.DISTRICT_COURT && token.isNullOrBlank()) {
                val csHtml = runCatching { executeGetString(session, "${DC_BASE}?p=casestatus/index") }.getOrDefault("")
                token = ECourtsHtmlParser.extractAppToken(csHtml)
            }
            if (!token.isNullOrBlank()) {
                session.appToken = token
            }
            val selectHtml = ECourtsHtmlParser.extractSelectBlockById(html, "sess_state_code")
                .ifBlank { ECourtsHtmlParser.extractSelectBlockById(html, "state_code") }
            val states = ECourtsHtmlParser.parseSelectOptions(selectHtml, includeHeaders = false)
            if (states.isNotEmpty()) {
                session.cachedStates = states
            }
            session.bootstrapped = true
            Log.d(
                TAG,
                "HTTP Bootstrapped ${tier.label}: ${states.size} states, tokenPresent=${session.appToken.isNotBlank()}, cookies=${session.cookies.keys}"
            )
        }
    }

    private suspend fun postDistrictAjaxHttp(
        endpoint: String,
        params: Map<String, String>,
        allowRetryOnSessionError: Boolean = true
    ): String {
        val session = dcSession
        val response = session.mutex.withLock {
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
                referer = "${DC_BASE}?p=cause_list/"
            )
            ECourtsHtmlParser.extractAppToken(resp)?.let { fresh ->
                session.appToken = fresh
            }
            resp
        }

        val lower = response.lowercase()
        if (allowRetryOnSessionError && ("invalid request" in lower || "session expired" in lower)) {
            Log.w(TAG, "District HTTP session expired on $endpoint — re-bootstrapping once.")
            bootstrapSessionHttp(CourtTier.DISTRICT_COURT, force = true)
            return postDistrictAjaxHttp(endpoint, params, allowRetryOnSessionError = false)
        }
        return response
    }

    private suspend fun postHighCourtAjaxHttp(params: Map<String, String>): String {
        val session = hcSession
        return session.mutex.withLock {
            val fullParams = linkedMapOf<String, String>().apply {
                putAll(params)
                put("ajax_req", "true")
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
        val trimmed = raw.trim()
        if (trimmed.isBlank()) {
            throw IOException("Official eCourts returned an empty dropdown response.")
        }
        if (!trimmed.startsWith("{")) {
            val lower = trimmed.lowercase()
            if ("invalid request" in lower || "session expired" in lower) {
                throw IOException("eCourts session expired (Invalid Request).")
            }
            return trimmed
        }
        val json = runCatching { JSONObject(trimmed) }.getOrNull() ?: return trimmed
        updateTokenFromJson(dcSession, json)

        for (key in keys) {
            val value = json.optString(key)
            if (value.isNotBlank()) return value
        }
        val keyIter = json.keys()
        while (keyIter.hasNext()) {
            val k = keyIter.next()
            val v = json.optString(k)
            if (v.contains("<option", ignoreCase = true)) {
                return v
            }
        }
        val errormsg = json.optString("errormsg").ifBlank { json.optString("error") }.trim()
        if (errormsg.isNotBlank()) {
            throw IOException(ECourtsHtmlParser.unescapeInline(errormsg))
        }
        if (json.optInt("status", 1) == 0) {
            throw IOException("eCourts server rejected the dropdown request (status=0).")
        }
        return trimmed
    }

    private fun unwrapAjaxResponseOrThrow(raw: String, vararg dataKeys: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) {
            throw IOException("Official eCourts returned an empty response. Please refresh CAPTCHA and try again.")
        }
        if (!trimmed.startsWith("{")) {
            checkPlainTextServerError(trimmed)
            return trimmed
        }
        val json = JSONObject(trimmed)
        updateTokenFromJson(dcSession, json)

        val errormsg = json.optString("errormsg").ifBlank { json.optString("error") }.trim()
        val status = json.optInt("status", 1)
        val dataHtml = dataKeys.firstNotNullOfOrNull { key ->
            json.optString(key).takeIf { it.isNotBlank() }
        }.orEmpty()

        if (errormsg.isNotBlank() && (status == 0 || dataHtml.isBlank())) {
            val cleaned = ECourtsHtmlParser.unescapeInline(errormsg)
            checkPlainTextServerError(cleaned)
            throw IOException(cleaned)
        }
        if (status == 0 && dataHtml.isBlank()) {
            throw IOException("Official eCourts rejected the request. Please verify the CAPTCHA code and try again.")
        }
        checkPlainTextServerError(dataHtml)
        return dataHtml
    }

    private fun checkPlainTextServerError(text: String) {
        val lower = text.lowercase()
        when {
            "invalid captcha" in lower || "captcha does not match" in lower || "wrong captcha" in lower ->
                throw IOException("Invalid CAPTCHA code. Please enter the refreshed CAPTCHA and try again.")
            "invalid request" in lower ->
                throw IOException("eCourts session expired. Please enter the refreshed CAPTCHA and try again.")
            "record not found" in lower && !lower.contains("<tr") ->
                throw IOException("No records found on official eCourts server for this selection.")
            "this case code does not exists" in lower || "does not exist" in lower ->
                throw IOException("No case found matching that CNR number on official eCourts.")
        }
    }

    private fun updateTokenFromJson(session: TierSession, json: JSONObject) {
        val token = json.optString("app_token").trim()
        if (token.isNotBlank()) {
            session.appToken = token
        }
    }

    /**
     * Parses District Court `<option value="complexCode@estCodes@flag">` codes.
     * When the 3rd flag is `N` (no separate establishment selection), eCourts v6 expects
     * `est_code = "null"`.
     */
    private fun parseComplexRawCode(rawCode: String): Pair<String, String> {
        val parts = rawCode.split("@")
        val complexCode = parts.getOrElse(0) { rawCode }.trim()
        val estPart = parts.getOrElse(1) { "" }.trim()
        val flag = parts.getOrElse(2) { "" }.trim().uppercase()
        val estCode = if (flag == "N" || estPart.isBlank()) "null" else estPart
        return complexCode to estCode
    }

    private fun executeGetString(session: TierSession, urlString: String): String {
        val bytes = executeGetBytes(session, urlString)
        return String(bytes, StandardCharsets.UTF_8)
    }

    private fun executeGetBytes(session: TierSession, urlString: String): ByteArray {
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "*/*")
            setRequestProperty("Accept-Language", "en-IN,en;q=0.9")
            setRequestProperty("Referer", session.baseUrl)
            attachCookies(session, this)
        }
        return try {
            val code = conn.responseCode
            storeCookies(session, conn)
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
        referer: String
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
