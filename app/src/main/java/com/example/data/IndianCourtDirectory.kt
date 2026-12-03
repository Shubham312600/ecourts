package com.example.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter

object IndianCourtDirectory {

    val districtStates: Map<String, List<String>> = linkedMapOf(
        "Delhi" to listOf("Central", "New Delhi", "South", "North West", "East"),
        "Maharashtra" to listOf("Mumbai", "Pune", "Nagpur", "Thane"),
        "Karnataka" to listOf("Bengaluru Urban", "Mysuru", "Dharwad"),
        "Tamil Nadu" to listOf("Chennai", "Coimbatore", "Madurai"),
        "Uttar Pradesh" to listOf("Lucknow", "Gautam Buddha Nagar", "Prayagraj", "Varanasi"),
        "Gujarat" to listOf("Ahmedabad", "Surat", "Vadodara"),
        "West Bengal" to listOf("Kolkata", "North 24 Parganas", "Howrah"),
        "Rajasthan" to listOf("Jaipur", "Jodhpur", "Udaipur"),
        "Kerala" to listOf("Ernakulam", "Thiruvananthapuram", "Kozhikode"),
        "Telangana" to listOf("Hyderabad", "Rangareddy")
    )

    val highCourts: Map<String, List<String>> = linkedMapOf(
        "High Court of Delhi" to listOf("Principal Bench, New Delhi"),
        "High Court of Bombay" to listOf("Principal Seat, Mumbai", "Nagpur Bench", "Aurangabad Bench", "Goa Bench"),
        "High Court of Karnataka" to listOf("Principal Bench, Bengaluru", "Dharwad Bench", "Kalaburagi Bench"),
        "Madras High Court" to listOf("Principal Seat, Chennai", "Madurai Bench"),
        "Allahabad High Court" to listOf("Principal Seat, Prayagraj", "Lucknow Bench"),
        "High Court of Gujarat" to listOf("Principal Seat, Ahmedabad"),
        "Calcutta High Court" to listOf("Principal Seat, Kolkata", "Jalpaiguri Circuit Bench"),
        "Rajasthan High Court" to listOf("Principal Seat, Jodhpur", "Jaipur Bench"),
        "High Court of Kerala" to listOf("Principal Seat, Ernakulam"),
        "High Court for the State of Telangana" to listOf("Principal Seat, Hyderabad")
    )

