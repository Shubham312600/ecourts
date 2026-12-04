package com.example.data

object ECourtsReferenceCatalog {

    // All 66 Official eCourts Case Types matching the reference directory
    val officialCaseTypes: List<String> = listOf(
        "446 CRPC - PROCEEDINGS 446 CRPC",
        "APP - APPLICATION",
        "ARB - ARBITRATION CASE",
        "BA - BAIL APPLICATION",
        "CA - CIVIL APPEAL",
        "CA / OBJ - Cross Appeal / Objection",
        "CHA - CHALLAN ACT",
        "CHI - CHALLAN IPC",
        "CM - CIVIL MISCELLANEOUS APPLICATION",
        "CMA - CIVIL MISCELLANEOUS APPEAL",
        "COMA - COMPLAINT ACT",
        "COMI - COMPLAINT IPC",
        "Commercial Suit",
        "Commercial Appeal",
        "CR - CIVIL REVISION",
        "CRA - CRIMINAL APPEALS",
        "CRM - CRIMINAL MISC APPLICATION",
        "CRMP - CRIMINAL MISC PROCEEDINGS",
        "CRR - CRIMINAL REVISION",
        "CS - CIVIL SUIT",
        "CS37 - SUIT U/O XXXVII OF C.P.C.",
        "DMC - DIVORCE AND MATRIMONIAL CASES",
        "ELC - ELECTRICITY ACT",
        "EP - ELECTION PETITION",
        "EXE - EXECUTION",
        "F54 - Form 54",
        "FD - FINAL DECREE",
        "GW - GUARDIANS AND WARDS CASE",
        "HAMA - Hindu Adoption and maintenance Act",
        "HMA - HINDU MARRIAGE ACT",
        "HRY MC ACT - HARYANA MUNICIPAL CORPN ACT",
        "INDIG - PAUPER APPLICATION",
        "INDIGA - PAUPER APPEAL",
        "INSO - INSOLVENCY",
        "IT ACT",
        "JJB - JUVENILE",
        "LAC - CASE U LAND ACQU ACT 1894",
        "MACM - MOTOR ACCIDENT CLAIM MISC PET",
        "MACP - MOTOR ACCIDENT CLAIM PETITION",
        "MHA - MENTAL HEALTH ACT",
        "MNT125 - MAINTAINANCE U/S 125 CR. P.C.",
        "MPL - DECL U MUSLIM PRSNL LAW 1937",
        "MPLA - APL U MUSLIM PERSONAL LAW 1937",
        "NACT - 138 NIA ACT",
        "NDPS - NDPS ACT",
        "NI ACT - Negotiable Act",
        "OBJ - OBJECTION",
        "PC - CORRUPTION ACT",
        "PETITION OF ELC.ACT U/S 154(5)",
        "PFA - CASES U PRVTN OF FOOD ADLTRTN",
        "PFC - PUNJAB FINANCIAL CORP",
        "PRI - APLCT U/O 31 OF PUN RLF INDEBT",
        "PROB - PROBATE CASE",
        "RA - RENT APPEAL",
        "REMP - REMAND PAPER",
        "RENT - RENT APPLICATION",
        "REW - REVIEW APPLICATION",
        "SC - SESSIONS CASES",
        "SUCC - SUCCESSION CASE",
        "SUMM - SUMMARY CASES",
        "TA - TRANSFER APPLICATION",
        "TELA - TELEPHONE ACT",
        "TRF - TRAFFIC CASES",
        "TRUA - 7 TRUST ACT",
        "UCR - UNTRACE/CANCELLATION REPORT",
        "WKF - WAKF ACT"
    )

