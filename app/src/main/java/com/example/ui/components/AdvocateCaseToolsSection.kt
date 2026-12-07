package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CaseAdvocateExtras
import com.example.data.CaseFeeEntry
import com.example.data.CaseVoiceNote
import com.example.data.FeeEntryType
import com.example.data.SavedCase
import com.example.drive.LegalDraftBuilder
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import java.net.URLEncoder
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun AdvocateCaseToolsSection(
    savedCase: SavedCase,
    extras: CaseAdvocateExtras,
    onSaveExtras: (CaseAdvocateExtras) -> Unit,
    onOpenDraftingForCase: (String) -> Unit,
    onSummarizeVoiceNoteWithAi: (SavedCase, CaseVoiceNote) -> Unit,
    onCreateReminderFromNote: (title: String, dateIso: String, notes: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current

    var clientName by remember(savedCase.id, extras.clientName) { mutableStateOf(extras.clientName) }
    var clientPhone by remember(savedCase.id, extras.clientPhone) { mutableStateOf(extras.clientPhone) }
    var agreedFeeText by remember(savedCase.id, extras.agreedFeeInr) {
        mutableStateOf(if (extras.agreedFeeInr > 0) extras.agreedFeeInr.toLong().toString() else "")
    }
    var showAddFeeDialog by remember { mutableStateOf(false) }
    var manualNoteText by remember { mutableStateOf("") }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                val newNote = CaseVoiceNote(
                    hearingDateIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
                    rawTranscript = spoken
                )
                onSaveExtras(extras.copy(caseId = savedCase.id, voiceNotes = listOf(newNote) + extras.voiceNotes))
                onShowMessage("Voice hearing note saved to case diary.")
            }
        }
    }

    if (showAddFeeDialog) {
        AddFeeEntryDialog(
            onDismiss = { showAddFeeDialog = false },
            onAdd = { entry ->
                onSaveExtras(extras.copy(caseId = savedCase.id, feeEntries = listOf(entry) + extras.feeEntries))
                showAddFeeDialog = false
                onShowMessage("Added ${entry.type.label}: ₹${entry.amountInr.toLong()}")
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Client Contact & 1-Tap WhatsApp Hearing Update
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Client Details & WhatsApp Update",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Client Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = clientPhone,
                        onValueChange = { clientPhone = it },
                        label = { Text("WhatsApp / Phone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = agreedFeeText,
                        onValueChange = { agreedFeeText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Agreed Fee (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.75f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onSaveExtras(
                                extras.copy(
                                    caseId = savedCase.id,
                                    clientName = clientName.trim(),
                                    clientPhone = clientPhone.trim(),
                                    agreedFeeInr = agreedFeeText.toDoubleOrNull() ?: 0.0
                                )
                            )
                            onShowMessage("Client details saved.")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Client", fontWeight = FontWeight.Bold)
                    }
                    if (clientPhone.trim().isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${clientPhone.trim()}")))
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = "Call", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val currentExtras = extras.copy(
                                clientName = clientName.trim(),
                                clientPhone = clientPhone.trim(),
                                agreedFeeInr = agreedFeeText.toDoubleOrNull() ?: extras.agreedFeeInr
                            )
                            val message = LegalDraftBuilder.buildWhatsAppClientUpdate(savedCase, currentExtras)
                            val cleanPhone = currentExtras.clientPhone.filter { it.isDigit() }
                            val waPhone = if (cleanPhone.length == 10) "91$cleanPhone" else cleanPhone
                            val openedWa = if (waPhone.length >= 10) {
                                runCatching {
                                    val encoded = URLEncoder.encode(message, "UTF-8")
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waPhone?text=$encoded")))
                                }.isSuccess
                            } else false
                            if (!openedWa) {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, message)
                                }
                                runCatching { context.startActivity(Intent.createChooser(share, "Share Client Hearing Update")) }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = PureWhite),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("WhatsApp Update", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = { onOpenDraftingForCase(savedCase.id) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Draft .docx", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // 2. Fee & Expense Ledger Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(20.dp))
                        Text(
                            "Fee & Expense Ledger",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { showAddFeeDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepJudicialNavy, contentColor = CyanHighlight),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Entry", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FeeMetricPill("Billed", "₹${extras.totalBilledInr.toLong()}", RoyalBlue, Modifier.weight(1f))
                    FeeMetricPill("Paid", "₹${extras.totalReceivedInr.toLong()}", SuccessGreen, Modifier.weight(1f))
                    FeeMetricPill("Expense", "₹${extras.totalExpensesInr.toLong()}", GoldAccent, Modifier.weight(1f))
                    FeeMetricPill("Due", "₹${extras.balanceDueInr.toLong()}", ErrorRed, Modifier.weight(1f))
                }

                if (extras.feeEntries.isEmpty()) {
                    Text(
                        text = "Track appearance fees, client payments, stamp duty, and court fee receipts here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    extras.feeEntries.forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ecColors.iceSurface.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.description.ifBlank { entry.type.label },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${entry.dateIso} • ${entry.type.label}${entry.paymentMode.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "₹${entry.amountInr.toLong()}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = when (entry.type) {
                                            FeeEntryType.PAYMENT_RECEIVED -> SuccessGreen
                                            FeeEntryType.COURT_EXPENSE -> GoldAccent
                                            FeeEntryType.FEE_BILLED -> RoyalBlue
                                        }
                                    )
                                    IconButton(
                                        onClick = {
                                            onSaveExtras(extras.copy(feeEntries = extras.feeEntries.filterNot { it.id == entry.id }))
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = ErrorRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Post-Hearing Voice Notes & Case Diary
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                        Text(
                            "Post-Hearing Voice Diary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            runCatching {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Dictate post-hearing notes for ${savedCase.caseNumber}…")
                                }
                                voiceLauncher.launch(intent)
                            }.onFailure {
                                onShowMessage("Voice dictation unavailable on this device — type your hearing note below.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Dictate Note", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = manualNoteText,
                        onValueChange = { manualNoteText = it },
                        placeholder = { Text("Quick hearing diary note…") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = manualNoteText.trim()
                            if (clean.isNotBlank()) {
                                val note = CaseVoiceNote(
                                    hearingDateIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
                                    rawTranscript = clean
                                )
                                onSaveExtras(extras.copy(caseId = savedCase.id, voiceNotes = listOf(note) + extras.voiceNotes))
                                manualNoteText = ""
                                onShowMessage("Added hearing note to case diary.")
                            }
                        },
                        enabled = manualNoteText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Add")
                    }
                }

                extras.voiceNotes.forEach { note ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ecColors.iceSurface.copy(alpha = 0.65f),
                        border = BorderStroke(0.8.dp, ecColors.cardBorderSoft),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Hearing Note • ${note.hearingDateIso}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalBlue
                                )
                                IconButton(
                                    onClick = {
                                        onSaveExtras(extras.copy(voiceNotes = extras.voiceNotes.filterNot { it.id == note.id }))
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete note", tint = ErrorRed, modifier = Modifier.size(15.dp))
                                }
                            }
                            Text(
                                text = note.rawTranscript,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!note.aiSummary.isNullOrBlank()) {
                                HorizontalDivider(color = ecColors.cardBorderSoft)
                                Text(
                                    text = note.aiSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = { onSummarizeVoiceNoteWithAi(savedCase, note) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Structure with AI", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                TextButton(
                                    onClick = {
                                        val targetDate = savedCase.nextHearingDate?.takeIf { it.isNotBlank() }
                                            ?: LocalDate.now().plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
                                        onCreateReminderFromNote(
                                            "Follow-up: ${savedCase.caseNumber}",
                                            targetDate,
                                            note.rawTranscript.take(240)
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Filled.AlarmAdd, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Set Alarm", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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
private fun FeeMetricPill(
    label: String,
    amount: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.11f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = amount, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = accent, maxLines = 1)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun AddFeeEntryDialog(
    onDismiss: () -> Unit,
    onAdd: (CaseFeeEntry) -> Unit
) {
    var entryType by remember { mutableStateOf(FeeEntryType.FEE_BILLED) }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var paymentMode by remember { mutableStateOf("UPI") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Fee / Expense Entry", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FeeEntryType.entries.forEach { t ->
                        FilterChip(
                            selected = entryType == t,
                            onClick = { entryType = t },
                            label = {
                                Text(
                                    text = when (t) {
                                        FeeEntryType.FEE_BILLED -> "Fee"
                                        FeeEntryType.PAYMENT_RECEIVED -> "Paid"
                                        FeeEntryType.COURT_EXPENSE -> "Expense"
                                    }
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount (₹) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Particulars") },
                    placeholder = { Text("e.g. Appearance fee, Certified copy stamp…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = paymentMode,
                    onValueChange = { paymentMode = it },
                    label = { Text("Mode (UPI / Cash / Bank)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) {
                        onAdd(
                            CaseFeeEntry(
                                description = description.trim().ifBlank { entryType.label },
                                amountInr = amt,
                                type = entryType,
                                paymentMode = paymentMode.trim()
                            )
                        )
                    }
                },
                enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0
            ) {
                Text("Save Entry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
