
package com.example.loopit.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loopit.R
import com.example.loopit.ui.viewmodel.AuthUiState
import com.example.loopit.ui.viewmodel.AuthViewModel
import com.example.loopit.ui.viewmodel.AuthViewModelFactory

private val LoopitPurple = Color(0xFF514BCD)
private val LoopitBackground = Color(0xFFF8F9FE)
private val LoopitDarkText = Color(0xFF10172A)
private val LoopitBorder = Color(0xFFE0E3ED)

// Connects the login screen to the ViewModel
@Composable
fun LoginRoute(
    onLoginSuccess: (String) -> Unit,
    onForgotPasswordClick: () -> Unit,
    onCreateAccountClick: () -> Unit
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
            onLoginSuccess(userId)
        }
    }

    LoginScreen(
        uiState = uiState,
        onEmailChange = authViewModel::onEmailChange,
        onPasswordChange = authViewModel::onPasswordChange,
        onLoginClick = authViewModel::login,
        onForgotPasswordClick = {
            authViewModel.clearForm()
            onForgotPasswordClick()
        },
        onCreateAccountClick = {
            authViewModel.clearForm()
            onCreateAccountClick()
        }
    )
}

// Stateless login UI
@Composable
fun LoginScreen(
    uiState: AuthUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLoginClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onCreateAccountClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LoopitBackground)
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
    ) {
        // Main scrollable content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Original Loopit logo
            Image(
                painter = painterResource(
                    id = R.drawable.loopit_logo
                ),
                contentDescription = stringResource(
                    R.string.auth_logo_description
                ),
                modifier = Modifier.size(165.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.auth_tagline),
                fontSize = 15.sp,
                color = Color(0xFF596176),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Email label
            Text(
                text = stringResource(R.string.auth_email),
                fontSize = 15.sp,
                color = LoopitDarkText,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Email input
            OutlinedTextField(
                value = uiState.email,
                onValueChange = onEmailChange,
                enabled = !uiState.isLoading,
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
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email
                ),
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = LoopitPurple,
                    unfocusedBorderColor = LoopitBorder,
                    focusedTextColor = LoopitDarkText,
                    unfocusedTextColor = LoopitDarkText
                )
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Password label
            Text(
                text = stringResource(R.string.auth_password),
                fontSize = 15.sp,
                color = LoopitDarkText,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Password input
            OutlinedTextField(
                value = uiState.password,
                onValueChange = onPasswordChange,
                enabled = !uiState.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                placeholder = {
                    Text(
                        text = stringResource(
                            R.string.auth_password_placeholder
                        ),
                        color = Color.Gray
                    )
                },
                visualTransformation =
                    PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password
                ),
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = LoopitPurple,
                    unfocusedBorderColor = LoopitBorder,
                    focusedTextColor = LoopitDarkText,
                    unfocusedTextColor = LoopitDarkText
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Forgot Password link
            Text(
                text = stringResource(
                    R.string.auth_forgot_password
                ),
                fontSize = 14.sp,
                color = LoopitPurple,
                modifier = Modifier
                    .align(Alignment.Start)
                    .clickable(
                        enabled = !uiState.isLoading,
                        onClick = onForgotPasswordClick
                    )
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Display validation or authentication errors
            uiState.errorMessage?.let { errorId ->
                Text(
                    text = stringResource(errorId),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
            }

            // Login button
            Button(
                onClick = onLoginClick,
                enabled = !uiState.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LoopitPurple
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 4.dp
                )
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = LoopitPurple,
                        strokeWidth = 2.dp
                    )

                    Spacer(modifier = Modifier.width(8.dp))
                }

                Text(
                    text = stringResource(
                        if (uiState.isLoading) {
                            R.string.auth_logging_in
                        } else {
                            R.string.auth_login
                        }
                    ),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (uiState.isLoading) {
                        LoopitPurple
                    } else {
                        Color.White
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        // Create Account fixed at bottom
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.auth_new_user),
                fontSize = 14.sp,
                color = Color(0xFF596176)
            )

            Spacer(modifier = Modifier.width(4.dp))

            Text(
                text = stringResource(
                    R.string.auth_create_account
                ),
                fontSize = 14.sp,
                color = LoopitPurple,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(
                    enabled = !uiState.isLoading,
                    onClick = onCreateAccountClick
                )
            )
        }
    }
}