    val courtComplexes: List<CourtComplexInfo> = listOf(
        CourtComplexInfo(
            name = "Tis Hazari Courts Complex",
            state = "Delhi",
            district = "Central",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "Tis Hazari, Civil Lines, New Delhi, Delhi 110054",
            latitude = 28.6673,
            longitude = 77.2167,
            courtHalls = listOf(
                "Court 01 - Principal District & Sessions Judge",
                "Court 14 - Additional District Judge (Civil)",
                "Court 22 - Chief Judicial Magistrate",
                "Court 31 - Commercial Court"
            )
        ),
        CourtComplexInfo(
            name = "Patiala House Courts Complex",
            state = "Delhi",
            district = "New Delhi",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "Tilak Marg, India Gate, New Delhi, Delhi 110001",
            latitude = 28.6164,
            longitude = 77.2356,
            courtHalls = listOf(
                "Court 02 - District Judge (Commercial)",
                "Court 09 - Special Judge (NDPS/CBI)",
                "Court 15 - Metropolitan Magistrate"
            )
        ),
        CourtComplexInfo(
            name = "Saket Courts Complex",
            state = "Delhi",
            district = "South",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "Sector 6, Pushp Vihar, Saket, New Delhi 110017",
            latitude = 28.5269,
            longitude = 77.2191,
            courtHalls = listOf(
                "Court 104 - Principal District Judge",
                "Court 207 - Senior Civil Judge",
                "Court 305 - Additional Sessions Judge"
            )
        ),
        CourtComplexInfo(
            name = "City Civil & Sessions Court, Fort",
            state = "Maharashtra",
            district = "Mumbai",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "Old Secretariat Building, Fort, Mumbai, Maharashtra 400032",
            latitude = 18.9296,
            longitude = 72.8304,
            courtHalls = listOf(
                "CR 01 - Principal Judge",
                "CR 12 - Commercial Civil Court",
                "CR 24 - Additional Sessions Judge"
            )
        ),
        CourtComplexInfo(
            name = "Shivajinagar District Court Complex",
            state = "Maharashtra",
            district = "Pune",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "Nyayamurti Ranade Path, Shivajinagar, Pune 411005",
            latitude = 18.5314,
            longitude = 73.8548,
            courtHalls = listOf(
                "Hall 03 - Principal District Judge",
                "Hall 11 - Civil Judge Senior Division",
                "Hall 18 - Judicial Magistrate First Class"
            )
        ),
        CourtComplexInfo(
            name = "City Civil Court Complex, Bengaluru",
            state = "Karnataka",
            district = "Bengaluru Urban",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "Kempegowda Road, Ambedkar Veedhi, Bengaluru 560009",
            latitude = 12.9766,
            longitude = 77.5847,
            courtHalls = listOf(
                "CCH 01 - Principal City Civil Judge",
                "CCH 19 - Commercial Court",
                "CCH 52 - Additional Sessions Judge"
            )
        ),
        CourtComplexInfo(
            name = "Egmore Chief Metropolitan Magistrate Complex",
            state = "Tamil Nadu",
            district = "Chennai",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "Allikulam, Egmore, Chennai, Tamil Nadu 600008",
            latitude = 13.0732,
            longitude = 80.2618,
            courtHalls = listOf(
                "Court I - Chief Metropolitan Magistrate",
                "Court IV - City Civil Judge",
                "Court IX - Fast Track Magistrate"
            )
        ),
        CourtComplexInfo(
            name = "Lucknow District & Sessions Court",
            state = "Uttar Pradesh",
            district = "Lucknow",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "Kaiserbagh, Lucknow, Uttar Pradesh 226001",
            latitude = 26.8542,
            longitude = 80.9325,
            courtHalls = listOf(
                "Room 01 - District Judge",
                "Room 10 - Civil Judge Senior Division",
                "Room 17 - Chief Judicial Magistrate"
            )
        ),
        CourtComplexInfo(
            name = "Mirzapur City Civil & Sessions Court",
            state = "Gujarat",
            district = "Ahmedabad",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "Bhadra, Lal Darwaja, Ahmedabad, Gujarat 380001",
            latitude = 23.0258,
            longitude = 72.5808,
            courtHalls = listOf(
                "Court 01 - Principal City Civil Judge",
                "Court 08 - Additional Sessions Judge"
            )
        ),
        CourtComplexInfo(
            name = "Delhi High Court Complex",
            state = "High Court of Delhi",
            district = "Principal Bench, New Delhi",
            courtTier = CourtTier.HIGH_COURT,
            address = "Sher Shah Road, Near India Gate, New Delhi 110503",
            latitude = 28.6079,
            longitude = 77.2367,
            courtHalls = listOf(
                "Court No. 1 - Chief Justice Division Bench",
                "Court No. 12 - Civil Writ Roster Bench",
                "Court No. 27 - Criminal Appellate Bench",
                "Court No. 34 - Commercial IP Division"
            )
        ),
        CourtComplexInfo(
            name = "Bombay High Court Heritage Building",
            state = "High Court of Bombay",
            district = "Principal Seat, Mumbai",
            courtTier = CourtTier.HIGH_COURT,
            address = "PWD Ground, Fort, Mumbai, Maharashtra 400032",
            latitude = 18.9298,
            longitude = 72.8300,
            courtHalls = listOf(
                "Court Room 52 - Chief Justice Bench",
                "Court Room 18 - Ordinary Original Civil Side",
                "Court Room 44 - Criminal Writ Bench"
            )
        ),
        CourtComplexInfo(
            name = "Attara Kacheri — High Court of Karnataka",
            state = "High Court of Karnataka",
            district = "Principal Bench, Bengaluru",
            courtTier = CourtTier.HIGH_COURT,
            address = "Ambedkar Veedhi, Sampangi Rama Nagar, Bengaluru 560001",
            latitude = 12.9776,
            longitude = 77.5924,
            courtHalls = listOf(
                "Court Hall 1 - Chief Justice Division Bench",
                "Court Hall 14 - Civil & Writ Bench",
                "Court Hall 29 - Criminal Appeals Bench"
            )
        ),
        CourtComplexInfo(
            name = "Madras High Court Campus",
            state = "Madras High Court",
            district = "Principal Seat, Chennai",
            courtTier = CourtTier.HIGH_COURT,
            address = "High Court Road, George Town, Chennai 600104",
            latitude = 13.0870,
            longitude = 80.2869,
            courtHalls = listOf(
                "First Bench - Hon'ble Chief Justice",
                "Court Hall 7 - Civil Revision & Writs",
                "Court Hall 21 - Criminal Original Side"
            )
        ),
        CourtComplexInfo(
            name = "High Court of Judicature at Allahabad",
            state = "Allahabad High Court",
            district = "Principal Seat, Prayagraj",
            courtTier = CourtTier.HIGH_COURT,
            address = "Nyaya Marg, Cantonment, Prayagraj, UP 211017",
            latitude = 25.4484,
            longitude = 81.8256,
            courtHalls = listOf(
                "Court No. 29 - Chief Justice Bench",
                "Court No. 40 - Civil Writ Bench",
                "Court No. 64 - Criminal Bail Bench"
            )
        )
    )

