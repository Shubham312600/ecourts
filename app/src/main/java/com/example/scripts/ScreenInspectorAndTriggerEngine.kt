package com.example.scripts

import com.example.data.AppExtensionScript
import com.example.data.ScriptTriggerCondition
import com.example.data.ScriptTriggerEvent
import com.example.data.ScriptUiTarget
import org.json.JSONArray
import org.json.JSONObject

/**
 * Represents one structured visible item/field on the active screen of eCourts AI.
 * Security boundary: never includes CAPTCHA images, CAPTCHA inputs, API keys, or auth secrets.
 */
data class ScreenElement(
    val id: String,
    val role: String,
    val label: String,
    val value: String,
    val section: String,
    val selector: String
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("role", role)
        put("label", label)
        put("value", value)
        put("section", section)
        put("selector", selector)
    }
}

/**
 * Structured snapshot of everything currently visible on the active eCourts AI screen.
 */
data class ScreenSnapshot(
    val activeScreen: ScriptUiTarget,
    val screenLabel: String,
    val stateJson: JSONObject,
    val elements: List<ScreenElement>,
    val visibleText: String,
    val fingerprint: String
) {
    fun toFullRuntimeJson(): JSONObject = JSONObject(stateJson.toString()).apply {
        put("activeScreen", activeScreen.name)
        put("screenLabel", screenLabel)
        put("visibleText", visibleText)
        val elArr = JSONArray()
        elements.forEach { elArr.put(it.toJsonObject()) }
        put("elements", elArr)
    }
}

data class TriggerMatchResult(
    val matched: Boolean,
    val reason: String = "",
    val matchedText: String = "",
    val groups: List<String> = emptyList()
)

/**
 * Pure selector query engine capable of selecting specific data from the live ScreenSnapshot
 * using JSON paths, wildcards ([*]), element IDs (#id), labels (@label:...), sections (@section:...),
 * or regex extraction (regex:... or /.../).
 */
object ScreenSelectorEngine {

    fun selectValues(snapshot: ScreenSnapshot, rawSelector: String): List<String> {
        val selector = rawSelector.trim()
        if (selector.isBlank()) return emptyList()

        // 1. Regex extraction on visible screen text: "regex:..." or "/pattern/flags"
        if (selector.startsWith("regex:", ignoreCase = true)) {
            val pattern = selector.substring(6).trim()
            return runRegexExtraction(snapshot.visibleText, pattern, ignoreCase = false)
        }
        if (selector.startsWith("/") && selector.length > 2) {
            val lastSlash = selector.lastIndexOf('/')
            if (lastSlash > 0) {
                val pattern = selector.substring(1, lastSlash)
                val flags = selector.substring(lastSlash + 1)
                return runRegexExtraction(
                    snapshot.visibleText,
                    pattern,
                    ignoreCase = flags.contains('i', ignoreCase = true)
                )
            }
        }

        // 2. Element ID lookup: "#jurisdiction_district"
        if (selector.startsWith("#")) {
            val targetId = selector.substring(1).trim()
            return snapshot.elements
                .filter { it.id.equals(targetId, ignoreCase = true) }
                .map { it.value }
                .filter { it.isNotBlank() }
        }

        // 3. Label lookup: "@label:Next Hearing"
        if (selector.startsWith("@label:", ignoreCase = true)) {
            val needle = selector.substring(7).trim()
            if (needle.isBlank()) return emptyList()
            return snapshot.elements
                .filter { it.label.contains(needle, ignoreCase = true) }
                .map { it.value }
                .filter { it.isNotBlank() }
        }

        // 4. Section lookup: "@section:Cause List"
        if (selector.startsWith("@section:", ignoreCase = true)) {
            val needle = selector.substring(9).trim()
            if (needle.isBlank()) return emptyList()
            return snapshot.elements
                .filter { it.section.contains(needle, ignoreCase = true) }
                .map { "${it.label}: ${it.value}" }
                .filter { it.isNotBlank() }
        }

        // 5. Structured JSON path lookup (e.g. "activeCase.cnr", "causeList.entries[*].caseNumber")
        val resolved = resolvePath(snapshot.stateJson, selector)
        return flattenToStrings(resolved)
    }

