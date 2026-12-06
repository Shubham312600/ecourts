package com.example.network

import android.text.Html
import com.example.data.CaseActEntry
import com.example.data.CaseHistoryRecord
import com.example.data.CaseProcessEntry
import com.example.data.CaseStatus
import com.example.data.CaseTransferEntry
import com.example.data.CauseListEntry
import com.example.data.CauseListType
import com.example.data.CourtTier
import com.example.data.DirectoryCaseRecord
import com.example.data.ECourtsOption
import com.example.data.FirDetails
import com.example.data.HearingHistoryEntry
import com.example.data.IndianCourtDirectory
import com.example.data.InterimOrderEntry
import com.example.data.LiveCaseHistoryArgs
import org.json.JSONObject

/**
 * Pure HTML / JSON response parser for official eCourts India portals:
 *  - District Courts: https://services.ecourts.gov.in/ecourtindia_v6/
 *  - High Courts: https://hcservices.ecourts.gov.in/hcservices/
 */
object ECourtsHtmlParser {

    private val OPTION_OR_OPTGROUP_REGEX = Regex(
        """<optgroup\b[^>]*label=["']([^"']*)["'][^>]*>|<option\b([^>]*)>(.*?)</option>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val VALUE_ATTR_REGEX = Regex("""value\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
    private val APP_TOKEN_INPUT_REGEX = Regex(
        """name=["']app_token["'][^>]*value=["']([^"']+)["']|value=["']([^"']+)["'][^>]*name=["']app_token["']|id=["']app_token["'][^>]*value=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE
    )
    private val SELECT_BLOCK_REGEX = Regex(
        """<select\b[^>]*id=["']([^"']+)["'][^>]*>(.*?)</select>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val TR_REGEX = Regex("""<tr\b[^>]*>(.*?)</tr>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val TD_TH_REGEX = Regex("""<(td|th)\b([^>]*)>(.*?)</\1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val VIEW_HISTORY_REGEX = Regex("""viewHistory\s*\(([^)]+)\)""", RegexOption.IGNORE_CASE)
    private val DISPLAY_PDF_REGEX = Regex("""(?:displayPdf|display_pdf|openPdf)\s*\(([^)]+)\)""", RegexOption.IGNORE_CASE)
    private val HREF_PDF_REGEX = Regex("""href=["']([^"']*(?:pdf|display_pdf)[^"']*)["']""", RegexOption.IGNORE_CASE)
    private val DATE_DDMMYYYY_REGEX = Regex("""\b(\d{2}[-/]\d{2}[-/]\d{4})\b""")
    private val CNR_REGEX = Regex("""\b([A-Z]{4}[0-9A-Z]{12})\b""")

    fun unescapeHtml(raw: String): String {
        if (raw.isBlank()) return ""
        val withNewlines = raw
            .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""</p>|</div>|</tr>|</li>""", RegexOption.IGNORE_CASE), "\n")
        val decoded = Html.fromHtml(withNewlines, Html.FROM_HTML_MODE_LEGACY).toString()
        return decoded
            .replace('\u00A0', ' ')
            .lines()
            .map { it.trim().replace(Regex("""[ \t]{2,}"""), " ") }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .trim()
    }

    fun unescapeInline(raw: String): String =
        unescapeHtml(raw).replace('\n', ' ').replace(Regex("""\s{2,}"""), " ").trim()

    private val APP_TOKEN_QUERY_REGEX = Regex(
        """[?&]app_token=([a-zA-Z0-9_-]{8,})""",
        RegexOption.IGNORE_CASE
    )
    private val APP_TOKEN_JSON_REGEX = Regex(
        """"app_token"\s*:\s*"([a-zA-Z0-9_-]{8,})"""",
        RegexOption.IGNORE_CASE
    )
    private val APP_TOKEN_JS_REGEX = Regex(
        """app_token\s*[:=]\s*["']([a-zA-Z0-9_-]{8,})["']""",
        RegexOption.IGNORE_CASE
    )

    fun extractAppToken(htmlOrJson: String): String? {
        fun cleanCandidate(raw: String?): String? {
            val v = raw?.trim().orEmpty()
            if (v.length < 6) return null
            if (v.equals("undefined", true) || v.equals("null", true)) return null
            return v
        }

        val trimmed = htmlOrJson.trim()
        if (trimmed.startsWith("{")) {
            runCatching {
                val json = JSONObject(trimmed)
                cleanCandidate(json.optString("app_token"))?.let { return it }
            }
        }
        APP_TOKEN_JSON_REGEX.find(htmlOrJson)?.groupValues?.getOrNull(1)
            ?.let { cleanCandidate(it) }?.let { return it }

        APP_TOKEN_INPUT_REGEX.find(htmlOrJson)?.let { match ->
            match.groupValues.drop(1).firstNotNullOfOrNull { cleanCandidate(it) }?.let { return it }
        }
        APP_TOKEN_JS_REGEX.find(htmlOrJson)?.groupValues?.getOrNull(1)
            ?.let { cleanCandidate(it) }?.let { return it }

        APP_TOKEN_QUERY_REGEX.find(htmlOrJson)?.groupValues?.getOrNull(1)
            ?.let { cleanCandidate(it) }?.let { return it }

        return null
    }

    fun extractSelectBlockById(html: String, selectId: String): String {
        for (match in SELECT_BLOCK_REGEX.findAll(html)) {
            if (match.groupValues[1].equals(selectId, ignoreCase = true)) {
                return match.groupValues[2]
            }
        }
        return ""
    }

    fun parseSelectOptions(
        htmlSnippet: String,
        includeHeaders: Boolean = false
    ): List<ECourtsOption> {
        val options = mutableListOf<ECourtsOption>()
        val seen = mutableSetOf<String>()

        for (match in OPTION_OR_OPTGROUP_REGEX.findAll(htmlSnippet)) {
            val optGroupLabel = match.groupValues[1]
            if (optGroupLabel.isNotBlank()) {
                if (includeHeaders) {
                    val cleanHeader = unescapeInline(optGroupLabel)
                    if (cleanHeader.isNotBlank() && seen.add("H:$cleanHeader")) {
                        options.add(ECourtsOption(code = "", label = cleanHeader, isHeader = true))
                    }
                }
                continue
            }

            val attrs = match.groupValues[2]
            val labelRaw = match.groupValues[3]
            val label = unescapeInline(labelRaw)
            if (label.isBlank()) continue

            val value = VALUE_ATTR_REGEX.find(attrs)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val isDisabled = attrs.contains("disabled", ignoreCase = true)

            // Skip standard placeholder rows
            val lower = label.lowercase()
            val isPlaceholder = lower.startsWith("select ") ||
                lower == "select" ||
                lower == "--select--" ||
                lower == "all" ||
                (value == "0" && !isDisabled && !label.startsWith("-"))

            if (isPlaceholder) continue

            val looksLikeDividerHeader = isDisabled ||
                value.isBlank() ||
                value == "0" ||
                label.startsWith("---") ||
                (label.startsWith("-") && label.endsWith("-"))

            if (looksLikeDividerHeader) {
                if (includeHeaders && seen.add("H:$label")) {
                    options.add(ECourtsOption(code = "", label = label, isHeader = true))
                }
            } else {
                val key = "$value|$label"
                if (seen.add(key)) {
                    options.add(ECourtsOption(code = value, label = label, isHeader = false))
                }
            }
        }
        return options
    }

    /**
     * Parses High Court `#` / `~` delimited response strings returned by `hcservices/cases_qry/index_qry.php`
     * (e.g. `0~Select Bench#1~Principal Bench#2~Lucknow Bench`) as well as HTML `<option>` snippets.
     */
    fun parseHighCourtOptionResponse(raw: String, includeHeaders: Boolean = false): List<ECourtsOption> {
        val trimmed = raw.trim()
        if (trimmed.contains("<option", ignoreCase = true)) {
            return parseSelectOptions(trimmed, includeHeaders = includeHeaders)
        }
        val out = mutableListOf<ECourtsOption>()
        val entries = trimmed.split("#")
        for (entry in entries) {
            val parts = entry.split("~")
            if (parts.size >= 2) {
                val code = parts[0].trim()
                val label = unescapeInline(parts.drop(1).joinToString("~"))
                val lower = label.lowercase()
                if (code.isBlank() || code == "0" || lower.startsWith("select ") || lower == "select") continue
                out.add(ECourtsOption(code = code, label = label, isHeader = false))
            }
        }
        return out
    }

    /**
     * Parses official eCourts Cause List HTML table into full list of [CauseListEntry] items,
     * preserving stage sub-headers (Appearance, Petitioner Evidence, Arguments, etc.),
     * every single listed case (e.g. all 15+ real cases!), next hearing date shown below Case Number,
     * party names, petitioner/respondent advocates, and live `viewHistory(...)` arguments.
     */
    fun parseCauseListHtml(
        html: String,
        tier: CourtTier,
        state: String,
        stateCode: String,
        district: String,
        distCode: String,
        courtComplex: String,
        complexCode: String,
        courtLabel: String,
        dateIso: String,
        listType: CauseListType
    ): List<CauseListEntry> {
        val (judgeName, judgeDesig) = IndianCourtDirectory.parseJudgeNameAndDesignation(courtLabel)
        val results = mutableListOf<CauseListEntry>()
        var currentStage = "Listed Matters"
        var autoSerial = 1

        for (rowMatch in TR_REGEX.findAll(html)) {
            val rowHtml = rowMatch.groupValues[1]
            val cells = TD_TH_REGEX.findAll(rowHtml).toList()
            if (cells.isEmpty()) continue

            // Header row check
            val firstTag = cells.first().groupValues[1].lowercase()
            val firstText = unescapeInline(cells.first().groupValues[3])
            if (firstTag == "th" || firstText.equals("Sr No", true) || firstText.equals("Sr. No.", true) || firstText.equals("Sr", true)) {
                continue
            }

            // Stage sub-header row (usually colspan="4" or single cell row)
            if (cells.size == 1 || cells.first().groupValues[2].contains("colspan", ignoreCase = true)) {
                val candidateStage = unescapeInline(cells.first().groupValues[3])
                if (candidateStage.isNotBlank() &&
                    !candidateStage.contains("Case Number", ignoreCase = true) &&
                    !candidateStage.contains("Total", ignoreCase = true) &&
                    candidateStage.length <= 120
                ) {
                    currentStage = candidateStage
                }
                continue
            }

            if (cells.size < 3) continue

            val col0Text = unescapeInline(cells[0].groupValues[3])
            val serialNo = col0Text.filter { it.isDigit() }.toIntOrNull() ?: autoSerial

            val col1Html = cells[1].groupValues[3]
            val col1Lines = unescapeHtml(col1Html).lines().map { it.trim() }.filter { it.isNotEmpty() }
            val caseNumber = col1Lines.firstOrNull { line ->
                !line.equals("View", ignoreCase = true) &&
                    !line.startsWith("Next hearing", ignoreCase = true)
            } ?: continue

            val nextDateLine = col1Lines.drop(1).firstOrNull { line ->
                DATE_DDMMYYYY_REGEX.containsMatchIn(line) || line.contains("Next", ignoreCase = true)
            }.orEmpty()
            val nextDateClean = DATE_DDMMYYYY_REGEX.find(nextDateLine)?.groupValues?.getOrNull(1)
                ?: nextDateLine.removePrefix("Next hearing date:-").removePrefix("Next Hearing Date:").trim()

            val col2Text = unescapeHtml(cells[2].groupValues[3])
            val (petitioner, respondent, cleanTitle) = parsePartyColumn(col2Text)

            val col3Text = if (cells.size >= 4) unescapeHtml(cells[3].groupValues[3]) else ""
            val (petAdv, respAdv, combinedAdv) = parseAdvocateColumn(col3Text)

            val historyArgs = extractViewHistoryArgs(
                rowHtml = rowHtml,
                tier = tier,
                defaultStateCode = stateCode,
                defaultDistCode = distCode,
                defaultComplexCode = complexCode
            )

            val cnr = historyArgs?.cino?.takeIf { it.isNotBlank() }
                ?: CNR_REGEX.find(rowHtml)?.groupValues?.getOrNull(1).orEmpty()

            results.add(
                CauseListEntry(
                    serialNo = serialNo,
                    caseNumber = caseNumber.removePrefix("View").trim(),
                    cnrNumber = cnr,
                    title = cleanTitle,
                    petitioner = petitioner,
                    respondent = respondent,
                    advocate = combinedAdv.ifBlank { petAdv },
                    stage = currentStage,
                    courtHall = courtLabel,
                    judgeName = judgeName,
                    listType = listType,
                    date = dateIso,
                    state = state,
                    district = district,
                    courtComplex = courtComplex,
                    courtTier = tier,
                    judgeDesignation = judgeDesig,
                    stageGroup = currentStage,
                    caseType = caseNumber.substringBefore("/").trim(),
                    nextDateUnderCaseNo = nextDateClean,
                    respondentAdvocate = respAdv,
                    liveHistoryArgs = historyArgs
                )
            )
            autoSerial++
        }

        return results
    }

    /**
     * Parses official eCourts Case Status search result tables into [DirectoryCaseRecord] list,
     * preserving multi-establishment headings (e.g. "District and Session Court, Palwal",
     * "Civil Judge Senior Division, Palwal") and Bootstrap `<th scope="row">1</th>` data rows.
     */
    fun parseCaseStatusTableHtml(
        html: String,
        tier: CourtTier,
        state: String,
        stateCode: String,
        district: String,
        distCode: String,
        courtComplex: String,
        complexCode: String
    ): List<DirectoryCaseRecord> {
        if (html.isBlank()) return emptyList()
        val results = mutableListOf<DirectoryCaseRecord>()
        val seenKeys = mutableSetOf<String>()
        var currentCourtHeading = courtComplex

        fun cleanEstablishmentHeading(raw: String): String {
            val cleaned = raw
                .replace(Regex("""\s*\(\s*\d+\s*\)\s*$"""), "")
                .replace(Regex("""^\s*Court\s+Establishment\s*[:\-]\s*""", RegexOption.IGNORE_CASE), "")
                .trim()
            val lower = cleaned.lowercase()
            val isBoilerplate = cleaned.length < 4 ||
                cleaned.length > 140 ||
                lower.startsWith("total number") ||
                lower.startsWith("total cases") ||
                lower.contains("case type/case number") ||
                lower == "case status" ||
                lower == "search result" ||
                lower == "search results" ||
                lower == "sr no" ||
                lower == "sr. no." ||
                lower == "view"
            return if (isBoilerplate) "" else cleaned
        }

        fun isHeaderRow(cells: List<ParsedHtmlCell>): Boolean {
            if (cells.isEmpty()) return true
            val allTh = cells.all { it.tag == "th" }
            if (allTh) return true
            val firstText = cells.first().text.lowercase()
            val joined = cells.joinToString(" ") { it.text }.lowercase()
            if (firstText == "sr no" || firstText == "sr. no." || firstText == "sr" ||
                firstText == "sl no" || firstText == "sl. no." || firstText == "s.no" ||
                firstText.startsWith("sr no") || firstText.startsWith("sr. no")
            ) {
                return true
            }
            if (joined.contains("case type/case number") ||
                (joined.contains("case number") && joined.contains("party name")) ||
                (joined.contains("petitioner") && joined.contains("respondent") && !joined.contains(" vs "))
            ) {
                return true
            }
            return false
        }

        fun parseRow(cells: List<ParsedHtmlCell>, rowRawHtml: String) {
            if (cells.isEmpty()) return
            if (isHeaderRow(cells)) return

            if (cells.size == 1 || cells.first().attrs.contains("colspan", ignoreCase = true)) {
                val candidate = cleanEstablishmentHeading(cells.first().text)
                if (candidate.isNotBlank()) {
                    currentCourtHeading = candidate
                }
                return
            }

            if (cells.size < 2) return

            // Determine whether col0 is a serial number (e.g. "1", "2") or directly the case number
            val col0Text = cells[0].text
            val col0IsSerial = col0Text.isNotBlank() && col0Text.all { it.isDigit() || it == '.' }
            val caseIdx = if (col0IsSerial && cells.size >= 3) 1 else 0
            val partyIdx = caseIdx + 1
            if (partyIdx >= cells.size) return

            val rawCaseCell = unescapeHtml(cells[caseIdx].rawHtml)
            val caseLines = rawCaseCell.lines().map { it.trim() }.filter {
                it.isNotEmpty() && !it.equals("View", ignoreCase = true)
            }
            val col1Text = caseLines.firstOrNull().orEmpty().trim()
            if (col1Text.isBlank() ||
                col1Text.contains("Case Type/Case Number", ignoreCase = true) ||
                col1Text.equals("Case Number", ignoreCase = true) ||
                col1Text.equals("No Records Found", ignoreCase = true) ||
                col1Text.equals("Record not found", ignoreCase = true)
            ) return

            val col2Text = unescapeHtml(cells[partyIdx].rawHtml)
            val (petitioner, respondent, cleanTitle) = parsePartyColumn(col2Text)

            val historyArgs = extractViewHistoryArgs(
                rowHtml = rowRawHtml,
                tier = tier,
                defaultStateCode = stateCode,
                defaultDistCode = distCode,
                defaultComplexCode = complexCode
            )
            val cnr = historyArgs?.cino?.takeIf { it.isNotBlank() }
                ?: CNR_REGEX.find(rowRawHtml)?.groupValues?.getOrNull(1).orEmpty()

            val nextDateRaw = cells.drop(partyIdx + 1)
                .firstNotNullOfOrNull { c -> DATE_DDMMYYYY_REGEX.find(c.text)?.groupValues?.getOrNull(1) }
                .orEmpty()
            val nextDateIso = IndianCourtDirectory.formatDisplayToIsoDate(nextDateRaw)

            val estHeading = currentCourtHeading.ifBlank { courtComplex }
            val (judgeName, _) = IndianCourtDirectory.parseJudgeNameAndDesignation(estHeading)

            val dedupeKey = "${cnr.ifBlank { col1Text }}|${estHeading.lowercase()}|${cleanTitle.lowercase().take(40)}"
            if (!seenKeys.add(dedupeKey)) return

            results.add(
                DirectoryCaseRecord(
                    cnrNumber = cnr.ifBlank { col1Text },
                    caseNumber = col1Text,
                    filingNumber = col1Text,
                    firNumber = null,
                    caseType = col1Text.substringBefore("/").trim(),
                    title = cleanTitle.ifBlank { col1Text },
                    petitioner = petitioner,
                    respondent = respondent,
                    advocate = "",
                    actSection = "",
                    courtTier = tier,
                    state = state,
                    district = district,
                    courtComplex = courtComplex,
                    courtHall = estHeading,
                    judgeName = judgeName,
                    nextHearingDate = nextDateIso,
                    stage = "Live eCourts Record",
                    status = if (nextDateRaw.isBlank() && rowRawHtml.contains("Disposed", true)) CaseStatus.DISPOSED else CaseStatus.PENDING,
                    courtEstablishment = estHeading,
                    liveHistoryArgs = historyArgs
                )
            )
        }

        // Strategy 1: Table-by-table extraction preserves preceding establishment headings (<h3>/<h4>/<div>/<button>)
        val tables = extractAllHtmlTables(html)
        if (tables.isNotEmpty()) {
            for (table in tables) {
                val tableHeading = cleanEstablishmentHeading(table.precedingHeading)
                if (tableHeading.isNotBlank()) {
                    currentCourtHeading = tableHeading
                }
                for (rowCells in table.rows) {
                    val combinedRowHtml = rowCells.joinToString(" ") { it.rawHtml }
                    parseRow(rowCells, combinedRowHtml)
                }
            }
        }

        // Strategy 2: Direct <tr> scan fallback if HTML fragment contains bare <tr> rows without outer <table>
        if (results.isEmpty()) {
            currentCourtHeading = courtComplex
            for (rowMatch in TR_REGEX.findAll(html)) {
                val rowHtml = rowMatch.groupValues[1]
                val cells = TD_TH_REGEX.findAll(rowHtml).map { cellMatch ->
                    val rawCell = cellMatch.groupValues[3]
                    ParsedHtmlCell(
                        tag = cellMatch.groupValues[1].lowercase(),
                        attrs = cellMatch.groupValues[2],
                        rawHtml = rawCell,
                        text = unescapeInline(rawCell)
                    )
                }.toList()
                parseRow(cells, rowHtml)
            }
        }
        return results
    }

    /**
     * Parses a full live eCourts Case History HTML page (from `?p=home/viewHistory` or `?p=home/search_cnr`)
     * into a complete 9-section [CaseHistoryRecord] including real `displayPdf(...)` links on Interim Orders.
     */
    fun parseFullCaseHistoryHtml(
        html: String,
        tier: CourtTier,
        state: String,
        district: String,
        courtComplex: String,
        fallbackCaseNumber: String = "",
        fallbackCnr: String = ""
    ): CaseHistoryRecord {
        // Extract Court Establishment heading (skip generic section/modal titles)
        val ignoredHeadings = setOf(
            "case details",
            "case status",
            "case history",
            "petitioner and advocate",
            "respondent and advocate",
            "acts",
            "fir details",
            "history of case hearing",
            "interim orders",
            "final orders / judgements",
            "cnr number",
            "search by cnr",
            "ecourts services",
            "error",
            "alert",
            "warning",
            "please wait"
        )
        val headingMatch = Regex("""<h[1234][^>]*>(.*?)</h[1234]>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .findAll(html)
            .map { unescapeInline(it.groupValues[1]) }
            .firstOrNull { h ->
                h.length in 5..150 &&
                    h.lowercase() !in ignoredHeadings &&
                    !h.contains("record not found", ignoreCase = true) &&
                    !h.contains("does not exist", ignoreCase = true) &&
                    !h.contains("invalid captcha", ignoreCase = true)
            }
        val fallbackCourt = listOf(courtComplex, district, state)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(", ")
        val courtEstablishment = headingMatch ?: fallbackCourt

        // Parse all key-value rows across Case Details, Case Status, and FIR Details tables
        val kvMap = linkedMapOf<String, String>()
        for (rowMatch in TR_REGEX.findAll(html)) {
            val cells = TD_TH_REGEX.findAll(rowMatch.groupValues[1]).toList()
            if (cells.size >= 2) {
                var i = 0
                while (i + 1 < cells.size) {
                    val key = unescapeInline(cells[i].groupValues[3]).trimEnd(':').trim().lowercase()
                    val value = unescapeInline(cells[i + 1].groupValues[3])
                    if (key.isNotBlank() && value.isNotBlank() && !kvMap.containsKey(key)) {
                        kvMap[key] = value
                    }
                    i += 2
                }
            }
        }

        fun kv(vararg keys: String): String {
            for (k in keys) {
                kvMap.entries.firstOrNull { it.key.contains(k, ignoreCase = true) }?.let {
                    if (it.value.isNotBlank()) return it.value
                }
            }
            return ""
        }

        val caseType = kv("case type").ifBlank { fallbackCaseNumber.substringBefore("/").trim() }
        val filingNumber = kv("filing number").ifBlank { fallbackCaseNumber }
        val filingDate = kv("filing date").ifBlank { "-" }
        val regNumber = kv("registration number").ifBlank { fallbackCaseNumber }
        val regDate = kv("registration date").ifBlank { "-" }
        val rawCnr = kv("cnr number")
        val cnrNumber = CNR_REGEX.find(rawCnr)?.groupValues?.getOrNull(1)
            ?: CNR_REGEX.find(html)?.groupValues?.getOrNull(1)
            ?: fallbackCnr.ifBlank { "-" }

        val firstHearing = kv("first hearing date").ifBlank { "-" }
        val nextHearingRaw = kv("next hearing date", "decision date").ifBlank { "-" }
        val nextHearingClean = DATE_DDMMYYYY_REGEX.find(nextHearingRaw)?.groupValues?.getOrNull(1) ?: nextHearingRaw
        val nextHearingIso = IndianCourtDirectory.formatDisplayToIsoDate(nextHearingClean)
        val caseStage = kv("case stage", "nature of disposal", "case status").ifBlank { "Pending" }
        val courtAndJudge = kv("court number and judge").ifBlank { courtEstablishment }
        val isDisposed = caseStage.contains("disposed", true) || html.contains("Case Disposed", true)

        // Extract every HTML <table> cleanly (depth-safe so nested tables never truncate outer ones)
        val allTables = extractAllHtmlTables(html)

        // Parse Petitioner & Respondent blocks
        val petitioners = parsePartyAdvocateSection(html, isRespondent = false)
        val respondents = parsePartyAdvocateSection(html, isRespondent = true)

        // Parse Acts table
        val acts = parseActsTable(allTables, html)

        // Parse FIR Details (table + kv fallback)
        val firDetails = parseFirDetails(allTables, kvMap)

        // Parse Hearing History table
        val historyEntries = parseHearingHistoryTable(allTables)

        // Parse Case Transfer Details table
        val transferEntries = parseTransferDetailsTable(allTables)

        // Parse Interim Orders / Final Orders table with real government PDF download links
        val interimOrders = parseInterimOrdersTable(
            tables = allTables,
            judgeFallback = courtAndJudge,
            district = district
        )

        // Parse Processes table
        val processEntries = parseProcessesTable(allTables)

        val lastBusiness = historyEntries.lastOrNull()?.businessDate ?: firstHearing
        val lastOrderTitle = interimOrders.lastOrNull()?.orderTitle ?: "Order Sheet"

        return CaseHistoryRecord(
            courtEstablishment = courtEstablishment,
            filingNumber = filingNumber,
            filingDate = filingDate,
            registrationNumber = regNumber,
            registrationDate = regDate,
            cnrNumber = cnrNumber,
            firstHearingDate = firstHearing,
            nextHearingDate = nextHearingClean,
            nextHearingDateIso = nextHearingIso,
            caseStage = caseStage,
            courtNumberAndJudge = courtAndJudge,
            lastBusinessDate = lastBusiness,
            lastOrderTitle = lastOrderTitle,
            petitioners = petitioners.ifEmpty { listOf("Petitioner" to "") },
            respondents = respondents.ifEmpty { listOf("Respondent" to "") },
            acts = acts,
            firDetails = firDetails,
            history = historyEntries,
            interimOrders = interimOrders,
            courtTier = tier,
            state = state,
            district = district,
            courtComplex = courtComplex,
            caseType = caseType,
            status = if (isDisposed) CaseStatus.DISPOSED else CaseStatus.PENDING,
            transfers = transferEntries,
            processes = processEntries
        )
    }

    private data class ParsedHtmlCell(
        val tag: String,
        val attrs: String,
        val rawHtml: String,
        val text: String
    )

    private data class ParsedHtmlTable(
        val attrs: String,
        val precedingHeading: String,
        val rows: List<List<ParsedHtmlCell>>
    ) {
        val attrsLower: String get() = attrs.lowercase()
        val headingLower: String get() = precedingHeading.lowercase()
        val firstRowTextLower: String
            get() = rows.firstOrNull()?.joinToString(" | ") { it.text }?.lowercase().orEmpty()
        val headerRowsTextLower: String
            get() = rows.take(2).joinToString(" || ") { row -> row.joinToString(" | ") { it.text } }.lowercase()
    }

    private fun extractAllHtmlTables(html: String): List<ParsedHtmlTable> {
        val tables = mutableListOf<ParsedHtmlTable>()
        val tagRegex = Regex("""<(/?)table\b([^>]*)>""", RegexOption.IGNORE_CASE)
        val matches = tagRegex.findAll(html).toList()
        if (matches.isEmpty()) return emptyList()

        // Track opening tags with a stack so nested tables are extracted accurately without corruption
        val openStack = ArrayDeque<MatchResult>()
        val rawRanges = mutableListOf<Triple<Int, Int, String>>() // start, end, openAttrs
        for (m in matches) {
            val isClosing = m.groupValues[1] == "/"
            if (!isClosing) {
                openStack.addLast(m)
            } else if (openStack.isNotEmpty()) {
                val open = openStack.removeLast()
                rawRanges.add(Triple(open.range.last + 1, m.range.first, open.groupValues[2]))
            }
        }
        // Keep document order
        rawRanges.sortBy { it.first }

        val headingRegex = Regex(
            """<(?:h[1-6]|caption|div|span|p|label|th|b|strong)\b[^>]*>(.*?)</(?:h[1-6]|caption|div|span|p|label|th|b|strong)>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        for ((innerStart, innerEnd, attrs) in rawRanges) {
            if (innerEnd <= innerStart) continue
            val innerHtml = html.substring(innerStart, innerEnd)
            val lookbackStart = (innerStart - 450).coerceAtLeast(0)
            val beforeSlice = html.substring(lookbackStart, innerStart)
            val precedingHeading = headingRegex.findAll(beforeSlice)
                .map { unescapeInline(it.groupValues[1]) }
                .filter { it.length in 2..90 }
                .lastOrNull()
                .orEmpty()

            val rows = mutableListOf<List<ParsedHtmlCell>>()
            for (trMatch in TR_REGEX.findAll(innerHtml)) {
                val rowHtml = trMatch.groupValues[1]
                // Skip rows that themselves contain a nested <table> to avoid duplicating outer wrappers
                if (rowHtml.contains("<table", ignoreCase = true)) continue
                val cells = TD_TH_REGEX.findAll(rowHtml).map { cellMatch ->
                    val rawCell = cellMatch.groupValues[3]
                    ParsedHtmlCell(
                        tag = cellMatch.groupValues[1].lowercase(),
                        attrs = cellMatch.groupValues[2],
                        rawHtml = rawCell,
                        text = unescapeInline(rawCell)
                    )
                }.toList()
                if (cells.isNotEmpty()) rows.add(cells)
            }
            if (rows.isNotEmpty()) {
                tables.add(ParsedHtmlTable(attrs = attrs, precedingHeading = precedingHeading, rows = rows))
            }
        }
        return tables
    }

    private fun parsePartyAdvocateSection(html: String, isRespondent: Boolean): List<Pair<String, String>> {
        val markers = if (isRespondent) {
            listOf("Respondent and Advocate", "Respondents and Advocates", "Respondent(s)")
        } else {
            listOf("Petitioner and Advocate", "Petitioners and Advocates", "Petitioner(s)")
        }
        val classHints = if (isRespondent) {
            listOf("Respondent_Advocate_table", "Respondent_Advocate", "respondent_advocate")
        } else {
            listOf("Petitioner_Advocate_table", "Petitioner_Advocate", "petitioner_advocate")
        }

        fun looksLikeWrongSection(candidate: String): Boolean {
            val lower = candidate.lowercase()
            return lower.contains("under act") ||
                lower.contains("under section") ||
                lower.contains("hearing date") ||
                lower.contains("business on date") ||
                lower.contains("order number") ||
                lower.contains("police station")
        }

        var block = ""
        for (hint in classHints) {
            val tableRegex = Regex(
                """<(?:table|div|ul)[^>]*class=["'][^"']*$hint[^"']*["'][^>]*>(.*?)</(?:table|div|ul)>""",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
            )
            val candidate = tableRegex.find(html)?.groupValues?.getOrNull(1).orEmpty()
            if (candidate.isNotBlank() && !looksLikeWrongSection(candidate)) {
                block = candidate
                break
            }
        }

        if (block.isBlank()) {
            val markerIdx = markers.mapNotNull { m ->
                val i = html.indexOf(m, ignoreCase = true)
                if (i >= 0) i to m.length else null
            }.minByOrNull { it.first }

            if (markerIdx != null) {
                val afterMarker = html.substring((markerIdx.first + markerIdx.second).coerceAtMost(html.length))
                // Bound search before the next major section heading so Acts/History tables are never accidentally captured
                val stopMarkers = if (isRespondent) {
                    listOf("Acts", "Under Act", "FIR Details", "Case History", "Interim Orders", "Subordinate Court")
                } else {
                    listOf("Respondent and Advocate", "Respondents and Advocates", "Respondent(s)", "Acts", "Under Act")
                }
                val sectionEnd = stopMarkers.mapNotNull { stop ->
                    val idx = afterMarker.indexOf(stop, ignoreCase = true)
                    if (idx > 0) idx else null
                }.minOrNull() ?: afterMarker.length.coerceAtMost(3500)

                val boundedSlice = afterMarker.substring(0, sectionEnd)
                val tableStart = boundedSlice.indexOf("<table", ignoreCase = true)
                val tableEnd = boundedSlice.indexOf("</table>", ignoreCase = true)
                val candidate = if (tableStart in 0 until tableEnd) {
                    boundedSlice.substring(tableStart, tableEnd)
                } else {
                    boundedSlice
                }
                if (!looksLikeWrongSection(candidate)) {
                    block = candidate
                }
            }
        }
        if (block.isBlank()) return emptyList()

        val text = unescapeHtml(block)
        val out = mutableListOf<Pair<String, String>>()
        var currentParty = ""
        var currentAdv = ""

        fun flush() {
            val cleanedParty = currentParty.trim()
            if (cleanedParty.isNotBlank() &&
                !cleanedParty.equals("Petitioner and Advocate", ignoreCase = true) &&
                !cleanedParty.equals("Respondent and Advocate", ignoreCase = true) &&
                !cleanedParty.equals("Petitioner", ignoreCase = true) &&
                !cleanedParty.equals("Respondent", ignoreCase = true)
            ) {
                out.add(cleanedParty to currentAdv.trim())
            }
            currentParty = ""
            currentAdv = ""
        }

        for (rawLine in text.lines()) {
            val line = rawLine.trim()
            if (line.isBlank()) continue
            if (line.startsWith("Advocate", ignoreCase = true)) {
                val adv = line.substringAfter("-", line.substringAfter(":", line)).trim()
                currentAdv = if (currentAdv.isBlank()) adv else "$currentAdv, $adv"
            } else {
                flush()
                currentParty = line.replace(Regex("""^\d+\)\s*"""), "").trim()
            }
        }
        flush()
        return out
    }

    private fun parseActsTable(tables: List<ParsedHtmlTable>, html: String): List<CaseActEntry> {
        val matchingTables = tables.filter { tbl ->
            tbl.attrsLower.contains("acts_table") ||
                tbl.attrsLower.contains("act_table") ||
                (tbl.headerRowsTextLower.contains("under act") && tbl.headerRowsTextLower.contains("section")) ||
                tbl.headingLower.equals("acts", ignoreCase = true) ||
                tbl.headingLower.equals("act", ignoreCase = true)
        }

        val acts = mutableListOf<CaseActEntry>()
        val seen = mutableSetOf<String>()
        for (tbl in matchingTables) {
            for (row in tbl.rows) {
                if (row.size < 2) continue
                val act = row[0].text
                val sec = row[1].text
                val lowerAct = act.lowercase()
                if (act.isBlank() ||
                    lowerAct.contains("under act") ||
                    lowerAct == "act" ||
                    lowerAct == "acts" ||
                    lowerAct.contains("sr no")
                ) continue
                if (seen.add("$act|$sec")) {
                    acts.add(CaseActEntry(actName = act, sections = sec.ifBlank { "-" }))
                }
            }
        }
        if (acts.isNotEmpty()) return acts

        // Secondary fallback if Acts are placed in a loose non-standard block
        val idx = html.indexOf("Under Act", ignoreCase = true)
        if (idx >= 0) {
            val sliceStart = html.lastIndexOf("<table", idx, ignoreCase = true).coerceAtLeast(0)
            val sliceEnd = html.indexOf("</table>", idx, ignoreCase = true)
            if (sliceEnd > sliceStart) {
                for (row in TR_REGEX.findAll(html.substring(sliceStart, sliceEnd))) {
                    val cells = TD_TH_REGEX.findAll(row.groupValues[1]).toList()
                    if (cells.size >= 2) {
                        val act = unescapeInline(cells[0].groupValues[3])
                        val sec = unescapeInline(cells[1].groupValues[3])
                        if (act.isNotBlank() && !act.contains("Under Act", true) && seen.add("$act|$sec")) {
                            acts.add(CaseActEntry(actName = act, sections = sec.ifBlank { "-" }))
                        }
                    }
                }
            }
        }
        return acts
    }

    private fun parseFirDetails(tables: List<ParsedHtmlTable>, kvMap: Map<String, String>): FirDetails? {
        val firTable = tables.firstOrNull { tbl ->
            tbl.attrsLower.contains("fir_details_table") ||
                tbl.headingLower.contains("fir details")
        }
        var ps = ""
        var firNo = ""
        var firYear = ""
        if (firTable != null) {
            for (row in firTable.rows) {
                var i = 0
                while (i + 1 < row.size) {
                    val k = row[i].text.lowercase()
                    val v = row[i + 1].text
                    when {
                        k.contains("police station") && ps.isBlank() -> ps = v
                        k.contains("fir number") && firNo.isBlank() -> firNo = v
                        k.contains("year") && firYear.isBlank() -> firYear = v
                    }
                    i += 2
                }
            }
        }
        if (ps.isBlank()) ps = kvMap.entries.firstOrNull { it.key.contains("police station", true) }?.value.orEmpty()
        if (firNo.isBlank()) firNo = kvMap.entries.firstOrNull { it.key.contains("fir number", true) }?.value.orEmpty()
        if (firYear.isBlank()) firYear = kvMap.entries.firstOrNull { it.key == "year" || it.key.contains("fir year", true) }?.value.orEmpty()
        return if (ps.isNotBlank() || firNo.isNotBlank()) {
            FirDetails(
                policeStation = ps.ifBlank { "-" },
                firNumber = firNo.ifBlank { "-" },
                year = firYear.ifBlank { "-" }
            )
        } else null
    }

    private fun parseHearingHistoryTable(tables: List<ParsedHtmlTable>): List<HearingHistoryEntry> {
        val matchingTables = tables.filter { tbl ->
            tbl.attrsLower.contains("history_table") ||
                (tbl.headerRowsTextLower.contains("business") &&
                    (tbl.headerRowsTextLower.contains("hearing date") || tbl.headerRowsTextLower.contains("purpose"))) ||
                tbl.headingLower.contains("case history")
        }

        val entries = mutableListOf<HearingHistoryEntry>()
        val seen = mutableSetOf<String>()
        for (tbl in matchingTables) {
            for (row in tbl.rows) {
                if (row.size < 3) continue
                val judge = row[0].text
                val bDate = row[1].text
                val hDate = row[2].text
                val purpose = row.getOrNull(3)?.text.orEmpty()

                val lowerJudge = judge.lowercase()
                val lowerBDate = bDate.lowercase()
                if (lowerJudge == "judge" ||
                    lowerBDate.contains("business") ||
                    lowerJudge.contains("transfer date") ||
                    lowerJudge.contains("order number") ||
                    lowerJudge.contains("process id")
                ) continue
                if (bDate.isBlank() && hDate.isBlank() && purpose.isBlank()) continue

                val key = "$judge|$bDate|$hDate|$purpose"
                if (seen.add(key)) {
                    entries.add(
                        HearingHistoryEntry(
                            judge = judge.ifBlank { "-" },
                            businessDate = bDate.ifBlank { "-" },
                            nextHearingDate = hDate.ifBlank { "-" },
                            purpose = purpose.ifBlank { "-" },
                            proceedingsSummary = "Hearing recorded on ${bDate.ifBlank { "-" }} before ${judge.ifBlank { "Presiding Officer" }}. Purpose: ${purpose.ifBlank { "-" }}. Next Hearing: ${hDate.ifBlank { "-" }}."
                        )
                    )
                }
            }
        }
        return entries
    }

    private fun parseTransferDetailsTable(tables: List<ParsedHtmlTable>): List<CaseTransferEntry> {
        val matchingTables = tables.filter { tbl ->
            tbl.attrsLower.contains("transfer_table") ||
                tbl.headerRowsTextLower.contains("transfer date") ||
                (tbl.headerRowsTextLower.contains("from court") && tbl.headerRowsTextLower.contains("to court")) ||
                tbl.headingLower.contains("case transfer")
        }

        val transfers = mutableListOf<CaseTransferEntry>()
        val seen = mutableSetOf<String>()
        for (tbl in matchingTables) {
            for (row in tbl.rows) {
                if (row.size < 3) continue
                val date = row[0].text
                val fromCourt = row[1].text
                val toCourt = row[2].text
                val lowerDate = date.lowercase()
                if (date.isBlank() ||
                    lowerDate.contains("transfer date") ||
                    lowerDate.contains("registration") ||
                    fromCourt.lowercase().contains("from court")
                ) continue
                if (seen.add("$date|$fromCourt|$toCourt")) {
                    transfers.add(
                        CaseTransferEntry(
                            transferDate = date,
                            fromCourtAndJudge = fromCourt.ifBlank { "-" },
                            toCourtAndJudge = toCourt.ifBlank { "-" }
                        )
                    )
                }
            }
        }
        return transfers
    }

    private fun parseInterimOrdersTable(
        tables: List<ParsedHtmlTable>,
        judgeFallback: String,
        district: String
    ): List<InterimOrderEntry> {
        val matchingTables = tables.filter { tbl ->
            tbl.attrsLower.contains("order_table") ||
                tbl.headerRowsTextLower.contains("order number") ||
                tbl.headerRowsTextLower.contains("order date") ||
                tbl.headerRowsTextLower.contains("order details") ||
                tbl.headingLower.contains("interim order") ||
                tbl.headingLower.contains("final order") ||
                tbl.headingLower.contains("judgement") ||
                tbl.headingLower.contains("judgment") ||
                tbl.rows.any { r ->
                    r.any { cell ->
                        cell.rawHtml.contains("displayPdf", ignoreCase = true) ||
                            HREF_PDF_REGEX.containsMatchIn(cell.rawHtml)
                    }
                }
        }

        val (judgeName, judgeDesig) = IndianCourtDirectory.parseJudgeNameAndDesignation(judgeFallback)
        val orders = mutableListOf<InterimOrderEntry>()
        val seen = mutableSetOf<String>()
        var autoNum = 1

        for (tbl in matchingTables) {
            for (row in tbl.rows) {
                if (row.size < 2) continue
                val rowHtmlCombined = row.joinToString(" ") { it.rawHtml }
                val hasPdfMarker = rowHtmlCombined.contains("displayPdf", ignoreCase = true) ||
                    HREF_PDF_REGEX.containsMatchIn(rowHtmlCombined)

                val numText: String
                val dateText: String
                val detailCell: ParsedHtmlCell
                if (row.size >= 3) {
                    numText = row[0].text
                    dateText = row[1].text
                    detailCell = row[2]
                } else {
                    numText = autoNum.toString()
                    dateText = row[0].text
                    detailCell = row[1]
                }

                val detailCellHtml = detailCell.rawHtml
                val detailText = detailCell.text

                val lowerNum = numText.lowercase()
                val lowerDate = dateText.lowercase()
                if (lowerNum.contains("order number") ||
                    lowerDate.contains("order date") ||
                    lowerNum.contains("sr") ||
                    lowerDate.contains("business on date") ||
                    lowerNum.contains("process id")
                ) continue
                if (dateText.isBlank() && !hasPdfMarker) continue

                val pdfOnClick = extractDisplayPdfOnClick(detailCellHtml) ?: extractDisplayPdfOnClick(rowHtmlCombined)
                val pdfParams = extractDisplayPdfParams(detailCellHtml).ifEmpty { extractDisplayPdfParams(rowHtmlCombined) }
                val hrefPdf = HREF_PDF_REGEX.find(detailCellHtml)?.groupValues?.getOrNull(1)
                    ?: HREF_PDF_REGEX.find(rowHtmlCombined)?.groupValues?.getOrNull(1)

                val cleanDate = DATE_DDMMYYYY_REGEX.find(dateText)?.groupValues?.getOrNull(1)
                    ?: DATE_DDMMYYYY_REGEX.find(detailText)?.groupValues?.getOrNull(1)
                    ?: dateText.ifBlank { "-" }
                val orderNo = numText.filter { it.isDigit() }.toIntOrNull() ?: autoNum
                val key = "$orderNo|$cleanDate|${pdfOnClick ?: hrefPdf ?: detailText}"
                if (seen.add(key)) {
                    orders.add(
                        InterimOrderEntry(
                            orderNumber = orderNo,
                            orderDate = cleanDate,
                            orderTitle = detailText.ifBlank { "Court Order #$orderNo" },
                            orderText = "Official court order dated $cleanDate uploaded on eCourts India. Tap Open PDF or Explain with AI to read the original court-signed PDF document.",
                            judgeName = judgeName,
                            judgeDesignation = judgeDesig,
                            district = district,
                            livePdfUrl = hrefPdf,
                            livePdfParams = pdfParams,
                            livePdfOnClick = pdfOnClick
                        )
                    )
                    autoNum++
                }
            }
        }
        return orders
    }

    private fun parseProcessesTable(tables: List<ParsedHtmlTable>): List<CaseProcessEntry> {
        val matchingTables = tables.filter { tbl ->
            tbl.attrsLower.contains("process_table") ||
                tbl.headerRowsTextLower.contains("process id") ||
                (tbl.headerRowsTextLower.contains("process date") && tbl.headerRowsTextLower.contains("process title")) ||
                tbl.headingLower == "processes" ||
                tbl.headingLower.contains("process details")
        }

        val processes = mutableListOf<CaseProcessEntry>()
        val seen = mutableSetOf<String>()
        for (tbl in matchingTables) {
            for (row in tbl.rows) {
                if (row.size < 3) continue
                val pid = row[0].text
                val pDate = row[1].text
                val pTitle = row[2].text
                val lowerPid = pid.lowercase()
                if (pid.isBlank() ||
                    lowerPid.contains("process id") ||
                    pDate.lowercase().contains("process date")
                ) continue
                if (seen.add("$pid|$pDate|$pTitle")) {
                    processes.add(
                        CaseProcessEntry(
                            processId = pid,
                            processDate = pDate.ifBlank { "-" },
                            processTitle = pTitle.ifBlank { "-" }
                        )
                    )
                }
            }
        }
        return processes
    }

    private fun extractDisplayPdfOnClick(cellHtml: String): String? {
        val match = DISPLAY_PDF_REGEX.find(cellHtml) ?: return null
        return match.value.trim()
    }

    private fun extractDisplayPdfParams(cellHtml: String): Map<String, String> {
        val match = DISPLAY_PDF_REGEX.find(cellHtml) ?: return emptyMap()
        val args = splitJsArgs(match.groupValues[1])
        if (args.isEmpty()) return emptyMap()
        val map = linkedMapOf<String, String>()
        args.forEachIndexed { idx, value ->
            map["arg$idx"] = value
        }
        // Heuristic detection of query-string style parameter (e.g. "home/display_pdf&normal_v=1&case_val=...&filename=...")
        val first = args.first()
        if (first.contains("=")) {
            val queryPart = first.substringAfter("?", first)
            queryPart.split("&").forEach { pair ->
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    val key = pair.substring(0, eq).trim()
                    val value = pair.substring(eq + 1).trim()
                    if (key.isNotBlank() && !key.contains("/")) {
                        map[key] = value
                    }
                }
            }
        }
        return map
    }

    private fun extractViewHistoryArgs(
        rowHtml: String,
        tier: CourtTier,
        defaultStateCode: String,
        defaultDistCode: String,
        defaultComplexCode: String
    ): LiveCaseHistoryArgs? {
        val match = VIEW_HISTORY_REGEX.find(rowHtml) ?: return null
        val args = splitJsArgs(match.groupValues[1])
        if (args.size < 2) return null

        // Official eCourts v6 signature:
        // viewHistory(case_no, cino, court_code, hideparty, search_flag, state_code, dist_code, court_complex_code, search_by)
        val caseNo = args.getOrElse(0) { "" }
        val cino = args.getOrElse(1) { "" }
        val courtCode = args.getOrElse(2) { "" }
        val hideParty = args.getOrElse(3) { "" }
        val searchFlag = args.getOrElse(4) { "CScaseNumber" }.ifBlank { "CScaseNumber" }
        val stateCode = args.getOrElse(5) { defaultStateCode }.ifBlank { defaultStateCode }
        val distCode = args.getOrElse(6) { defaultDistCode }.ifBlank { defaultDistCode }
        val complexCode = args.getOrElse(7) { defaultComplexCode }.ifBlank { defaultComplexCode }
        val searchBy = args.getOrElse(8) { "" }

        return LiveCaseHistoryArgs(
            tier = tier,
            stateCode = stateCode,
            distCode = distCode,
            courtComplexCode = complexCode,
            courtCode = courtCode,
            caseNo = caseNo,
            cino = cino,
            hideParty = hideParty,
            searchFlag = searchFlag,
            searchBy = searchBy,
            rawOnClickJs = match.value.trim()
        )
    }

    private fun splitJsArgs(rawArgs: String): List<String> {
        val out = mutableListOf<String>()
        val current = StringBuilder()
        var inQuote: Char? = null
        for (ch in rawArgs) {
            when {
                inQuote != null -> {
                    if (ch == inQuote) {
                        inQuote = null
                    } else {
                        current.append(ch)
                    }
                }
                ch == '\'' || ch == '"' -> inQuote = ch
                ch == ',' -> {
                    out.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        if (current.isNotEmpty() || rawArgs.trimEnd().endsWith(",")) {
            out.add(current.toString().trim())
        }
        return out
    }

    private fun parsePartyColumn(raw: String): Triple<String, String, String> {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return Triple("", "", "")

        val vsIndex = lines.indexOfFirst {
            it.equals("versus", true) || it.equals("vs", true) || it.equals("vs.", true) || it.equals("v/s", true)
        }
        if (vsIndex > 0 && vsIndex < lines.lastIndex) {
            val pet = lines.subList(0, vsIndex).joinToString(" ")
            val resp = lines.subList(vsIndex + 1, lines.size).joinToString(" ")
            return Triple(pet, resp, "$pet\nVersus\n$resp")
        }

        val joined = lines.joinToString(" ")
        val splitRegex = Regex("""\s+(?:versus|vs\.?|v/s)\s+""", RegexOption.IGNORE_CASE)
        val parts = joined.split(splitRegex, limit = 2)
        return if (parts.size == 2) {
            val pet = parts[0].trim()
            val resp = parts[1].trim()
            Triple(pet, resp, "$pet\nVersus\n$resp")
        } else {
            Triple(joined, "", joined)
        }
    }

    private fun parseAdvocateColumn(raw: String): Triple<String, String, String> {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return Triple("", "", "")

        val sepIdx = lines.indexOfFirst {
            it.equals("versus", true) || it.equals("vs", true) || it.equals("vs.", true) || it.startsWith("---")
        }
        return if (sepIdx > 0 && sepIdx < lines.lastIndex) {
            val petAdv = lines.subList(0, sepIdx).joinToString(", ")
            val respAdv = lines.subList(sepIdx + 1, lines.size).joinToString(", ")
            Triple(petAdv, respAdv, "$petAdv\nvs\n$respAdv")
        } else {
            val all = lines.joinToString("\n")
            Triple(lines.first(), lines.drop(1).joinToString(", "), all)
        }
    }

    /**
     * Normalizes an Indian eCourts 16-character CNR (`^[A-Z]{4}[0-9]{12}$`).
     * Automatically repairs common OCR / voice / typing lookalikes in the 12-digit numeric tail
     * (e.g., `HRPLO10020272025` -> `HRPL010020272025` where `O` was typed instead of `0`).
     */
    fun normalizeIndianCnr(raw: String): String {
        val stripped = raw.uppercase().filter { it.isLetterOrDigit() }
        if (stripped.length != 16) return stripped.take(16)
        val prefix = stripped.substring(0, 4)
        if (!prefix.all { it in 'A'..'Z' }) return stripped
        val tail = buildString(12) {
            for (ch in stripped.substring(4, 16)) {
                append(
                    when (ch) {
                        'O', 'Q', 'D' -> '0'
                        'I', 'L' -> '1'
                        'S' -> '5'
                        'B' -> '8'
                        else -> ch
                    }
                )
            }
        }
        return prefix + tail
    }

    fun isValidIndianCnr(cnr: String): Boolean {
        val normalized = normalizeIndianCnr(cnr)
        return normalized.length == 16 &&
            normalized.substring(0, 4).all { it in 'A'..'Z' } &&
            normalized.substring(4, 16).all { it in '0'..'9' }
    }

    /**
     * Detects explicit eCourts error / rejection / not-found HTML snippets so they are never
     * mistaken for a valid Case History page.
     */
    fun extractServerErrorFromHtml(html: String): String? {
        val plain = unescapeInline(html).trim()
        val lower = plain.lowercase()
        val hasRealCaseMarkers = html.contains("Case Details", ignoreCase = true) &&
            (html.contains("Filing Number", ignoreCase = true) ||
                html.contains("Registration Number", ignoreCase = true) ||
                html.contains("First Hearing Date", ignoreCase = true) ||
                html.contains("Petitioner and Advocate", ignoreCase = true))
        if (hasRealCaseMarkers) return null

        return when {
            "invalid captcha" in lower ||
                "captcha does not match" in lower ||
                "captcha code does not match" in lower ||
                "wrong captcha" in lower ||
                "please enter valid captcha" in lower ||
                "enter valid captcha" in lower ->
                "Invalid CAPTCHA code. Please enter the refreshed CAPTCHA and try again."

            "invalid request" in lower || "session expired" in lower ->
                "eCourts session expired. Please enter the refreshed CAPTCHA and try again."

            "enter valid 16" in lower || "valid 16 digit" in lower || "invalid cnr" in lower ->
                "Invalid 16-character CNR format. Official eCourts CNRs have 4 letters + 12 digits (e.g. HRPL010020272025)."

            "this case code does not" in lower ||
                "case code does not exist" in lower ||
                "cnr does not exist" in lower ->
                "No case found matching this CNR number on official eCourts. Please double-check all 16 characters."

            "record not found" in lower || "no record found" in lower || "no records found" in lower ->
                "No case record found on official eCourts for this CNR number."

            else -> null
        }
    }

    /**
     * Verifies that a parsed [CaseHistoryRecord] came from real eCourts case HTML rather than
     * an empty string, CAPTCHA fragment, or error alert that filled every field with placeholders.
     */
    fun hasMeaningfulCaseHistory(
        record: CaseHistoryRecord,
        rawHtml: String,
        fallbackCnr: String
    ): Boolean {
        val normFallback = fallbackCnr.trim().uppercase()
        val hasRealCaseType = record.caseType.isNotBlank() &&
            !record.caseType.equals(normFallback, ignoreCase = true) &&
            record.caseType != "-"
        val hasRealFiling = record.filingDate.isNotBlank() && record.filingDate != "-"
        val hasRealReg = record.registrationDate.isNotBlank() && record.registrationDate != "-"
        val hasRealDates = (record.firstHearingDate.isNotBlank() && record.firstHearingDate != "-") ||
            (record.nextHearingDate.isNotBlank() && record.nextHearingDate != "-")
        val hasRealParties = record.petitioners.any {
            it.first.isNotBlank() && !it.first.equals("Petitioner", ignoreCase = true)
        } || record.respondents.any {
            it.first.isNotBlank() && !it.first.equals("Respondent", ignoreCase = true)
        }
        val hasRealTables = record.history.isNotEmpty() ||
            record.interimOrders.isNotEmpty() ||
            record.acts.isNotEmpty() ||
            record.firDetails != null ||
            record.transfers.isNotEmpty() ||
            record.processes.isNotEmpty()
        val hasHtmlCaseStructure = rawHtml.contains("Case Details", ignoreCase = true) &&
            (rawHtml.contains("Filing Number", ignoreCase = true) ||
                rawHtml.contains("Registration Number", ignoreCase = true) ||
                rawHtml.contains("Petitioner and Advocate", ignoreCase = true))

        return hasRealCaseType || hasRealFiling || hasRealReg || hasRealDates ||
            hasRealParties || hasRealTables || hasHtmlCaseStructure
    }
}