    val caseTypes: List<String> = listOf(
        "Civil Suit (CS)",
        "Commercial Suit (CS COMM)",
        "Writ Petition Civil (WP C)",
        "Criminal Appeal (CRL A)",
        "Bail Application (BAIL APPLN)",
        "Execution Petition (EX)",
        "Motor Accident Claim (MACT)",
        "Arbitration Petition (ARB P)",
        "Negotiable Instruments (NI Act 138)",
        "Family / Matrimonial (HMA)",
        "Caveat Petition (CAV)"
    )

    val commonActs: List<String> = listOf(
        "Bharatiya Nyaya Sanhita (BNS) 2023",
        "Indian Penal Code (IPC) 1860",
        "Code of Civil Procedure (CPC) 1908",
        "Negotiable Instruments Act 1881 - Sec 138",
        "Arbitration and Conciliation Act 1996",
        "Constitution of India - Art 226",
        "Motor Vehicles Act 1988",
        "Hindu Marriage Act 1955",
        "Commercial Courts Act 2015"
    )

    private val todayIso: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    private val plusThreeIso: String = LocalDate.now().plusDays(3).format(DateTimeFormatter.ISO_LOCAL_DATE)
    private val plusSevenIso: String = LocalDate.now().plusDays(7).format(DateTimeFormatter.ISO_LOCAL_DATE)
    private val plusTwelveIso: String = LocalDate.now().plusDays(12).format(DateTimeFormatter.ISO_LOCAL_DATE)

