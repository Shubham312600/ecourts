package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldAccentRich
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Independent state machine for the interactive AI Judge mascot inside the AI Command Center.
 */
enum class AiJudgeState(
    val badge: String,
    val subtitle: String
) {
    IDLE("Idle", "Ready for your legal command"),
    GREETING("Welcome", "Welcome! How can I assist you today?"),
    LISTENING("Listening", "Listening to your command…"),
    SEARCHING("Searching", "Scanning live eCourts records…"),
    THINKING("Thinking", "Analyzing your question…"),
    RESPONDING("Responding", "Presenting legal analysis…"),
    SUCCESS("Completed", "Action completed smoothly"),
    ERROR("Attention", "Network check needed — tap Diagnostics")
}

@Composable
private fun rememberLifecycleActive(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return isResumed
}

/**
 * Compact interactive AI Judge status bar with live animated eyes, neural pulse bars,
 * expandable Hero Stage toggle, and a 1-tap Full-Screen AI Chat button.
 */
@Composable
fun AnimatedAiJudgeCommandStrip(
    state: AiJudgeState,
    animationsEnabled: Boolean,
    showHeroStage: Boolean,
    onToggleHeroStage: () -> Unit,
    onEnterFullScreen: () -> Unit,
    showFullScreenButton: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isLifecycleActive = rememberLifecycleActive()
    val animateNow = animationsEnabled && isLifecycleActive

    val accentColor by animateColorAsState(
        targetValue = when (state) {
            AiJudgeState.ERROR -> Color(0xFFFFB74D)
            AiJudgeState.SUCCESS -> Color(0xFF2CE88D)
            AiJudgeState.THINKING, AiJudgeState.SEARCHING -> CyanHighlight
            AiJudgeState.LISTENING -> Color(0xFF40E0D0)
            AiJudgeState.RESPONDING -> Color(0xFF63D2FF)
            AiJudgeState.GREETING -> GoldAccentRich
            AiJudgeState.IDLE -> CyanHighlight
        },
        animationSpec = tween(360),
        label = "judge_accent_color"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF061A44), Color(0xFF09235A))
                )
            )
    ) {
        // Compact interactive status strip (always sleek, gives 1-tap Full Screen + Hero expand)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF071B47).copy(alpha = 0.94f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("ai_judge_status_strip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleHeroStage)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniAnimatedJudgeAvatar(
                    state = state,
                    accentColor = accentColor,
                    animateNow = animateNow,
                    size = 34.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "AI Judge • ${state.badge}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = state.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite.copy(alpha = 0.86f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Subtle animated activity bars
                AiJudgeWaveBars(
                    state = state,
                    accentColor = accentColor,
                    animateNow = animateNow
                )

                // Expand/Collapse Hero Stage chevron
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.08f))
                        .clickable(onClick = onToggleHeroStage)
                        .testTag("ai_judge_toggle_hero_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (showHeroStage) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (showHeroStage) "Collapse AI Judge Stage" else "Expand AI Judge Stage",
                        tint = PureWhite.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // 1-Tap Full-Screen Chat Mode button right next to AI Judge bar
                if (showFullScreenButton) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElectricBlue.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .pressSpringScale(0.94f)
                            .clickable(onClick = onEnterFullScreen)
                            .testTag("ai_enter_fullscreen_strip_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fullscreen,
                                contentDescription = "Full Screen AI Chat",
                                tint = CyanHighlight,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Full",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = PureWhite
                            )
                        }
                    }
                }
            }
        }

        // Expandable Full Layered Animated AI Judge Hero Stage
        AnimatedVisibility(
            visible = showHeroStage,
            enter = expandVertically(tween(280)) + fadeIn(tween(240)),
            exit = shrinkVertically(tween(220)) + fadeOut(tween(180))
        ) {
            AnimatedAiJudgeHeroStage(
                state = state,
                accentColor = accentColor,
                animateNow = animateNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
            )
        }
    }
}

