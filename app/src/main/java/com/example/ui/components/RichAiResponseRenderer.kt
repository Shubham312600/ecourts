package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberAlertBorder
import com.example.ui.theme.AmberAlertFill
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldGrant
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccentRich
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PrimaryInk
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep

private sealed interface AiContentBlock {
    data class CourtBanner(val text: String) : AiContentBlock
    data class Heading(val level: Int, val text: String) : AiContentBlock
    data class DataTable(val headers: List<String>, val rows: List<List<String>>) : AiContentBlock
    data class Callout(val label: String?, val text: String, val isWarning: Boolean) : AiContentBlock
    data class BulletItem(val text: String) : AiContentBlock
    data class NumberedItem(val number: String, val text: String) : AiContentBlock
    data class KeyValueRow(val key: String, val value: String) : AiContentBlock
    data class CodeBlock(val code: String) : AiContentBlock
    data object Divider : AiContentBlock
    data class Paragraph(val text: String) : AiContentBlock
}

/**
 * Rich Judicial Markdown, Typography & Native Table Renderer for AI replies and legal drafts.
 * Renders Markdown tables as scrollable navy/gold-styled data tables, legal headings in serif,
 * statutory citations & CNRs in color-coded accents, key-value metadata, numbered lists, and callouts.
 */
