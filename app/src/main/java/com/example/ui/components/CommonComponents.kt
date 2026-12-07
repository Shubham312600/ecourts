package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shield
import com.example.data.VehicleTab
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.alarm.ReminderAlarmScheduler
import com.example.data.AppTab
import com.example.data.CalendarReminder
import com.example.data.CaseStatus
import com.example.data.CourtTier
import com.example.data.GroupedCourtItem
import com.example.data.IndianCourtDirectory
import com.example.data.SavedCase
import com.example.data.formatReminderTime12h
import com.example.data.normalizeReminderTime24h
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.JudicialNavy
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.OnJudicialNavy
import java.time.LocalDate
import java.time.format.DateTimeFormatter

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.DeepJudicialNavy
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedDeep
import com.example.ui.theme.IceBlue
import com.example.ui.theme.PremiumNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TurquoiseAccent

@Composable
fun ECourtsTopBar(
    courtTier: CourtTier,
    onOpenDrawer: () -> Unit,
    onSelectCourtTier: (CourtTier) -> Unit,
    onAddCaseClick: () -> Unit,
    onAddReminderClick: () -> Unit = {},
    onSyncClick: () -> Unit,
    onSignOutClick: () -> Unit,
    showCourtTierSelector: Boolean = true,
    showBrandBanner: Boolean = true,
    brandTitle: String = "eCourts",
    brandSubtitle: String = "Justice For All"
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(DeepJudicialNavy, PremiumNavy, Color(0xFF0A2E75))
                )
            )
    ) {
        // Architectural Supreme Court dome & flowing cyan wave backdrop
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // Subtle radiant royal-blue sky glow on top-right behind dome
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricBlue.copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(w * 0.80f, h * 0.56f),
                    radius = w * 0.42f
                ),
                radius = w * 0.42f,
                center = Offset(w * 0.80f, h * 0.56f)
            )
            if (showBrandBanner) {
                val domeW = w * 0.48f
                val domeH = (h * 0.56f).coerceAtMost(96.dp.toPx())
                drawCourtDomeArchitecture(
                    originX = w - domeW * 0.94f,
                    baseY = h - 9.dp.toPx(),
                    archWidth = domeW,
                    archHeight = domeH,
                    primaryColor = Color(0xFF42A5F5).copy(alpha = 0.34f),
                    accentColor = Color(0xFFB5E4FF).copy(alpha = 0.52f),
                    windowColor = DeepJudicialNavy.copy(alpha = 0.65f)
                )
                drawHeaderCyanWave(w, h)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            if (showCourtTierSelector) {
                // Row 1: Hamburger | DISTRICT COURT / HIGH COURT cyan segmented switcher | Overflow menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("drawer_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "Open Navigation Drawer",
                            tint = PureWhite
                        )
                    }

                    // Glowing cyan-bordered segmented capsule matching reference screenshots
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFF0A2054).copy(alpha = 0.88f))
                            .border(1.2.dp, CyanHighlight.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                            .padding(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            CourtTier.entries.forEach { tier ->
                                val selected = tier == courtTier
                                val pillTextColor by animateColorAsState(
                                    targetValue = if (selected) DeepJudicialNavy else PureWhite.copy(alpha = 0.92f),
                                    animationSpec = tween(220),
                                    label = "tier_text_color"
                                )
                                val pillAlpha by animateFloatAsState(
                                    targetValue = if (selected) 1f else 0f,
                                    animationSpec = tween(240),
                                    label = "tier_bg_alpha"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .pressSpringScale(0.95f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color(0xFF00E5F5).copy(alpha = pillAlpha),
                                                    ElectricBlue.copy(alpha = pillAlpha)
                                                )
                                            )
                                        )
                                        .clickable { onSelectCourtTier(tier) }
                                        .padding(vertical = 8.dp, horizontal = 6.dp)
                                        .testTag("tier_${tier.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tier.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = pillTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    TopBarOverflowMenu(
                        menuExpanded = menuExpanded,
                        onExpandChange = { menuExpanded = it },
                        onAddCaseClick = onAddCaseClick,
                        onAddReminderClick = onAddReminderClick,
                        onSyncClick = onSyncClick,
                        onSignOutClick = onSignOutClick
                    )
                }

                if (showBrandBanner) {
                    // Row 2: Judicial Golden Crest | eCourts / Justice For All
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        JudicialGoldenCrest(size = 44.dp)
                        Box(
                            modifier = Modifier
                                .width(1.2.dp)
                                .height(36.dp)
                                .background(PureWhite.copy(alpha = 0.55f))
                        )
                        Column {
                            Text(
                                text = brandTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = brandSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = PureWhite.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                // Single-band Judicial Brand Header (Matches My Cases, Import, Export, Settings, Personalize)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("drawer_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Open Navigation Drawer",
                                tint = PureWhite
                            )
                        }
                        JudicialGoldenCrest(size = 42.dp)
                        Box(
                            modifier = Modifier
                                .width(1.2.dp)
                                .height(34.dp)
                                .background(PureWhite.copy(alpha = 0.55f))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = brandTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = brandSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    TopBarOverflowMenu(
                        menuExpanded = menuExpanded,
                        onExpandChange = { menuExpanded = it },
                        onAddCaseClick = onAddCaseClick,
                        onAddReminderClick = onAddReminderClick,
                        onSyncClick = onSyncClick,
                        onSignOutClick = onSignOutClick
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBarOverflowMenu(
    menuExpanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onAddCaseClick: () -> Unit,
    onAddReminderClick: () -> Unit,
    onSyncClick: () -> Unit,
    onSignOutClick: () -> Unit
) {
    Box {
        IconButton(
            onClick = { onExpandChange(true) },
            modifier = Modifier
                .size(44.dp)
                .testTag("topbar_more_button")
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "More Options",
                tint = PureWhite
            )
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { onExpandChange(false) }
        ) {
            DropdownMenuItem(
                text = { Text("Add New Case") },
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                onClick = {
                    onExpandChange(false)
                    onAddCaseClick()
                }
            )
            DropdownMenuItem(
                text = { Text("Add Reminder") },
                leadingIcon = { Icon(Icons.Filled.AlarmAdd, contentDescription = null, tint = RoyalBlue) },
                onClick = {
                    onExpandChange(false)
                    onAddReminderClick()
                },
                modifier = Modifier.testTag("topbar_add_reminder_item")
            )
            DropdownMenuItem(
                text = { Text("Sync Cloud Cases") },
                leadingIcon = { Icon(Icons.Filled.Sync, contentDescription = null) },
                onClick = {
                    onExpandChange(false)
                    onSyncClick()
                }
            )
            DropdownMenuItem(
                text = { Text("Sign Out") },
                leadingIcon = { Icon(Icons.Filled.Logout, contentDescription = null) },
                onClick = {
                    onExpandChange(false)
                    onSignOutClick()
                }
            )
        }
    }
}

@Composable
fun ECourtsBottomBar(
    activeTab: AppTab,
    savedCasesCount: Int,
    onSelectTab: (AppTab) -> Unit,
    visibleTabs: List<AppTab> = AppTab.entries,
    onSwitchToVehicleInfo: (() -> Unit)? = null
) {
    val ecColors = LocalECourtsColors.current
    val tabsToShow = visibleTabs.ifEmpty { listOf(AppTab.AI) }
    val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)

    Surface(
        shape = shape,
        color = ecColors.bottomBarSurface,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, ecColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(68.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabsToShow.forEachIndexed { index, tab ->
                val selected = tab == activeTab
                val icon = when (tab) {
                    AppTab.AI -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                    AppTab.CASE_STATUS -> if (selected) Icons.Filled.Balance else Icons.Outlined.Balance
                    AppTab.CAUSE_LIST -> if (selected) Icons.Filled.FactCheck else Icons.Outlined.FactCheck
                    AppTab.MY_CASES -> if (selected) Icons.Filled.BusinessCenter else Icons.Outlined.BusinessCenter
                }
                val activeColor = if (ecColors.isDark) CyanHighlight else RoyalBlue
                val inactiveColor = if (ecColors.isDark) Color(0xFF9FB4D1) else DeepJudicialNavy
                val animatedTint by animateColorAsState(
                    targetValue = if (selected) activeColor else inactiveColor,
                    animationSpec = tween(220),
                    label = "nav_tint_${tab.name}"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.15f else 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "nav_icon_scale_${tab.name}"
                )
                val iconLiftPx by animateFloatAsState(
                    targetValue = if (selected) -3.5f else 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "nav_icon_lift_${tab.name}"
                )
                val indicatorFraction by animateFloatAsState(
                    targetValue = if (selected) 0.72f else 0f,
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "nav_indicator_width_${tab.name}"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pressSpringScale(0.92f)
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                        .background(
                            if (selected) {
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ecColors.bottomBarActivePill,
                                        ecColors.bottomBarActivePill.copy(alpha = 0.45f)
                                    )
                                )
                            } else {
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .clickable { onSelectTab(tab) }
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier.graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                                translationY = iconLiftPx
                            }
                        ) {
                            if (tab == AppTab.MY_CASES && savedCasesCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge(
                                            containerColor = CyanHighlight,
                                            contentColor = DeepJudicialNavy
                                        ) {
                                            Text(
                                                text = if (savedCasesCount > 99) "99+" else savedCasesCount.toString(),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.label,
                                        tint = animatedTint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = animatedTint,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (tab == AppTab.AI) "AI" else tab.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = animatedTint
                        )
                    }

                    // Smoothly expanding active bottom royal-blue / cyan indicator bar
                    if (indicatorFraction > 0.02f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(indicatorFraction)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(RoyalBlue, CyanHighlight)
                                    )
                                )
                        )
                    }
                }

                // Hairline divider between tabs matching reference screenshots
                if (index < tabsToShow.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(0.75.dp)
                            .height(28.dp)
                            .background(ecColors.cardBorder.copy(alpha = 0.7f))
                    )
                }
            }

            // One-tap switcher to Vehicle Info Hub right on the bottom bar
            if (onSwitchToVehicleInfo != null) {
                Box(
                    modifier = Modifier
                        .width(0.75.dp)
                        .height(28.dp)
                        .background(ecColors.cardBorder.copy(alpha = 0.7f))
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 5.dp, vertical = 8.dp)
                        .height(52.dp)
                        .widthIn(min = 58.dp)
                        .pressSpringScale(0.92f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF1F54DD), Color(0xFF11359E))
                            )
                        )
                        .clickable(onClick = onSwitchToVehicleInfo)
                        .padding(horizontal = 6.dp)
                        .testTag("nav_switch_to_vehicle_info"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DirectionsCar,
                            contentDescription = "Switch to eVehicle",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "eVehicle",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VehicleInfoBottomBar(
    activeTab: VehicleTab,
    garageCount: Int,
    onSelectTab: (VehicleTab) -> Unit,
    onSwitchToECourts: () -> Unit,
    onOpenDualAiChat: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    val mobilityBlue = Color(0xFF1F54DD)

    Surface(
        shape = shape,
        color = ecColors.bottomBarSurface,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, ecColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(68.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val mainVehicleTabs = listOf(
                VehicleTab.HOME,
                VehicleTab.INSURANCE,
                VehicleTab.MY_GARAGE,
                VehicleTab.SERVICES
            )
            mainVehicleTabs.forEach { tab ->
                val selected = tab == activeTab
                val icon = when (tab) {
                    VehicleTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                    VehicleTab.INSURANCE -> if (selected) Icons.Filled.Shield else Icons.Outlined.Shield
                    VehicleTab.MY_GARAGE -> if (selected) Icons.Filled.DirectionsCar else Icons.Outlined.DirectionsCar
                    VehicleTab.SERVICES -> if (selected) Icons.Filled.GridView else Icons.Outlined.GridView
                    VehicleTab.AI -> Icons.Filled.AutoAwesome
                }
                val tint = if (selected) {
                    if (ecColors.isDark) CyanHighlight else mobilityBlue
                } else {
                    if (ecColors.isDark) Color(0xFF9FB4D1) else DeepJudicialNavy
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pressSpringScale(0.92f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) mobilityBlue.copy(alpha = if (ecColors.isDark) 0.25f else 0.11f)
                            else Color.Transparent
                        )
                        .clickable { onSelectTab(tab) }
                        .testTag("vehicle_nav_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (tab == VehicleTab.MY_GARAGE && garageCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = mobilityBlue,
                                        contentColor = Color.White
                                    ) {
                                        Text(
                                            text = garageCount.toString(),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            ) {
                                Icon(icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(22.dp))
                            }
                        } else {
                            Icon(icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (tab == VehicleTab.MY_GARAGE) "Garage" else tab.label,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = tint
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(0.75.dp)
                    .height(28.dp)
                    .background(ecColors.cardBorder.copy(alpha = 0.7f))
            )

            // Dedicated Independent eVehicle AI Agent button
            val isVehicleAiSelected = activeTab == VehicleTab.AI
            Box(
                modifier = Modifier
                    .padding(start = 3.dp, end = 3.dp, top = 8.dp, bottom = 8.dp)
                    .height(52.dp)
                    .widthIn(min = 44.dp)
                    .pressSpringScale(0.92f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        if (isVehicleAiSelected) {
                            Brush.verticalGradient(colors = listOf(Color(0xFF0D6E96), Color(0xFF1646C2)))
                        } else {
                            Brush.verticalGradient(colors = listOf(ecColors.bottomBarActivePill, ecColors.bottomBarActivePill))
                        }
                    )
                    .clickable(onClick = onOpenDualAiChat)
                    .padding(horizontal = 6.dp)
                    .testTag("vehicle_nav_open_ai"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Open eVehicle AI",
                        tint = if (isVehicleAiSelected) Color.White else if (ecColors.isDark) CyanHighlight else RoyalBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "AI",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isVehicleAiSelected) Color.White else if (ecColors.isDark) CyanHighlight else RoyalBlue
                    )
                }
            }

            // One-tap return toggle to eCourts workspace
            Box(
                modifier = Modifier
                    .padding(end = 4.dp, top = 8.dp, bottom = 8.dp)
                    .height(52.dp)
                    .widthIn(min = 56.dp)
                    .pressSpringScale(0.92f)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(DeepJudicialNavy, RoyalBlue)
                        )
                    )
                    .clickable(onClick = onSwitchToECourts)
                    .padding(horizontal = 6.dp)
                    .testTag("nav_switch_to_ecourts"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Balance,
                        contentDescription = "Switch to eCourts",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "eCourts",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun ECourtsNavigationRail(
    activeTab: AppTab,
    savedCasesCount: Int,
    onSelectTab: (AppTab) -> Unit,
    visibleTabs: List<AppTab> = AppTab.entries,
    onToggleWorkspace: (() -> Unit)? = null,
    isVehicleWorkspace: Boolean = false
) {
    val ecColors = LocalECourtsColors.current
    val tabsToShow = visibleTabs.ifEmpty { listOf(AppTab.AI) }

    NavigationRail(
        containerColor = ecColors.bottomBarSurface
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        tabsToShow.forEach { tab ->
            val selected = !isVehicleWorkspace && tab == activeTab
            val icon = when (tab) {
                AppTab.AI -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                AppTab.CASE_STATUS -> if (selected) Icons.Filled.Balance else Icons.Outlined.Balance
                AppTab.CAUSE_LIST -> if (selected) Icons.Filled.FactCheck else Icons.Outlined.FactCheck
                AppTab.MY_CASES -> if (selected) Icons.Filled.BusinessCenter else Icons.Outlined.BusinessCenter
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    if (tab == AppTab.MY_CASES && savedCasesCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(
                                    containerColor = ecColors.cyanAccent,
                                    contentColor = ecColors.onCyanAccent
                                ) {
                                    Text(savedCasesCount.toString(), fontWeight = FontWeight.Bold)
                                }
                            }
                        ) {
                            Icon(icon, contentDescription = tab.label)
                        }
                    } else {
                        Icon(icon, contentDescription = tab.label)
                    }
                },
                label = { Text(if (tab == AppTab.AI) "AI" else tab.label) }
            )
        }
        if (onToggleWorkspace != null) {
            Spacer(modifier = Modifier.height(10.dp))
            NavigationRailItem(
                selected = isVehicleWorkspace,
                onClick = onToggleWorkspace,
                icon = { Icon(Icons.Filled.DirectionsCar, contentDescription = "eVehicle") },
                label = { Text("eVehicle") }
            )
        }
    }
}

@Composable
fun ECourtsFieldLabel(
    label: String,
    required: Boolean = false,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingIconTint: Color = DeepJudicialNavy
) {
    val ecColors = LocalECourtsColors.current
    val annotated = buildAnnotatedString {
        append(label)
        if (required) {
            withStyle(SpanStyle(color = ecColors.requiredAsterisk, fontWeight = FontWeight.Bold)) {
                append("*")
            }
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (ecColors.isDark) CyanHighlight else leadingIconTint,
                modifier = Modifier.size(19.dp)
            )
        }
        Text(
            text = annotated,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
        )
    }
}