@Composable
private fun MiniAnimatedJudgeAvatar(
    state: AiJudgeState,
    accentColor: Color,
    animateNow: Boolean,
    size: Dp
) {
    val infinite = rememberInfiniteTransition(label = "mini_judge_anim")
    val phase by if (animateNow) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "mini_judge_phase"
        )
    } else {
        remember { mutableStateOf(0.25f) }
    }

    val eyeShiftX by animateFloatAsState(
        targetValue = when (state) {
            AiJudgeState.SEARCHING -> 1.8f
            AiJudgeState.THINKING -> -1.4f
            AiJudgeState.LISTENING -> 0.5f
            else -> 0f
        },
        animationSpec = tween(260),
        label = "mini_eye_x"
    )
    val eyeShiftY by animateFloatAsState(
        targetValue = when (state) {
            AiJudgeState.LISTENING -> 1.6f
            AiJudgeState.THINKING -> -0.8f
            else -> 0f
        },
        animationSpec = tween(260),
        label = "mini_eye_y"
    )

    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        // Rotating micro cyan ring
        val ringAngle = if (animateNow) phase * 360f else 0f
        rotate(ringAngle, pivot = Offset(cx, cy)) {
            drawArc(
                color = accentColor.copy(alpha = 0.65f),
                startAngle = 0f,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = Offset(1.5f, 1.5f),
                size = Size(w - 3f, h - 3f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Visor head frame
        val visorW = w * 0.72f
        val visorH = h * 0.56f
        val visorLeft = (w - visorW) / 2f
        val visorTop = (h - visorH) / 2f
        drawRoundRect(
            color = Color(0xFF0A2457),
            topLeft = Offset(visorLeft, visorTop),
            size = Size(visorW, visorH),
            cornerRadius = CornerRadius(visorH * 0.42f, visorH * 0.42f)
        )
        drawRoundRect(
            color = PureWhite.copy(alpha = 0.92f),
            topLeft = Offset(visorLeft, visorTop),
            size = Size(visorW, visorH),
            cornerRadius = CornerRadius(visorH * 0.42f, visorH * 0.42f),
            style = Stroke(width = 1.8.dp.toPx())
        )

        // Natural periodic blink (~94%..98% of cycle)
        val blinkScaleY = if (animateNow && phase > 0.93f && phase < 0.985f) {
            val t = abs((phase - 0.9575f) / 0.0275f).coerceIn(0.12f, 1f)
            t
        } else 1f

        val eyeY = cy + eyeShiftY
        val eyeSpacing = visorW * 0.22f
        val eyeR = w * 0.085f
        listOf(cx - eyeSpacing + eyeShiftX, cx + eyeSpacing + eyeShiftX).forEach { ex ->
            drawOval(
                color = accentColor,
                topLeft = Offset(ex - eyeR, eyeY - eyeR * blinkScaleY),
                size = Size(eyeR * 2f, (eyeR * 2f * blinkScaleY).coerceAtLeast(1.5f))
            )
        }
    }
}

@Composable
private fun AiJudgeWaveBars(
    state: AiJudgeState,
    accentColor: Color,
    animateNow: Boolean
) {
    val infinite = rememberInfiniteTransition(label = "judge_wave_bars")
    val phase by if (animateNow) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (state) {
                        AiJudgeState.LISTENING, AiJudgeState.THINKING, AiJudgeState.SEARCHING -> 850
                        AiJudgeState.RESPONDING -> 1100
                        else -> 2200
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val activeMultiplier = when (state) {
        AiJudgeState.LISTENING, AiJudgeState.THINKING, AiJudgeState.SEARCHING, AiJudgeState.RESPONDING -> 1.0f
        AiJudgeState.GREETING, AiJudgeState.SUCCESS -> 0.72f
        AiJudgeState.IDLE, AiJudgeState.ERROR -> 0.35f
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until 3) {
            val wave = if (animateNow) ((sin(phase + i * 1.1f) + 1f) * 0.5f) else 0.45f
            val hDp = (6f + 10f * wave * activeMultiplier).dp
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(hDp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor.copy(alpha = 0.55f + 0.45f * wave))
            )
        }
    }
}