@Composable
fun RichAiResponseContent(
    rawText: String,
    isDarkTextOverride: Boolean = false,
    isStreaming: Boolean = false,
    richFormattingEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val ecColors = LocalECourtsColors.current
    val isDark = if (isDarkTextOverride) false else ecColors.isDark
    val baseInk = if (isDark) Color(0xFFF0F6FF) else PrimaryInk

    if (!richFormattingEnabled) {
        SelectionContainer {
            Text(
                text = rawText,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = baseInk,
                modifier = modifier.fillMaxWidth()
            )
        }
        return
    }

    val blocks = remember(rawText) { parseAiResponseBlocks(rawText) }

    val headingInk = if (isDark) CyanHighlight else DeepJudicialNavy
    val accentBlue = if (isDark) Color(0xFF5CC8FF) else RoyalBlue
    val accentGold = if (isDark) GoldAccentRich else Color(0xFF9C7219)
    val mutedInk = if (isDark) Color(0xFFB3C7E6) else Color(0xFF475569)

    SelectionContainer {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            blocks.forEachIndexed { idx, block ->
                when (block) {
                    is AiContentBlock.CourtBanner -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDark) Color(0xFF102857) else Color(0xFFEBF4FF),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = block.text,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = DisplaySerifFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.4.sp
                                    ),
                                    color = if (isDark) GoldAccentRich else DeepJudicialNavy,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    is AiContentBlock.Heading -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (idx == 0) 0.dp else 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .height(if (block.level <= 2) 20.dp else 16.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            if (block.level == 1) listOf(BurnishedGold, RoyalBlue)
                                            else listOf(RoyalBlue, CyanHighlight)
                                        )
                                    )
                            )
                            Text(
                                text = buildStyledInlineText(
                                    text = block.text,
                                    baseColor = headingInk,
                                    accentBlue = accentBlue,
                                    accentGold = accentGold,
                                    isDark = isDark
                                ),
                                style = when (block.level) {
                                    1 -> MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = DisplaySerifFamily,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    2 -> MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                    else -> MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                color = headingInk
                            )
                        }
                    }

                    is AiContentBlock.DataTable -> {
                        JudicialAiDataTable(
                            headers = block.headers,
                            rows = block.rows,
                            isDark = isDark,
                            baseInk = baseInk,
                            accentBlue = accentBlue,
                            accentGold = accentGold
                        )
                    }

                    is AiContentBlock.Callout -> {
                        val containerColor = when {
                            block.isWarning && isDark -> Color(0xFF36290A)
                            block.isWarning -> AmberAlertFill
                            isDark -> Color(0xFF0E2550)
                            else -> Color(0xFFEEF6FF)
                        }
                        val borderColor = if (block.isWarning) {
                            if (isDark) GoldAccentRich.copy(alpha = 0.6f) else AmberAlertBorder
                        } else {
                            accentBlue.copy(alpha = 0.45f)
                        }
                        val stripeColor = if (block.isWarning) BurnishedGold else accentBlue

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = containerColor,
                            border = BorderStroke(0.9.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(stripeColor)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (!block.label.isNullOrBlank()) {
                                        Text(
                                            text = block.label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (block.isWarning) accentGold else accentBlue
                                        )
                                    }
                                    Text(
                                        text = buildStyledInlineText(
                                            text = block.text,
                                            baseColor = baseInk,
                                            accentBlue = accentBlue,
                                            accentGold = accentGold,
                                            isDark = isDark
                                        ),
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                        color = baseInk
                                    )
                                }
                            }
                        }
                    }

                    is AiContentBlock.KeyValueRow -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 7.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(BurnishedGold)
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(
                                        SpanStyle(
                                            fontWeight = FontWeight.Bold,
                                            color = accentBlue
                                        )
                                    ) {
                                        append(block.key)
                                        append(": ")
                                    }
                                    append(
                                        buildStyledInlineText(
                                            text = block.value,
                                            baseColor = baseInk,
                                            accentBlue = accentBlue,
                                            accentGold = accentGold,
                                            isDark = isDark
                                        )
                                    )
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is AiContentBlock.BulletItem -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(RoyalBlue, CyanHighlight))
                                    )
                            )
                            Text(
                                text = buildStyledInlineText(
                                    text = block.text,
                                    baseColor = baseInk,
                                    accentBlue = accentBlue,
                                    accentGold = accentGold,
                                    isDark = isDark
                                ),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is AiContentBlock.NumberedItem -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isDark) RoyalBlue.copy(alpha = 0.30f) else Color(0xFFE3F0FF),
                                border = BorderStroke(0.7.dp, accentBlue.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = block.number,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = accentBlue,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            Text(
                                text = buildStyledInlineText(
                                    text = block.text,
                                    baseColor = baseInk,
                                    accentBlue = accentBlue,
                                    accentGold = accentGold,
                                    isDark = isDark
                                ),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is AiContentBlock.CodeBlock -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDark) Color(0xFF071430) else Color(0xFFF1F6FD),
                            border = BorderStroke(0.8.dp, accentBlue.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = block.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 19.sp
                                ),
                                color = if (isDark) CyanHighlight else DeepJudicialNavy,
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(10.dp)
                            )
                        }
                    }

                    is AiContentBlock.Divider -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .height(1.2.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.Transparent,
                                            RoyalBlue.copy(alpha = 0.45f),
                                            BurnishedGold.copy(alpha = 0.65f),
                                            RoyalBlue.copy(alpha = 0.45f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }

                    is AiContentBlock.Paragraph -> {
                        Text(
                            text = buildStyledInlineText(
                                text = block.text,
                                baseColor = baseInk,
                                accentBlue = accentBlue,
                                accentGold = accentGold,
                                isDark = isDark
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = baseInk
                        )
                    }
                }
            }

            if (isStreaming && rawText.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    PulsingLiveDot(color = CyanHighlight, size = 5.dp)
                    Text(
                        text = "Streaming…",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedInk
                    )
                }
            }
        }
    }
}

/**
 * Native scrollable Judicial Data Table with Navy/Gold gradient header, alternating zebra rows,
 * column borders, and automatic status pill highlighting inside cells.
 */