@Composable
fun SearchableDropdownField(
    label: String,
    selectedValue: String,
    placeholder: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    alwaysSearchable: Boolean = true,
    showInlineLabel: Boolean = true,
    leadingLabelIcon: ImageVector? = null,
    isLoading: Boolean = false,
    emptyStatusMessage: String? = null,
    onRetryEmpty: (() -> Unit)? = null,
    testTagName: String = "searchable_dropdown"
) {
    val ecColors = LocalECourtsColors.current
    var expanded by remember { mutableStateOf(false) }
    var showEmptyDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showInlineLabel) {
            ECourtsFieldLabel(
                label = label,
                required = required,
                leadingIcon = leadingLabelIcon
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ecColors.fieldFill,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isLoading) {
                    if (options.isNotEmpty()) {
                        searchQuery = ""
                        expanded = true
                    } else {
                        showEmptyDialog = true
                    }
                }
                .testTag(testTagName)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        isLoading -> "Syncing live…"
                        selectedValue.isNotBlank() -> selectedValue
                        else -> placeholder
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (selectedValue.isBlank() || isLoading) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Select $label",
                        tint = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy
                    )
                }
            }
        }
    }

    if (expanded) {
        val filteredOptions = remember(options, searchQuery) {
            val q = searchQuery.trim()
            if (q.isEmpty()) options
            else options.filter { it.contains(q, ignoreCase = true) }
        }

        AlertDialog(
            onDismissRequest = { expanded = false },
            title = {
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${filteredOptions.size} of ${options.size} available",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (alwaysSearchable || options.size > 4) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${testTagName}_search_input")
                        )
                    }

                    if (filteredOptions.isEmpty()) {
                        Text(
                            text = "No matching entries found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                        ) {
                            itemsIndexed(filteredOptions, key = { idx, opt -> "${idx}_$opt" }) { _, option ->
                                val isSelected = option.equals(selectedValue, ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                            else Color.Transparent
                                        )
                                        .clickable {
                                            expanded = false
                                            onSelect(option)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = option,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { expanded = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showEmptyDialog) {
        AlertDialog(
            onDismissRequest = { showEmptyDialog = false },
            title = { Text(text = label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = emptyStatusMessage
                        ?: "No live options loaded yet from official eCourts servers. Select the parent field first or tap Retry Live Sync.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                if (onRetryEmpty != null) {
                    TextButton(
                        onClick = {
                            showEmptyDialog = false
                            onRetryEmpty()
                        }
                    ) {
                        Text("Retry Live Sync")
                    }
                } else {
                    TextButton(onClick = { showEmptyDialog = false }) {
                        Text("OK")
                    }
                }
            },
            dismissButton = {
                if (onRetryEmpty != null) {
                    TextButton(onClick = { showEmptyDialog = false }) {
                        Text("Close")
                    }
                }
            }
        )
    }
}

@Composable
fun GroupedCourtDropdownField(
    label: String,
    selectedValue: String,
    placeholder: String,
    items: List<GroupedCourtItem>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = true,
    leadingLabelIcon: ImageVector? = null,
    isLoading: Boolean = false,
    emptyStatusMessage: String? = null,
    onRetryEmpty: (() -> Unit)? = null,
    testTagName: String = "grouped_court_dropdown"
) {
    val ecColors = LocalECourtsColors.current
    var expanded by remember { mutableStateOf(false) }
    var showEmptyDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxWidth()) {
        ECourtsFieldLabel(
            label = label,
            required = required,
            leadingIcon = leadingLabelIcon
        )
        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ecColors.fieldFill,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isLoading) {
                    if (items.isNotEmpty()) {
                        searchQuery = ""
                        expanded = true
                    } else {
                        showEmptyDialog = true
                    }
                }
                .testTag(testTagName)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        isLoading -> "Syncing live judge roster…"
                        selectedValue.isNotBlank() -> selectedValue
                        else -> placeholder
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (selectedValue.isBlank() || isLoading) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Select $label",
                        tint = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy
                    )
                }
            }
        }
    }

    if (expanded) {
        val filteredItems = remember(items, searchQuery) {
            val q = searchQuery.trim()
            if (q.isEmpty()) items
            else {
                val out = mutableListOf<GroupedCourtItem>()
                var pendingHeader: GroupedCourtItem? = null
                for (entry in items) {
                    if (entry.isHeader) {
                        pendingHeader = entry
                    } else if (entry.label.contains(q, ignoreCase = true)) {
                        if (pendingHeader != null) {
                            out.add(pendingHeader)
                            pendingHeader = null
                        }
                        out.add(entry)
                    }
                }
                out
            }
        }

        val selectableCount = filteredItems.count { !it.isHeader }

        AlertDialog(
            onDismissRequest = { expanded = false },
            title = {
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$selectableCount court(s) available",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search court or judge name") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTagName}_search_input")
                    )

                    if (filteredItems.isEmpty()) {
                        Text(
                            text = "No matching courts found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 400.dp)
                        ) {
                            itemsIndexed(filteredItems, key = { idx, item -> "${idx}_${item.isHeader}_${item.code}_${item.label}" }) { _, item ->
                                if (item.isHeader) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    val isSelected = item.label.equals(selectedValue, ignoreCase = true)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                expanded = false
                                                onSelect(item.label)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { expanded = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showEmptyDialog) {
        AlertDialog(
            onDismissRequest = { showEmptyDialog = false },
            title = { Text(text = label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = emptyStatusMessage
                        ?: "No live courts or judges loaded yet. Please select a State, District, and Court Complex first, or tap Retry Live Sync.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                if (onRetryEmpty != null) {
                    TextButton(
                        onClick = {
                            showEmptyDialog = false
                            onRetryEmpty()
                        }
                    ) {
                        Text("Retry Live Sync")
                    }
                } else {
                    TextButton(onClick = { showEmptyDialog = false }) {
                        Text("OK")
                    }
                }
            },
            dismissButton = {
                if (onRetryEmpty != null) {
                    TextButton(onClick = { showEmptyDialog = false }) {
                        Text("Close")
                    }
                }
            }
        )
    }
}

@Composable
fun <T> ECourtsHorizontalRadioRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "radio"
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(value) }
                    .padding(end = 6.dp, top = 4.dp, bottom = 4.dp)
                    .testTag("${testTagPrefix}_${label.lowercase().replace(' ', '_')}")
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = { onSelect(value) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = RoyalBlue,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
fun <T> ECourtsVerticalRadioGroup(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "vradio"
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelect(value) }
                    .padding(vertical = 2.dp)
                    .testTag("${testTagPrefix}_${label.lowercase().replace(' ', '_')}")
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = { onSelect(value) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = RoyalBlue,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
fun ECourtsGoResetRow(
    onGo: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    goLabel: String = "Search",
    resetLabel: String = "Reset",
    isLoading: Boolean = false
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        JudicialGradientButton(
            text = goLabel,
            onClick = onGo,
            enabled = !isLoading,
            isLoading = isLoading,
            leadingIcon = Icons.Filled.Search,
            showDividerAfterLeading = false,
            showTrailingChevron = false,
            height = 48.dp,
            cornerRadius = 24.dp,
            gradientColors = listOf(Color(0xFF0088F5), RoyalBlue, Color(0xFF0746B5)),
            borderColor = CyanHighlight,
            testTagName = "form_go_button",
            modifier = Modifier.weight(1f)
        )
        JudicialGradientButton(
            text = resetLabel,
            onClick = onReset,
            enabled = !isLoading,
            showTrailingChevron = false,
            height = 48.dp,
            cornerRadius = 24.dp,
            gradientColors = listOf(ErrorRed, ErrorRedDeep),
            borderColor = Color(0xFFFF7A85),
            testTagName = "form_reset_button",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun CaptchaPasteSideButton(
    onPasteText: (String) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    testTagName: String = "captcha_paste_button"
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    Surface(
        onClick = {
            if (!enabled) return@Surface
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = clipboard?.primaryClip
            val pasted = clip
                ?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(context)
                ?.toString()
                ?.trim()
                ?.replace(Regex("[\\r\\n]+"), "")
                .orEmpty()
            if (pasted.isNotEmpty()) {
                onPasteText(pasted)
            } else {
                Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
            }
        },
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) {
            RoyalBlue.copy(alpha = if (ecColors.isDark) 0.24f else 0.12f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) RoyalBlue.copy(alpha = 0.45f) else ecColors.cardBorder
        ),
        modifier = modifier
            .height(54.dp)
            .widthIn(min = 64.dp)
            .testTag(testTagName)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.ContentPaste,
                contentDescription = "Paste copied text",
                tint = if (enabled) {
                    if (ecColors.isDark) CyanHighlight else RoyalBlue
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                },
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Paste",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                color = if (enabled) {
                    if (ecColors.isDark) CyanHighlight else RoyalBlue
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                }
            )
        }
    }
}

@Composable
fun LiveCaptchaCard(
    captchaBitmap: Bitmap?,
    captchaInput: String,
    isLoadingCaptcha: Boolean,
    onCaptchaInputChange: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "live_captcha"
) {
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ecColors.iceSurface.copy(alpha = if (ecColors.isDark) 0.72f else 0.78f),
        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.28f)),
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
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = ecColors.orderLinkGreen,
                    modifier = Modifier.size(19.dp)
                )
                ECourtsFieldLabel(label = "Live Govt CAPTCHA Verification", required = true)
            }

            ClearCaptchaDisplaySection(
                captchaBitmap = captchaBitmap,
                isLoading = isLoadingCaptcha,
                loadingMessage = "Loading CAPTCHA…",
                emptyMessage = "Tap refresh to load CAPTCHA",
                onRefreshCaptcha = onRefreshCaptcha,
                refreshEnabled = !isLoadingCaptcha,
                boxHeight = 76.dp,
                testTagPrefix = testTagPrefix
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = captchaInput,
                    onValueChange = { raw -> onCaptchaInputChange(raw.filterNot { it.isWhitespace() }) },
                    placeholder = {
                        Text(
                            text = "Type CAPTCHA",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    ),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            tint = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = if (captchaInput.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = { onCaptchaInputChange("") },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("${testTagPrefix}_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear CAPTCHA",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = ecColors.cardBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_input")
                )

                CaptchaPasteSideButton(
                    onPasteText = { pasted -> onCaptchaInputChange(pasted) },
                    enabled = !isLoadingCaptcha,
                    testTagName = "${testTagPrefix}_paste_button"
                )
            }
        }
    }
}

