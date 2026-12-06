package com.example.ui.components

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import com.example.data.LocalSettingsStore

/**
 * Adaptive Smart Switch active action states for the AI input bar.
 */
enum class SmartActionType(val label: String) {
    NONE("Smart Action"),
    ATTACHMENT("Add Attachment"),
    AUDIO("Audio Options"),
    APP_LAUNCHER("App Launcher");

    companion object {
        fun fromStorageName(raw: String?): SmartActionType {
            val cleaned = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.name == cleaned } ?: NONE
        }
    }
}

/**
 * Persisted Smart Action Launcher & Audio configuration state.
 */
data class SmartActionLauncherState(
    val lastUsedAction: SmartActionType = SmartActionType.NONE,
    val selectedAppPackage: String = "",
    val selectedAppLabel: String = "",
    val selectedAppActivity: String = "",
    val audioAutoReadEnabled: Boolean = false,
    val audioSpeechRate: Float = 1.0f,
    val voiceLanguageTag: String = ""
) {
    val hasSelectedApp: Boolean
        get() = selectedAppPackage.isNotBlank() && selectedAppLabel.isNotBlank()
}

/**
 * Represents one launchable installed Android application discovered via PackageManager.
 */
data class InstalledAppEntry(
    val packageName: String,
    val appName: String,
    val activityName: String = "",
    val iconBitmap: Bitmap? = null
)

/**
 * Deterministic result when the user taps the main icon region of the Smart Action button.
 */
enum class SmartMainButtonDispatch {
    OPEN_DROPDOWN,
    OPEN_ATTACHMENT_PICKER,
    OPEN_AUDIO_OPTIONS,
    LAUNCH_SAVED_APP,
    OPEN_APP_PICKER_MISSING_APP
}

/**
 * Pure state machine + persistence helper for the Smart Switch quick action button.
 */
object AdaptiveQuickActionManager {

    fun loadState(store: LocalSettingsStore?): SmartActionLauncherState {
        if (store == null) return SmartActionLauncherState()
        return SmartActionLauncherState(
            lastUsedAction = SmartActionType.fromStorageName(store.getSmartActionLastType()),
            selectedAppPackage = store.getSmartLauncherPackage(),
            selectedAppLabel = store.getSmartLauncherLabel(),
            selectedAppActivity = store.getSmartLauncherActivity(),
            audioAutoReadEnabled = store.isAudioAutoReadEnabled(),
            audioSpeechRate = store.getAudioSpeechRate(),
            voiceLanguageTag = store.getVoiceInputLanguageTag()
        )
    }

    fun persistState(store: LocalSettingsStore?, state: SmartActionLauncherState) {
        if (store == null) return
        store.saveSmartActionLastType(state.lastUsedAction.name)
        if (state.selectedAppPackage.isNotBlank()) {
            store.saveSmartLauncherApp(
                packageName = state.selectedAppPackage,
                displayName = state.selectedAppLabel,
                activityName = state.selectedAppActivity
            )
        } else {
            store.clearSmartLauncherApp()
        }
        store.setAudioAutoReadEnabled(state.audioAutoReadEnabled)
        store.setAudioSpeechRate(state.audioSpeechRate)
        store.setVoiceInputLanguageTag(state.voiceLanguageTag)
    }

    fun resolveMainTapDispatch(
        state: SmartActionLauncherState,
        isSavedAppInstalled: Boolean
    ): SmartMainButtonDispatch = when (state.lastUsedAction) {
        SmartActionType.NONE -> SmartMainButtonDispatch.OPEN_DROPDOWN
        SmartActionType.ATTACHMENT -> SmartMainButtonDispatch.OPEN_ATTACHMENT_PICKER
        SmartActionType.AUDIO -> SmartMainButtonDispatch.OPEN_AUDIO_OPTIONS
        SmartActionType.APP_LAUNCHER -> {
            if (state.selectedAppPackage.isNotBlank() && isSavedAppInstalled) {
                SmartMainButtonDispatch.LAUNCH_SAVED_APP
            } else {
                SmartMainButtonDispatch.OPEN_APP_PICKER_MISSING_APP
            }
        }
    }