@Composable
private fun JudicialAiDataTable(
    headers: List<String>,
    rows: List<List<String>>,
    isDark: Boolean,
    baseInk: Color,
    accentBlue: Color,
    accentGold: Color
) {
    val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
    val fitToContainerWidth = colCount <= 2
    val columnWeights = remember(headers, rows, colCount) {
        if (colCount == 1) {
            listOf(1f)
        } else if (colCount == 2) {
            val len0 = maxOf(
                headers.getOrNull(0)?.replace("**", "")?.trim()?.length ?: 6,
                rows.maxOfOrNull { it.getOrNull(0)?.replace("**", "")?.trim()?.length ?: 0 } ?: 6
            ).coerceIn(8, 30)
            val len1 = maxOf(
                headers.getOrNull(1)?.replace("**", "")?.trim()?.length ?: 12,
                rows.maxOfOrNull { it.getOrNull(1)?.replace("**", "")?.trim()?.length ?: 0 } ?: 12
            ).coerceIn(12, 68)
            val ratio0 = (len0.toFloat() / (len0 + len1).toFloat()).coerceIn(0.32f, 0.46f)
            listOf(ratio0, 1f - ratio0)
        } else {
            emptyList()
        }
    }
    // Adaptive column widths for 3+ column scrollable tables
    val colWidths = remember(headers, rows, colCount) {
        List(colCount) { c ->
            val maxChars = maxOf(
                headers.getOrNull(c)?.replace("**", "")?.trim()?.length ?: 0,
                rows.maxOfOrNull { it.getOrNull(c)?.replace("**", "")?.trim()?.length ?: 0 } ?: 0
            )
            when {
                maxChars <= 6 -> 78.dp
                maxChars <= 14 -> 114.dp
                maxChars <= 26 -> 150.dp
                maxChars <= 45 -> 186.dp
                else -> 220.dp
            }
        }
    }
    val scrollState = rememberScrollState()
    val borderColor = if (isDark) Color(0xFF28457B) else Color(0xFFC9DDF5)
    val evenRowBg = if (isDark) Color(0xFF0E2147) else PureWhite
    val oddRowBg = if (isDark) Color(0xFF142B59) else Color(0xFFF3F8FF)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = evenRowBg,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = if (fitToContainerWidth) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState)
                }
            ) {
                // Table Header Row
                Row(
                    modifier = Modifier
                        .then(if (fitToContainerWidth) Modifier.fillMaxWidth() else Modifier)
                        .background(
                            Brush.horizontalGradient(
                                listOf(DeepJudicialNavy, RoyalBlueDeep, Color(0xFF0A4AB2))
                            )
                        )
                        .height(IntrinsicSize.Min)
                ) {
                    for (c in 0 until colCount) {
                        val headerText = headers.getOrNull(c).orEmpty()
                        val cellModifier = if (fitToContainerWidth) {
                            Modifier.weight(columnWeights[c])
                        } else {
                            Modifier.width(colWidths[c])
                        }
                        Box(
                            modifier = cellModifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = headerText.replace("**", "").trim(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.3.sp
                                ),
                                color = if (c == 0) GoldAccentRich else PureWhite,
                                softWrap = true
                            )
                        }
                        if (c < colCount - 1) {
                            Box(
                                modifier = Modifier
                                    .width(0.8.dp)
                                    .fillMaxHeight()
                                    .background(PureWhite.copy(alpha = 0.18f))
                            )
                        }
                    }
                }

                // Table Data Rows
                rows.forEachIndexed { rIdx, row ->
                    HorizontalDivider(color = borderColor, thickness = 0.7.dp)
                    val rowBg = if (rIdx % 2 == 0) evenRowBg else oddRowBg
                    Row(
                        modifier = Modifier
                            .then(if (fitToContainerWidth) Modifier.fillMaxWidth() else Modifier)
                            .background(rowBg)
                            .height(IntrinsicSize.Min)
                    ) {
                        for (c in 0 until colCount) {
                            val cell = row.getOrNull(c).orEmpty().trim()
                            val badgeColor = detectSemanticStatusColor(cell)
                            val cellModifier = if (fitToContainerWidth) {
                                Modifier.weight(columnWeights[c])
                            } else {
                                Modifier.width(colWidths[c])
                            }
                            Box(
                                modifier = cellModifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (badgeColor != null) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = badgeColor.copy(alpha = if (isDark) 0.24f else 0.13f),
                                        border = BorderStroke(0.7.dp, badgeColor.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = cell.replace("**", "").trim(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = buildStyledInlineText(
                                            text = cell,
                                            baseColor = if (c == 0) (if (isDark) CyanHighlight else DeepJudicialNavy) else baseInk,
                                            accentBlue = accentBlue,
                                            accentGold = accentGold,
                                            isDark = isDark
                                        ),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (c == 0) FontWeight.SemiBold else FontWeight.Normal,
                                            lineHeight = 19.sp
                                        ),
                                        softWrap = true
                                    )
                                }
                            }
                            if (c < colCount - 1) {
                                Box(
                                    modifier = Modifier
                                        .width(0.7.dp)
                                        .fillMaxHeight()
                                        .background(borderColor.copy(alpha = 0.7f))
                                )
                            }
                        }
                    }
                }
            }
        }
        if (!fitToContainerWidth) {
            Text(
                text = "↔ Swipe table horizontally to view all $colCount columns",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (isDark) CyanHighlight.copy(alpha = 0.76f) else RoyalBlue.copy(alpha = 0.76f),
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

private fun detectSemanticStatusColor(cellText: String): Color? {
    val clean = cellText.replace("**", "").trim().lowercase()
    return when {
        clean in setOf("pending", "active", "ongoing", "listed", "upcoming", "today") -> ElectricBlue
        clean in setOf("granted", "allowed", "completed", "done", "synced", "ready", "verified") -> EmeraldGrant
        clean in setOf("disposed", "closed", "settled", "decided") -> BurnishedGold
        clean in setOf("dismissed", "rejected", "urgent", "high", "conflict", "overdue", "stayed") -> ErrorRed
        else -> null
    }
}

private fun parseAiResponseBlocks(raw: String): List<AiContentBlock> {
    val lines = raw.replace("\r\n", "\n").split("\n")
    val blocks = mutableListOf<AiContentBlock>()
    var i = 0
    val paragraphBuf = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuf.isNotEmpty()) {
            blocks.add(AiContentBlock.Paragraph(paragraphBuf.joinToString("\n").trim()))
            paragraphBuf.clear()
        }
    }

    val courtBannerRegex = Regex(
        "^(IN THE COURT OF .*|BEFORE THE HON.*|APPLICATION UNDER .*|PETITION UNDER .*|MOST RESPECTFULLY SHOWETH:?|PRAYER:?|VERIFICATION:?|LEGAL NOTICE)$",
        RegexOption.IGNORE_CASE
    )
    val tableSepRegex = Regex("^\\|?\\s*:?-{2,}:?\\s*(\\|\\s*:?-{2,}:?\\s*)+\\|?$")
    val headingRegex = Regex("^(#{1,4})\\s+(.+)$")
    val numberedSectionHeaderRegex = Regex("^(\\d+)\\.\\s+([A-Z][^\\n]{3,65})$")
    val numberedItemRegex = Regex("^(\\d{1,2})[.)]\\s+(.+)$")
    val bulletRegex = Regex("^[-*•▪]\\s+(.+)$")
    val keyValueRegex = Regex("^(?:[-*•]\\s+)?\\*{0,2}([A-Za-z][A-Za-z0-9 &/#'()\\-]{1,34})\\*{0,2}:\\s+(.+)$")

    while (i < lines.size) {
        val rawLine = lines[i]
        val trimmed = rawLine.trim()

        if (trimmed.isBlank()) {
            flushParagraph()
            i++
            continue
        }

        // Fenced code block
        if (trimmed.startsWith("```")) {
            flushParagraph()
            i++
            val codeLines = mutableListOf<String>()
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size) i++
            if (codeLines.isNotEmpty()) {
                blocks.add(AiContentBlock.CodeBlock(codeLines.joinToString("\n")))
            }
            continue
        }

        // Horizontal rule
        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            flushParagraph()
            blocks.add(AiContentBlock.Divider)
            i++
            continue
        }

        // Markdown Table detection: header line with '|' followed by separator line '|---|---|'
        if (trimmed.contains("|") && i + 1 < lines.size && tableSepRegex.matches(lines[i + 1].trim())) {
            flushParagraph()
            val headers = splitMarkdownTableRow(trimmed)
            i += 2
            val tableRows = mutableListOf<List<String>>()
            while (i < lines.size) {
                val rowTrimmed = lines[i].trim()
                if (rowTrimmed.isBlank() || !rowTrimmed.contains("|")) break
                if (tableSepRegex.matches(rowTrimmed)) {
                    i++
                    continue
                }
                tableRows.add(splitMarkdownTableRow(rowTrimmed))
                i++
            }
            if (headers.isNotEmpty()) {
                blocks.add(AiContentBlock.DataTable(headers = headers, rows = tableRows))
            }
            continue
        }

        // Formal Indian Court Document Banner (e.g., IN THE COURT OF..., PRAYER, VERIFICATION)
        val strippedForBanner = trimmed.trim('*', '_', ' ')
        if (courtBannerRegex.matches(strippedForBanner) && strippedForBanner.length <= 120) {
            flushParagraph()
            blocks.add(AiContentBlock.CourtBanner(strippedForBanner))
            i++
            continue
        }

        // Markdown Headings (#, ##, ###)
        val headingMatch = headingRegex.matchEntire(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            blocks.add(
                AiContentBlock.Heading(
                    level = headingMatch.groupValues[1].length.coerceIn(1, 3),
                    text = headingMatch.groupValues[2].trim()
                )
            )
            i++
            continue
        }

        // Blockquote or Note / Warning / Important / Disclaimer callout
        if (trimmed.startsWith(">")) {
            flushParagraph()
            val quoteText = trimmed.removePrefix(">").trim()
            val isWarn = quoteText.startsWith("Note:", true) ||
                quoteText.startsWith("Warning:", true) ||
                quoteText.startsWith("Important:", true)
            blocks.add(AiContentBlock.Callout(label = null, text = quoteText, isWarning = isWarn))
            i++
            continue
        }
        val lowerTrim = trimmed.lowercase()
        if (lowerTrim.startsWith("note:") || lowerTrim.startsWith("important:") ||
            lowerTrim.startsWith("warning:") || lowerTrim.startsWith("disclaimer:") ||
            lowerTrim.startsWith("tip:")
        ) {
            flushParagraph()
            val colonIdx = trimmed.indexOf(':')
            val label = trimmed.substring(0, colonIdx).trim()
            val body = trimmed.substring(colonIdx + 1).trim()
            blocks.add(
                AiContentBlock.Callout(
                    label = label,
                    text = body,
                    isWarning = !lowerTrim.startsWith("tip:")
                )
            )
            i++
            continue
        }

        // Numbered major section heading (e.g., "1. What Happened in This Order") when followed by content or blank
        val secHeadingMatch = numberedSectionHeaderRegex.matchEntire(trimmed.trim('*'))
        if (secHeadingMatch != null && !trimmed.contains(":") && trimmed.length <= 68 &&
            (i + 1 < lines.size && (lines[i + 1].trim().startsWith("(") || lines[i + 1].trim().startsWith("-") || lines[i + 1].trim().startsWith("•") || lines[i + 1].trim().length > 40))
        ) {
            flushParagraph()
            blocks.add(
                AiContentBlock.Heading(
                    level = 2,
                    text = "${secHeadingMatch.groupValues[1]}. ${secHeadingMatch.groupValues[2]}"
                )
            )
            i++
            continue
        }

        // Key-Value bullet or line (e.g. "• CNR Number: HRPL010105672026" or "**Court:** District Court")
        val kvMatch = keyValueRegex.matchEntire(trimmed)
        if (kvMatch != null && !trimmed.startsWith("http", ignoreCase = true)) {
            flushParagraph()
            blocks.add(
                AiContentBlock.KeyValueRow(
                    key = kvMatch.groupValues[1].trim(),
                    value = kvMatch.groupValues[2].trim()
                )
            )
            i++
            continue
        }

        // Bullet list item
        val bulletMatch = bulletRegex.matchEntire(trimmed)
        if (bulletMatch != null) {
            flushParagraph()
            blocks.add(AiContentBlock.BulletItem(bulletMatch.groupValues[1].trim()))
            i++
            continue
        }

        // Numbered list item
        val numMatch = numberedItemRegex.matchEntire(trimmed)
        if (numMatch != null) {
            flushParagraph()
            blocks.add(
                AiContentBlock.NumberedItem(
                    number = numMatch.groupValues[1],
                    text = numMatch.groupValues[2].trim()
                )
            )
            i++
            continue
        }

        paragraphBuf.add(rawLine.trimEnd())
        i++
    }

    flushParagraph()
    return blocks
}