    val referenceCases: List<DirectoryCaseRecord> = listOf(
        DirectoryCaseRecord(
            cnrNumber = "DLCT010045122026",
            caseNumber = "CS/142/2026",
            filingNumber = "FIL/DL/2026/0891",
            firNumber = null,
            caseType = "Civil Suit (CS)",
            title = "Rajesh Sharma vs Municipal Corporation of Delhi",
            petitioner = "Rajesh Sharma",
            respondent = "Municipal Corporation of Delhi",
            advocate = "Adv. Meera Nair",
            actSection = "Code of Civil Procedure (CPC) 1908 - Order XXXIX",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Delhi",
            district = "Central",
            courtComplex = "Tis Hazari Courts Complex",
            courtHall = "Court 14 - Additional District Judge (Civil)",
            judgeName = "Sh. Vikramaditya Sen, ADJ-04",
            nextHearingDate = todayIso,
            stage = "Arguments on Interim Injunction",
            status = CaseStatus.PENDING,
            caveatNumber = "CAV/44/2026"
        ),
        DirectoryCaseRecord(
            cnrNumber = "DLND010078212026",
            caseNumber = "CS COMM/89/2026",
            filingNumber = "FIL/ND/2026/1142",
            firNumber = null,
            caseType = "Commercial Suit (CS COMM)",
            title = "Apex Logistics Pvt Ltd vs Horizon Textiles",
            petitioner = "Apex Logistics Pvt Ltd",
            respondent = "Horizon Textiles",
            advocate = "Adv. Rohan Deshmukh",
            actSection = "Commercial Courts Act 2015 - Sec 12A",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Delhi",
            district = "New Delhi",
            courtComplex = "Patiala House Courts Complex",
            courtHall = "Court 02 - District Judge (Commercial)",
            judgeName = "Ms. Ananya Kulkarni, DJ (Comm)",
            nextHearingDate = plusThreeIso,
            stage = "Admission / Denial of Documents",
            status = CaseStatus.PENDING
        ),
        DirectoryCaseRecord(
            cnrNumber = "DLST020031902026",
            caseNumber = "CRL A/205/2026",
            filingNumber = "FIL/SD/2026/2204",
            firNumber = "FIR 118/2026 - PS Saket",
            caseType = "Criminal Appeal (CRL A)",
            title = "State of NCT Delhi vs Arjun Verma",
            petitioner = "State of NCT Delhi",
            respondent = "Arjun Verma",
            advocate = "Adv. Siddharth Menon",
            actSection = "Bharatiya Nyaya Sanhita (BNS) 2023 - Sec 318(4)",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Delhi",
            district = "South",
            courtComplex = "Saket Courts Complex",
            courtHall = "Court 305 - Additional Sessions Judge",
            judgeName = "Sh. Harish Chandra, ASJ-02",
            nextHearingDate = todayIso,
            stage = "Prosecution Evidence",
            status = CaseStatus.PENDING
        ),
        DirectoryCaseRecord(
            cnrNumber = "MHCC010094322026",
            caseNumber = "NI ACT/714/2026",
            filingNumber = "FIL/MH/2026/4320",
            firNumber = null,
            caseType = "Negotiable Instruments (NI Act 138)",
            title = "Sahyadri Finserve vs K. Patel Enterprises",
            petitioner = "Sahyadri Finserve",
            respondent = "K. Patel Enterprises",
            advocate = "Adv. Priya Gokhale",
            actSection = "Negotiable Instruments Act 1881 - Sec 138",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Maharashtra",
            district = "Mumbai",
            courtComplex = "City Civil & Sessions Court, Fort",
            courtHall = "CR 12 - Commercial Civil Court",
            judgeName = "Smt. Kavita Joshi, Judge",
            nextHearingDate = plusSevenIso,
            stage = "Cross-Examination of Complainant",
            status = CaseStatus.PENDING
        ),
        DirectoryCaseRecord(
            cnrNumber = "MHPU010022182026",
            caseNumber = "MACT/312/2026",
            filingNumber = "FIL/PU/2026/0619",
            firNumber = "FIR 47/2026 - PS Shivajinagar",
            caseType = "Motor Accident Claim (MACT)",
            title = "Sunita Patil vs Western Transport Corp",
            petitioner = "Sunita Patil",
            respondent = "Western Transport Corp",
            advocate = "Adv. Nikhil Kulkarni",
            actSection = "Motor Vehicles Act 1988 - Sec 166",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Maharashtra",
            district = "Pune",
            courtComplex = "Shivajinagar District Court Complex",
            courtHall = "Hall 11 - Civil Judge Senior Division",
            judgeName = "Sh. M. R. Deshpande, MACT",
            nextHearingDate = plusTwelveIso,
            stage = "Award Pronouncement",
            status = CaseStatus.PENDING
        ),
        DirectoryCaseRecord(
            cnrNumber = "KABG010065412026",
            caseNumber = "ARB P/58/2026",
            filingNumber = "FIL/KA/2026/0998",
            firNumber = null,
            caseType = "Arbitration Petition (ARB P)",
            title = "Deccan Cloud Systems vs Vertex Infra Ltd",
            petitioner = "Deccan Cloud Systems",
            respondent = "Vertex Infra Ltd",
            advocate = "Adv. Karthik Rao",
            actSection = "Arbitration and Conciliation Act 1996 - Sec 9",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Karnataka",
            district = "Bengaluru Urban",
            courtComplex = "City Civil Court Complex, Bengaluru",
            courtHall = "CCH 19 - Commercial Court",
            judgeName = "Smt. Lakshmi Narayanan, LXXXII ACCJ",
            nextHearingDate = todayIso,
            stage = "Final Hearing",
            status = CaseStatus.PENDING
        ),
        DirectoryCaseRecord(
            cnrNumber = "DLHC010141022026",
            caseNumber = "WP(C)/4102/2026",
            filingNumber = "FIL/DHC/2026/8840",
            firNumber = null,
            caseType = "Writ Petition Civil (WP C)",
            title = "GreenGrid Energy Pvt Ltd vs Union of India",
            petitioner = "GreenGrid Energy Pvt Ltd",
            respondent = "Union of India & Anr.",
            advocate = "Sr. Adv. Arvind Krishnan",
            actSection = "Constitution of India - Art 226",
            courtTier = CourtTier.HIGH_COURT,
            state = "High Court of Delhi",
            district = "Principal Bench, New Delhi",
            courtComplex = "Delhi High Court Complex",
            courtHall = "Court No. 12 - Civil Writ Roster Bench",
            judgeName = "Hon'ble Justice S. Subramaniam",
            nextHearingDate = todayIso,
            stage = "Notice & Counter Affidavit",
            status = CaseStatus.PENDING,
            caveatNumber = "CAV/HC/102/2026"
        ),
        DirectoryCaseRecord(
            cnrNumber = "DLHC020092112026",
            caseNumber = "BAIL APPLN/1890/2026",
            filingNumber = "FIL/DHC/2026/5512",
            firNumber = "FIR 294/2026 - PS Connaught Place",
            caseType = "Bail Application (BAIL APPLN)",
            title = "Rohan Malhotra vs State (NCT of Delhi)",
            petitioner = "Rohan Malhotra",
            respondent = "State (NCT of Delhi)",
            advocate = "Adv. Meera Nair",
            actSection = "Bharatiya Nyaya Sanhita (BNS) 2023 - Sec 316",
            courtTier = CourtTier.HIGH_COURT,
            state = "High Court of Delhi",
            district = "Principal Bench, New Delhi",
            courtComplex = "Delhi High Court Complex",
            courtHall = "Court No. 27 - Criminal Appellate Bench",
            judgeName = "Hon'ble Justice R. K. Tiwari",
            nextHearingDate = plusThreeIso,
            stage = "Status Report & Bail Hearing",
            status = CaseStatus.PENDING
        ),
        DirectoryCaseRecord(
            cnrNumber = "HCBM010077232026",
            caseNumber = "WP(L)/11240/2026",
            filingNumber = "FIL/BHC/2026/1209",
            firNumber = null,
            caseType = "Writ Petition Civil (WP C)",
            title = "Coastal Heritage Trust vs State of Maharashtra",
            petitioner = "Coastal Heritage Trust",
            respondent = "State of Maharashtra",
            advocate = "Adv. Farhan Merchant",
            actSection = "Constitution of India - Art 226",
            courtTier = CourtTier.HIGH_COURT,
            state = "High Court of Bombay",
            district = "Principal Seat, Mumbai",
            courtComplex = "Bombay High Court Heritage Building",
            courtHall = "Court Room 52 - Chief Justice Bench",
            judgeName = "Hon'ble Chief Justice Division Bench",
            nextHearingDate = plusSevenIso,
            stage = "Public Interest Admission",
            status = CaseStatus.PENDING
        ),
        DirectoryCaseRecord(
            cnrNumber = "KAHC010044102025",
            caseNumber = "MFA/2291/2025",
            filingNumber = "FIL/KHC/2025/7734",
            firNumber = null,
            caseType = "Civil Suit (CS)",
            title = "Nandi Estates vs Bengaluru Metro Rail Corp",
            petitioner = "Nandi Estates",
            respondent = "Bengaluru Metro Rail Corp",
            advocate = "Adv. Karthik Rao",
            actSection = "Code of Civil Procedure (CPC) 1908 - Sec 96",
            courtTier = CourtTier.HIGH_COURT,
            state = "High Court of Karnataka",
            district = "Principal Bench, Bengaluru",
            courtComplex = "Attara Kacheri — High Court of Karnataka",
            courtHall = "Court Hall 14 - Civil & Writ Bench",
            judgeName = "Hon'ble Justice V. Shetty",
            nextHearingDate = "",
            stage = "Disposed — Settled via Mediation",
            status = CaseStatus.DISPOSED
        )
    )

