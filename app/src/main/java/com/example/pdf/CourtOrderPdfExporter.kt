package com.example.pdf

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StyleSpan
import androidx.core.content.FileProvider
import com.example.data.CaseHistoryRecord
import com.example.data.InterimOrderEntry
import java.io.ByteArrayOutputStream
import java.io.File

data class SavedPdfResult(
    val fileName: String,
    val displayLocation: String,
    val shareUri: Uri
)

object CourtOrderPdfExporter {

    private const val PAGE_WIDTH = 595 // Standard A4 width in 72dpi points
    private const val PAGE_HEIGHT = 842 // Standard A4 height in 72dpi points
    private const val MARGIN_LEFT = 82f
    private const val MARGIN_RIGHT = 64f

    fun exportOrderPdf(
        context: Context,
        record: CaseHistoryRecord,
        order: InterimOrderEntry
    ): Result<SavedPdfResult> = exportOrderPdfWithBytes(context, record, order).map { it.first }

    fun exportOrderPdfWithBytes(
        context: Context,
        record: CaseHistoryRecord,
        order: InterimOrderEntry
    ): Result<Pair<SavedPdfResult, ByteArray>> = runCatching {
        val bytes = renderOrderToPdfBytes(record, order)
        val safeCase = record.registrationNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val safeDate = order.orderDate.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val fileName = "${safeCase}_Order_${order.orderNumber}_${safeDate}.pdf"
        val saved = savePdfBytesToDownloads(context, fileName, bytes)
        saved to bytes
    }

    fun buildOrderPdfFileName(
        record: CaseHistoryRecord,
        order: InterimOrderEntry,
        isOfficialPdf: Boolean
    ): String {
        val safeCase = record.registrationNumber
            .ifBlank { record.cnrNumber }
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .ifBlank { "Case" }
        val safeDate = order.orderDate
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .ifBlank { "Order" }
        val prefix = if (isOfficialPdf) "OfficialOrder" else "OrderSheet"
        return "${safeCase}_${prefix}_${order.orderNumber}_${safeDate}.pdf"
    }

    fun renderFallbackOrderSheetBytes(
        record: CaseHistoryRecord,
        order: InterimOrderEntry
    ): ByteArray = renderOrderToPdfBytes(record, order)