    // Comprehensive Indian Acts catalog for Search by Act Type
    val indianActs: List<String> = listOf(
        "Bharatiya Nyaya Sanhita (BNS) 2023",
        "Bharatiya Nagarik Suraksha Sanhita (BNSS) 2023",
        "Bharatiya Sakshya Adhiniyam (BSA) 2023",
        "Indian Penal Code (IPC) 1860",
        "Code of Criminal Procedure (CrPC) 1973",
        "Code of Civil Procedure (CPC) 1908",
        "Negotiable Instruments Act 1881",
        "Motor Vehicles Act 1988",
        "Narcotic Drugs and Psychotropic Substances (NDPS) Act 1985",
        "Hindu Marriage Act 1955",
        "Hindu Adoption and Maintenance Act 1956",
        "Arbitration and Conciliation Act 1996",
        "Commercial Courts Act 2015",
        "Constitution of India",
        "Electricity Act 2003",
        "Information Technology Act 2000",
        "Prevention of Corruption Act 1988",
        "Arms Act 1959",
        "Protection of Children from Sexual Offences (POCSO) Act 2012",
        "Protection of Women from Domestic Violence Act 2005",
        "SC and ST (Prevention of Atrocities) Act 1989",
        "Land Acquisition Act 1894",
        "Right to Fair Compensation and Transparency in Land Acquisition Act 2013",
        "Specific Relief Act 1963",
        "Indian Contract Act 1872",
        "Transfer of Property Act 1882",
        "Indian Succession Act 1925",
        "Guardians and Wards Act 1890",
        "Haryana Municipal Corporation Act 1994",
        "Haryana Urban (Control of Rent and Eviction) Act 1973",
        "Punjab Excise Act 1914",
        "Essential Commodities Act 1955",
        "Prevention of Food Adulteration Act 1954",
        "Consumer Protection Act 2019",
        "Insolvency and Bankruptcy Code 2016",
        "Waqf Act 1995",
        "Juvenile Justice (Care and Protection of Children) Act 2015",
        "Mental Healthcare Act 2017",
        "Muslim Personal Law (Shariat) Application Act 1937",
        "Indian Telegraph Act 1885",
        "Indian Trusts Act 1882"
    )

    // Exact 77 Haryana / Palwal / NCR Police Stations from official eCourts directory
    val palwalNcrPoliceStations: List<String> = listOf(
        "Adarsh Nagar Faridabad",
        "Badsahpur",
        "Bahin",
        "BALLABHGARH CITY",
        "BALLABHGARH SADAR",
        "BAPOLI PANIPAT",
        "Beri Jhajjar",
        "Bhondsi",
        "BHUPANI",
        "BILASPUR",
        "BPTP FARIDABAD",
        "Camp Palwal",
        "Chandhat",
        "CHHAINSA",
        "City Jhajjar",
        "City Palwal",
        "Cyber Crime",
        "DABUA",
        "DHAUJ FARIDABAD",
        "DLF Phase I GURGAON",
        "FARIDABAD CENTRAL",
        "FARIDABAD KOTWALI",
        "FARIDABAD N.I.T.",
        "FARIDABAD OLD",
        "FURRUKH NAGAR",
        "Gadpuri",
        "GRP Faridabad",
        "GRP Palwal",
        "GURGAON SADAR",
        "Hassanpur",
        "Hathin",
        "Hodal",
        "HSEnB",
        "I And P Faridabad",
        "KALANAUR ROHTAK",
        "Kharkhoda Sonipat",
        "KHERIPUL FARIDABAD",
        "Kherki daula Gurugram",
        "KUNDLI",
        "Manesar",
        "MUJESAR FARIDABAD",
        "Mundkati",
        "MURTHAL",
        "PALLA FARIDABAD",
        "PATAUDI",
        "P.P Amarpur",
        "P.P Bhawan Kund",
        "P.S. Women Palwal",
        "RPF Palwal",
        "Sadar Jhajjar",
        "Sadar Palwal",
        "SAMPLA",
        "Sanoli Panipat",
        "SARAI KHAWAJA FARIDABAD",
        "SARAN FARIDABAD",
        "SECTOR-17 Faridabad",
        "Sector 29 Panipat",
        "SECTOR-31 FARIDABAD",
        "Sector-50 Gurugram",
        "Sector 55/56 GURGAON",
        "SECTOR-58 Faridabad",
        "SECTOR-65 GURUGRAM",
        "Sector-6 Bahadurgarh",
        "Sector-7 GURUGRAM",
        "SECTOR-8 Faridabad",
        "Sector-9A Gurugram",
        "S.G.M. Nagar Faridabad",
        "Shivaji Colony Rohtak",
        "SOHNA",
        "SONIPAT SADAR",
        "SURAJ KUND",
        "SVB Faridabad",
        "SVB GURGAON",
        "TIGAON",
        "TRAFFIC",
        "Traffic Faridabad",
        "Uttawar"
    )

    private val delhiPoliceStations: List<String> = listOf(
        "Connaught Place",
        "Cyber Police Station Central",
        "Cyber Police Station South",
        "Civil Lines",
        "Hauz Khas",
        "Kamla Market",
        "Karol Bagh",
        "Kotwali",
        "Lajpat Nagar",
        "Mehrauli",
        "Paharganj",
        "Parliament Street",
        "Patel Nagar",
        "Saket",
        "Subzi Mandi",
        "Tilak Marg",
        "Vasant Kunj North"
    )

