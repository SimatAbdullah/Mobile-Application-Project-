package com.example.loopit.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.local.dao.UserDao
import com.example.loopit.data.local.dao.RecyclingRecordDao
import com.example.loopit.data.local.dao.UserBadgeDao
import com.example.loopit.ui.notifications.RecyclingReminderScheduler
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class RecentActivity(open val occurredAt: Long) {
    data class Recycled(val deviceName: String, val pointsEarned: Int, override val occurredAt: Long) : RecentActivity(occurredAt)
    data class Badge(val badgeTitle: String, override val occurredAt: Long) : RecentActivity(occurredAt)
}

// Notification preferences and recent activity come from Room.
data class NotificationsUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isReady: Boolean = false,
    val remindersEnabled: Boolean = true,
    val pointsEnabled: Boolean = true,
    val newCollectionPointsEnabled: Boolean = false,
    val loadError: Boolean = false,
    val saveError: Boolean = false,
    val recentActivity: List<RecentActivity> = emptyList()
)

class NotificationsViewModel(
    private val context: Context,
    private val userDao: UserDao,
    private val recyclingRecordDao: RecyclingRecordDao,
    private val userBadgeDao: UserBadgeDao
) : ViewModel() {
    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    private var currentUserId: String? = null
    private var loadJob: Job? = null
    private var recentJob: Job? = null

    fun loadPreferences(userId: String?) {
        val normalizedId = userId?.trim().orEmpty()
        if (currentUserId == normalizedId && _uiState.value.isReady) return

        loadJob?.cancel()
        recentJob?.cancel()
        currentUserId = normalizedId
        _uiState.value = NotificationsUiState()

        if (normalizedId.isBlank()) {
            _uiState.value = NotificationsUiState(
                isLoading = false,
                loadError = true
            )
            return
        }

        loadJob = viewModelScope.launch {
            try {
                val user = userDao.getById(normalizedId)
                if (currentUserId != normalizedId) return@launch

                _uiState.value = if (user == null) {
                    NotificationsUiState(isLoading = false, loadError = true)
                } else {
                    NotificationsUiState(
                        isLoading = false,
                        isReady = true,
                        remindersEnabled = user.remindersEnabled,
                        pointsEnabled = user.pointNotifEnabled,
                        newCollectionPointsEnabled = user.newpointsNotifEnabled
                    )
                }
                if (user != null) {
                    RecyclingReminderScheduler.sync(context, normalizedId, user.remindersEnabled)
                    recentJob = viewModelScope.launch {
                        combine(
                            recyclingRecordDao.observeRecent(normalizedId),
                            userBadgeDao.observeRecent(normalizedId)
                        ) { records, badges ->
                            (records.map {
                                RecentActivity.Recycled(it.deviceName, it.pointsEarned, it.recycledAt)
                            } + badges.map {
                                RecentActivity.Badge(it.badgeTitle, it.earnedAt)
                            }).sortedByDescending { it.occurredAt }.take(20)
                        }.collect { recent ->
                            if (currentUserId == normalizedId) {
                                _uiState.value = _uiState.value.copy(recentActivity = recent)
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = NotificationsUiState(
                    isLoading = false,
                    loadError = true
                )
            }
        }
    }

    fun setReminders(enabled: Boolean) = saveSettings { it.copy(remindersEnabled = enabled) }
    fun setPoints(enabled: Boolean) = saveSettings { it.copy(pointsEnabled = enabled) }
    fun setCollectionPoints(enabled: Boolean) =
        saveSettings { it.copy(newCollectionPointsEnabled = enabled) }

    private fun saveSettings(transform: (NotificationsUiState) -> NotificationsUiState) {
        val id = currentUserId ?: return
        val previous = _uiState.value
        if (!previous.isReady || previous.isLoading || previous.isSaving) return

        val newState = transform(previous).copy(isSaving = true, saveError = false)
        _uiState.value = newState

        viewModelScope.launch {
            try {
                val rows = userDao.updateNotificationSettings(
                    userId = id,
                    remindersEnabled = newState.remindersEnabled,
                    pointNotifEnabled = newState.pointsEnabled,
                    newpointsNotifEnabled = newState.newCollectionPointsEnabled
                )
                if (rows != 1) throw IllegalStateException("User not found")
                _uiState.value = newState.copy(isSaving = false)
                RecyclingReminderScheduler.sync(context, id, newState.remindersEnabled)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Restore the previous values instead of showing changes that were not saved.
                _uiState.value = previous.copy(isSaving = false, saveError = true)
            }
        }
    }
}

class NotificationsViewModelFactory(context: Context) : ViewModelProvider.Factory {
    private val appContext = context.applicationContext

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NotificationsViewModel::class.java)) {
            val db = LoopitDatabase.getDatabase(appContext)
            return NotificationsViewModel(
                context = appContext,
                userDao = db.userDao(),
                recyclingRecordDao = db.recyclingRecordDao(),
                userBadgeDao = db.userBadgeDao()
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
