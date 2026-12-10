package com.example.data

import android.content.Context
import com.example.shortcuts.AppShortcut
import com.example.shortcuts.ShortcutEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Resilient, user-scoped on-device JSON store for:
 * 1. AI Chat History sessions (full transcripts persisted across restarts)
 * 2. Custom Calendar Reminders (title, date, completion time, notes, checkbox completion state)
 *
 * Paired with optional Firestore sync in CasesRepository so both features work immediately
 * offline and online without ever failing if Firestore rules have not yet been redeployed.
 */
class LocalUserDataStore private constructor(
    private val appFilesDir: File
) {

    constructor(context: Context) : this(context.applicationContext.filesDir)

    private fun safeUserKey(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }

    private fun remindersFile(userId: String): File =
        File(appFilesDir, "ecourts_reminders_${safeUserKey(userId)}.json")

    private fun chatSessionsFile(userId: String): File =
        File(appFilesDir, "ecourts_chat_sessions_${safeUserKey(userId)}.json")

    private fun writeFileAtomically(target: File, content: String) {
        val parent = target.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val tmp = File(parent ?: appFilesDir, "${target.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            runCatching { tmp.delete() }
        }
    }

    // --- Calendar Reminders ---

    @Synchronized
    fun loadReminders(userId: String): List<CalendarReminder> {
        val file = remindersFile(userId)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val title = obj.optString("title").trim()
                    val dateIso = obj.optString("dateIso").trim()
                    if (id.isBlank() || title.isBlank() || dateIso.isBlank()) continue
                    add(
                        CalendarReminder(
                            id = id,
                            userId = obj.optString("userId", userId).ifBlank { userId },
                            title = title,
                            dateIso = dateIso,
                            timeText = normalizeReminderTime24h(obj.optString("timeText", "10:00")),
                            notes = obj.optString("notes").takeIf { it.isNotBlank() },
                            isCompleted = obj.optBoolean("isCompleted", false),
                            completedAtMillis = if (obj.has("completedAtMillis") && !obj.isNull("completedAtMillis")) {
                                obj.optLong("completedAtMillis")
                            } else {
                                null
                            },
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedWith(compareBy<CalendarReminder>({ it.dateIso }, { it.timeText }, { it.createdAtMillis }))
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveReminders(userId: String, reminders: List<CalendarReminder>) {
        runCatching {
            val arr = JSONArray()
            reminders
                .sortedWith(compareBy<CalendarReminder>({ it.dateIso }, { it.timeText }, { it.createdAtMillis }))
                .forEach { r ->
                    arr.put(
                        JSONObject().apply {
                            put("id", r.id)
                            put("userId", r.userId.ifBlank { userId })
                            put("title", r.title)
                            put("dateIso", r.dateIso)
                            put("timeText", normalizeReminderTime24h(r.timeText))
                            if (!r.notes.isNullOrBlank()) put("notes", r.notes)
                            put("isCompleted", r.isCompleted)
                            if (r.completedAtMillis != null) put("completedAtMillis", r.completedAtMillis)
                            put("createdAtMillis", r.createdAtMillis)
                            put("updatedAtMillis", r.updatedAtMillis)
                        }
                    )
                }
            writeFileAtomically(remindersFile(userId), arr.toString())
        }
    }

    @Synchronized
    fun loadAllStoredReminders(): List<CalendarReminder> {
        val files = appFilesDir.listFiles { file ->
            file.isFile && file.name.startsWith("ecourts_reminders_") && file.name.endsWith(".json")
        }.orEmpty()
        return files.flatMap { file ->
            runCatching {
                val arr = JSONArray(file.readText(Charsets.UTF_8))
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id").trim()
                        val title = obj.optString("title").trim()
                        val dateIso = obj.optString("dateIso").trim()
                        val uid = obj.optString("userId").trim()
                        if (id.isBlank() || title.isBlank() || dateIso.isBlank()) continue
                        add(
                            CalendarReminder(
                                id = id,
                                userId = uid,
                                title = title,
                                dateIso = dateIso,
                                timeText = normalizeReminderTime24h(obj.optString("timeText", "10:00")),
                                notes = obj.optString("notes").takeIf { it.isNotBlank() },
                                isCompleted = obj.optBoolean("isCompleted", false),
                                completedAtMillis = if (obj.has("completedAtMillis") && !obj.isNull("completedAtMillis")) {
                                    obj.optLong("completedAtMillis")
                                } else {
                                    null
                                },
                                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }

    @Synchronized
    fun markReminderCompleted(userId: String, reminderId: String): Boolean {
        if (reminderId.isBlank()) return false
        val targetFiles = if (userId.isNotBlank()) {
            listOf(remindersFile(userId))
        } else {
            appFilesDir.listFiles { file ->
                file.isFile && file.name.startsWith("ecourts_reminders_") && file.name.endsWith(".json")
            }.orEmpty().toList()
        }
        var changed = false
        val now = System.currentTimeMillis()
        targetFiles.forEach { file ->
            if (!file.exists()) return@forEach
            val uidFromFile = file.name
                .removePrefix("ecourts_reminders_")
                .removeSuffix(".json")
            val effectiveUid = userId.ifBlank { uidFromFile }
            val current = loadReminders(effectiveUid)
            if (current.any { it.id == reminderId && !it.isCompleted }) {
                val updated = current.map { r ->
                    if (r.id == reminderId) {
                        r.copy(isCompleted = true, completedAtMillis = now, updatedAtMillis = now)
                    } else {
                        r
                    }
                }
                saveReminders(effectiveUid, updated)
                changed = true
            }
        }
        return changed
    }

    // --- AI Chat History Sessions ---

    @Synchronized
    fun loadChatSessions(userId: String): List<AiChatSession> {
        val file = chatSessionsFile(userId)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    if (id.isBlank()) continue
                    val msgsArr = obj.optJSONArray("messages") ?: JSONArray()
                    val messages = buildList {
                        for (mIdx in 0 until msgsArr.length()) {
                            val mObj = msgsArr.optJSONObject(mIdx) ?: continue
                            val mId = mObj.optString("id").trim()
                            val text = mObj.optString("text")
                            if (mId.isBlank()) continue
                            val actionsArr = mObj.optJSONArray("actions")
                            val actions = buildList {
                                if (actionsArr != null) {
                                    for (aIdx in 0 until actionsArr.length()) {
                                        val aObj = actionsArr.optJSONObject(aIdx) ?: continue
                                        val targetTabRaw = aObj.optString("targetTab").takeIf { it.isNotBlank() }
                                        val targetTab = targetTabRaw?.let { raw ->
                                            AppTab.entries.firstOrNull { it.name == raw }
                                        }
                                        add(
                                            ExecutedAction(
                                                toolName = aObj.optString("toolName"),
                                                label = aObj.optString("label"),
                                                detail = aObj.optString("detail"),
                                                targetTab = targetTab
                                            )
                                        )
                                    }
                                }
                            }
                            add(
                                AiChatMessage(
                                    id = mId,
                                    isUser = mObj.optBoolean("isUser", false),
                                    text = text,
                                    actions = actions,
                                    isStreaming = false,
                                    isError = mObj.optBoolean("isError", false),
                                    timestampMillis = mObj.optLong("timestampMillis", obj.optLong("updatedAtMillis", System.currentTimeMillis()))
                                )
                            )
                        }
                    }
                    add(
                        AiChatSession(
                            id = id,
                            userId = obj.optString("userId", userId).ifBlank { userId },
                            title = obj.optString("title", "Previous AI Chat").ifBlank { "Previous AI Chat" },
                            preview = obj.optString("preview"),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                            messages = messages
                        )
                    )
                }
            }.sortedByDescending { it.updatedAtMillis }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveChatSessions(userId: String, sessions: List<AiChatSession>) {
        runCatching {
            val arr = JSONArray()
            sessions
                .sortedByDescending { it.updatedAtMillis }
                .take(MAX_STORED_SESSIONS)
                .forEach { session ->
                    val msgsArr = JSONArray()
                    session.messages.takeLast(MAX_MESSAGES_PER_SESSION).forEach { msg ->
                        val actionsArr = JSONArray()
                        msg.actions.forEach { action ->
                            actionsArr.put(
                                JSONObject().apply {
                                    put("toolName", action.toolName)
                                    put("label", action.label)
                                    put("detail", action.detail)
                                    action.targetTab?.let { put("targetTab", it.name) }
                                }
                            )
                        }
                        msgsArr.put(
                            JSONObject().apply {
                                put("id", msg.id)
                                put("isUser", msg.isUser)
                                put("text", msg.text.take(12_000))
                                put("isError", msg.isError)
                                put("timestampMillis", msg.timestampMillis)
                                put("actions", actionsArr)
                            }
                        )
                    }
                    arr.put(
                        JSONObject().apply {
                            put("id", session.id)
                            put("userId", session.userId.ifBlank { userId })
                            put("title", session.title.take(160))
                            put("preview", session.preview.take(240))
                            put("createdAtMillis", session.createdAtMillis)
                            put("updatedAtMillis", session.updatedAtMillis)
                            put("messages", msgsArr)
                        }
                    )
                }
            writeFileAtomically(chatSessionsFile(userId), arr.toString())
        }
    }

    // --- v2.0 Case Advocate Extras (Client Details, Fee Ledger, Voice Notes, Change Alerts) ---

    private fun caseExtrasFile(userId: String): File =
        File(appFilesDir, "ecourts_case_extras_${safeUserKey(userId)}.json")

    private fun widgetDocketFile(): File =
        File(appFilesDir, "ecourts_widget_docket_snapshot.json")

    private fun pinnedWidgetCasesFile(): File =
        File(appFilesDir, "ecourts_pinned_widget_cases.json")

    @Synchronized
    fun loadCaseExtras(userId: String): Map<String, CaseAdvocateExtras> {
        val file = caseExtrasFile(userId)
        if (!file.exists()) return emptyMap()
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val result = linkedMapOf<String, CaseAdvocateExtras>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val caseId = keys.next()
                val obj = root.optJSONObject(caseId) ?: continue
                val feesArr = obj.optJSONArray("feeEntries") ?: JSONArray()
                val feeEntries = buildList {
                    for (i in 0 until feesArr.length()) {
                        val f = feesArr.optJSONObject(i) ?: continue
                        val typeName = f.optString("type", FeeEntryType.FEE_BILLED.name)
                        val type = FeeEntryType.entries.firstOrNull { it.name == typeName }
                            ?: FeeEntryType.FEE_BILLED
                        add(
                            CaseFeeEntry(
                                id = f.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                                dateIso = f.optString("dateIso"),
                                description = f.optString("description"),
                                amountInr = f.optDouble("amountInr", 0.0),
                                type = type,
                                paymentMode = f.optString("paymentMode")
                            )
                        )
                    }
                }
                val notesArr = obj.optJSONArray("voiceNotes") ?: JSONArray()
                val voiceNotes = buildList {
                    for (i in 0 until notesArr.length()) {
                        val n = notesArr.optJSONObject(i) ?: continue
                        add(
                            CaseVoiceNote(
                                id = n.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                                hearingDateIso = n.optString("hearingDateIso"),
                                createdAtMillis = n.optLong("createdAtMillis", System.currentTimeMillis()),
                                rawTranscript = n.optString("rawTranscript"),
                                aiSummary = n.optString("aiSummary").takeIf { it.isNotBlank() }
                            )
                        )
                    }
                }
                result[caseId] = CaseAdvocateExtras(
                    caseId = caseId,
                    clientName = obj.optString("clientName"),
                    clientPhone = obj.optString("clientPhone"),
                    clientEmail = obj.optString("clientEmail"),
                    agreedFeeInr = obj.optDouble("agreedFeeInr", 0.0),
                    feeEntries = feeEntries,
                    voiceNotes = voiceNotes,
                    lastKnownHearingDate = obj.optString("lastKnownHearingDate").takeIf { it.isNotBlank() },
                    lastKnownStage = obj.optString("lastKnownStage").takeIf { it.isNotBlank() },
                    lastKnownOrderCount = obj.optInt("lastKnownOrderCount", 0),
                    hasUnreadChangeAlert = obj.optBoolean("hasUnreadChangeAlert", false),
                    changeAlertSummary = obj.optString("changeAlertSummary").takeIf { it.isNotBlank() },
                    lastCheckedAtMillis = obj.optLong("lastCheckedAtMillis", 0L)
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    @Synchronized
    fun saveCaseExtras(userId: String, extrasByCaseId: Map<String, CaseAdvocateExtras>) {
        runCatching {
            val root = JSONObject()
            extrasByCaseId.forEach { (caseId, ext) ->
                if (caseId.isBlank()) return@forEach
                val feesArr = JSONArray()
                ext.feeEntries.forEach { fee ->
                    feesArr.put(
                        JSONObject().apply {
                            put("id", fee.id)
                            put("dateIso", fee.dateIso)
                            put("description", fee.description.take(200))
                            put("amountInr", fee.amountInr)
                            put("type", fee.type.name)
                            put("paymentMode", fee.paymentMode.take(40))
                        }
                    )
                }
                val notesArr = JSONArray()
                ext.voiceNotes.take(40).forEach { note ->
                    notesArr.put(
                        JSONObject().apply {
                            put("id", note.id)
                            put("hearingDateIso", note.hearingDateIso)
                            put("createdAtMillis", note.createdAtMillis)
                            put("rawTranscript", note.rawTranscript.take(4000))
                            if (!note.aiSummary.isNullOrBlank()) put("aiSummary", note.aiSummary.take(4000))
                        }
                    )
                }
                root.put(
                    caseId,
                    JSONObject().apply {
                        put("clientName", ext.clientName.take(120))
                        put("clientPhone", ext.clientPhone.take(32))
                        put("clientEmail", ext.clientEmail.take(120))
                        put("agreedFeeInr", ext.agreedFeeInr)
                        put("feeEntries", feesArr)
                        put("voiceNotes", notesArr)
                        if (!ext.lastKnownHearingDate.isNullOrBlank()) put("lastKnownHearingDate", ext.lastKnownHearingDate)
                        if (!ext.lastKnownStage.isNullOrBlank()) put("lastKnownStage", ext.lastKnownStage)
                        put("lastKnownOrderCount", ext.lastKnownOrderCount)
                        put("hasUnreadChangeAlert", ext.hasUnreadChangeAlert)
                        if (!ext.changeAlertSummary.isNullOrBlank()) put("changeAlertSummary", ext.changeAlertSummary.take(400))
                        put("lastCheckedAtMillis", ext.lastCheckedAtMillis)
                    }
                )
            }
            caseExtrasFile(userId).writeText(root.toString(), Charsets.UTF_8)
        }
    }

    // --- v2.0 Android Home Screen Widget & Boot Alarm Snapshot ---

    private fun serializeHearingTarget(h: CachedHearingAlarmTarget): JSONObject =
        JSONObject().apply {
            put("caseId", h.caseId)
            put("caseNumber", h.caseNumber)
            put("title", h.title)
            put("nextHearingDateIso", h.nextHearingDateIso)
            put("courtHall", h.courtHall)
            put("stage", h.stage)
            put("cnrNumber", h.cnrNumber)
            put("status", h.status)
            put("hasUnreadChangeAlert", h.hasUnreadChangeAlert)
        }

    private fun parseHearingTarget(
        h: JSONObject,
        requireHearingDate: Boolean
    ): CachedHearingAlarmTarget? {
        val id = h.optString("caseId").trim()
        val dateIso = h.optString("nextHearingDateIso").trim()
        if (id.isBlank()) return null
        if (requireHearingDate && dateIso.isBlank()) return null
        return CachedHearingAlarmTarget(
            caseId = id,
            caseNumber = h.optString("caseNumber"),
            title = h.optString("title"),
            nextHearingDateIso = dateIso,
            courtHall = h.optString("courtHall"),
            stage = h.optString("stage"),
            cnrNumber = h.optString("cnrNumber"),
            status = h.optString("status", "PENDING").ifBlank { "PENDING" },
            hasUnreadChangeAlert = h.optBoolean("hasUnreadChangeAlert", false)
        )
    }

    @Synchronized
    fun saveWidgetDocketSnapshot(snapshot: WidgetDocketSnapshot) {
        runCatching {
            val hearingsArr = JSONArray()
            snapshot.upcomingHearings.take(60).forEach { h ->
                hearingsArr.put(serializeHearingTarget(h))
            }
            val savedCasesArr = JSONArray()
            snapshot.savedCasesSummary.take(120).forEach { c ->
                savedCasesArr.put(serializeHearingTarget(c))
            }
            val quickScriptsArr = JSONArray()
            snapshot.quickScripts.take(20).forEach { s ->
                quickScriptsArr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("name", s.name)
                        put("iconTag", s.iconTag)
                        put("isBuiltInFallback", s.isBuiltInFallback)
                        put("fallbackAction", s.fallbackAction)
                    }
                )
            }
            val obj = JSONObject().apply {
                put("updatedDateIso", snapshot.updatedDateIso)
                put("todaysHearingsCount", snapshot.todaysHearingsCount)
                put("pendingRemindersCount", snapshot.pendingRemindersCount)
                put("totalSavedCasesCount", snapshot.totalSavedCasesCount)
                put("nextHearingTitle", snapshot.nextHearingTitle)
                put("nextHearingSubtitle", snapshot.nextHearingSubtitle)
                put("nextReminderTitle", snapshot.nextReminderTitle)
                put("nextReminderTimeLabel", snapshot.nextReminderTimeLabel)
                put("upcomingHearings", hearingsArr)
                put("savedCasesSummary", savedCasesArr)
                put("quickScripts", quickScriptsArr)
            }
            widgetDocketFile().writeText(obj.toString(), Charsets.UTF_8)
        }
    }

    @Synchronized
    fun loadWidgetDocketSnapshot(): WidgetDocketSnapshot {
        val file = widgetDocketFile()
        if (!file.exists()) return WidgetDocketSnapshot()
        return runCatching {
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            val arr = obj.optJSONArray("upcomingHearings") ?: JSONArray()
            val hearings = buildList {
                for (i in 0 until arr.length()) {
                    val h = arr.optJSONObject(i) ?: continue
                    parseHearingTarget(h, requireHearingDate = true)?.let(::add)
                }
            }
            val savedArr = obj.optJSONArray("savedCasesSummary") ?: JSONArray()
            val savedSummary = buildList {
                for (i in 0 until savedArr.length()) {
                    val c = savedArr.optJSONObject(i) ?: continue
                    parseHearingTarget(c, requireHearingDate = false)?.let(::add)
                }
            }
            val scriptsArr = obj.optJSONArray("quickScripts") ?: JSONArray()
            val quickScripts = buildList {
                for (i in 0 until scriptsArr.length()) {
                    val s = scriptsArr.optJSONObject(i) ?: continue
                    val id = s.optString("id").trim()
                    val name = s.optString("name").trim()
                    if (id.isBlank() || name.isBlank()) continue
                    add(
                        WidgetQuickScriptItem(
                            id = id,
                            name = name,
                            iconTag = s.optString("iconTag", "bolt").ifBlank { "bolt" },
                            isBuiltInFallback = s.optBoolean("isBuiltInFallback", false),
                            fallbackAction = s.optString("fallbackAction")
                        )
                    )
                }
            }
            WidgetDocketSnapshot(
                updatedDateIso = obj.optString("updatedDateIso"),
                todaysHearingsCount = obj.optInt("todaysHearingsCount", 0),
                pendingRemindersCount = obj.optInt("pendingRemindersCount", 0),
                totalSavedCasesCount = obj.optInt("totalSavedCasesCount", 0),
                nextHearingTitle = obj.optString("nextHearingTitle"),
                nextHearingSubtitle = obj.optString("nextHearingSubtitle"),
                nextReminderTitle = obj.optString("nextReminderTitle"),
                nextReminderTimeLabel = obj.optString("nextReminderTimeLabel"),
                upcomingHearings = hearings,
                savedCasesSummary = savedSummary,
                quickScripts = quickScripts
            )
        }.getOrDefault(WidgetDocketSnapshot())
    }

    private fun readPinnedWidgetCasesJson(): JSONObject {
        val file = pinnedWidgetCasesFile()
        if (!file.exists()) return JSONObject()
        return runCatching { JSONObject(file.readText(Charsets.UTF_8)) }.getOrDefault(JSONObject())
    }

    @Synchronized
    fun getPinnedCaseIdForWidget(appWidgetId: Int): String? {
        val root = readPinnedWidgetCasesJson()
        return root.optString(appWidgetId.toString()).trim().takeIf { it.isNotBlank() }
    }

    @Synchronized
    fun savePinnedCaseIdForWidget(appWidgetId: Int, caseId: String) {
        val clean = caseId.trim()
        if (clean.isBlank()) {
            removePinnedCaseIdForWidget(appWidgetId)
            return
        }
        runCatching {
            val root = readPinnedWidgetCasesJson()
            root.put(appWidgetId.toString(), clean)
            pinnedWidgetCasesFile().writeText(root.toString(), Charsets.UTF_8)
        }
    }

    @Synchronized
    fun removePinnedCaseIdForWidget(appWidgetId: Int) {
        runCatching {
            val file = pinnedWidgetCasesFile()
            if (!file.exists()) return
            val root = readPinnedWidgetCasesJson()
            root.remove(appWidgetId.toString())
            file.writeText(root.toString(), Charsets.UTF_8)
        }
    }

    @Synchronized
    fun cyclePinnedCaseForWidget(appWidgetId: Int): String? {
        val snapshot = loadWidgetDocketSnapshot()
        val candidates = (snapshot.savedCasesSummary.ifEmpty { snapshot.upcomingHearings })
            .map { it.caseId }
        return cyclePinnedCaseForWidget(appWidgetId, candidates)
    }

    @Synchronized
    fun cyclePinnedCaseForWidget(appWidgetId: Int, availableCaseIds: List<String>): String? {
        val distinctIds = availableCaseIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (distinctIds.isEmpty()) return null
        val currentId = getPinnedCaseIdForWidget(appWidgetId)
        val currentIdx = distinctIds.indexOf(currentId)
        val nextId = distinctIds[(currentIdx + 1) % distinctIds.size]
        savePinnedCaseIdForWidget(appWidgetId, nextId)
        return nextId
    }

    @Synchronized
    @JvmName("cyclePinnedCaseTargetsForWidget")
    fun cyclePinnedCaseForWidget(appWidgetId: Int, cases: List<CachedHearingAlarmTarget>): String? {
        return cyclePinnedCaseForWidget(appWidgetId, cases.map { it.caseId })
    }

    // --- v3.0 Gemini Brain Persistent Adaptive Memories ---

    private fun aiMemoriesFile(userId: String): File =
        File(appFilesDir, "ecourts_ai_memories_${safeUserKey(userId)}.json")

    @Synchronized
    fun loadAiMemories(userId: String): List<AiMemoryItem> {
        val file = aiMemoriesFile(userId)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val title = obj.optString("title").trim()
                    val content = obj.optString("content").trim()
                    if (id.isBlank() || (title.isBlank() && content.isBlank())) continue
                    val category = AiMemoryCategory.entries.firstOrNull {
                        it.name.equals(obj.optString("category"), ignoreCase = true)
                    } ?: AiMemoryCategory.PREFERENCE
                    add(
                        AiMemoryItem(
                            id = id,
                            title = title.ifBlank { content.take(40) },
                            content = content.ifBlank { title },
                            category = category,
                            isPinned = obj.optBoolean("isPinned", false),
                            isActive = obj.optBoolean("isActive", true),
                            source = obj.optString("source", "USER").ifBlank { "USER" },
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedWith(compareByDescending<AiMemoryItem> { it.isPinned }.thenByDescending { it.updatedAtMillis })
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveAiMemories(userId: String, memories: List<AiMemoryItem>) {
        runCatching {
            val arr = JSONArray()
            memories.take(MAX_STORED_MEMORIES).forEach { m ->
                arr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("title", m.title)
                        put("content", m.content)
                        put("category", m.category.name)
                        put("isPinned", m.isPinned)
                        put("isActive", m.isActive)
                        put("source", m.source)
                        put("createdAtMillis", m.createdAtMillis)
                        put("updatedAtMillis", m.updatedAtMillis)
                    }
                )
            }
            aiMemoriesFile(userId).writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    // --- v3.0 / Engine 2.0 App Scripts & Extensions Persistent Store ---

    private fun appScriptsFile(userId: String): File =
        File(appFilesDir, "ecourts_app_scripts_${safeUserKey(userId)}.json")

    private fun extensionAuditFile(userId: String): File =
        File(appFilesDir, "ecourts_ext_audit_${safeUserKey(userId)}.json")

    @Synchronized
    fun loadAppScripts(userId: String): List<AppExtensionScript> {
        val file = appScriptsFile(userId)
        if (!file.exists()) {
            val defaults = defaultBuiltInAppScripts()
            saveAppScripts(userId, defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            var needsResave = false
            val loaded = mutableListOf<AppExtensionScript>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val (script, report) = migrateExtensionScriptObject(obj, autoGrantLegacyV1 = true)
                if (report.migrated) needsResave = true
                loaded.add(script)
            }
            // Merge any newly shipped Engine 2.0 built-in scripts (e.g. Local Document OCR) without overwriting user edits
            val existingIds = loaded.map { it.id }.toSet()
            defaultBuiltInAppScripts().forEach { builtIn ->
                if (builtIn.id !in existingIds && builtIn.id == "builtin_local_document_ocr") {
                    loaded.add(builtIn)
                    needsResave = true
                }
            }
            if (needsResave) {
                saveAppScripts(userId, loaded)
            }
            loaded
        }.getOrElse { defaultBuiltInAppScripts() }
    }

    @Synchronized
    fun saveAppScripts(userId: String, scripts: List<AppExtensionScript>) {
        runCatching {
            val arr = JSONArray()
            scripts.take(MAX_STORED_SCRIPTS).forEach { script ->
                arr.put(script.toJsonObject())
            }
            appScriptsFile(userId).writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    @Synchronized
    fun loadExtensionAuditLogs(userId: String): List<ExtensionAuditEntry> {
        val file = extensionAuditFile(userId)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        ExtensionAuditEntry(
                            id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            scriptId = obj.optString("scriptId"),
                            scriptName = obj.optString("scriptName"),
                            category = obj.optString("category", "WORKFLOW"),
                            action = obj.optString("action"),
                            detail = obj.optString("detail"),
                            allowed = obj.optBoolean("allowed", true),
                            timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis())
                        )
                    )
                }
            }.take(MAX_STORED_AUDIT_LOGS)
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveExtensionAuditLogs(userId: String, entries: List<ExtensionAuditEntry>) {
        runCatching {
            val arr = JSONArray()
            entries.take(MAX_STORED_AUDIT_LOGS).forEach { e ->
                arr.put(
                    JSONObject().apply {
                        put("id", e.id)
                        put("scriptId", e.scriptId)
                        put("scriptName", e.scriptName)
                        put("category", e.category)
                        put("action", e.action)
                        put("detail", e.detail)
                        put("allowed", e.allowed)
                        put("timestampMillis", e.timestampMillis)
                    }
                )
            }
            extensionAuditFile(userId).writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    // --- eVehicle Garage, Live Portal Cache & Independent eVehicle AI Chat Sessions ---

    private fun garageVehiclesFile(userId: String): File =
        File(appFilesDir, "evehicle_garage_${safeUserKey(userId)}.json")

    private fun vehicleLiveCacheFile(userId: String): File =
        File(appFilesDir, "evehicle_live_cache_${safeUserKey(userId)}.json")

    private fun vehicleCityFile(userId: String): File =
        File(appFilesDir, "evehicle_city_${safeUserKey(userId)}.txt")

    private fun vehicleChatSessionsFile(userId: String): File =
        File(appFilesDir, "evehicle_chat_sessions_${safeUserKey(userId)}.json")

    @Synchronized
    fun loadVehicleCity(userId: String): String {
        val file = vehicleCityFile(userId)
        if (!file.exists()) return "New Delhi"
        return runCatching { file.readText(Charsets.UTF_8).trim().ifBlank { "New Delhi" } }
            .getOrDefault("New Delhi")
    }

    @Synchronized
    fun saveVehicleCity(userId: String, city: String) {
        runCatching {
            vehicleCityFile(userId).writeText(city.trim().ifBlank { "New Delhi" }, Charsets.UTF_8)
        }
    }

    @Synchronized
    fun loadGarageVehicles(userId: String): List<GarageVehicle> {
        val file = garageVehiclesFile(userId)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val reg = normalizeIndianPlate(obj.optString("registrationNumber"))
                    if (id.isBlank() || reg.isBlank()) continue
                    add(
                        GarageVehicle(
                            id = id,
                            userId = obj.optString("userId", userId).ifBlank { userId },
                            registrationNumber = reg,
                            vehicleType = parseVehicleType(obj.optString("vehicleType")),
                            brandModel = obj.optString("brandModel"),
                            ownerName = obj.optString("ownerName").takeIf { it.isNotBlank() },
                            fuelType = obj.optString("fuelType").takeIf { it.isNotBlank() } ?: "Petrol",
                            rtoCode = obj.optString("rtoCode").takeIf { it.isNotBlank() },
                            rtoOfficeName = obj.optString("rtoOfficeName").takeIf { it.isNotBlank() },
                            registrationDate = obj.optString("registrationDate").takeIf { it.isNotBlank() },
                            fitnessValidUpto = obj.optString("fitnessValidUpto").takeIf { it.isNotBlank() },
                            insuranceExpiryDate = obj.optString("insuranceExpiryDate").takeIf { it.isNotBlank() },
                            insuranceProvider = obj.optString("insuranceProvider").takeIf { it.isNotBlank() },
                            insurancePolicyType = parseInsurancePolicyType(obj.optString("insurancePolicyType")),
                            insurancePolicyNumber = obj.optString("insurancePolicyNumber").takeIf { it.isNotBlank() },
                            puccValidUpto = obj.optString("puccValidUpto").takeIf { it.isNotBlank() },
                            puccCertificateNo = obj.optString("puccCertificateNo").takeIf { it.isNotBlank() },
                            challanStatus = parseChallanStatus(obj.optString("challanStatus")),
                            lastChallanCheckedDate = obj.optString("lastChallanCheckedDate").takeIf { it.isNotBlank() },
                            pendingChallanCount = obj.optInt("pendingChallanCount", 0),
                            fastagBank = obj.optString("fastagBank").takeIf { it.isNotBlank() },
                            fastagBalanceNote = obj.optString("fastagBalanceNote").takeIf { it.isNotBlank() },
                            odometerKm = if (obj.has("odometerKm") && !obj.isNull("odometerKm")) obj.optInt("odometerKm") else null,
                            notes = obj.optString("notes").takeIf { it.isNotBlank() },
                            documentEntries = parseVehicleDocuments(obj.optString("documentsJson")),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedByDescending { it.updatedAtMillis }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveGarageVehicles(userId: String, vehicles: List<GarageVehicle>) {
        runCatching {
            val arr = JSONArray()
            vehicles.take(100).forEach { v ->
                arr.put(
                    JSONObject().apply {
                        put("id", v.id)
                        put("userId", v.userId.ifBlank { userId })
                        put("registrationNumber", normalizeIndianPlate(v.registrationNumber))
                        put("vehicleType", v.vehicleType.name)
                        put("brandModel", v.brandModel)
                        v.ownerName?.let { put("ownerName", it) }
                        v.fuelType?.let { put("fuelType", it) }
                        v.rtoCode?.let { put("rtoCode", it) }
                        v.rtoOfficeName?.let { put("rtoOfficeName", it) }
                        v.registrationDate?.let { put("registrationDate", it) }
                        v.fitnessValidUpto?.let { put("fitnessValidUpto", it) }
                        v.insuranceExpiryDate?.let { put("insuranceExpiryDate", it) }
                        v.insuranceProvider?.let { put("insuranceProvider", it) }
                        v.insurancePolicyType?.let { put("insurancePolicyType", it.name) }
                        v.insurancePolicyNumber?.let { put("insurancePolicyNumber", it) }
                        v.puccValidUpto?.let { put("puccValidUpto", it) }
                        v.puccCertificateNo?.let { put("puccCertificateNo", it) }
                        put("challanStatus", v.challanStatus.name)
                        v.lastChallanCheckedDate?.let { put("lastChallanCheckedDate", it) }
                        put("pendingChallanCount", v.pendingChallanCount)
                        v.fastagBank?.let { put("fastagBank", it) }
                        v.fastagBalanceNote?.let { put("fastagBalanceNote", it) }
                        v.odometerKm?.let { put("odometerKm", it) }
                        v.notes?.let { put("notes", it) }
                        put("documentsJson", serializeVehicleDocuments(v.documentEntries))
                        put("createdAtMillis", v.createdAtMillis)
                        put("updatedAtMillis", v.updatedAtMillis)
                    }
                )
            }
            garageVehiclesFile(userId).writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    @Synchronized
    fun loadVehicleLiveCache(userId: String): VehicleLiveCacheSnapshot {
        val file = vehicleLiveCacheFile(userId)
        if (!file.exists()) return VehicleLiveCacheSnapshot()
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val challansMap = linkedMapOf<String, List<LiveChallanRecord>>()
            root.optJSONObject("challansByPlate")?.let { cRoot ->
                val keys = cRoot.keys()
                while (keys.hasNext()) {
                    val plate = normalizeIndianPlate(keys.next())
                    if (plate.isBlank()) continue
                    val arr = cRoot.optJSONArray(plate) ?: continue
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val rec = LiveChallanRecord(
                                id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString().take(16) },
                                challanNumber = o.optString("challanNumber"),
                                vehicleNumber = o.optString("vehicleNumber", plate),
                                violatorName = o.optString("violatorName"),
                                challanDate = o.optString("challanDate"),
                                offence = o.optString("offence"),
                                section = o.optString("section"),
                                place = o.optString("place"),
                                stateOrRto = o.optString("stateOrRto"),
                                fineAmountInr = o.optInt("fineAmountInr", 0),
                                status = o.optString("status", "Pending"),
                                isPending = o.optBoolean("isPending", true),
                                courtName = o.optString("courtName"),
                                sourcePortal = o.optString("sourcePortal", "Parivahan e-Challan"),
                                fetchedAtMillis = o.optLong("fetchedAtMillis", System.currentTimeMillis())
                            )
                            if (isValidLiveChallanRecord(rec)) add(rec)
                        }
                    }
                    challansMap[plate] = list
                }
            }

            val rcMap = linkedMapOf<String, LiveVahanRcRecord>()
            root.optJSONObject("rcByPlate")?.let { rRoot ->
                val keys = rRoot.keys()
                while (keys.hasNext()) {
                    val plate = normalizeIndianPlate(keys.next())
                    if (plate.isBlank()) continue
                    val o = rRoot.optJSONObject(plate) ?: continue
                    rcMap[plate] = LiveVahanRcRecord(
                        registrationNumber = o.optString("registrationNumber", plate),
                        ownerName = o.optString("ownerName"),
                        makerModel = o.optString("makerModel"),
                        vehicleClass = o.optString("vehicleClass"),
                        fuelType = o.optString("fuelType"),
                        emissionNorms = o.optString("emissionNorms"),
                        rtoOffice = o.optString("rtoOffice"),
                        registrationDate = o.optString("registrationDate"),
                        fitnessValidUpto = o.optString("fitnessValidUpto"),
                        mvTaxValidUpto = o.optString("mvTaxValidUpto"),
                        insuranceCompany = o.optString("insuranceCompany"),
                        insurancePolicyNo = o.optString("insurancePolicyNo"),
                        insuranceValidUpto = o.optString("insuranceValidUpto"),
                        puccValidUpto = o.optString("puccValidUpto"),
                        puccNumber = o.optString("puccNumber"),
                        rcStatus = o.optString("rcStatus", "ACTIVE"),
                        financer = o.optString("financer"),
                        chassisMasked = o.optString("chassisMasked"),
                        engineMasked = o.optString("engineMasked"),
                        fetchedAtMillis = o.optLong("fetchedAtMillis", System.currentTimeMillis())
                    )
                }
            }

            val puccMap = linkedMapOf<String, LivePuccRecord>()
            root.optJSONObject("puccByPlate")?.let { pRoot ->
                val keys = pRoot.keys()
                while (keys.hasNext()) {
                    val plate = normalizeIndianPlate(keys.next())
                    if (plate.isBlank()) continue
                    val o = pRoot.optJSONObject(plate) ?: continue
                    puccMap[plate] = LivePuccRecord(
                        registrationNumber = o.optString("registrationNumber", plate),
                        certificateNumber = o.optString("certificateNumber"),
                        testDate = o.optString("testDate"),
                        validUpto = o.optString("validUpto"),
                        fuelType = o.optString("fuelType"),
                        emissionNorms = o.optString("emissionNorms"),
                        centreName = o.optString("centreName"),
                        status = o.optString("status", "Valid"),
                        readingsSummary = o.optString("readingsSummary"),
                        fetchedAtMillis = o.optLong("fetchedAtMillis", System.currentTimeMillis())
                    )
                }
            }

            val dlList = buildList {
                val arr = root.optJSONArray("dlRecords") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val dlNo = o.optString("dlNumber").trim()
                    if (dlNo.isBlank()) continue
                    add(
                        LiveDlRecord(
                            dlNumber = dlNo,
                            holderName = o.optString("holderName"),
                            dobInput = o.optString("dobInput"),
                            issueDate = o.optString("issueDate"),
                            nonTransportValidUpto = o.optString("nonTransportValidUpto"),
                            transportValidUpto = o.optString("transportValidUpto"),
                            rtoOffice = o.optString("rtoOffice"),
                            vehicleClasses = o.optString("vehicleClasses"),
                            status = o.optString("status", "ACTIVE"),
                            fetchedAtMillis = o.optLong("fetchedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }

            val chassisMap = linkedMapOf<String, String>()
            root.optJSONObject("savedChassisLast5ByPlate")?.let { chRoot ->
                val keys = chRoot.keys()
                while (keys.hasNext()) {
                    val plate = normalizeIndianPlate(keys.next())
                    val last5 = chRoot.optString(plate).trim()
                    if (plate.isNotBlank() && last5.isNotBlank()) chassisMap[plate] = last5
                }
            }

            val checkLogMap = linkedMapOf<String, String>()
            root.optJSONObject("lastChallanCheckByPlate")?.let { chkRoot ->
                val keys = chkRoot.keys()
                while (keys.hasNext()) {
                    val rawKey = keys.next()
                    val plate = normalizeIndianPlate(rawKey)
                    val note = chkRoot.optString(rawKey).trim()
                    if (plate.isNotBlank() && note.isNotBlank()) checkLogMap[plate] = note
                }
            }

            VehicleLiveCacheSnapshot(
                challansByPlate = challansMap,
                rcByPlate = rcMap,
                puccByPlate = puccMap,
                dlRecords = dlList,
                savedChassisLast5ByPlate = chassisMap,
                lastChallanCheckByPlate = checkLogMap
            )
        }.getOrDefault(VehicleLiveCacheSnapshot())
    }

    @Synchronized
    fun saveVehicleLiveCache(userId: String, snapshot: VehicleLiveCacheSnapshot) {
        runCatching {
            val root = JSONObject()
            val cRoot = JSONObject()
            snapshot.challansByPlate.forEach { (plate, list) ->
                val arr = JSONArray()
                list.filter(::isValidLiveChallanRecord).take(80).forEach { r ->
                    arr.put(
                        JSONObject().apply {
                            put("id", r.id)
                            put("challanNumber", r.challanNumber)
                            put("vehicleNumber", r.vehicleNumber)
                            put("violatorName", r.violatorName)
                            put("challanDate", r.challanDate)
                            put("offence", r.offence)
                            put("section", r.section)
                            put("place", r.place)
                            put("stateOrRto", r.stateOrRto)
                            put("fineAmountInr", r.fineAmountInr)
                            put("status", r.status)
                            put("isPending", r.isPending)
                            put("courtName", r.courtName)
                            put("sourcePortal", r.sourcePortal)
                            put("fetchedAtMillis", r.fetchedAtMillis)
                        }
                    )
                }
                cRoot.put(normalizeIndianPlate(plate), arr)
            }
            root.put("challansByPlate", cRoot)

            val rRoot = JSONObject()
            snapshot.rcByPlate.forEach { (plate, rc) ->
                rRoot.put(
                    normalizeIndianPlate(plate),
                    JSONObject().apply {
                        put("registrationNumber", rc.registrationNumber)
                        put("ownerName", rc.ownerName)
                        put("makerModel", rc.makerModel)
                        put("vehicleClass", rc.vehicleClass)
                        put("fuelType", rc.fuelType)
                        put("emissionNorms", rc.emissionNorms)
                        put("rtoOffice", rc.rtoOffice)
                        put("registrationDate", rc.registrationDate)
                        put("fitnessValidUpto", rc.fitnessValidUpto)
                        put("mvTaxValidUpto", rc.mvTaxValidUpto)
                        put("insuranceCompany", rc.insuranceCompany)
                        put("insurancePolicyNo", rc.insurancePolicyNo)
                        put("insuranceValidUpto", rc.insuranceValidUpto)
                        put("puccValidUpto", rc.puccValidUpto)
                        put("puccNumber", rc.puccNumber)
                        put("rcStatus", rc.rcStatus)
                        put("financer", rc.financer)
                        put("chassisMasked", rc.chassisMasked)
                        put("engineMasked", rc.engineMasked)
                        put("fetchedAtMillis", rc.fetchedAtMillis)
                    }
                )
            }
            root.put("rcByPlate", rRoot)

            val pRoot = JSONObject()
            snapshot.puccByPlate.forEach { (plate, pucc) ->
                pRoot.put(
                    normalizeIndianPlate(plate),
                    JSONObject().apply {
                        put("registrationNumber", pucc.registrationNumber)
                        put("certificateNumber", pucc.certificateNumber)
                        put("testDate", pucc.testDate)
                        put("validUpto", pucc.validUpto)
                        put("fuelType", pucc.fuelType)
                        put("emissionNorms", pucc.emissionNorms)
                        put("centreName", pucc.centreName)
                        put("status", pucc.status)
                        put("readingsSummary", pucc.readingsSummary)
                        put("fetchedAtMillis", pucc.fetchedAtMillis)
                    }
                )
            }
            root.put("puccByPlate", pRoot)

            val dlArr = JSONArray()
            snapshot.dlRecords.take(30).forEach { dl ->
                dlArr.put(
                    JSONObject().apply {
                        put("dlNumber", dl.dlNumber)
                        put("holderName", dl.holderName)
                        put("dobInput", dl.dobInput)
                        put("issueDate", dl.issueDate)
                        put("nonTransportValidUpto", dl.nonTransportValidUpto)
                        put("transportValidUpto", dl.transportValidUpto)
                        put("rtoOffice", dl.rtoOffice)
                        put("vehicleClasses", dl.vehicleClasses)
                        put("status", dl.status)
                        put("fetchedAtMillis", dl.fetchedAtMillis)
                    }
                )
            }
            root.put("dlRecords", dlArr)

            val chRoot = JSONObject()
            snapshot.savedChassisLast5ByPlate.forEach { (plate, last5) ->
                if (plate.isNotBlank() && last5.isNotBlank()) {
                    chRoot.put(normalizeIndianPlate(plate), last5.trim())
                }
            }
            root.put("savedChassisLast5ByPlate", chRoot)

            val chkRoot = JSONObject()
            snapshot.lastChallanCheckByPlate.forEach { (plate, note) ->
                val norm = normalizeIndianPlate(plate)
                if (norm.isNotBlank() && note.isNotBlank()) {
                    chkRoot.put(norm, note.trim())
                }
            }
            root.put("lastChallanCheckByPlate", chkRoot)

            vehicleLiveCacheFile(userId).writeText(root.toString(), Charsets.UTF_8)
        }
    }

    @Synchronized
    fun loadVehicleChatSessions(userId: String): List<AiChatSession> {
        val file = vehicleChatSessionsFile(userId)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    if (id.isBlank()) continue
                    val msgsArr = obj.optJSONArray("messages") ?: JSONArray()
                    val messages = buildList {
                        for (mIdx in 0 until msgsArr.length()) {
                            val mObj = msgsArr.optJSONObject(mIdx) ?: continue
                            val mId = mObj.optString("id").trim()
                            if (mId.isBlank()) continue
                            val actionsArr = mObj.optJSONArray("actions")
                            val actions = buildList {
                                if (actionsArr != null) {
                                    for (aIdx in 0 until actionsArr.length()) {
                                        val aObj = actionsArr.optJSONObject(aIdx) ?: continue
                                        val targetTabRaw = aObj.optString("targetTab").takeIf { it.isNotBlank() }
                                        val targetTab = targetTabRaw?.let { raw ->
                                            AppTab.entries.firstOrNull { it.name == raw }
                                        }
                                        add(
                                            ExecutedAction(
                                                toolName = aObj.optString("toolName"),
                                                label = aObj.optString("label"),
                                                detail = aObj.optString("detail"),
                                                targetTab = targetTab
                                            )
                                        )
                                    }
                                }
                            }
                            add(
                                AiChatMessage(
                                    id = mId,
                                    isUser = mObj.optBoolean("isUser", false),
                                    text = mObj.optString("text"),
                                    actions = actions,
                                    isStreaming = false,
                                    isError = mObj.optBoolean("isError", false),
                                    timestampMillis = mObj.optLong("timestampMillis", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                    add(
                        AiChatSession(
                            id = id,
                            userId = obj.optString("userId", userId).ifBlank { userId },
                            title = obj.optString("title", "eVehicle AI Chat").ifBlank { "eVehicle AI Chat" },
                            preview = obj.optString("preview"),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                            messages = messages
                        )
                    )
                }
            }.sortedByDescending { it.updatedAtMillis }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveVehicleChatSessions(userId: String, sessions: List<AiChatSession>) {
        runCatching {
            val arr = JSONArray()
            sessions.sortedByDescending { it.updatedAtMillis }.take(MAX_STORED_SESSIONS).forEach { session ->
                val msgsArr = JSONArray()
                session.messages.takeLast(MAX_MESSAGES_PER_SESSION).forEach { msg ->
                    val actionsArr = JSONArray()
                    msg.actions.forEach { action ->
                        actionsArr.put(
                            JSONObject().apply {
                                put("toolName", action.toolName)
                                put("label", action.label)
                                put("detail", action.detail)
                                action.targetTab?.let { put("targetTab", it.name) }
                            }
                        )
                    }
                    msgsArr.put(
                        JSONObject().apply {
                            put("id", msg.id)
                            put("isUser", msg.isUser)
                            put("text", msg.text.take(12_000))
                            put("isError", msg.isError)
                            put("timestampMillis", msg.timestampMillis)
                            put("actions", actionsArr)
                        }
                    )
                }
                arr.put(
                    JSONObject().apply {
                        put("id", session.id)
                        put("userId", session.userId.ifBlank { userId })
                        put("title", session.title.take(160))
                        put("preview", session.preview.take(240))
                        put("createdAtMillis", session.createdAtMillis)
                        put("updatedAtMillis", session.updatedAtMillis)
                        put("messages", msgsArr)
                    }
                )
            }
            writeFileAtomically(vehicleChatSessionsFile(userId), arr.toString())
        }
    }

    // --- v4.2.0 Smart Shortcuts Suite (Offline-First Local Store + Quick Tile Snapshot) ---

    private fun shortcutsFile(userId: String): File =
        File(appFilesDir, "ecourts_shortcuts_${safeUserKey(userId)}.json")

    private fun deletedBuiltInShortcutsFile(userId: String): File =
        File(appFilesDir, "ecourts_shortcuts_deleted_${safeUserKey(userId)}.json")

    private fun quickTileConfigFile(): File =
        File(appFilesDir, "ecourts_quick_tile_snapshot.json")

    @Synchronized
    fun loadDeletedBuiltInShortcutIds(userId: String): Set<String> {
        val file = deletedBuiltInShortcutsFile(userId)
        if (!file.exists()) return emptySet()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildSet {
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i).trim()
                    if (id.isNotBlank()) add(id)
                }
            }
        }.getOrDefault(emptySet())
    }

    @Synchronized
    fun saveDeletedBuiltInShortcutIds(userId: String, ids: Set<String>) {
        runCatching {
            val arr = JSONArray()
            ids.forEach { if (it.isNotBlank()) arr.put(it) }
            writeFileAtomically(deletedBuiltInShortcutsFile(userId), arr.toString())
        }
    }

    @Synchronized
    fun loadShortcuts(userId: String): List<AppShortcut> {
        val deletedIds = loadDeletedBuiltInShortcutIds(userId)
        val file = shortcutsFile(userId)
        if (!file.exists()) {
            val defaults = ShortcutEngine.ensureDefaultsMerged(
                existing = emptyList(),
                userId = userId,
                deletedBuiltInIds = deletedIds
            )
            saveShortcuts(userId, defaults)
            return defaults
        }
        val parsed = runCatching {
            ShortcutEngine.deserializeShortcuts(file.readText(Charsets.UTF_8), defaultUserId = userId)
        }.getOrDefault(emptyList())
        return ShortcutEngine.ensureDefaultsMerged(
            existing = parsed,
            userId = userId,
            deletedBuiltInIds = deletedIds
        )
    }

    @Synchronized
    fun saveShortcuts(userId: String, shortcuts: List<AppShortcut>) {
        runCatching {
            val normalized = ShortcutEngine.normalizeSortOrder(shortcuts)
            writeFileAtomically(shortcutsFile(userId), ShortcutEngine.serializeShortcuts(normalized))
        }
    }

    @Synchronized
    fun saveQuickTileSnapshot(modeName: String, topShortcut: AppShortcut?) {
        runCatching {
            val obj = JSONObject().apply {
                put("mode", modeName.ifBlank { "COMMAND_PALETTE" })
                if (topShortcut != null) {
                    put("topShortcutJson", ShortcutEngine.serializeShortcuts(listOf(topShortcut)))
                }
            }
            writeFileAtomically(quickTileConfigFile(), obj.toString())
        }
    }

    @Synchronized
    fun loadQuickTileSnapshot(): Pair<String, AppShortcut?> {
        val file = quickTileConfigFile()
        if (!file.exists()) return "COMMAND_PALETTE" to null
        return runCatching {
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            val mode = obj.optString("mode", "COMMAND_PALETTE").ifBlank { "COMMAND_PALETTE" }
            val topJson = obj.optString("topShortcutJson").takeIf { it.isNotBlank() }
            val top = topJson?.let { ShortcutEngine.deserializeShortcuts(it).firstOrNull() }
            mode to top
        }.getOrDefault("COMMAND_PALETTE" to null)
    }

    companion object {
        private const val MAX_STORED_SESSIONS = 60
        private const val MAX_MESSAGES_PER_SESSION = 80
        private const val MAX_STORED_MEMORIES = 120
        private const val MAX_STORED_SCRIPTS = 60
        private const val MAX_STORED_AUDIT_LOGS = 120

        internal fun forDirectory(filesDir: File): LocalUserDataStore = LocalUserDataStore(filesDir)
    }
}

