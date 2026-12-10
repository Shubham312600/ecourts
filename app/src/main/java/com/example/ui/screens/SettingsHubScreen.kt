package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContactMail
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AiPersonaStyle
import com.example.data.AppCustomizationConfig
import com.example.data.AppCustomizationEngine
import com.example.data.AppTab
import com.example.data.AutoHearingAlarmConfig
import com.example.data.CaseSearchMode
import com.example.data.CourtTier
import com.example.data.DrawerDestination
import com.example.data.DrawerPreset
import com.example.data.DriveConnectionState
import com.example.data.SettingsSection
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.data.formatReminderTime12h
import com.example.shortcuts.QuickSettingsTileMode
import com.example.ui.components.JudicialGoogleDriveIcon
import com.example.ui.components.JudicialGradientButton
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen

internal fun drawerIconFor(dest: DrawerDestination): ImageVector = when (dest) {
    DrawerDestination.SHORTCUT_MANAGER -> Icons.Filled.Bolt
    DrawerDestination.AI_MEMORY -> Icons.Filled.Psychology
    DrawerDestination.APP_SCRIPTS -> Icons.Filled.Extension
    DrawerDestination.LAW_CONVERTER -> Icons.Filled.Balance
    DrawerDestination.LEGAL_DRAFTING -> Icons.Filled.Description
    DrawerDestination.LIMITATION_CALCULATOR -> Icons.Filled.Calculate
    DrawerDestination.IMPORT -> Icons.Filled.CloudDownload
    DrawerDestination.EXPORT -> Icons.Filled.CloudUpload
    DrawerDestination.SETTINGS -> Icons.Filled.Settings
    DrawerDestination.PERSONALIZE -> Icons.Filled.Palette
    DrawerDestination.COURT_COMPLEX_LOCATOR -> Icons.Filled.LocationOn
    DrawerDestination.HELP -> Icons.AutoMirrored.Filled.HelpOutline
    DrawerDestination.PRIVACY_POLICY -> Icons.Filled.Policy
    DrawerDestination.DISCLAIMER -> Icons.Filled.Info
    DrawerDestination.CONTACT_US -> Icons.Filled.ContactMail
    DrawerDestination.MORE -> Icons.Filled.Apps
}

private fun sectionIconFor(section: SettingsSection): ImageVector = when (section) {
    SettingsSection.AI_CHAT -> Icons.Filled.AutoAwesome
    SettingsSection.CASE_STATUS -> Icons.Filled.Balance
    SettingsSection.CAUSE_LIST -> Icons.Filled.EventNote
    SettingsSection.MY_CASES -> Icons.Filled.BusinessCenter
    SettingsSection.SIDEBAR_DRAWER -> Icons.Filled.Menu
    SettingsSection.DRIVE_AND_VAULT -> Icons.Filled.CloudDone
    SettingsSection.ALARMS_AND_WIDGETS -> Icons.Filled.Alarm
    SettingsSection.SMART_SHORTCUTS -> Icons.Filled.Bolt
    SettingsSection.THEME_AND_DISPLAY -> Icons.Filled.Palette
    SettingsSection.SCRIPTS_MEMORY_DEV -> Icons.Filled.Extension
}

private fun sectionAccentFor(section: SettingsSection): Color = when (section) {
    SettingsSection.AI_CHAT -> CyanHighlight
    SettingsSection.CASE_STATUS -> RoyalBlue
    SettingsSection.CAUSE_LIST -> Color(0xFF0EA5E9)
    SettingsSection.MY_CASES -> GoldAccent
    SettingsSection.SIDEBAR_DRAWER -> Color(0xFF7C3AED)
    SettingsSection.DRIVE_AND_VAULT -> SuccessGreen
    SettingsSection.ALARMS_AND_WIDGETS -> Color(0xFFF59E0B)
    SettingsSection.SMART_SHORTCUTS -> GoldAccent
    SettingsSection.THEME_AND_DISPLAY -> Color(0xFFEC4899)
    SettingsSection.SCRIPTS_MEMORY_DEV -> Color(0xFF14B8A6)
}

private data class SearchableToggleEntry(
    val title: String,
    val subtitle: String,
    val section: SettingsSection,
    val keywords: String,
    val checked: Boolean? = null,
    val onToggle: ((Boolean) -> Unit)? = null
)

@Composable
fun SettingsHubScreen(
    activeSection: SettingsSection?,
    onSelectSection: (SettingsSection?) -> Unit,
    preferences: UserPreferences,
    userEmail: String?,
    activeAiEngineLabel: String,
    hasPersonalGeminiApiKey: Boolean,
    maskedPersonalGeminiApiKey: String,
    isTestingAiConnection: Boolean,
    aiConnectionTestResult: String?,
    driveState: DriveConnectionState,
    autoHearingAlarmConfig: AutoHearingAlarmConfig,
    readingFontScale: Float,
    courtroomLowGlareMode: Boolean,
    appConfig: AppCustomizationConfig,
    settingsCloudSynced: Boolean,
    memoriesCount: Int,
    activeScriptsCount: Int,
    totalScriptsCount: Int,
    onUpdateAppConfig: ((AppCustomizationConfig) -> AppCustomizationConfig) -> Unit,
    onToggleCourtTierSync: (CourtTier, Boolean) -> Unit = { _, _ -> },
    onToggleMainTab: (AppTab, Boolean) -> Unit,
    onToggleSearchMode: (CaseSearchMode, Boolean) -> Unit,
    onToggleDrawerItem: (DrawerDestination, Boolean) -> Unit,
    onMoveDrawerItem: (DrawerDestination, Int) -> Unit,
    onApplyDrawerPreset: (DrawerPreset) -> Unit,
    onToggleMinimalMode: (Boolean) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
    onResetAllSettings: () -> Unit,
    onUpdateAutoHearingAlarmConfig: (AutoHearingAlarmConfig) -> Unit,
    onUpdateReadingFontScale: (Float) -> Unit,
    onToggleCourtroomLowGlare: (Boolean) -> Unit,
    onRefreshWidgets: () -> Unit,
    onShowWhatsNewV2: () -> Unit,
    onConnectGoogleDrive: () -> Unit,
    onDisconnectGoogleDrive: () -> Unit,
    onPickCaseVaultFolder: () -> Unit,
    onResetCaseVaultFolder: () -> Unit,
    onSavePreferences: (UserPreferences) -> Unit,
    onSavePersonalGeminiApiKey: (String) -> Unit,
    onClearPersonalGeminiApiKey: () -> Unit,
    onTestAiConnection: () -> Unit,
    onSignOut: () -> Unit,
    onOpenDrawerDestination: (DrawerDestination) -> Unit,
    activeShortcutsCount: Int = 0,
    onOpenCommandPalette: () -> Unit = {},
    onSyncShortcutsCloudNow: () -> Unit = {}
) {
    if (activeSection == null) {
        SettingsCategoryHubBody(
            preferences = preferences,
            userEmail = userEmail,
            driveState = driveState,
            autoHearingAlarmConfig = autoHearingAlarmConfig,
            courtroomLowGlareMode = courtroomLowGlareMode,
            appConfig = appConfig,
            settingsCloudSynced = settingsCloudSynced,
            memoriesCount = memoriesCount,
            activeScriptsCount = activeScriptsCount,
            totalScriptsCount = totalScriptsCount,
            activeShortcutsCount = activeShortcutsCount,
            onSelectSection = onSelectSection,
            onUpdateAppConfig = onUpdateAppConfig,
            onToggleCourtTierSync = onToggleCourtTierSync,
            onToggleMainTab = onToggleMainTab,
            onToggleSearchMode = onToggleSearchMode,
            onToggleDrawerItem = onToggleDrawerItem,
            onToggleMinimalMode = onToggleMinimalMode,
            onResetAllSettings = onResetAllSettings,
            onUpdateAutoHearingAlarmConfig = onUpdateAutoHearingAlarmConfig,
            onToggleCourtroomLowGlare = onToggleCourtroomLowGlare,
            onSavePreferences = onSavePreferences,
            onShowWhatsNewV2 = onShowWhatsNewV2,
            onSignOut = onSignOut,
            onOpenDrawerDestination = onOpenDrawerDestination
        )
    } else {
        SettingsSectionDetailBody(
            section = activeSection,
            preferences = preferences,
            activeAiEngineLabel = activeAiEngineLabel,
            hasPersonalGeminiApiKey = hasPersonalGeminiApiKey,
            maskedPersonalGeminiApiKey = maskedPersonalGeminiApiKey,
            isTestingAiConnection = isTestingAiConnection,
            aiConnectionTestResult = aiConnectionTestResult,
            driveState = driveState,
            autoHearingAlarmConfig = autoHearingAlarmConfig,
            readingFontScale = readingFontScale,
            courtroomLowGlareMode = courtroomLowGlareMode,
            appConfig = appConfig,
            memoriesCount = memoriesCount,
            activeScriptsCount = activeScriptsCount,
            totalScriptsCount = totalScriptsCount,
            activeShortcutsCount = activeShortcutsCount,
            onUpdateAppConfig = onUpdateAppConfig,
            onToggleCourtTierSync = onToggleCourtTierSync,
            onToggleMainTab = onToggleMainTab,
            onToggleSearchMode = onToggleSearchMode,
            onToggleDrawerItem = onToggleDrawerItem,
            onMoveDrawerItem = onMoveDrawerItem,
            onApplyDrawerPreset = onApplyDrawerPreset,
            onResetSection = onResetSection,
            onUpdateAutoHearingAlarmConfig = onUpdateAutoHearingAlarmConfig,
            onUpdateReadingFontScale = onUpdateReadingFontScale,
            onToggleCourtroomLowGlare = onToggleCourtroomLowGlare,
            onRefreshWidgets = onRefreshWidgets,
            onConnectGoogleDrive = onConnectGoogleDrive,
            onDisconnectGoogleDrive = onDisconnectGoogleDrive,
            onPickCaseVaultFolder = onPickCaseVaultFolder,
            onResetCaseVaultFolder = onResetCaseVaultFolder,
            onSavePreferences = onSavePreferences,
            onSavePersonalGeminiApiKey = onSavePersonalGeminiApiKey,
            onClearPersonalGeminiApiKey = onClearPersonalGeminiApiKey,
            onTestAiConnection = onTestAiConnection,
            onOpenDrawerDestination = onOpenDrawerDestination,
            onOpenCommandPalette = onOpenCommandPalette,
            onSyncShortcutsCloudNow = onSyncShortcutsCloudNow
        )
    }
}

