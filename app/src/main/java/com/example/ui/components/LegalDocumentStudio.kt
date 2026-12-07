package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.pdf.ExportedLegalDocument
import com.example.pdf.LegalDocumentExporter
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonDocket
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGrant
import com.example.ui.theme.GoldAccentRich
import com.example.ui.theme.JudicialNavy
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.OnJudicialNavy
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Interactive DOCX & PDF Document Preview + 1-Tap Download Card rendered directly inside AI chat bubbles.
 */
@Composable
fun InlineLegalDocumentPreviewCard(
    documentText: String,
    onOpenPreviewAndEdit: (startInEditMode: Boolean) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    val scope = rememberCoroutineScope()

    val docTitle = remember(documentText) { LegalDocumentExporter.suggestDocumentTitle(documentText) }
    val pageEstimate = remember(documentText) { LegalDocumentExporter.estimatePageCount(documentText) }
    val wordCount = remember(documentText) { LegalDocumentExporter.countWords(documentText) }
    val snippetLines = remember(documentText) {
        documentText.replace("\r\n", "\n")
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() && it != "---" }
            .take(5)
    }

    var exportingFormat by remember { mutableStateOf<String?>(null) }
    var lastExported by remember { mutableStateOf<ExportedLegalDocument?>(null) }

    val cardBg = if (ecColors.isDark) Color(0xFF0E224A) else Color(0xFFF6FAFF)
    val paperBg = if (ecColors.isDark) Color(0xFF132A58) else Color(0xFFFFFDF8)
    val paperBorder = if (ecColors.isDark) BurnishedGold.copy(alpha = 0.40f) else Color(0xFFD6E3F4)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, if (ecColors.isDark) CyanHighlight.copy(alpha = 0.35f) else RoyalBlue.copy(alpha = 0.28f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("inline_legal_doc_preview_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Navy-to-Royal-Blue Document Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(listOf(DeepJudicialNavy, Color(0xFF103784)))
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PureWhite.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.65f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = null,
                            tint = GoldAccentRich,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = docTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Court-Ready Draft • ~$pageEstimate page(s) • $wordCount words",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanHighlight.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FormatTagPill(label = "DOCX", bg = ElectricBlue.copy(alpha = 0.28f), fg = PureWhite)
                    FormatTagPill(label = "PDF", bg = CrimsonDocket.copy(alpha = 0.80f), fg = PureWhite)
                }
            }

            // Mini Court Paper Sheet Preview (tap anywhere to open full Preview & Editor)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = paperBg,
                border = BorderStroke(1.dp, paperBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .pressSpringScale(0.98f)
                    .clickable { onOpenPreviewAndEdit(false) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(listOf(DeepJudicialNavy, BurnishedGold, RoyalBlue))
                            )
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    snippetLines.forEachIndexed { idx, line ->
                        val clean = line.removePrefix("#").removePrefix("#").removePrefix("#").replace("**", "").trim()
                        Text(
                            text = clean,
                            style = if (idx == 0) {
                                MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = DisplaySerifFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = DisplaySerifFamily,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            },
                            color = if (ecColors.isDark) PureWhite.copy(alpha = if (idx == 0) 0.95f else 0.78f) else PrimaryInk.copy(alpha = if (idx == 0) 1f else 0.80f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tap to open full DOCX / PDF Preview & Live Editor →",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (ecColors.isDark) CyanHighlight else RoyalBlue
                    )
                }
            }

            // Interactive Action Buttons Row: Preview & Edit | Download DOCX | Download PDF
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onOpenPreviewAndEdit(true) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalBlue,
                        contentColor = PureWhite
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 38.dp)
                        .pressSpringScale(0.95f)
                        .testTag("inline_doc_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Preview & Edit",
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Preview & Edit",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (exportingFormat == null) {
                            exportingFormat = "DOCX"
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    LegalDocumentExporter.exportDocx(context, docTitle, documentText)
                                }
                                exportingFormat = null
                                res.onSuccess { exported ->
                                    lastExported = exported
                                    onNotify("Downloaded ${exported.fileName} to ${exported.displayLocation}")
                                }.onFailure { err ->
                                    onNotify("Could not export DOCX: ${err.localizedMessage ?: "error"}")
                                }
                            }
                        }
                    },
                    enabled = exportingFormat == null,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .heightIn(min = 38.dp)
                        .pressSpringScale(0.95f)
                        .testTag("inline_doc_download_docx_button")
                ) {
                    if (exportingFormat == "DOCX") {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = RoyalBlue)
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Download DOCX",
                            tint = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "DOCX",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (exportingFormat == null) {
                            exportingFormat = "PDF"
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    LegalDocumentExporter.exportPdf(context, docTitle, documentText)
                                }
                                exportingFormat = null
                                res.onSuccess { exported ->
                                    lastExported = exported
                                    onNotify("Downloaded ${exported.fileName} to ${exported.displayLocation}")
                                }.onFailure { err ->
                                    onNotify("Could not export PDF: ${err.localizedMessage ?: "error"}")
                                }
                            }
                        }
                    },
                    enabled = exportingFormat == null,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrimsonDocket.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(0.85f)
                        .heightIn(min = 38.dp)
                        .pressSpringScale(0.95f)
                        .testTag("inline_doc_download_pdf_button")
                ) {
                    if (exportingFormat == "PDF") {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = CrimsonDocket)
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = "Download PDF",
                            tint = if (ecColors.isDark) Color(0xFFFF8A80) else CrimsonDocket,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "PDF",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (ecColors.isDark) Color(0xFFFF8A80) else CrimsonDocket,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Instant Open / Share Strip right after download
            AnimatedVisibility(visible = lastExported != null) {
                lastExported?.let { exported ->
                    Surface(
                        color = EmeraldGrant.copy(alpha = if (ecColors.isDark) 0.22f else 0.11f),
                        border = BorderStroke(0.8.dp, EmeraldGrant.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldGrant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Saved ${exported.fileName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    val opened = LegalDocumentExporter.openDocumentFile(
                                        context,
                                        exported.shareUri,
                                        exported.mimeType,
                                        "Open ${exported.fileName}"
                                    )
                                    if (!opened) onNotify("No app found to open this file directly. Use Share instead.")
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 34.dp)
                            ) {
                                Text("Open", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                            TextButton(
                                onClick = {
                                    LegalDocumentExporter.shareDocumentFile(
                                        context,
                                        exported.shareUri,
                                        exported.mimeType,
                                        exported.fileName
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 34.dp)
                            ) {
                                Text("Share", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatTagPill(label: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            fontWeight = FontWeight.ExtraBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

/**
 * Full-Screen Interactive Legal Document Studio:
 * Live Preview (Court Paper + Tables + Citations) + Built-In Legal Document Editor + Real DOCX & PDF Exporter.
 */
@Composable
fun LegalDocumentStudioDialog(
    initialDocumentText: String,
    startInEditMode: Boolean = false,
    onSaveChangesToChat: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    val scope = rememberCoroutineScope()

    var editedText by rememberSaveable(initialDocumentText) { mutableStateOf(initialDocumentText) }
    var isEditMode by rememberSaveable(startInEditMode) { mutableStateOf(startInEditMode) }
    val suggestedTitle = remember(editedText) { LegalDocumentExporter.suggestDocumentTitle(editedText) }
    var fileBaseName by rememberSaveable(initialDocumentText) {
        mutableStateOf(LegalDocumentExporter.suggestSafeBaseFileName(LegalDocumentExporter.suggestDocumentTitle(initialDocumentText)))
    }

    var exportingFormat by remember { mutableStateOf<String?>(null) }
    var lastExported by remember { mutableStateOf<ExportedLegalDocument?>(null) }
    val hasUnsavedEdits = editedText != initialDocumentText
    val wordCount = remember(editedText) { LegalDocumentExporter.countWords(editedText) }
    val pageCount = remember(editedText) { LegalDocumentExporter.estimatePageCount(editedText) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.97f)
                .fillMaxSize(0.94f)
                .testTag("legal_document_studio_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Judicial Navy Top Studio Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(listOf(DeepJudicialNavy, Color(0xFF0E3378)))
                        )
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = null,
                            tint = GoldAccentRich,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "DOCX & PDF Legal Studio",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite
                                )
                                if (hasUnsavedEdits) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = BurnishedGold.copy(alpha = 0.28f),
                                        border = BorderStroke(0.7.dp, GoldAccentRich)
                                    ) {
                                        Text(
                                            text = "Edited",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = GoldAccentRich,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "$suggestedTitle • ~$pageCount pg • $wordCount words",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite.copy(alpha = 0.84f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close studio",
                                tint = PureWhite
                            )
                        }
                    }

                    // Preview / Edit Segmented Switcher + Save to Chat button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF071B42),
                            border = BorderStroke(1.dp, CyanHighlight.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                StudioModeTab(
                                    label = "Preview",
                                    icon = Icons.Filled.Visibility,
                                    selected = !isEditMode,
                                    onClick = { isEditMode = false },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("studio_preview_tab")
                                )
                                StudioModeTab(
                                    label = "Edit DOCX",
                                    icon = Icons.Filled.Edit,
                                    selected = isEditMode,
                                    onClick = { isEditMode = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("studio_edit_tab")
                                )
                            }
                        }

                        if (hasUnsavedEdits && onSaveChangesToChat != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldGrant,
                                modifier = Modifier
                                    .pressSpringScale(0.95f)
                                    .clickable {
                                        onSaveChangesToChat(editedText)
                                        onNotify("Saved your edited legal document to chat.")
                                    }
                                    .testTag("studio_save_edits_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Save,
                                        contentDescription = "Save edits",
                                        tint = PureWhite,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Save",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite
                                    )
                                }
                            }
                        }
                    }
                }

                // File Name Bar (Editable before DOCX / PDF export)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (ecColors.isDark) Color(0xFF0E2147) else Color(0xFFF1F6FD))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "File:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy
                    )
                    OutlinedTextField(
                        value = fileBaseName,
                        onValueChange = { fileBaseName = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
                        ),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    )
                    Text(
                        text = ".docx / .pdf",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Body Area: Smoothly switches between Court-Paper Preview and Live Legal Editor
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = isEditMode,
                        transitionSpec = {
                            fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(150))
                        },
                        label = "studio_mode_content"
                    ) { editing ->
                        if (!editing) {
                            // Court-Paper Live Preview
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (ecColors.isDark) Color(0xFF0D1D3E) else Color(0xFFFFFDF8),
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (ecColors.isDark) BurnishedGold.copy(alpha = 0.4f) else Color(0xFFD2E1F4)
                                    ),
                                    shadowElevation = 3.dp,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(DeepJudicialNavy, BurnishedGold, RoyalBlue)
                                                    )
                                                )
                                        )
                                        RichAiResponseContent(
                                            rawText = editedText,
                                            isStreaming = false
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                    }
                                }
                            }
                        } else {
                            // Live Legal Document Editor with Court Formatting Toolbar
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Quick Legal Formatting Insert Chips
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    EditorInsertChip("+ Court Header") {
                                        editedText = "IN THE COURT OF [DESIGNATION / COURT NAME] AT [PLACE]\n\n" + editedText
                                    }
                                    EditorInsertChip("+ Heading") {
                                        editedText = editedText.trimEnd() + "\n\n## [SECTION HEADING]\n"
                                    }
                                    EditorInsertChip("+ Table") {
                                        editedText = editedText.trimEnd() +
                                            "\n\n| S.No. | Particulars / Name | Details / Remarks |\n" +
                                            "|---|---|---|\n" +
                                            "| 1 | [Item 1] | [Details] |\n" +
                                            "| 2 | [Item 2] | [Details] |\n"
                                    }
                                    EditorInsertChip("+ Prayer") {
                                        editedText = editedText.trimEnd() +
                                            "\n\nPRAYER\nIt is, therefore, most respectfully prayed that this Hon'ble Court may graciously be pleased to:\n(a) [Primary relief sought]; and\n(b) Pass such other and further orders as this Hon'ble Court may deem fit and proper in the interest of justice.\n"
                                    }
                                    EditorInsertChip("+ Verification") {
                                        editedText = editedText.trimEnd() +
                                            "\n\nVERIFICATION\nVerified at [Place] on this [Day] day of [Month], [Year] that the contents of paragraphs 1 to [N] above are true and correct to the best of my knowledge and belief and nothing material has been concealed therefrom.\n\nAPPLICANT / DEPONENT\n"
                                    }
                                    EditorInsertChip("+ Signature") {
                                        editedText = editedText.trimEnd() +
                                            "\n\nPlace: [Place]\nDate: [Date]\n\nAPPLICANT / PETITIONER\nTHROUGH COUNSEL:\n[Advocate Name], Advocate\nEnrolment No.: [Bar ID]\n"
                                    }
                                    if (hasUnsavedEdits) {
                                        EditorInsertChip("Reset", isWarning = true) {
                                            editedText = initialDocumentText
                                            onNotify("Restored original AI draft.")
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = editedText,
                                    onValueChange = { editedText = it },
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FontFamily.Serif,
                                        lineHeight = 22.sp
                                    ),
                                    placeholder = { Text("Edit your legal application, table, dates, or party details here…") },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = if (ecColors.isDark) Color(0xFF0D1D3E) else Color(0xFFFFFDF8),
                                        unfocusedContainerColor = if (ecColors.isDark) Color(0xFF0D1D3E) else Color(0xFFFFFDF8),
                                        focusedBorderColor = RoyalBlue,
                                        unfocusedBorderColor = ecColors.cardBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .heightIn(min = 240.dp)
                                        .testTag("studio_editor_textfield")
                                )
                            }
                        }
                    }
                }

                // Exported File Confirmation Strip with Open & Share
                AnimatedVisibility(visible = lastExported != null) {
                    lastExported?.let { exported ->
                        Surface(
                            color = EmeraldGrant.copy(alpha = if (ecColors.isDark) 0.22f else 0.12f),
                            border = BorderStroke(0.9.dp, EmeraldGrant.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldGrant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = exported.fileName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = exported.displayLocation,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val ok = LegalDocumentExporter.openDocumentFile(
                                            context,
                                            exported.shareUri,
                                            exported.mimeType,
                                            "Open ${exported.fileName}"
                                        )
                                        if (!ok) onNotify("No viewer app installed for this file type. Tap Share to open or send.")
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.heightIn(min = 36.dp)
                                ) {
                                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Open", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                                Button(
                                    onClick = {
                                        LegalDocumentExporter.shareDocumentFile(
                                            context,
                                            exported.shareUri,
                                            exported.mimeType,
                                            exported.fileName
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = PureWhite),
                                    modifier = Modifier.heightIn(min = 36.dp)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Share", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                // Bottom Export Dock: Download DOCX | Download PDF | Copy
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (exportingFormat == null) {
                                exportingFormat = "DOCX"
                                if (hasUnsavedEdits) onSaveChangesToChat?.invoke(editedText)
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        LegalDocumentExporter.exportDocx(
                                            context = context,
                                            title = suggestedTitle,
                                            markdownContent = editedText,
                                            customBaseFileName = fileBaseName
                                        )
                                    }
                                    exportingFormat = null
                                    res.onSuccess { exported ->
                                        lastExported = exported
                                        onNotify("Saved ${exported.fileName} to ${exported.displayLocation}")
                                    }.onFailure { err ->
                                        onNotify("DOCX export failed: ${err.localizedMessage ?: "error"}")
                                    }
                                }
                            }
                        },
                        enabled = exportingFormat == null && editedText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalBlue,
                            contentColor = PureWhite
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .pressSpringScale(0.96f)
                            .testTag("studio_download_docx_button")
                    ) {
                        if (exportingFormat == "DOCX") {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PureWhite)
                        } else {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Download DOCX", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    Button(
                        onClick = {
                            if (exportingFormat == null) {
                                exportingFormat = "PDF"
                                if (hasUnsavedEdits) onSaveChangesToChat?.invoke(editedText)
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        LegalDocumentExporter.exportPdf(
                                            context = context,
                                            title = suggestedTitle,
                                            markdownContent = editedText,
                                            customBaseFileName = fileBaseName
                                        )
                                    }
                                    exportingFormat = null
                                    res.onSuccess { exported ->
                                        lastExported = exported
                                        onNotify("Saved ${exported.fileName} to ${exported.displayLocation}")
                                    }.onFailure { err ->
                                        onNotify("PDF export failed: ${err.localizedMessage ?: "error"}")
                                    }
                                }
                            }
                        },
                        enabled = exportingFormat == null && editedText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JudicialNavy,
                            contentColor = OnJudicialNavy
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .pressSpringScale(0.96f)
                            .testTag("studio_download_pdf_button")
                    ) {
                        if (exportingFormat == "PDF") {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = GoldAccentRich)
                        } else {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = GoldAccentRich, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Download PDF", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(46.dp)
                            .pressSpringScale(0.93f)
                            .clickable {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText(suggestedTitle, editedText))
                                onNotify("Copied full document text to clipboard.")
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy All",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioModeTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (selected) CyanHighlight else Color.Transparent,
        modifier = modifier
            .pressSpringScale(0.95f)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) DeepJudicialNavy else PureWhite.copy(alpha = 0.85f),
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) DeepJudicialNavy else PureWhite.copy(alpha = 0.88f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EditorInsertChip(
    label: String,
    isWarning: Boolean = false,
    onClick: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = when {
            isWarning -> CrimsonDocket.copy(alpha = if (ecColors.isDark) 0.25f else 0.10f)
            ecColors.isDark -> Color(0xFF142D61)
            else -> Color(0xFFEAF3FF)
        },
        border = BorderStroke(
            0.8.dp,
            if (isWarning) CrimsonDocket.copy(alpha = 0.45f) else RoyalBlue.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .pressSpringScale(0.94f)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isWarning) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    tint = if (ecColors.isDark) Color(0xFFFF8A80) else CrimsonDocket,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = when {
                    isWarning && ecColors.isDark -> Color(0xFFFF8A80)
                    isWarning -> CrimsonDocket
                    ecColors.isDark -> CyanHighlight
                    else -> DeepJudicialNavy
                }
            )
        }
    }
}
