package com.example.network

import com.example.data.CaseActEntry
import com.example.data.CaseHistoryRecord
import com.example.data.CaseSearchMode
import com.example.data.CaseStatus
import com.example.data.CaseStatusFilter
import com.example.data.CaseStatusSearchParams
import com.example.data.CauseListEntry
import com.example.data.CauseListType
import com.example.data.CourtTier
import com.example.data.DirectoryCaseRecord
import com.example.data.ECourtsOption
import com.example.data.HearingHistoryEntry
import com.example.data.IndianCourtDirectory
import com.example.data.InterimOrderEntry
import com.example.data.LiveCaseHistoryArgs
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

/**
 * Pure-JVM live client directly connected to the official Supreme Court of India portal
 * (https://www.sci.gov.in/).
 *
 * Supports:
 * - Live Case Types dropdown (scraped from /case-status-case-no/)
 * - Live Court Rooms (1..20) & Sitting Judges Roster (scraped from /cause-list/)
 * - Live Advocates-on-Record (AOR) directory (scraped from /case-status-aor-code/)
 * - Live Securimage CAPTCHA + WordPress form security token sessions
 * - Live Case Status search across Case No., Diary/Filing No., Party Name, Advocate/AOR, CNR, Caveat
 * - Live Daily Cause List (Misc. Court / Regular Court across All Courts, Court Room, or Judge)
 * - Live Full 9-section Case History, Hearing/Listing Dates, and Signed Order/Judgment PDFs
 */
object SupremeCourtLiveClient {

    const val SCI_BASE = "https://www.sci.gov.in"
    const val SCI_AJAX_URL = "$SCI_BASE/wp-admin/admin-ajax.php"
    const val SCI_STATE_NAME = "Supreme Court of India"
    const val SCI_DISTRICT_NAME = "New Delhi (Principal Seat)"
    const val SCI_COMPLEX_NAME = "Supreme Court of India, Tilak Marg"

    const val PATH_CASE_NO = "/case-status-case-no/"
    const val PATH_DIARY_NO = "/case-status-diary-no/"
    const val PATH_PARTY_NAME = "/case-status-party-name/"
    const val PATH_AOR_CODE = "/case-status-aor-code/"
    const val PATH_CNR_NO = "/case-status-cnr-number/"
    const val PATH_CAVEAT = "/caveat-case-no/"
    const val PATH_CAUSE_LIST = "/cause-list/"

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"
    private const val CONNECT_TIMEOUT_MS = 14_000
    private const val READ_TIMEOUT_MS = 22_000

    data class SciFormTokens(
        val pagePath: String,
        val scid: String,
        val tokenName: String,
        val tokenValue: String,
        val sciFormNonce: String,
        val formTime: String,
        val formSignature: String,
        val cookies: Map<String, String> = emptyMap(),
        val fetchedAtMs: Long = System.currentTimeMillis()
    )

    private val formSessions = ConcurrentHashMap<String, SciFormTokens>()
    private val sharedCookies = ConcurrentHashMap<String, String>()

    @Volatile
    private var cachedCaseTypes: List<ECourtsOption> = emptyList()

    @Volatile
    private var cachedCauseListCourts: List<ECourtsOption> = emptyList()

    @Volatile
    private var cachedAorDirectory: List<ECourtsOption> = emptyList()

    @Volatile
    private var lastCaptchaPagePath: String = PATH_CASE_NO

    fun defaultStates(): List<ECourtsOption> =
        listOf(ECourtsOption(code = "SC", label = SCI_STATE_NAME, isHeader = false))

    fun defaultDistricts(): List<ECourtsOption> =
        listOf(ECourtsOption(code = "ND", label = SCI_DISTRICT_NAME, isHeader = false))

    fun defaultComplexes(): List<ECourtsOption> =
        listOf(ECourtsOption(code = "SCI", label = SCI_COMPLEX_NAME, isHeader = false))

    fun pagePathForSearchMode(mode: CaseSearchMode?): String = when (mode) {
        CaseSearchMode.CASE_NUMBER, CaseSearchMode.CASE_TYPE -> PATH_CASE_NO
        CaseSearchMode.FILING_NUMBER -> PATH_DIARY_NO
        CaseSearchMode.PARTY_NAME -> PATH_PARTY_NAME
        CaseSearchMode.ADVOCATE -> PATH_AOR_CODE
        CaseSearchMode.CNR_NUMBER -> PATH_CNR_NO
        CaseSearchMode.CAVEAT -> PATH_CAVEAT
        else -> PATH_CASE_NO
    }

    /**
     * Extracts Supreme Court Diary Number + Year from an official SCIN CNR number.
     * Example: "SCIN010000012024" -> ("1", "2024").
     */
    fun parseSupremeCourtCnrToDiary(cnrRaw: String): Pair<String, String>? {
        val clean = cnrRaw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (!clean.startsWith("SCIN") || clean.length != 16) return null
        val diaryDigits = clean.substring(6, 12)
        val yearDigits = clean.substring(12, 16)
        if (!diaryDigits.all { it.isDigit() } || !yearDigits.all { it.isDigit() }) return null
        val diaryNo = diaryDigits.trimStart('0').ifBlank { return null }
        val yearInt = yearDigits.toIntOrNull() ?: return null
        if (yearInt !in 1950..2035) return null
        return diaryNo to yearDigits
    }

    /**
     * Parses Diary No. & Year from either separate inputs ("1", "2024") or combined ("1/2024").
     */
    fun parseDiaryInput(queryRaw: String, yearRaw: String): Pair<String, String>? {
        val cleanQ = queryRaw.trim()
        val cleanY = yearRaw.trim().filter { it.isDigit() }
        val slashMatch = Regex("(\\d{1,7})\\s*/\\s*(\\d{4})").find(cleanQ)
        if (slashMatch != null) {
            val d = slashMatch.groupValues[1].trimStart('0').ifBlank { return null }
            val y = slashMatch.groupValues[2]
            return d to y
        }
        val dDigits = cleanQ.filter { it.isDigit() }.trimStart('0')
        if (dDigits.isNotBlank() && cleanY.length == 4) {
            return dDigits to cleanY
        }
        return null
    }

