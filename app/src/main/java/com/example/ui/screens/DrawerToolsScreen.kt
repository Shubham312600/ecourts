package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CourtComplexInfo
import com.example.data.CourtTier
import com.example.data.DrawerDestination
import com.example.data.IndianCourtDirectory
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.ui.components.CourtDropdownSelector
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonDocket
import com.example.ui.theme.JudicialNavy
import com.example.ui.theme.JudicialNavyLight
import com.example.ui.theme.OnJudicialNavy

@Composable
fun ECourtsDrawerSheet(
    userEmail: String?,
    userName: String?,
    activeDestination: DrawerDestination?,
    onSelectDestination: (DrawerDestination) -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.width(300.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
        ) {
            // Branded eCourts AI Banner (inspired by Screenshot 5, elevated to Modern Legal-Tech)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(JudicialNavy, JudicialNavyLight)))
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(BurnishedGold.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Gavel,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            color = OnJudicialNavy
                        )
                        Text(
                            text = userName?.takeIf { it.isNotBlank() } ?: userEmail ?: "Cloud Synced",
                            style = MaterialTheme.typography.bodySmall,
                            color = BurnishedGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DrawerDestination.entries.forEach { dest ->
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = dest.title,
                                style = MaterialTheme.typography.titleSmall
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = drawerIconFor(dest),
                                contentDescription = dest.title,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        selected = activeDestination == dest,
                        onClick = { onSelectDestination(dest) },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("drawer_item_${dest.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = stringResource(R.string.app_version_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
        }
    }
}

private fun drawerIconFor(dest: DrawerDestination): ImageVector = when (dest) {
    DrawerDestination.IMPORT -> Icons.Filled.CloudDownload
    DrawerDestination.EXPORT -> Icons.Filled.CloudUpload
    DrawerDestination.SETTINGS -> Icons.Filled.Settings
    DrawerDestination.PERSONALIZE -> Icons.Filled.Palette
    DrawerDestination.COURT_COMPLEX_LOCATOR -> Icons.Filled.LocationOn
    DrawerDestination.HELP -> Icons.AutoMirrored.Filled.HelpOutline
    DrawerDestination.PRIVACY_POLICY -> Icons.Filled.Policy
    DrawerDestination.DISCLAIMER -> Icons.Filled.WarningAmber
    DrawerDestination.CONTACT_US -> Icons.Filled.Email
    DrawerDestination.MORE -> Icons.Filled.MoreHoriz
}

@Composable
fun DrawerToolScreen(
    destination: DrawerDestination,
    preferences: UserPreferences,
    savedCasesCount: Int,
    locatorQuery: String,
    userEmail: String?,
    onBack: () -> Unit,
    onLocatorQueryChange: (String) -> Unit,
    onSavePreferences: (UserPreferences) -> Unit,
    onLaunchImport: () -> Unit,
    onLaunchExport: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("drawer_tool_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Text(
                text = destination.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when (destination) {
            DrawerDestination.IMPORT -> ImportToolContent(onLaunchImport = onLaunchImport)
            DrawerDestination.EXPORT -> ExportToolContent(
                savedCasesCount = savedCasesCount,
                onLaunchExport = onLaunchExport
            )
            DrawerDestination.SETTINGS -> SettingsToolContent(
                preferences = preferences,
                userEmail = userEmail,
                onSavePreferences = onSavePreferences,
                onSignOut = onSignOut
            )
            DrawerDestination.PERSONALIZE -> PersonalizeToolContent(
                preferences = preferences,
                onSavePreferences = onSavePreferences
            )
            DrawerDestination.COURT_COMPLEX_LOCATOR -> CourtLocatorContent(
                query = locatorQuery,
                onQueryChange = onLocatorQueryChange
            )
            DrawerDestination.HELP -> InfoCardContent(
                title = "How to Command eCourts AI",
                paragraphs = listOf(
                    "eCourts AI replaces the traditional static home screen with a full-app AI Command Center powered by Gemini via Firebase AI Logic.",
                    "Try saying or typing commands such as: \"Switch to High Court\", \"Check today's civil cause list for Delhi Tis Hazari\", \"Search case status by party name Sharma\", \"Add case CS/501/2026 for 2026-12-15\", or \"Locate Bombay High Court\".",
                    "Tap any executed action card inside the chat stream to jump directly to the updated screen, or use the bottom navigation tabs manually anytime."
                )
            )
            DrawerDestination.PRIVACY_POLICY -> InfoCardContent(
                title = "Privacy Policy",
                paragraphs = listOf(
                    "Authentication: eCourts AI uses Google Sign-In through Android Credential Manager and Firebase Authentication to protect your personal case docket.",
                    "Cloud Storage: Your saved cases, hearing dates, notes, and preferences are stored privately in Firebase Firestore isolated strictly to your authenticated account ID.",
                    "AI Processing: Prompts sent in the AI Command Center are processed via Firebase AI Logic (protected by Firebase App Check) solely to interpret and execute your in-app requests."
                )
            )
            DrawerDestination.DISCLAIMER -> InfoCardContent(
                title = "Legal Disclaimer",
                paragraphs = listOf(
                    "eCourts AI is an independent legal productivity and case-tracking companion application and is not affiliated with, endorsed by, or officially operated by the eCommittee, Supreme Court of India, or any government judiciary body.",
                    "The built-in court directory provides structured Indian District and High Court references for fast tracking and AI workflow testing. Always verify official court orders, certified copies, and live CAPTCHA-protected status directly on services.ecourts.gov.in or the respective High Court portal."
                )
            )
            DrawerDestination.CONTACT_US -> ContactUsContent()
            DrawerDestination.MORE -> MoreLinksContent()
        }
    }
}

@Composable
private fun ImportToolContent(onLaunchImport: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(32.dp))
                Text("Import Cases Backup (JSON)", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Select a previously exported eCourts AI JSON file from your device using Android's secure document picker. Imported cases are synced straight into your cloud My Cases list.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onLaunchImport,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JudicialNavy,
                        contentColor = OnJudicialNavy
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_json_button")
                ) {
                    Text("Choose JSON File to Import")
                }
            }
        }
    }
}

