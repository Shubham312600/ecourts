package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.data.LocalSettingsStore
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Persistent action mode for the adaptive Smart Action Launcher on the left of the AI input bar.
 */
enum class SmartActionType {
    NONE,
    ATTACHMENT,
    AUDIO,
    APP_LAUNCHER;

    companion object {
        fun parse(raw: String?): SmartActionType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
    }
}

data class InstalledLaunchableApp(
    val packageName: String,
    val appName: String,
    val iconBitmap: ImageBitmap?
)

data class SmartActionLauncherState(
    val activeAction: SmartActionType = SmartActionType.NONE,
    val selectedAppPackage: String = "",
    val selectedAppName: String = "",
    val selectedAppIcon: ImageBitmap? = null
)

/**
 * Manages Smart Switch persistence, safe Android package discovery, bounded icon decoding,
 * and debounced app launch via PackageManager.
 */
object AdaptiveQuickActionManager {

    @Volatile
    private var lastLaunchTimestampMs: Long = 0L

    fun loadInitialState(context: Context): SmartActionLauncherState {
        val store = LocalSettingsStore(context)
        val action = SmartActionType.parse(store.getSmartActionLastType())
        val pkg = store.getSmartLauncherAppPackage()
        val name = store.getSmartLauncherAppName()
        val icon = if (pkg.isNotBlank()) loadAppIconSafe(context, pkg) else null
        return SmartActionLauncherState(
            activeAction = action,
            selectedAppPackage = pkg,
            selectedAppName = name,
            selectedAppIcon = icon
        )
    }

    fun persistLastAction(context: Context, action: SmartActionType) {
        LocalSettingsStore(context).saveSmartActionLastType(action.name)
    }

    fun persistSelectedApp(context: Context, packageName: String, appName: String) {
        val store = LocalSettingsStore(context)
        store.saveSmartLauncherApp(packageName, appName)
        store.saveSmartActionLastType(SmartActionType.APP_LAUNCHER.name)
    }

    fun isPackageLaunchable(context: Context, packageName: String): Boolean {
        if (packageName.isBlank()) return false
        return runCatching {
            context.packageManager.getLaunchIntentForPackage(packageName) != null
        }.getOrDefault(false)
    }

    fun loadAppIconSafe(context: Context, packageName: String): ImageBitmap? {
        if (packageName.isBlank()) return null
        return runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawableToBoundedImageBitmap(drawable, maxSizePx = 96)
        }.getOrNull()
    }

    suspend fun loadLaunchableApps(context: Context): List<InstalledLaunchableApp> =
        withContext(Dispatchers.IO) {
            runCatching {
                val pm = context.packageManager
                val selfPkg = context.packageName
                val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(
                        mainIntent,
                        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
                }

                val seenPackages = HashSet<String>()
                resolveInfos.mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName?.trim().orEmpty()
                    if (pkg.isBlank() || pkg == selfPkg || !seenPackages.add(pkg)) {
                        return@mapNotNull null
                    }
                    if (pm.getLaunchIntentForPackage(pkg) == null) return@mapNotNull null
                    val label = runCatching { info.loadLabel(pm).toString().trim() }
                        .getOrNull()
                        .orEmpty()
                        .ifBlank { pkg }
                    val icon = runCatching {
                        drawableToBoundedImageBitmap(info.loadIcon(pm), maxSizePx = 96)
                    }.getOrNull()
                    InstalledLaunchableApp(
                        packageName = pkg,
                        appName = label,
                        iconBitmap = icon
                    )
                }.sortedBy { it.appName.lowercase() }
            }.getOrDefault(emptyList())
        }

    sealed interface AppLaunchOutcome {
        data class Launched(val appName: String) : AppLaunchOutcome
        data object Debounced : AppLaunchOutcome
        data class NotInstalled(val message: String) : AppLaunchOutcome
        data class Failed(val message: String) : AppLaunchOutcome
    }

    fun launchSelectedApp(
        context: Context,
        packageName: String,
        appName: String
    ): AppLaunchOutcome {
        val now = System.currentTimeMillis()
        if (now - lastLaunchTimestampMs < 700L) {
            return AppLaunchOutcome.Debounced
        }
        if (packageName.isBlank()) {
            return AppLaunchOutcome.NotInstalled("Select an installed app to use with App Launcher.")
        }
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent == null) {
                AppLaunchOutcome.NotInstalled(
                    "${appName.ifBlank { packageName }} is unavailable or uninstalled. Choose another app."
                )
            } else {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                lastLaunchTimestampMs = now
                context.startActivity(launchIntent)
                AppLaunchOutcome.Launched(appName.ifBlank { packageName })
            }
        } catch (e: Exception) {
            AppLaunchOutcome.Failed(
                "Could not launch ${appName.ifBlank { packageName }}: ${e.localizedMessage ?: "Permission or activity error"}"
            )
        }
    }

    private fun drawableToBoundedImageBitmap(drawable: Drawable, maxSizePx: Int): ImageBitmap? {
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            val src = drawable.bitmap
            return if (src.width <= maxSizePx && src.height <= maxSizePx) {
                src.asImageBitmap()
            } else {
                val scale = maxSizePx.toFloat() / maxOf(src.width, src.height).coerceAtLeast(1)
                val targetW = (src.width * scale).toInt().coerceAtLeast(1)
                val targetH = (src.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(src, targetW, targetH, true).asImageBitmap()
            }
        }
        val rawW = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSizePx
        val rawH = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxSizePx
        val scale = if (rawW > maxSizePx || rawH > maxSizePx) {
            maxSizePx.toFloat() / maxOf(rawW, rawH)
        } else {
            1f
        }
        val targetW = (rawW * scale).toInt().coerceAtLeast(24)
        val targetH = (rawH * scale).toInt().coerceAtLeast(24)
        val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        drawable.setBounds(0, 0, targetW, targetH)
        drawable.draw(canvas)
        return bmp.asImageBitmap()
    }
}

