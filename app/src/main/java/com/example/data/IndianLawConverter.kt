package com.example.data

enum class LawCodePair(val label: String, val oldCode: String, val newCode: String) {
    ALL("All Laws", "IPC / CrPC / IEA", "BNS / BNSS / BSA"),
    IPC_BNS("IPC ↔ BNS", "IPC 1860", "BNS 2023"),
    CRPC_BNSS("CrPC ↔ BNSS", "CrPC 1973", "BNSS 2023"),
    IEA_BSA("IEA ↔ BSA", "IEA 1872", "BSA 2023")
}

data class LawSectionMapping(
    val pair: LawCodePair,
    val oldSection: String,
    val newSection: String,
    val title: String,
    val punishmentOrEffect: String,
    val keyChanges: String,
    val tags: String = ""
)

/**
 * Offline courtroom reference & bi-directional section converter for India's
 * Bharatiya Nyaya Sanhita (BNS 2023), Bharatiya Nagarik Suraksha Sanhita (BNSS 2023),
 * and Bharatiya Sakshya Adhiniyam (BSA 2023) mapped against IPC 1860, CrPC 1973, and IEA 1872.
 */
object IndianLawConverter {

    val entries: List<LawSectionMapping> = listOf(
        // ─── IPC 1860 ↔ BNS 2023 ────────────────────────────────────────────────
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 34",
            newSection = "BNS 3(5)",
            title = "Acts done by several persons in furtherance of common intention",
            punishmentOrEffect = "Joint criminal liability",
            keyChanges = "Consolidated under General Explanations Section 3(5) BNS; substantive principle unchanged.",
            tags = "common intention joint liability"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 107 / 109",
            newSection = "BNS 45 / 49",
            title = "Abetment of a thing & punishment of abetment",
            punishmentOrEffect = "Same punishment as offence abetted",
            keyChanges = "Renumbered into Chapter IV BNS; explicitly covers abetment outside India (BNS 48).",
            tags = "abetment instigation conspiracy"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 120B",
            newSection = "BNS 61(2)",
            title = "Punishment of criminal conspiracy",
            punishmentOrEffect = "Same as abetment or up to 6 months / fine",
            keyChanges = "Definition (120A) and punishment (120B) merged into single Section 61 BNS.",
            tags = "conspiracy criminal conspiracy"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 124A",
            newSection = "BNS 152",
            title = "Acts endangering sovereignty, unity and integrity of India (replaced Sedition)",
            punishmentOrEffect = "Life imprisonment or up to 7 years + fine",
            keyChanges = "Term 'Sedition' removed; explicitly covers electronic communication and financial means promoting secession or armed rebellion.",
            tags = "sedition sovereignty unity"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 143 / 147 / 148",
            newSection = "BNS 189(2) / 191(2) / 191(3)",
            title = "Unlawful assembly & rioting (armed with deadly weapon)",
            punishmentOrEffect = "6 months / 2 years / 3 years + fine",
            keyChanges = "Consolidated under Sections 189–191 BNS with clearer sub-clauses for armed rioting.",
            tags = "rioting unlawful assembly deadly weapon"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 153A",
            newSection = "BNS 196",
            title = "Promoting enmity between different groups",
            punishmentOrEffect = "Up to 3 years (5 years in place of worship) + fine",
            keyChanges = "Explicitly includes acts committed through electronic communication.",
            tags = "hate speech enmity communal"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 186 / 353",
            newSection = "BNS 221 / 132",
            title = "Obstructing / assaulting public servant in discharge of duty",
            punishmentOrEffect = "Up to 3 months (BNS 221) / up to 2 years (BNS 132)",
            keyChanges = "Fine enhanced to ₹2,500 under BNS 221; assault/criminal force moved to BNS 132.",
            tags = "public servant obstruction assault"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 279 / 337 / 338",
            newSection = "BNS 281 / 125(a) / 125(b)",
            title = "Rash driving & endangering life or personal safety",
            punishmentOrEffect = "Up to 6 months / 3 years + enhanced fines",
            keyChanges = "336/337/338 IPC merged into single Section 125 BNS with higher monetary fines.",
            tags = "rash driving accident motor vehicle negligence"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 302",
            newSection = "BNS 103(1)",
            title = "Punishment for Murder",
            punishmentOrEffect = "Death or imprisonment for life + fine",
            keyChanges = "New sub-section 103(2) specifically criminalizes mob lynching by a group of 5 or more on caste/community/race grounds.",
            tags = "murder homicide death life"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "New in BNS",
            newSection = "BNS 103(2)",
            title = "Mob Lynching (Murder by group of 5 or more)",
            punishmentOrEffect = "Death or imprisonment for life + fine",
            keyChanges = "Newly introduced standalone offence for hate/identity-based group murder.",
            tags = "mob lynching group murder"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 304",
            newSection = "BNS 105",
            title = "Culpable homicide not amounting to murder",
            punishmentOrEffect = "Life or 5–10 years + fine",
            keyChanges = "Minimum 5 years imprisonment specified for Part I cases.",
            tags = "culpable homicide"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 304A",
            newSection = "BNS 106(1) & 106(2)",
            title = "Causing death by negligence (including Medical & Hit-and-Run)",
            punishmentOrEffect = "Up to 5 years (2 years for registered medical practitioner); up to 10 years for hit-and-run",
            keyChanges = "Punishment raised from 2 to 5 years; BNS 106(2) adds severe hit-and-run penalty if driver flees without reporting.",
            tags = "negligence hit and run accident medical"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 304B",
            newSection = "BNS 80",
            title = "Dowry Death",
            punishmentOrEffect = "Minimum 7 years up to imprisonment for life",
            keyChanges = "Moved into Chapter V (Offences against Woman & Child); ingredients remain identical.",
            tags = "dowry death woman marriage"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 306",
            newSection = "BNS 108",
            title = "Abetment of suicide",
            punishmentOrEffect = "Up to 10 years + fine",
            keyChanges = "Retains 10-year maximum; abetment of suicide of child/insane person is BNS 107.",
            tags = "suicide abetment"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 307",
            newSection = "BNS 109",
            title = "Attempt to murder",
            punishmentOrEffect = "Up to 10 years + fine (up to life if hurt caused)",
            keyChanges = "Directly renumbered from 307 IPC to 109 BNS.",
            tags = "attempt murder hurt"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "New in BNS",
            newSection = "BNS 111 / 112",
            title = "Organised Crime & Petty Organised Crime",
            punishmentOrEffect = "5 years to Life / Death (1–7 years for petty organised crime)",
            keyChanges = "New national provisions covering syndicates, cyber-fraud gangs, pickpocketing rings, and exam paper leaks.",
            tags = "organised crime syndicate cyber gang"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 323 / 324",
            newSection = "BNS 115(2) / 118(1)",
            title = "Voluntarily causing hurt / hurt by dangerous weapons",
            punishmentOrEffect = "Up to 1 year or ₹10,000 fine (115(2)); up to 3 years or ₹20,000 fine (118(1))",
            keyChanges = "Fines increased sharply (₹1,000 → ₹10,000 under 115(2)).",
            tags = "hurt assault weapon injury"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 325 / 326",
            newSection = "BNS 117(2) / 118(2)",
            title = "Voluntarily causing grievous hurt / by dangerous weapons",
            punishmentOrEffect = "Up to 7 years (117(2)); Life or 1–10 years (118(2))",
            keyChanges = "BNS 117(3) adds enhanced punishment for permanent disability or persistent vegetative state.",
            tags = "grievous hurt fracture weapon"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 341 / 342",
            newSection = "BNS 126(2) / 127(2)",
            title = "Wrongful restraint & wrongful confinement",
            punishmentOrEffect = "Up to 1 month / ₹5,000 (126(2)); up to 1 year / ₹5,000 (127(2))",
            keyChanges = "Definition and punishment merged into single sections with raised fine limits.",
            tags = "restraint confinement detention"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 354 / 354A / 354D",
            newSection = "BNS 74 / 75 / 78",
            title = "Outraging modesty, sexual harassment & stalking",
            punishmentOrEffect = "1–5 years (74); up to 3 years (75); up to 3–5 years (78)",
            keyChanges = "Grouped cleanly at the front of Chapter V (Offences against Women).",
            tags = "modesty harassment stalking woman"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 363 / 365 / 366",
            newSection = "BNS 137(2) / 140(3) / 87",
            title = "Kidnapping, abduction & kidnapping woman to compel marriage",
            punishmentOrEffect = "Up to 7 years (137(2)) / up to 10 years (87)",
            keyChanges = "Gender-neutral definition of 'child' (under 18 for both boys and girls) in BNS 137.",
            tags = "kidnapping abduction marriage child"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 376",
            newSection = "BNS 64",
            title = "Punishment for Rape",
            punishmentOrEffect = "Rigorous imprisonment minimum 10 years up to Life + fine",
            keyChanges = "New BNS 69 specifically penalizes sexual intercourse by deceitful means / false promise of marriage (up to 10 years).",
            tags = "rape sexual assault woman"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 379 / 380",
            newSection = "BNS 303(2) / 305",
            title = "Punishment for Theft & Theft in dwelling house",
            punishmentOrEffect = "Up to 3 years (community service for first-time petty theft < ₹5,000)",
            keyChanges = "Introduces community service for first-time small thefts under ₹5,000 if property is returned; higher penalty for repeat theft.",
            tags = "theft stealing burglary dwelling"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "New in BNS",
            newSection = "BNS 304",
            title = "Snatching (Chain / Mobile / Bag Snatching)",
            punishmentOrEffect = "Up to 3 years + fine",
            keyChanges = "Newly carved out distinct offence between theft and robbery.",
            tags = "snatching chain mobile robbery"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 384",
            newSection = "BNS 308(2)",
            title = "Punishment for Extortion",
            punishmentOrEffect = "Up to 7 years + fine",
            keyChanges = "Maximum imprisonment increased from 3 years (IPC 384) to 7 years under BNS 308(2).",
            tags = "extortion blackmail threat"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 392 / 395",
            newSection = "BNS 309(4) / 310(2)",
            title = "Robbery & Dacoity",
            punishmentOrEffect = "Up to 10–14 years (Robbery); Life or up to 10 years (Dacoity)",
            keyChanges = "All robbery sub-offences unified in BNS 309 and dacoity in BNS 310.",
            tags = "robbery dacoity loot"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 406 / 409",
            newSection = "BNS 316(2) / 316(5)",
            title = "Criminal breach of trust (General & by Public Servant/Banker)",
            punishmentOrEffect = "Up to 5 years (316(2)); Life or up to 10 years (316(5))",
            keyChanges = "Punishment for general CBT raised from 3 years (IPC 406) to 5 years under BNS 316(2).",
            tags = "criminal breach of trust cbt misappropriation"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 411",
            newSection = "BNS 317(2)",
            title = "Dishonestly receiving stolen property",
            punishmentOrEffect = "Up to 3 years + fine",
            keyChanges = "Consolidated with all stolen-property offences under Section 317 BNS.",
            tags = "stolen property receiver"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 420",
            newSection = "BNS 318(4)",
            title = "Cheating and dishonestly inducing delivery of property",
            punishmentOrEffect = "Up to 7 years + fine",
            keyChanges = "Most frequently cited economic offence; IPC 415/417/418/420 merged into single Section 318 BNS.",
            tags = "cheating fraud 420 delivery property"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 427",
            newSection = "BNS 324(4) / 324(5)",
            title = "Mischief causing damage to property",
            punishmentOrEffect = "Up to 2 years (loss ₹20k–₹1L) / up to 5 years (loss ≥ ₹1L)",
            keyChanges = "Outdated ₹50 threshold replaced with modern ₹20,000 and ₹1,00,000 tiers.",
            tags = "mischief damage vandalism property"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 447 / 448 / 452",
            newSection = "BNS 329(3) / 329(4) / 333",
            title = "Criminal trespass & house-trespass after preparation for hurt",
            punishmentOrEffect = "3 months / 1 year / 7 years + fine",
            keyChanges = "Fines updated to ₹5,000 under BNS 329.",
            tags = "trespass house breaking"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 465 / 467 / 468 / 471",
            newSection = "BNS 336(2) / 338 / 336(3) / 340(2)",
            title = "Forgery, forgery of valuable security, cheating & using forged document",
            punishmentOrEffect = "2 years / Life or 10 years / 7 years + fine",
            keyChanges = "Covers electronic & digital records explicitly throughout BNS 336–340.",
            tags = "forgery fake document valuable security"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 498A",
            newSection = "BNS 85 & 86",
            title = "Cruelty by husband or relatives of husband",
            punishmentOrEffect = "Up to 3 years + fine",
            keyChanges = "Substantive offence in BNS 85; definition of 'cruelty' separated into BNS 86.",
            tags = "cruelty matrimonial husband dowry domestic"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 499 / 500",
            newSection = "BNS 356(1) / 356(2)",
            title = "Defamation & punishment for defamation",
            punishmentOrEffect = "Simple imprisonment up to 2 years, fine, OR community service",
            keyChanges = "Adds community service as an alternative punishment for defamation.",
            tags = "defamation libel slander reputation"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 504 / 506",
            newSection = "BNS 352 / 351(2) & 351(3)",
            title = "Intentional insult & Criminal Intimidation",
            punishmentOrEffect = "Up to 2 years (352 / 351(2)); up to 7 years for death/grievous threat (351(3))",
            keyChanges = "Definition & punishment of criminal intimidation unified in BNS 351.",
            tags = "intimidation threat insult abuse"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 509",
            newSection = "BNS 79",
            title = "Word, gesture or act intended to insult modesty of a woman",
            punishmentOrEffect = "Simple imprisonment up to 3 years + fine",
            keyChanges = "Moved into Chapter V alongside BNS 74–78.",
            tags = "modesty gesture insult woman"
        ),
        LawSectionMapping(
            pair = LawCodePair.IPC_BNS,
            oldSection = "IPC 511",
            newSection = "BNS 62",
            title = "Punishment for attempting to commit offences",
            punishmentOrEffect = "Up to half of longest imprisonment provided for offence",
            keyChanges = "Moved from the end of IPC to Chapter IV BNS alongside abetment & conspiracy.",
            tags = "attempt offence"
        ),