private fun splitMarkdownTableRow(row: String): List<String> {
    var s = row.trim()
    if (s.startsWith("|")) s = s.substring(1)
    if (s.endsWith("|")) s = s.substring(0, s.length - 1)
    return s.split("|").map { it.trim() }
}

/**
 * Parses inline `**bold**`, `*italic*`, `` `code` ``, plus highlights Indian statutory citations
 * (Section/Order/Rule/Article) and 16-character CNR numbers with proper judicial colors.
 */
private fun buildStyledInlineText(
    text: String,
    baseColor: Color,
    accentBlue: Color,
    accentGold: Color,
    isDark: Boolean
): AnnotatedString {
    val inlineTokenRegex = Regex(
        "(\\*\\*(.+?)\\*\\*)|(`([^`]+?)`)|(\\*([^*\\n]+?)\\*)|(\\b(?:Order\\s+[IVXLCDM]+(?:\\s+Rule\\s+\\d+[A-Za-z]?)?|Section\\s+\\d+[A-Za-z]?(?:\\(\\d+\\))?|Article\\s+\\d+[A-Za-z]?|[A-Z]{4}[0-9]{12})\\b)"
    )
    val codeBg = if (isDark) Color(0xFF173466) else Color(0xFFE6F1FF)
    val boldColor = if (isDark) PureWhite else DeepJudicialNavy

    return buildAnnotatedString {
        var lastIndex = 0
        for (match in inlineTokenRegex.findAll(text)) {
            if (match.range.first > lastIndex) {
                withStyle(SpanStyle(color = baseColor)) {
                    append(text.substring(lastIndex, match.range.first))
                }
            }
            val boldGroup = match.groups[2]?.value
            val codeGroup = match.groups[4]?.value
            val italicGroup = match.groups[6]?.value
            val citationGroup = match.groups[7]?.value
            when {
                boldGroup != null -> {
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.Bold,
                            color = boldColor
                        )
                    ) {
                        append(boldGroup)
                    }
                }
                codeGroup != null -> {
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = accentBlue,
                            background = codeBg
                        )
                    ) {
                        append(" $codeGroup ")
                    }
                }
                italicGroup != null -> {
                    withStyle(
                        SpanStyle(
                            fontStyle = FontStyle.Italic,
                            color = accentGold
                        )
                    ) {
                        append(italicGroup)
                    }
                }
                citationGroup != null -> {
                    val isCnr = citationGroup.length == 16 && citationGroup.take(4).all { it.isLetter() }
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = if (isCnr) FontFamily.Monospace else FontFamily.Default,
                            color = if (isCnr) accentBlue else accentGold,
                            background = if (isCnr) codeBg else Color.Transparent
                        )
                    ) {
                        append(citationGroup)
                    }
                }
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < text.length) {
            withStyle(SpanStyle(color = baseColor)) {
                append(text.substring(lastIndex))
            }
        }
    }
}
