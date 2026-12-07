package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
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
                .limit(200)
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
                .limit(200)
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
            val col = db.collection("users").document(uid).collection("cases")
            validIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id -> batch.delete(col.document(id)) }
                batch.commit().await()
            }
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
                prefs.customizationJson?.takeIf { it.isNotBlank() }?.take(24000)?.let {
                    updates["customizationJson"] = it
                }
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
                    "customizationJson" to prefs.customizationJson?.takeIf { it.isNotBlank() }?.take(24000),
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
                val caseNumber = obj.optString("caseNumber").trim()
                val title = obj.optString("title").trim()
                if (caseNumber.isBlank() || title.isBlank()) continue
                val savedCase = SavedCase(
                    userId = uid,
                    caseNumber = caseNumber,
                    title = title,
                    courtTier = parseCourtTier(obj.optString("courtTier")).name,
                    state = obj.optString("state", "Delhi").ifBlank { "Delhi" },
                    district = obj.optString("district", "Central").ifBlank { "Central" },
                    status = parseCaseStatus(obj.optString("status")).name,
                    cnrNumber = obj.optString("cnrNumber").takeIf { it.isNotBlank() },
                    filingNumber = obj.optString("filingNumber").takeIf { it.isNotBlank() },
                    firNumber = obj.optString("firNumber").takeIf { it.isNotBlank() },
                    caseType = obj.optString("caseType").takeIf { it.isNotBlank() },
                    petitioner = obj.optString("petitioner").takeIf { it.isNotBlank() },
                    respondent = obj.optString("respondent").takeIf { it.isNotBlank() },
                    advocate = obj.optString("advocate").takeIf { it.isNotBlank() },
                    actSection = obj.optString("actSection").takeIf { it.isNotBlank() },
                    courtComplex = obj.optString("courtComplex").takeIf { it.isNotBlank() },
                    courtHall = obj.optString("courtHall").takeIf { it.isNotBlank() },
                    judgeName = obj.optString("judgeName").takeIf { it.isNotBlank() },
                    nextHearingDate = obj.optString("nextHearingDate").takeIf { it.isNotBlank() },
                    stage = obj.optString("stage").takeIf { it.isNotBlank() },
                    notes = obj.optString("notes").takeIf { it.isNotBlank() }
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

    private fun sanitizeFirestoreDocId(rawId: String): String =
        rawId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(128).ifBlank {
            java.util.UUID.randomUUID().toString().replace("-", "").take(24)
        }

    suspend fun fetchRemindersFromCloud(userId: String): Result<List<CalendarReminder>> = runCatching {
        val uid = requireUserId(userId)
        val snap = db.collection("users").document(uid).collection("reminders").limit(200).get().await()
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
        val cleanId = sanitizeFirestoreDocId(reminder.id)
        val normalizedDate = parseFlexibleIndianDateToIso(reminder.dateIso)
            ?: java.time.LocalDate.now().toString()
        val docRef = db.collection("users").document(uid).collection("reminders").document(cleanId)
        val payload = mutableMapOf<String, Any>(
            "userId" to uid,
            "title" to reminder.title.trim().take(200).ifBlank { "Reminder" },
            "dateIso" to normalizedDate,
            "timeText" to normalizeReminderTime24h(reminder.timeText),
            "isCompleted" to reminder.isCompleted,
            "createdAtMillis" to reminder.createdAtMillis,
            "updatedAtMillis" to reminder.updatedAtMillis
        )
        reminder.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)?.let { payload["notes"] = it }
        reminder.completedAtMillis?.let { payload["completedAtMillis"] = it }
        docRef.set(payload).await()
        Unit
    }

    suspend fun deleteReminderInCloud(userId: String, reminderId: String): Result<Unit> = runCatching {
        val uid = requireUserId(userId)
        val cleanId = sanitizeFirestoreDocId(reminderId)
        db.collection("users").document(uid).collection("reminders").document(cleanId).delete().await()
        Unit
    }

    suspend fun fetchChatSessionsFromCloud(userId: String): Result<List<AiChatSession>> =
        fetchChatSessionsFromCollection(userId, "chatSessions", "Previous AI Chat")

    suspend fun upsertChatSessionInCloud(userId: String, session: AiChatSession): Result<Unit> =
        upsertChatSessionInCollection(userId, "chatSessions", session, "AI Chat")

    suspend fun deleteChatSessionInCloud(userId: String, sessionId: String): Result<Unit> =
        deleteChatSessionInCollection(userId, "chatSessions", sessionId)

    suspend fun fetchVehicleChatSessionsFromCloud(userId: String): Result<List<AiChatSession>> =
        fetchChatSessionsFromCollection(userId, "vehicleChatSessions", "Previous eVehicle AI Chat")

    suspend fun upsertVehicleChatSessionInCloud(userId: String, session: AiChatSession): Result<Unit> =
        upsertChatSessionInCollection(userId, "vehicleChatSessions", session, "eVehicle AI Chat")

    suspend fun deleteVehicleChatSessionInCloud(userId: String, sessionId: String): Result<Unit> =
        deleteChatSessionInCollection(userId, "vehicleChatSessions", sessionId)

    private suspend fun fetchChatSessionsFromCollection(
        userId: String,
        collectionName: String,
        defaultTitle: String
    ): Result<List<AiChatSession>> = runCatching {
        val uid = requireUserId(userId)
        val snap = db.collection("users").document(uid).collection(collectionName).limit(100).get().await()
        snap.documents.mapNotNull { doc ->
            val title = doc.getString("title")?.trim().orEmpty().ifBlank { defaultTitle }
            val preview = doc.getString("preview").orEmpty()
            val messagesJson = doc.getString("messagesJson").orEmpty()
            val createdAt = doc.getLong("createdAtMillis") ?: System.currentTimeMillis()
            val updatedAt = doc.getLong("updatedAtMillis") ?: createdAt
            val messages = parseSerializedMessagesJson(messagesJson, updatedAt)
            AiChatSession(
                id = doc.id,
                userId = uid,
                title = title,
                preview = preview,
                createdAtMillis = createdAt,
                updatedAtMillis = updatedAt,
                messages = messages
            )
        }.sortedByDescending { it.updatedAtMillis }
    }

    private suspend fun upsertChatSessionInCollection(
        userId: String,
        collectionName: String,
        session: AiChatSession,
        defaultTitle: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId(userId)
        val cleanId = sanitizeFirestoreDocId(session.id)
        val docRef = db.collection("users").document(uid).collection(collectionName).document(cleanId)
        val serialized = serializeMessagesJson(session.messages, maxChars = 190_000)
        val payload = mapOf<String, Any>(
            "userId" to uid,
            "title" to session.title.trim().take(160).ifBlank { defaultTitle },
            "preview" to session.preview.trim().take(240),
            "messagesJson" to serialized,
            "createdAtMillis" to session.createdAtMillis,
            "updatedAtMillis" to session.updatedAtMillis
        )
        docRef.set(payload).await()
        Unit
    }

    private suspend fun deleteChatSessionInCollection(
        userId: String,
        collectionName: String,
        sessionId: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId(userId)
        val cleanId = sanitizeFirestoreDocId(sessionId)
        db.collection("users").document(uid).collection(collectionName).document(cleanId).delete().await()
        Unit
    }

    private fun serializeMessagesJson(messages: List<AiChatMessage>, maxChars: Int = 190_000): String {
        var window = messages.takeLast(60)
        while (window.isNotEmpty()) {
            val arr = JSONArray()
            window.forEach { msg ->
                arr.put(
                    JSONObject().apply {
                        put("id", msg.id)
                        put("isUser", msg.isUser)
                        put("text", msg.text.take(6_000))
                        put("isError", msg.isError)
                        put("timestampMillis", msg.timestampMillis)
                    }
                )
            }
            val encoded = arr.toString()
            if (encoded.length <= maxChars) return encoded
            // Drop oldest messages cleanly so JSON always remains 100% valid
            window = if (window.size > 4) window.drop(2) else window.drop(1)
        }
        return "[]"
    }

    private fun parseSerializedMessagesJson(raw: String, fallbackTime: Long): List<AiChatMessage> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    if (id.isBlank()) continue
                    add(
                        AiChatMessage(
                            id = id,
                            isUser = obj.optBoolean("isUser", false),
                            text = obj.optString("text"),
                            isStreaming = false,
                            isError = obj.optBoolean("isError", false),
                            timestampMillis = obj.optLong("timestampMillis", fallbackTime)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    // --- My Garage Vehicles Cloud Sync (/users/{userId}/vehicles/{vehicleId}) ---

    suspend fun fetchGarageVehiclesFromCloud(userId: String): Result<List<GarageVehicle>> {
        val path = "users/$userId/vehicles"
        return try {
            val uid = requireUserId(userId)
            val snap = db.collection("users").document(uid).collection("vehicles").limit(50).get().await()
            val list = snap.documents.mapNotNull { doc ->
                val regNo = normalizeIndianPlate(doc.getString("registrationNumber").orEmpty())
                val brand = doc.getString("brandModel")?.trim().orEmpty()
                if (regNo.length < 4 || brand.isBlank()) return@mapNotNull null
                val created = doc.getLong("createdAtMillis") ?: System.currentTimeMillis()
                val updated = doc.getLong("updatedAtMillis") ?: created
                GarageVehicle(
                    id = doc.id,
                    userId = uid,
                    registrationNumber = regNo,
                    vehicleType = parseVehicleType(doc.getString("vehicleType")),
                    brandModel = brand,
                    ownerName = doc.getString("ownerName")?.takeIf { it.isNotBlank() },
                    fuelType = doc.getString("fuelType")?.takeIf { it.isNotBlank() },
                    rtoCode = doc.getString("rtoCode")?.takeIf { it.isNotBlank() },
                    rtoOfficeName = doc.getString("rtoOfficeName")?.takeIf { it.isNotBlank() },
                    registrationDate = doc.getString("registrationDate")?.takeIf { it.isNotBlank() },
                    fitnessValidUpto = doc.getString("fitnessValidUpto")?.takeIf { it.isNotBlank() },
                    insuranceExpiryDate = doc.getString("insuranceExpiryDate")?.takeIf { it.isNotBlank() },
                    insuranceProvider = doc.getString("insuranceProvider")?.takeIf { it.isNotBlank() },
                    insurancePolicyType = doc.getString("insurancePolicyType")?.let { parseInsurancePolicyType(it) },
                    insurancePolicyNumber = doc.getString("insurancePolicyNumber")?.takeIf { it.isNotBlank() },
                    puccValidUpto = doc.getString("puccValidUpto")?.takeIf { it.isNotBlank() },
                    puccCertificateNo = doc.getString("puccCertificateNo")?.takeIf { it.isNotBlank() },
                    challanStatus = parseChallanStatus(doc.getString("challanStatus")),
                    lastChallanCheckedDate = doc.getString("lastChallanCheckedDate")?.takeIf { it.isNotBlank() },
                    pendingChallanCount = (doc.getLong("pendingChallanCount") ?: 0L).toInt().coerceIn(0, 999),
                    fastagBank = doc.getString("fastagBank")?.takeIf { it.isNotBlank() },
                    fastagBalanceNote = doc.getString("fastagBalanceNote")?.takeIf { it.isNotBlank() },
                    odometerKm = doc.getLong("odometerKm")?.toInt(),
                    notes = doc.getString("notes")?.takeIf { it.isNotBlank() },
                    documentEntries = parseVehicleDocuments(doc.getString("documentEntriesJson")),
                    createdAtMillis = created,
                    updatedAtMillis = updated
                )
            }.sortedByDescending { it.updatedAtMillis }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun upsertGarageVehicleInCloud(userId: String, vehicle: GarageVehicle): Result<Unit> {
        val cleanId = vehicle.id.replace(Regex("[^a-zA-Z0-9_-]"), "").take(64).ifBlank {
            java.util.UUID.randomUUID().toString().replace("-", "").take(24)
        }
        val docPath = "users/$userId/vehicles/$cleanId"
        return try {
            val uid = requireUserId(userId)
            val normReg = normalizeIndianPlate(vehicle.registrationNumber)
            require(normReg.length in 4..16 && Regex("^[A-Z0-9]{4,16}$").matches(normReg)) {
                "Registration number must be 4-16 alphanumeric characters."
            }
            fun cleanIso(raw: String?): String? =
                parseFlexibleIndianDateToIso(raw)

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "registrationNumber" to normReg,
                "vehicleType" to vehicle.vehicleType.name,
                "brandModel" to vehicle.brandModel.trim().ifBlank { normReg }.take(120),
                "challanStatus" to vehicle.challanStatus.name,
                "pendingChallanCount" to vehicle.pendingChallanCount.coerceIn(0, 999),
                "createdAtMillis" to vehicle.createdAtMillis,
                "updatedAtMillis" to vehicle.updatedAtMillis
            )
            vehicle.ownerName?.trim()?.takeIf { it.isNotBlank() }?.take(120)?.let { payload["ownerName"] = it }
            vehicle.fuelType?.trim()?.takeIf { it.isNotBlank() }?.take(40)?.let { payload["fuelType"] = it }
            vehicle.rtoCode?.trim()?.takeIf { it.isNotBlank() }?.take(12)?.let { payload["rtoCode"] = it }
            vehicle.rtoOfficeName?.trim()?.takeIf { it.isNotBlank() }?.take(140)?.let { payload["rtoOfficeName"] = it }
            cleanIso(vehicle.registrationDate)?.let { payload["registrationDate"] = it }
            cleanIso(vehicle.fitnessValidUpto)?.let { payload["fitnessValidUpto"] = it }
            cleanIso(vehicle.insuranceExpiryDate)?.let { payload["insuranceExpiryDate"] = it }
            vehicle.insuranceProvider?.trim()?.takeIf { it.isNotBlank() }?.take(100)?.let { payload["insuranceProvider"] = it }
            vehicle.insurancePolicyType?.let { payload["insurancePolicyType"] = it.name }
            vehicle.insurancePolicyNumber?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { payload["insurancePolicyNumber"] = it }
            cleanIso(vehicle.puccValidUpto)?.let { payload["puccValidUpto"] = it }
            vehicle.puccCertificateNo?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { payload["puccCertificateNo"] = it }
            cleanIso(vehicle.lastChallanCheckedDate)?.let { payload["lastChallanCheckedDate"] = it }
            vehicle.fastagBank?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { payload["fastagBank"] = it }
            vehicle.fastagBalanceNote?.trim()?.takeIf { it.isNotBlank() }?.take(120)?.let { payload["fastagBalanceNote"] = it }
            vehicle.odometerKm?.coerceIn(0, 9_999_999)?.let { payload["odometerKm"] = it }
            vehicle.notes?.trim()?.takeIf { it.isNotBlank() }?.take(2000)?.let { payload["notes"] = it }
            var docsToSerialize = vehicle.documentEntries
            var docsJson = serializeVehicleDocuments(docsToSerialize)
            while (docsJson.length > 15_800 && docsToSerialize.size > 1) {
                docsToSerialize = docsToSerialize.dropLast(1)
                docsJson = serializeVehicleDocuments(docsToSerialize)
            }
            if (docsJson.isNotBlank() && docsJson.length <= 16_000) {
                payload["documentEntriesJson"] = docsJson
            }

            db.collection("users").document(uid).collection("vehicles").document(cleanId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteGarageVehicleInCloud(userId: String, vehicleId: String): Result<Unit> {
        val cleanId = vehicleId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(64)
        if (cleanId.isBlank()) return Result.success(Unit)
        val docPath = "users/$userId/vehicles/$cleanId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("vehicles").document(cleanId)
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
}
