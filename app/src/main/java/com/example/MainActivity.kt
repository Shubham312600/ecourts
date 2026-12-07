package com.example

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.alarm.ReminderAlarmService
import com.example.alarm.ReminderAlarmState
import com.example.auth.signOutUser
import com.example.data.AiAgentDomain
import com.example.data.AppCustomizationEngine
import com.example.data.AppTab
import com.example.data.AppWorkspaceMode
import com.example.data.CasesRepository
import com.example.data.DrawerDestination
import com.example.data.GroupedCourtItem
import com.example.data.LocalSettingsStore
import com.example.data.LocalUserDataStore
import com.example.data.MyCasesSubView
import com.example.data.ScriptUiButtonSlot
import com.example.data.SettingsSection
import com.example.data.UiState
import com.example.data.VehicleTab
import com.example.data.formatReminderTime12h
import com.example.firebase.configureAppCheck
import com.example.network.ECourtsLiveClient
import com.example.network.ECourtsWebViewBridge
import com.example.ui.components.AddCaseDialog
import com.example.ui.components.AddReminderDialog
import com.example.ui.components.DynamicScriptButtonRibbon
import com.example.ui.components.ECourtsBottomBar
import com.example.ui.components.ECourtsNavigationRail
import com.example.ui.components.ECourtsTopBar
import com.example.ui.components.InAppOrderViewerDialog
import com.example.ui.components.ScriptResultPopupDialog
import com.example.ui.components.SmartClipboardCnrBanner
import com.example.ui.components.VehicleInfoBottomBar
import com.example.ui.components.WhatsNewV2Dialog
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CaseHistoryScreen
import com.example.ui.screens.CaseStatusScreen
import com.example.ui.screens.CauseListScreen
import com.example.ui.screens.DeveloperDebugHudBar
import com.example.ui.screens.DrawerToolScreen
import com.example.ui.screens.ECourtsDrawerSheet
import com.example.ui.screens.LiveGovtPortalScreen
import com.example.ui.screens.MyCasesScreen
import com.example.ui.screens.VehicleInfoHubScreen
import com.example.ui.theme.ECourtsAiTheme
import com.example.viewmodel.ECourtsViewModel
import com.example.widget.WidgetDeepLink
import com.example.widget.WidgetDeepLinkRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val pendingWidgetDeepLinkState = mutableStateOf<WidgetDeepLinkRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)
        consumeWidgetIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            ECourtsRoot(
                pendingWidgetDeepLink = pendingWidgetDeepLinkState.value,
                onConsumeWidgetDeepLink = { pendingWidgetDeepLinkState.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeWidgetIntent(intent)
    }

    private fun consumeWidgetIntent(intent: Intent?) {
        val parsed = WidgetDeepLink.parse(intent)
        if (parsed != null) {
            pendingWidgetDeepLinkState.value = parsed
            WidgetDeepLink.clearFromIntent(intent)
        }
    }
}

@Composable
private fun ECourtsRoot(
    pendingWidgetDeepLink: WidgetDeepLinkRequest?,
    onConsumeWidgetDeepLink: () -> Unit
) {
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
                userName = user.displayName,
                pendingWidgetDeepLink = pendingWidgetDeepLink,
                onConsumeWidgetDeepLink = onConsumeWidgetDeepLink
            )
        }
    }
}

