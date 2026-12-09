package com.example.network

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.Log
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.LiveChallanRecord
import com.example.data.LiveDlRecord
import com.example.data.LivePuccRecord
import com.example.data.LiveVahanRcRecord
import com.example.data.NativeVehicleServiceTab
import com.example.data.isValidLiveChallanRecord
import com.example.data.normalizeIndianPlate
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

private const val EVEHICLE_BRIDGE_TAG = "EVehicleLiveBridge"
private const val EVEHICLE_PAGE_TIMEOUT_MS = 28_000L
private const val EVEHICLE_JS_TIMEOUT_MS = 18_000L
private const val EVEHICLE_POLL_MAX_MS = 18_000L
private const val EVEHICLE_OFFSCREEN_WIDTH = 1080
private const val EVEHICLE_OFFSCREEN_HEIGHT = 2400

data class VehicleCaptchaSessionResult(
    val ok: Boolean,
    val captchaBitmap: Bitmap? = null,
    val requiresChassisOrEngine: Boolean = false,
    val portalNote: String? = null,
    val errorMessage: String? = null,
    val availableDepartments: List<String> = emptyList(),
    val selectedDepartment: String = ""
)

data class VehicleChallanFetchResult(
    val ok: Boolean,
    val challans: List<LiveChallanRecord> = emptyList(),
    val message: String = "",
    val errorMessage: String? = null,
    val needsFreshCaptcha: Boolean = false,
    val requiresChassisOrEngine: Boolean = false
)

data class VehicleRcFetchResult(
    val ok: Boolean,
    val record: LiveVahanRcRecord? = null,
    val message: String = "",
    val errorMessage: String? = null,
    val needsFreshCaptcha: Boolean = false
)

data class VehiclePuccFetchResult(
    val ok: Boolean,
    val record: LivePuccRecord? = null,
    val message: String = "",
    val errorMessage: String? = null,
    val needsFreshCaptcha: Boolean = false
)

data class VehicleDlFetchResult(
    val ok: Boolean,
    val record: LiveDlRecord? = null,
    val message: String = "",
    val errorMessage: String? = null,
    val needsFreshCaptcha: Boolean = false
)

enum class PortalAlertKind {
    NONE,
    INVALID_CAPTCHA,
    NOT_FOUND,
    CHASSIS_REQUIRED,
    OTP_REQUIRED,
    GENERIC_ERROR
}

data class PortalAlertClassification(
    val kind: PortalAlertKind,
    val friendlyMessage: String,
    val needsFreshCaptcha: Boolean
)

data class InteractivePortalExtractionResult(
    val ok: Boolean,
    val summary: String,
    val challans: List<LiveChallanRecord> = emptyList(),
    val rcRecord: LiveVahanRcRecord? = null,
    val puccRecord: LivePuccRecord? = null,
    val dlRecord: LiveDlRecord? = null,
    val errorMessage: String? = null
)

