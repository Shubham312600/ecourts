package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldAccentRich
import com.example.ui.theme.IceBlue
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.TurquoiseAccent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Regal metallic-gold Judicial Scales of Justice & Chakra Crest.
 * Authentic judicial iconography without fabricating any official government seal.
 */
@Composable
fun JudicialGoldenCrest(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val infinite = rememberInfiniteTransition(label = "golden_crest_glow")
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crest_halo_alpha"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val cx = w * 0.5f

        val goldVertical = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFE599), GoldAccentRich, GoldAccent, Color(0xFF9F741F))
        )
        val goldHorizontal = Brush.horizontalGradient(
            colors = listOf(Color(0xFFB5862A), Color(0xFFFFE28A), GoldAccent, Color(0xFF9E701C))
        )

        // Breathing golden halo glow behind crest
        val haloRadius = (w * 0.56f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GoldAccentRich.copy(alpha = glowAlpha), GoldAccentRich.copy(alpha = 0f)),
                center = Offset(cx, h * 0.44f),
                radius = haloRadius
            ),
            radius = haloRadius,
            center = Offset(cx, h * 0.44f)
        )

        // Crowned Chakra medallion at top of pillar
        val chakraCy = h * 0.22f
        val chakraR = w * 0.14f
        drawCircle(
            brush = goldVertical,
            radius = chakraR,
            center = Offset(cx, chakraCy),
            style = Stroke(width = w * 0.035f)
        )
        drawCircle(
            brush = goldVertical,
            radius = chakraR * 0.26f,
            center = Offset(cx, chakraCy)
        )
        for (i in 0 until 12) {
            val angle = (i * 30.0) * PI / 180.0
            drawLine(
                color = GoldAccentRich,
                start = Offset(cx, chakraCy),
                end = Offset(
                    cx + (chakraR * 0.92f * cos(angle)).toFloat(),
                    chakraCy + (chakraR * 0.92f * sin(angle)).toFloat()
                ),
                strokeWidth = w * 0.018f
            )
        }

        // Central judicial pillar
        drawLine(
            brush = goldVertical,
            start = Offset(cx, h * 0.35f),
            end = Offset(cx, h * 0.82f),
            strokeWidth = w * 0.075f,
            cap = StrokeCap.Round
        )

        // Ornate balance beam
        val beamY = h * 0.43f
        val leftX = w * 0.17f
        val rightX = w * 0.83f
        val beamPath = Path().apply {
            moveTo(leftX, beamY + h * 0.02f)
            quadraticTo(cx - w * 0.16f, beamY - h * 0.045f, cx, beamY - h * 0.02f)
            quadraticTo(cx + w * 0.16f, beamY - h * 0.045f, rightX, beamY + h * 0.02f)
        }
        drawPath(
            path = beamPath,
            brush = goldHorizontal,
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
        )

        // Left & Right scale chains + pans
        listOf(leftX, rightX).forEach { px ->
            val panY = h * 0.67f
            val panHalf = w * 0.135f
            drawLine(
                color = GoldAccentRich,
                start = Offset(px, beamY + h * 0.02f),
                end = Offset(px - panHalf * 0.85f, panY),
                strokeWidth = w * 0.022f
            )
            drawLine(
                color = GoldAccentRich,
                start = Offset(px, beamY + h * 0.02f),
                end = Offset(px + panHalf * 0.85f, panY),
                strokeWidth = w * 0.022f
            )
            val panPath = Path().apply {
                moveTo(px - panHalf, panY)
                lineTo(px + panHalf, panY)
                quadraticTo(px, panY + h * 0.12f, px - panHalf, panY)
                close()
            }
            drawPath(path = panPath, brush = goldVertical)
        }

        // Stepped judicial pedestal base
        drawRoundRect(
            brush = goldHorizontal,
            topLeft = Offset(cx - w * 0.19f, h * 0.80f),
            size = Size(w * 0.38f, h * 0.065f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        drawRoundRect(
            brush = goldHorizontal,
            topLeft = Offset(cx - w * 0.27f, h * 0.865f),
            size = Size(w * 0.54f, h * 0.075f),
            cornerRadius = CornerRadius(w * 0.035f, w * 0.035f)
        )
    }
}

/**
 * Draws the Indian Judicial Dome & Colonnade architectural silhouette inside any Canvas.
 */
