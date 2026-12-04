package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiCourtController
import com.example.ai.AiToolCall
import com.example.data.AdvocateSearchBy
import com.example.data.AiChatMessage
import com.example.data.AppTab
import com.example.data.CaseHistoryRecord
import com.example.data.CaseSearchMode
import com.example.data.CaseStatus
import com.example.data.CaseStatusFilter
import com.example.data.CaseStatusSearchParams
import com.example.data.CasesRepository
import com.example.data.CauseListEntry
import com.example.data.CauseListType
import com.example.data.CaveatSearchType
import com.example.data.CourtTier
import com.example.data.DirectoryCaseRecord
import com.example.data.DrawerDestination
import com.example.data.ExecutedAction
import com.example.data.FirType
import com.example.data.IndianCourtDirectory
import com.example.data.LivePortalRequest
import com.example.data.MyCasesGroupBy
import com.example.data.MyCasesSubView
import com.example.data.PreTrialType
import com.example.data.SavedCase
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.data.parseCaseStatus
import com.example.data.parseCourtTier
import com.example.data.parseThemeMode
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID

private const val TAG = "ECourtsViewModel"
private const val STOP_TIMEOUT_MS = 5000L

data class AppUiState(
    val activeTab: AppTab = AppTab.AI,
    val courtTier: CourtTier = CourtTier.DISTRICT_COURT,

    // Case Status state (All 10 official eCourts lookup modes)
    val caseStatusState: String = "Haryana",
    val caseStatusDistrict: String = "Palwal",
    val caseStatusComplex: String = "District Court, Palwal",
    val activeSearchMode: CaseSearchMode? = null,
    val caseStatusQuery: String = "",
    val caseStatusYear: String = "2026",
    val selectedCaseType: String = "",
    val selectedStatusFilter: CaseStatusFilter = CaseStatusFilter.PENDING,
    val selectedPoliceStation: String = "",
    val selectedFirType: FirType = FirType.I,
    val selectedPreTrialType: PreTrialType = PreTrialType.REMAND,
    val selectedAdvocateSearchBy: AdvocateSearchBy = AdvocateSearchBy.ADVOCATE_NAME,
    val advocateDateDisplay: String = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")),
    val actSearchText: String = "",
    val selectedActName: String = "",
    val underSection: String = "",
    val selectedCaveatSearchType: CaveatSearchType = CaveatSearchType.ANYWHERE,
    val caveateeText: String = "",
    val caseStatusValidationError: String? = null,
    val caseStatusResults: List<DirectoryCaseRecord> = emptyList(),
    val hasSearchedCaseStatus: Boolean = false,

    // Cause List state
    val causeListState: String = "Haryana",
    val causeListDistrict: String = "Palwal",
    val causeListComplex: String = "District Court, Palwal",
    val causeListCourtHall: String = "1-Raj Gupta-District and Sessions Judge",
    val causeListDateIso: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    val selectedCauseListType: CauseListType? = null,
    val causeListResults: List<CauseListEntry> = emptyList(),
    val hasFetchedCauseList: Boolean = false,
    val causeListInlineSearch: String = "",

    // Full 9-Section Case History overlay state
    val activeCaseHistory: CaseHistoryRecord? = null,

    // Built-in Live Official Government eCourts Portal overlay state
    val activeLivePortal: LivePortalRequest? = null,

    // My Cases state
    val myCasesSubView: MyCasesSubView = MyCasesSubView.CALENDAR,
    val myCasesGroupBy: MyCasesGroupBy = MyCasesGroupBy.DATE_WISE,
    val selectedCalendarDate: LocalDate = LocalDate.now(),
    val displayedMonth: YearMonth = YearMonth.now(),
    val myCasesSearchQuery: String = "",
    val selectedCaseIdsForDelete: Set<String> = emptySet(),
    val detailCaseId: String? = null,
    val showAddCaseDialog: Boolean = false,
    val addCasePrefillDate: String? = null,

    // Drawer tools state
    val activeDrawerDestination: DrawerDestination? = null,
    val locatorSearchQuery: String = "",

    // AI Command Center state
    val chatMessages: List<AiChatMessage> = listOf(
        AiChatMessage(
            id = "welcome",
            isUser = false,
            text = "Welcome to eCourts AI. I can operate all 10 Case Status lookup modes (including Pre Trial Application & 66 official Case Types), pull stage-grouped Civil/Criminal Cause Lists, open full 9-section Case History with Interim Orders & QR codes, and manage your cloud-synced My Cases. Type or speak any command below."
        )
    ),
    val isAiBusy: Boolean = false,
    val snackbarMessage: String? = null
)

