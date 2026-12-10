package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.shortcuts.AppShortcut
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ActiveWorkflowStatus
import com.example.data.AiMemoryCategory
import com.example.data.AiMemoryItem
import com.example.data.AiPersonaStyle
import com.example.data.AppCustomizationConfig
import com.example.data.AppCustomizationEngine
import com.example.data.AppExtensionScript
import com.example.data.AppTab
import com.example.data.AppWorkspaceMode
import com.example.data.AutoHearingAlarmConfig
import com.example.data.CalendarHoliday
import com.example.data.CaseAdvocateExtras
import com.example.data.CaseSearchMode
import com.example.data.CourtTier
import com.example.data.DrawerDestination
import com.example.data.DrawerPreset
import com.example.data.DriveConnectionState
import com.example.data.ExtensionAuditEntry
import com.example.data.ExtensionPermission
import com.example.data.ExtensionValidationResult
import com.example.data.IndianCourtDirectory
import com.example.data.LegalDraftTemplate
import com.example.data.SavedCase
import com.example.data.ScreenViewSnapshot
import com.example.data.ScriptExecutionLog
import com.example.data.SettingsSection
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.data.formatReminderTime12h
import com.example.data.validateExtensionJson
import com.example.drive.CLOUD_DRIVE_API_ENABLE_URL
import com.example.drive.CLOUD_OAUTH_AUDIENCE_URL
import com.example.drive.GOOGLE_CLOUD_PROJECT_ID
import com.example.extensions.engine.ExtensionEvent
import com.example.extensions.engine.RegisteredEventListenerInfo
import com.example.extensions.engine.WorkflowExecutionResult
import com.example.ui.components.CourtDropdownSelector
import com.example.ui.components.JudicialCircleIconBadge
import com.example.ui.components.JudicialCloudIllustrationBadge
import com.example.ui.components.JudicialGoldenCrest
import com.example.ui.components.JudicialGoogleDriveIcon
import com.example.ui.components.JudicialGradientButton
import com.example.ui.components.JudicialSubScreenWaveHeader
import com.example.ui.components.JudicialWatermarkBackdrop
import com.example.ui.components.drawCourtDomeArchitecture
import com.example.ui.components.drawHeaderCyanWave
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen

