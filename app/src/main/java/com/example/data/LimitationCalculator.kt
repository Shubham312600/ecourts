package com.example.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

enum class LimitationUnit(val label: String) {
    DAYS("Days"),
    MONTHS("Months"),
    YEARS("Years")
}

data class LimitationPreset(
    val id: String,
    val title: String,
    val statute: String,
    val durationValue: Int,
    val unit: LimitationUnit,
    val notes: String
)

data class LimitationResult(
    val startDate: LocalDate,
    val rawExpiryDate: LocalDate,
    val certifiedCopyExclusionDays: Int,
    val adjustedExpiryDate: LocalDate,
    val rolledForwardDays: Int,
    val skippedReasons: List<String>,
    val daysRemainingFromToday: Long,
    val isExpired: Boolean
)

/**
 * Pure-Kotlin Indian Limitation Act (1963) / CPC / BNSS / NI Act deadline engine.
 * Automatically accounts for:
 * - Section 12(1): Excludes the day from which the limitation period is reckoned.
 * - Section 12(2): Adds certified copy preparation exclusion days.
 * - Section 4: Rolls expiry date forward to the next open court working day whenever
 *   the raw deadline falls on a Sunday or any user-marked Court Holiday!
 */
object LimitationCalculator {

    val presets: List<LimitationPreset> = listOf(
        LimitationPreset(
            id = "written_statement_cpc",
            title = "Written Statement (Civil Suit)",
            statute = "Order VIII Rule 1 CPC",
            durationValue = 30,
            unit = LimitationUnit.DAYS,
            notes = "30 days from summons service (extendable up to 90 days by Court; 120 days mandatory outer limit in Commercial Courts)."
        ),
        LimitationPreset(
            id = "written_statement_commercial",
            title = "Written Statement (Commercial Court)",
            statute = "Commercial Courts Act / Order VIII CPC",
            durationValue = 120,
            unit = LimitationUnit.DAYS,
            notes = "Strict 120-day outer ceiling from summons service; right to file forfeits after 120 days."
        ),
        LimitationPreset(
            id = "first_appeal_district",
            title = "First Appeal to District Court",
            statute = "Art. 116(b), Limitation Act 1963",
            durationValue = 30,
            unit = LimitationUnit.DAYS,
            notes = "30 days from date of decree or order (excluding time spent obtaining certified copy u/s 12)."
        ),
        LimitationPreset(
            id = "first_appeal_hc",
            title = "First Appeal to High Court",
            statute = "Art. 116(a), Limitation Act 1963",
            durationValue = 90,
            unit = LimitationUnit.DAYS,
            notes = "90 days from date of decree or order appealed against."
        ),
        LimitationPreset(
            id = "second_appeal_hc",
            title = "Second Appeal (RSA) to High Court",
            statute = "Sec. 100 CPC / Art. 116(a)",
            durationValue = 90,
            unit = LimitationUnit.DAYS,
            notes = "90 days from the First Appellate Court decree."
        ),
        LimitationPreset(
            id = "criminal_appeal_sessions",
            title = "Criminal Appeal to Sessions Court",
            statute = "Art. 115(b)(ii), Limitation Act",
            durationValue = 30,
            unit = LimitationUnit.DAYS,
            notes = "30 days from sentence or order of conviction."
        ),
        LimitationPreset(
            id = "criminal_appeal_hc",
            title = "Criminal Appeal to High Court",
            statute = "Art. 115(b)(i), Limitation Act",
            durationValue = 60,
            unit = LimitationUnit.DAYS,
            notes = "60 days from sentence or order (30 days for death sentence)."
        ),
        LimitationPreset(
            id = "criminal_revision",
            title = "Criminal / Civil Revision Petition",
            statute = "Art. 131, Limitation Act 1963",
            durationValue = 90,
            unit = LimitationUnit.DAYS,
            notes = "90 days from the date of the decree, order, or sentence sought to be revised."
        ),
        LimitationPreset(
            id = "slp_supreme_court",
            title = "Special Leave Petition (SLP) to Supreme Court",
            statute = "Art. 133(c), Limitation Act 1963",
            durationValue = 90,
            unit = LimitationUnit.DAYS,
            notes = "90 days from High Court judgment/order (60 days where death sentence or HC refused certificate)."
        ),
        LimitationPreset(
            id = "review_application",
            title = "Review of Judgment / Order",
            statute = "Art. 124, Limitation Act 1963",
            durationValue = 30,
            unit = LimitationUnit.DAYS,
            notes = "30 days from date of decree or order (other than Supreme Court)."
        ),
        LimitationPreset(
            id = "set_aside_exparte",
            title = "Set Aside Ex-Parte Decree (O. IX R. 13)",
            statute = "Art. 123, Limitation Act 1963",
            durationValue = 30,
            unit = LimitationUnit.DAYS,
            notes = "30 days from date of decree (or date of knowledge if summons not duly served)."
        ),
        LimitationPreset(
            id = "ni_138_notice",
            title = "Cheque Bounce Demand Notice (Sec 138 NI Act)",
            statute = "Sec. 138(b), Negotiable Instruments Act",
            durationValue = 30,
            unit = LimitationUnit.DAYS,
            notes = "30 days from receipt of bank cheque-return memo."
        ),
        LimitationPreset(
            id = "ni_138_complaint",
            title = "Cheque Bounce Complaint Filing (Sec 142 NI Act)",
            statute = "Sec. 142(1)(b), NI Act",
            durationValue = 30,
            unit = LimitationUnit.DAYS,
            notes = "1 month / 30 days after expiry of the 15-day statutory payment period from notice receipt."
        ),
        LimitationPreset(
            id = "consumer_complaint",
            title = "Consumer Complaint (DCDRC / SCDRC / NCDRC)",
            statute = "Sec. 69, Consumer Protection Act 2019",
            durationValue = 2,
            unit = LimitationUnit.YEARS,
            notes = "2 years from the date on which cause of action arose."
        ),
        LimitationPreset(
            id = "money_recovery_suit",
            title = "Civil Suit for Money Recovery / Contract",
            statute = "Arts. 19–55, Limitation Act 1963",
            durationValue = 3,
            unit = LimitationUnit.YEARS,
            notes = "3 years from when the loan/debt became due or contract was breached."
        ),
        LimitationPreset(
            id = "execution_decree",
            title = "Execution of Civil Decree",
            statute = "Art. 136, Limitation Act 1963",
            durationValue = 12,
            unit = LimitationUnit.YEARS,
            notes = "12 years from when the decree or order becomes enforceable."
        )
    )