@Composable
private fun AuthenticatedECourtsApp(
    currentUserId: String,
    userEmail: String?,
    userName: String?,
    pendingWidgetDeepLink: WidgetDeepLinkRequest?,
    onConsumeWidgetDeepLink: () -> Unit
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
                val localSettings = LocalSettingsStore(app)
                val localUserData = LocalUserDataStore(app)
                val liveClient = ECourtsLiveClient(webViewBridge = ECourtsWebViewBridge(app))
                ECourtsViewModel(
                    repository = CasesRepository(db),
                    currentUserId = currentUserId,
                    localSettings = localSettings,
                    localUserDataStore = localUserData,
                    appContext = app,
                    liveClient = liveClient
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val casesState by viewModel.casesState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferencesState.collectAsStateWithLifecycle()
    val holidays by viewModel.holidaysState.collectAsStateWithLifecycle()
    val activeRingingAlarm by ReminderAlarmState.activeAlarm.collectAsStateWithLifecycle()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Permission granted or denied; alarm sound still rings via AlarmManager */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val savedCases = (casesState as? UiState.Success)?.data.orEmpty()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val stateLabels = remember(uiState.liveStates) { uiState.liveStates.map { it.label }.distinct() }
    val districtLabels = remember(uiState.liveDistricts) { uiState.liveDistricts.map { it.label }.distinct() }
    val complexLabels = remember(uiState.liveComplexes) { uiState.liveComplexes.map { it.label }.distinct() }
    val groupedCourts = remember(uiState.liveCauseListCourts) {
        uiState.liveCauseListCourts.map {
            GroupedCourtItem(label = it.label, isHeader = it.isHeader, code = it.code)
        }
    }
    val caseTypeLabels = remember(uiState.liveCaseTypes) { uiState.liveCaseTypes.map { it.label }.distinct() }
    val policeStationLabels = remember(uiState.livePoliceStations) { uiState.livePoliceStations.map { it.label }.distinct() }
    val actLabels = remember(uiState.liveActs) { uiState.liveActs.map { it.label }.distinct() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Google Drive OAuth Consent Launcher (Identity.getAuthorizationClient)
    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onDriveConsentIntentResult(
            context = context,
            resultCode = result.resultCode,
            data = result.data,
            accountEmail = userEmail
        )
    }

    LaunchedEffect(uiState.pendingDriveConsentIntent) {
        val pending = uiState.pendingDriveConsentIntent
        if (pending != null) {
            viewModel.consumePendingDriveConsentIntent()
            runCatching {
                driveConsentLauncher.launch(IntentSenderRequest.Builder(pending).build())
            }.onFailure { err ->
                viewModel.showMessage("Could not open Google Drive authorization: ${err.localizedMessage ?: "error"}")
            }
        }
    }

    // Zero-Permission SAF Document Picker for AI Chat (PDF, Image, Excel, CSV, Word)
    val aiAttachmentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addAiAttachmentsFromUris(context, uris)
        }
    }

    // Dedicated Zero-Permission SAF Document Picker for independent eVehicle AI Chat
    val vehicleAiAttachmentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addVehicleAiAttachmentsFromUris(context, uris)
        }
    }

    // Zero-Permission SAF Folder Picker for Instant Case Vault Fallback
    val caseVaultFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.onCaseVaultFolderPicked(context, treeUri)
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

    // Feature 11: Smart Clipboard CNR Detector on app resume
    val lifecycleOwner = LocalLifecycleOwner.current
    var detectedClipboardCnr by remember { mutableStateOf<String?>(null) }
    var dismissedClipboardCnr by remember { mutableStateOf<String?>(null) }
    val cnrClipboardRegex = remember { Regex("\\b[A-Z]{4}[0-9A-Z]{2}[0-9]{10}\\b") }

    fun scanClipboardForCnr() {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
            val clip = cm.primaryClip ?: return
            if (clip.itemCount <= 0) return
            val raw = clip.getItemAt(0)?.coerceToText(context)?.toString()?.uppercase().orEmpty()
            val match = cnrClipboardRegex.find(raw)?.value
            if (!match.isNullOrBlank() && match != dismissedClipboardCnr && match != uiState.caseStatusQuery.trim().uppercase()) {
                detectedClipboardCnr = match
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scanClipboardForCnr()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isOverlayActive = uiState.activeCaseHistory != null || uiState.activeLivePortal != null

    ECourtsAiTheme(
        themeMode = preferences.themeEnum,
        readingFontScale = uiState.readingFontScale
    ) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            // Disable left-edge swipe gestures while browsing the Live Govt Portal or Case History
            // so vertical/horizontal scrolling inside WebView never gets hijacked by the drawer.
            gesturesEnabled = drawerState.isOpen || !isOverlayActive,
            drawerContent = {
                ECourtsDrawerSheet(
                    userEmail = userEmail,
                    userName = userName,
                    activeDestination = uiState.activeDrawerDestination,
                    appConfig = uiState.appConfig,
                    onSelectDestination = { dest ->
                        scope.launch { drawerState.close() }
                        viewModel.openDrawerDestination(dest)
                    },
                    onOrganizeSidebar = {
                        scope.launch { drawerState.close() }
                        viewModel.openSettingsSection(SettingsSection.SIDEBAR_DRAWER)
                    }
                )
            }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp
                val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                val isOverlayScreen = uiState.activeCaseHistory != null || uiState.activeLivePortal != null
                val activeDrawerDest = uiState.activeDrawerDestination
                var isAiChatFullScreen by rememberSaveable { mutableStateOf(false) }
                var isVehicleAiFullScreen by rememberSaveable { mutableStateOf(false) }
                var aiVoiceTriggerNonce by remember { mutableStateOf(0L) }
                val visibleTabs = remember(uiState.appConfig.hiddenTabs) {
                    AppCustomizationEngine.visibleTabs(uiState.appConfig)
                }
                val isVehicleWorkspace = uiState.activeWorkspaceMode == AppWorkspaceMode.VEHICLE_INFO &&
                    !isOverlayScreen &&
                    activeDrawerDest == null
                val effectiveAiFullScreen = isAiChatFullScreen &&
                    uiState.appConfig.showAiFullScreenButton &&
                    !isVehicleWorkspace &&
                    uiState.activeTab == AppTab.AI &&
                    activeDrawerDest == null &&
                    !isOverlayScreen
                val effectiveVehicleAiFullScreen = isVehicleAiFullScreen &&
                    uiState.appConfig.showAiFullScreenButton &&
                    isVehicleWorkspace &&
                    uiState.activeVehicleTab == VehicleTab.AI

                LaunchedEffect(pendingWidgetDeepLink?.nonce, casesState is UiState.Success) {
                    val req = pendingWidgetDeepLink ?: return@LaunchedEffect
                    val needsCasesLoaded = req.action == WidgetDeepLink.ACTION_OPEN_CASE ||
                        req.action == WidgetDeepLink.ACTION_SHARE_CASE_WHATSAPP
                    if (needsCasesLoaded && casesState is UiState.Loading) {
                        return@LaunchedEffect
                    }
                    onConsumeWidgetDeepLink()
                    viewModel.handleWidgetDeepLink(
                        request = req,
                        context = context,
                        onOpenAiFullScreen = { isAiChatFullScreen = true },
                        onTriggerVoiceInput = { aiVoiceTriggerNonce = System.currentTimeMillis() }
                    )
                }

                LaunchedEffect(uiState.activeTab, activeDrawerDest, isOverlayScreen, isVehicleWorkspace) {
                    if (uiState.activeTab != AppTab.AI || activeDrawerDest != null || isOverlayScreen || isVehicleWorkspace) {
                        isAiChatFullScreen = false
                    }
                }

                LaunchedEffect(uiState.activeVehicleTab, isVehicleWorkspace) {
                    if (!isVehicleWorkspace || uiState.activeVehicleTab != VehicleTab.AI) {
                        isVehicleAiFullScreen = false
                    }
                }

                val showChromeNav = !isOverlayScreen && !effectiveAiFullScreen && !effectiveVehicleAiFullScreen
                val showCourtTierSelector = activeDrawerDest == null &&
                    !isOverlayScreen &&
                    !isVehicleWorkspace &&
                    uiState.activeTab != AppTab.MY_CASES
                val showBrandBanner = activeDrawerDest != null ||
                    isOverlayScreen ||
                    uiState.activeTab != AppTab.AI
                val headerBrandTitle = if (activeDrawerDest != null) "eCourts AI" else "eCourts"
                val handleSelectBottomTab: (AppTab) -> Unit = { tab ->
                    if (uiState.activeWorkspaceMode != AppWorkspaceMode.ECOURTS) {
                        viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                    }
                    if (uiState.activeDrawerDestination != null) {
                        viewModel.closeDrawerDestination()
                    }
                    viewModel.selectTab(tab)
                }

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        if (!effectiveAiFullScreen && !isVehicleWorkspace) {
                            ECourtsTopBar(
                                courtTier = uiState.courtTier,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onSelectCourtTier = viewModel::switchCourtTier,
                                onAddCaseClick = { viewModel.openAddCaseDialog() },
                                onAddReminderClick = { viewModel.openAddReminderDialog() },
                                onSyncClick = {
                                    viewModel.refreshLiveJurisdiction()
                                    viewModel.showMessage("Syncing live eCourts data & cloud cases (${savedCases.size})…")
                                },
                                onSignOutClick = performSignOut,
                                showCourtTierSelector = showCourtTierSelector,
                                showBrandBanner = showBrandBanner,
                                brandTitle = headerBrandTitle
                            )
                        }
                    },
                    bottomBar = {
                        if (!isWideScreen && showChromeNav && !isImeVisible) {
                            if (isVehicleWorkspace) {
                                VehicleInfoBottomBar(
                                    activeTab = uiState.activeVehicleTab,
                                    garageCount = uiState.garageVehicles.size,
                                    onSelectTab = viewModel::selectVehicleTab,
                                    onSwitchToECourts = {
                                        viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                                    },
                                    onOpenDualAiChat = {
                                        viewModel.openDualDomainAiFromVehicle(context = context)
                                    }
                                )
                            } else {
                                ECourtsBottomBar(
                                    activeTab = uiState.activeTab,
                                    savedCasesCount = savedCases.size,
                                    onSelectTab = handleSelectBottomTab,
                                    visibleTabs = visibleTabs,
                                    onSwitchToVehicleInfo = {
                                        viewModel.switchWorkspaceMode(AppWorkspaceMode.VEHICLE_INFO)
                                    }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .imePadding()
                    ) {
                        if (isWideScreen && showChromeNav) {
                            ECourtsNavigationRail(
                                activeTab = uiState.activeTab,
                                savedCasesCount = savedCases.size,
                                onSelectTab = handleSelectBottomTab,
                                visibleTabs = visibleTabs,
                                onToggleWorkspace = viewModel::toggleWorkspaceMode,
                                isVehicleWorkspace = isVehicleWorkspace
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            val activeLivePortal = uiState.activeLivePortal
                            val activeCaseHistory = uiState.activeCaseHistory
                            val showScriptUiButtons = uiState.appConfig.appScriptsEngineEnabled &&
                                activeLivePortal == null &&
                                activeDrawerDest == null &&
                                !isVehicleWorkspace &&
                                !effectiveAiFullScreen
                            val activeScriptScreen = remember(
                                uiState.activeTab,
                                activeCaseHistory?.cnrNumber
                            ) {
                                viewModel.currentScriptScreenTarget()
                            }
                            val activeScreenScriptButtons = remember(
                                showScriptUiButtons,
                                activeScriptScreen,
                                uiState.appScripts,
                                uiState.runtimeScriptUiButtons
                            ) {
                                if (showScriptUiButtons) {
                                    viewModel.activeUiButtonsForScreen(activeScriptScreen)
                                } else {
                                    emptyList()
                                }
                            }
                            val topRibbonScriptButtons = remember(activeScreenScriptButtons) {
                                activeScreenScriptButtons.filter { it.slot == ScriptUiButtonSlot.TOP_RIBBON }
                            }
                            val floatingBarScriptButtons = remember(activeScreenScriptButtons) {
                                activeScreenScriptButtons.filter { it.slot == ScriptUiButtonSlot.FLOATING_BAR }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                if (topRibbonScriptButtons.isNotEmpty()) {
                                    DynamicScriptButtonRibbon(
                                        buttons = topRibbonScriptButtons,
                                        isFloatingBar = false,
                                        onClickButton = { btn -> viewModel.runScriptUiButton(btn, context) },
                                        onRemoveDynamicButton = viewModel::removeDynamicScriptButton,
                                        onOpenScriptsStudio = {
                                            viewModel.openDrawerDestination(DrawerDestination.APP_SCRIPTS)
                                        }
                                    )
                                }
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                                        onDownloadOrderPdf = { rec, order ->
                                            viewModel.downloadOrderPdf(context, rec, order)
                                        },
                                        onExplainOrderWithAi = { rec, order ->
                                            viewModel.explainOrderFromCaseHistory(context, rec, order)
                                        },
                                        onOpenOrderInAppViewer = { rec, order ->
                                            viewModel.openOrderInAppViewer(context, rec, order, fromCaseHistory = true)
                                        },
                                        onSaveCaseToDrive = { rec ->
                                            viewModel.saveCaseToDrive(context, rec, includeOrderPdf = true)
                                        },
                                        onShowMessage = viewModel::showMessage,
                                        readingFontScale = uiState.readingFontScale,
                                        onUpdateReadingFontScale = viewModel::updateReadingFontScale
                                    )
                                }

                                activeDrawerDest != null -> {
                                    DrawerToolScreen(
                                        destination = activeDrawerDest,
                                        preferences = preferences,
                                        savedCasesCount = savedCases.size,
                                        locatorQuery = uiState.locatorSearchQuery,
                                        courtTier = uiState.courtTier,
                                        selectedState = uiState.selectedState,
                                        selectedDistrict = uiState.selectedDistrict,
                                        liveComplexes = complexLabels,
                                        userEmail = userEmail,
                                        activeAiEngineLabel = uiState.activeAiEngineLabel,
                                        hasPersonalGeminiApiKey = uiState.hasPersonalGeminiApiKey,
                                        maskedPersonalGeminiApiKey = uiState.maskedPersonalGeminiApiKey,
                                        isTestingAiConnection = uiState.isTestingAiConnection,
                                        aiConnectionTestResult = uiState.aiConnectionTestResult,
                                        driveState = uiState.driveState,
                                        onConnectGoogleDrive = { viewModel.connectGoogleDrive(context, userEmail) },
                                        onDisconnectGoogleDrive = { viewModel.disconnectGoogleDrive(context) },
                                        onPickCaseVaultFolder = { caseVaultFolderPickerLauncher.launch(null) },
                                        onResetCaseVaultFolder = viewModel::resetCaseVaultToDownloads,
                                        onBack = viewModel::closeDrawerDestination,
                                        onLocatorQueryChange = viewModel::updateLocatorSearchQuery,
                                        onSavePreferences = viewModel::saveUserPreferences,
                                        onSavePersonalGeminiApiKey = viewModel::savePersonalGeminiApiKey,
                                        onClearPersonalGeminiApiKey = viewModel::clearPersonalGeminiApiKey,
                                        onTestAiConnection = viewModel::testAiConnection,
                                        onLaunchImport = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                                        onLaunchExport = { exportLauncher.launch("ecourts_ai_cases.json") },
                                        onSignOut = performSignOut,
                                        savedCases = savedCases,
                                        caseExtrasById = uiState.caseExtrasById,
                                        holidays = holidays,
                                        draftPrefillCaseId = uiState.draftPrefillCaseId,
                                        autoHearingAlarmConfig = uiState.autoHearingAlarmConfig,
                                        readingFontScale = uiState.readingFontScale,
                                        courtroomLowGlareMode = uiState.courtroomLowGlareMode,
                                        onUpdateAutoHearingAlarmConfig = viewModel::updateAutoHearingAlarmConfig,
                                        onUpdateReadingFontScale = viewModel::updateReadingFontScale,
                                        onToggleCourtroomLowGlare = viewModel::toggleCourtroomLowGlare,
                                        onAskAiFromTool = { prompt -> viewModel.askAiFromTool(prompt, context) },
                                        onEnhanceLegalDraftWithAi = { tpl, c, txt ->
                                            viewModel.enhanceLegalDraftWithAi(tpl, c, txt, context)
                                        },
                                        onScheduleLimitationAlarm = viewModel::scheduleQuickReminderAlarm,
                                        onShowWhatsNewV2 = viewModel::openWhatsNewV2,
                                        onShowMessage = viewModel::showMessage,
                                        appConfig = uiState.appConfig,
                                        aiMemories = uiState.aiMemories,
                                        appScripts = uiState.appScripts,
                                        scriptExecutionLogs = uiState.scriptExecutionLogs,
                                        isGeneratingScriptWithAi = uiState.isGeneratingScriptWithAi,
                                        onUpdateAppConfig = viewModel::updateAppCustomizationConfig,
                                        onResetAppConfigDefaults = viewModel::resetAppCustomizationToDefaults,
                                        onOpenDrawerDestination = viewModel::openDrawerDestination,
                                        onUpdateAiPersona = viewModel::updateAiPersona,
                                        onSaveAiMemory = { id, title, content, category, pinned ->
                                            viewModel.addOrUpdateAiMemory(
                                                title = title,
                                                content = content,
                                                category = category,
                                                isPinned = pinned,
                                                source = "USER",
                                                existingId = id
                                            )
                                        },
                                        onDeleteAiMemory = viewModel::deleteAiMemory,
                                        onToggleAiMemoryPin = viewModel::toggleAiMemoryPin,
                                        onToggleAiMemoryActive = viewModel::toggleAiMemoryActive,
                                        onClearAllAiMemories = viewModel::clearAllAiMemories,
                                        onSaveAppScript = viewModel::saveAppScript,
                                        onImportAppScriptJson = viewModel::importAppScriptJson,
                                        onDeleteAppScript = viewModel::deleteAppScript,
                                        onToggleAppScriptEnabled = viewModel::toggleAppScriptEnabled,
                                        onRunAppScriptNow = { scriptId ->
                                            viewModel.runAppScriptById(scriptId, context)
                                        },
                                        onGenerateAppScriptWithAi = { goal ->
                                            viewModel.generateAndInstallAppScriptWithAi(goal, context)
                                        },
                                        onClearScriptLogs = viewModel::clearScriptExecutionLogs,
                                        runtimeScriptUiButtons = uiState.runtimeScriptUiButtons,
                                        liveScreenSnapshot = if (activeDrawerDest == DrawerDestination.APP_SCRIPTS) {
                                            viewModel.buildCurrentScreenSnapshot()
                                        } else {
                                            null
                                        },
                                        lastScriptConsoleOutput = uiState.lastScriptConsoleOutput,
                                        isRunningCustomScript = uiState.isRunningCustomScript,
                                        onTestRunCustomJs = { code, name ->
                                            viewModel.testRunCustomJsCode(code, name, context)
                                        },
                                        onRunScriptUiButton = { button ->
                                            viewModel.runScriptUiButton(button, context)
                                        },
                                        onRemoveDynamicScriptButton = viewModel::removeDynamicScriptButton,
                                        onClearDynamicScriptButtons = viewModel::clearDynamicScriptButtons,
                                        onInstallStarterScriptTemplates = viewModel::installStarterScriptTemplates,
                                        activeSettingsSection = uiState.activeSettingsSection,
                                        settingsCloudSynced = uiState.settingsCloudSynced,
                                        onSelectSettingsSection = viewModel::openSettingsSection,
                                        onToggleMainTab = viewModel::toggleMainTabEnabled,
                                        onToggleSearchMode = viewModel::toggleCaseSearchModeEnabled,
                                        onToggleDrawerItem = viewModel::toggleDrawerItemVisibility,
                                        onMoveDrawerItem = viewModel::moveDrawerItemOrder,
                                        onApplyDrawerPreset = viewModel::applyDrawerPreset,
                                        onToggleMinimalMode = viewModel::toggleMinimalMode,
                                        onResetSettingsSection = viewModel::resetSettingsSection,
                                        onRefreshWidgets = {
                                            viewModel.refreshWidgetsFromCurrentState()
                                            viewModel.showMessage("Refreshed all 5 eCourts AI home widgets.")
                                        }
                                    )
                                }

                                isVehicleWorkspace -> {
                                    VehicleInfoHubScreen(
                                        activeTab = uiState.activeVehicleTab,
                                        selectedCity = uiState.vehicleCity,
                                        garageVehicles = uiState.garageVehicles,
                                        selectedGarageVehicleId = uiState.selectedGarageVehicleId,
                                        activeGarageSubTab = uiState.activeGarageSubTab,
                                        activeToolModal = uiState.activeVehicleToolModal,
                                        userName = userName,
                                        userEmail = userEmail,
                                        remindersCount = uiState.reminders.count { !it.isCompleted },
                                        onSelectTab = viewModel::selectVehicleTab,
                                        onSelectCity = viewModel::updateVehicleCity,
                                        onSelectGarageVehicle = viewModel::selectGarageVehicle,
                                        onSelectGarageSubTab = viewModel::selectGarageSubTab,
                                        onSaveVehicle = viewModel::saveGarageVehicle,
                                        onDeleteVehicle = viewModel::deleteGarageVehicle,
                                        onAttachDocumentToVehicle = viewModel::attachVehicleDocument,
                                        onRemoveDocumentFromVehicle = viewModel::removeVehicleDocument,
                                        onScheduleExpiryReminder = viewModel::scheduleVehicleExpiryReminder,
                                        onOpenPortal = viewModel::openVehiclePortal,
                                        onOpenToolModal = viewModel::openVehicleToolModal,
                                        onSwitchToECourts = {
                                            viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                                        },
                                        onOpenAiChat = { prompt ->
                                            viewModel.openDualDomainAiFromVehicle(prompt, context)
                                        },
                                        onOpenReminders = {
                                            viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                                            viewModel.selectTab(AppTab.MY_CASES)
                                            viewModel.selectMyCasesSubView(MyCasesSubView.CALENDAR)
                                        },
                                        onSignOut = performSignOut,
                                        onShowMessage = viewModel::showMessage,
                                        vehicleLiveState = uiState.vehicleLiveState,
                                        onDismissVehicleLiveCenter = viewModel::dismissNativeVehicleLiveCenter,
                                        onSelectNativeVehicleService = viewModel::selectNativeVehicleService,
                                        onUpdateLivePlate = viewModel::updateLiveVehiclePlate,
                                        onUpdateLiveChallanSearchMode = viewModel::updateLiveChallanSearchMode,
                                        onUpdateLiveChallanNumber = viewModel::updateLiveChallanNumber,
                                        onUpdateLiveDlNumber = viewModel::updateLiveDlNumber,
                                        onUpdateLiveDlDob = viewModel::updateLiveDlDob,
                                        onUpdateLiveLast5Chassis = viewModel::updateLiveLast5Chassis,
                                        onUpdateLiveVirtualCourtState = viewModel::updateLiveVirtualCourtState,
                                        onUpdateLiveCaptchaInput = viewModel::updateLiveCaptchaInput,
                                        onRefreshLiveVehicleCaptcha = { viewModel.refreshLiveVehicleCaptcha(true) },
                                        onSubmitLiveVehicleLookup = viewModel::submitLiveVehicleLookup,
                                        onAddManualChallan = viewModel::addManualChallan,
                                        onMarkChallanSettled = viewModel::markChallanSettled,
                                        onSyncLiveDataToGarage = viewModel::syncLiveDataToGarage,
                                        onSaveFastagForVehicle = viewModel::saveFastagForVehicle,
                                        onSaveManualDl = viewModel::saveManualDl,
                                        onSchedulePuccReminderByPlate = viewModel::schedulePuccReminderByPlate,
                                        vehicleAiContent = {
                                            AiAssistantScreen(
                                                courtTier = uiState.courtTier,
                                                currentState = uiState.selectedState,
                                                currentDistrict = uiState.selectedDistrict,
                                                currentComplex = uiState.selectedComplex,
                                                states = emptyList(),
                                                districts = emptyList(),
                                                complexes = emptyList(),
                                                caseTypes = emptyList(),
                                                policeStations = emptyList(),
                                                acts = emptyList(),
                                                isLoadingStates = false,
                                                isLoadingDistricts = false,
                                                isLoadingComplexes = false,
                                                isLoadingComplexMetadata = false,
                                                savedCases = emptyList(),
                                                messages = uiState.vehicleChatMessages,
                                                isBusy = uiState.isVehicleAiBusy,
                                                voiceAutoSend = preferences.voiceAutoSend,
                                                lastAiErrorRaw = uiState.lastVehicleAiErrorRaw,
                                                activeAiEngineLabel = uiState.activeVehicleAiEngineLabel,
                                                hasPersonalGeminiApiKey = uiState.hasPersonalGeminiApiKey,
                                                maskedPersonalGeminiApiKey = uiState.maskedPersonalGeminiApiKey,
                                                isTestingAiConnection = uiState.isTestingAiConnection,
                                                aiConnectionTestResult = uiState.aiConnectionTestResult,
                                                sessionDiagnostics = uiState.sessionDiagnostics,
                                                pendingLookup = null,
                                                captchaBitmap = null,
                                                aiCaptchaInput = "",
                                                isLoadingCaptcha = false,
                                                driveState = uiState.driveState,
                                                pendingAttachments = uiState.pendingVehicleAiAttachments,
                                                isLoadingAttachments = uiState.isLoadingVehicleAttachments,
                                                onSelectState = {},
                                                onSelectDistrict = {},
                                                onSelectComplex = {},
                                                onConfirmLookupCourt = {},
                                                onEditLookupCourt = {},
                                                onUpdateLookupQuery = {},
                                                onUpdateLookupYear = {},
                                                onUpdateLookupUnderSection = {},
                                                onUpdateLookupCaveatee = {},
                                                onUpdateLookupStatusFilter = {},
                                                onUpdateLookupCaseType = {},
                                                onUpdateLookupPoliceStation = {},
                                                onUpdateLookupAct = {},
                                                onRetryLookupDropdownSync = {},
                                                onAiCaptchaInputChange = {},
                                                onRefreshAiCaptcha = {},
                                                onSubmitAiLookupCaptcha = {},
                                                onCancelAiLookup = {},
                                                onOpenCaseDetailsFromAiResult = {},
                                                onExplainOrderFromAiResult = {},
                                                onViewOrderInApp = { _, _ -> },
                                                onDownloadOrderToDevice = { _, _ -> },
                                                onSaveOrderCardToDrive = { _, _ -> },
                                                onExplainOlderOrder = { _, _ -> },
                                                onOpenCaseHistoryByCnr = {},
                                                onPickAttachments = {
                                                    vehicleAiAttachmentPickerLauncher.launch(
                                                        arrayOf(
                                                            "application/pdf",
                                                            "image/*",
                                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                            "application/vnd.ms-excel",
                                                            "text/csv",
                                                            "text/comma-separated-values",
                                                            "text/plain",
                                                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                                        )
                                                    )
                                                },
                                                onRemoveAttachment = viewModel::removeVehicleAiAttachment,
                                                onConnectGoogleDrive = { viewModel.connectGoogleDrive(context, userEmail) },
                                                onSavePendingToCaseVault = { jobKey ->
                                                    viewModel.executePendingArchiveToLocalVault(context, jobKey)
                                                },
                                                onRetryPendingDriveUpload = { jobKey ->
                                                    viewModel.retryPendingArchiveToGoogleDrive(context, jobKey)
                                                },
                                                onSendPrompt = { prompt -> viewModel.sendVehicleAiPrompt(prompt, context) },
                                                onNavigateToTab = { tab ->
                                                    viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                                                    viewModel.selectTab(tab)
                                                },
                                                onTestAiConnection = viewModel::testAiConnection,
                                                onOpenAiSettings = {
                                                    viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                                                    viewModel.openAiSettings()
                                                },
                                                onVoiceError = viewModel::showMessage,
                                                chatSessions = uiState.vehicleChatSessions,
                                                activeChatSessionId = uiState.activeVehicleChatSessionId,
                                                onOpenChatSession = viewModel::openVehicleChatSession,
                                                onStartNewChat = viewModel::startNewVehicleAiChat,
                                                onDeleteChatSession = viewModel::deleteVehicleChatSession,
                                                onAskAiAboutChatSession = { session ->
                                                    viewModel.askVehicleAiAboutChatSession(session, context)
                                                },
                                                onUpdateChatMessageText = viewModel::updateVehicleAiChatMessageText,
                                                appConfig = uiState.appConfig,
                                                aiMemoriesCount = uiState.vehicleAiMemories.count { it.isActive },
                                                quickActionScripts = uiState.appScripts,
                                                onOpenAiMemory = {},
                                                onOpenAppScripts = {
                                                    viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                                                    viewModel.openDrawerDestination(DrawerDestination.APP_SCRIPTS)
                                                },
                                                onRunAppScript = { scriptId ->
                                                    viewModel.runAppScriptById(scriptId, context)
                                                },
                                                isFullScreen = effectiveVehicleAiFullScreen,
                                                onToggleFullScreen = { enabled ->
                                                    isVehicleAiFullScreen = enabled
                                                },
                                                onToggleVoiceAutoSend = { enabled ->
                                                    viewModel.saveUserPreferences(preferences.copy(voiceAutoSend = enabled))
                                                },
                                                onOpenVehiclePortal = viewModel::openVehiclePortal,
                                                onSaveVehicleFromAiCard = viewModel::saveVehicleFromAiCard,
                                                onOpenMyGarage = {
                                                    viewModel.selectVehicleTab(VehicleTab.MY_GARAGE)
                                                },
                                                agentDomain = AiAgentDomain.EVEHICLE,
                                                vehicleCity = uiState.vehicleCity,
                                                garageVehiclesCount = uiState.garageVehicles.size,
                                                vehicleMemories = uiState.vehicleAiMemories,
                                                onSaveVehicleMemory = { id, title, content, category, pinned ->
                                                    viewModel.addOrUpdateVehicleAiMemory(
                                                        title = title,
                                                        content = content,
                                                        category = category,
                                                        isPinned = pinned,
                                                        source = "USER",
                                                        existingId = id
                                                    )
                                                },
                                                onDeleteVehicleMemory = viewModel::deleteVehicleAiMemory,
                                                onToggleVehicleMemoryPin = viewModel::toggleVehicleAiMemoryPin,
                                                onToggleVehicleMemoryActive = viewModel::toggleVehicleAiMemoryActive,
                                                onClearAllVehicleMemories = viewModel::clearAllVehicleAiMemories,
                                                vehicleLiveState = uiState.vehicleLiveState,
                                                onUpdateVehicleLiveLast5Chassis = viewModel::updateLiveLast5Chassis,
                                                onUpdateVehicleLiveCaptchaInput = viewModel::updateLiveCaptchaInput,
                                                onRefreshVehicleLiveCaptcha = { viewModel.refreshLiveVehicleCaptcha(true) },
                                                onSubmitVehicleLiveLookup = viewModel::submitLiveVehicleLookup
                                            )
                                        }
                                    )
                                }

                                else -> {
                                    AnimatedContent(
                                        targetState = uiState.activeTab,
                                        transitionSpec = {
                                            val forward = targetState.ordinal >= initialState.ordinal
                                            val enterSlide = slideInHorizontally(
                                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                                initialOffsetX = { fullWidth -> if (forward) fullWidth / 5 else -fullWidth / 5 }
                                            )
                                            val exitSlide = slideOutHorizontally(
                                                animationSpec = tween(200, easing = FastOutSlowInEasing),
                                                targetOffsetX = { fullWidth -> if (forward) -fullWidth / 7 else fullWidth / 7 }
                                            )
                                            (enterSlide + fadeIn(tween(240)) + scaleIn(initialScale = 0.985f, animationSpec = tween(260))) togetherWith
                                                (exitSlide + fadeOut(tween(180)) + scaleOut(targetScale = 0.985f, animationSpec = tween(200)))
                                        },
                                        label = "main_tab_transition"
                                    ) { currentTab ->
                                    when (currentTab) {
                                        AppTab.AI -> AiAssistantScreen(
                                            courtTier = uiState.courtTier,
                                            currentState = uiState.selectedState,
                                            currentDistrict = uiState.selectedDistrict,
                                            currentComplex = uiState.selectedComplex,
                                            states = stateLabels,
                                            districts = districtLabels,
                                            complexes = complexLabels,
                                            caseTypes = caseTypeLabels,
                                            policeStations = policeStationLabels,
                                            acts = actLabels,
                                            isLoadingStates = uiState.isLoadingStates,
                                            isLoadingDistricts = uiState.isLoadingDistricts,
                                            isLoadingComplexes = uiState.isLoadingComplexes,
                                            isLoadingComplexMetadata = uiState.isLoadingComplexMetadata,
                                            savedCases = savedCases,
                                            messages = uiState.chatMessages,
                                            isBusy = uiState.isAiBusy,
                                            voiceAutoSend = preferences.voiceAutoSend,
                                            lastAiErrorRaw = uiState.lastAiErrorRaw,
                                            activeAiEngineLabel = uiState.activeAiEngineLabel,
                                            hasPersonalGeminiApiKey = uiState.hasPersonalGeminiApiKey,
                                            maskedPersonalGeminiApiKey = uiState.maskedPersonalGeminiApiKey,
                                            isTestingAiConnection = uiState.isTestingAiConnection,
                                            aiConnectionTestResult = uiState.aiConnectionTestResult,
                                            sessionDiagnostics = uiState.sessionDiagnostics,
                                            pendingLookup = uiState.pendingAiLookup,
                                            captchaBitmap = uiState.captchaBitmap,
                                            aiCaptchaInput = uiState.aiCaptchaInput,
                                            isLoadingCaptcha = uiState.isLoadingCaptcha,
                                            driveState = uiState.driveState,
                                            pendingAttachments = uiState.pendingAiAttachments,
                                            isLoadingAttachments = uiState.isLoadingAttachments,
                                            onSelectState = viewModel::selectStateByLabel,
                                            onSelectDistrict = viewModel::selectDistrictByLabel,
                                            onSelectComplex = viewModel::selectComplexByLabel,
                                            onConfirmLookupCourt = viewModel::confirmAiLookupCourt,
                                            onEditLookupCourt = viewModel::editAiLookupCourt,
                                            onUpdateLookupQuery = viewModel::updateAiLookupQuery,
                                            onUpdateLookupYear = viewModel::updateAiLookupYear,
                                            onUpdateLookupUnderSection = viewModel::updateAiLookupUnderSection,
                                            onUpdateLookupCaveatee = viewModel::updateAiLookupCaveatee,
                                            onUpdateLookupStatusFilter = viewModel::updateAiLookupStatusFilter,
                                            onUpdateLookupCaseType = viewModel::updateAiLookupCaseType,
                                            onUpdateLookupPoliceStation = viewModel::updateAiLookupPoliceStation,
                                            onUpdateLookupAct = viewModel::updateAiLookupAct,
                                            onRetryLookupDropdownSync = viewModel::retryAiLookupDropdownSync,
                                            onAiCaptchaInputChange = viewModel::updateAiCaptchaInput,
                                            onRefreshAiCaptcha = viewModel::refreshAiLookupCaptcha,
                                            onSubmitAiLookupCaptcha = { viewModel.submitAiLookupCaptcha(context) },
                                            onCancelAiLookup = viewModel::cancelAiLookup,
                                            onOpenCaseDetailsFromAiResult = viewModel::openCaseDetailsFromAiResult,
                                            onExplainOrderFromAiResult = { record ->
                                                viewModel.fetchAndExplainOrderFromAiResult(context, record)
                                            },
                                            onViewOrderInApp = { cnr, orderNum ->
                                                viewModel.openAiOrderInAppViewer(context, cnr, orderNum)
                                            },
                                            onDownloadOrderToDevice = { cnr, orderNum ->
                                                viewModel.downloadAiOrderCardToDownloads(context, cnr, orderNum)
                                            },
                                            onSaveOrderCardToDrive = { cnr, orderNum ->
                                                viewModel.saveAiOrderCardToDrive(context, cnr, orderNum)
                                            },
                                            onExplainOlderOrder = { cnr, orderNum ->
                                                viewModel.explainOlderOrderInChat(context, cnr, orderNum)
                                            },
                                            onOpenCaseHistoryByCnr = viewModel::openAiFetchedCaseHistory,
                                            onPickAttachments = {
                                                aiAttachmentPickerLauncher.launch(
                                                    arrayOf(
                                                        "application/pdf",
                                                        "image/*",
                                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                        "application/vnd.ms-excel",
                                                        "text/csv",
                                                        "text/comma-separated-values",
                                                        "text/plain",
                                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                                    )
                                                )
                                            },
                                            onRemoveAttachment = viewModel::removeAiAttachment,
                                            onConnectGoogleDrive = { viewModel.connectGoogleDrive(context, userEmail) },
                                            onSavePendingToCaseVault = { jobKey ->
                                                viewModel.executePendingArchiveToLocalVault(context, jobKey)
                                            },
                                            onRetryPendingDriveUpload = { jobKey ->
                                                viewModel.retryPendingArchiveToGoogleDrive(context, jobKey)
                                            },
                                            onSendPrompt = { prompt -> viewModel.sendAiPrompt(prompt, context) },
                                            onNavigateToTab = viewModel::selectTab,
                                            onTestAiConnection = viewModel::testAiConnection,
                                            onOpenAiSettings = viewModel::openAiSettings,
                                            onVoiceError = viewModel::showMessage,
                                            chatSessions = uiState.chatSessions,
                                            activeChatSessionId = uiState.activeChatSessionId,
                                            onOpenChatSession = viewModel::openChatSession,
                                            onStartNewChat = viewModel::startNewAiChat,
                                            onDeleteChatSession = viewModel::deleteChatSession,
                                            onAskAiAboutChatSession = { session ->
                                                viewModel.askAiAboutChatSession(session, context)
                                            },
                                            onUpdateChatMessageText = viewModel::updateAiChatMessageText,
                                            appConfig = uiState.appConfig,
                                            aiMemoriesCount = uiState.aiMemories.count { it.isActive },
                                            quickActionScripts = uiState.appScripts,
                                            onOpenAiMemory = { viewModel.openDrawerDestination(DrawerDestination.AI_MEMORY) },
                                            onOpenAppScripts = { viewModel.openDrawerDestination(DrawerDestination.APP_SCRIPTS) },
                                            onRunAppScript = { scriptId ->
                                                viewModel.runAppScriptById(scriptId, context)
                                            },
                                            isFullScreen = effectiveAiFullScreen,
                                            onToggleFullScreen = { enabled ->
                                                isAiChatFullScreen = enabled
                                            },
                                            onToggleVoiceAutoSend = { enabled ->
                                                viewModel.saveUserPreferences(preferences.copy(voiceAutoSend = enabled))
                                            },
                                            voiceTriggerNonce = aiVoiceTriggerNonce,
                                            onOpenVehiclePortal = viewModel::openVehiclePortal,
                                            onSaveVehicleFromAiCard = viewModel::saveVehicleFromAiCard,
                                            onOpenMyGarage = {
                                                viewModel.switchWorkspaceMode(AppWorkspaceMode.VEHICLE_INFO)
                                                viewModel.selectVehicleTab(VehicleTab.MY_GARAGE)
                                            },
                                            vehicleLiveState = uiState.vehicleLiveState,
                                            onUpdateVehicleLiveLast5Chassis = viewModel::updateLiveLast5Chassis,
                                            onUpdateVehicleLiveCaptchaInput = viewModel::updateLiveCaptchaInput,
                                            onRefreshVehicleLiveCaptcha = { viewModel.refreshLiveVehicleCaptcha(true) },
                                            onSubmitVehicleLiveLookup = viewModel::submitLiveVehicleLookup
                                        )

                                        AppTab.CASE_STATUS -> CaseStatusScreen(
                                            courtTier = uiState.courtTier,
                                            states = stateLabels,
                                            districts = districtLabels,
                                            complexes = complexLabels,
                                            caseTypes = caseTypeLabels,
                                            policeStations = policeStationLabels,
                                            acts = actLabels,
                                            selectedState = uiState.selectedState,
                                            selectedDistrict = uiState.selectedDistrict,
                                            selectedComplex = uiState.selectedComplex,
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
                                            liveSyncError = uiState.liveSyncError,
                                            lastSyncedTime = uiState.lastSyncedTime,
                                            isLoadingStates = uiState.isLoadingStates,
                                            isLoadingDistricts = uiState.isLoadingDistricts,
                                            isLoadingComplexes = uiState.isLoadingComplexes,
                                            isLoadingComplexMetadata = uiState.isLoadingComplexMetadata,
                                            isSubmitting = uiState.isSubmittingCaseStatus,
                                            captchaBitmap = uiState.captchaBitmap,
                                            captchaInput = uiState.captchaInput,
                                            isLoadingCaptcha = uiState.isLoadingCaptcha,
                                            results = uiState.caseStatusResults,
                                            hasSearched = uiState.hasSearchedCaseStatus,
                                            onSelectState = viewModel::selectStateByLabel,
                                            onSelectDistrict = viewModel::selectDistrictByLabel,
                                            onSelectComplex = viewModel::selectComplexByLabel,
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
                                            onSearchLiveActs = viewModel::searchLiveActs,
                                            onActNameChange = viewModel::updateSelectedActName,
                                            onUnderSectionChange = viewModel::updateUnderSection,
                                            onCaveatSearchTypeChange = viewModel::updateCaveatSearchType,
                                            onCaveateeChange = viewModel::updateCaveateeText,
                                            onCaptchaInputChange = viewModel::updateCaptchaInput,
                                            onRefreshCaptcha = viewModel::refreshCaptcha,
                                            onRefreshLiveJurisdiction = viewModel::refreshLiveJurisdiction,
                                            onRetryDropdownSync = viewModel::retryLiveDropdownSync,
                                            onExecuteSearch = { viewModel.executeCaseStatusSearch() },
                                            onResetForm = viewModel::resetCaseStatusForm,
                                            onOpenCaseHistory = viewModel::openCaseHistory,
                                            onSaveCase = viewModel::saveDirectoryCaseToMyCases,
                                            onOpenLivePortal = viewModel::openLivePortal,
                                            appConfig = uiState.appConfig
                                        )

                                        AppTab.CAUSE_LIST -> CauseListScreen(
                                            courtTier = uiState.courtTier,
                                            states = stateLabels,
                                            districts = districtLabels,
                                            complexes = complexLabels,
                                            groupedCourts = groupedCourts,
                                            selectedState = uiState.selectedState,
                                            selectedDistrict = uiState.selectedDistrict,
                                            selectedComplex = uiState.selectedComplex,
                                            selectedCourtHall = uiState.selectedCourtHall,
                                            dateIso = uiState.causeListDateIso,
                                            selectedType = uiState.selectedCauseListType,
                                            entries = uiState.causeListResults,
                                            hasFetched = uiState.hasFetchedCauseList,
                                            inlineSearchQuery = uiState.causeListInlineSearch,
                                            isLoadingStates = uiState.isLoadingStates,
                                            isLoadingDistricts = uiState.isLoadingDistricts,
                                            isLoadingComplexes = uiState.isLoadingComplexes,
                                            isLoadingCourts = uiState.isLoadingCourts,
                                            isSubmitting = uiState.isSubmittingCauseList,
                                            captchaBitmap = uiState.captchaBitmap,
                                            captchaInput = uiState.captchaInput,
                                            isLoadingCaptcha = uiState.isLoadingCaptcha,
                                            liveSyncError = uiState.liveSyncError,
                                            lastSyncedTime = uiState.lastSyncedTime,
                                            onSelectState = viewModel::selectStateByLabel,
                                            onSelectDistrict = viewModel::selectDistrictByLabel,
                                            onSelectComplex = viewModel::selectComplexByLabel,
                                            onSelectCourtHall = viewModel::selectCauseListCourtByLabel,
                                            onSelectDate = viewModel::updateCauseListDate,
                                            onCaptchaInputChange = viewModel::updateCaptchaInput,
                                            onRefreshCaptcha = viewModel::refreshCaptcha,
                                            onRefreshLiveJurisdiction = viewModel::refreshLiveJurisdiction,
                                            onRetryDropdownSync = viewModel::retryLiveDropdownSync,
                                            onFetchCauseList = { viewModel.fetchCauseList(it) },
                                            onInlineSearchChange = viewModel::updateCauseListInlineSearch,
                                            onOpenCaseHistory = viewModel::openCaseHistory,
                                            onSaveEntry = viewModel::saveCauseListEntryToMyCases,
                                            onAskAiBrief = viewModel::askAiAboutCauseList,
                                            onOpenLivePortal = viewModel::openLivePortal,
                                            autoSwitchBanner = uiState.causeListAutoSwitchBanner,
                                            smartAutoSwitchEnabled = uiState.appConfig.smartCivilCriminalAutoSwitch,
                                            onDismissAutoSwitchBanner = viewModel::dismissCauseListAutoSwitchBanner,
                                            appConfig = uiState.appConfig
                                        )

                                        AppTab.MY_CASES -> MyCasesScreen(
                                            casesState = casesState,
                                            holidays = holidays,
                                            reminders = uiState.reminders,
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
                                            onOpenAddReminder = { dateIso, existing ->
                                                viewModel.openAddReminderDialog(dateIso, existing)
                                            },
                                            onToggleReminderCompleted = { reminderId ->
                                                viewModel.toggleReminderCompleted(reminderId)
                                            },
                                            onDeleteReminder = viewModel::deleteReminder,
                                            onOpenCaseDetail = viewModel::openCaseDetail,
                                            onCloseCaseDetail = viewModel::closeCaseDetail,
                                            onUpdateCase = viewModel::updateExistingCase,
                                            onDeleteSingleCase = viewModel::deleteSingleCase,
                                            onAskAiAboutCase = viewModel::askAiAboutCase,
                                            onOpenFullHistory = viewModel::openCaseHistory,
                                            onMarkHoliday = viewModel::markCalendarHoliday,
                                            onRemoveHoliday = viewModel::removeCalendarHoliday,
                                            caseExtrasById = uiState.caseExtrasById,
                                            isBatchRefreshing = uiState.isBatchRefreshingCases,
                                            onRequestMorningBrief = { viewModel.requestTodaysCourtBrief(context) },
                                            onOpenAdvocateTool = viewModel::openDrawerDestination,
                                            onSaveCaseExtras = viewModel::saveCaseAdvocateExtras,
                                            onOpenDraftingForCase = viewModel::openLegalDraftingForCase,
                                            onSummarizeVoiceNoteWithAi = { c, note ->
                                                viewModel.summarizeVoiceNoteWithAi(c, note, context)
                                            },
                                            onCreateReminderFromNote = viewModel::scheduleQuickReminderAlarm,
                                            onBatchRefreshCases = viewModel::batchRefreshSavedCases,
                                            onDismissCaseChangeAlert = viewModel::dismissCaseChangeAlert,
                                            onClearAllChangeAlerts = viewModel::clearAllCaseChangeAlerts,
                                            onShareWhatsAppUpdate = { c -> viewModel.shareCaseWhatsAppUpdate(context, c) },
                                            onShowMessage = viewModel::showMessage,
                                            appConfig = uiState.appConfig
                                        )
                                    }
                                    }
                                }
                            }
                                }
                            }

                            // Live Developer & Debug Telemetry HUD (only when Developer Mode + Live HUD are ON and not full-screen)
                            if (uiState.appConfig.developerModeEnabled && uiState.appConfig.showLiveDebugHud && !isOverlayScreen && !effectiveAiFullScreen) {
                                DeveloperDebugHudBar(
                                    telemetry = uiState.debugTelemetry,
                                    aiEngineLabel = uiState.activeAiEngineLabel,
                                    memoriesCount = uiState.aiMemories.count { it.isActive },
                                    activeScriptsCount = uiState.appScripts.count { it.enabled },
                                    onOpenScripts = { viewModel.openDrawerDestination(DrawerDestination.APP_SCRIPTS) },
                                    onOpenSettings = { viewModel.openDrawerDestination(DrawerDestination.SETTINGS) },
                                    modifier = Modifier.align(Alignment.TopCenter)
                                )
                            }

                            // Bottom overlays: Dynamic Floating Script Bar + Smart Clipboard CNR Detector Pill
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (floatingBarScriptButtons.isNotEmpty()) {
                                    DynamicScriptButtonRibbon(
                                        buttons = floatingBarScriptButtons,
                                        isFloatingBar = true,
                                        onClickButton = { btn -> viewModel.runScriptUiButton(btn, context) },
                                        onRemoveDynamicButton = viewModel::removeDynamicScriptButton,
                                        onOpenScriptsStudio = {
                                            viewModel.openDrawerDestination(DrawerDestination.APP_SCRIPTS)
                                        }
                                    )
                                }
                                if (!isOverlayScreen && uiState.appConfig.smartClipboardCnrDetector) {
                                    SmartClipboardCnrBanner(
                                        detectedCnr = detectedClipboardCnr,
                                        onSearchCnr = { cnr ->
                                            dismissedClipboardCnr = cnr
                                            detectedClipboardCnr = null
                                            viewModel.searchClipboardCnr(cnr)
                                        },
                                        onDismiss = {
                                            dismissedClipboardCnr = detectedClipboardCnr
                                            detectedClipboardCnr = null
                                        }
                                    )
                                }
                            }

                            if (uiState.isLoadingCaseHistory) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.35f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 6.dp
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            CircularProgressIndicator()
                                            Text(
                                                text = "Fetching live Case History…",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            activeRingingAlarm?.let { ringing ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFF071B49),
                                    border = BorderStroke(1.5.dp, Color(0xFF00D5E8)),
                                    shadowElevation = 10.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.NotificationsActive,
                                                contentDescription = null,
                                                tint = Color(0xFF00D5E8),
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Alarm Ringing • ${formatReminderTime12h(ringing.timeText)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF00D5E8)
                                                )
                                                Text(
                                                    text = ringing.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (ringing.reminderId != "test_alarm_preview") {
                                                Button(
                                                    onClick = { ReminderAlarmService.completeActiveAlarm(context, ringing) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Color(0xFF168653),
                                                        contentColor = Color.White
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier.weight(1f).height(38.dp)
                                                ) {
                                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Done", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                }
                                                OutlinedButton(
                                                    onClick = { ReminderAlarmService.snoozeActiveAlarm(context, ringing) },
                                                    border = BorderStroke(1.dp, Color(0xFF00D5E8)),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier.height(38.dp)
                                                ) {
                                                    Text("Snooze 5m", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            Button(
                                                onClick = { ReminderAlarmService.stopActiveAlarm(context) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(0xFFDC3545),
                                                    contentColor = Color.White
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.weight(1f).height(38.dp)
                                            ) {
                                                Icon(Icons.Filled.AlarmOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Stop", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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

        if (uiState.showAddCaseDialog) {
            AddCaseDialog(
                defaultTier = uiState.courtTier,
                defaultState = uiState.selectedState,
                defaultDistrict = uiState.selectedDistrict,
                defaultComplex = uiState.selectedComplex,
                liveStates = stateLabels,
                liveDistricts = districtLabels,
                prefillDateIso = uiState.addCasePrefillDate,
                onDismiss = viewModel::closeAddCaseDialog,
                onSave = viewModel::createManualCase
            )
        }

        if (uiState.showAddReminderDialog) {
            AddReminderDialog(
                prefillDateIso = uiState.addReminderPrefillDate,
                existingReminder = uiState.editingReminder,
                onDismiss = viewModel::closeAddReminderDialog,
                onSave = viewModel::saveReminder
            )
        }

        uiState.activeOrderViewer?.let { viewerState ->
            InAppOrderViewerDialog(
                state = viewerState,
                onClose = viewModel::closeOrderInAppViewer,
                onDownload = { viewModel.downloadActiveViewerOrderToDownloads(context) },
                onRetry = {
                    viewModel.openOrderInAppViewer(
                        context = context,
                        record = viewerState.record,
                        order = viewerState.order,
                        fromCaseHistory = viewerState.openedFromCaseHistory
                    )
                },
                onSwitchOrder = { nextOrder ->
                    viewModel.switchOrderInAppViewer(context, nextOrder)
                },
                onExplainOrderWithAi = { rec, order ->
                    viewModel.explainOrderFromCaseHistory(context, rec, order)
                },
                onNotify = viewModel::showMessage,
                lowGlareMode = uiState.courtroomLowGlareMode,
                onToggleLowGlare = viewModel::toggleCourtroomLowGlare
            )
        }

        if (uiState.showWhatsNewV2Dialog) {
            WhatsNewV2Dialog(
                onDismiss = viewModel::dismissWhatsNewV2,
                onOpenTool = { dest ->
                    viewModel.dismissWhatsNewV2()
                    viewModel.openDrawerDestination(dest)
                }
            )
        }

        uiState.activeScriptResultPopup?.let { popup ->
            ScriptResultPopupDialog(
                popup = popup,
                onDismiss = viewModel::dismissScriptResultPopup,
                onAskAiWithResult = { prompt ->
                    viewModel.dismissScriptResultPopup()
                    viewModel.askAiFromTool(prompt, context)
                },
                onNotify = viewModel::showMessage
            )
        }
    }
}
