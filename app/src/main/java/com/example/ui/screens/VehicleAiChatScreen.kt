package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.LoadedAiAttachment
import com.example.data.AiChatMessage
import com.example.data.AiChatSession
import com.example.data.AiMemoryItem
import com.example.data.AiPersonaStyle
import com.example.data.AiVehicleCardData
import com.example.data.AppExtensionScript
import com.example.data.NativeVehicleServiceTab
import com.example.data.VehicleAiThinkingMode
import com.example.data.VehicleLiveFetchState
import com.example.data.VehiclePortalKind
import com.example.ui.components.InlineLegalDocumentPreviewCard
import com.example.ui.components.LegalDocumentStudioDialog
import com.example.ui.components.RichAiResponseContent
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import java.util.Locale

/**
 * Full eCourts-parity **eVehicle AI** Assistant:
 * - Gemini 3.5 Flash Lite primary + Unrestricted Deep Thinking / Deep Research modes
 * - Searchable eVehicle AI Chat History
 * - Multimodal File Attachments (RC, Insurance, PUCC, Challan PDFs & photos)
 * - Voice Mic Dictation + Text-to-Speech Read-Aloud
 * - Persistent eVehicle AI Memory Vault + Adaptive Persona Switcher + App Extension Scripts
 * - Native DOCX & PDF Legal/RTO Document Studio directly below drafted replies
 * - Live Inline Vehicle Lookup Card with CAPTCHA solver & Official Portal Sync
 * - Strict IME-safe layout (hides chips/secondary bars while typing)
 */
