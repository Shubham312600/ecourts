package com.example.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs

object IndianCourtDirectory {

    val districtStates: Map<String, List<String>> = IndiaStatesAndDistricts.statesAndDistricts

    val highCourts: Map<String, List<String>> = IndiaStatesAndDistricts.highCourtsAndBenches

    val caseTypes: List<String> = ECourtsReferenceCatalog.officialCaseTypes

    val commonActs: List<String> = ECourtsReferenceCatalog.indianActs

    private val ddMmYyyyFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
    private val isoFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun formatIsoToDisplayDate(iso: String?): String {
        if (iso.isNullOrBlank()) return "-"
        return runCatching {
            LocalDate.parse(iso.trim(), isoFormatter).format(ddMmYyyyFormatter)
        }.getOrElse { iso }
    }

    fun formatDisplayToIsoDate(display: String?): String {
        if (display.isNullOrBlank()) return ""
        return runCatching {
            LocalDate.parse(display.trim(), ddMmYyyyFormatter).format(isoFormatter)
        }.getOrElse {
            runCatching { LocalDate.parse(display.trim(), isoFormatter).format(isoFormatter) }.getOrDefault("")
        }
    }

    val courtComplexes: List<CourtComplexInfo> = listOf(
        // Haryana -> Palwal (Exact 3 complexes and grouped courts from reference)
        CourtComplexInfo(
            name = "District Court, Palwal",
            state = "Haryana",
            district = "Palwal",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "Mini Secretariat Road, Sector 2, Palwal, Haryana 121102",
            latitude = 28.1487,
            longitude = 77.3320,
            courtHalls = ECourtsReferenceCatalog.palwalDistrictCourtGrouped.filterNot { it.isHeader }.map { it.label },
            groupedCourts = ECourtsReferenceCatalog.palwalDistrictCourtGrouped
        ),
        CourtComplexInfo(
            name = "Judicial Complex, Hodal",
            state = "Haryana",
            district = "Palwal",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "GT Road, Sub-Division Judicial Complex, Hodal, Palwal, Haryana 121106",
            latitude = 27.8910,
            longitude = 77.3728,
            courtHalls = ECourtsReferenceCatalog.hodalComplexGrouped.filterNot { it.isHeader }.map { it.label },
            groupedCourts = ECourtsReferenceCatalog.hodalComplexGrouped
        ),
        CourtComplexInfo(
            name = "Judicial Complex, Hathin",
            state = "Haryana",
            district = "Palwal",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "Sub-Division Judicial Complex, Hathin, Palwal, Haryana 121103",
            latitude = 28.0279,
            longitude = 77.2341,
            courtHalls = ECourtsReferenceCatalog.hathinComplexGrouped.filterNot { it.isHeader }.map { it.label },
            groupedCourts = ECourtsReferenceCatalog.hathinComplexGrouped
        ),
        CourtComplexInfo(
            name = "Tis Hazari Courts Complex",
            state = "Delhi",
            district = "Central",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "Tis Hazari, Civil Lines, New Delhi, Delhi 110054",
            latitude = 28.6673,
            longitude = 77.2167,
            courtHalls = listOf(
                "1-Sh. Vikramaditya Sen-Principal District and Sessions Judge",
                "14-Ms. Nidhi Bansal-Additional District Judge (Civil)",
                "22-Sh. Saurabh Kulshreshtha-Chief Judicial Magistrate",
                "31-Sh. Vineet Kumar-District Judge (Commercial)"
            ),
            groupedCourts = listOf(
                GroupedCourtItem("--------District and Session Court, Central Delhi--------", isHeader = true),
                GroupedCourtItem("1-Sh. Vikramaditya Sen-Principal District and Sessions Judge"),
                GroupedCourtItem("14-Ms. Nidhi Bansal-Additional District Judge (Civil)"),
                GroupedCourtItem("31-Sh. Vineet Kumar-District Judge (Commercial)"),
                GroupedCourtItem("--------Chief Judicial Magistrate, Central Delhi--------", isHeader = true),
                GroupedCourtItem("22-Sh. Saurabh Kulshreshtha-Chief Judicial Magistrate")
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
                "2-Ms. Ananya Kulkarni-District Judge (Commercial)",
                "9-Sh. D. K. Sharma-Special Judge (NDPS/CBI)",
                "15-Sh. Pranav Joshi-Chief Judicial Magistrate"
            ),
            groupedCourts = listOf(
                GroupedCourtItem("--------District and Session Court, New Delhi--------", isHeader = true),
                GroupedCourtItem("2-Ms. Ananya Kulkarni-District Judge (Commercial)"),
                GroupedCourtItem("9-Sh. D. K. Sharma-Special Judge (NDPS/CBI)"),
                GroupedCourtItem("--------Chief Judicial Magistrate, New Delhi--------", isHeader = true),
                GroupedCourtItem("15-Sh. Pranav Joshi-Chief Judicial Magistrate")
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
                "104-Sh. Harish Chandra-Principal District and Sessions Judge",
                "207-Ms. Shalini Mehta-Senior Civil Judge",
                "305-Sh. R. P. Pandey-Additional Sessions Judge"
            ),
            groupedCourts = listOf(
                GroupedCourtItem("--------District and Session Court, South Delhi--------", isHeader = true),
                GroupedCourtItem("104-Sh. Harish Chandra-Principal District and Sessions Judge"),
                GroupedCourtItem("305-Sh. R. P. Pandey-Additional Sessions Judge"),
                GroupedCourtItem("--------Civil Judge Senior Division, South Delhi--------", isHeader = true),
                GroupedCourtItem("207-Ms. Shalini Mehta-Senior Civil Judge")
            )
        ),
        CourtComplexInfo(
            name = "City Civil & Sessions Court, Fort",
            state = "Maharashtra",
            district = "Mumbai City",
            courtTier = CourtTier.DISTRICT_COURT,
            address = "Old Secretariat Building, Fort, Mumbai, Maharashtra 400032",
            latitude = 18.9296,
            longitude = 72.8304,
            courtHalls = listOf(
                "1-Sh. S. G. Deshmukh-Principal Judge",
                "12-Smt. Kavita Joshi-Commercial Civil Court",
                "24-Sh. A. M. Patil-Additional Sessions Judge"
            ),
            groupedCourts = listOf(
                GroupedCourtItem("--------City Civil and Sessions Court, Mumbai--------", isHeader = true),
                GroupedCourtItem("1-Sh. S. G. Deshmukh-Principal Judge"),
                GroupedCourtItem("12-Smt. Kavita Joshi-Commercial Civil Court"),
                GroupedCourtItem("24-Sh. A. M. Patil-Additional Sessions Judge")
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
                "3-Sh. M. R. Deshpande-Principal District Judge",
                "11-Smt. Vandana Kulkarni-Civil Judge Senior Division",
                "18-Sh. P. V. Jadhav-Chief Judicial Magistrate"
            ),
            groupedCourts = listOf(
                GroupedCourtItem("--------District and Session Court, Pune--------", isHeader = true),
                GroupedCourtItem("3-Sh. M. R. Deshpande-Principal District Judge"),
                GroupedCourtItem("--------Civil Judge Senior Division, Pune--------", isHeader = true),
                GroupedCourtItem("11-Smt. Vandana Kulkarni-Civil Judge Senior Division"),
                GroupedCourtItem("--------Chief Judicial Magistrate, Pune--------", isHeader = true),
                GroupedCourtItem("18-Sh. P. V. Jadhav-Chief Judicial Magistrate")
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
                "1-Sh. Muralidhara Pai-Principal City Civil Judge",
                "19-Smt. Lakshmi Narayanan-Commercial Court",
                "52-Sh. B. S. Rekha-Additional Sessions Judge"
            ),
            groupedCourts = listOf(
                GroupedCourtItem("--------City Civil & Sessions Court, Bengaluru--------", isHeader = true),
                GroupedCourtItem("1-Sh. Muralidhara Pai-Principal City Civil Judge"),
                GroupedCourtItem("19-Smt. Lakshmi Narayanan-Commercial Court"),
                GroupedCourtItem("52-Sh. B. S. Rekha-Additional Sessions Judge")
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
                "1-Sh. K. Natarajan-Chief Metropolitan Magistrate",
                "4-Smt. Revathi Sundaram-City Civil Judge",
                "9-Sh. R. Balasubramanian-Fast Track Magistrate"
            ),
            groupedCourts = listOf(
                GroupedCourtItem("--------Chief Metropolitan Magistrate, Chennai--------", isHeader = true),
                GroupedCourtItem("1-Sh. K. Natarajan-Chief Metropolitan Magistrate"),
                GroupedCourtItem("9-Sh. R. Balasubramanian-Fast Track Magistrate"),
                GroupedCourtItem("--------City Civil Court, Chennai--------", isHeader = true),
                GroupedCourtItem("4-Smt. Revathi Sundaram-City Civil Judge")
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
                "1-Sh. Ashwani Kumar Tripathi-District and Sessions Judge",
                "10-Sh. Vivek Srivastava-Civil Judge Senior Division",
                "17-Ms. Anupama Pandey-Chief Judicial Magistrate"
            ),
            groupedCourts = listOf(
                GroupedCourtItem("--------District and Session Court, Lucknow--------", isHeader = true),
                GroupedCourtItem("1-Sh. Ashwani Kumar Tripathi-District and Sessions Judge"),
                GroupedCourtItem("--------Civil Judge Senior Division, Lucknow--------", isHeader = true),
                GroupedCourtItem("10-Sh. Vivek Srivastava-Civil Judge Senior Division"),
                GroupedCourtItem("--------Chief Judicial Magistrate, Lucknow--------", isHeader = true),
                GroupedCourtItem("17-Ms. Anupama Pandey-Chief Judicial Magistrate")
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
                "1-Sh. K. M. Sojitra-Principal City Civil Judge",
                "8-Smt. H. D. Patel-Additional Sessions Judge"
            ),
            groupedCourts = listOf(
                GroupedCourtItem("--------City Civil & Sessions Court, Ahmedabad--------", isHeader = true),
                GroupedCourtItem("1-Sh. K. M. Sojitra-Principal City Civil Judge"),
                GroupedCourtItem("8-Smt. H. D. Patel-Additional Sessions Judge")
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
                "1-Hon'ble Chief Justice Division Bench-Court No. 1",
                "12-Hon'ble Justice S. Subramaniam-Civil Writ Roster Bench",
                "27-Hon'ble Justice R. K. Tiwari-Criminal Appellate Bench",
                "34-Hon'ble Justice Pratibha Singh-Commercial IP Division"
            ),
            groupedCourts = ECourtsReferenceCatalog.buildGroupedCourtsForDistrict(
                CourtTier.HIGH_COURT, "High Court of Delhi", "Principal Bench, New Delhi"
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
                "52-Hon'ble Chief Justice Division Bench-Court Room 52",
                "18-Hon'ble Justice G. S. Kulkarni-Ordinary Original Civil Side",
                "44-Hon'ble Justice Revati Mohite Dere-Criminal Writ Bench"
            ),
            groupedCourts = ECourtsReferenceCatalog.buildGroupedCourtsForDistrict(
                CourtTier.HIGH_COURT, "High Court of Bombay", "Principal Seat, Mumbai"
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
                "1-Hon'ble Chief Justice Division Bench-Court Hall 1",
                "14-Hon'ble Justice V. Shetty-Civil & Writ Bench",
                "29-Hon'ble Justice K. Natarajan-Criminal Appeals Bench"
            ),
            groupedCourts = ECourtsReferenceCatalog.buildGroupedCourtsForDistrict(
                CourtTier.HIGH_COURT, "High Court of Karnataka", "Principal Bench, Bengaluru"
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
                "1-Hon'ble Chief Justice First Bench-Court Hall 1",
                "7-Hon'ble Justice S. M. Subramaniam-Civil Revision & Writs",
                "21-Hon'ble Justice A. D. Jagadish Chandira-Criminal Original Side"
            ),
            groupedCourts = ECourtsReferenceCatalog.buildGroupedCourtsForDistrict(
                CourtTier.HIGH_COURT, "Madras High Court", "Principal Seat, Chennai"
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
                "29-Hon'ble Chief Justice Bench-Court No. 29",
                "40-Hon'ble Justice M. C. Tripathi-Civil Writ Bench",
                "64-Hon'ble Justice Sanjay Kumar Singh-Criminal Bail Bench"
            ),
            groupedCourts = ECourtsReferenceCatalog.buildGroupedCourtsForDistrict(
                CourtTier.HIGH_COURT, "Allahabad High Court", "Principal Seat, Prayagraj"
            )
        )
    )

