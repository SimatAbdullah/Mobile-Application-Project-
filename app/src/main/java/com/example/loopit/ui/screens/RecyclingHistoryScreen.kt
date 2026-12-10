package com.example.loopit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.TabletMac
import androidx.compose.material.icons.outlined.DevicesOther
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.loopit.R
import com.example.loopit.ui.viewmodel.RecyclingErrorCode
import com.example.loopit.ui.viewmodel.RecyclingViewModel
import java.text.DateFormat
import java.util.Date
import java.util.Locale


val PrimaryPurple = Color(0xFF504DCC)
val SoftPurpleBg = Color(0xFFEEEDFC)
val GoldAccent = Color(0xFFDF911A)
val SoftGoldBg = Color(0xFFFFF8EB)
val BorderGray = Color(0xFFE6E6EC)

enum class RecycledDeviceType {
    SMARTPHONE,
    CHARGER,
    LAPTOP,
    TABLET,
    ACCESSORIES,
    OTHER
}

data class RecyclingRecordItem(
    val id: String,
    val deviceName: String,
    val collectionPoint: String,
    val pointsEarned: Int,
    val recycledAt: Long = 0L,
    val deviceType: RecycledDeviceType = RecycledDeviceType.SMARTPHONE
)

data class RecyclingHistoryUiState(
    val totalDevices: Int = 0,
    val totalPoints: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val loadError: Boolean = false,
    val records: List<RecyclingRecordItem> = emptyList()
)

fun mapIconNameToDeviceType(iconName: String): RecycledDeviceType {
    return when (iconName.trim().lowercase()) {
        "charger", "battery", "charging" -> RecycledDeviceType.CHARGER
        "laptop", "mac", "pc" -> RecycledDeviceType.LAPTOP
        "tablet", "tabletmac" -> RecycledDeviceType.TABLET
        "accessories", "headphones", "audio", "cable" -> RecycledDeviceType.ACCESSORIES
        "smartphone", "phone", "phoneandroid" -> RecycledDeviceType.SMARTPHONE
        else -> RecycledDeviceType.OTHER
    }
}
private fun formatRecycledDate(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return ""
    val formatter = DateFormat.getDateTimeInstance(
        DateFormat.MEDIUM,
        DateFormat.SHORT,
        Locale.getDefault()
    )
    return formatter.format(Date(timestampMillis))
}

@Composable
fun RecyclingHistoryRoute(
    userId: String?,
    recyclingViewModel: RecyclingViewModel,
    onBackClick: () -> Unit = {},
    onItemClick: (RecyclingRecordItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val vmState by recyclingViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(userId) {
        recyclingViewModel.loadHistoryAndStats(userId)
    }

    val sortedRecords = vmState.historyItems
        .sortedByDescending { it.recycledAt }
        .map { item ->
            RecyclingRecordItem(
                id = item.id,
                deviceName = item.deviceName,
                collectionPoint = item.collectionPoint,
                pointsEarned = item.pointsEarned,
                recycledAt = item.recycledAt,
                deviceType = mapIconNameToDeviceType(item.deviceName)
            )
        }

    val computedCount = if (sortedRecords.isNotEmpty()) sortedRecords.size else vmState.totalDevices
    val computedPoints = if (sortedRecords.isNotEmpty()) {
        sortedRecords.sumOf { it.pointsEarned }
    } else {
        vmState.totalPoints
    }

    val errorMessage = vmState.historyErrorCode?.let { code ->
        when (code) {
            RecyclingErrorCode.NOT_SIGNED_IN -> stringResource(R.string.error_not_logged_in)
            else -> stringResource(R.string.error_load_history)
        }
    }

    RecyclingHistoryScreen(
        uiState = RecyclingHistoryUiState(
            totalDevices = computedCount,
            totalPoints = computedPoints,
            isLoading = vmState.isHistoryLoading,
            errorMessage = errorMessage,
            loadError = errorMessage != null,
            records = sortedRecords
        ),
        onBackClick = onBackClick,
        onRetry = { recyclingViewModel.loadHistoryAndStats(userId) },
        onItemClick = onItemClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecyclingHistoryScreen(
    uiState: RecyclingHistoryUiState = RecyclingHistoryUiState(),
    onRetry: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onItemClick: (RecyclingRecordItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.recycling_history_title),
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
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.label_devices_recycled, uiState.totalDevices),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.label_total_points, uiState.totalPoints),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryPurple
                )
            }

            when {
                uiState.isLoading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = PrimaryPurple)
                    }
                }

                uiState.loadError || uiState.errorMessage != null -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = uiState.errorMessage
                                ?: stringResource(R.string.qn_history_load_error),
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onRetry) {
                            Text(stringResource(R.string.qn_retry))
                        }
                    }
                }

                uiState.records.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = stringResource(R.string.cd_empty_history),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.empty_history_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.empty_history_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = uiState.records,
                            key = { it.id }
                        ) { item ->
                            RecyclingHistoryCard(
                                item = item,
                                onClick = { onItemClick(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecyclingHistoryCard(
    item: RecyclingRecordItem,
    onClick: () -> Unit
) {
    val formattedDate = formatRecycledDate(item.recycledAt)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, BorderGray),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SoftPurpleBg,
                modifier = Modifier.size(42.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = deviceTypeIcon(item.deviceType),
                        contentDescription = null,
                        tint = PrimaryPurple,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.deviceName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.collectionPoint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (formattedDate.isNotBlank()) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SoftGoldBg
            ) {
                Text(
                    text = stringResource(R.string.label_points_plus, item.pointsEarned),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = GoldAccent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private fun deviceTypeIcon(type: RecycledDeviceType): ImageVector = when (type) {
    RecycledDeviceType.SMARTPHONE -> Icons.Outlined.PhoneAndroid
    RecycledDeviceType.CHARGER -> Icons.Outlined.BatteryChargingFull
    RecycledDeviceType.LAPTOP -> Icons.Outlined.LaptopMac
    RecycledDeviceType.ACCESSORIES -> Icons.Outlined.Headphones
    RecycledDeviceType.TABLET -> Icons.Outlined.TabletMac
    RecycledDeviceType.OTHER -> Icons.Outlined.DevicesOther
}

@Preview(showBackground = true)
@Composable
private fun RecyclingHistoryScreenPreview() {
    MaterialTheme {
        RecyclingHistoryScreen(
            uiState = RecyclingHistoryUiState(
                totalDevices = 2,
                totalPoints = 320,
                records = listOf(
                    RecyclingRecordItem(
                        id = "1",
                        deviceName = "Laptop",
                        collectionPoint = "District Collection Hub",
                        pointsEarned = 200,
                        recycledAt = 1765380000000L,
                        deviceType = RecycledDeviceType.LAPTOP
                    ),
                    RecyclingRecordItem(
                        id = "2",
                        deviceName = "Smartphone",
                        collectionPoint = "Green Loop Recycling Center",
                        pointsEarned = 120,
                        recycledAt = 1765293600000L,
                        deviceType = RecycledDeviceType.SMARTPHONE
                    )
                )
            )
        )
    }
}