package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Context-aware animation state machine for the interactive AI Judge mascot.
 * Driven strictly by real application events (opening screen, typing, voice, search, thinking, response, success, error).
 */
enum class AiJudgeAnimationState(val statusPillText: String) {
    GREETING("Welcome! How can I assist you today?"),
    IDLE("Ready for your legal command"),
    LISTENING("Listening to your command…"),
    SEARCHING("Scanning court records & legal provisions…"),
    THINKING("Analyzing your question…"),
    RESPONDING("Response ready"),
    SUCCESS("Action completed successfully"),
    ERROR("Network notice — ready to retry")
}

@Stable
class AiJudgeStateController(initialState: AiJudgeAnimationState = AiJudgeAnimationState.GREETING) {
    var currentState by mutableStateOf(initialState)
        private set
    var isVoiceListening by mutableStateOf(false)
        private set
    var customStatusText by mutableStateOf<String?>(null)
        private set

    fun transitionTo(state: AiJudgeAnimationState, statusOverride: String? = null) {
        currentState = state
        customStatusText = statusOverride
    }

    fun setVoiceActive(active: Boolean) {
        isVoiceListening = active
        if (active) {
            currentState = AiJudgeAnimationState.LISTENING
            customStatusText = "Listening to your voice…"
        }
    }

    val effectiveStatusText: String
        get() = customStatusText?.takeIf { it.isNotBlank() } ?: currentState.statusPillText
}

@Composable
fun rememberAiJudgeStateController(
    isBusy: Boolean,
    isStreaming: Boolean,
    isThinkingPlaceholder: Boolean,
    isSearching: Boolean,
    isTyping: Boolean,
    isVoiceActive: Boolean,
    hasLatestError: Boolean,
    latestActionSuccessKey: String?,
    latestResponseKey: String?
): AiJudgeStateController {
    val controller = remember { AiJudgeStateController(AiJudgeAnimationState.GREETING) }
    var hasCompletedGreeting by remember { mutableStateOf(false) }

    // Initial welcoming entrance (State A)
    LaunchedEffect(Unit) {
        controller.transitionTo(AiJudgeAnimationState.GREETING)
        delay(3400L)
        hasCompletedGreeting = true
        if (controller.currentState == AiJudgeAnimationState.GREETING) {
            controller.transitionTo(AiJudgeAnimationState.IDLE)
        }
    }

    // Brief celebration pulse when an action/tool succeeds (State I)
    var celebrationPulse by remember { mutableStateOf(false) }
    LaunchedEffect(latestActionSuccessKey) {
        if (!latestActionSuccessKey.isNullOrBlank()) {
            celebrationPulse = true
            delay(2600L)
            celebrationPulse = false
        }
    }

    // Brief response-ready glow after reply finishes (State F)
    var responseReadyPulse by remember { mutableStateOf(false) }
    LaunchedEffect(latestResponseKey) {
        if (!latestResponseKey.isNullOrBlank() && !isBusy && !hasLatestError) {
            responseReadyPulse = true
            delay(2200L)
            responseReadyPulse = false
        }
    }

    // Event-driven state priority resolution
    LaunchedEffect(
        hasCompletedGreeting,
        isVoiceActive,
        isSearching,
        isBusy,
        isThinkingPlaceholder,
        isStreaming,
        isTyping,
        hasLatestError,
        celebrationPulse,
        responseReadyPulse
    ) {
        controller.setVoiceActive(isVoiceActive)
        when {
            isVoiceActive -> controller.transitionTo(
                AiJudgeAnimationState.LISTENING,
                "Listening to your voice…"
            )
            isSearching -> controller.transitionTo(
                AiJudgeAnimationState.SEARCHING,
                "Scanning eCourts & legal provisions…"
            )
            isBusy && (isThinkingPlaceholder || !isStreaming) -> controller.transitionTo(
                AiJudgeAnimationState.THINKING,
                "Analyzing your question…"
            )
            isBusy && isStreaming -> controller.transitionTo(
                AiJudgeAnimationState.RESPONDING,
                "Presenting legal analysis…"
            )
            hasLatestError -> controller.transitionTo(
                AiJudgeAnimationState.ERROR,
                "Connection issue — check network or retry"
            )
            celebrationPulse -> controller.transitionTo(
                AiJudgeAnimationState.SUCCESS,
                "Completed successfully"
            )
            responseReadyPulse -> controller.transitionTo(
                AiJudgeAnimationState.RESPONDING,
                "Response ready"
            )
            isTyping -> controller.transitionTo(
                AiJudgeAnimationState.LISTENING,
                "Ready when you send…"
            )
            !hasCompletedGreeting -> controller.transitionTo(AiJudgeAnimationState.GREETING)
            else -> controller.transitionTo(AiJudgeAnimationState.IDLE)
        }
    }

    return controller
}

internal data class AiJudgeHeroLayout(
    val shouldDrawBackdrop: Boolean,
    val shouldDrawDetailedScene: Boolean,
    val judgeCenterX: Float,
    val judgeHeadY: Float,
    val judgeScale: Float,
    val auraRadius: Float,
    val pedimentPeakY: Float,
    val colTopY: Float,
    val baseY: Float
)

/**
 * Pure geometry solver for [AiJudgeCommandCenterHero] that stays strictly bounded and valid
 * even when the Android soft keyboard (IME) collapses viewport height to a tiny strip or 0 px.
 */
internal fun computeAiJudgeHeroLayout(
    widthPx: Float,
    heightPx: Float,
    isHeroFullMode: Boolean,
    pulseFactor: Float = 1f
): AiJudgeHeroLayout {
    if (!widthPx.isFinite() || !heightPx.isFinite() || widthPx <= 2f || heightPx <= 2f) {
        return AiJudgeHeroLayout(
            shouldDrawBackdrop = false,
            shouldDrawDetailedScene = false,
            judgeCenterX = 0f,
            judgeHeadY = 0f,
            judgeScale = 0.25f,
            auraRadius = 1f,
            pedimentPeakY = 0f,
            colTopY = 2f,
            baseY = 14f
        )
    }

    val safePulse = if (pulseFactor.isFinite()) pulseFactor.coerceIn(0.5f, 1.2f) else 1f
    val judgeCenterX = if (isHeroFullMode) widthPx * 0.72f else widthPx * 0.78f
    val judgeHeadY = if (isHeroFullMode) heightPx * 0.37f else heightPx * 0.34f
    val judgeScale = if (isHeroFullMode) {
        (minOf(widthPx * 0.56f, heightPx * 0.68f) / 280f).coerceIn(0.24f, 1.38f)
    } else {
        (minOf(widthPx * 0.42f, heightPx * 0.48f) / 280f).coerceIn(0.20f, 0.92f)
    }
    val auraRadius = (minOf(widthPx * 0.48f, heightPx * 0.72f) * safePulse).coerceAtLeast(1f)
    val pedimentPeakY = heightPx * 0.25f
    val colTopY = (heightPx * 0.44f).coerceAtLeast(pedimentPeakY + 2f)
    val baseY = (heightPx * 0.78f).coerceAtLeast(colTopY + 12f)
    val shouldDrawDetailed = widthPx >= 120f && heightPx >= 120f

    return AiJudgeHeroLayout(
        shouldDrawBackdrop = true,
        shouldDrawDetailedScene = shouldDrawDetailed,
        judgeCenterX = judgeCenterX,
        judgeHeadY = judgeHeadY,
        judgeScale = judgeScale,
        auraRadius = auraRadius,
        pedimentPeakY = pedimentPeakY,
        colTopY = colTopY,
        baseY = baseY
    )
}