// ═══════════════════════════════════════════════════════════════════════════════
// SCREEN 5 — PREMIUM JUDICIAL NAVIGATION DRAWER
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun ECourtsDrawerSheet(
    userEmail: String?,
    userName: String?,
    activeDestination: DrawerDestination?,
    onSelectDestination: (DrawerDestination) -> Unit,
    appConfig: AppCustomizationConfig = AppCustomizationConfig(),
    activeWorkspaceMode: AppWorkspaceMode = AppWorkspaceMode.ECOURTS,
    onSwitchWorkspace: (AppWorkspaceMode) -> Unit = {}
) {
    val ecColors = LocalECourtsColors.current
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerShape = RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp),
        windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        modifier = Modifier.width(314.dp)
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // Full-bleed Deep Judicial Navy Banner with Golden Crest, Court Dome & Cyan Wave
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(DeepJudicialNavy, PremiumNavy, Color(0xFF0A3282))
                        )
                    )
            ) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .clipToBounds()
                ) {
                    val w = size.width
                    val h = size.height
                    if (w <= 2f || h <= 2f) return@Canvas
                    val glowRadius = (w * 0.48f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ElectricBlue.copy(alpha = 0.34f), ElectricBlue.copy(alpha = 0f)),
                            center = Offset(w * 0.78f, h * 0.56f),
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = Offset(w * 0.78f, h * 0.56f)
                    )
                    drawCourtDomeArchitecture(
                        originX = w * 0.50f,
                        baseY = h - 12.dp.toPx(),
                        archWidth = w * 0.52f,
                        archHeight = h * 0.62f,
                        primaryColor = Color(0xFF42A5F5).copy(alpha = 0.36f),
                        accentColor = Color(0xFFC2EBFF).copy(alpha = 0.55f),
                        windowColor = DeepJudicialNavy.copy(alpha = 0.65f)
                    )
                    drawHeaderCyanWave(w, h)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 18.dp, end = 16.dp, top = 16.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        JudicialGoldenCrest(size = 50.dp)
                        Box(
                            modifier = Modifier
                                .width(1.2.dp)
                                .height(46.dp)
                                .background(PureWhite.copy(alpha = 0.52f))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "eCourts AI",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = DisplaySerifFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Justice For All",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = DisplaySerifFamily,
                                    fontStyle = FontStyle.Italic
                                ),
                                color = PureWhite.copy(alpha = 0.90f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(18.dp)
                                .height(1.dp)
                                .background(CyanHighlight.copy(alpha = 0.65f))
                        )
                        Text(
                            text = "ACCESS  •  JUSTICE  •  EASE",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                            fontWeight = FontWeight.Bold,
                            color = CyanHighlight
                        )
                    }
                }
            }

            // Workspace Switcher: eCourts Legal <-> eVehicle Mobility Hub
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (ecColors.isDark) Color(0xFF0E2144) else Color(0xFFEAF3FF),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppWorkspaceMode.entries.forEach { mode ->
                        val isModeSelected = activeWorkspaceMode == mode
                        Surface(
                            onClick = { onSwitchWorkspace(mode) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isModeSelected) RoyalBlue else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("workspace_switch_${mode.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (mode == AppWorkspaceMode.ECOURTS) {
                                        Icons.Filled.Balance
                                    } else {
                                        Icons.Filled.DirectionsCar
                                    },
                                    contentDescription = null,
                                    tint = if (isModeSelected) PureWhite else if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isModeSelected) PureWhite else if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Navigation Items List (respects Settings Hub custom visibility, ordering & grouping)
            val groupedItems = remember(appConfig) {
                val visible = AppCustomizationEngine.visibleDrawerItems(appConfig)
                if (appConfig.drawerGroupedSections) {
                    com.example.data.DrawerGroup.entries.mapNotNull { group ->
                        val items = visible.filter { AppCustomizationEngine.drawerGroupFor(it) == group }
                        if (items.isEmpty()) null else group.label to items
                    }
                } else {
                    listOf("" to visible)
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                groupedItems.forEachIndexed { groupIndex, (groupTitle, itemsInGroup) ->
                    if (groupTitle.isNotBlank()) {
                        Text(
                            text = groupTitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                            fontWeight = FontWeight.Bold,
                            color = if (ecColors.isDark) CyanHighlight.copy(alpha = 0.85f) else RoyalBlue,
                            modifier = Modifier.padding(
                                start = 14.dp,
                                end = 14.dp,
                                top = if (groupIndex == 0) 4.dp else 12.dp,
                                bottom = 4.dp
                            )
                        )
                    }
                    itemsInGroup.forEachIndexed { index, dest ->
                        val isSelected = activeDestination == dest
                        val rowShape = RoundedCornerShape(14.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .then(
                                    if (isSelected) {
                                        Modifier
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = if (ecColors.isDark) {
                                                        listOf(Color(0xFF133163), Color(0xFF0E254D))
                                                    } else {
                                                        listOf(Color(0xFFD6EEFF), Color(0xFFEAF6FF))
                                                    }
                                                )
                                            )
                                            .border(1.2.dp, ElectricBlue.copy(alpha = 0.58f), rowShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { onSelectDestination(dest) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("drawer_item_${dest.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = drawerIconFor(dest),
                                        contentDescription = dest.title,
                                        tint = if (isSelected) RoyalBlue else if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                                        modifier = Modifier.size(23.dp)
                                    )
                                    Text(
                                        text = dest.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) {
                                            if (ecColors.isDark) PureWhite else DeepJudicialNavy
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = if (isSelected) RoyalBlue else if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (!isSelected && index < itemsInGroup.lastIndex) {
                            HorizontalDivider(
                                color = ecColors.cardBorderSoft.copy(alpha = 0.7f),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            }

            // Architectural Judicial Colonnade Silhouette + Deep Navy Wave Footer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .clipToBounds()
                ) {
                    val w = size.width
                    val h = size.height
                    if (w <= 2f || h <= 2f) return@Canvas
                    // Colonnade dome silhouette above wave
                    drawCourtDomeArchitecture(
                        originX = w * 0.14f,
                        baseY = h * 0.72f,
                        archWidth = w * 0.72f,
                        archHeight = h * 0.68f,
                        primaryColor = RoyalBlue.copy(alpha = if (ecColors.isDark) 0.22f else 0.14f),
                        accentColor = ElectricBlue.copy(alpha = if (ecColors.isDark) 0.28f else 0.20f),
                        windowColor = if (ecColors.isDark) DeepJudicialNavy else PureWhite
                    )
                    // Upper cyan wave
                    val cyanWave = Path().apply {
                        moveTo(0f, h * 0.56f)
                        cubicTo(w * 0.25f, h * 0.36f, w * 0.68f, h * 0.76f, w, h * 0.52f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(
                        path = cyanWave,
                        brush = Brush.horizontalGradient(
                            colors = listOf(CyanHighlight, ElectricBlue, RoyalBlue)
                        )
                    )
                    // Deep navy bottom footer wave
                    val navyWave = Path().apply {
                        moveTo(0f, h * 0.66f)
                        cubicTo(w * 0.30f, h * 0.48f, w * 0.70f, h * 0.80f, w, h * 0.60f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(
                        path = navyWave,
                        brush = Brush.horizontalGradient(
                            colors = listOf(DeepJudicialNavy, PremiumNavy, DeepJudicialNavy)
                        )
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(0.8.dp)
                            .background(PureWhite.copy(alpha = 0.38f))
                    )
                    Text(
                        text = stringResource(R.string.app_version_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite.copy(alpha = 0.94f),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(0.8.dp)
                            .background(PureWhite.copy(alpha = 0.38f))
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// DRAWER TOOL SCREEN ROUTER
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun DrawerToolScreen(
    destination: DrawerDestination,
    preferences: UserPreferences,
    savedCasesCount: Int,
    locatorQuery: String,
    courtTier: CourtTier,
    selectedState: String,
    selectedDistrict: String,
    liveComplexes: List<String>,
    userEmail: String?,
    activeAiEngineLabel: String,
    hasPersonalGeminiApiKey: Boolean,
    maskedPersonalGeminiApiKey: String,
    isTestingAiConnection: Boolean,
    aiConnectionTestResult: String?,
    driveState: DriveConnectionState,
    onConnectGoogleDrive: () -> Unit,
    onDisconnectGoogleDrive: () -> Unit,
    onPickCaseVaultFolder: () -> Unit,
    onResetCaseVaultFolder: () -> Unit,
    onBack: () -> Unit,
    onLocatorQueryChange: (String) -> Unit,
    onSavePreferences: (UserPreferences) -> Unit,
    onSavePersonalGeminiApiKey: (String) -> Unit,
    onClearPersonalGeminiApiKey: () -> Unit,
    onTestAiConnection: () -> Unit,
    onLaunchImport: () -> Unit,
    onLaunchExport: () -> Unit,
    onSignOut: () -> Unit,
    savedCases: List<SavedCase> = emptyList(),
    caseExtrasById: Map<String, CaseAdvocateExtras> = emptyMap(),
    holidays: List<CalendarHoliday> = emptyList(),
    draftPrefillCaseId: String? = null,
    autoHearingAlarmConfig: AutoHearingAlarmConfig = AutoHearingAlarmConfig(),
    readingFontScale: Float = 1.0f,
    courtroomLowGlareMode: Boolean = false,
    onUpdateAutoHearingAlarmConfig: (AutoHearingAlarmConfig) -> Unit = {},
    onUpdateReadingFontScale: (Float) -> Unit = {},
    onToggleCourtroomLowGlare: (Boolean) -> Unit = {},
    onAskAiFromTool: (String) -> Unit = {},
    onEnhanceLegalDraftWithAi: (LegalDraftTemplate, SavedCase?, String) -> Unit = { _, _, _ -> },
    onScheduleLimitationAlarm: (title: String, dateIso: String, notes: String) -> Unit = { _, _, _ -> },
    onShowWhatsNewV2: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    appConfig: AppCustomizationConfig = AppCustomizationConfig(),
    aiMemories: List<AiMemoryItem> = emptyList(),
    appScripts: List<AppExtensionScript> = emptyList(),
    scriptExecutionLogs: List<ScriptExecutionLog> = emptyList(),
    isGeneratingScriptWithAi: Boolean = false,
    onUpdateAppConfig: ((AppCustomizationConfig) -> AppCustomizationConfig) -> Unit = {},
    onResetAppConfigDefaults: () -> Unit = {},
    onOpenDrawerDestination: (DrawerDestination) -> Unit = {},
    onUpdateAiPersona: (AiPersonaStyle) -> Unit = {},
    onSaveAiMemory: (id: String?, title: String, content: String, category: AiMemoryCategory, pinned: Boolean) -> Unit = { _, _, _, _, _ -> },
    onDeleteAiMemory: (String) -> Unit = {},
    onToggleAiMemoryPin: (String) -> Unit = {},
    onToggleAiMemoryActive: (String) -> Unit = {},
    onClearAllAiMemories: () -> Unit = {},
    onSaveAppScript: (AppExtensionScript) -> Unit = {},
    onImportAppScriptJson: (String) -> Unit = {},
    onDeleteAppScript: (String) -> Unit = {},
    onToggleAppScriptEnabled: (String, Boolean) -> Unit = { _, _ -> },
    onRunAppScriptNow: (String) -> Unit = {},
    onGenerateAppScriptWithAi: (String) -> Unit = {},
    onClearScriptLogs: () -> Unit = {},
    screenSnapshot: ScreenViewSnapshot = ScreenViewSnapshot(),
    onInspectLiveScreen: () -> Unit = {},
    extensionAuditLogs: List<ExtensionAuditEntry> = emptyList(),
    activeWorkflows: List<ActiveWorkflowStatus> = emptyList(),
    lastDebugWorkflowResult: WorkflowExecutionResult? = null,
    registeredEventListeners: List<RegisteredEventListenerInfo> = emptyList(),
    recentObservedEvents: List<ExtensionEvent> = emptyList(),
    onValidateScriptJson: (String) -> ExtensionValidationResult = { raw ->
        validateExtensionJson(raw, appScripts.map { it.id }.toSet())
    },
    onImportAppScriptJsonWithPermissions: (String, Set<ExtensionPermission>?) -> Unit = { raw, _ ->
        onImportAppScriptJson(raw)
    },
    onRunAppScriptDebug: (String) -> Unit = onRunAppScriptNow,
    onCancelActiveWorkflow: (String?) -> Unit = {},
    onToggleScriptPermission: (String, ExtensionPermission, Boolean) -> Unit = { _, _, _ -> },
    onGrantAllScriptPermissions: (String) -> Unit = {},
    onRevokeAllScriptPermissions: (String) -> Unit = {},
    onExportAllScriptsBackupJson: () -> String = { "{}" },
    onRestoreScriptsBackupJson: (String) -> Unit = {},
    onClearExtensionAuditLogs: () -> Unit = {},
    onClearDebugWorkflowResult: () -> Unit = {},
    activeSettingsSection: SettingsSection? = null,
    onSelectSettingsSection: (SettingsSection?) -> Unit = {},
    onToggleMainTab: (AppTab, Boolean) -> Unit = { _, _ -> },
    onToggleCourtTierSync: (CourtTier, Boolean) -> Unit = { _, _ -> },
    onToggleSearchMode: (CaseSearchMode, Boolean) -> Unit = { _, _ -> },
    onToggleDrawerItem: (DrawerDestination, Boolean) -> Unit = { _, _ -> },
    onMoveDrawerItem: (DrawerDestination, Int) -> Unit = { _, _ -> },
    onApplyDrawerPreset: (DrawerPreset) -> Unit = {},
    onToggleMinimalMode: (Boolean) -> Unit = {},
    onResetSettingsSection: (SettingsSection) -> Unit = {},
    onRefreshWidgets: () -> Unit = {},
    settingsCloudSynced: Boolean = true,
    shortcuts: List<AppShortcut> = emptyList(),
    selectedCourtHall: String = "",
    selectedComplex: String = "",
    isSyncingShortcutsCloud: Boolean = false,
    shortcutsCloudSyncedAtMillis: Long = 0L,
    onExecuteShortcut: (AppShortcut) -> Unit = {},
    onSaveShortcut: (AppShortcut) -> Unit = {},
    onSaveCurrentCourtShortcut: (String?, Boolean) -> Unit = { _, _ -> },
    onToggleShortcutEnabled: (String, Boolean) -> Unit = { _, _ -> },
    onToggleShortcutSpeedDialPin: (String, Boolean) -> Unit = { _, _ -> },
    onMoveShortcutOrder: (String, Int) -> Unit = { _, _ -> },
    onDeleteShortcut: (String) -> Unit = {},
    onPinShortcutToHomeScreen: (AppShortcut) -> Unit = {},
    onSyncShortcutsCloudNow: () -> Unit = {},
    onResetShortcutsDefaults: () -> Unit = {},
    onOpenCommandPalette: () -> Unit = {},
    onAssignGestureSign: (String, String?) -> Unit = { _, _ -> }
) {
    val handleBack: () -> Unit = {
        if (destination == DrawerDestination.SETTINGS && activeSettingsSection != null) {
            onSelectSettingsSection(null)
        } else {
            onBack()
        }
    }
    BackHandler(onBack = handleBack)

    val headerTitle = if (destination == DrawerDestination.SETTINGS && activeSettingsSection != null) {
        activeSettingsSection.title
    } else {
        destination.title
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        JudicialSubScreenWaveHeader(
            title = headerTitle,
            onBack = handleBack,
            backButtonTestTag = "drawer_tool_back_button"
        )

        when (destination) {
            DrawerDestination.SHORTCUT_MANAGER -> ShortcutManagerScreen(
                shortcuts = shortcuts,
                savedCases = savedCases,
                appConfig = appConfig,
                currentCourtTier = courtTier,
                currentState = selectedState,
                currentDistrict = selectedDistrict,
                currentComplex = selectedComplex,
                currentCourtHall = selectedCourtHall,
                isSyncingCloud = isSyncingShortcutsCloud,
                cloudSyncedAtMillis = shortcutsCloudSyncedAtMillis,
                onExecuteShortcut = onExecuteShortcut,
                onSaveShortcut = onSaveShortcut,
                onSaveCurrentCourtShortcut = onSaveCurrentCourtShortcut,
                onToggleEnabled = onToggleShortcutEnabled,
                onToggleSpeedDialPin = onToggleShortcutSpeedDialPin,
                onMoveOrder = onMoveShortcutOrder,
                onDeleteShortcut = onDeleteShortcut,
                onPinToHomeScreen = onPinShortcutToHomeScreen,
                onSyncCloudNow = onSyncShortcutsCloudNow,
                onResetDefaults = onResetShortcutsDefaults,
                onOpenCommandPalette = onOpenCommandPalette,
                onToggleFloatingBubble = { enabled ->
                    onUpdateAppConfig { it.copy(floatingShortcutBubbleEnabled = enabled) }
                },
                onAssignGestureSign = onAssignGestureSign
            )
            DrawerDestination.AI_MEMORY -> AiMemoryManagerContent(
                memories = aiMemories,
                appConfig = appConfig,
                onUpdatePersona = onUpdateAiPersona,
                onToggleAdaptiveMemory = { enabled ->
                    onUpdateAppConfig { it.copy(adaptiveMemoryEnabled = enabled) }
                },
                onSaveMemory = onSaveAiMemory,
                onDeleteMemory = onDeleteAiMemory,
                onTogglePin = onToggleAiMemoryPin,
                onToggleActive = onToggleAiMemoryActive,
                onClearAllMemories = onClearAllAiMemories
            )
            DrawerDestination.APP_SCRIPTS -> AppScriptsStudioContent(
                scripts = appScripts,
                logs = scriptExecutionLogs,
                scriptsEngineEnabled = appConfig.appScriptsEngineEnabled,
                isGeneratingWithAi = isGeneratingScriptWithAi,
                onToggleEngineEnabled = { enabled ->
                    onUpdateAppConfig { it.copy(appScriptsEngineEnabled = enabled) }
                },
                onToggleScriptEnabled = onToggleAppScriptEnabled,
                onRunScriptNow = onRunAppScriptNow,
                onSaveScript = onSaveAppScript,
                onImportScriptJson = onImportAppScriptJson,
                onDeleteScript = onDeleteAppScript,
                onGenerateScriptWithAi = onGenerateAppScriptWithAi,
                onClearLogs = onClearScriptLogs,
                onNotify = onShowMessage,
                screenSnapshot = screenSnapshot,
                onInspectLiveScreen = onInspectLiveScreen,
                auditLogs = extensionAuditLogs,
                activeWorkflows = activeWorkflows,
                lastDebugResult = lastDebugWorkflowResult,
                registeredListeners = registeredEventListeners,
                recentEvents = recentObservedEvents,
                onValidateScriptJson = onValidateScriptJson,
                onImportScriptJsonWithPermissions = onImportAppScriptJsonWithPermissions,
                onRunScriptDebug = onRunAppScriptDebug,
                onCancelWorkflow = onCancelActiveWorkflow,
                onTogglePermission = onToggleScriptPermission,
                onGrantAllPermissions = onGrantAllScriptPermissions,
                onRevokeAllPermissions = onRevokeAllScriptPermissions,
                onExportBackupJson = onExportAllScriptsBackupJson,
                onRestoreBackupJson = onRestoreScriptsBackupJson,
                onClearAuditLogs = onClearExtensionAuditLogs,
                onClearDebugResult = onClearDebugWorkflowResult
            )
            DrawerDestination.LAW_CONVERTER -> LawConverterContent(
                onAskAiSectionComparison = onAskAiFromTool,
                onShowMessage = onShowMessage
            )
            DrawerDestination.LEGAL_DRAFTING -> LegalDraftingContent(
                savedCases = savedCases,
                caseExtrasById = caseExtrasById,
                prefillCaseId = draftPrefillCaseId,
                onEnhanceWithAi = onEnhanceLegalDraftWithAi,
                onShowMessage = onShowMessage
            )
            DrawerDestination.LIMITATION_CALCULATOR -> LimitationCalculatorContent(
                holidays = holidays,
                onScheduleDeadlineAlarm = onScheduleLimitationAlarm,
                onShowMessage = onShowMessage
            )
            DrawerDestination.IMPORT -> ImportToolContent(onLaunchImport = onLaunchImport)
            DrawerDestination.EXPORT -> ExportToolContent(
                savedCasesCount = savedCasesCount,
                onLaunchExport = onLaunchExport
            )
            DrawerDestination.SETTINGS -> SettingsHubScreen(
                activeSection = activeSettingsSection,
                onSelectSection = onSelectSettingsSection,
                preferences = preferences,
                userEmail = userEmail,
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
                settingsCloudSynced = settingsCloudSynced,
                memoriesCount = aiMemories.count { it.isActive },
                activeScriptsCount = appScripts.count { it.enabled },
                totalScriptsCount = appScripts.size,
                onUpdateAppConfig = onUpdateAppConfig,
                onToggleCourtTierSync = onToggleCourtTierSync,
                onToggleMainTab = onToggleMainTab,
                onToggleSearchMode = onToggleSearchMode,
                onToggleDrawerItem = onToggleDrawerItem,
                onMoveDrawerItem = onMoveDrawerItem,
                onApplyDrawerPreset = onApplyDrawerPreset,
                onToggleMinimalMode = onToggleMinimalMode,
                onResetSection = onResetSettingsSection,
                onResetAllSettings = onResetAppConfigDefaults,
                onUpdateAutoHearingAlarmConfig = onUpdateAutoHearingAlarmConfig,
                onUpdateReadingFontScale = onUpdateReadingFontScale,
                onToggleCourtroomLowGlare = onToggleCourtroomLowGlare,
                onRefreshWidgets = onRefreshWidgets,
                onShowWhatsNewV2 = onShowWhatsNewV2,
                onConnectGoogleDrive = onConnectGoogleDrive,
                onDisconnectGoogleDrive = onDisconnectGoogleDrive,
                onPickCaseVaultFolder = onPickCaseVaultFolder,
                onResetCaseVaultFolder = onResetCaseVaultFolder,
                onSavePreferences = onSavePreferences,
                onSavePersonalGeminiApiKey = onSavePersonalGeminiApiKey,
                onClearPersonalGeminiApiKey = onClearPersonalGeminiApiKey,
                onTestAiConnection = onTestAiConnection,
                onSignOut = onSignOut,
                onOpenDrawerDestination = onOpenDrawerDestination,
                activeShortcutsCount = shortcuts.count { it.isEnabled },
                onOpenCommandPalette = onOpenCommandPalette,
                onSyncShortcutsCloudNow = onSyncShortcutsCloudNow
            )
            DrawerDestination.PERSONALIZE -> PersonalizeToolContent(
                preferences = preferences,
                userEmail = userEmail,
                activeAiEngineLabel = activeAiEngineLabel,
                hasPersonalGeminiApiKey = hasPersonalGeminiApiKey,
                maskedPersonalGeminiApiKey = maskedPersonalGeminiApiKey,
                isTestingAiConnection = isTestingAiConnection,
                aiConnectionTestResult = aiConnectionTestResult,
                onSavePreferences = onSavePreferences,
                onSavePersonalGeminiApiKey = onSavePersonalGeminiApiKey,
                onClearPersonalGeminiApiKey = onClearPersonalGeminiApiKey,
                onTestAiConnection = onTestAiConnection,
                onSignOut = onSignOut
            )
            DrawerDestination.COURT_COMPLEX_LOCATOR -> CourtLocatorContent(
                query = locatorQuery,
                courtTier = courtTier,
                selectedState = selectedState,
                selectedDistrict = selectedDistrict,
                liveComplexes = liveComplexes,
                onQueryChange = onLocatorQueryChange
            )
            DrawerDestination.HELP -> InfoCardContent(
                title = "How to Command eCourts AI",
                paragraphs = listOf(
                    "eCourts AI connects directly to official Indian Government eCourts servers to synchronize States, Districts, Court Complexes, live Judge rosters, daily Civil & Criminal Cause Lists, Case Status, Case History, and signed PDF orders.",
                    "Use the AI Command Center to say or type commands such as: \"Switch to High Court\", \"Prepare today's civil cause list\", \"Show my cases scheduled for today\", or \"Add a new case\".",
                    "Tap any executed action card inside the chat stream to jump directly to the updated screen, or use the bottom navigation tabs manually anytime."
                )
            )
            DrawerDestination.PRIVACY_POLICY -> InfoCardContent(
                title = "Privacy Policy",
                paragraphs = listOf(
                    "Authentication: eCourts AI uses Google Sign-In through Android Credential Manager and Firebase Authentication to protect your personal case docket.",
                    "Cloud Storage: Your saved cases, hearing dates, notes, and preferences are stored privately in Firebase Firestore isolated strictly to your authenticated account ID.",
                    "AI Processing: Prompts sent in the AI Command Center are processed via Firebase AI Logic (protected by Firebase App Check) solely to interpret and execute your in-app requests."
                )
            )
            DrawerDestination.DISCLAIMER -> InfoCardContent(
                title = "Legal Disclaimer",
                paragraphs = listOf(
                    "eCourts AI is an independent legal productivity and case-tracking companion application and is not affiliated with, endorsed by, or officially operated by the eCommittee, Supreme Court of India, or any government judiciary body.",
                    "Jurisdiction rosters, cause lists, case status records, and court orders are fetched live from official eCourts India portals (services.ecourts.gov.in and hcservices.ecourts.gov.in) on your behalf. Always verify certified copies and final orders directly with the respective Court Registry."
                )
            )
            DrawerDestination.CONTACT_US -> ContactUsContent()
            DrawerDestination.MORE -> MoreLinksContent()
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// SCREEN 6 — IMPORT CASES BACKUP (JSON)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun ImportToolContent(onLaunchImport: () -> Unit) {
    val ecColors = LocalECourtsColors.current
    Box(modifier = Modifier.fillMaxSize()) {
        JudicialWatermarkBackdrop(
            showChakra = true,
            showCourtDome = true,
            showBottomWave = true
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                border = BorderStroke(1.dp, ecColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        JudicialCloudIllustrationBadge(
                            isUpload = true,
                            showDocumentAccent = false,
                            size = 68.dp
                        )
                        Box(
                            modifier = Modifier
                                .width(1.6.dp)
                                .height(52.dp)
                                .background(RoyalBlue.copy(alpha = 0.72f))
                        )
                        Text(
                            text = "Import Cases Backup\n(JSON)",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                        )
                    }

                    Text(
                        text = "Select a previously exported eCourts AI JSON file from your device using Android's secure document picker. Imported cases are synced straight into your cloud My Cases list.",
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    JudicialGradientButton(
                        text = "Choose JSON File to Import",
                        onClick = onLaunchImport,
                        leadingIcon = Icons.Filled.Folder,
                        showDividerAfterLeading = true,
                        showTrailingChevron = true,
                        height = 54.dp,
                        cornerRadius = 18.dp,
                        testTagName = "import_json_button"
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// SCREEN 7 — EXPORT MY CASES (JSON)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun ExportToolContent(savedCasesCount: Int, onLaunchExport: () -> Unit) {
    val ecColors = LocalECourtsColors.current
    Box(modifier = Modifier.fillMaxSize()) {
        JudicialWatermarkBackdrop(
            showChakra = true,
            showCourtDome = true,
            showBottomWave = true
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                border = BorderStroke(1.dp, ecColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        JudicialCloudIllustrationBadge(
                            isUpload = true,
                            showDocumentAccent = true,
                            size = 68.dp
                        )
                        Box(
                            modifier = Modifier
                                .width(1.6.dp)
                                .height(52.dp)
                                .background(RoyalBlue.copy(alpha = 0.72f))
                        )
                        Text(
                            text = "Export My Cases ($savedCasesCount)",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                        )
                    }

                    Text(
                        text = "Save a portable JSON backup of all $savedCasesCount cloud-synced case(s) to your device storage or Drive via Android Storage Access Framework.",
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    JudicialGradientButton(
                        text = "Export Cases to JSON",
                        onClick = onLaunchExport,
                        leadingIcon = Icons.Filled.CloudUpload,
                        showDividerAfterLeading = true,
                        showTrailingChevron = true,
                        height = 54.dp,
                        cornerRadius = 18.dp,
                        testTagName = "export_json_button"
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// SCREEN 8 — SETTINGS (GOOGLE DRIVE, CASE VAULT, AI ENGINE, VOICE, THEME, ACCOUNT)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun SettingsToolContent(
    preferences: UserPreferences,
    userEmail: String?,
    activeAiEngineLabel: String,
    hasPersonalGeminiApiKey: Boolean,
    maskedPersonalGeminiApiKey: String,
    isTestingAiConnection: Boolean,
    aiConnectionTestResult: String?,
    driveState: DriveConnectionState,
    autoHearingAlarmConfig: AutoHearingAlarmConfig = AutoHearingAlarmConfig(),
    readingFontScale: Float = 1.0f,
    courtroomLowGlareMode: Boolean = false,
    onUpdateAutoHearingAlarmConfig: (AutoHearingAlarmConfig) -> Unit = {},
    onUpdateReadingFontScale: (Float) -> Unit = {},
    onToggleCourtroomLowGlare: (Boolean) -> Unit = {},
    onShowWhatsNewV2: () -> Unit = {},
    onConnectGoogleDrive: () -> Unit,
    onDisconnectGoogleDrive: () -> Unit,
    onPickCaseVaultFolder: () -> Unit,
    onResetCaseVaultFolder: () -> Unit,
    onSavePreferences: (UserPreferences) -> Unit,
    onSavePersonalGeminiApiKey: (String) -> Unit,
    onClearPersonalGeminiApiKey: () -> Unit,
    onTestAiConnection: () -> Unit,
    onSignOut: () -> Unit,
    appConfig: AppCustomizationConfig = AppCustomizationConfig(),
    memoriesCount: Int = 0,
    activeScriptsCount: Int = 0,
    totalScriptsCount: Int = 0,
    onUpdateAppConfig: ((AppCustomizationConfig) -> AppCustomizationConfig) -> Unit = {},
    onResetAppConfigDefaults: () -> Unit = {},
    onOpenDrawerDestination: (DrawerDestination) -> Unit = {}
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    var show403Guide by remember(driveState.needsOAuthTestUserFix) {
        mutableStateOf(driveState.needsOAuthTestUserFix)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // v3.0.0 Master App Customization, Developer & Debug Toggle Center
        MasterSettingsCustomizationSection(
            appConfig = appConfig,
            memoriesCount = memoriesCount,
            activeScriptsCount = activeScriptsCount,
            totalScriptsCount = totalScriptsCount,
            onUpdateConfig = onUpdateAppConfig,
            onResetDefaults = onResetAppConfigDefaults,
            onOpenDrawerDestination = onOpenDrawerDestination
        )

        // Unified Elevated Settings Container matching Screen 8 reference layout
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_google_drive_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Google Drive Workspace Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    JudicialCloudIllustrationBadge(
                        isUpload = true,
                        showDocumentAccent = true,
                        size = 64.dp
                    )
                    Box(
                        modifier = Modifier
                            .width(1.2.dp)
                            .height(74.dp)
                            .background(RoyalBlue.copy(alpha = 0.55f))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Google Drive Workspace",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (driveState.isConnected) {
                                        SuccessGreen.copy(alpha = 0.16f)
                                    } else {
                                        ecColors.iceSurface
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (driveState.isConnected) SuccessGreen.copy(alpha = 0.5f) else ecColors.cardBorder
                                    )
                                ) {
                                    Text(
                                        text = if (driveState.isConnected) "Connected" else "Not Connected",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (driveState.isConnected) SuccessGreen else if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = null,
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Text(
                            text = "Store AI-generated Case Details (.docx) and Official Court Order PDFs automatically inside your Google Drive folder '${driveState.rootFolderName} / <Case Title>'. Only files created by eCourts AI are accessed (drive.file scope).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Ice-Blue Root Folder & Account Info Box
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ecColors.iceSurface,
                    border = BorderStroke(1.dp, ecColors.cardBorderSoft),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Link,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Root Folder: ${driveState.rootFolderName} / <Case Title>",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Account: ${driveState.accountEmail ?: userEmail ?: "Signed-in Google Account"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!driveState.lastSyncSummary.isNullOrBlank()) {
                            Text(
                                text = "Last Sync: ${driveState.lastSyncSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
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

                // Connect Google Drive CTA or Connected Actions
                if (!driveState.isConnected) {
                    JudicialGradientButton(
                        text = "Connect Google Drive",
                        onClick = onConnectGoogleDrive,
                        enabled = !driveState.isBusy,
                        isLoading = driveState.isBusy,
                        leadingContent = { JudicialGoogleDriveIcon(size = 24.dp) },
                        showDividerAfterLeading = false,
                        showTrailingChevron = true,
                        height = 50.dp,
                        cornerRadius = 18.dp,
                        testTagName = "settings_connect_drive_button"
                    )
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
                                leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                                showDividerAfterLeading = false,
                                showTrailingChevron = false,
                                height = 46.dp,
                                cornerRadius = 14.dp,
                                testTagName = "settings_open_drive_folder_button",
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
                                .height(46.dp)
                                .testTag("settings_disconnect_drive_button")
                        ) {
                            Text("Disconnect", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                // Warm Amber 403 Error Recovery Banner
                if (!driveState.isConnected) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ecColors.amberAlertFill,
                        border = BorderStroke(1.dp, ecColors.amberAlertBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { show403Guide = !show403Guide }
                            .testTag("settings_drive_403_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = Color(0xFFE5A00D),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (show403Guide) "Hide Error 403 Fix Steps" else "Getting Error 403: access_denied? Fix in 2 Taps",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (show403Guide && !driveState.isConnected) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ecColors.amberAlertFill.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, ecColors.amberAlertBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Fix Error 403 (Testing Mode) — Project $GOOGLE_CLOUD_PROJECT_ID",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "1. Open Audience below → under Test users, tap + Add users → add ${userEmail ?: "your Gmail"} → Save.\n2. Open Drive API below → tap Enable if not enabled.\n3. Return here and tap Retry Drive Connect.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(CLOUD_OAUTH_AUDIENCE_URL))
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DeepJudicialNavy,
                                        contentColor = PureWhite
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("settings_fix_403_audience_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Test User", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(CLOUD_DRIVE_API_ENABLE_URL))
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, ecColors.cardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("settings_enable_drive_api_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Drive API", color = RoyalBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            OutlinedButton(
                                onClick = onConnectGoogleDrive,
                                enabled = !driveState.isBusy,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("settings_retry_drive_connect_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Retry Direct Drive Connect", color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Nested Instant Case Vault Folder Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            JudicialCircleIconBadge(
                                icon = Icons.Filled.Folder,
                                size = 40.dp,
                                iconSize = 21.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Instant Case Vault Folder (Always Ready)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ChevronRight,
                                        contentDescription = null,
                                        tint = RoyalBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "Active Folder: ${driveState.vaultFolderLabel} / <Case Title>",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Works immediately with zero OAuth 403 errors. AI creates/renames <Case Title> subfolders with Case Details (.docx) + Official Order (.pdf) and offers 1-tap Upload to Google Drive App.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPickCaseVaultFolder,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ecColors.cardBorder),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = RoyalBlue
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("settings_pick_case_vault_button")
                            ) {
                                Icon(Icons.Filled.Folder, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Choose Vault Folder", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (!driveState.vaultTreeUri.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = onResetCaseVaultFolder,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ecColors.cardBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = RoyalBlue
                                    ),
                                    modifier = Modifier
                                        .height(44.dp)
                                        .testTag("settings_reset_case_vault_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reset", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // AI Engine & Personal Gemini Key Card (nested)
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

                // v2.0 Auto Hearing Alarms & Courtroom Reading Mode Card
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Alarm, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Auto Hearing Alarms (v2.0)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Automatic Hearing Alarms", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "Auto-ring before upcoming saved hearings (${formatReminderTime12h(autoHearingAlarmConfig.eveningBeforeTime)} eve & ${formatReminderTime12h(autoHearingAlarmConfig.morningOfTime)} morning)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = autoHearingAlarmConfig.enabled,
                                onCheckedChange = { onUpdateAutoHearingAlarmConfig(autoHearingAlarmConfig.copy(enabled = it)) }
                            )
                        }
                        if (autoHearingAlarmConfig.enabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Evening-Before Brief Alarm (8:00 PM)", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = autoHearingAlarmConfig.eveningBeforeEnabled,
                                    onCheckedChange = { onUpdateAutoHearingAlarmConfig(autoHearingAlarmConfig.copy(eveningBeforeEnabled = it)) }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Morning-Of Hearing Alarm (8:30 AM)", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = autoHearingAlarmConfig.morningOfEnabled,
                                    onCheckedChange = { onUpdateAutoHearingAlarmConfig(autoHearingAlarmConfig.copy(morningOfEnabled = it)) }
                                )
                            }
                        }

                        HorizontalDivider(color = ecColors.cardBorderSoft)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.TextFields, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Courtroom Reading Mode",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Low-Glare PDF Order Filter", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "Dims harsh white court PDFs for dimly lit courtrooms",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = courtroomLowGlareMode,
                                onCheckedChange = onToggleCourtroomLowGlare
                            )
                        }
                        Column {
                            Text(
                                text = "Case History Reading Size: ${(readingFontScale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Slider(
                                value = readingFontScale,
                                onValueChange = onUpdateReadingFontScale,
                                valueRange = 0.85f..1.40f
                            )
                        }
                        OutlinedButton(
                            onClick = onShowWhatsNewV2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.NewReleases, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("What's New in eCourts AI v2.0.0", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // AI Voice & Interface + App Theme + Signed-in Account
                AiVoiceInterfaceAndAccountSection(
                    preferences = preferences,
                    userEmail = userEmail,
                    onSavePreferences = onSavePreferences,
                    onSignOut = onSignOut
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// REUSABLE AI ENGINE & VOICE/THEME/ACCOUNT SECTIONS (SHARED BY SETTINGS & PERSONALIZE)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
internal fun AiEngineSettingsCard(
    activeAiEngineLabel: String,
    hasPersonalGeminiApiKey: Boolean,
    maskedPersonalGeminiApiKey: String,
    isTestingAiConnection: Boolean,
    aiConnectionTestResult: String?,
    onSavePersonalGeminiApiKey: (String) -> Unit,
    onClearPersonalGeminiApiKey: () -> Unit,
    onTestAiConnection: () -> Unit
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    var apiKeyDraft by remember { mutableStateOf("") }
    var showKeyText by remember { mutableStateOf(false) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Key,
                        contentDescription = null,
                        tint = Color(0xFFE59A12),
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = "AI Engine & Personal Gemini Key",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = RoyalBlue,
                    modifier = Modifier.size(18.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ecColors.iceSurface,
                border = BorderStroke(1.dp, ecColors.cardBorderSoft),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Active Engine: $activeAiEngineLabel",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = RoyalBlue
                    )
                    Text(
                        text = "Saved Key: $maskedPersonalGeminiApiKey",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Text(
                text = "If Firebase App Check rejects your sideloaded APK on this phone, paste your free Google AI Studio Gemini API key below. It stays privately on this device only (never synced or shared).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = apiKeyDraft,
                onValueChange = { apiKeyDraft = it },
                placeholder = { Text("Personal Gemini API Key (Optional)") },
                singleLine = true,
                visualTransformation = if (showKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKeyText = !showKeyText }) {
                        Icon(
                            imageVector = if (showKeyText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showKeyText) "Hide key" else "Show key",
                            tint = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ecColors.fieldFill,
                    unfocusedContainerColor = ecColors.fieldFill,
                    focusedBorderColor = RoyalBlue,
                    unfocusedBorderColor = ecColors.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_gemini_api_key_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onSavePersonalGeminiApiKey(apiKeyDraft)
                        apiKeyDraft = ""
                    },
                    enabled = apiKeyDraft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepJudicialNavy,
                        contentColor = PureWhite,
                        disabledContainerColor = ecColors.cardBorderSoft,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("settings_save_gemini_key_button")
                ) {
                    Text("Save Key", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onTestAiConnection,
                    enabled = !isTestingAiConnection,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalBlue),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("settings_test_ai_button")
                ) {
                    if (isTestingAiConnection) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = RoyalBlue)
                    } else {
                        Text("Test AI", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalBlue),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Get Free Key", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                if (hasPersonalGeminiApiKey) {
                    OutlinedButton(
                        onClick = onClearPersonalGeminiApiKey,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("settings_clear_gemini_key_button")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Remove Key", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }

            if (!aiConnectionTestResult.isNullOrBlank()) {
                val isOk = aiConnectionTestResult.startsWith("OK")
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isOk) SuccessGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = aiConnectionTestResult,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOk) SuccessGreen else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AiVoiceInterfaceAndAccountSection(
    preferences: UserPreferences,
    userEmail: String?,
    onSavePreferences: (UserPreferences) -> Unit,
    onSignOut: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var voiceAutoSend by remember(preferences) { mutableStateOf(preferences.voiceAutoSend) }
    var themeMode by remember(preferences) { mutableStateOf(preferences.themeEnum) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // AI Voice & Interface Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = null,
                tint = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI Voice & Interface",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                )
                Text(
                    text = "Auto-send voice commands",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Execute spoken commands immediately after dictation finishes.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = voiceAutoSend,
                onCheckedChange = { checked ->
                    voiceAutoSend = checked
                    onSavePreferences(preferences.copy(voiceAutoSend = checked))
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PureWhite,
                    checkedTrackColor = ElectricBlue,
                    uncheckedThumbColor = PureWhite,
                    uncheckedTrackColor = ecColors.cardBorder
                )
            )
        }

        HorizontalDivider(color = ecColors.cardBorderSoft)

        // App Theme Row with 3-segment pill selector (System | Light | Dark)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Palette,
                contentDescription = null,
                tint = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = "App Theme",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
            )
            Spacer(modifier = Modifier.width(4.dp))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    val selected = themeMode == mode
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) DeepJudicialNavy else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) DeepJudicialNavy else ecColors.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                themeMode = mode
                                onSavePreferences(preferences.copy(themeMode = mode.name))
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = ecColors.cardBorderSoft)

        // Signed-in Account Row + Sign Out Action
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Signed-in Account",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                    )
                    Text(
                        text = userEmail ?: "Google Account Connected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = RoyalBlue,
                    modifier = Modifier.size(18.dp)
                )
            }

            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.48f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("settings_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// SCREEN 9 — PERSONALIZE (DEFAULT JURISDICTION + AI ENGINE + VOICE/THEME + ACCOUNT)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun PersonalizeToolContent(
    preferences: UserPreferences,
    userEmail: String?,
    activeAiEngineLabel: String,
    hasPersonalGeminiApiKey: Boolean,
    maskedPersonalGeminiApiKey: String,
    isTestingAiConnection: Boolean,
    aiConnectionTestResult: String?,
    onSavePreferences: (UserPreferences) -> Unit,
    onSavePersonalGeminiApiKey: (String) -> Unit,
    onClearPersonalGeminiApiKey: () -> Unit,
    onTestAiConnection: () -> Unit,
    onSignOut: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var tier by remember(preferences) { mutableStateOf(preferences.tierEnum) }
    var state by remember(preferences) {
        mutableStateOf(
            preferences.defaultState?.takeIf { it.isNotBlank() }
                ?: IndianCourtDirectory.fallbackStatesForTier(tier).firstOrNull().orEmpty()
        )
    }
    var district by remember(preferences) {
        mutableStateOf(
            preferences.defaultDistrict?.takeIf { it.isNotBlank() }
                ?: IndianCourtDirectory.fallbackDistrictsFor(tier, state).firstOrNull().orEmpty()
        )
    }
    var complex by remember(preferences) {
        mutableStateOf(preferences.defaultCourtComplex.orEmpty())
    }

    val states = remember(tier) { IndianCourtDirectory.fallbackStatesForTier(tier) }
    val districts = remember(tier, state) { IndianCourtDirectory.fallbackDistrictsFor(tier, state) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Default Court Jurisdiction Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    JudicialCircleIconBadge(
                        icon = Icons.Filled.LocationOn,
                        size = 40.dp,
                        iconSize = 21.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Default Court Jurisdiction",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                        )
                        Text(
                            text = "Auto-syncs live rosters for your preferred court on launch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Segmented District Court / High Court Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(ecColors.iceSurface)
                        .border(1.dp, ecColors.cardBorder, RoundedCornerShape(22.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CourtTier.entries.forEach { t ->
                        val active = t == tier
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (active) {
                                        Brush.horizontalGradient(listOf(RoyalBlue, DeepJudicialNavy))
                                    } else {
                                        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                    }
                                )
                                .clickable {
                                    tier = t
                                    state = IndianCourtDirectory.fallbackStatesForTier(t).firstOrNull().orEmpty()
                                    district = IndianCourtDirectory.fallbackDistrictsFor(t, state).firstOrNull().orEmpty()
                                    complex = ""
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = t.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (active) PureWhite else if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                                maxLines = 1
                            )
                        }
                    }
                }

                CourtDropdownSelector(
                    label = when (tier) {
                        CourtTier.HIGH_COURT -> "Default High Court"
                        CourtTier.SUPREME_COURT -> "Default Supreme Court"
                        CourtTier.DISTRICT_COURT -> "Default State"
                    },
                    selectedValue = state,
                    options = states,
                    onSelect = { s ->
                        state = s
                        district = IndianCourtDirectory.fallbackDistrictsFor(tier, s).firstOrNull().orEmpty()
                        complex = ""
                    }
                )
                CourtDropdownSelector(
                    label = when (tier) {
                        CourtTier.HIGH_COURT -> "Default Bench"
                        CourtTier.SUPREME_COURT -> "Default Seat"
                        CourtTier.DISTRICT_COURT -> "Default District"
                    },
                    selectedValue = district,
                    options = districts,
                    onSelect = { d ->
                        district = d
                        complex = ""
                    }
                )
                OutlinedTextField(
                    value = complex,
                    onValueChange = { complex = it },
                    label = { Text("Preferred Court Complex (Optional)") },
                    placeholder = { Text("Leave blank to auto-pick first live complex") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ecColors.fieldFill,
                        unfocusedContainerColor = ecColors.fieldFill,
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = ecColors.cardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                JudicialGradientButton(
                    text = "Save Default Jurisdiction",
                    onClick = {
                        onSavePreferences(
                            preferences.copy(
                                defaultCourtTier = tier.name,
                                defaultState = state,
                                defaultDistrict = district,
                                defaultCourtComplex = complex.trim().takeIf { it.isNotEmpty() }
                            )
                        )
                    },
                    showTrailingChevron = false,
                    height = 50.dp,
                    cornerRadius = 16.dp,
                    testTagName = "save_personalize_button"
                )
            }
        }

        // AI Engine & Personal Gemini Key Card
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

        // AI Voice, App Theme & Signed-in Account Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(16.dp)) {
                AiVoiceInterfaceAndAccountSection(
                    preferences = preferences,
                    userEmail = userEmail,
                    onSavePreferences = onSavePreferences,
                    onSignOut = onSignOut
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// COURT COMPLEX LOCATOR, HELP, PRIVACY, DISCLAIMER, CONTACT & MORE
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun CourtLocatorContent(
    query: String,
    courtTier: CourtTier,
    selectedState: String,
    selectedDistrict: String,
    liveComplexes: List<String>,
    onQueryChange: (String) -> Unit
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    val filteredComplexes = remember(query, liveComplexes) {
        val q = query.trim()
        if (q.isEmpty()) liveComplexes
        else liveComplexes.filter { it.contains(q, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search court complex, city, or High Court…") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalBlue) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = RoyalBlue,
                unfocusedBorderColor = ecColors.cardBorder
            ),
            modifier = Modifier.fillMaxWidth().testTag("locator_search_input")
        )

        if (query.trim().isNotEmpty()) {
            JudicialGradientButton(
                text = "Search \"${query.trim()}\" in Google Maps",
                onClick = {
                    val mapQuery = "${query.trim()} Court Complex India"
                    val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(mapQuery)}")
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, geoUri)) }
                },
                leadingIcon = Icons.Filled.Navigation,
                showDividerAfterLeading = false,
                showTrailingChevron = true,
                height = 48.dp,
                cornerRadius = 16.dp,
                testTagName = "locator_direct_maps_button"
            )
        }

        Text(
            text = if (selectedDistrict.isNotBlank()) {
                "Live Synced Complexes • $selectedDistrict, $selectedState (${filteredComplexes.size})"
            } else {
                "Live Synced Court Complexes (${filteredComplexes.size})"
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = RoyalBlue
        )

        if (filteredComplexes.isEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ecColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "No matching complex in currently synced district.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Select any State & District in Case Status or Cause List to sync its live complexes, or tap the button above to search directly in Google Maps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(filteredComplexes, key = { idx, complexName -> "${idx}_$complexName" }) { _, complexName ->
                    LiveCourtComplexCard(
                        complexName = complexName,
                        courtTier = courtTier,
                        state = selectedState,
                        district = selectedDistrict,
                        onNavigate = {
                            val searchTerm = listOf(complexName, selectedDistrict, selectedState, "India")
                                .filter { it.isNotBlank() }
                                .joinToString(", ")
                            val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(searchTerm)}")
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveCourtComplexCard(
    complexName: String,
    courtTier: CourtTier,
    state: String,
    district: String,
    onNavigate: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, ecColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ecColors.iceSurface,
                border = BorderStroke(1.dp, ecColors.cardBorderSoft)
            ) {
                Text(
                    text = courtTier.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = RoyalBlue,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(
                text = complexName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
            )
            Text(
                text = listOf(district, state).filter { it.isNotBlank() }.joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onNavigate,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ecColors.cardBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalBlue),
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Filled.Navigation, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Navigate in Maps", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun InfoCardContent(title: String, paragraphs: List<String>) {
    val ecColors = LocalECourtsColors.current
    Box(modifier = Modifier.fillMaxSize()) {
        JudicialWatermarkBackdrop(showChakra = true, showCourtDome = true, showBottomWave = true)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                border = BorderStroke(1.dp, ecColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        JudicialCircleIconBadge(
                            icon = Icons.Filled.Info,
                            size = 40.dp,
                            iconSize = 21.dp
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                        )
                    }
                    paragraphs.forEach { para ->
                        Text(
                            text = para,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactUsContent() {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    Box(modifier = Modifier.fillMaxSize()) {
        JudicialWatermarkBackdrop(showChakra = true, showCourtDome = true, showBottomWave = true)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                border = BorderStroke(1.dp, ecColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        JudicialCircleIconBadge(
                            icon = Icons.Filled.Email,
                            size = 42.dp,
                            iconSize = 22.dp
                        )
                        Text(
                            text = "Support & Feedback",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                        )
                    }
                    Text(
                        text = "Have suggestions for new court complexes, AI commands, or docket tools? Reach out anytime.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    JudicialGradientButton(
                        text = "Email Support",
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:support@ecourtsai.app")
                                putExtra(Intent.EXTRA_SUBJECT, "eCourts AI Feedback")
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        leadingIcon = Icons.Filled.Email,
                        showDividerAfterLeading = true,
                        showTrailingChevron = true,
                        height = 52.dp,
                        cornerRadius = 18.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreLinksContent() {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    val portals = listOf(
        "Official eCourts District Portal" to "https://services.ecourts.gov.in/ecourtindia_v6/",
        "Official High Court Services" to "https://hcservices.ecourts.gov.in/hcservices/",
        "Supreme Court of India" to "https://www.sci.gov.in/",
        "National Judicial Data Grid (NJDG)" to "https://njdg.ecourts.gov.in/"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        JudicialWatermarkBackdrop(showChakra = true, showCourtDome = true, showBottomWave = true)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(portals) { (label, url) ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                            )
                            Text(
                                text = url,
                                style = MaterialTheme.typography.bodySmall,
                                color = RoyalBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(ecColors.iconBadgeFill),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open $label",
                                tint = RoyalBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
