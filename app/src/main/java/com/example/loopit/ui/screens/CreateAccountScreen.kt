
package com.example.loopit.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loopit.R
import com.example.loopit.ui.viewmodel.AuthUiState
import com.example.loopit.ui.viewmodel.AuthViewModel
import com.example.loopit.ui.viewmodel.AuthViewModelFactory

private val AccountPurple = Color(0xFF514BCD)
private val AccountBackground = Color(0xFFF8F9FE)
private val AccountDarkText = Color(0xFF10172A)
private val AccountBorder = Color(0xFFE0E3ED)

// Connects the account creation screen to the ViewModel
@Composable
fun CreateAccountRoute(
    onBackClick: () -> Unit,
    onLoginClick: () -> Unit,
    onCreateAccountSuccess: (String) -> Unit
) {
    val context = LocalContext.current

    val factory = remember(context) {
        AuthViewModelFactory(context)
    }

    val authViewModel: AuthViewModel = viewModel(
        factory = factory
    )

    val uiState by authViewModel.uiState.collectAsState()

    LaunchedEffect(uiState.userId) {
        uiState.userId?.let { userId ->
            onCreateAccountSuccess(userId)
        }
    }

    BackHandler(enabled = uiState.isLoading) {
        // Prevent leaving while account creation is in progress
    }

    CreateAccountScreen(
        uiState = uiState,
        onFullNameChange = authViewModel::onFullNameChange,
        onEmailChange = authViewModel::onEmailChange,
        onPasswordChange = authViewModel::onPasswordChange,
        onConfirmPasswordChange =
            authViewModel::onConfirmPasswordChange,
        onCreateAccountClick = authViewModel::register,
        onBackClick = {
            authViewModel.clearForm()
            onBackClick()
        },
        onLoginClick = {
            authViewModel.clearForm()
            onLoginClick()
        }
    )
}

// Stateless account creation UI
@Composable
fun CreateAccountScreen(
    uiState: AuthUiState,
    onFullNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onLoginClick: () -> Unit,
    onCreateAccountClick: () -> Unit
) {
    val backDescription = stringResource(R.string.auth_back)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AccountBackground)
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Back button
            IconButton(
                onClick = onBackClick,
                enabled = !uiState.isLoading,
                modifier = Modifier.semantics {
                    contentDescription = backDescription
                }
            ) {
                Text(
                    text = "←",
                    fontSize = 30.sp,
                    color = AccountDarkText
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Title
            Text(
                text = stringResource(
                    R.string.auth_create_account
                ),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = AccountDarkText
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(
                    R.string.auth_register_subtitle
                ),
                fontSize = 16.sp,
                color = Color(0xFF596176)
            )

            Spacer(modifier = Modifier.height(30.dp))

            // Full name
            Text(
                text = stringResource(R.string.auth_full_name),
                fontSize = 15.sp,
                color = AccountDarkText
            )

            Spacer(modifier = Modifier.height(8.dp))

            AccountInputField(
                value = uiState.fullName,
                onValueChange = onFullNameChange,
                placeholder = stringResource(
                    R.string.auth_full_name_placeholder
                ),
                enabled = !uiState.isLoading
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Email
            Text(
                text = stringResource(R.string.auth_email),
                fontSize = 15.sp,
                color = AccountDarkText
            )

            Spacer(modifier = Modifier.height(8.dp))

            AccountInputField(
                value = uiState.email,
                onValueChange = onEmailChange,
                placeholder = stringResource(
                    R.string.auth_email_placeholder
                ),
                keyboardType = KeyboardType.Email,
                enabled = !uiState.isLoading
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Password
            Text(
                text = stringResource(R.string.auth_password),
                fontSize = 15.sp,
                color = AccountDarkText
            )

            Spacer(modifier = Modifier.height(8.dp))

            AccountInputField(
                value = uiState.password,
                onValueChange = onPasswordChange,
                placeholder = stringResource(
                    R.string.auth_password_hint
                ),
                isPassword = true,
                enabled = !uiState.isLoading
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Confirm password
            Text(
                text = stringResource(
                    R.string.auth_confirm_password
                ),
                fontSize = 15.sp,
                color = AccountDarkText
            )

            Spacer(modifier = Modifier.height(8.dp))

            AccountInputField(
                value = uiState.confirmPassword,
                onValueChange = onConfirmPasswordChange,
                placeholder = stringResource(
                    R.string.auth_confirm_password_placeholder
                ),
                isPassword = true,
                enabled = !uiState.isLoading
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Display validation and registration errors
            uiState.errorMessage?.let { errorId ->
                Text(
                    text = stringResource(errorId),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Create Account button
            Button(
                onClick = onCreateAccountClick,
                enabled = !uiState.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccountPurple
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 4.dp
                )
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = AccountPurple,
                        strokeWidth = 2.dp
                    )

                    Spacer(modifier = Modifier.width(8.dp))
                }

                Text(
                    text = stringResource(
                        if (uiState.isLoading) {
                            R.string.auth_creating_account
                        } else {
                            R.string.auth_create_account
                        }
                    ),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (uiState.isLoading) {
                        AccountPurple
                    } else {
                        Color.White
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        // Bottom Login link
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    R.string.auth_existing_account
                ),
                fontSize = 14.sp,
                color = Color(0xFF596176)
            )

            Spacer(modifier = Modifier.width(4.dp))

            Text(
                text = stringResource(R.string.auth_login),
                fontSize = 14.sp,
                color = AccountPurple,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(
                    enabled = !uiState.isLoading,
                    onClick = onLoginClick
                )
            )
        }
    }
}

@Composable
private fun AccountInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    enabled: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        placeholder = {
            Text(
                text = placeholder,
                color = Color.Gray
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
        singleLine = true,
        visualTransformation = if (isPassword) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isPassword) {
                KeyboardType.Password
            } else {
                keyboardType
            }
        ),
        shape = RoundedCornerShape(22.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = AccountPurple,
            unfocusedBorderColor = AccountBorder,
            focusedTextColor = AccountDarkText,
            unfocusedTextColor = AccountDarkText
        )
    )
}