/**
 * Full-bleed atmospheric Animated Command Center Hero Canvas matching the reference design:
 * - Deep navy to electric-blue glowing gradient (zero rectangular borders or boxes)
 * - Left: Classical glowing courthouse columns & pulsing lights
 * - Right: Rigged, multi-layered 60 FPS interactive AI Judge mascot (independent breathing torso,
 *   tilting head, blinking/tracking glowing cyan eyes, expressive smile, swinging golden scales of justice,
 *   cradled LAW book, concentric rotating cyan HUD rings, particles & neon bottom waves)
 * - Automatically pauses when backgrounded via Lifecycle and respects Android reduced-motion settings.
 */
@Composable
fun AiJudgeCommandCenterHero(
    controller: AiJudgeStateController,
    animationsEnabled: Boolean = true,
    isHeroFullMode: Boolean = true,
    suppressDetailedScene: Boolean = false,
    onTapJudge: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppForeground by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isAppForeground = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isAppForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val systemReducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val shouldAnimate = animationsEnabled && !systemReducedMotion && isAppForeground
    val state = controller.currentState

    // Smooth entry alpha
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val heroAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = if (shouldAnimate) 650 else 0, easing = FastOutSlowInEasing),
        label = "ai_judge_entry_alpha"
    )

    // Smooth state-driven blend parameters (eliminates sudden jumps between states)
    val eyeTargetX by animateFloatAsState(
        targetValue = when (state) {
            AiJudgeAnimationState.LISTENING -> -0.35f
            AiJudgeAnimationState.SEARCHING -> -0.45f
            AiJudgeAnimationState.THINKING -> 0.25f
            else -> 0f
        },
        animationSpec = tween(380, easing = FastOutSlowInEasing),
        label = "judge_eye_x"
    )
    val eyeTargetY by animateFloatAsState(
        targetValue = when (state) {
            AiJudgeAnimationState.LISTENING -> 0.48f
            AiJudgeAnimationState.THINKING -> -0.22f
            AiJudgeAnimationState.ERROR -> 0.15f
            else -> 0f
        },
        animationSpec = tween(380, easing = FastOutSlowInEasing),
        label = "judge_eye_y"
    )
    val headTargetTilt by animateFloatAsState(
        targetValue = when (state) {
            AiJudgeAnimationState.GREETING -> -5.5f
            AiJudgeAnimationState.LISTENING -> -6.5f
            AiJudgeAnimationState.SEARCHING -> -8.0f
            AiJudgeAnimationState.THINKING -> 7.5f
            AiJudgeAnimationState.RESPONDING -> -3.0f
            AiJudgeAnimationState.SUCCESS -> -4.5f
            AiJudgeAnimationState.ERROR -> 5.0f
            AiJudgeAnimationState.IDLE -> 0f
        },
        animationSpec = tween(460, easing = FastOutSlowInEasing),
        label = "judge_head_tilt"
    )
    val glowIntensity by animateFloatAsState(
        targetValue = when (state) {
            AiJudgeAnimationState.GREETING -> 0.92f
            AiJudgeAnimationState.THINKING -> 1.0f
            AiJudgeAnimationState.SEARCHING -> 1.0f
            AiJudgeAnimationState.RESPONDING -> 0.96f
            AiJudgeAnimationState.SUCCESS -> 1.0f
            AiJudgeAnimationState.LISTENING -> 0.88f
            AiJudgeAnimationState.ERROR -> 0.65f
            AiJudgeAnimationState.IDLE -> 0.72f
        },
        animationSpec = tween(420),
        label = "judge_glow_intensity"
    )
    val eyeAccentColor by animateColorAsState(
        targetValue = when (state) {
            AiJudgeAnimationState.SUCCESS -> Color(0xFF4BFFB8)
            AiJudgeAnimationState.ERROR -> Color(0xFFFFC978)
            AiJudgeAnimationState.SEARCHING -> Color(0xFF5CF2FF)
            AiJudgeAnimationState.THINKING -> Color(0xFF33E8FF)
            else -> Color(0xFF19DCFF)
        },
        animationSpec = tween(400),
        label = "judge_eye_color"
    )
    val handRaiseFactor by animateFloatAsState(
        targetValue = when (state) {
            AiJudgeAnimationState.GREETING -> 0.85f
            AiJudgeAnimationState.SUCCESS -> 1.0f
            AiJudgeAnimationState.RESPONDING -> 0.55f
            AiJudgeAnimationState.THINKING -> 0.25f
            else -> 0f
        },
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "judge_hand_raise"
    )

    // Single lightweight 60 FPS phase clock (pauses automatically when backgrounded or reduced-motion)
    var clockSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(shouldAnimate) {
        if (!shouldAnimate) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos).coerceIn(0L, 50_000_000L)) / 1_000_000_000f
            lastNanos = now
            clockSec += dt
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .alpha(heroAlpha)
            .clickable(enabled = isHeroFullMode, onClick = onTapJudge)
            .testTag("ai_judge_hero_scene")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
        ) {
            val w = size.width
            val h = size.height
            val t = clockSec
            val layout = computeAiJudgeHeroLayout(
                widthPx = w,
                heightPx = h,
                isHeroFullMode = isHeroFullMode,
                pulseFactor = 0.94f + 0.06f * sin(t * 1.9f)
            )
            if (!layout.shouldDrawBackdrop) return@Canvas

            // 1. Deep Navy -> Electric Blue Atmospheric Backdrop (seamless edge-to-edge)
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFF041438),
                    0.35f to Color(0xFF072B75),
                    0.74f to Color(0xFF0C58C9),
                    1.0f to Color(0xFF0A85EE)
                )
            )

            if (suppressDetailedScene || !layout.shouldDrawDetailedScene) {
                // Keep IME-collapsed viewport clean without overflowing or clipped mascot geometry
                return@Canvas
            }

            // Diagonal futuristic volumetric light beams
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF28D8FF).copy(alpha = 0.22f), Color(0xFF28D8FF).copy(alpha = 0f)),
                    start = Offset(0f, h * 0.02f),
                    end = Offset(w * 0.62f, h * 0.64f)
                ),
                start = Offset(-w * 0.08f, h * 0.02f),
                end = Offset(w * 0.64f, h * 0.65f),
                strokeWidth = (w * 0.14f).coerceAtLeast(1f)
            )

            val judgeCenterX = layout.judgeCenterX
            val judgeHeadY = layout.judgeHeadY
            val judgeScale = layout.judgeScale
            val sceneDimAlpha = if (isHeroFullMode) 1f else 0.22f

            // Radial cyan aura glow behind the Judge
            val auraRadius = layout.auraRadius
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        eyeAccentColor.copy(alpha = 0.34f * glowIntensity * sceneDimAlpha),
                        ElectricBlue.copy(alpha = 0.16f * sceneDimAlpha),
                        ElectricBlue.copy(alpha = 0f)
                    ),
                    center = Offset(judgeCenterX, judgeHeadY + 18f * judgeScale),
                    radius = auraRadius
                ),
                radius = auraRadius,
                center = Offset(judgeCenterX, judgeHeadY + 18f * judgeScale)
            )

            // 2. Left-Side Classical Courthouse Architecture with subtle pulsing lights
            drawHeroCourthouseArchitecture(
                w = w,
                h = h,
                timeSec = t,
                alphaScale = if (isHeroFullMode) 0.92f else 0.26f
            )

            // 3. Rotating Concentric Cyan HUD Rings & State Energy FX behind the Judge's head
            drawJudgeOrbitalHudRings(
                center = Offset(judgeCenterX, judgeHeadY),
                baseRadius = (92f * judgeScale).coerceAtLeast(8f),
                timeSec = t,
                state = state,
                isVoiceListening = controller.isVoiceListening,
                accentColor = eyeAccentColor,
                alphaScale = sceneDimAlpha
            )

            // 4. Floating Subtle Cyan Particles (+ Search/Legal glyphs during SEARCHING)
            drawAtmosphericParticles(
                w = w,
                h = h,
                judgeCenter = Offset(judgeCenterX, judgeHeadY),
                timeSec = t,
                state = state,
                accentColor = eyeAccentColor,
                alphaScale = sceneDimAlpha
            )

            // 5. Layered Articulated AI Judge Mascot (integrated smoothly into background)
            drawLayeredAiJudgeMascot(
                anchorX = judgeCenterX,
                headCenterY = judgeHeadY,
                scale = judgeScale,
                timeSec = t,
                state = state,
                eyeOffsetX = eyeTargetX,
                eyeOffsetY = eyeTargetY,
                headTiltDeg = headTargetTilt,
                handRaise = handRaiseFactor,
                eyeColor = eyeAccentColor,
                glowIntensity = glowIntensity,
                alphaScale = sceneDimAlpha
            )

            // 6. Smooth Sweeping Neon Blue & Cyan Waves near bottom of Hero
            drawHeroNeonBottomWaves(
                w = w,
                h = h,
                timeSec = t,
                alphaScale = if (isHeroFullMode) 1f else 0.45f
            )
        }

        // Context-aware sleek frosted greeting / status pill (positioned cleanly on upper-left, never overlapping Judge or controls)
        if (isHeroFullMode) {
            val showPill = state != AiJudgeAnimationState.IDLE
            AnimatedVisibility(
                visible = showPill,
                enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { -it / 3 },
                exit = fadeOut(tween(260)) + slideOutVertically(tween(260)) { -it / 3 },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 14.dp, top = 12.dp, end = 120.dp)
            ) {
                AiJudgeStatusChip(
                    state = state,
                    statusText = controller.effectiveStatusText,
                    accentColor = eyeAccentColor
                )
            }
        }
    }
}

