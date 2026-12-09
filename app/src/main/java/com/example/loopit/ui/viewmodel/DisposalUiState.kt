package com.example.loopit.ui.viewmodel

import androidx.compose.runtime.Immutable

@Immutable
data class GuidanceStepUiModel(
    val title: String,
    val description: String,
    val badgeText: String
)

@Immutable
data class ChecklistItemUiModel(
    val id: Int,
    val title: String,
    val subtitle: String,
    val isChecked: Boolean = false
)

@Immutable
data class DisposalUiState(
    val isLoading: Boolean = false,
    val deviceName: String = "Smartphone",
    val deviceId: Int? = null,
    val pointValue: Int? = null,
    val guidanceSteps: List<GuidanceStepUiModel> = emptyList(),
    val checklistItems: List<ChecklistItemUiModel> = emptyList(),
    val errorMessage: String? = null
) {
    val checkedCount: Int
        get() = checklistItems.count { it.isChecked }

    val totalCount: Int
        get() = checklistItems.size

    val progressFraction: Float
        get() = if (totalCount == 0) 0f else checkedCount.toFloat() / totalCount.toFloat()

    val isAllChecklistCompleted: Boolean
        get() = totalCount > 0 && checkedCount == totalCount
}