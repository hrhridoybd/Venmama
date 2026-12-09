package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ChatMessageItem
import com.example.data.DirectConversation
import com.example.data.QUICK_CHAT_REPLIES_BN
import com.example.data.Trip
import com.example.data.TripStatus
import com.example.data.UiState
import com.example.data.formatClockTime
import com.example.data.formatRelativeTimeBn
import com.example.data.formatTaka
import com.example.data.openLocationInMaps
import com.example.data.openPhoneDialer
import com.example.data.openSmsComposer
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.FareOfferQuickDialog
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.RickshawAccentBar
import com.example.ui.components.SegmentedTabRow
import com.example.ui.components.SimOperatorBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.VideoCallOptionsDialog
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.viewmodel.VanMamaViewModel

/**
 * Private 1-on-1 Messenger inbox.
 * Intentionally contains ZERO online/offline presence indicators, last-seen timestamps,
 * or read receipts so neither party can see whether the other is online or offline.
 */
@Composable
fun MessengerInboxScreen(
    viewModel: VanMamaViewModel,
    onOpenThread: (Trip) -> Unit,
    onOpenDirectThread: (DirectConversation) -> Unit,
    modifier: Modifier = Modifier
) {
    val threads by viewModel.chatThreads.collectAsStateWithLifecycle()
    val directThreads by viewModel.directConversations.collectAsStateWithLifecycle()
    var selectedFilter by rememberSaveable { mutableIntStateOf(0) }

    val showDirect = selectedFilter == 0 || selectedFilter == 1
    val showTrips = selectedFilter == 0 || selectedFilter == 2

    val combinedEmpty = when (selectedFilter) {
        1 -> directThreads.isEmpty()
        2 -> threads.isEmpty()
        else -> directThreads.isEmpty() && threads.isEmpty()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("messenger_inbox_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.chat_list_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                StatusPill(
                    text = stringResource(R.string.chat_privacy_chip),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    icon = Icons.Filled.VisibilityOff
                )
            }
        }

        // Stealth privacy + offline queue info banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.chat_privacy_banner),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // 3-segment filter: All | Direct 1-on-1 Chats | Accepted Trip Chats
        item {
            val allCount = directThreads.size + threads.size
            SegmentedTabRow(
                tabs = listOf(
                    "${stringResource(R.string.chat_tab_all)} ($allCount)" to Icons.Filled.Forum,
                    "${stringResource(R.string.chat_tab_direct)} (${directThreads.size})" to Icons.Filled.Person,
                    "${stringResource(R.string.chat_tab_trips)} (${threads.size})" to Icons.Filled.LocalShipping
                ),
                selectedIndex = selectedFilter,
                onSelect = { selectedFilter = it },
                testTagPrefix = "messenger_filter"
            )
        }

        if (combinedEmpty) {
            item {
                Spacer(Modifier.height(12.dp))
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.Chat,
                    title = stringResource(R.string.chat_empty_list_title),
                    body = stringResource(R.string.chat_empty_list_body)
                )
            }
        } else {
            if (showDirect && directThreads.isNotEmpty()) {
                if (selectedFilter == 0) {
                    item(key = "header_direct_chats") {
                        Text(
                            text = "${stringResource(R.string.chat_tab_direct)} (${directThreads.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                items(directThreads, key = { "dm_${it.id}" }) { conv ->
                    DirectConversationCard(
                        conversation = conv,
                        viewerUid = viewModel.currentUserId,
                        onClick = { onOpenDirectThread(conv) }
                    )
                }
            }

            if (showTrips && threads.isNotEmpty()) {
                if (selectedFilter == 0) {
                    item(key = "header_trip_chats") {
                        Text(
                            text = "${stringResource(R.string.chat_tab_trips)} (${threads.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
                items(threads, key = { "trip_${it.id}" }) { trip ->
                    ChatThreadCard(
                        trip = trip,
                        viewerUid = viewModel.currentUserId,
                        onClick = { onOpenThread(trip) }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ChatThreadCard(
    trip: Trip,
    viewerUid: String,
    onClick: () -> Unit
) {
    val viewerIsCustomer = trip.userId == viewerUid
    val counterpartName = if (viewerIsCustomer) {
        trip.assignedMamaName.ifBlank { "ভ্যান মামা" }
    } else {
        trip.customerName.ifBlank { "কাস্টমার" }
    }
    val counterpartPhone = if (viewerIsCustomer) {
        trip.assignedMamaPhone.ifBlank { trip.customerPhone }
    } else {
        trip.customerPhone
    }
    val roleLabel = if (viewerIsCustomer) {
        stringResource(R.string.admin_role_mama)
    } else {
        stringResource(R.string.admin_role_customer)
    }
    val status = trip.statusEnum()
    val (statusBg, statusFg) = when (status) {
        TripStatus.PENDING_APPROVAL -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        TripStatus.ASSIGNED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        TripStatus.COMPLETED -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
        TripStatus.CANCELLED, TripStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        TripStatus.OPEN -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_thread_card_${trip.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (status == TripStatus.ASSIGNED) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Intentionally NO online presence dot on avatar
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = counterpartName.trim().take(1).ifEmpty { "চ" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = counterpartName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StatusPill(
                            text = roleLabel,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = counterpartPhone,
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        SimOperatorBadge(counterpartPhone)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(
                        text = formatTaka(trip.fareBdt),
                        fontFamily = DisplayLatinFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${trip.pickupLocation} → ${trip.dropLocation}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        text = status.labelBn,
                        containerColor = statusBg,
                        contentColor = statusFg
                    )
                    StatusPill(
                        text = stringResource(R.string.chat_privacy_chip),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        icon = Icons.Filled.VisibilityOff
                    )
                }
                Text(
                    text = formatRelativeTimeBn(trip.updatedAt ?: trip.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Full-screen private 1-on-1 offline-ready chat thread for an accepted trip.
 * - Offline messages queue automatically in Firestore persistent cache and show a subtle clock icon.
 * - Direct zero-permission SIM SMS fallback button (`smsto:`) works even with zero internet or button phones.
 * - Zero online/offline status, zero typing indicators, zero read receipts.
 */
@Composable
fun TripChatScreen(
    trip: Trip,
    viewModel: VanMamaViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val messagesState by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    val threads by viewModel.chatThreads.collectAsStateWithLifecycle()
    val liveTrip = remember(trip, threads) {
        threads.firstOrNull { it.id == trip.id } ?: trip
    }

    var inputText by rememberSaveable(liveTrip.id) { mutableStateOf("") }
    var showVideoDialog by remember { mutableStateOf(false) }
    var showFareOfferDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val dialerErrorMsg = stringResource(R.string.msg_dialer_unavailable)
    val smsErrorMsg = stringResource(R.string.msg_sms_unavailable)
    val mapErrorMsg = stringResource(R.string.msg_map_unavailable)

    val viewerIsCustomer = liveTrip.userId == viewModel.currentUserId
    val counterpartName = when {
        viewerIsCustomer -> liveTrip.assignedMamaName.ifBlank { "ভ্যান মামা" }
        liveTrip.assignedMamaUid == viewModel.currentUserId -> liveTrip.customerName.ifBlank { "কাস্টমার" }
        else -> "${liveTrip.customerName} ↔ ${liveTrip.assignedMamaName.ifBlank { "মামা" }}"
    }
    val counterpartPhone = when {
        viewerIsCustomer -> liveTrip.assignedMamaPhone.ifBlank { liveTrip.customerPhone }
        else -> liveTrip.customerPhone
    }

    val messageList = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messageList.size) {
        if (messageList.isNotEmpty()) {
            listState.animateScrollToItem(messageList.size)
        }
    }

    val sendCurrentMessage = {
        val trimmed = inputText.trim()
        if (trimmed.isNotEmpty()) {
            inputText = ""
            viewModel.sendChatMessage(liveTrip, trimmed)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Header with zero online/offline indicator
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.statusBarsPadding()) {
                RickshawAccentBar()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.chat_back_cd)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = counterpartName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${stringResource(R.string.chat_privacy_chip)} • $counterpartPhone",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = { showVideoDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = stringResource(R.string.action_video_call),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    IconButton(
                        onClick = {
                            if (!openPhoneDialer(context, counterpartPhone)) {
                                viewModel.postMessage(dialerErrorMsg)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = stringResource(R.string.action_call),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = {
                            val prefill = "VanMama টিপ (${liveTrip.area}): "
                            if (!openSmsComposer(context, counterpartPhone, prefill)) {
                                viewModel.postMessage(smsErrorMsg)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_sms_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Sms,
                            contentDescription = stringResource(R.string.action_offline_sms),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                // Compact Trip Route & Fare Bar
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${liveTrip.pickupLocation} → ${liveTrip.dropLocation}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${liveTrip.cargoType} • ${formatTaka(liveTrip.fareBdt)} (${liveTrip.fareTypeEnum().labelBn})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            onClick = {
                                val label = "${liveTrip.pickupLocation}, ${liveTrip.area}"
                                if (!openLocationInMaps(context, label, liveTrip.pickupLat, liveTrip.pickupLng)) {
                                    viewModel.postMessage(mapErrorMsg)
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("chat_map_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Map,
                                    contentDescription = stringResource(R.string.action_open_map),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.action_open_map),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Messages stream
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = messagesState) {
                is UiState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingStateBox()
                }
                is UiState.Error -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorStateCard(state.message)
                }
                is UiState.Success -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                            .testTag("chat_messages_list"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "privacy_notice") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.chat_privacy_banner),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (state.data.isEmpty()) {
                            item(key = "empty_thread") {
                                Spacer(Modifier.height(20.dp))
                                EmptyStateCard(
                                    icon = Icons.Filled.Lock,
                                    title = stringResource(R.string.chat_empty_thread_title),
                                    body = stringResource(R.string.chat_empty_thread_body)
                                )
                            }
                        } else {
                            items(state.data, key = { it.message.id }) { item ->
                                ChatBubbleRow(
                                    item = item,
                                    isMine = item.message.senderUid == viewModel.currentUserId
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Quick Replies + Message Input Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "fare_offer_chip") {
                        SuggestionChip(
                            onClick = { showFareOfferDialog = true },
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.LocalOffer,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.action_send_fare_offer),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("trip_chat_fare_offer_chip")
                        )
                    }
                    items(QUICK_CHAT_REPLIES_BN) { quickReply ->
                        SuggestionChip(
                            onClick = { inputText = quickReply },
                            label = {
                                Text(
                                    text = quickReply,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { if (it.length <= 500) inputText = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input"),
                        placeholder = {
                            Text(
                                text = stringResource(R.string.chat_input_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(22.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(onSend = { sendCurrentMessage() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )

                    FilledIconButton(
                        onClick = sendCurrentMessage,
                        enabled = inputText.trim().isNotEmpty(),
                        modifier = Modifier
                            .size(50.dp)
                            .heightIn(min = 48.dp)
                            .testTag("chat_send_button"),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.action_send_message),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }

    if (showVideoDialog) {
        VideoCallOptionsDialog(
            peerName = counterpartName,
            peerPhone = counterpartPhone,
            topicHint = "${liveTrip.area} • ${liveTrip.cargoType}",
            onDismiss = { showVideoDialog = false },
            onFeedback = { viewModel.postMessage(it) }
        )
    }

    if (showFareOfferDialog) {
        FareOfferQuickDialog(
            initialFareBdt = liveTrip.effectiveFareBdt(),
            onDismiss = { showFareOfferDialog = false },
            onSendOffer = { formatted -> viewModel.sendChatMessage(liveTrip, formatted) }
        )
    }
}

@Composable
private fun ChatBubbleRow(
    item: ChatMessageItem,
    isMine: Boolean
) {
    val msg = item.message
    PrivateChatBubble(
        senderName = msg.senderName,
        senderRole = msg.senderRole,
        text = msg.text,
        clockTime = formatClockTime(msg.createdAt),
        pendingLocalSync = item.pendingLocalSync,
        isMine = isMine
    )
}

@Composable
internal fun PrivateChatBubble(
    senderName: String,
    senderRole: String,
    text: String,
    clockTime: String,
    pendingLocalSync: Boolean,
    isMine: Boolean
) {
    val roleTag = when (senderRole) {
        "driver" -> "ড্রাইভার"
        "mama" -> "ড্রাইভার"
        "admin" -> "অ্যাডমিন"
        else -> "কাস্টমার"
    }
    val bubbleShape = if (isMine) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(min = 84.dp, max = 310.dp),
            shape = bubbleShape,
            color = if (isMine) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            },
            contentColor = if (isMine) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = if (isMine) 1.dp else 0.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (isMine) "আমি ($roleTag)" else "$senderName ($roleTag)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isMine) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isMine) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (clockTime.isNotEmpty()) {
                        Text(
                            text = clockTime,
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 10.sp,
                            color = if (isMine) {
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    // Strictly NO read-receipt double checkmarks — only offline local queue hint
                    if (pendingLocalSync) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = stringResource(R.string.chat_offline_queue_hint),
                            modifier = Modifier.size(12.dp),
                            tint = if (isMine) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondary
                            }
                        )
                        Text(
                            text = stringResource(R.string.chat_offline_queue_hint),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = if (isMine) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondary
                            }
                        )
                    }
                }
            }
        }
    }
}