fun DrawScope.drawCourtDomeArchitecture(
    originX: Float,
    baseY: Float,
    archWidth: Float,
    archHeight: Float,
    primaryColor: Color,
    accentColor: Color,
    windowColor: Color
) {
    val cx = originX + archWidth * 0.54f

    // Finial & pinnacle
    drawLine(
        color = accentColor,
        start = Offset(cx, baseY - archHeight * 0.98f),
        end = Offset(cx, baseY - archHeight * 0.87f),
        strokeWidth = archWidth * 0.012f,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = accentColor,
        radius = archWidth * 0.018f,
        center = Offset(cx, baseY - archHeight * 0.89f)
    )

    // Main central dome
    val domeW = archWidth * 0.34f
    val domeH = archHeight * 0.38f
    val domePath = Path().apply {
        moveTo(cx - domeW * 0.5f, baseY - archHeight * 0.54f)
        cubicTo(
            cx - domeW * 0.48f, baseY - archHeight * 0.84f,
            cx - domeW * 0.14f, baseY - archHeight * 0.89f,
            cx, baseY - archHeight * 0.89f
        )
        cubicTo(
            cx + domeW * 0.14f, baseY - archHeight * 0.89f,
            cx + domeW * 0.48f, baseY - archHeight * 0.84f,
            cx + domeW * 0.5f, baseY - archHeight * 0.54f
        )
        close()
    }
    drawPath(path = domePath, color = accentColor)

    // Dome drum band
    drawRect(
        color = primaryColor,
        topLeft = Offset(cx - domeW * 0.56f, baseY - archHeight * 0.55f),
        size = Size(domeW * 1.12f, archHeight * 0.11f)
    )
    // Drum arched openings
    val drumCols = 7
    val drumSpan = domeW * 0.96f
    for (i in 0 until drumCols) {
        val wx = (cx - drumSpan * 0.5f) + (drumSpan / drumCols) * (i + 0.25f)
        drawRoundRect(
            color = windowColor,
            topLeft = Offset(wx, baseY - archHeight * 0.525f),
            size = Size((drumSpan / drumCols) * 0.45f, archHeight * 0.065f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }

    // Flanking minor cupolas
    listOf(cx - archWidth * 0.28f, cx + archWidth * 0.28f).forEach { kx ->
        val kw = archWidth * 0.11f
        val kh = archHeight * 0.14f
        drawArc(
            color = accentColor.copy(alpha = accentColor.alpha * 0.85f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(kx - kw * 0.5f, baseY - archHeight * 0.49f - kh * 0.5f),
            size = Size(kw, kh)
        )
        drawRect(
            color = primaryColor,
            topLeft = Offset(kx - kw * 0.55f, baseY - archHeight * 0.49f),
            size = Size(kw * 1.1f, archHeight * 0.07f)
        )
    }

    // Main horizontal cornice / entablature
    drawRect(
        color = accentColor,
        topLeft = Offset(originX + archWidth * 0.04f, baseY - archHeight * 0.43f),
        size = Size(archWidth * 0.94f, archHeight * 0.055f)
    )

    // Central pediment & colonnade facade
    drawRect(
        color = primaryColor,
        topLeft = Offset(originX + archWidth * 0.06f, baseY - archHeight * 0.375f),
        size = Size(archWidth * 0.90f, archHeight * 0.375f)
    )

    // Tall classical columns across the portico
    val columnCount = 11
    val startColX = originX + archWidth * 0.09f
    val colSpan = archWidth * 0.84f
    val colStep = colSpan / columnCount
    for (i in 0 until columnCount) {
        val x = startColX + i * colStep
        // Dark archway bay between columns
        drawRoundRect(
            color = windowColor,
            topLeft = Offset(x + colStep * 0.28f, baseY - archHeight * 0.32f),
            size = Size(colStep * 0.48f, archHeight * 0.24f),
            cornerRadius = CornerRadius(colStep * 0.24f, colStep * 0.24f)
        )
        // Bright column shaft
        drawRect(
            color = accentColor.copy(alpha = (accentColor.alpha * 0.9f).coerceAtMost(1f)),
            topLeft = Offset(x, baseY - archHeight * 0.375f),
            size = Size(colStep * 0.24f, archHeight * 0.34f)
        )
    }

    // Stepped base plinth
    drawRect(
        color = accentColor.copy(alpha = (accentColor.alpha * 0.7f).coerceAtMost(1f)),
        topLeft = Offset(originX, baseY - archHeight * 0.045f),
        size = Size(archWidth, archHeight * 0.045f)
    )
}

/**
 * Draws a crisp 24-spoke Ashoka-inspired Chakra wheel watermark.
 */
fun DrawScope.drawAshokaChakraWatermark(
    center: Offset,
    radius: Float,
    color: Color
) {
    // Outer ring
    drawCircle(
        color = color,
        radius = radius,
        center = center,
        style = Stroke(width = radius * 0.11f)
    )
    // Inner hub
    drawCircle(
        color = color,
        radius = radius * 0.18f,
        center = center
    )
    val spokeCount = 24
    val innerR = radius * 0.18f
    val outerR = radius * 0.91f
    for (i in 0 until spokeCount) {
        val angleDeg = i * (360.0 / spokeCount)
        val angleRad = angleDeg * PI / 180.0
        val midAngleLeft = (angleDeg - 2.6) * PI / 180.0
        val midAngleRight = (angleDeg + 2.6) * PI / 180.0
        val midR = radius * 0.56f

        val spokePath = Path().apply {
            moveTo(
                center.x + (innerR * cos(angleRad)).toFloat(),
                center.y + (innerR * sin(angleRad)).toFloat()
            )
            lineTo(
                center.x + (midR * cos(midAngleLeft)).toFloat(),
                center.y + (midR * sin(midAngleLeft)).toFloat()
            )
            lineTo(
                center.x + (outerR * cos(angleRad)).toFloat(),
                center.y + (outerR * sin(angleRad)).toFloat()
            )
            lineTo(
                center.x + (midR * cos(midAngleRight)).toFloat(),
                center.y + (midR * sin(midAngleRight)).toFloat()
            )
            close()
        }
        drawPath(path = spokePath, color = color)

        // Small semi-circular bead between spokes on inner rim
        val beadAngle = (angleDeg + (180.0 / spokeCount)) * PI / 180.0
        drawCircle(
            color = color,
            radius = radius * 0.032f,
            center = Offset(
                center.x + (radius * 0.92f * cos(beadAngle)).toFloat(),
                center.y + (radius * 0.92f * sin(beadAngle)).toFloat()
            )
        )
    }
}

/**
 * Non-obstructive judicial background watermark with subtle Ashoka Chakra,
 * courthouse dome silhouette, and flowing sky-blue/cyan wave band.
 */
@Composable
fun JudicialWatermarkBackdrop(
    modifier: Modifier = Modifier,
    showChakra: Boolean = true,
    showCourtDome: Boolean = true,
    showBottomWave: Boolean = true
) {
    val isDark = LocalECourtsColors.current.isDark
    val infinite = rememberInfiniteTransition(label = "judicial_watermark_motion")
    val chakraRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 75000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "chakra_slow_rotation"
    )
    val waveDrift by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bottom_wave_drift"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas

        if (showChakra) {
            val chakraRadius = (w * 0.25f).coerceAtMost(h * 0.24f)
            val chakraCenter = Offset(w * 0.5f, h * 0.62f)
            rotate(degrees = chakraRotation, pivot = chakraCenter) {
                drawAshokaChakraWatermark(
                    center = chakraCenter,
                    radius = chakraRadius,
                    color = if (isDark) ElectricBlue.copy(alpha = 0.082f) else RoyalBlue.copy(alpha = 0.068f)
                )
            }
        }

        if (showCourtDome) {
            val domeW = w * 0.72f
            val domeH = domeW * 0.42f
            drawCourtDomeArchitecture(
                originX = w - domeW * 0.92f,
                baseY = h - (if (showBottomWave) h * 0.045f else 0f),
                archWidth = domeW,
                archHeight = domeH,
                primaryColor = if (isDark) ElectricBlue.copy(alpha = 0.09f) else RoyalBlue.copy(alpha = 0.10f),
                accentColor = if (isDark) CyanHighlight.copy(alpha = 0.12f) else ElectricBlue.copy(alpha = 0.14f),
                windowColor = if (isDark) DeepJudicialNavy.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.55f)
            )
        }

        if (showBottomWave) {
            val driftPx = waveDrift * 8.dp.toPx()
            val waveTop = h - 78.dp.toPx()
            val softWave = Path().apply {
                moveTo(0f, waveTop + 26.dp.toPx() + driftPx * 0.4f)
                cubicTo(
                    w * 0.28f, waveTop - 8.dp.toPx() - driftPx,
                    w * 0.68f, waveTop + 42.dp.toPx() + driftPx,
                    w, waveTop + 10.dp.toPx() - driftPx * 0.5f
                )
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = softWave,
                brush = Brush.horizontalGradient(
                    colors = if (isDark) {
                        listOf(
                            RoyalBlue.copy(alpha = 0.20f),
                            CyanHighlight.copy(alpha = 0.18f),
                            ElectricBlue.copy(alpha = 0.22f)
                        )
                    } else {
                        listOf(
                            ElectricBlue.copy(alpha = 0.18f),
                            CyanHighlight.copy(alpha = 0.24f),
                            RoyalBlue.copy(alpha = 0.20f)
                        )
                    }
                )
            )

            val deepWave = Path().apply {
                moveTo(0f, h - 32.dp.toPx() - driftPx * 0.35f)
                cubicTo(
                    w * 0.34f, h - 6.dp.toPx() + driftPx * 0.7f,
                    w * 0.65f, h - 46.dp.toPx() - driftPx * 0.7f,
                    w, h - 22.dp.toPx() + driftPx * 0.35f
                )
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = deepWave,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        DeepJudicialNavy.copy(alpha = if (isDark) 0.55f else 0.78f),
                        RoyalBlue.copy(alpha = if (isDark) 0.45f else 0.82f),
                        ElectricBlue.copy(alpha = if (isDark) 0.38f else 0.72f)
                    )
                )
            )
        }
    }
}

