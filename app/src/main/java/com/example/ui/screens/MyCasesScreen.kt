package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalendarHoliday
import com.example.data.CalendarReminder
import com.example.data.CaseAdvocateExtras
import com.example.data.CaseStatus
import com.example.data.CaseVoiceNote
import com.example.data.DrawerDestination
import com.example.data.MyCasesGroupBy
import com.example.data.MyCasesSubView
import com.example.data.SavedCase
import com.example.data.UiState
import com.example.ui.components.AdvocateCaseToolsSection
import com.example.ui.components.StaggeredEntranceItem
import com.example.ui.components.pressSpringScale
import com.example.ui.components.CaseListShimmerSkeleton
import com.example.ui.components.JudicialCircleIconBadge
import com.example.ui.components.TodaysCommandStrip
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonDocket
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGrant
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.JudicialNavy
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.OnJudicialNavy
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TurquoiseAccent
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun MyCasesScreen(
    casesState: UiState<List<SavedCase>>,
    holidays: List<CalendarHoliday>,
    reminders: List<CalendarReminder> = emptyList(),
    subView: MyCasesSubView,
    groupBy: MyCasesGroupBy,
    selectedCalendarDate: LocalDate,
    displayedMonth: YearMonth,
    searchQuery: String,
    selectedIdsForDelete: Set<String>,
    detailCaseId: String?,
    onSelectSubView: (MyCasesSubView) -> Unit,
    onSelectGroupBy: (MyCasesGroupBy) -> Unit,
    onSelectCalendarDate: (LocalDate) -> Unit,
    onShiftMonth: (Long) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleDeleteSelection: (String) -> Unit,
    onDeleteSelected: () -> Unit,
    onRefreshSync: () -> Unit,
    onOpenAddCase: (String?) -> Unit,
    onOpenAddReminder: (String?, CalendarReminder?) -> Unit = { _, _ -> },
    onToggleReminderCompleted: (String) -> Unit = {},
    onDeleteReminder: (String) -> Unit = {},
    onOpenCaseDetail: (String) -> Unit,
    onCloseCaseDetail: () -> Unit,
    onUpdateCase: (SavedCase, String?, String?, CaseStatus, String?) -> Unit,
    onDeleteSingleCase: (String) -> Unit,
    onAskAiAboutCase: (SavedCase) -> Unit,
    onOpenFullHistory: (SavedCase) -> Unit,
    onMarkHoliday: (dateIso: String, reason: String, courtScope: String?) -> Unit,
    onRemoveHoliday: (dateIso: String) -> Unit,
    caseExtrasById: Map<String, CaseAdvocateExtras> = emptyMap(),
    isBatchRefreshing: Boolean = false,
    onRequestMorningBrief: () -> Unit = {},
    onOpenAdvocateTool: (DrawerDestination) -> Unit = {},
    onSaveCaseExtras: (CaseAdvocateExtras) -> Unit = {},
    onOpenDraftingForCase: (String) -> Unit = {},
    onSummarizeVoiceNoteWithAi: (SavedCase, CaseVoiceNote) -> Unit = { _, _ -> },
    onCreateReminderFromNote: (title: String, dateIso: String, notes: String) -> Unit = { _, _, _ -> },
    onBatchRefreshCases: () -> Unit = {},
    onDismissCaseChangeAlert: (String) -> Unit = {},
    onClearAllChangeAlerts: () -> Unit = {},
    onShareWhatsAppUpdate: (SavedCase) -> Unit = {},
    onPinCaseShortcut: (SavedCase, Boolean) -> Unit = { _, _ -> },
    onShowMessage: (String) -> Unit = {}
) {
    val allCases = (casesState as? UiState.Success)?.data.orEmpty()
    val detailCase = detailCaseId?.let { id -> allCases.firstOrNull { it.id == id } }
    var fabExpanded by remember { mutableStateOf(false) }
    val unreadAlertsCount = remember(caseExtrasById) {
        caseExtrasById.values.count { it.hasUnreadChangeAlert }
    }

    if (detailCase != null) {
        BackHandler { onCloseCaseDetail() }
        val detailExtras = caseExtrasById[detailCase.id] ?: CaseAdvocateExtras(caseId = detailCase.id)
        CaseDetailView(
            savedCase = detailCase,
            extras = detailExtras,
            onBack = onCloseCaseDetail,
            onSaveUpdate = { date, stage, status, notes ->
                onUpdateCase(detailCase, date, stage, status, notes)
            },
            onDelete = { onDeleteSingleCase(detailCase.id) },
            onAskAi = { onAskAiAboutCase(detailCase) },
            onOpenFullHistory = { onOpenFullHistory(detailCase) },
            onSaveExtras = onSaveCaseExtras,
            onOpenDraftingForCase = onOpenDraftingForCase,
            onSummarizeVoiceNoteWithAi = onSummarizeVoiceNoteWithAi,
            onCreateReminderFromNote = onCreateReminderFromNote,
            onDismissChangeAlert = { onDismissCaseChangeAlert(detailCase.id) },
            onPinInAppShortcut = { onPinCaseShortcut(detailCase, false) },
            onPinHomeScreenShortcut = { onPinCaseShortcut(detailCase, true) },
            onShowMessage = onShowMessage
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Toggle Bar: CALENDAR | MY CASES (matching Screen 4 rounded pill toggles)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SubViewToggleButton(
                    selected = subView == MyCasesSubView.CALENDAR,
                    label = "CALENDAR",
                    icon = Icons.Filled.CalendarMonth,
                    onClick = { onSelectSubView(MyCasesSubView.CALENDAR) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("my_cases_calendar_toggle")
                )
                SubViewToggleButton(
                    selected = subView == MyCasesSubView.MY_CASES,
                    label = "MY CASES (${allCases.size})",
                    icon = Icons.Filled.BusinessCenter,
                    onClick = { onSelectSubView(MyCasesSubView.MY_CASES) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("my_cases_list_toggle")
                )
            }

            when (casesState) {
                is UiState.Loading -> {
                    CaseListShimmerSkeleton(modifier = Modifier.fillMaxSize())
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Cloud Sync Error",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = casesState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    if (subView == MyCasesSubView.CALENDAR) {
                        MyCasesCalendarContent(
                            cases = allCases,
                            holidays = holidays,
                            reminders = reminders,
                            caseExtrasById = caseExtrasById,
                            unreadAlertsCount = unreadAlertsCount,
                            selectedDate = selectedCalendarDate,
                            displayedMonth = displayedMonth,
                            onSelectDate = onSelectCalendarDate,
                            onShiftMonth = onShiftMonth,
                            onOpenCase = onOpenCaseDetail,
                            onAddCaseForDate = { date ->
                                onOpenAddCase(date.format(DateTimeFormatter.ISO_LOCAL_DATE))
                            },
                            onAddReminderForDate = { date ->
                                onOpenAddReminder(date.format(DateTimeFormatter.ISO_LOCAL_DATE), null)
                            },
                            onEditReminder = { reminder ->
                                onOpenAddReminder(reminder.dateIso, reminder)
                            },
                            onToggleReminderCompleted = onToggleReminderCompleted,
                            onDeleteReminder = onDeleteReminder,
                            onMarkHoliday = onMarkHoliday,
                            onRemoveHoliday = onRemoveHoliday,
                            onRequestMorningBrief = onRequestMorningBrief,
                            onOpenAdvocateTool = onOpenAdvocateTool,
                            onAskAiAboutCase = onAskAiAboutCase,
                            onShareWhatsAppUpdate = onShareWhatsAppUpdate
                        )
                    } else {
                        MyCasesListContent(
                            cases = allCases,
                            reminders = reminders,
                            caseExtrasById = caseExtrasById,
                            unreadAlertsCount = unreadAlertsCount,
                            isBatchRefreshing = isBatchRefreshing,
                            groupBy = groupBy,
                            searchQuery = searchQuery,
                            selectedIdsForDelete = selectedIdsForDelete,
                            onSelectGroupBy = onSelectGroupBy,
                            onSearchQueryChange = onSearchQueryChange,
                            onToggleDeleteSelection = onToggleDeleteSelection,
                            onDeleteSelected = onDeleteSelected,
                            onRefreshSync = onRefreshSync,
                            onBatchRefreshCases = onBatchRefreshCases,
                            onClearAllChangeAlerts = onClearAllChangeAlerts,
                            onOpenCase = onOpenCaseDetail,
                            onAddReminder = { onOpenAddReminder(null, null) },
                            onEditReminder = { onOpenAddReminder(it.dateIso, it) },
                            onToggleReminderCompleted = onToggleReminderCompleted,
                            onDeleteReminder = onDeleteReminder,
                            onAskAiAboutCase = onAskAiAboutCase,
                            onShareWhatsAppUpdate = onShareWhatsAppUpdate
                        )
                    }
                }
            }
        }

        // Dual-action speed-dial FAB: Add Case + Add Reminder
        val datePrefill = if (subView == MyCasesSubView.CALENDAR) {
            selectedCalendarDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
        } else null
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(visible = fabExpanded) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = DeepJudicialNavy,
                        border = BorderStroke(1.4.dp, CyanHighlight),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .clickable {
                                fabExpanded = false
                                onOpenAddReminder(datePrefill, null)
                            }
                            .testTag("my_cases_add_reminder_fab_option")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AlarmAdd,
                                contentDescription = null,
                                tint = CyanHighlight,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Add Reminder",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = RoyalBlue,
                        border = BorderStroke(1.4.dp, CyanHighlight),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .clickable {
                                fabExpanded = false
                                onOpenAddCase(datePrefill)
                            }
                            .testTag("my_cases_add_case_fab_option")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Gavel,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Add Case",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(60.dp)
                    .shadow(10.dp, CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(RoyalBlue, DeepJudicialNavy)
                        )
                    )
                    .border(2.dp, CyanHighlight, CircleShape)
                    .clickable { fabExpanded = !fabExpanded }
                    .testTag("my_cases_add_fab"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (fabExpanded) Icons.Filled.Close else Icons.Filled.Add,
                    contentDescription = if (fabExpanded) "Close Add Menu" else "Add Case or Reminder",
                    tint = PureWhite,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
private fun SubViewToggleButton(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ecColors = LocalECourtsColors.current
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .shadow(if (selected) 6.dp else 3.dp, shape, clip = false)
            .clip(shape)
            .background(
                if (selected) {
                    Brush.horizontalGradient(
                        colors = listOf(RoyalBlue, DeepJudicialNavy, DeepJudicialNavy)
                    )
                } else {
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surface
                        )
                    )
                }
            )
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) CyanHighlight else ecColors.cardBorder,
                shape = shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) GoldAccent else if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) PureWhite else if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MyCasesCalendarContent(
    cases: List<SavedCase>,
    holidays: List<CalendarHoliday>,
    reminders: List<CalendarReminder>,
    caseExtrasById: Map<String, CaseAdvocateExtras>,
    unreadAlertsCount: Int,
    selectedDate: LocalDate,
    displayedMonth: YearMonth,
    onSelectDate: (LocalDate) -> Unit,
    onShiftMonth: (Long) -> Unit,
    onOpenCase: (String) -> Unit,
    onAddCaseForDate: (LocalDate) -> Unit,
    onAddReminderForDate: (LocalDate) -> Unit,
    onEditReminder: (CalendarReminder) -> Unit,
    onToggleReminderCompleted: (String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onMarkHoliday: (dateIso: String, reason: String, courtScope: String?) -> Unit,
    onRemoveHoliday: (dateIso: String) -> Unit,
    onRequestMorningBrief: () -> Unit,
    onOpenAdvocateTool: (DrawerDestination) -> Unit,
    onAskAiAboutCase: (SavedCase) -> Unit,
    onShareWhatsAppUpdate: (SavedCase) -> Unit
) {
    var showHolidayDialog by remember { mutableStateOf(false) }

    val countsByDate = remember(cases) {
        cases.mapNotNull { it.parsedNextHearingDate }.groupingBy { it }.eachCount()
    }
    val remindersByDate = remember(reminders) {
        reminders.mapNotNull { r -> r.parsedDate?.let { it to r } }.groupBy({ it.first }, { it.second })
    }
    val holidaysByDate = remember(holidays) {
        holidays.mapNotNull { h -> h.parsedDate?.let { it to h } }.toMap()
    }
    val selectedIso = remember(selectedDate) {
        selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
    }
    val selectedHoliday = holidaysByDate[selectedDate]
    val selectedDateCases = remember(cases, selectedIso) {
        cases.filter { it.nextHearingDate == selectedIso }
    }
    val selectedDateReminders = remember(reminders, selectedIso) {
        reminders.filter { it.dateIso == selectedIso }
            .sortedWith(compareBy<CalendarReminder>({ it.isCompleted }, { it.timeText }))
    }
    val pendingRemindersTotal = remember(reminders) { reminders.count { !it.isCompleted } }
    val formattedSelected = selectedDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
    val monthHeader = "${displayedMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${displayedMonth.year}"

    if (showHolidayDialog) {
        MarkHolidayDialog(
            dateIso = selectedIso,
            formattedDate = formattedSelected,
            existingHoliday = selectedHoliday,
            onDismiss = { showHolidayDialog = false },
            onSave = { reason, scope ->
                onMarkHoliday(selectedIso, reason, scope)
                showHolidayDialog = false
            },
            onRemove = {
                onRemoveHoliday(selectedIso)
                showHolidayDialog = false
            }
        )
    }

    val ecColors = LocalECourtsColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Feature 9: Today's Command Strip (At-a-Glance Advocate Docket Hero)
        item(key = "todays_command_strip_item") {
            TodaysCommandStrip(
                savedCases = cases,
                reminders = reminders,
                unreadAlertsCount = unreadAlertsCount,
                onRequestMorningBrief = onRequestMorningBrief,
                onOpenTool = onOpenAdvocateTool
            )
        }

        // Frosted Today's Case List Card Strip + Mark Holiday Pill
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ecColors.cardBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        JudicialCircleIconBadge(
                            icon = Icons.Filled.CalendarMonth,
                            size = 44.dp,
                            iconSize = 23.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (selectedDate == LocalDate.now()) "Today's Case List" else "Selected Date List",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$formattedSelected • ${selectedDateCases.size} hearing(s) • ${selectedDateReminders.size} reminder(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selectedHoliday != null) ErrorRed.copy(alpha = 0.55f) else ecColors.cardBorder
                        ),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .clickable { showHolidayDialog = true }
                            .testTag("calendar_mark_holiday_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (selectedHoliday != null) Icons.Filled.EventBusy else Icons.Filled.EventAvailable,
                                contentDescription = null,
                                tint = if (selectedHoliday != null) ErrorRed else RoyalBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (selectedHoliday != null) "Edit Holiday" else "Mark Holiday",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedHoliday != null) ErrorRed else RoyalBlue,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Interactive Monthly Calendar Card with Deep Blue Gradient Header & Grid Hairlines
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ecColors.cardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Full-width Navy-to-Royal-Blue Gradient Month Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF0077E6), RoyalBlue, DeepJudicialNavy)
                                )
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onShiftMonth(-1) },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("calendar_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous Month",
                                tint = PureWhite,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = monthHeader,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = PureWhite
                        )
                        IconButton(
                            onClick = { onShiftMonth(1) },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("calendar_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next Month",
                                tint = PureWhite,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    // Ice-blue Sun..Sat Weekday Strip
                    val weekdays = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ecColors.iceSurface)
                            .padding(vertical = 10.dp)
                    ) {
                        weekdays.forEach { day ->
                            Text(
                                text = day,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (day == "Sun") ErrorRed else if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    HorizontalDivider(color = ecColors.cardBorderSoft)

                    // Calendar Grid with subtle cell dividers
                    val firstOfMonth = displayedMonth.atDay(1)
                    val startOffset = firstOfMonth.dayOfWeek.value % 7 // Sunday = 0
                    val daysInMonth = displayedMonth.lengthOfMonth()
                    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7
                    val weeksCount = totalCells / 7

                    for (week in 0 until weeksCount) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (dow in 0 until 7) {
                                val cellIndex = week * 7 + dow
                                val dayNumber = cellIndex - startOffset + 1
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1.06f)
                                        .border(0.4.dp, ecColors.cardBorderSoft.copy(alpha = 0.55f))
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (dayNumber in 1..daysInMonth) {
                                        val cellDate = displayedMonth.atDay(dayNumber)
                                        val isSelected = cellDate == selectedDate
                                        val isToday = cellDate == LocalDate.now()
                                        val count = countsByDate[cellDate] ?: 0
                                        val dayReminders = remindersByDate[cellDate].orEmpty()
                                        val hasPendingReminder = dayReminders.any { !it.isCompleted }
                                        val hasOnlyDoneReminders = dayReminders.isNotEmpty() && !hasPendingReminder
                                        val isHoliday = holidaysByDate.containsKey(cellDate)
                                        val cellShape = RoundedCornerShape(12.dp)

                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .then(
                                                    if (isSelected) {
                                                        Modifier
                                                            .shadow(4.dp, cellShape, clip = false)
                                                            .clip(cellShape)
                                                            .background(
                                                                Brush.linearGradient(
                                                                    colors = listOf(RoyalBlue, DeepJudicialNavy)
                                                                )
                                                            )
                                                            .border(1.8.dp, CyanHighlight, cellShape)
                                                    } else {
                                                        Modifier
                                                            .clip(cellShape)
                                                            .background(
                                                                when {
                                                                    isHoliday -> ErrorRed.copy(alpha = 0.14f)
                                                                    isToday -> ecColors.iceSurface
                                                                    else -> Color.Transparent
                                                                }
                                                            )
                                                    }
                                                )
                                                .clickable { onSelectDate(cellDate) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = dayNumber.toString(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = if (isSelected || isToday || isHoliday || dow == 0) FontWeight.Bold else FontWeight.SemiBold,
                                                color = when {
                                                    isSelected -> PureWhite
                                                    isHoliday || dow == 0 -> ErrorRed
                                                    else -> if (ecColors.isDark) PureWhite else DeepJudicialNavy
                                                }
                                            )
                                            if (dayReminders.isNotEmpty()) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(3.dp)
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (hasOnlyDoneReminders) SuccessGreen else TurquoiseAccent
                                                        )
                                                )
                                            }
                                            if (count > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(2.dp)
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFFF5A623)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = count.toString(),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = DeepJudicialNavy
                                                    )
                                                }
                                            }
                                            if (isHoliday) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .padding(bottom = 3.dp)
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) CyanHighlight else ErrorRed)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Legend Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ecColors.iceSurface.copy(alpha = 0.55f))
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF5A623))
                            )
                            Text(
                                text = "Hearings",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(TurquoiseAccent)
                            )
                            Text(
                                text = "Reminders ($pendingRemindersTotal)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(ErrorRed)
                            )
                            Text(
                                text = "Holiday (${holidays.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Court Holiday Reason Banner + Hearing Conflict Warning
        if (selectedHoliday != null) {
            item(key = "holiday_banner_${selectedHoliday.dateIso}") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = CrimsonDocket.copy(alpha = 0.10f)
                    ),
                    border = BorderStroke(1.dp, CrimsonDocket.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_holiday_banner")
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EventBusy,
                                    contentDescription = "Court Holiday",
                                    tint = CrimsonDocket,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Court Holiday — $formattedSelected",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = CrimsonDocket
                                    )
                                    Text(
                                        text = selectedHoliday.reason,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (!selectedHoliday.courtScope.isNullOrBlank()) {
                                        Text(
                                            text = "Court: ${selectedHoliday.courtScope}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = { showHolidayDialog = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("calendar_edit_holiday_icon")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit Holiday",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveHoliday(selectedHoliday.dateIso) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("calendar_remove_holiday_icon")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Remove Holiday",
                                        tint = CrimsonDocket
                                    )
                                }
                            }
                        }

                        if (selectedDateCases.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BurnishedGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calendar_holiday_conflict_warning")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WarningAmber,
                                        contentDescription = "Hearing Conflict Warning",
                                        tint = BurnishedGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Hearing Conflict: ${selectedDateCases.size} saved case(s) scheduled on this holiday. Verify with court registry or update hearing date.",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Reminders Card for Selected Date (with interactive completion checkboxes)
        item(key = "reminders_section_$selectedIso") {
            val doneCount = selectedDateReminders.count { it.isCompleted }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ecColors.cardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calendar_reminders_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            JudicialCircleIconBadge(
                                icon = Icons.Filled.NotificationsActive,
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            Column {
                                Text(
                                    text = "Reminders — $formattedSelected",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                                )
                                Text(
                                    text = if (selectedDateReminders.isEmpty()) {
                                        "No tasks scheduled yet"
                                    } else {
                                        "$doneCount of ${selectedDateReminders.size} completed"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (doneCount == selectedDateReminders.size && selectedDateReminders.isNotEmpty()) {
                                        SuccessGreen
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DeepJudicialNavy,
                            border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onAddReminderForDate(selectedDate) }
                                .testTag("calendar_add_reminder_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AlarmAdd,
                                    contentDescription = null,
                                    tint = CyanHighlight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "+ Reminder",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite
                                )
                            }
                        }
                    }

                    if (selectedDateReminders.isEmpty()) {
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAddReminderForDate(selectedDate) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AlarmAdd,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "+ Add a Custom Reminder with Time & Checkbox",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = RoyalBlue
                            )
                        }
                    } else {
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            selectedDateReminders.forEach { reminder ->
                                CalendarReminderItemRow(
                                    reminder = reminder,
                                    showDateBadge = false,
                                    onToggleComplete = { onToggleReminderCompleted(reminder.id) },
                                    onEdit = { onEditReminder(reminder) },
                                    onDelete = { onDeleteReminder(reminder.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cases scheduled on selected date
        if (selectedDateCases.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            JudicialCircleIconBadge(
                                icon = Icons.Filled.Campaign,
                                size = 44.dp,
                                iconSize = 23.dp
                            )
                            Text(
                                text = "No hearings listed for $formattedSelected",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                            )
                        }
                        HorizontalDivider(color = ecColors.cardBorderSoft)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAddCaseForDate(selectedDate) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "+ Schedule a Case on This Date",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = RoyalBlue
                            )
                        }
                    }
                }
            }
        } else {
            items(selectedDateCases, key = { it.id }) { item ->
                SavedCaseRowCard(
                    savedCase = item,
                    selectable = false,
                    selected = false,
                    hasUnreadUpdate = caseExtrasById[item.id]?.hasUnreadChangeAlert == true,
                    onToggleSelect = {},
                    onClick = { onOpenCase(item.id) },
                    onSwipeWhatsApp = { onShareWhatsAppUpdate(item) },
                    onSwipeAskAi = { onAskAiAboutCase(item) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarReminderItemRow(
    reminder: CalendarReminder,
    showDateBadge: Boolean,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val bgColor = if (reminder.isCompleted) {
        SuccessGreen.copy(alpha = if (ecColors.isDark) 0.16f else 0.08f)
    } else {
        ecColors.iceSurface.copy(alpha = if (ecColors.isDark) 0.45f else 0.72f)
    }
    val borderColor = if (reminder.isCompleted) {
        SuccessGreen.copy(alpha = 0.45f)
    } else {
        ecColors.cardBorder
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onToggleComplete()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val containerColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> SuccessGreen
                SwipeToDismissBoxValue.EndToStart -> CrimsonDocket
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                SwipeToDismissBoxValue.Settled -> Alignment.Center
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(containerColor)
                    .padding(horizontal = 16.dp),
                contentAlignment = alignment
            ) {
                if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (reminder.isCompleted) "Mark Pending" else "Complete",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                    }
                } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Delete",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                    }
                }
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reminder_row_${reminder.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = reminder.isCompleted,
                onCheckedChange = { onToggleComplete() },
                colors = CheckboxDefaults.colors(
                    checkedColor = SuccessGreen,
                    uncheckedColor = RoyalBlue,
                    checkmarkColor = PureWhite
                ),
                modifier = Modifier.testTag("reminder_checkbox_${reminder.id}")
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onToggleComplete)
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (reminder.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else if (ecColors.isDark) {
                        PureWhite
                    } else {
                        DeepJudicialNavy
                    },
                    textDecoration = if (reminder.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccessTime,
                        contentDescription = null,
                        tint = if (reminder.isCompleted) SuccessGreen else RoyalBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = buildString {
                            if (showDateBadge) {
                                append(reminder.dateIso)
                                append(" • ")
                            }
                            append(reminder.formattedTime12h)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (reminder.isCompleted) SuccessGreen else RoyalBlue
                    )
                    if (reminder.isCompleted) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SuccessGreen.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, SuccessGreen.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessGreen,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Completed",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessGreen
                                )
                            }
                        }
                    }
                }
                if (!reminder.notes.isNullOrBlank()) {
                    Text(
                        text = reminder.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit Reminder",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete Reminder",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
    }
}