/**
 * Compact interactive AI Judge Companion strip shown cleanly at the top of active chats
 * so the Judge remains alive, expressive, and event-driven even during long conversations.
 */
@Composable
fun CompactAiJudgeCompanionBar(
    controller: AiJudgeStateController,
    animationsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val state = controller.currentState
    val accent by animateColorAsState(
        targetValue = when (state) {
            AiJudgeAnimationState.SUCCESS -> Color(0xFF3EF2A8)
            AiJudgeAnimationState.ERROR -> Color(0xFFFFC978)
            AiJudgeAnimationState.SEARCHING -> Color(0xFF5CF2FF)
            else -> CyanHighlight
        },
        animationSpec = tween(350),
        label = "compact_judge_accent"
    )

    var t by remember { mutableFloatStateOf(0f) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var isForeground by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, ev ->
            if (ev == Lifecycle.Event.ON_RESUME) isForeground = true
            else if (ev == Lifecycle.Event.ON_PAUSE) isForeground = false
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(animationsEnabled, isForeground) {
        if (!animationsEnabled || !isForeground) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            t += ((now - last).coerceIn(0L, 50_000_000L)) / 1_000_000_000f
            last = now
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xCC061C4D),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("compact_ai_judge_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Mini animated Judge head portrait
            Canvas(
                modifier = Modifier
                    .size(34.dp)
                    .clipToBounds()
            ) {
                if (size.minDimension <= 2f) return@Canvas
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = (size.minDimension * 0.44f).coerceAtLeast(1f)
                val glowR = (r * 1.35f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.35f), accent.copy(alpha = 0f)),
                        center = Offset(cx, cy),
                        radius = glowR
                    ),
                    radius = glowR,
                    center = Offset(cx, cy)
                )
                drawRoundRect(
                    color = Color(0xFFEAF6FF),
                    topLeft = Offset(cx - r, cy - r * 0.82f),
                    size = Size(r * 2f, r * 1.64f),
                    cornerRadius = CornerRadius(r * 0.65f, r * 0.65f)
                )
                drawRoundRect(
                    color = Color(0xFF061635),
                    topLeft = Offset(cx - r * 0.78f, cy - r * 0.56f),
                    size = Size(r * 1.56f, r * 1.12f),
                    cornerRadius = CornerRadius(r * 0.44f, r * 0.44f)
                )
                val blink = if ((t % 3.9f) > 3.76f) 0.15f else 1f
                val eyeRadius = r * 0.16f
                val exShift = if (state == AiJudgeAnimationState.THINKING) sin(t * 3.2f) * r * 0.12f else 0f
                drawOval(
                    color = accent,
                    topLeft = Offset(cx - r * 0.36f - eyeRadius + exShift, cy - eyeRadius * blink),
                    size = Size(eyeRadius * 2f, eyeRadius * 2f * blink)
                )
                drawOval(
                    color = accent,
                    topLeft = Offset(cx + r * 0.36f - eyeRadius + exShift, cy - eyeRadius * blink),
                    size = Size(eyeRadius * 2f, eyeRadius * 2f * blink)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI Judge • ${state.name.lowercase().replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent
                )
                Text(
                    text = controller.effectiveStatusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // State pulse bar (no spinning loader!)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until 3) {
                    val activePulse = if (state == AiJudgeAnimationState.THINKING || state == AiJudgeAnimationState.LISTENING || state == AiJudgeAnimationState.SEARCHING) {
                        (0.4f + 0.6f * abs(sin(t * 4.5f + i * 0.9f))).coerceIn(0.35f, 1f)
                    } else 0.45f
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height((6 + 10 * activePulse).dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = activePulse))
                    )
                }
            }
        }
    }
}

@Composable
private fun AiJudgeStatusChip(
    state: AiJudgeAnimationState,
    statusText: String,
    accentColor: Color
) {
    val icon = when (state) {
        AiJudgeAnimationState.LISTENING -> Icons.Filled.GraphicEq
        AiJudgeAnimationState.SEARCHING -> Icons.Filled.Search
        AiJudgeAnimationState.SUCCESS -> Icons.Filled.CheckCircle
        AiJudgeAnimationState.ERROR -> Icons.Filled.WifiOff
        else -> Icons.Filled.AutoAwesome
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xB8051946),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.68f)),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = PureWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// PROCEDURAL LAYERED VECTOR RENDERERS (60 FPS HARDWARE-ACCELERATED CANVAS)
// ═══════════════════════════════════════════════════════════════════════════════

