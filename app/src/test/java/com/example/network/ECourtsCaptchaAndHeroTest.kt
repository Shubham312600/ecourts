package com.example.network

import com.example.data.AppCustomizationConfig
import com.example.data.AppCustomizationEngine
import com.example.data.AppTab
import com.example.data.CourtTier
import com.example.data.ECourtsOption
import com.example.data.SyncBadgeTone
import com.example.data.resolveSyncBadgeState
import com.example.ui.components.computeAiJudgeHeroLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class ECourtsCaptchaAndHeroTest {

    @Test
    fun sanitizeCaptchaInput_stripsWhitespacePreservingExactCharacters() {
        assertEquals("lefncn", ECourtsLiveClient.sanitizeCaptchaInput("  lefncn \n"))
        assertEquals("aB3xK9", ECourtsLiveClient.sanitizeCaptchaInput("aB 3x\tK9"))
        assertEquals("", ECourtsLiveClient.sanitizeCaptchaInput("   "))
    }

    @Test
    fun shouldUseWebViewForCaptchaSubmit_requiresBothWebViewCaptchaAndBridge() {
        assertTrue(ECourtsLiveClient.shouldUseWebViewForCaptchaSubmit(lastCaptchaFromWebView = true, hasWebViewBridge = true))
        assertFalse(ECourtsLiveClient.shouldUseWebViewForCaptchaSubmit(lastCaptchaFromWebView = false, hasWebViewBridge = true))
        assertFalse(ECourtsLiveClient.shouldUseWebViewForCaptchaSubmit(lastCaptchaFromWebView = true, hasWebViewBridge = false))
        assertFalse(ECourtsLiveClient.shouldUseWebViewForCaptchaSubmit(lastCaptchaFromWebView = false, hasWebViewBridge = false))
    }

    @Test
    fun validateCaptchaRouteBinding_allowsMatchingOrNullRoute() {
        ECourtsLiveClient.validateCaptchaRouteBinding(
            lastCaptchaRoute = ECourtsPortalRoute.DISTRICT_CNR_HOME,
            expectedRoute = ECourtsPortalRoute.DISTRICT_CNR_HOME
        )
        ECourtsLiveClient.validateCaptchaRouteBinding(
            lastCaptchaRoute = ECourtsPortalRoute.DISTRICT_CASE_STATUS,
            expectedRoute = ECourtsPortalRoute.DISTRICT_CASE_STATUS
        )
        ECourtsLiveClient.validateCaptchaRouteBinding(
            lastCaptchaRoute = ECourtsPortalRoute.DISTRICT_CAUSE_LIST,
            expectedRoute = ECourtsPortalRoute.DISTRICT_CAUSE_LIST
        )
        ECourtsLiveClient.validateCaptchaRouteBinding(
            lastCaptchaRoute = null,
            expectedRoute = ECourtsPortalRoute.HIGH_COURT_MAIN
        )
    }

    @Test(expected = ECourtsSessionResetException::class)
    fun validateCaptchaRouteBinding_throwsSessionResetOnRouteMismatch() {
        ECourtsLiveClient.validateCaptchaRouteBinding(
            lastCaptchaRoute = ECourtsPortalRoute.DISTRICT_CAUSE_LIST,
            expectedRoute = ECourtsPortalRoute.DISTRICT_CNR_HOME
        )
    }

    @Test(expected = ECourtsSessionResetException::class)
    fun validateCaptchaRouteBinding_throwsSessionResetWhenCaseStatusUsesCnrCaptcha() {
        ECourtsLiveClient.validateCaptchaRouteBinding(
            lastCaptchaRoute = ECourtsPortalRoute.DISTRICT_CNR_HOME,
            expectedRoute = ECourtsPortalRoute.DISTRICT_CASE_STATUS
        )
    }

    @Test
    fun normalizePortalAlertError_mapsInvalidCaptchaAndSessionExpiryCleanly() {
        val captchaErr = ECourtsLiveClient.normalizePortalAlertError("Invalid Captcha...")
        assertFalse(captchaErr is ECourtsSessionResetException)
        assertTrue(captchaErr.message.orEmpty().contains("Invalid CAPTCHA code", ignoreCase = true))

        val sessionErr = ECourtsLiveClient.normalizePortalAlertError("Invalid Request")
        assertTrue(sessionErr is ECourtsSessionResetException)

        val expiredErr = ECourtsLiveClient.normalizePortalAlertError("Session Expired! Please try again.")
        assertTrue(expiredErr is ECourtsSessionResetException)

        val customErr = ECourtsLiveClient.normalizePortalAlertError("Please enter a valid 16 digit CNR")
        assertFalse(customErr is ECourtsSessionResetException)
        assertEquals("Please enter a valid 16 digit CNR", customErr.message)
    }

    @Test(expected = ECourtsSessionResetException::class)
    fun checkPlainTextPortalError_throwsSessionResetOnInvalidRequest() {
        ECourtsLiveClient.checkPlainTextPortalError("Invalid Request - please reload")
    }

    @Test(expected = IOException::class)
    fun checkPlainTextPortalError_throwsOnInvalidCaptcha() {
        ECourtsLiveClient.checkPlainTextPortalError("Invalid Captcha...")
    }

    @Test
    fun computeAiJudgeHeroLayout_handlesZeroAndImeCollapsedHeightsSafely() {
        val zeroLayout = computeAiJudgeHeroLayout(widthPx = 0f, heightPx = 0f, isHeroFullMode = true)
        assertFalse(zeroLayout.shouldDrawBackdrop)
        assertFalse(zeroLayout.shouldDrawDetailedScene)
        assertTrue(zeroLayout.auraRadius >= 1f)
        assertTrue(zeroLayout.pedimentPeakY < zeroLayout.colTopY)
        assertTrue(zeroLayout.colTopY < zeroLayout.baseY)

        val imeCollapsed = computeAiJudgeHeroLayout(widthPx = 1080f, heightPx = 64f, isHeroFullMode = true)
        assertTrue(imeCollapsed.shouldDrawBackdrop)
        assertFalse(imeCollapsed.shouldDrawDetailedScene)
        assertTrue(imeCollapsed.auraRadius >= 1f)

        val compactHeight = computeAiJudgeHeroLayout(widthPx = 1080f, heightPx = 180f, isHeroFullMode = true)
        assertTrue(compactHeight.shouldDrawBackdrop)
        assertTrue(compactHeight.shouldDrawDetailedScene)
        assertTrue(compactHeight.judgeScale in 0.24f..0.60f)
        assertTrue(compactHeight.pedimentPeakY < compactHeight.colTopY)
        assertTrue(compactHeight.colTopY < compactHeight.baseY)

        val normalHero = computeAiJudgeHeroLayout(widthPx = 1080f, heightPx = 1400f, isHeroFullMode = true)
        assertTrue(normalHero.shouldDrawBackdrop)
        assertTrue(normalHero.shouldDrawDetailedScene)
        assertTrue(normalHero.judgeScale in 0.9f..1.38f)
        assertTrue(normalHero.auraRadius > 100f)
    }

    @Test
    fun buildCauseListEstCodeCandidates_ordersCandidatesByEstFlagAndDomSelection() {
        assertEquals(
            listOf("", "null", "1", "1,2,3"),
            ECourtsLiveClient.buildCauseListEstCodeCandidates("1140064@1,2,3@N")
        )
        assertEquals(
            listOf("2", "1", "1,2,3", "", "null"),
            ECourtsLiveClient.buildCauseListEstCodeCandidates("1050015@1,2,3@Y", domSelectedEstCode = "2")
        )
        assertEquals(
            listOf("1", "1,2,3", "", "null"),
            ECourtsLiveClient.buildCauseListEstCodeCandidates("1050015@1,2,3@Y", domSelectedEstCode = "0")
        )
        assertEquals(
            listOf("4", "", "null"),
            ECourtsLiveClient.buildCauseListEstCodeCandidates("1050015@4")
        )
        assertEquals(
            listOf("", "null"),
            ECourtsLiveClient.buildCauseListEstCodeCandidates("1050015")
        )
    }

    @Test
    fun resolveRefreshedComplexCode_matchesExactOrPrefixBeforeAtSign() {
        val refreshed = listOf(
            ECourtsOption(code = "1050015@1,2@N", label = "District Court, Palwal"),
            ECourtsOption(code = "1050016@3@Y", label = "Sub Division Court, Hodal")
        )
        assertEquals(
            "1050015@1,2@N",
            ECourtsLiveClient.resolveRefreshedComplexCode("1050015@1,2@N", refreshed)
        )
        assertEquals(
            "1050015@1,2@N",
            ECourtsLiveClient.resolveRefreshedComplexCode("1050015@9@Y", refreshed)
        )
        assertEquals(
            "1050016@3@Y",
            ECourtsLiveClient.resolveRefreshedComplexCode("1050016", refreshed)
        )
        assertEquals(
            "9999999@1@N",
            ECourtsLiveClient.resolveRefreshedComplexCode("9999999@1@N", refreshed)
        )
    }

    @Test
    fun isRecoverableDropdownSessionError_detectsInvalidRequestAndFirewallErrors() {
        assertTrue(
            ECourtsLiveClient.isRecoverableDropdownSessionError(
                "Oops! There is something wrong......!!!, Invalid Request...!Try once again Click here to go Home Page"
            )
        )
        assertTrue(ECourtsLiveClient.isRecoverableDropdownSessionError("Session Expired! Please reload."))
        assertTrue(ECourtsLiveClient.isRecoverableDropdownSessionError("eCourts server returned HTTP 405"))
        assertTrue(ECourtsLiveClient.isRecoverableDropdownSessionError("WAF challenge did not finish loading"))
        assertFalse(ECourtsLiveClient.isRecoverableDropdownSessionError("No records found"))
        assertFalse(ECourtsLiveClient.isRecoverableDropdownSessionError(null))
    }

    @Test
    fun extractDropdownHtmlFromPayload_extractsOptionsAndTokenEvenWithLeadingPhpNotice() {
        val raw = """
            <b>Notice</b>: Undefined index: search_act in /var/www/cause_list.php on line 42
            {"status":1,"cause_list":"<option value='0'>Select Court Name</option><option value='1^1'>1-Principal District Judge</option>","app_token":"abc123token"}
        """.trimIndent()
        val (html, token) = ECourtsLiveClient.extractDropdownHtmlFromPayload(raw, "cause_list", "court_list")
        assertTrue(html.contains("Principal District Judge"))
        assertEquals("abc123token", token)
    }

    @Test
    fun extractDropdownHtmlFromPayload_skipsJsonNullFieldAndThrowsErrorMsg() {
        val raw = """{"status":0,"cause_list":null,"errormsg":"Oops! There is something wrong......!!!, Invalid Request...!Try once again <a href='/'>Click here to go Home Page</a>","app_token":null}"""
        val thrown = runCatching {
            ECourtsLiveClient.extractDropdownHtmlFromPayload(raw, "cause_list")
        }.exceptionOrNull()
        assertTrue(thrown is IOException)
        assertTrue(thrown?.message.orEmpty().contains("Invalid Request", ignoreCase = true))
        assertFalse(thrown?.message.orEmpty().contains("<a href", ignoreCase = true))
    }

    @Test
    fun formatDropdownSyncError_replacesRawInvalidRequestHtmlWithCleanMessage() {
        val rawErr = IOException(
            "Oops! There is something wrong......!!!, Invalid Request...!Try once again Click here to go Home Page"
        )
        val formatted = ECourtsLiveClient.formatDropdownSyncError(rawErr, "court/judge names")
        assertTrue(formatted.contains("session expired", ignoreCase = true))
        assertTrue(formatted.contains("Retry Live Sync", ignoreCase = true))
        assertFalse(formatted.contains("Click here to go Home Page", ignoreCase = true))

        val genericErr = IOException("DNS lookup failed")
        assertEquals(
            "Failed to load court/judge names: DNS lookup failed",
            ECourtsLiveClient.formatDropdownSyncError(genericErr, "court/judge names")
        )
    }

    @Test
    fun districtAntiBotHeaders_resolvesCacheBustedComponentsJsUrl() {
        val html = """<script src="/ecourtindia_v6/js/components.js?v=20260823"></script>"""
        assertEquals(
            "https://services.ecourts.gov.in/ecourtindia_v6/js/components.js?v=20260823",
            DistrictAntiBotHeaders.resolveComponentsJsUrl(html)
        )
        assertEquals(
            "https://services.ecourts.gov.in/ecourtindia_v6/js/components.js",
            DistrictAntiBotHeaders.resolveComponentsJsUrl("<html><body>No scripts</body></html>")
        )
    }

    @Test
    fun districtAntiBotHeaders_parsesDelimeterAndRotatedHeaderSpecFromComponentsJs() {
        val js = """
            var delimeter = "9a8b7c6d5e4f";
            function otherCall() {
                $.ajax({ headers: { "Content-Type": "application/json" } });
            }
            function ajaxCall(data) {
                $.ajax({
                    type: "POST",
                    headers: {
                        delimeter: delimeter,
                        "X-Custom-Rot-99": delimeter,
                        "X-Static-Flag": "v6"
                    }
                });
            }
        """.trimIndent()

        val secret = DistrictAntiBotHeaders.parseDelimeter(js)
        assertEquals("9a8b7c6d5e4f", secret)

        val spec = DistrictAntiBotHeaders.parseAjaxHeaderSpec(js)
        assertEquals(3, spec.size)
        assertEquals(null, spec["delimeter"])
        assertEquals(null, spec["X-Custom-Rot-99"])
        assertEquals("v6", spec["X-Static-Flag"])

        val built = DistrictAntiBotHeaders.buildRequestHeaders(delimeter = secret, spec = spec)
        assertEquals(
            mapOf(
                "delimeter" to "9a8b7c6d5e4f",
                "X-Custom-Rot-99" to "9a8b7c6d5e4f",
                "X-Static-Flag" to "v6"
            ),
            built
        )
    }

    @Test
    fun districtAntiBotHeaders_prefersCapturedLiveHeadersAndFiltersStandardOnes() {
        val built = DistrictAntiBotHeaders.buildRequestHeaders(
            delimeter = "oldSecret",
            spec = emptyMap(),
            capturedLiveHeaders = mapOf(
                "Content-Type" to "application/x-www-form-urlencoded",
                "X-Requested-With" to "XMLHttpRequest",
                "delimeter" to "freshWireSecret",
                "Xgy786trbsd7y" to "freshWireSecret"
            )
        )
        assertFalse(built.containsKey("Content-Type"))
        assertFalse(built.containsKey("X-Requested-With"))
        assertEquals("freshWireSecret", built["delimeter"])
        assertEquals("freshWireSecret", built["Xgy786trbsd7y"])
    }

    @Test
    fun preferredDropdownRouteForTab_keepsCaseStatusAndCauseListAligned() {
        assertEquals(
            ECourtsPortalRoute.DISTRICT_CASE_STATUS,
            ECourtsLiveClient.preferredDropdownRouteForTab(CourtTier.DISTRICT_COURT, AppTab.CASE_STATUS)
        )
        assertEquals(
            ECourtsPortalRoute.DISTRICT_CAUSE_LIST,
            ECourtsLiveClient.preferredDropdownRouteForTab(CourtTier.DISTRICT_COURT, AppTab.CAUSE_LIST)
        )
        assertEquals(
            ECourtsPortalRoute.DISTRICT_CASE_STATUS,
            ECourtsLiveClient.preferredDropdownRouteForTab(
                CourtTier.DISTRICT_COURT,
                AppTab.AI,
                aiRouteOverride = ECourtsPortalRoute.DISTRICT_CASE_STATUS
            )
        )
        assertEquals(
            ECourtsPortalRoute.DISTRICT_CAUSE_LIST,
            ECourtsLiveClient.preferredDropdownRouteForTab(
                CourtTier.DISTRICT_COURT,
                AppTab.AI,
                aiRouteOverride = ECourtsPortalRoute.DISTRICT_CNR_HOME
            )
        )
        assertEquals(
            ECourtsPortalRoute.HIGH_COURT_MAIN,
            ECourtsLiveClient.preferredDropdownRouteForTab(CourtTier.HIGH_COURT, AppTab.CASE_STATUS)
        )
        assertEquals(
            ECourtsPortalRoute.SUPREME_COURT_CAUSE_LIST,
            ECourtsLiveClient.preferredDropdownRouteForTab(CourtTier.SUPREME_COURT, AppTab.CAUSE_LIST)
        )
        assertEquals(
            ECourtsPortalRoute.SUPREME_COURT_MAIN,
            ECourtsLiveClient.preferredDropdownRouteForTab(CourtTier.SUPREME_COURT, AppTab.CASE_STATUS)
        )
    }

    @Test
    fun shouldFetchCauseListCourtsOnComplexChange_onlyTrueOnCauseListTab() {
        assertTrue(ECourtsLiveClient.shouldFetchCauseListCourtsOnComplexChange(AppTab.CAUSE_LIST))
        assertFalse(ECourtsLiveClient.shouldFetchCauseListCourtsOnComplexChange(AppTab.CASE_STATUS))
        assertFalse(ECourtsLiveClient.shouldFetchCauseListCourtsOnComplexChange(AppTab.AI))
        assertFalse(ECourtsLiveClient.shouldFetchCauseListCourtsOnComplexChange(AppTab.MY_CASES))
    }

    @Test
    fun timeoutErrors_areDetectedAndFormattedCleanlyWithoutRawMillis() {
        val rawTimeout = IOException("Timed out waiting for 26000 ms")
        val sockTimeout = SocketTimeoutException("Official eCourts browser request timed out after 26s.")

        assertTrue(ECourtsLiveClient.isTimeoutError(rawTimeout))
        assertTrue(ECourtsLiveClient.isTimeoutError(sockTimeout))
        assertTrue(ECourtsLiveClient.isRecoverableDropdownSessionError(rawTimeout.message))

        val formatted = ECourtsLiveClient.formatDropdownSyncError(rawTimeout, "police stations")
        assertFalse(formatted.contains("26000"))
        assertTrue(formatted.contains("police stations"))
        assertTrue(formatted.contains("Retry Live Sync"))
    }

    @Test
    fun courtTierSyncPriority_isAlwaysDistrictThenSupremeThenHigh() {
        assertEquals(
            listOf(CourtTier.DISTRICT_COURT, CourtTier.SUPREME_COURT, CourtTier.HIGH_COURT),
            CourtTier.entries.toList()
        )
        assertEquals(
            listOf(CourtTier.DISTRICT_COURT, CourtTier.SUPREME_COURT, CourtTier.HIGH_COURT),
            CourtTier.SYNC_PRIORITY_ORDER
        )
        assertEquals(CourtTier.DISTRICT_COURT, ECourtsLiveClient.resolveStartupSyncTier())
        assertEquals(
            listOf(CourtTier.DISTRICT_COURT, CourtTier.SUPREME_COURT, CourtTier.HIGH_COURT),
            ECourtsLiveClient.sortTiersBySyncPriority(
                listOf(CourtTier.HIGH_COURT, CourtTier.SUPREME_COURT, CourtTier.DISTRICT_COURT)
            )
        )
    }

    @Test
    fun resolveSyncBadgeState_neverShowsGreenSyncedWhenCourtRosterFailedOrMissing() {
        val failedRoster = resolveSyncBadgeState(
            isSyncing = false,
            liveSyncError = "Official eCourts server took too long to respond while loading court/judge names.",
            lastSyncedTime = "12:22 AM",
            requireCourtRoster = true,
            hasSelectedComplex = true,
            selectableCourtCount = 0
        )
        assertEquals(SyncBadgeTone.ERROR, failedRoster.tone)
        assertTrue(failedRoster.isRetryable)
        assertTrue(failedRoster.label.contains("Not Synced", ignoreCase = true))

        val emptyRosterNoErr = resolveSyncBadgeState(
            isSyncing = false,
            liveSyncError = null,
            lastSyncedTime = "12:22 AM",
            requireCourtRoster = true,
            hasSelectedComplex = true,
            selectableCourtCount = 0
        )
        assertEquals(SyncBadgeTone.WARNING, emptyRosterNoErr.tone)
        assertTrue(emptyRosterNoErr.isRetryable)

        val fullySynced = resolveSyncBadgeState(
            isSyncing = false,
            liveSyncError = null,
            lastSyncedTime = "12:22 AM",
            requireCourtRoster = true,
            hasSelectedComplex = true,
            selectableCourtCount = 8
        )
        assertEquals(SyncBadgeTone.SYNCED, fullySynced.tone)
        assertFalse(fullySynced.isRetryable)
        assertEquals("Live Govt Sync • 12:22 AM", fullySynced.label)

        val pausedSync = resolveSyncBadgeState(
            isSyncing = false,
            liveSyncError = "Previous error",
            lastSyncedTime = "12:22 AM",
            requireCourtRoster = true,
            hasSelectedComplex = true,
            selectableCourtCount = 0,
            isSyncPaused = true
        )
        assertEquals(SyncBadgeTone.WARNING, pausedSync.tone)
        assertFalse(pausedSync.isRetryable)
        assertTrue(pausedSync.label.contains("Sync Paused", ignoreCase = true))
    }

    @Test
    fun parseHighCourtOptionResponse_parsesDelimitedBomJsonWrappedAndHtmlOptions() {
        val standard = "\uFEFF0~Select Bench#1~Calcutta High Court - Original Side#2~Calcutta High Court - Appellate Side#3~Circuit Bench at Jalpaiguri"
        val parsedStandard = ECourtsHtmlParser.parseHighCourtOptionResponse(standard)
        assertEquals(3, parsedStandard.size)
        assertEquals("1", parsedStandard[0].code)
        assertEquals("Calcutta High Court - Original Side", parsedStandard[0].label)
        assertEquals("3", parsedStandard[2].code)

        val jsonWrapped = """{"bench_list":"0~Select Bench#1~Principal Bench at Kolkata#2~Port Blair Bench"}"""
        val parsedJson = ECourtsHtmlParser.parseHighCourtOptionResponse(jsonWrapped)
        assertEquals(2, parsedJson.size)
        assertEquals("Principal Bench at Kolkata", parsedJson[0].label)
        assertEquals("Port Blair Bench", parsedJson[1].label)

        val jsonHtml = """{"data":"\u003coption value='0'\u003eSelect Bench\u003c\/option\u003e\u003coption value='1'\u003ePrincipal Bench\u003c\/option\u003e"}"""
        val parsedHtml = ECourtsHtmlParser.parseHighCourtOptionResponse(jsonHtml)
        assertEquals(1, parsedHtml.size)
        assertEquals("1", parsedHtml[0].code)
        assertEquals("Principal Bench", parsedHtml[0].label)
    }

    @Test
    fun appCustomizationEngine_perCourtSyncTogglesRespectPriorityAndRoundTripJson() {
        val defaults = AppCustomizationConfig()
        assertEquals(
            listOf(CourtTier.DISTRICT_COURT, CourtTier.SUPREME_COURT, CourtTier.HIGH_COURT),
            AppCustomizationEngine.enabledCourtSyncTiers(defaults)
        )
        assertEquals(CourtTier.DISTRICT_COURT, AppCustomizationEngine.preferredStartupSyncTier(defaults))

        // Disable District Court -> priority falls back to Supreme Court next
        val noDistrict = AppCustomizationEngine.setCourtTierSyncEnabled(defaults, CourtTier.DISTRICT_COURT, false)
        assertFalse(AppCustomizationEngine.isCourtTierSyncEnabled(noDistrict, CourtTier.DISTRICT_COURT))
        assertTrue(AppCustomizationEngine.isCourtTierSyncEnabled(noDistrict, CourtTier.SUPREME_COURT))
        assertTrue(AppCustomizationEngine.isCourtTierSyncEnabled(noDistrict, CourtTier.HIGH_COURT))
        assertEquals(CourtTier.SUPREME_COURT, AppCustomizationEngine.preferredStartupSyncTier(noDistrict))

        // Disable Supreme Court too -> High Court becomes startup sync tier
        val onlyHigh = AppCustomizationEngine.setCourtTierSyncEnabled(noDistrict, CourtTier.SUPREME_COURT, false)
        assertEquals(listOf(CourtTier.HIGH_COURT), AppCustomizationEngine.enabledCourtSyncTiers(onlyHigh))
        assertEquals(CourtTier.HIGH_COURT, AppCustomizationEngine.preferredStartupSyncTier(onlyHigh))

        // Disable all three -> preferredStartupSyncTier is null (no network sync on launch)
        val noneEnabled = AppCustomizationEngine.setCourtTierSyncEnabled(onlyHigh, CourtTier.HIGH_COURT, false)
        assertTrue(AppCustomizationEngine.enabledCourtSyncTiers(noneEnabled).isEmpty())
        assertNull(AppCustomizationEngine.preferredStartupSyncTier(noneEnabled))

        // JSON serialize / deserialize preserves all 3 toggle values faithfully
        val onlyDistrictAndHigh = AppCustomizationEngine.setCourtTierSyncEnabled(defaults, CourtTier.SUPREME_COURT, false)
        val restored = AppCustomizationEngine.deserialize(AppCustomizationEngine.serialize(onlyDistrictAndHigh))
        assertTrue(restored != null)
        assertTrue(restored!!.syncDistrictCourtEnabled)
        assertFalse(restored.syncSupremeCourtEnabled)
        assertTrue(restored.syncHighCourtEnabled)
    }
}