/**
 * Sleek circular Judicial AI Assistant Bot avatar matching Screen 1.
 */
@Composable
fun JudicialAiAvatarBadge(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val infinite = rememberInfiniteTransition(label = "ai_bot_life")
    val haloPulse by infinite.animateFloat(
        initialValue = 0.62f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bot_halo_pulse"
    )
    val blinkCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bot_blink_cycle"
    )
    val isBlinking = blinkCycle in 0.90f..0.95f

    Box(
        modifier = modifier
            .size(size)
            .shadow(6.dp, CircleShape, ambientColor = ElectricBlue.copy(alpha = 0.35f), spotColor = RoyalBlue.copy(alpha = 0.35f))
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFFF3FAFF), Color(0xFFCDEAFF), Color(0xFF9CD6FF))
                )
            )
            .border(1.8.dp, CyanHighlight.copy(alpha = 0.52f + haloPulse * 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f

            // Headset arch
            drawArc(
                brush = Brush.horizontalGradient(listOf(RoyalBlue, ElectricBlue, RoyalBlue)),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.14f, h * 0.08f),
                size = Size(w * 0.72f, h * 0.58f),
                style = Stroke(width = w * 0.075f, cap = StrokeCap.Round)
            )

            // Earcups
            drawRoundRect(
                color = RoyalBlue,
                topLeft = Offset(w * 0.08f, h * 0.34f),
                size = Size(w * 0.12f, h * 0.24f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            drawRoundRect(
                color = RoyalBlue,
                topLeft = Offset(w * 0.80f, h * 0.34f),
                size = Size(w * 0.12f, h * 0.24f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )

            // White glossy robot head
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(PureWhite, Color(0xFFE2F1FF))),
                topLeft = Offset(w * 0.18f, h * 0.22f),
                size = Size(w * 0.64f, h * 0.50f),
                cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
            )
            drawRoundRect(
                color = ElectricBlue.copy(alpha = 0.45f),
                topLeft = Offset(w * 0.18f, h * 0.22f),
                size = Size(w * 0.64f, h * 0.50f),
                cornerRadius = CornerRadius(w * 0.24f, w * 0.24f),
                style = Stroke(width = w * 0.03f)
            )

            // Dark navy digital visor screen
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(DeepJudicialNavy, Color(0xFF0A2E75))),
                topLeft = Offset(w * 0.26f, h * 0.32f),
                size = Size(w * 0.48f, h * 0.28f),
                cornerRadius = CornerRadius(w * 0.13f, w * 0.13f)
            )

            // Glowing cyan digital eyes (with friendly periodic blink)
            val eyeY = h * 0.44f
            if (isBlinking) {
                listOf(cx - w * 0.11f, cx + w * 0.11f).forEach { ex ->
                    drawLine(
                        color = CyanHighlight,
                        start = Offset(ex - w * 0.05f, eyeY),
                        end = Offset(ex + w * 0.05f, eyeY),
                        strokeWidth = w * 0.032f,
                        cap = StrokeCap.Round
                    )
                }
            } else {
                drawCircle(
                    color = CyanHighlight.copy(alpha = 0.28f * haloPulse),
                    radius = w * 0.088f,
                    center = Offset(cx - w * 0.11f, eyeY)
                )
                drawCircle(
                    color = CyanHighlight,
                    radius = w * 0.055f,
                    center = Offset(cx - w * 0.11f, eyeY)
                )
                drawCircle(
                    color = PureWhite,
                    radius = w * 0.02f,
                    center = Offset(cx - w * 0.125f, eyeY - h * 0.015f)
                )

                drawCircle(
                    color = CyanHighlight.copy(alpha = 0.28f * haloPulse),
                    radius = w * 0.088f,
                    center = Offset(cx + w * 0.11f, eyeY)
                )
                drawCircle(
                    color = CyanHighlight,
                    radius = w * 0.055f,
                    center = Offset(cx + w * 0.11f, eyeY)
                )
                drawCircle(
                    color = PureWhite,
                    radius = w * 0.02f,
                    center = Offset(cx + w * 0.095f, eyeY - h * 0.015f)
                )
            }

            // Friendly digital smile
            drawArc(
                color = CyanHighlight,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - w * 0.07f, h * 0.49f),
                size = Size(w * 0.14f, h * 0.07f),
                style = Stroke(width = w * 0.028f, cap = StrokeCap.Round)
            )

            // Neck & shoulders silhouette
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(RoyalBlue, ElectricBlue, RoyalBlue)),
                topLeft = Offset(w * 0.25f, h * 0.76f),
                size = Size(w * 0.50f, h * 0.20f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
            )
        }
    }
}

