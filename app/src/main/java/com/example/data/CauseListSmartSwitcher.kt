package com.example.data

/**
 * Pure, deterministic Indian District Court Smart Civil/Criminal Cause List switcher.
 *
 * Key judicial rules across Indian District Courts (Haryana, Punjab, HP, Delhi, UP, etc.):
 * - Civil Judges (Jr. Divn. / Sr. Divn. / CJ(JD) / CJ(SD) / ACJ(SD)) are routinely ex-officio
 *   JMIC / SDJM / JMFC and hear both Civil and Criminal (e.g., NI Act Sec. 138, IPC/BNS) dockets
 *   under the same court seat or paired seats. They must NEVER be treated as strictly opposite
 *   for Criminal Cause Lists.
 * - District & Sessions Judges / Additional District & Sessions Judges (ADJ / ASJ / D&SJ) hear
 *   both Civil appeals/suits and Criminal sessions trials.
 * - When a user has explicitly selected a specific Judge (e.g. Ms. Divya Kalia), Smart Switcher
 *   may switch ONLY to another seat presided over by the SAME Judge if one exists with a better
 *   jurisdiction match — it must NEVER hijack the user's selection to a different Judge
 *   (e.g. redirecting Divya Kalia -> Hem Raj Mittal).
 */
object CauseListSmartSwitcher {

    private val STRICTLY_CIVIL_ONLY_REGEX = Regex(
        "\\b(family\\s+court|principal\\s+judge\\s*,?\\s*family|commercial\\s+court|rent\\s+controller|small\\s+cause|mact|motor\\s+accident|land\\s+acquisition|labour\\s+court|industrial\\s+tribunal|debt\\s+recovery|consumer\\s+forum)\\b"
    )

    private val GENERAL_CIVIL_JUDGE_REGEX = Regex(
        "\\b(civil\\s+judge|cj\\s*\\(\\s*(jd|sd)\\s*\\)|acj\\s*\\(\\s*sd\\s*\\)|addl\\.?\\s*civil|additional\\s+civil|sub\\s+judge|munsif|civil\\s+division|civil\\s+court)\\b"
    )

    private val CRIMINAL_REGEX = Regex(
        "\\b(criminal|cjm|chief\\s+judicial\\s+magistrate|acjm|jmfc|j\\.?m\\.?f\\.?c\\.?|jmic|j\\.?m\\.?i\\.?c\\.?|sdjm|s\\.?d\\.?j\\.?m\\.?|cmm|acmm|mm\\b|judicial\\s+magistrate|metropolitan\\s+magistrate|magistrate|ndps|pocso|excise|juvenile|jjb|sessions|asj|ni\\s+act|negotiable|special\\s+judge|fast\\s+track|cbi|vigilance|anti\\s+corruption|economic\\s+offence)\\b"
    )

    private val DUAL_DISTRICT_SESSIONS_REGEX = Regex(
        "\\b(district\\s*(?:&|and)\\s*sessions|d\\s*&\\s*sj|dsj|adj|addl\\.?\\s*district\\s*(?:&|and)\\s*sessions|additional\\s+district\\s*(?:&|and)\\s*sessions)\\b"
    )

    private val DESIGNATION_STOP_WORDS = setOf(
        "sh", "shri", "smt", "ms", "mrs", "mr", "dr", "km", "kumari", "hon", "honble",
        "justice", "judge", "civil", "criminal", "district", "sessions", "session",
        "additional", "addl", "principal", "chief", "judicial", "magistrate", "metropolitan",
        "jmic", "jmfc", "cjm", "acjm", "sdjm", "cmm", "acmm", "mm", "cj", "acj", "adj", "asj",
        "dsj", "jd", "sd", "mact", "family", "commercial", "special", "fast", "track",
        "senior", "sr", "junior", "jr", "division", "divn", "div", "cum", "court", "courts",
        "complex", "no", "ist", "first", "second", "third", "class", "i", "ii", "iii", "iv",
        "v", "vi", "ndps", "pocso", "excise", "rent", "controller", "small", "cause",
        "munsif", "sub", "divisional", "ni", "act", "negotiable", "instruments", "and", "of",
        "for", "the", "in", "at", "presiding", "officer", "link", "incharge", "charge"
    )

