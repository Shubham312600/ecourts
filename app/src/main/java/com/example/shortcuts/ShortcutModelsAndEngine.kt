package com.example.shortcuts

import com.example.data.AppWorkspaceMode
import com.example.data.CourtTier
import com.example.data.DrawerDestination
import com.example.data.SavedCase
import com.example.data.VehiclePortalKind
import com.example.data.parseCourtTier
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ShortcutCategory(val label: String) {
    QUICK_ACTION("Quick Actions"),
    COURT_PRESET("Court Presets"),
    PINNED_CASE("Pinned Cases"),
    AI_PROMPT("AI & Voice"),
    EVEHICLE("eVehicle")
}

enum class ShortcutActionKind(val label: String) {
    CAUSE_LIST_PRESET("Today's Cause List"),
    INSTANT_CNR_LOOKUP("Instant CNR Lookup"),
    AI_PROMPT("Saved AI Prompt"),
    AI_VOICE_QUERY("AI Voice Query"),
    TODAY_HEARING_DOCKET("Today's Hearing Docket"),
    PINNED_CASE("Open Saved Case"),
    LEGAL_TOOL("Legal Tool"),
    VEHICLE_QUICK_CHECK("eVehicle Quick Check"),
    SWITCH_WORKSPACE("Switch Workspace"),
    OPEN_COMMAND_PALETTE("Command Palette")
}

enum class ShortcutWorkspaceScope(val label: String) {
    BOTH("Both"),
    ECOURTS("eCourts AI"),
    EVEHICLE("eVehicle")
}

enum class ShortcutIconKey(val label: String) {
    EVENT_NOTE("Cause List"),
    SEARCH("CNR Search"),
    MIC("Voice AI"),
    SPARKLES("AI Prompt"),
    BRIEFCASE("Docket / Case"),
    DESCRIPTION("Legal Draft"),
    BALANCE("IPC to BNS"),
    GAVEL("Court / Judge"),
    DIRECTIONS_CAR("Vehicle RC"),
    RECEIPT("Challan"),
    SWAP("Switch Workspace"),
    BOLT("Quick Action"),
    STAR("Favorite"),
    BOOKMARK("Pinned Case"),
    COMMAND("Command Palette")
}

enum class QuickSettingsTileMode(val label: String, val subtitle: String) {
    COMMAND_PALETTE("Quick Command Palette", "Opens instant search across all courts, cases, AI & eVehicle"),
    TOP_SHORTCUT("Top Enabled Shortcut", "Runs your #1 enabled shortcut from the Shortcut Manager"),
    AI_VOICE("Instant AI Voice Query", "Opens eCourts AI and starts voice capture immediately");

    companion object {
        fun fromWireName(raw: String?): QuickSettingsTileMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMMAND_PALETTE
    }
}

/**
 * Unified data model powering all 5 shortcut surfaces:
 * 1. Android launcher long-press dynamic shortcuts (top 4 enabled)
 * 2. Android home-screen pinned shortcuts (unlimited)
 * 3. Android Quick Settings notification tile
 * 4. Draggable in-app floating speed-dial bubble
 * 5. Quick Command Palette & Shortcut Manager
 */
data class AppShortcut(
    val id: String = generateShortcutId("sc"),
    val userId: String = "",
    val title: String,
    val subtitle: String = "",
    val category: ShortcutCategory = ShortcutCategory.QUICK_ACTION,
    val actionKind: ShortcutActionKind = ShortcutActionKind.CAUSE_LIST_PRESET,
    val workspaceScope: ShortcutWorkspaceScope = ShortcutWorkspaceScope.ECOURTS,
    val iconKey: ShortcutIconKey = ShortcutIconKey.BOLT,
    val isEnabled: Boolean = true,
    val isBuiltIn: Boolean = false,
    val isPinnedToSpeedDial: Boolean = true,
    val sortOrder: Int = 0,
    // Optional structured payload fields
    val courtTier: String? = null,
    val stateName: String? = null,
    val districtName: String? = null,
    val complexName: String? = null,
    val courtHallName: String? = null,
    val caseId: String? = null,
    val caseCnr: String? = null,
    val aiPrompt: String? = null,
    val autoStartVoice: Boolean = false,
    val drawerToolName: String? = null,
    val vehiclePortalName: String? = null,
    val vehiclePlate: String? = null,
    val gestureSignature: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val hasGestureSign: Boolean
        get() = !gestureSignature.isNullOrBlank() && gestureSignature != "null" && ShortcutGestureEngine.deserialize(gestureSignature) != null

    val resolvedCourtTier: CourtTier
        get() = parseCourtTier(courtTier)

    val resolvedDrawerDestination: DrawerDestination?
        get() = drawerToolName?.let { raw ->
            DrawerDestination.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        }

    val resolvedVehiclePortal: VehiclePortalKind?
        get() = vehiclePortalName?.let { raw ->
            VehiclePortalKind.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        }

    fun matchesWorkspace(mode: AppWorkspaceMode): Boolean = when (workspaceScope) {
        ShortcutWorkspaceScope.BOTH -> true
        ShortcutWorkspaceScope.ECOURTS -> mode == AppWorkspaceMode.ECOURTS
        ShortcutWorkspaceScope.EVEHICLE -> mode == AppWorkspaceMode.VEHICLE_INFO
    }

    fun shortLauncherLabel(): String = title.trim().take(24).ifBlank { actionKind.label }

    fun longLauncherLabel(): String {
        val t = title.trim().ifBlank { actionKind.label }
        val s = subtitle.trim()
        return if (s.isNotBlank() && t.length < 22) {
            "$t · $s".take(48)
        } else {
            t.take(48)
        }
    }
}

