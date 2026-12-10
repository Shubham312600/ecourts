package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiAttachmentKind
import com.example.data.AiChatAttachment
import com.example.data.AiChatMessage
import com.example.data.AiChatSession
import com.example.data.AiDriveUploadCard
import com.example.data.AiOrderExplanationCard
import com.example.data.AiPendingCaseLookup
import com.example.data.AppCustomizationConfig
import com.example.data.AppExtensionScript
import com.example.data.AppTab
import com.example.data.CaseStatusFilter
import com.example.data.CourtTier
import com.example.data.DirectoryCaseRecord
import com.example.data.DriveConnectionState
import com.example.data.DynamicUiButtonPlacement
import com.example.data.ExecutedAction
import com.example.data.InjectedUiButton
import com.example.data.SavedCase
import com.example.data.ScriptTriggerEvent
import com.example.drive.CLOUD_DRIVE_API_ENABLE_URL
import com.example.drive.CLOUD_OAUTH_AUDIENCE_URL
import com.example.drive.LocalCaseVaultManager
import com.example.firebase.AppCheckDiagnostics
import com.example.network.ECourtsSessionDiagnostics
import com.example.pdf.CourtOrderPdfExporter
import com.example.pdf.LegalDocumentExporter
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import com.example.shortcuts.AppShortcut
import com.example.ui.components.AdaptiveQuickActionManager
import com.example.ui.components.AiJudgeCommandCenterHero
import com.example.ui.components.AnimatedAiRespondingHeader
import com.example.ui.components.AnimatedNeuralSendLoader
import com.example.ui.components.AppLauncherManager
import com.example.ui.components.AppSelectionDialog
import com.example.ui.components.AudioOptionsDialog
import com.example.ui.components.CompactAiJudgeCompanionBar
import com.example.ui.components.InlineLegalDocumentPreviewCard
import com.example.ui.components.InteractiveShortcutSignPadCard
import com.example.ui.components.JudicialAiAvatarBadge
import com.example.ui.components.JudicialAiThinkingVisualizer
import com.example.ui.components.JudicialGoldenCrest
import com.example.ui.components.JudicialScalesCornerAccent
import com.example.ui.components.JudicialWatermarkBackdrop
import com.example.ui.components.LegalDocumentStudioDialog
import com.example.ui.components.PulsingLiveDot
import com.example.ui.components.RichAiResponseContent
import com.example.ui.components.SmartActionButton
import com.example.ui.components.SmartActionLauncherState
import com.example.ui.components.SmartActionType
import com.example.ui.components.SmartMainButtonDispatch
import com.example.ui.components.StaggeredEntranceItem
import com.example.ui.components.animatedJudicialBorderGlow
import com.example.ui.components.drawCourtDomeArchitecture
import com.example.ui.components.drawHeaderCyanWave
import com.example.ui.components.pressSpringScale
import com.example.ui.components.rememberAiJudgeStateController
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonDocket
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGrant
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.JudicialNavy
import com.example.ui.theme.JudicialNavyLight
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.OnJudicialNavy
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TurquoiseAccent
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.layout.heightIn

private data class QuickCommand(
    val label: String,
    val prompt: String,
    val icon: ImageVector,
    val iconTint: Color
)

