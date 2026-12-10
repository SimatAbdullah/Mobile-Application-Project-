package com.example.loopit.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopit.data.UserSessionManager
import com.example.loopit.data.local.dao.CollectionPointDao
import com.example.loopit.data.local.dao.CollectionPointDeviceDao
import com.example.loopit.data.local.dao.DeviceDao
import com.example.loopit.data.local.dao.RecyclingRecordDao
import com.example.loopit.data.local.entity.RecyclingRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
/**/
data class RecyclingUiState(
    val isLoading: Boolean = false,
    val deviceName: String = "",
    val collectionPointName: String = "",
    val pointsEarned: Int = 0,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false
)

class RecyclingViewModel(
    private val deviceDao: DeviceDao,
    private val collectionPointDao: CollectionPointDao,
    private val collectionPointDeviceDao: CollectionPointDeviceDao,
    private val recyclingRecordDao: RecyclingRecordDao,
    private val userSessionManager: UserSessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecyclingUiState())
    val uiState = _uiState.asStateFlow()

    fun loadRecyclingDetails(
        collectionPointId: Int,
        deviceId: Int
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null
                )
            }

            try {
                val device = deviceDao.getById(deviceId)
                    ?: throw IllegalStateException("Device not found.")

                val collectionPoint =
                    collectionPointDao.getById(collectionPointId)
                        ?: throw IllegalStateException(
                            "Collection point not found."
                        )

                val acceptedDevices =
                    collectionPointDeviceDao.getDevicesByCollectionPoint(
                        collectionPointId
                    )

                val isAccepted = acceptedDevices.any {
                    it.id == deviceId
                }

                if (!isAccepted) {
                    throw IllegalStateException(
                        "This collection point does not accept this device."
                    )
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        deviceName = device.name,
                        collectionPointName = collectionPoint.name,
                        pointsEarned = device.pointValue,
                        errorMessage = null
                    )
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message
                            ?: "Unable to load recycling details."
                    )
                }
            }
        }
    }

    fun saveRecyclingRecord(
        collectionPointId: Int,
        deviceId: Int
    ) {
        if (_uiState.value.isSaving || _uiState.value.saveSuccess) {
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    errorMessage = null
                )
            }

            try {
                val userId = userSessionManager.getUserId()
                    ?: throw IllegalStateException(
                        "Please log in before recording recycling."
                    )

                val device = deviceDao.getById(deviceId)
                    ?: throw IllegalStateException("Device not found.")

                val collectionPoint =
                    collectionPointDao.getById(collectionPointId)
                        ?: throw IllegalStateException(
                            "Collection point not found."
                        )

                val acceptedDevices =
                    collectionPointDeviceDao.getDevicesByCollectionPoint(
                        collectionPointId
                    )

                if (acceptedDevices.none { it.id == deviceId }) {
                    throw IllegalStateException(
                        "This collection point does not accept this device."
                    )
                }

                val record = RecyclingRecord(
                    userId = userId,
                    deviceId = deviceId,
                    collectionPointId = collectionPointId,
                    pointsEarned = device.pointValue,
                    recycledAt = System.currentTimeMillis()
                )

                recyclingRecordDao.insert(record)

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveSuccess = true,
                        deviceName = device.name,
                        collectionPointName = collectionPoint.name,
                        pointsEarned = device.pointValue,
                        errorMessage = null
                    )
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveSuccess = false,
                        errorMessage = e.message
                            ?: "Unable to save recycling record."
                    )
                }
            }
        }
    }

    fun resetSaveState() {
        _uiState.update {
            it.copy(
                isSaving = false,
                saveSuccess = false,
                errorMessage = null
            )
        }
    }
}
