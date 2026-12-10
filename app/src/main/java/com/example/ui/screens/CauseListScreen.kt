package com.example.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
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
import com.example.data.GroupedCourtItem
import com.example.data.LivePortalRequest
import com.example.data.LivePortalSection
import com.example.data.SyncBadgeTone
import com.example.data.resolveSyncBadgeState
import com.example.ui.components.CourtDropdownSelector
import com.example.ui.components.ECourtsFieldLabel
import com.example.ui.components.GroupedCourtDropdownField
import com.example.ui.components.JudicialCircleIconBadge
import com.example.ui.components.JudicialGradientButton
import com.example.ui.components.JurisdictionShimmerSkeleton
import com.example.ui.components.LiveCaptchaCard
import com.example.ui.components.SearchableDropdownField
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonDocket
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedDeep
import com.example.ui.theme.GoldAccent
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
fun CauseListScreen(
    courtTier: CourtTier,
    states: List<String>,
    districts: List<String>,
    complexes: List<String>,
    groupedCourts: List<GroupedCourtItem>,
    selectedState: String,
    selectedDistrict: String,
    selectedComplex: String,
    selectedCourtHall: String,
    dateIso: String,
    selectedType: CauseListType?,
    entries: List<CauseListEntry>,
    hasFetched: Boolean,
    inlineSearchQuery: String,
    isLoadingStates: Boolean,
    isLoadingDistricts: Boolean,
    isLoadingComplexes: Boolean,
    isLoadingCourts: Boolean,
    isSubmitting: Boolean,
    captchaBitmap: Bitmap?,
    captchaInput: String,
    isLoadingCaptcha: Boolean,
    liveSyncError: String?,
    lastSyncedTime: String?,
    onSelectState: (String) -> Unit,
    onSelectDistrict: (String) -> Unit,
    onSelectComplex: (String) -> Unit,
    onSelectCourtHall: (String) -> Unit,
    onSelectDate: (String) -> Unit,
    onCaptchaInputChange: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    onRefreshLiveJurisdiction: () -> Unit,
    onRetryDropdownSync: () -> Unit,
    onFetchCauseList: (CauseListType) -> Unit,
    onInlineSearchChange: (String) -> Unit,
    onOpenCaseHistory: (CauseListEntry) -> Unit,
    onSaveEntry: (CauseListEntry) -> Unit,
    onAskAiBrief: () -> Unit,
    onOpenLivePortal: (LivePortalRequest) -> Unit,
    autoSwitchBanner: String? = null,
    smartAutoSwitchEnabled: Boolean = true,
    onDismissAutoSwitchBanner: () -> Unit = {},
    serverTodayIso: String? = null,
    isCourtSyncEnabled: Boolean = true,
    onEnableCourtSync: () -> Unit = {},
    onOpenSyncSettings: () -> Unit = {},
    onSaveCourtShortcut: () -> Unit = {}
) {
    val ecColors = LocalECourtsColors.current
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
                e.respondentAdvocate.contains(q, ignoreCase = true) ||
                e.stageGroup.contains(q, ignoreCase = true) ||
                e.serialNo.toString() == q
        }
    }

    val groupedByStage = remember(filteredEntries) {
        filteredEntries.groupBy { it.stageGroup.ifBlank { it.stage.ifBlank { "Listed Matters" } } }
    }

    val (judgeName, judgeDesignation) = remember(selectedCourtHall) {
        ECourtsReferenceCatalog.parseJudgeNameAndDesignation(selectedCourtHall)
    }

    val isAnySyncing = isLoadingStates || isLoadingDistricts || isLoadingComplexes || isLoadingCourts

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
                            text = "Cause List",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                        )
                        val selectableCourtCount = groupedCourts.count { !it.isHeader }
                        val syncBadge = resolveSyncBadgeState(
                            isSyncing = isAnySyncing,
                            liveSyncError = liveSyncError,
                            lastSyncedTime = lastSyncedTime,
                            requireCourtRoster = true,
                            hasSelectedComplex = selectedComplex.isNotBlank(),
                            selectableCourtCount = selectableCourtCount,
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
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = if (syncBadge.isRetryable) {
                                Modifier.clickable(onClick = onRetryDropdownSync)
                            } else {
                                Modifier
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(badgeDotColor)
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
                        color = GoldAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(40.dp)
                            .clickable(onClick = onSaveCourtShortcut)
                            .testTag("cause_list_pin_shortcut_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = "Save Court & Judge 1-Tap Shortcut",
                                tint = BurnishedGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ecColors.cardBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(40.dp)
                            .clickable(enabled = !isAnySyncing, onClick = onRefreshLiveJurisdiction)
                            .testTag("cause_list_sync_jurisdiction_button")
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
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ecColors.cardBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .clickable {
                                val section = when (courtTier) {
                                    CourtTier.HIGH_COURT -> LivePortalSection.HIGH_COURT
                                    CourtTier.SUPREME_COURT -> LivePortalSection.SUPREME_COURT_CAUSE_LIST
                                    CourtTier.DISTRICT_COURT -> LivePortalSection.CAUSE_LIST
                                }
                                onOpenLivePortal(
                                    LivePortalRequest(
                                        section = section,
                                        queryHint = "$selectedComplex • $judgeName"
                                    )
                                )
                            }
                            .testTag("cause_list_live_portal_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open Official Govt Cause List",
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
        }

        if (!isCourtSyncEnabled) {
            item(key = "cause_list_sync_paused_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BurnishedGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${courtTier.label} live sync is paused in Settings. Enable it to fetch live Cause Lists and court rosters.",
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
            }
        }

        // State & District live cascading dropdown row
        if ((isLoadingStates && states.isEmpty()) || (isLoadingDistricts && districts.isEmpty())) {
            item(key = "cause_list_jurisdiction_shimmer") {
                JurisdictionShimmerSkeleton(
                    label = when {
                        isLoadingStates && courtTier == CourtTier.HIGH_COURT -> "Syncing official High Courts…"
                        isLoadingStates -> "Syncing official eCourts States…"
                        courtTier == CourtTier.HIGH_COURT -> "Syncing live Benches for $selectedState…"
                        else -> "Syncing live Districts for $selectedState…"
                    }
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CourtDropdownSelector(
                    label = when (courtTier) {
                        CourtTier.HIGH_COURT -> "Select High Court"
                        CourtTier.SUPREME_COURT -> "Supreme Court"
                        CourtTier.DISTRICT_COURT -> "Select State"
                    },
                    selectedValue = selectedState,
                    options = states,
                    onSelect = onSelectState,
                    isLoading = isLoadingStates,
                    emptyStatusMessage = when {
                        !isCourtSyncEnabled -> "${courtTier.label} live sync is paused in Settings. Enable sync to load live lists."
                        !liveSyncError.isNullOrBlank() -> liveSyncError
                        courtTier == CourtTier.HIGH_COURT -> "Official High Courts list has not loaded yet. Tap Retry Live Sync."
                        else -> "Official eCourts States list has not loaded yet. Tap Retry Live Sync."
                    },
                    onRetryEmpty = if (isCourtSyncEnabled) onRefreshLiveJurisdiction else onEnableCourtSync,
                    modifier = Modifier.weight(1f),
                    testTagName = "cause_list_state_dropdown"
                )
                CourtDropdownSelector(
                    label = when (courtTier) {
                        CourtTier.HIGH_COURT -> "Select Bench"
                        CourtTier.SUPREME_COURT -> "Principal Seat"
                        CourtTier.DISTRICT_COURT -> "Select District"
                    },
                    selectedValue = selectedDistrict,
                    options = districts,
                    onSelect = onSelectDistrict,
                    isLoading = isLoadingDistricts,
                    emptyStatusMessage = when {
                        !isCourtSyncEnabled -> "${courtTier.label} live sync is paused in Settings. Enable sync to load live lists."
                        selectedState.isBlank() && courtTier == CourtTier.HIGH_COURT -> "Please select a High Court first to load its live Benches."
                        selectedState.isBlank() -> "Please select a State first to load its live Districts from official eCourts."
                        !liveSyncError.isNullOrBlank() -> liveSyncError
                        courtTier == CourtTier.HIGH_COURT -> "Benches for $selectedState did not load yet. Tap Retry Live Sync."
                        else -> "Districts for $selectedState did not load yet. Tap Retry Live Sync."
                    },
                    onRetryEmpty = when {
                        !isCourtSyncEnabled -> onEnableCourtSync
                        selectedState.isNotBlank() -> onRetryDropdownSync
                        else -> null
                    },
                    modifier = Modifier.weight(1f),
                    testTagName = "cause_list_district_dropdown"
                )
            }
        }

        if (!liveSyncError.isNullOrBlank() && !isAnySyncing) {
            item(key = "cause_list_sync_error_banner") {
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
                            Text(
                                text = "Retry",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Court Complex*, Select Court* (Live eCourts Roster), Cause List Date*, Live CAPTCHA, CIVIL | CRIMINAL
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, ecColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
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
                        leadingLabelIcon = Icons.Filled.AccountBalance,
                        testTagName = "cause_list_complex_dropdown"
                    )

                    GroupedCourtDropdownField(
                        label = if (courtTier == CourtTier.SUPREME_COURT) "Select Court Room / Judge" else "Select court",
                        selectedValue = selectedCourtHall,
                        placeholder = if (courtTier == CourtTier.SUPREME_COURT) "All Courts / Hon'ble Judge" else "Select Court / Judge",
                        items = groupedCourts,
                        onSelect = onSelectCourtHall,
                        required = true,
                        isLoading = isLoadingCourts,
                        emptyStatusMessage = when {
                            selectedComplex.isBlank() -> "Please select a Court Complex first to load official live Judges / Courts."
                            !liveSyncError.isNullOrBlank() -> liveSyncError
                            else -> "Courts/Judges for $selectedComplex did not load yet. Tap Retry Live Sync."
                        },
                        onRetryEmpty = if (selectedComplex.isNotBlank()) onRetryDropdownSync else null,
                        leadingLabelIcon = Icons.Filled.Gavel,
                        testTagName = "cause_list_court_dropdown"
                    )

                    Column {
                        ECourtsFieldLabel(
                            label = "Cause List Date",
                            required = true,
                            leadingIcon = Icons.Filled.CalendarMonth
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ecColors.fieldFill,
                            border = BorderStroke(1.dp, ecColors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDatePicker = true }
                                .testTag("cause_list_date_picker")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formattedDisplayDate,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = "Pick Cause List Date",
                                    tint = RoyalBlue
                                )
                            }
                        }
                        val srvIsoClean = serverTodayIso?.trim()?.takeIf { it.isNotBlank() }
                        val isOutsideServerMonth = remember(dateIso, srvIsoClean) {
                            if (srvIsoClean == null) false
                            else runCatching {
                                val req = LocalDate.parse(dateIso, DateTimeFormatter.ISO_LOCAL_DATE)
                                val srv = LocalDate.parse(srvIsoClean, DateTimeFormatter.ISO_LOCAL_DATE)
                                req.isBefore(srv.minusMonths(1)) || req.isAfter(srv.plusMonths(1))
                            }.getOrDefault(false)
                        }
                        if (isOutsideServerMonth && srvIsoClean != null) {
                            val srvDisplay = runCatching {
                                LocalDate.parse(srvIsoClean, DateTimeFormatter.ISO_LOCAL_DATE)
                                    .format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
                            }.getOrDefault(srvIsoClean)
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RoyalBlue.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "eCourts server date is $srvDisplay (±1 month allowed)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { onSelectDate(srvIsoClean) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = "Use $srvDisplay",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = RoyalBlue
                                        )
                                    }
                                }
                            }
                        }
                    }

                    LiveCaptchaCard(
                        captchaBitmap = captchaBitmap,
                        captchaInput = captchaInput,
                        isLoadingCaptcha = isLoadingCaptcha,
                        onCaptchaInputChange = onCaptchaInputChange,
                        onRefreshCaptcha = onRefreshCaptcha,
                        testTagPrefix = "cause_list_captcha"
                    )

                    if (!liveSyncError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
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

                    if (!autoSwitchBanner.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SuccessGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cause_list_auto_switch_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = ecColors.orderLinkGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = autoSwitchBanner,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onDismissAutoSwitchBanner,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Dismiss auto-switch notice",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (smartAutoSwitchEnabled && courtTier == CourtTier.DISTRICT_COURT) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Smart Auto-Switch ON • Auto-matches Civil/Criminal Court Complex & Judge",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        JudicialGradientButton(
                            text = if (courtTier == CourtTier.SUPREME_COURT) "MISC. LIST" else "CIVIL",
                            onClick = { onFetchCauseList(CauseListType.CIVIL) },
                            enabled = !isSubmitting && !isAnySyncing,
                            isLoading = isSubmitting && selectedType == CauseListType.CIVIL,
                            leadingIcon = Icons.Filled.Search,
                            showDividerAfterLeading = false,
                            showTrailingChevron = false,
                            height = 48.dp,
                            cornerRadius = 24.dp,
                            gradientColors = listOf(Color(0xFF0088F5), RoyalBlue, Color(0xFF0746B5)),
                            borderColor = CyanHighlight,
                            testTagName = "cause_list_civil_button",
                            modifier = Modifier.weight(1f)
                        )
                        JudicialGradientButton(
                            text = if (courtTier == CourtTier.SUPREME_COURT) "REGULAR LIST" else "CRIMINAL",
                            onClick = { onFetchCauseList(CauseListType.CRIMINAL) },
                            enabled = !isSubmitting && !isAnySyncing,
                            isLoading = isSubmitting && selectedType == CauseListType.CRIMINAL,
                            leadingIcon = Icons.Filled.Gavel,
                            showDividerAfterLeading = false,
                            showTrailingChevron = false,
                            height = 48.dp,
                            cornerRadius = 24.dp,
                            gradientColors = listOf(ErrorRed, ErrorRedDeep),
                            borderColor = Color(0xFFFF7A85),
                            testTagName = "cause_list_criminal_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (hasFetched) {
            // Live inline search bar + Search icon + Refresh CAPTCHA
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
                            .clickable { onRefreshCaptcha() }
                            .testTag("cause_list_refresh_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh CAPTCHA for Next Fetch",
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
                            text = judgeName.ifBlank { selectedCourtHall },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        if (judgeDesignation.isNotBlank()) {
                            Text(
                                text = judgeDesignation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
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
                                text = "Showing ${filteredEntries.size} of ${entries.size} live case(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (entries.isNotEmpty()) {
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
            }

            // Tabular Stage-Grouped Live Cause List (Sr No | Case Number | Party Name | Advocate Name)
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
                                modifier = Modifier.weight(0.28f)
                            )
                            Text(
                                text = "Party Name",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ecColors.tableHeaderContent,
                                modifier = Modifier.weight(0.35f)
                            )
                            Text(
                                text = "Advocate Name",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ecColors.tableHeaderContent,
                                modifier = Modifier.weight(0.26f)
                            )
                        }

                        if (entries.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No ${selectedType?.label ?: ""} cases are listed on eCourts for this judge on $formattedDisplayDate.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else if (filteredEntries.isEmpty()) {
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
                                                .weight(0.28f)
                                                .padding(end = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = entry.caseNumber,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = ecColors.caseLinkBlue,
                                                textDecoration = TextDecoration.Underline,
                                                modifier = Modifier.testTag("causelist_case_link_${entry.serialNo}")
                                            )
                                            if (entry.nextDateUnderCaseNo.isNotBlank()) {
                                                Text(
                                                    text = "Next: ${entry.nextDateUnderCaseNo}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier
                                                .weight(0.35f)
                                                .padding(end = 4.dp)
                                        )
                                        Column(
                                            modifier = Modifier.weight(0.26f),
                                            horizontalAlignment = Alignment.Start
                                        ) {
                                            val advCombined = listOf(entry.advocate, entry.respondentAdvocate)
                                                .filter { it.isNotBlank() && it != "-" }
                                                .joinToString("\n")
                                                .ifBlank { "-" }
                                            Text(
                                                text = advCombined,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 4,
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
