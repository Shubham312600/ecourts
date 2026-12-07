package com.example.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
