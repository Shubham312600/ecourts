package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Signpost
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveVehicleToolModal
import com.example.data.AppCustomizationConfig
import com.example.data.AppCustomizationEngine
import com.example.data.ChallanPortalEngine
import com.example.data.ChallanStatus
import com.example.data.ComplianceHealth
import com.example.data.DecodedIndianPlate
import com.example.data.GarageSubTab
import com.example.data.GarageVehicle
import com.example.data.LiveChallanRecord
import com.example.data.LiveDlRecord
import com.example.data.NativeVehicleServiceTab
import com.example.data.VehicleDocumentEntry
import com.example.data.VehicleLiveFetchState
import com.example.data.VehiclePortalKind
import com.example.data.VehicleReferenceCatalog
import com.example.data.VehicleTab
import com.example.data.VehicleType
import com.example.data.evaluateComplianceDate
import com.example.data.formatIndianPlate
import com.example.data.normalizeIndianPlate
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalECourtsColors
import java.time.LocalDate

@Composable
fun VehicleInfoHubScreen(
    activeTab: VehicleTab,
    selectedCity: String,
    garageVehicles: List<GarageVehicle>,
    selectedGarageVehicleId: String?,
    activeGarageSubTab: GarageSubTab,
    activeToolModal: ActiveVehicleToolModal?,
    userName: String?,
    userEmail: String?,
    remindersCount: Int,
    onSelectTab: (VehicleTab) -> Unit,
    onSelectCity: (String) -> Unit,
    onSelectGarageVehicle: (String) -> Unit,
    onSelectGarageSubTab: (GarageSubTab) -> Unit,
    onSaveVehicle: (GarageVehicle) -> Unit,
    onDeleteVehicle: (String) -> Unit,
    onAttachDocumentToVehicle: (String, VehicleDocumentEntry) -> Unit,
    onRemoveDocumentFromVehicle: (String, String) -> Unit,
    onScheduleExpiryReminder: (GarageVehicle, String, String) -> Unit,
    onOpenPortal: (VehiclePortalKind, String?) -> Unit,
    onOpenToolModal: (ActiveVehicleToolModal?) -> Unit,
    onSwitchToECourts: () -> Unit,
    onOpenAiChat: (String?) -> Unit,
    onOpenReminders: () -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    vehicleLiveState: VehicleLiveFetchState = VehicleLiveFetchState(),
    onDismissVehicleLiveCenter: () -> Unit = {},
    onSelectNativeVehicleService: (NativeVehicleServiceTab) -> Unit = {},
    onUpdateLivePlate: (String) -> Unit = {},
    onUpdateLiveChallanSearchMode: (String) -> Unit = {},
    onUpdateLiveChallanNumber: (String) -> Unit = {},
    onUpdateLiveDlNumber: (String) -> Unit = {},
    onUpdateLiveDlDob: (String) -> Unit = {},
    onUpdateLiveLast5Chassis: (String) -> Unit = {},
    onUpdateLiveVirtualCourtState: (String) -> Unit = {},
    onSelectLiveChallanEngine: (ChallanPortalEngine) -> Unit = {},
    onSelectVirtualCourtDepartment: (String) -> Unit = {},
    onUpdateLiveCaptchaInput: (String) -> Unit = {},
    onRefreshLiveVehicleCaptcha: () -> Unit = {},
    onSubmitLiveVehicleLookup: () -> Unit = {},
    onInstantLookupPlate: (String) -> Unit = {},
    onInstantLookupChallanNumber: (String) -> Unit = {},
    onInstantLookupDl: (String, String) -> Unit = { _, _ -> },
    onRefreshLiveFuelRates: () -> Unit = {},
    onSearchSingleCityFuelRate: (String) -> Unit = {},
    onMarkChallanSettled: (String, String) -> Unit = { _, _ -> },
    onSyncLiveDataToGarage: (String) -> Unit = {},
    onSchedulePuccReminderByPlate: (String, String) -> Unit = { _, _ -> },
    onOpenInteractivePortal: (NativeVehicleServiceTab, String) -> Unit = { _, _ -> },
    appConfig: AppCustomizationConfig = AppCustomizationConfig(),
    onOpenDrawer: () -> Unit = {},
    onOpenShortcutsDrawer: (() -> Unit)? = null,
    vehicleAiContent: @Composable () -> Unit = {}
) {
    val ecColors = LocalECourtsColors.current
    var lookupPlateResult by remember { mutableStateOf<DecodedIndianPlate?>(null) }
    var quickActionInitialPlate by remember { mutableStateOf<String?>(null) }
    var rcDossierPlate by remember { mutableStateOf<String?>(null) }
    var insuranceDetailTarget by remember { mutableStateOf<Pair<String, VehicleType>?>(null) }
    var challanScreenPlate by remember { mutableStateOf<String?>(null) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<GarageVehicle?>(null) }
    var prefillPlateForAdd by remember { mutableStateOf("") }

    BackHandler {
        when {
            vehicleLiveState.isSheetOpen -> onDismissVehicleLiveCenter()
            challanScreenPlate != null -> challanScreenPlate = null
            insuranceDetailTarget != null -> insuranceDetailTarget = null
            rcDossierPlate != null -> rcDossierPlate = null
            quickActionInitialPlate != null -> quickActionInitialPlate = null
            showAddEditDialog -> showAddEditDialog = false
            lookupPlateResult != null -> lookupPlateResult = null
            activeToolModal != null -> onOpenToolModal(null)
            activeTab != VehicleTab.HOME -> onSelectTab(VehicleTab.HOME)
            else -> onSwitchToECourts()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ecColors.canvasBackground)
    ) {
        // Mobility Top Bar (hidden when inside full-featured eVehicle AI chat so eVehicle AI owns the top header)
        if (activeTab != VehicleTab.AI) {
            VehicleTopBar(
                selectedCity = selectedCity,
                garageCount = garageVehicles.size,
                showCityPicker = appConfig.showVehicleTopBarCity,
                showGaragePill = appConfig.showVehicleTopBarGaragePill,
                onOpenDrawer = onOpenDrawer,
                onClickCity = { onOpenToolModal(ActiveVehicleToolModal.CITY_PICKER) },
                onClickGarage = { onSelectTab(VehicleTab.MY_GARAGE) },
                onClickProfile = { onOpenToolModal(ActiveVehicleToolModal.PROFILE) },
                onOpenShortcutsDrawer = onOpenShortcutsDrawer
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "vehicle_tab_content"
            ) { tab ->
                when (tab) {
                    VehicleTab.HOME -> VehicleHomeTabContent(
                        garageVehicles = garageVehicles,
                        appConfig = appConfig,
                        onSearchPlate = { raw ->
                            val clean = normalizeIndianPlate(raw)
                            if (clean.length >= 6) {
                                onInstantLookupPlate(clean)
                                rcDossierPlate = clean
                            } else {
                                quickActionInitialPlate = clean
                            }
                        },
                        onOpenPortal = { kind ->
                            val primaryPlate = garageVehicles.firstOrNull()?.registrationNumber.orEmpty()
                            if (kind == VehiclePortalKind.ECHALLAN) {
                                challanScreenPlate = primaryPlate
                            } else if (kind == VehiclePortalKind.VAHAN_RC && primaryPlate.isNotBlank()) {
                                rcDossierPlate = primaryPlate
                            } else {
                                onOpenPortal(kind, primaryPlate.takeIf { it.isNotBlank() })
                            }
                        },
                        onOpenTab = onSelectTab,
                        onOpenTool = { modal -> onOpenToolModal(modal) },
                        onOpenAddVehicle = {
                            editingVehicle = null
                            prefillPlateForAdd = ""
                            showAddEditDialog = true
                        },
                        onOpenAiChat = { onOpenAiChat(null) }
                    )

                    VehicleTab.INSURANCE -> VehicleInsuranceTabContent(
                        garageVehicles = garageVehicles,
                        appConfig = appConfig,
                        onScheduleReminder = onScheduleExpiryReminder,
                        onOpenInsuranceDetails = { plate, type ->
                            insuranceDetailTarget = plate to type
                        },
                        onOpenAddVehicle = {
                            editingVehicle = null
                            prefillPlateForAdd = ""
                            showAddEditDialog = true
                        },
                        onOpenGarage = { onSelectTab(VehicleTab.MY_GARAGE) },
                        onAskAi = { prompt -> onOpenAiChat(prompt) }
                    )

                    VehicleTab.MY_GARAGE -> VehicleMyGarageTabContent(
                        vehicles = garageVehicles,
                        selectedVehicleId = selectedGarageVehicleId,
                        activeSubTab = activeGarageSubTab,
                        appConfig = appConfig,
                        fetchedChallansByPlate = vehicleLiveState.fetchedChallansByPlate,
                        onSelectVehicle = onSelectGarageVehicle,
                        onSelectSubTab = onSelectGarageSubTab,
                        onAddVehicleClick = {
                            editingVehicle = null
                            prefillPlateForAdd = ""
                            showAddEditDialog = true
                        },
                        onEditVehicleClick = { v ->
                            editingVehicle = v
                            prefillPlateForAdd = ""
                            showAddEditDialog = true
                        },
                        onDeleteVehicleClick = onDeleteVehicle,
                        onAttachDocument = onAttachDocumentToVehicle,
                        onRemoveDocument = onRemoveDocumentFromVehicle,
                        onScheduleReminder = onScheduleExpiryReminder,
                        onOpenPortal = onOpenPortal,
                        onOpenRcDossier = { plate -> rcDossierPlate = plate },
                        onOpenInsuranceDetails = { v -> insuranceDetailTarget = v.registrationNumber to v.vehicleType },
                        onOpenChallansScreen = { plate -> challanScreenPlate = plate },
                        onShowMessage = onShowMessage
                    )

                    VehicleTab.SERVICES -> VehicleServicesTabContent(
                        appConfig = appConfig,
                        onOpenTool = { modal -> onOpenToolModal(modal) },
                        onOpenPortal = { kind -> onOpenPortal(kind, garageVehicles.firstOrNull()?.registrationNumber) },
                        onOpenTab = onSelectTab
                    )

                    VehicleTab.AI -> vehicleAiContent()
                }
            }
        }

        // Floating Capsule Bottom Navigation Bar — respects customizable visible tabs
        if (activeTab != VehicleTab.AI) {
            val visibleVehicleTabs = remember(appConfig) {
                AppCustomizationEngine.visibleVehicleTabs(appConfig)
            }
            VehicleFloatingBottomNavBar(
                activeTab = activeTab,
                visibleTabs = visibleVehicleTabs,
                onSelectTab = onSelectTab
            )
        }
    }

    // Enter Vehicle Number -> Instant Action Sheet (Screenshot 1)
    quickActionInitialPlate?.let { plate ->
        PlateQuickActionDialog(
            initialPlate = plate,
            onDismiss = { quickActionInitialPlate = null },
            onOpenRcDossier = { p -> rcDossierPlate = p },
            onOpenChallans = { p -> challanScreenPlate = p },
            onOpenInsurance = { p, vt -> insuranceDetailTarget = p to vt },
            onOpenFastag = { p -> onOpenPortal(VehiclePortalKind.FASTAG_NHAI, p) },
            onOpenResaleCheck = { _ -> onOpenToolModal(ActiveVehicleToolModal.RESALE_ESTIMATOR) },
            onAskVehicleAi = { prompt -> onOpenAiChat(prompt) }
        )
    }

    // Full Collapsible Vehicle RC Dossier (Screenshot 2)
    rcDossierPlate?.let { plate ->
        val clean = normalizeIndianPlate(plate)
        val match = garageVehicles.firstOrNull { normalizeIndianPlate(it.registrationNumber) == clean }
        VehicleRcDossierDialog(
            plateNumber = clean,
            garageVehicle = match,
            liveRc = vehicleLiveState.fetchedRcByPlate[clean],
            livePucc = vehicleLiveState.fetchedPuccByPlate[clean],
            liveChallans = vehicleLiveState.fetchedChallansByPlate[clean].orEmpty(),
            isInstantLookupLoading = vehicleLiveState.isInstantRtoLookupLoading,
            instantStatusBanner = vehicleLiveState.instantRtoStatusBanner,
            onInstantLookupPlate = onInstantLookupPlate,
            onDismiss = { rcDossierPlate = null },
            onFetchLiveRc = { p ->
                rcDossierPlate = null
                onOpenPortal(VehiclePortalKind.VAHAN_RC, p)
            },
            onOpenOfficialVahanSync = { p ->
                onOpenInteractivePortal(NativeVehicleServiceTab.VAHAN_RC, p)
            },
            onOpenChallans = { p ->
                rcDossierPlate = null
                challanScreenPlate = p
            },
            onOpenInsuranceDetails = { p ->
                rcDossierPlate = null
                insuranceDetailTarget = p to (match?.vehicleType ?: VehicleType.BIKE)
            },
            onFetchLivePucc = { p ->
                rcDossierPlate = null
                onOpenPortal(VehiclePortalKind.PUCC, p)
            },
            onAddToGarage = { p ->
                rcDossierPlate = null
                editingVehicle = match
                prefillPlateForAdd = p
                showAddEditDialog = true
            },
            onAskAiAboutVehicle = { prompt -> onOpenAiChat(prompt) }
        )
    }

    // Insurance Details & Comprehensive vs Third Party Comparison Screen (Screenshots 3 & 4)
    insuranceDetailTarget?.let { (plate, vt) ->
        val clean = normalizeIndianPlate(plate)
        val match = garageVehicles.firstOrNull { normalizeIndianPlate(it.registrationNumber) == clean }
        VehicleInsuranceDetailsDialog(
            plateNumber = clean,
            vehicleType = match?.vehicleType ?: vt,
            garageVehicle = match,
            liveRc = vehicleLiveState.fetchedRcByPlate[clean],
            onInstantLookupPlate = onInstantLookupPlate,
            onDismiss = { insuranceDetailTarget = null },
            onGoToGarage = { onSelectTab(VehicleTab.MY_GARAGE) },
            onEditPolicy = {
                editingVehicle = match
                prefillPlateForAdd = clean
                showAddEditDialog = true
            },
            onSyncLiveVahan = { p ->
                onOpenInteractivePortal(NativeVehicleServiceTab.VAHAN_RC, p)
            },
            onAskAiInsurance = { prompt -> onOpenAiChat(prompt) }
        )
    }

    // Dedicated Pending / Paid Challans Screen (Screenshot 5)
    challanScreenPlate?.let { plate ->
        VehiclePendingPaidChallansDialog(
            initialPlate = plate,
            challansByPlate = vehicleLiveState.fetchedChallansByPlate,
            lastChallanCheckByPlate = vehicleLiveState.lastChallanCheckByPlate,
            isInstantLookupLoading = vehicleLiveState.isInstantRtoLookupLoading,
            instantStatusBanner = vehicleLiveState.instantRtoStatusBanner,
            onInstantLookupPlate = onInstantLookupPlate,
            onDismiss = { challanScreenPlate = null },
            onFetchLiveChallan = { p ->
                challanScreenPlate = null
                onOpenPortal(VehiclePortalKind.ECHALLAN, p)
            },
            onOpenOfficialPortalSync = { p ->
                onOpenInteractivePortal(NativeVehicleServiceTab.ECHALLAN, p)
            },
            onOpenVirtualCourt = { p ->
                challanScreenPlate = null
                onOpenPortal(VehiclePortalKind.VIRTUAL_COURT, p)
            },
            onAskAiContestChallan = { challan ->
                onOpenAiChat(
                    "Analyze Indian traffic e-Challan ${challan.challanNumber} for ${challan.vehicleNumber} (Offence: ${challan.offence}, Fine: ₹${challan.fineAmountInr}, Status: ${challan.status}). Explain Lok Adalat settlement, Virtual Court contesting options, and draft a formal representation if disputed."
                )
            }
        )
    }

    // Dialogs & Sheets
    lookupPlateResult?.let { decoded ->
        val match = garageVehicles.firstOrNull {
            it.registrationNumber.equals(decoded.normalizedPlate, ignoreCase = true)
        }
        VehicleLookupResultDialog(
            decoded = decoded,
            existingVehicle = match,
            liveChallans = vehicleLiveState.fetchedChallansByPlate[decoded.normalizedPlate].orEmpty(),
            liveRc = vehicleLiveState.fetchedRcByPlate[decoded.normalizedPlate],
            livePucc = vehicleLiveState.fetchedPuccByPlate[decoded.normalizedPlate],
            onDismiss = { lookupPlateResult = null },
            onOpenPortal = { kind, plate ->
                lookupPlateResult = null
                onOpenPortal(kind, plate)
            },
            onSaveToGarage = { plate ->
                lookupPlateResult = null
                editingVehicle = match
                prefillPlateForAdd = plate
                showAddEditDialog = true
            },
            onAskAi = { prompt -> onOpenAiChat(prompt) },
            onShowMessage = onShowMessage
        )
    }

    if (vehicleLiveState.isSheetOpen) {
        NativeVehicleLiveCenterDialog(
            state = vehicleLiveState,
            garageVehicles = garageVehicles,
            onDismiss = onDismissVehicleLiveCenter,
            onSelectService = onSelectNativeVehicleService,
            onUpdatePlate = onUpdateLivePlate,
            onUpdateChallanSearchMode = onUpdateLiveChallanSearchMode,
            onUpdateChallanNumber = onUpdateLiveChallanNumber,
            onUpdateDlNumber = onUpdateLiveDlNumber,
            onUpdateDlDob = onUpdateLiveDlDob,
            onUpdateLast5Chassis = onUpdateLiveLast5Chassis,
            onUpdateVirtualCourtState = onUpdateLiveVirtualCourtState,
            onSelectChallanEngine = onSelectLiveChallanEngine,
            onSelectVirtualCourtDepartment = onSelectVirtualCourtDepartment,
            onUpdateCaptchaInput = onUpdateLiveCaptchaInput,
            onRefreshCaptcha = onRefreshLiveVehicleCaptcha,
            onSubmitLookup = onSubmitLiveVehicleLookup,
            onInstantLookupPlate = onInstantLookupPlate,
            onInstantLookupChallanNumber = onInstantLookupChallanNumber,
            onInstantLookupDl = onInstantLookupDl,
            onMarkChallanSettled = onMarkChallanSettled,
            onSyncLiveDataToGarage = onSyncLiveDataToGarage,
            onSchedulePuccReminder = onSchedulePuccReminderByPlate,
            onOpenTool = { modal -> onOpenToolModal(modal) },
            onAskAi = { prompt -> onOpenAiChat(prompt) },
            onShowMessage = onShowMessage,
            onOpenInteractivePortal = { svc ->
                onOpenInteractivePortal(svc, vehicleLiveState.registrationNumber)
            }
        )
    }

    if (showAddEditDialog) {
        AddEditVehicleDialog(
            initialVehicle = editingVehicle,
            prefillPlate = prefillPlateForAdd,
            onDismiss = { showAddEditDialog = false },
            onSave = { saved ->
                onSaveVehicle(saved)
                showAddEditDialog = false
            }
        )
    }

    when (activeToolModal) {
        ActiveVehicleToolModal.DRIVING_EXAM -> DrivingExamDialog(onDismiss = { onOpenToolModal(null) })
        ActiveVehicleToolModal.ROAD_SIGNS -> RoadSignsAndDlDialog(onDismiss = { onOpenToolModal(null) })
        ActiveVehicleToolModal.DRIVING_SCHOOL -> DrivingSchoolGuideDialog(
            selectedCity = selectedCity,
            onDismiss = { onOpenToolModal(null) },
            onOpenSarathiPortal = { onOpenInteractivePortal(NativeVehicleServiceTab.DRIVING_LICENCE, "") },
            onAskAiDrivingSchool = { prompt -> onOpenAiChat(prompt) }
        )
        ActiveVehicleToolModal.TRAFFIC_PENALTIES -> TrafficPenaltiesDialog(
            onDismiss = { onOpenToolModal(null) },
            onOpenVirtualCourt = { onOpenPortal(VehiclePortalKind.VIRTUAL_COURT, null) },
            onAskAi = { prompt -> onOpenAiChat(prompt) }
        )
        ActiveVehicleToolModal.RTO_DIRECTORY -> RtoDirectoryDialog(onDismiss = { onOpenToolModal(null) })
        ActiveVehicleToolModal.RESALE_ESTIMATOR -> ResaleEstimatorDialog(
            garageVehicles = garageVehicles,
            onDismiss = { onOpenToolModal(null) }
        )
        ActiveVehicleToolModal.FUEL_PRICES -> NativeFuelPricesDialog(
            selectedCity = selectedCity,
            liveRates = vehicleLiveState.liveFuelRates,
            isLoading = vehicleLiveState.liveFuelRatesLoading,
            asOfLabel = vehicleLiveState.liveFuelRatesAsOf.orEmpty(),
            sourceLabel = vehicleLiveState.liveFuelRatesSource.orEmpty(),
            errorMessage = vehicleLiveState.liveFuelRatesError,
            onDismiss = { onOpenToolModal(null) },
            onSelectCity = { city -> onSelectCity(city) },
            onRefreshLiveRates = onRefreshLiveFuelRates,
            onSearchCityLiveRate = onSearchSingleCityFuelRate
        )
        ActiveVehicleToolModal.CITY_PICKER -> VehicleCityPickerDialog(
            currentCity = selectedCity,
            onDismiss = { onOpenToolModal(null) },
            onSelectCity = { city ->
                onSelectCity(city)
                onOpenToolModal(null)
            }
        )
        ActiveVehicleToolModal.PROFILE -> VehicleProfileDialog(
            userName = userName,
            userEmail = userEmail,
            selectedCity = selectedCity,
            garageCount = garageVehicles.size,
            remindersCount = remindersCount,
            onDismiss = { onOpenToolModal(null) },
            onOpenGarage = { onSelectTab(VehicleTab.MY_GARAGE) },
            onOpenReminders = onOpenReminders,
            onOpenCityPicker = { onOpenToolModal(ActiveVehicleToolModal.CITY_PICKER) },
            onOpenDrivingExam = { onOpenToolModal(ActiveVehicleToolModal.DRIVING_EXAM) },
            onOpenPenalties = { onOpenToolModal(ActiveVehicleToolModal.TRAFFIC_PENALTIES) },
            onOpenRtoDirectory = { onOpenToolModal(ActiveVehicleToolModal.RTO_DIRECTORY) },
            onSwitchToECourts = onSwitchToECourts,
            onOpenAiChat = { onOpenAiChat(null) },
            onSignOut = onSignOut
        )
        null -> Unit
    }
}

