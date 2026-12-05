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

    private fun prefixFor(tier: CourtTier): String =
        if (tier == CourtTier.HIGH_COURT) "hc_" else "dc_"

    companion object {
        private const val PREFS_NAME = "ecourts_ai_local_settings"
        private const val KEY_LAST_TIER = "last_court_tier"
        private const val KEY_PERSONAL_GEMINI_API_KEY = "personal_gemini_api_key"
        private const val KEY_CASE_VAULT_TREE_URI = "case_vault_tree_uri"
        private const val KEY_CASE_VAULT_FOLDER_LABEL = "case_vault_folder_label"
    }
}
