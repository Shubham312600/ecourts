package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ScriptResultPopup
import com.example.data.ScriptUiButtonConfig
import com.example.scripts.ScreenSnapshot
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue

fun scriptIconForTag(tag: String): ImageVector = when (tag.trim().lowercase()) {
    "copy" -> Icons.Filled.ContentCopy
    "search" -> Icons.Filled.Search
    "alarm" -> Icons.Filled.Alarm
    "star" -> Icons.Filled.Star
    "code" -> Icons.Filled.Code
    "radar" -> Icons.Filled.Radar
    "eye", "inspect" -> Icons.Filled.Visibility
    "brief", "draft" -> Icons.Filled.Description
    else -> Icons.Filled.Bolt
}

fun parseSafeAccentColor(hex: String, fallback: Color = RoyalBlue): Color {
    return runCatching {
        Color(AndroidColor.parseColor(hex.trim()))
    }.getOrElse { fallback }
}

/**
 * Dynamically renders custom UI buttons injected by enabled App Extension Scripts
 * onto the active screen (Top Ribbon or Floating Bottom Bar).
 */
@Composable
fun DynamicScriptButtonRibbon(
    buttons: List<ScriptUiButtonConfig>,
    isFloatingBar: Boolean,
    onClickButton: (ScriptUiButtonConfig) -> Unit,
    onRemoveDynamicButton: (String) -> Unit,
    onOpenScriptsStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (buttons.isEmpty()) return
    val ecColors = LocalECourtsColors.current

    Surface(
        shape = RoundedCornerShape(if (isFloatingBar) 18.dp else 14.dp),
        color = if (isFloatingBar) {
            DeepJudicialNavy.copy(alpha = 0.94f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isFloatingBar) CyanHighlight.copy(alpha = 0.55f) else ecColors.cardBorder
        ),
        shadowElevation = if (isFloatingBar) 8.dp else 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag(if (isFloatingBar) "script_floating_button_bar" else "script_top_button_ribbon")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isFloatingBar) PureWhite.copy(alpha = 0.12f) else RoyalBlue.copy(alpha = 0.12f),
                modifier = Modifier
                    .size(28.dp)
                    .clickable(onClick = onOpenScriptsStudio)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Extension,
                        contentDescription = "Manage Script Buttons",
                        tint = if (isFloatingBar) CyanHighlight else RoyalBlue,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            buttons.forEach { btn ->
                val accent = parseSafeAccentColor(btn.accentHex, RoyalBlue)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = if (isFloatingBar) 0.92f else 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = if (isFloatingBar) 1f else 0.45f)),
                    modifier = Modifier
                        .clickable { onClickButton(btn) }
                        .testTag("script_ui_btn_${btn.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = scriptIconForTag(btn.iconTag),
                            contentDescription = null,
                            tint = if (isFloatingBar) PureWhite else accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = btn.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isFloatingBar) PureWhite else accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (btn.isRuntimeDynamic) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove button",
                                tint = if (isFloatingBar) PureWhite.copy(alpha = 0.8f) else accent.copy(alpha = 0.75f),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onRemoveDynamicButton(btn.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean dialog showing structured output returned by custom JS (`ui.showResult`) or Screen Selector steps.
 */
@Composable
fun ScriptResultPopupDialog(
    popup: ScriptResultPopup,
    onDismiss: () -> Unit,
    onAskAiWithResult: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = popup.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Output from ${popup.scriptName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalBlue
                )
            }
        },
        text = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ecColors.iceSurface.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, ecColors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
            ) {
                SelectionContainer {
                    Text(
                        text = popup.content.ifBlank { "(empty)" },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 18.sp
                        ),
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText(popup.title, popup.content))
                        onNotify("Copied script output to clipboard.")
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        onDismiss()
                        onAskAiWithResult("Analyze this extracted screen data from '${popup.title}':\n\n${popup.content}")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepJudicialNavy, contentColor = PureWhite),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ask AI", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

/**
 * Interactive Screen Inspector card letting users view all structured data currently exposed
 * by the active screen and copy selectors or values with 1 tap.
 */
@Composable
fun LiveScreenInspectorPanel(
    snapshot: ScreenSnapshot,
    onCopyText: (label: String, value: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ecColors = LocalECourtsColors.current
    var filterQuery by remember { mutableStateOf("") }
    val filteredElements = remember(snapshot.elements, filterQuery) {
        val q = filterQuery.trim()
        if (q.isBlank()) snapshot.elements
        else snapshot.elements.filter { el ->
            el.label.contains(q, ignoreCase = true) ||
                el.value.contains(q, ignoreCase = true) ||
                el.selector.contains(q, ignoreCase = true) ||
                el.section.contains(q, ignoreCase = true)
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ecColors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RoyalBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Live Screen View Inspector",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Screen: ${snapshot.screenLabel} • ${snapshot.elements.size} selectable elements",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalBlue
                        )
                    }
                }
            }

            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text("Filter screen fields, CNRs, selectors…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (filteredElements.isEmpty()) {
                Text(
                    text = "No matching visible fields on ${snapshot.screenLabel}. Open a case, search result, or cause list to inspect live screen elements.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filteredElements.take(25).forEach { el ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ecColors.iceSurface.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, ecColors.cardBorderSoft),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${el.section} • ${el.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = RoyalBlue.copy(alpha = 0.14f),
                                        modifier = Modifier.clickable {
                                            onCopyText("Selector", "screen.select(\"${el.selector}\")")
                                        }
                                    ) {
                                        Text(
                                            text = el.selector,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = RoyalBlue,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = el.value,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onCopyText(el.label, el.value) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = "Copy value",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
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
