package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DropOption
import com.example.data.FareType
import com.example.data.Mama
import com.example.data.MamaDraft
import com.example.data.MamaStatus
import com.example.data.PhoneType
import com.example.data.PickupOption
import com.example.data.Trip
import com.example.data.TripDraft
import com.example.data.TripStatus
import com.example.data.VanType
import com.example.data.formatTaka
import com.example.data.isValidNormalizedPhone
import com.example.data.normalizePhoneNumber
import com.example.data.parseFareBdt
import com.example.data.validateMamaDraft
import com.example.data.validateTripDraft

@Composable
fun AcceptTripDialog(
    trip: Trip,
    defaultMamaName: String,
    defaultMamaPhone: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (mamaName: String, mamaPhone: String) -> Unit
) {
    var mamaName by remember(trip.id) { mutableStateOf(defaultMamaName) }
    var mamaPhone by remember(trip.id) { mutableStateOf(defaultMamaPhone) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = stringResource(R.string.dialog_accept_trip_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${trip.pickupLocation} → ${trip.dropLocation}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "ভাড়া: ${formatTaka(trip.fareBdt)} (${trip.fareTypeEnum().labelBn}) • মাল: ${trip.cargoType}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.dialog_accept_trip_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = mamaName,
                    onValueChange = { mamaName = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_mama_name)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("accept_mama_name_input")
                )
                OutlinedTextField(
                    value = mamaPhone,
                    onValueChange = { mamaPhone = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_phone)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("accept_mama_phone_input")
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
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_accept_trip_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                onClick = {
                    val cleanName = mamaName.trim()
                    val cleanPhone = normalizePhoneNumber(mamaPhone)
                    when {
                        cleanName.length < 2 -> errorMsg = "মামার নাম কমপক্ষে ২ অক্ষরের দিন।"
                        !isValidNormalizedPhone(cleanPhone) -> errorMsg = "সঠিক সিম নাম্বার দিন (যেমন: 01712345678)।"
                        else -> onConfirm(cleanName, cleanPhone)
                    }
                }
            ) {
                Text(stringResource(R.string.action_accept_trip), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MamaFormDialog(
    title: String,
    initialMama: Mama?,
    defaultButtonPhone: Boolean = true,
    isAdminMode: Boolean = false,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (MamaDraft) -> Unit
) {
    var name by remember(initialMama) { mutableStateOf(initialMama?.name.orEmpty()) }
    var phone by remember(initialMama) { mutableStateOf(initialMama?.phone.orEmpty()) }
    var area by remember(initialMama) { mutableStateOf(initialMama?.area.orEmpty()) }
    var location by remember(initialMama) { mutableStateOf(initialMama?.location.orEmpty()) }
    var note by remember(initialMama) { mutableStateOf(initialMama?.note.orEmpty()) }
    var vanType by remember(initialMama) {
        mutableStateOf(initialMama?.vanTypeEnum() ?: VanType.BATTERY_VAN)
    }
    var phoneType by remember(initialMama) {
        mutableStateOf(
            initialMama?.phoneTypeEnum()
                ?: if (defaultButtonPhone) PhoneType.BUTTON_PHONE else PhoneType.SMARTPHONE
        )
    }
    var status by remember(initialMama) {
        mutableStateOf(initialMama?.statusEnum() ?: MamaStatus.AVAILABLE)
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_mama_name)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_mama_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_phone)) },
                    placeholder = { Text("01712345678") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_mama_phone_input")
                )
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_area)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_mama_area_input")
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_location)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_mama_location_input")
                )

                Text(
                    text = stringResource(R.string.label_phone_type),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PhoneType.entries.forEach { option ->
                        FilterChip(
                            selected = phoneType == option,
                            onClick = { phoneType = option },
                            label = { Text(option.labelBn) }
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.label_van_type),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VanType.entries.forEach { option ->
                        FilterChip(
                            selected = vanType == option,
                            onClick = { vanType = option },
                            label = { Text(option.labelBn) }
                        )
                    }
                }

                if (initialMama != null || isAdminMode) {
                    Text(
                        text = stringResource(R.string.label_status),
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MamaStatus.entries.forEach { option ->
                            FilterChip(
                                selected = status == option,
                                onClick = { status = option },
                                label = { Text(option.labelBn) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_mama_note)) },
                    maxLines = 2,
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
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dialog_mama_save_button"),
                onClick = {
                    val draft = MamaDraft(
                        name = name,
                        phone = phone,
                        area = area,
                        location = location,
                        vanType = vanType,
                        phoneType = phoneType,
                        status = status,
                        note = note,
                        registeredByAdmin = if (isAdminMode) {
                            initialMama?.registeredByAdmin ?: true
                        } else {
                            initialMama?.registeredByAdmin ?: false
                        }
                    )
                    val validation = validateMamaDraft(draft)
                    if (validation != null) {
                        errorMsg = validation
                    } else {
                        onSave(draft)
                    }
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TripFormDialog(
    title: String,
    initialTrip: Trip?,
    isAdminMode: Boolean,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (TripDraft) -> Unit
) {
    var customerName by remember(initialTrip) { mutableStateOf(initialTrip?.customerName.orEmpty()) }
    var customerPhone by remember(initialTrip) { mutableStateOf(initialTrip?.customerPhone.orEmpty()) }
    var area by remember(initialTrip) { mutableStateOf(initialTrip?.area.orEmpty()) }
    var pickup by remember(initialTrip) { mutableStateOf(initialTrip?.pickupLocation.orEmpty()) }
    var drop by remember(initialTrip) { mutableStateOf(initialTrip?.dropLocation.orEmpty()) }
    var pickupOption by remember(initialTrip) {
        mutableStateOf(initialTrip?.pickupOptionEnum() ?: PickupOption.GROUND_GATE)
    }
    var dropOption by remember(initialTrip) {
        mutableStateOf(initialTrip?.dropOptionEnum() ?: DropOption.GATE_DROP)
    }
    var cargoType by remember(initialTrip) { mutableStateOf(initialTrip?.cargoType.orEmpty()) }
    var cargoNote by remember(initialTrip) { mutableStateOf(initialTrip?.cargoNote.orEmpty()) }
    var fareInput by remember(initialTrip) {
        mutableStateOf(initialTrip?.fareBdt?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var fareType by remember(initialTrip) {
        mutableStateOf(initialTrip?.fareTypeEnum() ?: FareType.NEGOTIABLE)
    }
    var status by remember(initialTrip) {
        mutableStateOf(initialTrip?.statusEnum() ?: TripStatus.OPEN)
    }
    var assignedName by remember(initialTrip) {
        mutableStateOf(initialTrip?.assignedMamaName.orEmpty())
    }
    var assignedPhone by remember(initialTrip) {
        mutableStateOf(initialTrip?.assignedMamaPhone.orEmpty())
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = pickup,
                    onValueChange = { pickup = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_pickup)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.label_pickup_option), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PickupOption.entries.forEach { opt ->
                        FilterChip(
                            selected = pickupOption == opt,
                            onClick = { pickupOption = opt },
                            label = { Text(opt.labelBn, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = drop,
                    onValueChange = { drop = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_drop)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.label_drop_option), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DropOption.entries.forEach { opt ->
                        FilterChip(
                            selected = dropOption == opt,
                            onClick = { dropOption = opt },
                            label = { Text(opt.labelBn, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_area)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cargoType,
                    onValueChange = { cargoType = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_cargo_type)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fareInput,
                    onValueChange = { fareInput = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_fare_bdt)) },
                    prefix = { Text("৳ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FareType.entries.forEach { opt ->
                        FilterChip(
                            selected = fareType == opt,
                            onClick = { fareType = opt },
                            label = { Text(opt.labelBn, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_your_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_phone)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cargoNote,
                    onValueChange = { cargoNote = it; errorMsg = null },
                    label = { Text(stringResource(R.string.label_cargo_note)) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isAdminMode && initialTrip != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.label_status),
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TripStatus.entries.forEach { option ->
                            FilterChip(
                                selected = status == option,
                                onClick = { status = option },
                                label = { Text(option.labelBn) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = assignedName,
                        onValueChange = { assignedName = it; errorMsg = null },
                        label = { Text(stringResource(R.string.label_assigned_mama_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = assignedPhone,
                        onValueChange = { assignedPhone = it; errorMsg = null },
                        label = { Text(stringResource(R.string.label_assigned_mama_phone)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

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
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dialog_trip_save_button"),
                onClick = {
                    val parsedFare = parseFareBdt(fareInput) ?: 0L
                    val draft = TripDraft(
                        customerName = customerName,
                        customerPhone = customerPhone,
                        area = area,
                        pickupLocation = pickup,
                        dropLocation = drop,
                        pickupOption = pickupOption,
                        dropOption = dropOption,
                        pickupLat = initialTrip?.pickupLat,
                        pickupLng = initialTrip?.pickupLng,
                        cargoType = cargoType,
                        cargoNote = cargoNote,
                        fareBdt = parsedFare,
                        fareType = fareType,
                        status = status,
                        assignedMamaUid = initialTrip?.assignedMamaUid.orEmpty(),
                        assignedMamaName = assignedName,
                        assignedMamaPhone = assignedPhone
                    )
                    val validation = validateTripDraft(draft)
                    if (validation != null) {
                        errorMsg = validation
                    } else {
                        onSave(draft)
                    }
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    body: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_delete_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