    fun selectSingleText(snapshot: ScreenSnapshot, rawSelector: String): String {
        return selectValues(snapshot, rawSelector).joinToString("\n")
    }

    private fun runRegexExtraction(text: String, pattern: String, ignoreCase: Boolean): List<String> {
        if (pattern.isBlank() || text.isBlank()) return emptyList()
        return runCatching {
            val options = if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet()
            val regex = Regex(pattern, options)
            regex.findAll(text)
                .map { match ->
                    if (match.groupValues.size > 1 && match.groupValues[1].isNotBlank()) {
                        match.groupValues[1]
                    } else {
                        match.value
                    }
                }
                .filter { it.isNotBlank() }
                .distinct()
                .take(100)
                .toList()
        }.getOrElse { emptyList() }
    }

    private fun resolvePath(root: Any?, path: String): List<Any?> {
        if (root == null) return emptyList()
        val tokens = tokenizePath(path)
        var current: List<Any?> = listOf(root)
        for (token in tokens) {
            if (current.isEmpty()) break
            val next = mutableListOf<Any?>()
            for (node in current) {
                when {
                    token == "*" -> {
                        if (node is JSONArray) {
                            for (i in 0 until node.length()) next.add(node.opt(i))
                        } else if (node is JSONObject) {
                            val keys = node.keys()
                            while (keys.hasNext()) next.add(node.opt(keys.next()))
                        }
                    }
                    token.toIntOrNull() != null -> {
                        val idx = token.toInt()
                        if (node is JSONArray && idx in 0 until node.length()) {
                            next.add(node.opt(idx))
                        }
                    }
                    else -> {
                        if (node is JSONObject && node.has(token) && !node.isNull(token)) {
                            next.add(node.opt(token))
                        } else if (node is JSONArray) {
                            for (i in 0 until node.length()) {
                                val item = node.opt(i)
                                if (item is JSONObject && item.has(token) && !item.isNull(token)) {
                                    next.add(item.opt(token))
                                }
                            }
                        }
                    }
                }
            }
            current = next
        }
        return current
    }

    private fun tokenizePath(path: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var i = 0
        while (i < path.length) {
            when (val ch = path[i]) {
                '.' -> {
                    if (sb.isNotEmpty()) {
                        out.add(sb.toString())
                        sb.clear()
                    }
                }
                '[' -> {
                    if (sb.isNotEmpty()) {
                        out.add(sb.toString())
                        sb.clear()
                    }
                    val close = path.indexOf(']', i + 1)
                    if (close > i + 1) {
                        out.add(path.substring(i + 1, close).trim().trim('\'', '"'))
                        i = close
                    }
                }
                else -> sb.append(ch)
            }
            i++
        }
        if (sb.isNotEmpty()) out.add(sb.toString())
        return out
    }

    private fun flattenToStrings(values: List<Any?>): List<String> {
        val out = mutableListOf<String>()
        fun collect(v: Any?) {
            when (v) {
                null, JSONObject.NULL -> Unit
                is JSONArray -> {
                    for (i in 0 until v.length()) collect(v.opt(i))
                }
                is JSONObject -> {
                    out.add(v.toString())
                }
                else -> {
                    val s = v.toString().trim()
                    if (s.isNotEmpty()) out.add(s)
                }
            }
        }
        values.forEach { collect(it) }
        return out
    }
}

/**
 * Evaluates whether an AppExtensionScript's custom trigger rules & cooldown allow automatic firing.
 */
object ScriptTriggerMatcher {

