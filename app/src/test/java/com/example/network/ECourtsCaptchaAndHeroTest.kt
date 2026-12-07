package com.example.network

import com.example.ui.components.computeAiJudgeHeroLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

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
}
