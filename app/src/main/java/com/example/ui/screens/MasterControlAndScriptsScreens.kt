package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ActiveWorkflowStatus
import com.example.data.AiMemoryCategory
import com.example.data.AiMemoryItem
import com.example.data.AiPersonaStyle
import com.example.data.AppCustomizationConfig
import com.example.data.AppExtensionScript
import com.example.data.DrawerDestination
import com.example.data.DynamicUiButtonPlacement
import com.example.data.EXTENSION_ENGINE_API_VERSION
import com.example.data.EXTENSION_SCHEMA_VERSION_CURRENT
import com.example.data.ExtensionAuditEntry
import com.example.data.ExtensionPermission
import com.example.data.ExtensionValidationResult
import com.example.data.InjectedUiButton
import com.example.data.LiveDebugTelemetry
import com.example.data.PendingExtensionConfirmation
import com.example.data.ScreenViewSnapshot
import com.example.data.ScriptActionStep
import com.example.data.ScriptActionType
import com.example.data.ScriptExecutionLog
import com.example.data.ScriptTriggerEvent
import com.example.data.parseAppExtensionScriptJson
import com.example.data.toJsonObject
import com.example.data.validateExtensionJson
import com.example.extensions.engine.ExtensionEvent
import com.example.extensions.engine.RegisteredEventListenerInfo
import com.example.extensions.engine.WorkflowExecutionResult
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGrant
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import com.example.ui.theme.BurnishedGoldDark
import com.example.ui.theme.GoldAccentRich
import com.example.ui.theme.OnBurnishedGoldContainer

