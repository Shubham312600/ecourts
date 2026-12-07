package com.example.extensions.ocr

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext

/**
 * Abstraction over the underlying local OCR provider so production uses Google ML Kit
 * on-device recognition while JVM unit tests can run deterministic verification.
 */
interface OcrProcessor {
    suspend fun recognizeBitmap(bitmap: Bitmap, includeElementDetails: Boolean): OcrResult
    fun close()
}

/**
 * Production on-device Google ML Kit Text Recognition processor.
 * Operates completely locally without sending any images to external AI or cloud services.
 */
class MlKitOcrProcessor : OcrProcessor {
    private val recognizer: TextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    @Volatile
    private var isClosed = false

    override suspend fun recognizeBitmap(bitmap: Bitmap, includeElementDetails: Boolean): OcrResult {
        check(!isClosed) { "OcrProcessor has already been closed." }
        require(!bitmap.isRecycled) { "Cannot run OCR on a recycled bitmap." }
        coroutineContext.ensureActive()

        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val visionText: Text = recognizer.process(inputImage).await()
        coroutineContext.ensureActive()

        val confidenceSamples = mutableListOf<Float>()
        val mappedBlocks = visionText.textBlocks.map { block ->
            val mappedLines = block.lines.map { line ->
                val lineConf = line.confidence
                if (lineConf != null && lineConf in 0f..1f) {
                    confidenceSamples.add(lineConf)
                }
                val mappedElements = if (includeElementDetails) {
                    line.elements.map { el ->
                        val elConf = el.confidence
                        if (elConf != null && elConf in 0f..1f) {
                            confidenceSamples.add(elConf)
                        }
                        OcrElement(
                            text = el.text,
                            boundingBox = el.boundingBox?.toOcrBox(),
                            confidence = elConf
                        )
                    }
                } else {
                    emptyList()
                }
                OcrLine(
                    text = line.text,
                    boundingBox = line.boundingBox?.toOcrBox(),
                    elements = mappedElements,
                    confidence = lineConf
                )
            }
            OcrTextBlock(
                text = block.text,
                boundingBox = block.boundingBox?.toOcrBox(),
                lines = mappedLines
            )
        }

        val avgConf = if (confidenceSamples.isNotEmpty()) {
            confidenceSamples.average().toFloat().coerceIn(0f, 1f)
        } else {
            null
        }

        return OcrResult(
            fullText = visionText.text.trim(),
            blocks = mappedBlocks,
            averageConfidence = avgConf,
            confidenceDisclaimer = OcrResult.OCR_CONFIDENCE_DISCLAIMER
        )
    }

    override fun close() {
        if (!isClosed) {
            isClosed = true
            runCatching { recognizer.close() }
        }
    }

    private fun Rect.toOcrBox(): OcrBoundingBox = OcrBoundingBox(left, top, right, bottom)
}

/**
 * Reusable local OCR Engine for eCourts AI Extensions Engine 2.0.
 * Features:
 * - On-device Google ML Kit text recognition (independent of internet connectivity)
 * - Optional image preprocessing (grayscale, contrast, scaling, denoise)
 * - Result caching + in-flight request deduplication per image hash
 * - Multi-attempt recognition with graceful fallback
 * - Strict CAPTCHA security guard (refuses CAPTCHA bitmaps)
 * - Coroutine cancellation and bounded timeout enforcement
 */