enum class CommandPaletteFilter(val label: String) {
    ALL("All"),
    COURTS("Courts"),
    CASES("Cases"),
    AI("AI & Voice"),
    TOOLS("Legal Tools"),
    EVEHICLE("eVehicle")
}

data class CommandPaletteEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val iconKey: ShortcutIconKey,
    val workspaceScope: ShortcutWorkspaceScope,
    val shortcut: AppShortcut,
    val isFromSavedCase: Boolean = false,
    val score: Int = 0
)

fun generateShortcutId(prefix: String = "sc"): String {
    val cleanPrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "").take(16).ifBlank { "sc" }
    val suffix = UUID.randomUUID().toString().replace("-", "").take(12)
    return "${cleanPrefix}_$suffix"
}

fun sanitizeShortcutId(rawId: String): String {
    val cleaned = rawId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(80)
    return cleaned.ifBlank { generateShortcutId("sc") }
}

/**
 * Pure deterministic engine for managing shortcuts, ordering, presets, fuzzy Command Palette
 * search, cloud conflict resolution, and JSON/Firestore serialization.
 */
object ShortcutEngine {

    const val MAX_STORED_SHORTCUTS = 120
    const val DEFAULT_LAUNCHER_LIMIT = 4
    const val DEFAULT_SPEED_DIAL_LIMIT = 6

    const val ID_CAUSE_LIST_TODAY = "builtin_cause_list_today"
    const val ID_INSTANT_CNR = "builtin_instant_cnr"
    const val ID_AI_VOICE = "builtin_ai_voice"
    const val ID_TODAY_DOCKET = "builtin_today_docket"
    const val ID_LEGAL_DRAFT = "builtin_legal_draft"
    const val ID_IPC_TO_BNS = "builtin_ipc_to_bns"
    const val ID_VEHICLE_RC = "builtin_vehicle_rc"
    const val ID_VEHICLE_CHALLAN = "builtin_vehicle_challan"
    const val ID_SWITCH_WORKSPACE = "builtin_switch_workspace"

