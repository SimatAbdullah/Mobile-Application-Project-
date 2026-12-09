
package com.example.loopit.ui.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopit.R
import com.example.loopit.data.repository.DuplicateEmailException
import com.example.loopit.domain.repository.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())

    val uiState: StateFlow<AuthUiState> =
        _uiState.asStateFlow()

    fun onFullNameChange(value: String) {
        _uiState.update {
            it.copy(fullName = value, errorMessage = null)
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(email = value, errorMessage = null)
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(password = value, errorMessage = null)
        }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                confirmPassword = value,
                errorMessage = null
            )
        }
    }

    fun register() {
        val state = _uiState.value

        if (state.isLoading || state.userId != null) return

        val error = when {
            state.fullName.isBlank() ||
                    state.email.isBlank() ||
                    state.password.isBlank() ||
                    state.confirmPassword.isBlank() ->
                R.string.auth_error_empty_fields

            !Patterns.EMAIL_ADDRESS
                .matcher(state.email.trim())
                .matches() ->
                R.string.auth_error_invalid_email

            state.password.length < 8 ->
                R.string.auth_error_short_password

            state.password != state.confirmPassword ->
                R.string.auth_error_password_mismatch

            else -> null
        }

        if (error != null) {
            _uiState.update {
                it.copy(errorMessage = error)
            }
            return
        }

        _uiState.update {
            it.copy(isLoading = true, errorMessage = null)
        }

        viewModelScope.launch {
            try {
                val userId = repository.register(
                    fullName = state.fullName,
                    email = state.email,
                    password = state.password
                )

                _uiState.value = AuthUiState(
                    userId = userId
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: DuplicateEmailException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage =
                            R.string.auth_error_duplicate_email
                    )
                }

            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage =
                            R.string.auth_error_create_account
                    )
                }
            }
        }
    }

    fun login() {
        val state = _uiState.value

        if (state.isLoading || state.userId != null) return

        val error = when {
            state.email.isBlank() ||
                    state.password.isBlank() ->
                R.string.auth_error_empty_credentials

            !Patterns.EMAIL_ADDRESS
                .matcher(state.email.trim())
                .matches() ->
                R.string.auth_error_invalid_email

            else -> null
        }

        if (error != null) {
            _uiState.update {
                it.copy(errorMessage = error)
            }
            return
        }

        _uiState.update {
            it.copy(isLoading = true, errorMessage = null)
        }

        viewModelScope.launch {
            try {
                val userId = repository.login(
                    email = state.email,
                    password = state.password
                )

                if (userId != null) {
                    _uiState.value = AuthUiState(
                        userId = userId
                    )
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage =
                                R.string.auth_error_invalid_credentials
                        )
                    }
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage =
                            R.string.auth_error_login
                    )
                }
            }
        }
    }

    fun clearForm() {
        _uiState.update {
            if (it.isLoading) it
            else AuthUiState(userId = it.userId)
        }
    }
}
