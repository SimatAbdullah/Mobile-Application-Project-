package com.example.loopit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.loopit.R
import com.example.loopit.ui.viewmodel.RecyclingErrorCode
import com.example.loopit.ui.viewmodel.RecyclingViewModel
import com.example.loopit.ui.viewmodel.SavedRecyclingResult

object RecordRecyclingPalette {
    val PrimaryPurple = Color(0xFF504DCC)
    val SoftPurpleBg = Color(0xFFEEEDFC)
    val GoldAccent = Color(0xFFDF911A)
    val SoftGoldBg = Color(0xFFFFF8EB)
    val RecErrorRed = Color(0xFFD73431)
    val BorderGray = Color(0xFFE6E6EC)
}

private val RecErrorRed = RecordRecyclingPalette.RecErrorRed

data class RecordRecyclingUiState(
    val deviceName: String = "",
    val collectionPoint: String = "",
    val estimatedPoints: Int = 0,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isDeviceAccepted: Boolean = true,
    val errorMessage: String? = null,
    val isConfirmed: Boolean = false,
    val showValidationError: Boolean = false,
    val deviceOptions: List<String> = listOf(
        "Smartphone",
        "Laptop",
        "Charger",
        "Tablet",
        "Accessories"
    ),
    val selectedDevice: String? = null,
    val showDeviceError: Boolean = false
)

@Composable
fun RecordRecyclingRoute(
    userId: String?,
    recyclingViewModel: RecyclingViewModel,
    initialDeviceName: String? = null,
    initialCollectionPointName: String = "",
    deviceOptions: List<String> = emptyList(),
    collectionPointId: Int? = null,
    deviceId: Int? = null,
    onBackClick: () -> Unit = {},
    onSavedSuccess: (SavedRecyclingResult) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val vmState by recyclingViewModel.uiState.collectAsState()

    var activeDeviceName by rememberSaveable(initialDeviceName, deviceId) {
        mutableStateOf(initialDeviceName.orEmpty())
    }

    LaunchedEffect(collectionPointId, deviceId, initialDeviceName, initialCollectionPointName) {
        recyclingViewModel.resetForNewEntry()
        if (collectionPointId != null && deviceId != null) {
            recyclingViewModel.loadDetailsByIds(
                collectionPointId = collectionPointId,
                deviceId = deviceId
            )
        } else if (!initialDeviceName.isNullOrBlank() && initialCollectionPointName.isNotBlank()) {
            recyclingViewModel.loadDetailsByNames(
                deviceName = initialDeviceName,
                collectionPointName = initialCollectionPointName
            )
        }
    }

    LaunchedEffect(vmState.saveSuccess, vmState.savedResult) {
        val result = vmState.savedResult
        if (vmState.saveSuccess && result != null) {
            recyclingViewModel.consumeSaveNavigation()
            onSavedSuccess(result)
        }
    }

    val errorText = vmState.errorCode?.let { mapErrorCodeToString(it) }
    val resolvedOptions = if (deviceOptions.isNotEmpty()) {
        deviceOptions
    } else {
        RecordRecyclingUiState().deviceOptions
    }

    val screenState = RecordRecyclingUiState(
        deviceName = vmState.deviceName.ifBlank { activeDeviceName },
        collectionPoint = vmState.collectionPointName.ifBlank { initialCollectionPointName },
        estimatedPoints = vmState.pointsEarned,
        isLoading = vmState.isLoading,
        isSaving = vmState.isSaving,
        isDeviceAccepted = vmState.isDeviceAccepted,
        errorMessage = errorText,
        deviceOptions = resolvedOptions,
        selectedDevice = activeDeviceName.ifBlank { null }
    )

    RecordRecyclingScreen(
        uiState = screenState,
        onDeviceSelected = { chosen ->
            activeDeviceName = chosen
            val pointTitle = initialCollectionPointName.ifBlank { vmState.collectionPointName }
            if (pointTitle.isNotBlank()) {
                recyclingViewModel.loadDetailsByNames(
                    deviceName = chosen,
                    collectionPointName = pointTitle
                )
            }
        },
        onBackClick = onBackClick,
        onConfirmRecyclingClick = { chosenDevice, _, _ ->
            recyclingViewModel.saveRecycling(
                userId = userId,
                collectionPointId = collectionPointId,
                deviceId = deviceId,
                deviceName = chosenDevice,
                collectionPointName = initialCollectionPointName.ifBlank { vmState.collectionPointName }
            )
        },
        modifier = modifier
    )
}

