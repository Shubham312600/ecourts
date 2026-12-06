package com.example.extensions.ocr

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Pure integer rectangle representation so masking geometry can be verified in JVM unit tests
 * without requiring Android graphics framework classes.
 */
data class MaskedPixelRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val isEmpty: Boolean get() = right <= left || bottom <= top
}

/**
 * Thread-safe registry of live CAPTCHA composable bounding rects in window coordinates.
 * Any screen capture taken by the Extension Engine automatically masks out every registered
 * CAPTCHA rect (with safety padding) before image preprocessing or on-device OCR runs.
 */
object CaptchaBoundsRegistry {
    private val boundsByKey = ConcurrentHashMap<String, FloatArray>()

    fun register(key: String, left: Float, top: Float, right: Float, bottom: Float) {
        if (key.isBlank()) return
        if (right <= left || bottom <= top) {
            boundsByKey.remove(key)
            return
        }
        boundsByKey[key] = floatArrayOf(left, top, right, bottom)
    }

    fun unregister(key: String) {
        if (key.isBlank()) return
        boundsByKey.remove(key)
    }

    fun snapshotRawBounds(): List<FloatArray> = boundsByKey.values.map { it.copyOf() }

    fun snapshotRectFs(): List<RectF> = boundsByKey.values.map { arr ->
        RectF(arr[0], arr[1], arr[2], arr[3])
    }

    fun clear() {
        boundsByKey.clear()
    }

    /**
     * Pure helper computing clamped pixel masking rectangles (with [paddingPx] safety margin)
     * for a bitmap of size [bitmapWidth] x [bitmapHeight].
     */
    fun computeMaskedPixelRects(
        rawBounds: List<FloatArray>,
        bitmapWidth: Int,
        bitmapHeight: Int,
        paddingPx: Int = 8
    ): List<MaskedPixelRect> {
        if (bitmapWidth <= 0 || bitmapHeight <= 0 || rawBounds.isEmpty()) return emptyList()
        val pad = paddingPx.coerceAtLeast(0)
        return rawBounds.mapNotNull { arr ->
            if (arr.size < 4) return@mapNotNull null
            val l = (floor(arr[0].toDouble()).toInt() - pad).coerceIn(0, bitmapWidth)
            val t = (floor(arr[1].toDouble()).toInt() - pad).coerceIn(0, bitmapHeight)
            val r = (ceil(arr[2].toDouble()).toInt() + pad).coerceIn(0, bitmapWidth)
            val b = (ceil(arr[3].toDouble()).toInt() + pad).coerceIn(0, bitmapHeight)
            val rect = MaskedPixelRect(l, t, r, b)
            if (rect.isEmpty) null else rect
        }
    }
}

/**
 * Captures the currently active eCourts AI Activity window for on-device Screen Image OCR,
 * strictly masking out any active official eCourts CAPTCHA regions before returning the bitmap.
 * Never accesses other applications or system-wide MediaProjection screens.
 */
object ScreenCaptureProvider {
    @Volatile
    private var activityRef: WeakReference<Activity>? = null

    fun attachActivity(activity: Activity) {
        activityRef = WeakReference(activity)
    }

    fun detachActivity(activity: Activity) {
        val current = activityRef?.get()
        if (current == null || current === activity) {
            activityRef = null
        }
    }

    suspend fun captureActiveScreenSanitized(): Bitmap? {
        val activity = activityRef?.get() ?: return null
        if (activity.isFinishing || activity.isDestroyed) return null

        val rawBitmap = withContext(Dispatchers.Main) {
            val window = activity.window ?: return@withContext null
            val decor = window.decorView
            val width = decor.width
            val height = decor.height
            if (width <= 0 || height <= 0) return@withContext null

            val targetBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val copied = suspendCancellableCoroutine<Boolean> { cont ->
                    runCatching {
                        PixelCopy.request(
                            window,
                            Rect(0, 0, width, height),
                            targetBitmap,
                            { resultCode ->
                                if (cont.isActive) {
                                    cont.resume(resultCode == PixelCopy.SUCCESS)
                                }
                            },
                            Handler(Looper.getMainLooper())
                        )
                    }.onFailure {
                        if (cont.isActive) cont.resume(false)
                    }
                }
                if (copied) {
                    targetBitmap
                } else {
                    // Fallback to software view draw if PixelCopy was unavailable
                    runCatching {
                        val canvas = Canvas(targetBitmap)
                        decor.draw(canvas)
                        targetBitmap
                    }.getOrElse {
                        if (!targetBitmap.isRecycled) targetBitmap.recycle()
                        null
                    }
                }
            } else {
                runCatching {
                    val canvas = Canvas(targetBitmap)
                    decor.draw(canvas)
                    targetBitmap
                }.getOrElse {
                    if (!targetBitmap.isRecycled) targetBitmap.recycle()
                    null
                }
            }
        } ?: return null

        return maskProtectedRegions(rawBitmap, CaptchaBoundsRegistry.snapshotRawBounds())
    }

    /**
     * Masks every registered CAPTCHA bounding region with an opaque fill so CAPTCHA pixels are
     * completely erased before any image processing or ML Kit OCR runs.
     */
    fun maskProtectedRegions(
        bitmap: Bitmap,
        rawBounds: List<FloatArray>,
        paddingPx: Int = 8
    ): Bitmap {
        if (bitmap.isRecycled || rawBounds.isEmpty()) return bitmap
        val maskedRects = CaptchaBoundsRegistry.computeMaskedPixelRects(
            rawBounds = rawBounds,
            bitmapWidth = bitmap.width,
            bitmapHeight = bitmap.height,
            paddingPx = paddingPx
        )
        if (maskedRects.isEmpty()) return bitmap

        val mutable = if (bitmap.isMutable) {
            bitmap
        } else {
            bitmap.copy(Bitmap.Config.ARGB_8888, true)
        }
        val canvas = Canvas(mutable)
        val maskPaint = Paint().apply {
            color = Color.rgb(18, 24, 38)
            style = Paint.Style.FILL
        }
        for (r in maskedRects) {
            canvas.drawRect(
                r.left.toFloat(),
                r.top.toFloat(),
                r.right.toFloat(),
                r.bottom.toFloat(),
                maskPaint
            )
        }
        return mutable
    }
}
