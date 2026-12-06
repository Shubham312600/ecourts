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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.data.AiMemoryCategory
import com.example.data.AiMemoryItem
import com.example.data.AiPersonaStyle
import com.example.data.AppCustomizationConfig
import com.example.data.AppExtensionScript
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Widgets
import com.example.data.DrawerDestination
import com.example.data.LiveDebugTelemetry
import com.example.data.ScriptActionStep
import com.example.data.ScriptActionType
import com.example.data.ScriptExecutionLog
import com.example.data.ScriptTriggerCondition
import com.example.data.ScriptTriggerEvent
import com.example.data.ScriptUiButtonConfig
import com.example.data.ScriptUiButtonSlot
import com.example.data.ScriptUiTarget
import com.example.data.parseAppExtensionScriptJson
import com.example.data.toJsonObject
import com.example.scripts.ScreenSnapshot
import com.example.ui.components.LiveScreenInspectorPanel
import com.example.ui.components.parseSafeAccentColor
import com.example.ui.components.scriptIconForTag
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
    runtimeUiButtons: List<ScriptUiButtonConfig> = emptyList(),
    liveScreenSnapshot: ScreenSnapshot? = null,
    lastConsoleOutput: String = "",
    isRunningCustomScript: Boolean = false,
    onTestRunCustomJs: (code: String, name: String) -> Unit = { _, _ -> },
    onRunUiButton: (ScriptUiButtonConfig) -> Unit = {},
    onRemoveDynamicButton: (String) -> Unit = {},
    onClearDynamicButtons: () -> Unit = {},
    onInstallStarterTemplates: () -> Unit = {}
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    var activeTab by remember { mutableStateOf(0) } // 0 = Extensions, 1 = Inspector & UI, 2 = Logs
    var aiGoalInput by remember { mutableStateOf("") }
    var editingScript by remember { mutableStateOf<AppExtensionScript?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportJsonDialog by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }

    val timeFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    val allConfiguredButtons = remember(scripts, runtimeUiButtons) {
        val list = mutableListOf<ScriptUiButtonConfig>()
        scripts.filter { it.enabled }.forEach { sc ->
            sc.uiButtons.forEach { btn ->
                list.add(if (btn.scriptId.isBlank()) btn.copy(scriptId = sc.id) else btn)
            }
        }
        runtimeUiButtons.forEach { dyn ->
            if (list.none { it.id == dyn.id }) list.add(dyn)
        }
        list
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
                                Text(
                                    text = "App Scripts & Extensions",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PureWhite
                                )
                                Text(
                                    text = "${scripts.count { it.enabled }}/${scripts.size} active • ${allConfiguredButtons.size} UI btn • ${scripts.sumOf { it.runCount }} runs",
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
                        text = "Run custom JavaScript in a secure sandbox, inject custom UI buttons onto any screen, inspect & select live screen data (CNRs, cases, cause lists, chat), and fire automatic custom triggers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.86f)
                    )

                    // 3-Tab Switcher: Extensions | Screen & UI | Logs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        @Composable
                        fun StudioTabChip(index: Int, icon: ImageVector, label: String) {
                            val selected = activeTab == index
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) CyanHighlight else PureWhite.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeTab = index }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) DeepJudicialNavy else PureWhite,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) DeepJudicialNavy else PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        StudioTabChip(0, Icons.Filled.Extension, "Scripts (${scripts.size})")
                        StudioTabChip(1, Icons.Filled.Visibility, "Screen & UI")
                        StudioTabChip(2, Icons.Filled.History, "Logs (${logs.size})")
                    }
                }
            }
        }

        when (activeTab) {
            0 -> {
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
                                    text = "Build a JS Extension with Gemini AI",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                                )
                            }
                            OutlinedTextField(
                                value = aiGoalInput,
                                onValueChange = { aiGoalInput = it },
                                placeholder = {
                                    Text("e.g. Add a button on Cause List that extracts all bail cases and copies them")
                                },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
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
                                modifier = Modifier.fillMaxWidth()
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showCreateDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("New Script", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        importJsonText = ""
                                        showImportJsonDialog = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Import", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = onInstallStarterTemplates,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Templates", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // Installed Scripts List
                items(scripts, key = { it.id }) { script ->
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
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                        if (script.customCode.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = EmeraldGrant.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = "Custom JS",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EmeraldGrant,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (script.uiButtons.isNotEmpty()) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFF0EA5E9).copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = "${script.uiButtons.size} UI Button",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF0284C7),
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (script.triggerCondition.hasCustomFilter()) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = BurnishedGold.copy(alpha = 0.18f)
                                            ) {
                                                Text(
                                                    text = "Auto Rule",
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

                            // Custom Code Preview snippet
                            if (script.customCode.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF0B132B),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = script.customCode.lines().take(3).joinToString("\n"),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            lineHeight = 15.sp
                                        ),
                                        color = CyanHighlight,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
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

                            Text(
                                text = buildString {
                                    append("Runs: ${script.runCount}")
                                    if (script.triggerCondition.targetScreen != ScriptUiTarget.ALL_SCREENS) {
                                        append(" • Screen: ${script.triggerCondition.targetScreen.label}")
                                    }
                                    if (script.trigger == ScriptTriggerEvent.ON_INTERVAL_TIMER && script.triggerCondition.intervalSeconds > 0) {
                                        append(" • Every ${script.triggerCondition.intervalSeconds}s")
                                    }
                                    script.lastRunAtMillis?.let {
                                        append(" • Last: ${timeFmt.format(Date(it))}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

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
                                    Text("Run Now", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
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
                                            onNotify("Copied script JSON to clipboard.")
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
            }

            1 -> {
                // SCREEN INSPECTOR & ACTIVE INJECTED UI BUTTONS TAB
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ecColors.cardBorder),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Active Script UI Buttons (${allConfiguredButtons.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Buttons injected into app screens by your enabled scripts or runtime JS (`ui.addButton`).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (runtimeUiButtons.isNotEmpty()) {
                                    TextButton(onClick = onClearDynamicButtons) {
                                        Text("Clear Dynamic", color = ErrorRed, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            if (allConfiguredButtons.isEmpty()) {
                                Text(
                                    text = "No active UI buttons yet. Edit any script to attach custom UI buttons to screens, or call ui.addButton(...) from JavaScript.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    allConfiguredButtons.forEach { btn ->
                                        val accent = parseSafeAccentColor(btn.accentHex, RoyalBlue)
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = accent.copy(alpha = 0.1f),
                                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = scriptIconForTag(btn.iconTag),
                                                        contentDescription = null,
                                                        tint = accent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Column {
                                                        Text(
                                                            text = btn.label,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            text = "${btn.targetScreen.label} • ${btn.slot.label}${if (btn.isRuntimeDynamic) " • Dynamic" else ""}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = { onRunUiButton(btn) },
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Test Button", tint = accent, modifier = Modifier.size(18.dp))
                                                    }
                                                    if (btn.isRuntimeDynamic) {
                                                        IconButton(
                                                            onClick = { onRemoveDynamicButton(btn.id) },
                                                            modifier = Modifier.size(34.dp)
                                                        ) {
                                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove Button", tint = ErrorRed, modifier = Modifier.size(18.dp))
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
                }

                if (liveScreenSnapshot != null) {
                    item {
                        LiveScreenInspectorPanel(
                            snapshot = liveScreenSnapshot,
                            onCopyText = { label, value ->
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText(label, value))
                                onNotify("Copied $label to clipboard.")
                            }
                        )
                    }
                }
            }

            else -> {
                // EXECUTION LOGS & CONSOLE TAB
                if (logs.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = onClearLogs) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear Logs", color = ErrorRed)
                            }
                        }
                    }
                }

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
                                    text = "Tap 'Run Now', click an injected UI button, or trigger a custom rule to view JS console output and execution logs.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(logs, key = { it.id }) { log ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, ecColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (log.success) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (log.success) SuccessGreen else ErrorRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                    if (log.consoleOutput.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF0B132B),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = log.consoleOutput,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                                color = CyanHighlight,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = timeFmt.format(Date(log.timestampMillis)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingScript != null) {
        ScriptEditorDialog(
            initial = editingScript,
            lastConsoleOutput = lastConsoleOutput,
            isRunningTest = isRunningCustomScript,
            onTestRunJs = onTestRunCustomJs,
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

    if (showImportJsonDialog) {
        AlertDialog(
            onDismissRequest = { showImportJsonDialog = false },
            title = { Text("Import App Script JSON", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Paste an eCourts AI extension script JSON object below to install it.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = importJsonText,
                        onValueChange = { importJsonText = it },
                        placeholder = { Text("{\"name\": \"...\", \"trigger\": \"MANUAL_QUICK_BUTTON\", \"customCode\": \"...\"}") },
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
                        onImportScriptJson(importJsonText)
                        showImportJsonDialog = false
                    },
                    enabled = importJsonText.isNotBlank()
                ) {
                    Text("Install Script")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportJsonDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ScriptEditorDialog(
    initial: AppExtensionScript?,
    lastConsoleOutput: String,
    isRunningTest: Boolean,
    onTestRunJs: (code: String, name: String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (AppExtensionScript) -> Unit
) {
    // 0 = Triggers & Rules, 1 = Custom JS Code, 2 = UI Buttons & Steps, 3 = Raw JSON
    var modeTab by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var trigger by remember { mutableStateOf(initial?.trigger ?: ScriptTriggerEvent.MANUAL_QUICK_BUTTON) }
    var targetScreen by remember { mutableStateOf(initial?.triggerCondition?.targetScreen ?: ScriptUiTarget.ALL_SCREENS) }
    var textContains by remember { mutableStateOf(initial?.triggerCondition?.textContains.orEmpty()) }
    var regexPattern by remember { mutableStateOf(initial?.triggerCondition?.regexPattern.orEmpty()) }
    var fieldPath by remember { mutableStateOf(initial?.triggerCondition?.fieldPath.orEmpty()) }
    var fieldEquals by remember { mutableStateOf(initial?.triggerCondition?.fieldEquals.orEmpty()) }
    var intervalSecondsText by remember {
        mutableStateOf(initial?.triggerCondition?.intervalSeconds?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var cooldownSecondsText by remember {
        mutableStateOf((initial?.triggerCondition?.cooldownSeconds ?: 5).toString())
    }
    var customCode by remember { mutableStateOf(initial?.customCode.orEmpty()) }

    val uiButtons = remember {
        mutableStateListOf<ScriptUiButtonConfig>().apply {
            if (initial != null) addAll(initial.uiButtons)
        }
    }
    val steps = remember {
        mutableStateListOf<ScriptActionStep>().apply {
            if (initial != null) addAll(initial.actions)
        }
    }

    fun buildCurrentScript(): AppExtensionScript {
        val resolvedId = initial?.id ?: UUID.randomUUID().toString()
        val cond = ScriptTriggerCondition(
            targetScreen = targetScreen,
            textContains = textContains.trim(),
            regexPattern = regexPattern.trim(),
            fieldPath = fieldPath.trim(),
            fieldEquals = fieldEquals.trim(),
            intervalSeconds = intervalSecondsText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            cooldownSeconds = cooldownSecondsText.toIntOrNull()?.coerceIn(0, 3600) ?: 5
        )
        return AppExtensionScript(
            id = resolvedId,
            name = name.trim().ifBlank { "Custom App Script" },
            description = description.trim().ifBlank { "Custom automation extension." },
            trigger = trigger,
            triggerCondition = cond,
            customCode = customCode,
            uiButtons = uiButtons.map { it.copy(scriptId = resolvedId) },
            actions = steps.toList(),
            scriptStorageJson = initial?.scriptStorageJson ?: "{}",
            enabled = initial?.enabled ?: true,
            isBuiltIn = initial?.isBuiltIn ?: false,
            iconTag = initial?.iconTag ?: if (customCode.isNotBlank()) "code" else "bolt",
            runCount = initial?.runCount ?: 0,
            lastRunAtMillis = initial?.lastRunAtMillis
        )
    }

    var rawJson by remember { mutableStateOf(buildCurrentScript().toJsonObject().toString(2)) }
    var jsonError by remember { mutableStateOf<String?>(null) }

    fun syncFromRawJsonIfNeeded(): Boolean {
        if (modeTab != 3) return true
        return parseAppExtensionScriptJson(rawJson).fold(
            onSuccess = { parsed ->
                name = parsed.name
                description = parsed.description
                trigger = parsed.trigger
                targetScreen = parsed.triggerCondition.targetScreen
                textContains = parsed.triggerCondition.textContains
                regexPattern = parsed.triggerCondition.regexPattern
                fieldPath = parsed.triggerCondition.fieldPath
                fieldEquals = parsed.triggerCondition.fieldEquals
                intervalSecondsText = parsed.triggerCondition.intervalSeconds.takeIf { it > 0 }?.toString().orEmpty()
                cooldownSecondsText = parsed.triggerCondition.cooldownSeconds.toString()
                customCode = parsed.customCode
                uiButtons.clear()
                uiButtons.addAll(parsed.uiButtons)
                steps.clear()
                steps.addAll(parsed.actions)
                jsonError = null
                true
            },
            onFailure = { err ->
                jsonError = err.localizedMessage ?: "Invalid JSON"
                false
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .padding(vertical = 14.dp)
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

                // 4-Tab Editor Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MemoryFilterChip(
                        label = "Triggers & Rules",
                        selected = modeTab == 0,
                        onClick = { if (syncFromRawJsonIfNeeded()) modeTab = 0 }
                    )
                    MemoryFilterChip(
                        label = "JS Code",
                        selected = modeTab == 1,
                        onClick = { if (syncFromRawJsonIfNeeded()) modeTab = 1 }
                    )
                    MemoryFilterChip(
                        label = "UI Buttons & Steps",
                        selected = modeTab == 2,
                        onClick = { if (syncFromRawJsonIfNeeded()) modeTab = 2 }
                    )
                    MemoryFilterChip(
                        label = "Raw JSON",
                        selected = modeTab == 3,
                        onClick = {
                            rawJson = buildCurrentScript().toJsonObject().toString(2)
                            jsonError = null
                            modeTab = 3
                        }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (modeTab) {
                        0 -> {
                            // TRIGGERS & CUSTOM CONDITIONS TAB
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
                                label = { Text("Description") },
                                maxLines = 2,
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

                            HorizontalDivider()
                            Text(
                                text = "Custom Automatic Trigger Rules (Optional)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = RoyalBlue
                            )
                            Text(
                                text = "Restrict when this script fires automatically based on the active screen, visible text, regex match, or field selector.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Text(
                                text = "Target Screen",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ScriptUiTarget.entries.forEach { scr ->
                                    MemoryFilterChip(
                                        label = scr.label,
                                        selected = targetScreen == scr,
                                        onClick = { targetScreen = scr }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = textContains,
                                onValueChange = { textContains = it },
                                label = { Text("Screen Text Contains (e.g. Bail, Urgent, Stay)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = regexPattern,
                                onValueChange = { regexPattern = it },
                                label = { Text("Screen Regex Pattern (e.g. [A-Z]{4}[0-9]{12})") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = fieldPath,
                                    onValueChange = { fieldPath = it },
                                    label = { Text("Field Selector") },
                                    placeholder = { Text("activeCase.stage") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = fieldEquals,
                                    onValueChange = { fieldEquals = it },
                                    label = { Text("Matches Value") },
                                    placeholder = { Text("Arguments") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (trigger == ScriptTriggerEvent.ON_INTERVAL_TIMER) {
                                    OutlinedTextField(
                                        value = intervalSecondsText,
                                        onValueChange = { intervalSecondsText = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Interval (sec, min 15)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = cooldownSecondsText,
                                    onValueChange = { cooldownSecondsText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Cooldown (sec)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        1 -> {
                            // CUSTOM JAVASCRIPT CODE TAB
                            Text(
                                text = "Sandboxed JavaScript Editor",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = RoyalBlue
                            )
                            Text(
                                text = "Tap a snippet below to insert Screen Reader, UI Button, Clipboard, AI, or Storage APIs.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val snippets = listOf(
                                "Select CNRs" to "const cnrs = screen.select(\"regex:[A-Z]{4}[0-9]{12}\");\nconsole.log(\"CNRs:\", cnrs);\n",
                                "Read Screen" to "const text = screen.getText();\nui.showResult(\"Screen Text\", text);\n",
                                "Add Button" to "ui.addButton({ id: \"my_btn\", label: \"Quick Copy\", icon: \"copy\", screen: \"ALL_SCREENS\", slot: \"TOP_RIBBON\", color: \"#0EA5E9\", code: \"clipboard.copy(screen.getText()); ui.toast('Copied screen!');\" });\n",
                                "Copy Data" to "const cases = screen.select(\"causeList.entries[*].caseNumber\");\nclipboard.copy((cases || []).join(\"\\n\"));\nui.toast(\"Copied \" + (cases ? cases.length : 0) + \" cases\");\n",
                                "Ask AI" to "app.askAi(\"Summarize this active screen:\\n\" + screen.getText());\n",
                                "Storage" to "const count = (storage.get(\"runs\", 0) || 0) + 1;\nstorage.set(\"runs\", count);\nconsole.log(\"Run #\" + count);\n"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                snippets.forEach { (label, snippet) ->
                                    MemoryFilterChip(
                                        label = "+ $label",
                                        selected = false,
                                        onClick = {
                                            customCode = if (customCode.isBlank()) snippet else "$customCode\n$snippet"
                                        }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = customCode,
                                onValueChange = { customCode = it },
                                placeholder = {
                                    Text("// Write JavaScript here\nconst state = screen.getState();\nconsole.log(state.activeScreen);")
                                },
                                minLines = 9,
                                maxLines = 16,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 18.sp
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onTestRunJs(customCode, name.ifBlank { "Test Script" }) },
                                    enabled = customCode.isNotBlank() && !isRunningTest,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldGrant,
                                        contentColor = PureWhite
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    if (isRunningTest) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(15.dp),
                                            strokeWidth = 2.dp,
                                            color = PureWhite
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Running…", fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Test Run JS", fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (customCode.isNotBlank()) {
                                    TextButton(onClick = { customCode = "" }) {
                                        Text("Clear Code", color = ErrorRed)
                                    }
                                }
                            }

                            if (lastConsoleOutput.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF0B132B),
                                    border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = lastConsoleOutput,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            lineHeight = 16.sp
                                        ),
                                        color = CyanHighlight,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        2 -> {
                            // UI BUTTONS & VISUAL ACTION STEPS TAB
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Custom UI Buttons (${uiButtons.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalBlue
                                )
                                TextButton(
                                    onClick = {
                                        uiButtons.add(
                                            ScriptUiButtonConfig(
                                                label = name.ifBlank { "My Button" }.take(20),
                                                iconTag = "bolt",
                                                targetScreen = ScriptUiTarget.ALL_SCREENS,
                                                slot = ScriptUiButtonSlot.TOP_RIBBON,
                                                accentHex = "#1D4ED8"
                                            )
                                        )
                                    }
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Add Button")
                                }
                            }

                            if (uiButtons.isEmpty()) {
                                Text(
                                    text = "No UI buttons attached yet. Add a button to inject a 1-tap action right onto Case Status, Cause List, My Cases, Case History, or AI screens.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                uiButtons.forEachIndexed { bIdx, btn ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = LocalECourtsColors.current.iceSurface.copy(alpha = 0.65f),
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
                                                    text = "UI Button ${bIdx + 1}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = RoyalBlue
                                                )
                                                IconButton(
                                                    onClick = { uiButtons.removeAt(bIdx) },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove button", tint = ErrorRed, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            OutlinedTextField(
                                                value = btn.label,
                                                onValueChange = { uiButtons[bIdx] = btn.copy(label = it.take(28)) },
                                                label = { Text("Button Label") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                ScriptUiTarget.entries.forEach { scr ->
                                                    MemoryFilterChip(
                                                        label = scr.label,
                                                        selected = btn.targetScreen == scr,
                                                        onClick = { uiButtons[bIdx] = btn.copy(targetScreen = scr) }
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                ScriptUiButtonSlot.entries.forEach { sl ->
                                                    MemoryFilterChip(
                                                        label = sl.label,
                                                        selected = btn.slot == sl,
                                                        onClick = { uiButtons[bIdx] = btn.copy(slot = sl) }
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf("bolt", "copy", "search", "code", "radar", "eye", "alarm", "star").forEach { ic ->
                                                    MemoryFilterChip(
                                                        label = ic,
                                                        selected = btn.iconTag == ic,
                                                        onClick = { uiButtons[bIdx] = btn.copy(iconTag = ic) }
                                                    )
                                                }
                                            }
                                            OutlinedTextField(
                                                value = btn.onClickCode,
                                                onValueChange = { uiButtons[bIdx] = btn.copy(onClickCode = it) },
                                                label = { Text("Optional On-Tap JS (blank = runs parent script)") },
                                                minLines = 1,
                                                maxLines = 4,
                                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Visual Action Steps (${steps.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = {
                                        steps.add(ScriptActionStep(type = ScriptActionType.EXTRACT_SCREEN_INFO, param1 = "regex:[A-Z]{4}[0-9]{12}", param2 = "SHOW"))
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
                                                color = RoyalBlue
                                            )
                                            IconButton(
                                                onClick = { steps.removeAt(idx) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove step", tint = ErrorRed, modifier = Modifier.size(16.dp))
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
                        }

                        else -> {
                            // RAW JSON TAB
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
                            if (modeTab == 3) {
                                parseAppExtensionScriptJson(rawJson).onSuccess { parsed ->
                                    onSave(parsed.copy(id = initial?.id ?: parsed.id))
                                }.onFailure { err ->
                                    jsonError = err.localizedMessage ?: "Invalid JSON"
                                }
                            } else {
                                onSave(buildCurrentScript())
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
