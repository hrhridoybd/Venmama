package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutWithCleanup
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.UserSimProfile
import com.example.data.VanMamaRepository
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.OptimizedDrawableImage
import com.example.ui.components.RickshawAccentBar
import com.example.ui.components.SimOperatorBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.TripBidsDialog
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerScreen
import com.example.ui.screens.DirectChatScreen
import com.example.ui.screens.LiveSupportChatScreen
import com.example.ui.screens.MamaScreen
import com.example.ui.screens.MessengerInboxScreen
import com.example.ui.screens.SimRegistrationScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.TripChatScreen
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.ui.theme.VanMamaTheme
import com.example.viewmodel.VanMamaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppDestination(
    val routeId: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    CUSTOMER(
        routeId = "customer_screen",
        labelRes = R.string.nav_customer,
        selectedIcon = Icons.Filled.ShoppingBag,
        unselectedIcon = Icons.Outlined.ShoppingBag,
        testTag = "nav_customer"
    ),
    MAMA(
        routeId = "mama_screen",
        labelRes = R.string.nav_mama,
        selectedIcon = Icons.Filled.LocalShipping,
        unselectedIcon = Icons.Outlined.LocalShipping,
        testTag = "nav_mama"
    ),
    MESSAGES(
        routeId = "messenger_screen",
        labelRes = R.string.nav_messages,
        selectedIcon = Icons.AutoMirrored.Filled.Chat,
        unselectedIcon = Icons.AutoMirrored.Outlined.Chat,
        testTag = "nav_messages"
    ),
    SUPPORT(
        routeId = "support_screen",
        labelRes = R.string.nav_support,
        selectedIcon = Icons.Filled.SupportAgent,
        unselectedIcon = Icons.Outlined.SupportAgent,
        testTag = "nav_support"
    ),
    ADMIN(
        routeId = "admin_screen",
        labelRes = R.string.nav_admin,
        selectedIcon = Icons.Filled.AdminPanelSettings,
        unselectedIcon = Icons.Outlined.AdminPanelSettings,
        testTag = "nav_admin"
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VanMamaTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val auth = remember { Firebase.auth }
    val authFlow = remember(auth) { auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(
        initialValue = auth.currentUser
    )
    var selectedAuthRole by rememberSaveable { mutableStateOf(UserRole.CUSTOMER) }
    var userPickedAuthRole by rememberSaveable { mutableStateOf(false) }
    var isAdminLoginMode by rememberSaveable { mutableStateOf(false) }
    var authErrorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val user = currentUser

    if (user == null) {
        AuthScreen(
            selectedRole = selectedAuthRole,
            onSelectRole = { role ->
                selectedAuthRole = role
                userPickedAuthRole = true
                isAdminLoginMode = false
            },
            onAuthSuccess = {},
            isAdminLoginMode = isAdminLoginMode,
            onSelectAdminLogin = { enabled ->
                isAdminLoginMode = enabled
                if (enabled) userPickedAuthRole = false
            },
            externalErrorMessage = authErrorMessage,
            onClearExternalError = { authErrorMessage = null }
        )
    } else {
        key(user.uid) {
            AuthenticatedVanMamaShell(
                user = user,
                preferredRole = selectedAuthRole,
                userPickedAuthRole = userPickedAuthRole,
                adminLoginRequested = isAdminLoginMode,
                onAdminLoginRejected = { msg ->
                    authErrorMessage = msg
                    isAdminLoginMode = true
                    userPickedAuthRole = false
                },
                onSignedOut = {
                    userPickedAuthRole = false
                    isAdminLoginMode = false
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedVanMamaShell(
    user: FirebaseUser,
    preferredRole: UserRole,
    userPickedAuthRole: Boolean,
    adminLoginRequested: Boolean,
    onAdminLoginRejected: (String) -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val uid = user.uid
    val email = user.email
    val emailVerified = user.isEmailVerified
    val displayName = user.displayName.orEmpty().trim()

    val viewModel: VanMamaViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                VanMamaViewModel(
                    repository = VanMamaRepository(db),
                    currentUserId = uid,
                    currentUserEmail = email,
                    isEmailVerified = emailVerified,
                    currentDisplayName = displayName
                )
            }
        }
    )

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val simProfileState by viewModel.userSimProfile.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val totalChatCount by viewModel.totalChatCount.collectAsStateWithLifecycle()
    val activeChatTrip by viewModel.activeChatTrip.collectAsStateWithLifecycle()
    val activeDirectConversation by viewModel.activeDirectConversation.collectAsStateWithLifecycle()
    val activeSupportChat by viewModel.activeSupportChat.collectAsStateWithLifecycle()
    val activeSupportMessages by viewModel.activeSupportMessages.collectAsStateWithLifecycle()
    val activeBidsTrip by viewModel.activeBidsTrip.collectAsStateWithLifecycle()
    val activeTripBids by viewModel.activeTripBids.collectAsStateWithLifecycle()
    val isDriverApproved by viewModel.isDriverApproved.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.CUSTOMER) }
    var didApplyInitialRoleTab by rememberSaveable { mutableStateOf(false) }
    var isEditingSimProfile by rememberSaveable { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var adminRequestedTab by rememberSaveable { mutableIntStateOf(0) }

    val simSavedMsg = stringResource(R.string.sim_reg_saved_msg)
    val bidSubmittedMsg = stringResource(R.string.msg_bid_submitted)
    val bidCounteredMsg = stringResource(R.string.msg_bid_countered)
    val bidAcceptedMsg = stringResource(R.string.msg_bid_accepted)
    val bidRejectedMsg = stringResource(R.string.msg_bid_rejected)
    val bidWithdrawnMsg = stringResource(R.string.msg_bid_withdrawn)
    val adminNotAuthorizedMsg = stringResource(R.string.auth_admin_not_authorized)

    // If user explicitly chose top "Admin Login" with a non-admin Gmail, sign out cleanly with message
    LaunchedEffect(adminLoginRequested, viewModel.isAdminAccount) {
        if (adminLoginRequested && !viewModel.isAdminAccount) {
            onAdminLoginRejected(adminNotAuthorizedMsg)
            signOutWithCleanup(credentialManager, scope)
        }
    }
    if (adminLoginRequested && !viewModel.isAdminAccount) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                LoadingStateBox()
            }
        }
        return
    }

    // Backfill verified Gmail into existing /users/{uid} profiles so Admin can view customer Gmail + phone
    LaunchedEffect(simProfileState, email) {
        val loaded = (simProfileState as? UiState.Success)?.data
        if (loaded != null && !email.isNullOrBlank() && loaded.email.isBlank()) {
            viewModel.syncUserEmailIfMissing()
        }
    }

    // Pick initial destination once based on top Admin Login, AuthScreen role selection, or saved SIM role
    LaunchedEffect(simProfileState, adminLoginRequested, viewModel.isAdminAccount) {
        if (!didApplyInitialRoleTab) {
            if (adminLoginRequested && viewModel.isAdminAccount) {
                currentDestination = AppDestination.ADMIN
                didApplyInitialRoleTab = true
            } else {
                val loaded = (simProfileState as? UiState.Success)?.data
                if (loaded != null) {
                    val effectiveRole = if (userPickedAuthRole) preferredRole else loaded.roleEnum()
                    currentDestination = if (effectiveRole == UserRole.MAMA) {
                        AppDestination.MAMA
                    } else {
                        AppDestination.CUSTOMER
                    }
                    didApplyInitialRoleTab = true
                }
            }
        }
    }

    when (val profileUi = simProfileState) {
        is UiState.Loading -> {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingStateBox()
                }
            }
            return
        }

        is UiState.Error -> {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ErrorStateCard(profileUi.message)
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { signOutWithCleanup(credentialManager, scope) },
                        modifier = Modifier.testTag("error_sign_out_button")
                    ) {
                        Text(stringResource(R.string.auth_sign_out))
                    }
                }
            }
            return
        }

        is UiState.Success -> {
            val loadedSimProfile = profileUi.data
            val bypassSimForAdmin = loadedSimProfile == null && adminLoginRequested && viewModel.isAdminAccount

            // Mandatory 1-step Bangladeshi SIM Number Registration after first Google login
            // for Customer & Driver (zero NID for Customers). Verified Admin entering via
            // top "Admin Login" goes straight to the Admin Panel without a SIM gate.
            if ((loadedSimProfile == null && !bypassSimForAdmin) || isEditingSimProfile) {
                if (loadedSimProfile != null || bypassSimForAdmin) {
                    BackHandler { isEditingSimProfile = false }
                }
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { _ ->
                    SimRegistrationScreen(
                        initialProfile = loadedSimProfile,
                        defaultName = displayName,
                        preferredRole = if (userPickedAuthRole) preferredRole else (loadedSimProfile?.roleEnum() ?: preferredRole),
                        userEmail = email.orEmpty(),
                        isSubmitting = isSubmitting,
                        onSave = { draft ->
                            val wasFirstTime = loadedSimProfile == null
                            viewModel.saveSimProfile(
                                draft = draft,
                                isUpdate = !wasFirstTime,
                                successMessage = simSavedMsg,
                                onSuccess = {
                                    isEditingSimProfile = false
                                    if (wasFirstTime) {
                                        currentDestination = if (adminLoginRequested && viewModel.isAdminAccount) {
                                            AppDestination.ADMIN
                                        } else if (draft.role == UserRole.MAMA) {
                                            AppDestination.MAMA
                                        } else {
                                            AppDestination.CUSTOMER
                                        }
                                        didApplyInitialRoleTab = true
                                    }
                                }
                            )
                        },
                        onCancel = if (loadedSimProfile != null || bypassSimForAdmin) {
                            { isEditingSimProfile = false }
                        } else {
                            null
                        }
                    )
                }
                return
            }

            val simProfile = loadedSimProfile ?: UserSimProfile(
                id = uid,
                userId = uid,
                email = email.orEmpty(),
                name = displayName.ifBlank { "অ্যাডমিন" },
                simPhone = "",
                role = UserRole.CUSTOMER.wireValue,
                area = "ঢাকা"
            )

            // Full-screen private 1-on-1 offline-ready chat thread overlays
            val openedTrip = activeChatTrip
            if (openedTrip != null) {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { _ ->
                    TripChatScreen(
                        trip = openedTrip,
                        viewModel = viewModel,
                        onBack = { viewModel.closeChat() }
                    )
                }
                return
            }

            val openedDirect = activeDirectConversation
            if (openedDirect != null) {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { _ ->
                    DirectChatScreen(
                        conversation = openedDirect,
                        viewModel = viewModel,
                        onBack = { viewModel.closeChat() }
                    )
                }
                return
            }

            val openedSupport = activeSupportChat
            if (openedSupport != null) {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { _ ->
                    LiveSupportChatScreen(
                        chat = openedSupport,
                        messagesState = activeSupportMessages,
                        currentUserId = viewModel.currentUserId,
                        isAdminViewer = viewModel.isAdminAccount,
                        onBack = { viewModel.closeChat() },
                        onSendMessage = { text, onSent ->
                            viewModel.sendSupportMessage(openedSupport, text, onSent)
                        },
                        onFeedback = { viewModel.postMessage(it) }
                    )
                }
                return
            }

            // Strict Exclusive Role Isolation: opposite role tab is NEVER rendered!
            val lockedRole = if (userPickedAuthRole) preferredRole else simProfile.roleEnum()
            val visibleDestinations = remember(lockedRole, viewModel.isAdminAccount) {
                buildList {
                    add(if (lockedRole == UserRole.MAMA) AppDestination.MAMA else AppDestination.CUSTOMER)
                    add(AppDestination.MESSAGES)
                    add(AppDestination.SUPPORT)
                    if (viewModel.isAdminAccount) {
                        add(AppDestination.ADMIN)
                    }
                }
            }
            val homeDestination = visibleDestinations.first()
            val activeDestination = if (currentDestination in visibleDestinations) {
                currentDestination
            } else {
                homeDestination
            }
            LaunchedEffect(visibleDestinations, currentDestination) {
                if (currentDestination !in visibleDestinations) {
                    currentDestination = homeDestination
                }
            }

            BackHandler(enabled = activeDestination != homeDestination) {
                currentDestination = homeDestination
            }

            val openChatCallback: (com.example.data.Trip) -> Unit = { trip ->
                viewModel.openChatForTrip(trip)
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        VanMamaTopHeader(
                            userDisplayName = simProfile.name.ifBlank { displayName.ifEmpty { email.orEmpty() } },
                            simProfile = simProfile,
                            userEmail = email.orEmpty(),
                            isAdminAccount = viewModel.isAdminAccount,
                            isOnAdminScreen = activeDestination == AppDestination.ADMIN,
                            isOnSupportScreen = activeDestination == AppDestination.SUPPORT,
                            onAdminClick = { currentDestination = AppDestination.ADMIN },
                            onSupportClick = { currentDestination = AppDestination.SUPPORT },
                            onAccountClick = { showAccountDialog = true }
                        )
                    },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                tonalElevation = 2.dp
                            ) {
                                visibleDestinations.forEach { dest ->
                                    val selected = activeDestination == dest
                                    val badgeCount = if (dest == AppDestination.MESSAGES) totalChatCount else 0
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentDestination = dest },
                                        modifier = Modifier.testTag(dest.testTag),
                                        icon = {
                                            DestinationIconWithBadge(
                                                dest = dest,
                                                selected = selected,
                                                badgeCount = badgeCount
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(Modifier.height(12.dp))
                                visibleDestinations.forEach { dest ->
                                    val selected = activeDestination == dest
                                    val badgeCount = if (dest == AppDestination.MESSAGES) totalChatCount else 0
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentDestination = dest },
                                        modifier = Modifier.testTag(dest.testTag),
                                        icon = {
                                            DestinationIconWithBadge(
                                                dest = dest,
                                                selected = selected,
                                                badgeCount = badgeCount
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                        )
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val contentModifier = Modifier
                                .widthIn(max = 760.dp)
                                .fillMaxSize()

                            when (activeDestination) {
                                AppDestination.CUSTOMER -> CustomerScreen(
                                    viewModel = viewModel,
                                    simProfile = simProfile,
                                    onOpenChat = openChatCallback,
                                    modifier = contentModifier
                                )
                                AppDestination.MAMA -> MamaScreen(
                                    viewModel = viewModel,
                                    simProfile = simProfile,
                                    onOpenChat = openChatCallback,
                                    modifier = contentModifier
                                )
                                AppDestination.MESSAGES -> MessengerInboxScreen(
                                    viewModel = viewModel,
                                    onOpenThread = openChatCallback,
                                    onOpenDirectThread = { conv -> viewModel.openDirectConversation(conv) },
                                    modifier = contentModifier
                                )
                                AppDestination.SUPPORT -> SupportScreen(
                                    viewModel = viewModel,
                                    onOpenAdminChats = if (viewModel.isAdminAccount) {
                                        {
                                            adminRequestedTab = 3
                                            currentDestination = AppDestination.ADMIN
                                        }
                                    } else null,
                                    modifier = contentModifier
                                )
                                AppDestination.ADMIN -> AdminScreen(
                                    viewModel = viewModel,
                                    onOpenChat = openChatCallback,
                                    onOpenDirectChat = { conv -> viewModel.openDirectConversation(conv) },
                                    onOpenSupportChat = { chat -> viewModel.openSupportChat(chat) },
                                    initialTabIndex = adminRequestedTab,
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }

            // Global single-instance Trip Bidding & Counter-Offer Negotiation Dialog
            val bidsTrip = activeBidsTrip
            if (bidsTrip != null) {
                TripBidsDialog(
                    trip = bidsTrip,
                    bidsState = activeTripBids,
                    currentUserId = viewModel.currentUserId,
                    isAdmin = viewModel.isAdminAccount,
                    isDriverApproved = isDriverApproved,
                    driverDefaultName = simProfile.name.ifBlank { displayName },
                    driverDefaultPhone = simProfile.simPhone,
                    driverDefaultArea = simProfile.area.ifBlank { bidsTrip.area },
                    isSubmitting = isSubmitting,
                    onDismiss = { viewModel.closeBidsDialog() },
                    onSubmitBid = { draft, existsAlready ->
                        viewModel.submitOrUpdateBid(
                            trip = bidsTrip,
                            draft = draft,
                            existsAlready = existsAlready,
                            successMessage = bidSubmittedMsg
                        )
                    },
                    onWithdrawBid = {
                        viewModel.withdrawBid(bidsTrip.id, bidWithdrawnMsg)
                    },
                    onCounterBid = { driverUid, counterFare, note ->
                        viewModel.counterBid(
                            tripId = bidsTrip.id,
                            driverUid = driverUid,
                            counterFareBdt = counterFare,
                            note = note,
                            successMessage = bidCounteredMsg
                        )
                    },
                    onRejectBid = { driverUid ->
                        viewModel.rejectBid(bidsTrip.id, driverUid, bidRejectedMsg)
                    },
                    onAcceptBidAsCustomer = { bid ->
                        viewModel.acceptBidAsCustomer(
                            trip = bidsTrip,
                            bid = bid,
                            successMessage = bidAcceptedMsg,
                            onSuccess = { assignedTrip -> viewModel.openChatForTrip(assignedTrip) }
                        )
                    },
                    onAcceptCounterBidAsDriver = { bid ->
                        viewModel.acceptCounterBidAsDriver(
                            trip = bidsTrip,
                            bid = bid,
                            successMessage = bidAcceptedMsg,
                            onSuccess = { assignedTrip -> viewModel.openChatForTrip(assignedTrip) }
                        )
                    },
                    onOpenDirectChatWithBid = { bid ->
                        viewModel.openDirectChatWithBidDriver(bidsTrip, bid)
                    },
                    onOpenDirectChatWithCustomer = {
                        viewModel.closeBidsDialog()
                        viewModel.openDirectChatWithTripCustomer(bidsTrip)
                    },
                    onFeedback = { viewModel.postMessage(it) }
                )
            }

            if (showAccountDialog) {
                AccountAndSimDialog(
                    simProfile = simProfile,
                    lockedRole = lockedRole,
                    displayName = displayName,
                    email = email,
                    isAdminAccount = viewModel.isAdminAccount,
                    onEditSim = {
                        showAccountDialog = false
                        isEditingSimProfile = true
                    },
                    onSignOut = {
                        showAccountDialog = false
                        viewModel.closeBidsDialog()
                        viewModel.closeChat()
                        viewModel.lockAdmin()
                        onSignedOut()
                        signOutWithCleanup(credentialManager, scope)
                    },
                    onDismiss = { showAccountDialog = false }
                )
            }
        }
    }
}

@Composable
private fun DestinationIconWithBadge(
    dest: AppDestination,
    selected: Boolean,
    badgeCount: Int
) {
    val icon: @Composable () -> Unit = {
        Icon(
            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
            contentDescription = stringResource(dest.labelRes)
        )
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        fontFamily = DisplayLatinFontFamily,
                        fontSize = 10.sp
                    )
                }
            }
        ) {
            icon()
        }
    } else {
        icon()
    }
}