    fun calculate(
        startDate: LocalDate,
        durationValue: Int,
        unit: LimitationUnit,
        certifiedCopyExclusionDays: Int = 0,
        holidays: List<CalendarHoliday> = emptyList(),
        skipSundays: Boolean = true,
        today: LocalDate = LocalDate.now()
    ): LimitationResult {
        val safeDuration = durationValue.coerceAtLeast(1)
        val safeExclusion = certifiedCopyExclusionDays.coerceAtLeast(0)

        val baseExpiry = when (unit) {
            LimitationUnit.DAYS -> startDate.plusDays(safeDuration.toLong())
            LimitationUnit.MONTHS -> startDate.plusMonths(safeDuration.toLong())
            LimitationUnit.YEARS -> startDate.plusYears(safeDuration.toLong())
        }
        val rawExpiry = baseExpiry.plusDays(safeExclusion.toLong())

        val holidayMap = holidays.mapNotNull { h ->
            h.parsedDate?.let { it to h }
        }.toMap()

        var adjusted = rawExpiry
        val skippedReasons = mutableListOf<String>()
        var guard = 0
        val displayFmt = DateTimeFormatter.ofPattern("dd MMM yyyy")

        while (guard < 45) {
            val holiday = holidayMap[adjusted]
            val isSunday = skipSundays && adjusted.dayOfWeek == DayOfWeek.SUNDAY
            if (holiday != null) {
                skippedReasons.add("${adjusted.format(displayFmt)} — Court Holiday (${holiday.reason})")
                adjusted = adjusted.plusDays(1)
                guard++
            } else if (isSunday) {
                skippedReasons.add("${adjusted.format(displayFmt)} — Sunday (Court Closed)")
                adjusted = adjusted.plusDays(1)
                guard++
            } else {
                break
            }
        }

        val rolledDays = ChronoUnit.DAYS.between(rawExpiry, adjusted).toInt().coerceAtLeast(0)
        val remaining = ChronoUnit.DAYS.between(today, adjusted)

        return LimitationResult(
            startDate = startDate,
            rawExpiryDate = rawExpiry,
            certifiedCopyExclusionDays = safeExclusion,
            adjustedExpiryDate = adjusted,
            rolledForwardDays = rolledDays,
            skippedReasons = skippedReasons,
            daysRemainingFromToday = remaining,
            isExpired = remaining < 0
        )
    }
}
