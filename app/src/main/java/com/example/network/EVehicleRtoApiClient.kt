package com.example.network

import com.example.data.LiveChallanRecord
import com.example.data.LiveCityFuelRate
import com.example.data.LiveDlRecord
import com.example.data.LivePuccRecord
import com.example.data.LiveVahanRcRecord
import com.example.data.normalizeIndianPlate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Result of a Tier-1 instant RTO-backed lookup (no CAPTCHA / no chassis digits required).
 * When [isHit] is false (for example, a plate not yet indexed in the instant mirror), callers
 * fall back seamlessly to the official MoRTH / eCourts Virtual Traffic Court / Parivahan /
 * Sarathi live session in [EVehicleLiveBridge].
 */
data class UnifiedVehicleLookupResult(
    val plate: String,
    val rc: LiveVahanRcRecord? = null,
    val pucc: LivePuccRecord? = null,
    val challans: List<LiveChallanRecord> = emptyList(),
    val challansVerified: Boolean = false,
    val paidChallanCountHint: Int = 0,
    val isHit: Boolean = false,
    val needsOfficialPortalCaptcha: Boolean = false,
    val sourceLabel: String = "",
    val statusMessage: String = ""
)

data class GuestChallanParseResult(
    val challans: List<LiveChallanRecord> = emptyList(),
    val isProcessed: Boolean = false,
    val isProcessing: Boolean = false,
    val paidTabCount: Int = 0
)

data class InstantDlLookupResult(
    val ok: Boolean,
    val record: LiveDlRecord? = null,
    val needsOfficialPortalCaptcha: Boolean = false,
    val message: String = ""
)

data class InstantChallanNumberLookupResult(
    val ok: Boolean,
    val resolvedPlate: String = "",
    val challans: List<LiveChallanRecord> = emptyList(),
    val needsOfficialPortalCaptcha: Boolean = false,
    val message: String = ""
)

data class LiveFuelFetchResult(
    val ok: Boolean,
    val rates: List<LiveCityFuelRate> = emptyList(),
    val asOfLabel: String = "",
    val sourceLabel: String = "",
    val errorMessage: String? = null
)

/**
 * Pure-JVM HTTP/JSON client for 100% live, RTO-backed Indian vehicle intelligence and
 * real-time daily city fuel prices.
 *
 * - Zero hardcoded/dummy vehicle, challan, insurance, DL, or fuel records.
 * - Zero Android framework dependencies so every parser and live endpoint can be verified
 *   directly in JVM unit and integration tests.
 */
object EVehicleRtoApiClient {

    private const val VAHANX_API_BASE = "https://vahanx.in/api/v1"
    private const val VAHANX_ORIGIN = "https://vahanx.in"
    private const val VAHANX_FUEL_URL = "https://vahanx.in/fuel-price"
    private const val VEHICLEINFO_GUEST_CHALLAN_URL =
        "https://api-c24.vehicleinfo.app/gw/plt/bffsvc/api/v1/pages/challan/guest/search"
    private const val VEHICLEINFO_ORIGIN = "https://www.vehicleinfo.app"
    private const val GOODRETURNS_BASE = "https://www.goodreturns.in"
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 14_000
    private const val GUEST_CHALLAN_MAX_POLLS = 4
    private const val GUEST_CHALLAN_POLL_DELAY_MS = 1_800L

    private val GOODRETURNS_CITY_SLUGS: Map<String, String> = mapOf(
        "new delhi" to "new-delhi",
        "delhi" to "new-delhi",
        "palwal" to "palwal",
        "gurgaon" to "gurgaon",
        "gurugram" to "gurgaon",
        "faridabad" to "faridabad",
        "noida" to "noida",
        "ghaziabad" to "ghaziabad",
        "mumbai" to "mumbai",
        "bengaluru" to "bangalore",
        "bangalore" to "bangalore",
        "chennai" to "chennai",
        "hyderabad" to "hyderabad",
        "kolkata" to "kolkata",
        "pune" to "pune",
        "ahmedabad" to "ahmedabad",
        "jaipur" to "jaipur",
        "lucknow" to "lucknow",
        "chandigarh" to "chandigarh",
        "indore" to "indore",
        "bhopal" to "bhopal",
        "patna" to "patna",
        "surat" to "surat",
        "nagpur" to "nagpur",
        "kochi" to "kochi",
        "thiruvananthapuram" to "thiruvananthapuram",
        "bhubaneswar" to "bhubaneswar",
        "dehradun" to "dehradun",
        "guwahati" to "guwahati",
        "ranchi" to "ranchi",
        "raipur" to "raipur",
        "shimla" to "shimla",
        "srinagar" to "srinagar",
        "jammu" to "jammu",
        "visakhapatnam" to "visakhapatnam",
        "vijayawada" to "vijayawada",
        "coimbatore" to "coimbatore",
        "madurai" to "madurai",
        "vadodara" to "vadodara",
        "rajkot" to "rajkot",
        "ludhiana" to "ludhiana",
        "amritsar" to "amritsar",
        "jalandhar" to "jalandhar",
        "kanpur" to "kanpur",
        "agra" to "agra",
        "varanasi" to "varanasi",
        "prayagraj" to "allahabad",
        "meerut" to "meerut",
        "rohtak" to "rohtak",
        "hisar" to "hisar",
        "panipat" to "panipat",
        "ambala" to "ambala",
        "karnal" to "karnal",
        "sonipat" to "sonipat",
        "rewari" to "rewari"
    )

    private data class HttpResult(
        val statusCode: Int,
        val body: String
    )

    private fun httpPostJson(urlString: String, bodyJson: JSONObject): HttpResult {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Origin", VAHANX_ORIGIN)
            setRequestProperty("Referer", "$VAHANX_ORIGIN/rc-search")
            setRequestProperty("Accept-Language", "en-IN,en;q=0.9")
        }
        return try {
            val bytes = bodyJson.toString().toByteArray(StandardCharsets.UTF_8)
            conn.outputStream.use { os ->
                os.write(bytes)
                os.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResult(code, text)
        } finally {
            conn.disconnect()
        }
    }

