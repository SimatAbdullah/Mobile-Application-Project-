package com.example.loopit.ui.viewmodel

import android.content.Context
import android.content.res.Resources
import com.example.loopit.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.local.entity.Device
import com.example.loopit.data.repository.DeviceRepositoryImpl
import com.example.loopit.domain.repository.DeviceRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DisposalViewModel(
    private val repository: DeviceRepository,
    private val resources: Resources
) : ViewModel() {

    private val _uiState = MutableStateFlow(DisposalUiState())
    val uiState: StateFlow<DisposalUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var loadedDeviceIdentifier: String? = null

    fun loadDeviceGuidance(deviceIdentifier: String?) {

        val cleanedQuery = deviceIdentifier?.trim().orEmpty()

        // Preserve checklist progress for the same recycling flow
        if (
            loadedDeviceIdentifier == cleanedQuery &&
            _uiState.value.guidanceSteps.isNotEmpty() &&
            _uiState.value.errorMessage == null
        ) {
            return
        }

        loadJob?.cancel()

        val displayFallbackName =
            cleanedQuery.ifBlank { resources.getString(R.string.disposal_default_device) }

        _uiState.value = DisposalUiState(
            isLoading = true,
            deviceName = displayFallbackName
        )

        loadedDeviceIdentifier = null

        loadJob = viewModelScope.launch {
            try {

                val matchedDevice =
                    if (cleanedQuery.toIntOrNull() != null) {
                        repository.getDeviceById(
                            cleanedQuery.toInt()
                        )
                    } else {
                        val allDevices = repository.getAllDevices()

                        findMatchingDevice(
                            allDevices,
                            cleanedQuery
                        )
                    }

                val resolvedName =
                    matchedDevice?.name ?: displayFallbackName

                val steps = buildGuidanceSteps(
                    matchedDevice,
                    resolvedName
                )

                val checklist =
                    buildChecklistForDevice(resolvedName)

                loadedDeviceIdentifier = cleanedQuery

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        deviceName = resolvedName,
                        deviceId = matchedDevice?.id,
                        pointValue = matchedDevice?.pointValue,
                        guidanceSteps = steps,
                        checklistItems = checklist,
                        errorMessage = null
                    )
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                loadedDeviceIdentifier = null

                _uiState.value = DisposalUiState(
                    isLoading = false,
                    deviceName = displayFallbackName,
                    deviceId = null,
                    pointValue = null,
                    guidanceSteps = buildGuidanceSteps(
                        null,
                        displayFallbackName
                    ),
                    checklistItems = buildChecklistForDevice(
                        displayFallbackName
                    ),
                    errorMessage = resources.getString(R.string.disposal_load_error)
                )
            }
        }
    }

    fun toggleChecklistItem(itemId: Int) {
        _uiState.update { current ->

            if (current.isLoading) {
                current
            } else {
                val updated = current.checklistItems.map { item ->
                    if (item.id == itemId) {
                        item.copy(isChecked = !item.isChecked)
                    } else {
                        item
                    }
                }

                current.copy(checklistItems = updated)
            }
        }
    }

    fun resetChecklist() {
        _uiState.update { current ->
            current.copy(
                checklistItems = current.checklistItems.map {
                    it.copy(isChecked = false)
                }
            )
        }
    }

    // Clear state when starting a new recycling flow
    fun resetRecyclingFlow() {
        loadJob?.cancel()
        loadJob = null
        loadedDeviceIdentifier = null
        _uiState.value = DisposalUiState()
    }

    private fun findMatchingDevice(
        devices: List<Device>,
        query: String
    ): Device? {

        if (query.isBlank()) return null

        val idMatch = query.toIntOrNull()?.let { id ->
            devices.find { it.id == id }
        }

        if (idMatch != null) return idMatch

        val exactName = devices.find {
            it.name.equals(query, ignoreCase = true)
        }

        if (exactName != null) return exactName

        return devices.find {
            it.name.contains(query, ignoreCase = true) ||
                    query.contains(it.name, ignoreCase = true)
        }
    }

    private fun buildGuidanceSteps(
        device: Device?,
        resolvedName: String
    ): List<GuidanceStepUiModel> {

        val steps = mutableListOf<GuidanceStepUiModel>()

        val dbGuidance =
            device?.disposalGuidance?.trim().orEmpty()

        if (dbGuidance.isNotBlank()) {

            val splitParts = dbGuidance
                .split(Regex("(?<=[.!?])\\s+|\\n+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            if (splitParts.size > 1) {

                splitParts.forEachIndexed { index, part ->

                    steps.add(
                        GuidanceStepUiModel(
                            title = resources.getString(R.string.disposal_step_number, index + 1),
                            description = part,
                            badgeText = "${index + 1}"
                        )
                    )
                }

            } else {

                steps.add(
                    GuidanceStepUiModel(
                        title = resources.getString(R.string.disposal_device_guidance, resolvedName),
                        description = dbGuidance,
                        badgeText = "1"
                    )
                )
            }
        }

        val standardSteps = listOf(
            GuidanceStepUiModel(
                title = resources.getString(R.string.disposal_backup_title),
                description = resources.getString(R.string.disposal_backup_description, resolvedName),
                badgeText = "${steps.size + 1}"
            ),
            GuidanceStepUiModel(
                title = resources.getString(R.string.disposal_battery_title),
                description = resources.getString(R.string.disposal_battery_description),
                badgeText = "${steps.size + 2}"
            ),
            GuidanceStepUiModel(
                title = resources.getString(R.string.disposal_trash_title),
                description = resources.getString(R.string.disposal_trash_description),
                badgeText = "${steps.size + 3}"
            ),
            GuidanceStepUiModel(
                title = resources.getString(R.string.disposal_collection_title),
                description = resources.getString(R.string.disposal_collection_description, resolvedName),
                badgeText = "${steps.size + 4}"
            )
        )

        standardSteps.forEach { std ->

            val alreadyIncluded = steps.any {
                it.description.equals(
                    std.description,
                    ignoreCase = true
                )
            }

            if (!alreadyIncluded) {
                steps.add(
                    std.copy(
                        badgeText = "${steps.size + 1}"
                    )
                )
            }
        }

        return steps
    }

    private fun buildChecklistForDevice(
        deviceName: String
    ): List<ChecklistItemUiModel> {

        return listOf(
            ChecklistItemUiModel(
                id = 1,
                title = resources.getString(R.string.checklist_backup_title),
                subtitle = resources.getString(R.string.checklist_backup_description, deviceName),
                isChecked = false
            ),
            ChecklistItemUiModel(
                id = 2,
                title = resources.getString(R.string.checklist_reset_title),
                subtitle = resources.getString(R.string.checklist_reset_description),
                isChecked = false
            ),
            ChecklistItemUiModel(
                id = 3,
                title = resources.getString(R.string.checklist_accessories_title),
                subtitle = resources.getString(R.string.checklist_accessories_description),
                isChecked = false
            ),
            ChecklistItemUiModel(
                id = 4,
                title = resources.getString(R.string.checklist_transport_title),
                subtitle = resources.getString(R.string.checklist_transport_description),
                isChecked = false
            )
        )
    }
}

class DisposalViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (
            modelClass.isAssignableFrom(
                DisposalViewModel::class.java
            )
        ) {

            val db = LoopitDatabase.getDatabase(
                context.applicationContext
            )

            val repository = DeviceRepositoryImpl(
                db.deviceDao()
            )

            return DisposalViewModel(
                repository = repository,
                resources = context.applicationContext.resources
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}
