package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import com.example.extensions.ocr.CaptchaBoundsRegistry
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AiCaseSearchResultsCard
import com.example.data.AiLookupStep
import com.example.data.AiPendingCaseLookup
import com.example.data.AiSessionSyncState
import com.example.data.CaseSearchMode
import com.example.data.CaseStatus
import com.example.data.CaseStatusFilter
import com.example.data.CourtTier
import com.example.data.DirectoryCaseRecord
import com.example.ui.components.CaptchaPasteSideButton
import com.example.ui.components.SearchableDropdownField
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldGrant
import com.example.ui.theme.JudicialNavy
import com.example.ui.theme.OnJudicialNavy

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineAiCaseLookupCard(
    pending: AiPendingCaseLookup,
    currentState: String,
    currentDistrict: String,
    currentComplex: String,
    states: List<String>,
    districts: List<String>,
    complexes: List<String>,
    caseTypes: List<String>,
    policeStations: List<String>,
    acts: List<String>,
    isLoadingStates: Boolean,
    isLoadingDistricts: Boolean,
    isLoadingComplexes: Boolean,
    isLoadingComplexMetadata: Boolean,
    captchaBitmap: Bitmap?,
    captchaInput: String,
    isLoadingCaptcha: Boolean,
    onSelectState: (String) -> Unit,
    onSelectDistrict: (String) -> Unit,
    onSelectComplex: (String) -> Unit,
    onConfirmCourt: () -> Unit,
    onEditCourt: () -> Unit,
    onUpdateQuery: (String) -> Unit,
    onUpdateYear: (String) -> Unit,
    onUpdateUnderSection: (String) -> Unit,
    onUpdateCaveatee: (String) -> Unit,
    onUpdateStatusFilter: (CaseStatusFilter) -> Unit,
    onUpdateCaseType: (String) -> Unit,
    onUpdatePoliceStation: (String) -> Unit,
    onUpdateAct: (String) -> Unit,
    onRetryDropdownSync: () -> Unit,
    onCaptchaInputChange: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit
) {
    val primaryFocusRequester = remember(pending.messageId) { FocusRequester() }
    val yearFocusRequester = remember(pending.messageId) { FocusRequester() }
    val secondaryFocusRequester = remember(pending.messageId) { FocusRequester() }
    val captchaFocusRequester = remember(pending.messageId) { FocusRequester() }

    val summaryChips = buildList {
        if (pending.query.isNotBlank()) {
            val label = when (pending.mode) {
                CaseSearchMode.CNR_NUMBER -> "CNR"
                CaseSearchMode.CASE_NUMBER -> "Case No"
                CaseSearchMode.PARTY_NAME -> "Party"
                CaseSearchMode.FILING_NUMBER -> "Filing No"
                CaseSearchMode.FIR_NUMBER, CaseSearchMode.PRE_TRIAL_APPLICATION -> "FIR No"
                CaseSearchMode.ADVOCATE -> pending.advocateSearchBy.inputLabel
                CaseSearchMode.CAVEAT -> "Caveator"
                else -> "Query"
            }
            add("$label: ${pending.query}")
        }
        if (pending.caseType.isNotBlank()) add("Type: ${pending.caseType}")
        if (pending.policeStation.isNotBlank()) add("PS: ${pending.policeStation}")
        if (pending.actName.isNotBlank()) add("Act: ${pending.actName}")
        if (pending.underSection.isNotBlank()) add("Sec: ${pending.underSection}")
        if (pending.caveateeText.isNotBlank()) add("Caveatee: ${pending.caveateeText}")
        if (pending.mode != CaseSearchMode.CNR_NUMBER &&
            pending.mode != CaseSearchMode.ADVOCATE &&
            pending.mode != CaseSearchMode.ACT &&
            pending.mode != CaseSearchMode.CAVEAT &&
            pending.year.isNotBlank()
        ) {
            add("Year: ${pending.year}")
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_inline_case_lookup_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val courtSubtitle = if (pending.mode == CaseSearchMode.CNR_NUMBER) {
                "16-char CNR • Direct Govt Lookup"
            } else {
                listOf(currentState, currentDistrict, currentComplex)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                    .ifBlank { "Select State, District & Court Complex" }
            }

            // Header row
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
                        imageVector = if (pending.step == AiLookupStep.AWAITING_COURT_CONFIRMATION) {
                            Icons.Filled.AccountBalance
                        } else {
                            Icons.Filled.VerifiedUser
                        },
                        contentDescription = "eCourts Live Lookup",
                        tint = EmeraldGrant,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = when (pending.step) {
                                AiLookupStep.AWAITING_COURT_CONFIRMATION -> "Confirm Court • ${pending.mode.title}"
                                AiLookupStep.SYNCING_DROPDOWNS -> "Syncing ${pending.mode.title}…"
                                AiLookupStep.AWAITING_CAPTCHA -> "Live eCourts • ${pending.mode.title}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (pending.mode == CaseSearchMode.CNR_NUMBER || pending.step != AiLookupStep.AWAITING_CAPTCHA) {
                            Text(
                                text = courtSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onCancel,
                    enabled = !pending.isSubmitting,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_cancel_lookup_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cancel Case Lookup",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Editable Court Banner during AWAITING_CAPTCHA for non-CNR lookups
            if (pending.mode != CaseSearchMode.CNR_NUMBER && pending.step == AiLookupStep.AWAITING_CAPTCHA) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = "Selected Court",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = courtSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onEditCourt,
                            enabled = !pending.isSubmitting,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("ai_edit_court_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit Court",
                                tint = BurnishedGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = BurnishedGold
                            )
                        }
                    }
                }
            }

            // Show summary chips only while confirming court or syncing; during AWAITING_CAPTCHA all fields stay directly editable below
            if (summaryChips.isNotEmpty() && pending.step != AiLookupStep.AWAITING_CAPTCHA) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    summaryChips.forEach { chip ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(0.5.dp, BurnishedGold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = chip,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = if (pending.mode == CaseSearchMode.CNR_NUMBER) FontFamily.Monospace else FontFamily.Default,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            when (pending.step) {
                AiLookupStep.AWAITING_COURT_CONFIRMATION -> {
                    SearchableDropdownField(
                        label = "State",
                        selectedValue = currentState,
                        placeholder = "Select State",
                        options = states,
                        onSelect = onSelectState,
                        isLoading = isLoadingStates,
                        onRetryEmpty = onRetryDropdownSync,
                        testTagName = "ai_confirm_state_dropdown"
                    )

                    SearchableDropdownField(
                        label = if (pending.courtTier == CourtTier.HIGH_COURT) "Bench / High Court" else "District",
                        selectedValue = currentDistrict,
                        placeholder = if (pending.courtTier == CourtTier.HIGH_COURT) "Select Bench" else "Select District",
                        options = districts,
                        onSelect = onSelectDistrict,
                        isLoading = isLoadingDistricts,
                        onRetryEmpty = onRetryDropdownSync,
                        testTagName = "ai_confirm_district_dropdown"
                    )

                    if (pending.courtTier == CourtTier.DISTRICT_COURT || complexes.isNotEmpty()) {
                        SearchableDropdownField(
                            label = "Court Complex",
                            selectedValue = currentComplex,
                            placeholder = "Select Court Complex",
                            options = complexes,
                            onSelect = onSelectComplex,
                            isLoading = isLoadingComplexes,
                            onRetryEmpty = onRetryDropdownSync,
                            testTagName = "ai_confirm_complex_dropdown"
                        )
                    }

                    val canConfirm = currentState.isNotBlank() &&
                        currentDistrict.isNotBlank() &&
                        !isLoadingStates &&
                        !isLoadingDistricts &&
                        !isLoadingComplexes &&
                        (pending.courtTier == CourtTier.HIGH_COURT || currentComplex.isNotBlank() || complexes.isEmpty())

                    Button(
                        onClick = onConfirmCourt,
                        enabled = canConfirm,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JudicialNavy,
                            contentColor = OnJudicialNavy
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_confirm_court_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Confirm Court & Load CAPTCHA", fontWeight = FontWeight.SemiBold)
                    }
                }

                AiLookupStep.SYNCING_DROPDOWNS -> {
                    AiSessionSyncBadge(
                        syncState = if (pending.syncState == AiSessionSyncState.IDLE) {
                            AiSessionSyncState.SYNCING_SESSION
                        } else {
                            pending.syncState
                        },
                        statusLabel = pending.syncStatusLabel.ifBlank {
                            "Syncing court session…"
                        }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = BurnishedGold
                        )
                        Text(
                            text = pending.syncStatusLabel.ifBlank {
                                "Syncing live eCourts ${pending.mode.title} session & CAPTCHA…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                AiLookupStep.AWAITING_CAPTCHA -> {
                    // Show mode-specific live dropdown selector if required by eCourts
                    when (pending.mode) {
                        CaseSearchMode.CASE_NUMBER, CaseSearchMode.CASE_TYPE -> {
                            SearchableDropdownField(
                                label = "Case Type",
                                selectedValue = pending.caseType,
                                placeholder = "Select live Case Type",
                                options = caseTypes,
                                onSelect = onUpdateCaseType,
                                isLoading = isLoadingComplexMetadata,
                                onRetryEmpty = onRetryDropdownSync,
                                testTagName = "ai_lookup_case_type_dropdown"
                            )
                        }

                        CaseSearchMode.FIR_NUMBER, CaseSearchMode.PRE_TRIAL_APPLICATION -> {
                            SearchableDropdownField(
                                label = "Police Station",
                                selectedValue = pending.policeStation,
                                placeholder = "Select live Police Station",
                                options = policeStations,
                                onSelect = onUpdatePoliceStation,
                                isLoading = isLoadingComplexMetadata,
                                onRetryEmpty = onRetryDropdownSync,
                                testTagName = "ai_lookup_police_station_dropdown"
                            )
                        }

                        CaseSearchMode.ACT -> {
                            SearchableDropdownField(
                                label = "Act",
                                selectedValue = pending.actName,
                                placeholder = "Select live Act",
                                options = acts,
                                onSelect = onUpdateAct,
                                isLoading = isLoadingComplexMetadata,
                                onRetryEmpty = onRetryDropdownSync,
                                testTagName = "ai_lookup_act_dropdown"
                            )
                        }

                        else -> Unit
                    }

                    // Always-visible editable search fields (never collapse while typing)
                    val showPrimaryQuery = pending.mode != CaseSearchMode.ACT &&
                        pending.mode != CaseSearchMode.CASE_TYPE
                    val showYearInput = pending.mode in setOf(
                        CaseSearchMode.CASE_NUMBER,
                        CaseSearchMode.PARTY_NAME,
                        CaseSearchMode.FILING_NUMBER,
                        CaseSearchMode.FIR_NUMBER,
                        CaseSearchMode.CASE_TYPE,
                        CaseSearchMode.PRE_TRIAL_APPLICATION
                    )
                    val showUnderSectionInput = pending.mode == CaseSearchMode.ACT
                    val showCaveateeInput = pending.mode == CaseSearchMode.CAVEAT

                    if (showPrimaryQuery) {
                        val primaryLabel = when (pending.mode) {
                            CaseSearchMode.CNR_NUMBER -> "16-Char CNR Number"
                            CaseSearchMode.CASE_NUMBER -> "Case Number"
                            CaseSearchMode.PARTY_NAME -> "Party Name"
                            CaseSearchMode.FILING_NUMBER -> "Filing Number"
                            CaseSearchMode.FIR_NUMBER, CaseSearchMode.PRE_TRIAL_APPLICATION -> "FIR Number"
                            CaseSearchMode.ADVOCATE -> pending.advocateSearchBy.inputLabel
                            CaseSearchMode.CAVEAT -> "Caveator Name"
                            CaseSearchMode.ACT, CaseSearchMode.CASE_TYPE -> pending.mode.title
                        }
                        val primaryKeyboardType = when (pending.mode) {
                            CaseSearchMode.CASE_NUMBER,
                            CaseSearchMode.FILING_NUMBER,
                            CaseSearchMode.FIR_NUMBER,
                            CaseSearchMode.PRE_TRIAL_APPLICATION -> KeyboardType.Number
                            else -> KeyboardType.Text
                        }
                        val primaryCapitalization = when (pending.mode) {
                            CaseSearchMode.CNR_NUMBER -> KeyboardCapitalization.Characters
                            CaseSearchMode.PARTY_NAME,
                            CaseSearchMode.ADVOCATE,
                            CaseSearchMode.CAVEAT -> KeyboardCapitalization.Words
                            else -> KeyboardCapitalization.None
                        }
                        val nextAfterPrimary = when {
                            showYearInput -> yearFocusRequester
                            showCaveateeInput -> secondaryFocusRequester
                            else -> captchaFocusRequester
                        }

                        OutlinedTextField(
                            value = pending.query,
                            onValueChange = { raw ->
                                val cleaned = if (pending.mode == CaseSearchMode.CNR_NUMBER) {
                                    raw.uppercase().filter { it.isLetterOrDigit() }.take(16)
                                } else {
                                    raw
                                }
                                onUpdateQuery(cleaned)
                            },
                            label = { Text(primaryLabel) },
                            placeholder = { Text(pending.mode.primaryHint) },
                            singleLine = true,
                            enabled = !pending.isSubmitting,
                            textStyle = if (pending.mode == CaseSearchMode.CNR_NUMBER) {
                                MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                            trailingIcon = if (pending.query.isNotEmpty() && !pending.isSubmitting) {
                                {
                                    IconButton(
                                        onClick = { onUpdateQuery("") },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("ai_clear_query_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear $primaryLabel",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = primaryKeyboardType,
                                capitalization = primaryCapitalization,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { runCatching { nextAfterPrimary.requestFocus() } }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(primaryFocusRequester)
                                .testTag("ai_lookup_query_input")
                        )
                    }

                    if (showYearInput) {
                        OutlinedTextField(
                            value = pending.year,
                            onValueChange = { value -> onUpdateYear(value.filter { it.isDigit() }.take(4)) },
                            label = { Text("Year") },
                            placeholder = { Text("e.g., 2025") },
                            singleLine = true,
                            enabled = !pending.isSubmitting,
                            trailingIcon = if (pending.year.isNotEmpty() && !pending.isSubmitting) {
                                {
                                    IconButton(
                                        onClick = { onUpdateYear("") },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("ai_clear_year_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear Year",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { runCatching { captchaFocusRequester.requestFocus() } }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(yearFocusRequester)
                                .testTag("ai_lookup_year_input")
                        )
                    }

                    if (showUnderSectionInput) {
                        OutlinedTextField(
                            value = pending.underSection,
                            onValueChange = onUpdateUnderSection,
                            label = { Text("Under Section (Optional)") },
                            placeholder = { Text("e.g., 302, 420, 138") },
                            singleLine = true,
                            enabled = !pending.isSubmitting,
                            trailingIcon = if (pending.underSection.isNotEmpty() && !pending.isSubmitting) {
                                {
                                    IconButton(
                                        onClick = { onUpdateUnderSection("") },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("ai_clear_under_section_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear Under Section",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { runCatching { captchaFocusRequester.requestFocus() } }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(secondaryFocusRequester)
                                .testTag("ai_lookup_under_section_input")
                        )
                    }

                    if (showCaveateeInput) {
                        OutlinedTextField(
                            value = pending.caveateeText,
                            onValueChange = onUpdateCaveatee,
                            label = { Text("Caveatee Name (Optional)") },
                            placeholder = { Text("Enter caveatee party name") },
                            singleLine = true,
                            enabled = !pending.isSubmitting,
                            trailingIcon = if (pending.caveateeText.isNotEmpty() && !pending.isSubmitting) {
                                {
                                    IconButton(
                                        onClick = { onUpdateCaveatee("") },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("ai_clear_caveatee_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear Caveatee Name",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { runCatching { captchaFocusRequester.requestFocus() } }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(secondaryFocusRequester)
                                .testTag("ai_lookup_caveatee_input")
                        )
                    }

                    // Status filter chips for modes that support Pending / Disposed / Both
                    val supportsStatusFilter = pending.mode in setOf(
                        CaseSearchMode.PARTY_NAME,
                        CaseSearchMode.FIR_NUMBER,
                        CaseSearchMode.ADVOCATE,
                        CaseSearchMode.ACT,
                        CaseSearchMode.CASE_TYPE
                    )
                    if (supportsStatusFilter) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CaseStatusFilter.entries.forEach { filter ->
                                val selected = pending.statusFilter == filter
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateStatusFilter(filter) },
                                    enabled = !pending.isSubmitting,
                                    label = {
                                        Text(
                                            text = filter.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = JudicialNavy,
                                        selectedLabelColor = OnJudicialNavy
                                    ),
                                    modifier = Modifier.testTag("ai_lookup_status_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }

                    val isSyncingOrRecovering = pending.syncState == AiSessionSyncState.SYNCING_SESSION ||
                        pending.syncState == AiSessionSyncState.RECOVERING_SESSION
                    val effectiveSyncState = when {
                        isSyncingOrRecovering -> pending.syncState
                        isLoadingCaptcha -> AiSessionSyncState.SYNCING_SESSION
                        pending.syncState == AiSessionSyncState.READY && captchaBitmap != null -> AiSessionSyncState.READY
                        else -> AiSessionSyncState.IDLE
                    }
                    val isSessionReady = effectiveSyncState == AiSessionSyncState.READY &&
                        !isLoadingCaptcha &&
                        captchaBitmap != null

                    AiSessionSyncBadge(
                        syncState = effectiveSyncState,
                        statusLabel = when {
                            isSyncingOrRecovering -> pending.syncStatusLabel
                            isLoadingCaptcha -> pending.syncStatusLabel.ifBlank { "Refreshing eCourts CAPTCHA…" }
                            effectiveSyncState == AiSessionSyncState.READY -> pending.syncStatusLabel
                            else -> pending.syncStatusLabel.ifBlank { "Session not synced — tap Refresh" }
                        }
                    )

                    // Official Live eCourts CAPTCHA row
                    DisposableEffect("ai_lookup_captcha_card") {
                        onDispose {
                            CaptchaBoundsRegistry.unregister("ai_lookup_captcha_card")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.2.dp, Color(0xFF94A3B8)),
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                                .onGloballyPositioned { coords ->
                                    val rect = coords.boundsInWindow()
                                    CaptchaBoundsRegistry.register(
                                        key = "ai_lookup_captcha_card",
                                        left = rect.left,
                                        top = rect.top,
                                        right = rect.right,
                                        bottom = rect.bottom
                                    )
                                }
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    pending.syncState == AiSessionSyncState.RECOVERING_SESSION -> Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = JudicialNavy
                                        )
                                        Text(
                                            text = "Re-syncing court session…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.DarkGray,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    isSyncingOrRecovering || isLoadingCaptcha -> Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = JudicialNavy
                                        )
                                        Text(
                                            text = "Syncing court token…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.DarkGray,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    captchaBitmap != null -> Image(
                                        bitmap = captchaBitmap.asImageBitmap(),
                                        contentDescription = "Live eCourts CAPTCHA image",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )

                                    else -> Text(
                                        text = "Tap refresh to load CAPTCHA",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.DarkGray
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onRefreshCaptcha,
                            enabled = !isLoadingCaptcha && !pending.isSubmitting && !isSyncingOrRecovering,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("ai_refresh_lookup_captcha_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh eCourts CAPTCHA"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = captchaInput,
                            onValueChange = { raw -> onCaptchaInputChange(raw.replace(Regex("[\\r\\n]+"), "")) },
                            placeholder = { Text("Type CAPTCHA shown above", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            singleLine = true,
                            enabled = !pending.isSubmitting && !isSyncingOrRecovering,
                            trailingIcon = if (captchaInput.isNotEmpty() && !pending.isSubmitting && !isSyncingOrRecovering) {
                                {
                                    IconButton(
                                        onClick = { onCaptchaInputChange("") },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("ai_clear_captcha_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear CAPTCHA",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else null,
                            shape = RoundedCornerShape(12.dp),
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                capitalization = KeyboardCapitalization.None,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (isSessionReady && !pending.isSubmitting && captchaInput.isNotBlank()) {
                                        onSubmit()
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(captchaFocusRequester)
                                .testTag("ai_inline_captcha_input")
                        )
                        CaptchaPasteSideButton(
                            onPasteText = { pasted -> onCaptchaInputChange(pasted) },
                            enabled = !pending.isSubmitting && !isSyncingOrRecovering,
                            testTagName = "ai_inline_captcha_paste_button"
                        )
                    }

                    if (!pending.errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = pending.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onSubmit,
                        enabled = isSessionReady && !pending.isSubmitting && captchaInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JudicialNavy,
                            contentColor = OnJudicialNavy
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_submit_lookup_captcha_button")
                    ) {
                        if (pending.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = BurnishedGold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (pending.mode == CaseSearchMode.CNR_NUMBER) {
                                    "Fetching Live Case & Order…"
                                } else {
                                    "Searching Live eCourts…"
                                }
                            )
                        } else if (isSyncingOrRecovering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = BurnishedGold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (pending.syncState == AiSessionSyncState.RECOVERING_SESSION) {
                                    "Re-syncing Court Session…"
                                } else {
                                    "Syncing Court Session…"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Icon(
                                imageVector = if (pending.mode == CaseSearchMode.CNR_NUMBER) {
                                    Icons.Filled.AutoAwesome
                                } else {
                                    Icons.Filled.Search
                                },
                                contentDescription = null,
                                tint = BurnishedGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    pending.mode == CaseSearchMode.CNR_NUMBER -> "Fetch Order & Explain"
                                    pending.wantsOrderExplanation -> "Search Cases & Get Order"
                                    else -> "Search Live Cases"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiSessionSyncBadge(
    syncState: AiSessionSyncState,
    statusLabel: String,
    modifier: Modifier = Modifier
) {
    val containerColor = when (syncState) {
        AiSessionSyncState.READY -> EmeraldGrant.copy(alpha = 0.14f)
        AiSessionSyncState.SYNCING_SESSION,
        AiSessionSyncState.RECOVERING_SESSION -> BurnishedGold.copy(alpha = 0.16f)
        AiSessionSyncState.IDLE -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    }
    val borderColor = when (syncState) {
        AiSessionSyncState.READY -> EmeraldGrant.copy(alpha = 0.5f)
        AiSessionSyncState.SYNCING_SESSION,
        AiSessionSyncState.RECOVERING_SESSION -> BurnishedGold.copy(alpha = 0.55f)
        AiSessionSyncState.IDLE -> MaterialTheme.colorScheme.outlineVariant
    }
    val contentColor = when (syncState) {
        AiSessionSyncState.READY -> EmeraldGrant
        AiSessionSyncState.SYNCING_SESSION,
        AiSessionSyncState.RECOVERING_SESSION -> BurnishedGold
        AiSessionSyncState.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val displayText = statusLabel.ifBlank {
        when (syncState) {
            AiSessionSyncState.READY -> "Session Synced • Token Ready"
            AiSessionSyncState.SYNCING_SESSION -> "Syncing court session…"
            AiSessionSyncState.RECOVERING_SESSION -> "Re-syncing court session…"
            AiSessionSyncState.IDLE -> "Session not synced — tap Refresh"
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(0.8.dp, borderColor),
        modifier = modifier.testTag("ai_captcha_session_sync_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (syncState) {
                AiSessionSyncState.READY -> Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = "Court session synced",
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )

                AiSessionSyncState.SYNCING_SESSION,
                AiSessionSyncState.RECOVERING_SESSION -> CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.8.dp,
                    color = contentColor
                )

                AiSessionSyncState.IDLE -> Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Court session needs refresh",
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = displayText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (syncState == AiSessionSyncState.IDLE) FontWeight.Medium else FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AiCaseSearchResultsCardView(
    card: AiCaseSearchResultsCard,
    isAiBusy: Boolean,
    onOpenCaseDetails: (DirectoryCaseRecord) -> Unit,
    onExplainOrder: (DirectoryCaseRecord) -> Unit
) {
    val groupedByEstablishment = remember(card.records, card.courtLabel) {
        val grouped = LinkedHashMap<String, MutableList<DirectoryCaseRecord>>()
        card.records.forEach { rec ->
            val est = rec.courtEstablishment
                .ifBlank { rec.courtHall }
                .ifBlank { card.courtLabel }
                .ifBlank { "Court Establishment" }
            grouped.getOrPut(est) { mutableListOf() }.add(rec)
        }
        grouped.entries.map { it.key to it.value.toList() }
    }

    // Auto-expand when there is a single establishment or <= 6 total cases so Case Details & Order buttons appear right away
    val expandedMap = remember(card.records, groupedByEstablishment) {
        mutableStateMapOf<String, Boolean>().apply {
            if (groupedByEstablishment.size == 1 || card.records.size <= 6) {
                groupedByEstablishment.forEach { (est, _) -> put(est, true) }
            }
        }
    }
    val showAllInGroupMap = remember(card.records) { mutableStateMapOf<String, Boolean>() }
    val allExpanded = groupedByEstablishment.isNotEmpty() &&
        groupedByEstablishment.all { (est, _) -> expandedMap[est] == true }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_case_search_results_card")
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
                        text = "${card.modeTitle} • ${card.records.size} Case${if (card.records.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (card.courtLabel.isNotBlank()) {
                        Text(
                            text = card.courtLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = EmeraldGrant.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, EmeraldGrant.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "No Extra CAPTCHA",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldGrant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Summary strip matching official eCourts Establishments & Cases count
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Establishments with matches: ${groupedByEstablishment.size} • Total cases: ${card.records.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (card.summaryText.isNotBlank()) {
                        Text(
                            text = card.summaryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (groupedByEstablishment.size > 1) {
                    TextButton(
                        onClick = {
                            val next = !allExpanded
                            groupedByEstablishment.forEach { (est, _) -> expandedMap[est] = next }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("ai_results_toggle_all_groups")
                    ) {
                        Text(
                            text = if (allExpanded) "Collapse All" else "Expand All",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text(
                text = "Tap any court establishment below to expand its matching cases.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            groupedByEstablishment.forEachIndexed { groupIdx, (establishmentName, groupRecords) ->
                val isExpanded = expandedMap[establishmentName] == true
                val showAll = showAllInGroupMap[establishmentName] == true
                val visibleInGroup = if (showAll) groupRecords else groupRecords.take(25)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isExpanded) 1.2.dp else 1.dp,
                        color = if (isExpanded) BurnishedGold.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_est_group_$groupIdx")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Tap-to-expand Court Establishment header (minimum 48dp height)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedMap[establishmentName] = !isExpanded }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("ai_est_group_header_$groupIdx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isExpanded) {
                                        BurnishedGold.copy(alpha = 0.2f)
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                    }
                                ) {
                                    Text(
                                        text = "${groupRecords.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isExpanded) BurnishedGold else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "$establishmentName (${groupRecords.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse $establishmentName" else "Expand $establishmentName",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                visibleInGroup.forEachIndexed { itemIdx, record ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ai_search_result_item_${groupIdx}_$itemIdx")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "${itemIdx + 1}.",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = record.caseNumber.ifBlank { record.cnrNumber.ifBlank { "Case #${itemIdx + 1}" } },
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (record.status == CaseStatus.DISPOSED) {
                                                        MaterialTheme.colorScheme.tertiaryContainer
                                                    } else {
                                                        EmeraldGrant.copy(alpha = 0.14f)
                                                    }
                                                ) {
                                                    Text(
                                                        text = record.status.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (record.status == CaseStatus.DISPOSED) {
                                                            MaterialTheme.colorScheme.onTertiaryContainer
                                                        } else {
                                                            EmeraldGrant
                                                        },
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            Text(
                                                text = record.title.ifBlank {
                                                    listOf(record.petitioner, record.respondent)
                                                        .filter { it.isNotBlank() }
                                                        .joinToString(" Vs ")
                                                        .ifBlank { "Official eCourts Case" }
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            val metaLine = buildList {
                                                if (record.cnrNumber.isNotBlank() && record.cnrNumber != record.caseNumber) {
                                                    add("CNR: ${record.cnrNumber}")
                                                }
                                                if (record.nextHearingDate.isNotBlank()) add("Next: ${record.nextHearingDate}")
                                            }.joinToString(" • ")

                                            if (metaLine.isNotBlank()) {
                                                Text(
                                                    text = metaLine,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 2.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { onOpenCaseDetails(record) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("ai_result_details_${groupIdx}_$itemIdx")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.History,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Case Details",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                Button(
                                                    onClick = { onExplainOrder(record) },
                                                    enabled = !isAiBusy,
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = JudicialNavy,
                                                        contentColor = OnJudicialNavy
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("ai_result_order_${groupIdx}_$itemIdx")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.PictureAsPdf,
                                                        contentDescription = null,
                                                        tint = BurnishedGold,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Order & Explain",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (groupRecords.size > visibleInGroup.size) {
                                    TextButton(
                                        onClick = { showAllInGroupMap[establishmentName] = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ai_est_group_show_all_$groupIdx")
                                    ) {
                                        Text(
                                            text = "Show all ${groupRecords.size} cases in $establishmentName",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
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
}
