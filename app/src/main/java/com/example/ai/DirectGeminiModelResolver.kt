package com.example.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

/**
 * Shared direct Gemini API model resolver for `com.example.ai` controllers (including
 * `AiCourtController` and `VehicleAiController`).
 *
 * Discovers `generateContent`-capable Gemini models available for the user's personal API key
 * via `GET https://generativelanguage.googleapis.com/v1beta/models`, caches results per key hash,
 * and falls back gracefully to ordered default Gemini model candidates if discovery is unavailable.
 */
object DirectGeminiModelResolver {

    const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
    const val DIRECT_GEMINI_BASE = BASE_URL
    const val PRIMARY_MODEL = "gemini-2.5-flash"
    const val FALLBACK_MODEL = "gemini-2.5-flash-lite"

    val DEFAULT_MODELS: List<String> = listOf(
        "gemini-2.5-flash",
        "gemini-2.5-flash-lite",
        "gemini-2.0-flash",
        "gemini-1.5-flash"
    )

    private const val CACHE_TTL_MS = 10 * 60 * 1000L
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 12_000

    private data class CachedEntry(
        val models: List<String>,
        val timestampMs: Long
    )

    @Volatile
    private var lastActiveModel: String = PRIMARY_MODEL

    private val cache = ConcurrentHashMap<Int, CachedEntry>()

    val activeModelLabel: String
        get() = lastActiveModel

    fun activeModelLabel(): String = lastActiveModel

    fun activeModelLabel(apiKey: String?): String {
        val trimmed = apiKey?.trim().orEmpty()
        if (trimmed.isBlank()) return lastActiveModel
        val cached = cache[trimmed.hashCode()]?.models?.firstOrNull()
        return cached ?: lastActiveModel
    }

    fun activeModelLabel(apiKey: String?, preferredModel: String?): String {
        val pref = preferredModel?.let { normalizeModelName(it) }.orEmpty()
        val trimmed = apiKey?.trim().orEmpty()
        if (trimmed.isNotBlank()) {
            val cached = cache[trimmed.hashCode()]?.models
            if (!cached.isNullOrEmpty()) {
                val ranked = if (pref.isNotBlank()) {
                    rankCandidateModels(cached, listOf(pref))
                } else {
                    rankCandidateModels(cached, DEFAULT_MODELS)
                }
                ranked.firstOrNull()?.let { return it }
            }
        }
        return pref.ifBlank { lastActiveModel }
    }

    fun activeModelLabel(usePersonalApiKey: Boolean): String =
        if (usePersonalApiKey) lastActiveModel else PRIMARY_MODEL

    fun recordActiveModel(modelName: String) {
        val normalized = normalizeModelName(modelName)
        if (normalized.isNotBlank()) {
            lastActiveModel = normalized
        }
    }

    fun clearCache() {
        cache.clear()
        lastActiveModel = PRIMARY_MODEL
    }

    fun normalizeModelName(raw: String): String =
        raw.trim().removePrefix("models/").trim()

    fun candidateModels(preferredModels: List<String> = DEFAULT_MODELS): List<String> {
        val merged = LinkedHashSet<String>()
        preferredModels.forEach { m ->
            val norm = normalizeModelName(m)
            if (norm.isNotBlank()) merged.add(norm)
        }
        DEFAULT_MODELS.forEach { merged.add(it) }
        return merged.toList()
    }

    fun isModelNotFoundError(httpCode: Int, errorBody: String): Boolean {
        if (httpCode == 404) return true
        val lower = errorBody.lowercase()
        return ("not found" in lower && "model" in lower) ||
            "not supported for generatecontent" in lower ||
            "invalid model" in lower
    }

    /**
     * Resolves an ordered list of working Gemini model names for [apiKey].
     * Preferred models available for the key are placed first, followed by other discovered
     * Gemini flash/pro models, then safe defaults.
     */
    suspend fun resolveModels(
        apiKey: String,
        preferredModels: List<String> = DEFAULT_MODELS,
        forceRefresh: Boolean = false
    ): List<String> {
        val trimmedKey = apiKey.trim()
        val fallbackList = candidateModels(preferredModels)
        if (trimmedKey.isBlank()) return fallbackList

        val cacheKey = trimmedKey.hashCode()
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            val cached = cache[cacheKey]
            if (cached != null && (now - cached.timestampMs) < CACHE_TTL_MS && cached.models.isNotEmpty()) {
                val ranked = rankCandidateModels(cached.models, preferredModels)
                ranked.firstOrNull()?.let { lastActiveModel = it }
                return ranked
            }
        }

