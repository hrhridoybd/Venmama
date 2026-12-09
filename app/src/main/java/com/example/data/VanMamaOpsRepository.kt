package com.example.data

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

/**
 * Checks whether `/driver_deals/{tripId}` already exists.
 * If another driver previously released the trip (`status == 'cancelled'`), `get` returns
 * PERMISSION_DENIED to a new driver, which safely indicates the document exists and should be
 * updated via the re-assignment rule rather than created.
 */
internal suspend fun checkDealDocumentExists(db: FirebaseFirestore, tripId: String): Boolean {
    return try {
        db.collection(COLLECTION_DRIVER_DEALS).document(tripId).get().await().exists()
    } catch (e: FirebaseFirestoreException) {
        e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
    } catch (_: Exception) {
        false
    }
}

internal suspend fun checkParticipantDealUpdatable(db: FirebaseFirestore, tripId: String): Boolean {
    return try {
        val snap = db.collection(COLLECTION_DRIVER_DEALS).document(tripId).get().await()
        snap.exists() && snap.getString("status") != "cancelled"
    } catch (_: Exception) {
        false
    }
}

/**
 * Modular repository for Driver NID KYC verification, Trip fare bidding & counter-offers,
 * Admin trip moderation, Zero-PII Driver Deal earnings & leaderboard, Live Support Chat
 * directly with Admin, and Admin Direct-Chat oversight.
 */
class VanMamaOpsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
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

    // --- Driver NID Card & Photo KYC Verification ---

    fun observeMyVerification(userId: String): Flow<DriverVerification?> = flow {
        if (userId.isBlank()) return@flow
        val path = "$COLLECTION_DRIVER_VERIFICATIONS/$userId"
        emitAll(
            db.collection(COLLECTION_DRIVER_VERIFICATIONS)
                .document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(DriverVerification::class.java, ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    fun observeAllVerificationsAdmin(adminUid: String): Flow<List<DriverVerification>> = flow {
        if (adminUid.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_DRIVER_VERIFICATIONS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DriverVerification::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<DriverVerification> {
                                when (it.statusEnum()) {
                                    VerificationStatus.PENDING -> 0
                                    VerificationStatus.SUSPENDED -> 1
                                    VerificationStatus.REJECTED -> 2
                                    VerificationStatus.APPROVED -> 3
                                }
                            }.thenByDescending { it.sortTimestamp() }
                        )
                }
                .logFirestoreErrors(adminUid, OperationType.LIST, COLLECTION_DRIVER_VERIFICATIONS)
        )
    }

    suspend fun submitDriverVerification(
        draft: DriverVerificationDraft,
        isResubmit: Boolean
    ): Result<Unit> {
        var docPath = COLLECTION_DRIVER_VERIFICATIONS
        return try {
            val err = validateDriverVerificationDraft(draft)
            if (err != null) return Result.failure(IllegalArgumentException(err))
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_DRIVER_VERIFICATIONS).document(uid)
            docPath = docRef.path

            val cleanNid = normalizeNidNumber(draft.nidNumber)
            val cleanPhone = normalizePhoneNumber(draft.simPhone)

            if (isResubmit) {
                docRef.update(
                    mapOf(
                        "driverName" to draft.driverName.trim(),
                        "simPhone" to cleanPhone,
                        "area" to draft.area.trim(),
                        "vanType" to draft.vanType.wireValue,
                        "nidNumber" to cleanNid,
                        "profilePhotoBase64" to draft.profilePhotoBase64,
                        "nidFrontBase64" to draft.nidFrontBase64,
                        "nidBackBase64" to draft.nidBackBase64,
                        "status" to VerificationStatus.PENDING.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload: Map<String, Any> = buildMap {
                    put("userId", uid)
                    put("driverName", draft.driverName.trim())
                    put("simPhone", cleanPhone)
                    put("area", draft.area.trim())
                    put("vanType", draft.vanType.wireValue)
                    put("nidNumber", cleanNid)
                    put("profilePhotoBase64", draft.profilePhotoBase64)
                    put("nidFrontBase64", draft.nidFrontBase64)
                    if (draft.nidBackBase64.isNotBlank()) {
                        put("nidBackBase64", draft.nidBackBase64)
                    }
                    put("status", VerificationStatus.PENDING.wireValue)
                    put("adminNote", "")
                    put("submittedAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isResubmit) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reviewDriverVerification(
        driverUid: String,
        newStatus: VerificationStatus,
        adminNote: String = ""
    ): Result<Unit> {
        val docPath = "$COLLECTION_DRIVER_VERIFICATIONS/$driverUid"
        return try {
            require(driverUid.isNotBlank()) { "ড্রাইভার আইডি পাওয়া যায়নি।" }
            requireUserId()
            db.collection(COLLECTION_DRIVER_VERIFICATIONS).document(driverUid).update(
                mapOf(
                    "status" to newStatus.wireValue,
                    "adminNote" to adminNote.trim().take(200),
                    "reviewedAt" to FieldValue.serverTimestamp(),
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

    // --- Admin Trip Post Moderation (Approve / Reject) ---

    suspend fun moderateTrip(
        tripId: String,
        approve: Boolean,
        adminNote: String = ""
    ): Result<Unit> {
        val docPath = "$COLLECTION_TRIPS/$tripId"
        return try {
            require(tripId.isNotBlank()) { "টিপ আইডি পাওয়া যায়নি।" }
            requireUserId()
            val targetStatus = if (approve) TripStatus.OPEN.wireValue else TripStatus.REJECTED.wireValue
            db.collection(COLLECTION_TRIPS).document(tripId).update(
                mapOf(
                    "status" to targetStatus,
                    "adminNote" to adminNote.trim().take(200),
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

    // --- Trip Fare Bidding & Counter-Offer Negotiation ---

    fun observeTripBids(
        trip: Trip,
        viewerUid: String,
        isAdmin: Boolean
    ): Flow<List<TripBid>> = flow {
        if (viewerUid.isBlank() || trip.id.isBlank()) return@flow
        val path = "$COLLECTION_TRIPS/${trip.id}/$SUBCOLLECTION_BIDS"
        val colRef = db.collection(COLLECTION_TRIPS)
            .document(trip.id)
            .collection(SUBCOLLECTION_BIDS)

        val query = when {
            isAdmin -> colRef
            trip.userId == viewerUid -> colRef.whereEqualTo("customerUid", viewerUid)
            else -> colRef.whereEqualTo("driverUid", viewerUid)
        }

        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TripBid::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<TripBid> {
                                when (it.statusEnum()) {
                                    BidStatus.ACCEPTED -> 0
                                    BidStatus.COUNTERED -> 1
                                    BidStatus.PENDING -> 2
                                    BidStatus.REJECTED -> 3
                                    BidStatus.WITHDRAWN -> 4
                                }
                            }.thenBy { it.currentProposedFareBdt() }
                        )
                }
                .logFirestoreErrors(viewerUid, OperationType.LIST, path)
        )
    }

    suspend fun submitOrUpdateBid(
        trip: Trip,
        draft: TripBidDraft,
        existsAlready: Boolean
    ): Result<Unit> {
        var docPath = "$COLLECTION_TRIPS/${trip.id}/$SUBCOLLECTION_BIDS"
        return try {
            val uid = requireUserId()
            val cleanName = draft.driverName.trim()
            val cleanPhone = normalizePhoneNumber(draft.driverPhone)
            val cleanArea = draft.driverArea.trim().ifEmpty { trip.area.trim() }.take(60)
            if (cleanName.length < 2) return Result.failure(IllegalArgumentException("আপনার নাম কমপক্ষে ২ অক্ষরের দিন।"))
            if (!isValidNormalizedPhone(cleanPhone)) return Result.failure(IllegalArgumentException("সঠিক সিম নাম্বার দিন।"))
            if (draft.offerFareBdt < 20L || draft.offerFareBdt > 500_000L) {
                return Result.failure(IllegalArgumentException("সঠিক ভাড়া দিন (৳২০ - ৳৫,০০,০০০)।"))
            }
            val bidRef = db.collection(COLLECTION_TRIPS)
                .document(trip.id)
                .collection(SUBCOLLECTION_BIDS)
                .document(uid)
            docPath = bidRef.path

            if (existsAlready) {
                bidRef.update(
                    mapOf(
                        "driverName" to cleanName.take(60),
                        "driverPhone" to cleanPhone,
                        "driverArea" to cleanArea.ifEmpty { "ঢাকা" },
                        "vanType" to draft.vanType.wireValue,
                        "offerFareBdt" to draft.offerFareBdt,
                        "note" to draft.note.trim().take(200),
                        "status" to BidStatus.PENDING.wireValue,
                        "lastOfferBy" to "driver",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload: Map<String, Any> = buildMap {
                    put("tripId", trip.id)
                    put("customerUid", trip.userId)
                    put("driverUid", uid)
                    put("driverName", cleanName.take(60))
                    put("driverPhone", cleanPhone)
                    put("driverArea", cleanArea.ifEmpty { "ঢাকা" })
                    put("vanType", draft.vanType.wireValue)
                    put("offerFareBdt", draft.offerFareBdt)
                    if (draft.note.isNotBlank()) put("note", draft.note.trim().take(200))
                    put("status", BidStatus.PENDING.wireValue)
                    put("lastOfferBy", "driver")
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                bidRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existsAlready) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun withdrawBid(tripId: String): Result<Unit> {
        val uid = requireUserId()
        val docPath = "$COLLECTION_TRIPS/$tripId/$SUBCOLLECTION_BIDS/$uid"
        return try {
            db.collection(COLLECTION_TRIPS)
                .document(tripId)
                .collection(SUBCOLLECTION_BIDS)
                .document(uid)
                .update(
                    mapOf(
                        "status" to BidStatus.WITHDRAWN.wireValue,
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

    suspend fun counterBid(
        tripId: String,
        driverUid: String,
        counterFareBdt: Long,
        note: String = ""
    ): Result<Unit> {
        val docPath = "$COLLECTION_TRIPS/$tripId/$SUBCOLLECTION_BIDS/$driverUid"
        return try {
            requireUserId()
            if (counterFareBdt < 20L || counterFareBdt > 500_000L) {
                return Result.failure(IllegalArgumentException("সঠিক পাল্টা ভাড়া দিন (৳২০ - ৳৫,০০,০০০)।"))
            }
            db.collection(COLLECTION_TRIPS)
                .document(tripId)
                .collection(SUBCOLLECTION_BIDS)
                .document(driverUid)
                .update(
                    mapOf(
                        "counterFareBdt" to counterFareBdt,
                        "note" to note.trim().take(200),
                        "status" to BidStatus.COUNTERED.wireValue,
                        "lastOfferBy" to "customer",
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

    suspend fun rejectBid(tripId: String, driverUid: String): Result<Unit> {
        val docPath = "$COLLECTION_TRIPS/$tripId/$SUBCOLLECTION_BIDS/$driverUid"
        return try {
            requireUserId()
            db.collection(COLLECTION_TRIPS)
                .document(tripId)
                .collection(SUBCOLLECTION_BIDS)
                .document(driverUid)
                .update(
                    mapOf(
                        "status" to BidStatus.REJECTED.wireValue,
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

    /**
     * Atomically accepts a driver's bid as the Customer:
     * 1. Marks bid as `accepted`
     * 2. Assigns trip with `fareBdt = agreedFare` and `agreedFareBdt = agreedFare`
     * 3. Writes verified `/driver_deals/{tripId}` for daily/monthly/yearly leaderboard
     */
    suspend fun acceptBidAsCustomer(trip: Trip, bid: TripBid): Result<Unit> {
        val docPath = "$COLLECTION_TRIPS/${trip.id}"
        return try {
            requireUserId()
            val agreedFare = bid.currentProposedFareBdt().coerceIn(20L, 500_000L)
            val originalFare = trip.fareBdt.coerceIn(20L, 500_000L)
            val tripRef = db.collection(COLLECTION_TRIPS).document(trip.id)
            val bidRef = tripRef.collection(SUBCOLLECTION_BIDS).document(bid.driverUid)
            val dealRef = db.collection(COLLECTION_DRIVER_DEALS).document(trip.id)
            val dealExists = checkDealDocumentExists(db, trip.id)

            val batch = db.batch()
            batch.update(
                bidRef,
                mapOf(
                    "status" to BidStatus.ACCEPTED.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                tripRef,
                mapOf(
                    "status" to TripStatus.ASSIGNED.wireValue,
                    "assignedMamaUid" to bid.driverUid,
                    "assignedMamaName" to bid.driverName.trim().take(60),
                    "assignedMamaPhone" to normalizePhoneNumber(bid.driverPhone),
                    "fareBdt" to agreedFare,
                    "agreedFareBdt" to agreedFare,
                    "acceptedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            writeDealToBatch(
                batch = batch,
                dealRef = dealRef,
                dealExists = dealExists,
                tripId = trip.id,
                driverUid = bid.driverUid,
                driverName = bid.driverName.trim().take(60),
                driverArea = bid.driverArea.trim().ifEmpty { trip.area.trim() }.take(60),
                customerUid = trip.userId,
                agreedFare = agreedFare,
                originalFare = originalFare
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomically accepts a Customer's counter-offer as the verified Driver.
     */
    suspend fun acceptCounterBidAsDriver(trip: Trip, bid: TripBid): Result<Unit> {
        val docPath = "$COLLECTION_TRIPS/${trip.id}"
        return try {
            val uid = requireUserId()
            val counterFare = bid.counterFareBdt
                ?: return Result.failure(IllegalArgumentException("পাল্টা ভাড়া পাওয়া যায়নি।"))
            val agreedFare = counterFare.coerceIn(20L, 500_000L)
            val originalFare = trip.fareBdt.coerceIn(20L, 500_000L)
            val tripRef = db.collection(COLLECTION_TRIPS).document(trip.id)
            val bidRef = tripRef.collection(SUBCOLLECTION_BIDS).document(uid)
            val dealRef = db.collection(COLLECTION_DRIVER_DEALS).document(trip.id)
            val dealExists = checkDealDocumentExists(db, trip.id)

            val batch = db.batch()
            batch.update(
                bidRef,
                mapOf(
                    "status" to BidStatus.ACCEPTED.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                tripRef,
                mapOf(
                    "status" to TripStatus.ASSIGNED.wireValue,
                    "assignedMamaUid" to uid,
                    "assignedMamaName" to bid.driverName.trim().take(60),
                    "assignedMamaPhone" to normalizePhoneNumber(bid.driverPhone),
                    "fareBdt" to agreedFare,
                    "agreedFareBdt" to agreedFare,
                    "acceptedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            writeDealToBatch(
                batch = batch,
                dealRef = dealRef,
                dealExists = dealExists,
                tripId = trip.id,
                driverUid = uid,
                driverName = bid.driverName.trim().take(60),
                driverArea = bid.driverArea.trim().ifEmpty { trip.area.trim() }.take(60),
                customerUid = trip.userId,
                agreedFare = agreedFare,
                originalFare = originalFare
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun writeDealToBatch(
        batch: com.google.firebase.firestore.WriteBatch,
        dealRef: com.google.firebase.firestore.DocumentReference,
        dealExists: Boolean,
        tripId: String,
        driverUid: String,
        driverName: String,
        driverArea: String,
        customerUid: String,
        agreedFare: Long,
        originalFare: Long
    ) {
        if (dealExists) {
            batch.update(
                dealRef,
                mapOf(
                    "driverUid" to driverUid,
                    "driverName" to driverName.ifEmpty { "ড্রাইভার" },
                    "driverArea" to driverArea,
                    "customerUid" to customerUid,
                    "agreedFareBdt" to agreedFare,
                    "originalFareBdt" to originalFare,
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
                    "tripId" to tripId,
                    "driverUid" to driverUid,
                    "driverName" to driverName.ifEmpty { "ড্রাইভার" },
                    "driverArea" to driverArea,
                    "customerUid" to customerUid,
                    "agreedFareBdt" to agreedFare,
                    "originalFareBdt" to originalFare,
                    "status" to "active",
                    "dayKey" to currentDayKey(),
                    "monthKey" to currentMonthKey(),
                    "yearKey" to currentYearKey(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    // --- Driver Earnings & Daily / Monthly / Yearly Leaderboard ---

    fun observeActiveAndCompletedDeals(expectedUid: String): Flow<List<DriverDeal>> = flow {
        if (expectedUid.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_DRIVER_DEALS)
                .whereIn("status", listOf("active", "completed"))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DriverDeal::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.sortTimestamp() }
                }
                .logFirestoreErrors(expectedUid, OperationType.LIST, COLLECTION_DRIVER_DEALS)
        )
    }

    // --- Live 1-on-1 Support Chat Directly With Admin ---

    fun observeMySupportChat(userId: String): Flow<SupportChat?> = flow {
        if (userId.isBlank()) return@flow
        val path = "$COLLECTION_SUPPORT_CHATS/$userId"
        emitAll(
            db.collection(COLLECTION_SUPPORT_CHATS)
                .document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(SupportChat::class.java, ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    fun observeAllSupportChatsAdmin(adminUid: String): Flow<List<SupportChat>> = flow {
        if (adminUid.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_SUPPORT_CHATS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SupportChat::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.sortTimestamp() }
                }
                .logFirestoreErrors(adminUid, OperationType.LIST, COLLECTION_SUPPORT_CHATS)
        )
    }

    fun observeSupportMessages(
        chatUserId: String,
        viewerUid: String,
        isAdmin: Boolean
    ): Flow<List<SupportChatMessageItem>> = flow {
        if (viewerUid.isBlank() || chatUserId.isBlank()) return@flow
        val path = "$COLLECTION_SUPPORT_CHATS/$chatUserId/$SUBCOLLECTION_MESSAGES"
        val colRef = db.collection(COLLECTION_SUPPORT_CHATS)
            .document(chatUserId)
            .collection(SUBCOLLECTION_MESSAGES)

        val query = if (isAdmin) colRef else colRef.whereEqualTo("chatUserId", viewerUid)

        emitAll(
            query.snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val msg = doc.toObject(SupportChatMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                        msg?.let {
                            SupportChatMessageItem(
                                message = it,
                                pendingLocalSync = doc.metadata.hasPendingWrites()
                            )
                        }
                    }.sortedBy { it.message.sortTimestamp() }
                }
                .logFirestoreErrors(viewerUid, OperationType.LIST, path)
        )
    }

    fun sendSupportMessage(
        chat: SupportChat,
        existsInCloud: Boolean,
        senderName: String,
        senderRole: String,
        rawText: String
    ): Result<Unit> {
        val text = rawText.trim()
        val chatUserId = chat.userId.ifBlank { chat.id }
        val path = "$COLLECTION_SUPPORT_CHATS/$chatUserId/$SUBCOLLECTION_MESSAGES"
        return try {
            if (text.isEmpty()) return Result.failure(IllegalArgumentException("ফাঁকা মেসেজ পাঠানো যাবে না।"))
            if (text.length > 500) return Result.failure(IllegalArgumentException("মেসেজ ৫০০ অক্ষরের মধ্যে লিখুন।"))
            if (chatUserId.isBlank()) return Result.failure(IllegalArgumentException("সাপোর্ট চ্যাট আইডি পাওয়া যায়নি।"))
            val uid = requireUserId()
            val safeSenderName = senderName.trim().ifEmpty { "ব্যবহারকারী" }.take(60)
            val safeUserName = chat.userName.trim().ifEmpty { "ব্যবহারকারী" }.take(60)
            val safeUserPhone = normalizePhoneNumber(chat.userPhone).let {
                if (isValidNormalizedPhone(it)) it else ""
            }
            val safeUserRole = if (chat.userRole in listOf("customer", "mama", "admin")) chat.userRole else "customer"
            val safeSenderRole = if (senderRole in listOf("customer", "mama", "admin")) senderRole else "customer"

            val chatRef = db.collection(COLLECTION_SUPPORT_CHATS).document(chatUserId)
            val msgRef = chatRef.collection(SUBCOLLECTION_MESSAGES).document()
            val batch = db.batch()

            if (existsInCloud) {
                batch.update(
                    chatRef,
                    mapOf(
                        "userName" to safeUserName,
                        "userPhone" to safeUserPhone,
                        "userRole" to safeUserRole,
                        "lastMessageText" to text,
                        "lastSenderRole" to safeSenderRole,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    chatRef,
                    mapOf(
                        "userId" to chatUserId,
                        "userName" to safeUserName,
                        "userPhone" to safeUserPhone,
                        "userRole" to safeUserRole,
                        "lastMessageText" to text,
                        "lastSenderRole" to safeSenderRole,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                msgRef,
                mapOf(
                    "chatUserId" to chatUserId,
                    "senderUid" to uid,
                    "senderName" to safeSenderName,
                    "senderRole" to safeSenderRole,
                    "text" to text,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Oversight: All Customer <-> Driver Direct Conversations ---

    fun observeAllDirectConversationsAdmin(adminUid: String): Flow<List<DirectConversation>> = flow {
        if (adminUid.isBlank()) return@flow
        emitAll(
            db.collection(COLLECTION_CONVERSATIONS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DirectConversation::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.sortTimestamp() }
                }
                .logFirestoreErrors(adminUid, OperationType.LIST, COLLECTION_CONVERSATIONS)
        )
    }
}
