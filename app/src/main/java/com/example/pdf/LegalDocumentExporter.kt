package com.example.pdf

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StyleSpan
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportedLegalDocument(
    val fileName: String,
    val mimeType: String,
    val displayLocation: String,
    val shareUri: Uri,
    val byteCount: Int
)

private sealed interface ExportBlock {
    data class CourtBanner(val text: String) : ExportBlock
    data class Heading(val level: Int, val text: String) : ExportBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : ExportBlock
    data class Bullet(val text: String) : ExportBlock
    data class Numbered(val number: String, val text: String) : ExportBlock
    data class Divider(val dummy: Boolean = true) : ExportBlock
    data class Paragraph(val text: String) : ExportBlock
}

private data class StyledRun(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false
)

/**
 * Pure-Kotlin native Android Legal Document Exporter.
 * Generates genuine Microsoft Word (.docx OOXML) and multi-page A4 Court-Ready (.pdf) files
 * directly on-device from any AI-drafted or user-edited legal application, petition, notice,
 * affidavit, pleading, or structured legal table.
 */
object LegalDocumentExporter {

    const val MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    const val MIME_PDF = "application/pdf"

    private const val PAGE_WIDTH = 595 // A4 width in points (72 DPI)
    private const val PAGE_HEIGHT = 842 // A4 height in points (72 DPI)
    private const val MARGIN_LEFT = 58f
    private const val MARGIN_RIGHT = 52f
    private const val MARGIN_TOP = 56f
    private const val MARGIN_BOTTOM = 58f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_LEFT - MARGIN_RIGHT

    private val COURT_BANNER_REGEX = Regex(
        "^(IN THE COURT OF .*|BEFORE THE HON.*|APPLICATION UNDER .*|PETITION UNDER .*|PLAINT UNDER .*|WRITTEN STATEMENT.*|AFFIDAVIT|VAKALATNAMA|LEGAL NOTICE|MOST RESPECTFULLY SHOWETH:?|PRAYER:?|VERIFICATION:?|PERSONAL RECOGNIZANCE BOND.*|PR BOND.*|BAIL APPLICATION.*|MEMORANDUM OF APPEAL.*)$",
        RegexOption.IGNORE_CASE
    )
    private val TABLE_SEP_REGEX = Regex("^\\|?\\s*:?-{2,}:?\\s*(\\|\\s*:?-{2,}:?\\s*)+\\|?$")
    private val HEADING_REGEX = Regex("^(#{1,4})\\s+(.+)$")
    private val NUMBERED_REGEX = Regex("^(\\d{1,2}|\\([a-zivx]{1,4}\\))[.)]?\\s+(.+)$", RegexOption.IGNORE_CASE)
    private val BULLET_REGEX = Regex("^[-*•▪]\\s+(.+)$")
    private val INLINE_TOKEN_REGEX = Regex("(\\*\\*(.+?)\\*\\*|\\*(.+?)\\*|`([^`]+)`)")

