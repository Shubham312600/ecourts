package com.example.shortcuts

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure Kotlin 2D point used by the Hand-Drawn Sign recognition engine.
 * Kept Android-free so every gesture algorithm is 100% JVM unit-testable.
 */
data class GesturePoint(
    val x: Float,
    val y: Float
)

/**
 * Normalized multi-stroke hand-drawn sign representation in [0f, 1f] space.
 */
data class GestureSignature(
    val strokes: List<List<GesturePoint>>
) {
    val strokeCount: Int get() = strokes.size
    val totalPoints: Int get() = strokes.sumOf { it.size }
    val isValid: Boolean get() = strokes.isNotEmpty() && totalPoints >= ShortcutGestureEngine.MIN_NORMALIZED_POINTS
}

data class GestureMatchResult(
    val shortcut: AppShortcut,
    val confidence: Float,
    val distance: Float
)

/**
 * Deterministic, offline-first Hand-Drawn Sign & Multi-Stroke Gesture Recognizer.
 *
 * Supports both single-stroke signs (e.g., C, V, Z, L, O, lightning bolt, checkmark)
 * and multi-stroke signs (e.g., X, T, +, H, initials) with:
 * - Translation & isotropic scale invariance (preserving aspect ratio so "I" != "O")
 * - Hybrid ordered-path + bidirectional point-cloud matching (handles reversed stroke order)
 * - Compact string serialization (<= 1400 chars) compatible with SharedPreferences & Firestore
 */
object ShortcutGestureEngine {

    const val RESAMPLE_POINT_COUNT = 48
    const val MIN_RAW_POINTS = 4
    const val MIN_NORMALIZED_POINTS = 4
    const val MIN_RAW_PATH_LENGTH = 24f
    const val DEFAULT_MATCH_CONFIDENCE = 0.56f
    const val CONFLICT_CONFIDENCE = 0.80f
    const val MAX_SERIALIZED_LENGTH = 1400

    private const val MIN_STROKE_STORAGE_POINTS = 2
    private const val MAX_STORED_STROKES = 6

    /**
     * Converts raw screen-space strokes drawn on any canvas size into a compact,
     * normalized [GestureSignature] in [0f, 1f] space suitable for matching, previewing,
     * and cloud persistence. Returns null if the drawing is too tiny (accidental tap).
     */
    fun normalizeRawStrokes(
        rawStrokes: List<List<GesturePoint>>,
        minPathLength: Float = MIN_RAW_PATH_LENGTH
    ): GestureSignature? {
        val cleaned = rawStrokes
            .map { stroke -> dedupeConsecutivePoints(stroke) }
            .filter { it.size >= 2 }
            .take(MAX_STORED_STROKES)
        if (cleaned.isEmpty()) return null

        val rawPointCount = cleaned.sumOf { it.size }
        val totalLen = cleaned.sumOf { strokeLength(it).toDouble() }.toFloat()
        if (rawPointCount < MIN_RAW_POINTS || totalLen < minPathLength) {
            return null
        }

        // Compute bounding box across all strokes
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        cleaned.forEach { stroke ->
            stroke.forEach { p ->
                if (p.x < minX) minX = p.x
                if (p.x > maxX) maxX = p.x
                if (p.y < minY) minY = p.y
                if (p.y > maxY) maxY = p.y
            }
        }
        val width = (maxX - minX).coerceAtLeast(0f)
        val height = (maxY - minY).coerceAtLeast(0f)
        val span = max(width, height).coerceAtLeast(1f)
        val offsetX = (span - width) * 0.5f
        val offsetY = (span - height) * 0.5f

        // Normalize into [0, 1] preserving aspect ratio (centered inside unit square)
        val unitStrokes = cleaned.map { stroke ->
            stroke.map { p ->
                GesturePoint(
                    x = ((p.x - minX + offsetX) / span).coerceIn(0f, 1f),
                    y = ((p.y - minY + offsetY) / span).coerceIn(0f, 1f)
                )
            }
        }

        // Allocate resampling budget proportionally across strokes so serialized payload stays compact
        val strokeLengths = unitStrokes.map { strokeLength(it).coerceAtLeast(0.001f) }
        val sumUnitLen = strokeLengths.sum().coerceAtLeast(0.001f)
        val targetTotal = RESAMPLE_POINT_COUNT
        val resampledStrokes = unitStrokes.mapIndexed { idx, stroke ->
            val share = ((strokeLengths[idx] / sumUnitLen) * targetTotal)
                .roundToInt()
                .coerceIn(MIN_STROKE_STORAGE_POINTS, targetTotal)
            resampleStroke(stroke, share)
        }
        return GestureSignature(resampledStrokes)
    }