    fun policeStationsFor(state: String, district: String): List<String> {
        if (state.equals("Haryana", ignoreCase = true) || district.equals("Palwal", ignoreCase = true)) {
            return palwalNcrPoliceStations
        }
        if (state.contains("Delhi", ignoreCase = true)) {
            return delhiPoliceStations
        }
        val cleanDistrict = district.ifBlank { state.ifBlank { "Central" } }
        return listOf(
            "City $cleanDistrict",
            "Sadar $cleanDistrict",
            "Civil Lines $cleanDistrict",
            "Cyber Crime $cleanDistrict",
            "Kotwali $cleanDistrict",
            "P.S. Women $cleanDistrict",
            "Traffic $cleanDistrict",
            "GRP $cleanDistrict",
            "Cantt $cleanDistrict",
            "Industrial Area $cleanDistrict",
            "Sector-1 $cleanDistrict",
            "Economic Offences Wing $cleanDistrict"
        )
    }

    // Exact 3-division official grouped courts for District Court, Palwal matching eCourts Services directory
    val palwalDistrictCourtGrouped: List<GroupedCourtItem> = listOf(
        GroupedCourtItem("--------District and Session Court, Palwal--------", isHeader = true),
        GroupedCourtItem("1-Raj Gupta-District and Sessions Judge"),
        GroupedCourtItem("5-Ms.Payal Mittal-Principal Judge- Family Court"),
        GroupedCourtItem("6-Sh. Sunil Kumar-II-Additional District and Sessions Judge"),
        GroupedCourtItem("13-Dr. Tayyab Hussain-Additional District and Sessions Judge"),
        GroupedCourtItem("14-Ms. Sukirti-Additional District and Sessions Judge"),
        GroupedCourtItem("15-Sh. Prateek Jain-Additional District and Sessions Judge"),
        GroupedCourtItem("21-Sh. Hem Raj Mittal-Additional District and Sessions Judge"),
        GroupedCourtItem("--------Civil Judge Senior Division, Palwal--------", isHeader = true),
        GroupedCourtItem("1-Ms. Anjali Jain-Civil Judge (Senior Division)"),
        GroupedCourtItem("2-Ms.Mansi Dhiman-Additional Civil Judge (Senior Division)"),
        GroupedCourtItem("4-Ms. Aakriti Verma-Civil Judge (Junior Division)"),
        GroupedCourtItem("10-Ms.Sakshi Saini-Civil Judge (Junior Division)"),
        GroupedCourtItem("11-Ms.Seema-Additional Civil Judge (Senior Division)"),
        GroupedCourtItem("16-Sh.Chanderkant Yadav-Civil Judge (Junior Division)"),
        GroupedCourtItem("18-Sh. Devansh Kumar Singh-Civil Judge (Junior Division)"),
        GroupedCourtItem("19-Ms. Bipasha Khatana-Civil Judge (Junior Division)"),
        GroupedCourtItem("20-Ms. Shashi Himshikha-Civil Judge (Junior Division)"),
        GroupedCourtItem("22-Ms. Divya Kalia-Civil Judge (Junior Division)"),
        GroupedCourtItem("--------Chief Judicial Magistrate, Palwal--------", isHeader = true),
        GroupedCourtItem("1-Ms. Anjali Jain-Additional Chief Judicial Magistrate"),
        GroupedCourtItem("2-Ms.Mansi Dhiman-Chief Judicial Magistrate"),
        GroupedCourtItem("4-Ms. Aakriti Verma-Judicial Magistrate - Ist Class"),
        GroupedCourtItem("10-Ms.Sakshi Saini-Judicial Magistrate - Ist Class"),
        GroupedCourtItem("11-Ms.Seema-Principal Magistrate Juvenile Justice Board"),
        GroupedCourtItem("16-Sh.Chanderkant Yadav-Judicial Magistrate - Ist Class"),
        GroupedCourtItem("18-Sh. Devansh Kumar Singh-Judicial Magistrate - Ist Class"),
        GroupedCourtItem("19-Ms. Bipasha Khatana-Judicial Magistrate - Ist Class"),
        GroupedCourtItem("20-Ms. Shashi Himshikha-Judicial Magistrate - Ist Class"),
        GroupedCourtItem("22-Ms. Divya Kalia-Judicial Magistrate - Ist Class")
    )

    val hodalComplexGrouped: List<GroupedCourtItem> = listOf(
        GroupedCourtItem("--------Civil Judge Senior Division, Hodal--------", isHeader = true),
        GroupedCourtItem("1-Sh. Ravinder Kumar-Addl. Civil Judge (Sr. Divn.), Hodal"),
        GroupedCourtItem("2-Ms. Neha Sharma-Civil Judge (Jr. Divn.), Hodal"),
        GroupedCourtItem("--------Sub Divisional Judicial Magistrate, Hodal--------", isHeader = true),
        GroupedCourtItem("3-Sh. Ravinder Kumar-Sub Divisional Judicial Magistrate, Hodal"),
        GroupedCourtItem("4-Ms. Neha Sharma-Judicial Magistrate Ist Class, Hodal")
    )