    fun fetchCaseTypes(forceRefresh: Boolean = false): List<ECourtsOption> {
        if (!forceRefresh && cachedCaseTypes.isNotEmpty()) return cachedCaseTypes
        val html = httpGetString("$SCI_BASE$PATH_CASE_NO")
        extractFormTokens(html, PATH_CASE_NO)?.let { formSessions[PATH_CASE_NO] = it }
        val parsed = parseSelectByIdOrName(html, "case_type")
        if (parsed.isNotEmpty()) cachedCaseTypes = parsed
        return parsed
    }

    fun fetchCauseListCourts(forceRefresh: Boolean = false): List<ECourtsOption> {
        if (!forceRefresh && cachedCauseListCourts.isNotEmpty()) return cachedCauseListCourts
        val html = httpGetString("$SCI_BASE$PATH_CAUSE_LIST")
        extractFormTokens(html, PATH_CAUSE_LIST)?.let { formSessions[PATH_CAUSE_LIST] = it }
        val parsed = parseCauseListCourtsFromHtml(html)
        if (parsed.any { !it.isHeader }) cachedCauseListCourts = parsed
        return parsed
    }

    fun fetchAorDirectory(forceRefresh: Boolean = false): List<ECourtsOption> {
        if (!forceRefresh && cachedAorDirectory.isNotEmpty()) return cachedAorDirectory
        val html = httpGetString("$SCI_BASE$PATH_AOR_CODE")
        extractFormTokens(html, PATH_AOR_CODE)?.let { formSessions[PATH_AOR_CODE] = it }
        val parsed = parseSelectByIdOrName(html, "aor_code")
        if (parsed.isNotEmpty()) cachedAorDirectory = parsed
        return parsed
    }

    fun fetchCaptchaBytes(pagePath: String = PATH_CASE_NO): ByteArray {
        val normalizedPath = if (pagePath.startsWith("/")) pagePath else "/$pagePath"
        val html = httpGetString("$SCI_BASE$normalizedPath")
        val tokens = extractFormTokens(html, normalizedPath)
            ?: throw IOException("Could not initialize Supreme Court CAPTCHA session on sci.gov.in.")
        formSessions[normalizedPath] = tokens
        lastCaptchaPagePath = normalizedPath

        // Opportunistically cache live dropdowns from the loaded page
        if (normalizedPath == PATH_CASE_NO && cachedCaseTypes.isEmpty()) {
            val ct = parseSelectByIdOrName(html, "case_type")
            if (ct.isNotEmpty()) cachedCaseTypes = ct
        } else if (normalizedPath == PATH_CAUSE_LIST && cachedCauseListCourts.isEmpty()) {
            val courts = parseCauseListCourtsFromHtml(html)
            if (courts.any { !it.isHeader }) cachedCauseListCourts = courts
        } else if (normalizedPath == PATH_AOR_CODE && cachedAorDirectory.isEmpty()) {
            val aors = parseSelectByIdOrName(html, "aor_code")
            if (aors.isNotEmpty()) cachedAorDirectory = aors
        }

        val captchaUrl = "$SCI_BASE/?_siwp_captcha&id=${URLEncoder.encode(tokens.scid, "UTF-8")}"
        val bytes = httpGetBytes(captchaUrl, referer = "$SCI_BASE$normalizedPath")
        if (bytes.size < 120) {
            throw IOException("Supreme Court server returned an empty CAPTCHA image. Please tap Refresh.")
        }
        return bytes
    }

    /**
     * Fetches the complete 9-section Supreme Court Case History, Listing Dates, and
     * Signed Order/Judgment PDF links directly from official sci.gov.in AJAX endpoints.
     */
    fun fetchCaseHistoryByDiary(diaryNoRaw: String, diaryYearRaw: String): CaseHistoryRecord {
        val diaryNo = diaryNoRaw.trim().filter { it.isDigit() }.trimStart('0')
        val diaryYear = diaryYearRaw.trim().filter { it.isDigit() }
        if (diaryNo.isBlank() || diaryYear.length != 4) {
            throw IOException("Enter a valid Supreme Court Diary Number and 4-digit Year (e.g. 1 / 2024).")
        }

        val detailsHtml = fetchCaseDetailsTabHtml(diaryNo, diaryYear, "case_details")
            ?: throw IOException("Supreme Court case record not found for Diary No. $diaryNo/$diaryYear.")
        val listingHtml = runCatching { fetchCaseDetailsTabHtml(diaryNo, diaryYear, "listing_dates") }.getOrNull().orEmpty()
        val ordersHtml = runCatching { fetchCaseDetailsTabHtml(diaryNo, diaryYear, "judgement_orders") }.getOrNull().orEmpty()

        return parseSupremeCourtCaseDetailsHtml(
            diaryNo = diaryNo,
            diaryYear = diaryYear,
            caseDetailsHtml = detailsHtml,
            listingDatesHtml = listingHtml,
            ordersHtml = ordersHtml
        )
    }

