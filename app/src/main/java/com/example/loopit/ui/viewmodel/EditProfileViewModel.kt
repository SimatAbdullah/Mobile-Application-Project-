package com.example.loopit.ui.viewmodel

import android.content.Context
import android.content.res.Resources
import android.util.Patterns
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loopit.R
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.repository.DuplicateEmailException
import com.example.loopit.data.repository.UserRepositoryImpl
import com.example.loopit.domain.repository.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

@Immutable
data class EditProfileUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val userId: String? = null,
    val fullName: String = "",
    val email: String = "",
    val fullNameError: String? = null,
    val emailError: String? = null,
    val statusMessage: String? = null,
    val saveSuccess: Boolean = false,
    val isProfileLoaded: Boolean = false
) {
    val initials: String
        get() {
            val parts = fullName.trim()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }

            return when {
                parts.isEmpty() -> "LP"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
            }
        }
}

class EditProfileViewModel(
    private val repository: UserRepository,
    private val resources: Resources
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    // Load the authenticated user's profile
    fun loadUserProfile(userId: String?) {
        if (_uiState.value.isSaving) return

        loadJob?.cancel()
        val cleanUserId = userId?.trim().orEmpty()

        if (cleanUserId.isBlank()) {
            _uiState.value = EditProfileUiState(
                statusMessage = resources.getString(R.string.edit_profile_login_required)
            )
            return
        }

        _uiState.value = EditProfileUiState(
            isLoading = true,
            userId = cleanUserId
        )

        loadJob = viewModelScope.launch {
            try {
                val user = repository.getUserById(cleanUserId)

                if (user != null) {
                    _uiState.value = EditProfileUiState(
                        userId = user.id,
                        fullName = user.fullName,
                        email = user.email,
                        isProfileLoaded = true
                    )
                } else {
                    _uiState.value = EditProfileUiState(
                        statusMessage = resources.getString(R.string.edit_profile_user_not_found)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = EditProfileUiState(
                    statusMessage = resources.getString(R.string.edit_profile_load_error)
                )
            }
        }
    }

    fun onFullNameChange(newName: String) {
        _uiState.update {
            if (it.isLoading || it.isSaving || !it.isProfileLoaded) {
                it
            } else {
                it.copy(
                    fullName = newName,
                    fullNameError = null,
                    statusMessage = null,
                    saveSuccess = false
                )
            }
        }
    }

    fun onEmailChange(newEmail: String) {
        _uiState.update {
            if (it.isLoading || it.isSaving || !it.isProfileLoaded) {
                it
            } else {
                it.copy(
                    email = newEmail,
                    emailError = null,
                    statusMessage = null,
                    saveSuccess = false
                )
            }
        }
    }

    // Update only the existing authenticated user
    fun saveProfile() {
        val state = _uiState.value
        if (state.isLoading || state.isSaving) return

        val userId = state.userId
        if (userId.isNullOrBlank() || !state.isProfileLoaded) {
            _uiState.update {
                it.copy(
                    statusMessage = resources.getString(R.string.edit_profile_user_not_found)
                )
            }
            return
        }

        val trimmedName = state.fullName.trim()
        val normalizedEmail = state.email.trim().lowercase(Locale.ROOT)

        val nameError = if (trimmedName.length < 2) {
            resources.getString(R.string.edit_profile_invalid_name)
        } else {
            null
        }

        val emailError = if (!Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches()) {
            resources.getString(R.string.edit_profile_invalid_email)
        } else {
            null
        }

        if (nameError != null || emailError != null) {
            _uiState.update {
                it.copy(
                    fullNameError = nameError,
                    emailError = emailError,
                    saveSuccess = false
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isSaving = true,
                fullNameError = null,
                emailError = null,
                statusMessage = null,
                saveSuccess = false
            )
        }

        viewModelScope.launch {
            try {
                val updated = repository.updateProfile(
                    userId = userId,
                    fullName = trimmedName,
                    email = normalizedEmail
                )

                if (updated) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            fullName = trimmedName,
                            email = normalizedEmail,
                            statusMessage = resources.getString(R.string.edit_profile_save_success),
                            saveSuccess = true
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            isProfileLoaded = false,
                            statusMessage = resources.getString(R.string.edit_profile_user_not_found),
                            saveSuccess = false
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: DuplicateEmailException) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        emailError = resources.getString(R.string.auth_error_duplicate_email),
                        saveSuccess = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        statusMessage = resources.getString(R.string.edit_profile_save_error),
                        saveSuccess = false
                    )
                }
            }
        }
    }

    fun consumeSaveSuccess() {
        _uiState.update { it.copy(saveSuccess = false) }
    }
}

class EditProfileViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EditProfileViewModel::class.java)) {
            val appContext = context.applicationContext
            val database = LoopitDatabase.getDatabase(appContext)
            val repository = UserRepositoryImpl(database.userDao())

            return EditProfileViewModel(
                repository = repository,
                resources = appContext.resources
            ) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