/**
 * Custom PopupPositionProvider that ALWAYS anchors the dropdown strictly ABOVE the Smart Action button,
 * aligned with its left edge, with a small visual gap, and clamped safely within window boundaries.
 * It NEVER opens below the input bar and never overlaps the prompt input or Send button.
 */
private class UpwardAnchoredPopupPositionProvider(
    private val gapPx: Int,
    private val edgeMarginPx: Int
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        val desiredX = if (layoutDirection == LayoutDirection.Rtl) {
            anchorBounds.right - popupContentSize.width
        } else {
            anchorBounds.left
        }
        val clampedX = desiredX.coerceIn(edgeMarginPx, maxX)

        // Strictly above anchorBounds.top — never flips beneath the input bar
        val idealTopY = anchorBounds.top - popupContentSize.height - gapPx
        val clampedY = idealTopY.coerceAtLeast(edgeMarginPx)
        return IntOffset(clampedX, clampedY)
    }
}

/**
 * Unified left-side Smart Action Button + Upward-Opening Three-Option Glass Dropdown.
 * Fixed width (76.dp) and height (46.dp) across all 4 states so the input bar never shifts.
 */
@Composable
fun SmartActionLauncherControl(
    state: SmartActionLauncherState,
    isDropdownOpen: Boolean,
    enabled: Boolean,
    isBusy: Boolean,
    attachEnabled: Boolean,
    onToggleDropdown: () -> Unit,
    onDismissDropdown: () -> Unit,
    onExecutePrimaryAction: () -> Unit,
    onSelectAttachment: () -> Unit,
    onSelectAudioOptions: () -> Unit,
    onSelectAppLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val gapPx = with(density) { 10.dp.roundToPx() }
    val edgeMarginPx = with(density) { 12.dp.roundToPx() }
    val maxPopupHeight = (configuration.screenHeightDp * 0.44f).dp.coerceIn(190.dp, 310.dp)
    val popupPositionProvider = remember(gapPx, edgeMarginPx) {
        UpwardAnchoredPopupPositionProvider(gapPx = gapPx, edgeMarginPx = edgeMarginPx)
    }

    val buttonScale by animateFloatAsState(
        targetValue = if (isDropdownOpen) 0.97f else 1f,
        animationSpec = tween(160, easing = FastOutSlowInEasing),
        label = "smart_btn_scale"
    )

    val activeDescription = when (state.activeAction) {
        SmartActionType.ATTACHMENT -> "Quick action: Add Attachment"
        SmartActionType.AUDIO -> "Quick action: Audio Options"
        SmartActionType.APP_LAUNCHER -> {
            val label = state.selectedAppName.ifBlank { "App Launcher" }
            "Quick action: Launch $label"
        }
        SmartActionType.NONE -> "Open Smart Action Launcher"
    }

    Box(modifier = modifier) {
        // Unified fixed-size rounded glass button with two separate touch zones:
        // [ Active Action Icon ] | [ Dropdown Chevron ]
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.25.dp,
                brush = Brush.linearGradient(
                    colors = if (isDropdownOpen) {
                        listOf(CyanHighlight, ElectricBlue, CyanHighlight)
                    } else {
                        listOf(CyanHighlight.copy(alpha = 0.85f), ElectricBlue.copy(alpha = 0.55f))
                    }
                )
            ),
            shadowElevation = if (isDropdownOpen) 8.dp else 4.dp,
            modifier = Modifier
                .width(76.dp)
                .height(46.dp)
                .scale(buttonScale)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0A2B6E),
                            Color(0xFF1245A8),
                            Color(0xFF0B3280)
                        )
                    )
                )
                .testTag("smart_action_launcher_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Primary quick-action touch area
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.35f)
                        .height(46.dp)
                        .clickable(enabled = enabled && !isBusy, onClick = onExecutePrimaryAction)
                        .semantics {
                            contentDescription = activeDescription
                            role = Role.Button
                        }
                        .testTag("smart_action_primary_button")
                ) {
                    when (state.activeAction) {
                        SmartActionType.ATTACHMENT -> {
                            Icon(
                                imageVector = Icons.Filled.AttachFile,
                                contentDescription = null,
                                tint = CyanHighlight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        SmartActionType.AUDIO -> {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = CyanHighlight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        SmartActionType.APP_LAUNCHER -> {
                            if (state.selectedAppIcon != null) {
                                Image(
                                    bitmap = state.selectedAppIcon,
                                    contentDescription = state.selectedAppName.ifBlank { "Selected App" },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Apps,
                                    contentDescription = null,
                                    tint = CyanHighlight,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        SmartActionType.NONE -> {
                            Icon(
                                imageVector = Icons.Filled.Apps,
                                contentDescription = null,
                                tint = CyanHighlight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Subtle glowing vertical hairline separating main icon & chevron
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(CyanHighlight.copy(alpha = 0.35f))
                )

                // Separate chevron touch area that ALWAYS opens/closes the 3-option dropdown
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(0.95f)
                        .height(46.dp)
                        .clickable(enabled = enabled, onClick = onToggleDropdown)
                        .semantics {
                            contentDescription = if (isDropdownOpen) "Close Smart Actions menu" else "Open Smart Actions menu"
                            role = Role.Button
                        }
                        .testTag("smart_action_chevron_button")
                ) {
                    Icon(
                        imageVector = if (isDropdownOpen) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                        contentDescription = null,
                        tint = PureWhite.copy(alpha = 0.92f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Upward-opening anchored popup ABOVE the input bar
        if (isDropdownOpen) {
            Popup(
                popupPositionProvider = popupPositionProvider,
                onDismissRequest = onDismissDropdown,
                properties = PopupProperties(
                    focusable = true,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true,
                    clippingEnabled = true
                )
            ) {
                SmartActionUpwardDropdownCard(
                    state = state,
                    attachEnabled = attachEnabled,
                    maxHeight = maxPopupHeight,
                    onSelectAttachment = onSelectAttachment,
                    onSelectAudioOptions = onSelectAudioOptions,
                    onSelectAppLauncher = onSelectAppLauncher
                )
            }
        }
    }
}

@Composable
private fun SmartActionUpwardDropdownCard(
    state: SmartActionLauncherState,
    attachEnabled: Boolean,
    maxHeight: androidx.compose.ui.unit.Dp,
    onSelectAttachment: () -> Unit,
    onSelectAudioOptions: () -> Unit,
    onSelectAppLauncher: () -> Unit
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val animProgress by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        label = "smart_dropdown_reveal"
    )
    val ecColors = LocalECourtsColors.current
    val surfaceColor = if (ecColors.isDark) {
        Color(0xFF0A1F4A).copy(alpha = 0.97f)
    } else {
        Color(0xFFF6FBFF).copy(alpha = 0.98f)
    }
    val dividerColor = if (ecColors.isDark) {
        CyanHighlight.copy(alpha = 0.18f)
    } else {
        Color(0xFFBFDDFC)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = surfaceColor,
        shadowElevation = 14.dp,
        border = BorderStroke(
            width = 1.25.dp,
            brush = Brush.linearGradient(
                listOf(
                    CyanHighlight.copy(alpha = 0.85f),
                    ElectricBlue.copy(alpha = 0.45f),
                    CyanHighlight.copy(alpha = 0.72f)
                )
            )
        ),
        modifier = Modifier
            .widthIn(min = 256.dp, max = 300.dp)
            .heightIn(max = maxHeight)
            .graphicsLayer {
                alpha = animProgress
                translationY = (1f - animProgress) * 18f
                scaleX = 0.95f + 0.05f * animProgress
                scaleY = 0.95f + 0.05f * animProgress
            }
            .testTag("smart_action_upward_dropdown")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp)
        ) {
            SmartActionDropdownRow(
                icon = Icons.Filled.AttachFile,
                title = "Add Attachment",
                description = "Upload file, image or document",
                isActive = state.activeAction == SmartActionType.ATTACHMENT,
                enabled = attachEnabled,
                onClick = onSelectAttachment,
                testTag = "smart_option_attachment"
            )

            HorizontalDivider(
                color = dividerColor,
                modifier = Modifier.padding(horizontal = 14.dp)
            )

            SmartActionDropdownRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = "Audio Options",
                description = "Voice input and output settings",
                isActive = state.activeAction == SmartActionType.AUDIO,
                enabled = true,
                onClick = onSelectAudioOptions,
                testTag = "smart_option_audio"
            )

            HorizontalDivider(
                color = dividerColor,
                modifier = Modifier.padding(horizontal = 14.dp)
            )

            val appSubtitle = if (state.selectedAppName.isNotBlank()) {
                "Selected: ${state.selectedAppName} • Tap to pick/launch"
            } else {
                "Launch your selected application"
            }
            SmartActionDropdownRow(
                icon = Icons.Filled.Apps,
                customAppIcon = state.selectedAppIcon,
                title = "App Launcher",
                description = appSubtitle,
                isActive = state.activeAction == SmartActionType.APP_LAUNCHER,
                enabled = true,
                onClick = onSelectAppLauncher,
                testTag = "smart_option_app_launcher"
            )
        }
    }
}

@Composable
private fun SmartActionDropdownRow(
    icon: ImageVector,
    title: String,
    description: String,
    isActive: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    customAppIcon: ImageBitmap? = null
) {
    val ecColors = LocalECourtsColors.current
    val titleColor = if (ecColors.isDark) PureWhite else DeepJudicialNavy
    val descColor = if (ecColors.isDark) Color(0xFFB7D6F7) else Color(0xFF476082)
    val badgeBg = if (isActive) {
        RoyalBlue.copy(alpha = if (ecColors.isDark) 0.45f else 0.16f)
    } else {
        if (ecColors.isDark) Color(0xFF102E68) else Color(0xFFE3F0FF)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.48f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeBg)
                .border(
                    width = 1.dp,
                    color = if (isActive) CyanHighlight.copy(alpha = 0.85f) else ElectricBlue.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(12.dp)
                )
        ) {
            if (customAppIcon != null) {
                Image(
                    bitmap = customAppIcon,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                    modifier = Modifier.size(21.dp)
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
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(CyanHighlight)
                    )
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = descColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Audio Options Dialog: provides explicit user-triggered Voice Input (Speech-to-Text),
 * Voice Auto-Send toggle, and Read Aloud (Android Text-to-Speech) audio output controls.
 */
@Composable
fun SmartAudioOptionsDialog(
    voiceAutoSend: Boolean,
    isSpeakingReply: Boolean,
    autoReadReplies: Boolean,
    hasLatestAiReply: Boolean,
    onDismiss: () -> Unit,
    onStartVoiceInput: () -> Unit,
    onToggleVoiceAutoSend: (Boolean) -> Unit,
    onReadLatestReply: () -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleAutoReadReplies: (Boolean) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(RoyalBlue.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "Audio Options",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Voice input & spoken AI output",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Explicit Voice Input button — never activates microphone automatically
                Button(
                    onClick = {
                        onDismiss()
                        onStartVoiceInput()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalBlue,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audio_option_start_mic")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Start Voice Command", fontWeight = FontWeight.Bold)
                }

                // Audio Output: Read Latest AI Reply / Stop Speaking
                OutlinedButton(
                    onClick = {
                        if (isSpeakingReply) onStopSpeaking() else onReadLatestReply()
                    },
                    enabled = isSpeakingReply || hasLatestAiReply,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audio_option_tts_button")
                ) {
                    Icon(
                        imageVector = if (isSpeakingReply) Icons.Filled.StopCircle else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSpeakingReply) "Stop Reading Aloud" else "Read Latest AI Reply Aloud",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                HorizontalDivider(color = ecColors.cardBorderSoft)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Voice Auto-Send",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Send spoken commands immediately after recognition",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = voiceAutoSend,
                        onCheckedChange = onToggleVoiceAutoSend
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Read AI Replies",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Speak completed AI responses aloud automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoReadReplies,
                        onCheckedChange = onToggleAutoReadReplies
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    )
}

/**
 * Searchable installed Android Application Selection dialog for the Smart Action App Launcher.
 */
@Composable
fun AppLauncherSelectionDialog(
    currentPackage: String,
    currentAppName: String,
    currentAppIcon: ImageBitmap?,
    installedApps: List<InstalledLaunchableApp>,
    isLoadingApps: Boolean,
    onDismiss: () -> Unit,
    onSelectApp: (InstalledLaunchableApp, launchImmediately: Boolean) -> Unit,
    onLaunchCurrentApp: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredApps = remember(installedApps, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            installedApps
        } else {
            installedApps.filter {
                it.appName.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }
    }
    val ecColors = LocalECourtsColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(RoyalBlue.copy(alpha = 0.16f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = null,
                        tint = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "App Launcher",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Pick an installed app for 1-tap launch",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Currently Saved App quick launch / change banner
                if (currentPackage.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (ecColors.isDark) Color(0xFF0E2960) else Color(0xFFEAF4FF),
                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (currentAppIcon != null) {
                                Image(
                                    bitmap = currentAppIcon,
                                    contentDescription = currentAppName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Apps,
                                    contentDescription = null,
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Saved App",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = currentAppName.ifBlank { currentPackage },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = onLaunchCurrentApp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalBlue,
                                    contentColor = PureWhite
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Launch", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Live App Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search installed apps…") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = ecColors.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_launcher_search_input")
                )

                // App list
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 310.dp)
                ) {
                    when {
                        isLoadingApps -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = RoyalBlue,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Loading installed apps…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        filteredApps.isEmpty() -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp)
                            ) {
                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        "No launchable apps visible on this device."
                                    } else {
                                        "No apps matching \"$searchQuery\""
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        else -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(filteredApps, key = { it.packageName }) { app ->
                                    val isSelected = app.packageName == currentPackage
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) {
                                            RoyalBlue.copy(alpha = if (ecColors.isDark) 0.28f else 0.10f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) CyanHighlight.copy(alpha = 0.7f) else ecColors.cardBorderSoft
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectApp(app, false) }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            if (app.iconBitmap != null) {
                                                Image(
                                                    bitmap = app.iconBitmap,
                                                    contentDescription = app.appName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                )
                                            } else {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(RoyalBlue.copy(alpha = 0.14f))
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Apps,
                                                        contentDescription = null,
                                                        tint = RoyalBlue,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = app.appName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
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

                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = SuccessGreen,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            } else {
                                                TextButton(
                                                    onClick = { onSelectApp(app, false) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "Select",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (ecColors.isDark) CyanHighlight else RoyalBlue
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}