class OcrEngine(
    private val processor: OcrProcessor = MlKitOcrProcessor(),
    private val preprocessor: ImagePreprocessor = ImageProcessingEngine()
) {
    private val resultCache = ConcurrentHashMap<String, OcrResult>()
    private val inFlightJobs = ConcurrentHashMap<String, CompletableDeferred<OcrResult>>()

    fun getCachedResult(cacheKey: String): OcrResult? = resultCache[cacheKey]

    suspend fun recognize(
        bitmap: Bitmap,
        sourceId: String,
        configuration: OcrConfiguration = OcrConfiguration()
    ): OcrResult = withContext(Dispatchers.Default) {
        // 1. Enforce strict CAPTCHA protection policy
        try {
            ImageProcessingEngine.validateAuthorizedSource(sourceId)
        } catch (sec: SecurityException) {
            return@withContext OcrResult(
                fullText = "",
                errorMessage = sec.message ?: "Blocked protected image source."
            )
        }

        if (bitmap.isRecycled) {
            return@withContext OcrResult(
                fullText = "",
                errorMessage = "Image bitmap is no longer available (recycled)."
            )
        }

        val startedAt = System.currentTimeMillis()
        val metadata = runCatching { preprocessor.extractMetadata(bitmap, sourceId) }.getOrElse { err ->
            return@withContext OcrResult(
                fullText = "",
                errorMessage = "Failed to inspect image metadata: ${err.localizedMessage ?: "invalid bitmap"}"
            )
        }

        val dedupKey = "${metadata.contentHash}_${configuration.preprocessOptions.cacheKeySuffix()}_a${configuration.maxAttempts}"

        if (configuration.enableCaching) {
            resultCache[dedupKey]?.let { cached ->
                return@withContext cached.copy(
                    fromCache = true,
                    durationMs = System.currentTimeMillis() - startedAt
                )
            }
        }

        // Deduplicate concurrent OCR requests on the exact same image
        val newDeferred = CompletableDeferred<OcrResult>()
        val existingDeferred = inFlightJobs.putIfAbsent(dedupKey, newDeferred)
        if (existingDeferred != null) {
            return@withContext existingDeferred.await().copy(fromCache = true)
        }

        try {
            val maxAttempts = configuration.maxAttempts.coerceIn(1, 3)
            var bestResult: OcrResult? = null
            var lastError: Throwable? = null
            var attemptsUsed = 0

            val result = withTimeout(configuration.timeoutMs.coerceIn(2_000L, 60_000L)) {
                for (attempt in 1..maxAttempts) {
                    coroutineContext.ensureActive()
                    attemptsUsed = attempt
                    val attemptOptions = when (attempt) {
                        1 -> configuration.preprocessOptions
                        2 -> configuration.preprocessOptions.copy(
                            grayscale = true,
                            contrastFactor = (configuration.preprocessOptions.contrastFactor + 0.3f).coerceAtMost(2.2f)
                        )
                        else -> PreprocessOptions(
                            grayscale = false,
                            contrastFactor = 1.0f,
                            scaleFactor = 1.5f,
                            denoisePass = false
                        )
                    }

                    val targetBitmap = runCatching {
                        if (attemptOptions == PreprocessOptions.fromPreset("RAW")) {
                            bitmap
                        } else {
                            preprocessor.preprocess(bitmap, sourceId, attemptOptions)
                        }
                    }.getOrElse { bitmap }

                    try {
                        val candidate = processor.recognizeBitmap(targetBitmap, configuration.includeElementDetails)
                        val currentBest = bestResult
                        if (currentBest == null || candidate.fullText.length > currentBest.fullText.length) {
                            bestResult = candidate
                        }
                        if (candidate.fullText.isNotBlank() && (candidate.averageConfidence == null || candidate.averageConfidence >= 0.72f)) {
                            break
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        lastError = e
                    }
                }

                val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
                val finalRes = bestResult?.copy(
                    attemptCount = attemptsUsed,
                    durationMs = elapsed,
                    fromCache = false,
                    imageMetadata = metadata
                ) ?: OcrResult(
                    fullText = "",
                    attemptCount = attemptsUsed,
                    durationMs = elapsed,
                    imageMetadata = metadata,
                    errorMessage = lastError?.localizedMessage ?: "Local OCR recognition failed."
                )
                finalRes
            }

            if (configuration.enableCaching && result.isSuccess) {
                if (resultCache.size >= MAX_CACHED_RESULTS) {
                    resultCache.clear()
                }
                resultCache[dedupKey] = result
            }
            newDeferred.complete(result)
            result
        } catch (ce: CancellationException) {
            newDeferred.cancel(ce)
            throw ce
        } catch (e: Exception) {
            val errResult = OcrResult(
                fullText = "",
                durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L),
                imageMetadata = metadata,
                errorMessage = "OCR failed: ${e.localizedMessage ?: e.javaClass.simpleName}"
            )
            newDeferred.complete(errResult)
            errResult
        } finally {
            inFlightJobs.remove(dedupKey)
        }
    }

    fun clearCache() {
        resultCache.clear()
        preprocessor.clearCache()
    }

    fun release() {
        resultCache.clear()
        inFlightJobs.values.forEach { it.cancel() }
        inFlightJobs.clear()
        preprocessor.releaseAll()
        processor.close()
    }

    companion object {
        private const val MAX_CACHED_RESULTS = 32
    }
}
