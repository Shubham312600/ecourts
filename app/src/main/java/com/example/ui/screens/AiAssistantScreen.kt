package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiChatMessage
import com.example.data.AppTab
import com.example.data.CourtTier
import com.example.data.ExecutedAction
import com.example.data.SavedCase
import com.example.firebase.AppCheckDiagnostics
import com.example.network.ECourtsSessionDiagnostics
import com.example.ui.theme.BurnishedGold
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
        QuickCommand("Today's Hearings", "Show my cases scheduled for today ($todayIso) and open the calendar"),
        QuickCommand("Prepare Civil Cause List", "Prepare today's live civil cause list for ${currentState.ifBlank { "current state" }} ${currentDistrict.ifBlank { "" }}".trim()),
        QuickCommand("Live Case Search", "Open live Case Status search by Case Number"),
        QuickCommand("Switch to ${if (courtTier == CourtTier.DISTRICT_COURT) "High Court" else "District Court"}", "Switch to ${if (courtTier == CourtTier.DISTRICT_COURT) "High Court" else "District Court"}"),
        QuickCommand("Add New Case", "Add a new case to My Cases for ${LocalDate.now().plusDays(5).format(DateTimeFormatter.ISO_LOCAL_DATE)}"),
        QuickCommand("Court Locator", "Open Court Complex Locator"),
        QuickCommand("Export My Cases", "Open the Export tool so I can back up my cases")
    )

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

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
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
                ChatBubbleItem(
                    message = msg,
                    onActionClick = { action ->
                        action.targetTab?.let(onNavigateToTab)
                    },
                    onOpenAiSettings = onOpenAiSettings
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
                    onClick = { if (!isBusy) onSendPrompt(cmd.prompt) },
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

        // Bottom Composer with Voice + Send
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
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                            text = stringResource(R.string.ai_placeholder),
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
                            if (inputText.isNotBlank() && !isBusy) {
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
                        if (inputText.isNotBlank() && !isBusy) {
                            val textToSend = inputText
                            inputText = ""
                            onSendPrompt(textToSend)
                        }
                    },
                    enabled = inputText.isNotBlank() && !isBusy,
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
    onActionClick: (ExecutedAction) -> Unit,
    onOpenAiSettings: () -> Unit
) {
    val alignment = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Column(
            modifier = Modifier.widthIn(max = 330.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Executed App Function Cards (shown before/above AI text)
            AnimatedVisibility(visible = message.actions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    message.actions.forEach { action ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            ),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = action.targetTab != null) { onActionClick(action) }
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
                                if (action.targetTab != null) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Open ${action.targetTab.label}",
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