// ═══════════════════════════════════════════════════════════════════════════════
// 1. MASTER APP CUSTOMIZATION, DEVELOPER & DEBUG TOGGLE CENTER (INSIDE SETTINGS)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun MasterSettingsCustomizationSection(
    appConfig: AppCustomizationConfig,
    memoriesCount: Int,
    activeScriptsCount: Int,
    totalScriptsCount: Int,
    onUpdateConfig: ((AppCustomizationConfig) -> AppCustomizationConfig) -> Unit,
    onResetDefaults: () -> Unit,
    onOpenDrawerDestination: (DrawerDestination) -> Unit
) {
    val ecColors = LocalECourtsColors.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Launch Hub for Gemini Brain Memory & Chrome-Style Scripts Studio
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (ecColors.isDark) Color(0xFF10244D) else Color(0xFFEAF3FF),
                border = BorderStroke(1.2.dp, RoyalBlue.copy(alpha = 0.45f)),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenDrawerDestination(DrawerDestination.AI_MEMORY) }
                    .testTag("settings_open_ai_memory_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Psychology,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Gemini Memory",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$memoriesCount active saved memories",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (ecColors.isDark) Color(0xFF12283A) else Color(0xFFE8FAFC),
                border = BorderStroke(1.2.dp, CyanHighlight.copy(alpha = 0.6f)),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenDrawerDestination(DrawerDestination.APP_SCRIPTS) }
                    .testTag("settings_open_app_scripts_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Extension,
                            contentDescription = null,
                            tint = Color(0xFF0091B5),
                            modifier = Modifier.size(22.dp)
                        )
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = Color(0xFF0091B5),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "App Scripts",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$activeScriptsCount/$totalScriptsCount extensions ON",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // MASTER CONTROL CENTER CARD
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_master_customization_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(DeepJudicialNavy, RoyalBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Master App Controls",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                            )
                            Text(
                                text = "Toggle any AI, court, UI, or developer module ON/OFF",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onResetDefaults) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = "Reset all toggles to defaults",
                            tint = RoyalBlue
                        )
                    }
                }

                // --- GROUP 1: GEMINI BRAIN & MEMORY ---
                SettingsGroupHeader(
                    icon = Icons.Filled.Psychology,
                    title = "Gemini Brain & Adaptive Memory",
                    accentColor = RoyalBlue
                )

                Text(
                    text = "AI Response Persona",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiPersonaStyle.entries.forEach { persona ->
                        val selected = appConfig.aiPersonaStyle == persona
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) DeepJudicialNavy else ecColors.iceSurface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) CyanHighlight else ecColors.cardBorder
                            ),
                            modifier = Modifier.clickable {
                                onUpdateConfig { it.copy(aiPersonaStyle = persona) }
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = persona.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = persona.shortHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) CyanHighlight else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                SettingsToggleRow(
                    title = "Complete Gemini Brain Mode",
                    subtitle = "Unrestricted general + legal reasoning, coding, analysis & full app automation",
                    checked = appConfig.fullGeminiBrainMode,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(fullGeminiBrainMode = v) } }
                )
                SettingsToggleRow(
                    title = "Persistent Adaptive Memory",
                    subtitle = "Remember your preferences, advocate details & drafting rules across chats",
                    checked = appConfig.adaptiveMemoryEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(adaptiveMemoryEnabled = v) } }
                )
                SettingsToggleRow(
                    title = "Auto-Learn Preferences",
                    subtitle = "Allow Gemini to automatically save preferences you mention in chat",
                    checked = appConfig.autoLearnPreferences,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(autoLearnPreferences = v) } }
                )
                SettingsToggleRow(
                    title = "Inline DOCX & PDF Preview Cards",
                    subtitle = "Show live document preview, editor & download buttons right inside AI chat",
                    checked = appConfig.inlineDocxPdfPreviewEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(inlineDocxPdfPreviewEnabled = v) } }
                )
                SettingsToggleRow(
                    title = "Live Streaming AI Replies",
                    subtitle = "Stream words and tables live as Gemini writes them",
                    checked = appConfig.streamingResponsesEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(streamingResponsesEnabled = v) } }
                )
                SettingsToggleRow(
                    title = "Quick Action & Script Chips Bar",
                    subtitle = "Display 1-tap AI shortcuts and extension buttons above the chat box",
                    checked = appConfig.quickActionChipsEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(quickActionChipsEnabled = v) } }
                )
                SettingsToggleRow(
                    title = "Auto-Save AI Chat History",
                    subtitle = "Automatically persist every conversation to Chat History",
                    checked = appConfig.autoSaveChatHistory,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(autoSaveChatHistory = v) } }
                )

                HorizontalDivider(color = ecColors.cardBorderSoft)

                // --- GROUP 2: COURT & SMART AUTOMATION ---
                SettingsGroupHeader(
                    icon = Icons.Filled.Gavel,
                    title = "Court & Smart Automation",
                    accentColor = EmeraldGrant
                )
                SettingsToggleRow(
                    title = "Smart Civil / Criminal Auto-Switch",
                    subtitle = "Auto-switch Court Complex & Judge when tapping CIVIL or CRIMINAL on Cause List",
                    checked = appConfig.smartCivilCriminalAutoSwitch,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(smartCivilCriminalAutoSwitch = v) } }
                )
                SettingsToggleRow(
                    title = "Smart Party Query Cleaner",
                    subtitle = "Strip filler words like 'tell the next date of' before live eCourts lookup",
                    checked = appConfig.smartPartyQueryCleaner,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(smartPartyQueryCleaner = v) } }
                )
                SettingsToggleRow(
                    title = "Saved Cases First Lookup",
                    subtitle = "Answer instantly from My Cases before opening a live CAPTCHA search",
                    checked = appConfig.checkSavedCasesBeforeLiveLookup,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(checkSavedCasesBeforeLiveLookup = v) } }
                )
                SettingsToggleRow(
                    title = "Smart Clipboard CNR Detector",
                    subtitle = "Detect copied 16-char CNR numbers on app resume for 1-tap lookup",
                    checked = appConfig.smartClipboardCnrDetector,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(smartClipboardCnrDetector = v) } }
                )

                HorizontalDivider(color = ecColors.cardBorderSoft)

                // --- GROUP 3: UI, VISUALS & MOTION ---
                SettingsGroupHeader(
                    icon = Icons.Filled.AutoAwesome,
                    title = "UI, Visuals & Motion",
                    accentColor = Color(0xFF0091B5)
                )
                SettingsToggleRow(
                    title = "Judicial Animations & Glow Effects",
                    subtitle = "Smooth neural loaders, entrance motion, press springs & border glow",
                    checked = appConfig.judicialAnimationsEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(judicialAnimationsEnabled = v) } }
                )
                SettingsToggleRow(
                    title = "Rich AI Tables & Colored Formatting",
                    subtitle = "Styled data tables, colored callouts, legal section chips & headings",
                    checked = appConfig.richAiTablesAndColorsEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(richAiTablesAndColorsEnabled = v) } }
                )
                SettingsToggleRow(
                    title = "Compact Chat Bubbles",
                    subtitle = "Tighter vertical padding to fit more messages and tables on screen",
                    checked = appConfig.compactChatBubbles,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(compactChatBubbles = v) } }
                )
                SettingsToggleRow(
                    title = "Haptic Feedback",
                    subtitle = "Subtle tactile confirmation on key actions and script runs",
                    checked = appConfig.hapticFeedbackEnabled,
                    onCheckedChange = { v -> onUpdateConfig { it.copy(hapticFeedbackEnabled = v) } }
                )

                HorizontalDivider(color = ecColors.cardBorderSoft)

                // --- GROUP 4: DEVELOPER, DEBUG & EXTENSIONS MODE ---
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (appConfig.developerModeEnabled) {
                        if (ecColors.isDark) Color(0xFF1F1B0E) else Color(0xFFFFF8E6)
                    } else {
                        ecColors.iceSurface.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        width = if (appConfig.developerModeEnabled) 1.4.dp else 1.dp,
                        color = if (appConfig.developerModeEnabled) BurnishedGold else ecColors.cardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsGroupHeader(
                            icon = Icons.Filled.BugReport,
                            title = "Developer, Debug & Scripts Mode",
                            accentColor = BurnishedGold
                        )
                        SettingsToggleRow(
                            title = "Developer & Debug Mode",
                            subtitle = "Master switch unlocking Live Debug HUD, sync telemetry & developer tools",
                            checked = appConfig.developerModeEnabled,
                            onCheckedChange = { v ->
                                onUpdateConfig {
                                    it.copy(
                                        developerModeEnabled = v,
                                        showLiveDebugHud = if (v) it.showLiveDebugHud else false
                                    )
                                }
                            },
                            testTagName = "settings_developer_mode_switch"
                        )
                        SettingsToggleRow(
                            title = "App Scripts & Extensions Engine",
                            subtitle = "Enable Chrome-extension-style event triggers and custom AI automation scripts",
                            checked = appConfig.appScriptsEngineEnabled,
                            onCheckedChange = { v -> onUpdateConfig { it.copy(appScriptsEngineEnabled = v) } }
                        )
                        SettingsToggleRow(
                            title = "Show AI Action / Tool Cards",
                            subtitle = "Display executed in-app function badges above AI responses",
                            checked = appConfig.showAiToolCallBadges,
                            onCheckedChange = { v -> onUpdateConfig { it.copy(showAiToolCallBadges = v) } }
                        )

                        AnimatedVisibility(visible = appConfig.developerModeEnabled) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(color = BurnishedGold.copy(alpha = 0.35f))
                                SettingsToggleRow(
                                    title = "Live Debug Telemetry HUD",
                                    subtitle = "Pin a compact live overlay showing AI latency, engine, memories & events",
                                    checked = appConfig.showLiveDebugHud,
                                    onCheckedChange = { v -> onUpdateConfig { it.copy(showLiveDebugHud = v) } },
                                    testTagName = "settings_live_debug_hud_switch"
                                )
                                SettingsToggleRow(
                                    title = "Verbose eCourts Sync Diagnostics",
                                    subtitle = "Show extra court-switch, script-hook & live eCourts session status messages",
                                    checked = appConfig.verboseSyncDiagnostics,
                                    onCheckedChange = { v -> onUpdateConfig { it.copy(verboseSyncDiagnostics = v) } }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupHeader(
    icon: ImageVector,
    title: String,
    accentColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title.uppercase(Locale.ROOT),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = accentColor,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTagName: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 15.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = RoyalBlue
            ),
            modifier = if (testTagName != null) Modifier.testTag(testTagName) else Modifier
        )
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 2. GEMINI BRAIN ADAPTIVE MEMORY BANK SCREEN
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun AiMemoryManagerContent(
    memories: List<AiMemoryItem>,
    appConfig: AppCustomizationConfig,
    onUpdatePersona: (AiPersonaStyle) -> Unit,
    onToggleAdaptiveMemory: (Boolean) -> Unit,
    onSaveMemory: (id: String?, title: String, content: String, category: AiMemoryCategory, pinned: Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleActive: (String) -> Unit,
    onClearAllMemories: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AiMemoryCategory?>(null) }
    var editingMemory by remember { mutableStateOf<AiMemoryItem?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filtered = remember(memories, searchQuery, selectedCategory) {
        memories.filter { item ->
            val catMatch = selectedCategory == null || item.category == selectedCategory
            val q = searchQuery.trim()
            val textMatch = q.isBlank() ||
                item.title.contains(q, ignoreCase = true) ||
                item.content.contains(q, ignoreCase = true)
            catMatch && textMatch
        }.sortedWith(
            compareByDescending<AiMemoryItem> { it.isPinned }
                .thenByDescending { it.isActive }
                .thenByDescending { it.updatedAtMillis }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Brain Status Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DeepJudicialNavy),
                border = BorderStroke(1.2.dp, CyanHighlight.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(RoyalBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Psychology,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Gemini Brain Memory Bank",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PureWhite
                                )
                                Text(
                                    text = "${memories.count { it.isActive }} active • ${memories.count { it.isPinned }} pinned • Persona: ${appConfig.aiPersonaStyle.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanHighlight
                                )
                            }
                        }
                        Switch(
                            checked = appConfig.adaptiveMemoryEnabled,
                            onCheckedChange = onToggleAdaptiveMemory,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DeepJudicialNavy,
                                checkedTrackColor = CyanHighlight
                            )
                        )
                    }

                    Text(
                        text = "Everything stored here is injected into Gemini Brain on every chat. You can also say \"Remember that...\" directly in AI Chat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.85f)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiPersonaStyle.entries.forEach { persona ->
                            val selected = appConfig.aiPersonaStyle == persona
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) CyanHighlight else PureWhite.copy(alpha = 0.12f),
                                modifier = Modifier.clickable { onUpdatePersona(persona) }
                            ) {
                                Text(
                                    text = persona.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) DeepJudicialNavy else PureWhite,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search + Add / Clear controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search saved memories, rules, chamber info…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        MemoryFilterChip(
                            label = "All (${memories.size})",
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null }
                        )
                    }
                    items(AiMemoryCategory.entries) { cat ->
                        val count = memories.count { it.category == cat }
                        MemoryFilterChip(
                            label = "${cat.label} ($count)",
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalBlue,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Memory", fontWeight = FontWeight.Bold)
                    }
                    if (memories.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear All", color = ErrorRed, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Psychology,
                            contentDescription = null,
                            tint = RoyalBlue.copy(alpha = 0.65f),
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = if (memories.isEmpty()) "No memories stored yet" else "No matching memories",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Add your Advocate name, enrollment number, preferred court, drafting style, or tell Gemini in chat: \"Remember I always want replies in crisp tables with Hindi summary.\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (item.isActive) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                    ),
                    border = BorderStroke(
                        width = if (item.isPinned) 1.4.dp else 1.dp,
                        color = if (item.isPinned) BurnishedGold else ecColors.cardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = RoyalBlue.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = item.category.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalBlue,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (item.source == "AI") {
                                        EmeraldGrant.copy(alpha = 0.14f)
                                    } else {
                                        ecColors.iceSurface
                                    }
                                ) {
                                    Text(
                                        text = if (item.source == "AI") "AI Learned" else "Manual",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (item.source == "AI") EmeraldGrant else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onTogglePin(item.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = "Pin memory",
                                        tint = if (item.isPinned) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Switch(
                                    checked = item.isActive,
                                    onCheckedChange = { onToggleActive(item.id) }
                                )
                            }
                        }

                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = item.content,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { editingMemory = item }) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit")
                            }
                            TextButton(onClick = { onDeleteMemory(item.id) }) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    tint = ErrorRed,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Delete", color = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingMemory != null) {
        MemoryEditorDialog(
            initial = editingMemory,
            onDismiss = {
                showCreateDialog = false
                editingMemory = null
            },
            onSave = { title, content, cat, pinned ->
                onSaveMemory(editingMemory?.id, title, content, cat, pinned)
                showCreateDialog = false
                editingMemory = null
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear All Memories?", fontWeight = FontWeight.Bold) },
            text = { Text("This will erase all ${memories.size} saved Gemini Brain memories. You can always add new ones anytime.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAllMemories()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("Clear All", color = PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MemoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) DeepJudicialNavy else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) CyanHighlight else ecColors.cardBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun MemoryEditorDialog(
    initial: AiMemoryItem?,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, category: AiMemoryCategory, pinned: Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var content by remember { mutableStateOf(initial?.content.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: AiMemoryCategory.PREFERENCE) }
    var pinned by remember { mutableStateOf(initial?.isPinned ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add Gemini Memory" else "Edit Memory",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (e.g. Chamber Header, Default Style)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("What should Gemini remember?") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiMemoryCategory.entries.forEach { cat ->
                        MemoryFilterChip(
                            label = cat.label,
                            selected = category == cat,
                            onClick = { category = cat }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Pin as High-Priority Memory", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim(), content.trim(), category, pinned) },
                enabled = content.isNotBlank()
            ) {
                Text("Save Memory")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ═══════════════════════════════════════════════════════════════════════════════
// 3. CHROME-EXTENSION-STYLE APP SCRIPTS & AUTOMATION STUDIO
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun AppScriptsStudioContent(
    scripts: List<AppExtensionScript>,
    logs: List<ScriptExecutionLog>,
    scriptsEngineEnabled: Boolean,
    isGeneratingWithAi: Boolean,
    onToggleEngineEnabled: (Boolean) -> Unit,
    onToggleScriptEnabled: (String, Boolean) -> Unit,
    onRunScriptNow: (String) -> Unit,
    onSaveScript: (AppExtensionScript) -> Unit,
    onImportScriptJson: (String) -> Unit,
    onDeleteScript: (String) -> Unit,
    onGenerateScriptWithAi: (String) -> Unit,
    onClearLogs: () -> Unit,
    onNotify: (String) -> Unit,
    screenSnapshot: ScreenViewSnapshot = ScreenViewSnapshot(),
    onInspectLiveScreen: () -> Unit = {},
    auditLogs: List<ExtensionAuditEntry> = emptyList(),
    activeWorkflows: List<ActiveWorkflowStatus> = emptyList(),
    lastDebugResult: WorkflowExecutionResult? = null,
    registeredListeners: List<RegisteredEventListenerInfo> = emptyList(),
    recentEvents: List<ExtensionEvent> = emptyList(),
    onValidateScriptJson: (String) -> ExtensionValidationResult = { raw ->
        validateExtensionJson(raw, scripts.map { it.id }.toSet())
    },
    onImportScriptJsonWithPermissions: (String, Set<ExtensionPermission>?) -> Unit = { raw, _ ->
        onImportScriptJson(raw)
    },
    onRunScriptDebug: (String) -> Unit = onRunScriptNow,
    onCancelWorkflow: (String?) -> Unit = {},
    onTogglePermission: (String, ExtensionPermission, Boolean) -> Unit = { _, _, _ -> },
    onGrantAllPermissions: (String) -> Unit = {},
    onRevokeAllPermissions: (String) -> Unit = {},
    onExportBackupJson: () -> String = { "{}" },
    onRestoreBackupJson: (String) -> Unit = {},
    onClearAuditLogs: () -> Unit = {},
    onClearDebugResult: () -> Unit = {}
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    var activeTab by remember { mutableStateOf(0) } // 0 = Extensions, 1 = Logs & Audit, 2 = Dev Tools
    var logSubTab by remember { mutableStateOf(0) } // 0 = Execution Logs, 1 = Security Audit
    var aiGoalInput by remember { mutableStateOf("") }
    var editingScript by remember { mutableStateOf<AppExtensionScript?>(null) }
    var permissionScriptId by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportJsonDialog by remember { mutableStateOf(false) }
    var showScreenInspectorDialog by remember { mutableStateOf(false) }
    var showRestoreBackupDialog by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }
    var importSelectedPermissions by remember { mutableStateOf<Set<ExtensionPermission>>(emptySet()) }
    var lastValidatedJson by remember { mutableStateOf("") }
    var restoreBackupText by remember { mutableStateOf("") }

    val timeFmt = remember { SimpleDateFormat("dd MMM, hh:mm:ss a", Locale.getDefault()) }
    val installedIds = remember(scripts) { scripts.map { it.id }.toSet() }
    val permissionScript = remember(scripts, permissionScriptId) {
        scripts.firstOrNull { it.id == permissionScriptId }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DeepJudicialNavy),
                border = BorderStroke(1.2.dp, CyanHighlight.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.linearGradient(listOf(RoyalBlue, Color(0xFF0091B5)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Extension,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Scripts & Extensions",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = PureWhite
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = CyanHighlight.copy(alpha = 0.22f),
                                        border = BorderStroke(0.8.dp, CyanHighlight.copy(alpha = 0.7f))
                                    ) {
                                        Text(
                                            text = "v$EXTENSION_ENGINE_API_VERSION",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = CyanHighlight,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${scripts.count { it.enabled }}/${scripts.size} active • ${scripts.sumOf { it.runCount }} runs • Schema v$EXTENSION_SCHEMA_VERSION_CURRENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanHighlight
                                )
                            }
                        }
                        Switch(
                            checked = scriptsEngineEnabled,
                            onCheckedChange = onToggleEngineEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DeepJudicialNavy,
                                checkedTrackColor = CyanHighlight
                            )
                        )
                    }
                    Text(
                        text = "Modular event-driven automation platform with granular capability permissions, on-device ML Kit document OCR, workflow debugger, and v1/v2 JSON compatibility.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.85f)
                    )

                    // Live Running Workflow Banner
                    if (activeWorkflows.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0E3568),
                            border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.8f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = CyanHighlight
                                )
                                val topRun = activeWorkflows.first()
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Running: ${topRun.scriptName} (${activeWorkflows.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Step ${topRun.currentStepIndex}/${topRun.totalSteps.coerceAtLeast(1)}: ${topRun.currentActionLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanHighlight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(
                                    onClick = { onCancelWorkflow(topRun.runId) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Cancel,
                                        contentDescription = "Cancel workflow",
                                        tint = Color(0xFFFF8A80),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Cancel", color = Color(0xFFFF8A80), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // 3-Segment Switcher: Extensions | Logs & Audit | Dev Tools
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple(0, "Extensions (${scripts.size})", Icons.Filled.Extension),
                            Triple(1, "Logs (${logs.size})", Icons.Filled.History),
                            Triple(2, "Dev Tools", Icons.Filled.BugReport)
                        ).forEach { (idx, label, icon) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (activeTab == idx) CyanHighlight else PureWhite.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeTab = idx }
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        icon,
                                        contentDescription = null,
                                        tint = if (activeTab == idx) DeepJudicialNavy else PureWhite,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (activeTab == idx) DeepJudicialNavy else PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeTab == 0) {
            // 1-Click AI Script Generator Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, RoyalBlue.copy(alpha = 0.45f)),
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
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Build an Extension with Gemini AI",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                            )
                        }
                        OutlinedTextField(
                            value = aiGoalInput,
                            onValueChange = { aiGoalInput = it },
                            placeholder = {
                                Text("e.g. Whenever a Cause List loads, ask Gemini to extract all urgent bail & evidence cases")
                            },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val goal = aiGoalInput.trim()
                                    if (goal.isNotBlank()) {
                                        aiGoalInput = ""
                                        onGenerateScriptWithAi(goal)
                                    }
                                },
                                enabled = aiGoalInput.isNotBlank() && !isGeneratingWithAi,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalBlue,
                                    contentColor = PureWhite
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isGeneratingWithAi) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = PureWhite
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Building Script…", fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Generate & Install", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showCreateDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Script", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    importJsonText = ""
                                    importSelectedPermissions = emptySet()
                                    lastValidatedJson = ""
                                    showImportJsonDialog = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Import JSON", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                onInspectLiveScreen()
                                showScreenInspectorDialog = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Inspect Live Screen View & Selectors",
                                fontWeight = FontWeight.Bold,
                                color = if (ecColors.isDark) CyanHighlight else RoyalBlue
                            )
                        }
                    }
                }
            }

            // Installed Scripts List
            items(scripts, key = { it.id }) { script ->
                val missingPerms = remember(script) { script.missingPermissions() }
                val missingDeps = remember(script, installedIds) {
                    script.dependencies.filterNot { it in installedIds }
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = if (script.enabled && scriptsEngineEnabled) 1.2.dp else 1.dp,
                        color = if (script.enabled && scriptsEngineEnabled) RoyalBlue.copy(alpha = 0.55f) else ecColors.cardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = RoyalBlue.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = script.trigger.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = RoyalBlue,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = CyanHighlight.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "v${script.schemaVersion}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (script.configuration.priority != 50) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = EmeraldGrant.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "P${script.configuration.priority}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldGrant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (script.isBuiltIn) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = BurnishedGold.copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = "Built-in",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = BurnishedGold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = script.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Switch(
                                checked = script.enabled,
                                onCheckedChange = { onToggleScriptEnabled(script.id, it) }
                            )
                        }

                        Text(
                            text = script.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 17.sp
                        )

                        // Missing Permissions Warning Banner
                        if (missingPerms.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ecColors.amberAlertFill,
                                border = BorderStroke(1.dp, ecColors.amberAlertBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { permissionScriptId = script.id }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.WarningAmber,
                                        contentDescription = null,
                                        tint = if (ecColors.isDark) GoldAccentRich else BurnishedGoldDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${missingPerms.size} permission(s) not granted: ${missingPerms.joinToString { it.label }}. Tap to review.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (ecColors.isDark) Color(0xFFFDEBC0) else OnBurnishedGoldContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Missing Dependencies Warning
                        if (missingDeps.isNotEmpty()) {
                            Text(
                                text = "Missing dependencies: ${missingDeps.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Action Pipeline Steps Preview
                        if (script.actions.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                script.actions.forEachIndexed { idx, step ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ecColors.iceSurface.copy(alpha = 0.7f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${idx + 1}. ${step.type.label}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = RoyalBlue
                                            )
                                            if (step.param1.isNotBlank()) {
                                                Text(
                                                    text = "→ ${step.param1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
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
                                text = buildString {
                                    append("Runs: ${script.runCount}")
                                    append(" • Perms: ${script.grantedPermissions.size}/${script.requiredPermissions().size}")
                                    script.lastRunAtMillis?.let {
                                        append(" • Last: ${timeFmt.format(Date(it))}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(color = ecColors.cardBorderSoft)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onRunScriptNow(script.id) },
                                enabled = scriptsEngineEnabled,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DeepJudicialNavy,
                                    contentColor = PureWhite
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Run", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                IconButton(
                                    onClick = { onRunScriptDebug(script.id) },
                                    enabled = scriptsEngineEnabled
                                ) {
                                    Icon(Icons.Filled.BugReport, contentDescription = "Debug Workflow", tint = EmeraldGrant, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { permissionScriptId = script.id }) {
                                    Icon(
                                        Icons.Filled.Security,
                                        contentDescription = "Manage Permissions",
                                        tint = if (missingPerms.isNotEmpty()) BurnishedGold else RoyalBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { editingScript = script }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Script", tint = RoyalBlue, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(
                                            ClipData.newPlainText(
                                                "eCourts Script JSON",
                                                script.toJsonObject().toString(2)
                                            )
                                        )
                                        onNotify("Copied script JSON (schema v${script.schemaVersion}) to clipboard.")
                                    }
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy JSON", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteScript(script.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Script", tint = ErrorRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else if (activeTab == 1) {
            // EXECUTION LOGS & SECURITY AUDIT TAB
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MemoryFilterChip(
                            label = "Executions (${logs.size})",
                            selected = logSubTab == 0,
                            onClick = { logSubTab = 0 }
                        )
                        MemoryFilterChip(
                            label = "Security Audit (${auditLogs.size})",
                            selected = logSubTab == 1,
                            onClick = { logSubTab = 1 }
                        )
                    }
                    TextButton(
                        onClick = { if (logSubTab == 0) onClearLogs() else onClearAuditLogs() }
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Clear", color = ErrorRed, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (logSubTab == 0) {
                if (logs.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, ecColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.History,
                                    contentDescription = null,
                                    tint = RoyalBlue.copy(alpha = 0.6f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Text("No script executions yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Tap 'Run' or the Debug icon on any extension, or trigger an app event.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(logs, key = { it.id }) { log ->
                        var expanded by remember(log.id) { mutableStateOf(false) }
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, ecColors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (log.stepRecords.isNotEmpty()) expanded = !expanded }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (log.success) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (log.success) SuccessGreen else ErrorRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "${log.scriptName} • ${log.triggerLabel}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = log.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = buildString {
                                                append(timeFmt.format(Date(log.timestampMillis)))
                                                if (log.durationMs > 0L) append(" • ${log.durationMs}ms")
                                                if (log.stepRecords.isNotEmpty()) {
                                                    append(" • ${log.stepRecords.size} step(s)")
                                                    append(if (expanded) " ▲" else " ▼")
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                        )
                                    }
                                }
                                if (expanded && log.stepRecords.isNotEmpty()) {
                                    HorizontalDivider(color = ecColors.cardBorderSoft)
                                    log.stepRecords.forEach { rec ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "#${rec.stepIndex + 1} ${rec.actionType} [${rec.status}] (${rec.durationMs}ms)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when (rec.status) {
                                                        "OK" -> SuccessGreen
                                                        "SKIPPED" -> BurnishedGold
                                                        else -> ErrorRed
                                                    }
                                                )
                                                if (rec.outputSummary.isNotBlank()) {
                                                    Text(
                                                        text = rec.outputSummary,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (!rec.errorDetail.isNullOrBlank()) {
                                                    Text(
                                                        text = "Error: ${rec.errorDetail}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ErrorRed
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
            } else {
                // Security Audit Log
                if (auditLogs.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, ecColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Security, contentDescription = null, tint = RoyalBlue.copy(alpha = 0.6f), modifier = Modifier.size(36.dp))
                                Text("No security audit events yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Permission grants, revocations, OCR runs, input writes, and blocked actions are recorded here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(auditLogs, key = { it.id }) { entry ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, if (entry.allowed) ecColors.cardBorder else ErrorRed.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${entry.category} • ${entry.action}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (entry.allowed) RoyalBlue else ErrorRed
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (entry.allowed) SuccessGreen.copy(alpha = 0.14f) else ErrorRed.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = if (entry.allowed) "ALLOWED" else "BLOCKED",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (entry.allowed) SuccessGreen else ErrorRed,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${entry.scriptName}: ${entry.detail}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = timeFmt.format(Date(entry.timestampMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // DEV TOOLS TAB: Backup/Restore, Event Listener Inspector, Recent Events, Safety Boundaries
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Backup & Restore All Extensions",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Export all ${scripts.size} installed extensions (v2 JSON bundle) or restore a previously saved backup.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val bundle = onExportBackupJson()
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("eCourts Extensions Backup", bundle))
                                    onNotify("Copied backup JSON (${scripts.size} extensions) to clipboard.")
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy Backup", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    restoreBackupText = ""
                                    showRestoreBackupDialog = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Restore JSON", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Event Listener Inspector
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Registered Event Listeners (${registeredListeners.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (registeredListeners.isEmpty()) {
                            Text(
                                text = "No enabled extensions are currently listening to lifecycle events.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            registeredListeners.forEach { listener ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ecColors.iceSurface.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                        Text(
                                            text = "${listener.trigger.name} • P${listener.priority} → ${listener.scriptName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = RoyalBlue
                                        )
                                        if (listener.conditionExpression.isNotBlank()) {
                                            Text(
                                                text = "Filter: ${listener.conditionExpression}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Observed Events
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Recent Observed App Events (${recentEvents.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (recentEvents.isEmpty()) {
                            Text(
                                text = "Events will appear here as you switch tabs, search cases, load cause lists, or interact with AI.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            recentEvents.take(15).forEach { ev ->
                                Text(
                                    text = "• ${ev.type.name} (${timeFmt.format(Date(ev.timestampMillis))})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Local OCR & Safety Boundaries Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Engine 2.0 Runtime & Safety Policies",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "• API Version: $EXTENSION_ENGINE_API_VERSION (Schema v$EXTENSION_SCHEMA_VERSION_CURRENT, v1 auto-migrated)\n• Local On-Device OCR: Google ML Kit Latin Text Recognition (authorized attached documents only)\n• Security Guard: Official eCourts CAPTCHA images & CAPTCHA inputs are strictly blocked from OCR and automated input writes to preserve human verification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingScript != null) {
        ScriptEditorDialog(
            initial = editingScript,
            onDismiss = {
                showCreateDialog = false
                editingScript = null
            },
            onSave = { script ->
                onSaveScript(script)
                showCreateDialog = false
                editingScript = null
            }
        )
    }

    // Upgraded Import JSON Dialog with live schema validator + permission review
    if (showImportJsonDialog) {
        val validation = remember(importJsonText, scripts) {
            if (importJsonText.isBlank()) null else onValidateScriptJson(importJsonText)
        }
        if (validation != null && validation.isValid && importJsonText != lastValidatedJson) {
            lastValidatedJson = importJsonText
            importSelectedPermissions = validation.parsedScript?.grantedPermissions.orEmpty()
        }
        AlertDialog(
            onDismissRequest = { showImportJsonDialog = false },
            title = { Text("Import & Validate Extension JSON", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Supports Engine 2.0 (v2) and legacy v1 JSON scripts. Validation and permission review run before installation.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = importJsonText,
                        onValueChange = { importJsonText = it },
                        placeholder = { Text("{\"schemaVersion\": 2, \"name\": \"...\", \"trigger\": \"MANUAL_QUICK_BUTTON\", \"actions\": [...]}") },
                        minLines = 5,
                        maxLines = 10,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (validation != null) {
                        if (validation.errors.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ErrorRed.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Validation Errors", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ErrorRed)
                                    validation.errors.forEach { err ->
                                        Text("• $err", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SuccessGreen.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Valid JSON (schema v${validation.detectedSchemaVersion} → v$EXTENSION_SCHEMA_VERSION_CURRENT) • ${validation.parsedScript?.name.orEmpty()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessGreen,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        if (validation.warnings.isNotEmpty()) {
                            validation.warnings.forEach { warn ->
                                Text("⚠ $warn", style = MaterialTheme.typography.labelSmall, color = BurnishedGold)
                            }
                        }
                        if (validation.isValid && validation.requiredPermissions.isNotEmpty()) {
                            Text(
                                text = "Review & Grant Permissions:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            validation.requiredPermissions.forEach { perm ->
                                val checked = perm in importSelectedPermissions
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            importSelectedPermissions = if (checked) {
                                                importSelectedPermissions - perm
                                            } else {
                                                importSelectedPermissions + perm
                                            }
                                        },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            importSelectedPermissions = if (isChecked) {
                                                importSelectedPermissions + perm
                                            } else {
                                                importSelectedPermissions - perm
                                            }
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (perm.isSensitive) "${perm.label} (Sensitive)" else perm.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (perm.isSensitive) BurnishedGold else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = perm.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportScriptJsonWithPermissions(importJsonText, importSelectedPermissions)
                        showImportJsonDialog = false
                    },
                    enabled = validation?.isValid == true
                ) {
                    Text("Install Script")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportJsonDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Per-Script Permission Manager Dialog
    if (permissionScript != null) {
        ExtensionPermissionsDialog(
            script = permissionScript,
            onDismiss = { permissionScriptId = null },
            onTogglePermission = { perm, granted ->
                onTogglePermission(permissionScript.id, perm, granted)
            },
            onGrantAll = { onGrantAllPermissions(permissionScript.id) },
            onRevokeAll = { onRevokeAllPermissions(permissionScript.id) }
        )
    }

    // Workflow Debugger Dialog
    if (lastDebugResult != null) {
        WorkflowDebuggerDialog(
            result = lastDebugResult,
            onDismiss = onClearDebugResult
        )
    }

    // Restore Extensions Backup Dialog
    if (showRestoreBackupDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreBackupDialog = false },
            title = { Text("Restore Extensions Backup", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Paste an exported eCourts Extensions Backup JSON bundle (or JSON array of scripts) below.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = restoreBackupText,
                        onValueChange = { restoreBackupText = it },
                        minLines = 6,
                        maxLines = 12,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreBackupJson(restoreBackupText)
                        showRestoreBackupDialog = false
                    },
                    enabled = restoreBackupText.isNotBlank()
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreBackupDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showScreenInspectorDialog) {
        AlertDialog(
            onDismissRequest = { showScreenInspectorDialog = false },
            title = { Text("Live Screen Inspector", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Screen: ${screenSnapshot.activeScreenName} (${screenSnapshot.activeTabName})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = RoyalBlue
                    )
                    Text(
                        text = "Detected CNRs (${screenSnapshot.cnrNumbers.size}): ${screenSnapshot.cnrNumbers.joinToString(", ").ifBlank { "None" }}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Case Numbers (${screenSnapshot.caseNumbers.size}): ${screenSnapshot.caseNumbers.joinToString(", ").ifBlank { "None" }}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Dates (${screenSnapshot.dates.size}): ${screenSnapshot.dates.joinToString(", ").ifBlank { "None" }}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    HorizontalDivider()
                    Text(
                        text = "Readable Screen Text Preview:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = screenSnapshot.visibleText.take(900).ifBlank { "No text captured yet." },
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onInspectLiveScreen()
                    onNotify("Refreshed live screen snapshot.")
                }) {
                    Text("Refresh Scan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showScreenInspectorDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ExtensionPermissionsDialog(
    script: AppExtensionScript,
    onDismiss: () -> Unit,
    onTogglePermission: (ExtensionPermission, Boolean) -> Unit,
    onGrantAll: () -> Unit,
    onRevokeAll: () -> Unit
) {
    val required = remember(script) { script.requiredPermissions() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Extension Permissions", fontWeight = FontWeight.ExtraBold)
                Text(
                    text = script.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (required.isEmpty()) {
                    Text("This extension requires no special capabilities.", style = MaterialTheme.typography.bodySmall)
                } else {
                    required.forEach { perm ->
                        val isGranted = perm in script.grantedPermissions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = if (perm.isSensitive) "${perm.label} (Sensitive)" else perm.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (perm.isSensitive) BurnishedGold else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = perm.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isGranted,
                                onCheckedChange = { onTogglePermission(perm, it) }
                            )
                        }
                        HorizontalDivider()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onGrantAll,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Grant All", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onRevokeAll,
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Revoke All", color = ErrorRed, maxLines = 1)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
private fun WorkflowDebuggerDialog(
    result: WorkflowExecutionResult,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Workflow Debugger", fontWeight = FontWeight.ExtraBold)
                Text(
                    text = "${result.scriptName} • ${if (result.success) "SUCCESS" else if (result.cancelled) "CANCELLED" else "FAILED"} (${result.durationMs}ms)",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (result.success) SuccessGreen else ErrorRed,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = result.summary, style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Text("Step-by-Step Execution (${result.stepRecords.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                result.stepRecords.forEach { rec ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = LocalECourtsColors.current.iceSurface.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "#${rec.stepIndex + 1} ${rec.actionType} • ${rec.status} • ${rec.durationMs}ms",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = when (rec.status) {
                                    "OK" -> SuccessGreen
                                    "SKIPPED" -> BurnishedGold
                                    else -> ErrorRed
                                }
                            )
                            if (rec.outputSummary.isNotBlank()) {
                                Text(
                                    text = rec.outputSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (!rec.errorDetail.isNullOrBlank()) {
                                Text(
                                    text = "Error: ${rec.errorDetail}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ErrorRed
                                )
                            }
                        }
                    }
                }
                if (result.finalVariables.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Captured Variables", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    result.finalVariables.entries
                        .filter { it.key in setOf("ocr_result", "ocr_confidence", "screen_selected", "screen_cnrs", "screen_cases", "last_error", "image_handle") }
                        .forEach { (k, v) ->
                            if (v.isNotBlank()) {
                                Text(
                                    text = "$k = ${v.take(140)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                                )
                            }
                        }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun ExtensionConfirmationDialog(
    request: PendingExtensionConfirmation,
    onApprove: (String) -> Unit,
    onDecline: () -> Unit
) {
    var editedText by remember(request.requestId) { mutableStateOf(request.editableValue) }
    AlertDialog(
        onDismissRequest = onDecline,
        title = {
            Column {
                Text(request.title, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = "Requested by extension: ${request.scriptName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalBlue
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = request.message, style = MaterialTheme.typography.bodySmall)
                if (request.allowEditing) {
                    OutlinedTextField(
                        value = editedText,
                        onValueChange = { editedText = it },
                        label = { Text(request.targetInputLabel ?: "Suggested Value") },
                        singleLine = false,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApprove(editedText) },
                colors = ButtonDefaults.buttonColors(containerColor = DeepJudicialNavy, contentColor = PureWhite)
            ) {
                Text("Approve", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDecline) {
                Text("Decline")
            }
        }
    )
}

@Composable
private fun ScriptEditorDialog(
    initial: AppExtensionScript?,
    onDismiss: () -> Unit,
    onSave: (AppExtensionScript) -> Unit
) {
    var modeTab by remember { mutableStateOf(0) } // 0 = Visual Builder, 1 = Custom Code, 2 = Raw JSON
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var trigger by remember { mutableStateOf(initial?.trigger ?: ScriptTriggerEvent.MANUAL_QUICK_BUTTON) }
    var conditionExpression by remember { mutableStateOf(initial?.conditionExpression.orEmpty()) }
    var customCode by remember { mutableStateOf(initial?.customCode.orEmpty()) }
    val steps = remember {
        mutableStateListOf<ScriptActionStep>().apply {
            if (initial != null && initial.actions.isNotEmpty()) {
                addAll(initial.actions)
            } else {
                add(ScriptActionStep(type = ScriptActionType.RUN_AI_PROMPT, param1 = ""))
            }
        }
    }
    var rawJson by remember {
        mutableStateOf(
            (initial ?: AppExtensionScript(
                name = "My Custom Extension",
                description = "Runs a custom AI task or app automation.",
                trigger = ScriptTriggerEvent.MANUAL_QUICK_BUTTON,
                actions = listOf(ScriptActionStep(ScriptActionType.RUN_AI_PROMPT, "Summarize my hearings for {{today}}"))
            )).toJsonObject().toString(2)
        )
    }
    var jsonError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (initial == null) "Create App Extension Script" else "Edit Extension Script",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )

                // Visual Builder vs Custom Code vs Raw JSON tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MemoryFilterChip(
                        label = "Visual Builder",
                        selected = modeTab == 0,
                        onClick = {
                            if (modeTab == 2) {
                                parseAppExtensionScriptJson(rawJson).onSuccess { parsed ->
                                    name = parsed.name
                                    description = parsed.description
                                    trigger = parsed.trigger
                                    conditionExpression = parsed.conditionExpression
                                    customCode = parsed.customCode
                                    steps.clear()
                                    steps.addAll(parsed.actions)
                                    jsonError = null
                                    modeTab = 0
                                }.onFailure { err ->
                                    jsonError = err.localizedMessage ?: "Invalid JSON"
                                }
                            } else {
                                modeTab = 0
                            }
                        }
                    )
                    MemoryFilterChip(
                        label = "Custom Code",
                        selected = modeTab == 1,
                        onClick = {
                            if (modeTab == 2) {
                                parseAppExtensionScriptJson(rawJson).onSuccess { parsed ->
                                    name = parsed.name
                                    description = parsed.description
                                    trigger = parsed.trigger
                                    conditionExpression = parsed.conditionExpression
                                    customCode = parsed.customCode
                                    steps.clear()
                                    steps.addAll(parsed.actions)
                                    jsonError = null
                                    modeTab = 1
                                }.onFailure { err ->
                                    jsonError = err.localizedMessage ?: "Invalid JSON"
                                }
                            } else {
                                modeTab = 1
                            }
                        }
                    )
                    MemoryFilterChip(
                        label = "Raw JSON",
                        selected = modeTab == 2,
                        onClick = {
                            val current = AppExtensionScript(
                                id = initial?.id ?: UUID.randomUUID().toString(),
                                name = name.ifBlank { "Custom App Script" },
                                description = description.ifBlank { "Custom automation script." },
                                trigger = trigger,
                                conditionExpression = conditionExpression.trim(),
                                customCode = customCode.trim(),
                                actions = steps.toList(),
                                enabled = initial?.enabled ?: true,
                                isBuiltIn = initial?.isBuiltIn ?: false
                            )
                            rawJson = current.toJsonObject().toString(2)
                            jsonError = null
                            modeTab = 2
                        }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (modeTab == 0) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Extension Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("What does this script do?") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Trigger Event",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ScriptTriggerEvent.entries.forEach { ev ->
                                MemoryFilterChip(
                                    label = ev.badge,
                                    selected = trigger == ev,
                                    onClick = { trigger = ev }
                                )
                            }
                        }
                        Text(
                            text = trigger.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = conditionExpression,
                            onValueChange = { conditionExpression = it },
                            label = { Text("Auto-Trigger Condition (optional)") },
                            placeholder = { Text("e.g. screen contains 'Bail'  OR  tab == 'CAUSE_LIST'") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Action Steps (${steps.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = {
                                    steps.add(ScriptActionStep(type = ScriptActionType.SHOW_ALERT_BANNER, param1 = ""))
                                }
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Add Step")
                            }
                        }

                        steps.forEachIndexed { idx, step ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = LocalECourtsColors.current.iceSurface.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, LocalECourtsColors.current.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Step ${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (steps.size > 1) {
                                            IconButton(
                                                onClick = { steps.removeAt(idx) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove step", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ScriptActionType.entries.forEach { actionType ->
                                            MemoryFilterChip(
                                                label = actionType.label,
                                                selected = step.type == actionType,
                                                onClick = { steps[idx] = step.copy(type = actionType) }
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = step.param1,
                                        onValueChange = { steps[idx] = step.copy(param1 = it) },
                                        label = { Text(step.type.param1Hint, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                                        minLines = 1,
                                        maxLines = 4,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (step.type.param2Hint.isNotBlank()) {
                                        OutlinedTextField(
                                            value = step.param2,
                                            onValueChange = { steps[idx] = step.copy(param2 = it) },
                                            label = { Text(step.type.param2Hint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (step.type.param3Hint.isNotBlank()) {
                                        OutlinedTextField(
                                            value = step.param3,
                                            onValueChange = { steps[idx] = step.copy(param3 = it) },
                                            label = { Text(step.type.param3Hint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Variables: {{today}}, {{court}}, {{screen_name}}, {{screen_selected}}, {{screen_cnrs}}, {{screen_cases}}, {{screen_dates}}, {{screen_ocr_text}}, {{ocr_result}}, {{ocr_confidence}}, {{clipboard_text}}, {{saved_count}}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (modeTab == 1) {
                        Text(
                            text = "Write Custom Script Code (runs automatically on trigger or tap):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Screen OCR" to "let txt = screen.ocr()\nclipboard.copy(txt, \"Screen OCR\")\ninput.paste(\"AI_PROMPT\")\nui.toast(\"Screen OCR pasted to AI input\")\n",
                                "Paste Input" to "input.paste(\"CASE_STATUS_QUERY\")\nui.toast(\"Pasted clipboard into search\")\n",
                                "Read CNRs" to "let cnrs = screen.select(\"CNR_NUMBERS\")\nclipboard.copy(cnrs)\ninput.set(\"CNR_INPUT\", cnrs, \"DIRECT\")\n",
                                "Doc OCR" to "let text = ocr.recognize(\"LATEST_ATTACHMENT\")\nclipboard.copy(text)\nui.toast(\"OCR: \" + text)\n",
                                "Add UI Button" to "ui.addButton(\"Quick Scan\", \"FLOATING_DOCK\", \"let c = screen.ocr(); clipboard.copy(c); ui.toast(c)\")\n",
                                "If Match" to "if (contains(screen.read(), \"Bail\")) {\n  ui.toast(\"Bail case detected on screen!\")\n}\n",
                                "Ask AI" to "ai.ask(\"Analyze these screen items: \" + screen.select(\"CASE_NUMBERS\"))\n"
                            ).forEach { (chipLabel, snippet) ->
                                MemoryFilterChip(
                                    label = "+ $chipLabel",
                                    selected = false,
                                    onClick = { customCode = (customCode + "\n" + snippet).trimStart() }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = customCode,
                            onValueChange = { customCode = it },
                            placeholder = {
                                Text("let txt = screen.ocr()\nclipboard.copy(txt)\ninput.paste(\"AI_PROMPT\")\nui.toast(\"Captured & pasted\")")
                            },
                            minLines = 10,
                            maxLines = 16,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Supported commands: screen.ocr(), screen.select(...), screen.read(), screen.count(...), ocr.recognize(\"SCREEN_VIEW\"|\"LATEST_ATTACHMENT\"), ocr.confidence(), clipboard.copy(text), clipboard.read(), input.paste(field), input.set(field, val, \"DIRECT\"), log(msg), if (contains(a, b)) { ... }, ui.addButton(label, placement, code), ui.toast(msg), ai.ask(prompt), nav.go(tab), memory.save(k, v), reminder.add(title, date, time), setting.set(key, true/false)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        OutlinedTextField(
                            value = rawJson,
                            onValueChange = {
                                rawJson = it
                                jsonError = null
                            },
                            minLines = 12,
                            maxLines = 18,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!jsonError.isNullOrBlank()) {
                            Text(
                                text = "JSON Error: $jsonError",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (modeTab == 2) {
                                parseAppExtensionScriptJson(rawJson).onSuccess { parsed ->
                                    onSave(parsed.copy(id = initial?.id ?: parsed.id))
                                }.onFailure { err ->
                                    jsonError = err.localizedMessage ?: "Invalid JSON"
                                }
                            } else {
                                val base = initial ?: AppExtensionScript(
                                    id = UUID.randomUUID().toString(),
                                    name = name.trim().ifBlank { "Custom App Script" },
                                    description = description.trim().ifBlank { "Custom automation extension." }
                                )
                                onSave(
                                    base.copy(
                                        name = name.trim().ifBlank { "Custom App Script" },
                                        description = description.trim().ifBlank { "Custom automation extension." },
                                        trigger = trigger,
                                        conditionExpression = conditionExpression.trim(),
                                        customCode = customCode.trim(),
                                        actions = steps.toList()
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepJudicialNavy, contentColor = PureWhite)
                    ) {
                        Text("Save Script", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 3B. DYNAMIC SCRIPT-INJECTED UI BUTTONS FLOATING DOCK
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun InjectedUiButtonsDock(
    buttons: List<InjectedUiButton>,
    onTriggerButton: (String) -> Unit,
    onRemoveButton: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dockButtons = remember(buttons) {
        buttons.filter {
            it.placement == DynamicUiButtonPlacement.FLOATING_DOCK ||
                it.placement == DynamicUiButtonPlacement.SCREEN_HEADER
        }
    }
    if (dockButtons.isEmpty()) return

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("injected_ui_buttons_dock"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(dockButtons, key = { it.id }) { btn ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xEB071F52),
                border = BorderStroke(1.2.dp, CyanHighlight.copy(alpha = 0.8f)),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .clickable { onTriggerButton(btn.id) }
                        .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = CyanHighlight,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = btn.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove custom button",
                        tint = PureWhite.copy(alpha = 0.65f),
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { onRemoveButton(btn.id) }
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// 4. LIVE DEVELOPER & DEBUG TELEMETRY HUD BAR
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun DeveloperDebugHudBar(
    telemetry: LiveDebugTelemetry,
    aiEngineLabel: String,
    memoriesCount: Int,
    activeScriptsCount: Int,
    onOpenScripts: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xEE08142E),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.75f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("developer_debug_hud_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = BurnishedGold
            ) {
                Text(
                    text = "DEV",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = DeepJudicialNavy,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
            Text(
                text = buildString {
                    if (telemetry.lastAiLatencyMs > 0) append("${telemetry.lastAiLatencyMs}ms • ")
                    append("Mem:$memoriesCount • Ext:$activeScriptsCount • ")
                    append(telemetry.lastEventLabel)
                },
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = CyanHighlight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.Extension,
                contentDescription = "Open Scripts Studio",
                tint = PureWhite.copy(alpha = 0.85f),
                modifier = Modifier
                    .size(16.dp)
                    .clickable(onClick = onOpenScripts)
            )
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Open Settings",
                tint = PureWhite.copy(alpha = 0.85f),
                modifier = Modifier
                    .size(16.dp)
                    .clickable(onClick = onOpenSettings)
            )
        }
    }
}
