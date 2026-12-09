
package com.example.loopit.ui.screens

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loopit.R
import com.example.loopit.ui.viewmodel.ForgotPasswordUiState
import com.example.loopit.ui.viewmodel.ForgotPasswordViewModel

private val ResetPurple = Color(0xFF514BCD)
private val ResetBackground = Color(0xFFF8F9FE)
private val ResetDark = Color(0xFF10172A)
private val ResetBorder = Color(0xFFE0E3ED)

// Connects the screen to its ViewModel
@Composable
fun ForgotPasswordRoute(
    onBackClick: () -> Unit,
    onSendResetLink: (String) -> Unit
) {
    val forgotPasswordViewModel: ForgotPasswordViewModel =
        viewModel()

    val uiState by forgotPasswordViewModel.uiState.collectAsState()

    ForgotPasswordScreen(
        uiState = uiState,
        onEmailChange = forgotPasswordViewModel::onEmailChange,
        onBackClick = onBackClick,
        onSendResetLink = {
            if (forgotPasswordViewModel.validateEmail()) {
                onSendResetLink(
                    forgotPasswordViewModel.uiState.value.email.trim()
                )
            }
        }
    )
}

// Stateless password reset UI
@Composable
fun ForgotPasswordScreen(
    uiState: ForgotPasswordUiState,
    onEmailChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onSendResetLink: () -> Unit
) {
    val backDescription = stringResource(R.string.auth_back)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ResetBackground)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "←",
                fontSize = 30.sp,
                color = ResetDark,
                modifier = Modifier
                    .clickable { onBackClick() }
                    .semantics {
                        contentDescription = backDescription
                    }
                    .padding(end = 20.dp)
            )

            Text(
                text = stringResource(
                    R.string.auth_reset_password
                ),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = ResetDark
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(
                R.string.auth_reset_description
            ),
            fontSize = 16.sp,
            color = Color(0xFF596176)
        )

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = stringResource(R.string.auth_email),
            fontSize = 15.sp,
            color = ResetDark
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = uiState.email,
            onValueChange = onEmailChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            placeholder = {
                Text(
                    text = stringResource(
                        R.string.auth_email_placeholder
                    ),
                    color = Color.Gray
                )
            },
            singleLine = true,
            isError = uiState.errorMessage != null,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = ResetPurple,
                unfocusedBorderColor = ResetBorder
            )
        )

        // Display validation errors
        uiState.errorMessage?.let { errorId ->
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(errorId),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onSendResetLink,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ResetPurple
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 4.dp
            )
        ) {
            Text(
                text = stringResource(
                    R.string.auth_send_reset_link
                ),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}