    /**
     * Scores how well a Court Complex or Judge/Court label matches [type].
     * Positive = good match, 0 = neutral / dual-capable, Negative = strictly opposite single-jurisdiction.
     */
    fun scoreCourtOptionForListType(label: String, type: CauseListType): Int {
        val lower = label.lowercase()
        val isStrictlyCivilOnly = STRICTLY_CIVIL_ONLY_REGEX.containsMatchIn(lower)
        val hasGeneralCivilJudge = GENERAL_CIVIL_JUDGE_REGEX.containsMatchIn(lower)
        val hasCriminal = CRIMINAL_REGEX.containsMatchIn(lower)
        val isDualDistrictSessions = DUAL_DISTRICT_SESSIONS_REGEX.containsMatchIn(lower) ||
            (lower.contains("district") && lower.contains("sessions"))

        // Civil Judges (Jr./Sr. Divn., CJ(JD), CJ(SD), ACJ(SD)) handle both civil and criminal/JMIC dockets
        // across Haryana/Punjab/HP/Rajasthan/UP district courts unless explicitly marked strictly civil-only.
        val isDualCapable = isDualDistrictSessions ||
            (hasGeneralCivilJudge && hasCriminal) ||
            (hasGeneralCivilJudge && !isStrictlyCivilOnly)

        return when (type) {
            CauseListType.CIVIL -> when {
                isStrictlyCivilOnly && !hasCriminal -> 3
                hasGeneralCivilJudge && !hasCriminal -> 3
                isDualCapable -> 1
                hasCriminal -> -3
                else -> 0
            }
            CauseListType.CRIMINAL -> when {
                hasCriminal && !isStrictlyCivilOnly -> if (hasGeneralCivilJudge || isDualDistrictSessions) 2 else 3
                isDualCapable -> 0 // Neutral/compatible — NEVER penalize a Civil Judge / ADJ on Criminal!
                isStrictlyCivilOnly -> -3
                else -> 0
            }
        }
    }

    /**
     * Extracts the presiding officer's normalized personal name (e.g. "divya kalia" from
     * "12-Ms. Divya Kalia-Civil Judge (Jr. Divn.)-cum-JMIC" or "Civil Judge (JD) - Ms. Divya Kalia").
     * Returns empty string when the label is only a court/complex designation without a personal name.
     */
    fun extractJudgePersonName(label: String): String {
        val stripped = label
            .replace(Regex("^\\s*\\d+\\s*[-–:.]+\\s*"), "")
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace("'", "")
            .replace(".", " ")

        val rawTokens = stripped
            .split(Regex("[^A-Za-z]+"))
            .map { it.trim().lowercase() }
            .filter { it.length >= 2 }

        val personTokens = rawTokens.filterNot { it in DESIGNATION_STOP_WORDS }
        if (personTokens.isEmpty() || personTokens.size > 5) return ""
        return personTokens.joinToString(" ")
    }

    fun pickBestCourtForListType(courts: List<ECourtsOption>, type: CauseListType): ECourtsOption? {
        val selectable = courts.filter { !it.isHeader && it.code.isNotBlank() }
        if (selectable.isEmpty()) return null
        return selectable.maxByOrNull { scoreCourtOptionForListType(it.label, type) }
    }

    /**
     * Resolves whether the Court Complex should be auto-switched BEFORE fetching [type].
     * Only switches if the current complex is strictly opposite (`score < 0`, e.g., Family Court on Criminal)
     * AND the user has not explicitly picked a compatible judge inside the current complex.
     */
    fun resolveComplexSwitchBeforeFetch(
        selectedComplex: String,
        selectedComplexCode: String,
        selectedCourtCode: String,
        selectedCourtHall: String,
        liveComplexes: List<ECourtsOption>,
        type: CauseListType,
        rememberedComplexLabel: String?
    ): ECourtsOption? {
        val currentComplexScore = scoreCourtOptionForListType(selectedComplex, type)
        if (currentComplexScore >= 0) return null

        // If user already picked a specific judge whose designation is compatible with `type`, keep complex!
        if (selectedCourtCode.isNotBlank() && scoreCourtOptionForListType(selectedCourtHall, type) >= 0) {
            return null
        }

        val rememberedMatch = rememberedComplexLabel
            ?.takeIf { it.isNotBlank() && !it.equals(selectedComplex, ignoreCase = true) }
            ?.let { rem -> liveComplexes.firstOrNull { it.label.equals(rem, ignoreCase = true) } }
            ?.takeIf { scoreCourtOptionForListType(it.label, type) > currentComplexScore }

        return rememberedMatch ?: liveComplexes
            .filter { it.code != selectedComplexCode && it.code.isNotBlank() }
            .maxByOrNull { scoreCourtOptionForListType(it.label, type) }
            ?.takeIf { scoreCourtOptionForListType(it.label, type) > currentComplexScore }
    }

