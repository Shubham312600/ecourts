package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Signpost
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.AiPersonaStyle
import com.example.data.AppCustomizationConfig
import com.example.data.AppCustomizationEngine
import com.example.data.AppWorkspaceMode
import com.example.data.AutoHearingAlarmConfig
import com.example.data.DrawerPreset
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.data.VehicleAiThinkingMode
import com.example.data.VehicleDrawerDestination
import com.example.data.VehicleDrawerGroup
import com.example.data.VehicleSettingsSection
import com.example.data.VehicleTab
import com.example.ui.components.drawCourtDomeArchitecture
import com.example.ui.components.drawHeaderCyanWave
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

internal fun vehicleDrawerIconFor(dest: VehicleDrawerDestination): ImageVector = when (dest) {
    VehicleDrawerDestination.LIVE_CHALLAN -> Icons.AutoMirrored.Filled.ReceiptLong
    VehicleDrawerDestination.VAHAN_RC -> Icons.Filled.DirectionsCar
    VehicleDrawerDestination.PUCC_CHECK -> Icons.Filled.VerifiedUser
    VehicleDrawerDestination.VIRTUAL_COURT -> Icons.Filled.Gavel
    VehicleDrawerDestination.FASTAG_HUB -> Icons.Filled.CreditCard
    VehicleDrawerDestination.SARATHI_DL -> Icons.Filled.Badge
    VehicleDrawerDestination.DRIVING_EXAM -> Icons.Filled.Quiz
    VehicleDrawerDestination.ROAD_SIGNS -> Icons.Filled.Signpost
    VehicleDrawerDestination.TRAFFIC_PENALTIES -> Icons.Filled.Balance
    VehicleDrawerDestination.RTO_DIRECTORY -> Icons.Filled.LocationOn
    VehicleDrawerDestination.RESALE_ESTIMATOR -> Icons.Filled.Calculate
    VehicleDrawerDestination.FUEL_PRICES -> Icons.Filled.LocalGasStation
    VehicleDrawerDestination.VEHICLE_AI_CHAT -> Icons.Filled.AutoAwesome
    VehicleDrawerDestination.SHORTCUT_MANAGER -> Icons.Filled.Bolt
    VehicleDrawerDestination.AI_MEMORY -> Icons.Filled.Psychology
    VehicleDrawerDestination.APP_SCRIPTS -> Icons.Filled.Extension
    VehicleDrawerDestination.SETTINGS -> Icons.Filled.Settings
    VehicleDrawerDestination.CITY_SELECTOR -> Icons.Filled.LocationOn
    VehicleDrawerDestination.REMINDERS -> Icons.Filled.NotificationsActive
    VehicleDrawerDestination.PROFILE -> Icons.Filled.AccountCircle
}

private fun vehicleSectionIconFor(section: VehicleSettingsSection): ImageVector = when (section) {
    VehicleSettingsSection.HOME_DASHBOARD -> Icons.Filled.Home
    VehicleSettingsSection.INSURANCE -> Icons.Filled.Shield
    VehicleSettingsSection.MY_GARAGE -> Icons.Filled.DirectionsCar
    VehicleSettingsSection.SERVICES -> Icons.Filled.Build
    VehicleSettingsSection.VEHICLE_AI -> Icons.Filled.AutoAwesome
    VehicleSettingsSection.LIVE_PORTALS_CAPTCHA -> Icons.Filled.Security
    VehicleSettingsSection.SIDEBAR_DRAWER -> Icons.Filled.Menu
    VehicleSettingsSection.DISPLAY_ALERTS_SYSTEM -> Icons.Filled.Palette
}

private fun vehicleSectionAccentFor(section: VehicleSettingsSection): Color = when (section) {
    VehicleSettingsSection.HOME_DASHBOARD -> VehicleRoyalBlue
    VehicleSettingsSection.INSURANCE -> Color(0xFF0D9488)
    VehicleSettingsSection.MY_GARAGE -> Color(0xFF2563EB)
    VehicleSettingsSection.SERVICES -> Color(0xFF7C3AED)
    VehicleSettingsSection.VEHICLE_AI -> CyanHighlight
    VehicleSettingsSection.LIVE_PORTALS_CAPTCHA -> SuccessGreen
    VehicleSettingsSection.SIDEBAR_DRAWER -> Color(0xFF6366F1)
    VehicleSettingsSection.DISPLAY_ALERTS_SYSTEM -> Color(0xFFEC4899)
}

private data class VehicleSearchableToggleEntry(
    val title: String,
    val subtitle: String,
    val section: VehicleSettingsSection,
    val keywords: String,
    val checked: Boolean? = null,
    val onToggle: ((Boolean) -> Unit)? = null
)