    /**
     * Stores PDF bytes ONLY in private app cache (`cacheDir/orders/`) for in-app viewing and
     * FileProvider sharing without saving to the public Downloads folder.
     */
    fun cachePdfBytesForShare(
        context: Context,
        rawFileName: String,
        bytes: ByteArray
    ): Pair<String, Uri> {
        val cleanName = rawFileName
            .substringAfterLast("/")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .let { if (it.endsWith(".pdf", ignoreCase = true)) it else "$it.pdf" }
        val cacheOrdersDir = File(context.cacheDir, "orders").apply { mkdirs() }
        val cacheFile = File(cacheOrdersDir, cleanName)
        cacheFile.writeBytes(bytes)
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )
        return cleanName to shareUri
    }

    /**
     * Renders PDF bytes (official downloaded eCourts PDF or formatted order sheet) into crisp
     * white-backed Bitmaps using Android's native PdfRenderer for both in-app zoomable viewing
     * and Gemini multimodal vision order explanations.
     */
    fun renderPdfBytesToBitmaps(
        context: Context,
        pdfBytes: ByteArray,
        maxPages: Int = 6,
        maxWidthPx: Int = 1240
    ): List<Bitmap> {
        if (pdfBytes.isEmpty()) return emptyList()
        val tempFile = File(context.cacheDir, "order_render_${System.nanoTime()}.pdf")
        val bitmaps = mutableListOf<Bitmap>()
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        return try {
            tempFile.writeBytes(pdfBytes)
            pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val pageCount = renderer.pageCount.coerceAtMost(maxPages)
            for (index in 0 until pageCount) {
                val page = renderer.openPage(index)
                try {
                    val srcW = page.width.coerceAtLeast(1)
                    val srcH = page.height.coerceAtLeast(1)
                    val scale = (maxWidthPx.toFloat() / srcW.toFloat()).coerceIn(1f, 2.6f)
                    val targetW = (srcW * scale).toInt().coerceIn(480, maxWidthPx)
                    val targetH = (srcH * scale).toInt().coerceIn(480, 2600)
                    val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    Canvas(bmp).drawColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmaps.add(bmp)
                } finally {
                    page.close()
                }
            }
            bitmaps
        } catch (_: Throwable) {
            bitmaps
        } finally {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
            runCatching { tempFile.delete() }
        }
    }

    fun savePdfBytesToDownloads(
        context: Context,
        rawFileName: String,
        bytes: ByteArray
    ): SavedPdfResult {
        val cleanName = rawFileName
            .substringAfterLast("/")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .let { if (it.endsWith(".pdf", ignoreCase = true)) it else "$it.pdf" }

        // Always keep a shareable copy in app cache for FileProvider open/share intents
        val cacheOrdersDir = File(context.cacheDir, "orders").apply { mkdirs() }
        val cacheFile = File(cacheOrdersDir, cleanName)
        cacheFile.writeBytes(bytes)
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )

        var displayLocation = "App Orders/$cleanName"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, cleanName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/eCourts_Orders")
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
                    displayLocation = "Downloads/eCourts_Orders/$cleanName"
                } catch (err: Throwable) {
                    runCatching { resolver.delete(insertedUri, null, null) }
                    throw err
                }
            }
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "eCourts_Orders")
                .apply { mkdirs() }
            val outFile = File(dir, cleanName)
            outFile.writeBytes(bytes)
            displayLocation = "Downloads/eCourts_Orders/$cleanName"
        }

        return SavedPdfResult(
            fileName = cleanName,
            displayLocation = displayLocation,
            shareUri = shareUri
        )
    }

    fun openPdf(context: Context, pdfUri: Uri): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(pdfUri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            val chooser = Intent.createChooser(intent, "Open Court Order PDF").apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun sharePdf(context: Context, pdfUri: Uri, subject: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, pdfUri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            val chooser = Intent.createChooser(intent, "Share Court Order PDF").apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    private fun renderOrderToPdfBytes(
        record: CaseHistoryRecord,
        order: InterimOrderEntry
    ): ByteArray {
        val document = PdfDocument()
        try {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.WHITE)

        val serifRegular = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        val contentWidth = (PAGE_WIDTH - MARGIN_LEFT - MARGIN_RIGHT).toInt()

        val headerBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = serifBold
        }

        val bodyTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = serifRegular
        }

        val sigBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = serifBold
        }

        val sigRegularPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = serifRegular
        }

        val stenoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = serifRegular
        }

        val digitalSigTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 6.5f
            typeface = Typeface.SANS_SERIF
        }

        val digitalSigMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 4.6f
            typeface = Typeface.SANS_SERIF
        }

        var y = 86f

        // Top Header Row: CNR No:<CNR> (left) and CASE No:<CASE> (right)
        val formattedCaseNo = record.registrationNumber.replace("/", "-")
        val cnrText = "CNR No:${record.cnrNumber}"
        val caseNoText = "CASE No:$formattedCaseNo"
        canvas.drawText(cnrText, MARGIN_LEFT, y, headerBoldPaint)
        val caseNoWidth = headerBoldPaint.measureText(caseNoText)
        canvas.drawText(caseNoText, PAGE_WIDTH - MARGIN_RIGHT - caseNoWidth, y, headerBoldPaint)

        y += 18f

        // Centered Bold Case Title: Petitioner Vs Respondent
        val titleWidth = headerBoldPaint.measureText(record.title)
        val titleX = (MARGIN_LEFT + (contentWidth - titleWidth) / 2f).coerceAtLeast(MARGIN_LEFT)
        canvas.drawText(record.title, titleX, y, headerBoldPaint)

        y += 28f

        // Present: Counsel line
        val presentCounsel = order.presentCounsel.ifBlank {
            val adv = record.petitioners.firstOrNull()?.second?.takeIf { it.isNotBlank() } ?: "Counsel"
            "$adv, Advocate for petitioner."
        }
        val presentLine = "Present:        $presentCounsel"
        val presentLayout = StaticLayout.Builder
            .obtain(presentLine, 0, presentLine.length, bodyTextPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.35f)
            .build()
        canvas.save()
        canvas.translate(MARGIN_LEFT, y)
        presentLayout.draw(canvas)
        canvas.restore()
        y += presentLayout.height + 28f

        // Indented Judicial Order Body with Bold Highlighted Hearing Date
        val rawBody = "            ${order.orderText.trim()}"
        val spannableBody = SpannableString(rawBody)
        val highlight = order.highlightedDate.trim()
        if (highlight.isNotEmpty()) {
            val idx = rawBody.indexOf(highlight)
            if (idx >= 0) {
                spannableBody.setSpan(
                    StyleSpan(Typeface.BOLD),
                    idx,
                    idx + highlight.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
        val bodyLayout = StaticLayout.Builder
            .obtain(spannableBody, 0, spannableBody.length, bodyTextPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(6f, 1.65f)
            .build()
        canvas.save()
        canvas.translate(MARGIN_LEFT, y)
        bodyLayout.draw(canvas)
        canvas.restore()
        y += bodyLayout.height + 26f

        // Right-aligned Judicial Officer Signature Block
        val resolvedJudgeName = order.judgeName.ifBlank {
            record.courtNumberAndJudge.substringAfter("-").substringBefore("-").trim().ifBlank { "Presiding Officer" }
        }
        val resolvedDesig = order.judgeDesignation.ifBlank {
            record.courtNumberAndJudge.substringAfter(" - ", "Judicial Officer").trim()
        }
        val resolvedDistrict = order.district.ifBlank { record.district }
        val sigX = PAGE_WIDTH - MARGIN_RIGHT - 180f

        canvas.drawText("($resolvedJudgeName)", sigX, y, sigBoldPaint)
        y += 14f
        canvas.drawText(resolvedDesig, sigX, y, sigRegularPaint)
        y += 14f
        if (resolvedDistrict.isNotBlank()) {
            canvas.drawText(resolvedDistrict, sigX, y, sigRegularPaint)
            y += 14f
        }
        if (order.judgeUid.isNotBlank()) {
            canvas.drawText(order.judgeUid, sigX, y, sigRegularPaint)
            y += 14f
        }

        y += 10f

        // Date of Order (Left-aligned bold)
        val orderDateDisplay = order.orderDate.replace("-", ".")
        canvas.drawText("Date of Order: $orderDateDisplay", MARGIN_LEFT, y, headerBoldPaint)

        y += 26f

        // Stenographer line
        val stenoLine = order.stenoCredit.ifBlank { "Steno Gr. II" }
        canvas.drawText(stenoLine, MARGIN_LEFT, y, stenoPaint)

        // Bottom-left subtle Digital Signature Stamp matching official eCourts PDFs
        val sigName = order.digitalSignatureName.ifBlank { resolvedDistrict.uppercase() }
        val sigStampDate = order.digitalSignatureDate.ifBlank { "$orderDateDisplay 12:00:00 +0530" }
        val stampY = PAGE_HEIGHT - 44f
        canvas.drawText(sigName, 36f, stampY + 8f, digitalSigTitlePaint)
        canvas.drawText("Digitally", 72f, stampY, digitalSigMetaPaint)
        canvas.drawText("signed by", 72f, stampY + 5.5f, digitalSigMetaPaint)
        canvas.drawText(sigName, 72f, stampY + 11f, digitalSigMetaPaint)
        canvas.drawText("Date:", 72f, stampY + 16.5f, digitalSigMetaPaint)
        canvas.drawText(sigStampDate, 72f, stampY + 22f, digitalSigMetaPaint)

        document.finishPage(page)

        val baos = ByteArrayOutputStream()
        document.writeTo(baos)
        return baos.toByteArray()
        } finally {
            runCatching { document.close() }
        }
    }
}
