package com.example.loopit.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loopit.R
import com.example.loopit.ui.viewmodel.EditProfileUiState
import com.example.loopit.ui.viewmodel.EditProfileViewModel
import com.example.loopit.ui.viewmodel.EditProfileViewModelFactory

private val LoopitPrimary = Color(0xFF504DCC)
private val LoopitPrimarySoft = Color(0xFFEDECFA)
private val LoopitTextPrimary = Color(0xFF1A1C24)
private val LoopitTextSecondary = Color(0xFF5E6375)

// Connects the screen to its ViewModel
@Composable
fun EditProfileRoute(
    userId: String?,
    onBackClick: () -> Unit,
    onSaveSuccess: () -> Unit
) {
    val context = LocalContext.current

    val factory = remember(context) {
        EditProfileViewModelFactory(context)
    }

    val editProfileViewModel: EditProfileViewModel =
        viewModel(factory = factory)

    val uiState by
    editProfileViewModel.uiState.collectAsState()

    LaunchedEffect(userId) {
        editProfileViewModel.loadUserProfile(userId)
    }

    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) {
            editProfileViewModel.consumeSaveSuccess()
            onSaveSuccess()
        }
    }

    BackHandler(enabled = uiState.isSaving) {
        // Prevent leaving while saving profile changes
    }

    EditProfileScreen(
        uiState = uiState,
        onFullNameChange =
            editProfileViewModel::onFullNameChange,
        onEmailChange =
            editProfileViewModel::onEmailChange,
        onSaveClick =
            editProfileViewModel::saveProfile,
        onCancelClick = onBackClick,
        onBackClick = onBackClick
    )
}

// Stateless profile editing UI
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    uiState: EditProfileUiState,
    onFullNameChange: (String) -> Unit = {},
    onEmailChange: (String) -> Unit = {},
    onSaveClick: () -> Unit = {},
    onCancelClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val canEdit = uiState.isProfileLoaded &&
            !uiState.isLoading &&
            !uiState.isSaving

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.White,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.edit_profile_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = LoopitTextPrimary
                    )
                },
                navigationIcon = {
                    TextButton(
                        onClick = onBackClick,
                        enabled = !uiState.isSaving
                    ) {
                        Text(
                            text = stringResource(R.string.dalia_back),
                            color = LoopitPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        }
    ) { innerPadding ->

        if (uiState.isLoading) {

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = LoopitPrimary
                )
            }

        } else {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = 20.dp,
                        vertical = 16.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                // Profile avatar
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .background(
                            LoopitPrimarySoft,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = uiState.initials,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = LoopitPrimary
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Full name
                OutlinedTextField(
                    value = uiState.fullName,
                    onValueChange = onFullNameChange,
                    enabled = canEdit,
                    label = {
                        Text(stringResource(R.string.edit_profile_full_name))
                    },
                    singleLine = true,
                    isError = uiState.fullNameError != null,
                    supportingText = {
                        uiState.fullNameError?.let { error ->
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Email
                OutlinedTextField(
                    value = uiState.email,
                    onValueChange = onEmailChange,
                    enabled = canEdit,
                    label = {
                        Text(stringResource(R.string.edit_profile_email))
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    ),
                    singleLine = true,
                    isError = uiState.emailError != null,
                    supportingText = {
                        uiState.emailError?.let { error ->
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Status message
                if (!uiState.statusMessage.isNullOrBlank()) {

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = uiState.statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.saveSuccess) {
                            LoopitPrimary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Spacer(modifier = Modifier.height(24.dp))

                // Cancel and Save buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {

                    OutlinedButton(
                        onClick = onCancelClick,
                        enabled = !uiState.isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dalia_cancel),
                            color = LoopitTextSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = onSaveClick,
                        enabled = canEdit,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LoopitPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        if (uiState.isSaving) {

                            CircularProgressIndicator(
                                color = LoopitPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )

                        } else {

                            Text(
                                text = stringResource(R.string.dalia_save),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EditProfileScreenPreview() {
    EditProfileScreen(
        uiState = EditProfileUiState(
            fullName = "Test User",
            email = "test@example.com",
            isProfileLoaded = true
        )
    )
}
