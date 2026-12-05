package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.AiDriveUploadCard
import com.example.data.AiOrderExplanationCard
import com.example.data.AiPendingCaseLookup
import com.example.data.AppTab
import com.example.data.CaseStatusFilter
import com.example.data.CourtTier
import com.example.data.DirectoryCaseRecord
import com.example.data.DriveConnectionState
import com.example.data.ExecutedAction
import com.example.data.SavedCase
import com.example.drive.CLOUD_DRIVE_API_ENABLE_URL
import com.example.drive.CLOUD_OAUTH_AUDIENCE_URL
import com.example.drive.LocalCaseVaultManager
import com.example.firebase.AppCheckDiagnostics
import com.example.network.ECourtsSessionDiagnostics
import com.example.pdf.CourtOrderPdfExporter
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonDocket
import com.example.ui.theme.EmeraldGrant
import com.example.ui.theme.JudicialNavy
import com.example.ui.theme.JudicialNavyLight
import com.example.ui.theme.OnJudicialNavy
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class QuickCommand(val label: String, val prompt: String)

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
    onVoiceError: (String) -> Unit
) {
    val context = LocalContext.current
    var inputText by rememberSaveable { mutableStateOf("") }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    val todaysCount = savedCases.count { it.nextHearingDate == todayIso }
    val jurisdictionLabel = listOf(currentState, currentDistrict).filter { it.isNotBlank() }.joinToString(", ")
        .ifBlank { "Syncing live…" }

    val quickCommands = listOf(
        QuickCommand("Order by CNR", "Get the latest court order copy and explain it for CNR "),
        QuickCommand("Search by Party", "Find case details and latest order for party name "),
        QuickCommand("Save to Drive", "Make a DOCX with case details and latest order and save it to Google Drive in the case title folder"),
        QuickCommand("Cases on Date", "Tell me total number of cases on $todayIso"),
        QuickCommand("Mark Holiday", "Mark holiday on calendar for ${LocalDate.now().plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)} with reason "),
        QuickCommand("Search by FIR", "Find case details and order for FIR number "),
        QuickCommand("Today's Hearings", "Show my cases scheduled for today ($todayIso) and open the calendar"),
        QuickCommand("Prepare Civil Cause List", "Prepare today's live civil cause list for ${currentState.ifBlank { "current state" }} ${currentDistrict.ifBlank { "" }}".trim()),
        QuickCommand("Switch to ${if (courtTier == CourtTier.DISTRICT_COURT) "High Court" else "District Court"}", "Switch to ${if (courtTier == CourtTier.DISTRICT_COURT) "High Court" else "District Court"}")
    )

    val prefillChipLabels = setOf("Order by CNR", "Search by Party", "Search by FIR", "Mark Holiday")

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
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

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length, pendingLookup?.messageId, pendingLookup?.step) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Judicial AI Command Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(JudicialNavy, JudicialNavyLight)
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BurnishedGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "eCourts AI Controller",
                            tint = BurnishedGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "AI Command Center",
                            style = MaterialTheme.typography.headlineSmall,
                            color = OnJudicialNavy
                        )
                        Text(
                            text = "${courtTier.label} • $jurisdictionLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnJudicialNavy.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { showDiagnosticsDialog = true },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("ai_diagnostics_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "AI & App Check Diagnostics",
                            tint = if (lastAiErrorRaw != null || AppCheckDiagnostics.lastInitError != null) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                OnJudicialNavy.copy(alpha = 0.9f)
                            }
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = BurnishedGold.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clickable { onNavigateToTab(AppTab.MY_CASES) }
                            .testTag("ai_today_hearings_pill")
                    ) {
                        Text(
                            text = "$todaysCount Today",
                            style = MaterialTheme.typography.labelSmall,
                            color = BurnishedGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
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

        // Chat Stream
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(messages, key = { it.id }) { msg ->
                val isInlineLookupTarget = pendingLookup != null && pendingLookup.messageId == msg.id
                ChatBubbleItem(
                    message = msg,
                    isAiBusy = isBusy,
                    inlineLookup = if (isInlineLookupTarget) pendingLookup else null,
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
                    onNotify = onVoiceError
                )
            }
        }

        // Quick Action Chips Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(quickCommands) { cmd ->
                AssistChip(
                    onClick = {
                        if (!isBusy) {
                            if (cmd.label in prefillChipLabels) {
                                inputText = cmd.prompt
                            } else {
                                onSendPrompt(cmd.prompt)
                            }
                        }
                    },
                    label = {
                        Text(
                            text = cmd.label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.testTag("quick_chip_${cmd.label.lowercase().replace(' ', '_')}")
                )
            }
        }

        // Pending File Attachment Preview Tray (PDF, Images, Excel, Word)
        AnimatedVisibility(visible = pendingAttachments.isNotEmpty() || isLoadingAttachments) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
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
                            color = BurnishedGold
                        )
                        Text(
                            text = "Reading file…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

        // Bottom Composer with Attach + Voice + Send
        val canSend = (inputText.isNotBlank() || pendingAttachments.isNotEmpty()) && !isBusy
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onPickAttachments,
                    enabled = !isBusy && !isLoadingAttachments && pendingAttachments.size < 3,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_attach_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AttachFile,
                        contentDescription = "Attach PDF, Image, or Excel file"
                    )
                }

                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your eCourts AI command…")
                        }
                        try {
                            voiceLauncher.launch(intent)
                        } catch (_: Exception) {
                            onVoiceError("Voice recognition is unavailable on this device.")
                        }
                    },
                    enabled = !isBusy,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_voice_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Voice Command"
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = if (pendingAttachments.isNotEmpty()) {
                                "Ask AI what to do with attached file(s)…"
                            } else {
                                stringResource(R.string.ai_placeholder)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (canSend) {
                                val textToSend = inputText
                                inputText = ""
                                onSendPrompt(textToSend)
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_command_input")
                )

                IconButton(
                    onClick = {
                        if (canSend) {
                            val textToSend = inputText
                            inputText = ""
                            onSendPrompt(textToSend)
                        }
                    },
                    enabled = canSend,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = JudicialNavy,
                        contentColor = BurnishedGold
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_send_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = BurnishedGold,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send AI Command"
                        )
                    }
                }
            }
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
    onNotify: (String) -> Unit
) {
    val alignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Column(
            modifier = Modifier.widthIn(max = 350.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Executed App Function Cards (shown before/above AI text)
            AnimatedVisibility(visible = message.actions.isNotEmpty()) {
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

            // Message Bubble
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (message.isUser) 16.dp else 4.dp,
                    bottomEnd = if (message.isUser) 4.dp else 16.dp
                ),
                color = when {
                    message.isError -> MaterialTheme.colorScheme.errorContainer
                    message.isUser -> JudicialNavy
                    else -> MaterialTheme.colorScheme.surface
                },
                border = if (!message.isUser && !message.isError) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                } else null,
                tonalElevation = if (message.isUser) 0.dp else 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (message.attachments.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            message.attachments.forEach { att ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (message.isUser) {
                                        OnJudicialNavy.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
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
                                            color = BurnishedGold
                                        )
                                        Text(
                                            text = "${att.displayName} (${att.sizeLabel})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (message.isUser) OnJudicialNavy else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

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
                        if (message.isStreaming && message.text.isBlank()) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = BurnishedGold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Executing command…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = when {
                                    message.isError -> MaterialTheme.colorScheme.onErrorContainer
                                    message.isUser -> OnJudicialNavy
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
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
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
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
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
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
                                    imageVector = Icons.Filled.OpenInNew,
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
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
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