@Composable
fun CaseQrCodeCanvas(
    payload: String,
    modifier: Modifier = Modifier
) {
    // Deterministic 25x25 Version-2 style QR matrix with authentic finder/alignment/timing patterns
    val matrix = remember(payload) { buildDeterministicQrMatrix(payload, 25) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Canvas(
            modifier = Modifier
                .size(168.dp)
                .padding(12.dp)
        ) {
            val count = matrix.size
            val cellW = size.width / count
            val cellH = size.height / count
            for (r in 0 until count) {
                for (c in 0 until count) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW + 0.5f, cellH + 0.5f)
                        )
                    }
                }
            }
        }
    }
}

private fun buildDeterministicQrMatrix(payload: String, size: Int): Array<BooleanArray> {
    val grid = Array(size) { BooleanArray(size) }
    val reserved = Array(size) { BooleanArray(size) }

    fun placeFinder(top: Int, left: Int) {
        for (r in -1..7) {
            for (c in -1..7) {
                val rr = top + r
                val cc = left + c
                if (rr in 0 until size && cc in 0 until size) {
                    reserved[rr][cc] = true
                    val isBorder = r in 0..6 && c in 0..6 && (r == 0 || r == 6 || c == 0 || c == 6)
                    val isCenter = r in 2..4 && c in 2..4
                    grid[rr][cc] = isBorder || isCenter
                }
            }
        }
    }

    placeFinder(0, 0)
    placeFinder(0, size - 7)
    placeFinder(size - 7, 0)

    // Alignment pattern at (size - 9, size - 9) for 25x25
    val alignTop = size - 9
    val alignLeft = size - 9
    for (r in 0..4) {
        for (c in 0..4) {
            val rr = alignTop + r
            val cc = alignLeft + c
            reserved[rr][cc] = true
            grid[rr][cc] = (r == 0 || r == 4 || c == 0 || c == 4 || (r == 2 && c == 2))
        }
    }

    // Timing patterns
    for (i in 8 until size - 8) {
        reserved[6][i] = true
        grid[6][i] = (i % 2 == 0)
        reserved[i][6] = true
        grid[i][6] = (i % 2 == 0)
    }

    // Deterministic data bits seeded from payload bytes
    val bytes = payload.ifBlank { "ECOURTS" }.toByteArray()
    var state = 0x9E3779B9.toInt()
    for (b in bytes) {
        state = (state * 31) xor (b.toInt() and 0xFF)
    }
    var bitIdx = 0
    for (r in 0 until size) {
        for (c in 0 until size) {
            if (!reserved[r][c]) {
                val b = bytes[bitIdx % bytes.size].toInt()
                val mixed = state xor (r * 73856093) xor (c * 19349663) xor (b * 83492791)
                grid[r][c] = ((mixed ushr (bitIdx % 24)) and 1) == 1
                bitIdx++
            }
        }
    }
    return grid
}

