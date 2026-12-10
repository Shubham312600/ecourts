package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Signpost
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.data.ActiveVehicleToolModal
import com.example.data.ChallanPortalEngine
import com.example.data.GarageVehicle
import com.example.data.LiveChallanRecord
import com.example.data.LiveCityFuelRate
import com.example.data.LiveDlRecord
import com.example.data.LivePuccRecord
import com.example.data.LiveVahanRcRecord
import com.example.data.NativeVehicleServiceTab
import com.example.data.VehicleLiveFetchState
import com.example.data.VehicleReferenceCatalog
import com.example.data.formatIndianPlate
import com.example.data.normalizeIndianPlate
import com.example.ui.components.CaptchaPasteSideButton
import com.example.ui.components.ClearCaptchaDisplaySection
import com.example.ui.theme.LocalECourtsColors
import kotlin.math.roundToInt

private val VIRTUAL_COURT_STATES = listOf(
    "Haryana", "Delhi", "Uttar Pradesh", "Maharashtra", "Karnataka",
    "Rajasthan", "Gujarat", "Tamil Nadu", "Punjab", "West Bengal",
    "Kerala", "Madhya Pradesh", "Bihar", "Chandigarh", "Assam", "Odisha",
    "Telangana", "Andhra Pradesh", "Himachal Pradesh", "Uttarakhand",
    "Jharkhand", "Chhattisgarh", "Goa", "Jammu and Kashmir", "Puducherry"
)

private data class FastagBankInfo(
    val bankName: String,
    val upiHandle: String,
    val helpline: String,
    val missedCall: String
)

private val FASTAG_BANK_DIRECTORY = listOf(
    FastagBankInfo("ICICI Bank", "icici", "1800-210-0104", "8010928888"),
    FastagBankInfo("HDFC Bank", "hdfcbank", "1800-120-1243", "7208053999"),
    FastagBankInfo("State Bank of India (SBI)", "sbi", "1800-11-0018", "7208820019"),
    FastagBankInfo("Axis Bank", "axisbank", "1800-419-8585", "1800-419-8585"),
    FastagBankInfo("IDFC FIRST Bank", "idfcfirst", "1800-266-9970", "1800-266-9970"),
    FastagBankInfo("Kotak Mahindra Bank", "kotak", "1800-266-6666", "1800-266-6666"),
    FastagBankInfo("Airtel Payments Bank", "airtel", "400 / 88006-88006", "8800688006"),
    FastagBankInfo("IndusInd Bank", "indus", "1860-267-7777", "1860-267-7777"),
    FastagBankInfo("Bajaj Pay FASTag", "bajaj", "1800-209-4500", "1800-209-4500")
)

private fun copyAnyTextToClipboard(context: Context, label: String, text: String): Boolean {
    if (text.isBlank()) return false
    return runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        true
    }.getOrDefault(false)
}

/**
 * 100% Native In-App eVehicle Live Control Center.
 * Fetches live official Parivahan e-Challan, Vahan RC, PUCC, Virtual Traffic Court, and Sarathi DL
 * data completely in-app via the invisible headless EVehicleLiveBridge — zero visible WebViews!
 */
