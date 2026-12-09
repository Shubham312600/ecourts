package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ComplianceHealth
import com.example.data.GarageVehicle
import com.example.data.IndianVehicleBrandCatalog
import com.example.data.IndianVehicleBrandEntry
import com.example.data.LiveChallanRecord
import com.example.data.LivePuccRecord
import com.example.data.LiveVahanRcRecord
import com.example.data.NativeVehicleServiceTab
import com.example.data.VehicleReferenceCatalog
import com.example.data.VehicleType
import com.example.data.evaluateComplianceDate
import com.example.data.formatIndianPlate
import com.example.data.isValidIndianPlate
import com.example.data.normalizeIndianPlate
import com.example.data.parseFlexibleIndianDateToIso
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val VDetailRoyalBlue = Color(0xFF2855F7)
private val VDetailDeepBlue = Color(0xFF1A43D8)
private val VDetailBg = Color(0xFFF6F8FC)
private val VDetailText = Color(0xFF0F172A)
private val VDetailMuted = Color(0xFF64748B)
private val VDetailGreen = Color(0xFF0E9F6E)
private val VDetailRed = Color(0xFFDC2626)

// =============================================================================
// 1. ENTER VEHICLE NUMBER → INSTANT ACTION SHEET (Screenshot 1)
// =============================================================================

@Composable
fun PlateQuickActionDialog(
    initialPlate: String,
    onDismiss: () -> Unit,
    onOpenRcDossier: (String) -> Unit,
    onOpenChallans: (String) -> Unit,
    onOpenInsurance: (String, VehicleType) -> Unit,
    onOpenFastag: (String) -> Unit,
    onOpenResaleCheck: (String) -> Unit,
    onAskVehicleAi: (String) -> Unit
) {
    var plateInput by remember { mutableStateOf(normalizeIndianPlate(initialPlate)) }
    val cleanPlate = normalizeIndianPlate(plateInput)
    val decoded = remember(cleanPlate) {
        if (cleanPlate.length >= 4) VehicleReferenceCatalog.decodeIndianPlate(cleanPlate) else null
    }
    val plateReady = isValidIndianPlate(cleanPlate)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = VDetailText)
                    }
                    Text(
                        text = "Enter vehicle number",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = VDetailText
                    )
                }

                // IND Plate Input Box
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, if (plateReady) VDetailRoyalBlue else Color(0xFFCBD5E1)),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1D4ED8))
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("IND", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        OutlinedTextField(
                            value = plateInput,
                            onValueChange = { plateInput = normalizeIndianPlate(it) },
                            placeholder = {
                                Text("HR 30 AG 8437", color = Color(0xFF94A3B8), fontWeight = FontWeight.SemiBold)
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = VDetailText
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        if (plateInput.isNotBlank()) {
                            IconButton(onClick = { plateInput = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = VDetailMuted)
                            }
                        }
                    }
                }

                if (decoded != null) {
                    Text(
                        text = if (decoded.isValid) {
                            "${decoded.formattedPlate} • ${decoded.rtoOfficeName.ifBlank { decoded.rtoCode }} (${decoded.stateName})"
                        } else {
                            "Keep typing full Indian registration plate (e.g., HR30AG8437, DL01AB1234)"
                        },
                        fontSize = 12.sp,
                        color = if (decoded.isValid) VDetailGreen else VDetailMuted,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                } else {
                    Spacer(Modifier.height(10.dp))
                }

                HorizontalDivider(color = Color(0xFFF1F5F9))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    val actions = listOf(
                        Triple("Owner details", "Live Vahan RC & Ownership Dossier", Icons.Default.Person),
                        Triple("Check pending challans", "Live Parivahan & Virtual Court challans", Icons.Default.ReceiptLong),
                        Triple("Renew car insurance", "View policy coverage & plan comparison", Icons.Default.DirectionsCar),
                        Triple("Renew bike insurance", "Two-wheeler cover & plan comparison", Icons.Default.DirectionsBike),
                        Triple("Car service history", "Ask eVehicle AI for RTO & service inspection checklist", Icons.Default.Build),
                        Triple("Check FASTag balance", "Official NHAI / IHMCL FASTag status & bank links", Icons.Default.AccountBalanceWallet),
                        Triple("Car check", "Resale value, RC & compliance audit", Icons.Default.FactCheck)
                    )
                    items(actions) { (title, subtitle, icon) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val target = cleanPlate.ifBlank { normalizeIndianPlate(initialPlate) }
                                    onDismiss()
                                    when (title) {
                                        "Owner details" -> onOpenRcDossier(target)
                                        "Check pending challans" -> onOpenChallans(target)
                                        "Renew car insurance" -> onOpenInsurance(target, VehicleType.CAR)
                                        "Renew bike insurance" -> onOpenInsurance(target, VehicleType.BIKE)
                                        "Car service history" -> onAskVehicleAi(
                                            "Prepare a complete service history, accident check, and Vahan RC verification guide for Indian vehicle ${formatIndianPlate(target).ifBlank { "my vehicle" }}."
                                        )
                                        "Check FASTag balance" -> onOpenFastag(target)
                                        "Car check" -> onOpenResaleCheck(target)
                                    }
                                }
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFEFF4FF)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = VDetailRoyalBlue, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = VDetailText)
                                Text(subtitle, fontSize = 12.sp, color = VDetailMuted)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = VDetailMuted)
                        }
                        HorizontalDivider(
                            color = Color(0xFFF1F5F9),
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }
                }
            }
        }
    }
}