    /**
     * Resolves whether the selected Court / Judge should be auto-switched BEFORE fetching [type].
     *
     * Rules:
     * 1. If a Judge/Court is ALREADY selected (`selectedCourtCode.isNotBlank()`):
     *    - Look ONLY for another seat belonging to the EXACT SAME Judge (matching [extractJudgePersonName])
     *      that has a strictly better score for [type].
     *    - NEVER redirect an explicitly selected judge to a DIFFERENT judge!
     * 2. Only when NO Judge/Court is selected (`selectedCourtCode.isBlank()`):
     *    - Pick remembered judge (if non-negative score) or best-scoring court in the complex.
     */
    fun resolveJudgeSwitchBeforeFetch(
        selectedCourtCode: String,
        selectedCourtHall: String,
        liveCauseListCourts: List<ECourtsOption>,
        type: CauseListType,
        rememberedJudgeLabel: String?
    ): ECourtsOption? {
        val selectable = liveCauseListCourts.filter { !it.isHeader && it.code.isNotBlank() }
        if (selectable.isEmpty()) return null

        if (selectedCourtCode.isNotBlank()) {
            val currentScore = scoreCourtOptionForListType(selectedCourtHall, type)
            val currentPerson = extractJudgePersonName(selectedCourtHall)
            if (currentPerson.isNotBlank()) {
                val sameJudgeBetterSeat = selectable
                    .filter { it.code != selectedCourtCode && extractJudgePersonName(it.label) == currentPerson }
                    .maxByOrNull { scoreCourtOptionForListType(it.label, type) }
                    ?.takeIf { scoreCourtOptionForListType(it.label, type) > currentScore }
                if (sameJudgeBetterSeat != null) {
                    return sameJudgeBetterSeat
                }
            }
            // Never hijack an explicitly selected Judge to a different Judge!
            return null
        }

        val rememberedJudge = rememberedJudgeLabel
            ?.takeIf { it.isNotBlank() }
            ?.let { lbl -> selectable.firstOrNull { it.label.equals(lbl, ignoreCase = true) } }
            ?.takeIf { scoreCourtOptionForListType(it.label, type) >= 0 }

        return rememberedJudge ?: pickBestCourtForListType(selectable, type)
    }

    /**
     * Resolves whether to suggest switching Court Complex after a 0-entry Cause List result.
     * Only triggers if the current complex is strictly opposite (`score < 0`) and an alternative
     * complex explicitly matches (`score > 0`) — never bounces away from a general District Court Complex
     * or an explicitly selected Judge's court just because today's list had 0 items.
     */
    fun resolveComplexSwitchAfterEmpty(
        selectedComplex: String,
        selectedComplexCode: String,
        selectedCourtCode: String,
        selectedCourtHall: String,
        liveComplexes: List<ECourtsOption>,
        type: CauseListType
    ): ECourtsOption? {
        val currentComplexScore = scoreCourtOptionForListType(selectedComplex, type)
        if (currentComplexScore >= 0) return null
        if (selectedCourtCode.isNotBlank() && scoreCourtOptionForListType(selectedCourtHall, type) >= 0) {
            return null
        }
        return liveComplexes
            .filter { it.code != selectedComplexCode && it.code.isNotBlank() }
            .maxByOrNull { scoreCourtOptionForListType(it.label, type) }
            ?.takeIf { scoreCourtOptionForListType(it.label, type) > 0 }
    }
}