@Composable
private fun SettingsCategoryHubBody(
    preferences: UserPreferences,
    userEmail: String?,
    driveState: DriveConnectionState,
    autoHearingAlarmConfig: AutoHearingAlarmConfig,
    courtroomLowGlareMode: Boolean,
    appConfig: AppCustomizationConfig,
    settingsCloudSynced: Boolean,
    memoriesCount: Int,
    activeScriptsCount: Int,
    totalScriptsCount: Int,
    activeShortcutsCount: Int,
    onSelectSection: (SettingsSection) -> Unit,
    onUpdateAppConfig: ((AppCustomizationConfig) -> AppCustomizationConfig) -> Unit,
    onToggleCourtTierSync: (CourtTier, Boolean) -> Unit,
    onToggleMainTab: (AppTab, Boolean) -> Unit,
    onToggleSearchMode: (CaseSearchMode, Boolean) -> Unit,
    onToggleDrawerItem: (DrawerDestination, Boolean) -> Unit,
    onToggleMinimalMode: (Boolean) -> Unit,
    onResetAllSettings: () -> Unit,
    onUpdateAutoHearingAlarmConfig: (AutoHearingAlarmConfig) -> Unit,
    onToggleCourtroomLowGlare: (Boolean) -> Unit,
    onSavePreferences: (UserPreferences) -> Unit,
    onShowWhatsNewV2: () -> Unit,
    onSignOut: () -> Unit,
    onOpenDrawerDestination: (DrawerDestination) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var searchQuery by remember { mutableStateOf("") }
    var showResetAllConfirm by remember { mutableStateOf(false) }

    val searchableEntries = remember(appConfig, preferences, autoHearingAlarmConfig, courtroomLowGlareMode) {
        buildList {
            // Per-Court Live Sync Toggles (Priority: District -> Supreme -> High)
            add(
                SearchableToggleEntry(
                    title = "District Courts Live Sync",
                    subtitle = "Enable or pause live eCourts sync for District Courts (Priority 1)",
                    section = SettingsSection.CAUSE_LIST,
                    keywords = "sync district court live ecourts toggle disable pause timeout",
                    checked = appConfig.syncDistrictCourtEnabled,
                    onToggle = { onToggleCourtTierSync(CourtTier.DISTRICT_COURT, it) }
                )
            )
            add(
                SearchableToggleEntry(
                    title = "Supreme Court Live Sync",
                    subtitle = "Enable or pause live sci.gov.in sync for Supreme Court (Priority 2)",
                    section = SettingsSection.CAUSE_LIST,
                    keywords = "sync supreme court sci live toggle disable pause timeout",
                    checked = appConfig.syncSupremeCourtEnabled,
                    onToggle = { onToggleCourtTierSync(CourtTier.SUPREME_COURT, it) }
                )
            )
            add(
                SearchableToggleEntry(
                    title = "High Courts Live Sync",
                    subtitle = "Enable or pause live hcservices sync for High Courts (Priority 3)",
                    section = SettingsSection.CAUSE_LIST,
                    keywords = "sync high court bench hcservices live toggle disable pause timeout",
                    checked = appConfig.syncHighCourtEnabled,
                    onToggle = { onToggleCourtTierSync(CourtTier.HIGH_COURT, it) }
                )
            )
            // Main Tabs
            AppTab.entries.forEach { tab ->
                val sec = when (tab) {
                    AppTab.AI -> SettingsSection.AI_CHAT
                    AppTab.CASE_STATUS -> SettingsSection.CASE_STATUS
                    AppTab.CAUSE_LIST -> SettingsSection.CAUSE_LIST
                    AppTab.MY_CASES -> SettingsSection.MY_CASES
                }
                add(
                    SearchableToggleEntry(
                        title = "Show ${tab.label} Tab",
                        subtitle = "Hide from bottom bar & block AI from opening it",
                        section = sec,
                        keywords = "tab hide show bottom bar ${tab.label} ${tab.name}",
                        checked = AppCustomizationEngine.isTabEnabled(appConfig, tab),
                        onToggle = { onToggleMainTab(tab, it) }
                    )
                )
            }
            // AI Chat
            add(SearchableToggleEntry("AI Judge Animated Banner", "Show interactive AI Judge stage on AI Chat", SettingsSection.AI_CHAT, "judge mascot hero animation ai", appConfig.showAiJudgeBanner) { v -> onUpdateAppConfig { it.copy(showAiJudgeBanner = v) } })
            add(SearchableToggleEntry("Full-Screen AI Chat Button", "1-tap full screen chat toggle button", SettingsSection.AI_CHAT, "full screen expand ai chat", appConfig.showAiFullScreenButton) { v -> onUpdateAppConfig { it.copy(showAiFullScreenButton = v) } })
            add(SearchableToggleEntry("Chat History & New Chat Bar", "Show History, New, Memory & Scripts pills", SettingsSection.AI_CHAT, "history new chat bar pills", appConfig.showAiHistoryControls) { v -> onUpdateAppConfig { it.copy(showAiHistoryControls = v) } })
            add(SearchableToggleEntry("Voice Mic Button", "Show microphone button in AI input bar", SettingsSection.AI_CHAT, "voice mic speak speech", appConfig.showAiVoiceButton) { v -> onUpdateAppConfig { it.copy(showAiVoiceButton = v) } })
            add(SearchableToggleEntry("File Attachment Button", "Attach PDF, Word, Excel or Image in AI Chat", SettingsSection.AI_CHAT, "attach file pdf image excel", appConfig.showAiAttachmentButton) { v -> onUpdateAppConfig { it.copy(showAiAttachmentButton = v) } })
            add(SearchableToggleEntry("AI Quick-Action Chips", "Morning Brief & PR Bond quick action buttons", SettingsSection.AI_CHAT, "quick chips morning brief pr bond", appConfig.quickActionChipsEnabled) { v -> onUpdateAppConfig { it.copy(quickActionChipsEnabled = v) } })
            add(SearchableToggleEntry("Voice Auto-Send", "Automatically send spoken commands", SettingsSection.AI_CHAT, "voice auto send speech", preferences.voiceAutoSend) { v -> onSavePreferences(preferences.copy(voiceAutoSend = v)) })
            add(SearchableToggleEntry("Full Gemini Brain Mode", "Unrestricted general + legal reasoning", SettingsSection.AI_CHAT, "gemini brain mode intelligence", appConfig.fullGeminiBrainMode) { v -> onUpdateAppConfig { it.copy(fullGeminiBrainMode = v) } })
            add(SearchableToggleEntry("Adaptive Long-Term Memory", "Remember your court, style & preferences", SettingsSection.AI_CHAT, "memory brain adaptive", appConfig.adaptiveMemoryEnabled) { v -> onUpdateAppConfig { it.copy(adaptiveMemoryEnabled = v) } })
            add(SearchableToggleEntry("Live Streaming Replies", "Stream AI answers token-by-token", SettingsSection.AI_CHAT, "stream streaming fast", appConfig.streamingResponsesEnabled) { v -> onUpdateAppConfig { it.copy(streamingResponsesEnabled = v) } })

            // All 10 Case Status Modes
            CaseSearchMode.entries.forEach { mode ->
                add(
                    SearchableToggleEntry(
                        title = "Search by ${mode.title}",
                        subtitle = "Show or hide ${mode.title} card in Case Status",
                        section = SettingsSection.CASE_STATUS,
                        keywords = "case status search mode hide ${mode.title} ${mode.name} cnr fir caveat act party advocate filing",
                        checked = AppCustomizationEngine.isSearchModeEnabled(appConfig, mode),
                        onToggle = { onToggleSearchMode(mode, it) }
                    )
                )
            }
            add(SearchableToggleEntry("Case Status Live Portal Button", "Show Official Portal shortcut in Case Status", SettingsSection.CASE_STATUS, "portal webview official case status", appConfig.showCaseStatusLivePortalButton) { v -> onUpdateAppConfig { it.copy(showCaseStatusLivePortalButton = v) } })
            add(SearchableToggleEntry("Clipboard CNR Auto-Detector", "Offer 1-tap lookup when copying a 16-char CNR", SettingsSection.CASE_STATUS, "clipboard cnr detect banner", appConfig.smartClipboardCnrDetector) { v -> onUpdateAppConfig { it.copy(smartClipboardCnrDetector = v) } })

            // Cause List
            add(SearchableToggleEntry("Smart Civil/Criminal Auto-Switch", "Auto-match Civil/Criminal complex & judge", SettingsSection.CAUSE_LIST, "civil criminal auto switch cause list", appConfig.smartCivilCriminalAutoSwitch) { v -> onUpdateAppConfig { it.copy(smartCivilCriminalAutoSwitch = v) } })
            add(SearchableToggleEntry("Cause List Quick Date Chips", "Yesterday / Today / Tomorrow quick buttons", SettingsSection.CAUSE_LIST, "date chips yesterday today tomorrow", appConfig.showCauseListQuickDateChips) { v -> onUpdateAppConfig { it.copy(showCauseListQuickDateChips = v) } })
            add(SearchableToggleEntry("Cause List Inline Search Bar", "Filter fetched cause list rows instantly", SettingsSection.CAUSE_LIST, "inline search filter cause list", appConfig.showCauseListInlineSearch) { v -> onUpdateAppConfig { it.copy(showCauseListInlineSearch = v) } })
            add(SearchableToggleEntry("Cause List AI Brief Button", "Summarize loaded cause list with AI", SettingsSection.CAUSE_LIST, "ai brief summary cause list", appConfig.showCauseListAiBriefButton) { v -> onUpdateAppConfig { it.copy(showCauseListAiBriefButton = v) } })
            add(SearchableToggleEntry("Cause List Live Portal Button", "Show Portal button in Cause List header", SettingsSection.CAUSE_LIST, "portal cause list official", appConfig.showCauseListLivePortalButton) { v -> onUpdateAppConfig { it.copy(showCauseListLivePortalButton = v) } })

            // My Cases
            add(SearchableToggleEntry("My Cases Calendar View", "Show Calendar / My Cases switcher", SettingsSection.MY_CASES, "calendar view switcher my cases", appConfig.showMyCasesCalendarView) { v -> onUpdateAppConfig { it.copy(showMyCasesCalendarView = v) } })
            add(SearchableToggleEntry("Mark Holiday Button", "Allow marking court holidays on calendar", SettingsSection.MY_CASES, "holiday mark edit calendar", appConfig.showMyCasesHolidayManager) { v -> onUpdateAppConfig { it.copy(showMyCasesHolidayManager = v) } })
            add(SearchableToggleEntry("Today's Morning Brief Button", "Show AI Brief button on Today's Docket strip", SettingsSection.MY_CASES, "morning brief docket today", appConfig.showMyCasesMorningBrief) { v -> onUpdateAppConfig { it.copy(showMyCasesMorningBrief = v) } })
            add(SearchableToggleEntry("Advocate Quick Tools Strip", "IPC↔BNS, Draft .docx & Limitation chips", SettingsSection.MY_CASES, "advocate tools strip ipc bns draft limitation", appConfig.showMyCasesAdvocateTools) { v -> onUpdateAppConfig { it.copy(showMyCasesAdvocateTools = v) } })
            add(SearchableToggleEntry("Date / District Grouping Bar", "Show Date Wise / District Wise tabs", SettingsSection.MY_CASES, "group date district wise", appConfig.showMyCasesGroupingToggle) { v -> onUpdateAppConfig { it.copy(showMyCasesGroupingToggle = v) } })
            add(SearchableToggleEntry("Bulk Select & Delete Cases", "Show selection checkboxes & trash action", SettingsSection.MY_CASES, "bulk delete select checkbox", appConfig.showMyCasesBulkActions) { v -> onUpdateAppConfig { it.copy(showMyCasesBulkActions = v) } })

            // Sidebar Drawer items
            DrawerDestination.entries.filter { it != DrawerDestination.SETTINGS }.forEach { dest ->
                add(
                    SearchableToggleEntry(
                        title = "Sidebar: ${dest.title}",
                        subtitle = "Show or hide ${dest.title} in the slide-out drawer",
                        section = SettingsSection.SIDEBAR_DRAWER,
                        keywords = "sidebar slider drawer menu ${dest.title} ${dest.name}",
                        checked = AppCustomizationEngine.isDrawerItemVisible(appConfig, dest),
                        onToggle = { onToggleDrawerItem(dest, it) }
                    )
                )
            }
            add(SearchableToggleEntry("Group Sidebar into Categories", "Show section headers in slide-out menu", SettingsSection.SIDEBAR_DRAWER, "sidebar group category slider", appConfig.drawerGroupedSections) { v -> onUpdateAppConfig { it.copy(drawerGroupedSections = v) } })

            // Alarms, Shortcuts, Glare, Dev, Drive
            add(SearchableToggleEntry("Automatic Hearing Alarms", "Ring before saved court hearings", SettingsSection.ALARMS_AND_WIDGETS, "alarm reminder hearing ring widget", autoHearingAlarmConfig.enabled) { v -> onUpdateAutoHearingAlarmConfig(autoHearingAlarmConfig.copy(enabled = v)) })
            add(SearchableToggleEntry("Floating Shortcut Dock", "Draggable quick-launch speed-dial bubble across workspaces", SettingsSection.SMART_SHORTCUTS, "shortcut floating dock speed dial bubble quick palette", appConfig.floatingShortcutBubbleEnabled) { v -> onUpdateAppConfig { it.copy(floatingShortcutBubbleEnabled = v) } })
            add(SearchableToggleEntry("Firebase Shortcut Cloud Sync", "Back up & sync custom shortcuts across devices", SettingsSection.SMART_SHORTCUTS, "shortcut cloud sync firebase backup presets", appConfig.shortcutCloudSyncEnabled) { v -> onUpdateAppConfig { it.copy(shortcutCloudSyncEnabled = v) } })
            add(SearchableToggleEntry("Android Launcher Top-4 Sync", "Show top 4 active shortcuts on app-icon long-press", SettingsSection.SMART_SHORTCUTS, "shortcut launcher home screen dynamic pin tile", appConfig.launcherShortcutsSyncEnabled) { v -> onUpdateAppConfig { it.copy(launcherShortcutsSyncEnabled = v) } })
            add(SearchableToggleEntry("Courtroom Low-Glare Filter", "Dim bright white PDFs in dark courtrooms", SettingsSection.THEME_AND_DISPLAY, "glare pdf dark theme font reading", courtroomLowGlareMode) { v -> onToggleCourtroomLowGlare(v) })
            add(SearchableToggleEntry("Judicial Animations", "Smooth transitions & animated AI Judge", SettingsSection.THEME_AND_DISPLAY, "animations motion smooth", appConfig.judicialAnimationsEnabled) { v -> onUpdateAppConfig { it.copy(judicialAnimationsEnabled = v) } })
            add(SearchableToggleEntry("App Scripts & Extensions Engine", "Run custom JS scripts & dynamic buttons", SettingsSection.SCRIPTS_MEMORY_DEV, "scripts extensions custom code js", appConfig.appScriptsEngineEnabled) { v -> onUpdateAppConfig { it.copy(appScriptsEngineEnabled = v) } })
            add(SearchableToggleEntry("Developer Mode", "Enable debug telemetry & live HUD", SettingsSection.SCRIPTS_MEMORY_DEV, "developer debug hud telemetry", appConfig.developerModeEnabled) { v -> onUpdateAppConfig { it.copy(developerModeEnabled = v, showLiveDebugHud = if (v) it.showLiveDebugHud else false) } })
            add(SearchableToggleEntry("Google Drive & Local Case Vault", "Connect Drive, Error 403 fix, Vault folder & Import/Export", SettingsSection.DRIVE_AND_VAULT, "google drive backup vault folder import export 403", null, null))
            add(SearchableToggleEntry("Personal Gemini API Key", "Bring your own Gemini key & test AI connection", SettingsSection.SCRIPTS_MEMORY_DEV, "gemini api key test connection", null, null))
        }
    }

    val queryTrimmed = searchQuery.trim().lowercase()
    val filteredSearchResults = remember(queryTrimmed, searchableEntries) {
        if (queryTrimmed.isBlank()) emptyList()
        else searchableEntries.filter { e ->
            e.title.lowercase().contains(queryTrimmed) ||
                e.subtitle.lowercase().contains(queryTrimmed) ||
                e.keywords.lowercase().contains(queryTrimmed) ||
                e.section.title.lowercase().contains(queryTrimmed)
        }
    }

    if (showResetAllConfirm) {
        AlertDialog(
            onDismissRequest = { showResetAllConfirm = false },
            title = { Text("Reset All Settings?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This restores all 4 tabs, all 10 Case Status modes, all UI controls, and the recommended organized Sidebar layout to defaults. Your saved cases, reminders, and Google Drive stay untouched.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetAllConfirm = false
                        onResetAllSettings()
                    }
                ) {
                    Text("Reset All", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Status + Cloud Sync + Reset All Row
        item(key = "settings_hub_top_status") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (settingsCloudSynced) SuccessGreen.copy(alpha = 0.14f) else ecColors.iceSurface,
                    border = BorderStroke(
                        1.dp,
                        if (settingsCloudSynced) SuccessGreen.copy(alpha = 0.55f) else ecColors.cardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (settingsCloudSynced) Icons.Filled.CloudDone else Icons.Filled.CloudQueue,
                            contentDescription = null,
                            tint = if (settingsCloudSynced) SuccessGreen else RoyalBlue,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (settingsCloudSynced) "Synced to Cloud" else "Local + Auto Cloud Sync",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (settingsCloudSynced) SuccessGreen else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                TextButton(
                    onClick = { showResetAllConfirm = true },
                    modifier = Modifier.testTag("settings_reset_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Reset All",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ErrorRed
                    )
                }
            }
        }

        // Fast Cross-Section Toggle Search Bar
        item(key = "settings_hub_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search any toggle (e.g. CNR, Sidebar, Drive, Voice…)") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalBlue)
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RoyalBlue,
                    unfocusedBorderColor = ecColors.cardBorder,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_search_input")
            )
        }

        // If user is searching, show live inline toggles immediately!
        if (queryTrimmed.isNotBlank()) {
            item(key = "settings_search_results") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Matching Controls (${filteredSearchResults.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                        )
                        if (filteredSearchResults.isEmpty()) {
                            Text(
                                text = "No matching setting found for \"$searchQuery\". Try \"CNR\", \"Tab\", \"Sidebar\", \"Drive\", \"Alarm\", or \"Theme\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            filteredSearchResults.forEachIndexed { idx, entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectSection(entry.section) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${entry.section.title} • ${entry.subtitle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    if (entry.checked != null && entry.onToggle != null) {
                                        Switch(
                                            checked = entry.checked,
                                            onCheckedChange = entry.onToggle
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.ChevronRight,
                                            contentDescription = "Open Section",
                                            tint = RoyalBlue
                                        )
                                    }
                                }
                                if (idx < filteredSearchResults.lastIndex) {
                                    HorizontalDivider(color = ecColors.cardBorderSoft)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // One-Tap Minimal Mode Card
            item(key = "settings_minimal_mode_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.2.dp,
                        if (appConfig.minimalModeEnabled) CyanHighlight else ecColors.cardBorder
                    ),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_minimal_mode_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (appConfig.minimalModeEnabled) {
                                    Brush.horizontalGradient(listOf(DeepJudicialNavy, PremiumNavy, Color(0xFF0A388C)))
                                } else {
                                    Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface))
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (appConfig.minimalModeEnabled) CyanHighlight.copy(alpha = 0.22f)
                                        else RoyalBlue.copy(alpha = 0.12f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VisibilityOff,
                                    contentDescription = null,
                                    tint = if (appConfig.minimalModeEnabled) CyanHighlight else RoyalBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "1-Tap Minimal Mode",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (appConfig.minimalModeEnabled) PureWhite else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (appConfig.minimalModeEnabled) {
                                        "Active — turn OFF anytime to restore your exact prior setup"
                                    } else {
                                        "Instantly declutter banners, chips & extra buttons"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (appConfig.minimalModeEnabled) PureWhite.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = appConfig.minimalModeEnabled,
                            onCheckedChange = onToggleMinimalMode,
                            modifier = Modifier.testTag("settings_minimal_mode_switch")
                        )
                    }
                }
            }

            // Per-Court Live Sync Controls Card (District -> Supreme -> High)
            item(key = "settings_court_sync_controls_card") {
                val enabledCount = AppCustomizationEngine.enabledCourtSyncTiers(appConfig).size
                SettingsSectionCard(
                    title = "Court Live Sync Controls ($enabledCount/3 Active)"
                ) {
                    Text(
                        text = "Turn OFF live sync for any court tier you don't need right now to reduce server load and prevent timeouts. Sync priority: District -> Supreme -> High.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = ecColors.cardBorderSoft)
                    SettingsSwitchRow(
                        title = "District Courts Live Sync",
                        subtitle = "Priority 1 • services.ecourts.gov.in (States, Districts, Complexes & Cause Lists)",
                        checked = appConfig.syncDistrictCourtEnabled,
                        onCheckedChange = { onToggleCourtTierSync(CourtTier.DISTRICT_COURT, it) },
                        testTagName = "settings_sync_district_switch"
                    )
                    HorizontalDivider(color = ecColors.cardBorderSoft)
                    SettingsSwitchRow(
                        title = "Supreme Court Live Sync",
                        subtitle = "Priority 2 • sci.gov.in (Diary/Case Status & Supreme Court Cause Lists)",
                        checked = appConfig.syncSupremeCourtEnabled,
                        onCheckedChange = { onToggleCourtTierSync(CourtTier.SUPREME_COURT, it) },
                        testTagName = "settings_sync_supreme_switch"
                    )
                    HorizontalDivider(color = ecColors.cardBorderSoft)
                    SettingsSwitchRow(
                        title = "High Courts Live Sync",
                        subtitle = "Priority 3 • hcservices.ecourts.gov.in (High Courts, Benches & Cause Lists)",
                        checked = appConfig.syncHighCourtEnabled,
                        onCheckedChange = { onToggleCourtTierSync(CourtTier.HIGH_COURT, it) },
                        testTagName = "settings_sync_high_switch"
                    )
                }
            }

            // Section Header: 4 Core App Sections (2x2 Grid)
            item(key = "settings_core_header") {
                Text(
                    text = "4 CORE APP SECTIONS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            item(key = "settings_core_grid_row1") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val aiEnabled = AppCustomizationEngine.isTabEnabled(appConfig, AppTab.AI)
                    val csEnabled = AppCustomizationEngine.isTabEnabled(appConfig, AppTab.CASE_STATUS)
                    val csModesCount = AppCustomizationEngine.visibleSearchModes(appConfig).size
                    SettingsCategoryGridCard(
                        section = SettingsSection.AI_CHAT,
                        badge = if (!aiEnabled) "Tab Hidden" else appConfig.aiPersonaStyle.label,
                        badgeIsWarning = !aiEnabled,
                        onClick = { onSelectSection(SettingsSection.AI_CHAT) },
                        modifier = Modifier.weight(1f)
                    )
                    SettingsCategoryGridCard(
                        section = SettingsSection.CASE_STATUS,
                        badge = if (!csEnabled) "Tab Hidden" else "$csModesCount/${CaseSearchMode.entries.size} modes",
                        badgeIsWarning = !csEnabled,
                        onClick = { onSelectSection(SettingsSection.CASE_STATUS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "settings_core_grid_row2") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val clEnabled = AppCustomizationEngine.isTabEnabled(appConfig, AppTab.CAUSE_LIST)
                    val mcEnabled = AppCustomizationEngine.isTabEnabled(appConfig, AppTab.MY_CASES)
                    SettingsCategoryGridCard(
                        section = SettingsSection.CAUSE_LIST,
                        badge = if (!clEnabled) "Tab Hidden" else if (appConfig.smartCivilCriminalAutoSwitch) "Auto-Switch ON" else "Manual",
                        badgeIsWarning = !clEnabled,
                        onClick = { onSelectSection(SettingsSection.CAUSE_LIST) },
                        modifier = Modifier.weight(1f)
                    )
                    SettingsCategoryGridCard(
                        section = SettingsSection.MY_CASES,
                        badge = if (!mcEnabled) "Tab Hidden" else if (appConfig.showMyCasesCalendarView) "Calendar + List" else "List Only",
                        badgeIsWarning = !mcEnabled,
                        onClick = { onSelectSection(SettingsSection.MY_CASES) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Section Header: 5 Utility & Control Sections
            item(key = "settings_utility_header") {
                Text(
                    text = "SIDEBAR, BACKUP, DISPLAY & POWER TOOLS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }

            val visibleDrawerCount = AppCustomizationEngine.visibleDrawerItems(appConfig).size
            val utilityCards = listOf(
                Triple(
                    SettingsSection.SIDEBAR_DRAWER,
                    "$visibleDrawerCount/${DrawerDestination.entries.size} shown",
                    false
                ),
                Triple(
                    SettingsSection.DRIVE_AND_VAULT,
                    if (driveState.isConnected) "Drive Connected" else "Vault Ready",
                    false
                ),
                Triple(
                    SettingsSection.ALARMS_AND_WIDGETS,
                    if (autoHearingAlarmConfig.enabled) "Alarms ON • 5 Widgets" else "Alarms OFF • 5 Widgets",
                    false
                ),
                Triple(
                    SettingsSection.SMART_SHORTCUTS,
                    "$activeShortcutsCount active • ${if (appConfig.floatingShortcutBubbleEnabled) "Dock ON" else "Dock OFF"}",
                    false
                ),
                Triple(
                    SettingsSection.THEME_AND_DISPLAY,
                    "${preferences.themeEnum.name.lowercase().replaceFirstChar { it.uppercase() }} • ${(readingFontScaleFromConfig(courtroomLowGlareMode))}",
                    false
                ),
                Triple(
                    SettingsSection.SCRIPTS_MEMORY_DEV,
                    "$memoriesCount mem • $activeScriptsCount/$totalScriptsCount scripts",
                    false
                )
            )

            utilityCards.forEach { (section, badge, _) ->
                item(key = "settings_util_${section.name}") {
                    SettingsUtilityRowCard(
                        section = section,
                        badge = badge,
                        onClick = { onSelectSection(section) }
                    )
                }
            }

            // Secondary Tools, Help, Legal & Account (moved neatly from overcrowded Sidebar into Settings!)
            item(key = "settings_support_account_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "HELP, LEGAL & ACCOUNT",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ecColors.isDark) CyanHighlight else RoyalBlue
                        )
                        val infoLinks = listOf(
                            DrawerDestination.HELP,
                            DrawerDestination.PRIVACY_POLICY,
                            DrawerDestination.DISCLAIMER,
                            DrawerDestination.CONTACT_US,
                            DrawerDestination.MORE
                        )
                        infoLinks.forEachIndexed { idx, dest ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenDrawerDestination(dest) }
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = drawerIconFor(dest),
                                        contentDescription = null,
                                        tint = RoyalBlue,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = dest.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (idx < infoLinks.lastIndex) {
                                HorizontalDivider(color = ecColors.cardBorderSoft)
                            }
                        }

                        HorizontalDivider(color = ecColors.cardBorder)

                        OutlinedButton(
                            onClick = onShowWhatsNewV2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.NewReleases, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("What's New in eCourts AI v${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Signed-in Account",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = userEmail?.takeIf { it.isNotBlank() } ?: "Signed-in User",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.55f))
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Sign Out", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun readingFontScaleFromConfig(lowGlare: Boolean): String =
    if (lowGlare) "Low-Glare ON" else "Standard"

@Composable
private fun SettingsCategoryGridCard(
    section: SettingsSection,
    badge: String,
    badgeIsWarning: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ecColors = LocalECourtsColors.current
    val accent = sectionAccentFor(section)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (badgeIsWarning) ErrorRed.copy(alpha = 0.55f) else ecColors.cardBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("settings_section_card_${section.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = sectionIconFor(section),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = section.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = section.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (badgeIsWarning) ErrorRed.copy(alpha = 0.14f) else ecColors.iceSurface,
                border = BorderStroke(
                    0.8.dp,
                    if (badgeIsWarning) ErrorRed.copy(alpha = 0.5f) else ecColors.cardBorderSoft
                )
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (badgeIsWarning) ErrorRed else RoyalBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsUtilityRowCard(
    section: SettingsSection,
    badge: String,
    onClick: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val accent = sectionAccentFor(section)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ecColors.cardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("settings_section_card_${section.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = sectionIconFor(section),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = section.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsSectionDetailBody(
    section: SettingsSection,
    preferences: UserPreferences,
    activeAiEngineLabel: String,
    hasPersonalGeminiApiKey: Boolean,
    maskedPersonalGeminiApiKey: String,
    isTestingAiConnection: Boolean,
    aiConnectionTestResult: String?,
    driveState: DriveConnectionState,
    autoHearingAlarmConfig: AutoHearingAlarmConfig,
    readingFontScale: Float,
    courtroomLowGlareMode: Boolean,
    appConfig: AppCustomizationConfig,
    memoriesCount: Int,
    activeScriptsCount: Int,
    totalScriptsCount: Int,
    activeShortcutsCount: Int,
    onUpdateAppConfig: ((AppCustomizationConfig) -> AppCustomizationConfig) -> Unit,
    onToggleCourtTierSync: (CourtTier, Boolean) -> Unit,
    onToggleMainTab: (AppTab, Boolean) -> Unit,
    onToggleSearchMode: (CaseSearchMode, Boolean) -> Unit,
    onToggleDrawerItem: (DrawerDestination, Boolean) -> Unit,
    onMoveDrawerItem: (DrawerDestination, Int) -> Unit,
    onApplyDrawerPreset: (DrawerPreset) -> Unit,
    onResetSection: (SettingsSection) -> Unit,
    onUpdateAutoHearingAlarmConfig: (AutoHearingAlarmConfig) -> Unit,
    onUpdateReadingFontScale: (Float) -> Unit,
    onToggleCourtroomLowGlare: (Boolean) -> Unit,
    onRefreshWidgets: () -> Unit,
    onConnectGoogleDrive: () -> Unit,
    onDisconnectGoogleDrive: () -> Unit,
    onPickCaseVaultFolder: () -> Unit,
    onResetCaseVaultFolder: () -> Unit,
    onSavePreferences: (UserPreferences) -> Unit,
    onSavePersonalGeminiApiKey: (String) -> Unit,
    onClearPersonalGeminiApiKey: () -> Unit,
    onTestAiConnection: () -> Unit,
    onOpenDrawerDestination: (DrawerDestination) -> Unit,
    onOpenCommandPalette: () -> Unit,
    onSyncShortcutsCloudNow: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section Summary + Per-Section Reset Button
        item(key = "detail_section_banner") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ecColors.iceSurface,
                border = BorderStroke(1.dp, ecColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = section.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                        )
                        Text(
                            text = section.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { onResetSection(section) },
                        modifier = Modifier.testTag("settings_reset_section_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset", fontWeight = FontWeight.Bold, color = RoyalBlue)
                    }
                }
            }
        }

        when (section) {
            SettingsSection.AI_CHAT -> {
                item(key = "sec_ai_tab") {
                    SettingsSectionCard(title = "Tab Visibility") {
                        SettingsSwitchRow(
                            title = "Show AI Chat Tab",
                            subtitle = "Turning OFF removes AI from bottom bar and blocks AI navigation",
                            checked = AppCustomizationEngine.isTabEnabled(appConfig, AppTab.AI),
                            enabled = AppCustomizationEngine.canHideTab(appConfig, AppTab.AI),
                            onCheckedChange = { onToggleMainTab(AppTab.AI, it) }
                        )
                    }
                }
                item(key = "sec_ai_ui") {
                    SettingsSectionCard(title = "Show / Hide AI Chat Controls") {
                        SettingsSwitchRow("Animated AI Judge Banner", "Show interactive AI Judge strip & expandable hero", appConfig.showAiJudgeBanner) { v -> onUpdateAppConfig { it.copy(showAiJudgeBanner = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Full-Screen Chat Button", "Show 1-tap Full-Screen expand icon on AI screen", appConfig.showAiFullScreenButton) { v -> onUpdateAppConfig { it.copy(showAiFullScreenButton = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("History, New Chat & Brain Bar", "Show Chat History, New, Memory & Scripts pills", appConfig.showAiHistoryControls) { v -> onUpdateAppConfig { it.copy(showAiHistoryControls = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Voice Microphone Button", "Show Mic button in the AI composer bar", appConfig.showAiVoiceButton) { v -> onUpdateAppConfig { it.copy(showAiVoiceButton = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("File Attachment Button", "Show Attach PDF / Image / Excel button", appConfig.showAiAttachmentButton) { v -> onUpdateAppConfig { it.copy(showAiAttachmentButton = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Quick-Action Prompt Chips", "Show Morning Brief & 1-Tap PR Bond chips", appConfig.quickActionChipsEnabled) { v -> onUpdateAppConfig { it.copy(quickActionChipsEnabled = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Compact Chat Bubbles", "Tighter spacing to see more messages at once", appConfig.compactChatBubbles) { v -> onUpdateAppConfig { it.copy(compactChatBubbles = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Rich Tables & Highlights", "Color-coded statutory cards & Markdown tables", appConfig.richAiTablesAndColorsEnabled) { v -> onUpdateAppConfig { it.copy(richAiTablesAndColorsEnabled = v) } }
                    }
                }
                item(key = "sec_ai_brain") {
                    SettingsSectionCard(title = "Gemini Brain & Voice Behavior") {
                        Text(
                            text = "AI Response Persona",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AiPersonaStyle.entries.forEach { style ->
                                val selected = appConfig.aiPersonaStyle == style
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) RoyalBlue else ecColors.iceSurface,
                                    border = BorderStroke(1.dp, if (selected) CyanHighlight else ecColors.cardBorder),
                                    modifier = Modifier.clickable {
                                        onUpdateAppConfig { it.copy(aiPersonaStyle = style) }
                                    }
                                ) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Full Gemini Brain Mode", "Answer any legal, drafting, or general question", appConfig.fullGeminiBrainMode) { v -> onUpdateAppConfig { it.copy(fullGeminiBrainMode = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Adaptive Long-Term Memory", "Remember your court, style & chamber facts", appConfig.adaptiveMemoryEnabled) { v -> onUpdateAppConfig { it.copy(adaptiveMemoryEnabled = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Auto-Learn Preferences", "Save preferences automatically from chat", appConfig.autoLearnPreferences) { v -> onUpdateAppConfig { it.copy(autoLearnPreferences = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Live Streaming Replies", "Stream answers in real time as Gemini writes", appConfig.streamingResponsesEnabled) { v -> onUpdateAppConfig { it.copy(streamingResponsesEnabled = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Auto-Save Chat History", "Persist all conversations across sessions", appConfig.autoSaveChatHistory) { v -> onUpdateAppConfig { it.copy(autoSaveChatHistory = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Inline DOCX & PDF Preview", "Preview generated Word/PDF drafts inside chat", appConfig.inlineDocxPdfPreviewEnabled) { v -> onUpdateAppConfig { it.copy(inlineDocxPdfPreviewEnabled = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Voice Auto-Send", "Automatically submit voice commands after speaking", preferences.voiceAutoSend) { v -> onSavePreferences(preferences.copy(voiceAutoSend = v)) }
                    }
                }
            }

            SettingsSection.CASE_STATUS -> {
                item(key = "sec_cs_court_sync") {
                    SettingsSectionCard(title = "Court Live Sync Toggles (Priority Order)") {
                        SettingsSwitchRow("District Courts Live Sync", "Enable live District Court sync (Priority 1)", appConfig.syncDistrictCourtEnabled) { onToggleCourtTierSync(CourtTier.DISTRICT_COURT, it) }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Supreme Court Live Sync", "Enable live Supreme Court sync (Priority 2)", appConfig.syncSupremeCourtEnabled) { onToggleCourtTierSync(CourtTier.SUPREME_COURT, it) }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("High Courts Live Sync", "Enable live High Court & Bench sync (Priority 3)", appConfig.syncHighCourtEnabled) { onToggleCourtTierSync(CourtTier.HIGH_COURT, it) }
                    }
                }
                item(key = "sec_cs_tab") {
                    SettingsSectionCard(title = "Tab & Controls Visibility") {
                        SettingsSwitchRow(
                            title = "Show Case Status Tab",
                            subtitle = "Turning OFF removes Case Status from bottom bar and blocks AI from opening it",
                            checked = AppCustomizationEngine.isTabEnabled(appConfig, AppTab.CASE_STATUS),
                            enabled = AppCustomizationEngine.canHideTab(appConfig, AppTab.CASE_STATUS),
                            onCheckedChange = { onToggleMainTab(AppTab.CASE_STATUS, it) }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Show Official Portal Button", "Show the Portal shortcut in Case Status header", appConfig.showCaseStatusLivePortalButton) { v -> onUpdateAppConfig { it.copy(showCaseStatusLivePortalButton = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Clipboard CNR Auto-Detector", "Offer 1-tap lookup when a 16-char CNR is copied", appConfig.smartClipboardCnrDetector) { v -> onUpdateAppConfig { it.copy(smartClipboardCnrDetector = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Smart Party Query Cleaner", "Auto-strip honorifics and noise from party names", appConfig.smartPartyQueryCleaner) { v -> onUpdateAppConfig { it.copy(smartPartyQueryCleaner = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Check Saved Cases First", "Check local My Cases before live eCourts CAPTCHA", appConfig.checkSavedCasesBeforeLiveLookup) { v -> onUpdateAppConfig { it.copy(checkSavedCasesBeforeLiveLookup = v) } }
                    }
                }
                item(key = "sec_cs_modes") {
                    val visibleCount = AppCustomizationEngine.visibleSearchModes(appConfig).size
                    SettingsSectionCard(title = "Show / Hide Search Modes ($visibleCount/${CaseSearchMode.entries.size} Enabled)") {
                        CaseSearchMode.entries.forEachIndexed { idx, mode ->
                            val enabled = AppCustomizationEngine.isSearchModeEnabled(appConfig, mode)
                            val canToggleOff = AppCustomizationEngine.canHideSearchMode(appConfig, mode)
                            SettingsSwitchRow(
                                title = mode.title,
                                subtitle = if (!canToggleOff && enabled) "At least 1 search mode must remain visible" else "Show ${mode.formTitle} in Case Status grid",
                                checked = enabled,
                                enabled = canToggleOff || !enabled,
                                onCheckedChange = { onToggleSearchMode(mode, it) }
                            )
                            if (idx < CaseSearchMode.entries.lastIndex) {
                                HorizontalDivider(color = ecColors.cardBorderSoft)
                            }
                        }
                    }
                }
            }

            SettingsSection.CAUSE_LIST -> {
                item(key = "sec_cl_court_sync") {
                    SettingsSectionCard(title = "Court Live Sync Toggles (Priority Order)") {
                        SettingsSwitchRow("District Courts Live Sync", "Enable live District Court sync (Priority 1)", appConfig.syncDistrictCourtEnabled) { onToggleCourtTierSync(CourtTier.DISTRICT_COURT, it) }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Supreme Court Live Sync", "Enable live Supreme Court sync (Priority 2)", appConfig.syncSupremeCourtEnabled) { onToggleCourtTierSync(CourtTier.SUPREME_COURT, it) }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("High Courts Live Sync", "Enable live High Court & Bench sync (Priority 3)", appConfig.syncHighCourtEnabled) { onToggleCourtTierSync(CourtTier.HIGH_COURT, it) }
                    }
                }
                item(key = "sec_cl_all") {
                    SettingsSectionCard(title = "Cause List Tab & Visibility Controls") {
                        SettingsSwitchRow(
                            title = "Show Cause List Tab",
                            subtitle = "Turning OFF removes Cause List from bottom bar and blocks AI from opening it",
                            checked = AppCustomizationEngine.isTabEnabled(appConfig, AppTab.CAUSE_LIST),
                            enabled = AppCustomizationEngine.canHideTab(appConfig, AppTab.CAUSE_LIST),
                            onCheckedChange = { onToggleMainTab(AppTab.CAUSE_LIST, it) }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Smart Civil/Criminal Auto-Switch", "Auto-select matching Civil or Criminal complex & judge", appConfig.smartCivilCriminalAutoSwitch) { v -> onUpdateAppConfig { it.copy(smartCivilCriminalAutoSwitch = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Quick Date Chips", "Show Yesterday / Today / Tomorrow buttons under date", appConfig.showCauseListQuickDateChips) { v -> onUpdateAppConfig { it.copy(showCauseListQuickDateChips = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Inline Search Filter Bar", "Show quick search box over fetched cause list rows", appConfig.showCauseListInlineSearch) { v -> onUpdateAppConfig { it.copy(showCauseListInlineSearch = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("AI Brief Button", "Show 1-tap AI Brief summary button on loaded cause list", appConfig.showCauseListAiBriefButton) { v -> onUpdateAppConfig { it.copy(showCauseListAiBriefButton = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Official Portal Button", "Show Portal button in Cause List header", appConfig.showCauseListLivePortalButton) { v -> onUpdateAppConfig { it.copy(showCauseListLivePortalButton = v) } }
                    }
                }
            }

            SettingsSection.MY_CASES -> {
                item(key = "sec_mc_all") {
                    SettingsSectionCard(title = "My Cases Tab & Docket Controls") {
                        SettingsSwitchRow(
                            title = "Show My Cases Tab",
                            subtitle = "Turning OFF removes My Cases from bottom bar and blocks AI from opening it",
                            checked = AppCustomizationEngine.isTabEnabled(appConfig, AppTab.MY_CASES),
                            enabled = AppCustomizationEngine.canHideTab(appConfig, AppTab.MY_CASES),
                            onCheckedChange = { onToggleMainTab(AppTab.MY_CASES, it) }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Calendar View Switcher", "Show Calendar / My Cases view toggle (OFF = List only)", appConfig.showMyCasesCalendarView) { v -> onUpdateAppConfig { it.copy(showMyCasesCalendarView = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Holiday Manager Button", "Show Mark / Edit Holiday button on Calendar", appConfig.showMyCasesHolidayManager) { v -> onUpdateAppConfig { it.copy(showMyCasesHolidayManager = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Morning Courtroom Brief Button", "Show AI Brief button on Today's Docket strip", appConfig.showMyCasesMorningBrief) { v -> onUpdateAppConfig { it.copy(showMyCasesMorningBrief = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Advocate Quick Tools Strip", "Show IPC↔BNS, Draft .docx & Limitation chips", appConfig.showMyCasesAdvocateTools) { v -> onUpdateAppConfig { it.copy(showMyCasesAdvocateTools = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Date / District Grouping Bar", "Show Date Wise & District Wise filter tabs", appConfig.showMyCasesGroupingToggle) { v -> onUpdateAppConfig { it.copy(showMyCasesGroupingToggle = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Bulk Select & Delete Tools", "Show checkboxes and bulk delete trash icon", appConfig.showMyCasesBulkActions) { v -> onUpdateAppConfig { it.copy(showMyCasesBulkActions = v) } }
                    }
                }
            }

            SettingsSection.SIDEBAR_DRAWER -> {
                item(key = "sec_drawer_presets") {
                    SettingsSectionCard(title = "One-Tap Sidebar Presets & Layout") {
                        DrawerPreset.entries.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ecColors.iceSurface,
                                border = BorderStroke(1.dp, ecColors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onApplyDrawerPreset(preset) }
                                    .testTag("drawer_preset_${preset.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                                        )
                                        Text(
                                            text = preset.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "Apply",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalBlue
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow(
                            title = "Categorized Section Headers",
                            subtitle = "Group sidebar into Advocate Tools, AI & Automation, Backup, App & Info",
                            checked = appConfig.drawerGroupedSections,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(drawerGroupedSections = v) } }
                        )
                    }
                }

                item(key = "sec_drawer_items") {
                    val ordered = AppCustomizationEngine.orderedDrawerDestinations(appConfig)
                    val visibleCount = AppCustomizationEngine.visibleDrawerItems(appConfig).size
                    SettingsSectionCard(title = "Reorder & Show/Hide Sidebar Items ($visibleCount/${ordered.size} Shown)") {
                        Text(
                            text = "Use ↑ / ↓ to rearrange the exact order in your slide-out menu, or toggle items OFF to keep them neatly inside Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ordered.forEachIndexed { idx, dest ->
                            val isVisible = AppCustomizationEngine.isDrawerItemVisible(appConfig, dest)
                            val isLocked = dest == DrawerDestination.SETTINGS
                            val groupLabel = AppCustomizationEngine.drawerGroupFor(dest).label
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = drawerIconFor(dest),
                                    contentDescription = null,
                                    tint = if (isVisible) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            if (dest != DrawerDestination.SETTINGS) {
                                                onOpenDrawerDestination(dest)
                                            }
                                        }
                                ) {
                                    Text(
                                        text = dest.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isLocked) "Pinned • Always accessible" else "$groupLabel • ${if (isVisible) "In Sidebar" else "Inside Settings"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveDrawerItem(dest, -1) },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowUpward,
                                        contentDescription = "Move Up",
                                        tint = if (idx > 0) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveDrawerItem(dest, 1) },
                                    enabled = idx < ordered.lastIndex,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDownward,
                                        contentDescription = "Move Down",
                                        tint = if (idx < ordered.lastIndex) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (isLocked) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(ecColors.iceSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = "Pinned",
                                            tint = BurnishedGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else {
                                    Switch(
                                        checked = isVisible,
                                        onCheckedChange = { onToggleDrawerItem(dest, it) }
                                    )
                                }
                            }
                            if (idx < ordered.lastIndex) {
                                HorizontalDivider(color = ecColors.cardBorderSoft)
                            }
                        }
                    }
                }
            }

            SettingsSection.DRIVE_AND_VAULT -> {
                item(key = "sec_drive_sync") {
                    var show403Guide by remember { mutableStateOf(false) }
                    SettingsSectionCard(title = "Google Drive Backup & Sync") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            JudicialGoogleDriveIcon(size = 28.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (driveState.isConnected) "Connected to Google Drive" else "Not Connected",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (driveState.isConnected) SuccessGreen else MaterialTheme.colorScheme.onSurface
                                )
                                if (!driveState.accountEmail.isNullOrBlank()) {
                                    Text(
                                        text = driveState.accountEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!driveState.lastSyncSummary.isNullOrBlank()) {
                                    Text(
                                        text = "Last Sync: ${driveState.lastSyncSummary}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SuccessGreen
                                    )
                                }
                            }
                        }
                        if (!driveState.errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = driveState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        if (!driveState.isConnected) {
                            JudicialGradientButton(
                                text = "Connect Google Drive",
                                onClick = onConnectGoogleDrive,
                                enabled = !driveState.isBusy,
                                isLoading = driveState.isBusy,
                                leadingContent = { JudicialGoogleDriveIcon(size = 22.dp) },
                                showDividerAfterLeading = false,
                                showTrailingChevron = true,
                                height = 48.dp,
                                cornerRadius = 16.dp,
                                testTagName = "settings_connect_drive_button"
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ecColors.amberAlertFill,
                                border = BorderStroke(1.dp, ecColors.amberAlertBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { show403Guide = !show403Guide }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = Color(0xFFE5A00D), modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (show403Guide) "Hide Error 403 Fix Steps" else "Getting Error 403: access_denied? Fix in 2 Taps",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (show403Guide) {
                                Text(
                                    text = "1. Open Google Cloud Console → APIs & Services → OAuth consent screen → Test users.\n2. Add your Gmail address under Test users (or publish the app), then tap Connect Google Drive again.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse("https://console.cloud.google.com/apis/credentials/consent"))
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Google Cloud OAuth Consent", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!driveState.rootFolderWebUrl.isNullOrBlank()) {
                                    JudicialGradientButton(
                                        text = "Open Drive",
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(driveState.rootFolderWebUrl))
                                                )
                                            }
                                        },
                                        leadingIcon = Icons.Filled.OpenInNew,
                                        showDividerAfterLeading = false,
                                        showTrailingChevron = false,
                                        height = 44.dp,
                                        cornerRadius = 14.dp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedButton(
                                    onClick = onDisconnectGoogleDrive,
                                    enabled = !driveState.isBusy,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Text("Disconnect", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                item(key = "sec_local_vault") {
                    SettingsSectionCard(title = "Local Case Vault Folder") {
                        Text(
                            text = "Active Folder: ${driveState.vaultFolderLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPickCaseVaultFolder,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Folder, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Choose Folder", fontWeight = FontWeight.Bold)
                            }
                            if (!driveState.vaultTreeUri.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = onResetCaseVaultFolder,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reset", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                item(key = "sec_import_export") {
                    SettingsSectionCard(title = "JSON Case Import & Export") {
                        Text(
                            text = "Import & Export live neatly right here inside Settings (and can also be pinned back to the Sidebar anytime).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenDrawerDestination(DrawerDestination.IMPORT) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Import JSON", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onOpenDrawerDestination(DrawerDestination.EXPORT) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Export JSON", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            SettingsSection.ALARMS_AND_WIDGETS -> {
                item(key = "sec_alarms") {
                    SettingsSectionCard(title = "Automatic Hearing Alarms") {
                        SettingsSwitchRow(
                            title = "Auto Hearing Alarms",
                            subtitle = "Ring before upcoming saved hearings (${formatReminderTime12h(autoHearingAlarmConfig.eveningBeforeTime)} eve & ${formatReminderTime12h(autoHearingAlarmConfig.morningOfTime)} morning)",
                            checked = autoHearingAlarmConfig.enabled,
                            onCheckedChange = { onUpdateAutoHearingAlarmConfig(autoHearingAlarmConfig.copy(enabled = it)) }
                        )
                        if (autoHearingAlarmConfig.enabled) {
                            HorizontalDivider(color = ecColors.cardBorderSoft)
                            SettingsSwitchRow(
                                title = "Evening-Before Brief Alarm",
                                subtitle = "Default ${formatReminderTime12h(autoHearingAlarmConfig.eveningBeforeTime)}",
                                checked = autoHearingAlarmConfig.eveningBeforeEnabled,
                                onCheckedChange = { onUpdateAutoHearingAlarmConfig(autoHearingAlarmConfig.copy(eveningBeforeEnabled = it)) }
                            )
                            HorizontalDivider(color = ecColors.cardBorderSoft)
                            SettingsSwitchRow(
                                title = "Morning-Of Hearing Alarm",
                                subtitle = "Default ${formatReminderTime12h(autoHearingAlarmConfig.morningOfTime)}",
                                checked = autoHearingAlarmConfig.morningOfEnabled,
                                onCheckedChange = { onUpdateAutoHearingAlarmConfig(autoHearingAlarmConfig.copy(morningOfEnabled = it)) }
                            )
                        }
                    }
                }

                item(key = "sec_widgets") {
                    SettingsSectionCard(title = "5 Live Android Home Screen Widgets") {
                        val widgetsList = listOf(
                            "1. Today's Docket & Hearings" to "Live hearings, WhatsApp client share & next alarm",
                            "2. Next Hearing Countdown" to "Days left, court complex & direct case tap",
                            "3. AI Command Bar" to "1-tap Full-Screen AI Chat, Voice & Morning Brief",
                            "4. Quick CNR & Court Tools" to "Instant CNR search, Cause List & Add Reminder",
                            "5. Monthly Hearing Calendar" to "Visual court dates & holiday dots on your home screen"
                        )
                        widgetsList.forEach { (name, desc) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.Widgets, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        JudicialGradientButton(
                            text = "Refresh All 5 Widgets Now",
                            onClick = onRefreshWidgets,
                            leadingIcon = Icons.Filled.Refresh,
                            showDividerAfterLeading = false,
                            showTrailingChevron = false,
                            height = 46.dp,
                            cornerRadius = 14.dp
                        )
                    }
                }
            }

            SettingsSection.SMART_SHORTCUTS -> {
                item(key = "sec_smart_shortcuts_toggles") {
                    SettingsSectionCard(title = "Smart Shortcuts & Floating Dock ($activeShortcutsCount Active)") {
                        SettingsSwitchRow(
                            title = "Draggable Floating Shortcut Bubble",
                            subtitle = "Show the quick-launch speed-dial bubble across eCourts & eVehicle (long-press for Command Palette)",
                            checked = appConfig.floatingShortcutBubbleEnabled,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(floatingShortcutBubbleEnabled = v) } },
                            testTagName = "settings_floating_bubble_switch"
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow(
                            title = "Firebase Cloud Shortcut Sync",
                            subtitle = "Automatically back up and sync custom Court/Judge presets, pinned cases & AI prompts",
                            checked = appConfig.shortcutCloudSyncEnabled,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(shortcutCloudSyncEnabled = v) } },
                            testTagName = "settings_shortcut_cloud_sync_switch"
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow(
                            title = "Android Launcher App-Icon Shortcuts",
                            subtitle = "Keep your top 4 enabled shortcuts synced on long-press of the app icon",
                            checked = appConfig.launcherShortcutsSyncEnabled,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(launcherShortcutsSyncEnabled = v) } },
                            testTagName = "settings_launcher_shortcuts_switch"
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onUpdateAppConfig {
                                        it.copy(
                                            floatingBubbleOnRightEdge = true,
                                            floatingBubbleVerticalFraction = 0.72f
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Reset Dock Position", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onSyncShortcutsCloudNow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sync Cloud", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                item(key = "sec_quick_settings_tile") {
                    val activeTileMode = QuickSettingsTileMode.fromWireName(appConfig.quickSettingsTileMode)
                    SettingsSectionCard(title = "Android Notification Quick Settings Tile") {
                        Text(
                            text = "Pull down your Android notification shade and add the \"eCourts Quick\" tile. Choose what tapping that tile launches:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            QuickSettingsTileMode.entries.forEach { mode ->
                                val selected = activeTileMode == mode
                                Surface(
                                    onClick = {
                                        onUpdateAppConfig { it.copy(quickSettingsTileMode = mode.name) }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) RoyalBlue else ecColors.iceSurface,
                                    border = BorderStroke(1.dp, if (selected) CyanHighlight else ecColors.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = CyanHighlight,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "sec_shortcut_manager_launch") {
                    SettingsSectionCard(title = "Manage & Launch Shortcuts") {
                        JudicialGradientButton(
                            text = "Open Full Shortcut Manager",
                            onClick = { onOpenDrawerDestination(DrawerDestination.SHORTCUT_MANAGER) },
                            leadingIcon = Icons.Filled.Bolt,
                            showDividerAfterLeading = false,
                            showTrailingChevron = true,
                            height = 46.dp,
                            cornerRadius = 14.dp
                        )
                        OutlinedButton(
                            onClick = onOpenCommandPalette,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Quick Command Palette", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            SettingsSection.THEME_AND_DISPLAY -> {
                item(key = "sec_theme") {
                    SettingsSectionCard(title = "App Theme & Courtroom Reading Mode") {
                        Text(
                            text = "Theme Mode",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = preferences.themeEnum == mode
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) RoyalBlue else ecColors.iceSurface,
                                    border = BorderStroke(1.dp, if (selected) CyanHighlight else ecColors.cardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSavePreferences(preferences.copy(themeMode = mode.name)) }
                                ) {
                                    Text(
                                        text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow(
                            title = "Courtroom Low-Glare PDF Filter",
                            subtitle = "Softens bright white court order PDFs in dimly lit halls",
                            checked = courtroomLowGlareMode,
                            onCheckedChange = onToggleCourtroomLowGlare
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        Column {
                            Text(
                                text = "Reading Font Size: ${(readingFontScale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Slider(
                                value = readingFontScale,
                                onValueChange = onUpdateReadingFontScale,
                                valueRange = 0.85f..1.40f
                            )
                        }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Judicial Motion & Animations", "Smooth tab transitions & animated AI Judge", appConfig.judicialAnimationsEnabled) { v -> onUpdateAppConfig { it.copy(judicialAnimationsEnabled = v) } }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Haptic Feedback", "Subtle tactile response on buttons & actions", appConfig.hapticFeedbackEnabled) { v -> onUpdateAppConfig { it.copy(hapticFeedbackEnabled = v) } }
                    }
                }

                item(key = "sec_personalize_shortcut") {
                    SettingsSectionCard(title = "Default Court & Jurisdiction") {
                        Text(
                            text = "Configure your default District/High Court, State, District & Court Complex.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { onOpenDrawerDestination(DrawerDestination.PERSONALIZE) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Personalize Default Court", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            SettingsSection.SCRIPTS_MEMORY_DEV -> {
                item(key = "sec_gemini_key") {
                    AiEngineSettingsCard(
                        activeAiEngineLabel = activeAiEngineLabel,
                        hasPersonalGeminiApiKey = hasPersonalGeminiApiKey,
                        maskedPersonalGeminiApiKey = maskedPersonalGeminiApiKey,
                        isTestingAiConnection = isTestingAiConnection,
                        aiConnectionTestResult = aiConnectionTestResult,
                        onSavePersonalGeminiApiKey = onSavePersonalGeminiApiKey,
                        onClearPersonalGeminiApiKey = onClearPersonalGeminiApiKey,
                        onTestAiConnection = onTestAiConnection
                    )
                }

                item(key = "sec_brain_scripts") {
                    SettingsSectionCard(title = "AI Memory & App Scripts Studio") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenDrawerDestination(DrawerDestination.AI_MEMORY) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Psychology, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Memory ($memoriesCount)", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onOpenDrawerDestination(DrawerDestination.APP_SCRIPTS) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Extension, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Scripts ($activeScriptsCount/$totalScriptsCount)", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("App Scripts & Extensions Engine", "Enable custom JS code, dynamic buttons & triggers", appConfig.appScriptsEngineEnabled) { v -> onUpdateAppConfig { it.copy(appScriptsEngineEnabled = v) } }
                    }
                }

                item(key = "sec_dev_tools") {
                    SettingsSectionCard(title = "Developer & Debug Controls") {
                        SettingsSwitchRow("Developer Mode", "Unlock live telemetry HUD & diagnostic tools", appConfig.developerModeEnabled) { v ->
                            onUpdateAppConfig { it.copy(developerModeEnabled = v, showLiveDebugHud = if (v) it.showLiveDebugHud else false) }
                        }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        SettingsSwitchRow("Show AI Tool-Call Badges", "Display executed tool pills on AI responses", appConfig.showAiToolCallBadges) { v -> onUpdateAppConfig { it.copy(showAiToolCallBadges = v) } }
                        if (appConfig.developerModeEnabled) {
                            HorizontalDivider(color = ecColors.cardBorderSoft)
                            SettingsSwitchRow("Live Debug Telemetry HUD", "Show real-time route/latency bar on top", appConfig.showLiveDebugHud) { v -> onUpdateAppConfig { it.copy(showLiveDebugHud = v) } }
                            HorizontalDivider(color = ecColors.cardBorderSoft)
                            SettingsSwitchRow("Verbose Sync Diagnostics", "Log detailed token & eCourts bridge status", appConfig.verboseSyncDiagnostics) { v -> onUpdateAppConfig { it.copy(verboseSyncDiagnostics = v) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ecColors.cardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    testTagName: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = if (testTagName != null) Modifier.testTag(testTagName) else Modifier
        )
    }
}
