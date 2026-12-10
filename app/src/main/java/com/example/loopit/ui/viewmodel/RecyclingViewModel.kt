package com.example.loopit.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopit.data.repository.CollectionPointNotFoundException
import com.example.loopit.data.repository.DeviceNotAcceptedException
import com.example.loopit.data.repository.DeviceNotFoundException
import com.example.loopit.data.repository.NotSignedInException
import com.example.loopit.domain.model.RecyclingHistoryItem
import com.example.loopit.domain.repository.RecyclingRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


enum class RecyclingErrorCode {
    NOT_SIGNED_IN,
    DEVICE_NOT_FOUND,
    COLLECTION_POINT_NOT_FOUND,
    DEVICE_NOT_ACCEPTED,
    LOAD_DETAILS_FAILED,
    SAVE_RECORD_FAILED,
    LOAD_HISTORY_FAILED
}

data class SavedRecyclingResult(
    val recordId: Long,
    val deviceName: String,
    val collectionPointName: String,
    val pointsEarned: Int,
    val recycledAt: Long,
    val newlyEarnedBadges: List<String> = emptyList(),
    val pointsNotificationsEnabled: Boolean = false
)

data class RecyclingUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val isDeviceAccepted: Boolean = false,
    val resolvedDeviceId: Int? = null,
    val resolvedCollectionPointId: Int? = null,
    val deviceName: String = "",
    val collectionPointName: String = "",
    val pointsEarned: Int = 0,
    val errorCode: RecyclingErrorCode? = null,
    val savedResult: SavedRecyclingResult? = null,
    val totalDevices: Int = 0,
    val totalPoints: Int = 0,
    val isHistoryLoading: Boolean = false,
    val historyErrorCode: RecyclingErrorCode? = null,
    val historyItems: List<RecyclingHistoryItem> = emptyList()
)