        // ─── CrPC 1973 ↔ BNSS 2023 ──────────────────────────────────────────────
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 41 / 41A",
            newSection = "BNSS 35(1) / 35(3)",
            title = "Arrest without warrant & Notice of appearance before police",
            punishmentOrEffect = "Mandatory notice for offences punishable up to 7 years",
            keyChanges = "Merged into single Section 35 BNSS; prior DSP permission needed for arrest of infirm/above-60 persons in <3-year offences.",
            tags = "arrest notice appearance police arnesh kumar"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 82 / 83",
            newSection = "BNSS 84 / 85",
            title = "Proclamation for absconding person & attachment of property",
            punishmentOrEffect = "Proclaimed offender & property attachment",
            keyChanges = "Scope of 'Proclaimed Offender' expanded to offences punishable with 10+ years, life, or death.",
            tags = "proclamation absconder attachment warrant"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 91",
            newSection = "BNSS 94",
            title = "Summons to produce document or electronic communication",
            punishmentOrEffect = "Court/Police order to produce records",
            keyChanges = "Explicitly adds 'electronic communication including communication devices' (CDR, emails, WhatsApp, digital servers).",
            tags = "summons produce document electronic cdr"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 125",
            newSection = "BNSS 144",
            title = "Order for maintenance of wives, children and parents",
            punishmentOrEffect = "Monthly maintenance allowance",
            keyChanges = "Substantive right and interim maintenance framework preserved verbatim under Section 144 BNSS.",
            tags = "maintenance wife child parents alimony"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 144",
            newSection = "BNSS 163",
            title = "Power to issue order in urgent cases of nuisance / apprehended danger",
            punishmentOrEffect = "Prohibitory order up to 2 months",
            keyChanges = "Renumbered to Section 163 BNSS; procedure unchanged.",
            tags = "curfew nuisance urgent prohibitory order"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 154",
            newSection = "BNSS 173",
            title = "First Information Report (FIR), Zero FIR & e-FIR",
            punishmentOrEffect = "Mandatory registration of cognizable offence",
            keyChanges = "Legally codifies Zero FIR (irrespective of jurisdiction) and e-FIR (signed within 3 days); preliminary inquiry (14 days) allowed for 3–7 yr offences.",
            tags = "fir zero fir efir police complaint"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 156(3)",
            newSection = "BNSS 175(3)",
            title = "Magistrate's power to order police investigation",
            punishmentOrEffect = "Court-monitored FIR registration",
            keyChanges = "Mandatory affidavit + prior application to SP under 173(4) required; Magistrate must consider police submissions before ordering FIR.",
            tags = "magistrate investigation direction fir"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 161",
            newSection = "BNSS 180",
            title = "Examination of witnesses by police",
            punishmentOrEffect = "Witness statements during investigation",
            keyChanges = "Statements may also be recorded via audio-video electronic means.",
            tags = "witness statement police examination"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 164",
            newSection = "BNSS 183",
            title = "Recording of confessions and statements before Magistrate",
            punishmentOrEffect = "Judicial confession / victim statement",
            keyChanges = "Mandatory Magistrate recording for offences punishable with 10+ years; women victims' statements to be recorded by woman Magistrate.",
            tags = "confession magistrate statement victim"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 167",
            newSection = "BNSS 187",
            title = "Remand & Default / Statutory Bail (60 / 90 days)",
            punishmentOrEffect = "Default bail if chargesheet not filed in 60/90 days",
            keyChanges = "Major change: 15-day police custody can now be availed in parts within the first 40 days (60-day cases) or 60 days (90-day cases).",
            tags = "remand police custody judicial custody default bail"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 173",
            newSection = "BNSS 193",
            title = "Police Report / Chargesheet on completion of investigation",
            punishmentOrEffect = "Filing of chargesheet / closure report",
            keyChanges = "Electronic filing of chargesheet enabled; police must inform victim/informant of investigation progress within 90 days.",
            tags = "chargesheet police report final report"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 190 / 200",
            newSection = "BNSS 210 / 223",
            title = "Cognizance of offences & Private Complaint examination",
            punishmentOrEffect = "Taking cognizance on police report or complaint",
            keyChanges = "Major change in BNSS 223: Magistrate must give accused an opportunity of being heard BEFORE taking cognizance on a private complaint!",
            tags = "cognizance private complaint magistrate"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 227 / 239",
            newSection = "BNSS 250 / 262",
            title = "Discharge of accused (Sessions & Warrant Trial)",
            punishmentOrEffect = "Discharge if no sufficient ground to proceed",
            keyChanges = "Time limit introduced: Accused may apply for discharge within 60 days from committal / supply of documents.",
            tags = "discharge sessions trial warrant"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 313",
            newSection = "BNSS 351",
            title = "Power to examine the accused",
            punishmentOrEffect = "Accused explanation of incriminating evidence",
            keyChanges = "Preserved under BNSS 351; examination can also be conducted via audio-video conferencing.",
            tags = "examine accused statement trial"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 320",
            newSection = "BNSS 359",
            title = "Compounding of offences",
            punishmentOrEffect = "Settlement / compromise leading to acquittal",
            keyChanges = "Cross-referenced to new BNS section numbers in the statutory compounding tables.",
            tags = "compounding compromise settlement"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 374 / 397",
            newSection = "BNSS 415 / 438",
            title = "Appeals from convictions & Criminal Revision powers",
            punishmentOrEffect = "Appellate & revisional jurisdiction",
            keyChanges = "Directly renumbered to BNSS 415 (Appeal) and BNSS 438 (Revision).",
            tags = "appeal conviction revision high court sessions"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 437 / 439",
            newSection = "BNSS 480 / 483",
            title = "Regular Bail (Magistrate & High Court / Sessions Court)",
            punishmentOrEffect = "Grant of regular bail in non-bailable offences",
            keyChanges = "Clarifies that being required for police identification is not alone a bar to bail; preserves Sessions/HC special powers in BNSS 483.",
            tags = "regular bail magistrate sessions high court"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 438",
            newSection = "BNSS 482",
            title = "Anticipatory Bail (Direction for grant of bail apprehending arrest)",
            punishmentOrEffect = "Pre-arrest bail protection",
            keyChanges = "Watch out: CrPC 482 (Quashing) moved to BNSS 528, while CrPC 438 (Anticipatory Bail) is now BNSS 482!",
            tags = "anticipatory bail pre arrest 438 482"
        ),
        LawSectionMapping(
            pair = LawCodePair.CRPC_BNSS,
            oldSection = "CrPC 482",
            newSection = "BNSS 528",
            title = "Inherent powers of High Court (Quashing of FIR / Proceedings)",
            punishmentOrEffect = "Quashing to prevent abuse of court process",
            keyChanges = "Critical courtroom shift: Do NOT confuse BNSS 482 (Anticipatory Bail) with BNSS 528 (High Court Quashing)!",
            tags = "quashing inherent powers high court 482 528"
        ),

        // ─── IEA 1872 ↔ BSA 2023 ────────────────────────────────────────────────
        LawSectionMapping(
            pair = LawCodePair.IEA_BSA,
            oldSection = "IEA 3",
            newSection = "BSA 2",
            title = "Definitions (Document, Evidence, Fact, Proved)",
            punishmentOrEffect = "Core evidentiary definitions",
            keyChanges = "'Document' explicitly includes electronic & digital records (emails, server logs, messages, smartphones); 'Evidence' covers electronic witness statements.",
            tags = "definition evidence document electronic"
        ),
        LawSectionMapping(
            pair = LawCodePair.IEA_BSA,
            oldSection = "IEA 17 / 21",
            newSection = "BSA 15 / 19",
            title = "Admission defined & proof of admissions",
            punishmentOrEffect = "Admissibility of party admissions",
            keyChanges = "Directly mapped to BSA 15 and BSA 19.",
            tags = "admission statement proof"
        ),
        LawSectionMapping(
            pair = LawCodePair.IEA_BSA,
            oldSection = "IEA 25 / 26 / 27",
            newSection = "BSA 23(1) / 23(2) & Proviso",
            title = "Confession to police & Discovery statement (Sec 27 IEA)",
            punishmentOrEffect = "Bar on police confession; discovery of fact admissible",
            keyChanges = "Sections 25, 26, and 27 IEA consolidated into single Section 23 BSA with the discovery proviso intact.",
            tags = "confession police custody discovery recovery"
        ),
        LawSectionMapping(
            pair = LawCodePair.IEA_BSA,
            oldSection = "IEA 32",
            newSection = "BSA 26",
            title = "Dying Declaration & statements of persons who cannot be called",
            punishmentOrEffect = "Substantive exception to hearsay rule",
            keyChanges = "Directly mapped from Section 32 IEA to Section 26 BSA.",
            tags = "dying declaration hearsay statement"
        ),
        LawSectionMapping(
            pair = LawCodePair.IEA_BSA,
            oldSection = "IEA 45",
            newSection = "BSA 39",
            title = "Opinions of Experts (Forensic, Handwriting, Digital)",
            punishmentOrEffect = "Expert witness testimony",
            keyChanges = "Integrates Examiner of Electronic Evidence (45A IEA) as BSA 39(2).",
            tags = "expert opinion forensic handwriting digital"
        ),
        LawSectionMapping(
            pair = LawCodePair.IEA_BSA,
            oldSection = "IEA 62 / 63 / 65",
            newSection = "BSA 57 / 58 / 60",
            title = "Primary & Secondary Evidence",
            punishmentOrEffect = "Proof of contents of documents",
            keyChanges = "BSA 57 expands Primary Evidence with 4 new Explanations covering electronic files, video recordings, and automated system copies.",
            tags = "primary secondary evidence document copy"
        ),
        LawSectionMapping(
            pair = LawCodePair.IEA_BSA,
            oldSection = "IEA 65A / 65B",
            newSection = "BSA 62 / 63",
            title = "Admissibility of Electronic Records & Certificate (Schedule Form)",
            punishmentOrEffect = "Mandatory electronic evidence certificate",
            keyChanges = "BSA 63 introduces a prescribed statutory Certificate Form in the Schedule, requiring hash value & certification by BOTH device operator and an expert!",
            tags = "electronic evidence 65b certificate whatsapp cctv hash"
        ),
        LawSectionMapping(
            pair = LawCodePair.IEA_BSA,
            oldSection = "IEA 101 / 102",
            newSection = "BSA 104 / 105",
            title = "Burden of Proof",
            punishmentOrEffect = "Who must prove asserted facts",
            keyChanges = "Directly renumbered to BSA 104 & 105.",
            tags = "burden of proof onus"
        ),
        LawSectionMapping(
            pair = LawCodePair.IEA_BSA,
            oldSection = "IEA 113B",
            newSection = "BSA 118",
            title = "Presumption as to Dowry Death",
            punishmentOrEffect = "Statutory presumption against accused",
            keyChanges = "Cross-referenced to BNS 80 (Dowry Death).",
            tags = "presumption dowry death"
        ),
        LawSectionMapping(
            pair = LawCodePair.IEA_BSA,
            oldSection = "IEA 137 / 138",
            newSection = "BSA 142 / 143",
            title = "Examination-in-chief, Cross-examination & Re-examination",
            punishmentOrEffect = "Order of witness examination",
            keyChanges = "Directly renumbered to BSA 142 & 143.",
            tags = "cross examination witness chief"
        ),
        LawSectionMapping(
            pair = LawCodePair.IEA_BSA,
            oldSection = "IEA 154",
            newSection = "BSA 157",
            title = "Hostile Witness (Question by party to his own witness)",
            punishmentOrEffect = "Court permission to cross-examine own witness",
            keyChanges = "Directly renumbered to BSA 157.",
            tags = "hostile witness cross examine"
        )
    )

    fun search(query: String, pair: LawCodePair = LawCodePair.ALL): List<LawSectionMapping> {
        val scoped = if (pair == LawCodePair.ALL) entries else entries.filter { it.pair == pair }
        val q = query.trim().lowercase()
        if (q.isBlank()) return scoped
        val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }
        return scoped.filter { item ->
            val haystack = buildString {
                append(item.oldSection).append(' ')
                append(item.newSection).append(' ')
                append(item.title).append(' ')
                append(item.punishmentOrEffect).append(' ')
                append(item.keyChanges).append(' ')
                append(item.tags).append(' ')
                append(item.pair.label)
            }.lowercase()
            tokens.all { token -> haystack.contains(token) }
        }.sortedByDescending { item ->
            // Prioritize exact section number matches
            val oldLower = item.oldSection.lowercase()
            val newLower = item.newSection.lowercase()
            when {
                oldLower.contains(q) || newLower.contains(q) -> 3
                item.title.lowercase().contains(q) -> 2
                else -> 1
            }
        }
    }
}
