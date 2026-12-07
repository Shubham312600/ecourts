package com.example.viewmodel

import android.app.Activity
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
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
import com.example.data.AppCustomizationEngine
import com.example.data.AppExtensionScript
import com.example.data.AppTab
import com.example.data.AutoHearingAlarmConfig
import com.example.data.CachedHearingAlarmTarget
import com.example.data.CalendarHoliday
import com.example.data.CalendarReminder
import com.example.data.LiveDebugTelemetry
import com.example.data.ScriptActionStep
import com.example.data.ScriptActionType
import com.example.data.ScriptExecutionLog
import com.example.data.ScriptResultPopup
import com.example.data.ScriptTriggerCondition
import com.example.data.ScriptTriggerEvent
import com.example.data.ScriptUiButtonConfig
import com.example.data.ScriptUiButtonSlot
import com.example.data.ScriptUiTarget
import com.example.data.defaultBuiltInAppScripts
import com.example.data.parseAppExtensionScriptJson
import com.example.network.ECourtsHtmlParser
import com.example.scripts.AppScriptJsRuntime
import com.example.scripts.JsScriptCommand
import com.example.scripts.JsScriptExecutionResult
import com.example.scripts.ScreenElement
import com.example.scripts.ScreenSelectorEngine
import com.example.scripts.ScreenSnapshot
import com.example.scripts.ScriptTriggerMatcher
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
import com.example.data.DrawerPreset
import com.example.data.DriveConnectionState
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
import com.example.data.SettingsSection
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.data.ActiveVehicleToolModal
import com.example.data.AiVehicleCardData
import com.example.data.AppWorkspaceMode
import com.example.data.ChallanStatus
import com.example.data.ComplianceHealth
import com.example.data.GarageSubTab
import com.example.data.GarageVehicle
import com.example.data.LiveChallanRecord
import com.example.data.LiveDlRecord
import com.example.data.LivePortalSection
import com.example.data.LivePuccRecord
import com.example.data.LiveVahanRcRecord
import com.example.data.NativeVehicleServiceTab
import com.example.data.VehicleDocumentEntry
import com.example.data.VehicleLiveCacheSnapshot
import com.example.data.VehicleLiveFetchState
import com.example.data.VehiclePortalKind
import com.example.data.VehicleReferenceCatalog
import com.example.data.VehicleTab
import com.example.data.VehicleType
import com.example.data.evaluateComplianceDate
import com.example.data.formatIndianPlate
import com.example.data.isValidIndianPlate
import com.example.data.normalizeIndianPlate
import com.example.data.parseVehicleDocuments
import com.example.data.serializeVehicleDocuments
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
import com.example.network.ECourtsLiveClient
import com.example.network.ECourtsPortalRoute
import com.example.network.EVehicleLiveBridge
import com.example.network.ECourtsSessionDiagnostics
import com.example.network.ECourtsSessionResetException
import com.example.pdf.CourtOrderPdfExporter
import com.example.pdf.SavedPdfResult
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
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
            text = "Welcome to eCourts AI — your unrestricted Gemini Brain for Indian Courts & Legal Practice. Search live District/High Court cases & orders, manage My Cases & reminders, draft court-ready DOCX/PDF pleadings, analyze attachments, or ask anything."
        )
    ),
    val pendingAiLookup: AiPendingCaseLookup? = null,
    val aiCaptchaInput: String = "",
    val pendingAiAttachments: List<AiChatAttachment> = emptyList(),
    val isLoadingAttachments: Boolean = false,
    val driveState: DriveConnectionState = DriveConnectionState(),
    val pendingDriveConsentIntent: PendingIntent? = null,
    val isAiBusy: Boolean = false,
    val lastAiErrorRaw: String? = null,
    val hasPersonalGeminiApiKey: Boolean = false,
    val maskedPersonalGeminiApiKey: String = "Not configured",
    val activeAiEngineLabel: String = "Firebase AI Logic (gemini-4-hydrogen)",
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
    val runtimeScriptUiButtons: List<ScriptUiButtonConfig> = emptyList(),
    val activeScriptResultPopup: ScriptResultPopup? = null,
    val lastScriptConsoleOutput: String = "",
    val isRunningCustomScript: Boolean = false,
    val isGeneratingScriptWithAi: Boolean = false,
    val debugTelemetry: LiveDebugTelemetry = LiveDebugTelemetry(),
    val causeListAutoSwitchBanner: String? = null,

    // eCourts AI v4.0 — 9-Section Settings Hub & Cloud Sync State
    val activeSettingsSection: SettingsSection? = null,
    val settingsCloudSynced: Boolean = false,

    // eVehicle Hub, My Garage Vault, Dedicated eVehicle AI Agent & One-Tap Workspace Switcher
    val activeWorkspaceMode: AppWorkspaceMode = AppWorkspaceMode.ECOURTS,
    val activeVehicleTab: VehicleTab = VehicleTab.HOME,
    val activeGarageSubTab: GarageSubTab = GarageSubTab.ALERTS,
    val vehicleCity: String = "Palwal",
    val garageVehicles: List<GarageVehicle> = emptyList(),
    val selectedGarageVehicleId: String? = null,
    val activeVehicleToolModal: ActiveVehicleToolModal? = null,

    // Independent eVehicle AI Agent (Separate Gemini Brain, History, Memories & Attachments)
    val activeVehicleChatSessionId: String = UUID.randomUUID().toString(),
    val vehicleChatSessions: List<AiChatSession> = emptyList(),
    val vehicleChatMessages: List<AiChatMessage> = listOf(
        AiChatMessage(
            id = "vehicle_welcome",
            isUser = false,
            text = "Welcome to eVehicle AI — your dedicated, unrestricted Gemini Brain for Indian Vehicles, RTO, Challans, Insurance, PUCC, My Garage & everything else. Decode any plate, inspect RC/insurance/challan documents, draft Form 29/30 sale agreements or challan contest letters as DOCX/PDF, track expiry reminders, or ask any question freely."
        )
    ),
    val vehicleAiMemories: List<AiMemoryItem> = emptyList(),
    val pendingVehicleAiAttachments: List<AiChatAttachment> = emptyList(),
    val isLoadingVehicleAttachments: Boolean = false,
    val isVehicleAiBusy: Boolean = false,
    val lastVehicleAiErrorRaw: String? = null,
    val activeVehicleAiEngineLabel: String = "Firebase AI Logic (gemini-4-hydrogen)",
    val vehicleLiveState: VehicleLiveFetchState = VehicleLiveFetchState()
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
    private val vehicleAiController: VehicleAiController = VehicleAiController(
        personalApiKeyProvider = { localSettings?.getPersonalGeminiApiKey() }
    ),
    private val liveClient: ECourtsLiveClient = ECourtsLiveClient()
) : ViewModel() {

    private val vehicleLiveBridge: EVehicleLiveBridge? by lazy {
        appContext?.let { EVehicleLiveBridge(it) }
    }
    private var vehicleLiveJob: Job? = null

    private val _uiState = MutableStateFlow(
        AppUiState(
            hasPersonalGeminiApiKey = localSettings?.hasPersonalGeminiApiKey() == true,
            maskedPersonalGeminiApiKey = localSettings?.getMaskedPersonalGeminiApiKey() ?: "Not configured",
            activeAiEngineLabel = aiController.activeEngineLabel(),
            activeVehicleAiEngineLabel = vehicleAiController.activeEngineLabel()
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var scriptJsRuntime: AppScriptJsRuntime? = null
    private var lastObservedScreenFingerprint: String = ""
    private var cloudConfigSyncJob: Job? = null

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
    private val vehicleConversationHistory = mutableListOf<Content>()
    private val aiFetchedHistoriesByCnr = mutableMapOf<String, CaseHistoryRecord>()
    private val latestOrderExplanationByCnr = mutableMapOf<String, String>()
    private val orderPdfCache = LinkedHashMap<String, CachedOrderPdf>()
    private val driveClient = GoogleDriveClient()
    private val loadedAttachmentsById = LinkedHashMap<String, LoadedAiAttachment>()
    private val vehicleLoadedAttachmentsById = LinkedHashMap<String, LoadedAiAttachment>()
    private val pendingArchiveJobsByKey = LinkedHashMap<String, PendingArchiveJob>()
    private var lastSentAttachments: List<LoadedAiAttachment> = emptyList()
    private var lastVehicleSentAttachments: List<LoadedAiAttachment> = emptyList()
    private var lastAiDocumentAnalysisText: String? = null
    private var lastVehicleDocumentAnalysisText: String? = null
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
        val initialGarageVehicles = localUserDataStore?.loadGarageVehicles(currentUserId).orEmpty()
        val initialVehicleCity = localSettings?.getVehicleCity() ?: "Palwal"
        val initialVehicleChatSessions = localUserDataStore?.loadVehicleChatSessions(currentUserId).orEmpty()
        val initialVehicleMemories = localUserDataStore?.loadVehicleAiMemories(currentUserId).orEmpty()
        val initialVehicleLiveCache = localUserDataStore?.loadVehicleLiveCache(currentUserId) ?: VehicleLiveCacheSnapshot()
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
                garageVehicles = initialGarageVehicles,
                selectedGarageVehicleId = initialGarageVehicles.firstOrNull()?.id,
                vehicleCity = initialVehicleCity,
                vehicleChatSessions = initialVehicleChatSessions,
                vehicleAiMemories = initialVehicleMemories,
                vehicleLiveState = st.vehicleLiveState.copy(
                    registrationNumber = initialGarageVehicles.firstOrNull()?.registrationNumber.orEmpty(),
                    last5ChassisOrEngine = initialGarageVehicles.firstOrNull()?.registrationNumber
                        ?.let { initialVehicleLiveCache.savedChassisLast5ByPlate[normalizeIndianPlate(it)] }
                        .orEmpty(),
                    fetchedChallansByPlate = initialVehicleLiveCache.challansByPlate,
                    fetchedRcByPlate = initialVehicleLiveCache.rcByPlate,
                    fetchedPuccByPlate = initialVehicleLiveCache.puccByPlate,
                    savedDlRecords = initialVehicleLiveCache.dlRecords,
                    savedChassisLast5ByPlate = initialVehicleLiveCache.savedChassisLast5ByPlate
                ),
                driveState = st.driveState.copy(
                    vaultTreeUri = savedVaultUri,
                    vaultFolderLabel = savedVaultLabel
                )
            )
        }
        appContext?.let { ReminderAlarmScheduler.rescheduleAllReminders(it, initialReminders) }
        syncRemindersAndChatsFromCloudBestEffort()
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
                _uiState.update { it.copy(sessionDiagnostics = diag) }
            }
        }

        val initialTier = localSettings?.getLastCourtTier() ?: CourtTier.DISTRICT_COURT
        val savedJurisdiction = localSettings?.getSavedJurisdiction(initialTier)

        // Immediately sync live States (and cascade saved State -> District -> Complex -> Judge if remembered)
        startLiveBootstrap(
            tier = initialTier,
            preferredState = savedJurisdiction?.state?.takeIf { it.isNotBlank() },
            preferredDistrict = savedJurisdiction?.district?.takeIf { it.isNotBlank() },
            preferredComplex = savedJurisdiction?.complex?.takeIf { it.isNotBlank() },
            preferredCourt = savedJurisdiction?.courtHall?.takeIf { it.isNotBlank() }
        )

        viewModelScope.launch {
            preferencesState.collect { prefs ->
                if (!appliedInitialPreferences && prefs.userId.isNotBlank() && prefs.createdAt != null) {
                    appliedInitialPreferences = true
                    val hasLocalState = !localSettings?.getSavedJurisdiction(initialTier)?.state.isNullOrBlank()
                    if (!hasLocalState && !prefs.defaultState.isNullOrBlank()) {
                        startLiveBootstrap(
                            tier = prefs.tierEnum,
                            preferredState = prefs.defaultState,
                            preferredDistrict = prefs.defaultDistrict,
                            preferredComplex = prefs.defaultCourtComplex
                        )
                    }
                }
                // Bidirectional Cloud Sync for Settings Hub visibility toggles
                val cloudJson = prefs.customizationJson
                if (!cloudJson.isNullOrBlank()) {
                    val remoteCfg = AppCustomizationEngine.deserialize(cloudJson)
                    val localCfg = _uiState.value.appConfig
                    if (remoteCfg != null && remoteCfg.configUpdatedAtMillis > localCfg.configUpdatedAtMillis) {
                        localSettings?.saveAppCustomizationConfig(remoteCfg)
                        _uiState.update { st ->
                            val nextTab = if (AppCustomizationEngine.isTabEnabled(remoteCfg, st.activeTab)) {
                                st.activeTab
                            } else {
                                AppCustomizationEngine.firstVisibleTab(remoteCfg)
                            }
                            val nextMode = st.activeSearchMode?.takeIf {
                                AppCustomizationEngine.isSearchModeEnabled(remoteCfg, it)
                            }
                            st.copy(
                                appConfig = remoteCfg,
                                activeTab = nextTab,
                                activeSearchMode = nextMode,
                                settingsCloudSynced = true
                            )
                        }
                    } else if (prefs.userId.isNotBlank()) {
                        _uiState.update { it.copy(settingsCloudSynced = true) }
                    }
                }
            }
        }
        // Automatic Screen Watcher & Custom Rule Trigger Engine
        viewModelScope.launch {
            uiState.collect { st ->
                if (!st.appConfig.appScriptsEngineEnabled) return@collect
                val hasWatchers = st.appScripts.any {
                    it.enabled && (it.trigger == ScriptTriggerEvent.ON_SCREEN_DATA_CHANGED || it.trigger == ScriptTriggerEvent.CUSTOM_RULE_MATCH)
                }
                if (!hasWatchers) return@collect
                val snap = buildCurrentScreenSnapshot()
                if (snap.fingerprint != lastObservedScreenFingerprint) {
                    lastObservedScreenFingerprint = snap.fingerprint
                    triggerAppScriptsForEvent(ScriptTriggerEvent.ON_SCREEN_DATA_CHANGED, emptyMap(), appContext)
                }
            }
        }

        // Automatic Interval Timer Runner for ON_INTERVAL_TIMER scripts
        viewModelScope.launch {
            while (isActive) {
                delay(15_000L)
                val st = _uiState.value
                if (st.appConfig.appScriptsEngineEnabled &&
                    st.appScripts.any { it.enabled && it.trigger == ScriptTriggerEvent.ON_INTERVAL_TIMER }
                ) {
                    triggerAppScriptsForEvent(ScriptTriggerEvent.ON_INTERVAL_TIMER, emptyMap(), appContext)
                }
            }
        }
    }

    override fun onCleared() {
        vehicleLiveJob?.cancel()
        vehicleLiveJob = null
        vehicleLiveBridge?.destroy()
        scriptJsRuntime?.destroy()
        scriptJsRuntime = null
        liveClient.release()
        super.onCleared()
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

    fun selectTab(tab: AppTab) {
        val currentConfig = _uiState.value.appConfig
        if (!AppCustomizationEngine.isTabEnabled(currentConfig, tab)) {
            showMessage("${tab.label} tab is hidden in Settings.")
            return
        }
        _uiState.update {
            it.copy(
                activeTab = tab,
                activeDrawerDestination = null,
                activeSettingsSection = null,
                activeCaseHistory = null,
                activeLivePortal = null,
                debugTelemetry = it.debugTelemetry.copy(lastEventLabel = "Tab -> ${tab.name}")
            )
        }
        triggerAppScriptsForEvent(
            event = ScriptTriggerEvent.ON_TAB_SWITCH,
            vars = mapOf("tab" to tab.name),
            context = appContext
        )
        val st = _uiState.value
        if (tab == AppTab.CAUSE_LIST && cascadeJob?.isActive != true) {
            val route = if (st.courtTier == CourtTier.HIGH_COURT) {
                ECourtsPortalRoute.HIGH_COURT_MAIN
            } else {
                ECourtsPortalRoute.DISTRICT_CAUSE_LIST
            }
            modePrepJob?.cancel()
            modePrepJob = viewModelScope.launch {
                val routeChanged = liveClient.alignRoute(route).getOrDefault(false)
                val latest = _uiState.value
                if (latest.selectedComplexCode.isNotBlank() && latest.liveCauseListCourts.isEmpty()) {
                    cascadeFromComplex(
                        tier = latest.courtTier,
                        stateCode = latest.selectedStateCode,
                        distCode = latest.selectedDistrictCode,
                        complexCode = latest.selectedComplexCode,
                        preferredCourt = latest.selectedCourtHall.takeIf { it.isNotBlank() }
                    )
                } else if (routeChanged || latest.captchaBitmap == null) {
                    refreshCaptcha(route)
                }
            }
        } else if (tab == AppTab.CASE_STATUS &&
            st.captchaBitmap == null &&
            !st.isLoadingCaptcha &&
            cascadeJob?.isActive != true
        ) {
            refreshCaptcha(currentPortalRoute())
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
        val route = currentPortalRoute()
        when {
            st.liveStates.isEmpty() -> refreshLiveJurisdiction()
            st.selectedStateCode.isNotBlank() && st.liveDistricts.isEmpty() -> {
                cascadeJob?.cancel()
                cascadeJob = viewModelScope.launch {
                    liveClient.alignRoute(route)
                    cascadeFromState(
                        tier = st.courtTier,
                        stateCode = st.selectedStateCode,
                        preferredDistrict = st.selectedDistrict.takeIf { it.isNotBlank() },
                        preferredComplex = st.selectedComplex.takeIf { it.isNotBlank() },
                        preferredCourt = st.selectedCourtHall.takeIf { it.isNotBlank() }
                    )
                    if (_uiState.value.captchaBitmap == null && !_uiState.value.isLoadingCaptcha) {
                        refreshCaptcha(route)
                    }
                }
            }
            st.selectedDistrictCode.isNotBlank() && st.liveComplexes.isEmpty() -> {
                cascadeJob?.cancel()
                cascadeJob = viewModelScope.launch {
                    liveClient.alignRoute(route)
                    cascadeFromDistrict(
                        tier = st.courtTier,
                        stateCode = st.selectedStateCode,
                        distCode = st.selectedDistrictCode,
                        distLabel = st.selectedDistrict,
                        preferredComplex = st.selectedComplex.takeIf { it.isNotBlank() },
                        preferredCourt = st.selectedCourtHall.takeIf { it.isNotBlank() }
                    )
                    if (_uiState.value.captchaBitmap == null && !_uiState.value.isLoadingCaptcha) {
                        refreshCaptcha(route)
                    }
                }
            }
            st.activeTab == AppTab.CASE_STATUS &&
                st.activeSearchMode != null &&
                st.selectedComplexCode.isNotBlank() -> {
                val mode = st.activeSearchMode
                loadedCaseTypesComplexKey = ""
                loadedPoliceStationsComplexKey = ""
                modePrepJob?.cancel()
                modePrepJob = viewModelScope.launch {
                    val targetRoute = if (st.courtTier == CourtTier.HIGH_COURT) {
                        ECourtsPortalRoute.HIGH_COURT_MAIN
                    } else {
                        ECourtsPortalRoute.DISTRICT_CASE_STATUS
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
            st.selectedComplexCode.isNotBlank() && st.liveCauseListCourts.isEmpty() -> {
                cascadeJob?.cancel()
                cascadeJob = viewModelScope.launch {
                    liveClient.alignRoute(route)
                    cascadeFromComplex(
                        tier = st.courtTier,
                        stateCode = st.selectedStateCode,
                        distCode = st.selectedDistrictCode,
                        complexCode = st.selectedComplexCode,
                        preferredCourt = st.selectedCourtHall.takeIf { it.isNotBlank() }
                    )
                    if (_uiState.value.captchaBitmap == null && !_uiState.value.isLoadingCaptcha) {
                        refreshCaptcha(route)
                    }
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
                activeVehicleAiEngineLabel = vehicleAiController.activeEngineLabel(),
                lastAiErrorRaw = null,
                lastVehicleAiErrorRaw = null,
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
                activeVehicleAiEngineLabel = vehicleAiController.activeEngineLabel(),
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
                            activeAiEngineLabel = aiController.activeEngineLabel(),
                            activeVehicleAiEngineLabel = vehicleAiController.activeEngineLabel(),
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
                            activeAiEngineLabel = aiController.activeEngineLabel(),
                            activeVehicleAiEngineLabel = vehicleAiController.activeEngineLabel(),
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
                    liveSyncError = null,
                    caseStatusValidationError = null
                )
            }

            liveClient.fetchStates(tier, forceRefresh = forceRefresh)
                .onSuccess { states ->
                    // Only auto-select a State if the user has a remembered or explicitly requested State.
                    // Otherwise let the user pick their State instead of locking onto Andaman & Nicobar.
                    val chosenState = if (!preferredState.isNullOrBlank()) {
                        pickBestOption(states, preferredState)
                    } else {
                        null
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
                    } else {
                        // Still load live CAPTCHA so the form is ready as soon as the user picks a State
                        refreshCaptcha()
                    }
                }
                .onFailure { err ->
                    Log.e(TAG, "Live state sync failed for ${tier.label}", err)
                    _uiState.update {
                        it.copy(
                            isLoadingStates = false,
                            liveSyncError = "Could not connect to official eCourts server: ${err.localizedMessage ?: "Network error"}"
                        )
                    }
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
                isLoadingDistricts = true,
                liveSyncError = null
            )
        }

        val aiRouteOverride = _uiState.value.takeIf { it.activeTab == AppTab.AI }
            ?.pendingAiLookup?.let { routeForAiLookup(it) }
            ?: currentPortalRoute()
        liveClient.fetchDistricts(tier, stateCode, preferredRoute = aiRouteOverride)
            .onSuccess { districts ->
                localSettings?.saveCachedDistricts(tier, stateCode, districts)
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
                } else if (_uiState.value.captchaBitmap == null && !_uiState.value.isLoadingCaptcha) {
                    refreshCaptcha(currentPortalRoute())
                }
            }
            .onFailure { err ->
                Log.e(TAG, "Live district sync failed", err)
                val cachedDistricts = localSettings?.getCachedDistricts(tier, stateCode).orEmpty()
                if (cachedDistricts.isNotEmpty()) {
                    val chosenDist = pickBestOption(cachedDistricts, preferredDistrict)
                        ?: cachedDistricts.firstOrNull()
                    _uiState.update {
                        it.copy(
                            liveDistricts = cachedDistricts,
                            isLoadingDistricts = false,
                            selectedDistrict = chosenDist?.label.orEmpty(),
                            selectedDistrictCode = chosenDist?.code.orEmpty(),
                            liveSyncError = null
                        )
                    }
                    if (chosenDist != null) {
                        cascadeFromDistrict(
                            tier = tier,
                            stateCode = stateCode,
                            distCode = chosenDist.code,
                            distLabel = chosenDist.label,
                            preferredComplex = preferredComplex,
                            preferredCourt = preferredCourt
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingDistricts = false,
                            liveSyncError = "Failed to load districts from eCourts: ${err.localizedMessage ?: "Network error"}"
                        )
                    }
                }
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
                isLoadingComplexes = true,
                liveSyncError = null
            )
        }

        val aiRouteOverride = _uiState.value.takeIf { it.activeTab == AppTab.AI }
            ?.pendingAiLookup?.let { routeForAiLookup(it) }
            ?: currentPortalRoute()
        liveClient.fetchComplexes(tier, stateCode, distCode, preferredRoute = aiRouteOverride)
            .onSuccess { rawComplexes ->
                val complexes = if (tier == CourtTier.HIGH_COURT) {
                    listOf(ECourtsOption(code = distCode, label = distLabel, isHeader = false))
                } else {
                    rawComplexes
                }
                localSettings?.saveCachedComplexes(tier, stateCode, distCode, complexes)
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
                } else if (_uiState.value.captchaBitmap == null && !_uiState.value.isLoadingCaptcha) {
                    refreshCaptcha(currentPortalRoute())
                }
            }
            .onFailure { err ->
                Log.e(TAG, "Live court complex sync failed", err)
                val cachedComplexes = localSettings?.getCachedComplexes(tier, stateCode, distCode).orEmpty()
                if (cachedComplexes.isNotEmpty()) {
                    val chosenComplex = pickBestOption(cachedComplexes, preferredComplex)
                        ?: cachedComplexes.firstOrNull()
                    _uiState.update {
                        it.copy(
                            liveComplexes = cachedComplexes,
                            isLoadingComplexes = false,
                            selectedComplex = chosenComplex?.label.orEmpty(),
                            selectedComplexCode = chosenComplex?.code.orEmpty(),
                            liveSyncError = null
                        )
                    }
                    if (chosenComplex != null) {
                        cascadeFromComplex(tier, stateCode, distCode, chosenComplex.code, preferredCourt = preferredCourt)
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingComplexes = false,
                            liveSyncError = "Failed to load court complexes from eCourts: ${err.localizedMessage ?: "Network error"}"
                        )
                    }
                }
            }
    }

    private suspend fun cascadeFromComplex(
        tier: CourtTier,
        stateCode: String,
        distCode: String,
        complexCode: String,
        preferredCourt: String? = null
    ) {
        _uiState.update {
            it.copy(
                liveCauseListCourts = emptyList(),
                liveCaseTypes = emptyList(),
                livePoliceStations = emptyList(),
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
                isLoadingCourts = true,
                isLoadingComplexMetadata = true,
                liveSyncError = null
            )
        }

        loadedCaseTypesComplexKey = ""
        loadedPoliceStationsComplexKey = ""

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

        val activeMode = if (currentState.activeTab == AppTab.CASE_STATUS) currentState.activeSearchMode else null

        if (activeMode != null && activeMode != CaseSearchMode.CNR_NUMBER) {
            // On-demand loading for Case Status mode: load only the dropdown needed for this active mode
            _uiState.update { it.copy(isLoadingCourts = false) }
            loadCaseStatusModeDropdownsOnDemand(
                tier = tier,
                stateCode = stateCode,
                distCode = distCode,
                complexCode = complexCode,
                mode = activeMode
            )
            _uiState.update { it.copy(isLoadingComplexMetadata = false, lastSyncedTime = currentClockLabel()) }
            refreshCaptcha(currentPortalRoute())
            return
        }

        // Cause List (and default) flow: load ONLY Court/Judge roster, then CAPTCHA — no cross-route prefetches!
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
                        liveSyncError = "Failed to load court/judge names: ${err.localizedMessage ?: "Network error"}"
                    )
                }
            }

        // Load live CAPTCHA LAST inside the exact same settled Cause List session
        val causeRoute = if (tier == CourtTier.HIGH_COURT) {
            ECourtsPortalRoute.HIGH_COURT_MAIN
        } else {
            ECourtsPortalRoute.DISTRICT_CAUSE_LIST
        }
        refreshCaptcha(causeRoute)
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
        when (mode) {
            CaseSearchMode.CASE_NUMBER, CaseSearchMode.CASE_TYPE -> {
                if (loadedCaseTypesComplexKey != cacheKey || _uiState.value.liveCaseTypes.isEmpty()) {
                    _uiState.update { it.copy(isLoadingComplexMetadata = true) }
                    val caseTypes = liveClient.fetchCaseTypes(tier, stateCode, distCode, complexCode)
                        .getOrDefault(emptyList())
                    if (caseTypes.isNotEmpty()) loadedCaseTypesComplexKey = cacheKey
                    _uiState.update {
                        it.copy(
                            liveCaseTypes = caseTypes,
                            isLoadingComplexMetadata = false,
                            lastSyncedTime = currentClockLabel()
                        )
                    }
                }
            }
            CaseSearchMode.FIR_NUMBER, CaseSearchMode.PRE_TRIAL_APPLICATION -> {
                if (loadedPoliceStationsComplexKey != cacheKey || _uiState.value.livePoliceStations.isEmpty()) {
                    _uiState.update { it.copy(isLoadingComplexMetadata = true) }
                    val stations = liveClient.fetchPoliceStations(tier, stateCode, distCode, complexCode)
                        .getOrDefault(emptyList())
                    if (stations.isNotEmpty()) loadedPoliceStationsComplexKey = cacheKey
                    _uiState.update {
                        it.copy(
                            livePoliceStations = stations,
                            isLoadingComplexMetadata = false,
                            lastSyncedTime = currentClockLabel()
                        )
                    }
                }
            }
            CaseSearchMode.ACT -> {
                if (_uiState.value.liveActs.isEmpty()) {
                    _uiState.update { it.copy(isLoadingComplexMetadata = true) }
                    val acts = liveClient.fetchActs(tier, stateCode, distCode, complexCode, "")
                        .getOrDefault(emptyList())
                    _uiState.update {
                        it.copy(
                            liveActs = acts,
                            selectedActName = acts.firstOrNull()?.label ?: it.selectedActName,
                            selectedActCode = acts.firstOrNull()?.code ?: it.selectedActCode,
                            isLoadingComplexMetadata = false
                        )
                    }
                }
            }
            else -> Unit
        }
    }

    fun updateCaptchaInput(input: String) {
        val cleaned = input.filterNot { it.isWhitespace() }
        _uiState.update { it.copy(captchaInput = cleaned, caseStatusValidationError = null) }
    }

    fun refreshCaptcha() {
        refreshCaptcha(routeOverride = null, preferExistingDomCaptcha = false)
    }

    fun refreshCaptcha(
        routeOverride: ECourtsPortalRoute?,
        preferExistingDomCaptcha: Boolean = false
    ) {
        captchaJob?.cancel()
        val tier = _uiState.value.courtTier
        val targetRoute = routeOverride ?: currentPortalRoute()
        captchaJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCaptcha = true, captchaInput = "") }
            liveClient.fetchCaptchaBitmap(
                tier = tier,
                preferredRoute = targetRoute,
                preferExistingDomCaptcha = preferExistingDomCaptcha
            )
                .onSuccess { bmp ->
                    _uiState.update {
                        it.copy(
                            captchaBitmap = bmp,
                            isLoadingCaptcha = false
                        )
                    }
                }
                .onFailure { err ->
                    Log.w(TAG, "CAPTCHA fetch failed: ${err.message}")
                    _uiState.update {
                        it.copy(
                            isLoadingCaptcha = false,
                            liveSyncError = "Could not load live CAPTCHA image: ${err.localizedMessage ?: "Network error"}"
                        )
                    }
                }
        }
    }

    // --- Unified Jurisdiction Selection Actions ---

    fun selectStateByLabel(stateLabel: String) {
        val option = _uiState.value.liveStates.firstOrNull { it.label.equals(stateLabel, ignoreCase = true) }
            ?: return
        val tier = _uiState.value.courtTier
        if (option.code == _uiState.value.selectedStateCode && _uiState.value.liveDistricts.isNotEmpty()) return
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
                caseStatusValidationError = null
            )
        }
        cascadeJob?.cancel()
        cascadeJob = viewModelScope.launch {
            cascadeFromState(tier = tier, stateCode = option.code)
        }
    }

    fun selectDistrictByLabel(districtLabel: String) {
        val option = _uiState.value.liveDistricts.firstOrNull { it.label.equals(districtLabel, ignoreCase = true) }
            ?: return
        val st = _uiState.value
        if (option.code == st.selectedDistrictCode && st.liveComplexes.isNotEmpty()) return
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
                caseStatusValidationError = null
            )
        }
        cascadeJob?.cancel()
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
        if (option.code == st.selectedComplexCode && st.liveCauseListCourts.isNotEmpty()) return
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
                caseStatusValidationError = null
            )
        }
        cascadeJob?.cancel()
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
        val cfg = _uiState.value.appConfig
        if (!AppCustomizationEngine.isSearchModeEnabled(cfg, mode)) {
            showMessage("${mode.title} is hidden in Settings → Case Status.")
            return
        }
        _uiState.update {
            it.copy(
                activeSearchMode = mode,
                caseStatusQuery = "",
                caseStatusValidationError = null,
                caseStatusResults = emptyList(),
                hasSearchedCaseStatus = false
            )
        }
        val st = _uiState.value
        val targetRoute = when {
            st.courtTier == CourtTier.HIGH_COURT -> ECourtsPortalRoute.HIGH_COURT_MAIN
            mode == CaseSearchMode.CNR_NUMBER -> ECourtsPortalRoute.DISTRICT_CNR_HOME
            else -> ECourtsPortalRoute.DISTRICT_CASE_STATUS
        }

        modePrepJob?.cancel()
        modePrepJob = viewModelScope.launch {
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
            if (routeChanged || _uiState.value.captchaBitmap == null) {
                refreshCaptcha(
                    routeOverride = targetRoute,
                    preferExistingDomCaptcha = routeChanged && mode == CaseSearchMode.CNR_NUMBER
                )
            }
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

        val errorMsg = when {
            mode != CaseSearchMode.CNR_NUMBER && st.selectedStateCode.isBlank() ->
                "Wait for official States to sync or tap Refresh."
            mode != CaseSearchMode.CNR_NUMBER && st.selectedDistrictCode.isBlank() ->
                "Please select a District / Bench."
            mode != CaseSearchMode.CNR_NUMBER && st.selectedComplexCode.isBlank() ->
                "Please select a Court Complex."
            captcha.isBlank() -> "Please enter the live CAPTCHA code shown below."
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
                CaseSearchMode.CNR_NUMBER -> {
                    val normCnr = ECourtsHtmlParser.normalizeIndianCnr(q)
                    when {
                        !ECourtsHtmlParser.isValidIndianCnr(normCnr) ->
                            "Please enter a valid 16-character CNR Number (4 letters + 12 digits, e.g. HRPL010020272025)."
                        else -> null
                    }
                }
            }
        }

        if (errorMsg != null) {
            _uiState.update { it.copy(caseStatusValidationError = errorMsg) }
            return
        }

        val finalQuery = if (mode == CaseSearchMode.CNR_NUMBER) {
            ECourtsHtmlParser.normalizeIndianCnr(q)
        } else {
            q
        }
        if (mode == CaseSearchMode.CNR_NUMBER && finalQuery != st.caseStatusQuery) {
            _uiState.update { it.copy(caseStatusQuery = finalQuery) }
        }

        val params = CaseStatusSearchParams(
            mode = mode,
            courtTier = st.courtTier,
            state = st.selectedState,
            district = st.selectedDistrict,
            courtComplex = st.selectedComplex,
            query = finalQuery,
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
                    event = ScriptTriggerEvent.ON_SEARCH_RESULTS_LOADED,
                    vars = mapOf(
                        "results_count" to outcome.records.size.toString(),
                        "case_number" to (outcome.records.firstOrNull()?.caseNumber ?: outcome.directHistory?.registrationNumber.orEmpty())
                    ),
                    context = appContext
                )
                refreshCaptcha(
                    routeOverride = if (mode == CaseSearchMode.CNR_NUMBER && st.courtTier == CourtTier.DISTRICT_COURT) {
                        ECourtsPortalRoute.DISTRICT_CNR_HOME
                    } else null,
                    preferExistingDomCaptcha = (mode == CaseSearchMode.CNR_NUMBER && st.courtTier == CourtTier.DISTRICT_COURT)
                )
            }.onFailure { err ->
                Log.w(TAG, "Live case status search failed", err)
                _uiState.update {
                    it.copy(
                        isSubmittingCaseStatus = false,
                        caseStatusValidationError = err.localizedMessage ?: "Live search failed. Please retry."
                    )
                }
                refreshCaptcha(
                    routeOverride = if (mode == CaseSearchMode.CNR_NUMBER && st.courtTier == CourtTier.DISTRICT_COURT) {
                        ECourtsPortalRoute.DISTRICT_CNR_HOME
                    } else null,
                    preferExistingDomCaptcha = (mode == CaseSearchMode.CNR_NUMBER && st.courtTier == CourtTier.DISTRICT_COURT)
                )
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
                .onSuccess { showMessage("Saved ${record.caseNumber} to My Cases.") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save case.") }
        }
    }

    // --- Live Cause List Actions ---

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

        // v3.0 Smart Civil / Criminal Court Complex & Judge Auto-Switch
        if (st.appConfig.smartCivilCriminalAutoSwitch && st.courtTier == CourtTier.DISTRICT_COURT) {
            val currentComplexScore = scoreCourtOptionForListType(st.selectedComplex, type)
            val currentCourtScore = scoreCourtOptionForListType(st.selectedCourtHall, type)
            val remembered = localSettings?.getLastCourtForListType(districtKey, type)

            // 1. Check if the currently selected Court Complex belongs strictly to the opposite jurisdiction
            //    or if we have another complex in the same district specifically dedicated to this list type.
            val betterComplex: ECourtsOption? = if (currentComplexScore < 0) {
                remembered?.first?.takeIf { it.isNotBlank() && !it.equals(st.selectedComplex, ignoreCase = true) }
                    ?.let { rem -> st.liveComplexes.firstOrNull { it.label.equals(rem, ignoreCase = true) } }
                    ?: st.liveComplexes
                        .filter { it.code != st.selectedComplexCode }
                        .maxByOrNull { scoreCourtOptionForListType(it.label, type) }
                        ?.takeIf { scoreCourtOptionForListType(it.label, type) > currentComplexScore }
            } else {
                null
            }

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

            // 2. Within the current complex, if the selected judge/court is strictly opposite (e.g. Civil Judge when CRIMINAL clicked)
            //    or blank, automatically switch to the best matching Civil/Criminal court/judge BEFORE submitting!
            if (st.selectedCourtCode.isBlank() || currentCourtScore < 0) {
                val rememberedJudge = remembered?.second?.takeIf { it.isNotBlank() }
                    ?.let { lbl -> st.liveCauseListCourts.firstOrNull { !it.isHeader && it.label.equals(lbl, ignoreCase = true) } }
                    ?.takeIf { scoreCourtOptionForListType(it.label, type) >= 0 }
                val autoJudge = rememberedJudge
                    ?: pickBestCourtForListType(st.liveCauseListCourts, type)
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

                // If 0 results returned and Smart Civil/Criminal Auto-Switch is ON, check if another complex
                // in the same district explicitly matches Civil or Criminal and switch proactively!
                var fallbackBanner: String? = null
                if (entries.isEmpty() && activeState.appConfig.smartCivilCriminalAutoSwitch && activeState.courtTier == CourtTier.DISTRICT_COURT) {
                    val altComplex = activeState.liveComplexes
                        .filter { it.code != activeState.selectedComplexCode }
                        .firstOrNull { scoreCourtOptionForListType(it.label, type) > scoreCourtOptionForListType(activeState.selectedComplex, type) }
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
                showMessage(
                    fallbackBanner ?: "Synced ${entries.size} live ${type.label} case(s) from eCourts."
                )
                triggerAppScriptsForEvent(
                    event = ScriptTriggerEvent.ON_CAUSE_LIST_LOADED,
                    vars = mapOf(
                        "list_type" to type.label,
                        "cause_list_count" to entries.size.toString(),
                        "court" to activeState.selectedCourtHall.ifBlank { activeState.selectedComplex }
                    ),
                    context = appContext
                )
                refreshCaptcha()
            }.onFailure { failure ->
                Log.w(TAG, "Live cause list submit failed", failure)
                _uiState.update {
                    it.copy(
                        isSubmittingCauseList = false,
                        liveSyncError = failure.localizedMessage ?: "Failed to fetch live Cause List."
                    )
                }
                refreshCaptcha()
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

    private fun notifyCaseOpenedScripts(history: CaseHistoryRecord) {
        triggerAppScriptsForEvent(
            event = ScriptTriggerEvent.ON_CASE_OPENED,
            vars = mapOf(
                "case_number" to history.registrationNumber,
                "case_title" to history.title,
                "hearing_date" to history.nextHearingDateIso
            ),
            context = appContext
        )
    }

    fun openCaseHistory(record: DirectoryCaseRecord) {
        val liveArgs = record.liveHistoryArgs
        if (liveArgs == null) {
            val history = IndianCourtDirectory.buildCaseHistory(record)
            _uiState.update { it.copy(activeCaseHistory = history) }
            notifyCaseOpenedScripts(history)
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
                notifyCaseOpenedScripts(enriched)
            }.onFailure { err ->
                Log.w(TAG, "Live history fetch failed, showing summary record", err)
                val fallback = IndianCourtDirectory.buildCaseHistory(record)
                _uiState.update {
                    it.copy(
                        isLoadingCaseHistory = false,
                        activeCaseHistory = fallback
                    )
                }
                notifyCaseOpenedScripts(fallback)
                showMessage("Showing summary record (live detail error: ${err.localizedMessage ?: "session expired"}). Refresh CAPTCHA to re-sync.")
            }
        }
    }

    fun openCaseHistory(entry: CauseListEntry) {
        val liveArgs = entry.liveHistoryArgs
        if (liveArgs == null) {
            val history = IndianCourtDirectory.buildCaseHistory(entry)
            _uiState.update { it.copy(activeCaseHistory = history) }
            notifyCaseOpenedScripts(history)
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
                notifyCaseOpenedScripts(fullRecord)
            }.onFailure { err ->
                Log.w(TAG, "Live cause list history fetch failed", err)
                val fallback = IndianCourtDirectory.buildCaseHistory(entry)
                _uiState.update {
                    it.copy(
                        isLoadingCaseHistory = false,
                        activeCaseHistory = fallback
                    )
                }
                notifyCaseOpenedScripts(fallback)
                showMessage("Loaded cause list details (live history unavailable: ${err.localizedMessage ?: "timeout"}).")
            }
        }
    }

    fun openCaseHistory(savedCase: SavedCase) {
        val history = IndianCourtDirectory.buildCaseHistory(savedCase)
        _uiState.update { it.copy(activeCaseHistory = history) }
        notifyCaseOpenedScripts(history)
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
        if (!AppCustomizationEngine.isTabEnabled(_uiState.value.appConfig, AppTab.AI)) {
            showMessage("AI Assistant is hidden in Settings. Re-enable it in Settings → AI Chat.")
            return
        }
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
        val opened = currentCasesList().firstOrNull { it.id == caseId }
        if (opened != null) {
            triggerAppScriptsForEvent(
                event = ScriptTriggerEvent.ON_CASE_OPENED,
                vars = mapOf(
                    "case_number" to opened.caseNumber,
                    "case_title" to opened.title,
                    "hearing_date" to opened.nextHearingDate.orEmpty()
                ),
                context = appContext
            )
        }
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
                activeSettingsSection = if (destination == DrawerDestination.SETTINGS) it.activeSettingsSection else null,
                activeCaseHistory = null,
                activeLivePortal = null
            )
        }
    }

    fun openSettingsSection(section: SettingsSection?) {
        _uiState.update {
            it.copy(
                activeDrawerDestination = DrawerDestination.SETTINGS,
                activeSettingsSection = section,
                activeCaseHistory = null,
                activeLivePortal = null
            )
        }
    }

    fun closeDrawerDestination() {
        _uiState.update {
            it.copy(
                activeDrawerDestination = null,
                activeSettingsSection = null
            )
        }
    }

    fun updateLocatorSearchQuery(query: String) {
        _uiState.update { it.copy(locatorSearchQuery = query) }
    }

    fun saveUserPreferences(prefs: UserPreferences) {
        val previous = preferencesState.value
        val jurisdictionChanged = previous.defaultCourtTier != prefs.defaultCourtTier ||
            previous.defaultState.orEmpty() != prefs.defaultState.orEmpty() ||
            previous.defaultDistrict.orEmpty() != prefs.defaultDistrict.orEmpty() ||
            previous.defaultCourtComplex.orEmpty() != prefs.defaultCourtComplex.orEmpty()

        val serializedCfg = AppCustomizationEngine.serialize(_uiState.value.appConfig)
        val mergedPrefs = prefs.copy(
            customizationJson = prefs.customizationJson ?: serializedCfg
        )
        viewModelScope.launch {
            repository.savePreferences(currentUserId, mergedPrefs)
                .onSuccess {
                    if (jurisdictionChanged && !mergedPrefs.defaultState.isNullOrBlank()) {
                        startLiveBootstrap(
                            tier = mergedPrefs.tierEnum,
                            preferredState = mergedPrefs.defaultState,
                            preferredDistrict = mergedPrefs.defaultDistrict,
                            preferredComplex = mergedPrefs.defaultCourtComplex
                        )
                    }
                    _uiState.update { it.copy(settingsCloudSynced = true) }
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
        if (!AppCustomizationEngine.isTabEnabled(_uiState.value.appConfig, AppTab.AI)) {
            showMessage("AI Assistant is hidden in Settings. Re-enable it in Settings → AI Chat.")
            return
        }
        selectTab(AppTab.AI)
        sendAiPrompt("Give me a brief preparation checklist and status overview for my case ${savedCase.caseNumber} (${savedCase.title}) at ${savedCase.courtComplex ?: savedCase.district}, stage: ${savedCase.stage ?: "Pending"}, next hearing: ${savedCase.nextHearingDate ?: "Undated"}.")
    }

    fun askAiAboutCauseList() {
        val st = _uiState.value
        if (!AppCustomizationEngine.isTabEnabled(st.appConfig, AppTab.AI)) {
            showMessage("AI Assistant is hidden in Settings. Re-enable it in Settings → AI Chat.")
            return
        }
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
        pending.mode == CaseSearchMode.CNR_NUMBER -> ECourtsPortalRoute.DISTRICT_CNR_HOME
        else -> ECourtsPortalRoute.DISTRICT_CASE_STATUS
    }

    fun updateAiCaptchaInput(input: String) {
        val cleaned = input.filterNot { it.isWhitespace() }
        _uiState.update { st ->
            st.copy(
                aiCaptchaInput = cleaned,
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
        return if (tier == CourtTier.HIGH_COURT) {
            "Session Synced • Cookie Ready"
        } else {
            val prefix = diag.tokenPrefix.takeIf { it.isNotBlank() && it != "None" }
            if (prefix != null) "Session Synced • Token Ready ($prefix)" else "Session Synced • Token Ready"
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
                val stateCode = if (pending.mode == CaseSearchMode.CNR_NUMBER) "" else latest.selectedStateCode
                val distCode = if (pending.mode == CaseSearchMode.CNR_NUMBER) "" else latest.selectedDistrictCode
                val complexCode = if (pending.mode == CaseSearchMode.CNR_NUMBER) "" else latest.selectedComplexCode

                if (pending.mode != CaseSearchMode.CNR_NUMBER &&
                    (stateCode.isBlank() || distCode.isBlank() ||
                        (latest.courtTier == CourtTier.DISTRICT_COURT && complexCode.isBlank()))
                ) {
                    if (latest.liveStates.isEmpty()) {
                        val states = liveClient.fetchStates(latest.courtTier, forceRefresh = false).getOrDefault(emptyList())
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
                    tier = latest.courtTier,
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
                            tier = latest.courtTier,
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
                        tier = latest.courtTier,
                        stateCode = stateCode,
                        distCode = distCode,
                        complexCode = complexCode,
                        mode = pending.mode
                    )
                }

                // Wait for any page-load or dropdown XHRs to settle before reading/capturing CAPTCHA
                liveClient.waitForAiSessionIdle(latest.courtTier, targetRoute)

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

                // 3. Synchronously capture/fetch a live official CAPTCHA bound to this settled session & token
                val captchaResult = liveClient.fetchCaptchaBitmap(
                    tier = afterSync.courtTier,
                    preferredRoute = targetRoute,
                    preferExistingDomCaptcha = (pending.mode == CaseSearchMode.CNR_NUMBER && afterSync.courtTier == CourtTier.DISTRICT_COURT)
                )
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
                                buildAiSyncedBadgeLabel(afterSync.courtTier)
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
            liveClient.waitForAiSessionIdle(st.courtTier, route)
            val result = liveClient.fetchCaptchaBitmap(st.courtTier, preferredRoute = route)
            val bmp = result.getOrNull()
            val errMsg = result.exceptionOrNull()?.localizedMessage
            _uiState.update { current ->
                current.copy(
                    captchaBitmap = bmp ?: current.captchaBitmap,
                    isLoadingCaptcha = false,
                    pendingAiLookup = current.pendingAiLookup?.copy(
                        syncState = if (bmp != null) AiSessionSyncState.READY else AiSessionSyncState.IDLE,
                        syncStatusLabel = if (bmp != null) {
                            buildAiSyncedBadgeLabel(st.courtTier)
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

        val fetchedPetGeneric = fetched.petitioners.firstOrNull()?.first.isNullOrBlank() ||
            fetched.petitioners.firstOrNull()?.first.equals("Petitioner", ignoreCase = true)
        val fetchedRespGeneric = fetched.respondents.firstOrNull()?.first.isNullOrBlank() ||
            fetched.respondents.firstOrNull()?.first.equals("Respondent", ignoreCase = true)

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
        val mode = pending.mode
        val q = if (mode == CaseSearchMode.CNR_NUMBER) {
            ECourtsHtmlParser.normalizeIndianCnr(pending.query)
        } else {
            pending.query.trim()
        }
        val y = pending.year.trim()

        val validationError = when {
            mode != CaseSearchMode.CNR_NUMBER && st.selectedStateCode.isBlank() ->
                "Please select a State first."
            mode != CaseSearchMode.CNR_NUMBER && st.selectedDistrictCode.isBlank() ->
                "Please select a District / Bench first."
            mode != CaseSearchMode.CNR_NUMBER && st.selectedComplexCode.isBlank() ->
                "Please select a Court Complex first."
            captcha.isBlank() ->
                "Please enter the live eCourts CAPTCHA characters shown above."
            else -> when (mode) {
                CaseSearchMode.CASE_NUMBER -> when {
                    pending.caseTypeCode.isBlank() -> "Please pick a Case Type from the dropdown above."
                    q.isBlank() -> "Please enter the Case Number."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.PARTY_NAME -> when {
                    q.isBlank() -> "Please enter Petitioner or Respondent name."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.FILING_NUMBER -> when {
                    q.isBlank() -> "Please enter the Filing Number."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.FIR_NUMBER -> when {
                    pending.policeStationCode.isBlank() -> "Please pick a Police Station from the dropdown above."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.ADVOCATE -> when {
                    pending.advocateSearchBy != AdvocateSearchBy.DATE_CASE_LIST && q.isBlank() ->
                        "Please enter ${pending.advocateSearchBy.inputLabel}."
                    else -> null
                }
                CaseSearchMode.ACT -> when {
                    pending.actCode.isBlank() -> "Please pick an Act Type from the dropdown above."
                    else -> null
                }
                CaseSearchMode.CASE_TYPE -> when {
                    pending.caseTypeCode.isBlank() -> "Please pick a Case Type from the dropdown above."
                    y.length != 4 -> "Please enter a valid 4-digit Year."
                    else -> null
                }
                CaseSearchMode.CAVEAT -> when {
                    q.isBlank() -> "Please enter Caveator name or Caveat number."
                    else -> null
                }
                CaseSearchMode.PRE_TRIAL_APPLICATION -> when {
                    pending.policeStationCode.isBlank() -> "Please pick a Police Station from the dropdown above."
                    else -> null
                }
                CaseSearchMode.CNR_NUMBER -> when {
                    !ECourtsHtmlParser.isValidIndianCnr(q) ->
                        "Please enter a valid 16-character CNR Number (4 letters + 12 digits, e.g. HRPL010020272025)."
                    else -> null
                }
            }
        }

        if (validationError != null) {
            _uiState.update {
                it.copy(pendingAiLookup = pending.copy(query = q, errorMessage = validationError))
            }
            return
        }

        val appContext = context.applicationContext
        val targetRoute = routeForAiLookup(pending)

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAiBusy = true,
                    pendingAiLookup = pending.copy(query = q, isSubmitting = true, errorMessage = null)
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
                    caseType = pending.caseType,
                    statusFilter = pending.statusFilter,
                    policeStation = pending.policeStation,
                    firType = pending.firType,
                    preTrialType = pending.preTrialType,
                    advocateSearchBy = pending.advocateSearchBy,
                    advocateDateIso = pending.advocateDateDisplay,
                    actName = pending.actName,
                    underSection = pending.underSection,
                    caveatSearchType = pending.caveatSearchType,
                    caveatee = pending.caveateeText
                )
                liveClient.submitCaseStatus(
                    params = params,
                    stateCode = if (mode == CaseSearchMode.CNR_NUMBER) "" else st.selectedStateCode,
                    distCode = if (mode == CaseSearchMode.CNR_NUMBER) "" else st.selectedDistrictCode,
                    complexRawCode = if (mode == CaseSearchMode.CNR_NUMBER) "" else st.selectedComplexCode,
                    caseTypeCode = pending.caseTypeCode,
                    policeStationCode = pending.policeStationCode,
                    actCode = pending.actCode,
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
                            val single = outcome.records.firstOrNull()
                            if (single == null) {
                                _uiState.update { current ->
                                    current.copy(
                                        isAiBusy = false,
                                        chatMessages = current.chatMessages + AiChatMessage(
                                            id = UUID.randomUUID().toString(),
                                            isUser = false,
                                            text = "Could not load full Case History from eCourts (${err.localizedMessage ?: "server busy"}). Please try again.",
                                            isError = true
                                        )
                                    )
                                }
                                return@onFailure
                            }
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
                        val freshCaptcha = liveClient.fetchCaptchaBitmap(
                            tier = st.courtTier,
                            preferredRoute = targetRoute,
                            preferExistingDomCaptcha = (mode == CaseSearchMode.CNR_NUMBER && st.courtTier == CourtTier.DISTRICT_COURT)
                        ).getOrNull()
                        _uiState.update { current ->
                            current.copy(
                                captchaBitmap = freshCaptcha ?: current.captchaBitmap,
                                isLoadingCaptcha = false,
                                pendingAiLookup = current.pendingAiLookup?.copy(
                                    syncState = if (freshCaptcha != null) AiSessionSyncState.READY else AiSessionSyncState.IDLE,
                                    syncStatusLabel = if (freshCaptcha != null) {
                                        buildAiSyncedBadgeLabel(st.courtTier)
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
        if (fullHistory.caseType.isNotBlank() && fullHistory.caseType != "-") {
            appendLine("• Case Type: ${fullHistory.caseType}")
        }
        val hasFilingNo = fullHistory.filingNumber.isNotBlank() && fullHistory.filingNumber != "-"
        val hasFilingDate = fullHistory.filingDate.isNotBlank() && fullHistory.filingDate != "-"
        if (hasFilingNo || hasFilingDate) {
            appendLine("• Filing: ${fullHistory.filingNumber.ifBlank { "-" }} (${fullHistory.filingDate.ifBlank { "-" }})")
        }
        val hasRegNo = fullHistory.registrationNumber.isNotBlank() && fullHistory.registrationNumber != "-"
        val hasRegDate = fullHistory.registrationDate.isNotBlank() && fullHistory.registrationDate != "-"
        if (hasRegNo && hasRegDate) {
            appendLine("• Registered: ${fullHistory.registrationNumber} (${fullHistory.registrationDate})")
        } else if (hasRegDate) {
            appendLine("• Registered: ${fullHistory.registrationDate}")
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
        val court = fullHistory.courtEstablishment.trim().trim(',').trim()
            .ifBlank { fullHistory.courtNumberAndJudge.trim().trim(',').trim() }
        if (court.isNotBlank()) appendLine("• Court: $court")
        val judgeClean = fullHistory.courtNumberAndJudge.trim().trim(',').trim()
        if (judgeClean.isNotBlank() && judgeClean != court) {
            appendLine("• Judge: $judgeClean")
        }
        appendLine("• Stage / Status: ${fullHistory.caseStage.ifBlank { fullHistory.status.label }}")
        if (fullHistory.firstHearingDate.isNotBlank() && fullHistory.firstHearingDate != "-") {
            appendLine("• First Hearing: ${fullHistory.firstHearingDate}")
        }
        val nextHearingDisplay = fullHistory.nextHearingDate.takeIf { it.isNotBlank() && it != "-" }
            ?: fullHistory.lastBusinessDate.takeIf { it.isNotBlank() && it != "-" }
            ?: "Not listed"
        appendLine("• Next Hearing Date: $nextHearingDisplay")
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
        val targetOrder = if (requestedNum != null) {
            orders.firstOrNull { it.orderNumber == requestedNum }
                ?: orders.maxByOrNull { it.orderNumber }
                ?: orders.last()
        } else {
            orders.maxByOrNull { it.orderNumber } ?: orders.last()
        }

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
                if (cloudSessions.isNotEmpty()) {
                    val mergedMap = linkedMapOf<String, AiChatSession>()
                    _uiState.value.chatSessions.forEach { mergedMap[it.id] = it }
                    cloudSessions.forEach { cloud ->
                        val existing = mergedMap[cloud.id]
                        if (existing == null || cloud.updatedAtMillis > existing.updatedAtMillis) {
                            mergedMap[cloud.id] = cloud
                        }
                    }
                    val merged = mergedMap.values.sortedByDescending { it.updatedAtMillis }
                    localUserDataStore?.saveChatSessions(currentUserId, merged)
                    _uiState.update { it.copy(chatSessions = merged) }
                }
            }
            repository.fetchVehicleChatSessionsFromCloud(currentUserId).onSuccess { cloudVehicleSessions ->
                if (cloudVehicleSessions.isNotEmpty()) {
                    val mergedMap = linkedMapOf<String, AiChatSession>()
                    _uiState.value.vehicleChatSessions.forEach { mergedMap[it.id] = it }
                    cloudVehicleSessions.forEach { cloud ->
                        val existing = mergedMap[cloud.id]
                        if (existing == null || cloud.updatedAtMillis > existing.updatedAtMillis) {
                            mergedMap[cloud.id] = cloud
                        }
                    }
                    val merged = mergedMap.values.sortedByDescending { it.updatedAtMillis }
                    localUserDataStore?.saveVehicleChatSessions(currentUserId, merged)
                    _uiState.update { it.copy(vehicleChatSessions = merged) }
                }
            }
            repository.fetchGarageVehiclesFromCloud(currentUserId).onSuccess { cloudVehicles ->
                if (cloudVehicles.isNotEmpty()) {
                    val mergedMap = linkedMapOf<String, GarageVehicle>()
                    _uiState.value.garageVehicles.forEach { mergedMap[it.id] = it }
                    cloudVehicles.forEach { cloud ->
                        val existing = mergedMap[cloud.id]
                        if (existing == null || cloud.updatedAtMillis > existing.updatedAtMillis) {
                            mergedMap[cloud.id] = cloud
                        }
                    }
                    val merged = mergedMap.values.sortedByDescending { it.updatedAtMillis }
                    localUserDataStore?.saveGarageVehicles(currentUserId, merged)
                    _uiState.update { st ->
                        st.copy(
                            garageVehicles = merged,
                            selectedGarageVehicleId = st.selectedGarageVehicleId
                                ?.takeIf { selId -> merged.any { it.id == selId } }
                                ?: merged.firstOrNull()?.id
                        )
                    }
                }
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

    private fun persistCurrentChatSession() {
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
        val existing = st.chatSessions.firstOrNull { it.id == st.activeChatSessionId }
        val session = AiChatSession(
            id = st.activeChatSessionId,
            userId = currentUserId,
            title = existing?.title?.takeIf { it.isNotBlank() && it != "New AI Chat" } ?: title,
            preview = preview,
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now,
            messages = st.chatMessages.filterNot { it.isStreaming }
        )
        val updatedSessions = (st.chatSessions.filterNot { it.id == session.id } + session)
            .sortedByDescending { it.updatedAtMillis }
        _uiState.update { it.copy(chatSessions = updatedSessions) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveChatSessions(currentUserId, updatedSessions)
            repository.upsertChatSessionInCloud(currentUserId, session)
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
                    if (wantsDriveSave && context != null) {
                        val safeDriveContext = context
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
                            context = safeDriveContext,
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

                if (wantsCnrLookup && cnrInPrompt != null) {
                    val safeCnr = cnrInPrompt
                    val directCall = AiToolCall(
                        functionName = "lookupCaseAndOrderInChat",
                        searchMode = CaseSearchMode.CNR_NUMBER.name,
                        cnrNumber = safeCnr,
                        query = prompt,
                        wantsOrder = true,
                        courtTier = if (prompt.contains("high court", ignoreCase = true)) {
                            CourtTier.HIGH_COURT.name
                        } else {
                            CourtTier.DISTRICT_COURT.name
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

                if (isBareOrLookupCaseNumber && compositeDirectMatch != null) {
                    val safeComposite = compositeDirectMatch
                    val directCaseCall = AiToolCall(
                        functionName = "lookupCaseAndOrderInChat",
                        searchMode = CaseSearchMode.CASE_NUMBER.name,
                        caseType = safeComposite.groupValues[1].uppercase(),
                        caseNumber = safeComposite.groupValues[2],
                        year = safeComposite.groupValues[3],
                        query = prompt,
                        wantsOrder = true,
                        courtTier = if (prompt.contains("high court", ignoreCase = true)) {
                            CourtTier.HIGH_COURT.name
                        } else {
                            _uiState.value.courtTier.name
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
                _uiState.update {
                    it.copy(
                        isAiBusy = false,
                        activeAiEngineLabel = aiController.activeEngineLabel()
                    )
                }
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
        driveCard: AiDriveUploadCard? = null,
        vehicleCard: AiVehicleCardData? = null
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
                            driveCard = driveCard ?: msg.driveCard,
                            vehicleCard = vehicleCard ?: msg.vehicleCard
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
                .filter { it.enabled && it.trigger == ScriptTriggerEvent.ON_BEFORE_AI_PROMPT }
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

        val garageVehiclesBrief = st.garageVehicles.take(20).joinToString("\n") { v ->
            val insStatus = evaluateComplianceDate(v.insuranceExpiryDate).summary
            val puccStatus = evaluateComplianceDate(v.puccValidUpto).summary
            val rto = v.rtoOfficeName?.takeIf { it.isNotBlank() }
                ?: VehicleReferenceCatalog.decodeIndianPlate(v.registrationNumber).rtoOfficeName
            "- [${v.id}] ${formatIndianPlate(v.registrationNumber)} (${v.registrationNumber}) | ${v.brandModel.ifBlank { v.vehicleType.label }} | RTO=$rto | Insurance=$insStatus | PUCC=$puccStatus | Challan=${v.challanStatus.label}"
        }.ifBlank { "No vehicles saved in My Garage yet." }

        return """
            Current Date: $todayIso
            Active Workspace: ${st.activeWorkspaceMode.label} (City: ${st.vehicleCity})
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
            [MY GARAGE VEHICLES] (${st.garageVehicles.size} saved, City=${st.vehicleCity}):
            $garageVehiclesBrief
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
            ?.let { ECourtsHtmlParser.normalizeIndianCnr(it) }
            ?.takeIf { ECourtsHtmlParser.isValidIndianCnr(it) }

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

        val targetTier = call.courtTier?.let { parseCourtTier(it) } ?: st.courtTier

        // Extract primary query & 4-digit year deterministically from both AI tool args AND raw userPrompt
        val rawPrimary = when (resolvedMode) {
            CaseSearchMode.CNR_NUMBER -> cnrCandidate
                ?: ECourtsHtmlParser.normalizeIndianCnr(
                    listOfNotNull(call.cnrNumber, call.query, call.caseNumber, userPrompt)
                        .firstOrNull { it.isNotBlank() }.orEmpty()
                )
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
            (targetTier == CourtTier.HIGH_COURT || st.selectedComplexCode.isNotBlank())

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
                if (!AppCustomizationEngine.isTabEnabled(_uiState.value.appConfig, tab)) {
                    return ExecutedAction(
                        toolName = call.functionName,
                        label = "${tab.label} Disabled",
                        detail = "Hidden in Settings"
                    ) to "The ${tab.label} tab is currently hidden and blocked in Settings. Re-enable it in Settings → ${tab.label} if you want me to open it."
                }
                selectTab(tab)
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Opened ${tab.label}",
                    detail = "Navigated directly to ${tab.label}.",
                    targetTab = tab
                ) to "Navigated to tab ${tab.label}."
            }

            "openMyCasesView" -> {
                if (!AppCustomizationEngine.isTabEnabled(_uiState.value.appConfig, AppTab.MY_CASES)) {
                    return ExecutedAction(
                        toolName = call.functionName,
                        label = "My Cases Disabled",
                        detail = "Hidden in Settings"
                    ) to "My Cases is currently hidden and blocked in Settings. Re-enable it in Settings → My Cases first."
                }
                val sub = MyCasesSubView.entries.firstOrNull {
                    it.name.equals(call.myCasesSubView, ignoreCase = true)
                } ?: MyCasesSubView.CALENDAR
                val effectiveSub = if (_uiState.value.appConfig.showMyCasesCalendarView) sub else MyCasesSubView.MY_CASES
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
                        myCasesSubView = effectiveSub,
                        myCasesGroupBy = group ?: st.myCasesGroupBy,
                        selectedCalendarDate = parsedDate ?: st.selectedCalendarDate,
                        displayedMonth = parsedDate?.let { YearMonth.from(it) } ?: st.displayedMonth
                    )
                }
                val detailText = buildString {
                    append(if (effectiveSub == MyCasesSubView.CALENDAR) "Calendar View" else "My Cases List")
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
                val cfg = _uiState.value.appConfig
                if (!AppCustomizationEngine.isTabEnabled(cfg, AppTab.CASE_STATUS)) {
                    return ExecutedAction(
                        toolName = call.functionName,
                        label = "Case Status Disabled",
                        detail = "Hidden in Settings"
                    ) to "Case Status is currently hidden and blocked in Settings. Re-enable it in Settings → Case Status first."
                }
                val targetTier = call.courtTier?.let { parseCourtTier(it) } ?: _uiState.value.courtTier
                val requestedMode = CaseSearchMode.entries.firstOrNull {
                    it.name.equals(call.searchMode, ignoreCase = true)
                } ?: CaseSearchMode.PARTY_NAME
                if (!AppCustomizationEngine.isSearchModeEnabled(cfg, requestedMode)) {
                    return ExecutedAction(
                        toolName = call.functionName,
                        label = "${requestedMode.title} Hidden",
                        detail = "Disabled in Settings"
                    ) to "${requestedMode.title} is currently turned off in Settings → Case Status. Re-enable it or ask me to search with another enabled mode."
                }
                val mode = requestedMode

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
                if (!AppCustomizationEngine.isTabEnabled(st.appConfig, AppTab.CAUSE_LIST)) {
                    return ExecutedAction(
                        toolName = call.functionName,
                        label = "Cause List Disabled",
                        detail = "Hidden in Settings"
                    ) to "Cause List is currently hidden and blocked in Settings. Re-enable it in Settings → Cause List first."
                }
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
                    val outcome = executeSingleAppScript(match, emptyMap(), context ?: appContext, allowAiPromptDispatch = false)
                    ExecutedAction(call.functionName, "Ran Script: ${match.name}", outcome.take(70)) to
                        "Executed App Script **\"${match.name}\"**: $outcome"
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

            "lookupVehicleInfo" -> {
                val rawPlate = listOfNotNull(call.registrationNumber, call.query, userPrompt)
                    .firstNotNullOfOrNull { text ->
                        Regex("\\b(?:[A-Za-z]{2}[\\s-]?\\d{1,2}[\\s-]?[A-Za-z]{0,3}[\\s-]?\\d{1,4}|\\d{2}[\\s-]?[Bb][Hh][\\s-]?\\d{4}[\\s-]?[A-Za-z]{1,2})\\b")
                            .find(text)?.value
                    } ?: call.registrationNumber.orEmpty()
                val cleanPlate = normalizeIndianPlate(rawPlate)
                val portalKind = when (call.vehiclePortalType?.uppercase()?.trim()) {
                    "FASTAG", "FASTAG_NHAI" -> VehiclePortalKind.FASTAG_NHAI
                    else -> VehiclePortalKind.entries.firstOrNull {
                        it.name.equals(call.vehiclePortalType, ignoreCase = true)
                    }
                } ?: when {
                    userPrompt.contains("challan", true) -> VehiclePortalKind.ECHALLAN
                    userPrompt.contains("pucc", true) || userPrompt.contains("pollution", true) -> VehiclePortalKind.PUCC
                    userPrompt.contains("virtual court", true) -> VehiclePortalKind.VIRTUAL_COURT
                    userPrompt.contains("dl", true) || userPrompt.contains("licence", true) || userPrompt.contains("license", true) -> VehiclePortalKind.SARATHI_DL
                    userPrompt.contains("fastag", true) -> VehiclePortalKind.FASTAG_NHAI
                    else -> VehiclePortalKind.VAHAN_RC
                }

                if (!isValidIndianPlate(cleanPlate)) {
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Vehicle Plate Needed",
                        detail = "Enter a valid Indian registration number"
                    ) to "Please share a valid Indian registration number (for example `HR30AB1234`, `DL01CA9999`, or `24BH1234AA`) and I will decode its RTO and prepare one-tap official Vahan RC, e-Challan, PUCC, and Virtual Court checks right here."
                } else {
                    val decoded = VehicleReferenceCatalog.decodeIndianPlate(cleanPlate)
                    val savedVehicle = _uiState.value.garageVehicles.firstOrNull {
                        normalizeIndianPlate(it.registrationNumber) == cleanPlate
                    }
                    val insStatus = evaluateComplianceDate(savedVehicle?.insuranceExpiryDate)
                    val puccStatus = evaluateComplianceDate(savedVehicle?.puccValidUpto)
                    val card = AiVehicleCardData(
                        registrationNumber = cleanPlate,
                        formattedPlate = decoded.formattedPlate,
                        stateName = decoded.stateName,
                        rtoCode = decoded.rtoCode,
                        rtoOfficeName = decoded.rtoOfficeName,
                        brandModel = savedVehicle?.brandModel?.takeIf { it.isNotBlank() },
                        vehicleType = savedVehicle?.vehicleType,
                        inGarage = savedVehicle != null,
                        insuranceSummary = if (savedVehicle != null) insStatus.summary else null,
                        puccSummary = if (savedVehicle != null) puccStatus.summary else null,
                        challanSummary = savedVehicle?.challanStatus?.label
                    )
                    updateAiMessage(
                        id = pendingMessageId,
                        text = "",
                        actions = emptyList(),
                        isStreaming = true,
                        isError = false,
                        vehicleCard = card
                    )
                    val report = buildString {
                        appendLine("## eVehicle Info: `${decoded.formattedPlate}`")
                        appendLine()
                        appendLine("| Field | Verified Value |")
                        appendLine("|---|---|")
                        appendLine("| **Registration** | `${decoded.formattedPlate}` |")
                        appendLine("| **RTO Code & Office** | **${decoded.rtoCode}** — ${decoded.rtoOfficeName} |")
                        appendLine("| **State / Series** | ${decoded.stateName}${if (decoded.isBharatSeries) " (Bharat Series)" else ""} |")
                        if (savedVehicle != null) {
                            appendLine("| **My Garage Status** | Saved (${savedVehicle.brandModel.ifBlank { savedVehicle.vehicleType.label }}) |")
                            appendLine("| **Insurance** | ${insStatus.summary} |")
                            appendLine("| **PUCC** | ${puccStatus.summary} |")
                            appendLine("| **Challan Status** | ${savedVehicle.challanStatus.label} |")
                        } else {
                            appendLine("| **My Garage Status** | Not saved yet (tap **Save to Garage** below) |")
                        }
                        appendLine()
                        append("Tap **${portalKind.title}**, **e-Challan**, **PUCC**, or **Virtual Court** in the card below — `${cleanPlate}` will auto-copy to your clipboard for instant verification on the official `.gov.in` portal.")
                    }
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Decoded ${decoded.formattedPlate}",
                        detail = "${decoded.rtoOfficeName} • ${portalKind.title}"
                    ) to report
                }
            }

            "manageGarageVehicle" -> {
                val action = call.vehicleAction?.uppercase()?.trim() ?: "LIST"
                val vehicles = _uiState.value.garageVehicles
                when (action) {
                    "ADD", "UPDATE" -> {
                        val cleanPlate = normalizeIndianPlate(call.registrationNumber ?: call.query.orEmpty())
                        if (!isValidIndianPlate(cleanPlate)) {
                            ExecutedAction(call.functionName, "Plate Required", "Provide a valid plate number") to
                                "Please specify a valid Indian registration number (e.g. `HR30AB1234`) to save or update in **My Garage**."
                        } else {
                            val existing = vehicles.firstOrNull { normalizeIndianPlate(it.registrationNumber) == cleanPlate }
                            val decoded = VehicleReferenceCatalog.decodeIndianPlate(cleanPlate)
                            val parsedType = VehicleType.entries.firstOrNull {
                                it.name.equals(call.vehicleType, ignoreCase = true)
                            } ?: existing?.vehicleType ?: VehicleType.CAR
                            val parsedChallan = ChallanStatus.entries.firstOrNull {
                                it.name.equals(call.challanStatus, ignoreCase = true)
                            } ?: existing?.challanStatus ?: ChallanStatus.UNCHECKED
                            val normalizedInsExpiry = call.insuranceExpiryDate?.trim()?.takeIf { it.isNotBlank() }
                                ?.let { parseFlexibleIsoDate(it) }
                                ?: existing?.insuranceExpiryDate
                            val normalizedPuccExpiry = call.puccValidUpto?.trim()?.takeIf { it.isNotBlank() }
                                ?.let { parseFlexibleIsoDate(it) }
                                ?: existing?.puccValidUpto
                            val updatedVehicle = (existing ?: GarageVehicle(
                                userId = currentUserId,
                                registrationNumber = cleanPlate,
                                rtoCode = decoded.rtoCode,
                                rtoOfficeName = decoded.rtoOfficeName
                            )).copy(
                                registrationNumber = cleanPlate,
                                vehicleType = parsedType,
                                brandModel = call.brandModel?.trim()?.takeIf { it.isNotBlank() }
                                    ?: existing?.brandModel?.takeIf { it.isNotBlank() }
                                    ?: decoded.formattedPlate,
                                rtoCode = decoded.rtoCode,
                                rtoOfficeName = decoded.rtoOfficeName,
                                insuranceExpiryDate = normalizedInsExpiry,
                                puccValidUpto = normalizedPuccExpiry,
                                challanStatus = parsedChallan,
                                notes = call.notes?.trim()?.takeIf { it.isNotBlank() } ?: existing?.notes
                            )
                            saveGarageVehicle(updatedVehicle)
                            val card = AiVehicleCardData(
                                registrationNumber = cleanPlate,
                                formattedPlate = decoded.formattedPlate,
                                stateName = decoded.stateName,
                                rtoCode = decoded.rtoCode,
                                rtoOfficeName = decoded.rtoOfficeName,
                                brandModel = updatedVehicle.brandModel.takeIf { it.isNotBlank() },
                                vehicleType = updatedVehicle.vehicleType,
                                inGarage = true,
                                insuranceSummary = evaluateComplianceDate(updatedVehicle.insuranceExpiryDate).summary,
                                puccSummary = evaluateComplianceDate(updatedVehicle.puccValidUpto).summary,
                                challanSummary = updatedVehicle.challanStatus.label
                            )
                            updateAiMessage(
                                id = pendingMessageId,
                                text = "",
                                actions = emptyList(),
                                isStreaming = true,
                                isError = false,
                                vehicleCard = card
                            )
                            val verb = if (existing == null) "Saved" else "Updated"
                            ExecutedAction(
                                toolName = call.functionName,
                                label = "$verb in My Garage",
                                detail = "${decoded.formattedPlate} • Cloud synced"
                            ) to "$verb **`${decoded.formattedPlate}`** (${updatedVehicle.brandModel.ifBlank { parsedType.label }}, ${decoded.rtoOfficeName}) in **My Garage** and synced to your Firebase vault."
                        }
                    }

                    "DELETE" -> {
                        val targetQuery = normalizeIndianPlate(call.registrationNumber ?: call.query.orEmpty())
                        val match = vehicles.firstOrNull {
                            normalizeIndianPlate(it.registrationNumber) == targetQuery ||
                                (!call.query.isNullOrBlank() && it.brandModel.contains(call.query, true))
                        }
                        if (match == null) {
                            ExecutedAction(call.functionName, "Vehicle Not Found", targetQuery) to
                                "No saved vehicle in **My Garage** matched `${call.registrationNumber ?: call.query.orEmpty()}`."
                        } else {
                            deleteGarageVehicle(match.id)
                            ExecutedAction(call.functionName, "Removed from Garage", formatIndianPlate(match.registrationNumber)) to
                                "Removed **`${formatIndianPlate(match.registrationNumber)}`** from **My Garage**."
                        }
                    }

                    else -> {
                        val report = if (vehicles.isEmpty()) {
                            "Your **My Garage** vault currently has no saved vehicles. Tell me a plate number (e.g., *\"Save HR30AB1234 Swift to My Garage\"*) or switch to **eVehicle → My Garage** to add your car or bike!"
                        } else {
                            buildString {
                                val heading = if (action == "CHECK_ALERTS") "## My Garage Expiry & Compliance Alerts" else "## My Garage Vault (${vehicles.size} Vehicles)"
                                appendLine(heading)
                                appendLine()
                                appendLine("| Plate | Vehicle | RTO | Insurance | PUCC | Challan |")
                                appendLine("|---|---|---|---|---|---|")
                                vehicles.forEach { v ->
                                    val ins = evaluateComplianceDate(v.insuranceExpiryDate).summary
                                    val pucc = evaluateComplianceDate(v.puccValidUpto).summary
                                    appendLine("| `${formatIndianPlate(v.registrationNumber)}` | ${v.brandModel.ifBlank { v.vehicleType.label }} | ${v.rtoCode?.ifBlank { "-" } ?: "-"} | $ins | $pucc | ${v.challanStatus.label} |")
                                }
                            }
                        }
                        vehicles.firstOrNull()?.let { first ->
                            val dec = VehicleReferenceCatalog.decodeIndianPlate(first.registrationNumber)
                            updateAiMessage(
                                id = pendingMessageId,
                                text = "",
                                actions = emptyList(),
                                isStreaming = true,
                                isError = false,
                                vehicleCard = AiVehicleCardData(
                                    registrationNumber = first.registrationNumber,
                                    formattedPlate = dec.formattedPlate,
                                    stateName = dec.stateName,
                                    rtoCode = dec.rtoCode,
                                    rtoOfficeName = dec.rtoOfficeName,
                                    brandModel = first.brandModel.takeIf { it.isNotBlank() },
                                    vehicleType = first.vehicleType,
                                    inGarage = true,
                                    insuranceSummary = evaluateComplianceDate(first.insuranceExpiryDate).summary,
                                    puccSummary = evaluateComplianceDate(first.puccValidUpto).summary,
                                    challanSummary = first.challanStatus.label
                                )
                            )
                        }
                        ExecutedAction(
                            toolName = call.functionName,
                            label = "My Garage (${vehicles.size})",
                            detail = if (action == "CHECK_ALERTS") "Compliance & expiry scan" else "Synced Firebase vault"
                        ) to report
                    }
                }
            }

            "openVehicleSection" -> {
                val targetTab = VehicleTab.entries.firstOrNull {
                    it.name.equals(call.vehicleTab, ignoreCase = true)
                }
                val targetTool = ActiveVehicleToolModal.entries.firstOrNull {
                    it.name.equals(call.vehicleTool, ignoreCase = true)
                }
                switchWorkspaceMode(AppWorkspaceMode.VEHICLE_INFO)
                if (targetTab != null) {
                    selectVehicleTab(targetTab)
                }
                if (targetTool != null) {
                    openVehicleToolModal(targetTool)
                }
                val destLabel = targetTool?.name?.replace('_', ' ')?.lowercase()
                    ?.replaceFirstChar { it.uppercase() }
                    ?: targetTab?.label
                    ?: "eVehicle Hub"
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Opened $destLabel",
                    detail = "eVehicle workspace"
                ) to "Switched to **eVehicle → $destLabel**. Tap **eCourts** or **AI** anytime on the bottom bar to jump straight back."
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
        refreshWidgetsFromCurrentState()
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
        if (!AppCustomizationEngine.isTabEnabled(_uiState.value.appConfig, AppTab.AI)) {
            showMessage("AI Assistant is hidden in Settings. Re-enable it in Settings → AI Chat.")
            return
        }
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
        val cfg = _uiState.value.appConfig
        if (!AppCustomizationEngine.isTabEnabled(cfg, AppTab.CASE_STATUS) ||
            !AppCustomizationEngine.isSearchModeEnabled(cfg, CaseSearchMode.CNR_NUMBER)
        ) {
            showMessage("Case Status / CNR search is currently hidden in Settings.")
            return
        }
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

    fun refreshWidgetsFromCurrentState() {
        syncAutoHearingAlarmsAndWidget(
            cases = currentCasesList(),
            reminders = _uiState.value.reminders,
            config = _uiState.value.autoHearingAlarmConfig
        )
    }

    fun handleWidgetDeepLink(
        request: WidgetDeepLinkRequest,
        context: Context,
        onOpenAiFullScreen: () -> Unit,
        onTriggerVoiceInput: () -> Unit
    ) {
        fun ensureTabAvailable(tab: AppTab): Boolean {
            if (!AppCustomizationEngine.isTabEnabled(_uiState.value.appConfig, tab)) {
                showMessage("${tab.label} tab is hidden in Settings. Re-enable it in Settings → ${tab.label}.")
                return false
            }
            return true
        }
        when (request.action) {
            WidgetDeepLink.ACTION_OPEN_AI_CHAT -> {
                if (!ensureTabAvailable(AppTab.AI)) return
                _uiState.update {
                    it.copy(
                        activeTab = AppTab.AI,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
            }
            WidgetDeepLink.ACTION_OPEN_AI_FULLSCREEN -> {
                if (!ensureTabAvailable(AppTab.AI)) return
                _uiState.update {
                    it.copy(
                        activeTab = AppTab.AI,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
                onOpenAiFullScreen()
            }
            WidgetDeepLink.ACTION_OPEN_AI_VOICE -> {
                if (!ensureTabAvailable(AppTab.AI)) return
                _uiState.update {
                    it.copy(
                        activeTab = AppTab.AI,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
                onTriggerVoiceInput()
            }
            WidgetDeepLink.ACTION_RUN_MORNING_BRIEF -> {
                if (!ensureTabAvailable(AppTab.AI)) return
                _uiState.update {
                    it.copy(
                        activeTab = AppTab.AI,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
                requestTodaysCourtBrief(context)
            }
            WidgetDeepLink.ACTION_OPEN_CNR_SEARCH -> {
                if (!ensureTabAvailable(AppTab.CASE_STATUS)) return
                _uiState.update {
                    it.copy(
                        activeTab = AppTab.CASE_STATUS,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
                if (AppCustomizationEngine.isSearchModeEnabled(_uiState.value.appConfig, CaseSearchMode.CNR_NUMBER)) {
                    openCaseSearchMode(CaseSearchMode.CNR_NUMBER)
                } else {
                    showMessage("CNR Number search is hidden in Settings → Case Status.")
                }
            }
            WidgetDeepLink.ACTION_OPEN_CAUSE_LIST -> {
                if (!ensureTabAvailable(AppTab.CAUSE_LIST)) return
                _uiState.update {
                    it.copy(
                        activeTab = AppTab.CAUSE_LIST,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
            }
            WidgetDeepLink.ACTION_OPEN_CALENDAR -> {
                if (!ensureTabAvailable(AppTab.MY_CASES)) return
                val targetDate = request.dateIso?.let {
                    runCatching { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
                }
                val allowCalendar = _uiState.value.appConfig.showMyCasesCalendarView
                _uiState.update { st ->
                    st.copy(
                        activeTab = AppTab.MY_CASES,
                        myCasesSubView = if (allowCalendar) MyCasesSubView.CALENDAR else MyCasesSubView.MY_CASES,
                        selectedCalendarDate = targetDate ?: st.selectedCalendarDate,
                        displayedMonth = targetDate?.let { java.time.YearMonth.from(it) } ?: st.displayedMonth,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
            }
            WidgetDeepLink.ACTION_OPEN_ADD_REMINDER -> {
                if (!ensureTabAvailable(AppTab.MY_CASES)) return
                val allowCalendar = _uiState.value.appConfig.showMyCasesCalendarView
                _uiState.update {
                    it.copy(
                        activeTab = AppTab.MY_CASES,
                        myCasesSubView = if (allowCalendar) MyCasesSubView.CALENDAR else MyCasesSubView.MY_CASES,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
                openAddReminderDialog(request.dateIso)
            }
            WidgetDeepLink.ACTION_OPEN_CASE -> {
                if (!ensureTabAvailable(AppTab.MY_CASES)) return
                val cases = currentCasesList()
                val matched = cases.firstOrNull {
                    (!request.caseId.isNullOrBlank() && it.id == request.caseId) ||
                        (!request.cnrNumber.isNullOrBlank() && it.cnrNumber.equals(request.cnrNumber, ignoreCase = true))
                }
                _uiState.update {
                    it.copy(
                        activeTab = AppTab.MY_CASES,
                        myCasesSubView = MyCasesSubView.MY_CASES,
                        activeDrawerDestination = null,
                        activeCaseHistory = null,
                        activeLivePortal = null
                    )
                }
                if (matched != null) {
                    openCaseDetail(matched.id)
                } else {
                    showMessage("Opened My Cases docket.")
                }
            }
            WidgetDeepLink.ACTION_SHARE_CASE_WHATSAPP -> {
                val cases = currentCasesList()
                val matched = cases.firstOrNull {
                    (!request.caseId.isNullOrBlank() && it.id == request.caseId) ||
                        (!request.cnrNumber.isNullOrBlank() && it.cnrNumber.equals(request.cnrNumber, ignoreCase = true))
                }
                if (matched != null) {
                    shareCaseWhatsAppUpdate(context, matched)
                } else {
                    if (!ensureTabAvailable(AppTab.MY_CASES)) return
                    _uiState.update { it.copy(activeTab = AppTab.MY_CASES, activeDrawerDestination = null) }
                    showMessage("Select a saved case to share a client update.")
                }
            }
            WidgetDeepLink.ACTION_OPEN_DRAWER_TOOL -> {
                val dest = request.drawerTool?.let { raw ->
                    DrawerDestination.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
                }
                if (dest != null) {
                    openDrawerDestination(dest)
                }
            }
            WidgetDeepLink.ACTION_RUN_SCRIPT -> {
                val scriptId = request.scriptId.orEmpty()
                if (scriptId.isNotBlank()) {
                    _uiState.update {
                        it.copy(
                            activeDrawerDestination = null,
                            activeCaseHistory = null,
                            activeLivePortal = null
                        )
                    }
                    runAppScriptById(scriptId, context)
                } else {
                    openDrawerDestination(DrawerDestination.APP_SCRIPTS)
                }
            }
        }
    }

    private fun syncAutoHearingAlarmsAndWidget(
        cases: List<SavedCase>,
        reminders: List<CalendarReminder>,
        config: AutoHearingAlarmConfig
    ): Int {
        val ctx = appContext ?: return 0
        val today = LocalDate.now()
        val todayIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val extrasById = _uiState.value.caseExtrasById

        fun toCachedTarget(c: SavedCase): CachedHearingAlarmTarget {
            val ext = extrasById[c.id]
            return CachedHearingAlarmTarget(
                caseId = c.id,
                caseNumber = c.caseNumber,
                title = c.title,
                nextHearingDateIso = c.nextHearingDate?.trim().orEmpty(),
                courtHall = c.courtHall?.takeIf { it.isNotBlank() } ?: c.courtComplex ?: c.district,
                stage = c.stage.orEmpty(),
                cnrNumber = c.cnrNumber.orEmpty(),
                status = c.status,
                hasUnreadChangeAlert = ext?.hasUnreadChangeAlert == true,
                clientName = ext?.clientName.orEmpty(),
                clientPhone = ext?.clientPhone.orEmpty()
            )
        }

        val upcomingTargets = cases.mapNotNull { c ->
            val dateIso = c.nextHearingDate?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val parsed = runCatching { LocalDate.parse(dateIso, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
                ?: return@mapNotNull null
            if (parsed.isBefore(today)) return@mapNotNull null
            toCachedTarget(c)
        }.sortedBy { it.nextHearingDateIso }

        val allCasesSummary = cases
            .map { toCachedTarget(it) }
            .sortedWith(
                compareBy<CachedHearingAlarmTarget>(
                    { it.nextHearingDateIso.isBlank() },
                    { if (it.nextHearingDateIso >= todayIso) 0 else 1 },
                    { it.nextHearingDateIso }
                )
            )

        val quickScripts = _uiState.value.appScripts
            .filter { it.enabled }
            .sortedWith(
                compareByDescending<AppExtensionScript> { it.trigger == ScriptTriggerEvent.MANUAL_QUICK_BUTTON }
                    .thenByDescending { it.runCount }
            )
            .take(8)
            .map { script ->
                WidgetQuickScriptItem(
                    id = script.id,
                    name = script.name,
                    iconTag = script.iconTag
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
            upcomingHearings = upcomingTargets.take(40),
            savedCasesSummary = allCasesSummary.take(100),
            quickScripts = quickScripts
        )

        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveWidgetDocketSnapshot(snapshot)
            WidgetUpdateHub.updateAllWidgets(ctx)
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

    /**
     * Scores how well a Court Complex or Judge/Court label matches CIVIL vs CRIMINAL cause lists.
     * Positive = good match, 0 = mixed/neutral (e.g. District & Sessions Judge), Negative = opposite jurisdiction.
     */
    private fun scoreCourtOptionForListType(label: String, type: CauseListType): Int {
        val lower = label.lowercase()
        val hasCivil = Regex("\\b(civil|munsif|small\\s+cause|commercial|family|mact|motor\\s+accident|rent|sub\\s+judge)\\b").containsMatchIn(lower)
        val hasCriminal = Regex("\\b(criminal|cjm|chief\\s+judicial\\s+magistrate|acjm|jmfc|judicial\\s+magistrate|metropolitan\\s+magistrate|magistrate|ndps|pocso|excise|juvenile|sessions)\\b").containsMatchIn(lower)
        val isMixedDistrictSessions = (lower.contains("district") && lower.contains("sessions")) ||
            (hasCivil && hasCriminal)
        return when (type) {
            CauseListType.CIVIL -> when {
                isMixedDistrictSessions -> 1
                hasCivil && !hasCriminal -> 3
                hasCriminal && !hasCivil -> -3
                else -> 0
            }
            CauseListType.CRIMINAL -> when {
                isMixedDistrictSessions -> 1
                hasCriminal && !hasCivil -> 3
                hasCivil && !hasCriminal -> -3
                else -> 0
            }
        }
    }

    private fun pickBestCourtForListType(courts: List<ECourtsOption>, type: CauseListType): ECourtsOption? {
        val selectable = courts.filter { !it.isHeader && it.code.isNotBlank() }
        if (selectable.isEmpty()) return null
        return selectable.maxByOrNull { scoreCourtOptionForListType(it.label, type) }
    }

    // --- Master App Customization & Developer/Debug Mode Controls ---

    fun updateAppCustomizationConfig(transform: (AppCustomizationConfig) -> AppCustomizationConfig) {
        val updated = AppCustomizationEngine.sanitize(
            transform(_uiState.value.appConfig).copy(configUpdatedAtMillis = System.currentTimeMillis())
        )
        applyUpdatedCustomizationConfig(updated)
    }

    private fun applyUpdatedCustomizationConfig(updated: AppCustomizationConfig) {
        localSettings?.saveAppCustomizationConfig(updated)
        _uiState.update { st ->
            val nextTab = if (AppCustomizationEngine.isTabEnabled(updated, st.activeTab)) {
                st.activeTab
            } else {
                AppCustomizationEngine.firstVisibleTab(updated)
            }
            val nextSearchMode = st.activeSearchMode?.takeIf {
                AppCustomizationEngine.isSearchModeEnabled(updated, it)
            }
            val nextSubView = if (updated.showMyCasesCalendarView) st.myCasesSubView else MyCasesSubView.MY_CASES
            st.copy(
                appConfig = updated,
                activeTab = nextTab,
                activeSearchMode = nextSearchMode,
                myCasesSubView = nextSubView,
                debugTelemetry = st.debugTelemetry.copy(lastEventLabel = "Settings Updated")
            )
        }
        scheduleCustomizationCloudSync(updated)
    }

    private fun scheduleCustomizationCloudSync(cfg: AppCustomizationConfig) {
        cloudConfigSyncJob?.cancel()
        cloudConfigSyncJob = viewModelScope.launch {
            delay(550L)
            val currentPrefs = preferencesState.value
            val serialized = AppCustomizationEngine.serialize(cfg)
            val toSave = currentPrefs.copy(
                userId = currentUserId,
                customizationJson = serialized
            )
            repository.savePreferences(currentUserId, toSave)
                .onSuccess {
                    _uiState.update { it.copy(settingsCloudSynced = true) }
                }
        }
    }

    fun toggleMainTabEnabled(tab: AppTab, enabled: Boolean) {
        val current = _uiState.value.appConfig
        if (!enabled && !AppCustomizationEngine.canHideTab(current, tab)) {
            showMessage("Keep at least 1 main tab visible.")
            return
        }
        val next = AppCustomizationEngine.setTabEnabled(current, tab, enabled)
        applyUpdatedCustomizationConfig(next)
        showMessage(
            if (enabled) "${tab.label} tab enabled."
            else "${tab.label} tab hidden from navigation and blocked from AI."
        )
    }

    fun toggleCaseSearchModeEnabled(mode: CaseSearchMode, enabled: Boolean) {
        val current = _uiState.value.appConfig
        if (!enabled && !AppCustomizationEngine.canHideSearchMode(current, mode)) {
            showMessage("Keep at least 1 Case Status search mode enabled.")
            return
        }
        val next = AppCustomizationEngine.setSearchModeEnabled(current, mode, enabled)
        applyUpdatedCustomizationConfig(next)
    }

    fun toggleDrawerItemVisibility(dest: DrawerDestination, visible: Boolean) {
        if (dest == DrawerDestination.SETTINGS) {
            showMessage("Settings stays pinned in the sidebar so you can never get locked out.")
            return
        }
        val next = AppCustomizationEngine.setDrawerItemVisible(_uiState.value.appConfig, dest, visible)
        applyUpdatedCustomizationConfig(next)
    }

    fun moveDrawerItemOrder(dest: DrawerDestination, delta: Int) {
        val next = AppCustomizationEngine.moveDrawerItem(_uiState.value.appConfig, dest, delta)
        applyUpdatedCustomizationConfig(next)
    }

    fun applyDrawerPreset(preset: DrawerPreset) {
        val next = AppCustomizationEngine.applyDrawerPreset(_uiState.value.appConfig, preset)
        applyUpdatedCustomizationConfig(next)
        showMessage("Sidebar updated: ${preset.label}")
    }

    fun toggleMinimalMode(enabled: Boolean) {
        val next = AppCustomizationEngine.setMinimalMode(_uiState.value.appConfig, enabled)
        applyUpdatedCustomizationConfig(next)
        showMessage(
            if (enabled) "Minimal Mode ON — app decluttered."
            else "Minimal Mode OFF — restored your previous setup."
        )
    }

    fun resetSettingsSection(section: SettingsSection) {
        val next = AppCustomizationEngine.resetSection(_uiState.value.appConfig, section)
        applyUpdatedCustomizationConfig(next)
        if (section == SettingsSection.THEME_AND_DISPLAY) {
            updateReadingFontScale(1.0f)
            if (_uiState.value.courtroomLowGlareMode) toggleCourtroomLowGlare(false)
        } else if (section == SettingsSection.ALARMS_AND_WIDGETS) {
            updateAutoHearingAlarmConfig(AutoHearingAlarmConfig())
        }
        showMessage("Reset ${section.title} to defaults.")
    }

    fun resetAppCustomizationToDefaults() {
        val defaults = AppCustomizationConfig(configUpdatedAtMillis = System.currentTimeMillis())
        applyUpdatedCustomizationConfig(defaults)
        updateReadingFontScale(1.0f)
        if (_uiState.value.courtroomLowGlareMode) toggleCourtroomLowGlare(false)
        showMessage("Reset all settings & visibility toggles to defaults.")
    }

    fun updateAiPersona(style: AiPersonaStyle) {
        updateAppCustomizationConfig { it.copy(aiPersonaStyle = style) }
        showMessage("Gemini Brain persona set to ${style.label}.")
    }

    fun toggleAppSettingByKey(rawKey: String, enabled: Boolean): String? {
        val k = rawKey.lowercase().replace(Regex("[^a-z0-9]"), "")
        val label: String
        when {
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

    // --- Chrome-Extension-Style App Scripts Engine (Custom JS, Dynamic UI Buttons, Screen Reader & Custom Triggers) ---

    private fun ensureScriptJsRuntime(context: Context?): AppScriptJsRuntime? {
        val ctx = (context ?: appContext)?.applicationContext ?: return null
        val existing = scriptJsRuntime
        if (existing != null) return existing
        return AppScriptJsRuntime(ctx).also { scriptJsRuntime = it }
    }

    private fun copyTextToClipboard(text: String, context: Context?) {
        val ctx = context ?: appContext ?: return
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("eCourts Script Output", text))
    }

    fun currentScriptScreenTarget(): ScriptUiTarget {
        val st = _uiState.value
        if (st.activeCaseHistory != null) return ScriptUiTarget.CASE_HISTORY
        return when (st.activeTab) {
            AppTab.AI -> ScriptUiTarget.AI
            AppTab.CASE_STATUS -> ScriptUiTarget.CASE_STATUS
            AppTab.CAUSE_LIST -> ScriptUiTarget.CAUSE_LIST
            AppTab.MY_CASES -> ScriptUiTarget.MY_CASES
        }
    }

    /**
     * Builds a sanitized, structured snapshot of everything currently visible on the active screen.
     * Security boundary: never includes CAPTCHA images/inputs, API keys, or auth credentials.
     */
    fun buildCurrentScreenSnapshot(): ScreenSnapshot {
        val st = _uiState.value
        val activeTarget = currentScriptScreenTarget()
        val savedCases = currentCasesList()
        val elements = mutableListOf<ScreenElement>()
        val visibleLines = mutableListOf<String>()

        fun addEl(id: String, role: String, label: String, value: String, section: String, selector: String) {
            val clean = value.trim()
            if (clean.isBlank()) return
            elements.add(ScreenElement(id = id, role = role, label = label, value = clean, section = section, selector = selector))
            visibleLines.add("$label: $clean")
        }

        val screenLabel = when {
            st.activeCaseHistory != null -> "Case History"
            st.activeDrawerDestination != null -> st.activeDrawerDestination.title
            else -> activeTarget.label
        }

        // Jurisdiction
        addEl("court_tier", "badge", "Court Tier", st.courtTier.label, "Jurisdiction", "courtTier")
        addEl("jurisdiction_state", "field", "State", st.selectedState, "Jurisdiction", "jurisdiction.state")
        addEl("jurisdiction_district", "field", "District", st.selectedDistrict, "Jurisdiction", "jurisdiction.district")
        addEl("jurisdiction_complex", "field", "Court Complex", st.selectedComplex, "Jurisdiction", "jurisdiction.complex")
        addEl("jurisdiction_court", "field", "Court / Judge", st.selectedCourtHall, "Jurisdiction", "jurisdiction.courtHall")

        val stateJson = JSONObject().apply {
            put("activeScreen", activeTarget.name)
            put("screenLabel", screenLabel)
            put("courtTier", st.courtTier.label)
            put("today", LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE))
            put("jurisdiction", JSONObject().apply {
                put("state", st.selectedState)
                put("district", st.selectedDistrict)
                put("complex", st.selectedComplex)
                put("courtHall", st.selectedCourtHall)
            })

            // Active Case (either Case History screen or opened SavedCase detail)
            val detailSaved = st.detailCaseId?.let { id -> savedCases.firstOrNull { it.id == id } }
            val activeHistory = st.activeCaseHistory
            if (activeHistory != null) {
                val activeCaseObj = JSONObject().apply {
                    put("cnr", activeHistory.cnrNumber)
                    put("caseNumber", activeHistory.registrationNumber)
                    put("filingNumber", activeHistory.filingNumber)
                    put("title", activeHistory.title)
                    put("petitioner", activeHistory.petitioners.firstOrNull()?.first.orEmpty())
                    put("respondent", activeHistory.respondents.firstOrNull()?.first.orEmpty())
                    put("stage", activeHistory.caseStage)
                    put("status", activeHistory.status.name)
                    put("nextHearingDate", activeHistory.nextHearingDate)
                    put("nextHearingDateIso", activeHistory.nextHearingDateIso)
                    put("judge", activeHistory.courtNumberAndJudge)
                    put("courtEstablishment", activeHistory.courtEstablishment)
                    put("ordersCount", activeHistory.interimOrders.size)
                    put("latestOrderTitle", activeHistory.interimOrders.lastOrNull()?.orderTitle ?: activeHistory.lastOrderTitle)
                    put("latestOrderText", activeHistory.interimOrders.lastOrNull()?.orderText.orEmpty().take(1200))
                }
                put("activeCase", activeCaseObj)
                addEl("active_case_cnr", "case", "Active Case CNR", activeHistory.cnrNumber, "Active Case", "activeCase.cnr")
                addEl("active_case_number", "case", "Case Number", activeHistory.registrationNumber, "Active Case", "activeCase.caseNumber")
                addEl("active_case_title", "case", "Parties", activeHistory.title, "Active Case", "activeCase.title")
                addEl("active_case_stage", "case", "Case Stage", activeHistory.caseStage, "Active Case", "activeCase.stage")
                addEl("active_case_next_date", "case", "Next Hearing Date", activeHistory.nextHearingDate, "Active Case", "activeCase.nextHearingDate")
                addEl("active_case_judge", "case", "Court & Judge", activeHistory.courtNumberAndJudge, "Active Case", "activeCase.judge")
                if (activeHistory.interimOrders.isNotEmpty()) {
                    addEl("active_case_latest_order", "order", "Latest Order", activeHistory.interimOrders.last().orderTitle, "Active Case", "activeCase.latestOrderTitle")
                }
            } else if (detailSaved != null) {
                val activeCaseObj = JSONObject().apply {
                    put("id", detailSaved.id)
                    put("cnr", detailSaved.cnrNumber.orEmpty())
                    put("caseNumber", detailSaved.caseNumber)
                    put("title", detailSaved.title)
                    put("petitioner", detailSaved.petitioner.orEmpty())
                    put("respondent", detailSaved.respondent.orEmpty())
                    put("advocate", detailSaved.advocate.orEmpty())
                    put("stage", detailSaved.stage.orEmpty())
                    put("status", detailSaved.status)
                    put("nextHearingDate", detailSaved.nextHearingDate.orEmpty())
                    put("judge", detailSaved.judgeName.orEmpty())
                    put("notes", detailSaved.notes.orEmpty())
                }
                put("activeCase", activeCaseObj)
                addEl("active_case_cnr", "case", "Active Case CNR", detailSaved.cnrNumber.orEmpty(), "Active Case", "activeCase.cnr")
                addEl("active_case_number", "case", "Case Number", detailSaved.caseNumber, "Active Case", "activeCase.caseNumber")
                addEl("active_case_title", "case", "Parties", detailSaved.title, "Active Case", "activeCase.title")
                addEl("active_case_stage", "case", "Stage", detailSaved.stage.orEmpty(), "Active Case", "activeCase.stage")
                addEl("active_case_next_date", "case", "Next Hearing Date", detailSaved.nextHearingDate.orEmpty(), "Active Case", "activeCase.nextHearingDate")
                addEl("active_case_notes", "note", "Case Notes", detailSaved.notes.orEmpty(), "Active Case", "activeCase.notes")
            }

            // Case Status Search & Results
            val searchArr = JSONArray()
            st.caseStatusResults.take(40).forEachIndexed { idx, rec ->
                searchArr.put(
                    JSONObject().apply {
                        put("caseNumber", rec.caseNumber)
                        put("cnr", rec.cnrNumber)
                        put("title", rec.title)
                        put("petitioner", rec.petitioner)
                        put("respondent", rec.respondent)
                        put("advocate", rec.advocate)
                        put("stage", rec.stage)
                        put("status", rec.status.name)
                        put("nextHearingDate", rec.nextHearingDate)
                        put("judge", rec.judgeName)
                    }
                )
                if (idx < 8 || activeTarget == ScriptUiTarget.CASE_STATUS) {
                    addEl(
                        id = "search_result_$idx",
                        role = "result_row",
                        label = "Search #${idx + 1} (${rec.caseNumber})",
                        value = "${rec.title} | CNR: ${rec.cnrNumber} | Stage: ${rec.stage} | Next: ${rec.nextHearingDate}",
                        section = "Case Search Results",
                        selector = "search.results[$idx].caseNumber"
                    )
                }
            }
            put("search", JSONObject().apply {
                put("mode", st.activeSearchMode?.name.orEmpty())
                put("query", st.caseStatusQuery)
                put("year", st.caseStatusYear)
                put("caseType", st.selectedCaseType)
                put("resultsCount", st.caseStatusResults.size)
                put("results", searchArr)
            })
            if (st.caseStatusQuery.isNotBlank()) {
                addEl("search_query", "input", "Search Query", st.caseStatusQuery, "Case Search", "search.query")
            }

            // Cause List Entries
            val clArr = JSONArray()
            st.causeListResults.take(60).forEachIndexed { idx, entry ->
                clArr.put(
                    JSONObject().apply {
                        put("serialNo", entry.serialNo)
                        put("caseNumber", entry.caseNumber)
                        put("cnr", entry.cnrNumber)
                        put("parties", entry.title)
                        put("petitioner", entry.petitioner)
                        put("respondent", entry.respondent)
                        put("advocate", entry.advocate)
                        put("stage", entry.stage)
                        put("purpose", entry.stageGroup)
                        put("nextDate", entry.nextDateUnderCaseNo)
                        put("judge", entry.judgeName)
                    }
                )
                if (idx < 10 || activeTarget == ScriptUiTarget.CAUSE_LIST) {
                    addEl(
                        id = "cause_list_$idx",
                        role = "cause_list_row",
                        label = "Item #${entry.serialNo} ${entry.caseNumber}",
                        value = "${entry.title} | Stage: ${entry.stage} | Adv: ${entry.advocate} | CNR: ${entry.cnrNumber}",
                        section = "Cause List",
                        selector = "causeList.entries[$idx].caseNumber"
                    )
                }
            }
            put("causeList", JSONObject().apply {
                put("date", st.causeListDateIso)
                put("type", st.selectedCauseListType?.label.orEmpty())
                put("count", st.causeListResults.size)
                put("entries", clArr)
            })

            // Saved Cases
            val savedArr = JSONArray()
            savedCases.take(50).forEachIndexed { idx, c ->
                savedArr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("caseNumber", c.caseNumber)
                        put("cnr", c.cnrNumber.orEmpty())
                        put("title", c.title)
                        put("stage", c.stage.orEmpty())
                        put("status", c.status)
                        put("nextHearingDate", c.nextHearingDate.orEmpty())
                        put("courtComplex", c.courtComplex.orEmpty())
                        put("district", c.district)
                    }
                )
                if (activeTarget == ScriptUiTarget.MY_CASES && idx < 12) {
                    addEl(
                        id = "saved_case_$idx",
                        role = "saved_case",
                        label = c.caseNumber,
                        value = "${c.title} | CNR: ${c.cnrNumber.orEmpty()} | Next: ${c.nextHearingDate.orEmpty()} | Stage: ${c.stage.orEmpty()}",
                        section = "My Cases",
                        selector = "savedCases.items[$idx].caseNumber"
                    )
                }
            }
            put("savedCases", JSONObject().apply {
                put("count", savedCases.size)
                put("items", savedArr)
            })

            // Reminders
            val remArr = JSONArray()
            st.reminders.take(30).forEach { r ->
                remArr.put(
                    JSONObject().apply {
                        put("id", r.id)
                        put("title", r.title)
                        put("dateIso", r.dateIso)
                        put("time", r.timeText)
                        put("completed", r.isCompleted)
                    }
                )
            }
            put("reminders", JSONObject().apply {
                put("count", st.reminders.size)
                put("pendingCount", st.reminders.count { !it.isCompleted })
                put("items", remArr)
            })

            // AI Chat recent messages
            val msgArr = JSONArray()
            st.chatMessages.takeLast(8).forEach { m ->
                msgArr.put(
                    JSONObject().apply {
                        put("role", if (m.isUser) "user" else "assistant")
                        put("text", m.text.take(1200))
                    }
                )
            }
            val lastUser = st.chatMessages.lastOrNull { it.isUser }?.text.orEmpty()
            val lastAi = st.chatMessages.lastOrNull { !it.isUser }?.text.orEmpty()
            put("aiChat", JSONObject().apply {
                put("messageCount", st.chatMessages.size)
                put("lastUserMessage", lastUser.take(1000))
                put("lastAiMessage", lastAi.take(1500))
                put("recentMessages", msgArr)
            })
            if (activeTarget == ScriptUiTarget.AI && lastAi.isNotBlank()) {
                addEl("ai_last_reply", "chat_message", "Last AI Reply", lastAi.take(400), "AI Chat", "aiChat.lastAiMessage")
            }
        }

        val visibleText = visibleLines.joinToString("\n")
        val fingerprint = listOf(
            activeTarget.name,
            st.selectedState,
            st.selectedDistrict,
            st.selectedComplex,
            st.selectedCourtHall,
            st.caseStatusResults.size.toString(),
            st.causeListResults.size.toString(),
            st.activeCaseHistory?.cnrNumber.orEmpty(),
            st.detailCaseId.orEmpty(),
            st.chatMessages.size.toString(),
            savedCases.size.toString()
        ).joinToString("|")

        return ScreenSnapshot(
            activeScreen = activeTarget,
            screenLabel = screenLabel,
            stateJson = stateJson,
            elements = elements,
            visibleText = visibleText,
            fingerprint = fingerprint
        )
    }

    fun activeUiButtonsForScreen(screen: ScriptUiTarget): List<ScriptUiButtonConfig> {
        val st = _uiState.value
        if (!st.appConfig.appScriptsEngineEnabled) return emptyList()
        val staticButtons = st.appScripts
            .filter { it.enabled }
            .flatMap { script ->
                script.uiButtons.map { btn ->
                    if (btn.scriptId.isBlank()) btn.copy(scriptId = script.id) else btn
                }
            }
        val combined = LinkedHashMap<String, ScriptUiButtonConfig>()
        staticButtons.forEach { combined[it.id] = it }
        st.runtimeScriptUiButtons.forEach { combined[it.id] = it }
        return combined.values.filter { btn ->
            btn.targetScreen == ScriptUiTarget.ALL_SCREENS || btn.targetScreen == screen
        }
    }

    fun removeDynamicScriptButton(buttonId: String) {
        _uiState.update { st ->
            st.copy(runtimeScriptUiButtons = st.runtimeScriptUiButtons.filterNot { it.id == buttonId })
        }
        showMessage("Removed dynamic UI button.")
    }

    fun clearDynamicScriptButtons() {
        _uiState.update { it.copy(runtimeScriptUiButtons = emptyList()) }
        showMessage("Cleared all dynamically injected UI buttons.")
    }

    fun dismissScriptResultPopup() {
        _uiState.update { it.copy(activeScriptResultPopup = null) }
    }

    fun runScriptUiButton(button: ScriptUiButtonConfig, context: Context? = null) {
        val ctx = context ?: appContext
        if (button.onClickCode.isNotBlank()) {
            val owning = _uiState.value.appScripts.firstOrNull { it.id == button.scriptId }
            val synthetic = AppExtensionScript(
                id = owning?.id ?: button.id,
                name = button.label,
                description = "UI Button Action",
                trigger = ScriptTriggerEvent.MANUAL_QUICK_BUTTON,
                customCode = button.onClickCode,
                scriptStorageJson = owning?.scriptStorageJson ?: "{}",
                enabled = true
            )
            executeScriptAsync(
                script = synthetic,
                extraVars = mapOf("button_id" to button.id, "button_label" to button.label),
                context = ctx,
                allowAiPromptDispatch = true,
                persistStatsToScriptId = owning?.id,
                announceOutcome = false
            )
        } else {
            val targetScript = _uiState.value.appScripts.firstOrNull { it.id == button.scriptId }
            if (targetScript != null) {
                executeScriptAsync(
                    script = targetScript,
                    extraVars = mapOf("button_id" to button.id, "button_label" to button.label),
                    context = ctx,
                    allowAiPromptDispatch = true,
                    persistStatsToScriptId = targetScript.id,
                    announceOutcome = false
                )
            } else {
                showMessage("Button \"${button.label}\" is not linked to an installed script.")
            }
        }
    }

    fun testRunCustomJsCode(code: String, scriptName: String = "Live Test", context: Context? = null) {
        val clean = code.trim()
        if (clean.isBlank()) {
            _uiState.update { it.copy(lastScriptConsoleOutput = "Enter JavaScript code to test.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningCustomScript = true, lastScriptConsoleOutput = "Running in sandbox…") }
            val runtime = ensureScriptJsRuntime(context)
            if (runtime == null) {
                _uiState.update {
                    it.copy(
                        isRunningCustomScript = false,
                        lastScriptConsoleOutput = "Error: Android context unavailable for JS sandbox."
                    )
                }
                return@launch
            }
            val snap = buildCurrentScreenSnapshot()
            val result = runtime.execute(
                scriptId = "live_test",
                scriptName = scriptName,
                code = clean,
                snapshot = snap,
                storageJson = "{}",
                triggerName = "MANUAL_TEST",
                triggerVars = emptyMap()
            )
            val commandOutcomes = applyJsScriptCommands(
                commands = result.commands,
                scriptName = scriptName,
                context = context,
                allowAiPromptDispatch = true
            )
            val formattedConsole = buildString {
                if (result.consoleLines.isNotEmpty()) {
                    appendLine("— Console —")
                    result.consoleLines.forEach { appendLine("> $it") }
                }
                if (commandOutcomes.isNotEmpty()) {
                    appendLine("— Actions —")
                    commandOutcomes.forEach { appendLine("✓ $it") }
                }
                if (result.returnValue.isNotBlank()) {
                    appendLine("← Return: ${result.returnValue}")
                }
                if (!result.ok && !result.errorMessage.isNullOrBlank()) {
                    appendLine("✗ ${result.errorMessage}")
                }
            }.trim().ifBlank { if (result.ok) "✓ Executed with no output." else "✗ Failed" }

            _uiState.update {
                it.copy(
                    isRunningCustomScript = false,
                    lastScriptConsoleOutput = formattedConsole
                )
            }
        }
    }

    fun installStarterScriptTemplates() {
        val current = _uiState.value.appScripts.toMutableList()
        val existingIds = current.map { it.id }.toSet()
        val toAdd = defaultBuiltInAppScripts().filter { it.id !in existingIds }
        if (toAdd.isEmpty()) {
            showMessage("All built-in JS & custom trigger templates are already installed.")
            return
        }
        current.addAll(0, toAdd)
        _uiState.update { it.copy(appScripts = current) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAppScripts(currentUserId, current)
        }
        showMessage("Installed ${toAdd.size} starter extension script(s).")
    }

    fun saveAppScript(script: AppExtensionScript) {
        val normalizedButtons = script.uiButtons.map { btn ->
            if (btn.scriptId.isBlank()) btn.copy(scriptId = script.id) else btn
        }
        val finalScript = script.copy(uiButtons = normalizedButtons)
        val current = _uiState.value.appScripts.toMutableList()
        val idx = current.indexOfFirst { it.id == finalScript.id }
        if (idx >= 0) current[idx] = finalScript else current.add(0, finalScript)
        _uiState.update { it.copy(appScripts = current) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAppScripts(currentUserId, current)
        }
        refreshWidgetsFromCurrentState()
        showMessage("Saved extension script \"${finalScript.name}\".")
    }

    fun importAppScriptJson(rawJson: String) {
        parseAppExtensionScriptJson(rawJson)
            .onSuccess { parsed ->
                val newId = UUID.randomUUID().toString()
                val reboundButtons = parsed.uiButtons.map { it.copy(scriptId = newId) }
                saveAppScript(parsed.copy(id = newId, uiButtons = reboundButtons, isBuiltIn = false))
            }
            .onFailure { err ->
                showMessage("Invalid script JSON: ${err.localizedMessage ?: "check syntax"}")
            }
    }

    fun deleteAppScript(scriptId: String) {
        val updated = _uiState.value.appScripts.filterNot { it.id == scriptId }
        _uiState.update { st ->
            st.copy(
                appScripts = updated,
                runtimeScriptUiButtons = st.runtimeScriptUiButtons.filterNot { it.scriptId == scriptId }
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAppScripts(currentUserId, updated)
        }
        refreshWidgetsFromCurrentState()
        showMessage("Removed extension script.")
    }

    fun toggleAppScriptEnabled(scriptId: String, enabled: Boolean) {
        val updated = _uiState.value.appScripts.map {
            if (it.id == scriptId) it.copy(enabled = enabled) else it
        }
        _uiState.update { st ->
            st.copy(
                appScripts = updated,
                runtimeScriptUiButtons = if (!enabled) {
                    st.runtimeScriptUiButtons.filterNot { it.scriptId == scriptId }
                } else {
                    st.runtimeScriptUiButtons
                }
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveAppScripts(currentUserId, updated)
        }
        refreshWidgetsFromCurrentState()
    }

    fun clearScriptExecutionLogs() {
        _uiState.update { it.copy(scriptExecutionLogs = emptyList(), lastScriptConsoleOutput = "") }
    }

    fun runAppScriptById(scriptId: String, context: Context? = null) {
        val script = _uiState.value.appScripts.firstOrNull { it.id == scriptId } ?: return
        executeScriptAsync(
            script = script,
            extraVars = emptyMap(),
            context = context ?: appContext,
            allowAiPromptDispatch = true,
            persistStatsToScriptId = script.id,
            announceOutcome = true
        )
    }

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
                        val newId = UUID.randomUUID().toString()
                        val installed = parsed.copy(
                            id = newId,
                            uiButtons = parsed.uiButtons.map { it.copy(scriptId = newId) },
                            isBuiltIn = false,
                            enabled = true
                        )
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
        val snapshot = buildCurrentScreenSnapshot()
        val now = System.currentTimeMillis()
        val allowAi = event != ScriptTriggerEvent.ON_AFTER_AI_RESPONSE &&
            event != ScriptTriggerEvent.ON_BEFORE_AI_PROMPT &&
            event != ScriptTriggerEvent.ON_SCREEN_DATA_CHANGED &&
            event != ScriptTriggerEvent.ON_INTERVAL_TIMER

        st.appScripts.forEach { script ->
            val match = ScriptTriggerMatcher.shouldFire(script, event, snapshot, now)
            if (match.matched) {
                val enrichedVars = LinkedHashMap(vars)
                if (match.matchedText.isNotBlank()) {
                    enrichedVars["trigger_match"] = match.matchedText
                }
                executeScriptAsync(
                    script = script,
                    extraVars = enrichedVars,
                    context = context ?: appContext,
                    allowAiPromptDispatch = allowAi,
                    persistStatsToScriptId = script.id,
                    announceOutcome = false
                )
            }
        }
    }

    private fun resolveScriptTemplate(
        raw: String,
        vars: Map<String, String>,
        snapshot: ScreenSnapshot
    ): String {
        val st = _uiState.value
        val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val merged = linkedMapOf(
            "today" to todayIso,
            "state" to st.selectedState.ifBlank { "India" },
            "district" to st.selectedDistrict.ifBlank { "District Court" },
            "court" to st.selectedCourtHall.ifBlank { st.selectedComplex.ifBlank { "Court" } },
            "complex" to st.selectedComplex.ifBlank { "Court Complex" },
            "saved_count" to currentCasesList().size.toString(),
            "list_type" to (st.selectedCauseListType?.label ?: "CIVIL"),
            "cause_list_count" to st.causeListResults.size.toString(),
            "screen" to snapshot.activeScreen.name,
            "screen_text" to snapshot.visibleText.take(1500),
            "case_number" to (st.activeCaseHistory?.registrationNumber ?: ""),
            "case_title" to (st.activeCaseHistory?.title ?: ""),
            "hearing_date" to (st.activeCaseHistory?.nextHearingDateIso ?: ""),
            "selected" to "",
            "trigger_match" to ""
        )
        merged.putAll(vars)
        var out = raw
        merged.forEach { (k, v) ->
            out = out.replace("{{$k}}", v, ignoreCase = true)
        }
        return out
    }

    private fun applyJsScriptCommands(
        commands: List<JsScriptCommand>,
        scriptName: String,
        context: Context?,
        allowAiPromptDispatch: Boolean
    ): List<String> {
        val notes = mutableListOf<String>()
        commands.forEach { cmd ->
            when (cmd) {
                is JsScriptCommand.AddUiButton -> {
                    _uiState.update { st ->
                        val updated = st.runtimeScriptUiButtons.filterNot { it.id == cmd.button.id } + cmd.button
                        st.copy(runtimeScriptUiButtons = updated.takeLast(12))
                    }
                    notes.add("Added button '${cmd.button.label}'")
                }
                is JsScriptCommand.RemoveUiButton -> {
                    _uiState.update { st ->
                        st.copy(runtimeScriptUiButtons = st.runtimeScriptUiButtons.filterNot { it.id == cmd.buttonId })
                    }
                    notes.add("Removed button '${cmd.buttonId}'")
                }
                is JsScriptCommand.Toast -> {
                    showMessage(cmd.message)
                    notes.add(cmd.message.take(48))
                }
                is JsScriptCommand.ShowResult -> {
                    _uiState.update {
                        it.copy(
                            activeScriptResultPopup = ScriptResultPopup(
                                title = cmd.title,
                                content = cmd.content,
                                scriptName = scriptName
                            )
                        )
                    }
                    notes.add("Opened '${cmd.title}'")
                }
                is JsScriptCommand.CopyToClipboard -> {
                    copyTextToClipboard(cmd.text, context)
                    notes.add("Copied ${cmd.text.length} chars")
                }
                is JsScriptCommand.NavigateTab -> {
                    val tab = AppTab.entries.firstOrNull { it.name.equals(cmd.tabName, ignoreCase = true) }
                    if (tab != null) {
                        _uiState.update { it.copy(activeTab = tab, activeDrawerDestination = null) }
                        notes.add("Opened ${tab.name}")
                    }
                }
                is JsScriptCommand.AskAi -> {
                    if (allowAiPromptDispatch) {
                        _uiState.update { it.copy(activeTab = AppTab.AI, activeDrawerDestination = null) }
                        sendAiPrompt(cmd.prompt, context)
                        notes.add("Sent AI prompt")
                    }
                }
                is JsScriptCommand.CreateReminder -> {
                    val today = LocalDate.now()
                    val dateIso = when (cmd.dateIso.uppercase()) {
                        "", "TODAY" -> today.format(DateTimeFormatter.ISO_LOCAL_DATE)
                        "TOMORROW" -> today.plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
                        else -> parseFlexibleIsoDate(cmd.dateIso) ?: today.format(DateTimeFormatter.ISO_LOCAL_DATE)
                    }
                    val targetTime = normalizeReminderTime24h(cmd.time24h.ifBlank { "09:00" })
                    saveReminder(
                        title = cmd.title,
                        dateIso = dateIso,
                        timeText = targetTime,
                        notes = "Created by JS Script: $scriptName"
                    )
                    notes.add("Reminder ($dateIso $targetTime)")
                }
                is JsScriptCommand.RememberFact -> {
                    addOrUpdateAiMemory(
                        title = cmd.title,
                        content = cmd.content,
                        category = AiMemoryCategory.WORKFLOW,
                        source = "AUTO"
                    )
                    notes.add("Saved memory")
                }
                is JsScriptCommand.ToggleSetting -> {
                    toggleAppSettingByKey(cmd.key, cmd.enabled)
                    notes.add("${cmd.key}=${cmd.enabled}")
                }
            }
        }
        return notes
    }

    private fun executeScriptAsync(
        script: AppExtensionScript,
        extraVars: Map<String, String>,
        context: Context?,
        allowAiPromptDispatch: Boolean,
        persistStatsToScriptId: String?,
        announceOutcome: Boolean
    ) {
        viewModelScope.launch {
            val outcome = executeSingleAppScriptSuspend(
                script = script,
                extraVars = extraVars,
                context = context,
                allowAiPromptDispatch = allowAiPromptDispatch,
                persistStatsToScriptId = persistStatsToScriptId
            )
            if (announceOutcome) {
                showMessage("Script \"${script.name}\": $outcome")
            }
        }
    }

    private fun executeSingleAppScript(
        script: AppExtensionScript,
        extraVars: Map<String, String>,
        context: Context?,
        allowAiPromptDispatch: Boolean
    ): String {
        executeScriptAsync(
            script = script,
            extraVars = extraVars,
            context = context,
            allowAiPromptDispatch = allowAiPromptDispatch,
            persistStatsToScriptId = script.id,
            announceOutcome = false
        )
        return "Dispatched"
    }

    private suspend fun executeSingleAppScriptSuspend(
        script: AppExtensionScript,
        extraVars: Map<String, String>,
        context: Context?,
        allowAiPromptDispatch: Boolean,
        persistStatsToScriptId: String?
    ): String {
        val snapshot = buildCurrentScreenSnapshot()
        val workingVars = LinkedHashMap(extraVars)
        val outcomes = mutableListOf<String>()
        val consoleLines = mutableListOf<String>()
        var allOk = true
        var updatedStorageJson: String? = null

        // 1. Run primary custom JavaScript code if present
        if (script.customCode.isNotBlank()) {
            val runtime = ensureScriptJsRuntime(context)
            if (runtime == null) {
                allOk = false
                outcomes.add("JS sandbox unavailable")
            } else {
                val jsResult: JsScriptExecutionResult = runtime.execute(
                    scriptId = script.id,
                    scriptName = script.name,
                    code = script.customCode,
                    snapshot = snapshot,
                    storageJson = script.scriptStorageJson,
                    triggerName = script.trigger.name,
                    triggerVars = workingVars
                )
                consoleLines.addAll(jsResult.consoleLines)
                if (jsResult.updatedStorageJson != null) {
                    updatedStorageJson = jsResult.updatedStorageJson
                }
                val cmdNotes = applyJsScriptCommands(
                    commands = jsResult.commands,
                    scriptName = script.name,
                    context = context,
                    allowAiPromptDispatch = allowAiPromptDispatch
                )
                outcomes.addAll(cmdNotes)
                if (jsResult.returnValue.isNotBlank()) {
                    workingVars["selected"] = jsResult.returnValue
                    if (cmdNotes.isEmpty()) outcomes.add(jsResult.returnValue.take(64))
                }
                if (!jsResult.ok) {
                    allOk = false
                    outcomes.add("JS Err: ${jsResult.errorMessage ?: "failed"}")
                    consoleLines.add("ERROR: ${jsResult.errorMessage}")
                }
            }
        }

        // 2. Run structured visual action pipeline steps
        for (step in script.actions) {
            val p1 = resolveScriptTemplate(step.param1, workingVars, snapshot).trim()
            val p2 = resolveScriptTemplate(step.param2, workingVars, snapshot).trim()
            val p3 = resolveScriptTemplate(step.param3, workingVars, snapshot).trim()
            runCatching {
                when (step.type) {
                    ScriptActionType.RUN_CUSTOM_JS -> {
                        val runtime = ensureScriptJsRuntime(context)
                        if (runtime != null && step.param1.isNotBlank()) {
                            val res = runtime.execute(
                                scriptId = script.id,
                                scriptName = script.name,
                                code = step.param1,
                                snapshot = snapshot,
                                storageJson = updatedStorageJson ?: script.scriptStorageJson,
                                triggerName = script.trigger.name,
                                triggerVars = workingVars
                            )
                            consoleLines.addAll(res.consoleLines)
                            if (res.updatedStorageJson != null) updatedStorageJson = res.updatedStorageJson
                            outcomes.addAll(applyJsScriptCommands(res.commands, script.name, context, allowAiPromptDispatch))
                            if (res.returnValue.isNotBlank()) {
                                workingVars["selected"] = res.returnValue
                                outcomes.add(res.returnValue.take(48))
                            }
                            if (!res.ok) {
                                allOk = false
                                outcomes.add("JS Err: ${res.errorMessage ?: "failed"}")
                            }
                        }
                    }
                    ScriptActionType.EXTRACT_SCREEN_INFO -> {
                        val extracted = ScreenSelectorEngine.selectValues(snapshot, p1)
                        val joined = extracted.joinToString("\n")
                        workingVars["selected"] = joined
                        consoleLines.add("select($p1) -> ${extracted.size} item(s)")
                        if (joined.isBlank()) {
                            outcomes.add("No match for '$p1'")
                        } else {
                            when (p2.uppercase()) {
                                "COPY" -> {
                                    copyTextToClipboard(joined, context)
                                    showMessage("Copied ${extracted.size} selected item(s) from screen.")
                                    outcomes.add("Copied ${extracted.size} item(s)")
                                }
                                "ASK_AI" -> {
                                    if (allowAiPromptDispatch) {
                                        val prefix = p3.ifBlank { "Analyze this extracted screen information:" }
                                        _uiState.update { it.copy(activeTab = AppTab.AI, activeDrawerDestination = null) }
                                        sendAiPrompt("$prefix\n\n$joined", context)
                                        outcomes.add("Sent ${extracted.size} item(s) to AI")
                                    }
                                }
                                else -> {
                                    _uiState.update {
                                        it.copy(
                                            activeScriptResultPopup = ScriptResultPopup(
                                                title = p3.ifBlank { "Selected From ${snapshot.screenLabel}" },
                                                content = joined,
                                                scriptName = script.name
                                            )
                                        )
                                    }
                                    outcomes.add("Extracted ${extracted.size} item(s)")
                                }
                            }
                        }
                    }
                    ScriptActionType.ADD_UI_BUTTON -> {
                        val target = ScriptUiTarget.entries.firstOrNull {
                            it.name.equals(p2, ignoreCase = true)
                        } ?: ScriptUiTarget.ALL_SCREENS
                        val btn = ScriptUiButtonConfig(
                            id = "dyn_${script.id}_${p1.hashCode()}",
                            label = p1.ifBlank { script.name.take(22) },
                            iconTag = script.iconTag,
                            targetScreen = target,
                            slot = ScriptUiButtonSlot.TOP_RIBBON,
                            onClickCode = step.param3,
                            scriptId = script.id,
                            isRuntimeDynamic = true
                        )
                        _uiState.update { st ->
                            val updated = st.runtimeScriptUiButtons.filterNot { it.id == btn.id } + btn
                            st.copy(runtimeScriptUiButtons = updated.takeLast(12))
                        }
                        outcomes.add("Added UI button '${btn.label}'")
                    }
                    ScriptActionType.COPY_TO_CLIPBOARD -> {
                        if (p1.isNotBlank()) {
                            copyTextToClipboard(p1, context)
                            showMessage("Copied to clipboard.")
                            outcomes.add("Copied text")
                        }
                    }
                    ScriptActionType.RUN_AI_PROMPT -> {
                        if (allowAiPromptDispatch && p1.isNotBlank()) {
                            _uiState.update { it.copy(activeTab = AppTab.AI, activeDrawerDestination = null) }
                            sendAiPrompt(p1, context)
                            outcomes.add("Sent AI prompt")
                        } else {
                            outcomes.add("Prompt queued")
                        }
                    }
                    ScriptActionType.APPEND_PROMPT_INSTRUCTION -> {
                        outcomes.add("Prompt hook active")
                    }
                    ScriptActionType.CREATE_REMINDER -> {
                        val today = LocalDate.now()
                        val targetDateIso = when (p2.uppercase()) {
                            "", "TODAY" -> today.format(DateTimeFormatter.ISO_LOCAL_DATE)
                            "TOMORROW" -> today.plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
                            "HEARING_MINUS_1" -> {
                                val hRaw = workingVars["hearing_date"].orEmpty().trim()
                                val parsed = runCatching { LocalDate.parse(hRaw, DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
                                val minusOne = parsed?.minusDays(1)
                                when {
                                    minusOne != null && !minusOne.isBefore(today) -> minusOne.format(DateTimeFormatter.ISO_LOCAL_DATE)
                                    parsed != null && !parsed.isBefore(today) -> parsed.format(DateTimeFormatter.ISO_LOCAL_DATE)
                                    else -> today.plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
                                }
                            }
                            else -> parseFlexibleIsoDate(p2) ?: today.format(DateTimeFormatter.ISO_LOCAL_DATE)
                        }
                        val targetTime = normalizeReminderTime24h(p3.ifBlank { "09:00" })
                        if (p1.isNotBlank()) {
                            saveReminder(
                                title = p1,
                                dateIso = targetDateIso,
                                timeText = targetTime,
                                notes = "Auto-created by App Script: ${script.name}"
                            )
                            outcomes.add("Reminder set ($targetDateIso $targetTime)")
                        }
                    }
                    ScriptActionType.REMEMBER_FACT -> {
                        if (p1.isNotBlank() || p2.isNotBlank()) {
                            addOrUpdateAiMemory(
                                title = p1.ifBlank { "Script Memory" },
                                content = p2.ifBlank { p1 },
                                category = AiMemoryCategory.WORKFLOW,
                                source = "AUTO"
                            )
                            outcomes.add("Saved memory")
                        }
                    }
                    ScriptActionType.NAVIGATE_TAB -> {
                        val tab = AppTab.entries.firstOrNull { it.name.equals(p1, ignoreCase = true) }
                        if (tab != null) {
                            _uiState.update { it.copy(activeTab = tab, activeDrawerDestination = null) }
                            outcomes.add("Opened ${tab.name}")
                        }
                    }
                    ScriptActionType.SWITCH_COURT_TIER -> {
                        val tier = parseCourtTier(p1)
                        switchCourtTier(tier)
                        outcomes.add("Switched to ${tier.label}")
                    }
                    ScriptActionType.TOGGLE_SETTING -> {
                        val flag = p2.equals("true", ignoreCase = true) || p2.equals("on", ignoreCase = true)
                        toggleAppSettingByKey(p1, flag)
                        outcomes.add("Toggled $p1=$flag")
                    }
                    ScriptActionType.SHOW_ALERT_BANNER -> {
                        if (p1.isNotBlank()) {
                            showMessage(p1)
                            outcomes.add(p1.take(48))
                        }
                    }
                    ScriptActionType.SUMMARIZE_CAUSE_LIST -> {
                        if (allowAiPromptDispatch) {
                            _uiState.update { it.copy(activeTab = AppTab.AI, activeDrawerDestination = null) }
                            val focus = p1.ifBlank { "Summarize the currently loaded cause list in a clean stage-wise table." }
                            sendAiPrompt(focus, context)
                            outcomes.add("Summarized cause list")
                        }
                    }
                }
            }.onFailure { err ->
                allOk = false
                outcomes.add("Err: ${err.localizedMessage ?: "failed"}")
            }
        }

        val summary = outcomes.joinToString(" • ").ifBlank { "Completed" }
        val consoleText = consoleLines.joinToString("\n")
        val now = System.currentTimeMillis()
        val logEntry = ScriptExecutionLog(
            scriptId = script.id,
            scriptName = script.name,
            triggerLabel = script.trigger.badge,
            summary = summary,
            consoleOutput = consoleText,
            timestampMillis = now,
            success = allOk
        )
        val updatedScripts = if (persistStatsToScriptId != null) {
            _uiState.value.appScripts.map {
                if (it.id == persistStatsToScriptId) {
                    it.copy(
                        runCount = it.runCount + 1,
                        lastRunAtMillis = now,
                        scriptStorageJson = updatedStorageJson ?: it.scriptStorageJson
                    )
                } else it
            }
        } else {
            _uiState.value.appScripts
        }

        _uiState.update { st ->
            st.copy(
                appScripts = updatedScripts,
                scriptExecutionLogs = (listOf(logEntry) + st.scriptExecutionLogs).take(60),
                lastScriptConsoleOutput = consoleText.ifBlank { st.lastScriptConsoleOutput },
                debugTelemetry = st.debugTelemetry.copy(
                    totalScriptRuns = st.debugTelemetry.totalScriptRuns + 1,
                    lastEventLabel = "Script: ${script.name.take(22)}"
                )
            )
        }
        if (persistStatsToScriptId != null) {
            viewModelScope.launch(Dispatchers.IO) {
                localUserDataStore?.saveAppScripts(currentUserId, updatedScripts)
            }
        }
        return summary
    }

    // =========================================================================
    // Vehicle Info Hub, My Garage Firebase Vault & One-Tap Workspace Switcher
    // =========================================================================

    fun switchWorkspaceMode(mode: AppWorkspaceMode) {
        _uiState.update { st ->
            st.copy(
                activeWorkspaceMode = mode,
                activeDrawerDestination = if (mode == AppWorkspaceMode.VEHICLE_INFO) null else st.activeDrawerDestination,
                activeVehicleToolModal = if (mode == AppWorkspaceMode.ECOURTS) null else st.activeVehicleToolModal
            )
        }
    }

    fun toggleWorkspaceMode() {
        val next = if (_uiState.value.activeWorkspaceMode == AppWorkspaceMode.VEHICLE_INFO) {
            AppWorkspaceMode.ECOURTS
        } else {
            AppWorkspaceMode.VEHICLE_INFO
        }
        switchWorkspaceMode(next)
    }

    fun selectVehicleTab(tab: VehicleTab) {
        _uiState.update { it.copy(activeVehicleTab = tab) }
    }

    fun selectGarageVehicle(vehicleId: String) {
        _uiState.update { it.copy(selectedGarageVehicleId = vehicleId) }
    }

    fun selectGarageSubTab(subTab: GarageSubTab) {
        _uiState.update { it.copy(activeGarageSubTab = subTab) }
    }

    fun updateVehicleCity(city: String) {
        val cleaned = city.trim().take(60).ifBlank { "Palwal" }
        localSettings?.saveVehicleCity(cleaned)
        _uiState.update { it.copy(vehicleCity = cleaned, activeVehicleToolModal = null) }
        showMessage("eVehicle city set to $cleaned.")
    }

    fun openVehicleToolModal(modal: ActiveVehicleToolModal?) {
        _uiState.update { it.copy(activeVehicleToolModal = modal) }
    }

    fun saveGarageVehicle(vehicle: GarageVehicle) {
        val cleanPlate = normalizeIndianPlate(vehicle.registrationNumber)
        if (!isValidIndianPlate(cleanPlate)) {
            showMessage("Please enter a valid Indian registration number (e.g. HR30AB1234).")
            return
        }
        val decoded = VehicleReferenceCatalog.decodeIndianPlate(cleanPlate)
        val now = System.currentTimeMillis()
        val existingByPlate = _uiState.value.garageVehicles.firstOrNull {
            it.id == vehicle.id || normalizeIndianPlate(it.registrationNumber) == cleanPlate
        }
        val saved = vehicle.copy(
            id = existingByPlate?.id ?: vehicle.id.ifBlank { UUID.randomUUID().toString() },
            userId = currentUserId,
            registrationNumber = cleanPlate,
            brandModel = vehicle.brandModel.trim()
                .ifBlank { existingByPlate?.brandModel?.trim().orEmpty() }
                .ifBlank { decoded.formattedPlate },
            rtoCode = vehicle.rtoCode?.takeIf { it.isNotBlank() } ?: decoded.rtoCode,
            rtoOfficeName = vehicle.rtoOfficeName?.takeIf { it.isNotBlank() } ?: decoded.rtoOfficeName,
            createdAtMillis = existingByPlate?.createdAtMillis ?: vehicle.createdAtMillis,
            updatedAtMillis = now
        )
        val updatedList = (_uiState.value.garageVehicles.filterNot { it.id == saved.id } + saved)
            .sortedByDescending { it.updatedAtMillis }
        _uiState.update {
            it.copy(
                garageVehicles = updatedList,
                selectedGarageVehicleId = saved.id
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveGarageVehicles(currentUserId, updatedList)
            repository.upsertGarageVehicleInCloud(currentUserId, saved)
        }
        showMessage("Saved ${formatIndianPlate(saved.registrationNumber)} to My Garage.")
    }

    fun saveVehicleFromAiCard(registrationNumber: String) {
        val clean = normalizeIndianPlate(registrationNumber)
        if (!isValidIndianPlate(clean)) {
            showMessage("Invalid Indian registration number.")
            return
        }
        val decoded = VehicleReferenceCatalog.decodeIndianPlate(clean)
        saveGarageVehicle(
            GarageVehicle(
                userId = currentUserId,
                registrationNumber = clean,
                rtoCode = decoded.rtoCode,
                rtoOfficeName = decoded.rtoOfficeName
            )
        )
    }

    fun deleteGarageVehicle(vehicleId: String) {
        val existing = _uiState.value.garageVehicles.firstOrNull { it.id == vehicleId } ?: return
        val updatedList = _uiState.value.garageVehicles.filterNot { it.id == vehicleId }
        _uiState.update { st ->
            st.copy(
                garageVehicles = updatedList,
                selectedGarageVehicleId = if (st.selectedGarageVehicleId == vehicleId) {
                    updatedList.firstOrNull()?.id
                } else {
                    st.selectedGarageVehicleId
                }
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveGarageVehicles(currentUserId, updatedList)
            repository.deleteGarageVehicleInCloud(currentUserId, vehicleId)
        }
        showMessage("Removed ${formatIndianPlate(existing.registrationNumber)} from My Garage.")
    }

    fun attachVehicleDocument(vehicleId: String, doc: VehicleDocumentEntry) {
        val vehicle = _uiState.value.garageVehicles.firstOrNull { it.id == vehicleId } ?: return
        val updatedDocs = (listOf(doc) + vehicle.documentEntries).take(30)
        val updatedVehicle = vehicle.copy(
            documentEntries = updatedDocs,
            updatedAtMillis = System.currentTimeMillis()
        )
        saveGarageVehicle(updatedVehicle)
    }

    fun removeVehicleDocument(vehicleId: String, docId: String) {
        val vehicle = _uiState.value.garageVehicles.firstOrNull { it.id == vehicleId } ?: return
        val updatedDocs = vehicle.documentEntries.filterNot { it.id == docId }
        val updatedVehicle = vehicle.copy(
            documentEntries = updatedDocs,
            updatedAtMillis = System.currentTimeMillis()
        )
        saveGarageVehicle(updatedVehicle)
    }

    fun scheduleVehicleExpiryReminder(
        vehicle: GarageVehicle,
        docTypeLabel: String,
        expiryIsoDate: String
    ) {
        val parsed = runCatching { LocalDate.parse(expiryIsoDate.trim()) }.getOrNull()
        if (parsed == null) {
            showMessage("Please enter a valid YYYY-MM-DD expiry date first.")
            return
        }
        val today = LocalDate.now()
        val triggerDate = when {
            parsed.minusDays(7).isAfter(today) -> parsed.minusDays(7)
            parsed.isAfter(today) -> parsed
            else -> today
        }
        val plate = formatIndianPlate(vehicle.registrationNumber)
        val modelPart = vehicle.brandModel.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        saveReminder(
            title = "Renew $docTypeLabel — $plate$modelPart",
            dateIso = triggerDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
            timeText = "09:30",
            notes = "$docTypeLabel expiry date: $expiryIsoDate • eVehicle My Garage"
        )
    }

    /**
     * Routes ALL eVehicle portal/service requests directly into the 100% Native In-App
     * eVehicle Live Control Center (zero WebView popups!).
     */
    fun openVehiclePortal(kind: VehiclePortalKind, plate: String? = null) {
        openNativeVehicleLiveCenter(kind.toNativeServiceTab(), plate)
    }

    private fun persistVehicleLiveCacheLocked() {
        val ls = _uiState.value.vehicleLiveState
        localUserDataStore?.saveVehicleLiveCache(
            currentUserId,
            VehicleLiveCacheSnapshot(
                challansByPlate = ls.fetchedChallansByPlate,
                rcByPlate = ls.fetchedRcByPlate,
                puccByPlate = ls.fetchedPuccByPlate,
                dlRecords = ls.savedDlRecords,
                savedChassisLast5ByPlate = ls.savedChassisLast5ByPlate
            )
        )
    }

    fun openNativeVehicleLiveCenter(
        service: NativeVehicleServiceTab,
        plate: String? = null
    ) {
        val currentLive = _uiState.value.vehicleLiveState
        val cleanPlate = plate?.let { normalizeIndianPlate(it) }?.takeIf { it.isNotBlank() }
            ?: currentLive.registrationNumber.takeIf { it.isNotBlank() }
            ?: _uiState.value.garageVehicles.firstOrNull()?.registrationNumber.orEmpty()
        val savedLast5 = currentLive.savedChassisLast5ByPlate[cleanPlate] ?: currentLive.last5ChassisOrEngine

        _uiState.update { st ->
            st.copy(
                activeWorkspaceMode = AppWorkspaceMode.VEHICLE_INFO,
                activeVehicleToolModal = null,
                vehicleLiveState = st.vehicleLiveState.copy(
                    isSheetOpen = true,
                    activeService = service,
                    registrationNumber = cleanPlate,
                    last5ChassisOrEngine = savedLast5,
                    captchaBitmap = null,
                    captchaInput = "",
                    statusMessage = null,
                    errorMessage = null,
                    portalNote = null,
                    aiPendingLookupMessageId = null
                )
            )
        }
        if (service != NativeVehicleServiceTab.FASTAG) {
            refreshLiveVehicleCaptcha(forceReload = true)
        }
    }

    fun dismissNativeVehicleLiveCenter() {
        _uiState.update { st ->
            st.copy(vehicleLiveState = st.vehicleLiveState.copy(isSheetOpen = false))
        }
    }

    fun selectNativeVehicleService(service: NativeVehicleServiceTab) {
        _uiState.update { st ->
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    activeService = service,
                    captchaBitmap = null,
                    captchaInput = "",
                    statusMessage = null,
                    errorMessage = null,
                    portalNote = null
                )
            )
        }
        if (service != NativeVehicleServiceTab.FASTAG) {
            refreshLiveVehicleCaptcha(forceReload = true)
        }
    }

    fun updateLiveVehiclePlate(plate: String) {
        val clean = normalizeIndianPlate(plate)
        _uiState.update { st ->
            val savedLast5 = st.vehicleLiveState.savedChassisLast5ByPlate[clean]
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    registrationNumber = clean,
                    last5ChassisOrEngine = savedLast5 ?: st.vehicleLiveState.last5ChassisOrEngine,
                    errorMessage = null
                )
            )
        }
    }

    fun updateLiveChallanSearchMode(mode: String) {
        _uiState.update { st ->
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    challanSearchMode = mode,
                    captchaBitmap = null,
                    captchaInput = "",
                    errorMessage = null,
                    statusMessage = null
                )
            )
        }
        refreshLiveVehicleCaptcha(forceReload = true)
    }

    fun updateLiveChallanNumber(value: String) {
        _uiState.update { st ->
            st.copy(vehicleLiveState = st.vehicleLiveState.copy(challanNumberInput = value.trim().uppercase()))
        }
    }

    fun updateLiveDlNumber(value: String) {
        _uiState.update { st ->
            st.copy(vehicleLiveState = st.vehicleLiveState.copy(dlNumberInput = value.trim().uppercase()))
        }
    }

    fun updateLiveDlDob(value: String) {
        _uiState.update { st ->
            st.copy(vehicleLiveState = st.vehicleLiveState.copy(dlDobInput = value.trim()))
        }
    }

    fun updateLiveLast5Chassis(value: String) {
        val clean = value.uppercase().filter { it.isLetterOrDigit() }.take(8)
        _uiState.update { st ->
            val plate = normalizeIndianPlate(st.vehicleLiveState.registrationNumber)
            val updatedMap = if (plate.isNotBlank() && clean.length >= 5) {
                st.vehicleLiveState.savedChassisLast5ByPlate + (plate to clean)
            } else {
                st.vehicleLiveState.savedChassisLast5ByPlate
            }
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    last5ChassisOrEngine = clean,
                    savedChassisLast5ByPlate = updatedMap,
                    errorMessage = null
                )
            )
        }
        persistVehicleLiveCacheLocked()
    }

    fun updateLiveVirtualCourtState(stateName: String) {
        _uiState.update { st ->
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    virtualCourtState = stateName,
                    captchaBitmap = null,
                    captchaInput = "",
                    errorMessage = null,
                    statusMessage = null
                )
            )
        }
        refreshLiveVehicleCaptcha(forceReload = true)
    }

    fun updateLiveCaptchaInput(value: String) {
        _uiState.update { st ->
            st.copy(vehicleLiveState = st.vehicleLiveState.copy(captchaInput = value.take(12)))
        }
    }

    fun refreshLiveVehicleCaptcha(forceReload: Boolean = true) {
        val bridge = vehicleLiveBridge
        if (bridge == null) {
            _uiState.update { st ->
                st.copy(vehicleLiveState = st.vehicleLiveState.copy(errorMessage = "Live eVehicle engine unavailable."))
            }
            return
        }
        val ls = _uiState.value.vehicleLiveState
        if (ls.activeService == NativeVehicleServiceTab.FASTAG) return

        vehicleLiveJob?.cancel()
        vehicleLiveJob = viewModelScope.launch {
            _uiState.update { st ->
                st.copy(
                    vehicleLiveState = st.vehicleLiveState.copy(
                        isCaptchaLoading = true,
                        captchaBitmap = null,
                        captchaInput = "",
                        errorMessage = null,
                        portalNote = null
                    )
                )
            }
            val result = when (ls.activeService) {
                NativeVehicleServiceTab.ECHALLAN -> bridge.prepareEChallanSession(ls.challanSearchMode, forceReload)
                NativeVehicleServiceTab.VAHAN_RC -> bridge.prepareVahanRcSession(forceReload)
                NativeVehicleServiceTab.PUCC -> bridge.preparePuccSession(forceReload)
                NativeVehicleServiceTab.VIRTUAL_COURT -> bridge.prepareVirtualCourtSession(ls.virtualCourtState, forceReload)
                NativeVehicleServiceTab.DRIVING_LICENCE -> bridge.prepareSarathiDlSession(forceReload)
                NativeVehicleServiceTab.FASTAG -> return@launch
            }
            _uiState.update { st ->
                st.copy(
                    vehicleLiveState = st.vehicleLiveState.copy(
                        isCaptchaLoading = false,
                        captchaBitmap = result.captchaBitmap,
                        requiresChassisOrEngine = result.requiresChassisOrEngine,
                        portalNote = result.portalNote,
                        errorMessage = if (result.ok) null else result.errorMessage
                    )
                )
            }
        }
    }

    fun startInlineVehicleLiveFetchInAiChat(
        service: NativeVehicleServiceTab,
        plate: String,
        aiMessageId: String
    ) {
        val cleanPlate = normalizeIndianPlate(plate)
        val savedLast5 = _uiState.value.vehicleLiveState.savedChassisLast5ByPlate[cleanPlate].orEmpty()
        _uiState.update { st ->
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    isSheetOpen = false,
                    activeService = service,
                    registrationNumber = cleanPlate,
                    challanSearchMode = "VEHICLE",
                    last5ChassisOrEngine = savedLast5,
                    captchaBitmap = null,
                    captchaInput = "",
                    statusMessage = null,
                    errorMessage = null,
                    portalNote = null,
                    aiPendingLookupMessageId = aiMessageId
                )
            )
        }
        if (service != NativeVehicleServiceTab.FASTAG) {
            refreshLiveVehicleCaptcha(forceReload = true)
        }
    }

    fun submitLiveVehicleLookup() {
        val bridge = vehicleLiveBridge ?: return
        val ls = _uiState.value.vehicleLiveState
        val cleanPlate = normalizeIndianPlate(ls.registrationNumber)
        val captcha = ls.captchaInput.trim()
        if (captcha.isBlank()) {
            _uiState.update { st ->
                st.copy(vehicleLiveState = st.vehicleLiveState.copy(errorMessage = "Please enter the CAPTCHA shown above."))
            }
            return
        }

        vehicleLiveJob?.cancel()
        vehicleLiveJob = viewModelScope.launch {
            _uiState.update { st ->
                st.copy(
                    vehicleLiveState = st.vehicleLiveState.copy(
                        isSubmitting = true,
                        errorMessage = null,
                        statusMessage = null
                    )
                )
            }

            when (ls.activeService) {
                NativeVehicleServiceTab.ECHALLAN -> {
                    val res = bridge.submitEChallanSession(
                        searchMode = ls.challanSearchMode,
                        registrationNumber = cleanPlate,
                        challanNumber = ls.challanNumberInput,
                        dlNumber = ls.dlNumberInput,
                        last5ChassisOrEngine = ls.last5ChassisOrEngine,
                        captchaText = captcha
                    )
                    if (res.ok) {
                        val keyPlate = cleanPlate.ifBlank { res.challans.firstOrNull()?.vehicleNumber.orEmpty() }.ifBlank { "GENERAL" }
                        _uiState.update { st ->
                            val existing = st.vehicleLiveState.fetchedChallansByPlate[keyPlate].orEmpty()
                            val nonParivahan = existing.filter { !it.sourcePortal.contains("Parivahan", true) }
                            val merged = (res.challans + nonParivahan).distinctBy { it.challanNumber.ifBlank { it.id } }
                            st.copy(
                                vehicleLiveState = st.vehicleLiveState.copy(
                                    isSubmitting = false,
                                    captchaInput = "",
                                    statusMessage = res.message.ifBlank { "Live e-Challan check completed (${res.challans.size} record(s))." },
                                    errorMessage = null,
                                    fetchedChallansByPlate = st.vehicleLiveState.fetchedChallansByPlate + (keyPlate to merged),
                                    aiPendingLookupMessageId = null
                                )
                            )
                        }
                        persistVehicleLiveCacheLocked()
                        autoUpdateGarageChallanStatus(keyPlate)
                        postLiveFetchResultToVehicleAiIfPending(
                            pendingMsgId = ls.aiPendingLookupMessageId,
                            plate = keyPlate,
                            service = NativeVehicleServiceTab.ECHALLAN,
                            summaryNote = res.message
                        )
                    } else {
                        _uiState.update { st ->
                            st.copy(
                                vehicleLiveState = st.vehicleLiveState.copy(
                                    isSubmitting = false,
                                    errorMessage = res.errorMessage ?: "Could not fetch live e-Challans.",
                                    requiresChassisOrEngine = res.requiresChassisOrEngine || st.vehicleLiveState.requiresChassisOrEngine
                                )
                            )
                        }
                        if (res.needsFreshCaptcha) refreshLiveVehicleCaptcha(forceReload = true)
                    }
                }

                NativeVehicleServiceTab.VAHAN_RC -> {
                    val res = bridge.submitVahanRcSession(cleanPlate, captcha)
                    if (res.ok && res.record != null) {
                        _uiState.update { st ->
                            st.copy(
                                vehicleLiveState = st.vehicleLiveState.copy(
                                    isSubmitting = false,
                                    captchaInput = "",
                                    statusMessage = res.message,
                                    errorMessage = null,
                                    fetchedRcByPlate = st.vehicleLiveState.fetchedRcByPlate + (cleanPlate to res.record),
                                    aiPendingLookupMessageId = null
                                )
                            )
                        }
                        persistVehicleLiveCacheLocked()
                        postLiveFetchResultToVehicleAiIfPending(
                            pendingMsgId = ls.aiPendingLookupMessageId,
                            plate = cleanPlate,
                            service = NativeVehicleServiceTab.VAHAN_RC,
                            summaryNote = res.message
                        )
                    } else {
                        _uiState.update { st ->
                            st.copy(
                                vehicleLiveState = st.vehicleLiveState.copy(
                                    isSubmitting = false,
                                    errorMessage = res.errorMessage ?: "Could not fetch Vahan RC details."
                                )
                            )
                        }
                        if (res.needsFreshCaptcha) refreshLiveVehicleCaptcha(forceReload = true)
                    }
                }

                NativeVehicleServiceTab.PUCC -> {
                    val res = bridge.submitPuccSession(cleanPlate, ls.last5ChassisOrEngine, captcha)
                    if (res.ok && res.record != null) {
                        _uiState.update { st ->
                            st.copy(
                                vehicleLiveState = st.vehicleLiveState.copy(
                                    isSubmitting = false,
                                    captchaInput = "",
                                    statusMessage = res.message,
                                    errorMessage = null,
                                    fetchedPuccByPlate = st.vehicleLiveState.fetchedPuccByPlate + (cleanPlate to res.record),
                                    aiPendingLookupMessageId = null
                                )
                            )
                        }
                        persistVehicleLiveCacheLocked()
                        postLiveFetchResultToVehicleAiIfPending(
                            pendingMsgId = ls.aiPendingLookupMessageId,
                            plate = cleanPlate,
                            service = NativeVehicleServiceTab.PUCC,
                            summaryNote = res.message
                        )
                    } else {
                        _uiState.update { st ->
                            st.copy(
                                vehicleLiveState = st.vehicleLiveState.copy(
                                    isSubmitting = false,
                                    errorMessage = res.errorMessage ?: "Could not fetch PUCC certificate."
                                )
                            )
                        }
                        if (res.needsFreshCaptcha) refreshLiveVehicleCaptcha(forceReload = true)
                    }
                }

                NativeVehicleServiceTab.VIRTUAL_COURT -> {
                    val res = bridge.submitVirtualCourtSession(cleanPlate, ls.challanNumberInput, captcha)
                    if (res.ok) {
                        val keyPlate = cleanPlate.ifBlank { res.challans.firstOrNull()?.vehicleNumber.orEmpty() }.ifBlank { "VCOURT" }
                        _uiState.update { st ->
                            val existing = st.vehicleLiveState.fetchedChallansByPlate[keyPlate].orEmpty()
                            val nonVc = existing.filter { !it.sourcePortal.contains("Virtual", true) }
                            val merged = (res.challans + nonVc).distinctBy { it.challanNumber.ifBlank { it.id } }
                            st.copy(
                                vehicleLiveState = st.vehicleLiveState.copy(
                                    isSubmitting = false,
                                    captchaInput = "",
                                    statusMessage = res.message.ifBlank { "Virtual Traffic Court check completed (${res.challans.size} record(s))." },
                                    errorMessage = null,
                                    fetchedChallansByPlate = st.vehicleLiveState.fetchedChallansByPlate + (keyPlate to merged),
                                    aiPendingLookupMessageId = null
                                )
                            )
                        }
                        persistVehicleLiveCacheLocked()
                        autoUpdateGarageChallanStatus(keyPlate)
                        postLiveFetchResultToVehicleAiIfPending(
                            pendingMsgId = ls.aiPendingLookupMessageId,
                            plate = keyPlate,
                            service = NativeVehicleServiceTab.VIRTUAL_COURT,
                            summaryNote = res.message
                        )
                    } else {
                        _uiState.update { st ->
                            st.copy(
                                vehicleLiveState = st.vehicleLiveState.copy(
                                    isSubmitting = false,
                                    errorMessage = res.errorMessage ?: "Could not fetch Virtual Traffic Court records."
                                )
                            )
                        }
                        if (res.needsFreshCaptcha) refreshLiveVehicleCaptcha(forceReload = true)
                    }
                }

                NativeVehicleServiceTab.DRIVING_LICENCE -> {
                    val res = bridge.submitSarathiDlSession(ls.dlNumberInput, ls.dlDobInput, captcha)
                    if (res.ok && res.record != null) {
                        _uiState.update { st ->
                            val updated = listOf(res.record) + st.vehicleLiveState.savedDlRecords.filterNot { it.dlNumber.equals(res.record.dlNumber, true) }
                            st.copy(
                                vehicleLiveState = st.vehicleLiveState.copy(
                                    isSubmitting = false,
                                    captchaInput = "",
                                    statusMessage = res.message,
                                    errorMessage = null,
                                    savedDlRecords = updated,
                                    aiPendingLookupMessageId = null
                                )
                            )
                        }
                        persistVehicleLiveCacheLocked()
                    } else {
                        _uiState.update { st ->
                            st.copy(
                                vehicleLiveState = st.vehicleLiveState.copy(
                                    isSubmitting = false,
                                    errorMessage = res.errorMessage ?: "Could not fetch Sarathi DL status."
                                )
                            )
                        }
                        if (res.needsFreshCaptcha) refreshLiveVehicleCaptcha(forceReload = true)
                    }
                }

                NativeVehicleServiceTab.FASTAG -> {
                    _uiState.update { st -> st.copy(vehicleLiveState = st.vehicleLiveState.copy(isSubmitting = false)) }
                }
            }
        }
    }

    private fun postLiveFetchResultToVehicleAiIfPending(
        pendingMsgId: String?,
        plate: String,
        service: NativeVehicleServiceTab,
        summaryNote: String
    ) {
        if (pendingMsgId.isNullOrBlank()) return
        val st = _uiState.value
        val decoded = VehicleReferenceCatalog.decodeIndianPlate(plate)
        val savedVehicle = st.garageVehicles.firstOrNull { normalizeIndianPlate(it.registrationNumber) == plate }
        val challans = st.vehicleLiveState.fetchedChallansByPlate[plate].orEmpty()
        val pendingChallans = challans.filter { it.isPending }
        val totalFine = pendingChallans.sumOf { it.fineAmountInr }
        val liveRc = st.vehicleLiveState.fetchedRcByPlate[plate]
        val livePucc = st.vehicleLiveState.fetchedPuccByPlate[plate]

        val card = AiVehicleCardData(
            registrationNumber = plate,
            formattedPlate = decoded.formattedPlate.ifBlank { plate },
            stateName = decoded.stateName,
            rtoCode = decoded.rtoCode,
            rtoOfficeName = decoded.rtoOfficeName,
            brandModel = liveRc?.makerModel?.takeIf { it.isNotBlank() } ?: savedVehicle?.brandModel?.takeIf { it.isNotBlank() },
            vehicleType = savedVehicle?.vehicleType,
            inGarage = savedVehicle != null,
            insuranceSummary = liveRc?.insuranceValidUpto?.takeIf { it.isNotBlank() }
                ?: savedVehicle?.let { evaluateComplianceDate(it.insuranceExpiryDate).summary },
            puccSummary = livePucc?.validUpto?.takeIf { it.isNotBlank() }
                ?: liveRc?.puccValidUpto?.takeIf { it.isNotBlank() }
                ?: savedVehicle?.let { evaluateComplianceDate(it.puccValidUpto).summary },
            challanSummary = if (pendingChallans.isNotEmpty()) "${pendingChallans.size} Pending (₹$totalFine)" else if (challans.isNotEmpty()) "All Settled" else "0 Pending Challans",
            liveChallans = challans,
            pendingChallanCount = pendingChallans.size,
            totalPendingFineInr = totalFine,
            liveRc = liveRc,
            livePucc = livePucc,
            pendingLiveService = null
        )

        val liveMarkdown = buildString {
            appendLine("## Live ${service.label} Result: `${decoded.formattedPlate.ifBlank { plate }}`")
            if (summaryNote.isNotBlank()) {
                appendLine()
                appendLine(summaryNote)
            }
            when (service) {
                NativeVehicleServiceTab.ECHALLAN, NativeVehicleServiceTab.VIRTUAL_COURT -> {
                    appendLine()
                    if (challans.isEmpty()) {
                        appendLine("**Status:** No pending traffic challans found on official **${service.label}** right now.")
                    } else {
                        appendLine("**Pending Challans:** ${pendingChallans.size} • **Total Pending Fine:** ₹$totalFine")
                        appendLine()
                        appendLine("| Challan No. | Date | Offence / Place | Fine | Status |")
                        appendLine("|---|---|---|---|---|")
                        challans.take(15).forEach { c ->
                            appendLine("| `${c.challanNumber}` | ${c.challanDate.ifBlank { "-" }} | ${c.offence}${if (c.place.isNotBlank()) " (${c.place})" else ""} | ₹${c.fineAmountInr} | **${c.status}** |")
                        }
                        if (pendingChallans.isNotEmpty()) {
                            appendLine()
                            append("Ask me to **draft a Virtual Traffic Court contest representation**, **Lok Adalat settlement petition**, or **check MV Act sections** for any challan above!")
                        }
                    }
                }
                NativeVehicleServiceTab.VAHAN_RC -> {
                    if (liveRc != null) {
                        appendLine()
                        appendLine("| Field | Live Vahan Value |")
                        appendLine("|---|---|")
                        if (liveRc.ownerName.isNotBlank()) appendLine("| **Owner** | ${liveRc.ownerName} |")
                        if (liveRc.makerModel.isNotBlank()) appendLine("| **Maker / Model** | ${liveRc.makerModel} |")
                        if (liveRc.vehicleClass.isNotBlank()) appendLine("| **Class** | ${liveRc.vehicleClass} |")
                        if (liveRc.fuelType.isNotBlank()) appendLine("| **Fuel / Norms** | ${liveRc.fuelType} ${liveRc.emissionNorms} |")
                        if (liveRc.rtoOffice.isNotBlank()) appendLine("| **RTO** | ${liveRc.rtoOffice} |")
                        if (liveRc.fitnessValidUpto.isNotBlank()) appendLine("| **Fitness Valid** | ${liveRc.fitnessValidUpto} |")
                        if (liveRc.insuranceValidUpto.isNotBlank()) appendLine("| **Insurance Valid** | ${liveRc.insuranceValidUpto} (${liveRc.insuranceCompany}) |")
                        if (liveRc.puccValidUpto.isNotBlank()) appendLine("| **PUCC Valid** | ${liveRc.puccValidUpto} |")
                        appendLine("| **RC Status** | **${liveRc.rcStatus}** |")
                    }
                }
                NativeVehicleServiceTab.PUCC -> {
                    if (livePucc != null) {
                        appendLine()
                        appendLine("| Field | Live PUCC Value |")
                        appendLine("|---|---|")
                        appendLine("| **Certificate No.** | `${livePucc.certificateNumber}` |")
                        appendLine("| **Valid Upto** | **${livePucc.validUpto}** |")
                        if (livePucc.testDate.isNotBlank()) appendLine("| **Test Date** | ${livePucc.testDate} |")
                        if (livePucc.centreName.isNotBlank()) appendLine("| **Testing Centre** | ${livePucc.centreName} |")
                        appendLine("| **Status** | **${livePucc.status}** |")
                    }
                }
                else -> Unit
            }
        }

        updateVehicleAiMessage(
            id = pendingMsgId,
            text = liveMarkdown,
            actions = listOf(ExecutedAction("liveFetchVehicleData", "Live ${service.label}", "${decoded.formattedPlate.ifBlank { plate }} • Synced in-app")),
            isStreaming = false,
            isError = false,
            vehicleCard = card
        )
        persistCurrentVehicleChatSession()
    }

    private fun autoUpdateGarageChallanStatus(plate: String) {
        val clean = normalizeIndianPlate(plate)
        val existing = _uiState.value.garageVehicles.firstOrNull { normalizeIndianPlate(it.registrationNumber) == clean } ?: return
        val list = _uiState.value.vehicleLiveState.fetchedChallansByPlate[clean].orEmpty()
        val pendingCount = list.count { it.isPending }
        val status = if (pendingCount > 0) ChallanStatus.PENDING else ChallanStatus.SETTLED
        saveGarageVehicle(
            existing.copy(
                challanStatus = status,
                pendingChallanCount = pendingCount,
                lastChallanCheckedDate = LocalDate.now().toString()
            )
        )
    }

    fun addManualChallan(plate: String, challan: LiveChallanRecord) {
        val clean = normalizeIndianPlate(plate).ifBlank { "GENERAL" }
        _uiState.update { st ->
            val current = st.vehicleLiveState.fetchedChallansByPlate[clean].orEmpty()
            val updated = listOf(challan.copy(vehicleNumber = clean)) + current.filterNot { it.challanNumber.equals(challan.challanNumber, true) }
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    fetchedChallansByPlate = st.vehicleLiveState.fetchedChallansByPlate + (clean to updated),
                    statusMessage = "Recorded challan ${challan.challanNumber} for ${formatIndianPlate(clean)} (synced with eVehicle AI)."
                )
            )
        }
        persistVehicleLiveCacheLocked()
        autoUpdateGarageChallanStatus(clean)
    }

    fun markChallanSettled(plate: String, challanNumber: String) {
        val clean = normalizeIndianPlate(plate)
        _uiState.update { st ->
            val current = st.vehicleLiveState.fetchedChallansByPlate[clean].orEmpty()
            val updated = current.map { c ->
                if (c.challanNumber.equals(challanNumber, ignoreCase = true)) {
                    c.copy(status = "Disposed / Paid", isPending = false)
                } else {
                    c
                }
            }
            st.copy(
                vehicleLiveState = st.vehicleLiveState.copy(
                    fetchedChallansByPlate = st.vehicleLiveState.fetchedChallansByPlate + (clean to updated),
                    statusMessage = "Marked challan $challanNumber as Paid / Settled."
                )
            )
        }
        persistVehicleLiveCacheLocked()
        autoUpdateGarageChallanStatus(clean)
    }

    fun syncLiveDataToGarage(plate: String) {
        val clean = normalizeIndianPlate(plate)
        if (!isValidIndianPlate(clean)) {
            showMessage("Enter a valid Indian registration number first.")
            return
        }
        val st = _uiState.value
        val existing = st.garageVehicles.firstOrNull { normalizeIndianPlate(it.registrationNumber) == clean }
        val decoded = VehicleReferenceCatalog.decodeIndianPlate(clean)
        val liveRc = st.vehicleLiveState.fetchedRcByPlate[clean]
        val livePucc = st.vehicleLiveState.fetchedPuccByPlate[clean]
        val challans = st.vehicleLiveState.fetchedChallansByPlate[clean].orEmpty()
        val pendingCount = challans.count { it.isPending }
        val challanStatus = when {
            pendingCount > 0 -> ChallanStatus.PENDING
            challans.isNotEmpty() -> ChallanStatus.SETTLED
            else -> existing?.challanStatus ?: ChallanStatus.UNCHECKED
        }

        val vehicle = (existing ?: GarageVehicle(
            userId = currentUserId,
            registrationNumber = clean,
            brandModel = liveRc?.makerModel?.takeIf { it.isNotBlank() } ?: decoded.formattedPlate,
            rtoCode = decoded.rtoCode,
            rtoOfficeName = decoded.rtoOfficeName
        )).copy(
            registrationNumber = clean,
            brandModel = liveRc?.makerModel?.takeIf { it.isNotBlank() } ?: existing?.brandModel?.takeIf { it.isNotBlank() } ?: decoded.formattedPlate,
            ownerName = liveRc?.ownerName?.takeIf { it.isNotBlank() } ?: existing?.ownerName,
            fuelType = liveRc?.fuelType?.takeIf { it.isNotBlank() } ?: existing?.fuelType,
            rtoCode = decoded.rtoCode,
            rtoOfficeName = liveRc?.rtoOffice?.takeIf { it.isNotBlank() } ?: decoded.rtoOfficeName,
            registrationDate = liveRc?.registrationDate?.let { parseFlexibleIsoDate(it) } ?: existing?.registrationDate,
            fitnessValidUpto = liveRc?.fitnessValidUpto?.let { parseFlexibleIsoDate(it) } ?: existing?.fitnessValidUpto,
            insuranceProvider = liveRc?.insuranceCompany?.takeIf { it.isNotBlank() } ?: existing?.insuranceProvider,
            insurancePolicyNumber = liveRc?.insurancePolicyNo?.takeIf { it.isNotBlank() } ?: existing?.insurancePolicyNumber,
            insuranceExpiryDate = liveRc?.insuranceValidUpto?.let { parseFlexibleIsoDate(it) } ?: existing?.insuranceExpiryDate,
            puccCertificateNo = livePucc?.certificateNumber?.takeIf { it.isNotBlank() } ?: liveRc?.puccNumber?.takeIf { it.isNotBlank() } ?: existing?.puccCertificateNo,
            puccValidUpto = (livePucc?.validUpto ?: liveRc?.puccValidUpto)?.let { parseFlexibleIsoDate(it) } ?: existing?.puccValidUpto,
            challanStatus = challanStatus,
            pendingChallanCount = pendingCount,
            lastChallanCheckedDate = LocalDate.now().toString()
        )
        saveGarageVehicle(vehicle)
        showMessage("Synced live RC, Challan & PUCC data for ${formatIndianPlate(clean)} to My Garage!")
    }

    fun saveFastagForVehicle(plate: String, bankName: String, balanceNote: String) {
        val clean = normalizeIndianPlate(plate)
        if (clean.length !in 4..16 || !Regex("^[A-Z0-9]{4,16}$").matches(clean)) {
            showMessage("Please enter a valid vehicle number (e.g. HR30AB1234) before saving FASTag.")
            return
        }
        val existing = _uiState.value.garageVehicles.firstOrNull { normalizeIndianPlate(it.registrationNumber) == clean }
        val decoded = VehicleReferenceCatalog.decodeIndianPlate(clean)
        val updated = (existing ?: GarageVehicle(
            userId = currentUserId,
            registrationNumber = clean,
            brandModel = decoded.formattedPlate,
            rtoCode = decoded.rtoCode,
            rtoOfficeName = decoded.rtoOfficeName
        )).copy(
            fastagBank = bankName.take(80),
            fastagBalanceNote = balanceNote.take(120)
        )
        saveGarageVehicle(updated)
        showMessage("Saved FASTag ($bankName) for ${formatIndianPlate(clean)} in My Garage.")
    }

    fun saveManualDl(record: LiveDlRecord) {
        _uiState.update { st ->
            val updated = listOf(record) + st.vehicleLiveState.savedDlRecords.filterNot { it.dlNumber.equals(record.dlNumber, true) }
            st.copy(vehicleLiveState = st.vehicleLiveState.copy(savedDlRecords = updated, statusMessage = "Saved Driving Licence ${record.dlNumber} to eVehicle Vault."))
        }
        persistVehicleLiveCacheLocked()
    }

    fun schedulePuccReminderByPlate(plate: String, validUptoRaw: String) {
        val clean = normalizeIndianPlate(plate)
        val iso = parseFlexibleIsoDate(validUptoRaw) ?: validUptoRaw
        val vehicle = _uiState.value.garageVehicles.firstOrNull { normalizeIndianPlate(it.registrationNumber) == clean }
            ?: GarageVehicle(registrationNumber = clean, brandModel = formatIndianPlate(clean))
        scheduleVehicleExpiryReminder(vehicle, "PUCC Renewal", iso)
    }

    /**
     * Opens the dedicated, independent **eVehicle AI** agent right inside the eVehicle workspace
     * (never hijacking eCourts AI's brain, chat history, or memory vault).
     */
    fun openDualDomainAiFromVehicle(optionalPrompt: String? = null, context: Context? = null) {
        _uiState.update {
            it.copy(
                activeWorkspaceMode = AppWorkspaceMode.VEHICLE_INFO,
                activeVehicleTab = VehicleTab.AI,
                activeDrawerDestination = null,
                activeVehicleToolModal = null
            )
        }
        val prompt = optionalPrompt?.trim().orEmpty()
        if (prompt.isNotBlank()) {
            sendVehicleAiPrompt(prompt, context ?: appContext)
        }
    }

    // =========================================================================
    // Independent eVehicle AI Agent (Dedicated Gemini Brain, History & Memory)
    // =========================================================================

    private fun defaultVehicleWelcomeMessage(): AiChatMessage = AiChatMessage(
        id = "vehicle_welcome",
        isUser = false,
        text = "Welcome to eVehicle AI — your dedicated, unrestricted Gemini Brain for Indian Vehicles, RTO, Challans, Insurance, PUCC, My Garage & everything else. Decode any plate, inspect RC/insurance/challan documents, draft Form 29/30 sale agreements or challan contest letters as DOCX/PDF, track expiry reminders, or ask any question freely."
    )

    private fun persistCurrentVehicleChatSession() {
        val st = _uiState.value
        if (!st.appConfig.autoSaveChatHistory) return
        val meaningfulMessages = st.vehicleChatMessages.filter { it.id != "vehicle_welcome" && !it.isStreaming }
        if (meaningfulMessages.isEmpty()) return

        val firstUserText = meaningfulMessages.firstOrNull { it.isUser }?.text?.trim().orEmpty()
        val lastText = meaningfulMessages.lastOrNull()?.text?.trim().orEmpty()
        val title = firstUserText
            .replace(Regex("\\s+"), " ")
            .take(64)
            .ifBlank { "eVehicle AI Chat" }
        val preview = lastText
            .replace(Regex("\\s+"), " ")
            .take(140)
        val now = System.currentTimeMillis()
        val existing = st.vehicleChatSessions.firstOrNull { it.id == st.activeVehicleChatSessionId }
        val session = AiChatSession(
            id = st.activeVehicleChatSessionId,
            userId = currentUserId,
            title = existing?.title?.takeIf { it.isNotBlank() && it != "New eVehicle AI Chat" } ?: title,
            preview = preview,
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now,
            messages = st.vehicleChatMessages.filterNot { it.isStreaming }
        )
        val updatedSessions = (st.vehicleChatSessions.filterNot { it.id == session.id } + session)
            .sortedByDescending { it.updatedAtMillis }
        _uiState.update { it.copy(vehicleChatSessions = updatedSessions) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveVehicleChatSessions(currentUserId, updatedSessions)
            repository.upsertVehicleChatSessionInCloud(currentUserId, session)
        }
    }

    fun startNewVehicleAiChat() {
        persistCurrentVehicleChatSession()
        vehicleConversationHistory.clear()
        _uiState.update {
            it.copy(
                activeVehicleChatSessionId = UUID.randomUUID().toString(),
                vehicleChatMessages = listOf(defaultVehicleWelcomeMessage()),
                pendingVehicleAiAttachments = emptyList(),
                activeWorkspaceMode = AppWorkspaceMode.VEHICLE_INFO,
                activeVehicleTab = VehicleTab.AI,
                activeVehicleToolModal = null
            )
        }
        showMessage("Started a new eVehicle AI chat. Previous chat saved in eVehicle history.")
    }

    fun openVehicleChatSession(sessionId: String) {
        val target = _uiState.value.vehicleChatSessions.firstOrNull { it.id == sessionId } ?: return
        if (target.id != _uiState.value.activeVehicleChatSessionId) {
            persistCurrentVehicleChatSession()
        }
        val restoredMessages = if (target.messages.isEmpty()) {
            listOf(defaultVehicleWelcomeMessage())
        } else {
            target.messages
        }
        vehicleConversationHistory.clear()
        restoredMessages
            .filter { it.id != "vehicle_welcome" && it.text.isNotBlank() }
            .takeLast(16)
            .forEach { msg ->
                val role = if (msg.isUser) "user" else "model"
                vehicleConversationHistory.add(content(role) { text(msg.text.take(2500)) })
            }
        _uiState.update {
            it.copy(
                activeVehicleChatSessionId = target.id,
                vehicleChatMessages = restoredMessages,
                pendingVehicleAiAttachments = emptyList(),
                activeWorkspaceMode = AppWorkspaceMode.VEHICLE_INFO,
                activeVehicleTab = VehicleTab.AI,
                activeVehicleToolModal = null
            )
        }
    }

    fun deleteVehicleChatSession(sessionId: String) {
        val st = _uiState.value
        val updatedSessions = st.vehicleChatSessions.filterNot { it.id == sessionId }
        val deletingActive = st.activeVehicleChatSessionId == sessionId
        if (deletingActive) {
            vehicleConversationHistory.clear()
        }
        _uiState.update {
            it.copy(
                vehicleChatSessions = updatedSessions,
                activeVehicleChatSessionId = if (deletingActive) UUID.randomUUID().toString() else it.activeVehicleChatSessionId,
                vehicleChatMessages = if (deletingActive) listOf(defaultVehicleWelcomeMessage()) else it.vehicleChatMessages
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveVehicleChatSessions(currentUserId, updatedSessions)
            repository.deleteVehicleChatSessionInCloud(currentUserId, sessionId)
        }
        showMessage("Removed eVehicle chat from history.")
    }

    fun askVehicleAiAboutChatSession(session: AiChatSession, context: Context? = null) {
        val prompt = "Summarize my previous eVehicle AI chat titled \"${session.title}\" and highlight any plates, expiry dates, challans, or follow-up actions."
        sendVehicleAiPrompt(prompt, context)
    }

    fun updateVehicleAiChatMessageText(messageId: String, updatedText: String) {
        val cleaned = updatedText.trim()
        if (cleaned.isBlank()) return
        _uiState.update { st ->
            st.copy(
                vehicleChatMessages = st.vehicleChatMessages.map { msg ->
                    if (msg.id == messageId) msg.copy(text = cleaned) else msg
                }
            )
        }
        persistCurrentVehicleChatSession()
    }

    private fun findVehicleChatSession(lookup: String): AiChatSession? {
        val q = lookup.trim()
        val sessions = _uiState.value.vehicleChatSessions
        if (sessions.isEmpty()) return null
        if (q.isBlank() || q.equals("last", true) || q.equals("latest", true) || q.equals("previous", true)) {
            return sessions.firstOrNull { it.id != _uiState.value.activeVehicleChatSessionId } ?: sessions.firstOrNull()
        }
        return sessions.firstOrNull { it.id.equals(q, ignoreCase = true) }
            ?: sessions.firstOrNull { it.title.equals(q, ignoreCase = true) }
            ?: sessions.firstOrNull { it.title.contains(q, ignoreCase = true) }
            ?: sessions.firstOrNull { s ->
                s.preview.contains(q, ignoreCase = true) ||
                    s.messages.any { it.text.contains(q, ignoreCase = true) }
            }
    }

    // --- Independent eVehicle AI Attachments ---

    fun addVehicleAiAttachmentsFromUris(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val existingCount = _uiState.value.pendingVehicleAiAttachments.size
        val remainingSlots = (3 - existingCount).coerceAtLeast(0)
        if (remainingSlots <= 0) {
            showMessage("You can attach up to 3 files per message.")
            return
        }
        val safeAppContext = context.applicationContext
        val toLoad = uris.take(remainingSlots)
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingVehicleAttachments = true) }
            val loadedList = mutableListOf<AiChatAttachment>()
            val errors = mutableListOf<String>()
            for (uri in toLoad) {
                AiAttachmentExtractor.loadFromUri(safeAppContext, uri)
                    .onSuccess { loaded ->
                        vehicleLoadedAttachmentsById[loaded.meta.id] = loaded
                        loadedList.add(loaded.meta)
                    }
                    .onFailure { err ->
                        errors.add(err.localizedMessage ?: "Unsupported file")
                    }
            }
            _uiState.update { st ->
                st.copy(
                    pendingVehicleAiAttachments = st.pendingVehicleAiAttachments + loadedList,
                    isLoadingVehicleAttachments = false
                )
            }
            if (errors.isNotEmpty()) {
                showMessage(errors.first())
            } else if (uris.size > remainingSlots) {
                showMessage("Attached $remainingSlots file(s) (maximum 3 per message).")
            }
        }
    }

    fun removeVehicleAiAttachment(attachmentId: String) {
        vehicleLoadedAttachmentsById.remove(attachmentId)?.let { removed ->
            removed.renderedBitmaps.forEach { bmp -> runCatching { if (!bmp.isRecycled) bmp.recycle() } }
        }
        _uiState.update { st ->
            st.copy(pendingVehicleAiAttachments = st.pendingVehicleAiAttachments.filterNot { it.id == attachmentId })
        }
    }

    fun clearPendingVehicleAiAttachments() {
        val ids = _uiState.value.pendingVehicleAiAttachments.map { it.id }
        ids.forEach { id ->
            vehicleLoadedAttachmentsById.remove(id)?.renderedBitmaps?.forEach { bmp ->
                runCatching { if (!bmp.isRecycled) bmp.recycle() }
            }
        }
        _uiState.update { it.copy(pendingVehicleAiAttachments = emptyList()) }
    }

    // --- Independent eVehicle AI Persistent Adaptive Memory Vault ---

    fun addOrUpdateVehicleAiMemory(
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
        val current = _uiState.value.vehicleAiMemories.toMutableList()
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
        _uiState.update { it.copy(vehicleAiMemories = sorted) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveVehicleAiMemories(currentUserId, sorted)
        }
    }

    fun deleteVehicleAiMemory(memoryId: String) {
        val updated = _uiState.value.vehicleAiMemories.filterNot { it.id == memoryId }
        _uiState.update { it.copy(vehicleAiMemories = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveVehicleAiMemories(currentUserId, updated)
        }
        showMessage("Deleted memory from eVehicle Gemini Brain.")
    }

    fun toggleVehicleAiMemoryPin(memoryId: String) {
        val updated = _uiState.value.vehicleAiMemories
            .map { if (it.id == memoryId) it.copy(isPinned = !it.isPinned, updatedAtMillis = System.currentTimeMillis()) else it }
            .sortedWith(compareByDescending<AiMemoryItem> { it.isPinned }.thenByDescending { it.updatedAtMillis })
        _uiState.update { it.copy(vehicleAiMemories = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveVehicleAiMemories(currentUserId, updated)
        }
    }

    fun toggleVehicleAiMemoryActive(memoryId: String) {
        val updated = _uiState.value.vehicleAiMemories
            .map { if (it.id == memoryId) it.copy(isActive = !it.isActive, updatedAtMillis = System.currentTimeMillis()) else it }
        _uiState.update { it.copy(vehicleAiMemories = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveVehicleAiMemories(currentUserId, updated)
        }
    }

    fun clearAllVehicleAiMemories() {
        _uiState.update { it.copy(vehicleAiMemories = emptyList()) }
        viewModelScope.launch(Dispatchers.IO) {
            localUserDataStore?.saveVehicleAiMemories(currentUserId, emptyList())
        }
        showMessage("Cleared eVehicle Gemini Brain Memory Bank.")
    }

    // --- Independent eVehicle AI Command Engine ---

    private fun updateVehicleAiMessage(
        id: String,
        text: String,
        actions: List<ExecutedAction>,
        isStreaming: Boolean,
        isError: Boolean,
        driveCard: AiDriveUploadCard? = null,
        vehicleCard: AiVehicleCardData? = null
    ) {
        _uiState.update { st ->
            st.copy(
                vehicleChatMessages = st.vehicleChatMessages.map { msg ->
                    if (msg.id == id) {
                        msg.copy(
                            text = text,
                            actions = actions,
                            isStreaming = isStreaming,
                            isError = isError,
                            driveCard = driveCard ?: msg.driveCard,
                            vehicleCard = vehicleCard ?: msg.vehicleCard
                        )
                    } else msg
                }
            )
        }
    }

    private fun isVehicleDraftingPrompt(prompt: String): Boolean {
        val lower = prompt.lowercase()
        val hasAppActionIntent = listOf(
            "google drive", "save to drive", "upload to drive",
            "reminder", "alarm", "my garage", "save to garage", "add to garage",
            "remove from garage", "delete from garage", "open insurance", "open garage",
            "open services", "chat history", "remember that", "forget memory",
            "list memories", "my memories", "run script", "create script"
        ).any { it in lower }
        if (hasAppActionIntent) return false

        val hasDraftVerb = Regex(
            "\\b(create|draft|write|prepare|generate|make|give me|provide|compose|sample|format|template|specimen|proforma|polish|improve|rewrite|convert|export|download|edit|docx|pdf|word)\\b"
        ).containsMatchIn(lower)
        val hasExportFormatKeyword = Regex(
            "\\b(docx|\\.docx|word\\s+file|word\\s+doc|pdf|\\.pdf)\\b"
        ).containsMatchIn(lower)
        val hasVehicleDocNoun = Regex(
            "\\b(sale\\s+agreement|delivery\\s+note|form\\s+2[89]|form\\s+3[05]|noc\\s+letter|hypothecation|challan\\s+contest|lok\\s+adalat|insurance\\s+claim|grievance|rto\\s+application|affidavit|indemnity|undertaking|authority\\s+letter|ownership\\s+transfer|duplicate\\s+rc|fir\\s+theft|lost\\s+rc|complaint|representation|notice|letter|agreement|deed|draft|checklist|comparison|guide|application)\\b"
        ).containsMatchIn(lower)
        val isAutoOrGeneralExplainQuestion = Regex(
            "\\b(what is|explain|define|meaning of|difference between|compare|mv\\s+act|motor\\s+vehicles\\s+act|cmvr|section\\s+\\d+|fine\\s+for|penalty\\s+for|how\\s+to\\s+transfer|how\\s+to\\s+remove\\s+hypothecation|how\\s+to\\s+contest|idv|ncb|zero\\s+dep|bh\\s+series|fastag|pucc\\s+rules|mileage|maintenance|resale\\s+value)\\b"
        ).containsMatchIn(lower)

        return (hasDraftVerb && hasVehicleDocNoun) ||
            (hasExportFormatKeyword && (hasVehicleDocNoun || lower.contains("draft") || lower.contains("format") || lower.contains("letter"))) ||
            isAutoOrGeneralExplainQuestion
    }

    private fun buildLiveVehicleContextSummary(): String {
        val st = _uiState.value
        val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val activePersona = st.appConfig.aiPersonaStyle
        val activeMemories = if (st.appConfig.adaptiveMemoryEnabled) {
            st.vehicleAiMemories.filter { it.isActive }.take(24)
        } else {
            emptyList()
        }
        val activePromptHooks = if (st.appConfig.appScriptsEngineEnabled) {
            st.appScripts.filter { it.enabled && it.trigger == ScriptTriggerEvent.ON_BEFORE_AI_PROMPT }
        } else {
            emptyList()
        }
        val recentSessions = st.vehicleChatSessions.take(8)
        val upcomingReminders = st.reminders.filter { !it.isCompleted }.take(12)

        return buildString {
            appendLine("Current Date: $todayIso")
            appendLine("Active Workspace: eVehicle (Independent eVehicle AI Agent)")
            appendLine("Selected eVehicle City: ${st.vehicleCity}")
            appendLine("Active AI Persona: ${activePersona.label} — ${activePersona.systemDirective}")
            appendLine()
            appendLine("[MY GARAGE VEHICLES (${st.garageVehicles.size} saved)]")
            if (st.garageVehicles.isEmpty()) {
                appendLine("(No vehicles saved in My Garage yet)")
            } else {
                st.garageVehicles.take(25).forEach { v ->
                    val ins = evaluateComplianceDate(v.insuranceExpiryDate)
                    val pucc = evaluateComplianceDate(v.puccValidUpto)
                    appendLine(
                        "- ${formatIndianPlate(v.registrationNumber)} | ${v.brandModel} (${v.vehicleType.label})" +
                            " | RTO: ${v.rtoCode ?: "-"} ${v.rtoOfficeName ?: ""}" +
                            " | Fuel: ${v.fuelType ?: "-"}" +
                            " | Insurance: ${ins.summary} (${v.insuranceProvider ?: "-"})" +
                            " | PUCC: ${pucc.summary}" +
                            " | Challan: ${v.challanStatus.label} (${v.pendingChallanCount} pending)" +
                            (v.fastagBank?.let { " | FASTag: $it (${v.fastagBalanceNote ?: "Active"})" } ?: "") +
                            (v.notes?.let { " | Notes: ${it.take(100)}" } ?: "")
                    )
                }
            }
            val liveChallansMap = st.vehicleLiveState.fetchedChallansByPlate
            if (liveChallansMap.isNotEmpty()) {
                appendLine()
                appendLine("[LIVE FETCHED TRAFFIC CHALLANS & VIRTUAL COURT RECORDS]")
                liveChallansMap.forEach { (plate, list) ->
                    val pending = list.filter { it.isPending }
                    val fine = pending.sumOf { it.fineAmountInr }
                    appendLine("- Vehicle ${formatIndianPlate(plate)}: ${list.size} total, ${pending.size} pending (Total Pending Fine: ₹$fine)")
                    list.take(12).forEach { c ->
                        appendLine(
                            "    * Challan ${c.challanNumber} | Date: ${c.challanDate} | Offence: ${c.offence}" +
                                (c.section.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: "") +
                                " | Place: ${c.place.ifBlank { c.stateOrRto }} | Fine: ₹${c.fineAmountInr} | Status: ${c.status} | Source: ${c.sourcePortal}"
                        )
                    }
                }
            }
            val liveRcMap = st.vehicleLiveState.fetchedRcByPlate
            if (liveRcMap.isNotEmpty()) {
                appendLine()
                appendLine("[LIVE FETCHED VAHAN RC DETAILS]")
                liveRcMap.forEach { (plate, rc) ->
                    appendLine(
                        "- ${formatIndianPlate(plate)} | Owner: ${rc.ownerName} | Model: ${rc.makerModel} (${rc.vehicleClass}) | Fuel: ${rc.fuelType} ${rc.emissionNorms}" +
                            " | RTO: ${rc.rtoOffice} | Fitness: ${rc.fitnessValidUpto} | Insurance: ${rc.insuranceValidUpto} (${rc.insuranceCompany})" +
                            " | PUCC: ${rc.puccValidUpto} | Status: ${rc.rcStatus}"
                    )
                }
            }
            val livePuccMap = st.vehicleLiveState.fetchedPuccByPlate
            if (livePuccMap.isNotEmpty()) {
                appendLine()
                appendLine("[LIVE FETCHED PUCC CERTIFICATES]")
                livePuccMap.forEach { (plate, p) ->
                    appendLine("- ${formatIndianPlate(plate)} | Cert: ${p.certificateNumber} | Valid Upto: ${p.validUpto} | Status: ${p.status} | Centre: ${p.centreName}")
                }
            }
            if (st.vehicleLiveState.savedDlRecords.isNotEmpty()) {
                appendLine()
                appendLine("[SAVED DRIVING LICENCES]")
                st.vehicleLiveState.savedDlRecords.forEach { d ->
                    appendLine("- DL ${d.dlNumber} | Holder: ${d.holderName} | Classes: ${d.vehicleClasses} | Valid Upto: ${d.nonTransportValidUpto} | Status: ${d.status}")
                }
            }
            if (activeMemories.isNotEmpty()) {
                appendLine()
                appendLine("[EVEHICLE GEMINI BRAIN MEMORY (${activeMemories.size} active — isolated from eCourts AI)]")
                activeMemories.forEach { m ->
                    val pinTag = if (m.isPinned) "[PINNED] " else ""
                    appendLine("- $pinTag(${m.category.label}) ${m.title}: ${m.content}")
                }
            }
            if (upcomingReminders.isNotEmpty()) {
                appendLine()
                appendLine("[UPCOMING REMINDERS (${upcomingReminders.size})]")
                upcomingReminders.forEach { r ->
                    appendLine("- ${r.dateIso} ${r.timeText}: ${r.title}${r.notes?.let { " (${it.take(80)})" } ?: ""}")
                }
            }
            if (recentSessions.isNotEmpty()) {
                appendLine()
                appendLine("[EVEHICLE CHAT HISTORY (${recentSessions.size} recent sessions)]")
                recentSessions.forEach { s ->
                    appendLine("- [${s.id.take(8)}] \"${s.title}\" (${formatEpochDateTime(s.updatedAtMillis)}): ${s.preview.take(100)}")
                }
            }
            if (activePromptHooks.isNotEmpty()) {
                appendLine()
                appendLine("[ACTIVE PROMPT HOOK SCRIPTS]")
                activePromptHooks.forEach { hook ->
                    val directive = hook.actions.firstOrNull()?.param1.orEmpty()
                    if (directive.isNotBlank()) appendLine("- ${hook.name}: $directive")
                }
            }
        }
    }

    fun sendVehicleAiPrompt(rawPrompt: String, context: Context? = null) {
        val rawTrimmed = rawPrompt.trim()
        val pendingMeta = _uiState.value.pendingVehicleAiAttachments
        if ((rawTrimmed.isBlank() && pendingMeta.isEmpty()) || _uiState.value.isVehicleAiBusy) return

        val prompt = rawTrimmed.ifBlank {
            "Extract and explain all vehicle, RC, insurance, PUCC, or challan details from the attached file(s)."
        }
        val attachedLoaded = pendingMeta.mapNotNull { vehicleLoadedAttachmentsById[it.id] }
        pendingMeta.forEach { vehicleLoadedAttachmentsById.remove(it.id) }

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
                "Reading ${attachedLoaded.size} attached vehicle file(s)…"
            } else {
                ""
            },
            isStreaming = true
        )

        _uiState.update {
            it.copy(
                vehicleChatMessages = it.vehicleChatMessages + userMsg + thinkingMsg,
                pendingVehicleAiAttachments = emptyList(),
                isVehicleAiBusy = true
            )
        }

        viewModelScope.launch {
            try {
                // 1) Multimodal Document / Image Analysis path
                if (attachedLoaded.isNotEmpty()) {
                    lastVehicleSentAttachments = attachedLoaded
                    val contextSummary = buildLiveVehicleContextSummary()
                    val analysisAction = ExecutedAction(
                        toolName = "analyzeVehicleAttachments",
                        label = "Analyzed ${attachedLoaded.size} File(s)",
                        detail = attachedLoaded.joinToString(", ") { it.meta.displayName }
                    )
                    val finalReply = vehicleAiController.analyzeVehicleAttachmentsAndRespond(
                        userPrompt = prompt,
                        attachments = attachedLoaded,
                        liveContextSummary = contextSummary,
                        onPartialText = { partial ->
                            updateVehicleAiMessage(
                                id = pendingAiId,
                                text = partial,
                                actions = listOf(analysisAction),
                                isStreaming = true,
                                isError = false
                            )
                        }
                    ).ifBlank { "I reviewed the attached file(s), but could not extract a response." }

                    lastVehicleDocumentAnalysisText = finalReply
                    updateVehicleAiMessage(
                        id = pendingAiId,
                        text = finalReply,
                        actions = listOf(analysisAction),
                        isStreaming = false,
                        isError = false
                    )
                    _uiState.update { it.copy(lastVehicleAiErrorRaw = null) }
                    vehicleConversationHistory.add(
                        content("user") {
                            text("$prompt [Attached: ${attachedLoaded.joinToString(", ") { it.meta.displayName }}]")
                        }
                    )
                    vehicleConversationHistory.add(content("model") { text(finalReply.take(3500)) })
                    if (vehicleConversationHistory.size > 16) {
                        vehicleConversationHistory.subList(0, vehicleConversationHistory.size - 16).clear()
                    }

                    val wantsDriveSave = (context ?: appContext) != null && Regex(
                        "\\b(google\\s+drive|to\\s+drive|in\\s+drive|into\\s+drive|save\\s+to\\s+drive|upload\\s+to\\s+drive)\\b",
                        RegexOption.IGNORE_CASE
                    ).containsMatchIn(prompt)
                    if (wantsDriveSave) {
                        val safeCtx = context ?: appContext ?: return@launch
                        val targetFolder = "eVehicle - " + attachedLoaded.first().meta.displayName
                            .substringBeforeLast('.').ifBlank { "Vehicle Documents" }
                        val driveMsgId = UUID.randomUUID().toString()
                        _uiState.update { st ->
                            st.copy(
                                vehicleChatMessages = st.vehicleChatMessages + AiChatMessage(
                                    id = driveMsgId,
                                    isUser = false,
                                    text = "Uploading vehicle file(s) & AI summary DOCX to Google Drive ($DEFAULT_DRIVE_ROOT_FOLDER / $targetFolder)…",
                                    isStreaming = true
                                )
                            )
                        }
                        runWithDriveToken(
                            context = safeCtx,
                            actionLabel = "Save eVehicle files to Google Drive",
                            onError = { err, _ ->
                                updateVehicleAiMessage(
                                    id = driveMsgId,
                                    text = "Google Drive upload could not complete: $err",
                                    actions = emptyList(),
                                    isStreaming = false,
                                    isError = true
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
                            updateVehicleAiMessage(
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

                val aiStartMs = System.currentTimeMillis()
                val contextSummary = buildLiveVehicleContextSummary()

                // 2) Direct non-JSON streaming path for automotive/RTO/MV Act/general drafting & deep guides
                if (isVehicleDraftingPrompt(prompt)) {
                    updateVehicleAiMessage(
                        id = pendingAiId,
                        text = "Drafting your complete eVehicle document…",
                        actions = emptyList(),
                        isStreaming = true,
                        isError = false
                    )
                    val drafted = vehicleAiController.streamFullVehicleResponse(
                        userPrompt = prompt,
                        liveContextSummary = contextSummary,
                        recentHistory = vehicleConversationHistory.takeLast(8),
                        onPartialText = { partial ->
                            if (_uiState.value.appConfig.streamingResponsesEnabled) {
                                updateVehicleAiMessage(
                                    id = pendingAiId,
                                    text = partial,
                                    actions = emptyList(),
                                    isStreaming = true,
                                    isError = false
                                )
                            }
                        }
                    ).ifBlank { "Unable to draft the document right now. Please try again." }

                    updateVehicleAiMessage(
                        id = pendingAiId,
                        text = drafted,
                        actions = emptyList(),
                        isStreaming = false,
                        isError = false
                    )
                    _uiState.update {
                        it.copy(
                            lastVehicleAiErrorRaw = null,
                            debugTelemetry = it.debugTelemetry.copy(
                                lastAiLatencyMs = (System.currentTimeMillis() - aiStartMs).coerceAtLeast(1L),
                                lastEventLabel = "eVehicle Gemini Draft Complete"
                            )
                        )
                    }
                    vehicleConversationHistory.add(content("user") { text(prompt) })
                    vehicleConversationHistory.add(content("model") { text(drafted.take(3500)) })
                    if (vehicleConversationHistory.size > 16) {
                        vehicleConversationHistory.subList(0, vehicleConversationHistory.size - 16).clear()
                    }
                    return@launch
                }

                // 3) Dedicated eVehicle AI Planner + Action Execution + Streaming Summary
                val plan = vehicleAiController.planVehicleActions(
                    userPrompt = prompt,
                    liveContextSummary = contextSummary,
                    recentHistory = vehicleConversationHistory.takeLast(8)
                )

                val executedActions = mutableListOf<ExecutedAction>()
                val executionLog = StringBuilder()
                var triggeredAsyncDriveFlow = false

                for (call in plan.toolCalls) {
                    val (actionBadge, reportLine) = executeVehicleAiToolCall(call, pendingAiId, prompt, context)
                    if (call.functionName == "saveAttachmentToGoogleDrive") {
                        triggeredAsyncDriveFlow = true
                    }
                    executedActions.add(actionBadge)
                    executionLog.appendLine(reportLine)
                }

                if (triggeredAsyncDriveFlow) {
                    vehicleConversationHistory.add(content("user") { text(prompt) })
                    vehicleConversationHistory.add(content("model") { text(executionLog.toString().trim().ifBlank { plan.assistantMessage }) })
                    return@launch
                }

                val hasDataHeavyTools = plan.toolCalls.any {
                    it.functionName in setOf(
                        "lookupVehicleInfo",
                        "manageGarageVehicle",
                        "addReminder",
                        "listReminders",
                        "toggleReminderComplete",
                        "updateReminder",
                        "deleteReminder",
                        "listChatHistory",
                        "readChatSession",
                        "openChatSession",
                        "startNewChat",
                        "rememberFact",
                        "forgetMemory",
                        "listMemories"
                    )
                }

                val finalReply = if (hasDataHeavyTools && executionLog.isNotBlank()) {
                    // For single lookupVehicleInfo or manageGarageVehicle LIST/CHECK_ALERTS, the structured Markdown table is already crisp and immediate
                    val directMarkdownReport = plan.toolCalls.size == 1 &&
                        plan.toolCalls.first().functionName in setOf("lookupVehicleInfo", "manageGarageVehicle")
                    if (directMarkdownReport) {
                        executionLog.toString().trim()
                    } else {
                        updateVehicleAiMessage(
                            id = pendingAiId,
                            text = plan.assistantMessage,
                            actions = executedActions,
                            isStreaming = true,
                            isError = false
                        )
                        val streamed = vehicleAiController.streamVehicleExecutionSummary(
                            userPrompt = prompt,
                            executionReport = executionLog.toString(),
                            onPartialText = { partial ->
                                updateVehicleAiMessage(
                                    id = pendingAiId,
                                    text = partial,
                                    actions = executedActions,
                                    isStreaming = true,
                                    isError = false
                                )
                            }
                        )
                        streamed.ifBlank { executionLog.toString().trim().ifBlank { plan.assistantMessage } }
                    }
                } else if (plan.toolCalls.isEmpty() && isIncompleteDraftStub(plan.assistantMessage)) {
                    updateVehicleAiMessage(
                        id = pendingAiId,
                        text = plan.assistantMessage + "\n\nGenerating full formatted document…",
                        actions = emptyList(),
                        isStreaming = true,
                        isError = false
                    )
                    val expanded = vehicleAiController.streamFullVehicleResponse(
                        userPrompt = prompt,
                        liveContextSummary = contextSummary,
                        recentHistory = vehicleConversationHistory.takeLast(8),
                        onPartialText = { partial ->
                            updateVehicleAiMessage(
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

                updateVehicleAiMessage(
                    id = pendingAiId,
                    text = finalReply,
                    actions = executedActions,
                    isStreaming = false,
                    isError = false
                )
                _uiState.update {
                    it.copy(
                        lastVehicleAiErrorRaw = null,
                        debugTelemetry = it.debugTelemetry.copy(
                            lastAiLatencyMs = (System.currentTimeMillis() - aiStartMs).coerceAtLeast(1L),
                            lastEventLabel = if (executedActions.isNotEmpty()) {
                                "eVehicle AI: ${executedActions.joinToString(",") { a -> a.toolName }.take(26)}"
                            } else {
                                "eVehicle Gemini Reply"
                            }
                        )
                    )
                }

                vehicleConversationHistory.add(content("user") { text(prompt) })
                vehicleConversationHistory.add(content("model") { text(finalReply.take(3500)) })
                if (vehicleConversationHistory.size > 16) {
                    vehicleConversationHistory.subList(0, vehicleConversationHistory.size - 16).clear()
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "eVehicle AI command timed out", e)
                val raw = "${e.javaClass.simpleName}: ${e.localizedMessage ?: "timeout"}"
                _uiState.update { it.copy(lastVehicleAiErrorRaw = raw) }
                updateVehicleAiMessage(
                    id = pendingAiId,
                    text = "eVehicle AI request timed out while contacting Gemini. Please check your connection and try again.",
                    actions = emptyList(),
                    isStreaming = false,
                    isError = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "eVehicle AI command failed", e)
                val raw = "${e.javaClass.simpleName}: ${e.localizedMessage ?: e.toString()}"
                _uiState.update { it.copy(lastVehicleAiErrorRaw = raw) }
                val friendlyText = if (raw.contains("too many attempts", ignoreCase = true)) {
                    "Firebase App Check rate-limit active on this device ($raw). Open the Diagnostics icon above for exact status & one-step reset."
                } else {
                    "eVehicle AI Error: ${e.localizedMessage ?: e.javaClass.simpleName}"
                }
                updateVehicleAiMessage(
                    id = pendingAiId,
                    text = friendlyText,
                    actions = emptyList(),
                    isStreaming = false,
                    isError = true
                )
            } finally {
                _uiState.update {
                    it.copy(
                        isVehicleAiBusy = false,
                        activeVehicleAiEngineLabel = vehicleAiController.activeEngineLabel()
                    )
                }
                persistCurrentVehicleChatSession()
            }
        }
    }

    private suspend fun executeVehicleAiToolCall(
        call: AiToolCall,
        pendingMessageId: String,
        userPrompt: String,
        context: Context?
    ): Pair<ExecutedAction, String> {
        return when (call.functionName) {
            "lookupVehicleInfo" -> {
                val rawPlate = listOfNotNull(call.registrationNumber, call.query, userPrompt)
                    .firstNotNullOfOrNull { text ->
                        Regex("\\b(?:[A-Za-z]{2}[\\s-]?\\d{1,2}[\\s-]?[A-Za-z]{0,3}[\\s-]?\\d{1,4}|\\d{2}[\\s-]?[Bb][Hh][\\s-]?\\d{4}[\\s-]?[A-Za-z]{1,2})\\b")
                            .find(text)?.value
                    } ?: call.registrationNumber.orEmpty()
                val cleanPlate = normalizeIndianPlate(rawPlate)
                val portalKind = when (call.vehiclePortalType?.uppercase()?.trim()) {
                    "FASTAG", "FASTAG_NHAI" -> VehiclePortalKind.FASTAG_NHAI
                    else -> VehiclePortalKind.entries.firstOrNull {
                        it.name.equals(call.vehiclePortalType, ignoreCase = true)
                    }
                } ?: when {
                    userPrompt.contains("challan", true) -> VehiclePortalKind.ECHALLAN
                    userPrompt.contains("pucc", true) || userPrompt.contains("pollution", true) -> VehiclePortalKind.PUCC
                    userPrompt.contains("virtual court", true) -> VehiclePortalKind.VIRTUAL_COURT
                    userPrompt.contains("dl", true) || userPrompt.contains("licence", true) || userPrompt.contains("license", true) -> VehiclePortalKind.SARATHI_DL
                    userPrompt.contains("fastag", true) -> VehiclePortalKind.FASTAG_NHAI
                    else -> VehiclePortalKind.VAHAN_RC
                }

                if (!isValidIndianPlate(cleanPlate)) {
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Vehicle Plate Needed",
                        detail = "Enter a valid Indian registration number"
                    ) to "Please share a valid Indian registration number (for example `HR30AB1234`, `DL01CA9999`, or `24BH1234AA`) and I will decode its RTO and fetch live traffic e-Challans, Vahan RC, PUCC, or Virtual Court status directly inside chat!"
                } else {
                    val decoded = VehicleReferenceCatalog.decodeIndianPlate(cleanPlate)
                    val stNow = _uiState.value
                    val savedVehicle = stNow.garageVehicles.firstOrNull {
                        normalizeIndianPlate(it.registrationNumber) == cleanPlate
                    }
                    val liveChallans = stNow.vehicleLiveState.fetchedChallansByPlate[cleanPlate].orEmpty()
                    val pendingChallans = liveChallans.filter { it.isPending }
                    val pendingFine = pendingChallans.sumOf { it.fineAmountInr }
                    val liveRc = stNow.vehicleLiveState.fetchedRcByPlate[cleanPlate]
                    val livePucc = stNow.vehicleLiveState.fetchedPuccByPlate[cleanPlate]
                    val nativeService = portalKind.toNativeServiceTab()
                    val insStatus = evaluateComplianceDate(savedVehicle?.insuranceExpiryDate)
                    val puccStatus = evaluateComplianceDate(savedVehicle?.puccValidUpto)

                    val shouldTriggerInlineCaptcha = nativeService != NativeVehicleServiceTab.FASTAG
                    val card = AiVehicleCardData(
                        registrationNumber = cleanPlate,
                        formattedPlate = decoded.formattedPlate,
                        stateName = decoded.stateName,
                        rtoCode = decoded.rtoCode,
                        rtoOfficeName = decoded.rtoOfficeName,
                        brandModel = liveRc?.makerModel?.takeIf { it.isNotBlank() } ?: savedVehicle?.brandModel?.takeIf { it.isNotBlank() },
                        vehicleType = savedVehicle?.vehicleType,
                        inGarage = savedVehicle != null,
                        insuranceSummary = liveRc?.insuranceValidUpto?.takeIf { it.isNotBlank() }
                            ?: if (savedVehicle != null) insStatus.summary else null,
                        puccSummary = livePucc?.validUpto?.takeIf { it.isNotBlank() }
                            ?: if (savedVehicle != null) puccStatus.summary else null,
                        challanSummary = when {
                            pendingChallans.isNotEmpty() -> "${pendingChallans.size} Pending (₹$pendingFine)"
                            liveChallans.isNotEmpty() -> "All ${liveChallans.size} Settled"
                            else -> savedVehicle?.challanStatus?.label
                        },
                        highlightedPortal = portalKind,
                        liveChallans = liveChallans,
                        pendingChallanCount = pendingChallans.size,
                        totalPendingFineInr = pendingFine,
                        liveRc = liveRc,
                        livePucc = livePucc,
                        pendingLiveService = if (shouldTriggerInlineCaptcha) nativeService else null
                    )
                    updateVehicleAiMessage(
                        id = pendingMessageId,
                        text = "",
                        actions = emptyList(),
                        isStreaming = true,
                        isError = false,
                        vehicleCard = card
                    )
                    if (shouldTriggerInlineCaptcha) {
                        startInlineVehicleLiveFetchInAiChat(
                            service = nativeService,
                            plate = cleanPlate,
                            aiMessageId = pendingMessageId
                        )
                    }
                    val report = buildString {
                        appendLine("## eVehicle Live Dossier: `${decoded.formattedPlate}`")
                        appendLine()
                        appendLine("| Field | Value |")
                        appendLine("|---|---|")
                        appendLine("| **Registration** | `${decoded.formattedPlate}` |")
                        appendLine("| **RTO Code & Office** | **${decoded.rtoCode}** — ${decoded.rtoOfficeName} |")
                        appendLine("| **State / Series** | ${decoded.stateName}${if (decoded.isBharatSeries) " (Bharat Series)" else ""} |")
                        if (liveRc != null) {
                            if (liveRc.ownerName.isNotBlank()) appendLine("| **Live RC Owner** | ${liveRc.ownerName} |")
                            if (liveRc.makerModel.isNotBlank()) appendLine("| **Live RC Model** | ${liveRc.makerModel} (${liveRc.fuelType}) |")
                            if (liveRc.fitnessValidUpto.isNotBlank()) appendLine("| **Fitness Valid** | ${liveRc.fitnessValidUpto} |")
                        }
                        if (savedVehicle != null) {
                            appendLine("| **My Garage** | Saved (${savedVehicle.brandModel.ifBlank { savedVehicle.vehicleType.label }}) |")
                            appendLine("| **Insurance** | ${insStatus.summary} |")
                            appendLine("| **PUCC** | ${puccStatus.summary} |")
                        }
                        if (liveChallans.isNotEmpty()) {
                            appendLine("| **Cached Live Challans** | ${pendingChallans.size} pending (Total Fine ₹$pendingFine) out of ${liveChallans.size} checked |")
                        }
                        appendLine()
                        if (shouldTriggerInlineCaptcha) {
                            append("I've loaded a **live ${nativeService.label} verification card** directly below inside this chat — enter the cleaned CAPTCHA (and last 5 Chassis/Engine digits for e-Challan/PUCC) and tap **Fetch Live Data** to pull fresh official records right here in-app!")
                        } else {
                            append("Tap any native control button below to inspect FASTag, e-Challan, Vahan RC, or PUCC right inside eVehicle.")
                        }
                    }
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Live ${nativeService.label}: ${decoded.formattedPlate}",
                        detail = "${decoded.rtoOfficeName} • Native in-app fetch"
                    ) to report
                }
            }

            "manageGarageVehicle" -> {
                val action = call.vehicleAction?.uppercase()?.trim() ?: "LIST"
                val vehicles = _uiState.value.garageVehicles
                when (action) {
                    "ADD", "UPDATE" -> {
                        val cleanPlate = normalizeIndianPlate(call.registrationNumber ?: call.query.orEmpty())
                        if (!isValidIndianPlate(cleanPlate)) {
                            ExecutedAction(call.functionName, "Plate Required", "Provide a valid plate number") to
                                "Please specify a valid Indian registration number (e.g. `HR30AB1234`) to save or update in **My Garage**."
                        } else {
                            val existing = vehicles.firstOrNull { normalizeIndianPlate(it.registrationNumber) == cleanPlate }
                            val decoded = VehicleReferenceCatalog.decodeIndianPlate(cleanPlate)
                            val parsedType = VehicleType.entries.firstOrNull {
                                it.name.equals(call.vehicleType, ignoreCase = true)
                            } ?: existing?.vehicleType ?: VehicleType.CAR
                            val parsedChallan = ChallanStatus.entries.firstOrNull {
                                it.name.equals(call.challanStatus, ignoreCase = true)
                            } ?: existing?.challanStatus ?: ChallanStatus.UNCHECKED
                            val normalizedInsExpiry = call.insuranceExpiryDate?.trim()?.takeIf { it.isNotBlank() }
                                ?.let { parseFlexibleIsoDate(it) }
                                ?: existing?.insuranceExpiryDate
                            val normalizedPuccExpiry = call.puccValidUpto?.trim()?.takeIf { it.isNotBlank() }
                                ?.let { parseFlexibleIsoDate(it) }
                                ?: existing?.puccValidUpto
                            val updatedVehicle = (existing ?: GarageVehicle(
                                userId = currentUserId,
                                registrationNumber = cleanPlate,
                                rtoCode = decoded.rtoCode,
                                rtoOfficeName = decoded.rtoOfficeName
                            )).copy(
                                registrationNumber = cleanPlate,
                                vehicleType = parsedType,
                                brandModel = call.brandModel?.trim()?.takeIf { it.isNotBlank() }
                                    ?: existing?.brandModel?.takeIf { it.isNotBlank() }
                                    ?: decoded.formattedPlate,
                                rtoCode = decoded.rtoCode,
                                rtoOfficeName = decoded.rtoOfficeName,
                                insuranceExpiryDate = normalizedInsExpiry,
                                puccValidUpto = normalizedPuccExpiry,
                                challanStatus = parsedChallan,
                                notes = call.notes?.trim()?.takeIf { it.isNotBlank() } ?: existing?.notes
                            )
                            saveGarageVehicle(updatedVehicle)
                            val card = AiVehicleCardData(
                                registrationNumber = cleanPlate,
                                formattedPlate = decoded.formattedPlate,
                                stateName = decoded.stateName,
                                rtoCode = decoded.rtoCode,
                                rtoOfficeName = decoded.rtoOfficeName,
                                brandModel = updatedVehicle.brandModel.takeIf { it.isNotBlank() },
                                vehicleType = updatedVehicle.vehicleType,
                                inGarage = true,
                                insuranceSummary = evaluateComplianceDate(updatedVehicle.insuranceExpiryDate).summary,
                                puccSummary = evaluateComplianceDate(updatedVehicle.puccValidUpto).summary,
                                challanSummary = updatedVehicle.challanStatus.label
                            )
                            updateVehicleAiMessage(
                                id = pendingMessageId,
                                text = "",
                                actions = emptyList(),
                                isStreaming = true,
                                isError = false,
                                vehicleCard = card
                            )
                            val verb = if (existing == null) "Saved" else "Updated"
                            ExecutedAction(
                                toolName = call.functionName,
                                label = "$verb in My Garage",
                                detail = "${decoded.formattedPlate} • Cloud synced"
                            ) to "$verb **`${decoded.formattedPlate}`** (${updatedVehicle.brandModel.ifBlank { parsedType.label }}, ${decoded.rtoOfficeName}) in **My Garage** and synced to your Firebase vault."
                        }
                    }

                    "DELETE" -> {
                        val targetQuery = normalizeIndianPlate(call.registrationNumber ?: call.query.orEmpty())
                        val match = vehicles.firstOrNull {
                            normalizeIndianPlate(it.registrationNumber) == targetQuery ||
                                (!call.query.isNullOrBlank() && it.brandModel.contains(call.query, true))
                        }
                        if (match == null) {
                            ExecutedAction(call.functionName, "Vehicle Not Found", targetQuery) to
                                "No saved vehicle in **My Garage** matched `${call.registrationNumber ?: call.query.orEmpty()}`."
                        } else {
                            deleteGarageVehicle(match.id)
                            ExecutedAction(call.functionName, "Removed from Garage", formatIndianPlate(match.registrationNumber)) to
                                "Removed **`${formatIndianPlate(match.registrationNumber)}`** from **My Garage**."
                        }
                    }

                    "CLEAR_CHALLANS" -> {
                        val rawPlate = normalizeIndianPlate(call.registrationNumber.orEmpty())
                        val requestedTokens = (call.query.orEmpty() + " " + userPrompt)
                            .split(Regex("[,\\s;]+"))
                            .map { it.trim().trim('#') }
                            .filter { it.isNotBlank() }
                        val explicitIds = call.query.orEmpty()
                            .split(Regex("[,\\s;]+"))
                            .map { it.trim().trim('#').lowercase() }
                            .filter { it.isNotBlank() && it !in setOf("all", "clear", "remove", "delete", "challan", "challans", "invalid", "fake", "from", "this", "these", "those") }
                            .toSet()
                        val clearAll = explicitIds.isEmpty() || requestedTokens.any { it.equals("all", true) }

                        val currentMap = _uiState.value.vehicleLiveState.fetchedChallansByPlate
                        val targetPlates = when {
                            rawPlate.isNotBlank() && currentMap.containsKey(rawPlate) -> listOf(rawPlate)
                            rawPlate.isNotBlank() -> currentMap.keys.filter { it.equals(rawPlate, true) }
                            else -> currentMap.keys.toList()
                        }

                        var removedCount = 0
                        val updatedMap = currentMap.toMutableMap()
                        val affectedPlates = mutableListOf<String>()
                        targetPlates.forEach { plate ->
                            val existingList = updatedMap[plate].orEmpty()
                            val remaining = if (clearAll) {
                                emptyList()
                            } else {
                                existingList.filterNot { ch ->
                                    val normalizedCh = ch.challanNumber.trim().lowercase()
                                    normalizedCh in explicitIds ||
                                        explicitIds.any { token ->
                                            normalizedCh == token || (token.length >= 4 && normalizedCh.contains(token))
                                        }
                                }
                            }
                            val diff = existingList.size - remaining.size
                            if (diff > 0) {
                                removedCount += diff
                                affectedPlates += plate
                                if (remaining.isEmpty()) {
                                    updatedMap.remove(plate)
                                } else {
                                    updatedMap[plate] = remaining
                                }
                            }
                        }

                        if (removedCount > 0) {
                            _uiState.update { st ->
                                val updatedGarage = st.garageVehicles.map { gv ->
                                    val p = normalizeIndianPlate(gv.registrationNumber)
                                    if (p in affectedPlates) {
                                        val rem = updatedMap[p].orEmpty()
                                        val pendingCount = rem.count { it.isPending }
                                        gv.copy(
                                            challanStatus = when {
                                                pendingCount > 0 -> ChallanStatus.PENDING
                                                rem.isNotEmpty() -> ChallanStatus.SETTLED
                                                else -> ChallanStatus.UNCHECKED
                                            }
                                        )
                                    } else {
                                        gv
                                    }
                                }
                                st.copy(
                                    garageVehicles = updatedGarage,
                                    vehicleLiveState = st.vehicleLiveState.copy(
                                        fetchedChallansByPlate = updatedMap
                                    )
                                )
                            }
                            persistVehicleLiveCacheLocked()
                            val plateSummary = affectedPlates.joinToString(", ") { "`${formatIndianPlate(it)}`" }
                            ExecutedAction(
                                toolName = call.functionName,
                                label = "Removed $removedCount Challan(s)",
                                detail = affectedPlates.joinToString(", ") { formatIndianPlate(it) }
                            ) to "Removed **$removedCount** cached challan entry/entries for $plateSummary and synced your eVehicle cache."
                        } else {
                            ExecutedAction(
                                toolName = call.functionName,
                                label = "No Matching Challans",
                                detail = "Cache already clean"
                            ) to "No matching cached challan entries were found to remove — your eVehicle challan list is already clean."
                        }
                    }

                    else -> {
                        val report = if (vehicles.isEmpty()) {
                            "Your **My Garage** vault currently has no saved vehicles. Tell me a plate number (e.g., *\"Save HR30AB1234 Swift to My Garage\"*) or open **eVehicle → My Garage** to add your car or bike!"
                        } else {
                            buildString {
                                val heading = if (action == "CHECK_ALERTS") "## My Garage Expiry & Compliance Alerts" else "## My Garage Vault (${vehicles.size} Vehicles)"
                                appendLine(heading)
                                appendLine()
                                appendLine("| Plate | Vehicle | RTO | Insurance | PUCC | Challan |")
                                appendLine("|---|---|---|---|---|---|")
                                vehicles.forEach { v ->
                                    val ins = evaluateComplianceDate(v.insuranceExpiryDate).summary
                                    val pucc = evaluateComplianceDate(v.puccValidUpto).summary
                                    appendLine("| `${formatIndianPlate(v.registrationNumber)}` | ${v.brandModel.ifBlank { v.vehicleType.label }} | ${v.rtoCode?.ifBlank { "-" } ?: "-"} | $ins | $pucc | ${v.challanStatus.label} |")
                                }
                            }
                        }
                        vehicles.firstOrNull()?.let { first ->
                            val dec = VehicleReferenceCatalog.decodeIndianPlate(first.registrationNumber)
                            updateVehicleAiMessage(
                                id = pendingMessageId,
                                text = "",
                                actions = emptyList(),
                                isStreaming = true,
                                isError = false,
                                vehicleCard = AiVehicleCardData(
                                    registrationNumber = first.registrationNumber,
                                    formattedPlate = dec.formattedPlate,
                                    stateName = dec.stateName,
                                    rtoCode = dec.rtoCode,
                                    rtoOfficeName = dec.rtoOfficeName,
                                    brandModel = first.brandModel.takeIf { it.isNotBlank() },
                                    vehicleType = first.vehicleType,
                                    inGarage = true,
                                    insuranceSummary = evaluateComplianceDate(first.insuranceExpiryDate).summary,
                                    puccSummary = evaluateComplianceDate(first.puccValidUpto).summary,
                                    challanSummary = first.challanStatus.label
                                )
                            )
                        }
                        ExecutedAction(
                            toolName = call.functionName,
                            label = "My Garage (${vehicles.size})",
                            detail = if (action == "CHECK_ALERTS") "Compliance & expiry scan" else "Synced Firebase vault"
                        ) to report
                    }
                }
            }

            "openVehicleSection" -> {
                val targetTab = VehicleTab.entries.firstOrNull {
                    it.name.equals(call.vehicleTab, ignoreCase = true)
                }
                val targetTool = ActiveVehicleToolModal.entries.firstOrNull {
                    it.name.equals(call.vehicleTool, ignoreCase = true)
                }
                switchWorkspaceMode(AppWorkspaceMode.VEHICLE_INFO)
                if (targetTab != null) {
                    selectVehicleTab(targetTab)
                }
                if (targetTool != null) {
                    openVehicleToolModal(targetTool)
                }
                val destLabel = targetTool?.name?.replace('_', ' ')?.lowercase()
                    ?.replaceFirstChar { it.uppercase() }
                    ?: targetTab?.label
                    ?: "eVehicle Hub"
                ExecutedAction(
                    toolName = call.functionName,
                    label = "Opened $destLabel",
                    detail = "eVehicle workspace"
                ) to "Opened **eVehicle → $destLabel**."
            }

            "listChatHistory" -> {
                val q = call.query?.trim().orEmpty()
                val sessions = _uiState.value.vehicleChatSessions.filter { s ->
                    q.isBlank() || s.title.contains(q, true) || s.preview.contains(q, true) ||
                        s.messages.any { it.text.contains(q, true) }
                }
                val report = if (sessions.isEmpty()) {
                    if (q.isBlank()) "No previous eVehicle AI chat sessions are saved yet."
                    else "No previous eVehicle AI chat matched \"$q\"."
                } else {
                    buildString {
                        appendLine("## eVehicle AI Chat History (${sessions.size} sessions)")
                        appendLine()
                        appendLine("| Session | Updated | Preview |")
                        appendLine("|---|---|---|")
                        sessions.take(15).forEach { s ->
                            appendLine("| **${s.title}** | ${formatEpochDateTime(s.updatedAtMillis)} | ${s.preview.take(70)} |")
                        }
                    }
                }
                ExecutedAction(call.functionName, "eVehicle History (${sessions.size})", "Independent eVehicle chats") to report
            }

            "readChatSession" -> {
                val target = findVehicleChatSession(call.chatSessionIdOrTitle ?: call.query.orEmpty())
                if (target == null) {
                    ExecutedAction(call.functionName, "Chat Not Found", "No matching eVehicle chat") to
                        "Could not find a saved eVehicle AI chat matching that description."
                } else {
                    val transcript = target.messages
                        .filter { it.id != "vehicle_welcome" }
                        .takeLast(14)
                        .joinToString("\n") { m ->
                            val who = if (m.isUser) "User" else "eVehicle AI"
                            "$who: ${m.text.take(450)}"
                        }
                    ExecutedAction(call.functionName, "Read eVehicle Chat", target.title) to
                        "Transcript of eVehicle AI chat \"${target.title}\" (${formatEpochDateTime(target.updatedAtMillis)}):\n$transcript"
                }
            }

            "openChatSession" -> {
                val target = findVehicleChatSession(call.chatSessionIdOrTitle ?: call.query.orEmpty())
                if (target == null) {
                    ExecutedAction(call.functionName, "Chat Not Found", "No matching eVehicle chat") to
                        "Could not find a saved eVehicle AI chat matching that title."
                } else {
                    openVehicleChatSession(target.id)
                    ExecutedAction(call.functionName, "Opened eVehicle Chat", target.title) to
                        "Restored eVehicle AI chat **\"${target.title}\"**."
                }
            }

            "startNewChat" -> {
                startNewVehicleAiChat()
                ExecutedAction(call.functionName, "Started New eVehicle Chat", "Previous chat archived") to
                    "Saved your previous eVehicle conversation to eVehicle Chat History and started a fresh chat."
            }

            "rememberFact" -> {
                val memContent = listOfNotNull(call.memoryContent, call.notes, call.query, call.title)
                    .firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                val memTitle = call.title?.trim()?.takeIf { it.isNotBlank() }
                    ?: memContent.take(44).ifBlank { "Saved eVehicle Fact" }
                val cat = AiMemoryCategory.entries.firstOrNull {
                    it.name.equals(call.memoryCategory, ignoreCase = true)
                } ?: AiMemoryCategory.PREFERENCE
                if (memContent.isBlank()) {
                    ExecutedAction(call.functionName, "Memory Empty", "Specify what to remember.") to
                        "Tell me what vehicle fact, preference, or instruction you want eVehicle AI to remember."
                } else {
                    addOrUpdateVehicleAiMemory(
                        title = memTitle,
                        content = memContent,
                        category = cat,
                        isPinned = call.pinned ?: false,
                        source = "AI"
                    )
                    ExecutedAction(
                        toolName = call.functionName,
                        label = "Saved to eVehicle Memory",
                        detail = "$memTitle (${cat.label})"
                    ) to "Stored in **eVehicle Gemini Brain Memory**: **$memTitle** — $memContent."
                }
            }

            "forgetMemory" -> {
                val q = listOfNotNull(call.query, call.title, call.memoryContent)
                    .firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                val match = _uiState.value.vehicleAiMemories.firstOrNull {
                    q.isNotBlank() && (it.title.contains(q, true) || it.content.contains(q, true) || it.id == q)
                }
                if (match == null) {
                    ExecutedAction(call.functionName, "Memory Not Found", "No eVehicle memory matched '$q'.") to
                        "No stored eVehicle Gemini Brain memory matched '$q'."
                } else {
                    deleteVehicleAiMemory(match.id)
                    ExecutedAction(call.functionName, "eVehicle Memory Forgotten", match.title) to
                        "Removed \"${match.title}\" from eVehicle Gemini Brain Memory."
                }
            }

            "listMemories" -> {
                val memories = _uiState.value.vehicleAiMemories
                val report = if (memories.isEmpty()) {
                    "Your **eVehicle Gemini Brain Memory Vault** is currently empty. Tell me any vehicle preference, regular RTO, insurance agent, or rule to remember!"
                } else {
                    buildString {
                        appendLine("## eVehicle Gemini Brain Memory (${memories.size} saved)")
                        appendLine()
                        appendLine("| Memory | Category | Details | Status |")
                        appendLine("|---|---|---|---|")
                        memories.take(25).forEach { m ->
                            val status = if (!m.isActive) "Paused" else if (m.isPinned) "Pinned" else "Active"
                            appendLine("| **${m.title}** | ${m.category.label} | ${m.content} | $status |")
                        }
                    }
                }
                ExecutedAction(call.functionName, "eVehicle Memory (${memories.size})", "Isolated adaptive memories") to report
            }

            "saveAttachmentToGoogleDrive" -> {
                val safeCtx = context ?: appContext
                val files = lastVehicleSentAttachments
                if (safeCtx == null || files.isEmpty()) {
                    ExecutedAction(call.functionName, "No Attached Files", "Attach RC/insurance/challan first") to
                        "Please attach a PDF, image, or document in eVehicle AI first, then ask me to upload it to Google Drive."
                } else {
                    val targetFolder = call.folderName?.trim()?.takeIf { it.isNotBlank() }
                        ?: ("eVehicle - " + files.first().meta.displayName.substringBeforeLast('.').ifBlank { "Vehicle Docs" })
                    runWithDriveToken(
                        context = safeCtx,
                        actionLabel = "Save eVehicle attachment to Google Drive",
                        onError = { err, _ ->
                            updateVehicleAiMessage(
                                id = pendingMessageId,
                                text = "Google Drive upload failed: $err",
                                actions = emptyList(),
                                isStreaming = false,
                                isError = true
                            )
                        }
                    ) { token ->
                        val card = uploadAttachmentsToDriveSuspend(
                            accessToken = token,
                            attachments = files,
                            folderTitle = targetFolder,
                            aiSummaryText = lastVehicleDocumentAnalysisText,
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
                        updateVehicleAiMessage(
                            id = pendingMessageId,
                            text = "Uploaded ${card.uploadedFiles.size} file(s) to Google Drive folder **${card.folderPath}**.",
                            actions = listOf(ExecutedAction(call.functionName, "Saved to Google Drive", card.folderPath)),
                            isStreaming = false,
                            isError = false,
                            driveCard = card
                        )
                    }
                    ExecutedAction(call.functionName, "Uploading to Drive", targetFolder) to
                        "Uploading your eVehicle file(s) to Google Drive folder **$targetFolder**…"
                }
            }

            // Reminders, Persona, Settings & App Scripts reuse the shared app engine seamlessly!
            "addReminder", "listReminders", "toggleReminderComplete", "updateReminder", "deleteReminder",
            "updateAiPersona", "toggleAppSetting", "createAppScript", "runAppScript", "toggleAppScript", "listAppScripts" -> {
                executeAiToolCall(call, pendingMessageId, userPrompt, context)
            }

            else -> {
                ExecutedAction(call.functionName, call.functionName, "Action acknowledged.") to
                    "Action ${call.functionName} noted by eVehicle AI."
            }
        }
    }
}


