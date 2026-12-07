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

    // --- v4.0 Major Release Announcement ---

    fun hasSeenWhatsNewV2(): Boolean =
        prefs.getBoolean(KEY_SEEN_WHATS_NEW_V4, false)

    fun markWhatsNewV2Seen() {
        prefs.edit().putBoolean(KEY_SEEN_WHATS_NEW_V4, true).apply()
    }

    // --- v4.0 Master App Customization, Visibility Toggles & Developer Config ---

    fun getAppCustomizationConfig(): AppCustomizationConfig {
        val rawV4 = prefs.getString(KEY_CFG_JSON_V4, null)
        AppCustomizationEngine.deserialize(rawV4)?.let { return it }

        val personaRaw = prefs.getString(KEY_CFG_AI_PERSONA, AiPersonaStyle.ADVOCATE_PRO.name)
        val persona = AiPersonaStyle.entries.firstOrNull { it.name == personaRaw }
            ?: AiPersonaStyle.ADVOCATE_PRO
        return AppCustomizationEngine.sanitize(
            AppCustomizationConfig(
                fullGeminiBrainMode = prefs.getBoolean(KEY_CFG_FULL_GEMINI_BRAIN, true),
                adaptiveMemoryEnabled = prefs.getBoolean(KEY_CFG_ADAPTIVE_MEMORY, true),
                autoLearnPreferences = prefs.getBoolean(KEY_CFG_AUTO_LEARN_PREFS, true),
                inlineDocxPdfPreviewEnabled = prefs.getBoolean(KEY_CFG_INLINE_DOCX_PDF, true),
                streamingResponsesEnabled = prefs.getBoolean(KEY_CFG_STREAMING, true),
                quickActionChipsEnabled = prefs.getBoolean(KEY_CFG_QUICK_CHIPS, true),
                autoSaveChatHistory = prefs.getBoolean(KEY_CFG_AUTO_SAVE_CHAT, true),
                aiPersonaStyle = persona,
                smartCivilCriminalAutoSwitch = prefs.getBoolean(KEY_CFG_SMART_CIVIL_CRIMINAL, true),
                smartPartyQueryCleaner = prefs.getBoolean(KEY_CFG_SMART_PARTY_CLEANER, true),
                checkSavedCasesBeforeLiveLookup = prefs.getBoolean(KEY_CFG_CHECK_SAVED_FIRST, true),
                smartClipboardCnrDetector = prefs.getBoolean(KEY_CFG_CLIPBOARD_CNR, true),
                judicialAnimationsEnabled = prefs.getBoolean(KEY_CFG_ANIMATIONS, true),
                richAiTablesAndColorsEnabled = prefs.getBoolean(KEY_CFG_RICH_TABLES, true),
                compactChatBubbles = prefs.getBoolean(KEY_CFG_COMPACT_CHAT, false),
                hapticFeedbackEnabled = prefs.getBoolean(KEY_CFG_HAPTICS, true),
                developerModeEnabled = prefs.getBoolean(KEY_CFG_DEV_MODE, false),
                showAiToolCallBadges = prefs.getBoolean(KEY_CFG_TOOL_BADGES, true),
                showLiveDebugHud = prefs.getBoolean(KEY_CFG_DEBUG_HUD, false),
                verboseSyncDiagnostics = prefs.getBoolean(KEY_CFG_VERBOSE_SYNC, false),
                appScriptsEngineEnabled = prefs.getBoolean(KEY_CFG_SCRIPTS_ENGINE, true)
            )
        )
    }

    fun saveAppCustomizationConfig(cfg: AppCustomizationConfig) {
        val clean = AppCustomizationEngine.sanitize(cfg)
        val json = AppCustomizationEngine.serialize(clean)
        prefs.edit()
            .putString(KEY_CFG_JSON_V4, json)
            .putBoolean(KEY_CFG_FULL_GEMINI_BRAIN, clean.fullGeminiBrainMode)
            .putBoolean(KEY_CFG_ADAPTIVE_MEMORY, clean.adaptiveMemoryEnabled)
            .putBoolean(KEY_CFG_AUTO_LEARN_PREFS, clean.autoLearnPreferences)
            .putBoolean(KEY_CFG_INLINE_DOCX_PDF, clean.inlineDocxPdfPreviewEnabled)
            .putBoolean(KEY_CFG_STREAMING, clean.streamingResponsesEnabled)
            .putBoolean(KEY_CFG_QUICK_CHIPS, clean.quickActionChipsEnabled)
            .putBoolean(KEY_CFG_AUTO_SAVE_CHAT, clean.autoSaveChatHistory)
            .putString(KEY_CFG_AI_PERSONA, clean.aiPersonaStyle.name)
            .putBoolean(KEY_CFG_SMART_CIVIL_CRIMINAL, clean.smartCivilCriminalAutoSwitch)
            .putBoolean(KEY_CFG_SMART_PARTY_CLEANER, clean.smartPartyQueryCleaner)
            .putBoolean(KEY_CFG_CHECK_SAVED_FIRST, clean.checkSavedCasesBeforeLiveLookup)
            .putBoolean(KEY_CFG_CLIPBOARD_CNR, clean.smartClipboardCnrDetector)
            .putBoolean(KEY_CFG_ANIMATIONS, clean.judicialAnimationsEnabled)
            .putBoolean(KEY_CFG_RICH_TABLES, clean.richAiTablesAndColorsEnabled)
            .putBoolean(KEY_CFG_COMPACT_CHAT, clean.compactChatBubbles)
            .putBoolean(KEY_CFG_HAPTICS, clean.hapticFeedbackEnabled)
            .putBoolean(KEY_CFG_DEV_MODE, clean.developerModeEnabled)
            .putBoolean(KEY_CFG_TOOL_BADGES, clean.showAiToolCallBadges)
            .putBoolean(KEY_CFG_DEBUG_HUD, clean.showLiveDebugHud)
            .putBoolean(KEY_CFG_VERBOSE_SYNC, clean.verboseSyncDiagnostics)
            .putBoolean(KEY_CFG_SCRIPTS_ENGINE, clean.appScriptsEngineEnabled)
            .apply()
    }

    // --- v3.0 Smart Civil/Criminal Last-Used Complex & Judge Memory per District ---

    fun saveLastCourtForListType(
        districtKey: String,
        type: CauseListType,
        complexLabel: String,
        courtLabel: String
    ) {
        val safeKey = districtKey.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(40)
        if (safeKey.isBlank()) return
        val prefix = "listcourt_${safeKey}_${type.name.lowercase()}_"
        prefs.edit()
            .putString("${prefix}complex", complexLabel.trim())
            .putString("${prefix}court", courtLabel.trim())
            .apply()
    }

    fun getLastCourtForListType(districtKey: String, type: CauseListType): Pair<String, String>? {
        val safeKey = districtKey.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(40)
        if (safeKey.isBlank()) return null
        val prefix = "listcourt_${safeKey}_${type.name.lowercase()}_"
        val complex = prefs.getString("${prefix}complex", "").orEmpty().trim()
        val court = prefs.getString("${prefix}court", "").orEmpty().trim()
        if (complex.isBlank() && court.isBlank()) return null
        return complex to court
    }

    // --- Smart Action Launcher & Adaptive Input Bar Persistence ---

    fun getSmartActionLastType(): String =
        prefs.getString(KEY_SMART_ACTION_LAST_TYPE, "NONE").orEmpty().ifBlank { "NONE" }

    fun saveSmartActionLastType(actionType: String) {
        prefs.edit().putString(KEY_SMART_ACTION_LAST_TYPE, actionType.trim().ifBlank { "NONE" }).apply()
    }

    fun getSmartLauncherAppPackage(): String =
        prefs.getString(KEY_SMART_LAUNCHER_APP_PKG, "").orEmpty().trim()

    fun getSmartLauncherAppName(): String =
        prefs.getString(KEY_SMART_LAUNCHER_APP_NAME, "").orEmpty().trim()

    fun saveSmartLauncherApp(packageName: String, appName: String) {
        prefs.edit()
            .putString(KEY_SMART_LAUNCHER_APP_PKG, packageName.trim())
            .putString(KEY_SMART_LAUNCHER_APP_NAME, appName.trim())
            .apply()
    }

    fun clearSmartLauncherApp() {
        prefs.edit()
            .remove(KEY_SMART_LAUNCHER_APP_PKG)
            .remove(KEY_SMART_LAUNCHER_APP_NAME)
            .apply()
    }

    fun isAiTtsAutoReadEnabled(): Boolean =
        prefs.getBoolean(KEY_AI_TTS_AUTO_READ, false)

    fun setAiTtsAutoReadEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AI_TTS_AUTO_READ, enabled).apply()
    }

    fun getCaptchaCleanMode(): String =
        prefs.getString(KEY_CAPTCHA_CLEAN_MODE, "CLEAN").orEmpty().ifBlank { "CLEAN" }

    fun saveCaptchaCleanMode(mode: String) {
        prefs.edit().putString(KEY_CAPTCHA_CLEAN_MODE, mode.trim().ifBlank { "CLEAN" }).apply()
    }

    // --- Verified eCourts Jurisdiction Dropdown Cache (7-day fallback for slow/flaky NIC networks) ---

    fun saveCachedDistricts(tier: CourtTier, stateCode: String, options: List<ECourtsOption>) {
        if (stateCode.isBlank() || options.isEmpty()) return
        saveOptionCache("cache_dist_${prefixFor(tier)}${stateCode.trim()}", options)
    }

    fun getCachedDistricts(tier: CourtTier, stateCode: String): List<ECourtsOption> {
        if (stateCode.isBlank()) return emptyList()
        return loadOptionCache("cache_dist_${prefixFor(tier)}${stateCode.trim()}")
    }

    fun saveCachedComplexes(tier: CourtTier, stateCode: String, distCode: String, options: List<ECourtsOption>) {
        if (stateCode.isBlank() || distCode.isBlank() || options.isEmpty()) return
        saveOptionCache("cache_comp_${prefixFor(tier)}${stateCode.trim()}_${distCode.trim()}", options)
    }

    fun getCachedComplexes(tier: CourtTier, stateCode: String, distCode: String): List<ECourtsOption> {
        if (stateCode.isBlank() || distCode.isBlank()) return emptyList()
        return loadOptionCache("cache_comp_${prefixFor(tier)}${stateCode.trim()}_${distCode.trim()}")
    }

    private fun saveOptionCache(key: String, options: List<ECourtsOption>) {
        runCatching {
            val arr = org.json.JSONArray()
            options.take(250).forEach { opt ->
                arr.put(
                    org.json.JSONObject().apply {
                        put("c", opt.code)
                        put("l", opt.label)
                        put("h", opt.isHeader)
                    }
                )
            }
            val wrapper = org.json.JSONObject().apply {
                put("ts", System.currentTimeMillis())
                put("items", arr)
            }
            prefs.edit().putString(key, wrapper.toString()).apply()
        }
    }

    private fun loadOptionCache(key: String): List<ECourtsOption> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val wrapper = org.json.JSONObject(raw)
            val ts = wrapper.optLong("ts", 0L)
            if (System.currentTimeMillis() - ts > DROPDOWN_CACHE_TTL_MS) return@runCatching emptyList()
            val arr = wrapper.optJSONArray("items") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val code = obj.optString("c")
                    val label = obj.optString("l")
                    val isHeader = obj.optBoolean("h", false)
                    if (label.isNotBlank()) add(ECourtsOption(code = code, label = label, isHeader = isHeader))
                }
            }
        }.getOrDefault(emptyList())
    }

    // --- Vehicle Info Hub Preferences ---

    fun getVehicleCity(): String =
        prefs.getString(KEY_VEHICLE_CITY, "Palwal").orEmpty().ifBlank { "Palwal" }

    fun saveVehicleCity(city: String) {
        val cleaned = city.trim().ifBlank { "Palwal" }
        prefs.edit().putString(KEY_VEHICLE_CITY, cleaned).apply()
    }

    private fun prefixFor(tier: CourtTier): String =
        if (tier == CourtTier.HIGH_COURT) "hc_" else "dc_"

    companion object {
        private const val PREFS_NAME = "ecourts_ai_local_settings"
        private const val DROPDOWN_CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L
        private const val KEY_VEHICLE_CITY = "vehicle_hub_selected_city"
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
        private const val KEY_SEEN_WHATS_NEW_V4 = "seen_whats_new_v4_0_0"
        private const val KEY_CFG_JSON_V4 = "cfg_app_customization_json_v4"

        // v3.0 Master Customization & Developer Keys
        private const val KEY_CFG_FULL_GEMINI_BRAIN = "cfg_full_gemini_brain"
        private const val KEY_CFG_ADAPTIVE_MEMORY = "cfg_adaptive_memory"
        private const val KEY_CFG_AUTO_LEARN_PREFS = "cfg_auto_learn_prefs"
        private const val KEY_CFG_INLINE_DOCX_PDF = "cfg_inline_docx_pdf"
        private const val KEY_CFG_STREAMING = "cfg_streaming_responses"
        private const val KEY_CFG_QUICK_CHIPS = "cfg_quick_action_chips"
        private const val KEY_CFG_AUTO_SAVE_CHAT = "cfg_auto_save_chat"
        private const val KEY_CFG_AI_PERSONA = "cfg_ai_persona"
        private const val KEY_CFG_SMART_CIVIL_CRIMINAL = "cfg_smart_civil_criminal"
        private const val KEY_CFG_SMART_PARTY_CLEANER = "cfg_smart_party_cleaner"
        private const val KEY_CFG_CHECK_SAVED_FIRST = "cfg_check_saved_first"
        private const val KEY_CFG_CLIPBOARD_CNR = "cfg_clipboard_cnr"
        private const val KEY_CFG_ANIMATIONS = "cfg_judicial_animations"
        private const val KEY_CFG_RICH_TABLES = "cfg_rich_tables"
        private const val KEY_CFG_COMPACT_CHAT = "cfg_compact_chat"
        private const val KEY_CFG_HAPTICS = "cfg_haptics"
        private const val KEY_CFG_DEV_MODE = "cfg_developer_mode"
        private const val KEY_CFG_TOOL_BADGES = "cfg_tool_badges"
        private const val KEY_CFG_DEBUG_HUD = "cfg_live_debug_hud"
        private const val KEY_CFG_VERBOSE_SYNC = "cfg_verbose_sync"
        private const val KEY_CFG_SCRIPTS_ENGINE = "cfg_scripts_engine"

        // Smart Action Launcher & Audio Options Keys
        private const val KEY_SMART_ACTION_LAST_TYPE = "smart_action_last_type"
        private const val KEY_SMART_LAUNCHER_APP_PKG = "smart_launcher_app_package"
        private const val KEY_SMART_LAUNCHER_APP_NAME = "smart_launcher_app_name"
        private const val KEY_AI_TTS_AUTO_READ = "ai_tts_auto_read_enabled"
        private const val KEY_CAPTCHA_CLEAN_MODE = "captcha_clean_view_mode"
    }
}