    fun markActionUsed(
        state: SmartActionLauncherState,
        action: SmartActionType
    ): SmartActionLauncherState = state.copy(lastUsedAction = action)

    fun selectLauncherApp(
        state: SmartActionLauncherState,
        packageName: String,
        appName: String,
        activityName: String = ""
    ): SmartActionLauncherState = state.copy(
        lastUsedAction = SmartActionType.APP_LAUNCHER,
        selectedAppPackage = packageName.trim(),
        selectedAppLabel = appName.trim(),
        selectedAppActivity = activityName.trim()
    )

    fun filterInstalledApps(
        apps: List<InstalledAppEntry>,
        query: String
    ): List<InstalledAppEntry> {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) {
            apps
        } else {
            apps.filter { entry ->
                entry.appName.lowercase().contains(q) ||
                    entry.packageName.lowercase().contains(q)
            }
        }
        return filtered.sortedWith(
            compareBy<InstalledAppEntry>(
                { it.appName.lowercase() },
                { it.packageName.lowercase() }
            )
        )
    }

    fun isLaunchDebounced(
        nowMs: Long,
        lastLaunchMs: Long,
        minIntervalMs: Long = 900L
    ): Boolean {
        if (lastLaunchMs <= 0L) return false
        return (nowMs - lastLaunchMs) in 0L until minIntervalMs
    }
}

/**
 * Output coordinates and adaptive sizing for an upward-opening popup anchored strictly above
 * the Smart Action button inside the AI input bar.
 */
data class AboveAnchorPlacement(
    val x: Int,
    val y: Int,
    val availableHeightAbovePx: Int,
    val caretCenterXInPopupPx: Int,
    val isCompactLayout: Boolean
)

/**
 * Pure positioning calculator ensuring the Smart Action dropdown ALWAYS opens strictly ABOVE
 * the AI input bar, stays within horizontal/vertical screen bounds, never overlaps the input
 * bar or Send button, and adapts cleanly when the keyboard shrinks vertical headroom.
 */
object AboveAnchorPositionCalculator {

    fun calculate(
        anchorLeft: Int,
        anchorTop: Int,
        anchorWidth: Int,
        windowWidth: Int,
        windowHeight: Int,
        popupWidth: Int,
        popupHeight: Int,
        gapPx: Int,
        horizontalMarginPx: Int,
        topSafeMarginPx: Int,
        compactHeightThresholdPx: Int = 620
    ): AboveAnchorPlacement {
        val safeWindowW = windowWidth.coerceAtLeast(1)
        val safePopupW = popupWidth.coerceAtMost((safeWindowW - horizontalMarginPx * 2).coerceAtLeast(1))
        val safeTop = topSafeMarginPx.coerceAtLeast(0)
        val safeGap = gapPx.coerceAtLeast(0)

        // Vertical headroom strictly above the Smart Action button's top edge
        val rawAvailableAbove = (anchorTop - safeTop - safeGap).coerceAtLeast(0)
        val effectiveHeight = popupHeight.coerceAtLeast(1)
            .coerceAtMost(rawAvailableAbove.coerceAtLeast(1))

        // Bottom of popup sits at (anchorTop - safeGap), expanding upward — NEVER below anchorTop!
        val desiredY = anchorTop - effectiveHeight - safeGap
        val clampedY = desiredY.coerceAtLeast(safeTop)

        // Left-align with Smart Action button, clamped safely inside horizontal screen margins
        val maxX = (safeWindowW - safePopupW - horizontalMarginPx).coerceAtLeast(horizontalMarginPx)
        val clampedX = anchorLeft.coerceIn(horizontalMarginPx, maxX)

        // Downward pointer triangle aligns horizontally with the center of the Smart Action button
        val anchorCenterX = anchorLeft + (anchorWidth / 2)
        val caretMargin = 28.coerceAtMost((safePopupW / 4).coerceAtLeast(8))
        val caretX = (anchorCenterX - clampedX).coerceIn(caretMargin, (safePopupW - caretMargin).coerceAtLeast(caretMargin))

        return AboveAnchorPlacement(
            x = clampedX,
            y = clampedY,
            availableHeightAbovePx = rawAvailableAbove,
            caretCenterXInPopupPx = caretX,
            isCompactLayout = rawAvailableAbove < compactHeightThresholdPx
        )
    }
}