    val hathinComplexGrouped: List<GroupedCourtItem> = listOf(
        GroupedCourtItem("--------Civil Judge Senior Division, Hathin--------", isHeader = true),
        GroupedCourtItem("1-Sh. Manoj Kumar-Addl. Civil Judge (Sr. Divn.), Hathin"),
        GroupedCourtItem("2-Ms. Pooja Verma-Civil Judge (Jr. Divn.), Hathin"),
        GroupedCourtItem("--------Sub Divisional Judicial Magistrate, Hathin--------", isHeader = true),
        GroupedCourtItem("3-Sh. Manoj Kumar-Sub Divisional Judicial Magistrate, Hathin"),
        GroupedCourtItem("4-Ms. Pooja Verma-Judicial Magistrate Ist Class, Hathin")
    )

    fun buildGroupedCourtsForDistrict(tier: CourtTier, state: String, district: String): List<GroupedCourtItem> {
        if (tier == CourtTier.HIGH_COURT) {
            val bench = district.ifBlank { "Principal Bench" }
            return listOf(
                GroupedCourtItem("--------Division Benches, $bench--------", isHeader = true),
                GroupedCourtItem("1-Hon'ble Chief Justice Division Bench-Court No. 1"),
                GroupedCourtItem("2-Hon'ble Justice R. K. Verma & Bench-Court No. 4"),
                GroupedCourtItem("--------Single Benches (Civil & Writ), $bench--------", isHeader = true),
                GroupedCourtItem("12-Hon'ble Justice S. Subramaniam-Civil Writ Bench"),
                GroupedCourtItem("18-Hon'ble Justice A. K. Deshmukh-Commercial Division"),
                GroupedCourtItem("--------Single Benches (Criminal), $bench--------", isHeader = true),
                GroupedCourtItem("27-Hon'ble Justice R. K. Tiwari-Criminal Appellate Bench"),
                GroupedCourtItem("34-Hon'ble Justice N. K. Kapoor-Bail & Quashing Roster")
            )
        }
        val d = district.ifBlank { state.ifBlank { "District" } }
        return listOf(
            GroupedCourtItem("--------District and Session Court, $d--------", isHeader = true),
            GroupedCourtItem("1-Sh. Rajeshwar Singh-District and Sessions Judge"),
            GroupedCourtItem("2-Ms. Meenakshi Verma-Principal Judge- Family Court"),
            GroupedCourtItem("3-Sh. Devendra Kumar-Additional District and Sessions Judge"),
            GroupedCourtItem("4-Ms. Anjali Deshpande-Additional District and Sessions Judge"),
            GroupedCourtItem("--------Civil Judge Senior Division, $d--------", isHeader = true),
            GroupedCourtItem("5-Sh. Vivek Malhotra-Civil Judge (Sr. Divn.)"),
            GroupedCourtItem("6-Ms. Sunita Rao-Addl. Civil Judge (Sr. Divn.)"),
            GroupedCourtItem("7-Sh. K. N. Tiwari-Civil Judge (Jr. Divn.)"),
            GroupedCourtItem("--------Chief Judicial Magistrate, $d--------", isHeader = true),
            GroupedCourtItem("8-Sh. Arvind Joshi-Chief Judicial Magistrate"),
            GroupedCourtItem("9-Ms. Priya Menon-Addl. Chief Judicial Magistrate"),
            GroupedCourtItem("10-Sh. Rohit Chauhan-Judicial Magistrate Ist Class")
        )
    }

    fun parseJudgeNameAndDesignation(courtSelection: String): Pair<String, String> {
        val parts = courtSelection.split("-").map { it.trim() }.filter { it.isNotEmpty() }
        return when {
            parts.size >= 3 && parts[0].all { it.isDigit() } -> {
                parts[1] to parts.drop(2).joinToString(" - ")
            }
            parts.size == 2 -> {
                parts[0] to parts[1]
            }
            else -> {
                courtSelection to "Presiding Officer"
            }
        }
    }

    fun extractCaseTypeCode(caseTypeLabel: String): String {
        val trimmed = caseTypeLabel.trim()
        if (trimmed.isBlank()) return "CS"
        val dashIdx = trimmed.indexOf(" - ")
        if (dashIdx > 0) return trimmed.substring(0, dashIdx).trim()
        val parenStart = trimmed.indexOf('(')
        val parenEnd = trimmed.indexOf(')')
        if (parenStart in 0 until parenEnd) {
            return trimmed.substring(parenStart + 1, parenEnd).trim()
        }
        return trimmed.take(10).uppercase()
    }
}
