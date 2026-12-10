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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.LoadedAiAttachment
import com.example.data.AiChatMessage
import com.example.data.AiChatSession
import com.example.data.AiMemoryItem
import com.example.data.AiPersonaStyle
import com.example.data.AiVehicleCardData
import com.example.data.AppCustomizationConfig
import com.example.data.AppExtensionScript
import com.example.data.ChallanPortalEngine
import com.example.data.NativeVehicleServiceTab
import com.example.data.ScriptTriggerEvent
import com.example.data.VehicleAiThinkingMode
import com.example.data.VehicleLiveFetchState
import com.example.data.VehiclePortalKind
import com.example.data.normalizeIndianPlate
import com.example.pdf.LegalDocumentExporter
import com.example.ui.components.AdaptiveQuickActionManager
import com.example.ui.components.AiJudgeAnimationState
import com.example.ui.components.AiJudgeCommandCenterHero
import com.example.ui.components.AnimatedAiRespondingHeader
import com.example.ui.components.AnimatedNeuralSendLoader
import com.example.ui.components.AppLauncherManager
import com.example.ui.components.AppSelectionDialog
import com.example.ui.components.AudioOptionsDialog
import com.example.ui.components.CaptchaPasteSideButton
import com.example.ui.components.ClearCaptchaDisplaySection
import com.example.ui.components.CompactAiJudgeCompanionBar
import com.example.ui.components.InlineLegalDocumentPreviewCard
import com.example.ui.components.JudicialAiAvatarBadge
import com.example.ui.components.JudicialAiThinkingVisualizer
import com.example.ui.components.JudicialGoldenCrest
import com.example.ui.components.JudicialScalesCornerAccent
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
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGrant
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TurquoiseAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class VehicleQuickCommand(
    val label: String,
    val prompt: String,
    val icon: ImageVector,
    val iconTint: Color
)

/**
 * **eVehicle AI Command Center** — built with the exact visual architecture, animated hero,
 * command pills, rich bubbles, glowing adaptive SmartAction composer, and History dialog
 * of eCourts AI (`AiAssistantScreen`), tailored end-to-end for Indian RTO, Parivahan,
 * Traffic e-Challan, Vahan RC, PUCC, Motor Insurance, and My Garage workflows.
 */
