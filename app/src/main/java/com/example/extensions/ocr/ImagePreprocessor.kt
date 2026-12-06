package com.example.extensions.ocr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt

/**
 * Pure preprocessing contract so image pipelines remain testable and modular.
 */
interface ImagePreprocessor {
    fun extractMetadata(bitmap: Bitmap, sourceId: String): ImageMetadata
    suspend fun preprocess(bitmap: Bitmap, sourceId: String, options: PreprocessOptions): Bitmap
    fun clearCache()
    fun releaseAll()
}

/**
 * Memory-efficient, thread-safe Android Bitmap image processing service for authorized app-owned
 * legal document images (scanned court orders, petitions, FIR copies, uploaded attachments).
 *
 * Security guardrail: explicitly blocks CAPTCHA bitmaps from being read or processed by extensions.
 */
class ImageProcessingEngine(
    maxCacheKilobytes: Int = DEFAULT_CACHE_KB
) : ImagePreprocessor {

    private val lock = Any()
    private val cache = object : LruCache<String, Bitmap>(maxCacheKilobytes.coerceAtLeast(1024)) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return if (value.isRecycled) 1 else (value.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    override fun extractMetadata(bitmap: Bitmap, sourceId: String): ImageMetadata {
        validateAuthorizedSource(sourceId)
        require(!bitmap.isRecycled) { "Bitmap has already been recycled." }
        return ImageMetadata(
            width = bitmap.width,
            height = bitmap.height,
            configName = bitmap.config?.name ?: "UNKNOWN",
            byteCount = bitmap.byteCount,
            sourceId = sourceId,
            contentHash = computeFastBitmapHash(bitmap, sourceId)
        )
    }

    override suspend fun preprocess(
        bitmap: Bitmap,
        sourceId: String,
        options: PreprocessOptions
    ): Bitmap = withContext(Dispatchers.Default) {
        validateAuthorizedSource(sourceId)
        require(!bitmap.isRecycled) { "Cannot preprocess a recycled bitmap." }
        coroutineContext.ensureActive()

        val hash = computeFastBitmapHash(bitmap, sourceId)
        val cacheKey = "${hash}_${options.cacheKeySuffix()}"

        synchronized(lock) {
            val cached = cache.get(cacheKey)
            if (cached != null && !cached.isRecycled) {
                return@withContext cached
            }
        }

        // 1. Scale with bounded dimensions to avoid OOM
        val maxDim = options.maxDimension.coerceIn(256, 3072)
        val requestedScale = options.scaleFactor.coerceIn(0.25f, 3.0f)
        val rawW = (bitmap.width * requestedScale).roundToInt().coerceAtLeast(1)
        val rawH = (bitmap.height * requestedScale).roundToInt().coerceAtLeast(1)
        val clampRatio = minOf(
            1f,
            maxDim.toFloat() / maxOf(rawW, rawH).toFloat()
        )
        val targetW = (rawW * clampRatio).roundToInt().coerceAtLeast(1)
        val targetH = (rawH * clampRatio).roundToInt().coerceAtLeast(1)

        var working: Bitmap = if (targetW != bitmap.width || targetH != bitmap.height) {
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else {
            bitmap.copy(Bitmap.Config.ARGB_8888, true)
        }

        coroutineContext.ensureActive()

        // 2. Grayscale + Contrast enhancement via ColorMatrix
        if (options.grayscale || options.contrastFactor != 1.0f) {
            val transformed = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(transformed)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            val matrix = ColorMatrix()
            if (options.grayscale) {
                val gray = ColorMatrix()
                gray.setSaturation(0f)
                matrix.postConcat(gray)
            }
            val c = options.contrastFactor.coerceIn(0.5f, 3.0f)
            if (c != 1.0f) {
                val translate = (-0.5f * c + 0.5f) * 255f
                val contrastMatrix = ColorMatrix(
                    floatArrayOf(
                        c, 0f, 0f, 0f, translate,
                        0f, c, 0f, 0f, translate,
                        0f, 0f, c, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                matrix.postConcat(contrastMatrix)
            }
            paint.colorFilter = ColorMatrixColorFilter(matrix)
            canvas.drawBitmap(working, 0f, 0f, paint)
            if (working !== bitmap && !working.isRecycled) {
                working.recycle()
            }
            working = transformed
        }

        coroutineContext.ensureActive()

        // 3. Optional lightweight 3x3 smoothing denoise pass (bounded for performance)
        if (options.denoisePass && working.width * working.height <= MAX_DENOISE_PIXELS) {
            val denoised = applyBoxDenoise(working)
            if (working !== bitmap && !working.isRecycled) {
                working.recycle()
            }
            working = denoised
        }

        synchronized(lock) {
            cache.put(cacheKey, working)
        }
        working
    }

    private fun applyBoxDenoise(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        if (w < 3 || h < 3) return src.copy(Bitmap.Config.ARGB_8888, false)
        val inPixels = IntArray(w * h)
        val outPixels = IntArray(w * h)
        src.getPixels(inPixels, 0, w, 0, 0, w, h)

        for (y in 0 until h) {
            for (x in 0 until w) {
                if (x == 0 || y == 0 || x == w - 1 || y == h - 1) {
                    outPixels[y * w + x] = inPixels[y * w + x]
                    continue
                }
                var sumR = 0
                var sumG = 0
                var sumB = 0
                for (dy in -1..1) {
                    val row = (y + dy) * w
                    for (dx in -1..1) {
                        val px = inPixels[row + x + dx]
                        sumR += Color.red(px)
                        sumG += Color.green(px)
                        sumB += Color.blue(px)
                    }
                }
                val centerA = Color.alpha(inPixels[y * w + x])
                outPixels[y * w + x] = Color.argb(centerA, sumR / 9, sumG / 9, sumB / 9)
            }
        }
        val dst = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        dst.setPixels(outPixels, 0, w, 0, 0, w, h)
        return dst
    }

    override fun clearCache() {
        synchronized(lock) {
            cache.evictAll()
        }
    }

    override fun releaseAll() {
        synchronized(lock) {
            val snapshot = cache.snapshot()
            cache.evictAll()
            snapshot.values.forEach { bmp ->
                runCatching {
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }
        }
    }

    companion object {
        private const val DEFAULT_CACHE_KB = 8 * 1024 // 8 MB bounded cache
        private const val MAX_DENOISE_PIXELS = 1_600_000

        /**
         * Enforces security policy: CAPTCHA images are protected human-verification artifacts
         * and may never be read or processed by extension image/OCR pipelines.
         */
        fun isProtectedCaptchaSource(sourceId: String): Boolean {
            val normalized = sourceId.trim().lowercase()
            return normalized.contains("captcha") ||
                normalized.contains("securimage") ||
                normalized.contains("verification_code")
        }

        fun validateAuthorizedSource(sourceId: String) {
            if (isProtectedCaptchaSource(sourceId)) {
                throw SecurityException(
                    "Access denied: CAPTCHA images are protected human-verification controls and cannot be processed by extensions or OCR."
                )
            }
        }

        /**
         * Computes a fast, deterministic content hash from dimensions + sampled pixel grid.
         */
        fun computeFastBitmapHash(bitmap: Bitmap, sourceId: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(sourceId.toByteArray(Charsets.UTF_8))
            val w = bitmap.width
            val h = bitmap.height
            digest.update(byteArrayOf((w shr 8).toByte(), w.toByte(), (h shr 8).toByte(), h.toByte()))
            if (w > 0 && h > 0 && !bitmap.isRecycled) {
                val stepX = (w / 8).coerceAtLeast(1)
                val stepY = (h / 8).coerceAtLeast(1)
                var y = 0
                while (y < h) {
                    var x = 0
                    while (x < w) {
                        val px = runCatching { bitmap.getPixel(x, y) }.getOrDefault(0)
                        digest.update(
                            byteArrayOf(
                                (px shr 24).toByte(),
                                (px shr 16).toByte(),
                                (px shr 8).toByte(),
                                px.toByte()
                            )
                        )
                        x += stepX
                    }
                    y += stepY
                }
            }
            return digest.digest().take(12).joinToString("") { "%02x".format(it) }
        }
    }
}