    fun shouldFire(
        script: AppExtensionScript,
        event: ScriptTriggerEvent,
        snapshot: ScreenSnapshot,
        nowMillis: Long = System.currentTimeMillis()
    ): TriggerMatchResult {
        if (!script.enabled) return TriggerMatchResult(false, "disabled")

        val isEventCompatible = when {
            script.trigger == event -> true
            script.trigger == ScriptTriggerEvent.CUSTOM_RULE_MATCH &&
                (event == ScriptTriggerEvent.ON_SCREEN_DATA_CHANGED ||
                    event == ScriptTriggerEvent.ON_TAB_SWITCH ||
                    event == ScriptTriggerEvent.ON_CAUSE_LIST_LOADED ||
                    event == ScriptTriggerEvent.ON_SEARCH_RESULTS_LOADED ||
                    event == ScriptTriggerEvent.ON_CASE_OPENED) -> true
            else -> false
        }
        if (!isEventCompatible) return TriggerMatchResult(false, "event_mismatch")

        val cond = script.triggerCondition

        // Cooldown guard (except manual runs)
        if (event != ScriptTriggerEvent.MANUAL_QUICK_BUTTON) {
            val minCooldownMs = if (script.trigger == ScriptTriggerEvent.ON_INTERVAL_TIMER) {
                cond.intervalSeconds.coerceAtLeast(15) * 1000L
            } else {
                cond.cooldownSeconds.coerceAtLeast(0) * 1000L
            }
            val lastRun = script.lastRunAtMillis ?: 0L
            if (minCooldownMs > 0L && (nowMillis - lastRun) < minCooldownMs) {
                return TriggerMatchResult(false, "cooldown_active")
            }
        }

        return evaluateCondition(cond, snapshot, requireAtLeastOneRule = script.trigger == ScriptTriggerEvent.CUSTOM_RULE_MATCH)
    }

    fun evaluateCondition(
        cond: ScriptTriggerCondition,
        snapshot: ScreenSnapshot,
        requireAtLeastOneRule: Boolean = false
    ): TriggerMatchResult {
        if (requireAtLeastOneRule && !cond.hasCustomFilter()) {
            return TriggerMatchResult(false, "no_custom_rule_configured")
        }

        // 1. Target screen filter
        if (cond.targetScreen != ScriptUiTarget.ALL_SCREENS && cond.targetScreen != snapshot.activeScreen) {
            return TriggerMatchResult(false, "screen_mismatch")
        }

        var matchedText = ""
        var matchedGroups: List<String> = emptyList()

        // 2. Substring match on visible screen text
        if (cond.textContains.isNotBlank()) {
            if (!snapshot.visibleText.contains(cond.textContains.trim(), ignoreCase = true)) {
                return TriggerMatchResult(false, "text_not_found")
            }
            matchedText = cond.textContains.trim()
        }

        // 3. Regex match on visible screen text
        if (cond.regexPattern.isNotBlank()) {
            val regexMatch = runCatching {
                Regex(cond.regexPattern.trim()).find(snapshot.visibleText)
            }.getOrNull() ?: return TriggerMatchResult(false, "regex_not_matched")
            matchedText = regexMatch.value
            matchedGroups = regexMatch.groupValues
        }

        // 4. Structured field selector match
        if (cond.fieldPath.isNotBlank()) {
            val selected = ScreenSelectorEngine.selectValues(snapshot, cond.fieldPath)
            if (selected.isEmpty()) return TriggerMatchResult(false, "field_empty")
            val expected = cond.fieldEquals.trim()
            if (expected.isNotBlank()) {
                val anyMatch = selected.any { it.contains(expected, ignoreCase = true) }
                if (!anyMatch) return TriggerMatchResult(false, "field_value_mismatch")
            }
            if (matchedText.isBlank()) matchedText = selected.first()
        }

        return TriggerMatchResult(
            matched = true,
            reason = "matched",
            matchedText = matchedText,
            groups = matchedGroups
        )
    }
}