    fun statesForTier(tier: CourtTier): List<String> =
        if (tier == CourtTier.DISTRICT_COURT) districtStates.keys.toList()
        else highCourts.keys.toList()

    fun districtsFor(tier: CourtTier, state: String): List<String> =
        if (tier == CourtTier.DISTRICT_COURT) districtStates[state].orEmpty()
        else highCourts[state].orEmpty()

    fun complexesFor(tier: CourtTier, state: String, district: String): List<CourtComplexInfo> {
        val exact = courtComplexes.filter {
            it.courtTier == tier &&
                (state.isBlank() || it.state.equals(state, ignoreCase = true)) &&
                (district.isBlank() || it.district.equals(district, ignoreCase = true))
        }
        if (exact.isNotEmpty()) return exact
        if (state.isNotBlank() && district.isNotBlank()) {
            val synthesizedName = if (tier == CourtTier.HIGH_COURT) {
                "$state — $district"
            } else {
                "$district District & Sessions Court Complex"
            }
            return listOf(
                CourtComplexInfo(
                    name = synthesizedName,
                    state = state,
                    district = district,
                    courtTier = tier,
                    address = "Judicial Complex, $district, $state",
                    latitude = 22.9734,
                    longitude = 78.6569,
                    courtHalls = if (tier == CourtTier.HIGH_COURT) {
                        listOf(
                            "Court No. 1 - Division Bench",
                            "Court No. 5 - Civil Writ Bench",
                            "Court No. 11 - Criminal Bench"
                        )
                    } else {
                        listOf(
                            "Court 01 - Principal District & Sessions Judge",
                            "Court 04 - Civil Judge (Senior Division)",
                            "Court 09 - Chief Judicial Magistrate"
                        )
                    }
                )
            )
        }
        return courtComplexes.filter { it.courtTier == tier }
    }

