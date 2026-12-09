package com.example.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Formatting, date-conversion, and case-projection helpers.
 * Zero hardcoded sample cases, zero fake cause lists, and zero static judge rosters.
 */
object IndianCourtDirectory {

    private val ddMmYyyyFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
    private val slashDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val isoFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun formatIsoToDisplayDate(iso: String?): String {
        if (iso.isNullOrBlank()) return "-"
        val trimmed = iso.trim()
        return runCatching {
            LocalDate.parse(trimmed, isoFormatter).format(ddMmYyyyFormatter)
        }.getOrElse { trimmed }
    }

    fun formatDisplayToIsoDate(display: String?): String {
        if (display.isNullOrBlank()) return ""
        val trimmed = display.trim()
        return runCatching {
            LocalDate.parse(trimmed, ddMmYyyyFormatter).format(isoFormatter)
        }.getOrElse {
            runCatching {
                LocalDate.parse(trimmed, slashDateFormatter).format(isoFormatter)
            }.getOrElse {
                runCatching {
                    LocalDate.parse(trimmed, isoFormatter).format(isoFormatter)
                }.getOrDefault("")
            }
        }
    }

    fun parseJudgeNameAndDesignation(courtSelection: String): Pair<String, String> =
        ECourtsReferenceCatalog.parseJudgeNameAndDesignation(courtSelection)

    fun extractCaseTypeCode(caseTypeLabel: String): String =
        ECourtsReferenceCatalog.extractCaseTypeCode(caseTypeLabel)

    /**
     * Used solely as offline fallback options when manually adding a personal case in My Cases.
     * Live Case Status and Cause List screens always populate States/Districts/Complexes/Courts
     * directly from official government eCourts servers via [com.example.network.ECourtsLiveClient].
     */
    fun fallbackStatesForTier(tier: CourtTier): List<String> = when (tier) {
        CourtTier.DISTRICT_COURT -> IndiaStatesAndDistricts.statesAndDistricts.keys.toList()
        CourtTier.HIGH_COURT -> IndiaStatesAndDistricts.highCourtsAndBenches.keys.toList()
        CourtTier.SUPREME_COURT -> listOf("Supreme Court of India")
    }

    fun fallbackDistrictsFor(tier: CourtTier, state: String): List<String> = when (tier) {
        CourtTier.DISTRICT_COURT -> IndiaStatesAndDistricts.statesAndDistricts[state].orEmpty()
        CourtTier.HIGH_COURT -> IndiaStatesAndDistricts.highCourtsAndBenches[state].orEmpty()
        CourtTier.SUPREME_COURT -> listOf("New Delhi (Principal Seat)")
    }

