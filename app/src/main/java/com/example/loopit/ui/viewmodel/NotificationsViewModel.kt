package com.example.loopit.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.repository.NotificationRecentEvent
import com.example.loopit.data.repository.NotificationsRepository
import com.example.loopit.ui.notifications.RecyclingReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class RecentActivity(open val occurredAt: Long) {
    data class Recycled(
        val deviceName: String,
        val pointsEarned: Int,
        override val occurredAt: Long
    ) : RecentActivity(occurredAt)

    data class Badge(val badgeTitle: String, override val occurredAt: Long) : RecentActivity(occurredAt)
}

data class NotificationsUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isReady: Boolean = false,
    val remindersEnabled: Boolean = true,
    val pointsEnabled: Boolean = true,
    val newCollectionPointsEnabled: Boolean = false,
    val loadError: Boolean = false,
    val saveError: Boolean = false,
    val reminderError: Boolean = false,
    val recentLoading: Boolean = true,
    val recentError: Boolean = false,
    val recentActivity: List<RecentActivity> = emptyList()
)

class NotificationsViewModel(
    private val context: Context,
    private val repository: NotificationsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    private var currentUserId: String? = null
    private var sessionVersion = 0L
    private var loadJob: Job? = null
    private var recentJob: Job? = null
    private var saveJob: Job? = null

    fun loadPreferences(userId: String?) {
        val id = userId?.trim().orEmpty()
        if (currentUserId == id && _uiState.value.isReady) return
        loadJob?.cancel()
        recentJob?.cancel()
        saveJob?.cancel()
        sessionVersion += 1
        val version = sessionVersion
        currentUserId = id
        _uiState.value = NotificationsUiState()

        if (id.isBlank()) {
            _uiState.value = NotificationsUiState(isLoading = false, loadError = true, recentLoading = false)
            return
        }

        loadJob = viewModelScope.launch {
            try {
                val user = repository.user(id)
                if (!isCurrent(id, version)) return@launch
                if (user == null) {
                    _uiState.value = NotificationsUiState(isLoading = false, loadError = true, recentLoading = false)
                    return@launch
                }
                _uiState.value = NotificationsUiState(
                    isLoading = false,
                    isReady = true,
                    remindersEnabled = user.remindersEnabled,
                    pointsEnabled = user.pointNotifEnabled,
                    newCollectionPointsEnabled = user.newpointsNotifEnabled
                )
                startRecent(id, version)
                syncReminders(id, version, user.remindersEnabled)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (isCurrent(id, version)) {
                    _uiState.value = NotificationsUiState(isLoading = false, loadError = true, recentLoading = false)
                }
            }
        }
    }

    private fun isCurrent(userId: String, version: Long) =
        currentUserId == userId && sessionVersion == version

    private fun startRecent(id: String, version: Long) {
        recentJob?.cancel()
        _uiState.update { it.copy(recentLoading = true, recentError = false) }
        recentJob = viewModelScope.launch {
            try {
                repository.observeRecent(id).collect { events ->
                    if (!isCurrent(id, version)) return@collect
                    val mapped = events.map { event ->
                        when (event) {
                            is NotificationRecentEvent.Recycling -> RecentActivity.Recycled(
                                event.deviceName, event.pointsEarned, event.occurredAt
                            )
                            is NotificationRecentEvent.Badge -> RecentActivity.Badge(
                                event.title, event.occurredAt
                            )
                        }
                    }
                    _uiState.update { it.copy(recentActivity = mapped, recentLoading = false, recentError = false) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (isCurrent(id, version)) {
                    _uiState.update { it.copy(recentLoading = false, recentError = true) }
                }
            }
        }
    }

    fun retryLoad() {
        val id = currentUserId ?: return
        if (!_uiState.value.isReady) loadPreferences(id)
    }

    fun retryRecent() {
        val id = currentUserId ?: return
        if (_uiState.value.isReady) startRecent(id, sessionVersion)
    }

    fun setReminders(enabled: Boolean) = saveSettings { it.copy(remindersEnabled = enabled) }
    fun setPoints(enabled: Boolean) = saveSettings { it.copy(pointsEnabled = enabled) }
    fun setCollectionPoints(enabled: Boolean) =
        saveSettings { it.copy(newCollectionPointsEnabled = enabled) }

    private fun saveSettings(transform: (NotificationsUiState) -> NotificationsUiState) {
        val id = currentUserId ?: return
        val version = sessionVersion
        val before = _uiState.value
        if (!before.isReady || before.isLoading || before.isSaving) return
        val next = transform(before)
        _uiState.update {
            it.copy(
                remindersEnabled = next.remindersEnabled,
                pointsEnabled = next.pointsEnabled,
                newCollectionPointsEnabled = next.newCollectionPointsEnabled,
                isSaving = true,
                saveError = false,
                reminderError = false
            )
        }

        saveJob = viewModelScope.launch {
            try {
                val saved = repository.updateSettings(
                    id, next.remindersEnabled, next.pointsEnabled, next.newCollectionPointsEnabled
                )
                if (!saved) error("Account not found")
                if (!isCurrent(id, version)) return@launch
                // Update only the save flag so a concurrent Recent emission is preserved.
                _uiState.update { it.copy(isSaving = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (isCurrent(id, version)) {
                    _uiState.update {
                        it.copy(
                            remindersEnabled = before.remindersEnabled,
                            pointsEnabled = before.pointsEnabled,
                            newCollectionPointsEnabled = before.newCollectionPointsEnabled,
                            isSaving = false,
                            saveError = true
                        )
                    }
                }
                return@launch
            }
            // WorkManager failure must never roll back already-saved Room settings.
            syncReminders(id, version, next.remindersEnabled)
        }
    }

    private fun syncReminders(id: String, version: Long, enabled: Boolean) {
        if (!isCurrent(id, version)) return
        try {
            RecyclingReminderScheduler.sync(context, id, enabled)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            if (isCurrent(id, version)) _uiState.update { it.copy(reminderError = true) }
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
                repository = NotificationsRepository(
                    db.userDao(), db.recyclingRecordDao(), db.userBadgeDao()
                )
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
