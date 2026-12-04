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
 * Real-time HTTP session client connected directly to official Indian Government eCourts servers:
 *  - District Courts: https://services.ecourts.gov.in/ecourtindia_v6/
 *  - High Courts: https://hcservices.ecourts.gov.in/hcservices/
 *
 * Maintains live cookies (`PHPSESSID` / `SERVICES_SESSID`) and rolling `app_token` CSRF tokens
 * per court tier so all dropdown rosters, CAPTCHAs, cause lists, case status queries, case history
 * sheets, and signed PDF orders stay 100% synchronized with live government servers.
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
    }

    private val dcSession = TierSession(DC_BASE)
    private val hcSession = TierSession(HC_BASE)

    private fun sessionFor(tier: CourtTier): TierSession =
        if (tier == CourtTier.HIGH_COURT) hcSession else dcSession

    fun release() {
        webViewBridge?.destroy()
    }

    private fun absorbBridgeSession(tier: CourtTier, payload: WebViewDropdownPayload) {
        val session = sessionFor(tier)
        if (payload.appToken.isNotBlank()) {
            session.appToken = payload.appToken
        }
        if (payload.cookieHeader.isNotBlank()) {
            payload.cookieHeader.split(";").forEach { pair ->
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
                var nativeErr: Throwable? = null
                try {
                    bootstrapSession(tier, force = true)
                    if (session.cachedStates.isNotEmpty()) {
                        return@runCatching session.cachedStates
                    }
                } catch (e: Exception) {
                    nativeErr = e
                    Log.w(TAG, "Native bootstrap failed for ${tier.label}: ${e.message}")
                }

                // Fallback to headless WebView Chromium session
                val bridge = webViewBridge
                if (bridge != null) {
                    val payload = bridge.fetchStates(tier, forceReload = true)
                    absorbBridgeSession(tier, payload)
                    if (payload.options.isNotEmpty()) {
                        session.cachedStates = payload.options
                        session.bootstrapped = true
                        return@runCatching payload.options
                    }
                }
                throw nativeErr ?: IOException("Official eCourts server returned an empty state list. Please tap Refresh.")
            }
        }

    suspend fun fetchDistricts(tier: CourtTier, stateCode: String): Result<List<ECourtsOption>> =
        withContext(Dispatchers.IO) {
            runCatching {
                var nativeErr: Throwable? = null
                try {
                    ensureBootstrapped(tier)
                    val list = if (tier == CourtTier.DISTRICT_COURT) {
                        val body = postDistrictAjax(
                            endpoint = "?p=casestatus/fillDistrict",
                            params = mapOf("state_code" to stateCode)
                        )
                        val html = extractDropdownHtmlOrThrow(body, "dist_list", "district_list", "data_list", "con", "html")
                        ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = false)
                    } else {
                        val body = postHighCourtAjax(
                            params = mapOf(
                                "action_code" to "fillBench",
                                "state_code" to stateCode
                            )
                        )
                        ECourtsHtmlParser.parseHighCourtOptionResponse(body, includeHeaders = false)
                    }
                    if (list.isNotEmpty()) return@runCatching list
                    nativeErr = IOException("Official eCourts returned 0 districts via direct HTTP.")
                } catch (e: Exception) {
                    nativeErr = e
                    Log.w(TAG, "Native fetchDistricts failed for state=$stateCode: ${e.message}")
                }

                // Automatic Headless WebView Fallback
                val bridge = webViewBridge
                if (bridge != null) {
                    val payload = bridge.fetchDistricts(tier, stateCode)
                    absorbBridgeSession(tier, payload)
                    if (payload.options.isNotEmpty()) {
                        return@runCatching payload.options
                    }
                }
                throw nativeErr ?: IOException("Could not load districts from official eCourts server. Tap Retry Sync.")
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
            var nativeErr: Throwable? = null
            try {
                ensureBootstrapped(tier)
                val body = postDistrictAjax(
                    endpoint = "?p=casestatus/fillcomplex",
                    params = mapOf(
                        "state_code" to stateCode,
                        "dist_code" to distCode
                    )
                )
                val html = extractDropdownHtmlOrThrow(body, "complex_list", "data_list", "con", "html")
                val list = ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = false)
                if (list.isNotEmpty()) return@runCatching list
                nativeErr = IOException("Official eCourts returned 0 court complexes via direct HTTP.")
            } catch (e: Exception) {
                nativeErr = e
                Log.w(TAG, "Native fetchComplexes failed for dist=$distCode: ${e.message}")
            }

            val bridge = webViewBridge
            if (bridge != null) {
                val payload = bridge.fetchComplexes(tier, stateCode, distCode)
                absorbBridgeSession(tier, payload)
                if (payload.options.isNotEmpty()) {
                    return@runCatching payload.options
                }
            }
            throw nativeErr ?: IOException("Could not load court complexes from official eCourts server. Tap Retry Sync.")
        }
    }

    suspend fun fetchCauseListCourts(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        complexRawCode: String
    ): Result<List<ECourtsOption>> = withContext(Dispatchers.IO) {
        runCatching {
            var nativeErr: Throwable? = null
            val (complexCode, estCode) = parseComplexRawCode(complexRawCode)
            try {
                ensureBootstrapped(tier)
                val list = if (tier == CourtTier.DISTRICT_COURT) {
                    val body = postDistrictAjax(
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
                    val body = postHighCourtAjax(
                        params = mapOf(
                            "action_code" to "fillCauselist",
                            "state_code" to stateCode,
                            "court_code" to distCode
                        )
                    )
                    ECourtsHtmlParser.parseHighCourtOptionResponse(body, includeHeaders = true)
                }
                if (list.any { !it.isHeader }) return@runCatching list
                nativeErr = IOException("Official eCourts returned 0 courts/judges via direct HTTP.")
            } catch (e: Exception) {
                nativeErr = e
                Log.w(TAG, "Native fetchCauseListCourts failed: ${e.message}")
            }

            val bridge = webViewBridge
            if (bridge != null) {
                val payload = if (tier == CourtTier.DISTRICT_COURT) {
                    bridge.fetchDistrictAjaxViaWebView(
                        endpoint = "?p=cause_list/fillCauseList",
                        params = mapOf(
                            "state_code" to stateCode,
                            "dist_code" to distCode,
                            "court_complex_code" to complexCode,
                            "est_code" to estCode,
                            "search_act" to "undefined"
                        ),
                        includeHeaders = true
                    )
                } else {
                    bridge.fetchHighCourtAjaxViaWebView(
                        params = mapOf(
                            "action_code" to "fillCauselist",
                            "state_code" to stateCode,
                            "court_code" to distCode
                        ),
                        includeHeaders = true
                    )
                }
                absorbBridgeSession(tier, payload)
                if (payload.options.any { !it.isHeader }) {
                    return@runCatching payload.options
                }
            }
            throw nativeErr ?: IOException("Could not load courts/judges from official eCourts server.")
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
            try {
                ensureBootstrapped(tier)
                val list = if (tier == CourtTier.DISTRICT_COURT) {
                    val body = postDistrictAjax(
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
                    val body = postHighCourtAjax(
                        params = mapOf(
                            "action_code" to "fillCaseType",
                            "state_code" to stateCode,
                            "court_code" to distCode
                        )
                    )
                    ECourtsHtmlParser.parseHighCourtOptionResponse(body, includeHeaders = false)
                }
                if (list.isNotEmpty()) return@runCatching list
            } catch (e: Exception) {
                Log.w(TAG, "Native fetchCaseTypes failed: ${e.message}")
            }

            val bridge = webViewBridge
            if (bridge != null) {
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
                absorbBridgeSession(tier, payload)
                return@runCatching payload.options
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
            try {
                ensureBootstrapped(tier)
                val body = postDistrictAjax(
                    endpoint = "?p=casestatus/fillPoliceStation",
                    params = mapOf(
                        "state_code" to stateCode,
                        "dist_code" to distCode,
                        "court_complex_code" to complexCode,
                        "est_code" to estCode
                    )
                )
                val html = extractDropdownHtmlOrThrow(body, "police_st_list", "police_station_list", "data_list", "con")
                val list = ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = false)
                if (list.isNotEmpty()) return@runCatching list
            } catch (e: Exception) {
                Log.w(TAG, "Native fetchPoliceStations failed: ${e.message}")
            }

            val bridge = webViewBridge
            if (bridge != null) {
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
                absorbBridgeSession(tier, payload)
                return@runCatching payload.options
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
            try {
                ensureBootstrapped(tier)
                val body = postDistrictAjax(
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
                val list = ECourtsHtmlParser.parseSelectOptions(html, includeHeaders = false)
                if (list.isNotEmpty()) return@runCatching list
            } catch (e: Exception) {
                Log.w(TAG, "Native fetchActs failed: ${e.message}")
            }

            val bridge = webViewBridge
            if (bridge != null) {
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
                absorbBridgeSession(tier, payload)
                return@runCatching payload.options
            }
            emptyList()
        }
    }

    suspend fun fetchCaptchaBitmap(tier: CourtTier): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            ensureBootstrapped(tier)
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

            var lastError: Exception? = null
            for (url in candidateUrls) {
                try {
                    val bytes = executeGetBytes(sessionFor(tier), url)
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bitmap != null) {
                        return@runCatching bitmap
                    }
                } catch (e: Exception) {
                    lastError = e
                    Log.w(TAG, "CAPTCHA attempt failed for $url: ${e.message}")
                }
            }
            throw lastError ?: IOException("Could not decode live CAPTCHA image from eCourts server.")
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
            ensureBootstrapped(tier)
            val displayDate = IndianCourtDirectory.formatIsoToDisplayDate(dateIso)
            val cicri = if (listType == CauseListType.CRIMINAL) "cri" else "civ"

            if (tier == CourtTier.DISTRICT_COURT) {
                val (complexCode, estCode) = parseComplexRawCode(complexRawCode)
                val raw = postDistrictAjax(
                    endpoint = "?p=cause_list/submitCauseList",
                    params = mapOf(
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
                )
                val html = unwrapAjaxResponseOrThrow(raw, "case_data", "data_list")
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
                val raw = postHighCourtAjax(
                    params = mapOf(
                        "action_code" to "showCauseList",
                        "state_code" to stateCode,
                        "court_code" to distCode,
                        "causelist_dt" to displayDate,
                        "court_no" to courtCode,
                        "flag" to cicri,
                        "captcha" to captchaCode.trim()
                    )
                )
                val html = unwrapAjaxResponseOrThrow(raw, "case_data", "con")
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
            ensureBootstrapped(params.courtTier)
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
                    CaseSearchMode.CNR_NUMBER -> "?p=home/search_cnr" to linkedMapOf(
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

                val raw = postDistrictAjax(endpoint = endpoint, params = payload)
                val html = unwrapAjaxResponseOrThrow(raw, "case_data", "casetype_list", "data_list")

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
                val actionCode = when (params.mode) {
                    CaseSearchMode.CASE_NUMBER -> "showRecords"
                    CaseSearchMode.PARTY_NAME -> "showRecords"
                    CaseSearchMode.FILING_NUMBER -> "showRecords"
                    CaseSearchMode.ADVOCATE -> "showRecords"
                    else -> "showRecords"
                }
                val raw = postHighCourtAjax(
                    params = mapOf(
                        "action_code" to actionCode,
                        "state_code" to stateCode,
                        "court_code" to distCode,
                        "case_type" to caseTypeCode,
                        "case_no" to params.query.trim(),
                        "rgyear" to params.year.trim(),
                        "petres_name" to params.query.trim(),
                        "f" to statusFlag,
                        "captcha" to captcha
                    )
                )
                val html = unwrapAjaxResponseOrThrow(raw, "case_data", "con")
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
            ensureBootstrapped(args.tier)
            val html = if (args.tier == CourtTier.DISTRICT_COURT) {
                val raw = postDistrictAjax(
                    endpoint = "?p=home/viewHistory",
                    params = mapOf(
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
                )
                unwrapAjaxResponseOrThrow(raw, "data_list", "case_data")
            } else {
                val raw = postHighCourtAjax(
                    params = mapOf(
                        "action_code" to "viewHistory",
                        "state_code" to args.stateCode,
                        "court_code" to args.distCode,
                        "case_no" to args.caseNo,
                        "cino" to args.cino
                    )
                )
                unwrapAjaxResponseOrThrow(raw, "data_list", "con")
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
            ensureBootstrapped(tier)

            // 1. Direct PDF href if present
            val directHref = order.livePdfUrl?.trim()
            if (!directHref.isNullOrBlank()) {
                val resolvedUrl = if (directHref.startsWith("http", ignoreCase = true)) {
                    directHref
                } else {
                    session.baseUrl + directHref.removePrefix("/")
                }
                val bytes = executeGetBytes(session, resolvedUrl)
                if (looksLikePdf(bytes)) return@runCatching bytes
            }

            // 2. Official eCourts display_pdf AJAX endpoint
            if (tier == CourtTier.DISTRICT_COURT && order.livePdfParams.isNotEmpty()) {
                val params = linkedMapOf<String, String>()
                order.livePdfParams.forEach { (k, v) ->
                    if (!k.startsWith("arg")) params[k] = v
                }
                if (params.isEmpty()) {
                    // Positional fallback for displayPdf(normal_v, case_val, court_code, filename, appFlag)
                    order.livePdfParams["arg0"]?.let { params["normal_v"] = it }
                    order.livePdfParams["arg1"]?.let { params["case_val"] = it }
                    order.livePdfParams["arg2"]?.let { params["court_code"] = it }
                    order.livePdfParams["arg3"]?.let { params["filename"] = it }
                    order.livePdfParams["arg4"]?.let { params["appFlag"] = it }
                }
                val response = postDistrictAjax(endpoint = "?p=home/display_pdf", params = params)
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
                        val pdfBytes = executeGetBytes(session, fullUrl)
                        if (looksLikePdf(pdfBytes)) return@runCatching pdfBytes
                    }
                }
            }

            throw IOException("Official server PDF link was unavailable for this order.")
        }
    }

    private fun looksLikePdf(bytes: ByteArray): Boolean =
        bytes.size > 8 && bytes[0] == '%'.code.toByte() && bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() && bytes[3] == 'F'.code.toByte()

    private suspend fun ensureBootstrapped(tier: CourtTier) {
        val session = sessionFor(tier)
        if (!session.bootstrapped || (tier == CourtTier.DISTRICT_COURT && session.appToken.isBlank())) {
            bootstrapSession(tier, force = false)
        }
    }

    private suspend fun bootstrapSession(tier: CourtTier, force: Boolean) {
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
            // If cause_list page didn't expose app_token, probe casestatus/index to grab the session token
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
                "Bootstrapped ${tier.label}: ${states.size} states, tokenPresent=${session.appToken.isNotBlank()}, cookies=${session.cookies.keys}"
            )
        }
    }

    private suspend fun postDistrictAjax(
        endpoint: String,
        params: Map<String, String>,
        allowRetryOnSessionError: Boolean = true
    ): String {
        val session = dcSession
        val fullParams = linkedMapOf<String, String>().apply {
            putAll(params)
            put("ajax_req", "true")
            if (session.appToken.isNotBlank()) {
                put("app_token", session.appToken)
            }
        }
        val response = executePostForm(
            session = session,
            url = DC_BASE + endpoint.removePrefix("/"),
            params = fullParams,
            referer = "${DC_BASE}?p=cause_list/"
        )

        // Update rolling CSRF app_token whenever returned
        ECourtsHtmlParser.extractAppToken(response)?.let { fresh ->
            session.appToken = fresh
        }

        // Auto-recover once if session expired or app_token drifted
        val lower = response.lowercase()
        if (allowRetryOnSessionError && ("invalid request" in lower || "session expired" in lower)) {
            Log.w(TAG, "District eCourts session expired on $endpoint — re-bootstrapping once.")
            bootstrapSession(CourtTier.DISTRICT_COURT, force = true)
            return postDistrictAjax(endpoint, params, allowRetryOnSessionError = false)
        }
        return response
    }

    private suspend fun postHighCourtAjax(
        params: Map<String, String>
    ): String {
        val session = hcSession
        val fullParams = linkedMapOf<String, String>().apply {
            putAll(params)
            put("ajax_req", "true")
        }
        return executePostForm(
            session = session,
            url = "${HC_BASE}cases_qry/index_qry.php",
            params = fullParams,
            referer = "${HC_BASE}main.php"
        )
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
        // Check any string property that contains <option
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
            throw IOException(ECourtsHtmlParser.unescapeInline(errormsg))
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
                throw IOException("eCourts session expired. Please refresh CAPTCHA and try again.")
            "record not found" in lower && !lower.contains("<tr") ->
                throw IOException("No records found on official eCourts server for this selection.")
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
        val estCode = parts.getOrElse(1) { "" }.trim()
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