@Composable
private fun ExportToolContent(savedCasesCount: Int, onLaunchExport: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(32.dp))
                Text("Export My Cases ($savedCasesCount)", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Save a portable JSON backup of all $savedCasesCount cloud-synced case(s) to your device storage or Drive via Android Storage Access Framework.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onLaunchExport,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JudicialNavy,
                        contentColor = OnJudicialNavy
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_json_button")
                ) {
                    Text("Export Cases to JSON")
                }
            }
        }
    }
}

@Composable
private fun SettingsToolContent(
    preferences: UserPreferences,
    userEmail: String?,
    onSavePreferences: (UserPreferences) -> Unit,
    onSignOut: () -> Unit
) {
    var voiceAutoSend by remember(preferences) { mutableStateOf(preferences.voiceAutoSend) }
    var themeMode by remember(preferences) { mutableStateOf(preferences.themeEnum) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("AI Voice & Interface", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-send voice commands", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Execute spoken commands immediately after dictation finishes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = voiceAutoSend,
                        onCheckedChange = { checked ->
                            voiceAutoSend = checked
                            onSavePreferences(preferences.copy(voiceAutoSend = checked))
                        }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text("App Theme", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = themeMode == mode
                        OutlinedButton(
                            onClick = {
                                themeMode = mode
                                onSavePreferences(preferences.copy(themeMode = mode.name))
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) JudicialNavy else androidx.compose.ui.graphics.Color.Transparent,
                                contentColor = if (selected) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }, maxLines = 1)
                        }
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Signed-in Account", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = userEmail ?: "Google Account Connected",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonDocket),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_sign_out_button")
                ) {
                    Icon(Icons.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
private fun PersonalizeToolContent(
    preferences: UserPreferences,
    onSavePreferences: (UserPreferences) -> Unit
) {
    var tier by remember(preferences) { mutableStateOf(preferences.tierEnum) }
    var state by remember(preferences) {
        mutableStateOf(preferences.defaultState?.takeIf { it.isNotBlank() } ?: IndianCourtDirectory.statesForTier(tier).first())
    }
    var district by remember(preferences) {
        mutableStateOf(preferences.defaultDistrict?.takeIf { it.isNotBlank() } ?: IndianCourtDirectory.districtsFor(tier, state).firstOrNull().orEmpty())
    }
    var complex by remember(preferences) {
        mutableStateOf(preferences.defaultCourtComplex?.takeIf { it.isNotBlank() } ?: IndianCourtDirectory.complexesFor(tier, state, district).firstOrNull()?.name.orEmpty())
    }

    val states = IndianCourtDirectory.statesForTier(tier)
    val districts = IndianCourtDirectory.districtsFor(tier, state)
    val complexes = IndianCourtDirectory.complexesFor(tier, state, district).map { it.name }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Default Court Jurisdiction", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CourtTier.entries.forEach { t ->
                        val active = t == tier
                        OutlinedButton(
                            onClick = {
                                tier = t
                                state = IndianCourtDirectory.statesForTier(t).first()
                                district = IndianCourtDirectory.districtsFor(t, state).firstOrNull().orEmpty()
                                complex = IndianCourtDirectory.complexesFor(t, state, district).firstOrNull()?.name.orEmpty()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) JudicialNavy else androidx.compose.ui.graphics.Color.Transparent,
                                contentColor = if (active) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(t.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                CourtDropdownSelector(
                    label = if (tier == CourtTier.HIGH_COURT) "Default High Court" else "Default State",
                    selectedValue = state,
                    options = states,
                    onSelect = { s ->
                        state = s
                        district = IndianCourtDirectory.districtsFor(tier, s).firstOrNull().orEmpty()
                        complex = IndianCourtDirectory.complexesFor(tier, s, district).firstOrNull()?.name.orEmpty()
                    }
                )
                CourtDropdownSelector(
                    label = if (tier == CourtTier.HIGH_COURT) "Default Bench" else "Default District",
                    selectedValue = district,
                    options = districts,
                    onSelect = { d ->
                        district = d
                        complex = IndianCourtDirectory.complexesFor(tier, state, d).firstOrNull()?.name.orEmpty()
                    }
                )
                CourtDropdownSelector(
                    label = "Default Court Complex",
                    selectedValue = complex,
                    options = complexes,
                    onSelect = { complex = it }
                )

                Button(
                    onClick = {
                        onSavePreferences(
                            preferences.copy(
                                defaultCourtTier = tier.name,
                                defaultState = state,
                                defaultDistrict = district,
                                defaultCourtComplex = complex
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JudicialNavy,
                        contentColor = OnJudicialNavy
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_personalize_button")
                ) {
                    Text("Save Default Jurisdiction")
                }
            }
        }
    }
}

@Composable
private fun CourtLocatorContent(
    query: String,
    onQueryChange: (String) -> Unit
) {
    val context = LocalContext.current
    val results = remember(query) { IndianCourtDirectory.locateComplexes(query = query) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search court complex, city, or High Court…") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("locator_search_input")
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(results, key = { "${it.state}_${it.name}" }) { complex ->
                CourtComplexCard(
                    complex = complex,
                    onNavigate = {
                        val geoUri = Uri.parse("geo:${complex.latitude},${complex.longitude}?q=${Uri.encode(complex.name + ", " + complex.address)}")
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CourtComplexCard(
    complex: CourtComplexInfo,
    onNavigate: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = complex.courtTier.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${complex.courtHalls.size} Court Halls",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(text = complex.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(text = complex.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(
                onClick = onNavigate,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Filled.Navigation, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Navigate in Maps")
            }
        }
    }
}

@Composable
private fun InfoCardContent(title: String, paragraphs: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = BurnishedGold)
                    Text(text = title, style = MaterialTheme.typography.titleLarge)
                }
                paragraphs.forEach { para ->
                    Text(
                        text = para,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactUsContent() {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Support & Feedback", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Have suggestions for new court complexes, AI commands, or docket tools? Reach out anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:support@ecourtsai.app")
                            putExtra(Intent.EXTRA_SUBJECT, "eCourts AI Feedback")
                        }
                        runCatching { context.startActivity(intent) }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JudicialNavy,
                        contentColor = OnJudicialNavy
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Email, contentDescription = null, tint = BurnishedGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Email Support")
                }
            }
        }
    }
}

@Composable
private fun MoreLinksContent() {
    val context = LocalContext.current
    val portals = listOf(
        "Official eCourts District Portal" to "https://services.ecourts.gov.in/ecourtindia_v6/",
        "Official High Court Services" to "https://hcservices.ecourts.gov.in/hcservices/",
        "Supreme Court of India" to "https://www.sci.gov.in/",
        "National Judicial Data Grid (NJDG)" to "https://njdg.ecourts.gov.in/"
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(portals) { (label, url) ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = url,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = "Open $label",
                        tint = BurnishedGold
                    )
                }
            }
        }
    }
}
