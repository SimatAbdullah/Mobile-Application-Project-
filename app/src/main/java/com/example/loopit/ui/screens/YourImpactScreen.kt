package com.example.loopit.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.repository.RewardsRepositoryImpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

data class MonthlyActivityStat(
    val month: String,
    val count: Int
)

data class RecycledCategoryStat(
    val badge: String,
    val name: String,
    val count: Int
)

data class YourImpactUiState(
    val devicesRecycled: Int = 0,
    val pointsEarned: Int = 0,
    val monthlyActivity: List<MonthlyActivityStat> = defaultMonthlyActivity(),
    val recycledCategories: List<RecycledCategoryStat> = defaultRecycledCategories()
)

private fun defaultMonthlyActivity(): List<MonthlyActivityStat> = listOf(
    MonthlyActivityStat("May", 0),
    MonthlyActivityStat("Jun", 0),
    MonthlyActivityStat("Jul", 0),
    MonthlyActivityStat("Aug", 0),
    MonthlyActivityStat("Sep", 0),
    MonthlyActivityStat("Oct", 0)
)

private fun defaultRecycledCategories(): List<RecycledCategoryStat> = listOf(
    RecycledCategoryStat("SP", "Smartphone", 0),
    RecycledCategoryStat("CH", "Charger", 0),
    RecycledCategoryStat("LP", "Laptop", 0),
    RecycledCategoryStat("AC", "Accessories", 0)
)

private val PurplePrimary = Color(0xFF6B3CE9)
private val PurpleLightBg = Color(0xFFF3EFFE)
private val PurpleSoftBar = Color(0xFFE7E2FA)
private val TextDark = Color(0xFF1A1A2E)
private val TextMuted = Color(0xFF7A7A8C)
private val BackgroundGray = Color(0xFFFAFAFC)

@Composable
fun YourImpactRoute(
    userId: String?,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {}
) {
    val context: Context = LocalContext.current
    val db = remember(context) { LoopitDatabase.getDatabase(context) }
    val rewardsRepository = remember(db) { RewardsRepositoryImpl(db) }
    val recyclingRecordDao = remember(db) { db.recyclingRecordDao() }
    val deviceDao = remember(db) { db.deviceDao() }

    var uiState by remember(userId) { mutableStateOf(YourImpactUiState()) }

    LaunchedEffect(userId) {
        if (userId.isNullOrBlank()) {
            uiState = YourImpactUiState()
            return@LaunchedEffect
        }

        val loadedState = withContext(Dispatchers.IO) {
            val rewards = rewardsRepository.getRewards(userId)
            val records = recyclingRecordDao.getByUser(userId)
            val devicesById = deviceDao.getAll().associateBy { it.id }

            val monthOrder = listOf("May", "Jun", "Jul", "Aug", "Sep", "Oct")
            val monthCounts = mutableMapOf<String, Int>().apply {
                monthOrder.forEach { put(it, 0) }
            }

            val categoryCounts = mutableMapOf(
                "Smartphone" to 0,
                "Charger" to 0,
                "Laptop" to 0,
                "Accessories" to 0
            )

            val calendar = Calendar.getInstance()
            records.forEach { record ->
                calendar.timeInMillis = record.recycledAt
                val monthName = calendar.getDisplayName(
                    Calendar.MONTH,
                    Calendar.SHORT,
                    Locale.ENGLISH
                ).orEmpty()

                if (monthName in monthCounts) {
                    monthCounts[monthName] = (monthCounts[monthName] ?: 0) + 1
                }

                val deviceName = devicesById[record.deviceId]?.name.orEmpty().lowercase(Locale.ROOT)
                when {
                    "phone" in deviceName || "mobile" in deviceName || "smart" in deviceName -> {
                        categoryCounts["Smartphone"] = (categoryCounts["Smartphone"] ?: 0) + 1
                    }
                    "charge" in deviceName || "cable" in deviceName || "adapter" in deviceName -> {
                        categoryCounts["Charger"] = (categoryCounts["Charger"] ?: 0) + 1
                    }
                    "laptop" in deviceName || "notebook" in deviceName || "mac" in deviceName -> {
                        categoryCounts["Laptop"] = (categoryCounts["Laptop"] ?: 0) + 1
                    }
                    else -> {
                        categoryCounts["Accessories"] = (categoryCounts["Accessories"] ?: 0) + 1
                    }
                }
            }

            YourImpactUiState(
                devicesRecycled = rewards.recycledDevicesCount,
                pointsEarned = rewards.totalPoints,
                monthlyActivity = monthOrder.map { month ->
                    MonthlyActivityStat(
                        month = month,
                        count = monthCounts[month] ?: 0
                    )
                },
                recycledCategories = listOf(
                    RecycledCategoryStat("SP", "Smartphone", categoryCounts["Smartphone"] ?: 0),
                    RecycledCategoryStat("CH", "Charger", categoryCounts["Charger"] ?: 0),
                    RecycledCategoryStat("LP", "Laptop", categoryCounts["Laptop"] ?: 0),
                    RecycledCategoryStat("AC", "Accessories", categoryCounts["Accessories"] ?: 0)
                )
            )
        }

        uiState = loadedState
    }

    YourImpactScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        modifier = modifier
    )
}

