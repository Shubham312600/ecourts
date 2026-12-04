package com.example.network

import android.text.Html
import com.example.data.CaseActEntry
import com.example.data.CaseHistoryRecord
import com.example.data.CaseStatus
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
    private val DISPLAY_PDF_REGEX = Regex("""displayPdf\s*\(([^)]+)\)""", RegexOption.IGNORE_CASE)
    private val HREF_PDF_REGEX = Regex("""href=["']([^"']*pdf[^"']*)["']""", RegexOption.IGNORE_CASE)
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
     * Parses official eCourts Case Status search result tables into [DirectoryCaseRecord] list.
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
        val results = mutableListOf<DirectoryCaseRecord>()
        var currentCourtHeading = courtComplex

        for (rowMatch in TR_REGEX.findAll(html)) {
            val rowHtml = rowMatch.groupValues[1]
            val cells = TD_TH_REGEX.findAll(rowHtml).toList()
            if (cells.isEmpty()) continue

            val firstTag = cells.first().groupValues[1].lowercase()
            val firstText = unescapeInline(cells.first().groupValues[3])
            if (firstTag == "th" || firstText.equals("Sr No", true) || firstText.equals("Sr. No.", true)) {
                continue
            }

            if (cells.size == 1 || cells.first().groupValues[2].contains("colspan", ignoreCase = true)) {
                val heading = unescapeInline(cells.first().groupValues[3])
                if (heading.isNotBlank() && !heading.contains("Case Type", ignoreCase = true)) {
                    currentCourtHeading = heading
                }
                continue
            }

            if (cells.size < 3) continue

            val col1Text = unescapeInline(cells[1].groupValues[3])
            if (col1Text.isBlank() || col1Text.contains("Case Type/Case Number", ignoreCase = true)) continue

            val col2Text = unescapeHtml(cells[2].groupValues[3])
            val (petitioner, respondent, cleanTitle) = parsePartyColumn(col2Text)

            val historyArgs = extractViewHistoryArgs(
                rowHtml = rowHtml,
                tier = tier,
                defaultStateCode = stateCode,
                defaultDistCode = distCode,
                defaultComplexCode = complexCode
            )
            val cnr = historyArgs?.cino?.takeIf { it.isNotBlank() }
                ?: CNR_REGEX.find(rowHtml)?.groupValues?.getOrNull(1).orEmpty()

            val nextDateRaw = if (cells.size >= 4) {
                DATE_DDMMYYYY_REGEX.find(unescapeInline(cells[3].groupValues[3]))?.groupValues?.getOrNull(1).orEmpty()
            } else ""
            val nextDateIso = IndianCourtDirectory.formatDisplayToIsoDate(nextDateRaw)

            val (judgeName, _) = IndianCourtDirectory.parseJudgeNameAndDesignation(currentCourtHeading)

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
                    courtHall = currentCourtHeading,
                    judgeName = judgeName,
                    nextHearingDate = nextDateIso,
                    stage = "Live eCourts Record",
                    status = if (nextDateRaw.isBlank() && rowHtml.contains("Disposed", true)) CaseStatus.DISPOSED else CaseStatus.PENDING,
                    courtEstablishment = currentCourtHeading,
                    liveHistoryArgs = historyArgs
                )
            )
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
        // Extract Court Establishment heading
        val headingMatch = Regex("""<h[234][^>]*>(.*?)</h[234]>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .findAll(html)
            .map { unescapeInline(it.groupValues[1]) }
            .firstOrNull { h ->
                h.length in 5..140 &&
                    !h.equals("Case Details", true) &&
                    !h.equals("Case Status", true) &&
                    !h.equals("Petitioner and Advocate", true)
            }
        val courtEstablishment = headingMatch ?: courtComplex.ifBlank { "$district, $state" }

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

        // Parse Petitioner & Respondent blocks
        val petitioners = parsePartyAdvocateSection(html, isRespondent = false)
        val respondents = parsePartyAdvocateSection(html, isRespondent = true)

        // Parse Acts table
        val acts = parseActsTable(html)

        // Parse FIR Details
        val ps = kv("police station")
        val firNo = kv("fir number")
        val firYear = kv("year")
        val firDetails = if (ps.isNotBlank() || firNo.isNotBlank()) {
            FirDetails(
                policeStation = ps.ifBlank { "-" },
                firNumber = firNo.ifBlank { "-" },
                year = firYear.ifBlank { "-" }
            )
        } else null

        // Parse Hearing History table
        val historyEntries = parseHearingHistoryTable(html)

        // Parse Interim Orders / Orders table with real government PDF download links
        val interimOrders = parseInterimOrdersTable(
            html = html,
            judgeFallback = courtAndJudge,
            district = district
        )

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
            status = if (isDisposed) CaseStatus.DISPOSED else CaseStatus.PENDING
        )
    }

    private fun parsePartyAdvocateSection(html: String, isRespondent: Boolean): List<Pair<String, String>> {
        val marker = if (isRespondent) "Respondent and Advocate" else "Petitioner and Advocate"
        val classHint = if (isRespondent) "Respondent_Advocate_table" else "Petitioner_Advocate_table"

        val tableRegex = Regex(
            """<table[^>]*class=["'][^"']*$classHint[^"']*["'][^>]*>(.*?)</table>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val block = tableRegex.find(html)?.groupValues?.getOrNull(1) ?: run {
            val idx = html.indexOf(marker, ignoreCase = true)
            if (idx < 0) return emptyList()
            val after = html.substring(idx)
            val tableStart = after.indexOf("<table", ignoreCase = true)
            val tableEnd = after.indexOf("</table>", ignoreCase = true)
            if (tableStart in 0 until tableEnd) after.substring(tableStart, tableEnd) else ""
        }
        if (block.isBlank()) return emptyList()

        val text = unescapeHtml(block)
        val out = mutableListOf<Pair<String, String>>()
        var currentParty = ""
        var currentAdv = ""

        fun flush() {
            if (currentParty.isNotBlank()) {
                out.add(currentParty to currentAdv)
                currentParty = ""
                currentAdv = ""
            }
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

    private fun parseActsTable(html: String): List<CaseActEntry> {
        val idx = html.indexOf("Under Act", ignoreCase = true)
        if (idx < 0) return emptyList()
        val sliceStart = html.lastIndexOf("<table", idx, ignoreCase = true).coerceAtLeast(0)
        val sliceEnd = html.indexOf("</table>", idx, ignoreCase = true)
        if (sliceEnd <= sliceStart) return emptyList()
        val tableHtml = html.substring(sliceStart, sliceEnd)

        val acts = mutableListOf<CaseActEntry>()
        for (row in TR_REGEX.findAll(tableHtml)) {
            val cells = TD_TH_REGEX.findAll(row.groupValues[1]).toList()
            if (cells.size >= 2 && cells[0].groupValues[1].equals("td", true)) {
                val act = unescapeInline(cells[0].groupValues[3])
                val sec = unescapeInline(cells[1].groupValues[3])
                if (act.isNotBlank() && !act.contains("Under Act", true)) {
                    acts.add(CaseActEntry(actName = act, sections = sec.ifBlank { "-" }))
                }
            }
        }
        return acts
    }

    private fun parseHearingHistoryTable(html: String): List<HearingHistoryEntry> {
        val idx = html.indexOf("Business on Date", ignoreCase = true)
            .takeIf { it >= 0 }
            ?: html.indexOf("Business Date", ignoreCase = true)
        if (idx < 0) return emptyList()
        val sliceStart = html.lastIndexOf("<table", idx, ignoreCase = true).coerceAtLeast(0)
        val sliceEnd = html.indexOf("</table>", idx, ignoreCase = true)
        if (sliceEnd <= sliceStart) return emptyList()
        val tableHtml = html.substring(sliceStart, sliceEnd)

        val entries = mutableListOf<HearingHistoryEntry>()
        for (row in TR_REGEX.findAll(tableHtml)) {
            val cells = TD_TH_REGEX.findAll(row.groupValues[1]).toList()
            if (cells.size >= 4 && cells[0].groupValues[1].equals("td", true)) {
                val judge = unescapeInline(cells[0].groupValues[3])
                val bDate = unescapeInline(cells[1].groupValues[3])
                val hDate = unescapeInline(cells[2].groupValues[3])
                val purpose = unescapeInline(cells[3].groupValues[3])
                if (bDate.isNotBlank() && !bDate.contains("Business", true)) {
                    entries.add(
                        HearingHistoryEntry(
                            judge = judge.ifBlank { "-" },
                            businessDate = bDate,
                            nextHearingDate = hDate.ifBlank { "-" },
                            purpose = purpose.ifBlank { "-" },
                            proceedingsSummary = "Hearing recorded on $bDate before $judge. Purpose: $purpose. Next Hearing: ${hDate.ifBlank { "-" }}."
                        )
                    )
                }
            }
        }
        return entries
    }

    private fun parseInterimOrdersTable(
        html: String,
        judgeFallback: String,
        district: String
    ): List<InterimOrderEntry> {
        val idx = html.indexOf("Order Number", ignoreCase = true)
            .takeIf { it >= 0 }
            ?: html.indexOf("Interim Orders", ignoreCase = true)
        if (idx < 0) return emptyList()
        val tableStart = html.indexOf("<table", idx.coerceAtLeast(0) - 200.coerceAtMost(idx), ignoreCase = true)
            .takeIf { it >= 0 } ?: return emptyList()
        val tableEnd = html.indexOf("</table>", tableStart, ignoreCase = true)
        if (tableEnd <= tableStart) return emptyList()
        val tableHtml = html.substring(tableStart, tableEnd)

        val (judgeName, judgeDesig) = IndianCourtDirectory.parseJudgeNameAndDesignation(judgeFallback)
        val orders = mutableListOf<InterimOrderEntry>()
        var autoNum = 1

        for (row in TR_REGEX.findAll(tableHtml)) {
            val rowHtml = row.groupValues[1]
            val cells = TD_TH_REGEX.findAll(rowHtml).toList()
            if (cells.size >= 3 && cells[0].groupValues[1].equals("td", true)) {
                val numText = unescapeInline(cells[0].groupValues[3])
                val dateText = unescapeInline(cells[1].groupValues[3])
                val detailCellHtml = cells[2].groupValues[3]
                val detailText = unescapeInline(detailCellHtml)
                if (dateText.isBlank() || dateText.contains("Order Date", true)) continue

                val pdfParams = extractDisplayPdfParams(detailCellHtml)
                val hrefPdf = HREF_PDF_REGEX.find(detailCellHtml)?.groupValues?.getOrNull(1)

                orders.add(
                    InterimOrderEntry(
                        orderNumber = numText.filter { it.isDigit() }.toIntOrNull() ?: autoNum,
                        orderDate = dateText,
                        orderTitle = detailText.ifBlank { "Court Order" },
                        orderText = "Official court order dated $dateText uploaded on eCourts India. Tap Download Official PDF below to save or view the original court-signed PDF document.",
                        judgeName = judgeName,
                        judgeDesignation = judgeDesig,
                        district = district,
                        livePdfUrl = hrefPdf,
                        livePdfParams = pdfParams
                    )
                )
                autoNum++
            }
        }
        return orders
    }

    private fun extractDisplayPdfParams(cellHtml: String): Map<String, String> {
        val match = DISPLAY_PDF_REGEX.find(cellHtml) ?: return emptyMap()
        val args = splitJsArgs(match.groupValues[1])
        if (args.isEmpty()) return emptyMap()
        // Typical eCourts v6 signature: displayPdf('normal_v', 'case_val', 'court_code', 'filename', 'appFlag')
        // or displayPdf('encodedPath', 'court_code', 'cino', ...)
        val map = linkedMapOf<String, String>()
        args.forEachIndexed { idx, value ->
            map["arg$idx"] = value
        }
        // Heuristic detection of query-string style parameter (e.g. "normal_v=1&case_val=...&filename=...")
        val first = args.first()
        if (first.contains("=")) {
            first.split("&").forEach { pair ->
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    map[pair.substring(0, eq).trim()] = pair.substring(eq + 1).trim()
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
            searchBy = searchBy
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
}