@Composable
fun VehicleAiChatScreen(
    messages: List<AiChatMessage>,
    sessions: List<AiChatSession>,
    activeSessionId: String = "",
    selectedCity: String = "India",
    garageVehiclesCount: Int = 0,
    isBusy: Boolean,
    draftPrompt: String,
    thinkingMode: VehicleAiThinkingMode = VehicleAiThinkingMode.FAST_LITE,
    activeEngineLabel: String = "Gemini 3.5 Flash Lite",
    activePersona: AiPersonaStyle = AiPersonaStyle.ADVOCATE_PRO,
    memories: List<AiMemoryItem> = emptyList(),
    appScripts: List<AppExtensionScript> = emptyList(),
    pendingAttachments: List<LoadedAiAttachment> = emptyList(),
    isLoadingAttachments: Boolean = false,
    vehicleLiveState: VehicleLiveFetchState = VehicleLiveFetchState(),
    appConfig: AppCustomizationConfig = AppCustomizationConfig(),
    voiceAutoSend: Boolean = false,
    smartActionState: SmartActionLauncherState = SmartActionLauncherState(),
    onDraftChange: (String) -> Unit,
    onSendPrompt: (String) -> Unit,
    onSelectThinkingMode: (VehicleAiThinkingMode) -> Unit = {},
    onSelectPersona: (AiPersonaStyle) -> Unit = {},
    onAttachFiles: (List<Uri>) -> Unit = {},
    onRemoveAttachment: (String) -> Unit = {},
    onAddMemory: (String, String) -> Unit = { _, _ -> },
    onDeleteMemory: (String) -> Unit = {},
    onRunAppScript: (String) -> Unit = {},
    onOpenAppScripts: () -> Unit = {},
    onUpdateMessageText: (String, String) -> Unit = { _, _ -> },
    onOpenLiveCenterForPlate: (VehiclePortalKind, String) -> Unit = { _, _ -> },
    onOpenInteractivePortal: (NativeVehicleServiceTab, String) -> Unit = { _, _ -> },
    onUpdateInlineCaptcha: (String) -> Unit = {},
    onUpdateInlineLast5Chassis: (String) -> Unit = {},
    onRefreshInlineCaptcha: () -> Unit = {},
    onSubmitInlineLiveLookup: () -> Unit = {},
    onSwitchInlineLookupMode: (String, String, NativeVehicleServiceTab, ChallanPortalEngine) -> Unit = { _, _, _, _ -> },
    onStartNewChat: () -> Unit,
    onOpenSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onRecordSmartActionUsed: (SmartActionType) -> Unit = {},
    onSelectSmartLauncherApp: (packageName: String, appName: String, activityName: String) -> Unit = { _, _, _ -> },
    onToggleVoiceAutoSend: (Boolean) -> Unit = {},
    onToggleAudioAutoRead: (Boolean) -> Unit = {},
    onAudioSpeechRateChange: (Float) -> Unit = {},
    onVoiceLanguageTagChange: (String) -> Unit = {},
    onBackToVehicleHome: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onSwitchToECourts: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    val listState = rememberLazyListState()
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    var isVoiceListeningActive by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showMemoryDialog by remember { mutableStateOf(false) }
    var showPersonaDialog by remember { mutableStateOf(false) }
    var isSmartActionMenuOpen by remember { mutableStateOf(false) }
    var showAudioOptionsDialog by remember { mutableStateOf(false) }
    var showAppLauncherDialog by remember { mutableStateOf(false) }
    var selectedAppIconBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var lastAppLaunchMs by remember { mutableLongStateOf(0L) }
    var isTtsReady by remember { mutableStateOf(false) }
    var isTtsSpeaking by remember { mutableStateOf(false) }
    var lastAutoReadMessageId by remember { mutableStateOf<String?>(null) }
    var newMemoryTitle by remember { mutableStateOf("") }
    var newMemoryContent by remember { mutableStateOf("") }
    var documentStudioTarget by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }

    BackHandler(enabled = isSmartActionMenuOpen) {
        isSmartActionMenuOpen = false
    }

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

    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        var engineRef: TextToSpeech? = null
        engineRef = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                runCatching {
                    engineRef?.language = Locale.forLanguageTag("en-IN")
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
            onShowMessage("No AI response text available to read aloud yet.")
            return
        }
        val engine = ttsEngine
        if (engine == null || !isTtsReady) {
            onShowMessage("Audio output (Text-to-Speech) is still initializing or unavailable on this device.")
            return
        }
        runCatching {
            val langTag = smartActionState.voiceLanguageTag
            if (langTag.isNotBlank()) {
                engine.language = Locale.forLanguageTag(langTag)
            }
            engine.setSpeechRate(smartActionState.audioSpeechRate.coerceIn(0.70f, 1.50f))
            engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "evehicle_ai_${System.currentTimeMillis()}")
        }.onFailure {
            isTtsSpeaking = false
            onShowMessage("Could not play audio output on this device.")
        }
    }

    fun stopSpeakingAloud() {
        runCatching { ttsEngine?.stop() }
        isTtsSpeaking = false
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) onAttachFiles(uris)
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        isVoiceListeningActive = false
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                if (voiceAutoSend) {
                    onSendPrompt(spoken)
                } else {
                    val combined = if (draftPrompt.isBlank()) spoken else "$draftPrompt $spoken"
                    onDraftChange(combined)
                }
            }
        }
    }

    fun launchVoiceCommandIntent() {
        val langTag = smartActionState.voiceLanguageTag
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                if (langTag.isNotBlank()) langTag else Locale.forLanguageTag("en-IN").toLanguageTag()
            )
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your eVehicle AI command…")
        }
        try {
            isVoiceListeningActive = true
            onRecordSmartActionUsed(SmartActionType.AUDIO)
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            isVoiceListeningActive = false
            onShowMessage("Voice recognition is unavailable on this device.")
        }
    }

    fun triggerAttachmentPicker() {
        if (isLoadingAttachments) return
        if (pendingAttachments.size >= 6) {
            onShowMessage("Maximum 6 attachments per message reached.")
            return
        }
        onRecordSmartActionUsed(SmartActionType.ATTACHMENT)
        filePickerLauncher.launch(
            arrayOf(
                "application/pdf",
                "image/*",
                "text/plain",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            )
        )
    }

    fun triggerSavedAppLaunch() {
        val now = System.currentTimeMillis()
        if (AdaptiveQuickActionManager.isLaunchDebounced(now, lastAppLaunchMs)) return
        val pkg = smartActionState.selectedAppPackage
        val label = smartActionState.selectedAppLabel
        val activity = smartActionState.selectedAppActivity
        if (pkg.isBlank() || !AppLauncherManager.isAppLaunchable(context, pkg)) {
            onShowMessage(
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
            .onSuccess { onRecordSmartActionUsed(SmartActionType.APP_LAUNCHER) }
            .onFailure { err ->
                onShowMessage(err.message ?: "Unable to launch $label.")
                showAppLauncherDialog = true
            }
    }

    val lastMsg = messages.lastOrNull()
    val lastAiMsg = messages.lastOrNull { !it.isUser && !it.id.startsWith("evehicle_welcome") }
    val isLastThinkingPlaceholder = lastMsg != null && !lastMsg.isUser && lastMsg.isStreaming && lastMsg.text.isBlank()
    val lastUserPromptLower = messages.lastOrNull { it.isUser }?.text?.lowercase().orEmpty()
    val isSearchContextActive = vehicleLiveState.aiPendingLookupMessageId != null || (
        isBusy && (
            lastUserPromptLower.contains("challan") ||
                lastUserPromptLower.contains("rc") ||
                lastUserPromptLower.contains("vahan") ||
                lastUserPromptLower.contains("pucc") ||
                lastUserPromptLower.contains("check") ||
                lastUserPromptLower.contains("find")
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

    val judgeController = rememberAiJudgeStateController(
        isBusy = isBusy,
        isStreaming = lastMsg?.isStreaming == true && !isLastThinkingPlaceholder,
        isThinkingPlaceholder = isLastThinkingPlaceholder,
        isSearching = isSearchContextActive,
        isTyping = draftPrompt.isNotBlank(),
        isVoiceActive = isVoiceListeningActive,
        hasLatestError = lastAiMsg?.isError == true,
        latestActionSuccessKey = latestActionSuccessKey,
        latestResponseKey = latestResponseKey
    )

    val isFreshHomeHero = messages.size <= 1 && !isBusy
    val showHeroScene = appConfig.showVehicleAiHeroBanner

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length, messages.lastOrNull()?.isStreaming, isBusy) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val quickCommands = remember {
        listOf(
            VehicleQuickCommand(
                label = "Check Challans",
                prompt = "Check pending traffic e-challans for my garage vehicles and explain how to settle or contest them",
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                iconTint = Color(0xFFF5A623)
            ),
            VehicleQuickCommand(
                label = "Lookup Plate",
                prompt = "Check live RC, PUCC, and challan status for vehicle number ",
                icon = Icons.Filled.DirectionsCar,
                iconTint = RoyalBlue
            ),
            VehicleQuickCommand(
                label = "Form 29/30 Sale",
                prompt = "Draft a complete Vehicle Sale Agreement & RTO Ownership Transfer checklist (Form 29 & Form 30)",
                icon = Icons.Filled.Description,
                iconTint = ElectricBlue
            ),
            VehicleQuickCommand(
                label = "Contest Challan",
                prompt = "Help me contest a wrong traffic e-challan in Virtual Court / Lok Adalat with a formal representation letter",
                icon = Icons.Filled.Gavel,
                iconTint = Color(0xFF6B4FE0)
            ),
            VehicleQuickCommand(
                label = "Insurance Claim",
                prompt = "Draft a Motor Insurance Claim / Ombudsman Grievance Letter citing IRDAI guidelines",
                icon = Icons.Filled.Security,
                iconTint = SuccessGreen
            ),
            VehicleQuickCommand(
                label = "Hypothecation",
                prompt = "Explain step-by-step RC Hypothecation Removal (Form 35 & Bank NOC) on Parivahan Vahan",
                icon = Icons.Filled.AutoAwesome,
                iconTint = TurquoiseAccent
            ),
            VehicleQuickCommand(
                label = "Chat History",
                prompt = "Show a quick recap of my recent eVehicle AI conversations and pending vehicle tasks",
                icon = Icons.Filled.History,
                iconTint = RoyalBlue
            )
        )
    }
    val prefillChipLabels = remember { setOf("Lookup Plate") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // EXACT eCourts AI Command Center Banner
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
                    originX = w * 0.56f,
                    baseY = h - 10.dp.toPx(),
                    archWidth = w * 0.46f,
                    archHeight = h * 0.84f,
                    primaryColor = Color(0xFF42A5F5).copy(alpha = 0.30f),
                    accentColor = Color(0xFFB5E4FF).copy(alpha = 0.48f),
                    windowColor = DeepJudicialNavy.copy(alpha = 0.60f)
                )
                drawHeaderCyanWave(w, h)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        start = 10.dp,
                        end = 12.dp,
                        top = if (isImeVisible) 4.dp else 6.dp,
                        bottom = if (isImeVisible) 10.dp else 18.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isImeVisible) 6.dp else 9.dp)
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
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Open eVehicle Menu",
                                tint = PureWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(
                            onClick = onBackToVehicleHome,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to eVehicle",
                                tint = PureWhite,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        JudicialGoldenCrest(size = 40.dp)
                        Box(
                            modifier = Modifier
                                .width(1.2.dp)
                                .height(34.dp)
                                .background(PureWhite.copy(alpha = 0.48f))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "eVehicle AI Center",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$selectedCity • $activeEngineLabel",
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
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(PureWhite)
                                .clickable { showPersonaDialog = true }
                                .testTag("vehicle_ai_persona_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = "eVehicle AI Persona",
                                tint = DeepJudicialNavy,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF0A2454).copy(alpha = 0.86f),
                            border = BorderStroke(1.2.dp, Color(0xFF2CD889)),
                            modifier = Modifier
                                .pressSpringScale(0.95f)
                                .clickable(onClick = onSwitchToECourts)
                                .testTag("vehicle_ai_switch_ecourts_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                PulsingLiveDot(
                                    color = Color(0xFF2CE88D),
                                    size = 7.dp
                                )
                                Icon(
                                    imageVector = Icons.Filled.Balance,
                                    contentDescription = null,
                                    tint = Color(0xFF56F5AB),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "eCourts",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF56F5AB)
                                )
                            }
                        }
                    }
                }

                // Exact eCourts AI History + New + Memory + Scripts Action Bar (hidden while typing)
                val activeSession = sessions.firstOrNull { it.id == activeSessionId }
                if (!isImeVisible && appConfig.showVehicleAiHistoryBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp),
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
                                .clickable { showHistoryDialog = true }
                                .testTag("vehicle_ai_chat_history_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = "Open eVehicle AI Chat History",
                                    tint = CyanHighlight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (activeSession != null) {
                                        "History (${sessions.size}) • ${activeSession.title}"
                                    } else {
                                        "Chat History (${sessions.size})"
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
                                .testTag("vehicle_ai_new_chat_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddComment,
                                    contentDescription = "Start New eVehicle AI Chat",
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

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF0D2E6B).copy(alpha = 0.88f),
                            border = BorderStroke(
                                1.dp,
                                if (appConfig.adaptiveMemoryEnabled) BurnishedGold.copy(alpha = 0.85f) else PureWhite.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .pressSpringScale(0.94f)
                                .clickable { showMemoryDialog = true }
                                .testTag("vehicle_ai_memory_pill_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Psychology,
                                    contentDescription = "eVehicle AI Memory Vault",
                                    tint = if (appConfig.adaptiveMemoryEnabled) BurnishedGold else PureWhite.copy(alpha = 0.6f),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${memories.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PureWhite
                                )
                            }
                        }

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
                                .testTag("vehicle_ai_scripts_pill_button")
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
                                    text = "${appScripts.count { it.enabled }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PureWhite
                                )
                            }
                        }
                    }

                    // Thinking Mode Switcher Strip (Gemini 3.5 Flash Lite / Balanced / Unrestricted Thinking / Deep Research)
                    if (appConfig.showVehicleAiThinkingBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VehicleAiThinkingMode.entries.forEach { mode ->
                            val selected = thinkingMode == mode
                            Surface(
                                onClick = { onSelectThinkingMode(mode) },
                                shape = CircleShape,
                                color = if (selected) CyanHighlight else Color(0xFF0D2E6B).copy(alpha = 0.72f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) CyanHighlight else CyanHighlight.copy(alpha = 0.38f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (mode == VehicleAiThinkingMode.FAST_LITE) Icons.Filled.Bolt else Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (selected) DeepJudicialNavy else CyanHighlight,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = mode.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) DeepJudicialNavy else PureWhite
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
        }

        // Full-Screen Animated AI Hero + Seamless Chat Stream & Quick Actions (EXACT eCourts AI structure!)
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
                                AiJudgeAnimationState.GREETING,
                                "Welcome! Enter any vehicle plate or RTO/Challan question below."
                            )
                        }
                    },
                    modifier = Modifier.matchParentSize()
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                if (isFreshHomeHero && showHeroScene && !isImeVisible) {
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
                                VehicleChatBubbleItem(
                                    message = msg,
                                    thinkingMode = thinkingMode,
                                    vehicleLiveState = vehicleLiveState,
                                    appConfig = appConfig,
                                    onUpdateInlineCaptcha = onUpdateInlineCaptcha,
                                    onUpdateInlineLast5Chassis = onUpdateInlineLast5Chassis,
                                    onRefreshInlineCaptcha = onRefreshInlineCaptcha,
                                    onSubmitInlineLiveLookup = onSubmitInlineLiveLookup,
                                    onSwitchInlineLookupMode = onSwitchInlineLookupMode,
                                    onOpenLiveCenterForPlate = onOpenLiveCenterForPlate,
                                    onOpenInteractivePortal = onOpenInteractivePortal,
                                    onOpenDocumentStudio = { msgId, fullText, startEdit ->
                                        documentStudioTarget = Triple(msgId, fullText, startEdit)
                                    },
                                    onNotify = onShowMessage
                                )
                            }
                        }
                    }
                }

                // Quick Action & Extension Script Chips Row (EXACT eCourts AI glass/pill design, hidden while typing)
                if (appConfig.showVehicleAiQuickChips && !isImeVisible) {
                    val manualScripts = remember(appScripts, appConfig.appScriptsEngineEnabled) {
                        if (appConfig.appScriptsEngineEnabled) {
                            appScripts.filter {
                                it.enabled && it.trigger == ScriptTriggerEvent.MANUAL_QUICK_BUTTON
                            }
                        } else emptyList()
                    }
                    LazyRow(
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(manualScripts, key = { "vscript_${it.id}" }) { script ->
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color(0xE0061B4A),
                                border = BorderStroke(1.2.dp, CyanHighlight.copy(alpha = 0.85f)),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .pressSpringScale(0.94f, enabled = !isBusy)
                                    .clickable(enabled = !isBusy) { onRunAppScript(script.id) }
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
                                key = "vchip_${cmd.label}",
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
                                                onDraftChange(cmd.prompt)
                                            } else {
                                                onSendPrompt(cmd.prompt)
                                            }
                                        }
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

                // Pending File Attachment Preview Tray (EXACT eCourts AI glass tray)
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
                                    text = "Reading RC/Challan/PDF…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(pendingAttachments, key = { it.meta.id }) { att ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (ecColors.isDark) Color(0xFF0E2C66) else PureWhite,
                                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.55f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = att.meta.kind.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (ecColors.isDark) CyanHighlight else RoyalBlue
                                            )
                                            Text(
                                                text = att.meta.displayName.take(22),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            IconButton(
                                                onClick = { onRemoveAttachment(att.meta.id) },
                                                modifier = Modifier.size(20.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Remove attachment",
                                                    tint = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // EXACT eCourts AI Adaptive Glowing Input Bar: [ SMART ACTION ] [ PROMPT INPUT ] [ NEURAL SEND ]
                val canSend = (draftPrompt.isNotBlank() || pendingAttachments.isNotEmpty()) && !isBusy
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
                        .testTag("vehicle_ai_adaptive_input_bar")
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
                                            onShowMessage("${smartActionState.selectedAppLabel} is no longer installed. Please choose an app.")
                                        }
                                        showAppLauncherDialog = true
                                    }
                                }
                            },
                            onChevronClick = { isSmartActionMenuOpen = !isSmartActionMenuOpen },
                            onDismissMenu = { isSmartActionMenuOpen = false },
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
                                value = draftPrompt,
                                onValueChange = onDraftChange,
                                enabled = !isBusy,
                                placeholder = {
                                    Text(
                                        text = if (isBusy) {
                                            "eVehicle AI is thinking…"
                                        } else if (pendingAttachments.isNotEmpty()) {
                                            "Ask AI about attached RC / Challan…"
                                        } else {
                                            "Ask eVehicle AI or enter plate (HR30…)"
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
                                        if (canSend) onSendPrompt(draftPrompt)
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = if (ecColors.isDark) MaterialTheme.colorScheme.surface else PureWhite,
                                    unfocusedContainerColor = if (ecColors.isDark) MaterialTheme.colorScheme.surface else PureWhite,
                                    disabledContainerColor = if (ecColors.isDark) MaterialTheme.colorScheme.surface else PureWhite,
                                    focusedBorderColor = if (isBusy) Color.Transparent else RoyalBlue,
                                    unfocusedBorderColor = Color.Transparent,
                                    disabledBorderColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vehicle_ai_command_input")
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
                                    onSendPrompt(draftPrompt)
                                }
                                .testTag("vehicle_ai_send_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimatedContent(
                                targetState = isBusy,
                                transitionSpec = {
                                    (scaleIn(initialScale = 0.72f, animationSpec = tween(220)) + fadeIn(tween(220))) togetherWith
                                        (scaleOut(targetScale = 0.72f, animationSpec = tween(160)) + fadeOut(tween(160)))
                                },
                                label = "vehicle_send_button_morph"
                            ) { busy ->
                                if (busy) {
                                    AnimatedNeuralSendLoader(size = 24.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send eVehicle AI Command",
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
            onTestAudioOutput = { speakTextAloud("eVehicle AI audio output is ready.") },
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
                            onShowMessage(err.message ?: "Unable to launch ${entry.appName}.")
                        }
                    }
                } else {
                    onShowMessage("Saved ${entry.appName} as your Smart App Launcher shortcut.")
                }
            },
            onLaunchCurrentApp = {
                showAppLauncherDialog = false
                triggerSavedAppLaunch()
            },
            onDismiss = { showAppLauncherDialog = false }
        )
    }

    // Native DOCX & PDF Legal/RTO Document Studio Dialog
    documentStudioTarget?.let { (msgId, text, startEdit) ->
        LegalDocumentStudioDialog(
            initialDocumentText = text,
            startInEditMode = startEdit,
            onSaveChangesToChat = { updated ->
                onUpdateMessageText(msgId, updated)
                documentStudioTarget = Triple(msgId, updated, false)
                onShowMessage("Updated eVehicle AI draft in chat.")
            },
            onDismiss = { documentStudioTarget = null },
            onNotify = onShowMessage
        )
    }

    // EXACT eCourts AI Styled Searchable Chat History Dialog
    if (showHistoryDialog) {
        VehicleAiChatHistoryDialog(
            sessions = sessions,
            activeSessionId = activeSessionId,
            onDismiss = { showHistoryDialog = false },
            onStartNewChat = {
                showHistoryDialog = false
                onStartNewChat()
            },
            onOpenSession = { sessionId ->
                showHistoryDialog = false
                onOpenSession(sessionId)
            },
            onAskAiAboutSession = { session ->
                showHistoryDialog = false
                onSendPrompt("Summarize my previous eVehicle AI chat titled \"${session.title}\" and highlight pending challans, dates, or RTO steps.")
            },
            onDeleteSession = onDeleteSession
        )
    }

    // Persistent eVehicle AI Memory Vault Dialog
    if (showMemoryDialog) {
        AlertDialog(
            onDismissRequest = { showMemoryDialog = false },
            title = { Text("eVehicle AI Memory Vault (${memories.size})", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newMemoryTitle,
                        onValueChange = { newMemoryTitle = it },
                        label = { Text("Memory Title (e.g. Primary Bike)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newMemoryContent,
                        onValueChange = { newMemoryContent = it },
                        label = { Text("Fact or Rule to Remember") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (newMemoryTitle.isNotBlank() && newMemoryContent.isNotBlank()) {
                                onAddMemory(newMemoryTitle.trim(), newMemoryContent.trim())
                                newMemoryTitle = ""
                                newMemoryContent = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepJudicialNavy),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save to AI Memory", color = PureWhite)
                    }
                    HorizontalDivider()
                    if (memories.isEmpty()) {
                        Text(
                            "No AI memories saved yet. Ask eVehicle AI \"Remember that...\" or add one above.",
                            fontSize = 12.sp
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 220.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(memories, key = { it.id }) { mem ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mem.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(mem.content, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Memory", modifier = Modifier.size(18.dp))
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMemoryDialog = false }) { Text("Done") }
            }
        )
    }

    // Adaptive Persona Selector Dialog
    if (showPersonaDialog) {
        AlertDialog(
            onDismissRequest = { showPersonaDialog = false },
            title = { Text("eVehicle AI Response Persona", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiPersonaStyle.entries.forEach { style ->
                        val selected = style == activePersona
                        Surface(
                            onClick = {
                                onSelectPersona(style)
                                showPersonaDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) RoyalBlue.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (selected) RoyalBlue else ecColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(style.label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (selected) RoyalBlue else ecColors.primaryText)
                                Text(style.shortHint, fontSize = 12.sp, color = ecColors.secondaryText)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPersonaDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun VehicleChatBubbleItem(
    message: AiChatMessage,
    thinkingMode: VehicleAiThinkingMode,
    vehicleLiveState: VehicleLiveFetchState,
    appConfig: AppCustomizationConfig,
    onUpdateInlineCaptcha: (String) -> Unit,
    onUpdateInlineLast5Chassis: (String) -> Unit,
    onRefreshInlineCaptcha: () -> Unit,
    onSubmitInlineLiveLookup: () -> Unit,
    onSwitchInlineLookupMode: (String, String, NativeVehicleServiceTab, ChallanPortalEngine) -> Unit,
    onOpenLiveCenterForPlate: (VehiclePortalKind, String) -> Unit,
    onOpenInteractivePortal: (NativeVehicleServiceTab, String) -> Unit,
    onOpenDocumentStudio: (messageId: String, fullText: String, startInEditMode: Boolean) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val ecColorsBubble = LocalECourtsColors.current
    val alignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Column(
            modifier = Modifier.widthIn(max = 350.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Executed Tool Badges (EXACT eCourts AI Gold-Bordered Action Cards)
            AnimatedVisibility(visible = appConfig.showAiToolCallBadges && message.actions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    message.actions.forEach { action ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            ),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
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
                            }
                        }
                    }
                }
            }

            // Floating Hero Welcome Card (EXACT match to eCourts AI welcome card)
            if (message.id.startsWith("evehicle_welcome") && !message.isUser && !message.isError) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ecColorsBubble.cardBorder),
                    shadowElevation = 5.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .clipToBounds()
                        ) {
                            val w = size.width
                            val h = size.height
                            if (w <= 2f || h <= 2f) return@Canvas
                            val lightWave = Path().apply {
                                moveTo(0f, h * 0.72f)
                                cubicTo(w * 0.28f, h * 0.96f, w * 0.72f, h * 0.92f, w, h * 0.68f)
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(
                                path = lightWave,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        ElectricBlue.copy(alpha = 0.22f),
                                        CyanHighlight.copy(alpha = 0.16f),
                                        ElectricBlue.copy(alpha = 0.28f)
                                    )
                                )
                            )
                            val deepWave = Path().apply {
                                moveTo(0f, h * 0.84f)
                                cubicTo(w * 0.26f, h * 1.04f, w * 0.70f, h * 0.94f, w, h * 0.80f)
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

                        JudicialScalesCornerAccent(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 6.dp, bottom = 14.dp)
                                .size(66.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            JudicialAiAvatarBadge(size = 62.dp)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Welcome to eVehicle AI",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (ecColorsBubble.isDark) PureWhite else DeepJudicialNavy
                                )
                                RichAiResponseContent(
                                    rawText = message.text,
                                    isStreaming = false,
                                    richFormattingEnabled = appConfig.richAiTablesAndColorsEnabled
                                )
                            }
                        }
                    }
                }
            } else {
                val isStreamingAiBubble = !message.isUser && !message.isError && message.isStreaming
                val isThinkingPlaceholder = isStreamingAiBubble && message.text.isBlank()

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
                                        Brush.horizontalGradient(listOf(DeepJudicialNavy, RoyalBlue))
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
                                        color = if (message.isUser) PureWhite.copy(alpha = 0.16f) else ecColorsBubble.iceSurface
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

                        AnimatedAiRespondingHeader(
                            isStreaming = isStreamingAiBubble && !isThinkingPlaceholder
                        )

                        if (isThinkingPlaceholder) {
                            JudicialAiThinkingVisualizer(
                                statusHint = when (thinkingMode) {
                                    VehicleAiThinkingMode.DEEP_THINKING -> "Unrestricted deep thinking on vehicle & MV Act data…"
                                    VehicleAiThinkingMode.UNRESTRICTED_RESEARCH -> "Running deep research & RTO drafting…"
                                    else -> "Analyzing vehicle, Parivahan & RTO data…"
                                }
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

                        // Inline Live Vehicle Lookup + CAPTCHA Card inside Chat (Plate-Only RTO Fetch + Paste button!)
                        message.vehicleCard?.let { card ->
                            InlineVehicleAiCard(
                                messageId = message.id,
                                card = card,
                                liveState = vehicleLiveState,
                                isActiveLiveTarget = vehicleLiveState.aiPendingLookupMessageId == message.id,
                                showCaptchaPasteButton = appConfig.vehicleShowCaptchaPasteButton,
                                showInteractivePortalSync = appConfig.vehicleShowInteractivePortalSync,
                                onUpdateCaptcha = onUpdateInlineCaptcha,
                                onUpdateLast5Chassis = onUpdateInlineLast5Chassis,
                                onRefreshCaptcha = onRefreshInlineCaptcha,
                                onSubmitLookup = onSubmitInlineLiveLookup,
                                onSwitchLookupMode = { svc, eng ->
                                    onSwitchInlineLookupMode(message.id, card.registrationNumber, svc, eng)
                                },
                                onOpenLiveCenter = { portal -> onOpenLiveCenterForPlate(portal, card.registrationNumber) },
                                onOpenInteractivePortal = { svc -> onOpenInteractivePortal(svc, card.registrationNumber) }
                            )
                        }

                        // Inline DOCX & PDF Preview Card (EXACT eCourts AI behavior)
                        val showInlineDocPreview = appConfig.inlineDocxPdfPreviewEnabled &&
                            !message.isUser &&
                            !message.isError &&
                            !message.isStreaming &&
                            !message.id.startsWith("evehicle_welcome") &&
                            (LegalDocumentExporter.looksLikeExportableLegalDocument(message.text) || message.text.length >= 360)

                        if (showInlineDocPreview) {
                            InlineLegalDocumentPreviewCard(
                                documentText = message.text,
                                onOpenPreviewAndEdit = { startEdit ->
                                    onOpenDocumentStudio(message.id, message.text, startEdit)
                                },
                                onNotify = onNotify
                            )
                        }

                        // View / Edit • Copy • Share Action Bar (EXACT eCourts AI actions!)
                        val isSubstantialAiReply = !message.isUser &&
                            !message.isError &&
                            !message.isStreaming &&
                            !message.id.startsWith("evehicle_welcome") &&
                            message.text.length >= 120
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
                                        cm?.setPrimaryClip(ClipData.newPlainText("eVehicle AI Reply", message.text))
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
                                                putExtra(Intent.EXTRA_SUBJECT, "eVehicle AI Report / Draft")
                                                putExtra(Intent.EXTRA_TEXT, message.text)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share eVehicle AI Reply"))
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
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleAiChatHistoryDialog(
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
                .testTag("vehicle_ai_chat_history_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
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
                                    text = "eVehicle AI Chat History",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PureWhite
                                )
                                Text(
                                    text = "${sessions.size} cloud-synced conversation(s) • tap to reopen",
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
                                modifier = Modifier.clickable(onClick = onStartNewChat)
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
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close Chat History",
                                    tint = PureWhite,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search past vehicle chats by plate, challan, or topic…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = null, tint = RoyalBlue)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(imageVector = Icons.Filled.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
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
                            text = if (sessions.isEmpty()) "No previous eVehicle AI chats yet" else "No matching chats found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (sessions.isEmpty()) {
                                "Every eVehicle AI conversation is automatically saved to your cloud account so it stays synced across restarts and reinstalls."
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
                            val formattedTime = remember(session.updatedAtMillis) {
                                runCatching {
                                    Instant.ofEpochMilli(session.updatedAtMillis)
                                        .atZone(ZoneId.systemDefault())
                                        .format(timeFormatter)
                                }.getOrDefault("")
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isActive) {
                                    RoyalBlue.copy(alpha = if (ecColors.isDark) 0.22f else 0.08f)
                                } else {
                                    ecColors.cardSurface
                                },
                                border = BorderStroke(
                                    width = if (isActive) 1.4.dp else 1.dp,
                                    color = if (isActive) RoyalBlue else ecColors.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSession(session.id) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = session.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isActive) {
                                            Surface(
                                                shape = CircleShape,
                                                color = RoyalBlue
                                            ) {
                                                Text(
                                                    text = "Active",
                                                    color = PureWhite,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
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
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "$formattedTime • ${session.messages.size} msg",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ecColors.secondaryText
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(
                                                onClick = { onAskAiAboutSession(session) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                modifier = Modifier.heightIn(min = 40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text("Recap", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(
                                                onClick = { onDeleteSession(session.id) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.DeleteOutline,
                                                    contentDescription = "Delete chat",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(19.dp)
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
}

@Composable
private fun InlineVehicleAiCard(
    messageId: String,
    card: AiVehicleCardData,
    liveState: VehicleLiveFetchState,
    isActiveLiveTarget: Boolean,
    showCaptchaPasteButton: Boolean = true,
    showInteractivePortalSync: Boolean = true,
    onUpdateCaptcha: (String) -> Unit,
    onUpdateLast5Chassis: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    onSubmitLookup: () -> Unit,
    onSwitchLookupMode: (NativeVehicleServiceTab, ChallanPortalEngine) -> Unit,
    onOpenLiveCenter: (VehiclePortalKind) -> Unit,
    onOpenInteractivePortal: (NativeVehicleServiceTab) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val cleanPlate = remember(card.registrationNumber) { normalizeIndianPlate(card.registrationNumber) }
    val targetService = if (isActiveLiveTarget) {
        liveState.activeService
    } else {
        card.pendingLiveService ?: card.highlightedPortal?.toNativeServiceTab() ?: NativeVehicleServiceTab.ECHALLAN
    }
    val liveChallansForPlate = remember(liveState.fetchedChallansByPlate, card.liveChallans, cleanPlate) {
        if (liveState.fetchedChallansByPlate.containsKey(cleanPlate)) {
            liveState.fetchedChallansByPlate[cleanPlate].orEmpty()
        } else {
            card.liveChallans
        }
    }
    val liveRcForPlate = liveState.fetchedRcByPlate[cleanPlate] ?: card.liveRc
    val livePuccForPlate = liveState.fetchedPuccByPlate[cleanPlate] ?: card.livePucc
    val verifiedNote = liveState.lastChallanCheckByPlate[cleanPlate] ?: card.lastChallanVerifiedNote
    val pendingChallans = remember(liveChallansForPlate) { liveChallansForPlate.filter { it.isPending } }
    val totalPendingFine = remember(pendingChallans) { pendingChallans.sumOf { it.fineAmountInr } }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (ecColors.isDark) Color(0xFF0E224A) else Color(0xFFF0F6FF),
        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.formattedPlate.ifBlank { card.registrationNumber },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy
                    )
                    Text(
                        text = "${card.rtoCode} • ${card.rtoOfficeName.ifBlank { card.stateName }}",
                        fontSize = 11.sp,
                        color = ecColors.secondaryText
                    )
                }
                if (card.inGarage) {
                    Surface(shape = CircleShape, color = Color(0xFF15803D)) {
                        Text("In Garage", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }

            // 1-Tap Live RTO Service Switcher right inside chat (Plate-Only Challan is default — No Chassis Needed!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val quickModes = listOf(
                    Triple("Challan (No Chassis)", NativeVehicleServiceTab.ECHALLAN, ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY),
                    Triple("Parivahan", NativeVehicleServiceTab.ECHALLAN, ChallanPortalEngine.PARIVAHAN_ECHALLAN),
                    Triple("Vahan RC", NativeVehicleServiceTab.VAHAN_RC, liveState.challanEngine),
                    Triple("PUCC", NativeVehicleServiceTab.PUCC, liveState.challanEngine)
                )
                quickModes.forEach { (label, svc, eng) ->
                    val selected = isActiveLiveTarget && liveState.activeService == svc &&
                        (svc != NativeVehicleServiceTab.ECHALLAN || liveState.challanEngine == eng)
                    Surface(
                        onClick = { onSwitchLookupMode(svc, eng) },
                        shape = CircleShape,
                        color = if (selected) RoyalBlue else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) RoyalBlue else ecColors.cardBorder)
                    ) {
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else ecColors.primaryText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            liveRcForPlate?.let { rc ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ecColors.orderLinkGreen.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "RTO Verified RC • ${rc.makerModel.ifBlank { rc.vehicleClass }}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ecColors.orderLinkGreen
                        )
                        Text(
                            text = listOfNotNull(
                                rc.ownerName.takeIf { it.isNotBlank() }?.let { "Owner: $it" },
                                rc.fuelType.takeIf { it.isNotBlank() },
                                rc.rcStatus.takeIf { it.isNotBlank() },
                                rc.insuranceValidUpto.takeIf { it.isNotBlank() }?.let { "Ins: $it" },
                                rc.puccValidUpto.takeIf { it.isNotBlank() }?.let { "PUCC: $it" }
                            ).joinToString(" • "),
                            fontSize = 11.sp,
                            color = ecColors.primaryText
                        )
                    }
                }
            }

            livePuccForPlate?.let { pucc ->
                Text(
                    text = "RTO Verified PUCC: ${pucc.certificateNumber.ifBlank { "Active" }} • Valid upto ${pucc.validUpto.ifBlank { "Verified" }} (${pucc.status})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ecColors.orderLinkGreen
                )
            }

            // Verified Challan Summary + Full Inline RTO-Verified Challan Cards
            if (pendingChallans.isNotEmpty()) {
                Text(
                    text = "RTO Verified Pending Challans: ${pendingChallans.size} (₹$totalPendingFine)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ecColors.requiredAsterisk
                )
            } else if (!verifiedNote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF15803D).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color(0xFF15803D).copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = verifiedNote,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF15803D),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            } else if (!card.challanSummary.isNullOrBlank()) {
                Text(card.challanSummary, fontSize = 12.sp, color = ecColors.secondaryText)
            }

            if (liveChallansForPlate.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    liveChallansForPlate.take(8).forEach { ch ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (ch.isPending) Color(0xFFDC2626).copy(alpha = 0.35f) else Color(0xFF15803D).copy(alpha = 0.30f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ch.challanNumber.ifBlank { "Challan" },
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ecColors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = (if (ch.isPending) Color(0xFFDC2626) else Color(0xFF15803D)).copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "${ch.status} • ${if (ch.fineAmountInr > 0) "₹${ch.fineAmountInr}" else "Check"}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (ch.isPending) Color(0xFFDC2626) else Color(0xFF15803D),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = ch.offence,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ecColors.primaryText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metaLine = listOfNotNull(
                                    ch.challanDate.takeIf { it.isNotBlank() },
                                    ch.place.takeIf { it.isNotBlank() },
                                    ch.courtName.takeIf { it.isNotBlank() },
                                    ch.sourcePortal.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                if (metaLine.isNotBlank()) {
                                    Text(metaLine, fontSize = 10.sp, color = ecColors.secondaryText, maxLines = 2)
                                }
                            }
                        }
                    }
                    if (liveChallansForPlate.size > 8) {
                        Text(
                            text = "+${liveChallansForPlate.size - 8} more challan(s) — tap Live Center to view all.",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RoyalBlue
                        )
                    }
                }
            }

            // Inline Cleaned CAPTCHA solver when live lookup is active for this chat card
            if (isActiveLiveTarget) {
                val isPlateOnlyChallan = liveState.activeService == NativeVehicleServiceTab.ECHALLAN &&
                    liveState.challanEngine == ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY
                val needsChassisField = liveState.activeService == NativeVehicleServiceTab.PUCC ||
                    (liveState.activeService == NativeVehicleServiceTab.ECHALLAN &&
                        liveState.challanEngine == ChallanPortalEngine.PARIVAHAN_ECHALLAN &&
                        liveState.requiresChassisOrEngine)

                if (needsChassisField) {
                    OutlinedTextField(
                        value = liveState.last5ChassisOrEngine,
                        onValueChange = onUpdateLast5Chassis,
                        label = {
                            Text(
                                text = if (liveState.activeService == NativeVehicleServiceTab.PUCC) {
                                    "Last 5 digits of Chassis No. (Required for PUCC)"
                                } else {
                                    "Last 5 Chassis / Engine No. (Optional — or tap Challan No Chassis)"
                                },
                                fontSize = 11.sp
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                ClearCaptchaDisplaySection(
                    captchaBitmap = liveState.captchaBitmap,
                    isLoading = liveState.isCaptchaLoading,
                    loadingMessage = when {
                        isPlateOnlyChallan -> "Loading ${liveState.virtualCourtState} Virtual Traffic Court CAPTCHA…"
                        liveState.activeService == NativeVehicleServiceTab.VAHAN_RC -> "Loading Vahan RC CAPTCHA…"
                        liveState.activeService == NativeVehicleServiceTab.PUCC -> "Loading Parivahan PUCC CAPTCHA…"
                        else -> "Loading Parivahan e-Challan CAPTCHA…"
                    },
                    emptyMessage = "Tap Refresh or choose a portal tab above",
                    onRefreshCaptcha = onRefreshCaptcha,
                    refreshEnabled = !liveState.isSubmitting
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = liveState.captchaInput,
                        onValueChange = onUpdateCaptcha,
                        placeholder = { Text("Enter CAPTCHA", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (showCaptchaPasteButton) {
                        CaptchaPasteSideButton(
                            onPasteText = onUpdateCaptcha,
                            enabled = !liveState.isSubmitting,
                            testTagName = "vehicle_ai_inline_captcha_paste_button"
                        )
                    }
                }

                liveState.statusMessage?.takeIf { it.isNotBlank() }?.let { status ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF15803D).copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = status,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF15803D),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
                liveState.errorMessage?.takeIf { it.isNotBlank() }?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFDC2626).copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFDC2626),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }

                Button(
                    onClick = onSubmitLookup,
                    enabled = !liveState.isSubmitting && !liveState.isCaptchaLoading && liveState.captchaInput.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlateOnlyChallan) Color(0xFF15803D) else RoyalBlue
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (liveState.isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Fetching 100% RTO Verified Data…", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    } else {
                        Text(
                            text = if (isPlateOnlyChallan) "Fetch RTO Challans (Plate Only)" else "Verify & Fetch Live RTO Data",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (showInteractivePortalSync) {
                    Button(
                        onClick = { onOpenInteractivePortal(targetService) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Official Sync", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = { onOpenLiveCenter(card.highlightedPortal ?: VehiclePortalKind.ECHALLAN) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = if (showInteractivePortalSync) Modifier else Modifier.fillMaxWidth()
                ) {
                    Text("Live Center", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
