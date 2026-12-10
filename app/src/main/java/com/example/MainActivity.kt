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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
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
import com.example.data.AppCustomizationEngine
import com.example.data.AppTab
import com.example.data.AppWorkspaceMode
import com.example.data.CasesRepository
import com.example.data.DrawerDestination
import com.example.data.GroupedCourtItem
import com.example.data.LocalSettingsStore
import com.example.data.LocalUserDataStore
import com.example.data.MyCasesSubView
import com.example.data.UiState
import com.example.data.formatReminderTime12h
import com.example.extensions.ocr.ScreenCaptureProvider
import com.example.firebase.configureAppCheck
import com.example.network.ECourtsLiveClient
import com.example.network.ECourtsWebViewBridge
import com.example.ui.components.AddCaseDialog
import com.example.ui.components.AddReminderDialog
import com.example.ui.components.ECourtsBottomBar
import com.example.ui.components.ECourtsNavigationRail
import com.example.ui.components.ECourtsTopBar
import com.example.ui.components.InAppOrderViewerDialog
import com.example.ui.components.QuickCommandPaletteDialog
import com.example.ui.components.RightShortcutsDrawerSheet
import com.example.ui.components.SmartClipboardCnrBanner
import com.example.ui.components.WhatsNewV2Dialog
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CaseHistoryScreen
import com.example.ui.screens.CaseStatusScreen
import com.example.ui.screens.CauseListScreen
import com.example.ui.screens.DeveloperDebugHudBar
import com.example.ui.screens.DrawerToolScreen
import com.example.ui.screens.ECourtsDrawerSheet
import com.example.ui.screens.ExtensionConfirmationDialog
import com.example.ui.screens.InjectedUiButtonsDock
import com.example.data.ActiveVehicleToolModal
import com.example.data.VehicleDrawerDestination
import com.example.data.VehiclePortalKind
import com.example.data.VehicleTab
import com.example.ui.screens.InteractiveVehiclePortalDialog
import com.example.ui.screens.LiveGovtPortalScreen
import com.example.ui.screens.MyCasesScreen
import com.example.ui.screens.VehicleAiChatScreen
import com.example.ui.screens.VehicleDrawerSheet
import com.example.ui.screens.VehicleInfoHubScreen
import com.example.ui.screens.VehicleSettingsHubScreen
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
    private var pendingWidgetDeepLink by mutableStateOf<WidgetDeepLinkRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)
        ScreenCaptureProvider.attachActivity(this)
        WidgetDeepLink.parse(intent)?.let { req ->
            pendingWidgetDeepLink = req
            WidgetDeepLink.clearFromIntent(intent)
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            ECourtsRoot(
                pendingWidgetDeepLink = pendingWidgetDeepLink,
                onConsumeWidgetDeepLink = { pendingWidgetDeepLink = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        WidgetDeepLink.parse(intent)?.let { req ->
            pendingWidgetDeepLink = req
            WidgetDeepLink.clearFromIntent(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        ScreenCaptureProvider.attachActivity(this)
    }

    override fun onDestroy() {
        ScreenCaptureProvider.detachActivity(this)
        super.onDestroy()
    }
}

@Composable
private fun ECourtsRoot(
    pendingWidgetDeepLink: WidgetDeepLinkRequest? = null,
    onConsumeWidgetDeepLink: () -> Unit = {}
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
    pendingWidgetDeepLink: WidgetDeepLinkRequest? = null,
    onConsumeWidgetDeepLink: () -> Unit = {}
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
    val vehicleDrawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val rightShortcutsDrawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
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

    LaunchedEffect(pendingWidgetDeepLink) {
        val req = pendingWidgetDeepLink ?: return@LaunchedEffect
        viewModel.handleWidgetDeepLink(req, context)
        onConsumeWidgetDeepLink()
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
    val visibleTabs = remember(uiState.appConfig) { AppCustomizationEngine.visibleTabs(uiState.appConfig) }
    val visibleSearchModes = remember(uiState.appConfig) { AppCustomizationEngine.visibleSearchModes(uiState.appConfig) }

    val isRightDrawerSwipeAllowed = uiState.appConfig.floatingShortcutBubbleEnabled &&
        if (uiState.activeWorkspaceMode == AppWorkspaceMode.VEHICLE_INFO) {
            !vehicleDrawerState.isOpen && uiState.interactiveVehiclePortal == null
        } else {
            !drawerState.isOpen && !isOverlayActive
        }

    ECourtsAiTheme(
        themeMode = preferences.themeEnum,
        readingFontScale = uiState.readingFontScale
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ModalNavigationDrawer(
                drawerState = rightShortcutsDrawerState,
                gesturesEnabled = rightShortcutsDrawerState.isOpen || isRightDrawerSwipeAllowed,
                drawerContent = {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        RightShortcutsDrawerSheet(
                            shortcuts = uiState.shortcuts,
                            activeWorkspace = uiState.activeWorkspaceMode,
                            currentCourtTier = uiState.courtTier,
                            currentState = uiState.selectedState,
                            currentDistrict = uiState.selectedDistrict,
                            currentComplex = uiState.selectedComplex,
                            currentCourtHall = uiState.selectedCourtHall,
                            signPadAtBottom = uiState.appConfig.rightDrawerSignPadAtBottom,
                            onToggleSignPadPosition = {
                                viewModel.updateAppCustomizationConfig { cfg ->
                                    cfg.copy(rightDrawerSignPadAtBottom = !cfg.rightDrawerSignPadAtBottom)
                                }
                            },
                            onExecuteShortcut = { sc -> viewModel.executeShortcut(sc, context) },
                            onAssignGestureSign = viewModel::assignGestureSignToShortcut,
                            onCreateShortcutWithSign = viewModel::createShortcutWithGestureSign,
                            onSaveCurrentCourtShortcut = {
                                viewModel.saveCurrentCourtAsShortcut(
                                    customTitle = null,
                                    pinToHomeScreen = false,
                                    context = context
                                )
                            },
                            onPinToHomeScreen = { sc ->
                                viewModel.pinShortcutToAndroidHomeScreen(sc, context)
                            },
                            onOpenCommandPalette = viewModel::openCommandPalette,
                            onOpenShortcutManager = {
                                if (uiState.activeWorkspaceMode == AppWorkspaceMode.VEHICLE_INFO) {
                                    viewModel.closeVehicleSettings()
                                    viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                                }
                                viewModel.openDrawerDestination(DrawerDestination.SHORTCUT_MANAGER)
                            },
                            onCloseDrawer = { scope.launch { rightShortcutsDrawerState.close() } }
                        )
                    }
                }
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        if (uiState.activeWorkspaceMode == AppWorkspaceMode.VEHICLE_INFO) {
            val primaryGaragePlate = uiState.garageVehicles.firstOrNull()?.registrationNumber
            val activeVehicleEngine = remember(uiState.vehicleThinkingMode, uiState.hasPersonalGeminiApiKey) {
                viewModel.activeVehicleAiEngineLabel()
            }
            ModalNavigationDrawer(
                drawerState = vehicleDrawerState,
                gesturesEnabled = (vehicleDrawerState.isOpen || uiState.interactiveVehiclePortal == null) && !rightShortcutsDrawerState.isOpen,
                drawerContent = {
                    VehicleDrawerSheet(
                        userEmail = userEmail,
                        userName = userName,
                        selectedCity = uiState.selectedVehicleCity,
                        garageVehiclesCount = uiState.garageVehicles.size,
                        isSettingsOpen = uiState.isVehicleSettingsOpen,
                        appConfig = uiState.appConfig,
                        activeWorkspaceMode = uiState.activeWorkspaceMode,
                        onSwitchWorkspace = { mode ->
                            scope.launch { vehicleDrawerState.close() }
                            viewModel.switchWorkspaceMode(mode)
                        },
                        onSelectDestination = { dest ->
                            scope.launch { vehicleDrawerState.close() }
                            when (dest) {
                                VehicleDrawerDestination.LIVE_CHALLAN -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehiclePortal(VehiclePortalKind.ECHALLAN, primaryGaragePlate)
                                }
                                VehicleDrawerDestination.VAHAN_RC -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehiclePortal(VehiclePortalKind.VAHAN_RC, primaryGaragePlate)
                                }
                                VehicleDrawerDestination.PUCC_CHECK -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehiclePortal(VehiclePortalKind.PUCC, primaryGaragePlate)
                                }
                                VehicleDrawerDestination.VIRTUAL_COURT -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehiclePortal(VehiclePortalKind.VIRTUAL_COURT, primaryGaragePlate)
                                }
                                VehicleDrawerDestination.FASTAG_HUB -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehiclePortal(VehiclePortalKind.FASTAG_NHAI, primaryGaragePlate)
                                }
                                VehicleDrawerDestination.SARATHI_DL -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehiclePortal(VehiclePortalKind.SARATHI_DL, primaryGaragePlate)
                                }
                                VehicleDrawerDestination.DRIVING_EXAM -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehicleToolModal(ActiveVehicleToolModal.DRIVING_EXAM)
                                }
                                VehicleDrawerDestination.ROAD_SIGNS -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehicleToolModal(ActiveVehicleToolModal.ROAD_SIGNS)
                                }
                                VehicleDrawerDestination.TRAFFIC_PENALTIES -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehicleToolModal(ActiveVehicleToolModal.TRAFFIC_PENALTIES)
                                }
                                VehicleDrawerDestination.RTO_DIRECTORY -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehicleToolModal(ActiveVehicleToolModal.RTO_DIRECTORY)
                                }
                                VehicleDrawerDestination.RESALE_ESTIMATOR -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehicleToolModal(ActiveVehicleToolModal.RESALE_ESTIMATOR)
                                }
                                VehicleDrawerDestination.FUEL_PRICES -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehicleToolModal(ActiveVehicleToolModal.FUEL_PRICES)
                                }
                                VehicleDrawerDestination.VEHICLE_AI_CHAT -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.selectVehicleTab(VehicleTab.AI)
                                }
                                VehicleDrawerDestination.SHORTCUT_MANAGER -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                                    viewModel.openDrawerDestination(DrawerDestination.SHORTCUT_MANAGER)
                                }
                                VehicleDrawerDestination.AI_MEMORY -> {
                                    viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                                    viewModel.openDrawerDestination(DrawerDestination.AI_MEMORY)
                                }
                                VehicleDrawerDestination.APP_SCRIPTS -> {
                                    viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                                    viewModel.openDrawerDestination(DrawerDestination.APP_SCRIPTS)
                                }
                                VehicleDrawerDestination.SETTINGS -> {
                                    viewModel.openVehicleSettings(null)
                                }
                                VehicleDrawerDestination.CITY_SELECTOR -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehicleToolModal(ActiveVehicleToolModal.CITY_PICKER)
                                }
                                VehicleDrawerDestination.REMINDERS -> {
                                    viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                                    viewModel.selectTab(AppTab.MY_CASES)
                                    viewModel.selectMyCasesSubView(MyCasesSubView.CALENDAR)
                                }
                                VehicleDrawerDestination.PROFILE -> {
                                    viewModel.closeVehicleSettings()
                                    viewModel.openVehicleToolModal(ActiveVehicleToolModal.PROFILE)
                                }
                            }
                        }
                    )
                }
            ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (uiState.isVehicleSettingsOpen) {
                    VehicleSettingsHubScreen(
                        activeSection = uiState.activeVehicleSettingsSection,
                        onSelectSection = viewModel::selectVehicleSettingsSection,
                        onClose = viewModel::closeVehicleSettings,
                        preferences = preferences,
                        userEmail = userEmail,
                        vehicleThinkingMode = uiState.vehicleThinkingMode,
                        activeVehicleEngineLabel = activeVehicleEngine,
                        hasPersonalGeminiApiKey = uiState.hasPersonalGeminiApiKey,
                        maskedPersonalGeminiApiKey = uiState.maskedPersonalGeminiApiKey,
                        isTestingAiConnection = uiState.isTestingAiConnection,
                        aiConnectionTestResult = uiState.aiConnectionTestResult,
                        autoHearingAlarmConfig = uiState.autoHearingAlarmConfig,
                        readingFontScale = uiState.readingFontScale,
                        appConfig = uiState.appConfig,
                        settingsCloudSynced = uiState.appConfig.configUpdatedAtMillis > 0L,
                        memoriesCount = uiState.aiMemories.size,
                        activeScriptsCount = uiState.appScripts.count { it.enabled },
                        totalScriptsCount = uiState.appScripts.size,
                        onUpdateAppConfig = viewModel::updateAppCustomizationConfig,
                        onToggleVehicleTab = viewModel::toggleVehicleTabEnabled,
                        onToggleVehicleDrawerItem = viewModel::toggleVehicleDrawerDestinationVisible,
                        onMoveVehicleDrawerItem = viewModel::moveVehicleDrawerDestination,
                        onApplyVehicleDrawerPreset = viewModel::applyVehicleDrawerPreset,
                        onToggleVehicleMinimalMode = viewModel::toggleVehicleMinimalMode,
                        onResetVehicleSection = viewModel::resetVehicleSettingsSection,
                        onResetAllVehicleSettings = viewModel::resetAllVehicleSettings,
                        onSelectVehicleThinkingMode = viewModel::selectVehicleThinkingMode,
                        onSelectAiPersona = viewModel::updateAiPersona,
                        onSavePreferences = viewModel::saveUserPreferences,
                        onUpdateAutoHearingAlarmConfig = viewModel::updateAutoHearingAlarmConfig,
                        onUpdateReadingFontScale = viewModel::updateReadingFontScale,
                        onSavePersonalGeminiApiKey = viewModel::savePersonalGeminiApiKey,
                        onClearPersonalGeminiApiKey = viewModel::clearPersonalGeminiApiKey,
                        onTestAiConnection = viewModel::testAiConnection,
                        onOpenECourtsSettings = {
                            viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                            viewModel.openDrawerDestination(DrawerDestination.SETTINGS)
                        },
                        onOpenAiMemory = {
                            viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                            viewModel.openDrawerDestination(DrawerDestination.AI_MEMORY)
                        },
                        onOpenAppScripts = {
                            viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                            viewModel.openDrawerDestination(DrawerDestination.APP_SCRIPTS)
                        },
                        onOpenShortcutManager = {
                            viewModel.closeVehicleSettings()
                            viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                            viewModel.openDrawerDestination(DrawerDestination.SHORTCUT_MANAGER)
                        },
                        onShowWhatsNew = viewModel::openWhatsNewV2,
                        onSignOut = performSignOut
                    )
                } else {
                VehicleInfoHubScreen(
                    activeTab = uiState.activeVehicleTab,
                    selectedCity = uiState.selectedVehicleCity,
                    garageVehicles = uiState.garageVehicles,
                    selectedGarageVehicleId = uiState.selectedGarageVehicleId,
                    activeGarageSubTab = uiState.activeGarageSubTab,
                    activeToolModal = uiState.activeVehicleToolModal,
                    userName = userName,
                    userEmail = userEmail,
                    remindersCount = uiState.reminders.count { !it.isCompleted },
                    onSelectTab = viewModel::selectVehicleTab,
                    onSelectCity = viewModel::selectVehicleCity,
                    onSelectGarageVehicle = viewModel::selectGarageVehicle,
                    onSelectGarageSubTab = viewModel::selectGarageSubTab,
                    onSaveVehicle = viewModel::saveGarageVehicle,
                    onDeleteVehicle = viewModel::deleteGarageVehicle,
                    onAttachDocumentToVehicle = viewModel::attachDocumentToVehicle,
                    onRemoveDocumentFromVehicle = viewModel::removeDocumentFromVehicle,
                    onScheduleExpiryReminder = viewModel::scheduleVehicleExpiryReminder,
                    onOpenPortal = viewModel::openVehiclePortal,
                    onOpenToolModal = viewModel::openVehicleToolModal,
                    onSwitchToECourts = { viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS) },
                    onOpenAiChat = viewModel::openVehicleAiWithPrompt,
                    onOpenReminders = {
                        viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                        viewModel.selectTab(AppTab.MY_CASES)
                        viewModel.selectMyCasesSubView(MyCasesSubView.CALENDAR)
                    },
                    onSignOut = performSignOut,
                    onShowMessage = viewModel::showMessage,
                    vehicleLiveState = uiState.vehicleLiveState,
                    onDismissVehicleLiveCenter = viewModel::dismissVehicleLiveCenter,
                    onSelectNativeVehicleService = viewModel::selectNativeVehicleService,
                    onUpdateLivePlate = viewModel::updateLiveVehiclePlate,
                    onUpdateLiveChallanSearchMode = viewModel::updateLiveChallanSearchMode,
                    onUpdateLiveChallanNumber = viewModel::updateLiveChallanNumber,
                    onUpdateLiveDlNumber = viewModel::updateLiveDlNumber,
                    onUpdateLiveDlDob = viewModel::updateLiveDlDob,
                    onUpdateLiveLast5Chassis = viewModel::updateLiveLast5Chassis,
                    onUpdateLiveVirtualCourtState = viewModel::updateLiveVirtualCourtState,
                    onSelectLiveChallanEngine = viewModel::selectLiveChallanEngine,
                    onSelectVirtualCourtDepartment = viewModel::selectVirtualCourtDepartment,
                    onUpdateLiveCaptchaInput = viewModel::updateLiveVehicleCaptchaInput,
                    onRefreshLiveVehicleCaptcha = { viewModel.refreshLiveVehicleCaptcha(forceReload = true) },
                    onSubmitLiveVehicleLookup = viewModel::submitLiveVehicleLookup,
                    onInstantLookupPlate = { plate -> viewModel.instantLookupVehicleByPlate(plate) },
                    onInstantLookupChallanNumber = viewModel::instantLookupChallanByNumber,
                    onInstantLookupDl = viewModel::instantLookupDrivingLicence,
                    onRefreshLiveFuelRates = { viewModel.refreshLiveFuelPrices() },
                    onSearchSingleCityFuelRate = viewModel::searchSingleCityLiveFuelPrice,
                    onMarkChallanSettled = viewModel::markChallanSettled,
                    onSyncLiveDataToGarage = viewModel::syncLiveVehicleDataToGarage,
                    onSchedulePuccReminderByPlate = viewModel::schedulePuccReminderByPlate,
                    onOpenInteractivePortal = viewModel::openInteractiveVehiclePortal,
                    appConfig = uiState.appConfig,
                    onOpenDrawer = { scope.launch { vehicleDrawerState.open() } },
                    vehicleAiContent = {
                        VehicleAiChatScreen(
                            messages = uiState.vehicleChatMessages,
                            sessions = uiState.vehicleChatSessions,
                            activeSessionId = uiState.activeVehicleChatSessionId,
                            selectedCity = uiState.selectedVehicleCity,
                            garageVehiclesCount = uiState.garageVehicles.size,
                            isBusy = uiState.isVehicleAiBusy,
                            draftPrompt = uiState.vehicleAiPromptDraft,
                            thinkingMode = uiState.vehicleThinkingMode,
                            activeEngineLabel = activeVehicleEngine,
                            activePersona = uiState.appConfig.aiPersonaStyle,
                            memories = uiState.aiMemories,
                            appScripts = uiState.appScripts,
                            pendingAttachments = uiState.vehiclePendingAttachments,
                            isLoadingAttachments = uiState.isLoadingVehicleAttachments,
                            vehicleLiveState = uiState.vehicleLiveState,
                            appConfig = uiState.appConfig,
                            voiceAutoSend = preferences.voiceAutoSend,
                            smartActionState = uiState.smartActionState,
                            onDraftChange = viewModel::updateVehicleAiPromptDraft,
                            onSendPrompt = viewModel::sendVehicleAiPrompt,
                            onSelectThinkingMode = viewModel::selectVehicleThinkingMode,
                            onSelectPersona = viewModel::updateAiPersona,
                            onAttachFiles = viewModel::attachVehicleFiles,
                            onRemoveAttachment = viewModel::removeVehicleAttachment,
                            onAddMemory = { title, content ->
                                viewModel.addOrUpdateAiMemory(
                                    title = title,
                                    content = content,
                                    source = "EVEHICLE_USER"
                                )
                            },
                            onDeleteMemory = viewModel::deleteAiMemory,
                            onRunAppScript = { scriptId -> viewModel.runAppScriptById(scriptId, context) },
                            onOpenAppScripts = {
                                viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                                viewModel.openDrawerDestination(DrawerDestination.APP_SCRIPTS)
                            },
                            onUpdateMessageText = viewModel::updateVehicleChatMessageText,
                            onOpenLiveCenterForPlate = viewModel::openVehiclePortal,
                            onOpenInteractivePortal = viewModel::openInteractiveVehiclePortal,
                            onUpdateInlineCaptcha = viewModel::updateLiveVehicleCaptchaInput,
                            onUpdateInlineLast5Chassis = viewModel::updateLiveLast5Chassis,
                            onRefreshInlineCaptcha = { viewModel.refreshLiveVehicleCaptcha(forceReload = true) },
                            onSubmitInlineLiveLookup = viewModel::submitLiveVehicleLookup,
                            onSwitchInlineLookupMode = viewModel::switchInlineVehicleAiLookupMode,
                            onStartNewChat = viewModel::startNewVehicleChat,
                            onOpenSession = viewModel::openVehicleChatSession,
                            onDeleteSession = viewModel::deleteVehicleChatSession,
                            onRecordSmartActionUsed = viewModel::recordSmartActionUsed,
                            onSelectSmartLauncherApp = viewModel::selectSmartLauncherApp,
                            onToggleVoiceAutoSend = { enabled ->
                                viewModel.saveUserPreferences(preferences.copy(voiceAutoSend = enabled))
                            },
                            onToggleAudioAutoRead = viewModel::updateAudioAutoRead,
                            onAudioSpeechRateChange = viewModel::updateAudioSpeechRate,
                            onVoiceLanguageTagChange = viewModel::updateVoiceLanguageTag,
                            onBackToVehicleHome = { viewModel.selectVehicleTab(VehicleTab.HOME) },
                            onOpenDrawer = { scope.launch { vehicleDrawerState.open() } },
                            onSwitchToECourts = { viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS) },
                            onShowMessage = viewModel::showMessage
                        )
                    }
                )
                }
                uiState.interactiveVehiclePortal?.let { portalReq ->
                    InteractiveVehiclePortalDialog(
                        request = portalReq,
                        extractionStatus = uiState.interactivePortalStatus,
                        extractionError = uiState.interactivePortalError,
                        onExtractPayload = viewModel::importInteractivePortalExtraction,
                        onDismiss = viewModel::closeInteractiveVehiclePortal
                    )
                }
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 76.dp)
                )
            }
            }
        } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            // Disable left-edge swipe gestures while browsing the Live Govt Portal or Case History
            // or while the Right Shortcuts Drawer is open so gestures never conflict.
            gesturesEnabled = (drawerState.isOpen || !isOverlayActive) && !rightShortcutsDrawerState.isOpen,
            drawerContent = {
                ECourtsDrawerSheet(
                    userEmail = userEmail,
                    userName = userName,
                    activeDestination = uiState.activeDrawerDestination,
                    onSelectDestination = { dest ->
                        scope.launch { drawerState.close() }
                        viewModel.openDrawerDestination(dest)
                    },
                    appConfig = uiState.appConfig,
                    activeWorkspaceMode = uiState.activeWorkspaceMode,
                    onSwitchWorkspace = { mode ->
                        scope.launch { drawerState.close() }
                        viewModel.switchWorkspaceMode(mode)
                    }
                )
            }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 600.dp
                val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                val isOverlayScreen = uiState.activeCaseHistory != null || uiState.activeLivePortal != null
                val showChromeNav = !isOverlayScreen
                val activeDrawerDest = uiState.activeDrawerDestination
                val showCourtTierSelector = activeDrawerDest == null &&
                    !isOverlayScreen &&
                    uiState.activeTab != AppTab.MY_CASES
                val showBrandBanner = activeDrawerDest != null ||
                    isOverlayScreen ||
                    uiState.activeTab != AppTab.AI
                val headerBrandTitle = if (activeDrawerDest != null) "eCourts AI" else "eCourts"
                val handleSelectBottomTab: (AppTab) -> Unit = { tab ->
                    if (uiState.activeDrawerDestination != null) {
                        viewModel.closeDrawerDestination()
                    }
                    viewModel.selectTab(tab)
                }

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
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
                            brandTitle = headerBrandTitle,
                            onSwitchToVehicleHub = { viewModel.switchWorkspaceMode(AppWorkspaceMode.VEHICLE_INFO) },
                            onOpenShortcutsDrawer = { scope.launch { rightShortcutsDrawerState.open() } }
                        )
                    },
                    bottomBar = {
                        if (!isWideScreen && showChromeNav && !isImeVisible) {
                            ECourtsBottomBar(
                                activeTab = uiState.activeTab,
                                savedCasesCount = savedCases.size,
                                onSelectTab = handleSelectBottomTab,
                                visibleTabs = visibleTabs
                            )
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
                                visibleTabs = visibleTabs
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
                                        screenSnapshot = uiState.lastScreenSnapshot,
                                        onInspectLiveScreen = { viewModel.inspectLiveScreenNow() },
                                        extensionAuditLogs = uiState.extensionAuditLogs,
                                        activeWorkflows = uiState.activeWorkflows,
                                        lastDebugWorkflowResult = uiState.lastDebugWorkflowResult,
                                        registeredEventListeners = viewModel.getRegisteredEventListeners(),
                                        recentObservedEvents = viewModel.getRecentObservedEvents(),
                                        onValidateScriptJson = viewModel::validateScriptJsonInput,
                                        onImportAppScriptJsonWithPermissions = { raw, perms ->
                                            viewModel.importAppScriptJson(raw, perms)
                                        },
                                        onRunAppScriptDebug = { scriptId ->
                                            viewModel.runAppScriptById(scriptId, context, openDebugger = true)
                                        },
                                        onCancelActiveWorkflow = viewModel::cancelActiveWorkflow,
                                        onToggleScriptPermission = viewModel::toggleScriptPermission,
                                        onGrantAllScriptPermissions = viewModel::grantAllScriptPermissions,
                                        onRevokeAllScriptPermissions = viewModel::revokeAllScriptPermissions,
                                        onExportAllScriptsBackupJson = viewModel::exportAllScriptsBackupJson,
                                        onRestoreScriptsBackupJson = viewModel::restoreScriptsFromBackupJson,
                                        onClearExtensionAuditLogs = viewModel::clearExtensionAuditLogs,
                                        onClearDebugWorkflowResult = viewModel::clearDebugWorkflowResult,
                                        activeSettingsSection = uiState.activeSettingsSection,
                                        onSelectSettingsSection = viewModel::selectSettingsSection,
                                        onToggleMainTab = viewModel::toggleMainTabEnabled,
                                        onToggleCourtTierSync = viewModel::toggleCourtTierSync,
                                        onToggleSearchMode = viewModel::toggleCaseSearchModeEnabled,
                                        onToggleDrawerItem = viewModel::toggleDrawerDestinationVisible,
                                        onMoveDrawerItem = viewModel::moveDrawerDestination,
                                        onApplyDrawerPreset = viewModel::applyDrawerPreset,
                                        onToggleMinimalMode = viewModel::toggleMinimalMode,
                                        onResetSettingsSection = viewModel::resetSettingsSection,
                                        onRefreshWidgets = viewModel::refreshAllHomeWidgets,
                                        shortcuts = uiState.shortcuts,
                                        selectedCourtHall = uiState.selectedCourtHall,
                                        selectedComplex = uiState.selectedComplex,
                                        isSyncingShortcutsCloud = uiState.isSyncingShortcutsCloud,
                                        shortcutsCloudSyncedAtMillis = uiState.shortcutsCloudSyncedAtMillis,
                                        onExecuteShortcut = { sc -> viewModel.executeShortcut(sc, context) },
                                        onSaveShortcut = { sc -> viewModel.saveShortcut(sc) },
                                        onSaveCurrentCourtShortcut = { customTitle, pinHome ->
                                            viewModel.saveCurrentCourtAsShortcut(
                                                customTitle = customTitle,
                                                pinToHomeScreen = pinHome,
                                                context = context
                                            )
                                        },
                                        onToggleShortcutEnabled = viewModel::toggleShortcutEnabled,
                                        onToggleShortcutSpeedDialPin = viewModel::toggleShortcutSpeedDialPin,
                                        onMoveShortcutOrder = viewModel::moveShortcutOrder,
                                        onDeleteShortcut = viewModel::deleteShortcut,
                                        onPinShortcutToHomeScreen = { sc ->
                                            viewModel.pinShortcutToAndroidHomeScreen(sc, context)
                                        },
                                        onSyncShortcutsCloudNow = { viewModel.syncShortcutsNowWithCloud(silent = false) },
                                        onResetShortcutsDefaults = viewModel::resetShortcutsToDefaults,
                                        onOpenCommandPalette = viewModel::openCommandPalette,
                                        onAssignGestureSign = viewModel::assignGestureSignToShortcut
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
                                            injectedUiButtons = uiState.injectedUiButtons,
                                            onTriggerInjectedUiButton = { btnId ->
                                                viewModel.triggerInjectedUiButton(btnId, context)
                                            },
                                            aiPromptDraft = uiState.aiPromptDraft,
                                            onAiPromptDraftChange = viewModel::updateAiPromptDraft,
                                            smartActionState = uiState.smartActionState,
                                            onRecordSmartActionUsed = viewModel::recordSmartActionUsed,
                                            onSelectSmartLauncherApp = viewModel::selectSmartLauncherApp,
                                            onToggleVoiceAutoSend = { enabled ->
                                                viewModel.saveUserPreferences(preferences.copy(voiceAutoSend = enabled))
                                            },
                                            onToggleAudioAutoRead = viewModel::updateAudioAutoRead,
                                            onAudioSpeechRateChange = viewModel::updateAudioSpeechRate,
                                            onVoiceLanguageTagChange = viewModel::updateVoiceLanguageTag,
                                            voiceAutoLaunchToken = uiState.voiceAutoLaunchToken,
                                            onConsumeVoiceAutoLaunchToken = viewModel::consumeVoiceAutoLaunchToken,
                                            shortcuts = uiState.shortcuts,
                                            currentCourtHall = uiState.selectedCourtHall,
                                            onExecuteShortcut = { sc -> viewModel.executeShortcut(sc, context) },
                                            onAssignGestureSign = viewModel::assignGestureSignToShortcut,
                                            onCreateShortcutWithSign = viewModel::createShortcutWithGestureSign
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
                                            visibleSearchModes = visibleSearchModes,
                                            isCourtSyncEnabled = AppCustomizationEngine.isCourtTierSyncEnabled(uiState.appConfig, uiState.courtTier),
                                            onEnableCourtSync = { viewModel.toggleCourtTierSync(uiState.courtTier, true) },
                                            onOpenSyncSettings = { viewModel.openDrawerDestination(DrawerDestination.SETTINGS) }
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
                                            serverTodayIso = uiState.sessionDiagnostics.serverTodayIso,
                                            isCourtSyncEnabled = AppCustomizationEngine.isCourtTierSyncEnabled(uiState.appConfig, uiState.courtTier),
                                            onEnableCourtSync = { viewModel.toggleCourtTierSync(uiState.courtTier, true) },
                                            onOpenSyncSettings = { viewModel.openDrawerDestination(DrawerDestination.SETTINGS) },
                                            onSaveCourtShortcut = {
                                                viewModel.saveCurrentCourtAsShortcut(
                                                    customTitle = null,
                                                    pinToHomeScreen = false,
                                                    context = context
                                                )
                                            }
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
                                            onPinCaseShortcut = { c, pinHome ->
                                                viewModel.pinSavedCaseAsShortcut(c, pinToHomeScreen = pinHome, context = context)
                                            },
                                            onShowMessage = viewModel::showMessage
                                        )
                                    }
                                    }
                                }
                            }

                            // v3.0.0 Live Developer & Debug Telemetry HUD (only when Developer Mode + Live HUD are ON)
                            if (uiState.appConfig.developerModeEnabled && uiState.appConfig.showLiveDebugHud && !isOverlayScreen) {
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

                            // v3.0.0 Dynamic Custom Script-Injected UI Buttons Dock (works across all tabs)
                            if (uiState.appConfig.appScriptsEngineEnabled && uiState.injectedUiButtons.isNotEmpty() && !isOverlayScreen) {
                                InjectedUiButtonsDock(
                                    buttons = uiState.injectedUiButtons,
                                    onTriggerButton = { btnId ->
                                        viewModel.triggerInjectedUiButton(btnId, context)
                                    },
                                    onRemoveButton = viewModel::removeInjectedUiButton,
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                                )
                            }

                            // Feature 11: Floating Smart Clipboard CNR Detector Pill (respects Settings toggle)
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
                                    },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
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

        uiState.pendingExtensionConfirmation?.let { pendingConfirm ->
            ExtensionConfirmationDialog(
                request = pendingConfirm,
                onApprove = { edited ->
                    viewModel.respondToPendingConfirmation(approved = true, editedValue = edited)
                },
                onDecline = {
                    viewModel.respondToPendingConfirmation(approved = false)
                }
            )
        }

        if (uiState.isCommandPaletteOpen) {
            QuickCommandPaletteDialog(
                shortcuts = uiState.shortcuts,
                savedCases = savedCases,
                activeWorkspace = uiState.activeWorkspaceMode,
                onDismiss = viewModel::closeCommandPalette,
                onExecuteShortcut = { sc ->
                    viewModel.closeCommandPalette()
                    viewModel.executeShortcut(sc, context)
                },
                onPinToHomeScreen = { sc ->
                    viewModel.pinShortcutToAndroidHomeScreen(sc, context)
                },
                onSaveCurrentCourtShortcut = {
                    viewModel.saveCurrentCourtAsShortcut(
                        customTitle = null,
                        pinToHomeScreen = false,
                        context = context
                    )
                },
                onOpenShortcutManager = {
                    viewModel.closeCommandPalette()
                    viewModel.switchWorkspaceMode(AppWorkspaceMode.ECOURTS)
                    viewModel.openDrawerDestination(DrawerDestination.SHORTCUT_MANAGER)
                }
            )
        }
    }
}
