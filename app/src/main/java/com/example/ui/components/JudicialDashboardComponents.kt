package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPasteSearch
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.ReminderAlarmScheduler
import com.example.data.CalendarReminder
import com.example.data.DrawerDestination
import com.example.data.SavedCase
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// ═══════════════════════════════════════════════════════════════════════════════
// FEATURE 9 — TODAY'S COMMAND STRIP (AT-A-GLANCE ADVOCATE DOCKET HERO)
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun TodaysCommandStrip(
    savedCases: List<SavedCase>,
    reminders: List<CalendarReminder>,
    unreadAlertsCount: Int,
    onRequestMorningBrief: () -> Unit,
    onOpenTool: (DrawerDestination) -> Unit,
    showMorningBriefButton: Boolean = true,
    showAdvocateToolsRow: Boolean = true,
    modifier: Modifier = Modifier
) {
    val todayIso = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
    val todaysHearingsCount = remember(savedCases, todayIso) {
        savedCases.count { it.nextHearingDate == todayIso }
    }
    val pendingReminders = remember(reminders) {
        reminders.filter { !it.isCompleted }
    }
    val nextAlarmCountdown = remember(pendingReminders) {
        val now = System.currentTimeMillis()
        val next = pendingReminders
            .mapNotNull { r ->
                ReminderAlarmScheduler.computeTriggerAtMillis(r.dateIso, r.timeText)?.let { ts -> r to ts }
            }
            .filter { it.second >= now - 60_000L }
            .minByOrNull { it.second }
        if (next == null) {
            "No alarm"
        } else {
            val diffMin = ((next.second - now).coerceAtLeast(0L) / 60_000L)
            when {
                diffMin < 1L -> "Now"
                diffMin < 60L -> "In ${diffMin}m"
                diffMin < 24 * 60L -> "In ${diffMin / 60}h ${diffMin % 60}m"
                else -> next.first.formattedTime12h
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, CyanHighlight.copy(alpha = 0.45f)),
        shadowElevation = 5.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("todays_command_strip")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(DeepJudicialNavy, PremiumNavy, Color(0xFF0A388C))
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TODAY'S COURT DOCKET",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        fontWeight = FontWeight.Bold,
                        color = CyanHighlight
                    )
                    Text(
                        text = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (showMorningBriefButton) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = GoldAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onRequestMorningBrief)
                            .testTag("command_strip_ai_brief_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = DeepJudicialNavy,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "AI Brief",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepJudicialNavy
                            )
                        }
                    }
                }
            }

            // 3 Live KPI Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CommandKpiTile(
                    icon = Icons.Filled.Gavel,
                    value = todaysHearingsCount.toString(),
                    label = "Hearings",
                    accent = GoldAccent,
                    modifier = Modifier.weight(1f)
                )
                CommandKpiTile(
                    icon = Icons.Filled.NotificationsActive,
                    value = pendingReminders.size.toString(),
                    label = "Reminders",
                    accent = CyanHighlight,
                    modifier = Modifier.weight(1f)
                )
                CommandKpiTile(
                    icon = Icons.Filled.Alarm,
                    value = nextAlarmCountdown,
                    label = if (unreadAlertsCount > 0) "$unreadAlertsCount update(s)" else "Next Alarm",
                    accent = if (unreadAlertsCount > 0) Color(0xFFFFB74D) else Color(0xFF7BE8FF),
                    modifier = Modifier.weight(1f)
                )
            }

            // 1-Tap Advocate Tools Shortcut Row
            if (showAdvocateToolsRow) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CommandToolChip(
                        icon = Icons.Filled.Balance,
                        label = "IPC ↔ BNS",
                        onClick = { onOpenTool(DrawerDestination.LAW_CONVERTER) }
                    )
                    CommandToolChip(
                        icon = Icons.Filled.Description,
                        label = "Draft .docx",
                        onClick = { onOpenTool(DrawerDestination.LEGAL_DRAFTING) }
                    )
                    CommandToolChip(
                        icon = Icons.Filled.Calculate,
                        label = "Limitation Calc",
                        onClick = { onOpenTool(DrawerDestination.LIMITATION_CALCULATOR) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CommandKpiTile(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = PureWhite.copy(alpha = 0.10f),
        border = BorderStroke(0.8.dp, PureWhite.copy(alpha = 0.16f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CommandToolChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PureWhite.copy(alpha = 0.13f),
        border = BorderStroke(0.9.dp, CyanHighlight.copy(alpha = 0.45f)),
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CyanHighlight,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = PureWhite
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// FEATURE 11 — SMART CLIPBOARD CNR DETECTOR PILL
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun SmartClipboardCnrBanner(
    detectedCnr: String?,
    onSearchCnr: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !detectedCnr.isNullOrBlank(),
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier
    ) {
        val cnr = detectedCnr.orEmpty()
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = DeepJudicialNavy,
            border = BorderStroke(1.5.dp, CyanHighlight),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("smart_clipboard_cnr_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CyanHighlight.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentPasteSearch,
                        contentDescription = null,
                        tint = CyanHighlight,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Copied CNR Detected",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CyanHighlight
                    )
                    Text(
                        text = cnr,
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = { onSearchCnr(cnr) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanHighlight,
                        contentColor = DeepJudicialNavy
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 36.dp)
                ) {
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss",
                        tint = PureWhite.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// FEATURE 12 — SHIMMER SKELETON LOADERS
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun JudicialShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val ecColors = LocalECourtsColors.current
    val transition = rememberInfiniteTransition(label = "judicial_shimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_offset"
    )
    val baseColor = if (ecColors.isDark) Color(0xFF15294F) else Color(0xFFDCEBFF)
    val highlightColor = if (ecColors.isDark) Color(0xFF23427A) else Color(0xFFF3F9FF)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(baseColor, highlightColor, baseColor),
                    start = Offset(translate, 0f),
                    end = Offset(translate + 260f, 120f)
                )
            )
    )
}

@Composable
fun JurisdictionShimmerSkeleton(
    label: String = "Syncing official eCourts servers…",
    modifier: Modifier = Modifier
) {
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ecColors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                JudicialShimmerBox(modifier = Modifier.size(12.dp), cornerRadius = 6.dp)
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = RoyalBlue
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                JudicialShimmerBox(modifier = Modifier.weight(1f).height(46.dp), cornerRadius = 12.dp)
                JudicialShimmerBox(modifier = Modifier.weight(1f).height(46.dp), cornerRadius = 12.dp)
            }
            JudicialShimmerBox(modifier = Modifier.fillMaxWidth(0.7f).height(14.dp), cornerRadius = 7.dp)
        }
    }
}