@Composable
private fun MyCasesListContent(
    cases: List<SavedCase>,
    reminders: List<CalendarReminder>,
    caseExtrasById: Map<String, CaseAdvocateExtras>,
    unreadAlertsCount: Int,
    isBatchRefreshing: Boolean,
    groupBy: MyCasesGroupBy,
    searchQuery: String,
    selectedIdsForDelete: Set<String>,
    onSelectGroupBy: (MyCasesGroupBy) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleDeleteSelection: (String) -> Unit,
    onDeleteSelected: () -> Unit,
    onRefreshSync: () -> Unit,
    onBatchRefreshCases: () -> Unit,
    onClearAllChangeAlerts: () -> Unit,
    onOpenCase: (String) -> Unit,
    onAddReminder: () -> Unit,
    onEditReminder: (CalendarReminder) -> Unit,
    onToggleReminderCompleted: (String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onAskAiAboutCase: (SavedCase) -> Unit,
    onShareWhatsAppUpdate: (SavedCase) -> Unit
) {
    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }
    var remindersExpanded by remember { mutableStateOf(true) }
    val filteredReminders = remember(reminders, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val list = if (q.isBlank()) reminders else reminders.filter { r ->
            r.title.lowercase().contains(q) ||
                (r.notes?.lowercase()?.contains(q) == true) ||
                r.dateIso.contains(q)
        }
        list.sortedWith(compareBy<CalendarReminder>({ it.isCompleted }, { it.dateIso }, { it.timeText }))
    }

    val filtered = remember(cases, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) cases
        else cases.filter { c ->
            c.caseNumber.lowercase().contains(q) ||
                c.title.lowercase().contains(q) ||
                c.district.lowercase().contains(q) ||
                c.state.lowercase().contains(q) ||
                (c.cnrNumber?.lowercase()?.contains(q) == true) ||
                (c.advocate?.lowercase()?.contains(q) == true)
        }
    }

    val grouped: Map<String, List<SavedCase>> = remember<Map<String, List<SavedCase>>>(filtered, groupBy) {
        when (groupBy) {
            MyCasesGroupBy.DATE_WISE -> {
                val map = linkedMapOf<String, List<SavedCase>>()
                filtered.filter { it.nextHearingDate.isNullOrBlank() }.takeIf { it.isNotEmpty() }?.let {
                    map["Undated Cases"] = it
                }
                filtered.mapNotNull { item ->
                    val dateIso = item.nextHearingDate?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    dateIso to item
                }
                    .groupBy({ it.first }, { it.second })
                    .toSortedMap()
                    .forEach { (dateIso, list) ->
                        val label = runCatching {
                            LocalDate.parse(dateIso, DateTimeFormatter.ISO_LOCAL_DATE)
                                .format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
                        }.getOrDefault(dateIso)
                        map[label] = list
                    }
                map.toMap()
            }

            MyCasesGroupBy.DISTRICT_WISE -> {
                filtered.groupBy { "${it.district}, ${it.state}" }.toSortedMap().toMap()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-tabs: DATE WISE | DISTRICT WISE (matching Screenshot 3)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                MyCasesGroupBy.DATE_WISE to "DATE WISE",
                MyCasesGroupBy.DISTRICT_WISE to "DISTRICT WISE"
            ).forEach { (mode, label) ->
                val active = mode == groupBy
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectGroupBy(mode) }
                        .padding(vertical = 8.dp)
                        .testTag("group_${mode.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(if (active) BurnishedGold else Color.Transparent)
                    )
                }
            }
        }

        // Search Row + Search / Trash Delete / Refresh icons (matching Screenshot 3)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Enter text to search") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("my_cases_search_input")
            )
            IconButton(
                onClick = onDeleteSelected,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("my_cases_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete Selected Cases",
                    tint = if (selectedIdsForDelete.isNotEmpty()) CrimsonDocket else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onRefreshSync,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("my_cases_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh Cloud Sync",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Feature 7: Batch "Check All Saved Cases" & Unread Change Alerts Strip
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (unreadAlertsCount > 0) {
                GoldAccent.copy(alpha = 0.14f)
            } else {
                LocalECourtsColors.current.iceSurface.copy(alpha = 0.72f)
            },
            border = BorderStroke(
                1.dp,
                if (unreadAlertsCount > 0) GoldAccent.copy(alpha = 0.65f) else LocalECourtsColors.current.cardBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp)
                .testTag("batch_refresh_alerts_strip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (unreadAlertsCount > 0) {
                            "$unreadAlertsCount Case Update Alert(s)"
                        } else {
                            "Docket Change Monitor (${cases.size} cases)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (unreadAlertsCount > 0) {
                            "Hearing date, stage, or order changed since last check."
                        } else {
                            "Swipe right on a case to WhatsApp client • Swipe left for AI Brief"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (unreadAlertsCount > 0) {
                        TextButton(
                            onClick = onClearAllChangeAlerts,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Mark Read", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        onClick = { if (!isBatchRefreshing) onBatchRefreshCases() },
                        shape = RoundedCornerShape(10.dp),
                        color = DeepJudicialNavy,
                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.75f)),
                        modifier = Modifier.testTag("batch_refresh_all_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isBatchRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = CyanHighlight
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Sync,
                                    contentDescription = null,
                                    tint = CyanHighlight,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = if (isBatchRefreshing) "Checking…" else "Refresh All",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            )
                        }
                    }
                }
            }
        }

        if (grouped.isEmpty() && filteredReminders.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.BusinessCenter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No saved cases or reminders yet",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Tap + to add a Case or Reminder, save from Case Status / Cause List, or ask the AI tab to add one for you.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (filteredReminders.isNotEmpty()) {
                    val pendingCount = filteredReminders.count { !it.isCompleted }
                    item(key = "header_all_reminders") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DeepJudicialNavy,
                            border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { remindersExpanded = !remindersExpanded }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = CyanHighlight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "My Reminders ($pendingCount pending / ${filteredReminders.size} total)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = onAddReminder,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text("+ Add", color = CyanHighlight, fontWeight = FontWeight.Bold)
                                    }
                                    Icon(
                                        imageVector = if (remindersExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = PureWhite
                                    )
                                }
                            }
                        }
                    }
                    if (remindersExpanded) {
                        itemsIndexed(filteredReminders, key = { _, it -> "list_rem_${it.id}" }) { idx, reminder ->
                            StaggeredEntranceItem(
                                index = idx,
                                key = "rem_anim_${reminder.id}",
                                slideDistancePx = 16f
                            ) {
                                CalendarReminderItemRow(
                                    reminder = reminder,
                                    showDateBadge = true,
                                    onToggleComplete = { onToggleReminderCompleted(reminder.id) },
                                    onEdit = { onEditReminder(reminder) },
                                    onDelete = { onDeleteReminder(reminder.id) }
                                )
                            }
                        }
                    }
                }

                grouped.forEach { (sectionTitle, sectionCases) ->
                    val isExpanded = expandedSections[sectionTitle] ?: true
                    item(key = "header_$sectionTitle") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressSpringScale(0.98f)
                                .clickable { expandedSections[sectionTitle] = !isExpanded }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$sectionTitle (${sectionCases.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Icon(
                                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    if (isExpanded) {
                        itemsIndexed(sectionCases, key = { _, it -> it.id }) { idx, item ->
                            StaggeredEntranceItem(
                                index = idx,
                                key = "case_anim_${item.id}",
                                slideDistancePx = 18f
                            ) {
                                SavedCaseRowCard(
                                    savedCase = item,
                                    selectable = true,
                                    selected = selectedIdsForDelete.contains(item.id),
                                    hasUnreadUpdate = caseExtrasById[item.id]?.hasUnreadChangeAlert == true,
                                    onToggleSelect = { onToggleDeleteSelection(item.id) },
                                    onClick = { onOpenCase(item.id) },
                                    onSwipeWhatsApp = { onShareWhatsAppUpdate(item) },
                                    onSwipeAskAi = { onAskAiAboutCase(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedCaseRowCard(
    savedCase: SavedCase,
    selectable: Boolean,
    selected: Boolean,
    hasUnreadUpdate: Boolean = false,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
    onSwipeWhatsApp: () -> Unit = {},
    onSwipeAskAi: () -> Unit = {}
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onSwipeWhatsApp()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onSwipeAskAi()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val containerColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> SuccessGreen
                SwipeToDismissBoxValue.EndToStart -> DeepJudicialNavy
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                SwipeToDismissBoxValue.Settled -> Alignment.Center
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(containerColor)
                    .padding(horizontal = 16.dp),
                contentAlignment = alignment
            ) {
                if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                        Text(
                            text = "WhatsApp Client",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                    }
                } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Ask AI Brief",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent
                        )
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
                width = if (selected || hasUnreadUpdate) 1.5.dp else 1.dp,
                color = when {
                    selected -> CrimsonDocket
                    hasUnreadUpdate -> GoldAccent
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .testTag("saved_case_card_${savedCase.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectable) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onToggleSelect() }
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = savedCase.caseNumber,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasUnreadUpdate) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GoldAccent
                                ) {
                                    Text(
                                        text = "UPDATED",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = DeepJudicialNavy,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (savedCase.statusEnum == CaseStatus.DISPOSED) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            ) {
                                Text(
                                    text = savedCase.statusEnum.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = savedCase.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${savedCase.district}, ${savedCase.state} • ${savedCase.nextHearingDate ?: "Undated"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!savedCase.stage.isNullOrBlank()) {
                        Text(
                            text = savedCase.stage,
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldGrant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CaseDetailView(
    savedCase: SavedCase,
    extras: CaseAdvocateExtras,
    onBack: () -> Unit,
    onSaveUpdate: (String?, String?, CaseStatus, String?) -> Unit,
    onDelete: () -> Unit,
    onAskAi: () -> Unit,
    onOpenFullHistory: () -> Unit,
    onSaveExtras: (CaseAdvocateExtras) -> Unit,
    onOpenDraftingForCase: (String) -> Unit,
    onSummarizeVoiceNoteWithAi: (SavedCase, CaseVoiceNote) -> Unit,
    onCreateReminderFromNote: (title: String, dateIso: String, notes: String) -> Unit,
    onDismissChangeAlert: () -> Unit,
    onPinInAppShortcut: () -> Unit = {},
    onPinHomeScreenShortcut: () -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    var nextHearing by remember(savedCase.id) { mutableStateOf(savedCase.nextHearingDate.orEmpty()) }
    var stage by remember(savedCase.id) { mutableStateOf(savedCase.stage.orEmpty()) }
    var notes by remember(savedCase.id) { mutableStateOf(savedCase.notes.orEmpty()) }
    var status by remember(savedCase.id) { mutableStateOf(savedCase.statusEnum) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to My Cases")
                }
                Text(
                    text = savedCase.caseNumber,
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            OutlinedButton(onClick = onAskAi, shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI Brief")
            }
        }

        if (extras.hasUnreadChangeAlert && !extras.changeAlertSummary.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GoldAccent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, GoldAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Case Update Detected",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = extras.changeAlertSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onDismissChangeAlert) {
                        Text("Dismiss", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = savedCase.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${savedCase.tierEnum.label} • ${savedCase.state}, ${savedCase.district}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                savedCase.cnrNumber?.let {
                    Text(text = "CNR: $it", style = MaterialTheme.typography.labelSmall)
                }
                savedCase.courtComplex?.let {
                    Text(text = "Court Complex: $it", style = MaterialTheme.typography.bodySmall)
                }
                savedCase.advocate?.let {
                    Text(text = "Advocate: $it", style = MaterialTheme.typography.bodySmall)
                }
                savedCase.actSection?.let {
                    Text(text = "Act / Section: $it", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onOpenFullHistory,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("open_full_case_history_button")
                ) {
                    Text("View Full 9-Section Case History, Orders & QR")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPinInAppShortcut,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("pin_case_in_app_shortcut_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Pin Shortcut", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onPinHomeScreenShortcut,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("pin_case_home_screen_shortcut_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.AddToHomeScreen,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Home Screen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Editable Fields
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Update Hearing & Notes", style = MaterialTheme.typography.titleMedium)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CaseStatus.entries.forEach { option ->
                        val active = status == option
                        OutlinedButton(
                            onClick = { status = option },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) JudicialNavy else Color.Transparent,
                                contentColor = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(option.label)
                        }
                    }
                }

                OutlinedTextField(
                    value = nextHearing,
                    onValueChange = { nextHearing = it },
                    label = { Text("Next Hearing Date (YYYY-MM-DD)") },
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
                    label = { Text("Personal Notes") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonDocket),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete")
                    }
                    Button(
                        onClick = {
                            onSaveUpdate(
                                nextHearing.trim().takeIf { it.isNotEmpty() },
                                stage.trim().takeIf { it.isNotEmpty() },
                                status,
                                notes.trim().takeIf { it.isNotEmpty() }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JudicialNavy,
                            contentColor = OnJudicialNavy
                        ),
                        modifier = Modifier.weight(1f).testTag("save_case_detail_button")
                    ) {
                        Text("Save Changes")
                    }
                }
            }
        }

        // Features 3 & 5: Client Details + WhatsApp Update + Fee Ledger + Post-Hearing Voice Diary
        AdvocateCaseToolsSection(
            savedCase = savedCase,
            extras = extras,
            onSaveExtras = onSaveExtras,
            onOpenDraftingForCase = onOpenDraftingForCase,
            onSummarizeVoiceNoteWithAi = onSummarizeVoiceNoteWithAi,
            onCreateReminderFromNote = onCreateReminderFromNote,
            onShowMessage = onShowMessage
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun MarkHolidayDialog(
    dateIso: String,
    formattedDate: String,
    existingHoliday: CalendarHoliday?,
    onDismiss: () -> Unit,
    onSave: (reason: String, courtScope: String?) -> Unit,
    onRemove: () -> Unit
) {
    var reason by remember(existingHoliday, dateIso) {
        mutableStateOf(existingHoliday?.reason.orEmpty())
    }
    var courtScope by remember(existingHoliday, dateIso) {
        mutableStateOf(existingHoliday?.courtScope.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingHoliday != null) "Edit Court Holiday" else "Mark Court Holiday",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Date: $formattedDate ($dateIso)",
                    style = MaterialTheme.typography.labelLarge,
                    color = CrimsonDocket
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(200) },
                    label = { Text("Holiday Reason *") },
                    placeholder = { Text("e.g. Holi, Summer Vacation, Bar Resolution") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("holiday_reason_input")
                )
                OutlinedTextField(
                    value = courtScope,
                    onValueChange = { courtScope = it.take(120) },
                    label = { Text("Court Scope (Optional)") },
                    placeholder = { Text("e.g. Palwal District Court or All Courts") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("holiday_scope_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanReason = reason.trim()
                    if (cleanReason.isNotBlank()) {
                        onSave(cleanReason, courtScope.trim().takeIf { it.isNotBlank() })
                    }
                },
                enabled = reason.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = JudicialNavy,
                    contentColor = OnJudicialNavy
                ),
                modifier = Modifier.testTag("holiday_save_button")
            ) {
                Text("Save Holiday")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (existingHoliday != null) {
                    TextButton(
                        onClick = onRemove,
                        colors = ButtonDefaults.textButtonColors(contentColor = CrimsonDocket),
                        modifier = Modifier.testTag("holiday_delete_button")
                    ) {
                        Text("Remove")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