/**
 * Full layered vector Animated AI Judge stage seamlessly integrated into the deep-navy
 * and electric-blue courthouse backdrop (no rectangular frame or image container).
 */
@Composable
fun AnimatedAiJudgeHeroStage(
    state: AiJudgeState,
    accentColor: Color,
    animateNow: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "ai_judge_hero")
    val slowCycle by if (animateNow) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hero_slow_cycle"
        )
    } else {
        remember { mutableStateOf(0.2f) }
    }

    val fastCycle by if (animateNow) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero_fast_cycle"
        )
    } else {
        remember { mutableStateOf(0.5f) }
    }

    val headTiltTarget = when (state) {
        AiJudgeState.THINKING -> -6.5f
        AiJudgeState.SEARCHING -> 7.5f
        AiJudgeState.GREETING -> 4.5f
        AiJudgeState.SUCCESS -> -3.5f
        AiJudgeState.ERROR -> -5.0f
        AiJudgeState.LISTENING -> 2.5f
        else -> 0f
    }
    val animatedHeadTilt by animateFloatAsState(
        targetValue = headTiltTarget,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "hero_head_tilt"
    )

    val gazeYTarget = when (state) {
        AiJudgeState.LISTENING -> 3.5f
        AiJudgeState.THINKING -> -1.5f
        else -> 0f
    }
    val animatedGazeY by animateFloatAsState(
        targetValue = gazeYTarget,
        animationSpec = tween(320),
        label = "hero_gaze_y"
    )

    val eyeGlowBoost by animateFloatAsState(
        targetValue = when (state) {
            AiJudgeState.THINKING, AiJudgeState.SEARCHING, AiJudgeState.LISTENING, AiJudgeState.SUCCESS -> 1.0f
            AiJudgeState.RESPONDING, AiJudgeState.GREETING -> 0.85f
            AiJudgeState.IDLE, AiJudgeState.ERROR -> 0.55f
        },
        animationSpec = tween(360),
        label = "hero_eye_boost"
    )

    Box(modifier = modifier.clipToBounds()) {
        Canvas(modifier = Modifier.fillMaxSize().clipToBounds()) {
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f) return@Canvas
            val radSlow = slowCycle * 2f * PI.toFloat()

            // Deep navy to electric-blue seamless atmospheric background
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF061A44),
                        Color(0xFF0A2A6A),
                        Color(0xFF071E50)
                    )
                )
            )

            // Subtle courthouse architecture on the left with pulsing windows
            val pulseAlpha = 0.22f + 0.14f * fastCycle
            drawCourtDomeArchitecture(
                originX = w * 0.02f,
                baseY = h * 0.90f,
                archWidth = w * 0.46f,
                archHeight = h * 0.78f,
                primaryColor = ElectricBlue.copy(alpha = 0.24f),
                accentColor = CyanHighlight.copy(alpha = pulseAlpha),
                windowColor = accentColor.copy(alpha = 0.16f + 0.16f * fastCycle)
            )

            // Judge center on the right side
            val jx = w * 0.70f
            val jy = h * 0.46f
            val breathOffset = if (animateNow) sin(radSlow * 2f) * 3.2f else 0f

            // Glowing atmospheric halo behind Judge
            val haloR = (h * 0.62f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.30f * eyeGlowBoost),
                        ElectricBlue.copy(alpha = 0.14f),
                        ElectricBlue.copy(alpha = 0f)
                    ),
                    center = Offset(jx, jy),
                    radius = haloR
                ),
                radius = haloR,
                center = Offset(jx, jy)
            )

            // Rotating futuristic cyan rings behind the Judge's head
            val ringRadius = h * 0.38f
            val outerAngle = slowCycle * 360f
            rotate(outerAngle, pivot = Offset(jx, jy)) {
                drawArc(
                    color = accentColor.copy(alpha = 0.52f),
                    startAngle = 15f,
                    sweepAngle = 125f,
                    useCenter = false,
                    topLeft = Offset(jx - ringRadius, jy - ringRadius),
                    size = Size(ringRadius * 2f, ringRadius * 2f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = ElectricBlue.copy(alpha = 0.60f),
                    startAngle = 195f,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(jx - ringRadius, jy - ringRadius),
                    size = Size(ringRadius * 2f, ringRadius * 2f),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            val innerRingR = ringRadius * 0.80f
            rotate(-outerAngle * 1.4f, pivot = Offset(jx, jy)) {
                drawArc(
                    color = CyanHighlight.copy(alpha = 0.38f),
                    startAngle = 60f,
                    sweepAngle = 190f,
                    useCenter = false,
                    topLeft = Offset(jx - innerRingR, jy - innerRingR),
                    size = Size(innerRingR * 2f, innerRingR * 2f),
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // State-specific effects: Listening sound waves or Searching scan arc
            if (state == AiJudgeState.LISTENING || state == AiJudgeState.THINKING) {
                for (waveIdx in 1..2) {
                    val expandR = ringRadius * (0.96f + 0.18f * waveIdx * fastCycle)
                    drawCircle(
                        color = accentColor.copy(alpha = (0.30f - 0.10f * waveIdx) * (1f - fastCycle * 0.5f)),
                        radius = expandR,
                        center = Offset(jx, jy),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            } else if (state == AiJudgeState.SEARCHING) {
                val scanAngle = slowCycle * 720f
                rotate(scanAngle, pivot = Offset(jx, jy)) {
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(CyanHighlight.copy(alpha = 0f), CyanHighlight.copy(alpha = 0.85f)),
                            start = Offset(jx, jy),
                            end = Offset(jx + ringRadius, jy)
                        ),
                        start = Offset(jx, jy),
                        end = Offset(jx + ringRadius, jy),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Subtle floating light particles (8 lightweight particles)
            for (p in 0 until 8) {
                val angle = radSlow + p * 0.785f
                val px = jx + cos(angle * 0.9f) * (ringRadius * (1.05f + (p % 3) * 0.18f))
                val py = jy + sin(angle * 1.2f) * (h * 0.34f)
                val pAlpha = 0.25f + 0.45f * abs(sin(angle))
                drawCircle(
                    color = if (p % 3 == 0) GoldAccentRich.copy(alpha = pAlpha) else CyanHighlight.copy(alpha = pAlpha),
                    radius = if (p % 2 == 0) 2.2.dp.toPx() else 1.5.dp.toPx(),
                    center = Offset(px, py)
                )
            }

            // LAYER 1: Judicial Robe & Shoulders (breathing motion)
            val shoulderY = jy + h * 0.22f + breathOffset
            val robePath = Path().apply {
                moveTo(jx - h * 0.34f, h * 0.96f)
                quadraticTo(jx - h * 0.30f, shoulderY, jx - h * 0.11f, shoulderY - h * 0.04f)
                lineTo(jx + h * 0.11f, shoulderY - h * 0.04f)
                quadraticTo(jx + h * 0.30f, shoulderY, jx + h * 0.34f, h * 0.96f)
                close()
            }
            drawPath(
                path = robePath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF102D6B), DeepJudicialNavy, Color(0xFF04102E)),
                    startY = shoulderY,
                    endY = h
                )
            )
            // Judicial white/cyan collar bands (advocate/judge bands)
            val bandTop = shoulderY - h * 0.02f
            drawRoundRect(
                color = PureWhite.copy(alpha = 0.90f),
                topLeft = Offset(jx - 7.dp.toPx(), bandTop),
                size = Size(5.5.dp.toPx(), 18.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            drawRoundRect(
                color = PureWhite.copy(alpha = 0.90f),
                topLeft = Offset(jx + 1.5.dp.toPx(), bandTop),
                size = Size(5.5.dp.toPx(), 18.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            // Robe cyan edge trim
            drawPath(
                path = robePath,
                color = accentColor.copy(alpha = 0.45f),
                style = Stroke(width = 1.4.dp.toPx())
            )

            // LAYER 2: Gently Swinging Golden Scales of Justice held beside the Judge
            val scaleSwing = if (animateNow) sin(radSlow * 1.5f) * 5.5f else 0f
            val scaleOriginX = jx - h * 0.35f
            val scaleOriginY = jy + h * 0.12f + breathOffset * 0.6f
            drawMiniSwingingScales(
                origin = Offset(scaleOriginX, scaleOriginY),
                scaleSize = h * 0.24f,
                swingDegrees = scaleSwing,
                glow = state == AiJudgeState.SUCCESS || state == AiJudgeState.GREETING
            )

            // LAYER 3: Independent Animated Head + Glowing Blinking Cyan Eyes
            val headTiltDynamic = animatedHeadTilt + (if (animateNow) sin(radSlow) * 2.0f else 0f)
            val headCx = jx
            val headCy = jy - h * 0.03f + breathOffset * 0.7f
            val headR = h * 0.21f
            val blinkScaleY = if (animateNow && slowCycle > 0.93f && slowCycle < 0.975f) {
                abs((slowCycle - 0.9525f) / 0.0225f).coerceIn(0.12f, 1f)
            } else 1f

            withTransform({
                rotate(degrees = headTiltDynamic, pivot = Offset(headCx, headCy + headR * 0.5f))
            }) {
                // Futuristic judicial dome/visor shell
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF1A4EA6), Color(0xFF0A2458)),
                        startY = headCy - headR,
                        endY = headCy + headR
                    ),
                    topLeft = Offset(headCx - headR * 1.05f, headCy - headR * 0.88f),
                    size = Size(headR * 2.1f, headR * 1.72f),
                    cornerRadius = CornerRadius(headR * 0.68f, headR * 0.68f)
                )
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.85f),
                    topLeft = Offset(headCx - headR * 1.05f, headCy - headR * 0.88f),
                    size = Size(headR * 2.1f, headR * 1.72f),
                    cornerRadius = CornerRadius(headR * 0.68f, headR * 0.68f),
                    style = Stroke(width = 1.8.dp.toPx())
                )

                // Inner dark glass face screen
                drawRoundRect(
                    color = Color(0xFF04122F),
                    topLeft = Offset(headCx - headR * 0.82f, headCy - headR * 0.58f),
                    size = Size(headR * 1.64f, headR * 1.14f),
                    cornerRadius = CornerRadius(headR * 0.44f, headR * 0.44f)
                )

                // Golden judicial crown emblem on forehead
                drawCircle(
                    color = GoldAccentRich,
                    radius = 2.6.dp.toPx(),
                    center = Offset(headCx, headCy - headR * 0.72f)
                )

                // Glowing Cyan Eyes with blink + gaze tracking
                val eyeSpacing = headR * 0.38f
                val eyeY = headCy - headR * 0.08f + animatedGazeY
                val eyeR = headR * 0.19f
                listOf(headCx - eyeSpacing, headCx + eyeSpacing).forEach { ex ->
                    // Soft glow aura
                    val eyeAuraR = (eyeR * 2.2f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.55f * eyeGlowBoost), accentColor.copy(alpha = 0f)),
                            center = Offset(ex, eyeY),
                            radius = eyeAuraR
                        ),
                        radius = eyeAuraR,
                        center = Offset(ex, eyeY)
                    )
                    // Eye core
                    drawOval(
                        color = accentColor,
                        topLeft = Offset(ex - eyeR, eyeY - eyeR * blinkScaleY),
                        size = Size(eyeR * 2f, (eyeR * 2f * blinkScaleY).coerceAtLeast(1.8f))
                    )
                    // Specular highlight sparkle
                    if (blinkScaleY > 0.5f) {
                        drawCircle(
                            color = PureWhite.copy(alpha = 0.9f),
                            radius = eyeR * 0.34f,
                            center = Offset(ex - eyeR * 0.25f, eyeY - eyeR * 0.25f)
                        )
                    }
                }

                // Friendly subtle expression arc
                val smilePath = Path().apply {
                    val sy = headCy + headR * 0.28f
                    val sw = headR * 0.26f
                    if (state == AiJudgeState.ERROR) {
                        moveTo(headCx - sw, sy + 2.dp.toPx())
                        quadraticTo(headCx, sy - 2.dp.toPx(), headCx + sw, sy + 2.dp.toPx())
                    } else {
                        moveTo(headCx - sw, sy)
                        quadraticTo(headCx, sy + 4.5.dp.toPx(), headCx + sw, sy)
                    }
                }
                drawPath(
                    path = smilePath,
                    color = accentColor.copy(alpha = 0.85f),
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Smooth neon wave ribbon across the bottom edge
            val wavePath = Path().apply {
                moveTo(0f, h * 0.88f)
                cubicTo(w * 0.25f, h * 0.80f, w * 0.58f, h * 0.97f, w, h * 0.86f)
            }
            drawPath(
                path = wavePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        ElectricBlue.copy(alpha = 0.35f),
                        CyanHighlight.copy(alpha = 0.85f),
                        ElectricBlue.copy(alpha = 0.40f)
                    )
                ),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Left-side subtle caption overlay (never overlaps the Judge on the right)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 16.dp, end = 150.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DeepJudicialNavy.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "AI JUDGE • ${state.badge.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(
                text = state.subtitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = PureWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Tap bar to collapse or tap Full for Distraction-Free Chat",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.72f),
                maxLines = 2
            )
        }
    }
}

