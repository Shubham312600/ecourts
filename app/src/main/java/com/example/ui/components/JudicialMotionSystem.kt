package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGrant
import com.example.ui.theme.GoldAccentRich
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.TurquoiseAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile spring press scale modifier — gives cards, buttons, and chips responsive physical depth
 * without intercepting clickable events.
 */
fun Modifier.pressSpringScale(
    pressedScale: Float = 0.96f,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press_spring_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            while (true) {
                awaitPointerEventScope {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    waitForUpOrCancellation()
                    isPressed = false
                }
            }
        }
}

/**
 * Staggered spring entrance animation for cards, tiles, and chat items.
 * Runs once per key so scrolling remains silky smooth.
 */
@Composable
fun StaggeredEntranceItem(
    index: Int,
    modifier: Modifier = Modifier,
    key: Any = index,
    slideDistancePx: Float = 26f,
    content: @Composable () -> Unit
) {
    val alphaAnim = remember(key) { Animatable(0f) }
    val offsetYAnim = remember(key) { Animatable(slideDistancePx) }
    val scaleAnim = remember(key) { Animatable(0.96f) }

    LaunchedEffect(key) {
        val staggerMs = (index.coerceIn(0, 10) * 32L)
        if (staggerMs > 0L) delay(staggerMs)
        launch {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }
        launch {
            offsetYAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = offsetYAnim.value
            scaleX = scaleAnim.value
            scaleY = scaleAnim.value
        }
    ) {
        content()
    }
}

/**
 * Animated radar-pulse live indicator dot used for Live Govt Sync, AI Active, and Today badges.
 */
@Composable
fun PulsingLiveDot(
    color: Color = EmeraldGrant,
    size: Dp = 9.dp,
    isPulsing: Boolean = true,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "pulsing_live_dot")
    val ringScale by infinite.animateFloat(
        initialValue = 0.8f,
        targetValue = 2.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dot_ring_scale"
    )
    val ringAlpha by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dot_ring_alpha"
    )

    Box(
        modifier = modifier.size(size * 2.1f),
        contentAlignment = Alignment.Center
    ) {
        if (isPulsing) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val r = (size.toPx() * 0.5f) * ringScale
                drawCircle(
                    color = color.copy(alpha = ringAlpha),
                    radius = r.coerceAtMost(this.size.minDimension * 0.5f),
                    center = center
                )
            }
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Stationary iridescent judicial border modifier (Royal Blue -> Cyan -> Burnished Gold -> Electric Blue)
 * whose liquid light gradient smoothly orbits around the exact rounded outline of the bubble or input bar
 * without ever rotating or distorting the box geometry.
 */
fun Modifier.animatedJudicialBorderGlow(
    active: Boolean,
    cornerRadius: Dp = 18.dp,
    strokeWidth: Dp = 2.dp
): Modifier = composed {
    if (!active) return@composed this
    val infinite = rememberInfiniteTransition(label = "judicial_border_glow")
    val phaseRad by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "border_gradient_phase"
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.62f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "border_alpha"
    )

    this.drawWithContent {
        drawContent()
        if (size.width <= 2f || size.height <= 2f) return@drawWithContent
        val strokePx = strokeWidth.toPx()
        val halfStroke = strokePx / 2f
        val radiusPx = (cornerRadius.toPx() - halfStroke).coerceAtLeast(0f)
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val span = (maxOf(size.width, size.height) * 0.65f).coerceAtLeast(1f)
        val dx = cos(phaseRad) * span
        val dy = sin(phaseRad) * span
        val colors = listOf(
            RoyalBlue.copy(alpha = glowAlpha),
            CyanHighlight.copy(alpha = glowAlpha),
            GoldAccentRich.copy(alpha = glowAlpha * 0.94f),
            ElectricBlue.copy(alpha = glowAlpha),
            RoyalBlue.copy(alpha = glowAlpha)
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = colors,
                start = Offset(cx - dx, cy - dy),
                end = Offset(cx + dx, cy + dy)
            ),
            topLeft = Offset(halfStroke, halfStroke),
            size = Size(
                (size.width - strokePx).coerceAtLeast(0f),
                (size.height - strokePx).coerceAtLeast(0f)
            ),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = strokePx)
        )
    }
}

/**
 * Signature eCourts AI Thinking Visualizer:
 * Combines a dual-orbit Judicial Neural Constellation Canvas, a flowing sine-wave thought ribbon,
 * and cross-fading legal reasoning stages while AI prepares its response.
 */
