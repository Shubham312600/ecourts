package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdvocateSearchBy
import com.example.data.CaseSearchMode
import com.example.data.CaseStatusFilter
import com.example.data.CaveatSearchType
import com.example.data.CourtTier
import com.example.data.DirectoryCaseRecord
import com.example.data.FirType
import com.example.data.IndianCourtDirectory
import com.example.data.LivePortalRequest
import com.example.data.LivePortalSection
import com.example.data.PreTrialType
import com.example.data.SyncBadgeTone
import com.example.data.resolveSyncBadgeState
import com.example.ui.components.CourtDropdownSelector
import com.example.ui.components.ECourtsFieldLabel
import com.example.ui.components.ECourtsGoResetRow
import com.example.ui.components.ECourtsHorizontalRadioRow
import com.example.ui.components.ECourtsVerticalRadioGroup
import com.example.ui.components.JudicialCircleIconBadge
import com.example.ui.components.JudicialSubScreenWaveHeader
import com.example.ui.components.JudicialWatermarkBackdrop
import com.example.ui.components.JurisdictionShimmerSkeleton
import com.example.ui.components.LiveCaptchaCard
import com.example.ui.components.PulsingLiveDot
import com.example.ui.components.SearchableDropdownField
import com.example.ui.components.StaggeredEntranceItem
import com.example.ui.components.pressSpringScale
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JudicialNavy
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.OnJudicialNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseStatusScreen(
    courtTier: CourtTier,
    states: List<String>,
    districts: List<String>,
    complexes: List<String>,
    caseTypes: List<String>,
    policeStations: List<String>,
    acts: List<String>,
    selectedState: String,
    selectedDistrict: String,
    selectedComplex: String,
    activeSearchMode: CaseSearchMode?,
    query: String,
    year: String,
    selectedCaseType: String,
    selectedStatusFilter: CaseStatusFilter,
    selectedPoliceStation: String,
    selectedFirType: FirType,
    selectedPreTrialType: PreTrialType,
    selectedAdvocateSearchBy: AdvocateSearchBy,
    advocateDateDisplay: String,
    actSearchText: String,
    selectedActName: String,
    underSection: String,
    selectedCaveatSearchType: CaveatSearchType,
    caveateeText: String,
    validationError: String?,
    liveSyncError: String?,
    lastSyncedTime: String?,
    isLoadingStates: Boolean,
    isLoadingDistricts: Boolean,
    isLoadingComplexes: Boolean,
    isLoadingComplexMetadata: Boolean,
    isSubmitting: Boolean,
    captchaBitmap: Bitmap?,
    captchaInput: String,
    isLoadingCaptcha: Boolean,
    results: List<DirectoryCaseRecord>,
    hasSearched: Boolean,
    onSelectState: (String) -> Unit,
    onSelectDistrict: (String) -> Unit,
    onSelectComplex: (String) -> Unit,
    onOpenMode: (CaseSearchMode) -> Unit,
    onCloseMode: () -> Unit,
    onQueryChange: (String) -> Unit,
    onYearChange: (String) -> Unit,
    onCaseTypeChange: (String) -> Unit,
    onStatusFilterChange: (CaseStatusFilter) -> Unit,
    onPoliceStationChange: (String) -> Unit,
    onFirTypeChange: (FirType) -> Unit,
    onPreTrialTypeChange: (PreTrialType) -> Unit,
    onAdvocateSearchByChange: (AdvocateSearchBy) -> Unit,
    onAdvocateDateChange: (String) -> Unit,
    onActSearchTextChange: (String) -> Unit,
    onSearchLiveActs: (String) -> Unit,
    onActNameChange: (String) -> Unit,
    onUnderSectionChange: (String) -> Unit,
    onCaveatSearchTypeChange: (CaveatSearchType) -> Unit,
    onCaveateeChange: (String) -> Unit,
    onCaptchaInputChange: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    onRefreshLiveJurisdiction: () -> Unit,
    onRetryDropdownSync: () -> Unit,
    onExecuteSearch: () -> Unit,
    onResetForm: () -> Unit,
    onOpenCaseHistory: (DirectoryCaseRecord) -> Unit,
    onSaveCase: (DirectoryCaseRecord) -> Unit,
    onOpenLivePortal: (LivePortalRequest) -> Unit,
    visibleSearchModes: List<CaseSearchMode> = CaseSearchMode.entries,
    isCourtSyncEnabled: Boolean = true,
    onEnableCourtSync: () -> Unit = {},
    onOpenSyncSettings: () -> Unit = {}
) {
    val ecColors = LocalECourtsColors.current
    val isAnySyncing = isLoadingStates || isLoadingDistricts || isLoadingComplexes || isLoadingComplexMetadata

    var showAdvocateDatePicker by remember { mutableStateOf(false) }

    if (showAdvocateDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showAdvocateDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onAdvocateDateChange(picked.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")))
                        }
                        showAdvocateDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showAdvocateDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    val stateLabel = when (courtTier) {
        CourtTier.HIGH_COURT -> "Select High Court"
        CourtTier.SUPREME_COURT -> "Supreme Court"
        CourtTier.DISTRICT_COURT -> "Select State"
    }
    val districtLabel = when (courtTier) {
        CourtTier.HIGH_COURT -> "Select Bench"
        CourtTier.SUPREME_COURT -> "Principal Seat"
        CourtTier.DISTRICT_COURT -> "Select District"
    }

    if (activeSearchMode != null) {
        BackHandler { onCloseMode() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedContent(
            targetState = activeSearchMode,
            transitionSpec = {
                if (targetState != null && initialState == null) {
                    (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(240))) togetherWith
                        (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 6 } + fadeOut(tween(180)))
                } else {
                    (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(240))) togetherWith
                        (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 5 } + fadeOut(tween(180)))
                }
            },
            label = "case_status_mode_transition"
        ) { currentSearchMode ->
        if (currentSearchMode == null) {
            // Mode Selection Grid View over subtle courthouse dome & cyan wave watermark
            Box(modifier = Modifier.fillMaxSize()) {
                JudicialWatermarkBackdrop(
                    showChakra = false,
                    showCourtDome = true,
                    showBottomWave = true
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            JudicialCircleIconBadge(
                                icon = Icons.Filled.Balance,
                                size = 48.dp,
                                iconSize = 26.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Case Status",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                                )
                                val syncBadge = resolveSyncBadgeState(
                                    isSyncing = isAnySyncing,
                                    liveSyncError = liveSyncError,
                                    lastSyncedTime = lastSyncedTime,
                                    isSyncPaused = !isCourtSyncEnabled
                                )
                                val badgeDotColor = when (syncBadge.tone) {
                                    SyncBadgeTone.SYNCING -> RoyalBlue
                                    SyncBadgeTone.SYNCED -> SuccessGreen
                                    SyncBadgeTone.WARNING -> BurnishedGold
                                    SyncBadgeTone.ERROR -> ErrorRed
                                }
                                val badgeTextColor = when (syncBadge.tone) {
                                    SyncBadgeTone.SYNCING -> RoyalBlue
                                    SyncBadgeTone.SYNCED -> ecColors.orderLinkGreen
                                    SyncBadgeTone.WARNING -> BurnishedGold
                                    SyncBadgeTone.ERROR -> ErrorRed
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = if (syncBadge.isRetryable) {
                                        Modifier.clickable(onClick = onRetryDropdownSync)
                                    } else {
                                        Modifier
                                    }
                                ) {
                                    PulsingLiveDot(
                                        color = badgeDotColor,
                                        size = 7.dp
                                    )
                                    Text(
                                        text = syncBadge.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = badgeTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ecColors.cardBorder),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable(enabled = !isAnySyncing, onClick = onRefreshLiveJurisdiction)
                                    .testTag("case_status_sync_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isAnySyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = RoyalBlue
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Sync,
                                            contentDescription = "Re-sync Live Courts",
                                            tint = RoyalBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(ecColors.cardBorder)
                            )

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ecColors.cardBorder),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .clickable {
                                        val section = when (courtTier) {
                                            CourtTier.HIGH_COURT -> LivePortalSection.HIGH_COURT
                                            CourtTier.SUPREME_COURT -> LivePortalSection.SUPREME_COURT
                                            CourtTier.DISTRICT_COURT -> LivePortalSection.CASE_STATUS
                                        }
                                        onOpenLivePortal(
                                            LivePortalRequest(
                                                section = section,
                                                queryHint = "$selectedState • $selectedDistrict"
                                            )
                                        )
                                    }
                                    .testTag("official_portal_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Open Official eCourts Portal",
                                        tint = RoyalBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Portal",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalBlue
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (!isCourtSyncEnabled) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BurnishedGold.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${courtTier.label} live sync is paused in Settings. Enable it to load live dropdowns and run Case Status searches.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = onEnableCourtSync,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Enable Sync Now", fontWeight = FontWeight.ExtraBold, color = RoyalBlue)
                                    }
                                    TextButton(
                                        onClick = onOpenSyncSettings,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Sync Settings", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if ((isLoadingStates && states.isEmpty()) || (isLoadingDistricts && districts.isEmpty())) {
                        JurisdictionShimmerSkeleton(
                            label = when {
                                isLoadingStates && courtTier == CourtTier.HIGH_COURT -> "Syncing official High Courts…"
                                isLoadingStates -> "Syncing official eCourts States…"
                                courtTier == CourtTier.HIGH_COURT -> "Syncing live Benches for $selectedState…"
                                else -> "Syncing live Districts for $selectedState…"
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CourtDropdownSelector(
                            label = stateLabel,
                            selectedValue = selectedState,
                            options = states,
                            onSelect = onSelectState,
                            isLoading = isLoadingStates,
                            emptyStatusMessage = when {
                                !isCourtSyncEnabled -> "${courtTier.label} live sync is paused in Settings."
                                !liveSyncError.isNullOrBlank() -> liveSyncError
                                courtTier == CourtTier.HIGH_COURT -> "Official High Courts list has not loaded yet. Tap Retry Live Sync."
                                else -> "Official eCourts States list has not loaded yet. Tap Retry Live Sync."
                            },
                            onRetryEmpty = if (isCourtSyncEnabled) onRefreshLiveJurisdiction else onEnableCourtSync,
                            modifier = Modifier.weight(1f),
                            testTagName = "case_status_state_dropdown"
                        )
                        CourtDropdownSelector(
                            label = districtLabel,
                            selectedValue = selectedDistrict,
                            options = districts,
                            onSelect = onSelectDistrict,
                            isLoading = isLoadingDistricts,
                            emptyStatusMessage = when {
                                selectedState.isBlank() -> "Please select a State first to load its live Districts from official eCourts."
                                !liveSyncError.isNullOrBlank() -> liveSyncError
                                else -> "Districts for $selectedState did not load yet. Tap Retry Live Sync."
                            },
                            onRetryEmpty = if (selectedState.isNotBlank()) onRetryDropdownSync else null,
                            modifier = Modifier.weight(1f),
                            testTagName = "case_status_district_dropdown"
                        )
                    }

                    if (!liveSyncError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = liveSyncError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onRetryDropdownSync) {
                                    Text("Retry", color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val baseModes = visibleSearchModes.ifEmpty { CaseSearchMode.entries }
                        val modesToShow = if (courtTier == CourtTier.SUPREME_COURT) {
                            baseModes.filter {
                                it in setOf(
                                    CaseSearchMode.CASE_NUMBER,
                                    CaseSearchMode.FILING_NUMBER,
                                    CaseSearchMode.PARTY_NAME,
                                    CaseSearchMode.ADVOCATE,
                                    CaseSearchMode.CNR_NUMBER,
                                    CaseSearchMode.CASE_TYPE,
                                    CaseSearchMode.CAVEAT
                                )
                            }
                        } else {
                            baseModes
                        }
                        itemsIndexed(modesToShow, key = { _, m -> m.name }) { idx, mode ->
                            StaggeredEntranceItem(
                                index = idx,
                                key = "mode_${mode.name}",
                                slideDistancePx = 22f
                            ) {
                                Box(modifier = Modifier.pressSpringScale(0.95f)) {
                                    SearchModeCard(
                                        mode = mode,
                                        onClick = { onOpenMode(mode) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Dedicated Search Form with curved sky-blue wave header
            Column(modifier = Modifier.fillMaxSize()) {
            JudicialSubScreenWaveHeader(
                title = currentSearchMode.formTitle,
                onBack = onCloseMode,
                backButtonTestTag = "case_status_back_button",
                trailingContent = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ecColors.cardBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier.clickable {
                            val section = when (courtTier) {
                                CourtTier.HIGH_COURT -> LivePortalSection.HIGH_COURT
                                CourtTier.SUPREME_COURT -> LivePortalSection.SUPREME_COURT
                                CourtTier.DISTRICT_COURT -> LivePortalSection.CASE_STATUS
                            }
                            val hint = buildLivePortalQueryHint(
                                mode = currentSearchMode,
                                query = query,
                                year = year,
                                selectedCaseType = selectedCaseType,
                                selectedPoliceStation = selectedPoliceStation,
                                selectedActName = selectedActName,
                                underSection = underSection,
                                advocateSearchBy = selectedAdvocateSearchBy,
                                advocateDateDisplay = advocateDateDisplay,
                                district = selectedDistrict
                            )
                            onOpenLivePortal(
                                LivePortalRequest(
                                    section = section,
                                    queryHint = hint
                                )
                            )
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Official Portal",
                                tint = RoyalBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Portal",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = RoyalBlue
                            )
                        }
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Jurisdiction chip bar for quick state/district tweak
                if (currentSearchMode != CaseSearchMode.CNR_NUMBER) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CourtDropdownSelector(
                                label = stateLabel,
                                selectedValue = selectedState,
                                options = states,
                                onSelect = onSelectState,
                                isLoading = isLoadingStates,
                                emptyStatusMessage = liveSyncError ?: "Official eCourts States list has not loaded yet. Tap Retry Live Sync.",
                                onRetryEmpty = onRefreshLiveJurisdiction,
                                modifier = Modifier.weight(1f),
                                testTagName = "form_state_dropdown"
                            )
                            CourtDropdownSelector(
                                label = districtLabel,
                                selectedValue = selectedDistrict,
                                options = districts,
                                onSelect = onSelectDistrict,
                                isLoading = isLoadingDistricts,
                                emptyStatusMessage = when {
                                    selectedState.isBlank() -> "Please select a State first to load its live Districts."
                                    !liveSyncError.isNullOrBlank() -> liveSyncError
                                    else -> "Districts for $selectedState did not load yet. Tap Retry Live Sync."
                                },
                                onRetryEmpty = if (selectedState.isNotBlank()) onRetryDropdownSync else null,
                                modifier = Modifier.weight(1f),
                                testTagName = "form_district_dropdown"
                            )
                        }
                    }

                    // Court Complex* searchable dropdown on all 9 non-CNR forms
                    item {
                        SearchableDropdownField(
                            label = "Court Complex",
                            selectedValue = selectedComplex,
                            placeholder = "Select Court Complex",
                            options = complexes,
                            onSelect = onSelectComplex,
                            required = true,
                            alwaysSearchable = true,
                            isLoading = isLoadingComplexes,
                            emptyStatusMessage = when {
                                selectedState.isBlank() -> "Please select a State and District first."
                                selectedDistrict.isBlank() -> "Please select a District first to load its Court Complexes."
                                !liveSyncError.isNullOrBlank() -> liveSyncError
                                else -> "Court Complexes for $selectedDistrict did not load yet. Tap Retry Live Sync."
                            },
                            onRetryEmpty = if (selectedDistrict.isNotBlank()) onRetryDropdownSync else null,
                            testTagName = "form_court_complex_dropdown"
                        )
                    }
                }

                // Mode-specific fields matching each of the 10 screenshots
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        when (currentSearchMode) {
                            CaseSearchMode.CASE_NUMBER -> {
                                SearchableDropdownField(
                                    label = "Case Type",
                                    selectedValue = selectedCaseType,
                                    placeholder = "Select Case Type",
                                    options = caseTypes,
                                    onSelect = onCaseTypeChange,
                                    required = true,
                                    alwaysSearchable = true,
                                    isLoading = isLoadingComplexMetadata,
                                    emptyStatusMessage = when {
                                        selectedComplex.isBlank() -> "Please select a Court Complex first to load its live Case Types."
                                        !liveSyncError.isNullOrBlank() -> liveSyncError
                                        else -> "Live Case Types for $selectedComplex did not load yet. Tap Retry Live Sync."
                                    },
                                    onRetryEmpty = if (selectedComplex.isNotBlank()) onRetryDropdownSync else null,
                                    testTagName = "case_number_type_dropdown"
                                )
                                ECourtsLabeledTextField(
                                    label = "Case Number",
                                    value = query,
                                    onValueChange = onQueryChange,
                                    placeholder = "Enter case number",
                                    required = true,
                                    testTagName = "case_status_query_input"
                                )
                                ECourtsLabeledTextField(
                                    label = "Year",
                                    value = year,
                                    onValueChange = onYearChange,
                                    placeholder = "Enter year",
                                    required = true,
                                    keyboardType = KeyboardType.Number,
                                    testTagName = "case_status_year_input"
                                )
                            }

                            CaseSearchMode.PARTY_NAME -> {
                                ECourtsLabeledTextField(
                                    label = "Petitioner/Respondent",
                                    value = query,
                                    onValueChange = onQueryChange,
                                    placeholder = "Enter party name",
                                    required = true,
                                    testTagName = "case_status_query_input"
                                )
                                ECourtsLabeledTextField(
                                    label = "Year",
                                    value = year,
                                    onValueChange = onYearChange,
                                    placeholder = "Enter year",
                                    required = true,
                                    keyboardType = KeyboardType.Number,
                                    testTagName = "case_status_year_input"
                                )
                                ECourtsHorizontalRadioRow(
                                    options = listOf(
                                        CaseStatusFilter.PENDING to "Pending",
                                        CaseStatusFilter.DISPOSED to "Disposed",
                                        CaseStatusFilter.BOTH to "Both"
                                    ),
                                    selected = selectedStatusFilter,
                                    onSelect = onStatusFilterChange,
                                    testTagPrefix = "party_status"
                                )
                            }

                            CaseSearchMode.FILING_NUMBER -> {
                                ECourtsLabeledTextField(
                                    label = if (courtTier == CourtTier.SUPREME_COURT) "Diary / Filing Number" else "Filing Number",
                                    value = query,
                                    onValueChange = onQueryChange,
                                    placeholder = if (courtTier == CourtTier.SUPREME_COURT) {
                                        "Enter Diary No. (e.g. 1 or 1/2024 — Instant Lookup)"
                                    } else {
                                        "Enter filing number"
                                    },
                                    required = true,
                                    testTagName = "case_status_query_input"
                                )
                                ECourtsLabeledTextField(
                                    label = "Year",
                                    value = year,
                                    onValueChange = onYearChange,
                                    placeholder = "Enter year",
                                    required = true,
                                    keyboardType = KeyboardType.Number,
                                    testTagName = "case_status_year_input"
                                )
                            }

                            CaseSearchMode.FIR_NUMBER -> {
                                SearchableDropdownField(
                                    label = "Police Station",
                                    selectedValue = selectedPoliceStation,
                                    placeholder = "Select police station",
                                    options = policeStations,
                                    onSelect = onPoliceStationChange,
                                    required = true,
                                    alwaysSearchable = true,
                                    isLoading = isLoadingComplexMetadata,
                                    emptyStatusMessage = when {
                                        selectedComplex.isBlank() -> "Please select a Court Complex first to load its live Police Stations."
                                        !liveSyncError.isNullOrBlank() -> liveSyncError
                                        else -> "Live Police Stations for $selectedComplex did not load yet. Tap Retry Live Sync."
                                    },
                                    onRetryEmpty = if (selectedComplex.isNotBlank()) onRetryDropdownSync else null,
                                    testTagName = "fir_police_station_dropdown"
                                )
                                ECourtsLabeledTextField(
                                    label = "FIR Number",
                                    value = query,
                                    onValueChange = onQueryChange,
                                    placeholder = "Enter FIR number",
                                    required = false,
                                    keyboardType = KeyboardType.Number,
                                    testTagName = "case_status_query_input"
                                )
                                ECourtsLabeledTextField(
                                    label = "Year",
                                    value = year,
                                    onValueChange = onYearChange,
                                    placeholder = "Enter year",
                                    required = true,
                                    keyboardType = KeyboardType.Number,
                                    testTagName = "case_status_year_input"
                                )
                                ECourtsHorizontalRadioRow(
                                    options = listOf(
                                        CaseStatusFilter.PENDING to "Pending",
                                        CaseStatusFilter.DISPOSED to "Disposed",
                                        CaseStatusFilter.BOTH to "Both"
                                    ),
                                    selected = selectedStatusFilter,
                                    onSelect = onStatusFilterChange,
                                    testTagPrefix = "fir_status"
                                )
                            }

                            CaseSearchMode.ADVOCATE -> {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    ECourtsFieldLabel(label = "Search by", required = true)
                                    ECourtsVerticalRadioGroup(
                                        options = listOf(
                                            AdvocateSearchBy.ADVOCATE_NAME to "Advocate Name",
                                            AdvocateSearchBy.BAR_CODE to "Bar Code",
                                            AdvocateSearchBy.DATE_CASE_LIST to "Date Case List"
                                        ),
                                        selected = selectedAdvocateSearchBy,
                                        onSelect = onAdvocateSearchByChange,
                                        testTagPrefix = "advocate_by"
                                    )
                                }

                                if (selectedAdvocateSearchBy == AdvocateSearchBy.DATE_CASE_LIST) {
                                    Column {
                                        ECourtsFieldLabel(label = "Case List Date", required = true)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { showAdvocateDatePicker = true }
                                                .testTag("advocate_date_picker")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = advocateDateDisplay.ifBlank {
                                                        LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
                                                    },
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Icon(
                                                    imageVector = Icons.Filled.CalendarMonth,
                                                    contentDescription = "Select Date",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    ECourtsLabeledTextField(
                                        label = if (courtTier == CourtTier.SUPREME_COURT) {
                                            "AOR Code / Advocate Name"
                                        } else {
                                            selectedAdvocateSearchBy.inputLabel
                                        },
                                        value = query,
                                        onValueChange = onQueryChange,
                                        placeholder = if (courtTier == CourtTier.SUPREME_COURT) {
                                            "Enter AOR Code (e.g. 2217) or Advocate Name"
                                        } else {
                                            selectedAdvocateSearchBy.placeholder
                                        },
                                        required = true,
                                        testTagName = "case_status_query_input"
                                    )
                                }

                                ECourtsHorizontalRadioRow(
                                    options = listOf(
                                        CaseStatusFilter.PENDING to "Pending",
                                        CaseStatusFilter.DISPOSED to "Disposed",
                                        CaseStatusFilter.BOTH to "Both"
                                    ),
                                    selected = selectedStatusFilter,
                                    onSelect = onStatusFilterChange,
                                    testTagPrefix = "advocate_status"
                                )
                            }

                            CaseSearchMode.ACT -> {
                                // Live Search Act input + SEARCH button fetching live Acts from eCourts
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ECourtsFieldLabel(label = "Search Act", required = false)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = actSearchText,
                                            onValueChange = onActSearchTextChange,
                                            placeholder = { Text("Type Act keyword (e.g. IPC, BNS, NI)") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("act_filter_input")
                                        )
                                        Button(
                                            onClick = { onSearchLiveActs(actSearchText.trim()) },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ecColors.cyanAccent,
                                                contentColor = ecColors.onCyanAccent
                                            ),
                                            modifier = Modifier
                                                .height(54.dp)
                                                .testTag("act_filter_search_button")
                                        ) {
                                            Text("SEARCH", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (acts.isNotEmpty()) {
                                        Text(
                                            text = "${acts.size} live Act(s) synced from eCourts",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                SearchableDropdownField(
                                    label = "Search by Act Type",
                                    selectedValue = selectedActName,
                                    placeholder = "Select Act Type",
                                    options = acts,
                                    onSelect = onActNameChange,
                                    required = true,
                                    alwaysSearchable = true,
                                    isLoading = isLoadingComplexMetadata,
                                    emptyStatusMessage = when {
                                        selectedComplex.isBlank() -> "Please select a Court Complex first to load live Acts."
                                        else -> "Live Acts for $selectedComplex did not load yet. Type a keyword above or tap Retry Live Sync."
                                    },
                                    onRetryEmpty = if (selectedComplex.isNotBlank()) onRetryDropdownSync else null,
                                    testTagName = "act_type_dropdown"
                                )

                                ECourtsLabeledTextField(
                                    label = "Under Section",
                                    value = underSection,
                                    onValueChange = onUnderSectionChange,
                                    placeholder = "Under Section (e.g. 483, 138, 318)",
                                    required = false,
                                    testTagName = "act_under_section_input"
                                )

                                ECourtsHorizontalRadioRow(
                                    options = listOf(
                                        CaseStatusFilter.PENDING to "Pending",
                                        CaseStatusFilter.DISPOSED to "Disposed"
                                    ),
                                    selected = if (selectedStatusFilter == CaseStatusFilter.BOTH) CaseStatusFilter.PENDING else selectedStatusFilter,
                                    onSelect = onStatusFilterChange,
                                    testTagPrefix = "act_status"
                                )
                            }

                            CaseSearchMode.CASE_TYPE -> {
                                SearchableDropdownField(
                                    label = "Case Type",
                                    selectedValue = selectedCaseType,
                                    placeholder = "Case Type",
                                    options = caseTypes,
                                    onSelect = onCaseTypeChange,
                                    required = true,
                                    alwaysSearchable = true,
                                    isLoading = isLoadingComplexMetadata,
                                    emptyStatusMessage = when {
                                        selectedComplex.isBlank() -> "Please select a Court Complex first to load its live Case Types."
                                        !liveSyncError.isNullOrBlank() -> liveSyncError
                                        else -> "Live Case Types for $selectedComplex did not load yet. Tap Retry Live Sync."
                                    },
                                    onRetryEmpty = if (selectedComplex.isNotBlank()) onRetryDropdownSync else null,
                                    testTagName = "case_type_only_dropdown"
                                )
                                ECourtsLabeledTextField(
                                    label = "Year",
                                    value = year,
                                    onValueChange = onYearChange,
                                    placeholder = "Enter year",
                                    required = true,
                                    keyboardType = KeyboardType.Number,
                                    testTagName = "case_status_year_input"
                                )
                                ECourtsHorizontalRadioRow(
                                    options = listOf(
                                        CaseStatusFilter.PENDING to "Pending",
                                        CaseStatusFilter.DISPOSED to "Disposed"
                                    ),
                                    selected = if (selectedStatusFilter == CaseStatusFilter.BOTH) CaseStatusFilter.PENDING else selectedStatusFilter,
                                    onSelect = onStatusFilterChange,
                                    testTagPrefix = "case_type_status"
                                )
                            }

                            CaseSearchMode.CAVEAT -> {
                                SearchableDropdownField(
                                    label = "Search",
                                    selectedValue = selectedCaveatSearchType.label,
                                    placeholder = "Anywhere",
                                    options = CaveatSearchType.entries.map { it.label },
                                    onSelect = { label ->
                                        CaveatSearchType.entries.firstOrNull { it.label == label }
                                            ?.let(onCaveatSearchTypeChange)
                                    },
                                    required = true,
                                    alwaysSearchable = false,
                                    testTagName = "caveat_search_mode_dropdown"
                                )
                                ECourtsLabeledTextField(
                                    label = if (selectedCaveatSearchType == CaveatSearchType.CAVEAT_NUMBER) "Caveat Number" else "Caveator",
                                    value = query,
                                    onValueChange = onQueryChange,
                                    placeholder = if (selectedCaveatSearchType == CaveatSearchType.CAVEAT_NUMBER) "Enter caveat number" else "Enter caveator name",
                                    required = true,
                                    testTagName = "case_status_query_input"
                                )
                                ECourtsLabeledTextField(
                                    label = "Caveatee",
                                    value = caveateeText,
                                    onValueChange = onCaveateeChange,
                                    placeholder = "Enter caveatee name",
                                    required = false,
                                    testTagName = "caveat_caveatee_input"
                                )
                            }

                            CaseSearchMode.PRE_TRIAL_APPLICATION -> {
                                SearchableDropdownField(
                                    label = "Police Station",
                                    selectedValue = selectedPoliceStation,
                                    placeholder = "Select police station",
                                    options = policeStations,
                                    onSelect = onPoliceStationChange,
                                    required = true,
                                    alwaysSearchable = true,
                                    isLoading = isLoadingComplexMetadata,
                                    emptyStatusMessage = when {
                                        selectedComplex.isBlank() -> "Please select a Court Complex first to load its live Police Stations."
                                        !liveSyncError.isNullOrBlank() -> liveSyncError
                                        else -> "Live Police Stations for $selectedComplex did not load yet. Tap Retry Live Sync."
                                    },
                                    onRetryEmpty = if (selectedComplex.isNotBlank()) onRetryDropdownSync else null,
                                    testTagName = "pretrial_police_station_dropdown"
                                )
                                SearchableDropdownField(
                                    label = "Select FIR Type",
                                    selectedValue = selectedFirType.label,
                                    placeholder = "Select FIR Type",
                                    options = FirType.entries.map { it.label },
                                    onSelect = { label ->
                                        FirType.entries.firstOrNull { it.label == label }?.let(onFirTypeChange)
                                    },
                                    required = false,
                                    alwaysSearchable = false,
                                    testTagName = "pretrial_fir_type_dropdown"
                                )
                                ECourtsLabeledTextField(
                                    label = "Enter FIR number",
                                    value = query,
                                    onValueChange = onQueryChange,
                                    placeholder = "Enter FIR number",
                                    required = false,
                                    keyboardType = KeyboardType.Number,
                                    testTagName = "case_status_query_input"
                                )
                                ECourtsLabeledTextField(
                                    label = "Year",
                                    value = year,
                                    onValueChange = onYearChange,
                                    placeholder = "Enter year",
                                    required = false,
                                    keyboardType = KeyboardType.Number,
                                    testTagName = "case_status_year_input"
                                )
                                ECourtsHorizontalRadioRow(
                                    options = listOf(
                                        PreTrialType.REMAND to "Remand",
                                        PreTrialType.BAIL to "Bail",
                                        PreTrialType.APPLICATION to "Application"
                                    ),
                                    selected = selectedPreTrialType,
                                    onSelect = onPreTrialTypeChange,
                                    testTagPrefix = "pretrial_type"
                                )
                            }

                            CaseSearchMode.CNR_NUMBER -> {
                                ECourtsLabeledTextField(
                                    label = "CNR Number",
                                    value = query,
                                    onValueChange = onQueryChange,
                                    placeholder = if (courtTier == CourtTier.SUPREME_COURT) {
                                        "Enter 16-char CNR (e.g. SCIN010000012024)"
                                    } else {
                                        "Enter 16-char CNR (e.g. HRPL010105672026)"
                                    },
                                    required = true,
                                    testTagName = "case_status_query_input"
                                )
                            }
                        }

                        LiveCaptchaCard(
                            captchaBitmap = captchaBitmap,
                            captchaInput = captchaInput,
                            isLoadingCaptcha = isLoadingCaptcha,
                            onCaptchaInputChange = onCaptchaInputChange,
                            onRefreshCaptcha = onRefreshCaptcha,
                            testTagPrefix = "case_status_captcha"
                        )

                        if (!validationError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = validationError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        ECourtsGoResetRow(
                            onGo = onExecuteSearch,
                            onReset = onResetForm,
                            isLoading = isSubmitting
                        )
                    }
                }

                // Results Section — Strictly exact matches only (no unrelated directory records)
                val liveQueryHint = buildLivePortalQueryHint(
                    mode = currentSearchMode,
                    query = query,
                    year = year,
                    selectedCaseType = selectedCaseType,
                    selectedPoliceStation = selectedPoliceStation,
                    selectedActName = selectedActName,
                    underSection = underSection,
                    advocateSearchBy = selectedAdvocateSearchBy,
                    advocateDateDisplay = advocateDateDisplay,
                    district = selectedDistrict
                )
                val livePortalSection = when (courtTier) {
                    CourtTier.HIGH_COURT -> LivePortalSection.HIGH_COURT
                    CourtTier.SUPREME_COURT -> LivePortalSection.SUPREME_COURT
                    CourtTier.DISTRICT_COURT -> LivePortalSection.CASE_STATUS
                }

                if (hasSearched) {
                    item {
                        Text(
                            text = "${results.size} Case Record(s) Found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (results.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Gavel,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text(
                                        text = "No matching records returned by eCourts",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Verify your case details or open the embedded official eCourts web portal directly.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Button(
                                        onClick = {
                                            onOpenLivePortal(
                                                LivePortalRequest(
                                                    section = livePortalSection,
                                                    queryHint = liveQueryHint
                                                )
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ecColors.cyanAccent,
                                            contentColor = ecColors.onCyanAccent
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("search_live_govt_portal_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Search Live on Official Govt Portal",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        itemsIndexed(results, key = { idx, record -> "${idx}_${record.cnrNumber}_${record.caseNumber}" }) { idx, record ->
                            StaggeredEntranceItem(
                                index = idx,
                                key = "res_${record.cnrNumber}_${record.caseNumber}_$idx",
                                slideDistancePx = 20f
                            ) {
                                DirectoryCaseResultCard(
                                    record = record,
                                    onOpenHistory = { onOpenCaseHistory(record) },
                                    onSave = { onSaveCase(record) }
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Live Government eCourts Search",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Enter your query and the live CAPTCHA above, then tap GO to fetch real-time case records directly from official Indian Government eCourts servers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        onOpenLivePortal(
                                            LivePortalRequest(
                                                section = livePortalSection,
                                                queryHint = liveQueryHint
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("presearch_live_govt_portal_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Live Govt eCourts Portal")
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

private fun buildLivePortalQueryHint(
    mode: CaseSearchMode,
    query: String,
    year: String,
    selectedCaseType: String,
    selectedPoliceStation: String,
    selectedActName: String,
    underSection: String,
    advocateSearchBy: AdvocateSearchBy,
    advocateDateDisplay: String,
    district: String
): String {
    val q = query.trim()
    val y = year.trim()
    val code = selectedCaseType.substringBefore(" -").trim()
    return when (mode) {
        CaseSearchMode.CASE_NUMBER -> listOf(code, q, y).filter { it.isNotBlank() }.joinToString("/")
        CaseSearchMode.CNR_NUMBER -> q
        CaseSearchMode.PARTY_NAME, CaseSearchMode.FILING_NUMBER, CaseSearchMode.CAVEAT ->
            listOf(q, y).filter { it.isNotBlank() }.joinToString(" ")
        CaseSearchMode.FIR_NUMBER, CaseSearchMode.PRE_TRIAL_APPLICATION ->
            listOf(selectedPoliceStation.takeIf { it.isNotBlank() }?.let { "PS $it" }.orEmpty(), q.takeIf { it.isNotBlank() }?.let { "FIR $it" }.orEmpty(), y)
                .filter { it.isNotBlank() }
                .joinToString(" ")
        CaseSearchMode.ADVOCATE -> if (advocateSearchBy == AdvocateSearchBy.DATE_CASE_LIST) advocateDateDisplay else q
        CaseSearchMode.ACT -> listOf(selectedActName, underSection.trim()).filter { it.isNotBlank() }.joinToString(" Sec ")
        CaseSearchMode.CASE_TYPE -> listOf(code, y).filter { it.isNotBlank() }.joinToString(" ")
    }.ifBlank { district }
}

@Composable
private fun ECourtsLabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    required: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    testTagName: String
) {
    val ecColors = LocalECourtsColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        ECourtsFieldLabel(label = label, required = required)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ecColors.fieldFill,
                unfocusedContainerColor = ecColors.fieldFill,
                focusedBorderColor = RoyalBlue,
                unfocusedBorderColor = ecColors.cardBorder
            ),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTagName)
        )
    }
}

@Composable
private fun SearchModeCard(
    mode: CaseSearchMode,
    onClick: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val icon: ImageVector = when (mode) {
        CaseSearchMode.CASE_NUMBER -> Icons.Filled.Tag
        CaseSearchMode.PARTY_NAME -> Icons.Filled.Person
        CaseSearchMode.FILING_NUMBER -> Icons.Filled.Folder
        CaseSearchMode.FIR_NUMBER -> Icons.Filled.Shield
        CaseSearchMode.ADVOCATE -> Icons.Filled.AccountBalance
        CaseSearchMode.ACT -> Icons.Filled.Description
        CaseSearchMode.CASE_TYPE -> Icons.Filled.Category
        CaseSearchMode.CAVEAT -> Icons.Filled.VerifiedUser
        CaseSearchMode.PRE_TRIAL_APPLICATION -> Icons.AutoMirrored.Filled.Assignment
        CaseSearchMode.CNR_NUMBER -> Icons.Filled.QrCode2
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, ecColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("search_mode_${mode.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            JudicialCircleIconBadge(
                icon = icon,
                size = 52.dp,
                iconSize = 26.dp
            )
            Text(
                text = mode.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = mode.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(ecColors.iconBadgeFill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectoryCaseResultCard(
    record: DirectoryCaseRecord,
    onOpenHistory: () -> Unit,
    onSave: () -> Unit
) {
    val ecColors = LocalECourtsColors.current

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenHistory)
            .testTag("case_result_card_${record.cnrNumber}")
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
                Text(
                    text = record.caseNumber,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ecColors.caseLinkBlue,
                    textDecoration = TextDecoration.Underline
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = record.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = record.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "CNR: ${record.cnrNumber} • ${record.courtComplex}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!record.policeStation.isNullOrBlank() && !record.firNumber.isNullOrBlank()) {
                Text(
                    text = "FIR No. ${record.firNumber}/${record.firYear ?: "2026"} • PS ${record.policeStation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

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
                        text = "Next Hearing: ${IndianCourtDirectory.formatIsoToDisplayDate(record.nextHearingDate).takeIf { record.nextHearingDate.isNotBlank() } ?: "Disposed"} • ${record.stage}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = ecColors.orderLinkGreen
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onSave,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JudicialNavy,
                            contentColor = OnJudicialNavy
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("save_case_${record.cnrNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = "Save to My Cases",
                            tint = BurnishedGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save", style = MaterialTheme.typography.labelMedium)
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "View Case History",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
