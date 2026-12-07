package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.example.data.AiAttachmentKind
import com.example.data.AiChatAttachment
import com.example.pdf.CourtOrderPdfExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.zip.ZipInputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val MAX_ATTACHMENT_BYTES = 12 * 1024 * 1024 // 12 MB safe mobile limit
private const val MAX_EXTRACTED_TEXT_CHARS = 14_000
private const val MAX_EXCEL_ROWS_PER_SHEET = 120
private const val MAX_PDF_PAGES_FOR_AI = 8

data class LoadedAiAttachment(
    val meta: AiChatAttachment,
    val rawBytes: ByteArray,
    val extractedText: String = "",
    val renderedBitmaps: List<Bitmap> = emptyList()
)

object AiAttachmentExtractor {

    suspend fun loadFromUri(context: Context, uri: Uri): Result<LoadedAiAttachment> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mimeFromResolver = resolver.getType(uri).orEmpty()
            var displayName = "attached_file"
            var reportedSize = -1L

            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: displayName
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) reportedSize = cursor.getLong(sizeIdx)
                }
            }

            if (reportedSize > MAX_ATTACHMENT_BYTES) {
                throw IllegalArgumentException("File \"$displayName\" is larger than 12 MB. Please select a smaller file.")
            }

            val bytes = resolver.openInputStream(uri)?.use { readBoundedBytes(it, MAX_ATTACHMENT_BYTES) }
                ?: throw IllegalStateException("Could not read \"$displayName\".")

            if (bytes.isEmpty()) {
                throw IllegalArgumentException("File \"$displayName\" is empty.")
            }
            if (bytes.size > MAX_ATTACHMENT_BYTES) {
                throw IllegalArgumentException("File \"$displayName\" exceeds the 12 MB limit.")
            }

            val ext = displayName.substringAfterLast('.', "").lowercase()
            val resolvedMime = when {
                mimeFromResolver.isNotBlank() && mimeFromResolver != "application/octet-stream" -> mimeFromResolver
                ext == "pdf" -> "application/pdf"
                ext in setOf("jpg", "jpeg") -> "image/jpeg"
                ext == "png" -> "image/png"
                ext == "webp" -> "image/webp"
                ext == "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                ext == "xls" -> "application/vnd.ms-excel"
                ext == "csv" -> "text/csv"
                ext == "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                ext == "txt" -> "text/plain"
                else -> "application/octet-stream"
            }

            val kind = when {
                resolvedMime.equals("application/pdf", ignoreCase = true) || ext == "pdf" -> AiAttachmentKind.PDF
                resolvedMime.startsWith("image/", ignoreCase = true) || ext in setOf("jpg", "jpeg", "png", "webp", "bmp") -> AiAttachmentKind.IMAGE
                resolvedMime.contains("spreadsheet", ignoreCase = true) ||
                    resolvedMime.contains("excel", ignoreCase = true) ||
                    resolvedMime.contains("csv", ignoreCase = true) ||
                    ext in setOf("xlsx", "xls", "csv", "tsv") -> AiAttachmentKind.SPREADSHEET
                else -> AiAttachmentKind.DOCUMENT
            }

            val bitmaps = mutableListOf<Bitmap>()
            var extractedText = ""

            when (kind) {
                AiAttachmentKind.IMAGE -> {
                    decodeScaledBitmap(bytes, maxDim = 1400)?.let { bitmaps.add(it) }
                        ?: throw IllegalArgumentException("Could not decode image \"$displayName\".")
                    extractedText = "Attached Image: $displayName (${formatFileSize(bytes.size.toLong())})"
                }

                AiAttachmentKind.PDF -> {
                    val pages = CourtOrderPdfExporter.renderPdfBytesToBitmaps(
                        context = context.applicationContext,
                        pdfBytes = bytes,
                        maxPages = MAX_PDF_PAGES_FOR_AI,
                        maxWidthPx = 1280
                    )
                    bitmaps.addAll(pages)
                    extractedText = "Attached PDF: $displayName (${pages.size} rendered page image(s) provided, ${formatFileSize(bytes.size.toLong())})."
                }

                AiAttachmentKind.SPREADSHEET -> {
                    extractedText = when {
                        ext == "xlsx" || resolvedMime.contains("spreadsheetml", ignoreCase = true) ->
                            extractXlsxAsMarkdown(bytes, displayName)
                        ext in setOf("csv", "tsv") || resolvedMime.contains("csv", ignoreCase = true) ->
                            extractDelimitedAsMarkdown(bytes, displayName, if (ext == "tsv") '\t' else ',')
                        else ->
                            "Attached legacy Excel file \"$displayName\" (${formatFileSize(bytes.size.toLong())}). Best accuracy is achieved with .xlsx or .csv format; extracting readable text:\n" +
                                extractPrintableStrings(bytes).take(6000)
                    }
                }

                AiAttachmentKind.DOCUMENT -> {
                    extractedText = if (ext == "docx" || resolvedMime.contains("wordprocessingml", ignoreCase = true)) {
                        extractDocxText(bytes, displayName)
                    } else {
                        String(bytes, StandardCharsets.UTF_8).take(MAX_EXTRACTED_TEXT_CHARS)
                    }
                }
            }

            val meta = AiChatAttachment(
                id = UUID.randomUUID().toString(),
                displayName = displayName,
                mimeType = resolvedMime,
                kind = kind,
                sizeBytes = bytes.size.toLong(),
                uriString = uri.toString(),
                pageCount = if (kind == AiAttachmentKind.PDF) bitmaps.size else 0
            )
            LoadedAiAttachment(
                meta = meta,
                rawBytes = bytes,
                extractedText = extractedText.take(MAX_EXTRACTED_TEXT_CHARS),
                renderedBitmaps = bitmaps
            )
        }
    }

    private fun readBoundedBytes(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                // Return an array of size maxBytes + 1 so caller emits the clean limit error without OOM
                return ByteArray(maxBytes + 1)
            }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    fun formatFileSize(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${(bytes / 1024.0).roundToInt()} KB"
        else -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }

    private fun decodeScaledBitmap(bytes: ByteArray, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val srcMax = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (srcMax / sampleSize > maxDim * 2) sampleSize *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val curMax = max(decoded.width, decoded.height)
        if (curMax <= maxDim) return decoded
        val ratio = maxDim.toFloat() / curMax.toFloat()
        val scaled = Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * ratio).roundToInt().coerceAtLeast(1),
            (decoded.height * ratio).roundToInt().coerceAtLeast(1),
            true
        )
        if (scaled != decoded) decoded.recycle()
        return scaled
    }

    private fun extractXlsxAsMarkdown(bytes: ByteArray, fileName: String): String {
        val zipEntries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val lower = entry.name.lowercase()
                    if (lower.endsWith(".xml") && (lower.contains("sharedstrings") || lower.contains("workbook") || lower.contains("worksheets/sheet"))) {
                        zipEntries[entry.name] = zis.readBytes()
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sharedStrings = zipEntries.entries
            .firstOrNull { it.key.equals("xl/sharedStrings.xml", ignoreCase = true) }
            ?.value
            ?.let(::parseXlsxSharedStrings)
            .orEmpty()

        val sheetEntries = zipEntries.entries
            .filter { it.key.startsWith("xl/worksheets/sheet", ignoreCase = true) && it.key.endsWith(".xml", ignoreCase = true) }
            .sortedBy { entry ->
                Regex("(\\d+)").find(entry.key)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 999
            }

        if (sheetEntries.isEmpty()) {
            return "Excel workbook \"$fileName\" contained no readable worksheet XML entries."
        }

        val sb = StringBuilder()
        sb.appendLine("### Excel Workbook: $fileName (${sheetEntries.size} sheet(s))")
        sheetEntries.forEachIndexed { sheetIdx, (_, sheetBytes) ->
            val rows = parseXlsxSheetRows(sheetBytes, sharedStrings)
            sb.appendLine("\n#### Sheet ${sheetIdx + 1} (${rows.size} non-empty rows shown, capped at $MAX_EXCEL_ROWS_PER_SHEET)")
            rows.forEachIndexed { rowIdx, cells ->
                val cleaned = cells.map { it.replace("|", "/").replace("\n", " ").trim() }
                sb.appendLine("| ${cleaned.joinToString(" | ")} |")
                if (rowIdx == 0) {
                    sb.appendLine("| ${cleaned.joinToString(" | ") { "---" }} |")
                }
            }
            if (sb.length >= MAX_EXTRACTED_TEXT_CHARS) return sb.toString().take(MAX_EXTRACTED_TEXT_CHARS)
        }
        return sb.toString().take(MAX_EXTRACTED_TEXT_CHARS)
    }

    private fun parseXlsxSharedStrings(xmlBytes: ByteArray): List<String> {
        val out = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var inSi = false
        var inT = false
        val current = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> {
                        inSi = true
                        current.clear()
                    }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inSi && inT) current.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> {
                        out.add(current.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return out
    }

    private fun parseXlsxSheetRows(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var currentRow = mutableListOf<String>()
        var cellType = ""
        var inValue = false
        var inInlineText = false
        val cellBuf = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && rows.size < MAX_EXCEL_ROWS_PER_SHEET) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableListOf()
                    "c" -> {
                        cellType = parser.getAttributeValue(null, "t").orEmpty()
                        cellBuf.clear()
                    }
                    "v" -> inValue = true
                    "t" -> inInlineText = true
                }
                XmlPullParser.TEXT -> {
                    if (inValue || inInlineText) cellBuf.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inValue = false
                    "t" -> inInlineText = false
                    "c" -> {
                        val raw = cellBuf.toString().trim()
                        val resolved = when (cellType) {
                            "s" -> raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                            "b" -> if (raw == "1") "TRUE" else "FALSE"
                            else -> raw
                        }
                        currentRow.add(resolved)
                    }
                    "row" -> {
                        if (currentRow.any { it.isNotBlank() }) {
                            rows.add(currentRow.toList())
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun extractDelimitedAsMarkdown(bytes: ByteArray, fileName: String, delimiter: Char): String {
        val lines = String(bytes, StandardCharsets.UTF_8)
            .replace("\r\n", "\n")
            .lines()
            .filter { it.isNotBlank() }
            .take(MAX_EXCEL_ROWS_PER_SHEET)
        val sb = StringBuilder()
        sb.appendLine("### Spreadsheet: $fileName (${lines.size} rows)")
        lines.forEachIndexed { idx, line ->
            val cols = parseCsvLine(line, delimiter).map { it.replace("|", "/").trim() }
            sb.appendLine("| ${cols.joinToString(" | ")} |")
            if (idx == 0) sb.appendLine("| ${cols.joinToString(" | ") { "---" }} |")
        }
        return sb.toString().take(MAX_EXTRACTED_TEXT_CHARS)
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == delimiter && !inQuotes -> {
                    result.add(cur.toString())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
        }
        result.add(cur.toString())
        return result
    }

    private fun extractDocxText(bytes: ByteArray, fileName: String): String {
        var docXml: ByteArray? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name.equals("word/document.xml", ignoreCase = true)) {
                    docXml = zis.readBytes()
                    break
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val xmlBytes = docXml ?: return "DOCX file \"$fileName\" could not be parsed."
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        val sb = StringBuilder("### Word Document: $fileName\n\n")
        val para = StringBuilder()
        var inText = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && sb.length < MAX_EXTRACTED_TEXT_CHARS) {
            when (event) {
                XmlPullParser.START_TAG -> if (parser.name == "t") inText = true
                XmlPullParser.TEXT -> if (inText) para.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inText = false
                    "p" -> {
                        val text = para.toString().trim()
                        if (text.isNotBlank()) sb.appendLine(text)
                        para.clear()
                    }
                }
            }
            event = parser.next()
        }
        return sb.toString().take(MAX_EXTRACTED_TEXT_CHARS)
    }

    private fun extractPrintableStrings(bytes: ByteArray): String {
        val sb = StringBuilder()
        val run = StringBuilder()
        for (b in bytes) {
            val c = (b.toInt() and 0xFF).toChar()
            if (c in ' '..'~' || c == '\n' || c == '\t') {
                run.append(c)
            } else {
                if (run.length >= 4) {
                    sb.append(run).append(' ')
                }
                run.clear()
            }
            if (sb.length >= 6000) break
        }
        return sb.toString()
    }
}
