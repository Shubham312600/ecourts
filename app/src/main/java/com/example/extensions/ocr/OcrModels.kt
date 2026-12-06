package com.example.extensions.ocr

/**
 * Metadata extracted from an authorized app-owned Android Bitmap.
 */
data class ImageMetadata(
    val width: Int,
    val height: Int,
    val configName: String,
    val byteCount: Int,
    val sourceId: String,
    val contentHash: String
)

/**
 * Image preprocessing options for improving readability of scanned legal orders,
 * notices, FIRs, and attached court documents prior to local OCR.
 */
data class PreprocessOptions(
    val grayscale: Boolean = true,
    val contrastFactor: Float = 1.25f,
    val scaleFactor: Float = 1.0f,
    val denoisePass: Boolean = false,
    val maxDimension: Int = 2048
) {
    fun cacheKeySuffix(): String =
        "g=${grayscale}_c=${"%.2f".format(contrastFactor)}_s=${"%.2f".format(scaleFactor)}_d=${denoisePass}_m=$maxDimension"

    companion object {
        fun fromPreset(preset: String, contrastOverride: Float? = null, scaleOverride: Float? = null): PreprocessOptions {
            val base = when (preset.trim().uppercase()) {
                "GRAYSCALE_HIGH_CONTRAST" -> PreprocessOptions(
                    grayscale = true,
                    contrastFactor = 1.55f,
                    scaleFactor = 1.25f,
                    denoisePass = false
                )
                "SCALE_2X" -> PreprocessOptions(
                    grayscale = false,
                    contrastFactor = 1.15f,
                    scaleFactor = 2.0f,
                    denoisePass = false
                )
                "DENOISE" -> PreprocessOptions(
                    grayscale = true,
                    contrastFactor = 1.3f,
                    scaleFactor = 1.0f,
                    denoisePass = true
                )
                "NONE", "RAW" -> PreprocessOptions(
                    grayscale = false,
                    contrastFactor = 1.0f,
                    scaleFactor = 1.0f,
                    denoisePass = false
                )
                else -> PreprocessOptions(
                    grayscale = true,
                    contrastFactor = 1.3f,
                    scaleFactor = 1.25f,
                    denoisePass = false
                )
            }
            return base.copy(
                contrastFactor = (contrastOverride ?: base.contrastFactor).coerceIn(0.5f, 3.0f),
                scaleFactor = (scaleOverride ?: base.scaleFactor).coerceIn(0.25f, 3.0f)
            )
        }
    }
}

/**
 * Configuration passed into OcrEngine for local on-device text recognition.
 */
data class OcrConfiguration(
    val preprocessOptions: PreprocessOptions = PreprocessOptions(),
    val maxAttempts: Int = 1,
    val enableCaching: Boolean = true,
    val includeElementDetails: Boolean = true,
    val timeoutMs: Long = 12_000L
)

data class OcrBoundingBox(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)

data class OcrElement(
    val text: String,
    val boundingBox: OcrBoundingBox?,
    val confidence: Float?
)

data class OcrLine(
    val text: String,
    val boundingBox: OcrBoundingBox?,
    val elements: List<OcrElement> = emptyList(),
    val confidence: Float? = null
)

data class OcrTextBlock(
    val text: String,
    val boundingBox: OcrBoundingBox?,
    val lines: List<OcrLine> = emptyList()
)

/**
 * Structured output of local ML Kit text recognition.
 * Note: averageConfidence is heuristic OCR metadata and is never a guarantee of 100% accuracy.
 */
data class OcrResult(
    val fullText: String,
    val blocks: List<OcrTextBlock> = emptyList(),
    val averageConfidence: Float? = null,
    val confidenceDisclaimer: String = OCR_CONFIDENCE_DISCLAIMER,
    val attemptCount: Int = 1,
    val durationMs: Long = 0L,
    val fromCache: Boolean = false,
    val imageMetadata: ImageMetadata? = null,
    val errorMessage: String? = null
) {
    val isSuccess: Boolean get() = errorMessage == null

    fun formattedConfidenceSummary(): String {
        val confPct = averageConfidence?.let { "${(it.coerceIn(0f, 1f) * 100f).toInt()}% heuristic" } ?: "N/A"
        val lineCount = blocks.sumOf { it.lines.size }
        return "blocks=${blocks.size}, lines=$lineCount, score=$confPct (verify manually; OCR is not guaranteed 100% accurate)"
    }

    companion object {
        const val OCR_CONFIDENCE_DISCLAIMER =
            "Heuristic on-device OCR metadata only — OCR cannot guarantee 100% recognition accuracy."
    }
}
