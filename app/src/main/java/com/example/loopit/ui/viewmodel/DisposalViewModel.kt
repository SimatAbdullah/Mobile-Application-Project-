package com.example.loopit.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.local.dao.DeviceDao
import com.example.loopit.data.local.entity.Device
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DisposalViewModel(
    private val deviceDao: DeviceDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(DisposalUiState())
    val uiState: StateFlow<DisposalUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun loadDeviceGuidance(deviceIdentifier: String?) {
        loadJob?.cancel()

        val cleanedQuery = deviceIdentifier?.trim().orEmpty()
        val displayFallbackName = cleanedQuery.ifBlank { "Smartphone" }

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    deviceName = displayFallbackName,
                    errorMessage = null
                )
            }

            try {
                val allDevices = deviceDao.getAll()
                val matchedDevice = findMatchingDevice(allDevices, cleanedQuery)

                val resolvedName = matchedDevice?.name ?: displayFallbackName
                val steps = buildGuidanceSteps(matchedDevice, resolvedName)
                val checklist = buildChecklistForDevice(resolvedName)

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
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        deviceName = displayFallbackName,
                        guidanceSteps = buildGuidanceSteps(null, displayFallbackName),
                        checklistItems = buildChecklistForDevice(displayFallbackName),
                        errorMessage = "Unable to load device guidance from database. Showing default steps."
                    )
                }
            }
        }
    }

    fun toggleChecklistItem(itemId: Int) {
        _uiState.update { current ->
            val updated = current.checklistItems.map { item ->
                if (item.id == itemId) item.copy(isChecked = !item.isChecked) else item
            }
            current.copy(checklistItems = updated)
        }
    }

    fun resetChecklist() {
        _uiState.update { current ->
            current.copy(
                checklistItems = current.checklistItems.map { it.copy(isChecked = false) }
            )
        }
    }

    private fun findMatchingDevice(devices: List<Device>, query: String): Device? {
        if (query.isBlank()) return devices.firstOrNull()

        val idMatch = query.toIntOrNull()?.let { id ->
            devices.find { it.id == id }
        }
        if (idMatch != null) return idMatch

        val exactName = devices.find { it.name.equals(query, ignoreCase = true) }
        if (exactName != null) return exactName

        return devices.find {
            it.name.contains(query, ignoreCase = true) ||
                    query.contains(it.name, ignoreCase = true)
        }
    }

    private fun buildGuidanceSteps(device: Device?, resolvedName: String): List<GuidanceStepUiModel> {
        val steps = mutableListOf<GuidanceStepUiModel>()

        val dbGuidance = device?.disposalGuidance?.trim().orEmpty()
        if (dbGuidance.isNotBlank()) {
            val splitParts = dbGuidance
                .split(Regex("(?<=[.!?])\\s+|\\n+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            if (splitParts.size > 1) {
                splitParts.forEachIndexed { index, part ->
                    steps.add(
                        GuidanceStepUiModel(
                            title = "Step ${index + 1}",
                            description = part,
                            badgeText = "${index + 1}"
                        )
                    )
                }
            } else {
                steps.add(
                    GuidanceStepUiModel(
                        title = "$resolvedName Recycling Guidance",
                        description = dbGuidance,
                        badgeText = "1"
                    )
                )
            }
        }

        val standardSteps = listOf(
            GuidanceStepUiModel(
                title = "Back up & wipe personal data",
                description = "Back up files, sign out of accounts, and factory reset if data is stored on $resolvedName.",
                badgeText = "${steps.size + 1}"
            ),
            GuidanceStepUiModel(
                title = "Battery safety",
                description = "Do not puncture, crush, or expose batteries to high heat or moisture.",
                badgeText = "${steps.size + 2}"
            ),
            GuidanceStepUiModel(
                title = "No household trash",
                description = "Never place e-waste in regular household bins due to hazardous materials.",
                badgeText = "${steps.size + 3}"
            ),
            GuidanceStepUiModel(
                title = "Use a certified collection point",
                description = "Drop off $resolvedName at an approved Loopit collection point.",
                badgeText = "${steps.size + 4}"
            )
        )

        standardSteps.forEach { std ->
            val alreadyIncluded = steps.any {
                it.description.equals(std.description, ignoreCase = true)
            }
            if (!alreadyIncluded) {
                steps.add(
                    std.copy(badgeText = "${steps.size + 1}")
                )
            }
        }

        return steps
    }

    private fun buildChecklistForDevice(deviceName: String): List<ChecklistItemUiModel> {
        return listOf(
            ChecklistItemUiModel(
                id = 1,
                title = "Data backed up & accounts signed out",
                subtitle = "Personal files saved and cloud/local accounts removed from $deviceName.",
                isChecked = false
            ),
            ChecklistItemUiModel(
                id = 2,
                title = "Factory reset completed (if applicable)",
                subtitle = "Sensitive information erased before handing over the device.",
                isChecked = false
            ),
            ChecklistItemUiModel(
                id = 3,
                title = "Accessories & cables separated",
                subtitle = "Chargers, SIM trays, or removable parts kept safe or sorted.",
                isChecked = false
            ),
            ChecklistItemUiModel(
                id = 4,
                title = "Safe for transport to collection point",
                subtitle = "Device is undamaged and ready for safe recycling drop-off.",
                isChecked = false
            )
        )
    }
}

class DisposalViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DisposalViewModel::class.java)) {
            val db = LoopitDatabase.getDatabase(context.applicationContext)
            return DisposalViewModel(db.deviceDao()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}