// =============================================================================
// 2. FULL COLLAPSIBLE VEHICLE RC DOSSIER SCREEN (Screenshot 2)
// =============================================================================

@Composable
fun VehicleRcDossierDialog(
    plateNumber: String,
    garageVehicle: GarageVehicle?,
    liveRc: LiveVahanRcRecord?,
    livePucc: LivePuccRecord?,
    liveChallans: List<LiveChallanRecord>,
    isInstantLookupLoading: Boolean = false,
    instantStatusBanner: String? = null,
    onInstantLookupPlate: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onFetchLiveRc: (String) -> Unit,
    onOpenOfficialVahanSync: (String) -> Unit,
    onOpenChallans: (String) -> Unit,
    onOpenInsuranceDetails: (String) -> Unit,
    onFetchLivePucc: (String) -> Unit,
    onAddToGarage: (String) -> Unit,
    onAskAiAboutVehicle: (String) -> Unit
) {
    val cleanPlate = normalizeIndianPlate(plateNumber)
    LaunchedEffect(cleanPlate) {
        if (cleanPlate.length >= 6 && liveRc == null) {
            onInstantLookupPlate(cleanPlate)
        }
    }
    val decoded = remember(cleanPlate) { VehicleReferenceCatalog.decodeIndianPlate(cleanPlate) }
    val titleModel = liveRc?.makerModel?.takeIf { it.isNotBlank() }
        ?: garageVehicle?.brandModel?.takeIf { it.isNotBlank() }
        ?: "VEHICLE RC DOSSIER"

    var ownershipExpanded by remember { mutableStateOf(true) }
    var vehicleDetailsExpanded by remember { mutableStateOf(false) }
    var underHoodExpanded by remember { mutableStateOf(false) }
    var datesExpanded by remember { mutableStateOf(false) }

    val insuranceDateRaw = liveRc?.insuranceValidUpto?.takeIf { it.isNotBlank() }
        ?: garageVehicle?.insuranceExpiryDate.orEmpty()
    val insuranceStatus = remember(insuranceDateRaw) { evaluateComplianceDate(insuranceDateRaw) }

    val puccDateRaw = livePucc?.validUpto?.takeIf { it.isNotBlank() }
        ?: liveRc?.puccValidUpto?.takeIf { it.isNotBlank() }
        ?: garageVehicle?.puccValidUpto.orEmpty()
    val puccStatus = remember(puccDateRaw) { evaluateComplianceDate(puccDateRaw) }

    val pendingChallans = remember(liveChallans) { liveChallans.filter { it.isPending } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = VDetailBg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Royal Blue Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(VDetailDeepBlue, VDetailRoyalBlue)))
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = titleModel.uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = cleanPlate.ifBlank { "No Plate Entered" },
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        IconButton(onClick = {
                            onDismiss()
                            onAskAiAboutVehicle(
                                "Analyze Vahan RC, compliance, insurance, PUCC, and challan legal obligations for vehicle $cleanPlate ($titleModel)."
                            )
                        }) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Ask AI", tint = Color.White)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Live Official Sync Banner (Real Parivahan / Vahan Fetch — Zero Dummy Data)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFDBEAFE))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isInstantLookupLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VDetailRoyalBlue)
                                } else {
                                    Icon(Icons.Default.CloudSync, contentDescription = null, tint = VDetailRoyalBlue, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        isInstantLookupLoading -> "Fetching Live RTO RC, Insurance & Challans…"
                                        liveRc != null -> "Live Vahan RC Data Synced"
                                        else -> "Fetch Real Live Vahan RC Details"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = VDetailText
                                )
                            }
                            if (!instantStatusBanner.isNullOrBlank()) {
                                Text(
                                    text = instantStatusBanner,
                                    fontSize = 12.sp,
                                    color = VDetailMuted
                                )
                            }
                            Text(
                                text = if (liveRc != null) {
                                    "Showing real data synced from official MoRTH Vahan portal. Tap below anytime to refresh."
                                } else {
                                    "eVehicle never shows dummy owner data. Fetch live via CAPTCHA or sign in with Citizen Mobile OTP on official Vahan to sync real Owner, Model, Insurance & PUCC."
                                },
                                fontSize = 12.sp,
                                color = VDetailMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onOpenOfficialVahanSync(cleanPlate) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = VDetailRoyalBlue),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Official Vahan OTP Sync", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onFetchLiveRc(cleanPlate) },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text("Quick CAPTCHA", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    // Collapsible: Ownership details
                    DossierCollapsibleSection(
                        title = "Ownership details",
                        expanded = ownershipExpanded,
                        onToggle = { ownershipExpanded = !ownershipExpanded }
                    ) {
                        DossierInfoRow(
                            "Owner's name",
                            liveRc?.ownerName?.takeIf { it.isNotBlank() }
                                ?: garageVehicle?.ownerName?.takeIf { it.isNotBlank() }
                                ?: "Tap Official Vahan Sync to fetch"
                        )
                        DossierInfoRow(
                            "RC Status",
                            liveRc?.rcStatus?.takeIf { it.isNotBlank() } ?: "Verify via Vahan"
                        )
                        DossierInfoRow(
                            "RTO",
                            liveRc?.rtoOffice?.takeIf { it.isNotBlank() }
                                ?: garageVehicle?.rtoOfficeName?.takeIf { it.isNotBlank() }
                                ?: listOf(decoded.rtoCode, decoded.rtoOfficeName).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Unknown RTO" }
                        )
                        if (!liveRc?.financer.isNullOrBlank()) {
                            DossierInfoRow("Financer / Hypothecation", liveRc!!.financer)
                        }
                    }

                    // Alerts Section Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE2E8F0))
                        Text(
                            "  Alerts  ",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = VDetailText
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE2E8F0))
                    }

                    // Alerts Card (Challan, Insurance, PUCC)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            DossierAlertItem(
                                title = "Challan",
                                badgeText = if (pendingChallans.isNotEmpty()) "${pendingChallans.size} Pending" else null,
                                badgeColor = VDetailRed,
                                subtitle = when {
                                    pendingChallans.isNotEmpty() -> "₹${pendingChallans.sumOf { it.fineAmountInr }} total pending fine"
                                    liveChallans.isNotEmpty() -> "${liveChallans.size} settled challan(s) on record"
                                    else -> "Tap Check to query official Parivahan e-Challan"
                                },
                                actionLabel = "Check →",
                                onClick = { onOpenChallans(cleanPlate) }
                            )
                            HorizontalDivider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(horizontal = 16.dp))
                            DossierAlertItem(
                                title = "Insurance",
                                badgeText = when (insuranceStatus.health) {
                                    ComplianceHealth.ACTIVE -> "Active"
                                    ComplianceHealth.EXPIRING_SOON -> "Expiring Soon"
                                    ComplianceHealth.EXPIRED -> "Expired"
                                    ComplianceHealth.NOT_SET -> null
                                },
                                badgeColor = when (insuranceStatus.health) {
                                    ComplianceHealth.ACTIVE -> VDetailGreen
                                    ComplianceHealth.EXPIRING_SOON -> Color(0xFFD97706)
                                    else -> VDetailRed
                                },
                                subtitle = if (insuranceDateRaw.isNotBlank()) {
                                    "Expires on ${formatReadableIndianDate(insuranceDateRaw)}"
                                } else {
                                    "Not synced yet — view plans or add policy"
                                },
                                actionLabel = "View →",
                                onClick = { onOpenInsuranceDetails(cleanPlate) }
                            )
                            HorizontalDivider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(horizontal = 16.dp))
                            DossierAlertItem(
                                title = "PUCC",
                                badgeText = when (puccStatus.health) {
                                    ComplianceHealth.ACTIVE -> "Active"
                                    ComplianceHealth.EXPIRING_SOON -> "Renew Soon"
                                    ComplianceHealth.EXPIRED -> "Expired"
                                    ComplianceHealth.NOT_SET -> null
                                },
                                badgeColor = when (puccStatus.health) {
                                    ComplianceHealth.ACTIVE -> VDetailGreen
                                    ComplianceHealth.EXPIRING_SOON -> Color(0xFFD97706)
                                    else -> VDetailRed
                                },
                                subtitle = if (puccDateRaw.isNotBlank()) {
                                    "Valid till ${formatReadableIndianDate(puccDateRaw)}"
                                } else {
                                    "Check official Parivahan PUCC certificate"
                                },
                                actionLabel = "Check →",
                                onClick = { onFetchLivePucc(cleanPlate) }
                            )
                        }
                    }

                    // Collapsible: Vehicle details
                    DossierCollapsibleSection(
                        title = "Vehicle details",
                        expanded = vehicleDetailsExpanded,
                        onToggle = { vehicleDetailsExpanded = !vehicleDetailsExpanded }
                    ) {
                        DossierInfoRow("Maker / Model", titleModel)
                        DossierInfoRow("Vehicle Class", liveRc?.vehicleClass?.ifBlank { garageVehicle?.vehicleType?.label ?: "Not synced" } ?: (garageVehicle?.vehicleType?.label ?: "Not synced"))
                        if (!liveRc?.ownershipSerial.isNullOrBlank()) DossierInfoRow("Ownership", liveRc?.ownershipSerial.orEmpty())
                        if (!liveRc?.colour.isNullOrBlank()) DossierInfoRow("Colour", liveRc?.colour.orEmpty())
                        if (!liveRc?.vehicleAge.isNullOrBlank()) DossierInfoRow("Vehicle Age", liveRc?.vehicleAge.orEmpty())
                        if (!liveRc?.financer.isNullOrBlank()) DossierInfoRow("Financer / Hypoth.", liveRc?.financer.orEmpty())
                        if (!liveRc?.blacklistStatus.isNullOrBlank()) DossierInfoRow("Blacklist Status", liveRc?.blacklistStatus.orEmpty())
                        DossierInfoRow("State", decoded.stateName.ifBlank { "India" })
                        DossierInfoRow("Registration No.", formatIndianPlate(cleanPlate).ifBlank { cleanPlate })
                    }

                    // Collapsible: Under the hood
                    DossierCollapsibleSection(
                        title = "Under the hood",
                        expanded = underHoodExpanded,
                        onToggle = { underHoodExpanded = !underHoodExpanded }
                    ) {
                        DossierInfoRow("Fuel Type", liveRc?.fuelType?.ifBlank { garageVehicle?.fuelType ?: "Not synced" } ?: (garageVehicle?.fuelType ?: "Not synced"))
                        if (!liveRc?.cubicCapacity.isNullOrBlank()) DossierInfoRow("Engine Capacity", liveRc?.cubicCapacity.orEmpty())
                        DossierInfoRow("Emission Norms", liveRc?.emissionNorms?.ifBlank { livePucc?.emissionNorms ?: "Not synced" } ?: "Not synced")
                        DossierInfoRow("Chassis (Masked)", liveRc?.chassisMasked?.ifBlank { "Verify via Vahan" } ?: "Verify via Vahan")
                        DossierInfoRow("Engine (Masked)", liveRc?.engineMasked?.ifBlank { "Verify via Vahan" } ?: "Verify via Vahan")
                    }

                    // Collapsible: Important dates
                    DossierCollapsibleSection(
                        title = "Important dates",
                        expanded = datesExpanded,
                        onToggle = { datesExpanded = !datesExpanded }
                    ) {
                        DossierInfoRow("Registration Date", formatReadableIndianDate(liveRc?.registrationDate ?: garageVehicle?.registrationDate))
                        DossierInfoRow("Fitness Valid Upto", formatReadableIndianDate(liveRc?.fitnessValidUpto ?: garageVehicle?.fitnessValidUpto))
                        DossierInfoRow("MV Tax Valid Upto", formatReadableIndianDate(liveRc?.mvTaxValidUpto))
                        if (!liveRc?.insuranceCompany.isNullOrBlank()) DossierInfoRow("Insurer", liveRc?.insuranceCompany.orEmpty())
                        if (!liveRc?.insurancePolicyNo.isNullOrBlank()) DossierInfoRow("Policy No.", liveRc?.insurancePolicyNo.orEmpty())
                        DossierInfoRow("Insurance Valid Upto", formatReadableIndianDate(insuranceDateRaw))
                        DossierInfoRow("PUCC Valid Upto", formatReadableIndianDate(puccDateRaw))
                    }
                }

                // Sticky Bottom CTA
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    color = Color.White,
                    shadowElevation = 10.dp
                ) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Button(
                            onClick = { onAddToGarage(cleanPlate) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (garageVehicle != null) VDetailGreen else VDetailRoyalBlue
                            )
                        ) {
                            Icon(
                                if (garageVehicle != null) Icons.Default.CheckCircle else Icons.Default.DirectionsCar,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (garageVehicle != null) "Update in My Garage" else "Add to garage",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DossierCollapsibleSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = VDetailText, modifier = Modifier.weight(1f))
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = VDetailRoyalBlue
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                    content()
                }
            }
        }
    }
}