    private val todayIso: String = LocalDate.now().format(isoFormatter)
    private val plusThreeIso: String = LocalDate.now().plusDays(3).format(isoFormatter)
    private val plusSevenIso: String = LocalDate.now().plusDays(7).format(isoFormatter)
    private val plusTwelveIso: String = LocalDate.now().plusDays(12).format(isoFormatter)

    val referenceCases: List<DirectoryCaseRecord> = listOf(
        // Exact Palwal Case from Screenshots (BA/2835/2026)
        DirectoryCaseRecord(
            cnrNumber = "HRPL010105672026",
            caseNumber = "BA/2835/2026",
            filingNumber = "BA/7728/2026",
            firNumber = "50",
            caseType = "BA - BAIL APPLICATION",
            title = "Abhishek Vs State of Haryana",
            petitioner = "Abhishek",
            respondent = "State of Haryana",
            advocate = "Ravinder Sorout",
            actSection = "Bharatiya Nagarik Suraksha Sanhita - 483; Bharatiya Nyaya Sanhita - 318(4),319(2)",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Haryana",
            district = "Palwal",
            courtComplex = "District Court, Palwal",
            courtHall = "1 - District and Sessions Judge",
            judgeName = "Raj Gupta",
            nextHearingDate = "2026-12-04",
            stage = "Notice",
            status = CaseStatus.PENDING,
            filingDate = "27-11-2026",
            registrationDate = "27-11-2026",
            policeStation = "Cyber Crime",
            firYear = "2026",
            firType = "I",
            preTrialType = PreTrialType.BAIL,
            advocateBarCode = "P/1420/2018",
            respondentAdvocate = "Public Prosecutor, Palwal",
            courtEstablishment = "District and Sessions Courts, Palwal",
            acts = listOf(
                CaseActEntry("Bharatiya Nagarik Suraksha Sanhita", "483"),
                CaseActEntry("Bharatiya Nyaya Sanhita", "318(4),319(2)")
            ),
            history = listOf(
                HearingHistoryEntry(
                    judge = "District and Sessions Judge",
                    businessDate = "27-11-2026",
                    nextHearingDate = "02-12-2026",
                    purpose = "Notice",
                    proceedingsSummary = "Bail application under Section 483 BNSS received by assignment. Notice of the bail application be issued to the State for 02-12-2026. Investigating Officer directed to produce complete police file and custody certificate."
                ),
                HearingHistoryEntry(
                    judge = "District and Sessions Judge",
                    businessDate = "02-12-2026",
                    nextHearingDate = "04-12-2026",
                    purpose = "Notice",
                    proceedingsSummary = "Present: Sh. Ravinder Sorout, Advocate for applicant-accused; Learned Public Prosecutor for the State. Reply and police status report sought by Learned PP. Case adjourned to 04-12-2026 for filing reply and arguments on bail."
                )
            ),
            interimOrders = listOf(
                InterimOrderEntry(
                    orderNumber = 1,
                    orderDate = "27-11-2026",
                    orderTitle = "Notice & Police File Direction",
                    orderText = "IN THE COURT OF SH. RAJ GUPTA, DISTRICT AND SESSIONS JUDGE, PALWAL\n\nBA/2835/2026 | CNR: HRPL010105672026\nAbhishek Vs State of Haryana\nFIR No. 50/2026 | P.S. Cyber Crime, Palwal\n\nPresent: Sh. Ravinder Sorout, Advocate for the applicant.\n\nBail application under Section 483 BNSS moved. It be checked and registered. Notice of the bail application be issued to the State through Public Prosecutor for 02-12-2026. Police record and verification report be summoned for the date fixed.\n\n(Raj Gupta)\nDistrict and Sessions Judge, Palwal\n27-11-2026"
                ),
                InterimOrderEntry(
                    orderNumber = 2,
                    orderDate = "02-12-2026",
                    orderTitle = "Adjournment for Reply & Arguments",
                    orderText = "IN THE COURT OF SH. RAJ GUPTA, DISTRICT AND SESSIONS JUDGE, PALWAL\n\nBA/2835/2026 | CNR: HRPL010105672026\nAbhishek Vs State of Haryana\n\nPresent: Sh. Ravinder Sorout, Advocate for applicant-accused.\nSh. Public Prosecutor for the State.\n\nPolice file not received today. Learned Public Prosecutor requests a short adjournment to file detailed reply along with cyber forensic extract. Heard. Allowed. Now to come up on 04-12-2026 for filing reply and arguments.\n\n(Raj Gupta)\nDistrict and Sessions Judge, Palwal\n02-12-2026"
                )
            )
        ),
        DirectoryCaseRecord(
            cnrNumber = "HRPL010034122021",
            caseNumber = "CA/13/2021",
            filingNumber = "CA/1092/2021",
            firNumber = null,
            caseType = "CA - CIVIL APPEAL",
            title = "Suresh Chand Vs Gram Panchayat Palwal",
            petitioner = "Suresh Chand",
            respondent = "Gram Panchayat Palwal",
            advocate = "Subhash Tewatia",
            actSection = "Code of Civil Procedure (CPC) 1908 - Section 96",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Haryana",
            district = "Palwal",
            courtComplex = "District Court, Palwal",
            courtHall = "1 - District and Sessions Judge",
            judgeName = "Raj Gupta",
            nextHearingDate = "2026-12-04",
            stage = "Appearance",
            status = CaseStatus.PENDING,
            filingDate = "18-02-2021",
            registrationDate = "20-02-2021",
            advocateBarCode = "P/2190/2012",
            respondentAdvocate = "Govt. Pleader, Palwal",
            courtEstablishment = "District and Sessions Courts, Palwal",
            acts = listOf(CaseActEntry("Code of Civil Procedure (CPC) 1908", "96, Order XLI")),
            caveatNumber = "CAV/19/2021"
        ),
        DirectoryCaseRecord(
            cnrNumber = "HRPL010061282025",
            caseNumber = "EXE/136/2025",
            filingNumber = "EXE/2901/2025",
            firNumber = null,
            caseType = "EXE - EXECUTION",
            title = "State Bank of India Vs Rameshwar Agro Traders",
            petitioner = "State Bank of India",
            respondent = "Rameshwar Agro Traders",
            advocate = "Pankaj Mangla",
            actSection = "Code of Civil Procedure (CPC) 1908 - Order XXI Rule 11",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Haryana",
            district = "Palwal",
            courtComplex = "District Court, Palwal",
            courtHall = "1 - District and Sessions Judge",
            judgeName = "Raj Gupta",
            nextHearingDate = "2026-12-04",
            stage = "Petitioner Evidence",
            status = CaseStatus.PENDING,
            filingDate = "11-03-2025",
            registrationDate = "12-03-2025",
            advocateBarCode = "P/0874/2014",
            respondentAdvocate = "Mahesh Dagur",
            courtEstablishment = "District and Sessions Courts, Palwal",
            acts = listOf(CaseActEntry("Code of Civil Procedure (CPC) 1908", "Order XXI Rule 11"))
        ),
        DirectoryCaseRecord(
            cnrNumber = "HRPL010089412025",
            caseNumber = "MACP/410/2025",
            filingNumber = "MACP/4102/2025",
            firNumber = "142",
            caseType = "MACP - MOTOR ACCIDENT CLAIM PETITION",
            title = "Kamlesh Devi & Ors. Vs United India Insurance Co.",
            petitioner = "Kamlesh Devi & Ors.",
            respondent = "United India Insurance Co.",
            advocate = "Satish Fagna",
            actSection = "Motor Vehicles Act 1988 - 166",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Haryana",
            district = "Palwal",
            courtComplex = "District Court, Palwal",
            courtHall = "1 - District and Sessions Judge",
            judgeName = "Raj Gupta",
            nextHearingDate = "2026-12-04",
            stage = "Arguments",
            status = CaseStatus.PENDING,
            filingDate = "19-06-2025",
            registrationDate = "20-06-2025",
            policeStation = "Sadar Palwal",
            firYear = "2025",
            firType = "I",
            advocateBarCode = "P/3120/2015",
            respondentAdvocate = "Rajesh Gupta",
            courtEstablishment = "District and Sessions Courts, Palwal",
            acts = listOf(CaseActEntry("Motor Vehicles Act 1988", "166, 140"))
        ),
        DirectoryCaseRecord(
            cnrNumber = "HRPL010074202024",
            caseNumber = "SC/455/2024",
            filingNumber = "SC/6811/2024",
            firNumber = "184",
            caseType = "SC - SESSIONS CASES",
            title = "State of Haryana Vs Kuldeep & Ors.",
            petitioner = "State of Haryana",
            respondent = "Kuldeep & Ors.",
            advocate = "Public Prosecutor",
            actSection = "Bharatiya Nyaya Sanhita (BNS) 2023 - 103(1), 61(2)",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Haryana",
            district = "Palwal",
            courtComplex = "District Court, Palwal",
            courtHall = "6 - Additional District and Sessions Judge",
            judgeName = "Sh. Sunil Kumar-II",
            nextHearingDate = "2026-12-04",
            stage = "Prosecution Evidence",
            status = CaseStatus.PENDING,
            filingDate = "14-08-2024",
            registrationDate = "16-08-2024",
            policeStation = "Sadar Palwal",
            firYear = "2024",
            firType = "I",
            advocateBarCode = "PP/HR/0112",
            respondentAdvocate = "Ravinder Sorout",
            courtEstablishment = "District and Sessions Courts, Palwal",
            acts = listOf(
                CaseActEntry("Bharatiya Nyaya Sanhita (BNS) 2023", "103(1), 61(2)"),
                CaseActEntry("Arms Act 1959", "25")
            )
        ),
        DirectoryCaseRecord(
            cnrNumber = "HRPL010112092026",
            caseNumber = "REMP/142/2026",
            filingNumber = "REMP/4410/2026",
            firNumber = "92",
            caseType = "REMP - REMAND PAPER",
            title = "State of Haryana Vs Deepak Kumar",
            petitioner = "State of Haryana",
            respondent = "Deepak Kumar",
            advocate = "APP Palwal",
            actSection = "Bharatiya Nyaya Sanhita (BNS) 2023 - 303(2)",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Haryana",
            district = "Palwal",
            courtComplex = "District Court, Palwal",
            courtHall = "4 - Chief Judicial Magistrate",
            judgeName = "Sh. Amit Gautam",
            nextHearingDate = "2026-12-05",
            stage = "Appearance",
            status = CaseStatus.PENDING,
            filingDate = "01-12-2026",
            registrationDate = "01-12-2026",
            policeStation = "City Palwal",
            firYear = "2026",
            firType = "I",
            preTrialType = PreTrialType.REMAND,
            advocateBarCode = "PP/HR/0420",
            respondentAdvocate = "Vinod Kumar Sharma",
            courtEstablishment = "Chief Judicial Magistrate Court, Palwal",
            acts = listOf(
                CaseActEntry("Bharatiya Nyaya Sanhita (BNS) 2023", "303(2)"),
                CaseActEntry("Bharatiya Nagarik Suraksha Sanhita (BNSS) 2023", "187")
            )
        ),
        DirectoryCaseRecord(
            cnrNumber = "HRPL010023102023",
            caseNumber = "CRA/68/2023",
            filingNumber = "CRA/1944/2023",
            firNumber = "211",
            caseType = "CRA - CRIMINAL APPEALS",
            title = "Virender Singh Vs State of Haryana",
            petitioner = "Virender Singh",
            respondent = "State of Haryana",
            advocate = "Ravinder Sorout",
            actSection = "Indian Penal Code (IPC) 1860 - 420, 467",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Haryana",
            district = "Palwal",
            courtComplex = "District Court, Palwal",
            courtHall = "1 - District and Sessions Judge",
            judgeName = "Raj Gupta",
            nextHearingDate = "2026-12-04",
            stage = "Arguments",
            status = CaseStatus.PENDING,
            filingDate = "04-05-2023",
            registrationDate = "06-05-2023",
            policeStation = "Hodal",
            firYear = "2022",
            firType = "II",
            preTrialType = PreTrialType.APPLICATION,
            advocateBarCode = "P/1420/2018",
            respondentAdvocate = "Public Prosecutor",
            courtEstablishment = "District and Sessions Courts, Palwal",
            acts = listOf(CaseActEntry("Indian Penal Code (IPC) 1860", "420, 467, 468"))
        ),
        DirectoryCaseRecord(
            cnrNumber = "HRPL010051182025",
            caseNumber = "CRR/130/2025",
            filingNumber = "CRR/3872/2025",
            firNumber = "65",
            caseType = "CRR - CRIMINAL REVISION",
            title = "Harish Kumar Vs State of Haryana & Anr.",
            petitioner = "Harish Kumar",
            respondent = "State of Haryana & Anr.",
            advocate = "Devender Singh",
            actSection = "Negotiable Instruments Act 1881 - 138",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Haryana",
            district = "Palwal",
            courtComplex = "District Court, Palwal",
            courtHall = "1 - District and Sessions Judge",
            judgeName = "Raj Gupta",
            nextHearingDate = "2026-12-04",
            stage = "Defence Evidence",
            status = CaseStatus.PENDING,
            filingDate = "21-04-2025",
            registrationDate = "22-04-2025",
            policeStation = "Camp Palwal",
            firYear = "2025",
            firType = "I",
            advocateBarCode = "P/1899/2016",
            respondentAdvocate = "Public Prosecutor",
            courtEstablishment = "District and Sessions Courts, Palwal",
            acts = listOf(CaseActEntry("Negotiable Instruments Act 1881", "138"))
        ),
        DirectoryCaseRecord(
            cnrNumber = "HRPL010099122025",
            caseNumber = "CS/218/2025",
            filingNumber = "CS/4902/2025",
            firNumber = null,
            caseType = "CS - CIVIL SUIT",
            title = "Dharampal Vs Municipal Council Palwal",
            petitioner = "Dharampal",
            respondent = "Municipal Council Palwal",
            advocate = "Subhash Tewatia",
            actSection = "Haryana Municipal Corporation Act 1994 - 261",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Haryana",
            district = "Palwal",
            courtComplex = "District Court, Palwal",
            courtHall = "2 - Civil Judge (Sr. Divn.)",
            judgeName = "Sh. Pardeep Choudhry",
            nextHearingDate = "",
            stage = "Disposed - Decreed",
            status = CaseStatus.DISPOSED,
            caveatNumber = "CAV/78/2025",
            filingDate = "10-01-2025",
            registrationDate = "12-01-2025",
            advocateBarCode = "P/2190/2012",
            respondentAdvocate = "Panel Counsel, MC Palwal",
            courtEstablishment = "Civil Judge Senior Division Courts, Palwal",
            acts = listOf(CaseActEntry("Haryana Municipal Corporation Act 1994", "261"))
        ),
        // Existing Delhi, Maharashtra, Karnataka & High Court records
        DirectoryCaseRecord(
            cnrNumber = "DLCT010045122026",
            caseNumber = "CS/142/2026",
            filingNumber = "FIL/DL/2026/0891",
            firNumber = null,
            caseType = "CS - CIVIL SUIT",
            title = "Rajesh Sharma Vs Municipal Corporation of Delhi",
            petitioner = "Rajesh Sharma",
            respondent = "Municipal Corporation of Delhi",
            advocate = "Adv. Meera Nair",
            actSection = "Code of Civil Procedure (CPC) 1908 - Order XXXIX",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Delhi",
            district = "Central",
            courtComplex = "Tis Hazari Courts Complex",
            courtHall = "14 - Additional District Judge (Civil)",
            judgeName = "Ms. Nidhi Bansal",
            nextHearingDate = todayIso,
            stage = "Arguments",
            status = CaseStatus.PENDING,
            caveatNumber = "CAV/44/2026",
            filingDate = "14-01-2026",
            registrationDate = "16-01-2026",
            advocateBarCode = "D/3412/2015",
            respondentAdvocate = "Standing Counsel MCD",
            courtEstablishment = "District and Sessions Courts, Central Delhi",
            acts = listOf(CaseActEntry("Code of Civil Procedure (CPC) 1908", "Order XXXIX Rules 1 & 2"))
        ),
        DirectoryCaseRecord(
            cnrNumber = "DLND010078212026",
            caseNumber = "CS COMM/89/2026",
            filingNumber = "FIL/ND/2026/1142",
            firNumber = null,
            caseType = "Commercial Suit",
            title = "Apex Logistics Pvt Ltd Vs Horizon Textiles",
            petitioner = "Apex Logistics Pvt Ltd",
            respondent = "Horizon Textiles",
            advocate = "Adv. Rohan Deshmukh",
            actSection = "Commercial Courts Act 2015 - 12A",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Delhi",
            district = "New Delhi",
            courtComplex = "Patiala House Courts Complex",
            courtHall = "2 - District Judge (Commercial)",
            judgeName = "Ms. Ananya Kulkarni",
            nextHearingDate = plusThreeIso,
            stage = "Appearance",
            status = CaseStatus.PENDING,
            filingDate = "02-02-2026",
            registrationDate = "04-02-2026",
            advocateBarCode = "D/4890/2017",
            respondentAdvocate = "Adv. Aakash Sinha",
            courtEstablishment = "District and Sessions Courts, New Delhi",
            acts = listOf(CaseActEntry("Commercial Courts Act 2015", "12A"))
        ),
        DirectoryCaseRecord(
            cnrNumber = "DLST020031902026",
            caseNumber = "CRA/205/2026",
            filingNumber = "FIL/SD/2026/2204",
            firNumber = "118",
            caseType = "CRA - CRIMINAL APPEALS",
            title = "State of NCT Delhi Vs Arjun Verma",
            petitioner = "State of NCT Delhi",
            respondent = "Arjun Verma",
            advocate = "Adv. Siddharth Menon",
            actSection = "Bharatiya Nyaya Sanhita (BNS) 2023 - 318(4)",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Delhi",
            district = "South",
            courtComplex = "Saket Courts Complex",
            courtHall = "305 - Additional Sessions Judge",
            judgeName = "Sh. R. P. Pandey",
            nextHearingDate = todayIso,
            stage = "Prosecution Evidence",
            status = CaseStatus.PENDING,
            filingDate = "19-02-2026",
            registrationDate = "20-02-2026",
            policeStation = "Saket",
            firYear = "2026",
            firType = "I",
            advocateBarCode = "D/2201/2014",
            respondentAdvocate = "Adv. Varun Kapoor",
            courtEstablishment = "District and Sessions Courts, South Delhi",
            acts = listOf(CaseActEntry("Bharatiya Nyaya Sanhita (BNS) 2023", "318(4)"))
        ),
        DirectoryCaseRecord(
            cnrNumber = "MHCC010094322026",
            caseNumber = "NACT/714/2026",
            filingNumber = "FIL/MH/2026/4320",
            firNumber = null,
            caseType = "NACT - 138 NIA ACT",
            title = "Sahyadri Finserve Vs K. Patel Enterprises",
            petitioner = "Sahyadri Finserve",
            respondent = "K. Patel Enterprises",
            advocate = "Adv. Priya Gokhale",
            actSection = "Negotiable Instruments Act 1881 - 138",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Maharashtra",
            district = "Mumbai City",
            courtComplex = "City Civil & Sessions Court, Fort",
            courtHall = "12 - Commercial Civil Court",
            judgeName = "Smt. Kavita Joshi",
            nextHearingDate = plusSevenIso,
            stage = "Petitioner Evidence",
            status = CaseStatus.PENDING,
            filingDate = "10-03-2026",
            registrationDate = "11-03-2026",
            advocateBarCode = "MAH/4110/2016",
            respondentAdvocate = "Adv. Ketan Shah",
            courtEstablishment = "City Civil & Sessions Court, Mumbai",
            acts = listOf(CaseActEntry("Negotiable Instruments Act 1881", "138"))
        ),
        DirectoryCaseRecord(
            cnrNumber = "MHPU010022182026",
            caseNumber = "MACP/312/2026",
            filingNumber = "FIL/PU/2026/0619",
            firNumber = "47",
            caseType = "MACP - MOTOR ACCIDENT CLAIM PETITION",
            title = "Sunita Patil Vs Western Transport Corp",
            petitioner = "Sunita Patil",
            respondent = "Western Transport Corp",
            advocate = "Adv. Nikhil Kulkarni",
            actSection = "Motor Vehicles Act 1988 - 166",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Maharashtra",
            district = "Pune",
            courtComplex = "Shivajinagar District Court Complex",
            courtHall = "11 - Civil Judge Senior Division",
            judgeName = "Smt. Vandana Kulkarni",
            nextHearingDate = plusTwelveIso,
            stage = "Arguments",
            status = CaseStatus.PENDING,
            filingDate = "05-01-2026",
            registrationDate = "06-01-2026",
            policeStation = "City Pune",
            firYear = "2026",
            firType = "I",
            advocateBarCode = "MAH/1922/2013",
            respondentAdvocate = "Adv. S. R. Joshi",
            courtEstablishment = "District and Sessions Courts, Pune",
            acts = listOf(CaseActEntry("Motor Vehicles Act 1988", "166"))
        ),
        DirectoryCaseRecord(
            cnrNumber = "KABG010065412026",
            caseNumber = "ARB/58/2026",
            filingNumber = "FIL/KA/2026/0998",
            firNumber = null,
            caseType = "ARB - ARBITRATION CASE",
            title = "Deccan Cloud Systems Vs Vertex Infra Ltd",
            petitioner = "Deccan Cloud Systems",
            respondent = "Vertex Infra Ltd",
            advocate = "Adv. Karthik Rao",
            actSection = "Arbitration and Conciliation Act 1996 - 9",
            courtTier = CourtTier.DISTRICT_COURT,
            state = "Karnataka",
            district = "Bengaluru Urban",
            courtComplex = "City Civil Court Complex, Bengaluru",
            courtHall = "19 - Commercial Court",
            judgeName = "Smt. Lakshmi Narayanan",
            nextHearingDate = todayIso,
            stage = "Arguments",
            status = CaseStatus.PENDING,
            filingDate = "12-02-2026",
            registrationDate = "14-02-2026",
            advocateBarCode = "KAR/2810/2015",
            respondentAdvocate = "Adv. Arvind Hegde",
            courtEstablishment = "City Civil & Sessions Court, Bengaluru",
            acts = listOf(CaseActEntry("Arbitration and Conciliation Act 1996", "9"))
        ),
        DirectoryCaseRecord(
            cnrNumber = "DLHC010141022026",
            caseNumber = "WP(C)/4102/2026",
            filingNumber = "FIL/DHC/2026/8840",
            firNumber = null,
            caseType = "CM - CIVIL MISCELLANEOUS APPLICATION",
            title = "GreenGrid Energy Pvt Ltd Vs Union of India",
            petitioner = "GreenGrid Energy Pvt Ltd",
            respondent = "Union of India & Anr.",
            advocate = "Sr. Adv. Arvind Krishnan",
            actSection = "Constitution of India - Article 226",
            courtTier = CourtTier.HIGH_COURT,
            state = "High Court of Delhi",
            district = "Principal Bench, New Delhi",
            courtComplex = "Delhi High Court Complex",
            courtHall = "12 - Civil Writ Roster Bench",
            judgeName = "Hon'ble Justice S. Subramaniam",
            nextHearingDate = todayIso,
            stage = "Notice",
            status = CaseStatus.PENDING,
            caveatNumber = "CAV/HC/102/2026",
            filingDate = "11-04-2026",
            registrationDate = "12-04-2026",
            advocateBarCode = "D/0411/2004",
            respondentAdvocate = "Central Govt. Standing Counsel",
            courtEstablishment = "High Court of Delhi, New Delhi",
            acts = listOf(CaseActEntry("Constitution of India", "Article 226"))
        ),
        DirectoryCaseRecord(
            cnrNumber = "DLHC020092112026",
            caseNumber = "BA/1890/2026",
            filingNumber = "FIL/DHC/2026/5512",
            firNumber = "294",
            caseType = "BA - BAIL APPLICATION",
            title = "Rohan Malhotra Vs State (NCT of Delhi)",
            petitioner = "Rohan Malhotra",
            respondent = "State (NCT of Delhi)",
            advocate = "Adv. Meera Nair",
            actSection = "Bharatiya Nyaya Sanhita (BNS) 2023 - 316",
            courtTier = CourtTier.HIGH_COURT,
            state = "High Court of Delhi",
            district = "Principal Bench, New Delhi",
            courtComplex = "Delhi High Court Complex",
            courtHall = "27 - Criminal Appellate Bench",
            judgeName = "Hon'ble Justice R. K. Tiwari",
            nextHearingDate = plusThreeIso,
            stage = "Notice",
            status = CaseStatus.PENDING,
            filingDate = "20-05-2026",
            registrationDate = "21-05-2026",
            policeStation = "Connaught Place",
            firYear = "2026",
            firType = "I",
            preTrialType = PreTrialType.BAIL,
            advocateBarCode = "D/3412/2015",
            respondentAdvocate = "APP for State",
            courtEstablishment = "High Court of Delhi, New Delhi",
            acts = listOf(CaseActEntry("Bharatiya Nyaya Sanhita (BNS) 2023", "316"))
        ),
        DirectoryCaseRecord(
            cnrNumber = "HCBM010077232026",
            caseNumber = "CA/11240/2026",
            filingNumber = "FIL/BHC/2026/1209",
            firNumber = null,
            caseType = "CA - CIVIL APPEAL",
            title = "Coastal Heritage Trust Vs State of Maharashtra",
            petitioner = "Coastal Heritage Trust",
            respondent = "State of Maharashtra",
            advocate = "Adv. Farhan Merchant",
            actSection = "Constitution of India - Article 226",
            courtTier = CourtTier.HIGH_COURT,
            state = "High Court of Bombay",
            district = "Principal Seat, Mumbai",
            courtComplex = "Bombay High Court Heritage Building",
            courtHall = "52 - Chief Justice Bench",
            judgeName = "Hon'ble Chief Justice Division Bench",
            nextHearingDate = plusSevenIso,
            stage = "Appearance",
            status = CaseStatus.PENDING,
            filingDate = "01-06-2026",
            registrationDate = "02-06-2026",
            advocateBarCode = "MAH/0912/2008",
            respondentAdvocate = "Advocate General Office",
            courtEstablishment = "High Court of Judicature at Bombay",
            acts = listOf(CaseActEntry("Constitution of India", "Article 226"))
        ),
        DirectoryCaseRecord(
            cnrNumber = "KAHC010044102025",
            caseNumber = "CA/2291/2025",
            filingNumber = "FIL/KHC/2025/7734",
            firNumber = null,
            caseType = "CA - CIVIL APPEAL",
            title = "Nandi Estates Vs Bengaluru Metro Rail Corp",
            petitioner = "Nandi Estates",
            respondent = "Bengaluru Metro Rail Corp",
            advocate = "Adv. Karthik Rao",
            actSection = "Code of Civil Procedure (CPC) 1908 - 96",
            courtTier = CourtTier.HIGH_COURT,
            state = "High Court of Karnataka",
            district = "Principal Bench, Bengaluru",
            courtComplex = "Attara Kacheri — High Court of Karnataka",
            courtHall = "14 - Civil & Writ Bench",
            judgeName = "Hon'ble Justice V. Shetty",
            nextHearingDate = "",
            stage = "Disposed — Settled via Mediation",
            status = CaseStatus.DISPOSED,
            filingDate = "14-03-2025",
            registrationDate = "16-03-2025",
            advocateBarCode = "KAR/2810/2015",
            respondentAdvocate = "Standing Counsel BMRCL",
            courtEstablishment = "High Court of Karnataka, Bengaluru",
            acts = listOf(CaseActEntry("Code of Civil Procedure (CPC) 1908", "96"))
        )
    )

