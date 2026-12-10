package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalendarHoliday
import com.example.data.CaseAdvocateExtras
import com.example.data.IndianLawConverter
import com.example.data.LawCodePair
import com.example.data.LawSectionMapping
import com.example.data.LegalDraftTemplate
import com.example.data.LimitationCalculator
import com.example.data.LimitationUnit
import com.example.data.SavedCase
import com.example.drive.LegalDraftBuilder
import com.example.drive.MIME_DOCX
import com.example.ui.components.JudicialGradientButton
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

// ═══════════════════════════════════════════════════════════════════════════════
// FEATURE 2 — IPC ↔ BNS / CrPC ↔ BNSS / IEA ↔ BSA LAW CONVERTER SCREEN
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun LawConverterContent(
    onAskAiSectionComparison: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    var query by remember { mutableStateOf("") }
    var selectedPair by remember { mutableStateOf(LawCodePair.ALL) }

    val results = remember(query, selectedPair) {
        IndianLawConverter.search(query, selectedPair)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("law_converter_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ecColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Instant Indian Criminal Law Converter",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                    )
                    Text(
                        text = "Search any section number (e.g. 420, 302, 482, 65B, 138, bail, FIR) to convert between IPC/CrPC/IEA and BNS/BNSS/BSA offline or ask AI for full Bare Act analysis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search section or offence (e.g. 420, 482, 65B, murder)…") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("law_converter_search_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LawCodePair.entries.forEach { pair ->
                            FilterChip(
                                selected = selectedPair == pair,
                                onClick = { selectedPair = pair },
                                label = { Text(pair.label, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepJudicialNavy,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }

                    if (query.trim().isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                onAskAiSectionComparison(
                                    "Compare and convert Indian law section '${query.trim()}' across IPC/BNS, CrPC/BNSS, and IEA/BSA. Give old section, new section, exact ingredients, punishment, bailable/cognizable status, and key courtroom changes."
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ask AI Deep Bare Act Analysis for \"${query.trim()}\"")
                        }
                    }
                }
            }
        }

        if (results.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Balance, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(34.dp))
                        Text(
                            text = "Not in quick offline table",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap the button above to ask eCourts AI for the exact statutory mapping and commentary.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(results, key = { "${it.pair.name}_${it.oldSection}_${it.newSection}" }) { mapping ->
                LawMappingCard(
                    mapping = mapping,
                    onCopy = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val summary = "${mapping.oldSection} → ${mapping.newSection}: ${mapping.title}\nEffect: ${mapping.punishmentOrEffect}\nKey Change: ${mapping.keyChanges}"
                        cm?.setPrimaryClip(ClipData.newPlainText("Law Mapping", summary))
                        onShowMessage("Copied ${mapping.oldSection} → ${mapping.newSection}")
                    },
                    onAskAi = {
                        onAskAiSectionComparison(
                            "Explain ${mapping.oldSection} vs ${mapping.newSection} (${mapping.title}) in detail for Indian court arguments: ingredients, burden of proof, landmark case law, and practical differences."
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun LawMappingCard(
    mapping: LawSectionMapping,
    onCopy: () -> Unit,
    onAskAi: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ecColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ecColors.iceSurface,
                        border = BorderStroke(1.dp, ecColors.cardBorder)
                    ) {
                        Text(
                            text = mapping.oldSection,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = RoyalBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DeepJudicialNavy,
                        border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = mapping.newSection,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = CyanHighlight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(onClick = onCopy, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                }
            }

            Text(
                text = mapping.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Punishment / Effect: ${mapping.punishmentOrEffect}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Key Change: ${mapping.keyChanges}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onAskAi,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Ask AI Commentary", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// FEATURE 4 — AI LEGAL DRAFTING & PRE-FILLED .DOCX TEMPLATES SCREEN
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun LegalDraftingContent(
    savedCases: List<SavedCase>,
    caseExtrasById: Map<String, CaseAdvocateExtras>,
    prefillCaseId: String?,
    onEnhanceWithAi: (template: LegalDraftTemplate, savedCase: SavedCase?, draftText: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ecColors = LocalECourtsColors.current

    var selectedCaseId by remember(prefillCaseId, savedCases) {
        mutableStateOf(prefillCaseId ?: savedCases.firstOrNull()?.id)
    }
    var selectedTemplate by remember { mutableStateOf(LegalDraftTemplate.VAKALATNAMA) }
    var customFacts by remember { mutableStateOf("") }
    var advocateName by remember { mutableStateOf("") }
    val selectedCase = remember(selectedCaseId, savedCases) {
        savedCases.firstOrNull { it.id == selectedCaseId }
    }
    val selectedExtras = selectedCase?.let { caseExtrasById[it.id] }

    var draftText by remember(selectedCaseId, selectedTemplate) {
        mutableStateOf(
            LegalDraftBuilder.buildTemplateText(
                template = selectedTemplate,
                savedCase = selectedCase,
                extras = selectedExtras,
                customFacts = customFacts,
                advocateNameOverride = advocateName
            )
        )
    }
    var isExporting by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("legal_drafting_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Select Saved Case to Auto-Fill
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "1. Pre-Fill From Saved Case (Optional)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                )
                if (savedCases.isEmpty()) {
                    Text(
                        text = "No saved cases yet — templates will use clean placeholders you can edit directly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCaseId == null,
                            onClick = { selectedCaseId = null },
                            label = { Text("Blank Template") }
                        )
                        savedCases.forEach { c ->
                            FilterChip(
                                selected = selectedCaseId == c.id,
                                onClick = { selectedCaseId = c.id },
                                label = {
                                    Text(
                                        text = "${c.caseNumber} • ${c.title.take(18)}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepJudicialNavy,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(color = ecColors.cardBorderSoft)

                Text(
                    text = "2. Choose Court Draft Template",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LegalDraftTemplate.entries.forEach { tmpl ->
                        FilterChip(
                            selected = selectedTemplate == tmpl,
                            onClick = { selectedTemplate = tmpl },
                            label = { Text(tmpl.title, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBlue,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = advocateName,
                    onValueChange = { advocateName = it },
                    label = { Text("Advocate Name & Enrolment No. (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customFacts,
                    onValueChange = { customFacts = it },
                    label = { Text("Specific Facts / Grounds / Prayer Notes") },
                    placeholder = { Text("e.g. Counsel engaged in High Court; request 2-week adjournment…") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            draftText = LegalDraftBuilder.buildTemplateText(
                                template = selectedTemplate,
                                savedCase = selectedCase,
                                extras = selectedExtras,
                                customFacts = customFacts,
                                advocateNameOverride = advocateName
                            )
                            onShowMessage("Regenerated ${selectedTemplate.title} draft")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Fill Template")
                    }
                    Button(
                        onClick = {
                            val currentDraft = LegalDraftBuilder.buildTemplateText(
                                template = selectedTemplate,
                                savedCase = selectedCase,
                                extras = selectedExtras,
                                customFacts = customFacts,
                                advocateNameOverride = advocateName
                            )
                            onEnhanceWithAi(selectedTemplate, selectedCase, currentDraft)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepJudicialNavy,
                            contentColor = GoldAccent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Refine with AI", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Editable Court Draft Preview & .docx Export
        Card(
            shape = RoundedCornerShape(18.dp),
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "3. Review & Edit Draft",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                    )
                    IconButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText(selectedTemplate.title, draftText))
                            onShowMessage("Draft copied to clipboard")
                        }
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Draft", tint = RoyalBlue)
                    }
                }

                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    minLines = 10,
                    maxLines = 22,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                JudicialGradientButton(
                    text = if (isExporting) "Generating Word (.docx)…" else "Save & Share Editable Word (.docx)",
                    enabled = !isExporting && draftText.isNotBlank(),
                    isLoading = isExporting,
                    leadingIcon = Icons.Filled.Download,
                    onClick = {
                        isExporting = true
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                LegalDraftBuilder.exportDraftDocxToDevice(
                                    context = context,
                                    title = "${selectedTemplate.title} — ${selectedCase?.caseNumber ?: "Draft"}",
                                    subtitle = selectedCase?.title ?: selectedTemplate.subtitle,
                                    draftBody = draftText
                                )
                            }
                            isExporting = false
                            res.onSuccess { saved ->
                                onShowMessage("Saved ${saved.fileName} to ${saved.locationLabel}")
                                runCatching {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = MIME_DOCX
                                        putExtra(Intent.EXTRA_STREAM, saved.shareUri)
                                        putExtra(Intent.EXTRA_SUBJECT, saved.fileName)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Open or Share Word Draft"))
                                }
                            }.onFailure { err ->
                                onShowMessage("Export failed: ${err.localizedMessage ?: "error"}")
                            }
                        }
                    },
                    testTagName = "export_legal_draft_docx_button"
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// FEATURE 6 — LIMITATION PERIOD & FILING DEADLINE CALCULATOR SCREEN
// ═══════════════════════════════════════════════════════════════════════════════

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LimitationCalculatorContent(
    holidays: List<CalendarHoliday>,
    onScheduleDeadlineAlarm: (title: String, dateIso: String, notes: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var selectedPreset by remember { mutableStateOf(LimitationCalculator.presets.first()) }
    var startDate by remember { mutableStateOf(LocalDate.now()) }
    var durationText by remember { mutableStateOf(selectedPreset.durationValue.toString()) }
    var unit by remember { mutableStateOf(selectedPreset.unit) }
    var copyExclusionText by remember { mutableStateOf("0") }
    var skipSundays by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }

    val calculation = remember(startDate, durationText, unit, copyExclusionText, holidays, skipSundays) {
        LimitationCalculator.calculate(
            startDate = startDate,
            durationValue = durationText.toIntOrNull()?.coerceAtLeast(1) ?: selectedPreset.durationValue,
            unit = unit,
            certifiedCopyExclusionDays = copyExclusionText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            holidays = holidays,
            skipSundays = skipSundays
        )
    }

    val displayFmt = remember { DateTimeFormatter.ofPattern("dd MMM yyyy (EEE)") }
    val isoFmt = remember { DateTimeFormatter.ISO_LOCAL_DATE }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            startDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("limitation_calculator_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Result Hero Banner
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            border = BorderStroke(1.3.dp, if (calculation.isExpired) ErrorRed else CyanHighlight),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = if (calculation.isExpired) {
                                listOf(Color(0xFF4A0E18), Color(0xFF7B1A2B))
                            } else {
                                listOf(DeepJudicialNavy, PremiumNavy, Color(0xFF0A3D94))
                            }
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "LAST DATE FOR FILING (SEC. 4 & 12 ADJUSTED)",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (calculation.isExpired) Color(0xFFFFB4BE) else CyanHighlight
                )
                Text(
                    text = calculation.adjustedExpiryDate.format(displayFmt),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = PureWhite
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureWhite.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = when {
                                calculation.isExpired -> "Expired ${-calculation.daysRemainingFromToday} day(s) ago"
                                calculation.daysRemainingFromToday == 0L -> "Due TODAY!"
                                else -> "${calculation.daysRemainingFromToday} day(s) remaining"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (calculation.isExpired) Color(0xFFFFD6DC) else GoldAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (calculation.rolledForwardDays > 0) {
                        Text(
                            text = "+${calculation.rolledForwardDays}d Holiday Rollover",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CyanHighlight
                        )
                    }
                }

                if (calculation.skippedReasons.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureWhite.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Section 4 Limitation Act Auto-Rollover:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent
                            )
                            calculation.skippedReasons.forEach { reason ->
                                Text(
                                    text = "• Skipped $reason",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val alarmDate = calculation.adjustedExpiryDate.minusDays(2).let { twoBefore ->
                            if (twoBefore.isBefore(LocalDate.now())) calculation.adjustedExpiryDate else twoBefore
                        }
                        onScheduleDeadlineAlarm(
                            "Filing Deadline: ${selectedPreset.title}",
                            alarmDate.format(isoFmt),
                            "Last filing date: ${calculation.adjustedExpiryDate.format(displayFmt)} (${selectedPreset.statute}). Start: ${startDate.format(isoFmt)}."
                        )
                        onShowMessage("Scheduled filing deadline alarm on ${alarmDate.format(isoFmt)}!")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanHighlight,
                        contentColor = DeepJudicialNavy
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AlarmAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Set Audible Filing Deadline Alarm", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Preset Picker Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Statutory Presets (Indian Limitation Act / CPC / NI Act)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LimitationCalculator.presets.forEach { preset ->
                        FilterChip(
                            selected = selectedPreset.id == preset.id,
                            onClick = {
                                selectedPreset = preset
                                durationText = preset.durationValue.toString()
                                unit = preset.unit
                            },
                            label = { Text(preset.title, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepJudicialNavy,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }
                Text(
                    text = "${selectedPreset.statute} — ${selectedPreset.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = ecColors.cardBorderSoft)

                // Start Date Selector
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ecColors.iceSurface,
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Order / Decree / Cause of Action Date",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = startDate.format(displayFmt),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                            )
                        }
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "Pick Date", tint = RoyalBlue)
                    }
                }

                // Duration + Unit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Period") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.42f)
                    )
                    Row(
                        modifier = Modifier.weight(0.58f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LimitationUnit.entries.forEach { u ->
                            FilterChip(
                                selected = unit == u,
                                onClick = { unit = u },
                                label = { Text(u.label, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Certified Copy Exclusion Days (Sec. 12(2))
                OutlinedTextField(
                    value = copyExclusionText,
                    onValueChange = { copyExclusionText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Certified Copy Exclusion Days (Sec. 12(2))") },
                    placeholder = { Text("0") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Skip Sundays & Marked Court Holidays",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${holidays.size} custom Court Holiday(s) synced from Calendar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = skipSundays, onCheckedChange = { skipSundays = it })
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
