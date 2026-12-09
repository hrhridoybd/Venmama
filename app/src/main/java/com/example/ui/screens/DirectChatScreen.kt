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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CloudOff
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
import com.example.data.DirectConversation
import com.example.data.QUICK_CHAT_REPLIES_BN
import com.example.data.UiState
import com.example.data.formatClockTime
import com.example.data.formatRelativeTimeBn
import com.example.data.openPhoneDialer
import com.example.data.openSmsComposer
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.FareOfferQuickDialog
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.RickshawAccentBar
import com.example.ui.components.SimOperatorBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.VideoCallOptionsDialog
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.viewmodel.VanMamaViewModel

@Composable
internal fun DirectConversationCard(
    conversation: DirectConversation,
    viewerUid: String,
    onClick: () -> Unit
) {
    val viewerIsCustomer = conversation.customerUid == viewerUid &&
        conversation.driverUid != viewerUid
    val isSelfTest = conversation.customerUid == conversation.driverUid

    val counterpartName = when {
        isSelfTest -> "${conversation.driverName.ifBlank { conversation.customerName }} (নিজের চ্যাট)"
        viewerIsCustomer -> conversation.driverName.ifBlank { "ড্রাইভার" }
        else -> conversation.customerName.ifBlank { "কাস্টমার" }
    }
    val counterpartPhone = when {
        viewerIsCustomer -> conversation.driverPhone.ifBlank { conversation.customerPhone }
        else -> conversation.customerPhone.ifBlank { conversation.driverPhone }
    }
    val roleLabel = when {
        viewerIsCustomer -> stringResource(R.string.nav_mama)
        else -> stringResource(R.string.nav_customer)
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("direct_chat_card_${conversation.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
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
                // Strictly NO online presence green dot
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = counterpartName.trim().take(1).ifEmpty { "ম" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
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
                    if (counterpartPhone.isNotBlank()) {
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
                }
                StatusPill(
                    text = stringResource(R.string.chat_badge_direct),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            if (conversation.lastMessageText.isNotBlank() || conversation.topic.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (conversation.lastMessageText.isNotBlank()) {
                            val prefix = if (conversation.lastSenderName.isNotBlank()) {
                                "${conversation.lastSenderName}: "
                            } else {
                                ""
                            }
                            Text(
                                text = "$prefix${conversation.lastMessageText}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (conversation.topic.isNotBlank()) {
                            Text(
                                text = conversation.topic,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatusPill(
                    text = stringResource(R.string.chat_privacy_chip),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    icon = Icons.Filled.VisibilityOff
                )
                Text(
                    text = formatRelativeTimeBn(conversation.updatedAt ?: conversation.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Full-screen separate 1-on-1 private direct messaging screen between Customer and Driver.
 * Works before or outside trip acceptance, supports offline queue sync, SIM SMS fallback,
 * direct phone dialer, and strictly hides online/offline status & read receipts.
 */
@Composable
fun DirectChatScreen(
    conversation: DirectConversation,
    viewModel: VanMamaViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val messagesState by viewModel.activeDirectMessages.collectAsStateWithLifecycle()
    val allDirect by viewModel.directConversations.collectAsStateWithLifecycle()
    val liveConv = remember(conversation, allDirect) {
        allDirect.firstOrNull { it.id == conversation.id } ?: conversation
    }

    var inputText by rememberSaveable(liveConv.id) { mutableStateOf("") }
    var showVideoDialog by remember { mutableStateOf(false) }
    var showFareOfferDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val dialerErrorMsg = stringResource(R.string.msg_dialer_unavailable)
    val smsErrorMsg = stringResource(R.string.msg_sms_unavailable)

    val viewerIsCustomer = liveConv.customerUid == viewModel.currentUserId &&
        liveConv.driverUid != viewModel.currentUserId
    val counterpartName = when {
        liveConv.customerUid == liveConv.driverUid ->
            liveConv.driverName.ifBlank { liveConv.customerName.ifBlank { "নিজের চ্যাট" } }
        viewerIsCustomer -> liveConv.driverName.ifBlank { "ড্রাইভার" }
        liveConv.driverUid == viewModel.currentUserId -> liveConv.customerName.ifBlank { "কাস্টমার" }
        else -> "${liveConv.customerName} ↔ ${liveConv.driverName}"
    }
    val counterpartPhone = when {
        viewerIsCustomer -> liveConv.driverPhone.ifBlank { liveConv.customerPhone }
        else -> liveConv.customerPhone.ifBlank { liveConv.driverPhone }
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
            viewModel.sendDirectMessage(liveConv, trimmed)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header with zero online/offline status indicator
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
                            .testTag("direct_chat_back_button")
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
                            val subtitle = if (counterpartPhone.isNotBlank()) {
                                "${stringResource(R.string.chat_privacy_chip)} • $counterpartPhone"
                            } else {
                                stringResource(R.string.chat_privacy_chip)
                            }
                            Text(
                                text = subtitle,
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
                            .testTag("direct_chat_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = stringResource(R.string.action_video_call),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    if (counterpartPhone.isNotBlank()) {
                        IconButton(
                            onClick = {
                                if (!openPhoneDialer(context, counterpartPhone)) {
                                    viewModel.postMessage(dialerErrorMsg)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("direct_chat_call_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = stringResource(R.string.action_call),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        IconButton(
                            onClick = {
                                val prefill = "VanMama থেকে মেসেজ: "
                                if (!openSmsComposer(context, counterpartPhone, prefill)) {
                                    viewModel.postMessage(smsErrorMsg)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("direct_chat_sms_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Sms,
                                contentDescription = stringResource(R.string.action_offline_sms),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // Compact context/topic strip
                if (liveConv.topic.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = liveConv.topic,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            StatusPill(
                                text = stringResource(R.string.chat_badge_direct),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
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
                            .testTag("direct_chat_messages_list"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "direct_privacy_notice") {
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
                            item(key = "empty_direct_thread") {
                                Spacer(Modifier.height(20.dp))
                                EmptyStateCard(
                                    icon = Icons.Filled.Lock,
                                    title = stringResource(R.string.chat_empty_thread_title),
                                    body = stringResource(R.string.chat_empty_thread_body)
                                )
                            }
                        } else {
                            items(state.data, key = { it.message.id }) { item ->
                                PrivateChatBubble(
                                    senderName = item.message.senderName,
                                    senderRole = item.message.senderRole,
                                    text = item.message.text,
                                    clockTime = formatClockTime(item.message.createdAt),
                                    pendingLocalSync = item.pendingLocalSync,
                                    isMine = item.message.senderUid == viewModel.currentUserId
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Quick Replies + Input Bar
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
                    item(key = "direct_fare_offer_chip") {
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
                            modifier = Modifier.testTag("direct_chat_fare_offer_chip")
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
                            .testTag("direct_chat_message_input"),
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
                            .testTag("direct_chat_send_button"),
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
            topicHint = liveConv.topic,
            onDismiss = { showVideoDialog = false },
            onFeedback = { viewModel.postMessage(it) }
        )
    }

    if (showFareOfferDialog) {
        FareOfferQuickDialog(
            initialFareBdt = 0L,
            onDismiss = { showFareOfferDialog = false },
            onSendOffer = { formatted -> viewModel.sendDirectMessage(liveConv, formatted) }
        )
    }
}
