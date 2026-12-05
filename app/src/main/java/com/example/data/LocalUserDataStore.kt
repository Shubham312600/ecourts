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
            remindersFile(userId).writeText(arr.toString(), Charsets.UTF_8)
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
            chatSessionsFile(userId).writeText(arr.toString(), Charsets.UTF_8)
        }
    }

    companion object {
        private const val MAX_STORED_SESSIONS = 60
        private const val MAX_MESSAGES_PER_SESSION = 80
    }
}
