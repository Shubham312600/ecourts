package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.shortcuts.AppShortcut
import com.example.shortcuts.ShortcutEngine
import com.example.shortcuts.sanitizeShortcutId
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class CasesRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user access.")
        }
        return uid
    }

    fun observeCases(userId: String): Flow<List<SavedCase>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/cases"
        emitAll(
            db.collection("users").document(uid).collection("cases")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedCase::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<SavedCase>(
                            { it.nextHearingDate.isNullOrBlank() },
                            { it.nextHearingDate ?: "9999-99-99" },
                            { it.caseNumber }
                        )
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePreferences(userId: String): Flow<UserPreferences> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/preferences/profile"
        emitAll(
            db.collection("users").document(uid).collection("preferences").document("profile")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: UserPreferences(userId = uid)
                    } else {
                        UserPreferences(userId = uid)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeHolidays(userId: String): Flow<List<CalendarHoliday>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/holidays"
        emitAll(
            db.collection("users").document(uid).collection("holidays")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CalendarHoliday::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.dateIso }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addCase(userId: String, caseInput: SavedCase): Result<String> {
        var docPath = "users/$userId/cases"
        return try {
            val uid = requireUserId(userId)
            val caseNumber = caseInput.caseNumber.trim().take(80)
            val title = caseInput.title.trim().take(200)
            val state = caseInput.state.trim().ifBlank { "Delhi" }.take(80)
            val district = caseInput.district.trim().ifBlank { "Central" }.take(80)
            require(caseNumber.isNotBlank()) { "Case number is required." }
            require(title.isNotBlank()) { "Case title is required." }

            val docRef = db.collection("users").document(uid).collection("cases").document()
            docPath = docRef.path

            val rawMap: Map<String, Any?> = mapOf(
                "userId" to uid,
                "caseNumber" to caseNumber,
                "title" to title,
                "courtTier" to parseCourtTier(caseInput.courtTier).name,
                "state" to state,
                "district" to district,
                "status" to parseCaseStatus(caseInput.status).name,
                "cnrNumber" to caseInput.cnrNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(32),
                "filingNumber" to caseInput.filingNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(64),
                "firNumber" to caseInput.firNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(64),
                "caseType" to caseInput.caseType?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                "petitioner" to caseInput.petitioner?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
                "respondent" to caseInput.respondent?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
                "advocate" to caseInput.advocate?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                "actSection" to caseInput.actSection?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
                "courtComplex" to caseInput.courtComplex?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
                "courtHall" to caseInput.courtHall?.trim()?.takeIf { it.isNotEmpty() }?.take(100),
                "judgeName" to caseInput.judgeName?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                "nextHearingDate" to caseInput.nextHearingDate?.trim()?.takeIf { it.isNotEmpty() }?.take(20),
                "stage" to caseInput.stage?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                "notes" to caseInput.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(2000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val payload = buildMap<String, Any> {
                rawMap.forEach { (k, v) -> if (v != null) put(k, v) }
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCase(
        userId: String,
        existingCase: SavedCase,
        nextHearingDate: String? = existingCase.nextHearingDate,
        stage: String? = existingCase.stage,
        status: CaseStatus = existingCase.statusEnum,
        notes: String? = existingCase.notes
    ): Result<Unit> {
        var docPath = "users/$userId/cases/${existingCase.id}"
        return try {
            val uid = requireUserId(userId)
            require(existingCase.id.isNotBlank()) { "Case ID cannot be blank." }
            val docRef = db.collection("users").document(uid).collection("cases").document(existingCase.id)
            docPath = docRef.path

            val updates: MutableMap<String, Any> = mutableMapOf(
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existingCase.statusEnum == CaseStatus.DISPOSED) {
                if (status == CaseStatus.PENDING) {
                    // Explicit Action 3: Restore/reopen disposed case
                    updates["status"] = CaseStatus.PENDING.name
                    stage?.trim()?.take(120)?.let { updates["stage"] = it }
                    updates["nextHearingDate"] = nextHearingDate?.trim()?.take(20).orEmpty()
                    notes?.trim()?.take(2000)?.let { updates["notes"] = it }
                } else {
                    // Explicit Action 2: Update personal notes on disposed case
                    updates["notes"] = notes?.trim()?.take(2000).orEmpty()
                }
            } else {
                // Action 1: Update pending case details or dispose it
                updates["status"] = status.name
                updates["nextHearingDate"] = nextHearingDate?.trim()?.take(20).orEmpty()
                updates["stage"] = stage?.trim()?.take(120).orEmpty()
                updates["notes"] = notes?.trim()?.take(2000).orEmpty()
            }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCases(userId: String, caseIds: List<String>): Result<Int> {
        val path = "users/$userId/cases"
        return try {
            val uid = requireUserId(userId)
            val validIds = caseIds.filter { it.isNotBlank() }.distinct()
            if (validIds.isEmpty()) return Result.success(0)
            val batch = db.batch()
            val col = db.collection("users").document(uid).collection("cases")
            validIds.forEach { id -> batch.delete(col.document(id)) }
            batch.commit().await()
            Result.success(validIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(userId: String, prefs: UserPreferences): Result<Unit> {
        val docPath = "users/$userId/preferences/profile"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("preferences").document("profile")
            val existingSnap = docRef.get().await()

            if (existingSnap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "defaultCourtTier" to parseCourtTier(prefs.defaultCourtTier).name,
                    "themeMode" to parseThemeMode(prefs.themeMode).name,
                    "voiceAutoSend" to prefs.voiceAutoSend,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["defaultState"] = prefs.defaultState?.trim()?.take(80).orEmpty()
                updates["defaultDistrict"] = prefs.defaultDistrict?.trim()?.take(80).orEmpty()
                updates["defaultCourtComplex"] = prefs.defaultCourtComplex?.trim()?.take(160).orEmpty()
                docRef.update(updates).await()
            } else {
                val rawMap: Map<String, Any?> = mapOf(
                    "userId" to uid,
                    "defaultCourtTier" to parseCourtTier(prefs.defaultCourtTier).name,
                    "defaultState" to prefs.defaultState?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                    "defaultDistrict" to prefs.defaultDistrict?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                    "defaultCourtComplex" to prefs.defaultCourtComplex?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
                    "themeMode" to parseThemeMode(prefs.themeMode).name,
                    "voiceAutoSend" to prefs.voiceAutoSend,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val payload = buildMap<String, Any> {
                    rawMap.forEach { (k, v) -> if (v != null) put(k, v) }
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertHoliday(
        userId: String,
        dateIso: String,
        reason: String,
        courtScope: String? = null
    ): Result<Unit> {
        val cleanDate = dateIso.trim()
        val docPath = "users/$userId/holidays/$cleanDate"
        return try {
            val uid = requireUserId(userId)
            require(Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(cleanDate)) {
                "Holiday date must be in YYYY-MM-DD format."
            }
            val cleanReason = reason.trim().take(200)
            require(cleanReason.isNotBlank()) { "Holiday reason is required." }
            val cleanScope = courtScope?.trim()?.takeIf { it.isNotEmpty() }?.take(120)

            val docRef = db.collection("users").document(uid).collection("holidays").document(cleanDate)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "reason" to cleanReason,
                    "courtScope" to (cleanScope ?: ""),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val rawMap: Map<String, Any?> = mapOf(
                    "userId" to uid,
                    "dateIso" to cleanDate,
                    "reason" to cleanReason,
                    "courtScope" to cleanScope,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val payload = buildMap<String, Any> {
                    rawMap.forEach { (k, v) -> if (v != null) put(k, v) }
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteHoliday(userId: String, dateIso: String): Result<Unit> {
        val cleanDate = dateIso.trim()
        val docPath = "users/$userId/holidays/$cleanDate"
        return try {
            val uid = requireUserId(userId)
            require(Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(cleanDate)) {
                "Holiday date must be in YYYY-MM-DD format."
            }
            db.collection("users").document(uid).collection("holidays").document(cleanDate)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun importCasesFromJson(userId: String, rawJson: String): Result<Int> {
        val path = "users/$userId/cases"
        return try {
            val uid = requireUserId(userId)
            val array = if (rawJson.trim().startsWith("[")) {
                JSONArray(rawJson)
            } else {
                JSONObject(rawJson).optJSONArray("cases") ?: JSONArray()
            }
            var imported = 0
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val caseNumber = obj.optCleanString("caseNumber").orEmpty()
                val title = obj.optCleanString("title").orEmpty()
                if (caseNumber.isBlank() || title.isBlank()) continue
                val savedCase = SavedCase(
                    userId = uid,
                    caseNumber = caseNumber,
                    title = title,
                    courtTier = parseCourtTier(obj.optCleanString("courtTier").orEmpty()).name,
                    state = obj.optCleanString("state") ?: "Delhi",
                    district = obj.optCleanString("district") ?: "Central",
                    status = parseCaseStatus(obj.optCleanString("status").orEmpty()).name,
                    cnrNumber = obj.optCleanString("cnrNumber"),
                    filingNumber = obj.optCleanString("filingNumber"),
                    firNumber = obj.optCleanString("firNumber"),
                    caseType = obj.optCleanString("caseType"),
                    petitioner = obj.optCleanString("petitioner"),
                    respondent = obj.optCleanString("respondent"),
                    advocate = obj.optCleanString("advocate"),
                    actSection = obj.optCleanString("actSection"),
                    courtComplex = obj.optCleanString("courtComplex"),
                    courtHall = obj.optCleanString("courtHall"),
                    judgeName = obj.optCleanString("judgeName"),
                    nextHearingDate = obj.optCleanString("nextHearingDate"),
                    stage = obj.optCleanString("stage"),
                    notes = obj.optCleanString("notes")
                )
                val res = addCase(uid, savedCase)
                if (res.isSuccess) imported++
            }
            Result.success(imported)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun exportCasesToJson(cases: List<SavedCase>): String {
        val arr = JSONArray()
        cases.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("caseNumber", c.caseNumber)
                    put("title", c.title)
                    put("courtTier", c.courtTier)
                    put("state", c.state)
                    put("district", c.district)
                    put("status", c.status)
                    c.cnrNumber?.let { put("cnrNumber", it) }
                    c.filingNumber?.let { put("filingNumber", it) }
                    c.firNumber?.let { put("firNumber", it) }
                    c.caseType?.let { put("caseType", it) }
                    c.petitioner?.let { put("petitioner", it) }
                    c.respondent?.let { put("respondent", it) }
                    c.advocate?.let { put("advocate", it) }
                    c.actSection?.let { put("actSection", it) }
                    c.courtComplex?.let { put("courtComplex", it) }
                    c.courtHall?.let { put("courtHall", it) }
                    c.judgeName?.let { put("judgeName", it) }
                    c.nextHearingDate?.let { put("nextHearingDate", it) }
                    c.stage?.let { put("stage", it) }
                    c.notes?.let { put("notes", it) }
                }
            )
        }
        return JSONObject().apply {
            put("app", "eCourts AI")
            put("exportedCount", cases.size)
            put("cases", arr)
        }.toString(2)
    }

    // --- Best-Effort Cloud Sync for Calendar Reminders & AI Chat History ---
    // (Paired with LocalUserDataStore so offline/un-deployed rules never block the user.)

    suspend fun fetchRemindersFromCloud(userId: String): Result<List<CalendarReminder>> = runCatching {
        val uid = requireUserId(userId)
        val snap = db.collection("users").document(uid).collection("reminders").get().await()
        snap.documents.mapNotNull { doc ->
            val title = doc.getString("title")?.trim().orEmpty()
            val dateIso = doc.getString("dateIso")?.trim().orEmpty()
            if (title.isBlank() || dateIso.isBlank()) return@mapNotNull null
            CalendarReminder(
                id = doc.id,
                userId = uid,
                title = title,
                dateIso = dateIso,
                timeText = normalizeReminderTime24h(doc.getString("timeText")),
                notes = doc.getString("notes")?.takeIf { it.isNotBlank() },
                isCompleted = doc.getBoolean("isCompleted") == true,
                completedAtMillis = doc.getLong("completedAtMillis"),
                createdAtMillis = doc.getLong("createdAtMillis") ?: System.currentTimeMillis(),
                updatedAtMillis = doc.getLong("updatedAtMillis") ?: System.currentTimeMillis()
            )
        }.sortedWith(compareBy<CalendarReminder>({ it.dateIso }, { it.timeText }, { it.createdAtMillis }))
    }

    suspend fun upsertReminderInCloud(userId: String, reminder: CalendarReminder): Result<Unit> = runCatching {
        val uid = requireUserId(userId)
        val docRef = db.collection("users").document(uid).collection("reminders").document(reminder.id)
        val payload = mutableMapOf<String, Any>(
            "userId" to uid,
            "title" to reminder.title.trim().take(200),
            "dateIso" to reminder.dateIso.trim(),
            "timeText" to normalizeReminderTime24h(reminder.timeText),
            "isCompleted" to reminder.isCompleted,
            "createdAtMillis" to reminder.createdAtMillis,
            "updatedAtMillis" to reminder.updatedAtMillis
        )
        reminder.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)?.let { payload["notes"] = it }
        reminder.completedAtMillis?.let { payload["completedAtMillis"] = it }
        docRef.set(payload).await()
        return@runCatching
    }

    suspend fun deleteReminderInCloud(userId: String, reminderId: String): Result<Unit> = runCatching {
        val uid = requireUserId(userId)
        db.collection("users").document(uid).collection("reminders").document(reminderId).delete().await()
        return@runCatching
    }

    fun observeChatSessions(userId: String): Flow<List<AiChatSession>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/chatSessions"
        emitAll(
            db.collection("users").document(uid).collection("chatSessions")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        parseChatSessionDocument(doc, uid)
                    }.sortedByDescending { it.updatedAtMillis }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchChatSessionsFromCloud(userId: String): Result<List<AiChatSession>> = runCatching {
        val uid = requireUserId(userId)
        val path = "users/$uid/chatSessions"
        try {
            val snap = db.collection("users").document(uid).collection("chatSessions").get().await()
            snap.documents.mapNotNull { doc ->
                parseChatSessionDocument(doc, uid)
            }.sortedByDescending { it.updatedAtMillis }
        } catch (e: Exception) {
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(e, OperationType.LIST, path)
            }
            throw e
        }
    }

    suspend fun upsertChatSessionInCloud(userId: String, session: AiChatSession): Result<Unit> = runCatching {
        val uid = requireUserId(userId)
        val safeId = sanitizeCloudSessionId(session.id)
        val path = "users/$uid/chatSessions/$safeId"
        val docRef = db.collection("users").document(uid).collection("chatSessions").document(safeId)
        val serialized = serializeMessagesJsonSafe(session.messages)
        val safeCreatedAt = session.createdAtMillis.coerceAtLeast(1L)
        val safeUpdatedAt = maxOf(session.updatedAtMillis, safeCreatedAt)
        val basePayload = mapOf<String, Any>(
            "userId" to uid,
            "title" to session.title.trim().take(160).ifBlank { "AI Chat" },
            "preview" to session.preview.trim().take(240),
            "messagesJson" to serialized,
            "createdAtMillis" to safeCreatedAt,
            "updatedAtMillis" to safeUpdatedAt
        )
        try {
            docRef.set(basePayload).await()
        } catch (e: FirebaseFirestoreException) {
            // If an existing cloud session had a different immutable createdAtMillis, preserve it and retry once.
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                val existingCreatedAt = runCatching {
                    docRef.get().await().getLong("createdAtMillis")
                }.getOrNull()
                if (existingCreatedAt != null && existingCreatedAt > 0L && existingCreatedAt != safeCreatedAt) {
                    val repairedPayload = basePayload.toMutableMap().apply {
                        put("createdAtMillis", existingCreatedAt)
                        put("updatedAtMillis", maxOf(safeUpdatedAt, existingCreatedAt))
                    }
                    try {
                        docRef.set(repairedPayload).await()
                        return@runCatching
                    } catch (retryErr: Exception) {
                        if (auth.currentUser?.uid == uid) {
                            handleFirestoreError(retryErr, OperationType.WRITE, path)
                        }
                        throw retryErr
                    }
                }
            }
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(e, OperationType.WRITE, path)
            }
            throw e
        } catch (e: Exception) {
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(e, OperationType.WRITE, path)
            }
            throw e
        }
        return@runCatching
    }

    suspend fun deleteChatSessionInCloud(userId: String, sessionId: String): Result<Unit> = runCatching {
        val uid = requireUserId(userId)
        val safeId = sanitizeCloudSessionId(sessionId)
        val path = "users/$uid/chatSessions/$safeId"
        try {
            db.collection("users").document(uid).collection("chatSessions").document(safeId).delete().await()
        } catch (e: Exception) {
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(e, OperationType.DELETE, path)
            }
            throw e
        }
        return@runCatching
    }

    private fun parseChatSessionDocument(doc: DocumentSnapshot, uid: String): AiChatSession? {
        val id = doc.id.trim()
        if (id.isBlank()) return null
        val defaultTitle = if (isVehicleChatSessionId(id)) "eVehicle AI Chat" else "Previous AI Chat"
        val title = doc.getString("title")?.trim().orEmpty().ifBlank { defaultTitle }
        val preview = doc.getString("preview").orEmpty()
        val messagesJson = doc.getString("messagesJson").orEmpty()
        val createdAt = doc.getLong("createdAtMillis") ?: System.currentTimeMillis()
        val updatedAt = doc.getLong("updatedAtMillis") ?: createdAt
        val messages = parseSerializedMessagesJson(messagesJson, updatedAt)
        return AiChatSession(
            id = id,
            userId = uid,
            title = title,
            preview = preview,
            createdAtMillis = createdAt,
            updatedAtMillis = updatedAt,
            messages = messages
        )
    }

    // --- v4.2.0 Smart Shortcuts Cloud Sync (/users/{userId}/shortcuts/{shortcutId}) ---

    fun observeShortcuts(userId: String): Flow<List<AppShortcut>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/shortcuts"
        emitAll(
            db.collection("users").document(uid).collection("shortcuts")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        ShortcutEngine.fromFirestoreMap(doc.id, doc.data.orEmpty(), uid)
                    }.let(ShortcutEngine::normalizeSortOrder)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchShortcutsFromCloud(userId: String): Result<List<AppShortcut>> = runCatching {
        val uid = requireUserId(userId)
        val path = "users/$uid/shortcuts"
        try {
            val snap = db.collection("users").document(uid).collection("shortcuts").get().await()
            snap.documents.mapNotNull { doc ->
                ShortcutEngine.fromFirestoreMap(doc.id, doc.data.orEmpty(), uid)
            }.let(ShortcutEngine::normalizeSortOrder)
        } catch (e: Exception) {
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(e, OperationType.LIST, path)
            }
            throw e
        }
    }

    suspend fun upsertShortcutInCloud(userId: String, shortcut: AppShortcut): Result<Unit> = runCatching {
        val uid = requireUserId(userId)
        val safeId = sanitizeShortcutId(shortcut.id)
        val path = "users/$uid/shortcuts/$safeId"
        val docRef = db.collection("users").document(uid).collection("shortcuts").document(safeId)
        val payload = ShortcutEngine.toFirestoreMap(shortcut.copy(id = safeId, userId = uid), uid)
        try {
            docRef.set(payload).await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                val existingCreatedAt = runCatching {
                    docRef.get().await().getLong("createdAtMillis")
                }.getOrNull()
                if (existingCreatedAt != null && existingCreatedAt > 0L && existingCreatedAt != shortcut.createdAtMillis) {
                    val repaired = payload.toMutableMap().apply {
                        put("createdAtMillis", existingCreatedAt)
                        put("updatedAtMillis", maxOf(shortcut.updatedAtMillis, existingCreatedAt))
                    }
                    docRef.set(repaired).await()
                    return@runCatching
                }
            }
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(e, OperationType.WRITE, path)
            }
            throw e
        } catch (e: Exception) {
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(e, OperationType.WRITE, path)
            }
            throw e
        }
        return@runCatching
    }

    suspend fun syncShortcutsBatchToCloud(userId: String, shortcuts: List<AppShortcut>): Result<Int> = runCatching {
        val uid = requireUserId(userId)
        val path = "users/$uid/shortcuts"
        try {
            val normalized = ShortcutEngine.normalizeSortOrder(shortcuts)
            var synced = 0
            normalized.forEach { sc ->
                if (upsertShortcutInCloud(uid, sc).isSuccess) synced++
            }
            synced
        } catch (e: Exception) {
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(e, OperationType.WRITE, path)
            }
            throw e
        }
    }

    suspend fun deleteShortcutInCloud(userId: String, shortcutId: String): Result<Unit> = runCatching {
        val uid = requireUserId(userId)
        val safeId = sanitizeShortcutId(shortcutId)
        val path = "users/$uid/shortcuts/$safeId"
        try {
            db.collection("users").document(uid).collection("shortcuts").document(safeId).delete().await()
        } catch (e: Exception) {
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(e, OperationType.DELETE, path)
            }
            throw e
        }
        return@runCatching
    }

    companion object {
        const val VEHICLE_CHAT_ID_PREFIX = "evehicle_"
        const val MAX_CLOUD_MESSAGES_UTF8_BYTES = 185_000

        fun isVehicleChatSessionId(sessionId: String): Boolean =
            sessionId.startsWith(VEHICLE_CHAT_ID_PREFIX)

        fun sanitizeCloudSessionId(rawId: String): String {
            val cleaned = rawId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
            return cleaned.ifBlank { "chat_${System.currentTimeMillis()}" }
        }

        fun toCloudVehicleChatSessionId(rawId: String): String {
            val cleaned = sanitizeCloudSessionId(rawId)
            return if (cleaned.startsWith(VEHICLE_CHAT_ID_PREFIX)) {
                cleaned.take(120)
            } else {
                (VEHICLE_CHAT_ID_PREFIX + cleaned).take(120)
            }
        }

        internal fun serializeMessagesJsonSafe(
            messages: List<AiChatMessage>,
            maxBytes: Int = MAX_CLOUD_MESSAGES_UTF8_BYTES
        ): String {
            val capped = messages.takeLast(80).toMutableList()
            fun encode(list: List<AiChatMessage>, textLimit: Int): String {
                val arr = JSONArray()
                list.forEach { msg ->
                    val actionsArr = JSONArray()
                    msg.actions.take(12).forEach { act ->
                        actionsArr.put(
                            JSONObject().apply {
                                put("toolName", act.toolName.take(80))
                                put("label", act.label.take(120))
                                put("detail", act.detail.take(240))
                                act.targetTab?.let { put("targetTab", it.name) }
                            }
                        )
                    }
                    arr.put(
                        JSONObject().apply {
                            put("id", msg.id)
                            put("isUser", msg.isUser)
                            put("text", msg.text.take(textLimit))
                            put("isError", msg.isError)
                            put("timestampMillis", msg.timestampMillis)
                            if (actionsArr.length() > 0) {
                                put("actions", actionsArr)
                            }
                        }
                    )
                }
                return arr.toString()
            }

            var json = encode(capped, textLimit = 8_000)
            while (capped.size > 1 && json.toByteArray(Charsets.UTF_8).size > maxBytes) {
                capped.removeAt(0)
                json = encode(capped, textLimit = 8_000)
            }
            if (json.toByteArray(Charsets.UTF_8).size > maxBytes && capped.isNotEmpty()) {
                json = encode(capped, textLimit = 2_000)
            }
            if (json.toByteArray(Charsets.UTF_8).size > maxBytes && capped.isNotEmpty()) {
                json = encode(listOf(capped.last()), textLimit = 1_000)
            }
            return json
        }

        internal fun JSONObject.optCleanString(key: String): String? {
            if (!has(key) || isNull(key)) return null
            val raw = optString(key, "").trim()
            return raw.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
        }

        internal fun parseSerializedMessagesJson(raw: String, fallbackTime: Long): List<AiChatMessage> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optCleanString("id").orEmpty()
                        if (id.isBlank()) continue
                        val actionsArr = obj.optJSONArray("actions")
                        val actions = buildList {
                            if (actionsArr != null) {
                                for (aIdx in 0 until actionsArr.length()) {
                                    val aObj = actionsArr.optJSONObject(aIdx) ?: continue
                                    val targetTabRaw = aObj.optCleanString("targetTab")
                                    val targetTab = targetTabRaw?.let { rawTab ->
                                        AppTab.entries.firstOrNull { it.name == rawTab }
                                    }
                                    add(
                                        ExecutedAction(
                                            toolName = aObj.optCleanString("toolName").orEmpty(),
                                            label = aObj.optCleanString("label").orEmpty(),
                                            detail = aObj.optCleanString("detail").orEmpty(),
                                            targetTab = targetTab
                                        )
                                    )
                                }
                            }
                        }
                        add(
                            AiChatMessage(
                                id = id,
                                isUser = obj.optBoolean("isUser", false),
                                text = obj.optCleanString("text").orEmpty(),
                                actions = actions,
                                isStreaming = false,
                                isError = obj.optBoolean("isError", false),
                                timestampMillis = obj.optLong("timestampMillis", fallbackTime)
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