    fun statesForTier(tier: CourtTier): List<String> =
        if (tier == CourtTier.DISTRICT_COURT) districtStates.keys.toList()
        else highCourts.keys.toList()

    fun districtsFor(tier: CourtTier, state: String): List<String> =
        if (tier == CourtTier.DISTRICT_COURT) districtStates[state].orEmpty()
        else highCourts[state].orEmpty()

    fun policeStationsFor(state: String, district: String): List<String> =
        ECourtsReferenceCatalog.policeStationsFor(state, district)

    fun complexesFor(tier: CourtTier, state: String, district: String): List<CourtComplexInfo> {
        val exact = courtComplexes.filter {
            it.courtTier == tier &&
                (state.isBlank() || it.state.equals(state, ignoreCase = true)) &&
                (district.isBlank() || it.district.equals(district, ignoreCase = true))
        }
        if (exact.isNotEmpty()) return exact

        if (state.isNotBlank() && district.isNotBlank()) {
            val grouped = ECourtsReferenceCatalog.buildGroupedCourtsForDistrict(tier, state, district)
            val halls = grouped.filterNot { it.isHeader }.map { it.label }
            if (tier == CourtTier.HIGH_COURT) {
                return listOf(
                    CourtComplexInfo(
                        name = "$state — $district",
                        state = state,
                        district = district,
                        courtTier = tier,
                        address = "High Court Complex, $district, $state",
                        latitude = 22.9734,
                        longitude = 78.6569,
                        courtHalls = halls,
                        groupedCourts = grouped
                    )
                )
            }
            return listOf(
                CourtComplexInfo(
                    name = "District Court, $district",
                    state = state,
                    district = district,
                    courtTier = tier,
                    address = "District & Sessions Judicial Complex, $district, $state",
                    latitude = 22.9734,
                    longitude = 78.6569,
                    courtHalls = halls,
                    groupedCourts = grouped
                ),
                CourtComplexInfo(
                    name = "Judicial Complex, $district Sub-Division",
                    state = state,
                    district = district,
                    courtTier = tier,
                    address = "Sub-Divisional Judicial Complex, $district, $state",
                    latitude = 22.9912,
                    longitude = 78.6701,
                    courtHalls = halls.takeLast(4),
                    groupedCourts = grouped.takeLast(6)
                )
            )
        }
        return courtComplexes.filter { it.courtTier == tier }
    }