    /**
     * Compact wire encoding: strokes separated by '|', points by ';', coordinates rounded to 3 decimals.
     * Example: "0.100,0.200;0.500,0.800|0.200,0.500;0.800,0.500"
     */
    fun serialize(signature: GestureSignature): String {
        if (!signature.isValid) return ""
        val encoded = signature.strokes.joinToString(separator = "|") { stroke ->
            stroke.joinToString(separator = ";") { p ->
                "${formatCoord(p.x)},${formatCoord(p.y)}"
            }
        }
        return if (encoded.length <= MAX_SERIALIZED_LENGTH) {
            encoded
        } else {
            // Re-compact with fewer points if a multi-stroke drawing somehow exceeded length budget
            val compactStrokes = signature.strokes.map { stroke ->
                resampleStroke(stroke, max(MIN_STROKE_STORAGE_POINTS, stroke.size / 2))
            }
            compactStrokes.joinToString(separator = "|") { stroke ->
                stroke.joinToString(separator = ";") { p ->
                    "${formatCoord(p.x)},${formatCoord(p.y)}"
                }
            }.take(MAX_SERIALIZED_LENGTH)
        }
    }

    fun deserialize(raw: String?): GestureSignature? {
        if (raw.isNullOrBlank()) return null
        val strokes = raw.trim().split("|").mapNotNull { strokeStr ->
            val pts = strokeStr.split(";").mapNotNull { ptStr ->
                val parts = ptStr.split(",")
                if (parts.size != 2) return@mapNotNull null
                val x = parts[0].toFloatOrNull() ?: return@mapNotNull null
                val y = parts[1].toFloatOrNull() ?: return@mapNotNull null
                if (!x.isFinite() || !y.isFinite()) return@mapNotNull null
                GesturePoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
            }
            pts.takeIf { it.size >= MIN_STROKE_STORAGE_POINTS }
        }
        val sig = GestureSignature(strokes)
        return sig.takeIf { it.isValid }
    }

    /**
     * Matches raw drawn strokes against all enabled shortcuts that have a saved hand-drawn sign.
     */
    fun matchRawStrokes(
        rawStrokes: List<List<GesturePoint>>,
        candidates: List<AppShortcut>,
        minConfidence: Float = DEFAULT_MATCH_CONFIDENCE
    ): GestureMatchResult? {
        val querySig = normalizeRawStrokes(rawStrokes) ?: return null
        return matchSignature(querySig, candidates, minConfidence)
    }

    /**
     * Matches an already-normalized [GestureSignature] against candidate shortcuts.
     */
    fun matchSignature(
        query: GestureSignature,
        candidates: List<AppShortcut>,
        minConfidence: Float = DEFAULT_MATCH_CONFIDENCE
    ): GestureMatchResult? {
        if (!query.isValid) return null
        var best: GestureMatchResult? = null
        candidates.forEach { shortcut ->
            if (!shortcut.isEnabled) return@forEach
            val template = deserialize(shortcut.gestureSignature) ?: return@forEach
            val (confidence, distance) = compareSignatures(query, template)
            if (confidence >= minConfidence) {
                val currentBest = best
                if (currentBest == null || confidence > currentBest.confidence) {
                    best = GestureMatchResult(
                        shortcut = shortcut,
                        confidence = confidence,
                        distance = distance
                    )
                }
            }
        }
        return best
    }

    /**
     * Checks if a newly recorded hand-drawn sign closely collides with another existing shortcut.
     */
    fun findConflictingShortcut(
        signature: GestureSignature,
        existingShortcuts: List<AppShortcut>,
        excludeShortcutId: String? = null
    ): GestureMatchResult? {
        val filtered = existingShortcuts.filter {
            it.id != excludeShortcutId && !it.gestureSignature.isNullOrBlank()
        }
        return matchSignature(signature, filtered, minConfidence = CONFLICT_CONFIDENCE)
    }

    /**
     * Computes similarity confidence in [0f, 1f] and combined normalized distance between two signatures.
     */
    fun compareSignatures(a: GestureSignature, b: GestureSignature): Pair<Float, Float> {
        val ptsA = flattenAndResampleCentered(a, RESAMPLE_POINT_COUNT)
        val ptsB = flattenAndResampleCentered(b, RESAMPLE_POINT_COUNT)
        if (ptsA.isEmpty() || ptsB.isEmpty()) return 0f to Float.POSITIVE_INFINITY

        // 1. Ordered path distance (captures direction & shape progression, e.g. C vs O vs Z)
        val orderedForward = meanPairedDistance(ptsA, ptsB)
        // For multi-stroke shapes, also compare reversed stroke order so drawing crossbars first still matches
        val orderedDist = if (a.strokeCount > 1 && b.strokeCount > 1) {
            val reversedB = flattenAndResampleCentered(GestureSignature(b.strokes.reversed()), RESAMPLE_POINT_COUNT)
            min(orderedForward, meanPairedDistance(ptsA, reversedB))
        } else {
            orderedForward
        }

        // 2. Bidirectional point-cloud Chamfer distance (captures pure geometric silhouette)
        val cloudDist = bidirectionalChamferDistance(ptsA, ptsB)

        // 3. Mild stroke-count penalty (keeps 1-stroke 'O' distinct from 2-stroke 'X'/'T')
        val strokeDiff = abs(a.strokeCount - b.strokeCount)
        val strokePenalty = strokeDiff * 0.055f

        // 4. Aspect-ratio alignment penalty (keeps vertical line distinct from horizontal line)
        val aspectA = aspectRatioOf(ptsA)
        val aspectB = aspectRatioOf(ptsB)
        val aspectPenalty = abs(aspectA - aspectB) * 0.08f

        val combinedDistance = (orderedDist * 0.58f) + (cloudDist * 0.42f) + strokePenalty + aspectPenalty
        // Calibrated exponential decay: d=0.0 -> 1.0, d=0.14 -> ~0.72, d=0.24 -> ~0.57, d=0.45 -> ~0.34
        val confidence = exp((-combinedDistance * 2.35f).toDouble()).toFloat().coerceIn(0f, 1f)
        return confidence to combinedDistance
    }

