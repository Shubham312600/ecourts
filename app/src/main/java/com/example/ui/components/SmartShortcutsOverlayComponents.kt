package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppWorkspaceMode
import com.example.data.SavedCase
import com.example.shortcuts.AppShortcut
import com.example.shortcuts.CommandPaletteFilter
import com.example.shortcuts.ShortcutCategory
import com.example.shortcuts.ShortcutEngine
import com.example.shortcuts.ShortcutIconKey
import com.example.shortcuts.ShortcutWorkspaceScope
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import kotlin.math.roundToInt

fun shortcutIconFor(iconKey: ShortcutIconKey): ImageVector = when (iconKey) {
    ShortcutIconKey.EVENT_NOTE -> Icons.Filled.EventNote
    ShortcutIconKey.SEARCH -> Icons.Filled.Search
    ShortcutIconKey.MIC -> Icons.Filled.Mic
    ShortcutIconKey.SPARKLES -> Icons.Filled.AutoAwesome
    ShortcutIconKey.BRIEFCASE -> Icons.Filled.BusinessCenter
    ShortcutIconKey.DESCRIPTION -> Icons.Filled.Description
    ShortcutIconKey.BALANCE -> Icons.Filled.Balance
    ShortcutIconKey.GAVEL -> Icons.Filled.Gavel
    ShortcutIconKey.DIRECTIONS_CAR -> Icons.Filled.DirectionsCar
    ShortcutIconKey.RECEIPT -> Icons.Filled.ReceiptLong
    ShortcutIconKey.SWAP -> Icons.Filled.SwapHoriz
    ShortcutIconKey.BOLT -> Icons.Filled.Bolt
    ShortcutIconKey.STAR -> Icons.Filled.Star
    ShortcutIconKey.BOOKMARK -> Icons.Filled.Bookmark
    ShortcutIconKey.COMMAND -> Icons.Filled.Terminal
}

fun shortcutAccentFor(shortcut: AppShortcut): Color = when (shortcut.category) {
    ShortcutCategory.COURT_PRESET -> GoldAccent
    ShortcutCategory.PINNED_CASE -> Color(0xFFF59E0B)
    ShortcutCategory.AI_PROMPT -> CyanHighlight
    ShortcutCategory.EVEHICLE -> Color(0xFF10B981)
    ShortcutCategory.QUICK_ACTION -> RoyalBlue
}