class RecyclingViewModel(
    private val recyclingRepository: RecyclingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecyclingUiState())
    val uiState: StateFlow<RecyclingUiState> = _uiState.asStateFlow()

    private var saveJob: Job? = null
    private var detailsJob: Job? = null
    private var historyJob: Job? = null

    fun loadDetailsByIds(
        collectionPointId: Int,
        deviceId: Int
    ) {
        detailsJob?.cancel()
        detailsJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    isDeviceAccepted = false,
                    resolvedDeviceId = null,
                    resolvedCollectionPointId = null,
                    pointsEarned = 0,
                    errorCode = null,
                    saveSuccess = false,
                    savedResult = null
                )
            }
            try {
                val details = recyclingRepository.getRecyclingDetailsByIds(
                    collectionPointId = collectionPointId,
                    deviceId = deviceId
                )
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isDeviceAccepted = details.isAccepted,
                        resolvedDeviceId = details.device.id,
                        resolvedCollectionPointId = details.collectionPoint.id,
                        deviceName = details.device.name,
                        collectionPointName = details.collectionPoint.name,
                        pointsEarned = details.pointsValue,
                        errorCode = if (details.isAccepted) null else RecyclingErrorCode.DEVICE_NOT_ACCEPTED
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isDeviceAccepted = false,
                        errorCode = mapExceptionToErrorCode(
                            e,
                            fallback = RecyclingErrorCode.LOAD_DETAILS_FAILED
                        )
                    )
                }
            }
        }
    }

    fun loadDetailsByNames(
        deviceName: String,
        collectionPointName: String
    ) {
        if (deviceName.isBlank() || collectionPointName.isBlank()) return

        detailsJob?.cancel()
        detailsJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    isDeviceAccepted = false,
                    resolvedDeviceId = null,
                    resolvedCollectionPointId = null,
                    pointsEarned = 0,
                    errorCode = null,
                    saveSuccess = false,
                    savedResult = null
                )
            }
            try {
                val details = recyclingRepository.getRecyclingDetailsByNames(
                    deviceName = deviceName,
                    collectionPointName = collectionPointName
                )
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isDeviceAccepted = details.isAccepted,
                        resolvedDeviceId = details.device.id,
                        resolvedCollectionPointId = details.collectionPoint.id,
                        deviceName = details.device.name,
                        collectionPointName = details.collectionPoint.name,
                        pointsEarned = details.pointsValue,
                        errorCode = if (details.isAccepted) null else RecyclingErrorCode.DEVICE_NOT_ACCEPTED
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isDeviceAccepted = false,
                        errorCode = mapExceptionToErrorCode(
                            e,
                            fallback = RecyclingErrorCode.LOAD_DETAILS_FAILED
                        )
                    )
                }
            }
        }
    }

    fun saveRecycling(
        userId: String?,
        collectionPointId: Int? = null,
        deviceId: Int? = null,
        deviceName: String? = null,
        collectionPointName: String? = null
    ) {
        val current = _uiState.value
        if (current.isSaving || current.saveSuccess || current.savedResult != null || saveJob?.isActive == true) {
            return
        }

        if (userId.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    isSaving = false,
                    saveSuccess = false,
                    errorCode = RecyclingErrorCode.NOT_SIGNED_IN
                )
            }
            return
        }

        saveJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    errorCode = null,
                    saveSuccess = false
                )
            }
            try {
                val targetDeviceId: Int
                val targetPointId: Int
                val resolvedDeviceName: String
                val resolvedPointName: String

                if (collectionPointId != null && deviceId != null) {
                    val details = recyclingRepository.getRecyclingDetailsByIds(
                        collectionPointId = collectionPointId,
                        deviceId = deviceId
                    )
                    if (!details.isAccepted) {
                        throw DeviceNotAcceptedException()
                    }
                    targetDeviceId = details.device.id
                    targetPointId = details.collectionPoint.id
                    resolvedDeviceName = details.device.name
                    resolvedPointName = details.collectionPoint.name
                } else {
                    val nameDevice = deviceName?.takeIf { it.isNotBlank() }
                        ?: throw DeviceNotFoundException()
                    val namePoint = collectionPointName?.takeIf { it.isNotBlank() }
                        ?: throw CollectionPointNotFoundException()

                    val details = recyclingRepository.getRecyclingDetailsByNames(
                        deviceName = nameDevice,
                        collectionPointName = namePoint
                    )
                    if (!details.isAccepted) {
                        throw DeviceNotAcceptedException()
                    }
                    targetDeviceId = details.device.id
                    targetPointId = details.collectionPoint.id
                    resolvedDeviceName = details.device.name
                    resolvedPointName = details.collectionPoint.name
                }

                val savedRecord = recyclingRepository.saveRecyclingRecord(
                    userId = userId,
                    deviceId = targetDeviceId,
                    collectionPointId = targetPointId,
                    recycledAt = System.currentTimeMillis()
                )

                val result = SavedRecyclingResult(
                    recordId = savedRecord.recordId,
                    deviceName = resolvedDeviceName,
                    collectionPointName = resolvedPointName,
                    pointsEarned = savedRecord.pointsEarned,
                    recycledAt = savedRecord.recycledAt,
                    newlyEarnedBadges = savedRecord.newlyEarnedBadges,
                    pointsNotificationsEnabled = savedRecord.pointsNotificationsEnabled
                )

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveSuccess = true,
                        isDeviceAccepted = true,
                        resolvedDeviceId = targetDeviceId,
                        resolvedCollectionPointId = targetPointId,
                        deviceName = resolvedDeviceName,
                        collectionPointName = resolvedPointName,
                        pointsEarned = savedRecord.pointsEarned,
                        savedResult = result,
                        errorCode = null
                    )
                }

                refreshHistoryAndStatsInternal(userId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveSuccess = false,
                        savedResult = null,
                        errorCode = mapExceptionToErrorCode(
                            e,
                            fallback = RecyclingErrorCode.SAVE_RECORD_FAILED
                        )
                    )
                }
            } finally {
                saveJob = null
            }
        }
    }

    fun loadHistoryAndStats(userId: String?) {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isHistoryLoading = true,
                    historyItems = emptyList(),
                    totalDevices = 0,
                    totalPoints = 0,
                    historyErrorCode = null
                )
            }
            if (userId.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        isHistoryLoading = false,
                        historyItems = emptyList(),
                        totalDevices = 0,
                        totalPoints = 0,
                        historyErrorCode = null
                    )
                }
                return@launch
            }
            refreshHistoryAndStatsInternal(userId)
        }
    }

    fun clearUserSessionData() {
        detailsJob?.cancel()
        historyJob?.cancel()
        saveJob?.cancel()
        saveJob = null
        _uiState.value = RecyclingUiState()
    }

    fun consumeSaveNavigation() {
        _uiState.update {
            it.copy(
                isSaving = false,
                saveSuccess = false,
                errorCode = null
            )
        }
    }

    fun resetForNewEntry() {
        if (_uiState.value.isSaving) return
        detailsJob?.cancel()
        saveJob?.cancel()
        saveJob = null
        _uiState.update {
            it.copy(
                isLoading = false,
                isSaving = false,
                isDeviceAccepted = false,
                resolvedDeviceId = null,
                resolvedCollectionPointId = null,
                deviceName = "",
                collectionPointName = "",
                pointsEarned = 0,
                saveSuccess = false,
                errorCode = null,
                savedResult = null
            )
        }
    }

    private suspend fun refreshHistoryAndStatsInternal(userId: String) {
        try {
            val items = recyclingRepository.getRecyclingHistory(userId)
            val totalDevices = recyclingRepository.getTotalRecycled(userId)
            val totalPoints = recyclingRepository.getTotalPoints(userId)
            _uiState.update {
                it.copy(
                    isHistoryLoading = false,
                    historyItems = items,
                    totalDevices = totalDevices,
                    totalPoints = totalPoints,
                    historyErrorCode = null
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isHistoryLoading = false,
                    historyErrorCode = mapExceptionToErrorCode(
                        e,
                        fallback = RecyclingErrorCode.LOAD_HISTORY_FAILED
                    )
                )
            }
        }
    }

    private fun mapExceptionToErrorCode(
        e: Exception,
        fallback: RecyclingErrorCode
    ): RecyclingErrorCode {
        return when (e) {
            is NotSignedInException -> RecyclingErrorCode.NOT_SIGNED_IN
            is DeviceNotFoundException -> RecyclingErrorCode.DEVICE_NOT_FOUND
            is CollectionPointNotFoundException -> RecyclingErrorCode.COLLECTION_POINT_NOT_FOUND
            is DeviceNotAcceptedException -> RecyclingErrorCode.DEVICE_NOT_ACCEPTED
            else -> fallback
        }
    }
}