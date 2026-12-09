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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.SupportCategory
import com.example.data.SupportContact
import com.example.data.SupportContactDraft
import com.example.data.UiState
import com.example.data.copyPhoneToClipboard
import com.example.data.openPhoneDialer
import com.example.data.openSmsComposer
import com.example.data.validateSupportContactDraft
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SimOperatorBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.DisplayLatinFontFamily
import com.example.viewmodel.VanMamaViewModel

private val QUICK_SERVICE_HOURS = listOf(
    "২৪ ঘণ্টা খোলা",
    "সকাল ৮টা - রাত ১০টা",
    "সকাল ৯টা - সন্ধ্যা ৬টা",
    "শুক্রবার বন্ধ"
)

/**
 * Admin-managed Support & Helpline Service Center.
 * Displays strictly real service numbers published by the verified Admin with prominent
 * zero-permission Call icons (`ACTION_DIAL`), offline SMS fallback (`smsto:`), and Copy.
 * Contains ZERO hardcoded fake phone numbers.
 */
@Composable
fun SupportScreen(
    viewModel: VanMamaViewModel,
    onOpenAdminChats: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isAdmin = viewModel.isAdminAccount
    val contactsState by if (isAdmin) {
        viewModel.allSupportContactsAdmin.collectAsStateWithLifecycle()
    } else {
        viewModel.activeSupportContacts.collectAsStateWithLifecycle()
    }
    val allSupportChatsState by viewModel.allSupportChatsAdmin.collectAsStateWithLifecycle()
    val mySupportChat by viewModel.mySupportChat.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val liveSupportThreadCount = (allSupportChatsState as? UiState.Success)?.data?.size ?: 0

    var showAddDialog by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<SupportContact?>(null) }
    var deletingContact by remember { mutableStateOf<SupportContact?>(null) }

    val dialerErrorMsg = stringResource(R.string.msg_dialer_unavailable)
    val smsErrorMsg = stringResource(R.string.msg_sms_unavailable)
    val addedMsg = stringResource(R.string.msg_support_added)
    val updatedMsg = stringResource(R.string.msg_support_updated)
    val deletedMsg = stringResource(R.string.msg_support_deleted)

    val handleCall: (String) -> Unit = { phone ->
        if (!openPhoneDialer(context, phone)) viewModel.postMessage(dialerErrorMsg)
    }
    val handleSms: (String) -> Unit = { phone ->
        if (!openSmsComposer(context, phone, "VanMama সাপোর্ট সহায়তা প্রয়োজন: ")) {
            viewModel.postMessage(smsErrorMsg)
        }
    }
    val handleCopy: (String) -> Unit = { phone ->
        copyPhoneToClipboard(context, "VanMama Support", phone)
        viewModel.postMessage(context.getString(R.string.msg_number_copied, phone))
    }

    val contactList = (contactsState as? UiState.Success)?.data.orEmpty()
    val activeCount = contactList.count { it.active }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("support_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Support & Helpline Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SupportAgent,
                                    contentDescription = stringResource(R.string.cd_open_support),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.support_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.support_hero_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.support_hero_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VerifiedUser,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${activeCount}টি সক্রিয় সার্ভিস লাইন",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }

                            if (isAdmin) {
                                Button(
                                    onClick = { showAddDialog = true },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("support_admin_add_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddIcCall,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.support_add_button),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Direct 1-on-1 Live Support Chat card with verified Admin
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.tertiary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Forum,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.live_support_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = if (isAdmin) {
                                    "মোট ${liveSupportThreadCount}টি লাইভ সাপোর্ট চ্যাট থ্রেড আছে — অ্যাডমিন চ্যাট মনিটর থেকে সরাসরি উত্তর দিন।"
                                } else if (!mySupportChat?.lastMessageText.isNullOrBlank()) {
                                    "শেষ মেসেজ: ${mySupportChat?.lastMessageText}"
                                } else {
                                    stringResource(R.string.live_support_subtitle)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isAdmin && onOpenAdminChats != null) {
                                onOpenAdminChats()
                            } else {
                                viewModel.openMyLiveSupportChat()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("support_live_chat_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forum,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isAdmin && onOpenAdminChats != null) {
                                "${stringResource(R.string.admin_chat_sub_support)} (${liveSupportThreadCount})"
                            } else {
                                stringResource(R.string.live_support_cta)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (isAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "অ্যাডমিন মোড: এখান থেকে বা অ্যাডমিন প্যানেল থেকে সার্ভিস নাম্বার যোগ, এডিট, চালু/লুকানো ও ডিলিট করতে পারবেন।",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        when (val state = contactsState) {
            is UiState.Loading -> item { LoadingStateBox() }
            is UiState.Error -> item { ErrorStateCard(state.message) }
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.SupportAgent,
                            title = stringResource(R.string.support_empty_title),
                            body = if (isAdmin) {
                                stringResource(R.string.support_empty_admin_body)
                            } else {
                                stringResource(R.string.support_empty_body)
                            },
                            actionLabel = if (isAdmin) stringResource(R.string.support_add_button) else null,
                            onAction = if (isAdmin) { { showAddDialog = true } } else null
                        )
                    }
                } else {
                    items(state.data, key = { it.id }) { contact ->
                        SupportContactCard(
                            contact = contact,
                            isAdminMode = isAdmin,
                            onCall = handleCall,
                            onSms = handleSms,
                            onCopy = handleCopy,
                            onToggleActive = if (isAdmin) {
                                { nextActive ->
                                    viewModel.toggleSupportContactActive(contact.id, nextActive, updatedMsg)
                                }
                            } else null,
                            onEdit = if (isAdmin) { { editingContact = contact } } else null,
                            onDelete = if (isAdmin) { { deletingContact = contact } } else null
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddDialog && isAdmin) {
        SupportContactFormDialog(
            title = stringResource(R.string.support_dialog_add_title),
            initialContact = null,
            defaultDisplayOrder = contactList.size.toLong(),
            isSubmitting = isSubmitting,
            onDismiss = { showAddDialog = false },
            onSave = { draft ->
                viewModel.createSupportContact(
                    draft = draft,
                    successMessage = addedMsg,
                    onSuccess = { showAddDialog = false }
                )
            }
        )
    }

    editingContact?.let { contact ->
        SupportContactFormDialog(
            title = stringResource(R.string.support_dialog_edit_title),
            initialContact = contact,
            defaultDisplayOrder = contact.displayOrder,
            isSubmitting = isSubmitting,
            onDismiss = { editingContact = null },
            onSave = { draft ->
                viewModel.updateSupportContact(
                    contactId = contact.id,
                    draft = draft,
                    successMessage = updatedMsg,
                    onSuccess = { editingContact = null }
                )
            }
        )
    }

    deletingContact?.let { contact ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.dialog_delete_support_title),
            body = stringResource(R.string.dialog_delete_support_body, contact.title, contact.phone),
            isSubmitting = isSubmitting,
            onDismiss = { deletingContact = null },
            onConfirm = {
                viewModel.deleteSupportContact(contact.id, deletedMsg)
                deletingContact = null
            }
        )
    }
}

@Composable
fun SupportContactCard(
    contact: SupportContact,
    isAdminMode: Boolean,
    onCall: (String) -> Unit,
    onSms: (String) -> Unit,
    onCopy: (String) -> Unit,
    onToggleActive: ((Boolean) -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val category = contact.categoryEnum()
    val categoryIcon = supportCategoryIcon(category)
    val isEmergency = category == SupportCategory.EMERGENCY || category == SupportCategory.COMPLAINT
    val badgeBg = if (isEmergency) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val badgeFg = if (isEmergency) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("support_contact_card_${contact.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (contact.active) {
                MaterialTheme.colorScheme.surfaceContainerLowest
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = if (contact.active) 1.2.dp else 1.dp,
            color = if (!contact.active) {
                MaterialTheme.colorScheme.outlineVariant
            } else if (isEmergency) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (contact.active) 2.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Category visual medallion
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = category.labelBn,
                            containerColor = badgeBg,
                            contentColor = badgeFg
                        )
                        if (isAdminMode) {
                            StatusPill(
                                text = if (contact.active) {
                                    stringResource(R.string.support_status_active)
                                } else {
                                    stringResource(R.string.support_status_hidden)
                                },
                                containerColor = if (contact.active) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                contentColor = if (contact.active) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    Text(
                        text = contact.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = contact.phone,
                            fontFamily = DisplayLatinFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isEmergency) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                        SimOperatorBadge(contact.phone)
                    }
                }

                // Signature round Call icon button right next to the number
                FilledIconButton(
                    onClick = { onCall(contact.phone) },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("support_call_icon_${contact.id}"),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isEmergency) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = if (isEmergency) {
                            MaterialTheme.colorScheme.onTertiary
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        }
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = "${stringResource(R.string.action_call)} ${contact.title}",
                        modifier = Modifier.size(25.dp)
                    )
                }
            }

            // Hours + optional note strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = contact.serviceHours,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (contact.note.isNotBlank()) {
                        Text(
                            text = contact.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Action row: Full Call CTA + Offline SMS icon + Copy icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onCall(contact.phone) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("support_call_button_${contact.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isEmergency) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = if (isEmergency) {
                            MaterialTheme.colorScheme.onTertiary
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        }
                    )
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.support_direct_call_now),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                FilledTonalIconButton(
                    onClick = { onSms(contact.phone) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("support_sms_button_${contact.id}"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sms,
                        contentDescription = stringResource(R.string.action_offline_sms),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }

                FilledTonalIconButton(
                    onClick = { onCopy(contact.phone) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("support_copy_button_${contact.id}"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = stringResource(R.string.action_copy_number),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Admin controls footer
            if (isAdminMode && (onToggleActive != null || onEdit != null || onDelete != null)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (onToggleActive != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Switch(
                                checked = contact.active,
                                onCheckedChange = onToggleActive,
                                modifier = Modifier.testTag("support_active_switch_${contact.id}")
                            )
                            Text(
                                text = if (contact.active) {
                                    stringResource(R.string.support_status_active)
                                } else {
                                    stringResource(R.string.support_status_hidden)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (onEdit != null) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("support_edit_button_${contact.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = stringResource(R.string.action_edit),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (onDelete != null) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("support_delete_button_${contact.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupportContactFormDialog(
    title: String,
    initialContact: SupportContact?,
    defaultDisplayOrder: Long = 0L,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (SupportContactDraft) -> Unit
) {
    var serviceTitle by remember(initialContact) { mutableStateOf(initialContact?.title.orEmpty()) }
    var phone by remember(initialContact) { mutableStateOf(initialContact?.phone.orEmpty()) }
    var category by remember(initialContact) {
        mutableStateOf(initialContact?.categoryEnum() ?: SupportCategory.HELPLINE)
    }
    var serviceHours by remember(initialContact) {
        mutableStateOf(initialContact?.serviceHours?.ifBlank { "২৪ ঘণ্টা খোলা" } ?: "২৪ ঘণ্টা খোলা")
    }
    var note by remember(initialContact) { mutableStateOf(initialContact?.note.orEmpty()) }
    var active by remember(initialContact) { mutableStateOf(initialContact?.active ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AddIcCall,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = serviceTitle,
                    onValueChange = { serviceTitle = it; validationError = null },
                    label = { Text(stringResource(R.string.support_label_title)) },
                    placeholder = { Text(stringResource(R.string.support_hint_title)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_form_title_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; validationError = null },
                    label = { Text(stringResource(R.string.support_label_phone)) },
                    placeholder = { Text(stringResource(R.string.label_phone_hint)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.SimCard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (phone.length >= 3) {
                            Box(modifier = Modifier.padding(end = 8.dp)) {
                                SimOperatorBadge(phone)
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_form_phone_input")
                )

                Text(
                    text = stringResource(R.string.support_label_category),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SupportCategory.entries.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            leadingIcon = {
                                Icon(
                                    imageVector = supportCategoryIcon(item),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(item.labelBn, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = serviceHours,
                    onValueChange = { serviceHours = it; validationError = null },
                    label = { Text(stringResource(R.string.support_label_hours)) },
                    placeholder = { Text(stringResource(R.string.support_hint_hours)) },
                    leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_form_hours_input")
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QUICK_SERVICE_HOURS.forEach { preset ->
                        SuggestionChip(
                            onClick = { serviceHours = preset; validationError = null },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it; validationError = null },
                    label = { Text(stringResource(R.string.support_label_note)) },
                    placeholder = { Text(stringResource(R.string.support_hint_note)) },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_form_note_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.support_label_active),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Switch(
                        checked = active,
                        onCheckedChange = { active = it },
                        modifier = Modifier.testTag("support_form_active_switch")
                    )
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val draft = SupportContactDraft(
                        title = serviceTitle,
                        phone = phone,
                        category = category,
                        serviceHours = serviceHours,
                        note = note,
                        active = active,
                        displayOrder = initialContact?.displayOrder ?: defaultDisplayOrder.coerceIn(0L, 1000L)
                    )
                    val err = validateSupportContactDraft(draft)
                    if (err != null) {
                        validationError = err
                    } else {
                        onSave(draft)
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("support_form_save_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun supportCategoryIcon(category: SupportCategory): ImageVector = when (category) {
    SupportCategory.HELPLINE -> Icons.Filled.SupportAgent
    SupportCategory.BOOKING -> Icons.Filled.Call
    SupportCategory.DRIVER_HELP -> Icons.Filled.LocalShipping
    SupportCategory.COMPLAINT -> Icons.Filled.ReportProblem
    SupportCategory.EMERGENCY -> Icons.Filled.Emergency
    SupportCategory.OFFICE -> Icons.Filled.Business
}