private fun DrawScope.drawHeroCourthouseArchitecture(
    w: Float,
    h: Float,
    timeSec: Float,
    alphaScale: Float
) {
    val pulse = 0.85f + 0.15f * sin(timeSec * 1.4f)
    val leftX = -w * 0.04f
    val buildingW = (w * 0.62f).coerceAtLeast(16f)
    val pedimentPeakY = h * 0.25f
    val colTopY = (h * 0.44f).coerceAtLeast(pedimentPeakY + 2f)
    val baseY = (h * 0.78f).coerceAtLeast(colTopY + 12f)

    val marbleLight = Color(0xFFBBE7FF).copy(alpha = 0.44f * alphaScale)
    val marbleMid = Color(0xFF4CA8FF).copy(alpha = 0.34f * alphaScale)
    val marbleDark = Color(0xFF0A327A).copy(alpha = 0.48f * alphaScale)
    val windowGlow = Color(0xFF56E4FF).copy(alpha = 0.38f * pulse * alphaScale)

    // Pediment triangular roof (classical Supreme / District Court facade)
    val pediment = Path().apply {
        moveTo(leftX + buildingW * 0.02f, colTopY)
        lineTo(leftX + buildingW * 0.42f, pedimentPeakY)
        lineTo(leftX + buildingW * 0.88f, colTopY)
        close()
    }
    drawPath(
        path = pediment,
        brush = Brush.verticalGradient(
            colors = listOf(marbleLight, marbleMid),
            startY = pedimentPeakY,
            endY = colTopY.coerceAtLeast(pedimentPeakY + 1f)
        )
    )
    drawPath(
        path = pediment,
        color = Color(0xFF9DE2FF).copy(alpha = 0.45f * alphaScale),
        style = Stroke(width = 2.2f)
    )

    // Inner recessed pediment triangle
    val innerPediment = Path().apply {
        moveTo(leftX + buildingW * 0.12f, colTopY - 6f)
        lineTo(leftX + buildingW * 0.42f, pedimentPeakY + 18f)
        lineTo(leftX + buildingW * 0.76f, colTopY - 6f)
        close()
    }
    drawPath(path = innerPediment, color = marbleDark)

    // Entablature frieze beam
    drawRect(
        brush = Brush.horizontalGradient(listOf(marbleLight, marbleMid)),
        topLeft = Offset(leftX, colTopY),
        size = Size(buildingW * 0.90f, h * 0.045f)
    )

    // Recessed facade wall & pulsing lit court windows behind columns
    val facadeTop = colTopY + h * 0.045f
    val facadeH = (baseY - facadeTop).coerceAtLeast(10f)
    drawRect(
        color = marbleDark,
        topLeft = Offset(leftX, facadeTop),
        size = Size(buildingW * 0.88f, facadeH)
    )

    val cols = 6
    val colSpan = (buildingW * 0.80f) / cols
    for (i in 0 until cols) {
        val cx = leftX + buildingW * 0.06f + i * colSpan
        // Soft pulsing window glow between pillars
        if (i < cols - 1) {
            val winGlow = windowGlow.copy(alpha = (0.22f + 0.16f * sin(timeSec * 1.7f + i * 0.8f)) * alphaScale)
            drawRoundRect(
                color = winGlow,
                topLeft = Offset(cx + colSpan * 0.38f, facadeTop + facadeH * 0.22f),
                size = Size(colSpan * 0.42f, facadeH * 0.48f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
        // Classical fluted column shaft
        val colW = colSpan * 0.30f
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(marbleLight, marbleMid, marbleDark),
                startX = cx,
                endX = cx + colW
            ),
            topLeft = Offset(cx, facadeTop),
            size = Size(colW, facadeH)
        )
        // Column capital & base plinth
        drawRoundRect(
            color = marbleLight,
            topLeft = Offset(cx - colW * 0.18f, facadeTop),
            size = Size(colW * 1.36f, 9f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawRoundRect(
            color = marbleLight,
            topLeft = Offset(cx - colW * 0.18f, baseY - 10f),
            size = Size(colW * 1.36f, 10f),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }

    // Grand Courthouse Steps
    for (step in 0 until 4) {
        val stepY = baseY + step * (h * 0.022f)
        val stepW = buildingW * (0.90f + step * 0.04f)
        drawRect(
            color = marbleLight.copy(alpha = (0.34f - step * 0.05f) * alphaScale),
            topLeft = Offset(leftX, stepY),
            size = Size(stepW, h * 0.019f)
        )
    }
}

private fun DrawScope.drawJudgeOrbitalHudRings(
    center: Offset,
    baseRadius: Float,
    timeSec: Float,
    state: AiJudgeAnimationState,
    isVoiceListening: Boolean,
    accentColor: Color,
    alphaScale: Float
) {
    val speedMult = when (state) {
        AiJudgeAnimationState.THINKING -> 2.6f
        AiJudgeAnimationState.SEARCHING -> 3.0f
        AiJudgeAnimationState.LISTENING -> 1.8f
        AiJudgeAnimationState.GREETING, AiJudgeAnimationState.SUCCESS -> 1.9f
        else -> 0.7f
    }

    // Outer segmented glowing cyan HUD ring
    rotate(degrees = (timeSec * 14f * speedMult) % 360f, pivot = center) {
        drawCircle(
            color = accentColor.copy(alpha = 0.24f * alphaScale),
            radius = baseRadius * 1.32f,
            center = center,
            style = Stroke(
                width = 3.2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 18f, 10f, 14f))
            )
        )
        drawArc(
            color = accentColor.copy(alpha = 0.56f * alphaScale),
            startAngle = -35f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(center.x - baseRadius * 1.18f, center.y - baseRadius * 1.18f),
            size = Size(baseRadius * 2.36f, baseRadius * 2.36f),
            style = Stroke(width = 4.5f, cap = StrokeCap.Round)
        )
        drawArc(
            color = accentColor.copy(alpha = 0.42f * alphaScale),
            startAngle = 145f,
            sweepAngle = 62f,
            useCenter = false,
            topLeft = Offset(center.x - baseRadius * 1.18f, center.y - baseRadius * 1.18f),
            size = Size(baseRadius * 2.36f, baseRadius * 2.36f),
            style = Stroke(width = 4.5f, cap = StrokeCap.Round)
        )
    }

    // Counter-rotating inner tech ring
    rotate(degrees = -(timeSec * 20f * speedMult) % 360f, pivot = center) {
        drawCircle(
            color = Color(0xFF6CEBFF).copy(alpha = 0.30f * alphaScale),
            radius = baseRadius * 0.96f,
            center = center,
            style = Stroke(
                width = 2.2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))
            )
        )
    }

    // State E (THINKING): Neural-network glowing pulses traveling along orbital ring
    if (state == AiJudgeAnimationState.THINKING) {
        for (i in 0 until 6) {
            val angle = (timeSec * 2.1f + i * (PI.toFloat() * 2f / 6f))
            val px = center.x + cos(angle) * baseRadius * 1.12f
            val py = center.y + sin(angle) * baseRadius * 1.12f
            drawCircle(
                color = accentColor.copy(alpha = 0.85f * alphaScale),
                radius = 4.6f,
                center = Offset(px, py)
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.25f * alphaScale),
                radius = 11f,
                center = Offset(px, py)
            )
        }
    }

    // State C (SEARCHING): Scanning radar sweep arc
    if (state == AiJudgeAnimationState.SEARCHING) {
        val sweepStart = (timeSec * 150f) % 360f
        drawArc(
            brush = Brush.sweepGradient(
                0f to accentColor.copy(alpha = 0f),
                0.75f to accentColor.copy(alpha = 0.08f * alphaScale),
                1f to accentColor.copy(alpha = 0.58f * alphaScale),
                center = center
            ),
            startAngle = sweepStart,
            sweepAngle = 78f,
            useCenter = true,
            topLeft = Offset(center.x - baseRadius * 1.25f, center.y - baseRadius * 1.25f),
            size = Size(baseRadius * 2.50f, baseRadius * 2.50f)
        )
    }

    // State G (VOICE LISTENING): Expanding concentric sound waves around head
    if (isVoiceListening || state == AiJudgeAnimationState.LISTENING) {
        for (wave in 0 until 3) {
            val progress = ((timeSec * 0.9f + wave * 0.33f) % 1f)
            val rad = baseRadius * (0.85f + progress * 0.78f)
            drawCircle(
                color = accentColor.copy(alpha = (1f - progress) * 0.50f * alphaScale),
                radius = rad,
                center = center,
                style = Stroke(width = if (isVoiceListening) 3.4f else 2.0f)
            )
        }
    }

    // State F / I (RESPONDING / SUCCESS): Expanding soft cyan / emerald celebration wave
    if (state == AiJudgeAnimationState.RESPONDING || state == AiJudgeAnimationState.SUCCESS) {
        val p = (timeSec * 0.75f) % 1f
        drawCircle(
            color = accentColor.copy(alpha = (1f - p) * 0.45f * alphaScale),
            radius = baseRadius * (0.9f + p * 0.85f),
            center = center,
            style = Stroke(width = 3.6f)
        )
    }
}