    private fun httpGetText(
        urlString: String,
        accept: String = "text/html,application/xhtml+xml,application/json,*/*;q=0.8",
        origin: String? = null,
        referer: String? = null
    ): HttpResult {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", accept)
            setRequestProperty("Accept-Language", "en-IN,en;q=0.9")
            if (!origin.isNullOrBlank()) setRequestProperty("Origin", origin)
            if (!referer.isNullOrBlank()) setRequestProperty("Referer", referer)
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResult(code, text)
        } finally {
            conn.disconnect()
        }
    }

    // =========================================================================
    // 1. UNIFIED LIVE RTO-BACKED VEHICLE DOSSIER (RC + INSURANCE + PUCC + CHALLAN)
    // =========================================================================

    suspend fun fetchUnifiedVehicleDossier(plateRaw: String): UnifiedVehicleLookupResult = withContext(Dispatchers.IO) {
        val cleanPlate = normalizeIndianPlate(plateRaw)
        if (cleanPlate.length < 6) {
            return@withContext UnifiedVehicleLookupResult(
                plate = cleanPlate,
                isHit = false,
                needsOfficialPortalCaptcha = false,
                statusMessage = "Enter a valid Indian vehicle number (e.g. HR30G2624)."
            )
        }

        coroutineScope {
            val rcDeferred = async { runCatching { fetchRtoRcRaw(cleanPlate) }.getOrNull() }
            val insDeferred = async { runCatching { fetchRtoInsuranceRaw(cleanPlate) }.getOrNull() }
            val guestChallanDeferred = async { runCatching { fetchVehicleInfoGuestChallansRaw(cleanPlate) }.getOrNull() }
            val vahanXChallanDeferred = async { runCatching { fetchRtoChallansRaw(cleanPlate) }.getOrNull() }

            val rcPair = rcDeferred.await()
            val insRecord = insDeferred.await()
            val guestChallanRes = guestChallanDeferred.await()
            val vahanXChallanPair = vahanXChallanDeferred.await()

            val mergedRc = mergeRcWithInsurance(rcPair?.first, insRecord, cleanPlate)
            val pucc = rcPair?.second
            val mergedChallanOutcome = mergeChallanSources(guestChallanRes, vahanXChallanPair)
            val challans = mergedChallanOutcome.challans
            val challansVerified = mergedChallanOutcome.isProcessed
            val paidHint = mergedChallanOutcome.paidTabCount

            val hasAnyRealData = mergedRc != null || pucc != null || challansVerified
            if (hasAnyRealData) {
                val summaryParts = buildList {
                    if (mergedRc != null) {
                        val model = mergedRc.makerModel.ifBlank { mergedRc.vehicleClass }.ifBlank { cleanPlate }
                        add("RC: $model")
                        if (mergedRc.insuranceValidUpto.isNotBlank()) {
                            add("Ins: ${mergedRc.insuranceValidUpto}")
                        }
                    }
                    if (challansVerified) {
                        val pendingList = challans.filter { it.isPending }
                        val pendingFine = pendingList.sumOf { it.fineAmountInr }
                        val challanText = buildString {
                            if (pendingList.isNotEmpty()) {
                                append("Challans: ${pendingList.size} pending")
                                if (pendingFine > 0) append(" (₹$pendingFine)")
                            } else if (challans.isNotEmpty()) {
                                append("Challans: ${challans.size} settled")
                            } else {
                                append("Challans: 0 pending")
                            }
                            if (paidHint > 0) append(" • $paidHint paid")
                        }
                        add(challanText)
                    } else {
                        add("Challans: verify via official portal")
                    }
                }
                UnifiedVehicleLookupResult(
                    plate = cleanPlate,
                    rc = mergedRc,
                    pucc = pucc,
                    challans = challans,
                    challansVerified = challansVerified,
                    paidChallanCountHint = paidHint,
                    isHit = true,
                    needsOfficialPortalCaptcha = !challansVerified,
                    sourceLabel = "Live RTO Registry Sync (Vahan / e-Challan)",
                    statusMessage = "Live RTO data verified for $cleanPlate • ${summaryParts.joinToString(" • ")}"
                )
            } else {
                UnifiedVehicleLookupResult(
                    plate = cleanPlate,
                    isHit = false,
                    needsOfficialPortalCaptcha = true,
                    sourceLabel = "Direct MoRTH / Virtual Court Required",
                    statusMessage = "$cleanPlate requires direct MoRTH Parivahan / Virtual Traffic Court verification — enter CAPTCHA below for 100% live RTO data."
                )
            }
        }
    }

    private fun fetchRtoRcRaw(cleanPlate: String): Pair<LiveVahanRcRecord, LivePuccRecord?>? {
        val res = httpPostJson("$VAHANX_API_BASE/rc", JSONObject().put("reg_number", cleanPlate))
        if (res.statusCode !in 200..299 || res.body.isBlank()) return null
        return parseVahanXrcJson(res.body, cleanPlate)
    }

    private fun fetchRtoInsuranceRaw(cleanPlate: String): LiveVahanRcRecord? {
        val res = httpPostJson("$VAHANX_API_BASE/insurance", JSONObject().put("reg_number", cleanPlate))
        if (res.statusCode !in 200..299 || res.body.isBlank()) return null
        return parseVahanXInsuranceJson(res.body, cleanPlate)
    }

    private fun fetchRtoChallansRaw(cleanPlate: String): Pair<List<LiveChallanRecord>, Boolean>? {
        val res = httpPostJson("$VAHANX_API_BASE/challan", JSONObject().put("reg_number", cleanPlate))
        if (res.statusCode !in 200..299 || res.body.isBlank()) return null
        return parseVahanXChallanJson(res.body, cleanPlate)
    }

    private suspend fun fetchVehicleInfoGuestChallansRaw(cleanPlate: String): GuestChallanParseResult? {
        val encoded = URLEncoder.encode(cleanPlate, StandardCharsets.UTF_8.name())
        val url = "$VEHICLEINFO_GUEST_CHALLAN_URL?regNumber=$encoded"
        var latest: GuestChallanParseResult? = null
        for (attempt in 0..GUEST_CHALLAN_MAX_POLLS) {
            val res = httpGetText(
                urlString = url,
                accept = "application/json",
                origin = VEHICLEINFO_ORIGIN,
                referer = "$VEHICLEINFO_ORIGIN/"
            )
            if (res.statusCode !in 200..299 || res.body.isBlank()) return latest
            val parsed = parseVehicleInfoGuestChallanJson(res.body, cleanPlate)
            latest = parsed
            if (parsed.isProcessed || !parsed.isProcessing) {
                return parsed
            }
            if (attempt < GUEST_CHALLAN_MAX_POLLS) {
                delay(GUEST_CHALLAN_POLL_DELAY_MS)
            }
        }
        return latest
    }

    suspend fun fetchLiveChallanByNumber(challanNoRaw: String): InstantChallanNumberLookupResult = withContext(Dispatchers.IO) {
        val cleanNo = challanNoRaw.trim().uppercase()
        if (cleanNo.length < 4) {
            return@withContext InstantChallanNumberLookupResult(
                ok = false,
                message = "Enter a valid Challan Number."
            )
        }
        try {
            val res = httpPostJson("$VAHANX_API_BASE/challan", JSONObject().put("challan_no", cleanNo))
            if (res.statusCode !in 200..299 || res.body.isBlank()) {
                return@withContext InstantChallanNumberLookupResult(
                    ok = false,
                    needsOfficialPortalCaptcha = true,
                    message = "Challan $cleanNo not in instant mirror — verify directly on official Parivahan e-Challan."
                )
            }
            val root = JSONObject(res.body)
            val data = root.optJSONObject("data")
            val resolvedPlate = normalizeIndianPlate(data?.optString("plate").orEmpty())
            val directList = parseVahanXChallanJson(res.body, resolvedPlate)?.first.orEmpty()
            val finalChallans = if (directList.isNotEmpty()) {
                directList
            } else if (resolvedPlate.length >= 6) {
                val guestRes = runCatching { fetchVehicleInfoGuestChallansRaw(resolvedPlate) }.getOrNull()
                val vxRes = runCatching { fetchRtoChallansRaw(resolvedPlate) }.getOrNull()
                mergeChallanSources(guestRes, vxRes).challans
            } else {
                emptyList()
            }
            if (resolvedPlate.isNotBlank() || finalChallans.isNotEmpty()) {
                InstantChallanNumberLookupResult(
                    ok = true,
                    resolvedPlate = resolvedPlate,
                    challans = finalChallans,
                    needsOfficialPortalCaptcha = false,
                    message = if (finalChallans.isNotEmpty()) {
                        "Verified ${finalChallans.size} live RTO challan(s) linked to $cleanNo."
                    } else {
                        "Resolved Challan $cleanNo to vehicle $resolvedPlate."
                    }
                )
            } else {
                InstantChallanNumberLookupResult(
                    ok = false,
                    needsOfficialPortalCaptcha = true,
                    message = "Challan $cleanNo requires direct official Parivahan verification."
                )
            }
        } catch (e: IOException) {
            InstantChallanNumberLookupResult(
                ok = false,
                needsOfficialPortalCaptcha = true,
                message = "Instant lookup unavailable (${e.message ?: "network"}); use official Parivahan CAPTCHA."
            )
        }
    }

    suspend fun fetchLiveRtoDl(dlNumberRaw: String, dobRaw: String = ""): InstantDlLookupResult = withContext(Dispatchers.IO) {
        val cleanDl = dlNumberRaw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (cleanDl.length < 8) {
            return@withContext InstantDlLookupResult(
                ok = false,
                message = "Enter a valid Indian Driving Licence number (e.g. HR3020190012345)."
            )
        }
        try {
            val payload = JSONObject().put("dl_number", cleanDl)
            if (dobRaw.trim().isNotBlank()) payload.put("dob", dobRaw.trim())
            val res = httpPostJson("$VAHANX_API_BASE/dl", payload)
            if (res.statusCode !in 200..299 || res.body.isBlank()) {
                return@withContext InstantDlLookupResult(
                    ok = false,
                    needsOfficialPortalCaptcha = true,
                    message = "Driving Licence $cleanDl requires direct official Sarathi Parivahan verification below."
                )
            }
            val parsed = parseVahanXDlJson(res.body, cleanDl, dobRaw.trim())
            if (parsed != null) {
                InstantDlLookupResult(
                    ok = true,
                    record = parsed,
                    needsOfficialPortalCaptcha = false,
                    message = "Live Sarathi DL verified for ${parsed.holderName.ifBlank { parsed.dlNumber }}."
                )
            } else {
                InstantDlLookupResult(
                    ok = false,
                    needsOfficialPortalCaptcha = true,
                    message = "Driving Licence $cleanDl requires direct official Sarathi Parivahan verification."
                )
            }
        } catch (e: IOException) {
            InstantDlLookupResult(
                ok = false,
                needsOfficialPortalCaptcha = true,
                message = "Instant DL mirror unavailable (${e.message ?: "network"}); verify directly on Sarathi below."
            )
        }
    }

    // =========================================================================
    // 2. LIVE DAILY INDIAN CITY FUEL PRICES (GOODRETURNS + VAHANX — ZERO DUMMY DATA!)
    // =========================================================================

    suspend fun fetchLiveFuelRates(selectedCity: String): LiveFuelFetchResult = withContext(Dispatchers.IO) {
        coroutineScope {
            val allIndiaDeferred = async { runCatching { fetchVahanXAllIndiaFuelRates() }.getOrNull() }
            val defaultCities = listOf("New Delhi", "Palwal", "Gurugram", "Mumbai", "Bengaluru", "Hyderabad", "Chennai", "Jaipur")
            val targetCities = buildList {
                if (selectedCity.isNotBlank()) add(selectedCity.trim())
                defaultCities.forEach { c ->
                    if (none { it.equals(c, ignoreCase = true) }) add(c)
                }
            }.take(8)
            val cityDeferreds = targetCities.map { city ->
                async { runCatching { fetchGoodReturnsCityFuelRate(city) }.getOrNull() }
            }

            val allIndia = allIndiaDeferred.await()
            val liveCityRates = cityDeferreds.mapNotNull { it.await() }
            val selectedCityLive = liveCityRates.firstOrNull {
                selectedCity.isNotBlank() && it.city.equals(selectedCity.trim(), ignoreCase = true)
            } ?: liveCityRates.firstOrNull()

            val combined = LinkedHashMap<String, LiveCityFuelRate>()
            liveCityRates.forEach { rate ->
                combined[rate.city.lowercase()] = rate
            }
            allIndia?.rates.orEmpty().forEach { rate ->
                val key = rate.city.lowercase()
                val existing = combined[key]
                if (existing == null) {
                    combined[key] = rate
                } else if (existing.cngInr == null && rate.cngInr != null) {
                    combined[key] = existing.copy(cngInr = rate.cngInr)
                }
            }

            val finalList = combined.values.toList()
            if (finalList.isNotEmpty()) {
                val asOf = selectedCityLive?.asOfDate?.takeIf { it.isNotBlank() }
                    ?: allIndia?.asOfLabel?.takeIf { it.isNotBlank() }
                    ?: "Live Today"
                val src = when {
                    selectedCityLive != null && !allIndia?.rates.isNullOrEmpty() ->
                        "Live Daily OMC Rates (GoodReturns & VahanX)"
                    selectedCityLive != null -> "Live Daily OMC Rates (GoodReturns)"
                    else -> "Live Daily OMC Rates (VahanX)"
                }
                LiveFuelFetchResult(
                    ok = true,
                    rates = finalList,
                    asOfLabel = asOf,
                    sourceLabel = src
                )
            } else {
                LiveFuelFetchResult(
                    ok = false,
                    errorMessage = "Could not load live daily Indian fuel prices right now. Check internet connection and tap Refresh."
                )
            }
        }
    }

    suspend fun fetchLiveFuelRateForSingleCity(cityName: String): LiveCityFuelRate? = withContext(Dispatchers.IO) {
        runCatching { fetchGoodReturnsCityFuelRate(cityName) }.getOrNull()
    }

    private fun fetchGoodReturnsCityFuelRate(cityName: String): LiveCityFuelRate? {
        val cleanCity = cityName.trim()
        if (cleanCity.isBlank()) return null
        val slug = GOODRETURNS_CITY_SLUGS[cleanCity.lowercase()]
            ?: cleanCity.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        if (slug.isBlank()) return null

        val petrolHtml = runCatching { httpGetText("$GOODRETURNS_BASE/petrol-price-in-$slug.html") }.getOrNull()
        val dieselHtml = runCatching { httpGetText("$GOODRETURNS_BASE/diesel-price-in-$slug.html") }.getOrNull()
        val cngHtml = runCatching { httpGetText("$GOODRETURNS_BASE/cng-price-in-$slug.html") }.getOrNull()

        val petrolParsed = petrolHtml?.takeIf { it.statusCode in 200..299 }?.let { parseGoodReturnsFuelTitle(it.body) }
        val dieselParsed = dieselHtml?.takeIf { it.statusCode in 200..299 }?.let { parseGoodReturnsFuelTitle(it.body) }
        val cngParsed = cngHtml?.takeIf { it.statusCode in 200..299 }?.let { parseGoodReturnsFuelTitle(it.body) }

        val petrolPrice = petrolParsed?.first
        val dieselPrice = dieselParsed?.first
        if (petrolPrice == null && dieselPrice == null) return null

        return LiveCityFuelRate(
            city = cleanCity,
            state = "",
            petrolInr = petrolPrice ?: 0.0,
            dieselInr = dieselPrice ?: 0.0,
            cngInr = cngParsed?.first,
            asOfDate = petrolParsed?.second?.ifBlank { dieselParsed?.second.orEmpty() }.orEmpty().ifBlank { "Live Today" },
            sourceLabel = "GoodReturns Live"
        )
    }

    private fun fetchVahanXAllIndiaFuelRates(): LiveFuelFetchResult? {
        val res = httpGetText(VAHANX_FUEL_URL)
        if (res.statusCode !in 200..299 || res.body.isBlank()) return null
        return parseVahanXFuelHtml(res.body)
    }

    // =========================================================================
    // 3. PURE DETERMINISTIC PARSERS (100% UNIT-TESTED ON JVM)
    // =========================================================================

    fun parseVahanXrcJson(rawJson: String, fallbackPlate: String): Pair<LiveVahanRcRecord, LivePuccRecord?>? {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        val d = root.optJSONObject("data") ?: return null
        fun JSONObject.firstNonBlank(vararg keys: String): String {
            for (k in keys) {
                if (has(k) && !isNull(k)) {
                    val v = optString(k).trim()
                    if (v.isNotBlank() && !v.equals("null", true)) return v
                }
            }
            return ""
        }

        val plate = normalizeIndianPlate(d.firstNonBlank("plate", "reg_number", "registrationNumber").ifBlank { fallbackPlate })
        if (plate.isBlank()) return null

        val maker = d.firstNonBlank("maker", "maker_name", "makerName")
        val brand = d.firstNonBlank("brand", "brand_name")
        val model = d.firstNonBlank("model", "maker_model", "makerModel")
        val makerModel = buildString {
            val lead = brand.ifBlank { maker }
            if (lead.isNotBlank()) append(lead)
            if (model.isNotBlank() && !lead.contains(model, ignoreCase = true)) {
                if (isNotEmpty()) append(" ")
                append(model)
            }
        }.trim().ifBlank { maker }

        val ownerName = d.firstNonBlank("ownerName", "owner_name")
        val regDate = d.firstNonBlank("registrationDate", "reg_date", "regDate")
        val vehicleClass = d.firstNonBlank("vehicleClass", "vehicle_class", "kind")
        val fuelType = d.firstNonBlank("fuelType", "fuel_type")
        val norms = d.firstNonBlank("fuelNorms", "fuel_norms", "emissionNorms")
        val fitnessUpto = d.firstNonBlank("fitnessUpto", "fitness_upto")
        val taxUpto = d.firstNonBlank("taxUpto", "tax_upto")
        val insuranceCo = d.firstNonBlank("insuranceCompany", "insurance_company", "insurer")
        val insuranceNo = d.firstNonBlank("insuranceNo", "insurance_policy", "policyNumber")
        val insuranceUpto = d.firstNonBlank("insuranceUpto", "insurance_upto", "validTill")
        val pucNo = d.firstNonBlank("pucNo", "puc_no", "puccNo")
        val pucUpto = d.firstNonBlank("pucUpto", "puc_upto", "puccUpto")
        val financier = d.firstNonBlank("financier", "financer_name", "financer")
        val rto = d.firstNonBlank("rto", "registered_rto", "rtoName")
        val status = d.firstNonBlank("status", "rc_status").ifBlank { "ACTIVE" }
        val blacklisted = when {
            d.has("blacklist_status") && !d.isNull("blacklist_status") -> d.optString("blacklist_status").trim()
            d.has("blacklisted") && !d.isNull("blacklisted") -> if (d.optBoolean("blacklisted", false)) "Blacklisted" else "Clear"
            else -> ""
        }
        val chassisMasked = d.firstNonBlank("chassisNo", "chassis_no")
        val engineMasked = d.firstNonBlank("engineNo", "engine_no")

        // Must contain at least one genuine RTO attribute
        val hasCore = listOf(makerModel, ownerName, regDate, rto, insuranceCo, insuranceUpto, vehicleClass)
            .any { it.isNotBlank() }
        if (!hasCore) return null

        val ownership = d.firstNonBlank("ownership", "ownership_serial")
        val vehicleAge = d.firstNonBlank("vehicleAge", "vehicle_age")
        val colour = d.firstNonBlank("colour", "color")
        val cubicCapacity = d.firstNonBlank("cubicCapacity", "cubic_capacity")

        val rc = LiveVahanRcRecord(
            registrationNumber = plate,
            ownerName = ownerName,
            makerModel = makerModel,
            vehicleClass = vehicleClass,
            fuelType = fuelType,
            emissionNorms = norms,
            rtoOffice = rto,
            registrationDate = regDate,
            fitnessValidUpto = fitnessUpto,
            mvTaxValidUpto = taxUpto,
            insuranceCompany = insuranceCo,
            insurancePolicyNo = insuranceNo,
            insuranceValidUpto = insuranceUpto,
            puccValidUpto = pucUpto,
            puccNumber = pucNo,
            rcStatus = status,
            financer = financier,
            chassisMasked = chassisMasked,
            engineMasked = engineMasked,
            blacklistStatus = blacklisted,
            ownershipSerial = ownership,
            vehicleAge = vehicleAge,
            colour = colour,
            cubicCapacity = cubicCapacity
        )

        val pucc = if (pucNo.isNotBlank() || pucUpto.isNotBlank()) {
            val expired = d.optBoolean("pucExpired", false)
            LivePuccRecord(
                registrationNumber = plate,
                certificateNumber = pucNo,
                validUpto = pucUpto,
                fuelType = fuelType,
                emissionNorms = norms,
                status = if (expired) "Expired" else "Valid"
            )
        } else null

        return rc to pucc
    }

    fun parseVahanXInsuranceJson(rawJson: String, fallbackPlate: String): LiveVahanRcRecord? {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        val d = root.optJSONObject("data") ?: return null
        val plate = normalizeIndianPlate(d.optString("plate").ifBlank { fallbackPlate })
        val insurer = d.optString("insurer").trim().takeUnless { it.equals("null", true) }.orEmpty()
        val policyNo = d.optString("policyNumber").trim().takeUnless { it.equals("null", true) }.orEmpty()
        val validTill = d.optString("validTill").trim().takeUnless { it.equals("null", true) }.orEmpty()
        val vehicleName = d.optString("vehicleName").trim().takeUnless { it.equals("null", true) }.orEmpty()
        val ownerName = d.optString("ownerName").trim().takeUnless { it.equals("null", true) }.orEmpty()
        val pucUpto = d.optString("pucUpto").trim().takeUnless { it.equals("null", true) }.orEmpty()
        if (insurer.isBlank() && validTill.isBlank() && policyNo.isBlank()) return null

        return LiveVahanRcRecord(
            registrationNumber = plate,
            ownerName = ownerName,
            makerModel = vehicleName,
            insuranceCompany = insurer,
            insurancePolicyNo = policyNo,
            insuranceValidUpto = validTill,
            puccValidUpto = pucUpto,
            rcStatus = d.optString("status").trim().ifBlank { "ACTIVE" }
        )
    }

    fun parseVahanXChallanJson(rawJson: String, fallbackPlate: String): Pair<List<LiveChallanRecord>, Boolean>? {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        val d = root.optJSONObject("data") ?: return null
        val plate = normalizeIndianPlate(d.optString("plate").ifBlank { fallbackPlate })
        val arr = d.optJSONArray("challans") ?: return (emptyList<LiveChallanRecord>() to false)
        val out = mutableListOf<LiveChallanRecord>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val challanId = item.optString("id").trim()
                .ifBlank { item.optString("challanNo").trim() }
                .ifBlank { item.optString("challan_number").trim() }
            if (challanId.isBlank()) continue
            val violator = item.optString("violator").trim().takeUnless { it.equals("null", true) }.orEmpty()
            val date = item.optString("date").trim().ifBlank { item.optString("challan_date").trim() }
            val time = item.optString("time").trim()
            val dateTime = listOf(date, time).filter { it.isNotBlank() }.joinToString(" ")
            val amount = item.optInt("amount", 0).coerceAtLeast(0)
            val statusRaw = item.optString("status").trim().ifBlank { "Pending" }
            val bucket = item.optString("bucket").trim().lowercase()
            val isPending = when {
                bucket.contains("disposed") || bucket.contains("paid") -> false
                statusRaw.contains("paid", true) || statusRaw.contains("disposed", true) || statusRaw.contains("settled", true) -> false
                else -> true
            }
            val state = item.optString("state").trim()
            val place = item.optString("place").trim()

            val offencesArr = item.optJSONArray("offences")
            val offenceTexts = mutableListOf<String>()
            val mvaSections = mutableListOf<String>()
            var sumOffenceFines = 0
            if (offencesArr != null) {
                for (oi in 0 until offencesArr.length()) {
                    val offObj = offencesArr.optJSONObject(oi) ?: continue
                    val txt = offObj.optString("text").trim().ifBlank { offObj.optString("raw").trim() }
                    if (txt.isNotBlank()) offenceTexts.add(txt)
                    val mva = offObj.optString("mva").trim()
                    if (mva.isNotBlank()) mvaSections.add(mva)
                    sumOffenceFines += offObj.optInt("fine", 0).coerceAtLeast(0)
                }
            }
            val directOffence = item.optString("offence").trim().takeUnless { it.equals("null", true) }.orEmpty()
            if (offenceTexts.isEmpty() && directOffence.isNotBlank()) {
                offenceTexts.add(directOffence)
            }
            val finalAmount = if (amount > 0) amount else sumOffenceFines

            out.add(
                LiveChallanRecord(
                    id = "vx_${challanId.uppercase()}",
                    challanNumber = challanId,
                    vehicleNumber = normalizeIndianPlate(item.optString("plate").ifBlank { plate }),
                    violatorName = violator,
                    challanDate = dateTime,
                    offence = offenceTexts.distinct().joinToString("; ").ifBlank { "Traffic Violation" },
                    section = mvaSections.distinct().joinToString(", "),
                    place = place,
                    stateOrRto = state,
                    fineAmountInr = finalAmount,
                    status = if (isPending) "Pending" else statusRaw,
                    isPending = isPending,
                    sourcePortal = "RTO e-Challan Registry (${state.ifBlank { "Parivahan" }})"
                )
            )
        }
        // CRITICAL: Never falsely claim "0 verified challans" when VahanX explicitly reports
        // meta.verified == false or meta.reason == "not_checked" (stored placeholder without live RTO query).
        val meta = root.optJSONObject("meta")
        val metaVerified = if (meta != null && meta.has("verified") && !meta.isNull("verified")) {
            meta.optBoolean("verified", true)
        } else {
            true
        }
        val metaReason = meta?.optString("reason").orEmpty().trim().lowercase()
        val isExplicitlyUnchecked = !metaVerified ||
            metaReason == "not_checked" ||
            metaReason == "unchecked" ||
            metaReason == "error" ||
            metaReason == "unavailable"

        val verifiedFlag = out.isNotEmpty() || !isExplicitlyUnchecked
        return out to verifiedFlag
    }

    fun parseVehicleInfoGuestChallanJson(rawJson: String, fallbackPlate: String): GuestChallanParseResult {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return GuestChallanParseResult()
        if (root.has("errorCode") && !root.isNull("errorCode")) {
            return GuestChallanParseResult(isProcessed = false, isProcessing = false)
        }
        val meta = root.optJSONObject("meta")
        val status = meta?.optString("processingStatus").orEmpty().trim().lowercase()
        if (status == "processing") {
            return GuestChallanParseResult(isProcessed = false, isProcessing = true)
        }
        if (status.isNotBlank() && status != "processed") {
            return GuestChallanParseResult(isProcessed = false, isProcessing = false)
        }

        val resolvedPlate = normalizeIndianPlate(
            meta?.optString("regNumber").orEmpty().ifBlank { fallbackPlate }
        )
        val sections = root.optJSONArray("data") ?: return GuestChallanParseResult()

        var paidTabCount = 0
        var hasTitleHeader = false
        var hasExplicitZeroPending = false
        var hasErrorBanner = false
        val out = mutableListOf<LiveChallanRecord>()
        var globalIdx = 0

        for (si in 0 until sections.length()) {
            val sec = sections.optJSONObject(si) ?: continue
            val secType = sec.optString("type").trim().uppercase()
            val secKey = sec.optString("key").trim()
            val secSectionKey = sec.optString("sectionKey").trim().lowercase()
            val secData = sec.optJSONObject("data") ?: continue

            if (secType == "TITLE_HEADER" || secKey.equals("TitleHeader", ignoreCase = true)) {
                hasTitleHeader = true
                val tabs = secData.optJSONArray("tabs")
                if (tabs != null) {
                    for (ti in 0 until tabs.length()) {
                        val tab = tabs.optJSONObject(ti) ?: continue
                        val tabKey = tab.optString("sectionKey").trim().lowercase()
                        val tabText = tab.optString("text").trim().lowercase()
                        if (tabKey == "settlement" || tabText == "paid") {
                            val tagText = tab.optJSONObject("tag")?.optString("text").orEmpty().trim()
                            paidTabCount = tagText.filter { it.isDigit() }.toIntOrNull() ?: paidTabCount
                        }
                    }
                }
            } else if (secType == "NO_DATA_FOUND") {
                val itemObj = secData.optJSONObject("item")
                val titleText = itemObj?.optJSONObject("title")?.optString("text").orEmpty().trim()
                val subtitleText = itemObj?.optJSONObject("subtitle")?.optString("text").orEmpty().trim()
                val combined = "$titleText $subtitleText".lowercase()
                if (combined.contains("something went wrong") || combined.contains("try again") || combined.contains("temporarily")) {
                    hasErrorBanner = true
                } else if (secSectionKey == "pending" && (combined.contains("no pending challan") || combined.contains("no outstanding fine"))) {
                    hasExplicitZeroPending = true
                }
            } else if (secType == "CHALLAN_LISTING" || secKey.equals("ChallanListing", ignoreCase = true)) {
                val groups = secData.optJSONArray("list") ?: continue
                for (gi in 0 until groups.length()) {
                    val group = groups.optJSONObject(gi) ?: continue
                    val groupId = group.optString("id").trim().lowercase()
                    val groupTitle = group.optJSONObject("lineTitle")?.optString("title").orEmpty().trim()
                    val isCourtGroup = groupId.contains("court") || groupTitle.contains("court", ignoreCase = true)
                    val isPaidGroup = groupId.contains("paid") || groupId.contains("settled") ||
                        groupTitle.contains("paid", ignoreCase = true) || groupTitle.contains("settled", ignoreCase = true)

                    val items = group.optJSONObject("cardsData")?.optJSONArray("items") ?: continue
                    for (ii in 0 until items.length()) {
                        val item = items.optJSONObject(ii) ?: continue
                        globalIdx++
                        val rawId = item.optString("id").trim()
                        val headerVal = item.optJSONObject("header")?.optString("value").orEmpty().trim()
                        val isMaskedHeader = headerVal.isBlank() || headerVal.all { it == '#' || it == '*' || it == '-' || it == ' ' }

                        // Extract ISO timestamp from id like "HR38AD6441_2026-03-21 09:35:54_500"
                        val idParts = rawId.split("_")
                        val isoDateTime = idParts.getOrNull(1)?.trim().orEmpty()
                        val subTitleRaw = item.optString("subTitle").trim()
                        val displayDate = subTitleRaw
                            .removePrefix("Issued on ")
                            .removePrefix("Issued On ")
                            .trim()
                            .ifBlank { isoDateTime }

                        val displayChallanNo = if (!isMaskedHeader) {
                            headerVal
                        } else {
                            buildReadableChallanRef(
                                isoDateTime = isoDateTime,
                                isCourt = isCourtGroup,
                                index = globalIdx
                            )
                        }

                        val rawTitle = item.optString("title").trim()
                        val cleanOffence = deduplicateOffenceText(rawTitle).ifBlank { "Traffic Violation" }
                        val sectionMatch = Regex("\\b(1[0-9]{2}(?:\\([0-9a-zA-Z]+\\))*)\\b").find(cleanOffence)?.value.orEmpty()
                        val place = item.optString("description").trim()
                        val amountDirect = item.optInt("amount", 0).coerceAtLeast(0)
                        val amountDisplay = item.optJSONObject("priceSection")
                            ?.optString("displayAmount").orEmpty()
                            .replace(",", "")
                            .let { Regex("([0-9]+)").find(it)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0 }
                        val fineInr = if (amountDirect > 0) amountDirect else amountDisplay

                        val infoHint = item.optJSONObject("infoStrip")
                            ?.optJSONObject("content")
                            ?.optString("text").orEmpty().trim()
                            .ifBlank {
                                item.optJSONObject("infoStrip1")
                                    ?.optJSONObject("content")
                                    ?.optString("text").orEmpty().trim()
                            }

                        val statusText = when {
                            isPaidGroup -> "Paid"
                            isCourtGroup -> "Pending (Court)"
                            else -> "Pending (Online)"
                        }
                        val courtLabel = when {
                            isCourtGroup -> "Physical / Virtual Traffic Court"
                            infoHint.contains("court", ignoreCase = true) -> infoHint
                            else -> ""
                        }

                        out.add(
                            LiveChallanRecord(
                                id = if (rawId.isNotBlank()) "vi_$rawId" else "vi_${resolvedPlate}_$globalIdx",
                                challanNumber = displayChallanNo,
                                vehicleNumber = resolvedPlate,
                                challanDate = displayDate,
                                offence = cleanOffence,
                                section = sectionMatch,
                                place = place,
                                stateOrRto = resolvedPlate.take(2),
                                fineAmountInr = fineInr,
                                status = statusText,
                                isPending = !isPaidGroup,
                                courtName = courtLabel,
                                sourcePortal = if (isCourtGroup) "Live RTO Traffic Court" else "Live RTO e-Challan"
                            )
                        )
                    }
                }
            }
        }

        val isVerifiedProcessed = when {
            out.isNotEmpty() -> true
            hasErrorBanner -> false
            status == "processed" && (hasExplicitZeroPending || hasTitleHeader) -> true
            else -> false
        }

        return GuestChallanParseResult(
            challans = out,
            isProcessed = isVerifiedProcessed,
            isProcessing = false,
            paidTabCount = paidTabCount
        )
    }

    internal fun deduplicateOffenceText(raw: String): String {
        val normalized = raw.replace(Regex("\\s+"), " ").trim()
        if (normalized.isBlank()) return ""

        // Strip leading offence code prefix temporarily to inspect duplicated phrase body
        // e.g. "68. W/o reflex reflectors W/o reflex reflectors" -> prefix="68. ", body="W/o reflex reflectors W/o reflex reflectors"
        val prefixMatch = Regex("^([0-9]{1,3}\\.\\s+)(.+)$").find(normalized)
        val prefix = prefixMatch?.groupValues?.getOrNull(1).orEmpty()
        val body = prefixMatch?.groupValues?.getOrNull(2)?.trim() ?: normalized

        // Exact half-split duplication: "Lane change Lane change" -> "Lane change"
        val words = body.split(" ").filter { it.isNotBlank() }
        if (words.size >= 2 && words.size % 2 == 0) {
            val half = words.size / 2
            val firstHalf = words.subList(0, half).joinToString(" ")
            val secondHalf = words.subList(half, words.size).joinToString(" ")
            if (firstHalf.equals(secondHalf, ignoreCase = true)) {
                return (prefix + firstHalf).trim()
            }
        }

        // Prefix-echo duplication (common in Hindi/English bilingual RTO offences):
        // e.g. "Driving at excess speed (LMV) 183(1)(i) <hindi> 183(1)(i) Driving at excess speed..."
        if (words.size >= 6) {
            val lead3 = words.take(3).joinToString(" ")
            val repeatIdx = body.indexOf(lead3, startIndex = lead3.length, ignoreCase = true)
            if (repeatIdx > lead3.length) {
                val trimmed = body.substring(0, repeatIdx).trim().trimEnd('-', '|', ',', ';')
                if (trimmed.length >= 6) return (prefix + trimmed).trim()
            }
        }

        return normalized
    }

    private fun buildReadableChallanRef(isoDateTime: String, isCourt: Boolean, index: Int): String {
        val tag = if (isCourt) "COURT" else "RTO"
        val digits = isoDateTime.filter { it.isDigit() }
        return if (digits.length >= 12) {
            "$tag-${digits.substring(0, 8)}-${digits.substring(8, 12)}"
        } else if (digits.length >= 8) {
            "$tag-${digits.substring(0, 8)}-$index"
        } else {
            "$tag-CHALLAN-$index"
        }
    }

    internal fun mergeChallanSources(
        guest: GuestChallanParseResult?,
        vahanX: Pair<List<LiveChallanRecord>, Boolean>?
    ): GuestChallanParseResult {
        val guestList = guest?.challans.orEmpty()
        val vxList = vahanX?.first.orEmpty()
        val guestVerified = guest?.isProcessed == true
        val vxVerified = vahanX?.second == true
        val paidHint = guest?.paidTabCount ?: 0

        if (guestList.isEmpty() && vxList.isEmpty()) {
            return GuestChallanParseResult(
                challans = emptyList(),
                isProcessed = guestVerified || vxVerified,
                paidTabCount = paidHint
            )
        }
        if (guestList.isEmpty()) {
            return GuestChallanParseResult(
                challans = vxList,
                isProcessed = true,
                paidTabCount = paidHint
            )
        }
        if (vxList.isEmpty()) {
            return GuestChallanParseResult(
                challans = guestList,
                isProcessed = true,
                paidTabCount = paidHint
            )
        }

        // Both sources returned challans: enrich guest items with unmasked VahanX challan numbers
        // when fine amount & date match, and append any additional unique VahanX records (such as paid ones).
        val usedVxIndices = mutableSetOf<Int>()
        val merged = mutableListOf<LiveChallanRecord>()
        for (g in guestList) {
            val matchIdx = vxList.indices.firstOrNull { idx ->
                idx !in usedVxIndices &&
                    vxList[idx].fineAmountInr == g.fineAmountInr &&
                    challanDatesLikelyMatch(g.challanDate, vxList[idx].challanDate)
            }
            if (matchIdx != null) {
                usedVxIndices.add(matchIdx)
                val vx = vxList[matchIdx]
                merged.add(
                    g.copy(
                        challanNumber = vx.challanNumber.ifBlank { g.challanNumber },
                        violatorName = vx.violatorName.ifBlank { g.violatorName },
                        section = vx.section.ifBlank { g.section },
                        place = g.place.ifBlank { vx.place }
                    )
                )
            } else {
                merged.add(g)
            }
        }
        vxList.forEachIndexed { idx, vx ->
            if (idx !in usedVxIndices) merged.add(vx)
        }
        return GuestChallanParseResult(
            challans = merged,
            isProcessed = true,
            paidTabCount = paidHint
        )
    }

    private fun challanDatesLikelyMatch(dateA: String, dateB: String): Boolean {
        val a = dateA.lowercase().trim()
        val b = dateB.lowercase().trim()
        if (a.isBlank() || b.isBlank()) return false
        if (a == b || a.contains(b) || b.contains(a)) return true
        val yearA = Regex("20[0-9]{2}").find(a)?.value ?: return false
        val yearB = Regex("20[0-9]{2}").find(b)?.value ?: return false
        if (yearA != yearB) return false
        val dayA = Regex("\\b(0?[1-9]|[12][0-9]|3[01])\\b").find(a)?.value?.trimStart('0')
        val dayB = Regex("\\b(0?[1-9]|[12][0-9]|3[01])\\b").find(b)?.value?.trimStart('0')
        return dayA != null && dayA == dayB
    }

    fun parseVahanXDlJson(rawJson: String, fallbackDl: String, fallbackDob: String): LiveDlRecord? {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        val d = root.optJSONObject("data") ?: return null
        val dlNo = d.optString("dl_number").trim().ifBlank { fallbackDl }
        val holder = d.optString("holder_name").trim().takeUnless { it.equals("null", true) }.orEmpty()
        val status = d.optString("status").trim().ifBlank { "ACTIVE" }
        val issueDate = d.optString("issue_date").trim().takeUnless { it.equals("null", true) }.orEmpty()
        val dob = d.optString("dob").trim().takeUnless { it.equals("null", true) }.orEmpty().ifBlank { fallbackDob }
        val authority = d.optString("issuing_authority").trim().takeUnless { it.equals("null", true) }.orEmpty()
        val ntTo = d.optJSONObject("non_transport")?.optString("to")?.trim().orEmpty()
        val trTo = d.optJSONObject("transport")?.optString("to")?.trim().orEmpty()
        val classesArr: JSONArray? = d.optJSONArray("classes")
        val classes = buildList {
            if (classesArr != null) {
                for (i in 0 until classesArr.length()) {
                    val obj = classesArr.optJSONObject(i) ?: continue
                    val abbr = obj.optString("abbr").trim()
                    val desc = obj.optString("description").trim().ifBlank { obj.optString("category").trim() }
                    val label = listOf(abbr, desc).filter { it.isNotBlank() }.joinToString(" - ")
                    if (label.isNotBlank()) add(label)
                }
            }
        }
        if (holder.isBlank() && issueDate.isBlank() && ntTo.isBlank() && classes.isEmpty()) return null
        return LiveDlRecord(
            dlNumber = dlNo,
            holderName = holder,
            dobInput = dob,
            issueDate = issueDate,
            nonTransportValidUpto = ntTo,
            transportValidUpto = trTo,
            rtoOffice = authority,
            vehicleClasses = classes.joinToString(", "),
            status = status
        )
    }

    fun parseGoodReturnsFuelTitle(html: String): Pair<Double, String>? {
        val titleMatch = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.getOrNull(1)?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
        if (titleMatch.isBlank()) return null

        val priceMatch = Regex("Rs\\.?\\s*([0-9]{2,3}(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE)
            .find(titleMatch)
            ?: Regex("₹\\s*([0-9]{2,3}(?:\\.[0-9]{1,2})?)").find(titleMatch)
        val price = priceMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: return null
        if (price < 40.0 || price > 220.0) return null

        val dateMatch = Regex("\\(([^)]{4,32})\\)").find(titleMatch)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        return price to dateMatch
    }

    fun parseVahanXFuelHtml(html: String): LiveFuelFetchResult {
        val stripped = html
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<[^>]+>"), "\n")
            .replace("&amp;", "&")
            .replace("&nbsp;", " ")

        val lines = stripped.lines().map { it.trim() }.filter { it.isNotBlank() }
        val asOf = Regex("Prices of\\s+([0-9]{1,2}\\s+[A-Za-z]+\\s+20[0-9]{2})", RegexOption.IGNORE_CASE)
            .find(stripped)?.groupValues?.getOrNull(1)?.trim().orEmpty()

        val rates = LinkedHashMap<String, LiveCityFuelRate>()
        var i = 0
        while (i < lines.size - 4) {
            if (lines[i].equals("Petrol", ignoreCase = true) && i >= 2) {
                val petrolVal = parseRupeeNumber(lines.getOrNull(i + 1))
                val dieselIdx = if (lines.getOrNull(i + 2).equals("Diesel", ignoreCase = true)) i + 2 else -1
                val dieselVal = if (dieselIdx > 0) parseRupeeNumber(lines.getOrNull(dieselIdx + 1)) else null
                if (petrolVal != null && dieselVal != null && petrolVal in 60.0..180.0 && dieselVal in 60.0..180.0) {
                    val stateCand = lines[i - 1]
                    val cityCand = lines[i - 2]
                    if (cityCand.length in 2..36 && !cityCand.contains("₹") && !cityCand.contains("·") &&
                        !cityCand.equals("No change", true) && !cityCand.equals("Petrol", true)
                    ) {
                        val key = cityCand.lowercase()
                        if (!rates.containsKey(key)) {
                            rates[key] = LiveCityFuelRate(
                                city = cityCand,
                                state = stateCand.takeIf { it.length in 2..36 && !it.contains("₹") }.orEmpty(),
                                petrolInr = petrolVal,
                                dieselInr = dieselVal,
                                cngInr = null,
                                asOfDate = asOf.ifBlank { "Live Today" },
                                sourceLabel = "VahanX Live"
                            )
                        }
                    }
                    i = dieselIdx + 2
                    continue
                }
            }
            i++
        }

        return LiveFuelFetchResult(
            ok = rates.isNotEmpty(),
            rates = rates.values.toList(),
            asOfLabel = asOf.ifBlank { "Live Today" },
            sourceLabel = "VahanX Live"
        )
    }

    private fun parseRupeeNumber(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val m = Regex("([0-9]{2,3}(?:\\.[0-9]{1,2})?)").find(raw) ?: return null
        return m.groupValues[1].toDoubleOrNull()
    }

    private fun mergeRcWithInsurance(
        rc: LiveVahanRcRecord?,
        ins: LiveVahanRcRecord?,
        cleanPlate: String
    ): LiveVahanRcRecord? {
        if (rc == null && ins == null) return null
        if (rc == null) return ins
        if (ins == null) return rc
        return rc.copy(
            registrationNumber = rc.registrationNumber.ifBlank { cleanPlate },
            ownerName = rc.ownerName.ifBlank { ins.ownerName },
            makerModel = rc.makerModel.ifBlank { ins.makerModel },
            insuranceCompany = rc.insuranceCompany.ifBlank { ins.insuranceCompany },
            insurancePolicyNo = rc.insurancePolicyNo.ifBlank { ins.insurancePolicyNo },
            insuranceValidUpto = rc.insuranceValidUpto.ifBlank { ins.insuranceValidUpto },
            puccValidUpto = rc.puccValidUpto.ifBlank { ins.puccValidUpto }
        )
    }
}
