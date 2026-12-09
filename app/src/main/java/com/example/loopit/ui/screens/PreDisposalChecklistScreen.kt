package com.example.loopit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.loopit.R
import com.example.loopit.ui.viewmodel.ChecklistItemUiModel
import com.example.loopit.ui.viewmodel.DisposalUiState
import com.example.loopit.ui.viewmodel.DisposalViewModel

private val LoopitPrimary = Color(0xFF504DCC)
private val LoopitPrimarySoft = Color(0xFFEDECFA)
private val LoopitSurfaceCard = Color(0xFFF8F9FC)
private val LoopitTextPrimary = Color(0xFF1A1C24)
private val LoopitTextSecondary = Color(0xFF5E6375)

// Connect the checklist to the shared DisposalViewModel
@Composable
fun PreDisposalChecklistRoute(
    viewModel: DisposalViewModel,
    onBackClick: () -> Unit,
    onContinueClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    PreDisposalChecklistScreen(
        uiState = uiState,
        onToggleItem = viewModel::toggleChecklistItem,
        onBackClick = onBackClick,
        onContinueClick = onContinueClick
    )
}

// Stateless checklist UI
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreDisposalChecklistScreen(
    uiState: DisposalUiState,
    onToggleItem: (Int) -> Unit = {},
    onBackClick: () -> Unit = {},
    onContinueClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val progressPercent =
        (uiState.progressFraction * 100).toInt()

    val canContinue =
        !uiState.isLoading &&
                uiState.totalCount > 0 &&
                uiState.isAllChecklistCompleted

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.White,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.checklist_title),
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

                    if (
                        !uiState.isLoading &&
                        !canContinue &&
                        uiState.totalCount > 0
                    ) {
                        Text(
                            text = stringResource(R.string.checklist_complete_instruction, uiState.totalCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = LoopitTextSecondary,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    Button(
                        onClick = onContinueClick,
                        enabled = canContinue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LoopitPrimary,
                            contentColor = Color.White,
                            disabledContainerColor = LoopitPrimarySoft,
                            disabledContentColor = LoopitTextSecondary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.checklist_continue),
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

        } else if (uiState.checklistItems.isEmpty()) {

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.checklist_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LoopitTextSecondary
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
                    ChecklistProgressCard(
                        deviceName = uiState.deviceName,
                        checkedCount = uiState.checkedCount,
                        totalCount = uiState.totalCount,
                        progressFraction = uiState.progressFraction,
                        progressPercent = progressPercent
                    )
                }

                items(
                    items = uiState.checklistItems,
                    key = { it.id }
                ) { item ->

                    ChecklistRowCard(
                        item = item,
                        onToggle = {
                            onToggleItem(item.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChecklistProgressCard(
    deviceName: String,
    checkedCount: Int,
    totalCount: Int,
    progressFraction: Float,
    progressPercent: Int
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween,
                verticalAlignment =
                    Alignment.CenterVertically
            ) {
                Text(
                    text = deviceName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = LoopitTextPrimary,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = stringResource(
                        R.string.checklist_progress,
                        progressPercent,
                        checkedCount,
                        totalCount
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = LoopitPrimary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = {
                    progressFraction.coerceIn(0f, 1f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = LoopitPrimary,
                trackColor = Color.White
            )
        }
    }
}

@Composable
private fun ChecklistRowCard(
    item: ChecklistItemUiModel,
    onToggle: () -> Unit
) {
    val cardBg = if (item.isChecked) {
        LoopitPrimarySoft.copy(alpha = 0.55f)
    } else {
        LoopitSurfaceCard
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .toggleable(
                value = item.isChecked,
                role = Role.Checkbox,
                onValueChange = { onToggle() }
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardBg
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.isChecked,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = LoopitPrimary,
                    checkmarkColor = Color.White
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = LoopitTextPrimary
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LoopitTextSecondary
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PreDisposalChecklistScreenPreview() {
    PreDisposalChecklistScreen(
        uiState = DisposalUiState(
            deviceName = "Smartphone",
            checklistItems = listOf(
                ChecklistItemUiModel(
                    id = 1,
                    title = "Data backed up & accounts signed out",
                    subtitle = "Personal files saved and accounts removed.",
                    isChecked = false
                ),
                ChecklistItemUiModel(
                    id = 2,
                    title = "Factory reset completed",
                    subtitle = "Sensitive information erased.",
                    isChecked = false
                ),
                ChecklistItemUiModel(
                    id = 3,
                    title = "Accessories & cables separated",
                    subtitle = "Accessories are sorted safely.",
                    isChecked = false
                ),
                ChecklistItemUiModel(
                    id = 4,
                    title = "Safe for transport to collection point",
                    subtitle = "Device is ready for safe recycling drop-off.",
                    isChecked = false
                )
            )
        )
    )
}
