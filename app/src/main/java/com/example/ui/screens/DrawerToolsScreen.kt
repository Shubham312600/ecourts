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
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CourtTier
import com.example.data.DrawerDestination
import com.example.data.DriveConnectionState
import com.example.data.IndianCourtDirectory
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.drive.CLOUD_DRIVE_API_ENABLE_URL
import com.example.drive.CLOUD_OAUTH_AUDIENCE_URL
import com.example.drive.GOOGLE_CLOUD_PROJECT_ID
import com.example.ui.components.CourtDropdownSelector
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonDocket
import com.example.ui.theme.EmeraldGrant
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
    courtTier: CourtTier,
    selectedState: String,
    selectedDistrict: String,
    liveComplexes: List<String>,
    userEmail: String?,
    activeAiEngineLabel: String,
    hasPersonalGeminiApiKey: Boolean,
    maskedPersonalGeminiApiKey: String,
    isTestingAiConnection: Boolean,
    aiConnectionTestResult: String?,
    driveState: DriveConnectionState,
    onConnectGoogleDrive: () -> Unit,
    onDisconnectGoogleDrive: () -> Unit,
    onPickCaseVaultFolder: () -> Unit,
    onResetCaseVaultFolder: () -> Unit,
    onBack: () -> Unit,
    onLocatorQueryChange: (String) -> Unit,
    onSavePreferences: (UserPreferences) -> Unit,
    onSavePersonalGeminiApiKey: (String) -> Unit,
    onClearPersonalGeminiApiKey: () -> Unit,
    onTestAiConnection: () -> Unit,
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
                activeAiEngineLabel = activeAiEngineLabel,
                hasPersonalGeminiApiKey = hasPersonalGeminiApiKey,
                maskedPersonalGeminiApiKey = maskedPersonalGeminiApiKey,
                isTestingAiConnection = isTestingAiConnection,
                aiConnectionTestResult = aiConnectionTestResult,
                driveState = driveState,
                onConnectGoogleDrive = onConnectGoogleDrive,
                onDisconnectGoogleDrive = onDisconnectGoogleDrive,
                onPickCaseVaultFolder = onPickCaseVaultFolder,
                onResetCaseVaultFolder = onResetCaseVaultFolder,
                onSavePreferences = onSavePreferences,
                onSavePersonalGeminiApiKey = onSavePersonalGeminiApiKey,
                onClearPersonalGeminiApiKey = onClearPersonalGeminiApiKey,
                onTestAiConnection = onTestAiConnection,
                onSignOut = onSignOut
            )
            DrawerDestination.PERSONALIZE -> PersonalizeToolContent(
                preferences = preferences,
                onSavePreferences = onSavePreferences
            )
            DrawerDestination.COURT_COMPLEX_LOCATOR -> CourtLocatorContent(
                query = locatorQuery,
                courtTier = courtTier,
                selectedState = selectedState,
                selectedDistrict = selectedDistrict,
                liveComplexes = liveComplexes,
                onQueryChange = onLocatorQueryChange
            )
            DrawerDestination.HELP -> InfoCardContent(
                title = "How to Command eCourts AI",
                paragraphs = listOf(
                    "eCourts AI connects directly to official Indian Government eCourts servers to synchronize States, Districts, Court Complexes, live Judge rosters, daily Civil & Criminal Cause Lists, Case Status, Case History, and signed PDF orders.",
                    "Use the AI Command Center to say or type commands such as: \"Switch to High Court\", \"Prepare today's civil cause list\", \"Show my cases scheduled for today\", or \"Add a new case\".",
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
                    "Jurisdiction rosters, cause lists, case status records, and court orders are fetched live from official eCourts India portals (services.ecourts.gov.in and hcservices.ecourts.gov.in) on your behalf. Always verify certified copies and final orders directly with the respective Court Registry."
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
    activeAiEngineLabel: String,
    hasPersonalGeminiApiKey: Boolean,
    maskedPersonalGeminiApiKey: String,
    isTestingAiConnection: Boolean,
    aiConnectionTestResult: String?,
    driveState: DriveConnectionState,
    onConnectGoogleDrive: () -> Unit,
    onDisconnectGoogleDrive: () -> Unit,
    onPickCaseVaultFolder: () -> Unit,
    onResetCaseVaultFolder: () -> Unit,
    onSavePreferences: (UserPreferences) -> Unit,
    onSavePersonalGeminiApiKey: (String) -> Unit,
    onClearPersonalGeminiApiKey: () -> Unit,
    onTestAiConnection: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var voiceAutoSend by remember(preferences) { mutableStateOf(preferences.voiceAutoSend) }
    var themeMode by remember(preferences) { mutableStateOf(preferences.themeEnum) }
    var apiKeyDraft by remember { mutableStateOf("") }
    var showKeyText by remember { mutableStateOf(false) }
    var show403Guide by remember(driveState.needsOAuthTestUserFix) {
        mutableStateOf(driveState.needsOAuthTestUserFix)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Google Drive Workspace Setup Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
                1.dp,
                if (driveState.isConnected) EmeraldGrant.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.testTag("settings_google_drive_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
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
                        Icon(
                            imageVector = Icons.Filled.CloudUpload,
                            contentDescription = null,
                            tint = if (driveState.isConnected) EmeraldGrant else BurnishedGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Text("Google Drive Workspace", style = MaterialTheme.typography.titleMedium)
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (driveState.isConnected) EmeraldGrant.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (driveState.isConnected) "Connected" else "Not Connected",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (driveState.isConnected) EmeraldGrant else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = "Store AI-generated Case Details (.docx) and Official Court Order PDFs automatically inside your Google Drive folder '${driveState.rootFolderName} / <Case Title>'. Only files created by eCourts AI are accessed (drive.file scope).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Root Folder: ${driveState.rootFolderName} / <Case Title>",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Account: ${driveState.accountEmail ?: userEmail ?: "Signed-in Google Account"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!driveState.lastSyncSummary.isNullOrBlank()) {
                            Text(
                                text = "Last Sync: ${driveState.lastSyncSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldGrant
                            )
                        }
                    }
                }

                if (!driveState.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = driveState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!driveState.isConnected) {
                        Button(
                            onClick = onConnectGoogleDrive,
                            enabled = !driveState.isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JudicialNavy,
                                contentColor = OnJudicialNavy
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_connect_drive_button")
                        ) {
                            if (driveState.isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = BurnishedGold
                                )
                            } else {
                                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Connect Google Drive")
                            }
                        }
                    } else {
                        if (!driveState.rootFolderWebUrl.isNullOrBlank()) {
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(driveState.rootFolderWebUrl))
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = JudicialNavy,
                                    contentColor = OnJudicialNavy
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_open_drive_folder_button")
                            ) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Drive", maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = onDisconnectGoogleDrive,
                            enabled = !driveState.isBusy,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonDocket),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_disconnect_drive_button")
                        ) {
                            Text("Disconnect", maxLines = 1)
                        }
                    }
                }

                // 1-Tap Error 403 / Testing Mode Recovery Guide
                if (!driveState.isConnected) {
                    OutlinedButton(
                        onClick = { show403Guide = !show403Guide },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("settings_drive_403_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (show403Guide) "Hide Error 403 Fix Steps" else "Getting Error 403: access_denied? Fix in 2 Taps",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (show403Guide && !driveState.isConnected) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Fix Error 403 (Testing Mode) — Project $GOOGLE_CLOUD_PROJECT_ID",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "1. Open Audience below → under Test users, tap + Add users → add ${userEmail ?: "your Gmail"} → Save.\n2. Open Drive API below → tap Enable if not enabled.\n3. Return here and tap Retry Drive Connect.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(CLOUD_OAUTH_AUDIENCE_URL))
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = JudicialNavy,
                                        contentColor = OnJudicialNavy
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_fix_403_audience_button")
                                ) {
                                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Test User", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(CLOUD_DRIVE_API_ENABLE_URL))
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_enable_drive_api_button")
                                ) {
                                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Drive API", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            OutlinedButton(
                                onClick = onConnectGoogleDrive,
                                enabled = !driveState.isBusy,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_retry_drive_connect_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Retry Direct Drive Connect")
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Zero-Permission Instant Case Vault Folder Fallback
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Folder,
                        contentDescription = null,
                        tint = EmeraldGrant,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Instant Case Vault Folder (Always Ready)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Active Folder: ${driveState.vaultFolderLabel} / <Case Title>",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "Works immediately with zero OAuth 403 errors. AI creates/renames <Case Title> subfolders with Case Details (.docx) + Official Order (.pdf) and offers 1-tap Upload to Google Drive App.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickCaseVaultFolder,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_pick_case_vault_button")
                    ) {
                        Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Choose Vault Folder", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!driveState.vaultTreeUri.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = onResetCaseVaultFolder,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_reset_case_vault_button")
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }
        }

        // AI Engine & Optional Personal Gemini API Key Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Key, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(20.dp))
                    Text("AI Engine & Personal Gemini Key", style = MaterialTheme.typography.titleMedium)
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Active Engine: $activeAiEngineLabel",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Saved Key: $maskedPersonalGeminiApiKey",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "If Firebase App Check rejects your sideloaded APK on this phone, paste your free Google AI Studio Gemini API key below. It stays privately on this device only (never synced or shared).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = apiKeyDraft,
                    onValueChange = { apiKeyDraft = it },
                    label = { Text("Personal Gemini API Key (Optional)") },
                    placeholder = { Text("Paste AIzaSy… key from aistudio.google.com") },
                    singleLine = true,
                    visualTransformation = if (showKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKeyText = !showKeyText }) {
                            Icon(
                                imageVector = if (showKeyText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showKeyText) "Hide key" else "Show key"
                            )
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_gemini_api_key_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onSavePersonalGeminiApiKey(apiKeyDraft)
                            apiKeyDraft = ""
                        },
                        enabled = apiKeyDraft.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JudicialNavy,
                            contentColor = OnJudicialNavy
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("settings_save_gemini_key_button")
                    ) {
                        Text("Save Key")
                    }

                    OutlinedButton(
                        onClick = onTestAiConnection,
                        enabled = !isTestingAiConnection,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("settings_test_ai_button")
                    ) {
                        if (isTestingAiConnection) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Test AI")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Get Free Key")
                    }

                    if (hasPersonalGeminiApiKey) {
                        OutlinedButton(
                            onClick = onClearPersonalGeminiApiKey,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonDocket),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("settings_clear_gemini_key_button")
                        ) {
                            Text("Remove Key")
                        }
                    }
                }

                if (!aiConnectionTestResult.isNullOrBlank()) {
                    val isOk = aiConnectionTestResult.startsWith("OK")
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isOk) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = aiConnectionTestResult,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOk) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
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
        mutableStateOf(
            preferences.defaultState?.takeIf { it.isNotBlank() }
                ?: IndianCourtDirectory.fallbackStatesForTier(tier).firstOrNull().orEmpty()
        )
    }
    var district by remember(preferences) {
        mutableStateOf(
            preferences.defaultDistrict?.takeIf { it.isNotBlank() }
                ?: IndianCourtDirectory.fallbackDistrictsFor(tier, state).firstOrNull().orEmpty()
        )
    }
    var complex by remember(preferences) {
        mutableStateOf(preferences.defaultCourtComplex.orEmpty())
    }

    val states = remember(tier) { IndianCourtDirectory.fallbackStatesForTier(tier) }
    val districts = remember(tier, state) { IndianCourtDirectory.fallbackDistrictsFor(tier, state) }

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
                Text(
                    text = "When the app launches, it automatically syncs live rosters from official eCourts India for your preferred jurisdiction.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CourtTier.entries.forEach { t ->
                        val active = t == tier
                        OutlinedButton(
                            onClick = {
                                tier = t
                                state = IndianCourtDirectory.fallbackStatesForTier(t).firstOrNull().orEmpty()
                                district = IndianCourtDirectory.fallbackDistrictsFor(t, state).firstOrNull().orEmpty()
                                complex = ""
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
                        district = IndianCourtDirectory.fallbackDistrictsFor(tier, s).firstOrNull().orEmpty()
                        complex = ""
                    }
                )
                CourtDropdownSelector(
                    label = if (tier == CourtTier.HIGH_COURT) "Default Bench" else "Default District",
                    selectedValue = district,
                    options = districts,
                    onSelect = { d ->
                        district = d
                        complex = ""
                    }
                )
                OutlinedTextField(
                    value = complex,
                    onValueChange = { complex = it },
                    label = { Text("Preferred Court Complex (Optional)") },
                    placeholder = { Text("Leave blank to auto-pick first live complex") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        onSavePreferences(
                            preferences.copy(
                                defaultCourtTier = tier.name,
                                defaultState = state,
                                defaultDistrict = district,
                                defaultCourtComplex = complex.trim().takeIf { it.isNotEmpty() }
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
    courtTier: CourtTier,
    selectedState: String,
    selectedDistrict: String,
    liveComplexes: List<String>,
    onQueryChange: (String) -> Unit
) {
    val context = LocalContext.current
    val filteredComplexes = remember(query, liveComplexes) {
        val q = query.trim()
        if (q.isEmpty()) liveComplexes
        else liveComplexes.filter { it.contains(q, ignoreCase = true) }
    }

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

        if (query.trim().isNotEmpty()) {
            Button(
                onClick = {
                    val mapQuery = "${query.trim()} Court Complex India"
                    val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(mapQuery)}")
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, geoUri)) }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = JudicialNavy,
                    contentColor = OnJudicialNavy
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("locator_direct_maps_button")
            ) {
                Icon(Icons.Filled.Navigation, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Search \"${query.trim()}\" in Google Maps")
            }
        }

        Text(
            text = if (selectedDistrict.isNotBlank()) {
                "Live Synced Complexes • $selectedDistrict, $selectedState (${filteredComplexes.size})"
            } else {
                "Live Synced Court Complexes (${filteredComplexes.size})"
            },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )

        if (filteredComplexes.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "No matching complex in currently synced district.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Select any State & District in Case Status or Cause List to sync its live complexes, or tap the button above to search directly in Google Maps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredComplexes, key = { it }) { complexName ->
                    LiveCourtComplexCard(
                        complexName = complexName,
                        courtTier = courtTier,
                        state = selectedState,
                        district = selectedDistrict,
                        onNavigate = {
                            val searchTerm = listOf(complexName, selectedDistrict, selectedState, "India")
                                .filter { it.isNotBlank() }
                                .joinToString(", ")
                            val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(searchTerm)}")
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveCourtComplexCard(
    complexName: String,
    courtTier: CourtTier,
    state: String,
    district: String,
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
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = courtTier.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(text = complexName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = listOf(district, state).filter { it.isNotBlank() }.joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
