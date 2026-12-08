package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CauseListSmartSwitcherTest {

    private val palwalCourts = listOf(
        ECourtsOption(code = "1^1", label = "1-Sh. Hem Raj Mittal-Additional District & Sessions Judge"),
        ECourtsOption(code = "2^1", label = "2-Sh. Rajesh Kumar-Chief Judicial Magistrate"),
        ECourtsOption(code = "12^1", label = "12-Ms. Divya Kalia-Civil Judge (Jr. Divn.)-cum-JMIC"),
        ECourtsOption(code = "15^1", label = "15-Ms. Sunita Devi-Principal Judge, Family Court")
    )

    @Test
    fun divyaKalia_onCriminalCauseList_neverRedirectsToHemRajMittal() {
        val score = CauseListSmartSwitcher.scoreCourtOptionForListType(
            "12-Ms. Divya Kalia-Civil Judge (Jr. Divn.)-cum-JMIC",
            CauseListType.CRIMINAL
        )
        assertTrue("Divya Kalia JMIC must have positive Criminal score", score > 0)

        val switchResult = CauseListSmartSwitcher.resolveJudgeSwitchBeforeFetch(
            selectedCourtCode = "12^1",
            selectedCourtHall = "12-Ms. Divya Kalia-Civil Judge (Jr. Divn.)-cum-JMIC",
            liveCauseListCourts = palwalCourts,
            type = CauseListType.CRIMINAL,
            rememberedJudgeLabel = "1-Sh. Hem Raj Mittal-Additional District & Sessions Judge"
        )
        assertNull("Selected judge Divya Kalia must NEVER be redirected to Raj Mittal", switchResult)
    }

    @Test
    fun civilJudgeJrDivnWithoutJmicSuffix_stillNeverHijackedToAnotherJudgeOnCriminal() {
        val labelWithoutJmic = "12-Ms. Divya Kalia-Civil Judge (Jr. Divn.)"
        val score = CauseListSmartSwitcher.scoreCourtOptionForListType(labelWithoutJmic, CauseListType.CRIMINAL)
        assertTrue("Civil Judge (Jr. Divn.) must not be negative for Criminal", score >= 0)

        val courts = listOf(
            ECourtsOption(code = "1^1", label = "1-Sh. Hem Raj Mittal-Additional District & Sessions Judge"),
            ECourtsOption(code = "12^1", label = labelWithoutJmic)
        )
        val switchResult = CauseListSmartSwitcher.resolveJudgeSwitchBeforeFetch(
            selectedCourtCode = "12^1",
            selectedCourtHall = labelWithoutJmic,
            liveCauseListCourts = courts,
            type = CauseListType.CRIMINAL,
            rememberedJudgeLabel = "1-Sh. Hem Raj Mittal-Additional District & Sessions Judge"
        )
        assertNull("Divya Kalia Civil Judge must NEVER be redirected to Raj Mittal", switchResult)
    }

    @Test
    fun sameJudgePairedSeats_switchesOnlyToSameJudgeMatchingSeat() {
        val courts = listOf(
            ECourtsOption(code = "1^1", label = "1-Sh. Hem Raj Mittal-Additional District & Sessions Judge"),
            ECourtsOption(code = "12^1", label = "12-Ms. Divya Kalia-Civil Judge (Jr. Divn.)"),
            ECourtsOption(code = "12^2", label = "12-Ms. Divya Kalia-JMIC")
        )
        val switchToCriminal = CauseListSmartSwitcher.resolveJudgeSwitchBeforeFetch(
            selectedCourtCode = "12^1",
            selectedCourtHall = "12-Ms. Divya Kalia-Civil Judge (Jr. Divn.)",
            liveCauseListCourts = courts,
            type = CauseListType.CRIMINAL,
            rememberedJudgeLabel = null
        )
        assertNotNull(switchToCriminal)
        assertEquals("12^2", switchToCriminal?.code)
        assertEquals("divya kalia", CauseListSmartSwitcher.extractJudgePersonName(switchToCriminal!!.label))

        val switchToCivil = CauseListSmartSwitcher.resolveJudgeSwitchBeforeFetch(
            selectedCourtCode = "12^2",
            selectedCourtHall = "12-Ms. Divya Kalia-JMIC",
            liveCauseListCourts = courts,
            type = CauseListType.CIVIL,
            rememberedJudgeLabel = null
        )
        assertNotNull(switchToCivil)
        assertEquals("12^1", switchToCivil?.code)
    }

    @Test
    fun extractJudgePersonName_normalizesPrefixesAndDesignations() {
        assertEquals(
            "divya kalia",
            CauseListSmartSwitcher.extractJudgePersonName("12-Ms. Divya Kalia-Civil Judge (Jr. Divn.)-cum-JMIC")
        )
        assertEquals(
            "hem raj mittal",
            CauseListSmartSwitcher.extractJudgePersonName("1-Sh. Hem Raj Mittal-Additional District & Sessions Judge")
        )
        assertEquals(
            "",
            CauseListSmartSwitcher.extractJudgePersonName("District & Sessions Court Complex")
        )
    }

    @Test
    fun blankJudgeSelection_picksBestMatchingCourtForCivilAndCriminal() {
        val bestCriminal = CauseListSmartSwitcher.resolveJudgeSwitchBeforeFetch(
            selectedCourtCode = "",
            selectedCourtHall = "",
            liveCauseListCourts = palwalCourts,
            type = CauseListType.CRIMINAL,
            rememberedJudgeLabel = null
        )
        assertNotNull(bestCriminal)
        assertEquals("2^1", bestCriminal?.code)

        val bestCivil = CauseListSmartSwitcher.resolveJudgeSwitchBeforeFetch(
            selectedCourtCode = "",
            selectedCourtHall = "",
            liveCauseListCourts = palwalCourts,
            type = CauseListType.CIVIL,
            rememberedJudgeLabel = null
        )
        assertNotNull(bestCivil)
        assertEquals("15^1", bestCivil?.code)
    }

    @Test
    fun complexSwitch_onlySwitchesStrictlyOppositeComplexNeverGeneralDistrictComplex() {
        val complexes = listOf(
            ECourtsOption(code = "101", label = "Judicial Court Complex, Palwal"),
            ECourtsOption(code = "102", label = "Family Court, Palwal"),
            ECourtsOption(code = "103", label = "District and Sessions Court, Palwal")
        )

        // General Judicial Court Complex on Criminal -> must NOT switch away
        val generalSwitch = CauseListSmartSwitcher.resolveComplexSwitchBeforeFetch(
            selectedComplex = "Judicial Court Complex, Palwal",
            selectedComplexCode = "101",
            selectedCourtCode = "12^1",
            selectedCourtHall = "12-Ms. Divya Kalia-Civil Judge (Jr. Divn.)-cum-JMIC",
            liveComplexes = complexes,
            type = CauseListType.CRIMINAL,
            rememberedComplexLabel = "District and Sessions Court, Palwal"
        )
        assertNull(generalSwitch)

        // Family Court Complex on Criminal with NO compatible judge selected -> switches to Sessions Court
        val familySwitch = CauseListSmartSwitcher.resolveComplexSwitchBeforeFetch(
            selectedComplex = "Family Court, Palwal",
            selectedComplexCode = "102",
            selectedCourtCode = "",
            selectedCourtHall = "",
            liveComplexes = complexes,
            type = CauseListType.CRIMINAL,
            rememberedComplexLabel = null
        )
        assertNotNull(familySwitch)
        assertEquals("103", familySwitch?.code)

        // After empty cause list in general District Court Complex -> must NOT bounce to another complex
        val afterEmptyGeneral = CauseListSmartSwitcher.resolveComplexSwitchAfterEmpty(
            selectedComplex = "Judicial Court Complex, Palwal",
            selectedComplexCode = "101",
            selectedCourtCode = "12^1",
            selectedCourtHall = "12-Ms. Divya Kalia-Civil Judge (Jr. Divn.)-cum-JMIC",
            liveComplexes = complexes,
            type = CauseListType.CRIMINAL
        )
        assertNull(afterEmptyGeneral)
    }
}
