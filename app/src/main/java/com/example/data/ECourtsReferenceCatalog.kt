package com.example.data

/**
 * Pure formatting and label-parsing utilities for live eCourts India server strings.
 * All court complexes, judge rosters, case types, police stations, acts, cause lists,
 * and case records are fetched live from official government eCourts servers.
 */
object ECourtsReferenceCatalog {

    fun parseJudgeNameAndDesignation(courtSelection: String): Pair<String, String> {
        val cleaned = courtSelection.trim()
        if (cleaned.isBlank()) return "" to ""
        val parts = cleaned.split("-").map { it.trim() }.filter { it.isNotEmpty() }
        return when {
            parts.size >= 3 && parts[0].all { it.isDigit() } -> {
                parts[1] to parts.drop(2).joinToString(" - ")
            }
            parts.size == 2 && parts[0].all { it.isDigit() } -> {
                parts[1] to "Presiding Officer"
            }
            parts.size == 2 -> {
                parts[0] to parts[1]
            }
            else -> {
                cleaned to ""
            }
        }
    }

    fun extractCaseTypeCode(caseTypeLabel: String): String {
        val trimmed = caseTypeLabel.trim()
        if (trimmed.isBlank()) return ""
        val dashIdx = trimmed.indexOf(" - ")
        if (dashIdx > 0) return trimmed.substring(0, dashIdx).trim()
        val parenStart = trimmed.indexOf('(')
        val parenEnd = trimmed.indexOf(')')
        if (parenStart in 0 until parenEnd) {
            return trimmed.substring(parenStart + 1, parenEnd).trim()
        }
        return trimmed.take(12).uppercase()
    }
}
