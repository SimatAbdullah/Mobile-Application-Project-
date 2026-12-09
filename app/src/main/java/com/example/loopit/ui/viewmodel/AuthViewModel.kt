package com.example.loopit.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.loopit.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val currentUserId: String? = null,
    val currentUserName: String? = null,
    val isSuccess: Boolean = false
)

class AuthViewModel(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState = _uiState.asStateFlow()

    // Create account
    fun createAccount(
        fullName: String,
        email: String,
        password: String
    ) {
        viewModelScope.launch {

            _uiState.value = AuthUiState(isLoading = true)

            val result = userRepository.createAccount(
                fullName,
                email,
                password
            )

            result.fold(
                onSuccess = { user ->
                    _uiState.value = AuthUiState(
                        currentUserId = user.id,
                        currentUserName = user.fullName,
                        isSuccess = true
                    )
                },
                onFailure = { error ->
                    _uiState.value = AuthUiState(
                        errorMessage = error.message
                            ?: "Account creation failed."
                    )
                }
            )
        }
    }

    // Login
    fun login(
        email: String,
        password: String
    ) {
        viewModelScope.launch {

            _uiState.value = AuthUiState(isLoading = true)

            val result = userRepository.login(
                email,
                password
            )

            result.fold(
                onSuccess = { user ->
                    _uiState.value = AuthUiState(
                        currentUserId = user.id,
                        currentUserName = user.fullName,
                        isSuccess = true
                    )
                },
                onFailure = { error ->
                    _uiState.value = AuthUiState(
                        errorMessage = error.message
                            ?: "Login failed."
                    )
                }
            )
        }
    }

    fun resetState() {
        _uiState.value = AuthUiState()
    }
}