    fun searchCases(
        mode: CaseSearchMode,
        query: String,
        courtTier: CourtTier,
        state: String? = null,
        district: String? = null,
        year: String? = null
    ): List<DirectoryCaseRecord> {
        val q = query.trim().lowercase()
        val y = year?.trim().orEmpty()
        val scoped = referenceCases.filter { rec ->
            rec.courtTier == courtTier &&
                (state.isNullOrBlank() || rec.state.equals(state, ignoreCase = true)) &&
                (district.isNullOrBlank() || rec.district.equals(district, ignoreCase = true))
        }
        val pool = if (scoped.isNotEmpty()) scoped else referenceCases.filter { it.courtTier == courtTier }
        if (q.isBlank() && y.isBlank()) return pool

        val matched = pool.filter { rec ->
            val yearMatches = y.isBlank() || rec.caseNumber.contains(y) || rec.filingNumber.contains(y) || rec.cnrNumber.endsWith(y)
            val queryMatches = if (q.isBlank()) true else when (mode) {
                CaseSearchMode.CASE_NUMBER -> rec.caseNumber.lowercase().contains(q)
                CaseSearchMode.PARTY_NAME -> rec.title.lowercase().contains(q) ||
                    rec.petitioner.lowercase().contains(q) ||
                    rec.respondent.lowercase().contains(q)
                CaseSearchMode.FILING_NUMBER -> rec.filingNumber.lowercase().contains(q)
                CaseSearchMode.FIR_NUMBER -> (rec.firNumber?.lowercase()?.contains(q) == true) ||
                    rec.caseNumber.lowercase().contains(q)
                CaseSearchMode.ADVOCATE -> rec.advocate.lowercase().contains(q)
                CaseSearchMode.ACT -> rec.actSection.lowercase().contains(q)
                CaseSearchMode.CASE_TYPE -> rec.caseType.lowercase().contains(q) || rec.caseNumber.lowercase().contains(q)
                CaseSearchMode.CAVEAT -> (rec.caveatNumber?.lowercase()?.contains(q) == true) || rec.title.lowercase().contains(q)
                CaseSearchMode.CNR_NUMBER -> rec.cnrNumber.lowercase().contains(q)
            }
            yearMatches && queryMatches
        }

        if (matched.isNotEmpty()) return matched

        // Broaden across all tiers if user searched a specific CNR/party across jurisdictions
        return referenceCases.filter { rec ->
            rec.caseNumber.lowercase().contains(q) ||
                rec.title.lowercase().contains(q) ||
                rec.cnrNumber.lowercase().contains(q) ||
                rec.advocate.lowercase().contains(q) ||
                rec.actSection.lowercase().contains(q) ||
                (rec.firNumber?.lowercase()?.contains(q) == true)
        }
    }