    fun defaultBuiltInShortcuts(userId: String = "", nowMillis: Long = 1L): List<AppShortcut> = listOf(
        AppShortcut(
            id = ID_CAUSE_LIST_TODAY,
            userId = userId,
            title = "Today's Cause List",
            subtitle = "Open daily court cause list",
            category = ShortcutCategory.QUICK_ACTION,
            actionKind = ShortcutActionKind.CAUSE_LIST_PRESET,
            workspaceScope = ShortcutWorkspaceScope.ECOURTS,
            iconKey = ShortcutIconKey.EVENT_NOTE,
            isEnabled = true,
            isBuiltIn = true,
            isPinnedToSpeedDial = true,
            sortOrder = 0,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        ),
        AppShortcut(
            id = ID_INSTANT_CNR,
            userId = userId,
            title = "Instant CNR Lookup",
            subtitle = "Search 16-digit CNR status",
            category = ShortcutCategory.QUICK_ACTION,
            actionKind = ShortcutActionKind.INSTANT_CNR_LOOKUP,
            workspaceScope = ShortcutWorkspaceScope.ECOURTS,
            iconKey = ShortcutIconKey.SEARCH,
            isEnabled = true,
            isBuiltIn = true,
            isPinnedToSpeedDial = true,
            sortOrder = 1,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        ),
        AppShortcut(
            id = ID_AI_VOICE,
            userId = userId,
            title = "AI Voice Assistant",
            subtitle = "Speak legal or court query now",
            category = ShortcutCategory.AI_PROMPT,
            actionKind = ShortcutActionKind.AI_VOICE_QUERY,
            workspaceScope = ShortcutWorkspaceScope.ECOURTS,
            iconKey = ShortcutIconKey.MIC,
            isEnabled = true,
            isBuiltIn = true,
            isPinnedToSpeedDial = true,
            sortOrder = 2,
            autoStartVoice = true,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        ),
        AppShortcut(
            id = ID_TODAY_DOCKET,
            userId = userId,
            title = "Today's Hearing Docket",
            subtitle = "Open today's My Cases schedule",
            category = ShortcutCategory.QUICK_ACTION,
            actionKind = ShortcutActionKind.TODAY_HEARING_DOCKET,
            workspaceScope = ShortcutWorkspaceScope.ECOURTS,
            iconKey = ShortcutIconKey.BRIEFCASE,
            isEnabled = true,
            isBuiltIn = true,
            isPinnedToSpeedDial = true,
            sortOrder = 3,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        ),
        AppShortcut(
            id = ID_LEGAL_DRAFT,
            userId = userId,
            title = "Quick Legal Draft",
            subtitle = "Generate court-ready .docx draft",
            category = ShortcutCategory.QUICK_ACTION,
            actionKind = ShortcutActionKind.LEGAL_TOOL,
            workspaceScope = ShortcutWorkspaceScope.ECOURTS,
            iconKey = ShortcutIconKey.DESCRIPTION,
            isEnabled = true,
            isBuiltIn = true,
            isPinnedToSpeedDial = false,
            sortOrder = 4,
            drawerToolName = DrawerDestination.LEGAL_DRAFTING.name,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        ),
        AppShortcut(
            id = ID_IPC_TO_BNS,
            userId = userId,
            title = "IPC to BNS Converter",
            subtitle = "Instant IPC ↔ BNS / CrPC ↔ BNSS",
            category = ShortcutCategory.QUICK_ACTION,
            actionKind = ShortcutActionKind.LEGAL_TOOL,
            workspaceScope = ShortcutWorkspaceScope.ECOURTS,
            iconKey = ShortcutIconKey.BALANCE,
            isEnabled = true,
            isBuiltIn = true,
            isPinnedToSpeedDial = false,
            sortOrder = 5,
            drawerToolName = DrawerDestination.LAW_CONVERTER.name,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        ),
        AppShortcut(
            id = ID_VEHICLE_RC,
            userId = userId,
            title = "eVehicle RC Check",
            subtitle = "Live Vahan RC & fitness lookup",
            category = ShortcutCategory.EVEHICLE,
            actionKind = ShortcutActionKind.VEHICLE_QUICK_CHECK,
            workspaceScope = ShortcutWorkspaceScope.EVEHICLE,
            iconKey = ShortcutIconKey.DIRECTIONS_CAR,
            isEnabled = true,
            isBuiltIn = true,
            isPinnedToSpeedDial = true,
            sortOrder = 6,
            vehiclePortalName = VehiclePortalKind.VAHAN_RC.name,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        ),
        AppShortcut(
            id = ID_VEHICLE_CHALLAN,
            userId = userId,
            title = "eVehicle Challan Check",
            subtitle = "Parivahan e-Challan live status",
            category = ShortcutCategory.EVEHICLE,
            actionKind = ShortcutActionKind.VEHICLE_QUICK_CHECK,
            workspaceScope = ShortcutWorkspaceScope.EVEHICLE,
            iconKey = ShortcutIconKey.RECEIPT,
            isEnabled = true,
            isBuiltIn = true,
            isPinnedToSpeedDial = true,
            sortOrder = 7,
            vehiclePortalName = VehiclePortalKind.ECHALLAN.name,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        ),
        AppShortcut(
            id = ID_SWITCH_WORKSPACE,
            userId = userId,
            title = "Switch Workspace",
            subtitle = "Toggle eCourts AI ↔ eVehicle",
            category = ShortcutCategory.QUICK_ACTION,
            actionKind = ShortcutActionKind.SWITCH_WORKSPACE,
            workspaceScope = ShortcutWorkspaceScope.BOTH,
            iconKey = ShortcutIconKey.SWAP,
            isEnabled = true,
            isBuiltIn = true,
            isPinnedToSpeedDial = true,
            sortOrder = 8,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
    )

    fun normalizeSortOrder(shortcuts: List<AppShortcut>): List<AppShortcut> =
        shortcuts
            .distinctBy { it.id }
            .sortedWith(compareBy<AppShortcut>({ it.sortOrder }, { it.createdAtMillis }, { it.id }))
            .mapIndexed { index, item -> item.copy(sortOrder = index) }

    fun ensureDefaultsMerged(
        existing: List<AppShortcut>,
        userId: String = "",
        deletedBuiltInIds: Set<String> = emptySet()
    ): List<AppShortcut> {
        if (existing.isEmpty()) {
            return defaultBuiltInShortcuts(userId = userId)
                .filterNot { it.id in deletedBuiltInIds }
        }
        val existingIds = existing.map { it.id }.toSet()
        val missingBuiltIns = defaultBuiltInShortcuts(userId = userId)
            .filter { it.id !in existingIds && it.id !in deletedBuiltInIds }
            .mapIndexed { offset, item -> item.copy(sortOrder = existing.size + offset) }
        return normalizeSortOrder(existing + missingBuiltIns)
    }

    fun addOrUpdateShortcut(
        current: List<AppShortcut>,
        shortcut: AppShortcut,
        nowMillis: Long = System.currentTimeMillis()
    ): List<AppShortcut> {
        val cleanId = sanitizeShortcutId(shortcut.id)
        val cleanTitle = shortcut.title.trim().take(80).ifBlank { shortcut.actionKind.label }
        val cleanSubtitle = shortcut.subtitle.trim().take(160)
        val existingIdx = current.indexOfFirst { it.id == cleanId }
        val normalized = if (existingIdx >= 0) {
            val prev = current[existingIdx]
            current.map { item ->
                if (item.id == cleanId) {
                    shortcut.copy(
                        id = cleanId,
                        title = cleanTitle,
                        subtitle = cleanSubtitle,
                        createdAtMillis = prev.createdAtMillis,
                        updatedAtMillis = nowMillis
                    )
                } else {
                    item
                }
            }
        } else {
            val nextOrder = (current.maxOfOrNull { it.sortOrder } ?: -1) + 1
            current + shortcut.copy(
                id = cleanId,
                title = cleanTitle,
                subtitle = cleanSubtitle,
                sortOrder = if (shortcut.sortOrder > 0) shortcut.sortOrder else nextOrder,
                createdAtMillis = shortcut.createdAtMillis.takeIf { it > 0L } ?: nowMillis,
                updatedAtMillis = nowMillis
            )
        }
        return normalizeSortOrder(normalized).take(MAX_STORED_SHORTCUTS)
    }

    fun createCourtPresetShortcut(
        userId: String,
        courtTier: CourtTier,
        stateName: String,
        districtName: String,
        complexName: String,
        courtHallName: String,
        customTitle: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): AppShortcut {
        val cleanState = stateName.trim()
        val cleanDistrict = districtName.trim()
        val cleanComplex = complexName.trim()
        val cleanCourt = courtHallName.trim()

        val autoTitle = customTitle?.trim()?.takeIf { it.isNotBlank() } ?: when {
            cleanCourt.isNotBlank() -> cleanCourt.take(44)
            cleanComplex.isNotBlank() -> cleanComplex.take(44)
            cleanDistrict.isNotBlank() -> "$cleanDistrict Cause List".take(44)
            cleanState.isNotBlank() -> "$cleanState Cause List".take(44)
            else -> "${courtTier.label} Cause List"
        }

        val subtitleParts = buildList {
            add(courtTier.shortLabel)
            if (cleanComplex.isNotBlank() && !autoTitle.equals(cleanComplex, ignoreCase = true)) {
                add(cleanComplex.take(36))
            } else if (cleanDistrict.isNotBlank()) {
                add(cleanDistrict)
            }
            if (cleanState.isNotBlank() && cleanState !in this) {
                add(cleanState)
            }
        }

        return AppShortcut(
            id = generateShortcutId("court"),
            userId = userId,
            title = autoTitle.take(80),
            subtitle = subtitleParts.joinToString(" · ").take(160),
            category = ShortcutCategory.COURT_PRESET,
            actionKind = ShortcutActionKind.CAUSE_LIST_PRESET,
            workspaceScope = ShortcutWorkspaceScope.ECOURTS,
            iconKey = ShortcutIconKey.GAVEL,
            isEnabled = true,
            isBuiltIn = false,
            isPinnedToSpeedDial = true,
            courtTier = courtTier.name,
            stateName = cleanState.takeIf { it.isNotBlank() },
            districtName = cleanDistrict.takeIf { it.isNotBlank() },
            complexName = cleanComplex.takeIf { it.isNotBlank() },
            courtHallName = cleanCourt.takeIf { it.isNotBlank() },
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
    }

    fun createPinnedCaseShortcut(
        userId: String,
        savedCase: SavedCase,
        customTitle: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): AppShortcut {
        val cleanTitle = customTitle?.trim()?.takeIf { it.isNotBlank() }
            ?: savedCase.title.trim().take(54).ifBlank { savedCase.caseNumber }
        val subtitleParts = buildList {
            if (savedCase.caseNumber.isNotBlank()) add(savedCase.caseNumber)
            savedCase.cnrNumber?.takeIf { it.isNotBlank() }?.let { add(it) }
            savedCase.nextHearingDate?.takeIf { it.isNotBlank() }?.let { add("Next: $it") }
        }
        val stableId = sanitizeShortcutId("case_${savedCase.id}")
        return AppShortcut(
            id = stableId,
            userId = userId,
            title = cleanTitle.take(80),
            subtitle = subtitleParts.joinToString(" · ").ifBlank { "${savedCase.district}, ${savedCase.state}" }.take(160),
            category = ShortcutCategory.PINNED_CASE,
            actionKind = ShortcutActionKind.PINNED_CASE,
            workspaceScope = ShortcutWorkspaceScope.ECOURTS,
            iconKey = ShortcutIconKey.BOOKMARK,
            isEnabled = true,
            isBuiltIn = false,
            isPinnedToSpeedDial = true,
            courtTier = savedCase.courtTier,
            stateName = savedCase.state.takeIf { it.isNotBlank() },
            districtName = savedCase.district.takeIf { it.isNotBlank() },
            caseId = savedCase.id,
            caseCnr = savedCase.cnrNumber?.takeIf { it.isNotBlank() },
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
    }

    fun createCustomAiPromptShortcut(
        userId: String,
        title: String,
        prompt: String,
        autoStartVoice: Boolean = false,
        workspaceScope: ShortcutWorkspaceScope = ShortcutWorkspaceScope.ECOURTS,
        nowMillis: Long = System.currentTimeMillis()
    ): AppShortcut {
        val cleanPrompt = prompt.trim().take(600)
        val cleanTitle = title.trim().ifBlank {
            if (autoStartVoice) "AI Voice Query" else cleanPrompt.take(40).ifBlank { "Custom AI Prompt" }
        }
        return AppShortcut(
            id = generateShortcutId("ai"),
            userId = userId,
            title = cleanTitle.take(80),
            subtitle = if (autoStartVoice && cleanPrompt.isBlank()) {
                "Launch instant AI voice recognition"
            } else {
                cleanPrompt.take(120)
            },
            category = ShortcutCategory.AI_PROMPT,
            actionKind = if (autoStartVoice && cleanPrompt.isBlank()) {
                ShortcutActionKind.AI_VOICE_QUERY
            } else {
                ShortcutActionKind.AI_PROMPT
            },
            workspaceScope = workspaceScope,
            iconKey = if (autoStartVoice) ShortcutIconKey.MIC else ShortcutIconKey.SPARKLES,
            isEnabled = true,
            isBuiltIn = false,
            isPinnedToSpeedDial = true,
            aiPrompt = cleanPrompt.takeIf { it.isNotBlank() },
            autoStartVoice = autoStartVoice,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
    }

    fun toggleEnabled(
        current: List<AppShortcut>,
        shortcutId: String,
        enabled: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): List<AppShortcut> = current.map { item ->
        if (item.id == shortcutId) item.copy(isEnabled = enabled, updatedAtMillis = nowMillis) else item
    }

    fun togglePinnedToSpeedDial(
        current: List<AppShortcut>,
        shortcutId: String,
        pinned: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): List<AppShortcut> = current.map { item ->
        if (item.id == shortcutId) item.copy(isPinnedToSpeedDial = pinned, updatedAtMillis = nowMillis) else item
    }

    const val RIGHT_DRAWER_DEFAULT_VISIBLE_LIMIT = 6

    fun rightDrawerVisibleShortcuts(
        filtered: List<AppShortcut>,
        expanded: Boolean,
        collapsedLimit: Int = RIGHT_DRAWER_DEFAULT_VISIBLE_LIMIT
    ): List<AppShortcut> {
        val safeLimit = collapsedLimit.coerceAtLeast(1)
        return if (expanded || filtered.size <= safeLimit) filtered else filtered.take(safeLimit)
    }

    fun setGestureSignature(
        current: List<AppShortcut>,
        shortcutId: String,
        gestureSignature: String?,
        nowMillis: Long = System.currentTimeMillis()
    ): List<AppShortcut> {
        val cleanSig = gestureSignature?.trim()?.take(ShortcutGestureEngine.MAX_SERIALIZED_LENGTH)?.takeIf { it.isNotBlank() && it != "null" }
        return current.map { item ->
            if (item.id == shortcutId) {
                item.copy(
                    gestureSignature = cleanSig,
                    updatedAtMillis = nowMillis
                )
            } else {
                item
            }
        }
    }

    fun renameShortcut(
        current: List<AppShortcut>,
        shortcutId: String,
        newTitle: String,
        newSubtitle: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): List<AppShortcut> {
        val cleanTitle = newTitle.trim().take(80)
        if (cleanTitle.isBlank()) return current
        return current.map { item ->
            if (item.id == shortcutId) {
                item.copy(
                    title = cleanTitle,
                    subtitle = newSubtitle?.trim()?.take(160) ?: item.subtitle,
                    updatedAtMillis = nowMillis
                )
            } else {
                item
            }
        }
    }

    fun moveShortcut(
        current: List<AppShortcut>,
        shortcutId: String,
        delta: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): List<AppShortcut> {
        if (delta == 0) return current
        val sorted = normalizeSortOrder(current).toMutableList()
        val index = sorted.indexOfFirst { it.id == shortcutId }
        if (index < 0) return current
        val targetIndex = (index + delta).coerceIn(0, sorted.lastIndex)
        if (targetIndex == index) return current
        val moved = sorted.removeAt(index)
        sorted.add(targetIndex, moved.copy(updatedAtMillis = nowMillis))
        return sorted.mapIndexed { idx, item -> item.copy(sortOrder = idx) }
    }

    fun deleteShortcut(current: List<AppShortcut>, shortcutId: String): List<AppShortcut> =
        normalizeSortOrder(current.filterNot { it.id == shortcutId })

    fun topLauncherShortcuts(
        shortcuts: List<AppShortcut>,
        maxCount: Int = DEFAULT_LAUNCHER_LIMIT
    ): List<AppShortcut> = normalizeSortOrder(shortcuts)
        .filter { it.isEnabled }
        .take(maxCount.coerceIn(1, 4))

    fun speedDialShortcuts(
        shortcuts: List<AppShortcut>,
        activeWorkspace: AppWorkspaceMode,
        maxCount: Int = DEFAULT_SPEED_DIAL_LIMIT
    ): List<AppShortcut> {
        val enabled = normalizeSortOrder(shortcuts).filter { it.isEnabled }
        val preferred = enabled.filter { it.isPinnedToSpeedDial && it.matchesWorkspace(activeWorkspace) }
        val secondary = enabled.filter { it.isPinnedToSpeedDial && !it.matchesWorkspace(activeWorkspace) }
        val fallback = enabled.filterNot { it.isPinnedToSpeedDial }
        return (preferred + secondary + fallback).distinctBy { it.id }.take(maxCount.coerceAtLeast(1))
    }

    fun searchCommandPalette(
        query: String,
        shortcuts: List<AppShortcut>,
        savedCases: List<SavedCase> = emptyList(),
        filter: CommandPaletteFilter = CommandPaletteFilter.ALL,
        activeWorkspace: AppWorkspaceMode = AppWorkspaceMode.ECOURTS
    ): List<CommandPaletteEntry> {
        val normalizedQuery = query.trim().lowercase()
        val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }

        val entries = mutableListOf<CommandPaletteEntry>()

        // 1. All enabled user & built-in shortcuts
        normalizeSortOrder(shortcuts).filter { it.isEnabled }.forEach { sc ->
            if (!matchesFilter(sc, filter)) return@forEach
            val searchBlob = listOfNotNull(
                sc.title,
                sc.subtitle,
                sc.category.label,
                sc.actionKind.label,
                sc.stateName,
                sc.districtName,
                sc.complexName,
                sc.courtHallName,
                sc.caseCnr,
                sc.aiPrompt,
                sc.vehiclePlate
            ).joinToString(" ").lowercase()

            val score = computeFuzzyScore(
                titleLower = sc.title.lowercase(),
                blobLower = searchBlob,
                tokens = tokens,
                workspaceBoost = if (sc.matchesWorkspace(activeWorkspace)) 15 else 0,
                pinBoost = if (sc.isPinnedToSpeedDial) 10 else 0
            )
            if (tokens.isEmpty() || score > 0) {
                entries.add(
                    CommandPaletteEntry(
                        id = sc.id,
                        title = sc.title,
                        subtitle = sc.subtitle.ifBlank { sc.actionKind.label },
                        badge = sc.category.label,
                        iconKey = sc.iconKey,
                        workspaceScope = sc.workspaceScope,
                        shortcut = sc,
                        isFromSavedCase = false,
                        score = score
                    )
                )
            }
        }

        // 2. Saved cases not already explicitly pinned as shortcuts
        val alreadyPinnedCaseIds = shortcuts.mapNotNull { it.caseId }.toSet()
        if (filter == CommandPaletteFilter.ALL || filter == CommandPaletteFilter.CASES) {
            savedCases.forEach { savedCase ->
                if (savedCase.id in alreadyPinnedCaseIds) return@forEach
                val caseShortcut = createPinnedCaseShortcut(userId = savedCase.userId, savedCase = savedCase)
                val blob = listOfNotNull(
                    savedCase.title,
                    savedCase.caseNumber,
                    savedCase.cnrNumber,
                    savedCase.district,
                    savedCase.state,
                    savedCase.judgeName,
                    savedCase.courtComplex,
                    savedCase.stage,
                    savedCase.petitioner,
                    savedCase.respondent
                ).joinToString(" ").lowercase()
                val score = computeFuzzyScore(
                    titleLower = "${savedCase.title} ${savedCase.caseNumber}".lowercase(),
                    blobLower = blob,
                    tokens = tokens,
                    workspaceBoost = if (activeWorkspace == AppWorkspaceMode.ECOURTS) 8 else 0,
                    pinBoost = 0
                )
                if (tokens.isEmpty() || score > 0) {
                    entries.add(
                        CommandPaletteEntry(
                            id = "case_jump_${savedCase.id}",
                            title = savedCase.title.ifBlank { savedCase.caseNumber },
                            subtitle = listOfNotNull(
                                savedCase.caseNumber.takeIf { it.isNotBlank() },
                                savedCase.cnrNumber?.takeIf { it.isNotBlank() },
                                savedCase.nextHearingDate?.takeIf { it.isNotBlank() }?.let { "Next: $it" }
                            ).joinToString(" · "),
                            badge = "Saved Case",
                            iconKey = ShortcutIconKey.BOOKMARK,
                            workspaceScope = ShortcutWorkspaceScope.ECOURTS,
                            shortcut = caseShortcut,
                            isFromSavedCase = true,
                            score = score
                        )
                    )
                }
            }
        }

        return entries.sortedWith(
            compareByDescending<CommandPaletteEntry> { it.score }
                .thenBy { it.isFromSavedCase }
                .thenBy { it.shortcut.sortOrder }
                .thenBy { it.title.lowercase() }
        )
    }

    private fun matchesFilter(sc: AppShortcut, filter: CommandPaletteFilter): Boolean = when (filter) {
        CommandPaletteFilter.ALL -> true
        CommandPaletteFilter.COURTS -> sc.category == ShortcutCategory.COURT_PRESET ||
            sc.actionKind == ShortcutActionKind.CAUSE_LIST_PRESET ||
            sc.actionKind == ShortcutActionKind.INSTANT_CNR_LOOKUP
        CommandPaletteFilter.CASES -> sc.category == ShortcutCategory.PINNED_CASE ||
            sc.actionKind == ShortcutActionKind.PINNED_CASE ||
            sc.actionKind == ShortcutActionKind.TODAY_HEARING_DOCKET
        CommandPaletteFilter.AI -> sc.category == ShortcutCategory.AI_PROMPT ||
            sc.actionKind == ShortcutActionKind.AI_PROMPT ||
            sc.actionKind == ShortcutActionKind.AI_VOICE_QUERY
        CommandPaletteFilter.TOOLS -> sc.actionKind == ShortcutActionKind.LEGAL_TOOL ||
            sc.actionKind == ShortcutActionKind.SWITCH_WORKSPACE
        CommandPaletteFilter.EVEHICLE -> sc.category == ShortcutCategory.EVEHICLE ||
            sc.workspaceScope == ShortcutWorkspaceScope.EVEHICLE ||
            sc.actionKind == ShortcutActionKind.VEHICLE_QUICK_CHECK ||
            sc.actionKind == ShortcutActionKind.SWITCH_WORKSPACE
    }

    private fun computeFuzzyScore(
        titleLower: String,
        blobLower: String,
        tokens: List<String>,
        workspaceBoost: Int,
        pinBoost: Int
    ): Int {
        if (tokens.isEmpty()) return 50 + workspaceBoost + pinBoost
        var total = 0
        for (token in tokens) {
            when {
                titleLower.startsWith(token) -> total += 60
                titleLower.contains(token) -> total += 40
                blobLower.contains(token) -> total += 22
                isSubsequenceMatch(token, titleLower) -> total += 12
                else -> return 0
            }
        }
        return total + workspaceBoost + pinBoost
    }

    private fun isSubsequenceMatch(needle: String, haystack: String): Boolean {
        if (needle.length < 2) return false
        var idx = 0
        for (ch in haystack) {
            if (ch == needle[idx]) {
                idx++
                if (idx == needle.length) return true
            }
        }
        return false
    }

    fun mergeWithCloud(local: List<AppShortcut>, remote: List<AppShortcut>): List<AppShortcut> {
        if (remote.isEmpty()) return normalizeSortOrder(local)
        val merged = linkedMapOf<String, AppShortcut>()
        local.forEach { merged[it.id] = it }
        remote.forEach { remoteItem ->
            val existing = merged[remoteItem.id]
            if (existing == null || remoteItem.updatedAtMillis >= existing.updatedAtMillis) {
                merged[remoteItem.id] = remoteItem
            }
        }
        return normalizeSortOrder(merged.values.toList()).take(MAX_STORED_SHORTCUTS)
    }

    // --- JSON Serialization (Local Persistence) ---

    fun serializeShortcuts(shortcuts: List<AppShortcut>): String {
        val arr = JSONArray()
        normalizeSortOrder(shortcuts).take(MAX_STORED_SHORTCUTS).forEach { sc ->
            arr.put(
                JSONObject().apply {
                    put("id", sc.id)
                    put("userId", sc.userId)
                    put("title", sc.title.take(80))
                    put("subtitle", sc.subtitle.take(160))
                    put("category", sc.category.name)
                    put("actionKind", sc.actionKind.name)
                    put("workspaceScope", sc.workspaceScope.name)
                    put("iconKey", sc.iconKey.name)
                    put("isEnabled", sc.isEnabled)
                    put("isBuiltIn", sc.isBuiltIn)
                    put("isPinnedToSpeedDial", sc.isPinnedToSpeedDial)
                    put("sortOrder", sc.sortOrder)
                    sc.courtTier?.let { put("courtTier", it) }
                    sc.stateName?.let { put("stateName", it) }
                    sc.districtName?.let { put("districtName", it) }
                    sc.complexName?.let { put("complexName", it) }
                    sc.courtHallName?.let { put("courtHallName", it) }
                    sc.caseId?.let { put("caseId", it) }
                    sc.caseCnr?.let { put("caseCnr", it) }
                    sc.aiPrompt?.let { put("aiPrompt", it) }
                    put("autoStartVoice", sc.autoStartVoice)
                    sc.drawerToolName?.let { put("drawerToolName", it) }
                    sc.vehiclePortalName?.let { put("vehiclePortalName", it) }
                    sc.vehiclePlate?.let { put("vehiclePlate", it) }
                    sc.gestureSignature?.let { put("gestureSignature", it) }
                    put("createdAtMillis", sc.createdAtMillis)
                    put("updatedAtMillis", sc.updatedAtMillis)
                }
            )
        }
        return arr.toString()
    }

    fun deserializeShortcuts(rawJson: String?, defaultUserId: String = ""): List<AppShortcut> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    val title = o.optString("title").trim()
                    if (id.isBlank() || title.isBlank()) continue
                    val category = ShortcutCategory.entries.firstOrNull {
                        it.name == o.optString("category")
                    } ?: ShortcutCategory.QUICK_ACTION
                    val actionKind = ShortcutActionKind.entries.firstOrNull {
                        it.name == o.optString("actionKind")
                    } ?: ShortcutActionKind.CAUSE_LIST_PRESET
                    val scope = ShortcutWorkspaceScope.entries.firstOrNull {
                        it.name == o.optString("workspaceScope")
                    } ?: ShortcutWorkspaceScope.ECOURTS
                    val iconKey = ShortcutIconKey.entries.firstOrNull {
                        it.name == o.optString("iconKey")
                    } ?: ShortcutIconKey.BOLT
                    add(
                        AppShortcut(
                            id = sanitizeShortcutId(id),
                            userId = o.optString("userId", defaultUserId).ifBlank { defaultUserId },
                            title = title.take(80),
                            subtitle = o.optString("subtitle").take(160),
                            category = category,
                            actionKind = actionKind,
                            workspaceScope = scope,
                            iconKey = iconKey,
                            isEnabled = o.optBoolean("isEnabled", true),
                            isBuiltIn = o.optBoolean("isBuiltIn", false),
                            isPinnedToSpeedDial = o.optBoolean("isPinnedToSpeedDial", true),
                            sortOrder = o.optInt("sortOrder", i),
                            courtTier = o.optString("courtTier").takeIf { it.isNotBlank() },
                            stateName = o.optString("stateName").takeIf { it.isNotBlank() },
                            districtName = o.optString("districtName").takeIf { it.isNotBlank() },
                            complexName = o.optString("complexName").takeIf { it.isNotBlank() },
                            courtHallName = o.optString("courtHallName").takeIf { it.isNotBlank() },
                            caseId = o.optString("caseId").takeIf { it.isNotBlank() },
                            caseCnr = o.optString("caseCnr").takeIf { it.isNotBlank() },
                            aiPrompt = o.optString("aiPrompt").takeIf { it.isNotBlank() },
                            autoStartVoice = o.optBoolean("autoStartVoice", false),
                            drawerToolName = o.optString("drawerToolName").takeIf { it.isNotBlank() },
                            vehiclePortalName = o.optString("vehiclePortalName").takeIf { it.isNotBlank() },
                            vehiclePlate = o.optString("vehiclePlate").takeIf { it.isNotBlank() },
                            gestureSignature = if (o.isNull("gestureSignature")) null else o.optString("gestureSignature").takeIf { it.isNotBlank() && it != "null" },
                            createdAtMillis = o.optLong("createdAtMillis", 1L).coerceAtLeast(1L),
                            updatedAtMillis = o.optLong("updatedAtMillis", 1L).coerceAtLeast(1L)
                        )
                    )
                }
            }.let(::normalizeSortOrder)
        }.getOrDefault(emptyList())
    }

    // --- Firestore Document Serialization (Strictly Aligned with firestore.rules) ---

    fun toFirestoreMap(shortcut: AppShortcut, uid: String): Map<String, Any> {
        val safeCreated = shortcut.createdAtMillis.coerceAtLeast(1L)
        val safeUpdated = maxOf(shortcut.updatedAtMillis, safeCreated)
        return buildMap {
            put("userId", uid)
            put("title", shortcut.title.trim().take(80).ifBlank { shortcut.actionKind.label })
            put("subtitle", shortcut.subtitle.trim().take(160))
            put("category", shortcut.category.name)
            put("actionKind", shortcut.actionKind.name)
            put("workspaceScope", shortcut.workspaceScope.name)
            put("iconKey", shortcut.iconKey.name)
            put("isEnabled", shortcut.isEnabled)
            put("isBuiltIn", shortcut.isBuiltIn)
            put("isPinnedToSpeedDial", shortcut.isPinnedToSpeedDial)
            put("sortOrder", shortcut.sortOrder.coerceIn(0, 500))
            shortcut.courtTier?.trim()?.takeIf { it.isNotEmpty() }?.let {
                put("courtTier", parseCourtTier(it).name)
            }
            shortcut.stateName?.trim()?.takeIf { it.isNotEmpty() }?.take(80)?.let { put("stateName", it) }
            shortcut.districtName?.trim()?.takeIf { it.isNotEmpty() }?.take(80)?.let { put("districtName", it) }
            shortcut.complexName?.trim()?.takeIf { it.isNotEmpty() }?.take(160)?.let { put("complexName", it) }
            shortcut.courtHallName?.trim()?.takeIf { it.isNotEmpty() }?.take(140)?.let { put("courtHallName", it) }
            shortcut.caseId?.trim()?.takeIf { it.isNotEmpty() }?.take(120)?.let { put("caseId", it) }
            shortcut.caseCnr?.trim()?.takeIf { it.isNotEmpty() }?.take(32)?.let { put("caseCnr", it) }
            shortcut.aiPrompt?.trim()?.takeIf { it.isNotEmpty() }?.take(600)?.let { put("aiPrompt", it) }
            put("autoStartVoice", shortcut.autoStartVoice)
            shortcut.drawerToolName?.trim()?.takeIf { it.isNotEmpty() }?.take(64)?.let { put("drawerToolName", it) }
            shortcut.vehiclePortalName?.trim()?.takeIf { it.isNotEmpty() }?.take(64)?.let { put("vehiclePortalName", it) }
            shortcut.vehiclePlate?.trim()?.takeIf { it.isNotEmpty() }?.take(24)?.let { put("vehiclePlate", it) }
            shortcut.gestureSignature?.trim()?.takeIf { it.isNotEmpty() }?.take(ShortcutGestureEngine.MAX_SERIALIZED_LENGTH)?.let {
                put("gestureSignature", it)
            }
            put("createdAtMillis", safeCreated)
            put("updatedAtMillis", safeUpdated)
        }
    }

    fun fromFirestoreMap(docId: String, data: Map<String, Any?>, uid: String): AppShortcut? {
        val cleanId = sanitizeShortcutId(docId)
        val title = (data["title"] as? String)?.trim().orEmpty()
        if (title.isBlank()) return null
        val category = ShortcutCategory.entries.firstOrNull {
            it.name == (data["category"] as? String)
        } ?: ShortcutCategory.QUICK_ACTION
        val actionKind = ShortcutActionKind.entries.firstOrNull {
            it.name == (data["actionKind"] as? String)
        } ?: ShortcutActionKind.CAUSE_LIST_PRESET
        val scope = ShortcutWorkspaceScope.entries.firstOrNull {
            it.name == (data["workspaceScope"] as? String)
        } ?: ShortcutWorkspaceScope.ECOURTS
        val iconKey = ShortcutIconKey.entries.firstOrNull {
            it.name == (data["iconKey"] as? String)
        } ?: ShortcutIconKey.BOLT
        val sortOrder = (data["sortOrder"] as? Number)?.toInt() ?: 0
        val createdAt = (data["createdAtMillis"] as? Number)?.toLong()?.coerceAtLeast(1L) ?: 1L
        val updatedAt = (data["updatedAtMillis"] as? Number)?.toLong()?.coerceAtLeast(createdAt) ?: createdAt

        return AppShortcut(
            id = cleanId,
            userId = uid,
            title = title.take(80),
            subtitle = (data["subtitle"] as? String)?.trim().orEmpty().take(160),
            category = category,
            actionKind = actionKind,
            workspaceScope = scope,
            iconKey = iconKey,
            isEnabled = (data["isEnabled"] as? Boolean) ?: true,
            isBuiltIn = (data["isBuiltIn"] as? Boolean) ?: false,
            isPinnedToSpeedDial = (data["isPinnedToSpeedDial"] as? Boolean) ?: true,
            sortOrder = sortOrder,
            courtTier = (data["courtTier"] as? String)?.takeIf { it.isNotBlank() },
            stateName = (data["stateName"] as? String)?.takeIf { it.isNotBlank() },
            districtName = (data["districtName"] as? String)?.takeIf { it.isNotBlank() },
            complexName = (data["complexName"] as? String)?.takeIf { it.isNotBlank() },
            courtHallName = (data["courtHallName"] as? String)?.takeIf { it.isNotBlank() },
            caseId = (data["caseId"] as? String)?.takeIf { it.isNotBlank() },
            caseCnr = (data["caseCnr"] as? String)?.takeIf { it.isNotBlank() },
            aiPrompt = (data["aiPrompt"] as? String)?.takeIf { it.isNotBlank() },
            autoStartVoice = (data["autoStartVoice"] as? Boolean) ?: false,
            drawerToolName = (data["drawerToolName"] as? String)?.takeIf { it.isNotBlank() },
            vehiclePortalName = (data["vehiclePortalName"] as? String)?.takeIf { it.isNotBlank() },
            vehiclePlate = (data["vehiclePlate"] as? String)?.takeIf { it.isNotBlank() },
            gestureSignature = (data["gestureSignature"] as? String)?.takeIf { it.isNotBlank() && it != "null" },
            createdAtMillis = createdAt,
            updatedAtMillis = updatedAt
        )
    }
}