    fun submitCaseStatus(
        params: CaseStatusSearchParams,
        caseTypeCode: String,
        captchaCode: String
    ): LiveCaseStatusOutcome {
        val cleanCaptcha = captchaCode.trim()

        // Fast-path 1: Diary / Filing Number directly loads full official Case History + Orders PDFs!
        if (params.mode == CaseSearchMode.FILING_NUMBER) {
            val diaryPair = parseDiaryInput(params.query, params.year)
            if (diaryPair != null) {
                val direct = runCatching { fetchCaseHistoryByDiary(diaryPair.first, diaryPair.second) }.getOrNull()
                if (direct != null && (direct.petitioners.isNotEmpty() || direct.registrationNumber.isNotBlank())) {
                    return LiveCaseStatusOutcome(directHistory = direct)
                }
            }
        }

        // Fast-path 2: Official SCIN CNR Number maps directly to Diary No + Year!
        if (params.mode == CaseSearchMode.CNR_NUMBER) {
            val diaryPair = parseSupremeCourtCnrToDiary(params.query)
            if (diaryPair != null) {
                val direct = runCatching { fetchCaseHistoryByDiary(diaryPair.first, diaryPair.second) }.getOrNull()
                if (direct != null && (direct.petitioners.isNotEmpty() || direct.registrationNumber.isNotBlank())) {
                    return LiveCaseStatusOutcome(directHistory = direct)
                }
            }
        }

        val pagePath = pagePathForSearchMode(params.mode)
        val tokens = formSessions[pagePath] ?: formSessions[lastCaptchaPagePath]
            ?: throw IOException("Please refresh CAPTCHA on Supreme Court Case Status before searching.")

        if (cleanCaptcha.isBlank()) {
            throw IOException("Please enter the Supreme Court CAPTCHA shown above.")
        }

        val yearClean = params.year.trim().filter { it.isDigit() }.ifBlank { LocalDate.now().year.toString() }
        val statusCode = when (params.statusFilter) {
            CaseStatusFilter.DISPOSED -> "D"
            else -> "P"
        }

        val formFields = linkedMapOf<String, String>()
        val ajaxAction: String
        when (params.mode) {
            CaseSearchMode.CASE_NUMBER, CaseSearchMode.CASE_TYPE -> {
                ajaxAction = "get_case_status_case_no"
                val resolvedCaseType = caseTypeCode.ifBlank {
                    val types = runCatching { fetchCaseTypes() }.getOrDefault(emptyList())
                    types.firstOrNull { it.label.equals(params.caseType, ignoreCase = true) }?.code
                        ?: types.firstOrNull { it.label.contains(params.caseType, ignoreCase = true) }?.code
                        ?: "1"
                }
                val numOnly = Regex("(\\d+)").find(params.query.trim())?.groupValues?.getOrNull(1) ?: params.query.trim()
                formFields["case_type"] = resolvedCaseType
                formFields["case_no"] = numOnly
                formFields["year"] = yearClean
            }

            CaseSearchMode.FILING_NUMBER -> {
                ajaxAction = "get_case_status_diary_no"
                val pair = parseDiaryInput(params.query, yearClean)
                formFields["diary_no"] = pair?.first ?: params.query.trim().filter { it.isDigit() }
                formFields["year"] = pair?.second ?: yearClean
            }

            CaseSearchMode.PARTY_NAME -> {
                ajaxAction = "get_case_status_party_name"
                formFields["party_type"] = "any"
                formFields["party_name"] = params.query.trim()
                formFields["year"] = yearClean
                formFields["party_status"] = statusCode
            }

            CaseSearchMode.ADVOCATE -> {
                ajaxAction = "get_case_status_aor_code"
                val resolvedAor = resolveAorCode(params.query.trim())
                    ?: throw IOException("Enter a valid Supreme Court AOR Code (e.g. 2217) or Advocate-on-Record name.")
                formFields["aor_code"] = resolvedAor
                formFields["party_type"] = "any"
                formFields["year"] = yearClean
                formFields["case_status"] = statusCode
            }

            CaseSearchMode.CNR_NUMBER -> {
                ajaxAction = "get_case_status_cnr_no"
                formFields["cnr_no"] = params.query.trim().uppercase()
            }

            CaseSearchMode.CAVEAT -> {
                ajaxAction = "get_caveat_case_no"
                val resolvedCaseType = caseTypeCode.ifBlank { "1" }
                formFields["case_type"] = resolvedCaseType
                formFields["caveat_no"] = params.query.trim().filter { it.isDigit() }.ifBlank { params.query.trim() }
                formFields["year"] = yearClean
            }

            else -> {
                throw IOException("Supreme Court supports Case Number, Diary/Filing Number, Party Name, Advocate (AOR), CNR Number, and Caveat search.")
            }
        }

        val responseHtml = submitSciAjaxForm(
            tokens = tokens,
            action = ajaxAction,
            fields = formFields,
            captchaCode = cleanCaptcha
        )

        val records = parseSearchResultsHtml(responseHtml)
        if (records.size == 1) {
            val diaryArg = records.first().liveHistoryArgs?.caseNo.orEmpty()
            val pair = parseDiaryInput(diaryArg, "")
            if (pair != null) {
                val full = runCatching { fetchCaseHistoryByDiary(pair.first, pair.second) }.getOrNull()
                if (full != null) {
                    return LiveCaseStatusOutcome(records = records, directHistory = full)
                }
            }
        }
        return LiveCaseStatusOutcome(records = records)
    }

    fun submitCauseList(
        courtCodeRaw: String,
        courtLabel: String,
        dateIso: String,
        listType: CauseListType,
        captchaCode: String
    ): List<CauseListEntry> {
        val cleanCaptcha = captchaCode.trim()
        if (cleanCaptcha.isBlank()) {
            throw IOException("Please enter the Supreme Court CAPTCHA shown above.")
        }
        val tokens = formSessions[PATH_CAUSE_LIST] ?: formSessions[lastCaptchaPagePath]
            ?: throw IOException("Please refresh CAPTCHA on Supreme Court Cause List before searching.")

        val displayDate = IndianCourtDirectory.formatIsoToDisplayDate(dateIso)
        val fields = linkedMapOf<String, String>()
        fields["list_type"] = "daily"
        fields["listing_date"] = displayDate
        fields["msb"] = "both"

        when {
            courtCodeRaw.startsWith("court:") -> {
                fields["search_by"] = "court"
                fields["court"] = courtCodeRaw.removePrefix("court:").trim()
            }
            courtCodeRaw.startsWith("judge:") -> {
                fields["search_by"] = "judge"
                fields["judge"] = courtCodeRaw.removePrefix("judge:").trim()
            }
            else -> {
                fields["search_by"] = "all_courts"
            }
        }

        if (listType == CauseListType.CRIMINAL) {
            fields["causelist_type"] = "Regular Court"
            fields["causelist_type_value"] = "regular-court"
        } else {
            fields["causelist_type"] = "Misc. Court"
            fields["causelist_type_value"] = "miscellaneous"
        }

        val responseHtml = submitSciAjaxForm(
            tokens = tokens,
            action = "get_causes",
            fields = fields,
            captchaCode = cleanCaptcha
        )
        return parseCauseListResultHtml(
            html = responseHtml,
            courtLabel = courtLabel.ifBlank { "Supreme Court of India" },
            dateIso = dateIso,
            listType = listType
        )
    }