@Composable
fun CourtDropdownSelector(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    emptyStatusMessage: String? = null,
    onRetryEmpty: (() -> Unit)? = null,
    testTagName: String = "dropdown"
) {
    var expanded by remember { mutableStateOf(false) }
    var showEmptyDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val useSearchableDialog = options.size > 6

    val ecColors = LocalECourtsColors.current
    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isLoading) {
                    if (options.isNotEmpty()) {
                        searchQuery = ""
                        expanded = true
                    } else {
                        showEmptyDialog = true
                    }
                }
                .testTag(testTagName)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (ecColors.isDark) CyanHighlight else DeepJudicialNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = when {
                            isLoading -> "Syncing live…"
                            selectedValue.isNotBlank() -> selectedValue
                            else -> label
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLoading || selectedValue.isBlank()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = RoyalBlue
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Select $label",
                        tint = if (ecColors.isDark) CyanHighlight else RoyalBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (!useSearchableDialog) {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.fillMaxWidth(0.75f)
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (option == selectedValue) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(option)
                        }
                    )
                }
            }
        } else if (expanded) {
            val filteredOptions = remember(options, searchQuery) {
                val q = searchQuery.trim()
                if (q.isEmpty()) options
                else options.filter { it.contains(q, ignoreCase = true) }
            }

            AlertDialog(
                onDismissRequest = { expanded = false },
                title = {
                    Column {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${filteredOptions.size} of ${options.size} available",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search ${label.removePrefix("Select ").removePrefix("Default ").trim()}…") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${testTagName}_search_input")
                        )

                        if (filteredOptions.isEmpty()) {
                            Text(
                                text = "No matching entries found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 360.dp)
                            ) {
                                itemsIndexed(filteredOptions, key = { idx, opt -> "${idx}_$opt" }) { _, option ->
                                    val isSelected = option.equals(selectedValue, ignoreCase = true)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                expanded = false
                                                onSelect(option)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = option,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { expanded = false }) {
                        Text("Close")
                    }
                }
            )
        }

        if (showEmptyDialog) {
            AlertDialog(
                onDismissRequest = { showEmptyDialog = false },
                title = { Text(text = label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        text = emptyStatusMessage
                            ?: "No live entries available yet from official eCourts servers. Select the parent State first or tap Retry Live Sync.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    if (onRetryEmpty != null) {
                        TextButton(
                            onClick = {
                                showEmptyDialog = false
                                onRetryEmpty()
                            }
                        ) {
                            Text("Retry Live Sync")
                        }
                    } else {
                        TextButton(onClick = { showEmptyDialog = false }) {
                            Text("OK")
                        }
                    }
                },
                dismissButton = {
                    if (onRetryEmpty != null) {
                        TextButton(onClick = { showEmptyDialog = false }) {
                            Text("Close")
                        }
                    }
                }
            )
        }
    }
}

