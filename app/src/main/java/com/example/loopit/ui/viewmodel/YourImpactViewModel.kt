package com.example.loopit.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loopit.R
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.repository.ImpactRepositoryImpl
import com.example.loopit.domain.repository.ImpactRepository
import com.example.loopit.ui.screens.MonthlyActivityStat
import com.example.loopit.ui.screens.RecycledCategoryStat
import com.example.loopit.ui.screens.YourImpactUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class YourImpactViewModel(
    private val repository: ImpactRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        YourImpactUiState(isLoading = true)
    )

    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var loadedUserId: String? = null

    fun load(userId: String?) {

        loadJob?.cancel()

        if (userId.isNullOrBlank()) {

            loadedUserId = null

            _uiState.value = YourImpactUiState(
                errorMessage = R.string.reem_impact_login_required
            )

            return
        }

        if (loadedUserId != userId) {

            _uiState.value = YourImpactUiState(
                isLoading = true
            )

        } else {

            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )
        }

        loadedUserId = userId

        loadJob = viewModelScope.launch {

            try {

                val impact = repository.getImpact(userId)

                val zoneId = ZoneId.systemDefault()

                val currentMonth = YearMonth.now(zoneId)

                val months = (5 downTo 0).map {
                    currentMonth.minusMonths(it.toLong())
                }

                val formatter = DateTimeFormatter.ofPattern(
                    "MMM",
                    Locale.getDefault()
                )

                // Count recycling records by month and year
                val monthlyCounts = impact.records
                    .groupingBy { record ->

                        YearMonth.from(
                            Instant.ofEpochMilli(record.recycledAt)
                                .atZone(zoneId)
                        )
                    }
                    .eachCount()

                val monthlyActivity = months.map { month ->

                    MonthlyActivityStat(
                        month = month.format(formatter),
                        count = monthlyCounts[month] ?: 0
                    )
                }

                // Count recycling records using actual device IDs
                val deviceCounts = impact.records
                    .groupingBy { it.deviceId }
                    .eachCount()

                val recycledCategories = impact.devices
                    .sortedBy { it.name.lowercase(Locale.ROOT) }
                    .map { device ->

                        RecycledCategoryStat(
                            badge = buildDeviceBadge(device.name),
                            name = device.name,
                            count = deviceCounts[device.id] ?: 0
                        )
                    }

                _uiState.value = YourImpactUiState(
                    devicesRecycled = impact.devicesRecycled,
                    pointsEarned = impact.pointsEarned,
                    monthlyActivity = monthlyActivity,
                    recycledCategories = recycledCategories,
                    isLoading = false,
                    errorMessage = null
                )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = R.string.reem_impact_load_error
                )
            }
        }
    }

    private fun buildDeviceBadge(name: String): String {

        val words = name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        return when {

            words.isEmpty() -> "?"

            words.size == 1 ->
                words.first().take(2)
                    .uppercase(Locale.ROOT)

            else ->
                words.take(2)
                    .joinToString("") { it.take(1) }
                    .uppercase(Locale.ROOT)
        }
    }

    fun cancelLoad() {

        loadJob?.cancel()
        loadJob = null
    }
}

class YourImpactViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (
            modelClass.isAssignableFrom(
                YourImpactViewModel::class.java
            )
        ) {

            val database = LoopitDatabase.getDatabase(
                context.applicationContext
            )

            return YourImpactViewModel(
                repository = ImpactRepositoryImpl(database)
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}