@Composable
fun VehicleAiChatScreen(
    messages: List<AiChatMessage>,
    sessions: List<AiChatSession>,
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
    onDraftChange: (String) -> Unit,
    onSendPrompt: (String) -> Unit,
    onSelectThinkingMode: (VehicleAiThinkingMode) -> Unit = {},
    onSelectPersona: (AiPersonaStyle) -> Unit = {},
    onAttachFiles: (List<Uri>) -> Unit = {},
    onRemoveAttachment: (String) -> Unit = {},
    onAddMemory: (String, String) -> Unit = { _, _ -> },
    onDeleteMemory: (String) -> Unit = {},
    onRunAppScript: (String) -> Unit = {},
    onUpdateMessageText: (String, String) -> Unit = { _, _ -> },
    onOpenLiveCenterForPlate: (VehiclePortalKind, String) -> Unit = { _, _ -> },
    onOpenInteractivePortal: (NativeVehicleServiceTab, String) -> Unit = { _, _ -> },
    onUpdateInlineCaptcha: (String) -> Unit = {},
    onUpdateInlineLast5Chassis: (String) -> Unit = {},
    onRefreshInlineCaptcha: () -> Unit = {},
    onSubmitInlineLiveLookup: () -> Unit = {},
    onStartNewChat: () -> Unit,
    onOpenSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onBackToVehicleHome: () -> Unit = {},
    onSwitchToECourts: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    val listState = rememberLazyListState()
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    var showHistoryDialog by remember { mutableStateOf(false) }
    var historySearch by remember { mutableStateOf("") }
    var showMemoryDialog by remember { mutableStateOf(false) }
    var showPersonaDialog by remember { mutableStateOf(false) }
    var newMemoryTitle by remember { mutableStateOf("") }
    var newMemoryContent by remember { mutableStateOf("") }
    var documentStudioTarget by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) } // (msgId, text, startEdit)
    var ttsEnabled by remember { mutableStateOf(false) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                runCatching { ttsEngine?.language = Locale.forLanguageTag("en-IN") }
            }
        }
        ttsEngine = tts
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
            ttsEngine = null
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) onAttachFiles(uris)
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                val combined = if (draftPrompt.isBlank()) spoken else "$draftPrompt $spoken"
                onDraftChange(combined)
            }
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    // Optional TTS auto-read when latest AI reply finishes streaming
    val latestAiDone = messages.lastOrNull()?.takeIf { !it.isUser && !it.isStreaming && it.text.isNotBlank() }
    LaunchedEffect(latestAiDone?.id, ttsEnabled) {
        if (ttsEnabled && latestAiDone != null) {
            val cleanSpeech = latestAiDone.text
                .replace(Regex("[#*`|_>-]+"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(900)
            runCatching {
                ttsEngine?.speak(cleanSpeech, TextToSpeech.QUEUE_FLUSH, null, latestAiDone.id)
            }
        }
    }

    val quickPrompts = remember {
        listOf(
            "Check pending challans for my garage vehicles",
            "Draft Vehicle Sale Agreement (Form 29/30)",
            "Contest wrong traffic challan in Virtual Court",
            "Draft Insurance Claim / Grievance Letter",
            "Explain RC hypothecation removal (Form 35)"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ecColors.canvasBackground)
            .imePadding()
    ) {
        // Header with Back to eVehicle, Engine Badge, Memory, Persona, Voice TTS, History, New Chat, Switch to eCourts
        Surface(
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(DeepJudicialNavy, PremiumNavy, Color(0xFF0A3282))
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = if (isImeVisible) 6.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackToVehicleHome) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to eVehicle", tint = PureWhite)
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CyanHighlight.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DirectionsCar,
                            contentDescription = null,
                            tint = CyanHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "eVehicle AI",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isImeVisible) {
                            Text(
                                text = activeEngineLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanHighlight.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = {
                        ttsEnabled = !ttsEnabled
                        if (!ttsEnabled) runCatching { ttsEngine?.stop() }
                        onShowMessage(if (ttsEnabled) "Voice read-aloud enabled" else "Voice read-aloud muted")
                    }) {
                        Icon(
                            if (ttsEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                            contentDescription = "TTS",
                            tint = if (ttsEnabled) CyanHighlight else PureWhite.copy(alpha = 0.78f)
                        )
                    }
                    IconButton(onClick = { showMemoryDialog = true }) {
                        Icon(Icons.Filled.Psychology, contentDescription = "Memory Vault", tint = PureWhite)
                    }
                    IconButton(onClick = { showPersonaDialog = true }) {
                        Icon(Icons.Filled.Tune, contentDescription = "Persona", tint = PureWhite)
                    }
                    IconButton(onClick = { showHistoryDialog = true }) {
                        Icon(Icons.Filled.History, contentDescription = "Chat History", tint = PureWhite)
                    }
                    IconButton(onClick = onStartNewChat) {
                        Icon(Icons.Filled.AddComment, contentDescription = "New Chat", tint = CyanHighlight)
                    }
                    IconButton(onClick = onSwitchToECourts) {
                        Icon(Icons.Filled.Balance, contentDescription = "Switch to eCourts", tint = PureWhite)
                    }
                }

                // Thinking Mode Selector Strip (Gemini 3.5 Flash Lite / Balanced / Unrestricted Thinking / Deep Research)
                if (!isImeVisible) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VehicleAiThinkingMode.entries.forEach { mode ->
                            val selected = thinkingMode == mode
                            Surface(
                                onClick = { onSelectThinkingMode(mode) },
                                shape = CircleShape,
                                color = if (selected) CyanHighlight else Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) CyanHighlight else Color.White.copy(alpha = 0.25f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        if (mode == VehicleAiThinkingMode.FAST_LITE) Icons.Filled.Bolt else Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (selected) DeepJudicialNavy else Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = mode.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) DeepJudicialNavy else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Manual App Scripts Quick Bar (hidden while typing)
        val manualScripts = remember(appScripts) { appScripts.filter { it.enabled }.take(6) }
        if (!isImeVisible && manualScripts.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ecColors.cardSurface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                manualScripts.forEach { script ->
                    FilterChip(
                        selected = false,
                        onClick = { onRunAppScript(script.id) },
                        label = { Text("⚡ ${script.name}", fontSize = 11.sp, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ElectricBlue.copy(alpha = 0.08f)
                        )
                    )
                }
            }
        }

        // Chat Messages
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.isUser
                val isLongDraft = !isUser && !msg.isStreaming && !msg.isError && msg.text.length >= 280
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp
                        ),
                        color = if (isUser) {
                            RoyalBlue
                        } else if (msg.isError) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = if (isUser) null else BorderStroke(1.dp, ecColors.cardBorder),
                        modifier = Modifier.fillMaxWidth(if (isUser) 0.86f else 0.96f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!isUser) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "eVehicle AI • ${thinkingMode.badge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (ecColors.isDark) CyanHighlight else RoyalBlue
                                    )
                                }
                            }
                            if (msg.attachments.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    msg.attachments.forEach { att ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isUser) Color.White.copy(alpha = 0.18f) else ElectricBlue.copy(alpha = 0.10f)
                                        ) {
                                            Text(
                                                text = "📎 ${att.displayName}",
                                                fontSize = 11.sp,
                                                color = if (isUser) PureWhite else RoyalBlue,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (msg.isStreaming && msg.text.isBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = when (thinkingMode) {
                                            VehicleAiThinkingMode.DEEP_THINKING -> "Unrestricted deep thinking on vehicle & MV Act data…"
                                            VehicleAiThinkingMode.UNRESTRICTED_RESEARCH -> "Running deep research & drafting…"
                                            else -> "Analyzing vehicle, Parivahan & RTO data…"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else if (isUser) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureWhite
                                )
                            } else {
                                RichAiResponseContent(
                                    rawText = msg.text,
                                    isStreaming = msg.isStreaming,
                                    richFormattingEnabled = true
                                )
                            }

                            // Inline Live Vehicle Lookup + CAPTCHA Card inside Chat!
                            msg.vehicleCard?.let { card ->
                                InlineVehicleAiCard(
                                    card = card,
                                    liveState = vehicleLiveState,
                                    isActiveLiveTarget = vehicleLiveState.aiPendingLookupMessageId == msg.id,
                                    onUpdateCaptcha = onUpdateInlineCaptcha,
                                    onUpdateLast5Chassis = onUpdateInlineLast5Chassis,
                                    onRefreshCaptcha = onRefreshInlineCaptcha,
                                    onSubmitLookup = onSubmitInlineLiveLookup,
                                    onOpenLiveCenter = { portal -> onOpenLiveCenterForPlate(portal, card.registrationNumber) },
                                    onOpenInteractivePortal = { svc -> onOpenInteractivePortal(svc, card.registrationNumber) }
                                )
                            }

                            // Executed Tool Badges
                            if (msg.actions.isNotEmpty()) {
                                msg.actions.forEach { act ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ElectricBlue.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            text = "${act.label}: ${act.detail}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            // Native DOCX & PDF Legal/RTO Document Studio Card (same as eCourts AI!)
                            if (isLongDraft) {
                                InlineLegalDocumentPreviewCard(
                                    documentText = msg.text,
                                    onOpenPreviewAndEdit = { startEdit ->
                                        documentStudioTarget = Triple(msg.id, msg.text, startEdit)
                                    },
                                    onNotify = onShowMessage
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pending Multimodal Attachment Chips
        if (pendingAttachments.isNotEmpty() || isLoadingAttachments) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ecColors.cardSurface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isLoadingAttachments) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text("Extracting RC/Insurance/PDF…", fontSize = 11.sp, color = ecColors.secondaryText)
                }
                pendingAttachments.forEach { att ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElectricBlue.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "${att.meta.kind.badge}: ${att.meta.displayName.take(22)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy
                            )
                            IconButton(
                                onClick = { onRemoveAttachment(att.meta.id) },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        // Quick prompt chips (hidden while keyboard is open so typing never glitches)
        if (!isImeVisible && !isBusy) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEach { suggestion ->
                    Surface(
                        onClick = { onSendPrompt(suggestion) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ecColors.cardBorder)
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Input Composer with Multimodal Attach + Voice Mic + Send
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        filePickerLauncher.launch(arrayOf("application/pdf", "image/*", "text/plain", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                    },
                    enabled = !isBusy
                ) {
                    Icon(Icons.Filled.AttachFile, contentDescription = "Attach RC/PDF/Photo", tint = RoyalBlue)
                }
                OutlinedTextField(
                    value = draftPrompt,
                    onValueChange = onDraftChange,
                    placeholder = {
                        Text(
                            text = "Ask eVehicle AI or enter plate (e.g. HR30AG8437)…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 13.sp
                        )
                    },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if ((draftPrompt.isNotBlank() || pendingAttachments.isNotEmpty()) && !isBusy) {
                                onSendPrompt(draftPrompt)
                            }
                        }
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = ecColors.cardBorder
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to eVehicle AI…")
                            }
                            voiceLauncher.launch(intent)
                        }.onFailure {
                            onShowMessage("Voice dictation unavailable on this device.")
                        }
                    },
                    enabled = !isBusy
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = "Voice Input", tint = RoyalBlue)
                }
                val canSend = (draftPrompt.isNotBlank() || pendingAttachments.isNotEmpty()) && !isBusy
                Surface(
                    onClick = { if (canSend) onSendPrompt(draftPrompt) },
                    enabled = canSend,
                    shape = CircleShape,
                    color = if (canSend) RoyalBlue else ecColors.cardBorder,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = PureWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Native DOCX & PDF Legal/RTO Document Studio Dialog
    documentStudioTarget?.let { (msgId, text, startEdit) ->
        LegalDocumentStudioDialog(
            initialDocumentText = text,
            startInEditMode = startEdit,
            onSaveChangesToChat = { updated ->
                onUpdateMessageText(msgId, updated)
                onShowMessage("Updated eVehicle AI draft in chat.")
            },
            onDismiss = { documentStudioTarget = null },
            onNotify = onShowMessage
        )
    }

    // Searchable eVehicle AI Chat History Dialog
    if (showHistoryDialog) {
        val filteredSessions = remember(sessions, historySearch) {
            val q = historySearch.trim().lowercase()
            if (q.isBlank()) sessions else sessions.filter {
                it.title.lowercase().contains(q) || it.preview.lowercase().contains(q)
            }
        }
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("eVehicle AI Chat History", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = historySearch,
                        onValueChange = { historySearch = it },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        placeholder = { Text("Search saved chats…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (filteredSessions.isEmpty()) {
                        Text("No matching eVehicle AI conversations yet.")
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredSessions, key = { it.id }) { s ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onOpenSession(s.id)
                                            showHistoryDialog = false
                                        }
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (s.preview.isNotBlank()) {
                                            Text(
                                                text = s.preview,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteSession(s.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete")
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showHistoryDialog = false
                    onStartNewChat()
                }) { Text("New Chat") }
            },
            dismissButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text("Close") }
            }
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
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save to eVehicle Memory")
                    }
                    HorizontalDivider()
                    if (memories.isEmpty()) {
                        Text("No eVehicle memories saved yet. Ask eVehicle AI \"Remember that...\" or add one above.", fontSize = 12.sp)
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
private fun InlineVehicleAiCard(
    card: AiVehicleCardData,
    liveState: VehicleLiveFetchState,
    isActiveLiveTarget: Boolean,
    onUpdateCaptcha: (String) -> Unit,
    onUpdateLast5Chassis: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    onSubmitLookup: () -> Unit,
    onOpenLiveCenter: (VehiclePortalKind) -> Unit,
    onOpenInteractivePortal: (NativeVehicleServiceTab) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val targetService = card.pendingLiveService ?: card.highlightedPortal?.toNativeServiceTab() ?: NativeVehicleServiceTab.ECHALLAN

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

            card.liveRc?.let { rc ->
                Text(
                    text = "Live RC: ${rc.makerModel.ifBlank { rc.vehicleClass }} • Owner: ${rc.ownerName.ifBlank { "Verified" }} • ${rc.rcStatus}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ecColors.primaryText
                )
            }
            if (card.pendingChallanCount > 0) {
                Text(
                    text = "Pending Challans: ${card.pendingChallanCount} (₹${card.totalPendingFineInr})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFDC2626)
                )
            } else if (!card.challanSummary.isNullOrBlank()) {
                Text(card.challanSummary, fontSize = 12.sp, color = ecColors.secondaryText)
            }

            // Inline CAPTCHA solver when live lookup is active for this chat card
            if (isActiveLiveTarget) {
                if (liveState.requiresChassisOrEngine) {
                    OutlinedTextField(
                        value = liveState.last5ChassisOrEngine,
                        onValueChange = onUpdateLast5Chassis,
                        label = { Text("Last 5 digits of Chassis / Engine No.", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            liveState.isCaptchaLoading -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            liveState.captchaBitmap != null -> Image(
                                bitmap = liveState.captchaBitmap.asImageBitmap(),
                                contentDescription = "Live Portal CAPTCHA",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(4.dp)
                            )
                            else -> Text("Tap Refresh or Official Sync", fontSize = 11.sp, color = Color(0xFF64748B))
                        }
                    }
                    IconButton(onClick = onRefreshCaptcha) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh CAPTCHA", tint = RoyalBlue)
                    }
                }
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
                    Button(
                        onClick = onSubmitLookup,
                        enabled = !liveState.isSubmitting && liveState.captchaInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                    ) {
                        Text(if (liveState.isSubmitting) "…" else "Fetch", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                liveState.errorMessage?.let { err ->
                    Text(err, fontSize = 11.sp, color = Color(0xFFDC2626))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onOpenInteractivePortal(targetService) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Official Portal Sync", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onOpenLiveCenter(card.highlightedPortal ?: VehiclePortalKind.ECHALLAN) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text("Live Center", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