@Composable
private fun VehicleTopBar(
    selectedCity: String,
    garageCount: Int,
    showCityPicker: Boolean = true,
    showGaragePill: Boolean = true,
    onOpenDrawer: () -> Unit = {},
    onClickCity: () -> Unit,
    onClickGarage: () -> Unit,
    onClickProfile: () -> Unit,
    onOpenShortcutsDrawer: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(VehicleDeepBlue, VehicleRoyalBlue)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "Open eVehicle Menu",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Icon(
                        Icons.Filled.DirectionsCar,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(7.dp).size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "eVehicle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    if (showCityPicker) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(onClick = onClickCity)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Color(0xFFBFDBFE), modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = selectedCity,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFDBEAFE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Color(0xFFBFDBFE), modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showGaragePill) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier.clickable(onClick = onClickGarage)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.TwoWheeler, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (garageCount > 0) "Garage ($garageCount)" else "My Garage",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                if (onOpenShortcutsDrawer != null) {
                    IconButton(onClick = onOpenShortcutsDrawer, modifier = Modifier.size(38.dp)) {
                        Icon(
                            Icons.Filled.Bolt,
                            contentDescription = "Open Shortcuts & Hand-Drawn Sign Drawer",
                            tint = GoldAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                IconButton(onClick = onClickProfile, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Filled.AccountCircle,
                        contentDescription = "My Profile",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleHomeTabContent(
    garageVehicles: List<GarageVehicle>,
    appConfig: AppCustomizationConfig = AppCustomizationConfig(),
    onSearchPlate: (String) -> Unit,
    onOpenPortal: (VehiclePortalKind) -> Unit,
    onOpenTab: (VehicleTab) -> Unit,
    onOpenTool: (ActiveVehicleToolModal) -> Unit,
    onOpenAddVehicle: () -> Unit,
    onOpenAiChat: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    var plateInput by remember { mutableStateOf("") }

    val banners = remember {
        listOf(
            Triple("Fetch Live Traffic e-Challans", "Check pending challans, fines & Virtual Court status right inside eVehicle — zero WebView.", VehiclePortalKind.ECHALLAN),
            Triple("Live RC Details & RTO Decode", "Fetch official Vahan RC dossier, fitness & insurance validity natively in-app.", VehiclePortalKind.VAHAN_RC),
            Triple("Live PUCC & Expiry Alarms", "Fetch official PUCC status natively and keep every Garage vehicle compliant.", VehiclePortalKind.PUCC)
        )
    }
    val pagerState = rememberPagerState(pageCount = { banners.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Carousel
        if (appConfig.showVehicleHomeCarousel) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HorizontalPager(
                state = pagerState,
                pageSpacing = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val (title, subtitle, portal) = banners[page]
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clickable { onOpenPortal(portal) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(VehicleDeepBlue, VehicleRoyalBlue, Color(0xFF3B82F6))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f), maxLines = 2)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "Fetch Live In-App →",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(banners.size) { i ->
                    val active = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(if (active) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) VehicleRoyalBlue else ecColors.cardBorder)
                    )
                }
            }
        }
        }

        // Signature IND License Plate Search Bar
        if (appConfig.showVehicleHomePlateSearch) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.5.dp, VehicleRoyalBlue.copy(alpha = 0.45f)),
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(50.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(VehicleIndBadgeBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("●", color = Color(0xFF93C5FD), fontSize = 8.sp)
                        Text("IND", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                OutlinedTextField(
                    value = plateInput,
                    onValueChange = { plateInput = it.uppercase().take(16) },
                    placeholder = {
                        Text(
                            "Enter Vehicle No. (e.g. HR30AB1234)",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = { if (plateInput.isNotBlank()) onSearchPlate(plateInput) }
                    ),
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VehicleRoyalBlue,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable {
                            if (plateInput.isNotBlank()) onSearchPlate(plateInput)
                            else onOpenTool(ActiveVehicleToolModal.RTO_DIRECTORY)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Search, contentDescription = "Search Vehicle", tint = Color.White)
                    }
                }
            }
        }
        }

        // Top Features 4x2 Circular Icon Grid
        if (appConfig.showVehicleHomeTopFeatures) {
        Text(
            text = "Top Features",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = ecColors.primaryText
        )

        val topFeatures = listOf(
            FeatureTileSpec("RC Details", Icons.Filled.DirectionsCar, Color(0xFF2563EB)) { onOpenPortal(VehiclePortalKind.VAHAN_RC) },
            FeatureTileSpec("Pay Challan", Icons.Filled.ReceiptLong, Color(0xFFDC2626)) { onOpenPortal(VehiclePortalKind.ECHALLAN) },
            FeatureTileSpec("Car Insurance", Icons.Filled.Shield, Color(0xFF0D9488)) { onOpenTab(VehicleTab.INSURANCE) },
            FeatureTileSpec("Bike Insurance", Icons.Filled.TwoWheeler, Color(0xFF7C3AED)) { onOpenTab(VehicleTab.INSURANCE) },
            FeatureTileSpec("RTO Lookup", Icons.Filled.LocationOn, Color(0xFFD97706)) { onOpenTool(ActiveVehicleToolModal.RTO_DIRECTORY) },
            FeatureTileSpec("PUCC Check", Icons.Filled.VerifiedUser, Color(0xFF15803D)) { onOpenPortal(VehiclePortalKind.PUCC) },
            FeatureTileSpec("FASTag", Icons.Filled.CreditCard, Color(0xFF0284C7)) { onOpenPortal(VehiclePortalKind.FASTAG_NHAI) },
            FeatureTileSpec("Traffic Rules", Icons.Filled.Gavel, Color(0xFFBE123C)) { onOpenTool(ActiveVehicleToolModal.TRAFFIC_PENALTIES) }
        )

        FeatureTileGrid(items = topFeatures, columns = 4)
        }

        // My Garage Summary Card
        if (appConfig.showVehicleHomeGarageSummary) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("My Garage", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                    Text(
                        text = if (garageVehicles.isEmpty()) "+ Add Vehicle" else "View All (${garageVehicles.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = VehicleRoyalBlue,
                        modifier = Modifier.clickable {
                            if (garageVehicles.isEmpty()) onOpenAddVehicle() else onOpenTab(VehicleTab.MY_GARAGE)
                        }
                    )
                }

                if (garageVehicles.isEmpty()) {
                    Text(
                        text = "Save your car or two-wheeler to track RC, Insurance, PUCC expiry reminders, and e-Challan status synced across devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ecColors.secondaryText
                    )
                    Button(
                        onClick = onOpenAddVehicle,
                        colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Your First Vehicle", fontWeight = FontWeight.Bold)
                    }
                } else {
                    val primary = garageVehicles.first()
                    val insStatus = evaluateComplianceDate(primary.insuranceExpiryDate)
                    val puccStatus = evaluateComplianceDate(primary.puccValidUpto)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ecColors.surfaceVariant)
                            .clickable { onOpenTab(VehicleTab.MY_GARAGE) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(VehicleRoyalBlue.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (primary.vehicleType == VehicleType.CAR || primary.vehicleType == VehicleType.COMMERCIAL) Icons.Filled.DirectionsCar else Icons.Filled.TwoWheeler,
                                contentDescription = null,
                                tint = VehicleRoyalBlue
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(primary.brandModel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                            Text(formatIndianPlate(primary.registrationNumber), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelMedium, color = VehicleRoyalBlue, fontWeight = FontWeight.Bold)
                            Text("Insurance: ${insStatus.health.label} · PUCC: ${puccStatus.health.label}", style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
                        }
                    }
                }
            }
        }
        }

        // Dual-Domain AI Promo Banner
        if (appConfig.showVehicleHomeAiPromo) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (ecColors.isDark) Color(0xFF0E234E) else Color(0xFFEFF6FF),
            border = BorderStroke(1.dp, VehicleRoyalBlue.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAiChat)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(VehicleRoyalBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("eVehicle AI Assistant", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                    Text("Ask eVehicle AI to fetch live challans, RC details, PUCC & My Garage alerts directly in chat.", style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
                }
            }
        }
        }
    }
}