/**
 * Translucent blue Scales of Justice accent for the bottom-right corner of the AI Welcome card.
 */
@Composable
fun JudicialScalesCornerAccent(
    modifier: Modifier = Modifier,
    size: Dp = 66.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val tint = RoyalBlue.copy(alpha = 0.72f)
        val lightTint = ElectricBlue.copy(alpha = 0.58f)

        // Central pillar
        drawLine(
            color = tint,
            start = Offset(cx, h * 0.14f),
            end = Offset(cx, h * 0.86f),
            strokeWidth = w * 0.06f,
            cap = StrokeCap.Round
        )
        drawCircle(color = lightTint, radius = w * 0.055f, center = Offset(cx, h * 0.14f))

        // Beam
        val leftX = w * 0.16f
        val rightX = w * 0.84f
        val beamY = h * 0.28f
        drawLine(
            color = tint,
            start = Offset(leftX, beamY),
            end = Offset(rightX, beamY),
            strokeWidth = w * 0.045f,
            cap = StrokeCap.Round
        )

        // Hanging pans
        listOf(leftX, rightX).forEach { px ->
            val panY = h * 0.62f
            val panR = w * 0.14f
            drawLine(color = lightTint, start = Offset(px, beamY), end = Offset(px - panR * 0.8f, panY), strokeWidth = w * 0.024f)
            drawLine(color = lightTint, start = Offset(px, beamY), end = Offset(px + panR * 0.8f, panY), strokeWidth = w * 0.024f)
            drawArc(
                color = tint,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(px - panR, panY - panR * 0.5f),
                size = Size(panR * 2f, panR * 1.15f)
            )
        }

        // Base
        drawRoundRect(
            color = tint,
            topLeft = Offset(cx - w * 0.24f, h * 0.84f),
            size = Size(w * 0.48f, h * 0.09f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
    }
}

/**
 * Glossy circular ice-blue cloud badge matching Import, Export, and Google Drive Settings cards.
 */
@Composable
fun JudicialCloudIllustrationBadge(
    isUpload: Boolean,
    showDocumentAccent: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = 66.dp
) {
    val ecColors = LocalECourtsColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = if (ecColors.isDark) {
                        listOf(Color(0xFF1A3E78), Color(0xFF0E254D))
                    } else {
                        listOf(Color(0xFFEBF6FF), Color(0xFFCDE9FF))
                    }
                )
            )
            .border(1.dp, ElectricBlue.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isUpload) Icons.Filled.CloudUpload else Icons.Filled.CloudDownload,
            contentDescription = null,
            tint = RoyalBlue,
            modifier = Modifier.size(size * 0.56f)
        )
        if (showDocumentAccent) {
            Surface(
                shape = RoundedCornerShape(5.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = null,
                        tint = ElectricBlue,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/**
 * Authentic multi-colored Google Drive triangle drawn cleanly in Compose Canvas.
 */
@Composable
fun JudicialGoogleDriveIcon(
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Green left bar
        val greenPath = Path().apply {
            moveTo(w * 0.34f, h * 0.10f)
            lineTo(w * 0.50f, h * 0.38f)
            lineTo(w * 0.22f, h * 0.88f)
            lineTo(w * 0.06f, h * 0.60f)
            close()
        }
        drawPath(greenPath, color = Color(0xFF0F9D58))

        // Yellow/Amber right bar
        val yellowPath = Path().apply {
            moveTo(w * 0.34f, h * 0.10f)
            lineTo(w * 0.66f, h * 0.10f)
            lineTo(w * 0.94f, h * 0.60f)
            lineTo(w * 0.62f, h * 0.60f)
            close()
        }
        drawPath(yellowPath, color = Color(0xFFF4B400))

        // Blue bottom bar
        val bluePath = Path().apply {
            moveTo(w * 0.38f, h * 0.60f)
            lineTo(w * 0.94f, h * 0.60f)
            lineTo(w * 0.78f, h * 0.88f)
            lineTo(w * 0.22f, h * 0.88f)
            close()
        }
        drawPath(bluePath, color = Color(0xFF4285F4))
    }
}

/**
 * Premium deep-navy-to-royal-blue gradient CTA button with glowing turquoise border,
 * optional leading icon + vertical divider, bold white label, and trailing chevron.
 */
@Composable
fun JudicialGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    showDividerAfterLeading: Boolean = true,
    showTrailingChevron: Boolean = true,
    height: Dp = 54.dp,
    cornerRadius: Dp = 16.dp,
    gradientColors: List<Color> = listOf(DeepJudicialNavy, RoyalBlueDeep, Color(0xFF0947B2)),
    borderColor: Color = CyanHighlight,
    testTagName: String? = null
) {
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveColors = if (enabled) {
        gradientColors
    } else {
        listOf(Color(0xFFCBD5E1), Color(0xFFD5DEE9))
    }
    val effectiveBorder = if (enabled) borderColor.copy(alpha = 0.85f) else Color(0xFFCBD5E1)
    val textColor = if (enabled) PureWhite else Color(0xFF64748B)

    val infinite = rememberInfiniteTransition(label = "cta_sheen")
    val sheenOffset by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cta_sheen_offset"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .pressSpringScale(0.97f, enabled = enabled && !isLoading)
            .shadow(
                elevation = if (enabled) 6.dp else 0.dp,
                shape = shape,
                ambientColor = ElectricBlue.copy(alpha = 0.35f),
                spotColor = RoyalBlue.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(Brush.horizontalGradient(effectiveColors))
            .border(1.5.dp, effectiveBorder, shape)
            .clickable(enabled = enabled && !isLoading, onClick = onClick)
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (enabled && !isLoading) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .clipToBounds()
            ) {
                val w = size.width
                val h = size.height
                if (w <= 2f || h <= 2f) return@Canvas
                val bandW = (w * 0.26f).coerceAtLeast(1f)
                val left = w * sheenOffset - bandW
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            PureWhite.copy(alpha = 0.14f),
                            CyanHighlight.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        start = Offset(left, 0f),
                        end = Offset(left + bandW, h)
                    ),
                    topLeft = Offset(left, 0f),
                    size = Size(bandW, h)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.4.dp,
                color = CyanHighlight
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingContent != null) {
                    leadingContent()
                    if (showDividerAfterLeading) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(22.dp)
                                .background(PureWhite.copy(alpha = 0.35f))
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                } else if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(22.dp)
                    )
                    if (showDividerAfterLeading) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(22.dp)
                                .background(PureWhite.copy(alpha = 0.35f))
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (showTrailingChevron) Modifier.weight(1f) else Modifier
                )

                if (showTrailingChevron) {
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = textColor.copy(alpha = 0.92f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        }
    }
}

