package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class VanMamaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    internal val firestoreDb: FirebaseFirestore
        get() = db

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("লগইন করা নেই। আগে প্রবেশ করুন।")
        }
        return uid
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        expectedUid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- SIM User Profile ---

    fun observeUserSimProfile(userId: String): Flow<UserSimProfile?> = flow {
        if (userId.isBlank()) return@flow
        val path = "$COLLECTION_USERS/$userId"
        emitAll(
            db.collection(COLLECTION_USERS)
                .document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserSimProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    fun observeAllUsersAdmin(adminUid: String): Flow<List<UserSimProfile>> = flow {
        if (adminUid.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_USERS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserSimProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .logFirestoreErrors(adminUid, OperationType.LIST, COLLECTION_USERS)
        )
    }

    suspend fun saveUserSimProfile(
        draft: SimProfileDraft,
        isUpdate: Boolean,
        userEmail: String = ""
    ): Result<Unit> {
        var docPath = COLLECTION_USERS
        return try {
            val err = validateSimProfileDraft(draft)
            if (err != null) return Result.failure(IllegalArgumentException(err))
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_USERS).document(uid)
            docPath = docRef.path

            val normalizedPhone = normalizePhoneNumber(draft.simPhone)
            val operator = detectBangladeshiSimOperator(normalizedPhone)
            val cleanEmail = userEmail.trim().take(160)

            if (isUpdate) {
                val payload = buildMap<String, Any> {
                    put("name", draft.name.trim())
                    put("simPhone", normalizedPhone)
                    put("simOperator", operator.wireValue)
                    put("role", draft.role.wireValue)
                    put("area", draft.area.trim())
                    put("phoneType", draft.phoneType.wireValue)
                    if (cleanEmail.isNotEmpty()) put("email", cleanEmail)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(payload).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    if (cleanEmail.isNotEmpty()) put("email", cleanEmail)
                    put("name", draft.name.trim())
                    put("simPhone", normalizedPhone)
                    put("simOperator", operator.wireValue)
                    put("role", draft.role.wireValue)
                    put("area", draft.area.trim())
                    put("phoneType", draft.phoneType.wireValue)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncUserEmailIfMissing(userEmail: String) {
        val cleanEmail = userEmail.trim().take(160)
        if (cleanEmail.isEmpty()) return
        try {
            val uid = requireUserId()
            db.collection(COLLECTION_USERS).document(uid).update(
                mapOf(
                    "email" to cleanEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal background sync for legacy user profiles without saved email
        }
    }

    // --- Real-Time Observations (Aligned 1:1 with firestore.rules allow list) ---

    fun observeAvailableMamas(expectedUid: String): Flow<List<Mama>> = flow {
        if (expectedUid.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_MAMAS)
                .whereEqualTo("status", MamaStatus.AVAILABLE.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Mama::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.sortTimestamp() }
                }
                .logFirestoreErrors(expectedUid, OperationType.LIST, COLLECTION_MAMAS)
        )
    }

    fun observeMyMamas(userId: String): Flow<List<Mama>> = flow {
        if (userId.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_MAMAS)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Mama::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.sortTimestamp() }
                }
                .logFirestoreErrors(userId, OperationType.LIST, COLLECTION_MAMAS)
        )
    }

    fun observeAllMamasAdmin(adminUid: String): Flow<List<Mama>> = flow {
        if (adminUid.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_MAMAS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Mama::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.sortTimestamp() }
                }
                .logFirestoreErrors(adminUid, OperationType.LIST, COLLECTION_MAMAS)
        )
    }

    fun observeOpenTrips(expectedUid: String): Flow<List<Trip>> = flow {
        if (expectedUid.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_TRIPS)
                .whereEqualTo("status", TripStatus.OPEN.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Trip::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.sortTimestamp() }
                }
                .logFirestoreErrors(expectedUid, OperationType.LIST, COLLECTION_TRIPS)
        )
    }

    fun observeMyTrips(userId: String): Flow<List<Trip>> = flow {
        if (userId.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_TRIPS)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Trip::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.sortTimestamp() }
                }
                .logFirestoreErrors(userId, OperationType.LIST, COLLECTION_TRIPS)
        )
    }

    fun observeAcceptedTripsByMama(mamaUid: String): Flow<List<Trip>> = flow {
        if (mamaUid.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_TRIPS)
                .whereEqualTo("assignedMamaUid", mamaUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Trip::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.sortTimestamp() }
                }
                .logFirestoreErrors(mamaUid, OperationType.LIST, COLLECTION_TRIPS)
        )
    }

    fun observeAllTripsAdmin(adminUid: String): Flow<List<Trip>> = flow {
        if (adminUid.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_TRIPS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Trip::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.sortTimestamp() }
                }
                .logFirestoreErrors(adminUid, OperationType.LIST, COLLECTION_TRIPS)
        )
    }

    fun observeAdminLock(adminUid: String): Flow<AdminLockConfig?> = flow {
        if (adminUid.isBlank()) return@flow
        val path = "$COLLECTION_ADMIN_SETTINGS/$adminUid"
        emitAll(
            db.collection(COLLECTION_ADMIN_SETTINGS)
                .document(adminUid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(AdminLockConfig::class.java, ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .logFirestoreErrors(adminUid, OperationType.GET, path)
        )
    }

    // --- Private 1-on-1 Offline-Queued Trip Messenger (ZERO presence tracking!) ---

    fun observeTripMessages(
        trip: Trip,
        viewerUid: String,
        isAdmin: Boolean
    ): Flow<List<ChatMessageItem>> = flow {
        if (viewerUid.isBlank() || trip.id.isBlank()) return@flow
        val path = "$COLLECTION_TRIPS/${trip.id}/$SUBCOLLECTION_MESSAGES"
        val colRef = db.collection(COLLECTION_TRIPS)
            .document(trip.id)
            .collection(SUBCOLLECTION_MESSAGES)

        // Strict query alignment matching allow list without DB lookups
        val query = when {
            trip.userId == viewerUid -> colRef.whereEqualTo("customerUid", viewerUid)
            trip.assignedMamaUid == viewerUid -> colRef.whereEqualTo("mamaUid", viewerUid)
            isAdmin -> colRef
            else -> return@flow
        }

        emitAll(
            query.snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val msg = doc.toObject(TripMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                        msg?.let {
                            ChatMessageItem(
                                message = it,
                                pendingLocalSync = doc.metadata.hasPendingWrites()
                            )
                        }
                    }.sortedBy { it.message.sortTimestamp() }
                }
                .logFirestoreErrors(viewerUid, OperationType.LIST, path)
        )
    }

    /**
     * Queues immediately into local Firestore cache even when offline; syncs automatically when back online.
     * Writes ZERO online/offline or last-seen metadata.
     */
    suspend fun sendTripMessage(
        trip: Trip,
        senderName: String,
        senderRole: String,
        rawText: String
    ): Result<Unit> {
        val text = rawText.trim()
        val path = "$COLLECTION_TRIPS/${trip.id}/$SUBCOLLECTION_MESSAGES"
        return try {
            if (text.isEmpty()) return Result.failure(IllegalArgumentException("ফাঁকা মেসেজ পাঠানো যাবে না।"))
            if (text.length > 500) return Result.failure(IllegalArgumentException("মেসেজ ৫০০ অক্ষরের মধ্যে লিখুন।"))
            if (trip.id.isBlank() || trip.assignedMamaUid.isBlank()) {
                return Result.failure(IllegalArgumentException("টিপ এক্সেপ্ট হলে তবেই চ্যাট চালু হবে।"))
            }
            val uid = requireUserId()
            val safeName = senderName.trim().ifEmpty { "ব্যবহারকারী" }.take(60)
            val docRef = db.collection(COLLECTION_TRIPS)
                .document(trip.id)
                .collection(SUBCOLLECTION_MESSAGES)
                .document()

            val payload = mapOf(
                "tripId" to trip.id,
                "senderUid" to uid,
                "senderName" to safeName,
                "senderRole" to senderRole,
                "customerUid" to trip.userId,
                "mamaUid" to trip.assignedMamaUid,
                "text" to text,
                "createdAt" to FieldValue.serverTimestamp()
            )
            // Fire into Firestore persistent queue; don't block forever when offline
            docRef.set(payload)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Separate Direct 1-on-1 Customer <-> Driver Conversations (Offline-Ready, Zero Presence) ---

    fun observeMyDirectConversations(userId: String): Flow<List<DirectConversation>> = flow {
        if (userId.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_CONVERSATIONS)
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DirectConversation::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.sortTimestamp() }
                }
                .logFirestoreErrors(userId, OperationType.LIST, COLLECTION_CONVERSATIONS)
        )
    }

    fun observeDirectMessages(
        conversationId: String,
        viewerUid: String,
        isAdmin: Boolean
    ): Flow<List<DirectMessageItem>> = flow {
        if (viewerUid.isBlank() || conversationId.isBlank()) return@flow
        val path = "$COLLECTION_CONVERSATIONS/$conversationId/$SUBCOLLECTION_MESSAGES"
        val colRef = db.collection(COLLECTION_CONVERSATIONS)
            .document(conversationId)
            .collection(SUBCOLLECTION_MESSAGES)

        val query = if (isAdmin) {
            colRef
        } else {
            colRef.whereArrayContains("participantIds", viewerUid)
        }

        emitAll(
            query.snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val msg = doc.toObject(DirectMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                        msg?.let {
                            DirectMessageItem(
                                message = it,
                                pendingLocalSync = doc.metadata.hasPendingWrites()
                            )
                        }
                    }.sortedBy { it.message.sortTimestamp() }
                }
                .logFirestoreErrors(viewerUid, OperationType.LIST, path)
        )
    }

    /**
     * Atomically creates or updates the parent 1-on-1 conversation alongside the new message.
     * Fires into Firestore persistent queue so messages work immediately even while offline.
     */
    fun sendDirectMessage(
        conversation: DirectConversation,
        existsInCloud: Boolean,
        senderName: String,
        senderRole: String,
        rawText: String
    ): Result<Unit> {
        val text = rawText.trim()
        val convId = conversation.id.ifBlank {
            buildDirectConversationId(conversation.customerUid, conversation.driverUid)
        }
        val path = "$COLLECTION_CONVERSATIONS/$convId/$SUBCOLLECTION_MESSAGES"
        return try {
            if (text.isEmpty()) return Result.failure(IllegalArgumentException("ফাঁকা মেসেজ পাঠানো যাবে না।"))
            if (text.length > 500) return Result.failure(IllegalArgumentException("মেসেজ ৫০০ অক্ষরের মধ্যে লিখুন।"))
            val uid = requireUserId()
            val participants = conversation.participantIds
                .ifEmpty { listOf(conversation.customerUid, conversation.driverUid) }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()
            if (participants.isEmpty()) {
                return Result.failure(IllegalArgumentException("চ্যাটের ব্যবহারকারী খুঁজে পাওয়া যায়নি।"))
            }

            val safeSenderName = senderName.trim().ifEmpty { "ব্যবহারকারী" }.take(60)
            val safeCustomerPhone = normalizePhoneNumber(conversation.customerPhone).let {
                if (isValidNormalizedPhone(it)) it else ""
            }
            val safeDriverPhone = normalizePhoneNumber(conversation.driverPhone).let {
                if (isValidNormalizedPhone(it)) it else ""
            }

            val convRef = db.collection(COLLECTION_CONVERSATIONS).document(convId)
            val msgRef = convRef.collection(SUBCOLLECTION_MESSAGES).document()
            val batch = db.batch()

            if (existsInCloud) {
                batch.update(
                    convRef,
                    mapOf(
                        "customerName" to conversation.customerName.trim().ifEmpty { "কাস্টমার" }.take(60),
                        "customerPhone" to safeCustomerPhone,
                        "driverName" to conversation.driverName.trim().ifEmpty { "ড্রাইভার" }.take(60),
                        "driverPhone" to safeDriverPhone,
                        "topic" to conversation.topic.trim().take(100),
                        "lastMessageText" to text,
                        "lastSenderName" to safeSenderName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    convRef,
                    mapOf(
                        "participantIds" to participants,
                        "customerUid" to conversation.customerUid,
                        "driverUid" to conversation.driverUid,
                        "customerName" to conversation.customerName.trim().ifEmpty { "কাস্টমার" }.take(60),
                        "customerPhone" to safeCustomerPhone,
                        "driverName" to conversation.driverName.trim().ifEmpty { "ড্রাইভার" }.take(60),
                        "driverPhone" to safeDriverPhone,
                        "topic" to conversation.topic.trim().take(100),
                        "lastMessageText" to text,
                        "lastSenderName" to safeSenderName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                msgRef,
                mapOf(
                    "conversationId" to convId,
                    "senderUid" to uid,
                    "senderName" to safeSenderName,
                    "senderRole" to senderRole,
                    "participantIds" to participants,
                    "text" to text,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            // Non-blocking commit so offline writes queue seamlessly inside persistent cache
            batch.commit()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin-Managed Support / Helpline Service Numbers ---

    fun observeActiveSupportContacts(expectedUid: String): Flow<List<SupportContact>> = flow {
        if (expectedUid.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_SUPPORT_CONTACTS)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SupportContact::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<SupportContact> { it.displayOrder }.thenByDescending { it.sortTimestamp() })
                }
                .logFirestoreErrors(expectedUid, OperationType.LIST, COLLECTION_SUPPORT_CONTACTS)
        )
    }

    fun observeAllSupportContactsAdmin(adminUid: String): Flow<List<SupportContact>> = flow {
        if (adminUid.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_SUPPORT_CONTACTS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SupportContact::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<SupportContact> { it.displayOrder }.thenByDescending { it.sortTimestamp() })
                }
                .logFirestoreErrors(adminUid, OperationType.LIST, COLLECTION_SUPPORT_CONTACTS)
        )
    }

    suspend fun createSupportContact(draft: SupportContactDraft): Result<Unit> {
        var docPath = COLLECTION_SUPPORT_CONTACTS
        return try {
            val err = validateSupportContactDraft(draft)
            if (err != null) return Result.failure(IllegalArgumentException(err))
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_SUPPORT_CONTACTS).document()
            docPath = docRef.path
            val trimmedNote = draft.note.trim().takeIf { it.isNotEmpty() }
            val payload: Map<String, Any> = buildMap {
                put("userId", uid)
                put("title", draft.title.trim())
                put("phone", normalizePhoneNumber(draft.phone))
                put("category", draft.category.wireValue)
                put("serviceHours", draft.serviceHours.trim())
                if (trimmedNote != null) put("note", trimmedNote)
                put("active", draft.active)
                put("displayOrder", draft.displayOrder)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSupportContact(contactId: String, draft: SupportContactDraft): Result<Unit> {
        val docPath = "$COLLECTION_SUPPORT_CONTACTS/$contactId"
        return try {
            require(contactId.isNotBlank()) { "সাপোর্ট আইডি পাওয়া যায়নি।" }
            val err = validateSupportContactDraft(draft)
            if (err != null) return Result.failure(IllegalArgumentException(err))
            requireUserId()
            db.collection(COLLECTION_SUPPORT_CONTACTS).document(contactId).update(
                mapOf(
                    "title" to draft.title.trim(),
                    "phone" to normalizePhoneNumber(draft.phone),
                    "category" to draft.category.wireValue,
                    "serviceHours" to draft.serviceHours.trim(),
                    "note" to draft.note.trim(),
                    "active" to draft.active,
                    "displayOrder" to draft.displayOrder,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSupportContactActive(contactId: String, active: Boolean): Result<Unit> {
        val docPath = "$COLLECTION_SUPPORT_CONTACTS/$contactId"
        return try {
            require(contactId.isNotBlank()) { "সাপোর্ট আইডি পাওয়া যায়নি।" }
            requireUserId()
            db.collection(COLLECTION_SUPPORT_CONTACTS).document(contactId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSupportContact(contactId: String): Result<Unit> {
        val docPath = "$COLLECTION_SUPPORT_CONTACTS/$contactId"
        return try {
            require(contactId.isNotBlank()) { "সাপোর্ট আইডি পাওয়া যায়নি।" }
            requireUserId()
            db.collection(COLLECTION_SUPPORT_CONTACTS).document(contactId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Mama CRUD Mutations ---

    suspend fun createMama(draft: MamaDraft): Result<Unit> {
        var docPath = COLLECTION_MAMAS
        return try {
            val validationError = validateMamaDraft(draft)
            if (validationError != null) {
                return Result.failure(IllegalArgumentException(validationError))
            }
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_MAMAS).document()
            docPath = docRef.path

            val trimmedNote = draft.note.trim().takeIf { it.isNotEmpty() }
            val payload: Map<String, Any> = buildMap {
                put("userId", uid)
                put("name", draft.name.trim())
                put("phone", normalizePhoneNumber(draft.phone))
                put("area", draft.area.trim())
                put("location", draft.location.trim())
                put("vanType", draft.vanType.wireValue)
                put("phoneType", draft.phoneType.wireValue)
                put("status", draft.status.wireValue)
                put("registeredByAdmin", draft.registeredByAdmin)
                if (trimmedNote != null) put("note", trimmedNote)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMama(
        mamaId: String,
        draft: MamaDraft,
        allowAdminFlagChange: Boolean = false
    ): Result<Unit> {
        val docPath = "$COLLECTION_MAMAS/$mamaId"
        return try {
            require(mamaId.isNotBlank()) { "মামা আইডি পাওয়া যায়নি।" }
            val validationError = validateMamaDraft(draft)
            if (validationError != null) {
                return Result.failure(IllegalArgumentException(validationError))
            }
            requireUserId()

            val updates: Map<String, Any> = buildMap {
                put("name", draft.name.trim())
                put("phone", normalizePhoneNumber(draft.phone))
                put("area", draft.area.trim())
                put("location", draft.location.trim())
                put("vanType", draft.vanType.wireValue)
                put("phoneType", draft.phoneType.wireValue)
                put("status", draft.status.wireValue)
                put("note", draft.note.trim())
                if (allowAdminFlagChange) {
                    put("registeredByAdmin", draft.registeredByAdmin)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection(COLLECTION_MAMAS).document(mamaId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleMamaStatus(mamaId: String, newStatus: MamaStatus): Result<Unit> {
        val docPath = "$COLLECTION_MAMAS/$mamaId"
        return try {
            require(mamaId.isNotBlank()) { "মামা আইডি পাওয়া যায়নি।" }
            requireUserId()
            db.collection(COLLECTION_MAMAS).document(mamaId).update(
                mapOf(
                    "status" to newStatus.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMama(mamaId: String): Result<Unit> {
        val docPath = "$COLLECTION_MAMAS/$mamaId"
        return try {
            require(mamaId.isNotBlank()) { "মামা আইডি পাওয়া যায়নি।" }
            requireUserId()
            db.collection(COLLECTION_MAMAS).document(mamaId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Trip CRUD & Accept Mutations ---

    suspend fun createTrip(draft: TripDraft, asAdmin: Boolean = false): Result<Unit> {
        var docPath = COLLECTION_TRIPS
        return try {
            val validationError = validateTripDraft(draft)
            if (validationError != null) {
                return Result.failure(IllegalArgumentException(validationError))
            }
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_TRIPS).document()
            docPath = docRef.path

            val initialStatus = if (asAdmin) TripStatus.OPEN.wireValue else TripStatus.PENDING_APPROVAL.wireValue
            val trimmedNote = draft.cargoNote.trim().takeIf { it.isNotEmpty() }
            val payload: Map<String, Any> = buildMap {
                put("userId", uid)
                put("customerName", draft.customerName.trim())
                put("customerPhone", normalizePhoneNumber(draft.customerPhone))
                put("area", draft.area.trim())
                put("pickupLocation", draft.pickupLocation.trim())
                put("dropLocation", draft.dropLocation.trim())
                put("pickupOption", draft.pickupOption.wireValue)
                put("dropOption", draft.dropOption.wireValue)
                if (draft.pickupLat != null && draft.pickupLng != null) {
                    put("pickupLat", draft.pickupLat)
                    put("pickupLng", draft.pickupLng)
                }
                put("cargoType", draft.cargoType.trim())
                if (trimmedNote != null) put("cargoNote", trimmedNote)
                put("fareBdt", draft.fareBdt)
                put("fareType", draft.fareType.wireValue)
                put("status", initialStatus)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTripDetails(
        tripId: String,
        draft: TripDraft,
        asAdmin: Boolean = false
    ): Result<Unit> {
        val docPath = "$COLLECTION_TRIPS/$tripId"
        return try {
            require(tripId.isNotBlank()) { "টিপ আইডি পাওয়া যায়নি।" }
            val validationError = validateTripDraft(draft)
            if (validationError != null) {
                return Result.failure(IllegalArgumentException(validationError))
            }
            requireUserId()

            val updates: Map<String, Any> = buildMap {
                put("customerName", draft.customerName.trim())
                put("customerPhone", normalizePhoneNumber(draft.customerPhone))
                put("area", draft.area.trim())
                put("pickupLocation", draft.pickupLocation.trim())
                put("dropLocation", draft.dropLocation.trim())
                put("pickupOption", draft.pickupOption.wireValue)
                put("dropOption", draft.dropOption.wireValue)
                if (draft.pickupLat != null && draft.pickupLng != null) {
                    put("pickupLat", draft.pickupLat)
                    put("pickupLng", draft.pickupLng)
                }
                put("cargoType", draft.cargoType.trim())
                put("cargoNote", draft.cargoNote.trim())
                put("fareBdt", draft.fareBdt)
                put("fareType", draft.fareType.wireValue)
                if (asAdmin) {
                    put("status", draft.status.wireValue)
                    put("assignedMamaName", draft.assignedMamaName.trim())
                    put("assignedMamaPhone", normalizePhoneNumber(draft.assignedMamaPhone))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection(COLLECTION_TRIPS).document(tripId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun acceptTrip(
        trip: Trip,
        mamaName: String,
        mamaPhone: String,
        mamaArea: String = ""
    ): Result<Unit> {
        val docPath = "$COLLECTION_TRIPS/${trip.id}"
        return try {
            require(trip.id.isNotBlank()) { "টিপ আইডি পাওয়া যায়নি।" }
            val uid = requireUserId()
            val cleanName = mamaName.trim()
            val cleanPhone = normalizePhoneNumber(mamaPhone)
            if (cleanName.length < 2) {
                return Result.failure(IllegalArgumentException("আপনার নাম কমপক্ষে ২ অক্ষরের দিন।"))
            }
            if (!isValidNormalizedPhone(cleanPhone)) {
                return Result.failure(IllegalArgumentException("সঠিক সিম নাম্বার দিন।"))
            }
            val agreedFare = trip.fareBdt.coerceIn(20L, 500_000L)
            val tripRef = db.collection(COLLECTION_TRIPS).document(trip.id)
            val dealRef = db.collection(COLLECTION_DRIVER_DEALS).document(trip.id)
            val dealExists = checkDealDocumentExists(db, trip.id)

            val batch = db.batch()
            batch.update(
                tripRef,
                mapOf(
                    "status" to TripStatus.ASSIGNED.wireValue,
                    "assignedMamaUid" to uid,
                    "assignedMamaName" to cleanName.take(60),
                    "assignedMamaPhone" to cleanPhone,
                    "fareBdt" to agreedFare,
                    "agreedFareBdt" to agreedFare,
                    "acceptedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val safeArea = mamaArea.trim().ifEmpty { trip.area.trim() }.take(60)
            if (dealExists) {
                batch.update(
                    dealRef,
                    mapOf(
                        "driverUid" to uid,
                        "driverName" to cleanName.take(60),
                        "driverArea" to safeArea,
                        "customerUid" to trip.userId,
                        "agreedFareBdt" to agreedFare,
                        "originalFareBdt" to agreedFare,
                        "status" to "active",
                        "dayKey" to currentDayKey(),
                        "monthKey" to currentMonthKey(),
                        "yearKey" to currentYearKey(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    dealRef,
                    mapOf(
                        "tripId" to trip.id,
                        "driverUid" to uid,
                        "driverName" to cleanName.take(60),
                        "driverArea" to safeArea,
                        "customerUid" to trip.userId,
                        "agreedFareBdt" to agreedFare,
                        "originalFareBdt" to agreedFare,
                        "status" to "active",
                        "dayKey" to currentDayKey(),
                        "monthKey" to currentMonthKey(),
                        "yearKey" to currentYearKey(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun releaseAcceptedTrip(tripId: String): Result<Unit> {
        val docPath = "$COLLECTION_TRIPS/$tripId"
        return try {
            require(tripId.isNotBlank()) { "টিপ আইডি পাওয়া যায়নি।" }
            requireUserId()
            val tripRef = db.collection(COLLECTION_TRIPS).document(tripId)
            val dealRef = db.collection(COLLECTION_DRIVER_DEALS).document(tripId)
            val dealActiveOrCompleted = checkParticipantDealUpdatable(db, tripId)

            val batch = db.batch()
            batch.update(
                tripRef,
                mapOf(
                    "status" to TripStatus.OPEN.wireValue,
                    "assignedMamaUid" to "",
                    "assignedMamaName" to "",
                    "assignedMamaPhone" to "",
                    "agreedFareBdt" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (dealActiveOrCompleted) {
                batch.update(
                    dealRef,
                    mapOf(
                        "status" to "cancelled",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTripStatus(
        tripId: String,
        newStatus: TripStatus,
        assignedMamaName: String? = null,
        assignedMamaPhone: String? = null
    ): Result<Unit> {
        val docPath = "$COLLECTION_TRIPS/$tripId"
        return try {
            require(tripId.isNotBlank()) { "টিপ আইডি পাওয়া যায়নি।" }
            requireUserId()
            val normalizedMamaPhone = assignedMamaPhone?.let { normalizePhoneNumber(it) }
            if (!normalizedMamaPhone.isNullOrEmpty() && !isValidNormalizedPhone(normalizedMamaPhone)) {
                return Result.failure(IllegalArgumentException("নির্ধারিত মামার মোবাইল নাম্বার সঠিক নয়।"))
            }
            val updates: Map<String, Any> = buildMap {
                put("status", newStatus.wireValue)
                if (newStatus == TripStatus.COMPLETED) {
                    put("completedAt", FieldValue.serverTimestamp())
                }
                if (assignedMamaName != null) put("assignedMamaName", assignedMamaName.trim())
                if (normalizedMamaPhone != null) put("assignedMamaPhone", normalizedMamaPhone)
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val dealTargetStatus = when (newStatus) {
                TripStatus.COMPLETED -> "completed"
                TripStatus.CANCELLED, TripStatus.REJECTED -> "cancelled"
                else -> null
            }
            val tripRef = db.collection(COLLECTION_TRIPS).document(tripId)
            val shouldUpdateDeal = dealTargetStatus != null && checkParticipantDealUpdatable(db, tripId)

            if (shouldUpdateDeal && dealTargetStatus != null) {
                val dealRef = db.collection(COLLECTION_DRIVER_DEALS).document(tripId)
                val batch = db.batch()
                batch.update(tripRef, updates)
                batch.update(
                    dealRef,
                    mapOf(
                        "status" to dealTargetStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else {
                tripRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTrip(tripId: String): Result<Unit> {
        val docPath = "$COLLECTION_TRIPS/$tripId"
        return try {
            require(tripId.isNotBlank()) { "টিপ আইডি পাওয়া যায়নি।" }
            requireUserId()
            db.collection(COLLECTION_TRIPS).document(tripId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin Panel Salted SHA-256 Passcode ---

    suspend fun saveAdminPin(rawPin: String, isUpdate: Boolean): Result<Unit> {
        var docPath = COLLECTION_ADMIN_SETTINGS
        return try {
            val trimmed = rawPin.trim()
            if (trimmed.length < 4) {
                return Result.failure(IllegalArgumentException("পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে।"))
            }
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_ADMIN_SETTINGS).document(uid)
            docPath = docRef.path
            val salt = generateHexSalt()
            val hash = hashPinWithSalt(trimmed, salt)

            if (isUpdate) {
                docRef.update(
                    mapOf(
                        "pinHash" to hash,
                        "pinSalt" to salt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "pinHash" to hash,
                        "pinSalt" to salt,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isUpdate) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