@Composable
fun JudicialAiThinkingVisualizer(
    statusHint: String = "",
    modifier: Modifier = Modifier
) {
    val ecColors = LocalECourtsColors.current
    val infinite = rememberInfiniteTransition(label = "ai_thinking_engine")

    val orbitPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_phase"
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val corePulse by infinite.animateFloat(
        initialValue = 0.84f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "core_pulse"
    )
    val shimmerShift by infinite.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )

    val stages = remember(statusHint) {
        if (statusHint.isNotBlank()) {
            listOf(
                statusHint,
                "Reviewing statutes & court rules…",
                "Formatting structured response…"
            )
        } else {
            listOf(
                "eCourts AI is thinking…",
                "Analyzing Indian legal context…",
                "Preparing structured answer & tables…",
                "Refining court-ready citations…"
            )
        }
    }
    var stageIndex by remember(stages) { mutableIntStateOf(0) }
    LaunchedEffect(stages) {
        while (true) {
            delay(1850L)
            stageIndex = (stageIndex + 1) % stages.size
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Unique Judicial Neural Orbit Orb
            Canvas(modifier = Modifier.size(44.dp)) {
                val w = size.width
                val h = size.height
                if (w <= 2f || h <= 2f) return@Canvas
                val cx = w * 0.5f
                val cy = h * 0.5f
                val rx = w * 0.44f
                val ry = h * 0.22f

                // Outer ambient halo
                val outerHaloR = (w * 0.50f * corePulse).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CyanHighlight.copy(alpha = 0.30f),
                            RoyalBlue.copy(alpha = 0.14f),
                            RoyalBlue.copy(alpha = 0f)
                        ),
                        center = Offset(cx, cy),
                        radius = outerHaloR
                    ),
                    radius = outerHaloR,
                    center = Offset(cx, cy)
                )

                // Orbit Ring 1 (+32 deg)
                rotate(degrees = 32f, pivot = Offset(cx, cy)) {
                    drawOval(
                        color = ElectricBlue.copy(alpha = 0.55f),
                        topLeft = Offset(cx - rx, cy - ry),
                        size = Size(rx * 2f, ry * 2f),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    val px = cx + rx * cos(orbitPhase)
                    val py = cy + ry * sin(orbitPhase)
                    drawCircle(color = CyanHighlight.copy(alpha = 0.35f), radius = 5.dp.toPx(), center = Offset(px, py))
                    drawCircle(color = CyanHighlight, radius = 2.8.dp.toPx(), center = Offset(px, py))
                }

                // Orbit Ring 2 (-32 deg, counter-rotating gold particle)
                rotate(degrees = -32f, pivot = Offset(cx, cy)) {
                    drawOval(
                        color = BurnishedGold.copy(alpha = 0.52f),
                        topLeft = Offset(cx - rx, cy - ry),
                        size = Size(rx * 2f, ry * 2f),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    val gx = cx + rx * cos(-orbitPhase + 1.4f)
                    val gy = cy + ry * sin(-orbitPhase + 1.4f)
                    drawCircle(color = GoldAccentRich.copy(alpha = 0.38f), radius = 5.dp.toPx(), center = Offset(gx, gy))
                    drawCircle(color = GoldAccentRich, radius = 2.7.dp.toPx(), center = Offset(gx, gy))
                }

                // Vertical faint orbital ring
                rotate(degrees = 90f, pivot = Offset(cx, cy)) {
                    drawOval(
                        color = RoyalBlue.copy(alpha = 0.32f),
                        topLeft = Offset(cx - rx * 0.85f, cy - ry * 0.85f),
                        size = Size(rx * 1.7f, ry * 1.7f),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }

                // Pulsing Judicial Core
                val coreGradientR = (7.5.dp.toPx() * corePulse).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PureWhite, CyanHighlight, RoyalBlue),
                        center = Offset(cx, cy),
                        radius = coreGradientR
                    ),
                    radius = (6.5.dp.toPx() * corePulse).coerceAtLeast(1f),
                    center = Offset(cx, cy)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (ecColors.isDark) RoyalBlue.copy(alpha = 0.28f) else RoyalBlue.copy(alpha = 0.12f),
                        border = BorderStroke(0.7.dp, CyanHighlight.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "AI NEURAL ENGINE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    // 3 cascading neural dots
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (i in 0 until 3) {
                            val dotPulse = ((sin(wavePhase - i * 0.9f) + 1f) * 0.5f)
                            Box(
                                modifier = Modifier
                                    .size((4.5f + dotPulse * 2.5f).dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (i == 1) BurnishedGold else CyanHighlight
                                            .copy(alpha = 0.45f + dotPulse * 0.55f)
                                    )
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = stages[stageIndex],
                    transitionSpec = {
                        (slideInVertically { it / 2 } + fadeIn(tween(240))) togetherWith
                            (slideOutVertically { -it / 2 } + fadeOut(tween(180)))
                    },
                    label = "thinking_stage_label"
                ) { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Flowing Dual-Harmonic Thought Wave Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
        ) {
            val w = size.width
            if (w <= 2f || size.height <= 1f) return@Canvas
            val midY = size.height * 0.5f
            val wave1 = Path()
            val wave2 = Path()
            val steps = 48
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = w * t
                val envelope = sin(t * PI).toFloat()
                val y1 = midY + sin(t * 10f - wavePhase * 2f) * (size.height * 0.36f) * envelope
                val y2 = midY + cos(t * 8f + wavePhase * 1.6f) * (size.height * 0.28f) * envelope
                if (i == 0) {
                    wave1.moveTo(x, y1)
                    wave2.moveTo(x, y2)
                } else {
                    wave1.lineTo(x, y1)
                    wave2.lineTo(x, y2)
                }
            }
            drawPath(
                path = wave2,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        GoldAccentRich.copy(alpha = 0.72f),
                        TurquoiseAccent.copy(alpha = 0.65f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = wave1,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        RoyalBlue.copy(alpha = 0.85f),
                        CyanHighlight,
                        ElectricBlue.copy(alpha = 0.85f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Shimmering skeletal preview bars simulating structured document generation
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(0.92f, 0.78f, 0.58f).forEachIndexed { idx, frac ->
                val base = if (ecColors.isDark) Color(0xFF1A3260) else Color(0xFFE1EEFF)
                val highlight = if (ecColors.isDark) CyanHighlight.copy(alpha = 0.28f) else PureWhite.copy(alpha = 0.92f)
                val startX = (shimmerShift - 0.25f + idx * 0.08f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac)
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to base,
                                    (startX.coerceIn(0.05f, 0.90f)) to highlight,
                                    1.0f to base
                                )
                            )
                        )
                )
            }
        }
    }
}

