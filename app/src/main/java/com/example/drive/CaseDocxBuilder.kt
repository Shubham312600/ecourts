package com.example.drive

import com.example.data.CaseHistoryRecord
import com.example.data.InterimOrderEntry
import com.example.data.SavedCase
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin OOXML (.docx) generator producing genuine Microsoft Word & Google Docs
 * compatible legal case dossiers with zero third-party dependency overhead.
 */
object CaseDocxBuilder {

    fun buildCaseDetailsAndOrderDocx(
        record: CaseHistoryRecord,
        order: InterimOrderEntry? = record.interimOrders.maxByOrNull { it.orderNumber },
        aiOrderExplanation: String? = null
    ): ByteArray {
        val body = buildString {
            appendTitle("eCOURTS AI — CASE DOSSIER & COURT ORDER")
            appendSubtitle("${record.title}  •  ${record.registrationNumber.ifBlank { record.cnrNumber }}")
            appendMetaLine("Generated on ${LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))}  |  ${record.courtEstablishment.ifBlank { record.courtComplex }}")

            appendSectionHeading("1. Case Summary")
            val summaryRows = listOf(
                "Case Title" to record.title,
                "Case / Registration No." to record.registrationNumber.ifBlank { "Not listed" },
                "CNR Number" to record.cnrNumber.ifBlank { "Not listed" },
                "Case Type" to record.caseType.ifBlank { "Not listed" },
                "Filing Number & Date" to listOf(record.filingNumber, record.filingDate).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Not listed" },
                "Registration Date" to record.registrationDate.ifBlank { "Not listed" },
                "Court Establishment" to record.courtEstablishment.ifBlank { record.courtComplex.ifBlank { "${record.district}, ${record.state}" } },
                "Court Hall & Judge" to record.courtNumberAndJudge.ifBlank { "Not listed" },
                "Case Status / Stage" to "${record.status.label} — ${record.caseStage.ifBlank { "Not listed" }}",
                "First Hearing Date" to record.firstHearingDate.ifBlank { "Not listed" },
                "Next Hearing Date" to record.nextHearingDate.ifBlank { "Not listed" }
            )
            appendTwoColumnTable(summaryRows)

            if (record.petitioners.isNotEmpty() || record.respondents.isNotEmpty()) {
                appendSectionHeading("2. Parties & Advocates")
                if (record.petitioners.isNotEmpty()) {
                    appendSubHeading("Petitioner(s)")
                    record.petitioners.forEachIndexed { idx, (name, adv) ->
                        val line = if (adv.isNotBlank()) "${idx + 1}. $name (Advocate: $adv)" else "${idx + 1}. $name"
                        appendParagraph(line)
                    }
                }
                if (record.respondents.isNotEmpty()) {
                    appendSubHeading("Respondent(s)")
                    record.respondents.forEachIndexed { idx, (name, adv) ->
                        val line = if (adv.isNotBlank()) "${idx + 1}. $name (Advocate: $adv)" else "${idx + 1}. $name"
                        appendParagraph(line)
                    }
                }
            }

            if (record.acts.isNotEmpty()) {
                appendSectionHeading("3. Acts & Sections")
                val actRows = record.acts.map { it.actName.ifBlank { "Act" } to it.sections.ifBlank { "-" } }
                appendTwoColumnTable(actRows, headerLeft = "Under Act(s)", headerRight = "Under Section(s)")
            }

            record.firDetails?.let { fir ->
                appendSectionHeading("FIR Details")
                appendTwoColumnTable(
                    listOf(
                        "Police Station" to fir.policeStation,
                        "FIR Number" to fir.firNumber,
                        "Year" to fir.year
                    )
                )
            }

            if (order != null) {
                appendSectionHeading("4. Court Order Details (Order #${order.orderNumber} • ${order.orderDate})")
                appendParagraph("Order Title: ${order.orderTitle.ifBlank { "Interim Order #${order.orderNumber}" }}", bold = true)
                if (order.presentCounsel.isNotBlank()) {
                    appendParagraph("Present: ${order.presentCounsel}")
                }
                if (order.orderText.isNotBlank()) {
                    order.orderText.lines().map { it.trim() }.filter { it.isNotBlank() }.forEach { line ->
                        appendParagraph(line)
                    }
                } else {
                    appendParagraph("Official Court Order PDF is archived alongside this Word document in the same Google Drive folder.")
                }
            }

            if (!aiOrderExplanation.isNullOrBlank()) {
                appendSectionHeading("5. Simple-English AI Explanation")
                appendMarkdownParagraphs(aiOrderExplanation)
            }

            if (record.history.isNotEmpty()) {
                appendSectionHeading("6. Hearing History (${record.history.size} entries)")
                val histRows = record.history.takeLast(12).map { h ->
                    val dateLabel = listOf(h.businessDate, h.nextHearingDate.takeIf { it.isNotBlank() }?.let { "Next: $it" })
                        .filterNotNull()
                        .filter { it.isNotBlank() }
                        .joinToString("\n")
                    dateLabel to listOf(h.purpose, h.proceedingsSummary).filter { it.isNotBlank() }.joinToString(" — ")
                }
                appendTwoColumnTable(histRows, headerLeft = "Business / Next Date", headerRight = "Purpose & Proceedings")
            }
        }
        return packageDocxXml(body)
    }

    fun buildSavedCaseDocx(
        savedCase: SavedCase,
        aiSummary: String? = null
    ): ByteArray {
        val body = buildString {
            appendTitle("eCOURTS AI — SAVED CASE DOSSIER")
            appendSubtitle("${savedCase.title}  •  ${savedCase.caseNumber}")
            appendMetaLine("Generated on ${LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))}  |  ${savedCase.district}, ${savedCase.state}")

            appendSectionHeading("Case Details")
            val rows = listOfNotNull(
                "Case Title" to savedCase.title,
                "Case Number" to savedCase.caseNumber,
                savedCase.cnrNumber?.takeIf { it.isNotBlank() }?.let { "CNR Number" to it },
                "Court Tier" to savedCase.tierEnum.label,
                "Jurisdiction" to "${savedCase.district}, ${savedCase.state}",
                savedCase.courtComplex?.takeIf { it.isNotBlank() }?.let { "Court Complex" to it },
                savedCase.courtHall?.takeIf { it.isNotBlank() }?.let { "Court Hall / Judge" to it },
                savedCase.petitioner?.takeIf { it.isNotBlank() }?.let { "Petitioner" to it },
                savedCase.respondent?.takeIf { it.isNotBlank() }?.let { "Respondent" to it },
                savedCase.advocate?.takeIf { it.isNotBlank() }?.let { "Advocate" to it },
                savedCase.actSection?.takeIf { it.isNotBlank() }?.let { "Acts & Sections" to it },
                "Status" to savedCase.statusEnum.label,
                savedCase.stage?.takeIf { it.isNotBlank() }?.let { "Current Stage" to it },
                savedCase.nextHearingDate?.takeIf { it.isNotBlank() }?.let { "Next Hearing Date" to it }
            )
            appendTwoColumnTable(rows)

            if (!savedCase.notes.isNullOrBlank()) {
                appendSectionHeading("Case Notes")
                appendMarkdownParagraphs(savedCase.notes)
            }
            if (!aiSummary.isNullOrBlank()) {
                appendSectionHeading("AI Analysis & Notes")
                appendMarkdownParagraphs(aiSummary)
            }
        }
        return packageDocxXml(body)
    }

    fun buildGeneralReportDocx(
        title: String,
        subtitle: String,
        bodyText: String,
        attachmentNames: List<String> = emptyList()
    ): ByteArray {
        val body = buildString {
            appendTitle(title.ifBlank { "eCOURTS AI — DOCUMENT ANALYSIS REPORT" })
            if (subtitle.isNotBlank()) appendSubtitle(subtitle)
            appendMetaLine("Generated on ${LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))}")
            if (attachmentNames.isNotEmpty()) {
                appendSectionHeading("Source Documents")
                attachmentNames.forEachIndexed { idx, name ->
                    appendParagraph("${idx + 1}. $name")
                }
            }
            appendSectionHeading("AI Analysis & Summary")
            appendMarkdownParagraphs(bodyText)
        }
        return packageDocxXml(body)
    }

    private fun StringBuilder.appendTitle(text: String) {
        append(
            """<w:p><w:pPr><w:spacing w:after="100"/></w:pPr><w:r><w:rPr><w:b/><w:color w:val="0D2447"/><w:sz w:val="30"/></w:rPr><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r></w:p>"""
        )
    }

    private fun StringBuilder.appendSubtitle(text: String) {
        append(
            """<w:p><w:pPr><w:spacing w:after="80"/></w:pPr><w:r><w:rPr><w:b/><w:color w:val="8A6416"/><w:sz w:val="24"/></w:rPr><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r></w:p>"""
        )
    }

    private fun StringBuilder.appendMetaLine(text: String) {
        append(
            """<w:p><w:pPr><w:pBdr><w:bottom w:val="single" w:sz="6" w:space="6" w:color="D4A037"/></w:pBdr><w:spacing w:after="200"/></w:pPr><w:r><w:rPr><w:i/><w:color w:val="555555"/><w:sz w:val="19"/></w:rPr><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r></w:p>"""
        )
    }

    private fun StringBuilder.appendSectionHeading(text: String) {
        append(
            """<w:p><w:pPr><w:spacing w:before="220" w:after="100"/><w:pBdr><w:bottom w:val="single" w:sz="4" w:space="4" w:color="CBD5E1"/></w:pBdr></w:pPr><w:r><w:rPr><w:b/><w:color w:val="0D2447"/><w:sz w:val="24"/></w:rPr><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r></w:p>"""
        )
    }

    private fun StringBuilder.appendSubHeading(text: String) {
        append(
            """<w:p><w:pPr><w:spacing w:before="120" w:after="60"/></w:pPr><w:r><w:rPr><w:b/><w:color w:val="1E3A5F"/><w:sz w:val="21"/></w:rPr><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r></w:p>"""
        )
    }

    private fun StringBuilder.appendParagraph(text: String, bold: Boolean = false) {
        val boldTag = if (bold) "<w:b/>" else ""
        append(
            """<w:p><w:pPr><w:spacing w:after="90" w:line="276" w:lineRule="auto"/></w:pPr><w:r><w:rPr>$boldTag<w:sz w:val="21"/></w:rPr><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r></w:p>"""
        )
    }

    private fun StringBuilder.appendMarkdownParagraphs(raw: String) {
        raw.replace("\r\n", "\n").lines().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isBlank() || trimmed == "---") return@forEach
            val cleaned = trimmed
                .removePrefix("### ")
                .removePrefix("## ")
                .removePrefix("# ")
                .replace("**", "")
            val isHeading = trimmed.startsWith("#") ||
                Regex("^\\d+\\.\\s+[A-Z].*").matches(cleaned)
            appendParagraph(cleaned, bold = isHeading)
        }
    }

    private fun StringBuilder.appendTwoColumnTable(
        rows: List<Pair<String, String>>,
        headerLeft: String? = null,
        headerRight: String? = null
    ) {
        append(
            """<w:tbl><w:tblPr><w:tblW w:w="9360" w:type="dxa"/><w:tblBorders><w:top w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/><w:left w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/><w:bottom w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/><w:right w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/><w:insideH w:val="single" w:sz="4" w:space="0" w:color="E2E8F0"/><w:insideV w:val="single" w:sz="4" w:space="0" w:color="E2E8F0"/></w:tblBorders><w:tblCellMar><w:top w:w="80" w:type="dxa"/><w:left w:w="120" w:type="dxa"/><w:bottom w:w="80" w:type="dxa"/><w:right w:w="120" w:type="dxa"/></w:tblCellMar></w:tblPr>"""
        )
        if (!headerLeft.isNullOrBlank() || !headerRight.isNullOrBlank()) {
            append("<w:tr>")
            appendTableCell(headerLeft.orEmpty(), widthDxa = 3200, bold = true, fillHex = "0D2447", textColor = "FFFFFF")
            appendTableCell(headerRight.orEmpty(), widthDxa = 6160, bold = true, fillHex = "0D2447", textColor = "FFFFFF")
            append("</w:tr>")
        }
        rows.forEachIndexed { idx, (left, right) ->
            val bg = if (idx % 2 == 0) "F8FAFC" else "FFFFFF"
            append("<w:tr>")
            appendTableCell(left, widthDxa = 3200, bold = true, fillHex = bg, textColor = "0F172A")
            appendTableCell(right, widthDxa = 6160, bold = false, fillHex = bg, textColor = "1E293B")
            append("</w:tr>")
        }
        append("</w:tbl><w:p><w:pPr><w:spacing w:after=\"100\"/></w:pPr></w:p>")
    }

    private fun StringBuilder.appendTableCell(
        text: String,
        widthDxa: Int,
        bold: Boolean,
        fillHex: String,
        textColor: String
    ) {
        val boldTag = if (bold) "<w:b/>" else ""
        append(
            """<w:tc><w:tcPr><w:tcW w:w="$widthDxa" w:type="dxa"/><w:shd w:val="clear" w:color="auto" w:fill="$fillHex"/></w:tcPr>"""
        )
        val lines = text.lines().ifEmpty { listOf("") }
        lines.forEach { line ->
            append(
                """<w:p><w:pPr><w:spacing w:after="40"/></w:pPr><w:r><w:rPr>$boldTag<w:color w:val="$textColor"/><w:sz w:val="20"/></w:rPr><w:t xml:space="preserve">${xmlEscape(line)}</w:t></w:r></w:p>"""
            )
        }
        append("</w:tc>")
    }

    private fun packageDocxXml(bodyInnerXml: String): ByteArray {
        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
</Types>"""

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val docRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:docDefaults>
    <w:rPrDefault>
      <w:rPr>
        <w:rFonts w:ascii="Calibri" w:hAnsi="Calibri" w:cs="Calibri"/>
        <w:sz w:val="22"/>
      </w:rPr>
    </w:rPrDefault>
  </w:docDefaults>
</w:styles>"""

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    $bodyInnerXml
    <w:sectPr>
      <w:pgSz w:w="11906" w:h="16838"/>
      <w:pgMar w:top="1080" w:right="1080" w:bottom="1080" w:left="1080"/>
    </w:sectPr>
  </w:body>
</w:document>"""

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun addEntry(path: String, xml: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(xml.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }
            addEntry("[Content_Types].xml", contentTypesXml)
            addEntry("_rels/.rels", rootRelsXml)
            addEntry("word/_rels/document.xml.rels", docRelsXml)
            addEntry("word/styles.xml", stylesXml)
            addEntry("word/document.xml", documentXml)
        }
        return out.toByteArray()
    }

    private fun xmlEscape(raw: String): String {
        val sb = StringBuilder(raw.length + 16)
        for (ch in raw) {
            when {
                ch == '&' -> sb.append("&amp;")
                ch == '<' -> sb.append("&lt;")
                ch == '>' -> sb.append("&gt;")
                ch == '"' -> sb.append("&quot;")
                ch == '\'' -> sb.append("&apos;")
                ch.code < 0x20 && ch != '\t' && ch != '\n' && ch != '\r' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
