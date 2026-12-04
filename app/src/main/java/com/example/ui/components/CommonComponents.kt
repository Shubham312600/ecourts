package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppTab
import com.example.data.CaseStatus
import com.example.data.CourtTier
import com.example.data.IndianCourtDirectory
import com.example.data.SavedCase
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.JudicialNavy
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
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.35f)),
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
                                    if (selected) BurnishedGold else androidx.compose.ui.graphics.Color.Transparent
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
                                color = if (selected) JudicialNavy else OnJudicialNavy.copy(alpha = 0.85f),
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
                                    containerColor = BurnishedGold,
                                    contentColor = JudicialNavy
                                ) {
                                    Text(
                                        text = if (savedCasesCount > 99) "99+" else savedCasesCount.toString(),
                                        style = MaterialTheme.typography.labelSmall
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
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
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
                                    containerColor = BurnishedGold,
                                    contentColor = JudicialNavy
                                ) {
                                    Text(savedCasesCount.toString())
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
fun CourtDropdownSelector(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "dropdown"
) {
    var expanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val useSearchableDialog = options.size > 8

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    if (options.isNotEmpty()) {
                        searchQuery = ""
                        expanded = true
                    }
                }
                .testTag(testTagName)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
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
                        text = selectedValue.ifBlank { label },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = "Select $label",
                    tint = MaterialTheme.colorScheme.primary
                )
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
                            shape = RoundedCornerShape(12.dp),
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
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                                else androidx.compose.ui.graphics.Color.Transparent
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
    }
}

@Composable
fun AddCaseDialog(
    defaultTier: CourtTier,
    defaultState: String,
    defaultDistrict: String,
    defaultComplex: String,
    prefillDateIso: String?,
    onDismiss: () -> Unit,
    onSave: (SavedCase) -> Unit
) {
    val allStates = remember(defaultTier) { IndianCourtDirectory.statesForTier(defaultTier) }
    var selectedState by remember(defaultTier, defaultState) {
        mutableStateOf(
            defaultState.takeIf { s -> allStates.any { it.equals(s, ignoreCase = true) } }
                ?: allStates.firstOrNull().orEmpty()
        )
    }
    val allDistricts = remember(defaultTier, selectedState) {
        IndianCourtDirectory.districtsFor(defaultTier, selectedState)
    }
    var selectedDistrict by remember(defaultTier, selectedState, defaultDistrict) {
        mutableStateOf(
            defaultDistrict.takeIf { d -> allDistricts.any { it.equals(d, ignoreCase = true) } }
                ?: allDistricts.firstOrNull().orEmpty()
        )
    }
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
                        selectedDistrict = IndianCourtDirectory.districtsFor(defaultTier, st).firstOrNull().orEmpty()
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
                    value = caseNumber,
                    onValueChange = { caseNumber = it; validationError = null },
                    label = { Text("Case Number * (e.g. CS/142/2026)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_case_number_input")
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Case Title * (e.g. Sharma vs State)") },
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
                            state = selectedState.ifBlank { "Delhi" },
                            district = selectedDistrict.ifBlank { "Central" },
                            status = CaseStatus.PENDING.name,
                            cnrNumber = cnrNumber.trim().takeIf { it.isNotEmpty() },
                            petitioner = petitioner.trim().takeIf { it.isNotEmpty() },
                            respondent = respondent.trim().takeIf { it.isNotEmpty() },
                            advocate = advocate.trim().takeIf { it.isNotEmpty() },
                            courtComplex = defaultComplex.takeIf { it.isNotBlank() && selectedState == defaultState && selectedDistrict == defaultDistrict }
                                ?: IndianCourtDirectory.complexesFor(defaultTier, selectedState, selectedDistrict).firstOrNull()?.name,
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