private fun DrawScope.drawAtmosphericParticles(
    w: Float,
    h: Float,
    judgeCenter: Offset,
    timeSec: Float,
    state: AiJudgeAnimationState,
    accentColor: Color,
    alphaScale: Float
) {
    val count = if (state == AiJudgeAnimationState.THINKING || state == AiJudgeAnimationState.SEARCHING) 18 else 12
    for (i in 0 until count) {
        val seed = (i + 1) * 1.37f
        val xFrac = ((sin(seed * 4.1f) * 0.5f + 0.5f) * 0.92f + 0.04f)
        val yProgress = ((timeSec * (0.045f + (i % 4) * 0.012f) + seed * 0.23f) % 1f)
        val px = w * xFrac + sin(timeSec * 1.2f + seed) * 12f
        val py = h * (0.88f - yProgress * 0.78f)
        val twinkle = (0.35f + 0.65f * abs(sin(timeSec * 2.1f + seed * 2f))) * alphaScale
        val rad = (2.2f + (i % 3) * 1.3f)
        drawCircle(
            color = accentColor.copy(alpha = 0.55f * twinkle),
            radius = rad,
            center = Offset(px, py)
        )
    }

    // State C (SEARCHING): Floating translucent legal-document page glyphs near Judge
    if (state == AiJudgeAnimationState.SEARCHING) {
        for (doc in 0 until 3) {
            val phase = (timeSec * 0.55f + doc * 0.33f) % 1f
            val dx = judgeCenter.x - 110f + doc * 34f + sin(timeSec * 2.2f + doc) * 10f
            val dy = judgeCenter.y + 40f - phase * 110f
            val docAlpha = (1f - abs(phase - 0.5f) * 2f).coerceIn(0f, 1f) * 0.65f * alphaScale
            drawRoundRect(
                color = Color(0xFF9DF0FF).copy(alpha = docAlpha),
                topLeft = Offset(dx, dy),
                size = Size(16f, 20f),
                cornerRadius = CornerRadius(3f, 3f),
                style = Stroke(width = 1.6f)
            )
            drawLine(
                color = Color(0xFF9DF0FF).copy(alpha = docAlpha),
                start = Offset(dx + 3f, dy + 7f),
                end = Offset(dx + 13f, dy + 7f),
                strokeWidth = 1.3f
            )
            drawLine(
                color = Color(0xFF9DF0FF).copy(alpha = docAlpha),
                start = Offset(dx + 3f, dy + 12f),
                end = Offset(dx + 11f, dy + 12f),
                strokeWidth = 1.3f
            )
        }
    }
}