@Composable
private fun mapErrorCodeToString(code: RecyclingErrorCode): String {
    return when (code) {
        RecyclingErrorCode.NOT_SIGNED_IN -> stringResource(R.string.error_not_logged_in)
        RecyclingErrorCode.DEVICE_NOT_FOUND -> stringResource(R.string.error_device_not_found)
        RecyclingErrorCode.COLLECTION_POINT_NOT_FOUND -> stringResource(R.string.error_point_not_found)
        RecyclingErrorCode.DEVICE_NOT_ACCEPTED -> stringResource(R.string.error_device_not_accepted)
        RecyclingErrorCode.LOAD_DETAILS_FAILED -> stringResource(R.string.error_load_details)
        RecyclingErrorCode.SAVE_RECORD_FAILED -> stringResource(R.string.error_save_record)
        RecyclingErrorCode.LOAD_HISTORY_FAILED -> stringResource(R.string.error_load_history)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordRecyclingScreen(
    modifier: Modifier = Modifier,
    uiState: RecordRecyclingUiState = RecordRecyclingUiState(),
    onDeviceSelected: (String) -> Unit = {},
    onBackClick: () -> Unit = {},
    onConfirmRecyclingClick: (
        deviceName: String,
        collectionPoint: String,
        points: Int
    ) -> Unit = { _, _, _ -> }
) {
    var isConfirmed by rememberSaveable(uiState.isConfirmed) {
        mutableStateOf(uiState.isConfirmed)
    }

    var showError by rememberSaveable(uiState.showValidationError) {
        mutableStateOf(uiState.showValidationError)
    }

    var deviceMenuExpanded by remember {
        mutableStateOf(false)
    }

    var selectedDevice by rememberSaveable(uiState.selectedDevice) {
        mutableStateOf(uiState.selectedDevice)
    }

    var showDeviceError by rememberSaveable(uiState.showDeviceError) {
        mutableStateOf(uiState.showDeviceError)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.record_recycling_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.record_recycling_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (showDeviceError || !uiState.isDeviceAccepted) {
                            RecordRecyclingPalette.RecErrorRed
                        } else {
                            RecordRecyclingPalette.BorderGray
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RecordRecyclingPalette.SoftPurpleBg,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "📱",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = RecordRecyclingPalette.PrimaryPurple
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_device),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            val displayDevice = selectedDevice
                                ?: uiState.deviceName.ifBlank { null }
                                ?: stringResource(R.string.label_select_device)

                            Text(
                                text = displayDevice,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedDevice != null || uiState.deviceName.isNotBlank()) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        Box {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = RecordRecyclingPalette.SoftPurpleBg,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (showDeviceError || !uiState.isDeviceAccepted) {
                                        RecordRecyclingPalette.RecErrorRed
                                    } else {
                                        RecordRecyclingPalette.PrimaryPurple.copy(alpha = 0.25f)
                                    }
                                ),
                                modifier = Modifier.clickable(enabled = !uiState.isSaving) {
                                    deviceMenuExpanded = true
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = selectedDevice
                                            ?: uiState.deviceName.ifBlank { stringResource(R.string.label_choose) },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = RecordRecyclingPalette.PrimaryPurple
                                    )

                                    Spacer(modifier = Modifier.width(4.dp))

                                    Text(
                                        text = "▾",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RecordRecyclingPalette.PrimaryPurple
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = deviceMenuExpanded,
                                onDismissRequest = { deviceMenuExpanded = false }
                            ) {
                                uiState.deviceOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(text = option) },
                                        onClick = {
                                            selectedDevice = option
                                            showDeviceError = false
                                            deviceMenuExpanded = false
                                            onDeviceSelected(option)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (showDeviceError) {
                    Text(
                        text = stringResource(R.string.error_select_device),
                        style = MaterialTheme.typography.bodySmall,
                        color = RecordRecyclingPalette.RecErrorRed,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                SummaryInfoCard(
                    label = stringResource(R.string.label_collection_point),
                    value = uiState.collectionPoint,
                    icon = Icons.Outlined.LocationOn,
                    iconTint = RecordRecyclingPalette.PrimaryPurple,
                    iconContainerColor = RecordRecyclingPalette.SoftPurpleBg
                )

                SummaryInfoCard(
                    label = stringResource(R.string.label_you_earn),
                    value = if (uiState.isLoading) {
                        stringResource(R.string.label_loading)
                    } else {
                        stringResource(R.string.label_earn_points_value, uiState.estimatedPoints)
                    },
                    icon = Icons.Outlined.Stars,
                    iconTint = RecordRecyclingPalette.GoldAccent,
                    iconContainerColor = RecordRecyclingPalette.SoftPurpleBg,
                    valueColor = RecordRecyclingPalette.GoldAccent
                )

                if (uiState.errorMessage != null) {
                    Text(
                        text = uiState.errorMessage,
                        color = RecordRecyclingPalette.RecErrorRed,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (showError) {
                            RecErrorRed
                        } else {
                            RecordRecyclingPalette.BorderGray
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !uiState.isSaving) {
                            isConfirmed = !isConfirmed
                            if (isConfirmed) {
                                showError = false
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isConfirmed,
                            enabled = !uiState.isSaving,
                            onCheckedChange = { checked ->
                                isConfirmed = checked
                                if (checked) {
                                    showError = false
                                }
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = RecordRecyclingPalette.PrimaryPurple,
                                uncheckedColor = if (showError) {
                                    RecErrorRed
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = stringResource(R.string.label_confirm_dropoff),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (showError) {
                    Text(
                        text = stringResource(R.string.error_confirm_dropoff),
                        style = MaterialTheme.typography.bodySmall,
                        color = RecErrorRed,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            val chosenDeviceForAction = selectedDevice ?: uiState.deviceName.takeIf { it.isNotBlank() }

            Button(
                onClick = {
                    showDeviceError = chosenDeviceForAction.isNullOrBlank()
                    showError = !isConfirmed

                    if (
                        !chosenDeviceForAction.isNullOrBlank() &&
                        isConfirmed &&
                        uiState.isDeviceAccepted &&
                        !uiState.isLoading &&
                        !uiState.isSaving
                    ) {
                        onConfirmRecyclingClick(
                            chosenDeviceForAction,
                            uiState.collectionPoint,
                            uiState.estimatedPoints
                        )
                    }
                },
                enabled = !uiState.isSaving && !uiState.isLoading && uiState.isDeviceAccepted,
                shape = CircleShape,
                contentPadding = PaddingValues(vertical = 14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isConfirmed && uiState.isDeviceAccepted) {
                        RecordRecyclingPalette.PrimaryPurple
                    } else {
                        Color(0xFF504DCC).copy(alpha = 0.45f)
                    },
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Text(
                    text = if (uiState.isSaving) {
                        stringResource(R.string.label_saving)
                    } else {
                        stringResource(R.string.action_confirm_recycling)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun SummaryInfoCard(
    label: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainerColor: Color,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, RecordRecyclingPalette.BorderGray),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconContainerColor,
                modifier = Modifier.size(44.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = valueColor
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RecordRecyclingScreenPreview() {
    MaterialTheme {
        RecordRecyclingScreen(
            uiState = RecordRecyclingUiState(
                deviceName = "Smartphone",
                collectionPoint = "Green Loop Recycling Center",
                estimatedPoints = 120,
                selectedDevice = "Smartphone"
            )
        )
    }
}

/**/
