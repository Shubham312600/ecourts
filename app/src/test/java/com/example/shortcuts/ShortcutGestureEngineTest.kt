package com.example.shortcuts

import com.example.data.AppCustomizationConfig
import com.example.data.AppCustomizationEngine
import com.example.data.SettingsSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class ShortcutGestureEngineTest {

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float, steps: Int = 16): List<GesturePoint> =
        (0..steps).map { i ->
            val t = i.toFloat() / steps.toFloat()
            GesturePoint(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t)
        }

    private fun polyline(vertices: List<Pair<Float, Float>>, stepsPerSeg: Int = 12): List<GesturePoint> {
        val out = mutableListOf<GesturePoint>()
        for (i in 0 until vertices.lastIndex) {
            val (x1, y1) = vertices[i]
            val (x2, y2) = vertices[i + 1]
            val seg = line(x1, y1, x2, y2, stepsPerSeg)
            if (i == 0) out.addAll(seg) else out.addAll(seg.drop(1))
        }
        return out
    }

    private fun arc(
        cx: Float,
        cy: Float,
        radius: Float,
        startDeg: Float,
        endDeg: Float,
        steps: Int = 28
    ): List<GesturePoint> =
        (0..steps).map { i ->
            val t = i.toFloat() / steps.toFloat()
            val rad = (startDeg + (endDeg - startDeg) * t) * PI.toFloat() / 180f
            GesturePoint(cx + radius * cos(rad), cy + radius * sin(rad))
        }

    private fun makeSignC(cx: Float = 150f, cy: Float = 150f, radius: Float = 80f): List<List<GesturePoint>> =
        listOf(arc(cx, cy, radius, startDeg = -45f, endDeg = -315f))

    private fun makeSignO(cx: Float = 150f, cy: Float = 150f, radius: Float = 80f): List<List<GesturePoint>> =
        listOf(arc(cx, cy, radius, startDeg = 0f, endDeg = 360f, steps = 36))

    private fun makeSignL(ox: Float = 80f, oy: Float = 60f, scale: Float = 120f): List<List<GesturePoint>> =
        listOf(polyline(listOf(ox to oy, ox to (oy + scale), (ox + scale * 0.85f) to (oy + scale))))

    private fun makeSignZ(ox: Float = 80f, oy: Float = 60f, scale: Float = 120f): List<List<GesturePoint>> =
        listOf(
            polyline(
                listOf(
                    ox to oy,
                    (ox + scale) to oy,
                    ox to (oy + scale),
                    (ox + scale) to (oy + scale)
                )
            )
        )

    private fun makeSignX(ox: Float = 80f, oy: Float = 60f, scale: Float = 120f, reversedOrder: Boolean = false): List<List<GesturePoint>> {
        val s1 = line(ox, oy, ox + scale, oy + scale)
        val s2 = line(ox + scale, oy, ox, oy + scale)
        return if (reversedOrder) listOf(s2, s1) else listOf(s1, s2)
    }

    private fun makeSignT(ox: Float = 80f, oy: Float = 60f, scale: Float = 120f): List<List<GesturePoint>> =
        listOf(
            line(ox, oy, ox + scale, oy),
            line(ox + scale * 0.5f, oy, ox + scale * 0.5f, oy + scale)
        )

    private fun encoded(strokes: List<List<GesturePoint>>): String {
        val sig = ShortcutGestureEngine.normalizeRawStrokes(strokes)
        assertNotNull("Expected valid normalized signature", sig)
        return ShortcutGestureEngine.serialize(sig!!)
    }

    @Test
    fun rejectsAccidentalTinyTaps() {
        val tinyTap = listOf(listOf(GesturePoint(10f, 10f), GesturePoint(12f, 11f)))
        assertNull(ShortcutGestureEngine.normalizeRawStrokes(tinyTap))

        val tooShort = listOf(
            listOf(
                GesturePoint(10f, 10f),
                GesturePoint(13f, 10f),
                GesturePoint(16f, 10f),
                GesturePoint(19f, 10f)
            )
        )
        assertNull(ShortcutGestureEngine.normalizeRawStrokes(tooShort))
    }

    @Test
    fun translationAndScaleInvarianceMatchesHighConfidence() {
        val smallTopLeftC = ShortcutGestureEngine.normalizeRawStrokes(makeSignC(cx = 60f, cy = 60f, radius = 35f))!!
        val largeBottomRightC = ShortcutGestureEngine.normalizeRawStrokes(makeSignC(cx = 420f, cy = 380f, radius = 160f))!!

        val (confidence, _) = ShortcutGestureEngine.compareSignatures(smallTopLeftC, largeBottomRightC)
        assertTrue("Expected confidence >= 0.85f for scaled/translated C, got $confidence", confidence >= 0.85f)
    }

    @Test
    fun singleStrokeSignsDiscriminateAccurately() {
        val scC = AppShortcut(id = "sc_c", title = "Cause List", gestureSignature = encoded(makeSignC()))
        val scL = AppShortcut(id = "sc_l", title = "Legal Draft", gestureSignature = encoded(makeSignL()))
        val scZ = AppShortcut(id = "sc_z", title = "Voice AI", gestureSignature = encoded(makeSignZ()))
        val scO = AppShortcut(id = "sc_o", title = "eVehicle RC", gestureSignature = encoded(makeSignO()))
        val all = listOf(scC, scL, scZ, scO)

        val matchC = ShortcutGestureEngine.matchRawStrokes(makeSignC(cx = 210f, cy = 190f, radius = 95f), all)
        val matchL = ShortcutGestureEngine.matchRawStrokes(makeSignL(ox = 120f, oy = 90f, scale = 150f), all)
        val matchZ = ShortcutGestureEngine.matchRawStrokes(makeSignZ(ox = 40f, oy = 40f, scale = 180f), all)
        val matchO = ShortcutGestureEngine.matchRawStrokes(makeSignO(cx = 240f, cy = 200f, radius = 110f), all)

        assertEquals("sc_c", matchC?.shortcut?.id)
        assertEquals("sc_l", matchL?.shortcut?.id)
        assertEquals("sc_z", matchZ?.shortcut?.id)
        assertEquals("sc_o", matchO?.shortcut?.id)
    }

    @Test
    fun multiStrokeSignsTolerateReversedStrokeOrderAndStayDistinct() {
        val scX = AppShortcut(id = "sc_x", title = "Close / Clear", gestureSignature = encoded(makeSignX()))
        val scT = AppShortcut(id = "sc_t", title = "Today Hearing", gestureSignature = encoded(makeSignT()))
        val scO = AppShortcut(id = "sc_o", title = "Open Docket", gestureSignature = encoded(makeSignO()))
        val all = listOf(scX, scT, scO)

        // Draw X with strokes in reversed order
        val reversedXMatch = ShortcutGestureEngine.matchRawStrokes(
            makeSignX(ox = 150f, oy = 110f, scale = 140f, reversedOrder = true),
            all
        )
        assertNotNull("Expected reversed-order X to match sc_x", reversedXMatch)
        assertEquals("sc_x", reversedXMatch?.shortcut?.id)

        // Draw T and ensure it does not match X or O
        val tMatch = ShortcutGestureEngine.matchRawStrokes(
            makeSignT(ox = 100f, oy = 80f, scale = 135f),
            all
        )
        assertEquals("sc_t", tMatch?.shortcut?.id)
    }

    @Test
    fun disabledShortcutsAreIgnoredDuringMatching() {
        val disabledL = AppShortcut(
            id = "sc_disabled",
            title = "Disabled Shortcut",
            isEnabled = false,
            gestureSignature = encoded(makeSignL())
        )
        val match = ShortcutGestureEngine.matchRawStrokes(makeSignL(), listOf(disabledL))
        assertNull(match)
    }

    @Test
    fun duplicateConflictDetectionCatchesCollisionsAndRespectsExclusion() {
        val existingZ = AppShortcut(id = "sc_z", title = "Voice AI", gestureSignature = encoded(makeSignZ()))
        val newZ = ShortcutGestureEngine.normalizeRawStrokes(makeSignZ(ox = 130f, oy = 100f, scale = 140f))!!

        val conflict = ShortcutGestureEngine.findConflictingShortcut(
            signature = newZ,
            existingShortcuts = listOf(existingZ),
            excludeShortcutId = "sc_other"
        )
        assertNotNull("Expected conflict when another shortcut uses the same Z sign", conflict)
        assertEquals("sc_z", conflict?.shortcut?.id)

        val excluded = ShortcutGestureEngine.findConflictingShortcut(
            signature = newZ,
            existingShortcuts = listOf(existingZ),
            excludeShortcutId = "sc_z"
        )
        assertNull("Expected no conflict when excluding the shortcut being edited", excluded)
    }

    @Test
    fun serializationRoundTripStaysCompactAndPreservesShortcutEngineStorage() {
        val rawSig = ShortcutGestureEngine.normalizeRawStrokes(makeSignX())!!
        val wire = ShortcutGestureEngine.serialize(rawSig)
        assertTrue("Serialized wire must be non-empty", wire.isNotBlank())
        assertTrue("Serialized wire must fit <= 1400 chars", wire.length <= ShortcutGestureEngine.MAX_SERIALIZED_LENGTH)

        val decoded = ShortcutGestureEngine.deserialize(wire)
        assertNotNull(decoded)
        assertEquals(rawSig.strokeCount, decoded!!.strokeCount)
        assertEquals(rawSig.totalPoints, decoded.totalPoints)

        // Round-trip through ShortcutEngine local JSON & Firestore map
        val baseList = listOf(AppShortcut(id = "sc_1", title = "My Court Preset"))
        val updated = ShortcutEngine.setGestureSignature(baseList, "sc_1", wire)
        assertTrue(updated.first().hasGestureSign)
        assertEquals(wire, updated.first().gestureSignature)

        val json = ShortcutEngine.serializeShortcuts(updated)
        val restored = ShortcutEngine.deserializeShortcuts(json)
        assertEquals(1, restored.size)
        assertEquals(wire, restored.first().gestureSignature)

        val cloudMap = ShortcutEngine.toFirestoreMap(updated.first(), "user_123")
        assertEquals(wire, cloudMap["gestureSignature"])
        val fromCloud = ShortcutEngine.fromFirestoreMap("sc_1", cloudMap, "user_123")
        assertNotNull(fromCloud)
        assertEquals(wire, fromCloud!!.gestureSignature)

        // Clearing sign works cleanly
        val cleared = ShortcutEngine.setGestureSignature(updated, "sc_1", null)
        assertFalse(cleared.first().hasGestureSign)
        assertNull(cleared.first().gestureSignature)
    }

    @Test
    fun rightDrawerVisibleShortcutsCapsAtSixUntilExpanded() {
        val twelve = (1..12).map { i -> AppShortcut(id = "sc_$i", title = "Shortcut $i") }

        val collapsed = ShortcutEngine.rightDrawerVisibleShortcuts(twelve, expanded = false)
        assertEquals(6, collapsed.size)
        assertEquals("sc_1", collapsed.first().id)
        assertEquals("sc_6", collapsed.last().id)

        val expanded = ShortcutEngine.rightDrawerVisibleShortcuts(twelve, expanded = true)
        assertEquals(12, expanded.size)

        val four = twelve.take(4)
        assertEquals(4, ShortcutEngine.rightDrawerVisibleShortcuts(four, expanded = false).size)
    }

    @Test
    fun literalNullAndInvalidGestureSignaturesAreRejected() {
        val literalNull = AppShortcut(id = "sc_null", title = "Null Sign", gestureSignature = "null")
        val garbage = AppShortcut(id = "sc_bad", title = "Bad Sign", gestureSignature = "not_a_signature")
        assertFalse(literalNull.hasGestureSign)
        assertFalse(garbage.hasGestureSign)

        val rawJson = """[{"id":"sc_1","title":"Cause List","gestureSignature":null}]"""
        val parsed = ShortcutEngine.deserializeShortcuts(rawJson)
        assertEquals(1, parsed.size)
        assertNull(parsed.first().gestureSignature)
        assertFalse(parsed.first().hasGestureSign)
    }

    @Test
    fun rightDrawerSignPadBottomPositionPersistsAndResets() {
        val bottomConfig = AppCustomizationConfig(rightDrawerSignPadAtBottom = true)
        val serialized = AppCustomizationEngine.serialize(bottomConfig)
        val restored = AppCustomizationEngine.deserialize(serialized)
        assertNotNull(restored)
        assertTrue(restored!!.rightDrawerSignPadAtBottom)

        val reset = AppCustomizationEngine.resetSection(restored, SettingsSection.SMART_SHORTCUTS)
        assertFalse(reset.rightDrawerSignPadAtBottom)
    }
}