@Composable
fun CaseListShimmerSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(4) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, LocalECourtsColors.current.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        JudicialShimmerBox(modifier = Modifier.width(120.dp).height(14.dp), cornerRadius = 6.dp)
                        JudicialShimmerBox(modifier = Modifier.width(64.dp).height(18.dp), cornerRadius = 8.dp)
                    }
                    JudicialShimmerBox(modifier = Modifier.fillMaxWidth(0.85f).height(18.dp), cornerRadius = 6.dp)
                    JudicialShimmerBox(modifier = Modifier.fillMaxWidth(0.60f).height(13.dp), cornerRadius = 6.dp)
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// MAJOR RELEASE 4.0.0 — "WHAT'S NEW" WELCOME SHEET
// ═══════════════════════════════════════════════════════════════════════════════

@Composable
fun WhatsNewV2Dialog(
    onDismiss: () -> Unit,
    onOpenTool: (DrawerDestination) -> Unit
) {
    val highlights = remember {
        listOf(
            "Full-Screen AI Chat Mode + In-Chat Search & Filters" to "Expand AI Chat edge-to-edge with 1 tap to read long legal drafts & court orders comfortably, complete with an in-chat search bar, AI/User/Cases filters, match jumping, and full composer controls (Attach, Voice, Prompt, Quick Actions).",
            "Animated AI Judge Command Center" to "Interactive layered AI Judge mascot with 8 live event-driven states (Idle, Greeting, Listening, Searching, Thinking, Responding, Success, Error), blinking cyan eyes, rotating neural rings, and swinging scales of justice.",
            "Custom JavaScript Scripts, Dynamic UI Buttons & Screen Inspector" to "Run sandboxed custom JS inside App Scripts, inject custom action buttons onto any screen, read & select structured screen data (CNRs, cause lists, case history), and configure automatic text/regex/field/timer triggers.",
            "Complete Gemini Brain + Persistent Adaptive Memory" to "Adaptive advocate memory bank, switchable AI personas, inline legal document studio with DOCX/PDF export, and smart saved-cases-first resolution.",
            "Stability & Bug-Fix Hardening Pass" to "Improved alarm reliability, WebView/JS lifecycle safety, parser resilience, and zero-overlap layouts across all phone & tablet screens."
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(RoyalBlue, DeepJudicialNavy))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.NewReleases,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(30.dp)
                )
            }
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "eCourts AI v4.0.0",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Full-Screen AI Command Center & Scripts Major Release",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                highlights.forEach { (title, desc) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LocalECourtsColors.current.iceSurface.copy(alpha = 0.65f),
                        border = BorderStroke(0.8.dp, LocalECourtsColors.current.cardBorderSoft),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "• $title",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepJudicialNavy,
                    contentColor = PureWhite
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Explore v4.0", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Button(
                onClick = {
                    onDismiss()
                    onOpenTool(DrawerDestination.APP_SCRIPTS)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricBlue,
                    contentColor = DeepJudicialNavy
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Try Scripts", fontWeight = FontWeight.Bold)
            }
        }
    )
}
