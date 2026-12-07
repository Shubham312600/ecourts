package com.example.ai

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class DirectGeminiModelResolverTest {

    @Test
    fun normalizeModelName_stripsModelsPrefixAndWhitespace() {
        assertEquals("gemini-2.5-flash", DirectGeminiModelResolver.normalizeModelName("models/gemini-2.5-flash"))
        assertEquals("gemini-2.5-flash-lite", DirectGeminiModelResolver.normalizeModelName("  gemini-2.5-flash-lite  "))
    }

    @Test
    fun parseAvailableGenerateContentModels_filtersToGenerateContentGeminiModels() {
        val payload = """
            {
              "models": [
                {
                  "name": "models/gemini-2.5-flash",
                  "supportedGenerationMethods": ["generateContent", "countTokens"]
                },
                {
                  "name": "models/text-embedding-004",
                  "supportedGenerationMethods": ["embedContent"]
                },
                {
                  "name": "models/gemini-2.5-flash-lite",
                  "supportedGenerationMethods": ["generateContent"]
                },
                {
                  "name": "models/gemini-embedding-001",
                  "supportedGenerationMethods": ["embedContent"]
                }
              ]
            }
        """.trimIndent()

        val parsed = DirectGeminiModelResolver.parseAvailableGenerateContentModels(payload)
        assertEquals(listOf("gemini-2.5-flash", "gemini-2.5-flash-lite"), parsed)
    }

    @Test
    fun rankCandidateModels_prioritizesPreferredThenDefaultsThenOtherFlash() {
        val discovered = listOf(
            "gemini-2.0-pro",
            "gemini-2.5-flash-lite",
            "gemini-2.5-flash",
            "gemini-2.5-flash-tts"
        )
        val ranked = DirectGeminiModelResolver.rankCandidateModels(
            discovered = discovered,
            preferredModels = listOf("gemini-2.5-flash-lite")
        )
        assertEquals("gemini-2.5-flash-lite", ranked[0])
        assertEquals("gemini-2.5-flash", ranked[1])
        assertFalse(ranked.contains("gemini-2.5-flash-tts"))
    }

    @Test
    fun isModelNotFoundError_detects404AndUnsupportedModelMessages() {
        assertTrue(DirectGeminiModelResolver.isModelNotFoundError(404, ""))
        assertTrue(DirectGeminiModelResolver.isModelNotFoundError(400, "Model gemini-foo is not found for API version v1beta"))
        assertTrue(DirectGeminiModelResolver.isModelNotFoundError(400, "Model is not supported for generateContent"))
        assertFalse(DirectGeminiModelResolver.isModelNotFoundError(401, "API key not valid"))
    }

    @Test
    fun shouldAbortDirectGeminiFallback_abortsOnlyOnAuthOrApiKeyErrors() {
        assertTrue(shouldAbortDirectGeminiFallback("HTTP 401: Unauthorized"))
        assertTrue(shouldAbortDirectGeminiFallback("HTTP 403: Permission denied"))
        assertTrue(shouldAbortDirectGeminiFallback("API key not valid. Please pass a valid API key."))
        assertTrue(shouldAbortDirectGeminiFallback("UNAUTHENTICATED request"))
        assertFalse(shouldAbortDirectGeminiFallback("HTTP 404: models/gemini-2.5-flash is not found"))
        assertFalse(shouldAbortDirectGeminiFallback("HTTP 400: Invalid model specified"))
        assertFalse(shouldAbortDirectGeminiFallback("HTTP 503: Service temporarily overloaded"))
        assertFalse(shouldAbortDirectGeminiFallback(null))
    }

    @Test
    fun activeModelLabel_supportsPropertyAndAllOverloads() {
        DirectGeminiModelResolver.clearCache()
        assertEquals(DirectGeminiModelResolver.PRIMARY_MODEL, DirectGeminiModelResolver.activeModelLabel)
        assertEquals(DirectGeminiModelResolver.PRIMARY_MODEL, DirectGeminiModelResolver.activeModelLabel())
        assertEquals(DirectGeminiModelResolver.PRIMARY_MODEL, DirectGeminiModelResolver.activeModelLabel("fake-key"))
        assertEquals(DirectGeminiModelResolver.PRIMARY_MODEL, DirectGeminiModelResolver.activeModelLabel(null as String?))
        assertEquals(DirectGeminiModelResolver.PRIMARY_MODEL, DirectGeminiModelResolver.activeModelLabel(true))
        assertEquals("gemini-2.5-flash-lite", DirectGeminiModelResolver.activeModelLabel("fake-key", "models/gemini-2.5-flash-lite"))

        DirectGeminiModelResolver.recordActiveModel("models/gemini-2.5-flash-lite")
        assertEquals("gemini-2.5-flash-lite", DirectGeminiModelResolver.activeModelLabel)
        assertEquals("gemini-2.5-flash-lite", DirectGeminiModelResolver.activeModelLabel())
        DirectGeminiModelResolver.clearCache()
    }

    @Test
    fun executeWithResilientFallback_fallsBackAcrossModelsAndRecordsActiveModel() = runBlocking {
        DirectGeminiModelResolver.clearCache()
        val attempted = mutableListOf<String>()

        val pair = DirectGeminiModelResolver.executeWithResilientFallback(
            apiKey = "",
            preferredModels = listOf("gemini-bad-model", "gemini-2.5-flash-lite")
        ) { model ->
            attempted.add(model)
            if (model == "gemini-bad-model") {
                throw IOException("HTTP 404: Model gemini-bad-model is not found")
            }
            "ok:$model"
        }

        assertEquals("gemini-2.5-flash-lite", pair.first)
        assertEquals("ok:gemini-2.5-flash-lite", pair.second)
        assertEquals(listOf("gemini-bad-model", "gemini-2.5-flash-lite"), attempted)
        assertEquals("gemini-2.5-flash-lite", DirectGeminiModelResolver.activeModelLabel)
        DirectGeminiModelResolver.clearCache()
    }

    @Test
    fun executeWithResilientFallback_abortsImmediatelyOnApiKeyError() = runBlocking {
        DirectGeminiModelResolver.clearCache()
        var attempts = 0
        try {
            DirectGeminiModelResolver.executeWithResilientFallback(apiKey = "") { _ ->
                attempts++
                throw IOException("HTTP 401: API key not valid")
            }
            fail("Expected auth exception to abort immediately")
        } catch (e: IOException) {
            assertEquals(1, attempts)
            assertTrue(e.message.orEmpty().contains("401"))
        }
    }

    @Test
    fun executeWithResilientFallback_supportsAllOverloadSignatures() = runBlocking {
        DirectGeminiModelResolver.clearCache()
        assertEquals("a", DirectGeminiModelResolver.executeWithResilientFallback("") { "a" }.second)
        assertEquals("b", DirectGeminiModelResolver.executeWithResilientFallback("", 5_000L) { "b" }.second)
        assertEquals("c", DirectGeminiModelResolver.executeWithResilientFallback("", 5_000L, 6_000L) { "c" }.second)
        assertEquals("d", DirectGeminiModelResolver.executeWithResilientFallback("", "VehicleAI") { "d" }.second)
        assertEquals("e", DirectGeminiModelResolver.executeWithResilientFallback("", "VehicleAI", 5_000L) { "e" }.second)
        assertEquals("f", DirectGeminiModelResolver.executeWithResilientFallback("", "VehicleAI", 5_000L, 6_000L) { "f" }.second)
        assertEquals("g", DirectGeminiModelResolver.executeWithResilientFallback("", "VehicleAI", listOf("gemini-2.5-flash")) { "g" }.second)
        assertEquals("h", DirectGeminiModelResolver.executeWithResilientFallback(listOf("gemini-2.5-flash")) { "h" }.second)
        assertEquals("i", DirectGeminiModelResolver.executeWithResilientFallback("", listOf("gemini-2.5-flash"), 5_000L, 6_000L) { "i" }.second)
        assertTrue(DirectGeminiModelResolver.isModelNotFound(404, ""))
        assertTrue(DirectGeminiModelResolver.isTransientError(503))
        assertTrue(DirectGeminiModelResolver.isTransientError("HTTP 429 Too Many Requests"))
        assertEquals("gemini-2.5-flash", DirectGeminiModelResolver.formatModelLabel("models/gemini-2.5-flash"))
        DirectGeminiModelResolver.clearCache("fake-key")
        DirectGeminiModelResolver.invalidateCachedModels()
        DirectGeminiModelResolver.clearCache()
    }
}