@Composable
fun DraggableFloatingShortcutOverlay(
    shortcuts: List<AppShortcut>,
    activeWorkspace: AppWorkspaceMode,
    onRightEdge: Boolean,
    verticalFraction: Float,
    onPositionCommitted: (onRightEdge: Boolean, verticalFraction: Float) -> Unit,
    onExecuteShortcut: (AppShortcut) -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenShortcutManager: () -> Unit,
    modifier: Modifier = Modifier
) {
    val speedDialItems = remember(shortcuts, activeWorkspace) {
        ShortcutEngine.speedDialShortcuts(shortcuts, activeWorkspace, maxCount = 6)
    }
    var isExpanded by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val bubbleSizeDp = 52.dp
        val edgeMarginDp = 12.dp
        val bubbleSizePx = with(density) { bubbleSizeDp.toPx() }
        val edgeMarginPx = with(density) { edgeMarginDp.toPx() }
        val maxWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(bubbleSizePx + edgeMarginPx * 2f)
        val maxHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(bubbleSizePx + 180f)
        val topBoundPx = with(density) { 86.dp.toPx() }
        val bottomBoundPx = (maxHeightPx - bubbleSizePx - with(density) { 92.dp.toPx() })
            .coerceAtLeast(topBoundPx + 1f)

        val targetRestX = if (onRightEdge) {
            maxWidthPx - bubbleSizePx - edgeMarginPx
        } else {
            edgeMarginPx
        }
        val targetRestY = (topBoundPx + (bottomBoundPx - topBoundPx) * verticalFraction.coerceIn(0f, 1f))
            .coerceIn(topBoundPx, bottomBoundPx)

        var isDragging by remember { mutableStateOf(false) }
        var dragX by remember(onRightEdge, maxWidthPx) { mutableFloatStateOf(targetRestX) }
        var dragY by remember(verticalFraction, maxHeightPx) { mutableFloatStateOf(targetRestY) }

        LaunchedEffect(targetRestX, targetRestY, isDragging) {
            if (!isDragging) {
                dragX = targetRestX
                dragY = targetRestY
            }
        }

        val animatedX by animateFloatAsState(
            targetValue = if (isDragging) dragX else targetRestX,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
            label = "bubble_x"
        )
        val animatedY by animateFloatAsState(
            targetValue = if (isDragging) dragY else targetRestY,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
            label = "bubble_y"
        )

        // Scrim when expanded so tapping anywhere dismisses cleanly
        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable { isExpanded = false }
            )
        }

        // Speed-Dial Quick Menu positioned cleanly near the bubble
        val showMenuAbove = verticalFraction > 0.48f
        val menuAlignment = when {
            onRightEdge && showMenuAbove -> Alignment.BottomEnd
            onRightEdge && !showMenuAbove -> Alignment.TopEnd
            !onRightEdge && showMenuAbove -> Alignment.BottomStart
            else -> Alignment.TopStart
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier
                .align(menuAlignment)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = if (showMenuAbove) 20.dp else 110.dp,
                    bottom = if (showMenuAbove) 128.dp else 20.dp
                )
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, CyanHighlight.copy(alpha = 0.45f)),
                shadowElevation = 14.dp,
                modifier = Modifier.widthIn(min = 250.dp, max = 310.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header + Command Palette Search Trigger
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Quick Shortcuts",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DeepJudicialNavy,
                            modifier = Modifier.clickable {
                                isExpanded = false
                                onOpenCommandPalette()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Command Palette",
                                    tint = CyanHighlight,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Search",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PureWhite
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    speedDialItems.forEach { shortcut ->
                        val accent = shortcutAccentFor(shortcut)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    isExpanded = false
                                    onExecuteShortcut(shortcut)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accent.copy(alpha = 0.18f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = shortcutIconFor(shortcut.iconKey),
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = shortcut.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (shortcut.subtitle.isNotBlank()) {
                                        Text(
                                            text = shortcut.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                isExpanded = false
                                onOpenShortcutManager()
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Manage All", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = { isExpanded = false },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Close", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Draggable Edge-Snapping Floating Trigger Bubble
        val ringColor = if (activeWorkspace == AppWorkspaceMode.VEHICLE_INFO) {
            Color(0xFF34D399)
        } else {
            GoldAccent
        }
        val bubbleElevation by animateDpAsState(
            targetValue = if (isDragging || isExpanded) 12.dp else 6.dp,
            label = "bubble_elev"
        )

        Surface(
            shape = CircleShape,
            shadowElevation = bubbleElevation,
            border = BorderStroke(1.8.dp, if (isExpanded) CyanHighlight else ringColor),
            color = Color.Transparent,
            modifier = Modifier
                .offset { IntOffset(animatedX.roundToInt(), animatedY.roundToInt()) }
                .size(bubbleSizeDp)
                .alpha(if (isExpanded || isDragging) 1f else 0.86f)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { isExpanded = !isExpanded },
                        onLongPress = {
                            isExpanded = false
                            onOpenCommandPalette()
                        }
                    )
                }
                .pointerInput(maxWidthPx, maxHeightPx) {
                    detectDragGestures(
                        onDragStart = {
                            isDragging = true
                            isExpanded = false
                        },
                        onDragEnd = {
                            isDragging = false
                            val centerX = dragX + bubbleSizePx / 2f
                            val snapRight = centerX >= maxWidthPx / 2f
                            val fraction = ((dragY - topBoundPx) / (bottomBoundPx - topBoundPx))
                                .coerceIn(0f, 1f)
                            onPositionCommitted(snapRight, fraction)
                        },
                        onDragCancel = {
                            isDragging = false
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragX = (dragX + dragAmount.x).coerceIn(edgeMarginPx, maxWidthPx - bubbleSizePx - edgeMarginPx)
                            dragY = (dragY + dragAmount.y).coerceIn(topBoundPx, bottomBoundPx)
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = if (activeWorkspace == AppWorkspaceMode.VEHICLE_INFO) {
                                listOf(Color(0xFF064E3B), Color(0xFF0F766E))
                            } else {
                                listOf(DeepJudicialNavy, PremiumNavy, RoyalBlue)
                            }
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Filled.Close else Icons.Filled.Bolt,
                    contentDescription = "Quick Shortcuts Dock",
                    tint = if (isExpanded) PureWhite else ringColor,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
    }
}

@Composable
fun QuickCommandPaletteDialog(
    shortcuts: List<AppShortcut>,
    savedCases: List<SavedCase>,
    activeWorkspace: AppWorkspaceMode,
    onDismiss: () -> Unit,
    onExecuteShortcut: (AppShortcut) -> Unit,
    onPinToHomeScreen: (AppShortcut) -> Unit,
    onSaveCurrentCourtShortcut: () -> Unit,
    onOpenShortcutManager: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(CommandPaletteFilter.ALL) }
    val focusRequester = remember { FocusRequester() }

    val results = remember(query, shortcuts, savedCases, selectedFilter, activeWorkspace) {
        ShortcutEngine.searchCommandPalette(
            query = query,
            shortcuts = shortcuts,
            savedCases = savedCases,
            filter = selectedFilter,
            activeWorkspace = activeWorkspace
        )
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, CyanHighlight.copy(alpha = 0.45f)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(min = 360.dp, max = 600.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Judicial Navy Header Strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(DeepJudicialNavy, PremiumNavy, RoyalBlue)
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Terminal,
                                contentDescription = null,
                                tint = CyanHighlight,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Quick Command Palette",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite
                                )
                                Text(
                                    text = "Jump to any court, judge, case, AI prompt or eVehicle tool",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite.copy(alpha = 0.80f)
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close Command Palette",
                                tint = PureWhite
                            )
                        }
                    }
                }

                // Instant Fuzzy Search Input
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search court, judge, CNR, case, AI, RC, challan…") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = RoyalBlue
                        )
                    },
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .focusRequester(focusRequester)
                )

                // Category Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CommandPaletteFilter.entries.forEach { filter ->
                        val active = filter == selectedFilter
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) DeepJudicialNavy else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (active) CyanHighlight else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.clickable { selectedFilter = filter }
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Results List
                if (results.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No matching shortcuts or cases",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Try searching Cause List, CNR, Voice, BNS, RC, Challan, or create a custom shortcut.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(results, key = { it.id }) { entry ->
                            val accent = shortcutAccentFor(entry.shortcut)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ecColors.cardSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onExecuteShortcut(entry.shortcut) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = accent.copy(alpha = 0.16f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = shortcutIconFor(entry.iconKey),
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = accent.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = entry.badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (entry.subtitle.isNotBlank()) {
                                            Text(
                                                text = entry.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onPinToHomeScreen(entry.shortcut) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AddToHomeScreen,
                                            contentDescription = "Pin to Home Screen",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Footer Quick Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        onDismiss()
                        onSaveCurrentCourtShortcut()
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Gavel,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Current Court", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(onClick = {
                        onDismiss()
                        onOpenShortcutManager()
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shortcut Manager", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