@Composable
private fun VehicleInsuranceTabContent(
    garageVehicles: List<GarageVehicle>,
    appConfig: AppCustomizationConfig = AppCustomizationConfig(),
    onScheduleReminder: (GarageVehicle, String, String) -> Unit,
    onOpenInsuranceDetails: (String, VehicleType) -> Unit,
    onOpenAddVehicle: () -> Unit,
    onOpenGarage: () -> Unit,
    onAskAi: (String) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    val primaryCar = garageVehicles.firstOrNull { it.vehicleType == VehicleType.CAR }
    val primaryBike = garageVehicles.firstOrNull { it.vehicleType == VehicleType.BIKE || it.vehicleType == VehicleType.SCOOTER }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner matching Screenshot 9 ("Hassle-free car & bike Insurance")
        if (appConfig.showVehicleInsuranceHero) {
        Surface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .background(Brush.linearGradient(listOf(VehicleDeepBlue, VehicleRoyalBlue)))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Hassle-free car & bike Insurance", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("✓ Quick claims guide", style = MaterialTheme.typography.labelMedium, color = Color(0xFFBBF7D0), fontWeight = FontWeight.Bold)
                        Text("✓ Save more with NCB & discounts", style = MaterialTheme.typography.labelMedium, color = Color(0xFFBBF7D0), fontWeight = FontWeight.Bold)
                    }
                    Text("Compare Comprehensive vs Third Party plans, inspect coverage, and sync live policy expiry from Vahan RC.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                }
            }
        }
        }

        // 2-column Car & Bike Quick Cards opening full Insurance Details & Comparison Table
        if (appConfig.showVehicleInsuranceQuickCards) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            InsuranceCategoryCard(
                icon = Icons.Filled.DirectionsCar,
                title = "Car Insurance →",
                subtitle = "Compare plans & check cover",
                onClick = { onOpenInsuranceDetails(primaryCar?.registrationNumber.orEmpty(), VehicleType.CAR) },
                modifier = Modifier.weight(1f)
            )
            InsuranceCategoryCard(
                icon = Icons.Filled.TwoWheeler,
                title = "Bike Insurance →",
                subtitle = "1-yr OD, 5-yr TP & NCB guide",
                onClick = { onOpenInsuranceDetails(primaryBike?.registrationNumber.orEmpty(), VehicleType.BIKE) },
                modifier = Modifier.weight(1f)
            )
        }
        }

        // Tracked Policies from Garage (tap any vehicle row to open full Insurance Details Screen)
        if (appConfig.showVehicleInsuranceGaragePolicies) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Your Garage Policies", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                    Text(
                        text = if (garageVehicles.isEmpty()) "+ Add Vehicle" else "Manage",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = VehicleRoyalBlue,
                        modifier = Modifier.clickable { if (garageVehicles.isEmpty()) onOpenAddVehicle() else onOpenGarage() }
                    )
                }
                if (garageVehicles.isEmpty()) {
                    Text("No vehicles added yet. Add a vehicle to track insurance expiry and set renewal alarms.", style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
                } else {
                    garageVehicles.forEach { v ->
                        val status = evaluateComplianceDate(v.insuranceExpiryDate)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenInsuranceDetails(v.registrationNumber, v.vehicleType) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${v.brandModel} (${formatIndianPlate(v.registrationNumber)})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = ecColors.primaryText)
                                Text(status.summary, style = MaterialTheme.typography.bodySmall, color = complianceColor(status.health))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { onOpenInsuranceDetails(v.registrationNumber, v.vehicleType) }) {
                                    Text("View →", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VehicleRoyalBlue)
                                }
                                if (!v.insuranceExpiryDate.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = { onScheduleReminder(v, "Insurance Renewal", v.insuranceExpiryDate) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Remind", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        if (appConfig.showVehicleInsuranceGuides) {
        Text("Types of Motor Insurance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ecColors.primaryText)

        VehicleReferenceCatalog.insuranceGuideTypes.forEach { guide ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ecColors.cardSurface,
                border = BorderStroke(1.dp, ecColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(guide.headline, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                        Surface(shape = RoundedCornerShape(8.dp), color = VehicleRoyalBlue.copy(alpha = 0.12f)) {
                            Text(guide.badge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = VehicleRoyalBlue, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    guide.covers.forEach { pt ->
                        Text("• $pt", style = MaterialTheme.typography.bodySmall, color = ecColors.primaryText)
                    }
                    Text("Not covered: ${guide.doesNotCover}", style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
                    Text(guide.legalNote, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = VehicleActiveGreen)
                }
            }
        }
        }
    }
}

@Composable
private fun InsuranceCategoryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ecColors.cardSurface,
        border = BorderStroke(1.dp, ecColors.cardBorder),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(VehicleRoyalBlue.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = VehicleRoyalBlue, modifier = Modifier.size(24.dp))
            }
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
        }
    }
}

