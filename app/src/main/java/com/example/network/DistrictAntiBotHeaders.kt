package com.example.network

/**
 * Pure parser and header builder for the rotating anti-bot request headers enforced by
 * `services.ecourts.gov.in/ecourtindia_v6/` (defined in `js/components.js`).
 *
 * The District Court portal gates every AJAX POST (including CAPTCHA-free dropdown endpoints such
 * as `fillDistrict`, `fillcomplex`, and `fillCauseList`) on custom HTTP request headers carrying a
 * rotating `delimeter` secret. Both the secret value and the header names rotate periodically.
 */
object DistrictAntiBotHeaders {

    private const val DEFAULT_BASE_URL = "https://services.ecourts.gov.in/ecourtindia_v6/"
    private const val DEFAULT_COMPONENTS_JS_PATH = "js/components.js"
    private const val DELIMETER_VAR = "delimeter"

    private val FALLBACK_HEADER_SPEC: Map<String, String?> = linkedMapOf(
        DELIMETER_VAR to null,
        "Xgy786trbsd7y" to null
    )

    private val COMPONENTS_JS_RE = Regex(
        """(?:/?ecourtindia_v6/)?(js/components\.js(?:\?[^"'\s<>]+)?)""",
        RegexOption.IGNORE_CASE
    )

    private val DELIMETER_RE = Regex(
        """(?:var|let|const)\s+delimeter\s*=\s*["']([^"']+)["']"""
    )

    private val HEADERS_BLOCK_RE = Regex(
        """headers\s*:\s*\{([^{}]*)\}"""
    )

    private val HEADER_ENTRY_RE = Regex(
        """(?:["']([A-Za-z0-9_-]+)["']|([A-Za-z_$][\w$-]*))\s*:\s*(?:["']([^"']*)["']|([A-Za-z_$][\w$]*))"""
    )

    private val IGNORED_CAPTURED_HEADERS = setOf(
        "accept",
        "accept-encoding",
        "accept-language",
        "authorization",
        "cache-control",
        "connection",
        "content-length",
        "content-type",
        "cookie",
        "host",
        "origin",
        "pragma",
        "referer",
        "sec-fetch-dest",
        "sec-fetch-mode",
        "sec-fetch-site",
        "user-agent",
        "x-requested-with"
    )

    /**
     * Resolves the exact cache-busted `js/components.js?v=...` URL from portal HTML.
     */
    fun resolveComponentsJsUrl(homeHtml: String?, baseUrl: String = DEFAULT_BASE_URL): String {
        val normalizedBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val match = COMPONENTS_JS_RE.find(homeHtml.orEmpty())
        val relPath = match?.groupValues?.getOrNull(1)?.trim().orEmpty()
            .ifBlank { DEFAULT_COMPONENTS_JS_PATH }
        return normalizedBase + relPath.removePrefix("/")
    }

    /**
     * Extracts the rotating `delimeter` secret literal from `js/components.js`.
     */
    fun parseDelimeter(jsSource: String?): String {
        if (jsSource.isNullOrBlank()) return ""
        return DELIMETER_RE.find(jsSource)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    /**
     * Extracts the `headers: { ... }` spec from `ajaxCall()` inside `js/components.js`.
     * A `null` map value indicates the header receives the rotating `delimeter` secret;
     * a non-null string value indicates a literal header value.
     */
    fun parseAjaxHeaderSpec(jsSource: String?): Map<String, String?> {
        if (jsSource.isNullOrBlank()) return emptyMap()
        for (blockMatch in HEADERS_BLOCK_RE.findAll(jsSource)) {
            val block = blockMatch.groupValues.getOrNull(1).orEmpty()
            val spec = linkedMapOf<String, String?>()
            for (entry in HEADER_ENTRY_RE.findAll(block)) {
                val key = entry.groupValues[1].ifBlank { entry.groupValues[2] }.trim()
                val literal = entry.groupValues[3]
                val identifier = entry.groupValues[4].trim()
                if (key.isBlank()) continue
                if (identifier.isEmpty()) {
                    spec[key] = literal
                } else if (identifier == DELIMETER_VAR) {
                    spec[key] = null
                }
            }
            if (spec.values.any { it == null }) {
                return spec
            }
        }
        return emptyMap()
    }

    /**
     * Filters custom headers intercepted from live XHR traffic to retain only anti-bot headers.
     */
    fun filterCapturedAntiBotHeaders(rawHeaders: Map<String, String>): Map<String, String> {
        if (rawHeaders.isEmpty()) return emptyMap()
        val out = linkedMapOf<String, String>()
        rawHeaders.forEach { (name, value) ->
            val cleanName = name.trim()
            val cleanValue = value.trim()
            if (cleanName.isNotBlank() &&
                cleanValue.isNotBlank() &&
                cleanName.lowercase() !in IGNORED_CAPTURED_HEADERS
            ) {
                out[cleanName] = cleanValue
            }
        }
        return out
    }

    /**
     * Builds the final map of District Court anti-bot HTTP request headers from the parsed
     * `components.js` spec/secret and any live headers captured from portal XHRs.
     */
    fun buildRequestHeaders(
        delimeter: String,
        spec: Map<String, String?> = emptyMap(),
        capturedLiveHeaders: Map<String, String> = emptyMap()
    ): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val cleanSecret = delimeter.trim()
        val effectiveSpec = spec.ifEmpty { if (cleanSecret.isNotBlank()) FALLBACK_HEADER_SPEC else emptyMap() }
        effectiveSpec.forEach { (name, literal) ->
            val cleanName = name.trim()
            if (cleanName.isBlank()) return@forEach
            val value = literal ?: cleanSecret
            if (value.isNotBlank()) {
                result[cleanName] = value
            }
        }
        // Live headers intercepted directly from the portal's own ajaxCall() take precedence.
        filterCapturedAntiBotHeaders(capturedLiveHeaders).forEach { (name, value) ->
            result[name] = value
        }
        return result
    }
}
