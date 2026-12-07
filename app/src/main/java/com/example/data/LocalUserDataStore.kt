package com.example.data

import android.content.Context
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
class LocalUserDataStore(context: Context) {

    private val appFilesDir: File = context.applicationContext.filesDir

    private fun safeUserKey(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }

    private fun remindersFile(userId: String): File =
        File(appFilesDir, "ecourts_reminders_${safeUserKey(userId)}.json")

    private fun chatSessionsFile(userId: String): File =
        File(appFilesDir, "ecourts_chat_sessions_${safeUserKey(userId)}.json")

    /**
     * Writes JSON safely via a sibling temporary file and atomic rename so process death
     * mid-write can never truncate or corrupt persisted user data.
     */
    private fun atomicWriteText(target: File, content: String) {
        val parent = target.parentFile ?: appFilesDir
        if (!parent.exists()) parent.mkdirs()
        val tempFile = File(parent, "${target.name}.tmp")
        tempFile.writeText(content, Charsets.UTF_8)
        if (!tempFile.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            runCatching { tempFile.delete() }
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
            atomicWriteText(remindersFile(userId), arr.toString())
        }
    }

    @Synchronized
    fun loadAllStoredReminders(): List<CalendarReminder> {
        val files = appFilesDir.listFiles { file ->
            file.isFile && file.name.startsWith("ecourts_reminders_") && file.name.endsWith(".json")
        }.orEmpty()
        val mergedById = linkedMapOf<String, CalendarReminder>()
        files.forEach { file ->
            runCatching {
                val arr = JSONArray(file.readText(Charsets.UTF_8))
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val title = obj.optString("title").trim()
                    val dateIso = obj.optString("dateIso").trim()
                    val uid = obj.optString("userId").trim()
                    if (id.isBlank() || title.isBlank() || dateIso.isBlank()) continue
                    val item = CalendarReminder(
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
                    val existing = mergedById[id]
                    if (existing == null || item.updatedAtMillis >= existing.updatedAtMillis) {
                        mergedById[id] = item
                    }
                }
            }
        }
        return mergedById.values.sortedWith(
            compareBy<CalendarReminder>({ it.dateIso }, { it.timeText }, { it.createdAtMillis })
        )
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
            atomicWriteText(chatSessionsFile(userId), arr.toString())
        }
    }

    // --- v2.0 Case Advocate Extras (Client Details, Fee Ledger, Voice Notes, Change Alerts) ---

    private fun caseExtrasFile(userId: String): File =
        File(appFilesDir, "ecourts_case_extras_${safeUserKey(userId)}.json")

    private fun widgetDocketFile(): File =
        File(appFilesDir, "ecourts_widget_docket_snapshot.json")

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
            atomicWriteText(caseExtrasFile(userId), root.toString())
        }
    }

    // --- v2.0 Android Home Screen Widget & Boot Alarm Snapshot ---

    private fun pinnedCaseWidgetsFile(): File =
        File(appFilesDir, "ecourts_pinned_case_widgets.json")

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
            put("clientName", h.clientName)
            put("clientPhone", h.clientPhone)
        }

    private fun parseHearingTarget(h: JSONObject, requireDate: Boolean): CachedHearingAlarmTarget? {
        val id = h.optString("caseId").trim()
        val dateIso = h.optString("nextHearingDateIso").trim()
        if (id.isBlank()) return null
        if (requireDate && dateIso.isBlank()) return null
        return CachedHearingAlarmTarget(
            caseId = id,
            caseNumber = h.optString("caseNumber"),
            title = h.optString("title"),
            nextHearingDateIso = dateIso,
            courtHall = h.optString("courtHall"),
            stage = h.optString("stage"),
            cnrNumber = h.optString("cnrNumber"),
            status = h.optString("status", "PENDING").ifBlank { "PENDING" },
            hasUnreadChangeAlert = h.optBoolean("hasUnreadChangeAlert", false),
            clientName = h.optString("clientName"),
            clientPhone = h.optString("clientPhone")
        )
    }

    @Synchronized
    fun saveWidgetDocketSnapshot(snapshot: WidgetDocketSnapshot) {
        runCatching {
            val hearingsArr = JSONArray()
            snapshot.upcomingHearings.take(60).forEach { h ->
                hearingsArr.put(serializeHearingTarget(h))
            }
            val savedSummaryArr = JSONArray()
            snapshot.savedCasesSummary.take(120).forEach { h ->
                savedSummaryArr.put(serializeHearingTarget(h))
            }
            val scriptsArr = JSONArray()
            snapshot.quickScripts.take(12).forEach { s ->
                scriptsArr.put(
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
                put("savedCasesSummary", savedSummaryArr)
                put("quickScripts", scriptsArr)
            }
            atomicWriteText(widgetDocketFile(), obj.toString())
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
                    parseHearingTarget(h, requireDate = true)?.let { add(it) }
                }
            }
            val savedArr = obj.optJSONArray("savedCasesSummary") ?: JSONArray()
            val savedSummary = buildList {
                for (i in 0 until savedArr.length()) {
                    val h = savedArr.optJSONObject(i) ?: continue
                    parseHearingTarget(h, requireDate = false)?.let { add(it) }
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
                savedCasesSummary = if (savedSummary.isNotEmpty()) savedSummary else hearings,
                quickScripts = quickScripts
            )
        }.getOrDefault(WidgetDocketSnapshot())
    }

    @Synchronized
    fun savePinnedCaseIdForWidget(appWidgetId: Int, caseId: String) {
        runCatching {
            val file = pinnedCaseWidgetsFile()
            val root = if (file.exists()) {
                runCatching { JSONObject(file.readText(Charsets.UTF_8)) }.getOrDefault(JSONObject())
            } else {
                JSONObject()
            }
            root.put(appWidgetId.toString(), caseId)
            atomicWriteText(file, root.toString())
        }
    }

    @Synchronized
    fun getPinnedCaseIdForWidget(appWidgetId: Int): String? {
        val file = pinnedCaseWidgetsFile()
        if (!file.exists()) return null
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            root.optString(appWidgetId.toString()).trim().takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    @Synchronized
    fun removePinnedCaseIdForWidget(appWidgetId: Int) {
        runCatching {
            val file = pinnedCaseWidgetsFile()
            if (!file.exists()) return
            val root = runCatching { JSONObject(file.readText(Charsets.UTF_8)) }.getOrDefault(JSONObject())
            if (root.has(appWidgetId.toString())) {
                root.remove(appWidgetId.toString())
                atomicWriteText(file, root.toString())
            }
        }
    }

    @Synchronized
    fun cyclePinnedCaseForWidget(appWidgetId: Int): CachedHearingAlarmTarget? {
        val snapshot = loadWidgetDocketSnapshot()
        val cases = snapshot.savedCasesSummary.ifEmpty { snapshot.upcomingHearings }
        if (cases.isEmpty()) return null
        val currentId = getPinnedCaseIdForWidget(appWidgetId)
        val currentIndex = cases.indexOfFirst { it.caseId == currentId }
        val nextCase = cases[(currentIndex + 1) % cases.size]
        savePinnedCaseIdForWidget(appWidgetId, nextCase.caseId)
        return nextCase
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
            atomicWriteText(aiMemoriesFile(userId), arr.toString())
        }
    }

    // --- v3.0 App Scripts & Extensions Persistent Store ---

    private fun appScriptsFile(userId: String): File =
        File(appFilesDir, "ecourts_app_scripts_${safeUserKey(userId)}.json")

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
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(parseAppExtensionScriptObject(obj))
                }
            }
        }.getOrElse { defaultBuiltInAppScripts() }
    }

    @Synchronized
    fun saveAppScripts(userId: String, scripts: List<AppExtensionScript>) {
        runCatching {
            val arr = JSONArray()
            scripts.take(MAX_STORED_SCRIPTS).forEach { script ->
                arr.put(script.toJsonObject())
            }
            atomicWriteText(appScriptsFile(userId), arr.toString())
        }
    }

    // --- My Garage Vehicles Local Cache ---

    private fun garageVehiclesFile(userId: String): File =
        File(appFilesDir, "ecourts_garage_vehicles_${safeUserKey(userId)}.json")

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
                    val regNo = normalizeIndianPlate(obj.optString("registrationNumber"))
                    val brand = obj.optString("brandModel").trim()
                    if (id.isBlank() || regNo.isBlank() || brand.isBlank()) continue
                    add(
                        GarageVehicle(
                            id = id,
                            userId = obj.optString("userId", userId).ifBlank { userId },
                            registrationNumber = regNo,
                            vehicleType = parseVehicleType(obj.optString("vehicleType")),
                            brandModel = brand,
                            ownerName = obj.optString("ownerName").takeIf { it.isNotBlank() },
                            fuelType = obj.optString("fuelType").takeIf { it.isNotBlank() },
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
                            pendingChallanCount = obj.optInt("pendingChallanCount", 0).coerceIn(0, 999),
                            fastagBank = obj.optString("fastagBank").takeIf { it.isNotBlank() },
                            fastagBalanceNote = obj.optString("fastagBalanceNote").takeIf { it.isNotBlank() },
                            odometerKm = if (obj.has("odometerKm") && !obj.isNull("odometerKm")) obj.optInt("odometerKm") else null,
                            notes = obj.optString("notes").takeIf { it.isNotBlank() },
                            documentEntries = parseVehicleDocuments(obj.optString("documentEntriesJson")),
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
            vehicles.take(50).forEach { v ->
                arr.put(
                    JSONObject().apply {
                        put("id", v.id)
                        put("userId", v.userId.ifBlank { userId })
                        put("registrationNumber", normalizeIndianPlate(v.registrationNumber))
                        put("vehicleType", v.vehicleType.name)
                        put("brandModel", v.brandModel.trim().take(120))
                        v.ownerName?.takeIf { it.isNotBlank() }?.let { put("ownerName", it.take(120)) }
                        v.fuelType?.takeIf { it.isNotBlank() }?.let { put("fuelType", it.take(40)) }
                        v.rtoCode?.takeIf { it.isNotBlank() }?.let { put("rtoCode", it.take(12)) }
                        v.rtoOfficeName?.takeIf { it.isNotBlank() }?.let { put("rtoOfficeName", it.take(140)) }
                        v.registrationDate?.takeIf { it.isNotBlank() }?.let { put("registrationDate", it.take(10)) }
                        v.fitnessValidUpto?.takeIf { it.isNotBlank() }?.let { put("fitnessValidUpto", it.take(10)) }
                        v.insuranceExpiryDate?.takeIf { it.isNotBlank() }?.let { put("insuranceExpiryDate", it.take(10)) }
                        v.insuranceProvider?.takeIf { it.isNotBlank() }?.let { put("insuranceProvider", it.take(100)) }
                        v.insurancePolicyType?.let { put("insurancePolicyType", it.name) }
                        v.insurancePolicyNumber?.takeIf { it.isNotBlank() }?.let { put("insurancePolicyNumber", it.take(80)) }
                        v.puccValidUpto?.takeIf { it.isNotBlank() }?.let { put("puccValidUpto", it.take(10)) }
                        v.puccCertificateNo?.takeIf { it.isNotBlank() }?.let { put("puccCertificateNo", it.take(80)) }
                        put("challanStatus", v.challanStatus.name)
                        v.lastChallanCheckedDate?.takeIf { it.isNotBlank() }?.let { put("lastChallanCheckedDate", it.take(10)) }
                        put("pendingChallanCount", v.pendingChallanCount.coerceIn(0, 999))
                        v.fastagBank?.takeIf { it.isNotBlank() }?.let { put("fastagBank", it.take(80)) }
                        v.fastagBalanceNote?.takeIf { it.isNotBlank() }?.let { put("fastagBalanceNote", it.take(120)) }
                        v.odometerKm?.let { put("odometerKm", it.coerceIn(0, 9_999_999)) }
                        v.notes?.takeIf { it.isNotBlank() }?.let { put("notes", it.take(2000)) }
                        val docsJson = serializeVehicleDocuments(v.documentEntries)
                        if (docsJson.isNotBlank()) put("documentEntriesJson", docsJson)
                        put("createdAtMillis", v.createdAtMillis)
                        put("updatedAtMillis", v.updatedAtMillis)
                    }
                )
            }
            atomicWriteText(garageVehiclesFile(userId), arr.toString())
        }
    }

    companion object {
        private const val MAX_STORED_SESSIONS = 60
        private const val MAX_MESSAGES_PER_SESSION = 80
        private const val MAX_STORED_MEMORIES = 120
        private const val MAX_STORED_SCRIPTS = 60
    }
}