        val discovered = runCatching { fetchAvailableModels(trimmedKey) }.getOrDefault(emptyList())
        if (discovered.isNotEmpty()) {
            cache[cacheKey] = CachedEntry(models = discovered, timestampMs = now)
            val ranked = rankCandidateModels(discovered, preferredModels)
            ranked.firstOrNull()?.let { lastActiveModel = it }
            return ranked
        }
        return fallbackList
    }

    suspend fun resolve(
        apiKey: String,
        preferredModels: List<String> = DEFAULT_MODELS
    ): List<String> = resolveModels(apiKey = apiKey, preferredModels = preferredModels)

    suspend fun getModels(apiKey: String): List<String> = resolveModels(apiKey = apiKey)

    suspend fun resolvePrimaryModel(
        apiKey: String,
        preferredModels: List<String> = DEFAULT_MODELS
    ): String = resolveModels(apiKey = apiKey, preferredModels = preferredModels).firstOrNull() ?: PRIMARY_MODEL

    suspend fun resolveBestModel(
        apiKey: String,
        preferredModels: List<String> = DEFAULT_MODELS
    ): String = resolvePrimaryModel(apiKey = apiKey, preferredModels = preferredModels)

    suspend fun resolveModel(
        apiKey: String,
        preferredModels: List<String> = DEFAULT_MODELS
    ): String = resolvePrimaryModel(apiKey = apiKey, preferredModels = preferredModels)

    private suspend fun fetchAvailableModels(apiKey: String): List<String> = withContext(Dispatchers.IO) {
        val conn = (URL(BASE_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("x-goog-api-key", apiKey)
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) return@withContext emptyList()
            val body = conn.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
            parseAvailableGenerateContentModels(body)
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseAvailableGenerateContentModels(jsonText: String): List<String> {
        val trimmed = jsonText.trim()
        if (!trimmed.startsWith("{")) return emptyList()
        val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONArray("models") ?: return emptyList()
        val results = LinkedHashSet<String>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val rawName = normalizeModelName(item.optString("name"))
            if (rawName.isBlank() || !rawName.startsWith("gemini", ignoreCase = true)) continue
            val methods = item.optJSONArray("supportedGenerationMethods")
            var supportsGenerateContent = methods == null
            if (methods != null) {
                for (m in 0 until methods.length()) {
                    if (methods.optString(m).equals("generateContent", ignoreCase = true)) {
                        supportsGenerateContent = true
                        break
                    }
                }
            }
            if (supportsGenerateContent) {
                results.add(rawName)
            }
        }
        return results.toList()
    }

    internal fun rankCandidateModels(
        discovered: List<String>,
        preferredModels: List<String> = DEFAULT_MODELS
    ): List<String> {
        val availableLower = discovered.associateBy { it.lowercase() }
        val ranked = LinkedHashSet<String>()

        // 1. Preferred models that are confirmed available
        preferredModels.forEach { pref ->
            val norm = normalizeModelName(pref)
            val matched = availableLower[norm.lowercase()]
            if (matched != null) ranked.add(matched)
        }
        // 2. Built-in default models that are confirmed available
        DEFAULT_MODELS.forEach { def ->
            val matched = availableLower[def.lowercase()]
            if (matched != null) ranked.add(matched)
        }
        // 3. Any other discovered flash models, then remaining Gemini models
        discovered.filter { "flash" in it.lowercase() && "tts" !in it.lowercase() && "image" !in it.lowercase() }
            .forEach { ranked.add(it) }
        discovered.filter { "tts" !in it.lowercase() && "embedding" !in it.lowercase() }
            .forEach { ranked.add(it) }

        if (ranked.isEmpty()) {
            return candidateModels(preferredModels)
        }
        return ranked.toList()
    }
}
