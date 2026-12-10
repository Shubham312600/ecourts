package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppCustomizationConfig
import com.example.data.CourtTier
import com.example.data.DrawerDestination
import com.example.data.SavedCase
import com.example.data.VehiclePortalKind
import com.example.shortcuts.AppShortcut
import com.example.shortcuts.ShortcutActionKind
import com.example.shortcuts.ShortcutCategory
import com.example.shortcuts.ShortcutEngine
import com.example.shortcuts.ShortcutIconKey
import com.example.shortcuts.ShortcutWorkspaceScope
import com.example.shortcuts.generateShortcutId
import com.example.ui.components.HandDrawnSignPreview
import com.example.ui.components.ShortcutGestureRecorderDialog
import com.example.ui.components.shortcutAccentFor
import com.example.ui.components.shortcutIconFor
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen

@Composable
fun ShortcutManagerScreen(
    shortcuts: List<AppShortcut>,
    savedCases: List<SavedCase>,
    appConfig: AppCustomizationConfig,
    currentCourtTier: CourtTier,
    currentState: String,
    currentDistrict: String,
    currentComplex: String,
    currentCourtHall: String,
    isSyncingCloud: Boolean,
    cloudSyncedAtMillis: Long,
    onExecuteShortcut: (AppShortcut) -> Unit,
    onSaveShortcut: (AppShortcut) -> Unit,
    onSaveCurrentCourtShortcut: (customTitle: String?, pinToHome: Boolean) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onToggleSpeedDialPin: (String, Boolean) -> Unit,
    onMoveOrder: (String, Int) -> Unit,
    onDeleteShortcut: (String) -> Unit,
    onPinToHomeScreen: (AppShortcut) -> Unit,
    onSyncCloudNow: () -> Unit,
    onResetDefaults: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onToggleFloatingBubble: (Boolean) -> Unit,
    onAssignGestureSign: (String, String?) -> Unit = { _, _ -> }
) {
    val ecColors = LocalECourtsColors.current
    var selectedCategory by remember { mutableStateOf<ShortcutCategory?>(null) }
    var editingShortcut by remember { mutableStateOf<AppShortcut?>(null) }
    var gestureTargetShortcut by remember { mutableStateOf<AppShortcut?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val orderedShortcuts = remember(shortcuts) { ShortcutEngine.normalizeSortOrder(shortcuts) }
    val topLauncherIds = remember(orderedShortcuts) {
        ShortcutEngine.topLauncherShortcuts(orderedShortcuts, 4).map { it.id }.toSet()
    }
    val filtered = remember(orderedShortcuts, selectedCategory) {
        if (selectedCategory == null) orderedShortcuts else orderedShortcuts.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Overview Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.4f)),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(DeepJudicialNavy, PremiumNavy, RoyalBlue)
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Smart Shortcuts Hub",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            )
                            Text(
                                text = "${orderedShortcuts.count { it.isEnabled }} active · ${orderedShortcuts.count { it.hasGestureSign }} hand-drawn signs · Top 4 on App Icon",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PureWhite.copy(alpha = 0.14f),
                            modifier = Modifier.clickable { onSyncCloudNow() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isSyncingCloud) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = CyanHighlight
                                    )
                                } else {
                                    Icon(
                                        imageVector = when {
                                            !appConfig.shortcutCloudSyncEnabled -> Icons.Filled.CloudOff
                                            cloudSyncedAtMillis > 0L -> Icons.Filled.CloudDone
                                            else -> Icons.Filled.CloudSync
                                        },
                                        contentDescription = "Cloud Sync",
                                        tint = if (appConfig.shortcutCloudSyncEnabled) CyanHighlight else GoldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = if (appConfig.shortcutCloudSyncEnabled) "Sync Cloud" else "Local Only",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PureWhite
                                )
                            }
                        }
                    }

                    // Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showCreateDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldAccent,
                                contentColor = DeepJudicialNavy
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New Shortcut", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onOpenCommandPalette,
                            border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Command Palette", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                        }
                    }

                    // Right-Side Shortcuts Drawer Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Right-Side Shortcuts Drawer",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite
                            )
                        }
                        Switch(
                            checked = appConfig.floatingShortcutBubbleEnabled,
                            onCheckedChange = onToggleFloatingBubble
                        )
                    }
                }
            }
        }

        // 1-Tap Save Current Court / Judge Preset Banner
        if (currentState.isNotBlank() || currentDistrict.isNotBlank() || currentCourtHall.isNotBlank()) {
            item {
                val activeCourtSummary = listOf(currentCourtHall, currentComplex, currentDistrict, currentState)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ecColors.cardSurface,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = GoldAccent.copy(alpha = 0.18f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Gavel, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Save Active Court & Judge as 1-Tap Preset",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${currentCourtTier.shortLabel} · $activeCourtSummary",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = { onSaveCurrentCourtShortcut(null, false) }) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Category Filter Row + Reset
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryFilterChip(
                    label = "All (${orderedShortcuts.size})",
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null }
                )
                ShortcutCategory.entries.forEach { cat ->
                    val count = orderedShortcuts.count { it.category == cat }
                    CategoryFilterChip(
                        label = "${cat.label} ($count)",
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
                TextButton(onClick = { showResetConfirm = true }) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset")
                }
            }
        }

        // Shortcut Cards
        itemsIndexed(filtered, key = { _, sc -> sc.id }) { _, shortcut ->
            val globalIdx = orderedShortcuts.indexOfFirst { it.id == shortcut.id }
            val isLauncherTop4 = shortcut.id in topLauncherIds && appConfig.launcherShortcutsSyncEnabled
            val accent = shortcutAccentFor(shortcut)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ecColors.cardSurface,
                border = BorderStroke(
                    1.dp,
                    if (shortcut.isEnabled) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accent.copy(alpha = if (shortcut.isEnabled) 0.18f else 0.08f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = shortcutIconFor(shortcut.iconKey),
                                    contentDescription = null,
                                    tint = if (shortcut.isEnabled) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = shortcut.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (shortcut.isEnabled) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isLauncherTop4) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = SuccessGreen.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "Launcher",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SuccessGreen,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            if (shortcut.subtitle.isNotBlank()) {
                                Text(
                                    text = shortcut.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${shortcut.workspaceScope.label} · ${shortcut.category.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }

                        if (shortcut.hasGestureSign) {
                            HandDrawnSignPreview(
                                gestureSignature = shortcut.gestureSignature,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable { gestureTargetShortcut = shortcut }
                            )
                        }

                        Switch(
                            checked = shortcut.isEnabled,
                            onCheckedChange = { onToggleEnabled(shortcut.id, it) }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    // Bottom Action Strip: Run, Draw Sign, Right Drawer Pin, Home Pin, Up/Down, Edit, Delete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(onClick = { onExecuteShortcut(shortcut) }, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Run Shortcut", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
                            }
                            IconButton(
                                onClick = { gestureTargetShortcut = shortcut },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Draw,
                                    contentDescription = if (shortcut.hasGestureSign) "Edit Hand-Drawn Sign" else "Assign Hand-Drawn Sign",
                                    tint = if (shortcut.hasGestureSign) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { onToggleSpeedDialPin(shortcut.id, !shortcut.isPinnedToSpeedDial) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = if (shortcut.isPinnedToSpeedDial) Icons.Filled.Star else Icons.Filled.StarOutline,
                                    contentDescription = "Pin in Right Drawer",
                                    tint = if (shortcut.isPinnedToSpeedDial) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onPinToHomeScreen(shortcut) }, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.AddToHomeScreen,
                                    contentDescription = "Pin to Home Screen",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = { onMoveOrder(shortcut.id, -1) },
                                enabled = globalIdx > 0,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(19.dp))
                            }
                            IconButton(
                                onClick = { onMoveOrder(shortcut.id, 1) },
                                enabled = globalIdx in 0 until orderedShortcuts.lastIndex,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = { editingShortcut = shortcut }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit", modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = { onDeleteShortcut(shortcut.id) }, modifier = Modifier.size(38.dp)) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(76.dp)) }
    }

    if (showCreateDialog) {
        ShortcutEditorDialog(
            initial = null,
            savedCases = savedCases,
            defaultCourtTier = currentCourtTier,
            defaultState = currentState,
            defaultDistrict = currentDistrict,
            defaultComplex = currentComplex,
            defaultCourtHall = currentCourtHall,
            onDismiss = { showCreateDialog = false },
            onSave = { sc, pinToHome ->
                onSaveShortcut(sc)
                if (pinToHome) onPinToHomeScreen(sc)
                showCreateDialog = false
            }
        )
    }

    editingShortcut?.let { existing ->
        ShortcutEditorDialog(
            initial = existing,
            savedCases = savedCases,
            defaultCourtTier = currentCourtTier,
            defaultState = currentState,
            defaultDistrict = currentDistrict,
            defaultComplex = currentComplex,
            defaultCourtHall = currentCourtHall,
            onDismiss = { editingShortcut = null },
            onSave = { sc, pinToHome ->
                onSaveShortcut(sc)
                if (pinToHome) onPinToHomeScreen(sc)
                editingShortcut = null
            }
        )
    }

    gestureTargetShortcut?.let { target ->
        ShortcutGestureRecorderDialog(
            shortcut = target,
            allShortcuts = orderedShortcuts,
            onDismiss = { gestureTargetShortcut = null },
            onSaveSignature = { sig ->
                onAssignGestureSign(target.id, sig)
                gestureTargetShortcut = null
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Restore Default Shortcuts?") },
            text = { Text("This restores the built-in eCourts AI & eVehicle shortcuts and resets their order.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onResetDefaults()
                }) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) DeepJudicialNavy else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (selected) CyanHighlight else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun ShortcutEditorDialog(
    initial: AppShortcut?,
    savedCases: List<SavedCase>,
    defaultCourtTier: CourtTier,
    defaultState: String,
    defaultDistrict: String,
    defaultComplex: String,
    defaultCourtHall: String,
    onDismiss: () -> Unit,
    onSave: (AppShortcut, pinToHomeScreen: Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var subtitle by remember { mutableStateOf(initial?.subtitle ?: "") }
    var actionKind by remember { mutableStateOf(initial?.actionKind ?: ShortcutActionKind.CAUSE_LIST_PRESET) }
    var workspaceScope by remember { mutableStateOf(initial?.workspaceScope ?: ShortcutWorkspaceScope.ECOURTS) }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: ShortcutIconKey.GAVEL) }
    var courtTier by remember { mutableStateOf(initial?.resolvedCourtTier ?: defaultCourtTier) }
    var stateName by remember { mutableStateOf(initial?.stateName ?: defaultState) }
    var districtName by remember { mutableStateOf(initial?.districtName ?: defaultDistrict) }
    var complexName by remember { mutableStateOf(initial?.complexName ?: defaultComplex) }
    var courtHallName by remember { mutableStateOf(initial?.courtHallName ?: defaultCourtHall) }
    var aiPrompt by remember { mutableStateOf(initial?.aiPrompt ?: "") }
    var autoStartVoice by remember { mutableStateOf(initial?.autoStartVoice ?: false) }
    var caseCnr by remember { mutableStateOf(initial?.caseCnr ?: "") }
    var selectedCaseId by remember { mutableStateOf(initial?.caseId ?: savedCases.firstOrNull()?.id.orEmpty()) }
    var drawerToolName by remember { mutableStateOf(initial?.drawerToolName ?: DrawerDestination.LEGAL_DRAFTING.name) }
    var vehiclePortalName by remember { mutableStateOf(initial?.vehiclePortalName ?: VehiclePortalKind.VAHAN_RC.name) }
    var vehiclePlate by remember { mutableStateOf(initial?.vehiclePlate ?: "") }
    var pinToHome by remember { mutableStateOf(false) }

    val selectableActions = listOf(
        ShortcutActionKind.CAUSE_LIST_PRESET,
        ShortcutActionKind.AI_PROMPT,
        ShortcutActionKind.AI_VOICE_QUERY,
        ShortcutActionKind.PINNED_CASE,
        ShortcutActionKind.INSTANT_CNR_LOOKUP,
        ShortcutActionKind.TODAY_HEARING_DOCKET,
        ShortcutActionKind.LEGAL_TOOL,
        ShortcutActionKind.VEHICLE_QUICK_CHECK,
        ShortcutActionKind.SWITCH_WORKSPACE
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Create Custom Shortcut" else "Edit Shortcut",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Shortcut Name*") },
                    placeholder = { Text("e.g., Justice Sharma Cause List") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtitle (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Action Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectableActions.forEach { kind ->
                        CategoryFilterChip(
                            label = kind.label,
                            selected = actionKind == kind,
                            onClick = {
                                actionKind = kind
                                when (kind) {
                                    ShortcutActionKind.CAUSE_LIST_PRESET -> {
                                        iconKey = ShortcutIconKey.GAVEL
                                        workspaceScope = ShortcutWorkspaceScope.ECOURTS
                                    }
                                    ShortcutActionKind.AI_PROMPT -> {
                                        iconKey = ShortcutIconKey.SPARKLES
                                    }
                                    ShortcutActionKind.AI_VOICE_QUERY -> {
                                        iconKey = ShortcutIconKey.MIC
                                        autoStartVoice = true
                                    }
                                    ShortcutActionKind.PINNED_CASE -> {
                                        iconKey = ShortcutIconKey.BOOKMARK
                                        workspaceScope = ShortcutWorkspaceScope.ECOURTS
                                    }
                                    ShortcutActionKind.INSTANT_CNR_LOOKUP -> {
                                        iconKey = ShortcutIconKey.SEARCH
                                        workspaceScope = ShortcutWorkspaceScope.ECOURTS
                                    }
                                    ShortcutActionKind.TODAY_HEARING_DOCKET -> {
                                        iconKey = ShortcutIconKey.BRIEFCASE
                                        workspaceScope = ShortcutWorkspaceScope.ECOURTS
                                    }
                                    ShortcutActionKind.LEGAL_TOOL -> {
                                        iconKey = ShortcutIconKey.DESCRIPTION
                                        workspaceScope = ShortcutWorkspaceScope.ECOURTS
                                    }
                                    ShortcutActionKind.VEHICLE_QUICK_CHECK -> {
                                        iconKey = ShortcutIconKey.DIRECTIONS_CAR
                                        workspaceScope = ShortcutWorkspaceScope.EVEHICLE
                                    }
                                    ShortcutActionKind.SWITCH_WORKSPACE -> {
                                        iconKey = ShortcutIconKey.SWAP
                                        workspaceScope = ShortcutWorkspaceScope.BOTH
                                    }
                                    else -> Unit
                                }
                            }
                        )
                    }
                }

                // Dynamic fields based on Action Kind
                when (actionKind) {
                    ShortcutActionKind.CAUSE_LIST_PRESET -> {
                        Text("Court Tier", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CourtTier.SYNC_PRIORITY_ORDER.forEach { tier ->
                                CategoryFilterChip(
                                    label = tier.shortLabel,
                                    selected = courtTier == tier,
                                    onClick = { courtTier = tier }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = stateName,
                            onValueChange = { stateName = it },
                            label = { Text("State / High Court") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = districtName,
                            onValueChange = { districtName = it },
                            label = { Text("District / Bench") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = complexName,
                            onValueChange = { complexName = it },
                            label = { Text("Court Complex") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = courtHallName,
                            onValueChange = { courtHallName = it },
                            label = { Text("Court / Judge Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    ShortcutActionKind.AI_PROMPT -> {
                        OutlinedTextField(
                            value = aiPrompt,
                            onValueChange = { aiPrompt = it },
                            label = { Text("Saved AI Prompt") },
                            placeholder = { Text("e.g., Draft Section 138 NI Act legal notice") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CategoryFilterChip(
                                label = "eCourts AI",
                                selected = workspaceScope != ShortcutWorkspaceScope.EVEHICLE,
                                onClick = { workspaceScope = ShortcutWorkspaceScope.ECOURTS }
                            )
                            CategoryFilterChip(
                                label = "eVehicle AI",
                                selected = workspaceScope == ShortcutWorkspaceScope.EVEHICLE,
                                onClick = { workspaceScope = ShortcutWorkspaceScope.EVEHICLE }
                            )
                        }
                    }

                    ShortcutActionKind.INSTANT_CNR_LOOKUP -> {
                        OutlinedTextField(
                            value = caseCnr,
                            onValueChange = { caseCnr = it.uppercase() },
                            label = { Text("Optional Prefill CNR (16 chars)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    ShortcutActionKind.PINNED_CASE -> {
                        if (savedCases.isEmpty()) {
                            Text(
                                text = "No saved cases yet. Add a case in My Cases or enter a CNR below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text("Select Saved Case", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                savedCases.take(20).forEach { c ->
                                    CategoryFilterChip(
                                        label = c.caseNumber.ifBlank { c.title.take(18) },
                                        selected = selectedCaseId == c.id,
                                        onClick = {
                                            selectedCaseId = c.id
                                            caseCnr = c.cnrNumber.orEmpty()
                                            if (title.isBlank()) title = c.title.take(44)
                                            if (subtitle.isBlank()) subtitle = c.caseNumber
                                        }
                                    )
                                }
                            }
                        }
                    }

                    ShortcutActionKind.LEGAL_TOOL -> {
                        val tools = listOf(
                            DrawerDestination.LEGAL_DRAFTING,
                            DrawerDestination.LAW_CONVERTER,
                            DrawerDestination.LIMITATION_CALCULATOR,
                            DrawerDestination.COURT_COMPLEX_LOCATOR
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            tools.forEach { d ->
                                CategoryFilterChip(
                                    label = d.title,
                                    selected = drawerToolName == d.name,
                                    onClick = { drawerToolName = d.name }
                                )
                            }
                        }
                    }

                    ShortcutActionKind.VEHICLE_QUICK_CHECK -> {
                        val portals = listOf(
                            VehiclePortalKind.VAHAN_RC to "RC Check",
                            VehiclePortalKind.ECHALLAN to "Challan Check",
                            VehiclePortalKind.PUCC to "PUCC",
                            VehiclePortalKind.VIRTUAL_COURT to "Virtual Court",
                            VehiclePortalKind.SARATHI_DL to "Driving Licence"
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            portals.forEach { (kind, lbl) ->
                                CategoryFilterChip(
                                    label = lbl,
                                    selected = vehiclePortalName == kind.name,
                                    onClick = { vehiclePortalName = kind.name }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = vehiclePlate,
                            onValueChange = { vehiclePlate = it.uppercase() },
                            label = { Text("Optional Vehicle Plate (e.g. HR30AB1234)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    else -> Unit
                }

                // Pin to Home Screen Option
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.PushPin, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(16.dp))
                        Text("Also pin to Android Home Screen", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = pinToHome, onCheckedChange = { pinToHome = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val category = when (actionKind) {
                        ShortcutActionKind.CAUSE_LIST_PRESET -> ShortcutCategory.COURT_PRESET
                        ShortcutActionKind.PINNED_CASE -> ShortcutCategory.PINNED_CASE
                        ShortcutActionKind.AI_PROMPT, ShortcutActionKind.AI_VOICE_QUERY -> ShortcutCategory.AI_PROMPT
                        ShortcutActionKind.VEHICLE_QUICK_CHECK -> ShortcutCategory.EVEHICLE
                        else -> ShortcutCategory.QUICK_ACTION
                    }
                    val finalTitle = title.trim().ifBlank { actionKind.label }
                    val built = (initial ?: AppShortcut(id = generateShortcutId("custom"), title = finalTitle)).copy(
                        title = finalTitle,
                        subtitle = subtitle.trim().ifBlank {
                            when (actionKind) {
                                ShortcutActionKind.CAUSE_LIST_PRESET ->
                                    listOf(courtTier.shortLabel, courtHallName, complexName, districtName)
                                        .filter { it.isNotBlank() }.joinToString(" · ")
                                ShortcutActionKind.AI_PROMPT -> aiPrompt.take(120)
                                else -> actionKind.label
                            }
                        },
                        category = category,
                        actionKind = actionKind,
                        workspaceScope = workspaceScope,
                        iconKey = iconKey,
                        courtTier = if (actionKind == ShortcutActionKind.CAUSE_LIST_PRESET) courtTier.name else null,
                        stateName = if (actionKind == ShortcutActionKind.CAUSE_LIST_PRESET) stateName.takeIf { it.isNotBlank() } else null,
                        districtName = if (actionKind == ShortcutActionKind.CAUSE_LIST_PRESET) districtName.takeIf { it.isNotBlank() } else null,
                        complexName = if (actionKind == ShortcutActionKind.CAUSE_LIST_PRESET) complexName.takeIf { it.isNotBlank() } else null,
                        courtHallName = if (actionKind == ShortcutActionKind.CAUSE_LIST_PRESET) courtHallName.takeIf { it.isNotBlank() } else null,
                        caseId = if (actionKind == ShortcutActionKind.PINNED_CASE) selectedCaseId.takeIf { it.isNotBlank() } else null,
                        caseCnr = if (actionKind in setOf(ShortcutActionKind.PINNED_CASE, ShortcutActionKind.INSTANT_CNR_LOOKUP)) caseCnr.takeIf { it.isNotBlank() } else null,
                        aiPrompt = if (actionKind == ShortcutActionKind.AI_PROMPT) aiPrompt.takeIf { it.isNotBlank() } else null,
                        autoStartVoice = actionKind == ShortcutActionKind.AI_VOICE_QUERY || autoStartVoice,
                        drawerToolName = if (actionKind == ShortcutActionKind.LEGAL_TOOL) drawerToolName else null,
                        vehiclePortalName = if (actionKind == ShortcutActionKind.VEHICLE_QUICK_CHECK) vehiclePortalName else null,
                        vehiclePlate = if (actionKind == ShortcutActionKind.VEHICLE_QUICK_CHECK) vehiclePlate.takeIf { it.isNotBlank() } else null
                    )
                    onSave(built, pinToHome)
                }
            ) {
                Text("Save Shortcut")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
