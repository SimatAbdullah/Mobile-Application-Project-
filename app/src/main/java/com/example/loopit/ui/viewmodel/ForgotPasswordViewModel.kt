
package com.example.loopit.ui.viewmodel

import android.util.Patterns
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import com.example.loopit.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ForgotPasswordUiState(
    val email: String = "",
    @StringRes val errorMessage: Int? = null
)

class ForgotPasswordViewModel : ViewModel() {

    private val _uiState =
        MutableStateFlow(ForgotPasswordUiState())

    val uiState = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(
                email = value,
                errorMessage = null
            )
        }
    }

    fun validateEmail(): Boolean {
        val email = _uiState.value.email.trim()

        val error = when {
            email.isBlank() ->
                R.string.auth_error_empty_email

            !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                R.string.auth_error_invalid_email

            else -> null
        }

        _uiState.update {
            it.copy(errorMessage = error)
        }

        return error == null
    }
}
