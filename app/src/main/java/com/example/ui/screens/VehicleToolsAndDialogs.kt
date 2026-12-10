package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ChallanStatus
import com.example.data.DecodedIndianPlate
import com.example.data.GarageVehicle
import com.example.data.InsurancePolicyType
import com.example.data.RoadSignCategory
import com.example.data.VehiclePortalKind
import com.example.data.VehicleReferenceCatalog
import com.example.data.VehicleType
import com.example.data.formatIndianPlate
import com.example.data.normalizeIndianPlate
import com.example.data.parseFlexibleIndianDateToIso
import com.example.data.parseVehicleType
import com.example.network.EVehicleRtoApiClient
import com.example.ui.theme.LocalECourtsColors
import com.example.ui.theme.RoyalBlue
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

internal val VehicleRoyalBlue = Color(0xFF1F54DD)
internal val VehicleDeepBlue = Color(0xFF11359E)
internal val VehicleIndBadgeBlue = Color(0xFF1D4ED8)
internal val VehicleActiveGreen = Color(0xFF15803D)
internal val VehicleWarningAmber = Color(0xFFB45309)
internal val VehicleDangerRed = Color(0xFFDC2626)

fun copyPlateToClipboard(context: Context, plate: String): Boolean {
    val clean = normalizeIndianPlate(plate)
    if (clean.isBlank()) return false
    return runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Vehicle Registration", clean))
        true
    }.getOrDefault(false)
}

fun formatInr(amount: Int): String {
    val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))
    return "₹${formatter.format(amount)}"
}

