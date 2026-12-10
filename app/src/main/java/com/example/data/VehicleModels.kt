package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

enum class AppWorkspaceMode(val label: String) {
    ECOURTS("eCourts"),
    VEHICLE_INFO("eVehicle")
}

enum class AiAgentDomain(val label: String) {
    ECOURTS("eCourts AI"),
    EVEHICLE("eVehicle AI")
}

enum class VehicleTab(val label: String) {
    HOME("Home"),
    INSURANCE("Insurance"),
    MY_GARAGE("My Garage"),
    SERVICES("Services"),
    AI("eVehicle AI")
}

enum class GarageSubTab(val label: String) {
    ALERTS("Alerts"),
    RC_DETAILS("RC Details"),
    INSURANCE("Insurance"),
    PUCC("PUCC"),
    DOCUMENTS("Documents")
}

enum class ActiveVehicleToolModal {
    DRIVING_EXAM,
    ROAD_SIGNS,
    DRIVING_SCHOOL,
    TRAFFIC_PENALTIES,
    RTO_DIRECTORY,
    RESALE_ESTIMATOR,
    FUEL_PRICES,
    CITY_PICKER,
    PROFILE
}

enum class VehicleAiThinkingMode(
    val label: String,
    val badge: String,
    val description: String
) {
    FAST_LITE(
        label = "Gemini 3.5 Flash Lite",
        badge = "3.5 Lite • Fast",
        description = "Instant answers using Gemini 3.5 Flash Lite with minimal latency"
    ),
    BALANCED(
        label = "Balanced Thinking",
        badge = "3.5 Lite • Smart",
        description = "Balanced reasoning for RC, challan, and MV Act queries"
    ),
    DEEP_THINKING(
        label = "Unrestricted Thinking",
        badge = "Deep Thinking",
        description = "High-depth unrestricted legal & RTO reasoning for contests, claims & drafts"
    ),
    UNRESTRICTED_RESEARCH(
        label = "Deep Research Mode",
        badge = "Deep Research",
        description = "Exhaustive multi-section analysis, Motor Vehicles Act research & court-ready DOCX/PDF drafting"
    )
}

enum class NativeVehicleServiceTab(val label: String, val shortLabel: String) {
    ECHALLAN("e-Challan", "Challan"),
    VAHAN_RC("Vahan RC", "RC"),
    PUCC("PUCC Check", "PUCC"),
    VIRTUAL_COURT("Virtual Court", "vCourt"),
    FASTAG("FASTag Hub", "FASTag"),
    DRIVING_LICENCE("Sarathi DL", "DL")
}

enum class VehicleType(val label: String) {
    CAR("Car"),
    BIKE("Bike"),
    SCOOTER("Scooter"),
    COMMERCIAL("Commercial")
}

enum class InsurancePolicyType(val label: String) {
    COMPREHENSIVE("Comprehensive"),
    THIRD_PARTY("Third Party"),
    OWN_DAMAGE("Own Damage")
}

enum class ChallanStatus(val label: String) {
    SETTLED("Settled"),
    PENDING("Pending"),
    UNCHECKED("Not Checked")
}

enum class ComplianceHealth(val label: String) {
    ACTIVE("Active"),
    EXPIRING_SOON("Expiring Soon"),
    EXPIRED("Expired"),
    NOT_SET("Not Added")
}

data class ComplianceStatusInfo(
    val health: ComplianceHealth,
    val summary: String,
    val daysRemaining: Long? = null
)

data class VehicleDocumentEntry(
    val id: String = UUID.randomUUID().toString().replace("-", "").take(16),
    val docType: String = "RC",
    val label: String = "",
    val uriString: String = "",
    val addedDateIso: String = LocalDate.now().toString()
)