/**
 * Sky-blue curved wave sub-header bar with circular white back button and bold navy title.
 * Matches Screens 6 (Import), 7 (Export), 8 (Settings), and 9 (Personalize).
 */
@Composable
fun JudicialSubScreenWaveHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
    backButtonTestTag: String = "drawer_tool_back_button"
) {
    val ecColors = LocalECourtsColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        // Soft curved sky-blue wave background
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
        ) {
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f) return@Canvas
            val wavePath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.72f)
                cubicTo(
                    w * 0.70f, h * 1.06f,
                    w * 0.30f, h * 0.88f,
                    0f, h * 0.96f
                )
                close()
            }
            drawPath(
                path = wavePath,
                brush = Brush.horizontalGradient(
                    colors = if (ecColors.isDark) {
                        listOf(Color(0xFF0E2554), Color(0xFF13336E), Color(0xFF0D285E))
                    } else {
                        listOf(Color(0xFFE7F4FF), Color(0xFFCDE9FF), Color(0xFFB3DEFF))
                    }
                )
            )
            // Delicate upper highlight curve
            val highlightPath = Path().apply {
                moveTo(0f, h * 0.74f)
                cubicTo(
                    w * 0.36f, h * 0.95f,
                    w * 0.72f, h * 0.56f,
                    w, h * 0.48f
                )
                lineTo(w, 0f)
                lineTo(0f, 0f)
                close()
            }
            drawPath(
                path = highlightPath,
                color = if (ecColors.isDark) {
                    Color.White.copy(alpha = 0.04f)
                } else {
                    PureWhite.copy(alpha = 0.55f)
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .testTag(backButtonTestTag)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (trailingContent != null) {
                trailingContent()
            }
        }
    }
}