// ═══════════════════════════════════════════════════════════════════════════════
// eVEHICLE LEFT-SIDE NAVIGATION DRAWER (Mirrors ECourtsDrawerSheet)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun VehicleDrawerSheet(
    userEmail: String?,
    userName: String?,
    selectedCity: String,
    garageVehiclesCount: Int,
    isSettingsOpen: Boolean,
    appConfig: AppCustomizationConfig,
    activeWorkspaceMode: AppWorkspaceMode,
    onSwitchWorkspace: (AppWorkspaceMode) -> Unit,
    onSelectDestination: (VehicleDrawerDestination) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerShape = RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp),
        windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        modifier = Modifier.width(314.dp)
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // Full-bleed Navy / Royal Blue Architectural Header matching eCourts Drawer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(DeepJudicialNavy, VehicleDeepBlue, VehicleRoyalBlue)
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
                        primaryColor = Color(0xFF42A5F5).copy(alpha = 0.30f),
                        accentColor = Color(0xFFC2EBFF).copy(alpha = 0.48f),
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
                        Surface(
                            shape = CircleShape,
                            color = PureWhite.copy(alpha = 0.16f),
                            border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.85f)),
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.DirectionsCar,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(1.2.dp)
                                .height(46.dp)
                                .background(PureWhite.copy(alpha = 0.52f))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "eVehicle",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = DisplaySerifFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$selectedCity · $garageVehiclesCount in Garage",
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
                            text = "MOBILITY  •  COMPLIANCE  •  AI",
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
                                .testTag("vehicle_drawer_workspace_${mode.name.lowercase()}")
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

            // Customizable eVehicle Drawer Navigation List
            val groupedItems = remember(appConfig) {
                val visible = AppCustomizationEngine.visibleVehicleDrawerItems(appConfig)
                if (appConfig.vehicleDrawerGroupedSections) {
                    VehicleDrawerGroup.entries.mapNotNull { group ->
                        val items = visible.filter { AppCustomizationEngine.vehicleDrawerGroupFor(it) == group }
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
                        val isSelected = isSettingsOpen && dest == VehicleDrawerDestination.SETTINGS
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
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                                .testTag("vehicle_drawer_item_${dest.name.lowercase()}")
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
                                        imageVector = vehicleDrawerIconFor(dest),
                                        contentDescription = dest.title,
                                        tint = if (isSelected) RoyalBlue else if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = dest.title,
                                        style = MaterialTheme.typography.titleSmall,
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
                                    modifier = Modifier.size(19.dp)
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

            // Footer with Signed-In Account & Version
            Surface(
                color = if (ecColors.isDark) Color(0xFF0A1B3C) else Color(0xFFEFF6FF),
                border = BorderStroke(0.8.dp, ecColors.cardBorderSoft),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userName?.takeIf { it.isNotBlank() } ?: "eVehicle Account",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = userEmail ?: "Cloud Synced",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = VehicleRoyalBlue.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (ecColors.isDark) CyanHighlight else VehicleRoyalBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// eVEHICLE SECTION-WISE CUSTOMIZABLE SETTINGS HUB (Mirrors SettingsHubScreen)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun VehicleSettingsHubScreen(
    activeSection: VehicleSettingsSection?,
    onSelectSection: (VehicleSettingsSection?) -> Unit,
    onClose: () -> Unit,
    preferences: UserPreferences,
    userEmail: String?,
    vehicleThinkingMode: VehicleAiThinkingMode,
    activeVehicleEngineLabel: String,
    hasPersonalGeminiApiKey: Boolean,
    maskedPersonalGeminiApiKey: String,
    isTestingAiConnection: Boolean,
    aiConnectionTestResult: String?,
    autoHearingAlarmConfig: AutoHearingAlarmConfig,
    readingFontScale: Float,
    appConfig: AppCustomizationConfig,
    settingsCloudSynced: Boolean,
    memoriesCount: Int,
    activeScriptsCount: Int,
    totalScriptsCount: Int,
    onUpdateAppConfig: ((AppCustomizationConfig) -> AppCustomizationConfig) -> Unit,
    onToggleVehicleTab: (VehicleTab, Boolean) -> Unit,
    onToggleVehicleDrawerItem: (VehicleDrawerDestination, Boolean) -> Unit,
    onMoveVehicleDrawerItem: (VehicleDrawerDestination, Int) -> Unit,
    onApplyVehicleDrawerPreset: (DrawerPreset) -> Unit,
    onToggleVehicleMinimalMode: (Boolean) -> Unit,
    onResetVehicleSection: (VehicleSettingsSection) -> Unit,
    onResetAllVehicleSettings: () -> Unit,
    onSelectVehicleThinkingMode: (VehicleAiThinkingMode) -> Unit,
    onSelectAiPersona: (AiPersonaStyle) -> Unit,
    onSavePreferences: (UserPreferences) -> Unit,
    onUpdateAutoHearingAlarmConfig: (AutoHearingAlarmConfig) -> Unit,
    onUpdateReadingFontScale: (Float) -> Unit,
    onSavePersonalGeminiApiKey: (String) -> Unit,
    onClearPersonalGeminiApiKey: () -> Unit,
    onTestAiConnection: () -> Unit,
    onOpenECourtsSettings: () -> Unit,
    onOpenAiMemory: () -> Unit,
    onOpenAppScripts: () -> Unit,
    onOpenShortcutManager: () -> Unit = {},
    onShowWhatsNew: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler {
        if (activeSection != null) onSelectSection(null) else onClose()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(DeepJudicialNavy, VehicleDeepBlue, VehicleRoyalBlue)))
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = { if (activeSection != null) onSelectSection(null) else onClose() }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = PureWhite
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeSection?.title ?: "eVehicle Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeSection?.subtitle ?: "Customize every section, tab, AI tool & drawer with toggles",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (activeSection == null) {
                VehicleSettingsCategoryHubBody(
                    preferences = preferences,
                    userEmail = userEmail,
                    vehicleThinkingMode = vehicleThinkingMode,
                    autoHearingAlarmConfig = autoHearingAlarmConfig,
                    readingFontScale = readingFontScale,
                    appConfig = appConfig,
                    settingsCloudSynced = settingsCloudSynced,
                    memoriesCount = memoriesCount,
                    activeScriptsCount = activeScriptsCount,
                    totalScriptsCount = totalScriptsCount,
                    onSelectSection = onSelectSection,
                    onUpdateAppConfig = onUpdateAppConfig,
                    onToggleVehicleTab = onToggleVehicleTab,
                    onToggleVehicleDrawerItem = onToggleVehicleDrawerItem,
                    onToggleVehicleMinimalMode = onToggleVehicleMinimalMode,
                    onResetAllVehicleSettings = onResetAllVehicleSettings,
                    onUpdateAutoHearingAlarmConfig = onUpdateAutoHearingAlarmConfig,
                    onSavePreferences = onSavePreferences,
                    onOpenECourtsSettings = onOpenECourtsSettings,
                    onOpenAiMemory = onOpenAiMemory,
                    onOpenAppScripts = onOpenAppScripts,
                    onOpenShortcutManager = onOpenShortcutManager,
                    onShowWhatsNew = onShowWhatsNew,
                    onSignOut = onSignOut
                )
            } else {
                VehicleSettingsSectionDetailBody(
                    section = activeSection,
                    preferences = preferences,
                    vehicleThinkingMode = vehicleThinkingMode,
                    activeVehicleEngineLabel = activeVehicleEngineLabel,
                    hasPersonalGeminiApiKey = hasPersonalGeminiApiKey,
                    maskedPersonalGeminiApiKey = maskedPersonalGeminiApiKey,
                    isTestingAiConnection = isTestingAiConnection,
                    aiConnectionTestResult = aiConnectionTestResult,
                    autoHearingAlarmConfig = autoHearingAlarmConfig,
                    readingFontScale = readingFontScale,
                    appConfig = appConfig,
                    memoriesCount = memoriesCount,
                    activeScriptsCount = activeScriptsCount,
                    totalScriptsCount = totalScriptsCount,
                    onUpdateAppConfig = onUpdateAppConfig,
                    onToggleVehicleTab = onToggleVehicleTab,
                    onToggleVehicleDrawerItem = onToggleVehicleDrawerItem,
                    onMoveVehicleDrawerItem = onMoveVehicleDrawerItem,
                    onApplyVehicleDrawerPreset = onApplyVehicleDrawerPreset,
                    onResetSection = onResetVehicleSection,
                    onSelectVehicleThinkingMode = onSelectVehicleThinkingMode,
                    onSelectAiPersona = onSelectAiPersona,
                    onSavePreferences = onSavePreferences,
                    onUpdateAutoHearingAlarmConfig = onUpdateAutoHearingAlarmConfig,
                    onUpdateReadingFontScale = onUpdateReadingFontScale,
                    onSavePersonalGeminiApiKey = onSavePersonalGeminiApiKey,
                    onClearPersonalGeminiApiKey = onClearPersonalGeminiApiKey,
                    onTestAiConnection = onTestAiConnection,
                    onOpenAiMemory = onOpenAiMemory,
                    onOpenAppScripts = onOpenAppScripts,
                    onOpenShortcutManager = onOpenShortcutManager
                )
            }
        }
    }
}

