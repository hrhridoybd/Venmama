package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AdminLockConfig
import com.example.data.ContactRole
import com.example.data.DirectConversation
import com.example.data.DirectoryContact
import com.example.data.DriverVerification
import com.example.data.Mama
import com.example.data.MamaStatus
import com.example.data.PhoneType
import com.example.data.SupportChat
import com.example.data.SupportContact
import com.example.data.Trip
import com.example.data.TripStatus
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.VerificationStatus
import com.example.data.copyPhoneToClipboard
import com.example.data.hasSecretAdminPasscodeConfigured
import com.example.data.openLocationInMaps
import com.example.data.openPhoneDialer
import com.example.data.openSmsComposer
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.MamaCard
import com.example.ui.components.MamaFormDialog
import com.example.ui.components.SearchBarField
import com.example.ui.components.SimOperatorBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.TripCard
import com.example.ui.components.TripFormDialog
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.viewmodel.VanMamaViewModel

@Composable
fun AdminScreen(
    viewModel: VanMamaViewModel,
    onOpenChat: (Trip) -> Unit,
    onOpenDirectChat: (DirectConversation) -> Unit = { viewModel.openDirectConversation(it) },
    onOpenSupportChat: (SupportChat) -> Unit = { viewModel.openSupportChat(it) },
    initialTabIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    if (!viewModel.isAdminAccount) {
        RestrictedAdminView(
            email = viewModel.currentUserEmail,
            modifier = modifier
        )
        return
    }

    val lockConfigState by viewModel.adminLockConfig.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.adminUnlocked.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val pinSavedMsg = stringResource(R.string.msg_pin_saved)
    val hasSecretPasscode = remember { hasSecretAdminPasscodeConfigured() }
    var showPinSetupInstead by rememberSaveable { mutableStateOf(false) }

    when (val state = lockConfigState) {
        is UiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LoadingStateBox()
        }
        is UiState.Error -> Box(
            modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            ErrorStateCard(state.message)
        }
        is UiState.Success -> {
            val config = state.data
            if (isUnlocked) {
                AdminDashboardContent(
                    viewModel = viewModel,
                    onOpenChat = onOpenChat,
                    onOpenDirectChat = onOpenDirectChat,
                    onOpenSupportChat = onOpenSupportChat,
                    initialTabIndex = initialTabIndex,
                    hasStoredPin = config != null,
                    modifier = modifier
                )
            } else if (config == null && (!hasSecretPasscode || showPinSetupInstead)) {
                AdminPinSetupCard(
                    isSubmitting = isSubmitting,
                    onSavePin = { pin ->
                        viewModel.saveAdminPin(pin, isUpdate = false, successMessage = pinSavedMsg)
                    },
                    modifier = modifier
                )
            } else {
                AdminPinUnlockCard(
                    config = config,
                    onVerify = { pin -> viewModel.unlockAdmin(pin, config) },
                    onSwitchToSetup = if (config == null) {
                        { showPinSetupInstead = true }
                    } else null,
                    modifier = modifier
                )
            }
        }
    }
}