@Composable
fun AddCaseDialog(
    defaultTier: CourtTier,
    defaultState: String,
    defaultDistrict: String,
    defaultComplex: String,
    liveStates: List<String> = emptyList(),
    liveDistricts: List<String> = emptyList(),
    prefillDateIso: String?,
    onDismiss: () -> Unit,
    onSave: (SavedCase) -> Unit
) {
    val allStates = remember(defaultTier, liveStates) {
        liveStates.ifEmpty { IndianCourtDirectory.fallbackStatesForTier(defaultTier) }
    }
    var selectedState by remember(defaultTier, defaultState, allStates) {
        mutableStateOf(
            defaultState.takeIf { s -> allStates.any { it.equals(s, ignoreCase = true) } }
                ?: allStates.firstOrNull().orEmpty()
        )
    }
    val allDistricts = remember(defaultTier, selectedState, liveDistricts, defaultState) {
        if (selectedState.equals(defaultState, ignoreCase = true) && liveDistricts.isNotEmpty()) {
            liveDistricts
        } else {
            IndianCourtDirectory.fallbackDistrictsFor(defaultTier, selectedState)
        }
    }
    var selectedDistrict by remember(defaultTier, selectedState, defaultDistrict, allDistricts) {
        mutableStateOf(
            defaultDistrict.takeIf { d -> allDistricts.any { it.equals(d, ignoreCase = true) } }
                ?: allDistricts.firstOrNull().orEmpty()
        )
    }
    var courtComplexText by remember(defaultComplex) { mutableStateOf(defaultComplex) }
    var caseNumber by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var cnrNumber by remember { mutableStateOf("") }
    var petitioner by remember { mutableStateOf("") }
    var respondent by remember { mutableStateOf("") }
    var advocate by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf("Arguments") }
    var nextHearingDate by remember { mutableStateOf(prefillDateIso.orEmpty()) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Case to My Cases",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = defaultTier.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                CourtDropdownSelector(
                    label = if (defaultTier == CourtTier.HIGH_COURT) "Select High Court" else "Select State",
                    selectedValue = selectedState,
                    options = allStates,
                    onSelect = { st ->
                        selectedState = st
                        selectedDistrict = IndianCourtDirectory.fallbackDistrictsFor(defaultTier, st).firstOrNull().orEmpty()
                    },
                    testTagName = "add_case_state_dropdown"
                )
                CourtDropdownSelector(
                    label = if (defaultTier == CourtTier.HIGH_COURT) "Select Bench" else "Select District",
                    selectedValue = selectedDistrict,
                    options = allDistricts,
                    onSelect = { selectedDistrict = it },
                    testTagName = "add_case_district_dropdown"
                )
                OutlinedTextField(
                    value = courtComplexText,
                    onValueChange = { courtComplexText = it },
                    label = { Text("Court Complex (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = caseNumber,
                    onValueChange = { caseNumber = it; validationError = null },
                    label = { Text("Case Number * (e.g. BA/2835/2026)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_case_number_input")
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Case Title * (e.g. Petitioner Vs Respondent)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_case_title_input")
                )
                OutlinedTextField(
                    value = cnrNumber,
                    onValueChange = { cnrNumber = it },
                    label = { Text("CNR Number (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nextHearingDate,
                    onValueChange = { nextHearingDate = it },
                    label = { Text("Next Hearing Date (YYYY-MM-DD, blank = Undated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = petitioner,
                        onValueChange = { petitioner = it },
                        label = { Text("Petitioner") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = respondent,
                        onValueChange = { respondent = it },
                        label = { Text("Respondent") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = advocate,
                    onValueChange = { advocate = it },
                    label = { Text("Advocate") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stage,
                    onValueChange = { stage = it },
                    label = { Text("Stage / Purpose") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Case Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (caseNumber.isBlank() || title.isBlank()) {
                        validationError = "Case Number and Case Title are required."
                        return@Button
                    }
                    onSave(
                        SavedCase(
                            caseNumber = caseNumber.trim(),
                            title = title.trim(),
                            courtTier = defaultTier.name,
                            state = selectedState.ifBlank { defaultState.ifBlank { "India" } },
                            district = selectedDistrict.ifBlank { defaultDistrict },
                            status = CaseStatus.PENDING.name,
                            cnrNumber = cnrNumber.trim().takeIf { it.isNotEmpty() },
                            petitioner = petitioner.trim().takeIf { it.isNotEmpty() },
                            respondent = respondent.trim().takeIf { it.isNotEmpty() },
                            advocate = advocate.trim().takeIf { it.isNotEmpty() },
                            courtComplex = courtComplexText.trim().takeIf { it.isNotEmpty() },
                            nextHearingDate = nextHearingDate.trim().takeIf { it.isNotEmpty() },
                            stage = stage.trim().takeIf { it.isNotEmpty() },
                            notes = notes.trim().takeIf { it.isNotEmpty() }
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = JudicialNavy,
                    contentColor = OnJudicialNavy
                ),
                modifier = Modifier.testTag("confirm_add_case_button")
            ) {
                Text("Save Case")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddReminderDialog(
    prefillDateIso: String?,
    existingReminder: CalendarReminder? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, dateIso: String, timeText: String, notes: String?, existingId: String?) -> Unit
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    val today = remember { LocalDate.now() }
    val defaultDate = remember(prefillDateIso, existingReminder) {
        existingReminder?.dateIso
            ?: prefillDateIso?.takeIf { it.isNotBlank() }
            ?: today.format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    var title by remember(existingReminder) { mutableStateOf(existingReminder?.title.orEmpty()) }
    var dateIso by remember(defaultDate) { mutableStateOf(defaultDate) }
    var timeText by remember(existingReminder) { mutableStateOf(existingReminder?.timeText ?: "10:00") }
    var notes by remember(existingReminder) { mutableStateOf(existingReminder?.notes.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val openDatePicker = {
        val parsed = runCatching { LocalDate.parse(dateIso.trim(), DateTimeFormatter.ISO_LOCAL_DATE) }.getOrDefault(today)
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                dateIso = LocalDate.of(year, month + 1, dayOfMonth).format(DateTimeFormatter.ISO_LOCAL_DATE)
                validationError = null
            },
            parsed.year,
            parsed.monthValue - 1,
            parsed.dayOfMonth
        ).show()
    }

    val openTimePicker = {
        val norm = normalizeReminderTime24h(timeText)
        val parts = norm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 10
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                timeText = String.format(java.util.Locale.US, "%02d:%02d", hourOfDay, minute)
                validationError = null
            },
            h,
            m,
            false
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                JudicialCircleIconBadge(
                    icon = Icons.Filled.NotificationsActive,
                    size = 38.dp,
                    iconSize = 20.dp
                )
                Column {
                    Text(
                        text = if (existingReminder != null) "Edit Reminder" else "Add Calendar Reminder",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (ecColors.isDark) PureWhite else DeepJudicialNavy
                    )
                    Text(
                        text = "Schedule a task with completion checkbox",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Reminder Title * (e.g. File Vakalatnama)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_reminder_title_input")
                )

                // Date field + Native Date Picker trigger
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = dateIso,
                        onValueChange = { dateIso = it; validationError = null },
                        label = { Text("Date * (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_reminder_date_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ecColors.iceSurface,
                        border = BorderStroke(1.dp, ecColors.cardBorder),
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = openDatePicker)
                            .testTag("add_reminder_date_picker_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = "Pick Date",
                                tint = RoyalBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Quick date shortcuts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Today" to today,
                        "Tomorrow" to today.plusDays(1),
                        "+7 Days" to today.plusDays(7)
                    ).forEach { (label, d) ->
                        val iso = d.format(DateTimeFormatter.ISO_LOCAL_DATE)
                        val selected = dateIso.trim() == iso
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) RoyalBlue else ecColors.iceSurface,
                            border = BorderStroke(1.dp, if (selected) CyanHighlight else ecColors.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { dateIso = iso; validationError = null }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) PureWhite else if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp)
                            )
                        }
                    }
                }

                // Time field + Native Time Picker trigger
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it; validationError = null },
                        label = { Text("Complete By Time * (${formatReminderTime12h(timeText)})") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_reminder_time_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ecColors.iceSurface,
                        border = BorderStroke(1.dp, ecColors.cardBorder),
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = openTimePicker)
                            .testTag("add_reminder_time_picker_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AccessTime,
                                contentDescription = "Pick Time",
                                tint = RoyalBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Quick time presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "09:30" to "9:30 AM",
                        "11:00" to "11:00 AM",
                        "14:00" to "2:00 PM",
                        "17:00" to "5:00 PM"
                    ).forEach { (val24, label) ->
                        val selected = normalizeReminderTime24h(timeText) == val24
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) DeepJudicialNavy else ecColors.iceSurface,
                            border = BorderStroke(1.dp, if (selected) CyanHighlight else ecColors.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { timeText = val24; validationError = null }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) PureWhite else if (ecColors.isDark) PureWhite else DeepJudicialNavy,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_reminder_notes_input")
                )

                val exactAllowed = remember(context) { ReminderAlarmScheduler.canScheduleExactAlarms(context) }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ecColors.iceSurface,
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VolumeUp,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Rings aloud like an alarm with sound & vibration at ${formatReminderTime12h(timeText)}.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    ReminderAlarmScheduler.triggerTestAlarmNow(
                                        context = context,
                                        title = title.trim().ifBlank { "Test Reminder Alarm" }
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Test Alarm Sound",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RoyalBlue,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (!exactAllowed) {
                                OutlinedButton(
                                    onClick = { ReminderAlarmScheduler.openExactAlarmSettings(context) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 36.dp)
                                ) {
                                    Text(
                                        text = "Enable Exact Alarm",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DeepJudicialNavy,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanDate = dateIso.trim()
                    if (cleanTitle.isBlank()) {
                        validationError = "Please enter a reminder title."
                        return@Button
                    }
                    if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(cleanDate) ||
                        runCatching { LocalDate.parse(cleanDate, DateTimeFormatter.ISO_LOCAL_DATE) }.isFailure
                    ) {
                        validationError = "Date must be in YYYY-MM-DD format."
                        return@Button
                    }
                    onSave(
                        cleanTitle,
                        cleanDate,
                        normalizeReminderTime24h(timeText),
                        notes.trim().takeIf { it.isNotEmpty() },
                        existingReminder?.id
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepJudicialNavy,
                    contentColor = PureWhite
                ),
                modifier = Modifier.testTag("confirm_add_reminder_button")
            ) {
                Text(if (existingReminder != null) "Update Reminder" else "Save Reminder")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
