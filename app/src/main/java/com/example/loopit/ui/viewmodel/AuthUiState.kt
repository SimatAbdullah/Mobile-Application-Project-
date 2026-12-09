
package com.example.loopit.ui.viewmodel

import androidx.annotation.StringRes

data class AuthUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    @StringRes val errorMessage: Int? = null,
    val userId: String? = null
)