private fun DrawScope.drawLayeredAiJudgeMascot(
    anchorX: Float,
    headCenterY: Float,
    scale: Float,
    timeSec: Float,
    state: AiJudgeAnimationState,
    eyeOffsetX: Float,
    eyeOffsetY: Float,
    headTiltDeg: Float,
    handRaise: Float,
    eyeColor: Color,
    glowIntensity: Float,
    alphaScale: Float
) {
    // Organic breathing & subtle idle sway
    val breathY = sin(timeSec * 2.0f) * 4.5f * scale
    val headIdleSway = sin(timeSec * 1.15f) * 2.4f
    val totalHeadTilt = headTiltDeg + headIdleSway
    val scalesSwingDeg = sin(timeSec * 2.35f) * (if (state == AiJudgeAnimationState.SUCCESS) 8.5f else 4.2f)
    val armFloatY = sin(timeSec * 2.0f + 0.6f) * 3.5f * scale - handRaise * 14f * scale

    // Periodic natural blink (0.14s blink every ~3.9 seconds)
    val blinkCycle = timeSec % 3.9f
    val blinkOpenness = when {
        blinkCycle > 3.74f && blinkCycle < 3.81f -> ((3.81f - blinkCycle) / 0.07f).coerceIn(0.08f, 1f)
        blinkCycle >= 3.81f && blinkCycle < 3.89f -> ((blinkCycle - 3.81f) / 0.08f).coerceIn(0.08f, 1f)
        else -> 1f
    }

    val robeTopY = headCenterY + 56f * scale + breathY
    val robeBottomY = robeTopY + 185f * scale

    // --- LAYER 1: JUDICIAL ROBE TORSO & SHOULDERS ---
    val robePath = Path().apply {
        moveTo(anchorX - 36f * scale, robeTopY)
        cubicTo(
            anchorX - 88f * scale, robeTopY + 10f * scale,
            anchorX - 102f * scale, robeTopY + 86f * scale,
            anchorX - 96f * scale, robeBottomY
        )
        lineTo(anchorX + 98f * scale, robeBottomY)
        cubicTo(
            anchorX + 104f * scale, robeTopY + 86f * scale,
            anchorX + 90f * scale, robeTopY + 10f * scale,
            anchorX + 36f * scale, robeTopY
        )
        close()
    }
    drawPath(
        path = robePath,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF14213B).copy(alpha = 0.98f * alphaScale),
                Color(0xFF0A142B).copy(alpha = 0.98f * alphaScale),
                Color(0xFF071330).copy(alpha = 0.82f * alphaScale)
            ),
            startY = robeTopY,
            endY = robeBottomY
        )
    )
    // Rim cyan lighting on Judge robe shoulders (matching reference glow)
    drawPath(
        path = robePath,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF56D8FF).copy(alpha = 0.55f * alphaScale),
                Color(0xFF1E7BFF).copy(alpha = 0.18f * alphaScale)
            ),
            startY = robeTopY,
            endY = robeBottomY
        ),
        style = Stroke(width = 2.4f * scale)
    )

    // Subtle vertical judicial gown pleats
    for (pleat in listOf(-40f, -16f, 16f, 40f)) {
        drawLine(
            color = Color(0xFF284172).copy(alpha = 0.42f * alphaScale),
            start = Offset(anchorX + pleat * scale, robeTopY + 26f * scale),
            end = Offset(anchorX + (pleat * 1.18f) * scale, robeBottomY - 12f * scale),
            strokeWidth = 2.6f * scale,
            cap = StrokeCap.Round
        )
    }

    // White Advocate / Judge Collar Bands (Jabot)
    val leftBand = Path().apply {
        moveTo(anchorX - 18f * scale, robeTopY + 2f * scale)
        lineTo(anchorX - 2f * scale, robeTopY + 2f * scale)
        lineTo(anchorX - 5f * scale, robeTopY + 50f * scale)
        lineTo(anchorX - 24f * scale, robeTopY + 46f * scale)
        close()
    }
    val rightBand = Path().apply {
        moveTo(anchorX + 2f * scale, robeTopY + 2f * scale)
        lineTo(anchorX + 18f * scale, robeTopY + 2f * scale)
        lineTo(anchorX + 24f * scale, robeTopY + 46f * scale)
        lineTo(anchorX + 5f * scale, robeTopY + 50f * scale)
        close()
    }
    drawPath(leftBand, color = Color(0xFFEAF5FF).copy(alpha = 0.96f * alphaScale))
    drawPath(rightBand, color = Color(0xFFD5E9FF).copy(alpha = 0.96f * alphaScale))

    // --- LAYER 2: RIGHT ARTICULATED HAND HOLDING GOLDEN SCALES OF JUSTICE ---
    val scalesHandCenter = Offset(anchorX - 88f * scale, robeTopY + 76f * scale + armFloatY)
    // Golden Scales of Justice (with swinging beam & pans!)
    drawGoldenScalesOfJustice(
        gripCenter = scalesHandCenter,
        scale = scale,
        swingDeg = scalesSwingDeg,
        isCelebrating = state == AiJudgeAnimationState.SUCCESS || state == AiJudgeAnimationState.GREETING,
        alphaScale = alphaScale
    )
    // Glossy white robotic right hand gripping the scales pillar
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFF5FAFF).copy(alpha = alphaScale), Color(0xFFB5D2F2).copy(alpha = alphaScale))
        ),
        topLeft = Offset(scalesHandCenter.x - 14f * scale, scalesHandCenter.y - 11f * scale),
        size = Size(28f * scale, 22f * scale),
        cornerRadius = CornerRadius(10f * scale, 10f * scale)
    )
    // Knuckle lines
    for (k in -1..1) {
        drawLine(
            color = Color(0xFF5D80B0).copy(alpha = 0.55f * alphaScale),
            start = Offset(scalesHandCenter.x - 8f * scale, scalesHandCenter.y + k * 5f * scale),
            end = Offset(scalesHandCenter.x + 8f * scale, scalesHandCenter.y + k * 5f * scale),
            strokeWidth = 1.4f * scale
        )
    }

    // --- LAYER 3: LEFT ARTICULATED HAND CRADLING LEATHER "LAW" BOOK ---
    val bookCenter = Offset(anchorX + 52f * scale, robeTopY + 86f * scale + breathY * 0.6f)
    withTransform({
        rotate(degrees = -12f + sin(timeSec * 1.4f) * 1.2f, pivot = bookCenter)
    }) {
        val bw = 58f * scale
        val bh = 74f * scale
        val bLeft = bookCenter.x - bw / 2f
        val bTop = bookCenter.y - bh / 2f
        // Leather cover
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(Color(0xFF422820).copy(alpha = alphaScale), Color(0xFF21130F).copy(alpha = alphaScale)),
                start = Offset(bLeft, bTop),
                end = Offset(bLeft + bw, bTop + bh)
            ),
            topLeft = Offset(bLeft, bTop),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(6f * scale, 6f * scale)
        )
        // Gold embossed frame border
        drawRoundRect(
            color = Color(0xFFE7B85C).copy(alpha = 0.85f * alphaScale),
            topLeft = Offset(bLeft + 5f * scale, bTop + 5f * scale),
            size = Size(bw - 10f * scale, bh - 10f * scale),
            cornerRadius = CornerRadius(3f * scale, 3f * scale),
            style = Stroke(width = 1.5f * scale)
        )
        // Embossed vector "L A W" gold emblem bars on book cover
        val emblemY = bTop + bh * 0.34f
        val gold = Color(0xFFFFD476).copy(alpha = 0.95f * alphaScale)
        val strokeW = 2.4f * scale
        // L
        val lx = bLeft + 12f * scale
        drawLine(gold, Offset(lx, emblemY), Offset(lx, emblemY + 13f * scale), strokeW, StrokeCap.Round)
        drawLine(gold, Offset(lx, emblemY + 13f * scale), Offset(lx + 8f * scale, emblemY + 13f * scale), strokeW, StrokeCap.Round)
        // A
        val ax = bLeft + 25f * scale
        drawLine(gold, Offset(ax, emblemY + 13f * scale), Offset(ax + 4.5f * scale, emblemY), strokeW, StrokeCap.Round)
        drawLine(gold, Offset(ax + 4.5f * scale, emblemY), Offset(ax + 9f * scale, emblemY + 13f * scale), strokeW, StrokeCap.Round)
        drawLine(gold, Offset(ax + 2f * scale, emblemY + 8.5f * scale), Offset(ax + 7f * scale, emblemY + 8.5f * scale), strokeW * 0.8f, StrokeCap.Round)
        // W
        val wx = bLeft + 38f * scale
        drawLine(gold, Offset(wx, emblemY), Offset(wx + 2.5f * scale, emblemY + 13f * scale), strokeW, StrokeCap.Round)
        drawLine(gold, Offset(wx + 2.5f * scale, emblemY + 13f * scale), Offset(wx + 5.5f * scale, emblemY + 5f * scale), strokeW, StrokeCap.Round)
        drawLine(gold, Offset(wx + 5.5f * scale, emblemY + 5f * scale), Offset(wx + 8.5f * scale, emblemY + 13f * scale), strokeW, StrokeCap.Round)
        drawLine(gold, Offset(wx + 8.5f * scale, emblemY + 13f * scale), Offset(wx + 11f * scale, emblemY), strokeW, StrokeCap.Round)
    }
    // Glossy white left robotic hand cradling the book
    val leftHandCenter = Offset(anchorX + 60f * scale, robeTopY + 104f * scale + breathY * 0.7f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFF5FAFF).copy(alpha = alphaScale), Color(0xFFB5D2F2).copy(alpha = alphaScale))
        ),
        topLeft = Offset(leftHandCenter.x - 16f * scale, leftHandCenter.y - 10f * scale),
        size = Size(32f * scale, 21f * scale),
        cornerRadius = CornerRadius(10f * scale, 10f * scale)
    )

    // --- LAYER 4: ARTICULATED ROBOT HEAD, VISOR, GLOWING EYES & EXPRESSIVE MOUTH ---
    val headCenter = Offset(anchorX, headCenterY + breathY * 0.85f)
    withTransform({
        rotate(degrees = totalHeadTilt, pivot = Offset(headCenter.x, headCenter.y + 42f * scale))
    }) {
        val hw = 112f * scale
        val hh = 90f * scale
        val hLeft = headCenter.x - hw / 2f
        val hTop = headCenter.y - hh / 2f

        // Glowing cyan top antenna / beacon dome
        val antennaGlowRadius = (22f * scale).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(eyeColor.copy(alpha = 0.75f * glowIntensity * alphaScale), eyeColor.copy(alpha = 0f)),
                center = Offset(headCenter.x, hTop - 7f * scale),
                radius = antennaGlowRadius
            ),
            radius = antennaGlowRadius,
            center = Offset(headCenter.x, hTop - 7f * scale)
        )
        drawOval(
            color = eyeColor.copy(alpha = 0.95f * alphaScale),
            topLeft = Offset(headCenter.x - 13f * scale, hTop - 10f * scale),
            size = Size(26f * scale, 14f * scale)
        )

        // Glowing cyan side ear-pods
        drawRoundRect(
            color = Color(0xFF0E4FA8).copy(alpha = alphaScale),
            topLeft = Offset(hLeft - 11f * scale, headCenter.y - 20f * scale),
            size = Size(14f * scale, 40f * scale),
            cornerRadius = CornerRadius(7f * scale, 7f * scale)
        )
        drawRoundRect(
            color = eyeColor.copy(alpha = 0.85f * alphaScale),
            topLeft = Offset(hLeft - 9f * scale, headCenter.y - 14f * scale),
            size = Size(6f * scale, 28f * scale),
            cornerRadius = CornerRadius(3f * scale, 3f * scale)
        )
        drawRoundRect(
            color = Color(0xFF0E4FA8).copy(alpha = alphaScale),
            topLeft = Offset(hLeft + hw - 3f * scale, headCenter.y - 20f * scale),
            size = Size(14f * scale, 40f * scale),
            cornerRadius = CornerRadius(7f * scale, 7f * scale)
        )
        drawRoundRect(
            color = eyeColor.copy(alpha = 0.85f * alphaScale),
            topLeft = Offset(hLeft + hw + 3f * scale, headCenter.y - 14f * scale),
            size = Size(6f * scale, 28f * scale),
            cornerRadius = CornerRadius(3f * scale, 3f * scale)
        )

        // Glossy white outer helmet shell
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF).copy(alpha = alphaScale),
                    Color(0xFFDCEEFF).copy(alpha = alphaScale),
                    Color(0xFF9AC2EC).copy(alpha = alphaScale)
                ),
                startY = hTop,
                endY = hTop + hh
            ),
            topLeft = Offset(hLeft, hTop),
            size = Size(hw, hh),
            cornerRadius = CornerRadius(38f * scale, 38f * scale)
        )
        // Specular helmet rim glow
        drawRoundRect(
            color = Color(0xFF8BEFFF).copy(alpha = 0.55f * alphaScale),
            topLeft = Offset(hLeft, hTop),
            size = Size(hw, hh),
            cornerRadius = CornerRadius(38f * scale, 38f * scale),
            style = Stroke(width = 2.2f * scale)
        )

        // Deep curved glass visor screen
        val vw = hw * 0.82f
        val vh = hh * 0.72f
        val vLeft = headCenter.x - vw / 2f
        val vTop = headCenter.y - vh / 2f + 2f * scale
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF040D24).copy(alpha = alphaScale),
                    Color(0xFF061B44).copy(alpha = alphaScale),
                    Color(0xFF031029).copy(alpha = alphaScale)
                ),
                startY = vTop,
                endY = vTop + vh
            ),
            topLeft = Offset(vLeft, vTop),
            size = Size(vw, vh),
            cornerRadius = CornerRadius(26f * scale, 26f * scale)
        )

        // Subtle glass visor highlight reflection
        drawArc(
            color = PureWhite.copy(alpha = 0.14f * alphaScale),
            startAngle = 200f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(vLeft + 6f * scale, vTop + 4f * scale),
            size = Size(vw - 12f * scale, vh * 0.55f),
            style = Stroke(width = 3.2f * scale, cap = StrokeCap.Round)
        )

        // Dynamic Gaze Tracking + Animated Eyes & Mouth
        val thinkingScanX = if (state == AiJudgeAnimationState.THINKING) sin(timeSec * 2.8f) * 7f * scale else 0f
        val gazeX = eyeOffsetX * 10f * scale + thinkingScanX
        val gazeY = eyeOffsetY * 6f * scale
        val leftEyeCenter = Offset(headCenter.x - 21f * scale + gazeX, headCenter.y - 4f * scale + gazeY)
        val rightEyeCenter = Offset(headCenter.x + 21f * scale + gazeX, headCenter.y - 4f * scale + gazeY)

        // Eye bloom glow behind eyes
        val eyeBloomRadius = (20f * scale).coerceAtLeast(1f)
        for (ec in listOf(leftEyeCenter, rightEyeCenter)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(eyeColor.copy(alpha = 0.42f * glowIntensity * alphaScale), eyeColor.copy(alpha = 0f)),
                    center = ec,
                    radius = eyeBloomRadius
                ),
                radius = eyeBloomRadius,
                center = ec
            )
        }

        val useHappyArcs = state == AiJudgeAnimationState.IDLE ||
            state == AiJudgeAnimationState.GREETING ||
            state == AiJudgeAnimationState.RESPONDING ||
            state == AiJudgeAnimationState.SUCCESS

        if (useHappyArcs && blinkOpenness > 0.35f) {
            // Friendly glowing cyan happy eyes (`^ ^` matching the reference mascot!)
            for (ec in listOf(leftEyeCenter, rightEyeCenter)) {
                val arcW = 19f * scale
                val arcH = 14f * scale * blinkOpenness
                drawArc(
                    color = eyeColor.copy(alpha = alphaScale),
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(ec.x - arcW / 2f, ec.y - arcH / 2f),
                    size = Size(arcW, arcH),
                    style = Stroke(width = 5.4f * scale, cap = StrokeCap.Round)
                )
            }
            // Extra celebration sparkles on SUCCESS
            if (state == AiJudgeAnimationState.SUCCESS) {
                for (ec in listOf(leftEyeCenter, rightEyeCenter)) {
                    drawCircle(PureWhite.copy(alpha = 0.9f * alphaScale), 2.5f * scale, Offset(ec.x + 6f * scale, ec.y - 7f * scale))
                }
            }
        } else {
            // Attentive glowing oval / tracking eyes (LISTENING, SEARCHING, THINKING, ERROR, or mid-blink)
            val ew = 16f * scale
            val eh = (if (state == AiJudgeAnimationState.SEARCHING) 14f else 12f) * scale * blinkOpenness
            for (ec in listOf(leftEyeCenter, rightEyeCenter)) {
                drawOval(
                    color = eyeColor.copy(alpha = alphaScale),
                    topLeft = Offset(ec.x - ew / 2f, ec.y - eh / 2f),
                    size = Size(ew, eh)
                )
                if (blinkOpenness > 0.5f) {
                    drawCircle(
                        color = PureWhite.copy(alpha = 0.85f * alphaScale),
                        radius = 2.6f * scale,
                        center = Offset(ec.x - 3f * scale, ec.y - 2.5f * scale)
                    )
                }
            }
        }

        // Expressive Glowing Smile / Mouth
        val mouthCenter = Offset(headCenter.x + gazeX * 0.45f, headCenter.y + 15f * scale + gazeY * 0.4f)
        when (state) {
            AiJudgeAnimationState.ERROR -> {
                // Gentle concerned curved mouth (calm, friendly, never harsh)
                drawArc(
                    color = eyeColor.copy(alpha = 0.90f * alphaScale),
                    startAngle = 210f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(mouthCenter.x - 10f * scale, mouthCenter.y - 2f * scale),
                    size = Size(20f * scale, 10f * scale),
                    style = Stroke(width = 3.6f * scale, cap = StrokeCap.Round)
                )
            }
            AiJudgeAnimationState.THINKING -> {
                // Subtle thoughtful wave mouth
                drawLine(
                    color = eyeColor.copy(alpha = 0.90f * alphaScale),
                    start = Offset(mouthCenter.x - 9f * scale, mouthCenter.y + 2f * scale),
                    end = Offset(mouthCenter.x + 9f * scale, mouthCenter.y + sin(timeSec * 3f) * 2f * scale),
                    strokeWidth = 3.6f * scale,
                    cap = StrokeCap.Round
                )
            }
            else -> {
                // Warm iconic cyan smile matching the reference image
                val smileOpen = if (state == AiJudgeAnimationState.RESPONDING || state == AiJudgeAnimationState.GREETING) {
                    12f * scale + abs(sin(timeSec * 6f)) * 2.5f * scale
                } else {
                    11f * scale
                }
                drawArc(
                    color = eyeColor.copy(alpha = alphaScale),
                    startAngle = 18f,
                    sweepAngle = 144f,
                    useCenter = false,
                    topLeft = Offset(mouthCenter.x - 12f * scale, mouthCenter.y - smileOpen * 0.45f),
                    size = Size(24f * scale, smileOpen),
                    style = Stroke(width = 4.4f * scale, cap = StrokeCap.Round)
                )
            }
        }
    }
}