@Composable
fun VehicleLookupResultDialog(
    decoded: DecodedIndianPlate,
    existingVehicle: GarageVehicle?,
    liveChallans: List<com.example.data.LiveChallanRecord> = emptyList(),
    liveRc: com.example.data.LiveVahanRcRecord? = null,
    livePucc: com.example.data.LivePuccRecord? = null,
    onDismiss: () -> Unit,
    onOpenPortal: (VehiclePortalKind, String) -> Unit,
    onSaveToGarage: (String) -> Unit,
    onAskAi: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    val pendingChallans = remember(liveChallans) { liveChallans.filter { it.isPending } }
    val pendingFineTotal = remember(pendingChallans) { pendingChallans.sumOf { it.fineAmountInr } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "eVehicle Instant Lookup",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ecColors.primaryText
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = ecColors.secondaryText)
                    }
                }

                // HSRP-style Indian License Plate Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (ecColors.isDark) Color(0xFF0E2044) else Color(0xFFF8FAFC),
                    border = BorderStroke(1.5.dp, if (decoded.isValid) VehicleRoyalBlue else VehicleDangerRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(64.dp)
                                .background(VehicleIndBadgeBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("●", color = Color(0xFF93C5FD), fontSize = 10.sp)
                                Text(
                                    text = "IND",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = decoded.formattedPlate.ifBlank { decoded.normalizedPlate },
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = ecColors.primaryText
                            )
                            Text(
                                text = if (decoded.isValid) {
                                    "${decoded.rtoCode} · ${decoded.stateName}"
                                } else {
                                    decoded.validationNote
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (decoded.isValid) ecColors.secondaryText else VehicleDangerRed
                            )
                        }
                        IconButton(
                            onClick = {
                                if (copyPlateToClipboard(context, decoded.normalizedPlate)) {
                                    onShowMessage("Copied ${decoded.normalizedPlate} to clipboard")
                                }
                            }
                        ) {
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = "Copy Plate",
                                tint = VehicleRoyalBlue
                            )
                        }
                    }
                }

                if (decoded.isValid) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (ecColors.isDark) Color(0xFF10244D) else Color(0xFFEFF6FF),
                        border = BorderStroke(1.dp, VehicleRoyalBlue.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Decoded RTO & Cached Live Status",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = VehicleRoyalBlue
                            )
                            Text(
                                text = "RTO Office: ${decoded.rtoOfficeName}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = ecColors.primaryText
                            )
                            Text(
                                text = "Region: ${decoded.cityOrDistrict} · ${decoded.stateName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ecColors.secondaryText
                            )
                            if (existingVehicle != null) {
                                Text(
                                    text = "Saved in My Garage: ${existingVehicle.brandModel} (${existingVehicle.vehicleType.label})",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = VehicleActiveGreen
                                )
                            }
                            if (liveRc != null) {
                                Text(
                                    text = "Live RC: ${liveRc.makerModel.ifBlank { liveRc.vehicleClass }} • Owner: ${liveRc.ownerName.ifBlank { "Verified" }} • ${liveRc.rcStatus}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VehicleRoyalBlue
                                )
                            }
                            if (pendingChallans.isNotEmpty()) {
                                Text(
                                    text = "Pending Challans: ${pendingChallans.size} • Total Fine ${formatInr(pendingFineTotal)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = VehicleDangerRed
                                )
                            } else if (liveChallans.isNotEmpty()) {
                                Text(
                                    text = "Challans: All ${liveChallans.size} checked challan(s) settled",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VehicleActiveGreen
                                )
                            }
                            if (livePucc != null) {
                                Text(
                                    text = "Live PUCC: ${livePucc.status} • Valid till ${livePucc.validUpto}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VehicleActiveGreen
                                )
                            }
                        }
                    }

                    Text(
                        text = "Native In-App Live Fetch (Zero WebView)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ecColors.secondaryText
                    )

                    val nativeActions = listOf(
                        Triple(VehiclePortalKind.ECHALLAN, "Fetch Live Traffic e-Challans In-App", Icons.AutoMirrored.Filled.ReceiptLong),
                        Triple(VehiclePortalKind.VAHAN_RC, "Fetch Live Vahan RC Details In-App", Icons.Filled.DirectionsCar),
                        Triple(VehiclePortalKind.PUCC, "Fetch Live PUCC Certificate In-App", Icons.Filled.VerifiedUser),
                        Triple(VehiclePortalKind.VIRTUAL_COURT, "Check Virtual Traffic Court In-App", Icons.Filled.Gavel)
                    )
                    nativeActions.forEach { (kind, label, icon) ->
                        OutlinedButton(
                            onClick = {
                                onOpenPortal(kind, decoded.normalizedPlate)
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VehicleRoyalBlue.copy(alpha = 0.35f)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(icon, contentDescription = null, tint = VehicleRoyalBlue, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = ecColors.primaryText,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, tint = VehicleRoyalBlue, modifier = Modifier.size(14.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onSaveToGarage(decoded.normalizedPlate) },
                            colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (existingVehicle != null) "Edit Garage" else "Add to Garage", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onAskAi("Check pending challans, RC details, and compliance status for vehicle ${decoded.normalizedPlate} (${decoded.rtoOfficeName}).")
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VehicleRoyalBlue),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VehicleRoyalBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ask AI", fontWeight = FontWeight.Bold, color = VehicleRoyalBlue)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddEditVehicleDialog(
    initialVehicle: GarageVehicle? = null,
    prefillPlate: String = "",
    onDismiss: () -> Unit,
    onSave: (GarageVehicle) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var regNo by remember { mutableStateOf(initialVehicle?.registrationNumber ?: normalizeIndianPlate(prefillPlate)) }
    var vehicleType by remember { mutableStateOf(initialVehicle?.vehicleType ?: VehicleType.BIKE) }
    var brandModel by remember { mutableStateOf(initialVehicle?.brandModel ?: "") }
    var ownerName by remember { mutableStateOf(initialVehicle?.ownerName ?: "") }
    var fuelType by remember { mutableStateOf(initialVehicle?.fuelType ?: "Petrol") }
    var insuranceProvider by remember { mutableStateOf(initialVehicle?.insuranceProvider ?: "") }
    var insuranceType by remember { mutableStateOf(initialVehicle?.insurancePolicyType ?: InsurancePolicyType.COMPREHENSIVE) }
    var insurancePolicyNo by remember { mutableStateOf(initialVehicle?.insurancePolicyNumber ?: "") }
    var insuranceExpiry by remember { mutableStateOf(initialVehicle?.insuranceExpiryDate ?: "") }
    var puccExpiry by remember { mutableStateOf(initialVehicle?.puccValidUpto ?: "") }
    var puccCertNo by remember { mutableStateOf(initialVehicle?.puccCertificateNo ?: "") }
    var challanStatus by remember { mutableStateOf(initialVehicle?.challanStatus ?: ChallanStatus.UNCHECKED) }
    var fastagBank by remember { mutableStateOf(initialVehicle?.fastagBank ?: "") }
    var odometerText by remember { mutableStateOf(initialVehicle?.odometerKm?.toString() ?: "") }
    var notes by remember { mutableStateOf(initialVehicle?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showBrandPicker by remember { mutableStateOf(false) }
    var isFetchingLiveRto by remember { mutableStateOf(false) }
    var liveRtoFeedback by remember { mutableStateOf<String?>(null) }
    val dialogScope = rememberCoroutineScope()

    val decoded = remember(regNo) { VehicleReferenceCatalog.decodeIndianPlate(regNo) }
    val isoDateRegex = remember { Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$") }

    if (showBrandPicker) {
        BrandModelPickerDialog(
            initialVehicleType = vehicleType,
            onDismiss = { showBrandPicker = false },
            onSelected = { brand, model, suggestedType ->
                brandModel = "$brand $model"
                vehicleType = suggestedType
                errorMsg = null
                showBrandPicker = false
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VehicleRoyalBlue)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (initialVehicle == null) "Add Vehicle to My Garage" else "Edit Garage Vehicle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = regNo,
                        onValueChange = {
                            regNo = normalizeIndianPlate(it)
                            errorMsg = null
                            liveRtoFeedback = null
                        },
                        label = { Text("Registration Number* (e.g. HR30G2624)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        supportingText = {
                            if (regNo.isNotBlank()) {
                                Text(
                                    text = if (decoded.isValid) "${decoded.rtoCode} · ${decoded.rtoOfficeName}" else decoded.validationNote,
                                    color = if (decoded.isValid) VehicleActiveGreen else VehicleWarningAmber
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = {
                            if (regNo.length < 6) {
                                errorMsg = "Enter a valid Indian registration number first."
                                return@OutlinedButton
                            }
                            isFetchingLiveRto = true
                            liveRtoFeedback = null
                            dialogScope.launch {
                                val res = EVehicleRtoApiClient.fetchUnifiedVehicleDossier(regNo)
                                isFetchingLiveRto = false
                                if (res.isHit && res.rc != null) {
                                    val rc = res.rc
                                    if (rc.makerModel.isNotBlank()) brandModel = rc.makerModel
                                    if (rc.vehicleClass.isNotBlank()) vehicleType = parseVehicleType(rc.vehicleClass)
                                    if (rc.ownerName.isNotBlank()) ownerName = rc.ownerName
                                    if (rc.fuelType.isNotBlank()) fuelType = rc.fuelType
                                    if (rc.insuranceCompany.isNotBlank()) insuranceProvider = rc.insuranceCompany
                                    if (rc.insurancePolicyNo.isNotBlank()) insurancePolicyNo = rc.insurancePolicyNo
                                    parseFlexibleIndianDateToIso(rc.insuranceValidUpto)?.let { insuranceExpiry = it }
                                    parseFlexibleIndianDateToIso(res.pucc?.validUpto ?: rc.puccValidUpto)?.let { puccExpiry = it }
                                    (res.pucc?.certificateNumber?.takeIf { it.isNotBlank() } ?: rc.puccNumber.takeIf { it.isNotBlank() })?.let {
                                        puccCertNo = it
                                    }
                                    if (res.challansVerified) {
                                        challanStatus = if (res.challans.any { it.isPending }) ChallanStatus.PENDING else ChallanStatus.SETTLED
                                    }
                                    liveRtoFeedback = "Auto-filled live RTO details for ${formatIndianPlate(regNo)}!"
                                } else {
                                    liveRtoFeedback = res.statusMessage
                                }
                            }
                        },
                        enabled = regNo.length >= 6 && !isFetchingLiveRto,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, VehicleActiveGreen.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isFetchingLiveRto) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = VehicleActiveGreen)
                            Spacer(Modifier.width(8.dp))
                            Text("Fetching Live RTO Details…", fontWeight = FontWeight.Bold, color = VehicleActiveGreen)
                        } else {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = VehicleActiveGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Fetch Live RTO RC & Insurance Auto-Fill", fontWeight = FontWeight.Bold, color = VehicleActiveGreen)
                        }
                    }
                    liveRtoFeedback?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.labelSmall, color = VehicleRoyalBlue)
                    }

                    Text("Vehicle Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ecColors.primaryText)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VehicleType.entries.forEach { type ->
                            FilterChip(
                                selected = vehicleType == type,
                                onClick = { vehicleType = type },
                                label = { Text(type.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = brandModel,
                            onValueChange = { brandModel = it; errorMsg = null },
                            label = { Text("Make & Model* (e.g. TVS SPORT, Hyundai Creta)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { showBrandPicker = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp)
                        ) {
                            Text("Pick\nBrand", fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = { Text("Owner Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fuelType,
                            onValueChange = { fuelType = it },
                            label = { Text("Fuel") },
                            singleLine = true,
                            modifier = Modifier.weight(0.75f)
                        )
                    }

                    HorizontalDivider(color = ecColors.cardBorder)
                    Text("Insurance Details", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VehicleRoyalBlue)

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InsurancePolicyType.entries.forEach { t ->
                            FilterChip(
                                selected = insuranceType == t,
                                onClick = { insuranceType = t },
                                label = { Text(t.label) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = insuranceProvider,
                            onValueChange = { insuranceProvider = it },
                            label = { Text("Insurer") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = insuranceExpiry,
                            onValueChange = { insuranceExpiry = it.trim() },
                            label = { Text("Expiry (YYYY-MM-DD)") },
                            placeholder = { Text("2027-01-15") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = insurancePolicyNo,
                        onValueChange = { insurancePolicyNo = it },
                        label = { Text("Policy Number (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider(color = ecColors.cardBorder)
                    Text("PUCC, Challan & FASTag", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VehicleRoyalBlue)

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = puccExpiry,
                            onValueChange = { puccExpiry = it.trim() },
                            label = { Text("PUCC Valid Upto") },
                            placeholder = { Text("2027-06-30") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = puccCertNo,
                            onValueChange = { puccCertNo = it },
                            label = { Text("PUCC Cert No.") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChallanStatus.entries.forEach { st ->
                            FilterChip(
                                selected = challanStatus == st,
                                onClick = { challanStatus = st },
                                label = { Text("Challan: ${st.label}") }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = fastagBank,
                            onValueChange = { fastagBank = it },
                            label = { Text("FASTag Bank") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = odometerText,
                            onValueChange = { odometerText = it.filter { ch -> ch.isDigit() }.take(7) },
                            label = { Text("Odometer (km)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Service / Compliance Notes") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    errorMsg?.takeIf { it.isNotBlank() }?.let { msg ->
                        Text(
                            text = msg,
                            color = VehicleDangerRed,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                HorizontalDivider(color = ecColors.cardBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val cleanReg = normalizeIndianPlate(regNo)
                            if (cleanReg.length < 4) {
                                errorMsg = "Enter a valid registration number (e.g. HR30AB1234)."
                                return@Button
                            }
                            if (brandModel.isBlank()) {
                                errorMsg = "Enter the vehicle make & model (e.g. TVS SPORT)."
                                return@Button
                            }
                            if (insuranceExpiry.isNotBlank() && !isoDateRegex.matches(insuranceExpiry)) {
                                errorMsg = "Insurance expiry date must be YYYY-MM-DD (e.g. 2027-01-15)."
                                return@Button
                            }
                            if (puccExpiry.isNotBlank() && !isoDateRegex.matches(puccExpiry)) {
                                errorMsg = "PUCC valid upto date must be YYYY-MM-DD (e.g. 2027-06-30)."
                                return@Button
                            }
                            val now = System.currentTimeMillis()
                            val saved = (initialVehicle ?: GarageVehicle(createdAtMillis = now)).copy(
                                registrationNumber = cleanReg,
                                vehicleType = vehicleType,
                                brandModel = brandModel.trim(),
                                ownerName = ownerName.trim().takeIf { it.isNotBlank() },
                                fuelType = fuelType.trim().takeIf { it.isNotBlank() },
                                rtoCode = decoded.rtoCode.takeIf { it.isNotBlank() },
                                rtoOfficeName = decoded.rtoOfficeName.takeIf { it.isNotBlank() },
                                insuranceProvider = insuranceProvider.trim().takeIf { it.isNotBlank() },
                                insurancePolicyType = insuranceType,
                                insurancePolicyNumber = insurancePolicyNo.trim().takeIf { it.isNotBlank() },
                                insuranceExpiryDate = insuranceExpiry.trim().takeIf { it.isNotBlank() },
                                puccValidUpto = puccExpiry.trim().takeIf { it.isNotBlank() },
                                puccCertificateNo = puccCertNo.trim().takeIf { it.isNotBlank() },
                                challanStatus = challanStatus,
                                fastagBank = fastagBank.trim().takeIf { it.isNotBlank() },
                                odometerKm = odometerText.toIntOrNull(),
                                notes = notes.trim().takeIf { it.isNotBlank() },
                                updatedAtMillis = now
                            )
                            onSave(saved)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.3f).height(48.dp)
                    ) {
                        Text(if (initialVehicle == null) "Save Vehicle" else "Update Vehicle", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DrivingExamDialog(onDismiss: () -> Unit) {
    val ecColors = LocalECourtsColors.current
    val questions = remember { VehicleReferenceCatalog.drivingExamQuestions }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.86f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(VehicleRoyalBlue).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Practice Driving Exam (LL)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Sarathi Parivahan Pattern · Pass mark 9/${questions.size}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                if (finished) {
                    val passed = score >= 9
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (passed) VehicleActiveGreen else VehicleWarningAmber,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (passed) "Passed Mock Test!" else "Keep Practising",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ecColors.primaryText
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "You scored $score out of ${questions.size} (${(score * 100) / questions.size}%)",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            color = VehicleRoyalBlue
                        )
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = {
                                currentIndex = 0
                                selectedOption = null
                                score = 0
                                finished = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Retake Practice Exam", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    val q = questions[currentIndex]
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Question ${currentIndex + 1} of ${questions.size}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = VehicleRoyalBlue)
                            Text("Score: $score", style = MaterialTheme.typography.labelLarge, fontFamily = FontFamily.Monospace, color = VehicleActiveGreen)
                        }
                        LinearProgressIndicator(
                            progress = { (currentIndex + 1f) / questions.size.toFloat() },
                            color = VehicleRoyalBlue,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                        )
                        Text(
                            text = q.question,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ecColors.primaryText
                        )
                        q.options.forEachIndexed { idx, opt ->
                            val isChosen = selectedOption == idx
                            val isCorrect = idx == q.correctIndex
                            val borderColor = when {
                                selectedOption == null -> ecColors.cardBorder
                                isCorrect -> VehicleActiveGreen
                                isChosen -> VehicleDangerRed
                                else -> ecColors.cardBorder.copy(alpha = 0.5f)
                            }
                            val bgColor = when {
                                selectedOption == null -> ecColors.surfaceVariant
                                isCorrect -> VehicleActiveGreen.copy(alpha = 0.14f)
                                isChosen -> VehicleDangerRed.copy(alpha = 0.14f)
                                else -> ecColors.surfaceVariant.copy(alpha = 0.5f)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bgColor,
                                border = BorderStroke(1.5.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = selectedOption == null) {
                                        selectedOption = idx
                                        if (idx == q.correctIndex) score++
                                    }
                            ) {
                                Text(
                                    text = "${('A' + idx)}. $opt",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isChosen || (selectedOption != null && isCorrect)) FontWeight.Bold else FontWeight.Normal,
                                    color = ecColors.primaryText,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }

                        if (selectedOption != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VehicleRoyalBlue.copy(alpha = 0.1f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = q.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ecColors.primaryText,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            enabled = selectedOption != null,
                            onClick = {
                                if (currentIndex < questions.lastIndex) {
                                    currentIndex++
                                    selectedOption = null
                                } else {
                                    finished = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(if (currentIndex < questions.lastIndex) "Next Question" else "See Final Score", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoadSignsAndDlDialog(onDismiss: () -> Unit) {
    val ecColors = LocalECourtsColors.current
    var selectedCategory by remember { mutableStateOf<RoadSignCategory?>(null) }
    var search by remember { mutableStateOf("") }
    val filtered = remember(selectedCategory, search) {
        VehicleReferenceCatalog.roadSigns.filter { sign ->
            (selectedCategory == null || sign.category == selectedCategory) &&
                (search.isBlank() || sign.title.contains(search, true) || sign.description.contains(search, true))
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.86f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(VehicleRoyalBlue).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Indian Road Signs & DL Guide", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White) }
                }

                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search road sign or rule…") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All") })
                        RoadSignCategory.entries.forEach { cat ->
                            FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat.label) })
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { sign ->
                        val signTint = when (sign.category) {
                            RoadSignCategory.MANDATORY -> VehicleDangerRed
                            RoadSignCategory.CAUTIONARY -> VehicleWarningAmber
                            RoadSignCategory.INFORMATORY -> VehicleRoyalBlue
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ecColors.surfaceVariant,
                            border = BorderStroke(1.dp, ecColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(signTint.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = sign.symbolText,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = if (sign.symbolText.length > 2) 11.sp else 20.sp,
                                        color = signTint,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sign.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                                    Text(sign.category.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = signTint)
                                    Text(sign.description, style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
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
fun TrafficPenaltiesDialog(
    onDismiss: () -> Unit,
    onOpenVirtualCourt: () -> Unit,
    onAskAi: (String) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        if (query.isBlank()) VehicleReferenceCatalog.trafficPenalties
        else VehicleReferenceCatalog.trafficPenalties.filter {
            it.offence.contains(query, true) || it.section.contains(query, true) || it.category.contains(query, true)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.88f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(VehicleRoyalBlue).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("MV Act Traffic Rules & Fines", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Motor Vehicles (Amendment) Act, 2019", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White) }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search helmet, PUCC, Sec 184, insurance…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                )

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ecColors.surfaceVariant,
                            border = BorderStroke(1.dp, ecColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.section, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = VehicleRoyalBlue)
                                    Text(item.category, style = MaterialTheme.typography.labelSmall, color = ecColors.secondaryText)
                                }
                                Text(item.offence, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                                Text(item.penalty, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = VehicleDangerRed)
                                Text(item.legalTip, style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onDismiss(); onOpenVirtualCourt() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("Virtual Court", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onDismiss()
                            onAskAi("How can I contest or settle a pending traffic challan in Virtual Court or National Lok Adalat?")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.2f).height(46.dp)
                    ) {
                        Text("Ask AI Legal Help", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun RtoDirectoryDialog(onDismiss: () -> Unit) {
    val ecColors = LocalECourtsColors.current
    var query by remember { mutableStateOf("") }
    val results = remember(query) { VehicleReferenceCatalog.searchRtoDirectory(query) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.86f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(VehicleRoyalBlue).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Indian RTO Office Directory", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White) }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search code (HR30, DL01, MH12) or city…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                )

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(results, key = { it.rtoCode }) { rto ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ecColors.surfaceVariant,
                            border = BorderStroke(1.dp, ecColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = VehicleRoyalBlue.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = rto.rtoCode,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VehicleRoyalBlue,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rto.officeName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                                    Text("${rto.cityOrDistrict} · ${rto.stateName}", style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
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
fun ResaleEstimatorDialog(
    garageVehicles: List<GarageVehicle> = emptyList(),
    onDismiss: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var vehicleType by remember { mutableStateOf(VehicleType.BIKE) }
    var selectedBrandModel by remember { mutableStateOf("") }
    var showBrandPicker by remember { mutableStateOf(false) }
    var priceText by remember { mutableStateOf("") }
    var ageYears by remember { mutableFloatStateOf(3f) }
    var odometerKm by remember { mutableFloatStateOf(25000f) }
    var conditionTier by remember { mutableIntStateOf(1) }

    if (showBrandPicker) {
        BrandModelPickerDialog(
            initialVehicleType = vehicleType,
            onDismiss = { showBrandPicker = false },
            onSelected = { brand, model, suggestedType ->
                selectedBrandModel = "$brand $model"
                vehicleType = suggestedType
                showBrandPicker = false
            }
        )
    }

    val enteredPrice = priceText.toIntOrNull()?.takeIf { it >= 10_000 }
    val estimate = remember(vehicleType, enteredPrice, ageYears, odometerKm, conditionTier) {
        enteredPrice?.let { base ->
            VehicleReferenceCatalog.estimateResaleValue(
                vehicleType = vehicleType,
                exShowroomPriceInr = base,
                ageYears = ageYears.toInt(),
                odometerKm = odometerKm.toInt(),
                conditionTier = conditionTier
            )
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth(0.95f).heightIn(max = 690.dp)
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(VehicleRoyalBlue).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("IRDAI GR-8 IDV & Resale Calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Indian Motor Tariff Statutory Depreciation", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White) }
                }

                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (garageVehicles.isNotEmpty()) {
                        Text("Pick from My Garage (RTO-Synced)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = VehicleRoyalBlue)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            garageVehicles.forEach { gv ->
                                FilterChip(
                                    selected = selectedBrandModel.contains(gv.registrationNumber, ignoreCase = true),
                                    onClick = {
                                        selectedBrandModel = "${gv.brandModel} (${formatIndianPlate(gv.registrationNumber)})"
                                        vehicleType = gv.vehicleType
                                        gv.odometerKm?.let { odometerKm = it.toFloat().coerceIn(1000f, 150000f) }
                                        gv.registrationDate?.take(4)?.toIntOrNull()?.let { regYear ->
                                            val years = (LocalDate.now().year - regYear).coerceIn(0, 15)
                                            ageYears = years.toFloat()
                                        }
                                    },
                                    label = { Text(formatIndianPlate(gv.registrationNumber), style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(VehicleType.CAR, VehicleType.BIKE, VehicleType.SCOOTER).forEach { vt ->
                            FilterChip(
                                selected = vehicleType == vt,
                                onClick = { vehicleType = vt },
                                label = { Text(vt.label) }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showBrandPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (selectedBrandModel.isBlank()) "Select Brand & Model (Optional)" else "Selected: $selectedBrandModel (Change)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() }.take(8) },
                        label = { Text("Your Invoice / Ex-Showroom Price (₹)*") },
                        placeholder = { Text("Enter actual purchase ex-showroom price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Vehicle Age: ${ageYears.toInt()} years", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ecColors.primaryText)
                    Slider(value = ageYears, onValueChange = { ageYears = it }, valueRange = 0f..15f, steps = 14)

                    Text("Odometer: ${odometerKm.toInt()} km", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ecColors.primaryText)
                    Slider(value = odometerKm, onValueChange = { odometerKm = it }, valueRange = 1000f..150000f)

                    Text("Condition", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ecColors.primaryText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Fair", 1 to "Good", 2 to "Excellent").forEach { (tier, label) ->
                            FilterChip(selected = conditionTier == tier, onClick = { conditionTier = tier }, label = { Text(label) })
                        }
                    }

                    if (estimate != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VehicleRoyalBlue.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, VehicleRoyalBlue.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("IRDAI GR-8 Estimated Resale / IDV Range", style = MaterialTheme.typography.labelMedium, color = VehicleRoyalBlue, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${formatInr(estimate.lowPriceInr)} – ${formatInr(estimate.highPriceInr)}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ecColors.primaryText
                                )
                                Text(
                                    text = "Fair Market Midpoint: ${formatInr(estimate.fairPriceInr)} (${estimate.depreciationPercent}% depreciation)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VehicleActiveGreen
                                )
                                Text(estimate.notes, style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ecColors.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Enter your vehicle's actual ex-showroom / invoice price above (min ₹10,000) to compute IRDAI GR-8 statutory depreciation without dummy placeholder values.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ecColors.secondaryText,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VehicleCityPickerDialog(
    currentCity: String,
    onDismiss: () -> Unit,
    onSelectCity: (String) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var query by remember { mutableStateOf("") }
    val cities = remember(query) {
        if (query.isBlank()) VehicleReferenceCatalog.popularCities
        else VehicleReferenceCatalog.popularCities.filter { it.contains(query, true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Select City / RTO Region", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search city or type custom city…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(cities) { city ->
                        val selected = city.equals(currentCity, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) VehicleRoyalBlue.copy(alpha = 0.14f) else Color.Transparent,
                            modifier = Modifier.fillMaxWidth().clickable { onSelectCity(city) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(city, style = MaterialTheme.typography.bodyMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = ecColors.primaryText)
                                if (selected) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VehicleRoyalBlue, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                if (query.isNotBlank() && cities.none { it.equals(query.trim(), true) }) {
                    Button(
                        onClick = { onSelectCity(query.trim()) },
                        colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Use \"${query.trim()}\"")
                    }
                }
            }
        }
    }
}

@Composable
fun VehicleProfileDialog(
    userName: String?,
    userEmail: String?,
    selectedCity: String,
    garageCount: Int,
    remindersCount: Int,
    onDismiss: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onOpenDrivingExam: () -> Unit,
    onOpenPenalties: () -> Unit,
    onOpenRtoDirectory: () -> Unit,
    onSwitchToECourts: () -> Unit,
    onOpenAiChat: () -> Unit,
    onSignOut: () -> Unit
) {
    val ecColors = LocalECourtsColors.current

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth(0.95f).fillMaxHeight(0.88f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(VehicleDeepBlue, VehicleRoyalBlue)))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("My Profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                            IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White) }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                            Column {
                                Text(userName?.takeIf { it.isNotBlank() } ?: "eVehicle User", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(userEmail?.takeIf { it.isNotBlank() } ?: "Signed in with Google", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                                Text("City: $selectedCity", style = MaterialTheme.typography.labelSmall, color = Color(0xFFBFDBFE))
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Quick 2-column cards matching Profile reference screenshot
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ProfileQuickCard(
                            icon = Icons.Filled.DirectionsCar,
                            title = "My Garage",
                            subtitle = "$garageCount saved",
                            onClick = { onDismiss(); onOpenGarage() },
                            modifier = Modifier.weight(1f)
                        )
                        ProfileQuickCard(
                            icon = Icons.Filled.NotificationsActive,
                            title = "My Reminders",
                            subtitle = "$remindersCount active",
                            onClick = { onDismiss(); onOpenReminders() },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Workspace & Services", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ecColors.secondaryText)
                    ProfileMenuRow(Icons.Filled.Balance, "Switch to eCourts Workspace", "Case Status, Cause List & My Cases") { onDismiss(); onSwitchToECourts() }
                    ProfileMenuRow(Icons.Filled.AutoAwesome, "Open Dual-Domain AI Chat", "Ask court & vehicle questions together") { onDismiss(); onOpenAiChat() }
                    ProfileMenuRow(Icons.Filled.LocationCity, "Change City / RTO ($selectedCity)", "Customize local RTO highlights") { onDismiss(); onOpenCityPicker() }

                    Text("Explore & Resources", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ecColors.secondaryText)
                    ProfileMenuRow(Icons.Filled.TwoWheeler, "Practice Driving Exam", "15-question Sarathi LL mock test") { onDismiss(); onOpenDrivingExam() }
                    ProfileMenuRow(Icons.Filled.Security, "MV Act Traffic Penalties", "Official sections & Lok Adalat tips") { onDismiss(); onOpenPenalties() }
                    ProfileMenuRow(Icons.AutoMirrored.Filled.HelpOutline, "RTO Office Directory", "Search any Indian RTO code") { onDismiss(); onOpenRtoDirectory() }

                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { onDismiss(); onSignOut() },
                        border = BorderStroke(1.dp, VehicleDangerRed.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = VehicleDangerRed)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out", fontWeight = FontWeight.Bold, color = VehicleDangerRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileQuickCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ecColors.surfaceVariant,
        border = BorderStroke(1.dp, ecColors.cardBorder),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = VehicleRoyalBlue, modifier = Modifier.size(24.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ecColors.secondaryText)
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ecColors.surfaceVariant,
        border = BorderStroke(1.dp, ecColors.cardBorder),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = VehicleRoyalBlue, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = ecColors.primaryText)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForwardIos, contentDescription = null, tint = ecColors.secondaryText, modifier = Modifier.size(14.dp))
        }
    }
}