@Composable
private fun VehicleMyGarageTabContent(
    vehicles: List<GarageVehicle>,
    selectedVehicleId: String?,
    activeSubTab: GarageSubTab,
    appConfig: AppCustomizationConfig = AppCustomizationConfig(),
    fetchedChallansByPlate: Map<String, List<LiveChallanRecord>> = emptyMap(),
    onSelectVehicle: (String) -> Unit,
    onSelectSubTab: (GarageSubTab) -> Unit,
    onAddVehicleClick: () -> Unit,
    onEditVehicleClick: (GarageVehicle) -> Unit,
    onDeleteVehicleClick: (String) -> Unit,
    onAttachDocument: (String, VehicleDocumentEntry) -> Unit,
    onRemoveDocument: (String, String) -> Unit,
    onScheduleReminder: (GarageVehicle, String, String) -> Unit,
    onOpenPortal: (VehiclePortalKind, String?) -> Unit,
    onOpenRcDossier: (String) -> Unit,
    onOpenInsuranceDetails: (GarageVehicle) -> Unit,
    onOpenChallansScreen: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val ecColors = LocalECourtsColors.current
    val selectedVehicle = vehicles.firstOrNull { it.id == selectedVehicleId } ?: vehicles.firstOrNull()
    var pendingDocType by remember { mutableStateOf("RC Copy") }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val target = selectedVehicle ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val displayName = uri.lastPathSegment?.substringAfterLast('/')?.take(60) ?: "$pendingDocType Document"
            onAttachDocument(
                target.id,
                VehicleDocumentEntry(
                    docType = pendingDocType,
                    label = "$pendingDocType — $displayName",
                    uriString = uri.toString(),
                    addedDateIso = LocalDate.now().toString()
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("My Garage", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = ecColors.primaryText)
            Button(
                onClick = onAddVehicleClick,
                colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Vehicle", fontWeight = FontWeight.Bold)
            }
        }

        if (selectedVehicle == null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ecColors.cardSurface,
                border = BorderStroke(1.dp, ecColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = VehicleRoyalBlue, modifier = Modifier.size(56.dp))
                    Text("Your Garage is Empty", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                    Text(
                        "Add your car, bike, or scooter to keep RC details, Insurance, PUCC, e-Challan checks, and documents synced in Firebase with local expiry reminders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ecColors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onAddVehicleClick,
                        colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("+ Add Vehicle", fontWeight = FontWeight.Bold)
                    }
                }
            }
            return
        }

        // Horizontal Vehicle Selector Chips (if >1 vehicle)
        if (vehicles.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                vehicles.forEach { v ->
                    FilterChip(
                        selected = v.id == selectedVehicle.id,
                        onClick = { onSelectVehicle(v.id) },
                        label = { Text("${v.brandModel} · ${v.registrationNumber}") }
                    )
                }
            }
        }

        // Royal Blue Circular Podium Showcase Stage
        if (appConfig.showGaragePodiumShowcase) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
            shadowElevation = 6.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(VehicleDeepBlue, VehicleRoyalBlue, Color(0xFF3B82F6))))
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "✦ ${selectedVehicle.brandModel.uppercase()} ✦",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row {
                            IconButton(onClick = { onEditVehicleClick(selectedVehicle) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit Vehicle", tint = Color.White)
                            }
                            IconButton(onClick = { onDeleteVehicleClick(selectedVehicle.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Vehicle", tint = Color(0xFFFCA5A5))
                            }
                        }
                    }

                    // Circular Podium Stage
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (selectedVehicle.vehicleType == VehicleType.CAR || selectedVehicle.vehicleType == VehicleType.COMMERCIAL) Icons.Filled.DirectionsCar else Icons.Filled.TwoWheeler,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(50.dp)
                        )
                    }

                    Surface(shape = CircleShape, color = Color.White) {
                        Text(
                            text = formatIndianPlate(selectedVehicle.registrationNumber),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = VehicleDeepBlue,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }

                    Text(
                        text = listOfNotNull(selectedVehicle.vehicleType.label, selectedVehicle.fuelType, selectedVehicle.rtoCode).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )

                    if (appConfig.showGarageQuickActionPills) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.clickable { onOpenRcDossier(selectedVehicle.registrationNumber) }
                            ) {
                                Text(
                                    "Full RC Dossier →",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.clickable { onOpenChallansScreen(selectedVehicle.registrationNumber) }
                            ) {
                                Text(
                                    "Pending Challans →",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        // Circular Icon Sub-Tabs Row (respects Alerts & Documents visibility toggles)
        val visibleSubTabs = remember(appConfig.showGarageAlertsSubTab, appConfig.showGarageDocumentsSubTab) {
            GarageSubTab.entries.filter { st ->
                when (st) {
                    GarageSubTab.ALERTS -> appConfig.showGarageAlertsSubTab
                    GarageSubTab.DOCUMENTS -> appConfig.showGarageDocumentsSubTab
                    else -> true
                }
            }
        }
        val effectiveSubTab = if (activeSubTab in visibleSubTabs) activeSubTab else visibleSubTabs.first()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            visibleSubTabs.forEach { st ->
                val selected = effectiveSubTab == st
                val icon = when (st) {
                    GarageSubTab.ALERTS -> Icons.Filled.NotificationsActive
                    GarageSubTab.RC_DETAILS -> Icons.Filled.DirectionsCar
                    GarageSubTab.INSURANCE -> Icons.Filled.Shield
                    GarageSubTab.PUCC -> Icons.Filled.VerifiedUser
                    GarageSubTab.DOCUMENTS -> Icons.Filled.Description
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectSubTab(st) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (selected) VehicleRoyalBlue else ecColors.cardSurface)
                            .let {
                                if (!selected) it.border(1.dp, ecColors.cardBorder, CircleShape) else it
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            icon,
                            contentDescription = st.label,
                            tint = if (selected) Color.White else VehicleRoyalBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        st.label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) VehicleRoyalBlue else ecColors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Sub-Tab Body
        when (effectiveSubTab) {
            GarageSubTab.ALERTS -> {
                val ins = evaluateComplianceDate(selectedVehicle.insuranceExpiryDate)
                val pucc = evaluateComplianceDate(selectedVehicle.puccValidUpto)
                GarageAlertRow(
                    title = "Motor Insurance",
                    badge = ins.health.label,
                    badgeColor = complianceColor(ins.health),
                    detail = ins.summary,
                    actionLabel = "View / Renew →",
                    onAction = { onOpenInsuranceDetails(selectedVehicle) }
                )
                val livePlateChallans = fetchedChallansByPlate[normalizeIndianPlate(selectedVehicle.registrationNumber)].orEmpty()
                val livePending = livePlateChallans.filter { it.isPending }
                val liveFine = livePending.sumOf { it.fineAmountInr }
                val effectivePendingCount = maxOf(selectedVehicle.pendingChallanCount, livePending.size)
                GarageAlertRow(
                    title = "Traffic e-Challan",
                    badge = if (effectivePendingCount > 0) "$effectivePendingCount Pending" else selectedVehicle.challanStatus.label,
                    badgeColor = when {
                        effectivePendingCount > 0 || selectedVehicle.challanStatus == ChallanStatus.PENDING -> VehicleDangerRed
                        selectedVehicle.challanStatus == ChallanStatus.SETTLED -> VehicleActiveGreen
                        else -> VehicleWarningAmber
                    },
                    detail = when {
                        livePending.isNotEmpty() -> "${livePending.size} pending challan(s) • Total Fine ${formatInr(liveFine)} (live fetched)"
                        selectedVehicle.pendingChallanCount > 0 -> "${selectedVehicle.pendingChallanCount} pending challan(s) recorded"
                        livePlateChallans.isNotEmpty() -> "All ${livePlateChallans.size} checked challan(s) settled"
                        else -> "Fetch live pending challans directly inside eVehicle"
                    },
                    actionLabel = "Check →",
                    onAction = { onOpenChallansScreen(selectedVehicle.registrationNumber) }
                )
                GarageAlertRow(
                    title = "PUCC Pollution Certificate",
                    badge = pucc.health.label,
                    badgeColor = complianceColor(pucc.health),
                    detail = pucc.summary,
                    actionLabel = if (!selectedVehicle.puccValidUpto.isNullOrBlank()) "Set Reminder" else "Fetch Live",
                    onAction = {
                        val dt = selectedVehicle.puccValidUpto
                        if (!dt.isNullOrBlank()) onScheduleReminder(selectedVehicle, "PUCC Renewal", dt)
                        else onOpenPortal(VehiclePortalKind.PUCC, selectedVehicle.registrationNumber)
                    }
                )
            }

            GarageSubTab.RC_DETAILS -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ecColors.cardSurface,
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueRow("Registration No.", formatIndianPlate(selectedVehicle.registrationNumber), mono = true)
                        KeyValueRow("Make & Model", selectedVehicle.brandModel)
                        KeyValueRow("Vehicle Class", selectedVehicle.vehicleType.label)
                        KeyValueRow("Owner Name", selectedVehicle.ownerName ?: "Not added")
                        KeyValueRow("Fuel Type", selectedVehicle.fuelType ?: "Not added")
                        KeyValueRow("RTO Office", selectedVehicle.rtoOfficeName ?: selectedVehicle.rtoCode ?: "Not decoded")
                        KeyValueRow("Odometer", selectedVehicle.odometerKm?.let { "$it km" } ?: "Not recorded")
                        KeyValueRow("FASTag Bank", selectedVehicle.fastagBank ?: "Not added")
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = {
                                onOpenPortal(VehiclePortalKind.VAHAN_RC, selectedVehicle.registrationNumber)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Text("Fetch Live Vahan RC Details In-App", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            GarageSubTab.INSURANCE -> {
                val ins = evaluateComplianceDate(selectedVehicle.insuranceExpiryDate)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ecColors.cardSurface,
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueRow("Coverage Type", selectedVehicle.insurancePolicyType?.label ?: "Comprehensive")
                        KeyValueRow("Insurer", selectedVehicle.insuranceProvider ?: "Not added")
                        KeyValueRow("Policy Number", selectedVehicle.insurancePolicyNumber ?: "Not added", mono = true)
                        KeyValueRow("Expiry Status", ins.summary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                            OutlinedButton(onClick = { onEditVehicleClick(selectedVehicle) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                Text("Edit Policy")
                            }
                            if (!selectedVehicle.insuranceExpiryDate.isNullOrBlank()) {
                                Button(
                                    onClick = { onScheduleReminder(selectedVehicle, "Insurance Renewal", selectedVehicle.insuranceExpiryDate) },
                                    colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.2f)
                                ) {
                                    Text("Schedule Reminder", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            GarageSubTab.PUCC -> {
                val pucc = evaluateComplianceDate(selectedVehicle.puccValidUpto)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ecColors.cardSurface,
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueRow("Certificate No.", selectedVehicle.puccCertificateNo ?: "Not added", mono = true)
                        KeyValueRow("PUCC Validity", pucc.summary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onOpenPortal(VehiclePortalKind.PUCC, selectedVehicle.registrationNumber)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Fetch Live PUCC")
                            }
                            if (!selectedVehicle.puccValidUpto.isNullOrBlank()) {
                                Button(
                                    onClick = { onScheduleReminder(selectedVehicle, "PUCC Renewal", selectedVehicle.puccValidUpto) },
                                    colors = ButtonDefaults.buttonColors(containerColor = VehicleRoyalBlue, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Set Reminder", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            GarageSubTab.DOCUMENTS -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ecColors.cardSurface,
                    border = BorderStroke(1.dp, ecColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Attach Local Vehicle Documents", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("RC Copy", "Insurance Policy", "PUCC", "Driving Licence").forEach { docType ->
                                OutlinedButton(
                                    onClick = {
                                        pendingDocType = docType
                                        docPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+ $docType", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        if (selectedVehicle.documentEntries.isEmpty()) {
                            Text("No documents attached yet. Tap a category above to link a PDF or image from your device.", style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
                        } else {
                            selectedVehicle.documentEntries.forEach { doc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ecColors.surfaceVariant)
                                        .clickable {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(doc.uriString)).apply {
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(intent)
                                            }.onFailure {
                                                onShowMessage("Could not open document — re-attach if moved.")
                                            }
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.Description, contentDescription = null, tint = VehicleRoyalBlue)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(doc.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = ecColors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${doc.docType} · Added ${doc.addedDateIso}", style = MaterialTheme.typography.labelSmall, color = ecColors.secondaryText)
                                    }
                                    IconButton(onClick = { onRemoveDocument(selectedVehicle.id, doc.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove", tint = VehicleDangerRed, modifier = Modifier.size(18.dp))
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

@Composable
private fun VehicleServicesTabContent(
    appConfig: AppCustomizationConfig = AppCustomizationConfig(),
    onOpenTool: (ActiveVehicleToolModal) -> Unit,
    onOpenPortal: (VehiclePortalKind) -> Unit,
    onOpenTab: (VehicleTab) -> Unit
) {
    val ecColors = LocalECourtsColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (appConfig.showServicesExclusiveCards) {
            Text("Exclusive Services", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ecColors.primaryText)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ExclusiveBlueServiceCard(
                        icon = Icons.Filled.Quiz,
                        title = "Practice Driving Exam",
                        subtitle = "15-Q Sarathi LL Mock Test",
                        onClick = { onOpenTool(ActiveVehicleToolModal.DRIVING_EXAM) },
                        modifier = Modifier.weight(1f)
                    )
                    ExclusiveBlueServiceCard(
                        icon = Icons.Filled.Signpost,
                        title = "DL & Road Signs",
                        subtitle = "Mandatory & Warning Signs",
                        onClick = { onOpenTool(ActiveVehicleToolModal.ROAD_SIGNS) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ExclusiveBlueServiceCard(
                        icon = Icons.Filled.School,
                        title = "Driving School",
                        subtitle = "ADTC, Form 5 & Sarathi LL/DL",
                        onClick = { onOpenTool(ActiveVehicleToolModal.DRIVING_SCHOOL) },
                        modifier = Modifier.weight(1f)
                    )
                    ExclusiveBlueServiceCard(
                        icon = Icons.Filled.Gavel,
                        title = "Traffic Rules & Fines",
                        subtitle = "MV Act Sections & Penalties",
                        onClick = { onOpenTool(ActiveVehicleToolModal.TRAFFIC_PENALTIES) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (appConfig.showServicesOtherTools) {
            Text("Other Services", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
            val otherItems = buildList {
                add(FeatureTileSpec("Fuel & Trip Cost", Icons.Filled.Calculate, Color(0xFFDC2626)) { onOpenTool(ActiveVehicleToolModal.FUEL_PRICES) })
                add(FeatureTileSpec("Resale Value", Icons.Filled.Calculate, Color(0xFF0D9488)) { onOpenTool(ActiveVehicleToolModal.RESALE_ESTIMATOR) })
                add(FeatureTileSpec("RTO Offices", Icons.Filled.LocationOn, Color(0xFFD97706)) { onOpenTool(ActiveVehicleToolModal.RTO_DIRECTORY) })
                if (appConfig.vehicleShowVirtualCourtShortcuts) {
                    add(FeatureTileSpec("Virtual Court", Icons.Filled.Gavel, Color(0xFF7C3AED)) { onOpenPortal(VehiclePortalKind.VIRTUAL_COURT) })
                }
            }
            FeatureTileGrid(items = otherItems, columns = 4)
        }

        if (appConfig.showServicesCarsGrid) {
            Text("Cars", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
            FeatureTileGrid(
                items = listOf(
                    FeatureTileSpec("Car Insurance", Icons.Filled.Shield, Color(0xFF2563EB)) { onOpenTab(VehicleTab.INSURANCE) },
                    FeatureTileSpec("e-Challan", Icons.Filled.ReceiptLong, Color(0xFFDC2626)) { onOpenPortal(VehiclePortalKind.ECHALLAN) },
                    FeatureTileSpec("Resale Price", Icons.Filled.Calculate, Color(0xFF0D9488)) { onOpenTool(ActiveVehicleToolModal.RESALE_ESTIMATOR) },
                    FeatureTileSpec("FASTag Hub", Icons.Filled.CreditCard, Color(0xFF0284C7)) { onOpenPortal(VehiclePortalKind.FASTAG_NHAI) },
                    FeatureTileSpec("Vahan RC", Icons.Filled.DirectionsCar, Color(0xFF1D4ED8)) { onOpenPortal(VehiclePortalKind.VAHAN_RC) },
                    FeatureTileSpec("PUCC Status", Icons.Filled.VerifiedUser, Color(0xFF15803D)) { onOpenPortal(VehiclePortalKind.PUCC) },
                    FeatureTileSpec("My Garage", Icons.Filled.Build, Color(0xFF7C3AED)) { onOpenTab(VehicleTab.MY_GARAGE) },
                    FeatureTileSpec("Fuel Rates", Icons.Filled.FactCheck, Color(0xFFEA580C)) { onOpenTool(ActiveVehicleToolModal.FUEL_PRICES) }
                ),
                columns = 4
            )
        }

        if (appConfig.showServicesTwoWheelersGrid) {
            Text("Two Wheelers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
            FeatureTileGrid(
                items = listOf(
                    FeatureTileSpec("Bike Insurance", Icons.Filled.TwoWheeler, Color(0xFF7C3AED)) { onOpenTab(VehicleTab.INSURANCE) },
                    FeatureTileSpec("Bike Challan", Icons.Filled.ReceiptLong, Color(0xFFDC2626)) { onOpenPortal(VehiclePortalKind.ECHALLAN) },
                    FeatureTileSpec("Bike Value", Icons.Filled.Calculate, Color(0xFF0D9488)) { onOpenTool(ActiveVehicleToolModal.RESALE_ESTIMATOR) },
                    FeatureTileSpec("DL Practice", Icons.Filled.MenuBook, Color(0xFF2563EB)) { onOpenTool(ActiveVehicleToolModal.DRIVING_EXAM) }
                ),
                columns = 4
            )
        }
    }
}

private data class FeatureTileSpec(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
private fun FeatureTileGrid(items: List<FeatureTileSpec>, columns: Int) {
    val ecColors = LocalECourtsColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ecColors.cardSurface,
                        border = BorderStroke(1.dp, ecColors.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = item.onClick)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(item.tint.copy(alpha = 0.13f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(item.icon, contentDescription = item.label, tint = item.tint, modifier = Modifier.size(22.dp))
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ecColors.primaryText,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ExclusiveBlueServiceCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .height(112.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(VehicleDeepBlue, VehicleRoyalBlue)))
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun GarageAlertRow(
    title: String,
    badge: String,
    badgeColor: Color,
    detail: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val ecColors = LocalECourtsColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ecColors.cardSurface,
        border = BorderStroke(1.dp, ecColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ecColors.primaryText)
                    Surface(shape = RoundedCornerShape(8.dp), color = badgeColor.copy(alpha = 0.14f)) {
                        Text(badge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = badgeColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
                Text(detail, style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
            }
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = VehicleRoyalBlue)
            }
        }
    }
}

@Composable
private fun KeyValueRow(label: String, value: String, mono: Boolean = false) {
    val ecColors = LocalECourtsColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ecColors.secondaryText)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            fontWeight = FontWeight.SemiBold,
            color = ecColors.primaryText,
            textAlign = TextAlign.End
        )
    }
}

private fun complianceColor(health: ComplianceHealth): Color = when (health) {
    ComplianceHealth.ACTIVE -> VehicleActiveGreen
    ComplianceHealth.EXPIRING_SOON -> VehicleWarningAmber
    ComplianceHealth.EXPIRED -> VehicleDangerRed
    ComplianceHealth.NOT_SET -> Color(0xFF64748B)
}

@Composable
private fun VehicleFloatingBottomNavBar(
    activeTab: VehicleTab,
    visibleTabs: List<VehicleTab> = VehicleTab.entries,
    onSelectTab: (VehicleTab) -> Unit
) {
    val ecColors = LocalECourtsColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = ecColors.cardSurface,
            border = BorderStroke(1.dp, ecColors.cardBorder),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val allItems = listOf(
                    Triple(VehicleTab.HOME, "Home", Icons.Filled.Home),
                    Triple(VehicleTab.INSURANCE, "Insurance", Icons.Filled.Shield),
                    Triple(VehicleTab.MY_GARAGE, "My Garage", Icons.Filled.DirectionsCar),
                    Triple(VehicleTab.SERVICES, "Services", Icons.Filled.Build),
                    Triple(VehicleTab.AI, "AI", Icons.Filled.AutoAwesome)
                ).filter { (tab, _, _) -> tab in visibleTabs }
                allItems.forEach { (tab, label, icon) ->
                    val selected = activeTab == tab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) VehicleRoyalBlue.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            icon,
                            contentDescription = label,
                            tint = if (selected) VehicleRoyalBlue else ecColors.secondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) VehicleRoyalBlue else ecColors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