    fun buildCaseHistory(record: DirectoryCaseRecord): CaseHistoryRecord {
        val nextDisplay = if (record.nextHearingDate.isBlank()) "-" else formatIsoToDisplayDate(record.nextHearingDate)
        return CaseHistoryRecord(
            courtEstablishment = record.courtEstablishment.ifBlank { record.courtComplex.ifBlank { "${record.district}, ${record.state}" } },
            filingNumber = record.filingNumber.ifBlank { record.caseNumber },
            filingDate = record.filingDate.ifBlank { "-" },
            registrationNumber = record.caseNumber,
            registrationDate = record.registrationDate.ifBlank { "-" },
            cnrNumber = record.cnrNumber.ifBlank { "-" },
            firstHearingDate = record.history.firstOrNull()?.businessDate ?: "-",
            nextHearingDate = nextDisplay,
            nextHearingDateIso = record.nextHearingDate,
            caseStage = record.stage.ifBlank { record.status.label },
            courtNumberAndJudge = record.courtHall.ifBlank { record.judgeName.ifBlank { "-" } },
            lastBusinessDate = record.history.lastOrNull()?.businessDate ?: "-",
            lastOrderTitle = record.interimOrders.lastOrNull()?.orderTitle ?: "-",
            petitioners = listOf(record.petitioner.ifBlank { record.title } to record.advocate),
            respondents = listOf(record.respondent.ifBlank { "-" } to record.respondentAdvocate),
            acts = record.acts,
            firDetails = if (!record.firNumber.isNullOrBlank() || !record.policeStation.isNullOrBlank()) {
                FirDetails(
                    policeStation = record.policeStation.orEmpty().ifBlank { "-" },
                    firNumber = record.firNumber.orEmpty().ifBlank { "-" },
                    year = record.firYear.orEmpty().ifBlank { "-" },
                    firType = record.firType.orEmpty().ifBlank { "I" }
                )
            } else null,
            history = record.history,
            interimOrders = record.interimOrders,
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
        val nextDisplay = entry.nextDateUnderCaseNo.ifBlank { formatIsoToDisplayDate(entry.date) }
        val nextIso = formatDisplayToIsoDate(entry.nextDateUnderCaseNo).ifBlank { entry.date }
        return CaseHistoryRecord(
            courtEstablishment = entry.courtComplex.ifBlank { "${entry.district}, ${entry.state}" },
            filingNumber = entry.caseNumber,
            filingDate = "-",
            registrationNumber = entry.caseNumber,
            registrationDate = "-",
            cnrNumber = entry.cnrNumber.ifBlank { "-" },
            firstHearingDate = "-",
            nextHearingDate = nextDisplay,
            nextHearingDateIso = nextIso,
            caseStage = entry.stageGroup.ifBlank { entry.stage },
            courtNumberAndJudge = entry.courtHall.ifBlank { entry.judgeName },
            lastBusinessDate = "-",
            lastOrderTitle = "-",
            petitioners = listOf(entry.petitioner.ifBlank { entry.title } to entry.advocate),
            respondents = listOf(entry.respondent.ifBlank { "-" } to entry.respondentAdvocate),
            acts = emptyList(),
            firDetails = null,
            history = emptyList(),
            interimOrders = emptyList(),
            courtTier = entry.courtTier,
            state = entry.state,
            district = entry.district,
            courtComplex = entry.courtComplex,
            caseType = entry.caseType,
            status = CaseStatus.PENDING
        )
    }

    fun buildCaseHistory(savedCase: SavedCase): CaseHistoryRecord {
        val nextDisplay = savedCase.nextHearingDate?.takeIf { it.isNotBlank() }?.let { formatIsoToDisplayDate(it) } ?: "-"
        val parsedActs = savedCase.actSection?.takeIf { it.isNotBlank() }?.split(";")?.mapNotNull { chunk ->
            val trimmed = chunk.trim()
            if (trimmed.isBlank()) null
            else CaseActEntry(
                actName = trimmed.substringBefore("(").substringBefore(" - ").trim(),
                sections = trimmed.substringAfter("(", trimmed.substringAfter(" - ", "-")).trimEnd(')').trim()
            )
        }.orEmpty()

        return CaseHistoryRecord(
            courtEstablishment = savedCase.courtComplex?.takeIf { it.isNotBlank() } ?: "${savedCase.district}, ${savedCase.state}",
            filingNumber = savedCase.filingNumber?.takeIf { it.isNotBlank() } ?: savedCase.caseNumber,
            filingDate = "-",
            registrationNumber = savedCase.caseNumber,
            registrationDate = "-",
            cnrNumber = savedCase.cnrNumber?.takeIf { it.isNotBlank() } ?: "-",
            firstHearingDate = "-",
            nextHearingDate = nextDisplay,
            nextHearingDateIso = savedCase.nextHearingDate.orEmpty(),
            caseStage = savedCase.stage?.takeIf { it.isNotBlank() } ?: savedCase.statusEnum.label,
            courtNumberAndJudge = savedCase.courtHall?.takeIf { it.isNotBlank() }
                ?: savedCase.judgeName?.takeIf { it.isNotBlank() }
                ?: "-",
            lastBusinessDate = "-",
            lastOrderTitle = "-",
            petitioners = listOf((savedCase.petitioner?.takeIf { it.isNotBlank() } ?: savedCase.title) to savedCase.advocate.orEmpty()),
            respondents = listOf((savedCase.respondent?.takeIf { it.isNotBlank() } ?: "-") to ""),
            acts = parsedActs,
            firDetails = savedCase.firNumber?.takeIf { it.isNotBlank() }?.let {
                FirDetails(policeStation = "-", firNumber = it, year = "-")
            },
            history = emptyList(),
            interimOrders = emptyList(),
            courtTier = savedCase.tierEnum,
            state = savedCase.state,
            district = savedCase.district,
            courtComplex = savedCase.courtComplex.orEmpty(),
            caseType = savedCase.caseType.orEmpty(),
            status = savedCase.statusEnum
        )
    }
}