private fun DrawScope.drawMiniSwingingScales(
    origin: Offset,
    scaleSize: Float,
    swingDegrees: Float,
    glow: Boolean
) {
    val gold = if (glow) Color(0xFFFFE58F) else GoldAccentRich
    // Vertical stand
    drawLine(
        color = gold,
        start = Offset(origin.x, origin.y - scaleSize * 0.35f),
        end = Offset(origin.x, origin.y + scaleSize * 0.55f),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
    if (glow) {
        val scaleHaloR = (scaleSize * 0.8f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GoldAccent.copy(alpha = 0.45f), GoldAccent.copy(alpha = 0f)),
                center = origin,
                radius = scaleHaloR
            ),
            radius = scaleHaloR,
            center = origin
        )
    }
    withTransform({
        rotate(degrees = swingDegrees, pivot = Offset(origin.x, origin.y - scaleSize * 0.25f))
    }) {
        val beamY = origin.y - scaleSize * 0.25f
        val leftX = origin.x - scaleSize * 0.44f
        val rightX = origin.x + scaleSize * 0.44f
        drawLine(
            color = gold,
            start = Offset(leftX, beamY),
            end = Offset(rightX, beamY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        listOf(leftX, rightX).forEach { px ->
            val panY = beamY + scaleSize * 0.42f
            drawLine(color = gold.copy(alpha = 0.85f), start = Offset(px, beamY), end = Offset(px - scaleSize * 0.14f, panY), strokeWidth = 1.dp.toPx())
            drawLine(color = gold.copy(alpha = 0.85f), start = Offset(px, beamY), end = Offset(px + scaleSize * 0.14f, panY), strokeWidth = 1.dp.toPx())
            val pan = Path().apply {
                moveTo(px - scaleSize * 0.16f, panY)
                lineTo(px + scaleSize * 0.16f, panY)
                quadraticTo(px, panY + scaleSize * 0.16f, px - scaleSize * 0.16f, panY)
                close()
            }
            drawPath(path = pan, color = gold)
        }
    }
}