    private fun resolveAorCode(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.all { it.isDigit() }) return trimmed
        val digits = Regex("\\b(\\d{1,5})\\b").find(trimmed)?.groupValues?.getOrNull(1)
        if (!digits.isNullOrBlank() && trimmed.length <= 12) return digits

        val aors = runCatching { fetchAorDirectory() }.getOrDefault(emptyList())
        val lower = trimmed.lowercase()
        val exact = aors.firstOrNull { it.label.lowercase().contains(lower) }
        if (exact != null) return exact.code
        val tokens = lower.split(Regex("\\s+")).filter { it.length >= 2 }
        if (tokens.isNotEmpty()) {
            val fuzzy = aors.firstOrNull { opt ->
                val lbl = opt.label.lowercase()
                tokens.all { tok -> lbl.contains(tok) }
            }
            if (fuzzy != null) return fuzzy.code
        }
        return null
    }

    private fun fetchCaseDetailsTabHtml(diaryNo: String, diaryYear: String, tabName: String): String? {
        val url = "$SCI_AJAX_URL?action=get_case_details" +
            "&diary_no=${URLEncoder.encode(diaryNo, "UTF-8")}" +
            "&diary_year=${URLEncoder.encode(diaryYear, "UTF-8")}" +
            "&tab_name=${URLEncoder.encode(tabName, "UTF-8")}" +
            "&es_ajax_request=1&language=en"
        val body = httpGetString(
            urlString = url,
            referer = "$SCI_BASE$PATH_DIARY_NO",
            isAjax = true
        )
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        if (!root.optBoolean("success", false)) return null
        val dataHtml = root.optString("data").trim()
        return dataHtml.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
    }

    private fun submitSciAjaxForm(
        tokens: SciFormTokens,
        action: String,
        fields: Map<String, String>,
        captchaCode: String
    ): String {
        val payload = linkedMapOf<String, String>()
        payload.putAll(fields)
        payload["scid"] = tokens.scid
        if (tokens.tokenName.isNotBlank() && tokens.tokenValue.isNotBlank()) {
            payload[tokens.tokenName] = tokens.tokenValue
        }
        payload["siwp_captcha_value"] = captchaCode
        if (tokens.sciFormNonce.isNotBlank()) payload["sci_form_nonce"] = tokens.sciFormNonce
        payload["_wp_http_referer"] = tokens.pagePath
        if (tokens.formTime.isNotBlank()) payload["_form_time"] = tokens.formTime
        if (tokens.formSignature.isNotBlank()) payload["_form_signature"] = tokens.formSignature
        payload["es_ajax_request"] = "1"
        payload["action"] = action
        payload["language"] = "en"

        val encodedBody = payload.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        val raw = httpPostForm(
            urlString = SCI_AJAX_URL,
            formBody = encodedBody,
            referer = "$SCI_BASE${tokens.pagePath}"
        )
        return unwrapSciAjaxResponseOrThrow(raw)
    }

    // =========================================================================
    // PURE DETERMINISTIC PARSERS (100% UNIT-TESTED ON JVM)
    // =========================================================================

    fun extractFormTokens(html: String, pagePath: String): SciFormTokens? {
        val scid = extractInputValue(html, "scid") ?: return null
        val tokMatch = Regex(
            """<input[^>]*name=["'](tok_[a-fA-F0-9]+)["'][^>]*value=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        ).find(html) ?: Regex(
            """<input[^>]*value=["']([^"']+)["'][^>]*name=["'](tok_[a-fA-F0-9]+)["']""",
            RegexOption.IGNORE_CASE
        ).find(html)?.let { m ->
            // Re-extract swapped groups cleanly
            null
        }
        val tokName = tokMatch?.groupValues?.getOrNull(1).orEmpty().ifBlank {
            Regex("""name=["'](tok_[a-fA-F0-9]+)["']""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1).orEmpty()
        }
        val tokVal = tokMatch?.groupValues?.getOrNull(2).orEmpty().ifBlank {
            if (tokName.isNotBlank()) extractInputValue(html, tokName).orEmpty() else ""
        }
        return SciFormTokens(
            pagePath = pagePath,
            scid = scid,
            tokenName = tokName,
            tokenValue = tokVal,
            sciFormNonce = extractInputValue(html, "sci_form_nonce").orEmpty(),
            formTime = extractInputValue(html, "_form_time").orEmpty(),
            formSignature = extractInputValue(html, "_form_signature").orEmpty(),
            cookies = sharedCookies.toMap()
        )
    }

    private fun extractInputValue(html: String, name: String): String? {
        val escaped = Regex.escape(name)
        val p1 = Regex("""<input[^>]*\bname=["']$escaped["'][^>]*\bvalue=["']([^"']*)["']""", RegexOption.IGNORE_CASE)
        p1.find(html)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }?.let { return it }
        val p2 = Regex("""<input[^>]*\bvalue=["']([^"']*)["'][^>]*\bname=["']$escaped["']""", RegexOption.IGNORE_CASE)
        return p2.find(html)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
    }

    fun parseSelectByIdOrName(html: String, idOrName: String): List<ECourtsOption> {
        val escaped = Regex.escape(idOrName)
        val selectRegex = Regex(
            """<select[^>]*(?:id|name)=["']$escaped["'][^>]*>(.*?)</select>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val inner = selectRegex.find(html)?.groupValues?.getOrNull(1) ?: return emptyList()
        val optRegex = Regex(
            """<option[^>]*value=["']([^"']*)["'][^>]*>(.*?)</option>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val seen = LinkedHashSet<String>()
        val out = mutableListOf<ECourtsOption>()
        optRegex.findAll(inner).forEach { m ->
            val code = m.groupValues[1].trim()
            val label = cleanHtmlText(m.groupValues[2])
            if (code.isNotBlank() && label.isNotBlank() &&
                !label.startsWith("--") && !label.equals("Select", ignoreCase = true) &&
                seen.add(code)
            ) {
                out.add(ECourtsOption(code = code, label = label, isHeader = false))
            }
        }
        return out
    }

    fun parseCauseListCourtsFromHtml(html: String): List<ECourtsOption> {
        val out = mutableListOf<ECourtsOption>()
        out.add(ECourtsOption(code = "", label = "All Supreme Court Benches", isHeader = true))
        out.add(ECourtsOption(code = "all_courts", label = "All Courts — Supreme Court Daily Cause List", isHeader = false))

        val courtRooms = parseSelectByIdOrName(html, "court")
        if (courtRooms.isNotEmpty()) {
            out.add(ECourtsOption(code = "", label = "Hon'ble Court Rooms (Live SCI)", isHeader = true))
            courtRooms.forEach { opt ->
                out.add(ECourtsOption(code = "court:${opt.code}", label = opt.label, isHeader = false))
            }
        }

        val judges = parseSelectByIdOrName(html, "judge")
        if (judges.isNotEmpty()) {
            out.add(ECourtsOption(code = "", label = "Hon'ble Supreme Court Judges (Live Roster)", isHeader = true))
            judges.forEach { opt ->
                out.add(ECourtsOption(code = "judge:${opt.code}", label = opt.label, isHeader = false))
            }
        }
        return out
    }

    fun unwrapSciAjaxResponseOrThrow(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) {
            throw IOException("Supreme Court server returned an empty response. Please try again.")
        }
        val root = runCatching { JSONObject(trimmed) }.getOrNull()
        if (root != null && root.has("success")) {
            val ok = root.optBoolean("success", false)
            if (ok) {
                val dataObj = root.optJSONObject("data")
                val html = dataObj?.optString("resultsHtml")?.takeIf { it.isNotBlank() }
                    ?: root.optString("data").orEmpty()
                return html
            } else {
                val rawData = root.optString("data").trim()
                val errMsg = runCatching { JSONObject(rawData).optString("message") }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: cleanHtmlText(rawData).ifBlank { "No matching records found on Supreme Court of India portal." }
                throw IOException(errMsg)
            }
        }
        return trimmed
    }

    fun parseSupremeCourtCaseDetailsHtml(
        diaryNo: String,
        diaryYear: String,
        caseDetailsHtml: String,
        listingDatesHtml: String = "",
        ordersHtml: String = ""
    ): CaseHistoryRecord {
        val kv = LinkedHashMap<String, String>()
        val rowRegex = Regex("""<tr[^>]*>(.*?)</tr>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val cellRegex = Regex("""<t[dh][^>]*>(.*?)</t[dh]>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        rowRegex.findAll(caseDetailsHtml).forEach { rm ->
            val cells = cellRegex.findAll(rm.groupValues[1]).map { it.groupValues[1] }.toList()
            if (cells.size >= 2) {
                val key = cleanHtmlText(cells[0]).lowercase()
                val rawVal = cells[1]
                if (key.isNotBlank()) kv[key] = rawVal
            }
        }

        val diaryCellText = cleanHtmlText(kv["diary number"].orEmpty())
        val filedOn = Regex("""Filed on\s+([0-9]{2}-[0-9]{2}-[0-9]{4})""", RegexOption.IGNORE_CASE)
            .find(diaryCellText)?.groupValues?.getOrNull(1).orEmpty().ifBlank { "-" }
        val section = Regex("""SECTION:\s*([A-Z0-9\-]+)""", RegexOption.IGNORE_CASE)
            .find(diaryCellText)?.groupValues?.getOrNull(1).orEmpty()

        val caseNoRaw = cleanHtmlText(kv["case number"].orEmpty())
        val regDate = Regex("""Registered on\s+([0-9]{2}-[0-9]{2}-[0-9]{4})""", RegexOption.IGNORE_CASE)
            .find(caseNoRaw)?.groupValues?.getOrNull(1).orEmpty().ifBlank { "-" }
        val regNumber = caseNoRaw
            .substringBefore("Registered on")
            .substringBefore("(Verified")
            .replace(Regex("""\s+-\s+/"""), " / ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifBlank { "Diary No. $diaryNo/$diaryYear" }

        val cnr = cleanHtmlText(kv["cnr number"].orEmpty())
            .ifBlank { "SCIN01${diaryNo.padStart(6, '0')}$diaryYear" }

        val listedOnRaw = cleanHtmlText(kv["present/last listed on"].orEmpty())
        val listedDate = Regex("""([0-9]{2}-[0-9]{2}-[0-9]{4})""").find(listedOnRaw)?.groupValues?.getOrNull(1).orEmpty()
        val listedBench = Regex("""\[(.*?)\]""").find(listedOnRaw)?.groupValues?.getOrNull(1)?.trim().orEmpty()

        val statusStage = cleanHtmlText(kv["status/stage"].orEmpty())
        val dispType = cleanHtmlText(kv["disp.type"].orEmpty())
        val isDisposed = statusStage.contains("DISPOSED", ignoreCase = true) ||
            diaryCellText.contains("DISPOSED", ignoreCase = true) ||
            dispType.isNotBlank()

        val category = cleanHtmlText(kv["category"].orEmpty())
        val actText = cleanHtmlText(kv["act"].orEmpty())

        val petAdvList = splitBrLines(kv["petitioner advocate(s)"].orEmpty())
        val respAdvList = splitBrLines(kv["respondent advocate(s)"].orEmpty())
        val petAdvJoined = petAdvList.joinToString(", ")
        val respAdvJoined = respAdvList.joinToString(", ")

        val petitioners = splitBrLines(kv["petitioner(s)"].orEmpty())
            .mapIndexed { idx, name -> name to (if (idx == 0) petAdvJoined else "") }
            .ifEmpty { listOf("Petitioner (Diary $diaryNo/$diaryYear)" to petAdvJoined) }
        val respondents = splitBrLines(kv["respondent(s)"].orEmpty())
            .mapIndexed { idx, name -> name to (if (idx == 0) respAdvJoined else "") }
            .ifEmpty { listOf("-" to respAdvJoined) }

        val acts = buildList {
            if (category.isNotBlank()) add(CaseActEntry(actName = "Supreme Court Category", sections = category))
            if (actText.isNotBlank()) add(CaseActEntry(actName = actText, sections = "-"))
            if (section.isNotBlank()) add(CaseActEntry(actName = "SCI Registry Section", sections = section))
        }

        val historyEntries = parseListingDatesTableHtml(listingDatesHtml)
        val orders = parseJudgementOrdersHtml(ordersHtml)

        val firstHearing = historyEntries.firstOrNull()?.businessDate ?: listedDate.ifBlank { "-" }
        val nextOrLastDate = listedDate.ifBlank { historyEntries.lastOrNull()?.businessDate ?: "-" }
        val nextIso = IndianCourtDirectory.formatDisplayToIsoDate(nextOrLastDate)
        val benchDisplay = listedBench.ifBlank { historyEntries.lastOrNull()?.judge ?: "Supreme Court of India" }

        return CaseHistoryRecord(
            courtEstablishment = if (section.isNotBlank()) {
                "$SCI_STATE_NAME • Section $section"
            } else {
                "$SCI_STATE_NAME — New Delhi"
            },
            filingNumber = "Diary No. $diaryNo/$diaryYear",
            filingDate = filedOn,
            registrationNumber = regNumber,
            registrationDate = regDate,
            cnrNumber = cnr,
            firstHearingDate = firstHearing,
            nextHearingDate = nextOrLastDate,
            nextHearingDateIso = nextIso,
            caseStage = listOf(statusStage, dispType).filter { it.isNotBlank() }.distinct().joinToString(" • ")
                .ifBlank { if (isDisposed) "DISPOSED" else "PENDING" },
            courtNumberAndJudge = benchDisplay,
            lastBusinessDate = historyEntries.lastOrNull()?.businessDate ?: listedDate.ifBlank { "-" },
            lastOrderTitle = orders.firstOrNull()?.orderTitle ?: dispType.ifBlank { "-" },
            petitioners = petitioners,
            respondents = respondents,
            acts = acts,
            firDetails = null,
            history = historyEntries,
            interimOrders = orders,
            courtTier = CourtTier.SUPREME_COURT,
            state = SCI_STATE_NAME,
            district = SCI_DISTRICT_NAME,
            courtComplex = SCI_COMPLEX_NAME,
            caseType = regNumber.substringBefore("No.").trim().ifBlank { "Supreme Court" },
            status = if (isDisposed) CaseStatus.DISPOSED else CaseStatus.PENDING
        )
    }

    fun parseListingDatesTableHtml(html: String): List<HearingHistoryEntry> {
        if (html.isBlank()) return emptyList()
        val out = mutableListOf<HearingHistoryEntry>()
        val rowRegex = Regex("""<tr[^>]*>(.*?)</tr>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val cellRegex = Regex("""<td[^>]*>(.*?)</td>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        rowRegex.findAll(html).forEach { rm ->
            val cells = cellRegex.findAll(rm.groupValues[1]).map { cleanHtmlText(it.groupValues[1]) }.toList()
            if (cells.size >= 6) {
                val clDate = cells[0]
                if (clDate.matches(Regex("""\d{2}-\d{2}-\d{4}"""))) {
                    val stage = cells.getOrNull(2).orEmpty()
                    val purpose = cells.getOrNull(3).orEmpty()
                    val judges = cells.getOrNull(5).orEmpty()
                    val remarks = cells.getOrNull(7).orEmpty()
                    out.add(
                        HearingHistoryEntry(
                            judge = judges.ifBlank { "Supreme Court Bench" },
                            businessDate = clDate,
                            nextHearingDate = clDate,
                            purpose = listOf(purpose, stage).filter { it.isNotBlank() }.joinToString(" — ").ifBlank { "Listed" },
                            proceedingsSummary = remarks.ifBlank { listOf(stage, purpose).filter { it.isNotBlank() }.joinToString(" • ") }
                        )
                    )
                }
            }
        }
        return out
    }

    fun parseJudgementOrdersHtml(html: String): List<InterimOrderEntry> {
        if (html.isBlank()) return emptyList()
        val out = mutableListOf<InterimOrderEntry>()
        val rowRegex = Regex("""<tr[^>]*>(.*?)</tr>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val linkRegex = Regex("""<a[^>]*href=["']([^"']+\.pdf[^"']*)["'][^>]*>(.*?)</a>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        var idx = 0
        rowRegex.findAll(html).forEach { rm ->
            val rowHtml = rm.groupValues[1]
            val lm = linkRegex.find(rowHtml) ?: return@forEach
            idx++
            val href = lm.groupValues[1].trim().replace("&amp;", "&")
            val fullUrl = if (href.startsWith("http", ignoreCase = true)) href else "$SCI_BASE/${href.removePrefix("/")}"
            val dateText = cleanHtmlText(lm.groupValues[2])
            val rowText = cleanHtmlText(rowHtml)
            val labelSuffix = rowText.removePrefix(dateText).trim().ifBlank { "Supreme Court Order / Judgment" }
            out.add(
                InterimOrderEntry(
                    orderNumber = idx,
                    orderDate = dateText.ifBlank { "-" },
                    orderTitle = "$labelSuffix ($dateText)",
                    orderText = "Official Signed PDF from Supreme Court of India ($dateText)",
                    district = SCI_DISTRICT_NAME,
                    livePdfUrl = fullUrl
                )
            )
        }
        return out
    }

    fun parseSearchResultsHtml(html: String): List<DirectoryCaseRecord> {
        if (html.isBlank()) return emptyList()
        val out = mutableListOf<DirectoryCaseRecord>()
        val trRegex = Regex("""<tr([^>]*)>(.*?)</tr>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val tdRegex = Regex("""<td[^>]*>(.*?)</td>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        var idx = 0
        trRegex.findAll(html).forEach { m ->
            val attrs = m.groupValues[1]
            val body = m.groupValues[2]
            val cells = tdRegex.findAll(body).map { cleanHtmlText(it.groupValues[1]) }.toList()
            if (cells.size < 3) return@forEach

            val attrDiaryNo = Regex("""data-diary-no=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(attrs)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val attrDiaryYear = Regex("""data-diary-year=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(attrs)?.groupValues?.getOrNull(1)?.trim().orEmpty()

            val joined = cells.joinToString(" | ")
            if (joined.contains("Diary Number", ignoreCase = true) && joined.contains("Case Number", ignoreCase = true)) {
                return@forEach
            }

            val diaryText = cells.getOrNull(1).orEmpty()
            val diaryPair = if (attrDiaryNo.isNotBlank() && attrDiaryYear.isNotBlank()) {
                attrDiaryNo to attrDiaryYear
            } else {
                parseDiaryInput(diaryText, "")
            }
            val caseNoText = cells.getOrNull(2).orEmpty().ifBlank { diaryText }
            val partyText = cells.getOrNull(3).orEmpty().ifBlank { cells.getOrNull(2).orEmpty() }
            val statusText = cells.firstOrNull {
                it.equals("PENDING", true) || it.equals("DISPOSED", true) ||
                    it.contains("Pending", true) || it.contains("Disposed", true)
            }.orEmpty()
            val isDisposed = statusText.contains("disposed", ignoreCase = true)

            val parts = partyText.split(Regex("""\s+vs\.?\s+|\s+versus\s+""", RegexOption.IGNORE_CASE), limit = 2)
            val pet = parts.getOrNull(0)?.trim().orEmpty().ifBlank { partyText }
            val resp = parts.getOrNull(1)?.trim().orEmpty()

            if (diaryPair == null && caseNoText.isBlank()) return@forEach
            idx++
            val diaryComposite = diaryPair?.let { "${it.first}/${it.second}" }.orEmpty()
            val cnr = diaryPair?.let { "SCIN01${it.first.padStart(6, '0')}${it.second}" }.orEmpty()

            out.add(
                DirectoryCaseRecord(
                    cnrNumber = cnr,
                    caseNumber = caseNoText.ifBlank { "Diary No. $diaryComposite" },
                    filingNumber = if (diaryComposite.isNotBlank()) "Diary No. $diaryComposite" else diaryText,
                    firNumber = null,
                    caseType = caseNoText.substringBefore("No.").trim().ifBlank { "Supreme Court" },
                    title = partyText.ifBlank { caseNoText },
                    petitioner = pet,
                    respondent = resp,
                    advocate = "",
                    actSection = "",
                    courtTier = CourtTier.SUPREME_COURT,
                    state = SCI_STATE_NAME,
                    district = SCI_DISTRICT_NAME,
                    courtComplex = SCI_COMPLEX_NAME,
                    courtHall = SCI_STATE_NAME,
                    judgeName = "Supreme Court of India",
                    nextHearingDate = "",
                    stage = statusText.ifBlank { if (isDisposed) "Disposed" else "Pending" },
                    status = if (isDisposed) CaseStatus.DISPOSED else CaseStatus.PENDING,
                    courtEstablishment = SCI_STATE_NAME,
                    liveHistoryArgs = if (diaryComposite.isNotBlank()) {
                        LiveCaseHistoryArgs(
                            tier = CourtTier.SUPREME_COURT,
                            stateCode = "SC",
                            distCode = "ND",
                            courtComplexCode = "SCI",
                            courtCode = "",
                            caseNo = diaryComposite,
                            cino = cnr
                        )
                    } else null
                )
            )
        }
        return out
    }

    fun parseCauseListResultHtml(
        html: String,
        courtLabel: String,
        dateIso: String,
        listType: CauseListType
    ): List<CauseListEntry> {
        if (html.isBlank()) return emptyList()
        val out = mutableListOf<CauseListEntry>()
        val trRegex = Regex("""<tr([^>]*)>(.*?)</tr>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val tdRegex = Regex("""<td[^>]*>(.*?)</td>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val pdfRegex = Regex("""href=["']([^"']+\.pdf[^"']*)["']""", RegexOption.IGNORE_CASE)
        var serial = 0
        trRegex.findAll(html).forEach { m ->
            val attrs = m.groupValues[1]
            val body = m.groupValues[2]
            val rawCells = tdRegex.findAll(body).map { it.groupValues[1] }.toList()
            if (rawCells.size < 2) return@forEach
            val cells = rawCells.map(::cleanHtmlText)
            val joined = cells.joinToString(" ")
            if (joined.contains("Serial", ignoreCase = true) && joined.contains("Case", ignoreCase = true)) return@forEach

            val attrDiaryNo = Regex("""data-diary-no=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(attrs)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val attrDiaryYear = Regex("""data-diary-year=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                .find(attrs)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val pdfHref = pdfRegex.find(body)?.groupValues?.getOrNull(1)?.trim()

            serial++
            val parsedSerial = cells.firstOrNull()?.filter { it.isDigit() }?.toIntOrNull() ?: serial
            val titleText = cells.getOrNull(2).orEmpty().ifBlank { cells.getOrNull(1).orEmpty() }
            val caseNoText = cells.getOrNull(1).orEmpty().ifBlank { "Item $parsedSerial" }
            val advText = cells.getOrNull(3).orEmpty()
            val diaryComposite = if (attrDiaryNo.isNotBlank() && attrDiaryYear.isNotBlank()) {
                "$attrDiaryNo/$attrDiaryYear"
            } else {
                parseDiaryInput(joined, "")?.let { "${it.first}/${it.second}" }.orEmpty()
            }

            val stageLabel = if (listType == CauseListType.CRIMINAL) "Regular Hearing List" else "Miscellaneous List"
            val parts = titleText.split(Regex("""\s+vs\.?\s+""", RegexOption.IGNORE_CASE), limit = 2)

            val cnrForRow = if (attrDiaryNo.isNotBlank() && attrDiaryYear.isNotBlank()) {
                "SCIN01${attrDiaryNo.padStart(6, '0')}$attrDiaryYear"
            } else {
                ""
            }
            out.add(
                CauseListEntry(
                    serialNo = parsedSerial,
                    caseNumber = caseNoText,
                    cnrNumber = cnrForRow,
                    title = if (!pdfHref.isNullOrBlank() && titleText.isBlank()) "Supreme Court Cause List PDF" else titleText.ifBlank { caseNoText },
                    petitioner = parts.getOrNull(0)?.trim().orEmpty(),
                    respondent = parts.getOrNull(1)?.trim().orEmpty(),
                    advocate = advText,
                    stage = stageLabel,
                    courtHall = courtLabel,
                    judgeName = courtLabel,
                    listType = listType,
                    date = dateIso,
                    state = SCI_STATE_NAME,
                    district = SCI_DISTRICT_NAME,
                    courtComplex = SCI_COMPLEX_NAME,
                    courtTier = CourtTier.SUPREME_COURT,
                    stageGroup = if (!pdfHref.isNullOrBlank()) "$stageLabel (Official PDF)" else stageLabel,
                    liveHistoryArgs = if (diaryComposite.isNotBlank()) {
                        LiveCaseHistoryArgs(
                            tier = CourtTier.SUPREME_COURT,
                            stateCode = "SC",
                            distCode = "ND",
                            courtComplexCode = "SCI",
                            courtCode = "",
                            caseNo = diaryComposite,
                            cino = cnrForRow
                        )
                    } else null
                )
            )
        }
        return out
    }

    private fun splitBrLines(rawHtml: String): List<String> = rawHtml
        .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
        .split("\n")
        .map { cleanHtmlText(it).replace(Regex("""^\d+\s+"""), "").trim() }
        .filter { it.isNotBlank() }

    private fun cleanHtmlText(raw: String): String = raw
        .replace(Regex("""<[^>]+>"""), " ")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&#39;", "'")
        .replace(Regex("""\s+"""), " ")
        .trim()

    // =========================================================================
    // LOW-LEVEL HTTP TRANSPORT WITH COOKIE JAR
    // =========================================================================

    private fun absorbCookies(conn: HttpURLConnection) {
        val setCookies = conn.headerFields["Set-Cookie"] ?: conn.headerFields["set-cookie"] ?: return
        setCookies.forEach { header ->
            val pair = header.substringBefore(";").trim()
            val idx = pair.indexOf('=')
            if (idx > 0) {
                val k = pair.substring(0, idx).trim()
                val v = pair.substring(idx + 1).trim()
                if (k.isNotBlank()) sharedCookies[k] = v
            }
        }
    }

    private fun buildCookieHeader(): String =
        sharedCookies.entries.joinToString("; ") { "${it.key}=${it.value}" }

    private fun httpGetString(
        urlString: String,
        referer: String = "$SCI_BASE/",
        isAjax: Boolean = false
    ): String {
        val bytes = httpGetBytes(urlString, referer, isAjax)
        return String(bytes, StandardCharsets.UTF_8)
    }

    private fun httpGetBytes(
        urlString: String,
        referer: String = "$SCI_BASE/",
        isAjax: Boolean = false
    ): ByteArray {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", if (isAjax) "application/json, text/javascript, */*; q=0.01" else "text/html,application/xhtml+xml,image/png,*/*;q=0.8")
            setRequestProperty("Accept-Language", "en-IN,en;q=0.9")
            setRequestProperty("Referer", referer)
            if (isAjax) setRequestProperty("X-Requested-With", "XMLHttpRequest")
            val ck = buildCookieHeader()
            if (ck.isNotBlank()) setRequestProperty("Cookie", ck)
        }
        return try {
            val code = conn.responseCode
            absorbCookies(conn)
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val out = ByteArrayOutputStream()
            stream?.use { it.copyTo(out) }
            if (code !in 200..299) {
                throw IOException("Supreme Court portal returned HTTP $code")
            }
            out.toByteArray()
        } finally {
            conn.disconnect()
        }
    }

    private fun httpPostForm(
        urlString: String,
        formBody: String,
        referer: String
    ): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json, text/javascript, */*; q=0.01")
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            setRequestProperty("Origin", SCI_BASE)
            setRequestProperty("Referer", referer)
            setRequestProperty("X-Requested-With", "XMLHttpRequest")
            setRequestProperty("Accept-Language", "en-IN,en;q=0.9")
            val ck = buildCookieHeader()
            if (ck.isNotBlank()) setRequestProperty("Cookie", ck)
        }
        return try {
            val bytes = formBody.toByteArray(StandardCharsets.UTF_8)
            conn.outputStream.use { os ->
                os.write(bytes)
                os.flush()
            }
            val code = conn.responseCode
            absorbCookies(conn)
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IOException("Supreme Court portal returned HTTP $code")
            }
            text
        } finally {
            conn.disconnect()
        }
    }
}
