package com.example.loopit.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loopit.R
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.repository.UserRepositoryImpl
import com.example.loopit.data.repository.RewardsRepositoryImpl
import com.example.loopit.domain.repository.UserRepository
import com.example.loopit.domain.repository.RewardsRepository
import com.example.loopit.ui.screens.ProfileUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val userRepository: UserRepository,
    private val rewardsRepository: RewardsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileUiState(isLoading = true)
    )

    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var loadedUserId: String? = null

    fun load(userId: String?) {

        loadJob?.cancel()

        if (userId.isNullOrBlank()) {
            loadedUserId = null

            _uiState.value = ProfileUiState(
                errorMessage = R.string.reem_profile_login_required
            )

            return
        }

        if (loadedUserId != userId) {
            _uiState.value = ProfileUiState(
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

                val user = userRepository.getUserById(userId)
                    ?: throw IllegalStateException()

                val rewards = rewardsRepository.getRewards(userId)

                _uiState.value = ProfileUiState(
                    fullName = user.fullName,
                    email = user.email,
                    recycledDevicesCount = rewards.recycledDevicesCount,
                    pointsCount = rewards.totalPoints,
                    isLoading = false,
                    errorMessage = null
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = R.string.reem_profile_load_error
                )
            }
        }
    }

    fun cancelLoad() {
        loadJob?.cancel()
        loadJob = null
    }
}

class ProfileViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        if (
            modelClass.isAssignableFrom(
                ProfileViewModel::class.java
            )
        ) {

            val db = LoopitDatabase.getDatabase(
                context.applicationContext
            )

            return ProfileViewModel(
                userRepository = UserRepositoryImpl(db.userDao()),
                rewardsRepository = RewardsRepositoryImpl(db)
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}