@Composable
private fun AccountAndSimDialog(
    simProfile: UserSimProfile,
    lockedRole: UserRole,
    displayName: String,
    email: String?,
    isAdminAccount: Boolean,
    onEditSim: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.auth_account),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = simProfile.name.ifBlank { displayName.ifBlank { "ব্যবহারকারী" } },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SimCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = simProfile.simPhone.ifBlank { "সিম যুক্ত করা হয়নি" },
                                fontFamily = DisplayLatinFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (simProfile.simPhone.isNotBlank()) {
                                SimOperatorBadge(simProfile.simPhone)
                            }
                        }
                        Text(
                            text = "${lockedRole.labelBn} • ${simProfile.area} (${simProfile.phoneTypeEnum().labelBn})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.sim_role_locked_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilledTonalButton(
                    onClick = onEditSim,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_sim_profile_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.sim_reg_edit_cta))
                }

                if (!email.isNullOrBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = email,
                        fontFamily = DisplayLatinFontFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isAdminAccount) {
                    StatusPill(
                        text = stringResource(R.string.auth_admin_badge),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        icon = Icons.Filled.AdminPanelSettings
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSignOut,
                modifier = Modifier.testTag("sign_out_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.auth_sign_out))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun VanMamaTopHeader(
    userDisplayName: String,
    simProfile: UserSimProfile,
    userEmail: String,
    isAdminAccount: Boolean,
    isOnAdminScreen: Boolean,
    isOnSupportScreen: Boolean,
    onAdminClick: () -> Unit,
    onSupportClick: () -> Unit,
    onAccountClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            RickshawAccentBar()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    OptimizedDrawableImage(
                        resId = R.drawable.ic_vanmama_mark_1796751079883,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        maxWidthPx = 160,
                        maxHeightPx = 160,
                        placeholderColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "VanMama",
                                fontFamily = DisplayLatinFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = " • ${stringResource(R.string.brand_bangla)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SimCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (simProfile.simPhone.isNotBlank()) {
                                    "${simProfile.operatorEnum().shortLabel} ${simProfile.simPhone}"
                                } else {
                                    userEmail.ifBlank { stringResource(R.string.auth_admin_badge) }
                                },
                                fontFamily = DisplayLatinFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isAdminAccount) {
                    IconButton(
                        onClick = onAdminClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("header_admin_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isOnAdminScreen) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = stringResource(R.string.cd_open_admin),
                                tint = if (isOnAdminScreen) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onSupportClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("header_support_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isOnSupportScreen) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SupportAgent,
                            contentDescription = stringResource(R.string.cd_open_support),
                            tint = if (isOnSupportScreen) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onAccountClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("account_menu_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isAdminAccount) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userDisplayName.trim().take(1).uppercase().ifEmpty { "U" },
                            fontFamily = DisplayLatinFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (isAdminAccount) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    }
                }
            }
        }
    }
}
