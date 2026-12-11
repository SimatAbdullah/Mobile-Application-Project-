package com.example.loopit.ui.screens

import androidx.compose.ui.semantics.contentDescription

import androidx.compose.ui.semantics.clearAndSetSemantics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.loopit.domain.model.AcceptedDeviceModel
import com.example.loopit.domain.model.CollectionPointWithDistance
import com.example.loopit.ui.viewmodel.CollectionPointViewModel
import java.util.Locale
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.content.ActivityNotFoundException
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.loopit.R

private val DetailsPrimary = Color(0xFF504DCC)

@Composable
fun CollectionPointDetailsRoute(
    collectionPointId: Int,
    selectedDeviceType: String? = null,
    viewModel: CollectionPointViewModel,
    onBackClick: () -> Unit,
    onRecycleClick: (Int, Int) -> Unit,
    onDirectionsClick: (Double, Double) -> Unit
) {
    val uiState by viewModel.detailsUiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showDeviceDialog by remember(collectionPointId) {
        mutableStateOf(false)
    }

    var showUnsupportedDeviceDialog by remember(collectionPointId) {
        mutableStateOf(false)
    }

    LaunchedEffect(collectionPointId) {
        viewModel.loadCollectionPointDetails(collectionPointId)
    }

    val point = uiState.collectionPoint

    CollectionPointDetailsScreen(
        isLoading = uiState.isLoading ||
            (point != null && point.id != collectionPointId),
        errorMessage = uiState.errorMessage?.let { stringResource(it) },
        point = point,
        selectedDeviceType = selectedDeviceType,
        showDeviceDialog = showDeviceDialog,
        showUnsupportedDeviceDialog = showUnsupportedDeviceDialog,
        onBackClick = onBackClick,
        onRetry = {
            viewModel.loadCollectionPointDetails(collectionPointId)
        },
        onRecycleRequest = {
            if (point != null && point.id == collectionPointId) {
                if (selectedDeviceType.isNullOrBlank()) {
                    showDeviceDialog = true
                } else {
                    val matchedDevice = point.acceptedDevices.find {
                        it.name.equals(selectedDeviceType, ignoreCase = true)
                    }

                    if (matchedDevice != null) {
                        onRecycleClick(point.id, matchedDevice.id)
                    } else {
                        showUnsupportedDeviceDialog = true
                    }
                }
            }
        },
        onDeviceSelected = { deviceId ->
            showDeviceDialog = false

            if (point != null && point.id == collectionPointId) {
                onRecycleClick(point.id, deviceId)
            }
        },
        onDismissDeviceDialog = {
            showDeviceDialog = false
        },
        onDismissUnsupportedDialog = {
            showUnsupportedDeviceDialog = false
        },
        onDirectionsRequest = {
            if (point != null && point.id == collectionPointId) {
                val uri = Uri.parse(
                    "https://www.google.com/maps/dir/?api=1" +
                        "&destination=${point.latitude},${point.longitude}"
                )

                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage("com.google.android.apps.maps")
                }

                try {
                    context.startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    } catch (e: ActivityNotFoundException) {
                        Toast.makeText(
                            context,
                            R.string.collection_details_no_maps_app,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    )
}

@Composable
fun CollectionPointDetailsScreen(
    isLoading: Boolean,
    errorMessage: String?,
    point: CollectionPointWithDistance?,
    selectedDeviceType: String?,
    showDeviceDialog: Boolean,
    showUnsupportedDeviceDialog: Boolean,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onRecycleRequest: () -> Unit,
    onDeviceSelected: (Int) -> Unit,
    onDismissDeviceDialog: () -> Unit,
    onDismissUnsupportedDialog: () -> Unit,
    onDirectionsRequest: () -> Unit
) {

    Scaffold { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
        ) {

            CollectionDetailsHeader(onBackClick)

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = DetailsPrimary
                        )
                    }
                }

                errorMessage != null -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )

                        TextButton(
                            onClick = onRetry
                        ) {
                            Text(stringResource(R.string.collection_map_retry))
                        }
                    }
                }

                else -> {
                    if (point != null) {
                        CollectionDetailsContent(
                            point = point,

                            // Pass the selected device to the details content
                            selectedDeviceType = selectedDeviceType,

                            showDeviceDialog = showDeviceDialog,
                            showUnsupportedDeviceDialog = showUnsupportedDeviceDialog,
                            onRecycleRequest = onRecycleRequest,
                            onDeviceSelected = onDeviceSelected,
                            onDismissDeviceDialog = onDismissDeviceDialog,
                            onDismissUnsupportedDialog = onDismissUnsupportedDialog,
                            onDirectionsRequest = onDirectionsRequest
                        )
                    } else {
                        Text(stringResource(R.string.collection_details_not_found))
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionDetailsHeader(
    onBackClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            val mapAccessibilityLabel = stringResource(R.string.qn_back)
                Text(
                text = "←",
                    modifier = Modifier.clearAndSetSemantics {
                        contentDescription = mapAccessibilityLabel
                    },
                fontSize = 26.sp,
                color = DetailsPrimary
            )
        }

        Text(
            text = stringResource(R.string.collection_details_title),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 48.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectionDetailsContent(
    point: CollectionPointWithDistance,
    selectedDeviceType: String? = null,
    showDeviceDialog: Boolean = false,
    showUnsupportedDeviceDialog: Boolean = false,
    onRecycleRequest: () -> Unit,
    onDeviceSelected: (Int) -> Unit,
    onDismissDeviceDialog: () -> Unit,
    onDismissUnsupportedDialog: () -> Unit,
    onDirectionsRequest: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {

// Display the selected collection point on the map
        key(point.id) {
            InteractiveMap(
                points = listOf(point),
                onPointClick = {},
                focusOnSinglePoint = true
            )
        }
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = point.name,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("📍", fontSize = 18.sp)

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = point.address,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = point.distanceKm?.let {
                String.format(
                    Locale.US,
                    stringResource(R.string.collection_distance),
                    it
                )
            } ?: stringResource(R.string.collection_distance_unavailable),
            color = DetailsPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(20.dp))

        HorizontalDivider()

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.collection_details_accepted_devices),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (point.acceptedDevices.isEmpty()) {
            Text(stringResource(R.string.collection_details_no_devices))        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                point.acceptedDevices.forEach { device ->
                    AcceptedDeviceChip(device)
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onRecycleRequest,
            enabled = point.acceptedDevices.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = DetailsPrimary,
                contentColor = Color.White
            )
        ) {
            Text(
                text = stringResource(R.string.collection_details_recycle),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onDirectionsRequest,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(30.dp),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                DetailsPrimary
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = DetailsPrimary
            )
        ) {
            Text(
                text = stringResource(R.string.collection_details_directions),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
// Show a warning when the selected device is not accepted
// by the current collection point
    if (showUnsupportedDeviceDialog) {
        AlertDialog(
            onDismissRequest = onDismissUnsupportedDialog,
            title = {
                Text(stringResource(R.string.collection_details_device_not_accepted))            },
            text = {
                Text(
                    stringResource(
                        R.string.collection_details_unsupported_message,
                        selectedDeviceType.orEmpty()
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onDismissUnsupportedDialog
                ) {
                    Text(
                        text = stringResource(R.string.collection_details_ok),
                        color = DetailsPrimary
                    )
                }
            }
        )
    }
    if (showDeviceDialog) {
        AlertDialog(
            onDismissRequest = onDismissDeviceDialog,
            title = {
                Text(stringResource(R.string.collection_details_select_device))            },
            text = {
                Column {
                    point.acceptedDevices.forEach { device ->
                        TextButton(
                            onClick = { onDeviceSelected(device.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = device.name,
                                color = DetailsPrimary
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = onDismissDeviceDialog
                ) {
                    Text(stringResource(R.string.collection_details_cancel))                }
            }
        )
    }
}


@Composable
private fun AcceptedDeviceChip(
    device: AcceptedDeviceModel
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = DetailsPrimary.copy(alpha = 0.10f)
    ) {
        Text(
            text = device.name,
            color = DetailsPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 10.dp
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun CollectionPointDetailsPreview() {
    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                CollectionDetailsHeader(
                    onBackClick = {}
                )

                CollectionDetailsContent(
                    point = CollectionPointWithDistance(
                        id = 1,
                        name = "Dammam Recycling Center (Demo)",
                        address = "Dammam, Saudi Arabia",
                        latitude = 26.4207,
                        longitude = 50.0888,
                        distanceKm = null,
                        acceptedDevices = listOf(
                            AcceptedDeviceModel(
                                1, "Smartphone", "smartphone"
                            ),
                            AcceptedDeviceModel(
                                2, "Charger", "charger"
                            ),
                            AcceptedDeviceModel(
                                3, "Tablet", "tablet"
                            ),
                            AcceptedDeviceModel(
                                4, "Laptop", "laptop"
                            ),
                            AcceptedDeviceModel(
                                5, "Accessories", "accessories"
                            )
                        )
                    ),
                    onRecycleRequest = {},
                    onDeviceSelected = {},
                    onDismissDeviceDialog = {},
                    onDismissUnsupportedDialog = {},
                    onDirectionsRequest = {}
                )
            }
        }
    }
}