/**
 * Safe Android PackageManager integration for discovering launchable applications, loading icons,
 * verifying installation state, and launching selected apps on explicit user action.
 */
object AppLauncherManager {

    fun loadLaunchableApps(context: Context, iconSizePx: Int = 96): List<InstalledAppEntry> {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved: List<ResolveInfo> = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
        }.getOrDefault(emptyList())

        val seenPackages = LinkedHashSet<String>()
        val entries = mutableListOf<InstalledAppEntry>()
        for (info in resolved) {
            val actInfo = info.activityInfo ?: continue
            val pkg = actInfo.packageName ?: continue
            if (pkg == selfPkg || !actInfo.exported) continue
            if (!seenPackages.add(pkg)) continue

            val label = runCatching {
                info.loadLabel(pm)?.toString()?.trim().orEmpty()
            }.getOrDefault("").ifBlank { pkg }

            val iconBmp = runCatching {
                val drawable = info.loadIcon(pm)
                drawableToBoundedBitmap(drawable, iconSizePx)
            }.getOrNull()

            entries.add(
                InstalledAppEntry(
                    packageName = pkg,
                    appName = label,
                    activityName = actInfo.name.orEmpty(),
                    iconBitmap = iconBmp
                )
            )
        }
        return entries.sortedWith(
            compareBy<InstalledAppEntry>(
                { it.appName.lowercase() },
                { it.packageName.lowercase() }
            )
        )
    }

    fun isAppLaunchable(context: Context, packageName: String): Boolean {
        val pkg = packageName.trim()
        if (pkg.isBlank()) return false
        return runCatching {
            val pm = context.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(pkg, 0)
            }
            if (!appInfo.enabled) return false
            pm.getLaunchIntentForPackage(pkg) != null
        }.getOrDefault(false)
    }

    fun loadAppIconBitmap(context: Context, packageName: String, iconSizePx: Int = 96): Bitmap? {
        val pkg = packageName.trim()
        if (pkg.isBlank()) return null
        return runCatching {
            val drawable = context.packageManager.getApplicationIcon(pkg)
            drawableToBoundedBitmap(drawable, iconSizePx)
        }.getOrNull()
    }

    fun launchApp(
        context: Context,
        packageName: String,
        displayName: String = "",
        activityName: String = ""
    ): Result<Unit> {
        val pkg = packageName.trim()
        val prettyName = displayName.ifBlank { pkg.ifBlank { "Selected app" } }
        if (pkg.isBlank()) {
            return Result.failure(IllegalStateException("No application selected to launch."))
        }
        return runCatching {
            val pm = context.packageManager
            val launchIntent = pm.getLaunchIntentForPackage(pkg)
                ?: if (activityName.isNotBlank()) {
                    Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_LAUNCHER)
                        component = ComponentName(pkg, activityName)
                    }
                } else {
                    null
                }
                ?: throw IllegalStateException("$prettyName is not installed or cannot be launched.")

            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = { err ->
                Result.failure(
                    IllegalStateException(
                        err.message ?: "Unable to launch $prettyName on this device."
                    )
                )
            }
        )
    }

    private fun drawableToBoundedBitmap(drawable: Drawable?, maxSizePx: Int): Bitmap? {
        if (drawable == null || maxSizePx <= 0) return null
        if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
            val src = drawable.bitmap
            if (src.width <= maxSizePx && src.height <= maxSizePx) {
                return src
            }
            return Bitmap.createScaledBitmap(src, maxSizePx, maxSizePx, true)
        }
        val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
        val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: maxSizePx
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
