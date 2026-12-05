package com.example.data

import android.content.Context
import android.content.SharedPreferences

data class SavedJurisdiction(
    val state: String = "",
    val district: String = "",
    val complex: String = "",
    val courtHall: String = ""
)

/**
 * Private on-device storage for:
 * 1. Last selected jurisdiction (State, District, Court Complex, Court/Judge) per CourtTier
 *    so the app immediately restores the user's chosen court on every launch.
 * 2. Optional user-entered personal Gemini API key (stored strictly on this device; never
 *    hardcoded in the APK, never written to `.env`, and never uploaded to Firestore).
 */
class LocalSettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLastCourtTier(): CourtTier {
        val raw = prefs.getString(KEY_LAST_TIER, null)
        return parseCourtTier(raw)
    }

    fun saveLastCourtTier(tier: CourtTier) {
        prefs.edit().putString(KEY_LAST_TIER, tier.name).apply()
    }

    fun getSavedJurisdiction(tier: CourtTier): SavedJurisdiction {
        val p = prefixFor(tier)
        return SavedJurisdiction(
            state = prefs.getString("${p}state", "").orEmpty(),
            district = prefs.getString("${p}district", "").orEmpty(),
            complex = prefs.getString("${p}complex", "").orEmpty(),
            courtHall = prefs.getString("${p}court", "").orEmpty()
        )
    }

    fun saveJurisdiction(
        tier: CourtTier,
        state: String? = null,
        district: String? = null,
        complex: String? = null,
        courtHall: String? = null
    ) {
        val p = prefixFor(tier)
        prefs.edit().apply {
            putString(KEY_LAST_TIER, tier.name)
            if (state != null) putString("${p}state", state.trim())
            if (district != null) putString("${p}district", district.trim())
            if (complex != null) putString("${p}complex", complex.trim())
            if (courtHall != null) putString("${p}court", courtHall.trim())
        }.apply()
    }

    fun getPersonalGeminiApiKey(): String =
        prefs.getString(KEY_PERSONAL_GEMINI_API_KEY, "").orEmpty().trim()

    fun hasPersonalGeminiApiKey(): Boolean = getPersonalGeminiApiKey().isNotBlank()

    fun savePersonalGeminiApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        prefs.edit().apply {
            if (cleaned.isBlank()) {
                remove(KEY_PERSONAL_GEMINI_API_KEY)
            } else {
                putString(KEY_PERSONAL_GEMINI_API_KEY, cleaned)
            }
        }.apply()
    }

    fun clearPersonalGeminiApiKey() {
        prefs.edit().remove(KEY_PERSONAL_GEMINI_API_KEY).apply()
    }

    fun getMaskedPersonalGeminiApiKey(): String {
        val key = getPersonalGeminiApiKey()
        if (key.isBlank()) return "Not configured"
        if (key.length <= 10) return "••••••"
        return "${key.take(6)}••••••${key.takeLast(4)}"
    }

    fun getCaseVaultTreeUri(): String? =
        prefs.getString(KEY_CASE_VAULT_TREE_URI, null)?.takeIf { it.isNotBlank() }

    fun getCaseVaultFolderLabel(): String =
        prefs.getString(KEY_CASE_VAULT_FOLDER_LABEL, null)?.takeIf { it.isNotBlank() }
            ?: "Downloads / eCourts AI"

    fun saveCaseVaultFolder(treeUri: String, displayLabel: String) {
        prefs.edit()
            .putString(KEY_CASE_VAULT_TREE_URI, treeUri)
            .putString(KEY_CASE_VAULT_FOLDER_LABEL, displayLabel)
            .apply()
    }

    fun clearCaseVaultFolder() {
        prefs.edit()
            .remove(KEY_CASE_VAULT_TREE_URI)
            .remove(KEY_CASE_VAULT_FOLDER_LABEL)
            .apply()
    }

    // --- v2.0 Auto Hearing Alarms ---

    fun getAutoHearingAlarmConfig(): AutoHearingAlarmConfig = AutoHearingAlarmConfig(
        enabled = prefs.getBoolean(KEY_AUTO_HEARING_ALARMS_ENABLED, true),
        eveningBeforeEnabled = prefs.getBoolean(KEY_AUTO_ALARM_EVENING_ENABLED, true),
        eveningBeforeTime = normalizeReminderTime24h(prefs.getString(KEY_AUTO_ALARM_EVENING_TIME, "20:00")),
        morningOfEnabled = prefs.getBoolean(KEY_AUTO_ALARM_MORNING_ENABLED, true),
        morningOfTime = normalizeReminderTime24h(prefs.getString(KEY_AUTO_ALARM_MORNING_TIME, "08:30"))
    )

    fun saveAutoHearingAlarmConfig(config: AutoHearingAlarmConfig) {
        prefs.edit()
            .putBoolean(KEY_AUTO_HEARING_ALARMS_ENABLED, config.enabled)
            .putBoolean(KEY_AUTO_ALARM_EVENING_ENABLED, config.eveningBeforeEnabled)
            .putString(KEY_AUTO_ALARM_EVENING_TIME, normalizeReminderTime24h(config.eveningBeforeTime))
            .putBoolean(KEY_AUTO_ALARM_MORNING_ENABLED, config.morningOfEnabled)
            .putString(KEY_AUTO_ALARM_MORNING_TIME, normalizeReminderTime24h(config.morningOfTime))
            .apply()
    }

    // --- v2.0 Courtroom Reading Mode & Font Size ---

    fun getReadingFontScale(): Float =
        prefs.getFloat(KEY_READING_FONT_SCALE, 1.0f).coerceIn(0.85f, 1.40f)

    fun saveReadingFontScale(scale: Float) {
        prefs.edit().putFloat(KEY_READING_FONT_SCALE, scale.coerceIn(0.85f, 1.40f)).apply()
    }

    fun isCourtroomLowGlareEnabled(): Boolean =
        prefs.getBoolean(KEY_COURTROOM_LOW_GLARE, false)

    fun setCourtroomLowGlareEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_COURTROOM_LOW_GLARE, enabled).apply()
    }

    // --- v2.0 Major Release Announcement ---

    fun hasSeenWhatsNewV2(): Boolean =
        prefs.getBoolean(KEY_SEEN_WHATS_NEW_V2, false)

    fun markWhatsNewV2Seen() {
        prefs.edit().putBoolean(KEY_SEEN_WHATS_NEW_V2, true).apply()
    }

    private fun prefixFor(tier: CourtTier): String =
        if (tier == CourtTier.HIGH_COURT) "hc_" else "dc_"

    companion object {
        private const val PREFS_NAME = "ecourts_ai_local_settings"
        private const val KEY_LAST_TIER = "last_court_tier"
        private const val KEY_PERSONAL_GEMINI_API_KEY = "personal_gemini_api_key"
        private const val KEY_CASE_VAULT_TREE_URI = "case_vault_tree_uri"
        private const val KEY_CASE_VAULT_FOLDER_LABEL = "case_vault_folder_label"
        private const val KEY_AUTO_HEARING_ALARMS_ENABLED = "auto_hearing_alarms_enabled"
        private const val KEY_AUTO_ALARM_EVENING_ENABLED = "auto_alarm_evening_enabled"
        private const val KEY_AUTO_ALARM_EVENING_TIME = "auto_alarm_evening_time"
        private const val KEY_AUTO_ALARM_MORNING_ENABLED = "auto_alarm_morning_enabled"
        private const val KEY_AUTO_ALARM_MORNING_TIME = "auto_alarm_morning_time"
        private const val KEY_READING_FONT_SCALE = "reading_font_scale"
        private const val KEY_COURTROOM_LOW_GLARE = "courtroom_low_glare"
        private const val KEY_SEEN_WHATS_NEW_V2 = "seen_whats_new_v2_0_0"
    }
}