data class ChallanXhrInspection(
    val challans: List<LiveChallanRecord> = emptyList(),
    val confirmedNoRecord: Boolean = false,
    val invalidCaptcha: Boolean = false,
    val chassisRequired: Boolean = false,
    val otpRequired: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

/**
 * Pure Kotlin parser & portal-alert classifier for Parivahan / Vahan / PUCC / Virtual Court / Sarathi responses.
 * Kept free of Android framework dependencies so every parsing & calendar-rejection rule is JVM unit-testable.
 */
object EVehicleResponseParser {

    private val weekdayTokens = setOf(
        "su", "mo", "tu", "we", "th", "fr", "sa",
        "sun", "mon", "tue", "wed", "thu", "fri", "sat"
    )

    private val stateCodeToVirtualCourtName = mapOf(
        "AN" to "Andaman and Nicobar",
        "AP" to "Andhra Pradesh",
        "AR" to "Arunachal Pradesh",
        "AS" to "Assam",
        "BR" to "Bihar",
        "CG" to "Chhattisgarh",
        "CH" to "Chandigarh",
        "DD" to "Dadra and Nagar Haveli",
        "DL" to "Delhi",
        "DN" to "Dadra and Nagar Haveli",
        "GA" to "Goa",
        "GJ" to "Gujarat",
        "HP" to "Himachal Pradesh",
        "HR" to "Haryana",
        "JH" to "Jharkhand",
        "JK" to "Jammu and Kashmir",
        "KA" to "Karnataka",
        "KL" to "Kerala",
        "LA" to "Ladakh",
        "LD" to "Lakshadweep",
        "MH" to "Maharashtra",
        "ML" to "Meghalaya",
        "MN" to "Manipur",
        "MP" to "Madhya Pradesh",
        "MZ" to "Mizoram",
        "NL" to "Nagaland",
        "OD" to "Odisha",
        "OR" to "Odisha",
        "PB" to "Punjab",
        "PY" to "Puducherry",
        "RJ" to "Rajasthan",
        "SK" to "Sikkim",
        "TG" to "Telangana",
        "TN" to "Tamil Nadu",
        "TR" to "Tripura",
        "TS" to "Telangana",
        "UA" to "Uttarakhand",
        "UK" to "Uttarakhand",
        "UP" to "Uttar Pradesh",
        "WB" to "West Bengal"
    )

    /**
     * Maps any Indian vehicle plate (e.g. "HR30AG8437", "DL 01 AB 1234") or 2-letter state code
     * to the matching eCourts Virtual Traffic Court state label.
     */
    fun mapStateCodeToVirtualCourtState(plateOrCode: String, fallback: String = "Haryana"): String {
        val clean = normalizeIndianPlate(plateOrCode)
        if (clean.length >= 2 && clean[0].isLetter() && clean[1].isLetter()) {
            val code = clean.substring(0, 2)
            stateCodeToVirtualCourtName[code]?.let { return it }
        }
        return fallback
    }

    fun classifyPortalMessage(rawText: String?): PortalAlertClassification {
        val text = rawText?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
        if (text.isBlank()) {
            return PortalAlertClassification(PortalAlertKind.NONE, "", false)
        }
        val lower = text.lowercase()
        if (
            lower.contains("invalid captcha") ||
            lower.contains("captcha mismatch") ||
            lower.contains("wrong captcha") ||
            lower.contains("enter valid captcha") ||
            lower.contains("captcha does not match") ||
            lower.contains("incorrect captcha") ||
            (lower.contains("verification code") && (lower.contains("mismatch") || lower.contains("invalid") || lower.contains("incorrect") || lower.contains("not match")))
        ) {
            return PortalAlertClassification(
                kind = PortalAlertKind.INVALID_CAPTCHA,
                friendlyMessage = "Invalid CAPTCHA entered. Please enter the refreshed CAPTCHA.",
                needsFreshCaptcha = true
            )
        }
        if (
            lower.contains("chassis") &&
            (lower.contains("not match") || lower.contains("invalid") || lower.contains("enter") || lower.contains("required") || lower.contains("last 5"))
        ) {
            return PortalAlertClassification(
                kind = PortalAlertKind.CHASSIS_REQUIRED,
                friendlyMessage = "Parivahan requires the exact last 5 characters of your Chassis or Engine Number (printed on the RC card).",
                needsFreshCaptcha = true
            )
        }
        if (
            lower.contains("otp") &&
            (lower.contains("enter otp") || lower.contains("sent to") || lower.contains("verify otp") || lower.contains("mobile otp"))
        ) {
            return PortalAlertClassification(
                kind = PortalAlertKind.OTP_REQUIRED,
                friendlyMessage = "Parivahan requested mobile OTP verification for this lookup. Try checking by Challan Number or Virtual Traffic Court.",
                needsFreshCaptcha = false
            )
        }
        if (
            lower.contains("challan not found") ||
            lower.contains("no challan") ||
            lower.contains("no record found") ||
            lower.contains("record not found") ||
            lower.contains("no case found") ||
            lower.contains("no data found") ||
            lower.contains("no details found") ||
            lower.contains("not found") ||
            lower.contains("no pending challan") ||
            lower.contains("invalid dl") ||
            lower.contains("no puc")
        ) {
            return PortalAlertClassification(
                kind = PortalAlertKind.NOT_FOUND,
                friendlyMessage = text,
                needsFreshCaptcha = false
            )
        }
        if (
            lower.contains("invalid") ||
            lower.contains("please enter") ||
            lower.contains("error") ||
            lower.contains("unable to") ||
            lower.contains("failed") ||
            lower.contains("try again") ||
            lower.contains("session expired")
        ) {
            return PortalAlertClassification(
                kind = PortalAlertKind.GENERIC_ERROR,
                friendlyMessage = text,
                needsFreshCaptcha = true
            )
        }
        return PortalAlertClassification(PortalAlertKind.NONE, "", false)
    }

    fun jsonObjectToLowerMap(fieldsObj: JSONObject?): Map<String, String> {
        if (fieldsObj == null) return emptyMap()
        val map = linkedMapOf<String, String>()
        val it = fieldsObj.keys()
        while (it.hasNext()) {
            val k = it.next()
            val value = fieldsObj.optString(k).replace(Regex("\\s+"), " ").trim()
            if (k.isNotBlank() && value.isNotBlank()) {
                map[k.trim().lowercase()] = value
            }
        }
        return map
    }

    private fun pickField(map: Map<String, String>, vararg needles: String): String =
        map.entries.firstOrNull { (k, v) -> v.isNotBlank() && needles.any { k.contains(it) } }?.value.orEmpty()

    fun parseVahanRcFields(fieldsObj: JSONObject?, cleanPlate: String): LiveVahanRcRecord {
        val map = jsonObjectToLowerMap(fieldsObj)
        return LiveVahanRcRecord(
            registrationNumber = cleanPlate,
            ownerName = pickField(map, "owner name", "owner"),
            makerModel = pickField(map, "maker / model", "maker/model", "maker description", "maker", "model"),
            vehicleClass = pickField(map, "vehicle class", "class"),
            fuelType = pickField(map, "fuel type", "fuel"),
            emissionNorms = pickField(map, "emission", "norms", "bharat"),
            rtoOffice = pickField(map, "registering authority", "rto office", "rto"),
            registrationDate = pickField(map, "registration date", "regn date", "reg date"),
            fitnessValidUpto = pickField(map, "fitness/regn upto", "fitness upto", "fitness", "regn upto", "valid upto"),
            mvTaxValidUpto = pickField(map, "mv tax upto", "mv tax", "tax upto"),
            insuranceCompany = pickField(map, "insurance company", "insurer"),
            insurancePolicyNo = pickField(map, "policy no", "policy"),
            insuranceValidUpto = pickField(map, "insurance upto", "insurance valid"),
            puccValidUpto = pickField(map, "pucc upto", "puc upto", "pucc valid", "puc valid"),
            puccNumber = pickField(map, "pucc no", "puc no"),
            rcStatus = pickField(map, "rc status", "status").ifBlank { "ACTIVE" },
            financer = pickField(map, "financer", "financier", "hypothecation"),
            chassisMasked = pickField(map, "chassis"),
            engineMasked = pickField(map, "engine"),
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    fun parsePuccFields(fieldsObj: JSONObject?, cleanPlate: String): LivePuccRecord {
        val map = jsonObjectToLowerMap(fieldsObj)
        return LivePuccRecord(
            registrationNumber = cleanPlate,
            certificateNumber = pickField(map, "certificate", "pucc no", "puc no", "puc certificate"),
            testDate = pickField(map, "test date", "date of testing", "testing date", "issue date", "issue"),
            validUpto = pickField(map, "valid upto", "valid till", "validity", "expiry"),
            fuelType = pickField(map, "fuel"),
            emissionNorms = pickField(map, "norms", "emission", "bharat"),
            centreName = pickField(map, "centre", "center", "station"),
            status = pickField(map, "status").ifBlank { "Valid" },
            readingsSummary = map.entries
                .filter { (k, _) -> k.contains("co") || k.contains("hc") || k.contains("smoke") || k.contains("rpm") }
                .joinToString(" · ") { "${it.key.uppercase()}: ${it.value}" },
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    fun parseSarathiDlFields(fieldsObj: JSONObject?, cleanDl: String, dobDdMmYyyy: String): LiveDlRecord {
        val map = jsonObjectToLowerMap(fieldsObj)
        return LiveDlRecord(
            dlNumber = cleanDl,
            holderName = pickField(map, "holder", "name"),
            dobInput = dobDdMmYyyy.trim(),
            issueDate = pickField(map, "date of issue", "initial issue", "issue"),
            nonTransportValidUpto = pickField(map, "non-transport", "nt valid", "valid upto"),
            transportValidUpto = pickField(map, "transport"),
            rtoOffice = pickField(map, "last transaction", "rto", "licensing authority"),
            vehicleClasses = pickField(map, "class of vehicle", "cov", "vehicle class"),
            status = pickField(map, "current status", "status").ifBlank { "ACTIVE" },
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    fun parseChallanRowsJson(
        rowsArr: JSONArray?,
        fallbackPlate: String,
        sourcePortal: String
    ): List<LiveChallanRecord> {
        if (rowsArr == null) return emptyList()
        return buildList {
            for (i in 0 until rowsArr.length()) {
                val rowObj = rowsArr.optJSONObject(i) ?: continue
                val headersArr = rowObj.optJSONArray("headers") ?: JSONArray()
                val cellsArr = rowObj.optJSONArray("cells") ?: JSONArray()
                val headers = (0 until headersArr.length()).map { headersArr.optString(it).trim().lowercase() }
                val cells = (0 until cellsArr.length()).map { cellsArr.optString(it).trim() }
                if (cells.isEmpty()) continue

                // Reject calendar/datepicker tables & rows (e.g. Su Mo Tu We Th Fr Sa / 1..31 grids)
                if (headers.count { it in weekdayTokens } >= 4) continue
                val nonEmptyCells = cells.filter { it.isNotBlank() }
                val dayNumCount = nonEmptyCells.count { c ->
                    val n = c.toIntOrNull()
                    n != null && n in 1..31 && c.length <= 2
                }
                if (nonEmptyCells.size >= 4 && dayNumCount >= (nonEmptyCells.size * 0.7).toInt()) continue

                fun cellMatching(vararg keys: String): String {
                    val idx = headers.indexOfFirst { h -> keys.any { h.contains(it) } }
                    return if (idx in cells.indices) cells[idx] else ""
                }

                val explicitChallanNo = cellMatching("challan no", "challan number", "cnr", "case no", "notice no")
                val patternChallanNo = cells.firstOrNull {
                    Regex("^[A-Z]{2}[A-Z0-9\\-/]{5,}$", RegexOption.IGNORE_CASE).matches(it) ||
                        Regex("[A-Z]{2}[0-9]{6,}", RegexOption.IGNORE_CASE).containsMatchIn(it) ||
                        Regex("^\\d{8,}$").matches(it)
                }.orEmpty()
                val challanNo = explicitChallanNo.ifBlank { patternChallanNo }
                if (challanNo.isBlank()) continue

                val violator = cellMatching("violator", "accused", "party", "name", "owner")
                    .ifBlank {
                        cells.firstOrNull { c ->
                            c != challanNo && c.length >= 3 && c.any { it.isLetter() } &&
                                !Regex("\\d{2,4}[-/]\\d{2}[-/]\\d{2,4}").containsMatchIn(c)
                        }.orEmpty()
                    }
                val vehicleOrDl = cellMatching("dl/rc", "vehicle", "rc no", "reg")
                    .ifBlank { fallbackPlate }
                val date = cellMatching("date", "time")
                    .ifBlank { cells.firstOrNull { Regex("\\d{2,4}[-/]\\d{2}[-/]\\d{2,4}").containsMatchIn(it) }.orEmpty() }
                val stateOrRto = cellMatching("state", "rto", "district")
                val place = cellMatching("place", "location", "court")
                val offence = cellMatching("offence", "offense", "violation", "reason")
                    .ifBlank { "Traffic Violation ($sourcePortal)" }
                val section = cellMatching("section", "act")
                val amountRaw = cellMatching("amount", "fine", "fee", "rs")
                    .ifBlank {
                        cells.firstOrNull {
                            it != challanNo &&
                                Regex("^(?:₹|Rs\\.?\\s*)?\\d{2,6}(?:\\.\\d{1,2})?$").matches(it.replace(",", ""))
                        }.orEmpty()
                    }
                val fineAmount = Regex("\\d+").find(amountRaw.replace(",", ""))?.value?.toIntOrNull() ?: 0
                val statusRaw = cellMatching("status", "payment", "dispos")
                    .ifBlank { if (sourcePortal.contains("Virtual", true)) "Sent to Virtual Court" else "Pending" }
                val lowerStatus = statusRaw.lowercase()
                val isPending = !(lowerStatus.contains("dispos") || lowerStatus.contains("paid") || lowerStatus.contains("settled") || lowerStatus.contains("closed"))
                val courtName = cellMatching("court")

                val record = LiveChallanRecord(
                    challanNumber = challanNo,
                    vehicleNumber = normalizeIndianPlate(vehicleOrDl).ifBlank { fallbackPlate },
                    violatorName = violator,
                    challanDate = date,
                    offence = offence,
                    section = section,
                    place = place,
                    stateOrRto = stateOrRto,
                    fineAmountInr = fineAmount,
                    status = statusRaw.ifBlank { if (isPending) "Pending" else "Disposed" },
                    isPending = isPending,
                    courtName = courtName,
                    sourcePortal = sourcePortal,
                    fetchedAtMillis = System.currentTimeMillis()
                )
                if (isValidLiveChallanRecord(record)) {
                    add(record)
                }
            }
        }
    }

    /**
     * Parses raw AJAX JSON payloads intercepted from Parivahan e-Challan / Virtual Court XHR/fetch calls.
     * Supports both top-level arrays and nested objects (e.g. { results: [...] }, { data: [...] }, { challanList: [...] }).
     */
    fun parseChallanJsonPayload(
        rawJson: String?,
        fallbackPlate: String,
        sourcePortal: String = "Parivahan e-Challan"
    ): List<LiveChallanRecord> {
        val clean = rawJson?.trim().orEmpty()
        if (clean.isBlank() || (!clean.startsWith("{") && !clean.startsWith("["))) return emptyList()
        val found = linkedMapOf<String, LiveChallanRecord>()

        fun extractFromObject(obj: JSONObject) {
            val challanNo = listOf(
                "challan_no", "challanNo", "challan_number", "challanNumber", "challan_id",
                "cnr_no", "cnrNo", "cnr", "cnr_number", "case_no", "caseNo", "notice_no", "noticeNo"
            ).firstNotNullOfOrNull { key ->
                obj.optString(key).trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
            }.orEmpty()

            if (challanNo.isNotBlank()) {
                val vehicle = listOf(
                    "rc_no", "rcNo", "rc_number", "vehicle_no", "vehicleNo", "veh_no", "reg_no", "regNo",
                    "dl_rc_no", "dl_no", "regn_no", "registration_no"
                ).firstNotNullOfOrNull { key ->
                    obj.optString(key).trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
                }.orEmpty().let { normalizeIndianPlate(it).ifBlank { fallbackPlate } }

                val violator = listOf(
                    "accused_name", "violator_name", "owner_name", "name", "party_name", "accusedName", "violatorName"
                ).firstNotNullOfOrNull { key ->
                    obj.optString(key).trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
                }.orEmpty()

                val date = listOf(
                    "challan_date_time", "challan_date", "challanDate", "date_of_challan",
                    "violation_date", "date_time", "date", "offence_date"
                ).firstNotNullOfOrNull { key ->
                    obj.optString(key).trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
                }.orEmpty()

                val offence = listOf(
                    "offence_details", "offences", "offenses", "offence_list",
                    "offence", "offense", "violation", "act_section", "offence_name"
                ).firstNotNullOfOrNull { key ->
                    val raw = obj.opt(key)
                    when (raw) {
                        is JSONArray -> (0 until raw.length()).mapNotNull { idx ->
                            val item = raw.opt(idx)
                            when (item) {
                                is JSONObject -> item.optString("offence_name")
                                    .ifBlank { item.optString("name") }
                                    .ifBlank { item.optString("description") }
                                    .ifBlank { item.optString("offence") }
                                else -> item?.toString()
                            }?.trim()?.takeIf { it.isNotBlank() && !it.equals("null", true) }
                        }.joinToString("; ").takeIf { it.isNotBlank() }
                        else -> raw?.toString()?.trim()?.takeIf { it.isNotBlank() && !it.equals("null", true) }
                    }
                }.orEmpty().ifBlank { "Traffic Violation ($sourcePortal)" }

                val section = listOf("section", "act", "mv_act", "offence_section", "act_section")
                    .firstNotNullOfOrNull { key ->
                        obj.optString(key).trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
                    }.orEmpty()

                val place = listOf("challan_place", "challan_location", "place", "location", "offence_place")
                    .firstNotNullOfOrNull { key ->
                        obj.optString(key).trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
                    }.orEmpty()

                val stateOrRto = listOf("state_code", "state", "rto_name", "rto", "district")
                    .firstNotNullOfOrNull { key ->
                        obj.optString(key).trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
                    }.orEmpty()

                val amountStr = listOf(
                    "amount", "fine_imposed", "proposed_fine", "fine", "challan_amount", "total_amount", "fee"
                ).firstNotNullOfOrNull { key ->
                    obj.opt(key)?.toString()?.trim()?.takeIf { it.isNotBlank() && !it.equals("null", true) }
                }.orEmpty()
                val fineAmount = Regex("\\d+").find(amountStr.replace(",", ""))?.value?.toIntOrNull() ?: 0

                val statusRaw = listOf("challan_status", "status", "payment_status", "disposition", "virtual_court_status")
                    .firstNotNullOfOrNull { key ->
                        obj.optString(key).trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
                    }.orEmpty().ifBlank { if (sourcePortal.contains("Virtual", true)) "Pending in Virtual Court" else "Pending" }
                val lowerStatus = statusRaw.lowercase()
                val isPending = !(lowerStatus.contains("dispos") || lowerStatus.contains("paid") || lowerStatus.contains("settled") || lowerStatus.contains("closed"))

                val courtName = listOf("court_name", "court", "virtual_court", "court_address")
                    .firstNotNullOfOrNull { key ->
                        obj.optString(key).trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
                    }.orEmpty()

                val rec = LiveChallanRecord(
                    challanNumber = challanNo,
                    vehicleNumber = vehicle,
                    violatorName = violator,
                    challanDate = date,
                    offence = offence,
                    section = section,
                    place = place,
                    stateOrRto = stateOrRto,
                    fineAmountInr = fineAmount,
                    status = statusRaw,
                    isPending = isPending,
                    courtName = courtName,
                    sourcePortal = sourcePortal,
                    fetchedAtMillis = System.currentTimeMillis()
                )
                if (isValidLiveChallanRecord(rec)) {
                    found[challanNo.uppercase()] = rec
                }
            }

            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                when (val child = obj.opt(k)) {
                    is JSONObject -> extractFromObject(child)
                    is JSONArray -> {
                        for (idx in 0 until child.length()) {
                            val elem = child.opt(idx)
                            if (elem is JSONObject) extractFromObject(elem)
                        }
                    }
                }
            }
        }

        runCatching {
            if (clean.startsWith("[")) {
                val arr = JSONArray(clean)
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { extractFromObject(it) }
                }
            } else {
                extractFromObject(JSONObject(clean))
            }
        }
        return found.values.toList()
    }

    /**
     * Parses HTML table fragments returned directly by Virtual Court / Parivahan AJAX endpoints.
     */
    fun parseHtmlFragmentChallans(
        rawHtml: String?,
        fallbackPlate: String,
        sourcePortal: String
    ): List<LiveChallanRecord> {
        val html = rawHtml?.trim().orEmpty()
        if (html.isBlank() || !html.contains("<tr", ignoreCase = true)) return emptyList()
        val trRegex = Regex("<tr[^>]*>(.*?)</tr>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val cellRegex = Regex("<(th|td)[^>]*>(.*?)</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val tagStripRegex = Regex("<[^>]+>")

        fun stripTags(s: String): String = s
            .replace(tagStripRegex, " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&#8377;", "₹")
            .replace(Regex("\\s+"), " ")
            .trim()

        val rowsJson = JSONArray()
        var currentHeaders: List<String> = emptyList()
        for (trMatch in trRegex.findAll(html)) {
            val rowInner = trMatch.groupValues[1]
            val matches = cellRegex.findAll(rowInner).toList()
            if (matches.size < 2) continue
            val isHeaderRow = matches.all { it.groupValues[1].equals("th", ignoreCase = true) }
            val texts = matches.map { stripTags(it.groupValues[2]) }
            if (isHeaderRow || (currentHeaders.isEmpty() && texts.joinToString(" ").lowercase().let {
                    it.contains("challan") || it.contains("cnr") || it.contains("party") || it.contains("proposed fine")
                })
            ) {
                currentHeaders = texts
                continue
            }
            val rowObj = JSONObject().apply {
                put("headers", JSONArray(currentHeaders))
                put("cells", JSONArray(texts))
            }
            rowsJson.put(rowObj)
        }
        return parseChallanRowsJson(rowsJson, fallbackPlate, sourcePortal)
    }

    /**
     * Inspects ALL intercepted XHR/fetch payloads (JSON and HTML fragments) so error responses
     * like `{"status":"failed","message":"Invalid Captcha"}` or `{"status":200,"results":[],"message":"Challan Not Found"}`
     * are accurately classified and NEVER silently treated as empty `ok=true` responses.
     */
    fun inspectChallanXhrPayloads(
        payloads: List<String>,
        fallbackPlate: String,
        sourcePortal: String
    ): ChallanXhrInspection {
        val allChallans = mutableListOf<LiveChallanRecord>()
        var confirmedNoRecord = false
        var invalidCaptcha = false
        var chassisRequired = false
        var otpRequired = false
        var errorMsg: String? = null
        var infoMsg: String? = null

        for (raw in payloads) {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) continue
            if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
                allChallans.addAll(parseChallanJsonPayload(trimmed, fallbackPlate, sourcePortal))
                runCatching {
                    if (trimmed.startsWith("{")) {
                        val obj = JSONObject(trimmed)
                        val msgCandidate = listOf(
                            "message", "msg", "error", "errorMsg", "error_msg",
                            "response_msg", "reason", "captcha_error", "status_message"
                        ).firstNotNullOfOrNull { k ->
                            obj.optString(k).trim().takeIf { it.isNotBlank() && !it.equals("null", true) }
                        }.orEmpty()

                        val statusRaw = obj.opt("status")?.toString()?.trim()?.lowercase().orEmpty()
                        val isExplicitFail = statusRaw in setOf("false", "0", "failed", "fail", "error", "400", "401", "403", "500")

                        if (msgCandidate.isNotBlank()) {
                            val classified = classifyPortalMessage(msgCandidate)
                            when (classified.kind) {
                                PortalAlertKind.INVALID_CAPTCHA -> {
                                    invalidCaptcha = true
                                    errorMsg = classified.friendlyMessage
                                }
                                PortalAlertKind.CHASSIS_REQUIRED -> {
                                    chassisRequired = true
                                    errorMsg = classified.friendlyMessage
                                }
                                PortalAlertKind.OTP_REQUIRED -> {
                                    otpRequired = true
                                    errorMsg = classified.friendlyMessage
                                }
                                PortalAlertKind.NOT_FOUND -> {
                                    confirmedNoRecord = true
                                    infoMsg = classified.friendlyMessage
                                }
                                PortalAlertKind.GENERIC_ERROR -> {
                                    if (errorMsg == null) errorMsg = classified.friendlyMessage
                                }
                                PortalAlertKind.NONE -> {
                                    if (isExplicitFail && errorMsg == null) {
                                        errorMsg = msgCandidate
                                    }
                                }
                            }
                        } else if (isExplicitFail) {
                            if (errorMsg == null) errorMsg = "Portal returned an unsuccessful response. Please refresh CAPTCHA and retry."
                        }

                        // Explicit empty results array with successful status (e.g. { status: 200, results: [] })
                        val resArr = obj.optJSONArray("results") ?: obj.optJSONArray("data") ?: obj.optJSONArray("challanList")
                        if (resArr != null && resArr.length() == 0 && !isExplicitFail && !invalidCaptcha && !otpRequired && !chassisRequired) {
                            confirmedNoRecord = true
                        }
                    }
                }
            } else if (trimmed.contains("<tr", ignoreCase = true) || trimmed.contains("<div", ignoreCase = true) || trimmed.contains("<p", ignoreCase = true)) {
                allChallans.addAll(parseHtmlFragmentChallans(trimmed, fallbackPlate, sourcePortal))
                val plain = trimmed.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                val classified = classifyPortalMessage(plain)
                when (classified.kind) {
                    PortalAlertKind.INVALID_CAPTCHA -> {
                        invalidCaptcha = true
                        errorMsg = classified.friendlyMessage
                    }
                    PortalAlertKind.CHASSIS_REQUIRED -> {
                        chassisRequired = true
                        errorMsg = classified.friendlyMessage
                    }
                    PortalAlertKind.OTP_REQUIRED -> {
                        otpRequired = true
                        errorMsg = classified.friendlyMessage
                    }
                    PortalAlertKind.NOT_FOUND -> {
                        confirmedNoRecord = true
                        infoMsg = classified.friendlyMessage
                    }
                    else -> Unit
                }
            }
        }

        val merged = mergeChallanLists(allChallans, emptyList())
        return ChallanXhrInspection(
            challans = merged,
            confirmedNoRecord = merged.isEmpty() && confirmedNoRecord,
            invalidCaptcha = merged.isEmpty() && invalidCaptcha,
            chassisRequired = merged.isEmpty() && chassisRequired,
            otpRequired = merged.isEmpty() && otpRequired,
            errorMessage = if (merged.isEmpty()) errorMsg else null,
            infoMessage = infoMsg
        )
    }

    fun mergeChallanLists(
        primary: List<LiveChallanRecord>,
        secondary: List<LiveChallanRecord>
    ): List<LiveChallanRecord> {
        val merged = linkedMapOf<String, LiveChallanRecord>()
        (primary + secondary).forEach { rec ->
            if (isValidLiveChallanRecord(rec)) {
                val key = rec.challanNumber.trim().uppercase()
                val existing = merged[key]
                if (existing == null || (existing.fineAmountInr == 0 && rec.fineAmountInr > 0) || existing.offence.startsWith("Traffic Violation")) {
                    merged[key] = rec
                }
            }
        }
        return merged.values.toList()
    }

    /**
     * Parses a unified DOM + XHR JSON extraction payload captured from the Interactive Official Portal Sync WebView.
     */
    fun parseInteractivePortalPayload(
        service: NativeVehicleServiceTab,
        payloadJson: String,
        fallbackPlate: String,
        dlNumber: String = "",
        dob: String = ""
    ): InteractivePortalExtractionResult {
        val obj = runCatching { JSONObject(payloadJson) }.getOrNull()
            ?: return InteractivePortalExtractionResult(
                ok = false,
                summary = "",
                errorMessage = "Could not read data from the official portal page. Wait for the result to appear on screen and tap Extract & Sync again."
            )

        val cleanPlate = normalizeIndianPlate(fallbackPlate)
        val sourceLabel = if (service == NativeVehicleServiceTab.VIRTUAL_COURT) "Virtual Traffic Court" else "Parivahan e-Challan"
        val tableChallans = parseChallanRowsJson(obj.optJSONArray("rows"), cleanPlate, sourceLabel)
        val xhrArr = obj.optJSONArray("xhrPayloads")
        val xhrRawList = buildList {
            if (xhrArr != null) {
                for (i in 0 until xhrArr.length()) {
                    add(xhrArr.optString(i))
                }
            }
        }
        val xhrInspection = inspectChallanXhrPayloads(xhrRawList, cleanPlate, sourceLabel)
        val allChallans = mergeChallanLists(tableChallans, xhrInspection.challans)
        val fieldsObj = obj.optJSONObject("fields")
        val lowerFields = jsonObjectToLowerMap(fieldsObj)
        val bodyText = obj.optString("bodyText").lowercase()

        // Detect RC / PUCC / DL records from extracted key-value pairs
        val rcCandidate = if (lowerFields.isNotEmpty() && lowerFields.keys.any {
                it.contains("owner") || it.contains("maker") || it.contains("registering authority") ||
                    it.contains("fitness") || it.contains("insurance") || it.contains("rc status") ||
                    it.contains("chassis") || it.contains("vehicle class")
            }
        ) {
            val detectedPlate = lowerFields.entries.firstOrNull { (k, _) ->
                k.contains("regn") || k.contains("registration no") || k.contains("vehicle no")
            }?.value?.let { normalizeIndianPlate(it) }.orEmpty().ifBlank { cleanPlate }
            parseVahanRcFields(fieldsObj, detectedPlate).takeIf {
                it.ownerName.isNotBlank() || it.makerModel.isNotBlank() ||
                    it.insuranceValidUpto.isNotBlank() || it.fitnessValidUpto.isNotBlank() ||
                    it.rtoOffice.isNotBlank() || it.puccValidUpto.isNotBlank()
            }
        } else null

        val puccCandidate = if (lowerFields.isNotEmpty() && lowerFields.keys.any {
                it.contains("puc") || it.contains("emission") || it.contains("valid upto") ||
                    it.contains("valid till") || it.contains("test date") || it.contains("certificate")
            }
        ) {
            parsePuccFields(fieldsObj, cleanPlate).takeIf {
                it.validUpto.isNotBlank() || it.certificateNumber.isNotBlank() || it.testDate.isNotBlank()
            }
        } else null

        val dlCandidate = if (lowerFields.isNotEmpty() && lowerFields.keys.any {
                it.contains("holder") || it.contains("non-transport") || it.contains("licensing authority") ||
                    it.contains("class of vehicle") || it.contains("dl no")
            }
        ) {
            val detectedDl = lowerFields.entries.firstOrNull { (k, _) ->
                k.contains("dl no") || k.contains("licence no") || k.contains("license no")
            }?.value?.trim()?.uppercase().orEmpty().ifBlank { dlNumber.trim().uppercase() }
            parseSarathiDlFields(fieldsObj, detectedDl, dob).takeIf {
                it.holderName.isNotBlank() || it.nonTransportValidUpto.isNotBlank() || it.vehicleClasses.isNotBlank()
            }
        } else null

        val summaryParts = mutableListOf<String>()
        if (allChallans.isNotEmpty()) summaryParts.add("${allChallans.size} live challan(s)")
        if (rcCandidate != null) summaryParts.add("Vahan RC details")
        if (puccCandidate != null) summaryParts.add("PUCC certificate")
        if (dlCandidate != null) summaryParts.add("Sarathi DL status")

        if (summaryParts.isNotEmpty()) {
            return InteractivePortalExtractionResult(
                ok = true,
                summary = "Synced ${summaryParts.joinToString(", ")} from official MoRTH/Parivahan portal.",
                challans = allChallans,
                rcRecord = rcCandidate,
                puccRecord = puccCandidate,
                dlRecord = dlCandidate
            )
        }

        if (
            (service == NativeVehicleServiceTab.ECHALLAN || service == NativeVehicleServiceTab.VIRTUAL_COURT) &&
            (bodyText.contains("challan not found") || bodyText.contains("challan details not found") ||
                bodyText.contains("no challan found") || bodyText.contains("no challan details") ||
                bodyText.contains("no pending challan") || bodyText.contains("no record found") ||
                bodyText.contains("record not found") ||
                classifyPortalMessage(bodyText).kind == PortalAlertKind.NOT_FOUND)
        ) {
            return InteractivePortalExtractionResult(
                ok = true,
                summary = "Verified zero pending challans on official $sourceLabel portal!",
                challans = emptyList()
            )
        }

        return InteractivePortalExtractionResult(
            ok = false,
            summary = "",
            errorMessage = "No result table or vehicle details detected on this page yet. Complete the OTP / CAPTCHA search on the portal first, then tap Extract & Sync."
        )
    }

    /**
     * Extracts the last 5 chassis/engine characters cleanly. If the user pastes a full 10–17
     * character VIN/chassis number, automatically keeps the LAST 5 characters as required by
     * Parivahan/PUCC; while typing short inputs (< 10 chars), keeps up to 5 characters.
     */
    fun normalizeLast5ChassisInput(raw: String): String {
        val clean = raw.uppercase().replace(Regex("[^A-Z0-9]"), "")
        return if (clean.length >= 10) clean.takeLast(5) else clean.take(5)
    }

    /**
     * Source-aware challan merge: replaces stale cached records belonging to [sourcePortalKey]
     * (e.g. "virtual" vs "parivahan") while preserving verified challans fetched from other
     * official portals for the same vehicle plate.
     */
    fun mergePortalChallans(
        existing: List<LiveChallanRecord>,
        incoming: List<LiveChallanRecord>,
        sourcePortalKey: String
    ): List<LiveChallanRecord> {
        val validIncoming = incoming.filter(::isValidLiveChallanRecord)
        val key = sourcePortalKey.trim().lowercase()
        val preservedOtherPortals = existing.filter { rec ->
            isValidLiveChallanRecord(rec) && when (key) {
                "virtual" -> !rec.sourcePortal.contains("virtual", ignoreCase = true) && rec.courtName.isBlank()
                "parivahan" -> rec.sourcePortal.contains("virtual", ignoreCase = true) || rec.courtName.isNotBlank()
                else -> false
            }
        }
        return mergeChallanLists(preservedOtherPortals, validIncoming)
    }

    /**
     * Pure Kotlin counterpart of `__evHasMeaningfulChallanXhr` so XHR gating logic can be
     * verified with JVM unit tests. Rejects unrelated token/session/analytics XHRs so polling
     * waits for the real challan search response.
     */
    fun isMeaningfulChallanXhrPayload(payload: String): Boolean {
        val p = payload.trim()
        if (p.length < 8) return false
        val low = p.lowercase()
        val hasChallanData = Regex("(challan_no|challanno|challan_number|challanid|cnr_no|cino|fine_imposed|proposed_fine|offence_name|offense|violator|accused_name|party_name|challan_date|challan_list|results\"\\s*:\\s*\\[)")
            .containsMatchIn(low)
        if (hasChallanData) return true
        val hasHtmlTable = (low.contains("<tr") || low.contains("<table")) &&
            Regex("challan|cnr|fine|offen|violator|party|no\\s*record|not\\s*found").containsMatchIn(low)
        if (hasHtmlTable) return true
        return Regex("(challan\\s*not\\s*found|no\\s*challan|no\\s*record|record\\s*not\\s*found|no\\s*case\\s*found|no\\s*data\\s*found|no\\s*pending\\s*challan|invalid\\s*captcha|wrong\\s*captcha|captcha\\s*mismatch|incorrect\\s*captcha|enter\\s*valid\\s*captcha|enter\\s*otp|verify\\s*otp|mobile\\s*otp|chassis|engine\\s*no|invalid\\s*vehicle)")
            .containsMatchIn(low)
    }

    /**
     * State search aliases used when matching eCourts Virtual Court dropdown options
     * (handles historical/alternate spellings like Odisha/Orissa, Delhi/NCT, J&K/Jammu).
     */
    fun virtualCourtStateSearchTerms(stateName: String): List<String> {
        val clean = stateName.trim()
        if (clean.isBlank()) return listOf("haryana")
        val low = clean.lowercase()
        return buildList {
            add(low)
            when {
                "delhi" in low -> add("nct")
                "jammu" in low || "kashmir" in low -> { add("jammu"); add("kashmir"); add("j&k") }
                "odisha" in low -> add("orissa")
                "uttarakhand" in low -> add("uttaranchal")
                "puducherry" in low -> add("pondicherry")
                "tamil" in low -> add("tamilnadu")
                "himachal" in low -> add("himachal")
                "madhya" in low -> add("madhya")
                "uttar pradesh" in low -> add("u.p")
                "west bengal" in low -> add("bengal")
            }
        }.distinct()
    }
}

/**
 * Invisible, offscreen headless Chromium bridge for official Indian MoRTH / Parivahan /
 * Virtual Traffic Court portals.
 *
 * Key reliability guarantees:
 * 1. Never re-fetches dynamic CAPTCHA image URLs over the network (which would rotate/invalidate
 *    the server-side CAPTCHA token!). Uses same-origin Canvas capture or non-destructive offscreen
 *    WebView Bitmap cropping to exact element bounds.
 * 2. Captures JS alert()/confirm() popups via WebChromeClient so invalid CAPTCHA / not found
 *    messages surface instantly instead of hanging.
 * 3. Uses a Kotlin-driven two-phase submit-and-poll loop that survives full-page HTTP POST
 *    reloads as well as JSF/AJAX partial DOM updates.
 * 4. Scopes all DOM selectors strictly to visible elements (ignoring hidden Bootstrap tabs &
 *    datepicker tables) and extracts both HTML tables and Bootstrap card/div key-value grids.
 */
class EVehicleLiveBridge(private val appContext: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val bridgeMutex = Mutex()
    private val pendingCallbacks = ConcurrentHashMap<String, CancellableContinuation<String>>()

    private var webView: WebView? = null
    private var loadedService: NativeVehicleServiceTab? = null
    private var loadedUrl: String = ""

    @Volatile
    private var pageLoadContinuation: CancellableContinuation<Unit>? = null

    @Volatile
    private var isPageNavigating: Boolean = false

    @Volatile
    private var lastJsDialogMessage: String? = null

    private val pageFinishCounter = AtomicInteger(0)

    fun destroy() {
        pendingCallbacks.values.forEach { cont ->
            if (cont.isActive) runCatching { cont.cancel() }
        }
        pendingCallbacks.clear()
        pageLoadContinuation?.let { cont ->
            if (cont.isActive) runCatching { cont.cancel() }
        }
        pageLoadContinuation = null
        loadedService = null
        loadedUrl = ""
        isPageNavigating = false
        lastJsDialogMessage = null
        val cleanup = {
            val wv = webView
            webView = null
            if (wv != null) {
                runCatching {
                    wv.stopLoading()
                    wv.removeJavascriptInterface("EVehicleAndroidBridge")
                    wv.destroy()
                }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) cleanup() else mainHandler.post(cleanup)
    }

    private inner class JsBridge {
        @JavascriptInterface
        fun onResult(requestId: String, payloadJson: String) {
            val cont = pendingCallbacks.remove(requestId)
            if (cont != null && cont.isActive) {
                runCatching { cont.resume(payloadJson) }
            }
        }
    }

    private fun portalUrlsFor(service: NativeVehicleServiceTab): List<String> = when (service) {
        NativeVehicleServiceTab.ECHALLAN -> listOf(
            "https://echallan.parivahan.gov.in/index/accused-challan"
        )
        NativeVehicleServiceTab.VAHAN_RC -> listOf(
            "https://vahan.parivahan.gov.in/nrservices/faces/user/citizen/searchstatus.xhtml",
            "https://vahan.parivahan.gov.in/nrservices/faces/user/citizen/citizenlogin.xhtml"
        )
        NativeVehicleServiceTab.PUCC -> listOf(
            "https://puc.parivahan.gov.in/puc/views/PucCertificate.xhtml"
        )
        NativeVehicleServiceTab.VIRTUAL_COURT -> listOf(
            "https://vcourts.gov.in/virtualcourt/"
        )
        NativeVehicleServiceTab.DRIVING_LICENCE -> listOf(
            "https://sarathi.parivahan.gov.in/sarathiservice/stateSelection.do",
            "https://sarathi.parivahan.gov.in/sarathiservice/sarathiHomePublic.do?stCode=HR"
        )
        NativeVehicleServiceTab.FASTAG -> listOf(
            "https://ihmcl.co.in/fastag-user/"
        )
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun ensureWebViewOnMain(): WebView = withContext(Dispatchers.Main) {
        webView?.let { return@withContext it }
        val wv = WebView(appContext.applicationContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.loadsImagesAutomatically = true
            settings.blockNetworkImage = false
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.userAgentString =
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            addJavascriptInterface(JsBridge(), "EVehicleAndroidBridge")

            // Measure & layout offscreen with full viewport bounds so government JS & CAPTCHAs render crisply
            measure(
                View.MeasureSpec.makeMeasureSpec(EVEHICLE_OFFSCREEN_WIDTH, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(EVEHICLE_OFFSCREEN_HEIGHT, View.MeasureSpec.EXACTLY)
            )
            layout(0, 0, EVEHICLE_OFFSCREEN_WIDTH, EVEHICLE_OFFSCREEN_HEIGHT)

            webChromeClient = object : WebChromeClient() {
                override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                    val clean = message?.trim().orEmpty()
                    if (clean.isNotBlank()) {
                        lastJsDialogMessage = clean
                        Log.d(EVEHICLE_BRIDGE_TAG, "Captured JS alert: $clean")
                    }
                    result?.confirm()
                    return true
                }

                override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                    val clean = message?.trim().orEmpty()
                    if (clean.isNotBlank()) {
                        lastJsDialogMessage = clean
                        Log.d(EVEHICLE_BRIDGE_TAG, "Captured JS confirm: $clean")
                    }
                    result?.confirm()
                    return true
                }

                override fun onJsPrompt(
                    view: WebView?,
                    url: String?,
                    message: String?,
                    defaultValue: String?,
                    result: JsPromptResult?
                ): Boolean {
                    val clean = message?.trim().orEmpty()
                    if (clean.isNotBlank()) lastJsDialogMessage = clean
                    result?.cancel()
                    return true
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                    return scheme != "http" && scheme != "https"
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    if (!url.isNullOrBlank() && !url.equals("about:blank", ignoreCase = true)) {
                        isPageNavigating = true
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (url.isNullOrBlank() || url.equals("about:blank", ignoreCase = true)) {
                        return
                    }
                    loadedUrl = url
                    isPageNavigating = false
                    pageFinishCounter.incrementAndGet()
                    view?.evaluateJavascript(SHARED_XHR_HOOK_JS, null)
                    val cont = pageLoadContinuation
                    pageLoadContinuation = null
                    if (cont != null && cont.isActive) {
                        runCatching { cont.resume(Unit) }
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        isPageNavigating = false
                        val cont = pageLoadContinuation
                        pageLoadContinuation = null
                        if (cont != null && cont.isActive) {
                            runCatching {
                                cont.resumeWithException(
                                    IllegalStateException("Portal load error: ${error?.description ?: "Network unavailable"}")
                                )
                            }
                        }
                    }
                }
            }
        }
        webView = wv
        wv
    }

    private suspend fun loadUrlLocked(
        service: NativeVehicleServiceTab,
        targetUrl: String,
        forceReload: Boolean
    ) {
        val wv = ensureWebViewOnMain()
        if (!forceReload && loadedService == service && loadedUrl.isNotBlank()) {
            return
        }
        lastJsDialogMessage = null
        isPageNavigating = true
        withTimeout(EVEHICLE_PAGE_TIMEOUT_MS) {
            suspendCancellableCoroutine<Unit> { cont ->
                pageLoadContinuation = cont
                mainHandler.post {
                    wv.stopLoading()
                    wv.loadUrl(targetUrl)
                }
                cont.invokeOnCancellation {
                    if (pageLoadContinuation === cont) pageLoadContinuation = null
                }
            }
        }
        loadedService = service
        isPageNavigating = false
        delay(550)
    }

    private suspend fun loadPageLocked(service: NativeVehicleServiceTab, forceReload: Boolean) {
        val primaryUrl = portalUrlsFor(service).first()
        loadUrlLocked(service, primaryUrl, forceReload)
    }

    private suspend fun evalBridgeJsLocked(jsTemplateWithReqId: String, timeoutMs: Long = EVEHICLE_JS_TIMEOUT_MS): JSONObject {
        val wv = ensureWebViewOnMain()
        val reqId = UUID.randomUUID().toString()
        val quotedReqId = JSONObject.quote(reqId)
        val innerScript = jsTemplateWithReqId.replace("%REQ_ID%", quotedReqId)
        val script = """
            try {
                $innerScript
            } catch (__evErr) {
                try {
                    EVehicleAndroidBridge.onResult($quotedReqId, JSON.stringify({
                        ok: false,
                        error: 'Portal script error: ' + String(__evErr && __evErr.message ? __evErr.message : __evErr),
                        needsFreshCaptcha: true
                    }));
                } catch (_e2) {}
            }
        """.trimIndent()
        val raw = withTimeout(timeoutMs) {
            suspendCancellableCoroutine<String> { cont ->
                pendingCallbacks[reqId] = cont
                mainHandler.post {
                    wv.evaluateJavascript(script, null)
                }
                cont.invokeOnCancellation {
                    pendingCallbacks.remove(reqId)
                }
            }
        }
        return runCatching { JSONObject(raw) }.getOrElse {
            JSONObject().apply {
                put("ok", false)
                put("error", "Unexpected portal response format.")
            }
        }
    }

    private fun decodeDataUrlBitmap(dataUrl: String?): Bitmap? {
        if (dataUrl.isNullOrBlank()) return null
        val b64 = dataUrl.substringAfter("base64,", dataUrl).trim()
        if (b64.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    /**
     * Non-destructive fallback CAPTCHA capture: draws the already-rendered offscreen WebView
     * directly to a Bitmap and crops the exact CAPTCHA bounding box WITHOUT making any extra
     * HTTP request (preserving the exact server-side CAPTCHA session token).
     */
    private suspend fun captureCaptchaRectFromWebView(rectObj: JSONObject?): Bitmap? {
        if (rectObj == null) return null
        val x = rectObj.optDouble("x", -1.0)
        val y = rectObj.optDouble("y", -1.0)
        val w = rectObj.optDouble("w", 0.0)
        val h = rectObj.optDouble("h", 0.0)
        val dpr = rectObj.optDouble("dpr", 1.0).coerceIn(0.5, 4.0)
        if (w < 16.0 || h < 10.0) return null

        val wv = ensureWebViewOnMain()
        return withContext(Dispatchers.Main) {
            runCatching {
                val viewW = wv.width.takeIf { it > 0 } ?: EVEHICLE_OFFSCREEN_WIDTH
                val viewH = wv.height.takeIf { it > 0 } ?: EVEHICLE_OFFSCREEN_HEIGHT
                if (wv.width <= 0 || wv.height <= 0) {
                    wv.measure(
                        View.MeasureSpec.makeMeasureSpec(viewW, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(viewH, View.MeasureSpec.EXACTLY)
                    )
                    wv.layout(0, 0, viewW, viewH)
                }
                val fullBmp = Bitmap.createBitmap(viewW, viewH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(fullBmp)
                canvas.drawColor(android.graphics.Color.WHITE)
                wv.draw(canvas)

                val scale = if (wv.scale > 0.1f) wv.scale.toDouble() else dpr
                val left = (x * scale).roundToInt().coerceIn(0, viewW - 2)
                val top = (y * scale).roundToInt().coerceIn(0, viewH - 2)
                val cropW = (w * scale).roundToInt().coerceIn(16, viewW - left)
                val cropH = (h * scale).roundToInt().coerceIn(10, viewH - top)

                val cropped = Bitmap.createBitmap(fullBmp, left, top, cropW, cropH)
                fullBmp.recycle()
                cropped
            }.getOrNull()
        }
    }

    private fun isBlankOrSolidBitmap(bmp: Bitmap): Boolean {
        if (bmp.width < 16 || bmp.height < 10) return true
        val stepX = (bmp.width / 16).coerceAtLeast(1)
        val stepY = (bmp.height / 8).coerceAtLeast(1)
        val firstPixel = bmp.getPixel(0, 0)
        var nonMatching = 0
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val px = bmp.getPixel(x, y)
                if (px != firstPixel) {
                    val dr = kotlin.math.abs(((px shr 16) and 0xFF) - ((firstPixel shr 16) and 0xFF))
                    val dg = kotlin.math.abs(((px shr 8) and 0xFF) - ((firstPixel shr 8) and 0xFF))
                    val db = kotlin.math.abs((px and 0xFF) - (firstPixel and 0xFF))
                    if (dr + dg + db > 24) {
                        nonMatching++
                        if (nonMatching >= 6) return false
                    }
                }
                x += stepX
            }
            y += stepY
        }
        return true
    }

    /**
     * Rejects square/circular multicolor emblem logos (such as the Digital India tricolor icon)
     * so a portal logo can never accidentally be displayed inside the CAPTCHA box.
     */
    private fun isLikelyLogoOrIconBitmap(bitmap: Bitmap): Boolean {
        if (bitmap.width < 40 || bitmap.height < 14) return true
        val aspect = bitmap.width.toFloat() / bitmap.height.toFloat()
        if (aspect < 1.25f) return true
        // Detect dense tricolor graphic emblems (simultaneous bright orange + green + blue)
        var orangePx = 0
        var greenPx = 0
        var bluePx = 0
        var totalSamples = 0
        val stepX = (bitmap.width / 24).coerceAtLeast(1)
        val stepY = (bitmap.height / 16).coerceAtLeast(1)
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val px = bitmap.getPixel(x, y)
                val a = (px ushr 24) and 0xFF
                if (a >= 128) {
                    val r = (px ushr 16) and 0xFF
                    val g = (px ushr 8) and 0xFF
                    val b = px and 0xFF
                    totalSamples++
                    if (r > 190 && g in 65..175 && b < 75) orangePx++
                    if (g > 115 && r < 105 && b < 110 && g - r > 35) greenPx++
                    if (b > 135 && r < 90 && b - r > 55) bluePx++
                }
                x += stepX
            }
            y += stepY
        }
        if (totalSamples > 20 && aspect < 2.1f && orangePx >= 3 && greenPx >= 3 && bluePx >= 3) {
            return true
        }
        return false
    }

    private suspend fun resolveCaptchaBitmap(obj: JSONObject): Bitmap? {
        val fromDataUrl = decodeDataUrlBitmap(obj.optString("captchaDataUrl"))
        if (fromDataUrl != null &&
            !isBlankOrSolidBitmap(fromDataUrl) &&
            !isLikelyLogoOrIconBitmap(fromDataUrl) &&
            !com.example.ui.components.CaptchaClarityProcessor.assessBitmap(fromDataUrl).isCorruptedOrBlank
        ) {
            return fromDataUrl
        }
        val cropped = captureCaptchaRectFromWebView(obj.optJSONObject("captchaRect"))
        if (cropped != null &&
            !isBlankOrSolidBitmap(cropped) &&
            !isLikelyLogoOrIconBitmap(cropped) &&
            !com.example.ui.components.CaptchaClarityProcessor.assessBitmap(cropped).isCorruptedOrBlank
        ) {
            return cropped
        }
        return null
    }

    /**
     * Kotlin-driven two-phase submit + poll engine that survives BOTH full-page POST reloads
     * AND in-place AJAX/JSF DOM updates, while immediately surfacing JS alert()/confirm() messages.
     */
    private suspend fun submitAndPollLocked(
        fillAndClickJs: String,
        extractJs: String,
        timeoutErrorMessage: String
    ): JSONObject {
        lastJsDialogMessage = null
        val submitRes = evalBridgeJsLocked(fillAndClickJs, timeoutMs = 12_000L)
        if (!submitRes.optBoolean("ok", false)) {
            return submitRes
        }

        val startedAt = System.currentTimeMillis()
        delay(650)

        while (System.currentTimeMillis() - startedAt < EVEHICLE_POLL_MAX_MS) {
            val alertMsg = lastJsDialogMessage
            if (!alertMsg.isNullOrBlank()) {
                lastJsDialogMessage = null
                val classified = EVehicleResponseParser.classifyPortalMessage(alertMsg)
                return JSONObject().apply {
                    when (classified.kind) {
                        PortalAlertKind.NOT_FOUND -> {
                            put("ok", true)
                            put("notFound", true)
                            put("message", classified.friendlyMessage)
                        }
                        PortalAlertKind.CHASSIS_REQUIRED -> {
                            put("ok", false)
                            put("error", classified.friendlyMessage)
                            put("requiresChassis", true)
                            put("needsFreshCaptcha", true)
                        }
                        PortalAlertKind.INVALID_CAPTCHA -> {
                            put("ok", false)
                            put("error", classified.friendlyMessage)
                            put("needsFreshCaptcha", true)
                        }
                        PortalAlertKind.OTP_REQUIRED -> {
                            put("ok", false)
                            put("error", classified.friendlyMessage)
                            put("needsFreshCaptcha", false)
                        }
                        else -> {
                            put("ok", false)
                            put("error", alertMsg)
                            put("needsFreshCaptcha", true)
                        }
                    }
                }
            }

            if (isPageNavigating) {
                delay(350)
                continue
            }

            val pollRes = runCatching {
                evalBridgeJsLocked(extractJs, timeoutMs = 6_000L)
            }.getOrNull()

            if (pollRes != null) {
                when (pollRes.optString("status", "")) {
                    "READY", "ERROR" -> return pollRes
                    else -> Unit
                }
            }
            delay(450)
        }

        // Final snapshot pass before timing out so late-arriving XHR/DOM results are never lost
        val finalRes = runCatching { evalBridgeJsLocked(extractJs, timeoutMs = 4_000L) }.getOrNull()
        if (finalRes != null && finalRes.optString("status") in setOf("READY", "ERROR")) {
            return finalRes
        }

        return JSONObject().apply {
            put("ok", false)
            put("error", timeoutErrorMessage)
            put("needsFreshCaptcha", true)
        }
    }

    private val sharedDomHelperJs = EVehicleSharedDomScripts.DOM_HELPER_JS

    companion object {
        val SHARED_XHR_HOOK_JS: String
            get() = EVehicleSharedDomScripts.XHR_INTERCEPTOR_JS

        val SHARED_INTERACTIVE_EXTRACT_JS: String
            get() = EVehicleSharedDomScripts.INTERACTIVE_EXTRACT_JS
    }

    // =========================================================================
    // 1. PARIVAHAN TRAFFIC e-CHALLAN (echallan.parivahan.gov.in)
    // =========================================================================

    suspend fun prepareEChallanSession(
        searchMode: String = "VEHICLE",
        forceReload: Boolean = true
    ): VehicleCaptchaSessionResult = bridgeMutex.withLock {
        return try {
            loadPageLocked(NativeVehicleServiceTab.ECHALLAN, forceReload = forceReload)
            val safeMode = JSONObject.quote(searchMode.uppercase())
            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    __evClearInterceptedPayloads();
                    var mode = $safeMode;
                    try {
                        // Prefer actual radio inputs (and their bound labels) so we never click a header/nav link
                        var radios = document.querySelectorAll('input[type="radio"]');
                        var clickedRadio = false;
                        for (var r = 0; r < radios.length; r++) {
                            var rad = radios[r];
                            var lbl = rad.id ? document.querySelector('label[for="' + rad.id + '"]') : rad.closest('label');
                            var meta = ((rad.id || '') + ' ' + (rad.name || '') + ' ' + (rad.value || '') + ' ' + (lbl ? (lbl.innerText || lbl.textContent || '') : '')).toLowerCase();
                            var match = (mode === 'VEHICLE' && (meta.indexOf('vehicle') !== -1 || meta.indexOf('rc') !== -1)) ||
                                        (mode === 'CHALLAN' && meta.indexOf('challan') !== -1 && meta.indexOf('vehicle') === -1) ||
                                        (mode === 'DL' && (meta.indexOf('dl') !== -1 || meta.indexOf('licence') !== -1 || meta.indexOf('license') !== -1));
                            if (match) {
                                rad.checked = true;
                                rad.click();
                                rad.dispatchEvent(new Event('change', { bubbles: true }));
                                if (lbl && __evIsVisible(lbl)) lbl.click();
                                clickedRadio = true;
                                break;
                            }
                        }
                        if (!clickedRadio) {
                            var tabs = document.querySelectorAll('a[data-toggle="tab"], button[role="tab"], .nav-tabs a, .nav-pills a');
                            for (var t = 0; t < tabs.length; t++) {
                                if (!__evIsVisible(tabs[t])) continue;
                                var txt = (tabs[t].textContent || '').toLowerCase();
                                var matchTab = (mode === 'VEHICLE' && (txt.indexOf('vehicle') !== -1 || txt.indexOf('rc') !== -1)) ||
                                               (mode === 'CHALLAN' && txt.indexOf('challan') !== -1) ||
                                               (mode === 'DL' && (txt.indexOf('dl') !== -1 || txt.indexOf('licen') !== -1));
                                if (matchTab) { tabs[t].click(); break; }
                            }
                        }
                    } catch (ignore) {}
                    var attempts = 0;
                    function pollCaptcha() {
                        attempts++;
                        var cap = __evFindCaptchaEl();
                        var hasChassis = !!__evFindVisible([
                            'input[id*="chassis" i]', 'input[name*="chassis" i]', 'input[placeholder*="chassis" i]',
                            'input[id*="engine" i]', 'input[placeholder*="engine" i]'
                        ]);
                        var bodyTxt = (document.body ? (document.body.innerText || '') : '').toLowerCase();
                        var note = '';
                        if (bodyTxt.indexOf('otp') !== -1 && !cap) {
                            note = 'Parivahan e-Challan is requesting mobile OTP verification right now.';
                        }
                        if (cap && (cap.tagName === 'CANVAS' || (cap.complete && cap.naturalWidth > 15))) {
                            var shot = __evCaptureCaptchaNonDestructive(cap);
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: true,
                                captchaDataUrl: shot.dataUrl,
                                captchaRect: shot.rect,
                                requiresChassis: hasChassis,
                                portalNote: note,
                                error: ''
                            }));
                            return;
                        }
                        if (attempts < 24) {
                            setTimeout(pollCaptcha, 250);
                        } else {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false,
                                requiresChassis: hasChassis,
                                portalNote: note,
                                error: note || 'Parivahan e-Challan CAPTCHA did not appear (government server slow or busy). Switch to Plate Only (Virtual Court) or tap Refresh.'
                            }));
                        }
                    }
                    setTimeout(pollCaptcha, 350);
                })();
            """.trimIndent()
            val obj = evalBridgeJsLocked(js)
            val bmp = if (obj.optBoolean("ok", false)) resolveCaptchaBitmap(obj) else null
            VehicleCaptchaSessionResult(
                ok = bmp != null,
                captchaBitmap = bmp,
                requiresChassisOrEngine = obj.optBoolean("requiresChassis", false),
                portalNote = obj.optString("portalNote").takeIf { it.isNotBlank() },
                errorMessage = obj.optString("error").takeIf { it.isNotBlank() }
                    ?: if (bmp == null) "Could not capture e-Challan CAPTCHA image. Tap Refresh to retry." else null
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "prepareEChallanSession failed", e)
            VehicleCaptchaSessionResult(
                ok = false,
                requiresChassisOrEngine = false,
                errorMessage = "Parivahan e-Challan connection failed: ${e.message ?: "Network error"}"
            )
        }
    }

    suspend fun submitEChallanSession(
        searchMode: String,
        registrationNumber: String,
        challanNumber: String,
        dlNumber: String,
        last5ChassisOrEngine: String,
        captchaText: String
    ): VehicleChallanFetchResult = bridgeMutex.withLock {
        return try {
            if (loadedService != NativeVehicleServiceTab.ECHALLAN) {
                return VehicleChallanFetchResult(
                    ok = false,
                    errorMessage = "Session expired. Loading a fresh live e-Challan CAPTCHA…",
                    needsFreshCaptcha = true
                )
            }
            val cleanPlate = normalizeIndianPlate(registrationNumber)
            val safeMode = JSONObject.quote(searchMode.uppercase())
            val safePlate = JSONObject.quote(cleanPlate)
            val safeChallan = JSONObject.quote(challanNumber.trim())
            val safeDl = JSONObject.quote(dlNumber.trim().uppercase())
            val safeLast5 = JSONObject.quote(last5ChassisOrEngine.trim().uppercase())
            val safeCaptcha = JSONObject.quote(captchaText.trim())

            val fillAndClickJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    // CRITICAL: clear stale page-load XHRs & alerts BEFORE submitting!
                    __evClearInterceptedPayloads();
                    var mode = $safeMode;
                    var plate = $safePlate;
                    var challanNo = $safeChallan;
                    var dlNo = $safeDl;
                    var last5 = $safeLast5;
                    var capVal = $safeCaptcha;

                    if (mode === 'VEHICLE') {
                        var vIn = __evFindVisible(['#vehicle_number', 'input[name*="vehicle" i]', 'input[id*="vehicle" i]', 'input[placeholder*="vehicle" i]', 'input[placeholder*="reg" i]']);
                        __evSetInputValue(vIn, plate);
                        if (last5) {
                            var cIn = __evFindVisible(['#chassis_number', '#engine_number', 'input[name*="chassis" i]', 'input[id*="chassis" i]', 'input[placeholder*="chassis" i]', 'input[placeholder*="engine" i]']);
                            __evSetInputValue(cIn, last5);
                        }
                    } else if (mode === 'CHALLAN') {
                        var chIn = __evFindVisible(['#challan_number', 'input[name*="challan" i]', 'input[id*="challan" i]', 'input[placeholder*="challan" i]']);
                        __evSetInputValue(chIn, challanNo);
                    } else if (mode === 'DL') {
                        var dlIn = __evFindVisible(['#dl_number', 'input[name*="dl" i]', 'input[id*="dl" i]', 'input[placeholder*="dl" i]', 'input[placeholder*="licence" i]']);
                        __evSetInputValue(dlIn, dlNo);
                    }

                    var capIn = __evFindVisible(['#captcha', 'input[name*="captcha" i]', 'input[id*="captcha" i]', 'input[placeholder*="captcha" i]']);
                    if (!capIn) {
                        var vis = __evFindVisibleInputs();
                        capIn = vis.length > 0 ? vis[vis.length - 1] : null;
                    }
                    __evSetInputValue(capIn, capVal);

                    var scope = (capIn && capIn.closest('form')) || document;
                    var btn = __evFindVisible(['#get_detail', 'button[id*="detail" i]', 'button[type="submit"]', 'input[type="submit"]'], scope)
                        || __evFindVisible(['#get_detail', 'button[id*="detail" i]', 'button[type="submit"]', 'input[type="submit"]']);
                    if (!btn) {
                        var btns = scope.querySelectorAll('button, input[type="button"], a.btn');
                        for (var b = 0; b < btns.length; b++) {
                            if (!__evIsVisible(btns[b])) continue;
                            var t = (btns[b].textContent || btns[b].value || '').toLowerCase();
                            if (t.indexOf('get detail') !== -1 || t.indexOf('submit') !== -1 || t.indexOf('search') !== -1) {
                                btn = btns[b];
                                break;
                            }
                        }
                    }
                    if (!btn) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            ok: false, error: 'Could not locate Get Detail button on e-Challan portal.', needsFreshCaptcha: true
                        }));
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, submitted: true }));
                    setTimeout(function() { btn.click(); }, 40);
                })();
            """.trimIndent()

            val extractJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    var rowsOut = __evExtractChallanRows();
                    var xhrOut = __evGetInterceptedPayloads();
                    var bannerErr = __evCollectErrorBannerText();
                    var bodyText = (document.body ? (document.body.innerText || '') : '').replace(/\s+/g, ' ').trim();
                    var combined = (bannerErr ? (bannerErr + ' ') : '') + bodyText;
                    var lower = combined.toLowerCase();

                    if (rowsOut.length > 0) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'READY', ok: true, rows: rowsOut, xhrPayloads: xhrOut,
                            bannerErr: bannerErr, bodyText: bodyText.slice(0, 4000)
                        }));
                        return;
                    }
                    // Only resolve early on intercepted XHRs that actually contain challan data
                    // or a definitive portal response (ignore token/session/dropdown XHRs!).
                    if (__evHasMeaningfulChallanXhr(xhrOut)) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'READY', ok: true, rows: [], xhrPayloads: xhrOut,
                            bannerErr: bannerErr, bodyText: bodyText.slice(0, 4000)
                        }));
                        return;
                    }
                    if (lower.indexOf('challan not found') !== -1 || lower.indexOf('no challan found') !== -1 || lower.indexOf('no record found') !== -1 || lower.indexOf('no pending challan') !== -1 || lower.indexOf('challan details not found') !== -1) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'READY', ok: true, rows: [], confirmedNoRecord: true,
                            message: 'Verified: 0 pending challans found on official Parivahan e-Challan!'
                        }));
                        return;
                    }
                    if (lower.indexOf('invalid captcha') !== -1 || lower.indexOf('captcha mismatch') !== -1 || lower.indexOf('enter valid captcha') !== -1 || lower.indexOf('wrong captcha') !== -1 || lower.indexOf('incorrect captcha') !== -1) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false, error: 'Invalid CAPTCHA entered. A fresh CAPTCHA has been loaded — please re-enter it.', needsFreshCaptcha: true
                        }));
                        return;
                    }
                    if (lower.indexOf('chassis') !== -1 && (lower.indexOf('not match') !== -1 || lower.indexOf('invalid') !== -1 || lower.indexOf('enter') !== -1 || lower.indexOf('required') !== -1)) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false,
                            error: 'Parivahan e-Challan asks for last 5 Chassis/Engine digits for this search. Tip: Switch to "Plate Only (No Chassis)" above to fetch challans with ONLY Vehicle No. + CAPTCHA!',
                            requiresChassis: true, needsFreshCaptcha: true
                        }));
                        return;
                    }
                    if (lower.indexOf('otp') !== -1 && (lower.indexOf('enter otp') !== -1 || lower.indexOf('sent to') !== -1 || lower.indexOf('verify otp') !== -1 || lower.indexOf('mobile otp') !== -1)) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false,
                            error: 'Parivahan e-Challan requested Mobile OTP for this vehicle. Switch to "Plate Only (No Chassis)" for instant no-OTP lookup, or tap "Open Official Portal" to enter OTP.',
                            needsFreshCaptcha: false
                        }));
                        return;
                    }
                    if (bannerErr && bannerErr.length >= 6) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false, error: bannerErr, needsFreshCaptcha: true
                        }));
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ status: 'PENDING' }));
                })();
            """.trimIndent()

            val obj = submitAndPollLocked(
                fillAndClickJs = fillAndClickJs,
                extractJs = extractJs,
                timeoutErrorMessage = "Parivahan e-Challan did not respond in time. Try 'Plate Only (No Chassis)' mode above, or refresh CAPTCHA and retry."
            )
            val rawOk = obj.optBoolean("ok", false)
            val parsedTable = EVehicleResponseParser.parseChallanRowsJson(
                rowsArr = obj.optJSONArray("rows"),
                fallbackPlate = cleanPlate,
                sourcePortal = "Parivahan e-Challan"
            )
            val xhrArr = obj.optJSONArray("xhrPayloads")
            val xhrPayloads = buildList {
                if (xhrArr != null) {
                    for (i in 0 until xhrArr.length()) add(xhrArr.optString(i))
                }
            }
            val xhrInspection = EVehicleResponseParser.inspectChallanXhrPayloads(
                payloads = xhrPayloads,
                fallbackPlate = cleanPlate,
                sourcePortal = "Parivahan e-Challan"
            )
            val parsed = EVehicleResponseParser.mergeChallanLists(parsedTable, xhrInspection.challans)

            // Accurately interpret XHR/DOM results — NEVER silently swallow errors as empty ok=true!
            when {
                parsed.isNotEmpty() -> VehicleChallanFetchResult(
                    ok = true,
                    challans = parsed,
                    message = "Verified ${parsed.size} live RTO challan(s) on Parivahan e-Challan for ${cleanPlate.ifBlank { challanNumber }}."
                )
                !rawOk -> VehicleChallanFetchResult(
                    ok = false,
                    errorMessage = obj.optString("error").ifBlank { "Could not fetch challan details from Parivahan." },
                    needsFreshCaptcha = obj.optBoolean("needsFreshCaptcha", true),
                    requiresChassisOrEngine = obj.optBoolean("requiresChassis", false)
                )
                xhrInspection.invalidCaptcha -> VehicleChallanFetchResult(
                    ok = false,
                    errorMessage = xhrInspection.errorMessage ?: "Invalid CAPTCHA entered. A fresh CAPTCHA has been loaded.",
                    needsFreshCaptcha = true
                )
                xhrInspection.chassisRequired -> VehicleChallanFetchResult(
                    ok = false,
                    errorMessage = "Parivahan requested last 5 Chassis/Engine digits. Switch to 'Plate Only (No Chassis)' mode above to check without chassis digits, or enter last 5 digits.",
                    needsFreshCaptcha = true,
                    requiresChassisOrEngine = true
                )
                xhrInspection.otpRequired -> VehicleChallanFetchResult(
                    ok = false,
                    errorMessage = "Parivahan e-Challan requires Mobile OTP for this vehicle. Switch to 'Plate Only (No Chassis)' mode for instant lookup without OTP, or tap 'Open Official Portal'.",
                    needsFreshCaptcha = false
                )
                xhrInspection.errorMessage != null -> VehicleChallanFetchResult(
                    ok = false,
                    errorMessage = xhrInspection.errorMessage,
                    needsFreshCaptcha = true
                )
                obj.optBoolean("confirmedNoRecord", false) || obj.optBoolean("notFound", false) || xhrInspection.confirmedNoRecord -> VehicleChallanFetchResult(
                    ok = true,
                    challans = emptyList(),
                    message = "Verified: 0 pending challans found on official Parivahan e-Challan for ${cleanPlate.ifBlank { challanNumber }}."
                )
                else -> {
                    val banner = obj.optString("bannerErr").trim()
                    val bodyClass = EVehicleResponseParser.classifyPortalMessage(banner.ifBlank { obj.optString("bodyText") })
                    when (bodyClass.kind) {
                        PortalAlertKind.NOT_FOUND -> VehicleChallanFetchResult(
                            ok = true,
                            challans = emptyList(),
                            message = "Verified: 0 pending challans found on official Parivahan e-Challan for ${cleanPlate.ifBlank { challanNumber }}."
                        )
                        PortalAlertKind.INVALID_CAPTCHA, PortalAlertKind.CHASSIS_REQUIRED, PortalAlertKind.OTP_REQUIRED, PortalAlertKind.GENERIC_ERROR -> VehicleChallanFetchResult(
                            ok = false,
                            errorMessage = bodyClass.friendlyMessage,
                            needsFreshCaptcha = bodyClass.needsFreshCaptcha,
                            requiresChassisOrEngine = bodyClass.kind == PortalAlertKind.CHASSIS_REQUIRED
                        )
                        else -> VehicleChallanFetchResult(
                            ok = false,
                            errorMessage = "Parivahan did not return a clear challan response (portal may require OTP or Chassis digits). Switch to 'Plate Only (No Chassis)' above or tap 'Open Official Portal'.",
                            needsFreshCaptcha = true
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "submitEChallanSession failed", e)
            VehicleChallanFetchResult(
                ok = false,
                errorMessage = "e-Challan submission failed: ${e.message ?: "Network error"}",
                needsFreshCaptcha = true
            )
        }
    }

    // =========================================================================
    // 2. PARIVAHAN VAHAN RC STATUS (public parivahan.gov.in/rcdlstatus/?pur_cd=102 + fallback)
    // =========================================================================

    suspend fun prepareVahanRcSession(forceReload: Boolean = true): VehicleCaptchaSessionResult = bridgeMutex.withLock {
        val urls = portalUrlsFor(NativeVehicleServiceTab.VAHAN_RC)
        var lastError: String? = null
        var lastNote: String? = null

        for ((idx, url) in urls.withIndex()) {
            try {
                loadUrlLocked(
                    service = NativeVehicleServiceTab.VAHAN_RC,
                    targetUrl = url,
                    forceReload = forceReload || idx > 0
                )
                val js = """
                    (function() {
                        var reqId = %REQ_ID%;
                        $sharedDomHelperJs
                        var attempts = 0;
                        function poll() {
                            attempts++;
                            var urlNow = (window.location.href || '').toLowerCase();
                            var bodyTxt = (document.body ? (document.body.innerText || '') : '').toLowerCase();
                            var hasRegInput = !!__evFindVisible([
                                'input[id*="regn" i]', 'input[name*="regn" i]', 'input[id*="rcno" i]',
                                'input[placeholder*="vehicle" i]', 'input[placeholder*="registration" i]'
                            ]);
                            var isLoginGate = (urlNow.indexOf('citizenlogin') !== -1 || (bodyTxt.indexOf('enter mobile') !== -1 && bodyTxt.indexOf('otp') !== -1)) && !hasRegInput;
                            var cap = __evFindCaptchaEl();
                            if (isLoginGate) {
                                EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                    ok: false,
                                    loginGate: true,
                                    portalNote: 'MoRTH Vahan Citizen Search currently requires citizen mobile login on Parivahan servers.',
                                    error: 'Vahan RC portal gated behind citizen mobile OTP login.'
                                }));
                                return;
                            }
                            if (cap && (cap.tagName === 'CANVAS' || (cap.complete && cap.naturalWidth > 15))) {
                                var shot = __evCaptureCaptchaNonDestructive(cap);
                                EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                    ok: true,
                                    captchaDataUrl: shot.dataUrl,
                                    captchaRect: shot.rect,
                                    error: ''
                                }));
                                return;
                            }
                            if (attempts < 20) {
                                setTimeout(poll, 250);
                            } else {
                                EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                    ok: false,
                                    portalNote: 'Parivahan Vahan server is currently slow.',
                                    error: 'Vahan RC CAPTCHA did not appear in time.'
                                }));
                            }
                        }
                        setTimeout(poll, 350);
                    })();
                """.trimIndent()
                val obj = evalBridgeJsLocked(js)
                val bmp = if (obj.optBoolean("ok", false)) resolveCaptchaBitmap(obj) else null
                if (bmp != null) {
                    return VehicleCaptchaSessionResult(
                        ok = true,
                        captchaBitmap = bmp
                    )
                }
                lastError = obj.optString("error").takeIf { it.isNotBlank() } ?: lastError
                lastNote = obj.optString("portalNote").takeIf { it.isNotBlank() } ?: lastNote
            } catch (e: Exception) {
                Log.w(EVEHICLE_BRIDGE_TAG, "prepareVahanRcSession attempt $idx failed", e)
                lastError = "Parivahan Vahan connection failed: ${e.message ?: "Network error"}"
            }
        }

        return VehicleCaptchaSessionResult(
            ok = false,
            portalNote = lastNote ?: "MoRTH Vahan Citizen Search is busy or gated right now. Your instant RTO decode, My Garage RC Vault, Live e-Challan, and Live PUCC remain available!",
            errorMessage = lastError ?: "Vahan RC CAPTCHA could not be loaded right now. Tap Refresh to retry."
        )
    }

    suspend fun submitVahanRcSession(
        registrationNumber: String,
        captchaText: String
    ): VehicleRcFetchResult = bridgeMutex.withLock {
        return try {
            if (loadedService != NativeVehicleServiceTab.VAHAN_RC) {
                return VehicleRcFetchResult(
                    ok = false,
                    errorMessage = "Session expired. Refreshing Vahan CAPTCHA…",
                    needsFreshCaptcha = true
                )
            }
            val cleanPlate = normalizeIndianPlate(registrationNumber)
            val prefix = if (cleanPlate.length > 4) cleanPlate.dropLast(4) else cleanPlate
            val last4 = if (cleanPlate.length > 4) cleanPlate.takeLast(4) else ""

            val safePlate = JSONObject.quote(cleanPlate)
            val safePrefix = JSONObject.quote(prefix)
            val safeLast4 = JSONObject.quote(last4)
            val safeCaptcha = JSONObject.quote(captchaText.trim())

            val fillAndClickJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    __evClearInterceptedPayloads();
                    var plate = $safePlate;
                    var prefix = $safePrefix;
                    var last4 = $safeLast4;
                    var capVal = $safeCaptcha;

                    var r1 = __evFindVisible(['input[id*="regn_no1" i]', 'input[name*="regn_no1" i]', 'input[id*="tf_reg_no1" i]']);
                    var r2 = __evFindVisible(['input[id*="regn_no2" i]', 'input[name*="regn_no2" i]', 'input[id*="tf_reg_no2" i]']);
                    var visibleInputs = __evFindVisibleInputs();
                    if (r1 && r2) {
                        __evSetInputValue(r1, prefix);
                        __evSetInputValue(r2, last4);
                    } else {
                        var single = __evFindVisible(['input[id*="regn" i]', 'input[name*="regn" i]', 'input[id*="rcno" i]', 'input[placeholder*="vehicle" i]', 'input[placeholder*="registration" i]']) || visibleInputs[0];
                        __evSetInputValue(single, plate);
                    }
                    var capIn = __evFindVisible([
                        'input[id*="captcha" i]', 'input[name*="captcha" i]',
                        'input[id*="txt_ALPHA_NUMERIC" i]', 'input[id*="vahancaptcha" i]',
                        'input[placeholder*="verification" i]', 'input[placeholder*="captcha" i]'
                    ]);
                    if (!capIn && visibleInputs.length > 0) {
                        capIn = visibleInputs[visibleInputs.length - 1];
                    }
                    __evSetInputValue(capIn, capVal);

                    var btn = __evFindVisible(['button[id*="vahan" i]', 'button[id*="search" i]', 'button[type="submit"]', 'input[type="submit"]']);
                    if (!btn) {
                        var btns = document.querySelectorAll('button, input[type="button"], a.btn');
                        for (var i = 0; i < btns.length; i++) {
                            if (!__evIsVisible(btns[i])) continue;
                            var t = (btns[i].textContent || btns[i].value || '').toLowerCase();
                            if (t.indexOf('search') !== -1 || t.indexOf('vahan') !== -1 || t.indexOf('check status') !== -1 || t.indexOf('submit') !== -1) {
                                btn = btns[i];
                                break;
                            }
                        }
                    }
                    if (!btn) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            ok: false, error: 'Could not locate Vahan Search button.', needsFreshCaptcha: true
                        }));
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, submitted: true }));
                    setTimeout(function() { btn.click(); }, 40);
                })();
            """.trimIndent()

            val extractJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    var bannerErr = __evCollectErrorBannerText();
                    var text = (document.body ? (document.body.innerText || '') : '').replace(/\s+/g, ' ');
                    var lower = (bannerErr + ' ' + text).toLowerCase();

                    if (
                        (lower.indexOf('verification code') !== -1 && (lower.indexOf('mismatch') !== -1 || lower.indexOf('invalid') !== -1 || lower.indexOf('not match') !== -1)) ||
                        lower.indexOf('invalid captcha') !== -1 || lower.indexOf('wrong captcha') !== -1 || lower.indexOf('captcha mismatch') !== -1
                    ) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false, error: 'Invalid CAPTCHA entered. Please enter the refreshed CAPTCHA.', needsFreshCaptcha: true
                        }));
                        return;
                    }
                    if (lower.indexOf('not found') !== -1 || lower.indexOf('no record') !== -1 || lower.indexOf('does not exist') !== -1) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false, error: 'Vehicle registration number not found on Vahan portal.', needsFreshCaptcha: false
                        }));
                        return;
                    }
                    var kv = __evExtractKeyValues();
                    var keys = Object.keys(kv);
                    var kvBlob = keys.join(' ').toLowerCase();
                    if (keys.length >= 2 && (kvBlob.indexOf('owner') !== -1 || kvBlob.indexOf('maker') !== -1 || kvBlob.indexOf('fuel') !== -1 || kvBlob.indexOf('fitness') !== -1 || kvBlob.indexOf('registering') !== -1 || kvBlob.indexOf('class') !== -1)) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ status: 'READY', ok: true, fields: kv }));
                        return;
                    }
                    if (bannerErr && bannerErr.length >= 6) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false, error: bannerErr, needsFreshCaptcha: true
                        }));
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ status: 'PENDING' }));
                })();
            """.trimIndent()

            val obj = submitAndPollLocked(
                fillAndClickJs = fillAndClickJs,
                extractJs = extractJs,
                timeoutErrorMessage = "Vahan RC details did not load in time. Please refresh CAPTCHA and retry."
            )
            if (!obj.optBoolean("ok", false)) {
                return VehicleRcFetchResult(
                    ok = false,
                    errorMessage = obj.optString("error", "Could not fetch Vahan RC details."),
                    needsFreshCaptcha = obj.optBoolean("needsFreshCaptcha", true)
                )
            }
            val rec = EVehicleResponseParser.parseVahanRcFields(obj.optJSONObject("fields"), cleanPlate)
            VehicleRcFetchResult(
                ok = true,
                record = rec,
                message = "Live Vahan RC details fetched for $cleanPlate."
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "submitVahanRcSession failed", e)
            VehicleRcFetchResult(
                ok = false,
                errorMessage = "Vahan RC lookup failed: ${e.message ?: "Network error"}",
                needsFreshCaptcha = true
            )
        }
    }

    // =========================================================================
    // 3. PARIVAHAN PUCC CERTIFICATE (puc.parivahan.gov.in)
    // =========================================================================

    suspend fun preparePuccSession(forceReload: Boolean = true): VehicleCaptchaSessionResult = bridgeMutex.withLock {
        return try {
            loadPageLocked(NativeVehicleServiceTab.PUCC, forceReload = forceReload)
            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    var attempts = 0;
                    function poll() {
                        attempts++;
                        var cap = __evFindCaptchaEl();
                        if (cap && (cap.tagName === 'CANVAS' || (cap.complete && cap.naturalWidth > 15))) {
                            var shot = __evCaptureCaptchaNonDestructive(cap);
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: true,
                                captchaDataUrl: shot.dataUrl,
                                captchaRect: shot.rect,
                                requiresChassis: true,
                                error: ''
                            }));
                            return;
                        }
                        if (attempts < 24) {
                            setTimeout(poll, 250);
                        } else {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false,
                                requiresChassis: true,
                                error: 'Parivahan PUCC CAPTCHA did not load. Tap Refresh to retry.'
                            }));
                        }
                    }
                    setTimeout(poll, 350);
                })();
            """.trimIndent()
            val obj = evalBridgeJsLocked(js)
            val bmp = if (obj.optBoolean("ok", false)) resolveCaptchaBitmap(obj) else null
            VehicleCaptchaSessionResult(
                ok = bmp != null,
                captchaBitmap = bmp,
                requiresChassisOrEngine = true,
                errorMessage = obj.optString("error").takeIf { it.isNotBlank() }
                    ?: if (bmp == null) "Could not capture PUCC CAPTCHA image. Tap Refresh to retry." else null
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "preparePuccSession failed", e)
            VehicleCaptchaSessionResult(
                ok = false,
                requiresChassisOrEngine = true,
                errorMessage = "Parivahan PUCC connection failed: ${e.message ?: "Network error"}"
            )
        }
    }

    suspend fun submitPuccSession(
        registrationNumber: String,
        last5Chassis: String,
        captchaText: String
    ): VehiclePuccFetchResult = bridgeMutex.withLock {
        return try {
            if (loadedService != NativeVehicleServiceTab.PUCC) {
                return VehiclePuccFetchResult(
                    ok = false,
                    errorMessage = "PUCC session expired. Refreshing CAPTCHA…",
                    needsFreshCaptcha = true
                )
            }
            val cleanPlate = normalizeIndianPlate(registrationNumber)
            val safePlate = JSONObject.quote(cleanPlate)
            val safeLast5 = JSONObject.quote(last5Chassis.trim().uppercase())
            val safeCaptcha = JSONObject.quote(captchaText.trim())

            val fillAndClickJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    __evClearInterceptedPayloads();
                    var plate = $safePlate;
                    var last5 = $safeLast5;
                    var capVal = $safeCaptcha;

                    var inputs = __evFindVisibleInputs();
                    var regIn = __evFindVisible(['input[id*="reg" i]', 'input[name*="reg" i]', 'input[placeholder*="reg" i]']) || inputs[0];
                    var chIn = __evFindVisible(['input[id*="chasi" i]', 'input[id*="chassis" i]', 'input[name*="chasi" i]', 'input[placeholder*="chassis" i]'])
                        || inputs.filter(function(el) { return el !== regIn; })[0];
                    var capIn = __evFindVisible(['input[id*="cap" i]', 'input[name*="cap" i]', 'input[id*="txt_ALPHA_NUMERIC" i]', 'input[placeholder*="captcha" i]', 'input[placeholder*="code" i]']);
                    if (!capIn || capIn === regIn || capIn === chIn) {
                        var remPuc = inputs.filter(function(el) { return el !== regIn && el !== chIn; });
                        capIn = remPuc[remPuc.length - 1] || null;
                    }

                    __evSetInputValue(regIn, plate);
                    __evSetInputValue(chIn, last5);
                    __evSetInputValue(capIn, capVal);

                    var btn = __evFindVisible(['button[id*="puc" i]', 'button[type="submit"]', 'input[type="submit"]']);
                    if (!btn) {
                        var btns = document.querySelectorAll('button, input[type="button"], a.btn');
                        for (var i = 0; i < btns.length; i++) {
                            if (!__evIsVisible(btns[i])) continue;
                            var t = (btns[i].textContent || btns[i].value || '').toLowerCase();
                            if (t.indexOf('puc') !== -1 || t.indexOf('detail') !== -1 || t.indexOf('submit') !== -1) {
                                btn = btns[i];
                                break;
                            }
                        }
                    }
                    if (!btn) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            ok: false, error: 'Could not find PUC Details submit button.', needsFreshCaptcha: true
                        }));
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, submitted: true }));
                    setTimeout(function() { btn.click(); }, 40);
                })();
            """.trimIndent()

            val extractJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    var bannerErr = __evCollectErrorBannerText();
                    var text = (document.body ? (document.body.innerText || '') : '').replace(/\s+/g, ' ');
                    var lower = (bannerErr + ' ' + text).toLowerCase();

                    if (
                        lower.indexOf('invalid captcha') !== -1 ||
                        lower.indexOf('wrong captcha') !== -1 ||
                        lower.indexOf('captcha does not match') !== -1 ||
                        lower.indexOf('captcha mismatch') !== -1 ||
                        (lower.indexOf('verification code') !== -1 && lower.indexOf('match') !== -1)
                    ) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false, error: 'Invalid CAPTCHA entered. Please enter the refreshed CAPTCHA.', needsFreshCaptcha: true
                        }));
                        return;
                    }
                    if (lower.indexOf('no record') !== -1 || lower.indexOf('not found') !== -1 || lower.indexOf('invalid chassis') !== -1 || lower.indexOf('no puc') !== -1) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false, error: 'No PUCC certificate matched that Registration No. & Last 5 Chassis digits.', needsFreshCaptcha: true
                        }));
                        return;
                    }
                    var kv = __evExtractKeyValues();
                    var kvKeys = Object.keys(kv);
                    var kvBlob = kvKeys.join(' ').toLowerCase();
                    if (kvKeys.length >= 2 && (kvBlob.indexOf('valid') !== -1 || kvBlob.indexOf('certificate') !== -1 || kvBlob.indexOf('emission') !== -1 || kvBlob.indexOf('puc') !== -1 || kvBlob.indexOf('test') !== -1)) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ status: 'READY', ok: true, fields: kv }));
                        return;
                    }
                    if (bannerErr && bannerErr.length >= 6) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false, error: bannerErr, needsFreshCaptcha: true
                        }));
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ status: 'PENDING' }));
                })();
            """.trimIndent()

            val obj = submitAndPollLocked(
                fillAndClickJs = fillAndClickJs,
                extractJs = extractJs,
                timeoutErrorMessage = "PUCC portal timed out waiting for certificate details. Verify last 5 Chassis digits and CAPTCHA."
            )
            if (!obj.optBoolean("ok", false)) {
                return VehiclePuccFetchResult(
                    ok = false,
                    errorMessage = obj.optString("error", "Could not fetch PUCC certificate."),
                    needsFreshCaptcha = obj.optBoolean("needsFreshCaptcha", true)
                )
            }
            val rec = EVehicleResponseParser.parsePuccFields(obj.optJSONObject("fields"), cleanPlate)
            VehiclePuccFetchResult(
                ok = true,
                record = rec,
                message = "Live PUCC certificate fetched for $cleanPlate."
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "submitPuccSession failed", e)
            VehiclePuccFetchResult(
                ok = false,
                errorMessage = "PUCC lookup failed: ${e.message ?: "Network error"}",
                needsFreshCaptcha = true
            )
        }
    }

    // =========================================================================
    // 4. eCOURTS VIRTUAL TRAFFIC COURT (vcourts.gov.in/virtualcourt/)
    // =========================================================================

    private var lastVirtualCourtDepartment: String = ""

    suspend fun prepareVirtualCourtSession(
        stateName: String = "Haryana",
        departmentHint: String = "",
        forceReload: Boolean = true
    ): VehicleCaptchaSessionResult = bridgeMutex.withLock {
        return try {
            loadPageLocked(NativeVehicleServiceTab.VIRTUAL_COURT, forceReload = forceReload)
            val cleanState = stateName.trim().ifBlank { "Haryana" }
            val stateTermsJson = JSONArray(EVehicleResponseParser.virtualCourtStateSearchTerms(cleanState)).toString()
            val safeState = JSONObject.quote(cleanState)
            val safeDeptHint = JSONObject.quote(departmentHint.trim())

            // PHASE 1: Inspect landing page dropdown (supports both native <select> and Select2 hidden <select>)
            // and trigger ONLY the department form's actual Proceed Now button (never a navbar link!).
            val beforeProceedFinishCount = pageFinishCounter.get()
            val navCheckJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    __evClearInterceptedPayloads();
                    var stateTerms = $stateTermsJson;
                    var deptHint = ($safeDeptHint || '').toLowerCase();

                    function matchesState(txt) {
                        var low = (txt || '').toLowerCase();
                        for (var t = 0; t < stateTerms.length; t++) {
                            if (low.indexOf(stateTerms[t]) !== -1) return true;
                        }
                        return false;
                    }

                    // Find the Virtual Court state/department <select> even if hidden by Select2 / Bootstrap-select
                    var deptSel = __evFindVisible(['select#fstate_code', 'select[name*="state" i]', 'select[id*="state" i]']);
                    if (!deptSel || !deptSel.options || deptSel.options.length <= 2) {
                        deptSel = document.querySelector('select#fstate_code, select[name*="fstate" i], select[name*="state_code" i], select[id*="state_code" i], select[name*="state" i]');
                    }
                    if (!deptSel || !deptSel.options || deptSel.options.length <= 2) {
                        var allSels = document.querySelectorAll('select');
                        for (var s = 0; s < allSels.length; s++) {
                            if (allSels[s].options && allSels[s].options.length >= 5) {
                                var blob = '';
                                for (var o = 0; o < Math.min(allSels[s].options.length, 25); o++) {
                                    blob += ' ' + (allSels[s].options[o].text || '').toLowerCase();
                                }
                                if (blob.indexOf('traffic') !== -1 || blob.indexOf('haryana') !== -1 || blob.indexOf('delhi') !== -1 || blob.indexOf('maharashtra') !== -1) {
                                    deptSel = allSels[s];
                                    break;
                                }
                            }
                        }
                    }

                    var stateDepts = [];
                    var chosenLabel = '';
                    var hasDropdown = !!(deptSel && deptSel.options && deptSel.options.length > 2);
                    if (hasDropdown) {
                        var matchedIdx = -1;
                        for (var a = 0; a < deptSel.options.length; a++) {
                            var optTxt = (deptSel.options[a].text || '').trim();
                            if (a > 0 && matchesState(optTxt)) {
                                stateDepts.push(optTxt);
                            }
                        }
                        // Priority 1: Exact user-selected department hint
                        if (deptHint) {
                            for (var h = 1; h < deptSel.options.length; h++) {
                                if ((deptSel.options[h].text || '').trim().toLowerCase() === deptHint) {
                                    matchedIdx = h;
                                    break;
                                }
                            }
                        }
                        // Priority 2: Traffic Department for the vehicle's state
                        if (matchedIdx === -1) {
                            for (var i = 1; i < deptSel.options.length; i++) {
                                var txt = (deptSel.options[i].text || '').toLowerCase();
                                if (matchesState(txt) && txt.indexOf('traffic') !== -1) {
                                    matchedIdx = i;
                                    break;
                                }
                            }
                        }
                        // Priority 3: Transport / Notice / Police Department for the vehicle's state
                        if (matchedIdx === -1) {
                            for (var k = 1; k < deptSel.options.length; k++) {
                                var txt2 = (deptSel.options[k].text || '').toLowerCase();
                                if (matchesState(txt2) && (txt2.indexOf('transport') !== -1 || txt2.indexOf('notice') !== -1 || txt2.indexOf('police') !== -1)) {
                                    matchedIdx = k;
                                    break;
                                }
                            }
                        }
                        // Priority 4: Any department matching state
                        if (matchedIdx === -1) {
                            for (var j = 1; j < deptSel.options.length; j++) {
                                if (matchesState(deptSel.options[j].text || '')) {
                                    matchedIdx = j;
                                    break;
                                }
                            }
                        }
                        if (matchedIdx > 0) {
                            chosenLabel = (deptSel.options[matchedIdx].text || '').trim();
                            var chosenVal = deptSel.options[matchedIdx].value;
                            deptSel.selectedIndex = matchedIdx;
                            deptSel.value = chosenVal;
                            deptSel.dispatchEvent(new Event('change', { bubbles: true }));
                            if (window.jQuery) {
                                try { window.jQuery(deptSel).val(chosenVal).trigger('change'); } catch (_jq) {}
                            }

                            // Locate the exact "Proceed Now" / submit control tied to deptSel's form/container
                            var formScope = deptSel.form || deptSel.closest('form') || deptSel.closest('.card, .box, .panel, .container, section') || document;
                            function findProceedIn(scope) {
                                if (!scope) return null;
                                var cands = scope.querySelectorAll('button, input[type="submit"], input[type="button"], a');
                                for (var b = 0; b < cands.length; b++) {
                                    if (!__evIsVisible(cands[b])) continue;
                                    var lbl = (cands[b].textContent || cands[b].value || '').replace(/\s+/g, ' ').trim().toLowerCase();
                                    if (lbl.indexOf('proceed') !== -1) return cands[b];
                                }
                                return __evFindVisible(['button[type="submit"]', 'input[type="submit"]', '#btn_proceed', '#proceed'], scope);
                            }
                            var proc = findProceedIn(formScope) || findProceedIn(document);
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: true,
                                hasDropdown: true,
                                stateFound: true,
                                navigated: true,
                                departments: stateDepts,
                                selectedDepartment: chosenLabel
                            }));
                            setTimeout(function() {
                                try {
                                    if (proc) {
                                        proc.click();
                                    } else if (deptSel.form) {
                                        deptSel.form.submit();
                                    }
                                } catch (_clkErr) {
                                    try { if (deptSel.form) deptSel.form.submit(); } catch (_f2) {}
                                }
                            }, 60);
                            return;
                        }
                        // Dropdown loaded cleanly, but this State/UT has no Virtual Court department
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            ok: true,
                            hasDropdown: true,
                            stateFound: false,
                            navigated: false,
                            departments: [],
                            selectedDepartment: ''
                        }));
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                        ok: true,
                        hasDropdown: false,
                        stateFound: true,
                        navigated: false,
                        departments: stateDepts,
                        selectedDepartment: chosenLabel
                    }));
                })();
            """.trimIndent()
            val phase1 = evalBridgeJsLocked(navCheckJs, timeoutMs = 15_000L)
            val availableDepartments = buildList {
                val arr = phase1.optJSONArray("departments")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i).trim()
                        if (s.isNotBlank()) add(s)
                    }
                }
            }
            val selectedDept = phase1.optString("selectedDepartment").trim()
            if (selectedDept.isNotBlank()) {
                lastVirtualCourtDepartment = selectedDept
            }
            if (phase1.optBoolean("hasDropdown", false) && !phase1.optBoolean("stateFound", true)) {
                return VehicleCaptchaSessionResult(
                    ok = false,
                    requiresChassisOrEngine = false,
                    errorMessage = "$cleanState does not have an active eCourts Virtual Traffic Court department yet. Switch to 'Parivahan' tab above or pick another State."
                )
            }

            // Race-free wait after clicking "Proceed Now": resolves immediately on EITHER full-page
            // navigation (pageFinishCounter increment) OR AJAX/DOM transition past #fstate_code!
            if (phase1.optBoolean("navigated", false)) {
                val waitStart = System.currentTimeMillis()
                delay(350)
                while (System.currentTimeMillis() - waitStart < 12_000L) {
                    if (pageFinishCounter.get() > beforeProceedFinishCount && !isPageNavigating) {
                        break
                    }
                    if (!isPageNavigating) {
                        val transitioned = runCatching {
                            evalBridgeJsLocked(
                                """
                                (function() {
                                    var reqId = %REQ_ID%;
                                    $sharedDomHelperJs
                                    var stillOnHome = !!__evFindVisible(['select#fstate_code']);
                                    var hasSearchUi = !!(__evFindCaptchaEl(document) || __evFindVisible([
                                        'input[id*="vehicle" i]', 'input[name*="vehicle" i]', 'input[id*="challan" i]',
                                        'a[href*="challan" i]', 'a[onclick*="challan" i]', 'a[onclick*="vehicle" i]', '#menu2'
                                    ]));
                                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ready: (!stillOnHome || hasSearchUi) }));
                                })();
                                """.trimIndent(),
                                timeoutMs = 3_000L
                            ).optBoolean("ready", false)
                        }.getOrDefault(false)
                        if (transitioned) break
                    }
                    delay(300)
                }
                delay(450)
            }

            // PHASE 2: Select the "Challan / Vehicle No." search mode in a dedicated step that
            // survives BOTH full-page <a href> navigation AND in-place AJAX/Bootstrap tab switch!
            val beforeTabFinishCount = pageFinishCounter.get()
            val openTabJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    // If Vehicle / Challan input + CAPTCHA are ALREADY visible, no tab click needed
                    var existingVehIn = __evFindVisible([
                        'input[id*="vehicle" i]', 'input[name*="vehicle" i]',
                        'input[id*="veh_no" i]', 'input[name*="veh_no" i]',
                        'input[id*="challan" i]', 'input[name*="challan" i]',
                        'input[placeholder*="vehicle" i]', 'input[placeholder*="challan" i]'
                    ]);
                    if (existingVehIn && __evFindCaptchaEl(existingVehIn.closest('form') || document)) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, clicked: false, alreadyReady: true }));
                        return;
                    }

                    // Expand any collapsed mobile Bootstrap navbar or dropdown first so nav items become accessible
                    try {
                        var togglers = document.querySelectorAll('.navbar-toggler, button[data-toggle="collapse"], button[data-bs-toggle="collapse"], .dropdown-toggle');
                        for (var tg = 0; tg < togglers.length; tg++) {
                            var tBtn = togglers[tg];
                            if (tBtn.getAttribute('aria-expanded') === 'false' || tBtn.classList.contains('collapsed')) {
                                try { tBtn.click(); } catch (_tce) {}
                            }
                        }
                        var collapsedMenus = document.querySelectorAll('.navbar-collapse.collapse, .collapse:not(.show)');
                        for (var cm = 0; cm < collapsedMenus.length; cm++) {
                            try { collapsedMenus[cm].classList.add('show'); } catch (_cme) {}
                        }
                    } catch (_expErr) {}

                    // Priority 1: Tab/nav/menu/dropdown item whose text explicitly says Challan / Vehicle No.
                    // NOTE: Allow elements inside collapsed Bootstrap navbars (do NOT reject merely because
                    // the mobile drawer was collapsed), only skip footer & explicit display:none modals.
                    var tabEl = null;
                    var fallbackTabEl = null;
                    var candidates = document.querySelectorAll('a, button, li, .nav-link, .dropdown-item, .tab, [role="tab"]');
                    for (var l = 0; l < candidates.length; l++) {
                        var el = candidates[l];
                        if (el.closest('footer')) continue;
                        var lt = (el.textContent || '').replace(/\s+/g, ' ').trim().toLowerCase();
                        if (!lt || lt.length > 65) continue;
                        var isChallanVehicle = (
                            lt.indexOf('challan / vehicle') !== -1 || lt.indexOf('challan/vehicle') !== -1 ||
                            lt.indexOf('vehicle number') !== -1 || lt.indexOf('vehicle no') !== -1 ||
                            lt.indexOf('challan no') !== -1 ||
                            (lt.indexOf('challan') !== -1 && lt.indexOf('vehicle') !== -1)
                        );
                        if (isChallanVehicle) {
                            var target = (el.tagName === 'LI' && el.querySelector('a, button')) ? el.querySelector('a, button') : el;
                            if (__evIsVisible(el) || __evIsVisible(target)) {
                                tabEl = target;
                                break;
                            } else if (!fallbackTabEl) {
                                fallbackTabEl = target;
                            }
                        }
                    }
                    if (!tabEl) tabEl = fallbackTabEl;
                    // Priority 2: Explicit onclick/href/data-target selectors for Challan / Vehicle (visible or inside navbar)
                    if (!tabEl) {
                        var directSelectors = [
                            'a[onclick*="challan" i]', 'a[onclick*="vehicle" i]',
                            'button[onclick*="challan" i]', 'button[onclick*="vehicle" i]',
                            'a[data-target*="challan" i]', 'a[data-bs-target*="challan" i]',
                            'a[href*="challan" i]', 'a[href*="vehicle" i]',
                            '#menu3', '#menu2', 'a[href="#challan_no"]'
                        ];
                        tabEl = __evFindVisible(directSelectors);
                        if (!tabEl) {
                            for (var ds = 0; ds < directSelectors.length; ds++) {
                                var found = document.querySelector(directSelectors[ds]);
                                if (found && !found.closest('footer')) {
                                    tabEl = found;
                                    break;
                                }
                            }
                        }
                    }
                    if (tabEl) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            ok: true,
                            clicked: true,
                            tabText: (tabEl.textContent || '').replace(/\s+/g, ' ').trim().slice(0, 60)
                        }));
                        setTimeout(function() {
                            try {
                                tabEl.click();
                                var hrefAttr = (tabEl.getAttribute('href') || '').trim();
                                if (hrefAttr && hrefAttr.indexOf('javascript:') === 0) {
                                    // already triggered via click, fallback no-op
                                } else if (hrefAttr && hrefAttr.length > 2 && hrefAttr.charAt(0) !== '#') {
                                    setTimeout(function() {
                                        try {
                                            if (window.location.href.indexOf(hrefAttr) === -1) {
                                                window.location.href = hrefAttr;
                                            }
                                        } catch (_nh) {}
                                    }, 350);
                                }
                            } catch (_tc) {}
                        }, 40);
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, clicked: false, alreadyReady: false }));
                })();
            """.trimIndent()
            val phase2 = runCatching { evalBridgeJsLocked(openTabJs, timeoutMs = 8_000L) }.getOrNull()
            if (phase2?.optBoolean("clicked", false) == true) {
                val tabWaitStart = System.currentTimeMillis()
                delay(400)
                while (System.currentTimeMillis() - tabWaitStart < 6_000L) {
                    if (pageFinishCounter.get() > beforeTabFinishCount && !isPageNavigating) {
                        break
                    }
                    if (!isPageNavigating) {
                        val tabReady = runCatching {
                            evalBridgeJsLocked(
                                """
                                (function() {
                                    var reqId = %REQ_ID%;
                                    $sharedDomHelperJs
                                    var vIn = __evFindVisible([
                                        'input[id*="vehicle" i]', 'input[name*="vehicle" i]',
                                        'input[id*="veh_no" i]', 'input[id*="challan" i]',
                                        'input[placeholder*="vehicle" i]', 'input[placeholder*="challan" i]'
                                    ]);
                                    var cap = __evFindCaptchaEl(vIn && vIn.closest('form') ? vIn.closest('form') : document);
                                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ready: !!(vIn && cap) }));
                                })();
                                """.trimIndent(),
                                timeoutMs = 2_500L
                            ).optBoolean("ready", false)
                        }.getOrDefault(false)
                        if (tabReady) break
                    }
                    delay(300)
                }
                delay(350)
            }

            // PHASE 3: Ensure Vehicle Number radio (if any) is checked & capture active form CAPTCHA cleanly
            val captureJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    var attempts = 0;
                    var retriedBrokenImg = false;
                    function step() {
                        attempts++;
                        // If a Vehicle Number radio exists inside the active form, select it
                        var vRadios = document.querySelectorAll('input[type="radio"]');
                        for (var r = 0; r < vRadios.length; r++) {
                            var rad = vRadios[r];
                            if (!__evIsVisible(rad)) continue;
                            var lbl = rad.id ? document.querySelector('label[for="' + rad.id + '"]') : rad.closest('label');
                            var m = ((rad.id || '') + ' ' + (rad.value || '') + ' ' + (lbl ? (lbl.innerText || '') : '')).toLowerCase();
                            if (m.indexOf('vehicle') !== -1 && !rad.checked) {
                                rad.checked = true;
                                rad.click();
                                rad.dispatchEvent(new Event('change', { bubbles: true }));
                                break;
                            }
                        }

                        var vehIn = __evFindVisible([
                            'input[id*="vehicle" i]', 'input[name*="vehicle" i]',
                            'input[id*="veh_no" i]', 'input[id*="challan" i]',
                            'input[placeholder*="vehicle" i]', 'input[placeholder*="challan" i]'
                        ]);
                        var activePane = (vehIn && (vehIn.closest('form') || vehIn.closest('.tab-pane') || vehIn.closest('.card')))
                            || __evFindVisible(['.tab-pane.active', '.tab-pane.show'])
                            || document;

                        var cap = __evFindCaptchaEl(activePane) || __evFindCaptchaEl(document);
                        if (cap) {
                            var isReadyImg = (cap.tagName !== 'IMG') || (cap.complete && cap.naturalWidth > 15 && cap.naturalHeight > 10);
                            if (isReadyImg) {
                                var shot = __evCaptureCaptchaNonDestructive(cap);
                                EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                    ok: true,
                                    captchaDataUrl: shot.dataUrl,
                                    captchaRect: shot.rect,
                                    error: ''
                                }));
                                return;
                            }
                            // If the CAPTCHA <img> finished with naturalWidth === 0, click adjacent refresh once
                            if (cap.tagName === 'IMG' && cap.complete && cap.naturalWidth === 0 && !retriedBrokenImg) {
                                retriedBrokenImg = true;
                                var refBtn = __evFindVisible([
                                    'a[onclick*="captcha" i]', 'a[onclick*="refresh" i]',
                                    'button[onclick*="captcha" i]', 'img[src*="refresh" i]',
                                    'i.fa-refresh', 'i.fa-sync', '.captcha-refresh'
                                ], activePane);
                                if (refBtn) {
                                    try { refBtn.click(); } catch (_re) {}
                                }
                            }
                        }
                        if (attempts < 28) {
                            setTimeout(step, 350);
                        } else {
                            var title = (document.title || '').trim();
                            var bodySnippet = ((document.body && document.body.innerText) || '').replace(/\s+/g, ' ').trim();
                            var isMaintenance = /maintenance|temporarily unavailable|503|502|service unavailable|server busy/i.test(title + ' ' + bodySnippet);
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false,
                                error: isMaintenance
                                    ? 'eCourts Virtual Traffic Court (' + $safeState + ') is temporarily under maintenance. Try Parivahan tab or tap Refresh shortly.'
                                    : 'Virtual Traffic Court CAPTCHA did not load for ' + $safeState + '. Tap Refresh, switch State, or try Parivahan tab.'
                            }));
                        }
                    }
                    setTimeout(step, 250);
                })();
            """.trimIndent()
            val obj = evalBridgeJsLocked(captureJs, timeoutMs = 16_000L)
            val bmp = if (obj.optBoolean("ok", false)) resolveCaptchaBitmap(obj) else null
            val deptNote = selectedDept.ifBlank { "$cleanState Traffic Court" }
            VehicleCaptchaSessionResult(
                ok = bmp != null,
                captchaBitmap = bmp,
                requiresChassisOrEngine = false,
                portalNote = if (bmp != null) "Connected to eCourts Virtual Court ($deptNote) — Vehicle No. + CAPTCHA only, no chassis digits needed!" else null,
                errorMessage = obj.optString("error").takeIf { it.isNotBlank() }
                    ?: if (bmp == null) "Could not capture Virtual Traffic Court CAPTCHA for $cleanState. Tap Refresh or switch to Parivahan tab." else null,
                availableDepartments = availableDepartments,
                selectedDepartment = selectedDept
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "prepareVirtualCourtSession failed", e)
            VehicleCaptchaSessionResult(
                ok = false,
                errorMessage = "Virtual Court connection failed: ${e.message ?: "Network error"}"
            )
        }
    }

    suspend fun submitVirtualCourtSession(
        registrationNumber: String,
        challanNumber: String,
        captchaText: String
    ): VehicleChallanFetchResult = bridgeMutex.withLock {
        return try {
            if (loadedService != NativeVehicleServiceTab.VIRTUAL_COURT) {
                return VehicleChallanFetchResult(
                    ok = false,
                    errorMessage = "Virtual Court session expired. Loading a fresh CAPTCHA…",
                    needsFreshCaptcha = true
                )
            }
            val cleanPlate = normalizeIndianPlate(registrationNumber)
            val queryVal = cleanPlate.ifBlank { challanNumber.trim() }
            val safeQuery = JSONObject.quote(queryVal)
            val safeCaptcha = JSONObject.quote(captchaText.trim())
            val deptLabel = lastVirtualCourtDepartment.ifBlank { "Virtual Traffic Court" }

            val fillAndClickJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    // CRITICAL: clear stale page-load XHRs & alerts BEFORE submitting!
                    __evClearInterceptedPayloads();
                    var q = $safeQuery;
                    var capVal = $safeCaptcha;

                    var activePane = __evFindVisible(['.tab-pane.active', '.tab-pane.show']) || document;
                    var qIn = __evFindVisible([
                        'input[id*="vehicle" i]', 'input[name*="vehicle" i]',
                        'input[id*="veh_no" i]', 'input[name*="veh_no" i]',
                        'input[id*="challan" i]', 'input[name*="challan" i]',
                        'input[placeholder*="vehicle" i]', 'input[placeholder*="challan" i]'
                    ], activePane) || __evFindVisible([
                        'input[id*="vehicle" i]', 'input[name*="vehicle" i]',
                        'input[id*="challan" i]', 'input[placeholder*="vehicle" i]',
                        'input[placeholder*="challan" i]'
                    ]);
                    var scope = (qIn && (qIn.closest('form') || qIn.closest('.tab-pane'))) || activePane;
                    var inputs = __evFindVisibleInputs(scope);
                    if (!qIn && inputs.length > 0) qIn = inputs[0];

                    var capIn = __evFindVisible([
                        'input[id*="fcaptcha" i]', 'input[name*="fcaptcha" i]',
                        'input[id*="captcha" i]', 'input[name*="captcha" i]',
                        'input[placeholder*="captcha" i]', 'input[placeholder*="code" i]'
                    ], scope) || (inputs.length > 1 ? inputs[inputs.length - 1] : null);

                    if (!qIn || !capIn) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            ok: false, error: 'Virtual Court search inputs were not ready. Refreshing CAPTCHA…', needsFreshCaptcha: true
                        }));
                        return;
                    }

                    __evSetInputValue(qIn, q);
                    __evSetInputValue(capIn, capVal);

                    // Target ONLY the visible Submit/Search button inside the SAME form/tab!
                    var btn = __evFindVisible(['button[type="submit"]', 'input[type="submit"]', 'button[id*="submit" i]', 'input[id*="submit" i]'], scope);
                    if (!btn) {
                        var bs = scope.querySelectorAll('button, input[type="button"], a.btn');
                        for (var i = 0; i < bs.length; i++) {
                            if (!__evIsVisible(bs[i])) continue;
                            var t = (bs[i].textContent || bs[i].value || '').toLowerCase();
                            if (t.indexOf('submit') !== -1 || t.indexOf('search') !== -1 || t.indexOf('go') !== -1) {
                                btn = bs[i];
                                break;
                            }
                        }
                    }
                    if (!btn) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            ok: false, error: 'Could not find Virtual Court Submit button.', needsFreshCaptcha: true
                        }));
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, submitted: true }));
                    setTimeout(function() { btn.click(); }, 40);
                })();
            """.trimIndent()

            val extractJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    var rowsOut = __evExtractChallanRows();
                    var xhrOut = __evGetInterceptedPayloads();
                    var bannerErr = __evCollectErrorBannerText();
                    var resultBox = document.querySelector('#div_shown, #challan_list, #result, #table-data, .result-section');
                    var resultText = (resultBox ? (resultBox.innerText || '') : '').replace(/\s+/g, ' ').trim();
                    var bodyText = (document.body ? (document.body.innerText || '') : '').replace(/\s+/g, ' ').trim();
                    var lower = (bannerErr + ' ' + resultText + ' ' + bodyText).toLowerCase();

                    if (rowsOut.length > 0) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'READY', ok: true, rows: rowsOut, xhrPayloads: xhrOut,
                            bannerErr: bannerErr, bodyText: (resultText || bodyText).slice(0, 4000)
                        }));
                        return;
                    }
                    if (__evHasMeaningfulChallanXhr(xhrOut)) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'READY', ok: true, rows: [], xhrPayloads: xhrOut,
                            bannerErr: bannerErr, bodyText: (resultText || bodyText).slice(0, 4000)
                        }));
                        return;
                    }
                    if (lower.indexOf('invalid captcha') !== -1 || lower.indexOf('wrong captcha') !== -1 || lower.indexOf('captcha mismatch') !== -1 || lower.indexOf('enter valid captcha') !== -1 || lower.indexOf('incorrect captcha') !== -1) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false, error: 'Invalid CAPTCHA entered. A fresh CAPTCHA has been loaded — please re-enter it.', needsFreshCaptcha: true
                        }));
                        return;
                    }
                    if (lower.indexOf('record not found') !== -1 || lower.indexOf('no record found') !== -1 || lower.indexOf('no case found') !== -1 || lower.indexOf('no data found') !== -1 || lower.indexOf('no challan') !== -1 || lower.indexOf('challan not found') !== -1) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'READY', ok: true, rows: [], confirmedNoRecord: true,
                            message: 'Verified: 0 pending Virtual Traffic Court challans found for ' + $safeQuery + '!'
                        }));
                        return;
                    }
                    if (bannerErr && bannerErr.length >= 6) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false, error: bannerErr, needsFreshCaptcha: true
                        }));
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ status: 'PENDING' }));
                })();
            """.trimIndent()

            val obj = submitAndPollLocked(
                fillAndClickJs = fillAndClickJs,
                extractJs = extractJs,
                timeoutErrorMessage = "Virtual Traffic Court ($deptLabel) did not respond in time. Refresh CAPTCHA or try switching State/Department."
            )
            val rawOk = obj.optBoolean("ok", false)
            val sourceLabel = "Virtual Traffic Court ($deptLabel)"
            val parsedTable = EVehicleResponseParser.parseChallanRowsJson(
                rowsArr = obj.optJSONArray("rows"),
                fallbackPlate = cleanPlate,
                sourcePortal = sourceLabel
            )
            val xhrArr = obj.optJSONArray("xhrPayloads")
            val xhrPayloads = buildList {
                if (xhrArr != null) {
                    for (i in 0 until xhrArr.length()) add(xhrArr.optString(i))
                }
            }
            val xhrInspection = EVehicleResponseParser.inspectChallanXhrPayloads(
                payloads = xhrPayloads,
                fallbackPlate = cleanPlate,
                sourcePortal = sourceLabel
            )
            val parsed = EVehicleResponseParser.mergeChallanLists(parsedTable, xhrInspection.challans)

            when {
                parsed.isNotEmpty() -> VehicleChallanFetchResult(
                    ok = true,
                    challans = parsed,
                    message = "Verified ${parsed.size} live traffic challan(s) on eCourts $sourceLabel for $queryVal."
                )
                !rawOk -> VehicleChallanFetchResult(
                    ok = false,
                    errorMessage = obj.optString("error").ifBlank { "Virtual Traffic Court lookup failed." },
                    needsFreshCaptcha = obj.optBoolean("needsFreshCaptcha", true)
                )
                xhrInspection.invalidCaptcha -> VehicleChallanFetchResult(
                    ok = false,
                    errorMessage = xhrInspection.errorMessage ?: "Invalid CAPTCHA entered. A fresh CAPTCHA has been loaded.",
                    needsFreshCaptcha = true
                )
                xhrInspection.errorMessage != null -> VehicleChallanFetchResult(
                    ok = false,
                    errorMessage = xhrInspection.errorMessage,
                    needsFreshCaptcha = true
                )
                obj.optBoolean("confirmedNoRecord", false) || obj.optBoolean("notFound", false) || xhrInspection.confirmedNoRecord -> VehicleChallanFetchResult(
                    ok = true,
                    challans = emptyList(),
                    message = "Verified: 0 pending challans found on eCourts $sourceLabel for $queryVal."
                )
                else -> {
                    val banner = obj.optString("bannerErr").trim()
                    val classified = EVehicleResponseParser.classifyPortalMessage(banner.ifBlank { obj.optString("bodyText") })
                    when (classified.kind) {
                        PortalAlertKind.NOT_FOUND -> VehicleChallanFetchResult(
                            ok = true,
                            challans = emptyList(),
                            message = "Verified: 0 pending challans found on eCourts $sourceLabel for $queryVal."
                        )
                        PortalAlertKind.INVALID_CAPTCHA, PortalAlertKind.GENERIC_ERROR -> VehicleChallanFetchResult(
                            ok = false,
                            errorMessage = classified.friendlyMessage,
                            needsFreshCaptcha = true
                        )
                        else -> VehicleChallanFetchResult(
                            ok = false,
                            errorMessage = "No result table was returned by eCourts $sourceLabel. Try switching Department/State or tapping 'Parivahan e-Challan' / 'Open Official Portal'.",
                            needsFreshCaptcha = true
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "submitVirtualCourtSession failed", e)
            VehicleChallanFetchResult(
                ok = false,
                errorMessage = "Virtual Court lookup failed: ${e.message ?: "Network error"}",
                needsFreshCaptcha = true
            )
        }
    }

    // =========================================================================
    // 5. SARATHI DRIVING LICENCE STATUS (sarathi.parivahan.gov.in)
    // =========================================================================

    suspend fun prepareSarathiDlSession(
        forceReload: Boolean = true,
        stateCodeHint: String = "HR"
    ): VehicleCaptchaSessionResult = bridgeMutex.withLock {
        return try {
            val cleanState = stateCodeHint.trim().uppercase().take(2).ifBlank { "HR" }
            val safeState = JSONObject.quote(cleanState)
            loadPageLocked(NativeVehicleServiceTab.DRIVING_LICENCE, forceReload = forceReload)

            // Phase 1: If landed on Sarathi stateSelection.do, select the state to open Sarathi state home
            val beforeNavCount = pageFinishCounter.get()
            val selectStateJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    var stCode = $safeState;
                    var sel = document.querySelector('select[name*="stName" i], select[id*="stfName" i], select[name*="state" i], select');
                    if (sel && sel.options && sel.options.length > 5 && window.location.href.toLowerCase().indexOf('dlsearch') === -1) {
                        var matched = false;
                        for (var i = 0; i < sel.options.length; i++) {
                            var optVal = (sel.options[i].value || '').trim().toUpperCase();
                            if (optVal === stCode) {
                                sel.selectedIndex = i;
                                sel.value = sel.options[i].value;
                                sel.dispatchEvent(new Event('change', { bubbles: true }));
                                matched = true;
                                break;
                            }
                        }
                        if (!matched) {
                            window.location.href = 'https://sarathi.parivahan.gov.in/sarathiservice/sarathiHomePublic.do?stCode=' + encodeURIComponent(stCode);
                        }
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ navigated: true }));
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ navigated: false }));
                })();
            """.trimIndent()
            val phase1 = runCatching { evalBridgeJsLocked(selectStateJs, timeoutMs = 6_000L) }.getOrNull()
            if (phase1?.optBoolean("navigated", false) == true) {
                val waitStart = System.currentTimeMillis()
                while (System.currentTimeMillis() - waitStart < 7_000L) {
                    if (pageFinishCounter.get() > beforeNavCount && !isPageNavigating) break
                    delay(250)
                }
                delay(400)
            }

            // Phase 2: Navigate to dlSearch.do if not already on a DL search form
            val beforeDlCount = pageFinishCounter.get()
            val openDlSearchJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    var hasDlIn = !!__evFindVisible(['input[id*="dlno" i]', 'input[name*="dlno" i]', 'input[id*="tf_dlNO" i]']);
                    if (hasDlIn && __evFindCaptchaEl()) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ navigated: false }));
                        return;
                    }
                    if (window.location.href.toLowerCase().indexOf('dlsearch') === -1) {
                        // Dismiss any Sarathi contactless modal first
                        try {
                            var closeBtns = document.querySelectorAll('button.close, .modal button[data-dismiss="modal"], .btn-close');
                            for (var c = 0; c < closeBtns.length; c++) { try { closeBtns[c].click(); } catch (_ce) {} }
                        } catch (_m) {}
                        var dlLink = document.querySelector('a[href*="dlSearch" i], a[href*="dlsearch" i]');
                        if (dlLink) {
                            dlLink.click();
                        } else {
                            window.location.href = 'https://sarathi.parivahan.gov.in/sarathiservice/dlSearch.do';
                        }
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ navigated: true }));
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ navigated: false }));
                })();
            """.trimIndent()
            val phase2 = runCatching { evalBridgeJsLocked(openDlSearchJs, timeoutMs = 6_000L) }.getOrNull()
            if (phase2?.optBoolean("navigated", false) == true) {
                val waitStart = System.currentTimeMillis()
                while (System.currentTimeMillis() - waitStart < 7_000L) {
                    if (pageFinishCounter.get() > beforeDlCount && !isPageNavigating) break
                    delay(250)
                }
                delay(400)
            }

            // Phase 3: Poll for Sarathi DL Search CAPTCHA
            val js = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    var attempts = 0;
                    function poll() {
                        attempts++;
                        var cap = __evFindCaptchaEl();
                        if (cap && (cap.tagName === 'CANVAS' || (cap.complete && cap.naturalWidth > 15))) {
                            var shot = __evCaptureCaptchaNonDestructive(cap);
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: true,
                                captchaDataUrl: shot.dataUrl,
                                captchaRect: shot.rect,
                                error: ''
                            }));
                            return;
                        }
                        if (attempts < 24) {
                            setTimeout(poll, 250);
                        } else {
                            EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                                ok: false, error: 'Sarathi DL CAPTCHA did not load. Tap Refresh to retry.'
                            }));
                        }
                    }
                    setTimeout(poll, 350);
                })();
            """.trimIndent()
            val obj = evalBridgeJsLocked(js)
            val bmp = if (obj.optBoolean("ok", false)) resolveCaptchaBitmap(obj) else null
            VehicleCaptchaSessionResult(
                ok = bmp != null,
                captchaBitmap = bmp,
                errorMessage = obj.optString("error").takeIf { it.isNotBlank() }
                    ?: if (bmp == null) "Could not capture Sarathi DL CAPTCHA image. Tap Refresh to retry." else null
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "prepareSarathiDlSession failed", e)
            VehicleCaptchaSessionResult(
                ok = false,
                errorMessage = "Sarathi DL connection failed: ${e.message ?: "Network error"}"
            )
        }
    }

    suspend fun submitSarathiDlSession(
        dlNumber: String,
        dobDdMmYyyy: String,
        captchaText: String
    ): VehicleDlFetchResult = bridgeMutex.withLock {
        return try {
            if (loadedService != NativeVehicleServiceTab.DRIVING_LICENCE) {
                return VehicleDlFetchResult(
                    ok = false,
                    errorMessage = "Sarathi session expired. Refreshing CAPTCHA…",
                    needsFreshCaptcha = true
                )
            }
            val cleanDl = dlNumber.trim().uppercase()
            val safeDl = JSONObject.quote(cleanDl)
            val safeDob = JSONObject.quote(dobDdMmYyyy.trim())
            val safeCaptcha = JSONObject.quote(captchaText.trim())

            val fillAndClickJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    __evClearInterceptedPayloads();
                    var dlNo = $safeDl;
                    var dob = $safeDob;
                    var capVal = $safeCaptcha;

                    var visibleInputs = __evFindVisibleInputs();
                    var dlIn = __evFindVisible(['input[id*="dlno" i]', 'input[name*="dlno" i]', 'input[placeholder*="dl" i]', 'input[id*="tf_dlNO" i]']) || visibleInputs[0];
                    var dobIn = __evFindVisible(['input[id*="dob" i]', 'input[name*="dob" i]', 'input[placeholder*="dd-mm-yyyy" i]'])
                        || visibleInputs.filter(function(el) { return el !== dlIn; })[0];
                    var capIn = __evFindVisible(['input[id*="captcha" i]', 'input[name*="captcha" i]', 'input[id*="txt_ALPHA_NUMERIC" i]', 'input[placeholder*="verification" i]', 'input[placeholder*="captcha" i]']);
                    if (!capIn || capIn === dlIn || capIn === dobIn) {
                        var remDl = visibleInputs.filter(function(el) { return el !== dlIn && el !== dobIn; });
                        capIn = remDl[remDl.length - 1] || null;
                    }
                    __evSetInputValue(dlIn, dlNo);
                    __evSetInputValue(dobIn, dob);
                    __evSetInputValue(capIn, capVal);

                    var btn = __evFindVisible(['button[id*="check" i]', 'button[type="submit"]', 'input[type="submit"]']);
                    if (!btn) {
                        var bs = document.querySelectorAll('button, input[type="button"], a.btn');
                        for (var i = 0; i < bs.length; i++) {
                            if (!__evIsVisible(bs[i])) continue;
                            var t = (bs[i].textContent || bs[i].value || '').toLowerCase();
                            if (t.indexOf('check status') !== -1 || t.indexOf('submit') !== -1) { btn = bs[i]; break; }
                        }
                    }
                    if (!btn) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            ok: false, error: 'Could not locate Check Status button on Sarathi.', needsFreshCaptcha: true
                        }));
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ ok: true, submitted: true }));
                    setTimeout(function() { btn.click(); }, 40);
                })();
            """.trimIndent()

            val extractJs = """
                (function() {
                    var reqId = %REQ_ID%;
                    $sharedDomHelperJs
                    var bannerErr = __evCollectErrorBannerText();
                    var text = (document.body ? (document.body.innerText || '') : '').replace(/\s+/g, ' ');
                    var lower = (bannerErr + ' ' + text).toLowerCase();

                    if (
                        lower.indexOf('invalid captcha') !== -1 ||
                        lower.indexOf('wrong captcha') !== -1 ||
                        (lower.indexOf('verification code') !== -1 && (lower.indexOf('match') !== -1 || lower.indexOf('invalid') !== -1))
                    ) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false, error: 'Invalid CAPTCHA entered. Please enter the refreshed CAPTCHA.', needsFreshCaptcha: true
                        }));
                        return;
                    }
                    if (lower.indexOf('no record') !== -1 || lower.indexOf('not found') !== -1 || lower.indexOf('invalid dl') !== -1 || lower.indexOf('does not exist') !== -1) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false, error: 'Driving Licence record not found for given DL No. and DOB (DD-MM-YYYY).', needsFreshCaptcha: true
                        }));
                        return;
                    }
                    var kv = __evExtractKeyValues();
                    var kvKeys = Object.keys(kv);
                    var kvBlob = kvKeys.join(' ').toLowerCase();
                    if (kvKeys.length >= 2 && (kvBlob.indexOf('holder') !== -1 || kvBlob.indexOf('status') !== -1 || kvBlob.indexOf('non-transport') !== -1 || kvBlob.indexOf('issue') !== -1 || kvBlob.indexOf('class') !== -1)) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ status: 'READY', ok: true, fields: kv }));
                        return;
                    }
                    if (bannerErr && bannerErr.length >= 6) {
                        EVehicleAndroidBridge.onResult(reqId, JSON.stringify({
                            status: 'ERROR', ok: false, error: bannerErr, needsFreshCaptcha: true
                        }));
                        return;
                    }
                    EVehicleAndroidBridge.onResult(reqId, JSON.stringify({ status: 'PENDING' }));
                })();
            """.trimIndent()

            val obj = submitAndPollLocked(
                fillAndClickJs = fillAndClickJs,
                extractJs = extractJs,
                timeoutErrorMessage = "Sarathi DL portal timed out. Verify DL number, DOB (DD-MM-YYYY), and CAPTCHA."
            )
            if (!obj.optBoolean("ok", false)) {
                return VehicleDlFetchResult(
                    ok = false,
                    errorMessage = obj.optString("error", "Could not fetch Sarathi DL status."),
                    needsFreshCaptcha = obj.optBoolean("needsFreshCaptcha", true)
                )
            }
            val rec = EVehicleResponseParser.parseSarathiDlFields(obj.optJSONObject("fields"), cleanDl, dobDdMmYyyy)
            VehicleDlFetchResult(
                ok = true,
                record = rec,
                message = "Live Driving Licence details fetched for $cleanDl."
            )
        } catch (e: Exception) {
            Log.w(EVEHICLE_BRIDGE_TAG, "submitSarathiDlSession failed", e)
            VehicleDlFetchResult(
                ok = false,
                errorMessage = "Sarathi DL lookup failed: ${e.message ?: "Network error"}",
                needsFreshCaptcha = true
            )
        }
    }
}
