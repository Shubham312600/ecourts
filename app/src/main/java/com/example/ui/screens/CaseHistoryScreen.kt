package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CaseHistoryRecord
import com.example.data.HearingHistoryEntry
import com.example.data.InterimOrderEntry
import com.example.data.LivePortalRequest
import com.example.data.LivePortalSection
import com.example.pdf.CourtOrderPdfExporter
import com.example.pdf.SavedPdfResult
import com.example.ui.components.CaseQrCodeCanvas
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalECourtsColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val ALL_SECTION_KEYS = listOf(
    "case_details",
    "case_status",
    "qr_code",
    "petitioner",
    "respondent",
    "act",
    "fir_details",
    "case_history",
    "case_transfers",
    "interim_orders",
    "processes"
)

@Composable
fun CaseHistoryScreen(
    record: CaseHistoryRecord,
    isAlreadySaved: Boolean,
    existingNotes: String?,
    onBack: () -> Unit,
    onSaveToMyCases: (notes: String?) -> Unit,
    onOpenLocator: (courtQuery: String) -> Unit,
    onAskAiAboutCase: (CaseHistoryRecord) -> Unit,
    onExplainOrderWithAi: (CaseHistoryRecord, InterimOrderEntry) -> Unit,
    onOpenOrderInAppViewer: (CaseHistoryRecord, InterimOrderEntry) -> Unit,
    onSaveCaseToDrive: (CaseHistoryRecord) -> Unit,
    onOpenLivePortal: (LivePortalRequest) -> Unit,
    onDownloadOrderPdf: suspend (CaseHistoryRecord, InterimOrderEntry) -> Result<SavedPdfResult>,
    onShowMessage: (String) -> Unit,
    readingFontScale: Float = 1.0f,
    onUpdateReadingFontScale: (Float) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ecColors = LocalECourtsColors.current
    val baseDensity = LocalDensity.current
    val effectiveReadingScale = readingFontScale.coerceIn(0.85f, 1.35f)

    BackHandler { onBack() }

    // Matches reference screenshot: Case Details expanded by default, others collapsible/expandable
    val expandedSections = remember(record.cnrNumber) {
        mutableStateMapOf<String, Boolean>().apply {
            ALL_SECTION_KEYS.forEach { key ->
                put(key, key == "case_details")
            }
        }
    }

    val allExpanded = ALL_SECTION_KEYS.all { expandedSections[it] == true }

    var activeOrderDialog by remember { mutableStateOf<InterimOrderEntry?>(null) }
    var activeBusinessDialog by remember { mutableStateOf<HearingHistoryEntry?>(null) }
    var showNoteAiDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showVisualTimeline by remember(record.cnrNumber) { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header Bar matching reference: Back arrow | Case History | Note+AI | Location Pin | + Save
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("case_history_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Case History",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showNoteAiDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("case_history_note_ai_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NoteAdd,
                            contentDescription = "Add Case Note or Ask AI",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showLocationDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("case_history_location_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = "Court Complex Location",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onSaveCaseToDrive(record) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("case_history_drive_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudUpload,
                            contentDescription = "Save Case DOCX and Order to Google Drive",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { onSaveToMyCases(existingNotes) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("case_history_save_button")
                    ) {
                        Icon(
                            imageVector = if (isAlreadySaved) Icons.Filled.CheckCircle else Icons.Outlined.AddCircleOutline,
                            contentDescription = if (isAlreadySaved) "Saved in My Cases" else "Save to My Cases",
                            tint = if (isAlreadySaved) ecColors.orderLinkGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Full-width Cyan Court Establishment Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ecColors.cyanBannerContainer)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = record.courtEstablishment,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ecColors.onCyanBanner,
                textAlign = TextAlign.Center
            )
        }

        CompositionLocalProvider(
            LocalDensity provides Density(
                density = baseDensity.density,
                fontScale = baseDensity.fontScale * effectiveReadingScale
            )
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Quick Expand All / Collapse All + Courtroom Font Size + Ask AI bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            val target = !allExpanded
                            ALL_SECTION_KEYS.forEach { expandedSections[it] = target }
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("case_history_toggle_all_button")
                    ) {
                        Icon(
                            imageVector = if (allExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (allExpanded) "Collapse" else "Expand All")
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Courtroom Reading Font Scale Pill
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "A-",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (effectiveReadingScale > 0.86f) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = effectiveReadingScale > 0.86f) {
                                            onUpdateReadingFontScale((effectiveReadingScale - 0.10f).coerceAtLeast(0.85f))
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                        .testTag("case_history_font_decrease")
                                )
                                Text(
                                    text = "${(effectiveReadingScale * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clickable { onUpdateReadingFontScale(1.0f) }
                                        .padding(horizontal = 3.dp)
                                )
                                Text(
                                    text = "A+",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (effectiveReadingScale < 1.34f) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = effectiveReadingScale < 1.34f) {
                                            onUpdateReadingFontScale((effectiveReadingScale + 0.10f).coerceAtMost(1.35f))
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                        .testTag("case_history_font_increase")
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { onAskAiAboutCase(record) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("case_history_ask_ai_chip")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = BurnishedGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Ask AI", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // 1. Case Details
            item {
                CollapsibleHistorySection(
                    title = "Case Details",
                    expanded = expandedSections["case_details"] == true,
                    onToggle = { expandedSections["case_details"] = !(expandedSections["case_details"] ?: false) },
                    testTagName = "section_case_details"
                ) {
                    KeyValueTableRow("Filing Number", record.filingNumber)
                    KeyValueTableRow("Filing Date", record.filingDate)
                    KeyValueTableRow("Registration Number", record.registrationNumber)
                    KeyValueTableRow("Registration Date", record.registrationDate)
                    KeyValueTableRow("CNR Number", record.cnrNumber, isMonospace = true, showDivider = false)
                }
            }

            // 2. Case Status
            item {
                CollapsibleHistorySection(
                    title = "Case Status",
                    expanded = expandedSections["case_status"] == true,
                    onToggle = { expandedSections["case_status"] = !(expandedSections["case_status"] ?: false) },
                    testTagName = "section_case_status"
                ) {
                    KeyValueTableRow("First Hearing Date", record.firstHearingDate)
                    KeyValueTableRow("Next Hearing Date", record.nextHearingDate)
                    KeyValueTableRow("Case Stage", record.caseStage)
                    KeyValueTableRow("Court Number and Judge", record.courtNumberAndJudge)
                    if (record.interimOrders.isNotEmpty()) {
                        KeyValueLinkRow(
                            label = "Last Order",
                            linkText = "Copy of order",
                            onClick = {
                                record.interimOrders.lastOrNull()?.let { latestOrder ->
                                    onOpenOrderInAppViewer(record, latestOrder)
                                }
                            },
                            testTagName = "case_status_copy_of_order_link"
                        )
                    } else {
                        KeyValueTableRow("Last Order", "Not uploaded yet")
                    }
                    if (record.history.isNotEmpty()) {
                        KeyValueLinkRow(
                            label = "Last Business Date",
                            linkText = record.lastBusinessDate.ifBlank { record.history.last().businessDate },
                            onClick = {
                                activeBusinessDialog = record.history.lastOrNull()
                            },
                            showDivider = false,
                            testTagName = "case_status_last_business_date_link"
                        )
                    } else {
                        KeyValueTableRow("Last Business Date", record.lastBusinessDate.ifBlank { "-" }, showDivider = false)
                    }
                }
            }

            // 3. QR Code
            item {
                CollapsibleHistorySection(
                    title = "QR Code",
                    expanded = expandedSections["qr_code"] == true,
                    onToggle = { expandedSections["qr_code"] = !(expandedSections["qr_code"] ?: false) },
                    testTagName = "section_qr_code"
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CaseQrCodeCanvas(
                            payload = "CNR:${record.cnrNumber}|CASE:${record.registrationNumber}|COURT:${record.courtEstablishment}"
                        )
                        Text(
                            text = record.cnrNumber,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    copyToClipboard(context, "CNR Number", record.cnrNumber)
                                    onShowMessage("Copied CNR ${record.cnrNumber}")
                                }
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy CNR")
                            }
                            OutlinedButton(
                                onClick = {
                                    shareText(
                                        context,
                                        "Case Summary: ${record.registrationNumber}",
                                        "${record.courtEstablishment}\nCase: ${record.registrationNumber} (${record.title})\nCNR: ${record.cnrNumber}\nNext Hearing: ${record.nextHearingDate}\nStage: ${record.caseStage}"
                                    )
                                }
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Case")
                            }
                        }
                    }
                }
            }

            // 4. Petitioner and Advocate
            item {
                CollapsibleHistorySection(
                    title = "Petitioner and Advocate",
                    expanded = expandedSections["petitioner"] == true,
                    onToggle = { expandedSections["petitioner"] = !(expandedSections["petitioner"] ?: false) },
                    testTagName = "section_petitioner"
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        record.petitioners.forEachIndexed { idx, (party, adv) ->
                            Text(
                                text = "${idx + 1}) $party",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (adv.isNotBlank()) {
                                Text(
                                    text = "    Advocate - ${adv.removePrefix("Adv. ").removePrefix("Advocate - ")}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 5. Respondent and Advocate
            item {
                CollapsibleHistorySection(
                    title = "Respondent and Advocate",
                    expanded = expandedSections["respondent"] == true,
                    onToggle = { expandedSections["respondent"] = !(expandedSections["respondent"] ?: false) },
                    testTagName = "section_respondent"
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        record.respondents.forEachIndexed { idx, (party, adv) ->
                            Text(
                                text = "${idx + 1}) $party",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (adv.isNotBlank()) {
                                Text(
                                    text = "    Advocate - ${adv.removePrefix("Adv. ").removePrefix("Advocate - ")}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 6. Act
            item {
                CollapsibleHistorySection(
                    title = if (record.acts.isNotEmpty()) "Act (${record.acts.size})" else "Act",
                    expanded = expandedSections["act"] == true,
                    onToggle = { expandedSections["act"] = !(expandedSections["act"] ?: false) },
                    testTagName = "section_act"
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Under Act(s)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.55f)
                            )
                            Text(
                                text = "Under Section(s)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.45f)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        if (record.acts.isEmpty()) {
                            Text(
                                text = "No Acts listed on eCourts for this case.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            )
                        } else {
                            record.acts.forEachIndexed { idx, act ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = act.actName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .weight(0.55f)
                                            .padding(end = 8.dp)
                                    )
                                    Text(
                                        text = act.sections,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(0.45f)
                                    )
                                }
                                if (idx < record.acts.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }

            // 7. FIR Details
            item {
                CollapsibleHistorySection(
                    title = "FIR Details",
                    expanded = expandedSections["fir_details"] == true,
                    onToggle = { expandedSections["fir_details"] = !(expandedSections["fir_details"] ?: false) },
                    testTagName = "section_fir_details"
                ) {
                    val fir = record.firDetails
                    if (fir == null) {
                        Text(
                            text = "Not Applicable (Civil / Non-FIR Matter)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        )
                    } else {
                        KeyValueTableRow("Police Station", fir.policeStation)
                        KeyValueTableRow("FIR Number", fir.firNumber)
                        KeyValueTableRow("Year", fir.year, showDivider = false)
                    }
                }
            }

            // 8. Case History (Visual Judicial Timeline + Classic Table Toggle)
            item {
                CollapsibleHistorySection(
                    title = if (record.history.isNotEmpty()) "Case History (${record.history.size})" else "Case History",
                    expanded = expandedSections["case_history"] == true,
                    onToggle = { expandedSections["case_history"] = !(expandedSections["case_history"] ?: false) },
                    testTagName = "section_case_history_table"
                ) {
                    if (record.history.isEmpty()) {
                        Text(
                            text = "No hearing history rows returned yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        )
                    } else {
                        // Segmented Timeline | Table Toggle Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showVisualTimeline) "Judicial Timeline" else "Official Table View",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(modifier = Modifier.padding(3.dp)) {
                                    Surface(
                                        onClick = { showVisualTimeline = true },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (showVisualTimeline) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        modifier = Modifier.testTag("history_mode_timeline")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Timeline,
                                                contentDescription = null,
                                                tint = if (showVisualTimeline) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Timeline",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (showVisualTimeline) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { showVisualTimeline = false },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (!showVisualTimeline) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        modifier = Modifier.testTag("history_mode_table")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.TableRows,
                                                contentDescription = null,
                                                tint = if (!showVisualTimeline) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Table",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (!showVisualTimeline) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        if (showVisualTimeline) {
                            // Visual Judicial Timeline (newest first for quick courtroom scanning)
                            val chronological = remember(record.history) { record.history.reversed() }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                chronological.forEachIndexed { idx, h ->
                                    val isLatest = idx == 0
                                    val matchedOrder = remember(h.businessDate, record.interimOrders) {
                                        val normBiz = h.businessDate.trim().replace("/", "-")
                                        record.interimOrders.firstOrNull {
                                            it.orderDate.trim().replace("/", "-").equals(normBiz, ignoreCase = true)
                                        }
                                    }
                                    val nodeColor = when {
                                        isLatest -> BurnishedGold
                                        matchedOrder != null -> ecColors.orderLinkGreen
                                        else -> ElectricBlue
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        // Vertical timeline rail + node dot
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.width(24.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 6.dp)
                                                    .size(if (isLatest) 14.dp else 11.dp)
                                                    .clip(CircleShape)
                                                    .background(nodeColor)
                                            )
                                            if (idx < chronological.lastIndex) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(2.dp)
                                                        .height(82.dp)
                                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        // Hearing Timeline Card
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isLatest) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (isLatest) BurnishedGold.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(bottom = if (idx < chronological.lastIndex) 10.dp else 2.dp)
                                                .clickable { activeBusinessDialog = h }
                                                .testTag("timeline_hearing_card_$idx")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(11.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = h.businessDate.ifBlank { "Date N/A" },
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ecColors.orderLinkGreen,
                                                        textDecoration = TextDecoration.Underline
                                                    )
                                                    if (h.nextHearingDate.isNotBlank()) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = MaterialTheme.colorScheme.surface
                                                        ) {
                                                            Text(
                                                                text = "Next → ${h.nextHearingDate}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = h.purpose.ifBlank { "Hearing / Routine Business" },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (h.judge.isNotBlank()) {
                                                    Text(
                                                        text = h.judge,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (matchedOrder != null) {
                                                    Surface(
                                                        onClick = { onOpenOrderInAppViewer(record, matchedOrder) },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = ecColors.orderLinkGreen.copy(alpha = 0.14f),
                                                        border = BorderStroke(1.dp, ecColors.orderLinkGreen.copy(alpha = 0.4f))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Description,
                                                                contentDescription = null,
                                                                tint = ecColors.orderLinkGreen,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = "Order #${matchedOrder.orderNumber} Uploaded • Tap to Read PDF",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = ecColors.orderLinkGreen
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Judge",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(155.dp)
                                    )
                                    Text(
                                        text = "Business\nDate",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(105.dp)
                                    )
                                    Text(
                                        text = "Next Hearing\nDate",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(110.dp)
                                    )
                                    Text(
                                        text = "Purpose of Hearing",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(140.dp)
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                record.history.forEachIndexed { idx, h ->
                                    Row(
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = h.judge,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier
                                                .width(155.dp)
                                                .padding(end = 8.dp)
                                        )
                                        Text(
                                            text = h.businessDate,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ecColors.orderLinkGreen,
                                            textDecoration = TextDecoration.Underline,
                                            modifier = Modifier
                                                .width(105.dp)
                                                .clickable { activeBusinessDialog = h }
                                                .testTag("history_business_date_$idx")
                                        )
                                        Text(
                                            text = h.nextHearingDate,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.width(110.dp)
                                        )
                                        Text(
                                            text = h.purpose,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.width(140.dp)
                                        )
                                    }
                                    if (idx < record.history.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 9. Case Transfer Details Table (Transfer Date | From Court Number and Judge | To Court Number and Judge)
            item {
                CollapsibleHistorySection(
                    title = if (record.transfers.isNotEmpty()) "Case Transfer Details (${record.transfers.size})" else "Case Transfer Details",
                    expanded = expandedSections["case_transfers"] == true,
                    onToggle = { expandedSections["case_transfers"] = !(expandedSections["case_transfers"] ?: false) },
                    testTagName = "section_case_transfers"
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Transfer\nDate",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.24f)
                            )
                            Text(
                                text = "From Court Number\nand Judge",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(0.38f)
                                    .padding(horizontal = 6.dp)
                            )
                            Text(
                                text = "To Court Number\nand Judge",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.38f)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        if (record.transfers.isEmpty()) {
                            Text(
                                text = "No court transfers recorded for this case.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            )
                        } else {
                            record.transfers.forEachIndexed { idx, transfer ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = transfer.transferDate,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(0.24f)
                                    )
                                    Text(
                                        text = transfer.fromCourtAndJudge,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .weight(0.38f)
                                            .padding(horizontal = 6.dp)
                                    )
                                    Text(
                                        text = transfer.toCourtAndJudge,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(0.38f)
                                    )
                                }
                                if (idx < record.transfers.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }

            // 10. Interim Orders Table (Order Number | Order Date | Order Details [clickable green ORDER + AI])
            item {
                CollapsibleHistorySection(
                    title = if (record.interimOrders.isNotEmpty()) "Interim Orders (${record.interimOrders.size})" else "Interim Orders",
                    expanded = expandedSections["interim_orders"] == true,
                    onToggle = { expandedSections["interim_orders"] = !(expandedSections["interim_orders"] ?: false) },
                    testTagName = "section_interim_orders"
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Order\nNumber",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.22f)
                            )
                            Text(
                                text = "Order Date",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.34f)
                            )
                            Text(
                                text = "Order Details",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.44f)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        if (record.interimOrders.isEmpty()) {
                            Text(
                                text = "No interim orders uploaded on eCourts for this case yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            )
                        } else {
                            record.interimOrders.forEachIndexed { idx, order ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenOrderInAppViewer(record, order) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = order.orderNumber.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(0.22f)
                                    )
                                    Text(
                                        text = order.orderDate,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(0.34f)
                                    )
                                    Row(
                                        modifier = Modifier.weight(0.44f),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (!order.livePdfUrl.isNullOrBlank() || order.livePdfParams.isNotEmpty() || !order.livePdfOnClick.isNullOrBlank()) "PDF ORDER" else "ORDER",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = ecColors.orderLinkGreen,
                                            textDecoration = TextDecoration.Underline,
                                            modifier = Modifier.testTag("interim_order_link_${order.orderNumber}")
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        IconButton(
                                            onClick = { onExplainOrderWithAi(record, order) },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .testTag("interim_order_ai_${order.orderNumber}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = "Explain Order #${order.orderNumber} with AI",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                                if (idx < record.interimOrders.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onOpenLivePortal(
                                        LivePortalRequest(
                                            section = LivePortalSection.COURT_ORDERS,
                                            queryHint = record.cnrNumber
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("interim_orders_live_portal_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Download Live Order from Govt Portal",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            // 11. Processes Table (Process ID | Process Date | Process Title)
            item {
                CollapsibleHistorySection(
                    title = if (record.processes.isNotEmpty()) "Processes (${record.processes.size})" else "Processes",
                    expanded = expandedSections["processes"] == true,
                    onToggle = { expandedSections["processes"] = !(expandedSections["processes"] ?: false) },
                    testTagName = "section_processes"
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Process ID",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.32f)
                            )
                            Text(
                                text = "Process Date",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(0.26f)
                                    .padding(horizontal = 4.dp)
                            )
                            Text(
                                text = "Process Title",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.42f)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        if (record.processes.isEmpty()) {
                            Text(
                                text = "No summons, notices, or warrants listed on eCourts for this case.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            )
                        } else {
                            record.processes.forEachIndexed { idx, proc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = proc.processId,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(0.32f)
                                    )
                                    Text(
                                        text = proc.processDate,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .weight(0.26f)
                                            .padding(horizontal = 4.dp)
                                    )
                                    Text(
                                        text = proc.processTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(0.42f)
                                    )
                                }
                                if (idx < record.processes.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
        }
    }

    // Modal 1: Official White A4 Legal Court Order Sheet Viewer + Real Govt/A4 PDF Download
    activeOrderDialog?.let { order ->
        var savedPdf by remember(order.orderNumber, order.orderDate) { mutableStateOf<SavedPdfResult?>(null) }
        var isExportingPdf by remember(order.orderNumber, order.orderDate) { mutableStateOf(false) }

        val formattedCaseNo = record.registrationNumber.replace("/", "-")
        val presentCounsel = order.presentCounsel.ifBlank {
            val adv = record.petitioners.firstOrNull()?.second?.takeIf { it.isNotBlank() } ?: "Counsel"
            "$adv, Advocate for petitioner."
        }
        val resolvedJudgeName = order.judgeName.ifBlank {
            record.courtNumberAndJudge.substringAfter("-").substringBefore("-").trim().ifBlank { "Presiding Officer" }
        }
        val resolvedDesignation = order.judgeDesignation.ifBlank {
            record.courtNumberAndJudge.substringAfter(" - ", "Judicial Officer").trim()
        }
        val resolvedDistrict = order.district.ifBlank { record.district }
        val displayOrderDate = order.orderDate.replace("-", ".")
        val resolvedSteno = order.stenoCredit.ifBlank { "Steno Gr. II" }
        val resolvedSigName = order.digitalSignatureName.ifBlank { resolvedDistrict.uppercase() }
        val resolvedSigDate = order.digitalSignatureDate.ifBlank { "$displayOrderDate 12:00:00 +0530" }

        fun exportAndOptionally(action: ((SavedPdfResult) -> Unit)? = null) {
            val existing = savedPdf
            if (existing != null && action != null) {
                action(existing)
                return
            }
            scope.launch {
                isExportingPdf = true
                val res = onDownloadOrderPdf(record, order)
                isExportingPdf = false
                res.onSuccess { pdf ->
                    savedPdf = pdf
                    onShowMessage("PDF saved to ${pdf.displayLocation}")
                    action?.invoke(pdf)
                }.onFailure { err ->
                    onShowMessage("Could not download PDF: ${err.localizedMessage ?: "unknown error"}")
                }
            }
        }

        Dialog(
            onDismissRequest = { activeOrderDialog = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Viewer Top Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Court Order Sheet #${order.orderNumber}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${order.orderTitle} • $displayOrderDate",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { activeOrderDialog = null },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("order_sheet_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close Order Sheet"
                            )
                        }
                    }

                    // Authentic White Legal A4 Paper Sheet (Crisp White Paper + Black Serif Typography)
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(4.dp),
                            shadowElevation = 4.dp,
                            border = BorderStroke(1.dp, Color(0xFFD0D5DD)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("white_a4_order_sheet")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 22.dp, vertical = 26.dp)
                            ) {
                                // Top Row: CNR No (Left) & CASE No (Right)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "CNR No:${record.cnrNumber}",
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF111111),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "CASE No:$formattedCaseNo",
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF111111),
                                        textAlign = TextAlign.End
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Centered Bold Case Title
                                Text(
                                    text = record.title,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF111111),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                // Present: Counsel Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "Present:",
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 13.sp,
                                        color = Color(0xFF111111),
                                        modifier = Modifier.width(74.dp)
                                    )
                                    Text(
                                        text = presentCounsel,
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        color = Color(0xFF111111),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(22.dp))

                                // Indented Order Body with Bold Highlighted Hearing Date
                                val bodyAnnotated = remember(order.orderText, order.highlightedDate) {
                                    val fullText = "          ${order.orderText.trim()}"
                                    val hl = order.highlightedDate.trim()
                                    val idx = if (hl.isNotEmpty()) fullText.indexOf(hl) else -1
                                    buildAnnotatedString {
                                        if (idx >= 0) {
                                            append(fullText.substring(0, idx))
                                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                                append(fullText.substring(idx, idx + hl.length))
                                            }
                                            append(fullText.substring(idx + hl.length))
                                        } else {
                                            append(fullText)
                                        }
                                    }
                                }
                                Text(
                                    text = bodyAnnotated,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 13.sp,
                                    lineHeight = 22.sp,
                                    color = Color(0xFF111111),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(28.dp))

                                // Right-aligned Judicial Officer Signature Block
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.Start,
                                        modifier = Modifier.width(190.dp)
                                    ) {
                                        Text(
                                            text = "($resolvedJudgeName)",
                                            fontFamily = FontFamily.Serif,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = Color(0xFF111111)
                                        )
                                        Text(
                                            text = resolvedDesignation,
                                            fontFamily = FontFamily.Serif,
                                            fontSize = 11.5.sp,
                                            color = Color(0xFF111111)
                                        )
                                        if (resolvedDistrict.isNotBlank()) {
                                            Text(
                                                text = resolvedDistrict,
                                                fontFamily = FontFamily.Serif,
                                                fontSize = 11.5.sp,
                                                color = Color(0xFF111111)
                                            )
                                        }
                                        if (order.judgeUid.isNotBlank()) {
                                            Text(
                                                text = order.judgeUid,
                                                fontFamily = FontFamily.Serif,
                                                fontSize = 11.5.sp,
                                                color = Color(0xFF111111)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Bold Date of Order
                                Text(
                                    text = "Date of Order: $displayOrderDate",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF111111)
                                )

                                Spacer(modifier = Modifier.height(22.dp))

                                // Stenographer Credit
                                Text(
                                    text = resolvedSteno,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF111111)
                                )

                                Spacer(modifier = Modifier.height(34.dp))

                                // Bottom-left Digital Signature Stamp matching official eCourts PDF
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = resolvedSigName,
                                        fontFamily = FontFamily.SansSerif,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF444444)
                                    )
                                    Column {
                                        Text(
                                            text = "Digitally signed by $resolvedSigName",
                                            fontFamily = FontFamily.SansSerif,
                                            fontSize = 7.sp,
                                            lineHeight = 9.sp,
                                            color = Color(0xFF555555)
                                        )
                                        Text(
                                            text = "Date: $resolvedSigDate",
                                            fontFamily = FontFamily.SansSerif,
                                            fontSize = 7.sp,
                                            lineHeight = 9.sp,
                                            color = Color(0xFF555555)
                                        )
                                    }
                                }
                            }
                        }

                        // Saved confirmation strip
                        savedPdf?.let { pdf ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = ecColors.orderLinkGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Saved to ${pdf.displayLocation}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Action Bar: Download PDF | Open PDF | Share PDF | Official Govt Portal
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { exportAndOptionally(null) },
                                enabled = !isExportingPdf,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ecColors.cyanAccent,
                                    contentColor = ecColors.onCyanAccent
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("order_sheet_download_pdf_button")
                            ) {
                                if (isExportingPdf) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = ecColors.onCyanAccent
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (savedPdf != null) "Save Again" else "Download PDF",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    exportAndOptionally { pdf ->
                                        if (!CourtOrderPdfExporter.openPdf(context, pdf.shareUri)) {
                                            onShowMessage("No PDF viewer app found on this device.")
                                        }
                                    }
                                },
                                enabled = !isExportingPdf,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("order_sheet_open_pdf_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open PDF", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    exportAndOptionally { pdf ->
                                        CourtOrderPdfExporter.sharePdf(
                                            context,
                                            pdf.shareUri,
                                            "${record.registrationNumber} - Order #${order.orderNumber}"
                                        )
                                    }
                                },
                                enabled = !isExportingPdf,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("order_sheet_share_pdf_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Share PDF", style = MaterialTheme.typography.labelSmall)
                            }

                            OutlinedButton(
                                onClick = {
                                    activeOrderDialog = null
                                    onOpenLivePortal(
                                        LivePortalRequest(
                                            section = LivePortalSection.COURT_ORDERS,
                                            queryHint = record.cnrNumber
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("order_sheet_govt_portal_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Official Portal", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                activeOrderDialog = null
                                onExplainOrderWithAi(record, order)
                            },
                            enabled = !isExportingPdf,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("order_sheet_explain_ai_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = BurnishedGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Explain This Order with AI (Simple English)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal 2: Daily Business Date Proceedings Viewer
    activeBusinessDialog?.let { entry ->
        AlertDialog(
            onDismissRequest = { activeBusinessDialog = null },
            title = {
                Column {
                    Text(
                        text = "Daily Business Proceedings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Business Date: ${entry.businessDate}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ecColors.orderLinkGreen
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Court: ${entry.judge}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Next Hearing Date: ${entry.nextHearingDate}  |  Purpose: ${entry.purpose}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = entry.proceedingsSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            copyToClipboard(context, "Proceedings ${entry.businessDate}", entry.proceedingsSummary)
                            onShowMessage("Daily proceedings copied.")
                        }
                    ) { Text("Copy") }
                    Button(
                        onClick = { activeBusinessDialog = null },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ecColors.cyanAccent,
                            contentColor = ecColors.onCyanAccent
                        )
                    ) { Text("Close", fontWeight = FontWeight.Bold) }
                }
            }
        )
    }

    // Modal 3: Add Case Note + Ask eCourts AI
    if (showNoteAiDialog) {
        var noteText by remember(existingNotes) { mutableStateOf(existingNotes.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showNoteAiDialog = false },
            title = {
                Text(
                    text = "Case Notes & AI Assistant",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${record.registrationNumber} • ${record.title}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Personal Hearing Note (Saved to My Cases)") },
                        placeholder = { Text("Write key points, arguments, or document reminders…") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            showNoteAiDialog = false
                            onAskAiAboutCase(record)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ask eCourts AI about this Case")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNoteAiDialog = false
                        onSaveToMyCases(noteText.trim().takeIf { it.isNotEmpty() })
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ecColors.cyanAccent,
                        contentColor = ecColors.onCyanAccent
                    )
                ) {
                    Text("Save Note & Case", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteAiDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Modal 4: Court Complex Location & Maps Handoff
    if (showLocationDialog) {
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = {
                Text(
                    text = "Court Complex Location",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = record.courtComplex,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${record.courtEstablishment}\n${record.district}, ${record.state}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showLocationDialog = false
                            onOpenLocator(record.district.ifBlank { record.courtComplex })
                        }
                    ) {
                        Text("In-App Locator")
                    }
                    Button(
                        onClick = {
                            showLocationDialog = false
                            val geoUri = Uri.parse("geo:0,0?q=${Uri.encode("${record.courtComplex}, ${record.district}, ${record.state}")}")
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                            }.onFailure {
                                onShowMessage("Unable to open Maps app on this device.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ecColors.cyanAccent,
                            contentColor = ecColors.onCyanAccent
                        )
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Maps", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun CollapsibleHistorySection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTagName: String,
    content: @Composable () -> Unit
) {
    val ecColors = LocalECourtsColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
        // Signature rounded pill header matching screenshots
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ecColors.sectionPillBackground)
                .clickable(onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag(testTagName),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = ecColors.sectionPillContent,
                textAlign = TextAlign.Center
            )
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = ecColors.sectionPillContent,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(20.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun KeyValueTableRow(
    label: String,
    value: String,
    isMonospace: Boolean = false,
    showDivider: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(0.42f)
                    .padding(end = 8.dp)
            )
            Text(
                text = value.ifBlank { "-" },
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(0.58f)
            )
        }
        if (showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun KeyValueLinkRow(
    label: String,
    linkText: String,
    onClick: () -> Unit,
    showDivider: Boolean = true,
    testTagName: String
) {
    val ecColors = LocalECourtsColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(0.42f)
                    .padding(end = 8.dp)
            )
            Text(
                text = linkText,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = ecColors.orderLinkGreen,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .weight(0.58f)
                    .clickable(onClick = onClick)
                    .testTag(testTagName)
            )
        }
        if (showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareText(context: Context, subject: String, body: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, subject))
    }
}