@Composable
private fun RestrictedAdminView(
    email: String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.admin_restricted_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.admin_restricted_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (!email.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = email,
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPinSetupCard(
    isSubmitting: Boolean,
    onSavePin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val tooShort = stringResource(R.string.admin_pin_too_short)
    val mismatch = stringResource(R.string.admin_pin_mismatch)

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.admin_setup_pin_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.admin_setup_pin_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it; errorMsg = null },
                    label = { Text(stringResource(R.string.admin_pin_label)) },
                    singleLine = true,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                imageVector = if (showPin) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_password)
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_setup_pin_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it; errorMsg = null },
                    label = { Text(stringResource(R.string.admin_pin_confirm_label)) },
                    singleLine = true,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_setup_pin_confirm_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = {
                        when {
                            pin.trim().length < 4 -> errorMsg = tooShort
                            pin.trim() != confirmPin.trim() -> errorMsg = mismatch
                            else -> onSavePin(pin.trim())
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("admin_setup_pin_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.admin_pin_set_button),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPinUnlockCard(
    config: AdminLockConfig?,
    onVerify: (String) -> Boolean,
    onSwitchToSetup: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var pin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val wrongPinMsg = stringResource(R.string.admin_pin_wrong)

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.admin_unlock_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.admin_unlock_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it; errorMsg = null },
                    label = { Text(stringResource(R.string.admin_pin_label)) },
                    singleLine = true,
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                imageVector = if (showPin) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_password)
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_unlock_pin_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = {
                        val ok = onVerify(pin)
                        if (!ok) {
                            errorMsg = wrongPinMsg
                        } else {
                            pin = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("admin_unlock_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.admin_pin_unlock_button),
                        fontWeight = FontWeight.Bold
                    )
                }
                if (onSwitchToSetup != null) {
                    TextButton(onClick = onSwitchToSetup) {
                        Text(stringResource(R.string.admin_pin_set_button))
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminDashboardContent(
    viewModel: VanMamaViewModel,
    onOpenChat: (Trip) -> Unit,
    onOpenDirectChat: (DirectConversation) -> Unit,
    onOpenSupportChat: (SupportChat) -> Unit,
    initialTabIndex: Int,
    hasStoredPin: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allUsersState by viewModel.allUsersAdmin.collectAsStateWithLifecycle()
    val allMamasState by viewModel.allMamasAdmin.collectAsStateWithLifecycle()
    val allTripsState by viewModel.allTripsAdmin.collectAsStateWithLifecycle()
    val allSupportState by viewModel.allSupportContactsAdmin.collectAsStateWithLifecycle()
    val allVerificationsState by viewModel.allDriverVerificationsAdmin.collectAsStateWithLifecycle()
    val allSupportChatsState by viewModel.allSupportChatsAdmin.collectAsStateWithLifecycle()
    val allDirectConvsState by viewModel.allDirectConversationsAdmin.collectAsStateWithLifecycle()
    val dealsState by viewModel.activeAndCompletedDeals.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    var selectedSubTab by rememberSaveable { mutableIntStateOf(initialTabIndex.coerceIn(0, 6)) }
    var chatMonitorSubTab by rememberSaveable { mutableIntStateOf(0) }
    var directoryRoleFilter by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Customers, 2=Drivers
    var kycStatusFilter by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Pending, 2=Approved, 3=Blocked
    var searchQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(initialTabIndex) {
        if (initialTabIndex in 0..6) {
            selectedSubTab = initialTabIndex
        }
    }

    var showAddButtonMama by remember { mutableStateOf(false) }
    var showAddTrip by remember { mutableStateOf(false) }
    var showAddSupport by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var editingMama by remember { mutableStateOf<Mama?>(null) }
    var deletingMama by remember { mutableStateOf<Mama?>(null) }
    var editingTrip by remember { mutableStateOf<Trip?>(null) }
    var deletingTrip by remember { mutableStateOf<Trip?>(null) }
    var rejectingTrip by remember { mutableStateOf<Trip?>(null) }
    var kycReviewAction by remember { mutableStateOf<Pair<DriverVerification, VerificationStatus>?>(null) }
    var zoomedPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editingSupport by remember { mutableStateOf<SupportContact?>(null) }
    var deletingSupport by remember { mutableStateOf<SupportContact?>(null) }

    val dialerErrorMsg = stringResource(R.string.msg_dialer_unavailable)
    val smsErrorMsg = stringResource(R.string.msg_sms_unavailable)
    val mapErrorMsg = stringResource(R.string.msg_map_unavailable)
    val mamaRegisteredMsg = stringResource(R.string.msg_mama_registered)
    val mamaUpdatedMsg = stringResource(R.string.msg_mama_updated)
    val mamaDeletedMsg = stringResource(R.string.msg_mama_deleted)
    val tripPostedMsg = stringResource(R.string.msg_trip_posted)
    val tripApprovedMsg = stringResource(R.string.msg_trip_approved)
    val tripRejectedMsg = stringResource(R.string.msg_trip_rejected)
    val tripUpdatedMsg = stringResource(R.string.msg_trip_updated)
    val tripDeletedMsg = stringResource(R.string.msg_trip_deleted)
    val kycUpdatedMsg = stringResource(R.string.msg_kyc_updated)
    val supportAddedMsg = stringResource(R.string.msg_support_added)
    val supportUpdatedMsg = stringResource(R.string.msg_support_updated)
    val supportDeletedMsg = stringResource(R.string.msg_support_deleted)
    val pinSavedMsg = stringResource(R.string.msg_pin_saved)

    val handleCall: (String) -> Unit = { phone ->
        if (!openPhoneDialer(context, phone)) {
            viewModel.postMessage(dialerErrorMsg)
        }
    }
    val handleSms: (String) -> Unit = { phone ->
        if (!openSmsComposer(context, phone)) {
            viewModel.postMessage(smsErrorMsg)
        }
    }
    val handleOpenMap: (Trip) -> Unit = { trip ->
        val label = "${trip.pickupLocation}, ${trip.area}"
        if (!openLocationInMaps(context, label, trip.pickupLat, trip.pickupLng)) {
            viewModel.postMessage(mapErrorMsg)
        }
    }
    val handleCopy: (String) -> Unit = { phone ->
        copyPhoneToClipboard(context, "VanMama Phone", phone)
        viewModel.postMessage(context.getString(R.string.msg_number_copied, phone))
    }
    val handleCopyEmail: (String) -> Unit = { emailAddr ->
        copyPhoneToClipboard(context, "VanMama Email", emailAddr)
        viewModel.postMessage(context.getString(R.string.msg_email_copied, emailAddr))
    }

    val usersList = (allUsersState as? UiState.Success)?.data.orEmpty()
    val mamasList = (allMamasState as? UiState.Success)?.data.orEmpty()
    val tripsList = (allTripsState as? UiState.Success)?.data.orEmpty()
    val supportList = (allSupportState as? UiState.Success)?.data.orEmpty()
    val verificationsList = (allVerificationsState as? UiState.Success)?.data.orEmpty()
    val supportChatsList = (allSupportChatsState as? UiState.Success)?.data.orEmpty()
    val directConvsList = (allDirectConvsState as? UiState.Success)?.data.orEmpty()
    val pendingTripsCount = remember(tripsList) {
        tripsList.count { it.statusEnum() == TripStatus.PENDING_APPROVAL }
    }
    val pendingKycCount = remember(verificationsList) {
        verificationsList.count { it.statusEnum() == VerificationStatus.PENDING }
    }
    val assignedChatTrips = remember(tripsList) {
        tripsList.filter { it.hasAssignedChat() }
    }
    val totalFareBdt = remember(tripsList) {
        tripsList.sumOf { it.effectiveFareBdt().coerceAtLeast(0L) }
    }
    val verificationByUid = remember(verificationsList) {
        verificationsList.associateBy { it.userId.ifBlank { it.id } }
    }
    val registeredCustomersCount = remember(usersList) {
        usersList.count { it.roleEnum() == UserRole.CUSTOMER }
    }
    val normalizedQuery = searchQuery.trim().lowercase()
    val directoryContacts = remember(usersList, mamasList, tripsList, normalizedQuery) {
        val registeredSimContacts = usersList.map { user ->
            val uidKey = user.userId.ifBlank { user.id }
            DirectoryContact(
                id = "u_${user.id}",
                name = user.name,
                phone = user.simPhone,
                area = user.area,
                subtitle = "রেজিস্টার্ড সিম • ${user.operatorEnum().labelBn}",
                roleType = if (user.roleEnum() == UserRole.MAMA) ContactRole.MAMA else ContactRole.CUSTOMER,
                phoneType = user.phoneTypeEnum(),
                email = user.email,
                userUid = uidKey
            )
        }
        val seenKeys = registeredSimContacts.map { "${it.roleType}_${it.phone}" }.toMutableSet()
        val mamaContacts = mamasList.mapNotNull { mama ->
            val k = "${ContactRole.MAMA}_${mama.phone}"
            if (mama.phone.isNotBlank() && !seenKeys.add(k)) return@mapNotNull null
            DirectoryContact(
                id = "m_${mama.id}",
                name = mama.name,
                phone = mama.phone,
                area = mama.area,
                subtitle = "${mama.location} • ${mama.statusEnum().labelBn}",
                roleType = ContactRole.MAMA,
                phoneType = mama.phoneTypeEnum(),
                userUid = mama.userId
            )
        }
        val customerContacts = tripsList.mapNotNull { trip ->
            val k = "${ContactRole.CUSTOMER}_${trip.customerPhone}"
            if (trip.customerPhone.isNotBlank() && !seenKeys.add(k)) return@mapNotNull null
            DirectoryContact(
                id = "c_${trip.id}",
                name = trip.customerName,
                phone = trip.customerPhone,
                area = trip.area,
                subtitle = "${trip.cargoType} (${trip.statusEnum().labelBn})",
                roleType = ContactRole.CUSTOMER,
                userUid = trip.userId
            )
        }
        (registeredSimContacts + mamaContacts + customerContacts).filter { c ->
            normalizedQuery.isEmpty() ||
                c.name.lowercase().contains(normalizedQuery) ||
                c.phone.lowercase().contains(normalizedQuery) ||
                c.email.lowercase().contains(normalizedQuery) ||
                c.area.lowercase().contains(normalizedQuery) ||
                c.subtitle.lowercase().contains(normalizedQuery)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Admin Header Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.admin_panel_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.admin_panel_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { showChangePinDialog = true },
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("admin_change_pin_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(stringResource(R.string.admin_pin_change_button), style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { viewModel.lockAdmin() },
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("admin_lock_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(stringResource(R.string.admin_pin_lock_button), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Clickable KPI Metrics Row — 1 tap jumps straight to each Admin section
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    KpiStatCard(
                        value = pendingTripsCount.toString(),
                        label = stringResource(R.string.admin_stat_pending_trips),
                        bg = MaterialTheme.colorScheme.tertiaryContainer,
                        accent = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = { selectedSubTab = 0 }
                    )
                }
                item {
                    KpiStatCard(
                        value = pendingKycCount.toString(),
                        label = stringResource(R.string.admin_stat_pending_kyc),
                        bg = MaterialTheme.colorScheme.secondaryContainer,
                        accent = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = {
                            kycStatusFilter = if (pendingKycCount > 0) 1 else 0
                            selectedSubTab = 1
                        }
                    )
                }
                item {
                    KpiStatCard(
                        value = registeredCustomersCount.toString(),
                        label = stringResource(R.string.admin_stat_customers),
                        bg = MaterialTheme.colorScheme.primaryContainer,
                        accent = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = {
                            directoryRoleFilter = 1
                            selectedSubTab = 2
                        }
                    )
                }
                item {
                    KpiStatCard(
                        value = supportChatsList.size.toString(),
                        label = stringResource(R.string.admin_stat_live_support),
                        bg = MaterialTheme.colorScheme.surfaceContainerLowest,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = {
                            chatMonitorSubTab = 0
                            selectedSubTab = 3
                        }
                    )
                }
                item {
                    KpiStatCard(
                        value = "৳$totalFareBdt",
                        label = stringResource(R.string.admin_stat_total_fare),
                        bg = MaterialTheme.colorScheme.surfaceContainerLowest,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { selectedSubTab = 4 }
                    )
                }
                item {
                    KpiStatCard(
                        value = mamasList.size.toString(),
                        label = stringResource(R.string.admin_stat_total_mamas),
                        bg = MaterialTheme.colorScheme.surfaceContainerLowest,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { selectedSubTab = 5 }
                    )
                }
                item {
                    KpiStatCard(
                        value = usersList.size.toString(),
                        label = stringResource(R.string.admin_stat_registered_sims),
                        bg = MaterialTheme.colorScheme.surfaceContainerLowest,
                        accent = MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            directoryRoleFilter = 0
                            selectedSubTab = 2
                        }
                    )
                }
                item {
                    KpiStatCard(
                        value = supportList.size.toString(),
                        label = stringResource(R.string.admin_stat_support_lines),
                        bg = MaterialTheme.colorScheme.surfaceContainerLowest,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = { selectedSubTab = 6 }
                    )
                }
            }
        }

        // Quick Add Actions (Register Button-Phone Mama on their behalf!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showAddButtonMama = true },
                    modifier = Modifier
                        .weight(1.35f)
                        .heightIn(min = 50.dp)
                        .testTag("admin_add_button_mama_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_add_button_mama),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }
                FilledTonalButton(
                    onClick = { showAddTrip = true },
                    modifier = Modifier
                        .weight(0.85f)
                        .heightIn(min = 50.dp)
                        .testTag("admin_add_trip_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_add_trip_admin),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Search
        item {
            SearchBarField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(R.string.admin_search_hint),
                testTag = "admin_search_input"
            )
        }

        // 7 Admin Sub-tabs: Trips | Driver NID KYC | Customers & SIMs | Chat Monitor | Leaderboard | Mamas | Support
        item {
            val tripBadge = if (pendingTripsCount > 0) "${pendingTripsCount}!" else "${tripsList.size}"
            val kycBadge = if (pendingKycCount > 0) "${pendingKycCount}!" else "${verificationsList.size}"
            val adminTabs = listOf(
                "${stringResource(R.string.admin_tab_trips)} ($tripBadge)" to Icons.Filled.ReceiptLong,
                "${stringResource(R.string.admin_tab_kyc)} ($kycBadge)" to Icons.Filled.Badge,
                "${stringResource(R.string.admin_tab_customers_sims)} (${directoryContacts.size})" to Icons.Filled.Contacts,
                "${stringResource(R.string.admin_tab_chats)} (${supportChatsList.size + directConvsList.size})" to Icons.Filled.Forum,
                stringResource(R.string.admin_tab_leaderboard) to Icons.Filled.EmojiEvents,
                "${stringResource(R.string.admin_tab_mamas)} (${mamasList.size})" to Icons.Filled.LocalShipping,
                "${stringResource(R.string.admin_tab_support)} (${supportList.size})" to Icons.Filled.SupportAgent
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                adminTabs.forEachIndexed { index, (label, icon) ->
                    item(key = "admin_tab_$index") {
                        val selected = selectedSubTab == index
                        FilterChip(
                            selected = selected,
                            onClick = { selectedSubTab = index },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_tab_$index"),
                            shape = RoundedCornerShape(14.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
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

        val q = searchQuery.trim().lowercase()

        when (selectedSubTab) {
            0 -> {
                // All Trips (pending_approval sorted FIRST with 1-tap Accept / Reject!)
                when (val state = allTripsState) {
                    is UiState.Loading -> item { LoadingStateBox() }
                    is UiState.Error -> item { ErrorStateCard(state.message) }
                    is UiState.Success -> {
                        val filtered = state.data
                            .filter { trip ->
                                q.isEmpty() ||
                                    trip.customerName.lowercase().contains(q) ||
                                    trip.customerPhone.lowercase().contains(q) ||
                                    trip.area.lowercase().contains(q) ||
                                    trip.pickupLocation.lowercase().contains(q) ||
                                    trip.dropLocation.lowercase().contains(q) ||
                                    trip.cargoType.lowercase().contains(q)
                            }
                            .sortedBy { trip ->
                                when (trip.statusEnum()) {
                                    TripStatus.PENDING_APPROVAL -> 0
                                    TripStatus.OPEN -> 1
                                    TripStatus.ASSIGNED -> 2
                                    TripStatus.COMPLETED -> 3
                                    TripStatus.CANCELLED -> 4
                                    TripStatus.REJECTED -> 5
                                }
                            }
                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.ReceiptLong,
                                    title = stringResource(R.string.mama_empty_trips_title),
                                    body = "কোনো টিপ খুঁজে পাওয়া যায়নি।"
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { trip ->
                                val st = trip.statusEnum()
                                val isPending = st == TripStatus.PENDING_APPROVAL
                                TripCard(
                                    trip = trip,
                                    showCallButton = true,
                                    onCall = handleCall,
                                    onSms = handleSms,
                                    onOpenMap = handleOpenMap,
                                    onCopyPhone = handleCopy,
                                    onAdminApprove = if (isPending || st == TripStatus.REJECTED) {
                                        {
                                            viewModel.moderateTrip(
                                                tripId = trip.id,
                                                approve = true,
                                                successMessage = tripApprovedMsg
                                            )
                                        }
                                    } else null,
                                    onAdminReject = if (isPending || st == TripStatus.OPEN) {
                                        { rejectingTrip = trip }
                                    } else null,
                                    onOpenBids = if (st == TripStatus.OPEN) {
                                        { viewModel.openBidsDialog(trip) }
                                    } else null,
                                    bidButtonLabel = stringResource(R.string.action_view_bids),
                                    onOpenChat = if (trip.hasAssignedChat()) {
                                        { onOpenChat(trip) }
                                    } else {
                                        null
                                    },
                                    onEdit = { editingTrip = trip },
                                    onDelete = { deletingTrip = trip }
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                // Driver-Only NID & Photo KYC Verification Management (Admin-only)
                item {
                    val approvedCount = verificationsList.count { it.statusEnum() == VerificationStatus.APPROVED }
                    val blockedCount = verificationsList.count {
                        val s = it.statusEnum()
                        s == VerificationStatus.SUSPENDED || s == VerificationStatus.REJECTED
                    }
                    val kycFilters = listOf(
                        "${stringResource(R.string.admin_kyc_filter_all)} (${verificationsList.size})",
                        "${stringResource(R.string.admin_kyc_filter_pending)} ($pendingKycCount)",
                        "${stringResource(R.string.admin_kyc_filter_approved)} ($approvedCount)",
                        "${stringResource(R.string.admin_kyc_filter_blocked)} ($blockedCount)"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        kycFilters.forEachIndexed { idx, label ->
                            item(key = "kyc_filter_$idx") {
                                FilterChip(
                                    selected = kycStatusFilter == idx,
                                    onClick = { kycStatusFilter = idx },
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("admin_kyc_filter_$idx"),
                                    label = {
                                        Text(
                                            text = label,
                                            fontWeight = if (kycStatusFilter == idx) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
                when (val state = allVerificationsState) {
                    is UiState.Loading -> item { LoadingStateBox() }
                    is UiState.Error -> item { ErrorStateCard(state.message) }
                    is UiState.Success -> {
                        val filtered = state.data
                            .filter { v ->
                                val st = v.statusEnum()
                                val matchesFilter = when (kycStatusFilter) {
                                    1 -> st == VerificationStatus.PENDING
                                    2 -> st == VerificationStatus.APPROVED
                                    3 -> st == VerificationStatus.SUSPENDED || st == VerificationStatus.REJECTED
                                    else -> true
                                }
                                matchesFilter && (
                                    q.isEmpty() ||
                                        v.driverName.lowercase().contains(q) ||
                                        v.simPhone.lowercase().contains(q) ||
                                        v.nidNumber.lowercase().contains(q) ||
                                        v.area.lowercase().contains(q)
                                    )
                            }
                            .sortedBy { v ->
                                when (v.statusEnum()) {
                                    VerificationStatus.PENDING -> 0
                                    VerificationStatus.SUSPENDED -> 1
                                    VerificationStatus.REJECTED -> 2
                                    VerificationStatus.APPROVED -> 3
                                }
                            }
                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Badge,
                                    title = "কোনো ড্রাইভার NID আবেদন নেই",
                                    body = "শুধুমাত্র ড্রাইভার মামারা NID কার্ড ও ছবি জমা দেবেন। জমা দিলেই এখান থেকে অ্যাপ্রুভ, বন্ধ বা বাতিল করতে পারবেন।"
                                )
                            }
                        } else {
                            items(filtered, key = { it.userId.ifBlank { it.id } }) { v ->
                                val targetUid = v.userId.ifBlank { v.id }
                                AdminVerificationReviewCard(
                                    verification = v,
                                    isSubmitting = isSubmitting,
                                    onCall = handleCall,
                                    onSms = handleSms,
                                    onCopy = handleCopy,
                                    onZoomPhoto = { title, b64 -> zoomedPhoto = title to b64 },
                                    onApprove = {
                                        viewModel.reviewDriverVerification(
                                            driverUid = targetUid,
                                            newStatus = VerificationStatus.APPROVED,
                                            adminNote = "",
                                            successMessage = kycUpdatedMsg
                                        )
                                    },
                                    onSuspend = { kycReviewAction = v to VerificationStatus.SUSPENDED },
                                    onReject = { kycReviewAction = v to VerificationStatus.REJECTED }
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                // Admin-Only Customer (Gmail + Phone, NO NID) & Driver Directory
                item {
                    val custCount = directoryContacts.count { it.roleType == ContactRole.CUSTOMER }
                    val drvCount = directoryContacts.count { it.roleType == ContactRole.MAMA }
                    val roleFilters = listOf(
                        "${stringResource(R.string.admin_directory_filter_all)} (${directoryContacts.size})",
                        "${stringResource(R.string.admin_directory_filter_customers)} ($custCount)",
                        "${stringResource(R.string.admin_directory_filter_drivers)} ($drvCount)"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.admin_directory_privacy_note),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            roleFilters.forEachIndexed { idx, label ->
                                item(key = "dir_filter_$idx") {
                                    FilterChip(
                                        selected = directoryRoleFilter == idx,
                                        onClick = { directoryRoleFilter = idx },
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("admin_dir_filter_$idx"),
                                        label = {
                                            Text(
                                                text = label,
                                                fontWeight = if (directoryRoleFilter == idx) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                val visibleContacts = directoryContacts.filter { c ->
                    when (directoryRoleFilter) {
                        1 -> c.roleType == ContactRole.CUSTOMER
                        2 -> c.roleType == ContactRole.MAMA
                        else -> true
                    }
                }
                if (visibleContacts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Contacts,
                            title = stringResource(R.string.admin_empty_numbers),
                            body = "কাস্টমার বা ড্রাইভার সাইন ইন করলে তাদের জিমেইল ও সিম নাম্বার একমাত্র আপনি এখানে দেখতে পারবেন।"
                        )
                    }
                } else {
                    items(visibleContacts, key = { it.id }) { contact ->
                        val drvStatus = if (contact.roleType == ContactRole.MAMA && contact.userUid.isNotBlank()) {
                            verificationByUid[contact.userUid]?.statusEnum()
                        } else {
                            null
                        }
                        DirectoryContactRow(
                            contact = contact,
                            driverVerificationStatus = drvStatus,
                            onOpenDriverNid = if (contact.roleType == ContactRole.MAMA && drvStatus != null) {
                                {
                                    searchQuery = contact.phone
                                    kycStatusFilter = 0
                                    selectedSubTab = 1
                                }
                            } else null,
                            onCall = handleCall,
                            onSms = handleSms,
                            onCopy = handleCopy,
                            onCopyEmail = handleCopyEmail
                        )
                    }
                }
            }

            3 -> {
                // Chat Monitor: Live Support | Direct Customer<->Driver | Trip Chats
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.admin_chat_monitor_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val subTabs = listOf(
                            "${stringResource(R.string.admin_chat_sub_support)} (${supportChatsList.size})",
                            "${stringResource(R.string.admin_chat_sub_direct)} (${directConvsList.size})",
                            "${stringResource(R.string.admin_chat_sub_trip)} (${assignedChatTrips.size})"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            subTabs.forEachIndexed { idx, label ->
                                item(key = "chat_sub_$idx") {
                                    FilterChip(
                                        selected = chatMonitorSubTab == idx,
                                        onClick = { chatMonitorSubTab = idx },
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .testTag("admin_chat_sub_$idx"),
                                        label = {
                                            Text(
                                                text = label,
                                                fontWeight = if (chatMonitorSubTab == idx) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                when (chatMonitorSubTab) {
                    0 -> {
                        when (val st = allSupportChatsState) {
                            is UiState.Loading -> item { LoadingStateBox() }
                            is UiState.Error -> item { ErrorStateCard(st.message) }
                            is UiState.Success -> {
                                val filtered = st.data.filter { c ->
                                    q.isEmpty() ||
                                        c.userName.lowercase().contains(q) ||
                                        c.userPhone.lowercase().contains(q) ||
                                        c.lastMessageText.lowercase().contains(q)
                                }
                                if (filtered.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Filled.SupportAgent,
                                            title = "এখনো কোনো লাইভ সাপোর্ট মেসেজ নেই",
                                            body = "কাস্টমার বা ড্রাইভার সাপোর্টে মেসেজ দিলে সরাসরি এখান থেকে উত্তর দিতে পারবেন।"
                                        )
                                    }
                                } else {
                                    items(filtered, key = { it.userId.ifBlank { it.id } }) { chat ->
                                        AdminSupportChatThreadRow(
                                            chat = chat,
                                            onClick = { onOpenSupportChat(chat) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        when (val st = allDirectConvsState) {
                            is UiState.Loading -> item { LoadingStateBox() }
                            is UiState.Error -> item { ErrorStateCard(st.message) }
                            is UiState.Success -> {
                                val filtered = st.data.filter { c ->
                                    q.isEmpty() ||
                                        c.customerName.lowercase().contains(q) ||
                                        c.driverName.lowercase().contains(q) ||
                                        c.customerPhone.lowercase().contains(q) ||
                                        c.driverPhone.lowercase().contains(q) ||
                                        c.lastMessageText.lowercase().contains(q)
                                }
                                if (filtered.isEmpty()) {
                                    item {
                                        EmptyStateCard(
                                            icon = Icons.Filled.Forum,
                                            title = "কোনো সরাসরি চ্যাট পাওয়া যায়নি",
                                            body = "কাস্টমার ও ড্রাইভারের সরাসরি কথোপকথন এখানে মনিটর করা যাবে।"
                                        )
                                    }
                                } else {
                                    items(filtered, key = { it.id }) { conv ->
                                        AdminDirectChatMonitorRow(
                                            conv = conv,
                                            onClick = { onOpenDirectChat(conv) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        val filtered = assignedChatTrips.filter { t ->
                            q.isEmpty() ||
                                t.customerName.lowercase().contains(q) ||
                                t.assignedMamaName.lowercase().contains(q) ||
                                t.area.lowercase().contains(q) ||
                                t.cargoType.lowercase().contains(q)
                        }
                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.ReceiptLong,
                                    title = "কোনো টিপ চ্যাট পাওয়া যায়নি",
                                    body = "কোনো টিপ এক্সেপ্ট হলে কাস্টমার ও মামার টিপ চ্যাট এখানে দেখা যাবে।"
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { trip ->
                                AdminTripChatMonitorRow(
                                    trip = trip,
                                    onClick = { onOpenChat(trip) }
                                )
                            }
                        }
                    }
                }
            }

            4 -> {
                // Daily / Monthly / Yearly Driver Earnings Leaderboard
                item {
                    DriverEarningsLeaderboardView(
                        dealsState = dealsState,
                        currentUserId = viewModel.currentUserId,
                        showPersonalSummary = false
                    )
                }
            }

            5 -> {
                when (val state = allMamasState) {
                    is UiState.Loading -> item { LoadingStateBox() }
                    is UiState.Error -> item { ErrorStateCard(state.message) }
                    is UiState.Success -> {
                        val filtered = state.data.filter { mama ->
                            q.isEmpty() ||
                                mama.name.lowercase().contains(q) ||
                                mama.phone.lowercase().contains(q) ||
                                mama.area.lowercase().contains(q) ||
                                mama.location.lowercase().contains(q)
                        }
                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.LocalShipping,
                                    title = stringResource(R.string.customer_empty_mamas_title),
                                    body = "উপরের “+ বাটন ফোন মামা যোগ” বাটনে চাপ দিয়ে নতুন মামা রেজিস্টার করুন।"
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { mama ->
                                MamaCard(
                                    mama = mama,
                                    onCall = handleCall,
                                    onSms = handleSms,
                                    onCopyPhone = handleCopy,
                                    onToggleStatus = { nextStatus ->
                                        viewModel.toggleMamaStatus(mama.id, nextStatus, mamaUpdatedMsg)
                                    },
                                    onEdit = { editingMama = mama },
                                    onDelete = { deletingMama = mama }
                                )
                            }
                        }
                    }
                }
            }

            6 -> {
                // Admin-Managed Support / Helpline Service Numbers
                item {
                    Button(
                        onClick = { showAddSupport = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("admin_add_support_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.AddIcCall, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.support_add_button),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                when (val state = allSupportState) {
                    is UiState.Loading -> item { LoadingStateBox() }
                    is UiState.Error -> item { ErrorStateCard(state.message) }
                    is UiState.Success -> {
                        val filtered = state.data.filter { c ->
                            q.isEmpty() ||
                                c.title.lowercase().contains(q) ||
                                c.phone.lowercase().contains(q) ||
                                c.categoryEnum().labelBn.lowercase().contains(q) ||
                                c.note.lowercase().contains(q)
                        }
                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.SupportAgent,
                                    title = stringResource(R.string.support_empty_title),
                                    body = stringResource(R.string.support_empty_admin_body),
                                    actionLabel = stringResource(R.string.support_add_button),
                                    onAction = { showAddSupport = true }
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { contact ->
                                SupportContactCard(
                                    contact = contact,
                                    isAdminMode = true,
                                    onCall = handleCall,
                                    onSms = handleSms,
                                    onCopy = handleCopy,
                                    onToggleActive = { nextActive ->
                                        viewModel.toggleSupportContactActive(
                                            contact.id,
                                            nextActive,
                                            supportUpdatedMsg
                                        )
                                    },
                                    onEdit = { editingSupport = contact },
                                    onDelete = { deletingSupport = contact }
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddButtonMama) {
        MamaFormDialog(
            title = stringResource(R.string.dialog_add_button_mama_title),
            initialMama = null,
            defaultButtonPhone = true,
            isAdminMode = true,
            isSubmitting = isSubmitting,
            onDismiss = { showAddButtonMama = false },
            onSave = { draft ->
                viewModel.registerMama(
                    draft = draft.copy(registeredByAdmin = true),
                    successMessage = mamaRegisteredMsg,
                    onSuccess = { showAddButtonMama = false }
                )
            }
        )
    }

    if (showAddTrip) {
        TripFormDialog(
            title = stringResource(R.string.customer_post_form_title),
            initialTrip = null,
            isAdminMode = true,
            isSubmitting = isSubmitting,
            onDismiss = { showAddTrip = false },
            onSave = { draft ->
                viewModel.createTrip(
                    draft = draft,
                    successMessage = tripPostedMsg,
                    asAdmin = true,
                    onSuccess = { showAddTrip = false }
                )
            }
        )
    }

    editingMama?.let { mama ->
        MamaFormDialog(
            title = stringResource(R.string.dialog_edit_mama_title),
            initialMama = mama,
            isAdminMode = true,
            isSubmitting = isSubmitting,
            onDismiss = { editingMama = null },
            onSave = { draft ->
                viewModel.updateMama(
                    mamaId = mama.id,
                    draft = draft,
                    asAdmin = true,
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

    editingTrip?.let { trip ->
        TripFormDialog(
            title = stringResource(R.string.dialog_edit_trip_title),
            initialTrip = trip,
            isAdminMode = true,
            isSubmitting = isSubmitting,
            onDismiss = { editingTrip = null },
            onSave = { draft ->
                viewModel.updateTrip(
                    tripId = trip.id,
                    draft = draft,
                    asAdmin = true,
                    successMessage = tripUpdatedMsg,
                    onSuccess = { editingTrip = null }
                )
            }
        )
    }

    deletingTrip?.let { trip ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.dialog_delete_trip_title),
            body = stringResource(R.string.dialog_delete_trip_body, trip.pickupLocation, trip.dropLocation),
            isSubmitting = isSubmitting,
            onDismiss = { deletingTrip = null },
            onConfirm = {
                viewModel.deleteTrip(trip.id, tripDeletedMsg)
                deletingTrip = null
            }
        )
    }

    if (showAddSupport) {
        SupportContactFormDialog(
            title = stringResource(R.string.support_dialog_add_title),
            initialContact = null,
            defaultDisplayOrder = supportList.size.toLong(),
            isSubmitting = isSubmitting,
            onDismiss = { showAddSupport = false },
            onSave = { draft ->
                viewModel.createSupportContact(
                    draft = draft,
                    successMessage = supportAddedMsg,
                    onSuccess = { showAddSupport = false }
                )
            }
        )
    }

    editingSupport?.let { contact ->
        SupportContactFormDialog(
            title = stringResource(R.string.support_dialog_edit_title),
            initialContact = contact,
            defaultDisplayOrder = contact.displayOrder,
            isSubmitting = isSubmitting,
            onDismiss = { editingSupport = null },
            onSave = { draft ->
                viewModel.updateSupportContact(
                    contactId = contact.id,
                    draft = draft,
                    successMessage = supportUpdatedMsg,
                    onSuccess = { editingSupport = null }
                )
            }
        )
    }

    deletingSupport?.let { contact ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.dialog_delete_support_title),
            body = stringResource(R.string.dialog_delete_support_body, contact.title, contact.phone),
            isSubmitting = isSubmitting,
            onDismiss = { deletingSupport = null },
            onConfirm = {
                viewModel.deleteSupportContact(contact.id, supportDeletedMsg)
                deletingSupport = null
            }
        )
    }

    if (showChangePinDialog) {
        ChangeAdminPinDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showChangePinDialog = false },
            onSave = { newPin ->
                viewModel.saveAdminPin(
                    newPin = newPin,
                    isUpdate = hasStoredPin,
                    successMessage = pinSavedMsg,
                    onSuccess = { showChangePinDialog = false }
                )
            }
        )
    }

    rejectingTrip?.let { trip ->
        AdminReasonNoteDialog(
            title = stringResource(R.string.admin_action_reject_trip),
            body = "“${trip.pickupLocation} → ${trip.dropLocation}” টিপটি বাতিল করবেন? চাইলে কাস্টমারের জন্য একটি কারণ লিখুন।",
            confirmLabel = stringResource(R.string.admin_action_reject_trip),
            isDestructive = true,
            isSubmitting = isSubmitting,
            onDismiss = { rejectingTrip = null },
            onConfirm = { note ->
                viewModel.moderateTrip(
                    tripId = trip.id,
                    approve = false,
                    adminNote = note,
                    successMessage = tripRejectedMsg,
                    onSuccess = { rejectingTrip = null }
                )
            }
        )
    }

    kycReviewAction?.let { (verification, targetStatus) ->
        val isSuspend = targetStatus == VerificationStatus.SUSPENDED
        val label = if (isSuspend) {
            stringResource(R.string.admin_action_suspend_driver)
        } else {
            stringResource(R.string.admin_action_reject_driver)
        }
        AdminReasonNoteDialog(
            title = "$label • ${verification.driverName}",
            body = if (isSuspend) {
                "এই ড্রাইভারের অ্যাকাউন্ট সাময়িক বন্ধ করবেন? বন্ধ থাকলে তিনি কোনো টিপ এক্সেপ্ট বা বিড করতে পারবেন না।"
            } else {
                "এই NID আবেদনটি বাতিল করবেন? ড্রাইভার সঠিক ছবি/তথ্য দিয়ে আবার জমা দিতে পারবেন।"
            },
            confirmLabel = label,
            isDestructive = true,
            isSubmitting = isSubmitting,
            onDismiss = { kycReviewAction = null },
            onConfirm = { note ->
                viewModel.reviewDriverVerification(
                    driverUid = verification.userId.ifBlank { verification.id },
                    newStatus = targetStatus,
                    adminNote = note,
                    successMessage = kycUpdatedMsg,
                    onSuccess = { kycReviewAction = null }
                )
            }
        )
    }

    zoomedPhoto?.let { (title, base64) ->
        ZoomPhotoDialog(
            title = title,
            base64 = base64,
            onDismiss = { zoomedPhoto = null }
        )
    }
}

@Composable
private fun KpiStatCard(
    value: String,
    label: String,
    bg: Color,
    accent: Color,
    onClick: () -> Unit = {}
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = value,
                fontFamily = DisplayLatinFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent.copy(alpha = 0.85f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DirectoryContactRow(
    contact: DirectoryContact,
    driverVerificationStatus: VerificationStatus? = null,
    onOpenDriverNid: (() -> Unit)? = null,
    onCall: (String) -> Unit,
    onSms: (String) -> Unit,
    onCopy: (String) -> Unit,
    onCopyEmail: (String) -> Unit = {}
) {
    val isMama = contact.roleType == ContactRole.MAMA
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StatusPill(
                    text = if (isMama) {
                        stringResource(R.string.admin_role_mama)
                    } else {
                        stringResource(R.string.admin_role_customer)
                    },
                    containerColor = if (isMama) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    contentColor = if (isMama) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    }
                )
                if (isMama) {
                    val nidBg = when (driverVerificationStatus) {
                        VerificationStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer
                        VerificationStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer
                        VerificationStatus.SUSPENDED, VerificationStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer
                        null -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val nidFg = when (driverVerificationStatus) {
                        VerificationStatus.APPROVED -> MaterialTheme.colorScheme.onPrimaryContainer
                        VerificationStatus.PENDING -> MaterialTheme.colorScheme.onTertiaryContainer
                        VerificationStatus.SUSPENDED, VerificationStatus.REJECTED -> MaterialTheme.colorScheme.onErrorContainer
                        null -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    StatusPill(
                        text = driverVerificationStatus?.labelBn ?: stringResource(R.string.admin_nid_not_submitted_pill),
                        containerColor = nidBg,
                        contentColor = nidFg,
                        icon = if (driverVerificationStatus == VerificationStatus.APPROVED) Icons.Filled.VerifiedUser else Icons.Filled.Badge
                    )
                } else {
                    StatusPill(
                        text = stringResource(R.string.admin_no_nid_needed_pill),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (contact.phoneType == PhoneType.BUTTON_PHONE) {
                    StatusPill(
                        text = stringResource(R.string.badge_button_phone),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        icon = Icons.Filled.Dialpad
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (contact.phone.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = contact.phone,
                                fontFamily = DisplayLatinFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            SimOperatorBadge(contact.phone)
                        }
                    }
                    Text(
                        text = "${contact.area} • ${contact.subtitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (contact.phone.isNotBlank()) {
                    IconButton(
                        onClick = { onCopy(contact.phone) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy_number),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onSms(contact.phone) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Sms,
                            contentDescription = stringResource(R.string.action_offline_sms),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = { onCall(contact.phone) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = stringResource(R.string.action_call),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (contact.email.isNotBlank() || onOpenDriverNid != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (contact.email.isNotBlank()) {
                        Surface(
                            onClick = { onCopyEmail(contact.email) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Email,
                                    contentDescription = stringResource(R.string.action_copy_email),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = contact.email,
                                    fontFamily = DisplayLatinFontFamily,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    if (onOpenDriverNid != null) {
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = onOpenDriverNid,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 36.dp)
                        ) {
                            Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.admin_quick_open_nid),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangeAdminPinDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val tooShort = stringResource(R.string.admin_pin_too_short)
    val mismatch = stringResource(R.string.admin_pin_mismatch)

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.admin_pin_change_button),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it; errorMsg = null },
                    label = { Text(stringResource(R.string.admin_pin_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it; errorMsg = null },
                    label = { Text(stringResource(R.string.admin_pin_confirm_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    when {
                        newPin.trim().length < 4 -> errorMsg = tooShort
                        newPin.trim() != confirmPin.trim() -> errorMsg = mismatch
                        else -> onSave(newPin.trim())
                    }
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
