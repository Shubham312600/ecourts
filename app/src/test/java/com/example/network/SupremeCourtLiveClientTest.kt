package com.example.network

import com.example.data.CaseSearchMode
import com.example.data.CaseStatusSearchParams
import com.example.data.CauseListType
import com.example.data.CourtTier
import com.example.data.parseCourtTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SupremeCourtLiveClientTest {

    @Test
    fun parseCourtTier_supportsSupremeCourtAliases() {
        assertEquals(CourtTier.SUPREME_COURT, parseCourtTier("SUPREME_COURT"))
        assertEquals(CourtTier.SUPREME_COURT, parseCourtTier("Supreme Court of India"))
        assertEquals(CourtTier.SUPREME_COURT, parseCourtTier("SC"))
        assertEquals(CourtTier.SUPREME_COURT, parseCourtTier("SCI"))
        assertEquals(CourtTier.HIGH_COURT, parseCourtTier("HIGH_COURT"))
        assertEquals(CourtTier.DISTRICT_COURT, parseCourtTier("DISTRICT_COURT"))
    }

    @Test
    fun parseSupremeCourtCnrToDiary_parsesValidScinAndRejectsInvalid() {
        assertEquals("1" to "2024", SupremeCourtLiveClient.parseSupremeCourtCnrToDiary("SCIN010000012024"))
        assertEquals("12345" to "2025", SupremeCourtLiveClient.parseSupremeCourtCnrToDiary("scin010123452025"))
        assertNull(SupremeCourtLiveClient.parseSupremeCourtCnrToDiary("HRPL010105672026"))
        assertNull(SupremeCourtLiveClient.parseSupremeCourtCnrToDiary("SCIN01"))
    }

    @Test
    fun parseDiaryInput_parsesSlashAndSplitFormats() {
        assertEquals("1" to "2024", SupremeCourtLiveClient.parseDiaryInput("1/2024", ""))
        assertEquals("456" to "2023", SupremeCourtLiveClient.parseDiaryInput("00456", "2023"))
        assertNull(SupremeCourtLiveClient.parseDiaryInput("abc", ""))
    }

    @Test
    fun extractFormTokens_extractsScidDynamicTokAndNonce() {
        val sampleHtml = """
            <form>
                <input type="hidden" name="scid" value="abc123def456" />
                <input type="hidden" name="tok_deadbeef1234" value="9876543210" />
                <input type="hidden" name="sci_form_nonce" value="nonce999" />
                <input type="hidden" name="_form_time" value="1700000000" />
                <input type="hidden" name="_form_signature" value="sig_xyz" />
            </form>
        """.trimIndent()

        val tokens = SupremeCourtLiveClient.extractFormTokens(sampleHtml, SupremeCourtLiveClient.PATH_CASE_NO)
        assertNotNull(tokens)
        assertEquals("abc123def456", tokens!!.scid)
        assertEquals("tok_deadbeef1234", tokens.tokenName)
        assertEquals("9876543210", tokens.tokenValue)
        assertEquals("nonce999", tokens.sciFormNonce)
        assertEquals("1700000000", tokens.formTime)
        assertEquals("sig_xyz", tokens.formSignature)
    }

    @Test
    fun parseCauseListCourtsFromHtml_parsesCourtsAndJudgesWithHeaders() {
        val sampleHtml = """
            <select id="court" name="court">
                <option value="">--Select--</option>
                <option value="1">Court No. 1</option>
                <option value="2">Court No. 2</option>
            </select>
            <select id="judge" name="judge">
                <option value="">--Select--</option>
                <option value="272">HON'BLE THE CHIEF JUSTICE</option>
                <option value="275">HON'BLE MR. JUSTICE TEST</option>
            </select>
        """.trimIndent()

        val options = SupremeCourtLiveClient.parseCauseListCourtsFromHtml(sampleHtml)
        assertTrue(options.any { it.code == "all_courts" && !it.isHeader })
        assertTrue(options.any { it.code == "court:1" && it.label == "Court No. 1" })
        assertTrue(options.any { it.code == "judge:272" && it.label.contains("CHIEF JUSTICE") })
    }

    @Test
    fun parseSupremeCourtCaseDetailsHtml_parsesMetadataDatesAndOrders() {
        val detailsHtml = """
            <table>
                <tr><td>Diary Number</td><td>1/2024 Filed on 01-01-2024 10:00 AM [SECTION: XV]</td></tr>
                <tr><td>Case Number</td><td>SLP(C) No. 002767 / 2024 Registered on 01-02-2024</td></tr>
                <tr><td>CNR Number</td><td>SCIN010000012024</td></tr>
                <tr><td>Present/Last Listed On</td><td>05-02-2024 [HON'BLE BENCH]</td></tr>
                <tr><td>Status/Stage</td><td>DISPOSED</td></tr>
                <tr><td>Disp.Type</td><td>Dismissed</td></tr>
                <tr><td>Category</td><td>0615-Service Matters</td></tr>
                <tr><td>Petitioner(s)</td><td>1 BHAVESH PALIWAL</td></tr>
                <tr><td>Respondent(s)</td><td>1 THE HIGH COURT OF JUDICATURE FOR RAJASTHAN</td></tr>
                <tr><td>Petitioner Advocate(s)</td><td>AOR TEST</td></tr>
                <tr><td>Respondent Advocate(s)</td><td>AOR RESP</td></tr>
            </table>
        """.trimIndent()
        val listingHtml = """
            <table>
                <tr><td>05-02-2024</td><td>Misc.</td><td>Fresh</td><td>Admission</td><td>-</td><td>HON'BLE BENCH</td><td>Item 23</td><td>Dismissed</td></tr>
            </table>
        """.trimIndent()
        val ordersHtml = """
            <table>
                <tr><td><a href="https://api.sci.gov.in/supremecourt/2024/1/order.pdf">05-02-2024</a> Order</td></tr>
            </table>
        """.trimIndent()

        val record = SupremeCourtLiveClient.parseSupremeCourtCaseDetailsHtml(
            diaryNo = "1",
            diaryYear = "2024",
            caseDetailsHtml = detailsHtml,
            listingDatesHtml = listingHtml,
            ordersHtml = ordersHtml
        )
        assertEquals(CourtTier.SUPREME_COURT, record.courtTier)
        assertEquals("SCIN010000012024", record.cnrNumber)
        assertTrue(record.registrationNumber.contains("SLP(C)"))
        assertEquals(1, record.history.size)
        assertEquals(1, record.interimOrders.size)
        assertEquals("https://api.sci.gov.in/supremecourt/2024/1/order.pdf", record.interimOrders.first().livePdfUrl)
    }

    @Test
    fun liveOnline_fetchCaseTypes_returnsOfficialSciCaseTypes() {
        val types = SupremeCourtLiveClient.fetchCaseTypes(forceRefresh = true)
        assertTrue("Expected >= 20 live SCI case types, got ${types.size}", types.size >= 20)
        assertTrue(
            "Expected SLP case type in live SCI dropdown",
            types.any { it.label.contains("SPECIAL LEAVE PETITION", ignoreCase = true) || it.label.contains("SLP", ignoreCase = true) }
        )
    }

    @Test
    fun liveOnline_fetchCauseListCourts_returnsCourtsAndSittingJudges() {
        val courts = SupremeCourtLiveClient.fetchCauseListCourts(forceRefresh = true)
        assertTrue("Expected live court rooms from sci.gov.in", courts.any { it.code.startsWith("court:") })
        assertTrue("Expected live sitting judges from sci.gov.in", courts.any { it.code.startsWith("judge:") })
    }

    @Test
    fun liveOnline_fetchCaptchaBytes_returnsValidPngImage() {
        val png = SupremeCourtLiveClient.fetchCaptchaBytes(SupremeCourtLiveClient.PATH_CASE_NO)
        assertTrue("Expected PNG bytes > 500, got ${png.size}", png.size > 500)
        // PNG magic header: 0x89 0x50 0x4E 0x47
        assertEquals(0x89.toByte(), png[0])
        assertEquals(0x50.toByte(), png[1])
        assertEquals(0x4E.toByte(), png[2])
        assertEquals(0x47.toByte(), png[3])
    }

    @Test
    fun liveOnline_fetchCaseHistoryByDiary_andScinCnr_returnOfficialRecordAndOrderPdf() {
        val history = SupremeCourtLiveClient.fetchCaseHistoryByDiary("1", "2024")
        assertEquals(CourtTier.SUPREME_COURT, history.courtTier)
        assertEquals("SCIN010000012024", history.cnrNumber)
        assertTrue("Expected SLP registration number, got ${history.registrationNumber}", history.registrationNumber.contains("SLP", ignoreCase = true))
        assertTrue("Expected live petitioners", history.petitioners.isNotEmpty())
        assertTrue("Expected live respondents", history.respondents.isNotEmpty())
        assertTrue("Expected live listing dates history", history.history.isNotEmpty())
        assertTrue("Expected official signed order PDF links", history.interimOrders.any { it.livePdfUrl?.endsWith(".pdf", ignoreCase = true) == true })

        val cnrOutcome = SupremeCourtLiveClient.submitCaseStatus(
            params = CaseStatusSearchParams(
                mode = CaseSearchMode.CNR_NUMBER,
                courtTier = CourtTier.SUPREME_COURT,
                state = SupremeCourtLiveClient.SCI_STATE_NAME,
                district = SupremeCourtLiveClient.SCI_DISTRICT_NAME,
                courtComplex = SupremeCourtLiveClient.SCI_COMPLEX_NAME,
                query = "SCIN010000012024",
                year = "2024"
            ),
            caseTypeCode = "",
            captchaCode = ""
        )
        assertNotNull("SCIN CNR lookup should return direct live CaseHistoryRecord", cnrOutcome.directHistory)
        assertEquals("SCIN010000012024", cnrOutcome.directHistory!!.cnrNumber)
    }

    @Test
    fun parseCauseListResultHtml_parsesEntriesCleanly() {
        val html = """
            <table>
                <tr><th>Item No.</th><th>Case Number</th><th>Party Details</th><th>Advocate</th></tr>
                <tr data-diary-no="1" data-diary-year="2024">
                    <td>1</td>
                    <td>SLP(C) No. 2767/2024</td>
                    <td>BHAVESH PALIWAL vs HIGH COURT OF RAJASTHAN</td>
                    <td>ADVOCATE ON RECORD</td>
                </tr>
            </table>
        """.trimIndent()
        val entries = SupremeCourtLiveClient.parseCauseListResultHtml(
            html = html,
            courtLabel = "Court No. 1",
            dateIso = "2026-12-09",
            listType = CauseListType.CIVIL
        )
        assertEquals(1, entries.size)
        assertEquals(CourtTier.SUPREME_COURT, entries.first().courtTier)
        assertTrue(entries.first().caseNumber.contains("SLP(C)"))
    }
}
