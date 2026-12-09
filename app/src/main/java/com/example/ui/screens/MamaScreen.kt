package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Mama
import com.example.data.MamaDraft
import com.example.data.MamaStatus
import com.example.data.PhoneType
import com.example.data.SUGGESTED_AREAS
import com.example.data.Trip
import com.example.data.TripStatus
import com.example.data.UiState
import com.example.data.UserSimProfile
import com.example.data.VanType
import com.example.data.VerificationStatus
import com.example.data.copyPhoneToClipboard
import com.example.data.openLocationInMaps
import com.example.data.openPhoneDialer
import com.example.data.openSmsComposer
import com.example.data.validateMamaDraft
import com.example.ui.components.AcceptTripDialog
import com.example.ui.components.AreaFilterStrip
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.MamaCard
import com.example.ui.components.MamaFormDialog
import com.example.ui.components.OptimizedDrawableImage
import com.example.ui.components.SearchBarField
import com.example.ui.components.TripCard
import com.example.viewmodel.VanMamaViewModel

@Composable
fun MamaScreen(
    viewModel: VanMamaViewModel,
    simProfile: UserSimProfile?,
    onOpenChat: (Trip) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val openTripsState by viewModel.openTrips.collectAsStateWithLifecycle()
    val acceptedTripsState by viewModel.acceptedTrips.collectAsStateWithLifecycle()
    val myMamasState by viewModel.myMamas.collectAsStateWithLifecycle()
    val myVerificationState by viewModel.myDriverVerification.collectAsStateWithLifecycle()
    val isDriverApproved by viewModel.isDriverApproved.collectAsStateWithLifecycle()
    val dealsState by viewModel.activeAndCompletedDeals.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val myVerification = (myVerificationState as? UiState.Success)?.data

    // Default to Open Trips board so Mamas can immediately see fares & tap Accept/Bid!
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    var tripSearch by rememberSaveable { mutableStateOf("") }
    var selectedArea by rememberSaveable { mutableStateOf("") }

    var tripToAccept by remember { mutableStateOf<Trip?>(null) }
    var editingMama by remember { mutableStateOf<Mama?>(null) }
    var deletingMama by remember { mutableStateOf<Mama?>(null) }

    val dialerErrorMsg = stringResource(R.string.msg_dialer_unavailable)
    val smsErrorMsg = stringResource(R.string.msg_sms_unavailable)
    val mapErrorMsg = stringResource(R.string.msg_map_unavailable)
    val tripAcceptedMsg = stringResource(R.string.msg_trip_accepted)
    val tripReleasedMsg = stringResource(R.string.msg_trip_released)
    val tripUpdatedMsg = stringResource(R.string.msg_trip_updated)
    val mamaRegisteredMsg = stringResource(R.string.msg_mama_registered)
    val mamaUpdatedMsg = stringResource(R.string.msg_mama_updated)
    val mamaDeletedMsg = stringResource(R.string.msg_mama_deleted)
    val statusAvailMsg = stringResource(R.string.msg_status_available)
    val statusBusyMsg = stringResource(R.string.msg_status_busy)
    val kycLockedMsg = stringResource(R.string.kyc_locked_action_msg)
    val kycSubmittedMsg = stringResource(R.string.msg_kyc_submitted)

    val handleCall: (String) -> Unit = { phone ->
        if (!openPhoneDialer(context, phone)) viewModel.postMessage(dialerErrorMsg)
    }
    val handleSms: (String) -> Unit = { phone ->
        if (!openSmsComposer(context, phone, "আমি VanMama থেকে ভ্যান মামা বলছি — ")) {
            viewModel.postMessage(smsErrorMsg)
        }
    }
    val handleMap: (Trip) -> Unit = { trip ->
        if (!openLocationInMaps(context, "${trip.pickupLocation}, ${trip.area}", trip.pickupLat, trip.pickupLng)) {
            viewModel.postMessage(mapErrorMsg)
        }
    }
    val handleCopy: (String) -> Unit = { phone ->
        copyPhoneToClipboard(context, "VanMama Phone", phone)
        viewModel.postMessage(context.getString(R.string.msg_number_copied, phone))
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ButtonPhoneHighlightCard() }

        item {
            val kycTabLabel = if (isDriverApproved) {
                stringResource(R.string.mama_tab_kyc)
            } else {
                "${stringResource(R.string.mama_tab_kyc)} (!)"
            }
            val mamaTabs = listOf(
                stringResource(R.string.mama_tab_trips) to Icons.Filled.WorkOutline,
                stringResource(R.string.mama_tab_accepted) to Icons.Filled.Handshake,
                stringResource(R.string.mama_tab_earnings) to Icons.Filled.EmojiEvents,
                kycTabLabel to Icons.Filled.Badge
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                mamaTabs.forEachIndexed { index, (label, icon) ->
                    item(key = "mama_tab_$index") {
                        val selected = selectedSubTab == index
                        FilterChip(
                            selected = selected,
                            onClick = { selectedSubTab = index },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mama_tab_$index"),
                            shape = RoundedCornerShape(14.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            )
                        )
                    }
                }
            }
        }

        when (selectedSubTab) {
            0 -> {
                if (!isDriverApproved) {
                    item {
                        DriverKycLockBanner(
                            status = myVerification?.statusEnum(),
                            adminNote = myVerification?.adminNote.orEmpty(),
                            onGoToKyc = { selectedSubTab = 3 },
                            onOpenLiveSupport = { viewModel.openMyLiveSupportChat() }
                        )
                    }
                } else {
                    item {
                        Surface(
                            onClick = { selectedSubTab = 3 },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("driver_nid_verified_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = stringResource(R.string.driver_nid_verified_banner),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = stringResource(R.string.driver_nid_view_card),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                // Live Open Trips Board with prominent ACCEPT + BID + Fare + Map + Call + SMS
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SearchBarField(
                            query = tripSearch,
                            onQueryChange = { tripSearch = it },
                            placeholder = stringResource(R.string.mama_search_trips_hint),
                            testTag = "mama_trip_search"
                        )
                        val areas = remember(openTripsState) {
                            val fromData = (openTripsState as? UiState.Success)?.data
                                ?.map { it.area.trim() }
                                ?.filter { it.isNotEmpty() }
                                .orEmpty()
                            (fromData + SUGGESTED_AREAS).distinct().take(12)
                        }
                        AreaFilterStrip(
                            areas = areas,
                            selectedArea = selectedArea,
                            onSelectArea = { selectedArea = it }
                        )
                    }
                }

                when (val state = openTripsState) {
                    is UiState.Loading -> item { LoadingStateBox() }
                    is UiState.Error -> item { ErrorStateCard(state.message) }
                    is UiState.Success -> {
                        val filtered = filterTrips(state.data, tripSearch, selectedArea)
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.mama_open_trips_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${filtered.size}টি টিপ",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.WorkOutline,
                                    title = stringResource(R.string.mama_empty_trips_title),
                                    body = stringResource(R.string.mama_empty_trips_body)
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { trip ->
                                TripCard(
                                    trip = trip,
                                    showCallButton = true,
                                    onCall = handleCall,
                                    onSms = handleSms,
                                    onOpenMap = handleMap,
                                    onCopyPhone = handleCopy,
                                    onOpenChat = { viewModel.openDirectChatWithTripCustomer(trip) },
                                    onAccept = {
                                        if (isDriverApproved) {
                                            tripToAccept = trip
                                        } else {
                                            viewModel.postMessage(kycLockedMsg)
                                            selectedSubTab = 3
                                        }
                                    },
                                    onOpenBids = {
                                        if (isDriverApproved) {
                                            viewModel.openBidsDialog(trip)
                                        } else {
                                            viewModel.postMessage(kycLockedMsg)
                                            selectedSubTab = 3
                                        }
                                    },
                                    bidButtonLabel = stringResource(R.string.action_place_bid)
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                // Trips accepted by this Mama -> Chat / Complete / Release / Call / Map
                when (val state = acceptedTripsState) {
                    is UiState.Loading -> item { LoadingStateBox() }
                    is UiState.Error -> item { ErrorStateCard(state.message) }
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Handshake,
                                    title = stringResource(R.string.mama_empty_accepted_title),
                                    body = stringResource(R.string.mama_empty_accepted_body),
                                    actionLabel = stringResource(R.string.mama_tab_trips),
                                    onAction = { selectedSubTab = 0 }
                                )
                            }
                        } else {
                            items(state.data, key = { it.id }) { trip ->
                                val isAssigned = trip.statusEnum() == TripStatus.ASSIGNED
                                TripCard(
                                    trip = trip,
                                    showCallButton = true,
                                    callTargetPhone = trip.customerPhone,
                                    callButtonLabel = "কল",
                                    onCall = handleCall,
                                    onSms = handleSms,
                                    onOpenMap = handleMap,
                                    onOpenChat = { onOpenChat(trip) },
                                    onMarkCompleted = if (isAssigned) {
                                        {
                                            viewModel.updateTripStatus(
                                                tripId = trip.id,
                                                newStatus = TripStatus.COMPLETED,
                                                successMessage = tripUpdatedMsg
                                            )
                                        }
                                    } else null,
                                    onRelease = if (isAssigned) {
                                        { viewModel.releaseAcceptedTrip(trip.id, tripReleasedMsg) }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                // Driver Agreed Deal Earnings Summary + Daily / Monthly / Yearly Leaderboard
                item {
                    DriverEarningsLeaderboardView(
                        dealsState = dealsState,
                        currentUserId = viewModel.currentUserId,
                        showPersonalSummary = true
                    )
                }
            }

            3 -> {
                // Private Driver NID & Photo Verification (KYC) — Admin & Owner only
                item {
                    when (val kycUi = myVerificationState) {
                        is UiState.Loading -> LoadingStateBox()
                        is UiState.Error -> ErrorStateCard(kycUi.message)
                        is UiState.Success -> DriverVerificationCard(
                            verification = kycUi.data,
                            defaultName = simProfile?.name?.ifBlank { viewModel.currentDisplayName }
                                ?: viewModel.currentDisplayName,
                            defaultPhone = simProfile?.simPhone.orEmpty(),
                            defaultArea = simProfile?.area.orEmpty(),
                            isSubmitting = isSubmitting,
                            onSubmit = { draft, isResubmit ->
                                viewModel.submitDriverVerification(
                                    draft = draft,
                                    isResubmit = isResubmit,
                                    successMessage = kycSubmittedMsg
                                )
                            },
                            onOpenLiveSupport = { viewModel.openMyLiveSupportChat() },
                            onFeedback = { viewModel.postMessage(it) }
                        )
                    }
                }

                // My Mama Profiles + Quick "আমি কাজ খুঁজছি" registration form
                when (val state = myMamasState) {
                    is UiState.Loading -> item { LoadingStateBox() }
                    is UiState.Error -> item { ErrorStateCard(state.message) }
                    is UiState.Success -> {
                        if (state.data.isNotEmpty()) {
                            item {
                                val activeCount = state.data.count { it.statusEnum() == MamaStatus.AVAILABLE }
                                Text(
                                    text = "আপনার মামা প্রোফাইল (${activeCount}/${state.data.size} সক্রিয়)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(state.data, key = { it.id }) { mama ->
                                MamaCard(
                                    mama = mama,
                                    onCall = handleCall,
                                    onCopyPhone = handleCopy,
                                    onToggleStatus = { newStatus ->
                                        val msg = if (newStatus == MamaStatus.AVAILABLE) {
                                            statusAvailMsg
                                        } else {
                                            statusBusyMsg
                                        }
                                        viewModel.toggleMamaStatus(mama.id, newStatus, msg)
                                    },
                                    onEdit = { editingMama = mama },
                                    onDelete = { deletingMama = mama }
                                )
                            }
                        }
                    }
                }

                item {
                    MamaRegisterFormCard(
                        defaultName = simProfile?.name.orEmpty(),
                        defaultPhone = simProfile?.simPhone.orEmpty(),
                        defaultArea = simProfile?.area.orEmpty(),
                        defaultPhoneType = simProfile?.phoneTypeEnum() ?: PhoneType.BUTTON_PHONE,
                        isSubmitting = isSubmitting,
                        onSubmit = { draft, clearForm ->
                            if (!isDriverApproved && !viewModel.isAdminAccount) {
                                viewModel.postMessage(kycLockedMsg)
                            } else {
                                viewModel.registerMama(
                                    draft = draft,
                                    successMessage = mamaRegisteredMsg,
                                    onSuccess = clearForm
                                )
                            }
                        }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    tripToAccept?.let { trip ->
        val preferredMama = (myMamasState as? UiState.Success)?.data?.firstOrNull()
        AcceptTripDialog(
            trip = trip,
            defaultMamaName = preferredMama?.name
                ?: simProfile?.name
                ?: viewModel.currentDisplayName,
            defaultMamaPhone = preferredMama?.phone
                ?: simProfile?.simPhone
                ?: "",
            isSubmitting = isSubmitting,
            onDismiss = { tripToAccept = null },
            onConfirm = { mName, mPhone ->
                viewModel.acceptTrip(
                    trip = trip,
                    mamaName = mName,
                    mamaPhone = mPhone,
                    successMessage = tripAcceptedMsg,
                    onSuccess = { accepted ->
                        tripToAccept = null
                        selectedSubTab = 1
                        onOpenChat(accepted)
                    }
                )
            }
        )
    }

    editingMama?.let { mama ->
        MamaFormDialog(
            title = stringResource(R.string.dialog_edit_mama_title),
            initialMama = mama,
            isAdminMode = viewModel.isAdminAccount,
            isSubmitting = isSubmitting,
            onDismiss = { editingMama = null },
            onSave = { draft ->
                viewModel.updateMama(
                    mamaId = mama.id,
                    draft = draft,
                    asAdmin = viewModel.isAdminAccount,
                    successMessage = mamaUpdatedMsg,
                    onSuccess = { editingMama = null }
                )
            }
        )
    }

    deletingMama?.let { mama ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.dialog_delete_mama_title),
            body = stringResource(R.string.dialog_delete_mama_body, mama.name, mama.phone),
            isSubmitting = isSubmitting,
            onDismiss = { deletingMama = null },
            onConfirm = {
                viewModel.deleteMama(mama.id, mamaDeletedMsg)
                deletingMama = null
            }
        )
    }
}

@Composable
private fun DriverKycLockBanner(
    status: VerificationStatus?,
    adminNote: String,
    onGoToKyc: () -> Unit,
    onOpenLiveSupport: () -> Unit
) {
    val isSuspended = status == VerificationStatus.SUSPENDED
    val isRejected = status == VerificationStatus.REJECTED
    val isPending = status == VerificationStatus.PENDING
    val bg = when {
        isSuspended || isRejected -> MaterialTheme.colorScheme.errorContainer
        isPending -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val fg = when {
        isSuspended || isRejected -> MaterialTheme.colorScheme.onErrorContainer
        isPending -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    val icon = when {
        isSuspended || isRejected -> Icons.Filled.Block
        isPending -> Icons.Filled.HourglassTop
        else -> Icons.Filled.VerifiedUser
    }
    val title = when (status) {
        VerificationStatus.PENDING -> stringResource(R.string.kyc_status_pending_title)
        VerificationStatus.SUSPENDED -> stringResource(R.string.kyc_status_suspended_title)
        VerificationStatus.REJECTED -> stringResource(R.string.kyc_status_rejected_title)
        else -> stringResource(R.string.kyc_title)
    }
    val body = when (status) {
        VerificationStatus.PENDING -> stringResource(R.string.kyc_status_pending_body)
        VerificationStatus.SUSPENDED -> stringResource(R.string.kyc_status_suspended_body)
        VerificationStatus.REJECTED -> stringResource(R.string.kyc_status_rejected_body)
        else -> stringResource(R.string.kyc_locked_action_msg)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("driver_kyc_lock_banner"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = fg.copy(alpha = 0.92f)
            )
            if (adminNote.isNotBlank()) {
                Text(
                    text = "অ্যাডমিন নোট: $adminNote",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
            }
            if (isSuspended) {
                Button(
                    onClick = onOpenLiveSupport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("kyc_banner_support_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.live_support_cta), fontWeight = FontWeight.Bold)
                }
            } else {
                FilledTonalButton(
                    onClick = onGoToKyc,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("kyc_banner_go_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isRejected) stringResource(R.string.kyc_resubmit_cta)
                        else stringResource(R.string.mama_tab_kyc),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ButtonPhoneHighlightCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OptimizedDrawableImage(
                resId = R.drawable.img_button_phone_1796751081781,
                contentDescription = stringResource(R.string.cd_button_phone_illustration),
                contentScale = ContentScale.Crop,
                maxWidthPx = 320,
                maxHeightPx = 240,
                modifier = Modifier
                    .size(width = 92.dp, height = 70.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.mama_button_phone_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.mama_button_phone_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MamaRegisterFormCard(
    defaultName: String,
    defaultPhone: String,
    defaultArea: String,
    defaultPhoneType: PhoneType,
    isSubmitting: Boolean,
    onSubmit: (MamaDraft, clearForm: () -> Unit) -> Unit
) {
    var name by rememberSaveable(defaultName) { mutableStateOf(defaultName) }
    var phone by rememberSaveable(defaultPhone) { mutableStateOf(defaultPhone) }
    var area by rememberSaveable(defaultArea) { mutableStateOf(defaultArea) }
    var location by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var vanType by rememberSaveable { mutableStateOf(VanType.BATTERY_VAN) }
    var phoneType by rememberSaveable(defaultPhoneType) { mutableStateOf(defaultPhoneType) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.mama_register_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.mama_register_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; validationError = null },
                label = { Text(stringResource(R.string.label_mama_name)) },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mama_name_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it; validationError = null },
                label = { Text(stringResource(R.string.label_phone)) },
                placeholder = { Text(stringResource(R.string.label_phone_hint)) },
                leadingIcon = {
                    Icon(Icons.Filled.SimCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mama_phone_input")
            )

            Text(
                text = stringResource(R.string.label_phone_type),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PhoneType.entries.forEach { option ->
                    FilterChip(
                        selected = phoneType == option,
                        onClick = { phoneType = option },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        leadingIcon = {
                            Icon(
                                imageVector = if (option == PhoneType.BUTTON_PHONE) {
                                    Icons.Filled.Dialpad
                                } else {
                                    Icons.Filled.PhoneAndroid
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(option.labelBn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }
            }

            OutlinedTextField(
                value = area,
                onValueChange = { area = it; validationError = null },
                label = { Text(stringResource(R.string.label_area)) },
                placeholder = { Text(stringResource(R.string.label_area_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mama_area_input")
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SUGGESTED_AREAS.take(8).forEach { suggested ->
                    FilterChip(
                        selected = area == suggested,
                        onClick = { area = suggested; validationError = null },
                        label = { Text(suggested, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it; validationError = null },
                label = { Text(stringResource(R.string.label_location)) },
                placeholder = { Text(stringResource(R.string.label_location_hint)) },
                leadingIcon = {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mama_location_input")
            )

            Text(
                text = stringResource(R.string.label_van_type),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VanType.entries.forEach { option ->
                    FilterChip(
                        selected = vanType == option,
                        onClick = { vanType = option },
                        label = { Text(option.labelBn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it; validationError = null },
                label = { Text(stringResource(R.string.label_mama_note)) },
                placeholder = { Text(stringResource(R.string.label_mama_note_hint)) },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mama_note_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = {
                    val draft = MamaDraft(
                        name = name,
                        phone = phone,
                        area = area,
                        location = location,
                        vanType = vanType,
                        phoneType = phoneType,
                        status = MamaStatus.AVAILABLE,
                        note = note,
                        registeredByAdmin = false
                    )
                    val err = validateMamaDraft(draft)
                    if (err != null) {
                        validationError = err
                    } else {
                        onSubmit(draft) {
                            location = ""
                            note = ""
                        }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("submit_mama_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_looking_for_work),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun filterTrips(
    list: List<Trip>,
    query: String,
    selectedArea: String
): List<Trip> {
    val q = query.trim().lowercase()
    return list.filter { trip ->
        val areaMatch = selectedArea.isEmpty() ||
            trip.area.contains(selectedArea, ignoreCase = true)
        val queryMatch = q.isEmpty() ||
            trip.area.lowercase().contains(q) ||
            trip.pickupLocation.lowercase().contains(q) ||
            trip.dropLocation.lowercase().contains(q) ||
            trip.cargoType.lowercase().contains(q) ||
            trip.customerName.lowercase().contains(q)
        areaMatch && queryMatch
    }
}