/**
 * Circular soft ice-blue icon badge used on Case Status, Cause List, My Cases headers & cards.
 */
@Composable
fun JudicialCircleIconBadge(
    icon: ImageVector,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    iconSize: Dp = 24.dp,
    tint: Color = RoyalBlue
) {
    val ecColors = LocalECourtsColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = if (ecColors.isDark) {
                        listOf(Color(0xFF15346B), Color(0xFF0E2550))
                    } else {
                        listOf(Color(0xFFCDE9FF), Color(0xFFEAF6FF))
                    }
                )
            )
            .border(1.dp, ElectricBlue.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (ecColors.isDark) CyanHighlight else tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Flowing cyan/electric-blue bottom wave divider used at the bottom edge of the deep navy header.
 */
fun DrawScope.drawHeaderCyanWave(w: Float, h: Float) {
    val ribbonHeight = 14.dp.toPx()
    val backWave = Path().apply {
        moveTo(0f, h - ribbonHeight * 0.95f)
        cubicTo(
            w * 0.28f, h - ribbonHeight * 1.45f,
            w * 0.62f, h - ribbonHeight * 0.15f,
            w, h - ribbonHeight * 0.85f
        )
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = backWave,
        brush = Brush.horizontalGradient(
            colors = listOf(ElectricBlue, CyanHighlight, RoyalBlue, ElectricBlue)
        )
    )

    // Glowing turquoise top edge stroke
    val glowStroke = Path().apply {
        moveTo(0f, h - ribbonHeight * 0.92f)
        cubicTo(
            w * 0.28f, h - ribbonHeight * 1.42f,
            w * 0.62f, h - ribbonHeight * 0.14f,
            w, h - ribbonHeight * 0.82f
        )
    }
    drawPath(
        path = glowStroke,
        brush = Brush.horizontalGradient(
            colors = listOf(CyanHighlight.copy(alpha = 0.55f), Color(0xFF7CF5FF), CyanHighlight.copy(alpha = 0.65f))
        ),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    )

    // Subtle light front sweep blending cleanly into screen background below
    val blendWave = Path().apply {
        moveTo(0f, h - ribbonHeight * 0.45f)
        cubicTo(
            w * 0.30f, h - ribbonHeight * 0.85f,
            w * 0.66f, h + ribbonHeight * 0.18f,
            w, h - ribbonHeight * 0.42f
        )
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = blendWave,
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF009CE6).copy(alpha = 0.72f),
                TurquoiseAccent.copy(alpha = 0.65f),
                RoyalBlue.copy(alpha = 0.78f)
            )
        )
    )
}
