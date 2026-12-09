package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BidStatus
import com.example.data.Trip
import com.example.data.TripBid
import com.example.data.TripBidDraft
import com.example.data.TripStatus
import com.example.data.UiState
import com.example.data.VanType
import com.example.data.formatRelativeTimeBn
import com.example.data.formatTaka
import com.example.data.openGoogleMeetVideo
import com.example.data.openPhoneDialer
import com.example.data.openVideoCallCarrier
import com.example.data.openWhatsAppVideo
import com.example.data.parseFareBdt

/**
 * Zero-permission video call launcher modal so Customer & Driver can inspect cargo
 * and negotiate fares face-to-face over SIM Video, Google Meet, or WhatsApp.
 */
@Composable
fun VideoCallOptionsDialog(
    peerName: String,
    peerPhone: String,
    topicHint: String = "",
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val unavailableMsg = stringResource(R.string.msg_video_unavailable)
    val hasPhone = peerPhone.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Videocam,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.video_dialog_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (peerName.isNotBlank()) {
                        "$peerName এর সাথে সরাসরি মাল দেখে ভাড়া ঠিক করতে মাধ্যম বাছাই করুন:"
                    } else {
                        stringResource(R.string.video_dialog_body)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (hasPhone) {
                    VideoChannelTile(
                        icon = Icons.Filled.VideoCall,
                        title = stringResource(R.string.video_option_carrier),
                        subtitle = peerPhone,
                        onClick = {
                            val ok = openVideoCallCarrier(context, peerPhone)
                            if (!ok) onFeedback(unavailableMsg)
                            onDismiss()
                        },
                        testTag = "video_option_carrier"
                    )
                    VideoChannelTile(
                        icon = Icons.Filled.Videocam,
                        title = stringResource(R.string.video_option_whatsapp),
                        subtitle = "WhatsApp চ্যাট ও ভিডিও কল ($peerPhone)",
                        onClick = {
                            val prefill = if (topicHint.isNotBlank()) {
                                "আসসালামু আলাইকুম, VanMama টিপ ($topicHint) নিয়ে ভিডিও কলে ভাড়া ঠিক করতে চাই।"
                            } else {
                                "আসসালামু আলাইকুম, VanMama ভাড়া নিয়ে ভিডিও কলে কথা বলতে চাই।"
                            }
                            val ok = openWhatsAppVideo(context, peerPhone, prefill)
                            if (!ok) onFeedback(unavailableMsg)
                            onDismiss()
                        },
                        testTag = "video_option_whatsapp"
                    )
                }

                VideoChannelTile(
                    icon = Icons.Filled.Forum,
                    title = stringResource(R.string.video_option_meet),
                    subtitle = "তাত্ক্ষণিক ভিডিও লিংক খুলুন (কপি করে চ্যাটে দিন)",
                    onClick = {
                        val ok = openGoogleMeetVideo(context)
                        if (!ok) onFeedback(unavailableMsg)
                        onDismiss()
                    },
                    testTag = "video_option_meet"
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun VideoChannelTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Quick fare-offer modal embedded inside TripChatScreen & DirectChatScreen
 * so users can send clear formatted price negotiation messages.
 */
@Composable
fun FareOfferQuickDialog(
    initialFareBdt: Long = 0L,
    onDismiss: () -> Unit,
    onSendOffer: (String) -> Unit
) {
    var fareText by remember {
        mutableStateOf(if (initialFareBdt >= 20L) initialFareBdt.toString() else "")
    }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.LocalOffer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
        },
        title = { Text("ভাড়া প্রস্তাব পাঠান (৳)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fareText,
                    onValueChange = { fareText = it; error = null },
                    label = { Text("প্রস্তাবিত ভাড়া (৳) *") },
                    placeholder = { Text("যেমন: 350 বা ৩৫০") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_fare_offer_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("সংক্ষিপ্ত কথা (ঐচ্ছিক)") },
                    placeholder = { Text("যেমন: লেবারসহ / এখনই আসবো") },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = parseFareBdt(fareText)
                    if (parsed == null || parsed < 20L || parsed > 500_000L) {
                        error = "সঠিক ভাড়া দিন (৳২০ - ৳৫,০০,০০০)।"
                    } else {
                        val extra = note.trim().take(120)
                        val msg = if (extra.isNotEmpty()) {
                            "💰 ভাড়া প্রস্তাব: ৳$parsed — $extra"
                        } else {
                            "💰 ভাড়া প্রস্তাব: ৳$parsed (রাজি থাকলে জানাবেন)"
                        }
                        onSendOffer(msg)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("chat_fare_offer_send")
            ) {
                Text(stringResource(R.string.action_send_message))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

/**
 * Interactive Trip Bidding & Counter-Offer Negotiation Dialog.
 * - Verified Driver: submits/updates/withdraws bid, or accepts Customer's counter-offer.
 * - Customer (or Admin): inspects all incoming bids sorted lowest-first, sends counter-offers,
 *   accepts a bid (atomic trip assignment + deal ledger), rejects bids, opens chat, or video calls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TripBidsDialog(
    trip: Trip,
    bidsState: UiState<List<TripBid>>,
    currentUserId: String,
    isAdmin: Boolean,
    isDriverApproved: Boolean,
    driverDefaultName: String,
    driverDefaultPhone: String,
    driverDefaultArea: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmitBid: (TripBidDraft, Boolean) -> Unit,
    onWithdrawBid: () -> Unit,
    onCounterBid: (driverUid: String, counterFare: Long, note: String) -> Unit,
    onRejectBid: (driverUid: String) -> Unit,
    onAcceptBidAsCustomer: (TripBid) -> Unit,
    onAcceptCounterBidAsDriver: (TripBid) -> Unit,
    onOpenDirectChatWithBid: (TripBid) -> Unit,
    onOpenDirectChatWithCustomer: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val isCustomerOwner = trip.userId == currentUserId
    val isOpenTrip = trip.statusEnum() == TripStatus.OPEN
    val bids = (bidsState as? UiState.Success)?.data.orEmpty()
    val myBid = remember(bids, currentUserId) { bids.firstOrNull { it.driverUid == currentUserId } }

    var videoPeer by remember { mutableStateOf<Pair<String, String>?>(null) }
    var counterTargetBid by remember { mutableStateOf<TripBid?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalOffer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.bid_dialog_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${trip.area} • ${trip.cargoType}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_bids_dialog")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_cancel))
                    }
                }

                // Route & Original Fare Banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${trip.pickupLocation} → ${trip.dropLocation}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = stringResource(R.string.bid_original_fare_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = formatTaka(trip.effectiveFareBdt()),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // --- DRIVER BIDDING VIEW (if viewer is not customer owner) ---
                    if (!isCustomerOwner) {
                        if (!isDriverApproved) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = stringResource(R.string.kyc_locked_action_msg),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        } else if (isOpenTrip) {
                            DriverBidComposerCard(
                                trip = trip,
                                existingBid = myBid,
                                defaultName = driverDefaultName,
                                defaultPhone = driverDefaultPhone,
                                defaultArea = driverDefaultArea,
                                isSubmitting = isSubmitting,
                                onSubmitBid = onSubmitBid,
                                onWithdrawBid = onWithdrawBid,
                                onAcceptCounter = { bid -> onAcceptCounterBidAsDriver(bid) },
                                onOpenChatCustomer = onOpenDirectChatWithCustomer,
                                onVideoCallCustomer = {
                                    videoPeer = trip.customerName to trip.customerPhone
                                }
                            )
                        }
                    }

                    // --- CUSTOMER / ADMIN BIDS LIST ---
                    if (isCustomerOwner || isAdmin) {
                        if (isAdmin && !isCustomerOwner) {
                            HorizontalDivider()
                            Text(
                                text = "সব ড্রাইভারের বিড (${bids.size}টি)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        when (bidsState) {
                            is UiState.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                }
                            }
                            is UiState.Error -> {
                                Text(
                                    text = bidsState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            is UiState.Success -> {
                                if (bids.isEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = stringResource(R.string.bid_empty_customer),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                } else {
                                    bids.forEach { bid ->
                                        CustomerBidItemCard(
                                            bid = bid,
                                            canAct = isOpenTrip && (isCustomerOwner || isAdmin) &&
                                                bid.statusEnum() in listOf(BidStatus.PENDING, BidStatus.COUNTERED),
                                            isSubmitting = isSubmitting,
                                            onAccept = { onAcceptBidAsCustomer(bid) },
                                            onCounter = { counterTargetBid = bid },
                                            onReject = { onRejectBid(bid.driverUid) },
                                            onChat = { onOpenDirectChatWithBid(bid) },
                                            onCall = {
                                                if (!openPhoneDialer(context, bid.driverPhone)) {
                                                    onFeedback(context.getString(R.string.msg_dialer_unavailable))
                                                }
                                            },
                                            onVideoCall = {
                                                videoPeer = bid.driverName to bid.driverPhone
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Counter-Offer Sub-Dialog
    counterTargetBid?.let { target ->
        var counterText by remember(target.id) {
            mutableStateOf((target.counterFareBdt ?: trip.fareBdt.takeIf { it >= 20L } ?: target.offerFareBdt).toString())
        }
        var noteText by remember(target.id) { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { counterTargetBid = null },
            title = { Text("${target.driverName} কে পাল্টা দাম দিন", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "ড্রাইভারের বিড: ${formatTaka(target.offerFareBdt)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = counterText,
                        onValueChange = { counterText = it; err = null },
                        label = { Text(stringResource(R.string.bid_counter_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bid_counter_input")
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(stringResource(R.string.bid_note_label)) },
                        maxLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) {
                        Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = parseFareBdt(counterText)
                        if (parsed == null || parsed < 20L || parsed > 500_000L) {
                            err = "সঠিক ভাড়া দিন (৳২০ - ৳৫,০০,০০০)।"
                        } else {
                            onCounterBid(target.driverUid, parsed, noteText)
                            counterTargetBid = null
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier.testTag("bid_counter_confirm")
                ) {
                    Text(stringResource(R.string.action_counter_offer))
                }
            },
            dismissButton = {
                TextButton(onClick = { counterTargetBid = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    videoPeer?.let { (name, phone) ->
        VideoCallOptionsDialog(
            peerName = name,
            peerPhone = phone,
            topicHint = "${trip.area} • ${trip.cargoType}",
            onDismiss = { videoPeer = null },
            onFeedback = onFeedback
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DriverBidComposerCard(
    trip: Trip,
    existingBid: TripBid?,
    defaultName: String,
    defaultPhone: String,
    defaultArea: String,
    isSubmitting: Boolean,
    onSubmitBid: (TripBidDraft, Boolean) -> Unit,
    onWithdrawBid: () -> Unit,
    onAcceptCounter: (TripBid) -> Unit,
    onOpenChatCustomer: () -> Unit,
    onVideoCallCustomer: () -> Unit
) {
    var offerText by remember(existingBid?.offerFareBdt, trip.fareBdt) {
        mutableStateOf(
            (existingBid?.offerFareBdt?.takeIf { it >= 20L } ?: trip.fareBdt.takeIf { it >= 20L } ?: 250L).toString()
        )
    }
    var vanType by remember(existingBid?.vanType) {
        mutableStateOf(existingBid?.vanTypeEnum() ?: VanType.BATTERY_VAN)
    }
    var note by remember(existingBid?.note) { mutableStateOf(existingBid?.note.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    // Highlight customer's counter-offer prominently!
    if (existingBid != null && existingBid.statusEnum() == BidStatus.COUNTERED && existingBid.counterFareBdt != null) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "কাস্টমার পাল্টা দাম দিয়েছেন: ${formatTaka(existingBid.counterFareBdt)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (existingBid.note.isNotBlank()) {
                    Text(
                        text = "বার্তা: ${existingBid.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Button(
                    onClick = { onAcceptCounter(existingBid) },
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("driver_accept_counter_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${formatTaka(existingBid.counterFareBdt)} টাকায় ডিল চূড়ান্ত করুন", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (existingBid != null) {
                    "আপনার বিড আপডেট করুন (${existingBid.statusEnum().labelBn})"
                } else {
                    "আপনার ভাড়া বিড দিন"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = offerText,
                onValueChange = { offerText = it; error = null },
                label = { Text(stringResource(R.string.bid_your_offer_label)) },
                leadingIcon = { Icon(Icons.Filled.Payments, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("driver_bid_fare_input")
            )

            // Quick +/- fare suggestion chips
            val base = trip.fareBdt.takeIf { it >= 50L } ?: 250L
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf((base - 50).coerceAtLeast(20L), base, base + 50, base + 100).distinct().forEach { amt ->
                    FilterChip(
                        selected = parseFareBdt(offerText) == amt,
                        onClick = { offerText = amt.toString(); error = null },
                        label = { Text("৳$amt", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VanType.entries.forEach { vt ->
                    FilterChip(
                        selected = vanType == vt,
                        onClick = { vanType = vt },
                        label = { Text(vt.labelBn, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.bid_note_label)) },
                placeholder = { Text(stringResource(R.string.bid_note_hint)) },
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (error != null) {
                Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val parsed = parseFareBdt(offerText)
                    if (parsed == null || parsed < 20L || parsed > 500_000L) {
                        error = "সঠিক ভাড়া দিন (৳২০ - ৳৫,০০,০০০)।"
                    } else {
                        onSubmitBid(
                            TripBidDraft(
                                driverName = defaultName.ifBlank { "ড্রাইভার" },
                                driverPhone = defaultPhone,
                                driverArea = defaultArea.ifBlank { trip.area },
                                vanType = vanType,
                                offerFareBdt = parsed,
                                note = note
                            ),
                            existingBid != null
                        )
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("driver_submit_bid_button")
            ) {
                Icon(Icons.Filled.LocalOffer, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (existingBid != null) "বিড আপডেট করুন" else stringResource(R.string.action_place_bid),
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenChatCustomer,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("মেসেজ", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onVideoCallCustomer,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ভিডিও", maxLines = 1)
                }
            }

            if (existingBid != null && existingBid.statusEnum() in listOf(BidStatus.PENDING, BidStatus.COUNTERED)) {
                TextButton(
                    onClick = onWithdrawBid,
                    enabled = !isSubmitting,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(stringResource(R.string.action_withdraw_bid), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun CustomerBidItemCard(
    bid: TripBid,
    canAct: Boolean,
    isSubmitting: Boolean,
    onAccept: () -> Unit,
    onCounter: () -> Unit,
    onReject: () -> Unit,
    onChat: () -> Unit,
    onCall: () -> Unit,
    onVideoCall: () -> Unit
) {
    val status = bid.statusEnum()
    val badgeBg = when (status) {
        BidStatus.ACCEPTED -> MaterialTheme.colorScheme.primaryContainer
        BidStatus.COUNTERED -> MaterialTheme.colorScheme.secondaryContainer
        BidStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer
        BidStatus.REJECTED, BidStatus.WITHDRAWN -> MaterialTheme.colorScheme.surfaceVariant
    }
    val badgeFg = when (status) {
        BidStatus.ACCEPTED -> MaterialTheme.colorScheme.onPrimaryContainer
        BidStatus.COUNTERED -> MaterialTheme.colorScheme.onSecondaryContainer
        BidStatus.PENDING -> MaterialTheme.colorScheme.onTertiaryContainer
        BidStatus.REJECTED, BidStatus.WITHDRAWN -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (status == BidStatus.ACCEPTED) 2.dp else 1.dp,
            color = if (status == BidStatus.ACCEPTED) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bid_item_${bid.driverUid}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bid.driverName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${bid.driverArea} • ${bid.vanTypeEnum().labelBn} • ${formatRelativeTimeBn(bid.updatedAt ?: bid.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatTaka(bid.offerFareBdt),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(shape = RoundedCornerShape(999.dp), color = badgeBg) {
                        Text(
                            text = status.labelBn,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (bid.counterFareBdt != null && status == BidStatus.COUNTERED) {
                Text(
                    text = "আপনার পাল্টা দাম: ${formatTaka(bid.counterFareBdt)} (ড্রাইভারের উত্তরের অপেক্ষায়)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (bid.note.isNotBlank()) {
                Text(
                    text = "“${bid.note}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Quick Contact Row: Message / Video Call / Phone Call
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onChat,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("মেসেজ", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onVideoCall,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ভিডিও", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onCall,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("কল", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }

            if (canAct) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = onAccept,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("accept_bid_${bid.driverUid}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ডিল (${formatTaka(bid.currentProposedFareBdt())})", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onCounter,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("counter_bid_${bid.driverUid}")
                    ) {
                        Text("পাল্টা দাম", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    IconButton(
                        onClick = onReject,
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reject_bid_${bid.driverUid}")
                    ) {
                        Icon(
                            Icons.Filled.Cancel,
                            contentDescription = stringResource(R.string.action_reject_bid),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