private fun DrawScope.drawGoldenScalesOfJustice(
    gripCenter: Offset,
    scale: Float,
    swingDeg: Float,
    isCelebrating: Boolean,
    alphaScale: Float
) {
    val goldBright = Color(0xFFFFE07D).copy(alpha = alphaScale)
    val goldRich = Color(0xFFD99A1E).copy(alpha = alphaScale)
    val pillarTop = Offset(gripCenter.x, gripCenter.y - 54f * scale)

    // Celebratory golden halo when action succeeds
    if (isCelebrating) {
        val haloRadius = (48f * scale).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFD866).copy(alpha = 0.42f * alphaScale), Color(0xFFFFD866).copy(alpha = 0f)),
                center = pillarTop,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = pillarTop
        )
    }

    // Vertical golden staff & decorative base
    val staffEndY = (gripCenter.y + 18f * scale).coerceAtLeast(pillarTop.y + 1f)
    drawLine(
        brush = Brush.verticalGradient(listOf(goldBright, goldRich), startY = pillarTop.y, endY = staffEndY),
        start = pillarTop,
        end = Offset(gripCenter.x, gripCenter.y + 18f * scale),
        strokeWidth = 4.2f * scale,
        cap = StrokeCap.Round
    )
    drawCircle(color = goldBright, radius = 4.5f * scale, center = pillarTop)
    drawOval(
        color = goldRich,
        topLeft = Offset(gripCenter.x - 14f * scale, gripCenter.y + 14f * scale),
        size = Size(28f * scale, 8f * scale)
    )

    // Swinging crossbar + left/right suspended golden pans
    val beamHalf = 34f * scale
    val rad = swingDeg * (PI.toFloat() / 180f)
    val leftTip = Offset(pillarTop.x - cos(rad) * beamHalf, pillarTop.y - sin(rad) * beamHalf + 6f * scale)
    val rightTip = Offset(pillarTop.x + cos(rad) * beamHalf, pillarTop.y + sin(rad) * beamHalf + 6f * scale)

    drawLine(
        color = goldBright,
        start = leftTip,
        end = rightTip,
        strokeWidth = 3.4f * scale,
        cap = StrokeCap.Round
    )

    for (tip in listOf(leftTip, rightTip)) {
        val panY = tip.y + 34f * scale
        // Suspension chains
        drawLine(goldBright.copy(alpha = 0.85f * alphaScale), tip, Offset(tip.x - 13f * scale, panY), 1.5f * scale)
        drawLine(goldBright.copy(alpha = 0.85f * alphaScale), tip, Offset(tip.x + 13f * scale, panY), 1.5f * scale)
        drawLine(goldBright.copy(alpha = 0.65f * alphaScale), tip, Offset(tip.x, panY), 1.2f * scale)
        // Curved golden pan bowl
        val panPath = Path().apply {
            moveTo(tip.x - 15f * scale, panY)
            quadraticTo(tip.x, panY + 13f * scale, tip.x + 15f * scale, panY)
            close()
        }
        drawPath(
            path = panPath,
            brush = Brush.verticalGradient(
                listOf(goldBright, goldRich),
                startY = panY,
                endY = (panY + 12f * scale).coerceAtLeast(panY + 1f)
            )
        )
    }
}

