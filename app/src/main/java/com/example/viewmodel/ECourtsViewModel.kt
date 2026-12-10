package com.example.viewmodel

import android.app.Activity
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAttachmentExtractor
import com.example.ai.AiCourtController
import com.example.ai.AiToolCall
import com.example.ai.LoadedAiAttachment
import com.example.ai.VehicleAiController
import com.example.alarm.ReminderAlarmScheduler
import com.example.alarm.ReminderAlarmState
import com.example.data.ActiveOrderViewerState
import com.example.data.ActiveWorkflowStatus
import com.example.data.AdvocateSearchBy
import com.example.data.AiCaseSearchResultsCard
import com.example.data.AiChatAttachment
import com.example.data.AiChatMessage
import com.example.data.AiChatSession
import com.example.data.AiDriveUploadCard
import com.example.data.AiDriveUploadedFile
import com.example.data.AiLookupStep
import com.example.data.AiMemoryCategory
import com.example.data.AiMemoryItem
import com.example.data.AiOrderExplanationCard
import com.example.data.AiOrderOfferItem
import com.example.data.AiPendingCaseLookup
import com.example.data.AiPersonaStyle
import com.example.data.AiSessionSyncState
import com.example.data.AppCustomizationConfig
import com.example.data.AppExtensionScript
import com.example.data.AppTab
import com.example.data.AutoHearingAlarmConfig
import com.example.data.CachedHearingAlarmTarget
import com.example.data.CalendarHoliday
import com.example.data.CalendarReminder
import com.example.data.CauseListSmartSwitcher
import com.example.data.ChallanPortalEngine
import com.example.data.DynamicUiButtonPlacement
import com.example.data.ExtensionAuditEntry
import com.example.data.ExtensionPermission
import com.example.data.ExtensionValidationResult
import com.example.data.InjectedUiButton
import com.example.data.LiveDebugTelemetry
import com.example.data.PendingExtensionConfirmation
import com.example.data.ScreenViewSnapshot
import com.example.data.ScriptActionStep
import com.example.data.ScriptActionType
import com.example.data.ScriptExecutionLog
import com.example.data.ScriptTriggerEvent
import com.example.data.defaultBuiltInAppScripts
import com.example.data.exportExtensionsBackupJson
import com.example.data.importExtensionsBackupJson
import com.example.data.parseAppExtensionScriptJson
import com.example.data.validateExtensionJson
import com.example.extensions.engine.AuthorizedImageHandle
import com.example.extensions.engine.ConfirmationDecision
import com.example.extensions.engine.ExtensionEvent
import com.example.extensions.engine.ExtensionEventBus
import com.example.extensions.engine.ExtensionPermissionManager
import com.example.extensions.engine.ExtensionWorkflowEngine
import com.example.extensions.engine.RegisteredEventListenerInfo
import com.example.extensions.engine.WorkflowExecutionResult
import com.example.extensions.engine.WorkflowHostBridge
import com.example.extensions.ocr.ImageMetadata
import com.example.extensions.ocr.ImageProcessingEngine
import com.example.extensions.ocr.OcrConfiguration
import com.example.extensions.ocr.OcrEngine
import com.example.extensions.ocr.OcrResult
import com.example.extensions.ocr.PreprocessOptions
import com.example.extensions.ocr.ScreenCaptureProvider
import com.example.ui.components.AdaptiveQuickActionManager
import com.example.ui.components.SmartActionLauncherState
import com.example.ui.components.SmartActionType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import com.example.data.CaseAdvocateExtras
import com.example.data.CaseHistoryRecord
import com.example.data.CaseSearchMode
import com.example.data.CaseStatus
import com.example.data.CaseStatusFilter
import com.example.data.CaseStatusSearchParams
import com.example.data.CaseVoiceNote
import com.example.data.CasesRepository
import com.example.data.CauseListEntry
import com.example.data.CauseListType
import com.example.data.CaveatSearchType
import com.example.data.CourtTier
import com.example.data.DirectoryCaseRecord
import com.example.data.DrawerDestination
import com.example.data.DriveConnectionState
import com.example.data.VehicleDrawerDestination
import com.example.data.VehicleSettingsSection
import com.example.data.ECourtsOption
import com.example.data.ExecutedAction
import com.example.data.FirType
import com.example.data.IndianCourtDirectory
import com.example.data.InterimOrderEntry
import com.example.data.LegalDraftTemplate
import com.example.data.LivePortalRequest
import com.example.data.LocalSettingsStore
import com.example.data.LocalUserDataStore
import com.example.data.MyCasesGroupBy
import com.example.data.MyCasesSubView
import com.example.data.PreTrialType
import com.example.data.SavedCase
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.data.WidgetDocketSnapshot
import com.example.data.WidgetQuickScriptItem
import com.example.data.formatReminderTime12h
import com.example.data.normalizeReminderTime24h
import com.example.data.parseCaseStatus
import com.example.data.parseCourtTier
import com.example.data.parseThemeMode
import com.example.drive.CaseDocxBuilder
import com.example.drive.DEFAULT_DRIVE_ROOT_FOLDER
import com.example.drive.DriveAuthManager
import com.example.drive.DriveAuthOutcome
import com.example.drive.DriveUnauthorizedException
import com.example.drive.GoogleDriveClient
import com.example.drive.LegalDraftBuilder
import com.example.drive.LocalCaseVaultManager
import com.example.drive.MIME_DOCX
import com.example.drive.MIME_PDF
import com.example.drive.VaultFileToWrite
import com.example.data.ActiveVehicleToolModal
import com.example.data.AppCustomizationEngine
import com.example.data.AppWorkspaceMode
import com.example.data.ChallanStatus
import com.example.data.DrawerPreset
import com.example.data.GarageSubTab
import com.example.data.GarageVehicle
import com.example.data.LiveChallanRecord
import com.example.data.LiveCityFuelRate
import com.example.data.LiveDlRecord
import com.example.data.LivePuccRecord
import com.example.data.LiveVahanRcRecord
import com.example.data.NativeVehicleServiceTab
import com.example.data.SettingsSection
import com.example.data.AiVehicleCardData
import com.example.data.VehicleAiThinkingMode
import com.example.data.VehicleDocumentEntry
import com.example.data.VehicleLiveCacheSnapshot
import com.example.data.VehicleLiveFetchState
import com.example.data.VehiclePortalKind
import com.example.data.VehicleReferenceCatalog
import com.example.data.VehicleTab
import com.example.data.VehicleType
import com.example.data.formatIndianPlate
import com.example.data.isValidLiveChallanRecord
import com.example.data.normalizeIndianPlate
import com.example.data.parseFlexibleIndianDateToIso
import com.example.data.parseVehicleType
import com.example.network.ECourtsLiveClient
import com.example.network.ECourtsPortalRoute
import com.example.network.ECourtsSessionDiagnostics
import com.example.network.ECourtsSessionResetException
import com.example.network.EVehicleLiveBridge
import com.example.network.EVehicleResponseParser
import com.example.network.EVehicleRtoApiClient
import com.example.ui.screens.InteractiveVehiclePortalRequest
import com.example.ui.screens.officialPortalRequestFor
import com.example.pdf.CourtOrderPdfExporter
import com.example.pdf.SavedPdfResult
import com.example.shortcuts.AndroidShortcutBridge
import com.example.shortcuts.AppShortcut
import com.example.shortcuts.GestureMatchResult
import com.example.shortcuts.GesturePoint
import com.example.shortcuts.PinShortcutOutcome
import com.example.shortcuts.QuickSettingsTileMode
import com.example.shortcuts.ShortcutActionKind
import com.example.shortcuts.ShortcutEngine
import com.example.shortcuts.ShortcutGestureEngine
import com.example.shortcuts.ShortcutWorkspaceScope
import com.example.widget.TodayDocketWidgetProvider
import com.example.widget.WidgetDeepLink
import com.example.widget.WidgetDeepLinkRequest
import com.example.widget.WidgetUpdateHub
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

private const val TAG = "ECourtsViewModel"
private const val STOP_TIMEOUT_MS = 5000L

data class AppUiState(
    val activeTab: AppTab = AppTab.AI,
    val courtTier: CourtTier = CourtTier.DISTRICT_COURT,

    // Live eCourts India Synchronized Jurisdiction & Rosters (100% live from govt servers)
    val liveStates: List<ECourtsOption> = emptyList(),
    val liveDistricts: List<ECourtsOption> = emptyList(),
    val liveComplexes: List<ECourtsOption> = emptyList(),
    val liveCauseListCourts: List<ECourtsOption> = emptyList(),
    val liveCaseTypes: List<ECourtsOption> = emptyList(),
    val livePoliceStations: List<ECourtsOption> = emptyList(),
    val liveActs: List<ECourtsOption> = emptyList(),

    val selectedStateCode: String = "",
    val selectedDistrictCode: String = "",
    val selectedComplexCode: String = "",
    val selectedCourtCode: String = "",
    val selectedCaseTypeCode: String = "",
    val selectedPoliceStationCode: String = "",
    val selectedActCode: String = "",

    // Live loading & CAPTCHA states
    val isLoadingStates: Boolean = false,
    val isLoadingDistricts: Boolean = false,
    val isLoadingComplexes: Boolean = false,
    val isLoadingCourts: Boolean = false,
    val isLoadingComplexMetadata: Boolean = false,
    val isLoadingCaptcha: Boolean = false,
    val isSubmittingCauseList: Boolean = false,
    val isSubmittingCaseStatus: Boolean = false,
    val isLoadingCaseHistory: Boolean = false,
    val captchaBitmap: Bitmap? = null,
    val captchaInput: String = "",
    val liveSyncError: String? = null,
    val lastSyncedTime: String? = null,

    // Synchronized display labels (shared cleanly across Case Status & Cause List)
    val selectedState: String = "",
    val selectedDistrict: String = "",
    val selectedComplex: String = "",
    val selectedCourtHall: String = "",

    // Case Status form state (All 10 official eCourts lookup modes)
    val activeSearchMode: CaseSearchMode? = null,
    val caseStatusQuery: String = "",
    val caseStatusYear: String = LocalDate.now().year.toString(),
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
    val causeListDateIso: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    val selectedCauseListType: CauseListType? = null,
    val causeListResults: List<CauseListEntry> = emptyList(),
    val hasFetchedCauseList: Boolean = false,
    val causeListInlineSearch: String = "",

    // Full 9-Section Case History overlay state
    val activeCaseHistory: CaseHistoryRecord? = null,

    // Full-screen in-app PDF Order Viewer state (view-only until user taps Download)
    val activeOrderViewer: ActiveOrderViewerState? = null,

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
    val showAddReminderDialog: Boolean = false,
    val addReminderPrefillDate: String? = null,
    val editingReminder: CalendarReminder? = null,
    val reminders: List<CalendarReminder> = emptyList(),

    // Drawer tools state
    val activeDrawerDestination: DrawerDestination? = null,
    val locatorSearchQuery: String = "",

    // AI Command Center state & Chat History
    val activeChatSessionId: String = UUID.randomUUID().toString(),
    val chatSessions: List<AiChatSession> = emptyList(),
    val chatMessages: List<AiChatMessage> = listOf(
        AiChatMessage(
            id = "welcome",
            isUser = false,
            text = "Welcome to eCourts AI v3.0 — now powered by a full Gemini Brain with persistent Adaptive Memory, Smart Civil/Criminal Court Auto-Switch, Master Customization & Developer Toggles, and Chrome-extension-style App Scripts. Ask me anything (legal, general, or automation), tell me preferences to remember, or build custom app scripts in seconds."
        )
    ),
    val pendingAiLookup: AiPendingCaseLookup? = null,
    val aiCaptchaInput: String = "",
    val aiPromptDraft: String = "",
    val pendingAiAttachments: List<AiChatAttachment> = emptyList(),
    val isLoadingAttachments: Boolean = false,
    val driveState: DriveConnectionState = DriveConnectionState(),
    val pendingDriveConsentIntent: PendingIntent? = null,
    val isAiBusy: Boolean = false,
    val lastAiErrorRaw: String? = null,
    val hasPersonalGeminiApiKey: Boolean = false,
    val maskedPersonalGeminiApiKey: String = "Not configured",
    val activeAiEngineLabel: String = "Firebase AI Logic (gemini-3.5-flash-lite)",
    val isTestingAiConnection: Boolean = false,
    val aiConnectionTestResult: String? = null,
    val sessionDiagnostics: ECourtsSessionDiagnostics = ECourtsSessionDiagnostics(),
    val snackbarMessage: String? = null,

    // eCourts AI v2.0 Major Release Advocate Suite state
    val caseExtrasById: Map<String, CaseAdvocateExtras> = emptyMap(),
    val autoHearingAlarmConfig: AutoHearingAlarmConfig = AutoHearingAlarmConfig(),
    val readingFontScale: Float = 1.0f,
    val courtroomLowGlareMode: Boolean = false,
    val showWhatsNewV2Dialog: Boolean = false,
    val draftPrefillCaseId: String? = null,
    val isBatchRefreshingCases: Boolean = false,

    // eCourts AI v3.0 Major Release — Gemini Brain Memory, Master Controls & App Scripts Engine
    val appConfig: AppCustomizationConfig = AppCustomizationConfig(),
    val aiMemories: List<AiMemoryItem> = emptyList(),
    val appScripts: List<AppExtensionScript> = emptyList(),
    val scriptExecutionLogs: List<ScriptExecutionLog> = emptyList(),
    val isGeneratingScriptWithAi: Boolean = false,
    val debugTelemetry: LiveDebugTelemetry = LiveDebugTelemetry(),
    val causeListAutoSwitchBanner: String? = null,
    val injectedUiButtons: List<InjectedUiButton> = emptyList(),
    val lastScreenSnapshot: ScreenViewSnapshot = ScreenViewSnapshot(),

    // Scripts & Extensions Engine 2.0 state
    val extensionAuditLogs: List<ExtensionAuditEntry> = emptyList(),
    val activeWorkflows: List<ActiveWorkflowStatus> = emptyList(),
    val pendingExtensionConfirmation: PendingExtensionConfirmation? = null,
    val lastDebugWorkflowResult: WorkflowExecutionResult? = null,
    val isNetworkOnline: Boolean = true,
    val smartActionState: SmartActionLauncherState = SmartActionLauncherState(),

    // Settings Hub & Workspace Mode state
    val activeWorkspaceMode: AppWorkspaceMode = AppWorkspaceMode.ECOURTS,
    val activeSettingsSection: SettingsSection? = null,

    // eVehicle Workspace, My Garage, Live Parivahan/Vahan/PUCC/vCourt/DL & eVehicle AI state
    val activeVehicleTab: VehicleTab = VehicleTab.HOME,
    val isVehicleSettingsOpen: Boolean = false,
    val activeVehicleSettingsSection: VehicleSettingsSection? = null,
    val selectedVehicleCity: String = "New Delhi",
    val garageVehicles: List<GarageVehicle> = emptyList(),
    val selectedGarageVehicleId: String? = null,
    val activeGarageSubTab: GarageSubTab = GarageSubTab.ALERTS,
    val activeVehicleToolModal: ActiveVehicleToolModal? = null,
    val vehicleLiveState: VehicleLiveFetchState = VehicleLiveFetchState(),
    val activeVehicleChatSessionId: String = "${CasesRepository.VEHICLE_CHAT_ID_PREFIX}${UUID.randomUUID()}",
    val vehicleChatSessions: List<AiChatSession> = emptyList(),
    val vehicleChatMessages: List<AiChatMessage> = listOf(
        AiChatMessage(
            id = "evehicle_welcome",
            isUser = false,
            text = "Welcome to **eVehicle AI** — your dedicated Indian RTO, Parivahan, Traffic e-Challan, Vahan RC, PUCC, Motor Insurance & My Garage assistant. Enter any vehicle number (e.g. `HR30AB1234` or `24BH1234AA`) to check live challans, RC, PUCC, or manage your garage."
        )
    ),
    val isVehicleAiBusy: Boolean = false,
    val vehicleAiPromptDraft: String = "",
    val vehicleThinkingMode: VehicleAiThinkingMode = VehicleAiThinkingMode.FAST_LITE,
    val vehiclePendingAttachments: List<LoadedAiAttachment> = emptyList(),
    val isLoadingVehicleAttachments: Boolean = false,
    val interactiveVehiclePortal: InteractiveVehiclePortalRequest? = null,
    val interactivePortalStatus: String? = null,
    val interactivePortalError: String? = null,

    // v4.2.0 Smart Shortcuts Suite state
    val shortcuts: List<AppShortcut> = emptyList(),
    val isCommandPaletteOpen: Boolean = false,
    val isSyncingShortcutsCloud: Boolean = false,
    val shortcutsCloudSyncedAtMillis: Long = 0L,
    val voiceAutoLaunchToken: Long = 0L
)

class ECourtsViewModel(
    private val repository: CasesRepository,
    private val currentUserId: String,
    private val localSettings: LocalSettingsStore? = null,
    private val localUserDataStore: LocalUserDataStore? = null,
    private val appContext: Context? = null,
    private val aiController: AiCourtController = AiCourtController(
        personalApiKeyProvider = { localSettings?.getPersonalGeminiApiKey() }
    ),
    private val liveClient: ECourtsLiveClient = ECourtsLiveClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AppUiState(
            hasPersonalGeminiApiKey = localSettings?.hasPersonalGeminiApiKey() == true,
            maskedPersonalGeminiApiKey = localSettings?.getMaskedPersonalGeminiApiKey() ?: "Not configured",
            activeAiEngineLabel = aiController.activeEngineLabel(),
            smartActionState = AdaptiveQuickActionManager.loadState(localSettings)
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    fun updateAiPromptDraft(value: String) {
        _uiState.update { it.copy(aiPromptDraft = value) }
    }

    fun recordSmartActionUsed(action: SmartActionType) {
        val updated = AdaptiveQuickActionManager.markActionUsed(_uiState.value.smartActionState, action)
        _uiState.update { it.copy(smartActionState = updated) }
        AdaptiveQuickActionManager.persistState(localSettings, updated)
    }

    fun selectSmartLauncherApp(packageName: String, appName: String, activityName: String = "") {
        val updated = AdaptiveQuickActionManager.selectLauncherApp(
            state = _uiState.value.smartActionState,
            packageName = packageName,
            appName = appName,
            activityName = activityName
        )
        _uiState.update { it.copy(smartActionState = updated) }
        AdaptiveQuickActionManager.persistState(localSettings, updated)
    }

    fun updateAudioAutoRead(enabled: Boolean) {
        val updated = _uiState.value.smartActionState.copy(audioAutoReadEnabled = enabled)
        _uiState.update { it.copy(smartActionState = updated) }
        AdaptiveQuickActionManager.persistState(localSettings, updated)
    }

    fun updateAudioSpeechRate(rate: Float) {
        val updated = _uiState.value.smartActionState.copy(audioSpeechRate = rate.coerceIn(0.70f, 1.50f))
        _uiState.update { it.copy(smartActionState = updated) }
        AdaptiveQuickActionManager.persistState(localSettings, updated)
    }

    fun updateVoiceLanguageTag(langTag: String) {
        val updated = _uiState.value.smartActionState.copy(voiceLanguageTag = langTag.trim())
        _uiState.update { it.copy(smartActionState = updated) }
        AdaptiveQuickActionManager.persistState(localSettings, updated)
    }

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

    val holidaysState: StateFlow<List<CalendarHoliday>> = repository.observeHolidays(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing holidays", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private data class CachedOrderPdf(
        val bytes: ByteArray,
        val isOfficialPdf: Boolean,
        val fileName: String,
        val shareUriString: String,
        val downloadedLocation: String? = null
    )

    private sealed interface PendingArchiveJob {
        val folderTitle: String
        val messageIdForCard: String?

        data class CaseHistoryJob(
            val record: CaseHistoryRecord,
            val targetOrder: InterimOrderEntry?,
            override val folderTitle: String,
            val renameFromFolderName: String?,
            val includeOrderPdf: Boolean,
            override val messageIdForCard: String?
        ) : PendingArchiveJob

        data class SavedCaseJob(
            val savedCase: SavedCase,
            override val folderTitle: String,
            val renameFromFolderName: String?,
            override val messageIdForCard: String?
        ) : PendingArchiveJob

        data class AttachmentsJob(
            val attachments: List<LoadedAiAttachment>,
            override val folderTitle: String,
            val aiSummaryText: String?,
            val createSummaryDocx: Boolean,
            override val messageIdForCard: String?
        ) : PendingArchiveJob
    }

    private val conversationHistory = mutableListOf<Content>()
    private val aiFetchedHistoriesByCnr = mutableMapOf<String, CaseHistoryRecord>()
    private val latestOrderExplanationByCnr = mutableMapOf<String, String>()
    private val orderPdfCache = LinkedHashMap<String, CachedOrderPdf>()
    private val driveClient = GoogleDriveClient()
    private val loadedAttachmentsById = LinkedHashMap<String, LoadedAiAttachment>()
    private val pendingArchiveJobsByKey = LinkedHashMap<String, PendingArchiveJob>()
    private var lastSentAttachments: List<LoadedAiAttachment> = emptyList()
    private var lastAiDocumentAnalysisText: String? = null
    private var lastActiveCaseKey: String? = null
    private var cachedDriveAccessToken: String? = null
    private var pendingDriveContinuation: (suspend (String) -> Unit)? = null
    private var pendingDriveErrorCallback: ((String, Boolean) -> Unit)? = null
    private var pendingDriveActionLabel: String? = null
    private var appliedInitialPreferences = false
    private var cascadeJob: Job? = null
    private var captchaJob: Job? = null
    private var modePrepJob: Job? = null
    private var aiLookupSyncJob: Job? = null
    private var orderViewerLoadJob: Job? = null
    private var loadedCaseTypesComplexKey: String = ""
    private var loadedPoliceStationsComplexKey: String = ""

    // --- Scripts & Extensions Engine 2.0 Services ---
    private val imageProcessingEngine = ImageProcessingEngine()
    private val localOcrEngine = OcrEngine(preprocessor = imageProcessingEngine)
    private val extensionPermissionManager = ExtensionPermissionManager { entry ->
        _uiState.update { st ->
            st.copy(extensionAuditLogs = (listOf(entry) + st.extensionAuditLogs).take(120))
        }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveExtensionAuditLogs(currentUserId, _uiState.value.extensionAuditLogs)
        }
    }
    private val extensionEventBus = ExtensionEventBus(
        scope = viewModelScope,
        dispatcher = Dispatchers.Default,
        permissionManager = extensionPermissionManager
    )
    private var pendingConfirmationDeferred: CompletableDeferred<ConfirmationDecision>? = null
    private var registeredNetworkCallback: ConnectivityManager.NetworkCallback? = null
    private var hasEverLoadedCaptcha = false

    private val workflowHostBridge: WorkflowHostBridge = object : WorkflowHostBridge {
        override fun captureScreenSnapshot(): ScreenViewSnapshot = captureLiveScreenSnapshot()

        override fun selectFromScreen(snapshot: ScreenViewSnapshot, selector: String): String =
            selectFromScreenSnapshot(snapshot, selector)

        override fun getBaseTemplateVariables(snapshot: ScreenViewSnapshot): Map<String, String> {
            val st = _uiState.value
            val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            return buildScreenTemplateVars(snapshot) + mapOf(
                "today" to todayIso,
                "state" to st.selectedState.ifBlank { "India" },
                "district" to st.selectedDistrict.ifBlank { "District Court" },
                "court" to st.selectedCourtHall.ifBlank { st.selectedComplex.ifBlank { "Court" } },
                "complex" to st.selectedComplex.ifBlank { "Court Complex" },
                "saved_count" to currentCasesList().size.toString(),
                "list_type" to (st.selectedCauseListType?.label ?: "CIVIL"),
                "cause_list_count" to st.causeListResults.size.toString(),
                "case_number" to "",
                "case_title" to "",
                "hearing_date" to ""
            )
        }

        override fun getNetworkStatusLabel(): String = if (_uiState.value.isNetworkOnline) "ONLINE" else "OFFLINE"
        override fun getSavedCasesCount(): Int = currentCasesList().size
        override fun getCauseListCount(): Int = _uiState.value.causeListResults.size
        override fun getCourtTierName(): String = _uiState.value.courtTier.name

        override suspend fun resolveAuthorizedImage(sourceSelector: String): AuthorizedImageHandle? {
            ImageProcessingEngine.validateAuthorizedSource(sourceSelector)
            val normalized = sourceSelector.trim().uppercase()
            if (normalized in setOf("SCREEN_VIEW", "CURRENT_SCREEN", "LIVE_SCREEN", "SCREENSHOT")) {
                val bmp = ScreenCaptureProvider.captureActiveScreenSanitized() ?: return null
                return AuthorizedImageHandle(
                    sourceId = "screen_view_${System.currentTimeMillis()}",
                    bitmap = bmp,
                    label = "Active Screen View (CAPTCHA Masked)"
                )
            }
            val allAttachments = buildList {
                addAll(loadedAttachmentsById.values)
                addAll(lastSentAttachments)
            }.filter { att -> att.renderedBitmaps.any { !it.isRecycled } }
            if (allAttachments.isEmpty()) return null

            val chosen = if (sourceSelector.startsWith("ATTACHMENT_INDEX:", ignoreCase = true)) {
                val idx = sourceSelector.substringAfter(":").trim().toIntOrNull() ?: 0
                allAttachments.getOrNull(idx) ?: allAttachments.last()
            } else {
                allAttachments.last()
            }
            val bmp = chosen.renderedBitmaps.firstOrNull { !it.isRecycled } ?: return null
            return AuthorizedImageHandle(
                sourceId = "attachment_${chosen.meta.id}",
                bitmap = bmp,
                label = chosen.meta.displayName
            )
        }

        override suspend fun runLocalOcr(bitmap: Bitmap, sourceId: String, config: OcrConfiguration): OcrResult =
            localOcrEngine.recognize(bitmap, sourceId, config)

        override suspend fun preprocessImage(bitmap: Bitmap, sourceId: String, options: PreprocessOptions): Bitmap =
            imageProcessingEngine.preprocess(bitmap, sourceId, options)

        override fun extractImageMetadata(bitmap: Bitmap, sourceId: String): ImageMetadata =
            imageProcessingEngine.extractMetadata(bitmap, sourceId)

        override suspend fun requestUserConfirmation(request: PendingExtensionConfirmation): ConfirmationDecision {
            pendingConfirmationDeferred?.cancel()
            val deferred = CompletableDeferred<ConfirmationDecision>()
            pendingConfirmationDeferred = deferred
            _uiState.update { it.copy(pendingExtensionConfirmation = request) }
            return try {
                deferred.await()
            } finally {
                if (pendingConfirmationDeferred === deferred) {
                    pendingConfirmationDeferred = null
                }
                _uiState.update { st ->
                    if (st.pendingExtensionConfirmation?.requestId == request.requestId) {
                        st.copy(pendingExtensionConfirmation = null)
                    } else st
                }
            }
        }

        override fun setAllowedAppInput(targetField: String, value: String): Boolean {
            if (ExtensionPermissionManager.isProtectedCaptchaInputTarget(targetField)) return false
            return when (targetField.trim().uppercase()) {
                "AI_PROMPT", "AI_INPUT", "CHAT_INPUT", "PROMPT" -> {
                    _uiState.update { it.copy(aiPromptDraft = value) }
                    true
                }
                "CASE_STATUS_QUERY", "SEARCH_QUERY", "CASE_SEARCH_QUERY" -> {
                    _uiState.update { it.copy(caseStatusQuery = value, caseStatusValidationError = null) }
                    true
                }
                "CNR_INPUT", "CNR_NUMBER", "CNR" -> {
                    _uiState.update {
                        it.copy(
                            activeSearchMode = CaseSearchMode.CNR_NUMBER,
                            caseStatusQuery = value,
                            caseStatusValidationError = null
                        )
                    }
                    true
                }
                "PARTY_NAME", "PARTY_INPUT", "PARTY" -> {
                    _uiState.update {
                        it.copy(
                            activeSearchMode = CaseSearchMode.PARTY_NAME,
                            caseStatusQuery = value,
                            caseStatusValidationError = null
                        )
                    }
                    true
                }
                "FIR_NUMBER", "FIR_INPUT", "FIR" -> {
                    _uiState.update {
                        it.copy(
                            activeSearchMode = CaseSearchMode.FIR_NUMBER,
                            caseStatusQuery = value,
                            caseStatusValidationError = null
                        )
                    }
                    true
                }
                "FILING_NUMBER", "FILING_INPUT" -> {
                    _uiState.update {
                        it.copy(
                            activeSearchMode = CaseSearchMode.FILING_NUMBER,
                            caseStatusQuery = value,
                            caseStatusValidationError = null
                        )
                    }
                    true
                }
                "ADVOCATE_NAME", "ADVOCATE_INPUT", "ADVOCATE" -> {
                    _uiState.update {
                        it.copy(
                            activeSearchMode = CaseSearchMode.ADVOCATE,
                            caseStatusQuery = value,
                            caseStatusValidationError = null
                        )
                    }
                    true
                }
                "CASE_STATUS_YEAR", "SEARCH_YEAR", "YEAR" -> {
                    _uiState.update { it.copy(caseStatusYear = value.filter { ch -> ch.isDigit() }.take(4)) }
                    true
                }
                "UNDER_SECTION", "SECTION" -> {
                    _uiState.update { it.copy(underSection = value) }
                    true
                }
                "CAVEATEE" -> {
                    _uiState.update { it.copy(caveateeText = value) }
                    true
                }
                "ADVOCATE_DATE" -> {
                    _uiState.update { it.copy(advocateDateDisplay = value) }
                    true
                }
                "CAUSE_LIST_SEARCH", "CAUSE_LIST_FILTER" -> {
                    _uiState.update { it.copy(causeListInlineSearch = value) }
                    true
                }
                "CAUSE_LIST_DATE" -> {
                    val clean = parseFlexibleIsoDate(value) ?: value
                    _uiState.update { it.copy(causeListDateIso = clean) }
                    true
                }
                "MY_CASES_SEARCH", "MY_CASES_FILTER" -> {
                    _uiState.update { it.copy(myCasesSearchQuery = value) }
                    true
                }
                "LOCATOR_QUERY", "LOCATOR_SEARCH" -> {
                    _uiState.update { it.copy(locatorSearchQuery = value) }
                    true
                }
                "AI_LOOKUP_QUERY" -> {
                    _uiState.update { st ->
                        val pending = st.pendingAiLookup
                        if (pending != null) {
                            st.copy(pendingAiLookup = pending.copy(query = value))
                        } else {
                            st.copy(caseStatusQuery = value, caseStatusValidationError = null)
                        }
                    }
                    true
                }
                "AI_LOOKUP_YEAR" -> {
                    val digits = value.filter { ch -> ch.isDigit() }.take(4)
                    _uiState.update { st ->
                        val pending = st.pendingAiLookup
                        if (pending != null) {
                            st.copy(pendingAiLookup = pending.copy(year = digits))
                        } else {
                            st.copy(caseStatusYear = digits)
                        }
                    }
                    true
                }
                "AI_LOOKUP_SECTION" -> {
                    _uiState.update { st ->
                        val pending = st.pendingAiLookup
                        if (pending != null) {
                            st.copy(pendingAiLookup = pending.copy(underSection = value))
                        } else {
                            st.copy(underSection = value)
                        }
                    }
                    true
                }
                else -> false
            }
        }

        override fun copyToClipboard(label: String, text: String): Boolean {
            val ctx = appContext ?: return false
            return runCatching {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
                cm.setPrimaryClip(ClipData.newPlainText(label, text))
                true
            }.getOrDefault(false)
        }

        override fun readFromClipboard(): String {
            val ctx = appContext ?: return ""
            return runCatching {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return ""
                val clip = cm.primaryClip ?: return ""
                if (clip.itemCount <= 0) return ""
                clip.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()
            }.getOrDefault("")
        }

        override fun showBannerMessage(message: String) {
            showMessage(message)
        }

        override fun addInjectedUiButton(button: InjectedUiButton) {
            _uiState.update { st ->
                st.copy(injectedUiButtons = st.injectedUiButtons.filterNot { it.id == button.id } + button)
            }
        }

        override fun removeInjectedUiButtonsForScript(scriptId: String) {
            _uiState.update { st ->
                st.copy(injectedUiButtons = st.injectedUiButtons.filterNot { it.scriptId == scriptId })
            }
        }

        override fun dispatchAiPrompt(prompt: String) {
            sendAiPrompt(prompt, appContext)
        }

        override fun navigateToTab(tabName: String): Boolean {
            val tab = AppTab.entries.firstOrNull { it.name.equals(tabName, ignoreCase = true) } ?: return false
            _uiState.update { it.copy(activeTab = tab, activeDrawerDestination = null) }
            return true
        }

        override fun switchCourtTier(tierName: String): String {
            val tier = parseCourtTier(tierName)
            this@ECourtsViewModel.switchCourtTier(tier)
            return tier.label
        }

        override fun createReminder(
            title: String,
            dateToken: String,
            timeRaw: String,
            scriptName: String,
            hearingDateVar: String
        ): String {
            val today = LocalDate.now()
            val targetDateIso = when (dateToken.uppercase()) {
                "", "TODAY" -> today.format(DateTimeFormatter.ISO_LOCAL_DATE)
                "TOMORROW" -> today.plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
                "HEARING_MINUS_1" -> {
                    val hRaw = hearingDateVar.trim()
                    val parsed = runCatching { LocalDate.parse(hRaw, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
                    val minusOne = parsed?.minusDays(1)
                    when {
                        minusOne != null && !minusOne.isBefore(today) -> minusOne.format(DateTimeFormatter.ISO_LOCAL_DATE)
                        parsed != null && !parsed.isBefore(today) -> parsed.format(DateTimeFormatter.ISO_LOCAL_DATE)
                        else -> today.plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
                    }
                }
                else -> parseFlexibleIsoDate(dateToken) ?: today.format(DateTimeFormatter.ISO_LOCAL_DATE)
            }
            val targetTime = normalizeReminderTime24h(timeRaw.ifBlank { "09:00" })
            saveReminder(
                title = title,
                dateIso = targetDateIso,
                timeText = targetTime,
                notes = "Auto-created by App Script: $scriptName"
            )
            return "$targetDateIso $targetTime"
        }

        override fun saveMemory(title: String, content: String) {
            addOrUpdateAiMemory(
                title = title,
                content = content,
                category = AiMemoryCategory.WORKFLOW,
                source = "AUTO"
            )
        }

        override fun toggleSetting(key: String, enabled: Boolean) {
            toggleAppSettingByKey(key, enabled)
        }

        override fun summarizeCauseList(focusPrompt: String) {
            sendAiPrompt(focusPrompt, appContext)
        }
    }

    private val extensionWorkflowEngine = ExtensionWorkflowEngine(
        host = workflowHostBridge,
        permissionManager = extensionPermissionManager
    )

    private val vehicleBridge: EVehicleLiveBridge? by lazy {
        appContext?.let { EVehicleLiveBridge(it) }
    }
    private val vehicleAiController: VehicleAiController by lazy {
        VehicleAiController(
            personalApiKeyProvider = { localSettings?.getPersonalGeminiApiKey() }
        )
    }
    private var vehicleCaptchaJob: Job? = null
    private var plateStateRefreshJob: Job? = null
    private var vehicleCaptchaGeneration: Long = 0L
    private var vehicleSubmitJob: Job? = null
    private var realtimeChatSyncJob: Job? = null
    private var realtimeShortcutsSyncJob: Job? = null
    private val deletedChatSessionIds: MutableSet<String> =
        java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap())

    init {
        val savedVaultUri = localSettings?.getCaseVaultTreeUri()
        val savedVaultLabel = localSettings?.getCaseVaultFolderLabel() ?: "Downloads / eCourts AI"
        val initialReminders = localUserDataStore?.loadReminders(currentUserId).orEmpty()
        val initialChatSessions = localUserDataStore?.loadChatSessions(currentUserId).orEmpty()
        val initialCaseExtras = localUserDataStore?.loadCaseExtras(currentUserId).orEmpty()
        val initialAlarmConfig = localSettings?.getAutoHearingAlarmConfig() ?: AutoHearingAlarmConfig()
        val initialFontScale = localSettings?.getReadingFontScale() ?: 1.0f
        val initialLowGlare = localSettings?.isCourtroomLowGlareEnabled() ?: false
        val shouldShowWhatsNewV2 = localSettings != null && !localSettings.hasSeenWhatsNewV2()
        val initialAppConfig = localSettings?.getAppCustomizationConfig() ?: AppCustomizationConfig()
        val initialMemories = localUserDataStore?.loadAiMemories(currentUserId).orEmpty()
        val initialScripts = localUserDataStore?.loadAppScripts(currentUserId) ?: defaultBuiltInAppScripts()
        val initialAuditLogs = localUserDataStore?.loadExtensionAuditLogs(currentUserId).orEmpty()
        val initialGarageVehicles = localUserDataStore?.loadGarageVehicles(currentUserId).orEmpty()
        val initialVehicleCache = localUserDataStore?.loadVehicleLiveCache(currentUserId) ?: VehicleLiveCacheSnapshot()
        val initialVehicleCity = localUserDataStore?.loadVehicleCity(currentUserId) ?: "New Delhi"
        val initialShortcuts = localUserDataStore?.loadShortcuts(currentUserId)
            ?: ShortcutEngine.defaultBuiltInShortcuts(currentUserId)
        val rawInitialVehicleSessions = localUserDataStore?.loadVehicleChatSessions(currentUserId).orEmpty()
        val normalizedVehicleSessions = rawInitialVehicleSessions
            .map { s ->
                val cloudId = CasesRepository.toCloudVehicleChatSessionId(s.id)
                if (cloudId == s.id) s else s.copy(id = cloudId)
            }
            .distinctBy { it.id }
            .sortedByDescending { it.updatedAtMillis }
        if (normalizedVehicleSessions != rawInitialVehicleSessions && normalizedVehicleSessions.isNotEmpty()) {
            localUserDataStore?.saveVehicleChatSessions(currentUserId, normalizedVehicleSessions)
        }
        extensionPermissionManager.seedAuditLogs(initialAuditLogs)
        _uiState.update { st ->
            st.copy(
                reminders = initialReminders,
                chatSessions = initialChatSessions,
                caseExtrasById = initialCaseExtras,
                autoHearingAlarmConfig = initialAlarmConfig,
                readingFontScale = initialFontScale,
                courtroomLowGlareMode = initialLowGlare,
                showWhatsNewV2Dialog = shouldShowWhatsNewV2,
                appConfig = initialAppConfig,
                aiMemories = initialMemories,
                appScripts = initialScripts,
                extensionAuditLogs = initialAuditLogs,
                selectedVehicleCity = initialVehicleCity,
                garageVehicles = initialGarageVehicles,
                selectedGarageVehicleId = initialGarageVehicles.firstOrNull()?.id,
                vehicleChatSessions = normalizedVehicleSessions,
                shortcuts = initialShortcuts,
                vehicleLiveState = st.vehicleLiveState.copy(
                    fetchedChallansByPlate = initialVehicleCache.challansByPlate,
                    fetchedRcByPlate = initialVehicleCache.rcByPlate,
                    fetchedPuccByPlate = initialVehicleCache.puccByPlate,
                    savedDlRecords = initialVehicleCache.dlRecords,
                    savedChassisLast5ByPlate = initialVehicleCache.savedChassisLast5ByPlate,
                    lastChallanCheckByPlate = initialVehicleCache.lastChallanCheckByPlate
                ),
                driveState = st.driveState.copy(
                    vaultTreeUri = savedVaultUri,
                    vaultFolderLabel = savedVaultLabel
                )
            )
        }
        appContext?.let { ReminderAlarmScheduler.rescheduleAllReminders(it, initialReminders) }
        syncShortcutSurfaces(initialShortcuts, initialAppConfig)
        registerNetworkStatusObserver()
        syncRemindersAndChatsFromCloudBestEffort()
        startRealtimeChatSync()
        if (initialAppConfig.shortcutCloudSyncEnabled) {
            startRealtimeShortcutsSync()
        }
        triggerAppScriptsForEvent(ScriptTriggerEvent.ON_APP_LAUNCH, emptyMap(), appContext)

        viewModelScope.launch {
            casesState.collect { state ->
                if (state is UiState.Success) {
                    val cases = state.data
                    val st = _uiState.value
                    syncAutoHearingAlarmsAndWidget(cases, st.reminders, st.autoHearingAlarmConfig)
                    // Ensure baseline tracking exists for change alerts
                    var changedExtras = false
                    val updatedMap = st.caseExtrasById.toMutableMap()
                    cases.forEach { c ->
                        val existing = updatedMap[c.id]
                        if (existing == null) {
                            updatedMap[c.id] = CaseAdvocateExtras(
                                caseId = c.id,
                                lastKnownHearingDate = c.nextHearingDate,
                                lastKnownStage = c.stage
                            )
                            changedExtras = true
                        } else if (existing.lastKnownHearingDate == null && existing.lastKnownStage == null) {
                            updatedMap[c.id] = existing.copy(
                                lastKnownHearingDate = c.nextHearingDate,
                                lastKnownStage = c.stage
                            )
                            changedExtras = true
                        }
                    }
                    if (changedExtras) {
                        _uiState.update { it.copy(caseExtrasById = updatedMap) }
                        viewModelScope.launch(Dispatchers.IO) {
                            localUserDataStore?.saveCaseExtras(currentUserId, updatedMap)
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            ReminderAlarmState.completedReminderEvents.collect { completedId ->
                val target = _uiState.value.reminders.firstOrNull { it.id == completedId }
                if (target != null && !target.isCompleted) {
                    toggleReminderCompleted(completedId, completed = true)
                }
            }
        }

        viewModelScope.launch {
            liveClient.sessionDiagnostics.collect { diag ->
                val srvIso = diag.serverTodayIso
                _uiState.update { prev ->
                    val alignedDate = if (!hasUserPickedCauseListDate &&
                        !srvIso.isNullOrBlank() &&
                        !ECourtsLiveClient.isWithinCauseListOneMonthWindow(prev.causeListDateIso, srvIso)
                    ) {
                        srvIso
                    } else {
                        prev.causeListDateIso
                    }
                    prev.copy(
                        sessionDiagnostics = diag,
                        causeListDateIso = alignedDate
                    )
                }
            }
        }

        // Sync priority: District Court (max priority) -> Supreme Court -> High Court.
        // Respect per-court sync toggles saved in Settings so disabled tiers never trigger network load at startup.
        val preferredStartupTier = AppCustomizationEngine.preferredStartupSyncTier(initialAppConfig)
        val initialTier = preferredStartupTier ?: ECourtsLiveClient.resolveStartupSyncTier()
        val savedJurisdiction = localSettings?.getSavedJurisdiction(initialTier)

        if (preferredStartupTier != null) {
            // Immediately sync live States (and cascade saved State -> District -> Complex -> Judge if remembered)
            startLiveBootstrap(
                tier = preferredStartupTier,
                preferredState = savedJurisdiction?.state?.takeIf { it.isNotBlank() },
                preferredDistrict = savedJurisdiction?.district?.takeIf { it.isNotBlank() },
                preferredComplex = savedJurisdiction?.complex?.takeIf { it.isNotBlank() },
                preferredCourt = savedJurisdiction?.courtHall?.takeIf { it.isNotBlank() }
            )
        } else {
            _uiState.update {
                it.copy(
                    courtTier = initialTier,
                    isLoadingStates = false,
                    isLoadingDistricts = false,
                    isLoadingComplexes = false,
                    isLoadingCourts = false,
                    isLoadingComplexMetadata = false,
                    isLoadingCaptcha = false,
                    liveSyncError = null
                )
            }
        }

        viewModelScope.launch {
            preferencesState.collect { prefs ->
                if (!appliedInitialPreferences && prefs.userId.isNotBlank() && prefs.createdAt != null) {
                    appliedInitialPreferences = true
                    val hasLocalState = !localSettings?.getSavedJurisdiction(initialTier)?.state.isNullOrBlank()
                    val districtSyncAllowed = AppCustomizationEngine.isCourtTierSyncEnabled(
                        _uiState.value.appConfig,
                        CourtTier.DISTRICT_COURT
                    )
                    // Never allow cloud preferences for a lower-priority tier to hijack District Court startup sync
                    if (districtSyncAllowed &&
                        !hasLocalState &&
                        prefs.tierEnum == CourtTier.DISTRICT_COURT &&
                        !prefs.defaultState.isNullOrBlank()
                    ) {
                        startLiveBootstrap(
                            tier = CourtTier.DISTRICT_COURT,
                            preferredState = prefs.defaultState,
                            preferredDistrict = prefs.defaultDistrict,
                            preferredComplex = prefs.defaultCourtComplex
                        )
                    }
                }
            }
        }
    }

    override fun onCleared() {
        runCatching { persistCurrentChatSession(syncToCloud = false) }
        runCatching { persistCurrentVehicleChatSession(syncToCloud = false) }
        realtimeChatSyncJob?.cancel()
        unregisterNetworkStatusObserver()
        pendingConfirmationDeferred?.cancel()
        extensionEventBus.cancelAllRuns()
        vehicleCaptchaJob?.cancel()
        plateStateRefreshJob?.cancel()
        vehicleSubmitJob?.cancel()
        runCatching { vehicleBridge?.destroy() }
        localOcrEngine.release()
        liveClient.release()
        super.onCleared()
    }

    private fun registerNetworkStatusObserver() {
        val ctx = appContext ?: return
        runCatching {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            val activeCaps = cm.getNetworkCapabilities(cm.activeNetwork)
            val initiallyOnline = activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            _uiState.update { it.copy(isNetworkOnline = initiallyOnline) }
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val wasOnline = _uiState.value.isNetworkOnline
                    _uiState.update { it.copy(isNetworkOnline = true) }
                    if (!wasOnline) {
                        pushUnsyncedChatsToCloud()
                        triggerAppScriptsForEvent(
                            event = ScriptTriggerEvent.ON_NETWORK_STATUS_CHANGED,
                            vars = mapOf("network_status" to "ONLINE"),
                            context = appContext
                        )
                    }
                }

                override fun onLost(network: Network) {
                    val stillOnline = runCatching {
                        cm.getNetworkCapabilities(cm.activeNetwork)
                            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                    }.getOrDefault(false)
                    if (!stillOnline) {
                        _uiState.update { it.copy(isNetworkOnline = false) }
                        triggerAppScriptsForEvent(
                            event = ScriptTriggerEvent.ON_NETWORK_STATUS_CHANGED,
                            vars = mapOf("network_status" to "OFFLINE"),
                            context = appContext
                        )
                    }
                }
            }
            cm.registerDefaultNetworkCallback(callback)
            registeredNetworkCallback = callback
        }
    }

    private fun unregisterNetworkStatusObserver() {
        val cb = registeredNetworkCallback ?: return
        registeredNetworkCallback = null
        runCatching {
            val cm = appContext?.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            cm?.unregisterNetworkCallback(cb)
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    private fun currentPortalRoute(): ECourtsPortalRoute {
        val st = _uiState.value
        if (st.courtTier == CourtTier.HIGH_COURT) return ECourtsPortalRoute.HIGH_COURT_MAIN
        if (st.courtTier == CourtTier.SUPREME_COURT) {
            return if (st.activeTab == AppTab.CAUSE_LIST) {
                ECourtsPortalRoute.SUPREME_COURT_CAUSE_LIST
            } else {
                ECourtsPortalRoute.SUPREME_COURT_MAIN
            }
        }
        return when (st.activeTab) {
            AppTab.AI -> st.pendingAiLookup?.let { routeForAiLookup(it) } ?: ECourtsPortalRoute.DISTRICT_CAUSE_LIST
            AppTab.CASE_STATUS -> if (st.activeSearchMode == CaseSearchMode.CNR_NUMBER) {
                ECourtsPortalRoute.DISTRICT_CNR_HOME
            } else {
                ECourtsPortalRoute.DISTRICT_CASE_STATUS
            }
            else -> ECourtsPortalRoute.DISTRICT_CAUSE_LIST
        }
    }

    private fun dropdownRouteForActiveTab(tier: CourtTier): ECourtsPortalRoute {
        val st = _uiState.value
        val aiOverride = st.takeIf { it.activeTab == AppTab.AI }
            ?.pendingAiLookup?.let { routeForAiLookup(it) }
        return ECourtsLiveClient.preferredDropdownRouteForTab(
            tier = tier,
            activeTab = st.activeTab,
            aiRouteOverride = aiOverride
        )
    }

    fun selectTab(tab: AppTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                activeDrawerDestination = null,
                activeCaseHistory = null,
                activeLivePortal = null,
                liveSyncError = null,
                debugTelemetry = it.debugTelemetry.copy(lastEventLabel = "Tab -> ${tab.name}")
            )
        }
        triggerAppScriptsForEvent(
            event = ScriptTriggerEvent.ON_TAB_SWITCH,
            vars = mapOf("tab" to tab.name),
            context = appContext
        )
        val st = _uiState.value
        if (!isCourtTierSyncEnabled(st.courtTier)) {
            return
        }
        if (tab == AppTab.CAUSE_LIST) {
            modePrepJob?.cancel()
            modePrepJob = viewModelScope.launch {
                val runningCascade = cascadeJob
                if (runningCascade != null && runningCascade.isActive) {
                    runningCascade.join()
                }
                val latest = _uiState.value
                if (latest.activeTab != AppTab.CAUSE_LIST || !isCourtTierSyncEnabled(latest.courtTier)) return@launch
                val route = when (latest.courtTier) {
                    CourtTier.HIGH_COURT -> ECourtsPortalRoute.HIGH_COURT_MAIN
                    CourtTier.SUPREME_COURT -> ECourtsPortalRoute.SUPREME_COURT_CAUSE_LIST
                    CourtTier.DISTRICT_COURT -> ECourtsPortalRoute.DISTRICT_CAUSE_LIST
                }
                val routeChanged = liveClient.alignRoute(route).getOrDefault(false)
                val afterAlign = _uiState.value
                if (afterAlign.selectedComplexCode.isNotBlank() && afterAlign.liveCauseListCourts.isEmpty()) {
                    cascadeFromComplex(
                        tier = afterAlign.courtTier,
                        stateCode = afterAlign.selectedStateCode,
                        distCode = afterAlign.selectedDistrictCode,
                        complexCode = afterAlign.selectedComplexCode,
                        preferredCourt = afterAlign.selectedCourtHall.takeIf { it.isNotBlank() }
                    )
                } else if (routeChanged || afterAlign.captchaBitmap == null || !liveClient.isCaptchaBoundToRoute(afterAlign.courtTier, route)) {
                    refreshCaptcha(route)
                }
            }
        } else if (tab == AppTab.CASE_STATUS && cascadeJob?.isActive != true) {
            val route = currentPortalRoute()
            modePrepJob?.cancel()
            modePrepJob = viewModelScope.launch {
                val routeChanged = liveClient.alignRoute(route).getOrDefault(false)
                val latest = _uiState.value
                if (!isCourtTierSyncEnabled(latest.courtTier)) return@launch
                val mode = latest.activeSearchMode
                if (mode != null && mode != CaseSearchMode.CNR_NUMBER && latest.selectedComplexCode.isNotBlank()) {
                    loadCaseStatusModeDropdownsOnDemand(
                        tier = latest.courtTier,
                        stateCode = latest.selectedStateCode,
                        distCode = latest.selectedDistrictCode,
                        complexCode = latest.selectedComplexCode,
                        mode = mode
                    )
                }
                val afterLoad = _uiState.value
                if (mode != null && (routeChanged || afterLoad.captchaBitmap == null || !liveClient.isCaptchaBoundToRoute(afterLoad.courtTier, route))) {
                    refreshCaptcha(route)
                }
            }
        }
    }

    fun isCourtTierSyncEnabled(tier: CourtTier): Boolean =
        AppCustomizationEngine.isCourtTierSyncEnabled(_uiState.value.appConfig, tier)

    fun toggleCourtTierSync(tier: CourtTier, enabled: Boolean) {
        updateAppCustomizationConfig { cfg ->
            AppCustomizationEngine.setCourtTierSyncEnabled(cfg, tier, enabled)
        }
        val activeTier = _uiState.value.courtTier
        if (!enabled) {
            if (activeTier == tier) {
                cascadeJob?.cancel()
                modePrepJob?.cancel()
                captchaJob?.cancel()
                _uiState.update {
                    it.copy(
                        isLoadingStates = false,
                        isLoadingDistricts = false,
                        isLoadingComplexes = false,
                        isLoadingCourts = false,
                        isLoadingComplexMetadata = false,
                        isLoadingCaptcha = false,
                        liveSyncError = null
                    )
                }
            }
            showMessage("${tier.label} live sync paused. Re-enable anytime in Settings.")
        } else {
            if (activeTier == tier) {
                val saved = localSettings?.getSavedJurisdiction(tier)
                startLiveBootstrap(
                    tier = tier,
                    preferredState = saved?.state?.takeIf { it.isNotBlank() } ?: _uiState.value.selectedState.takeIf { it.isNotBlank() },
                    preferredDistrict = saved?.district?.takeIf { it.isNotBlank() } ?: _uiState.value.selectedDistrict.takeIf { it.isNotBlank() },
                    preferredComplex = saved?.complex?.takeIf { it.isNotBlank() } ?: _uiState.value.selectedComplex.takeIf { it.isNotBlank() },
                    preferredCourt = saved?.courtHall?.takeIf { it.isNotBlank() } ?: _uiState.value.selectedCourtHall.takeIf { it.isNotBlank() }
                )
                showMessage("${tier.label} live sync enabled. Syncing live…")
            } else {
                showMessage("${tier.label} live sync turned ON.")
            }
        }
    }

    fun openLivePortal(request: LivePortalRequest) {
        _uiState.update { it.copy(activeLivePortal = request) }
    }

    fun closeLivePortal() {
        _uiState.update { it.copy(activeLivePortal = null) }
    }

    fun switchCourtTier(tier: CourtTier) {
        localSettings?.saveLastCourtTier(tier)
        if (!isCourtTierSyncEnabled(tier)) {
            cascadeJob?.cancel()
            modePrepJob?.cancel()
            captchaJob?.cancel()
            _uiState.update {
                it.copy(
                    courtTier = tier,
                    liveStates = emptyList(),
                    liveDistricts = emptyList(),
                    liveComplexes = emptyList(),
                    liveCauseListCourts = emptyList(),
                    liveCaseTypes = emptyList(),
                    livePoliceStations = emptyList(),
                    liveActs = emptyList(),
                    selectedState = "",
                    selectedStateCode = "",
                    selectedDistrict = "",
                    selectedDistrictCode = "",
                    selectedComplex = "",
                    selectedComplexCode = "",
                    selectedCourtHall = "",
                    selectedCourtCode = "",
                    caseStatusResults = emptyList(),
                    hasSearchedCaseStatus = false,
                    causeListResults = emptyList(),
                    hasFetchedCauseList = false,
                    captchaBitmap = null,
                    captchaInput = "",
                    isLoadingStates = false,
                    isLoadingDistricts = false,
                    isLoadingComplexes = false,
                    isLoadingCourts = false,
                    isLoadingComplexMetadata = false,
                    isLoadingCaptcha = false,
                    liveSyncError = null,
                    caseStatusValidationError = null
                )
            }
            return
        }
        val saved = localSettings?.getSavedJurisdiction(tier)
        startLiveBootstrap(
            tier = tier,
            preferredState = saved?.state?.takeIf { it.isNotBlank() },
            preferredDistrict = saved?.district?.takeIf { it.isNotBlank() },
            preferredComplex = saved?.complex?.takeIf { it.isNotBlank() },
            preferredCourt = saved?.courtHall?.takeIf { it.isNotBlank() }
        )
    }

    fun refreshLiveJurisdiction() {
        val st = _uiState.value
        if (!isCourtTierSyncEnabled(st.courtTier)) {
            showMessage("${st.courtTier.label} live sync is paused in Settings.")
            return
        }
        startLiveBootstrap(
            tier = st.courtTier,
            preferredState = st.selectedState.takeIf { it.isNotBlank() },
            preferredDistrict = st.selectedDistrict.takeIf { it.isNotBlank() },
            preferredComplex = st.selectedComplex.takeIf { it.isNotBlank() },
            preferredCourt = st.selectedCourtHall.takeIf { it.isNotBlank() },
            forceRefresh = true
        )
    }

    fun retryLiveDropdownSync() {
        val st = _uiState.value
        if (!isCourtTierSyncEnabled(st.courtTier)) {
            showMessage("${st.courtTier.label} live sync is paused in Settings.")
            return
        }
        _uiState.update { it.copy(liveSyncError = null) }
        when {
            st.liveStates.isEmpty() -> refreshLiveJurisdiction()
            st.selectedStateCode.isNotBlank() && st.liveDistricts.isEmpty() -> {
                cascadeJob?.cancel()
                modePrepJob?.cancel()
                captchaJob?.cancel()
                cascadeJob = viewModelScope.launch {
                    cascadeFromState(
                        tier = st.courtTier,
                        stateCode = st.selectedStateCode,
                        preferredDistrict = st.selectedDistrict.takeIf { it.isNotBlank() },
                        preferredComplex = st.selectedComplex.takeIf { it.isNotBlank() },
                        preferredCourt = st.selectedCourtHall.takeIf { it.isNotBlank() }
                    )
                }
            }
            st.selectedDistrictCode.isNotBlank() && st.liveComplexes.isEmpty() -> {
                cascadeJob?.cancel()
                modePrepJob?.cancel()
                captchaJob?.cancel()
                cascadeJob = viewModelScope.launch {
                    cascadeFromDistrict(
                        tier = st.courtTier,
                        stateCode = st.selectedStateCode,
                        distCode = st.selectedDistrictCode,
                        distLabel = st.selectedDistrict,
                        preferredComplex = st.selectedComplex.takeIf { it.isNotBlank() },
                        preferredCourt = st.selectedCourtHall.takeIf { it.isNotBlank() }
                    )
                }
            }
            st.activeTab == AppTab.CASE_STATUS &&
                st.activeSearchMode != null &&
                st.activeSearchMode != CaseSearchMode.CNR_NUMBER &&
                st.selectedComplexCode.isNotBlank() -> {
                val mode = st.activeSearchMode
                loadedCaseTypesComplexKey = ""
                loadedPoliceStationsComplexKey = ""
                if (mode == CaseSearchMode.ACT) {
                    _uiState.update { it.copy(liveActs = emptyList()) }
                }
                modePrepJob?.cancel()
                captchaJob?.cancel()
                modePrepJob = viewModelScope.launch {
                    val targetRoute = when (st.courtTier) {
                        CourtTier.HIGH_COURT -> ECourtsPortalRoute.HIGH_COURT_MAIN
                        CourtTier.SUPREME_COURT -> ECourtsPortalRoute.SUPREME_COURT_MAIN
                        CourtTier.DISTRICT_COURT -> ECourtsPortalRoute.DISTRICT_CASE_STATUS
                    }
                    liveClient.alignRoute(targetRoute)
                    loadCaseStatusModeDropdownsOnDemand(
                        tier = st.courtTier,
                        stateCode = st.selectedStateCode,
                        distCode = st.selectedDistrictCode,
                        complexCode = st.selectedComplexCode,
                        mode = mode
                    )
                    refreshCaptcha(targetRoute)
                }
            }
            st.activeTab == AppTab.CAUSE_LIST &&
                st.selectedComplexCode.isNotBlank() &&
                st.liveCauseListCourts.isEmpty() -> {
                cascadeJob?.cancel()
                modePrepJob?.cancel()
                captchaJob?.cancel()
                cascadeJob = viewModelScope.launch {
                    cascadeFromComplex(
                        tier = st.courtTier,
                        stateCode = st.selectedStateCode,
                        distCode = st.selectedDistrictCode,
                        complexCode = st.selectedComplexCode,
                        preferredCourt = st.selectedCourtHall.takeIf { it.isNotBlank() }
                    )
                }
            }
            else -> refreshLiveJurisdiction()
        }
    }

    fun savePersonalGeminiApiKey(rawKey: String) {
        val cleaned = rawKey.trim()
        if (cleaned.isBlank()) {
            showMessage("Please paste a valid Gemini API key first.")
            return
        }
        localSettings?.savePersonalGeminiApiKey(cleaned)
        _uiState.update {
            it.copy(
                hasPersonalGeminiApiKey = true,
                maskedPersonalGeminiApiKey = localSettings?.getMaskedPersonalGeminiApiKey() ?: "Configured",
                activeAiEngineLabel = aiController.activeEngineLabel(),
                lastAiErrorRaw = null,
                aiConnectionTestResult = null
            )
        }
        showMessage("Personal Gemini API key saved locally on this device.")
    }

    fun clearPersonalGeminiApiKey() {
        localSettings?.clearPersonalGeminiApiKey()
        _uiState.update {
            it.copy(
                hasPersonalGeminiApiKey = false,
                maskedPersonalGeminiApiKey = "Not configured",
                activeAiEngineLabel = aiController.activeEngineLabel(),
                aiConnectionTestResult = null
            )
        }
        showMessage("Removed personal Gemini API key. Switched back to Firebase AI Logic.")
    }

    fun testAiConnection() {
        if (_uiState.value.isTestingAiConnection) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingAiConnection = true, aiConnectionTestResult = null) }
            val result = aiController.testConnection()
            result
                .onSuccess { msg ->
                    _uiState.update {
                        it.copy(
                            isTestingAiConnection = false,
                            aiConnectionTestResult = "OK — $msg",
                            lastAiErrorRaw = null
                        )
                    }
                }
                .onFailure { err ->
                    val raw = "${err.javaClass.simpleName}: ${err.localizedMessage ?: err.toString()}"
                    _uiState.update {
                        it.copy(
                            isTestingAiConnection = false,
                            aiConnectionTestResult = "Failed — $raw",
                            lastAiErrorRaw = raw
                        )
                    }
                }
        }
    }

    fun openAiSettings() {
        openDrawerDestination(DrawerDestination.SETTINGS)
    }

    private fun startLiveBootstrap(
        tier: CourtTier,
        preferredState: String?,
        preferredDistrict: String?,
        preferredComplex: String?,
        preferredCourt: String? = null,
        forceRefresh: Boolean = false
    ) {
        cascadeJob?.cancel()
        modePrepJob?.cancel()
        captchaJob?.cancel()
        cascadeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    courtTier = tier,
                    liveStates = emptyList(),
                    liveDistricts = emptyList(),
                    liveComplexes = emptyList(),
                    liveCauseListCourts = emptyList(),
                    liveCaseTypes = emptyList(),
                    livePoliceStations = emptyList(),
                    liveActs = emptyList(),
                    selectedState = "",
                    selectedStateCode = "",
                    selectedDistrict = "",
                    selectedDistrictCode = "",
                    selectedComplex = "",
                    selectedComplexCode = "",
                    selectedCourtHall = "",
                    selectedCourtCode = "",
                    selectedCaseType = "",
                    selectedCaseTypeCode = "",
                    selectedPoliceStation = "",
                    selectedPoliceStationCode = "",
                    selectedActName = "",
                    selectedActCode = "",
                    caseStatusResults = emptyList(),
                    hasSearchedCaseStatus = false,
                    causeListResults = emptyList(),
                    hasFetchedCauseList = false,
                    causeListInlineSearch = "",
                    captchaBitmap = null,
                    captchaInput = "",
                    isLoadingStates = true,
                    isLoadingDistricts = false,
                    isLoadingComplexes = false,
                    isLoadingCourts = false,
                    isLoadingComplexMetadata = false,
                    isLoadingCaptcha = false,
                    liveSyncError = null,
                    caseStatusValidationError = null
                )
            }

            try {
                val targetRoute = dropdownRouteForActiveTab(tier)
                liveClient.fetchStates(tier, preferredRoute = targetRoute, forceRefresh = forceRefresh)
                    .onSuccess { states ->
                        // Only auto-select a State if the user has a remembered or explicitly requested State,
                        // OR when only one court exists (Supreme Court of India).
                        val chosenState = when {
                            !preferredState.isNullOrBlank() -> pickBestOption(states, preferredState) ?: states.takeIf { it.size == 1 }?.firstOrNull()
                            tier == CourtTier.SUPREME_COURT || states.size == 1 -> states.firstOrNull()
                            else -> null
                        }
                        _uiState.update {
                            it.copy(
                                liveStates = states,
                                isLoadingStates = false,
                                selectedState = chosenState?.label.orEmpty(),
                                selectedStateCode = chosenState?.code.orEmpty(),
                                lastSyncedTime = currentClockLabel(),
                                liveSyncError = null
                            )
                        }
                        if (chosenState != null) {
                            cascadeFromState(
                                tier = tier,
                                stateCode = chosenState.code,
                                preferredDistrict = preferredDistrict,
                                preferredComplex = preferredComplex,
                                preferredCourt = preferredCourt
                            )
                        } else if (_uiState.value.activeTab == AppTab.CAUSE_LIST || _uiState.value.activeSearchMode != null) {
                            // Still load live CAPTCHA when a form with CAPTCHA is visible
                            refreshCaptcha(currentPortalRoute())
                        }
                    }
                    .onFailure { err ->
                        Log.e(TAG, "Live state sync failed for ${tier.label}", err)
                        _uiState.update {
                            it.copy(
                                isLoadingStates = false,
                                liveSyncError = ECourtsLiveClient.formatDropdownSyncError(err, "states")
                            )
                        }
                    }
            } finally {
                _uiState.update { if (it.isLoadingStates) it.copy(isLoadingStates = false) else it }
            }
        }
    }

    private suspend fun cascadeFromState(
        tier: CourtTier,
        stateCode: String,
        preferredDistrict: String? = null,
        preferredComplex: String? = null,
        preferredCourt: String? = null
    ) {
        _uiState.update {
            it.copy(
                liveDistricts = emptyList(),
                liveComplexes = emptyList(),
                liveCauseListCourts = emptyList(),
                liveCaseTypes = emptyList(),
                livePoliceStations = emptyList(),
                liveActs = emptyList(),
                selectedDistrict = "",
                selectedDistrictCode = "",
                selectedComplex = "",
                selectedComplexCode = "",
                selectedCourtHall = "",
                selectedCourtCode = "",
                selectedCaseType = "",
                selectedCaseTypeCode = "",
                selectedPoliceStation = "",
                selectedPoliceStationCode = "",
                caseStatusResults = emptyList(),
                hasSearchedCaseStatus = false,
                causeListResults = emptyList(),
                hasFetchedCauseList = false,
                isLoadingStates = false,
                isLoadingDistricts = true,
                isLoadingComplexes = false,
                isLoadingCourts = false,
                isLoadingComplexMetadata = false,
                liveSyncError = null
            )
        }

        try {
            val targetRoute = dropdownRouteForActiveTab(tier)
            liveClient.fetchDistricts(tier, stateCode, preferredRoute = targetRoute)
                .onSuccess { districts ->
                    val chosenDist = pickBestOption(districts, preferredDistrict)
                        ?: districts.firstOrNull()
                    _uiState.update {
                        it.copy(
                            liveDistricts = districts,
                            isLoadingDistricts = false,
                            selectedDistrict = chosenDist?.label.orEmpty(),
                            selectedDistrictCode = chosenDist?.code.orEmpty(),
                            lastSyncedTime = currentClockLabel(),
                            liveSyncError = null
                        )
                    }
                    if (chosenDist != null) {
                        localSettings?.saveJurisdiction(
                            tier = tier,
                            state = _uiState.value.selectedState,
                            district = chosenDist.label
                        )
                        cascadeFromDistrict(
                            tier = tier,
                            stateCode = stateCode,
                            distCode = chosenDist.code,
                            distLabel = chosenDist.label,
                            preferredComplex = preferredComplex,
                            preferredCourt = preferredCourt
                        )
                    }
                }
                .onFailure { err ->
                    val targetNoun = if (tier == CourtTier.HIGH_COURT) "High Court benches" else "districts"
                    Log.e(TAG, "Live $targetNoun sync failed", err)
                    _uiState.update {
                        it.copy(
                            isLoadingDistricts = false,
                            liveSyncError = ECourtsLiveClient.formatDropdownSyncError(err, targetNoun)
                        )
                    }
                }
        } finally {
            _uiState.update { if (it.isLoadingDistricts) it.copy(isLoadingDistricts = false) else it }
        }
    }

    private suspend fun cascadeFromDistrict(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        distLabel: String,
        preferredComplex: String? = null,
        preferredCourt: String? = null
    ) {
        _uiState.update {
            it.copy(
                liveComplexes = emptyList(),
                liveCauseListCourts = emptyList(),
                liveCaseTypes = emptyList(),
                livePoliceStations = emptyList(),
                liveActs = emptyList(),
                selectedComplex = "",
                selectedComplexCode = "",
                selectedCourtHall = "",
                selectedCourtCode = "",
                selectedCaseType = "",
                selectedCaseTypeCode = "",
                selectedPoliceStation = "",
                selectedPoliceStationCode = "",
                caseStatusResults = emptyList(),
                hasSearchedCaseStatus = false,
                causeListResults = emptyList(),
                hasFetchedCauseList = false,
                isLoadingDistricts = false,
                isLoadingComplexes = true,
                isLoadingCourts = false,
                isLoadingComplexMetadata = false,
                liveSyncError = null
            )
        }

        try {
            val targetRoute = dropdownRouteForActiveTab(tier)
            liveClient.fetchComplexes(tier, stateCode, distCode, preferredRoute = targetRoute)
                .onSuccess { rawComplexes ->
                    val complexes = if (tier == CourtTier.HIGH_COURT) {
                        listOf(ECourtsOption(code = distCode, label = distLabel, isHeader = false))
                    } else {
                        rawComplexes
                    }
                    val chosenComplex = pickBestOption(complexes, preferredComplex)
                        ?: complexes.firstOrNull()
                    _uiState.update {
                        it.copy(
                            liveComplexes = complexes,
                            isLoadingComplexes = false,
                            selectedComplex = chosenComplex?.label.orEmpty(),
                            selectedComplexCode = chosenComplex?.code.orEmpty(),
                            lastSyncedTime = currentClockLabel(),
                            liveSyncError = null
                        )
                    }
                    if (chosenComplex != null) {
                        localSettings?.saveJurisdiction(
                            tier = tier,
                            state = _uiState.value.selectedState,
                            district = distLabel,
                            complex = chosenComplex.label
                        )
                        cascadeFromComplex(tier, stateCode, distCode, chosenComplex.code, preferredCourt = preferredCourt)
                    }
                }
                .onFailure { err ->
                    Log.e(TAG, "Live court complex sync failed", err)
                    _uiState.update {
                        it.copy(
                            isLoadingComplexes = false,
                            liveSyncError = ECourtsLiveClient.formatDropdownSyncError(err, "court complexes")
                        )
                    }
                }
        } finally {
            _uiState.update { if (it.isLoadingComplexes) it.copy(isLoadingComplexes = false) else it }
        }
    }

    private suspend fun cascadeFromComplex(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        complexCode: String,
        preferredCourt: String? = null
    ) {
        val initialTab = _uiState.value.activeTab
        val shouldFetchCauseList = ECourtsLiveClient.shouldFetchCauseListCourtsOnComplexChange(initialTab)
        _uiState.update {
            it.copy(
                liveCauseListCourts = emptyList(),
                liveCaseTypes = emptyList(),
                livePoliceStations = emptyList(),
                liveActs = emptyList(),
                selectedCourtHall = "",
                selectedCourtCode = "",
                selectedCaseType = "",
                selectedCaseTypeCode = "",
                selectedPoliceStation = "",
                selectedPoliceStationCode = "",
                selectedActName = "",
                selectedActCode = "",
                caseStatusResults = emptyList(),
                hasSearchedCaseStatus = false,
                causeListResults = emptyList(),
                hasFetchedCauseList = false,
                isLoadingComplexes = false,
                isLoadingCourts = shouldFetchCauseList,
                isLoadingComplexMetadata = false,
                liveSyncError = null
            )
        }

        loadedCaseTypesComplexKey = ""
        loadedPoliceStationsComplexKey = ""

        try {
            val currentState = _uiState.value
            // When an AI Command Center lookup is active, keep the browser session locked to the AI
            // lookup's route and NEVER kick off Cause List judge-roster fetches or Cause List CAPTCHAs.
            if (currentState.activeTab == AppTab.AI && currentState.pendingAiLookup != null) {
                _uiState.update {
                    it.copy(
                        isLoadingCourts = false,
                        isLoadingComplexMetadata = false,
                        lastSyncedTime = currentClockLabel()
                    )
                }
                return
            }

            if (currentState.activeTab == AppTab.CASE_STATUS) {
                val activeMode = currentState.activeSearchMode
                _uiState.update { it.copy(isLoadingCourts = false) }
                when {
                    activeMode == null -> {
                        // On Case Status landing grid: Jurisdiction is already synced on DISTRICT_CASE_STATUS.
                        // Never navigate away to Cause List or fetch Cause List court/judge names!
                        _uiState.update {
                            it.copy(
                                isLoadingComplexMetadata = false,
                                lastSyncedTime = currentClockLabel(),
                                liveSyncError = null
                            )
                        }
                    }
                    activeMode == CaseSearchMode.CNR_NUMBER -> {
                        _uiState.update {
                            it.copy(
                                isLoadingComplexMetadata = false,
                                lastSyncedTime = currentClockLabel(),
                                liveSyncError = null
                            )
                        }
                        refreshCaptcha(currentPortalRoute())
                    }
                    else -> {
                        // On-demand loading for Case Status mode: load only the dropdown needed for this active mode
                        loadCaseStatusModeDropdownsOnDemand(
                            tier = tier,
                            stateCode = stateCode,
                            distCode = distCode,
                            complexCode = complexCode,
                            mode = activeMode
                        )
                        _uiState.update { it.copy(isLoadingComplexMetadata = false, lastSyncedTime = currentClockLabel()) }
                        refreshCaptcha(currentPortalRoute())
                    }
                }
                return
            }

            if (!ECourtsLiveClient.shouldFetchCauseListCourtsOnComplexChange(currentState.activeTab)) {
                _uiState.update {
                    it.copy(
                        isLoadingCourts = false,
                        isLoadingComplexMetadata = false,
                        lastSyncedTime = currentClockLabel()
                    )
                }
                return
            }

            // Cause List flow: load ONLY Court/Judge roster, then CAPTCHA — no cross-route prefetches!
            val courtsResult = liveClient.fetchCauseListCourts(tier, stateCode, distCode, complexCode)
            courtsResult
                .onSuccess { courts ->
                    val selectableCourts = courts.filterNot { it.isHeader }
                    val chosenCourt = pickBestOption(selectableCourts, preferredCourt)
                        ?: selectableCourts.firstOrNull()
                    _uiState.update {
                        it.copy(
                            liveCauseListCourts = courts,
                            selectedCourtHall = chosenCourt?.label.orEmpty(),
                            selectedCourtCode = chosenCourt?.code.orEmpty(),
                            isLoadingCourts = false,
                            isLoadingComplexMetadata = false,
                            lastSyncedTime = currentClockLabel(),
                            liveSyncError = null
                        )
                    }
                }
                .onFailure { err ->
                    Log.e(TAG, "Live court/judge roster sync failed", err)
                    _uiState.update {
                        it.copy(
                            isLoadingCourts = false,
                            isLoadingComplexMetadata = false,
                            liveSyncError = ECourtsLiveClient.formatDropdownSyncError(err, "court/judge names")
                        )
                    }
                }

            // Load live CAPTCHA LAST inside the exact same settled Cause List session
            val causeRoute = when (tier) {
                CourtTier.HIGH_COURT -> ECourtsPortalRoute.HIGH_COURT_MAIN
                CourtTier.SUPREME_COURT -> ECourtsPortalRoute.SUPREME_COURT_CAUSE_LIST
                CourtTier.DISTRICT_COURT -> ECourtsPortalRoute.DISTRICT_CAUSE_LIST
            }
            refreshCaptcha(causeRoute)
        } finally {
            _uiState.update {
                if (it.isLoadingCourts || it.isLoadingComplexMetadata) {
                    it.copy(isLoadingCourts = false, isLoadingComplexMetadata = false)
                } else {
                    it
                }
            }
        }
    }

    private suspend fun loadCaseStatusModeDropdownsOnDemand(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        complexCode: String,
        mode: CaseSearchMode
    ) {
        if (stateCode.isBlank() || distCode.isBlank() || complexCode.isBlank()) return
        val cacheKey = "${tier.name}|$stateCode|$distCode|$complexCode"
        try {
            when (mode) {
                CaseSearchMode.CASE_NUMBER, CaseSearchMode.CASE_TYPE -> {
                    if (loadedCaseTypesComplexKey != cacheKey || _uiState.value.liveCaseTypes.isEmpty()) {
                        _uiState.update { it.copy(isLoadingComplexMetadata = true, liveSyncError = null) }
                        liveClient.fetchCaseTypes(tier, stateCode, distCode, complexCode)
                            .onSuccess { caseTypes ->
                                if (caseTypes.isNotEmpty()) loadedCaseTypesComplexKey = cacheKey
                                _uiState.update {
                                    it.copy(
                                        liveCaseTypes = caseTypes,
                                        isLoadingComplexMetadata = false,
                                        lastSyncedTime = currentClockLabel(),
                                        liveSyncError = null
                                    )
                                }
                            }
                            .onFailure { err ->
                                Log.w(TAG, "Live case types sync failed: ${err.message}")
                                _uiState.update {
                                    it.copy(
                                        isLoadingComplexMetadata = false,
                                        liveSyncError = ECourtsLiveClient.formatDropdownSyncError(err, "case types")
                                    )
                                }
                            }
                    }
                }
                CaseSearchMode.FIR_NUMBER, CaseSearchMode.PRE_TRIAL_APPLICATION -> {
                    if (loadedPoliceStationsComplexKey != cacheKey || _uiState.value.livePoliceStations.isEmpty()) {
                        _uiState.update { it.copy(isLoadingComplexMetadata = true, liveSyncError = null) }
                        liveClient.fetchPoliceStations(tier, stateCode, distCode, complexCode)
                            .onSuccess { stations ->
                                if (stations.isNotEmpty()) loadedPoliceStationsComplexKey = cacheKey
                                _uiState.update {
                                    it.copy(
                                        livePoliceStations = stations,
                                        isLoadingComplexMetadata = false,
                                        lastSyncedTime = currentClockLabel(),
                                        liveSyncError = null
                                    )
                                }
                            }
                            .onFailure { err ->
                                Log.w(TAG, "Live police stations sync failed: ${err.message}")
                                _uiState.update {
                                    it.copy(
                                        isLoadingComplexMetadata = false,
                                        liveSyncError = ECourtsLiveClient.formatDropdownSyncError(err, "police stations")
                                    )
                                }
                            }
                    }
                }
                CaseSearchMode.ACT -> {
                    if (_uiState.value.liveActs.isEmpty()) {
                        _uiState.update { it.copy(isLoadingComplexMetadata = true, liveSyncError = null) }
                        liveClient.fetchActs(tier, stateCode, distCode, complexCode, "")
                            .onSuccess { acts ->
                                _uiState.update {
                                    it.copy(
                                        liveActs = acts,
                                        selectedActName = acts.firstOrNull()?.label ?: it.selectedActName,
                                        selectedActCode = acts.firstOrNull()?.code ?: it.selectedActCode,
                                        isLoadingComplexMetadata = false,
                                        lastSyncedTime = currentClockLabel(),
                                        liveSyncError = null
                                    )
                                }
                            }
                            .onFailure { err ->
                                Log.w(TAG, "Live acts sync failed: ${err.message}")
                                _uiState.update {
                                    it.copy(
                                        isLoadingComplexMetadata = false,
                                        liveSyncError = ECourtsLiveClient.formatDropdownSyncError(err, "acts")
                                    )
                                }
                            }
                    }
                }
                else -> Unit
            }
        } finally {
            _uiState.update { if (it.isLoadingComplexMetadata) it.copy(isLoadingComplexMetadata = false) else it }
        }
    }

    fun updateCaptchaInput(input: String) {
        _uiState.update { it.copy(captchaInput = input, caseStatusValidationError = null) }
    }

    fun refreshCaptcha() {
        refreshCaptcha(routeOverride = null, settleDelayMs = 0L)
    }

    fun refreshCaptcha(routeOverride: ECourtsPortalRoute?, settleDelayMs: Long = 0L) {
        captchaJob?.cancel()
        val tier = _uiState.value.courtTier
        if (!isCourtTierSyncEnabled(tier)) {
            _uiState.update { it.copy(isLoadingCaptcha = false) }
            return
        }
        val activeSearchMode = _uiState.value.activeSearchMode
        val targetRoute = routeOverride ?: currentPortalRoute()
        captchaJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCaptcha = true, captchaInput = "") }
            try {
                if (settleDelayMs > 0L) {
                    delay(settleDelayMs)
                }
                liveClient.waitForAiSessionIdle(tier, targetRoute)
                liveClient.fetchCaptchaBitmap(tier, preferredRoute = targetRoute, searchMode = activeSearchMode)
                    .onSuccess { bmp ->
                        val isRefresh = hasEverLoadedCaptcha
                        hasEverLoadedCaptcha = true
                        _uiState.update {
                            it.copy(
                                captchaBitmap = bmp,
                                isLoadingCaptcha = false
                            )
                        }
                        // Pure lifecycle event only — CAPTCHA bitmap/characters are strictly never exposed to extensions
                        triggerAppScriptsForEvent(
                            event = if (isRefresh) ScriptTriggerEvent.ON_CAPTCHA_REFRESHED else ScriptTriggerEvent.ON_CAPTCHA_LOADED,
                            vars = mapOf("status" to if (isRefresh) "REFRESHED" else "LOADED"),
                            context = appContext
                        )
                    }
                    .onFailure { err ->
                        Log.w(TAG, "CAPTCHA fetch failed: ${err.message}")
                        _uiState.update {
                            it.copy(
                                isLoadingCaptcha = false,
                                liveSyncError = ECourtsLiveClient.formatDropdownSyncError(err, "live CAPTCHA image")
                            )
                        }
                    }
            } finally {
                _uiState.update { if (it.isLoadingCaptcha) it.copy(isLoadingCaptcha = false) else it }
            }
        }
    }

    // --- Unified Jurisdiction Selection Actions ---

    fun selectStateByLabel(stateLabel: String) {
        val option = _uiState.value.liveStates.firstOrNull { it.label.equals(stateLabel, ignoreCase = true) }
            ?: return
        val st = _uiState.value
        val tier = st.courtTier
        if (option.code == st.selectedStateCode && st.liveDistricts.isNotEmpty() && st.liveSyncError.isNullOrBlank()) return
        localSettings?.saveJurisdiction(
            tier = tier,
            state = option.label,
            district = "",
            complex = "",
            courtHall = ""
        )
        _uiState.update {
            it.copy(
                selectedState = option.label,
                selectedStateCode = option.code,
                caseStatusValidationError = null,
                liveSyncError = null
            )
        }
        cascadeJob?.cancel()
        modePrepJob?.cancel()
        captchaJob?.cancel()
        cascadeJob = viewModelScope.launch {
            cascadeFromState(tier = tier, stateCode = option.code)
        }
    }

    fun selectDistrictByLabel(districtLabel: String) {
        val option = _uiState.value.liveDistricts.firstOrNull { it.label.equals(districtLabel, ignoreCase = true) }
            ?: return
        val st = _uiState.value
        if (option.code == st.selectedDistrictCode && st.liveComplexes.isNotEmpty() && st.liveSyncError.isNullOrBlank()) return
        localSettings?.saveJurisdiction(
            tier = st.courtTier,
            state = st.selectedState,
            district = option.label,
            complex = "",
            courtHall = ""
        )
        _uiState.update {
            it.copy(
                selectedDistrict = option.label,
                selectedDistrictCode = option.code,
                caseStatusValidationError = null,
                liveSyncError = null
            )
        }
        cascadeJob?.cancel()
        modePrepJob?.cancel()
        captchaJob?.cancel()
        cascadeJob = viewModelScope.launch {
            cascadeFromDistrict(
                tier = st.courtTier,
                stateCode = st.selectedStateCode,
                distCode = option.code,
                distLabel = option.label
            )
        }
    }

    fun selectComplexByLabel(complexLabel: String) {
        val option = _uiState.value.liveComplexes.firstOrNull { it.label.equals(complexLabel, ignoreCase = true) }
            ?: return
        val st = _uiState.value
        val alreadyReady = option.code == st.selectedComplexCode &&
            st.liveSyncError.isNullOrBlank() &&
            if (st.activeTab == AppTab.CAUSE_LIST) st.liveCauseListCourts.isNotEmpty() else true
        if (alreadyReady) return
        localSettings?.saveJurisdiction(
            tier = st.courtTier,
            state = st.selectedState,
            district = st.selectedDistrict,
            complex = option.label,
            courtHall = ""
        )
        _uiState.update {
            it.copy(
                selectedComplex = option.label,
                selectedComplexCode = option.code,
                caseStatusValidationError = null,
                liveSyncError = null
            )
        }
        cascadeJob?.cancel()
        modePrepJob?.cancel()
        captchaJob?.cancel()
        cascadeJob = viewModelScope.launch {
            cascadeFromComplex(
                tier = st.courtTier,
                stateCode = st.selectedStateCode,
                distCode = st.selectedDistrictCode,
                complexCode = option.code
            )
        }
    }

    fun selectCauseListCourtByLabel(courtLabel: String) {
        val st = _uiState.value
        val option = st.liveCauseListCourts.firstOrNull {
            !it.isHeader && it.label.equals(courtLabel, ignoreCase = true)
        }
        val finalLabel = option?.label ?: courtLabel
        localSettings?.saveJurisdiction(
            tier = st.courtTier,
            state = st.selectedState,
            district = st.selectedDistrict,
            complex = st.selectedComplex,
            courtHall = finalLabel
        )
        _uiState.update {
            it.copy(
                selectedCourtHall = finalLabel,
                selectedCourtCode = option?.code.orEmpty(),
                causeListResults = emptyList(),
                hasFetchedCauseList = false,
                causeListInlineSearch = ""
            )
        }
    }

    // --- Live Case Status Form Actions (All 10 Official Modes) ---

    fun openCaseSearchMode(mode: CaseSearchMode) {
        _uiState.update {
            it.copy(
                activeSearchMode = mode,
                caseStatusQuery = "",
                caseStatusValidationError = null,
                liveSyncError = null,
                caseStatusResults = emptyList(),
                hasSearchedCaseStatus = false
            )
        }
        val st = _uiState.value
        if (!isCourtTierSyncEnabled(st.courtTier)) {
            showMessage("${st.courtTier.label} live sync is paused in Settings.")
            return
        }
        val targetRoute = when {
            st.courtTier == CourtTier.HIGH_COURT -> ECourtsPortalRoute.HIGH_COURT_MAIN
            st.courtTier == CourtTier.SUPREME_COURT -> ECourtsPortalRoute.SUPREME_COURT_MAIN
            mode == CaseSearchMode.CNR_NUMBER -> ECourtsPortalRoute.DISTRICT_CNR_HOME
            else -> ECourtsPortalRoute.DISTRICT_CASE_STATUS
        }

        modePrepJob?.cancel()
        modePrepJob = viewModelScope.launch {
            // Wait for any in-flight State -> District -> Complex cascade to finish before
            // competing for the single headless WebView bridge.
            val runningCascade = cascadeJob
            if (runningCascade != null && runningCascade.isActive) {
                runningCascade.join()
            }
            val routeChanged = liveClient.alignRoute(targetRoute).getOrDefault(false)
            if (mode != CaseSearchMode.CNR_NUMBER) {
                val latest = _uiState.value
                loadCaseStatusModeDropdownsOnDemand(
                    tier = latest.courtTier,
                    stateCode = latest.selectedStateCode,
                    distCode = latest.selectedDistrictCode,
                    complexCode = latest.selectedComplexCode,
                    mode = mode
                )
            }
            val currentAfter = _uiState.value
            if (routeChanged ||
                currentAfter.courtTier == CourtTier.SUPREME_COURT ||
                currentAfter.captchaBitmap == null ||
                !liveClient.isCaptchaBoundToRoute(currentAfter.courtTier, targetRoute)
            ) {
                refreshCaptcha(targetRoute)
            }
        }
    }

    fun closeCaseSearchMode() {
        _uiState.update { it.copy(activeSearchMode = null, caseStatusValidationError = null, liveSyncError = null) }
    }

    fun updateCaseStatusQuery(query: String) {
        _uiState.update { it.copy(caseStatusQuery = query, caseStatusValidationError = null) }
        triggerAppScriptsForEvent(
            event = ScriptTriggerEvent.ON_INPUT_CHANGED,
            vars = mapOf("query" to query, "target" to "CASE_STATUS_QUERY"),
            context = appContext
        )
    }

    fun updateCaseStatusYear(year: String) {
        _uiState.update { it.copy(caseStatusYear = year, caseStatusValidationError = null) }
    }

    fun updateSelectedCaseType(caseTypeLabel: String) {
        val code = _uiState.value.liveCaseTypes
            .firstOrNull { it.label.equals(caseTypeLabel, ignoreCase = true) }?.code.orEmpty()
        _uiState.update {
            it.copy(
                selectedCaseType = caseTypeLabel,
                selectedCaseTypeCode = code,
                caseStatusValidationError = null
            )
        }
    }

    fun updateStatusFilter(filter: CaseStatusFilter) {
        _uiState.update { it.copy(selectedStatusFilter = filter) }
    }

    fun updateSelectedPoliceStation(psLabel: String) {
        val code = _uiState.value.livePoliceStations
            .firstOrNull { it.label.equals(psLabel, ignoreCase = true) }?.code.orEmpty()
        _uiState.update {
            it.copy(
                selectedPoliceStation = psLabel,
                selectedPoliceStationCode = code,
                caseStatusValidationError = null
            )
        }
    }

    fun updateSelectedFirType(firType: FirType) {
        _uiState.update { it.copy(selectedFirType = firType) }
    }

    fun updateSelectedPreTrialType(preTrialType: PreTrialType) {
        _uiState.update { it.copy(selectedPreTrialType = preTrialType) }
    }

    fun updateAdvocateSearchBy(by: AdvocateSearchBy) {
        _uiState.update {
            it.copy(selectedAdvocateSearchBy = by, caseStatusQuery = "", caseStatusValidationError = null)
        }
    }

    fun updateAdvocateDateDisplay(displayDate: String) {
        _uiState.update { it.copy(advocateDateDisplay = displayDate, caseStatusValidationError = null) }
    }

    fun updateActSearchText(text: String) {
        _uiState.update { it.copy(actSearchText = text) }
    }

    fun searchLiveActs(queryText: String) {
        val st = _uiState.value
        if (st.selectedStateCode.isBlank() || st.selectedDistrictCode.isBlank() || st.selectedComplexCode.isBlank()) return
        viewModelScope.launch {
            liveClient.fetchActs(
                tier = st.courtTier,
                stateCode = st.selectedStateCode,
                distCode = st.selectedDistrictCode,
                complexRawCode = st.selectedComplexCode,
                searchText = queryText.trim()
            ).onSuccess { acts ->
                _uiState.update {
                    it.copy(
                        liveActs = acts,
                        selectedActName = acts.firstOrNull()?.label ?: it.selectedActName,
                        selectedActCode = acts.firstOrNull()?.code ?: it.selectedActCode
                    )
                }
            }
        }
    }

    fun updateSelectedActName(actLabel: String) {
        val code = _uiState.value.liveActs
            .firstOrNull { it.label.equals(actLabel, ignoreCase = true) }?.code.orEmpty()
        _uiState.update {
            it.copy(selectedActName = actLabel, selectedActCode = code, caseStatusValidationError = null)
        }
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
                caseStatusYear = LocalDate.now().year.toString(),
                selectedCaseType = "",
                selectedCaseTypeCode = "",
                selectedStatusFilter = CaseStatusFilter.PENDING,
                selectedPoliceStation = "",
                selectedPoliceStationCode = "",
                selectedFirType = FirType.I,
                selectedPreTrialType = PreTrialType.REMAND,
                selectedAdvocateSearchBy = AdvocateSearchBy.ADVOCATE_NAME,
                advocateDateDisplay = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")),
                actSearchText = "",
                selectedActName = "",
                selectedActCode = "",
                underSection = "",
                selectedCaveatSearchType = CaveatSearchType.ANYWHERE,
                caveateeText = "",
                captchaInput = "",
                caseStatusValidationError = null,
                caseStatusResults = emptyList(),
                hasSearchedCaseStatus = false
            )
        }
        refreshCaptcha()
        showMessage("Search form reset.")
    }

    fun executeCaseStatusSearch() {
        val st = _uiState.value
        val mode = st.activeSearchMode ?: CaseSearchMode.CASE_NUMBER
        val q = st.caseStatusQuery.trim()
        val y = st.caseStatusYear.trim()
        val captcha = st.captchaInput.trim()

        val isScInstantDirect = st.courtTier == CourtTier.SUPREME_COURT && (
            mode == CaseSearchMode.FILING_NUMBER ||
                (mode == CaseSearchMode.CNR_NUMBER && q.uppercase().startsWith("SCIN"))
            )
        val errorMsg = when {
            mode != CaseSearchMode.CNR_NUMBER && st.selectedStateCode.isBlank() ->
                "Wait for official States to sync or tap Refresh."
            mode != CaseSearchMode.CNR_NUMBER && st.selectedDistrictCode.isBlank() ->
                "Please select a District / Bench."
            mode != CaseSearchMode.CNR_NUMBER && st.selectedComplexCode.isBlank() ->
                "Please select a Court Complex."
            captcha.isBlank() && !isScInstantDirect -> "Please enter the live CAPTCHA code shown below."
            else -> when (mode) {
                CaseSearchMode.CASE_NUMBER -> when {
                    st.selectedCaseTypeCode.isBlank() -> "Please select a Case Type."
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
                    st.selectedPoliceStationCode.isBlank() -> "Please select a Police Station."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.ADVOCATE -> when {
                    st.selectedAdvocateSearchBy != AdvocateSearchBy.DATE_CASE_LIST && q.isBlank() ->
                        "Please enter ${st.selectedAdvocateSearchBy.inputLabel}."
                    else -> null
                }
                CaseSearchMode.ACT -> when {
                    st.selectedActCode.isBlank() -> "Please select an Act Type."
                    else -> null
                }
                CaseSearchMode.CASE_TYPE -> when {
                    st.selectedCaseTypeCode.isBlank() -> "Please select a Case Type."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.CAVEAT -> when {
                    q.isBlank() -> "Please enter Caveator name or Caveat number."
                    else -> null
                }
                CaseSearchMode.PRE_TRIAL_APPLICATION -> when {
                    st.selectedPoliceStationCode.isBlank() -> "Please select a Police Station."
                    else -> null
                }
                CaseSearchMode.CNR_NUMBER -> when {
                    q.length < 10 -> "Please enter a valid 16-character CNR Number."
                    else -> null
                }
            }
        }

        if (errorMsg != null) {
            _uiState.update { it.copy(caseStatusValidationError = errorMsg) }
            return
        }

        val params = CaseStatusSearchParams(
            mode = mode,
            courtTier = st.courtTier,
            state = st.selectedState,
            district = st.selectedDistrict,
            courtComplex = st.selectedComplex,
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

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingCaseStatus = true,
                    caseStatusValidationError = null,
                    liveSyncError = null
                )
            }
            triggerAppScriptsForEvent(
                event = ScriptTriggerEvent.ON_SEARCH_STARTED,
                vars = mapOf("query" to q, "mode" to mode.name),
                context = appContext
            )
            val submitRoute = when {
                st.courtTier == CourtTier.HIGH_COURT -> ECourtsPortalRoute.HIGH_COURT_MAIN
                st.courtTier == CourtTier.SUPREME_COURT -> ECourtsPortalRoute.SUPREME_COURT_MAIN
                mode == CaseSearchMode.CNR_NUMBER -> ECourtsPortalRoute.DISTRICT_CNR_HOME
                else -> ECourtsPortalRoute.DISTRICT_CASE_STATUS
            }
            liveClient.submitCaseStatus(
                params = params,
                stateCode = st.selectedStateCode,
                distCode = st.selectedDistrictCode,
                complexRawCode = st.selectedComplexCode,
                caseTypeCode = st.selectedCaseTypeCode,
                policeStationCode = st.selectedPoliceStationCode,
                actCode = st.selectedActCode,
                captchaCode = captcha
            ).onSuccess { outcome ->
                _uiState.update {
                    it.copy(
                        isSubmittingCaseStatus = false,
                        caseStatusResults = outcome.records,
                        hasSearchedCaseStatus = true,
                        activeCaseHistory = outcome.directHistory ?: it.activeCaseHistory,
                        lastSyncedTime = currentClockLabel()
                    )
                }
                triggerAppScriptsForEvent(
                    event = ScriptTriggerEvent.ON_SEARCH_COMPLETED,
                    vars = mapOf(
                        "query" to q,
                        "mode" to mode.name,
                        "result_count" to outcome.records.size.toString()
                    ),
                    context = appContext
                )
                refreshCaptcha(submitRoute, settleDelayMs = 250L)
            }.onFailure { err ->
                Log.w(TAG, "Live case status search failed", err)
                val errText = err.localizedMessage ?: "Live search failed. Please retry."
                _uiState.update {
                    it.copy(
                        isSubmittingCaseStatus = false,
                        caseStatusValidationError = errText
                    )
                }
                triggerAppScriptsForEvent(
                    event = ScriptTriggerEvent.ON_SEARCH_FAILED,
                    vars = mapOf("query" to q, "mode" to mode.name, "error" to errText),
                    context = appContext
                )
                refreshCaptcha(submitRoute, settleDelayMs = 450L)
            }
        }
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
                .onSuccess {
                    showMessage("Saved ${record.caseNumber} to My Cases.")
                    triggerAppScriptsForEvent(
                        event = ScriptTriggerEvent.ON_CASE_SAVED,
                        vars = mapOf(
                            "case_number" to savedCase.caseNumber,
                            "case_title" to savedCase.title,
                            "hearing_date" to (savedCase.nextHearingDate ?: "")
                        ),
                        context = appContext
                    )
                }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save case.") }
        }
    }

    // --- Live Cause List Actions ---

    private var hasUserPickedCauseListDate: Boolean = false

    fun updateCauseListDate(dateIso: String) {
        hasUserPickedCauseListDate = true
        _uiState.update {
            it.copy(
                causeListDateIso = dateIso,
                causeListResults = emptyList(),
                hasFetchedCauseList = false,
                liveSyncError = if (it.liveSyncError != null && ECourtsLiveClient.isOneMonthWindowMessage(it.liveSyncError)) null else it.liveSyncError
            )
        }
    }

    fun updateCauseListInlineSearch(query: String) {
        _uiState.update { it.copy(causeListInlineSearch = query) }
        triggerAppScriptsForEvent(
            event = ScriptTriggerEvent.ON_INPUT_CHANGED,
            vars = mapOf("query" to query, "target" to "CAUSE_LIST_SEARCH"),
            context = appContext
        )
    }

    fun fetchCauseList(type: CauseListType) {
        val st = _uiState.value
        val captcha = st.captchaInput.trim()

        val err = when {
            st.selectedStateCode.isBlank() -> "Official States are still syncing. Please wait or tap Refresh."
            st.selectedDistrictCode.isBlank() -> "Please select a District / Bench."
            st.selectedComplexCode.isBlank() -> "Please select a Court Complex."
            st.selectedCourtCode.isBlank() && !st.appConfig.smartCivilCriminalAutoSwitch -> "Please select a Court / Judge."
            else -> null
        }

        if (err != null) {
            _uiState.update { it.copy(liveSyncError = err) }
            showMessage(err)
            return
        }

        val districtKey = "${st.courtTier.name}_${st.selectedState}_${st.selectedDistrict}"

        // v3.0 Smart Civil / Criminal Court Complex & Judge Auto-Switch (Judge-safe)
        if (st.appConfig.smartCivilCriminalAutoSwitch && st.courtTier == CourtTier.DISTRICT_COURT) {
            val remembered = localSettings?.getLastCourtForListType(districtKey, type)

            // 1. Only auto-switch Court Complex if the current complex is strictly single-jurisdiction
            //    opposite (e.g. Family Court on CRIMINAL) and no compatible judge is explicitly chosen.
            val betterComplex: ECourtsOption? = CauseListSmartSwitcher.resolveComplexSwitchBeforeFetch(
                selectedComplex = st.selectedComplex,
                selectedComplexCode = st.selectedComplexCode,
                selectedCourtCode = st.selectedCourtCode,
                selectedCourtHall = st.selectedCourtHall,
                liveComplexes = st.liveComplexes,
                type = type,
                rememberedComplexLabel = remembered?.first
            )

            if (betterComplex != null) {
                viewModelScope.launch {
                    val switchNote = "Auto-switched Court Complex to \"${betterComplex.label}\" for ${type.label} Cause List."
                    _uiState.update {
                        it.copy(
                            selectedComplex = betterComplex.label,
                            selectedComplexCode = betterComplex.code,
                            selectedCauseListType = type,
                            causeListAutoSwitchBanner = switchNote,
                            liveSyncError = null,
                            debugTelemetry = it.debugTelemetry.copy(
                                lastEventLabel = "AutoSwitch(${type.label})",
                                lastCourtSwitchNote = switchNote
                            )
                        )
                    }
                    localSettings?.saveJurisdiction(
                        tier = st.courtTier,
                        state = st.selectedState,
                        district = st.selectedDistrict,
                        complex = betterComplex.label,
                        courtHall = ""
                    )
                    showMessage(switchNote)
                    triggerAppScriptsForEvent(
                        event = ScriptTriggerEvent.ON_CIVIL_CRIMINAL_SWITCH,
                        vars = mapOf("list_type" to type.label, "court" to betterComplex.label),
                        context = appContext
                    )
                    cascadeFromComplex(
                        tier = st.courtTier,
                        stateCode = st.selectedStateCode,
                        distCode = st.selectedDistrictCode,
                        complexCode = betterComplex.code,
                        preferredCourt = remembered?.second?.takeIf { it.isNotBlank() }
                    )
                    // Also pick the best matching judge inside the newly loaded complex
                    val refreshed = _uiState.value
                    val bestJudge = pickBestCourtForListType(refreshed.liveCauseListCourts, type)
                    if (bestJudge != null && bestJudge.code != refreshed.selectedCourtCode) {
                        selectCauseListCourtByLabel(bestJudge.label)
                    }
                    _uiState.update {
                        it.copy(
                            causeListAutoSwitchBanner = "Auto-switched to ${betterComplex.label} • ${it.selectedCourtHall.ifBlank { "Matching ${type.label} Court" }} (${type.label}). Enter the live CAPTCHA and tap ${type.label}."
                        )
                    }
                }
                return
            }

            // 2. Within the current complex:
            //    - If a Judge is already selected, switch ONLY if the SAME Judge has another seat
            //      better matching Civil/Criminal (NEVER redirect to a different Judge!).
            //    - If no Judge is selected yet, pick the remembered or best matching Judge for this list type.
            val autoJudge = CauseListSmartSwitcher.resolveJudgeSwitchBeforeFetch(
                selectedCourtCode = st.selectedCourtCode,
                selectedCourtHall = st.selectedCourtHall,
                liveCauseListCourts = st.liveCauseListCourts,
                type = type,
                rememberedJudgeLabel = remembered?.second
            )
            if (autoJudge != null && autoJudge.code != st.selectedCourtCode) {
                val switchNote = "Auto-switched court to \"${autoJudge.label}\" for ${type.label} Cause List."
                _uiState.update {
                    it.copy(
                        selectedCourtHall = autoJudge.label,
                        selectedCourtCode = autoJudge.code,
                        selectedCauseListType = type,
                        causeListAutoSwitchBanner = switchNote,
                        debugTelemetry = it.debugTelemetry.copy(
                            lastEventLabel = "AutoJudge(${type.label})",
                            lastCourtSwitchNote = switchNote
                        )
                    )
                }
                localSettings?.saveJurisdiction(
                    tier = st.courtTier,
                    state = st.selectedState,
                    district = st.selectedDistrict,
                    complex = st.selectedComplex,
                    courtHall = autoJudge.label
                )
                triggerAppScriptsForEvent(
                    event = ScriptTriggerEvent.ON_CIVIL_CRIMINAL_SWITCH,
                    vars = mapOf("list_type" to type.label, "court" to autoJudge.label),
                    context = appContext
                )
            }
        }

        val activeState = _uiState.value
        if (activeState.selectedCourtCode.isBlank()) {
            val msg = "Please select a Court / Judge."
            _uiState.update { it.copy(liveSyncError = msg) }
            showMessage(msg)
            return
        }
        if (captcha.isBlank()) {
            val msg = "Please enter the live CAPTCHA code before fetching ${type.label} Cause List."
            _uiState.update { it.copy(liveSyncError = msg) }
            showMessage(msg)
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingCauseList = true,
                    selectedCauseListType = type,
                    liveSyncError = null
                )
            }
            liveClient.submitCauseList(
                tier = activeState.courtTier,
                state = activeState.selectedState,
                stateCode = activeState.selectedStateCode,
                district = activeState.selectedDistrict,
                distCode = activeState.selectedDistrictCode,
                courtComplex = activeState.selectedComplex,
                complexRawCode = activeState.selectedComplexCode,
                courtLabel = activeState.selectedCourtHall,
                courtCode = activeState.selectedCourtCode,
                dateIso = activeState.causeListDateIso,
                listType = type,
                captchaCode = captcha
            ).onSuccess { entries ->
                if (entries.isNotEmpty() && activeState.appConfig.autoLearnPreferences) {
                    localSettings?.saveLastCourtForListType(
                        districtKey = districtKey,
                        type = type,
                        complexLabel = activeState.selectedComplex,
                        courtLabel = activeState.selectedCourtHall
                    )
                }

                // If 0 results returned and Smart Civil/Criminal Auto-Switch is ON, only switch complex
                // when the current complex is strictly opposite jurisdiction (never hijack general complexes or explicit judge).
                var fallbackBanner: String? = null
                if (entries.isEmpty() && activeState.appConfig.smartCivilCriminalAutoSwitch && activeState.courtTier == CourtTier.DISTRICT_COURT) {
                    val altComplex = CauseListSmartSwitcher.resolveComplexSwitchAfterEmpty(
                        selectedComplex = activeState.selectedComplex,
                        selectedComplexCode = activeState.selectedComplexCode,
                        selectedCourtCode = activeState.selectedCourtCode,
                        selectedCourtHall = activeState.selectedCourtHall,
                        liveComplexes = activeState.liveComplexes,
                        type = type
                    )
                    if (altComplex != null) {
                        fallbackBanner = "0 ${type.label} entries in ${activeState.selectedComplex}. Auto-switched to ${altComplex.label} — enter new CAPTCHA to fetch."
                        _uiState.update {
                            it.copy(
                                selectedComplex = altComplex.label,
                                selectedComplexCode = altComplex.code,
                                causeListAutoSwitchBanner = fallbackBanner
                            )
                        }
                        cascadeFromComplex(
                            tier = activeState.courtTier,
                            stateCode = activeState.selectedStateCode,
                            distCode = activeState.selectedDistrictCode,
                            complexCode = altComplex.code
                        )
                    }
                }

                val wasAlreadyLoaded = _uiState.value.hasFetchedCauseList
                _uiState.update {
                    it.copy(
                        isSubmittingCauseList = false,
                        selectedCauseListType = type,
                        causeListResults = entries,
                        hasFetchedCauseList = true,
                        lastSyncedTime = currentClockLabel(),
                        liveSyncError = null,
                        causeListAutoSwitchBanner = fallbackBanner ?: it.causeListAutoSwitchBanner,
                        debugTelemetry = it.debugTelemetry.copy(lastEventLabel = "CauseList(${type.label}:${entries.size})")
                    )
                }
                val listDisplayLabel = if (activeState.courtTier == CourtTier.SUPREME_COURT) {
                    if (type == CauseListType.CRIMINAL) "Regular List" else "Misc. List"
                } else {
                    type.label
                }
                showMessage(
                    fallbackBanner ?: "Synced ${entries.size} live $listDisplayLabel case(s) from ${if (activeState.courtTier == CourtTier.SUPREME_COURT) "Supreme Court" else "eCourts"}."
                )
                val clVars = mapOf(
                    "list_type" to listDisplayLabel,
                    "cause_list_count" to entries.size.toString(),
                    "court" to activeState.selectedCourtHall.ifBlank { activeState.selectedComplex }
                )
                triggerAppScriptsForEvent(
                    event = ScriptTriggerEvent.ON_CAUSE_LIST_LOADED,
                    vars = clVars,
                    context = appContext
                )
                if (wasAlreadyLoaded) {
                    triggerAppScriptsForEvent(
                        event = ScriptTriggerEvent.ON_CAUSE_LIST_REFRESHED,
                        vars = clVars,
                        context = appContext
                    )
                }
                triggerAppScriptsForEvent(
                    event = ScriptTriggerEvent.ON_SEARCH_COMPLETED,
                    vars = clVars + ("mode" to "CAUSE_LIST"),
                    context = appContext
                )
                val causeRoute = when (activeState.courtTier) {
                    CourtTier.HIGH_COURT -> ECourtsPortalRoute.HIGH_COURT_MAIN
                    CourtTier.SUPREME_COURT -> ECourtsPortalRoute.SUPREME_COURT_CAUSE_LIST
                    CourtTier.DISTRICT_COURT -> ECourtsPortalRoute.DISTRICT_CAUSE_LIST
                }
                refreshCaptcha(causeRoute, settleDelayMs = 250L)
            }.onFailure { failure ->
                Log.w(TAG, "Live cause list submit failed", failure)
                val failMsg = failure.localizedMessage ?: "Failed to fetch live Cause List."
                _uiState.update {
                    it.copy(
                        isSubmittingCauseList = false,
                        liveSyncError = failMsg
                    )
                }
                triggerAppScriptsForEvent(
                    event = ScriptTriggerEvent.ON_SEARCH_FAILED,
                    vars = mapOf("mode" to "CAUSE_LIST", "error" to failMsg),
                    context = appContext
                )
                val causeRoute = when (activeState.courtTier) {
                    CourtTier.HIGH_COURT -> ECourtsPortalRoute.HIGH_COURT_MAIN
                    CourtTier.SUPREME_COURT -> ECourtsPortalRoute.SUPREME_COURT_CAUSE_LIST
                    CourtTier.DISTRICT_COURT -> ECourtsPortalRoute.DISTRICT_CAUSE_LIST
                }
                refreshCaptcha(causeRoute, settleDelayMs = 450L)
            }
        }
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
                .onSuccess {
                    showMessage("Added ${entry.caseNumber} to My Cases.")
                    triggerAppScriptsForEvent(
                        event = ScriptTriggerEvent.ON_CASE_SAVED,
                        vars = mapOf(
                            "case_number" to savedCase.caseNumber,
                            "case_title" to savedCase.title,
                            "hearing_date" to (savedCase.nextHearingDate ?: "")
                        ),
                        context = appContext
                    )
                }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to add case.") }
        }
    }

    // --- Full 9-Section Live Case History Navigation & Official PDF Download ---

    fun openCaseHistory(record: DirectoryCaseRecord) {
        val liveArgs = record.liveHistoryArgs
        if (liveArgs == null) {
            _uiState.update { it.copy(activeCaseHistory = IndianCourtDirectory.buildCaseHistory(record)) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCaseHistory = true) }
            liveClient.fetchCaseHistory(
                args = liveArgs,
                state = record.state,
                district = record.district,
                courtComplex = record.courtComplex,
                fallbackCaseNumber = record.caseNumber
            ).onSuccess { fullRecord ->
                val enriched = mergeDirectoryPartyFallback(fullRecord, record)
                cacheFetchedHistory(enriched, extraKey = record.caseNumber)
                lastActiveCaseKey = enriched.cnrNumber.ifBlank { enriched.registrationNumber }
                _uiState.update { it.copy(isLoadingCaseHistory = false, activeCaseHistory = enriched) }
            }.onFailure { err ->
                Log.w(TAG, "Live history fetch failed, showing summary record", err)
                _uiState.update {
                    it.copy(
                        isLoadingCaseHistory = false,
                        activeCaseHistory = IndianCourtDirectory.buildCaseHistory(record)
                    )
                }
                showMessage("Showing summary record (live detail error: ${err.localizedMessage ?: "session expired"}). Refresh CAPTCHA to re-sync.")
            }
        }
    }

    fun openCaseHistory(entry: CauseListEntry) {
        val liveArgs = entry.liveHistoryArgs
        if (liveArgs == null) {
            _uiState.update { it.copy(activeCaseHistory = IndianCourtDirectory.buildCaseHistory(entry)) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCaseHistory = true) }
            liveClient.fetchCaseHistory(
                args = liveArgs,
                state = entry.state,
                district = entry.district,
                courtComplex = entry.courtComplex,
                fallbackCaseNumber = entry.caseNumber
            ).onSuccess { fullRecord ->
                cacheFetchedHistory(fullRecord, extraKey = entry.caseNumber)
                _uiState.update { it.copy(isLoadingCaseHistory = false, activeCaseHistory = fullRecord) }
            }.onFailure { err ->
                Log.w(TAG, "Live cause list history fetch failed", err)
                _uiState.update {
                    it.copy(
                        isLoadingCaseHistory = false,
                        activeCaseHistory = IndianCourtDirectory.buildCaseHistory(entry)
                    )
                }
                showMessage("Loaded cause list details (live history unavailable: ${err.localizedMessage ?: "timeout"}).")
            }
        }
    }

    fun openCaseHistory(savedCase: SavedCase) {
        _uiState.update { it.copy(activeCaseHistory = IndianCourtDirectory.buildCaseHistory(savedCase)) }
    }

    fun closeCaseHistory() {
        _uiState.update { it.copy(activeCaseHistory = null) }
    }

    private fun orderCacheKey(cnrOrCase: String, orderNumber: Int): String =
        "${cnrOrCase.trim().uppercase()}#$orderNumber"

    private suspend fun fetchOrderPdfBytesForView(
        context: Context,
        record: CaseHistoryRecord,
        order: InterimOrderEntry
    ): Result<CachedOrderPdf> = withContext(Dispatchers.IO) {
        val key = orderCacheKey(record.cnrNumber.ifBlank { record.registrationNumber }, order.orderNumber)
        synchronized(orderPdfCache) {
            orderPdfCache[key]?.let { cached ->
                if (cached.bytes.isNotEmpty()) return@withContext Result.success(cached)
            }
        }

        val hasLiveMeta = !order.livePdfUrl.isNullOrBlank() ||
            order.livePdfParams.isNotEmpty() ||
            !order.livePdfOnClick.isNullOrBlank()

        val liveBytes = if (hasLiveMeta) {
            liveClient.downloadOfficialOrderPdf(record.courtTier, order).getOrNull()
                ?.takeIf { it.isNotEmpty() }
        } else {
            null
        }

        runCatching {
            val isOfficial = liveBytes != null
            val bytes = liveBytes ?: CourtOrderPdfExporter.renderFallbackOrderSheetBytes(record, order)
            val rawName = CourtOrderPdfExporter.buildOrderPdfFileName(record, order, isOfficial)
            val (cleanName, shareUri) = CourtOrderPdfExporter.cachePdfBytesForShare(context, rawName, bytes)
            val entry = CachedOrderPdf(
                bytes = bytes,
                isOfficialPdf = isOfficial,
                fileName = cleanName,
                shareUriString = shareUri.toString(),
                downloadedLocation = null
            )
            synchronized(orderPdfCache) {
                orderPdfCache[key] = entry
                while (orderPdfCache.size > 12) {
                    val oldestKey = orderPdfCache.entries.firstOrNull()?.key ?: break
                    orderPdfCache.remove(oldestKey)
                }
            }
            entry
        }
    }

    private fun markOrderDownloadedInChatCards(
        cnrNumber: String,
        orderNumber: Int,
        saved: SavedPdfResult
    ) {
        val targetCnr = cnrNumber.trim().uppercase()
        _uiState.update { st ->
            st.copy(
                chatMessages = st.chatMessages.map { msg ->
                    val card = msg.orderCard
                    if (card != null &&
                        card.orderNumber == orderNumber &&
                        card.cnrNumber.trim().uppercase() == targetCnr
                    ) {
                        msg.copy(
                            orderCard = card.copy(
                                savedPdfFileName = saved.fileName,
                                savedPdfLocation = saved.displayLocation,
                                savedPdfUriString = saved.shareUri.toString()
                            )
                        )
                    } else {
                        msg
                    }
                }
            )
        }
    }

    fun openOrderInAppViewer(
        context: Context,
        record: CaseHistoryRecord,
        order: InterimOrderEntry,
        fromCaseHistory: Boolean = false
    ) {
        val cnr = record.cnrNumber.ifBlank { record.registrationNumber }.trim().uppercase()
        cacheFetchedHistory(record, extraKey = cnr)
        val key = orderCacheKey(cnr, order.orderNumber)
        val cached = synchronized(orderPdfCache) { orderPdfCache[key] }

        orderViewerLoadJob?.cancel()
        if (cached != null && cached.bytes.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    activeOrderViewer = ActiveOrderViewerState(
                        record = record,
                        order = order,
                        cacheKey = key,
                        isLoading = false,
                        pdfBytes = cached.bytes,
                        isOfficialPdf = cached.isOfficialPdf,
                        fileName = cached.fileName,
                        shareUriString = cached.shareUriString,
                        downloadedLocation = cached.downloadedLocation,
                        isDownloading = false,
                        errorMessage = null,
                        openedFromCaseHistory = fromCaseHistory
                    )
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                activeOrderViewer = ActiveOrderViewerState(
                    record = record,
                    order = order,
                    cacheKey = key,
                    isLoading = true,
                    pdfBytes = null,
                    isOfficialPdf = false,
                    fileName = "",
                    shareUriString = null,
                    downloadedLocation = null,
                    isDownloading = false,
                    errorMessage = null,
                    openedFromCaseHistory = fromCaseHistory
                )
            )
        }

        val appContext = context.applicationContext
        orderViewerLoadJob = viewModelScope.launch {
            fetchOrderPdfBytesForView(appContext, record, order)
                .onSuccess { entry ->
                    _uiState.update { st ->
                        val current = st.activeOrderViewer
                        if (current != null && current.cacheKey == key) {
                            st.copy(
                                activeOrderViewer = current.copy(
                                    isLoading = false,
                                    pdfBytes = entry.bytes,
                                    isOfficialPdf = entry.isOfficialPdf,
                                    fileName = entry.fileName,
                                    shareUriString = entry.shareUriString,
                                    downloadedLocation = entry.downloadedLocation,
                                    errorMessage = null
                                )
                            )
                        } else st
                    }
                }
                .onFailure { err ->
                    _uiState.update { st ->
                        val current = st.activeOrderViewer
                        if (current != null && current.cacheKey == key) {
                            st.copy(
                                activeOrderViewer = current.copy(
                                    isLoading = false,
                                    errorMessage = err.localizedMessage ?: "Could not load this court order."
                                )
                            )
                        } else st
                    }
                }
        }
    }

    fun openAiOrderInAppViewer(
        context: Context,
        cnrNumber: String,
        orderNumber: Int
    ) {
        val record = findCachedHistory(cnrNumber)
            ?: _uiState.value.activeCaseHistory?.takeIf {
                it.cnrNumber.equals(cnrNumber, ignoreCase = true) ||
                    it.registrationNumber.equals(cnrNumber, ignoreCase = true)
            }
        if (record == null) {
            showMessage("Case record is no longer in memory. Run the search again to view this order.")
            return
        }
        val order = record.interimOrders.firstOrNull { it.orderNumber == orderNumber }
            ?: record.interimOrders.maxByOrNull { it.orderNumber }
        if (order == null) {
            showMessage("No interim order found for Order #$orderNumber.")
            return
        }
        openOrderInAppViewer(context, record, order, fromCaseHistory = false)
    }

    fun switchOrderInAppViewer(context: Context, order: InterimOrderEntry) {
        val current = _uiState.value.activeOrderViewer ?: return
        openOrderInAppViewer(
            context = context,
            record = current.record,
            order = order,
            fromCaseHistory = current.openedFromCaseHistory
        )
    }

    fun closeOrderInAppViewer() {
        orderViewerLoadJob?.cancel()
        _uiState.update { it.copy(activeOrderViewer = null) }
    }

    fun downloadActiveViewerOrderToDownloads(context: Context) {
        val current = _uiState.value.activeOrderViewer ?: return
        if (current.isDownloading) return
        val appContext = context.applicationContext
        _uiState.update { st ->
            st.copy(activeOrderViewer = st.activeOrderViewer?.copy(isDownloading = true))
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = current.pdfBytes ?: fetchOrderPdfBytesForView(appContext, current.record, current.order)
                        .getOrThrow().bytes
                    val fileName = current.fileName.ifBlank {
                        CourtOrderPdfExporter.buildOrderPdfFileName(current.record, current.order, current.isOfficialPdf)
                    }
                    CourtOrderPdfExporter.savePdfBytesToDownloads(appContext, fileName, bytes)
                }
            }
            result.onSuccess { saved ->
                synchronized(orderPdfCache) {
                    orderPdfCache[current.cacheKey]?.let { existing ->
                        orderPdfCache[current.cacheKey] = existing.copy(
                            fileName = saved.fileName,
                            shareUriString = saved.shareUri.toString(),
                            downloadedLocation = saved.displayLocation
                        )
                    }
                }
                val cnr = current.record.cnrNumber.ifBlank { current.record.registrationNumber }
                markOrderDownloadedInChatCards(cnr, current.order.orderNumber, saved)
                _uiState.update { st ->
                    val active = st.activeOrderViewer
                    if (active != null && active.cacheKey == current.cacheKey) {
                        st.copy(
                            activeOrderViewer = active.copy(
                                isDownloading = false,
                                fileName = saved.fileName,
                                shareUriString = saved.shareUri.toString(),
                                downloadedLocation = saved.displayLocation
                            )
                        )
                    } else st
                }
                showMessage("Saved PDF to ${saved.displayLocation}")
            }.onFailure { err ->
                _uiState.update { st ->
                    val active = st.activeOrderViewer
                    if (active != null && active.cacheKey == current.cacheKey) {
                        st.copy(activeOrderViewer = active.copy(isDownloading = false))
                    } else st
                }
                showMessage(err.localizedMessage ?: "Failed to save court order PDF.")
            }
        }
    }

    fun downloadAiOrderCardToDownloads(
        context: Context,
        cnrNumber: String,
        orderNumber: Int
    ) {
        val record = findCachedHistory(cnrNumber)
            ?: _uiState.value.activeCaseHistory?.takeIf {
                it.cnrNumber.equals(cnrNumber, ignoreCase = true) ||
                    it.registrationNumber.equals(cnrNumber, ignoreCase = true)
            }
        val order = record?.interimOrders?.firstOrNull { it.orderNumber == orderNumber }
            ?: record?.interimOrders?.maxByOrNull { it.orderNumber }
        if (record == null || order == null) {
            showMessage("Order record is not cached. Tap View Order or re-run the search.")
            return
        }
        val appContext = context.applicationContext
        val key = orderCacheKey(cnrNumber, order.orderNumber)
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val cached = fetchOrderPdfBytesForView(appContext, record, order).getOrThrow()
                    val saved = CourtOrderPdfExporter.savePdfBytesToDownloads(appContext, cached.fileName, cached.bytes)
                    synchronized(orderPdfCache) {
                        orderPdfCache[key] = cached.copy(
                            fileName = saved.fileName,
                            shareUriString = saved.shareUri.toString(),
                            downloadedLocation = saved.displayLocation
                        )
                    }
                    saved
                }
            }
            result.onSuccess { saved ->
                markOrderDownloadedInChatCards(cnrNumber, order.orderNumber, saved)
                _uiState.update { st ->
                    val active = st.activeOrderViewer
                    if (active != null && active.cacheKey == key) {
                        st.copy(
                            activeOrderViewer = active.copy(
                                fileName = saved.fileName,
                                shareUriString = saved.shareUri.toString(),
                                downloadedLocation = saved.displayLocation
                            )
                        )
                    } else st
                }
                showMessage("Saved PDF to ${saved.displayLocation}")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Could not save court order PDF.")
            }
        }
    }

    suspend fun downloadOrderPdf(
        context: Context,
        record: CaseHistoryRecord,
        order: InterimOrderEntry
    ): Result<SavedPdfResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cached = fetchOrderPdfBytesForView(context, record, order).getOrThrow()
            val saved = CourtOrderPdfExporter.savePdfBytesToDownloads(context, cached.fileName, cached.bytes)
            val cnr = record.cnrNumber.ifBlank { record.registrationNumber }
            val key = orderCacheKey(cnr, order.orderNumber)
            synchronized(orderPdfCache) {
                orderPdfCache[key] = cached.copy(
                    fileName = saved.fileName,
                    shareUriString = saved.shareUri.toString(),
                    downloadedLocation = saved.displayLocation
                )
            }
            saved
        }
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
                    ).onSuccess {
                        showMessage("Updated notes for ${record.registrationNumber}.")
                        triggerAppScriptsForEvent(
                            event = ScriptTriggerEvent.ON_CASE_UPDATED,
                            vars = mapOf(
                                "case_number" to existing.caseNumber,
                                "case_title" to existing.title,
                                "hearing_date" to (existing.nextHearingDate ?: "")
                            ),
                            context = appContext
                        )
                    }.onFailure { showMessage(it.localizedMessage ?: "Could not update case notes.") }
                } else {
                    showMessage("${record.registrationNumber} is already saved in My Cases.")
                }
            } else {
                val newSaved = record.toSavedCase(currentUserId, notes)
                repository.addCase(currentUserId, newSaved)
                    .onSuccess {
                        showMessage("Added ${record.registrationNumber} to My Cases.")
                        triggerAppScriptsForEvent(
                            event = ScriptTriggerEvent.ON_CASE_SAVED,
                            vars = mapOf(
                                "case_number" to newSaved.caseNumber,
                                "case_title" to newSaved.title,
                                "hearing_date" to (newSaved.nextHearingDate ?: "")
                            ),
                            context = appContext
                        )
                    }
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
        val actsBrief = record.acts.joinToString(", ") { "${it.actName} (${it.sections})" }.ifBlank { "None listed" }
        val firBrief = record.firDetails?.let { "FIR ${it.firNumber}/${it.year} at PS ${it.policeStation}" } ?: "Non-FIR"
        _uiState.update {
            it.copy(activeCaseHistory = null, activeTab = AppTab.AI)
        }
        sendAiPrompt(
            "Analyze case ${record.registrationNumber} (${record.title}, CNR ${record.cnrNumber}) in ${record.courtEstablishment}. " +
                "Stage: ${record.caseStage}, Next Hearing: ${record.nextHearingDate}, Acts: $actsBrief, $firBrief. " +
                "Give me a crisp hearing preparation checklist and next procedural steps."
        )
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
            it.copy(selectedCalendarDate = date, displayedMonth = YearMonth.from(date))
        }
    }

    fun shiftCalendarMonth(deltaMonths: Long) {
        _uiState.update { it.copy(displayedMonth = it.displayedMonth.plusMonths(deltaMonths)) }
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
                    triggerAppScriptsForEvent(
                        event = ScriptTriggerEvent.ON_CASE_SAVED,
                        vars = mapOf(
                            "case_number" to savedCase.caseNumber,
                            "case_title" to savedCase.title,
                            "hearing_date" to (savedCase.nextHearingDate ?: "")
                        ),
                        context = appContext
                    )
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
                triggerAppScriptsForEvent(
                    event = ScriptTriggerEvent.ON_CASE_UPDATED,
                    vars = mapOf(
                        "case_number" to existingCase.caseNumber,
                        "case_title" to existingCase.title,
                        "hearing_date" to (nextHearingDate ?: existingCase.nextHearingDate ?: "")
                    ),
                    context = appContext
                )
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
                activeWorkspaceMode = AppWorkspaceMode.ECOURTS,
                activeDrawerDestination = destination,
                activeSettingsSection = if (destination == DrawerDestination.SETTINGS) it.activeSettingsSection else null,
                activeCaseHistory = null,
                activeLivePortal = null
            )
        }
        triggerAppScriptsForEvent(
            event = ScriptTriggerEvent.ON_SCREEN_CHANGED,
            vars = mapOf("screen" to destination.title),
            context = appContext
        )
    }

    fun closeDrawerDestination() {
        _uiState.update { it.copy(activeDrawerDestination = null, activeSettingsSection = null) }
        triggerAppScriptsForEvent(
            event = ScriptTriggerEvent.ON_SCREEN_CHANGED,
            vars = mapOf("screen" to _uiState.value.activeTab.name),
            context = appContext
        )
    }

    fun updateLocatorSearchQuery(query: String) {
        _uiState.update { it.copy(locatorSearchQuery = query) }
    }

    fun saveUserPreferences(prefs: UserPreferences) {
        viewModelScope.launch {
            repository.savePreferences(currentUserId, prefs)
                .onSuccess {
                    startLiveBootstrap(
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
        sendAiPrompt("Summarize the currently loaded $typeLabel live cause list (${st.causeListResults.size} cases) for ${st.selectedComplex} / ${st.selectedCourtHall} on ${st.causeListDateIso} and highlight any matches with my saved cases.")
    }

    // --- Unified All-10-Mode AI Case & Order Copilot Actions ---

    private fun cacheFetchedHistory(record: CaseHistoryRecord, extraKey: String? = null) {
        val cnrKey = record.cnrNumber.trim().uppercase()
        if (cnrKey.isNotBlank()) aiFetchedHistoriesByCnr[cnrKey] = record
        val regKey = record.registrationNumber.trim().uppercase()
        if (regKey.isNotBlank()) aiFetchedHistoriesByCnr[regKey] = record
        val extra = extraKey?.trim()?.uppercase().orEmpty()
        if (extra.isNotBlank()) aiFetchedHistoriesByCnr[extra] = record
    }

    private fun findCachedHistory(cnrOrCaseNo: String): CaseHistoryRecord? {
        val key = cnrOrCaseNo.trim().uppercase()
        if (key.isBlank()) return null
        return aiFetchedHistoriesByCnr[key]
    }

    private fun routeForAiLookup(pending: AiPendingCaseLookup): ECourtsPortalRoute = when {
        pending.courtTier == CourtTier.HIGH_COURT -> ECourtsPortalRoute.HIGH_COURT_MAIN
        pending.courtTier == CourtTier.SUPREME_COURT -> ECourtsPortalRoute.SUPREME_COURT_MAIN
        pending.mode == CaseSearchMode.CNR_NUMBER -> ECourtsPortalRoute.DISTRICT_CNR_HOME
        else -> ECourtsPortalRoute.DISTRICT_CASE_STATUS
    }

    fun updateAiCaptchaInput(input: String) {
        _uiState.update { st ->
            st.copy(
                aiCaptchaInput = input,
                pendingAiLookup = st.pendingAiLookup?.copy(errorMessage = null)
            )
        }
    }

    fun updateAiLookupQuery(value: String) {
        _uiState.update { st ->
            st.copy(pendingAiLookup = st.pendingAiLookup?.copy(query = value, errorMessage = null))
        }
    }

    fun updateAiLookupYear(value: String) {
        _uiState.update { st ->
            st.copy(pendingAiLookup = st.pendingAiLookup?.copy(year = value, errorMessage = null))
        }
    }

    fun updateAiLookupUnderSection(value: String) {
        _uiState.update { st ->
            st.copy(pendingAiLookup = st.pendingAiLookup?.copy(underSection = value, errorMessage = null))
        }
    }

    fun updateAiLookupCaveatee(value: String) {
        _uiState.update { st ->
            st.copy(pendingAiLookup = st.pendingAiLookup?.copy(caveateeText = value, errorMessage = null))
        }
    }

    fun updateAiLookupStatusFilter(filter: CaseStatusFilter) {
        _uiState.update { st ->
            st.copy(pendingAiLookup = st.pendingAiLookup?.copy(statusFilter = filter, errorMessage = null))
        }
    }

    fun updateAiLookupCaseType(label: String) {
        val code = _uiState.value.liveCaseTypes
            .firstOrNull { it.label.equals(label, ignoreCase = true) }?.code.orEmpty()
        _uiState.update { st ->
            st.copy(
                selectedCaseType = label,
                selectedCaseTypeCode = code,
                pendingAiLookup = st.pendingAiLookup?.copy(
                    caseType = label,
                    caseTypeCode = code,
                    errorMessage = null
                )
            )
        }
    }

    fun updateAiLookupPoliceStation(label: String) {
        val code = _uiState.value.livePoliceStations
            .firstOrNull { it.label.equals(label, ignoreCase = true) }?.code.orEmpty()
        _uiState.update { st ->
            st.copy(
                selectedPoliceStation = label,
                selectedPoliceStationCode = code,
                pendingAiLookup = st.pendingAiLookup?.copy(
                    policeStation = label,
                    policeStationCode = code,
                    errorMessage = null
                )
            )
        }
    }

    fun updateAiLookupAct(label: String) {
        val code = _uiState.value.liveActs
            .firstOrNull { it.label.equals(label, ignoreCase = true) }?.code.orEmpty()
        _uiState.update { st ->
            st.copy(
                selectedActName = label,
                selectedActCode = code,
                pendingAiLookup = st.pendingAiLookup?.copy(
                    actName = label,
                    actCode = code,
                    errorMessage = null
                )
            )
        }
    }

    fun editAiLookupCourt() {
        val pending = _uiState.value.pendingAiLookup ?: return
        if (pending.mode == CaseSearchMode.CNR_NUMBER || pending.isSubmitting) return
        cascadeJob?.cancel()
        modePrepJob?.cancel()
        captchaJob?.cancel()
        aiLookupSyncJob?.cancel()
        _uiState.update { st ->
            st.copy(
                captchaBitmap = null,
                isLoadingCaptcha = false,
                aiCaptchaInput = "",
                pendingAiLookup = pending.copy(
                    step = AiLookupStep.AWAITING_COURT_CONFIRMATION,
                    syncState = AiSessionSyncState.IDLE,
                    syncStatusLabel = "",
                    errorMessage = null
                )
            )
        }
    }

    fun confirmAiLookupCourt() {
        val st = _uiState.value
        val pending = st.pendingAiLookup ?: return
        if (st.selectedStateCode.isBlank() || st.selectedDistrictCode.isBlank() ||
            (st.courtTier == CourtTier.DISTRICT_COURT && st.selectedComplexCode.isBlank())
        ) {
            _uiState.update {
                it.copy(
                    pendingAiLookup = pending.copy(
                        errorMessage = "Please select State, District, and Court Complex above before continuing."
                    )
                )
            }
            return
        }
        cascadeJob?.cancel()
        modePrepJob?.cancel()
        captchaJob?.cancel()
        aiLookupSyncJob?.cancel()
        aiLookupSyncJob = viewModelScope.launch {
            syncModeDropdownsAndCaptchaForAiLookup(pending)
        }
    }

    fun retryAiLookupDropdownSync() {
        val pending = _uiState.value.pendingAiLookup ?: return
        loadedCaseTypesComplexKey = ""
        loadedPoliceStationsComplexKey = ""
        cascadeJob?.cancel()
        modePrepJob?.cancel()
        captchaJob?.cancel()
        aiLookupSyncJob?.cancel()
        aiLookupSyncJob = viewModelScope.launch {
            syncModeDropdownsAndCaptchaForAiLookup(pending, forceSessionReset = true)
        }
    }

    private fun buildAiSyncedBadgeLabel(tier: CourtTier): String {
        val diag = _uiState.value.sessionDiagnostics
        return when (tier) {
            CourtTier.SUPREME_COURT -> "Supreme Court • sci.gov.in Ready"
            CourtTier.HIGH_COURT -> "Session Synced • Cookie Ready"
            CourtTier.DISTRICT_COURT -> {
                val prefix = diag.tokenPrefix.takeIf { it.isNotBlank() && it != "None" }
                if (prefix != null) "Session Synced • Token Ready ($prefix)" else "Session Synced • Token Ready"
            }
        }
    }

    private suspend fun syncModeDropdownsAndCaptchaForAiLookup(
        pending: AiPendingCaseLookup,
        forceSessionReset: Boolean = false,
        postSyncNotice: String? = null
    ) {
        val targetRoute = routeForAiLookup(pending)
        captchaJob?.cancel()
        _uiState.update {
            it.copy(
                captchaBitmap = null,
                isLoadingCaptcha = true,
                aiCaptchaInput = "",
                pendingAiLookup = (it.pendingAiLookup ?: pending).copy(
                    step = if (forceSessionReset) AiLookupStep.AWAITING_CAPTCHA else AiLookupStep.SYNCING_DROPDOWNS,
                    syncState = if (forceSessionReset) AiSessionSyncState.RECOVERING_SESSION else AiSessionSyncState.SYNCING_SESSION,
                    syncStatusLabel = if (forceSessionReset) {
                        "Re-syncing court session & token…"
                    } else {
                        "Syncing court session & live token…"
                    },
                    isSubmitting = false,
                    errorMessage = null
                )
            )
        }

        try {
            withTimeout(38_000L) {
                val latest = _uiState.value
                val targetTier = pending.courtTier
                val stateCode = if (pending.mode == CaseSearchMode.CNR_NUMBER) "" else latest.selectedStateCode
                val distCode = if (pending.mode == CaseSearchMode.CNR_NUMBER) "" else latest.selectedDistrictCode
                val complexCode = if (pending.mode == CaseSearchMode.CNR_NUMBER) "" else latest.selectedComplexCode

                if (pending.mode != CaseSearchMode.CNR_NUMBER &&
                    (stateCode.isBlank() || distCode.isBlank() ||
                        (targetTier == CourtTier.DISTRICT_COURT && complexCode.isBlank()))
                ) {
                    if (latest.liveStates.isEmpty()) {
                        val states = liveClient.fetchStates(targetTier, forceRefresh = false).getOrDefault(emptyList())
                        _uiState.update { it.copy(liveStates = states, isLoadingStates = false) }
                    }
                    _uiState.update { st ->
                        st.copy(
                            isLoadingCaptcha = false,
                            pendingAiLookup = (st.pendingAiLookup ?: pending).copy(
                                step = AiLookupStep.AWAITING_COURT_CONFIRMATION,
                                syncState = AiSessionSyncState.IDLE,
                                syncStatusLabel = "",
                                isSubmitting = false,
                                errorMessage = "Select your State, District, and Court Complex below, then tap Confirm Court & Load CAPTCHA."
                            )
                        )
                    }
                    return@withTimeout
                }

                // 1. Align (or reset on recovery) the exact target route, bind State -> District -> Complex (`set_data`),
                //    and activate the target search mode tab pane BEFORE fetching the CAPTCHA
                liveClient.prepareAiLookupSession(
                    tier = targetTier,
                    route = targetRoute,
                    stateCode = stateCode,
                    distCode = distCode,
                    complexRawCode = complexCode,
                    forceReset = forceSessionReset,
                    mode = pending.mode
                )

                // 2. Load mode-specific dropdowns if needed (never skipping court-session bind above)
                if (pending.mode != CaseSearchMode.CNR_NUMBER &&
                    stateCode.isNotBlank() &&
                    distCode.isNotBlank() &&
                    complexCode.isNotBlank()
                ) {
                    if (pending.mode == CaseSearchMode.ACT && pending.actName.isNotBlank()) {
                        _uiState.update { it.copy(isLoadingComplexMetadata = true) }
                        val acts = liveClient.fetchActs(
                            tier = targetTier,
                            stateCode = stateCode,
                            distCode = distCode,
                            complexRawCode = complexCode,
                            searchText = pending.actName.trim()
                        ).getOrDefault(emptyList())
                        _uiState.update {
                            it.copy(
                                liveActs = acts.ifEmpty { it.liveActs },
                                isLoadingComplexMetadata = false
                            )
                        }
                    }
                    loadCaseStatusModeDropdownsOnDemand(
                        tier = targetTier,
                        stateCode = stateCode,
                        distCode = distCode,
                        complexCode = complexCode,
                        mode = pending.mode
                    )
                }

                // Ensure any page-load or dropdown XHR has finished rotating app_token and loading initial <img> tags for ALL modes (including CNR)
                liveClient.waitForAiSessionIdle(targetTier, targetRoute)

                val afterSync = _uiState.value
                val matchedCaseType = if (pending.mode == CaseSearchMode.CASE_NUMBER || pending.mode == CaseSearchMode.CASE_TYPE) {
                    pickBestOption(afterSync.liveCaseTypes, pending.caseType)
                        ?: afterSync.liveCaseTypes.firstOrNull { it.code == pending.caseTypeCode && it.code.isNotBlank() }
                } else null

                val matchedPoliceStation = if (pending.mode == CaseSearchMode.FIR_NUMBER || pending.mode == CaseSearchMode.PRE_TRIAL_APPLICATION) {
                    pickBestOption(afterSync.livePoliceStations, pending.policeStation)
                        ?: afterSync.livePoliceStations.firstOrNull { it.code == pending.policeStationCode && it.code.isNotBlank() }
                } else null

                val matchedAct = if (pending.mode == CaseSearchMode.ACT) {
                    pickBestOption(afterSync.liveActs, pending.actName)
                        ?: afterSync.liveActs.firstOrNull()
                } else null

                // 3. Synchronously fetch a brand-new official CAPTCHA bound to this settled session & token
                val captchaResult = liveClient.fetchCaptchaBitmap(targetTier, preferredRoute = targetRoute, searchMode = pending.mode)
                val bmp = captchaResult.getOrNull()
                val captchaErr = captchaResult.exceptionOrNull()?.localizedMessage

                _uiState.update { st ->
                    val current = st.pendingAiLookup ?: return@update st.copy(
                        captchaBitmap = bmp ?: st.captchaBitmap,
                        isLoadingCaptcha = false
                    )
                    st.copy(
                        captchaBitmap = bmp,
                        isLoadingCaptcha = false,
                        selectedCaseType = matchedCaseType?.label ?: st.selectedCaseType,
                        selectedCaseTypeCode = matchedCaseType?.code ?: st.selectedCaseTypeCode,
                        selectedPoliceStation = matchedPoliceStation?.label ?: st.selectedPoliceStation,
                        selectedPoliceStationCode = matchedPoliceStation?.code ?: st.selectedPoliceStationCode,
                        selectedActName = matchedAct?.label ?: st.selectedActName,
                        selectedActCode = matchedAct?.code ?: st.selectedActCode,
                        pendingAiLookup = current.copy(
                            step = AiLookupStep.AWAITING_CAPTCHA,
                            syncState = if (bmp != null) AiSessionSyncState.READY else AiSessionSyncState.IDLE,
                            syncStatusLabel = if (bmp != null) {
                                buildAiSyncedBadgeLabel(targetTier)
                            } else {
                                "CAPTCHA unavailable — tap Refresh"
                            },
                            caseType = matchedCaseType?.label ?: current.caseType,
                            caseTypeCode = matchedCaseType?.code ?: current.caseTypeCode,
                            policeStation = matchedPoliceStation?.label ?: current.policeStation,
                            policeStationCode = matchedPoliceStation?.code ?: current.policeStationCode,
                            actName = matchedAct?.label ?: current.actName,
                            actCode = matchedAct?.code ?: current.actCode,
                            isSubmitting = false,
                            errorMessage = postSyncNotice ?: captchaErr?.let { "Could not load live CAPTCHA: $it" }
                        )
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "AI lookup dropdown/CAPTCHA sync failed or timed out", e)
            _uiState.update { st ->
                val current = st.pendingAiLookup ?: return@update st.copy(isLoadingCaptcha = false, isLoadingComplexMetadata = false)
                st.copy(
                    isLoadingCaptcha = false,
                    isLoadingComplexMetadata = false,
                    pendingAiLookup = current.copy(
                        step = AiLookupStep.AWAITING_CAPTCHA,
                        syncState = AiSessionSyncState.IDLE,
                        syncStatusLabel = "Sync timed out — tap Refresh",
                        isSubmitting = false,
                        errorMessage = "eCourts portal took too long to respond (${e.localizedMessage ?: "timeout"}). Tap the Refresh button above to reload CAPTCHA."
                    )
                )
            }
        }
    }

    fun refreshAiLookupCaptcha() {
        val st = _uiState.value
        val pending = st.pendingAiLookup ?: return
        val targetTier = pending.courtTier
        val route = routeForAiLookup(pending)
        captchaJob?.cancel()
        aiLookupSyncJob?.cancel()
        aiLookupSyncJob = viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    aiCaptchaInput = "",
                    isLoadingCaptcha = true,
                    pendingAiLookup = current.pendingAiLookup?.copy(
                        syncState = AiSessionSyncState.SYNCING_SESSION,
                        syncStatusLabel = "Refreshing bound CAPTCHA…",
                        errorMessage = null
                    )
                )
            }
            liveClient.waitForAiSessionIdle(targetTier, route)
            val result = liveClient.fetchCaptchaBitmap(targetTier, preferredRoute = route, searchMode = pending.mode)
            val bmp = result.getOrNull()
            val errMsg = result.exceptionOrNull()?.localizedMessage
            _uiState.update { current ->
                current.copy(
                    captchaBitmap = bmp ?: current.captchaBitmap,
                    isLoadingCaptcha = false,
                    pendingAiLookup = current.pendingAiLookup?.copy(
                        syncState = if (bmp != null) AiSessionSyncState.READY else AiSessionSyncState.IDLE,
                        syncStatusLabel = if (bmp != null) {
                            buildAiSyncedBadgeLabel(targetTier)
                        } else {
                            "CAPTCHA refresh failed — tap Refresh"
                        },
                        errorMessage = errMsg?.let { "Could not refresh CAPTCHA: $it" }
                    )
                )
            }
        }
    }

    fun cancelAiLookup() {
        aiLookupSyncJob?.cancel()
        _uiState.update { it.copy(pendingAiLookup = null, aiCaptchaInput = "") }
    }

    fun openAiFetchedCaseHistory(cnrOrCaseNo: String) {
        val cached = findCachedHistory(cnrOrCaseNo)
        if (cached != null) {
            _uiState.update { it.copy(activeCaseHistory = cached) }
        } else {
            showMessage("Case history for $cnrOrCaseNo is not cached yet. Run a live lookup first.")
        }
    }

    fun openCaseDetailsFromAiResult(record: DirectoryCaseRecord) {
        val cached = findCachedHistory(record.cnrNumber) ?: findCachedHistory(record.caseNumber)
        if (cached != null) {
            _uiState.update { it.copy(activeCaseHistory = cached) }
            return
        }
        openCaseHistory(record)
    }

    private suspend fun fetchFullCaseHistoryForAi(record: DirectoryCaseRecord): Result<CaseHistoryRecord> {
        val cached = findCachedHistory(record.cnrNumber) ?: findCachedHistory(record.caseNumber)
        if (cached != null && (cached.history.isNotEmpty() || cached.interimOrders.isNotEmpty() || cached.filingNumber.isNotBlank() || cached.acts.isNotEmpty())) {
            return Result.success(cached)
        }
        val args = record.liveHistoryArgs
            ?: return Result.success(IndianCourtDirectory.buildCaseHistory(record))

        val firstAttempt = liveClient.fetchCaseHistory(
            args = args,
            state = record.state,
            district = record.district,
            courtComplex = record.courtComplex,
            fallbackCaseNumber = record.caseNumber
        )
        if (firstAttempt.isSuccess) {
            val fetched = mergeDirectoryPartyFallback(firstAttempt.getOrThrow(), record)
            cacheFetchedHistory(fetched, extraKey = record.caseNumber)
            lastActiveCaseKey = fetched.cnrNumber.ifBlank { fetched.registrationNumber }
            return Result.success(fetched)
        }

        // Brief pause and one automatic retry in case the live portal XHR was still settling
        kotlinx.coroutines.delay(350L)
        val secondAttempt = liveClient.fetchCaseHistory(
            args = args,
            state = record.state,
            district = record.district,
            courtComplex = record.courtComplex,
            fallbackCaseNumber = record.caseNumber
        )
        return secondAttempt.map { fetched ->
            val enriched = mergeDirectoryPartyFallback(fetched, record)
            cacheFetchedHistory(enriched, extraKey = record.caseNumber)
            lastActiveCaseKey = enriched.cnrNumber.ifBlank { enriched.registrationNumber }
            enriched
        }
    }

    private fun mergeDirectoryPartyFallback(
        fetched: CaseHistoryRecord,
        source: DirectoryCaseRecord
    ): CaseHistoryRecord {
        val sourceHasRealPet = source.petitioner.isNotBlank() &&
            !source.petitioner.equals("Petitioner", ignoreCase = true)
        val sourceHasRealResp = source.respondent.isNotBlank() &&
            !source.respondent.equals("Respondent", ignoreCase = true)
        val splitFromTitle = if (!sourceHasRealPet && !sourceHasRealResp &&
            source.title.isNotBlank() &&
            !source.title.equals("Petitioner Vs Respondent", ignoreCase = true)
        ) {
            val parts = source.title.replace("\n", " ").split(Regex("\\s+(?:vs\\.?|versus|v\\.)\\s+", RegexOption.IGNORE_CASE), limit = 2)
            parts.getOrNull(0)?.trim().orEmpty() to parts.getOrNull(1)?.trim().orEmpty()
        } else {
            "" to ""
        }
        val fallbackPet = source.petitioner.takeIf { sourceHasRealPet } ?: splitFromTitle.first
        val fallbackResp = source.respondent.takeIf { sourceHasRealResp } ?: splitFromTitle.second

        val fetchedPetGeneric = fetched.petitioners.isEmpty() ||
            fetched.petitioners.first().first.equals("Petitioner", ignoreCase = true)
        val fetchedRespGeneric = fetched.respondents.isEmpty() ||
            fetched.respondents.first().first.equals("Respondent", ignoreCase = true)

        val pets = if (fetchedPetGeneric && fallbackPet.isNotBlank()) {
            listOf(fallbackPet to source.advocate)
        } else {
            fetched.petitioners
        }
        val resps = if (fetchedRespGeneric && fallbackResp.isNotBlank()) {
            listOf(fallbackResp to "")
        } else {
            fetched.respondents
        }
        return fetched.copy(
            petitioners = pets,
            respondents = resps
        )
    }

    fun fetchAndExplainOrderFromAiResult(context: Context, record: DirectoryCaseRecord) {
        if (_uiState.value.isAiBusy) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            _uiState.update { it.copy(isAiBusy = true) }
            try {
                val historyResult = fetchFullCaseHistoryForAi(record)
                historyResult.onSuccess { fullHistory ->
                    presentFetchedCaseAndOrderInChat(
                        context = appContext,
                        fullHistory = fullHistory,
                        wantsOrderExplanation = true,
                        requestedOrderHint = null
                    )
                }.onFailure { err ->
                    Log.w(TAG, "Full live case history fetch failed for ${record.caseNumber}", err)
                    _uiState.update { current ->
                        current.copy(
                            isAiBusy = false,
                            chatMessages = current.chatMessages + AiChatMessage(
                                id = UUID.randomUUID().toString(),
                                isUser = false,
                                text = "Could not load full live Case History & court orders from eCourts for ${record.caseNumber} (${err.localizedMessage ?: "server busy"}). Please tap Case Details or Order & Explain on the card above to try again.",
                                isError = true
                            )
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error explaining order from AI result", e)
                _uiState.update { current ->
                    current.copy(
                        isAiBusy = false,
                        chatMessages = current.chatMessages + AiChatMessage(
                            id = UUID.randomUUID().toString(),
                            isUser = false,
                            text = "Could not load order details for ${record.caseNumber}: ${e.localizedMessage ?: e.javaClass.simpleName}. Please try again.",
                            isError = true
                        )
                    )
                }
            } finally {
                _uiState.update { it.copy(isAiBusy = false) }
                persistCurrentChatSession()
            }
        }
    }

    fun explainOrderFromCaseHistory(
        context: Context,
        record: CaseHistoryRecord,
        order: InterimOrderEntry
    ) {
        cacheFetchedHistory(record)
        _uiState.update {
            it.copy(
                activeCaseHistory = null,
                activeTab = AppTab.AI
            )
        }
        viewModelScope.launch {
            downloadAndExplainOrderInChat(
                context = context.applicationContext,
                record = record,
                order = order
            )
        }
    }

    fun explainOlderOrderInChat(
        context: Context,
        cnrNumber: String,
        orderNumber: Int
    ) {
        if (_uiState.value.isAiBusy) return
        val record = findCachedHistory(cnrNumber)
            ?: _uiState.value.activeCaseHistory?.takeIf { it.cnrNumber.equals(cnrNumber, ignoreCase = true) }
        if (record == null) {
            showMessage("Please fetch $cnrNumber again to load its orders.")
            return
        }
        val targetOrder = record.interimOrders.firstOrNull { it.orderNumber == orderNumber }
        if (targetOrder == null) {
            showMessage("Order #$orderNumber was not found in this case's order list.")
            return
        }
        viewModelScope.launch {
            downloadAndExplainOrderInChat(
                context = context.applicationContext,
                record = record,
                order = targetOrder
            )
        }
    }

    fun submitAiLookupCaptcha(context: Context) {
        val st = _uiState.value
        val pending = st.pendingAiLookup ?: return
        if (pending.isSubmitting || st.isAiBusy) return

        val captcha = st.aiCaptchaInput.trim()
        val q = pending.query.trim()
        val y = pending.year.trim()
        val mode = pending.mode
        val resolvedCaseTypeCode = pending.caseTypeCode.ifBlank { st.selectedCaseTypeCode }
        val resolvedCaseTypeLabel = pending.caseType.ifBlank { st.selectedCaseType }
        val resolvedPoliceStationCode = pending.policeStationCode.ifBlank { st.selectedPoliceStationCode }
        val resolvedPoliceStationLabel = pending.policeStation.ifBlank { st.selectedPoliceStation }
        val resolvedActCode = pending.actCode.ifBlank { st.selectedActCode }
        val resolvedActLabel = pending.actName.ifBlank { st.selectedActName }

        val isScInstantDirect = pending.courtTier == CourtTier.SUPREME_COURT && (
            mode == CaseSearchMode.FILING_NUMBER ||
                (mode == CaseSearchMode.CNR_NUMBER && q.uppercase().startsWith("SCIN"))
            )
        val validationError = when {
            mode != CaseSearchMode.CNR_NUMBER && st.selectedStateCode.isBlank() ->
                "Please select a State first."
            mode != CaseSearchMode.CNR_NUMBER && st.selectedDistrictCode.isBlank() ->
                "Please select a District / Bench first."
            mode != CaseSearchMode.CNR_NUMBER && st.selectedComplexCode.isBlank() ->
                "Please select a Court Complex first."
            captcha.isBlank() && !isScInstantDirect ->
                "Please enter the live eCourts CAPTCHA characters shown above."
            else -> when (mode) {
                CaseSearchMode.CASE_NUMBER -> when {
                    resolvedCaseTypeCode.isBlank() -> "Please pick a Case Type from the dropdown above."
                    q.isBlank() -> "Please enter the Case Number."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.PARTY_NAME -> when {
                    q.isBlank() -> "Please enter Petitioner or Respondent name."
                    y.isNotBlank() && y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.FILING_NUMBER -> when {
                    q.isBlank() -> "Please enter the Filing Number."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.FIR_NUMBER -> when {
                    resolvedPoliceStationCode.isBlank() -> "Please pick a Police Station from the dropdown above."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.ADVOCATE -> when {
                    pending.advocateSearchBy != AdvocateSearchBy.DATE_CASE_LIST && q.isBlank() ->
                        "Please enter ${pending.advocateSearchBy.inputLabel}."
                    else -> null
                }
                CaseSearchMode.ACT -> when {
                    resolvedActCode.isBlank() -> "Please pick an Act Type from the dropdown above."
                    else -> null
                }
                CaseSearchMode.CASE_TYPE -> when {
                    resolvedCaseTypeCode.isBlank() -> "Please pick a Case Type from the dropdown above."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.CAVEAT -> when {
                    q.isBlank() -> "Please enter Caveator name or Caveat number."
                    else -> null
                }
                CaseSearchMode.PRE_TRIAL_APPLICATION -> when {
                    resolvedPoliceStationCode.isBlank() -> "Please pick a Police Station from the dropdown above."
                    else -> null
                }
                CaseSearchMode.CNR_NUMBER -> when {
                    q.length < 10 -> "Please enter a valid 16-character CNR Number."
                    else -> null
                }
            }
        }

        if (validationError != null) {
            _uiState.update {
                it.copy(pendingAiLookup = pending.copy(errorMessage = validationError))
            }
            return
        }

        val appContext = context.applicationContext
        val targetRoute = routeForAiLookup(pending)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAiBusy = true,
                    pendingAiLookup = pending.copy(
                        caseType = resolvedCaseTypeLabel,
                        caseTypeCode = resolvedCaseTypeCode,
                        policeStation = resolvedPoliceStationLabel,
                        policeStationCode = resolvedPoliceStationCode,
                        actName = resolvedActLabel,
                        actCode = resolvedActCode,
                        isSubmitting = true,
                        errorMessage = null
                    )
                )
            }
            try {
                val params = CaseStatusSearchParams(
                    mode = mode,
                    courtTier = pending.courtTier,
                    state = if (mode == CaseSearchMode.CNR_NUMBER) "" else st.selectedState,
                    district = if (mode == CaseSearchMode.CNR_NUMBER) "" else st.selectedDistrict,
                    courtComplex = if (mode == CaseSearchMode.CNR_NUMBER) "" else st.selectedComplex,
                    query = q,
                    year = y,
                    caseType = resolvedCaseTypeLabel,
                    statusFilter = pending.statusFilter,
                    policeStation = resolvedPoliceStationLabel,
                    firType = pending.firType,
                    preTrialType = pending.preTrialType,
                    advocateSearchBy = pending.advocateSearchBy,
                    advocateDateIso = pending.advocateDateDisplay,
                    actName = resolvedActLabel,
                    underSection = pending.underSection,
                    caveatSearchType = pending.caveatSearchType,
                    caveatee = pending.caveateeText
                )
                liveClient.submitCaseStatus(
                    params = params,
                    stateCode = if (mode == CaseSearchMode.CNR_NUMBER) "" else st.selectedStateCode,
                    distCode = if (mode == CaseSearchMode.CNR_NUMBER) "" else st.selectedDistrictCode,
                    complexRawCode = if (mode == CaseSearchMode.CNR_NUMBER) "" else st.selectedComplexCode,
                    caseTypeCode = resolvedCaseTypeCode,
                    policeStationCode = resolvedPoliceStationCode,
                    actCode = resolvedActCode,
                    captchaCode = captcha,
                    useNativeCaseStatusForAi = true
                ).onSuccess { outcome ->
                    _uiState.update {
                        it.copy(
                            pendingAiLookup = null,
                            aiCaptchaInput = "",
                            caseStatusResults = outcome.records.ifEmpty { it.caseStatusResults },
                            lastSyncedTime = currentClockLabel()
                        )
                    }

                    // 1) Direct Case History returned (e.g., CNR search) OR single matching record
                    if (outcome.directHistory != null || outcome.records.size == 1) {
                        val historyResult: Result<CaseHistoryRecord> = if (outcome.directHistory != null) {
                            Result.success(outcome.directHistory)
                        } else {
                            fetchFullCaseHistoryForAi(outcome.records.first())
                        }
                        historyResult.onSuccess { fullHistory ->
                            cacheFetchedHistory(fullHistory, extraKey = if (mode == CaseSearchMode.CNR_NUMBER) q else null)
                            presentFetchedCaseAndOrderInChat(
                                context = appContext,
                                fullHistory = fullHistory,
                                wantsOrderExplanation = pending.wantsOrderExplanation,
                                requestedOrderHint = pending.requestedOrderHint
                            )
                        }.onFailure { err ->
                            val single = outcome.records.first()
                            val courtLabel = listOf(st.selectedComplex, st.selectedDistrict, st.selectedState)
                                .filter { it.isNotBlank() }
                                .joinToString(", ")
                            val summaryLine = buildAiLookupParamSummary(pending)
                            val fallbackCard = AiCaseSearchResultsCard(
                                modeTitle = mode.title,
                                summaryText = summaryLine,
                                courtLabel = courtLabel.ifBlank { pending.courtTier.label },
                                records = outcome.records
                            )
                            _uiState.update { current ->
                                current.copy(
                                    isAiBusy = false,
                                    chatMessages = current.chatMessages + AiChatMessage(
                                        id = UUID.randomUUID().toString(),
                                        isUser = false,
                                        text = "Found ${single.caseNumber} (${single.title}), but eCourts did not return its full Case History & Orders on the first attempt (${err.localizedMessage ?: "server busy"}). Tap Case Details or Order & Explain below to load its full history and orders.",
                                        searchResultsCard = fallbackCard
                                    )
                                )
                            }
                        }
                        return@onSuccess
                    }

                    // 2) Multiple matching cases -> clickable case cards right inside AI chat!
                    // Keep the live eCourts session untouched (do NOT call refreshCaptcha here) so
                    // tapping any case card executes viewHistory(...) cleanly without extra CAPTCHA.
                    if (outcome.records.size > 1) {
                        val courtLabel = listOf(st.selectedComplex, st.selectedDistrict, st.selectedState)
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                        val summaryLine = buildAiLookupParamSummary(pending)
                        val resultsCard = AiCaseSearchResultsCard(
                            modeTitle = mode.title,
                            summaryText = summaryLine,
                            courtLabel = courtLabel.ifBlank { pending.courtTier.label },
                            records = outcome.records
                        )
                        _uiState.update { current ->
                            current.copy(
                                isAiBusy = false,
                                chatMessages = current.chatMessages + AiChatMessage(
                                    id = UUID.randomUUID().toString(),
                                    isUser = false,
                                    text = "Found ${outcome.records.size} live case(s) for ${mode.title} ($summaryLine). Tap any case below to view its full live Case Summary & 11-section Details, or download & explain its court orders — no extra CAPTCHA needed!",
                                    actions = listOf(
                                        ExecutedAction(
                                            toolName = "lookupCaseAndOrderInChat",
                                            label = "Found ${outcome.records.size} Matching Cases",
                                            detail = "${mode.title} • ${courtLabel.ifBlank { pending.courtTier.label }}"
                                        )
                                    ),
                                    searchResultsCard = resultsCard
                                )
                            )
                        }
                        return@onSuccess
                    }

                    // 3) Zero matches found
                    _uiState.update { current ->
                        current.copy(
                            isAiBusy = false,
                            chatMessages = current.chatMessages + AiChatMessage(
                                id = UUID.randomUUID().toString(),
                                isUser = false,
                                text = "No live cases matched your ${mode.title} search (${buildAiLookupParamSummary(pending)}). Try checking the spelling, year, or Pending/Disposed/Both filter and ask me again."
                            )
                        )
                    }
                    refreshCaptcha(targetRoute)
                }.onFailure { err ->
                    Log.w(TAG, "Inline AI ${mode.title} lookup failed", err)
                    val rawErrMsg = err.localizedMessage.orEmpty()
                    val isSessionReset = err is ECourtsSessionResetException ||
                        rawErrMsg.contains("token reset", ignoreCase = true) ||
                        rawErrMsg.contains("session expired", ignoreCase = true) ||
                        rawErrMsg.contains("invalid request", ignoreCase = true)

                    if (isSessionReset) {
                        // Auto-resync confirmed court session (`set_data`) + wait for token quiescence + fresh CAPTCHA
                        syncModeDropdownsAndCaptchaForAiLookup(
                            pending = pending,
                            forceSessionReset = true,
                            postSyncNotice = "Court session & token re-synced automatically. Please enter the fresh CAPTCHA above and submit."
                        )
                    } else {
                        _uiState.update { current ->
                            current.copy(
                                isAiBusy = false,
                                aiCaptchaInput = "",
                                isLoadingCaptcha = true,
                                pendingAiLookup = pending.copy(
                                    isSubmitting = false,
                                    syncState = AiSessionSyncState.SYNCING_SESSION,
                                    syncStatusLabel = "Refreshing bound CAPTCHA…",
                                    errorMessage = rawErrMsg.ifBlank {
                                        "CAPTCHA or eCourts lookup failed. Please enter the refreshed CAPTCHA."
                                    }
                                )
                            )
                        }
                        delay(450L)
                        liveClient.waitForAiSessionIdle(pending.courtTier, targetRoute)
                        val freshCaptcha = liveClient.fetchCaptchaBitmap(pending.courtTier, preferredRoute = targetRoute, searchMode = pending.mode).getOrNull()
                        _uiState.update { current ->
                            current.copy(
                                captchaBitmap = freshCaptcha ?: current.captchaBitmap,
                                isLoadingCaptcha = false,
                                pendingAiLookup = current.pendingAiLookup?.copy(
                                    syncState = if (freshCaptcha != null) AiSessionSyncState.READY else AiSessionSyncState.IDLE,
                                    syncStatusLabel = if (freshCaptcha != null) {
                                        buildAiSyncedBadgeLabel(pending.courtTier)
                                    } else {
                                        "Tap Refresh to reload CAPTCHA"
                                    }
                                )
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error during inline AI lookup submit", e)
                _uiState.update { current ->
                    current.copy(
                        isAiBusy = false,
                        isLoadingCaptcha = false,
                        pendingAiLookup = current.pendingAiLookup?.copy(
                            isSubmitting = false,
                            errorMessage = "Lookup error: ${e.localizedMessage ?: e.javaClass.simpleName}. Tap Refresh and try again."
                        )
                    )
                }
            } finally {
                _uiState.update { it.copy(isAiBusy = false) }
                persistCurrentChatSession()
            }
        }
    }

    private fun buildFullLiveCaseSummaryText(fullHistory: CaseHistoryRecord): String = buildString {
        appendLine("Case Summary: ${fullHistory.registrationNumber.ifBlank { fullHistory.cnrNumber }}")
        if (fullHistory.title.isNotBlank()) appendLine("• Parties: ${fullHistory.title}")
        if (fullHistory.cnrNumber.isNotBlank()) appendLine("• CNR Number: ${fullHistory.cnrNumber}")
        if (fullHistory.caseType.isNotBlank()) appendLine("• Case Type: ${fullHistory.caseType}")
        if (fullHistory.filingNumber.isNotBlank() || fullHistory.filingDate.isNotBlank()) {
            appendLine("• Filing: ${fullHistory.filingNumber.ifBlank { "-" }} (${fullHistory.filingDate.ifBlank { "-" }})")
        }
        if (fullHistory.registrationDate.isNotBlank()) {
            appendLine("• Registered: ${fullHistory.registrationNumber.ifBlank { "-" }} (${fullHistory.registrationDate})")
        }
        if (fullHistory.petitioners.isNotEmpty()) {
            val formatted = fullHistory.petitioners.joinToString("; ") { (name, adv) ->
                if (adv.isNotBlank()) "$name (Adv: $adv)" else name
            }
            appendLine("• Petitioner & Advocate: $formatted")
        }
        if (fullHistory.respondents.isNotEmpty()) {
            val formatted = fullHistory.respondents.joinToString("; ") { (name, adv) ->
                if (adv.isNotBlank()) "$name (Adv: $adv)" else name
            }
            appendLine("• Respondent & Advocate: $formatted")
        }
        val court = fullHistory.courtEstablishment.ifBlank { fullHistory.courtNumberAndJudge }
        if (court.isNotBlank()) appendLine("• Court: $court")
        if (fullHistory.courtNumberAndJudge.isNotBlank() && fullHistory.courtNumberAndJudge != court) {
            appendLine("• Judge: ${fullHistory.courtNumberAndJudge}")
        }
        appendLine("• Stage / Status: ${fullHistory.caseStage.ifBlank { fullHistory.status.label }}")
        if (fullHistory.firstHearingDate.isNotBlank()) {
            appendLine("• First Hearing: ${fullHistory.firstHearingDate}")
        }
        appendLine("• Next Hearing Date: ${fullHistory.nextHearingDate.ifBlank { fullHistory.lastBusinessDate.ifBlank { "Not listed" } }}")
        if (fullHistory.acts.isNotEmpty()) {
            appendLine("• Acts & Sections: ${fullHistory.acts.joinToString("; ") { "${it.actName} (${it.sections})" }}")
        }
        val fir = fullHistory.firDetails
        if (fir != null && (fir.firNumber.isNotBlank() || fir.policeStation.isNotBlank())) {
            appendLine("• FIR: ${fir.firNumber.ifBlank { "-" }}/${fir.year.ifBlank { "-" }} (PS: ${fir.policeStation.ifBlank { "-" }})")
        }
        val latestHearing = fullHistory.history.lastOrNull()
        val hearingBrief = if (latestHearing != null) {
            " (Latest: ${latestHearing.nextHearingDate.ifBlank { latestHearing.businessDate }} — ${latestHearing.purpose.ifBlank { "Recorded" }})"
        } else ""
        append("• Hearing History: ${fullHistory.history.size} row(s)$hearingBrief | Published Orders: ${fullHistory.interimOrders.size}")
    }

    private suspend fun presentFetchedCaseAndOrderInChat(
        context: Context,
        fullHistory: CaseHistoryRecord,
        wantsOrderExplanation: Boolean,
        requestedOrderHint: String?
    ) {
        val cnrKey = fullHistory.cnrNumber.ifBlank { fullHistory.registrationNumber }.trim().uppercase()
        cacheFetchedHistory(fullHistory, extraKey = cnrKey)

        val orders = fullHistory.interimOrders
        if (orders.isEmpty() || !wantsOrderExplanation) {
            val summary = buildString {
                appendLine(buildFullLiveCaseSummaryText(fullHistory))
                appendLine()
                if (orders.isEmpty()) {
                    append("No downloadable interim or final court orders are currently published on eCourts for this case. Tap the card above to inspect all 11 live Case History sections.")
                } else {
                    append("Tap the card above to inspect all 11 live Case History sections, or ask me to explain Order #${orders.maxOf { it.orderNumber }}.")
                }
            }
            _uiState.update { current ->
                current.copy(
                    isAiBusy = false,
                    chatMessages = current.chatMessages + AiChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = summary,
                        actions = listOf(
                            ExecutedAction(
                                toolName = "openAiCaseHistory",
                                label = "Open Full 11-Section Case History",
                                detail = "${fullHistory.registrationNumber} • ${fullHistory.nextHearingDate.ifBlank { fullHistory.status.label }}"
                            )
                        ),
                        pendingCnrLookupCnr = cnrKey
                    )
                )
            }
            return
        }

        val requestedNum = requestedOrderHint?.let { hint ->
            Regex("(?:order\\s*#?\\s*|#)(\\d+)", RegexOption.IGNORE_CASE)
                .find(hint)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }
        val targetOrder = (if (requestedNum != null) {
            orders.firstOrNull { it.orderNumber == requestedNum } ?: orders.maxByOrNull { it.orderNumber }
        } else {
            orders.maxByOrNull { it.orderNumber } ?: orders.lastOrNull()
        }) ?: return

        downloadAndExplainOrderInChat(
            context = context,
            record = fullHistory,
            order = targetOrder,
            includeFullCaseSummary = true
        )
    }

    private fun buildAiLookupParamSummary(pending: AiPendingCaseLookup): String = buildList {
        if (pending.caseType.isNotBlank()) add(pending.caseType)
        if (pending.policeStation.isNotBlank()) add("PS ${pending.policeStation}")
        if (pending.actName.isNotBlank()) add(pending.actName)
        if (pending.underSection.isNotBlank()) add("Sec ${pending.underSection}")
        if (pending.query.isNotBlank()) add(pending.query)
        if (pending.mode in setOf(
                CaseSearchMode.CASE_NUMBER,
                CaseSearchMode.PARTY_NAME,
                CaseSearchMode.FILING_NUMBER,
                CaseSearchMode.FIR_NUMBER,
                CaseSearchMode.CASE_TYPE
            ) && pending.year.isNotBlank()
        ) {
            add("Year ${pending.year}")
        }
        if (pending.mode in setOf(
                CaseSearchMode.PARTY_NAME,
                CaseSearchMode.FIR_NUMBER,
                CaseSearchMode.ADVOCATE,
                CaseSearchMode.ACT,
                CaseSearchMode.CASE_TYPE
            )
        ) {
            add(pending.statusFilter.label)
        }
    }.joinToString(" • ").ifBlank { pending.mode.title }

    private suspend fun downloadAndExplainOrderInChat(
        context: Context,
        record: CaseHistoryRecord,
        order: InterimOrderEntry,
        includeFullCaseSummary: Boolean = true
    ) {
        val msgId = UUID.randomUUID().toString()
        val cnr = record.cnrNumber.ifBlank { record.registrationNumber }.trim().uppercase()
        cacheFetchedHistory(record, extraKey = cnr)
        val sortedOrderOffers = record.interimOrders
            .sortedByDescending { it.orderNumber }
            .map {
                AiOrderOfferItem(
                    orderNumber = it.orderNumber,
                    orderDate = it.orderDate,
                    orderTitle = it.orderTitle
                )
            }
        val summaryHeader = if (includeFullCaseSummary) {
            buildFullLiveCaseSummaryText(record) + "\n\n---\n\n"
        } else ""

        _uiState.update { st ->
            st.copy(
                isAiBusy = true,
                chatMessages = st.chatMessages + AiChatMessage(
                    id = msgId,
                    isUser = false,
                    text = "${summaryHeader}Loading official court order #${order.orderNumber} (${order.orderDate}) for ${record.registrationNumber}…",
                    isStreaming = true
                )
            )
        }

        val renderedBitmaps = mutableListOf<Bitmap>()
        try {
            val cachedOrder = fetchOrderPdfBytesForView(context, record, order).getOrNull()
            val pdfBytes = cachedOrder?.bytes ?: ByteArray(0)
            val isOfficialPdf = cachedOrder?.isOfficialPdf ?: false

            val orderCard = AiOrderExplanationCard(
                cnrNumber = cnr,
                caseNumber = record.registrationNumber,
                caseTitle = record.title,
                courtEstablishment = record.courtEstablishment.ifBlank { record.courtNumberAndJudge },
                nextHearingDate = record.nextHearingDate.ifBlank { "Not listed" },
                orderNumber = order.orderNumber,
                orderDate = order.orderDate,
                orderTitle = order.orderTitle.ifBlank { "Court Order #${order.orderNumber}" },
                isOfficialPdf = isOfficialPdf,
                savedPdfFileName = cachedOrder?.fileName,
                savedPdfLocation = cachedOrder?.downloadedLocation,
                savedPdfUriString = cachedOrder?.shareUriString,
                allOrders = sortedOrderOffers
            )

            val downloadAction = ExecutedAction(
                toolName = "fetchAndExplainOrder",
                label = if (isOfficialPdf) {
                    "Official Order #${order.orderNumber} Ready to View"
                } else {
                    "Order #${order.orderNumber} Sheet Ready to View"
                },
                detail = "${record.registrationNumber} • ${order.orderDate}"
            )

            updateAiMessage(
                id = msgId,
                text = "${summaryHeader}Reading court order #${order.orderNumber} (${order.orderDate}) and writing a simple-English explanation…",
                actions = listOf(downloadAction),
                isStreaming = true,
                isError = false,
                orderCard = orderCard
            )

            if (pdfBytes.isNotEmpty()) {
                val pages = withContext(Dispatchers.IO) {
                    CourtOrderPdfExporter.renderPdfBytesToBitmaps(context, pdfBytes)
                }
                renderedBitmaps.addAll(pages)
            }

            val caseContext = buildString {
                appendLine("CNR Number: $cnr")
                appendLine("Case Number: ${record.registrationNumber}")
                appendLine("Case Type: ${record.caseType}")
                appendLine("Filing Number & Date: ${record.filingNumber} (${record.filingDate})")
                appendLine("Registration Date: ${record.registrationDate}")
                appendLine("Parties: ${record.title}")
                if (record.petitioners.isNotEmpty()) {
                    val formatted = record.petitioners.joinToString("; ") { (name, adv) ->
                        if (adv.isNotBlank()) "$name (Adv: $adv)" else name
                    }
                    appendLine("Petitioners & Advocates: $formatted")
                }
                if (record.respondents.isNotEmpty()) {
                    val formatted = record.respondents.joinToString("; ") { (name, adv) ->
                        if (adv.isNotBlank()) "$name (Adv: $adv)" else name
                    }
                    appendLine("Respondents & Advocates: $formatted")
                }
                appendLine("Court: ${record.courtEstablishment.ifBlank { record.courtNumberAndJudge }}")
                appendLine("Judge: ${record.courtNumberAndJudge}")
                appendLine("Case Stage / Status: ${record.caseStage} (${record.status.label})")
                appendLine("First Hearing Date: ${record.firstHearingDate}")
                appendLine("Next Hearing Date: ${record.nextHearingDate}")
                if (record.acts.isNotEmpty()) {
                    appendLine("Acts & Sections: ${record.acts.joinToString("; ") { "${it.actName} (${it.sections})" }}")
                }
                if (record.history.isNotEmpty()) {
                    appendLine("Recent Hearing History:")
                    record.history.takeLast(5).forEach { h ->
                        appendLine("  - ${h.businessDate} -> Next ${h.nextHearingDate}: ${h.purpose}")
                    }
                }
                if (order.orderText.isNotBlank()) {
                    appendLine("Portal Order Summary Text: ${order.orderText.take(1200)}")
                }
            }.trim()

            val explanation = aiController.explainCourtOrderFromImages(
                pageBitmaps = renderedBitmaps,
                caseContext = caseContext,
                orderNumber = order.orderNumber,
                orderDate = order.orderDate,
                isOfficialPdf = isOfficialPdf,
                onPartialText = { partial ->
                    updateAiMessage(
                        id = msgId,
                        text = summaryHeader + partial,
                        actions = listOf(downloadAction),
                        isStreaming = true,
                        isError = false,
                        orderCard = orderCard
                    )
                }
            ).ifBlank {
                "Your court order #${order.orderNumber} (${order.orderDate}) has been downloaded above. Tap Open PDF to view the full order copy."
            }

            val fullFinalText = summaryHeader + explanation
            latestOrderExplanationByCnr[cnr] = explanation
            lastActiveCaseKey = cnr
            updateAiMessage(
                id = msgId,
                text = fullFinalText,
                actions = listOf(downloadAction),
                isStreaming = false,
                isError = false,
                orderCard = orderCard
            )
            _uiState.update { it.copy(lastAiErrorRaw = null) }

            conversationHistory.add(
                content("user") { text("Explain court order #${order.orderNumber} (${order.orderDate}) for $cnr (${record.registrationNumber}).") }
            )
            conversationHistory.add(content("model") { text(fullFinalText) })
            if (conversationHistory.size > 16) {
                conversationHistory.subList(0, conversationHistory.size - 16).clear()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Order download/explanation failed", e)
            val raw = "${e.javaClass.simpleName}: ${e.localizedMessage ?: e.toString()}"
            _uiState.update { it.copy(lastAiErrorRaw = raw) }
            updateAiMessage(
                id = msgId,
                text = "Could not complete AI explanation for Order #${order.orderNumber}: ${e.localizedMessage ?: e.javaClass.simpleName}. If the PDF card is attached below, you can still open or share the order directly.",
                actions = emptyList(),
                isStreaming = false,
                isError = true
            )
        } finally {
            renderedBitmaps.forEach { bmp -> runCatching { if (!bmp.isRecycled) bmp.recycle() } }
            _uiState.update { it.copy(isAiBusy = false) }
        }
    }

    // --- AI Multimodal File Attachments (PDF, Images, Excel, Word) ---

    fun addAiAttachmentsFromUris(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val existingCount = _uiState.value.pendingAiAttachments.size
        val remainingSlots = (3 - existingCount).coerceAtLeast(0)
        if (remainingSlots <= 0) {
            showMessage("You can attach up to 3 files per message.")
            return
        }
        val appContext = context.applicationContext
        val toLoad = uris.take(remainingSlots)
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAttachments = true) }
            val loadedList = mutableListOf<AiChatAttachment>()
            val errors = mutableListOf<String>()
            for (uri in toLoad) {
                AiAttachmentExtractor.loadFromUri(appContext, uri)
                    .onSuccess { loaded ->
                        loadedAttachmentsById[loaded.meta.id] = loaded
                        loadedList.add(loaded.meta)
                    }
                    .onFailure { err ->
                        errors.add(err.localizedMessage ?: "Unsupported file")
                    }
            }
            _uiState.update { st ->
                st.copy(
                    pendingAiAttachments = st.pendingAiAttachments + loadedList,
                    isLoadingAttachments = false
                )
            }
            if (loadedList.isNotEmpty()) {
                recordSmartActionUsed(SmartActionType.ATTACHMENT)
            }
            if (errors.isNotEmpty()) {
                showMessage(errors.first())
            } else if (uris.size > remainingSlots) {
                showMessage("Attached $remainingSlots file(s) (maximum 3 per message).")
            }
        }
    }

    fun removeAiAttachment(attachmentId: String) {
        loadedAttachmentsById.remove(attachmentId)?.let { removed ->
            removed.renderedBitmaps.forEach { bmp -> runCatching { if (!bmp.isRecycled) bmp.recycle() } }
        }
        _uiState.update { st ->
            st.copy(pendingAiAttachments = st.pendingAiAttachments.filterNot { it.id == attachmentId })
        }
    }

    fun clearPendingAiAttachments() {
        val ids = _uiState.value.pendingAiAttachments.map { it.id }
        ids.forEach { id ->
            loadedAttachmentsById.remove(id)?.renderedBitmaps?.forEach { bmp ->
                runCatching { if (!bmp.isRecycled) bmp.recycle() }
            }
        }
        _uiState.update { it.copy(pendingAiAttachments = emptyList()) }
    }

    // --- Case Vault Folder (Zero-Permission SAF + Downloads Instant Fallback) ---

    fun onCaseVaultFolderPicked(context: Context, treeUri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        }
        val label = LocalCaseVaultManager.resolveTreeDisplayName(context, treeUri)
        localSettings?.saveCaseVaultFolder(treeUri.toString(), label)
        _uiState.update { st ->
            st.copy(
                driveState = st.driveState.copy(
                    vaultTreeUri = treeUri.toString(),
                    vaultFolderLabel = label
                )
            )
        }
        showMessage("Case Vault Folder set to: $label")
    }

    fun resetCaseVaultToDownloads() {
        localSettings?.clearCaseVaultFolder()
        _uiState.update { st ->
            st.copy(
                driveState = st.driveState.copy(
                    vaultTreeUri = null,
                    vaultFolderLabel = "Downloads / eCourts AI"
                )
            )
        }
        showMessage("Case Vault Folder reset to Downloads / eCourts AI.")
    }

    private fun registerPendingArchiveJob(job: PendingArchiveJob): String {
        val key = UUID.randomUUID().toString()
        pendingArchiveJobsByKey[key] = job
        if (pendingArchiveJobsByKey.size > 8) {
            val oldest = pendingArchiveJobsByKey.keys.firstOrNull()
            if (oldest != null) pendingArchiveJobsByKey.remove(oldest)
        }
        return key
    }

    private fun buildDrive403RecoveryCard(
        folderTitle: String,
        reason: String,
        jobKey: String
    ): AiDriveUploadCard = AiDriveUploadCard(
        folderName = folderTitle,
        folderPath = "$DEFAULT_DRIVE_ROOT_FOLDER / $folderTitle",
        folderWebUrl = "",
        uploadedFiles = emptyList(),
        isLocalVault = false,
        isOAuth403Recovery = true,
        recoveryReason = reason,
        recoveryJobKey = jobKey
    )

    fun executePendingArchiveToLocalVault(context: Context, jobKey: String) {
        val job = pendingArchiveJobsByKey[jobKey]
        if (job == null) {
            showMessage("Archive task expired. Ask AI to save the case again.")
            return
        }
        val appContext = context.applicationContext
        val vaultTreeUri = _uiState.value.driveState.vaultTreeUri
        val vaultLabel = _uiState.value.driveState.vaultFolderLabel
        val targetMsgId = job.messageIdForCard

        if (targetMsgId != null) {
            updateAiMessage(
                id = targetMsgId,
                text = "Saving formatted files to Case Vault ($vaultLabel / ${job.folderTitle})…",
                actions = emptyList(),
                isStreaming = true,
                isError = false
            )
        }

        viewModelScope.launch {
            _uiState.update { it.copy(driveState = it.driveState.copy(isUploading = true)) }
            try {
                val filesToWrite = mutableListOf<VaultFileToWrite>()
                val renameFrom: String?
                when (job) {
                    is PendingArchiveJob.CaseHistoryJob -> {
                        renameFrom = job.renameFromFolderName
                        val cnrKey = job.record.cnrNumber.ifBlank { job.record.registrationNumber }.trim().uppercase()
                        val explanation = latestOrderExplanationByCnr[cnrKey]
                        val docxBytes = withContext(Dispatchers.Default) {
                            CaseDocxBuilder.buildCaseDetailsAndOrderDocx(
                                record = job.record,
                                order = job.targetOrder,
                                aiOrderExplanation = explanation
                            )
                        }
                        val safeBase = LocalCaseVaultManager.sanitizeName(job.folderTitle, "Case_Details")
                            .replace(' ', '_').take(55)
                        filesToWrite.add(
                            VaultFileToWrite(
                                fileName = "${safeBase}_Details_and_Order.docx",
                                mimeType = MIME_DOCX,
                                badge = "DOCX",
                                bytes = docxBytes
                            )
                        )
                        if (job.includeOrderPdf && job.targetOrder != null) {
                            val cachedPdf = fetchOrderPdfBytesForView(appContext, job.record, job.targetOrder).getOrNull()
                            if (cachedPdf != null && cachedPdf.bytes.isNotEmpty()) {
                                filesToWrite.add(
                                    VaultFileToWrite(
                                        fileName = cachedPdf.fileName,
                                        mimeType = MIME_PDF,
                                        badge = if (cachedPdf.isOfficialPdf) "Official PDF" else "Order PDF",
                                        bytes = cachedPdf.bytes
                                    )
                                )
                            }
                        }
                    }

                    is PendingArchiveJob.SavedCaseJob -> {
                        renameFrom = job.renameFromFolderName
                        val docxBytes = withContext(Dispatchers.Default) {
                            CaseDocxBuilder.buildSavedCaseDocx(job.savedCase)
                        }
                        val safeBase = LocalCaseVaultManager.sanitizeName(job.folderTitle, "Case_Details")
                            .replace(' ', '_').take(55)
                        filesToWrite.add(
                            VaultFileToWrite(
                                fileName = "${safeBase}_Details.docx",
                                mimeType = MIME_DOCX,
                                badge = "DOCX",
                                bytes = docxBytes
                            )
                        )
                    }

                    is PendingArchiveJob.AttachmentsJob -> {
                        renameFrom = null
                        job.attachments.forEach { loaded ->
                            if (loaded.rawBytes.isNotEmpty()) {
                                filesToWrite.add(
                                    VaultFileToWrite(
                                        fileName = loaded.meta.displayName,
                                        mimeType = loaded.meta.mimeType,
                                        badge = loaded.meta.kind.badge,
                                        bytes = loaded.rawBytes
                                    )
                                )
                            }
                        }
                        if (job.createSummaryDocx && !job.aiSummaryText.isNullOrBlank()) {
                            val docxBytes = withContext(Dispatchers.Default) {
                                CaseDocxBuilder.buildGeneralReportDocx(
                                    title = job.folderTitle,
                                    subtitle = "AI Analysis Report",
                                    bodyText = job.aiSummaryText,
                                    attachmentNames = job.attachments.map { it.meta.displayName }
                                )
                            }
                            val safeBase = LocalCaseVaultManager.sanitizeName(job.folderTitle, "Document")
                                .replace(' ', '_').take(45)
                            filesToWrite.add(
                                VaultFileToWrite(
                                    fileName = "${safeBase}_AI_Summary.docx",
                                    mimeType = MIME_DOCX,
                                    badge = "DOCX",
                                    bytes = docxBytes
                                )
                            )
                        }
                    }
                }

                val saved = LocalCaseVaultManager.saveFilesToVault(
                    context = appContext,
                    treeUriString = vaultTreeUri,
                    treeDisplayLabel = vaultLabel,
                    caseFolderName = job.folderTitle,
                    renameExistingFolderName = renameFrom,
                    files = filesToWrite
                )

                val card = AiDriveUploadCard(
                    folderName = saved.folderName,
                    folderPath = saved.folderPath,
                    folderWebUrl = saved.folderOpenUri,
                    uploadedFiles = saved.savedFiles.map { ref ->
                        AiDriveUploadedFile(
                            fileName = ref.fileName,
                            badge = ref.badge,
                            webViewLink = ref.shareUri,
                            localShareUri = ref.shareUri
                        )
                    },
                    wasFolderRenamed = saved.wasFolderRenamed,
                    previousFolderName = saved.previousFolderName,
                    isLocalVault = true,
                    isOAuth403Recovery = false,
                    shareFileUris = saved.shareUris,
                    recoveryJobKey = jobKey
                )

                _uiState.update { st ->
                    st.copy(
                        driveState = st.driveState.copy(
                            isUploading = false,
                            lastSyncSummary = "Saved ${card.uploadedFiles.size} file(s) to ${card.folderPath}"
                        )
                    )
                }

                val summary = buildString {
                    append("Saved **${card.uploadedFiles.joinToString(" & ") { it.badge }}** to your Case Vault folder **${card.folderPath}**. ")
                    append("Tap **Upload to Google Drive App** below to send them straight to Drive anytime.")
                }

                if (targetMsgId != null) {
                    updateAiMessage(
                        id = targetMsgId,
                        text = summary,
                        actions = listOf(ExecutedAction("saveCaseToVault", "Saved to Case Vault", card.folderPath)),
                        isStreaming = false,
                        isError = false,
                        driveCard = card
                    )
                } else {
                    _uiState.update { st ->
                        st.copy(
                            chatMessages = st.chatMessages + AiChatMessage(
                                id = UUID.randomUUID().toString(),
                                isUser = false,
                                text = summary,
                                actions = listOf(ExecutedAction("saveCaseToVault", "Saved to Case Vault", card.folderPath)),
                                driveCard = card
                            )
                        )
                    }
                    showMessage("Saved ${card.uploadedFiles.size} file(s) to ${card.folderPath}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val err = e.localizedMessage ?: "Failed to write files to Case Vault."
                _uiState.update { it.copy(driveState = it.driveState.copy(isUploading = false)) }
                if (targetMsgId != null) {
                    updateAiMessage(
                        id = targetMsgId,
                        text = "Case Vault save failed: $err",
                        actions = emptyList(),
                        isStreaming = false,
                        isError = true
                    )
                } else {
                    showMessage(err)
                }
            }
        }
    }

    fun retryPendingArchiveToGoogleDrive(context: Context, jobKey: String) {
        val job = pendingArchiveJobsByKey[jobKey]
        if (job == null) {
            showMessage("Archive task expired. Ask AI to save the case again.")
            return
        }
        val appContext = context.applicationContext
        when (job) {
            is PendingArchiveJob.CaseHistoryJob -> {
                if (job.messageIdForCard != null) {
                    updateAiMessage(
                        id = job.messageIdForCard,
                        text = "Retrying Google Drive upload to **$DEFAULT_DRIVE_ROOT_FOLDER / ${job.folderTitle}**…",
                        actions = emptyList(),
                        isStreaming = true,
                        isError = false
                    )
                }
                saveCaseToDrive(
                    context = appContext,
                    record = job.record,
                    order = job.targetOrder,
                    customFolderName = job.folderTitle,
                    renameFromFolderName = job.renameFromFolderName,
                    includeOrderPdf = job.includeOrderPdf,
                    messageIdForCard = job.messageIdForCard
                )
            }

            is PendingArchiveJob.SavedCaseJob -> {
                val msgId = job.messageIdForCard ?: UUID.randomUUID().toString()
                updateAiMessage(
                    id = msgId,
                    text = "Retrying Google Drive upload to **$DEFAULT_DRIVE_ROOT_FOLDER / ${job.folderTitle}**…",
                    actions = emptyList(),
                    isStreaming = true,
                    isError = false
                )
                runWithDriveToken(
                    context = appContext,
                    actionLabel = "Save ${job.folderTitle} to Google Drive",
                    onError = { err, is403 ->
                        handleDriveArchiveFailure(
                            messageIdForCard = msgId,
                            folderTitle = job.folderTitle,
                            errorMessage = err,
                            is403Block = is403,
                            jobKey = jobKey
                        )
                    }
                ) { token ->
                    val card = uploadSavedCaseToDriveSuspend(
                        accessToken = token,
                        savedCase = job.savedCase,
                        folderTitle = job.folderTitle,
                        renameFromFolderName = job.renameFromFolderName
                    )
                    _uiState.update { st ->
                        st.copy(
                            driveState = st.driveState.copy(
                                isConnected = true,
                                needsOAuthTestUserFix = false,
                                lastSyncSummary = "Saved ${card.uploadedFiles.size} file(s) to ${card.folderPath}"
                            )
                        )
                    }
                    updateAiMessage(
                        id = msgId,
                        text = "Saved case details **DOCX** to Google Drive folder **${card.folderPath}**.",
                        actions = listOf(ExecutedAction("saveCaseToGoogleDrive", "Saved to Google Drive", card.folderPath)),
                        isStreaming = false,
                        isError = false,
                        driveCard = card
                    )
                }
            }

            is PendingArchiveJob.AttachmentsJob -> {
                val msgId = job.messageIdForCard ?: UUID.randomUUID().toString()
                updateAiMessage(
                    id = msgId,
                    text = "Retrying Google Drive upload to **$DEFAULT_DRIVE_ROOT_FOLDER / ${job.folderTitle}**…",
                    actions = emptyList(),
                    isStreaming = true,
                    isError = false
                )
                runWithDriveToken(
                    context = appContext,
                    actionLabel = "Save uploaded files to Google Drive",
                    onError = { err, is403 ->
                        handleDriveArchiveFailure(
                            messageIdForCard = msgId,
                            folderTitle = job.folderTitle,
                            errorMessage = err,
                            is403Block = is403,
                            jobKey = jobKey
                        )
                    }
                ) { token ->
                    val card = uploadAttachmentsToDriveSuspend(
                        accessToken = token,
                        attachments = job.attachments,
                        folderTitle = job.folderTitle,
                        aiSummaryText = job.aiSummaryText,
                        createSummaryDocx = job.createSummaryDocx
                    )
                    _uiState.update { st ->
                        st.copy(
                            driveState = st.driveState.copy(
                                isConnected = true,
                                needsOAuthTestUserFix = false,
                                lastSyncSummary = "Saved ${card.uploadedFiles.size} file(s) to ${card.folderPath}"
                            )
                        )
                    }
                    updateAiMessage(
                        id = msgId,
                        text = "Uploaded ${card.uploadedFiles.size} file(s) to Google Drive folder **${card.folderPath}**.",
                        actions = listOf(ExecutedAction("saveAttachmentToGoogleDrive", "Saved to Google Drive", card.folderPath)),
                        isStreaming = false,
                        isError = false,
                        driveCard = card
                    )
                }
            }
        }
    }

    private fun handleDriveArchiveFailure(
        messageIdForCard: String?,
        folderTitle: String,
        errorMessage: String,
        is403Block: Boolean,
        jobKey: String
    ) {
        val recoveryCard = buildDrive403RecoveryCard(
            folderTitle = folderTitle,
            reason = errorMessage,
            jobKey = jobKey
        )
        val explanationText = if (is403Block) {
            "Google Drive returned **Error 403 (`access_denied`)** or closed consent because your Cloud project's OAuth screen is in **Testing** mode. You can **Save to Case Folder Now** (zero 403 errors + upload to Drive App) or tap **Fix 403 in Cloud Console** below to add your Gmail as a Test User."
        } else {
            "Direct Google Drive upload could not complete ($errorMessage). You can **Save to Case Folder Now** immediately or retry Direct Drive below."
        }
        if (messageIdForCard != null) {
            updateAiMessage(
                id = messageIdForCard,
                text = explanationText,
                actions = listOf(ExecutedAction("driveOAuthRecovery", "Drive Access Blocked (403)", "Fallback & 1-Tap Fix Ready")),
                isStreaming = false,
                isError = false,
                driveCard = recoveryCard
            )
        } else {
            _uiState.update { st ->
                st.copy(
                    activeTab = AppTab.AI,
                    activeCaseHistory = null,
                    chatMessages = st.chatMessages + AiChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = explanationText,
                        actions = listOf(ExecutedAction("driveOAuthRecovery", "Drive Access Blocked (403)", "Fallback & 1-Tap Fix Ready")),
                        driveCard = recoveryCard
                    )
                )
            }
            showMessage("Google Drive blocked (403). Save to Case Folder or fix Test User in AI chat / Settings.")
        }
    }

    // --- Google Drive Authorization & Archiving (DOCX + Order PDF + Folder Rename) ---

    fun connectGoogleDrive(context: Context, accountEmail: String? = null) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    driveState = it.driveState.copy(
                        isAuthorizing = true,
                        errorMessage = null,
                        needsOAuthTestUserFix = false,
                        accountEmail = accountEmail ?: it.driveState.accountEmail
                    )
                )
            }
            when (val outcome = DriveAuthManager.requestDriveAccess(appContext)) {
                is DriveAuthOutcome.Authorized -> {
                    onDriveTokenReady(appContext, outcome.accessToken, accountEmail)
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _uiState.update {
                        it.copy(
                            pendingDriveConsentIntent = outcome.pendingIntent,
                            driveState = it.driveState.copy(isAuthorizing = false)
                        )
                    }
                }
                is DriveAuthOutcome.Error -> {
                    _uiState.update {
                        it.copy(
                            driveState = it.driveState.copy(
                                isAuthorizing = false,
                                needsOAuthTestUserFix = true,
                                errorMessage = outcome.message
                            )
                        )
                    }
                    showMessage(outcome.message)
                }
            }
        }
    }

    fun consumePendingDriveConsentIntent() {
        _uiState.update { it.copy(pendingDriveConsentIntent = null) }
    }

    fun onDriveConsentIntentResult(
        context: Context,
        resultCode: Int,
        data: Intent?,
        accountEmail: String? = null
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            if (resultCode != Activity.RESULT_OK) {
                val errCb = pendingDriveErrorCallback
                pendingDriveContinuation = null
                pendingDriveErrorCallback = null
                pendingDriveActionLabel = null
                val msg = "Google Drive consent was blocked (Error 403: Testing mode) or cancelled. Add your Gmail under Cloud Console Test Users, or use instant Case Vault storage."
                _uiState.update {
                    it.copy(
                        driveState = it.driveState.copy(
                            isAuthorizing = false,
                            isUploading = false,
                            needsOAuthTestUserFix = true,
                            errorMessage = msg
                        )
                    )
                }
                if (errCb != null) {
                    errCb(msg, true)
                } else {
                    showMessage("Drive Error 403 / consent closed — tap 'Fix 403 (Add Test User)' in Settings.")
                }
                return@launch
            }
            DriveAuthManager.parseConsentResult(appContext, data)
                .onSuccess { token ->
                    onDriveTokenReady(appContext, token, accountEmail)
                }
                .onFailure { err ->
                    val errCb = pendingDriveErrorCallback
                    pendingDriveContinuation = null
                    pendingDriveErrorCallback = null
                    pendingDriveActionLabel = null
                    val msg = err.localizedMessage ?: "Google Drive authorization failed (Error 403 / access denied)."
                    _uiState.update {
                        it.copy(
                            driveState = it.driveState.copy(
                                isAuthorizing = false,
                                isUploading = false,
                                needsOAuthTestUserFix = true,
                                errorMessage = msg
                            )
                        )
                    }
                    if (errCb != null) {
                        errCb(msg, true)
                    } else {
                        showMessage(msg)
                    }
                }
        }
    }

    private suspend fun onDriveTokenReady(
        appContext: Context,
        accessToken: String,
        accountEmail: String?
    ) {
        cachedDriveAccessToken = accessToken
        val rootFolder = runCatching {
            driveClient.findOrCreateFolder(accessToken, DEFAULT_DRIVE_ROOT_FOLDER)
        }.getOrNull()

        _uiState.update { st ->
            st.copy(
                driveState = st.driveState.copy(
                    isConnected = true,
                    isAuthorizing = false,
                    needsOAuthTestUserFix = false,
                    accountEmail = accountEmail ?: st.driveState.accountEmail,
                    rootFolderWebUrl = rootFolder?.webViewLink ?: st.driveState.rootFolderWebUrl,
                    errorMessage = null
                )
            )
        }

        val queued = pendingDriveContinuation
        pendingDriveContinuation = null
        pendingDriveErrorCallback = null
        pendingDriveActionLabel = null
        if (queued != null) {
            queued(accessToken)
        } else {
            showMessage("Google Drive connected! Root folder '$DEFAULT_DRIVE_ROOT_FOLDER' is ready.")
        }
    }

    fun disconnectGoogleDrive(context: Context) {
        val appContext = context.applicationContext
        val tokenToClear = cachedDriveAccessToken
        cachedDriveAccessToken = null
        pendingDriveContinuation = null
        pendingDriveErrorCallback = null
        pendingDriveActionLabel = null
        viewModelScope.launch {
            if (!tokenToClear.isNullOrBlank()) {
                DriveAuthManager.clearToken(appContext, tokenToClear)
            }
            _uiState.update { st ->
                st.copy(
                    driveState = DriveConnectionState(
                        vaultTreeUri = st.driveState.vaultTreeUri,
                        vaultFolderLabel = st.driveState.vaultFolderLabel
                    )
                )
            }
            showMessage("Google Drive disconnected on this device.")
        }
    }

    private fun runWithDriveToken(
        context: Context,
        actionLabel: String,
        onError: (message: String, is403Block: Boolean) -> Unit = { msg, _ -> showMessage(msg) },
        block: suspend (String) -> Unit
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _uiState.update { it.copy(driveState = it.driveState.copy(isUploading = true, errorMessage = null)) }
            val existingToken = cachedDriveAccessToken
            if (!existingToken.isNullOrBlank()) {
                try {
                    block(existingToken)
                    _uiState.update { it.copy(driveState = it.driveState.copy(isUploading = false)) }
                    return@launch
                } catch (_: DriveUnauthorizedException) {
                    DriveAuthManager.clearToken(appContext, existingToken)
                    cachedDriveAccessToken = null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = e.localizedMessage ?: "Google Drive upload failed."
                    val looksLike403 = msg.contains("403") || msg.contains("accessNotConfigured", true) ||
                        msg.contains("Drive API", true) || msg.contains("access_denied", true)
                    _uiState.update {
                        it.copy(
                            driveState = it.driveState.copy(
                                isUploading = false,
                                needsOAuthTestUserFix = looksLike403,
                                errorMessage = msg
                            )
                        )
                    }
                    onError(msg, looksLike403)
                    return@launch
                }
            }

            when (val outcome = DriveAuthManager.requestDriveAccess(appContext)) {
                is DriveAuthOutcome.Authorized -> {
                    cachedDriveAccessToken = outcome.accessToken
                    _uiState.update {
                        it.copy(
                            driveState = it.driveState.copy(
                                isConnected = true,
                                needsOAuthTestUserFix = false,
                                errorMessage = null
                            )
                        )
                    }
                    try {
                        block(outcome.accessToken)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        val msg = e.localizedMessage ?: "Google Drive operation failed."
                        val looksLike403 = msg.contains("403") || msg.contains("accessNotConfigured", true) ||
                            msg.contains("Drive API", true)
                        _uiState.update {
                            it.copy(
                                driveState = it.driveState.copy(
                                    needsOAuthTestUserFix = looksLike403,
                                    errorMessage = msg
                                )
                            )
                        }
                        onError(msg, looksLike403)
                    } finally {
                        _uiState.update { it.copy(driveState = it.driveState.copy(isUploading = false)) }
                    }
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    pendingDriveActionLabel = actionLabel
                    pendingDriveErrorCallback = onError
                    pendingDriveContinuation = { freshToken ->
                        _uiState.update { it.copy(driveState = it.driveState.copy(isUploading = true)) }
                        try {
                            block(freshToken)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            val msg = e.localizedMessage ?: "Google Drive operation failed."
                            val looksLike403 = msg.contains("403") || msg.contains("accessNotConfigured", true) ||
                                msg.contains("Drive API", true)
                            _uiState.update {
                                it.copy(
                                    driveState = it.driveState.copy(
                                        needsOAuthTestUserFix = looksLike403,
                                        errorMessage = msg
                                    )
                                )
                            }
                            onError(msg, looksLike403)
                        } finally {
                            _uiState.update { it.copy(driveState = it.driveState.copy(isUploading = false)) }
                        }
                    }
                    _uiState.update {
                        it.copy(
                            pendingDriveConsentIntent = outcome.pendingIntent,
                            driveState = it.driveState.copy(isUploading = false)
                        )
                    }
                }
                is DriveAuthOutcome.Error -> {
                    _uiState.update {
                        it.copy(
                            driveState = it.driveState.copy(
                                isUploading = false,
                                needsOAuthTestUserFix = true,
                                errorMessage = outcome.message
                            )
                        )
                    }
                    onError(outcome.message, true)
                }
            }
        }
    }

    fun saveCaseToDrive(
        context: Context,
        record: CaseHistoryRecord,
        order: InterimOrderEntry? = null,
        customFolderName: String? = null,
        renameFromFolderName: String? = null,
        includeOrderPdf: Boolean = true,
        messageIdForCard: String? = null
    ) {
        val appContext = context.applicationContext
        val targetOrder = order ?: record.interimOrders.maxByOrNull { it.orderNumber }
        val resolvedTitle = customFolderName?.takeIf { it.isNotBlank() }
            ?: resolveCleanCaseTitle(record)
        val jobKey = registerPendingArchiveJob(
            PendingArchiveJob.CaseHistoryJob(
                record = record,
                targetOrder = targetOrder,
                folderTitle = resolvedTitle,
                renameFromFolderName = renameFromFolderName,
                includeOrderPdf = includeOrderPdf,
                messageIdForCard = messageIdForCard
            )
        )
        runWithDriveToken(
            context = appContext,
            actionLabel = "Save $resolvedTitle to Google Drive",
            onError = { err, is403 ->
                handleDriveArchiveFailure(
                    messageIdForCard = messageIdForCard,
                    folderTitle = resolvedTitle,
                    errorMessage = err,
                    is403Block = is403,
                    jobKey = jobKey
                )
            }
        ) { accessToken ->
            val card = uploadCaseRecordToDriveSuspend(
                context = appContext,
                accessToken = accessToken,
                record = record,
                targetOrder = targetOrder,
                folderTitle = resolvedTitle,
                renameFromFolderName = renameFromFolderName,
                includeOrderPdf = includeOrderPdf
            )
            _uiState.update { st ->
                st.copy(
                    driveState = st.driveState.copy(
                        isConnected = true,
                        needsOAuthTestUserFix = false,
                        rootFolderWebUrl = st.driveState.rootFolderWebUrl ?: card.folderWebUrl,
                        lastSyncSummary = "Saved ${card.uploadedFiles.size} file(s) to ${card.folderPath}",
                        errorMessage = null
                    )
                )
            }
            if (messageIdForCard != null) {
                val action = ExecutedAction(
                    toolName = "saveCaseToGoogleDrive",
                    label = "Saved to Google Drive",
                    detail = card.folderPath
                )
                val summary = buildString {
                    append("Saved **${card.uploadedFiles.joinToString(" & ") { it.badge }}** to Google Drive folder **${card.folderPath}**.")
                    if (card.wasFolderRenamed && !card.previousFolderName.isNullOrBlank()) {
                        append(" Renamed existing folder '${card.previousFolderName}' to '${card.folderName}'.")
                    }
                }
                updateAiMessage(
                    id = messageIdForCard,
                    text = summary,
                    actions = listOf(action),
                    isStreaming = false,
                    isError = false,
                    driveCard = card
                )
            } else {
                showMessage("Uploaded ${card.uploadedFiles.size} file(s) to Google Drive: ${card.folderPath}")
            }
        }
    }

    fun saveAiOrderCardToDrive(context: Context, cnrNumber: String, orderNumber: Int) {
        val record = findCachedHistory(cnrNumber)
            ?: _uiState.value.activeCaseHistory?.takeIf {
                it.cnrNumber.equals(cnrNumber, ignoreCase = true) ||
                    it.registrationNumber.equals(cnrNumber, ignoreCase = true)
            }
        if (record == null) {
            showMessage("Case data is no longer cached. Fetch $cnrNumber again to save to Drive.")
            return
        }
        val order = record.interimOrders.firstOrNull { it.orderNumber == orderNumber }
            ?: record.interimOrders.maxByOrNull { it.orderNumber }
        val msgId = UUID.randomUUID().toString()
        _uiState.update { st ->
            st.copy(
                chatMessages = st.chatMessages + AiChatMessage(
                    id = msgId,
                    isUser = false,
                    text = "Preparing formatted DOCX and official Order PDF for Google Drive (${resolveCleanCaseTitle(record)})…",
                    isStreaming = true
                )
            )
        }
        saveCaseToDrive(
            context = context,
            record = record,
            order = order,
            includeOrderPdf = true,
            messageIdForCard = msgId
        )
    }

    private fun resolveCleanCaseTitle(record: CaseHistoryRecord): String {
        val rawTitle = record.title.replace("\n", " ").replace(Regex("\\s+"), " ").trim()
        val isGeneric = rawTitle.isBlank() || rawTitle.equals("Petitioner Vs Respondent", ignoreCase = true)
        if (!isGeneric) return rawTitle.take(90)
        val p = record.petitioners.firstOrNull()?.first.orEmpty().trim()
        val r = record.respondents.firstOrNull()?.first.orEmpty().trim()
        if (p.isNotBlank() || r.isNotBlank()) {
            return listOf(p, r).filter { it.isNotBlank() }.joinToString(" Vs ").take(90)
        }
        return record.registrationNumber.ifBlank { record.cnrNumber }.ifBlank { "Court Case" }
    }

    private suspend fun uploadCaseRecordToDriveSuspend(
        context: Context,
        accessToken: String,
        record: CaseHistoryRecord,
        targetOrder: InterimOrderEntry?,
        folderTitle: String,
        renameFromFolderName: String?,
        includeOrderPdf: Boolean
    ): AiDriveUploadCard {
        val cnrKey = record.cnrNumber.ifBlank { record.registrationNumber }.trim().uppercase()
        val explanation = latestOrderExplanationByCnr[cnrKey]

        val folderResult = driveClient.ensureCaseFolder(
            accessToken = accessToken,
            caseTitleFolderName = folderTitle,
            renameExistingFolderName = renameFromFolderName,
            alternateExistingNames = listOfNotNull(
                record.registrationNumber.takeIf { it.isNotBlank() },
                record.cnrNumber.takeIf { it.isNotBlank() }
            )
        )
        val rootFolder = folderResult.rootFolder
        val caseFolder = folderResult.caseFolder

        val uploadedFiles = mutableListOf<AiDriveUploadedFile>()

        // 1. Build and upload professionally formatted .docx (Case Details + Order + AI Explanation)
        val docxBytes = withContext(Dispatchers.Default) {
            CaseDocxBuilder.buildCaseDetailsAndOrderDocx(
                record = record,
                order = targetOrder,
                aiOrderExplanation = explanation
            )
        }
        val safeBase = folderTitle
            .replace(Regex("[^A-Za-z0-9._\\- ]"), "")
            .replace(Regex("\\s+"), "_")
            .take(55)
            .ifBlank { "Case_Details" }
        val docxFileName = "${safeBase}_Details_and_Order.docx"
        val uploadedDocx = driveClient.uploadMultipartFile(
            accessToken = accessToken,
            parentFolderId = caseFolder.id,
            fileName = docxFileName,
            mimeType = MIME_DOCX,
            bytes = docxBytes
        )
        uploadedFiles.add(
            AiDriveUploadedFile(
                fileName = uploadedDocx.name,
                badge = "DOCX",
                webViewLink = uploadedDocx.webViewLink
            )
        )

        // 2. Upload official Court Order PDF if requested and available
        if (includeOrderPdf && targetOrder != null) {
            val cachedPdf = fetchOrderPdfBytesForView(context, record, targetOrder).getOrNull()
            if (cachedPdf != null && cachedPdf.bytes.isNotEmpty()) {
                val uploadedPdf = driveClient.uploadMultipartFile(
                    accessToken = accessToken,
                    parentFolderId = caseFolder.id,
                    fileName = cachedPdf.fileName,
                    mimeType = MIME_PDF,
                    bytes = cachedPdf.bytes
                )
                uploadedFiles.add(
                    AiDriveUploadedFile(
                        fileName = uploadedPdf.name,
                        badge = if (cachedPdf.isOfficialPdf) "Official PDF" else "Order PDF",
                        webViewLink = uploadedPdf.webViewLink
                    )
                )
            }
        }

        return AiDriveUploadCard(
            folderName = caseFolder.name,
            folderPath = "${rootFolder.name} / ${caseFolder.name}",
            folderWebUrl = caseFolder.webViewLink,
            uploadedFiles = uploadedFiles,
            wasFolderRenamed = folderResult.wasRenamed,
            previousFolderName = folderResult.previousName ?: renameFromFolderName.takeIf { folderResult.wasRenamed }
        )
    }

    private suspend fun uploadSavedCaseToDriveSuspend(
        accessToken: String,
        savedCase: SavedCase,
        folderTitle: String,
        renameFromFolderName: String?
    ): AiDriveUploadCard {
        val folderResult = driveClient.ensureCaseFolder(
            accessToken = accessToken,
            caseTitleFolderName = folderTitle,
            renameExistingFolderName = renameFromFolderName,
            alternateExistingNames = listOfNotNull(
                savedCase.caseNumber.takeIf { it.isNotBlank() },
                savedCase.cnrNumber?.takeIf { it.isNotBlank() }
            )
        )
        val rootFolder = folderResult.rootFolder
        val caseFolder = folderResult.caseFolder
        val docxBytes = withContext(Dispatchers.Default) {
            CaseDocxBuilder.buildSavedCaseDocx(savedCase)
        }
        val safeBase = folderTitle
            .replace(Regex("[^A-Za-z0-9._\\- ]"), "")
            .replace(Regex("\\s+"), "_")
            .take(55)
            .ifBlank { "Case_Details" }
        val uploadedDocx = driveClient.uploadMultipartFile(
            accessToken = accessToken,
            parentFolderId = caseFolder.id,
            fileName = "${safeBase}_Details.docx",
            mimeType = MIME_DOCX,
            bytes = docxBytes
        )
        return AiDriveUploadCard(
            folderName = caseFolder.name,
            folderPath = "${rootFolder.name} / ${caseFolder.name}",
            folderWebUrl = caseFolder.webViewLink,
            uploadedFiles = listOf(
                AiDriveUploadedFile(
                    fileName = uploadedDocx.name,
                    badge = "DOCX",
                    webViewLink = uploadedDocx.webViewLink
                )
            ),
            wasFolderRenamed = folderResult.wasRenamed,
            previousFolderName = folderResult.previousName ?: renameFromFolderName.takeIf { folderResult.wasRenamed }
        )
    }

    private suspend fun uploadAttachmentsToDriveSuspend(
        accessToken: String,
        attachments: List<LoadedAiAttachment>,
        folderTitle: String,
        aiSummaryText: String?,
        createSummaryDocx: Boolean
    ): AiDriveUploadCard {
        val folderResult = driveClient.ensureCaseFolder(
            accessToken = accessToken,
            caseTitleFolderName = folderTitle
        )
        val rootFolder = folderResult.rootFolder
        val caseFolder = folderResult.caseFolder
        val uploadedFiles = mutableListOf<AiDriveUploadedFile>()
        attachments.forEach { loaded ->
            if (loaded.rawBytes.isNotEmpty()) {
                val uploaded = driveClient.uploadMultipartFile(
                    accessToken = accessToken,
                    parentFolderId = caseFolder.id,
                    fileName = loaded.meta.displayName,
                    mimeType = loaded.meta.mimeType,
                    bytes = loaded.rawBytes
                )
                uploadedFiles.add(
                    AiDriveUploadedFile(
                        fileName = uploaded.name,
                        badge = loaded.meta.kind.badge,
                        webViewLink = uploaded.webViewLink
                    )
                )
            }
        }
        if (createSummaryDocx && !aiSummaryText.isNullOrBlank()) {
            val docxBytes = withContext(Dispatchers.Default) {
                CaseDocxBuilder.buildGeneralReportDocx(
                    title = folderTitle,
                    subtitle = "AI Analysis Report",
                    bodyText = aiSummaryText,
                    attachmentNames = attachments.map { it.meta.displayName }
                )
            }
            val safeBase = folderTitle
                .replace(Regex("[^A-Za-z0-9._\\- ]"), "")
                .replace(Regex("\\s+"), "_")
                .take(45)
                .ifBlank { "Document" }
            val uploadedDocx = driveClient.uploadMultipartFile(
                accessToken = accessToken,
                parentFolderId = caseFolder.id,
                fileName = "${safeBase}_AI_Summary.docx",
                mimeType = MIME_DOCX,
                bytes = docxBytes
            )
            uploadedFiles.add(
                AiDriveUploadedFile(
                    fileName = uploadedDocx.name,
                    badge = "DOCX",
                    webViewLink = uploadedDocx.webViewLink
                )
            )
        }
        return AiDriveUploadCard(
            folderName = caseFolder.name,
            folderPath = "${rootFolder.name} / ${caseFolder.name}",
            folderWebUrl = caseFolder.webViewLink,
            uploadedFiles = uploadedFiles
        )
    }

    // --- Calendar Court Holidays (Firestore Synced + Hearing Conflict Detection) ---

    fun markCalendarHoliday(
        dateIso: String,
        reason: String,
        courtScope: String? = null
    ) {
        val cleanDate = parseFlexibleIsoDate(dateIso)
        if (cleanDate == null) {
            showMessage("Please enter a valid holiday date.")
            return
        }
        val cleanReason = reason.trim().take(200)
        if (cleanReason.isBlank()) {
            showMessage("Please provide a holiday reason.")
            return
        }
        viewModelScope.launch {
            val res = repository.upsertHoliday(currentUserId, cleanDate, cleanReason, courtScope)
            if (res.isSuccess) {
                val conflicts = currentCasesList().filter { it.nextHearingDate == cleanDate }
                if (conflicts.isNotEmpty()) {
                    showMessage("Marked $cleanDate as holiday ($cleanReason). Warning: ${conflicts.size} case(s) scheduled on this date!")
                } else {
                    showMessage("Marked $cleanDate as Court Holiday: $cleanReason")
                }
            } else {
                showMessage("Could not save holiday: ${res.exceptionOrNull()?.localizedMessage ?: "error"}")
            }
        }
    }

    fun removeCalendarHoliday(dateIso: String) {
        val cleanDate = parseFlexibleIsoDate(dateIso) ?: return
        viewModelScope.launch {
            val res = repository.deleteHoliday(currentUserId, cleanDate)
            if (res.isSuccess) {
                showMessage("Removed Court Holiday on $cleanDate.")
            } else {
                showMessage("Could not remove holiday: ${res.exceptionOrNull()?.localizedMessage ?: "error"}")
            }
        }
    }

    // --- Custom Calendar Reminders (Local-First + Optional Cloud Sync) ---

    private fun startRealtimeChatSync() {
        realtimeChatSyncJob?.cancel()
        realtimeChatSyncJob = viewModelScope.launch(Dispatchers.IO) {
            var retryDelayMs = 2_500L
            while (true) {
                try {
                    repository.observeChatSessions(currentUserId).collect { cloudSessions ->
                        retryDelayMs = 2_500L
                        mergeAndSyncCloudChatSessions(cloudSessions)
                    }
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Realtime chat sync interrupted (${e.message}); retrying in ${retryDelayMs}ms")
                    delay(retryDelayMs)
                    retryDelayMs = (retryDelayMs * 2L).coerceAtMost(30_000L)
                }
            }
        }
    }

    private suspend fun mergeAndSyncCloudChatSessions(cloudSessions: List<AiChatSession>) {
        val filteredCloud = cloudSessions.filterNot { it.id in deletedChatSessionIds }
        val (cloudVehicle, cloudCourt) = filteredCloud.partition { CasesRepository.isVehicleChatSessionId(it.id) }

        val st = _uiState.value
        val localCourt = st.chatSessions.filterNot { it.id in deletedChatSessionIds }
        val localVehicle = st.vehicleChatSessions
            .map { s ->
                val cloudId = CasesRepository.toCloudVehicleChatSessionId(s.id)
                if (cloudId == s.id) s else s.copy(id = cloudId)
            }
            .filterNot { it.id in deletedChatSessionIds }

        val mergedCourt = mergeChatSessionLists(local = localCourt, cloud = cloudCourt)
        val mergedVehicle = mergeChatSessionLists(local = localVehicle, cloud = cloudVehicle)

        localUserDataStore?.saveChatSessions(currentUserId, mergedCourt)
        localUserDataStore?.saveVehicleChatSessions(currentUserId, mergedVehicle)

        _uiState.update { current ->
            current.copy(
                chatSessions = mergedCourt,
                vehicleChatSessions = mergedVehicle
            )
        }

        // Push any local-only or newer local sessions up to Firestore so reinstalls/other devices get them too
        val cloudById = filteredCloud.associateBy { it.id }
        val toPush = buildList {
            mergedCourt.forEach { localItem ->
                val remote = cloudById[localItem.id]
                if (localItem.messages.any { it.id != "welcome" } &&
                    (remote == null || localItem.updatedAtMillis > remote.updatedAtMillis || localItem.messages.size > remote.messages.size)
                ) {
                    add(localItem)
                }
            }
            mergedVehicle.forEach { localItem ->
                val remote = cloudById[localItem.id]
                if (localItem.messages.any { it.isUser } &&
                    (remote == null || localItem.updatedAtMillis > remote.updatedAtMillis || localItem.messages.size > remote.messages.size)
                ) {
                    add(localItem)
                }
            }
        }
        toPush.take(25).forEach { session ->
            repository.upsertChatSessionInCloud(currentUserId, session)
        }
    }

    private fun mergeChatSessionLists(
        local: List<AiChatSession>,
        cloud: List<AiChatSession>
    ): List<AiChatSession> {
        val map = linkedMapOf<String, AiChatSession>()
        local.forEach { map[it.id] = it }
        cloud.forEach { remote ->
            val existing = map[remote.id]
            val shouldUseRemote = when {
                existing == null -> true
                remote.updatedAtMillis > existing.updatedAtMillis -> true
                remote.updatedAtMillis == existing.updatedAtMillis && remote.messages.size > existing.messages.size -> true
                existing.messages.isEmpty() && remote.messages.isNotEmpty() -> true
                else -> false
            }
            if (shouldUseRemote) {
                map[remote.id] = remote
            }
        }
        return map.values.sortedByDescending { it.updatedAtMillis }
    }

    private fun pushUnsyncedChatsToCloud() {
        viewModelScope.launch(Dispatchers.IO) {
            val st = _uiState.value
            st.chatSessions.take(20).forEach { session ->
                if (session.messages.any { it.id != "welcome" }) {
                    repository.upsertChatSessionInCloud(currentUserId, session)
                }
            }
            st.vehicleChatSessions.take(20).forEach { session ->
                if (session.messages.any { it.isUser }) {
                    val cloudSession = session.copy(id = CasesRepository.toCloudVehicleChatSessionId(session.id))
                    repository.upsertChatSessionInCloud(currentUserId, cloudSession)
                }
            }
        }
    }

    private fun syncRemindersAndChatsFromCloudBestEffort() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.fetchRemindersFromCloud(currentUserId).onSuccess { cloudReminders ->
                if (cloudReminders.isNotEmpty()) {
                    val mergedMap = linkedMapOf<String, CalendarReminder>()
                    _uiState.value.reminders.forEach { mergedMap[it.id] = it }
                    cloudReminders.forEach { cloud ->
                        val existing = mergedMap[cloud.id]
                        if (existing == null || cloud.updatedAtMillis > existing.updatedAtMillis) {
                            mergedMap[cloud.id] = cloud
                        }
                    }
                    val merged = mergedMap.values.sortedWith(
                        compareBy<CalendarReminder>({ it.dateIso }, { it.timeText }, { it.createdAtMillis })
                    )
                    localUserDataStore?.saveReminders(currentUserId, merged)
                    appContext?.let { ReminderAlarmScheduler.rescheduleAllReminders(it, merged) }
                    _uiState.update { it.copy(reminders = merged) }
                }
            }
            repository.fetchChatSessionsFromCloud(currentUserId).onSuccess { cloudSessions ->
                mergeAndSyncCloudChatSessions(cloudSessions)
            }
        }
    }

    fun openAddReminderDialog(
        prefillDateIso: String? = null,
        existing: CalendarReminder? = null
    ) {
        _uiState.update {
            it.copy(
                showAddReminderDialog = true,
                addReminderPrefillDate = existing?.dateIso ?: prefillDateIso ?: it.selectedCalendarDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                editingReminder = existing
            )
        }
    }

    fun closeAddReminderDialog() {
        _uiState.update {
            it.copy(
                showAddReminderDialog = false,
                addReminderPrefillDate = null,
                editingReminder = null
            )
        }
    }

    fun saveReminder(
        title: String,
        dateIso: String,
        timeText: String,
        notes: String? = null,
        existingId: String? = null
    ) {
        val cleanTitle = title.trim().take(200)
        if (cleanTitle.isBlank()) {
            showMessage("Please enter a reminder title.")
            return
        }
        val cleanDate = parseFlexibleIsoDate(dateIso)
        if (cleanDate == null) {
            showMessage("Please enter a valid date (YYYY-MM-DD).")
            return
        }
        val cleanTime = normalizeReminderTime24h(timeText)
        val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
        val now = System.currentTimeMillis()
        val existing = existingId?.let { id -> _uiState.value.reminders.firstOrNull { it.id == id } }
        val reminder = if (existing != null) {
            existing.copy(
                title = cleanTitle,
                dateIso = cleanDate,
                timeText = cleanTime,
                notes = cleanNotes,
                updatedAtMillis = now
            )
        } else {
            CalendarReminder(
                id = UUID.randomUUID().toString(),
                userId = currentUserId,
                title = cleanTitle,
                dateIso = cleanDate,
                timeText = cleanTime,
                notes = cleanNotes,
                isCompleted = false,
                completedAtMillis = null,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        }

        val updatedList = (_uiState.value.reminders.filterNot { it.id == reminder.id } + reminder)
            .sortedWith(compareBy<CalendarReminder>({ it.dateIso }, { it.timeText }, { it.createdAtMillis }))

        _uiState.update {
            it.copy(
                reminders = updatedList,
                showAddReminderDialog = false,
                addReminderPrefillDate = null,
                editingReminder = null
            )
        }
        val alarmScheduled = appContext?.let {
            ReminderAlarmScheduler.scheduleReminderAlarm(it, reminder)
        } == true
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveReminders(currentUserId, updatedList)
            repository.upsertReminderInCloud(currentUserId, reminder)
        }
        syncAutoHearingAlarmsAndWidget(currentCasesList(), updatedList, _uiState.value.autoHearingAlarmConfig)
        val verb = if (existing != null) "Updated" else "Added"
        val alarmNote = if (alarmScheduled) " (Alarm set)" else ""
        showMessage("$verb reminder \"$cleanTitle\" for $cleanDate at ${reminder.formattedTime12h}$alarmNote.")
    }

    fun toggleReminderCompleted(reminderId: String, completed: Boolean? = null) {
        val existing = _uiState.value.reminders.firstOrNull { it.id == reminderId } ?: return
        val nextDone = completed ?: !existing.isCompleted
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            isCompleted = nextDone,
            completedAtMillis = if (nextDone) now else null,
            updatedAtMillis = now
        )
        val updatedList = _uiState.value.reminders.map { if (it.id == reminderId) updated else it }
        _uiState.update { it.copy(reminders = updatedList) }
        appContext?.let { ctx ->
            if (nextDone) {
                ReminderAlarmScheduler.cancelReminderAlarm(ctx, reminderId)
            } else {
                ReminderAlarmScheduler.scheduleReminderAlarm(ctx, updated)
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveReminders(currentUserId, updatedList)
            repository.upsertReminderInCloud(currentUserId, updated)
        }
        syncAutoHearingAlarmsAndWidget(currentCasesList(), updatedList, _uiState.value.autoHearingAlarmConfig)
        showMessage(
            if (nextDone) "Completed reminder: ${updated.title}"
            else "Marked reminder pending: ${updated.title}"
        )
    }

    fun deleteReminder(reminderId: String) {
        val existing = _uiState.value.reminders.firstOrNull { it.id == reminderId } ?: return
        val updatedList = _uiState.value.reminders.filterNot { it.id == reminderId }
        _uiState.update { it.copy(reminders = updatedList) }
        appContext?.let { ReminderAlarmScheduler.cancelReminderAlarm(it, reminderId) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveReminders(currentUserId, updatedList)
            repository.deleteReminderInCloud(currentUserId, reminderId)
        }
        syncAutoHearingAlarmsAndWidget(currentCasesList(), updatedList, _uiState.value.autoHearingAlarmConfig)
        showMessage("Deleted reminder: ${existing.title}")
    }

    private fun findReminder(lookup: String): CalendarReminder? {
        val q = lookup.trim()
        if (q.isBlank()) return null
        val list = _uiState.value.reminders
        return list.firstOrNull { it.id.equals(q, ignoreCase = true) }
            ?: list.firstOrNull { it.title.equals(q, ignoreCase = true) }
            ?: list.firstOrNull { it.title.contains(q, ignoreCase = true) }
            ?: list.firstOrNull { (it.notes ?: "").contains(q, ignoreCase = true) }
    }

    // --- Persistent AI Chat History Sessions ---

    private fun defaultWelcomeMessage(): AiChatMessage = AiChatMessage(
        id = "welcome",
        isUser = false,
        text = "Welcome to eCourts AI. Search any Indian court live, attach PDFs, images, or Excel sheets for instant analysis, save formatted case DOCX + official order PDFs to Google Drive, manage custom calendar reminders with checkboxes, or ask about your previous AI chats anytime."
    )

    private fun persistCurrentChatSession(syncToCloud: Boolean = true) {
        val st = _uiState.value
        if (!st.appConfig.autoSaveChatHistory) return
        val meaningfulMessages = st.chatMessages.filter { it.id != "welcome" && !it.isStreaming }
        if (meaningfulMessages.isEmpty()) return

        val firstUserText = meaningfulMessages.firstOrNull { it.isUser }?.text?.trim().orEmpty()
        val lastText = meaningfulMessages.lastOrNull()?.text?.trim().orEmpty()
        val title = firstUserText
            .replace(Regex("\\s+"), " ")
            .take(64)
            .ifBlank { "AI Chat Session" }
        val preview = lastText
            .replace(Regex("\\s+"), " ")
            .take(140)
        val now = System.currentTimeMillis()
        val safeSessionId = CasesRepository.sanitizeCloudSessionId(st.activeChatSessionId)
        val existing = st.chatSessions.firstOrNull { it.id == safeSessionId }
        val session = AiChatSession(
            id = safeSessionId,
            userId = currentUserId,
            title = existing?.title?.takeIf { it.isNotBlank() && it != "New AI Chat" } ?: title,
            preview = preview,
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now,
            messages = st.chatMessages.filterNot { it.isStreaming }
        )
        deletedChatSessionIds.remove(session.id)
        val updatedSessions = (st.chatSessions.filterNot { it.id == session.id } + session)
            .sortedByDescending { it.updatedAtMillis }
        _uiState.update { it.copy(chatSessions = updatedSessions) }
        if (!syncToCloud) {
            localUserDataStore?.saveChatSessions(currentUserId, updatedSessions)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveChatSessions(currentUserId, updatedSessions)
            repository.upsertChatSessionInCloud(currentUserId, session).onFailure { err ->
                Log.w(TAG, "Cloud sync for eCourts chat ${session.id} failed: ${err.message}")
            }
        }
    }

    fun startNewAiChat() {
        persistCurrentChatSession()
        conversationHistory.clear()
        _uiState.update {
            it.copy(
                activeChatSessionId = UUID.randomUUID().toString(),
                chatMessages = listOf(defaultWelcomeMessage()),
                pendingAiLookup = null,
                pendingAiAttachments = emptyList(),
                aiCaptchaInput = "",
                activeTab = AppTab.AI,
                activeDrawerDestination = null,
                activeCaseHistory = null
            )
        }
        showMessage("Started a new AI chat. Previous chat saved in history.")
    }

    fun openChatSession(sessionId: String) {
        val target = _uiState.value.chatSessions.firstOrNull { it.id == sessionId } ?: return
        if (target.id != _uiState.value.activeChatSessionId) {
            persistCurrentChatSession()
        }
        val restoredMessages = if (target.messages.isEmpty()) {
            listOf(defaultWelcomeMessage())
        } else {
            target.messages
        }
        conversationHistory.clear()
        restoredMessages
            .filter { it.id != "welcome" && it.text.isNotBlank() }
            .takeLast(16)
            .forEach { msg ->
                val role = if (msg.isUser) "user" else "model"
                conversationHistory.add(content(role) { text(msg.text.take(2500)) })
            }
        _uiState.update {
            it.copy(
                activeChatSessionId = target.id,
                chatMessages = restoredMessages,
                pendingAiLookup = null,
                pendingAiAttachments = emptyList(),
                aiCaptchaInput = "",
                activeTab = AppTab.AI,
                activeDrawerDestination = null,
                activeCaseHistory = null
            )
        }
    }

    fun deleteChatSession(sessionId: String) {
        deletedChatSessionIds.add(sessionId)
        val st = _uiState.value
        val updatedSessions = st.chatSessions.filterNot { it.id == sessionId }
        val deletingActive = st.activeChatSessionId == sessionId
        if (deletingActive) {
            conversationHistory.clear()
        }
        _uiState.update {
            it.copy(
                chatSessions = updatedSessions,
                activeChatSessionId = if (deletingActive) UUID.randomUUID().toString() else it.activeChatSessionId,
                chatMessages = if (deletingActive) listOf(defaultWelcomeMessage()) else it.chatMessages
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveChatSessions(currentUserId, updatedSessions)
            repository.deleteChatSessionInCloud(currentUserId, sessionId)
        }
        showMessage("Removed chat from history.")
    }

    fun askAiAboutChatSession(session: AiChatSession, context: Context? = null) {
        val prompt = "Summarize my previous chat titled \"${session.title}\" and highlight any key findings, dates, or follow-up actions."
        sendAiPrompt(prompt, context)
    }

    private fun findChatSession(lookup: String): AiChatSession? {
        val q = lookup.trim()
        val sessions = _uiState.value.chatSessions
        if (sessions.isEmpty()) return null
        if (q.isBlank() || q.equals("last", true) || q.equals("latest", true) || q.equals("previous", true)) {
            return sessions.firstOrNull { it.id != _uiState.value.activeChatSessionId } ?: sessions.firstOrNull()
        }
        return sessions.firstOrNull { it.id.equals(q, ignoreCase = true) }
            ?: sessions.firstOrNull { it.title.equals(q, ignoreCase = true) }
            ?: sessions.firstOrNull { it.title.contains(q, ignoreCase = true) }
            ?: sessions.firstOrNull { s ->
                s.preview.contains(q, ignoreCase = true) ||
                    s.messages.any { it.text.contains(q, ignoreCase = true) }
            }
    }

    private fun formatEpochDateTime(millis: Long): String = runCatching {
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"))
    }.getOrDefault("")

    private fun parseFlexibleIsoDate(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isBlank()) return null
        val lower = text.lowercase()
        val today = LocalDate.now()
        if (lower == "today") return today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        if (lower == "tomorrow") return today.plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
        if (lower == "yesterday") return today.minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)

        val formatters = listOf(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("d-M-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy"),
            DateTimeFormatter.ofPattern("d.M.yyyy")
        )
        for (fmt in formatters) {
            val parsed = runCatching { LocalDate.parse(text, fmt) }.getOrNull()
            if (parsed != null) return parsed.format(DateTimeFormatter.ISO_LOCAL_DATE)
        }
        return null
    }

    private fun resolveTargetCaseForDrive(call: AiToolCall): Pair<CaseHistoryRecord?, SavedCase?> {
        val lookup = listOfNotNull(call.cnrNumber, call.caseIdOrNumber, call.caseNumber, call.query, call.title)
            .firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        if (lookup.isNotBlank()) {
            val cached = findCachedHistory(lookup)
                ?: aiFetchedHistoriesByCnr.values.firstOrNull {
                    it.registrationNumber.contains(lookup, true) || it.title.contains(lookup, true)
                }
            if (cached != null) return cached to null
            val saved = findSavedCase(lookup)
            if (saved != null) return null to saved
        }
        val activeHistory = _uiState.value.activeCaseHistory
        if (activeHistory != null) return activeHistory to null
        val latestKey = lastActiveCaseKey
        if (!latestKey.isNullOrBlank()) {
            val cached = findCachedHistory(latestKey)
            if (cached != null) return cached to null
        }
        val mostRecentHistory = aiFetchedHistoriesByCnr.values.lastOrNull()
        if (mostRecentHistory != null) return mostRecentHistory to null
        val firstSaved = currentCasesList().firstOrNull()
        return null to firstSaved
    }

    // --- Full-App AI Command Center ---

    fun sendAiPrompt(rawPrompt: String, context: Context? = null) {
        val rawTrimmed = rawPrompt.trim()
        val pendingMeta = _uiState.value.pendingAiAttachments
        if ((rawTrimmed.isBlank() && pendingMeta.isEmpty()) || _uiState.value.isAiBusy) return

        val prompt = rawTrimmed.ifBlank {
            "Explain and summarize the attached document(s) in simple English."
        }
        val attachedLoaded = pendingMeta.mapNotNull { loadedAttachmentsById[it.id] }
        pendingMeta.forEach { loadedAttachmentsById.remove(it.id) }

        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = prompt,
            attachments = pendingMeta
        )
        val pendingAiId = UUID.randomUUID().toString()
        val thinkingMsg = AiChatMessage(
            id = pendingAiId,
            isUser = false,
            text = if (attachedLoaded.isNotEmpty()) {
                "Reading ${attachedLoaded.size} attached file(s)…"
            } else {
                ""
            },
            isStreaming = true
        )

        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg + thinkingMsg,
                pendingAiAttachments = emptyList(),
                isAiBusy = true
            )
        }
        persistCurrentChatSession()

        triggerAppScriptsForEvent(
            event = ScriptTriggerEvent.ON_AI_PROMPT,
            vars = mapOf("query" to prompt.take(240)),
            context = context ?: appContext
        )

        viewModelScope.launch {
            try {
                // Multimodal Document Analysis path when user attaches PDF / Image / Excel / Word files
                if (attachedLoaded.isNotEmpty()) {
                    lastSentAttachments = attachedLoaded
                    val contextSummary = buildLiveContextSummary()
                    val analysisAction = ExecutedAction(
                        toolName = "analyzeAttachments",
                        label = "Analyzed ${attachedLoaded.size} File(s)",
                        detail = attachedLoaded.joinToString(", ") { it.meta.displayName }
                    )
                    val finalReply = aiController.analyzeAttachmentsAndRespond(
                        userPrompt = prompt,
                        attachments = attachedLoaded,
                        liveContextSummary = contextSummary,
                        onPartialText = { partial ->
                            updateAiMessage(
                                id = pendingAiId,
                                text = partial,
                                actions = listOf(analysisAction),
                                isStreaming = true,
                                isError = false
                            )
                        }
                    ).ifBlank { "I reviewed the attached file(s), but could not extract a response." }

                    lastAiDocumentAnalysisText = finalReply
                    updateAiMessage(
                        id = pendingAiId,
                        text = finalReply,
                        actions = listOf(analysisAction),
                        isStreaming = false,
                        isError = false
                    )
                    _uiState.update { it.copy(lastAiErrorRaw = null) }
                    conversationHistory.add(
                        content("user") {
                            text("$prompt [Attached: ${attachedLoaded.joinToString(", ") { it.meta.displayName }}]")
                        }
                    )
                    conversationHistory.add(content("model") { text(finalReply) })
                    if (conversationHistory.size > 16) {
                        conversationHistory.subList(0, conversationHistory.size - 16).clear()
                    }

                    // Only auto-upload to Google Drive when the user explicitly requests Google Drive
                    val wantsDriveSave = context != null && Regex(
                        "\\b(google\\s+drive|to\\s+drive|in\\s+drive|into\\s+drive|save\\s+to\\s+drive|upload\\s+to\\s+drive)\\b",
                        RegexOption.IGNORE_CASE
                    ).containsMatchIn(prompt)
                    if (wantsDriveSave) {
                        val activeRecord = _uiState.value.activeCaseHistory
                            ?: lastActiveCaseKey?.let { findCachedHistory(it) }
                        val targetFolder = activeRecord?.let { resolveCleanCaseTitle(it) }
                            ?: attachedLoaded.first().meta.displayName.substringBeforeLast('.').ifBlank { "Uploaded Documents" }
                        val driveMsgId = UUID.randomUUID().toString()
                        _uiState.update { st ->
                            st.copy(
                                chatMessages = st.chatMessages + AiChatMessage(
                                    id = driveMsgId,
                                    isUser = false,
                                    text = "Uploading attached file(s) & AI summary DOCX to Google Drive ($DEFAULT_DRIVE_ROOT_FOLDER / $targetFolder)…",
                                    isStreaming = true
                                )
                            )
                        }
                        val jobKey = registerPendingArchiveJob(
                            PendingArchiveJob.AttachmentsJob(
                                attachments = attachedLoaded,
                                folderTitle = targetFolder,
                                aiSummaryText = finalReply,
                                createSummaryDocx = true,
                                messageIdForCard = driveMsgId
                            )
                        )
                        runWithDriveToken(
                            context = context,
                            actionLabel = "Save uploaded files to Google Drive",
                            onError = { err, is403 ->
                                handleDriveArchiveFailure(
                                    messageIdForCard = driveMsgId,
                                    folderTitle = targetFolder,
                                    errorMessage = err,
                                    is403Block = is403,
                                    jobKey = jobKey
                                )
                            }
                        ) { token ->
                            val card = uploadAttachmentsToDriveSuspend(
                                accessToken = token,
                                attachments = attachedLoaded,
                                folderTitle = targetFolder,
                                aiSummaryText = finalReply,
                                createSummaryDocx = true
                            )
                            _uiState.update { st ->
                                st.copy(
                                    driveState = st.driveState.copy(
                                        isConnected = true,
                                        lastSyncSummary = "Saved ${card.uploadedFiles.size} file(s) to ${card.folderPath}"
                                    )
                                )
                            }
                            updateAiMessage(
                                id = driveMsgId,
                                text = "Uploaded ${card.uploadedFiles.size} file(s) to Google Drive folder **${card.folderPath}**.",
                                actions = listOf(
                                    ExecutedAction("saveAttachmentToGoogleDrive", "Saved to Google Drive", card.folderPath)
                                ),
                                isStreaming = false,
                                isError = false,
                                driveCard = card
                            )
                        }
                    }
                    return@launch
                }

                // Direct instant shortcut when user provides a 16-char CNR number
                val cnrInPrompt = Regex("\\b[A-Za-z]{4}[0-9A-Za-z]{12}\\b").find(prompt)?.value?.uppercase()
                val wantsCnrLookup = cnrInPrompt != null && !prompt.contains("drive", ignoreCase = true) && (
                    prompt.trim().equals(cnrInPrompt, ignoreCase = true) ||
                        prompt.contains("order", ignoreCase = true) ||
                        prompt.contains("copy", ignoreCase = true) ||
                        prompt.contains("pdf", ignoreCase = true) ||
                        prompt.contains("explain", ignoreCase = true) ||
                        prompt.contains("detail", ignoreCase = true) ||
                        prompt.contains("status", ignoreCase = true) ||
                        prompt.contains("case", ignoreCase = true) ||
                        prompt.contains("cnr", ignoreCase = true) ||
                        prompt.contains("find", ignoreCase = true) ||
                        prompt.contains("search", ignoreCase = true) ||
                        prompt.contains("check", ignoreCase = true)
                    )

                if (wantsCnrLookup) {
                    val directCall = AiToolCall(
                        functionName = "lookupCaseAndOrderInChat",
                        searchMode = CaseSearchMode.CNR_NUMBER.name,
                        cnrNumber = cnrInPrompt,
                        query = prompt,
                        wantsOrder = true,
                        courtTier = when {
                            cnrInPrompt.startsWith("SCIN", ignoreCase = true) ||
                                prompt.contains("supreme court", ignoreCase = true) -> CourtTier.SUPREME_COURT.name
                            prompt.contains("high court", ignoreCase = true) -> CourtTier.HIGH_COURT.name
                            else -> CourtTier.DISTRICT_COURT.name
                        }
                    )
                    val (actionBadge, reportLine) = executeAiToolCall(directCall, pendingAiId, prompt, context)
                    updateAiMessage(
                        id = pendingAiId,
                        text = reportLine,
                        actions = listOf(actionBadge),
                        isStreaming = false,
                        isError = false
                    )
                    _uiState.update { it.copy(lastAiErrorRaw = null) }
                    conversationHistory.add(content("user") { text(prompt) })
                    conversationHistory.add(content("model") { text(reportLine) })
                    return@launch
                }

                // Direct instant shortcut when user sends a composite Case Number like "MACP/289/2025" or "details of MACP/289/2025"
                val compositeDirectMatch = Regex("\\b([A-Za-z][A-Za-z0-9._-]{1,12})\\s*[/\\-]\\s*(\\d{1,7})\\s*[/\\-]\\s*(19\\d{2}|20\\d{2})\\b")
                    .find(prompt)
                val isBareOrLookupCaseNumber = compositeDirectMatch != null &&
                    !isLegalDraftingPrompt(prompt) &&
                    !prompt.contains("drive", ignoreCase = true) &&
                    !prompt.contains("reminder", ignoreCase = true) &&
                    !prompt.contains("add to my cases", ignoreCase = true) &&
                    !prompt.contains("save case", ignoreCase = true) &&
                    !prompt.contains("delete", ignoreCase = true) &&
                    (prompt.trim().length <= 28 ||
                        prompt.contains("detail", ignoreCase = true) ||
                        prompt.contains("order", ignoreCase = true) ||
                        prompt.contains("status", ignoreCase = true) ||
                        prompt.contains("search", ignoreCase = true) ||
                        prompt.contains("find", ignoreCase = true) ||
                        prompt.contains("check", ignoreCase = true) ||
                        prompt.contains("get", ignoreCase = true) ||
                        prompt.contains("show", ignoreCase = true))

                if (isBareOrLookupCaseNumber) {
                    val directCaseCall = AiToolCall(
                        functionName = "lookupCaseAndOrderInChat",
                        searchMode = CaseSearchMode.CASE_NUMBER.name,
                        caseType = compositeDirectMatch.groupValues[1].uppercase(),
                        caseNumber = compositeDirectMatch.groupValues[2],
                        year = compositeDirectMatch.groupValues[3],
                        query = prompt,
                        wantsOrder = true,
                        courtTier = when {
                            prompt.contains("supreme court", ignoreCase = true) ||
                                compositeDirectMatch.groupValues[1].uppercase().startsWith("SLP") -> CourtTier.SUPREME_COURT.name
                            prompt.contains("high court", ignoreCase = true) -> CourtTier.HIGH_COURT.name
                            else -> _uiState.value.courtTier.name
                        }
                    )
                    val (actionBadge, reportLine) = executeAiToolCall(directCaseCall, pendingAiId, prompt, context)
                    updateAiMessage(
                        id = pendingAiId,
                        text = reportLine,
                        actions = listOf(actionBadge),
                        isStreaming = false,
                        isError = false
                    )
                    _uiState.update { it.copy(lastAiErrorRaw = null) }
                    conversationHistory.add(content("user") { text(prompt) })
                    conversationHistory.add(content("model") { text(reportLine) })
                    return@launch
                }

                val aiStartMs = System.currentTimeMillis()
                val contextSummary = buildLiveContextSummary()

                // Direct non-JSON streaming path for legal applications, samples, petitions, notices, and drafting prompts
                if (isLegalDraftingPrompt(prompt)) {
                    updateAiMessage(
                        id = pendingAiId,
                        text = "Drafting your complete legal application…",
                        actions = emptyList(),
                        isStreaming = true,
                        isError = false
                    )
                    val drafted = aiController.streamFullLegalResponse(
                        userPrompt = prompt,
                        liveContextSummary = contextSummary,
                        recentHistory = conversationHistory.takeLast(8),
                        onPartialText = { partial ->
                            if (_uiState.value.appConfig.streamingResponsesEnabled) {
                                updateAiMessage(
                                    id = pendingAiId,
                                    text = partial,
                                    actions = emptyList(),
                                    isStreaming = true,
                                    isError = false
                                )
                            }
                        }
                    ).ifBlank { "Unable to draft the document right now. Please try again." }

                    updateAiMessage(
                        id = pendingAiId,
                        text = drafted,
                        actions = emptyList(),
                        isStreaming = false,
                        isError = false
                    )
                    _uiState.update {
                        it.copy(
                            lastAiErrorRaw = null,
                            debugTelemetry = it.debugTelemetry.copy(
                                lastAiLatencyMs = (System.currentTimeMillis() - aiStartMs).coerceAtLeast(1L),
                                lastEventLabel = "Gemini Draft Complete"
                            )
                        )
                    }
                    conversationHistory.add(content("user") { text(prompt) })
                    conversationHistory.add(content("model") { text(drafted.take(3500)) })
                    if (conversationHistory.size > 16) {
                        conversationHistory.subList(0, conversationHistory.size - 16).clear()
                    }
                    triggerAppScriptsForEvent(
                        event = ScriptTriggerEvent.ON_AFTER_AI_RESPONSE,
                        vars = mapOf("prompt" to prompt, "last_response" to drafted.take(400)),
                        context = context ?: appContext
                    )
                    return@launch
                }

                val plan = aiController.planActions(
                    userPrompt = prompt,
                    liveContextSummary = contextSummary,
                    recentHistory = conversationHistory.takeLast(8)
                )

                val executedActions = mutableListOf<ExecutedAction>()
                val executionLog = StringBuilder()
                var triggeredInlineLookup = false
                var triggeredAsyncDriveFlow = false

                for (call in plan.toolCalls) {
                    val (actionBadge, reportLine) = executeAiToolCall(call, pendingAiId, prompt, context)
                    if (call.functionName == "fetchAndExplainOrder" || call.functionName == "lookupCaseAndOrderInChat") {
                        triggeredInlineLookup = true
                    }
                    if (call.functionName in setOf("saveCaseToGoogleDrive", "renameDriveFolder", "saveAttachmentToGoogleDrive")) {
                        triggeredAsyncDriveFlow = true
                    }
                    executedActions.add(actionBadge)
                    executionLog.appendLine(reportLine)
                }

                if (triggeredAsyncDriveFlow) {
                    // Drive flow updates pendingAiId directly once token/upload completes
                    conversationHistory.add(content("user") { text(prompt) })
                    conversationHistory.add(content("model") { text(executionLog.toString().trim().ifBlank { plan.assistantMessage }) })
                    return@launch
                }

                val hasDataHeavyTools = !triggeredInlineLookup && plan.toolCalls.any {
                    it.functionName in setOf(
                        "searchCaseStatus",
                        "fetchCauseList",
                        "getMyCases",
                        "locateCourtComplex",
                        "addCaseToMyCases",
                        "updateCaseDetails",
                        "deleteCaseFromMyCases",
                        "openCaseHistory",
                        "countCasesOnDate",
                        "markCalendarHoliday",
                        "removeCalendarHoliday",
                        "listCalendarHolidays",
                        "addReminder",
                        "listReminders",
                        "toggleReminderComplete",
                        "updateReminder",
                        "deleteReminder",
                        "listChatHistory",
                        "readChatSession",
                        "openChatSession",
                        "startNewChat"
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
                } else if (triggeredInlineLookup) {
                    executionLog.toString().trim().ifBlank { plan.assistantMessage }
                } else if (plan.toolCalls.isEmpty() && isIncompleteDraftStub(plan.assistantMessage)) {
                    // Safety net: if JSON planner emitted only an intro sentence ("Here is a sample draft...") without the body, stream the complete document!
                    updateAiMessage(
                        id = pendingAiId,
                        text = plan.assistantMessage + "\n\nGenerating full formatted document…",
                        actions = emptyList(),
                        isStreaming = true,
                        isError = false
                    )
                    val expanded = aiController.streamFullLegalResponse(
                        userPrompt = prompt,
                        liveContextSummary = contextSummary,
                        recentHistory = conversationHistory.takeLast(8),
                        onPartialText = { partial ->
                            updateAiMessage(
                                id = pendingAiId,
                                text = partial,
                                actions = emptyList(),
                                isStreaming = true,
                                isError = false
                            )
                        }
                    )
                    expanded.ifBlank { plan.assistantMessage }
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
                _uiState.update {
                    it.copy(
                        lastAiErrorRaw = null,
                        debugTelemetry = it.debugTelemetry.copy(
                            lastAiLatencyMs = (System.currentTimeMillis() - aiStartMs).coerceAtLeast(1L),
                            lastEventLabel = if (executedActions.isNotEmpty()) {
                                "AI Tools: ${executedActions.joinToString(",") { a -> a.toolName }.take(28)}"
                            } else {
                                "Gemini Brain Reply"
                            }
                        )
                    )
                }

                conversationHistory.add(content("user") { text(prompt) })
                conversationHistory.add(content("model") { text(finalReply.take(3500)) })
                if (conversationHistory.size > 16) {
                    conversationHistory.subList(0, conversationHistory.size - 16).clear()
                }
                triggerAppScriptsForEvent(
                    event = ScriptTriggerEvent.ON_AFTER_AI_RESPONSE,
                    vars = mapOf("prompt" to prompt, "last_response" to finalReply.take(400)),
                    context = context ?: appContext
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI command timed out after fallback attempt", e)
                val raw = "${e.javaClass.simpleName}: ${e.localizedMessage ?: "timeout"}"
                _uiState.update { it.copy(lastAiErrorRaw = raw) }
                updateAiMessage(
                    id = pendingAiId,
                    text = "AI request timed out while contacting Gemini. Please check your connection and try again.",
                    actions = emptyList(),
                    isStreaming = false,
                    isError = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI command failed", e)
                val raw = "${e.javaClass.simpleName}: ${e.localizedMessage ?: e.toString()}"
                _uiState.update { it.copy(lastAiErrorRaw = raw) }
                val friendlyText = if (raw.contains("too many attempts", ignoreCase = true)) {
                    "Firebase App Check rate-limit active on this device ($raw). Open the Diagnostics icon above for exact status & one-step reset."
                } else {
                    "AI Error: ${e.localizedMessage ?: e.javaClass.simpleName}"
                }
                updateAiMessage(
                    id = pendingAiId,
                    text = friendlyText,
                    actions = emptyList(),
                    isStreaming = false,
                    isError = true
                )
            } finally {
                _uiState.update { it.copy(isAiBusy = false) }
                persistCurrentChatSession()
            }
        }
    }

    private fun updateAiMessage(
        id: String,
        text: String,
        actions: List<ExecutedAction>,
        isStreaming: Boolean,
        isError: Boolean,
        orderCard: AiOrderExplanationCard? = null,
        searchResultsCard: AiCaseSearchResultsCard? = null,
        driveCard: AiDriveUploadCard? = null
    ) {
        _uiState.update { st ->
            st.copy(
                chatMessages = st.chatMessages.map { msg ->
                    if (msg.id == id) {
                        msg.copy(
                            text = text,
                            actions = actions,
                            isStreaming = isStreaming,
                            isError = isError,
                            orderCard = orderCard ?: msg.orderCard,
                            searchResultsCard = searchResultsCard ?: msg.searchResultsCard,
                            driveCard = driveCard ?: msg.driveCard
                        )
                    } else msg
                }
            )
        }
    }

    fun updateAiChatMessageText(messageId: String, updatedText: String) {
        val cleaned = updatedText.trim()
        if (cleaned.isBlank()) return
        _uiState.update { st ->
            st.copy(
                chatMessages = st.chatMessages.map { msg ->
                    if (msg.id == messageId) msg.copy(text = cleaned) else msg
                }
            )
        }
        persistCurrentChatSession()
    }

    private fun buildLiveContextSummary(): String {
        val st = _uiState.value
        val cases = currentCasesList()
        val holidays = holidaysState.value
        val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val todaysCases = cases.filter { it.nextHearingDate == todayIso }
        val caseListBrief = cases.take(40).joinToString("\n") { c ->
            "- [${c.id}] ${c.caseNumber} | ${c.title} | ${c.courtTier} | ${c.state}/${c.district} | Status=${c.status} | NextHearing=${c.nextHearingDate ?: "Undated"} | Stage=${c.stage ?: "-"}"
        }.ifBlank { "No saved cases yet." }

        val holidaysBrief = holidays.take(30).joinToString("\n") { h ->
            "- ${h.dateIso}: ${h.reason}${h.courtScope?.let { " ($it)" } ?: ""}"
        }.ifBlank { "No court holidays marked yet." }

        val reminders = st.reminders
        val pendingRemindersCount = reminders.count { !it.isCompleted }
        val remindersBrief = reminders.take(35).joinToString("\n") { r ->
            val stateLabel = if (r.isCompleted) "COMPLETED" else "PENDING"
            "- [${r.id}] [$stateLabel] ${r.dateIso} ${r.formattedTime12h} | ${r.title}${r.notes?.let { " | Notes: $it" } ?: ""}"
        }.ifBlank { "No custom reminders created yet." }

        val pastChatsBrief = st.chatSessions.take(15).joinToString("\n") { s ->
            val activeTag = if (s.id == st.activeChatSessionId) " (CURRENT)" else ""
            "- [${s.id}]$activeTag \"${s.title}\" (${formatEpochDateTime(s.updatedAtMillis)}, ${s.totalMessageCount} msgs) — ${s.preview.take(90)}"
        }.ifBlank { "No previous chat sessions saved yet." }

        val cachedCasesBrief = aiFetchedHistoriesByCnr.values.distinctBy { it.cnrNumber.ifBlank { it.registrationNumber } }
            .takeLast(6)
            .joinToString("\n") { rec ->
                "- ${rec.registrationNumber} | Title=${resolveCleanCaseTitle(rec)} | CNR=${rec.cnrNumber} | Orders=${rec.interimOrders.size} | Next=${rec.nextHearingDate}"
            }.ifBlank { "None fetched in this session yet." }

        val liveCauseListBrief = if (st.causeListResults.isNotEmpty()) {
            st.causeListResults.take(25).joinToString("\n") { e ->
                "- #${e.serialNo} ${e.caseNumber} (${e.stageGroup}) | ${e.title.replace("\n", " ")} | Adv: ${e.advocate.replace("\n", ", ")}"
            }
        } else {
            "None fetched yet (requires live eCourts CAPTCHA submission)."
        }

        val liveSearchBrief = if (st.caseStatusResults.isNotEmpty()) {
            st.caseStatusResults.take(15).joinToString("\n") { r ->
                "- ${r.caseNumber} | ${r.title.replace("\n", " ")} | CNR=${r.cnrNumber} | Court=${r.courtHall}"
            }
        } else {
            "None fetched yet."
        }

        val activeMemoriesBrief = if (st.appConfig.adaptiveMemoryEnabled) {
            st.aiMemories.filter { it.isActive }.take(25).joinToString("\n") { m ->
                val pinMark = if (m.isPinned) "[PINNED] " else ""
                "- $pinMark[${m.category.label}] ${m.title}: ${m.content}"
            }.ifBlank { "No custom memories stored yet. Call rememberFact whenever the user shares preferences or asks you to remember anything." }
        } else {
            "Adaptive Memory is currently paused by user setting."
        }

        val activePromptHooksBrief = if (st.appConfig.appScriptsEngineEnabled) {
            st.appScripts
                .filter {
                    it.enabled &&
                        (it.trigger == ScriptTriggerEvent.ON_BEFORE_AI_PROMPT || it.trigger == ScriptTriggerEvent.ON_AI_PROMPT) &&
                        ExtensionPermission.AI_REQUEST in it.grantedPermissions
                }
                .flatMap { s ->
                    s.actions.filter { it.type == ScriptActionType.APPEND_PROMPT_INSTRUCTION }
                        .map { "- [${s.name}]: ${it.param1}" }
                }
                .joinToString("\n")
                .ifBlank { "None active." }
        } else {
            "Scripts Engine disabled."
        }

        val scriptsSummaryBrief = st.appScripts.take(15).joinToString("\n") { s ->
            val stateTag = if (s.enabled) "ON" else "OFF"
            "- [$stateTag] ${s.name} (Trigger=${s.trigger.name}, Runs=${s.runCount}): ${s.description.take(90)}"
        }.ifBlank { "No app scripts installed." }

        return """
            Current Date: $todayIso
            Active Court Tier: ${st.courtTier.name}
            Active Tab: ${st.activeTab.name}
            Full Gemini Brain Mode: ${st.appConfig.fullGeminiBrainMode}
            [ACTIVE AI PERSONA]: ${st.appConfig.aiPersonaStyle.label} — ${st.appConfig.aiPersonaStyle.systemDirective}
            [GEMINI BRAIN ADAPTIVE MEMORY] (${st.aiMemories.count { it.isActive }} active):
            $activeMemoriesBrief
            [ACTIVE PROMPT HOOK SCRIPTS (OBEY THESE AUTOMATICALLY)]:
            $activePromptHooksBrief
            [INSTALLED APP SCRIPTS & EXTENSIONS] (${st.appScripts.size} total, Engine=${st.appConfig.appScriptsEngineEnabled}):
            $scriptsSummaryBrief
            Google Drive Connected: ${st.driveState.isConnected} (Root Folder: ${st.driveState.rootFolderName})
            Live Synced Jurisdiction: ${st.selectedState.ifBlank { "Syncing…" }} / ${st.selectedDistrict.ifBlank { "-" }} / ${st.selectedComplex.ifBlank { "-" }}
            Selected Cause List Court: ${st.selectedCourtHall.ifBlank { "-" }} (Date: ${st.causeListDateIso})
            Recently Viewed Live Cases (ready for Google Drive DOCX + Order PDF export):
            $cachedCasesBrief
            Saved Cases Count: ${cases.size} (Today's Hearings: ${todaysCases.size})
            Saved Cases:
            $caseListBrief
            Custom Calendar Reminders (${reminders.size} total, $pendingRemindersCount pending):
            $remindersBrief
            Previous AI Chat History Sessions (${st.chatSessions.size} saved):
            $pastChatsBrief
            Marked Court Holidays (${holidays.size}):
            $holidaysBrief
            Currently Loaded Live Cause List (${st.causeListResults.size} total):
            $liveCauseListBrief
            Currently Loaded Live Case Status Results (${st.caseStatusResults.size} total):
            $liveSearchBrief
        """.trimIndent()
    }

    private suspend fun prepareAiCaseLookupInChat(
        call: AiToolCall,
        pendingMessageId: String,
        userPrompt: String = ""
    ): Pair<ExecutedAction, String> {
        val st = _uiState.value
        val cnrRegex = Regex("\\b[A-Za-z]{4}[0-9A-Za-z]{12}\\b")
        val cnrCandidate = listOfNotNull(call.cnrNumber, call.caseNumber, call.caseIdOrNumber, call.query, userPrompt)
            .firstNotNullOfOrNull { cnrRegex.find(it)?.value }
            ?.uppercase()

        // Deterministic extraction of composite patterns like "MACP/1611/2025", "CS/42/2024", "CRM-M-123-2025", or "MACP 1611 2025"
        val nonCaseTypeWords = setOf(
            "case", "filing", "fir", "order", "orders", "year", "number", "no", "for", "of", "by",
            "in", "on", "from", "under", "section", "act", "party", "name", "court", "find", "search",
            "check", "get", "show", "explain", "pending", "disposed", "both", "status", "details"
        )
        val compositeSlashRegex = Regex("\\b([A-Za-z][A-Za-z0-9._-]{0,12})\\s*[/\\-]\\s*(\\d{1,7})\\s*[/\\-]\\s*(19\\d{2}|20\\d{2})\\b")
        val compositeSpaceRegex = Regex("\\b([A-Za-z]{2,12}(?:-[A-Za-z0-9]{1,4})?)\\s+#?(\\d{1,7})\\s*[/\\-\\s]\\s*(19\\d{2}|20\\d{2})\\b")
        val compositeCandidateTexts = listOfNotNull(call.caseNumber, call.caseIdOrNumber, call.query, userPrompt)
        var extractedCaseType = call.caseType.orEmpty().trim()
        var extractedCompositeNumber = ""
        var extractedCompositeYear = ""
        for (text in compositeCandidateTexts) {
            val m = compositeSlashRegex.find(text)
                ?: compositeSpaceRegex.find(text)?.takeIf {
                    it.groupValues[1].lowercase() !in nonCaseTypeWords
                }
            if (m != null) {
                val prefix = m.groupValues[1].trim()
                if (prefix.lowercase() !in nonCaseTypeWords) {
                    if (extractedCaseType.isBlank()) extractedCaseType = prefix.uppercase()
                    extractedCompositeNumber = m.groupValues[2].trim()
                    extractedCompositeYear = m.groupValues[3].trim()
                    break
                }
            }
        }

        val promptMentionsFiling = Regex("\\bfiling\\b", RegexOption.IGNORE_CASE).containsMatchIn(userPrompt)
        var resolvedMode = when {
            call.functionName == "fetchAndExplainOrder" -> CaseSearchMode.CNR_NUMBER
            !call.searchMode.isNullOrBlank() -> CaseSearchMode.entries.firstOrNull {
                it.name.equals(call.searchMode, ignoreCase = true)
            } ?: if (cnrCandidate != null) CaseSearchMode.CNR_NUMBER else CaseSearchMode.PARTY_NAME
            cnrCandidate != null -> CaseSearchMode.CNR_NUMBER
            !call.policeStation.isNullOrBlank() && call.preTrialType != null -> CaseSearchMode.PRE_TRIAL_APPLICATION
            !call.policeStation.isNullOrBlank() -> CaseSearchMode.FIR_NUMBER
            !call.actName.isNullOrBlank() || !call.underSection.isNullOrBlank() -> CaseSearchMode.ACT
            !call.advocate.isNullOrBlank() || !call.advocateSearchBy.isNullOrBlank() -> CaseSearchMode.ADVOCATE
            !call.caveatSearchType.isNullOrBlank() || !call.caveatee.isNullOrBlank() -> CaseSearchMode.CAVEAT
            extractedCompositeNumber.isNotBlank() && !promptMentionsFiling -> CaseSearchMode.CASE_NUMBER
            !call.caseNumber.isNullOrBlank() -> CaseSearchMode.CASE_NUMBER
            else -> CaseSearchMode.PARTY_NAME
        }
        // If user entered a full composite case citation like "MACP/1611/2025" without saying "filing",
        // upgrade CASE_TYPE / PARTY_NAME / generic mode to CASE_NUMBER so Case Type + Number + Year all auto-fill!
        if (extractedCompositeNumber.isNotBlank() && extractedCaseType.isNotBlank() && !promptMentionsFiling &&
            resolvedMode in setOf(CaseSearchMode.CASE_TYPE, CaseSearchMode.PARTY_NAME)
        ) {
            resolvedMode = CaseSearchMode.CASE_NUMBER
        }

        val targetTier = when {
            call.courtTier != null -> parseCourtTier(call.courtTier)
            cnrCandidate?.startsWith("SCIN", ignoreCase = true) == true ||
                userPrompt.contains("supreme court", ignoreCase = true) -> CourtTier.SUPREME_COURT
            userPrompt.contains("high court", ignoreCase = true) -> CourtTier.HIGH_COURT
            else -> st.courtTier
        }

        // Extract primary query & 4-digit year deterministically from both AI tool args AND raw userPrompt
        val rawPrimary = when (resolvedMode) {
            CaseSearchMode.CNR_NUMBER -> cnrCandidate
                ?: listOfNotNull(call.cnrNumber, call.query, call.caseNumber, userPrompt).firstOrNull { it.isNotBlank() }.orEmpty()
                    .replace(Regex("[^A-Za-z0-9]"), "").uppercase().take(16)
            CaseSearchMode.PARTY_NAME -> listOfNotNull(call.query, call.petitioner, call.respondent, call.title)
                .firstOrNull { it.isNotBlank() }.orEmpty().trim()
            CaseSearchMode.ADVOCATE -> listOfNotNull(call.advocate, call.query)
                .firstOrNull { it.isNotBlank() }.orEmpty().trim()
            CaseSearchMode.ACT -> listOfNotNull(call.actName, call.query)
                .firstOrNull { it.isNotBlank() }.orEmpty().trim()
            CaseSearchMode.CASE_NUMBER, CaseSearchMode.FILING_NUMBER, CaseSearchMode.FIR_NUMBER, CaseSearchMode.PRE_TRIAL_APPLICATION ->
                listOfNotNull(call.caseNumber, call.query, call.caseIdOrNumber)
                    .firstOrNull { it.isNotBlank() }.orEmpty().trim()
            else -> listOfNotNull(call.query, call.caseNumber, call.petitioner)
                .firstOrNull { it.isNotBlank() }.orEmpty().trim()
        }

        var resolvedYear = call.year?.filter { it.isDigit() }?.take(4).orEmpty()
        if (resolvedYear.length != 4 && extractedCompositeYear.length == 4) {
            resolvedYear = extractedCompositeYear
        }

        var cleanedQuery = rawPrimary
        if (resolvedMode in setOf(
                CaseSearchMode.CASE_NUMBER,
                CaseSearchMode.FILING_NUMBER,
                CaseSearchMode.FIR_NUMBER,
                CaseSearchMode.PRE_TRIAL_APPLICATION
            )
        ) {
            val slashMatch = Regex("(\\d{1,7})\\s*/\\s*(19\\d{2}|20\\d{2})").find(rawPrimary)
                ?: Regex("(\\d{1,7})\\s*/\\s*(19\\d{2}|20\\d{2})").find(userPrompt)
            when {
                extractedCompositeNumber.isNotBlank() -> {
                    cleanedQuery = extractedCompositeNumber
                    if (resolvedYear.length != 4 && extractedCompositeYear.length == 4) {
                        resolvedYear = extractedCompositeYear
                    }
                }
                slashMatch != null -> {
                    cleanedQuery = slashMatch.groupValues[1]
                    if (resolvedYear.length != 4) resolvedYear = slashMatch.groupValues[2]
                }
                else -> {
                    val yearInPrompt = Regex("\\b(19\\d{2}|20\\d{2})\\b").find(userPrompt)?.value
                    if (resolvedYear.length != 4 && !yearInPrompt.isNullOrBlank()) {
                        resolvedYear = yearInPrompt
                    }
                    val digitsFromPrimary = Regex("\\b(\\d{1,7})\\b").findAll(rawPrimary)
                        .map { it.groupValues[1] }
                        .firstOrNull { it != resolvedYear }
                    val digitsFromPrompt = Regex("\\b(\\d{1,7})\\b").findAll(userPrompt)
                        .map { it.groupValues[1] }
                        .firstOrNull { it != resolvedYear }
                    if (cleanedQuery.isBlank() || cleanedQuery.any { it.isLetter() }) {
                        cleanedQuery = digitsFromPrimary ?: digitsFromPrompt ?: cleanedQuery
                    }
                }
            }
        } else if (resolvedMode == CaseSearchMode.PARTY_NAME) {
            val sourceForParty = cleanedQuery.ifBlank { userPrompt }
            if (sourceForParty.isNotBlank()) {
                cleanedQuery = if (st.appConfig.smartPartyQueryCleaner) {
                    sanitizePartyNameQuery(sourceForParty).ifBlank {
                        sanitizePartyNameQuery(userPrompt)
                    }.ifBlank { cleanedQuery }
                } else {
                    sourceForParty.trim()
                }
            }

            // Check user's Saved Cases first before forcing a live CAPTCHA when asking for next date/details!
            val explicitLiveForce = Regex("\\b(live|ecourts|portal|captcha|online)\\b", RegexOption.IGNORE_CASE)
                .containsMatchIn(userPrompt)
            if (st.appConfig.checkSavedCasesBeforeLiveLookup && !explicitLiveForce && cleanedQuery.length >= 3) {
                val savedMatches = currentCasesList().filter { c ->
                    c.title.contains(cleanedQuery, ignoreCase = true) ||
                        c.caseNumber.contains(cleanedQuery, ignoreCase = true) ||
                        (c.petitioner?.contains(cleanedQuery, ignoreCase = true) == true) ||
                        (c.respondent?.contains(cleanedQuery, ignoreCase = true) == true)
                }
                if (savedMatches.isNotEmpty()) {
                    val tableRows = savedMatches.take(8).joinToString("\n") { c ->
                        "| ${c.caseNumber} | ${c.title} | ${c.nextHearingDate ?: "Not set"} | ${c.stage ?: c.status} |"
                    }
                    val instantReply = buildString {
                        appendLine("## Matching Saved Case(s) for \"$cleanedQuery\"")
                        appendLine()
                        appendLine("| Case No. | Title | Next Hearing Date | Stage / Status |")
                        appendLine("|---|---|---|---|")
                        appendLine(tableRows)
                        appendLine()
                        append("Tip: Say **\"search live eCourts for $cleanedQuery\"** anytime if you want to refresh directly from the government portal.")
                    }
                    return ExecutedAction(
                        toolName = call.functionName,
                        label = "Found in My Cases (${savedMatches.size})",
                        detail = cleanedQuery,
                        targetTab = AppTab.MY_CASES
                    ) to instantReply
                }
            }
        }

        if (resolvedYear.length != 4) {
            val yearRegex = Regex("\\b(19\\d{2}|20\\d{2})\\b")
            resolvedYear = listOfNotNull(rawPrimary, call.caseNumber, call.query, userPrompt)
                .firstNotNullOfOrNull { yearRegex.find(it)?.value }
                ?: LocalDate.now().year.toString()
        }

        val statusFilter = CaseStatusFilter.entries.firstOrNull {
            it.name.equals(call.status, ignoreCase = true)
        } ?: when {
            Regex("\\bdisposed\\b", RegexOption.IGNORE_CASE).containsMatchIn(userPrompt) -> CaseStatusFilter.DISPOSED
            Regex("\\b(both|all\\s+cases)\\b", RegexOption.IGNORE_CASE).containsMatchIn(userPrompt) -> CaseStatusFilter.BOTH
            else -> CaseStatusFilter.PENDING
        }
        val preTrialType = PreTrialType.entries.firstOrNull {
            it.name.equals(call.preTrialType, ignoreCase = true)
        } ?: PreTrialType.REMAND
        val advocateBy = AdvocateSearchBy.entries.firstOrNull {
            it.name.equals(call.advocateSearchBy, ignoreCase = true)
        } ?: AdvocateSearchBy.ADVOCATE_NAME
        val caveatType = CaveatSearchType.entries.firstOrNull {
            it.name.equals(call.caveatSearchType, ignoreCase = true)
        } ?: CaveatSearchType.ANYWHERE

        if (resolvedMode == CaseSearchMode.CNR_NUMBER) {
            if (cleanedQuery.length < 10) {
                return ExecutedAction(
                    toolName = call.functionName,
                    label = "CNR Number Needed",
                    detail = "Share a 16-character CNR (e.g. HRPL010105672026)"
                ) to "Please share the 16-character CNR number (for example HRPL010105672026). I will auto-fill it, show the official eCourts CAPTCHA right here, fetch the live case, download the order PDF, and explain it in simple English."
            }
            val pending = AiPendingCaseLookup(
                messageId = pendingMessageId,
                mode = CaseSearchMode.CNR_NUMBER,
                courtTier = targetTier,
                step = AiLookupStep.SYNCING_DROPDOWNS,
                syncState = AiSessionSyncState.SYNCING_SESSION,
                syncStatusLabel = "Syncing live CNR session & token…",
                query = cleanedQuery,
                wantsOrderExplanation = call.wantsOrder ?: true,
                requestedOrderHint = call.query ?: userPrompt
            )
            cascadeJob?.cancel()
            modePrepJob?.cancel()
            captchaJob?.cancel()
            aiLookupSyncJob?.cancel()
            _uiState.update { current ->
                current.copy(
                    activeTab = AppTab.AI,
                    activeCaseHistory = null,
                    caseStatusQuery = cleanedQuery,
                    activeSearchMode = CaseSearchMode.CNR_NUMBER,
                    aiCaptchaInput = "",
                    pendingAiLookup = pending,
                    chatMessages = current.chatMessages.map { msg ->
                        if (msg.id == pendingMessageId) msg.copy(pendingCnrLookupCnr = cleanedQuery) else msg
                    }
                )
            }
            aiLookupSyncJob = viewModelScope.launch {
                syncModeDropdownsAndCaptchaForAiLookup(pending)
            }
            return ExecutedAction(
                toolName = call.functionName,
                label = "Auto-Filled CNR $cleanedQuery",
                detail = "Enter CAPTCHA below to fetch full details & order"
            ) to "I've auto-filled CNR $cleanedQuery for you. Enter the live official eCourts CAPTCHA in the card below and tap Fetch Order & Explain — I will fetch the complete live case details, download the official court order PDF, and explain it in simple English."
        }

        // All other 9 official eCourts modes use the explicitly requested court, currently active court, or saved court directly!
        val savedJurisdiction = localSettings?.getSavedJurisdiction(targetTier)
        val userSpecifiedJurisdiction = !call.state.isNullOrBlank() ||
            !call.district.isNullOrBlank() ||
            !call.courtComplex.isNullOrBlank()
        val hasActiveCodes = st.courtTier == targetTier &&
            st.selectedStateCode.isNotBlank() &&
            st.selectedDistrictCode.isNotBlank() &&
            (targetTier != CourtTier.DISTRICT_COURT || st.selectedComplexCode.isNotBlank())

        val preferredState = call.state?.takeIf { it.isNotBlank() }
            ?: st.selectedState.takeIf { st.courtTier == targetTier && it.isNotBlank() }
            ?: savedJurisdiction?.state?.takeIf { it.isNotBlank() }
        val preferredDistrict = call.district?.takeIf { it.isNotBlank() }
            ?: st.selectedDistrict.takeIf { st.courtTier == targetTier && it.isNotBlank() }
            ?: savedJurisdiction?.district?.takeIf { it.isNotBlank() }
        val preferredComplex = call.courtComplex?.takeIf { it.isNotBlank() }
            ?: st.selectedComplex.takeIf { st.courtTier == targetTier && it.isNotBlank() }
            ?: savedJurisdiction?.complex?.takeIf { it.isNotBlank() }

        val hasKnownCourtName = !preferredState.isNullOrBlank() && !preferredDistrict.isNullOrBlank()
        val canProceedDirectlyToCaptcha = userSpecifiedJurisdiction || hasActiveCodes || hasKnownCourtName

        val initialPending = AiPendingCaseLookup(
            messageId = pendingMessageId,
            mode = resolvedMode,
            courtTier = targetTier,
            step = if (canProceedDirectlyToCaptcha) AiLookupStep.SYNCING_DROPDOWNS else AiLookupStep.AWAITING_COURT_CONFIRMATION,
            syncState = if (canProceedDirectlyToCaptcha) AiSessionSyncState.SYNCING_SESSION else AiSessionSyncState.IDLE,
            syncStatusLabel = if (canProceedDirectlyToCaptcha) "Syncing court session & live CAPTCHA…" else "",
            query = cleanedQuery,
            year = resolvedYear,
            caseType = extractedCaseType,
            policeStation = call.policeStation.orEmpty().trim(),
            actName = (call.actName ?: if (resolvedMode == CaseSearchMode.ACT) cleanedQuery else "").trim(),
            underSection = call.underSection.orEmpty().trim(),
            statusFilter = statusFilter,
            preTrialType = preTrialType,
            advocateSearchBy = advocateBy,
            caveatSearchType = caveatType,
            caveateeText = call.caveatee.orEmpty().trim(),
            wantsOrderExplanation = call.wantsOrder ?: true,
            requestedOrderHint = call.query ?: userPrompt
        )

        _uiState.update { current ->
            current.copy(
                activeTab = AppTab.AI,
                activeCaseHistory = null,
                activeSearchMode = resolvedMode,
                aiCaptchaInput = "",
                pendingAiLookup = initialPending
            )
        }

        if (!canProceedDirectlyToCaptcha) {
            if (st.liveStates.isEmpty() || st.courtTier != targetTier) {
                startLiveBootstrap(
                    tier = targetTier,
                    preferredState = null,
                    preferredDistrict = null,
                    preferredComplex = null
                )
            }
            val paramSummary = buildAiLookupParamSummary(initialPending)
            return ExecutedAction(
                toolName = call.functionName,
                label = "Select Court for ${resolvedMode.title}",
                detail = paramSummary
            ) to "I've auto-filled your ${resolvedMode.title} details ($paramSummary). Select your State, District, and Court Complex in the card below and tap Confirm Court & Load CAPTCHA."
        }

        // Non-blocking background sync: immediately show the inline lookup card & release Send button while hydrating court + CAPTCHA
        cascadeJob?.cancel()
        modePrepJob?.cancel()
        captchaJob?.cancel()
        aiLookupSyncJob?.cancel()
        aiLookupSyncJob = viewModelScope.launch {
            if (userSpecifiedJurisdiction || !hasActiveCodes) {
                syncRequestedJurisdictionForAi(
                    tier = targetTier,
                    requestedState = preferredState,
                    requestedDistrict = preferredDistrict,
                    requestedComplex = preferredComplex
                )
            }
            syncModeDropdownsAndCaptchaForAiLookup(initialPending)
        }

        val courtSummary = listOfNotNull(preferredComplex, preferredDistrict, preferredState)
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { targetTier.label }
        val paramSummary = buildAiLookupParamSummary(initialPending)

        return ExecutedAction(
            toolName = call.functionName,
            label = "Auto-Filled ${resolvedMode.title} Search",
            detail = "$courtSummary • $paramSummary"
        ) to "I've auto-filled your ${resolvedMode.title} search ($paramSummary) for $courtSummary. Enter the live eCourts CAPTCHA in the card below (tap Edit anytime to change court or fields) to view full case details and simple-English order explanations."
    }

    private fun isLegalDraftingPrompt(prompt: String): Boolean {
        val lower = prompt.lowercase()
        val hasAppActionIntent = listOf(
            "google drive", "save to drive", "upload to drive", "rename folder",
            "reminder", "alarm", "cause list", "holiday", "my cases", "case status",
            "switch to high court", "switch to district court", "open tab", "chat history",
            "cnr ", "order copy", "fetch order", "download order", "case history", "today's brief"
        ).any { it in lower }
        if (hasAppActionIntent) return false

        val hasDraftVerb = Regex(
            "\\b(create|draft|write|prepare|generate|make|give me|provide|compose|sample|format|template|specimen|proforma|polish|improve|rewrite|convert|export|download|edit|docx|pdf|word)\\b"
        ).containsMatchIn(lower)
        val hasExportFormatKeyword = Regex(
            "\\b(docx|\\.docx|word\\s+file|word\\s+doc|pdf|\\.pdf)\\b"
        ).containsMatchIn(lower)
        val hasLegalDocNoun = Regex(
            "\\b(application|petition|plaint|written statement|counter\\s*-?\\s*claim|replication|affidavit|notice|legal notice|vakalatnama|memo of appearance|bail|pr\\s+application|pr\\s+bond|personal\\s+recognizance|lr\\s+application|legal\\s+representative|exemption|condonation|restoration|execution|quashing|writ|slp|adjournment|injunction|stay|caveat|synopsis|list of dates|rejoinder|reply|complaint|appeal|revision|review|memo|undertaking|bond|surety|compromise|settlement|deed|agreement|will|power of attorney|poa|gpa|spa|challan|summons|warrant|nbw|superdari|supurdari|discharge|remand|parole|furlough|maintenance|divorce|probate|succession|partition|recovery|eviction|cheque\\s+bounce|prayer|draft|pleading|suit|rti|arbitration|mact|consumer|contempt|indemnity)\\b"
        ).containsMatchIn(lower)
        val isIndianLawExplainQuestion = Regex(
            "\\b(what is|explain|define|meaning of|difference between|compare|section\\s+\\d+|order\\s+[ivxlcdm0-9]+|article\\s+\\d+|bns|bnss|bsa|ipc|crpc|cpc|ni act|limitation period|legal term|latin maxim|court format|how to file|procedure for)\\b"
        ).containsMatchIn(lower) && !Regex("\\b(find|search|lookup|check|fetch)\\s+(case|cnr|fir|party|advocate)\\b").containsMatchIn(lower)

        return (hasDraftVerb && hasLegalDocNoun) ||
            (hasExportFormatKeyword && (hasLegalDocNoun || lower.contains("draft") || lower.contains("format") || lower.contains("application"))) ||
            isIndianLawExplainQuestion
    }

    private fun isIncompleteDraftStub(text: String): Boolean {
        val trimmed = text.trim()
        val lower = trimmed.lowercase()
        val looksLikeExportRefusal = lower.contains("cannot create a docx") ||
            lower.contains("cannot generate a docx") ||
            lower.contains("can't create a docx") ||
            lower.contains("unable to create a docx") ||
            lower.contains("cannot create docx") ||
            lower.contains("cannot generate docx") ||
            lower.contains("cannot directly create") ||
            lower.contains("cannot create word") ||
            lower.contains("cannot generate pdf") ||
            lower.contains("cannot create a pdf") ||
            lower.contains("cannot produce a .docx") ||
            lower.contains("cannot export to docx") ||
            lower.contains("as an ai, i cannot create") ||
            lower.contains("text-based ai")
        if (looksLikeExportRefusal) return true

        if (trimmed.length >= 520) return false
        val looksLikeIntroOnly = lower.startsWith("here is a") ||
            lower.startsWith("here's a") ||
            lower.startsWith("below is a") ||
            lower.startsWith("certainly, here is") ||
            lower.startsWith("sure, here is") ||
            lower.contains("here is a standard") ||
            lower.contains("here is a sample") ||
            lower.contains("here is a draft") ||
            lower.contains("professionally formatted") ||
            lower.contains("following is a draft")
        val hasRealDocStructure = trimmed.contains("IN THE COURT", ignoreCase = true) ||
            trimmed.contains("PRAYER", ignoreCase = true) ||
            trimmed.contains("SHOWETH", ignoreCase = true) ||
            trimmed.count { it == '\n' } >= 5
        return looksLikeIntroOnly && !hasRealDocStructure
    }

    private suspend fun syncRequestedJurisdictionForAi(
        tier: CourtTier,
        requestedState: String?,
        requestedDistrict: String?,
        requestedComplex: String?
    ) {
        val st = _uiState.value
        val needTierSwitch = st.courtTier != tier
        if (needTierSwitch || st.liveStates.isEmpty()) {
            _uiState.update { it.copy(courtTier = tier, isLoadingStates = true) }
            val states = liveClient.fetchStates(tier, forceRefresh = false).getOrDefault(emptyList())
            _uiState.update { it.copy(liveStates = states, isLoadingStates = false) }
        }

        val afterStates = _uiState.value
        val targetState = pickBestOption(afterStates.liveStates, requestedState)
            ?: afterStates.liveStates.firstOrNull { it.code == afterStates.selectedStateCode && it.code.isNotBlank() }

        if (targetState != null && (targetState.code != afterStates.selectedStateCode || afterStates.liveDistricts.isEmpty())) {
            _uiState.update {
                it.copy(
                    selectedState = targetState.label,
                    selectedStateCode = targetState.code
                )
            }
            cascadeFromState(
                tier = tier,
                stateCode = targetState.code,
                preferredDistrict = requestedDistrict ?: afterStates.selectedDistrict,
                preferredComplex = requestedComplex ?: afterStates.selectedComplex
            )
            return
        }

        val afterDistCheck = _uiState.value
        val targetDist = pickBestOption(afterDistCheck.liveDistricts, requestedDistrict)
        if (targetDist != null && (targetDist.code != afterDistCheck.selectedDistrictCode || afterDistCheck.liveComplexes.isEmpty())) {
            _uiState.update {
                it.copy(
                    selectedDistrict = targetDist.label,
                    selectedDistrictCode = targetDist.code
                )
            }
            cascadeFromDistrict(
                tier = tier,
                stateCode = afterDistCheck.selectedStateCode,
                distCode = targetDist.code,
                distLabel = targetDist.label,
                preferredComplex = requestedComplex ?: afterDistCheck.selectedComplex
            )
            return
        }

        val afterComplexCheck = _uiState.value
        val targetComplex = pickBestOption(afterComplexCheck.liveComplexes, requestedComplex)
        if (targetComplex != null && targetComplex.code != afterComplexCheck.selectedComplexCode) {
            _uiState.update {
                it.copy(
                    selectedComplex = targetComplex.label,
                    selectedComplexCode = targetComplex.code
                )
            }
        }
    }

    private suspend fun executeAiToolCall(
        call: AiToolCall,
        pendingMessageId: String,
        userPrompt: String = "",
        context: Context? = null
    ): Pair<ExecutedAction, String> {
        return when (call.functionName) {
            "fetchAndExplainOrder", "lookupCaseAndOrderInChat" -> {
                prepareAiCaseLookupInChat(call, pendingMessageId, userPrompt)
            }

            "saveCaseToGoogleDrive" -> {
                if (context == null) {
                    updateAiMessage(
                        id = pendingMessageId,
                        text = "Unable to access Google Drive context right now. Please try tapping Save to Drive on the order card.",
                        actions = emptyList(),
                        isStreaming = false,
                        isError = true
                    )
                    return ExecutedAction(call.functionName, "Drive Context Missing", "Retry from chat") to
                        "Missing Android context for Google Drive."
                }
                val (historyRecord, savedCase) = resolveTargetCaseForDrive(call)
                if (historyRecord == null && savedCase == null) {
                    updateAiMessage(
                        id = pendingMessageId,
                        text = "No case is currently loaded or saved yet. Search a case first (or save one in My Cases) and then ask me to export its DOCX & order PDF to Google Drive.",
                        actions = emptyList(),
                        isStreaming = false,
                        isError = false
                    )
                    return ExecutedAction(call.functionName, "No Case Selected", "Fetch or save a case first") to
                        "No live or saved case available to save to Google Drive."
                }
                val desiredFolder = call.folderName?.takeIf { it.isNotBlank() }
                    ?: call.newFolderName?.takeIf { it.isNotBlank() }
                    ?: historyRecord?.let { resolveCleanCaseTitle(it) }
                    ?: savedCase?.title?.ifBlank { savedCase.caseNumber }
                    ?: "Court Case"
                val renameFrom = call.currentFolderName?.takeIf { it.isNotBlank() }
                val includePdf = call.includeOrderPdf ?: true

                updateAiMessage(
                    id = pendingMessageId,
                    text = "Connecting to Google Drive and building formatted DOCX${if (includePdf && historyRecord != null) " + Official Order PDF" else ""} for **$DEFAULT_DRIVE_ROOT_FOLDER / $desiredFolder**…",
                    actions = emptyList(),
                    isStreaming = true,
                    isError = false
                )

                if (historyRecord != null) {
                    saveCaseToDrive(
                        context = context,
                        record = historyRecord,
                        order = historyRecord.interimOrders.maxByOrNull { it.orderNumber },
                        customFolderName = desiredFolder,
                        renameFromFolderName = renameFrom,
                        includeOrderPdf = includePdf,
                        messageIdForCard = pendingMessageId
                    )
                } else if (savedCase != null) {
                    val jobKey = registerPendingArchiveJob(
                        PendingArchiveJob.SavedCaseJob(
                            savedCase = savedCase,
                            folderTitle = desiredFolder,
                            renameFromFolderName = renameFrom,
                            messageIdForCard = pendingMessageId
                        )
                    )
                    runWithDriveToken(
                        context = context,
                        actionLabel = "Save $desiredFolder to Google Drive",
                        onError = { err, is403 ->
                            handleDriveArchiveFailure(
                                messageIdForCard = pendingMessageId,
                                folderTitle = desiredFolder,
                                errorMessage = err,
                                is403Block = is403,
                                jobKey = jobKey
                            )
                        }
                    ) { token ->
                        val card = uploadSavedCaseToDriveSuspend(
                            accessToken = token,
                            savedCase = savedCase,
                            folderTitle = desiredFolder,
                            renameFromFolderName = renameFrom
                        )
                        _uiState.update { st ->
                            st.copy(
                                driveState = st.driveState.copy(
                                    isConnected = true,
                                    lastSyncSummary = "Saved ${card.uploadedFiles.size} file(s) to ${card.folderPath}"
                                )
                            )
                        }
                        updateAiMessage(
                            id = pendingMessageId,
                            text = "Saved case details **DOCX** to Google Drive folder **${card.folderPath}**.",
                            actions = listOf(ExecutedAction(call.functionName, "Saved to Google Drive", card.folderPath)),
                            isStreaming = false,
                            isError = false,
                            driveCard = card
                        )
                    }
                }
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Saving to Google Drive",
                    detail = "$DEFAULT_DRIVE_ROOT_FOLDER / $desiredFolder"
                ) to "Uploading case DOCX${if (includePdf) " and Order PDF" else ""} to Google Drive folder $DEFAULT_DRIVE_ROOT_FOLDER / $desiredFolder."
            }

            "renameDriveFolder" -> {
                if (context == null) {
                    updateAiMessage(
                        id = pendingMessageId,
                        text = "Unable to access Google Drive right now. Please try again.",
                        actions = emptyList(),
                        isStreaming = false,
                        isError = true
                    )
                    return ExecutedAction(call.functionName, "Drive Unavailable", "Retry") to "Missing context."
                }
                val (historyRecord, savedCase) = resolveTargetCaseForDrive(call)
                val targetNewName = call.newFolderName?.takeIf { it.isNotBlank() }
                    ?: call.folderName?.takeIf { it.isNotBlank() }
                    ?: historyRecord?.let { resolveCleanCaseTitle(it) }
                    ?: savedCase?.title?.ifBlank { savedCase.caseNumber }
                    ?: "Case Folder"
                val currentName = call.currentFolderName?.takeIf { it.isNotBlank() }
                    ?: historyRecord?.registrationNumber?.takeIf { it.isNotBlank() }
                    ?: savedCase?.caseNumber?.takeIf { it.isNotBlank() }
                    ?: "Untitled Case"

                updateAiMessage(
                    id = pendingMessageId,
                    text = "Renaming Google Drive folder '$currentName' to **$targetNewName** inside $DEFAULT_DRIVE_ROOT_FOLDER…",
                    actions = emptyList(),
                    isStreaming = true,
                    isError = false
                )
                val fallbackJobKey = when {
                    historyRecord != null -> registerPendingArchiveJob(
                        PendingArchiveJob.CaseHistoryJob(
                            record = historyRecord,
                            targetOrder = historyRecord.interimOrders.maxByOrNull { it.orderNumber },
                            folderTitle = targetNewName,
                            renameFromFolderName = currentName,
                            includeOrderPdf = true,
                            messageIdForCard = pendingMessageId
                        )
                    )
                    savedCase != null -> registerPendingArchiveJob(
                        PendingArchiveJob.SavedCaseJob(
                            savedCase = savedCase,
                            folderTitle = targetNewName,
                            renameFromFolderName = currentName,
                            messageIdForCard = pendingMessageId
                        )
                    )
                    else -> null
                }
                runWithDriveToken(
                    context = context,
                    actionLabel = "Rename Google Drive folder to $targetNewName",
                    onError = { err, is403 ->
                        if (fallbackJobKey != null) {
                            handleDriveArchiveFailure(
                                messageIdForCard = pendingMessageId,
                                folderTitle = targetNewName,
                                errorMessage = err,
                                is403Block = is403,
                                jobKey = fallbackJobKey
                            )
                        } else {
                            updateAiMessage(
                                id = pendingMessageId,
                                text = "Could not rename Google Drive folder: $err",
                                actions = emptyList(),
                                isStreaming = false,
                                isError = true
                            )
                        }
                    }
                ) { token ->
                    val folderResult = driveClient.ensureCaseFolder(
                        accessToken = token,
                        caseTitleFolderName = targetNewName,
                        renameExistingFolderName = currentName
                    )
                    val rootFolder = folderResult.rootFolder
                    val folder = folderResult.caseFolder
                    val card = AiDriveUploadCard(
                        folderName = folder.name,
                        folderPath = "${rootFolder.name} / ${folder.name}",
                        folderWebUrl = folder.webViewLink,
                        uploadedFiles = emptyList(),
                        wasFolderRenamed = folderResult.wasRenamed,
                        previousFolderName = folderResult.previousName ?: currentName.takeIf { folderResult.wasRenamed }
                    )
                    val text = if (folderResult.wasRenamed) {
                        "Renamed Google Drive folder **'${card.previousFolderName ?: currentName}'** to **'${folder.name}'** inside **${rootFolder.name}**."
                    } else {
                        "Folder **'${folder.name}'** is ready inside **${rootFolder.name}** in Google Drive."
                    }
                    updateAiMessage(
                        id = pendingMessageId,
                        text = text,
                        actions = listOf(ExecutedAction(call.functionName, "Updated Drive Folder", card.folderPath)),
                        isStreaming = false,
                        isError = false,
                        driveCard = card
                    )
                }
                ExecutedAction(call.functionName, "Renaming Drive Folder", targetNewName) to
                    "Renaming Drive folder to $targetNewName."
            }

            "saveAttachmentToGoogleDrive" -> {
                if (context == null || lastSentAttachments.isEmpty()) {
                    val msg = if (lastSentAttachments.isEmpty()) {
                        "Attach a PDF, image, Excel, or Word file first using the paperclip button below, then ask me to save it to Google Drive."
                    } else {
                        "Unable to access Google Drive right now."
                    }
                    updateAiMessage(
                        id = pendingMessageId,
                        text = msg,
                        actions = emptyList(),
                        isStreaming = false,
                        isError = false
                    )
                    return ExecutedAction(call.functionName, "No Attachment Found", "Attach a file first") to msg
                }
                val activeRecord = _uiState.value.activeCaseHistory
                    ?: lastActiveCaseKey?.let { findCachedHistory(it) }
                val targetFolder = call.folderName?.takeIf { it.isNotBlank() }
                    ?: activeRecord?.let { resolveCleanCaseTitle(it) }
                    ?: lastSentAttachments.first().meta.displayName.substringBeforeLast('.').ifBlank { "Uploaded Documents" }
                val includeSummary = call.createSummaryDocx ?: true
                val attachmentsToSave = lastSentAttachments
                val summaryBody = lastAiDocumentAnalysisText

                updateAiMessage(
                    id = pendingMessageId,
                    text = "Uploading ${attachmentsToSave.size} file(s) to Google Drive folder **$DEFAULT_DRIVE_ROOT_FOLDER / $targetFolder**…",
                    actions = emptyList(),
                    isStreaming = true,
                    isError = false
                )
                val jobKey = registerPendingArchiveJob(
                    PendingArchiveJob.AttachmentsJob(
                        attachments = attachmentsToSave,
                        folderTitle = targetFolder,
                        aiSummaryText = summaryBody,
                        createSummaryDocx = includeSummary,
                        messageIdForCard = pendingMessageId
                    )
                )
                runWithDriveToken(
                    context = context,
                    actionLabel = "Save uploaded files to Google Drive",
                    onError = { err, is403 ->
                        handleDriveArchiveFailure(
                            messageIdForCard = pendingMessageId,
                            folderTitle = targetFolder,
                            errorMessage = err,
                            is403Block = is403,
                            jobKey = jobKey
                        )
                    }
                ) { token ->
                    val card = uploadAttachmentsToDriveSuspend(
                        accessToken = token,
                        attachments = attachmentsToSave,
                        folderTitle = targetFolder,
                        aiSummaryText = summaryBody,
                        createSummaryDocx = includeSummary
                    )
                    _uiState.update { st ->
                        st.copy(
                            driveState = st.driveState.copy(
                                isConnected = true,
                                lastSyncSummary = "Saved ${card.uploadedFiles.size} file(s) to ${card.folderPath}"
                            )
                        )
                    }
                    updateAiMessage(
                        id = pendingMessageId,
                        text = "Uploaded ${card.uploadedFiles.size} file(s) to Google Drive folder **${card.folderPath}**.",
                        actions = listOf(ExecutedAction(call.functionName, "Saved to Google Drive", card.folderPath)),
                        isStreaming = false,
                        isError = false,
                        driveCard = card
                    )
                }
                ExecutedAction(call.functionName, "Saving Files to Drive", targetFolder) to
                    "Uploading attached files to $DEFAULT_DRIVE_ROOT_FOLDER / $targetFolder."
            }

            "countCasesOnDate" -> {
                val startIso = parseFlexibleIsoDate(call.date) ?: LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                val endIso = parseFlexibleIsoDate(call.endDate)
                val cases = currentCasesList()
                val holidays = holidaysState.value

                val matchedCases = if (endIso != null && endIso >= startIso) {
                    cases.filter { c ->
                        val d = c.nextHearingDate.orEmpty()
                        d.isNotBlank() && d >= startIso && d <= endIso
                    }.sortedBy { it.nextHearingDate }
                } else {
                    cases.filter { it.nextHearingDate == startIso }
                }

                val matchedHolidays = if (endIso != null && endIso >= startIso) {
                    holidays.filter { h -> h.dateIso >= startIso && h.dateIso <= endIso }
                } else {
                    holidays.filter { it.dateIso == startIso }
                }

                // Also jump calendar selection to startIso so user can inspect immediately if they open My Cases
                runCatching { LocalDate.parse(startIso, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()?.let { parsed ->
                    _uiState.update { st ->
                        st.copy(selectedCalendarDate = parsed, displayedMonth = YearMonth.from(parsed))
                    }
                }

                val rangeLabel = if (endIso != null && endIso > startIso) "$startIso to $endIso" else startIso
                val report = buildString {
                    appendLine("Exact Calendar Count for $rangeLabel: ${matchedCases.size} case(s) scheduled (out of ${cases.size} total saved cases).")
                    if (matchedHolidays.isNotEmpty()) {
                        appendLine("Court Holiday(s) on $rangeLabel:")
                        matchedHolidays.forEach { h ->
                            appendLine("  - HOLIDAY ${h.dateIso}: ${h.reason}${h.courtScope?.let { " ($it)" } ?: ""}")
                        }
                        if (matchedCases.isNotEmpty()) {
                            appendLine("CONFLICT WARNING: ${matchedCases.size} hearing(s) overlap with a marked Court Holiday!")
                        }
                    }
                    if (matchedCases.isEmpty()) {
                        appendLine("No saved hearings listed on $rangeLabel.")
                    } else {
                        matchedCases.forEachIndexed { idx, c ->
                            appendLine("  ${idx + 1}. ${c.caseNumber} — ${c.title} | Date: ${c.nextHearingDate} | Court: ${c.courtComplex ?: c.district} | Stage: ${c.stage ?: c.status}")
                        }
                    }
                }.trim()

                ExecutedAction(
                    toolName = call.functionName,
                    label = "${matchedCases.size} Case(s) on $rangeLabel",
                    detail = if (matchedHolidays.isNotEmpty()) "Court Holiday: ${matchedHolidays.first().reason}" else "Checked My Cases Calendar",
                    targetTab = AppTab.MY_CASES
                ) to report
            }

            "markCalendarHoliday" -> {
                val dateIso = parseFlexibleIsoDate(call.date)
                if (dateIso == null) {
                    return ExecutedAction(call.functionName, "Invalid Holiday Date", "Specify a date like 2026-03-14") to
                        "Please specify the exact date to mark as a Court Holiday (for example, 14-03-2026 or tomorrow)."
                }
                val reason = call.reason?.trim().takeIf { !it.isNullOrBlank() }
                    ?: call.notes?.trim().takeIf { !it.isNullOrBlank() }
                    ?: "Court Holiday"
                val scope = call.courtScope?.trim()?.takeIf { it.isNotBlank() }
                    ?: _uiState.value.selectedComplex.takeIf { it.isNotBlank() }

                val result = repository.upsertHoliday(currentUserId, dateIso, reason, scope)
                if (result.isSuccess) {
                    val conflicts = currentCasesList().filter { it.nextHearingDate == dateIso }
                    runCatching { LocalDate.parse(dateIso, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()?.let { parsed ->
                        _uiState.update { st ->
                            st.copy(selectedCalendarDate = parsed, displayedMonth = YearMonth.from(parsed))
                        }
                    }
                    val report = buildString {
                        appendLine("Successfully marked $dateIso as a Court Holiday in Firestore.")
                        appendLine("Reason: $reason")
                        if (!scope.isNullOrBlank()) appendLine("Court Scope: $scope")
                        if (conflicts.isNotEmpty()) {
                            appendLine("HEARING CONFLICT WARNING: You have ${conflicts.size} saved case(s) scheduled on $dateIso:")
                            conflicts.forEach { c ->
                                appendLine("  - ${c.caseNumber} (${c.title})")
                            }
                        } else {
                            appendLine("No hearing conflicts found on $dateIso.")
                        }
                    }.trim()
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Marked Holiday: $dateIso",
                        detail = if (conflicts.isNotEmpty()) "$reason • ⚠️ ${conflicts.size} conflict(s)" else reason,
                        targetTab = AppTab.MY_CASES
                    ) to report
                } else {
                    val err = result.exceptionOrNull()?.localizedMessage ?: "Firestore write failed"
                    ExecutedAction(call.functionName, "Holiday Save Failed", err) to
                        "Could not mark $dateIso as a holiday: $err"
                }
            }

            "removeCalendarHoliday" -> {
                val dateIso = parseFlexibleIsoDate(call.date)
                if (dateIso == null) {
                    return ExecutedAction(call.functionName, "Invalid Date", "Specify the holiday date to remove") to
                        "Please provide the exact date of the holiday you want to remove."
                }
                val result = repository.deleteHoliday(currentUserId, dateIso)
                if (result.isSuccess) {
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Removed Holiday: $dateIso",
                        detail = "Updated My Cases Calendar",
                        targetTab = AppTab.MY_CASES
                    ) to "Removed the Court Holiday on $dateIso from your calendar."
                } else {
                    val err = result.exceptionOrNull()?.localizedMessage ?: "Delete failed"
                    ExecutedAction(call.functionName, "Remove Failed", err) to
                        "Could not remove holiday on $dateIso: $err"
                }
            }

            "listCalendarHolidays" -> {
                val startIso = parseFlexibleIsoDate(call.date)
                val endIso = parseFlexibleIsoDate(call.endDate)
                val all = holidaysState.value
                val filtered = all.filter { h ->
                    val afterStart = startIso == null || h.dateIso >= startIso
                    val beforeEnd = endIso == null || h.dateIso <= endIso
                    afterStart && beforeEnd
                }
                val report = if (filtered.isEmpty()) {
                    "No Court Holidays are marked${if (startIso != null) " for the requested period" else ""} yet."
                } else {
                    "Found ${filtered.size} marked Court Holiday(s):\n" +
                        filtered.joinToString("\n") { h ->
                            val conflicts = currentCasesList().count { it.nextHearingDate == h.dateIso }
                            val conflictNote = if (conflicts > 0) " [⚠️ $conflicts case conflict(s)]" else ""
                            "- ${h.dateIso}: ${h.reason}${h.courtScope?.let { " ($it)" } ?: ""}$conflictNote"
                        }
                }
                ExecutedAction(
                    toolName = call.functionName,
                    label = "${filtered.size} Court Holiday(s)",
                    detail = "Synced on My Cases Calendar",
                    targetTab = AppTab.MY_CASES
                ) to report
            }

            "switchCourtTier" -> {
                val tier = parseCourtTier(call.courtTier)
                switchCourtTier(tier)
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Switched to ${tier.label}",
                    detail = "Syncing live states & courts from official eCourts."
                ) to "Switched court tier to ${tier.label} and started live government synchronization."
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
                val targetTier = call.courtTier?.let { parseCourtTier(it) } ?: _uiState.value.courtTier
                val mode = CaseSearchMode.entries.firstOrNull {
                    it.name.equals(call.searchMode, ignoreCase = true)
                } ?: CaseSearchMode.PARTY_NAME

                if (!call.state.isNullOrBlank() || !call.district.isNullOrBlank() || targetTier != _uiState.value.courtTier) {
                    startLiveBootstrap(
                        tier = targetTier,
                        preferredState = call.state ?: _uiState.value.selectedState,
                        preferredDistrict = call.district ?: _uiState.value.selectedDistrict,
                        preferredComplex = call.courtComplex ?: _uiState.value.selectedComplex
                    )
                }

                _uiState.update {
                    it.copy(
                        activeTab = AppTab.CASE_STATUS,
                        activeSearchMode = mode,
                        caseStatusQuery = call.query.orEmpty(),
                        caseStatusYear = call.year?.takeIf { y -> y.isNotBlank() } ?: it.caseStatusYear,
                        underSection = call.underSection.orEmpty()
                    )
                }
                refreshCaptcha()

                ExecutedAction(
                    toolName = call.functionName,
                    label = "Prepared Live ${mode.title} Search",
                    detail = "Enter live eCourts CAPTCHA & tap GO",
                    targetTab = AppTab.CASE_STATUS
                ) to "Opened live ${mode.title} search with query '${call.query.orEmpty()}' and refreshed official eCourts CAPTCHA. Enter the CAPTCHA code and tap GO to retrieve real-time government records."
            }

            "fetchCauseList" -> {
                val st = _uiState.value
                val targetTier = call.courtTier?.let { parseCourtTier(it) } ?: st.courtTier
                val type = CauseListType.entries.firstOrNull {
                    it.name.equals(call.listType, ignoreCase = true)
                } ?: CauseListType.CIVIL
                val targetDate = call.date?.takeIf { it.isNotBlank() } ?: st.causeListDateIso

                // If user asked to summarize the already-fetched live cause list for the current court, summarize directly!
                val samePlace = (call.state.isNullOrBlank() || st.selectedState.contains(call.state, true)) &&
                    (call.district.isNullOrBlank() || st.selectedDistrict.contains(call.district, true)) &&
                    targetDate == st.causeListDateIso
                if (samePlace && st.causeListResults.isNotEmpty() && st.selectedCauseListType == type) {
                    val entries = st.causeListResults
                    val report = "Currently loaded live ${type.label} Cause List for ${st.selectedComplex} (${st.selectedCourtHall}) on $targetDate has ${entries.size} live case(s): " +
                        entries.take(15).joinToString("; ") { "#${it.serialNo} ${it.caseNumber} (${it.title.replace("\n", " ")} - ${it.stageGroup})" }
                    return ExecutedAction(
                        toolName = call.functionName,
                        label = "Summarized ${entries.size} Live Cases",
                        detail = "${st.selectedComplex} • $targetDate",
                        targetTab = AppTab.CAUSE_LIST
                    ) to report
                }

                if (!call.state.isNullOrBlank() || !call.district.isNullOrBlank() || targetTier != st.courtTier) {
                    startLiveBootstrap(
                        tier = targetTier,
                        preferredState = call.state ?: st.selectedState,
                        preferredDistrict = call.district ?: st.selectedDistrict,
                        preferredComplex = call.courtComplex ?: st.selectedComplex
                    )
                }
                _uiState.update {
                    it.copy(
                        activeTab = AppTab.CAUSE_LIST,
                        causeListDateIso = targetDate,
                        selectedCauseListType = type
                    )
                }
                refreshCaptcha()

                ExecutedAction(
                    toolName = call.functionName,
                    label = "Ready for Live ${type.label} Cause List",
                    detail = "${call.district ?: st.selectedDistrict.ifBlank { "Live Court" }} • $targetDate",
                    targetTab = AppTab.CAUSE_LIST
                ) to "Synced live jurisdiction for ${call.state ?: st.selectedState} / ${call.district ?: st.selectedDistrict} on $targetDate and opened Cause List. Enter the live government CAPTCHA and tap ${type.label} to fetch all live listed cases."
            }

            "openCaseHistory" -> {
                val lookup = listOfNotNull(call.cnrNumber, call.caseIdOrNumber, call.caseNumber, call.query)
                    .firstOrNull { it.isNotBlank() }.orEmpty()
                val liveMatch = _uiState.value.caseStatusResults.firstOrNull {
                    it.caseNumber.contains(lookup, true) || it.cnrNumber.equals(lookup, true) || it.title.contains(lookup, true)
                }
                val liveCauseMatch = _uiState.value.causeListResults.firstOrNull {
                    it.caseNumber.contains(lookup, true) || it.cnrNumber.equals(lookup, true) || it.title.contains(lookup, true)
                }
                val savedMatch = findSavedCase(lookup)
                when {
                    liveMatch != null -> {
                        openCaseHistory(liveMatch)
                        ExecutedAction(call.functionName, "Opened ${liveMatch.caseNumber}", liveMatch.courtComplex) to
                            "Opening live 9-section Case History for ${liveMatch.caseNumber}."
                    }
                    liveCauseMatch != null -> {
                        openCaseHistory(liveCauseMatch)
                        ExecutedAction(call.functionName, "Opened ${liveCauseMatch.caseNumber}", liveCauseMatch.courtComplex) to
                            "Opening live 9-section Case History for ${liveCauseMatch.caseNumber}."
                    }
                    savedMatch != null -> {
                        openCaseHistory(savedMatch)
                        ExecutedAction(call.functionName, "Opened ${savedMatch.caseNumber}", savedMatch.district) to
                            "Opened Case History for saved case ${savedMatch.caseNumber}."
                    }
                    else -> {
                        ExecutedAction(call.functionName, "Case Not Loaded Yet", "Search '$lookup' live first", AppTab.CASE_STATUS) to
                            "No loaded live or saved case matched '$lookup'. Use Case Status to fetch it live from eCourts."
                    }
                }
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
                val state = call.state?.takeIf { it.isNotBlank() } ?: _uiState.value.selectedState
                val district = call.district?.takeIf { it.isNotBlank() } ?: _uiState.value.selectedDistrict
                val caseNum = call.caseNumber?.takeIf { it.isNotBlank() } ?: "CASE/${System.currentTimeMillis() % 10000}/${LocalDate.now().year}"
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
                    courtComplex = call.courtComplex ?: _uiState.value.selectedComplex.takeIf { it.isNotBlank() },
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
                    ExecutedAction(call.functionName, "Save Failed", err) to "Failed to save case $caseNum: $err"
                }
            }

            "updateCaseDetails" -> {
                val lookup = call.caseIdOrNumber?.trim().orEmpty()
                val target = findSavedCase(lookup)
                if (target == null) {
                    ExecutedAction(call.functionName, "Case Not Found", "No saved case matched '$lookup'.") to
                        "Could not find any saved case matching '$lookup'."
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
                        ExecutedAction(call.functionName, "Update Failed", err) to "Failed to update ${target.caseNumber}: $err"
                    }
                }
            }

            "deleteCaseFromMyCases" -> {
                val lookup = call.caseIdOrNumber?.trim().orEmpty()
                val target = findSavedCase(lookup)
                if (target == null) {
                    ExecutedAction(call.functionName, "Case Not Found", "No saved case matched '$lookup'.") to
                        "Could not find any saved case matching '$lookup' to delete."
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
                        ExecutedAction(call.functionName, "Delete Failed", err) to "Failed to delete ${target.caseNumber}: $err"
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
                ExecutedAction(call.functionName, "Opened ${dest.title}", "Launched ${dest.title} utility.") to
                    "Opened navigation drawer utility: ${dest.title}."
            }

            "locateCourtComplex" -> {
                val filterText = call.query ?: call.district ?: call.state ?: ""
                _uiState.update {
                    it.copy(
                        locatorSearchQuery = filterText,
                        activeDrawerDestination = DrawerDestination.COURT_COMPLEX_LOCATOR,
                        activeCaseHistory = null
                    )
                }
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Opened Court Locator",
                    detail = filterText.ifBlank { "Live synced complexes & Maps search" }
                ) to "Opened Court Complex Locator for '${filterText.ifBlank { _uiState.value.selectedDistrict }}'."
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
                    startLiveBootstrap(
                        tier = newTier,
                        preferredState = updated.defaultState,
                        preferredDistrict = updated.defaultDistrict,
                        preferredComplex = updated.defaultCourtComplex
                    )
                    ExecutedAction(call.functionName, "Updated Personalization", "${newTier.label} • Theme: ${newTheme.label}") to
                        "Saved preferences (${newTier.label}, Theme=${newTheme.label}, State=${updated.defaultState ?: "Default"})."
                } else {
                    val err = res.exceptionOrNull()?.localizedMessage ?: "Failed to save preferences"
                    ExecutedAction(call.functionName, "Preferences Failed", err) to "Failed to update preferences: $err"
                }
            }

            "addReminder" -> {
                val title = listOfNotNull(call.title, call.query, call.reason)
                    .firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                if (title.isBlank()) {
                    ExecutedAction(call.functionName, "Title Needed", "Specify what to remind you about.") to
                        "Please specify a title for the reminder (for example, 'File Vakalatnama tomorrow at 10:30 AM')."
                } else {
                    val targetDate = parseFlexibleIsoDate(call.date) ?: LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                    val targetTime = normalizeReminderTime24h(call.time)
                    saveReminder(
                        title = title,
                        dateIso = targetDate,
                        timeText = targetTime,
                        notes = call.notes
                    )
                    runCatching { LocalDate.parse(targetDate, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()?.let { parsed ->
                        _uiState.update {
                            it.copy(
                                selectedCalendarDate = parsed,
                                displayedMonth = YearMonth.from(parsed)
                            )
                        }
                    }
                    val prettyTime = formatReminderTime12h(targetTime)
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Reminder Added",
                        detail = "$title • $targetDate at $prettyTime",
                        targetTab = AppTab.MY_CASES
                    ) to "Created custom reminder \"$title\" on $targetDate at $prettyTime (Status: Pending checkbox on your Calendar)."
                }
            }

            "listReminders" -> {
                val startIso = parseFlexibleIsoDate(call.date)
                val endIso = parseFlexibleIsoDate(call.endDate)
                val q = call.query?.trim()?.lowercase().orEmpty()
                val filterMode = call.completedFilter?.uppercase() ?: "ALL"
                val matched = _uiState.value.reminders.filter { r ->
                    val statusOk = when (filterMode) {
                        "PENDING" -> !r.isCompleted
                        "COMPLETED" -> r.isCompleted
                        else -> true
                    }
                    val dateOk = when {
                        startIso != null && endIso != null -> r.dateIso >= startIso && r.dateIso <= endIso
                        startIso != null -> r.dateIso == startIso
                        else -> true
                    }
                    val queryOk = q.isBlank() ||
                        r.title.lowercase().contains(q) ||
                        (r.notes?.lowercase()?.contains(q) == true)
                    statusOk && dateOk && queryOk
                }
                val report = if (matched.isEmpty()) {
                    "No matching reminders found (total reminders: ${_uiState.value.reminders.size})."
                } else {
                    "Found ${matched.size} reminder(s): " + matched.take(15).joinToString("; ") { r ->
                        val mark = if (r.isCompleted) "[Completed]" else "[Pending]"
                        "$mark ${r.title} on ${r.dateIso} at ${r.formattedTime12h}" +
                            (r.notes?.let { " ($it)" } ?: "")
                    }
                }
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Reminders (${matched.size})",
                    detail = startIso ?: "All Dates",
                    targetTab = AppTab.MY_CASES
                ) to report
            }

            "toggleReminderComplete" -> {
                val lookup = listOfNotNull(call.reminderIdOrTitle, call.title, call.query)
                    .firstOrNull { it.isNotBlank() }.orEmpty()
                val target = findReminder(lookup)
                if (target == null) {
                    ExecutedAction(call.functionName, "Reminder Not Found", "No reminder matched '$lookup'.") to
                        "Could not find any reminder matching '$lookup'."
                } else {
                    val markDone = call.completed ?: !target.isCompleted
                    toggleReminderCompleted(target.id, markDone)
                    ExecutedAction(
                        toolName = call.functionName,
                        label = if (markDone) "Reminder Completed" else "Reminder Reopened",
                        detail = "${target.title} (${target.dateIso} ${target.formattedTime12h})",
                        targetTab = AppTab.MY_CASES
                    ) to if (markDone) {
                        "Checked off reminder \"${target.title}\" (${target.dateIso} at ${target.formattedTime12h}) as Completed."
                    } else {
                        "Unchecked reminder \"${target.title}\" (${target.dateIso} at ${target.formattedTime12h}) back to Pending."
                    }
                }
            }

            "updateReminder" -> {
                val lookup = listOfNotNull(call.reminderIdOrTitle, call.title, call.query)
                    .firstOrNull { it.isNotBlank() }.orEmpty()
                val target = findReminder(lookup)
                if (target == null) {
                    ExecutedAction(call.functionName, "Reminder Not Found", "No reminder matched '$lookup'.") to
                        "Could not find any reminder matching '$lookup' to update."
                } else {
                    val newTitle = call.title?.takeIf { it.isNotBlank() } ?: target.title
                    val newDate = parseFlexibleIsoDate(call.date) ?: target.dateIso
                    val newTime = if (!call.time.isNullOrBlank()) normalizeReminderTime24h(call.time) else target.timeText
                    val newNotes = call.notes ?: target.notes
                    saveReminder(
                        title = newTitle,
                        dateIso = newDate,
                        timeText = newTime,
                        notes = newNotes,
                        existingId = target.id
                    )
                    val prettyTime = formatReminderTime12h(newTime)
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Updated Reminder",
                        detail = "$newTitle • $newDate at $prettyTime",
                        targetTab = AppTab.MY_CASES
                    ) to "Updated reminder \"$newTitle\" to $newDate at $prettyTime."
                }
            }

            "deleteReminder" -> {
                val lookup = listOfNotNull(call.reminderIdOrTitle, call.title, call.query)
                    .firstOrNull { it.isNotBlank() }.orEmpty()
                val target = findReminder(lookup)
                if (target == null) {
                    ExecutedAction(call.functionName, "Reminder Not Found", "No reminder matched '$lookup'.") to
                        "Could not find any reminder matching '$lookup' to delete."
                } else {
                    deleteReminder(target.id)
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Deleted Reminder",
                        detail = "${target.title} (${target.dateIso})",
                        targetTab = AppTab.MY_CASES
                    ) to "Deleted reminder \"${target.title}\" (${target.dateIso} at ${target.formattedTime12h})."
                }
            }

            "listChatHistory" -> {
                val q = call.query?.trim()?.lowercase().orEmpty()
                val sessions = _uiState.value.chatSessions.filter { s ->
                    q.isBlank() ||
                        s.title.lowercase().contains(q) ||
                        s.preview.lowercase().contains(q) ||
                        s.messages.any { it.text.lowercase().contains(q) }
                }
                val report = if (sessions.isEmpty()) {
                    if (q.isBlank()) "No previous AI chat sessions saved yet."
                    else "No previous AI chat sessions matched '$q'."
                } else {
                    "Found ${sessions.size} saved AI chat session(s): " + sessions.take(10).joinToString("\n") { s ->
                        val matchingSnippet = if (q.isNotBlank()) {
                            s.messages.firstOrNull { it.text.lowercase().contains(q) }?.text?.take(120) ?: s.preview.take(100)
                        } else {
                            s.preview.take(100)
                        }
                        "- \"${s.title}\" (${formatEpochDateTime(s.updatedAtMillis)}, ${s.totalMessageCount} msgs): $matchingSnippet"
                    }
                }
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Searched Chat History (${sessions.size})",
                    detail = if (q.isBlank()) "All saved AI chats" else "Query: $q",
                    targetTab = AppTab.AI
                ) to report
            }

            "readChatSession" -> {
                val lookup = listOfNotNull(call.chatSessionIdOrTitle, call.title, call.query)
                    .firstOrNull { it.isNotBlank() }.orEmpty()
                val target = findChatSession(lookup)
                if (target == null) {
                    ExecutedAction(call.functionName, "Chat Not Found", "No saved chat matched '$lookup'.") to
                        "No previous AI chat session matched '$lookup'."
                } else {
                    val transcript = target.messages
                        .filter { it.id != "welcome" && it.text.isNotBlank() }
                        .takeLast(14)
                        .joinToString("\n") { m ->
                            val speaker = if (m.isUser) "User" else "eCourts AI"
                            "$speaker: ${m.text.take(450)}"
                        }
                        .ifBlank { "Session has no recorded messages." }
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Read Past Chat",
                        detail = "${target.title} (${formatEpochDateTime(target.updatedAtMillis)})",
                        targetTab = AppTab.AI
                    ) to "Transcript of previous chat \"${target.title}\" (${formatEpochDateTime(target.updatedAtMillis)}):\n$transcript"
                }
            }

            "openChatSession" -> {
                val lookup = listOfNotNull(call.chatSessionIdOrTitle, call.title, call.query)
                    .firstOrNull { it.isNotBlank() }.orEmpty()
                val target = findChatSession(lookup)
                if (target == null) {
                    ExecutedAction(call.functionName, "Chat Not Found", "No saved chat matched '$lookup'.") to
                        "Could not find a previous AI chat matching '$lookup' to open."
                } else {
                    openChatSession(target.id)
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Opened Past Chat",
                        detail = target.title,
                        targetTab = AppTab.AI
                    ) to "Switched to previous AI chat \"${target.title}\" (${formatEpochDateTime(target.updatedAtMillis)})."
                }
            }

            "startNewChat" -> {
                startNewAiChat()
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Started New Chat",
                    detail = "Previous conversation archived in Chat History",
                    targetTab = AppTab.AI
                ) to "Saved your previous conversation to AI Chat History and started a fresh chat."
            }

            "rememberFact" -> {
                val memContent = listOfNotNull(call.memoryContent, call.notes, call.query, call.title)
                    .firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                val memTitle = call.title?.trim()?.takeIf { it.isNotBlank() }
                    ?: memContent.take(44).ifBlank { "Saved Preference" }
                val cat = AiMemoryCategory.entries.firstOrNull {
                    it.name.equals(call.memoryCategory, ignoreCase = true)
                } ?: AiMemoryCategory.PREFERENCE
                if (memContent.isBlank()) {
                    ExecutedAction(call.functionName, "Memory Empty", "Specify what to remember.") to
                        "Tell me what preference, fact, or instruction you want me to remember."
                } else {
                    addOrUpdateAiMemory(
                        title = memTitle,
                        content = memContent,
                        category = cat,
                        isPinned = call.pinned ?: false,
                        source = "AI"
                    )
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Saved to Gemini Memory",
                        detail = "$memTitle (${cat.label})"
                    ) to "Stored in persistent Gemini Brain Memory: **$memTitle** — $memContent."
                }
            }

            "forgetMemory" -> {
                val q = listOfNotNull(call.query, call.title, call.memoryContent)
                    .firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                val match = _uiState.value.aiMemories.firstOrNull {
                    q.isNotBlank() && (it.title.contains(q, true) || it.content.contains(q, true) || it.id == q)
                }
                if (match == null) {
                    ExecutedAction(call.functionName, "Memory Not Found", "No memory matched '$q'.") to
                        "No stored Gemini Brain memory matched '$q'."
                } else {
                    deleteAiMemory(match.id)
                    ExecutedAction(call.functionName, "Memory Forgotten", match.title) to
                        "Removed \"${match.title}\" from Gemini Brain Memory."
                }
            }

            "listMemories" -> {
                val memories = _uiState.value.aiMemories
                val report = if (memories.isEmpty()) {
                    "Your Gemini Brain Memory Bank is currently empty. Tell me any preference, advocate detail, or rule to remember!"
                } else {
                    buildString {
                        appendLine("## Gemini Brain Adaptive Memory (${memories.size} saved)")
                        appendLine()
                        appendLine("| Memory | Category | Details | Status |")
                        appendLine("|---|---|---|---|")
                        memories.take(25).forEach { m ->
                            val status = if (!m.isActive) "Paused" else if (m.isPinned) "Pinned" else "Active"
                            appendLine("| **${m.title}** | ${m.category.label} | ${m.content} | $status |")
                        }
                    }
                }
                ExecutedAction(call.functionName, "Gemini Memory (${memories.size})", "Active adaptive memories") to report
            }

            "updateAiPersona" -> {
                val style = AiPersonaStyle.entries.firstOrNull {
                    it.name.equals(call.personaStyle, ignoreCase = true) ||
                        it.label.equals(call.personaStyle, ignoreCase = true)
                } ?: AiPersonaStyle.ADVOCATE_PRO
                updateAiPersona(style)
                ExecutedAction(call.functionName, "AI Persona Updated", style.label) to
                    "Switched Gemini Brain persona to **${style.label}** (${style.shortHint})."
            }

            "toggleAppSetting" -> {
                val key = listOfNotNull(call.settingKey, call.query, call.title)
                    .firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                val targetState = call.enabled ?: true
                val label = toggleAppSettingByKey(key, targetState)
                if (label == null) {
                    ExecutedAction(call.functionName, "Unknown Setting", key) to
                        "Could not match app setting '$key'. Open Settings to toggle any feature or Developer/Debug mode directly."
                } else {
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "$label: ${if (targetState) "ON" else "OFF"}",
                        detail = "Updated live in Settings"
                    ) to "Updated **$label** to **${if (targetState) "ON" else "OFF"}** immediately."
                }
            }

            "createAppScript" -> {
                val name = listOfNotNull(call.title, call.query)
                    .firstOrNull { it.isNotBlank() }?.trim() ?: "Custom AI Script"
                val desc = call.scriptDescription?.trim()?.ifBlank { null }
                    ?: "Custom extension script created by Gemini Brain."
                val trigger = ScriptTriggerEvent.entries.firstOrNull {
                    it.name.equals(call.triggerEvent, ignoreCase = true)
                } ?: ScriptTriggerEvent.MANUAL_QUICK_BUTTON
                val actionType = ScriptActionType.entries.firstOrNull {
                    it.name.equals(call.actionType, ignoreCase = true)
                } ?: ScriptActionType.RUN_AI_PROMPT
                val param1 = call.actionParam1?.trim()?.ifBlank { null }
                    ?: call.notes?.trim()?.ifBlank { null }
                    ?: "Summarize today's court schedule"
                val script = AppExtensionScript(
                    name = name,
                    description = desc,
                    trigger = trigger,
                    actions = listOf(
                        ScriptActionStep(
                            type = actionType,
                            param1 = param1,
                            param2 = call.actionParam2.orEmpty().trim()
                        )
                    ),
                    enabled = call.enabled ?: true,
                    isBuiltIn = false,
                    iconTag = "bolt"
                )
                saveAppScript(script)
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Installed Script: $name",
                    detail = "Trigger: ${trigger.label} • Action: ${actionType.label}"
                ) to "Created and installed App Extension Script **\"$name\"** (Trigger: **${trigger.label}**, Action: **${actionType.label}**). You can test, edit, or toggle it anytime in **Scripts & Extensions**."
            }

            "runAppScript" -> {
                val q = listOfNotNull(call.query, call.title)
                    .firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                val match = _uiState.value.appScripts.firstOrNull {
                    q.isNotBlank() && (it.id == q || it.name.contains(q, true))
                }
                if (match == null) {
                    ExecutedAction(call.functionName, "Script Not Found", q) to
                        "No installed App Script matched '$q'."
                } else {
                    val runId = "ai_${match.id}_${UUID.randomUUID().toString().take(8)}"
                    val result = extensionWorkflowEngine.execute(
                        runId = runId,
                        script = match,
                        triggerLabel = "AI Tool",
                        extraVars = emptyMap(),
                        allowAiPromptDispatch = false
                    )
                    recordWorkflowCompletion(match, result, publishDebugResult = false)
                    val outcome = result.summary
                    ExecutedAction(call.functionName, "Ran Script: ${match.name}", outcome.take(70)) to
                        "Executed App Script **\"${match.name}\"** (${result.durationMs}ms): $outcome"
                }
            }

            "toggleAppScript" -> {
                val q = listOfNotNull(call.query, call.title)
                    .firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                val targetState = call.enabled ?: true
                val match = _uiState.value.appScripts.firstOrNull {
                    q.isNotBlank() && (it.id == q || it.name.contains(q, true))
                }
                if (match == null) {
                    ExecutedAction(call.functionName, "Script Not Found", q) to
                        "No installed App Script matched '$q'."
                } else {
                    toggleAppScriptEnabled(match.id, targetState)
                    ExecutedAction(
                        call.functionName,
                        "Script ${if (targetState) "Enabled" else "Disabled"}",
                        match.name
                    ) to "Set App Script **\"${match.name}\"** to **${if (targetState) "ON" else "OFF"}**."
                }
            }

            "listAppScripts" -> {
                val scripts = _uiState.value.appScripts
                val report = buildString {
                    appendLine("## Installed App Scripts & Extensions (${scripts.size})")
                    appendLine()
                    appendLine("| Extension | Trigger | Status | Runs |")
                    appendLine("|---|---|---|---|")
                    scripts.forEach { s ->
                        appendLine("| **${s.name}** | ${s.trigger.badge} | ${if (s.enabled) "Active" else "Paused"} | ${s.runCount} |")
                    }
                }
                ExecutedAction(call.functionName, "App Scripts (${scripts.size})", "Extensions Studio") to report
            }

            else -> {
                ExecutedAction(call.functionName, call.functionName, "Action acknowledged.") to
                    "Unhandled action ${call.functionName}."
            }
        }
    }

    private fun pickBestOption(options: List<ECourtsOption>, preferred: String?): ECourtsOption? {
        if (options.isEmpty()) return null
        val pref = preferred?.trim()
        if (pref.isNullOrBlank()) return null
        val escaped = Regex.escape(pref)
        val wordBoundaryRegex = Regex("\\b$escaped\\b", RegexOption.IGNORE_CASE)
        return options.firstOrNull { it.label.equals(pref, ignoreCase = true) }
            ?: options.firstOrNull {
                val lbl = it.label.trim()
                lbl.startsWith("$pref -", ignoreCase = true) ||
                    lbl.startsWith("$pref-", ignoreCase = true) ||
                    lbl.startsWith("$pref ", ignoreCase = true) ||
                    lbl.startsWith("$pref(", ignoreCase = true)
            }
            ?: options.firstOrNull { wordBoundaryRegex.containsMatchIn(it.label) }
            ?: options.firstOrNull { it.label.startsWith(pref, ignoreCase = true) }
            ?: options.firstOrNull { it.label.contains(pref, ignoreCase = true) }
    }

    private fun currentClockLabel(): String =
        LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a"))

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

    // ═══════════════════════════════════════════════════════════════════════════════
    // eCOURTS AI v2.0 MAJOR RELEASE — ADVOCATE SUITE, ALARMS, WIDGET & SMART TOOLS
    // ═══════════════════════════════════════════════════════════════════════════════

    fun dismissWhatsNewV2() {
        localSettings?.markWhatsNewV2Seen()
        _uiState.update { it.copy(showWhatsNewV2Dialog = false) }
    }

    fun openWhatsNewV2() {
        _uiState.update { it.copy(showWhatsNewV2Dialog = true) }
    }

    fun updateAutoHearingAlarmConfig(config: AutoHearingAlarmConfig) {
        localSettings?.saveAutoHearingAlarmConfig(config)
        _uiState.update { it.copy(autoHearingAlarmConfig = config) }
        val scheduledCount = syncAutoHearingAlarmsAndWidget(
            cases = currentCasesList(),
            reminders = _uiState.value.reminders,
            config = config
        )
        showMessage(
            if (config.enabled) {
                "Auto Hearing Alarms enabled ($scheduledCount upcoming alarm(s) scheduled)."
            } else {
                "Auto Hearing Alarms paused."
            }
        )
    }

    fun updateReadingFontScale(scale: Float) {
        val clamped = scale.coerceIn(0.85f, 1.35f)
        localSettings?.saveReadingFontScale(clamped)
        _uiState.update { it.copy(readingFontScale = clamped) }
    }

    fun toggleCourtroomLowGlare(enabled: Boolean) {
        localSettings?.setCourtroomLowGlareEnabled(enabled)
        _uiState.update { it.copy(courtroomLowGlareMode = enabled) }
    }

    fun saveCaseAdvocateExtras(extras: CaseAdvocateExtras) {
        if (extras.caseId.isBlank()) return
        val updated = _uiState.value.caseExtrasById.toMutableMap().apply {
            put(extras.caseId, extras)
        }
        _uiState.update { it.copy(caseExtrasById = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveCaseExtras(currentUserId, updated)
        }
    }

    fun openLegalDraftingForCase(caseId: String) {
        _uiState.update {
            it.copy(
                draftPrefillCaseId = caseId,
                activeDrawerDestination = DrawerDestination.LEGAL_DRAFTING
            )
        }
    }

    fun askAiFromTool(prompt: String, context: Context? = null) {
        _uiState.update {
            it.copy(
                activeDrawerDestination = null,
                activeCaseHistory = null,
                activeLivePortal = null,
                activeTab = AppTab.AI
            )
        }
        sendAiPrompt(prompt, context ?: appContext)
    }

    fun requestTodaysCourtBrief(context: Context? = null) {
        val today = LocalDate.now()
        val todayIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val tomorrowIso = today.plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
        val allCases = currentCasesList()
        val todayCases = allCases.filter { it.nextHearingDate == todayIso }
        val tomorrowCases = allCases.filter { it.nextHearingDate == tomorrowIso }
        val pendingReminders = _uiState.value.reminders.filter { !it.isCompleted }
        val todayReminders = pendingReminders.filter { it.dateIso == todayIso }
        val todayHoliday = holidaysState.value.firstOrNull { it.dateIso == todayIso }
        val unreadUpdates = _uiState.value.caseExtrasById.values.count { it.hasUnreadChangeAlert }

        val prompt = buildString {
            appendLine("Prepare my structured Morning Court Docket Brief for today ($todayIso).")
            if (todayHoliday != null) {
                appendLine("NOTE: Today is marked as a Court Holiday (${todayHoliday.reason}). Warn me about any hearings scheduled today.")
            }
            appendLine("Today's Hearings (${todayCases.size}):")
            if (todayCases.isEmpty()) {
                appendLine("- None scheduled for today.")
            } else {
                todayCases.forEach { c ->
                    appendLine("- ${c.caseNumber} (${c.title}) at ${c.courtComplex ?: c.district} | Stage: ${c.stage ?: "TBD"} | Notes: ${c.notes ?: "None"}")
                }
            }
            appendLine("Tomorrow's Hearings (${tomorrowCases.size}):")
            tomorrowCases.take(5).forEach { c ->
                appendLine("- ${c.caseNumber} (${c.title}) | Stage: ${c.stage ?: "TBD"}")
            }
            appendLine("Today's Pending Reminders (${todayReminders.size}) / Total Pending (${pendingReminders.size}):")
            todayReminders.forEach { r ->
                appendLine("- [${r.formattedTime12h}] ${r.title}${r.notes?.let { ": $it" }.orEmpty()}")
            }
            if (unreadUpdates > 0) {
                appendLine("Unread Case Change Alerts: $unreadUpdates case(s) have updated dates/stages.")
            }
            appendLine("Give me a crisp courtroom-ready priority checklist, preparation points per hearing, and urgent filing/reminder actions.")
        }
        askAiFromTool(prompt, context)
    }

    fun enhanceLegalDraftWithAi(
        template: LegalDraftTemplate,
        savedCase: SavedCase?,
        draftText: String,
        context: Context? = null
    ) {
        val caseLabel = savedCase?.let { "${it.caseNumber} (${it.title})" } ?: "a fresh Indian court matter"
        val prompt = buildString {
            appendLine("Polish and strengthen this Indian court ${template.title} draft for $caseLabel.")
            appendLine("Keep proper Indian court formatting, prayer clause, verification, and cite relevant current BNS/BNSS/BSA or CPC provisions where helpful.")
            appendLine()
            append(draftText.take(3500))
        }
        askAiFromTool(prompt, context)
    }

    fun summarizeVoiceNoteWithAi(
        savedCase: SavedCase,
        note: CaseVoiceNote,
        context: Context? = null
    ) {
        val prompt = buildString {
            appendLine("Structure my post-hearing voice note for case ${savedCase.caseNumber} (${savedCase.title}, CNR: ${savedCase.cnrNumber ?: "N/A"}) dated ${note.hearingDateIso} into:")
            appendLine("1. Concise Courtroom Hearing Minutes")
            appendLine("2. Directions / Orders Passed")
            appendLine("3. Next Action Items & Client Update summary")
            appendLine()
            appendLine("Voice Note Transcript:")
            append(note.rawTranscript)
        }
        askAiFromTool(prompt, context)
    }

    fun scheduleQuickReminderAlarm(title: String, dateIso: String, notes: String) {
        saveReminder(
            title = title,
            dateIso = dateIso,
            timeText = "09:00",
            notes = notes
        )
    }

    fun shareCaseWhatsAppUpdate(context: Context, savedCase: SavedCase) {
        val extras = _uiState.value.caseExtrasById[savedCase.id] ?: CaseAdvocateExtras(caseId = savedCase.id)
        val message = LegalDraftBuilder.buildWhatsAppClientUpdate(savedCase, extras)
        val cleanPhone = extras.clientPhone.filter { it.isDigit() }
        val waPhone = if (cleanPhone.length == 10) "91$cleanPhone" else cleanPhone
        val openedWa = if (waPhone.length >= 10) {
            runCatching {
                val encoded = URLEncoder.encode(message, "UTF-8")
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waPhone?text=$encoded")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }.isSuccess
        } else {
            false
        }
        if (!openedWa) {
            runCatching {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                }
                context.startActivity(
                    Intent.createChooser(share, "Share Client Hearing Update").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }.onFailure {
                showMessage("Could not open share sheet on this device.")
            }
        }
    }

    fun batchRefreshSavedCases() {
        val cases = currentCasesList()
        if (cases.isEmpty()) {
            showMessage("No saved cases yet to refresh.")
            return
        }
        _uiState.update { it.copy(isBatchRefreshingCases = true) }
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()
                val currentExtras = _uiState.value.caseExtrasById.toMutableMap()
                var changedCount = 0

                cases.forEach { saved ->
                    val prev = currentExtras[saved.id] ?: CaseAdvocateExtras(
                        caseId = saved.id,
                        lastKnownHearingDate = saved.nextHearingDate,
                        lastKnownStage = saved.stage
                    )
                    // Check if any freshly fetched AI/History record exists for this CNR or case number
                    val fetchedHistory = saved.cnrNumber?.let { aiFetchedHistoriesByCnr[it.uppercase()] }
                    val liveHearingIso = fetchedHistory?.nextHearingDate?.let { parseFlexibleIsoDate(it) }
                    val effectiveHearing = liveHearingIso ?: saved.nextHearingDate
                    val effectiveStage = fetchedHistory?.caseStage?.takeIf { it.isNotBlank() } ?: saved.stage

                    val diffs = mutableListOf<String>()
                    if (!prev.lastKnownHearingDate.isNullOrBlank() &&
                        !effectiveHearing.isNullOrBlank() &&
                        prev.lastKnownHearingDate != effectiveHearing
                    ) {
                        diffs += "Hearing Date: ${prev.lastKnownHearingDate} → $effectiveHearing"
                    }
                    if (!prev.lastKnownStage.isNullOrBlank() &&
                        !effectiveStage.isNullOrBlank() &&
                        !prev.lastKnownStage.equals(effectiveStage, ignoreCase = true)
                    ) {
                        diffs += "Stage: ${prev.lastKnownStage} → $effectiveStage"
                    }
                    if (fetchedHistory != null && fetchedHistory.interimOrders.size > prev.lastKnownOrderCount && prev.lastKnownOrderCount > 0) {
                        diffs += "New Interim Order(s): ${prev.lastKnownOrderCount} → ${fetchedHistory.interimOrders.size}"
                    }

                    if (diffs.isNotEmpty()) {
                        changedCount++
                        currentExtras[saved.id] = prev.copy(
                            hasUnreadChangeAlert = true,
                            changeAlertSummary = diffs.joinToString(" • "),
                            lastCheckedAtMillis = now,
                            lastKnownHearingDate = effectiveHearing,
                            lastKnownStage = effectiveStage,
                            lastKnownOrderCount = fetchedHistory?.interimOrders?.size ?: prev.lastKnownOrderCount
                        )
                    } else {
                        currentExtras[saved.id] = prev.copy(
                            lastCheckedAtMillis = now,
                            lastKnownHearingDate = effectiveHearing,
                            lastKnownStage = effectiveStage,
                            lastKnownOrderCount = fetchedHistory?.interimOrders?.size ?: prev.lastKnownOrderCount
                        )
                    }
                }

                _uiState.update {
                    it.copy(
                        caseExtrasById = currentExtras,
                        isBatchRefreshingCases = false
                    )
                }
                withContext(Dispatchers.IO) {
                    localUserDataStore?.saveCaseExtras(currentUserId, currentExtras)
                }
                syncAutoHearingAlarmsAndWidget(cases, _uiState.value.reminders, _uiState.value.autoHearingAlarmConfig)
                showMessage(
                    if (changedCount > 0) {
                        "Checked ${cases.size} case(s): $changedCount update alert(s) detected!"
                    } else {
                        "Checked ${cases.size} saved case(s) — all hearings, alarms & widget are up to date."
                    }
                )
            } catch (e: Exception) {
                _uiState.update { it.copy(isBatchRefreshingCases = false) }
                showMessage("Could not complete batch check: ${e.localizedMessage ?: "error"}")
            }
        }
    }

    fun dismissCaseChangeAlert(caseId: String) {
        val prev = _uiState.value.caseExtrasById[caseId] ?: return
        val updated = _uiState.value.caseExtrasById.toMutableMap().apply {
            put(caseId, prev.copy(hasUnreadChangeAlert = false))
        }
        _uiState.update { it.copy(caseExtrasById = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveCaseExtras(currentUserId, updated)
        }
    }

    fun clearAllCaseChangeAlerts() {
        val updated = _uiState.value.caseExtrasById.mapValues { (_, extras) ->
            extras.copy(hasUnreadChangeAlert = false)
        }
        _uiState.update { it.copy(caseExtrasById = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveCaseExtras(currentUserId, updated)
        }
        showMessage("All case change alerts marked as reviewed.")
    }

    fun searchClipboardCnr(cnr: String) {
        val cleanCnr = cnr.trim().uppercase()
        if (cleanCnr.length < 16) return
        _uiState.update {
            it.copy(
                activeDrawerDestination = null,
                activeCaseHistory = null,
                activeLivePortal = null,
                activeTab = AppTab.CASE_STATUS,
                activeSearchMode = CaseSearchMode.CNR_NUMBER,
                caseStatusQuery = cleanCnr,
                caseStatusValidationError = null
            )
        }
        openCaseSearchMode(CaseSearchMode.CNR_NUMBER)
        _uiState.update { it.copy(caseStatusQuery = cleanCnr) }
        showMessage("Loaded CNR $cleanCnr — enter CAPTCHA to fetch live case status.")
    }

    private fun syncAutoHearingAlarmsAndWidget(
        cases: List<SavedCase>,
        reminders: List<CalendarReminder>,
        config: AutoHearingAlarmConfig
    ): Int {
        val ctx = appContext ?: return 0
        val today = LocalDate.now()
        val todayIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)

        val currentState = _uiState.value
        val extrasById = currentState.caseExtrasById

        val upcomingTargets = cases.mapNotNull { c ->
            val dateIso = c.nextHearingDate?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val parsed = runCatching { LocalDate.parse(dateIso, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
                ?: return@mapNotNull null
            if (parsed.isBefore(today)) return@mapNotNull null
            CachedHearingAlarmTarget(
                caseId = c.id,
                caseNumber = c.caseNumber,
                title = c.title,
                nextHearingDateIso = dateIso,
                courtHall = c.courtHall?.takeIf { it.isNotBlank() } ?: c.courtComplex ?: c.district,
                stage = c.stage.orEmpty(),
                cnrNumber = c.cnrNumber.orEmpty(),
                status = c.status,
                hasUnreadChangeAlert = extrasById[c.id]?.hasUnreadChangeAlert == true
            )
        }.sortedBy { it.nextHearingDateIso }

        val savedCasesSummary = cases.take(120).map { c ->
            CachedHearingAlarmTarget(
                caseId = c.id,
                caseNumber = c.caseNumber,
                title = c.title,
                nextHearingDateIso = c.nextHearingDate?.trim().orEmpty(),
                courtHall = c.courtHall?.takeIf { it.isNotBlank() } ?: c.courtComplex ?: c.district,
                stage = c.stage.orEmpty(),
                cnrNumber = c.cnrNumber.orEmpty(),
                status = c.status,
                hasUnreadChangeAlert = extrasById[c.id]?.hasUnreadChangeAlert == true
            )
        }

        val quickScripts = currentState.appScripts
            .filter { it.enabled }
            .take(12)
            .map { script ->
                WidgetQuickScriptItem(
                    id = script.id,
                    name = script.name,
                    iconTag = script.iconTag,
                    isBuiltInFallback = false,
                    fallbackAction = ""
                )
            }

        val scheduledCount = ReminderAlarmScheduler.syncAutoHearingAlarms(ctx, upcomingTargets, config)

        val todayCases = upcomingTargets.filter { it.nextHearingDateIso == todayIso }
        val nextHearing = todayCases.firstOrNull() ?: upcomingTargets.firstOrNull()
        val pendingReminders = reminders.filter { !it.isCompleted }
        val nextReminder = pendingReminders
            .sortedWith(compareBy<CalendarReminder>({ it.dateIso }, { it.timeText }))
            .firstOrNull { it.dateIso >= todayIso }

        val snapshot = WidgetDocketSnapshot(
            updatedDateIso = todayIso,
            todaysHearingsCount = todayCases.size,
            pendingRemindersCount = pendingReminders.size,
            totalSavedCasesCount = cases.size,
            nextHearingTitle = nextHearing?.let { "${it.caseNumber} • ${it.title}" }.orEmpty(),
            nextHearingSubtitle = nextHearing?.let {
                listOf(it.nextHearingDateIso, it.courtHall, it.stage).filter { s -> s.isNotBlank() }.joinToString(" • ")
            }.orEmpty(),
            nextReminderTitle = nextReminder?.title.orEmpty(),
            nextReminderTimeLabel = nextReminder?.let {
                if (it.dateIso == todayIso) it.formattedTime12h else "${it.dateIso} ${it.formattedTime12h}"
            }.orEmpty(),
            upcomingHearings = upcomingTargets.take(30),
            savedCasesSummary = savedCasesSummary,
            quickScripts = quickScripts
        )

        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveWidgetDocketSnapshot(snapshot)
            TodayDocketWidgetProvider.updateAllWidgets(ctx)
        }
        return scheduledCount
    }

    // ═══════════════════════════════════════════════════════════════════════════════
    // eCOURTS AI v3.0 MAJOR RELEASE — GEMINI BRAIN MEMORY, MASTER SETTINGS,
    // SMART CIVIL/CRIMINAL AUTO-SWITCH & CHROME-STYLE APP SCRIPTS ENGINE
    // ═══════════════════════════════════════════════════════════════════════════════

    fun dismissCauseListAutoSwitchBanner() {
        _uiState.update { it.copy(causeListAutoSwitchBanner = null) }
    }

    /**
     * Strips conversational question fillers ("next date of", "status of", "tell me", etc.)
     * so prompts like "Tell the next date of suo motto" extract clean "suo motto".
     */
    private fun sanitizePartyNameQuery(raw: String): String {
        return raw
            .replace(Regex("\\b(19\\d{2}|20\\d{2})\\b"), " ")
            .replace(
                Regex(
                    "\\b(search|find|check|get|show|explain|fetch|lookup|latest|next|date|dates|hearing|hearings|when|what|where|which|who|is|was|will|be|are|stage|listed|upcoming|scheduled|today|tomorrow|yesterday|court|case|cases|order|orders|copy|pdf|details|detail|status|party|name|number|no|by|for|of|in|on|from|to|the|a|an|and|or|its|their|this|that|my|please|pls|tell|me|give|also|want|need|see|view|download|read|all|related|any|about|with|pending|disposed|both|year|accurate|accurately|live|ecourts)\\b",
                    RegexOption.IGNORE_CASE
                ),
                " "
            )
            .replace(Regex("[^A-Za-z.\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun scoreCourtOptionForListType(label: String, type: CauseListType): Int =
        CauseListSmartSwitcher.scoreCourtOptionForListType(label, type)

    private fun pickBestCourtForListType(courts: List<ECourtsOption>, type: CauseListType): ECourtsOption? =
        CauseListSmartSwitcher.pickBestCourtForListType(courts, type)

    // --- Master App Customization & Developer/Debug Mode Controls ---

    fun updateAppCustomizationConfig(transform: (AppCustomizationConfig) -> AppCustomizationConfig) {
        val prev = _uiState.value.appConfig
        val updated = transform(prev)
        localSettings?.saveAppCustomizationConfig(updated)
        _uiState.update {
            it.copy(
                appConfig = updated,
                debugTelemetry = it.debugTelemetry.copy(lastEventLabel = "Config Updated")
            )
        }
        if (prev.launcherShortcutsSyncEnabled != updated.launcherShortcutsSyncEnabled ||
            prev.quickSettingsTileMode != updated.quickSettingsTileMode
        ) {
            syncShortcutSurfaces(_uiState.value.shortcuts, updated)
        }
        if (prev.shortcutCloudSyncEnabled != updated.shortcutCloudSyncEnabled) {
            if (updated.shortcutCloudSyncEnabled) {
                startRealtimeShortcutsSync()
                syncShortcutsNowWithCloud(silent = true)
            } else {
                realtimeShortcutsSyncJob?.cancel()
                realtimeShortcutsSyncJob = null
            }
        }
    }

    fun resetAppCustomizationToDefaults() {
        val defaults = AppCustomizationConfig()
        localSettings?.saveAppCustomizationConfig(defaults)
        _uiState.update { it.copy(appConfig = defaults) }
        showMessage("Reset all app customization & developer toggles to defaults.")
    }

    fun updateAiPersona(style: AiPersonaStyle) {
        updateAppCustomizationConfig { it.copy(aiPersonaStyle = style) }
        showMessage("Gemini Brain persona set to ${style.label}.")
    }

    fun toggleAppSettingByKey(rawKey: String, enabled: Boolean): String? {
        val k = rawKey.lowercase().replace(Regex("[^a-z0-9]"), "")
        val label: String
        when {
            k.contains("syncdistrict") || k == "districtsync" -> {
                toggleCourtTierSync(CourtTier.DISTRICT_COURT, enabled)
                return "District Courts Live Sync"
            }
            k.contains("syncsupreme") || k == "supremesync" -> {
                toggleCourtTierSync(CourtTier.SUPREME_COURT, enabled)
                return "Supreme Court Live Sync"
            }
            k.contains("synchigh") || k == "highsync" -> {
                toggleCourtTierSync(CourtTier.HIGH_COURT, enabled)
                return "High Courts Live Sync"
            }
            k.contains("geminibrain") || k == "fullbrain" -> {
                updateAppCustomizationConfig { it.copy(fullGeminiBrainMode = enabled) }
                label = "Full Gemini Brain Mode"
            }
            k.contains("memory") -> {
                updateAppCustomizationConfig { it.copy(adaptiveMemoryEnabled = enabled) }
                label = "Adaptive Long-Term Memory"
            }
            k.contains("autolearn") -> {
                updateAppCustomizationConfig { it.copy(autoLearnPreferences = enabled) }
                label = "Auto-Learn Preferences"
            }
            k.contains("docx") || k.contains("pdfpreview") -> {
                updateAppCustomizationConfig { it.copy(inlineDocxPdfPreviewEnabled = enabled) }
                label = "Inline DOCX & PDF Preview"
            }
            k.contains("stream") -> {
                updateAppCustomizationConfig { it.copy(streamingResponsesEnabled = enabled) }
                label = "Live Streaming Replies"
            }
            k.contains("quickchip") || k.contains("chips") -> {
                updateAppCustomizationConfig { it.copy(quickActionChipsEnabled = enabled) }
                label = "AI Quick-Action Chips"
            }
            k.contains("autosavechat") || k.contains("chathistory") -> {
                updateAppCustomizationConfig { it.copy(autoSaveChatHistory = enabled) }
                label = "Auto-Save Chat History"
            }
            k.contains("civil") || k.contains("criminal") || k.contains("autoswitch") -> {
                updateAppCustomizationConfig { it.copy(smartCivilCriminalAutoSwitch = enabled) }
                label = "Smart Civil/Criminal Court Auto-Switch"
            }
            k.contains("partyclean") || k.contains("queryclean") -> {
                updateAppCustomizationConfig { it.copy(smartPartyQueryCleaner = enabled) }
                label = "Smart Party Query Cleaner"
            }
            k.contains("savedfirst") || k.contains("checksaved") -> {
                updateAppCustomizationConfig { it.copy(checkSavedCasesBeforeLiveLookup = enabled) }
                label = "Check My Cases Before Live CAPTCHA"
            }
            k.contains("clipboard") || k.contains("cnrdetector") -> {
                updateAppCustomizationConfig { it.copy(smartClipboardCnrDetector = enabled) }
                label = "Smart Clipboard CNR Detector"
            }
            k.contains("anim") || k.contains("motion") -> {
                updateAppCustomizationConfig { it.copy(judicialAnimationsEnabled = enabled) }
                label = "Judicial Motion & Animations"
            }
            k.contains("table") || k.contains("richtext") -> {
                updateAppCustomizationConfig { it.copy(richAiTablesAndColorsEnabled = enabled) }
                label = "Rich AI Tables & Colors"
            }
            k.contains("compact") -> {
                updateAppCustomizationConfig { it.copy(compactChatBubbles = enabled) }
                label = "Compact Chat Bubbles"
            }
            k.contains("haptic") -> {
                updateAppCustomizationConfig { it.copy(hapticFeedbackEnabled = enabled) }
                label = "Haptic Feedback"
            }
            k.contains("developermode") || k == "devmode" || k == "debugmode" -> {
                updateAppCustomizationConfig {
                    it.copy(
                        developerModeEnabled = enabled,
                        showLiveDebugHud = if (enabled) it.showLiveDebugHud else false
                    )
                }
                label = "Developer & Debug Mode"
            }
            k.contains("toolbadge") -> {
                updateAppCustomizationConfig { it.copy(showAiToolCallBadges = enabled) }
                label = "Show AI Tool Badges"
            }
            k.contains("hud") || k.contains("debughud") -> {
                updateAppCustomizationConfig {
                    it.copy(
                        developerModeEnabled = if (enabled) true else it.developerModeEnabled,
                        showLiveDebugHud = enabled
                    )
                }
                label = "Live Debug HUD"
            }
            k.contains("verbose") -> {
                updateAppCustomizationConfig { it.copy(verboseSyncDiagnostics = enabled) }
                label = "Verbose Sync Diagnostics"
            }
            k.contains("script") || k.contains("extension") -> {
                updateAppCustomizationConfig { it.copy(appScriptsEngineEnabled = enabled) }
                label = "App Scripts & Extensions Engine"
            }
            else -> return null
        }
        showMessage("$label turned ${if (enabled) "ON" else "OFF"}.")
        return label
    }

    // --- Gemini Brain Persistent Adaptive Memory CRUD ---

    fun addOrUpdateAiMemory(
        title: String,
        content: String,
        category: AiMemoryCategory = AiMemoryCategory.PREFERENCE,
        isPinned: Boolean = false,
        source: String = "USER",
        existingId: String? = null
    ) {
        val cleanTitle = title.trim().ifBlank { content.trim().take(42) }
        val cleanContent = content.trim()
        if (cleanContent.isBlank()) return
        val now = System.currentTimeMillis()
        val current = _uiState.value.aiMemories.toMutableList()
        val matchIdx = current.indexOfFirst {
            (existingId != null && it.id == existingId) ||
                it.title.equals(cleanTitle, ignoreCase = true)
        }
        val item = if (matchIdx >= 0) {
            current[matchIdx].copy(
                title = cleanTitle,
                content = cleanContent,
                category = category,
                isPinned = isPinned,
                isActive = true,
                updatedAtMillis = now
            )
        } else {
            AiMemoryItem(
                title = cleanTitle,
                content = cleanContent,
                category = category,
                isPinned = isPinned,
                isActive = true,
                source = source,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        }
        if (matchIdx >= 0) current[matchIdx] = item else current.add(0, item)
        val sorted = current.sortedWith(compareByDescending<AiMemoryItem> { it.isPinned }.thenByDescending { it.updatedAtMillis })
        _uiState.update { it.copy(aiMemories = sorted) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAiMemories(currentUserId, sorted)
        }
    }

    fun deleteAiMemory(memoryId: String) {
        val updated = _uiState.value.aiMemories.filterNot { it.id == memoryId }
        _uiState.update { it.copy(aiMemories = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAiMemories(currentUserId, updated)
        }
        showMessage("Deleted memory from Gemini Brain.")
    }

    fun toggleAiMemoryPin(memoryId: String) {
        val updated = _uiState.value.aiMemories
            .map { if (it.id == memoryId) it.copy(isPinned = !it.isPinned, updatedAtMillis = System.currentTimeMillis()) else it }
            .sortedWith(compareByDescending<AiMemoryItem> { it.isPinned }.thenByDescending { it.updatedAtMillis })
        _uiState.update { it.copy(aiMemories = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAiMemories(currentUserId, updated)
        }
    }

    fun toggleAiMemoryActive(memoryId: String) {
        val updated = _uiState.value.aiMemories
            .map { if (it.id == memoryId) it.copy(isActive = !it.isActive, updatedAtMillis = System.currentTimeMillis()) else it }
        _uiState.update { it.copy(aiMemories = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAiMemories(currentUserId, updated)
        }
    }

    fun clearAllAiMemories() {
        _uiState.update { it.copy(aiMemories = emptyList()) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAiMemories(currentUserId, emptyList())
        }
        showMessage("Cleared Gemini Brain Memory Bank.")
    }

    // --- Chrome-Extension-Style App Scripts Engine 2.0 CRUD, Permissions, Backup & Event Execution ---

    fun saveAppScript(script: AppExtensionScript) {
        val inferred = script.requiredPermissions()
        val normalized = script.copy(
            permissions = inferred,
            grantedPermissions = if (script.grantedPermissions.isEmpty() && !script.isBuiltIn) {
                inferred.filterNot { it.isSensitive }.toSet()
            } else {
                script.grantedPermissions.intersect(inferred)
            }
        )
        val current = _uiState.value.appScripts.toMutableList()
        val idx = current.indexOfFirst { it.id == normalized.id }
        if (idx >= 0) current[idx] = normalized else current.add(0, normalized)
        _uiState.update { it.copy(appScripts = current) }
        syncStaticUiButtonsFromScripts(current)
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAppScripts(currentUserId, current)
        }
        showMessage("Saved extension \"${normalized.name}\".")
    }

    fun validateScriptJsonInput(rawJson: String): ExtensionValidationResult {
        val installedIds = _uiState.value.appScripts.map { it.id }.toSet()
        return validateExtensionJson(rawJson, installedIds)
    }

    fun importAppScriptJson(rawJson: String, grantedPermissionsOverride: Set<ExtensionPermission>? = null) {
        val validation = validateScriptJsonInput(rawJson)
        if (!validation.isValid || validation.parsedScript == null) {
            showMessage("Invalid extension JSON: ${validation.errors.firstOrNull() ?: "check syntax"}")
            return
        }
        val parsed = validation.parsedScript
        val granted = grantedPermissionsOverride ?: parsed.grantedPermissions
        val installed = parsed.copy(
            id = UUID.randomUUID().toString(),
            isBuiltIn = false,
            grantedPermissions = granted
        )
        saveAppScript(installed)
        extensionPermissionManager.recordAudit(
            ExtensionAuditEntry(
                scriptId = installed.id,
                scriptName = installed.name,
                category = "MIGRATION",
                action = "IMPORT_JSON",
                detail = "Imported schema v${validation.detectedSchemaVersion} -> v${installed.schemaVersion} with ${granted.size}/${installed.requiredPermissions().size} permissions granted.",
                allowed = true
            )
        )
    }

    fun toggleScriptPermission(scriptId: String, permission: ExtensionPermission, granted: Boolean) {
        var targetName = ""
        val updated = _uiState.value.appScripts.map { script ->
            if (script.id == scriptId) {
                targetName = script.name
                val nextPerms = if (granted) script.grantedPermissions + permission else script.grantedPermissions - permission
                script.copy(grantedPermissions = nextPerms)
            } else script
        }
        _uiState.update { it.copy(appScripts = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAppScripts(currentUserId, updated)
        }
        extensionPermissionManager.recordAudit(
            ExtensionAuditEntry(
                scriptId = scriptId,
                scriptName = targetName.ifBlank { scriptId },
                category = "PERMISSION",
                action = if (granted) "GRANT_${permission.name}" else "REVOKE_${permission.name}",
                detail = if (granted) "User granted ${permission.label}" else "User revoked ${permission.label}",
                allowed = granted
            )
        )
    }

    fun grantAllScriptPermissions(scriptId: String) {
        var targetName = ""
        val updated = _uiState.value.appScripts.map { script ->
            if (script.id == scriptId) {
                targetName = script.name
                script.copy(grantedPermissions = script.requiredPermissions())
            } else script
        }
        _uiState.update { it.copy(appScripts = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAppScripts(currentUserId, updated)
        }
        extensionPermissionManager.recordAudit(
            ExtensionAuditEntry(
                scriptId = scriptId,
                scriptName = targetName.ifBlank { scriptId },
                category = "PERMISSION",
                action = "GRANT_ALL",
                detail = "User granted all requested permissions.",
                allowed = true
            )
        )
        showMessage("Granted all requested permissions for \"$targetName\".")
    }

    fun revokeAllScriptPermissions(scriptId: String) {
        var targetName = ""
        val updated = _uiState.value.appScripts.map { script ->
            if (script.id == scriptId) {
                targetName = script.name
                script.copy(grantedPermissions = emptySet())
            } else script
        }
        _uiState.update { it.copy(appScripts = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAppScripts(currentUserId, updated)
        }
        extensionPermissionManager.recordAudit(
            ExtensionAuditEntry(
                scriptId = scriptId,
                scriptName = targetName.ifBlank { scriptId },
                category = "PERMISSION",
                action = "REVOKE_ALL",
                detail = "User revoked all permissions.",
                allowed = false
            )
        )
        showMessage("Revoked all permissions for \"$targetName\".")
    }

    fun exportAllScriptsBackupJson(): String = exportExtensionsBackupJson(_uiState.value.appScripts)

    fun restoreScriptsFromBackupJson(rawJson: String) {
        importExtensionsBackupJson(rawJson)
            .onSuccess { restored ->
                if (restored.isEmpty()) {
                    showMessage("Backup contained 0 extensions.")
                    return@onSuccess
                }
                val merged = _uiState.value.appScripts.associateBy { it.id }.toMutableMap()
                restored.forEach { merged[it.id] = it }
                val finalList = merged.values.toList()
                _uiState.update { it.copy(appScripts = finalList) }
                syncStaticUiButtonsFromScripts(finalList)
                viewModelScope.launch(Dispatchers.IO) {
                    localUserDataStore?.saveAppScripts(currentUserId, finalList)
                }
                showMessage("Restored ${restored.size} extension(s) from backup.")
            }
            .onFailure { err ->
                showMessage("Backup restore failed: ${err.localizedMessage ?: "invalid backup JSON"}")
            }
    }

    fun respondToPendingConfirmation(approved: Boolean, editedValue: String? = null) {
        val currentReq = _uiState.value.pendingExtensionConfirmation
        val finalVal = editedValue ?: currentReq?.editableValue.orEmpty()
        pendingConfirmationDeferred?.complete(ConfirmationDecision(approved = approved, editedValue = finalVal))
        _uiState.update { it.copy(pendingExtensionConfirmation = null) }
    }

    fun cancelActiveWorkflow(runId: String? = null) {
        if (runId != null) {
            extensionEventBus.cancelRun(runId)
        } else {
            extensionEventBus.cancelAllRuns()
        }
        pendingConfirmationDeferred?.complete(ConfirmationDecision(approved = false, editedValue = ""))
        _uiState.update { it.copy(activeWorkflows = extensionEventBus.getActiveRuns(), pendingExtensionConfirmation = null) }
        showMessage("Cancelled running extension workflow.")
    }

    fun clearDebugWorkflowResult() {
        _uiState.update { it.copy(lastDebugWorkflowResult = null) }
    }

    fun clearExtensionAuditLogs() {
        extensionPermissionManager.clearAuditLogs()
        _uiState.update { it.copy(extensionAuditLogs = emptyList()) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveExtensionAuditLogs(currentUserId, emptyList())
        }
    }

    fun getRegisteredEventListeners(): List<RegisteredEventListenerInfo> =
        extensionEventBus.listRegisteredListeners(_uiState.value.appScripts)

    fun getRecentObservedEvents(): List<ExtensionEvent> =
        extensionEventBus.getRecentEvents()

    fun deleteAppScript(scriptId: String) {
        val updated = _uiState.value.appScripts.filterNot { it.id == scriptId }
        _uiState.update { st ->
            st.copy(
                appScripts = updated,
                injectedUiButtons = st.injectedUiButtons.filterNot { it.scriptId == scriptId }
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAppScripts(currentUserId, updated)
        }
        showMessage("Removed extension script.")
    }

    fun toggleAppScriptEnabled(scriptId: String, enabled: Boolean) {
        val updated = _uiState.value.appScripts.map {
            if (it.id == scriptId) it.copy(enabled = enabled) else it
        }
        _uiState.update { it.copy(appScripts = updated) }
        syncStaticUiButtonsFromScripts(updated)
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAppScripts(currentUserId, updated)
        }
    }

    fun clearScriptExecutionLogs() {
        _uiState.update { it.copy(scriptExecutionLogs = emptyList()) }
    }

    fun runAppScriptById(scriptId: String, context: Context? = null, openDebugger: Boolean = false) {
        val script = _uiState.value.appScripts.firstOrNull { it.id == scriptId } ?: return
        val manualEvent = ExtensionEvent(
            type = ScriptTriggerEvent.MANUAL_QUICK_BUTTON,
            payload = mapOf("invoked" to if (openDebugger) "debugger" else "manual")
        )
        extensionEventBus.launchManualRun(
            script = script,
            event = manualEvent,
            onStatusChanged = { active -> _uiState.update { it.copy(activeWorkflows = active) } }
        ) { runId, targetScript, ev ->
            val result = extensionWorkflowEngine.execute(
                runId = runId,
                script = targetScript,
                triggerLabel = if (openDebugger) "Debug Test" else "Manual Run",
                eventId = ev.id,
                extraVars = ev.payload,
                allowAiPromptDispatch = true,
                onProgress = { progress ->
                    extensionEventBus.updateRunStatus(progress)
                    _uiState.update { it.copy(activeWorkflows = extensionEventBus.getActiveRuns()) }
                }
            )
            recordWorkflowCompletion(targetScript, result, publishDebugResult = openDebugger)
            showMessage("Script \"${targetScript.name}\": ${result.summary}")
        }
    }

    /**
     * Captures a live structured snapshot of everything currently visible in the app so custom scripts
     * and the Live Screen Inspector can read & select specific data (CNRs, Case Numbers, Dates, Parties, etc.).
     */
    fun inspectLiveScreenNow(): ScreenViewSnapshot {
        val snap = captureLiveScreenSnapshot()
        _uiState.update { it.copy(lastScreenSnapshot = snap) }
        return snap
    }

    fun triggerInjectedUiButton(buttonId: String, context: Context? = null) {
        val btn = _uiState.value.injectedUiButtons.firstOrNull { it.id == buttonId } ?: return
        val payload = btn.actionPayload.trim()
        val snap = inspectLiveScreenNow()
        val baseVars = buildScreenTemplateVars(snap)
        val looksLikeCode = payload.contains("screen.") ||
            payload.contains("ui.") ||
            payload.contains("ai.") ||
            payload.contains("nav.") ||
            payload.contains("reminder.") ||
            payload.contains("memory.") ||
            payload.contains("ocr.") ||
            payload.contains("clipboard.") ||
            payload.contains("let ")
        if (looksLikeCode) {
            val parentScript = _uiState.value.appScripts.firstOrNull { it.id == btn.scriptId }
            val adHoc = (parentScript ?: AppExtensionScript(
                id = btn.scriptId,
                name = btn.label,
                description = "Custom UI Button",
                grantedPermissions = com.example.data.inferPermissionsFromDslCode(payload)
            )).copy(actions = emptyList(), customCode = payload)
            val ev = ExtensionEvent(type = ScriptTriggerEvent.MANUAL_QUICK_BUTTON)
            extensionEventBus.launchManualRun(
                script = adHoc,
                event = ev,
                onStatusChanged = { active -> _uiState.update { it.copy(activeWorkflows = active) } }
            ) { runId, targetScript, event ->
                val result = extensionWorkflowEngine.execute(
                    runId = runId,
                    script = targetScript,
                    triggerLabel = "UI Button",
                    eventId = event.id,
                    extraVars = baseVars,
                    allowAiPromptDispatch = true
                )
                showMessage(result.summary)
            }
        } else if (payload.isNotBlank()) {
            val resolved = ExtensionWorkflowEngine.resolveTemplate(payload, baseVars)
            _uiState.update { it.copy(activeTab = AppTab.AI, activeDrawerDestination = null) }
            sendAiPrompt(resolved, context ?: appContext)
        } else {
            runAppScriptById(btn.scriptId, context)
        }
    }

    fun removeInjectedUiButton(buttonId: String) {
        _uiState.update { st ->
            st.copy(injectedUiButtons = st.injectedUiButtons.filterNot { it.id == buttonId })
        }
    }

    private fun syncStaticUiButtonsFromScripts(scripts: List<AppExtensionScript>) {
        val currentDynamic = _uiState.value.injectedUiButtons
        val enabledIds = scripts.filter { it.enabled }.map { it.id }.toSet()
        val kept = currentDynamic.filter { it.scriptId in enabledIds }.toMutableList()
        scripts.filter { it.enabled }.forEach { script ->
            script.actions.filter { it.type == ScriptActionType.ADD_UI_BUTTON }.forEachIndexed { idx, step ->
                val label = step.param1.trim().ifBlank { script.name }
                val placement = DynamicUiButtonPlacement.entries.firstOrNull {
                    it.name.equals(step.param2.trim(), ignoreCase = true)
                } ?: DynamicUiButtonPlacement.FLOATING_DOCK
                val stableId = "static_${script.id}_$idx"
                if (kept.none { it.id == stableId }) {
                    kept.add(
                        InjectedUiButton(
                            id = stableId,
                            scriptId = script.id,
                            label = label,
                            actionPayload = step.param3.trim(),
                            placement = placement,
                            iconTag = script.iconTag
                        )
                    )
                }
            }
        }
        _uiState.update { it.copy(injectedUiButtons = kept) }
    }

    private fun captureLiveScreenSnapshot(): ScreenViewSnapshot {
        val st = _uiState.value
        val screenName = when {
            st.activeLivePortal != null -> "Live eCourts Portal"
            st.activeCaseHistory != null -> "Case History: ${st.activeCaseHistory.registrationNumber}"
            st.activeDrawerDestination != null -> st.activeDrawerDestination.title
            st.activeTab == AppTab.AI -> "AI Command Center"
            st.activeTab == AppTab.CASE_STATUS -> "Case Status"
            st.activeTab == AppTab.CAUSE_LIST -> "Cause List"
            else -> "My Cases"
        }
        val courtHeader = listOf(st.courtTier.label, st.selectedState, st.selectedDistrict, st.selectedComplex, st.selectedCourtHall)
            .filter { it.isNotBlank() }
            .joinToString(" • ")

        val latestAiReply = st.chatMessages.lastOrNull { !it.isUser && !it.isError && it.id != "welcome" }?.text.orEmpty()
        val causeListRows = st.causeListResults.take(40).joinToString("\n") {
            "#${it.serialNo} | ${it.caseNumber} | ${it.title} | ${it.stageGroup} | Adv: ${it.advocate}"
        }
        val caseStatusSummary = st.caseStatusResults.take(25).joinToString("\n") {
            "${it.caseNumber} (CNR: ${it.cnrNumber}) | ${it.title} | Next: ${it.nextHearingDate}"
        }
        val savedCasesSummary = currentCasesList().take(35).joinToString("\n") {
            "${it.caseNumber} (CNR: ${it.cnrNumber.orEmpty()}) | ${it.title} | Next: ${it.nextHearingDate.orEmpty()} | ${it.courtComplex.orEmpty()}"
        }
        val activeHistoryText = st.activeCaseHistory?.let { h ->
            "CNR: ${h.cnrNumber} | Case: ${h.registrationNumber} | ${h.title} | Next: ${h.nextHearingDate} | Stage: ${h.caseStage}"
        }.orEmpty()

        val visibleCombined = buildString {
            appendLine("Screen: $screenName")
            if (courtHeader.isNotBlank()) appendLine("Court: $courtHeader")
            if (activeHistoryText.isNotBlank()) appendLine(activeHistoryText)
            when (st.activeTab) {
                AppTab.AI -> {
                    if (latestAiReply.isNotBlank()) appendLine(latestAiReply.take(2400))
                    if (savedCasesSummary.isNotBlank()) appendLine(savedCasesSummary.take(1200))
                }
                AppTab.CAUSE_LIST -> {
                    if (causeListRows.isNotBlank()) appendLine(causeListRows)
                }
                AppTab.CASE_STATUS -> {
                    if (caseStatusSummary.isNotBlank()) appendLine(caseStatusSummary)
                }
                AppTab.MY_CASES -> {
                    if (savedCasesSummary.isNotBlank()) appendLine(savedCasesSummary)
                }
            }
        }.trim()

        val cnrRegex = Regex("\\b[A-Z]{4}[0-9A-Z]{2}[0-9]{10}\\b")
        val caseNumRegex = Regex("\\b[A-Z]{1,6}(?:\\s?[A-Z]{1,4})?[/\\-]\\d{1,6}[/\\-]\\d{4}\\b")
        val dateRegex = Regex("\\b(?:\\d{4}-\\d{2}-\\d{2}|\\d{2}-\\d{2}-\\d{4}|\\d{2}/\\d{2}/\\d{4})\\b")

        val cnrs = cnrRegex.findAll(visibleCombined.uppercase()).map { it.value }.distinct().take(20).toList()
        val caseNums = caseNumRegex.findAll(visibleCombined.uppercase()).map { it.value }.distinct().take(30).toList()
        val dates = dateRegex.findAll(visibleCombined).map { it.value }.distinct().take(20).toList()
        val parties = buildList {
            st.activeCaseHistory?.let { if (it.title.isNotBlank()) add(it.title) }
            st.causeListResults.take(15).forEach { if (it.title.isNotBlank()) add(it.title) }
            st.caseStatusResults.take(15).forEach { if (it.title.isNotBlank()) add(it.title) }
            currentCasesList().take(15).forEach { if (it.title.isNotBlank()) add(it.title) }
        }.distinct().take(20)

        return ScreenViewSnapshot(
            activeScreenName = screenName,
            activeTabName = st.activeTab.name,
            courtHeader = courtHeader,
            visibleText = visibleCombined,
            cnrNumbers = cnrs,
            caseNumbers = caseNums,
            dates = dates,
            parties = parties,
            causeListSummary = causeListRows,
            latestAiReply = latestAiReply.take(1800)
        )
    }

    private fun selectFromScreenSnapshot(snapshot: ScreenViewSnapshot, rawSelector: String): String {
        val sel = rawSelector.trim()
        val upper = sel.uppercase()
        return when {
            upper == "CNR_NUMBERS" || upper == "CNR" -> snapshot.cnrNumbers.joinToString(", ").ifBlank { "None on screen" }
            upper == "CASE_NUMBERS" || upper == "CASES" -> snapshot.caseNumbers.joinToString(", ").ifBlank { "None on screen" }
            upper == "NEXT_DATES" || upper == "DATES" -> snapshot.dates.joinToString(", ").ifBlank { "None on screen" }
            upper == "PARTIES" -> snapshot.parties.joinToString("; ").ifBlank { "None on screen" }
            upper == "CAUSE_LIST_ROWS" || upper == "CAUSE_LIST" -> snapshot.causeListSummary.ifBlank { "No cause list loaded" }
            upper == "LATEST_AI_REPLY" || upper == "AI_REPLY" -> snapshot.latestAiReply.ifBlank { "No AI reply yet" }
            upper == "ALL_TEXT" || upper.isBlank() -> snapshot.visibleText.take(1600)
            upper.startsWith("REGEX:") -> {
                val pattern = sel.substringAfter(":").trim()
                runCatching {
                    Regex(pattern, RegexOption.IGNORE_CASE)
                        .findAll(snapshot.visibleText)
                        .map { it.value }
                        .distinct()
                        .take(20)
                        .joinToString(", ")
                }.getOrDefault("").ifBlank { "No regex match" }
            }
            upper.startsWith("CONTAINS:") -> {
                val kw = sel.substringAfter(":").trim()
                snapshot.visibleText.lines()
                    .filter { it.contains(kw, ignoreCase = true) }
                    .take(12)
                    .joinToString("\n")
                    .ifBlank { "No lines containing '$kw'" }
            }
            else -> {
                // Smart keyword line selector
                snapshot.visibleText.lines()
                    .filter { it.contains(sel, ignoreCase = true) }
                    .take(10)
                    .joinToString("\n")
                    .ifBlank { "No match for '$sel'" }
            }
        }
    }

    private fun buildScreenTemplateVars(snapshot: ScreenViewSnapshot): Map<String, String> = mapOf(
        "screen_name" to snapshot.activeScreenName,
        "screen_tab" to snapshot.activeTabName,
        "screen_text" to snapshot.visibleText.take(1500),
        "screen_cnrs" to snapshot.cnrNumbers.joinToString(", "),
        "screen_cases" to snapshot.caseNumbers.joinToString(", "),
        "screen_dates" to snapshot.dates.joinToString(", "),
        "screen_selected" to snapshot.cnrNumbers.ifEmpty { snapshot.caseNumbers }.joinToString(", ")
    )

    fun generateAndInstallAppScriptWithAi(userGoal: String, context: Context? = null) {
        val cleanGoal = userGoal.trim()
        if (cleanGoal.isBlank() || _uiState.value.isGeneratingScriptWithAi) return
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingScriptWithAi = true) }
            try {
                val rawJson = aiController.generateAppScriptJson(
                    userGoal = cleanGoal,
                    liveContextSummary = buildLiveContextSummary()
                )
                parseAppExtensionScriptJson(rawJson)
                    .onSuccess { parsed ->
                        val installed = parsed.copy(id = UUID.randomUUID().toString(), isBuiltIn = false, enabled = true)
                        saveAppScript(installed)
                        showMessage("Gemini created & installed script \"${installed.name}\"!")
                    }
                    .onFailure {
                        val fallback = AppExtensionScript(
                            name = cleanGoal.take(36),
                            description = cleanGoal,
                            trigger = ScriptTriggerEvent.MANUAL_QUICK_BUTTON,
                            actions = listOf(
                                ScriptActionStep(
                                    type = ScriptActionType.NAVIGATE_TAB,
                                    param1 = "AI"
                                ),
                                ScriptActionStep(
                                    type = ScriptActionType.RUN_AI_PROMPT,
                                    param1 = cleanGoal
                                )
                            ),
                            enabled = true,
                            isBuiltIn = false,
                            iconTag = "bolt"
                        )
                        saveAppScript(fallback)
                        showMessage("Created quick AI script \"${fallback.name}\".")
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage("Could not generate script: ${e.localizedMessage ?: "AI error"}")
            } finally {
                _uiState.update { it.copy(isGeneratingScriptWithAi = false) }
            }
        }
    }

    private fun triggerAppScriptsForEvent(
        event: ScriptTriggerEvent,
        vars: Map<String, String>,
        context: Context?
    ) {
        val st = _uiState.value
        if (!st.appConfig.appScriptsEngineEnabled) return
        if (event == ScriptTriggerEvent.ON_APP_LAUNCH) {
            syncStaticUiButtonsFromScripts(st.appScripts)
        }
        val snapshot = captureLiveScreenSnapshot()
        _uiState.update { it.copy(lastScreenSnapshot = snapshot) }
        val mergedVars = buildScreenTemplateVars(snapshot) + vars

        val extraCandidates = buildSet {
            if (event == ScriptTriggerEvent.ON_TAB_SWITCH ||
                event == ScriptTriggerEvent.ON_TAB_CHANGED ||
                event == ScriptTriggerEvent.ON_CAUSE_LIST_LOADED
            ) {
                add(ScriptTriggerEvent.ON_SCREEN_CHANGE)
                add(ScriptTriggerEvent.ON_SCREEN_CHANGED)
                add(ScriptTriggerEvent.ON_TEXT_MATCH_ON_SCREEN)
            }
            if (event == ScriptTriggerEvent.ON_SCREEN_CHANGED || event == ScriptTriggerEvent.ON_SCREEN_CHANGE) {
                add(ScriptTriggerEvent.ON_TEXT_MATCH_ON_SCREEN)
            }
        }

        val extEvent = ExtensionEvent(
            type = event,
            payload = mergedVars,
            dedupKey = "${event.name}:${vars.entries.sortedBy { it.key }.joinToString(",") { "${it.key}=${it.value.take(40)}" }}"
        )

        extensionEventBus.dispatch(
            event = extEvent,
            scripts = st.appScripts,
            engineEnabled = st.appConfig.appScriptsEngineEnabled,
            extraCandidateEvents = extraCandidates,
            conditionEvaluator = { script, _ ->
                extensionWorkflowEngine.evaluateCondition(script.conditionExpression, mergedVars, snapshot)
            },
            onStatusChanged = { active ->
                _uiState.update { it.copy(activeWorkflows = active) }
            }
        ) { runId, script, dispatchedEvent ->
            val allowAi = event != ScriptTriggerEvent.ON_AFTER_AI_RESPONSE &&
                event != ScriptTriggerEvent.ON_AI_RESPONSE &&
                event != ScriptTriggerEvent.ON_BEFORE_AI_PROMPT &&
                event != ScriptTriggerEvent.ON_AI_PROMPT &&
                script.trigger != ScriptTriggerEvent.ON_SCREEN_CHANGE &&
                script.trigger != ScriptTriggerEvent.ON_SCREEN_CHANGED &&
                event != ScriptTriggerEvent.ON_INPUT_CHANGED
            val result = extensionWorkflowEngine.execute(
                runId = runId,
                script = script,
                triggerLabel = dispatchedEvent.type.badge,
                eventId = dispatchedEvent.id,
                extraVars = mergedVars,
                allowAiPromptDispatch = allowAi,
                onProgress = { progress ->
                    extensionEventBus.updateRunStatus(progress)
                    _uiState.update { it.copy(activeWorkflows = extensionEventBus.getActiveRuns()) }
                }
            )
            recordWorkflowCompletion(script, result, publishDebugResult = false)
        }
    }

    private fun recordWorkflowCompletion(
        script: AppExtensionScript,
        result: WorkflowExecutionResult,
        publishDebugResult: Boolean
    ) {
        val now = System.currentTimeMillis()
        val updatedScripts = _uiState.value.appScripts.map {
            if (it.id == script.id) it.copy(runCount = it.runCount + 1, lastRunAtMillis = now) else it
        }
        _uiState.update { st ->
            st.copy(
                appScripts = updatedScripts,
                scriptExecutionLogs = (listOf(result.logEntry) + st.scriptExecutionLogs).take(60),
                lastDebugWorkflowResult = if (publishDebugResult) result else st.lastDebugWorkflowResult,
                debugTelemetry = st.debugTelemetry.copy(
                    totalScriptRuns = st.debugTelemetry.totalScriptRuns + 1,
                    lastEventLabel = "Ext: ${script.name.take(18)} (${result.durationMs}ms)"
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAppScripts(currentUserId, updatedScripts)
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════════
    // SETTINGS HUB (CATEGORY HUB, 1-TAP MINIMAL MODE, TABS, SEARCH MODES & DRAWER)
    // ═══════════════════════════════════════════════════════════════════════════════

    fun selectSettingsSection(section: SettingsSection?) {
        _uiState.update { it.copy(activeSettingsSection = section) }
    }

    fun toggleMainTabEnabled(tab: AppTab, enabled: Boolean) {
        val current = _uiState.value.appConfig
        val updated = AppCustomizationEngine.setTabEnabled(current, tab, enabled)
        if (updated == current && !enabled) {
            showMessage("At least 1 main tab must stay visible.")
            return
        }
        updateAppCustomizationConfig { updated }
        val visible = AppCustomizationEngine.visibleTabs(updated)
        if (_uiState.value.activeTab !in visible) {
            _uiState.update { it.copy(activeTab = visible.firstOrNull() ?: AppTab.AI) }
        }
    }

    fun toggleCaseSearchModeEnabled(mode: CaseSearchMode, enabled: Boolean) {
        val current = _uiState.value.appConfig
        val updated = AppCustomizationEngine.setSearchModeEnabled(current, mode, enabled)
        if (updated == current && !enabled) {
            showMessage("At least 1 search mode must stay enabled.")
            return
        }
        updateAppCustomizationConfig { updated }
    }

    fun toggleDrawerDestinationVisible(dest: DrawerDestination, visible: Boolean) {
        if (dest == DrawerDestination.SETTINGS && !visible) {
            showMessage("Settings stays pinned so you can never lock yourself out.")
            return
        }
        updateAppCustomizationConfig { AppCustomizationEngine.setDrawerItemVisible(it, dest, visible) }
    }

    fun moveDrawerDestination(dest: DrawerDestination, delta: Int) {
        updateAppCustomizationConfig { AppCustomizationEngine.moveDrawerItem(it, dest, delta) }
    }

    fun applyDrawerPreset(preset: DrawerPreset) {
        updateAppCustomizationConfig { AppCustomizationEngine.applyDrawerPreset(it, preset) }
        showMessage("Applied drawer preset: ${preset.label}.")
    }

    fun toggleMinimalMode(enabled: Boolean) {
        updateAppCustomizationConfig { AppCustomizationEngine.setMinimalMode(it, enabled) }
        showMessage(
            if (enabled) "1-Tap Minimal Mode enabled." else "Minimal Mode disabled — restored previous settings."
        )
    }

    fun resetSettingsSection(section: SettingsSection) {
        updateAppCustomizationConfig { AppCustomizationEngine.resetSection(it, section) }
        showMessage("Reset ${section.title} to defaults.")
    }

    fun refreshAllHomeWidgets() {
        val ctx = appContext ?: return
        WidgetUpdateHub.updateAllWidgets(ctx)
        showMessage("Refreshed all eCourts AI Home Screen Widgets.")
    }

    fun handleWidgetDeepLink(request: WidgetDeepLinkRequest, context: Context?) {
        when (request.action) {
            WidgetDeepLink.ACTION_OPEN_COMMAND_PALETTE -> {
                openCommandPalette()
                return
            }
            WidgetDeepLink.ACTION_EXECUTE_SHORTCUT -> {
                val shortcut = request.shortcutJson?.let {
                    ShortcutEngine.deserializeShortcuts(it, currentUserId).firstOrNull()
                } ?: request.shortcutId?.let { id ->
                    _uiState.value.shortcuts.firstOrNull { it.id == id }
                }
                if (shortcut != null) {
                    executeShortcut(shortcut, context)
                } else {
                    openCommandPalette()
                }
                return
            }
        }
        _uiState.update {
            it.copy(
                activeWorkspaceMode = AppWorkspaceMode.ECOURTS,
                activeDrawerDestination = null,
                activeLivePortal = null
            )
        }
        when (request.action) {
            WidgetDeepLink.ACTION_OPEN_AI_CHAT,
            WidgetDeepLink.ACTION_OPEN_AI_FULLSCREEN -> {
                selectTab(AppTab.AI)
            }
            WidgetDeepLink.ACTION_OPEN_AI_VOICE -> {
                selectTab(AppTab.AI)
                triggerInstantAiVoiceCapture()
            }
            WidgetDeepLink.ACTION_RUN_MORNING_BRIEF -> {
                selectTab(AppTab.AI)
                requestTodaysCourtBrief(context)
            }
            WidgetDeepLink.ACTION_OPEN_CNR_SEARCH -> {
                selectTab(AppTab.CASE_STATUS)
                openCaseSearchMode(CaseSearchMode.CNR_NUMBER)
            }
            WidgetDeepLink.ACTION_OPEN_CAUSE_LIST -> {
                selectTab(AppTab.CAUSE_LIST)
            }
            WidgetDeepLink.ACTION_OPEN_CALENDAR -> {
                selectTab(AppTab.MY_CASES)
                selectMyCasesSubView(MyCasesSubView.CALENDAR)
                request.dateIso?.let { iso ->
                    runCatching { LocalDate.parse(iso) }.getOrNull()?.let { selectCalendarDate(it) }
                }
            }
            WidgetDeepLink.ACTION_OPEN_ADD_REMINDER -> {
                selectTab(AppTab.MY_CASES)
                openAddReminderDialog(request.dateIso)
            }
            WidgetDeepLink.ACTION_OPEN_DRAWER_TOOL -> {
                val dest = DrawerDestination.entries.firstOrNull {
                    it.name.equals(request.drawerTool, ignoreCase = true)
                }
                if (dest != null) openDrawerDestination(dest)
            }
            WidgetDeepLink.ACTION_RUN_SCRIPT -> {
                val sid = request.scriptId.orEmpty()
                if (sid.isNotBlank()) runAppScriptById(sid, context)
            }
            WidgetDeepLink.ACTION_OPEN_CASE,
            WidgetDeepLink.ACTION_SHARE_CASE_WHATSAPP -> {
                val saved = (casesState.value as? UiState.Success)?.data.orEmpty()
                val match = saved.firstOrNull {
                    (!request.caseId.isNullOrBlank() && it.id == request.caseId) ||
                        (!request.cnrNumber.isNullOrBlank() && it.cnrNumber.equals(request.cnrNumber, ignoreCase = true))
                }
                if (match != null) {
                    if (request.action == WidgetDeepLink.ACTION_SHARE_CASE_WHATSAPP && context != null) {
                        shareCaseWhatsAppUpdate(context, match)
                    } else {
                        selectTab(AppTab.MY_CASES)
                        openCaseDetail(match.id)
                    }
                } else {
                    selectTab(AppTab.MY_CASES)
                }
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════════
    // v4.2.0 SMART SHORTCUTS SUITE — ENGINE, EXECUTION, LAUNCHER, QUICK TILE & CLOUD
    // ═══════════════════════════════════════════════════════════════════════════════

    fun openCommandPalette() {
        _uiState.update { it.copy(isCommandPaletteOpen = true) }
    }

    fun closeCommandPalette() {
        _uiState.update { it.copy(isCommandPaletteOpen = false) }
    }

    fun triggerInstantAiVoiceCapture() {
        _uiState.update { it.copy(voiceAutoLaunchToken = System.currentTimeMillis()) }
    }

    fun consumeVoiceAutoLaunchToken() {
        _uiState.update { it.copy(voiceAutoLaunchToken = 0L) }
    }

    fun updateFloatingBubblePosition(onRightEdge: Boolean, verticalFraction: Float) {
        val clamped = verticalFraction.coerceIn(0.12f, 0.88f)
        updateAppCustomizationConfig {
            it.copy(
                floatingBubbleOnRightEdge = onRightEdge,
                floatingBubbleVerticalFraction = clamped
            )
        }
    }

    fun executeShortcut(shortcut: AppShortcut, context: Context? = appContext) {
        closeCommandPalette()
        when (shortcut.actionKind) {
            ShortcutActionKind.OPEN_COMMAND_PALETTE -> {
                openCommandPalette()
            }

            ShortcutActionKind.SWITCH_WORKSPACE -> {
                val target = if (_uiState.value.activeWorkspaceMode == AppWorkspaceMode.ECOURTS) {
                    AppWorkspaceMode.VEHICLE_INFO
                } else {
                    AppWorkspaceMode.ECOURTS
                }
                switchWorkspaceMode(target)
                showMessage("Switched to ${target.label} workspace.")
            }

            ShortcutActionKind.CAUSE_LIST_PRESET -> {
                val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                _uiState.update {
                    it.copy(
                        activeWorkspaceMode = AppWorkspaceMode.ECOURTS,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null,
                        activeTab = AppTab.CAUSE_LIST,
                        causeListDateIso = todayIso
                    )
                }
                val hasPresetFields = !shortcut.courtTier.isNullOrBlank() ||
                    !shortcut.stateName.isNullOrBlank() ||
                    !shortcut.districtName.isNullOrBlank() ||
                    !shortcut.complexName.isNullOrBlank() ||
                    !shortcut.courtHallName.isNullOrBlank()
                if (hasPresetFields) {
                    val targetTier = shortcut.resolvedCourtTier
                    localSettings?.saveLastCourtTier(targetTier)
                    if (!isCourtTierSyncEnabled(targetTier)) {
                        _uiState.update {
                            it.copy(
                                courtTier = targetTier,
                                selectedState = shortcut.stateName.orEmpty(),
                                selectedDistrict = shortcut.districtName.orEmpty(),
                                selectedComplex = shortcut.complexName.orEmpty(),
                                selectedCourtHall = shortcut.courtHallName.orEmpty()
                            )
                        }
                        showMessage("Opened ${shortcut.title}. Enable ${targetTier.label} live sync in Settings to refresh live lists.")
                    } else {
                        startLiveBootstrap(
                            tier = targetTier,
                            preferredState = shortcut.stateName,
                            preferredDistrict = shortcut.districtName,
                            preferredComplex = shortcut.complexName,
                            preferredCourt = shortcut.courtHallName
                        )
                        showMessage("Loaded Cause List preset: ${shortcut.title}")
                    }
                } else {
                    selectTab(AppTab.CAUSE_LIST)
                }
            }

            ShortcutActionKind.INSTANT_CNR_LOOKUP -> {
                _uiState.update {
                    it.copy(
                        activeWorkspaceMode = AppWorkspaceMode.ECOURTS,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
                selectTab(AppTab.CASE_STATUS)
                openCaseSearchMode(CaseSearchMode.CNR_NUMBER)
                val cnr = shortcut.caseCnr?.trim().orEmpty()
                if (cnr.isNotBlank()) {
                    updateCaseStatusQuery(cnr.uppercase())
                }
            }

            ShortcutActionKind.AI_VOICE_QUERY -> {
                _uiState.update {
                    it.copy(
                        activeWorkspaceMode = AppWorkspaceMode.ECOURTS,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
                selectTab(AppTab.AI)
                triggerInstantAiVoiceCapture()
            }

            ShortcutActionKind.AI_PROMPT -> {
                val prompt = shortcut.aiPrompt?.trim().orEmpty()
                if (shortcut.workspaceScope == ShortcutWorkspaceScope.EVEHICLE) {
                    switchWorkspaceMode(AppWorkspaceMode.VEHICLE_INFO)
                    selectVehicleTab(VehicleTab.AI)
                    if (prompt.isNotBlank()) {
                        sendVehicleAiPrompt(prompt)
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            activeWorkspaceMode = AppWorkspaceMode.ECOURTS,
                            activeDrawerDestination = null,
                            activeCaseHistory = null,
                            activeLivePortal = null
                        )
                    }
                    selectTab(AppTab.AI)
                    if (prompt.isNotBlank()) {
                        sendAiPrompt(prompt, context ?: appContext)
                    } else if (shortcut.autoStartVoice) {
                        triggerInstantAiVoiceCapture()
                    }
                }
            }

            ShortcutActionKind.TODAY_HEARING_DOCKET -> {
                _uiState.update {
                    it.copy(
                        activeWorkspaceMode = AppWorkspaceMode.ECOURTS,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
                selectTab(AppTab.MY_CASES)
                selectMyCasesSubView(MyCasesSubView.CALENDAR)
                selectCalendarDate(LocalDate.now())
            }

            ShortcutActionKind.PINNED_CASE -> {
                _uiState.update {
                    it.copy(
                        activeWorkspaceMode = AppWorkspaceMode.ECOURTS,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
                val saved = currentCasesList()
                val match = saved.firstOrNull { c ->
                    (!shortcut.caseId.isNullOrBlank() && c.id == shortcut.caseId) ||
                        (!shortcut.caseCnr.isNullOrBlank() && c.cnrNumber.equals(shortcut.caseCnr, ignoreCase = true))
                }
                if (match != null) {
                    selectTab(AppTab.MY_CASES)
                    selectMyCasesSubView(MyCasesSubView.MY_CASES)
                    openCaseDetail(match.id)
                } else if (!shortcut.caseCnr.isNullOrBlank()) {
                    selectTab(AppTab.CASE_STATUS)
                    openCaseSearchMode(CaseSearchMode.CNR_NUMBER)
                    updateCaseStatusQuery(shortcut.caseCnr.uppercase())
                    showMessage("Case not in local list — ready to search CNR ${shortcut.caseCnr}.")
                } else {
                    selectTab(AppTab.MY_CASES)
                    showMessage("Opened My Cases.")
                }
            }

            ShortcutActionKind.LEGAL_TOOL -> {
                _uiState.update {
                    it.copy(
                        activeWorkspaceMode = AppWorkspaceMode.ECOURTS,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
                val dest = shortcut.resolvedDrawerDestination ?: DrawerDestination.LEGAL_DRAFTING
                openDrawerDestination(dest)
            }

            ShortcutActionKind.VEHICLE_QUICK_CHECK -> {
                switchWorkspaceMode(AppWorkspaceMode.VEHICLE_INFO)
                closeVehicleSettings()
                val plate = shortcut.vehiclePlate?.trim()?.takeIf { it.isNotBlank() }
                    ?: _uiState.value.garageVehicles.firstOrNull()?.registrationNumber
                val portal = shortcut.resolvedVehiclePortal ?: VehiclePortalKind.VAHAN_RC
                openVehiclePortal(portal, plate)
            }
        }
    }

    fun saveShortcut(shortcut: AppShortcut, announce: Boolean = true) {
        val withOwner = shortcut.copy(userId = currentUserId)
        val updated = ShortcutEngine.addOrUpdateShortcut(_uiState.value.shortcuts, withOwner)
        persistShortcutsLocallyAndCloud(updated, upserted = updated.firstOrNull { it.id == withOwner.id } ?: withOwner)
        if (announce) {
            showMessage("Saved shortcut: ${withOwner.title}")
        }
    }

    fun saveCurrentCourtAsShortcut(
        customTitle: String? = null,
        pinToHomeScreen: Boolean = false,
        context: Context? = appContext
    ) {
        val st = _uiState.value
        val preset = ShortcutEngine.createCourtPresetShortcut(
            userId = currentUserId,
            courtTier = st.courtTier,
            stateName = st.selectedState,
            districtName = st.selectedDistrict,
            complexName = st.selectedComplex,
            courtHallName = st.selectedCourtHall,
            customTitle = customTitle
        )
        val updated = ShortcutEngine.addOrUpdateShortcut(st.shortcuts, preset)
        val savedItem = updated.firstOrNull { it.id == preset.id } ?: preset
        persistShortcutsLocallyAndCloud(updated, upserted = savedItem)
        if (pinToHomeScreen && context != null) {
            pinShortcutToAndroidHomeScreen(savedItem, context)
        } else {
            showMessage("Saved 1-tap Court Shortcut: ${savedItem.title}")
        }
    }

    fun pinSavedCaseAsShortcut(
        savedCase: SavedCase,
        pinToHomeScreen: Boolean = false,
        context: Context? = appContext
    ) {
        val shortcut = ShortcutEngine.createPinnedCaseShortcut(
            userId = currentUserId,
            savedCase = savedCase
        )
        val updated = ShortcutEngine.addOrUpdateShortcut(_uiState.value.shortcuts, shortcut)
        val savedItem = updated.firstOrNull { it.id == shortcut.id } ?: shortcut
        persistShortcutsLocallyAndCloud(updated, upserted = savedItem)
        if (pinToHomeScreen && context != null) {
            pinShortcutToAndroidHomeScreen(savedItem, context)
        } else {
            showMessage("Pinned case shortcut: ${savedItem.title}")
        }
    }

    fun saveAiPromptAsShortcut(
        title: String,
        prompt: String,
        autoStartVoice: Boolean = false,
        workspaceScope: ShortcutWorkspaceScope = ShortcutWorkspaceScope.ECOURTS,
        pinToHomeScreen: Boolean = false,
        context: Context? = appContext
    ) {
        val sc = ShortcutEngine.createCustomAiPromptShortcut(
            userId = currentUserId,
            title = title,
            prompt = prompt,
            autoStartVoice = autoStartVoice,
            workspaceScope = workspaceScope
        )
        val updated = ShortcutEngine.addOrUpdateShortcut(_uiState.value.shortcuts, sc)
        val savedItem = updated.firstOrNull { it.id == sc.id } ?: sc
        persistShortcutsLocallyAndCloud(updated, upserted = savedItem)
        if (pinToHomeScreen && context != null) {
            pinShortcutToAndroidHomeScreen(savedItem, context)
        } else {
            showMessage("Saved AI shortcut: ${savedItem.title}")
        }
    }

    fun toggleShortcutEnabled(shortcutId: String, enabled: Boolean) {
        val updated = ShortcutEngine.toggleEnabled(_uiState.value.shortcuts, shortcutId, enabled)
        val target = updated.firstOrNull { it.id == shortcutId }
        persistShortcutsLocallyAndCloud(updated, upserted = target)
    }

    fun toggleShortcutSpeedDialPin(shortcutId: String, pinned: Boolean) {
        val updated = ShortcutEngine.togglePinnedToSpeedDial(_uiState.value.shortcuts, shortcutId, pinned)
        val target = updated.firstOrNull { it.id == shortcutId }
        persistShortcutsLocallyAndCloud(updated, upserted = target)
    }

    fun assignGestureSignToShortcut(shortcutId: String, gestureSignature: String?) {
        val updated = ShortcutEngine.setGestureSignature(_uiState.value.shortcuts, shortcutId, gestureSignature)
        val target = updated.firstOrNull { it.id == shortcutId }
        persistShortcutsLocallyAndCloud(updated, upserted = target)
        if (target != null) {
            if (gestureSignature.isNullOrBlank()) {
                showMessage("Cleared hand-drawn sign for \"${target.title}\".")
            } else {
                showMessage("Saved hand-drawn sign for \"${target.title}\" — draw it anytime in the Right Shortcuts Drawer!")
            }
        }
    }

    fun createShortcutWithGestureSign(shortcut: AppShortcut, gestureSignature: String) {
        val cleanSig = gestureSignature.trim().take(ShortcutGestureEngine.MAX_SERIALIZED_LENGTH).takeIf { it.isNotBlank() }
        val withSign = shortcut.copy(
            userId = currentUserId,
            gestureSignature = cleanSig,
            isEnabled = true
        )
        val updated = ShortcutEngine.addOrUpdateShortcut(_uiState.value.shortcuts, withSign)
        val savedItem = updated.firstOrNull { it.id == withSign.id } ?: withSign
        persistShortcutsLocallyAndCloud(updated, upserted = savedItem)
        showMessage("Created shortcut \"${savedItem.title}\" with hand-drawn sign!")
    }

    fun recognizeAndExecuteGesture(
        rawStrokes: List<List<GesturePoint>>,
        context: Context? = appContext
    ): GestureMatchResult? {
        val match = ShortcutGestureEngine.matchRawStrokes(
            rawStrokes = rawStrokes,
            candidates = _uiState.value.shortcuts
        ) ?: return null
        executeShortcut(match.shortcut, context)
        return match
    }

    fun renameShortcut(shortcutId: String, newTitle: String, newSubtitle: String? = null) {
        val updated = ShortcutEngine.renameShortcut(_uiState.value.shortcuts, shortcutId, newTitle, newSubtitle)
        val target = updated.firstOrNull { it.id == shortcutId }
        persistShortcutsLocallyAndCloud(updated, upserted = target)
        if (target != null) {
            showMessage("Updated shortcut: ${target.title}")
        }
    }

    fun moveShortcutOrder(shortcutId: String, delta: Int) {
        val current = _uiState.value.shortcuts
        val updated = ShortcutEngine.moveShortcut(current, shortcutId, delta)
        if (updated == current) return
        persistShortcutsLocallyAndCloud(updated, syncAll = true)
    }

    fun deleteShortcut(shortcutId: String) {
        val target = _uiState.value.shortcuts.firstOrNull { it.id == shortcutId } ?: return
        val updated = ShortcutEngine.deleteShortcut(_uiState.value.shortcuts, shortcutId)
        if (target.isBuiltIn) {
            viewModelScope.launch(Dispatchers.IO) {
                val deleted = localUserDataStore?.loadDeletedBuiltInShortcutIds(currentUserId).orEmpty() + shortcutId
                localUserDataStore?.saveDeletedBuiltInShortcutIds(currentUserId, deleted)
            }
        }
        persistShortcutsLocallyAndCloud(updated, deletedId = shortcutId)
        showMessage("Removed shortcut: ${target.title}")
    }

    fun resetShortcutsToDefaults() {
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveDeletedBuiltInShortcutIds(currentUserId, emptySet())
        }
        val defaults = ShortcutEngine.defaultBuiltInShortcuts(
            userId = currentUserId,
            nowMillis = System.currentTimeMillis()
        )
        persistShortcutsLocallyAndCloud(defaults, syncAll = true)
        showMessage("Restored default Smart Shortcuts.")
    }

    fun pinShortcutToAndroidHomeScreen(shortcut: AppShortcut, context: Context) {
        when (AndroidShortcutBridge.requestPinShortcutToHomeScreen(context, shortcut)) {
            PinShortcutOutcome.REQUESTED ->
                showMessage("Home screen pin requested for \"${shortcut.shortLauncherLabel()}\".")
            PinShortcutOutcome.UNSUPPORTED_LAUNCHER ->
                showMessage("Your device launcher does not allow pinned shortcuts — added to in-app dock & launcher menu instead.")
            PinShortcutOutcome.FAILED ->
                showMessage("Could not pin \"${shortcut.shortLauncherLabel()}\" right now.")
        }
    }

    fun syncShortcutsNowWithCloud(silent: Boolean = false) {
        if (!_uiState.value.appConfig.shortcutCloudSyncEnabled) {
            if (!silent) showMessage("Shortcut cloud sync is disabled in Settings.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isSyncingShortcutsCloud = true) }
            val fetched = repository.fetchShortcutsFromCloud(currentUserId).getOrNull().orEmpty()
            val merged = ShortcutEngine.mergeWithCloud(_uiState.value.shortcuts, fetched)
            localUserDataStore?.saveShortcuts(currentUserId, merged)
            _uiState.update { it.copy(shortcuts = merged) }
            syncShortcutSurfaces(merged, _uiState.value.appConfig)
            val pushed = repository.syncShortcutsBatchToCloud(currentUserId, merged)
            _uiState.update {
                it.copy(
                    isSyncingShortcutsCloud = false,
                    shortcutsCloudSyncedAtMillis = if (pushed.isSuccess) System.currentTimeMillis() else it.shortcutsCloudSyncedAtMillis
                )
            }
            if (!silent) {
                if (pushed.isSuccess) {
                    showMessage("Synced ${merged.size} shortcuts to Firebase cloud.")
                } else {
                    showMessage("Saved ${merged.size} shortcuts locally (cloud sync will retry when online).")
                }
            }
        }
    }

    private fun startRealtimeShortcutsSync() {
        realtimeShortcutsSyncJob?.cancel()
        realtimeShortcutsSyncJob = viewModelScope.launch(Dispatchers.IO) {
            repository.observeShortcuts(currentUserId)
                .catch { err ->
                    Log.w(TAG, "Realtime shortcuts cloud sync unavailable; using offline store", err)
                }
                .collect { remoteList ->
                    if (!_uiState.value.appConfig.shortcutCloudSyncEnabled) return@collect
                    if (remoteList.isEmpty()) return@collect
                    val merged = ShortcutEngine.mergeWithCloud(_uiState.value.shortcuts, remoteList)
                    localUserDataStore?.saveShortcuts(currentUserId, merged)
                    _uiState.update {
                        it.copy(
                            shortcuts = merged,
                            shortcutsCloudSyncedAtMillis = System.currentTimeMillis()
                        )
                    }
                    syncShortcutSurfaces(merged, _uiState.value.appConfig)
                }
        }
    }

    private fun persistShortcutsLocallyAndCloud(
        updated: List<AppShortcut>,
        upserted: AppShortcut? = null,
        deletedId: String? = null,
        syncAll: Boolean = false
    ) {
        val normalized = ShortcutEngine.normalizeSortOrder(updated)
        _uiState.update { it.copy(shortcuts = normalized) }
        val cfg = _uiState.value.appConfig
        syncShortcutSurfaces(normalized, cfg)
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveShortcuts(currentUserId, normalized)
            if (cfg.shortcutCloudSyncEnabled) {
                when {
                    deletedId != null -> repository.deleteShortcutInCloud(currentUserId, deletedId)
                    syncAll -> repository.syncShortcutsBatchToCloud(currentUserId, normalized)
                    upserted != null -> repository.upsertShortcutInCloud(currentUserId, upserted)
                }
            }
        }
    }

    private fun syncShortcutSurfaces(shortcuts: List<AppShortcut>, config: AppCustomizationConfig) {
        val ctx = appContext ?: return
        val topShortcut = ShortcutEngine.topLauncherShortcuts(shortcuts, maxCount = 1).firstOrNull()
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveQuickTileSnapshot(config.quickSettingsTileMode, topShortcut)
            AndroidShortcutBridge.syncDynamicLauncherShortcuts(
                context = ctx,
                shortcuts = shortcuts,
                enabled = config.launcherShortcutsSyncEnabled
            )
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════════
    // eVEHICLE WORKSPACE, MY GARAGE, LIVE CAPTCHA PORTAL ENGINE & eVEHICLE AI
    // ═══════════════════════════════════════════════════════════════════════════════

    fun switchWorkspaceMode(mode: AppWorkspaceMode) {
        _uiState.update {
            it.copy(
                activeWorkspaceMode = mode,
                activeDrawerDestination = null,
                isVehicleSettingsOpen = false,
                activeVehicleSettingsSection = null,
                activeCaseHistory = null,
                activeLivePortal = null
            )
        }
    }

    fun openVehicleSettings(section: VehicleSettingsSection? = null) {
        _uiState.update {
            it.copy(
                isVehicleSettingsOpen = true,
                activeVehicleSettingsSection = section
            )
        }
    }

    fun closeVehicleSettings() {
        _uiState.update {
            it.copy(
                isVehicleSettingsOpen = false,
                activeVehicleSettingsSection = null
            )
        }
    }

    fun selectVehicleSettingsSection(section: VehicleSettingsSection?) {
        _uiState.update { it.copy(activeVehicleSettingsSection = section) }
    }

    fun toggleVehicleTabEnabled(tab: VehicleTab, enabled: Boolean) {
        val current = _uiState.value.appConfig
        val updated = AppCustomizationEngine.setVehicleTabEnabled(current, tab, enabled)
        if (updated == current && !enabled) {
            showMessage("At least 1 eVehicle tab must stay visible.")
            return
        }
        updateAppCustomizationConfig { updated }
        val visible = AppCustomizationEngine.visibleVehicleTabs(updated)
        if (_uiState.value.activeVehicleTab !in visible) {
            _uiState.update { it.copy(activeVehicleTab = visible.firstOrNull() ?: VehicleTab.HOME) }
        }
    }

    fun toggleVehicleDrawerDestinationVisible(dest: VehicleDrawerDestination, visible: Boolean) {
        if (dest == VehicleDrawerDestination.SETTINGS && !visible) {
            showMessage("eVehicle Settings stays pinned so you can never lock yourself out.")
            return
        }
        updateAppCustomizationConfig { AppCustomizationEngine.setVehicleDrawerItemVisible(it, dest, visible) }
    }

    fun moveVehicleDrawerDestination(dest: VehicleDrawerDestination, delta: Int) {
        updateAppCustomizationConfig { AppCustomizationEngine.moveVehicleDrawerItem(it, dest, delta) }
    }

    fun applyVehicleDrawerPreset(preset: DrawerPreset) {
        updateAppCustomizationConfig { AppCustomizationEngine.applyVehicleDrawerPreset(it, preset) }
        showMessage("Applied eVehicle sidebar preset: ${preset.label}.")
    }

    fun toggleVehicleMinimalMode(enabled: Boolean) {
        updateAppCustomizationConfig { AppCustomizationEngine.setVehicleMinimalMode(it, enabled) }
        showMessage(
            if (enabled) "1-Tap eVehicle Minimal Mode enabled." else "eVehicle Minimal Mode disabled — restored previous settings."
        )
    }

    fun resetVehicleSettingsSection(section: VehicleSettingsSection) {
        updateAppCustomizationConfig { AppCustomizationEngine.resetVehicleSection(it, section) }
        showMessage("Reset ${section.title} to defaults.")
    }

    fun resetAllVehicleSettings() {
        updateAppCustomizationConfig { AppCustomizationEngine.resetAllVehicleSettings(it) }
        showMessage("Restored all eVehicle settings to defaults.")
    }

    fun selectVehicleTab(tab: VehicleTab) {
        _uiState.update { it.copy(activeVehicleTab = tab, isVehicleSettingsOpen = false, activeVehicleSettingsSection = null) }
    }

    fun selectVehicleCity(city: String) {
        val clean = city.trim().ifBlank { "New Delhi" }
        _uiState.update { it.copy(selectedVehicleCity = clean) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveVehicleCity(currentUserId, clean)
        }
    }

    fun selectGarageVehicle(vehicleId: String) {
        _uiState.update { it.copy(selectedGarageVehicleId = vehicleId) }
    }

    fun selectGarageSubTab(subTab: GarageSubTab) {
        _uiState.update { it.copy(activeGarageSubTab = subTab) }
    }

    fun openVehicleToolModal(modal: ActiveVehicleToolModal?) {
        _uiState.update { it.copy(activeVehicleToolModal = modal) }
        if (modal == ActiveVehicleToolModal.FUEL_PRICES) {
            refreshLiveFuelPrices()
        }
    }

    private fun persistGarageVehicles(vehicles: List<GarageVehicle>) {
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveGarageVehicles(currentUserId, vehicles)
        }
    }

    private fun persistVehicleLiveCache(state: VehicleLiveFetchState) {
        if (!_uiState.value.appConfig.vehicleAutoCacheLiveFetches) return
        val snapshot = VehicleLiveCacheSnapshot(
            challansByPlate = state.fetchedChallansByPlate,
            rcByPlate = state.fetchedRcByPlate,
            puccByPlate = state.fetchedPuccByPlate,
            dlRecords = state.savedDlRecords,
            savedChassisLast5ByPlate = state.savedChassisLast5ByPlate,
            lastChallanCheckByPlate = state.lastChallanCheckByPlate
        )
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveVehicleLiveCache(currentUserId, snapshot)
        }
    }

    fun saveGarageVehicle(vehicle: GarageVehicle) {
        val normalized = normalizeIndianPlate(vehicle.registrationNumber)
        if (normalized.isBlank()) {
            showMessage("Please enter a valid vehicle registration number.")
            return
        }
        val decoded = VehicleReferenceCatalog.decodeIndianPlate(normalized)
        val now = System.currentTimeMillis()
        val enriched = vehicle.copy(
            userId = currentUserId,
            registrationNumber = normalized,
            rtoCode = vehicle.rtoCode?.takeIf { it.isNotBlank() } ?: decoded.rtoCode.takeIf { it.isNotBlank() },
            rtoOfficeName = vehicle.rtoOfficeName?.takeIf { it.isNotBlank() } ?: decoded.rtoOfficeName.takeIf { it.isNotBlank() },
            updatedAtMillis = now
        )
        var updatedList = emptyList<GarageVehicle>()
        _uiState.update { st ->
            val exists = st.garageVehicles.any { it.id == enriched.id || it.registrationNumber.equals(normalized, ignoreCase = true) }
            updatedList = if (exists) {
                st.garageVehicles.map { existing ->
                    if (existing.id == enriched.id || existing.registrationNumber.equals(normalized, ignoreCase = true)) {
                        enriched.copy(id = existing.id, createdAtMillis = existing.createdAtMillis)
                    } else {
                        existing
                    }
                }
            } else {
                listOf(enriched) + st.garageVehicles
            }
            st.copy(
                garageVehicles = updatedList,
                selectedGarageVehicleId = updatedList.firstOrNull { it.registrationNumber.equals(normalized, ignoreCase = true) }?.id
                    ?: st.selectedGarageVehicleId
            )
        }
        persistGarageVehicles(updatedList)
        showMessage("Saved ${formatIndianPlate(normalized)} to My Garage.")
    }

    fun deleteGarageVehicle(vehicleId: String) {
        var updatedList = emptyList<GarageVehicle>()
        _uiState.update { st ->
            updatedList = st.garageVehicles.filterNot { it.id == vehicleId }
            val nextSelected = if (st.selectedGarageVehicleId == vehicleId) {
                updatedList.firstOrNull()?.id
            } else {
                st.selectedGarageVehicleId
            }
            st.copy(garageVehicles = updatedList, selectedGarageVehicleId = nextSelected)
        }
        persistGarageVehicles(updatedList)
        showMessage("Removed vehicle from My Garage.")
    }

    fun attachDocumentToVehicle(vehicleId: String, doc: VehicleDocumentEntry) {
        var updatedList = emptyList<GarageVehicle>()
        _uiState.update { st ->
            updatedList = st.garageVehicles.map { v ->
                if (v.id == vehicleId) {
                    v.copy(
                        documentEntries = listOf(doc) + v.documentEntries.filterNot { it.id == doc.id },
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    v
                }
            }
            st.copy(garageVehicles = updatedList)
        }
        persistGarageVehicles(updatedList)
        showMessage("Attached ${doc.docType} document.")
    }

    fun removeDocumentFromVehicle(vehicleId: String, docId: String) {
        var updatedList = emptyList<GarageVehicle>()
        _uiState.update { st ->
            updatedList = st.garageVehicles.map { v ->
                if (v.id == vehicleId) {
                    v.copy(
                        documentEntries = v.documentEntries.filterNot { it.id == docId },
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    v
                }
            }
            st.copy(garageVehicles = updatedList)
        }
        persistGarageVehicles(updatedList)
        showMessage("Removed attached document.")
    }

    fun scheduleVehicleExpiryReminder(vehicle: GarageVehicle, label: String, dateIso: String) {
        val normalizedDate = parseFlexibleIndianDateToIso(dateIso) ?: LocalDate.now().plusDays(7).toString()
        val parsed = runCatching { LocalDate.parse(normalizedDate) }.getOrNull()
        val remindDate = if (parsed != null && parsed.minusDays(7).isAfter(LocalDate.now())) {
            parsed.minusDays(7).toString()
        } else {
            normalizedDate
        }
        saveReminder(
            title = "${formatIndianPlate(vehicle.registrationNumber)} • $label",
            dateIso = remindDate,
            timeText = "09:30",
            notes = "Vehicle: ${vehicle.brandModel.ifBlank { vehicle.registrationNumber }} • Expiry date: $normalizedDate"
        )
        showMessage("Scheduled $label reminder for $remindDate.")
    }

    fun schedulePuccReminderByPlate(plate: String, validUptoRaw: String) {
        val cleanPlate = normalizeIndianPlate(plate)
        val iso = parseFlexibleIndianDateToIso(validUptoRaw) ?: LocalDate.now().plusMonths(5).toString()
        saveReminder(
            title = "${formatIndianPlate(cleanPlate)} • PUCC Renewal",
            dateIso = iso,
            timeText = "09:30",
            notes = "Live Parivahan PUCC valid upto: $validUptoRaw"
        )
        showMessage("Scheduled PUCC renewal reminder for $iso.")
    }

    fun openVehiclePortal(kind: VehiclePortalKind, plateOrNull: String?) {
        val service = kind.toNativeServiceTab()
        val plate = normalizeIndianPlate(plateOrNull.orEmpty()).ifBlank {
            _uiState.value.vehicleLiveState.registrationNumber.ifBlank {
                _uiState.value.garageVehicles.firstOrNull()?.registrationNumber.orEmpty()
            }
        }
        val savedChassis = _uiState.value.vehicleLiveState.savedChassisLast5ByPlate[plate].orEmpty()
        val detectedState = EVehicleResponseParser.mapStateCodeToVirtualCourtState(
            plateOrCode = plate,
            fallback = _uiState.value.vehicleLiveState.virtualCourtState
        )
        _uiState.update { st ->
            st.copy(
                activeWorkspaceMode = AppWorkspaceMode.VEHICLE_INFO,
                vehicleLiveState = st.vehicleLiveState.copy(
                    isSheetOpen = true,
                    activeService = service,
                    challanEngine = if (service == NativeVehicleServiceTab.ECHALLAN) {
                        ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY
                    } else {
                        st.vehicleLiveState.challanEngine
                    },
                    registrationNumber = plate,
                    virtualCourtState = detectedState,
                    selectedVirtualCourtDepartment = if (detectedState != st.vehicleLiveState.virtualCourtState) "" else st.vehicleLiveState.selectedVirtualCourtDepartment,
                    last5ChassisOrEngine = savedChassis.ifBlank { st.vehicleLiveState.last5ChassisOrEngine },
                    captchaInput = "",
                    errorMessage = null,
                    statusMessage = null,
                    requiresChassisOrEngine = service == NativeVehicleServiceTab.PUCC
                )
            )
        }
        // No-CAPTCHA-first ("Vehicle Info" style): only auto-load CAPTCHA on explicit Virtual Court tab.
        // For e-Challan, Vahan RC, and PUCC, run instant zero-CAPTCHA RTO lookup first!
        if (service == NativeVehicleServiceTab.VIRTUAL_COURT) {
            refreshLiveVehicleCaptcha()
        } else if (plate.length >= 6 && service != NativeVehicleServiceTab.DRIVING_LICENCE && service != NativeVehicleServiceTab.FASTAG) {
            instantLookupVehicleByPlate(plateRaw = plate, openLiveSheetOnMiss = false)
        }
    }

    fun dismissVehicleLiveCenter() {
        vehicleCaptchaJob?.cancel()
        plateStateRefreshJob?.cancel()
        vehicleSubmitJob?.cancel()
        _uiState.update { st ->
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    isSheetOpen = false,
                    isCaptchaLoading = false,
                    isSubmitting = false
                )
            )
        }
    }

    fun selectNativeVehicleService(service: NativeVehicleServiceTab) {
        val plate = normalizeIndianPlate(_uiState.value.vehicleLiveState.registrationNumber)
        val savedChassis = _uiState.value.vehicleLiveState.savedChassisLast5ByPlate[plate].orEmpty()
        val detectedState = EVehicleResponseParser.mapStateCodeToVirtualCourtState(
            plateOrCode = plate,
            fallback = _uiState.value.vehicleLiveState.virtualCourtState
        )
        _uiState.update { st ->
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    activeService = service,
                    virtualCourtState = detectedState,
                    last5ChassisOrEngine = savedChassis.ifBlank { st.vehicleLiveState.last5ChassisOrEngine },
                    captchaBitmap = null,
                    captchaInput = "",
                    errorMessage = null,
                    statusMessage = null,
                    portalNote = null,
                    requiresChassisOrEngine = service == NativeVehicleServiceTab.PUCC
                )
            )
        }
        if (service == NativeVehicleServiceTab.VIRTUAL_COURT) {
            refreshLiveVehicleCaptcha()
        } else if (plate.length >= 6 && service in setOf(
                NativeVehicleServiceTab.ECHALLAN,
                NativeVehicleServiceTab.VAHAN_RC,
                NativeVehicleServiceTab.PUCC
            )
        ) {
            val st = _uiState.value.vehicleLiveState
            val alreadyHasData = st.fetchedRcByPlate.containsKey(plate) || st.lastChallanCheckByPlate.containsKey(plate)
            if (!alreadyHasData && !st.isInstantRtoLookupLoading) {
                instantLookupVehicleByPlate(plateRaw = plate, openLiveSheetOnMiss = false)
            }
        }
    }

    fun selectLiveChallanEngine(engine: ChallanPortalEngine) {
        val changed = _uiState.value.vehicleLiveState.challanEngine != engine
        _uiState.update { st ->
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    challanEngine = engine,
                    challanSearchMode = if (engine == ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY) "VEHICLE" else st.vehicleLiveState.challanSearchMode,
                    captchaBitmap = if (changed) null else st.vehicleLiveState.captchaBitmap,
                    captchaInput = "",
                    errorMessage = null,
                    statusMessage = null,
                    portalNote = null,
                    requiresChassisOrEngine = false
                )
            )
        }
        if (changed && _uiState.value.vehicleLiveState.activeService == NativeVehicleServiceTab.ECHALLAN) {
            refreshLiveVehicleCaptcha(forceReload = true)
        }
    }

    fun selectVirtualCourtDepartment(department: String) {
        val clean = department.trim()
        val changed = _uiState.value.vehicleLiveState.selectedVirtualCourtDepartment != clean
        _uiState.update { st ->
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    selectedVirtualCourtDepartment = clean,
                    captchaBitmap = if (changed) null else st.vehicleLiveState.captchaBitmap,
                    captchaInput = "",
                    errorMessage = null
                )
            )
        }
        val active = _uiState.value.vehicleLiveState
        val usesVCourt = active.activeService == NativeVehicleServiceTab.VIRTUAL_COURT ||
            (active.activeService == NativeVehicleServiceTab.ECHALLAN && active.challanEngine == ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY)
        if (changed && usesVCourt) {
            refreshLiveVehicleCaptcha(forceReload = true)
        }
    }

    fun updateLiveVehiclePlate(raw: String) {
        val clean = normalizeIndianPlate(raw)
        val prevState = _uiState.value.vehicleLiveState.virtualCourtState
        val detectedState = EVehicleResponseParser.mapStateCodeToVirtualCourtState(clean, fallback = prevState)
        val stateChanged = clean.length >= 2 && detectedState != prevState
        val savedChassis = _uiState.value.vehicleLiveState.savedChassisLast5ByPlate[clean]
        _uiState.update { st ->
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    registrationNumber = clean,
                    virtualCourtState = detectedState,
                    selectedVirtualCourtDepartment = if (stateChanged) "" else st.vehicleLiveState.selectedVirtualCourtDepartment,
                    virtualCourtDepartments = if (stateChanged) emptyList() else st.vehicleLiveState.virtualCourtDepartments,
                    last5ChassisOrEngine = savedChassis ?: st.vehicleLiveState.last5ChassisOrEngine,
                    errorMessage = null
                )
            )
        }
        val live = _uiState.value.vehicleLiveState
        val usesVCourt = live.activeService == NativeVehicleServiceTab.VIRTUAL_COURT ||
            (live.activeService == NativeVehicleServiceTab.ECHALLAN && live.challanEngine == ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY)
        val captchaAlreadyActive = live.activeService == NativeVehicleServiceTab.VIRTUAL_COURT ||
            live.captchaBitmap != null || live.isCaptchaLoading || live.aiPendingLookupMessageId != null
        if (stateChanged && usesVCourt && captchaAlreadyActive && (live.isSheetOpen || live.aiPendingLookupMessageId != null)) {
            plateStateRefreshJob?.cancel()
            plateStateRefreshJob = viewModelScope.launch {
                delay(450L)
                val latest = _uiState.value.vehicleLiveState
                val stillUsesVCourt = latest.activeService == NativeVehicleServiceTab.VIRTUAL_COURT ||
                    (latest.activeService == NativeVehicleServiceTab.ECHALLAN && latest.challanEngine == ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY)
                if (stillUsesVCourt && (latest.isSheetOpen || latest.aiPendingLookupMessageId != null)) {
                    refreshLiveVehicleCaptcha(forceReload = true)
                }
            }
        }
    }

    fun updateLiveChallanSearchMode(mode: String) {
        val normalizedMode = mode.uppercase()
        val changed = _uiState.value.vehicleLiveState.challanSearchMode != normalizedMode
        _uiState.update { st ->
            val nextEngine = if (normalizedMode != "VEHICLE") {
                ChallanPortalEngine.PARIVAHAN_ECHALLAN
            } else {
                st.vehicleLiveState.challanEngine
            }
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    challanSearchMode = normalizedMode,
                    challanEngine = nextEngine,
                    errorMessage = null,
                    captchaInput = ""
                )
            )
        }
        if (changed && _uiState.value.vehicleLiveState.activeService == NativeVehicleServiceTab.ECHALLAN) {
            refreshLiveVehicleCaptcha(forceReload = true)
        }
    }

    fun updateLiveChallanNumber(value: String) {
        _uiState.update { st ->
            st.copy(vehicleLiveState = st.vehicleLiveState.copy(challanNumberInput = value.trim().uppercase(), errorMessage = null))
        }
    }

    fun updateLiveDlNumber(value: String) {
        _uiState.update { st ->
            st.copy(vehicleLiveState = st.vehicleLiveState.copy(dlNumberInput = value.trim().uppercase(), errorMessage = null))
        }
    }

    fun updateLiveDlDob(value: String) {
        _uiState.update { st ->
            st.copy(vehicleLiveState = st.vehicleLiveState.copy(dlDobInput = value.trim(), errorMessage = null))
        }
    }

    fun updateLiveLast5Chassis(value: String) {
        val clean = EVehicleResponseParser.normalizeLast5ChassisInput(value)
        val plate = normalizeIndianPlate(_uiState.value.vehicleLiveState.registrationNumber)
        var latestState: VehicleLiveFetchState? = null
        _uiState.update { st ->
            val updatedChassisMap = if (plate.isNotBlank() && clean.length == 5) {
                st.vehicleLiveState.savedChassisLast5ByPlate + (plate to clean)
            } else {
                st.vehicleLiveState.savedChassisLast5ByPlate
            }
            val next = st.vehicleLiveState.copy(
                last5ChassisOrEngine = clean,
                savedChassisLast5ByPlate = updatedChassisMap,
                errorMessage = null
            )
            latestState = next
            st.copy(vehicleLiveState = next)
        }
        latestState?.let { if (plate.isNotBlank() && clean.length == 5) persistVehicleLiveCache(it) }
    }

    fun updateLiveVirtualCourtState(stateName: String) {
        val changed = _uiState.value.vehicleLiveState.virtualCourtState != stateName
        _uiState.update { st ->
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    virtualCourtState = stateName,
                    selectedVirtualCourtDepartment = if (changed) "" else st.vehicleLiveState.selectedVirtualCourtDepartment,
                    virtualCourtDepartments = if (changed) emptyList() else st.vehicleLiveState.virtualCourtDepartments,
                    captchaBitmap = null,
                    captchaInput = "",
                    errorMessage = null
                )
            )
        }
        val live = _uiState.value.vehicleLiveState
        val usesVCourt = live.activeService == NativeVehicleServiceTab.VIRTUAL_COURT ||
            (live.activeService == NativeVehicleServiceTab.ECHALLAN && live.challanEngine == ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY)
        if (changed && usesVCourt) {
            refreshLiveVehicleCaptcha(forceReload = true)
        }
    }

    fun updateLiveVehicleCaptchaInput(value: String) {
        _uiState.update { st ->
            st.copy(vehicleLiveState = st.vehicleLiveState.copy(captchaInput = value.take(64), errorMessage = null))
        }
    }

    /**
     * Loads a fresh live CAPTCHA from the active official RTO/government portal.
     * When [preserveFeedback] is true (e.g. automatic CAPTCHA refresh right after a submit error
     * or verified lookup), keeps the existing [VehicleLiveFetchState.errorMessage] /
     * [VehicleLiveFetchState.statusMessage] visible so feedback is NEVER silently wiped!
     */
    fun refreshLiveVehicleCaptcha(
        forceReload: Boolean = true,
        preserveFeedback: Boolean = false
    ) {
        val bridge = vehicleBridge ?: run {
            _uiState.update { st ->
                st.copy(vehicleLiveState = st.vehicleLiveState.copy(errorMessage = "Vehicle bridge unavailable."))
            }
            return
        }
        val current = _uiState.value.vehicleLiveState
        val service = current.activeService
        if (service == NativeVehicleServiceTab.FASTAG) return

        val usesVCourtForChallan = service == NativeVehicleServiceTab.ECHALLAN &&
            current.challanEngine == ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY &&
            current.challanSearchMode.equals("VEHICLE", ignoreCase = true)

        plateStateRefreshJob?.cancel()
        vehicleCaptchaJob?.cancel()
        val reqGen = ++vehicleCaptchaGeneration
        vehicleCaptchaJob = viewModelScope.launch {
            _uiState.update { st ->
                st.copy(
                    vehicleLiveState = st.vehicleLiveState.copy(
                        isCaptchaLoading = true,
                        captchaInput = "",
                        errorMessage = if (preserveFeedback) st.vehicleLiveState.errorMessage else null,
                        statusMessage = if (preserveFeedback) {
                            st.vehicleLiveState.statusMessage
                        } else if (usesVCourtForChallan) {
                            "Connecting to official Virtual Traffic Court (${st.vehicleLiveState.virtualCourtState}) — no chassis digits needed…"
                        } else {
                            "Connecting to official ${service.label} server…"
                        }
                    )
                )
            }

            val latest = _uiState.value.vehicleLiveState
            val result = when {
                usesVCourtForChallan -> bridge.prepareVirtualCourtSession(
                    stateName = latest.virtualCourtState,
                    departmentHint = latest.selectedVirtualCourtDepartment,
                    forceReload = forceReload
                )
                service == NativeVehicleServiceTab.ECHALLAN -> bridge.prepareEChallanSession(
                    searchMode = latest.challanSearchMode,
                    forceReload = forceReload
                )
                service == NativeVehicleServiceTab.VAHAN_RC -> bridge.prepareVahanRcSession(forceReload = forceReload)
                service == NativeVehicleServiceTab.PUCC -> bridge.preparePuccSession(forceReload = forceReload)
                service == NativeVehicleServiceTab.VIRTUAL_COURT -> bridge.prepareVirtualCourtSession(
                    stateName = latest.virtualCourtState,
                    departmentHint = latest.selectedVirtualCourtDepartment,
                    forceReload = forceReload
                )
                service == NativeVehicleServiceTab.DRIVING_LICENCE -> {
                    val dlStateCode = latest.dlNumberInput.trim().uppercase().take(2)
                        .takeIf { it.length == 2 && it.all(Char::isLetter) }
                        ?: latest.registrationNumber.trim().uppercase().take(2)
                            .takeIf { it.length == 2 && it.all(Char::isLetter) }
                        ?: "HR"
                    bridge.prepareSarathiDlSession(forceReload = forceReload, stateCodeHint = dlStateCode)
                }
                else -> return@launch
            }

            // Ensure a newer request hasn't superseded us and we didn't switch service tab while loading
            if (reqGen != vehicleCaptchaGeneration || _uiState.value.vehicleLiveState.activeService != service) return@launch

            _uiState.update { st ->
                val cur = st.vehicleLiveState
                val nextStatus = when {
                    preserveFeedback && !cur.errorMessage.isNullOrBlank() -> cur.statusMessage
                    preserveFeedback && !cur.statusMessage.isNullOrBlank() -> cur.statusMessage
                    result.ok -> result.portalNote ?: "Live ${service.label} CAPTCHA ready."
                    else -> null
                }
                val nextError = when {
                    !result.ok -> result.errorMessage ?: "Could not load CAPTCHA. Tap Refresh."
                    preserveFeedback -> cur.errorMessage
                    else -> null
                }
                val rawPortalNote = result.portalNote ?: cur.portalNote
                val dedupedPortalNote = rawPortalNote?.takeUnless { note ->
                    !nextStatus.isNullOrBlank() && note.trim().equals(nextStatus.trim(), ignoreCase = true)
                }
                st.copy(
                    vehicleLiveState = cur.copy(
                        isCaptchaLoading = false,
                        captchaBitmap = if (result.ok) {
                            result.captchaBitmap ?: cur.captchaBitmap
                        } else if (preserveFeedback) {
                            cur.captchaBitmap
                        } else {
                            null
                        },
                        requiresChassisOrEngine = if (usesVCourtForChallan) false else (result.requiresChassisOrEngine || service == NativeVehicleServiceTab.PUCC),
                        portalNote = dedupedPortalNote,
                        virtualCourtDepartments = result.availableDepartments.ifEmpty { cur.virtualCourtDepartments },
                        selectedVirtualCourtDepartment = result.selectedDepartment.ifBlank { cur.selectedVirtualCourtDepartment },
                        statusMessage = nextStatus,
                        errorMessage = nextError
                    )
                )
            }
        }
    }

    fun submitLiveVehicleLookup() {
        val bridge = vehicleBridge ?: return
        val live = _uiState.value.vehicleLiveState
        val service = live.activeService
        if (service == NativeVehicleServiceTab.FASTAG) return

        val plate = normalizeIndianPlate(live.registrationNumber)
        val captcha = live.captchaInput.trim()

        if (captcha.isBlank() && live.captchaBitmap != null) {
            _uiState.update { st ->
                st.copy(vehicleLiveState = st.vehicleLiveState.copy(errorMessage = "Please enter the CAPTCHA shown above."))
            }
            return
        }

        val usesVCourtForChallan = service == NativeVehicleServiceTab.ECHALLAN &&
            live.challanEngine == ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY &&
            live.challanSearchMode.equals("VEHICLE", ignoreCase = true)

        when (service) {
            NativeVehicleServiceTab.ECHALLAN -> {
                val mode = live.challanSearchMode.uppercase()
                if (mode == "VEHICLE" && plate.length < 6) {
                    _uiState.update { st ->
                        st.copy(vehicleLiveState = st.vehicleLiveState.copy(errorMessage = "Enter a valid vehicle number (e.g. HR30AG8437)."))
                    }
                    return
                }
                if (mode == "CHALLAN" && live.challanNumberInput.isBlank()) {
                    _uiState.update { st ->
                        st.copy(vehicleLiveState = st.vehicleLiveState.copy(errorMessage = "Enter the Challan Number."))
                    }
                    return
                }
                if (mode == "DL" && live.dlNumberInput.isBlank()) {
                    _uiState.update { st ->
                        st.copy(vehicleLiveState = st.vehicleLiveState.copy(errorMessage = "Enter the Driving Licence number."))
                    }
                    return
                }
                // NOTE: Never block on missing last5ChassisOrEngine — users can query with ONLY Vehicle No. + CAPTCHA!
            }
            NativeVehicleServiceTab.VAHAN_RC -> {
                if (plate.length < 6) {
                    _uiState.update { st ->
                        st.copy(vehicleLiveState = st.vehicleLiveState.copy(errorMessage = "Enter a valid registration number."))
                    }
                    return
                }
            }
            NativeVehicleServiceTab.PUCC -> {
                if (plate.length < 6 || live.last5ChassisOrEngine.length < 5) {
                    _uiState.update { st ->
                        st.copy(vehicleLiveState = st.vehicleLiveState.copy(errorMessage = "Enter both Registration Number and last 5 characters of Chassis Number."))
                    }
                    return
                }
            }
            NativeVehicleServiceTab.VIRTUAL_COURT -> {
                if (plate.length < 6 && live.challanNumberInput.isBlank()) {
                    _uiState.update { st ->
                        st.copy(vehicleLiveState = st.vehicleLiveState.copy(errorMessage = "Enter Vehicle Registration Number or Challan/CNR Number."))
                    }
                    return
                }
            }
            NativeVehicleServiceTab.DRIVING_LICENCE -> {
                if (live.dlNumberInput.isBlank() || live.dlDobInput.isBlank()) {
                    _uiState.update { st ->
                        st.copy(vehicleLiveState = st.vehicleLiveState.copy(errorMessage = "Enter both Driving Licence Number and Date of Birth (DD-MM-YYYY)."))
                    }
                    return
                }
            }
            NativeVehicleServiceTab.FASTAG -> return
        }

        vehicleSubmitJob?.cancel()
        vehicleSubmitJob = viewModelScope.launch {
            _uiState.update { st ->
                st.copy(
                    vehicleLiveState = st.vehicleLiveState.copy(
                        isSubmitting = true,
                        errorMessage = null,
                        statusMessage = if (usesVCourtForChallan) {
                            "Fetching live RTO challans from eCourts Virtual Court (${live.virtualCourtState})…"
                        } else {
                            "Submitting to official ${service.label} portal…"
                        }
                    )
                )
            }

            when (service) {
                NativeVehicleServiceTab.ECHALLAN -> {
                    val res = if (usesVCourtForChallan) {
                        bridge.submitVirtualCourtSession(
                            registrationNumber = plate,
                            challanNumber = "",
                            captchaText = captcha
                        )
                    } else {
                        bridge.submitEChallanSession(
                            searchMode = live.challanSearchMode,
                            registrationNumber = plate,
                            challanNumber = live.challanNumberInput,
                            dlNumber = live.dlNumberInput,
                            last5ChassisOrEngine = live.last5ChassisOrEngine,
                            captchaText = captcha
                        )
                    }
                    val cacheKey = plate.ifBlank { live.challanNumberInput.ifBlank { live.dlNumberInput } }
                    val checkedSource = if (usesVCourtForChallan) {
                        "Virtual Court (${live.selectedVirtualCourtDepartment.ifBlank { live.virtualCourtState }})"
                    } else {
                        "Parivahan e-Challan"
                    }
                    var snapshotToSave: VehicleLiveFetchState? = null
                    _uiState.update { st ->
                        val existing = st.vehicleLiveState.fetchedChallansByPlate[cacheKey].orEmpty()
                        val validNew = res.challans.filter(::isValidLiveChallanRecord)
                        val portalTag = if (usesVCourtForChallan) "virtual" else "parivahan"
                        val updatedChallans = if (res.ok && cacheKey.isNotBlank()) {
                            val merged = EVehicleResponseParser.mergePortalChallans(existing, validNew, portalTag)
                            st.vehicleLiveState.fetchedChallansByPlate + (cacheKey to merged)
                        } else {
                            st.vehicleLiveState.fetchedChallansByPlate
                        }
                        val updatedCheckLog = if (res.ok && cacheKey.isNotBlank()) {
                            val checkLabel = "RTO Verified at ${currentClockLabel()} • $checkedSource • ${validNew.size} challan(s)"
                            st.vehicleLiveState.lastChallanCheckByPlate + (cacheKey to checkLabel)
                        } else {
                            st.vehicleLiveState.lastChallanCheckByPlate
                        }
                        val next = st.vehicleLiveState.copy(
                            isSubmitting = false,
                            captchaInput = "",
                            requiresChassisOrEngine = if (usesVCourtForChallan) false else (st.vehicleLiveState.requiresChassisOrEngine || res.requiresChassisOrEngine),
                            fetchedChallansByPlate = updatedChallans,
                            lastChallanCheckByPlate = updatedCheckLog,
                            statusMessage = if (res.ok) res.message else null,
                            errorMessage = if (res.ok) null else res.errorMessage
                        )
                        snapshotToSave = next
                        st.copy(vehicleLiveState = next)
                    }
                    snapshotToSave?.let { if (res.ok) persistVehicleLiveCache(it) }
                    if (res.ok && cacheKey.isNotBlank()) {
                        syncInlineVehicleChatCardAfterLookup(cacheKey, res.message, service)
                        if (_uiState.value.appConfig.autoSyncLiveVehicleToGarage &&
                            plate.isNotBlank() &&
                            _uiState.value.garageVehicles.any { it.registrationNumber.equals(plate, ignoreCase = true) }
                        ) {
                            syncLiveVehicleDataToGarage(plate)
                        }
                    }
                    if (res.needsFreshCaptcha || res.ok) {
                        refreshLiveVehicleCaptcha(
                            forceReload = usesVCourtForChallan,
                            preserveFeedback = true
                        )
                    }
                }

                NativeVehicleServiceTab.VAHAN_RC -> {
                    val res = bridge.submitVahanRcSession(
                        registrationNumber = plate,
                        captchaText = captcha
                    )
                    var snapshotToSave: VehicleLiveFetchState? = null
                    _uiState.update { st ->
                        val updatedRc = if (res.ok && res.record != null) {
                            st.vehicleLiveState.fetchedRcByPlate + (plate to res.record)
                        } else {
                            st.vehicleLiveState.fetchedRcByPlate
                        }
                        val next = st.vehicleLiveState.copy(
                            isSubmitting = false,
                            captchaInput = "",
                            fetchedRcByPlate = updatedRc,
                            statusMessage = if (res.ok) res.message else null,
                            errorMessage = if (res.ok) null else res.errorMessage
                        )
                        snapshotToSave = next
                        st.copy(vehicleLiveState = next)
                    }
                    snapshotToSave?.let { if (res.ok) persistVehicleLiveCache(it) }
                    if (res.ok && plate.isNotBlank()) {
                        syncInlineVehicleChatCardAfterLookup(plate, res.message, service)
                        if (_uiState.value.appConfig.autoSyncLiveVehicleToGarage) {
                            syncLiveVehicleDataToGarage(plate)
                        }
                    }
                    if (res.needsFreshCaptcha) {
                        refreshLiveVehicleCaptcha(forceReload = true, preserveFeedback = true)
                    }
                }

                NativeVehicleServiceTab.PUCC -> {
                    val res = bridge.submitPuccSession(
                        registrationNumber = plate,
                        last5Chassis = live.last5ChassisOrEngine,
                        captchaText = captcha
                    )
                    var snapshotToSave: VehicleLiveFetchState? = null
                    _uiState.update { st ->
                        val updatedPucc = if (res.ok && res.record != null) {
                            st.vehicleLiveState.fetchedPuccByPlate + (plate to res.record)
                        } else {
                            st.vehicleLiveState.fetchedPuccByPlate
                        }
                        val next = st.vehicleLiveState.copy(
                            isSubmitting = false,
                            captchaInput = "",
                            fetchedPuccByPlate = updatedPucc,
                            statusMessage = if (res.ok) res.message else null,
                            errorMessage = if (res.ok) null else res.errorMessage
                        )
                        snapshotToSave = next
                        st.copy(vehicleLiveState = next)
                    }
                    snapshotToSave?.let { if (res.ok) persistVehicleLiveCache(it) }
                    if (res.ok && plate.isNotBlank()) {
                        syncInlineVehicleChatCardAfterLookup(plate, res.message, service)
                        if (_uiState.value.appConfig.autoSyncLiveVehicleToGarage &&
                            _uiState.value.garageVehicles.any { it.registrationNumber.equals(plate, ignoreCase = true) }
                        ) {
                            syncLiveVehicleDataToGarage(plate)
                        }
                    }
                    if (res.needsFreshCaptcha) {
                        refreshLiveVehicleCaptcha(forceReload = true, preserveFeedback = true)
                    }
                }

                NativeVehicleServiceTab.VIRTUAL_COURT -> {
                    val res = bridge.submitVirtualCourtSession(
                        registrationNumber = plate,
                        challanNumber = live.challanNumberInput,
                        captchaText = captcha
                    )
                    val cacheKey = plate.ifBlank { live.challanNumberInput }
                    val deptLabel = live.selectedVirtualCourtDepartment.ifBlank { live.virtualCourtState }
                    var snapshotToSave: VehicleLiveFetchState? = null
                    _uiState.update { st ->
                        val existing = st.vehicleLiveState.fetchedChallansByPlate[cacheKey].orEmpty()
                        val validNew = res.challans.filter(::isValidLiveChallanRecord)
                        val merged = if (res.ok && cacheKey.isNotBlank()) {
                            EVehicleResponseParser.mergePortalChallans(existing, validNew, "virtual")
                        } else {
                            existing
                        }
                        val updatedChallans = if (res.ok && cacheKey.isNotBlank()) {
                            st.vehicleLiveState.fetchedChallansByPlate + (cacheKey to merged)
                        } else {
                            st.vehicleLiveState.fetchedChallansByPlate
                        }
                        val updatedCheckLog = if (res.ok && cacheKey.isNotBlank()) {
                            val checkLabel = "RTO Verified at ${currentClockLabel()} • Virtual Court ($deptLabel) • ${validNew.size} challan(s)"
                            st.vehicleLiveState.lastChallanCheckByPlate + (cacheKey to checkLabel)
                        } else {
                            st.vehicleLiveState.lastChallanCheckByPlate
                        }
                        val next = st.vehicleLiveState.copy(
                            isSubmitting = false,
                            captchaInput = "",
                            fetchedChallansByPlate = updatedChallans,
                            lastChallanCheckByPlate = updatedCheckLog,
                            statusMessage = if (res.ok) res.message else null,
                            errorMessage = if (res.ok) null else res.errorMessage
                        )
                        snapshotToSave = next
                        st.copy(vehicleLiveState = next)
                    }
                    snapshotToSave?.let { if (res.ok) persistVehicleLiveCache(it) }
                    if (res.ok && cacheKey.isNotBlank()) {
                        syncInlineVehicleChatCardAfterLookup(cacheKey, res.message, service)
                        if (_uiState.value.appConfig.autoSyncLiveVehicleToGarage &&
                            plate.isNotBlank() &&
                            _uiState.value.garageVehicles.any { it.registrationNumber.equals(plate, ignoreCase = true) }
                        ) {
                            syncLiveVehicleDataToGarage(plate)
                        }
                    }
                    if (res.needsFreshCaptcha || res.ok) {
                        refreshLiveVehicleCaptcha(forceReload = true, preserveFeedback = true)
                    }
                }

                NativeVehicleServiceTab.DRIVING_LICENCE -> {
                    val res = bridge.submitSarathiDlSession(
                        dlNumber = live.dlNumberInput,
                        dobDdMmYyyy = live.dlDobInput,
                        captchaText = captcha
                    )
                    var snapshotToSave: VehicleLiveFetchState? = null
                    _uiState.update { st ->
                        val updatedDls = if (res.ok && res.record != null) {
                            listOf(res.record) + st.vehicleLiveState.savedDlRecords.filterNot {
                                it.dlNumber.equals(res.record.dlNumber, ignoreCase = true)
                            }
                        } else {
                            st.vehicleLiveState.savedDlRecords
                        }
                        val next = st.vehicleLiveState.copy(
                            isSubmitting = false,
                            captchaInput = "",
                            savedDlRecords = updatedDls,
                            statusMessage = if (res.ok) res.message else null,
                            errorMessage = if (res.ok) null else res.errorMessage
                        )
                        snapshotToSave = next
                        st.copy(vehicleLiveState = next)
                    }
                    snapshotToSave?.let { if (res.ok) persistVehicleLiveCache(it) }
                    if (res.needsFreshCaptcha) {
                        refreshLiveVehicleCaptcha(forceReload = true, preserveFeedback = true)
                    }
                }

                NativeVehicleServiceTab.FASTAG -> Unit
            }
        }
    }

    /**
     * Tier-1 instant live RTO lookup (no CAPTCHA / no chassis digits required).
     * Fetches RC, owner, insurance, PUCC, and challans concurrently from live RTO-backed endpoints.
     * On cache miss for a specific vehicle, either surfaces clear status or seamlessly opens the
     * official MoRTH / eCourts Virtual Traffic Court CAPTCHA session when [openLiveSheetOnMiss] is true.
     */
    fun instantLookupVehicleByPlate(
        plateRaw: String,
        openLiveSheetOnMiss: Boolean = false,
        preferredPortalOnMiss: VehiclePortalKind = VehiclePortalKind.ECHALLAN
    ) {
        val cleanPlate = normalizeIndianPlate(plateRaw)
        if (cleanPlate.length < 6) {
            showMessage("Enter a valid Indian vehicle number (e.g. HR30G2624).")
            return
        }
        viewModelScope.launch {
            _uiState.update { st ->
                st.copy(
                    vehicleLiveState = st.vehicleLiveState.copy(
                        isInstantRtoLookupLoading = true,
                        instantRtoStatusBanner = "Fetching live RTO RC, Insurance & Challans for ${formatIndianPlate(cleanPlate)}…"
                    )
                )
            }
            val result = EVehicleRtoApiClient.fetchUnifiedVehicleDossier(cleanPlate)
            if (result.isHit) {
                var snapshotToSave: VehicleLiveFetchState? = null
                _uiState.update { st ->
                    val cur = st.vehicleLiveState
                    val nextRc = if (result.rc != null) {
                        cur.fetchedRcByPlate + (cleanPlate to result.rc)
                    } else {
                        cur.fetchedRcByPlate
                    }
                    val nextPucc = if (result.pucc != null) {
                        cur.fetchedPuccByPlate + (cleanPlate to result.pucc)
                    } else {
                        cur.fetchedPuccByPlate
                    }
                    val nextChallans = if (result.challansVerified) {
                        cur.fetchedChallansByPlate + (cleanPlate to result.challans)
                    } else {
                        cur.fetchedChallansByPlate
                    }
                    val nextChallanChecks = if (result.challansVerified) {
                        val paidSuffix = if (result.paidChallanCountHint > 0) {
                            " • ${result.paidChallanCountHint} paid on RTO record"
                        } else ""
                        cur.lastChallanCheckByPlate + (cleanPlate to "Verified via Live RTO Sync (${LocalDate.now()})$paidSuffix")
                    } else {
                        cur.lastChallanCheckByPlate
                    }
                    val next = cur.copy(
                        isInstantRtoLookupLoading = false,
                        instantRtoStatusBanner = result.statusMessage,
                        statusMessage = result.statusMessage,
                        fetchedRcByPlate = nextRc,
                        fetchedPuccByPlate = nextPucc,
                        fetchedChallansByPlate = nextChallans,
                        lastChallanCheckByPlate = nextChallanChecks
                    )
                    snapshotToSave = next
                    st.copy(vehicleLiveState = next)
                }
                snapshotToSave?.let(::persistVehicleLiveCache)
                syncLiveVehicleDataToGarage(cleanPlate)
                val liveNow = _uiState.value.vehicleLiveState
                if (!result.challansVerified &&
                    liveNow.isSheetOpen &&
                    liveNow.activeService == NativeVehicleServiceTab.ECHALLAN &&
                    liveNow.captchaBitmap == null &&
                    !liveNow.isCaptchaLoading
                ) {
                    refreshLiveVehicleCaptcha(forceReload = true, preserveFeedback = true)
                }
            } else {
                _uiState.update { st ->
                    st.copy(
                        vehicleLiveState = st.vehicleLiveState.copy(
                            isInstantRtoLookupLoading = false,
                            instantRtoStatusBanner = result.statusMessage
                        )
                    )
                }
                val liveNow = _uiState.value.vehicleLiveState
                if (openLiveSheetOnMiss) {
                    openVehiclePortal(preferredPortalOnMiss, cleanPlate)
                    refreshLiveVehicleCaptcha(forceReload = true, preserveFeedback = true)
                } else if (liveNow.isSheetOpen &&
                    liveNow.activeService in setOf(
                        NativeVehicleServiceTab.ECHALLAN,
                        NativeVehicleServiceTab.VAHAN_RC,
                        NativeVehicleServiceTab.PUCC
                    ) &&
                    liveNow.captchaBitmap == null &&
                    !liveNow.isCaptchaLoading
                ) {
                    // Instant RTO mirror missed this specific vehicle — seamlessly prepare official govt fallback
                    refreshLiveVehicleCaptcha(forceReload = true, preserveFeedback = true)
                }
            }
        }
    }

    /**
     * Live RTO lookup by Challan Number (Tier-1 instant -> official Parivahan e-Challan CAPTCHA fallback).
     */
    fun instantLookupChallanByNumber(challanNoRaw: String) {
        val cleanNo = challanNoRaw.trim().uppercase()
        if (cleanNo.length < 6) {
            showMessage("Enter a valid Traffic Challan number.")
            return
        }
        viewModelScope.launch {
            _uiState.update { st ->
                st.copy(
                    vehicleLiveState = st.vehicleLiveState.copy(
                        isInstantRtoLookupLoading = true,
                        instantRtoStatusBanner = "Checking live RTO challan $cleanNo…"
                    )
                )
            }
            val result = EVehicleRtoApiClient.fetchLiveChallanByNumber(cleanNo)
            if (result.ok) {
                val targetPlate = result.resolvedPlate.ifBlank {
                    normalizeIndianPlate(_uiState.value.vehicleLiveState.registrationNumber)
                }
                var snapshotToSave: VehicleLiveFetchState? = null
                _uiState.update { st ->
                    val cur = st.vehicleLiveState
                    val nextChallans = if (targetPlate.isNotBlank() && result.challans.isNotEmpty()) {
                        cur.fetchedChallansByPlate + (targetPlate to result.challans)
                    } else {
                        cur.fetchedChallansByPlate
                    }
                    val nextChecks = if (targetPlate.isNotBlank()) {
                        cur.lastChallanCheckByPlate + (targetPlate to "Verified via Live RTO Sync (${LocalDate.now()})")
                    } else {
                        cur.lastChallanCheckByPlate
                    }
                    val next = cur.copy(
                        isInstantRtoLookupLoading = false,
                        registrationNumber = targetPlate.ifBlank { cur.registrationNumber },
                        instantRtoStatusBanner = result.message,
                        statusMessage = result.message,
                        fetchedChallansByPlate = nextChallans,
                        lastChallanCheckByPlate = nextChecks
                    )
                    snapshotToSave = next
                    st.copy(vehicleLiveState = next)
                }
                snapshotToSave?.let(::persistVehicleLiveCache)
                if (targetPlate.isNotBlank()) syncLiveVehicleDataToGarage(targetPlate)
            } else {
                _uiState.update { st ->
                    st.copy(
                        vehicleLiveState = st.vehicleLiveState.copy(
                            isInstantRtoLookupLoading = false,
                            instantRtoStatusBanner = result.message
                        )
                    )
                }
                val liveNow = _uiState.value.vehicleLiveState
                if (liveNow.isSheetOpen && liveNow.activeService == NativeVehicleServiceTab.ECHALLAN &&
                    liveNow.captchaBitmap == null && !liveNow.isCaptchaLoading
                ) {
                    refreshLiveVehicleCaptcha(forceReload = true, preserveFeedback = true)
                }
            }
        }
    }

    /**
     * Live Sarathi Driving Licence lookup (Tier-1 instant -> official Sarathi Parivahan CAPTCHA fallback).
     */
    fun instantLookupDrivingLicence(dlNumberRaw: String, dobRaw: String) {
        val cleanDl = dlNumberRaw.trim().uppercase()
        if (cleanDl.length < 8) {
            showMessage("Enter a valid Indian Driving Licence number.")
            return
        }
        viewModelScope.launch {
            _uiState.update { st ->
                st.copy(
                    vehicleLiveState = st.vehicleLiveState.copy(
                        isInstantRtoLookupLoading = true,
                        instantRtoStatusBanner = "Verifying live Sarathi Driving Licence $cleanDl…"
                    )
                )
            }
            val result = EVehicleRtoApiClient.fetchLiveRtoDl(cleanDl, dobRaw)
            if (result.ok && result.record != null) {
                var snapshotToSave: VehicleLiveFetchState? = null
                _uiState.update { st ->
                    val cur = st.vehicleLiveState
                    val updated = listOf(result.record) + cur.savedDlRecords.filterNot {
                        it.dlNumber.equals(result.record.dlNumber, ignoreCase = true)
                    }
                    val next = cur.copy(
                        isInstantRtoLookupLoading = false,
                        instantRtoStatusBanner = result.message,
                        statusMessage = result.message,
                        savedDlRecords = updated
                    )
                    snapshotToSave = next
                    st.copy(vehicleLiveState = next)
                }
                snapshotToSave?.let(::persistVehicleLiveCache)
                showMessage(result.message)
            } else {
                _uiState.update { st ->
                    st.copy(
                        vehicleLiveState = st.vehicleLiveState.copy(
                            isInstantRtoLookupLoading = false,
                            instantRtoStatusBanner = result.message
                        )
                    )
                }
                val liveNow = _uiState.value.vehicleLiveState
                if (liveNow.isSheetOpen && liveNow.activeService == NativeVehicleServiceTab.DRIVING_LICENCE &&
                    liveNow.captchaBitmap == null && !liveNow.isCaptchaLoading
                ) {
                    refreshLiveVehicleCaptcha(forceReload = true, preserveFeedback = true)
                }
            }
        }
    }

    /**
     * Fetches live daily Indian Petrol, Diesel & CNG rates from GoodReturns + VahanX (zero hardcoded dummy rates).
     */
    fun refreshLiveFuelPrices(cityOverride: String? = null) {
        val targetCity = (cityOverride ?: _uiState.value.selectedVehicleCity).trim().ifBlank { "New Delhi" }
        viewModelScope.launch {
            _uiState.update { st ->
                st.copy(
                    vehicleLiveState = st.vehicleLiveState.copy(
                        liveFuelRatesLoading = true,
                        liveFuelRatesError = null
                    )
                )
            }
            val result = EVehicleRtoApiClient.fetchLiveFuelRates(targetCity)
            _uiState.update { st ->
                st.copy(
                    vehicleLiveState = st.vehicleLiveState.copy(
                        liveFuelRatesLoading = false,
                        liveFuelRates = if (result.ok) result.rates else st.vehicleLiveState.liveFuelRates,
                        liveFuelRatesAsOf = if (result.ok) result.asOfLabel else st.vehicleLiveState.liveFuelRatesAsOf,
                        liveFuelRatesSource = if (result.ok) result.sourceLabel else st.vehicleLiveState.liveFuelRatesSource,
                        liveFuelRatesError = if (result.ok) null else result.errorMessage
                    )
                )
            }
        }
    }

    /**
     * Fetches today's live Petrol/Diesel/CNG rate for ANY Indian city typed by the user (e.g. Palwal, Gurgaon, Jaipur).
     */
    fun searchSingleCityLiveFuelPrice(cityName: String) {
        val cleanCity = cityName.trim()
        if (cleanCity.length < 2) return
        viewModelScope.launch {
            _uiState.update { st ->
                st.copy(
                    vehicleLiveState = st.vehicleLiveState.copy(
                        liveFuelRatesLoading = true,
                        liveFuelRatesError = null
                    )
                )
            }
            val singleRate = EVehicleRtoApiClient.fetchLiveFuelRateForSingleCity(cleanCity)
            if (singleRate != null) {
                _uiState.update { st ->
                    val existing = st.vehicleLiveState.liveFuelRates.filterNot {
                        it.city.equals(singleRate.city, ignoreCase = true)
                    }
                    st.copy(
                        selectedVehicleCity = singleRate.city,
                        vehicleLiveState = st.vehicleLiveState.copy(
                            liveFuelRatesLoading = false,
                            liveFuelRates = listOf(singleRate) + existing,
                            liveFuelRatesAsOf = singleRate.asOfDate.ifBlank { st.vehicleLiveState.liveFuelRatesAsOf.orEmpty() },
                            liveFuelRatesSource = singleRate.sourceLabel.ifBlank { st.vehicleLiveState.liveFuelRatesSource.orEmpty() },
                            liveFuelRatesError = null
                        )
                    )
                }
            } else {
                _uiState.update { st ->
                    st.copy(
                        vehicleLiveState = st.vehicleLiveState.copy(
                            liveFuelRatesLoading = false,
                            liveFuelRatesError = "No live fuel price page found for '$cleanCity'. Try a nearby Indian city or district HQ."
                        )
                    )
                }
            }
        }
    }

    fun markChallanSettled(plate: String, challanId: String) {
        val cleanPlate = normalizeIndianPlate(plate)
        var snapshotToSave: VehicleLiveFetchState? = null
        _uiState.update { st ->
            val current = st.vehicleLiveState.fetchedChallansByPlate[cleanPlate].orEmpty()
            val updated = current.map { c ->
                if (c.id == challanId || c.challanNumber == challanId) {
                    c.copy(status = "Paid / Settled", isPending = false)
                } else {
                    c
                }
            }
            val next = st.vehicleLiveState.copy(
                fetchedChallansByPlate = st.vehicleLiveState.fetchedChallansByPlate + (cleanPlate to updated)
            )
            snapshotToSave = next
            st.copy(vehicleLiveState = next)
        }
        snapshotToSave?.let(::persistVehicleLiveCache)
        showMessage("Marked challan as settled.")
    }

    fun syncLiveVehicleDataToGarage(plateRaw: String) {
        val cleanPlate = normalizeIndianPlate(plateRaw)
        if (cleanPlate.isBlank()) return
        val st = _uiState.value
        val rc = st.vehicleLiveState.fetchedRcByPlate[cleanPlate]
        val pucc = st.vehicleLiveState.fetchedPuccByPlate[cleanPlate]
        val challans = st.vehicleLiveState.fetchedChallansByPlate[cleanPlate].orEmpty()
        val decoded = VehicleReferenceCatalog.decodeIndianPlate(cleanPlate)
        val existing = st.garageVehicles.firstOrNull { it.registrationNumber.equals(cleanPlate, ignoreCase = true) }

        val hasVerifiedChallanCheck = st.vehicleLiveState.lastChallanCheckByPlate.containsKey(cleanPlate)
        val pendingCount = challans.count { it.isPending }
        val challanStatus = when {
            pendingCount > 0 -> ChallanStatus.PENDING
            challans.isNotEmpty() || hasVerifiedChallanCheck -> ChallanStatus.SETTLED
            existing != null -> existing.challanStatus
            else -> ChallanStatus.UNCHECKED
        }

        val merged = (existing ?: GarageVehicle(
            userId = currentUserId,
            registrationNumber = cleanPlate,
            vehicleType = parseVehicleType(rc?.vehicleClass),
            brandModel = rc?.makerModel.orEmpty().ifBlank { formatIndianPlate(cleanPlate) }
        )).copy(
            ownerName = rc?.ownerName?.takeIf { it.isNotBlank() } ?: existing?.ownerName,
            brandModel = rc?.makerModel?.takeIf { it.isNotBlank() } ?: existing?.brandModel.orEmpty().ifBlank { formatIndianPlate(cleanPlate) },
            fuelType = rc?.fuelType?.takeIf { it.isNotBlank() } ?: pucc?.fuelType?.takeIf { it.isNotBlank() } ?: existing?.fuelType,
            rtoCode = decoded.rtoCode.takeIf { it.isNotBlank() } ?: existing?.rtoCode,
            rtoOfficeName = rc?.rtoOffice?.takeIf { it.isNotBlank() } ?: decoded.rtoOfficeName.takeIf { it.isNotBlank() } ?: existing?.rtoOfficeName,
            registrationDate = parseFlexibleIndianDateToIso(rc?.registrationDate) ?: existing?.registrationDate,
            fitnessValidUpto = parseFlexibleIndianDateToIso(rc?.fitnessValidUpto) ?: existing?.fitnessValidUpto,
            insuranceProvider = rc?.insuranceCompany?.takeIf { it.isNotBlank() } ?: existing?.insuranceProvider,
            insurancePolicyNumber = rc?.insurancePolicyNo?.takeIf { it.isNotBlank() } ?: existing?.insurancePolicyNumber,
            insuranceExpiryDate = parseFlexibleIndianDateToIso(rc?.insuranceValidUpto) ?: existing?.insuranceExpiryDate,
            puccValidUpto = parseFlexibleIndianDateToIso(pucc?.validUpto)
                ?: parseFlexibleIndianDateToIso(rc?.puccValidUpto)
                ?: existing?.puccValidUpto,
            puccCertificateNo = pucc?.certificateNumber?.takeIf { it.isNotBlank() }
                ?: rc?.puccNumber?.takeIf { it.isNotBlank() }
                ?: existing?.puccCertificateNo,
            challanStatus = challanStatus,
            pendingChallanCount = pendingCount,
            lastChallanCheckedDate = if (hasVerifiedChallanCheck || challans.isNotEmpty()) {
                LocalDate.now().toString()
            } else {
                existing?.lastChallanCheckedDate
            },
            updatedAtMillis = System.currentTimeMillis()
        )
        saveGarageVehicle(merged)
    }

    fun updateVehicleAiPromptDraft(value: String) {
        _uiState.update { it.copy(vehicleAiPromptDraft = value) }
    }

    fun openVehicleAiWithPrompt(prompt: String?) {
        _uiState.update {
            it.copy(
                activeWorkspaceMode = AppWorkspaceMode.VEHICLE_INFO,
                activeVehicleTab = VehicleTab.AI
            )
        }
        if (!prompt.isNullOrBlank()) {
            sendVehicleAiPrompt(prompt)
        }
    }

    fun startNewVehicleChat() {
        persistCurrentVehicleChatSession()
        _uiState.update {
            it.copy(
                activeVehicleChatSessionId = "${CasesRepository.VEHICLE_CHAT_ID_PREFIX}${UUID.randomUUID()}",
                vehicleChatMessages = listOf(
                    AiChatMessage(
                        id = "evehicle_welcome",
                        isUser = false,
                        text = "Welcome to **eVehicle AI** — your dedicated Indian RTO, Parivahan, Traffic e-Challan, Vahan RC, PUCC, Motor Insurance & My Garage assistant. Enter any vehicle number (e.g. `HR30AB1234` or `24BH1234AA`) to check live challans, RC, PUCC, or manage your garage."
                    )
                )
            )
        }
        showMessage("Started a new eVehicle AI chat. Previous chat saved in history.")
    }

    fun openVehicleChatSession(sessionId: String) {
        val target = _uiState.value.vehicleChatSessions.firstOrNull { it.id == sessionId } ?: return
        if (target.id != _uiState.value.activeVehicleChatSessionId) {
            persistCurrentVehicleChatSession()
        }
        _uiState.update {
            it.copy(
                activeVehicleChatSessionId = CasesRepository.toCloudVehicleChatSessionId(target.id),
                vehicleChatMessages = target.messages.ifEmpty { it.vehicleChatMessages }
            )
        }
    }

    fun deleteVehicleChatSession(sessionId: String) {
        val cloudId = CasesRepository.toCloudVehicleChatSessionId(sessionId)
        deletedChatSessionIds.add(sessionId)
        deletedChatSessionIds.add(cloudId)
        val st = _uiState.value
        val remaining = st.vehicleChatSessions.filterNot { it.id == sessionId || it.id == cloudId }
        val deletingActive = st.activeVehicleChatSessionId == sessionId || st.activeVehicleChatSessionId == cloudId
        _uiState.update {
            it.copy(
                vehicleChatSessions = remaining,
                activeVehicleChatSessionId = if (deletingActive) {
                    "${CasesRepository.VEHICLE_CHAT_ID_PREFIX}${UUID.randomUUID()}"
                } else {
                    it.activeVehicleChatSessionId
                },
                vehicleChatMessages = if (deletingActive) {
                    listOf(
                        AiChatMessage(
                            id = "evehicle_welcome",
                            isUser = false,
                            text = "Welcome to **eVehicle AI** — your dedicated Indian RTO, Parivahan, Traffic e-Challan, Vahan RC, PUCC, Motor Insurance & My Garage assistant. Enter any vehicle number (e.g. `HR30AB1234` or `24BH1234AA`) to check live challans, RC, PUCC, or manage your garage."
                        )
                    )
                } else {
                    it.vehicleChatMessages
                }
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveVehicleChatSessions(currentUserId, remaining)
            repository.deleteChatSessionInCloud(currentUserId, cloudId)
            if (sessionId != cloudId) {
                repository.deleteChatSessionInCloud(currentUserId, sessionId)
            }
        }
        showMessage("Removed eVehicle AI chat from history.")
    }

    private fun persistCurrentVehicleChatSession(syncToCloud: Boolean = true) {
        val st = _uiState.value
        if (!st.appConfig.autoSaveChatHistory) return
        val nonStreamingMessages = st.vehicleChatMessages.filterNot { it.isStreaming }
        val userMsgs = nonStreamingMessages.filter { it.isUser }
        if (userMsgs.isEmpty()) return
        val firstPrompt = userMsgs.first().text
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(64)
            .ifBlank { "eVehicle AI Chat" }
        val preview = nonStreamingMessages.lastOrNull()?.text
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.take(140)
            .orEmpty()
        val now = System.currentTimeMillis()
        val cloudSessionId = CasesRepository.toCloudVehicleChatSessionId(st.activeVehicleChatSessionId)
        val existing = st.vehicleChatSessions.firstOrNull {
            it.id == cloudSessionId || it.id == st.activeVehicleChatSessionId
        }
        val session = AiChatSession(
            id = cloudSessionId,
            userId = currentUserId,
            title = existing?.title?.takeIf { it.isNotBlank() && it != "eVehicle AI Chat" } ?: firstPrompt,
            preview = preview,
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now,
            messages = nonStreamingMessages
        )
        deletedChatSessionIds.remove(session.id)
        val updated = (listOf(session) + st.vehicleChatSessions.filterNot {
            it.id == session.id || it.id == st.activeVehicleChatSessionId
        }).sortedByDescending { it.updatedAtMillis }
        _uiState.update {
            it.copy(
                activeVehicleChatSessionId = cloudSessionId,
                vehicleChatSessions = updated
            )
        }
        if (!syncToCloud) {
            localUserDataStore?.saveVehicleChatSessions(currentUserId, updated)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveVehicleChatSessions(currentUserId, updated)
            repository.upsertChatSessionInCloud(currentUserId, session).onFailure { err ->
                Log.w(TAG, "Cloud sync for eVehicle chat ${session.id} failed: ${err.message}")
            }
        }
    }

    fun selectVehicleThinkingMode(mode: VehicleAiThinkingMode) {
        _uiState.update { it.copy(vehicleThinkingMode = mode) }
        showMessage("eVehicle AI mode: ${mode.label}")
    }

    fun activeVehicleAiEngineLabel(): String =
        vehicleAiController.activeEngineLabel(_uiState.value.vehicleThinkingMode)

    fun attachVehicleFiles(uris: List<Uri>) {
        val ctx = appContext ?: return
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingVehicleAttachments = true) }
            val loaded: List<LoadedAiAttachment> = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    AiAttachmentExtractor.loadFromUri(ctx, uri).getOrNull()
                }
            }
            _uiState.update { st ->
                val existingIds = st.vehiclePendingAttachments.map { it.meta.id }.toSet()
                val merged = st.vehiclePendingAttachments + loaded.filterNot { it.meta.id in existingIds }
                st.copy(
                    vehiclePendingAttachments = merged.take(6),
                    isLoadingVehicleAttachments = false
                )
            }
            if (loaded.isEmpty()) {
                showMessage("Could not read selected file(s).")
            } else {
                showMessage("Attached ${loaded.size} file(s) to eVehicle AI.")
            }
        }
    }

    fun removeVehicleAttachment(attachmentId: String) {
        _uiState.update { st ->
            st.copy(vehiclePendingAttachments = st.vehiclePendingAttachments.filterNot { it.meta.id == attachmentId })
        }
    }

    fun updateVehicleChatMessageText(messageId: String, updatedText: String) {
        _uiState.update { st ->
            st.copy(
                vehicleChatMessages = st.vehicleChatMessages.map {
                    if (it.id == messageId) it.copy(text = updatedText) else it
                }
            )
        }
        persistCurrentVehicleChatSession()
    }

    fun openInteractiveVehiclePortal(
        service: NativeVehicleServiceTab,
        plateRaw: String = ""
    ) {
        val live = _uiState.value.vehicleLiveState
        val cleanPlate = normalizeIndianPlate(plateRaw.ifBlank { live.registrationNumber })
        val last5 = live.savedChassisLast5ByPlate[cleanPlate] ?: live.last5ChassisOrEngine
        val req = officialPortalRequestFor(
            service = service,
            plateNumber = cleanPlate,
            last5Chassis = last5,
            dlNumber = live.dlNumberInput,
            dlDob = live.dlDobInput
        )
        _uiState.update {
            it.copy(
                interactiveVehiclePortal = req,
                interactivePortalStatus = null,
                interactivePortalError = null
            )
        }
    }

    fun closeInteractiveVehiclePortal() {
        _uiState.update {
            it.copy(
                interactiveVehiclePortal = null,
                interactivePortalStatus = null,
                interactivePortalError = null
            )
        }
    }

    fun importInteractivePortalExtraction(
        service: NativeVehicleServiceTab,
        payloadJson: String,
        plateRaw: String,
        dlNumber: String,
        dlDob: String
    ) {
        val cleanPlate = normalizeIndianPlate(plateRaw.ifBlank { _uiState.value.vehicleLiveState.registrationNumber })
        val parsed = EVehicleResponseParser.parseInteractivePortalPayload(
            service = service,
            payloadJson = payloadJson,
            fallbackPlate = cleanPlate,
            dlNumber = dlNumber,
            dob = dlDob
        )
        if (!parsed.ok) {
            _uiState.update {
                it.copy(
                    interactivePortalStatus = null,
                    interactivePortalError = parsed.errorMessage
                        ?: "No live portal data detected yet. Complete CAPTCHA / OTP on the official page first, then tap Extract & Sync."
                )
            }
            return
        }

        val resolvedPlate = normalizeIndianPlate(
            parsed.rcRecord?.registrationNumber?.ifBlank { null }
                ?: parsed.puccRecord?.registrationNumber?.ifBlank { null }
                ?: parsed.challans.firstOrNull()?.vehicleNumber?.ifBlank { null }
                ?: cleanPlate
        )

        var snapshotToSave: VehicleLiveFetchState? = null
        _uiState.update { st ->
            var next = st.vehicleLiveState
            if (resolvedPlate.isNotBlank()) {
                if (parsed.challans.isNotEmpty() || service == NativeVehicleServiceTab.ECHALLAN || service == NativeVehicleServiceTab.VIRTUAL_COURT) {
                    val existing = next.fetchedChallansByPlate[resolvedPlate].orEmpty()
                    val validNew = parsed.challans.filter(::isValidLiveChallanRecord)
                    val portalTag = if (service == NativeVehicleServiceTab.VIRTUAL_COURT) "virtual" else "parivahan"
                    val isExplicitZero = parsed.summary.contains("No pending", ignoreCase = true) ||
                        parsed.summary.contains("zero pending", ignoreCase = true)
                    val merged = when {
                        validNew.isNotEmpty() -> EVehicleResponseParser.mergePortalChallans(existing, validNew, portalTag)
                        isExplicitZero -> EVehicleResponseParser.mergePortalChallans(existing, emptyList(), portalTag)
                        else -> existing
                    }
                    val checkLabel = "RTO Verified at ${currentClockLabel()} • Official Portal Sync • ${merged.size} challan(s)"
                    next = next.copy(
                        fetchedChallansByPlate = next.fetchedChallansByPlate + (resolvedPlate to merged),
                        lastChallanCheckByPlate = next.lastChallanCheckByPlate + (resolvedPlate to checkLabel)
                    )
                }
                parsed.rcRecord?.let { rc ->
                    next = next.copy(fetchedRcByPlate = next.fetchedRcByPlate + (resolvedPlate to rc))
                }
                parsed.puccRecord?.let { pucc ->
                    next = next.copy(fetchedPuccByPlate = next.fetchedPuccByPlate + (resolvedPlate to pucc))
                }
            }
            parsed.dlRecord?.let { dl ->
                val updatedDls = listOf(dl) + next.savedDlRecords.filterNot {
                    it.dlNumber.equals(dl.dlNumber, ignoreCase = true)
                }
                next = next.copy(savedDlRecords = updatedDls)
            }
            next = next.copy(
                registrationNumber = resolvedPlate.ifBlank { next.registrationNumber },
                statusMessage = parsed.summary,
                errorMessage = null
            )
            snapshotToSave = next
            st.copy(
                vehicleLiveState = next,
                interactiveVehiclePortal = null,
                interactivePortalStatus = parsed.summary,
                interactivePortalError = null
            )
        }
        snapshotToSave?.let(::persistVehicleLiveCache)
        if (resolvedPlate.isNotBlank()) {
            syncInlineVehicleChatCardAfterLookup(resolvedPlate, parsed.summary, service)
            val isInGarage = _uiState.value.garageVehicles.any {
                it.registrationNumber.equals(resolvedPlate, ignoreCase = true)
            }
            if (_uiState.value.appConfig.autoSyncLiveVehicleToGarage && (isInGarage || parsed.rcRecord != null)) {
                syncLiveVehicleDataToGarage(resolvedPlate)
            }
        }
        showMessage(parsed.summary)
    }

    private fun buildAiVehicleCardForPlate(
        plateRaw: String,
        highlightedPortal: VehiclePortalKind? = null,
        pendingService: NativeVehicleServiceTab? = null
    ): AiVehicleCardData {
        val reg = normalizeIndianPlate(plateRaw)
        val decoded = VehicleReferenceCatalog.decodeIndianPlate(reg)
        val st = _uiState.value
        val garage = st.garageVehicles.firstOrNull { it.registrationNumber.equals(reg, ignoreCase = true) }
        val challans = st.vehicleLiveState.fetchedChallansByPlate[reg].orEmpty()
        val verifiedNote = st.vehicleLiveState.lastChallanCheckByPlate[reg]
        val pending = challans.filter { it.isPending }
        val rc = st.vehicleLiveState.fetchedRcByPlate[reg]
        val pucc = st.vehicleLiveState.fetchedPuccByPlate[reg]
        val challanSummary = when {
            pending.isNotEmpty() -> "${pending.size} pending challan(s) • ₹${pending.sumOf { it.fineAmountInr }}"
            challans.isNotEmpty() -> "${challans.size} settled challan(s) • ₹0 pending"
            !verifiedNote.isNullOrBlank() -> "Verified: 0 pending challans ($verifiedNote)"
            else -> "Enter live CAPTCHA below — single Vehicle No. only, no last 5 chassis digits needed."
        }
        return AiVehicleCardData(
            registrationNumber = reg,
            formattedPlate = decoded.formattedPlate.ifBlank { formatIndianPlate(reg) },
            stateName = decoded.stateName,
            rtoCode = decoded.rtoCode,
            rtoOfficeName = rc?.rtoOffice?.ifBlank { null } ?: decoded.rtoOfficeName,
            brandModel = rc?.makerModel?.ifBlank { null } ?: garage?.brandModel,
            vehicleType = garage?.vehicleType,
            inGarage = garage != null,
            insuranceSummary = rc?.insuranceValidUpto?.ifBlank { null } ?: garage?.insuranceExpiryDate,
            puccSummary = pucc?.validUpto?.ifBlank { null } ?: garage?.puccValidUpto,
            challanSummary = challanSummary,
            lastChallanVerifiedNote = verifiedNote,
            highlightedPortal = highlightedPortal,
            liveChallans = challans,
            pendingChallanCount = pending.size,
            totalPendingFineInr = pending.sumOf { it.fineAmountInr },
            liveRc = rc,
            livePucc = pucc,
            pendingLiveService = pendingService
        )
    }

    private fun prepareInlineVehicleLookupForChat(
        messageId: String,
        portalKind: VehiclePortalKind,
        plateRaw: String
    ) {
        val reg = normalizeIndianPlate(plateRaw)
        val service = portalKind.toNativeServiceTab()
        val detectedState = EVehicleResponseParser.mapStateCodeToVirtualCourtState(
            plateOrCode = reg,
            fallback = _uiState.value.vehicleLiveState.virtualCourtState
        )
        _uiState.update { st ->
            val savedChassis = st.vehicleLiveState.savedChassisLast5ByPlate[reg].orEmpty()
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    activeService = service,
                    challanEngine = if (service == NativeVehicleServiceTab.ECHALLAN) {
                        ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY
                    } else {
                        st.vehicleLiveState.challanEngine
                    },
                    challanSearchMode = "VEHICLE",
                    registrationNumber = reg.ifBlank { st.vehicleLiveState.registrationNumber },
                    virtualCourtState = detectedState,
                    selectedVirtualCourtDepartment = if (detectedState != st.vehicleLiveState.virtualCourtState) "" else st.vehicleLiveState.selectedVirtualCourtDepartment,
                    last5ChassisOrEngine = savedChassis.ifBlank { st.vehicleLiveState.last5ChassisOrEngine },
                    captchaInput = "",
                    errorMessage = null,
                    statusMessage = null,
                    requiresChassisOrEngine = service == NativeVehicleServiceTab.PUCC,
                    aiPendingLookupMessageId = messageId
                )
            )
        }
        if (service != NativeVehicleServiceTab.FASTAG) {
            refreshLiveVehicleCaptcha(forceReload = true)
        }
    }

    fun switchInlineVehicleAiLookupMode(
        messageId: String,
        plateRaw: String,
        service: NativeVehicleServiceTab,
        challanEngine: ChallanPortalEngine = ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY
    ) {
        val reg = normalizeIndianPlate(plateRaw)
        val detectedState = EVehicleResponseParser.mapStateCodeToVirtualCourtState(
            plateOrCode = reg,
            fallback = _uiState.value.vehicleLiveState.virtualCourtState
        )
        _uiState.update { st ->
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    activeService = service,
                    challanEngine = challanEngine,
                    challanSearchMode = "VEHICLE",
                    registrationNumber = reg.ifBlank { st.vehicleLiveState.registrationNumber },
                    virtualCourtState = detectedState,
                    captchaBitmap = null,
                    captchaInput = "",
                    errorMessage = null,
                    statusMessage = null,
                    requiresChassisOrEngine = service == NativeVehicleServiceTab.PUCC,
                    aiPendingLookupMessageId = messageId
                )
            )
        }
        if (service != NativeVehicleServiceTab.FASTAG) {
            refreshLiveVehicleCaptcha(forceReload = true)
        }
    }

    private fun syncInlineVehicleChatCardAfterLookup(
        plateRaw: String,
        lookupSummary: String = "",
        fetchedService: NativeVehicleServiceTab? = null
    ) {
        val reg = normalizeIndianPlate(plateRaw)
        val pendingMsgId = _uiState.value.vehicleLiveState.aiPendingLookupMessageId ?: return
        if (reg.isBlank()) return
        val existingMsg = _uiState.value.vehicleChatMessages.firstOrNull { it.id == pendingMsgId } ?: return
        val updatedCard = buildAiVehicleCardForPlate(
            plateRaw = reg,
            highlightedPortal = existingMsg.vehicleCard?.highlightedPortal,
            pendingService = fetchedService ?: existingMsg.vehicleCard?.pendingLiveService
        )
        val liveBlock = buildLiveRtoVerifiedChatSummary(
            plate = reg,
            card = updatedCard,
            summaryLine = lookupSummary,
            service = fetchedService
        )
        val marker = "\n\n---\n**Live RTO Verified Result"
        val baseText = existingMsg.text.substringBefore(marker).trimEnd()
        val updatedText = if (liveBlock.isNotBlank()) "$baseText$liveBlock" else existingMsg.text

        _uiState.update { st ->
            st.copy(
                vehicleChatMessages = st.vehicleChatMessages.map { msg ->
                    if (msg.id == pendingMsgId) {
                        msg.copy(
                            text = updatedText,
                            vehicleCard = updatedCard
                        )
                    } else {
                        msg
                    }
                }
            )
        }
        persistCurrentVehicleChatSession()
    }

    private fun buildLiveRtoVerifiedChatSummary(
        plate: String,
        card: AiVehicleCardData,
        summaryLine: String,
        service: NativeVehicleServiceTab?
    ): String {
        val sb = StringBuilder()
        sb.append("\n\n---\n**Live RTO Verified Result (${card.formattedPlate.ifBlank { plate }})**\n")
        if (summaryLine.isNotBlank()) {
            sb.append("- **Status:** $summaryLine\n")
        }
        when (service) {
            NativeVehicleServiceTab.ECHALLAN, NativeVehicleServiceTab.VIRTUAL_COURT, null -> {
                if (card.liveChallans.isNotEmpty()) {
                    val pending = card.liveChallans.filter { it.isPending }
                    sb.append("- **Total Challans:** ${card.liveChallans.size} (${pending.size} pending, Total Pending Fine: **₹${pending.sumOf { it.fineAmountInr }}**)\n")
                    card.liveChallans.forEachIndexed { idx, ch ->
                        val fineTxt = if (ch.fineAmountInr > 0) "₹${ch.fineAmountInr}" else "Check portal"
                        val meta = listOfNotNull(
                            ch.challanDate.takeIf { it.isNotBlank() },
                            ch.place.takeIf { it.isNotBlank() },
                            ch.courtName.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        sb.append("${idx + 1}. **${ch.challanNumber}** — ${ch.offence} (**$fineTxt**, *${ch.status}*)")
                        if (meta.isNotBlank()) sb.append(" · $meta")
                        sb.append("\n")
                    }
                } else {
                    sb.append("- **Pending Challans:** 0 verified on official RTO/Virtual Court portal.\n")
                }
            }
            NativeVehicleServiceTab.VAHAN_RC -> {
                card.liveRc?.let { rc ->
                    if (rc.ownerName.isNotBlank()) sb.append("- **Owner:** ${rc.ownerName}\n")
                    if (rc.makerModel.isNotBlank()) sb.append("- **Model:** ${rc.makerModel}\n")
                    if (rc.fuelType.isNotBlank()) sb.append("- **Fuel / Norms:** ${rc.fuelType} ${rc.emissionNorms}\n")
                    if (rc.insuranceValidUpto.isNotBlank()) sb.append("- **Insurance Valid Upto:** ${rc.insuranceValidUpto} (${rc.insuranceCompany})\n")
                    if (rc.fitnessValidUpto.isNotBlank()) sb.append("- **Fitness / RC Valid Upto:** ${rc.fitnessValidUpto}\n")
                    if (rc.puccValidUpto.isNotBlank()) sb.append("- **PUCC Valid Upto:** ${rc.puccValidUpto}\n")
                    if (rc.rtoOffice.isNotBlank()) sb.append("- **RTO Office:** ${rc.rtoOffice}\n")
                }
            }
            NativeVehicleServiceTab.PUCC -> {
                card.livePucc?.let { p ->
                    if (p.certificateNumber.isNotBlank()) sb.append("- **PUCC No.:** ${p.certificateNumber}\n")
                    if (p.validUpto.isNotBlank()) sb.append("- **Valid Upto:** ${p.validUpto} (${p.status})\n")
                    if (p.testDate.isNotBlank()) sb.append("- **Test Date:** ${p.testDate}\n")
                    if (p.centreName.isNotBlank()) sb.append("- **Testing Centre:** ${p.centreName}\n")
                }
            }
            else -> Unit
        }
        return sb.toString().trimEnd()
    }

    private fun buildVehicleLiveContextSummary(): String {
        val st = _uiState.value
        val sb = StringBuilder()
        sb.appendLine("Current Date: ${LocalDate.now()}")
        sb.appendLine("Selected City: ${st.selectedVehicleCity}")
        sb.appendLine("Active Thinking Mode: ${st.vehicleThinkingMode.label}")
        sb.appendLine("Active Persona: ${st.appConfig.aiPersonaStyle.label}")
        sb.appendLine("[MY GARAGE VEHICLES (${st.garageVehicles.size})]")
        if (st.garageVehicles.isEmpty()) {
            sb.appendLine("- No vehicles saved yet.")
        } else {
            st.garageVehicles.forEach { v ->
                sb.appendLine("- ${v.registrationNumber} (${v.brandModel}, ${v.vehicleType.label}) | Owner: ${v.ownerName ?: "unknown"} | Insurance: ${v.insuranceExpiryDate ?: "not set"} (${v.insuranceProvider ?: "insurer not set"}) | PUCC: ${v.puccValidUpto ?: "not set"} | Challans: ${v.challanStatus.label} (${v.pendingChallanCount} pending)")
            }
        }
        val live = st.vehicleLiveState
        if (live.fetchedChallansByPlate.isNotEmpty()) {
            sb.appendLine("[LIVE FETCHED TRAFFIC CHALLANS]")
            live.fetchedChallansByPlate.forEach { (plate, list) ->
                val pending = list.filter { it.isPending }
                sb.appendLine("- $plate: ${list.size} total, ${pending.size} pending (₹${pending.sumOf { it.fineAmountInr }})")
                pending.take(5).forEach { c ->
                    sb.appendLine("  * Challan ${c.challanNumber} | ${c.challanDate} | ${c.offence.ifBlank { c.section }} | ₹${c.fineAmountInr} | ${c.status}")
                }
            }
        }
        if (live.fetchedRcByPlate.isNotEmpty()) {
            sb.appendLine("[LIVE FETCHED VAHAN RC DETAILS]")
            live.fetchedRcByPlate.forEach { (plate, rc) ->
                sb.appendLine("- $plate: Owner=${rc.ownerName}, Model=${rc.makerModel}, Class=${rc.vehicleClass}, Fuel=${rc.fuelType}, Norms=${rc.emissionNorms}, RegDate=${rc.registrationDate}, Fitness=${rc.fitnessValidUpto}, Insurance=${rc.insuranceCompany} (${rc.insuranceValidUpto}), PUCC=${rc.puccValidUpto}")
            }
        }
        if (live.fetchedPuccByPlate.isNotEmpty()) {
            sb.appendLine("[LIVE FETCHED PUCC CERTIFICATES]")
            live.fetchedPuccByPlate.forEach { (plate, pucc) ->
                sb.appendLine("- $plate: Cert=${pucc.certificateNumber}, ValidUpto=${pucc.validUpto}, Status=${pucc.status}")
            }
        }
        if (st.aiMemories.isNotEmpty()) {
            sb.appendLine("[EVEHICLE GEMINI BRAIN MEMORY (${st.aiMemories.size})]")
            st.aiMemories.take(20).forEach { m ->
                sb.appendLine("- [${m.category.name}${if (m.isPinned) "/PINNED" else ""}] ${m.title}: ${m.content}")
            }
        }
        if (st.reminders.isNotEmpty()) {
            sb.appendLine("[REMINDERS (${st.reminders.size})]")
            st.reminders.take(12).forEach { r ->
                sb.appendLine("- ${r.title} | ${r.dateIso} ${r.timeText} | Completed=${r.isCompleted}")
            }
        }
        if (st.appScripts.isNotEmpty()) {
            sb.appendLine("[INSTALLED APP SCRIPTS (${st.appScripts.size})]")
            st.appScripts.take(12).forEach { sc ->
                sb.appendLine("- ${sc.name} (enabled=${sc.enabled}): ${sc.description}")
            }
        }
        return sb.toString()
    }

    fun sendVehicleAiPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        val stSnapshot = _uiState.value
        val pendingAttachments = stSnapshot.vehiclePendingAttachments
        if ((prompt.isBlank() && pendingAttachments.isEmpty()) || stSnapshot.isVehicleAiBusy) return

        val effectivePrompt = prompt.ifBlank {
            "Analyze the attached vehicle document(s) (RC / Insurance / PUCC / Challan) and summarize all key dates, vehicle numbers, and legal or RTO actions needed."
        }
        val thinkingMode = stSnapshot.vehicleThinkingMode
        val personaSuffix = stSnapshot.appConfig.aiPersonaStyle.systemDirective

        val userMsg = AiChatMessage(
            id = "v_user_${System.currentTimeMillis()}",
            isUser = true,
            text = effectivePrompt,
            attachments = pendingAttachments.map { it.meta }
        )
        val assistantMsgId = "v_ai_${System.currentTimeMillis() + 1}"
        val placeholder = AiChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        val recentHistory: List<Content> = stSnapshot.vehicleChatMessages
            .takeLast(10)
            .filter { it.text.isNotBlank() && !it.id.startsWith("evehicle_welcome") }
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") { text(msg.text.take(2000)) }
            }

        _uiState.update { st ->
            st.copy(
                vehicleAiPromptDraft = "",
                vehiclePendingAttachments = emptyList(),
                isVehicleAiBusy = true,
                vehicleChatMessages = st.vehicleChatMessages + userMsg + placeholder
            )
        }
        persistCurrentVehicleChatSession()

        viewModelScope.launch {
            try {
                val contextSummary = buildVehicleLiveContextSummary()

                // 1) Multimodal attachment analysis path (RC / Challan / Insurance / PUCC PDFs or photos)
                if (pendingAttachments.isNotEmpty()) {
                    val analysisText = vehicleAiController.analyzeVehicleAttachmentsAndRespond(
                        userPrompt = effectivePrompt,
                        attachments = pendingAttachments,
                        liveContextSummary = contextSummary,
                        thinkingMode = thinkingMode,
                        personaPromptSuffix = personaSuffix
                    ) { partial ->
                        _uiState.update { st ->
                            st.copy(
                                vehicleChatMessages = st.vehicleChatMessages.map {
                                    if (it.id == assistantMsgId) it.copy(text = partial, isStreaming = true) else it
                                }
                            )
                        }
                    }
                    _uiState.update { st ->
                        st.copy(
                            isVehicleAiBusy = false,
                            vehicleChatMessages = st.vehicleChatMessages.map {
                                if (it.id == assistantMsgId) {
                                    it.copy(
                                        text = analysisText,
                                        actions = listOf(
                                            ExecutedAction(
                                                toolName = "analyzeVehicleAttachments",
                                                label = "Analyzed ${pendingAttachments.size} Attachment(s)",
                                                detail = thinkingMode.label
                                            )
                                        ),
                                        isStreaming = false
                                    )
                                } else it
                            }
                        )
                    }
                    persistCurrentVehicleChatSession()
                    return@launch
                }

                // 2) Full 22-Tool Function-Calling & Unrestricted Thinking Path
                val plan = vehicleAiController.planVehicleActions(
                    userPrompt = effectivePrompt,
                    liveContextSummary = contextSummary,
                    recentHistory = recentHistory,
                    thinkingMode = thinkingMode,
                    personaPromptSuffix = personaSuffix
                )
                val executedActions = mutableListOf<ExecutedAction>()
                val reports = mutableListOf<String>()
                var attachedVehicleCard: AiVehicleCardData? = null

                for (call in plan.toolCalls) {
                    when (call.functionName) {
                        "lookupVehicleInfo" -> {
                            val reg = normalizeIndianPlate(
                                call.registrationNumber.orEmpty().ifBlank { call.vehicleNumber.orEmpty() }
                            )
                            val portalKind = when (call.vehiclePortalType?.uppercase()) {
                                "VAHAN_RC" -> VehiclePortalKind.VAHAN_RC
                                "PUCC" -> VehiclePortalKind.PUCC
                                "VIRTUAL_COURT" -> VehiclePortalKind.VIRTUAL_COURT
                                "SARATHI_DL" -> VehiclePortalKind.SARATHI_DL
                                "FASTAG" -> VehiclePortalKind.FASTAG_NHAI
                                else -> VehiclePortalKind.ECHALLAN
                            }
                            if (reg.isNotBlank()) {
                                val decoded = VehicleReferenceCatalog.decodeIndianPlate(reg)
                                val nativeSvc = portalKind.toNativeServiceTab()
                                // Tier-1: Instant RTO-backed lookup (no CAPTCHA needed when indexed!)
                                val instantDossier = if (portalKind != VehiclePortalKind.SARATHI_DL) {
                                    EVehicleRtoApiClient.fetchUnifiedVehicleDossier(reg)
                                } else null

                                if (instantDossier != null && instantDossier.isHit) {
                                    var snapshotToSave: VehicleLiveFetchState? = null
                                    _uiState.update { st ->
                                        val cur = st.vehicleLiveState
                                        val next = cur.copy(
                                            instantRtoStatusBanner = instantDossier.statusMessage,
                                            fetchedRcByPlate = if (instantDossier.rc != null) {
                                                cur.fetchedRcByPlate + (reg to instantDossier.rc)
                                            } else cur.fetchedRcByPlate,
                                            fetchedPuccByPlate = if (instantDossier.pucc != null) {
                                                cur.fetchedPuccByPlate + (reg to instantDossier.pucc)
                                            } else cur.fetchedPuccByPlate,
                                            fetchedChallansByPlate = if (instantDossier.challansVerified) {
                                                cur.fetchedChallansByPlate + (reg to instantDossier.challans)
                                            } else cur.fetchedChallansByPlate,
                                            lastChallanCheckByPlate = if (instantDossier.challansVerified) {
                                                val paidSuffix = if (instantDossier.paidChallanCountHint > 0) {
                                                    " • ${instantDossier.paidChallanCountHint} paid on RTO record"
                                                } else ""
                                                cur.lastChallanCheckByPlate + (reg to "Verified via Live RTO Sync (${LocalDate.now()})$paidSuffix")
                                            } else cur.lastChallanCheckByPlate
                                        )
                                        snapshotToSave = next
                                        st.copy(vehicleLiveState = next)
                                    }
                                    snapshotToSave?.let(::persistVehicleLiveCache)
                                    syncLiveVehicleDataToGarage(reg)
                                    attachedVehicleCard = buildAiVehicleCardForPlate(
                                        plateRaw = reg,
                                        highlightedPortal = portalKind,
                                        pendingService = null
                                    )
                                    executedActions.add(
                                        ExecutedAction(
                                            toolName = "lookupVehicleInfo",
                                            label = "Live RTO Verified",
                                            detail = "${decoded.formattedPlate} (${instantDossier.rc?.makerModel.orEmpty().ifBlank { decoded.rtoOfficeName }})"
                                        )
                                    )
                                    val rc = instantDossier.rc
                                    val pendingList = instantDossier.challans.filter { it.isPending }
                                    val pendingFine = pendingList.sumOf { it.fineAmountInr }
                                    val paidNote = if (instantDossier.paidChallanCountHint > 0) {
                                        " (+ ${instantDossier.paidChallanCountHint} paid challan(s) on RTO record)"
                                    } else ""
                                    val challanSummary = if (instantDossier.challansVerified) {
                                        if (instantDossier.challans.isEmpty()) {
                                            "0 pending challans found in live RTO registry$paidNote"
                                        } else {
                                            "${pendingList.size} pending challan(s) totaling ₹$pendingFine$paidNote: " +
                                                instantDossier.challans.take(12).joinToString(" | ") { c ->
                                                    val loc = c.place.ifBlank { c.stateOrRto }
                                                    "${c.challanNumber} | Date=${c.challanDate.ifBlank { "N/A" }} | Fine=₹${c.fineAmountInr} | Status=${c.status} | Offence=${c.offence.ifBlank { "Traffic violation" }}" +
                                                        if (loc.isNotBlank()) " | Place=$loc" else ""
                                                }
                                        }
                                    } else {
                                        "Challan registry check pending — user can verify live via Virtual Traffic Court CAPTCHA."
                                    }
                                    reports.add(
                                        buildString {
                                            append("LIVE RTO VERIFIED for ${decoded.formattedPlate} (${decoded.rtoCode} ${decoded.rtoOfficeName}): ")
                                            if (rc != null) {
                                                if (rc.ownerName.isNotBlank()) append("Owner=${rc.ownerName}; ")
                                                if (rc.makerModel.isNotBlank()) append("Model=${rc.makerModel}; ")
                                                if (rc.vehicleClass.isNotBlank()) append("Class=${rc.vehicleClass}; ")
                                                if (rc.fuelType.isNotBlank()) append("Fuel=${rc.fuelType}; ")
                                                if (rc.registrationDate.isNotBlank()) append("RegDate=${rc.registrationDate}; ")
                                                if (rc.fitnessValidUpto.isNotBlank()) append("Fitness=${rc.fitnessValidUpto}; ")
                                                if (rc.insuranceCompany.isNotBlank()) append("Insurer=${rc.insuranceCompany}; ")
                                                if (rc.insuranceValidUpto.isNotBlank()) append("InsValidUpto=${rc.insuranceValidUpto}; ")
                                                if (rc.puccValidUpto.isNotBlank()) append("PUCC=${rc.puccValidUpto}; ")
                                                if (rc.financer.isNotBlank()) append("Financer=${rc.financer}; ")
                                                if (rc.rcStatus.isNotBlank()) append("RCStatus=${rc.rcStatus}; ")
                                            }
                                            append("Challans=[$challanSummary].")
                                        }
                                    )
                                } else {
                                    // Tier-2: Direct official MoRTH / Virtual Traffic Court live CAPTCHA card right in chat!
                                    attachedVehicleCard = buildAiVehicleCardForPlate(
                                        plateRaw = reg,
                                        highlightedPortal = portalKind,
                                        pendingService = nativeSvc
                                    )
                                    prepareInlineVehicleLookupForChat(assistantMsgId, portalKind, reg)
                                    executedActions.add(
                                        ExecutedAction(
                                            toolName = "lookupVehicleInfo",
                                            label = "Live ${nativeSvc.label}",
                                            detail = "${decoded.formattedPlate} (${decoded.rtoOfficeName.ifBlank { decoded.stateName }})"
                                        )
                                    )
                                    reports.add(
                                        "Vehicle ${decoded.formattedPlate} (${decoded.rtoCode} ${decoded.rtoOfficeName}) requires direct official ${portalKind.title} verification — loaded live CAPTCHA card right in chat so user can enter CAPTCHA for 100% live RTO data."
                                    )
                                }
                            }
                        }

                        "manageGarageVehicle" -> {
                            val action = call.vehicleAction?.uppercase().orEmpty()
                            val reg = normalizeIndianPlate(
                                call.registrationNumber.orEmpty()
                                    .ifBlank { call.vehicleNumber.orEmpty() }
                                    .ifBlank { call.vehicleIdOrNumber.orEmpty() }
                            )
                            when (action) {
                                "ADD", "UPDATE" -> if (reg.isNotBlank()) {
                                    val existing = _uiState.value.garageVehicles.firstOrNull {
                                        it.registrationNumber.equals(reg, ignoreCase = true)
                                    }
                                    val modelName = call.brandModel.orEmpty()
                                        .ifBlank { call.makerModel.orEmpty() }
                                        .ifBlank { listOfNotNull(call.vehicleMake, call.vehicleModel).joinToString(" ").trim() }
                                    val updated = (existing ?: GarageVehicle(
                                        userId = currentUserId,
                                        registrationNumber = reg,
                                        vehicleType = parseVehicleType(call.vehicleType ?: call.vehicleClass),
                                        brandModel = modelName.ifBlank { formatIndianPlate(reg) }
                                    )).copy(
                                        brandModel = modelName.takeIf { it.isNotBlank() }
                                            ?: existing?.brandModel.orEmpty().ifBlank { formatIndianPlate(reg) },
                                        ownerName = call.ownerName?.takeIf { it.isNotBlank() } ?: existing?.ownerName,
                                        fuelType = call.fuelType?.takeIf { it.isNotBlank() } ?: existing?.fuelType,
                                        insuranceProvider = call.insuranceCompany?.takeIf { it.isNotBlank() } ?: existing?.insuranceProvider,
                                        insuranceExpiryDate = (call.insuranceExpiryDate ?: call.insuranceExpiry)?.takeIf { it.isNotBlank() }
                                            ?: existing?.insuranceExpiryDate,
                                        puccValidUpto = (call.puccValidUpto ?: call.pucExpiry)?.takeIf { it.isNotBlank() }
                                            ?: existing?.puccValidUpto,
                                        notes = call.notes?.takeIf { it.isNotBlank() } ?: existing?.notes
                                    )
                                    saveGarageVehicle(updated)
                                    attachedVehicleCard = buildAiVehicleCardForPlate(reg)
                                    executedActions.add(ExecutedAction("manageGarageVehicle", "Saved in My Garage", formatIndianPlate(reg)))
                                    reports.add("Saved ${formatIndianPlate(reg)} (${updated.brandModel}) in My Garage.")
                                }
                                "DELETE" -> if (reg.isNotBlank()) {
                                    val match = _uiState.value.garageVehicles.firstOrNull {
                                        it.registrationNumber.equals(reg, ignoreCase = true)
                                    }
                                    if (match != null) {
                                        deleteGarageVehicle(match.id)
                                        executedActions.add(ExecutedAction("manageGarageVehicle", "Deleted Vehicle", formatIndianPlate(reg)))
                                        reports.add("Deleted ${formatIndianPlate(reg)} from My Garage.")
                                    } else {
                                        reports.add("Vehicle $reg was not found in My Garage.")
                                    }
                                }
                                "CLEAR_CHALLANS" -> {
                                    val toClear = call.query.orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
                                    var snapshotToSave: VehicleLiveFetchState? = null
                                    _uiState.update { st ->
                                        val updatedMap = st.vehicleLiveState.fetchedChallansByPlate.mapValues { (p, list) ->
                                            if (reg.isNotBlank() && !p.equals(reg, ignoreCase = true)) list
                                            else if (toClear.isEmpty()) emptyList()
                                            else list.filterNot { it.challanNumber in toClear }
                                        }
                                        val next = st.vehicleLiveState.copy(fetchedChallansByPlate = updatedMap)
                                        snapshotToSave = next
                                        st.copy(vehicleLiveState = next)
                                    }
                                    snapshotToSave?.let(::persistVehicleLiveCache)
                                    executedActions.add(ExecutedAction("manageGarageVehicle", "Cleared Challans", reg.ifBlank { "All" }))
                                    reports.add("Cleared cached challans matching ${toClear.ifEmpty { setOf("all") }}.")
                                }
                                else -> {
                                    val count = _uiState.value.garageVehicles.size
                                    reports.add("Garage contains $count vehicle(s): " + _uiState.value.garageVehicles.joinToString { "${it.registrationNumber} (${it.brandModel})" })
                                }
                            }
                        }

                        "openVehicleSection" -> {
                            call.vehicleTab?.let { tabName ->
                                VehicleTab.entries.firstOrNull { it.name.equals(tabName, ignoreCase = true) }?.let(::selectVehicleTab)
                            }
                            call.vehicleTool?.let { toolName ->
                                ActiveVehicleToolModal.entries.firstOrNull { it.name.equals(toolName, ignoreCase = true) }?.let(::openVehicleToolModal)
                            }
                            executedActions.add(ExecutedAction("openVehicleSection", "Opened Section", call.vehicleTool ?: call.vehicleTab ?: "eVehicle"))
                            reports.add("Navigated inside eVehicle workspace (${call.vehicleTab ?: ""} ${call.vehicleTool ?: ""}).")
                        }

                        "addReminder" -> {
                            val title = call.title.orEmpty().ifBlank { "Vehicle Reminder" }
                            val dateIso = parseFlexibleIndianDateToIso(call.date) ?: LocalDate.now().plusDays(1).toString()
                            val time24 = normalizeReminderTime24h(call.time.orEmpty().ifBlank { "09:30" })
                            saveReminder(title, dateIso, time24, call.notes)
                            executedActions.add(ExecutedAction("addReminder", "Reminder Set", "$title • $dateIso"))
                            reports.add("Scheduled reminder '$title' for $dateIso at $time24.")
                        }

                        "listReminders" -> {
                            val filter = call.completedFilter?.uppercase().orEmpty()
                            val list = _uiState.value.reminders.filter {
                                when (filter) {
                                    "PENDING", "ACTIVE" -> !it.isCompleted
                                    "COMPLETED", "DONE" -> it.isCompleted
                                    else -> true
                                }
                            }
                            reports.add(
                                if (list.isEmpty()) "No matching reminders found."
                                else "Found ${list.size} reminder(s): " + list.joinToString("; ") { "${it.title} (${it.dateIso} ${it.timeText}, done=${it.isCompleted})" }
                            )
                        }

                        "toggleReminderComplete" -> {
                            val targetKey = call.reminderIdOrTitle.orEmpty().trim()
                            val match = _uiState.value.reminders.firstOrNull {
                                it.id == targetKey || it.title.contains(targetKey, ignoreCase = true)
                            }
                            if (match != null) {
                                toggleReminderCompleted(match.id, call.completed)
                                executedActions.add(ExecutedAction("toggleReminderComplete", "Updated Reminder", match.title))
                                reports.add("Updated reminder '${match.title}' completion status.")
                            } else {
                                reports.add("No reminder matched '$targetKey'.")
                            }
                        }

                        "updateReminder" -> {
                            val targetKey = call.reminderIdOrTitle.orEmpty().trim()
                            val match = _uiState.value.reminders.firstOrNull {
                                it.id == targetKey || it.title.contains(targetKey, ignoreCase = true)
                            }
                            if (match != null) {
                                saveReminder(
                                    title = call.title?.takeIf { it.isNotBlank() } ?: match.title,
                                    dateIso = parseFlexibleIndianDateToIso(call.date) ?: match.dateIso,
                                    timeText = call.time?.takeIf { it.isNotBlank() }?.let(::normalizeReminderTime24h) ?: match.timeText,
                                    notes = call.notes ?: match.notes,
                                    existingId = match.id
                                )
                                executedActions.add(ExecutedAction("updateReminder", "Edited Reminder", match.title))
                                reports.add("Updated reminder '${match.title}'.")
                            } else {
                                reports.add("Could not find reminder '$targetKey'.")
                            }
                        }

                        "deleteReminder" -> {
                            val targetKey = call.reminderIdOrTitle.orEmpty().trim()
                            val match = _uiState.value.reminders.firstOrNull {
                                it.id == targetKey || it.title.contains(targetKey, ignoreCase = true)
                            }
                            if (match != null) {
                                deleteReminder(match.id)
                                executedActions.add(ExecutedAction("deleteReminder", "Deleted Reminder", match.title))
                                reports.add("Deleted reminder '${match.title}'.")
                            } else {
                                reports.add("No reminder matched '$targetKey'.")
                            }
                        }

                        "listChatHistory" -> {
                            val q = call.query.orEmpty().trim().lowercase()
                            val matches = _uiState.value.vehicleChatSessions.filter {
                                q.isBlank() || it.title.lowercase().contains(q) || it.preview.lowercase().contains(q)
                            }
                            reports.add(
                                if (matches.isEmpty()) "No saved eVehicle AI chats match '$q'."
                                else "Found ${matches.size} saved eVehicle chat(s): " + matches.take(8).joinToString("; ") { "${it.title} (${it.id})" }
                            )
                        }

                        "readChatSession" -> {
                            val key = call.chatSessionIdOrTitle.orEmpty().trim()
                            val match = _uiState.value.vehicleChatSessions.firstOrNull {
                                it.id == key || it.title.contains(key, ignoreCase = true)
                            }
                            if (match != null) {
                                val transcript = match.messages.takeLast(6).joinToString("\n") {
                                    "${if (it.isUser) "User" else "AI"}: ${it.text.take(240)}"
                                }
                                reports.add("Chat '${match.title}' excerpt:\n$transcript")
                            } else {
                                reports.add("No saved chat session matched '$key'.")
                            }
                        }

                        "openChatSession" -> {
                            val key = call.chatSessionIdOrTitle.orEmpty().trim()
                            val match = _uiState.value.vehicleChatSessions.firstOrNull {
                                it.id == key || it.title.contains(key, ignoreCase = true)
                            }
                            if (match != null) {
                                openVehicleChatSession(match.id)
                                executedActions.add(ExecutedAction("openChatSession", "Opened Chat", match.title))
                                reports.add("Opened chat session '${match.title}'.")
                            } else {
                                reports.add("No saved chat session matched '$key'.")
                            }
                        }

                        "startNewChat" -> {
                            startNewVehicleChat()
                            executedActions.add(ExecutedAction("startNewChat", "New Chat", "Started fresh session"))
                            reports.add("Started a fresh eVehicle AI chat session.")
                        }

                        "rememberFact" -> {
                            val title = call.title.orEmpty().ifBlank { "eVehicle Fact" }
                            val contentText = call.memoryContent.orEmpty().ifBlank { call.notes.orEmpty() }
                            val category = AiMemoryCategory.entries.firstOrNull {
                                it.name.equals(call.memoryCategory, ignoreCase = true)
                            } ?: AiMemoryCategory.PREFERENCE
                            if (contentText.isNotBlank()) {
                                addOrUpdateAiMemory(
                                    title = title,
                                    content = contentText,
                                    category = category,
                                    isPinned = call.pinned == true,
                                    source = "EVEHICLE_AI"
                                )
                                executedActions.add(ExecutedAction("rememberFact", "Saved Memory", title))
                                reports.add("Saved '$title' to persistent eVehicle AI Memory Vault.")
                            }
                        }

                        "forgetMemory" -> {
                            val key = call.query.orEmpty().ifBlank { call.title.orEmpty() }.trim()
                            val match = _uiState.value.aiMemories.firstOrNull {
                                it.id == key || it.title.contains(key, ignoreCase = true) || it.content.contains(key, ignoreCase = true)
                            }
                            if (match != null) {
                                deleteAiMemory(match.id)
                                executedActions.add(ExecutedAction("forgetMemory", "Forgot Memory", match.title))
                                reports.add("Removed '${match.title}' from AI Memory Vault.")
                            } else {
                                reports.add("No saved memory matched '$key'.")
                            }
                        }

                        "listMemories" -> {
                            val mems = _uiState.value.aiMemories
                            reports.add(
                                if (mems.isEmpty()) "Memory vault is currently empty."
                                else "Saved memories (${mems.size}): " + mems.take(15).joinToString("; ") { "${it.title}: ${it.content}" }
                            )
                        }

                        "updateAiPersona" -> {
                            val target = AiPersonaStyle.entries.firstOrNull {
                                it.name.equals(call.personaStyle, ignoreCase = true) ||
                                    it.label.contains(call.personaStyle.orEmpty(), ignoreCase = true)
                            }
                            if (target != null) {
                                updateAiPersona(target)
                                executedActions.add(ExecutedAction("updateAiPersona", "Persona Updated", target.label))
                                reports.add("Switched eVehicle AI persona to ${target.label}.")
                            }
                        }

                        "toggleAppSetting" -> {
                            val label = toggleAppSettingByKey(call.settingKey.orEmpty(), call.enabled != false)
                            if (label != null) {
                                executedActions.add(ExecutedAction("toggleAppSetting", label, if (call.enabled != false) "ON" else "OFF"))
                                reports.add("Set $label to ${if (call.enabled != false) "ON" else "OFF"}.")
                            }
                        }

                        "createAppScript" -> {
                            val scriptName = call.title.orEmpty().ifBlank { "eVehicle Quick Script" }
                            val trigger = ScriptTriggerEvent.entries.firstOrNull {
                                it.name.equals(call.triggerEvent, ignoreCase = true)
                            } ?: ScriptTriggerEvent.MANUAL_QUICK_BUTTON
                            val actType = ScriptActionType.entries.firstOrNull {
                                it.name.equals(call.actionType, ignoreCase = true)
                            } ?: ScriptActionType.RUN_AI_PROMPT
                            val script = AppExtensionScript(
                                name = scriptName,
                                description = call.scriptDescription.orEmpty().ifBlank { "Created by eVehicle AI" },
                                trigger = trigger,
                                actions = listOf(
                                    ScriptActionStep(
                                        type = actType,
                                        param1 = call.actionParam1.orEmpty(),
                                        param2 = call.actionParam2.orEmpty()
                                    )
                                )
                            )
                            saveAppScript(script)
                            executedActions.add(ExecutedAction("createAppScript", "Created Script", scriptName))
                            reports.add("Created and saved app script '$scriptName'.")
                        }

                        "runAppScript" -> {
                            val key = call.query.orEmpty().ifBlank { call.title.orEmpty() }.trim()
                            val match = _uiState.value.appScripts.firstOrNull {
                                it.id == key || it.name.contains(key, ignoreCase = true)
                            }
                            if (match != null) {
                                runAppScriptById(match.id, appContext)
                                executedActions.add(ExecutedAction("runAppScript", "Ran Script", match.name))
                                reports.add("Executed app script '${match.name}'.")
                            } else {
                                reports.add("No app script matched '$key'.")
                            }
                        }

                        "toggleAppScript" -> {
                            val key = call.query.orEmpty().ifBlank { call.title.orEmpty() }.trim()
                            val match = _uiState.value.appScripts.firstOrNull {
                                it.id == key || it.name.contains(key, ignoreCase = true)
                            }
                            if (match != null) {
                                toggleAppScriptEnabled(match.id, call.enabled != false)
                                executedActions.add(ExecutedAction("toggleAppScript", match.name, if (call.enabled != false) "Enabled" else "Disabled"))
                                reports.add("Set script '${match.name}' enabled=${call.enabled != false}.")
                            }
                        }

                        "listAppScripts" -> {
                            val scripts = _uiState.value.appScripts
                            reports.add(
                                if (scripts.isEmpty()) "No app scripts installed yet."
                                else "Installed scripts (${scripts.size}): " + scripts.joinToString("; ") { "${it.name} (enabled=${it.enabled})" }
                            )
                        }

                        "saveAttachmentToGoogleDrive" -> {
                            reports.add("Attach your RC / Insurance / Challan PDF using the paperclip button, or open Document Studio on any AI draft to export DOCX/PDF.")
                        }
                    }
                }

                // Attach live vehicle card early so the user sees the CAPTCHA box immediately
                if (attachedVehicleCard != null) {
                    val cardToAttach = attachedVehicleCard
                    _uiState.update { st ->
                        st.copy(
                            vehicleChatMessages = st.vehicleChatMessages.map {
                                if (it.id == assistantMsgId) it.copy(vehicleCard = cardToAttach) else it
                            }
                        )
                    }
                }

                val finalText = if (reports.isNotEmpty()) {
                    vehicleAiController.streamVehicleExecutionSummary(
                        userPrompt = effectivePrompt,
                        executionReport = reports.joinToString("\n"),
                        thinkingMode = thinkingMode
                    ) { partial ->
                        _uiState.update { st ->
                            st.copy(
                                vehicleChatMessages = st.vehicleChatMessages.map {
                                    if (it.id == assistantMsgId) it.copy(text = partial, isStreaming = true) else it
                                }
                            )
                        }
                    }.ifBlank { plan.assistantMessage }
                } else {
                    // For Unrestricted / Deep Thinking / Research, always stream full reasoning response
                    val useDirectPlan = plan.assistantMessage.isNotBlank() &&
                        thinkingMode == VehicleAiThinkingMode.FAST_LITE
                    if (useDirectPlan) {
                        plan.assistantMessage
                    } else {
                        vehicleAiController.streamFullVehicleResponse(
                            userPrompt = effectivePrompt,
                            liveContextSummary = contextSummary,
                            recentHistory = recentHistory,
                            thinkingMode = thinkingMode,
                            personaPromptSuffix = personaSuffix
                        ) { partial ->
                            _uiState.update { st ->
                                st.copy(
                                    vehicleChatMessages = st.vehicleChatMessages.map {
                                        if (it.id == assistantMsgId) it.copy(text = partial, isStreaming = true) else it
                                    }
                                )
                            }
                        }.ifBlank { plan.assistantMessage }
                    }
                }

                _uiState.update { st ->
                    st.copy(
                        isVehicleAiBusy = false,
                        vehicleChatMessages = st.vehicleChatMessages.map {
                            if (it.id == assistantMsgId) {
                                it.copy(
                                    text = finalText,
                                    actions = executedActions,
                                    vehicleCard = attachedVehicleCard ?: it.vehicleCard,
                                    isStreaming = false
                                )
                            } else {
                                it
                            }
                        }
                    )
                }
                persistCurrentVehicleChatSession()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { st ->
                    st.copy(
                        isVehicleAiBusy = false,
                        vehicleChatMessages = st.vehicleChatMessages.map {
                            if (it.id == assistantMsgId) {
                                it.copy(
                                    text = "eVehicle AI couldn't complete that right now: ${e.localizedMessage ?: "Network or model error."}",
                                    isStreaming = false,
                                    isError = true
                                )
                            } else {
                                it
                            }
                        }
                    )
                }
            } finally {
                _uiState.update { it.copy(isVehicleAiBusy = false) }
                persistCurrentVehicleChatSession()
            }
        }
    }
}

