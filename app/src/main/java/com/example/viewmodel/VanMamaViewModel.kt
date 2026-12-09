package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminLockConfig
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.ChatMessageItem
import com.example.data.DirectConversation
import com.example.data.DirectMessageItem
import com.example.data.DriverDeal
import com.example.data.DriverEarningsSummary
import com.example.data.DriverVerification
import com.example.data.DriverVerificationDraft
import com.example.data.EarningsPeriod
import com.example.data.LeaderboardEntry
import com.example.data.Mama
import com.example.data.MamaDraft
import com.example.data.MamaStatus
import com.example.data.SimProfileDraft
import com.example.data.SupportChat
import com.example.data.SupportChatMessageItem
import com.example.data.SupportContact
import com.example.data.SupportContactDraft
import com.example.data.Trip
import com.example.data.TripBid
import com.example.data.TripBidDraft
import com.example.data.TripDraft
import com.example.data.TripStatus
import com.example.data.UiState
import com.example.data.UserSimProfile
import com.example.data.VanMamaOpsRepository
import com.example.data.VanMamaRepository
import com.example.data.VerificationStatus
import com.example.data.buildDirectConversationId
import com.example.data.currentDayKey
import com.example.data.currentMonthKey
import com.example.data.currentYearKey
import com.example.data.friendlyFirestoreErrorBn
import com.example.data.matchesSecretAdminPasscode
import com.example.data.verifyPinConstantTime
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VanMamaViewModel(
    private val repository: VanMamaRepository,
    val currentUserId: String,
    val currentUserEmail: String?,
    val isEmailVerified: Boolean,
    val currentDisplayName: String
) : ViewModel() {

    private val opsRepository: VanMamaOpsRepository = VanMamaOpsRepository(repository.firestoreDb)

    val isAdminAccount: Boolean =
        isEmailVerified && currentUserEmail.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = false)

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _adminUnlocked = MutableStateFlow(false)
    val adminUnlocked: StateFlow<Boolean> = _adminUnlocked.asStateFlow()

    private val _activeChatTrip = MutableStateFlow<Trip?>(null)
    val activeChatTrip: StateFlow<Trip?> = _activeChatTrip.asStateFlow()

    private val _activeDirectConversation = MutableStateFlow<DirectConversation?>(null)
    val activeDirectConversation: StateFlow<DirectConversation?> = _activeDirectConversation.asStateFlow()

    private val _activeSupportChat = MutableStateFlow<SupportChat?>(null)
    val activeSupportChat: StateFlow<SupportChat?> = _activeSupportChat.asStateFlow()

    private val _activeBidsTrip = MutableStateFlow<Trip?>(null)
    val activeBidsTrip: StateFlow<Trip?> = _activeBidsTrip.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    // --- SIM Number Registration Profile ---

    val userSimProfile: StateFlow<UiState<UserSimProfile?>> =
        repository.observeUserSimProfile(currentUserId)
            .asUiStateFlow("userSimProfile")

    // --- Marketplace & User-Scoped Streams ---

    val availableMamas: StateFlow<UiState<List<Mama>>> =
        repository.observeAvailableMamas(currentUserId)
            .asUiStateFlow("availableMamas")

    val myMamas: StateFlow<UiState<List<Mama>>> =
        repository.observeMyMamas(currentUserId)
            .asUiStateFlow("myMamas")

    val openTrips: StateFlow<UiState<List<Trip>>> =
        repository.observeOpenTrips(currentUserId)
            .asUiStateFlow("openTrips")

    val myTrips: StateFlow<UiState<List<Trip>>> =
        repository.observeMyTrips(currentUserId)
            .asUiStateFlow("myTrips")

    val acceptedTrips: StateFlow<UiState<List<Trip>>> =
        repository.observeAcceptedTripsByMama(currentUserId)
            .asUiStateFlow("acceptedTrips")

    /**
     * Combined list of all trips where the current user can chat privately 1-on-1
     * (either as the customer who posted it or the mama who accepted it).
     */
    val chatThreads: StateFlow<List<Trip>> = combine(myTrips, acceptedTrips) { mine, accepted ->
        val mineList = (mine as? UiState.Success)?.data.orEmpty().filter { it.hasAssignedChat() }
        val acceptedList = (accepted as? UiState.Success)?.data.orEmpty().filter { it.hasAssignedChat() }
        (mineList + acceptedList)
            .distinctBy { it.id }
            .sortedByDescending { it.updatedAt ?: it.sortTimestamp() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val activeChatMessages: StateFlow<UiState<List<ChatMessageItem>>> =
        _activeChatTrip.flatMapLatest { trip ->
            if (trip == null || !trip.hasAssignedChat()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeTripMessages(trip, currentUserId, isAdminAccount)
                    .map<List<ChatMessageItem>, UiState<List<ChatMessageItem>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing chat messages", rootError)
                        emit(UiState.Error(friendlyFirestoreErrorBn(rootError)))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // --- Separate Direct 1-on-1 Customer <-> Driver Chats ---

    val directConversations: StateFlow<List<DirectConversation>> =
        repository.observeMyDirectConversations(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing direct conversations", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val totalChatCount: StateFlow<Int> = combine(chatThreads, directConversations) { trips, directs ->
        trips.size + directs.size
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = 0
    )

    val activeDirectMessages: StateFlow<UiState<List<DirectMessageItem>>> =
        _activeDirectConversation.flatMapLatest { conv ->
            if (conv == null || conv.id.isBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeDirectMessages(conv.id, currentUserId, isAdminAccount)
                    .map<List<DirectMessageItem>, UiState<List<DirectMessageItem>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing direct messages", rootError)
                        emit(UiState.Error(friendlyFirestoreErrorBn(rootError)))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // --- Admin-Managed Support / Helpline Contacts ---

    val activeSupportContacts: StateFlow<UiState<List<SupportContact>>> =
        repository.observeActiveSupportContacts(currentUserId)
            .asUiStateFlow("activeSupportContacts")

    // --- Admin-Only Streams (only subscribed when isAdminAccount == true) ---

    val adminLockConfig: StateFlow<UiState<AdminLockConfig?>> =
        if (isAdminAccount) {
            repository.observeAdminLock(currentUserId).asUiStateFlow("adminLockConfig")
        } else {
            flowOf<UiState<AdminLockConfig?>>(UiState.Success(null)).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(null)
            )
        }

    val allMamasAdmin: StateFlow<UiState<List<Mama>>> =
        if (isAdminAccount) {
            repository.observeAllMamasAdmin(currentUserId).asUiStateFlow("allMamasAdmin")
        } else {
            flowOf<UiState<List<Mama>>>(UiState.Success(emptyList())).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(emptyList())
            )
        }

    val allTripsAdmin: StateFlow<UiState<List<Trip>>> =
        if (isAdminAccount) {
            repository.observeAllTripsAdmin(currentUserId).asUiStateFlow("allTripsAdmin")
        } else {
            flowOf<UiState<List<Trip>>>(UiState.Success(emptyList())).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(emptyList())
            )
        }

    val allUsersAdmin: StateFlow<UiState<List<UserSimProfile>>> =
        if (isAdminAccount) {
            repository.observeAllUsersAdmin(currentUserId).asUiStateFlow("allUsersAdmin")
        } else {
            flowOf<UiState<List<UserSimProfile>>>(UiState.Success(emptyList())).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(emptyList())
            )
        }

    val allSupportContactsAdmin: StateFlow<UiState<List<SupportContact>>> =
        if (isAdminAccount) {
            repository.observeAllSupportContactsAdmin(currentUserId).asUiStateFlow("allSupportContactsAdmin")
        } else {
            flowOf<UiState<List<SupportContact>>>(UiState.Success(emptyList())).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(emptyList())
            )
        }

    // --- Driver NID Verification (KYC) ---

    val myDriverVerification: StateFlow<UiState<DriverVerification?>> =
        opsRepository.observeMyVerification(currentUserId)
            .asUiStateFlow("myDriverVerification")

    val isDriverApproved: StateFlow<Boolean> = myDriverVerification.map { state ->
        if (isAdminAccount) true
        else (state as? UiState.Success)?.data?.statusEnum() == VerificationStatus.APPROVED
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = isAdminAccount
    )

    val allDriverVerificationsAdmin: StateFlow<UiState<List<DriverVerification>>> =
        if (isAdminAccount) {
            opsRepository.observeAllVerificationsAdmin(currentUserId)
                .asUiStateFlow("allDriverVerificationsAdmin")
        } else {
            flowOf<UiState<List<DriverVerification>>>(UiState.Success(emptyList())).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(emptyList())
            )
        }

    // --- Trip Bidding & Counter-Offer Negotiation ---

    val activeTripBids: StateFlow<UiState<List<TripBid>>> =
        _activeBidsTrip.flatMapLatest { trip ->
            if (trip == null || trip.id.isBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                opsRepository.observeTripBids(trip, currentUserId, isAdminAccount)
                    .map<List<TripBid>, UiState<List<TripBid>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing trip bids", firestoreError ?: error)
                        emit(UiState.Error(friendlyFirestoreErrorBn(firestoreError ?: error)))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    // --- Zero-PII Agreed Deal Ledger (Daily / Monthly / Yearly Earnings & Leaderboard) ---

    val activeAndCompletedDeals: StateFlow<UiState<List<DriverDeal>>> =
        opsRepository.observeActiveAndCompletedDeals(currentUserId)
            .asUiStateFlow("activeAndCompletedDeals")

    // --- Live Support Chat (1-on-1 Directly with Verified Admin) ---

    val mySupportChat: StateFlow<SupportChat?> =
        opsRepository.observeMySupportChat(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing my support chat", firestoreError ?: error)
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null
            )

    val allSupportChatsAdmin: StateFlow<UiState<List<SupportChat>>> =
        if (isAdminAccount) {
            opsRepository.observeAllSupportChatsAdmin(currentUserId)
                .asUiStateFlow("allSupportChatsAdmin")
        } else {
            flowOf<UiState<List<SupportChat>>>(UiState.Success(emptyList())).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(emptyList())
            )
        }

    val activeSupportMessages: StateFlow<UiState<List<SupportChatMessageItem>>> =
        _activeSupportChat.flatMapLatest { chat ->
            val targetUid = chat?.userId?.ifBlank { chat.id }.orEmpty()
            if (targetUid.isBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                opsRepository.observeSupportMessages(targetUid, currentUserId, isAdminAccount)
                    .map<List<SupportChatMessageItem>, UiState<List<SupportChatMessageItem>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing support messages", firestoreError ?: error)
                        emit(UiState.Error(friendlyFirestoreErrorBn(firestoreError ?: error)))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // --- Admin Oversight: All Customer <-> Driver Direct Conversations ---

    val allDirectConversationsAdmin: StateFlow<UiState<List<DirectConversation>>> =
        if (isAdminAccount) {
            opsRepository.observeAllDirectConversationsAdmin(currentUserId)
                .asUiStateFlow("allDirectConversationsAdmin")
        } else {
            flowOf<UiState<List<DirectConversation>>>(UiState.Success(emptyList())).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(emptyList())
            )
        }

    private fun <T> Flow<T>.asUiStateFlow(streamName: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $streamName", rootError)
                emit(UiState.Error(friendlyFirestoreErrorBn(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun postMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun currentSimProfileOrNull(): UserSimProfile? =
        (userSimProfile.value as? UiState.Success)?.data

    // --- SIM Registration Actions ---

    fun saveSimProfile(
        draft: SimProfileDraft,
        isUpdate: Boolean,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        runMutation(successMessage, onSuccess) {
            repository.saveUserSimProfile(
                draft = draft,
                isUpdate = isUpdate,
                userEmail = currentUserEmail.orEmpty()
            )
        }
    }

    fun syncUserEmailIfMissing() {
        val email = currentUserEmail?.trim().orEmpty()
        if (email.isEmpty()) return
        viewModelScope.launch {
            repository.syncUserEmailIfMissing(email)
        }
    }

    // --- Trip Actions ---

    fun createTrip(
        draft: TripDraft,
        successMessage: String,
        asAdmin: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        runMutation(successMessage, onSuccess) {
            repository.createTrip(draft, asAdmin = asAdmin && isAdminAccount)
        }
    }

    fun moderateTrip(
        tripId: String,
        approve: Boolean,
        adminNote: String = "",
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!isAdminAccount) return
        runMutation(successMessage, onSuccess) {
            opsRepository.moderateTrip(tripId, approve = approve, adminNote = adminNote)
        }
    }

    fun updateTrip(
        tripId: String,
        draft: TripDraft,
        asAdmin: Boolean,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        runMutation(successMessage, onSuccess) {
            repository.updateTripDetails(tripId, draft, asAdmin = asAdmin && isAdminAccount)
        }
    }

    fun acceptTrip(
        trip: Trip,
        mamaName: String,
        mamaPhone: String,
        successMessage: String,
        onSuccess: (Trip) -> Unit = {}
    ) {
        val agreedFare = trip.fareBdt.coerceIn(20L, 500_000L)
        val area = currentSimProfileOrNull()?.area.orEmpty().ifBlank { trip.area }
        val updatedTrip = trip.copy(
            status = TripStatus.ASSIGNED.wireValue,
            assignedMamaUid = currentUserId,
            assignedMamaName = mamaName.trim(),
            assignedMamaPhone = mamaPhone.trim(),
            fareBdt = agreedFare,
            agreedFareBdt = agreedFare
        )
        runMutation(successMessage, onSuccess = { onSuccess(updatedTrip) }) {
            repository.acceptTrip(trip, mamaName, mamaPhone, area)
        }
    }

    fun releaseAcceptedTrip(tripId: String, successMessage: String) {
        runMutation(successMessage) {
            repository.releaseAcceptedTrip(tripId)
        }
    }

    fun updateTripStatus(
        tripId: String,
        newStatus: TripStatus,
        successMessage: String,
        assignedMamaName: String? = null,
        assignedMamaPhone: String? = null
    ) {
        runMutation(successMessage) {
            repository.updateTripStatus(tripId, newStatus, assignedMamaName, assignedMamaPhone)
        }
    }

    fun deleteTrip(tripId: String, successMessage: String) {
        runMutation(successMessage) {
            repository.deleteTrip(tripId)
        }
    }

    // --- Mama Actions ---

    fun registerMama(draft: MamaDraft, successMessage: String, onSuccess: () -> Unit = {}) {
        val safeDraft = if (isAdminAccount) draft else draft.copy(registeredByAdmin = false)
        runMutation(successMessage, onSuccess) {
            repository.createMama(safeDraft)
        }
    }

    fun updateMama(
        mamaId: String,
        draft: MamaDraft,
        asAdmin: Boolean,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        runMutation(successMessage, onSuccess) {
            repository.updateMama(mamaId, draft, allowAdminFlagChange = asAdmin && isAdminAccount)
        }
    }

    fun toggleMamaStatus(mamaId: String, newStatus: MamaStatus, successMessage: String) {
        runMutation(successMessage) {
            repository.toggleMamaStatus(mamaId, newStatus)
        }
    }

    fun deleteMama(mamaId: String, successMessage: String) {
        runMutation(successMessage) {
            repository.deleteMama(mamaId)
        }
    }

    // --- Private Offline-Ready Messenger ---

    fun openChatForTrip(trip: Trip) {
        _activeDirectConversation.value = null
        _activeSupportChat.value = null
        _activeChatTrip.value = trip
    }

    fun closeChat() {
        _activeChatTrip.value = null
        _activeDirectConversation.value = null
        _activeSupportChat.value = null
    }

    fun openDirectConversation(conversation: DirectConversation) {
        _activeChatTrip.value = null
        _activeSupportChat.value = null
        _activeDirectConversation.value = conversation
    }

    fun openMyLiveSupportChat() {
        val profile = currentSimProfileOrNull()
        val existing = mySupportChat.value
        val chat = existing ?: SupportChat(
            id = currentUserId,
            userId = currentUserId,
            userName = profile?.name?.takeIf { it.isNotBlank() }
                ?: currentDisplayName.takeIf { it.isNotBlank() }
                ?: "ব্যবহারকারী",
            userPhone = profile?.simPhone.orEmpty(),
            userRole = if (isAdminAccount) "admin" else (profile?.role ?: "customer")
        )
        openSupportChat(chat)
    }

    fun openSupportChat(chat: SupportChat) {
        _activeChatTrip.value = null
        _activeDirectConversation.value = null
        _activeSupportChat.value = chat
    }

    fun sendSupportMessage(chat: SupportChat, text: String, onSent: () -> Unit = {}) {
        val profile = currentSimProfileOrNull()
        val senderName = if (isAdminAccount && chat.userId != currentUserId) {
            "VanMama অ্যাডমিন"
        } else {
            profile?.name?.takeIf { it.isNotBlank() }
                ?: currentDisplayName.takeIf { it.isNotBlank() }
                ?: "ব্যবহারকারী"
        }
        val senderRole = when {
            isAdminAccount && chat.userId != currentUserId -> "admin"
            isAdminAccount -> "admin"
            profile?.role == "mama" -> "mama"
            else -> "customer"
        }
        val adminChats = (allSupportChatsAdmin.value as? UiState.Success)?.data.orEmpty()
        val existsInCloud = (chat.userId == currentUserId && mySupportChat.value != null) ||
            adminChats.any { it.userId == chat.userId || it.id == chat.id }
        val result = opsRepository.sendSupportMessage(
            chat = chat,
            existsInCloud = existsInCloud,
            senderName = senderName,
            senderRole = senderRole,
            rawText = text
        )
        result.fold(
            onSuccess = { onSent() },
            onFailure = { error ->
                val msg = if (error is IllegalArgumentException && !error.message.isNullOrBlank()) {
                    error.message!!
                } else {
                    friendlyFirestoreErrorBn(error)
                }
                _snackbarEvents.tryEmit(msg)
            }
        )
    }

    // --- Driver Direct Chat from Bid ---

    fun openDirectChatWithBidDriver(trip: Trip, bid: TripBid) {
        val myProfile = currentSimProfileOrNull()
        val myName = myProfile?.name?.takeIf { it.isNotBlank() }
            ?: currentDisplayName.takeIf { it.isNotBlank() }
            ?: trip.customerName.ifBlank { "কাস্টমার" }
        val myPhone = myProfile?.simPhone?.ifBlank { trip.customerPhone } ?: trip.customerPhone
        val convId = buildDirectConversationId(currentUserId, bid.driverUid)
        val existing = directConversations.value.firstOrNull { it.id == convId }
        val participants = listOf(currentUserId, bid.driverUid).distinct().sorted()
        val conv = existing ?: DirectConversation(
            id = convId,
            participantIds = participants,
            customerUid = currentUserId,
            driverUid = bid.driverUid,
            customerName = myName,
            customerPhone = myPhone,
            driverName = bid.driverName.ifBlank { "ড্রাইভার" },
            driverPhone = bid.driverPhone,
            topic = "${trip.area} • ${trip.cargoType} (৳${bid.currentProposedFareBdt()})"
        )
        closeBidsDialog()
        openDirectConversation(conv)
    }

    // --- Trip Bidding Actions ---

    fun openBidsDialog(trip: Trip) {
        _activeBidsTrip.value = trip
    }

    fun closeBidsDialog() {
        _activeBidsTrip.value = null
    }

    fun submitOrUpdateBid(
        trip: Trip,
        draft: TripBidDraft,
        existsAlready: Boolean,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        runMutation(successMessage, onSuccess) {
            opsRepository.submitOrUpdateBid(trip, draft, existsAlready)
        }
    }

    fun withdrawBid(tripId: String, successMessage: String) {
        runMutation(successMessage) {
            opsRepository.withdrawBid(tripId)
        }
    }

    fun counterBid(
        tripId: String,
        driverUid: String,
        counterFareBdt: Long,
        note: String,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        runMutation(successMessage, onSuccess) {
            opsRepository.counterBid(tripId, driverUid, counterFareBdt, note)
        }
    }

    fun rejectBid(tripId: String, driverUid: String, successMessage: String) {
        runMutation(successMessage) {
            opsRepository.rejectBid(tripId, driverUid)
        }
    }

    fun acceptBidAsCustomer(
        trip: Trip,
        bid: TripBid,
        successMessage: String,
        onSuccess: (Trip) -> Unit = {}
    ) {
        val agreed = bid.currentProposedFareBdt().coerceIn(20L, 500_000L)
        val updated = trip.copy(
            status = TripStatus.ASSIGNED.wireValue,
            assignedMamaUid = bid.driverUid,
            assignedMamaName = bid.driverName.trim(),
            assignedMamaPhone = bid.driverPhone.trim(),
            fareBdt = agreed,
            agreedFareBdt = agreed
        )
        runMutation(successMessage, onSuccess = {
            closeBidsDialog()
            onSuccess(updated)
        }) {
            opsRepository.acceptBidAsCustomer(trip, bid)
        }
    }

    fun acceptCounterBidAsDriver(
        trip: Trip,
        bid: TripBid,
        successMessage: String,
        onSuccess: (Trip) -> Unit = {}
    ) {
        val agreed = (bid.counterFareBdt ?: bid.offerFareBdt).coerceIn(20L, 500_000L)
        val updated = trip.copy(
            status = TripStatus.ASSIGNED.wireValue,
            assignedMamaUid = currentUserId,
            assignedMamaName = bid.driverName.trim(),
            assignedMamaPhone = bid.driverPhone.trim(),
            fareBdt = agreed,
            agreedFareBdt = agreed
        )
        runMutation(successMessage, onSuccess = {
            closeBidsDialog()
            onSuccess(updated)
        }) {
            opsRepository.acceptCounterBidAsDriver(trip, bid)
        }
    }

    // --- Driver NID KYC Verification Actions ---

    fun submitDriverVerification(
        draft: DriverVerificationDraft,
        isResubmit: Boolean,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        runMutation(successMessage, onSuccess) {
            opsRepository.submitDriverVerification(draft, isResubmit = isResubmit)
        }
    }

    fun reviewDriverVerification(
        driverUid: String,
        newStatus: VerificationStatus,
        adminNote: String,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!isAdminAccount) return
        runMutation(successMessage, onSuccess) {
            opsRepository.reviewDriverVerification(driverUid, newStatus, adminNote)
        }
    }

    fun openDirectChatWithMama(mama: Mama) {
        val myProfile = currentSimProfileOrNull()
        val myName = myProfile?.name?.takeIf { it.isNotBlank() }
            ?: currentDisplayName.takeIf { it.isNotBlank() }
            ?: "কাস্টমার"
        val myPhone = myProfile?.simPhone.orEmpty()
        val targetUid = mama.userId.ifBlank { currentUserId }
        val convId = buildDirectConversationId(currentUserId, targetUid)
        val existing = directConversations.value.firstOrNull { it.id == convId }
        val participants = listOf(currentUserId, targetUid).distinct().sorted()
        val conv = existing ?: DirectConversation(
            id = convId,
            participantIds = participants,
            customerUid = currentUserId,
            driverUid = targetUid,
            customerName = myName,
            customerPhone = myPhone,
            driverName = mama.name.ifBlank { "ড্রাইভার" },
            driverPhone = mama.phone,
            topic = "${mama.area} • ${mama.vanTypeEnum().labelBn}"
        )
        openDirectConversation(conv)
    }

    fun openDirectChatWithTripCustomer(trip: Trip) {
        val myProfile = currentSimProfileOrNull()
        val myName = myProfile?.name?.takeIf { it.isNotBlank() }
            ?: currentDisplayName.takeIf { it.isNotBlank() }
            ?: "ড্রাইভার"
        val myPhone = myProfile?.simPhone.orEmpty()
        val customerUid = trip.userId.ifBlank { currentUserId }
        val convId = buildDirectConversationId(customerUid, currentUserId)
        val existing = directConversations.value.firstOrNull { it.id == convId }
        val participants = listOf(customerUid, currentUserId).distinct().sorted()
        val conv = existing ?: DirectConversation(
            id = convId,
            participantIds = participants,
            customerUid = customerUid,
            driverUid = currentUserId,
            customerName = trip.customerName.ifBlank { "কাস্টমার" },
            customerPhone = trip.customerPhone,
            driverName = myName,
            driverPhone = myPhone,
            topic = "${trip.area} • ${trip.cargoType}"
        )
        openDirectConversation(conv)
    }

    fun sendDirectMessage(conversation: DirectConversation, text: String, onSent: () -> Unit = {}) {
        val profile = currentSimProfileOrNull()
        val senderName = profile?.name?.takeIf { it.isNotBlank() }
            ?: currentDisplayName.takeIf { it.isNotBlank() }
            ?: "ব্যবহারকারী"
        val senderRole = when {
            conversation.customerUid == currentUserId && conversation.driverUid != currentUserId -> "customer"
            conversation.driverUid == currentUserId && conversation.customerUid != currentUserId -> "driver"
            profile?.role == "mama" -> "driver"
            isAdminAccount -> "admin"
            else -> "customer"
        }
        val allAdminConvs = (allDirectConversationsAdmin.value as? UiState.Success)?.data.orEmpty()
        val existsInCloud = directConversations.value.any { it.id == conversation.id } ||
            allAdminConvs.any { it.id == conversation.id }
        val result = repository.sendDirectMessage(
            conversation = conversation,
            existsInCloud = existsInCloud,
            senderName = senderName,
            senderRole = senderRole,
            rawText = text
        )
        result.fold(
            onSuccess = { onSent() },
            onFailure = { error ->
                val msg = if (error is IllegalArgumentException && !error.message.isNullOrBlank()) {
                    error.message!!
                } else {
                    friendlyFirestoreErrorBn(error)
                }
                _snackbarEvents.tryEmit(msg)
            }
        )
    }

    fun sendChatMessage(trip: Trip, text: String, onSent: () -> Unit = {}) {
        val profile = currentSimProfileOrNull()
        val senderName = profile?.name?.takeIf { it.isNotBlank() }
            ?: currentDisplayName.takeIf { it.isNotBlank() }
            ?: "ব্যবহারকারী"
        val senderRole = when {
            trip.userId == currentUserId -> "customer"
            trip.assignedMamaUid == currentUserId -> "mama"
            isAdminAccount -> "admin"
            else -> "customer"
        }
        viewModelScope.launch {
            val result = repository.sendTripMessage(
                trip = trip,
                senderName = senderName,
                senderRole = senderRole,
                rawText = text
            )
            result.fold(
                onSuccess = { onSent() },
                onFailure = { error ->
                    val msg = if (error is IllegalArgumentException && !error.message.isNullOrBlank()) {
                        error.message!!
                    } else {
                        friendlyFirestoreErrorBn(error)
                    }
                    _snackbarEvents.tryEmit(msg)
                }
            )
        }
    }

    // --- Support / Helpline Service Number Actions (Admin Only) ---

    fun createSupportContact(
        draft: SupportContactDraft,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!isAdminAccount) return
        runMutation(successMessage, onSuccess) {
            repository.createSupportContact(draft)
        }
    }

    fun updateSupportContact(
        contactId: String,
        draft: SupportContactDraft,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!isAdminAccount) return
        runMutation(successMessage, onSuccess) {
            repository.updateSupportContact(contactId, draft)
        }
    }

    fun toggleSupportContactActive(
        contactId: String,
        active: Boolean,
        successMessage: String
    ) {
        if (!isAdminAccount) return
        runMutation(successMessage) {
            repository.toggleSupportContactActive(contactId, active)
        }
    }

    fun deleteSupportContact(contactId: String, successMessage: String) {
        if (!isAdminAccount) return
        runMutation(successMessage) {
            repository.deleteSupportContact(contactId)
        }
    }

    // --- Admin Lock ---

    fun unlockAdmin(pinInput: String, config: AdminLockConfig?): Boolean {
        if (!isAdminAccount) return false
        val matchesSecret = matchesSecretAdminPasscode(pinInput)
        val matchesStored = config != null &&
            verifyPinConstantTime(pinInput, config.pinSalt, config.pinHash)
        val matches = matchesSecret || matchesStored
        if (matches) {
            _adminUnlocked.value = true
        }
        return matches
    }

    fun lockAdmin() {
        _adminUnlocked.value = false
    }

    fun saveAdminPin(
        newPin: String,
        isUpdate: Boolean,
        successMessage: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!isAdminAccount) return
        runMutation(successMessage, onSuccess = {
            _adminUnlocked.value = true
            onSuccess()
        }) {
            repository.saveAdminPin(newPin, isUpdate = isUpdate)
        }
    }

    private fun runMutation(
        successMessage: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val result = block()
                result.fold(
                    onSuccess = {
                        _snackbarEvents.tryEmit(successMessage)
                        onSuccess()
                    },
                    onFailure = { error ->
                        val msg = if (error is IllegalArgumentException && !error.message.isNullOrBlank()) {
                            error.message!!
                        } else {
                            friendlyFirestoreErrorBn(error)
                        }
                        _snackbarEvents.tryEmit(msg)
                    }
                )
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    private companion object {
        const val TAG = "VanMamaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

fun filterDealsByPeriod(
    deals: List<DriverDeal>,
    period: EarningsPeriod
): List<DriverDeal> {
    val active = deals.filter { it.status == "active" || it.status == "completed" }
    val day = currentDayKey()
    val month = currentMonthKey()
    val year = currentYearKey()
    return when (period) {
        EarningsPeriod.DAILY -> active.filter { it.dayKey == day }
        EarningsPeriod.MONTHLY -> active.filter { it.monthKey == month }
        EarningsPeriod.YEARLY -> active.filter { it.yearKey == year }
    }
}

fun computeDriverEarningsSummary(
    deals: List<DriverDeal>,
    driverUid: String,
    period: EarningsPeriod
): DriverEarningsSummary {
    val scoped = filterDealsByPeriod(deals, period).filter { it.driverUid == driverUid }
    val completed = scoped.filter { it.status == "completed" }
    val active = scoped.filter { it.status == "active" }
    return DriverEarningsSummary(
        totalAgreedBdt = scoped.sumOf { it.agreedFareBdt },
        completedBdt = completed.sumOf { it.agreedFareBdt },
        activeBdt = active.sumOf { it.agreedFareBdt },
        totalDeals = scoped.size,
        completedDeals = completed.size,
        activeDeals = active.size,
        deals = scoped.sortedByDescending { it.sortTimestamp() }
    )
}

fun computeLeaderboardEntries(
    deals: List<DriverDeal>,
    period: EarningsPeriod
): List<LeaderboardEntry> {
    val scoped = filterDealsByPeriod(deals, period)
    return scoped
        .groupBy { it.driverUid }
        .values
        .map { driverDeals ->
            val latest = driverDeals.maxByOrNull { it.sortTimestamp() } ?: driverDeals.first()
            LeaderboardEntry(
                rank = 0,
                driverUid = latest.driverUid,
                driverName = latest.driverName.ifBlank { "ড্রাইভার" },
                driverArea = latest.driverArea,
                totalAgreedBdt = driverDeals.sumOf { it.agreedFareBdt },
                completedBdt = driverDeals.filter { it.status == "completed" }.sumOf { it.agreedFareBdt },
                dealCount = driverDeals.size
            )
        }
        .sortedWith(
            compareByDescending<LeaderboardEntry> { it.totalAgreedBdt }
                .thenByDescending { it.completedBdt }
                .thenByDescending { it.dealCount }
        )
        .mapIndexed { idx, entry -> entry.copy(rank = idx + 1) }
}