private fun DrawScope.drawHeroNeonBottomWaves(
    w: Float,
    h: Float,
    timeSec: Float,
    alphaScale: Float
) {
    val shift = sin(timeSec * 1.1f) * 10f

    // Sweeping luminous electric-blue lower ribbon
    val wave1 = Path().apply {
        moveTo(0f, h * 0.72f + shift)
        cubicTo(w * 0.25f, h * 0.88f, w * 0.66f, h * 0.94f, w, h * 0.78f - shift)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = wave1,
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF0077E6).copy(alpha = 0.72f * alphaScale),
                Color(0xFF00C2FF).copy(alpha = 0.65f * alphaScale),
                Color(0xFF0958D9).copy(alpha = 0.78f * alphaScale)
            )
        )
    )

    // Bright glowing cyan neon crest line sweeping across the bottom
    val neonLine = Path().apply {
        moveTo(0f, h * 0.72f + shift)
        cubicTo(w * 0.28f, h * 0.90f, w * 0.66f, h * 0.95f, w, h * 0.78f - shift)
    }
    drawPath(
        path = neonLine,
        color = Color(0xFF66F4FF).copy(alpha = 0.75f * alphaScale),
        style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Secondary crisp lower cyan ribbon
    val wave2 = Path().apply {
        moveTo(0f, h * 0.84f - shift * 0.6f)
        cubicTo(w * 0.34f, h * 0.96f, w * 0.72f, h * 0.88f, w, h * 0.90f + shift * 0.5f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = wave2,
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF00B8FF).copy(alpha = 0.55f * alphaScale),
                Color(0xFF5CF2FF).copy(alpha = 0.62f * alphaScale),
                Color(0xFF0084FF).copy(alpha = 0.55f * alphaScale)
            )
        )
    )
}
