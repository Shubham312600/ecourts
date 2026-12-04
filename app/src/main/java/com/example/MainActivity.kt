package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.AppTab
import com.example.data.CasesRepository
import com.example.data.UiState
import com.example.firebase.configureAppCheck
import com.example.ui.components.AddCaseDialog
import com.example.ui.components.ECourtsBottomBar
import com.example.ui.components.ECourtsNavigationRail
import com.example.ui.components.ECourtsTopBar
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CaseHistoryScreen
import com.example.ui.screens.CaseStatusScreen
import com.example.ui.screens.CauseListScreen
import com.example.ui.screens.DrawerToolScreen
import com.example.ui.screens.ECourtsDrawerSheet
import com.example.ui.screens.LiveGovtPortalScreen
import com.example.ui.screens.MyCasesScreen
import com.example.ui.theme.ECourtsAiTheme
import com.example.viewmodel.ECourtsViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            ECourtsRoot()
        }
    }
}

@Composable
private fun ECourtsRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser

    if (user == null) {
        ECourtsAiTheme {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        key(user.uid) {
            AuthenticatedECourtsApp(
                currentUserId = user.uid,
                userEmail = user.email,
                userName = user.displayName
            )
        }
    }
}

@Composable
private fun AuthenticatedECourtsApp(
    currentUserId: String,
    userEmail: String?,
    userName: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ECourtsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ECourtsViewModel(
                    repository = CasesRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val casesState by viewModel.casesState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferencesState.collectAsStateWithLifecycle()

    val savedCases = (casesState as? UiState.Success)?.data.orEmpty()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Storage Access Framework launchers (Zero Storage Permissions)
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { json ->
                if (!json.isNullOrBlank()) {
                    viewModel.importCasesJson(json)
                } else {
                    viewModel.showMessage("Selected file was empty.")
                }
            }.onFailure {
                viewModel.showMessage("Could not read selected JSON file.")
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = viewModel.exportCasesJson()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
            }.onSuccess {
                viewModel.showMessage("Exported ${savedCases.size} case(s) successfully.")
            }.onFailure {
                viewModel.showMessage("Failed to write backup file.")
            }
        }
    }

    val performSignOut: () -> Unit = {
        signOutUser(
            credentialManager = credentialManager,
            scope = scope
        )
    }

    ECourtsAiTheme(themeMode = preferences.themeEnum) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ECourtsDrawerSheet(
                    userEmail = userEmail,
                    userName = userName,
                    activeDestination = uiState.activeDrawerDestination,
                    onSelectDestination = { dest ->
                        scope.launch { drawerState.close() }
                        viewModel.openDrawerDestination(dest)
                    }
                )
            }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp
                val showChromeNav = uiState.activeDrawerDestination == null &&
                    uiState.activeCaseHistory == null &&
                    uiState.activeLivePortal == null

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        ECourtsTopBar(
                            courtTier = uiState.courtTier,
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onSelectCourtTier = viewModel::switchCourtTier,
                            onAddCaseClick = { viewModel.openAddCaseDialog() },
                            onSyncClick = { viewModel.showMessage("Cloud sync active (${savedCases.size} cases).") },
                            onSignOutClick = performSignOut
                        )
                    },
                    bottomBar = {
                        if (!isWideScreen && showChromeNav) {
                            ECourtsBottomBar(
                                activeTab = uiState.activeTab,
                                savedCasesCount = savedCases.size,
                                onSelectTab = viewModel::selectTab
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isWideScreen && showChromeNav) {
                            ECourtsNavigationRail(
                                activeTab = uiState.activeTab,
                                savedCasesCount = savedCases.size,
                                onSelectTab = viewModel::selectTab
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            val activeLivePortal = uiState.activeLivePortal
                            val activeCaseHistory = uiState.activeCaseHistory
                            val activeDrawerDest = uiState.activeDrawerDestination
                            when {
                                activeLivePortal != null -> {
                                    LiveGovtPortalScreen(
                                        request = activeLivePortal,
                                        onClose = viewModel::closeLivePortal,
                                        onShowMessage = viewModel::showMessage
                                    )
                                }

                                activeCaseHistory != null -> {
                                    val matchingSaved = savedCases.firstOrNull {
                                        (!it.cnrNumber.isNullOrBlank() && it.cnrNumber.equals(activeCaseHistory.cnrNumber, ignoreCase = true)) ||
                                            it.caseNumber.equals(activeCaseHistory.registrationNumber, ignoreCase = true)
                                    }
                                    CaseHistoryScreen(
                                        record = activeCaseHistory,
                                        isAlreadySaved = matchingSaved != null,
                                        existingNotes = matchingSaved?.notes,
                                        onBack = viewModel::closeCaseHistory,
                                        onSaveToMyCases = { notes ->
                                            viewModel.saveCaseHistoryToMyCases(activeCaseHistory, notes)
                                        },
                                        onOpenLocator = viewModel::openLocatorFromCaseHistory,
                                        onAskAiAboutCase = viewModel::askAiAboutCaseHistory,
                                        onOpenLivePortal = viewModel::openLivePortal,
                                        onShowMessage = viewModel::showMessage
                                    )
                                }

                                activeDrawerDest != null -> {
                                    DrawerToolScreen(
                                        destination = activeDrawerDest,
                                        preferences = preferences,
                                        savedCasesCount = savedCases.size,
                                        locatorQuery = uiState.locatorSearchQuery,
                                        userEmail = userEmail,
                                        onBack = viewModel::closeDrawerDestination,
                                        onLocatorQueryChange = viewModel::updateLocatorSearchQuery,
                                        onSavePreferences = viewModel::saveUserPreferences,
                                        onLaunchImport = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                                        onLaunchExport = { exportLauncher.launch("ecourts_ai_cases.json") },
                                        onSignOut = performSignOut
                                    )
                                }

                                else -> {
                                    when (uiState.activeTab) {
                                        AppTab.AI -> AiAssistantScreen(
                                            courtTier = uiState.courtTier,
                                            currentState = uiState.caseStatusState,
                                            currentDistrict = uiState.caseStatusDistrict,
                                            savedCases = savedCases,
                                            messages = uiState.chatMessages,
                                            isBusy = uiState.isAiBusy,
                                            voiceAutoSend = preferences.voiceAutoSend,
                                            onSendPrompt = viewModel::sendAiPrompt,
                                            onNavigateToTab = viewModel::selectTab,
                                            onVoiceError = viewModel::showMessage
                                        )

                                        AppTab.CASE_STATUS -> CaseStatusScreen(
                                            courtTier = uiState.courtTier,
                                            selectedState = uiState.caseStatusState,
                                            selectedDistrict = uiState.caseStatusDistrict,
                                            selectedComplex = uiState.caseStatusComplex,
                                            activeSearchMode = uiState.activeSearchMode,
                                            query = uiState.caseStatusQuery,
                                            year = uiState.caseStatusYear,
                                            selectedCaseType = uiState.selectedCaseType,
                                            selectedStatusFilter = uiState.selectedStatusFilter,
                                            selectedPoliceStation = uiState.selectedPoliceStation,
                                            selectedFirType = uiState.selectedFirType,
                                            selectedPreTrialType = uiState.selectedPreTrialType,
                                            selectedAdvocateSearchBy = uiState.selectedAdvocateSearchBy,
                                            advocateDateDisplay = uiState.advocateDateDisplay,
                                            actSearchText = uiState.actSearchText,
                                            selectedActName = uiState.selectedActName,
                                            underSection = uiState.underSection,
                                            selectedCaveatSearchType = uiState.selectedCaveatSearchType,
                                            caveateeText = uiState.caveateeText,
                                            validationError = uiState.caseStatusValidationError,
                                            results = uiState.caseStatusResults,
                                            hasSearched = uiState.hasSearchedCaseStatus,
                                            onSelectState = viewModel::updateCaseStatusState,
                                            onSelectDistrict = viewModel::updateCaseStatusDistrict,
                                            onSelectComplex = viewModel::updateCaseStatusComplex,
                                            onOpenMode = viewModel::openCaseSearchMode,
                                            onCloseMode = viewModel::closeCaseSearchMode,
                                            onQueryChange = viewModel::updateCaseStatusQuery,
                                            onYearChange = viewModel::updateCaseStatusYear,
                                            onCaseTypeChange = viewModel::updateSelectedCaseType,
                                            onStatusFilterChange = viewModel::updateStatusFilter,
                                            onPoliceStationChange = viewModel::updateSelectedPoliceStation,
                                            onFirTypeChange = viewModel::updateSelectedFirType,
                                            onPreTrialTypeChange = viewModel::updateSelectedPreTrialType,
                                            onAdvocateSearchByChange = viewModel::updateAdvocateSearchBy,
                                            onAdvocateDateChange = viewModel::updateAdvocateDateDisplay,
                                            onActSearchTextChange = viewModel::updateActSearchText,
                                            onActNameChange = viewModel::updateSelectedActName,
                                            onUnderSectionChange = viewModel::updateUnderSection,
                                            onCaveatSearchTypeChange = viewModel::updateCaveatSearchType,
                                            onCaveateeChange = viewModel::updateCaveateeText,
                                            onExecuteSearch = { viewModel.executeCaseStatusSearch() },
                                            onResetForm = viewModel::resetCaseStatusForm,
                                            onOpenCaseHistory = viewModel::openCaseHistory,
                                            onSaveCase = viewModel::saveDirectoryCaseToMyCases,
                                            onOpenLivePortal = viewModel::openLivePortal
                                        )

                                        AppTab.CAUSE_LIST -> CauseListScreen(
                                            courtTier = uiState.courtTier,
                                            selectedState = uiState.causeListState,
                                            selectedDistrict = uiState.causeListDistrict,
                                            selectedComplex = uiState.causeListComplex,
                                            selectedCourtHall = uiState.causeListCourtHall,
                                            dateIso = uiState.causeListDateIso,
                                            selectedType = uiState.selectedCauseListType,
                                            entries = uiState.causeListResults,
                                            hasFetched = uiState.hasFetchedCauseList,
                                            inlineSearchQuery = uiState.causeListInlineSearch,
                                            onSelectState = viewModel::updateCauseListState,
                                            onSelectDistrict = viewModel::updateCauseListDistrict,
                                            onSelectComplex = viewModel::updateCauseListComplex,
                                            onSelectCourtHall = viewModel::updateCauseListCourtHall,
                                            onSelectDate = viewModel::updateCauseListDate,
                                            onFetchCauseList = { viewModel.fetchCauseList(it) },
                                            onInlineSearchChange = viewModel::updateCauseListInlineSearch,
                                            onRefreshCauseList = viewModel::refreshCauseList,
                                            onOpenCaseHistory = viewModel::openCaseHistory,
                                            onSaveEntry = viewModel::saveCauseListEntryToMyCases,
                                            onAskAiBrief = viewModel::askAiAboutCauseList,
                                            onOpenLivePortal = viewModel::openLivePortal
                                        )

                                        AppTab.MY_CASES -> MyCasesScreen(
                                            casesState = casesState,
                                            subView = uiState.myCasesSubView,
                                            groupBy = uiState.myCasesGroupBy,
                                            selectedCalendarDate = uiState.selectedCalendarDate,
                                            displayedMonth = uiState.displayedMonth,
                                            searchQuery = uiState.myCasesSearchQuery,
                                            selectedIdsForDelete = uiState.selectedCaseIdsForDelete,
                                            detailCaseId = uiState.detailCaseId,
                                            onSelectSubView = viewModel::selectMyCasesSubView,
                                            onSelectGroupBy = viewModel::selectMyCasesGroupBy,
                                            onSelectCalendarDate = viewModel::selectCalendarDate,
                                            onShiftMonth = viewModel::shiftCalendarMonth,
                                            onSearchQueryChange = viewModel::updateMyCasesSearchQuery,
                                            onToggleDeleteSelection = viewModel::toggleCaseSelectionForDelete,
                                            onDeleteSelected = viewModel::deleteSelectedCases,
                                            onRefreshSync = { viewModel.showMessage("Synced ${savedCases.size} cloud case(s).") },
                                            onOpenAddCase = viewModel::openAddCaseDialog,
                                            onOpenCaseDetail = viewModel::openCaseDetail,
                                            onCloseCaseDetail = viewModel::closeCaseDetail,
                                            onUpdateCase = viewModel::updateExistingCase,
                                            onDeleteSingleCase = viewModel::deleteSingleCase,
                                            onAskAiAboutCase = viewModel::askAiAboutCase,
                                            onOpenFullHistory = viewModel::openCaseHistory
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.showAddCaseDialog) {
            AddCaseDialog(
                defaultTier = uiState.courtTier,
                defaultState = uiState.caseStatusState,
                defaultDistrict = uiState.caseStatusDistrict,
                defaultComplex = uiState.causeListComplex,
                prefillDateIso = uiState.addCasePrefillDate,
                onDismiss = viewModel::closeAddCaseDialog,
                onSave = viewModel::createManualCase
            )
        }
    }
}
