package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CauseListEntry
import com.example.data.CauseListType
import com.example.data.CourtTier
import com.example.data.IndianCourtDirectory
import com.example.ui.components.CourtDropdownSelector
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonDocket
import com.example.ui.theme.JudicialNavy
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
    onSelectState: (String) -> Unit,
    onSelectDistrict: (String) -> Unit,
    onSelectComplex: (String) -> Unit,
    onSelectCourtHall: (String) -> Unit,
    onSelectDate: (String) -> Unit,
    onFetchCauseList: (CauseListType) -> Unit,
    onSaveEntry: (CauseListEntry) -> Unit,
    onAskAiBrief: () -> Unit
) {
    val states = IndianCourtDirectory.statesForTier(courtTier)
    val districts = IndianCourtDirectory.districtsFor(courtTier, selectedState)
    val complexes = IndianCourtDirectory.complexesFor(courtTier, selectedState, selectedDistrict)
    val complexNames = complexes.map { it.name }
    val courtHalls = complexes.firstOrNull { it.name == selectedComplex }?.courtHalls
        ?: complexes.firstOrNull()?.courtHalls.orEmpty()

    var showDatePicker by remember { mutableStateOf(false) }

    val formattedDisplayDate = runCatching {
        LocalDate.parse(dateIso, DateTimeFormatter.ISO_LOCAL_DATE)
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    }.getOrDefault(dateIso)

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
            Column {
                Text(
                    text = "Cause List",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Daily Civil & Criminal court schedules for ${courtTier.label.lowercase().replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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

        // Court Complex*, Court Names*, Causelist Date*
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CourtDropdownSelector(
                        label = "Select Court Complex *",
                        selectedValue = selectedComplex,
                        options = complexNames,
                        onSelect = onSelectComplex,
                        testTagName = "cause_list_complex_dropdown"
                    )
                    CourtDropdownSelector(
                        label = "Select Court Names *",
                        selectedValue = selectedCourtHall,
                        options = courtHalls,
                        onSelect = onSelectCourtHall,
                        testTagName = "cause_list_court_dropdown"
                    )

                    // Date Picker field
                    Surface(
                        shape = RoundedCornerShape(12.dp),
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
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Causelist Date *",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = formattedDisplayDate,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = "Pick Causelist Date",
                                tint = BurnishedGold
                            )
                        }
                    }

                    // Dual CIVIL / CRIMINAL buttons (matching screenshot)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { onFetchCauseList(CauseListType.CIVIL) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JudicialNavy,
                                contentColor = OnJudicialNavy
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
                            shape = RoundedCornerShape(12.dp),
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${selectedType?.label ?: ""} Cause List (${entries.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(
                        onClick = onAskAiBrief,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("cause_list_ai_brief_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Brief", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            items(entries, key = { "${it.serialNo}_${it.caseNumber}" }) { entry ->
                CauseListEntryCard(
                    entry = entry,
                    onSave = { onSaveEntry(entry) }
                )
            }
        }
    }
}

@Composable
private fun CauseListEntryCard(
    entry: CauseListEntry,
    onSave: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (entry.listType == CauseListType.CRIMINAL) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = "Sr. #${entry.serialNo}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (entry.listType == CauseListType.CRIMINAL) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = entry.caseNumber,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = entry.listType.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (entry.listType == CauseListType.CRIMINAL) CrimsonDocket else BurnishedGold
                )
            }

            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Purpose: ${entry.stage}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Advocate: ${entry.advocate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onSave,
                    modifier = Modifier.testTag("save_causelist_${entry.serialNo}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = "Save to My Cases",
                        tint = BurnishedGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add to My Cases", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