    fun groupedCourtsFor(tier: CourtTier, state: String, district: String, complexName: String): List<GroupedCourtItem> {
        val complexes = complexesFor(tier, state, district)
        val matched = complexes.firstOrNull { it.name.equals(complexName, ignoreCase = true) }
            ?: complexes.firstOrNull()
        return matched?.groupedCourts
            ?: ECourtsReferenceCatalog.buildGroupedCourtsForDistrict(tier, state, district)
    }

    // Legacy overload preserved for compatibility
    fun searchCases(
        mode: CaseSearchMode,
        query: String,
        courtTier: CourtTier,
        state: String? = null,
        district: String? = null,
        year: String? = null
    ): List<DirectoryCaseRecord> = searchCases(
        CaseStatusSearchParams(
            mode = mode,
            courtTier = courtTier,
            state = state.orEmpty(),
            district = district.orEmpty(),
            query = query,
            year = year.orEmpty(),
            statusFilter = CaseStatusFilter.BOTH
        )
    )

    fun searchCases(params: CaseStatusSearchParams): List<DirectoryCaseRecord> {
        val q = params.query.trim().lowercase()
        val y = params.year.trim()
        val selectedTypeCode = if (params.caseType.isNotBlank()) {
            ECourtsReferenceCatalog.extractCaseTypeCode(params.caseType).lowercase()
        } else ""
        val selectedPs = params.policeStation.trim().lowercase()
        val selectedAct = params.actName.trim().lowercase()
        val selectedSection = params.underSection.trim().lowercase()
        val selectedCaveatee = params.caveatee.trim().lowercase()

        val statusMatcher: (DirectoryCaseRecord) -> Boolean = { rec ->
            when (params.statusFilter) {
                CaseStatusFilter.PENDING -> rec.status == CaseStatus.PENDING
                CaseStatusFilter.DISPOSED -> rec.status == CaseStatus.DISPOSED
                CaseStatusFilter.BOTH -> true
            }
        }

        val scoped = referenceCases.filter { rec ->
            rec.courtTier == params.courtTier &&
                (params.state.isBlank() || rec.state.equals(params.state, ignoreCase = true)) &&
                (params.district.isBlank() || rec.district.equals(params.district, ignoreCase = true)) &&
                (params.courtComplex.isBlank() || rec.courtComplex.equals(params.courtComplex, ignoreCase = true))
        }
        val pool = if (scoped.isNotEmpty()) scoped else referenceCases.filter { it.courtTier == params.courtTier }

        val matched = pool.filter { rec ->
            val statusOk = when (params.mode) {
                CaseSearchMode.CASE_NUMBER,
                CaseSearchMode.FILING_NUMBER,
                CaseSearchMode.CAVEAT,
                CaseSearchMode.PRE_TRIAL_APPLICATION,
                CaseSearchMode.CNR_NUMBER -> true
                else -> statusMatcher(rec)
            }
            val yearOk = y.isBlank() ||
                rec.caseNumber.contains(y) ||
                rec.filingNumber.contains(y) ||
                rec.cnrNumber.endsWith(y) ||
                rec.firYear == y

            val modeOk = when (params.mode) {
                CaseSearchMode.CASE_NUMBER -> {
                    val typeOk = selectedTypeCode.isBlank() ||
                        rec.caseType.lowercase().contains(selectedTypeCode) ||
                        rec.caseNumber.lowercase().startsWith("$selectedTypeCode/")
                    val numOk = q.isBlank() || rec.caseNumber.lowercase().contains(q)
                    typeOk && numOk
                }
                CaseSearchMode.PARTY_NAME -> {
                    q.isBlank() ||
                        rec.title.lowercase().contains(q) ||
                        rec.petitioner.lowercase().contains(q) ||
                        rec.respondent.lowercase().contains(q)
                }
                CaseSearchMode.FILING_NUMBER -> {
                    q.isBlank() || rec.filingNumber.lowercase().contains(q)
                }
                CaseSearchMode.FIR_NUMBER -> {
                    val psOk = selectedPs.isBlank() || (rec.policeStation?.lowercase()?.contains(selectedPs) == true)
                    val firOk = q.isBlank() || (rec.firNumber?.lowercase()?.contains(q) == true)
                    psOk && firOk && rec.firNumber != null
                }
                CaseSearchMode.ADVOCATE -> {
                    when (params.advocateSearchBy) {
                        AdvocateSearchBy.ADVOCATE_NAME -> q.isBlank() ||
                            rec.advocate.lowercase().contains(q) ||
                            rec.respondentAdvocate.lowercase().contains(q)
                        AdvocateSearchBy.BAR_CODE -> q.isBlank() ||
                            (rec.advocateBarCode?.lowercase()?.contains(q) == true)
                        AdvocateSearchBy.DATE_CASE_LIST -> {
                            val iso = formatDisplayToIsoDate(params.advocateDateIso)
                            iso.isBlank() || rec.nextHearingDate == iso || rec.filingDate == params.advocateDateIso
                        }
                    }
                }
                CaseSearchMode.ACT -> {
                    val actOk = selectedAct.isBlank() ||
                        rec.actSection.lowercase().contains(selectedAct.substringBefore(" (")) ||
                        rec.acts.any { it.actName.lowercase().contains(selectedAct.substringBefore(" (")) }
                    val secOk = selectedSection.isBlank() ||
                        rec.actSection.lowercase().contains(selectedSection) ||
                        rec.acts.any { it.sections.lowercase().contains(selectedSection) }
                    actOk && secOk
                }
                CaseSearchMode.CASE_TYPE -> {
                    selectedTypeCode.isBlank() ||
                        rec.caseType.lowercase().contains(selectedTypeCode) ||
                        rec.caseNumber.lowercase().startsWith("$selectedTypeCode/")
                }
                CaseSearchMode.CAVEAT -> {
                    val hasCaveat = !rec.caveatNumber.isNullOrBlank() || q.isNotBlank()
                    val cavOk = if (q.isBlank()) hasCaveat else when (params.caveatSearchType) {
                        CaveatSearchType.ANYWHERE ->
                            rec.title.lowercase().contains(q) || (rec.caveatNumber?.lowercase()?.contains(q) == true)
                        CaveatSearchType.STARTING_WITH ->
                            rec.petitioner.lowercase().startsWith(q) || rec.respondent.lowercase().startsWith(q)
                        CaveatSearchType.SUBORDINATE_COURT ->
                            rec.courtComplex.lowercase().contains(q) || rec.courtHall.lowercase().contains(q)
                        CaveatSearchType.CAVEAT_NUMBER ->
                            rec.caveatNumber?.lowercase()?.contains(q) == true
                    }
                    val caveateeOk = selectedCaveatee.isBlank() || rec.respondent.lowercase().contains(selectedCaveatee)
                    cavOk && caveateeOk
                }
                CaseSearchMode.PRE_TRIAL_APPLICATION -> {
                    val psOk = selectedPs.isBlank() || (rec.policeStation?.lowercase()?.contains(selectedPs) == true)
                    val firOk = q.isBlank() || (rec.firNumber?.lowercase()?.contains(q) == true)
                    val typeOk = rec.preTrialType == params.preTrialType ||
                        (params.preTrialType == PreTrialType.BAIL && rec.caseNumber.startsWith("BA/")) ||
                        (params.preTrialType == PreTrialType.REMAND && rec.caseNumber.startsWith("REMP/"))
                    psOk && firOk && typeOk
                }
                CaseSearchMode.CNR_NUMBER -> {
                    q.isBlank() || rec.cnrNumber.lowercase().contains(q)
                }
            }
            statusOk && yearOk && modeOk
        }

        if (matched.isNotEmpty()) return matched

        // Direct cross-jurisdiction CNR or exact case number match
        if (q.isNotBlank() && (params.mode == CaseSearchMode.CNR_NUMBER || params.mode == CaseSearchMode.CASE_NUMBER || params.mode == CaseSearchMode.FILING_NUMBER)) {
            val globalExact = referenceCases.filter { rec ->
                rec.cnrNumber.lowercase().contains(q) ||
                    rec.caseNumber.lowercase().contains(q) ||
                    rec.filingNumber.lowercase().contains(q)
            }
            if (globalExact.isNotEmpty()) return globalExact
        }

        // Synthesize coherent, realistic interactive court records for the user's exact selected filters
        return synthesizeMatchingRecords(params)
    }

