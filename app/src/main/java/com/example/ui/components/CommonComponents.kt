package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.AppTab
import com.example.data.CaseStatus
import com.example.data.CourtTier
import com.example.data.GroupedCourtItem
import com.example.data.IndianCourtDirectory
import com.example.data.SavedCase
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.JudicialNavy
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.OnJudicialNavy

@Composable
fun ECourtsTopBar(
    courtTier: CourtTier,
    onOpenDrawer: () -> Unit,
    onSelectCourtTier: (CourtTier) -> Unit,
    onAddCaseClick: () -> Unit,
    onSyncClick: () -> Unit,
    onSignOutClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val ecColors = LocalECourtsColors.current

    Surface(
        color = JudicialNavy,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("drawer_menu_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = "Open Navigation Drawer",
                    tint = OnJudicialNavy
                )
            }

            // Segmented DISTRICT COURT | HIGH COURT switcher
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OnJudicialNavy.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, ecColors.cyanAccent.copy(alpha = 0.45f)),
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CourtTier.entries.forEach { tier ->
                        val selected = tier == courtTier
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (selected) ecColors.cyanAccent else Color.Transparent
                                )
                                .clickable { onSelectCourtTier(tier) }
                                .padding(vertical = 9.dp, horizontal = 6.dp)
                                .testTag("tier_${tier.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tier.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) ecColors.onCyanAccent else OnJudicialNavy.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("topbar_more_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More Options",
                        tint = OnJudicialNavy
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Add New Case") },
                        leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onAddCaseClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Sync Cloud Cases") },
                        leadingIcon = { Icon(Icons.Filled.Sync, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onSyncClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Sign Out") },
                        leadingIcon = { Icon(Icons.Filled.Logout, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onSignOutClick()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ECourtsBottomBar(
    activeTab: AppTab,
    savedCasesCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    val ecColors = LocalECourtsColors.current

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        windowInsets = WindowInsets.navigationBars
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val icon = when (tab) {
                AppTab.AI -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                AppTab.CASE_STATUS -> if (selected) Icons.Filled.Balance else Icons.Outlined.Balance
                AppTab.CAUSE_LIST -> if (selected) Icons.Filled.FactCheck else Icons.Outlined.FactCheck
                AppTab.MY_CASES -> if (selected) Icons.Filled.BusinessCenter else Icons.Outlined.BusinessCenter
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                icon = {
                    if (tab == AppTab.MY_CASES && savedCasesCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = ecColors.cyanAccent,
                                    contentColor = ecColors.onCyanAccent
                                ) {
                                    Text(
                                        text = if (savedCasesCount > 99) "99+" else savedCasesCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        ) {
                            Icon(imageVector = icon, contentDescription = tab.label)
                        }
                    } else {
                        Icon(imageVector = icon, contentDescription = tab.label)
                    }
                },
                label = {
                    Text(
                        text = if (tab == AppTab.AI) "AI" else tab.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
fun ECourtsNavigationRail(
    activeTab: AppTab,
    savedCasesCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    val ecColors = LocalECourtsColors.current

    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        AppTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val icon = when (tab) {
                AppTab.AI -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                AppTab.CASE_STATUS -> if (selected) Icons.Filled.Balance else Icons.Outlined.Balance
                AppTab.CAUSE_LIST -> if (selected) Icons.Filled.FactCheck else Icons.Outlined.FactCheck
                AppTab.MY_CASES -> if (selected) Icons.Filled.BusinessCenter else Icons.Outlined.BusinessCenter
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    if (tab == AppTab.MY_CASES && savedCasesCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = ecColors.cyanAccent,
                                    contentColor = ecColors.onCyanAccent
                                ) {
                                    Text(savedCasesCount.toString(), fontWeight = FontWeight.Bold)
                                }
                            }
                        ) {
                            Icon(icon, contentDescription = tab.label)
                        }
                    } else {
                        Icon(icon, contentDescription = tab.label)
                    }
                },
                label = { Text(if (tab == AppTab.AI) "AI" else tab.label) }
            )
        }
    }
}

@Composable
fun ECourtsFieldLabel(
    label: String,
    required: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ecColors = LocalECourtsColors.current
    val annotated = buildAnnotatedString {
        append(label)
        if (required) {
            withStyle(SpanStyle(color = ecColors.requiredAsterisk, fontWeight = FontWeight.Bold)) {
                append("*")
            }
        }
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier
    )
}

@Composable
fun SearchableDropdownField(
    label: String,
    selectedValue: String,
    placeholder: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    alwaysSearchable: Boolean = true,
    showInlineLabel: Boolean = true,
    isLoading: Boolean = false,
    emptyStatusMessage: String? = null,
    onRetryEmpty: (() -> Unit)? = null,
    testTagName: String = "searchable_dropdown"
) {
    var expanded by remember { mutableStateOf(false) }
    var showEmptyDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showInlineLabel) {
            ECourtsFieldLabel(label = label, required = required)
            Spacer(modifier = Modifier.height(6.dp))
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isLoading) {
                    if (options.isNotEmpty()) {
                        searchQuery = ""
                        expanded = true
                    } else {
                        showEmptyDialog = true
                    }
                }
                .testTag(testTagName)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        isLoading -> "Syncing live…"
                        selectedValue.isNotBlank() -> selectedValue
                        else -> placeholder
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (selectedValue.isBlank() || isLoading) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Select $label",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (expanded) {
        val filteredOptions = remember(options, searchQuery) {
            val q = searchQuery.trim()
            if (q.isEmpty()) options
            else options.filter { it.contains(q, ignoreCase = true) }
        }

        AlertDialog(
            onDismissRequest = { expanded = false },
            title = {
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${filteredOptions.size} of ${options.size} available",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (alwaysSearchable || options.size > 4) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${testTagName}_search_input")
                        )
                    }

                    if (filteredOptions.isEmpty()) {
                        Text(
                            text = "No matching entries found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                        ) {
                            items(filteredOptions, key = { it }) { option ->
                                val isSelected = option.equals(selectedValue, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            else Color.Transparent
                                        )
                                        .clickable {
                                            expanded = false
                                            onSelect(option)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = option,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { expanded = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showEmptyDialog) {
        AlertDialog(
            onDismissRequest = { showEmptyDialog = false },
            title = { Text(text = label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = emptyStatusMessage
                        ?: "No live options loaded yet from official eCourts servers. Select the parent field first or tap Retry Live Sync.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                if (onRetryEmpty != null) {
                    TextButton(
                        onClick = {
                            showEmptyDialog = false
                            onRetryEmpty()
                        }
                    ) {
                        Text("Retry Live Sync")
                    }
                } else {
                    TextButton(onClick = { showEmptyDialog = false }) {
                        Text("OK")
                    }
                }
            },
            dismissButton = {
                if (onRetryEmpty != null) {
                    TextButton(onClick = { showEmptyDialog = false }) {
                        Text("Close")
                    }
                }
            }
        )
    }
}

@Composable
fun GroupedCourtDropdownField(
    label: String,
    selectedValue: String,
    placeholder: String,
    items: List<GroupedCourtItem>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    isLoading: Boolean = false,
    emptyStatusMessage: String? = null,
    onRetryEmpty: (() -> Unit)? = null,
    testTagName: String = "grouped_court_dropdown"
) {
    var expanded by remember { mutableStateOf(false) }
    var showEmptyDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxWidth()) {
        ECourtsFieldLabel(label = label, required = required)
        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isLoading) {
                    if (items.isNotEmpty()) {
                        searchQuery = ""
                        expanded = true
                    } else {
                        showEmptyDialog = true
                    }
                }
                .testTag(testTagName)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        isLoading -> "Syncing live judge roster…"
                        selectedValue.isNotBlank() -> selectedValue
                        else -> placeholder
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (selectedValue.isBlank() || isLoading) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Select $label",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (expanded) {
        val filteredItems = remember(items, searchQuery) {
            val q = searchQuery.trim()
            if (q.isEmpty()) items
            else {
                // Keep division headers only when at least one child below them matches
                val out = mutableListOf<GroupedCourtItem>()
                var pendingHeader: GroupedCourtItem? = null
                for (entry in items) {
                    if (entry.isHeader) {
                        pendingHeader = entry
                    } else if (entry.label.contains(q, ignoreCase = true)) {
                        if (pendingHeader != null) {
                            out.add(pendingHeader)
                            pendingHeader = null
                        }
                        out.add(entry)
                    }
                }
                out
            }
        }

        val selectableCount = filteredItems.count { !it.isHeader }

        AlertDialog(
            onDismissRequest = { expanded = false },
            title = {
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$selectableCount court(s) available",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search court or judge name") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTagName}_search_input")
                    )

                    if (filteredItems.isEmpty()) {
                        Text(
                            text = "No matching courts found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 400.dp)
                        ) {
                            items(filteredItems, key = { "${it.isHeader}_${it.label}" }) { item ->
                                if (item.isHeader) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    val isSelected = item.label.equals(selectedValue, ignoreCase = true)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                expanded = false
                                                onSelect(item.label)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { expanded = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showEmptyDialog) {
        AlertDialog(
            onDismissRequest = { showEmptyDialog = false },
            title = { Text(text = label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = emptyStatusMessage
                        ?: "No live courts or judges loaded yet. Please select a State, District, and Court Complex first, or tap Retry Live Sync.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                if (onRetryEmpty != null) {
                    TextButton(
                        onClick = {
                            showEmptyDialog = false
                            onRetryEmpty()
                        }
                    ) {
                        Text("Retry Live Sync")
                    }
                } else {
                    TextButton(onClick = { showEmptyDialog = false }) {
                        Text("OK")
                    }
                }
            },
            dismissButton = {
                if (onRetryEmpty != null) {
                    TextButton(onClick = { showEmptyDialog = false }) {
                        Text("Close")
                    }
                }
            }
        )
    }
}

@Composable
fun <T> ECourtsHorizontalRadioRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "radio"
) {
    val ecColors = LocalECourtsColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(value) }
                    .padding(end = 6.dp, top = 4.dp, bottom = 4.dp)
                    .testTag("${testTagPrefix}_${label.lowercase().replace(' ', '_')}")
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = { onSelect(value) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = ecColors.cyanAccent,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
fun <T> ECourtsVerticalRadioGroup(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "vradio"
) {
    val ecColors = LocalECourtsColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(value) }
                    .padding(vertical = 2.dp)
                    .testTag("${testTagPrefix}_${label.lowercase().replace(' ', '_')}")
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = { onSelect(value) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = ecColors.cyanAccent,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
fun ECourtsGoResetRow(
    onGo: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    goLabel: String = "GO",
    resetLabel: String = "RESET",
    isLoading: Boolean = false
) {
    val ecColors = LocalECourtsColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Button(
            onClick = onGo,
            enabled = !isLoading,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ecColors.cyanAccent,
                contentColor = ecColors.onCyanAccent
            ),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("form_go_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = ecColors.onCyanAccent
                )
            } else {
                Text(
                    text = goLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Button(
            onClick = onReset,
            enabled = !isLoading,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ecColors.resetButtonContainer,
                contentColor = ecColors.resetButtonContent
            ),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("form_reset_button")
        ) {
            Text(
                text = resetLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun LiveCaptchaCard(
    captchaBitmap: Bitmap?,
    captchaInput: String,
    isLoadingCaptcha: Boolean,
    onCaptchaInputChange: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "live_captcha"
) {
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = ecColors.orderLinkGreen,
                    modifier = Modifier.size(16.dp)
                )
                ECourtsFieldLabel(label = "Live Govt CAPTCHA Verification", required = true)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isLoadingCaptcha -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = JudicialNavy
                                )
                            }
                            captchaBitmap != null -> {
                                Image(
                                    bitmap = captchaBitmap.asImageBitmap(),
                                    contentDescription = "Official eCourts Live CAPTCHA",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            else -> {
                                Text(
                                    text = "Tap refresh to load CAPTCHA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF475467)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(enabled = !isLoadingCaptcha, onClick = onRefreshCaptcha)
                        .testTag("${testTagPrefix}_refresh_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh CAPTCHA",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = captchaInput,
                onValueChange = onCaptchaInputChange,
                placeholder = { Text("Enter the CAPTCHA characters shown above") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_input")
            )
        }
    }
}

@Composable
fun CaseQrCodeCanvas(
    payload: String,
    modifier: Modifier = Modifier
) {
    // Deterministic 25x25 Version-2 style QR matrix with authentic finder/alignment/timing patterns
    val matrix = remember(payload) { buildDeterministicQrMatrix(payload, 25) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Canvas(
            modifier = Modifier
                .size(168.dp)
                .padding(12.dp)
        ) {
            val count = matrix.size
            val cellW = size.width / count
            val cellH = size.height / count
            for (r in 0 until count) {
                for (c in 0 until count) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW + 0.5f, cellH + 0.5f)
                        )
                    }
                }
            }
        }
    }
}

private fun buildDeterministicQrMatrix(payload: String, size: Int): Array<BooleanArray> {
    val grid = Array(size) { BooleanArray(size) }
    val reserved = Array(size) { BooleanArray(size) }

    fun placeFinder(top: Int, left: Int) {
        for (r in -1..7) {
            for (c in -1..7) {
                val rr = top + r
                val cc = left + c
                if (rr in 0 until size && cc in 0 until size) {
                    reserved[rr][cc] = true
                    val isBorder = r in 0..6 && c in 0..6 && (r == 0 || r == 6 || c == 0 || c == 6)
                    val isCenter = r in 2..4 && c in 2..4
                    grid[rr][cc] = isBorder || isCenter
                }
            }
        }
    }

    placeFinder(0, 0)
    placeFinder(0, size - 7)
    placeFinder(size - 7, 0)

    // Alignment pattern at (size - 9, size - 9) for 25x25
    val alignTop = size - 9
    val alignLeft = size - 9
    for (r in 0..4) {
        for (c in 0..4) {
            val rr = alignTop + r
            val cc = alignLeft + c
            reserved[rr][cc] = true
            grid[rr][cc] = (r == 0 || r == 4 || c == 0 || c == 4 || (r == 2 && c == 2))
        }
    }

    // Timing patterns
    for (i in 8 until size - 8) {
        reserved[6][i] = true
        grid[6][i] = (i % 2 == 0)
        reserved[i][6] = true
        grid[i][6] = (i % 2 == 0)
    }

    // Deterministic data bits seeded from payload bytes
    val bytes = payload.ifBlank { "ECOURTS" }.toByteArray()
    var state = 0x9E3779B9.toInt()
    for (b in bytes) {
        state = (state * 31) xor (b.toInt() and 0xFF)
    }
    var bitIdx = 0
    for (r in 0 until size) {
        for (c in 0 until size) {
            if (!reserved[r][c]) {
                val b = bytes[bitIdx % bytes.size].toInt()
                val mixed = state xor (r * 73856093) xor (c * 19349663) xor (b * 83492791)
                grid[r][c] = ((mixed ushr (bitIdx % 24)) and 1) == 1
                bitIdx++
            }
        }
    }
    return grid
}

@Composable
fun CourtDropdownSelector(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    emptyStatusMessage: String? = null,
    onRetryEmpty: (() -> Unit)? = null,
    testTagName: String = "dropdown"
) {
    var expanded by remember { mutableStateOf(false) }
    var showEmptyDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val useSearchableDialog = options.size > 6

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isLoading) {
                    if (options.isNotEmpty()) {
                        searchQuery = ""
                        expanded = true
                    } else {
                        showEmptyDialog = true
                    }
                }
                .testTag(testTagName)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when {
                            isLoading -> "Syncing live…"
                            selectedValue.isNotBlank() -> selectedValue
                            else -> label
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (isLoading || selectedValue.isBlank()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Select $label",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (!useSearchableDialog) {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.fillMaxWidth(0.75f)
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (option == selectedValue) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(option)
                        }
                    )
                }
            }
        } else if (expanded) {
            val filteredOptions = remember(options, searchQuery) {
                val q = searchQuery.trim()
                if (q.isEmpty()) options
                else options.filter { it.contains(q, ignoreCase = true) }
            }

            AlertDialog(
                onDismissRequest = { expanded = false },
                title = {
                    Column {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${filteredOptions.size} of ${options.size} available",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search ${label.removePrefix("Select ").removePrefix("Default ").trim()}…") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${testTagName}_search_input")
                        )

                        if (filteredOptions.isEmpty()) {
                            Text(
                                text = "No matching entries found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 360.dp)
                            ) {
                                items(filteredOptions, key = { it }) { option ->
                                    val isSelected = option.equals(selectedValue, ignoreCase = true)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                expanded = false
                                                onSelect(option)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = option,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { expanded = false }) {
                        Text("Close")
                    }
                }
            )
        }

        if (showEmptyDialog) {
            AlertDialog(
                onDismissRequest = { showEmptyDialog = false },
                title = { Text(text = label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        text = emptyStatusMessage
                            ?: "No live entries available yet from official eCourts servers. Select the parent State first or tap Retry Live Sync.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    if (onRetryEmpty != null) {
                        TextButton(
                            onClick = {
                                showEmptyDialog = false
                                onRetryEmpty()
                            }
                        ) {
                            Text("Retry Live Sync")
                        }
                    } else {
                        TextButton(onClick = { showEmptyDialog = false }) {
                            Text("OK")
                        }
                    }
                },
                dismissButton = {
                    if (onRetryEmpty != null) {
                        TextButton(onClick = { showEmptyDialog = false }) {
                            Text("Close")
                        }
                    }
                }
            )
        }
    }
}

@Composable
fun AddCaseDialog(
    defaultTier: CourtTier,
    defaultState: String,
    defaultDistrict: String,
    defaultComplex: String,
    liveStates: List<String> = emptyList(),
    liveDistricts: List<String> = emptyList(),
    prefillDateIso: String?,
    onDismiss: () -> Unit,
    onSave: (SavedCase) -> Unit
) {
    val allStates = remember(defaultTier, liveStates) {
        liveStates.ifEmpty { IndianCourtDirectory.fallbackStatesForTier(defaultTier) }
    }
    var selectedState by remember(defaultTier, defaultState, allStates) {
        mutableStateOf(
            defaultState.takeIf { s -> allStates.any { it.equals(s, ignoreCase = true) } }
                ?: allStates.firstOrNull().orEmpty()
        )
    }
    val allDistricts = remember(defaultTier, selectedState, liveDistricts, defaultState) {
        if (selectedState.equals(defaultState, ignoreCase = true) && liveDistricts.isNotEmpty()) {
            liveDistricts
        } else {
            IndianCourtDirectory.fallbackDistrictsFor(defaultTier, selectedState)
        }
    }
    var selectedDistrict by remember(defaultTier, selectedState, defaultDistrict, allDistricts) {
        mutableStateOf(
            defaultDistrict.takeIf { d -> allDistricts.any { it.equals(d, ignoreCase = true) } }
                ?: allDistricts.firstOrNull().orEmpty()
        )
    }
    var courtComplexText by remember(defaultComplex) { mutableStateOf(defaultComplex) }
    var caseNumber by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var cnrNumber by remember { mutableStateOf("") }
    var petitioner by remember { mutableStateOf("") }
    var respondent by remember { mutableStateOf("") }
    var advocate by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf("Arguments") }
    var nextHearingDate by remember { mutableStateOf(prefillDateIso.orEmpty()) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Case to My Cases",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = defaultTier.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                CourtDropdownSelector(
                    label = if (defaultTier == CourtTier.HIGH_COURT) "Select High Court" else "Select State",
                    selectedValue = selectedState,
                    options = allStates,
                    onSelect = { st ->
                        selectedState = st
                        selectedDistrict = IndianCourtDirectory.fallbackDistrictsFor(defaultTier, st).firstOrNull().orEmpty()
                    },
                    testTagName = "add_case_state_dropdown"
                )
                CourtDropdownSelector(
                    label = if (defaultTier == CourtTier.HIGH_COURT) "Select Bench" else "Select District",
                    selectedValue = selectedDistrict,
                    options = allDistricts,
                    onSelect = { selectedDistrict = it },
                    testTagName = "add_case_district_dropdown"
                )
                OutlinedTextField(
                    value = courtComplexText,
                    onValueChange = { courtComplexText = it },
                    label = { Text("Court Complex (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = caseNumber,
                    onValueChange = { caseNumber = it; validationError = null },
                    label = { Text("Case Number * (e.g. BA/2835/2026)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_case_number_input")
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Case Title * (e.g. Petitioner Vs Respondent)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_case_title_input")
                )
                OutlinedTextField(
                    value = cnrNumber,
                    onValueChange = { cnrNumber = it },
                    label = { Text("CNR Number (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nextHearingDate,
                    onValueChange = { nextHearingDate = it },
                    label = { Text("Next Hearing Date (YYYY-MM-DD, blank = Undated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = petitioner,
                        onValueChange = { petitioner = it },
                        label = { Text("Petitioner") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = respondent,
                        onValueChange = { respondent = it },
                        label = { Text("Respondent") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = advocate,
                    onValueChange = { advocate = it },
                    label = { Text("Advocate") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stage,
                    onValueChange = { stage = it },
                    label = { Text("Stage / Purpose") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Case Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (caseNumber.isBlank() || title.isBlank()) {
                        validationError = "Case Number and Case Title are required."
                        return@Button
                    }
                    onSave(
                        SavedCase(
                            caseNumber = caseNumber.trim(),
                            title = title.trim(),
                            courtTier = defaultTier.name,
                            state = selectedState.ifBlank { defaultState.ifBlank { "India" } },
                            district = selectedDistrict.ifBlank { defaultDistrict },
                            status = CaseStatus.PENDING.name,
                            cnrNumber = cnrNumber.trim().takeIf { it.isNotEmpty() },
                            petitioner = petitioner.trim().takeIf { it.isNotEmpty() },
                            respondent = respondent.trim().takeIf { it.isNotEmpty() },
                            advocate = advocate.trim().takeIf { it.isNotEmpty() },
                            courtComplex = courtComplexText.trim().takeIf { it.isNotEmpty() },
                            nextHearingDate = nextHearingDate.trim().takeIf { it.isNotEmpty() },
                            stage = stage.trim().takeIf { it.isNotEmpty() },
                            notes = notes.trim().takeIf { it.isNotEmpty() }
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = JudicialNavy,
                    contentColor = OnJudicialNavy
                ),
                modifier = Modifier.testTag("confirm_add_case_button")
            ) {
                Text("Save Case")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