@Composable
fun NativeVehicleLiveCenterDialog(
    state: VehicleLiveFetchState,
    garageVehicles: List<GarageVehicle>,
    onDismiss: () -> Unit,
    onSelectService: (NativeVehicleServiceTab) -> Unit,
    onUpdatePlate: (String) -> Unit,
    onUpdateChallanSearchMode: (String) -> Unit,
    onUpdateChallanNumber: (String) -> Unit,
    onUpdateDlNumber: (String) -> Unit,
    onUpdateDlDob: (String) -> Unit,
    onUpdateLast5Chassis: (String) -> Unit,
    onUpdateVirtualCourtState: (String) -> Unit,
    onSelectChallanEngine: (ChallanPortalEngine) -> Unit = {},
    onSelectVirtualCourtDepartment: (String) -> Unit = {},
    onUpdateCaptchaInput: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    onSubmitLookup: () -> Unit,
    onInstantLookupPlate: (String) -> Unit = {},
    onInstantLookupChallanNumber: (String) -> Unit = {},
    onInstantLookupDl: (String, String) -> Unit = { _, _ -> },
    onMarkChallanSettled: (String, String) -> Unit,
    onSyncLiveDataToGarage: (String) -> Unit,
    onSchedulePuccReminder: (String, String) -> Unit,
    onOpenTool: (ActiveVehicleToolModal) -> Unit,
    onAskAi: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenInteractivePortal: (NativeVehicleServiceTab) -> Unit = {}
) {
    val ecColors = LocalECourtsColors.current
    val context = LocalContext.current
    val normalizedPlate = normalizeIndianPlate(state.registrationNumber)
    val decoded = remember(normalizedPlate) { VehicleReferenceCatalog.decodeIndianPlate(normalizedPlate) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ecColors.canvasBackground,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.93f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(VehicleDeepBlue, VehicleRoyalBlue, Color(0xFF0E7490))))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "eVehicle Live Control Center",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "Instant RTO Lookup (No CAPTCHA) • Official Govt Fallback • AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFDBEAFE)
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                // 6 Native Service Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ecColors.cardSurface)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NativeVehicleServiceTab.entries.forEach { tab ->
                        FilterChip(
                            selected = state.activeService == tab,
                            onClick = { onSelectService(tab) },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (state.activeService == tab) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }
                HorizontalDivider(color = ecColors.cardBorder)

                // Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Quick-Pick My Garage Vehicle Chips (for plate-based tabs)
                    if (garageVehicles.isNotEmpty() && state.activeService != NativeVehicleServiceTab.DRIVING_LICENCE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            garageVehicles.forEach { v ->
                                val plate = normalizeIndianPlate(v.registrationNumber)
                                val selected = plate.equals(normalizedPlate, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdatePlate(plate) },
                                    label = {
                                        Text(
                                            "${formatIndianPlate(plate)} · ${v.brandModel.take(14)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                )
                            }
                        }
                    }

                    when (state.activeService) {
                        NativeVehicleServiceTab.ECHALLAN -> EChallanNativeSection(
                            state = state,
                            normalizedPlate = normalizedPlate,
                            decoded = decoded,
                            onUpdatePlate = onUpdatePlate,
                            onSelectChallanEngine = onSelectChallanEngine,
                            onUpdateVirtualCourtState = onUpdateVirtualCourtState,
                            onSelectVirtualCourtDepartment = onSelectVirtualCourtDepartment,
                            onUpdateSearchMode = onUpdateChallanSearchMode,
                            onUpdateChallanNumber = onUpdateChallanNumber,
                            onUpdateDlNumber = onUpdateDlNumber,
                            onUpdateLast5Chassis = onUpdateLast5Chassis,
                            onUpdateCaptchaInput = onUpdateCaptchaInput,
                            onRefreshCaptcha = onRefreshCaptcha,
                            onSubmitLookup = onSubmitLookup,
                            onInstantLookupPlate = onInstantLookupPlate,
                            onInstantLookupChallanNumber = onInstantLookupChallanNumber,
                            onMarkChallanSettled = onMarkChallanSettled,
                            onSyncLiveDataToGarage = onSyncLiveDataToGarage,
                            onAskAi = { prompt ->
                                onDismiss()
                                onAskAi(prompt)
                            },
                            onShowMessage = onShowMessage,
                            context = context
                        )

                        NativeVehicleServiceTab.VAHAN_RC -> VahanRcNativeSection(
                            state = state,
                            normalizedPlate = normalizedPlate,
                            decoded = decoded,
                            onUpdatePlate = onUpdatePlate,
                            onUpdateCaptchaInput = onUpdateCaptchaInput,
                            onRefreshCaptcha = onRefreshCaptcha,
                            onSubmitLookup = onSubmitLookup,
                            onInstantLookupPlate = onInstantLookupPlate,
                            onSwitchToChallan = { onSelectService(NativeVehicleServiceTab.ECHALLAN) },
                            onSwitchToPucc = { onSelectService(NativeVehicleServiceTab.PUCC) },
                            onSyncLiveDataToGarage = onSyncLiveDataToGarage,
                            onAskAi = { prompt ->
                                onDismiss()
                                onAskAi(prompt)
                            }
                        )

                        NativeVehicleServiceTab.PUCC -> PuccNativeSection(
                            state = state,
                            normalizedPlate = normalizedPlate,
                            decoded = decoded,
                            onUpdatePlate = onUpdatePlate,
                            onUpdateLast5Chassis = onUpdateLast5Chassis,
                            onUpdateCaptchaInput = onUpdateCaptchaInput,
                            onRefreshCaptcha = onRefreshCaptcha,
                            onSubmitLookup = onSubmitLookup,
                            onInstantLookupPlate = onInstantLookupPlate,
                            onSyncLiveDataToGarage = onSyncLiveDataToGarage,
                            onSchedulePuccReminder = onSchedulePuccReminder,
                            onAskAi = { prompt ->
                                onDismiss()
                                onAskAi(prompt)
                            }
                        )

                        NativeVehicleServiceTab.VIRTUAL_COURT -> VirtualCourtNativeSection(
                            state = state,
                            normalizedPlate = normalizedPlate,
                            onUpdatePlate = onUpdatePlate,
                            onUpdateChallanNumber = onUpdateChallanNumber,
                            onUpdateState = onUpdateVirtualCourtState,
                            onSelectDepartment = onSelectVirtualCourtDepartment,
                            onUpdateCaptchaInput = onUpdateCaptchaInput,
                            onRefreshCaptcha = onRefreshCaptcha,
                            onSubmitLookup = onSubmitLookup,
                            onMarkChallanSettled = onMarkChallanSettled,
                            onSyncLiveDataToGarage = onSyncLiveDataToGarage,
                            onAskAi = { prompt ->
                                onDismiss()
                                onAskAi(prompt)
                            },
                            onShowMessage = onShowMessage,
                            context = context
                        )

                        NativeVehicleServiceTab.FASTAG -> FastagNativeSection(
                            state = state,
                            garageVehicles = garageVehicles,
                            activePlate = normalizedPlate,
                            onInstantVerifyPlate = onInstantLookupPlate,
                            onOpenOfficialFastagPortal = { onOpenInteractivePortal(NativeVehicleServiceTab.FASTAG) },
                            onAskAi = { prompt ->
                                onDismiss()
                                onAskAi(prompt)
                            },
                            onShowMessage = onShowMessage,
                            context = context
                        )

                        NativeVehicleServiceTab.DRIVING_LICENCE -> SarathiDlNativeSection(
                            state = state,
                            onUpdateDlNumber = onUpdateDlNumber,
                            onUpdateDlDob = onUpdateDlDob,
                            onUpdateCaptchaInput = onUpdateCaptchaInput,
                            onRefreshCaptcha = onRefreshCaptcha,
                            onSubmitLookup = onSubmitLookup,
                            onInstantLookupDl = onInstantLookupDl,
                            onOpenDrivingExam = {
                                onDismiss()
                                onOpenTool(ActiveVehicleToolModal.DRIVING_EXAM)
                            },
                            onOpenRoadSigns = {
                                onDismiss()
                                onOpenTool(ActiveVehicleToolModal.ROAD_SIGNS)
                            },
                            onAskAi = { prompt ->
                                onDismiss()
                                onAskAi(prompt)
                            }
                        )
                    }

                    // Compact Official Portal Interactive Sync footer (for OTP-gated portals when instant lookup misses)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (ecColors.isDark) Color(0xFF10244D) else Color(0xFFEFF6FF),
                        border = BorderStroke(1.dp, VehicleRoyalBlue.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Need direct Govt Portal / OTP login?",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = VehicleRoyalBlue
                                )
                                Text(
                                    text = "Open interactive Parivahan/Virtual Court session to sync directly into eVehicle.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ecColors.secondaryText
                                )
                            }
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenInteractivePortal(state.activeService)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Official Sync", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EChallanNativeSection(
    state: VehicleLiveFetchState,
    normalizedPlate: String,
    decoded: com.example.data.DecodedIndianPlate,
    onUpdatePlate: (String) -> Unit,
    onSelectChallanEngine: (ChallanPortalEngine) -> Unit,
    onUpdateVirtualCourtState: (String) -> Unit,
    onSelectVirtualCourtDepartment: (String) -> Unit,
    onUpdateSearchMode: (String) -> Unit,
    onUpdateChallanNumber: (String) -> Unit,
    onUpdateDlNumber: (String) -> Unit,
    onUpdateLast5Chassis: (String) -> Unit,
    onUpdateCaptchaInput: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    onSubmitLookup: () -> Unit,
    onInstantLookupPlate: (String) -> Unit,
    onInstantLookupChallanNumber: (String) -> Unit,
    onMarkChallanSettled: (String, String) -> Unit,
    onSyncLiveDataToGarage: (String) -> Unit,
    onAskAi: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    context: Context
) {
    val ecColors = LocalECourtsColors.current

    val plateChallans = remember(state.fetchedChallansByPlate, normalizedPlate) {
        if (normalizedPlate.isNotBlank()) {
            state.fetchedChallansByPlate[normalizedPlate].orEmpty()
        } else {
            state.fetchedChallansByPlate.values.flatten()
        }
    }
    val pendingList = plateChallans.filter { it.isPending }
    val totalPendingFine = pendingList.sumOf { it.fineAmountInr }
    val isPlateOnlyEngine = state.challanEngine == ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY
    val verifiedNote = if (normalizedPlate.isNotBlank()) state.lastChallanCheckByPlate[normalizedPlate] else null
    val liveRcForPlate = if (normalizedPlate.isNotBlank()) state.fetchedRcByPlate[normalizedPlate] else null
    var userExpandedFallback by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(state.errorMessage) {
        if (!state.errorMessage.isNullOrBlank()) userExpandedFallback = true
    }
    val fallbackExpanded = userExpandedFallback ?: (
        state.captchaBitmap != null ||
            state.isCaptchaLoading ||
            !state.errorMessage.isNullOrBlank()
    )

    // Primary No-CAPTCHA-First Card (just like Play Store "Vehicle Info")
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ecColors.cardSurface,
        border = BorderStroke(1.2.dp, VehicleActiveGreen.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = VehicleActiveGreen, modifier = Modifier.size(16.dp))
                Text(
                    text = "Instant RTO Challan & RC Search • No CAPTCHA",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = VehicleActiveGreen
                )
            }

            if (isPlateOnlyEngine || state.challanSearchMode == "VEHICLE") {
                OutlinedTextField(
                    value = state.registrationNumber,
                    onValueChange = { onUpdatePlate(normalizeIndianPlate(it)) },
                    label = { Text("Vehicle RC / Number Plate (e.g. HR30G2624)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    supportingText = {
                        if (normalizedPlate.isNotBlank()) {
                            Text(
                                text = if (decoded.isValid) "${decoded.rtoCode} · ${decoded.rtoOfficeName}" else decoded.validationNote,
                                color = if (decoded.isValid) VehicleActiveGreen else VehicleWarningAmber
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else if (state.challanSearchMode == "CHALLAN") {
                OutlinedTextField(
                    value = state.challanNumberInput,
                    onValueChange = onUpdateChallanNumber,
                    label = { Text("Official Challan Number") },
                    placeholder = { Text("e.g. HR1234562401010001") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = state.dlNumberInput,
                    onValueChange = onUpdateDlNumber,
                    label = { Text("Driving Licence Number") },
                    placeholder = { Text("e.g. HR3020180012345") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Primary Hero CTA: Zero-CAPTCHA Instant Live RTO Lookup
            if (isPlateOnlyEngine || state.challanSearchMode == "VEHICLE" || state.challanSearchMode == "CHALLAN") {
                val canInstant = if (!isPlateOnlyEngine && state.challanSearchMode == "CHALLAN") {
                    state.challanNumberInput.length >= 6
                } else {
                    normalizedPlate.length >= 6
                }
                Button(
                    onClick = {
                        if (!isPlateOnlyEngine && state.challanSearchMode == "CHALLAN") {
                            onInstantLookupChallanNumber(state.challanNumberInput)
                        } else {
                            onInstantLookupPlate(normalizedPlate)
                        }
                    },
                    enabled = canInstant && !state.isInstantRtoLookupLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = VehicleActiveGreen, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    if (state.isInstantRtoLookupLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Fetching Live RTO Challans & RC…", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (!isPlateOnlyEngine && state.challanSearchMode == "CHALLAN") {
                                "Search Challan by Number"
                            } else {
                                "Search Live Challans & RC"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!state.instantRtoStatusBanner.isNullOrBlank()) {
                    Text(
                        text = state.instantRtoStatusBanner,
                        style = MaterialTheme.typography.labelSmall,
                        color = ecColors.secondaryText
                    )
                }
            }
        }
    }

    // Show live RTO Challan Summary & Results immediately right below the search card!
    ChallanResultsBlock(
        plateLabel = if (normalizedPlate.isNotBlank()) formatIndianPlate(normalizedPlate) else "All Vehicles",
        challans = plateChallans,
        pendingCount = pendingList.size,
        totalPendingFine = totalPendingFine,
        verifiedCheckNote = verifiedNote,
        onSyncToGarage = if (normalizedPlate.isNotBlank()) ({ onSyncLiveDataToGarage(normalizedPlate) }) else null,
        onMarkSettled = { challanNo ->
            if (normalizedPlate.isNotBlank()) onMarkChallanSettled(normalizedPlate, challanNo)
        },
        onAskAi = onAskAi,
        onShowMessage = onShowMessage,
        context = context
    )

    if (liveRcForPlate != null) {
        NativeDigitalRcCard(
            rc = liveRcForPlate,
            onSyncToGarage = { onSyncLiveDataToGarage(liveRcForPlate.registrationNumber) },
            onAskAi = {
                onAskAi("Review live RTO RC & insurance details for ${liveRcForPlate.registrationNumber} (Owner: ${liveRcForPlate.ownerName}, Model: ${liveRcForPlate.makerModel}, Insurance: ${liveRcForPlate.insuranceValidUpto}, PUCC: ${liveRcForPlate.puccValidUpto}).")
            }
        )
    }

    // Collapsible Official Govt Portal CAPTCHA Fallback (auto-expands only when instant lookup misses or user opens it)
    OfficialPortalFallbackCard(
        title = "Official Govt Portal Fallback (CAPTCHA)",
        subtitle = "Use Virtual Traffic Court or Parivahan directly if instant lookup misses a vehicle",
        expanded = fallbackExpanded,
        onToggle = {
            val next = !fallbackExpanded
            userExpandedFallback = next
            if (next && state.captchaBitmap == null && !state.isCaptchaLoading) {
                onRefreshCaptcha()
            }
        }
    ) {
        // Plate-Only Virtual Court vs Parivahan e-Challan selector
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isPlateOnlyEngine) VehicleActiveGreen.copy(alpha = 0.14f) else ecColors.surfaceVariant,
                border = BorderStroke(
                    if (isPlateOnlyEngine) 1.5.dp else 1.dp,
                    if (isPlateOnlyEngine) VehicleActiveGreen else ecColors.cardBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectChallanEngine(ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY) }
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Virtual Court (Plate Only)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isPlateOnlyEngine) VehicleActiveGreen else ecColors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "No Chassis • No OTP",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPlateOnlyEngine) VehicleActiveGreen else ecColors.secondaryText,
                        maxLines = 1
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (!isPlateOnlyEngine) VehicleRoyalBlue.copy(alpha = 0.14f) else ecColors.surfaceVariant,
                border = BorderStroke(
                    if (!isPlateOnlyEngine) 1.5.dp else 1.dp,
                    if (!isPlateOnlyEngine) VehicleRoyalBlue else ecColors.cardBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectChallanEngine(ChallanPortalEngine.PARIVAHAN_ECHALLAN) }
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Parivahan e-Challan",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (!isPlateOnlyEngine) VehicleRoyalBlue else ecColors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Vehicle / Challan / DL",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!isPlateOnlyEngine) VehicleRoyalBlue else ecColors.secondaryText,
                        maxLines = 1
                    )
                }
            }
        }

        if (isPlateOnlyEngine) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "State Virtual Traffic Court (${state.virtualCourtState})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = ecColors.primaryText
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VIRTUAL_COURT_STATES.forEach { st ->
                        FilterChip(
                            selected = state.virtualCourtState.equals(st, ignoreCase = true),
                            onClick = { onUpdateVirtualCourtState(st) },
                            label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (state.virtualCourtDepartments.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.virtualCourtDepartments.forEach { dept ->
                            FilterChip(
                                selected = state.selectedVirtualCourtDepartment.equals(dept, ignoreCase = true),
                                onClick = { onSelectVirtualCourtDepartment(dept) },
                                label = { Text(dept, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("VEHICLE" to "Vehicle RC No.", "CHALLAN" to "Challan No.", "DL" to "DL No.").forEach { (mode, label) ->
                    FilterChip(
                        selected = state.challanSearchMode == mode,
                        onClick = { onUpdateSearchMode(mode) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold) }
                    )
                }
            }
            if (state.challanSearchMode == "VEHICLE") {
                OutlinedTextField(
                    value = state.last5ChassisOrEngine,
                    onValueChange = { onUpdateLast5Chassis(it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(20)) },
                    label = { Text("Last 5 Chassis / Engine No. (Optional)") },
                    placeholder = { Text("Leave blank or enter last 5 digits from RC") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        ClearCaptchaDisplaySection(
            captchaBitmap = state.captchaBitmap,
            isLoading = state.isCaptchaLoading,
            loadingMessage = if (isPlateOnlyEngine) {
                "Connecting to ${state.virtualCourtState} Virtual Traffic Court…"
            } else {
                "Connecting to Parivahan e-Challan…"
            },
            emptyMessage = if (isPlateOnlyEngine) {
                "Tap refresh to load ${state.virtualCourtState} Virtual Court CAPTCHA"
            } else {
                "Tap refresh to load Parivahan e-Challan CAPTCHA"
            },
            onRefreshCaptcha = onRefreshCaptcha,
            refreshEnabled = !state.isSubmitting
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = state.captchaInput,
                onValueChange = onUpdateCaptchaInput,
                label = { Text("Enter CAPTCHA", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            CaptchaPasteSideButton(
                onPasteText = onUpdateCaptchaInput,
                enabled = !state.isSubmitting,
                testTagName = "echallan_captcha_paste_button"
            )
        }

        StatusAndErrorBanners(state.statusMessage, state.errorMessage, state.portalNote)

        Button(
            onClick = onSubmitLookup,
            enabled = !state.isSubmitting && !state.isCaptchaLoading && state.captchaInput.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isPlateOnlyEngine) VehicleActiveGreen else VehicleRoyalBlue,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
        ) {
            if (state.isSubmitting) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Checking Official Portal…", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isPlateOnlyEngine) "Verify on Virtual Traffic Court" else "Verify on Parivahan e-Challan",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ChallanResultsBlock(
    plateLabel: String,
    challans: List<LiveChallanRecord>,
    pendingCount: Int,
    totalPendingFine: Int,
    verifiedCheckNote: String? = null,
    onSyncToGarage: (() -> Unit)?,
    onMarkSettled: (String) -> Unit,
    onAskAi: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    context: Context
) {
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ecColors.cardSurface,
        border = BorderStroke(1.2.dp, if (pendingCount > 0) VehicleDangerRed.copy(alpha = 0.4f) else VehicleActiveGreen.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Challan Summary • $plateLabel", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                    Text(
                        text = when {
                            pendingCount > 0 -> "$pendingCount pending challan(s) • Total ${formatInr(totalPendingFine)}"
                            challans.isNotEmpty() -> "All ${challans.size} recorded challan(s) settled!"
                            !verifiedCheckNote.isNullOrBlank() -> "RTO Verified: 0 pending challans found"
                            else -> "Tap Search above for instant live RTO challans (no CAPTCHA needed)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (pendingCount > 0) VehicleDangerRed else VehicleActiveGreen
                    )
                }
                if (onSyncToGarage != null && challans.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onSyncToGarage,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sync Garage", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (!verifiedCheckNote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = (if (pendingCount > 0) VehicleDangerRed else VehicleActiveGreen).copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, (if (pendingCount > 0) VehicleDangerRed else VehicleActiveGreen).copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (pendingCount > 0) Icons.Filled.Warning else Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = if (pendingCount > 0) VehicleDangerRed else VehicleActiveGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = verifiedCheckNote,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (pendingCount > 0) VehicleDangerRed else VehicleActiveGreen
                        )
                    }
                }
            }

            if (challans.isNotEmpty()) {
                challans.forEach { c ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ecColors.surfaceVariant,
                        border = BorderStroke(1.dp, if (c.isPending) VehicleDangerRed.copy(alpha = 0.3f) else VehicleActiveGreen.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = c.challanNumber.ifBlank { "Challan" },
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ecColors.primaryText
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = (if (c.isPending) VehicleDangerRed else VehicleActiveGreen).copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${c.status} · ${if (c.fineAmountInr > 0) formatInr(c.fineAmountInr) else "Fee TBA"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (c.isPending) VehicleDangerRed else VehicleActiveGreen,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = buildString {
                                    append(c.offence)
                                    if (c.section.isNotBlank()) append(" (${c.section})")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ecColors.primaryText
                            )
                            Text(
                                text = listOfNotNull(
                                    c.challanDate.takeIf { it.isNotBlank() },
                                    c.place.takeIf { it.isNotBlank() },
                                    c.courtName.takeIf { it.isNotBlank() },
                                    c.sourcePortal.takeIf { it.isNotBlank() }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = ecColors.secondaryText
                            )
                            if (c.violatorName.isNotBlank() || c.courtName.isNotBlank()) {
                                Text(
                                    text = listOfNotNull(
                                        c.violatorName.takeIf { it.isNotBlank() }?.let { "Violator: $it" },
                                        c.courtName.takeIf { it.isNotBlank() }?.let { "Court: $it" }
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ecColors.secondaryText
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        if (copyAnyTextToClipboard(context, "Challan No", c.challanNumber)) {
                                            onShowMessage("Copied Challan No. ${c.challanNumber}")
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy No.", style = MaterialTheme.typography.labelSmall)
                                }
                                if (c.isPending) {
                                    OutlinedButton(
                                        onClick = { onMarkSettled(c.challanNumber) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VehicleActiveGreen, modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Mark Paid", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Button(
                                    onClick = {
                                        onAskAi(
                                            "Analyze traffic challan ${c.challanNumber} for vehicle ${c.vehicleNumber} " +
                                                "(Offence: ${c.offence}, Fine: ₹${c.fineAmountInr}, Date: ${c.challanDate}, Status: ${c.status}). " +
                                                "Explain MV Act penalty rules, whether I can settle in Lok Adalat or contest in Virtual Traffic Court, and draft a formal representation if needed."
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1.2f)
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Ask AI", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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
private fun VahanRcNativeSection(
    state: VehicleLiveFetchState,
    normalizedPlate: String,
    decoded: com.example.data.DecodedIndianPlate,
    onUpdatePlate: (String) -> Unit,
    onUpdateCaptchaInput: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    onSubmitLookup: () -> Unit,
    onInstantLookupPlate: (String) -> Unit,
    onSwitchToChallan: () -> Unit,
    onSwitchToPucc: () -> Unit,
    onSyncLiveDataToGarage: (String) -> Unit,
    onAskAi: (String) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val liveRc = state.fetchedRcByPlate[normalizedPlate]
    var userExpandedFallback by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(state.errorMessage) {
        if (!state.errorMessage.isNullOrBlank()) userExpandedFallback = true
    }
    val fallbackExpanded = userExpandedFallback ?: (
        state.captchaBitmap != null ||
            state.isCaptchaLoading ||
            !state.errorMessage.isNullOrBlank()
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ecColors.cardSurface,
        border = BorderStroke(1.2.dp, VehicleRoyalBlue.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = VehicleActiveGreen, modifier = Modifier.size(16.dp))
                Text(
                    text = "Instant RTO RC, Owner & Insurance • No CAPTCHA",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = VehicleActiveGreen
                )
            }

            OutlinedTextField(
                value = state.registrationNumber,
                onValueChange = { onUpdatePlate(normalizeIndianPlate(it)) },
                label = { Text("Enter Vehicle Registration Number") },
                placeholder = { Text("e.g. HR30G2624 or 24BH1234AA") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )

            if (decoded.isValid) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (ecColors.isDark) Color(0xFF10244D) else Color(0xFFEFF6FF),
                    border = BorderStroke(1.dp, VehicleRoyalBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${decoded.formattedPlate} · ${decoded.rtoCode}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = VehicleRoyalBlue
                        )
                        Text("RTO Office: ${decoded.rtoOfficeName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = ecColors.primaryText)
                        Text("Region: ${decoded.cityOrDistrict} · ${decoded.stateName}", style = MaterialTheme.typography.labelSmall, color = ecColors.secondaryText)
                    }
                }
            }

            Button(
                onClick = { onInstantLookupPlate(normalizedPlate) },
                enabled = normalizedPlate.length >= 6 && !state.isInstantRtoLookupLoading,
                colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                if (state.isInstantRtoLookupLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Fetching Live RTO RC & Insurance…", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Search Live RC & Insurance (No CAPTCHA)", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (!state.instantRtoStatusBanner.isNullOrBlank()) {
                Text(
                    text = state.instantRtoStatusBanner,
                    style = MaterialTheme.typography.labelSmall,
                    color = ecColors.secondaryText
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onSwitchToChallan, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Check e-Challan", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onSwitchToPucc, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Check PUCC", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (liveRc != null) {
        NativeDigitalRcCard(
            rc = liveRc,
            onSyncToGarage = { onSyncLiveDataToGarage(liveRc.registrationNumber) },
            onAskAi = {
                onAskAi("Review the fetched Vahan RC details for ${liveRc.registrationNumber} (Owner: ${liveRc.ownerName}, Model: ${liveRc.makerModel}, Insurance: ${liveRc.insuranceValidUpto}, PUCC: ${liveRc.puccValidUpto}, Fitness: ${liveRc.fitnessValidUpto}) and tell me any upcoming compliance actions.")
            }
        )
    }

    OfficialPortalFallbackCard(
        title = "Official MoRTH Vahan Portal Fallback (CAPTCHA)",
        subtitle = "Only needed if instant lookup misses this vehicle",
        expanded = fallbackExpanded,
        onToggle = {
            val next = !fallbackExpanded
            userExpandedFallback = next
            if (next && state.captchaBitmap == null && !state.isCaptchaLoading) {
                onRefreshCaptcha()
            }
        }
    ) {
        ClearCaptchaDisplaySection(
            captchaBitmap = state.captchaBitmap,
            isLoading = state.isCaptchaLoading,
            loadingMessage = "Connecting to MoRTH Vahan RC…",
            emptyMessage = "Tap refresh to check live Vahan RC CAPTCHA",
            onRefreshCaptcha = onRefreshCaptcha,
            refreshEnabled = !state.isSubmitting
        )

        if (state.captchaBitmap != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.captchaInput,
                    onValueChange = onUpdateCaptchaInput,
                    label = { Text("Enter Vahan CAPTCHA", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                CaptchaPasteSideButton(
                    onPasteText = onUpdateCaptchaInput,
                    enabled = !state.isSubmitting,
                    testTagName = "vahan_captcha_paste_button"
                )
            }
        }

        StatusAndErrorBanners(state.statusMessage, state.errorMessage, state.portalNote)

        Button(
            onClick = onSubmitLookup,
            enabled = !state.isSubmitting && !state.isCaptchaLoading && normalizedPlate.length >= 6 && state.captchaInput.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
        ) {
            if (state.isSubmitting) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Fetching Live Vahan RC…", fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Filled.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Verify on Official Vahan Portal", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun NativeDigitalRcCard(
    rc: LiveVahanRcRecord,
    onSyncToGarage: () -> Unit,
    onAskAi: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ecColors.cardSurface,
        border = BorderStroke(1.5.dp, VehicleRoyalBlue.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("LIVE DIGITAL RC DOSSIER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = VehicleRoyalBlue)
                    Text(formatIndianPlate(rc.registrationNumber), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ecColors.primaryText)
                }
                Surface(shape = RoundedCornerShape(8.dp), color = VehicleActiveGreen.copy(alpha = 0.14f)) {
                    Text(rc.rcStatus.ifBlank { "ACTIVE" }, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VehicleActiveGreen, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            HorizontalDivider(color = ecColors.cardBorder)
            if (rc.ownerName.isNotBlank()) LiveKvRow("Owner Name", rc.ownerName)
            if (rc.ownershipSerial.isNotBlank()) LiveKvRow("Ownership", rc.ownershipSerial)
            if (rc.makerModel.isNotBlank()) LiveKvRow("Maker / Model", rc.makerModel)
            if (rc.vehicleClass.isNotBlank()) LiveKvRow("Vehicle Class", rc.vehicleClass)
            if (rc.fuelType.isNotBlank()) LiveKvRow("Fuel / Norms", listOf(rc.fuelType, rc.emissionNorms).filter { it.isNotBlank() }.joinToString(" · "))
            if (rc.colour.isNotBlank() || rc.cubicCapacity.isNotBlank()) {
                LiveKvRow("Specs", listOf(rc.colour, rc.cubicCapacity).filter { it.isNotBlank() }.joinToString(" · "))
            }
            if (rc.rtoOffice.isNotBlank()) LiveKvRow("Registering RTO", rc.rtoOffice)
            if (rc.registrationDate.isNotBlank()) LiveKvRow("Regn. Date", listOf(rc.registrationDate, rc.vehicleAge).filter { it.isNotBlank() }.joinToString(" · "))
            if (rc.fitnessValidUpto.isNotBlank()) LiveKvRow("Fitness / RC Valid", rc.fitnessValidUpto)
            if (rc.mvTaxValidUpto.isNotBlank()) LiveKvRow("MV Tax Valid", rc.mvTaxValidUpto)
            if (rc.insuranceCompany.isNotBlank()) LiveKvRow("Insurer", rc.insuranceCompany)
            if (rc.insurancePolicyNo.isNotBlank()) LiveKvRow("Policy No.", rc.insurancePolicyNo, mono = true)
            if (rc.insuranceValidUpto.isNotBlank()) LiveKvRow("Insurance Valid", rc.insuranceValidUpto)
            if (rc.puccNumber.isNotBlank()) LiveKvRow("PUCC No.", rc.puccNumber, mono = true)
            if (rc.puccValidUpto.isNotBlank()) LiveKvRow("PUCC Valid", rc.puccValidUpto)
            if (rc.chassisMasked.isNotBlank()) LiveKvRow("Chassis No.", rc.chassisMasked, mono = true)
            if (rc.engineMasked.isNotBlank()) LiveKvRow("Engine No.", rc.engineMasked, mono = true)
            if (rc.financer.isNotBlank()) LiveKvRow("Financer / Hypoth.", rc.financer)
            if (rc.blacklistStatus.isNotBlank()) LiveKvRow("Blacklist Status", rc.blacklistStatus)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Button(
                    onClick = onSyncToGarage,
                    colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Sync to Garage", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(onClick = onAskAi, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VehicleRoyalBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Ask AI", fontWeight = FontWeight.Bold, color = VehicleRoyalBlue, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun PuccNativeSection(
    state: VehicleLiveFetchState,
    normalizedPlate: String,
    decoded: com.example.data.DecodedIndianPlate,
    onUpdatePlate: (String) -> Unit,
    onUpdateLast5Chassis: (String) -> Unit,
    onUpdateCaptchaInput: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    onSubmitLookup: () -> Unit,
    onInstantLookupPlate: (String) -> Unit,
    onSyncLiveDataToGarage: (String) -> Unit,
    onSchedulePuccReminder: (String, String) -> Unit,
    onAskAi: (String) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val livePucc = state.fetchedPuccByPlate[normalizedPlate]
    var userExpandedFallback by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(state.errorMessage) {
        if (!state.errorMessage.isNullOrBlank()) userExpandedFallback = true
    }
    val fallbackExpanded = userExpandedFallback ?: (
        state.captchaBitmap != null ||
            state.isCaptchaLoading ||
            !state.errorMessage.isNullOrBlank()
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ecColors.cardSurface,
        border = BorderStroke(1.2.dp, VehicleActiveGreen.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = VehicleActiveGreen, modifier = Modifier.size(16.dp))
                Text(
                    text = "Instant Live PUCC Status • No Chassis / No CAPTCHA",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = VehicleActiveGreen
                )
            }
            OutlinedTextField(
                value = state.registrationNumber,
                onValueChange = { onUpdatePlate(normalizeIndianPlate(it)) },
                label = { Text("Registration Number (e.g. HR30G2624)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                supportingText = {
                    if (decoded.isValid) Text("${decoded.rtoCode} · ${decoded.rtoOfficeName}", color = VehicleActiveGreen)
                },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onInstantLookupPlate(normalizedPlate) },
                enabled = normalizedPlate.length >= 6 && !state.isInstantRtoLookupLoading,
                colors = ButtonDefaults.buttonColors(containerColor = VehicleActiveGreen, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                if (state.isInstantRtoLookupLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Checking Live PUCC Status…", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Check Live PUCC Validity (No CAPTCHA)", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (!state.instantRtoStatusBanner.isNullOrBlank()) {
                Text(
                    text = state.instantRtoStatusBanner,
                    style = MaterialTheme.typography.labelSmall,
                    color = ecColors.secondaryText
                )
            }
        }
    }

    if (livePucc != null) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.5.dp, VehicleActiveGreen.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("LIVE PUCC CERTIFICATE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = VehicleActiveGreen)
                    Surface(shape = RoundedCornerShape(8.dp), color = VehicleActiveGreen.copy(alpha = 0.14f)) {
                        Text(livePucc.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VehicleActiveGreen, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                if (livePucc.certificateNumber.isNotBlank()) LiveKvRow("Certificate No.", livePucc.certificateNumber, mono = true)
                if (livePucc.testDate.isNotBlank()) LiveKvRow("Test Date", livePucc.testDate)
                if (livePucc.validUpto.isNotBlank()) LiveKvRow("Valid Upto", livePucc.validUpto)
                if (livePucc.centreName.isNotBlank()) LiveKvRow("Testing Centre", livePucc.centreName)
                if (livePucc.emissionNorms.isNotBlank()) LiveKvRow("Norms", livePucc.emissionNorms)
                if (livePucc.readingsSummary.isNotBlank()) LiveKvRow("Readings", livePucc.readingsSummary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSyncLiveDataToGarage(livePucc.registrationNumber) },
                        colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Sync Garage", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    }
                    if (livePucc.validUpto.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onSchedulePuccReminder(livePucc.registrationNumber, livePucc.validUpto) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Alarm", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onAskAi("Explain PUCC rules and my fetched certificate ${livePucc.certificateNumber} (valid till ${livePucc.validUpto}) for vehicle ${livePucc.registrationNumber}.")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ask AI", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    OfficialPortalFallbackCard(
        title = "Official Parivahan PUCC Portal (Chassis + CAPTCHA)",
        subtitle = "Use if you need full emission readings or instant lookup misses",
        expanded = fallbackExpanded,
        onToggle = {
            val next = !fallbackExpanded
            userExpandedFallback = next
            if (next && state.captchaBitmap == null && !state.isCaptchaLoading) {
                onRefreshCaptcha()
            }
        }
    ) {
        OutlinedTextField(
            value = state.last5ChassisOrEngine,
            onValueChange = { onUpdateLast5Chassis(it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(20)) },
            label = { Text("Last 5 Characters of Chassis Number*") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            modifier = Modifier.fillMaxWidth()
        )
        ClearCaptchaDisplaySection(
            captchaBitmap = state.captchaBitmap,
            isLoading = state.isCaptchaLoading,
            loadingMessage = "Loading MoRTH PUCC CAPTCHA…",
            emptyMessage = "Tap refresh to load Parivahan PUCC CAPTCHA",
            onRefreshCaptcha = onRefreshCaptcha,
            refreshEnabled = !state.isSubmitting
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = state.captchaInput,
                onValueChange = onUpdateCaptchaInput,
                label = { Text("Enter PUCC CAPTCHA", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            CaptchaPasteSideButton(
                onPasteText = onUpdateCaptchaInput,
                enabled = !state.isSubmitting,
                testTagName = "pucc_captcha_paste_button"
            )
        }
        StatusAndErrorBanners(state.statusMessage, state.errorMessage, state.portalNote)
        Button(
            onClick = onSubmitLookup,
            enabled = !state.isSubmitting && !state.isCaptchaLoading && normalizedPlate.length >= 6 && state.last5ChassisOrEngine.length >= 5 && state.captchaInput.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = VehicleActiveGreen, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
        ) {
            if (state.isSubmitting) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Fetching Live PUCC…", fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Fetch Official PUCC Certificate", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun VirtualCourtNativeSection(
    state: VehicleLiveFetchState,
    normalizedPlate: String,
    onUpdatePlate: (String) -> Unit,
    onUpdateChallanNumber: (String) -> Unit,
    onUpdateState: (String) -> Unit,
    onSelectDepartment: (String) -> Unit = {},
    onUpdateCaptchaInput: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    onSubmitLookup: () -> Unit,
    onMarkChallanSettled: (String, String) -> Unit,
    onSyncLiveDataToGarage: (String) -> Unit,
    onAskAi: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    context: Context
) {
    val ecColors = LocalECourtsColors.current
    val vcChallans = remember(state.fetchedChallansByPlate, normalizedPlate) {
        val list = if (normalizedPlate.isNotBlank()) state.fetchedChallansByPlate[normalizedPlate].orEmpty() else state.fetchedChallansByPlate.values.flatten()
        list.filter { it.sourcePortal.contains("Virtual", ignoreCase = true) || it.courtName.isNotBlank() }
    }
    val verifiedNote = if (normalizedPlate.isNotBlank()) state.lastChallanCheckByPlate[normalizedPlate] else null

    Text("Select State Traffic Department (No Chassis Needed)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VIRTUAL_COURT_STATES.forEach { st ->
            FilterChip(
                selected = state.virtualCourtState.equals(st, ignoreCase = true),
                onClick = { onUpdateState(st) },
                label = { Text(st, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }
    if (state.virtualCourtDepartments.size > 1) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            state.virtualCourtDepartments.forEach { dept ->
                FilterChip(
                    selected = state.selectedVirtualCourtDepartment.equals(dept, ignoreCase = true),
                    onClick = { onSelectDepartment(dept) },
                    label = { Text(dept, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ecColors.cardSurface,
        border = BorderStroke(1.dp, ecColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = state.registrationNumber,
                onValueChange = { onUpdatePlate(normalizeIndianPlate(it)) },
                label = { Text("Vehicle Number (e.g. HR30AG8437)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.challanNumberInput,
                onValueChange = onUpdateChallanNumber,
                label = { Text("Or Challan Number (Optional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )
            ClearCaptchaDisplaySection(
                captchaBitmap = state.captchaBitmap,
                isLoading = state.isCaptchaLoading,
                loadingMessage = "Connecting to ${state.virtualCourtState} Virtual Traffic Court…",
                emptyMessage = "Tap refresh to load Virtual Traffic Court CAPTCHA",
                onRefreshCaptcha = onRefreshCaptcha,
                refreshEnabled = !state.isSubmitting
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.captchaInput,
                    onValueChange = onUpdateCaptchaInput,
                    label = { Text("Enter Virtual Court CAPTCHA", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                CaptchaPasteSideButton(
                    onPasteText = onUpdateCaptchaInput,
                    enabled = !state.isSubmitting,
                    testTagName = "vcourt_captcha_paste_button"
                )
            }
            StatusAndErrorBanners(state.statusMessage, state.errorMessage, state.portalNote)
            Button(
                onClick = onSubmitLookup,
                enabled = !state.isSubmitting && !state.isCaptchaLoading && (normalizedPlate.length >= 6 || state.challanNumberInput.isNotBlank()) && state.captchaInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED), contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Checking Virtual Court…", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Fetch Virtual Traffic Court Challans", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    ChallanResultsBlock(
        plateLabel = "${state.virtualCourtState} Virtual Court",
        challans = vcChallans,
        pendingCount = vcChallans.count { it.isPending },
        totalPendingFine = vcChallans.filter { it.isPending }.sumOf { it.fineAmountInr },
        verifiedCheckNote = verifiedNote,
        onSyncToGarage = if (normalizedPlate.isNotBlank()) ({ onSyncLiveDataToGarage(normalizedPlate) }) else null,
        onMarkSettled = { challanNo -> if (normalizedPlate.isNotBlank()) onMarkChallanSettled(normalizedPlate, challanNo) },
        onAskAi = onAskAi,
        onShowMessage = onShowMessage,
        context = context
    )
}

@Composable
private fun FastagNativeSection(
    state: VehicleLiveFetchState,
    garageVehicles: List<GarageVehicle>,
    activePlate: String,
    onInstantVerifyPlate: (String) -> Unit,
    onOpenOfficialFastagPortal: () -> Unit,
    onAskAi: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    context: Context
) {
    val ecColors = LocalECourtsColors.current
    var selectedBank by remember { mutableStateOf(FASTAG_BANK_DIRECTORY.first()) }
    val targetPlate = activePlate.ifBlank { garageVehicles.firstOrNull()?.registrationNumber.orEmpty() }
    val liveRc = state.fetchedRcByPlate[targetPlate]

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ecColors.cardSurface,
        border = BorderStroke(1.2.dp, Color(0xFF0284C7).copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.CreditCard, contentDescription = null, tint = Color(0xFF0284C7))
                Column {
                    Text("Live FASTag Verification & NETC UPI", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                    Text("NHAI / IHMCL Toll-Free Helpline: 1033", style = MaterialTheme.typography.labelSmall, color = VehicleActiveGreen, fontWeight = FontWeight.SemiBold)
                }
            }

            if (targetPlate.isNotBlank()) {
                OutlinedButton(
                    onClick = { onInstantVerifyPlate(targetPlate) },
                    enabled = !state.isInstantRtoLookupLoading,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, VehicleActiveGreen.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.isInstantRtoLookupLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = VehicleActiveGreen)
                        Spacer(Modifier.width(8.dp))
                        Text("Verifying Live RTO Status for ${formatIndianPlate(targetPlate)}…", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = VehicleActiveGreen)
                    } else {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = VehicleActiveGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Verify Live RTO Class & Blacklist (${formatIndianPlate(targetPlate)})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = VehicleActiveGreen)
                    }
                }
            }

            if (liveRc != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VehicleActiveGreen.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, VehicleActiveGreen.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Live RTO FASTag Eligibility Snapshot", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VehicleActiveGreen)
                        LiveKvRow("Plate", formatIndianPlate(liveRc.registrationNumber), mono = true)
                        if (liveRc.vehicleClass.isNotBlank()) LiveKvRow("Vehicle Class", liveRc.vehicleClass)
                        LiveKvRow("RC Status", liveRc.rcStatus.ifBlank { "ACTIVE" })
                        if (liveRc.blacklistStatus.isNotBlank()) LiveKvRow("Blacklist Status", liveRc.blacklistStatus)
                        if (liveRc.fitnessValidUpto.isNotBlank()) LiveKvRow("Fitness Valid", liveRc.fitnessValidUpto)
                    }
                }
            }

            Text("Select Your FASTag Issuer Bank", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ecColors.secondaryText)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FASTAG_BANK_DIRECTORY.forEach { bank ->
                    FilterChip(
                        selected = selectedBank.bankName == bank.bankName,
                        onClick = { selectedBank = bank },
                        label = { Text(bank.bankName.substringBefore(" ("), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            val upiId = if (targetPlate.isNotBlank()) "netc.${targetPlate.lowercase()}@${selectedBank.upiHandle}" else "netc.<vehicleno>@${selectedBank.upiHandle}"
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ecColors.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Official NETC UPI Recharge ID", style = MaterialTheme.typography.labelSmall, color = ecColors.secondaryText)
                        Text(upiId, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold, color = VehicleRoyalBlue)
                        Text("Helpline: ${selectedBank.helpline} · Missed Call: ${selectedBank.missedCall}", style = MaterialTheme.typography.labelSmall, color = ecColors.secondaryText)
                    }
                    IconButton(
                        onClick = {
                            if (copyAnyTextToClipboard(context, "FASTag UPI ID", upiId)) {
                                onShowMessage("Copied FASTag UPI ID: $upiId")
                            }
                        }
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy UPI ID", tint = VehicleRoyalBlue)
                    }
                }
            }

            Button(
                onClick = onOpenOfficialFastagPortal,
                colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Check Official IHMCL / NHAI FASTag Status", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    onAskAi("Draft a formal NHAI / ${selectedBank.bankName} FASTag double-toll-deduction / blacklist removal complaint for vehicle ${targetPlate.ifBlank { "[Vehicle No]" }} with exact helpline & escalation steps.")
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VehicleRoyalBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ask eVehicle AI: Draft Toll / Blacklist Dispute", fontWeight = FontWeight.Bold, color = VehicleRoyalBlue)
            }
        }
    }
}

@Composable
private fun SarathiDlNativeSection(
    state: VehicleLiveFetchState,
    onUpdateDlNumber: (String) -> Unit,
    onUpdateDlDob: (String) -> Unit,
    onUpdateCaptchaInput: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    onSubmitLookup: () -> Unit,
    onInstantLookupDl: (String, String) -> Unit,
    onOpenDrivingExam: () -> Unit,
    onOpenRoadSigns: () -> Unit,
    onAskAi: (String) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var userExpandedFallback by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(state.errorMessage) {
        if (!state.errorMessage.isNullOrBlank()) userExpandedFallback = true
    }
    val fallbackExpanded = userExpandedFallback ?: (
        state.captchaBitmap != null ||
            state.isCaptchaLoading ||
            !state.errorMessage.isNullOrBlank()
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ecColors.cardSurface,
        border = BorderStroke(1.2.dp, VehicleRoyalBlue.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = VehicleActiveGreen, modifier = Modifier.size(16.dp))
                Text("Instant Sarathi Driving Licence • No CAPTCHA", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = VehicleActiveGreen)
            }
            OutlinedTextField(
                value = state.dlNumberInput,
                onValueChange = { onUpdateDlNumber(it.uppercase().take(20)) },
                label = { Text("Driving Licence Number (e.g. HR3020180012345)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.dlDobInput,
                onValueChange = { onUpdateDlDob(it.take(12)) },
                label = { Text("Date of Birth (DD-MM-YYYY)") },
                placeholder = { Text("e.g. 15-08-1998") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onInstantLookupDl(state.dlNumberInput, state.dlDobInput) },
                enabled = state.dlNumberInput.length >= 8 && !state.isInstantRtoLookupLoading,
                colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                if (state.isInstantRtoLookupLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Verifying Live Sarathi DL…", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Instant Live DL Lookup (No CAPTCHA)", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (!state.instantRtoStatusBanner.isNullOrBlank()) {
                Text(
                    text = state.instantRtoStatusBanner,
                    style = MaterialTheme.typography.labelSmall,
                    color = ecColors.secondaryText
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onOpenDrivingExam, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("LL Mock Test", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = onOpenRoadSigns, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Signpost, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Road Signs", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }

    OfficialPortalFallbackCard(
        title = "Official Sarathi Portal Fallback (CAPTCHA)",
        subtitle = "Only needed if instant DL verification misses your licence",
        expanded = fallbackExpanded,
        onToggle = {
            val next = !fallbackExpanded
            userExpandedFallback = next
            if (next && state.captchaBitmap == null && !state.isCaptchaLoading) {
                onRefreshCaptcha()
            }
        }
    ) {
        ClearCaptchaDisplaySection(
            captchaBitmap = state.captchaBitmap,
            isLoading = state.isCaptchaLoading,
            loadingMessage = "Connecting to MoRTH Sarathi DL…",
            emptyMessage = "Tap refresh to load Sarathi DL CAPTCHA",
            onRefreshCaptcha = onRefreshCaptcha,
            refreshEnabled = !state.isSubmitting
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = state.captchaInput,
                onValueChange = onUpdateCaptchaInput,
                label = { Text("Enter Sarathi CAPTCHA", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            CaptchaPasteSideButton(
                onPasteText = onUpdateCaptchaInput,
                enabled = !state.isSubmitting,
                testTagName = "sarathi_captcha_paste_button"
            )
        }
        StatusAndErrorBanners(state.statusMessage, state.errorMessage, state.portalNote)
        Button(
            onClick = onSubmitLookup,
            enabled = !state.isSubmitting && !state.isCaptchaLoading && state.dlNumberInput.length >= 8 && state.dlDobInput.length >= 8 && state.captchaInput.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
        ) {
            if (state.isSubmitting) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Fetching Live DL Status…", fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Verify on Official Sarathi Portal", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (state.savedDlRecords.isNotEmpty()) {
        Text("RTO-Verified Driving Licences", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
        state.savedDlRecords.forEach { dl ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ecColors.cardSurface,
                border = BorderStroke(1.2.dp, VehicleRoyalBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(dl.dlNumber, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = VehicleRoyalBlue)
                        Surface(shape = RoundedCornerShape(8.dp), color = VehicleActiveGreen.copy(alpha = 0.14f)) {
                            Text(dl.status.ifBlank { "ACTIVE" }, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VehicleActiveGreen, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                    }
                    if (dl.holderName.isNotBlank()) LiveKvRow("Holder Name", dl.holderName)
                    if (dl.vehicleClasses.isNotBlank()) LiveKvRow("Vehicle Classes", dl.vehicleClasses)
                    if (dl.issueDate.isNotBlank()) LiveKvRow("Issue Date", dl.issueDate)
                    if (dl.nonTransportValidUpto.isNotBlank()) LiveKvRow("Valid Upto (NT)", dl.nonTransportValidUpto)
                    if (dl.transportValidUpto.isNotBlank()) LiveKvRow("Valid Upto (TR)", dl.transportValidUpto)
                    if (dl.rtoOffice.isNotBlank()) LiveKvRow("Issuing RTO", dl.rtoOffice)
                    TextButton(
                        onClick = { onAskAi("Explain Driving Licence renewal rules, Form 1A medical certificate requirements, and grace period for my DL ${dl.dlNumber} (valid till ${dl.nonTransportValidUpto}).") }
                    ) {
                        Text("Ask eVehicle AI about DL Renewal →", fontWeight = FontWeight.Bold, color = VehicleRoyalBlue)
                    }
                }
            }
        }
    }
}

@Composable
private fun OfficialPortalFallbackCard(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ecColors.cardSurface,
        border = BorderStroke(
            width = if (expanded) 1.2.dp else 1.dp,
            color = if (expanded) VehicleRoyalBlue.copy(alpha = 0.45f) else ecColors.cardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = null,
                    tint = if (expanded) VehicleRoyalBlue else ecColors.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (expanded) VehicleRoyalBlue else ecColors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = ecColors.secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = ecColors.secondaryText,
                    modifier = Modifier.size(20.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = ecColors.cardBorder)
                    content()
                }
            }
        }
    }
}

@Composable
private fun StatusAndErrorBanners(
    statusMessage: String?,
    errorMessage: String?,
    portalNote: String?
) {
    if (!statusMessage.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = VehicleActiveGreen.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, VehicleActiveGreen.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VehicleActiveGreen, modifier = Modifier.size(18.dp))
                Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = VehicleActiveGreen, fontWeight = FontWeight.SemiBold)
            }
        }
    }
    if (!errorMessage.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = VehicleDangerRed.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, VehicleDangerRed.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = VehicleDangerRed, modifier = Modifier.size(18.dp))
                Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = VehicleDangerRed, fontWeight = FontWeight.SemiBold)
            }
        }
    }
    val cleanStatus = statusMessage?.trim().orEmpty()
    val cleanNote = portalNote?.trim().orEmpty()
    val showPortalNote = cleanNote.isNotBlank() &&
        !cleanNote.equals(cleanStatus, ignoreCase = true) &&
        !(cleanStatus.isNotBlank() && cleanStatus.contains(cleanNote, ignoreCase = true))
    if (showPortalNote) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = VehicleWarningAmber.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, VehicleWarningAmber.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = cleanNote,
                style = MaterialTheme.typography.bodySmall,
                color = VehicleWarningAmber,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}

@Composable
private fun LiveKvRow(label: String, value: String, mono: Boolean = false) {
    val ecColors = LocalECourtsColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            fontWeight = FontWeight.SemiBold,
            color = ecColors.primaryText,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 100% Live Daily Indian Fuel Prices & Trip Cost Calculator Dialog.
 * Fetches today's live OMC Petrol, Diesel & CNG prices online (zero hardcoded dummy rates).
 */
@Composable
fun NativeFuelPricesDialog(
    selectedCity: String,
    liveRates: List<LiveCityFuelRate>,
    isLoading: Boolean,
    asOfLabel: String,
    sourceLabel: String,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSelectCity: (String) -> Unit,
    onRefreshLiveRates: () -> Unit,
    onSearchCityLiveRate: (String) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var citySearchQuery by remember { mutableStateOf("") }
    val activeRate = remember(selectedCity, liveRates) {
        liveRates.firstOrNull { it.city.equals(selectedCity, ignoreCase = true) }
            ?: liveRates.firstOrNull()
    }
    var fuelChoice by remember { mutableStateOf("Petrol") }
    var distanceKm by remember { mutableFloatStateOf(120f) }
    var mileageKmpl by remember { mutableFloatStateOf(18f) }

    val unitPrice = when (fuelChoice) {
        "Diesel" -> activeRate?.dieselInr
        "CNG" -> activeRate?.cngInr
        else -> activeRate?.petrolInr
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth(0.94f)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.LocalGasStation, contentDescription = null, tint = VehicleRoyalBlue)
                        Column {
                            Text("Live Fuel Rates & Trip Cost", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ecColors.primaryText)
                            if (asOfLabel.isNotBlank() || sourceLabel.isNotBlank()) {
                                Text(
                                    text = listOf(asOfLabel, sourceLabel).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VehicleActiveGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onRefreshLiveRates, enabled = !isLoading) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh live fuel rates", tint = VehicleRoyalBlue)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = ecColors.secondaryText)
                        }
                    }
                }

                // Live Any-City Search Bar (e.g. Palwal, Gurugram, Jaipur, Pune)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = citySearchQuery,
                        onValueChange = { citySearchQuery = it },
                        label = { Text("Search any Indian city (e.g. Palwal)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (citySearchQuery.trim().length >= 2) {
                                onSearchCityLiveRate(citySearchQuery.trim())
                                citySearchQuery = ""
                            }
                        },
                        enabled = !isLoading && citySearchQuery.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                if (isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = VehicleRoyalBlue)
                        Text("Fetching today's live OMC fuel prices…", style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VehicleDangerRed.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, VehicleDangerRed.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = VehicleDangerRed, modifier = Modifier.size(18.dp))
                            Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = VehicleDangerRed, modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Live City Switcher Chips (100% live fetched cities)
                if (liveRates.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        liveRates.forEach { c ->
                            FilterChip(
                                selected = activeRate?.city.equals(c.city, ignoreCase = true),
                                onClick = { onSelectCity(c.city) },
                                label = { Text(c.city, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                if (activeRate != null) {
                    // 3-Column Live Fuel Price Cards
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            Triple("Petrol", "₹${String.format(java.util.Locale.US, "%.2f", activeRate.petrolInr)}/L", Color(0xFFDC2626)),
                            Triple("Diesel", "₹${String.format(java.util.Locale.US, "%.2f", activeRate.dieselInr)}/L", Color(0xFF2563EB)),
                            Triple("CNG", activeRate.cngInr?.let { "₹${String.format(java.util.Locale.US, "%.2f", it)}/kg" } ?: "N/A", if (ecColors.isDark) Color(0xFF4ADE80) else Color(0xFF15803D))
                        ).forEach { (label, price, accent) ->
                            val active = fuelChoice == label
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) accent.copy(alpha = 0.14f) else ecColors.surfaceVariant,
                                border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) accent else ecColors.cardBorder),
                                modifier = Modifier.weight(1f).clickable { fuelChoice = label }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, softWrap = false)
                                    Text(
                                        text = price,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ecColors.primaryText,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Trip Calculator driven by Live OMC Rate
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Trip Distance: ${distanceKm.roundToInt()} km", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ecColors.primaryText)
                        Slider(value = distanceKm, onValueChange = { distanceKm = it }, valueRange = 10f..1500f)

                        Text("Vehicle Mileage: ${mileageKmpl.roundToInt()} km/L (or km/kg)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = ecColors.primaryText)
                        Slider(value = mileageKmpl, onValueChange = { mileageKmpl = it }, valueRange = 6f..75f)
                    }

                    if (unitPrice != null && unitPrice > 0.0) {
                        val litresNeeded = (distanceKm / mileageKmpl.coerceAtLeast(1f))
                        val oneWayCost = (litresNeeded * unitPrice).roundToInt()
                        val costPerKm = (unitPrice / mileageKmpl.coerceAtLeast(1f))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VehicleRoyalBlue.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, VehicleRoyalBlue.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                LiveKvRow("City", activeRate.city)
                                LiveKvRow("Fuel Needed ($fuelChoice)", "${String.format(java.util.Locale.US, "%.1f", litresNeeded)} ${if (fuelChoice == "CNG") "kg" else "L"}")
                                LiveKvRow("One-Way Fuel Cost", formatInr(oneWayCost))
                                LiveKvRow("Round-Trip Fuel Cost", formatInr(oneWayCost * 2))
                                LiveKvRow("Running Cost / km", "₹${String.format(java.util.Locale.US, "%.2f", costPerKm)}/km")
                            }
                        }
                    } else {
                        Text(
                            text = "$fuelChoice live price is not published for ${activeRate.city}. Switch to Petrol or Diesel above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ecColors.secondaryText
                        )
                    }
                } else if (!isLoading) {
                    Button(
                        onClick = onRefreshLiveRates,
                        colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry Live Daily Fuel Fetch", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