@Composable
private fun VehicleSettingsCategoryHubBody(
    preferences: UserPreferences,
    userEmail: String?,
    vehicleThinkingMode: VehicleAiThinkingMode,
    autoHearingAlarmConfig: AutoHearingAlarmConfig,
    readingFontScale: Float,
    appConfig: AppCustomizationConfig,
    settingsCloudSynced: Boolean,
    memoriesCount: Int,
    activeScriptsCount: Int,
    totalScriptsCount: Int,
    onSelectSection: (VehicleSettingsSection) -> Unit,
    onUpdateAppConfig: ((AppCustomizationConfig) -> AppCustomizationConfig) -> Unit,
    onToggleVehicleTab: (VehicleTab, Boolean) -> Unit,
    onToggleVehicleDrawerItem: (VehicleDrawerDestination, Boolean) -> Unit,
    onToggleVehicleMinimalMode: (Boolean) -> Unit,
    onResetAllVehicleSettings: () -> Unit,
    onUpdateAutoHearingAlarmConfig: (AutoHearingAlarmConfig) -> Unit,
    onSavePreferences: (UserPreferences) -> Unit,
    onOpenECourtsSettings: () -> Unit,
    onOpenAiMemory: () -> Unit,
    onOpenAppScripts: () -> Unit,
    onOpenShortcutManager: () -> Unit,
    onShowWhatsNew: () -> Unit,
    onSignOut: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var searchQuery by remember { mutableStateOf("") }
    var showResetAllConfirm by remember { mutableStateOf(false) }

    val searchableEntries = remember(appConfig, preferences, autoHearingAlarmConfig) {
        buildList {
            // Vehicle Tabs
            VehicleTab.entries.forEach { tab ->
                val sec = when (tab) {
                    VehicleTab.HOME -> VehicleSettingsSection.HOME_DASHBOARD
                    VehicleTab.INSURANCE -> VehicleSettingsSection.INSURANCE
                    VehicleTab.MY_GARAGE -> VehicleSettingsSection.MY_GARAGE
                    VehicleTab.SERVICES -> VehicleSettingsSection.SERVICES
                    VehicleTab.AI -> VehicleSettingsSection.VEHICLE_AI
                }
                add(
                    VehicleSearchableToggleEntry(
                        title = "Show ${tab.label} Tab",
                        subtitle = "Show or hide ${tab.label} in eVehicle bottom bar",
                        section = sec,
                        keywords = "tab bottom bar hide show ${tab.label} ${tab.name}",
                        checked = AppCustomizationEngine.isVehicleTabEnabled(appConfig, tab),
                        onToggle = { onToggleVehicleTab(tab, it) }
                    )
                )
            }
            // Home
            add(VehicleSearchableToggleEntry("Hero Live-Fetch Carousel", "Swipeable e-Challan, Vahan RC & PUCC cards", VehicleSettingsSection.HOME_DASHBOARD, "carousel banner hero home", appConfig.showVehicleHomeCarousel) { v -> onUpdateAppConfig { it.copy(showVehicleHomeCarousel = v) } })
            add(VehicleSearchableToggleEntry("IND License Plate Search Bar", "Quick vehicle number search bar on Home", VehicleSettingsSection.HOME_DASHBOARD, "plate search ind number home", appConfig.showVehicleHomePlateSearch) { v -> onUpdateAppConfig { it.copy(showVehicleHomePlateSearch = v) } })
            add(VehicleSearchableToggleEntry("Top Features 4×2 Grid", "RC, Challan, Insurance, RTO, PUCC, FASTag grid", VehicleSettingsSection.HOME_DASHBOARD, "top features grid icons home", appConfig.showVehicleHomeTopFeatures) { v -> onUpdateAppConfig { it.copy(showVehicleHomeTopFeatures = v) } })
            add(VehicleSearchableToggleEntry("My Garage Summary Card", "Quick garage status card on Home", VehicleSettingsSection.HOME_DASHBOARD, "garage summary card home", appConfig.showVehicleHomeGarageSummary) { v -> onUpdateAppConfig { it.copy(showVehicleHomeGarageSummary = v) } })
            add(VehicleSearchableToggleEntry("eVehicle AI Promo Banner", "Quick AI assistant card on Home", VehicleSettingsSection.HOME_DASHBOARD, "ai promo banner home", appConfig.showVehicleHomeAiPromo) { v -> onUpdateAppConfig { it.copy(showVehicleHomeAiPromo = v) } })
            add(VehicleSearchableToggleEntry("City Selector in Top Bar", "Display current city picker under eVehicle title", VehicleSettingsSection.HOME_DASHBOARD, "city top bar location", appConfig.showVehicleTopBarCity) { v -> onUpdateAppConfig { it.copy(showVehicleTopBarCity = v) } })
            add(VehicleSearchableToggleEntry("My Garage Pill in Top Bar", "Show quick Garage pill shortcut in top header", VehicleSettingsSection.HOME_DASHBOARD, "garage pill top bar shortcut", appConfig.showVehicleTopBarGaragePill) { v -> onUpdateAppConfig { it.copy(showVehicleTopBarGaragePill = v) } })

            // Insurance
            add(VehicleSearchableToggleEntry("Insurance Hero Banner", "Top Car & Bike Insurance overview card", VehicleSettingsSection.INSURANCE, "insurance hero banner", appConfig.showVehicleInsuranceHero) { v -> onUpdateAppConfig { it.copy(showVehicleInsuranceHero = v) } })
            add(VehicleSearchableToggleEntry("Car & Bike Compare Cards", "2-column quick comparison shortcuts", VehicleSettingsSection.INSURANCE, "car bike compare cards insurance", appConfig.showVehicleInsuranceQuickCards) { v -> onUpdateAppConfig { it.copy(showVehicleInsuranceQuickCards = v) } })
            add(VehicleSearchableToggleEntry("Your Garage Policies Tracker", "Tracked expiry list with Remind buttons", VehicleSettingsSection.INSURANCE, "garage policies tracker insurance", appConfig.showVehicleInsuranceGaragePolicies) { v -> onUpdateAppConfig { it.copy(showVehicleInsuranceGaragePolicies = v) } })
            add(VehicleSearchableToggleEntry("Motor Insurance Guide Cards", "Comprehensive vs Third Party educational guides", VehicleSettingsSection.INSURANCE, "insurance guides comprehensive third party", appConfig.showVehicleInsuranceGuides) { v -> onUpdateAppConfig { it.copy(showVehicleInsuranceGuides = v) } })

            // My Garage
            add(VehicleSearchableToggleEntry("Royal Blue Podium Showcase", "Hero stage displaying selected vehicle & plate", VehicleSettingsSection.MY_GARAGE, "podium stage showcase garage", appConfig.showGaragePodiumShowcase) { v -> onUpdateAppConfig { it.copy(showGaragePodiumShowcase = v) } })
            add(VehicleSearchableToggleEntry("Full RC & Challan Action Pills", "Quick Full RC Dossier & Pending Challans pills", VehicleSettingsSection.MY_GARAGE, "rc challan pills garage", appConfig.showGarageQuickActionPills) { v -> onUpdateAppConfig { it.copy(showGarageQuickActionPills = v) } })
            add(VehicleSearchableToggleEntry("Compliance Alerts Sub-Tab", "Show Alerts tab inside My Garage", VehicleSettingsSection.MY_GARAGE, "alerts sub tab garage", appConfig.showGarageAlertsSubTab) { v -> onUpdateAppConfig { it.copy(showGarageAlertsSubTab = v) } })
            add(VehicleSearchableToggleEntry("Documents Vault Sub-Tab", "Attach & open local RC, Insurance & PUCC PDFs", VehicleSettingsSection.MY_GARAGE, "documents vault sub tab garage", appConfig.showGarageDocumentsSubTab) { v -> onUpdateAppConfig { it.copy(showGarageDocumentsSubTab = v) } })
            add(VehicleSearchableToggleEntry("Auto-Sync Live RC/Challan to Garage", "Automatically update matching garage vehicles after fetch", VehicleSettingsSection.MY_GARAGE, "auto sync live garage rc challan", appConfig.autoSyncLiveVehicleToGarage) { v -> onUpdateAppConfig { it.copy(autoSyncLiveVehicleToGarage = v) } })

            // Services
            add(VehicleSearchableToggleEntry("Exclusive Driving & Traffic Cards", "Driving Exam, Road Signs, School & MV Act Fines", VehicleSettingsSection.SERVICES, "exclusive driving exam road signs services", appConfig.showServicesExclusiveCards) { v -> onUpdateAppConfig { it.copy(showServicesExclusiveCards = v) } })
            add(VehicleSearchableToggleEntry("Other Services Grid", "Fuel, Resale Value, RTO Directory & Virtual Court", VehicleSettingsSection.SERVICES, "other services fuel resale rto virtual court", appConfig.showServicesOtherTools) { v -> onUpdateAppConfig { it.copy(showServicesOtherTools = v) } })
            add(VehicleSearchableToggleEntry("Cars Services Grid", "Car Insurance, Challan, FASTag, RC & PUCC grid", VehicleSettingsSection.SERVICES, "cars grid services", appConfig.showServicesCarsGrid) { v -> onUpdateAppConfig { it.copy(showServicesCarsGrid = v) } })
            add(VehicleSearchableToggleEntry("Two Wheelers Services Grid", "Bike Insurance, Challan, Value & DL Practice", VehicleSettingsSection.SERVICES, "two wheelers bike grid services", appConfig.showServicesTwoWheelersGrid) { v -> onUpdateAppConfig { it.copy(showServicesTwoWheelersGrid = v) } })

            // eVehicle AI
            add(VehicleSearchableToggleEntry("eVehicle AI Animated Hero Stage", "Show animated AI companion stage in eVehicle AI", VehicleSettingsSection.VEHICLE_AI, "ai hero banner companion stage", appConfig.showVehicleAiHeroBanner) { v -> onUpdateAppConfig { it.copy(showVehicleAiHeroBanner = v) } })
            add(VehicleSearchableToggleEntry("Chat History, New, Memory & Scripts Bar", "Show pill control bar under eVehicle AI banner", VehicleSettingsSection.VEHICLE_AI, "history new memory scripts bar ai", appConfig.showVehicleAiHistoryBar) { v -> onUpdateAppConfig { it.copy(showVehicleAiHistoryBar = v) } })
            add(VehicleSearchableToggleEntry("Thinking Mode Switcher Strip", "Switch between 3.5 Flash Lite, Balanced & Unrestricted Thinking", VehicleSettingsSection.VEHICLE_AI, "thinking mode strip gemini 3.5 flash lite", appConfig.showVehicleAiThinkingBar) { v -> onUpdateAppConfig { it.copy(showVehicleAiThinkingBar = v) } })
            add(VehicleSearchableToggleEntry("AI Quick-Command Chips", "Show Live Challan, Vahan RC & Garage Audit chips", VehicleSettingsSection.VEHICLE_AI, "quick chips prompts ai", appConfig.showVehicleAiQuickChips) { v -> onUpdateAppConfig { it.copy(showVehicleAiQuickChips = v) } })
            add(VehicleSearchableToggleEntry("Voice Mic Button in AI Composer", "Dictate vehicle queries & plates hands-free", VehicleSettingsSection.VEHICLE_AI, "voice mic speech ai", appConfig.showVehicleAiVoiceButton) { v -> onUpdateAppConfig { it.copy(showVehicleAiVoiceButton = v) } })
            add(VehicleSearchableToggleEntry("File Attachment Button in AI Composer", "Attach Challan/RC PDFs or images for AI analysis", VehicleSettingsSection.VEHICLE_AI, "attach file pdf image ai", appConfig.showVehicleAiAttachmentButton) { v -> onUpdateAppConfig { it.copy(showVehicleAiAttachmentButton = v) } })
            add(VehicleSearchableToggleEntry("Full-Screen AI Chat Toggle", "Expand eVehicle AI chat to full screen", VehicleSettingsSection.VEHICLE_AI, "full screen expand ai", appConfig.showVehicleAiFullScreenButton) { v -> onUpdateAppConfig { it.copy(showVehicleAiFullScreenButton = v) } })
            add(VehicleSearchableToggleEntry("Voice Auto-Send", "Automatically send spoken eVehicle AI prompts", VehicleSettingsSection.VEHICLE_AI, "voice auto send speech", preferences.voiceAutoSend) { v -> onSavePreferences(preferences.copy(voiceAutoSend = v)) })
            add(VehicleSearchableToggleEntry("Auto-Save Chat History to Cloud", "Sync eVehicle AI conversations to Firebase across reinstalls", VehicleSettingsSection.VEHICLE_AI, "auto save chat history cloud sync", appConfig.autoSaveChatHistory) { v -> onUpdateAppConfig { it.copy(autoSaveChatHistory = v) } })
            add(VehicleSearchableToggleEntry("Personal Gemini API Key", "Configure your own Gemini key & test AI connection", VehicleSettingsSection.VEHICLE_AI, "gemini api key test connection", null, null))

            // Live Portals & CAPTCHA
            add(VehicleSearchableToggleEntry("CAPTCHA 1-Tap Paste Button", "Show Paste button beside every eVehicle CAPTCHA field", VehicleSettingsSection.LIVE_PORTALS_CAPTCHA, "captcha paste clipboard button", appConfig.vehicleShowCaptchaPasteButton) { v -> onUpdateAppConfig { it.copy(vehicleShowCaptchaPasteButton = v) } })
            add(VehicleSearchableToggleEntry("Interactive Official Portal Sync", "Show WebView official portal sync fallback button", VehicleSettingsSection.LIVE_PORTALS_CAPTCHA, "interactive official portal sync webview", appConfig.vehicleShowInteractivePortalSync) { v -> onUpdateAppConfig { it.copy(vehicleShowInteractivePortalSync = v) } })
            add(VehicleSearchableToggleEntry("Auto-Cache Fetched Challans & RC", "Save fetched results locally for instant offline access", VehicleSettingsSection.LIVE_PORTALS_CAPTCHA, "cache save offline challan rc", appConfig.vehicleAutoCacheLiveFetches) { v -> onUpdateAppConfig { it.copy(vehicleAutoCacheLiveFetches = v) } })
            add(VehicleSearchableToggleEntry("Virtual Traffic Court Shortcuts", "Show Virtual Court check & contest shortcuts", VehicleSettingsSection.LIVE_PORTALS_CAPTCHA, "virtual court vcourt traffic shortcut", appConfig.vehicleShowVirtualCourtShortcuts) { v -> onUpdateAppConfig { it.copy(vehicleShowVirtualCourtShortcuts = v) } })
            add(VehicleSearchableToggleEntry("Manual Challan & DL Entry Fallback", "Allow logging challans/DL manually if Parivahan is down", VehicleSettingsSection.LIVE_PORTALS_CAPTCHA, "manual entry challan dl fallback", appConfig.vehicleAllowManualEntryFallback) { v -> onUpdateAppConfig { it.copy(vehicleAllowManualEntryFallback = v) } })

            // Sidebar Drawer items
            VehicleDrawerDestination.entries.filter { it != VehicleDrawerDestination.SETTINGS }.forEach { dest ->
                add(
                    VehicleSearchableToggleEntry(
                        title = "Sidebar: ${dest.title}",
                        subtitle = "Show or hide ${dest.title} in eVehicle left drawer",
                        section = VehicleSettingsSection.SIDEBAR_DRAWER,
                        keywords = "sidebar drawer menu left ${dest.title} ${dest.name}",
                        checked = AppCustomizationEngine.isVehicleDrawerItemVisible(appConfig, dest),
                        onToggle = { onToggleVehicleDrawerItem(dest, it) }
                    )
                )
            }
            add(VehicleSearchableToggleEntry("Group eVehicle Sidebar into Categories", "Display section headers in left slide-out drawer", VehicleSettingsSection.SIDEBAR_DRAWER, "sidebar group category drawer", appConfig.vehicleDrawerGroupedSections) { v -> onUpdateAppConfig { it.copy(vehicleDrawerGroupedSections = v) } })

            // Theme, Alarms, Shortcuts & System
            add(VehicleSearchableToggleEntry("Right-Side Shortcuts Drawer", "Swipe right-to-left from right edge for shortcuts & hand-drawn sign pad", VehicleSettingsSection.DISPLAY_ALERTS_SYSTEM, "shortcut right drawer gesture hand drawn sign palette", appConfig.floatingShortcutBubbleEnabled) { v -> onUpdateAppConfig { it.copy(floatingShortcutBubbleEnabled = v) } })
            add(VehicleSearchableToggleEntry("Firebase Shortcut Cloud Sync", "Sync custom shortcuts across devices", VehicleSettingsSection.DISPLAY_ALERTS_SYSTEM, "shortcut cloud sync firebase", appConfig.shortcutCloudSyncEnabled) { v -> onUpdateAppConfig { it.copy(shortcutCloudSyncEnabled = v) } })
            add(VehicleSearchableToggleEntry("Android Launcher Shortcuts Sync", "Keep top 4 shortcuts on app-icon long-press", VehicleSettingsSection.DISPLAY_ALERTS_SYSTEM, "shortcut launcher home screen pin", appConfig.launcherShortcutsSyncEnabled) { v -> onUpdateAppConfig { it.copy(launcherShortcutsSyncEnabled = v) } })
            add(VehicleSearchableToggleEntry("Expiry & Hearing Reminder Alarms", "Ring reminders for Insurance, PUCC & Court dates", VehicleSettingsSection.DISPLAY_ALERTS_SYSTEM, "alarm reminder expiry insurance pucc", autoHearingAlarmConfig.enabled) { v -> onUpdateAutoHearingAlarmConfig(autoHearingAlarmConfig.copy(enabled = v)) })
            add(VehicleSearchableToggleEntry("Smooth Animations & Motion", "Enable animated stage, transitions & pulse glows", VehicleSettingsSection.DISPLAY_ALERTS_SYSTEM, "animations motion smooth", appConfig.judicialAnimationsEnabled) { v -> onUpdateAppConfig { it.copy(judicialAnimationsEnabled = v) } })
            add(VehicleSearchableToggleEntry("Haptic Feedback", "Tactile vibration on button taps & sends", VehicleSettingsSection.DISPLAY_ALERTS_SYSTEM, "haptic vibration feedback", appConfig.hapticFeedbackEnabled) { v -> onUpdateAppConfig { it.copy(hapticFeedbackEnabled = v) } })
            add(VehicleSearchableToggleEntry("App Scripts & Extensions Engine", "Run custom event scripts & quick tools", VehicleSettingsSection.DISPLAY_ALERTS_SYSTEM, "scripts extensions custom automation", appConfig.appScriptsEngineEnabled) { v -> onUpdateAppConfig { it.copy(appScriptsEngineEnabled = v) } })
            add(VehicleSearchableToggleEntry("Developer Mode", "Enable debug telemetry & diagnostic tools", VehicleSettingsSection.DISPLAY_ALERTS_SYSTEM, "developer debug telemetry hud", appConfig.developerModeEnabled) { v -> onUpdateAppConfig { it.copy(developerModeEnabled = v, showLiveDebugHud = if (v) it.showLiveDebugHud else false) } })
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
            title = { Text("Reset All eVehicle Settings?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This restores all 5 eVehicle tabs, all section toggles, CAPTCHA tools, and the organized left drawer layout to defaults. Your My Garage vehicles, cached challans, and chat history remain untouched.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetAllConfirm = false
                        onResetAllVehicleSettings()
                    }
                ) {
                    Text("Reset All", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllConfirm = false }) { Text("Cancel") }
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
        // Cloud Sync Status + Reset All Row
        item(key = "v_settings_top_status") {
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
                    modifier = Modifier.testTag("vehicle_settings_reset_all")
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
        item(key = "v_settings_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search any eVehicle toggle (e.g. Garage, CAPTCHA, AI, Drawer…)") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = VehicleRoyalBlue) },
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
                    focusedBorderColor = VehicleRoyalBlue,
                    unfocusedBorderColor = ecColors.cardBorder,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vehicle_settings_search_input")
            )
        }

        if (queryTrimmed.isNotBlank()) {
            item(key = "v_settings_search_results") {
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
                                text = "No matching setting found for \"$searchQuery\". Try \"Garage\", \"Insurance\", \"CAPTCHA\", \"Sidebar\", \"AI\", or \"Theme\".",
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
                                        Switch(checked = entry.checked, onCheckedChange = entry.onToggle)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.ChevronRight,
                                            contentDescription = "Open Section",
                                            tint = VehicleRoyalBlue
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
            // 1-Tap eVehicle Minimal Mode Card
            item(key = "v_settings_minimal_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.2.dp,
                        if (appConfig.vehicleMinimalModeEnabled) CyanHighlight else ecColors.cardBorder
                    ),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (appConfig.vehicleMinimalModeEnabled) {
                                    Brush.horizontalGradient(listOf(DeepJudicialNavy, VehicleDeepBlue, VehicleRoyalBlue))
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface)
                                    )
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
                                        if (appConfig.vehicleMinimalModeEnabled) CyanHighlight.copy(alpha = 0.22f)
                                        else VehicleRoyalBlue.copy(alpha = 0.12f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VisibilityOff,
                                    contentDescription = null,
                                    tint = if (appConfig.vehicleMinimalModeEnabled) CyanHighlight else VehicleRoyalBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "1-Tap eVehicle Minimal Mode",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (appConfig.vehicleMinimalModeEnabled) PureWhite else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (appConfig.vehicleMinimalModeEnabled) {
                                        "Active — turn OFF anytime to restore your exact prior setup"
                                    } else {
                                        "Instantly declutter banners, carousels, guides & extra menu items"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (appConfig.vehicleMinimalModeEnabled) PureWhite.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = appConfig.vehicleMinimalModeEnabled,
                            onCheckedChange = onToggleVehicleMinimalMode,
                            modifier = Modifier.testTag("vehicle_minimal_mode_switch")
                        )
                    }
                }
            }

            // 4 Core eVehicle Workspace Sections (2x2 Grid)
            item(key = "v_settings_core_header") {
                Text(
                    text = "4 CORE eVEHICLE SECTIONS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (ecColors.isDark) CyanHighlight else VehicleRoyalBlue,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            item(key = "v_settings_core_row1") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val homeOn = AppCustomizationEngine.isVehicleTabEnabled(appConfig, VehicleTab.HOME)
                    val insOn = AppCustomizationEngine.isVehicleTabEnabled(appConfig, VehicleTab.INSURANCE)
                    val homeCount = listOf(
                        appConfig.showVehicleHomeCarousel,
                        appConfig.showVehicleHomePlateSearch,
                        appConfig.showVehicleHomeTopFeatures,
                        appConfig.showVehicleHomeGarageSummary,
                        appConfig.showVehicleHomeAiPromo
                    ).count { it }
                    val insCount = listOf(
                        appConfig.showVehicleInsuranceHero,
                        appConfig.showVehicleInsuranceQuickCards,
                        appConfig.showVehicleInsuranceGaragePolicies,
                        appConfig.showVehicleInsuranceGuides
                    ).count { it }
                    VehicleSettingsCategoryGridCard(
                        section = VehicleSettingsSection.HOME_DASHBOARD,
                        badge = if (!homeOn) "Tab Hidden" else "$homeCount/5 blocks ON",
                        badgeIsWarning = !homeOn,
                        onClick = { onSelectSection(VehicleSettingsSection.HOME_DASHBOARD) },
                        modifier = Modifier.weight(1f)
                    )
                    VehicleSettingsCategoryGridCard(
                        section = VehicleSettingsSection.INSURANCE,
                        badge = if (!insOn) "Tab Hidden" else "$insCount/4 cards ON",
                        badgeIsWarning = !insOn,
                        onClick = { onSelectSection(VehicleSettingsSection.INSURANCE) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "v_settings_core_row2") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val garOn = AppCustomizationEngine.isVehicleTabEnabled(appConfig, VehicleTab.MY_GARAGE)
                    val srvOn = AppCustomizationEngine.isVehicleTabEnabled(appConfig, VehicleTab.SERVICES)
                    val srvCount = listOf(
                        appConfig.showServicesExclusiveCards,
                        appConfig.showServicesOtherTools,
                        appConfig.showServicesCarsGrid,
                        appConfig.showServicesTwoWheelersGrid
                    ).count { it }
                    VehicleSettingsCategoryGridCard(
                        section = VehicleSettingsSection.MY_GARAGE,
                        badge = if (!garOn) "Tab Hidden" else if (appConfig.autoSyncLiveVehicleToGarage) "Auto-Sync ON" else "Manual Sync",
                        badgeIsWarning = !garOn,
                        onClick = { onSelectSection(VehicleSettingsSection.MY_GARAGE) },
                        modifier = Modifier.weight(1f)
                    )
                    VehicleSettingsCategoryGridCard(
                        section = VehicleSettingsSection.SERVICES,
                        badge = if (!srvOn) "Tab Hidden" else "$srvCount/4 sections ON",
                        badgeIsWarning = !srvOn,
                        onClick = { onSelectSection(VehicleSettingsSection.SERVICES) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4 Power & Control Sections
            item(key = "v_settings_utility_header") {
                Text(
                    text = "AI, LIVE PORTALS, SIDEBAR & SYSTEM",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (ecColors.isDark) CyanHighlight else VehicleRoyalBlue,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }

            val aiTabOn = AppCustomizationEngine.isVehicleTabEnabled(appConfig, VehicleTab.AI)
            val visibleDrawerCount = AppCustomizationEngine.visibleVehicleDrawerItems(appConfig).size
            val utilityRows = listOf(
                Triple(
                    VehicleSettingsSection.VEHICLE_AI,
                    if (!aiTabOn) "Tab Hidden" else vehicleThinkingMode.badge,
                    !aiTabOn
                ),
                Triple(
                    VehicleSettingsSection.LIVE_PORTALS_CAPTCHA,
                    if (appConfig.vehicleShowCaptchaPasteButton) "Paste + Official Sync ON" else "Custom CAPTCHA",
                    false
                ),
                Triple(
                    VehicleSettingsSection.SIDEBAR_DRAWER,
                    "$visibleDrawerCount/${VehicleDrawerDestination.entries.size} shown",
                    false
                ),
                Triple(
                    VehicleSettingsSection.DISPLAY_ALERTS_SYSTEM,
                    "${preferences.themeEnum.name.lowercase().replaceFirstChar { it.uppercase() }} • ${(readingFontScale * 100).toInt()}% • $activeScriptsCount/$totalScriptsCount scripts",
                    false
                )
            )

            utilityRows.forEach { (section, badge, isWarn) ->
                item(key = "v_settings_util_${section.name}") {
                    VehicleSettingsUtilityRowCard(
                        section = section,
                        badge = badge,
                        badgeIsWarning = isWarn,
                        onClick = { onSelectSection(section) }
                    )
                }
            }

            // Account, Cross-Workspace Shortcuts & Version
            item(key = "v_settings_account_card") {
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
                            text = "SHARED TOOLS & ACCOUNT",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ecColors.isDark) CyanHighlight else VehicleRoyalBlue
                        )

                        VehicleQuickLinkRow(
                            icon = Icons.Filled.Bolt,
                            title = "Smart Shortcuts Manager",
                            subtitle = "Custom presets, floating dock, home-screen pins & Quick Palette",
                            onClick = onOpenShortcutManager
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleQuickLinkRow(
                            icon = Icons.Filled.Balance,
                            title = "Open eCourts Legal Settings Hub",
                            subtitle = "Customize Case Status, Cause List, My Cases & Drive",
                            onClick = onOpenECourtsSettings
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleQuickLinkRow(
                            icon = Icons.Filled.Psychology,
                            title = "AI Memory Bank ($memoriesCount saved)",
                            subtitle = "Shared persistent memory across eCourts AI & eVehicle AI",
                            onClick = onOpenAiMemory
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleQuickLinkRow(
                            icon = Icons.Filled.Extension,
                            title = "App Scripts & Extensions ($activeScriptsCount active)",
                            subtitle = "Manage automation scripts & custom actions",
                            onClick = onOpenAppScripts
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleQuickLinkRow(
                            icon = Icons.Filled.NewReleases,
                            title = "What's New in v${BuildConfig.VERSION_NAME}",
                            subtitle = "See latest eCourts & eVehicle major release highlights",
                            onClick = onShowWhatsNew
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userEmail ?: "Signed-in User",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "eCourts AI + eVehicle v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sign Out", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.navigationBarsPadding().height(20.dp)) }
        }
    }
}

@Composable
private fun VehicleSettingsSectionDetailBody(
    section: VehicleSettingsSection,
    preferences: UserPreferences,
    vehicleThinkingMode: VehicleAiThinkingMode,
    activeVehicleEngineLabel: String,
    hasPersonalGeminiApiKey: Boolean,
    maskedPersonalGeminiApiKey: String,
    isTestingAiConnection: Boolean,
    aiConnectionTestResult: String?,
    autoHearingAlarmConfig: AutoHearingAlarmConfig,
    readingFontScale: Float,
    appConfig: AppCustomizationConfig,
    memoriesCount: Int,
    activeScriptsCount: Int,
    totalScriptsCount: Int,
    onUpdateAppConfig: ((AppCustomizationConfig) -> AppCustomizationConfig) -> Unit,
    onToggleVehicleTab: (VehicleTab, Boolean) -> Unit,
    onToggleVehicleDrawerItem: (VehicleDrawerDestination, Boolean) -> Unit,
    onMoveVehicleDrawerItem: (VehicleDrawerDestination, Int) -> Unit,
    onApplyVehicleDrawerPreset: (DrawerPreset) -> Unit,
    onResetSection: (VehicleSettingsSection) -> Unit,
    onSelectVehicleThinkingMode: (VehicleAiThinkingMode) -> Unit,
    onSelectAiPersona: (AiPersonaStyle) -> Unit,
    onSavePreferences: (UserPreferences) -> Unit,
    onUpdateAutoHearingAlarmConfig: (AutoHearingAlarmConfig) -> Unit,
    onUpdateReadingFontScale: (Float) -> Unit,
    onSavePersonalGeminiApiKey: (String) -> Unit,
    onClearPersonalGeminiApiKey: () -> Unit,
    onTestAiConnection: () -> Unit,
    onOpenAiMemory: () -> Unit,
    onOpenAppScripts: () -> Unit,
    onOpenShortcutManager: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var personalApiKeyInput by remember { mutableStateOf("") }
    var showApiKeyPlain by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (section) {
            VehicleSettingsSection.HOME_DASHBOARD -> {
                item {
                    VehicleSectionCard("Tab & Top Bar Visibility") {
                        VehicleToggleRow(
                            title = "Show Home Tab in Bottom Bar",
                            subtitle = "Hide if you prefer starting directly in Garage or AI",
                            checked = AppCustomizationEngine.isVehicleTabEnabled(appConfig, VehicleTab.HOME),
                            enabled = AppCustomizationEngine.canHideVehicleTab(appConfig, VehicleTab.HOME),
                            onCheckedChange = { onToggleVehicleTab(VehicleTab.HOME, it) }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "City Selector in Top Header",
                            subtitle = "Show your active city selector under the eVehicle title",
                            checked = appConfig.showVehicleTopBarCity,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleTopBarCity = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "My Garage Pill in Top Header",
                            subtitle = "Quick 1-tap Garage count shortcut in top bar",
                            checked = appConfig.showVehicleTopBarGaragePill,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleTopBarGaragePill = v) } }
                        )
                    }
                }
                item {
                    VehicleSectionCard("Home Dashboard Blocks") {
                        VehicleToggleRow(
                            title = "Hero Live-Fetch Carousel",
                            subtitle = "Swipeable e-Challan, Vahan RC & PUCC banner cards",
                            checked = appConfig.showVehicleHomeCarousel,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleHomeCarousel = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "IND License Plate Search Bar",
                            subtitle = "Instant plate lookup bar with IND blue badge",
                            checked = appConfig.showVehicleHomePlateSearch,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleHomePlateSearch = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Top Features 4×2 Icon Grid",
                            subtitle = "RC Details, Pay Challan, Insurance, RTO, PUCC & FASTag",
                            checked = appConfig.showVehicleHomeTopFeatures,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleHomeTopFeatures = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "My Garage Summary Card",
                            subtitle = "Display primary vehicle insurance & PUCC health on Home",
                            checked = appConfig.showVehicleHomeGarageSummary,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleHomeGarageSummary = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "eVehicle AI Promo Banner",
                            subtitle = "Quick launch banner for eVehicle AI Assistant",
                            checked = appConfig.showVehicleHomeAiPromo,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleHomeAiPromo = v) } }
                        )
                    }
                }
            }

            VehicleSettingsSection.INSURANCE -> {
                item {
                    VehicleSectionCard("Insurance Tab & Modules") {
                        VehicleToggleRow(
                            title = "Show Insurance Tab in Bottom Bar",
                            subtitle = "Display Motor Insurance hub in bottom navigation",
                            checked = AppCustomizationEngine.isVehicleTabEnabled(appConfig, VehicleTab.INSURANCE),
                            enabled = AppCustomizationEngine.canHideVehicleTab(appConfig, VehicleTab.INSURANCE),
                            onCheckedChange = { onToggleVehicleTab(VehicleTab.INSURANCE, it) }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Insurance Hero Banner",
                            subtitle = "Top Car & Bike Insurance claims & NCB overview card",
                            checked = appConfig.showVehicleInsuranceHero,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleInsuranceHero = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Car & Bike Quick Compare Cards",
                            subtitle = "2-column quick cards to inspect Comprehensive vs TP plans",
                            checked = appConfig.showVehicleInsuranceQuickCards,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleInsuranceQuickCards = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Your Garage Policies Tracker",
                            subtitle = "Live expiry tracker with 1-tap Renewal Remind buttons",
                            checked = appConfig.showVehicleInsuranceGaragePolicies,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleInsuranceGaragePolicies = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Types of Motor Insurance Guides",
                            subtitle = "Detailed breakdown of Comprehensive, Third Party & OD covers",
                            checked = appConfig.showVehicleInsuranceGuides,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleInsuranceGuides = v) } }
                        )
                    }
                }
            }

            VehicleSettingsSection.MY_GARAGE -> {
                item {
                    VehicleSectionCard("My Garage Tab & Showcase") {
                        VehicleToggleRow(
                            title = "Show My Garage Tab in Bottom Bar",
                            subtitle = "Keep your personal saved fleet accessible in bottom bar",
                            checked = AppCustomizationEngine.isVehicleTabEnabled(appConfig, VehicleTab.MY_GARAGE),
                            enabled = AppCustomizationEngine.canHideVehicleTab(appConfig, VehicleTab.MY_GARAGE),
                            onCheckedChange = { onToggleVehicleTab(VehicleTab.MY_GARAGE, it) }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Royal Blue Podium Showcase",
                            subtitle = "Show circular podium hero card for selected vehicle",
                            checked = appConfig.showGaragePodiumShowcase,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showGaragePodiumShowcase = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Full RC & Pending Challans Pills",
                            subtitle = "Quick action pills inside the Garage showcase header",
                            checked = appConfig.showGarageQuickActionPills,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showGarageQuickActionPills = v) } }
                        )
                    }
                }
                item {
                    VehicleSectionCard("Garage Sub-Tabs & Auto-Sync") {
                        VehicleToggleRow(
                            title = "Compliance Alerts Sub-Tab",
                            subtitle = "Show Insurance, e-Challan & PUCC alerts tab in Garage",
                            checked = appConfig.showGarageAlertsSubTab,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showGarageAlertsSubTab = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Documents Vault Sub-Tab",
                            subtitle = "Attach & open local RC, Insurance, PUCC & DL files",
                            checked = appConfig.showGarageDocumentsSubTab,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showGarageDocumentsSubTab = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Auto-Sync Live RC & Challans to Garage",
                            subtitle = "Automatically refresh matching Garage vehicle dates after live fetch",
                            checked = appConfig.autoSyncLiveVehicleToGarage,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(autoSyncLiveVehicleToGarage = v) } }
                        )
                    }
                }
            }

            VehicleSettingsSection.SERVICES -> {
                item {
                    VehicleSectionCard("Services Tab & Tool Grids") {
                        VehicleToggleRow(
                            title = "Show Services Tab in Bottom Bar",
                            subtitle = "Display RTO Tools, Exams, Fines & Calculators tab",
                            checked = AppCustomizationEngine.isVehicleTabEnabled(appConfig, VehicleTab.SERVICES),
                            enabled = AppCustomizationEngine.canHideVehicleTab(appConfig, VehicleTab.SERVICES),
                            onCheckedChange = { onToggleVehicleTab(VehicleTab.SERVICES, it) }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Exclusive Services 2×2 Cards",
                            subtitle = "Driving Exam Practice, Road Signs, School & Traffic Fines",
                            checked = appConfig.showServicesExclusiveCards,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showServicesExclusiveCards = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Other Services Strip",
                            subtitle = "Fuel & Trip Cost, Resale Estimator, RTO Directory & Virtual Court",
                            checked = appConfig.showServicesOtherTools,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showServicesOtherTools = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Cars Services Grid",
                            subtitle = "8-tile grid for Car Insurance, Challan, FASTag, Vahan RC & PUCC",
                            checked = appConfig.showServicesCarsGrid,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showServicesCarsGrid = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Two Wheelers Services Grid",
                            subtitle = "4-tile grid for Bike Insurance, Challan, Bike Value & DL Practice",
                            checked = appConfig.showServicesTwoWheelersGrid,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showServicesTwoWheelersGrid = v) } }
                        )
                    }
                }
            }

            VehicleSettingsSection.VEHICLE_AI -> {
                item {
                    VehicleSectionCard("eVehicle AI Tab & Interface Controls") {
                        VehicleToggleRow(
                            title = "Show eVehicle AI Tab in Bottom Bar",
                            subtitle = "Keep eVehicle AI Assistant pinned in bottom bar",
                            checked = AppCustomizationEngine.isVehicleTabEnabled(appConfig, VehicleTab.AI),
                            enabled = AppCustomizationEngine.canHideVehicleTab(appConfig, VehicleTab.AI),
                            onCheckedChange = { onToggleVehicleTab(VehicleTab.AI, it) }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Animated AI Companion Stage",
                            subtitle = "Show interactive animated AI hero stage at top of chat",
                            checked = appConfig.showVehicleAiHeroBanner,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleAiHeroBanner = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "History, New, Memory & Scripts Bar",
                            subtitle = "Show quick pill controls beneath the command banner",
                            checked = appConfig.showVehicleAiHistoryBar,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleAiHistoryBar = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Thinking Mode Selector Strip",
                            subtitle = "Switch Gemini 3.5 Flash Lite, Balanced & Unrestricted Thinking inline",
                            checked = appConfig.showVehicleAiThinkingBar,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleAiThinkingBar = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Quick-Command Suggestion Chips",
                            subtitle = "Show 1-tap Live Challan, Vahan RC, PUCC & Garage Audit chips",
                            checked = appConfig.showVehicleAiQuickChips,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleAiQuickChips = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Voice Mic Button",
                            subtitle = "Show speech-to-text microphone in AI composer",
                            checked = appConfig.showVehicleAiVoiceButton,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleAiVoiceButton = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "File Attachment Button",
                            subtitle = "Attach Challan notices, RC PDFs or photos in chat",
                            checked = appConfig.showVehicleAiAttachmentButton,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleAiAttachmentButton = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Full-Screen Chat Expand Button",
                            subtitle = "1-tap full-screen distraction-free chat mode",
                            checked = appConfig.showVehicleAiFullScreenButton,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showVehicleAiFullScreenButton = v) } }
                        )
                    }
                }
                item {
                    VehicleSectionCard("Gemini Brain & Thinking Engine") {
                        Text(
                            text = "Active Engine: $activeVehicleEngineLabel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = VehicleRoyalBlue
                        )
                        Text(
                            text = "Default Thinking Mode",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VehicleAiThinkingMode.entries.forEach { mode ->
                                val selected = vehicleThinkingMode == mode
                                Surface(
                                    onClick = { onSelectVehicleThinkingMode(mode) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) VehicleRoyalBlue else ecColors.iceSurface,
                                    border = BorderStroke(1.dp, if (selected) VehicleRoyalBlue else ecColors.cardBorder)
                                ) {
                                    Text(
                                        text = mode.badge,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        Text(
                            text = "AI Response Persona",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AiPersonaStyle.entries.forEach { style ->
                                val selected = appConfig.aiPersonaStyle == style
                                Surface(
                                    onClick = { onSelectAiPersona(style) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) DeepJudicialNavy else ecColors.iceSurface,
                                    border = BorderStroke(1.dp, if (selected) CyanHighlight else ecColors.cardBorder)
                                ) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Full Gemini Brain Mode",
                            subtitle = "Allow unrestricted RTO, legal, automotive & general reasoning",
                            checked = appConfig.fullGeminiBrainMode,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(fullGeminiBrainMode = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Adaptive Long-Term Memory ($memoriesCount)",
                            subtitle = "Remember your vehicles, city & drafting rules across chats",
                            checked = appConfig.adaptiveMemoryEnabled,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(adaptiveMemoryEnabled = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Auto-Save & Cloud Sync Chat History",
                            subtitle = "Persist all eVehicle AI chats in Firebase across reinstalls",
                            checked = appConfig.autoSaveChatHistory,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(autoSaveChatHistory = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Voice Auto-Send",
                            subtitle = "Automatically send speech-to-text prompts after speaking",
                            checked = preferences.voiceAutoSend,
                            onCheckedChange = { v -> onSavePreferences(preferences.copy(voiceAutoSend = v)) }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Show AI Tool Execution Badges",
                            subtitle = "Display executed live-lookup & garage action cards in replies",
                            checked = appConfig.showAiToolCallBadges,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(showAiToolCallBadges = v) } }
                        )
                    }
                }
                item {
                    VehicleSectionCard("Personal Gemini API Key (Optional)") {
                        Text(
                            text = if (hasPersonalGeminiApiKey) "Active personal key: $maskedPersonalGeminiApiKey" else "Using built-in Firebase AI Logic (Gemini 3.5 Flash Lite)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = personalApiKeyInput,
                            onValueChange = { personalApiKeyInput = it },
                            placeholder = { Text("Paste Gemini API key (AIza…)") },
                            leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = VehicleRoyalBlue) },
                            trailingIcon = {
                                IconButton(onClick = { showApiKeyPlain = !showApiKeyPlain }) {
                                    Icon(
                                        imageVector = if (showApiKeyPlain) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "Toggle key visibility"
                                    )
                                }
                            },
                            visualTransformation = if (showApiKeyPlain) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (personalApiKeyInput.isNotBlank()) {
                                        onSavePersonalGeminiApiKey(personalApiKeyInput.trim())
                                        personalApiKeyInput = ""
                                    }
                                },
                                enabled = personalApiKeyInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Save Key", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onTestAiConnection,
                                enabled = !isTestingAiConnection,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isTestingAiConnection) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Test AI", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (hasPersonalGeminiApiKey) {
                                OutlinedButton(
                                    onClick = onClearPersonalGeminiApiKey,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                                ) {
                                    Text("Clear")
                                }
                            }
                        }
                        if (!aiConnectionTestResult.isNullOrBlank()) {
                            Text(
                                text = aiConnectionTestResult,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (aiConnectionTestResult.contains("OK", ignoreCase = true) || aiConnectionTestResult.contains("Connected", ignoreCase = true)) SuccessGreen else ErrorRed
                            )
                        }
                    }
                }
            }

            VehicleSettingsSection.LIVE_PORTALS_CAPTCHA -> {
                item {
                    VehicleSectionCard("Live Parivahan, Vahan & CAPTCHA Controls") {
                        VehicleToggleRow(
                            title = "CAPTCHA 1-Tap Paste Button",
                            subtitle = "Display clipboard Paste button beside every eVehicle CAPTCHA field",
                            checked = appConfig.vehicleShowCaptchaPasteButton,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(vehicleShowCaptchaPasteButton = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Interactive Official Portal Sync",
                            subtitle = "Show 1-tap Interactive Official Portal fallback when Parivahan blocks background fetch",
                            checked = appConfig.vehicleShowInteractivePortalSync,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(vehicleShowInteractivePortalSync = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Auto-Cache Fetched Challans & RC",
                            subtitle = "Persist fetched live challan, RC & PUCC results locally for instant review",
                            checked = appConfig.vehicleAutoCacheLiveFetches,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(vehicleAutoCacheLiveFetches = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Virtual Traffic Court Shortcuts",
                            subtitle = "Show direct eCourts Virtual Traffic Court check & contest buttons",
                            checked = appConfig.vehicleShowVirtualCourtShortcuts,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(vehicleShowVirtualCourtShortcuts = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Manual Challan & DL Entry Fallback",
                            subtitle = "Allow adding challans or DL records manually when govt portals are offline",
                            checked = appConfig.vehicleAllowManualEntryFallback,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(vehicleAllowManualEntryFallback = v) } }
                        )
                    }
                }
            }

            VehicleSettingsSection.SIDEBAR_DRAWER -> {
                item {
                    VehicleSectionCard("Quick Sidebar Presets") {
                        DrawerPreset.entries.forEach { preset ->
                            Surface(
                                onClick = { onApplyVehicleDrawerPreset(preset) },
                                shape = RoundedCornerShape(14.dp),
                                color = ecColors.iceSurface,
                                border = BorderStroke(1.dp, ecColors.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(preset.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text(preset.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Filled.Tune, contentDescription = null, tint = VehicleRoyalBlue, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Group Sidebar into Categories",
                            subtitle = "Display Live RTO, Driving Tools, AI & Settings headers in left drawer",
                            checked = appConfig.vehicleDrawerGroupedSections,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(vehicleDrawerGroupedSections = v) } }
                        )
                    }
                }

                item {
                    val ordered = AppCustomizationEngine.orderedVehicleDrawerDestinations(appConfig)
                    VehicleSectionCard("Show / Hide & Reorder Left Drawer Items") {
                        ordered.forEachIndexed { idx, dest ->
                            val isPinned = dest == VehicleDrawerDestination.SETTINGS
                            val visible = AppCustomizationEngine.isVehicleDrawerItemVisible(appConfig, dest)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = vehicleDrawerIconFor(dest),
                                        contentDescription = null,
                                        tint = if (visible) VehicleRoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dest.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isPinned) "Pinned (always visible)" else AppCustomizationEngine.vehicleDrawerGroupFor(dest).label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onMoveVehicleDrawerItem(dest, -1) },
                                        enabled = idx > 0,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(
                                        onClick = { onMoveVehicleDrawerItem(dest, 1) },
                                        enabled = idx < ordered.lastIndex,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(19.dp))
                                    }
                                    if (isPinned) {
                                        Icon(
                                            Icons.Filled.Lock,
                                            contentDescription = "Pinned",
                                            tint = VehicleRoyalBlue,
                                            modifier = Modifier.padding(horizontal = 10.dp).size(18.dp)
                                        )
                                    } else {
                                        Switch(
                                            checked = visible,
                                            onCheckedChange = { onToggleVehicleDrawerItem(dest, it) }
                                        )
                                    }
                                }
                            }
                            if (idx < ordered.lastIndex) {
                                HorizontalDivider(color = ecColors.cardBorderSoft)
                            }
                        }
                    }
                }
            }

            VehicleSettingsSection.DISPLAY_ALERTS_SYSTEM -> {
                item {
                    VehicleSectionCard("Theme & Typography") {
                        Text(
                            text = "App Appearance",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = preferences.themeEnum == mode
                                Surface(
                                    onClick = { onSavePreferences(preferences.copy(themeMode = mode.name)) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) VehicleRoyalBlue else ecColors.iceSurface,
                                    border = BorderStroke(1.dp, if (selected) VehicleRoyalBlue else ecColors.cardBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        Text(
                            text = "Reading Font Size: ${(readingFontScale * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = readingFontScale,
                            onValueChange = onUpdateReadingFontScale,
                            valueRange = 0.85f..1.35f,
                            steps = 9
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Smooth Animations & Motion",
                            subtitle = "Enable animated AI stage, glows & smooth tab transitions",
                            checked = appConfig.judicialAnimationsEnabled,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(judicialAnimationsEnabled = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Haptic Feedback",
                            subtitle = "Subtle tactile confirmation on key actions",
                            checked = appConfig.hapticFeedbackEnabled,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(hapticFeedbackEnabled = v) } }
                        )
                    }
                }
                item {
                    VehicleSectionCard("Smart Shortcuts & Right Drawer") {
                        VehicleToggleRow(
                            title = "Right-Side Shortcuts Drawer",
                            subtitle = "Swipe inward from the right edge (right-to-left) for shortcuts & hand-drawn sign pad",
                            checked = appConfig.floatingShortcutBubbleEnabled,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(floatingShortcutBubbleEnabled = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Firebase Shortcut Cloud Sync",
                            subtitle = "Keep custom presets, shortcuts & hand-drawn signs backed up in cloud",
                            checked = appConfig.shortcutCloudSyncEnabled,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(shortcutCloudSyncEnabled = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Android Launcher Top-4 Sync",
                            subtitle = "Sync top 4 shortcuts to Android app-icon long-press",
                            checked = appConfig.launcherShortcutsSyncEnabled,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(launcherShortcutsSyncEnabled = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        OutlinedButton(
                            onClick = onOpenShortcutManager,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Smart Shortcuts Manager", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                item {
                    VehicleSectionCard("Alarms, Scripts & Developer Tools") {
                        VehicleToggleRow(
                            title = "Automatic Expiry & Hearing Alarms",
                            subtitle = "Ring scheduled reminders for Insurance, PUCC & Court dates",
                            checked = autoHearingAlarmConfig.enabled,
                            onCheckedChange = { v -> onUpdateAutoHearingAlarmConfig(autoHearingAlarmConfig.copy(enabled = v)) }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "App Scripts & Extensions Engine ($activeScriptsCount/$totalScriptsCount)",
                            subtitle = "Enable custom automation scripts across eCourts & eVehicle",
                            checked = appConfig.appScriptsEngineEnabled,
                            onCheckedChange = { v -> onUpdateAppConfig { it.copy(appScriptsEngineEnabled = v) } }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        VehicleToggleRow(
                            title = "Developer Mode",
                            subtitle = "Enable diagnostic telemetry & advanced debug logging",
                            checked = appConfig.developerModeEnabled,
                            onCheckedChange = { v ->
                                onUpdateAppConfig {
                                    it.copy(
                                        developerModeEnabled = v,
                                        showLiveDebugHud = if (v) it.showLiveDebugHud else false
                                    )
                                }
                            }
                        )
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenAiMemory,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Memory ($memoriesCount)", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenAppScripts,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Extension, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scripts", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Per-Section Reset Button
        item(key = "v_section_reset_btn") {
            OutlinedButton(
                onClick = { onResetSection(section) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Reset ${section.title} to Defaults", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun VehicleSettingsCategoryGridCard(
    section: VehicleSettingsSection,
    badge: String,
    badgeIsWarning: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ecColors = LocalECourtsColors.current
    val accent = vehicleSectionAccentFor(section)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ecColors.cardBorder),
        shadowElevation = 2.dp,
        modifier = modifier.testTag("vehicle_settings_section_${section.name.lowercase()}")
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
                        .clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = vehicleSectionIconFor(section),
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
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = section.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (badgeIsWarning) ErrorRed.copy(alpha = 0.14f) else accent.copy(alpha = 0.12f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (badgeIsWarning) ErrorRed else accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun VehicleSettingsUtilityRowCard(
    section: VehicleSettingsSection,
    badge: String,
    badgeIsWarning: Boolean,
    onClick: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val accent = vehicleSectionAccentFor(section)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ecColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vehicle_settings_section_${section.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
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
                    imageVector = vehicleSectionIconFor(section),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = section.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (badgeIsWarning) ErrorRed.copy(alpha = 0.14f) else accent.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (badgeIsWarning) ErrorRed else accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VehicleSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val ecColors = LocalECourtsColors.current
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
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (ecColors.isDark) CyanHighlight else VehicleRoyalBlue
            )
            content()
        }
    }
}

@Composable
private fun VehicleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun VehicleQuickLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = VehicleRoyalBlue, modifier = Modifier.size(21.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