@Composable
fun AiAssistantScreen(
    courtTier: CourtTier,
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
    savedCases: List<SavedCase>,
    messages: List<AiChatMessage>,
    isBusy: Boolean,
    voiceAutoSend: Boolean,
    lastAiErrorRaw: String?,
    activeAiEngineLabel: String,
    hasPersonalGeminiApiKey: Boolean,
    maskedPersonalGeminiApiKey: String,
    isTestingAiConnection: Boolean,
    aiConnectionTestResult: String?,
    sessionDiagnostics: ECourtsSessionDiagnostics,
    pendingLookup: AiPendingCaseLookup?,
    captchaBitmap: Bitmap?,
    aiCaptchaInput: String,
    isLoadingCaptcha: Boolean,
    driveState: DriveConnectionState,
    pendingAttachments: List<AiChatAttachment>,
    isLoadingAttachments: Boolean,
    onSelectState: (String) -> Unit,
    onSelectDistrict: (String) -> Unit,
    onSelectComplex: (String) -> Unit,
    onConfirmLookupCourt: () -> Unit,
    onEditLookupCourt: () -> Unit,
    onUpdateLookupQuery: (String) -> Unit,
    onUpdateLookupYear: (String) -> Unit,
    onUpdateLookupUnderSection: (String) -> Unit,
    onUpdateLookupCaveatee: (String) -> Unit,
    onUpdateLookupStatusFilter: (CaseStatusFilter) -> Unit,
    onUpdateLookupCaseType: (String) -> Unit,
    onUpdateLookupPoliceStation: (String) -> Unit,
    onUpdateLookupAct: (String) -> Unit,
    onRetryLookupDropdownSync: () -> Unit,
    onAiCaptchaInputChange: (String) -> Unit,
    onRefreshAiCaptcha: () -> Unit,
    onSubmitAiLookupCaptcha: () -> Unit,
    onCancelAiLookup: () -> Unit,
    onOpenCaseDetailsFromAiResult: (DirectoryCaseRecord) -> Unit,
    onExplainOrderFromAiResult: (DirectoryCaseRecord) -> Unit,
    onViewOrderInApp: (String, Int) -> Unit,
    onDownloadOrderToDevice: (String, Int) -> Unit,
    onSaveOrderCardToDrive: (String, Int) -> Unit,
    onExplainOlderOrder: (String, Int) -> Unit,
    onOpenCaseHistoryByCnr: (String) -> Unit,
    onPickAttachments: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onConnectGoogleDrive: () -> Unit,
    onSavePendingToCaseVault: (String) -> Unit,
    onRetryPendingDriveUpload: (String) -> Unit,
    onSendPrompt: (String) -> Unit,
    onNavigateToTab: (AppTab) -> Unit,
    onTestAiConnection: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onVoiceError: (String) -> Unit,
    chatSessions: List<AiChatSession> = emptyList(),
    activeChatSessionId: String = "",
    onOpenChatSession: (String) -> Unit = {},
    onStartNewChat: () -> Unit = {},
    onDeleteChatSession: (String) -> Unit = {},
    onAskAiAboutChatSession: (AiChatSession) -> Unit = {},
    onUpdateChatMessageText: (String, String) -> Unit = { _, _ -> },
    appConfig: AppCustomizationConfig = AppCustomizationConfig(),
    aiMemoriesCount: Int = 0,
    quickActionScripts: List<AppExtensionScript> = emptyList(),
    onOpenAiMemory: () -> Unit = {},
    onOpenAppScripts: () -> Unit = {},
    onRunAppScript: (String) -> Unit = {},
    injectedUiButtons: List<InjectedUiButton> = emptyList(),
    onTriggerInjectedUiButton: (String) -> Unit = {},
    aiPromptDraft: String = "",
    onAiPromptDraftChange: (String) -> Unit = {},
    smartActionState: SmartActionLauncherState = SmartActionLauncherState(),
    onRecordSmartActionUsed: (SmartActionType) -> Unit = {},
    onSelectSmartLauncherApp: (packageName: String, appName: String, activityName: String) -> Unit = { _, _, _ -> },
    onToggleVoiceAutoSend: (Boolean) -> Unit = {},
    onToggleAudioAutoRead: (Boolean) -> Unit = {},
    onAudioSpeechRateChange: (Float) -> Unit = {},
    onVoiceLanguageTagChange: (String) -> Unit = {},
    voiceAutoLaunchToken: Long = 0L,
    onConsumeVoiceAutoLaunchToken: () -> Unit = {},
    shortcuts: List<AppShortcut> = emptyList(),
    currentCourtHall: String = "",
    onExecuteShortcut: (AppShortcut) -> Unit = {},
    onAssignGestureSign: (String, String?) -> Unit = { _, _ -> },
    onCreateShortcutWithSign: (AppShortcut, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var inputText by rememberSaveable { mutableStateOf(aiPromptDraft) }
    LaunchedEffect(aiPromptDraft) {
        if (aiPromptDraft.isNotEmpty() && aiPromptDraft != inputText) {
            inputText = aiPromptDraft
        }
    }
    var isVoiceListeningActive by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var showChatHistoryDialog by remember { mutableStateOf(false) }
    var isSmartActionMenuOpen by remember { mutableStateOf(false) }
    var showAudioOptionsDialog by remember { mutableStateOf(false) }
    var showAppLauncherDialog by remember { mutableStateOf(false) }
    var selectedAppIconBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var lastAppLaunchMs by remember { mutableLongStateOf(0L) }
    var isTtsReady by remember { mutableStateOf(false) }
    var isTtsSpeaking by remember { mutableStateOf(false) }
    var lastAutoReadMessageId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    // Android Back always closes the Smart Action dropdown first before leaving the screen
    BackHandler(enabled = isSmartActionMenuOpen) {
        isSmartActionMenuOpen = false
    }

    // Load current installed app icon safely off the main thread whenever saved package changes
    LaunchedEffect(smartActionState.selectedAppPackage) {
        val pkg = smartActionState.selectedAppPackage
        selectedAppIconBitmap = if (pkg.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                AppLauncherManager.loadAppIconBitmap(context, pkg)
            }
        }
    }

    // Manage real Android TextToSpeech lifecycle for Audio Options output
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        var engineRef: TextToSpeech? = null
        engineRef = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                runCatching {
                    engineRef?.language = Locale.getDefault()
                    engineRef?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            isTtsSpeaking = true
                        }
                        override fun onDone(utteranceId: String?) {
                            isTtsSpeaking = false
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            isTtsSpeaking = false
                        }
                    })
                }
                isTtsReady = true
            }
        }
        ttsEngine = engineRef
        onDispose {
            isTtsReady = false
            isTtsSpeaking = false
            runCatching {
                engineRef.stop()
                engineRef.shutdown()
            }
            ttsEngine = null
        }
    }

    fun speakTextAloud(rawText: String) {
        val cleaned = rawText
            .replace(Regex("[*#`>_~]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3500)
        if (cleaned.isBlank()) {
            onVoiceError("No AI response text available to read aloud yet.")
            return
        }
        val engine = ttsEngine
        if (engine == null || !isTtsReady) {
            onVoiceError("Audio output (Text-to-Speech) is still initializing or unavailable on this device.")
            return
        }
        runCatching {
            val langTag = smartActionState.voiceLanguageTag
            if (langTag.isNotBlank()) {
                engine.language = Locale.forLanguageTag(langTag)
            }
            engine.setSpeechRate(smartActionState.audioSpeechRate.coerceIn(0.70f, 1.50f))
            engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "ecourts_ai_${System.currentTimeMillis()}")
        }.onFailure {
            isTtsSpeaking = false
            onVoiceError("Could not play audio output on this device.")
        }
    }

    fun stopSpeakingAloud() {
        runCatching { ttsEngine?.stop() }
        isTtsSpeaking = false
    }

    val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    val todaysCount = savedCases.count { it.nextHearingDate == todayIso }
    val jurisdictionLabel = listOf(currentState, currentDistrict).filter { it.isNotBlank() }.joinToString(", ")
        .ifBlank { "Syncing live…" }

    val quickCommands = listOf(
        QuickCommand(
            label = "Today's Brief",
            prompt = "Give me my Morning Court Docket Brief for $todayIso with today's hearings, pending reminders, and urgent preparation steps",
            icon = Icons.Filled.Today,
            iconTint = Color(0xFFF5A623)
        ),
        QuickCommand(
            label = "Order by CNR",
            prompt = "Get the latest court order copy and explain it for CNR ",
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            iconTint = Color(0xFFE69A1A)
        ),
        QuickCommand(
            label = "Search by Party",
            prompt = "Find case details and latest order for party name ",
            icon = Icons.Filled.Search,
            iconTint = RoyalBlue
        ),
        QuickCommand(
            label = "Save to Drive",
            prompt = "Make a DOCX with case details and latest order and save it to Google Drive in the case title folder",
            icon = Icons.Filled.CalendarMonth,
            iconTint = Color(0xFF6B4FE0)
        ),
        QuickCommand(
            label = "Cases on Date",
            prompt = "Tell me total number of cases on $todayIso",
            icon = Icons.Filled.Today,
            iconTint = ElectricBlue
        ),
        QuickCommand(
            label = "Mark Holiday",
            prompt = "Mark holiday on calendar for ${LocalDate.now().plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)} with reason ",
            icon = Icons.Filled.EventBusy,
            iconTint = ErrorRed
        ),
        QuickCommand(
            label = "Search by FIR",
            prompt = "Find case details and order for FIR number ",
            icon = Icons.Filled.Shield,
            iconTint = RoyalBlue
        ),
        QuickCommand(
            label = "Today's Hearings",
            prompt = "Show my cases scheduled for today ($todayIso) and open the calendar",
            icon = Icons.Filled.Today,
            iconTint = SuccessGreen
        ),
        QuickCommand(
            label = "Prepare Civil Cause List",
            prompt = "Prepare today's live civil cause list for ${currentState.ifBlank { "current state" }} ${currentDistrict.ifBlank { "" }}".trim(),
            icon = Icons.Filled.Description,
            iconTint = DeepJudicialNavy
        ),
        QuickCommand(
            label = "Add Reminder",
            prompt = "Add a reminder for $todayIso at 10:00 AM to ",
            icon = Icons.Filled.NotificationsActive,
            iconTint = TurquoiseAccent
        ),
        QuickCommand(
            label = "Chat History",
            prompt = "Show my previous AI chats and summarize what we discussed",
            icon = Icons.Filled.History,
            iconTint = RoyalBlue
        ),
        QuickCommand(
            label = when (courtTier) {
                CourtTier.DISTRICT_COURT -> "Switch to High Court"
                CourtTier.HIGH_COURT -> "Switch to Supreme Court"
                CourtTier.SUPREME_COURT -> "Switch to District Court"
            },
            prompt = when (courtTier) {
                CourtTier.DISTRICT_COURT -> "Switch to High Court"
                CourtTier.HIGH_COURT -> "Switch to Supreme Court"
                CourtTier.SUPREME_COURT -> "Switch to District Court"
            },
            icon = Icons.Filled.SwapHoriz,
            iconTint = TurquoiseAccent
        )
    )

    val prefillChipLabels = setOf("Order by CNR", "Search by Party", "Search by FIR", "Mark Holiday", "Add Reminder")

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isVoiceListeningActive = false
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                if (voiceAutoSend) {
                    onSendPrompt(spoken)
                } else {
                    inputText = spoken
                }
            }
        }
    }

    var studioDocumentState by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }

    // Event-driven AI Judge state controller bound directly to real app events
    val lastMsg = messages.lastOrNull()
    val lastAiMsg = messages.lastOrNull { !it.isUser && it.id != "welcome" }
    val isLastThinkingPlaceholder = lastMsg != null && !lastMsg.isUser && lastMsg.isStreaming && (
        lastMsg.text.isBlank() ||
            lastMsg.text.startsWith("Drafting your") ||
            lastMsg.text.startsWith("Loading official") ||
            lastMsg.text.startsWith("Reading court order") ||
            lastMsg.text.startsWith("Executing") ||
            lastMsg.text.startsWith("Analyzing ") ||
            lastMsg.text.startsWith("Fetching ")
        )
    val lastUserPromptLower = messages.lastOrNull { it.isUser }?.text?.lowercase().orEmpty()
    val isSearchContextActive = pendingLookup != null || (
        isBusy && (
            lastUserPromptLower.contains("search") ||
                lastUserPromptLower.contains("find") ||
                lastUserPromptLower.contains("cause list") ||
                lastUserPromptLower.contains("order") ||
                lastUserPromptLower.contains("status") ||
                lastUserPromptLower.contains("cnr") ||
                lastUserPromptLower.contains("section") ||
                lastUserPromptLower.contains("bns") ||
                lastUserPromptLower.contains("ipc")
            )
        )
    val latestActionSuccessKey = remember(lastAiMsg?.id, lastAiMsg?.actions?.size, lastAiMsg?.isStreaming) {
        if (lastAiMsg != null && !lastAiMsg.isStreaming && !lastAiMsg.isError && lastAiMsg.actions.isNotEmpty()) {
            "${lastAiMsg.id}_${lastAiMsg.actions.size}"
        } else null
    }
    val latestResponseKey = remember(lastAiMsg?.id, lastAiMsg?.isStreaming) {
        if (lastAiMsg != null && !lastAiMsg.isStreaming && !lastAiMsg.isError && lastAiMsg.text.isNotBlank()) {
            lastAiMsg.id
        } else null
    }
    // Auto-read completed AI responses aloud when user explicitly enabled Auto-Read in Audio Options
    LaunchedEffect(latestResponseKey, smartActionState.audioAutoReadEnabled, isTtsReady) {
        val msg = lastAiMsg
        if (smartActionState.audioAutoReadEnabled &&
            isTtsReady &&
            msg != null &&
            latestResponseKey != null &&
            latestResponseKey != lastAutoReadMessageId
        ) {
            lastAutoReadMessageId = latestResponseKey
            speakTextAloud(msg.text)
        }
    }

    fun launchVoiceCommandIntent() {
        val langTag = smartActionState.voiceLanguageTag
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                if (langTag.isNotBlank()) langTag else Locale.getDefault().toLanguageTag()
            )
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your eCourts AI command…")
        }
        try {
            isVoiceListeningActive = true
            onRecordSmartActionUsed(SmartActionType.AUDIO)
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            isVoiceListeningActive = false
            onVoiceError("Voice recognition is unavailable on this device.")
        }
    }

    LaunchedEffect(voiceAutoLaunchToken) {
        if (voiceAutoLaunchToken > 0L) {
            onConsumeVoiceAutoLaunchToken()
            launchVoiceCommandIntent()
        }
    }

    fun triggerAttachmentPicker() {
        if (isLoadingAttachments) return
        if (pendingAttachments.size >= 3) {
            onVoiceError("Maximum 3 attachments per message reached.")
            return
        }
        onRecordSmartActionUsed(SmartActionType.ATTACHMENT)
        onPickAttachments()
    }

    fun triggerSavedAppLaunch() {
        val now = System.currentTimeMillis()
        if (AdaptiveQuickActionManager.isLaunchDebounced(now, lastAppLaunchMs)) return
        val pkg = smartActionState.selectedAppPackage
        val label = smartActionState.selectedAppLabel
        val activity = smartActionState.selectedAppActivity
        if (pkg.isBlank() || !AppLauncherManager.isAppLaunchable(context, pkg)) {
            onVoiceError(
                if (label.isNotBlank()) {
                    "$label is no longer installed. Please select another app."
                } else {
                    "Select an app to launch."
                }
            )
            showAppLauncherDialog = true
            return
        }
        lastAppLaunchMs = now
        AppLauncherManager.launchApp(context, pkg, label, activity)
            .onSuccess {
                onRecordSmartActionUsed(SmartActionType.APP_LAUNCHER)
            }
            .onFailure { err ->
                onVoiceError(err.message ?: "Unable to launch $label.")
                showAppLauncherDialog = true
            }
    }

    val judgeController = rememberAiJudgeStateController(
        isBusy = isBusy,
        isStreaming = lastMsg?.isStreaming == true && !isLastThinkingPlaceholder,
        isThinkingPlaceholder = isLastThinkingPlaceholder,
        isSearching = isSearchContextActive,
        isTyping = inputText.isNotBlank(),
        isVoiceActive = isVoiceListeningActive,
        hasLatestError = lastAiMsg?.isError == true,
        latestActionSuccessKey = latestActionSuccessKey,
        latestResponseKey = latestResponseKey
    )
    val isFreshHomeHero = messages.size <= 1 && pendingLookup == null && !isBusy

    LaunchedEffect(
        messages.size,
        messages.lastOrNull()?.text?.length,
        messages.lastOrNull()?.isStreaming,
        messages.lastOrNull()?.searchResultsCard != null,
        messages.lastOrNull()?.orderCard != null,
        isBusy,
        pendingLookup?.messageId,
        pendingLookup?.step,
        captchaBitmap != null
    ) {
        val totalItems = messages.size + if (pendingLookup != null) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    val ecColors = LocalECourtsColors.current
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val showHeroScene = appConfig.showAiJudgeBanner

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Judicial AI Command Center Banner (seamless continuation of ECourtsTopBar)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
                .background(
                    Brush.linearGradient(
                        colors = listOf(DeepJudicialNavy, PremiumNavy, Color(0xFF0A2E75))
                    )
                )
        ) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .clipToBounds()
            ) {
                val w = size.width
                val h = size.height
                if (w <= 2f || h <= 2f) return@Canvas
                val glowRadius = (w * 0.42f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElectricBlue.copy(alpha = 0.28f), ElectricBlue.copy(alpha = 0f)),
                        center = Offset(w * 0.80f, h * 0.45f),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(w * 0.80f, h * 0.45f)
                )
                drawCourtDomeArchitecture(
                    originX = w * 0.58f,
                    baseY = h - 10.dp.toPx(),
                    archWidth = w * 0.44f,
                    archHeight = h * 0.78f,
                    primaryColor = Color(0xFF42A5F5).copy(alpha = 0.16f),
                    accentColor = Color(0xFFB5E4FF).copy(alpha = 0.26f),
                    windowColor = DeepJudicialNavy.copy(alpha = 0.48f)
                )
                drawHeaderCyanWave(w, h)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 12.dp,
                        top = if (isImeVisible) 4.dp else 6.dp,
                        bottom = if (isImeVisible) 10.dp else 20.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isImeVisible) 6.dp else 10.dp)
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
                        JudicialGoldenCrest(size = 44.dp)
                        Box(
                            modifier = Modifier
                                .width(1.2.dp)
                                .height(38.dp)
                                .background(PureWhite.copy(alpha = 0.48f))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI Command Center",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${courtTier.label} • $jurisdictionLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val hasDiagError = lastAiErrorRaw != null || AppCheckDiagnostics.lastInitError != null
                        Surface(
                            shape = CircleShape,
                            color = if (hasDiagError) ErrorRed.copy(alpha = 0.28f) else Color(0xFF0A2454).copy(alpha = 0.86f),
                            border = BorderStroke(
                                1.1.dp,
                                if (hasDiagError) Color(0xFFFFB4AB).copy(alpha = 0.8f) else PureWhite.copy(alpha = 0.32f)
                            ),
                            modifier = Modifier
                                .size(40.dp)
                                .clickable { showDiagnosticsDialog = true }
                                .testTag("ai_diagnostics_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = "AI & App Check Diagnostics",
                                    tint = if (hasDiagError) Color(0xFFFFB4AB) else PureWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF0A2454).copy(alpha = 0.86f),
                            border = BorderStroke(1.2.dp, Color(0xFF2CD889)),
                            modifier = Modifier
                                .pressSpringScale(0.95f)
                                .clickable { onNavigateToTab(AppTab.MY_CASES) }
                                .testTag("ai_today_hearings_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                PulsingLiveDot(
                                    color = Color(0xFF2CE88D),
                                    size = 7.dp
                                )
                                Text(
                                    text = if (todaysCount > 0) "$todaysCount Today" else "Today",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF56F5AB)
                                )
                            }
                        }
                    }
                }

                // Chat History & New Chat action bar inside the Judicial AI banner (collapsed while typing so IME never crushes chat)
                val activeSession = chatSessions.firstOrNull { it.id == activeChatSessionId }
                if (!isImeVisible && appConfig.showAiHistoryControls) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF0D2E6B).copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .pressSpringScale(0.97f)
                            .clickable { showChatHistoryDialog = true }
                            .testTag("ai_chat_history_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = "Open AI Chat History",
                                tint = CyanHighlight,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (activeSession != null) {
                                    "History (${chatSessions.size}) • ${activeSession.title}"
                                } else {
                                    "Chat History (${chatSessions.size})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ElectricBlue.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .pressSpringScale(0.95f, enabled = !isBusy)
                            .clickable(enabled = !isBusy, onClick = onStartNewChat)
                            .testTag("ai_new_chat_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddComment,
                                contentDescription = "Start New AI Chat",
                                tint = PureWhite,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "New",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                maxLines = 1
                            )
                        }
                    }

                    // Gemini Brain Memory Pill
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF0D2E6B).copy(alpha = 0.88f),
                        border = BorderStroke(
                            1.dp,
                            if (appConfig.adaptiveMemoryEnabled) BurnishedGold.copy(alpha = 0.85f) else PureWhite.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .pressSpringScale(0.94f)
                            .clickable(onClick = onOpenAiMemory)
                            .testTag("ai_memory_pill_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Psychology,
                                contentDescription = "Gemini Brain Memory",
                                tint = if (appConfig.adaptiveMemoryEnabled) BurnishedGold else PureWhite.copy(alpha = 0.6f),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "$aiMemoriesCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = PureWhite
                            )
                        }
                    }

                    // Chrome-Style App Scripts Pill
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF0D2E6B).copy(alpha = 0.88f),
                        border = BorderStroke(
                            1.dp,
                            if (appConfig.appScriptsEngineEnabled) CyanHighlight.copy(alpha = 0.85f) else PureWhite.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .pressSpringScale(0.94f)
                            .clickable(onClick = onOpenAppScripts)
                            .testTag("ai_scripts_pill_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Extension,
                                contentDescription = "App Scripts & Extensions",
                                tint = if (appConfig.appScriptsEngineEnabled) CyanHighlight else PureWhite.copy(alpha = 0.6f),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${quickActionScripts.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = PureWhite
                            )
                        }
                    }
                }
                }
            }
        }

        if (showChatHistoryDialog) {
            AiChatHistoryDialog(
                sessions = chatSessions,
                activeSessionId = activeChatSessionId,
                onDismiss = { showChatHistoryDialog = false },
                onStartNewChat = {
                    showChatHistoryDialog = false
                    onStartNewChat()
                },
                onOpenSession = { sessionId ->
                    showChatHistoryDialog = false
                    onOpenChatSession(sessionId)
                },
                onAskAiAboutSession = { session ->
                    showChatHistoryDialog = false
                    onAskAiAboutChatSession(session)
                },
                onDeleteSession = onDeleteChatSession
            )
        }

        if (showDiagnosticsDialog) {
            val reportText = buildString {
                appendLine("=== Live eCourts Session & Token ===")
                appendLine("Tier: ${sessionDiagnostics.tierLabel}")
                appendLine("Active Route: ${sessionDiagnostics.activeRoute}")
                appendLine("Transport: ${sessionDiagnostics.transportMode}")
                appendLine("Token Status: ${sessionDiagnostics.tokenStatus}")
                appendLine("Token Prefix: ${sessionDiagnostics.tokenPrefix} (${sessionDiagnostics.tokenSource})")
                appendLine("Token Rotations: ${sessionDiagnostics.tokenRotationCount}")
                appendLine("Session Cookies: ${sessionDiagnostics.cookiesStatus}")
                appendLine("CAPTCHA Binding: ${sessionDiagnostics.captchaBinding}")
                appendLine("Last eCourts Call: ${sessionDiagnostics.lastRequestSummary}")
                appendLine()
                appendLine("=== AI & App Check ===")
                appendLine("AI Engine: $activeAiEngineLabel")
                appendLine("Personal Gemini Key: $maskedPersonalGeminiApiKey")
                appendLine("Provider: ${AppCheckDiagnostics.providerLabel}")
                appendLine("Build Type: ${AppCheckDiagnostics.buildTypeLabel}")
                appendLine("Package: ${AppCheckDiagnostics.packageName}")
                appendLine("reCAPTCHA Key: ${AppCheckDiagnostics.siteKeyPrefix}")
                appendLine("Init Error: ${AppCheckDiagnostics.lastInitError ?: "None"}")
                appendLine("Last AI Error: ${lastAiErrorRaw ?: "None"}")
                if (!aiConnectionTestResult.isNullOrBlank()) {
                    appendLine("Connection Test: $aiConnectionTestResult")
                }
            }
            AlertDialog(
                onDismissRequest = { showDiagnosticsDialog = false },
                title = {
                    Text(
                        text = "AI & Live eCourts Diagnostics",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "LIVE ECOURTS SESSION & TOKEN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        DiagnosticRow("Active Portal Route", sessionDiagnostics.activeRoute)
                        DiagnosticRow("Transport Mode", sessionDiagnostics.transportMode)
                        DiagnosticRow("Token Status", sessionDiagnostics.tokenStatus)
                        DiagnosticRow(
                            "Live app_token",
                            "${sessionDiagnostics.tokenPrefix} (${sessionDiagnostics.tokenSource} • v${sessionDiagnostics.tokenRotationCount})"
                        )
                        DiagnosticRow("Session Cookies", sessionDiagnostics.cookiesStatus)
                        DiagnosticRow("CAPTCHA Binding", sessionDiagnostics.captchaBinding)
                        DiagnosticRow("Last Server Call", sessionDiagnostics.lastRequestSummary)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "AI ENGINE & APP CHECK",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        DiagnosticRow("Active AI Engine", activeAiEngineLabel)
                        DiagnosticRow("Personal Gemini Key", maskedPersonalGeminiApiKey)
                        DiagnosticRow("App Check Provider", AppCheckDiagnostics.providerLabel)
                        DiagnosticRow("Build Variant", AppCheckDiagnostics.buildTypeLabel)
                        DiagnosticRow("Package ID", AppCheckDiagnostics.packageName)
                        DiagnosticRow("reCAPTCHA Site Key", AppCheckDiagnostics.siteKeyPrefix)
                        DiagnosticRow("Init Status", AppCheckDiagnostics.lastInitError ?: "OK")
                        DiagnosticRow("Last AI Request Error", lastAiErrorRaw ?: "None")
                        if (!aiConnectionTestResult.isNullOrBlank()) {
                            DiagnosticRow("Connection Test", aiConnectionTestResult)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "If Firebase App Check rejects your sideloaded APK on this phone, add your free personal Gemini API key in Settings so the AI Command Center connects directly without App Check.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onTestAiConnection,
                                enabled = !isTestingAiConnection,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isTestingAiConnection) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Test AI", maxLines = 1)
                                }
                            }
                            Button(
                                onClick = {
                                    showDiagnosticsDialog = false
                                    onOpenAiSettings()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = JudicialNavy,
                                    contentColor = OnJudicialNavy
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (hasPersonalGeminiApiKey) "Edit Key" else "Add Key", maxLines = 1)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("eCourts AI Diagnostics", reportText))
                            onVoiceError("Copied AI Diagnostics report.")
                        }
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDiagnosticsDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }

        // Full-Screen Animated AI Judge Hero + Seamless Chat Stream & Quick Actions
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
        ) {
            if (showHeroScene) {
                AiJudgeCommandCenterHero(
                    controller = judgeController,
                    animationsEnabled = appConfig.judicialAnimationsEnabled && !isImeVisible,
                    isHeroFullMode = isFreshHomeHero && !isImeVisible,
                    suppressDetailedScene = isImeVisible,
                    onTapJudge = {
                        if (isFreshHomeHero && !isImeVisible) {
                            judgeController.transitionTo(
                                com.example.ui.components.AiJudgeAnimationState.GREETING,
                                "Welcome! Ask any legal or eCourts question below."
                            )
                        }
                    },
                    modifier = Modifier.matchParentSize()
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                if (isFreshHomeHero && showHeroScene && !isImeVisible) {
                    // Preserve unobstructed full-screen AI Judge + Courthouse hero composition
                    Spacer(modifier = Modifier.weight(1f))
                } else {
                    if (showHeroScene && !isImeVisible && !isFreshHomeHero) {
                        CompactAiJudgeCompanionBar(
                            controller = judgeController,
                            animationsEnabled = appConfig.judicialAnimationsEnabled
                        )
                    }
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                    items(messages, key = { it.id }) { msg ->
                        StaggeredEntranceItem(
                            index = 0,
                            key = msg.id,
                            slideDistancePx = 20f
                        ) {
                            ChatBubbleItem(
                                message = msg,
                                isAiBusy = isBusy,
                                inlineLookup = null,
                                currentState = currentState,
                                currentDistrict = currentDistrict,
                                currentComplex = currentComplex,
                                states = states,
                                districts = districts,
                                complexes = complexes,
                                caseTypes = caseTypes,
                                policeStations = policeStations,
                                acts = acts,
                                isLoadingStates = isLoadingStates,
                                isLoadingDistricts = isLoadingDistricts,
                                isLoadingComplexes = isLoadingComplexes,
                                isLoadingComplexMetadata = isLoadingComplexMetadata,
                                captchaBitmap = captchaBitmap,
                                aiCaptchaInput = aiCaptchaInput,
                                isLoadingCaptcha = isLoadingCaptcha,
                                onSelectState = onSelectState,
                                onSelectDistrict = onSelectDistrict,
                                onSelectComplex = onSelectComplex,
                                onConfirmLookupCourt = onConfirmLookupCourt,
                                onEditLookupCourt = onEditLookupCourt,
                                onUpdateLookupQuery = onUpdateLookupQuery,
                                onUpdateLookupYear = onUpdateLookupYear,
                                onUpdateLookupUnderSection = onUpdateLookupUnderSection,
                                onUpdateLookupCaveatee = onUpdateLookupCaveatee,
                                onUpdateLookupStatusFilter = onUpdateLookupStatusFilter,
                                onUpdateLookupCaseType = onUpdateLookupCaseType,
                                onUpdateLookupPoliceStation = onUpdateLookupPoliceStation,
                                onUpdateLookupAct = onUpdateLookupAct,
                                onRetryLookupDropdownSync = onRetryLookupDropdownSync,
                                onAiCaptchaInputChange = onAiCaptchaInputChange,
                                onRefreshAiCaptcha = onRefreshAiCaptcha,
                                onSubmitAiLookupCaptcha = onSubmitAiLookupCaptcha,
                                onCancelAiLookup = onCancelAiLookup,
                                onOpenCaseDetailsFromAiResult = onOpenCaseDetailsFromAiResult,
                                onExplainOrderFromAiResult = onExplainOrderFromAiResult,
                                onViewOrderInApp = onViewOrderInApp,
                                onDownloadOrderToDevice = onDownloadOrderToDevice,
                                onSaveOrderCardToDrive = onSaveOrderCardToDrive,
                                onExplainOlderOrder = onExplainOlderOrder,
                                onOpenCaseHistoryByCnr = onOpenCaseHistoryByCnr,
                                onActionClick = { action ->
                                    if (action.toolName == "openAiCaseHistory" && !msg.pendingCnrLookupCnr.isNullOrBlank()) {
                                        onOpenCaseHistoryByCnr(msg.pendingCnrLookupCnr)
                                    } else {
                                        action.targetTab?.let(onNavigateToTab)
                                    }
                                },
                                onOpenAiSettings = onOpenAiSettings,
                                onSavePendingToCaseVault = onSavePendingToCaseVault,
                                onRetryPendingDriveUpload = onRetryPendingDriveUpload,
                                onOpenDocumentStudio = { msgId, fullText, startEdit ->
                                    studioDocumentState = Triple(msgId, fullText, startEdit)
                                },
                                onNotify = onVoiceError,
                                appConfig = appConfig,
                                courtTier = courtTier,
                                currentCourtHall = currentCourtHall,
                                shortcuts = shortcuts,
                                onExecuteShortcut = onExecuteShortcut,
                                onAssignGestureSign = onAssignGestureSign,
                                onCreateShortcutWithSign = onCreateShortcutWithSign
                            )
                        }
                    }

                    // Dedicated bottom item for active inline Court / Live eCourts CAPTCHA Card
                    // so it is ALWAYS visible and scrolled directly into view regardless of bubble height.
                    if (pendingLookup != null) {
                        item(key = "active_inline_lookup_${pendingLookup.messageId}") {
                            StaggeredEntranceItem(
                                index = 0,
                                key = "lookup_${pendingLookup.messageId}",
                                slideDistancePx = 28f
                            ) {
                                InlineAiCaseLookupCard(
                                    pending = pendingLookup,
                                    currentState = currentState,
                                    currentDistrict = currentDistrict,
                                    currentComplex = currentComplex,
                                    states = states,
                                    districts = districts,
                                    complexes = complexes,
                                    caseTypes = caseTypes,
                                    policeStations = policeStations,
                                    acts = acts,
                                    isLoadingStates = isLoadingStates,
                                    isLoadingDistricts = isLoadingDistricts,
                                    isLoadingComplexes = isLoadingComplexes,
                                    isLoadingComplexMetadata = isLoadingComplexMetadata,
                                    captchaBitmap = captchaBitmap,
                                    captchaInput = aiCaptchaInput,
                                    isLoadingCaptcha = isLoadingCaptcha,
                                    onSelectState = onSelectState,
                                    onSelectDistrict = onSelectDistrict,
                                    onSelectComplex = onSelectComplex,
                                    onConfirmCourt = onConfirmLookupCourt,
                                    onEditCourt = onEditLookupCourt,
                                    onUpdateQuery = onUpdateLookupQuery,
                                    onUpdateYear = onUpdateLookupYear,
                                    onUpdateUnderSection = onUpdateLookupUnderSection,
                                    onUpdateCaveatee = onUpdateLookupCaveatee,
                                    onUpdateStatusFilter = onUpdateLookupStatusFilter,
                                    onUpdateCaseType = onUpdateLookupCaseType,
                                    onUpdatePoliceStation = onUpdateLookupPoliceStation,
                                    onUpdateAct = onUpdateLookupAct,
                                    onRetryDropdownSync = onRetryLookupDropdownSync,
                                    onCaptchaInputChange = onAiCaptchaInputChange,
                                    onRefreshCaptcha = onRefreshAiCaptcha,
                                    onSubmit = onSubmitAiLookupCaptcha,
                                    onCancel = onCancelAiLookup
                                )
                            }
                        }
                    }
                }
                }

                // Quick Action & Extension Script Chips Row (hidden while IME keyboard is open so typing never glitches or collapses chat)
                if (appConfig.quickActionChipsEnabled && !isImeVisible) {
                    val manualScripts = remember(quickActionScripts, appConfig.appScriptsEngineEnabled) {
                        if (appConfig.appScriptsEngineEnabled) {
                            quickActionScripts.filter {
                                it.enabled && it.trigger == ScriptTriggerEvent.MANUAL_QUICK_BUTTON
                            }
                        } else emptyList()
                    }
                    val aiQuickInjectedButtons = remember(injectedUiButtons, appConfig.appScriptsEngineEnabled) {
                        if (appConfig.appScriptsEngineEnabled) {
                            injectedUiButtons.filter { it.placement == DynamicUiButtonPlacement.AI_QUICK_BAR }
                        } else emptyList()
                    }
                    LazyRow(
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(aiQuickInjectedButtons, key = { "ui_btn_${it.id}" }) { btn ->
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color(0xE0061C4D),
                                border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.85f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .pressSpringScale(0.94f, enabled = !isBusy)
                                    .clickable(enabled = !isBusy) { onTriggerInjectedUiButton(btn.id) }
                                    .testTag("injected_ai_btn_${btn.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Extension,
                                        contentDescription = null,
                                        tint = BurnishedGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = btn.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        items(manualScripts, key = { "script_${it.id}" }) { script ->
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color(0xE0061B4A),
                                border = BorderStroke(1.2.dp, CyanHighlight.copy(alpha = 0.85f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .pressSpringScale(0.94f, enabled = !isBusy)
                                    .clickable(enabled = !isBusy) { onRunAppScript(script.id) }
                                    .testTag("quick_script_chip_${script.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = null,
                                        tint = BurnishedGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = script.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        itemsIndexed(quickCommands, key = { _, cmd -> cmd.label }) { idx, cmd ->
                            StaggeredEntranceItem(
                                index = idx,
                                key = "chip_${cmd.label}",
                                slideDistancePx = if (appConfig.judicialAnimationsEnabled) 14f else 0f
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(if (isFreshHomeHero) 22.dp else 16.dp),
                                    color = if (isFreshHomeHero) Color(0xCC061B4A) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isFreshHomeHero) CyanHighlight.copy(alpha = 0.65f) else ecColors.cardBorder
                                    ),
                                    shadowElevation = 3.dp,
                                    modifier = Modifier
                                        .pressSpringScale(0.94f, enabled = !isBusy)
                                        .clickable(enabled = !isBusy) {
                                            if (cmd.label in prefillChipLabels) {
                                                inputText = cmd.prompt
                                                onAiPromptDraftChange(cmd.prompt)
                                            } else {
                                                onSendPrompt(cmd.prompt)
                                            }
                                        }
                                        .testTag("quick_chip_${cmd.label.lowercase().replace(' ', '_')}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = cmd.icon,
                                            contentDescription = null,
                                            tint = if (isFreshHomeHero) CyanHighlight else cmd.iconTint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = cmd.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isFreshHomeHero) PureWhite else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Pending File Attachment Preview Tray (PDF, Images, Excel, Word)
                AnimatedVisibility(visible = pendingAttachments.isNotEmpty() || isLoadingAttachments) {
                    Surface(
                        color = if (ecColors.isDark) Color(0xE8091F4B) else Color(0xF0EBF5FF),
                        border = BorderStroke(0.8.dp, CyanHighlight.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isLoadingAttachments) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = CyanHighlight
                                )
                                Text(
                                    text = "Reading file…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(pendingAttachments, key = { it.id }) { att ->
                                    AttachmentPreviewChip(
                                        attachment = att,
                                        onRemove = { onRemoveAttachment(att.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Adaptive AI Input Bar: [ SMART ACTION DROPDOWN ] [ AI PROMPT INPUT ] [ SEND BUTTON ]
                // Positioned directly below Quick Action Chips and immediately above Bottom Navigation.
                val canSend = (inputText.isNotBlank() || pendingAttachments.isNotEmpty()) && !isBusy
                val inputBarShape = RoundedCornerShape(28.dp)
                Surface(
                    shape = inputBarShape,
                    color = if (ecColors.isDark) Color(0xE60B2457) else Color(0xD9D4F1FF),
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.3.dp, CyanHighlight.copy(alpha = if (ecColors.isDark) 0.65f else 0.85f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 10.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = inputBarShape,
                            ambientColor = CyanHighlight.copy(alpha = 0.45f),
                            spotColor = CyanHighlight.copy(alpha = 0.55f),
                            clip = false
                        )
                        .testTag("ai_adaptive_input_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmartActionButton(
                            state = smartActionState,
                            selectedAppIcon = selectedAppIconBitmap,
                            isMenuOpen = isSmartActionMenuOpen,
                            enabled = !isBusy,
                            isLoading = isLoadingAttachments,
                            onMainActionClick = {
                                val isInstalled = smartActionState.selectedAppPackage.isNotBlank() &&
                                    AppLauncherManager.isAppLaunchable(context, smartActionState.selectedAppPackage)
                                when (AdaptiveQuickActionManager.resolveMainTapDispatch(smartActionState, isInstalled)) {
                                    SmartMainButtonDispatch.OPEN_DROPDOWN -> {
                                        isSmartActionMenuOpen = true
                                    }
                                    SmartMainButtonDispatch.OPEN_ATTACHMENT_PICKER -> {
                                        isSmartActionMenuOpen = false
                                        triggerAttachmentPicker()
                                    }
                                    SmartMainButtonDispatch.OPEN_AUDIO_OPTIONS -> {
                                        isSmartActionMenuOpen = false
                                        onRecordSmartActionUsed(SmartActionType.AUDIO)
                                        showAudioOptionsDialog = true
                                    }
                                    SmartMainButtonDispatch.LAUNCH_SAVED_APP -> {
                                        isSmartActionMenuOpen = false
                                        triggerSavedAppLaunch()
                                    }
                                    SmartMainButtonDispatch.OPEN_APP_PICKER_MISSING_APP -> {
                                        isSmartActionMenuOpen = false
                                        if (smartActionState.selectedAppLabel.isNotBlank()) {
                                            onVoiceError("${smartActionState.selectedAppLabel} is no longer installed. Please choose an app.")
                                        }
                                        showAppLauncherDialog = true
                                    }
                                }
                            },
                            onChevronClick = {
                                isSmartActionMenuOpen = !isSmartActionMenuOpen
                            },
                            onDismissMenu = {
                                isSmartActionMenuOpen = false
                            },
                            onSelectAttachment = {
                                isSmartActionMenuOpen = false
                                triggerAttachmentPicker()
                            },
                            onSelectAudioOptions = {
                                isSmartActionMenuOpen = false
                                onRecordSmartActionUsed(SmartActionType.AUDIO)
                                showAudioOptionsDialog = true
                            },
                            onSelectAppLauncher = {
                                isSmartActionMenuOpen = false
                                showAppLauncherDialog = true
                            }
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .animatedJudicialBorderGlow(
                                    active = isBusy,
                                    cornerRadius = 24.dp,
                                    strokeWidth = 2.dp
                                )
                        ) {
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = {
                                    inputText = it
                                    onAiPromptDraftChange(it)
                                },
                                enabled = !isBusy,
                                placeholder = {
                                    Text(
                                        text = if (isBusy) {
                                            "AI is thinking…"
                                        } else if (pendingAttachments.isNotEmpty()) {
                                            "Ask AI about attached file(s)…"
                                        } else {
                                            stringResource(R.string.ai_placeholder)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                singleLine = false,
                                maxLines = 3,
                                shape = RoundedCornerShape(24.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (canSend) {
                                            val textToSend = inputText
                                            inputText = ""
                                            onAiPromptDraftChange("")
                                            onSendPrompt(textToSend)
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = if (ecColors.isDark) MaterialTheme.colorScheme.surface else PureWhite,
                                    unfocusedContainerColor = if (ecColors.isDark) MaterialTheme.colorScheme.surface else PureWhite,
                                    disabledContainerColor = if (ecColors.isDark) MaterialTheme.colorScheme.surface else PureWhite,
                                    focusedBorderColor = if (isBusy) Color.Transparent else RoyalBlue,
                                    unfocusedBorderColor = if (isBusy) Color.Transparent else Color.Transparent,
                                    disabledBorderColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_command_input")
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .pressSpringScale(0.92f, enabled = canSend)
                                .shadow(if (canSend || isBusy) 6.dp else 2.dp, CircleShape, clip = false)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isBusy -> Brush.linearGradient(listOf(DeepJudicialNavy, RoyalBlue, ElectricBlue))
                                        canSend -> Brush.linearGradient(listOf(ElectricBlue, RoyalBlue, Color(0xFF0642A8)))
                                        else -> Brush.linearGradient(
                                            listOf(
                                                ElectricBlue.copy(alpha = 0.85f),
                                                RoyalBlue.copy(alpha = 0.85f)
                                            )
                                        )
                                    }
                                )
                                .clickable(enabled = canSend) {
                                    val textToSend = inputText
                                    inputText = ""
                                    onAiPromptDraftChange("")
                                    onSendPrompt(textToSend)
                                }
                                .testTag("ai_send_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = isBusy,
                                transitionSpec = {
                                    (scaleIn(initialScale = 0.72f, animationSpec = tween(220)) + fadeIn(tween(220))) togetherWith
                                        (scaleOut(targetScale = 0.72f, animationSpec = tween(160)) + fadeOut(tween(160)))
                                },
                                label = "send_button_morph"
                            ) { busy ->
                                if (busy) {
                                    AnimatedNeuralSendLoader(size = 24.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send AI Command",
                                        tint = PureWhite,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Audio Options Dialog (Voice Input + Real Android TTS Audio Output)
        if (showAudioOptionsDialog) {
            AudioOptionsDialog(
                voiceAutoSend = voiceAutoSend,
                audioAutoReadEnabled = smartActionState.audioAutoReadEnabled,
                audioSpeechRate = smartActionState.audioSpeechRate,
                voiceLanguageTag = smartActionState.voiceLanguageTag,
                isSpeaking = isTtsSpeaking,
                hasReadableAiReply = !lastAiMsg?.text.isNullOrBlank(),
                onToggleVoiceAutoSend = onToggleVoiceAutoSend,
                onToggleAudioAutoRead = onToggleAudioAutoRead,
                onSpeechRateChange = onAudioSpeechRateChange,
                onVoiceLanguageChange = onVoiceLanguageTagChange,
                onStartVoiceInput = { launchVoiceCommandIntent() },
                onReadLatestReply = { speakTextAloud(lastAiMsg?.text.orEmpty()) },
                onTestAudioOutput = {
                    speakTextAloud("eCourts AI audio output is ready.")
                },
                onStopSpeaking = { stopSpeakingAloud() },
                onDismiss = { showAudioOptionsDialog = false }
            )
        }

        // Installed Android App Launcher Selection Dialog
        if (showAppLauncherDialog) {
            AppSelectionDialog(
                context = context,
                currentPackage = smartActionState.selectedAppPackage,
                currentLabel = smartActionState.selectedAppLabel,
                currentIcon = selectedAppIconBitmap,
                onSelectApp = { entry, launchImmediately ->
                    onSelectSmartLauncherApp(entry.packageName, entry.appName, entry.activityName)
                    selectedAppIconBitmap = entry.iconBitmap
                    showAppLauncherDialog = false
                    if (launchImmediately) {
                        val now = System.currentTimeMillis()
                        if (!AdaptiveQuickActionManager.isLaunchDebounced(now, lastAppLaunchMs)) {
                            lastAppLaunchMs = now
                            AppLauncherManager.launchApp(
                                context = context,
                                packageName = entry.packageName,
                                displayName = entry.appName,
                                activityName = entry.activityName
                            ).onFailure { err ->
                                onVoiceError(err.message ?: "Unable to launch ${entry.appName}.")
                            }
                        }
                    } else {
                        onVoiceError("Saved ${entry.appName} as your Smart App Launcher shortcut.")
                    }
                },
                onLaunchCurrentApp = {
                    showAppLauncherDialog = false
                    triggerSavedAppLaunch()
                },
                onDismiss = { showAppLauncherDialog = false }
            )
        }

        val studioDoc = studioDocumentState
        if (studioDoc != null) {
            val (msgId, docText, startInEdit) = studioDoc
            LegalDocumentStudioDialog(
                initialDocumentText = docText,
                startInEditMode = startInEdit,
                onSaveChangesToChat = { updated ->
                    onUpdateChatMessageText(msgId, updated)
                    studioDocumentState = Triple(msgId, updated, false)
                },
                onDismiss = { studioDocumentState = null },
                onNotify = onVoiceError
            )
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: AiChatMessage,
    isAiBusy: Boolean,
    inlineLookup: AiPendingCaseLookup?,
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
    aiCaptchaInput: String,
    isLoadingCaptcha: Boolean,
    onSelectState: (String) -> Unit,
    onSelectDistrict: (String) -> Unit,
    onSelectComplex: (String) -> Unit,
    onConfirmLookupCourt: () -> Unit,
    onEditLookupCourt: () -> Unit,
    onUpdateLookupQuery: (String) -> Unit,
    onUpdateLookupYear: (String) -> Unit,
    onUpdateLookupUnderSection: (String) -> Unit,
    onUpdateLookupCaveatee: (String) -> Unit,
    onUpdateLookupStatusFilter: (CaseStatusFilter) -> Unit,
    onUpdateLookupCaseType: (String) -> Unit,
    onUpdateLookupPoliceStation: (String) -> Unit,
    onUpdateLookupAct: (String) -> Unit,
    onRetryLookupDropdownSync: () -> Unit,
    onAiCaptchaInputChange: (String) -> Unit,
    onRefreshAiCaptcha: () -> Unit,
    onSubmitAiLookupCaptcha: () -> Unit,
    onCancelAiLookup: () -> Unit,
    onOpenCaseDetailsFromAiResult: (DirectoryCaseRecord) -> Unit,
    onExplainOrderFromAiResult: (DirectoryCaseRecord) -> Unit,
    onViewOrderInApp: (String, Int) -> Unit,
    onDownloadOrderToDevice: (String, Int) -> Unit,
    onSaveOrderCardToDrive: (String, Int) -> Unit,
    onExplainOlderOrder: (String, Int) -> Unit,
    onOpenCaseHistoryByCnr: (String) -> Unit,
    onActionClick: (ExecutedAction) -> Unit,
    onOpenAiSettings: () -> Unit,
    onSavePendingToCaseVault: (String) -> Unit,
    onRetryPendingDriveUpload: (String) -> Unit,
    onOpenDocumentStudio: (messageId: String, fullText: String, startInEditMode: Boolean) -> Unit,
    onNotify: (String) -> Unit,
    appConfig: AppCustomizationConfig = AppCustomizationConfig(),
    courtTier: CourtTier = CourtTier.DISTRICT_COURT,
    currentCourtHall: String = "",
    shortcuts: List<AppShortcut> = emptyList(),
    onExecuteShortcut: (AppShortcut) -> Unit = {},
    onAssignGestureSign: (String, String?) -> Unit = { _, _ -> },
    onCreateShortcutWithSign: (AppShortcut, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val isWelcomeCard = message.id == "welcome" && !message.isUser && !message.isError
    val alignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Column(
            modifier = if (isWelcomeCard) Modifier.fillMaxWidth() else Modifier.widthIn(max = 350.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Executed App Function Cards (respects Settings toggle)
            AnimatedVisibility(visible = appConfig.showAiToolCallBadges && message.actions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    message.actions.forEach { action ->
                        val clickable = action.targetTab != null || action.toolName == "openAiCaseHistory"
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            ),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = clickable) { onActionClick(action) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldGrant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = action.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = action.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (clickable) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Open ${action.label}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Message Bubble (special floating hero Welcome Card for initial welcome message)
            val ecColorsBubble = LocalECourtsColors.current
            if (isWelcomeCard) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ecColorsBubble.cardBorder),
                    shadowElevation = 5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Flowing blue bottom wave accent inside Welcome card
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .clipToBounds()
                        ) {
                            val w = size.width
                            val h = size.height
                            if (w <= 2f || h <= 2f) return@Canvas
                            val lightWave = Path().apply {
                                moveTo(0f, h * 0.80f)
                                cubicTo(w * 0.28f, h * 0.96f, w * 0.72f, h * 0.94f, w, h * 0.78f)
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(
                                path = lightWave,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        ElectricBlue.copy(alpha = 0.20f),
                                        CyanHighlight.copy(alpha = 0.14f),
                                        ElectricBlue.copy(alpha = 0.24f)
                                    )
                                )
                            )
                            val deepWave = Path().apply {
                                moveTo(0f, h * 0.90f)
                                cubicTo(w * 0.26f, h * 1.02f, w * 0.70f, h * 0.95f, w, h * 0.86f)
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(
                                path = deepWave,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(RoyalBlue, ElectricBlue, RoyalBlue)
                                )
                            )
                        }

                        // Translucent judicial scales corner accent
                        JudicialScalesCornerAccent(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 6.dp, bottom = 10.dp)
                                .size(58.dp)
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                JudicialAiAvatarBadge(size = 52.dp)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Welcome to eCourts AI",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (ecColorsBubble.isDark) PureWhite else DeepJudicialNavy
                                    )
                                    Text(
                                        text = "Draw a hand-drawn sign to launch shortcuts or ask below",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            InteractiveShortcutSignPadCard(
                                shortcuts = shortcuts,
                                currentCourtTier = courtTier,
                                currentState = currentState,
                                currentDistrict = currentDistrict,
                                currentComplex = currentComplex,
                                currentCourtHall = currentCourtHall,
                                onExecuteShortcut = onExecuteShortcut,
                                onAssignGestureSign = onAssignGestureSign,
                                onCreateShortcutWithSign = onCreateShortcutWithSign,
                                canvasHeight = 164.dp,
                                canvasTestTag = "ai_welcome_gesture_canvas",
                                showCardChrome = false
                            )
                        }
                    }
                }
            } else {
                val isStreamingAiBubble = !message.isUser && !message.isError && message.isStreaming
                val isThinkingPlaceholder = isStreamingAiBubble && (
                    message.text.isBlank() ||
                        message.text.startsWith("Drafting your") ||
                        message.text.startsWith("Loading official") ||
                        message.text.startsWith("Reading court order") ||
                        message.text.startsWith("Executing") ||
                        message.text.startsWith("Analyzing ") ||
                        message.text.startsWith("Fetching ")
                    )

                Surface(
                    shape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (message.isUser) 18.dp else 6.dp,
                        bottomEnd = if (message.isUser) 6.dp else 18.dp
                    ),
                    color = when {
                        message.isError -> MaterialTheme.colorScheme.errorContainer
                        message.isUser -> DeepJudicialNavy
                        else -> MaterialTheme.colorScheme.surface
                    },
                    border = if (!message.isUser && !message.isError && !isStreamingAiBubble) {
                        BorderStroke(1.dp, ecColorsBubble.cardBorder)
                    } else null,
                    shadowElevation = if (isStreamingAiBubble) 6.dp else if (message.isUser) 2.dp else 3.dp,
                    modifier = Modifier.animatedJudicialBorderGlow(
                        active = isStreamingAiBubble && appConfig.judicialAnimationsEnabled,
                        cornerRadius = 18.dp,
                        strokeWidth = 2.dp
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .then(
                                if (message.isUser) {
                                    Modifier.background(
                                        Brush.horizontalGradient(
                                            listOf(DeepJudicialNavy, RoyalBlue)
                                        )
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .padding(
                                horizontal = if (appConfig.compactChatBubbles) 11.dp else 14.dp,
                                vertical = if (appConfig.compactChatBubbles) 8.dp else 12.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(if (appConfig.compactChatBubbles) 5.dp else 8.dp)
                    ) {
                        if (message.attachments.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                message.attachments.forEach { att ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (message.isUser) {
                                            PureWhite.copy(alpha = 0.16f)
                                        } else {
                                            ecColorsBubble.iceSurface
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = att.kind.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (message.isUser) CyanHighlight else RoyalBlue
                                            )
                                            Text(
                                                text = "${att.displayName} (${att.sizeLabel})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (message.isUser) PureWhite else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Live animated responding progress bar when AI is actively streaming formatted text
                        AnimatedAiRespondingHeader(
                            isStreaming = isStreamingAiBubble && !isThinkingPlaceholder
                        )

                        if (isThinkingPlaceholder) {
                            JudicialAiThinkingVisualizer(
                                statusHint = message.text.takeIf { it.isNotBlank() }.orEmpty()
                            )
                        } else if (!message.isUser && !message.isError) {
                            RichAiResponseContent(
                                rawText = message.text,
                                isStreaming = message.isStreaming,
                                richFormattingEnabled = appConfig.richAiTablesAndColorsEnabled
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (message.isError) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = "Error",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                SelectionContainer {
                                    Text(
                                        text = message.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (message.isError) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            PureWhite
                                        }
                                    )
                                }
                            }
                        }

                        // Inline DOCX & PDF Preview + 1-Tap Download Card right inside the AI bubble
                        val showInlineDocPreview = appConfig.inlineDocxPdfPreviewEnabled &&
                            !message.isUser &&
                            !message.isError &&
                            !message.isStreaming &&
                            message.id != "welcome" &&
                            LegalDocumentExporter.looksLikeExportableLegalDocument(message.text)

                        if (showInlineDocPreview) {
                            InlineLegalDocumentPreviewCard(
                                documentText = message.text,
                                onOpenPreviewAndEdit = { startInEdit ->
                                    onOpenDocumentStudio(message.id, message.text, startInEdit)
                                },
                                onNotify = onNotify
                            )
                        }

                        // Document Viewer / Copy / Share actions for substantial AI replies, tables & drafted legal applications
                        val isSubstantialAiReply = !message.isUser &&
                            !message.isError &&
                            !message.isStreaming &&
                            message.id != "welcome" &&
                            message.text.length >= 160
                        if (isSubstantialAiReply) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenDocumentStudio(message.id, message.text, false) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .pressSpringScale(0.95f)
                                        .testTag("ai_view_full_document_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Visibility,
                                        contentDescription = "Open DOCX & PDF Studio",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "View / Edit",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("eCourts AI Draft", message.text))
                                        onNotify("Copied full text to clipboard.")
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy text",
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "eCourts AI Legal Draft")
                                                putExtra(Intent.EXTRA_TEXT, message.text)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share Draft / Reply"))
                                        }.onFailure {
                                            onNotify("Unable to open share sheet.")
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Share text",
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Share", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        val showKeyShortcut = message.isError && (
                            message.text.contains("App Check", ignoreCase = true) ||
                                message.text.contains("token is invalid", ignoreCase = true) ||
                                message.text.contains("403", ignoreCase = true)
                            )
                        if (showKeyShortcut) {
                            OutlinedButton(
                                onClick = onOpenAiSettings,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Personal Gemini API Key in Settings", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Inline Court Confirmation / Live Official eCourts CAPTCHA Card for All 10 Lookup Modes
            if (inlineLookup != null) {
                InlineAiCaseLookupCard(
                    pending = inlineLookup,
                    currentState = currentState,
                    currentDistrict = currentDistrict,
                    currentComplex = currentComplex,
                    states = states,
                    districts = districts,
                    complexes = complexes,
                    caseTypes = caseTypes,
                    policeStations = policeStations,
                    acts = acts,
                    isLoadingStates = isLoadingStates,
                    isLoadingDistricts = isLoadingDistricts,
                    isLoadingComplexes = isLoadingComplexes,
                    isLoadingComplexMetadata = isLoadingComplexMetadata,
                    captchaBitmap = captchaBitmap,
                    captchaInput = aiCaptchaInput,
                    isLoadingCaptcha = isLoadingCaptcha,
                    onSelectState = onSelectState,
                    onSelectDistrict = onSelectDistrict,
                    onSelectComplex = onSelectComplex,
                    onConfirmCourt = onConfirmLookupCourt,
                    onEditCourt = onEditLookupCourt,
                    onUpdateQuery = onUpdateLookupQuery,
                    onUpdateYear = onUpdateLookupYear,
                    onUpdateUnderSection = onUpdateLookupUnderSection,
                    onUpdateCaveatee = onUpdateLookupCaveatee,
                    onUpdateStatusFilter = onUpdateLookupStatusFilter,
                    onUpdateCaseType = onUpdateLookupCaseType,
                    onUpdatePoliceStation = onUpdateLookupPoliceStation,
                    onUpdateAct = onUpdateLookupAct,
                    onRetryDropdownSync = onRetryLookupDropdownSync,
                    onCaptchaInputChange = onAiCaptchaInputChange,
                    onRefreshCaptcha = onRefreshAiCaptcha,
                    onSubmit = onSubmitAiLookupCaptcha,
                    onCancel = onCancelAiLookup
                )
            }

            // Multi-Case Search Results Picker Card (Zero Extra CAPTCHA)
            val resultsCard = message.searchResultsCard
            if (resultsCard != null) {
                AiCaseSearchResultsCardView(
                    card = resultsCard,
                    isAiBusy = isAiBusy,
                    onOpenCaseDetails = onOpenCaseDetailsFromAiResult,
                    onExplainOrder = onExplainOrderFromAiResult
                )
            }

            // In-App Order Viewer + Optional Download + Save to Drive + Older Orders Picker Card
            val orderCard = message.orderCard
            if (orderCard != null) {
                OrderCopyExplanationCard(
                    card = orderCard,
                    isAiBusy = isAiBusy,
                    onViewOrderInApp = {
                        onViewOrderInApp(orderCard.cnrNumber, orderCard.orderNumber)
                    },
                    onDownloadOrderToDevice = {
                        onDownloadOrderToDevice(orderCard.cnrNumber, orderCard.orderNumber)
                    },
                    onSaveToDrive = {
                        onSaveOrderCardToDrive(orderCard.cnrNumber, orderCard.orderNumber)
                    },
                    onExplainOlderOrder = { orderNum ->
                        onExplainOlderOrder(orderCard.cnrNumber, orderNum)
                    },
                    onOpenCaseHistory = {
                        onOpenCaseHistoryByCnr(orderCard.cnrNumber)
                    },
                    onNotify = onNotify
                )
            }

            // Google Drive Export / Error 403 Recovery / Instant Case Vault Card
            val driveCard = message.driveCard
            if (driveCard != null) {
                AiDriveUploadCardView(
                    card = driveCard,
                    onSavePendingToCaseVault = onSavePendingToCaseVault,
                    onRetryPendingDriveUpload = onRetryPendingDriveUpload,
                    onNotify = onNotify
                )
            }
        }
    }
}

@Composable
private fun AttachmentPreviewChip(
    attachment: AiChatAttachment,
    onRemove: () -> Unit
) {
    val badgeColor = when (attachment.kind) {
        AiAttachmentKind.PDF -> CrimsonDocket
        AiAttachmentKind.IMAGE -> BurnishedGold
        AiAttachmentKind.SPREADSHEET -> EmeraldGrant
        AiAttachmentKind.DOCUMENT -> JudicialNavy
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
        modifier = Modifier.testTag("ai_attachment_chip_${attachment.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = badgeColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = attachment.kind.badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Column(modifier = Modifier.widthIn(max = 150.dp)) {
                Text(
                    text = attachment.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = attachment.sizeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove ${attachment.displayName}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AiDriveUploadCardView(
    card: AiDriveUploadCard,
    onSavePendingToCaseVault: (String) -> Unit,
    onRetryPendingDriveUpload: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current

    if (card.isOAuth403Recovery) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            ),
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_drive_403_recovery_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BurnishedGold.copy(alpha = 0.18f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Google Drive OAuth Recovery",
                            tint = BurnishedGold,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Google Drive Blocked (Error 403)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Target: ${card.folderPath}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val jobKey = card.recoveryJobKey
                if (!jobKey.isNullOrBlank()) {
                    Button(
                        onClick = { onSavePendingToCaseVault(jobKey) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldGrant,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_save_to_case_vault_now_button")
                    ) {
                        Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save to Case Folder Now (No 403)", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(CLOUD_OAUTH_AUDIENCE_URL)))
                            }.onFailure {
                                onNotify("Unable to open Google Cloud Console Audience page.")
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ai_fix_403_audience_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Test User", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(CLOUD_DRIVE_API_ENABLE_URL)))
                            }.onFailure {
                                onNotify("Unable to open Google Drive API page.")
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ai_enable_drive_api_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Drive API", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (!jobKey.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { onRetryPendingDriveUpload(jobKey) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_retry_direct_drive_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Retry Direct Google Drive", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        return
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, EmeraldGrant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (card.isLocalVault) "ai_local_vault_card" else "ai_drive_upload_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldGrant.copy(alpha = 0.16f)
                ) {
                    Icon(
                        imageVector = if (card.isLocalVault) Icons.Filled.Folder else Icons.Filled.CloudDone,
                        contentDescription = if (card.isLocalVault) "Saved to Case Vault" else "Saved to Google Drive",
                        tint = EmeraldGrant,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (card.isLocalVault) "Case Vault Folder Ready" else "Google Drive Folder Ready",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Folder,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = card.folderPath,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (card.wasFolderRenamed && !card.previousFolderName.isNullOrBlank()) {
                        Text(
                            text = "Renamed from: ${card.previousFolderName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldGrant
                        )
                    }
                }
            }

            if (card.uploadedFiles.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    card.uploadedFiles.forEach { file ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (card.isLocalVault && !file.localShareUri.isNullOrBlank()) {
                                        LocalCaseVaultManager.openSingleLocalFile(
                                            context = context,
                                            uriString = file.localShareUri,
                                            fileName = file.fileName
                                        ).onFailure {
                                            onNotify("Could not open ${file.fileName} on this device.")
                                        }
                                    } else {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(file.webViewLink)))
                                        }.onFailure {
                                            onNotify("Could not open ${file.fileName} in Drive.")
                                        }
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (file.badge.contains("PDF", true)) {
                                        CrimsonDocket.copy(alpha = 0.14f)
                                    } else {
                                        JudicialNavy.copy(alpha = 0.14f)
                                    }
                                ) {
                                    Text(
                                        text = file.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (file.badge.contains("PDF", true)) CrimsonDocket else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = file.fileName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open ${file.fileName}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (card.isLocalVault) {
                Button(
                    onClick = {
                        LocalCaseVaultManager.shareFilesToGoogleDriveApp(
                            context = context,
                            uriStrings = card.shareFileUris,
                            folderTitle = card.folderName
                        ).onFailure { err ->
                            onNotify(err.localizedMessage ?: "Unable to share files to Google Drive app.")
                        }
                    },
                    enabled = card.shareFileUris.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JudicialNavy,
                        contentColor = OnJudicialNavy
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_upload_to_drive_app_button")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Upload to Google Drive App", style = MaterialTheme.typography.labelLarge)
                }

                val retryKey = card.recoveryJobKey
                if (!retryKey.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { onRetryPendingDriveUpload(retryKey) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("ai_sync_vault_to_cloud_drive_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sync Direct to Drive Cloud", style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else {
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(card.folderWebUrl)))
                        }.onFailure {
                            onNotify("Unable to launch Google Drive link.")
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JudicialNavy,
                        contentColor = OnJudicialNavy
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_open_drive_folder_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Folder in Google Drive", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun OrderCopyExplanationCard(
    card: AiOrderExplanationCard,
    isAiBusy: Boolean,
    onViewOrderInApp: () -> Unit,
    onDownloadOrderToDevice: () -> Unit,
    onSaveToDrive: () -> Unit,
    onExplainOlderOrder: (Int) -> Unit,
    onOpenCaseHistory: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val parsedUri = remember(card.savedPdfUriString) {
        card.savedPdfUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_order_copy_card_${card.orderNumber}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (card.isOfficialPdf) EmeraldGrant.copy(alpha = 0.16f) else BurnishedGold.copy(alpha = 0.18f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = "Court Order PDF",
                        tint = if (card.isOfficialPdf) EmeraldGrant else BurnishedGold,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (card.isOfficialPdf) {
                            "Official Court Order PDF • #${card.orderNumber}"
                        } else {
                            "Court Order Sheet PDF • #${card.orderNumber}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${card.caseNumber} • ${card.orderDate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (card.caseTitle.isNotBlank()) {
                        Text(
                            text = card.caseTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!card.savedPdfLocation.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldGrant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Saved to: ${card.savedPdfLocation}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldGrant
                    )
                }
            }

            // Primary Action: View inside the app (zero external redirect, no auto-download)
            Button(
                onClick = onViewOrderInApp,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = JudicialNavy,
                    contentColor = OnJudicialNavy
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_view_order_in_app_button_${card.orderNumber}")
            ) {
                Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "View Order in App",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isDownloaded = !card.savedPdfLocation.isNullOrBlank()
                OutlinedButton(
                    onClick = onDownloadOrderToDevice,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isDownloaded) EmeraldGrant.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isDownloaded) EmeraldGrant else MaterialTheme.colorScheme.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ai_download_order_pdf_button_${card.orderNumber}")
                ) {
                    Icon(
                        imageVector = if (isDownloaded) Icons.Filled.CheckCircle else Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isDownloaded) "Saved" else "Download",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (parsedUri != null) {
                            CourtOrderPdfExporter.sharePdf(
                                context = context,
                                pdfUri = parsedUri,
                                subject = "Court Order #${card.orderNumber} - ${card.caseNumber} (${card.orderDate})"
                            )
                        } else {
                            onNotify("Tap View Order first to prepare the PDF for sharing.")
                        }
                    },
                    enabled = parsedUri != null,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ai_share_order_pdf_button_${card.orderNumber}")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = onSaveToDrive,
                enabled = !isAiBusy,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, EmeraldGrant.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldGrant),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_save_order_to_drive_button_${card.orderNumber}")
            ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Save Case DOCX + Order PDF to Google Drive",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onOpenCaseHistory,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_open_case_history_button_${card.cnrNumber}")
            ) {
                Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Open Full 11-Section Case History (Next: ${card.nextHearingDate})",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (card.allOrders.size > 1) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Other Orders in This Case (${card.allOrders.size} total) — tap to view & explain:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(card.allOrders, key = { "${card.cnrNumber}_${it.orderNumber}" }) { item ->
                        val isCurrent = item.orderNumber == card.orderNumber
                        FilterChip(
                            selected = isCurrent,
                            onClick = {
                                if (!isCurrent && !isAiBusy) {
                                    onExplainOlderOrder(item.orderNumber)
                                }
                            },
                            enabled = !isAiBusy || isCurrent,
                            label = {
                                Text(
                                    text = "Order #${item.orderNumber} • ${item.orderDate}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = JudicialNavy,
                                selectedLabelColor = OnJudicialNavy
                            ),
                            modifier = Modifier.testTag("ai_older_order_chip_${item.orderNumber}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun AiChatHistoryDialog(
    sessions: List<AiChatSession>,
    activeSessionId: String,
    onDismiss: () -> Unit,
    onStartNewChat: () -> Unit,
    onOpenSession: (String) -> Unit,
    onAskAiAboutSession: (AiChatSession) -> Unit,
    onDeleteSession: (String) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("dd MMM yyyy • hh:mm a", Locale.ENGLISH)
    }

    val filtered = remember(sessions, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            sessions
        } else {
            sessions.filter { s ->
                s.title.contains(q, ignoreCase = true) ||
                    s.preview.contains(q, ignoreCase = true) ||
                    s.messages.any { it.text.contains(q, ignoreCase = true) }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, ecColors.cardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .height(620.dp)
                .testTag("ai_chat_history_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Deep Judicial Navy Dialog Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(DeepJudicialNavy, PremiumNavy, Color(0xFF0A2E75))
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(ElectricBlue.copy(alpha = 0.25f))
                                    .border(1.dp, CyanHighlight.copy(alpha = 0.65f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = CyanHighlight,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AI Chat History",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PureWhite
                                )
                                Text(
                                    text = "${sessions.size} saved conversation(s) • tap to reopen or ask AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElectricBlue.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .clickable(onClick = onStartNewChat)
                                    .testTag("history_dialog_new_chat_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "New Chat",
                                        tint = PureWhite,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "New",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite
                                    )
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close Chat History",
                                    tint = PureWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search past chats by case, topic, or message…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = RoyalBlue
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = ecColors.cardBorder,
                        focusedContainerColor = ecColors.iceSurface.copy(alpha = 0.45f),
                        unfocusedContainerColor = ecColors.iceSurface.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("chat_history_search_input")
                )

                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(ecColors.iconBadgeFill),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Forum,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (sessions.isEmpty()) "No previous AI chats yet" else "No matching chats found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (sessions.isEmpty()) {
                                "Every conversation with eCourts AI is automatically saved here so you can reopen it or ask the AI about anything discussed earlier."
                            } else {
                                "Try another keyword or clear your search filter."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        items(filtered, key = { it.id }) { session ->
                            val isActive = session.id == activeSessionId
                            val formattedStamp = remember(session.updatedAtMillis) {
                                runCatching {
                                    Instant.ofEpochMilli(session.updatedAtMillis)
                                        .atZone(ZoneId.systemDefault())
                                        .format(timeFormatter)
                                }.getOrDefault("")
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isActive) ecColors.iceSurface else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isActive) 1.5.dp else 1.dp,
                                    color = if (isActive) RoyalBlue else ecColors.cardBorder
                                ),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSession(session.id) }
                                    .testTag("chat_history_item_${session.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = session.title.ifBlank { "AI Chat Session" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        if (isActive) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = SuccessGreen.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.55f))
                                            ) {
                                                Text(
                                                    text = "Active",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SuccessGreen,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (formattedStamp.isNotBlank()) {
                                            Text(
                                                text = formattedStamp,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "• ${session.totalMessageCount} msg(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = RoyalBlue
                                        )
                                    }

                                    if (session.preview.isNotBlank()) {
                                        Text(
                                            text = session.preview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onOpenSession(session.id) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            border = BorderStroke(1.dp, ecColors.cardBorder),
                                            modifier = Modifier.heightIn(min = 40.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isActive) "Viewing" else "Open",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1
                                            )
                                        }

                                        Button(
                                            onClick = { onAskAiAboutSession(session) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = DeepJudicialNavy,
                                                contentColor = PureWhite
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 40.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                tint = CyanHighlight,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "Ask AI About Chat",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        IconButton(
                                            onClick = { onDeleteSession(session.id) },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("delete_chat_session_${session.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete chat session",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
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
}
