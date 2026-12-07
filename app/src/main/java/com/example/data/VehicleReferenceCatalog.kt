package com.example.data

import kotlin.math.roundToInt

data class RtoOfficeRecord(
    val rtoCode: String,
    val stateCode: String,
    val stateName: String,
    val cityOrDistrict: String,
    val officeName: String
)

data class TrafficPenaltyItem(
    val id: String,
    val offence: String,
    val section: String,
    val penalty: String,
    val category: String,
    val legalTip: String
)

data class DrivingExamQuestion(
    val id: Int,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

enum class RoadSignCategory(val label: String) {
    MANDATORY("Mandatory"),
    CAUTIONARY("Cautionary"),
    INFORMATORY("Informatory")
}

data class RoadSignItem(
    val id: String,
    val title: String,
    val category: RoadSignCategory,
    val symbolText: String,
    val description: String
)

data class InsuranceGuideType(
    val type: InsurancePolicyType,
    val headline: String,
    val badge: String,
    val covers: List<String>,
    val doesNotCover: String,
    val legalNote: String
)

data class ResaleEstimateResult(
    val lowPriceInr: Int,
    val highPriceInr: Int,
    val fairPriceInr: Int,
    val depreciationPercent: Int,
    val notes: String
)

object VehicleReferenceCatalog {

    val indianStateCodeMap: Map<String, String> = mapOf(
        "AN" to "Andaman & Nicobar Islands",
        "AP" to "Andhra Pradesh",
        "AR" to "Arunachal Pradesh",
        "AS" to "Assam",
        "BR" to "Bihar",
        "CG" to "Chhattisgarh",
        "CH" to "Chandigarh",
        "DD" to "Dadra & Nagar Haveli and Daman & Diu",
        "DL" to "Delhi (NCT)",
        "GA" to "Goa",
        "GJ" to "Gujarat",
        "HP" to "Himachal Pradesh",
        "HR" to "Haryana",
        "JH" to "Jharkhand",
        "JK" to "Jammu & Kashmir",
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
        "TN" to "Tamil Nadu",
        "TR" to "Tripura",
        "TS" to "Telangana",
        "TG" to "Telangana",
        "UK" to "Uttarakhand",
        "UA" to "Uttarakhand",
        "UP" to "Uttar Pradesh",
        "WB" to "West Bengal"
    )

    val rtoDirectory: List<RtoOfficeRecord> = listOf(
        // Haryana
        RtoOfficeRecord("HR30", "HR", "Haryana", "Palwal", "RTA Palwal, Haryana"),
        RtoOfficeRecord("HR50", "HR", "Haryana", "Hodal (Palwal)", "SDM / RTA Hodal, Palwal"),
        RtoOfficeRecord("HR51", "HR", "Haryana", "Faridabad", "RTA Faridabad, Sector 12"),
        RtoOfficeRecord("HR29", "HR", "Haryana", "Ballabgarh", "SDM / RTA Ballabgarh, Faridabad"),
        RtoOfficeRecord("HR26", "HR", "Haryana", "Gurugram", "RTA Gurugram (North), Mini Secretariat"),
        RtoOfficeRecord("HR55", "HR", "Haryana", "Gurugram", "RTA Gurugram (Commercial)"),
        RtoOfficeRecord("HR72", "HR", "Haryana", "Gurugram (South)", "SDM / RTA Gurugram South"),
        RtoOfficeRecord("HR01", "HR", "Haryana", "Ambala", "RTA Ambala City"),
        RtoOfficeRecord("HR03", "HR", "Haryana", "Panchkula", "RTA Panchkula, Sector 1"),
        RtoOfficeRecord("HR05", "HR", "Haryana", "Karnal", "RTA Karnal"),
        RtoOfficeRecord("HR06", "HR", "Haryana", "Panipat", "RTA Panipat"),
        RtoOfficeRecord("HR07", "HR", "Haryana", "Kurukshetra", "RTA Kurukshetra (Thanesar)"),
        RtoOfficeRecord("HR10", "HR", "Haryana", "Sonipat", "RTA Sonipat"),
        RtoOfficeRecord("HR12", "HR", "Haryana", "Rohtak", "RTA Rohtak"),
        RtoOfficeRecord("HR13", "HR", "Haryana", "Bahadurgarh", "SDM / RTA Bahadurgarh"),
        RtoOfficeRecord("HR14", "HR", "Haryana", "Jhajjar", "RTA Jhajjar"),
        RtoOfficeRecord("HR16", "HR", "Haryana", "Bhiwani", "RTA Bhiwani"),
        RtoOfficeRecord("HR20", "HR", "Haryana", "Hisar", "RTA Hisar"),
        RtoOfficeRecord("HR24", "HR", "Haryana", "Sirsa", "RTA Sirsa"),
        RtoOfficeRecord("HR27", "HR", "Haryana", "Nuh (Mewat)", "RTA Nuh"),
        RtoOfficeRecord("HR36", "HR", "Haryana", "Rewari", "RTA Rewari"),
        // Delhi
        RtoOfficeRecord("DL01", "DL", "Delhi (NCT)", "North Delhi", "Mall Road Transport Authority, Delhi"),
        RtoOfficeRecord("DL02", "DL", "Delhi (NCT)", "New Delhi", "Tilak Marg Transport Authority"),
        RtoOfficeRecord("DL03", "DL", "Delhi (NCT)", "South Delhi", "Sheikh Sarai Transport Authority"),
        RtoOfficeRecord("DL04", "DL", "Delhi (NCT)", "West Delhi", "Janakpuri Transport Authority"),
        RtoOfficeRecord("DL05", "DL", "Delhi (NCT)", "North East Delhi", "Loni Road Transport Authority"),
        RtoOfficeRecord("DL06", "DL", "Delhi (NCT)", "Central Delhi", "Sarai Kale Khan Transport Authority"),
        RtoOfficeRecord("DL07", "DL", "Delhi (NCT)", "East Delhi", "Mayur Vihar Transport Authority"),
        RtoOfficeRecord("DL08", "DL", "Delhi (NCT)", "North West Delhi", "Wazirpur Transport Authority"),
        RtoOfficeRecord("DL09", "DL", "Delhi (NCT)", "South West Delhi", "Dwarka / Palam Transport Authority"),
        RtoOfficeRecord("DL10", "DL", "Delhi (NCT)", "West Delhi II", "Raja Garden Transport Authority"),
        RtoOfficeRecord("DL11", "DL", "Delhi (NCT)", "Rohini", "Rohini Sector 18 Transport Authority"),
        RtoOfficeRecord("DL12", "DL", "Delhi (NCT)", "Vasant Vihar", "Vasant Vihar Transport Authority"),
        RtoOfficeRecord("DL13", "DL", "Delhi (NCT)", "Surajmal Vihar", "Surajmal Vihar Transport Authority"),
        // Uttar Pradesh
        RtoOfficeRecord("UP14", "UP", "Uttar Pradesh", "Ghaziabad", "ARTO Ghaziabad"),
        RtoOfficeRecord("UP16", "UP", "Uttar Pradesh", "Noida", "ARTO Gautam Buddha Nagar (Noida)"),
        RtoOfficeRecord("UP15", "UP", "Uttar Pradesh", "Meerut", "RTO Meerut"),
        RtoOfficeRecord("UP32", "UP", "Uttar Pradesh", "Lucknow", "RTO Lucknow (Transport Nagar)"),
        RtoOfficeRecord("UP65", "UP", "Uttar Pradesh", "Varanasi", "RTO Varanasi"),
        RtoOfficeRecord("UP70", "UP", "Uttar Pradesh", "Prayagraj", "RTO Prayagraj"),
        RtoOfficeRecord("UP78", "UP", "Uttar Pradesh", "Kanpur", "RTO Kanpur Nagar"),
        RtoOfficeRecord("UP80", "UP", "Uttar Pradesh", "Agra", "RTO Agra"),
        RtoOfficeRecord("UP85", "UP", "Uttar Pradesh", "Mathura", "ARTO Mathura"),
        // Maharashtra
        RtoOfficeRecord("MH01", "MH", "Maharashtra", "Mumbai (Central)", "RTO Mumbai Central (Tardeo)"),
        RtoOfficeRecord("MH02", "MH", "Maharashtra", "Mumbai (West)", "RTO Mumbai West (Andheri)"),
        RtoOfficeRecord("MH03", "MH", "Maharashtra", "Mumbai (East)", "RTO Mumbai East (Wadala)"),
        RtoOfficeRecord("MH04", "MH", "Maharashtra", "Thane", "RTO Thane"),
        RtoOfficeRecord("MH12", "MH", "Maharashtra", "Pune", "RTO Pune (Sangamwadi)"),
        RtoOfficeRecord("MH14", "MH", "Maharashtra", "Pimpri-Chinchwad", "RTO Pimpri-Chinchwad"),
        RtoOfficeRecord("MH31", "MH", "Maharashtra", "Nagpur", "RTO Nagpur City"),
        RtoOfficeRecord("MH43", "MH", "Maharashtra", "Navi Mumbai", "RTO Vashi, Navi Mumbai"),
        // Karnataka
        RtoOfficeRecord("KA01", "KA", "Karnataka", "Bengaluru Central", "RTO Koramangala, Bengaluru"),
        RtoOfficeRecord("KA02", "KA", "Karnataka", "Bengaluru West", "RTO Rajajinagar, Bengaluru"),
        RtoOfficeRecord("KA03", "KA", "Karnataka", "Bengaluru East", "RTO Indiranagar, Bengaluru"),
        RtoOfficeRecord("KA04", "KA", "Karnataka", "Bengaluru North", "RTO Yeshwanthpur, Bengaluru"),
        RtoOfficeRecord("KA05", "KA", "Karnataka", "Bengaluru South", "RTO Jayanagar, Bengaluru"),
        RtoOfficeRecord("KA51", "KA", "Karnataka", "Electronic City", "RTO Electronic City, Bengaluru"),
        RtoOfficeRecord("KA53", "KA", "Karnataka", "K.R. Puram", "RTO Krishnarajapuram, Bengaluru"),
        RtoOfficeRecord("KA09", "KA", "Karnataka", "Mysuru", "RTO Mysuru West"),
        // Rajasthan
        RtoOfficeRecord("RJ14", "RJ", "Rajasthan", "Jaipur", "RTO Jaipur (Jhalana Doongri)"),
        RtoOfficeRecord("RJ02", "RJ", "Rajasthan", "Alwar", "DTO Alwar"),
        RtoOfficeRecord("RJ05", "RJ", "Rajasthan", "Bharatpur", "DTO Bharatpur"),
        RtoOfficeRecord("RJ19", "RJ", "Rajasthan", "Jodhpur", "RTO Jodhpur"),
        RtoOfficeRecord("RJ20", "RJ", "Rajasthan", "Kota", "RTO Kota"),
        RtoOfficeRecord("RJ27", "RJ", "Rajasthan", "Udaipur", "RTO Udaipur"),
        // Gujarat
        RtoOfficeRecord("GJ01", "GJ", "Gujarat", "Ahmedabad", "RTO Ahmedabad (Subhash Bridge)"),
        RtoOfficeRecord("GJ03", "GJ", "Gujarat", "Rajkot", "RTO Rajkot"),
        RtoOfficeRecord("GJ05", "GJ", "Gujarat", "Surat", "RTO Surat (Pal)"),
        RtoOfficeRecord("GJ06", "GJ", "Gujarat", "Vadodara", "RTO Vadodara"),
        // Tamil Nadu
        RtoOfficeRecord("TN01", "TN", "Tamil Nadu", "Chennai Central", "RTO Chennai Central (Ayanavaram)"),
        RtoOfficeRecord("TN07", "TN", "Tamil Nadu", "Chennai South", "RTO Thiruvanmiyur, Chennai"),
        RtoOfficeRecord("TN09", "TN", "Tamil Nadu", "Chennai West", "RTO K.K. Nagar, Chennai"),
        RtoOfficeRecord("TN37", "TN", "Tamil Nadu", "Coimbatore", "RTO Coimbatore South"),
        // Telangana & Andhra Pradesh
        RtoOfficeRecord("TS07", "TS", "Telangana", "Rangareddy", "RTA Kondapur, Hyderabad"),
        RtoOfficeRecord("TS09", "TS", "Telangana", "Hyderabad Central", "RTA Khairatabad, Hyderabad"),
        RtoOfficeRecord("TG09", "TG", "Telangana", "Hyderabad Central", "RTA Khairatabad, Hyderabad"),
        RtoOfficeRecord("AP39", "AP", "Andhra Pradesh", "Visakhapatnam", "RTA Visakhapatnam"),
        // West Bengal, Punjab, Chandigarh, Kerala, MP, Bihar, Uttarakhand
        RtoOfficeRecord("WB02", "WB", "West Bengal", "Kolkata", "PVD Beltala, Kolkata"),
        RtoOfficeRecord("WB06", "WB", "West Bengal", "Kolkata", "PVD Kolkata (Private Four-Wheelers)"),
        RtoOfficeRecord("PB02", "PB", "Punjab", "Amritsar", "RTA Amritsar"),
        RtoOfficeRecord("PB10", "PB", "Punjab", "Ludhiana", "RTA Ludhiana"),
        RtoOfficeRecord("PB65", "PB", "Punjab", "Mohali", "RTA SAS Nagar (Mohali)"),
        RtoOfficeRecord("CH01", "CH", "Chandigarh", "Chandigarh", "RLA Sector 17, Chandigarh"),
        RtoOfficeRecord("KL01", "KL", "Kerala", "Thiruvananthapuram", "RTO Thiruvananthapuram"),
        RtoOfficeRecord("KL07", "KL", "Kerala", "Ernakulam (Kochi)", "RTO Ernakulam"),
        RtoOfficeRecord("MP04", "MP", "Madhya Pradesh", "Bhopal", "RTO Bhopal"),
        RtoOfficeRecord("MP09", "MP", "Madhya Pradesh", "Indore", "RTO Indore"),
        RtoOfficeRecord("BR01", "BR", "Bihar", "Patna", "DTO Patna"),
        RtoOfficeRecord("UK07", "UK", "Uttarakhand", "Dehradun", "RTO Dehradun"),
        RtoOfficeRecord("HP01", "HP", "Himachal Pradesh", "Shimla", "RTO Shimla"),
        RtoOfficeRecord("OD02", "OD", "Odisha", "Bhubaneswar", "RTO Bhubaneswar"),
        RtoOfficeRecord("AS01", "AS", "Assam", "Guwahati", "DTO Kamrup (Metro), Guwahati"),
        RtoOfficeRecord("GA01", "GA", "Goa", "Panaji", "RTO Panaji, North Goa"),
        RtoOfficeRecord("JH01", "JH", "Jharkhand", "Ranchi", "DTO Ranchi"),
        RtoOfficeRecord("CG04", "CG", "Chhattisgarh", "Raipur", "RTO Raipur"),
        RtoOfficeRecord("JK02", "JK", "Jammu & Kashmir", "Jammu", "RTO Jammu")
    )

    val popularCities: List<String> = listOf(
        "Palwal", "Faridabad", "Gurugram", "New Delhi", "Noida", "Ghaziabad",
        "Jaipur", "Mumbai", "Pune", "Bengaluru", "Hyderabad", "Chennai",
        "Kolkata", "Chandigarh", "Lucknow", "Ahmedabad", "Indore", "Patna"
    )

    fun decodeIndianPlate(rawPlate: String): DecodedIndianPlate {
        val clean = normalizeIndianPlate(rawPlate)
        if (clean.isBlank()) {
            return DecodedIndianPlate(
                normalizedPlate = "",
                formattedPlate = "",
                isValid = false,
                validationNote = "Enter an Indian vehicle registration number (e.g. HR30AB1234 or 24BH1234AA)."
            )
        }
        val bhMatch = Regex("^([0-9]{2})(BH)([0-9]{4})([A-Z]{1,2})$").matchEntire(clean)
        if (bhMatch != null) {
            val year = "20${bhMatch.groupValues[1]}"
            return DecodedIndianPlate(
                normalizedPlate = clean,
                formattedPlate = formatIndianPlate(clean),
                isValid = true,
                isBharatSeries = true,
                stateCode = "BH",
                stateName = "All-India Bharat Series (MoRTH)",
                rtoCode = "BH-$year",
                rtoOfficeName = "Bharat Series National Registration ($year)",
                cityOrDistrict = "Pan-India Transferable",
                validationNote = "Valid Bharat (BH) Series registration plate."
            )
        }

        val stdMatch = Regex("^([A-Z]{2})([0-9]{1,2})([A-Z]{0,3})([0-9]{1,4})$").matchEntire(clean)
        if (stdMatch == null) {
            return DecodedIndianPlate(
                normalizedPlate = clean,
                formattedPlate = clean,
                isValid = false,
                validationNote = "Invalid format. Use State + RTO + Series + Number (e.g. HR 30 AB 1234)."
            )
        }

        val stCode = stdMatch.groupValues[1]
        val rtoNum = stdMatch.groupValues[2].padStart(2, '0')
        val rtoCode = "$stCode$rtoNum"
        val stateName = indianStateCodeMap[stCode]
        if (stateName == null) {
            return DecodedIndianPlate(
                normalizedPlate = clean,
                formattedPlate = formatIndianPlate(clean),
                isValid = false,
                stateCode = stCode,
                rtoCode = rtoCode,
                validationNote = "Unrecognized Indian state prefix '$stCode'."
            )
        }

        val exactRto = rtoDirectory.firstOrNull { it.rtoCode.equals(rtoCode, ignoreCase = true) }
        return DecodedIndianPlate(
            normalizedPlate = clean,
            formattedPlate = formatIndianPlate(clean),
            isValid = true,
            stateCode = stCode,
            stateName = stateName,
            rtoCode = rtoCode,
            rtoOfficeName = exactRto?.officeName ?: "Regional Transport Office $rtoCode, $stateName",
            cityOrDistrict = exactRto?.cityOrDistrict ?: "$stateName ($rtoCode)",
            validationNote = "Valid Indian HSRP registration format."
        )
    }

    fun searchRtoDirectory(query: String): List<RtoOfficeRecord> {
        val q = query.trim().lowercase().replace("-", "").replace(" ", "")
        if (q.isBlank()) return rtoDirectory
        return rtoDirectory.filter { rto ->
            rto.rtoCode.lowercase().contains(q) ||
                rto.cityOrDistrict.lowercase().replace(" ", "").contains(q) ||
                rto.stateName.lowercase().replace(" ", "").contains(q) ||
                rto.officeName.lowercase().contains(query.trim().lowercase())
        }
    }

    val trafficPenalties: List<TrafficPenaltyItem> = listOf(
        TrafficPenaltyItem(
            id = "helmet",
            offence = "Riding Two-Wheeler Without Helmet",
            section = "MV Act Sec. 194D",
            penalty = "₹1,000 + 3 months DL disqualification",
            category = "Two-Wheeler",
            legalTip = "Applies to both rider and pillion (above 4 years) with ISI-marked helmet."
        ),
        TrafficPenaltyItem(
            id = "seatbelt",
            offence = "Driving Without Seat Belt",
            section = "MV Act Sec. 194B",
            penalty = "₹1,000",
            category = "Car & Safety",
            legalTip = "Mandatory for driver and front-seat passenger (and rear passengers where fitted)."
        ),
        TrafficPenaltyItem(
            id = "no_insurance",
            offence = "Driving Without Valid Motor Insurance",
            section = "MV Act Sec. 196 (r/w Sec. 146)",
            penalty = "₹2,000 (1st) / ₹4,000 (repeat) or 3 months jail",
            category = "Documents",
            legalTip = "Minimum Third-Party liability policy is legally mandatory on all public roads."
        ),
        TrafficPenaltyItem(
            id = "no_pucc",
            offence = "Driving Without Valid PUCC Certificate",
            section = "MV Act Sec. 190(2)",
            penalty = "Up to ₹10,000 + 3 months DL suspension",
            category = "Documents",
            legalTip = "Carry digital PUCC in DigiLocker/mParivahan; renew every 6–12 months."
        ),
        TrafficPenaltyItem(
            id = "no_dl",
            offence = "Driving Without a Valid Driving Licence",
            section = "MV Act Sec. 181",
            penalty = "₹5,000",
            category = "Documents",
            legalTip = "DigiLocker and mParivahan electronic DLs are legally valid under Rule 139 CMVR."
        ),
        TrafficPenaltyItem(
            id = "overspeed",
            offence = "Over-Speeding (LMV / Two-Wheeler)",
            section = "MV Act Sec. 183",
            penalty = "₹1,000 – ₹2,000 (LMV) / ₹2,000 – ₹4,000 (Medium/Heavy)",
            category = "Driving Behaviour",
            legalTip = "Automated speed-camera challans can be verified on Parivahan eChallan or Virtual Court."
        ),
        TrafficPenaltyItem(
            id = "red_light",
            offence = "Jumping Red Light / Dangerous Driving",
            section = "MV Act Sec. 184",
            penalty = "₹1,000 – ₹5,000 (1st) / up to ₹10,000 (repeat)",
            category = "Driving Behaviour",
            legalTip = "Using a handheld mobile phone while driving is also penalized under Sec. 184."
        ),
        TrafficPenaltyItem(
            id = "drunk_driving",
            offence = "Drunken Driving (BAC > 30mg/100ml)",
            section = "MV Act Sec. 185",
            penalty = "₹10,000 and/or 6 months jail (1st); ₹15,000 (repeat)",
            category = "Driving Behaviour",
            legalTip = "Non-compoundable on spot; typically sent directly to Magistrate / Traffic Court."
        ),
        TrafficPenaltyItem(
            id = "triple_riding",
            offence = "Triple Riding on Two-Wheeler",
            section = "MV Act Sec. 194C",
            penalty = "₹1,000 + 3 months DL disqualification",
            category = "Two-Wheeler",
            legalTip = "Carrying more than one pillion rider violates safety rules under Sec. 128."
        ),
        TrafficPenaltyItem(
            id = "no_rc",
            offence = "Driving Unregistered Vehicle / Invalid RC",
            section = "MV Act Sec. 192",
            penalty = "₹2,000 – ₹5,000 (1st) / ₹5,000 – ₹10,000 (repeat)",
            category = "Documents",
            legalTip = "Expired 15-year private RC requires fitness renewal or re-registration at RTO."
        ),
        TrafficPenaltyItem(
            id = "emergency_vehicle",
            offence = "Not Giving Way to Ambulance / Emergency Vehicle",
            section = "MV Act Sec. 194E",
            penalty = "₹10,000 and/or up to 6 months jail",
            category = "Driving Behaviour",
            legalTip = "Always pull over safely to the left when hearing an ambulance or fire brigade siren."
        ),
        TrafficPenaltyItem(
            id = "juvenile",
            offence = "Juvenile Driving (Underage Driver)",
            section = "MV Act Sec. 199A",
            penalty = "₹25,000 + 3 years jail for guardian/owner + RC cancelled 12 months",
            category = "Car & Safety",
            legalTip = "Vehicle owner/guardian is held legally liable and juvenile becomes ineligible for DL until age 25."
        ),
        TrafficPenaltyItem(
            id = "hsrp",
            offence = "Non-Standard / Fancy Number Plate (No HSRP)",
            section = "CMVR Rule 50 / MV Act Sec. 177 & 192",
            penalty = "₹500 – ₹5,000 (varies by state notification)",
            category = "Documents",
            legalTip = "High Security Registration Plates (HSRP) and colour-coded fuel stickers are mandatory in NCR & many states."
        ),
        TrafficPenaltyItem(
            id = "tinted_glass",
            offence = "Illegal Dark Tinted Glass / Black Film",
            section = "CMVR Rule 100 / Supreme Court Order",
            penalty = "₹500 – ₹1,000 + mandatory film removal",
            category = "Car & Safety",
            legalTip = "Front/rear windscreens must have ≥70% VLT; side windows ≥50% VLT (no aftermarket black films)."
        )
    )

    val drivingExamQuestions: List<DrivingExamQuestion> = listOf(
        DrivingExamQuestion(
            id = 1,
            question = "Near a pedestrian crossing, when pedestrians are waiting to cross the road, what should you do?",
            options = listOf(
                "Sound horn and proceed quickly",
                "Slow down, sound horn, and pass",
                "Stop the vehicle and wait until pedestrians cross",
                "Flash headlights and keep moving"
            ),
            correctIndex = 2,
            explanation = "Under Indian Rules of the Road Regulations, pedestrians always have the right of way at zebra crossings."
        ),
        DrivingExamQuestion(
            id = 2,
            question = "What does a triangular road sign with a red border signify?",
            options = listOf(
                "Mandatory order",
                "Cautionary / Warning sign",
                "Informatory sign",
                "No parking zone"
            ),
            correctIndex = 1,
            explanation = "Triangular signs with red borders are Cautionary (Warning) signs alerting drivers to hazards ahead."
        ),
        DrivingExamQuestion(
            id = 3,
            question = "On a road designated as 'One Way', which action is strictly prohibited?",
            options = listOf(
                "Overtaking from the right",
                "Driving in reverse gear",
                "Stopping at a red light",
                "Using indicators"
            ),
            correctIndex = 1,
            explanation = "Driving in reverse gear on a one-way street is illegal and hazardous."
        ),
        DrivingExamQuestion(
            id = 4,
            question = "You can overtake a vehicle in front of you from which side on Indian roads?",
            options = listOf(
                "Through the right side of that vehicle",
                "Through the left side always",
                "Through the shoulder/footpath",
                "On a blind bend"
            ),
            correctIndex = 0,
            explanation = "In India (left-hand traffic), overtaking is permitted from the right side—except when the vehicle ahead signals and moves right to turn right."
        ),
        DrivingExamQuestion(
            id = 5,
            question = "What is the minimum age to obtain a permanent Driving Licence for a motor vehicle with gear (LMV / Motorcycle)?",
            options = listOf("16 years", "18 years", "20 years", "21 years"),
            correctIndex = 1,
            explanation = "Minimum age is 18 years for geared private vehicles (16 years only for gearless two-wheelers up to 50cc; 20 years for transport vehicles)."
        ),
        DrivingExamQuestion(
            id = 6,
            question = "Which documents must a driver produce on demand by a uniformed police officer (physical or DigiLocker/mParivahan)?",
            options = listOf(
                "Only Driving Licence",
                "Driving Licence, RC, Insurance Certificate, and PUCC",
                "Aadhaar Card and PAN Card",
                "Vehicle purchase invoice only"
            ),
            correctIndex = 1,
            explanation = "Under MV Act Section 130 & Rule 139 CMVR, DL, RC, Insurance, and PUCC must be produced (electronic copies in DigiLocker/mParivahan are valid)."
        ),
        DrivingExamQuestion(
            id = 7,
            question = "What does a flashing amber/yellow traffic signal indicate?",
            options = listOf(
                "Stop immediately and turn off engine",
                "Speed up to clear the intersection",
                "Slow down and proceed with caution",
                "Road is closed ahead"
            ),
            correctIndex = 2,
            explanation = "A flashing amber light warns drivers to reduce speed, check cross-traffic, and proceed cautiously."
        ),
        DrivingExamQuestion(
            id = 8,
            question = "How long is a Learner's Licence (LL) valid in India?",
            options = listOf("30 days", "3 months", "6 months", "1 year"),
            correctIndex = 2,
            explanation = "A Learner's Licence is valid for 6 months. You can apply for a permanent DL after holding it for at least 30 days."
        ),
        DrivingExamQuestion(
            id = 9,
            question = "What is the legal Blood Alcohol Concentration (BAC) limit under Section 185 of the Motor Vehicles Act?",
            options = listOf(
                "30 mg per 100 ml of blood",
                "80 mg per 100 ml of blood",
                "100 mg per 100 ml of blood",
                "50 mg per 100 ml of blood"
            ),
            correctIndex = 0,
            explanation = "Exceeding 30 mg of alcohol per 100 ml of blood is a punishable drunken driving offence under MV Act Sec. 185."
        ),
        DrivingExamQuestion(
            id = 10,
            question = "What does a circular road sign with a red border and diagonal red slash indicate?",
            options = listOf(
                "Hospital ahead",
                "Prohibitory / Mandatory restriction (No entry, No U-turn, etc.)",
                "Fuel station nearby",
                "School zone warning"
            ),
            correctIndex = 1,
            explanation = "Circular signs are Mandatory/Regulatory; a red border with slash indicates a strict prohibition."
        ),
        DrivingExamQuestion(
            id = 11,
            question = "When approaching a roundabout/rotary intersection, who has the right of way?",
            options = listOf(
                "Traffic entering from the left",
                "Traffic already inside the roundabout coming from your right",
                "The largest commercial vehicle",
                "Whoever honks first"
            ),
            correctIndex = 1,
            explanation = "Give way to traffic already circulating in the roundabout approaching from your right."
        ),
        DrivingExamQuestion(
            id = 12,
            question = "What must be displayed on the front and rear of a vehicle driven by a Learner's Licence holder?",
            options = listOf(
                "A green triangle",
                "Letter 'L' in red on a white background",
                "Flashing hazard lights",
                "Nothing is required"
            ),
            correctIndex = 1,
            explanation = "A bold red 'L' on white background must be clearly displayed on front and back, accompanied by a permanent DL holder."
        ),
        DrivingExamQuestion(
            id = 13,
            question = "What does a continuous solid white/yellow center line on a highway mean?",
            options = listOf(
                "Overtaking allowed freely",
                "Do not cross the line to overtake",
                "Parking allowed on the right",
                "Speed limit is 100 km/h"
            ),
            correctIndex = 1,
            explanation = "A solid continuous center line prohibits crossing over into the opposing lane for overtaking."
        ),
        DrivingExamQuestion(
            id = 14,
            question = "Which type of motor insurance is legally mandatory to drive on Indian public roads?",
            options = listOf(
                "Zero Depreciation Add-on",
                "Own Damage Cover only",
                "Third-Party Liability Insurance (Sec. 146 MV Act)",
                "Roadside Assistance cover"
            ),
            correctIndex = 2,
            explanation = "Under Section 146 of the Motor Vehicles Act, at least Third-Party insurance is compulsory for every vehicle."
        ),
        DrivingExamQuestion(
            id = 15,
            question = "When driving at night with oncoming traffic ahead, which headlight beam should you use?",
            options = listOf(
                "High beam",
                "Low / Dipped beam",
                "Turn off headlights completely",
                "Hazard blinkers"
            ),
            correctIndex = 1,
            explanation = "Always switch to low (dipped) beam when facing oncoming vehicles or following closely to prevent blinding other drivers."
        )
    )

    val roadSigns: List<RoadSignItem> = listOf(
        RoadSignItem("stop", "STOP", RoadSignCategory.MANDATORY, "STOP", "Come to a complete halt before the stop line and proceed only when safe."),
        RoadSignItem("give_way", "Give Way", RoadSignCategory.MANDATORY, "▽", "Yield right of way to traffic on the main road or roundabout."),
        RoadSignItem("no_entry", "No Entry", RoadSignCategory.MANDATORY, "⊘", "Entry of all vehicles is strictly prohibited beyond this point."),
        RoadSignItem("no_parking", "No Parking", RoadSignCategory.MANDATORY, "P̸", "Parking is forbidden; brief stopping to drop passengers may be allowed."),
        RoadSignItem("no_uturn", "No U-Turn", RoadSignCategory.MANDATORY, "↶̸", "Making a U-turn at this junction or median break is illegal."),
        RoadSignItem("speed_50", "Speed Limit 50", RoadSignCategory.MANDATORY, "50", "Maximum legal speed limit is 50 km/h on this stretch."),
        RoadSignItem("horn_prohibited", "No Horn Zone", RoadSignCategory.MANDATORY, "🔇", "Silent zone near hospitals, courts, or schools—honking prohibited."),
        RoadSignItem("pedestrian", "Pedestrian Crossing", RoadSignCategory.CAUTIONARY, "🚶", "Zebra crossing ahead—slow down and yield to pedestrians."),
        RoadSignItem("school_ahead", "School Ahead", RoadSignCategory.CAUTIONARY, "🎒", "School zone ahead—reduce speed below 25 km/h and watch for children."),
        RoadSignItem("narrow_bridge", "Narrow Bridge", RoadSignCategory.CAUTIONARY, ")(", "Roadway narrows ahead at a bridge; yield if oncoming traffic is wider."),
        RoadSignItem("sharp_curve", "Right Hairpin Bend", RoadSignCategory.CAUTIONARY, "↱", "Sharp turn ahead—slow down before entering and avoid overtaking."),
        RoadSignItem("speed_breaker", "Hump / Speed Breaker", RoadSignCategory.CAUTIONARY, "◠", "Speed breaker or rough road hump ahead—reduce speed gently."),
        RoadSignItem("hospital", "Hospital Nearby", RoadSignCategory.INFORMATORY, "H+", "Hospital or medical aid facility available ahead; maintain silence."),
        RoadSignItem("fuel_pump", "Petrol / CNG Pump", RoadSignCategory.INFORMATORY, "⛽", "Fuel station located nearby along the route."),
        RoadSignItem("parking_both", "Authorized Parking", RoadSignCategory.INFORMATORY, "P", "Designated public parking zone for vehicles."),
        RoadSignItem("first_aid", "First Aid Post", RoadSignCategory.INFORMATORY, "✚", "Highway emergency first-aid station available ahead.")
    )

    val insuranceGuideTypes: List<InsuranceGuideType> = listOf(
        InsuranceGuideType(
            type = InsurancePolicyType.COMPREHENSIVE,
            headline = "Comprehensive Insurance",
            badge = "Best All-Round Protection",
            covers = listOf(
                "Third-party injury, death & property liability (MV Act compliant)",
                "Own-vehicle damage from accidents, fire, theft, flood & natural calamities",
                "Optional Zero-Dep, Engine Protect, RSA & Return-to-Invoice add-ons"
            ),
            doesNotCover = "Drunk driving, driving without valid DL, regular wear & tear, or expired policy claims.",
            legalNote = "Recommended for cars & two-wheelers under 7–10 years old to protect vehicle IDV."
        ),
        InsuranceGuideType(
            type = InsurancePolicyType.THIRD_PARTY,
            headline = "Third-Party Liability Only",
            badge = "Legally Mandatory (MV Act Sec. 146)",
            covers = listOf(
                "Unlimited court-awarded compensation for third-party bodily injury or death",
                "Third-party property damage up to ₹7.5 lakh (cars) / ₹1 lakh (bikes)",
                "Protects you from ₹2,000–₹4,000 MV Act Sec. 196 challans"
            ),
            doesNotCover = "Any repair or theft damage to your own vehicle.",
            legalNote = "IRDAI-regulated fixed annual tariff; compulsory for every vehicle on Indian roads."
        ),
        InsuranceGuideType(
            type = InsurancePolicyType.OWN_DAMAGE,
            headline = "Standalone Own Damage (OD)",
            badge = "Add-On Over Existing TP Cover",
            covers = listOf(
                "Accidental collision, fire, explosion, theft & weather damage to your own vehicle",
                "Lets you renew OD annually while holding a 3-year/5-year new-vehicle TP policy"
            ),
            doesNotCover = "Third-party liabilities—must be paired with an active Third-Party policy.",
            legalNote = "Ideal for 2nd–5th year renewal on vehicles purchased with multi-year bundled TP cover."
        )
    )

    fun estimateResaleValue(
        vehicleType: VehicleType,
        exShowroomPriceInr: Int,
        ageYears: Int,
        odometerKm: Int,
        conditionTier: Int // 0 = Fair, 1 = Good, 2 = Excellent
    ): ResaleEstimateResult {
        val basePrice = exShowroomPriceInr.coerceIn(30_000, 50_000_000)
        val years = ageYears.coerceIn(0, 20)
        // Standard Indian market / IRDAI-inspired depreciation curve
        val ageRetention = when {
            years == 0 -> 0.86
            years == 1 -> 0.78
            years == 2 -> 0.69
            years == 3 -> 0.60
            years == 4 -> 0.52
            years == 5 -> 0.45
            years <= 7 -> 0.45 - (years - 5) * 0.045
            years <= 10 -> 0.36 - (years - 7) * 0.04
            years <= 15 -> 0.24 - (years - 10) * 0.024
            else -> 0.10
        }.coerceIn(0.08, 0.90)

        val expectedKmPerYear = when (vehicleType) {
            VehicleType.CAR -> 12_000
            VehicleType.BIKE, VehicleType.SCOOTER -> 8_000
            VehicleType.COMMERCIAL -> 25_000
        }
        val expectedKm = (years.coerceAtLeast(1)) * expectedKmPerYear
        val kmRatio = odometerKm.toDouble() / expectedKm.toDouble()
        val kmFactor = when {
            kmRatio <= 0.65 -> 1.05
            kmRatio <= 1.15 -> 1.00
            kmRatio <= 1.60 -> 0.93
            else -> 0.85
        }

        val conditionFactor = when (conditionTier) {
            2 -> 1.06
            0 -> 0.88
            else -> 1.00
        }

        val fair = (basePrice * ageRetention * kmFactor * conditionFactor).roundToInt()
            .coerceAtLeast(10_000)
        val low = (fair * 0.91).roundToInt().coerceAtLeast(8_000)
        val high = (fair * 1.08).roundToInt()
        val depPct = ((1.0 - (fair.toDouble() / basePrice.toDouble())) * 100.0).roundToInt().coerceIn(5, 92)

        return ResaleEstimateResult(
            lowPriceInr = low,
            highPriceInr = high,
            fairPriceInr = fair,
            depreciationPercent = depPct,
            notes = "Indicative Indian resale valuation based on IRDAI depreciation schedule, $odometerKm km usage, and condition. Final price depends on RC validity, NCB/service records, and regional demand."
        )
    }
}
