package com.example.loopit.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.repository.RecyclingHistoryRepository
import com.example.loopit.ui.screens.RecycledDeviceType
import com.example.loopit.ui.screens.RecyclingHistoryUiState
import com.example.loopit.ui.screens.RecyclingRecordItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RecyclingHistoryViewModel(private val repository: RecyclingHistoryRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(RecyclingHistoryUiState())
    val uiState: StateFlow<RecyclingHistoryUiState> = _uiState.asStateFlow()
    private var activeId: String? = null
    private var loadJob: Job? = null
    private var generation = 0L

    fun load(userId: String?) {
        loadJob?.cancel()
        val id = userId.orEmpty()
        activeId = id
        val requestId = ++generation
        _uiState.value = RecyclingHistoryUiState(isLoading = true)
        if (id.isBlank()) {
            _uiState.value = RecyclingHistoryUiState(loadError = true)
            return
        }
        loadJob = viewModelScope.launch {
            try {
                val snapshot = repository.load(id)
                if (requestId != generation || activeId != id) return@launch
                _uiState.value = RecyclingHistoryUiState(
                    totalDevices = snapshot.records.size,
                    totalPoints = snapshot.records.sumOf { it.pointsEarned },
                    records = snapshot.records.map { record ->
                        val name = snapshot.deviceNames[record.deviceId] ?: "Other Devices"
                        val type = when (name.lowercase()) {
                            "charger" -> RecycledDeviceType.CHARGER
                            "laptop" -> RecycledDeviceType.LAPTOP
                            "tablet" -> RecycledDeviceType.TABLET
                            "accessories" -> RecycledDeviceType.ACCESSORIES
                            "smartphone" -> RecycledDeviceType.SMARTPHONE
                            else -> RecycledDeviceType.OTHER
                        }
                        RecyclingRecordItem(
                            id = record.id.toString(),
                            deviceName = name,
                            collectionPoint = snapshot.collectionPointNames[record.collectionPointId].orEmpty(),
                            pointsEarned = record.pointsEarned,
                            deviceType = type
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (requestId == generation && activeId == id) {
                    _uiState.value = RecyclingHistoryUiState(loadError = true)
                }
            }
        }
    }

    fun retry() = load(activeId)
}

class RecyclingHistoryViewModelFactory(context: Context) : ViewModelProvider.Factory {
    private val database = LoopitDatabase.getDatabase(context.applicationContext)
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RecyclingHistoryViewModel::class.java)) {
            return RecyclingHistoryViewModel(RecyclingHistoryRepository(database)) as T
        }
        throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