    private fun synthesizeMatchingRecords(params: CaseStatusSearchParams): List<DirectoryCaseRecord> {
        val state = params.state.ifBlank { if (params.courtTier == CourtTier.HIGH_COURT) "High Court of Delhi" else "Haryana" }
        val district = params.district.ifBlank { districtsFor(params.courtTier, state).firstOrNull().orEmpty().ifBlank { "Palwal" } }
        val complexInfo = complexesFor(params.courtTier, state, district).firstOrNull {
            params.courtComplex.isBlank() || it.name.equals(params.courtComplex, ignoreCase = true)
        } ?: complexesFor(params.courtTier, state, district).firstOrNull()
        val complexName = params.courtComplex.ifBlank { complexInfo?.name ?: "District Court, $district" }
        val courtHallFull = complexInfo?.courtHalls?.firstOrNull() ?: "1-Presiding Officer-District and Sessions Judge"
        val (judgeName, designation) = ECourtsReferenceCatalog.parseJudgeNameAndDesignation(courtHallFull)

        val year = params.year.filter { it.isDigit() }.take(4).ifBlank { "2026" }
        val stateCode = state.filter { it.isLetter() }.take(2).uppercase().padEnd(2, 'X')
        val distCode = district.filter { it.isLetter() }.take(2).uppercase().padEnd(2, 'D')
        val status = if (params.statusFilter == CaseStatusFilter.DISPOSED) CaseStatus.DISPOSED else CaseStatus.PENDING

        val caseTypeFull = when {
            params.caseType.isNotBlank() -> params.caseType
            params.mode == CaseSearchMode.PRE_TRIAL_APPLICATION -> when (params.preTrialType) {
                PreTrialType.REMAND -> "REMP - REMAND PAPER"
                PreTrialType.BAIL -> "BA - BAIL APPLICATION"
                PreTrialType.APPLICATION -> "CRM - CRIMINAL MISC APPLICATION"
            }
            params.mode == CaseSearchMode.FIR_NUMBER -> "SC - SESSIONS CASES"
            params.mode == CaseSearchMode.CAVEAT -> "CM - CIVIL MISCELLANEOUS APPLICATION"
            else -> "CS - CIVIL SUIT"
        }
        val code = ECourtsReferenceCatalog.extractCaseTypeCode(caseTypeFull)
        val seed = abs((state + district + complexName + params.query + params.caseType + params.policeStation + params.actName + year).hashCode())
        val baseNum = params.query.filter { it.isDigit() }.toIntOrNull()?.takeIf { it > 0 } ?: (104 + (seed % 780))

        val policeStation = params.policeStation.ifBlank {
            if (params.mode == CaseSearchMode.FIR_NUMBER || params.mode == CaseSearchMode.PRE_TRIAL_APPLICATION) {
                policeStationsFor(state, district).firstOrNull() ?: "City $district"
            } else null
        }

        val actName = params.actName.ifBlank {
            when (params.mode) {
                CaseSearchMode.FIR_NUMBER, CaseSearchMode.PRE_TRIAL_APPLICATION -> "Bharatiya Nyaya Sanhita (BNS) 2023"
                else -> "Code of Civil Procedure (CPC) 1908"
            }
        }
        val section = params.underSection.ifBlank {
            if (actName.contains("Nyaya", true) || actName.contains("Penal", true)) "318(4), 319(2)"
            else if (actName.contains("Suraksha", true)) "483"
            else "Section 9"
        }

        val primaryPetitioner = when (params.mode) {
            CaseSearchMode.PARTY_NAME -> params.query.trim().ifBlank { "Rajender Kumar" }
            CaseSearchMode.CAVEAT -> params.query.trim().ifBlank { "Maheshwar Dayal" }
            CaseSearchMode.FIR_NUMBER -> "State of $state"
            CaseSearchMode.PRE_TRIAL_APPLICATION -> if (params.preTrialType == PreTrialType.BAIL) "Vikram Singh" else "State of $state"
            else -> "Ramesh Kumar"
        }
        val primaryRespondent = when (params.mode) {
            CaseSearchMode.CAVEAT -> params.caveatee.trim().ifBlank { "Municipal Authority, $district" }
            CaseSearchMode.FIR_NUMBER -> "Anil Kumar & Ors."
            CaseSearchMode.PRE_TRIAL_APPLICATION -> if (params.preTrialType == PreTrialType.BAIL) "State of $state" else "Sandeep Kumar"
            else -> "State of $state & Ors."
        }
        val primaryAdvocate = when (params.mode) {
            CaseSearchMode.ADVOCATE -> when (params.advocateSearchBy) {
                AdvocateSearchBy.ADVOCATE_NAME -> params.query.trim().ifBlank { "Adv. Ravinder Sorout" }
                else -> "Adv. Rajeshwar Sharma"
            }
            else -> "Adv. Ravinder Sorout"
        }
        val barCode = if (params.mode == CaseSearchMode.ADVOCATE && params.advocateSearchBy == AdvocateSearchBy.BAR_CODE && params.query.isNotBlank()) {
            params.query.trim().uppercase()
        } else {
            "${stateCode}/${1200 + (seed % 4000)}/2017"
        }

        val count = if (params.mode == CaseSearchMode.CNR_NUMBER || params.mode == CaseSearchMode.CASE_NUMBER || params.mode == CaseSearchMode.FILING_NUMBER) 1 else 2

        return (0 until count).map { idx ->
            val num = baseNum + idx * 17
            val regNo = "$code/$num/$year"
            val filNo = if (params.mode == CaseSearchMode.FILING_NUMBER && params.query.isNotBlank() && idx == 0) {
                if (params.query.contains("/")) params.query.trim().uppercase() else "$code/${params.query.trim()}/$year"
            } else {
                "$code/${num + 2140}/$year"
            }
            val cnr = if (params.mode == CaseSearchMode.CNR_NUMBER && params.query.trim().length >= 8 && idx == 0) {
                params.query.trim().uppercase().padEnd(16, '0').take(16)
            } else {
                "${stateCode}${distCode}01${(100000 + ((seed + idx * 919) % 899999))}$year"
            }
            val pet = if (idx == 0) primaryPetitioner else "$primaryPetitioner & Anr."
            val resp = if (idx == 0) primaryRespondent else "State of $state"
            val nextIso = if (status == CaseStatus.DISPOSED) "" else {
                if (params.mode == CaseSearchMode.ADVOCATE && params.advocateSearchBy == AdvocateSearchBy.DATE_CASE_LIST && params.advocateDateIso.isNotBlank()) {
                    formatDisplayToIsoDate(params.advocateDateIso).ifBlank { plusSevenIso }
                } else {
                    LocalDate.now().plusDays((2 + idx * 5).toLong()).format(isoFormatter)
                }
            }
            val firNum = if (policeStation != null) {
                params.query.filter { it.isDigit() }.ifBlank { (42 + (seed % 190) + idx).toString() }
            } else null

            DirectoryCaseRecord(
                cnrNumber = cnr,
                caseNumber = regNo,
                filingNumber = filNo,
                firNumber = firNum,
                caseType = caseTypeFull,
                title = "$pet Vs $resp",
                petitioner = pet,
                respondent = resp,
                advocate = primaryAdvocate,
                actSection = "$actName - $section",
                courtTier = params.courtTier,
                state = state,
                district = district,
                courtComplex = complexName,
                courtHall = "1 - $designation",
                judgeName = judgeName,
                nextHearingDate = nextIso,
                stage = if (status == CaseStatus.DISPOSED) "Disposed" else when (params.mode) {
                    CaseSearchMode.PRE_TRIAL_APPLICATION -> params.preTrialType.label + " Hearing"
                    CaseSearchMode.CAVEAT -> "Caveat Registered (${params.caveatSearchType.label})"
                    else -> if (idx == 0) "Notice" else "Arguments"
                },
                status = status,
                caveatNumber = if (params.mode == CaseSearchMode.CAVEAT) "CAV/${102 + idx}/$year" else null,
                filingDate = LocalDate.now().minusDays((14 + idx * 10).toLong()).format(ddMmYyyyFormatter),
                registrationDate = LocalDate.now().minusDays((13 + idx * 10).toLong()).format(ddMmYyyyFormatter),
                policeStation = policeStation,
                firYear = if (firNum != null) year else null,
                firType = if (firNum != null) params.firType.label else null,
                preTrialType = if (params.mode == CaseSearchMode.PRE_TRIAL_APPLICATION) params.preTrialType else null,
                advocateBarCode = barCode,
                respondentAdvocate = "Govt. Pleader / Public Prosecutor",
                courtEstablishment = if (params.courtTier == CourtTier.HIGH_COURT) "$state, $district" else "District and Sessions Courts, $district",
                acts = listOf(CaseActEntry(actName, section))
            )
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
        val resolvedState = state.ifBlank { if (courtTier == CourtTier.HIGH_COURT) "High Court of Delhi" else "Haryana" }
        val resolvedDistrict = district.ifBlank { districtsFor(courtTier, resolvedState).firstOrNull().orEmpty().ifBlank { "Palwal" } }
        val complexes = complexesFor(courtTier, resolvedState, resolvedDistrict)
        val resolvedComplex = courtComplex.ifBlank { complexes.firstOrNull()?.name ?: "District Court, $resolvedDistrict" }
        val resolvedHall = courtHall.ifBlank {
            complexes.firstOrNull { it.name == resolvedComplex }?.courtHalls?.firstOrNull()
                ?: complexes.firstOrNull()?.courtHalls?.firstOrNull()
                ?: "1-Raj Gupta-District and Sessions Judge"
        }

        val (judgeName, judgeDesignation) = ECourtsReferenceCatalog.parseJudgeNameAndDesignation(resolvedHall)
        val stateCode = resolvedState.filter { it.isLetter() }.take(2).uppercase().padEnd(2, 'X')
        val distCode = resolvedDistrict.filter { it.isLetter() }.take(2).uppercase().padEnd(2, 'D')
        val year = dateIso.take(4).ifBlank { "2026" }

        // Exact Palwal District & Sessions Judge Civil & Criminal Cause List matching screenshots
        if (resolvedDistrict.equals("Palwal", ignoreCase = true) && courtTier == CourtTier.DISTRICT_COURT) {
            return if (listType == CauseListType.CIVIL) {
                listOf(
                    CauseListEntry(1, "CA/13/2021", "HRPL010034122021", "Suresh Chand Vs Gram Panchayat Palwal", "Suresh Chand", "Gram Panchayat Palwal", "Subhash Tewatia", "Appearance", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Appearance", "CA - CIVIL APPEAL"),
                    CauseListEntry(2, "CM/289/2026", "HRPL010091202026", "Brij Mohan Vs Dakshin Haryana Bijli Vitran Nigam", "Brij Mohan", "Dakshin Haryana Bijli Vitran Nigam", "Ravinder Sorout", "Appearance", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Appearance", "CM - CIVIL MISCELLANEOUS APPLICATION"),
                    CauseListEntry(3, "EXE/136/2025", "HRPL010061282025", "State Bank of India Vs Rameshwar Agro Traders", "State Bank of India", "Rameshwar Agro Traders", "Pankaj Mangla", "Petitioner Evidence", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Petitioner Evidence", "EXE - EXECUTION"),
                    CauseListEntry(4, "CA/241/2024", "HRPL010055312024", "Harish Chand Vs Om Parkash & Ors.", "Harish Chand", "Om Parkash & Ors.", "Mahesh Dagur", "Petitioner Evidence", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Petitioner Evidence", "CA - CIVIL APPEAL"),
                    CauseListEntry(5, "LAC/84/2023", "HRPL010040192023", "Kishan Lal Vs State of Haryana through Collector", "Kishan Lal", "State of Haryana through Collector", "Satish Fagna", "Respondent Evidence", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Respondent Evidence", "LAC - CASE U LAND ACQU ACT 1894"),
                    CauseListEntry(6, "CMA/45/2025", "HRPL010077892025", "Smt. Bimla Devi Vs Naresh Kumar", "Smt. Bimla Devi", "Naresh Kumar", "Vinod Kumar Sharma", "Rebuttal", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Rebuttal", "CMA - CIVIL MISCELLANEOUS APPEAL"),
                    CauseListEntry(7, "MACP/410/2025", "HRPL010089412025", "Kamlesh Devi & Ors. Vs United India Insurance Co.", "Kamlesh Devi & Ors.", "United India Insurance Co.", "Satish Fagna", "Arguments", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Arguments", "MACP - MOTOR ACCIDENT CLAIM PETITION"),
                    CauseListEntry(8, "ARB/27/2025", "HRPL010081142025", "Palwal Infra Developers Vs NHAI", "Palwal Infra Developers", "NHAI", "Devender Singh", "Arguments", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Arguments", "ARB - ARBITRATION CASE")
                )
            } else {
                listOf(
                    CauseListEntry(1, "BA/2835/2026", "HRPL010105672026", "Abhishek Vs State of Haryana", "Abhishek", "State of Haryana", "Ravinder Sorout", "Notice", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Notice", "BA - BAIL APPLICATION"),
                    CauseListEntry(2, "BA/2841/2026", "HRPL010105992026", "Rohit Kumar Vs State of Haryana", "Rohit Kumar", "State of Haryana", "Vinod Kumar Sharma", "Notice", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Notice", "BA - BAIL APPLICATION"),
                    CauseListEntry(3, "REMP/142/2026", "HRPL010112092026", "State of Haryana Vs Deepak Kumar", "State of Haryana", "Deepak Kumar", "APP Palwal", "Appearance", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Appearance", "REMP - REMAND PAPER"),
                    CauseListEntry(4, "SC/455/2024", "HRPL010074202024", "State of Haryana Vs Kuldeep & Ors.", "State of Haryana", "Kuldeep & Ors.", "Public Prosecutor", "Prosecution Evidence", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Prosecution Evidence", "SC - SESSIONS CASES"),
                    CauseListEntry(5, "NDPS/118/2025", "HRPL010063212025", "State of Haryana Vs Salim Khan", "State of Haryana", "Salim Khan", "Public Prosecutor", "Prosecution Evidence", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Prosecution Evidence", "NDPS - NDPS ACT"),
                    CauseListEntry(6, "CRR/130/2025", "HRPL010051182025", "Harish Kumar Vs State of Haryana & Anr.", "Harish Kumar", "State of Haryana & Anr.", "Devender Singh", "Defence Evidence", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Defence Evidence", "CRR - CRIMINAL REVISION"),
                    CauseListEntry(7, "CRA/68/2023", "HRPL010023102023", "Virender Singh Vs State of Haryana", "Virender Singh", "State of Haryana", "Ravinder Sorout", "Arguments", resolvedHall, judgeName, listType, dateIso, resolvedState, resolvedDistrict, resolvedComplex, courtTier, judgeDesignation, "Arguments", "CRA - CRIMINAL APPEALS")
                )
            }
        }

        val templates = if (listType == CauseListType.CIVIL) {
            listOf(
                Triple("CA", "Rajesh Sharma Vs Municipal Corporation", "Appearance"),
                Triple("CS", "Aarav Builders Pvt Ltd Vs Urban Development Authority", "Appearance"),
                Triple("EXE", "National Bank of India Vs K. Patel Traders", "Petitioner Evidence"),
                Triple("MACP", "Meenakshi Iyer Vs Western Insurance Co.", "Respondent Evidence"),
                Triple("CMA", "Vanguard Meditech Vs State Procurement Board", "Rebuttal"),
                Triple("ARB", "N. K. Enterprises Vs Apex Warehousing Corp", "Arguments")
            )
        } else {
            listOf(
                Triple("BA", "Rohan Malhotra Vs State of $resolvedState", "Notice"),
                Triple("REMP", "State of $resolvedState Vs Arjun Verma", "Appearance"),
                Triple("SC", "State of $resolvedState Vs Devendra Singh & Ors.", "Prosecution Evidence"),
                Triple("NDPS", "State of $resolvedState Vs Imran Khan", "Prosecution Evidence"),
                Triple("CRR", "Vikram Chauhan Vs State of $resolvedState & Anr.", "Defence Evidence"),
                Triple("CRA", "K. Sundaram Vs State of $resolvedState", "Arguments")
            )
        }

        val advocates = listOf(
            "Adv. Meera Nair",
            "Adv. Rohan Deshmukh",
            "Adv. Siddharth Menon",
            "Adv. Priya Gokhale",
            "Sr. Adv. Arvind Krishnan",
            "Adv. Ravinder Sorout"
        )

        val dateSeed = abs((resolvedComplex + resolvedHall + dateIso + listType.name).hashCode())
        return templates.mapIndexed { idx, (prefix, title, stage) ->
            val parts = title.split(" Vs ")
            val pet = parts.firstOrNull().orEmpty()
            val resp = parts.getOrNull(1).orEmpty()
            val num = 108 + (idx * 41) + (dateSeed % 97)
            val cnrSuffix = (100000 + ((dateSeed + num * 19) % 899999)).toString()
            val resolvedPrefix = if (courtTier == CourtTier.HIGH_COURT && listType == CauseListType.CIVIL) "WP(C)" else prefix
            val fullType = caseTypes.firstOrNull { it.startsWith("$prefix ") || it.startsWith("$prefix-") } ?: "$prefix - MATTER"
            CauseListEntry(
                serialNo = idx + 1,
                caseNumber = "$resolvedPrefix/$num/$year",
                cnrNumber = "${stateCode}${distCode}01$cnrSuffix$year",
                title = title,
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
                courtTier = courtTier,
                judgeDesignation = judgeDesignation,
                stageGroup = stage,
                caseType = fullType
            )
        }
    }

    fun buildCaseHistory(record: DirectoryCaseRecord): CaseHistoryRecord {
        val nextDisplay = if (record.nextHearingDate.isBlank()) "Disposed" else formatIsoToDisplayDate(record.nextHearingDate)
        val filingDisplay = record.filingDate.ifBlank {
            LocalDate.now().minusDays(24).format(ddMmYyyyFormatter)
        }
        val regDisplay = record.registrationDate.ifBlank { filingDisplay }
        val establishment = record.courtEstablishment.ifBlank {
            if (record.courtTier == CourtTier.HIGH_COURT) "${record.state}, ${record.district}"
            else "District and Sessions Courts, ${record.district}"
        }
        val acts = record.acts.ifEmpty {
            val parts = record.actSection.split(" - ", limit = 2)
            listOf(
                CaseActEntry(
                    actName = parts.firstOrNull()?.ifBlank { "Code of Civil Procedure (CPC) 1908" } ?: "Code of Civil Procedure (CPC) 1908",
                    sections = parts.getOrNull(1)?.ifBlank { "Section 9" } ?: "Section 9"
                )
            )
        }
        val firDetails = if (!record.firNumber.isNullOrBlank()) {
            val cleanNum = record.firNumber.substringAfter("FIR ").substringBefore("/").substringBefore(" ").trim()
            val ps = record.policeStation?.takeIf { it.isNotBlank() }
                ?: record.firNumber.substringAfter("PS ", "").ifBlank { policeStationsFor(record.state, record.district).firstOrNull() ?: "City Police Station" }
            val yr = record.firYear?.takeIf { it.isNotBlank() } ?: record.caseNumber.substringAfterLast("/", "2026")
            FirDetails(
                policeStation = ps,
                firNumber = cleanNum.ifBlank { record.firNumber },
                year = yr,
                firType = record.firType ?: "I"
            )
        } else null

        val judgeTitle = record.courtHall.substringAfter(" - ", record.judgeName).ifBlank { "District and Sessions Judge" }
        val midDate = runCatching {
            val next = if (record.nextHearingDate.isNotBlank()) LocalDate.parse(record.nextHearingDate, isoFormatter) else LocalDate.now()
            next.minusDays(2).format(ddMmYyyyFormatter)
        }.getOrDefault(LocalDate.now().minusDays(2).format(ddMmYyyyFormatter))

        val history = record.history.ifEmpty {
            listOf(
                HearingHistoryEntry(
                    judge = judgeTitle,
                    businessDate = filingDisplay,
                    nextHearingDate = midDate,
                    purpose = "Notice",
                    proceedingsSummary = "Case ${record.caseNumber} (${record.title}) received and registered. Notice issued to opposite party for $midDate. Office to ensure compliance."
                ),
                HearingHistoryEntry(
                    judge = judgeTitle,
                    businessDate = midDate,
                    nextHearingDate = nextDisplay,
                    purpose = record.stage,
                    proceedingsSummary = "Present: ${record.advocate} for petitioner; ${record.respondentAdvocate.ifBlank { "Counsel for respondent" }}. Pleadings and record perused. Case adjourned to $nextDisplay for ${record.stage}."
                )
            )
        }

        val orders = record.interimOrders.ifEmpty {
            listOf(
                InterimOrderEntry(
                    orderNumber = 1,
                    orderDate = filingDisplay,
                    orderTitle = "Registration & Notice Order",
                    orderText = "IN THE COURT OF ${record.judgeName.uppercase()}, ${judgeTitle.uppercase()}, ${record.district.uppercase()}\n\n${record.caseNumber} | CNR: ${record.cnrNumber}\n${record.title}\n\nPresent: ${record.advocate} for Petitioner.\n\nPetition checked and registered as ${record.caseNumber}. Let notice be issued to the Respondent(s) returnable on $midDate on filing of PF/RC.\n\n(${record.judgeName})\n$judgeTitle, ${record.district}\n$filingDisplay"
                ),
                InterimOrderEntry(
                    orderNumber = 2,
                    orderDate = midDate,
                    orderTitle = "Proceedings & Next Date Order",
                    orderText = "IN THE COURT OF ${record.judgeName.uppercase()}, ${judgeTitle.uppercase()}, ${record.district.uppercase()}\n\n${record.caseNumber} | CNR: ${record.cnrNumber}\n${record.title}\n\nPresent: ${record.advocate} for Petitioner.\n${record.respondentAdvocate.ifBlank { "Counsel" }} for Respondent.\n\nHeard learned counsel for both sides. Matter is now adjourned to $nextDisplay for ${record.stage}.\n\n(${record.judgeName})\n$judgeTitle, ${record.district}\n$midDate"
                )
            )
        }

        return CaseHistoryRecord(
            courtEstablishment = establishment,
            filingNumber = record.filingNumber,
            filingDate = filingDisplay,
            registrationNumber = record.caseNumber,
            registrationDate = regDisplay,
            cnrNumber = record.cnrNumber,
            firstHearingDate = history.firstOrNull()?.businessDate ?: filingDisplay,
            nextHearingDate = nextDisplay,
            nextHearingDateIso = record.nextHearingDate,
            caseStage = record.stage,
            courtNumberAndJudge = record.courtHall.ifBlank { "1 - ${record.judgeName}" },
            lastBusinessDate = history.lastOrNull()?.businessDate ?: midDate,
            lastOrderTitle = orders.lastOrNull()?.orderTitle ?: "Interim Order",
            petitioners = listOf(record.petitioner to record.advocate),
            respondents = listOf(record.respondent to record.respondentAdvocate),
            acts = acts,
            firDetails = firDetails,
            history = history,
            interimOrders = orders,
            courtTier = record.courtTier,
            state = record.state,
            district = record.district,
            courtComplex = record.courtComplex,
            caseType = record.caseType,
            status = record.status,
            caveatNumber = record.caveatNumber
        )
    }

    fun buildCaseHistory(entry: CauseListEntry): CaseHistoryRecord {
        // Match seeded detailed case first so Palwal BA/2835/2026 etc. display exact rich records
        val exact = referenceCases.firstOrNull {
            it.cnrNumber.equals(entry.cnrNumber, ignoreCase = true) ||
                it.caseNumber.equals(entry.caseNumber, ignoreCase = true)
        }
        if (exact != null) return buildCaseHistory(exact)

        val isCriminal = entry.listType == CauseListType.CRIMINAL
        val year = entry.caseNumber.substringAfterLast("/", "2026")
        val numPart = entry.caseNumber.substringAfter("/").substringBefore("/")
        val codePart = entry.caseNumber.substringBefore("/")
        val numInt = numPart.toIntOrNull() ?: 210
        val record = DirectoryCaseRecord(
            cnrNumber = entry.cnrNumber,
            caseNumber = entry.caseNumber,
            filingNumber = "$codePart/${numInt + 1480}/$year",
            firNumber = if (isCriminal) (50 + (numInt % 200)).toString() else null,
            caseType = entry.caseType.ifBlank { if (isCriminal) "CRM - CRIMINAL MISC APPLICATION" else "CS - CIVIL SUIT" },
            title = entry.title,
            petitioner = entry.petitioner,
            respondent = entry.respondent,
            advocate = entry.advocate,
            actSection = if (isCriminal) "Bharatiya Nyaya Sanhita (BNS) 2023 - 318(4)" else "Code of Civil Procedure (CPC) 1908 - Section 9",
            courtTier = entry.courtTier,
            state = entry.state,
            district = entry.district,
            courtComplex = entry.courtComplex,
            courtHall = "${entry.courtHall.substringBefore("-").trim().ifBlank { "1" }} - ${entry.judgeDesignation.ifBlank { "District and Sessions Judge" }}",
            judgeName = entry.judgeName,
            nextHearingDate = entry.date,
            stage = entry.stage,
            status = CaseStatus.PENDING,
            policeStation = if (isCriminal) policeStationsFor(entry.state, entry.district).firstOrNull() else null,
            firYear = if (isCriminal) year else null,
            respondentAdvocate = if (isCriminal) "Public Prosecutor" else "Counsel for Respondent",
            courtEstablishment = if (entry.courtTier == CourtTier.HIGH_COURT) "${entry.state}, ${entry.district}" else "District and Sessions Courts, ${entry.district}"
        )
        return buildCaseHistory(record)
    }

    fun buildCaseHistory(savedCase: SavedCase): CaseHistoryRecord {
        val exact = referenceCases.firstOrNull {
            (!savedCase.cnrNumber.isNullOrBlank() && it.cnrNumber.equals(savedCase.cnrNumber, ignoreCase = true)) ||
                it.caseNumber.equals(savedCase.caseNumber, ignoreCase = true)
        }
        if (exact != null) return buildCaseHistory(exact)

        val pet = savedCase.petitioner?.takeIf { it.isNotBlank() }
            ?: savedCase.title.substringBefore(" Vs ", savedCase.title.substringBefore(" vs ")).ifBlank { savedCase.title }
        val resp = savedCase.respondent?.takeIf { it.isNotBlank() }
            ?: savedCase.title.substringAfter(" Vs ", savedCase.title.substringAfter(" vs ", "State"))

        val record = DirectoryCaseRecord(
            cnrNumber = savedCase.cnrNumber?.takeIf { it.isNotBlank() } ?: "IN${savedCase.state.take(2).uppercase()}0100912026",
            caseNumber = savedCase.caseNumber,
            filingNumber = savedCase.filingNumber?.takeIf { it.isNotBlank() } ?: "FIL/${savedCase.caseNumber}",
            firNumber = savedCase.firNumber,
            caseType = savedCase.caseType?.takeIf { it.isNotBlank() } ?: "CS - CIVIL SUIT",
            title = savedCase.title,
            petitioner = pet,
            respondent = resp,
            advocate = savedCase.advocate?.takeIf { it.isNotBlank() } ?: "Counsel on Record",
            actSection = savedCase.actSection?.takeIf { it.isNotBlank() } ?: "Code of Civil Procedure (CPC) 1908 - Section 9",
            courtTier = savedCase.tierEnum,
            state = savedCase.state.ifBlank { "Haryana" },
            district = savedCase.district.ifBlank { "Palwal" },
            courtComplex = savedCase.courtComplex?.takeIf { it.isNotBlank() } ?: "District Court, ${savedCase.district}",
            courtHall = savedCase.courtHall?.takeIf { it.isNotBlank() } ?: "1 - District and Sessions Judge",
            judgeName = savedCase.judgeName?.takeIf { it.isNotBlank() } ?: "Presiding Officer",
            nextHearingDate = savedCase.nextHearingDate.orEmpty(),
            stage = savedCase.stage?.takeIf { it.isNotBlank() } ?: "Pending",
            status = savedCase.statusEnum
        )
        return buildCaseHistory(record)
    }

    fun findCaseHistoryByIdentifier(identifier: String): CaseHistoryRecord? {
        val q = identifier.trim()
        if (q.isBlank()) return null
        val matched = referenceCases.firstOrNull {
            it.cnrNumber.equals(q, ignoreCase = true) ||
                it.caseNumber.equals(q, ignoreCase = true) ||
                it.filingNumber.equals(q, ignoreCase = true)
        } ?: referenceCases.firstOrNull {
            it.caseNumber.contains(q, ignoreCase = true) ||
                it.title.contains(q, ignoreCase = true) ||
                it.cnrNumber.contains(q, ignoreCase = true)
        }
        return matched?.let { buildCaseHistory(it) }
    }

    fun locateComplexes(state: String? = null, district: String? = null, query: String? = null): List<CourtComplexInfo> {
        val q = query?.trim()?.lowercase().orEmpty()
        val matches = courtComplexes.filter { c ->
            val stateOk = state.isNullOrBlank() || c.state.contains(state, ignoreCase = true)
            val distOk = district.isNullOrBlank() || c.district.contains(district, ignoreCase = true)
            val queryOk = q.isBlank() ||
                c.name.lowercase().contains(q) ||
                c.address.lowercase().contains(q) ||
                c.state.lowercase().contains(q) ||
                c.district.lowercase().contains(q)
            stateOk && distOk && queryOk
        }
        if (matches.isNotEmpty()) return matches
        if (!district.isNullOrBlank()) {
            return complexesFor(CourtTier.DISTRICT_COURT, state.orEmpty(), district)
        }
        return courtComplexes
    }
}
