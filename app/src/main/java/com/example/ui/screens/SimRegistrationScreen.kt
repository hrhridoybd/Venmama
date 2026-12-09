package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PhoneType
import com.example.data.SUGGESTED_AREAS
import com.example.data.SimOperator
import com.example.data.SimProfileDraft
import com.example.data.UserRole
import com.example.data.UserSimProfile
import com.example.data.detectBangladeshiSimOperator
import com.example.data.normalizePhoneNumber
import com.example.data.validateSimProfileDraft
import com.example.ui.components.RickshawAccentBar
import com.example.ui.theme.DisplayLatinFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimRegistrationScreen(
    initialProfile: UserSimProfile?,
    defaultName: String,
    isSubmitting: Boolean,
    onSave: (SimProfileDraft) -> Unit,
    preferredRole: UserRole = UserRole.CUSTOMER,
    userEmail: String = "",
    onCancel: (() -> Unit)? = null
) {
    var name by rememberSaveable(initialProfile) {
        mutableStateOf(initialProfile?.name?.ifBlank { defaultName } ?: defaultName)
    }
    var simPhone by rememberSaveable(initialProfile) {
        mutableStateOf(initialProfile?.simPhone.orEmpty())
    }
    var role by rememberSaveable(initialProfile, preferredRole) {
        mutableStateOf(initialProfile?.roleEnum() ?: preferredRole)
    }
    var area by rememberSaveable(initialProfile) {
        mutableStateOf(initialProfile?.area.orEmpty())
    }
    var phoneType by rememberSaveable(initialProfile) {
        mutableStateOf(initialProfile?.phoneTypeEnum() ?: PhoneType.SMARTPHONE)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val detectedOperator = remember(simPhone) { detectBangladeshiSimOperator(simPhone) }
    val displayNumber = remember(simPhone) {
        normalizePhoneNumber(simPhone).ifEmpty { "01X-XXXXXXXX" }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLow
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Virtual SIM Card Preview (Distinctive Brand Element!)
            LiveSimCardPreview(
                name = name.ifBlank { "আপনার নাম" },
                number = displayNumber,
                operator = detectedOperator,
                role = role,
                phoneType = phoneType
            )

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
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.sim_reg_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.sim_reg_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Locked exclusive role badge (opposite role hidden!)
                    val isDriverRole = role == UserRole.MAMA
                    Text(
                        text = stringResource(R.string.auth_selected_role_badge),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    RoleOptionTile(
                        selected = true,
                        title = if (isDriverRole) {
                            stringResource(R.string.auth_role_driver_title)
                        } else {
                            stringResource(R.string.auth_role_customer_title)
                        },
                        subtitle = if (isDriverRole) {
                            stringResource(R.string.auth_role_driver_sub)
                        } else {
                            stringResource(R.string.auth_role_customer_sub)
                        },
                        icon = if (isDriverRole) Icons.Filled.LocalShipping else Icons.Filled.ShoppingBag,
                        onClick = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(if (isDriverRole) "sim_role_mama_locked" else "sim_role_customer_locked")
                    )
                    Text(
                        text = stringResource(R.string.sim_role_locked_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (userEmail.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Email,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = userEmail,
                                    fontFamily = DisplayLatinFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDriverRole) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isDriverRole) Icons.Filled.Badge else Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = if (isDriverRole) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = if (isDriverRole) {
                                    stringResource(R.string.driver_nid_next_step_note)
                                } else {
                                    stringResource(R.string.customer_no_nid_badge)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // 11-digit BD SIM input
                    OutlinedTextField(
                        value = simPhone,
                        onValueChange = { simPhone = it; validationError = null },
                        label = { Text(stringResource(R.string.sim_reg_number_label)) },
                        placeholder = { Text(stringResource(R.string.sim_reg_number_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.SimCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (detectedOperator != SimOperator.OTHER) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = detectedOperator.shortLabel,
                                        fontFamily = DisplayLatinFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sim_phone_input")
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; validationError = null },
                        label = { Text(stringResource(R.string.label_your_name)) },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sim_name_input")
                    )

                    OutlinedTextField(
                        value = area,
                        onValueChange = { area = it; validationError = null },
                        label = { Text(stringResource(R.string.label_area)) },
                        placeholder = { Text(stringResource(R.string.label_area_hint)) },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sim_area_input")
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
                                    .heightIn(min = 46.dp),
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
                            val draft = SimProfileDraft(
                                name = name,
                                simPhone = simPhone,
                                role = role,
                                area = area,
                                phoneType = phoneType
                            )
                            val err = validateSimProfileDraft(draft)
                            if (err != null) {
                                validationError = err
                            } else {
                                onSave(draft)
                            }
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("sim_reg_save_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.sim_reg_save_cta),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (onCancel != null) {
                        OutlinedButton(
                            onClick = onCancel,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveSimCardPreview(
    name: String,
    number: String,
    operator: SimOperator,
    role: UserRole,
    phoneType: PhoneType
) {
    val chipGold = MaterialTheme.colorScheme.secondaryContainer
    val chipLine = MaterialTheme.colorScheme.secondary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 42.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column {
            RickshawAccentBar()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "VanMama SIM ID",
                            fontFamily = DisplayLatinFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                        Text(
                            text = stringResource(R.string.brand_slogan),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = operator.labelBn,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Metallic SIM contact chip graphic
                    Canvas(modifier = Modifier.size(width = 48.dp, height = 36.dp)) {
                        drawRoundRect(
                            color = chipGold,
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                            size = size
                        )
                        drawRoundRect(
                            color = chipLine,
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                            size = size,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        drawLine(chipLine, Offset(size.width * 0.34f, 0f), Offset(size.width * 0.34f, size.height), 1.2.dp.toPx())
                        drawLine(chipLine, Offset(size.width * 0.66f, 0f), Offset(size.width * 0.66f, size.height), 1.2.dp.toPx())
                        drawLine(chipLine, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), 1.2.dp.toPx())
                        drawRoundRect(
                            color = chipGold,
                            topLeft = Offset(size.width * 0.36f, size.height * 0.28f),
                            size = Size(size.width * 0.28f, size.height * 0.44f),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = number,
                            fontFamily = DisplayLatinFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "$name • ${role.labelBn} (${phoneType.labelBn})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleOptionTile(
    selected: Boolean,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 66.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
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
