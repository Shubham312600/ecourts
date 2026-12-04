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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.CaseHistoryRecord
import com.example.data.HearingHistoryEntry
import com.example.data.InterimOrderEntry
import com.example.ui.components.CaseQrCodeCanvas
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.LocalECourtsColors

private val ALL_SECTION_KEYS = listOf(
    "case_details",
    "case_status",
    "qr_code",
    "petitioner",
    "respondent",
    "act",
    "fir_details",
    "case_history",
    "interim_orders"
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
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current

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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Quick Expand All / Collapse All + Ask AI bar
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
                        modifier = Modifier.testTag("case_history_toggle_all_button")
                    ) {
                        Icon(
                            imageVector = if (allExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (allExpanded) "Collapse All" else "Expand All Sections")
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
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ask AI", style = MaterialTheme.typography.labelMedium)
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
                    KeyValueLinkRow(
                        label = "Last Order",
                        linkText = "Copy of order",
                        onClick = {
                            activeOrderDialog = record.interimOrders.lastOrNull()
                        },
                        testTagName = "case_status_copy_of_order_link"
                    )
                    KeyValueLinkRow(
                        label = "Last Business Date",
                        linkText = record.lastBusinessDate,
                        onClick = {
                            activeBusinessDialog = record.history.lastOrNull()
                        },
                        showDivider = false,
                        testTagName = "case_status_last_business_date_link"
                    )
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
                    title = "Act",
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

            // 8. Case History Table (Judge | Business Date [clickable green] | Next Hearing Date | Purpose of Hearing)
            item {
                CollapsibleHistorySection(
                    title = "Case History",
                    expanded = expandedSections["case_history"] == true,
                    onToggle = { expandedSections["case_history"] = !(expandedSections["case_history"] ?: false) },
                    testTagName = "section_case_history_table"
                ) {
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

            // 9. Interim Orders Table (Order Number | Order Date | Order Details [clickable green ORDER])
            item {
                CollapsibleHistorySection(
                    title = "Interim Orders",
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
                                modifier = Modifier.weight(0.28f)
                            )
                            Text(
                                text = "Order Date",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.42f)
                            )
                            Text(
                                text = "Order Details",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.30f)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        record.interimOrders.forEachIndexed { idx, order ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeOrderDialog = order }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = order.orderNumber.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(0.28f)
                                )
                                Text(
                                    text = order.orderDate,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(0.42f)
                                )
                                Text(
                                    text = "ORDER",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ecColors.orderLinkGreen,
                                    textDecoration = TextDecoration.Underline,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier
                                        .weight(0.30f)
                                        .testTag("interim_order_link_${order.orderNumber}")
                                )
                            }
                            if (idx < record.interimOrders.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Modal 1: Full Interim Order Sheet Viewer
    activeOrderDialog?.let { order ->
        AlertDialog(
            onDismissRequest = { activeOrderDialog = null },
            title = {
                Column {
                    Text(
                        text = "Interim Order #${order.orderNumber}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${order.orderDate} • ${order.orderTitle}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = order.orderText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .padding(14.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            copyToClipboard(context, "Order #${order.orderNumber}", order.orderText)
                            onShowMessage("Order text copied to clipboard.")
                        }
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy")
                    }
                    TextButton(
                        onClick = {
                            shareText(context, "${record.registrationNumber} - Order #${order.orderNumber}", order.orderText)
                        }
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share")
                    }
                    Button(
                        onClick = { activeOrderDialog = null },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ecColors.cyanAccent,
                            contentColor = ecColors.onCyanAccent
                        )
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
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