@Composable
fun YourImpactScreen(
    uiState: YourImpactUiState,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val maxMonthCount = (uiState.monthlyActivity.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val totalCategoryCount = uiState.recycledCategories.sumOf { it.count }.coerceAtLeast(1)

    Scaffold(
        containerColor = BackgroundGray,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "←",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    modifier = Modifier
                        .clickable { onBackClick() }
                        .padding(4.dp)
                )
                Text(
                    text = "Your Impact",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ImpactMetricCard(
                    value = "${uiState.devicesRecycled}",
                    label = "Devices recycled",
                    modifier = Modifier.weight(1f)
                )
                ImpactMetricCard(
                    value = "${uiState.pointsEarned}",
                    label = "Points earned",
                    modifier = Modifier.weight(1f)
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(PurpleLightBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "||",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = PurplePrimary
                            )
                        }
                        Text(
                            text = "Recycling Activity",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        uiState.monthlyActivity.forEach { stat ->
                            val hasActivity = stat.count > 0 && uiState.devicesRecycled > 0
                            val fraction = if (!hasActivity) {
                                0.05f
                            } else {
                                (stat.count.toFloat() / maxMonthCount.toFloat()).coerceIn(0.2f, 1f)
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .height((82 * fraction).dp)
                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                        .background(if (hasActivity) PurplePrimary else PurpleSoftBar)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stat.month,
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Recycled Categories",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    uiState.recycledCategories.forEach { category ->
                        val actualCount = if (uiState.devicesRecycled == 0) 0 else category.count
                        val progress = if (uiState.devicesRecycled == 0) {
                            0f
                        } else {
                            (actualCount.toFloat() / totalCategoryCount.toFloat()).coerceIn(0f, 1f)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(PurpleLightBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = category.badge,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PurplePrimary
                                )
                            }

                            Text(
                                text = category.name,
                                fontSize = 13.sp,
                                color = TextDark,
                                modifier = Modifier.width(86.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(PurpleSoftBar)
                            ) {
                                if (progress > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(progress)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(PurplePrimary)
                                    )
                                }
                            }

                            Text(
                                text = "$actualCount",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(20.dp)
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PurpleLightBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(PurplePrimary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✦",
                                fontSize = 10.sp,
                                color = PurplePrimary
                            )
                        }
                        Text(
                            text = "Your Environmental Impact",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PurplePrimary
                        )
                    }

                    Text(
                        text = "${uiState.devicesRecycled} electronic devices responsibly recycled",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    Text(
                        text = "Keep recycling to make a bigger impact.",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun ImpactMetricCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextDark
            )
            Text(
                text = label,
                fontSize = 12.sp,
                color = TextMuted
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun YourImpactScreenPreview() {
    YourImpactScreen(
        uiState = YourImpactUiState(
            devicesRecycled = 0,
            pointsEarned = 0
        ),
        onBackClick = {}
    )
}