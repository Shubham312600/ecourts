package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CaseSearchMode
import com.example.data.CourtTier
import com.example.data.DirectoryCaseRecord
import com.example.data.IndianCourtDirectory
import com.example.ui.components.CourtDropdownSelector
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldGrant
import com.example.ui.theme.JudicialNavy
import com.example.ui.theme.OnJudicialNavy

@Composable
fun CaseStatusScreen(
    courtTier: CourtTier,
    selectedState: String,
    selectedDistrict: String,
    activeSearchMode: CaseSearchMode?,
    query: String,
    year: String,
    results: List<DirectoryCaseRecord>,
    hasSearched: Boolean,
    onSelectState: (String) -> Unit,
    onSelectDistrict: (String) -> Unit,
    onOpenMode: (CaseSearchMode) -> Unit,
    onCloseMode: () -> Unit,
    onQueryChange: (String) -> Unit,
    onYearChange: (String) -> Unit,
    onExecuteSearch: () -> Unit,
    onSaveCase: (DirectoryCaseRecord) -> Unit
) {
    val context = LocalContext.current
    val states = IndianCourtDirectory.statesForTier(courtTier)
    val districts = IndianCourtDirectory.districtsFor(courtTier, selectedState)

    val stateLabel = if (courtTier == CourtTier.HIGH_COURT) "Select High Court" else "Select State"
    val districtLabel = if (courtTier == CourtTier.HIGH_COURT) "Select Bench" else "Select District"

    if (activeSearchMode != null) {
        BackHandler { onCloseMode() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (activeSearchMode != null) {
                    IconButton(
                        onClick = onCloseMode,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("case_status_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Case Status Modes"
                        )
                    }
                }
                Column {
                    Text(
                        text = activeSearchMode?.title ?: "Case Status",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (activeSearchMode == null) {
                            "Choose a lookup mode for ${courtTier.label.lowercase().replaceFirstChar { it.uppercase() }}"
                        } else {
                            activeSearchMode.subtitle
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    val url = if (courtTier == CourtTier.HIGH_COURT) {
                        "https://hcservices.ecourts.gov.in/hcservices/"
                    } else {
                        "https://services.ecourts.gov.in/ecourtindia_v6/"
                    }
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("official_portal_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.OpenInNew,
                    contentDescription = "Open Official Portal",
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Portal", style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Side-by-side State & District Selectors (matching screenshot)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CourtDropdownSelector(
                label = stateLabel,
                selectedValue = selectedState,
                options = states,
                onSelect = onSelectState,
                modifier = Modifier.weight(1f),
                testTagName = "case_status_state_dropdown"
            )
            CourtDropdownSelector(
                label = districtLabel,
                selectedValue = selectedDistrict,
                options = districts,
                onSelect = onSelectDistrict,
                modifier = Modifier.weight(1f),
                testTagName = "case_status_district_dropdown"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (activeSearchMode == null) {
            // 2-Column Grid of Search Modes (Case Number, Party Name, Filing, FIR, Advocate, Act, Case Type, Caveat, CNR)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(CaseSearchMode.entries) { mode ->
                    SearchModeCard(
                        mode = mode,
                        onClick = { onOpenMode(mode) }
                    )
                }
            }
        } else {
            // Active Mode Search Panel + Results
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        label = { Text(activeSearchMode.title) },
                        placeholder = { Text(activeSearchMode.primaryHint) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("case_status_query_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activeSearchMode != CaseSearchMode.CNR_NUMBER) {
                            OutlinedTextField(
                                value = year,
                                onValueChange = onYearChange,
                                label = { Text("Year") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(0.42f)
                                    .testTag("case_status_year_input")
                            )
                        }
                        Button(
                            onClick = onExecuteSearch,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JudicialNavy,
                                contentColor = OnJudicialNavy
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("case_status_search_button")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = BurnishedGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Search ${activeSearchMode.title}")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (hasSearched) {
                Text(
                    text = "${results.size} Record(s) Found",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (results.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Gavel,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No matching records in the directory.",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Try clearing the year filter or searching by party name like 'Sharma' or 'GreenGrid'.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(results, key = { it.cnrNumber }) { record ->
                            DirectoryCaseResultCard(
                                record = record,
                                onSave = { onSaveCase(record) }
                            )
                        }
                    }
                }
            } else {
                // Show suggested directory records immediately for fast discovery
                Text(
                    text = "Recent Directory Records (${courtTier.label})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                val suggestions = IndianCourtDirectory.searchCases(
                    mode = activeSearchMode,
                    query = "",
                    courtTier = courtTier,
                    state = selectedState,
                    district = selectedDistrict
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(suggestions, key = { it.cnrNumber }) { record ->
                        DirectoryCaseResultCard(
                            record = record,
                            onSave = { onSaveCase(record) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchModeCard(
    mode: CaseSearchMode,
    onClick: () -> Unit
) {
    val icon: ImageVector = when (mode) {
        CaseSearchMode.CASE_NUMBER -> Icons.Filled.Tag
        CaseSearchMode.PARTY_NAME -> Icons.Filled.Person
        CaseSearchMode.FILING_NUMBER -> Icons.Filled.FolderOpen
        CaseSearchMode.FIR_NUMBER -> Icons.Filled.LocalPolice
        CaseSearchMode.ADVOCATE -> Icons.Filled.AccountBalance
        CaseSearchMode.ACT -> Icons.Filled.Description
        CaseSearchMode.CASE_TYPE -> Icons.Filled.Category
        CaseSearchMode.CAVEAT -> Icons.Filled.VerifiedUser
        CaseSearchMode.CNR_NUMBER -> Icons.Filled.QrCode2
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("search_mode_${mode.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = mode.title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = mode.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mode.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DirectoryCaseResultCard(
    record: DirectoryCaseRecord,
    onSave: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = record.caseNumber,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "CNR: ${record.cnrNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = record.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "${record.courtComplex} • ${record.courtHall}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Advocate: ${record.advocate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Next Hearing: ${record.nextHearingDate.ifBlank { "Disposed" }} • ${record.stage}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldGrant
                    )
                }
                Button(
                    onClick = onSave,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JudicialNavy,
                        contentColor = OnJudicialNavy
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("save_case_${record.cnrNumber}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = "Save to My Cases",
                        tint = BurnishedGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