/**
 * Compact live streaming header shown at the top of an AI bubble while words are actively streaming in.
 */
@Composable
fun AnimatedAiRespondingHeader(
    isStreaming: Boolean,
    modifier: Modifier = Modifier
) {
    val ecColors = LocalECourtsColors.current
    AnimatedVisibility(visible = isStreaming) {
        val infinite = rememberInfiniteTransition(label = "ai_responding_bar")
        val sweep by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "responding_sweep"
        )

        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PulsingLiveDot(
                    color = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                    size = 6.dp
                )
                Text(
                    text = "Writing response…",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (ecColors.isDark) CyanHighlight else RoyalBlue
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
            ) {
                val w = size.width
                if (w <= 2f || size.height <= 0.5f) return@Canvas
                val trackColor = if (ecColors.isDark) Color(0xFF1A3363) else Color(0xFFDCEBFF)
                drawRect(color = trackColor)
                val barW = (w * 0.42f).coerceAtLeast(1f)
                val left = (w + barW) * sweep - barW
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, RoyalBlue, CyanHighlight, GoldAccentRich, Color.Transparent),
                        startX = left,
                        endX = left + barW
                    ),
                    topLeft = Offset(left, 0f),
                    size = Size(barW, size.height)
                )
            }
        }
    }
}

/**
 * Dual-orbit spinning neural icon used inside the AI Send button while AI is busy.
 */
@Composable
fun AnimatedNeuralSendLoader(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    val infinite = rememberInfiniteTransition(label = "neural_send_loader")
    val angle1 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "send_arc_1"
    )
    val angle2 by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "send_arc_2"
    )

    Canvas(modifier = modifier.size(size)) {
        if (this.size.width <= 2f || this.size.height <= 2f) return@Canvas
        val strokeOuter = 2.2.dp.toPx()
        val strokeInner = 1.8.dp.toPx()
        drawArc(
            color = PureWhite,
            startAngle = angle1,
            sweepAngle = 210f,
            useCenter = false,
            style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
        )
        val inset = 4.5.dp.toPx()
        val innerW = (this.size.width - inset * 2f).coerceAtLeast(1f)
        val innerH = (this.size.height - inset * 2f).coerceAtLeast(1f)
        drawArc(
            color = GoldAccentRich,
            startAngle = angle2,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(innerW, innerH),
            style = Stroke(width = strokeInner, cap = StrokeCap.Round)
        )
        drawCircle(
            color = CyanHighlight,
            radius = 2.2.dp.toPx(),
            center = center
        )
    }
}
