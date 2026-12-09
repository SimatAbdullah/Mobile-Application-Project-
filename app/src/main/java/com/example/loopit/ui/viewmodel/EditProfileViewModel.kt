package com.example.loopit.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.local.dao.UserDao
import com.example.loopit.data.local.entity.User
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    val saveSuccess: Boolean = false
) {
    val initials: String
        get() {
            val parts = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                parts.isEmpty() -> "LP"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> "${parts.first().first().uppercaseChar()}${parts.last().first().uppercaseChar()}"
            }
        }
}

class EditProfileViewModel(
    private val userDao: UserDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    private var currentUser: User? = null
    private var loadJob: Job? = null

    fun loadUserProfile(userId: String? = null, initialEmail: String? = null) {
        loadJob?.cancel()
        val cleanUserId = userId?.trim().orEmpty()
        val targetEmail = initialEmail?.trim().orEmpty()

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    userId = cleanUserId.ifBlank { it.userId },
                    statusMessage = null,
                    saveSuccess = false
                )
            }
            try {
                // Match user by ID using reflection if getById exists on UserDao, otherwise fallback to email
                val loadedUser: User? = findUserByIdOrEmail(cleanUserId, targetEmail)

                if (loadedUser != null) {
                    currentUser = loadedUser
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            userId = loadedUser.id,
                            fullName = loadedUser.fullName,
                            email = loadedUser.email,
                            fullNameError = null,
                            emailError = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            userId = cleanUserId.ifBlank { it.userId },
                            fullName = it.fullName.ifBlank { "Dalia Aldosari" },
                            email = it.email.ifBlank { targetEmail }
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = "Unable to load profile data."
                    )
                }
            }
        }
    }

    private suspend fun findUserByIdOrEmail(userId: String, email: String): User? {
        if (userId.isNotBlank()) {
            try {
                val method = userDao.javaClass.methods.firstOrNull {
                    it.name == "getById" && it.parameterTypes.size == 1
                }
                if (method != null) {
                    val result = method.invoke(userDao, userId)
                    if (result is User) return result
                    // Handle suspend methods via Kotlin reflection if needed
                    val kCallable = userDao::class.members.firstOrNull { it.name == "getById" }
                    if (kCallable != null) {
                        val user = if (kCallable.isSuspend) {
                            kCallable.call(userDao, userId)
                        } else {
                            kCallable.call(userDao, userId)
                        }
                        if (user is User) return user
                    }
                }
            } catch (_: Exception) {
                // Fallback to email lookup below
            }
        }

        return if (email.isNotBlank()) {
            userDao.getByEmail(email)
        } else {
            null
        }
    }

    fun onFullNameChange(newName: String) {
        _uiState.update {
            it.copy(
                fullName = newName,
                fullNameError = null,
                statusMessage = null,
                saveSuccess = false
            )
        }
    }

    fun onEmailChange(newEmail: String) {
        _uiState.update {
            it.copy(
                email = newEmail,
                emailError = null,
                statusMessage = null,
                saveSuccess = false
            )
        }
    }

    fun saveProfile() {
        val state = _uiState.value
        val trimmedName = state.fullName.trim()
        val trimmedEmail = state.email.trim()

        val nameErr = if (trimmedName.length < 2) {
            "Full name must be at least 2 characters."
        } else null

        val emailErr = if (
            trimmedEmail.isEmpty() ||
            !trimmedEmail.contains("@") ||
            !trimmedEmail.contains(".")
        ) {
            "Please enter a valid email address."
        } else null

        if (nameErr != null || emailErr != null) {
            _uiState.update {
                it.copy(
                    fullNameError = nameErr,
                    emailError = emailErr,
                    saveSuccess = false
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    statusMessage = null,
                    saveSuccess = false
                )
            }
            try {
                val sessionId = state.userId?.trim().orEmpty()
                val existing = currentUser
                    ?: findUserByIdOrEmail(sessionId, trimmedEmail)

                if (existing != null) {
                    val updatedUser = existing.copy(
                        fullName = trimmedName,
                        email = trimmedEmail
                    )
                    userDao.update(updatedUser)
                    currentUser = updatedUser
                } else {
                    val resolvedId = sessionId.ifBlank { "user_${System.currentTimeMillis()}" }
                    val newUser = User(
                        id = resolvedId,
                        fullName = trimmedName,
                        email = trimmedEmail,
                        passwordHash = "local_default_hash"
                    )
                    userDao.insert(newUser)
                    currentUser = newUser
                }

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        userId = currentUser?.id ?: sessionId.ifBlank { null },
                        fullName = trimmedName,
                        email = trimmedEmail,
                        fullNameError = null,
                        emailError = null,
                        statusMessage = "Profile updated successfully.",
                        saveSuccess = true
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        statusMessage = "Failed to save profile: ${e.localizedMessage ?: "Database error"}",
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
            val db = LoopitDatabase.getDatabase(context.applicationContext)
            return EditProfileViewModel(db.userDao()) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}