data class GarageVehicle(
    val id: String = UUID.randomUUID().toString().replace("-", "").take(24),
    val userId: String = "",
    val registrationNumber: String = "",
    val vehicleType: VehicleType = VehicleType.BIKE,
    val brandModel: String = "",
    val ownerName: String? = null,
    val fuelType: String? = "Petrol",
    val rtoCode: String? = null,
    val rtoOfficeName: String? = null,
    val registrationDate: String? = null,
    val fitnessValidUpto: String? = null,
    val insuranceExpiryDate: String? = null,
    val insuranceProvider: String? = null,
    val insurancePolicyType: InsurancePolicyType? = InsurancePolicyType.COMPREHENSIVE,
    val insurancePolicyNumber: String? = null,
    val puccValidUpto: String? = null,
    val puccCertificateNo: String? = null,
    val challanStatus: ChallanStatus = ChallanStatus.UNCHECKED,
    val lastChallanCheckedDate: String? = null,
    val pendingChallanCount: Int = 0,
    val fastagBank: String? = null,
    val fastagBalanceNote: String? = null,
    val odometerKm: Int? = null,
    val notes: String? = null,
    val documentEntries: List<VehicleDocumentEntry> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

enum class VehiclePortalKind(
    val title: String,
    val subtitle: String,
    val url: String
) {
    VAHAN_RC(
        title = "Parivahan Vahan RC Status",
        subtitle = "Official MoRTH Vehicle Registration & Fitness Check",
        url = "https://vahan.parivahan.gov.in/nrservices/faces/user/citizen/citizenlogin.xhtml"
    ),
    ECHALLAN(
        title = "Parivahan Traffic e-Challan",
        subtitle = "Official MoRTH Pending Challan & Payment Portal",
        url = "https://echallan.parivahan.gov.in/index/accused-challan"
    ),
    PUCC(
        title = "Parivahan PUCC Verification",
        subtitle = "Official Pollution Under Control Certificate Check",
        url = "https://puc.parivahan.gov.in/puc/views/PucCertificate.xhtml"
    ),
    SARATHI_DL(
        title = "Sarathi Parivahan DL Portal",
        subtitle = "Official Learner & Driving Licence Services",
        url = "https://sarathi.parivahan.gov.in/sarathiservice/stateSelection.do"
    ),
    FASTAG_NHAI(
        title = "NHAI / IHMCL FASTag Services",
        subtitle = "Official FASTag Status, KYC & Recharge Guidance",
        url = "https://ihmcl.co.in/fastag-user/"
    ),
    VIRTUAL_COURT(
        title = "eCourts Virtual Traffic Court",
        subtitle = "Contest or Pay Traffic Challans in Virtual Court",
        url = "https://vcourts.gov.in/virtualcourt/"
    ),
    PARIVAHAN_HOME(
        title = "Parivahan Sewa Portal",
        subtitle = "Official Ministry of Road Transport & Highways",
        url = "https://parivahan.gov.in/parivahan/"
    );

    fun toNativeServiceTab(): NativeVehicleServiceTab = when (this) {
        VAHAN_RC, PARIVAHAN_HOME -> NativeVehicleServiceTab.VAHAN_RC
        ECHALLAN -> NativeVehicleServiceTab.ECHALLAN
        PUCC -> NativeVehicleServiceTab.PUCC
        SARATHI_DL -> NativeVehicleServiceTab.DRIVING_LICENCE
        FASTAG_NHAI -> NativeVehicleServiceTab.FASTAG
        VIRTUAL_COURT -> NativeVehicleServiceTab.VIRTUAL_COURT
    }
}

data class LiveChallanRecord(
    val id: String = UUID.randomUUID().toString().replace("-", "").take(16),
    val challanNumber: String = "",
    val vehicleNumber: String = "",
    val violatorName: String = "",
    val challanDate: String = "",
    val offence: String = "",
    val section: String = "",
    val place: String = "",
    val stateOrRto: String = "",
    val fineAmountInr: Int = 0,
    val status: String = "Pending",
    val isPending: Boolean = true,
    val courtName: String = "",
    val sourcePortal: String = "Parivahan e-Challan",
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Guards against non-challan HTML tables (such as Parivahan's hidden 7-column calendar datepicker
 * where days 1, 8, 15, 22, 29 were previously scraped as fake challan numbers and ₹10–₹29 fines).
 */
fun isValidLiveChallanRecord(record: LiveChallanRecord): Boolean {
    val ch = record.challanNumber.trim()
    if (ch.isBlank()) return false
    val compactCh = ch.replace(Regex("[\\s\\-_/#]"), "")
    val hasDate = record.challanDate.trim().isNotBlank()
    val violator = record.violatorName.trim()
    val violatorIsJustNumber = violator.isBlank() || violator.matches(Regex("^\\d{1,2}$"))
    val isTinyDayNumber = compactCh.matches(Regex("^\\d{1,2}$"))
    val isWeekday = compactCh.lowercase() in setOf(
        "su", "mo", "tu", "we", "th", "fr", "sa",
        "sun", "mon", "tue", "wed", "thu", "fri", "sat"
    )
    if (isWeekday) return false
    // Reject 1-2 digit numeric "challan numbers" (calendar days like 1, 8, 15, 22, 29)
    if (isTinyDayNumber && (!hasDate || violatorIsJustNumber)) return false
    // Also reject any purely 1-2 digit challan number whose fine is also a calendar day (<= 31)
    if (isTinyDayNumber && record.fineAmountInr in 0..31) return false
    // Genuine Parivahan / Virtual Court challan/CNR IDs have >= 4 alphanumeric characters
    if (compactCh.length < 4 && !hasDate) return false
    return true
}

data class LiveVahanRcRecord(
    val registrationNumber: String = "",
    val ownerName: String = "",
    val makerModel: String = "",
    val vehicleClass: String = "",
    val fuelType: String = "",
    val emissionNorms: String = "",
    val rtoOffice: String = "",
    val registrationDate: String = "",
    val fitnessValidUpto: String = "",
    val mvTaxValidUpto: String = "",
    val insuranceCompany: String = "",
    val insurancePolicyNo: String = "",
    val insuranceValidUpto: String = "",
    val puccValidUpto: String = "",
    val puccNumber: String = "",
    val rcStatus: String = "ACTIVE",
    val financer: String = "",
    val chassisMasked: String = "",
    val engineMasked: String = "",
    val blacklistStatus: String = "",
    val ownershipSerial: String = "",
    val vehicleAge: String = "",
    val colour: String = "",
    val cubicCapacity: String = "",
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

data class LiveCityFuelRate(
    val city: String,
    val state: String = "",
    val petrolInr: Double,
    val dieselInr: Double,
    val cngInr: Double? = null,
    val asOfDate: String = "",
    val sourceLabel: String = ""
)

data class LivePuccRecord(
    val registrationNumber: String = "",
    val certificateNumber: String = "",
    val testDate: String = "",
    val validUpto: String = "",
    val fuelType: String = "",
    val emissionNorms: String = "",
    val centreName: String = "",
    val status: String = "Valid",
    val readingsSummary: String = "",
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

data class LiveDlRecord(
    val dlNumber: String = "",
    val holderName: String = "",
    val dobInput: String = "",
    val issueDate: String = "",
    val nonTransportValidUpto: String = "",
    val transportValidUpto: String = "",
    val rtoOffice: String = "",
    val vehicleClasses: String = "",
    val status: String = "ACTIVE",
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

data class VehicleLiveCacheSnapshot(
    val challansByPlate: Map<String, List<LiveChallanRecord>> = emptyMap(),
    val rcByPlate: Map<String, LiveVahanRcRecord> = emptyMap(),
    val puccByPlate: Map<String, LivePuccRecord> = emptyMap(),
    val dlRecords: List<LiveDlRecord> = emptyList(),
    val savedChassisLast5ByPlate: Map<String, String> = emptyMap(),
    val lastChallanCheckByPlate: Map<String, String> = emptyMap()
)

enum class ChallanPortalEngine(
    val label: String,
    val badge: String,
    val subtitle: String
) {
    VIRTUAL_COURT_PLATE_ONLY(
        label = "Plate Only (No Chassis)",
        badge = "NO CHASSIS",
        subtitle = "Official eCourts Virtual Traffic Court — single Vehicle No. + CAPTCHA only"
    ),
    PARIVAHAN_ECHALLAN(
        label = "Parivahan e-Challan",
        badge = "PARIVAHAN",
        subtitle = "MoRTH echallan.parivahan.gov.in (Vehicle / Challan / DL)"
    )
}

data class VehicleLiveFetchState(
    val isSheetOpen: Boolean = false,
    val activeService: NativeVehicleServiceTab = NativeVehicleServiceTab.ECHALLAN,
    val challanEngine: ChallanPortalEngine = ChallanPortalEngine.VIRTUAL_COURT_PLATE_ONLY,
    val registrationNumber: String = "",
    val challanSearchMode: String = "VEHICLE",
    val challanNumberInput: String = "",
    val dlNumberInput: String = "",
    val dlDobInput: String = "",
    val last5ChassisOrEngine: String = "",
    val virtualCourtState: String = "Haryana",
    val virtualCourtDepartments: List<String> = emptyList(),
    val selectedVirtualCourtDepartment: String = "",
    val captchaBitmap: android.graphics.Bitmap? = null,
    val captchaInput: String = "",
    val isCaptchaLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val requiresChassisOrEngine: Boolean = false,
    val portalNote: String? = null,
    val fetchedChallansByPlate: Map<String, List<LiveChallanRecord>> = emptyMap(),
    val lastChallanCheckByPlate: Map<String, String> = emptyMap(),
    val fetchedRcByPlate: Map<String, LiveVahanRcRecord> = emptyMap(),
    val fetchedPuccByPlate: Map<String, LivePuccRecord> = emptyMap(),
    val savedDlRecords: List<LiveDlRecord> = emptyList(),
    val savedChassisLast5ByPlate: Map<String, String> = emptyMap(),
    val aiPendingLookupMessageId: String? = null,
    val isInstantRtoLookupLoading: Boolean = false,
    val instantRtoStatusBanner: String? = null,
    val liveFuelRates: List<LiveCityFuelRate> = emptyList(),
    val liveFuelRatesLoading: Boolean = false,
    val liveFuelRatesError: String? = null,
    val liveFuelRatesAsOf: String? = null,
    val liveFuelRatesSource: String? = null
)

data class DecodedIndianPlate(
    val normalizedPlate: String,
    val formattedPlate: String,
    val isValid: Boolean,
    val isBharatSeries: Boolean = false,
    val stateCode: String = "",
    val stateName: String = "",
    val rtoCode: String = "",
    val rtoOfficeName: String = "",
    val cityOrDistrict: String = "",
    val validationNote: String = ""
)

data class AiVehicleCardData(
    val registrationNumber: String,
    val formattedPlate: String,
    val stateName: String,
    val rtoCode: String,
    val rtoOfficeName: String,
    val brandModel: String? = null,
    val vehicleType: VehicleType? = null,
    val inGarage: Boolean = false,
    val insuranceSummary: String? = null,
    val puccSummary: String? = null,
    val challanSummary: String? = null,
    val lastChallanVerifiedNote: String? = null,
    val highlightedPortal: VehiclePortalKind? = null,
    val liveChallans: List<LiveChallanRecord> = emptyList(),
    val pendingChallanCount: Int = 0,
    val totalPendingFineInr: Int = 0,
    val liveRc: LiveVahanRcRecord? = null,
    val livePucc: LivePuccRecord? = null,
    val pendingLiveService: NativeVehicleServiceTab? = null
)

fun normalizeIndianPlate(raw: String): String =
    raw.uppercase().replace(Regex("[^A-Z0-9]"), "").take(16)

fun isValidIndianPlate(raw: String): Boolean {
    val clean = normalizeIndianPlate(raw)
    if (clean.length < 6 || clean.length > 13) return false
    val standardRegex = Regex("^[A-Z]{2}[0-9]{1,2}[A-Z]{0,3}[0-9]{1,4}$")
    val bharatRegex = Regex("^[0-9]{2}BH[0-9]{4}[A-Z]{1,2}$")
    return standardRegex.matches(clean) || bharatRegex.matches(clean)
}

fun formatIndianPlate(raw: String): String {
    val clean = normalizeIndianPlate(raw)
    if (clean.isBlank()) return ""
    val bhMatch = Regex("^([0-9]{2})(BH)([0-9]{4})([A-Z]{1,2})$").matchEntire(clean)
    if (bhMatch != null) {
        return "${bhMatch.groupValues[1]} ${bhMatch.groupValues[2]} ${bhMatch.groupValues[3]} ${bhMatch.groupValues[4]}"
    }
    val stdMatch = Regex("^([A-Z]{2})([0-9]{1,2})([A-Z]{0,3})([0-9]{1,4})$").matchEntire(clean)
    if (stdMatch != null) {
        val parts = listOf(
            stdMatch.groupValues[1],
            stdMatch.groupValues[2],
            stdMatch.groupValues[3],
            stdMatch.groupValues[4]
        ).filter { it.isNotBlank() }
        return parts.joinToString(" ")
    }
    return clean
}

/**
 * Parses common Indian government portal date formats (YYYY-MM-DD, DD-MM-YYYY, DD/MM/YYYY,
 * DD-MMM-YYYY, DD MMM YYYY, YYYY/MM/DD) into canonical ISO YYYY-MM-DD.
 */
fun parseFlexibleIndianDateToIso(raw: String?): String? {
    val clean = raw?.trim().orEmpty()
    if (clean.isBlank()) return null
    runCatching { return LocalDate.parse(clean).toString() }
    val formatters = listOf(
        java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy", java.util.Locale.ENGLISH),
        java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy", java.util.Locale.ENGLISH),
        java.time.format.DateTimeFormatter.ofPattern("d-M-yyyy", java.util.Locale.ENGLISH),
        java.time.format.DateTimeFormatter.ofPattern("d/M/yyyy", java.util.Locale.ENGLISH),
        java.time.format.DateTimeFormatter.ofPattern("dd-MMM-yyyy", java.util.Locale.ENGLISH),
        java.time.format.DateTimeFormatter.ofPattern("d-MMM-yyyy", java.util.Locale.ENGLISH),
        java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy", java.util.Locale.ENGLISH),
        java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH),
        java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd", java.util.Locale.ENGLISH)
    )
    for (fmt in formatters) {
        val parsed = runCatching { LocalDate.parse(clean, fmt) }.getOrNull()
        if (parsed != null) return parsed.toString()
    }
    return null
}

fun evaluateComplianceDate(isoDate: String?, today: LocalDate = LocalDate.now()): ComplianceStatusInfo {
    val clean = isoDate?.trim().orEmpty()
    if (clean.isBlank()) {
        return ComplianceStatusInfo(ComplianceHealth.NOT_SET, "Not added yet")
    }
    val normalizedIso = parseFlexibleIndianDateToIso(clean)
    val parsed = normalizedIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: return ComplianceStatusInfo(ComplianceHealth.NOT_SET, "Invalid date ($clean)")
    val displayDate = normalizedIso
    val days = ChronoUnit.DAYS.between(today, parsed)
    return when {
        days < 0 -> ComplianceStatusInfo(
            health = ComplianceHealth.EXPIRED,
            summary = "Expired ${-days}d ago ($displayDate)",
            daysRemaining = days
        )
        days == 0L -> ComplianceStatusInfo(
            health = ComplianceHealth.EXPIRING_SOON,
            summary = "Expires today ($displayDate)",
            daysRemaining = 0L
        )
        days <= 30L -> ComplianceStatusInfo(
            health = ComplianceHealth.EXPIRING_SOON,
            summary = "Expiring in ${days}d ($displayDate)",
            daysRemaining = days
        )
        else -> ComplianceStatusInfo(
            health = ComplianceHealth.ACTIVE,
            summary = "Valid till $displayDate (${days}d left)",
            daysRemaining = days
        )
    }
}

fun serializeVehicleDocuments(entries: List<VehicleDocumentEntry>): String {
    if (entries.isEmpty()) return ""
    var subset = entries.take(30)
    while (subset.isNotEmpty()) {
        val arr = JSONArray()
        subset.forEach { doc ->
            arr.put(
                JSONObject().apply {
                    put("id", doc.id.take(32))
                    put("docType", doc.docType.take(40))
                    put("label", doc.label.take(120))
                    put("uriString", doc.uriString.take(400))
                    put("addedDateIso", doc.addedDateIso.take(16))
                }
            )
        }
        val encoded = arr.toString()
        if (encoded.length <= 15_500) return encoded
        subset = subset.dropLast(1)
    }
    return "[]"
}

fun parseVehicleDocuments(rawJson: String?): List<VehicleDocumentEntry> {
    if (rawJson.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(rawJson)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val label = obj.optString("label").trim()
                if (label.isBlank()) continue
                add(
                    VehicleDocumentEntry(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString().take(16) },
                        docType = obj.optString("docType", "RC").ifBlank { "RC" },
                        label = label,
                        uriString = obj.optString("uriString"),
                        addedDateIso = obj.optString("addedDateIso", LocalDate.now().toString())
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

fun parseVehicleType(raw: String?): VehicleType =
    VehicleType.entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
        ?: when (raw?.trim()?.lowercase()) {
            "2w", "two wheeler", "motorcycle", "motorbike" -> VehicleType.BIKE
            "scooty", "moped" -> VehicleType.SCOOTER
            "truck", "cab", "taxi", "auto", "goods" -> VehicleType.COMMERCIAL
            "4w", "four wheeler", "suv", "sedan", "hatchback" -> VehicleType.CAR
            else -> VehicleType.CAR
        }

fun parseInsurancePolicyType(raw: String?): InsurancePolicyType =
    InsurancePolicyType.entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
        ?: when (raw?.trim()?.lowercase()) {
            "tp", "third party", "third-party" -> InsurancePolicyType.THIRD_PARTY
            "od", "own damage", "own-damage" -> InsurancePolicyType.OWN_DAMAGE
            else -> InsurancePolicyType.COMPREHENSIVE
        }

fun parseChallanStatus(raw: String?): ChallanStatus =
    ChallanStatus.entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
        ?: ChallanStatus.UNCHECKED

enum class VehicleDrawerDestination(val title: String) {
    LIVE_CHALLAN("Live Traffic e-Challan"),
    VAHAN_RC("Vahan RC Lookup"),
    PUCC_CHECK("PUCC Verification"),
    VIRTUAL_COURT("Virtual Traffic Court"),
    FASTAG_HUB("FASTag Hub"),
    SARATHI_DL("Sarathi Driving Licence"),
    DRIVING_EXAM("Driving Exam Practice"),
    ROAD_SIGNS("DL & Road Signs"),
    TRAFFIC_PENALTIES("Traffic Rules & Fines"),
    RTO_DIRECTORY("RTO Code Directory"),
    RESALE_ESTIMATOR("Resale Value Estimator"),
    FUEL_PRICES("Fuel & Trip Cost"),
    VEHICLE_AI_CHAT("eVehicle AI Assistant"),
    SHORTCUT_MANAGER("Smart Shortcuts"),
    AI_MEMORY("AI Memory Bank"),
    APP_SCRIPTS("App Scripts & Extensions"),
    SETTINGS("eVehicle Settings"),
    CITY_SELECTOR("Change City"),
    REMINDERS("Expiry Reminders"),
    PROFILE("Account & Garage Profile")
}

enum class VehicleDrawerGroup(val label: String) {
    LIVE_TOOLS("Live RTO & Compliance"),
    RTO_REFERENCE("Driving & RTO Tools"),
    AI_AUTOMATION("AI & Automation"),
    APP_AND_SETTINGS("Settings & Account")
}

enum class VehicleSettingsSection(val title: String, val subtitle: String) {
    HOME_DASHBOARD("Home & Plate Search", "Carousel, IND plate bar, Top Features & top bar"),
    INSURANCE("Insurance Hub", "Hero banner, Car/Bike compare, policies & guides"),
    MY_GARAGE("My Garage", "Podium stage, action pills, alerts, docs & auto-sync"),
    SERVICES("Services & RTO Tools", "Exclusive cards, Cars, Two Wheelers & calculators"),
    VEHICLE_AI("eVehicle AI Assistant", "Hero stage, history bar, thinking, voice, persona & key"),
    LIVE_PORTALS_CAPTCHA("Live Portals & CAPTCHA", "Paste button, Official Sync, caching & Virtual Court"),
    SIDEBAR_DRAWER("eVehicle Sidebar & Drawer", "Presets, category grouping, item visibility & order"),
    DISPLAY_ALERTS_SYSTEM("Theme, Alarms & System", "Light/Dark mode, font size, alarms, scripts & dev")
}

val DEFAULT_VEHICLE_DRAWER_ORDER: List<String> = listOf(
    VehicleDrawerDestination.LIVE_CHALLAN.name,
    VehicleDrawerDestination.VAHAN_RC.name,
    VehicleDrawerDestination.PUCC_CHECK.name,
    VehicleDrawerDestination.VIRTUAL_COURT.name,
    VehicleDrawerDestination.FASTAG_HUB.name,
    VehicleDrawerDestination.SARATHI_DL.name,
    VehicleDrawerDestination.DRIVING_EXAM.name,
    VehicleDrawerDestination.ROAD_SIGNS.name,
    VehicleDrawerDestination.TRAFFIC_PENALTIES.name,
    VehicleDrawerDestination.RTO_DIRECTORY.name,
    VehicleDrawerDestination.RESALE_ESTIMATOR.name,
    VehicleDrawerDestination.FUEL_PRICES.name,
    VehicleDrawerDestination.VEHICLE_AI_CHAT.name,
    VehicleDrawerDestination.SHORTCUT_MANAGER.name,
    VehicleDrawerDestination.AI_MEMORY.name,
    VehicleDrawerDestination.APP_SCRIPTS.name,
    VehicleDrawerDestination.SETTINGS.name,
    VehicleDrawerDestination.REMINDERS.name,
    VehicleDrawerDestination.CITY_SELECTOR.name,
    VehicleDrawerDestination.PROFILE.name
)

val DEFAULT_HIDDEN_VEHICLE_DRAWER_DESTINATIONS: Set<String> = setOf(
    VehicleDrawerDestination.FASTAG_HUB.name,
    VehicleDrawerDestination.RESALE_ESTIMATOR.name,
    VehicleDrawerDestination.FUEL_PRICES.name,
    VehicleDrawerDestination.CITY_SELECTOR.name
)