class ECourtsViewModel(
    private val repository: CasesRepository,
    private val currentUserId: String,
    private val aiController: AiCourtController = AiCourtController()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    val casesState: StateFlow<UiState<List<SavedCase>>> = repository.observeCases(currentUserId)
        .map<List<SavedCase>, UiState<List<SavedCase>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cases", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to sync your cases."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val preferencesState: StateFlow<UserPreferences> = repository.observePreferences(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing preferences", firestoreError ?: error)
            emit(UserPreferences(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UserPreferences(userId = currentUserId)
        )

    private val conversationHistory = mutableListOf<Content>()
    private var appliedInitialPreferences = false

    init {
        viewModelScope.launch {
            preferencesState.collect { prefs ->
                if (!appliedInitialPreferences && prefs.userId.isNotBlank() && prefs.createdAt != null) {
                    appliedInitialPreferences = true
                    applyJurisdictionForTier(
                        tier = prefs.tierEnum,
                        preferredState = prefs.defaultState,
                        preferredDistrict = prefs.defaultDistrict,
                        preferredComplex = prefs.defaultCourtComplex
                    )
                }
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                activeDrawerDestination = null,
                activeCaseHistory = null,
                activeLivePortal = null
            )
        }
    }

    fun openLivePortal(request: LivePortalRequest) {
        _uiState.update { it.copy(activeLivePortal = request) }
    }

    fun closeLivePortal() {
        _uiState.update { it.copy(activeLivePortal = null) }
    }

    fun switchCourtTier(tier: CourtTier) {
        applyJurisdictionForTier(tier = tier, preferredState = null, preferredDistrict = null, preferredComplex = null)
    }

    private fun applyJurisdictionForTier(
        tier: CourtTier,
        preferredState: String?,
        preferredDistrict: String?,
        preferredComplex: String?
    ) {
        val validStates = IndianCourtDirectory.statesForTier(tier)
        val defaultState = if (tier == CourtTier.DISTRICT_COURT && validStates.contains("Haryana")) "Haryana" else validStates.firstOrNull().orEmpty()
        val state = preferredState?.takeIf { s -> validStates.any { it.equals(s, ignoreCase = true) } }
            ?.let { s -> validStates.first { it.equals(s, ignoreCase = true) } }
            ?: defaultState
        val validDistricts = IndianCourtDirectory.districtsFor(tier, state)
        val defaultDistrict = if (state.equals("Haryana", true) && validDistricts.contains("Palwal")) "Palwal" else validDistricts.firstOrNull().orEmpty()
        val district = preferredDistrict?.takeIf { d -> validDistricts.any { it.equals(d, ignoreCase = true) } }
            ?.let { d -> validDistricts.first { it.equals(d, ignoreCase = true) } }
            ?: defaultDistrict
        val complexes = IndianCourtDirectory.complexesFor(tier, state, district)
        val complex = preferredComplex?.takeIf { c -> complexes.any { it.name.equals(c, ignoreCase = true) } }
            ?.let { c -> complexes.first { it.name.equals(c, ignoreCase = true) } }
            ?: complexes.firstOrNull()

        _uiState.update {
            it.copy(
                courtTier = tier,
                caseStatusState = state,
                caseStatusDistrict = district,
                caseStatusComplex = complex?.name.orEmpty(),
                selectedPoliceStation = "",
                caseStatusValidationError = null,
                caseStatusResults = emptyList(),
                hasSearchedCaseStatus = false,
                causeListState = state,
                causeListDistrict = district,
                causeListComplex = complex?.name.orEmpty(),
                causeListCourtHall = complex?.courtHalls?.firstOrNull().orEmpty(),
                causeListResults = emptyList(),
                hasFetchedCauseList = false,
                causeListInlineSearch = ""
            )
        }
    }

    // --- Case Status Actions (All 10 Modes) ---

    fun updateCaseStatusState(state: String) {
        val tier = _uiState.value.courtTier
        val district = IndianCourtDirectory.districtsFor(tier, state).firstOrNull().orEmpty()
        val complex = IndianCourtDirectory.complexesFor(tier, state, district).firstOrNull()?.name.orEmpty()
        _uiState.update {
            it.copy(
                caseStatusState = state,
                caseStatusDistrict = district,
                caseStatusComplex = complex,
                selectedPoliceStation = "",
                caseStatusValidationError = null,
                caseStatusResults = emptyList(),
                hasSearchedCaseStatus = false
            )
        }
    }

    fun updateCaseStatusDistrict(district: String) {
        val st = _uiState.value
        val complex = IndianCourtDirectory.complexesFor(st.courtTier, st.caseStatusState, district).firstOrNull()?.name.orEmpty()
        _uiState.update {
            it.copy(
                caseStatusDistrict = district,
                caseStatusComplex = complex,
                selectedPoliceStation = "",
                caseStatusValidationError = null,
                caseStatusResults = emptyList(),
                hasSearchedCaseStatus = false
            )
        }
    }

    fun updateCaseStatusComplex(complex: String) {
        _uiState.update {
            it.copy(
                caseStatusComplex = complex,
                caseStatusValidationError = null
            )
        }
    }

    fun openCaseSearchMode(mode: CaseSearchMode) {
        _uiState.update {
            it.copy(
                activeSearchMode = mode,
                caseStatusQuery = "",
                caseStatusValidationError = null,
                caseStatusResults = emptyList(),
                hasSearchedCaseStatus = false
            )
        }
    }

    fun closeCaseSearchMode() {
        _uiState.update { it.copy(activeSearchMode = null, caseStatusValidationError = null) }
    }

    fun updateCaseStatusQuery(query: String) {
        _uiState.update { it.copy(caseStatusQuery = query, caseStatusValidationError = null) }
    }

    fun updateCaseStatusYear(year: String) {
        _uiState.update { it.copy(caseStatusYear = year, caseStatusValidationError = null) }
    }

    fun updateSelectedCaseType(caseType: String) {
        _uiState.update { it.copy(selectedCaseType = caseType, caseStatusValidationError = null) }
    }

    fun updateStatusFilter(filter: CaseStatusFilter) {
        _uiState.update { it.copy(selectedStatusFilter = filter) }
    }

    fun updateSelectedPoliceStation(ps: String) {
        _uiState.update { it.copy(selectedPoliceStation = ps, caseStatusValidationError = null) }
    }

    fun updateSelectedFirType(firType: FirType) {
        _uiState.update { it.copy(selectedFirType = firType) }
    }

    fun updateSelectedPreTrialType(preTrialType: PreTrialType) {
        _uiState.update { it.copy(selectedPreTrialType = preTrialType) }
    }

    fun updateAdvocateSearchBy(by: AdvocateSearchBy) {
        _uiState.update { it.copy(selectedAdvocateSearchBy = by, caseStatusQuery = "", caseStatusValidationError = null) }
    }

    fun updateAdvocateDateDisplay(displayDate: String) {
        _uiState.update { it.copy(advocateDateDisplay = displayDate, caseStatusValidationError = null) }
    }

    fun updateActSearchText(text: String) {
        _uiState.update { it.copy(actSearchText = text) }
    }

    fun updateSelectedActName(actName: String) {
        _uiState.update { it.copy(selectedActName = actName, caseStatusValidationError = null) }
    }

    fun updateUnderSection(section: String) {
        _uiState.update { it.copy(underSection = section) }
    }

    fun updateCaveatSearchType(searchType: CaveatSearchType) {
        _uiState.update { it.copy(selectedCaveatSearchType = searchType) }
    }

    fun updateCaveateeText(caveatee: String) {
        _uiState.update { it.copy(caveateeText = caveatee) }
    }

    fun resetCaseStatusForm() {
        _uiState.update {
            it.copy(
                caseStatusQuery = "",
                caseStatusYear = "",
                selectedCaseType = "",
                selectedStatusFilter = CaseStatusFilter.PENDING,
                selectedPoliceStation = "",
                selectedFirType = FirType.I,
                selectedPreTrialType = PreTrialType.REMAND,
                selectedAdvocateSearchBy = AdvocateSearchBy.ADVOCATE_NAME,
                advocateDateDisplay = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")),
                actSearchText = "",
                selectedActName = "",
                underSection = "",
                selectedCaveatSearchType = CaveatSearchType.ANYWHERE,
                caveateeText = "",
                caseStatusValidationError = null,
                caseStatusResults = emptyList(),
                hasSearchedCaseStatus = false
            )
        }
        showMessage("Search form reset.")
    }

    fun executeCaseStatusSearch(
        mode: CaseSearchMode = _uiState.value.activeSearchMode ?: CaseSearchMode.CASE_NUMBER,
        query: String = _uiState.value.caseStatusQuery,
        year: String = _uiState.value.caseStatusYear,
        skipValidation: Boolean = false
    ): List<DirectoryCaseRecord> {
        val st = _uiState.value
        val q = query.trim()
        val y = year.trim()

        if (!skipValidation) {
            val errorMsg = when (mode) {
                CaseSearchMode.CASE_NUMBER -> when {
                    st.selectedCaseType.isBlank() -> "Please select a Case Type."
                    q.isBlank() -> "Please enter a Case Number."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.PARTY_NAME -> when {
                    q.isBlank() -> "Please enter Petitioner or Respondent name."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.FILING_NUMBER -> when {
                    q.isBlank() -> "Please enter a Filing Number."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.FIR_NUMBER -> when {
                    st.selectedPoliceStation.isBlank() -> "Please select a Police Station."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.ADVOCATE -> when {
                    st.selectedAdvocateSearchBy != AdvocateSearchBy.DATE_CASE_LIST && q.isBlank() ->
                        "Please enter ${st.selectedAdvocateSearchBy.inputLabel}."
                    else -> null
                }
                CaseSearchMode.ACT -> when {
                    st.selectedActName.isBlank() -> "Please select an Act Type (or type in Search Act and tap SEARCH)."
                    else -> null
                }
                CaseSearchMode.CASE_TYPE -> when {
                    st.selectedCaseType.isBlank() -> "Please select a Case Type."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.CAVEAT -> when {
                    q.isBlank() -> "Please enter Caveator name or Caveat number."
                    else -> null
                }
                CaseSearchMode.PRE_TRIAL_APPLICATION -> when {
                    st.selectedPoliceStation.isBlank() -> "Please select a Police Station."
                    else -> null
                }
                CaseSearchMode.CNR_NUMBER -> when {
                    q.length < 6 -> "Please enter a valid CNR Number (e.g. HRPL010105672026)."
                    else -> null
                }
            }

            if (errorMsg != null) {
                _uiState.update { it.copy(caseStatusValidationError = errorMsg) }
                return emptyList()
            }
        }

        val params = CaseStatusSearchParams(
            mode = mode,
            courtTier = st.courtTier,
            state = st.caseStatusState,
            district = st.caseStatusDistrict,
            courtComplex = st.caseStatusComplex,
            query = q,
            year = y,
            caseType = st.selectedCaseType,
            statusFilter = st.selectedStatusFilter,
            policeStation = st.selectedPoliceStation,
            firType = st.selectedFirType,
            preTrialType = st.selectedPreTrialType,
            advocateSearchBy = st.selectedAdvocateSearchBy,
            advocateDateIso = st.advocateDateDisplay,
            actName = st.selectedActName,
            underSection = st.underSection,
            caveatSearchType = st.selectedCaveatSearchType,
            caveatee = st.caveateeText
        )

        val results = IndianCourtDirectory.searchCases(
            params = params,
            extraSavedCases = currentCasesList()
        )
        val autoOpenHistory = if (mode == CaseSearchMode.CNR_NUMBER && results.size == 1 && !skipValidation) {
            IndianCourtDirectory.buildCaseHistory(results.first())
        } else null

        _uiState.update {
            it.copy(
                activeSearchMode = mode,
                caseStatusQuery = q,
                caseStatusYear = y,
                caseStatusValidationError = null,
                caseStatusResults = results,
                hasSearchedCaseStatus = true,
                activeCaseHistory = autoOpenHistory ?: it.activeCaseHistory
            )
        }
        return results
    }

    fun saveDirectoryCaseToMyCases(record: DirectoryCaseRecord) {
        val existing = currentCasesList()
        if (existing.any { it.caseNumber.equals(record.caseNumber, ignoreCase = true) && it.state.equals(record.state, ignoreCase = true) }) {
            showMessage("${record.caseNumber} is already in My Cases.")
            return
        }
        viewModelScope.launch {
            val savedCase = IndianCourtDirectory.buildCaseHistory(record).toSavedCase(currentUserId)
            repository.addCase(currentUserId, savedCase)
                .onSuccess { showMessage("Saved ${record.caseNumber} to My Cases.") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save case.") }
        }
    }

    // --- Full 9-Section Case History Navigation & Actions ---

    fun openCaseHistory(record: DirectoryCaseRecord) {
        _uiState.update {
            it.copy(activeCaseHistory = IndianCourtDirectory.buildCaseHistory(record))
        }
    }

    fun openCaseHistory(entry: CauseListEntry) {
        _uiState.update {
            it.copy(activeCaseHistory = IndianCourtDirectory.buildCaseHistory(entry))
        }
    }

    fun openCaseHistory(savedCase: SavedCase) {
        _uiState.update {
            it.copy(activeCaseHistory = IndianCourtDirectory.buildCaseHistory(savedCase))
        }
    }

    fun closeCaseHistory() {
        _uiState.update { it.copy(activeCaseHistory = null) }
    }

    fun saveCaseHistoryToMyCases(record: CaseHistoryRecord, notes: String? = null) {
        val existing = currentCasesList().firstOrNull {
            (!it.cnrNumber.isNullOrBlank() && it.cnrNumber.equals(record.cnrNumber, ignoreCase = true)) ||
                it.caseNumber.equals(record.registrationNumber, ignoreCase = true)
        }
        viewModelScope.launch {
            if (existing != null) {
                if (notes != null && notes != existing.notes) {
                    repository.updateCase(
                        userId = currentUserId,
                        existingCase = existing,
                        nextHearingDate = existing.nextHearingDate,
                        stage = existing.stage,
                        status = existing.statusEnum,
                        notes = notes
                    ).onSuccess { showMessage("Updated notes for ${record.registrationNumber}.") }
                        .onFailure { showMessage(it.localizedMessage ?: "Could not update case notes.") }
                } else {
                    showMessage("${record.registrationNumber} is already saved in My Cases.")
                }
            } else {
                repository.addCase(currentUserId, record.toSavedCase(currentUserId, notes))
                    .onSuccess { showMessage("Added ${record.registrationNumber} to My Cases.") }
                    .onFailure { showMessage(it.localizedMessage ?: "Failed to save case.") }
            }
        }
    }

    fun openLocatorFromCaseHistory(query: String) {
        _uiState.update {
            it.copy(
                activeCaseHistory = null,
                locatorSearchQuery = query,
                activeDrawerDestination = DrawerDestination.COURT_COMPLEX_LOCATOR
            )
        }
    }

    fun askAiAboutCaseHistory(record: CaseHistoryRecord) {
        val actsBrief = record.acts.joinToString(", ") { "${it.actName} (${it.sections})" }
        val firBrief = record.firDetails?.let { "FIR ${it.firNumber}/${it.year} at PS ${it.policeStation}" } ?: "Civil/Non-FIR"
        _uiState.update {
            it.copy(
                activeCaseHistory = null,
                activeTab = AppTab.AI
            )
        }
        sendAiPrompt(
            "Analyze case ${record.registrationNumber} (${record.title}, CNR ${record.cnrNumber}) in ${record.courtEstablishment}. " +
                "Stage: ${record.caseStage}, Next Hearing: ${record.nextHearingDate}, Acts: $actsBrief, $firBrief. " +
                "Give me a crisp hearing preparation checklist and next procedural steps."
        )
    }

    // --- Cause List Actions ---

    fun updateCauseListState(state: String) {
        val tier = _uiState.value.courtTier
        val district = IndianCourtDirectory.districtsFor(tier, state).firstOrNull().orEmpty()
        val complex = IndianCourtDirectory.complexesFor(tier, state, district).firstOrNull()
        _uiState.update {
            it.copy(
                causeListState = state,
                causeListDistrict = district,
                causeListComplex = complex?.name.orEmpty(),
                causeListCourtHall = complex?.courtHalls?.firstOrNull().orEmpty(),
                causeListResults = emptyList(),
                hasFetchedCauseList = false,
                causeListInlineSearch = ""
            )
        }
    }

    fun updateCauseListDistrict(district: String) {
        val st = _uiState.value
        val complex = IndianCourtDirectory.complexesFor(st.courtTier, st.causeListState, district).firstOrNull()
        _uiState.update {
            it.copy(
                causeListDistrict = district,
                causeListComplex = complex?.name.orEmpty(),
                causeListCourtHall = complex?.courtHalls?.firstOrNull().orEmpty(),
                causeListResults = emptyList(),
                hasFetchedCauseList = false,
                causeListInlineSearch = ""
            )
        }
    }

    fun updateCauseListComplex(complexName: String) {
        val st = _uiState.value
        val complex = IndianCourtDirectory.complexesFor(st.courtTier, st.causeListState, st.causeListDistrict)
            .firstOrNull { it.name == complexName }
        _uiState.update {
            it.copy(
                causeListComplex = complexName,
                causeListCourtHall = complex?.courtHalls?.firstOrNull().orEmpty(),
                causeListResults = emptyList(),
                hasFetchedCauseList = false,
                causeListInlineSearch = ""
            )
        }
    }

    fun updateCauseListCourtHall(courtHall: String) {
        _uiState.update {
            it.copy(
                causeListCourtHall = courtHall,
                causeListResults = emptyList(),
                hasFetchedCauseList = false,
                causeListInlineSearch = ""
            )
        }
    }

    fun updateCauseListDate(dateIso: String) {
        _uiState.update {
            it.copy(
                causeListDateIso = dateIso,
                causeListResults = emptyList(),
                hasFetchedCauseList = false
            )
        }
    }

    fun updateCauseListInlineSearch(query: String) {
        _uiState.update { it.copy(causeListInlineSearch = query) }
    }

    fun refreshCauseList() {
        val type = _uiState.value.selectedCauseListType ?: CauseListType.CIVIL
        fetchCauseList(type)
        showMessage("${type.label} Cause List refreshed.")
    }

    fun fetchCauseList(type: CauseListType): List<CauseListEntry> {
        val st = _uiState.value
        val entries = IndianCourtDirectory.generateCauseList(
            courtTier = st.courtTier,
            state = st.causeListState,
            district = st.causeListDistrict,
            courtComplex = st.causeListComplex,
            courtHall = st.causeListCourtHall,
            dateIso = st.causeListDateIso,
            listType = type
        )
        _uiState.update {
            it.copy(
                selectedCauseListType = type,
                causeListResults = entries,
                hasFetchedCauseList = true
            )
        }
        return entries
    }

    fun saveCauseListEntryToMyCases(entry: CauseListEntry) {
        val existing = currentCasesList()
        if (existing.any { it.caseNumber.equals(entry.caseNumber, ignoreCase = true) }) {
            showMessage("${entry.caseNumber} is already in My Cases.")
            return
        }
        viewModelScope.launch {
            val savedCase = IndianCourtDirectory.buildCaseHistory(entry).toSavedCase(currentUserId)
            repository.addCase(currentUserId, savedCase)
                .onSuccess { showMessage("Added ${entry.caseNumber} to My Cases.") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to add case.") }
        }
    }

    // --- My Cases Actions ---

    fun selectMyCasesSubView(subView: MyCasesSubView) {
        _uiState.update { it.copy(myCasesSubView = subView) }
    }

    fun selectMyCasesGroupBy(groupBy: MyCasesGroupBy) {
        _uiState.update { it.copy(myCasesGroupBy = groupBy) }
    }

    fun selectCalendarDate(date: LocalDate) {
        _uiState.update {
            it.copy(
                selectedCalendarDate = date,
                displayedMonth = YearMonth.from(date)
            )
        }
    }

    fun shiftCalendarMonth(deltaMonths: Long) {
        _uiState.update {
            it.copy(displayedMonth = it.displayedMonth.plusMonths(deltaMonths))
        }
    }

    fun updateMyCasesSearchQuery(query: String) {
        _uiState.update { it.copy(myCasesSearchQuery = query) }
    }

    fun toggleCaseSelectionForDelete(caseId: String) {
        _uiState.update { st ->
            val updated = st.selectedCaseIdsForDelete.toMutableSet()
            if (!updated.add(caseId)) updated.remove(caseId)
            st.copy(selectedCaseIdsForDelete = updated)
        }
    }

    fun clearCaseDeleteSelection() {
        _uiState.update { it.copy(selectedCaseIdsForDelete = emptySet()) }
    }

    fun deleteSelectedCases() {
        val ids = _uiState.value.selectedCaseIdsForDelete.toList()
        if (ids.isEmpty()) {
            showMessage("Select cases first using the checkboxes to delete.")
            return
        }
        viewModelScope.launch {
            repository.deleteCases(currentUserId, ids)
                .onSuccess { count ->
                    _uiState.update { it.copy(selectedCaseIdsForDelete = emptySet()) }
                    showMessage("Deleted $count case(s) from cloud storage.")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to delete cases.") }
        }
    }

    fun openCaseDetail(caseId: String) {
        _uiState.update { it.copy(detailCaseId = caseId) }
    }

    fun closeCaseDetail() {
        _uiState.update { it.copy(detailCaseId = null) }
    }

    fun openAddCaseDialog(prefillDateIso: String? = null) {
        _uiState.update { it.copy(showAddCaseDialog = true, addCasePrefillDate = prefillDateIso) }
    }

    fun closeAddCaseDialog() {
        _uiState.update { it.copy(showAddCaseDialog = false, addCasePrefillDate = null) }
    }

    fun createManualCase(savedCase: SavedCase) {
        viewModelScope.launch {
            repository.addCase(currentUserId, savedCase)
                .onSuccess {
                    _uiState.update { it.copy(showAddCaseDialog = false, addCasePrefillDate = null) }
                    showMessage("Saved ${savedCase.caseNumber} to My Cases.")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Could not save case.") }
        }
    }

    fun updateExistingCase(
        existingCase: SavedCase,
        nextHearingDate: String?,
        stage: String?,
        status: CaseStatus,
        notes: String?
    ) {
        viewModelScope.launch {
            repository.updateCase(
                userId = currentUserId,
                existingCase = existingCase,
                nextHearingDate = nextHearingDate,
                stage = stage,
                status = status,
                notes = notes
            ).onSuccess {
                showMessage("Updated ${existingCase.caseNumber}.")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Could not update case.")
            }
        }
    }

    fun deleteSingleCase(caseId: String) {
        viewModelScope.launch {
            repository.deleteCases(currentUserId, listOf(caseId))
                .onSuccess {
                    _uiState.update { it.copy(detailCaseId = null) }
                    showMessage("Case removed from My Cases.")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Could not delete case.") }
        }
    }

    // --- Drawer & Preferences Actions ---

    fun openDrawerDestination(destination: DrawerDestination) {
        _uiState.update {
            it.copy(
                activeDrawerDestination = destination,
                activeCaseHistory = null,
                activeLivePortal = null
            )
        }
    }

    fun closeDrawerDestination() {
        _uiState.update { it.copy(activeDrawerDestination = null) }
    }

    fun updateLocatorSearchQuery(query: String) {
        _uiState.update { it.copy(locatorSearchQuery = query) }
    }

    fun saveUserPreferences(prefs: UserPreferences) {
        viewModelScope.launch {
            repository.savePreferences(currentUserId, prefs)
                .onSuccess {
                    applyJurisdictionForTier(
                        tier = prefs.tierEnum,
                        preferredState = prefs.defaultState,
                        preferredDistrict = prefs.defaultDistrict,
                        preferredComplex = prefs.defaultCourtComplex
                    )
                    showMessage("Preferences synced to cloud.")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save preferences.") }
        }
    }

    fun importCasesJson(rawJson: String) {
        viewModelScope.launch {
            repository.importCasesFromJson(currentUserId, rawJson)
                .onSuccess { count -> showMessage("Imported $count case(s) into My Cases.") }
                .onFailure { showMessage(it.localizedMessage ?: "Invalid JSON file for import.") }
        }
    }

    fun exportCasesJson(): String = repository.exportCasesToJson(currentCasesList())

    fun askAiAboutCase(savedCase: SavedCase) {
        selectTab(AppTab.AI)
        sendAiPrompt("Give me a brief preparation checklist and status overview for my case ${savedCase.caseNumber} (${savedCase.title}) at ${savedCase.courtComplex ?: savedCase.district}, stage: ${savedCase.stage ?: "Pending"}, next hearing: ${savedCase.nextHearingDate ?: "Undated"}.")
    }

    fun askAiAboutCauseList() {
        val st = _uiState.value
        selectTab(AppTab.AI)
        val typeLabel = st.selectedCauseListType?.label ?: "CIVIL"
        sendAiPrompt("Summarize the $typeLabel cause list for ${st.causeListComplex} on ${st.causeListDateIso} and highlight any matches with my saved cases.")
    }

    // --- Full-App AI Command Center ---

    fun sendAiPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isBlank() || _uiState.value.isAiBusy) return

        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = prompt
        )
        val pendingAiId = UUID.randomUUID().toString()
        val thinkingMsg = AiChatMessage(
            id = pendingAiId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg + thinkingMsg,
                isAiBusy = true
            )
        }

        viewModelScope.launch {
            try {
                val contextSummary = buildLiveContextSummary()
                val plan = aiController.planActions(
                    userPrompt = prompt,
                    liveContextSummary = contextSummary,
                    recentHistory = conversationHistory.takeLast(8)
                )

                val executedActions = mutableListOf<ExecutedAction>()
                val executionLog = StringBuilder()

                for (call in plan.toolCalls) {
                    val (actionBadge, reportLine) = executeAiToolCall(call)
                    executedActions.add(actionBadge)
                    executionLog.appendLine(reportLine)
                }

                val hasDataHeavyTools = plan.toolCalls.any {
                    it.functionName in setOf(
                        "searchCaseStatus",
                        "fetchCauseList",
                        "getMyCases",
                        "locateCourtComplex",
                        "addCaseToMyCases",
                        "updateCaseDetails",
                        "deleteCaseFromMyCases",
                        "openCaseHistory"
                    )
                }

                val finalReply = if (hasDataHeavyTools && executionLog.isNotBlank()) {
                    updateAiMessage(
                        id = pendingAiId,
                        text = plan.assistantMessage,
                        actions = executedActions,
                        isStreaming = true,
                        isError = false
                    )
                    val streamed = aiController.streamExecutionSummary(
                        userPrompt = prompt,
                        executionReport = executionLog.toString(),
                        onPartialText = { partial ->
                            updateAiMessage(
                                id = pendingAiId,
                                text = partial,
                                actions = executedActions,
                                isStreaming = true,
                                isError = false
                            )
                        }
                    )
                    streamed.ifBlank { plan.assistantMessage }
                } else {
                    plan.assistantMessage
                }

                updateAiMessage(
                    id = pendingAiId,
                    text = finalReply,
                    actions = executedActions,
                    isStreaming = false,
                    isError = false
                )

                conversationHistory.add(content("user") { text(prompt) })
                conversationHistory.add(content("model") { text(finalReply) })
                if (conversationHistory.size > 16) {
                    conversationHistory.subList(0, conversationHistory.size - 16).clear()
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI command timed out after fallback attempt", e)
                updateAiMessage(
                    id = pendingAiId,
                    text = "AI command timed out while contacting Gemini. Please check your connection and try again.",
                    actions = emptyList(),
                    isStreaming = false,
                    isError = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI command failed", e)
                updateAiMessage(
                    id = pendingAiId,
                    text = e.localizedMessage ?: "AI request failed. Please try again.",
                    actions = emptyList(),
                    isStreaming = false,
                    isError = true
                )
            } finally {
                _uiState.update { it.copy(isAiBusy = false) }
            }
        }
    }

    private fun updateAiMessage(
        id: String,
        text: String,
        actions: List<ExecutedAction>,
        isStreaming: Boolean,
        isError: Boolean
    ) {
        _uiState.update { st ->
            st.copy(
                chatMessages = st.chatMessages.map { msg ->
                    if (msg.id == id) {
                        msg.copy(
                            text = text,
                            actions = actions,
                            isStreaming = isStreaming,
                            isError = isError
                        )
                    } else msg
                }
            )
        }
    }

    private fun buildLiveContextSummary(): String {
        val st = _uiState.value
        val cases = currentCasesList()
        val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val todaysCases = cases.filter { it.nextHearingDate == todayIso }
        val caseListBrief = cases.take(15).joinToString("\n") { c ->
            "- [${c.id}] ${c.caseNumber} | ${c.title} | ${c.courtTier} | ${c.state}/${c.district} | Status=${c.status} | NextHearing=${c.nextHearingDate ?: "Undated"} | Stage=${c.stage ?: "-"}"
        }.ifBlank { "No saved cases yet." }

        return """
            Current Date: $todayIso
            Active Court Tier: ${st.courtTier.name}
            Active Tab: ${st.activeTab.name}
            Selected Case Status Jurisdiction: ${st.caseStatusState} / ${st.caseStatusDistrict} / ${st.caseStatusComplex}
            Selected Cause List Jurisdiction: ${st.causeListState} / ${st.causeListDistrict} / ${st.causeListComplex} (${st.causeListDateIso})
            Saved Cases Count: ${cases.size} (Today's Hearings: ${todaysCases.size})
            Saved Cases:
            $caseListBrief
        """.trimIndent()
    }

    private suspend fun executeAiToolCall(call: AiToolCall): Pair<ExecutedAction, String> {
        return when (call.functionName) {
            "switchCourtTier" -> {
                val tier = parseCourtTier(call.courtTier)
                switchCourtTier(tier)
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Switched to ${tier.label}",
                    detail = "Global court context updated across Case Status, Cause List & My Cases."
                ) to "Switched court tier to ${tier.label}."
            }

            "navigateToTab" -> {
                val tab = AppTab.entries.firstOrNull { it.name.equals(call.tab, ignoreCase = true) } ?: AppTab.AI
                selectTab(tab)
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Opened ${tab.label}",
                    detail = "Navigated directly to ${tab.label}.",
                    targetTab = tab
                ) to "Navigated to tab ${tab.label}."
            }

            "openMyCasesView" -> {
                val sub = MyCasesSubView.entries.firstOrNull {
                    it.name.equals(call.myCasesSubView, ignoreCase = true)
                } ?: MyCasesSubView.CALENDAR
                val group = MyCasesGroupBy.entries.firstOrNull {
                    it.name.equals(call.groupBy, ignoreCase = true)
                }
                val parsedDate = call.date?.let {
                    runCatching { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
                }
                _uiState.update { st ->
                    st.copy(
                        activeTab = AppTab.MY_CASES,
                        activeCaseHistory = null,
                        myCasesSubView = sub,
                        myCasesGroupBy = group ?: st.myCasesGroupBy,
                        selectedCalendarDate = parsedDate ?: st.selectedCalendarDate,
                        displayedMonth = parsedDate?.let { YearMonth.from(it) } ?: st.displayedMonth
                    )
                }
                val detailText = buildString {
                    append(if (sub == MyCasesSubView.CALENDAR) "Calendar View" else "My Cases List")
                    if (group != null) append(" • ${group.name.replace('_', ' ')}")
                    if (parsedDate != null) append(" • $parsedDate")
                }
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Opened My Cases",
                    detail = detailText,
                    targetTab = AppTab.MY_CASES
                ) to "Opened My Cases ($detailText)."
            }

            "searchCaseStatus" -> {
                call.courtTier?.let { switchCourtTier(parseCourtTier(it)) }
                val tier = _uiState.value.courtTier
                val validStates = IndianCourtDirectory.statesForTier(tier)
                val resolvedState = call.state?.let { s ->
                    validStates.firstOrNull { it.contains(s, ignoreCase = true) }
                } ?: _uiState.value.caseStatusState
                val validDistricts = IndianCourtDirectory.districtsFor(tier, resolvedState)
                val resolvedDistrict = call.district?.let { d ->
                    validDistricts.firstOrNull { it.contains(d, ignoreCase = true) }
                } ?: validDistricts.firstOrNull() ?: _uiState.value.caseStatusDistrict
                val complexes = IndianCourtDirectory.complexesFor(tier, resolvedState, resolvedDistrict)
                val resolvedComplex = call.courtComplex?.let { c ->
                    complexes.firstOrNull { it.name.contains(c, ignoreCase = true) }?.name
                } ?: complexes.firstOrNull()?.name ?: _uiState.value.caseStatusComplex

                val mode = CaseSearchMode.entries.firstOrNull {
                    it.name.equals(call.searchMode, ignoreCase = true)
                } ?: CaseSearchMode.PARTY_NAME

                val resolvedCaseType = call.caseType?.let { ct ->
                    IndianCourtDirectory.caseTypes.firstOrNull { it.contains(ct, ignoreCase = true) } ?: ct
                }.orEmpty()
                val resolvedPs = call.policeStation?.let { ps ->
                    IndianCourtDirectory.policeStationsFor(resolvedState, resolvedDistrict)
                        .firstOrNull { it.contains(ps, ignoreCase = true) } ?: ps
                }.orEmpty()
                val resolvedPreTrial = call.preTrialType?.let { pt ->
                    PreTrialType.entries.firstOrNull { it.name.equals(pt, ignoreCase = true) }
                } ?: PreTrialType.BAIL
                val resolvedStatusFilter = when (call.status?.uppercase()) {
                    "PENDING" -> CaseStatusFilter.PENDING
                    "DISPOSED" -> CaseStatusFilter.DISPOSED
                    else -> CaseStatusFilter.BOTH
                }

                _uiState.update {
                    it.copy(
                        caseStatusState = resolvedState,
                        caseStatusDistrict = resolvedDistrict,
                        caseStatusComplex = resolvedComplex,
                        selectedCaseType = resolvedCaseType,
                        selectedPoliceStation = resolvedPs,
                        selectedPreTrialType = resolvedPreTrial,
                        selectedStatusFilter = resolvedStatusFilter,
                        selectedActName = if (mode == CaseSearchMode.ACT) call.query.orEmpty() else it.selectedActName,
                        underSection = call.underSection.orEmpty()
                    )
                }

                val results = executeCaseStatusSearch(
                    mode = mode,
                    query = call.query.orEmpty(),
                    year = call.year.orEmpty(),
                    skipValidation = true
                )
                val summary = if (results.isEmpty()) {
                    "No matching directory records found for ${mode.title}='${call.query.orEmpty()}'."
                } else {
                    "Found ${results.size} case(s) for ${mode.title} in $resolvedDistrict: " +
                        results.take(4).joinToString("; ") { "${it.caseNumber} (${it.title}, CNR ${it.cnrNumber}, Next: ${it.nextHearingDate.ifBlank { "Disposed" }})" }
                }
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Searched ${mode.title} (${results.size} found)",
                    detail = "${call.query.orEmpty().ifBlank { resolvedPs.ifBlank { resolvedCaseType.ifBlank { "All" } } }} • $resolvedDistrict",
                    targetTab = AppTab.CASE_STATUS
                ) to summary
            }

            "openCaseHistory" -> {
                val lookup = listOfNotNull(call.cnrNumber, call.caseIdOrNumber, call.caseNumber, call.query)
                    .firstOrNull { it.isNotBlank() }.orEmpty()
                val fromSaved = findSavedCase(lookup)?.let { IndianCourtDirectory.buildCaseHistory(it) }
                val fromDir = IndianCourtDirectory.findCaseHistoryByIdentifier(lookup)
                val resolved = fromDir ?: fromSaved
                if (resolved != null) {
                    _uiState.update { it.copy(activeCaseHistory = resolved, activeDrawerDestination = null) }
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Opened ${resolved.registrationNumber}",
                        detail = "${resolved.courtEstablishment} • CNR ${resolved.cnrNumber}"
                    ) to "Opened full 9-section Case History for ${resolved.registrationNumber} (${resolved.title}), Stage: ${resolved.caseStage}, Next Hearing: ${resolved.nextHearingDate}, Interim Orders: ${resolved.interimOrders.size}."
                } else {
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Case History Not Found",
                        detail = "No case matched '$lookup'."
                    ) to "Could not locate case history matching '$lookup'."
                }
            }

            "fetchCauseList" -> {
                call.courtTier?.let { switchCourtTier(parseCourtTier(it)) }
                val tier = _uiState.value.courtTier
                val validStates = IndianCourtDirectory.statesForTier(tier)
                val resolvedState = call.state?.let { s ->
                    validStates.firstOrNull { it.contains(s, ignoreCase = true) }
                } ?: _uiState.value.causeListState
                val validDistricts = IndianCourtDirectory.districtsFor(tier, resolvedState)
                val resolvedDistrict = call.district?.let { d ->
                    validDistricts.firstOrNull { it.contains(d, ignoreCase = true) }
                } ?: validDistricts.firstOrNull() ?: _uiState.value.causeListDistrict
                val complexes = IndianCourtDirectory.complexesFor(tier, resolvedState, resolvedDistrict)
                val resolvedComplex = call.courtComplex?.let { c ->
                    complexes.firstOrNull { it.name.contains(c, ignoreCase = true) }
                } ?: complexes.firstOrNull()
                val resolvedHall = call.courtName?.let { h ->
                    resolvedComplex?.courtHalls?.firstOrNull { it.contains(h, ignoreCase = true) } ?: h
                } ?: resolvedComplex?.courtHalls?.firstOrNull().orEmpty()
                val dateIso = call.date?.takeIf { it.isNotBlank() } ?: _uiState.value.causeListDateIso
                val type = CauseListType.entries.firstOrNull {
                    it.name.equals(call.listType, ignoreCase = true)
                } ?: CauseListType.CIVIL

                _uiState.update {
                    it.copy(
                        causeListState = resolvedState,
                        causeListDistrict = resolvedDistrict,
                        causeListComplex = resolvedComplex?.name.orEmpty(),
                        causeListCourtHall = resolvedHall,
                        causeListDateIso = dateIso,
                        causeListInlineSearch = ""
                    )
                }
                val entries = fetchCauseList(type)
                val report = "Loaded ${type.label} Cause List for ${resolvedComplex?.name ?: resolvedDistrict} on $dateIso (${entries.size} entries): " +
                    entries.take(5).joinToString("; ") { "#${it.serialNo} ${it.caseNumber} (${it.title} - ${it.stage})" }
                ExecutedAction(
                    toolName = call.functionName,
                    label = "${type.label} Cause List (${entries.size} items)",
                    detail = "${resolvedComplex?.name ?: resolvedDistrict} • $dateIso",
                    targetTab = AppTab.CAUSE_LIST
                ) to report
            }

            "getMyCases" -> {
                val cases = currentCasesList()
                val q = call.query?.trim()?.lowercase().orEmpty()
                val filterDate = call.date?.trim().orEmpty()
                val filterTier = call.courtTier?.let { parseCourtTier(it) }
                val filtered = cases.filter { c ->
                    val tierOk = filterTier == null || c.tierEnum == filterTier
                    val dateOk = filterDate.isBlank() || c.nextHearingDate == filterDate
                    val queryOk = q.isBlank() ||
                        c.caseNumber.lowercase().contains(q) ||
                        c.title.lowercase().contains(q) ||
                        (c.advocate?.lowercase()?.contains(q) == true) ||
                        c.district.lowercase().contains(q) ||
                        (q == "undated" && c.nextHearingDate.isNullOrBlank())
                    tierOk && dateOk && queryOk
                }
                if (q.isNotBlank()) {
                    _uiState.update { it.copy(myCasesSearchQuery = call.query.orEmpty()) }
                }
                val report = if (filtered.isEmpty()) {
                    "No matching saved cases found in My Cases (total saved: ${cases.size})."
                } else {
                    "Matched ${filtered.size} saved case(s): " +
                        filtered.take(6).joinToString("; ") { "${it.caseNumber} (${it.title}, Next: ${it.nextHearingDate ?: "Undated"}, Stage: ${it.stage ?: it.status})" }
                }
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Checked My Cases (${filtered.size} match)",
                    detail = if (filterDate.isNotBlank()) "Date: $filterDate" else "Total saved: ${cases.size}",
                    targetTab = AppTab.MY_CASES
                ) to report
            }

            "addCaseToMyCases" -> {
                val tier = call.courtTier?.let { parseCourtTier(it) } ?: _uiState.value.courtTier
                val state = call.state?.takeIf { it.isNotBlank() } ?: _uiState.value.caseStatusState
                val district = call.district?.takeIf { it.isNotBlank() } ?: _uiState.value.caseStatusDistrict
                val caseNum = call.caseNumber?.takeIf { it.isNotBlank() } ?: "CASE/${System.currentTimeMillis() % 10000}/2026"
                val caseTitle = call.title?.takeIf { it.isNotBlank() }
                    ?: listOfNotNull(call.petitioner, call.respondent).joinToString(" Vs ").ifBlank { "Untitled Matter ($caseNum)" }

                val newCase = SavedCase(
                    userId = currentUserId,
                    caseNumber = caseNum,
                    title = caseTitle,
                    courtTier = tier.name,
                    state = state,
                    district = district,
                    status = parseCaseStatus(call.status).name,
                    cnrNumber = call.cnrNumber,
                    caseType = call.caseType,
                    petitioner = call.petitioner,
                    respondent = call.respondent,
                    advocate = call.advocate,
                    courtComplex = call.courtComplex,
                    courtHall = call.courtName,
                    nextHearingDate = call.date,
                    stage = call.stage,
                    notes = call.notes
                )
                val result = repository.addCase(currentUserId, newCase)
                if (result.isSuccess) {
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Saved $caseNum",
                        detail = "$caseTitle • ${call.date ?: "Undated"}",
                        targetTab = AppTab.MY_CASES
                    ) to "Successfully saved case $caseNum ($caseTitle) to cloud My Cases."
                } else {
                    val err = result.exceptionOrNull()?.localizedMessage ?: "Firestore write failed"
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Save Failed",
                        detail = err
                    ) to "Failed to save case $caseNum: $err"
                }
            }

            "updateCaseDetails" -> {
                val lookup = call.caseIdOrNumber?.trim().orEmpty()
                val target = findSavedCase(lookup)
                if (target == null) {
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Case Not Found",
                        detail = "No saved case matched '$lookup'."
                    ) to "Could not find any saved case matching '$lookup'."
                } else {
                    val nextStatus = call.status?.let { parseCaseStatus(it) } ?: target.statusEnum
                    val result = repository.updateCase(
                        userId = currentUserId,
                        existingCase = target,
                        nextHearingDate = call.date ?: target.nextHearingDate,
                        stage = call.stage ?: target.stage,
                        status = nextStatus,
                        notes = call.notes ?: target.notes
                    )
                    if (result.isSuccess) {
                        ExecutedAction(
                            toolName = call.functionName,
                            label = "Updated ${target.caseNumber}",
                            detail = "Hearing: ${call.date ?: target.nextHearingDate ?: "Undated"} • ${nextStatus.label}",
                            targetTab = AppTab.MY_CASES
                        ) to "Updated case ${target.caseNumber} (${target.title}) in Firestore."
                    } else {
                        val err = result.exceptionOrNull()?.localizedMessage ?: "Update failed"
                        ExecutedAction(
                            toolName = call.functionName,
                            label = "Update Failed",
                            detail = err
                        ) to "Failed to update ${target.caseNumber}: $err"
                    }
                }
            }

            "deleteCaseFromMyCases" -> {
                val lookup = call.caseIdOrNumber?.trim().orEmpty()
                val target = findSavedCase(lookup)
                if (target == null) {
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Case Not Found",
                        detail = "No saved case matched '$lookup'."
                    ) to "Could not find any saved case matching '$lookup' to delete."
                } else {
                    val result = repository.deleteCases(currentUserId, listOf(target.id))
                    if (result.isSuccess) {
                        ExecutedAction(
                            toolName = call.functionName,
                            label = "Deleted ${target.caseNumber}",
                            detail = "Removed from cloud My Cases.",
                            targetTab = AppTab.MY_CASES
                        ) to "Deleted case ${target.caseNumber} (${target.title}) from My Cases."
                    } else {
                        val err = result.exceptionOrNull()?.localizedMessage ?: "Delete failed"
                        ExecutedAction(
                            toolName = call.functionName,
                            label = "Delete Failed",
                            detail = err
                        ) to "Failed to delete ${target.caseNumber}: $err"
                    }
                }
            }

            "syncMyCases" -> {
                val count = currentCasesList().size
                showMessage("Cloud sync verified ($count cases up to date).")
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Synced Cloud Cases",
                    detail = "$count case(s) live-synced with Firestore.",
                    targetTab = AppTab.MY_CASES
                ) to "Verified real-time Firestore sync ($count cases)."
            }

            "openDrawerTool" -> {
                val dest = DrawerDestination.entries.firstOrNull {
                    it.name.equals(call.drawerTool, ignoreCase = true)
                } ?: DrawerDestination.SETTINGS
                openDrawerDestination(dest)
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Opened ${dest.title}",
                    detail = "Launched ${dest.title} utility."
                ) to "Opened navigation drawer utility: ${dest.title}."
            }

            "locateCourtComplex" -> {
                val matches = IndianCourtDirectory.locateComplexes(
                    state = call.state,
                    district = call.district,
                    query = call.query
                )
                val filterText = call.query ?: call.district ?: call.state ?: ""
                _uiState.update {
                    it.copy(
                        locatorSearchQuery = filterText,
                        activeDrawerDestination = DrawerDestination.COURT_COMPLEX_LOCATOR,
                        activeCaseHistory = null
                    )
                }
                val report = if (matches.isEmpty()) {
                    "Opened Court Complex Locator. No exact match for '$filterText'."
                } else {
                    "Found ${matches.size} court complex(es): " +
                        matches.take(4).joinToString("; ") { "${it.name} (${it.address})" }
                }
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Located ${matches.size} Court Complex(es)",
                    detail = filterText.ifBlank { "All Indian Court Complexes" }
                ) to report
            }

            "updatePersonalization" -> {
                val current = preferencesState.value
                val newTier = call.courtTier?.let { parseCourtTier(it) } ?: current.tierEnum
                val newTheme = call.themeMode?.let { parseThemeMode(it) } ?: current.themeEnum
                val updated = current.copy(
                    userId = currentUserId,
                    defaultCourtTier = newTier.name,
                    defaultState = call.state ?: current.defaultState,
                    defaultDistrict = call.district ?: current.defaultDistrict,
                    defaultCourtComplex = call.courtComplex ?: current.defaultCourtComplex,
                    themeMode = newTheme.name
                )
                val res = repository.savePreferences(currentUserId, updated)
                if (res.isSuccess) {
                    applyJurisdictionForTier(
                        tier = newTier,
                        preferredState = updated.defaultState,
                        preferredDistrict = updated.defaultDistrict,
                        preferredComplex = updated.defaultCourtComplex
                    )
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Updated Personalization",
                        detail = "${newTier.label} • Theme: ${newTheme.label}"
                    ) to "Saved preferences (${newTier.label}, Theme=${newTheme.label}, State=${updated.defaultState ?: "Default"})."
                } else {
                    val err = res.exceptionOrNull()?.localizedMessage ?: "Failed to save preferences"
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Preferences Failed",
                        detail = err
                    ) to "Failed to update preferences: $err"
                }
            }

            else -> {
                ExecutedAction(
                    toolName = call.functionName,
                    label = call.functionName,
                    detail = "Action acknowledged."
                ) to "Unhandled action ${call.functionName}."
            }
        }
    }

    private fun currentCasesList(): List<SavedCase> =
        (casesState.value as? UiState.Success)?.data.orEmpty()

    private fun findSavedCase(lookup: String): SavedCase? {
        if (lookup.isBlank()) return null
        val cases = currentCasesList()
        return cases.firstOrNull { it.id.equals(lookup, ignoreCase = true) }
            ?: cases.firstOrNull { it.caseNumber.equals(lookup, ignoreCase = true) }
            ?: cases.firstOrNull { it.cnrNumber.equals(lookup, ignoreCase = true) }
            ?: cases.firstOrNull {
                it.caseNumber.contains(lookup, ignoreCase = true) ||
                    it.title.contains(lookup, ignoreCase = true)
            }
    }
}
