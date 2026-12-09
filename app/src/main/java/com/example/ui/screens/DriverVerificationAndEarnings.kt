package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.DriverDeal
import com.example.data.DriverVerification
import com.example.data.DriverVerificationDraft
import com.example.data.EarningsPeriod
import com.example.data.LeaderboardEntry
import com.example.data.UiState
import com.example.data.VanType
import com.example.data.VerificationStatus
import com.example.data.compressUriToBase64
import com.example.data.decodeBase64ToBitmap
import com.example.data.encodeBitmapToSafeBase64
import com.example.data.formatRelativeTimeBn
import com.example.data.formatTaka
import com.example.data.validateDriverVerificationDraft
import com.example.viewmodel.computeDriverEarningsSummary
import com.example.viewmodel.computeLeaderboardEntries
import kotlinx.coroutines.launch

private enum class KycPhotoSlot { SELFIE, NID_FRONT, NID_BACK }

/**
 * Async Base64 JPEG thumbnail preview that decodes off the main thread with LruCache.
 */
@Composable
fun Base64PhotoThumbnail(
    base64: String,
    label: String,
    contentDescription: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(base64) { mutableStateOf<Bitmap?>(null) }
    var isDecoding by remember(base64) { mutableStateOf(base64.length >= 16) }

    LaunchedEffect(base64) {
        if (base64.length < 16) {
            bitmap = null
            isDecoding = false
        } else {
            isDecoding = true
            bitmap = decodeBase64ToBitmap(base64)
            isDecoding = false
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null && bitmap != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            when {
                bitmap != null -> {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(topEnd = 10.dp),
                        modifier = Modifier.align(Alignment.BottomStart)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                isDecoding -> CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                else -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ZoomPhotoDialog(
    title: String,
    base64: String,
    onDismiss: () -> Unit
) {
    var bitmap by remember(base64) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(base64) {
        bitmap = decodeBase64ToBitmap(base64)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_cancel))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap!!.asImageBitmap(),
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

/**
 * Private Driver NID Card & Photo KYC Verification Card.
 * Uses zero-permission Android Photo Picker (`PickVisualMedia`) and `TakePicturePreview()`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DriverVerificationCard(
    verification: DriverVerification?,
    defaultName: String,
    defaultPhone: String,
    defaultArea: String,
    isSubmitting: Boolean,
    onSubmit: (DriverVerificationDraft, Boolean) -> Unit,
    onOpenLiveSupport: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val status = verification?.statusEnum()

    var driverName by rememberSaveable(verification?.driverName, defaultName) {
        mutableStateOf(verification?.driverName?.ifBlank { defaultName } ?: defaultName)
    }
    var simPhone by rememberSaveable(verification?.simPhone, defaultPhone) {
        mutableStateOf(verification?.simPhone?.ifBlank { defaultPhone } ?: defaultPhone)
    }
    var area by rememberSaveable(verification?.area, defaultArea) {
        mutableStateOf(verification?.area?.ifBlank { defaultArea } ?: defaultArea)
    }
    var vanType by rememberSaveable(verification?.vanType) {
        mutableStateOf(verification?.vanTypeEnum() ?: VanType.BATTERY_VAN)
    }
    var nidNumber by rememberSaveable(verification?.nidNumber) {
        mutableStateOf(verification?.nidNumber.orEmpty())
    }
    var selfieBase64 by remember(verification?.profilePhotoBase64) {
        mutableStateOf(verification?.profilePhotoBase64.orEmpty())
    }
    var nidFrontBase64 by remember(verification?.nidFrontBase64) {
        mutableStateOf(verification?.nidFrontBase64.orEmpty())
    }
    var nidBackBase64 by remember(verification?.nidBackBase64) {
        mutableStateOf(verification?.nidBackBase64.orEmpty())
    }
    var activeSlot by remember { mutableStateOf(KycPhotoSlot.SELFIE) }
    var isCompressing by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var zoomPreview by remember { mutableStateOf<Pair<String, String>?>(null) }

    val photoFailedMsg = stringResource(R.string.msg_photo_failed)

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val targetSlot = activeSlot
            scope.launch {
                isCompressing = true
                val maxChars = if (targetSlot == KycPhotoSlot.SELFIE) 140_000 else 155_000
                val encoded = compressUriToBase64(context, uri, maxDim = 640, maxBase64Chars = maxChars)
                isCompressing = false
                if (encoded == null) {
                    onFeedback(photoFailedMsg)
                } else {
                    when (targetSlot) {
                        KycPhotoSlot.SELFIE -> selfieBase64 = encoded
                        KycPhotoSlot.NID_FRONT -> nidFrontBase64 = encoded
                        KycPhotoSlot.NID_BACK -> nidBackBase64 = encoded
                    }
                    validationError = null
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            val targetSlot = activeSlot
            scope.launch {
                isCompressing = true
                val maxChars = if (targetSlot == KycPhotoSlot.SELFIE) 140_000 else 155_000
                val encoded = encodeBitmapToSafeBase64(bmp, maxDim = 600, maxBase64Chars = maxChars)
                isCompressing = false
                if (encoded == null) {
                    onFeedback(photoFailedMsg)
                } else {
                    when (targetSlot) {
                        KycPhotoSlot.SELFIE -> selfieBase64 = encoded
                        KycPhotoSlot.NID_FRONT -> nidFrontBase64 = encoded
                        KycPhotoSlot.NID_BACK -> nidBackBase64 = encoded
                    }
                    validationError = null
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.kyc_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.kyc_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Status Banner
            when (status) {
                VerificationStatus.APPROVED -> {
                    KycStatusBanner(
                        icon = Icons.Filled.CheckCircle,
                        title = stringResource(R.string.kyc_status_approved_badge),
                        body = "আপনার NID (${verification.nidNumber}) অ্যাডমিন দ্বারা অনুমোদিত। এখন সব টিপ এক্সেপ্ট ও বিড করতে পারবেন।",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                VerificationStatus.PENDING -> {
                    KycStatusBanner(
                        icon = Icons.Filled.HourglassTop,
                        title = stringResource(R.string.kyc_status_pending_title),
                        body = stringResource(R.string.kyc_status_pending_body),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                VerificationStatus.SUSPENDED -> {
                    KycStatusBanner(
                        icon = Icons.Filled.Block,
                        title = stringResource(R.string.kyc_status_suspended_title),
                        body = verification.adminNote.ifBlank { stringResource(R.string.kyc_status_suspended_body) },
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                    OutlinedButton(
                        onClick = onOpenLiveSupport,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.live_support_cta))
                    }
                }
                VerificationStatus.REJECTED -> {
                    KycStatusBanner(
                        icon = Icons.Filled.Cancel,
                        title = stringResource(R.string.kyc_status_rejected_title),
                        body = verification.adminNote.ifBlank { stringResource(R.string.kyc_status_rejected_body) },
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                null -> Unit
            }

            // Preview saved thumbnails if already approved or suspended (read-only!)
            if (status == VerificationStatus.APPROVED || status == VerificationStatus.SUSPENDED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Base64PhotoThumbnail(
                        base64 = selfieBase64,
                        label = "নিজের ছবি",
                        contentDescription = "নিজের ছবি",
                        onClick = { zoomPreview = "নিজের ছবি" to selfieBase64 },
                        modifier = Modifier
                            .weight(1f)
                            .height(92.dp)
                    )
                    Base64PhotoThumbnail(
                        base64 = nidFrontBase64,
                        label = "NID সামনে",
                        contentDescription = "NID সামনের ছবি",
                        onClick = { zoomPreview = "NID কার্ড (সামনে)" to nidFrontBase64 },
                        modifier = Modifier
                            .weight(1f)
                            .height(92.dp)
                    )
                    if (nidBackBase64.isNotBlank()) {
                        Base64PhotoThumbnail(
                            base64 = nidBackBase64,
                            label = "NID পেছনে",
                            contentDescription = "NID পেছনের ছবি",
                            onClick = { zoomPreview = "NID কার্ড (পেছনে)" to nidBackBase64 },
                            modifier = Modifier
                                .weight(1f)
                                .height(92.dp)
                        )
                    }
                }
            } else {
                // Editable form for new submission, pending update, or rejected resubmit
                OutlinedTextField(
                    value = driverName,
                    onValueChange = { driverName = it; validationError = null },
                    label = { Text(stringResource(R.string.label_mama_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kyc_name_input")
                )
                OutlinedTextField(
                    value = simPhone,
                    onValueChange = { simPhone = it; validationError = null },
                    label = { Text(stringResource(R.string.label_phone)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kyc_phone_input")
                )
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it; validationError = null },
                    label = { Text(stringResource(R.string.label_area)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kyc_area_input")
                )
                OutlinedTextField(
                    value = nidNumber,
                    onValueChange = { nidNumber = it; validationError = null },
                    label = { Text(stringResource(R.string.kyc_nid_label)) },
                    placeholder = { Text(stringResource(R.string.kyc_nid_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kyc_nid_input")
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VanType.entries.forEach { vt ->
                        FilterChip(
                            selected = vanType == vt,
                            onClick = { vanType = vt },
                            label = { Text(vt.labelBn, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // 3 Photo Capture Rows (Zero-permission PickVisualMedia + TakePicturePreview)
                KycPhotoPickerRow(
                    title = stringResource(R.string.kyc_selfie_label),
                    base64 = selfieBase64,
                    isCompressing = isCompressing && activeSlot == KycPhotoSlot.SELFIE,
                    onPickGallery = {
                        activeSlot = KycPhotoSlot.SELFIE
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onTakeCamera = {
                        activeSlot = KycPhotoSlot.SELFIE
                        cameraLauncher.launch(null)
                    },
                    onPreviewClick = { zoomPreview = "নিজের ছবি" to selfieBase64 },
                    slotTag = "selfie"
                )

                KycPhotoPickerRow(
                    title = stringResource(R.string.kyc_nid_front_label),
                    base64 = nidFrontBase64,
                    isCompressing = isCompressing && activeSlot == KycPhotoSlot.NID_FRONT,
                    onPickGallery = {
                        activeSlot = KycPhotoSlot.NID_FRONT
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onTakeCamera = {
                        activeSlot = KycPhotoSlot.NID_FRONT
                        cameraLauncher.launch(null)
                    },
                    onPreviewClick = { zoomPreview = "NID কার্ড (সামনে)" to nidFrontBase64 },
                    slotTag = "nid_front"
                )

                KycPhotoPickerRow(
                    title = stringResource(R.string.kyc_nid_back_label),
                    base64 = nidBackBase64,
                    isCompressing = isCompressing && activeSlot == KycPhotoSlot.NID_BACK,
                    onPickGallery = {
                        activeSlot = KycPhotoSlot.NID_BACK
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onTakeCamera = {
                        activeSlot = KycPhotoSlot.NID_BACK
                        cameraLauncher.launch(null)
                    },
                    onPreviewClick = { zoomPreview = "NID কার্ড (পেছনে)" to nidBackBase64 },
                    slotTag = "nid_back"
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
                        val draft = DriverVerificationDraft(
                            driverName = driverName,
                            simPhone = simPhone,
                            area = area,
                            vanType = vanType,
                            nidNumber = nidNumber,
                            profilePhotoBase64 = selfieBase64,
                            nidFrontBase64 = nidFrontBase64,
                            nidBackBase64 = nidBackBase64
                        )
                        val err = validateDriverVerificationDraft(draft)
                        if (err != null) {
                            validationError = err
                        } else {
                            onSubmit(draft, verification != null)
                        }
                    },
                    enabled = !isSubmitting && !isCompressing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("kyc_submit_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isSubmitting || isCompressing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (verification != null) {
                                stringResource(R.string.kyc_resubmit_cta)
                            } else {
                                stringResource(R.string.kyc_submit_cta)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    zoomPreview?.let { (title, data) ->
        ZoomPhotoDialog(title = title, base64 = data, onDismiss = { zoomPreview = null })
    }
}

@Composable
private fun KycStatusBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(22.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = contentColor)
                Text(body, style = MaterialTheme.typography.bodySmall, color = contentColor.copy(alpha = 0.92f))
            }
        }
    }
}

@Composable
private fun KycPhotoPickerRow(
    title: String,
    base64: String,
    isCompressing: Boolean,
    onPickGallery: () -> Unit,
    onTakeCamera: () -> Unit,
    onPreviewClick: () -> Unit,
    slotTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Base64PhotoThumbnail(
                base64 = base64,
                label = if (base64.isNotBlank()) "যুক্ত" else "ছবি নেই",
                contentDescription = title,
                onClick = if (base64.isNotBlank()) onPreviewClick else null,
                modifier = Modifier.size(68.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                if (isCompressing) {
                    Text("ছবি প্রস্তুত হচ্ছে…", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onTakeCamera,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .testTag("kyc_camera_$slotTag")
                        ) {
                            Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ক্যামেরা", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onPickGallery,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .testTag("kyc_gallery_$slotTag")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("গ্যালারি", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable Driver Earnings Summary & Daily / Monthly / Yearly Leaderboard View.
 * Embedded inside both MamaScreen (`আয় ও লিডার`) and AdminScreen (`আয় লিডার`).
 */
@Composable
fun DriverEarningsLeaderboardView(
    dealsState: UiState<List<DriverDeal>>,
    currentUserId: String,
    showPersonalSummary: Boolean
) {
    var selectedPeriod by rememberSaveable { mutableStateOf(EarningsPeriod.DAILY) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Daily / Monthly / Yearly Period Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EarningsPeriod.entries.forEach { period ->
                FilterChip(
                    selected = selectedPeriod == period,
                    onClick = { selectedPeriod = period },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("earnings_period_${period.name.lowercase()}"),
                    label = {
                        Text(
                            text = when (period) {
                                EarningsPeriod.DAILY -> "আজ"
                                EarningsPeriod.MONTHLY -> "এই মাস"
                                EarningsPeriod.YEARLY -> "এই বছর"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        Text(
            text = stringResource(R.string.leaderboard_daily_reset_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        when (dealsState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Text(dealsState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            is UiState.Success -> {
                val allDeals = dealsState.data
                val leaderboard = remember(allDeals, selectedPeriod) {
                    computeLeaderboardEntries(allDeals, selectedPeriod)
                }

                // Personal Driver Earnings Breakdown
                if (showPersonalSummary) {
                    val summary = remember(allDeals, currentUserId, selectedPeriod) {
                        computeDriverEarningsSummary(allDeals, currentUserId, selectedPeriod)
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${stringResource(R.string.earnings_title)} • ${selectedPeriod.labelBn}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                )
                                Icon(
                                    Icons.Filled.Payments,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondaryContainer
                                )
                            }
                            Text(
                                text = "৳${summary.totalAgreedBdt}",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = "${stringResource(R.string.earnings_total_agreed)} (${summary.totalDeals}টি ডিল)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "৳${summary.completedBdt}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Text(
                                            text = "${stringResource(R.string.earnings_completed_label)} (${summary.completedDeals}টি)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "৳${summary.activeBdt}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        )
                                        Text(
                                            text = "${stringResource(R.string.earnings_active_label)} (${summary.activeDeals}টি)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Personal Recent Agreed Deals List (showing Original vs Agreed deal fare!)
                    if (summary.deals.isNotEmpty()) {
                        Text(
                            text = "আমার চূড়ান্ত ডিল তালিকা (${summary.deals.size}টি)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        summary.deals.take(12).forEach { deal ->
                            DealHistoryRow(deal = deal)
                        }
                    }
                } else {
                    // Platform Total Banner for Admin
                    val totalPlatformAgreed = leaderboard.sumOf { it.totalAgreedBdt }
                    val totalPlatformCompleted = leaderboard.sumOf { it.completedBdt }
                    val totalPlatformDeals = leaderboard.sumOf { it.dealCount }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "মোট চূড়ান্ত ডিল (${selectedPeriod.labelBn})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "৳$totalPlatformAgreed",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "সম্পন্ন: ৳$totalPlatformCompleted • মোট ${totalPlatformDeals}টি ডিল",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }

                // Leaderboard Section
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "${stringResource(R.string.leaderboard_title)} (${selectedPeriod.labelBn})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (leaderboard.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.leaderboard_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                } else {
                    leaderboard.forEach { entry ->
                        LeaderboardEntryRow(
                            entry = entry,
                            isCurrentUser = entry.driverUid == currentUserId
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardEntryRow(
    entry: LeaderboardEntry,
    isCurrentUser: Boolean
) {
    val medalBg = when (entry.rank) {
        1 -> MaterialTheme.colorScheme.secondary
        2 -> MaterialTheme.colorScheme.primary
        3 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val medalFg = when (entry.rank) {
        1 -> MaterialTheme.colorScheme.onSecondary
        2 -> MaterialTheme.colorScheme.onPrimary
        3 -> MaterialTheme.colorScheme.onTertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrentUser) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (isCurrentUser || entry.rank == 1) 1.5.dp else 1.dp,
            color = if (isCurrentUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leaderboard_row_${entry.rank}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(medalBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#${entry.rank}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = medalFg
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isCurrentUser) "${entry.driverName} (আপনি)" else entry.driverName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${entry.driverArea.ifBlank { "বাংলাদেশ" }} • ${entry.dealCount}টি ডিল (সম্পন্ন ৳${entry.completedBdt})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "৳${entry.totalAgreedBdt}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun DealHistoryRow(deal: DriverDeal) {
    val isCompleted = deal.status == "completed"
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    text = "${deal.driverArea.ifBlank { "টিপ ডিল" }} • ${formatRelativeTimeBn(deal.updatedAt ?: deal.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (deal.originalFareBdt != deal.agreedFareBdt) {
                        "প্রাথমিক ${formatTaka(deal.originalFareBdt)} → চূড়ান্ত ${formatTaka(deal.agreedFareBdt)}"
                    } else {
                        "রাজি হওয়া ডিল ভাড়া • ${deal.dayKey}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatTaka(deal.agreedFareBdt),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isCompleted) "সম্পন্ন" else "চলমান",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
