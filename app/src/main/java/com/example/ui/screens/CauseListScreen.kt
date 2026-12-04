package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CauseListEntry
import com.example.data.CauseListType
import com.example.data.CourtTier
import com.example.data.ECourtsReferenceCatalog
import com.example.data.IndianCourtDirectory
import com.example.data.LivePortalRequest
import com.example.data.LivePortalSection
import com.example.ui.components.CourtDropdownSelector
import com.example.ui.components.ECourtsFieldLabel
import com.example.ui.components.GroupedCourtDropdownField
import com.example.ui.components.SearchableDropdownField
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonDocket
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.OnJudicialNavy
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CauseListScreen(
    courtTier: CourtTier,
    selectedState: String,
    selectedDistrict: String,
    selectedComplex: String,
    selectedCourtHall: String,
    dateIso: String,
    selectedType: CauseListType?,
    entries: List<CauseListEntry>,
    hasFetched: Boolean,
    inlineSearchQuery: String,
    onSelectState: (String) -> Unit,
    onSelectDistrict: (String) -> Unit,
    onSelectComplex: (String) -> Unit,
    onSelectCourtHall: (String) -> Unit,
    onSelectDate: (String) -> Unit,
    onFetchCauseList: (CauseListType) -> Unit,
    onInlineSearchChange: (String) -> Unit,
    onRefreshCauseList: () -> Unit,
    onOpenCaseHistory: (CauseListEntry) -> Unit,
    onSaveEntry: (CauseListEntry) -> Unit,
    onAskAiBrief: () -> Unit,
    onOpenLivePortal: (LivePortalRequest) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val states = IndianCourtDirectory.statesForTier(courtTier)
    val districts = IndianCourtDirectory.districtsFor(courtTier, selectedState)
    val complexes = IndianCourtDirectory.complexesFor(courtTier, selectedState, selectedDistrict)
    val complexNames = complexes.map { it.name }
    val groupedCourts = IndianCourtDirectory.groupedCourtsFor(
        tier = courtTier,
        state = selectedState,
        district = selectedDistrict,
        complexName = selectedComplex
    )

    var showDatePicker by remember { mutableStateOf(false) }

    val formattedDisplayDate = runCatching {
        LocalDate.parse(dateIso, DateTimeFormatter.ISO_LOCAL_DATE)
            .format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
    }.getOrDefault(dateIso)

    val filteredEntries = remember(entries, inlineSearchQuery) {
        val q = inlineSearchQuery.trim()
        if (q.isEmpty()) entries
        else entries.filter { e ->
            e.caseNumber.contains(q, ignoreCase = true) ||
                e.title.contains(q, ignoreCase = true) ||
                e.advocate.contains(q, ignoreCase = true) ||
                e.stageGroup.contains(q, ignoreCase = true) ||
                e.serialNo.toString() == q
        }
    }

    val groupedByStage = remember(filteredEntries) {
        filteredEntries.groupBy { it.stageGroup.ifBlank { it.stage } }
    }

    val (judgeName, judgeDesignation) = remember(selectedCourtHall) {
        ECourtsReferenceCatalog.parseJudgeNameAndDesignation(selectedCourtHall)
    }

    if (showDatePicker) {
        val initialMillis = runCatching {
            LocalDate.parse(dateIso, DateTimeFormatter.ISO_LOCAL_DATE)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onSelectDate(picked.format(DateTimeFormatter.ISO_LOCAL_DATE))
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cause List",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Stage-wise Civil & Criminal daily cause list",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        val section = if (courtTier == CourtTier.HIGH_COURT) {
                            LivePortalSection.HIGH_COURT
                        } else {
                            LivePortalSection.CAUSE_LIST
                        }
                        onOpenLivePortal(
                            LivePortalRequest(
                                section = section,
                                queryHint = "$selectedComplex • $judgeName"
                            )
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("cause_list_live_portal_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = "Open Official Govt Cause List",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Live Portal", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // State & District row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CourtDropdownSelector(
                    label = if (courtTier == CourtTier.HIGH_COURT) "Select High Court" else "Select State",
                    selectedValue = selectedState,
                    options = states,
                    onSelect = onSelectState,
                    modifier = Modifier.weight(1f),
                    testTagName = "cause_list_state_dropdown"
                )
                CourtDropdownSelector(
                    label = if (courtTier == CourtTier.HIGH_COURT) "Select Bench" else "Select District",
                    selectedValue = selectedDistrict,
                    options = districts,
                    onSelect = onSelectDistrict,
                    modifier = Modifier.weight(1f),
                    testTagName = "cause_list_district_dropdown"
                )
            }
        }

        // Court Complex*, Select Court* (Grouped 3-Division), Cause List Date*, CIVIL | CRIMINAL
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SearchableDropdownField(
                        label = "Court Complex",
                        selectedValue = selectedComplex,
                        placeholder = "Select Court Complex",
                        options = complexNames,
                        onSelect = onSelectComplex,
                        required = true,
                        alwaysSearchable = true,
                        testTagName = "cause_list_complex_dropdown"
                    )

                    GroupedCourtDropdownField(
                        label = "Select court",
                        selectedValue = selectedCourtHall,
                        placeholder = "Select Court",
                        items = groupedCourts,
                        onSelect = onSelectCourtHall,
                        required = true,
                        testTagName = "cause_list_court_dropdown"
                    )

                    Column {
                        ECourtsFieldLabel(label = "Cause List Date", required = true)
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDatePicker = true }
                                .testTag("cause_list_date_picker")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formattedDisplayDate,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = "Pick Cause List Date",
                                    tint = ecColors.cyanAccent
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { onFetchCauseList(CauseListType.CIVIL) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ecColors.cyanAccent,
                                contentColor = ecColors.onCyanAccent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cause_list_civil_button")
                        ) {
                            Text("CIVIL", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onFetchCauseList(CauseListType.CRIMINAL) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonDocket,
                                contentColor = OnJudicialNavy
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cause_list_criminal_button")
                        ) {
                            Text("CRIMINAL", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (hasFetched) {
            // Live inline search bar + Search icon + Refresh icon + AI Brief
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inlineSearchQuery,
                        onValueChange = onInlineSearchChange,
                        placeholder = { Text("Enter text to search") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        trailingIcon = {
                            if (inlineSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onInlineSearchChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear filter")
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cause_list_inline_search")
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ecColors.cyanAccent,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { onInlineSearchChange(inlineSearchQuery.trim()) }
                            .testTag("cause_list_search_icon_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Filter Cause List",
                                tint = ecColors.onCyanAccent
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(onClick = onRefreshCauseList)
                            .testTag("cause_list_refresh_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh Cause List",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Centered Court Heading + AI Brief action
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = judgeName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = judgeDesignation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${if (selectedType == CauseListType.CRIMINAL) "Criminal" else "Civil"} Cases Listed on $formattedDisplayDate",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Showing ${filteredEntries.size} of ${entries.size} case(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onAskAiBrief,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("cause_list_ai_brief_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("AI Brief", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // Tabular Stage-Grouped Cause List (Sr No | Case Number | Party Name | Advocate Name)
            item {
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Table Header Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ecColors.tableHeaderBackground)
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sr\nNo",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ecColors.tableHeaderContent,
                                modifier = Modifier.weight(0.11f)
                            )
                            Text(
                                text = "Case Number",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ecColors.tableHeaderContent,
                                modifier = Modifier.weight(0.27f)
                            )
                            Text(
                                text = "Party Name",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ecColors.tableHeaderContent,
                                modifier = Modifier.weight(0.36f)
                            )
                            Text(
                                text = "Advocate Name",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ecColors.tableHeaderContent,
                                modifier = Modifier.weight(0.26f)
                            )
                        }

                        if (filteredEntries.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No cases match \"$inlineSearchQuery\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            groupedByStage.forEach { (stageTitle, stageEntries) ->
                                // Stage Sub-Header Row (Appearance, Notice, Evidence, Arguments, etc.)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(ecColors.sectionPillBackground)
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stageTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                stageEntries.forEachIndexed { idx, entry ->
                                    val rowBg = if (idx % 2 == 0) {
                                        Color.Transparent
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(rowBg)
                                            .clickable { onOpenCaseHistory(entry) }
                                            .padding(horizontal = 8.dp, vertical = 10.dp)
                                            .testTag("causelist_row_${entry.serialNo}"),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = entry.serialNo.toString(),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(0.11f)
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(0.27f)
                                                .padding(end = 4.dp)
                                        ) {
                                            Text(
                                                text = entry.caseNumber,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = ecColors.caseLinkBlue,
                                                textDecoration = TextDecoration.Underline,
                                                modifier = Modifier.testTag("causelist_case_link_${entry.serialNo}")
                                            )
                                        }
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier
                                                .weight(0.36f)
                                                .padding(end = 4.dp)
                                        )
                                        Column(
                                            modifier = Modifier.weight(0.26f),
                                            horizontalAlignment = Alignment.Start
                                        ) {
                                            Text(
                                                text = entry.advocate,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clickable { onSaveEntry(entry) }
                                                    .padding(vertical = 2.dp)
                                                    .testTag("save_causelist_${entry.serialNo}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.BookmarkAdd,
                                                    contentDescription = "Save to My Cases",
                                                    tint = ecColors.orderLinkGreen,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "Save",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ecColors.orderLinkGreen,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
