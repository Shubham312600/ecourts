package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Unified Smart Action Button anchored on the extreme left of the AI input bar.
 * Features identical fixed dimensions across all Smart Switch states and two distinct touch zones:
 * - Main icon region: executes the active Smart Switch action (or opens dropdown when none set).
 * - Chevron region: always opens/toggles the upward-expanding 3-option dropdown menu.
 */
@Composable
fun SmartActionButton(
    state: SmartActionLauncherState,
    selectedAppIcon: Bitmap?,
    isMenuOpen: Boolean,
    enabled: Boolean,
    isLoading: Boolean,
    onMainActionClick: () -> Unit,
    onChevronClick: () -> Unit,
    onDismissMenu: () -> Unit,
    onSelectAttachment: () -> Unit,
    onSelectAudioOptions: () -> Unit,
    onSelectAppLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ecColors = LocalECourtsColors.current
    val density = LocalDensity.current
    var anchorTopInWindowPx by remember { mutableIntStateOf(0) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (isMenuOpen) 180f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "smart_action_chevron_rotation"
    )

    val mainActionContentDesc = when (state.lastUsedAction) {
        SmartActionType.NONE -> "Open Smart Action menu"
        SmartActionType.ATTACHMENT -> "Add Attachment"
        SmartActionType.AUDIO -> "Open Audio Options"
        SmartActionType.APP_LAUNCHER -> if (state.hasSelectedApp) {
            "Launch ${state.selectedAppLabel}"
        } else {
            "Open App Launcher"
        }
    }

    val buttonShape = RoundedCornerShape(22.dp)
    val bgBrush = if (ecColors.isDark) {
        Brush.linearGradient(listOf(Color(0xFF102A5C), Color(0xFF0A1D42)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFEAF6FF), Color(0xFFD5EEFF)))
    }
    val borderColor = if (isMenuOpen) {
        CyanHighlight
    } else {
        if (ecColors.isDark) CyanHighlight.copy(alpha = 0.72f) else ElectricBlue.copy(alpha = 0.75f)
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                anchorTopInWindowPx = coords.positionInWindow().y.toInt()
            }
    ) {
        Surface(
            shape = buttonShape,
            color = Color.Transparent,
            shadowElevation = if (isMenuOpen) 8.dp else 4.dp,
            border = BorderStroke(if (isMenuOpen) 1.8.dp else 1.4.dp, borderColor),
            modifier = Modifier
                .width(78.dp)
                .height(48.dp)
                .shadow(
                    elevation = if (isMenuOpen) 10.dp else 4.dp,
                    shape = buttonShape,
                    ambientColor = CyanHighlight.copy(alpha = 0.55f),
                    spotColor = CyanHighlight.copy(alpha = 0.65f),
                    clip = false
                )
                .clip(buttonShape)
                .background(bgBrush)
                .testTag("smart_action_button")
        ) {
            Row(
                modifier = Modifier.fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT ZONE: Main active action icon (fixed width so zero layout shift across states)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pressSpringScale(0.92f, enabled = enabled)
                        .clickable(
                            enabled = enabled,
                            role = Role.Button,
                            onClick = onMainActionClick
                        )
                        .semantics {
                            contentDescription = mainActionContentDesc
                            role = Role.Button
                        }
                        .testTag("smart_action_main_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = RoyalBlue
                        )
                    } else {
                        AnimatedContent(
                            targetState = Pair(state.lastUsedAction, state.selectedAppPackage),
                            transitionSpec = {
                                (scaleIn(initialScale = 0.80f, animationSpec = tween(180)) + fadeIn(tween(180))) togetherWith
                                    (scaleOut(targetScale = 0.80f, animationSpec = tween(140)) + fadeOut(tween(140)))
                            },
                            label = "smart_action_icon_switch"
                        ) { (actionType, _) ->
                            val iconTint = if (ecColors.isDark) CyanHighlight else RoyalBlue
                            when (actionType) {
                                SmartActionType.ATTACHMENT -> Icon(
                                    imageVector = Icons.Filled.AttachFile,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(22.dp)
                                )
                                SmartActionType.AUDIO -> Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(22.dp)
                                )
                                SmartActionType.APP_LAUNCHER -> {
                                    val appBmp = selectedAppIcon
                                    if (appBmp != null && !appBmp.isRecycled) {
                                        Image(
                                            bitmap = appBmp.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Apps,
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                SmartActionType.NONE -> Icon(
                                    imageVector = Icons.Filled.GridView,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // Subtle vertical glass hairline divider separating the two tap targets
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(
                            if (ecColors.isDark) {
                                CyanHighlight.copy(alpha = 0.28f)
                            } else {
                                RoyalBlue.copy(alpha = 0.22f)
                            }
                        )
                )

                // RIGHT ZONE: Dedicated chevron button to open the upward 3-option dropdown
                Box(
                    modifier = Modifier
                        .width(30.dp)
                        .fillMaxHeight()
                        .pressSpringScale(0.90f, enabled = enabled)
                        .clickable(
                            enabled = enabled,
                            role = Role.DropdownList,
                            onClick = onChevronClick
                        )
                        .semantics {
                            contentDescription = "Open Smart Action dropdown menu"
                            role = Role.DropdownList
                        }
                        .testTag("smart_action_chevron_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(chevronRotation)
                    )
                }
            }
        }

        // Upward-opening anchored dropdown menu — ALWAYS opens strictly ABOVE the AI input bar
        if (isMenuOpen) {
            val topSafeMarginPx = with(density) { 48.dp.roundToPx() }
            val gapPx = with(density) { 6.dp.roundToPx() }
            val horizontalMarginPx = with(density) { 12.dp.roundToPx() }
            val maxAvailableDp = with(density) {
                val headroom = (anchorTopInWindowPx - topSafeMarginPx - gapPx).coerceAtLeast(180)
                headroom.toDp()
            }

            SmartActionUpwardDropdown(
                state = state,
                selectedAppIcon = selectedAppIcon,
                maxMenuHeightDp = maxAvailableDp.coerceAtMost(360.dp),
                gapPx = gapPx,
                horizontalMarginPx = horizontalMarginPx,
                topSafeMarginPx = topSafeMarginPx,
                onDismiss = onDismissMenu,
                onSelectAttachment = onSelectAttachment,
                onSelectAudioOptions = onSelectAudioOptions,
                onSelectAppLauncher = onSelectAppLauncher
            )
        }
    }
}

/**
 * Custom PopupPositionProvider that ALWAYS anchors the dropdown strictly ABOVE the Smart Action
 * button inside the AI input bar, never underneath or covering the input bar/Send/quick actions.
 */
private class AboveAnchorPopupPositionProvider(
    private val gapPx: Int,
    private val horizontalMarginPx: Int,
    private val topSafeMarginPx: Int,
    private val onPlacementComputed: (AboveAnchorPlacement) -> Unit
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val placement = AboveAnchorPositionCalculator.calculate(
            anchorLeft = anchorBounds.left,
            anchorTop = anchorBounds.top,
            anchorWidth = anchorBounds.width,
            windowWidth = windowSize.width,
            windowHeight = windowSize.height,
            popupWidth = popupContentSize.width,
            popupHeight = popupContentSize.height,
            gapPx = gapPx,
            horizontalMarginPx = horizontalMarginPx,
            topSafeMarginPx = topSafeMarginPx
        )
        onPlacementComputed(placement)
        return IntOffset(placement.x, placement.y)
    }
}

/**
 * Glassmorphic upward-expanding three-option dropdown menu matching the eCourts AI reference UI.
 * Supports adaptive compact sizing and vertical scroll when keyboard is visible, tap-outside
 * dismissal, and Android Back button dismissal.
 */
@Composable
fun SmartActionUpwardDropdown(
    state: SmartActionLauncherState,
    selectedAppIcon: Bitmap?,
    maxMenuHeightDp: androidx.compose.ui.unit.Dp,
    gapPx: Int,
    horizontalMarginPx: Int,
    topSafeMarginPx: Int,
    onDismiss: () -> Unit,
    onSelectAttachment: () -> Unit,
    onSelectAudioOptions: () -> Unit,
    onSelectAppLauncher: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val density = LocalDensity.current
    var caretCenterPx by remember { mutableIntStateOf(with(density) { 42.dp.roundToPx() }) }
    var isCompact by remember { mutableStateOf(false) }

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    val animProgress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "smart_dropdown_enter"
    )

    val positionProvider = remember(gapPx, horizontalMarginPx, topSafeMarginPx) {
        AboveAnchorPopupPositionProvider(
            gapPx = gapPx,
            horizontalMarginPx = horizontalMarginPx,
            topSafeMarginPx = topSafeMarginPx,
            onPlacementComputed = { placement ->
                caretCenterPx = placement.caretCenterXInPopupPx
                isCompact = placement.isCompactLayout
            }
        )
    }

    val cardFill = if (ecColors.isDark) Color(0xF511264D) else Color(0xFAFFFFFF)
    val cardBorder = CyanHighlight.copy(alpha = if (ecColors.isDark) 0.90f else 0.85f)
    val dividerColor = if (ecColors.isDark) {
        CyanHighlight.copy(alpha = 0.20f)
    } else {
        RoyalBlue.copy(alpha = 0.14f)
    }
    val rowVerticalPadding = if (isCompact) 10.dp else 13.dp
    val caretHeightDp = 10.dp

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            clippingEnabled = true
        )
    ) {
        val slideOffsetPx = with(density) { 14.dp.toPx() }
        Column(
            modifier = Modifier
                .widthIn(min = 248.dp, max = 292.dp)
                .graphicsLayer {
                    alpha = animProgress
                    translationY = (1f - animProgress) * slideOffsetPx
                    scaleX = 0.94f + (0.06f * animProgress)
                    scaleY = 0.94f + (0.06f * animProgress)
                }
                .testTag("smart_action_dropdown_menu")
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardFill,
                border = BorderStroke(1.6.dp, cardBorder),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = CyanHighlight.copy(alpha = 0.45f),
                        spotColor = CyanHighlight.copy(alpha = 0.65f),
                        clip = false
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = (maxMenuHeightDp - caretHeightDp).coerceAtLeast(140.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp)
                ) {
                    SmartActionDropdownRow(
                        icon = Icons.Filled.AttachFile,
                        customIconBitmap = null,
                        title = "Add Attachment",
                        description = "Upload file, image or document",
                        isActive = state.lastUsedAction == SmartActionType.ATTACHMENT,
                        verticalPadding = rowVerticalPadding,
                        testTag = "smart_option_attachment",
                        onClick = onSelectAttachment
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.9.dp,
                        color = dividerColor
                    )

                    SmartActionDropdownRow(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        customIconBitmap = null,
                        title = "Audio Options",
                        description = "Voice input and output settings",
                        isActive = state.lastUsedAction == SmartActionType.AUDIO,
                        verticalPadding = rowVerticalPadding,
                        testTag = "smart_option_audio",
                        onClick = onSelectAudioOptions
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.9.dp,
                        color = dividerColor
                    )

                    val launcherSubtitle = if (state.hasSelectedApp) {
                        "Selected: ${state.selectedAppLabel} • Tap to configure"
                    } else {
                        "Launch your selected app"
                    }
                    SmartActionDropdownRow(
                        icon = Icons.Filled.GridView,
                        customIconBitmap = selectedAppIcon,
                        title = "App Launcher",
                        description = launcherSubtitle,
                        isActive = state.lastUsedAction == SmartActionType.APP_LAUNCHER,
                        verticalPadding = rowVerticalPadding,
                        testTag = "smart_option_app_launcher",
                        onClick = onSelectAppLauncher
                    )
                }
            }

            // Crisp downward pointer caret directly above the Smart Action button
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(caretHeightDp)
            ) {
                val tipX = caretCenterPx.toFloat().coerceIn(22f, (size.width - 22f).coerceAtLeast(22f))
                val halfBase = 10.dp.toPx()
                val h = size.height
                val triangle = Path().apply {
                    moveTo(tipX - halfBase, 0f)
                    lineTo(tipX, h)
                    lineTo(tipX + halfBase, 0f)
                    close()
                }
                drawPath(path = triangle, color = cardFill)
                val borderPath = Path().apply {
                    moveTo(tipX - halfBase, 0f)
                    lineTo(tipX, h)
                    lineTo(tipX + halfBase, 0f)
                }
                drawPath(
                    path = borderPath,
                    color = cardBorder,
                    style = Stroke(
                        width = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

@Composable
private fun SmartActionDropdownRow(
    icon: ImageVector,
    customIconBitmap: Bitmap?,
    title: String,
    description: String,
    isActive: Boolean,
    verticalPadding: androidx.compose.ui.unit.Dp,
    testTag: String,
    onClick: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val badgeBg = if (ecColors.isDark) Color(0xFF1A3C78) else Color(0xFFE3F2FF)
    val titleColor = if (ecColors.isDark) PureWhite else DeepJudicialNavy
    val descColor = if (ecColors.isDark) Color(0xFFBBD7FF) else RoyalBlue.copy(alpha = 0.85f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = verticalPadding)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(badgeBg)
                .border(
                    width = if (isActive) 1.5.dp else 1.dp,
                    color = if (isActive) CyanHighlight else RoyalBlue.copy(alpha = 0.22f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (customIconBitmap != null && !customIconBitmap.isRecycled) {
                Image(
                    bitmap = customIconBitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (ecColors.isDark) CyanHighlight else ElectricBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isActive) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (ecColors.isDark) CyanHighlight.copy(alpha = 0.22f) else Color(0xFFD6F3FF)
                    ) {
                        Text(
                            text = "Active",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = descColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Audio Options configuration modal combining existing Android Voice Input (RecognizerIntent)
 * with real Android Text-to-Speech (TTS) audio output settings.
 * Never activates the microphone without an explicit user tap.
 */
@Composable
fun AudioOptionsDialog(
    voiceAutoSend: Boolean,
    audioAutoReadEnabled: Boolean,
    audioSpeechRate: Float,
    voiceLanguageTag: String,
    isSpeaking: Boolean,
    hasReadableAiReply: Boolean,
    onToggleVoiceAutoSend: (Boolean) -> Unit,
    onToggleAudioAutoRead: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onVoiceLanguageChange: (String) -> Unit,
    onStartVoiceInput: () -> Unit,
    onReadLatestReply: () -> Unit,
    onTestAudioOutput: () -> Unit,
    onStopSpeaking: () -> Unit,
    onDismiss: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var localRate by remember(audioSpeechRate) { mutableFloatStateOf(audioSpeechRate) }
    val languageChoices = remember {
        listOf(
            "" to "System Default",
            "en-IN" to "English (India)",
            "hi-IN" to "Hindi (India)",
            "en-US" to "English (US)"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, CyanHighlight.copy(alpha = 0.65f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("audio_options_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (ecColors.isDark) Color(0xFF17366E) else Color(0xFFE0F0FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Audio Options",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Voice input and AI speech output",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Audio Options")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // SECTION 1: VOICE INPUT (explicit tap only)
                Text(
                    text = "VOICE INPUT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = RoyalBlue
                )

                Button(
                    onClick = {
                        onDismiss()
                        onStartVoiceInput()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalBlue,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("audio_start_voice_input_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Speak Voice Command Now",
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Auto-Send Voice Prompt",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Send immediately after speech finishes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = voiceAutoSend,
                        onCheckedChange = onToggleVoiceAutoSend,
                        colors = SwitchDefaults.colors(checkedTrackColor = RoyalBlue)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Voice Recognition Language",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(languageChoices, key = { it.first }) { (tag, label) ->
                            val selected = voiceLanguageTag.equals(tag, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onVoiceLanguageChange(tag) },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalBlue.copy(alpha = 0.16f),
                                    selectedLabelColor = RoyalBlue
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // SECTION 2: AUDIO OUTPUT (TTS)
                Text(
                    text = "AUDIO OUTPUT (READ ALOUD)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = RoyalBlue
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isSpeaking) {
                        Button(
                            onClick = onStopSpeaking,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Stop Speaking", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onReadLatestReply,
                            enabled = hasReadableAiReply,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Read Latest Reply", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    OutlinedButton(
                        onClick = onTestAudioOutput,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Test Audio")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Auto-Read AI Replies",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Speak completed AI responses aloud automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = audioAutoReadEnabled,
                        onCheckedChange = onToggleAudioAutoRead,
                        colors = SwitchDefaults.colors(checkedTrackColor = RoyalBlue)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Speech Speed",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = String.format(Locale.US, "%.2fx", localRate),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = RoyalBlue
                        )
                    }
                    Slider(
                        value = localRate,
                        onValueChange = { localRate = it },
                        onValueChangeFinished = { onSpeechRateChange(localRate) },
                        valueRange = 0.70f..1.50f,
                        colors = SliderDefaults.colors(
                            thumbColor = RoyalBlue,
                            activeTrackColor = RoyalBlue
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Full Android App Launcher selection dialog.
 * Loads installed launchable applications asynchronously on Dispatchers.IO, shows real app icons
 * and names, supports live search, allows selecting/changing the saved launcher target, and
 * supports launching the currently selected app immediately.
 */
@Composable
fun AppSelectionDialog(
    context: android.content.Context,
    currentPackage: String,
    currentLabel: String,
    currentIcon: Bitmap?,
    onSelectApp: (entry: InstalledAppEntry, launchImmediately: Boolean) -> Unit,
    onLaunchCurrentApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var searchQuery by remember { mutableStateOf("") }
    var isLoadingApps by remember { mutableStateOf(true) }
    var installedApps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }

    LaunchedEffect(Unit) {
        isLoadingApps = true
        installedApps = withContext(Dispatchers.IO) {
            AppLauncherManager.loadLaunchableApps(context)
        }
        isLoadingApps = false
    }

    val filteredApps = remember(installedApps, searchQuery) {
        AdaptiveQuickActionManager.filterInstalledApps(installedApps, searchQuery)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, CyanHighlight.copy(alpha = 0.65f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 360.dp, max = 640.dp)
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("app_selection_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (ecColors.isDark) Color(0xFF17366E) else Color(0xFFE0F0FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridView,
                                contentDescription = null,
                                tint = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "App Launcher",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (currentPackage.isNotBlank()) {
                                    "Choose or change your quick-launch app"
                                } else {
                                    "Select an installed app for 1-tap launch"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close App Launcher")
                    }
                }

                // Currently saved launcher app summary card with quick Launch Now button
                if (currentPackage.isNotBlank() && currentLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (ecColors.isDark) Color(0xFF0E254D) else Color(0xFFEAF4FF),
                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (currentIcon != null && !currentIcon.isRecycled) {
                                Image(
                                    bitmap = currentIcon.asImageBitmap(),
                                    contentDescription = currentLabel,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Apps,
                                    contentDescription = null,
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Saved shortcut • Pick another below to change",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = onLaunchCurrentApp,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalBlue,
                                    contentColor = PureWhite
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Launch", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Live Application Search Field
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search installed apps…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = ecColors.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_launcher_search_input")
                )

                // Launchable Installed Applications List
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                ) {
                    when {
                        isLoadingApps -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = RoyalBlue)
                                Text(
                                    text = "Loading installed applications…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        filteredApps.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Apps,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        "No launchable apps found on this device."
                                    } else {
                                        "No apps match \"$searchQuery\"."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        else -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(vertical = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(filteredApps, key = { it.packageName }) { app ->
                                    val isCurrent = app.packageName == currentPackage
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isCurrent) {
                                            RoyalBlue.copy(alpha = 0.10f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        },
                                        border = BorderStroke(
                                            width = if (isCurrent) 1.3.dp else 0.6.dp,
                                            color = if (isCurrent) RoyalBlue else ecColors.cardBorderSoft
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectApp(app, true) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            val bmp = app.iconBitmap
                                            if (bmp != null && !bmp.isRecycled) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = app.appName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(RoyalBlue.copy(alpha = 0.15f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Apps,
                                                        contentDescription = null,
                                                        tint = RoyalBlue,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = app.appName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = app.packageName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            if (isCurrent) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = SuccessGreen,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = { onSelectApp(app, false) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = if (isCurrent) "Saved" else "Select",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${filteredApps.size} app${if (filteredApps.size == 1) "" else "s"} available • Tap row to select & launch",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