    fun looksLikeExportableLegalDocument(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.length < 180) return false
        val hasCourtStructure = listOf(
            "IN THE COURT",
            "BEFORE THE HON",
            "APPLICATION UNDER",
            "PETITION UNDER",
            "MOST RESPECTFULLY SHOWETH",
            "SHOWETH",
            "PRAYER",
            "VERIFICATION",
            "LEGAL NOTICE",
            "AFFIDAVIT",
            "VAKALATNAMA",
            "PERSONAL RECOGNIZANCE",
            "PR BOND",
            "PLAINT",
            "WRITTEN STATEMENT",
            "MEMORANDUM OF",
            "THROUGH COUNSEL",
            "DEPONENT",
            "ADVOCATE FOR"
        ).any { trimmed.contains(it, ignoreCase = true) }
        val hasMarkdownTable = trimmed.contains("|---") || trimmed.contains("| ---")
        val hasSubstantialStructuredContent = trimmed.length >= 340 &&
            (trimmed.contains("## ") || trimmed.count { it == '\n' } >= 5)
        return hasCourtStructure || hasMarkdownTable || hasSubstantialStructuredContent
    }

    fun suggestDocumentTitle(rawText: String): String {
        val lines = rawText.replace("\r\n", "\n")
            .lines()
            .map { it.trim().removePrefix("#").removePrefix("#").removePrefix("#").replace("**", "").trim() }
            .filter { it.isNotBlank() && !it.startsWith("|") && !it.startsWith("---") }

        val preferred = lines.firstOrNull { line ->
            line.contains("APPLICATION", ignoreCase = true) ||
                line.contains("PETITION", ignoreCase = true) ||
                line.contains("NOTICE", ignoreCase = true) ||
                line.contains("AFFIDAVIT", ignoreCase = true) ||
                line.contains("VAKALATNAMA", ignoreCase = true) ||
                line.contains("BOND", ignoreCase = true) ||
                line.contains("PLAINT", ignoreCase = true) ||
                line.contains("WRITTEN STATEMENT", ignoreCase = true) ||
                line.contains("APPEAL", ignoreCase = true) ||
                line.contains("AGREEMENT", ignoreCase = true) ||
                line.contains("DEED", ignoreCase = true)
        } ?: lines.firstOrNull().orEmpty()

        val cleaned = preferred
            .replace(Regex("[^A-Za-z0-9\\s&/()-]"), "")
            .trim()
            .take(54)
        return cleaned.ifBlank { "Legal Document Draft" }
    }

    fun suggestSafeBaseFileName(title: String): String {
        val dateStamp = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
        val slug = title
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .take(42)
            .ifBlank { "Legal_Draft" }
        return "${slug}_$dateStamp"
    }

    fun estimatePageCount(rawText: String): Int {
        val words = rawText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
        val tables = rawText.lines().count { it.trim().startsWith("|") && it.trim().endsWith("|") }
        val effectiveWords = words + tables * 14
        return ((effectiveWords / 270) + 1).coerceIn(1, 25)
    }

    fun countWords(rawText: String): Int =
        rawText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size

    fun exportDocx(
        context: Context,
        title: String,
        markdownContent: String,
        customBaseFileName: String? = null
    ): Result<ExportedLegalDocument> = runCatching {
        val bytes = buildLegalDocumentDocxBytes(title, markdownContent)
        val base = (customBaseFileName?.trim()?.takeIf { it.isNotBlank() }
            ?: suggestSafeBaseFileName(title))
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .removeSuffix(".docx")
            .removeSuffix(".DOCX")
        val fileName = "$base.docx"
        saveDocumentToDownloads(context, fileName, MIME_DOCX, bytes)
    }

    fun exportPdf(
        context: Context,
        title: String,
        markdownContent: String,
        customBaseFileName: String? = null
    ): Result<ExportedLegalDocument> = runCatching {
        val bytes = buildLegalDocumentPdfBytes(title, markdownContent)
        val base = (customBaseFileName?.trim()?.takeIf { it.isNotBlank() }
            ?: suggestSafeBaseFileName(title))
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
        val fileName = "$base.pdf"
        saveDocumentToDownloads(context, fileName, MIME_PDF, bytes)
    }

    fun openDocumentFile(context: Context, uri: Uri, mimeType: String, chooserTitle: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun shareDocumentFile(context: Context, uri: Uri, mimeType: String, subject: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            val chooser = Intent.createChooser(intent, "Share $subject").apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    // -------------------------------------------------------------------------
    // DOCX (OOXML Word) Generation
    // -------------------------------------------------------------------------

    fun buildLegalDocumentDocxBytes(title: String, rawText: String): ByteArray {
        val blocks = parseExportBlocks(rawText)
        val hasExplicitCourtBanner = blocks.any { it is ExportBlock.CourtBanner }

        val bodyXml = buildString {
            if (!hasExplicitCourtBanner && title.isNotBlank()) {
                append(
                    """<w:p><w:pPr><w:jc w:val="center"/><w:spacing w:after="140"/><w:pBdr><w:bottom w:val="single" w:sz="8" w:space="6" w:color="0D2447"/></w:pBdr></w:pPr><w:r><w:rPr><w:b/><w:color w:val="0D2447"/><w:sz w:val="28"/></w:rPr><w:t xml:space="preserve">${xmlEscape(title.uppercase())}</w:t></w:r></w:p>"""
                )
            }

            blocks.forEach { block ->
                when (block) {
                    is ExportBlock.CourtBanner -> {
                        val isSectionLabel = block.text.contains("SHOWETH", ignoreCase = true) ||
                            block.text.equals("PRAYER", ignoreCase = true) ||
                            block.text.equals("PRAYER:", ignoreCase = true) ||
                            block.text.equals("VERIFICATION", ignoreCase = true) ||
                            block.text.equals("VERIFICATION:", ignoreCase = true)
                        val align = if (isSectionLabel) "left" else "center"
                        val underline = if (isSectionLabel || block.text.contains("APPLICATION", ignoreCase = true) || block.text.contains("PETITION", ignoreCase = true)) "<w:u w:val=\"single\"/>" else ""
                        val sizeHalfPt = if (isSectionLabel) "24" else "26"
                        append(
                            """<w:p><w:pPr><w:jc w:val="$align"/><w:spacing w:before="160" w:after="120"/></w:pPr><w:r><w:rPr><w:b/>$underline<w:color w:val="0D2447"/><w:sz w:val="$sizeHalfPt"/></w:rPr><w:t xml:space="preserve">${xmlEscape(block.text)}</w:t></w:r></w:p>"""
                        )
                    }

                    is ExportBlock.Heading -> {
                        val sz = when (block.level) {
                            1 -> "26"
                            2 -> "24"
                            else -> "22"
                        }
                        append(
                            """<w:p><w:pPr><w:spacing w:before="180" w:after="90"/><w:pBdr><w:bottom w:val="single" w:sz="4" w:space="3" w:color="CBD5E1"/></w:pBdr></w:pPr>"""
                        )
                        appendInlineRunsXml(block.text, forceBold = true, sizeHalfPt = sz, colorHex = "0D2447")
                        append("</w:p>")
                    }

                    is ExportBlock.Table -> {
                        appendDocxTableXml(block.headers, block.rows)
                    }

                    is ExportBlock.Bullet -> {
                        append(
                            """<w:p><w:pPr><w:ind w:left="420" w:hanging="200"/><w:spacing w:after="80" w:line="276" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:b/><w:color w:val="0A58CA"/><w:sz w:val="22"/></w:rPr><w:t xml:space="preserve">•  </w:t></w:r>"""
                        )
                        appendInlineRunsXml(block.text, forceBold = false, sizeHalfPt = "22", colorHex = "111827")
                        append("</w:p>")
                    }

                    is ExportBlock.Numbered -> {
                        append(
                            """<w:p><w:pPr><w:jc w:val="both"/><w:ind w:left="420" w:hanging="280"/><w:spacing w:after="100" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:b/><w:sz w:val="22"/></w:rPr><w:t xml:space="preserve">${xmlEscape(block.number)}  </w:t></w:r>"""
                        )
                        appendInlineRunsXml(block.text, forceBold = false, sizeHalfPt = "22", colorHex = "111827")
                        append("</w:p>")
                    }

                    is ExportBlock.Divider -> {
                        append(
                            """<w:p><w:pPr><w:pBdr><w:bottom w:val="single" w:sz="6" w:space="4" w:color="94A3B8"/></w:pBdr><w:spacing w:before="80" w:after="120"/></w:pPr></w:p>"""
                        )
                    }

                    is ExportBlock.Paragraph -> {
                        val trimmed = block.text.trim()
                        val isRightSignature = trimmed.startsWith("APPLICANT", ignoreCase = true) ||
                            trimmed.startsWith("PETITIONER", ignoreCase = true) ||
                            trimmed.startsWith("PLAINTIFF", ignoreCase = true) ||
                            trimmed.startsWith("DEFENDANT", ignoreCase = true) ||
                            trimmed.startsWith("DEPONENT", ignoreCase = true) ||
                            trimmed.startsWith("THROUGH COUNSEL", ignoreCase = true) ||
                            trimmed.startsWith("ADVOCATE", ignoreCase = true) ||
                            trimmed.startsWith("COUNSEL FOR", ignoreCase = true)
                        val isCenteredVs = trimmed.equals("VERSUS", ignoreCase = true) ||
                            trimmed.equals("VS.", ignoreCase = true) ||
                            trimmed.equals("VS", ignoreCase = true) ||
                            trimmed.equals("V/S", ignoreCase = true)
                        val align = when {
                            isCenteredVs -> "center"
                            isRightSignature -> "right"
                            else -> "both"
                        }
                        append(
                            """<w:p><w:pPr><w:jc w:val="$align"/><w:spacing w:after="110" w:line="300" w:lineRule="auto"/></w:pPr>"""
                        )
                        appendInlineRunsXml(
                            raw = trimmed,
                            forceBold = isCenteredVs || isRightSignature,
                            sizeHalfPt = "22",
                            colorHex = "111827"
                        )
                        append("</w:p>")
                    }
                }
            }
        }

        return packageLegalDocxZip(bodyXml)
    }

    private fun StringBuilder.appendInlineRunsXml(
        raw: String,
        forceBold: Boolean,
        sizeHalfPt: String,
        colorHex: String
    ) {
        val runs = tokenizeInlineRuns(raw)
        runs.forEach { run ->
            val lines = run.text.split("\n")
            lines.forEachIndexed { lineIdx, seg ->
                if (lineIdx > 0) append("<w:r><w:br/></w:r>")
                val bTag = if (forceBold || run.bold) "<w:b/>" else ""
                val iTag = if (run.italic) "<w:i/>" else ""
                append(
                    """<w:r><w:rPr>$bTag$iTag<w:color w:val="$colorHex"/><w:sz w:val="$sizeHalfPt"/></w:rPr><w:t xml:space="preserve">${xmlEscape(seg)}</w:t></w:r>"""
                )
            }
        }
    }

    private fun StringBuilder.appendDocxTableXml(
        headers: List<String>,
        rows: List<List<String>>
    ) {
        val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
        val totalWidthDxa = 9360
        val colWidth = (totalWidthDxa / colCount).coerceAtLeast(1100)

        append(
            """<w:tbl><w:tblPr><w:tblW w:w="$totalWidthDxa" w:type="dxa"/><w:tblBorders><w:top w:val="single" w:sz="6" w:space="0" w:color="0D2447"/><w:left w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/><w:bottom w:val="single" w:sz="6" w:space="0" w:color="0D2447"/><w:right w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/><w:insideH w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/><w:insideV w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/></w:tblBorders><w:tblCellMar><w:top w:w="90" w:type="dxa"/><w:left w:w="120" w:type="dxa"/><w:bottom w:w="90" w:type="dxa"/><w:right w:w="120" w:type="dxa"/></w:tblCellMar></w:tblPr>"""
        )

        if (headers.isNotEmpty()) {
            append("<w:tr>")
            for (c in 0 until colCount) {
                val hText = headers.getOrNull(c).orEmpty().replace("**", "").trim()
                append(
                    """<w:tc><w:tcPr><w:tcW w:w="$colWidth" w:type="dxa"/><w:shd w:val="clear" w:color="auto" w:fill="0D2447"/></w:tcPr><w:p><w:pPr><w:spacing w:after="40"/></w:pPr><w:r><w:rPr><w:b/><w:color w:val="FFFFFF"/><w:sz w:val="20"/></w:rPr><w:t xml:space="preserve">${xmlEscape(hText)}</w:t></w:r></w:p></w:tc>"""
                )
            }
            append("</w:tr>")
        }

        rows.forEachIndexed { rIdx, row ->
            val bg = if (rIdx % 2 == 0) "FFFFFF" else "F3F7FC"
            append("<w:tr>")
            for (c in 0 until colCount) {
                val cellText = row.getOrNull(c).orEmpty().trim()
                append(
                    """<w:tc><w:tcPr><w:tcW w:w="$colWidth" w:type="dxa"/><w:shd w:val="clear" w:color="auto" w:fill="$bg"/></w:tcPr><w:p><w:pPr><w:spacing w:after="40"/></w:pPr>"""
                )
                appendInlineRunsXml(cellText, forceBold = c == 0, sizeHalfPt = "20", colorHex = "111827")
                append("</w:p></w:tc>")
            }
            append("</w:tr>")
        }

        append("</w:tbl><w:p><w:pPr><w:spacing w:after=\"100\"/></w:pPr></w:p>")
    }

    private fun packageLegalDocxZip(bodyInnerXml: String): ByteArray {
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

        // Court-standard Times New Roman serif defaults
        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:docDefaults>
    <w:rPrDefault>
      <w:rPr>
        <w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/>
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
      <w:pgMar w:top="1440" w:right="1080" w:bottom="1440" w:left="1440"/>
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

    // -------------------------------------------------------------------------
    // Multi-Page A4 Court-Ready PDF Generation
    // -------------------------------------------------------------------------

    fun buildLegalDocumentPdfBytes(title: String, rawText: String): ByteArray {
        val blocks = parseExportBlocks(rawText)
        val hasExplicitCourtBanner = blocks.any { it is ExportBlock.CourtBanner }

        val document = PdfDocument()
        try {
        val serifRegular = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(17, 24, 39)
            textSize = 11f
            typeface = serifRegular
        }
        val bannerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(13, 36, 71)
            textSize = 12.5f
            typeface = serifBold
        }
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(13, 36, 71)
            textSize = 11.8f
            typeface = serifBold
        }
        val tableHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = serifBold
        }
        val tableCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(17, 24, 39)
            textSize = 9.5f
            typeface = serifRegular
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8.5f
            typeface = Typeface.SANS_SERIF
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(180, 198, 224)
            strokeWidth = 0.8f
        }
        val navyFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(13, 36, 71)
            style = Paint.Style.FILL
        }
        val zebraFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(243, 248, 255)
            style = Paint.Style.FILL
        }
        val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(212, 160, 55)
            style = Paint.Style.FILL
        }

        var pageNumber = 1
        var currentPage = document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        )
        var canvas = currentPage.canvas
        canvas.drawColor(Color.WHITE)
        var y = MARGIN_TOP

        fun drawPageFooter(c: Canvas, pageNum: Int) {
            val footerY = PAGE_HEIGHT - 28f
            c.drawLine(MARGIN_LEFT, footerY - 12f, PAGE_WIDTH - MARGIN_RIGHT, footerY - 12f, linePaint)
            val dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
            c.drawText("Prepared with eCourts AI  •  $dateStr", MARGIN_LEFT, footerY, footerPaint)
            val pageStr = "Page $pageNum"
            val pw = footerPaint.measureText(pageStr)
            c.drawText(pageStr, PAGE_WIDTH - MARGIN_RIGHT - pw, footerY, footerPaint)
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                drawPageFooter(canvas, pageNumber)
                document.finishPage(currentPage)
                pageNumber++
                currentPage = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = currentPage.canvas
                canvas.drawColor(Color.WHITE)
                y = MARGIN_TOP
            }
        }

        fun drawStaticLayout(
            text: CharSequence,
            paint: TextPaint,
            widthPx: Int,
            xOffset: Float = MARGIN_LEFT,
            alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
            lineMult: Float = 1.32f,
            spaceAfter: Float = 8f
        ) {
            val layout = StaticLayout.Builder
                .obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(60))
                .setAlignment(alignment)
                .setLineSpacing(2f, lineMult)
                .build()
            ensureSpace(layout.height + spaceAfter)
            canvas.save()
            canvas.translate(xOffset, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + spaceAfter
        }

        if (!hasExplicitCourtBanner && title.isNotBlank()) {
            drawStaticLayout(
                text = title.uppercase(),
                paint = bannerPaint,
                widthPx = CONTENT_WIDTH.toInt(),
                alignment = Layout.Alignment.ALIGN_CENTER,
                lineMult = 1.25f,
                spaceAfter = 6f
            )
            canvas.drawRect(MARGIN_LEFT, y, PAGE_WIDTH - MARGIN_RIGHT, y + 1.5f, accentBarPaint)
            y += 12f
        }

        blocks.forEach { block ->
            when (block) {
                is ExportBlock.CourtBanner -> {
                    val isSection = block.text.contains("SHOWETH", ignoreCase = true) ||
                        block.text.equals("PRAYER", ignoreCase = true) ||
                        block.text.equals("PRAYER:", ignoreCase = true) ||
                        block.text.equals("VERIFICATION", ignoreCase = true) ||
                        block.text.equals("VERIFICATION:", ignoreCase = true)
                    y += 4f
                    drawStaticLayout(
                        text = block.text,
                        paint = bannerPaint,
                        widthPx = CONTENT_WIDTH.toInt(),
                        alignment = if (isSection) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER,
                        lineMult = 1.25f,
                        spaceAfter = 9f
                    )
                }

                is ExportBlock.Heading -> {
                    y += 4f
                    val span = buildSpannableText(block.text)
                    val layout = StaticLayout.Builder
                        .obtain(span, 0, span.length, headingPaint, (CONTENT_WIDTH - 10f).toInt())
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setLineSpacing(1.5f, 1.2f)
                        .build()
                    ensureSpace(layout.height + 10f)
                    canvas.drawRect(MARGIN_LEFT, y + 1f, MARGIN_LEFT + 3f, y + layout.height - 1f, accentBarPaint)
                    canvas.save()
                    canvas.translate(MARGIN_LEFT + 9f, y)
                    layout.draw(canvas)
                    canvas.restore()
                    y += layout.height + 8f
                }

                is ExportBlock.Bullet -> {
                    val span = SpannableStringBuilder("•  ").apply {
                        append(buildSpannableText(block.text))
                    }
                    drawStaticLayout(
                        text = span,
                        paint = bodyPaint,
                        widthPx = (CONTENT_WIDTH - 14f).toInt(),
                        xOffset = MARGIN_LEFT + 14f,
                        spaceAfter = 6f
                    )
                }

                is ExportBlock.Numbered -> {
                    val prefix = "${block.number}  "
                    val span = SpannableStringBuilder(prefix).apply {
                        setSpan(StyleSpan(Typeface.BOLD), 0, prefix.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        append(buildSpannableText(block.text))
                    }
                    drawStaticLayout(
                        text = span,
                        paint = bodyPaint,
                        widthPx = (CONTENT_WIDTH - 12f).toInt(),
                        xOffset = MARGIN_LEFT + 12f,
                        spaceAfter = 8f
                    )
                }

                is ExportBlock.Divider -> {
                    ensureSpace(14f)
                    y += 4f
                    canvas.drawLine(MARGIN_LEFT, y, PAGE_WIDTH - MARGIN_RIGHT, y, linePaint)
                    y += 10f
                }

                is ExportBlock.Paragraph -> {
                    val trimmed = block.text.trim()
                    val isRight = trimmed.startsWith("APPLICANT", ignoreCase = true) ||
                        trimmed.startsWith("PETITIONER", ignoreCase = true) ||
                        trimmed.startsWith("PLAINTIFF", ignoreCase = true) ||
                        trimmed.startsWith("DEFENDANT", ignoreCase = true) ||
                        trimmed.startsWith("DEPONENT", ignoreCase = true) ||
                        trimmed.startsWith("THROUGH COUNSEL", ignoreCase = true) ||
                        trimmed.startsWith("ADVOCATE", ignoreCase = true)
                    val isCenter = trimmed.equals("VERSUS", ignoreCase = true) ||
                        trimmed.equals("VS.", ignoreCase = true) ||
                        trimmed.equals("VS", ignoreCase = true)
                    val align = when {
                        isCenter -> Layout.Alignment.ALIGN_CENTER
                        isRight -> Layout.Alignment.ALIGN_OPPOSITE
                        else -> Layout.Alignment.ALIGN_NORMAL
                    }
                    val span = buildSpannableText(trimmed, forceBold = isCenter || isRight)
                    drawStaticLayout(
                        text = span,
                        paint = bodyPaint,
                        widthPx = CONTENT_WIDTH.toInt(),
                        alignment = align,
                        spaceAfter = 8f
                    )
                }

                is ExportBlock.Table -> {
                    val colCount = maxOf(block.headers.size, block.rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
                    val colW = CONTENT_WIDTH / colCount
                    val cellPadH = 6f
                    val cellPadV = 5f

                    // Render Header Row
                    if (block.headers.isNotEmpty()) {
                        val headerLayouts = List(colCount) { c ->
                            val t = block.headers.getOrNull(c).orEmpty().replace("**", "").trim()
                            StaticLayout.Builder
                                .obtain(t, 0, t.length, tableHeaderPaint, (colW - cellPadH * 2).toInt().coerceAtLeast(24))
                                .setLineSpacing(1f, 1.15f)
                                .build()
                        }
                        val rowH = (headerLayouts.maxOfOrNull { it.height } ?: 14) + cellPadV * 2
                        ensureSpace(rowH + 6f)
                        canvas.drawRect(MARGIN_LEFT, y, MARGIN_LEFT + CONTENT_WIDTH, y + rowH, navyFillPaint)
                        headerLayouts.forEachIndexed { c, layout ->
                            canvas.save()
                            canvas.translate(MARGIN_LEFT + c * colW + cellPadH, y + cellPadV)
                            layout.draw(canvas)
                            canvas.restore()
                        }
                        y += rowH
                    }

                    // Render Data Rows
                    block.rows.forEachIndexed { rIdx, row ->
                        val cellLayouts = List(colCount) { c ->
                            val span = buildSpannableText(row.getOrNull(c).orEmpty().trim(), forceBold = c == 0)
                            StaticLayout.Builder
                                .obtain(span, 0, span.length, tableCellPaint, (colW - cellPadH * 2).toInt().coerceAtLeast(24))
                                .setLineSpacing(1f, 1.18f)
                                .build()
                        }
                        val rowH = (cellLayouts.maxOfOrNull { it.height } ?: 14) + cellPadV * 2
                        ensureSpace(rowH + 4f)
                        if (rIdx % 2 == 1) {
                            canvas.drawRect(MARGIN_LEFT, y, MARGIN_LEFT + CONTENT_WIDTH, y + rowH, zebraFillPaint)
                        }
                        val rowRect = RectF(MARGIN_LEFT, y, MARGIN_LEFT + CONTENT_WIDTH, y + rowH)
                        val borderStroke = Paint(linePaint).apply { style = Paint.Style.STROKE }
                        canvas.drawRect(rowRect, borderStroke)
                        for (c in 1 until colCount) {
                            val vx = MARGIN_LEFT + c * colW
                            canvas.drawLine(vx, y, vx, y + rowH, linePaint)
                        }
                        cellLayouts.forEachIndexed { c, layout ->
                            canvas.save()
                            canvas.translate(MARGIN_LEFT + c * colW + cellPadH, y + cellPadV)
                            layout.draw(canvas)
                            canvas.restore()
                        }
                        y += rowH
                    }
                    y += 10f
                }
            }
        }

        drawPageFooter(canvas, pageNumber)
        document.finishPage(currentPage)

        val baos = ByteArrayOutputStream()
        document.writeTo(baos)
        return baos.toByteArray()
        } finally {
            runCatching { document.close() }
        }
    }

    // -------------------------------------------------------------------------
    // Storage & FileProvider Saving
    // -------------------------------------------------------------------------

    private fun saveDocumentToDownloads(
        context: Context,
        cleanName: String,
        mimeType: String,
        bytes: ByteArray
    ): ExportedLegalDocument {
        // 1. Always write shareable copy into cacheDir/drafts/ (configured in res/xml/file_paths.xml)
        val cacheDraftsDir = File(context.cacheDir, "drafts").apply { mkdirs() }
        val cacheFile = File(cacheDraftsDir, cleanName)
        cacheFile.writeBytes(bytes)
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )

        // 2. Save permanently to public Downloads/eCourts_Drafts/
        var displayLocation = "Downloads/eCourts_Drafts/$cleanName"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, cleanName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/eCourts_Drafts")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val insertedUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (insertedUri != null) {
                try {
                    resolver.openOutputStream(insertedUri)?.use { out ->
                        out.write(bytes)
                        out.flush()
                    } ?: error("Failed to open output stream for $cleanName")
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(insertedUri, values, null, null)
                } catch (err: Throwable) {
                    runCatching { resolver.delete(insertedUri, null, null) }
                    throw err
                }
            } else {
                displayLocation = "App Drafts/$cleanName"
            }
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "eCourts_Drafts")
                .apply { mkdirs() }
            File(dir, cleanName).writeBytes(bytes)
        }

        return ExportedLegalDocument(
            fileName = cleanName,
            mimeType = mimeType,
            displayLocation = displayLocation,
            shareUri = shareUri,
            byteCount = bytes.size
        )
    }

    // -------------------------------------------------------------------------
    // Lightweight Markdown & Court-Format Block Parser
    // -------------------------------------------------------------------------

    private fun parseExportBlocks(raw: String): List<ExportBlock> {
        val lines = raw.replace("\r\n", "\n").split("\n")
        val blocks = mutableListOf<ExportBlock>()
        val paraBuf = mutableListOf<String>()
        var i = 0

        fun flushParagraph() {
            if (paraBuf.isNotEmpty()) {
                blocks.add(ExportBlock.Paragraph(paraBuf.joinToString("\n").trim()))
                paraBuf.clear()
            }
        }

        while (i < lines.size) {
            val trimmed = lines[i].trim()
            if (trimmed.isBlank()) {
                flushParagraph()
                i++
                continue
            }

            if (trimmed.startsWith("```")) {
                flushParagraph()
                i++
                val codeBuf = mutableListOf<String>()
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    codeBuf.add(lines[i])
                    i++
                }
                if (i < lines.size) i++
                if (codeBuf.isNotEmpty()) {
                    blocks.add(ExportBlock.Paragraph(codeBuf.joinToString("\n")))
                }
                continue
            }

            if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
                flushParagraph()
                blocks.add(ExportBlock.Divider())
                i++
                continue
            }

            // Markdown table
            if (trimmed.contains("|") && i + 1 < lines.size && TABLE_SEP_REGEX.matches(lines[i + 1].trim())) {
                flushParagraph()
                val headers = splitTableLine(trimmed)
                i += 2
                val rows = mutableListOf<List<String>>()
                while (i < lines.size) {
                    val rowTrim = lines[i].trim()
                    if (rowTrim.isBlank() || !rowTrim.contains("|")) break
                    if (TABLE_SEP_REGEX.matches(rowTrim)) {
                        i++
                        continue
                    }
                    rows.add(splitTableLine(rowTrim))
                    i++
                }
                if (headers.isNotEmpty()) {
                    blocks.add(ExportBlock.Table(headers, rows))
                }
                continue
            }

            val cleanBannerCheck = trimmed.removePrefix("#").removePrefix("#").removePrefix("#").replace("**", "").trim()
            if (COURT_BANNER_REGEX.matches(cleanBannerCheck)) {
                flushParagraph()
                blocks.add(ExportBlock.CourtBanner(cleanBannerCheck))
                i++
                continue
            }

            HEADING_REGEX.matchEntire(trimmed)?.let { m ->
                flushParagraph()
                blocks.add(ExportBlock.Heading(m.groupValues[1].length, m.groupValues[2].trim()))
                i++
                continue
            }

            BULLET_REGEX.matchEntire(trimmed)?.let { m ->
                flushParagraph()
                blocks.add(ExportBlock.Bullet(m.groupValues[1].trim()))
                i++
                continue
            }

            NUMBERED_REGEX.matchEntire(trimmed)?.let { m ->
                flushParagraph()
                val num = m.groupValues[1].let { if (it.startsWith("(")) it else "$it." }
                blocks.add(ExportBlock.Numbered(num, m.groupValues[2].trim()))
                i++
                continue
            }

            val normalized = if (trimmed.startsWith(">")) trimmed.removePrefix(">").trim() else trimmed
            paraBuf.add(normalized)
            i++
        }
        flushParagraph()
        return blocks
    }

    private fun splitTableLine(line: String): List<String> =
        line.trim()
            .removePrefix("|")
            .removeSuffix("|")
            .split("|")
            .map { it.trim() }

    private fun tokenizeInlineRuns(raw: String): List<StyledRun> {
        val runs = mutableListOf<StyledRun>()
        var cursor = 0
        for (match in INLINE_TOKEN_REGEX.findAll(raw)) {
            if (match.range.first > cursor) {
                runs.add(StyledRun(raw.substring(cursor, match.range.first)))
            }
            when {
                match.groups[2] != null -> runs.add(StyledRun(match.groupValues[2], bold = true))
                match.groups[3] != null -> runs.add(StyledRun(match.groupValues[3], italic = true))
                match.groups[4] != null -> runs.add(StyledRun(match.groupValues[4], bold = true))
            }
            cursor = match.range.last + 1
        }
        if (cursor < raw.length) {
            runs.add(StyledRun(raw.substring(cursor)))
        }
        return if (runs.isEmpty()) listOf(StyledRun(raw)) else runs
    }

    private fun buildSpannableText(raw: String, forceBold: Boolean = false): SpannableStringBuilder {
        val sb = SpannableStringBuilder()
        tokenizeInlineRuns(raw).forEach { run ->
            val start = sb.length
            sb.append(run.text)
            val end = sb.length
            val style = when {
                (forceBold || run.bold) && run.italic -> Typeface.BOLD_ITALIC
                forceBold || run.bold -> Typeface.BOLD
                run.italic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            if (style != Typeface.NORMAL) {
                sb.setSpan(StyleSpan(style), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return sb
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
