package com.example.shortcuts

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.data.LocalUserDataStore
import com.example.widget.WidgetDeepLink

/**
 * Android Quick Settings Notification Shade Tile ("eCourts Quick").
 * Opens the Quick Command Palette, runs the user's #1 enabled shortcut,
 * or triggers Instant AI Voice Query directly from the notification shade.
 */
class ECourtsQuickSettingsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTilePresentation()
    }

    override fun onTileAdded() {
        super.onTileAdded()
        refreshTilePresentation()
    }

    override fun onClick() {
        super.onClick()
        val launch = Runnable {
            val intent = resolveTileLaunchIntent()
            launchFromQuickSettings(intent)
        }
        if (isLocked) {
            unlockAndRun(launch)
        } else {
            launch.run()
        }
    }

    private fun refreshTilePresentation() {
        val tile = qsTile ?: return
        val (modeRaw, topShortcut) = runCatching {
            LocalUserDataStore(applicationContext).loadQuickTileSnapshot()
        }.getOrDefault("COMMAND_PALETTE" to null)
        val mode = QuickSettingsTileMode.entries.firstOrNull { it.name == modeRaw }
            ?: QuickSettingsTileMode.COMMAND_PALETTE

        tile.state = Tile.STATE_ACTIVE
        tile.label = "eCourts Quick"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when (mode) {
                QuickSettingsTileMode.COMMAND_PALETTE -> "Command Palette"
                QuickSettingsTileMode.AI_VOICE -> "AI Voice Query"
                QuickSettingsTileMode.TOP_SHORTCUT -> topShortcut?.shortLauncherLabel() ?: "Quick Launch"
            }
        }
        tile.updateTile()
    }

    private fun resolveTileLaunchIntent(): Intent {
        val (modeRaw, topShortcut) = runCatching {
            LocalUserDataStore(applicationContext).loadQuickTileSnapshot()
        }.getOrDefault("COMMAND_PALETTE" to null)
        val mode = QuickSettingsTileMode.entries.firstOrNull { it.name == modeRaw }
            ?: QuickSettingsTileMode.COMMAND_PALETTE

        return when (mode) {
            QuickSettingsTileMode.COMMAND_PALETTE ->
                WidgetDeepLink.buildCommandPaletteLaunchIntent(applicationContext)

            QuickSettingsTileMode.AI_VOICE ->
                WidgetDeepLink.buildLaunchIntent(
                    context = applicationContext,
                    action = WidgetDeepLink.ACTION_OPEN_AI_VOICE
                )

            QuickSettingsTileMode.TOP_SHORTCUT ->
                if (topShortcut != null) {
                    WidgetDeepLink.buildShortcutLaunchIntent(applicationContext, topShortcut)
                } else {
                    WidgetDeepLink.buildCommandPaletteLaunchIntent(applicationContext)
                }
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun launchFromQuickSettings(intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                applicationContext,
                QUICK_TILE_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    companion object {
        private const val QUICK_TILE_REQUEST_CODE = 42001
    }
}