    fun generateCauseList(
        courtTier: CourtTier,
        state: String,
        district: String,
        courtComplex: String,
        courtHall: String,
        dateIso: String,
        listType: CauseListType
    ): List<CauseListEntry> {
        val resolvedState = state.ifBlank { if (courtTier == CourtTier.HIGH_COURT) "High Court of Delhi" else "Delhi" }
        val resolvedDistrict = district.ifBlank { districtsFor(courtTier, resolvedState).firstOrNull().orEmpty() }
        val resolvedComplex = courtComplex.ifBlank {
            complexesFor(courtTier, resolvedState, resolvedDistrict).firstOrNull()?.name ?: "District Court Complex"
        }
        val resolvedHall = courtHall.ifBlank {
            complexesFor(courtTier, resolvedState, resolvedDistrict).firstOrNull()?.courtHalls?.firstOrNull()
                ?: "Court Hall 01"
        }

        val judgeName = if (courtTier == CourtTier.HIGH_COURT) {
            "Hon'ble Bench — $resolvedHall"
        } else {
            "Presiding Officer — $resolvedHall"
        }

        val prefix = if (listType == CauseListType.CIVIL) {
            if (courtTier == CourtTier.HIGH_COURT) "WP(C)" else "CS"
        } else {
            if (courtTier == CourtTier.HIGH_COURT) "CRL.M.C." else "CRL.A."
        }

        val templates = if (listType == CauseListType.CIVIL) {
            listOf(
                Triple("Rajesh Sharma", "Municipal Corporation", "Arguments on Interim Relief"),
                Triple("Aarav Builders Pvt Ltd", "Urban Development Authority", "Completion of Pleadings"),
                Triple("Meenakshi Iyer", "Southern Housing Finance", "Evidence & Cross-Examination"),
                Triple("Vanguard Meditech", "State Procurement Board", "Final Disposal"),
                Triple("N. K. Enterprises", "Apex Warehousing Corp", "Execution & Compliance")
            )
        } else {
            listOf(
                Triple("State", "Arjun Verma", "Charge Framing / Arguments"),
                Triple("Rohan Malhotra", "State (NCT)", "Regular Bail Application"),
                Triple("State", "Devendra Singh & Ors.", "Prosecution Witness Examination"),
                Triple("Vikram Chauhan", "State & Anr.", "Quashing Petition / Status Report"),
                Triple("State", "K. Sundaram", "Final Arguments")
            )
        }

        val advocates = listOf(
            "Adv. Meera Nair",
            "Adv. Rohan Deshmukh",
            "Adv. Siddharth Menon",
            "Adv. Priya Gokhale",
            "Sr. Adv. Arvind Krishnan"
        )

        val stateCode = resolvedState.take(2).uppercase()
        val year = dateIso.take(4).ifBlank { "2026" }

        return templates.mapIndexed { idx, (pet, resp, stage) ->
            val num = 110 + (idx * 37) + (dateIso.hashCode().and(0x3F))
            val cnrSuffix = (100000 + num * 13).toString().takeLast(6)
            CauseListEntry(
                serialNo = idx + 1,
                caseNumber = "$prefix/$num/$year",
                cnrNumber = "${stateCode}CT01$cnrSuffix$year",
                title = "$pet vs $resp",
                petitioner = pet,
                respondent = resp,
                advocate = advocates[idx % advocates.size],
                stage = stage,
                courtHall = resolvedHall,
                judgeName = judgeName,
                listType = listType,
                date = dateIso,
                state = resolvedState,
                district = resolvedDistrict,
                courtComplex = resolvedComplex,
                courtTier = courtTier
            )
        }
    }

    fun locateComplexes(state: String? = null, district: String? = null, query: String? = null): List<CourtComplexInfo> {
        val q = query?.trim()?.lowercase().orEmpty()
        return courtComplexes.filter { c ->
            val stateOk = state.isNullOrBlank() || c.state.contains(state, ignoreCase = true)
            val distOk = district.isNullOrBlank() || c.district.contains(district, ignoreCase = true)
            val queryOk = q.isBlank() ||
                c.name.lowercase().contains(q) ||
                c.address.lowercase().contains(q) ||
                c.state.lowercase().contains(q) ||
                c.district.lowercase().contains(q)
            stateOk && distOk && queryOk
        }
    }
}
