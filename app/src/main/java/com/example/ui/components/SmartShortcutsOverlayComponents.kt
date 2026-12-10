package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppWorkspaceMode
import com.example.data.CourtTier
import com.example.data.DrawerDestination
import com.example.data.SavedCase
import com.example.data.VehiclePortalKind
import com.example.shortcuts.AppShortcut
import com.example.shortcuts.CommandPaletteFilter
import com.example.shortcuts.GestureMatchResult
import com.example.shortcuts.GesturePoint
import com.example.shortcuts.GestureSignature
import com.example.shortcuts.ShortcutActionKind
import com.example.shortcuts.ShortcutCategory
import com.example.shortcuts.ShortcutEngine
import com.example.shortcuts.ShortcutGestureEngine
import com.example.shortcuts.ShortcutIconKey
import com.example.shortcuts.ShortcutWorkspaceScope
import com.example.shortcuts.generateShortcutId
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import com.example.ui.theme.GoldAccentRich

fun shortcutIconFor(iconKey: ShortcutIconKey): ImageVector = when (iconKey) {
    ShortcutIconKey.EVENT_NOTE -> Icons.AutoMirrored.Filled.EventNote
    ShortcutIconKey.SEARCH -> Icons.Filled.Search
    ShortcutIconKey.MIC -> Icons.Filled.Mic
    ShortcutIconKey.SPARKLES -> Icons.Filled.AutoAwesome
    ShortcutIconKey.BRIEFCASE -> Icons.Filled.BusinessCenter
    ShortcutIconKey.DESCRIPTION -> Icons.Filled.Description
    ShortcutIconKey.BALANCE -> Icons.Filled.Balance
    ShortcutIconKey.GAVEL -> Icons.Filled.Gavel
    ShortcutIconKey.DIRECTIONS_CAR -> Icons.Filled.DirectionsCar
    ShortcutIconKey.RECEIPT -> Icons.AutoMirrored.Filled.ReceiptLong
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

// ═══════════════════════════════════════════════════════════════════════════════
// HAND-DRAWN SIGN MINI PREVIEW & INTERACTIVE DRAWING CANVAS
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun HandDrawnSignPreview(
    gestureSignature: String?,
    modifier: Modifier = Modifier.size(34.dp),
    strokeColor: Color = GoldAccent,
    backgroundColor: Color = DeepJudicialNavy.copy(alpha = 0.85f),
    showFrame: Boolean = true
) {
    val parsed = remember(gestureSignature) { ShortcutGestureEngine.deserialize(gestureSignature) }
    if (parsed == null) return

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .then(
                if (showFrame) {
                    Modifier
                        .background(backgroundColor)
                        .border(1.dp, strokeColor.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                } else {
                    Modifier
                }
            )
            .padding(4.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f) return@Canvas
            parsed.strokes.forEachIndexed { sIdx, stroke ->
                if (stroke.size < 2) return@forEachIndexed
                val path = Path().apply {
                    moveTo(stroke.first().x * w, stroke.first().y * h)
                    for (i in 1 until stroke.size) {
                        lineTo(stroke[i].x * w, stroke[i].y * h)
                    }
                }
                val color = if (sIdx % 2 == 0) strokeColor else CyanHighlight
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(
                        width = (size.minDimension * 0.11f).coerceIn(1.8f, 3.8f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
                drawCircle(
                    color = CyanHighlight,
                    radius = (size.minDimension * 0.08f).coerceIn(1.5f, 3.2f),
                    center = Offset(stroke.first().x * w, stroke.first().y * h)
                )
            }
        }
    }
}

@Composable
fun HandDrawnSignCanvas(
    strokes: List<List<GesturePoint>>,
    activeStroke: List<GesturePoint>,
    onStrokeStart: (GesturePoint) -> Unit,
    onStrokePoint: (GesturePoint) -> Unit,
    onStrokeEnd: () -> Unit,
    modifier: Modifier = Modifier,
    placeholderText: String = "Draw your hand-drawn sign here (1 or more strokes)",
    strokeBrushColors: List<Color> = listOf(GoldAccent, CyanHighlight)
) {
    val isEmpty = strokes.isEmpty() && activeStroke.isEmpty()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF071636), Color(0xFF0B2252), Color(0xFF091B42))
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.horizontalGradient(listOf(GoldAccent.copy(alpha = 0.55f), CyanHighlight.copy(alpha = 0.65f))),
                shape = RoundedCornerShape(16.dp)
            )
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        onStrokeStart(GesturePoint(offset.x, offset.y))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        onStrokePoint(GesturePoint(change.position.x, change.position.y))
                    },
                    onDragEnd = {
                        onStrokeEnd()
                    },
                    onDragCancel = {
                        onStrokeEnd()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Subtle architectural guide grid
            val gridColor = PureWhite.copy(alpha = 0.07f)
            val cols = 4
            val rows = 3
            for (c in 1 until cols) {
                val x = w * c / cols
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            }
            for (r in 1 until rows) {
                val y = h * r / rows
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }

            fun drawStrokeSmooth(pts: List<GesturePoint>, glowAlpha: Float) {
                if (pts.size < 2) return
                val path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) {
                        val prev = pts[i - 1]
                        val cur = pts[i]
                        val midX = (prev.x + cur.x) * 0.5f
                        val midY = (prev.y + cur.y) * 0.5f
                        quadraticTo(prev.x, prev.y, midX, midY)
                    }
                    lineTo(pts.last().x, pts.last().y)
                }
                // Soft outer glow
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(strokeBrushColors.map { it.copy(alpha = glowAlpha) }),
                    style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Crisp inner luminous ink
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(strokeBrushColors),
                    style = Stroke(width = 7.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Start point anchor dot
                drawCircle(
                    color = PureWhite,
                    radius = 5.5f,
                    center = Offset(pts.first().x, pts.first().y)
                )
            }

            strokes.forEach { s -> drawStrokeSmooth(s, glowAlpha = 0.22f) }
            if (activeStroke.size >= 2) {
                drawStrokeSmooth(activeStroke, glowAlpha = 0.30f)
            }
        }

        if (isEmpty) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Gesture,
                    contentDescription = null,
                    tint = GoldAccent.copy(alpha = 0.72f),
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = placeholderText,
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// REUSABLE INTERACTIVE HAND-DRAWN SIGN PAD (Used in AI Welcome Card & Right Drawer)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun InteractiveShortcutSignPadCard(
    shortcuts: List<AppShortcut>,
    currentCourtTier: CourtTier,
    currentState: String,
    currentDistrict: String,
    currentComplex: String,
    currentCourtHall: String,
    onExecuteShortcut: (AppShortcut) -> Unit,
    onAssignGestureSign: (shortcutId: String, gestureSignature: String?) -> Unit,
    onCreateShortcutWithSign: (AppShortcut, String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Hand-Drawn Sign Pad",
    canvasHeight: Dp = 142.dp,
    canvasTestTag: String = "gesture_sign_pad_canvas",
    showCardChrome: Boolean = true,
    isAtBottom: Boolean = false,
    onTogglePosition: (() -> Unit)? = null,
    onBeforeExecute: () -> Unit = {}
) {
    val ecColors = LocalECourtsColors.current
    var completedStrokes by remember { mutableStateOf<List<List<GesturePoint>>>(emptyList()) }
    var activeStroke by remember { mutableStateOf<List<GesturePoint>>(emptyList()) }
    var strokeEndCounter by remember { mutableIntStateOf(0) }
    var matchedBanner by remember { mutableStateOf<GestureMatchResult?>(null) }
    var unrecognizedSignature by remember { mutableStateOf<String?>(null) }

    var assignSignPayload by remember { mutableStateOf<String?>(null) }
    var createWithSignPayload by remember { mutableStateOf<String?>(null) }

    val signedCount = remember(shortcuts) { shortcuts.count { it.isEnabled && it.hasGestureSign } }

    fun clearSignPad() {
        completedStrokes = emptyList()
        activeStroke = emptyList()
        matchedBanner = null
        unrecognizedSignature = null
    }

    fun evaluateDrawnSignNow() {
        val allStrokes = if (activeStroke.size >= 2) completedStrokes + listOf(activeStroke) else completedStrokes
        val normalized = ShortcutGestureEngine.normalizeRawStrokes(allStrokes) ?: return
        val match = ShortcutGestureEngine.matchSignature(normalized, shortcuts)
        if (match != null) {
            matchedBanner = match
            unrecognizedSignature = null
            completedStrokes = emptyList()
            activeStroke = emptyList()
            onBeforeExecute()
            onExecuteShortcut(match.shortcut)
        } else {
            matchedBanner = null
            unrecognizedSignature = ShortcutGestureEngine.serialize(normalized)
        }
    }

    // Smooth auto-recognition after lifting finger (650ms window lets multi-stroke signs like X, T, + finish!)
    LaunchedEffect(strokeEndCounter) {
        if (strokeEndCounter == 0 || completedStrokes.isEmpty()) return@LaunchedEffect
        delay(650L)
        if (activeStroke.isEmpty() && completedStrokes.isNotEmpty()) {
            evaluateDrawnSignNow()
        }
    }

    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(if (showCardChrome) 10.dp else 0.dp),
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
                    Icon(
                        imageVector = Icons.Filled.Draw,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (completedStrokes.isNotEmpty() || unrecognizedSignature != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = RoyalBlue.copy(alpha = 0.14f),
                            modifier = Modifier.clickable { evaluateDrawnSignNow() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Run Sign",
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Run",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalBlue
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { clearSignPad() }
                        ) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    } else if (onTogglePosition == null) {
                        Text(
                            text = if (signedCount > 0) "$signedCount sign${if (signedCount == 1) "" else "s"} ready" else "Draw to create",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (onTogglePosition != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isAtBottom) CyanHighlight.copy(alpha = 0.16f) else GoldAccent.copy(alpha = 0.16f),
                            border = BorderStroke(
                                1.dp,
                                if (isAtBottom) CyanHighlight.copy(alpha = 0.55f) else GoldAccent.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .clickable(onClick = onTogglePosition)
                                .testTag("toggle_sign_pad_position_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (isAtBottom) Icons.Filled.VerticalAlignTop else Icons.Filled.VerticalAlignBottom,
                                    contentDescription = if (isAtBottom) "Move Sign Pad to Top" else "Move Sign Pad to Bottom",
                                    tint = if (isAtBottom) RoyalBlue else GoldAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isAtBottom) "Top" else "Bottom",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAtBottom) RoyalBlue else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            HandDrawnSignCanvas(
                strokes = completedStrokes,
                activeStroke = activeStroke,
                onStrokeStart = { pt ->
                    unrecognizedSignature = null
                    matchedBanner = null
                    activeStroke = listOf(pt)
                },
                onStrokePoint = { pt ->
                    activeStroke = activeStroke + pt
                },
                onStrokeEnd = {
                    if (activeStroke.size >= 2) {
                        completedStrokes = (completedStrokes + listOf(activeStroke)).takeLast(6)
                        strokeEndCounter++
                    }
                    activeStroke = emptyList()
                },
                placeholderText = if (signedCount > 0) {
                    "Draw any saved sign to launch instantly"
                } else {
                    "Draw a sign (e.g. C, V, Z, X) to create or bind a shortcut"
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(canvasHeight)
                    .testTag(canvasTestTag)
            )

            // Feedback strip when a drawn sign is unrecognized -> offer 1-tap Assign or Create New!
            AnimatedVisibility(
                visible = unrecognizedSignature != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val pendingSig = unrecognizedSignature
                if (pendingSig != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoldAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HandDrawnSignPreview(
                                    gestureSignature = pendingSig,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = "New sign drawn! Assign it to any shortcut or create a new one:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { assignSignPayload = pendingSig },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                                ) {
                                    Text(
                                        "Assign Existing",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = { createWithSignPayload = pendingSig },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DeepJudicialNavy,
                                        contentColor = PureWhite
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                                ) {
                                    Text(
                                        "+ Create New",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Last matched flash pill
            matchedBanner?.let { hit ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SuccessGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Triggered: ${hit.shortcut.title} (${(hit.confidence * 100).roundToInt()}%)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showCardChrome) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = modifier.fillMaxWidth()
        ) {
            content()
        }
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
    }

    assignSignPayload?.let { drawnSig ->
        AssignDrawnSignToShortcutDialog(
            drawnSignature = drawnSig,
            shortcuts = shortcuts,
            onDismiss = { assignSignPayload = null },
            onAssignToShortcut = { target ->
                onAssignGestureSign(target.id, drawnSig)
                assignSignPayload = null
                clearSignPad()
            }
        )
    }

    createWithSignPayload?.let { preDrawnSig ->
        CreateShortcutFromSignDialog(
            initialGestureSignature = preDrawnSig,
            allShortcuts = shortcuts,
            currentCourtTier = currentCourtTier,
            currentState = currentState,
            currentDistrict = currentDistrict,
            currentComplex = currentComplex,
            currentCourtHall = currentCourtHall,
            onDismiss = { createWithSignPayload = null },
            onCreateShortcut = { newShortcut, sig ->
                onCreateShortcutWithSign(newShortcut, sig)
                createWithSignPayload = null
                clearSignPad()
            }
        )
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// RIGHT-SIDE DEDICATED SHORTCUTS DRAWER (Mirrors Left Navigation Drawer)
// ═══════════════════════════════════════════════════════════════════════════════

private enum class RightDrawerShortcutFilter(val label: String) {
    ALL("All"),
    SIGNED("Signed"),
    COURTS("Courts"),
    CASES("Cases"),
    AI("AI"),
    EVEHICLE("eVehicle")
}

@Composable
fun RightShortcutsDrawerSheet(
    shortcuts: List<AppShortcut>,
    activeWorkspace: AppWorkspaceMode,
    currentCourtTier: CourtTier,
    currentState: String,
    currentDistrict: String,
    currentComplex: String,
    currentCourtHall: String,
    signPadAtBottom: Boolean = false,
    onToggleSignPadPosition: () -> Unit = {},
    onExecuteShortcut: (AppShortcut) -> Unit,
    onAssignGestureSign: (shortcutId: String, gestureSignature: String?) -> Unit,
    onCreateShortcutWithSign: (AppShortcut, String) -> Unit,
    onSaveCurrentCourtShortcut: () -> Unit,
    onPinToHomeScreen: (AppShortcut) -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenShortcutManager: () -> Unit,
    onCloseDrawer: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var selectedFilter by remember { mutableStateOf(RightDrawerShortcutFilter.ALL) }
    var isShortcutsExpanded by remember(selectedFilter) { mutableStateOf(false) }

    // Dialog states launched right from the Right Drawer
    var recordingTargetShortcut by remember { mutableStateOf<AppShortcut?>(null) }
    var showCreateBlankDialog by remember { mutableStateOf(false) }

    val signedCount = remember(shortcuts) { shortcuts.count { it.isEnabled && it.hasGestureSign } }

    val filteredShortcuts = remember(shortcuts, selectedFilter, activeWorkspace) {
        val enabled = ShortcutEngine.normalizeSortOrder(shortcuts).filter { it.isEnabled }
        val filtered = when (selectedFilter) {
            RightDrawerShortcutFilter.ALL -> enabled
            RightDrawerShortcutFilter.SIGNED -> enabled.filter { it.hasGestureSign }
            RightDrawerShortcutFilter.COURTS -> enabled.filter {
                it.category == ShortcutCategory.COURT_PRESET ||
                    it.actionKind == ShortcutActionKind.CAUSE_LIST_PRESET ||
                    it.actionKind == ShortcutActionKind.INSTANT_CNR_LOOKUP
            }
            RightDrawerShortcutFilter.CASES -> enabled.filter {
                it.category == ShortcutCategory.PINNED_CASE ||
                    it.actionKind == ShortcutActionKind.PINNED_CASE ||
                    it.actionKind == ShortcutActionKind.TODAY_HEARING_DOCKET
            }
            RightDrawerShortcutFilter.AI -> enabled.filter {
                it.category == ShortcutCategory.AI_PROMPT ||
                    it.actionKind == ShortcutActionKind.AI_PROMPT ||
                    it.actionKind == ShortcutActionKind.AI_VOICE_QUERY
            }
            RightDrawerShortcutFilter.EVEHICLE -> enabled.filter {
                it.category == ShortcutCategory.EVEHICLE ||
                    it.workspaceScope == ShortcutWorkspaceScope.EVEHICLE ||
                    it.actionKind == ShortcutActionKind.VEHICLE_QUICK_CHECK
            }
        }
        // Float workspace-relevant shortcuts slightly higher inside ALL
        if (selectedFilter == RightDrawerShortcutFilter.ALL) {
            filtered.sortedByDescending { it.matchesWorkspace(activeWorkspace) }
        } else {
            filtered
        }
    }

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerShape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp),
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .width(326.dp)
            .testTag("right_shortcuts_drawer_sheet")
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // Full-bleed Judicial Navy / Emerald Architectural Header mirroring Left Drawer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = if (activeWorkspace == AppWorkspaceMode.VEHICLE_INFO) {
                                listOf(DeepJudicialNavy, Color(0xFF0A3468), Color(0xFF0F766E))
                            } else {
                                listOf(DeepJudicialNavy, PremiumNavy, Color(0xFF0A3282))
                            }
                        )
                    )
            ) {
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .clipToBounds()
                ) {
                    val w = size.width
                    val h = size.height
                    if (w <= 2f || h <= 2f) return@Canvas
                    val glowRadius = (w * 0.45f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(GoldAccent.copy(alpha = 0.28f), GoldAccent.copy(alpha = 0f)),
                            center = Offset(w * 0.22f, h * 0.50f),
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = Offset(w * 0.22f, h * 0.50f)
                    )
                    drawCourtDomeArchitecture(
                        originX = w * 0.60f,
                        baseY = h - 10.dp.toPx(),
                        archWidth = w * 0.40f,
                        archHeight = h * 0.46f,
                        primaryColor = Color(0xFF42A5F5).copy(alpha = 0.14f),
                        accentColor = Color(0xFFC2EBFF).copy(alpha = 0.22f),
                        windowColor = DeepJudicialNavy.copy(alpha = 0.45f)
                    )
                    drawHeaderCyanWave(w, h)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(13.dp),
                                color = GoldAccent.copy(alpha = 0.20f),
                                border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.72f)),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Smart Shortcuts",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = DisplaySerifFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$signedCount sign${if (signedCount == 1) "" else "s"} · ${shortcuts.count { it.isEnabled }} active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanHighlight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = {
                                    onCloseDrawer()
                                    onOpenCommandPalette()
                                },
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Quick Command Palette",
                                    tint = PureWhite,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    onCloseDrawer()
                                    onOpenShortcutManager()
                                },
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Manage All Shortcuts",
                                    tint = GoldAccentRich,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ─── HAND-DRAWN SIGN PAD AT TOP (default when !signPadAtBottom) ───
            if (!signPadAtBottom) {
                InteractiveShortcutSignPadCard(
                    shortcuts = shortcuts,
                    currentCourtTier = currentCourtTier,
                    currentState = currentState,
                    currentDistrict = currentDistrict,
                    currentComplex = currentComplex,
                    currentCourtHall = currentCourtHall,
                    onExecuteShortcut = onExecuteShortcut,
                    onAssignGestureSign = onAssignGestureSign,
                    onCreateShortcutWithSign = onCreateShortcutWithSign,
                    canvasHeight = 142.dp,
                    canvasTestTag = "right_drawer_gesture_canvas",
                    isAtBottom = false,
                    onTogglePosition = onToggleSignPadPosition,
                    onBeforeExecute = onCloseDrawer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }

            // ─── FILTER CHIPS ───
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RightDrawerShortcutFilter.entries.forEach { filter ->
                    val active = selectedFilter == filter
                    val chipLabel = if (filter == RightDrawerShortcutFilter.SIGNED) {
                        "${filter.label} ($signedCount)"
                    } else {
                        filter.label
                    }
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
                            text = chipLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // ─── SHORTCUTS LIST (MAX 6 BY DEFAULT + SHOW MORE DROPDOWN) ───
            val visibleShortcuts = remember(filteredShortcuts, isShortcutsExpanded) {
                ShortcutEngine.rightDrawerVisibleShortcuts(
                    filtered = filteredShortcuts,
                    expanded = isShortcutsExpanded,
                    collapsedLimit = ShortcutEngine.RIGHT_DRAWER_DEFAULT_VISIBLE_LIMIT
                )
            }
            val hiddenCount = (filteredShortcuts.size - ShortcutEngine.RIGHT_DRAWER_DEFAULT_VISIBLE_LIMIT).coerceAtLeast(0)

            if (filteredShortcuts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (selectedFilter == RightDrawerShortcutFilter.SIGNED) Icons.Filled.Gesture else Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = if (selectedFilter == RightDrawerShortcutFilter.SIGNED) {
                                "No hand-drawn signs assigned yet"
                            } else {
                                "No shortcuts in this category"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (selectedFilter == RightDrawerShortcutFilter.SIGNED) {
                                "Tap the draw icon next to any shortcut or draw directly on the sign pad to bind a sign."
                            } else {
                                "Tap + New + Sign below to add custom presets, cases, or AI prompts."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visibleShortcuts, key = { it.id }) { sc ->
                        val accent = shortcutAccentFor(sc)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ecColors.cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (sc.hasGestureSign) GoldAccent.copy(alpha = 0.50f) else ecColors.cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onCloseDrawer()
                                    onExecuteShortcut(sc)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accent.copy(alpha = 0.16f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = shortcutIconFor(sc.iconKey),
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sc.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = sc.subtitle.ifBlank { sc.actionKind.label },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (sc.hasGestureSign) {
                                    HandDrawnSignPreview(
                                        gestureSignature = sc.gestureSignature,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clickable { recordingTargetShortcut = sc }
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = GoldAccent.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.40f)),
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clickable { recordingTargetShortcut = sc }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Draw,
                                                contentDescription = "Draw Sign for ${sc.title}",
                                                tint = GoldAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (hiddenCount > 0) {
                        item(key = "right_drawer_show_more_toggle") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RoyalBlue.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isShortcutsExpanded = !isShortcutsExpanded }
                                    .testTag("right_drawer_show_more_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isShortcutsExpanded) {
                                            "Show Less (Top ${ShortcutEngine.RIGHT_DRAWER_DEFAULT_VISIBLE_LIMIT})"
                                        } else {
                                            "Show More ($hiddenCount more shortcut${if (hiddenCount == 1) "" else "s"})"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalBlue
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = if (isShortcutsExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                        contentDescription = if (isShortcutsExpanded) "Show Less" else "Show More",
                                        tint = RoyalBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ─── HAND-DRAWN SIGN PAD AT BOTTOM (when signPadAtBottom == true) ───
            if (signPadAtBottom) {
                InteractiveShortcutSignPadCard(
                    shortcuts = shortcuts,
                    currentCourtTier = currentCourtTier,
                    currentState = currentState,
                    currentDistrict = currentDistrict,
                    currentComplex = currentComplex,
                    currentCourtHall = currentCourtHall,
                    onExecuteShortcut = onExecuteShortcut,
                    onAssignGestureSign = onAssignGestureSign,
                    onCreateShortcutWithSign = onCreateShortcutWithSign,
                    canvasHeight = 142.dp,
                    canvasTestTag = "right_drawer_gesture_canvas",
                    isAtBottom = true,
                    onTogglePosition = onToggleSignPadPosition,
                    onBeforeExecute = onCloseDrawer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            HorizontalDivider(color = ecColors.cardBorderSoft)

            // ─── BOTTOM QUICK ACTIONS FOOTER ───
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showCreateBlankDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New + Sign", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        onSaveCurrentCourtShortcut()
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Gavel, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Pin Court", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }

    // Dialog 1: Record / Edit / Clear Hand-Drawn Sign for a specific existing shortcut
    recordingTargetShortcut?.let { target ->
        ShortcutGestureRecorderDialog(
            shortcut = target,
            allShortcuts = shortcuts,
            onDismiss = { recordingTargetShortcut = null },
            onSaveSignature = { newSig ->
                onAssignGestureSign(target.id, newSig)
                recordingTargetShortcut = null
            }
        )
    }

    // Dialog 2: Create a brand-new shortcut from the footer "+ New + Sign" button
    if (showCreateBlankDialog) {
        CreateShortcutFromSignDialog(
            initialGestureSignature = null,
            allShortcuts = shortcuts,
            currentCourtTier = currentCourtTier,
            currentState = currentState,
            currentDistrict = currentDistrict,
            currentComplex = currentComplex,
            currentCourtHall = currentCourtHall,
            onDismiss = { showCreateBlankDialog = false },
            onCreateShortcut = { newShortcut, sig ->
                onCreateShortcutWithSign(newShortcut, sig)
                showCreateBlankDialog = false
            }
        )
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// HAND-DRAWN SIGN RECORDER DIALOG (Used by Right Drawer & Shortcut Manager)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun ShortcutGestureRecorderDialog(
    shortcut: AppShortcut,
    allShortcuts: List<AppShortcut>,
    onDismiss: () -> Unit,
    onSaveSignature: (String?) -> Unit
) {
    var completedStrokes by remember(shortcut.id) { mutableStateOf<List<List<GesturePoint>>>(emptyList()) }
    var activeStroke by remember(shortcut.id) { mutableStateOf<List<GesturePoint>>(emptyList()) }

    val normalizedDraft: GestureSignature? = remember(completedStrokes) {
        ShortcutGestureEngine.normalizeRawStrokes(completedStrokes)
    }
    val serializedDraft = remember(normalizedDraft) {
        normalizedDraft?.let { ShortcutGestureEngine.serialize(it) }
    }
    val conflict = remember(normalizedDraft, allShortcuts, shortcut.id) {
        normalizedDraft?.let {
            ShortcutGestureEngine.findConflictingShortcut(
                signature = it,
                existingShortcuts = allShortcuts,
                excludeShortcutId = shortcut.id
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = GoldAccent.copy(alpha = 0.16f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Draw,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hand-Drawn Sign",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = shortcut.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                if (shortcut.hasGestureSign && completedStrokes.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HandDrawnSignPreview(
                                gestureSignature = shortcut.gestureSignature,
                                modifier = Modifier.size(40.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Current Saved Sign",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Draw below to replace it, or tap Remove Sign.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                HandDrawnSignCanvas(
                    strokes = completedStrokes,
                    activeStroke = activeStroke,
                    onStrokeStart = { pt -> activeStroke = listOf(pt) },
                    onStrokePoint = { pt -> activeStroke = activeStroke + pt },
                    onStrokeEnd = {
                        if (activeStroke.size >= 2) {
                            completedStrokes = (completedStrokes + listOf(activeStroke)).takeLast(6)
                        }
                        activeStroke = emptyList()
                    },
                    placeholderText = "Draw a distinct symbol, letter, or shape\n(supports single or multi-stroke signs)",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(215.dp)
                        .testTag("gesture_recorder_canvas")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (completedStrokes.isEmpty()) {
                            "0 strokes drawn"
                        } else {
                            "${completedStrokes.size} stroke${if (completedStrokes.size == 1) "" else "s"} · ${if (normalizedDraft != null) "Ready to save" else "Draw slightly larger"}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (normalizedDraft != null) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (completedStrokes.isNotEmpty()) {
                        TextButton(onClick = {
                            completedStrokes = emptyList()
                            activeStroke = emptyList()
                        }) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Redraw")
                        }
                    }
                }

                conflict?.let { hit ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ErrorRed.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Very similar to \"${hit.shortcut.title}\" (${(hit.confidence * 100).roundToInt()}%). Consider drawing a more distinct sign.",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (shortcut.hasGestureSign) {
                        OutlinedButton(
                            onClick = { onSaveSignature(null) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Remove")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancel")
                        }
                    }
                    Button(
                        onClick = {
                            if (!serializedDraft.isNullOrBlank()) {
                                onSaveSignature(serializedDraft)
                            }
                        },
                        enabled = !serializedDraft.isNullOrBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepJudicialNavy,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Hand-Drawn Sign", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// ASSIGN DRAWN SIGN TO ANY EXISTING SHORTCUT DIALOG
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun AssignDrawnSignToShortcutDialog(
    drawnSignature: String,
    shortcuts: List<AppShortcut>,
    onDismiss: () -> Unit,
    onAssignToShortcut: (AppShortcut) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(shortcuts, search) {
        val q = search.trim().lowercase()
        ShortcutEngine.normalizeSortOrder(shortcuts).filter { sc ->
            q.isBlank() ||
                sc.title.lowercase().contains(q) ||
                sc.subtitle.lowercase().contains(q) ||
                sc.category.label.lowercase().contains(q)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, CyanHighlight.copy(alpha = 0.5f)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(min = 320.dp, max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HandDrawnSignPreview(
                        gestureSignature = drawnSignature,
                        modifier = Modifier.size(44.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Assign Sign to Shortcut",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Tap any shortcut below to bind this sign",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Filter shortcuts…") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { sc ->
                        val accent = shortcutAccentFor(sc)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAssignToShortcut(sc) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = shortcutIconFor(sc.iconKey),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sc.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (sc.hasGestureSign) "Replaces existing sign" else sc.category.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (sc.hasGestureSign) {
                                    HandDrawnSignPreview(
                                        gestureSignature = sc.gestureSignature,
                                        modifier = Modifier.size(26.dp)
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

// ═══════════════════════════════════════════════════════════════════════════════
// CREATE NEW SHORTCUT WITH HAND-DRAWN SIGN DIALOG
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
private fun CreateShortcutFromSignDialog(
    initialGestureSignature: String?,
    allShortcuts: List<AppShortcut>,
    currentCourtTier: CourtTier,
    currentState: String,
    currentDistrict: String,
    currentComplex: String,
    currentCourtHall: String,
    onDismiss: () -> Unit,
    onCreateShortcut: (AppShortcut, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var actionKind by remember { mutableStateOf(ShortcutActionKind.CAUSE_LIST_PRESET) }
    var aiPrompt by remember { mutableStateOf("") }
    var selectedDrawerTool by remember { mutableStateOf(DrawerDestination.LEGAL_DRAFTING) }
    var selectedVehiclePortal by remember { mutableStateOf(VehiclePortalKind.ECHALLAN) }
    var vehiclePlate by remember { mutableStateOf("") }

    var preDrawnSig by remember(initialGestureSignature) { mutableStateOf(initialGestureSignature) }
    var completedStrokes by remember { mutableStateOf<List<List<GesturePoint>>>(emptyList()) }
    var activeStroke by remember { mutableStateOf<List<GesturePoint>>(emptyList()) }

    val activeSignatureString = remember(preDrawnSig, completedStrokes) {
        val fromCanvas = ShortcutGestureEngine.normalizeRawStrokes(completedStrokes)
            ?.let { ShortcutGestureEngine.serialize(it) }
        fromCanvas ?: preDrawnSig.orEmpty()
    }

    val selectableActions = remember {
        listOf(
            ShortcutActionKind.CAUSE_LIST_PRESET,
            ShortcutActionKind.INSTANT_CNR_LOOKUP,
            ShortcutActionKind.AI_PROMPT,
            ShortcutActionKind.AI_VOICE_QUERY,
            ShortcutActionKind.TODAY_HEARING_DOCKET,
            ShortcutActionKind.LEGAL_TOOL,
            ShortcutActionKind.VEHICLE_QUICK_CHECK,
            ShortcutActionKind.SWITCH_WORKSPACE
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.55f)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .heightIn(max = 650.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = GoldAccent)
                        Column {
                            Text(
                                text = "Create Sign Shortcut",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Draw a hand sign & bind any app action",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                // Sign Preview / Inline Canvas
                if (!preDrawnSig.isNullOrBlank() && completedStrokes.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DeepJudicialNavy.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HandDrawnSignPreview(
                                gestureSignature = preDrawnSig,
                                modifier = Modifier.size(48.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Captured Hand-Drawn Sign", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text("This sign will trigger your new shortcut immediately.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { preDrawnSig = null }) {
                                Text("Redraw")
                            }
                        }
                    }
                } else {
                    HandDrawnSignCanvas(
                        strokes = completedStrokes,
                        activeStroke = activeStroke,
                        onStrokeStart = { pt -> activeStroke = listOf(pt) },
                        onStrokePoint = { pt -> activeStroke = activeStroke + pt },
                        onStrokeEnd = {
                            if (activeStroke.size >= 2) {
                                completedStrokes = (completedStrokes + listOf(activeStroke)).takeLast(6)
                            }
                            activeStroke = emptyList()
                        },
                        placeholderText = "Draw a hand sign here (optional)",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(135.dp)
                    )
                    if (completedStrokes.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { completedStrokes = emptyList(); activeStroke = emptyList() }) {
                                Text("Clear Sign")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Shortcut Name") },
                    placeholder = { Text("e.g. Palwal Cause List, Quick Bail AI, My Challan") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Action to Trigger",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectableActions.forEach { kind ->
                        val selected = actionKind == kind
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) DeepJudicialNavy else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (selected) CyanHighlight else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.clickable { actionKind = kind }
                        ) {
                            Text(
                                text = kind.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Contextual fields per Action Kind
                when (actionKind) {
                    ShortcutActionKind.CAUSE_LIST_PRESET -> {
                        val activeSummary = listOf(currentCourtTier.shortLabel, currentState, currentDistrict, currentComplex, currentCourtHall)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        Text(
                            text = if (activeSummary.isNotBlank()) "Uses active court: $activeSummary" else "Opens Today's Cause List",
                            style = MaterialTheme.typography.bodySmall,
                            color = RoyalBlue
                        )
                    }
                    ShortcutActionKind.AI_PROMPT -> {
                        OutlinedTextField(
                            value = aiPrompt,
                            onValueChange = { aiPrompt = it },
                            label = { Text("Saved AI Prompt") },
                            placeholder = { Text("e.g. Give me today's court hearing morning brief") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    ShortcutActionKind.LEGAL_TOOL -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                DrawerDestination.LEGAL_DRAFTING,
                                DrawerDestination.LAW_CONVERTER,
                                DrawerDestination.LIMITATION_CALCULATOR,
                                DrawerDestination.COURT_COMPLEX_LOCATOR
                            ).forEach { tool ->
                                val selected = selectedDrawerTool == tool
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) RoyalBlue else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable { selectedDrawerTool = tool }
                                ) {
                                    Text(
                                        text = tool.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    ShortcutActionKind.VEHICLE_QUICK_CHECK -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                VehiclePortalKind.ECHALLAN,
                                VehiclePortalKind.VAHAN_RC,
                                VehiclePortalKind.PUCC,
                                VehiclePortalKind.VIRTUAL_COURT
                            ).forEach { portal ->
                                val selected = selectedVehiclePortal == portal
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) Color(0xFF0F766E) else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable { selectedVehiclePortal = portal }
                                ) {
                                    Text(
                                        text = portal.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = vehiclePlate,
                            onValueChange = { vehiclePlate = it.uppercase() },
                            label = { Text("Optional Vehicle Plate (e.g. HR30AB1234)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    else -> Unit
                }

                // Conflict notice if newly drawn sign matches an existing shortcut
                val parsedSig = remember(activeSignatureString) { ShortcutGestureEngine.deserialize(activeSignatureString) }
                val conflict = remember(parsedSig, allShortcuts) {
                    parsedSig?.let { ShortcutGestureEngine.findConflictingShortcut(it, allShortcuts) }
                }
                conflict?.let { hit ->
                    Text(
                        text = "Note: Sign is similar to \"${hit.shortcut.title}\" (${(hit.confidence * 100).roundToInt()}%).",
                        style = MaterialTheme.typography.labelSmall,
                        color = ErrorRed
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val finalTitle = title.trim().ifBlank { actionKind.label }
                            val sc = when (actionKind) {
                                ShortcutActionKind.CAUSE_LIST_PRESET -> ShortcutEngine.createCourtPresetShortcut(
                                    userId = "",
                                    courtTier = currentCourtTier,
                                    stateName = currentState,
                                    districtName = currentDistrict,
                                    complexName = currentComplex,
                                    courtHallName = currentCourtHall,
                                    customTitle = finalTitle
                                )
                                ShortcutActionKind.AI_PROMPT -> ShortcutEngine.createCustomAiPromptShortcut(
                                    userId = "",
                                    title = finalTitle,
                                    prompt = aiPrompt.ifBlank { finalTitle },
                                    autoStartVoice = false
                                )
                                ShortcutActionKind.AI_VOICE_QUERY -> ShortcutEngine.createCustomAiPromptShortcut(
                                    userId = "",
                                    title = finalTitle,
                                    prompt = "",
                                    autoStartVoice = true
                                )
                                ShortcutActionKind.LEGAL_TOOL -> AppShortcut(
                                    id = generateShortcutId("tool"),
                                    title = finalTitle,
                                    subtitle = selectedDrawerTool.title,
                                    category = ShortcutCategory.QUICK_ACTION,
                                    actionKind = ShortcutActionKind.LEGAL_TOOL,
                                    workspaceScope = ShortcutWorkspaceScope.ECOURTS,
                                    iconKey = if (selectedDrawerTool == DrawerDestination.LAW_CONVERTER) ShortcutIconKey.BALANCE else ShortcutIconKey.DESCRIPTION,
                                    drawerToolName = selectedDrawerTool.name
                                )
                                ShortcutActionKind.VEHICLE_QUICK_CHECK -> AppShortcut(
                                    id = generateShortcutId("veh"),
                                    title = finalTitle,
                                    subtitle = listOf(selectedVehiclePortal.title, vehiclePlate.trim()).filter { it.isNotBlank() }.joinToString(" · "),
                                    category = ShortcutCategory.EVEHICLE,
                                    actionKind = ShortcutActionKind.VEHICLE_QUICK_CHECK,
                                    workspaceScope = ShortcutWorkspaceScope.EVEHICLE,
                                    iconKey = if (selectedVehiclePortal == VehiclePortalKind.ECHALLAN) ShortcutIconKey.RECEIPT else ShortcutIconKey.DIRECTIONS_CAR,
                                    vehiclePortalName = selectedVehiclePortal.name,
                                    vehiclePlate = vehiclePlate.trim().takeIf { it.isNotBlank() }
                                )
                                ShortcutActionKind.SWITCH_WORKSPACE -> AppShortcut(
                                    id = generateShortcutId("ws"),
                                    title = finalTitle,
                                    subtitle = "Toggle eCourts AI ↔ eVehicle",
                                    category = ShortcutCategory.QUICK_ACTION,
                                    actionKind = ShortcutActionKind.SWITCH_WORKSPACE,
                                    workspaceScope = ShortcutWorkspaceScope.BOTH,
                                    iconKey = ShortcutIconKey.SWAP
                                )
                                ShortcutActionKind.TODAY_HEARING_DOCKET -> AppShortcut(
                                    id = generateShortcutId("docket"),
                                    title = finalTitle,
                                    subtitle = "Open today's My Cases schedule",
                                    category = ShortcutCategory.QUICK_ACTION,
                                    actionKind = ShortcutActionKind.TODAY_HEARING_DOCKET,
                                    workspaceScope = ShortcutWorkspaceScope.ECOURTS,
                                    iconKey = ShortcutIconKey.BRIEFCASE
                                )
                                else -> AppShortcut(
                                    id = generateShortcutId("cnr"),
                                    title = finalTitle,
                                    subtitle = "Instant 16-digit CNR search",
                                    category = ShortcutCategory.QUICK_ACTION,
                                    actionKind = ShortcutActionKind.INSTANT_CNR_LOOKUP,
                                    workspaceScope = ShortcutWorkspaceScope.ECOURTS,
                                    iconKey = ShortcutIconKey.SEARCH
                                )
                            }
                            onCreateShortcut(sc, activeSignatureString)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepJudicialNavy,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text("Create Shortcut", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// QUICK COMMAND PALETTE DIALOG
// ═══════════════════════════════════════════════════════════════════════════════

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
                                    if (entry.shortcut.hasGestureSign) {
                                        HandDrawnSignPreview(
                                            gestureSignature = entry.shortcut.gestureSignature,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onPinToHomeScreen(entry.shortcut) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.AddToHomeScreen,
                                            contentDescription = "Pin to Home Screen",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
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
