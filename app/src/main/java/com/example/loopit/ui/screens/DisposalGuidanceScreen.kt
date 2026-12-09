package com.example.loopit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.example.loopit.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.loopit.ui.viewmodel.DisposalUiState
import com.example.loopit.ui.viewmodel.DisposalViewModel
import com.example.loopit.ui.viewmodel.GuidanceStepUiModel

private val LoopitPrimary = Color(0xFF504DCC)
private val LoopitPrimarySoft = Color(0xFFEDECFA)
private val LoopitSurfaceCard = Color(0xFFF8F9FC)
private val LoopitTextPrimary = Color(0xFF1A1C24)
private val LoopitTextSecondary = Color(0xFF5E6375)

// Connect the guidance screen to the shared ViewModel
@Composable
fun DisposalGuidanceRoute(
    deviceIdentifier: String?,
    viewModel: DisposalViewModel,
    onBackClick: () -> Unit,
    onStartChecklistClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(deviceIdentifier, viewModel) {
        viewModel.loadDeviceGuidance(deviceIdentifier)
    }

    DisposalGuidanceScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onStartChecklistClick = onStartChecklistClick
    )
}

// Stateless disposal guidance UI
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisposalGuidanceScreen(
    uiState: DisposalUiState,
    onBackClick: () -> Unit = {},
    onStartChecklistClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.White,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.disposal_guidance_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = LoopitTextPrimary
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBackClick) {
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
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 16.dp,
                            vertical = 12.dp
                        )
                ) {
                    Button(
                        onClick = onStartChecklistClick,
                        enabled = !uiState.isLoading &&
                                uiState.guidanceSteps.isNotEmpty() &&
                                uiState.checklistItems.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LoopitPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.disposal_start_checklist),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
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

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {

                item {
                    DeviceBannerCard(
                        deviceName = uiState.deviceName,
                        pointValue = uiState.pointValue
                    )
                }

                if (!uiState.errorMessage.isNullOrBlank()) {

                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFFFF4E5)
                            )
                        ) {
                            Text(
                                text = uiState.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF8A4B00),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.disposal_safe_steps),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = LoopitTextPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(uiState.guidanceSteps) { step ->
                    GuidanceStepCard(step = step)
                }

                item {
                    Spacer(
                        modifier = Modifier.height(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceBannerCard(
    deviceName: String,
    pointValue: Int?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = LoopitPrimarySoft
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.disposal_selected_device),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = LoopitPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = deviceName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = LoopitTextPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (
                    pointValue != null && pointValue > 0
                ) {
                    stringResource(R.string.disposal_points_description, pointValue)
                } else {
                    stringResource(R.string.disposal_general_description)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = LoopitTextSecondary
            )
        }
    }
}

@Composable
private fun GuidanceStepCard(
    step: GuidanceStepUiModel
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = LoopitSurfaceCard
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        LoopitPrimary,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = step.badgeText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = LoopitTextPrimary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = step.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LoopitTextSecondary
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DisposalGuidanceScreenPreview() {
    DisposalGuidanceScreen(
        uiState = DisposalUiState(
            deviceName = "Smartphone",
            pointValue = 50,
            guidanceSteps = listOf(
                GuidanceStepUiModel(
                    title = "Back up & wipe personal data",
                    description = "Back up your photos and files, sign out of accounts, and perform a factory reset.",
                    badgeText = "1"
                ),
                GuidanceStepUiModel(
                    title = "Battery safety",
                    description = "Do not puncture, heat, or crush the battery.",
                    badgeText = "2"
                )
            ),
            checklistItems = listOf(
                com.example.loopit.ui.viewmodel.ChecklistItemUiModel(
                    id = 1,
                    title = "Back up personal data",
                    subtitle = "Save your personal files.",
                    isChecked = false
                )
            )
        )
    )
}