@Composable
private fun DossierInfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 12.sp, color = VDetailMuted)
        Spacer(Modifier.height(2.dp))
        Text(value.ifBlank { "Not available" }, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = VDetailText)
    }
}

@Composable
private fun DossierAlertItem(
    title: String,
    badgeText: String?,
    badgeColor: Color,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = VDetailText)
                if (!badgeText.isNullOrBlank()) {
                    Surface(shape = CircleShape, color = badgeColor) {
                        Text(
                            badgeText,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(subtitle, fontSize = 12.sp, color = VDetailMuted)
        }
        Text(actionLabel, color = VDetailRoyalBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

// =============================================================================
// 3. INSURANCE DETAILS & PLAN TYPE COMPARISON SCREEN (Screenshots 3 & 4)
// =============================================================================

@Composable
fun VehicleInsuranceDetailsDialog(
    plateNumber: String,
    vehicleType: VehicleType,
    garageVehicle: GarageVehicle?,
    liveRc: LiveVahanRcRecord?,
    onInstantLookupPlate: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onGoToGarage: () -> Unit,
    onEditPolicy: () -> Unit,
    onSyncLiveVahan: (String) -> Unit,
    onAskAiInsurance: (String) -> Unit
) {
    val cleanPlate = normalizeIndianPlate(plateNumber)
    LaunchedEffect(cleanPlate) {
        if (cleanPlate.length >= 6 && liveRc == null) {
            onInstantLookupPlate(cleanPlate)
        }
    }
    val modelTitle = liveRc?.makerModel?.takeIf { it.isNotBlank() }
        ?: garageVehicle?.brandModel?.takeIf { it.isNotBlank() }
        ?: "${vehicleType.label.uppercase()} INSURANCE"
    val insurerName = liveRc?.insuranceCompany?.takeIf { it.isNotBlank() }
        ?: garageVehicle?.insuranceProvider?.takeIf { it.isNotBlank() }
        ?: "Insurer not synced yet"
    val expiryRaw = liveRc?.insuranceValidUpto?.takeIf { it.isNotBlank() }
        ?: garageVehicle?.insuranceExpiryDate.orEmpty()
    val compliance = remember(expiryRaw) { evaluateComplianceDate(expiryRaw) }

    val countdownText = remember(expiryRaw) {
        val iso = parseFlexibleIndianDateToIso(expiryRaw)
        val parsed = iso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (parsed == null) {
            "Sync from Vahan RC or add your policy expiry date"
        } else {
            val today = LocalDate.now()
            val months = ChronoUnit.MONTHS.between(today, parsed)
            val days = ChronoUnit.DAYS.between(today, parsed)
            when {
                days < 0 -> "Policy expired ${-days} day(s) ago — renew immediately"
                months >= 2 -> "Insurance expires in $months months"
                days == 0L -> "Insurance expires today"
                else -> "Insurance expires in $days day(s)"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
            ) {
                // Royal Blue Hero Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(VDetailDeepBlue, VDetailRoyalBlue)))
                        .statusBarsPadding()
                        .padding(bottom = 22.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                            }
                            Text(
                                "Insurance details",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }

                        // White Hero Coverage Card
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = modelTitle.uppercase(),
                                        color = VDetailRoyalBlue,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    val vehicleNoun = if (vehicleType == VehicleType.CAR) "car" else "bike"
                                    Text(
                                        text = when (compliance.health) {
                                            ComplianceHealth.ACTIVE -> "Your $vehicleNoun is covered."
                                            ComplianceHealth.EXPIRING_SOON -> "Renewal due soon."
                                            ComplianceHealth.EXPIRED -> "Policy expired!"
                                            ComplianceHealth.NOT_SET -> "Check your $vehicleNoun cover."
                                        },
                                        color = when (compliance.health) {
                                            ComplianceHealth.ACTIVE -> VDetailGreen
                                            ComplianceHealth.EXPIRING_SOON -> Color(0xFFD97706)
                                            ComplianceHealth.EXPIRED -> VDetailRed
                                            ComplianceHealth.NOT_SET -> VDetailText
                                        },
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (expiryRaw.isNotBlank()) {
                                            "Expiring on ${formatReadableIndianDate(expiryRaw)}"
                                        } else {
                                            "Sync Vahan RC or add policy details"
                                        },
                                        fontSize = 13.sp,
                                        color = VDetailMuted
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFF1F5F9))
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        if (vehicleType == VehicleType.CAR) Icons.Default.DirectionsCar else Icons.Default.DirectionsBike,
                                        contentDescription = null,
                                        tint = VDetailRoyalBlue,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = cleanPlate.ifBlank { "MY VEHICLE" },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VDetailText
                                    )
                                }
                            }
                        }
                    }
                }

                // Insurer Details Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionDividerTitle("Insurance details")

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = VDetailRoyalBlue, modifier = Modifier.size(28.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(insurerName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = VDetailText)
                                Spacer(Modifier.height(3.dp))
                                Text(countdownText, fontSize = 13.sp, color = VDetailMuted)
                                val polNo = liveRc?.insurancePolicyNo?.takeIf { it.isNotBlank() } ?: garageVehicle?.insurancePolicyNumber
                                if (!polNo.isNullOrBlank()) {
                                    Text("Policy #: $polNo", fontSize = 11.sp, color = VDetailRoyalBlue, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                onDismiss()
                                onGoToGarage()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = VDetailRoyalBlue)
                        ) {
                            Text("Go to garage", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                if (expiryRaw.isBlank()) onSyncLiveVahan(cleanPlate) else onEditPolicy()
                            },
                            modifier = Modifier.height(48.dp),
                            shape = CircleShape
                        ) {
                            Text(
                                if (expiryRaw.isBlank()) "Sync Vahan" else "Update",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    SectionDividerTitle("Insurance plan type")

                    // Comprehensive vs Third Party Comparison Table (Screenshot 4)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text("Coverage", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = VDetailMuted, modifier = Modifier.weight(1.4f))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(shape = CircleShape, color = Color(0xFFDCFCE7)) {
                                        Text(
                                            "Recommended",
                                            color = Color(0xFF15803D),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text("Comprehensive", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = VDetailText, textAlign = TextAlign.Center)
                                }
                                Column(
                                    modifier = Modifier.weight(0.9f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Third party", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = VDetailText, textAlign = TextAlign.Center)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = Color(0xFFF1F5F9))

                            val rows = listOf(
                                Triple("Damage to vehicle (accident, fire, flood)", true, false),
                                Triple("Loss of key / vehicle theft cover", true, false),
                                Triple("Third party property & injury liability (Mandatory u/s 146 MV Act)", true, true),
                                Triple("No claim discount (NCB) protection", true, false),
                                Triple("Zero Depreciation & Roadside Assistance add-ons", true, false)
                            )
                            rows.forEachIndexed { idx, (label, comp, tp) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(label, fontSize = 13.sp, color = VDetailText, modifier = Modifier.weight(1.4f))
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        ComparisonCheckIcon(included = comp)
                                    }
                                    Box(modifier = Modifier.weight(0.9f), contentAlignment = Alignment.Center) {
                                        ComparisonCheckIcon(included = tp)
                                    }
                                }
                                if (idx < rows.lastIndex) {
                                    HorizontalDivider(color = Color(0xFFF1F5F9))
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onAskAiInsurance(
                                "Compare Comprehensive vs Third Party motor insurance (IDV, NCB, Zero Dep, MV Act Sec 146/196 penalties) and draft an IRDAI claim / renewal checklist for $modelTitle ($cleanPlate)."
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ask eVehicle AI for IDV, NCB & Claim Advice", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonCheckIcon(included: Boolean) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (included) Color(0xFFDCFCE7) else Color(0xFFFEE2E2)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (included) Icons.Default.Check else Icons.Default.Close,
            contentDescription = null,
            tint = if (included) Color(0xFF15803D) else Color(0xFFDC2626),
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
private fun SectionDividerTitle(title: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE2E8F0))
        Text("  $title  ", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = VDetailText)
        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFFE2E8F0))
    }
}

// =============================================================================
// 4. DEDICATED PENDING / PAID CHALLAN SCREEN (Screenshot 5)
// =============================================================================

@Composable
fun VehiclePendingPaidChallansDialog(
    initialPlate: String,
    challansByPlate: Map<String, List<LiveChallanRecord>>,
    lastChallanCheckByPlate: Map<String, String> = emptyMap(),
    isInstantLookupLoading: Boolean = false,
    instantStatusBanner: String? = null,
    onInstantLookupPlate: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onFetchLiveChallan: (String) -> Unit,
    onOpenOfficialPortalSync: (String) -> Unit,
    onOpenVirtualCourt: (String) -> Unit,
    onAskAiContestChallan: (LiveChallanRecord) -> Unit
) {
    var activePlate by remember(initialPlate) { mutableStateOf(normalizeIndianPlate(initialPlate)) }
    var editingPlate by remember(initialPlate) { mutableStateOf(false) }
    var draftPlate by remember(initialPlate) { mutableStateOf(normalizeIndianPlate(initialPlate)) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Pending, 1 = Paid

    val records = if (activePlate.isNotBlank()) challansByPlate[activePlate].orEmpty() else emptyList()
    val verifiedNote = if (activePlate.isNotBlank()) lastChallanCheckByPlate[activePlate] else null
    val hasFetchedForPlate = activePlate.isNotBlank() && (challansByPlate.containsKey(activePlate) || !verifiedNote.isNullOrBlank())
    LaunchedEffect(activePlate) {
        if (activePlate.length >= 6 && !hasFetchedForPlate) {
            onInstantLookupPlate(activePlate)
        }
    }
    val pendingList = remember(records) { records.filter { it.isPending } }
    val paidList = remember(records) { records.filter { !it.isPending } }
    val shownList = if (selectedTab == 0) pendingList else paidList

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = VDetailBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Editable Plate Top Bar (← HR 30 AG 8437 ✎)
                Surface(color = Color.White, shadowElevation = 2.dp) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = VDetailText)
                            }
                            if (editingPlate) {
                                OutlinedTextField(
                                    value = draftPlate,
                                    onValueChange = { draftPlate = normalizeIndianPlate(it) },
                                    singleLine = true,
                                    placeholder = { Text("HR30AG8437") },
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    activePlate = normalizeIndianPlate(draftPlate)
                                    editingPlate = false
                                }) {
                                    Text("Done", fontWeight = FontWeight.Bold, color = VDetailRoyalBlue)
                                }
                            } else {
                                Text(
                                    text = formatIndianPlate(activePlate).ifBlank { "Enter Plate" },
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    color = VDetailText
                                )
                                IconButton(onClick = {
                                    draftPlate = activePlate
                                    editingPlate = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit plate", tint = VDetailRoyalBlue, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.weight(1f))
                                OutlinedButton(
                                    onClick = { onFetchLiveChallan(activePlate) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("Fetch Live", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (isInstantLookupLoading || !instantStatusBanner.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFEFF6FF))
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isInstantLookupLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = VDetailRoyalBlue)
                                } else {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = VDetailRoyalBlue, modifier = Modifier.size(14.dp))
                                }
                                Text(
                                    text = instantStatusBanner?.takeIf { it.isNotBlank() }
                                        ?: "Checking live RTO challans for ${formatIndianPlate(activePlate)}…",
                                    fontSize = 11.sp,
                                    color = VDetailRoyalBlue,
                                    maxLines = 2
                                )
                            }
                        }

                        // Pending | Paid Tabs
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("Pending (${pendingList.size})", "Paid (${paidList.size})").forEachIndexed { idx, label ->
                                val active = selectedTab == idx
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedTab = idx }
                                        .padding(top = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = label,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = if (active) VDetailRoyalBlue else VDetailMuted
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .background(if (active) VDetailRoyalBlue else Color.Transparent)
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Sync Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (hasFetchedForPlate) Color(0xFFECFDF5) else Color(0xFFEFF6FF))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = verifiedNote
                            ?: if (hasFetchedForPlate) {
                                "Showing verified official RTO / Virtual Court results for $activePlate."
                            } else {
                                "Tap Fetch Live to check RTO challans with ONLY Vehicle No. + CAPTCHA (no chassis digits needed)."
                            },
                        fontSize = 12.sp,
                        color = if (hasFetchedForPlate) Color(0xFF065F46) else Color(0xFF1E3A8A),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onOpenOfficialPortalSync(activePlate) }) {
                        Text("Portal Sync", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = VDetailRoyalBlue)
                    }
                }

                if (shownList.isEmpty()) {
                    // Clean Empty State (Screenshot 5)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFDCFCE7)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = VDetailGreen,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                            Text(
                                text = if (hasFetchedForPlate) {
                                    "RTO Verified: 0 ${if (selectedTab == 0) "pending" else "paid"} challans"
                                } else {
                                    "Check Live RTO Challans (No Chassis Needed)"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                color = VDetailText,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (hasFetchedForPlate) {
                                    verifiedNote
                                        ?: "No ${if (selectedTab == 0) "pending" else "paid"} challans were returned by official RTO/Virtual Court portals for ${formatIndianPlate(activePlate).ifBlank { "this vehicle" }}."
                                } else {
                                    "Fetch 100% RTO-verified challans for ${formatIndianPlate(activePlate).ifBlank { "your vehicle" }} using ONLY Vehicle Number + CAPTCHA."
                                },
                                fontSize = 13.sp,
                                color = VDetailMuted,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = { onFetchLiveChallan(activePlate) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = VDetailRoyalBlue)
                            ) {
                                Text(
                                    if (hasFetchedForPlate) "Re-check Live RTO Challans" else "Fetch Live Challans (Plate Only)",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    draftPlate = ""
                                    editingPlate = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                                shape = CircleShape
                            ) {
                                Text("Check another vehicle", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(shownList, key = { it.id }) { challan ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            challan.challanNumber,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            color = VDetailText,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = if (challan.isPending) Color(0xFFFEE2E2) else Color(0xFFDCFCE7)
                                        ) {
                                            Text(
                                                challan.status,
                                                color = if (challan.isPending) VDetailRed else VDetailGreen,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(challan.offence, fontSize = 13.sp, color = VDetailText, fontWeight = FontWeight.Medium)
                                    val meta = listOf(
                                        challan.challanDate.takeIf { it.isNotBlank() },
                                        challan.place.takeIf { it.isNotBlank() },
                                        challan.sourcePortal.takeIf { it.isNotBlank() }
                                    ).filterNotNull().joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Text(meta, fontSize = 11.sp, color = VDetailMuted)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            if (challan.fineAmountInr > 0) "₹${challan.fineAmountInr}" else "Check portal",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            color = if (challan.isPending) VDetailRed else VDetailGreen
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(
                                                onClick = { onOpenVirtualCourt(activePlate) },
                                                shape = CircleShape,
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("vCourt", fontSize = 11.sp)
                                            }
                                            Button(
                                                onClick = {
                                                    onDismiss()
                                                    onAskAiContestChallan(challan)
                                                },
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(containerColor = VDetailRoyalBlue),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Ask AI", fontSize = 11.sp)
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
    }
}

// =============================================================================
// 5. 2-STEP (1) BRAND → (2) MODEL PICKER DIALOG (Screenshot 7)
// =============================================================================

@Composable
fun BrandModelPickerDialog(
    initialVehicleType: VehicleType? = null,
    onDismiss: () -> Unit,
    onSelected: (brand: String, model: String, suggestedType: VehicleType) -> Unit
) {
    var step by remember { mutableIntStateOf(1) } // 1 = Brand, 2 = Model
    var searchQuery by remember { mutableStateOf("") }
    var selectedBrand by remember { mutableStateOf<IndianVehicleBrandEntry?>(null) }

    val filteredBrands = remember(searchQuery, initialVehicleType) {
        IndianVehicleBrandCatalog.filterBrands(searchQuery, initialVehicleType)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (step == 2) {
                            step = 1
                            searchQuery = ""
                        } else {
                            onDismiss()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = VDetailText)
                    }
                    Text(
                        text = if (step == 1) "Select Brand" else "Select ${selectedBrand?.brand.orEmpty()} Model",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = VDetailText
                    )
                }

                // 2-Step Progress Pill Indicator: (1) Brand ─── (2) Model
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StepCircleBadge(number = "1", label = "Brand", active = step == 1, completed = step > 1)
                    HorizontalDivider(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        thickness = 2.dp,
                        color = if (step == 2) VDetailRoyalBlue else Color(0xFFE2E8F0)
                    )
                    StepCircleBadge(number = "2", label = "Model", active = step == 2, completed = false)
                }

                // Search Box
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = VDetailMuted) },
                    placeholder = {
                        Text(if (step == 1) "Search car or bike brand…" else "Search model…")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )

                if (step == 1) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredBrands, key = { it.brand }) { entry ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedBrand = entry
                                        searchQuery = ""
                                        step = 2
                                    },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFEFF4FF)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            entry.badgeCode,
                                            color = VDetailRoyalBlue,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Text(
                                        entry.brand,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = VDetailText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val brandEntry = selectedBrand
                    val models = remember(brandEntry, searchQuery) {
                        val q = searchQuery.trim().lowercase()
                        brandEntry?.models.orEmpty().filter { q.isBlank() || it.lowercase().contains(q) }
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(models) { model ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val b = brandEntry ?: return@clickable
                                        val suggested = initialVehicleType
                                            ?: b.vehicleTypes.firstOrNull()
                                            ?: VehicleType.CAR
                                        onSelected(b.brand, model, suggested)
                                    },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${brandEntry?.brand.orEmpty()} $model",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = VDetailText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = VDetailRoyalBlue)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepCircleBadge(number: String, label: String, active: Boolean, completed: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    when {
                        completed -> VDetailGreen
                        active -> VDetailRoyalBlue
                        else -> Color(0xFFE2E8F0)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (completed) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
            } else {
                Text(
                    number,
                    color = if (active) Color.White else VDetailMuted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
        Text(
            label,
            fontWeight = if (active || completed) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp,
            color = if (active || completed) VDetailText else VDetailMuted
        )
    }
}

// =============================================================================
// 6. RTO DRIVING SCHOOL GUIDE MODAL (Screenshot 8)
// =============================================================================

@Composable
fun DrivingSchoolGuideDialog(
    selectedCity: String,
    onDismiss: () -> Unit,
    onOpenSarathiPortal: () -> Unit,
    onAskAiDrivingSchool: (String) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = VDetailBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(VDetailDeepBlue, VDetailRoyalBlue)))
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Icon(Icons.Default.School, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("RTO Driving School Guide", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text("Accredited centres, Form 5 & Sarathi LL/DL steps ($selectedCity)", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(IndianVehicleBrandCatalog.drivingSchoolChecklist) { item ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = VDetailText, modifier = Modifier.weight(1f))
                                    Surface(shape = CircleShape, color = Color(0xFFEFF4FF)) {
                                        Text(
                                            item.formCode,
                                            color = VDetailRoyalBlue,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(item.detail, fontSize = 12.5.sp, color = VDetailMuted, lineHeight = 18.sp)
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenSarathiPortal()
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VDetailRoyalBlue)
                            ) {
                                Text("Open Sarathi DL Portal", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onAskAiDrivingSchool(
                                        "Guide me on finding an RTO-accredited driving school (ADTC) in $selectedCity, official Form 5 & Form 14 requirements, expected fees, and Sarathi Learner Licence steps."
                                    )
                                },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ask AI", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatReadableIndianDate(raw: String?): String {
    val clean = raw?.trim().orEmpty()
    if (clean.isBlank()) return "Not synced yet"
    val iso = parseFlexibleIndianDateToIso(clean) ?: return clean
    return runCatching {
        val ld = LocalDate.parse(iso)
        ld.format(DateTimeFormatter.ofPattern("dd MMM, yyyy", Locale.ENGLISH))
    }.getOrDefault(clean)
}