    private fun flattenAndResampleCentered(sig: GestureSignature, count: Int): List<GesturePoint> {
        val flattened = sig.strokes.flatten()
        if (flattened.size < 2) return emptyList()
        val resampled = resampleStroke(flattened, count)
        val cx = resampled.map { it.x }.average().toFloat()
        val cy = resampled.map { it.y }.average().toFloat()
        val centered = resampled.map { GesturePoint(it.x - cx, it.y - cy) }
        // RMS radius normalization for strong scale consistency
        val rms = kotlin.math.sqrt(
            centered.map { (it.x * it.x + it.y * it.y).toDouble() }.average()
        ).toFloat().coerceAtLeast(0.05f)
        return centered.map { GesturePoint(it.x / rms * 0.5f, it.y / rms * 0.5f) }
    }

    private fun meanPairedDistance(a: List<GesturePoint>, b: List<GesturePoint>): Float {
        val n = min(a.size, b.size)
        if (n == 0) return Float.POSITIVE_INFINITY
        var sum = 0f
        for (i in 0 until n) {
            sum += hypot(a[i].x - b[i].x, a[i].y - b[i].y)
        }
        return sum / n
    }

    private fun bidirectionalChamferDistance(a: List<GesturePoint>, b: List<GesturePoint>): Float {
        fun directed(src: List<GesturePoint>, dst: List<GesturePoint>): Float {
            var sum = 0f
            for (p in src) {
                var minD = Float.POSITIVE_INFINITY
                for (q in dst) {
                    val d = hypot(p.x - q.x, p.y - q.y)
                    if (d < minD) minD = d
                }
                sum += minD
            }
            return sum / src.size.coerceAtLeast(1)
        }
        return (directed(a, b) + directed(b, a)) * 0.5f
    }

    private fun aspectRatioOf(points: List<GesturePoint>): Float {
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        points.forEach { p ->
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
        }
        val w = (maxX - minX).coerceAtLeast(0.001f)
        val h = (maxY - minY).coerceAtLeast(0.001f)
        return (w / (w + h)).coerceIn(0f, 1f)
    }

    private fun dedupeConsecutivePoints(points: List<GesturePoint>): List<GesturePoint> {
        if (points.size <= 1) return points
        val out = mutableListOf(points.first())
        for (i in 1 until points.size) {
            val prev = out.last()
            val cur = points[i]
            if (hypot(cur.x - prev.x, cur.y - prev.y) >= 1.5f) {
                out.add(cur)
            }
        }
        return out
    }

    private fun strokeLength(points: List<GesturePoint>): Float {
        var len = 0f
        for (i in 1 until points.size) {
            len += hypot(points[i].x - points[i - 1].x, points[i].y - points[i - 1].y)
        }
        return len
    }

    private fun resampleStroke(points: List<GesturePoint>, targetCount: Int): List<GesturePoint> {
        if (points.isEmpty()) return emptyList()
        if (points.size == 1 || targetCount <= 1) return listOf(points.first())
        val totalLen = strokeLength(points)
        if (totalLen <= 0.0001f) {
            return List(targetCount) { points.first() }
        }
        val interval = totalLen / (targetCount - 1)
        val working = points.toMutableList()
        val result = mutableListOf(working.first())
        var accumulated = 0f
        var i = 1
        while (i < working.size) {
            val prev = working[i - 1]
            val cur = working[i]
            val d = hypot(cur.x - prev.x, cur.y - prev.y)
            if (accumulated + d >= interval && d > 0.00001f) {
                val t = ((interval - accumulated) / d).coerceIn(0f, 1f)
                val nx = prev.x + t * (cur.x - prev.x)
                val ny = prev.y + t * (cur.y - prev.y)
                val interpolated = GesturePoint(nx, ny)
                result.add(interpolated)
                working.add(i, interpolated)
                accumulated = 0f
            } else {
                accumulated += d
            }
            i++
        }
        while (result.size < targetCount) {
            result.add(working.last())
        }
        return result.take(targetCount)
    }

    private fun formatCoord(v: Float): String {
        val scaled = (v.coerceIn(0f, 1f) * 1000f).roundToInt()
        val intPart = scaled / 1000
        val fracPart = scaled % 1000
        return when {
            fracPart == 0 -> "$intPart"
            fracPart % 100 == 0 -> "$intPart.${fracPart / 100}"
            fracPart % 10 == 0 -> "$intPart.${(fracPart / 10).toString().padStart(2, '0')}"
            else -> "$intPart.${fracPart.toString().padStart(3, '0')}"
        }
    }
}
