package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.TripOrigin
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
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DropOption
import com.example.data.FareType
import com.example.data.Mama
import com.example.data.PickupOption
import com.example.data.SUGGESTED_AREAS
import com.example.data.SUGGESTED_CARGO_TYPES
import com.example.data.SUGGESTED_FARES_BDT
import com.example.data.Trip
import com.example.data.TripDraft
import com.example.data.TripStatus
import com.example.data.UiState
import com.example.data.UserSimProfile
import com.example.data.copyPhoneToClipboard
import com.example.data.fetchCurrentGpsLocation
import com.example.data.openLocationInMaps
import com.example.data.openPhoneDialer
import com.example.data.openSmsComposer
import com.example.data.parseFareBdt
import com.example.data.validateTripDraft
import com.example.ui.components.AreaFilterStrip
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.MamaCard
import com.example.ui.components.OptimizedDrawableImage
import com.example.ui.components.SearchBarField
import com.example.ui.components.SegmentedTabRow
import com.example.ui.components.StatusPill
import com.example.ui.components.TripCard
import com.example.ui.components.TripFormDialog
import com.example.viewmodel.VanMamaViewModel
import kotlinx.coroutines.launch

@Composable
fun CustomerScreen(
    viewModel: VanMamaViewModel,
    simProfile: UserSimProfile?,
    onOpenChat: (Trip) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val availableMamasState by viewModel.availableMamas.collectAsStateWithLifecycle()
    val myTripsState by viewModel.myTrips.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedArea by rememberSaveable { mutableStateOf("") }

    var editingTrip by remember { mutableStateOf<Trip?>(null) }
    var deletingTrip by remember { mutableStateOf<Trip?>(null) }

    val dialerErrorMsg = stringResource(R.string.msg_dialer_unavailable)
    val smsErrorMsg = stringResource(R.string.msg_sms_unavailable)
    val mapErrorMsg = stringResource(R.string.msg_map_unavailable)
    val tripPostedMsg = stringResource(R.string.msg_trip_posted)
    val tripReviewMsg = stringResource(R.string.msg_trip_submitted_review)
    val tripUpdatedMsg = stringResource(R.string.msg_trip_updated)
    val tripDeletedMsg = stringResource(R.string.msg_trip_deleted)

    val handleCall: (String) -> Unit = { phone ->
        if (!openPhoneDialer(context, phone)) viewModel.postMessage(dialerErrorMsg)
    }
    val handleSms: (String) -> Unit = { phone ->
        if (!openSmsComposer(context, phone, "VanMama থেকে যোগাযোগ করছি — ")) {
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
        item {
            CustomerHeroCard(
                onPostTripClick = { selectedSubTab = 1 },
                activeCount = (availableMamasState as? UiState.Success)?.data?.size
            )
        }

        item {
            SegmentedTabRow(
                tabs = listOf(
                    stringResource(R.string.customer_tab_find_van) to Icons.Filled.LocalShipping,
                    stringResource(R.string.customer_tab_post_trip) to Icons.Filled.AddCircle,
                    stringResource(R.string.customer_tab_my_trips) to Icons.Filled.ReceiptLong
                ),
                selectedIndex = selectedSubTab,
                onSelect = { selectedSubTab = it },
                testTagPrefix = "customer"
            )
        }

        when (selectedSubTab) {
            0 -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SearchBarField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = stringResource(R.string.customer_search_hint),
                            testTag = "customer_mama_search"
                        )
                        val dynamicAreas = remember(availableMamasState) {
                            val fromData = (availableMamasState as? UiState.Success)?.data
                                ?.map { it.area.trim() }
                                ?.filter { it.isNotEmpty() }
                                .orEmpty()
                            (fromData + SUGGESTED_AREAS).distinct().take(12)
                        }
                        AreaFilterStrip(
                            areas = dynamicAreas,
                            selectedArea = selectedArea,
                            onSelectArea = { selectedArea = it }
                        )
                    }
                }

                when (val state = availableMamasState) {
                    is UiState.Loading -> item { LoadingStateBox() }
                    is UiState.Error -> item { ErrorStateCard(state.message) }
                    is UiState.Success -> {
                        val filtered = filterMamas(state.data, searchQuery, selectedArea)
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.customer_available_mamas_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${filtered.size} জন",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.LocalShipping,
                                    title = stringResource(R.string.customer_empty_mamas_title),
                                    body = stringResource(R.string.customer_empty_mamas_body),
                                    actionLabel = stringResource(R.string.customer_hero_cta),
                                    onAction = { selectedSubTab = 1 }
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { mama ->
                                MamaCard(
                                    mama = mama,
                                    onCall = handleCall,
                                    onSms = handleSms,
                                    onChat = { viewModel.openDirectChatWithMama(mama) },
                                    onCopyPhone = handleCopy
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    PostTripFormCard(
                        defaultName = simProfile?.name?.ifBlank { viewModel.currentDisplayName }
                            ?: viewModel.currentDisplayName,
                        defaultPhone = simProfile?.simPhone.orEmpty(),
                        defaultArea = simProfile?.area.orEmpty(),
                        isSubmitting = isSubmitting,
                        onNotify = { viewModel.postMessage(it) },
                        onSubmit = { draft, clearForm ->
                            viewModel.createTrip(
                                draft = draft,
                                successMessage = if (viewModel.isAdminAccount) tripPostedMsg else tripReviewMsg,
                                asAdmin = viewModel.isAdminAccount,
                                onSuccess = {
                                    clearForm()
                                    selectedSubTab = 2
                                }
                            )
                        }
                    )
                }
            }

            2 -> {
                when (val state = myTripsState) {
                    is UiState.Loading -> item { LoadingStateBox() }
                    is UiState.Error -> item { ErrorStateCard(state.message) }
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.ReceiptLong,
                                    title = stringResource(R.string.customer_empty_my_trips_title),
                                    body = stringResource(R.string.customer_empty_my_trips_body),
                                    actionLabel = stringResource(R.string.customer_hero_cta),
                                    onAction = { selectedSubTab = 1 }
                                )
                            }
                        } else {
                            items(state.data, key = { it.id }) { trip ->
                                val status = trip.statusEnum()
                                val canEdit = status == TripStatus.PENDING_APPROVAL ||
                                    status == TripStatus.OPEN ||
                                    viewModel.isAdminAccount
                                val canComplete = status == TripStatus.ASSIGNED
                                val canCancel = !status.isTerminal()
                                val hasMama = trip.hasAssignedChat()
                                val mamaPhone = trip.assignedMamaPhone.ifBlank { trip.customerPhone }
                                TripCard(
                                    trip = trip,
                                    showCallButton = trip.assignedMamaPhone.isNotBlank(),
                                    callTargetPhone = mamaPhone,
                                    callButtonLabel = "মামাকে কল",
                                    onCall = handleCall,
                                    onSms = if (trip.assignedMamaPhone.isNotBlank()) handleSms else null,
                                    onOpenMap = handleMap,
                                    onCopyPhone = if (trip.assignedMamaPhone.isNotBlank()) handleCopy else null,
                                    onOpenChat = if (hasMama) { { onOpenChat(trip) } } else null,
                                    onOpenBids = if (status == TripStatus.OPEN) {
                                        { viewModel.openBidsDialog(trip) }
                                    } else null,
                                    bidButtonLabel = stringResource(R.string.action_view_bids),
                                    onEdit = if (canEdit) { { editingTrip = trip } } else null,
                                    onDelete = { deletingTrip = trip },
                                    onMarkCompleted = if (canComplete) {
                                        {
                                            viewModel.updateTripStatus(
                                                tripId = trip.id,
                                                newStatus = TripStatus.COMPLETED,
                                                successMessage = tripUpdatedMsg
                                            )
                                        }
                                    } else null,
                                    onMarkCancelled = if (canCancel) {
                                        {
                                            viewModel.updateTripStatus(
                                                tripId = trip.id,
                                                newStatus = TripStatus.CANCELLED,
                                                successMessage = tripUpdatedMsg
                                            )
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    editingTrip?.let { trip ->
        TripFormDialog(
            title = stringResource(R.string.dialog_edit_trip_title),
            initialTrip = trip,
            isAdminMode = viewModel.isAdminAccount,
            isSubmitting = isSubmitting,
            onDismiss = { editingTrip = null },
            onSave = { draft ->
                viewModel.updateTrip(
                    tripId = trip.id,
                    draft = draft,
                    asAdmin = viewModel.isAdminAccount,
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
}

@Composable
private fun CustomerHeroCard(
    onPostTripClick: () -> Unit,
    activeCount: Int?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
        ) {
            OptimizedDrawableImage(
                resId = R.drawable.img_hero_van_1796751082471,
                contentDescription = stringResource(R.string.cd_hero_illustration),
                contentScale = ContentScale.Crop,
                maxWidthPx = 960,
                maxHeightPx = 540,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.8f),
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.08f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(16.dp)
                    .fillMaxWidth(0.7f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (activeCount != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "● ${activeCount} জন মামা এখন ফ্রি",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.customer_hero_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(
                    onClick = onPostTripClick,
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("hero_post_trip_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.customer_hero_cta),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PostTripFormCard(
    defaultName: String,
    defaultPhone: String,
    defaultArea: String,
    isSubmitting: Boolean,
    onNotify: (String) -> Unit,
    onSubmit: (TripDraft, clearForm: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var customerName by rememberSaveable(defaultName) { mutableStateOf(defaultName) }
    var customerPhone by rememberSaveable(defaultPhone) { mutableStateOf(defaultPhone) }
    var area by rememberSaveable(defaultArea) { mutableStateOf(defaultArea) }
    var pickup by rememberSaveable { mutableStateOf("") }
    var drop by rememberSaveable { mutableStateOf("") }
    var pickupOption by rememberSaveable { mutableStateOf(PickupOption.GROUND_GATE) }
    var dropOption by rememberSaveable { mutableStateOf(DropOption.GATE_DROP) }
    var pickupLat by rememberSaveable { mutableStateOf<Double?>(null) }
    var pickupLng by rememberSaveable { mutableStateOf<Double?>(null) }
    var isFetchingGps by remember { mutableStateOf(false) }

    var cargoType by rememberSaveable { mutableStateOf("") }
    var cargoNote by rememberSaveable { mutableStateOf("") }
    var fareInput by rememberSaveable { mutableStateOf("") }
    var fareType by rememberSaveable { mutableStateOf(FareType.NEGOTIABLE) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val gpsDeniedMsg = stringResource(R.string.gps_permission_denied)
    val gpsUnavailableMsg = stringResource(R.string.gps_unavailable)
    val gpsCapturedMsg = stringResource(R.string.gps_captured)

    val triggerGpsFetch: () -> Unit = {
        isFetchingGps = true
        scope.launch {
            val result = fetchCurrentGpsLocation(context)
            isFetchingGps = false
            if (result != null) {
                pickupLat = result.latitude
                pickupLng = result.longitude
                if (pickup.isBlank()) pickup = result.addressLine
                if (area.isBlank() && result.areaHint.isNotBlank()) area = result.areaHint
                validationError = null
                onNotify(gpsCapturedMsg)
            } else {
                onNotify(gpsUnavailableMsg)
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grantedMap ->
        val fineGranted = grantedMap[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = grantedMap[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            triggerGpsFetch()
        } else {
            onNotify(gpsDeniedMsg)
        }
    }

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
                text = stringResource(R.string.customer_post_form_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.customer_post_form_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // GPS capture row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val hasFine = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasFine || hasCoarse) {
                            triggerGpsFetch()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !isFetchingGps,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("gps_location_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isFetchingGps) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_fetching_gps))
                    } else {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_get_gps_location))
                    }
                }
                if (pickupLat != null && pickupLng != null) {
                    StatusPill(
                        text = stringResource(R.string.gps_attached_badge),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        icon = Icons.Filled.CheckCircle
                    )
                }
            }

            // 1. Required Pickup Location & Pickup Option
            OutlinedTextField(
                value = pickup,
                onValueChange = { pickup = it; validationError = null },
                label = { Text(stringResource(R.string.label_pickup)) },
                placeholder = { Text(stringResource(R.string.label_pickup_hint)) },
                leadingIcon = {
                    Icon(Icons.Filled.TripOrigin, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_pickup_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Text(
                text = stringResource(R.string.label_pickup_option),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PickupOption.entries.forEach { option ->
                    FilterChip(
                        selected = pickupOption == option,
                        onClick = { pickupOption = option },
                        label = { Text(option.labelBn, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            // 2. Required Drop Location & Drop Option
            OutlinedTextField(
                value = drop,
                onValueChange = { drop = it; validationError = null },
                label = { Text(stringResource(R.string.label_drop)) },
                placeholder = { Text(stringResource(R.string.label_drop_hint)) },
                leadingIcon = {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_drop_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Text(
                text = stringResource(R.string.label_drop_option),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.tertiary
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DropOption.entries.forEach { option ->
                    FilterChip(
                        selected = dropOption == option,
                        onClick = { dropOption = option },
                        label = { Text(option.labelBn, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    )
                }
            }

            // 3. Area
            OutlinedTextField(
                value = area,
                onValueChange = { area = it; validationError = null },
                label = { Text(stringResource(R.string.label_area)) },
                placeholder = { Text(stringResource(R.string.label_area_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_area_input"),
                shape = RoundedCornerShape(14.dp)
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

            // 4. Cargo
            OutlinedTextField(
                value = cargoType,
                onValueChange = { cargoType = it; validationError = null },
                label = { Text(stringResource(R.string.label_cargo_type)) },
                placeholder = { Text(stringResource(R.string.label_cargo_hint)) },
                leadingIcon = {
                    Icon(Icons.Filled.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_cargo_input"),
                shape = RoundedCornerShape(14.dp)
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SUGGESTED_CARGO_TYPES.forEach { cargo ->
                    SuggestionChip(
                        onClick = { cargoType = cargo; validationError = null },
                        label = { Text(cargo, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            // 5. Required Fare in Taka (৳) + Fixed/Negotiable
            OutlinedTextField(
                value = fareInput,
                onValueChange = { fareInput = it; validationError = null },
                label = { Text(stringResource(R.string.label_fare_bdt)) },
                placeholder = { Text(stringResource(R.string.label_fare_hint)) },
                leadingIcon = {
                    Icon(Icons.Filled.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_fare_input"),
                shape = RoundedCornerShape(14.dp)
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SUGGESTED_FARES_BDT.forEach { preset ->
                    SuggestionChip(
                        onClick = { fareInput = preset.toString(); validationError = null },
                        label = { Text("৳$preset", fontWeight = FontWeight.Bold) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FareType.entries.forEach { type ->
                    FilterChip(
                        selected = fareType == type,
                        onClick = { fareType = type },
                        modifier = Modifier.weight(1f),
                        label = { Text(type.labelBn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }
            }

            // 6. SIM Number & Name (auto-filled from registered SIM profile!)
            OutlinedTextField(
                value = customerPhone,
                onValueChange = { customerPhone = it; validationError = null },
                label = { Text(stringResource(R.string.label_phone)) },
                placeholder = { Text(stringResource(R.string.label_phone_hint)) },
                leadingIcon = {
                    Icon(Icons.Filled.SimCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_phone_input"),
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it; validationError = null },
                label = { Text(stringResource(R.string.label_your_name)) },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_name_input"),
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = cargoNote,
                onValueChange = { cargoNote = it; validationError = null },
                label = { Text(stringResource(R.string.label_cargo_note)) },
                placeholder = { Text(stringResource(R.string.label_cargo_note_hint)) },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trip_note_input"),
                shape = RoundedCornerShape(14.dp)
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
                    val fare = parseFareBdt(fareInput) ?: 0L
                    val draft = TripDraft(
                        customerName = customerName,
                        customerPhone = customerPhone,
                        area = area,
                        pickupLocation = pickup,
                        dropLocation = drop,
                        pickupOption = pickupOption,
                        dropOption = dropOption,
                        pickupLat = pickupLat,
                        pickupLng = pickupLng,
                        cargoType = cargoType,
                        cargoNote = cargoNote,
                        fareBdt = fare,
                        fareType = fareType
                    )
                    val err = validateTripDraft(draft)
                    if (err != null) {
                        validationError = err
                    } else {
                        onSubmit(draft) {
                            pickup = ""
                            drop = ""
                            pickupLat = null
                            pickupLng = null
                            cargoType = ""
                            cargoNote = ""
                            fareInput = ""
                        }
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("submit_trip_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_post_trip),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun filterMamas(
    list: List<Mama>,
    query: String,
    selectedArea: String
): List<Mama> {
    val q = query.trim().lowercase()
    return list.filter { mama ->
        val areaMatch = selectedArea.isEmpty() ||
            mama.area.contains(selectedArea, ignoreCase = true)
        val queryMatch = q.isEmpty() ||
            mama.name.lowercase().contains(q) ||
            mama.area.lowercase().contains(q) ||
            mama.location.lowercase().contains(q) ||
            mama.phone.lowercase().contains(q)
        areaMatch && queryMatch
    }
}
