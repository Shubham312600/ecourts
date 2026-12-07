package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

enum class AppWorkspaceMode(val label: String) {
    ECOURTS("eCourts"),
    VEHICLE_INFO("Vehicle Info")
}

enum class VehicleTab(val label: String) {
    HOME("Home"),
    INSURANCE("Insurance"),
    MY_GARAGE("My Garage"),
    SERVICES("Services")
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
    TRAFFIC_PENALTIES,
    RTO_DIRECTORY,
    RESALE_ESTIMATOR,
    CITY_PICKER,
    PROFILE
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
        url = "https://ihmcl.co.in/fastag/"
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
    )
}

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
    val highlightedPortal: VehiclePortalKind? = null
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

fun evaluateComplianceDate(isoDate: String?, today: LocalDate = LocalDate.now()): ComplianceStatusInfo {
    val clean = isoDate?.trim().orEmpty()
    if (clean.isBlank()) {
        return ComplianceStatusInfo(ComplianceHealth.NOT_SET, "Not added yet")
    }
    val parsed = runCatching { LocalDate.parse(clean) }.getOrNull()
        ?: return ComplianceStatusInfo(ComplianceHealth.NOT_SET, "Invalid date ($clean)")
    val days = ChronoUnit.DAYS.between(today, parsed)
    return when {
        days < 0 -> ComplianceStatusInfo(
            health = ComplianceHealth.EXPIRED,
            summary = "Expired ${-days}d ago ($clean)",
            daysRemaining = days
        )
        days == 0L -> ComplianceStatusInfo(
            health = ComplianceHealth.EXPIRING_SOON,
            summary = "Expires today ($clean)",
            daysRemaining = 0L
        )
        days <= 30L -> ComplianceStatusInfo(
            health = ComplianceHealth.EXPIRING_SOON,
            summary = "Expiring in ${days}d ($clean)",
            daysRemaining = days
        )
        else -> ComplianceStatusInfo(
            health = ComplianceHealth.ACTIVE,
            summary = "Valid till $clean (${days}d left)",
            daysRemaining = days
        )
    }
}

fun serializeVehicleDocuments(entries: List<VehicleDocumentEntry>): String {
    if (entries.isEmpty()) return ""
    val arr = JSONArray()
    entries.take(30).forEach { doc ->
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
    return arr.toString().take(15_500)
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
