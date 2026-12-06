package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartActionLauncherTest {

    @Test
    fun dropdownAlwaysOpensStrictlyAboveInputBarWithCorrectCaretAlignment() {
        val anchorLeft = 36
        val anchorTop = 1720
        val anchorWidth = 216
        val popupWidth = 760
        val popupHeight = 540
        val gapPx = 18

        val placement = AboveAnchorPositionCalculator.calculate(
            anchorLeft = anchorLeft,
            anchorTop = anchorTop,
            anchorWidth = anchorWidth,
            windowWidth = 1080,
            windowHeight = 2400,
            popupWidth = popupWidth,
            popupHeight = popupHeight,
            gapPx = gapPx,
            horizontalMarginPx = 32,
            topSafeMarginPx = 120
        )

        // Bottom edge of dropdown MUST sit strictly above the input bar with gapPx clearance
        assertEquals(anchorTop - popupHeight - gapPx, placement.y)
        assertTrue(
            "Dropdown bottom (${placement.y + popupHeight}) must never touch or overlap anchorTop ($anchorTop)",
            placement.y + popupHeight <= anchorTop - gapPx
        )
        // Left-aligned with Smart Action button
        assertEquals(anchorLeft, placement.x)
        // Caret points directly to center of Smart Action button
        assertEquals((anchorLeft + anchorWidth / 2) - placement.x, placement.caretCenterXInPopupPx)
        assertFalse(placement.isCompactLayout)
    }

    @Test
    fun dropdownAdaptsGracefullyWhenKeyboardShrinksSpaceAboveInputBar() {
        val anchorTop = 700
        val topSafe = 120
        val gapPx = 16
        val popupHeight = 640

        val placement = AboveAnchorPositionCalculator.calculate(
            anchorLeft = 24,
            anchorTop = anchorTop,
            anchorWidth = 200,
            windowWidth = 1080,
            windowHeight = 2400,
            popupWidth = 740,
            popupHeight = popupHeight,
            gapPx = gapPx,
            horizontalMarginPx = 30,
            topSafeMarginPx = topSafe
        )

        val expectedAvailable = anchorTop - topSafe - gapPx
        assertEquals(expectedAvailable, placement.availableHeightAbovePx)
        assertTrue("Expected compact layout when keyboard shrinks vertical headroom", placement.isCompactLayout)
        assertEquals(topSafe, placement.y)
        assertTrue(
            "Clamped dropdown must stay within top safe margin and strictly above input bar",
            placement.y >= topSafe && placement.y + placement.availableHeightAbovePx <= anchorTop - gapPx
        )
        // Clamped to horizontalMarginPx when anchorLeft < horizontalMarginPx
        assertEquals(30, placement.x)
    }

    @Test
    fun dropdownClampsHorizontallyOnNarrowScreensWithoutOverflow() {
        val placement = AboveAnchorPositionCalculator.calculate(
            anchorLeft = 400,
            anchorTop = 1400,
            anchorWidth = 180,
            windowWidth = 720,
            windowHeight = 1600,
            popupWidth = 620,
            popupHeight = 420,
            gapPx = 12,
            horizontalMarginPx = 24,
            topSafeMarginPx = 80
        )

        assertTrue("Popup must not overflow right screen boundary", placement.x + 620 <= 720 - 24)
        assertTrue("Popup must not overflow left screen boundary", placement.x >= 24)
        assertTrue("Caret must remain safely inside popup width", placement.caretCenterXInPopupPx in 28..(620 - 28))
    }

    @Test
    fun smartSwitchStateTransitionsAndUninstalledAppFallbackWorkCorrectly() {
        // Default NONE state opens dropdown on main icon tap
        val initial = SmartActionLauncherState()
        assertEquals(
            SmartMainButtonDispatch.OPEN_DROPDOWN,
            AdaptiveQuickActionManager.resolveMainTapDispatch(initial, isSavedAppInstalled = false)
        )

        // Switching to Attachment remembers ATTACHMENT and dispatches file picker directly
        val afterAttach = AdaptiveQuickActionManager.markActionUsed(initial, SmartActionType.ATTACHMENT)
        assertEquals(SmartActionType.ATTACHMENT, afterAttach.lastUsedAction)
        assertEquals(
            SmartMainButtonDispatch.OPEN_ATTACHMENT_PICKER,
            AdaptiveQuickActionManager.resolveMainTapDispatch(afterAttach, isSavedAppInstalled = false)
        )

        // Switching to Audio remembers AUDIO and dispatches Audio Options directly
        val afterAudio = AdaptiveQuickActionManager.markActionUsed(afterAttach, SmartActionType.AUDIO)
        assertEquals(SmartActionType.AUDIO, afterAudio.lastUsedAction)
        assertEquals(
            SmartMainButtonDispatch.OPEN_AUDIO_OPTIONS,
            AdaptiveQuickActionManager.resolveMainTapDispatch(afterAudio, isSavedAppInstalled = false)
        )

        // Selecting an app remembers package/label and dispatches LAUNCH_SAVED_APP when installed
        val afterApp = AdaptiveQuickActionManager.selectLauncherApp(
            state = afterAudio,
            packageName = "com.android.chrome",
            appName = "Chrome",
            activityName = "com.google.android.apps.chrome.Main"
        )
        assertEquals(SmartActionType.APP_LAUNCHER, afterApp.lastUsedAction)
        assertEquals("com.android.chrome", afterApp.selectedAppPackage)
        assertEquals("Chrome", afterApp.selectedAppLabel)
        assertEquals(
            SmartMainButtonDispatch.LAUNCH_SAVED_APP,
            AdaptiveQuickActionManager.resolveMainTapDispatch(afterApp, isSavedAppInstalled = true)
        )

        // If Chrome is later uninstalled, main tap gracefully falls back to App Picker
        assertEquals(
            SmartMainButtonDispatch.OPEN_APP_PICKER_MISSING_APP,
            AdaptiveQuickActionManager.resolveMainTapDispatch(afterApp, isSavedAppInstalled = false)
        )
    }

    @Test
    fun storageParsingDebounceAndAppSearchFilterBehaveSafely() {
        assertEquals(SmartActionType.ATTACHMENT, SmartActionType.fromStorageName("attachment"))
        assertEquals(SmartActionType.AUDIO, SmartActionType.fromStorageName("AUDIO"))
        assertEquals(SmartActionType.APP_LAUNCHER, SmartActionType.fromStorageName("APP_LAUNCHER"))
        assertEquals(SmartActionType.NONE, SmartActionType.fromStorageName("invalid_value"))
        assertEquals(SmartActionType.NONE, SmartActionType.fromStorageName(null))

        assertFalse(AdaptiveQuickActionManager.isLaunchDebounced(nowMs = 1000L, lastLaunchMs = 0L))
        assertTrue(AdaptiveQuickActionManager.isLaunchDebounced(nowMs = 1500L, lastLaunchMs = 1000L))
        assertFalse(AdaptiveQuickActionManager.isLaunchDebounced(nowMs = 2000L, lastLaunchMs = 1000L))

        val apps = listOf(
            InstalledAppEntry("com.whatsapp", "WhatsApp"),
            InstalledAppEntry("com.android.chrome", "Chrome"),
            InstalledAppEntry("com.google.android.apps.docs", "Google Drive")
        )
        val sortedAll = AdaptiveQuickActionManager.filterInstalledApps(apps, "")
        assertEquals(listOf("Chrome", "Google Drive", "WhatsApp"), sortedAll.map { it.appName })

        val byName = AdaptiveQuickActionManager.filterInstalledApps(apps, "chr")
        assertEquals(listOf("Chrome"), byName.map { it.appName })

        val byPkg = AdaptiveQuickActionManager.filterInstalledApps(apps, "docs")
        assertEquals(listOf("Google Drive"), byPkg.map { it.appName })
    }
}
