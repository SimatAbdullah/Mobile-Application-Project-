
package com.example.loopit.ui.screens

import com.example.loopit.R
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.loopit.ui.viewmodel.NotificationsUiState
import com.example.loopit.ui.viewmodel.NotificationsViewModel
import com.example.loopit.ui.viewmodel.NotificationsViewModelFactory
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val notificationsPurple = Color(0xFF504DCC)
private val notificationsBackground = Color(0xFFF8FAFD)
private val notificationsText = Color(0xFF20202A)
private val notificationsMuted = Color(0xFF747584)
private val notificationsGold = Color(0xFFDF911A)

// Route owns state through its ViewModel; screen below only displays state and events.
@Composable
fun NotificationsRoute(
    userId: String?,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val factory = remember(context) { NotificationsViewModelFactory(context) }
    val viewModel: NotificationsViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(userId) { viewModel.loadPreferences(userId) }

    // Request at most once automatically, then explain how to enable it in Settings.
    val permissionPrefs = remember(context) {
        context.getSharedPreferences("loopit_notification_permission", Context.MODE_PRIVATE)
    }
    var permissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionPrompted by remember {
        mutableStateOf(permissionPrefs.getBoolean("prompted", false))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> permissionGranted = granted }
    LaunchedEffect(
        userId, uiState.isReady, uiState.remindersEnabled,
        uiState.pointsEnabled, uiState.newCollectionPointsEnabled
    ) {
        val anyEnabled = uiState.remindersEnabled || uiState.pointsEnabled ||
            uiState.newCollectionPointsEnabled
        if (uiState.isReady && anyEnabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !permissionGranted && !permissionPrompted
        ) {
            permissionPrompted = true
            permissionPrefs.edit().putBoolean("prompted", true).apply()
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    NotificationsScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onRemindersChange = viewModel::setReminders,
        onPointsChange = viewModel::setPoints,
        onCollectionPointsChange = viewModel::setCollectionPoints,
        onRetryRecent = viewModel::retryRecent,
        onRetryLoad = viewModel::retryLoad,
        permissionNeedsAttention = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !permissionGranted && permissionPrompted
    )
}

@Composable
fun NotificationsScreen(
    uiState: NotificationsUiState,
    onBackClick: () -> Unit,
    onRemindersChange: (Boolean) -> Unit = {},
    onPointsChange: (Boolean) -> Unit = {},
    onCollectionPointsChange: (Boolean) -> Unit = {},
    onRetryRecent: () -> Unit = {},
    onRetryLoad: () -> Unit = {},
    permissionNeedsAttention: Boolean = false
) {
    // Finish saving before leaving so an immediate back press does not cancel a Room write.
    BackHandler(enabled = uiState.isSaving) { }
    val allowToggles = uiState.isReady && !uiState.isLoading && !uiState.isSaving

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(notificationsBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                enabled = !uiState.isSaving,
                modifier = Modifier.offset(x = (-12).dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.qn_back),
                    tint = notificationsText
                )
            }

            Text(
                text = stringResource(R.string.qn_notifications_title),
                modifier = Modifier.semantics { heading() },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = notificationsText
            )
        }

        Spacer(Modifier.height(20.dp))

        if (uiState.isLoading) {
            CircularProgressIndicator(color = notificationsPurple)
            Spacer(Modifier.height(12.dp))
        }
        if (uiState.loadError) {
            Text(
                text = stringResource(R.string.qn_notifications_load_error),
                color = notificationsMuted
            )
            TextButton(onClick = onRetryLoad) {
                Text(stringResource(R.string.qn_retry))
            }
            Spacer(Modifier.height(12.dp))
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 2.dp
        ) {
            Column {
                NotificationSetting(
                    title = stringResource(R.string.qn_notifications_reminders_title),
                    description = stringResource(R.string.qn_notifications_reminders_desc),
                    checked = uiState.remindersEnabled,
                    enabled = allowToggles,
                    onCheckedChange = onRemindersChange
                )

                HorizontalDivider(
                    color = Color(0xFFF0F0F4),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                NotificationSetting(
                    title = stringResource(R.string.qn_notifications_points_title),
                    description = stringResource(R.string.qn_notifications_points_desc),
                    checked = uiState.pointsEnabled,
                    enabled = allowToggles,
                    onCheckedChange = onPointsChange
                )

                HorizontalDivider(
                    color = Color(0xFFF0F0F4),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                NotificationSetting(
                    title = stringResource(R.string.qn_notifications_collection_title),
                    description = stringResource(R.string.qn_notifications_collection_desc),
                    checked = uiState.newCollectionPointsEnabled,
                    enabled = allowToggles,
                    onCheckedChange = onCollectionPointsChange
                )
            }
        }

        if (uiState.saveError) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.qn_notifications_save_error),
                color = MaterialTheme.colorScheme.error
            )
        }
        if (uiState.reminderError) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.qn_notifications_reminder_error),
                color = MaterialTheme.colorScheme.error
            )
        }
        if (permissionNeedsAttention) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.qn_notifications_permission_guidance),
                color = notificationsMuted,
                fontSize = 12.sp
            )
        }

        Spacer(Modifier.height(28.dp))

        Text(
            text = stringResource(R.string.qn_notifications_recent),
            modifier = Modifier.semantics { heading() },
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = notificationsText
        )

        Spacer(Modifier.height(12.dp))

        if (uiState.isLoading || uiState.recentLoading) {
            CircularProgressIndicator(color = notificationsPurple)
        } else if (uiState.loadError || uiState.recentError) {
            Text(
                text = stringResource(R.string.qn_recent_load_error),
                fontSize = 13.sp,
                color = notificationsMuted
            )
            if (uiState.recentError && uiState.isReady) {
                TextButton(onClick = onRetryRecent) {
                    Text(stringResource(R.string.qn_retry))
                }
            }
        } else if (uiState.recentActivity.isEmpty()) {
            Text(
                text = stringResource(R.string.qn_recent_empty),
                fontSize = 13.sp,
                color = notificationsMuted
            )
        } else {
            uiState.recentActivity.forEachIndexed { index, event ->
                if (index > 0) Spacer(Modifier.height(10.dp))
                when (event) {
                    is com.example.loopit.ui.viewmodel.RecentActivity.Recycled -> RecentPointsCard(
                        pointsEarned = event.pointsEarned,
                        device = event.deviceName
                    )
                    is com.example.loopit.ui.viewmodel.RecentActivity.Badge -> RecentBadgeCard(
                        badgeName = event.badgeTitle
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun NotificationSetting(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(
                horizontal = 16.dp,
                vertical = 16.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = notificationsText
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = description,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = notificationsMuted
            )
        }

        Spacer(Modifier.width(12.dp))

        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = notificationsPurple,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFE4E4EA),
                uncheckedThumbColor = Color.White,
                uncheckedBorderColor = Color(0xFFBFC0C9)
            )
        )
    }
}

@Composable
private fun RecentPointsCard(
    pointsEarned: Int,
    device: String
) {
    val recentPrefix = stringResource(R.string.qn_recent_prefix)
    val recentAmount = stringResource(R.string.qn_recent_amount, pointsEarned)
    val recentSuffix = stringResource(R.string.qn_recent_suffix, device)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        Color(0xFFFFF6E7),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "☆",
                    modifier = Modifier.clearAndSetSemantics { },
                    fontSize = 25.sp,
                    color = notificationsGold
                )
            }

            Spacer(Modifier.width(12.dp))

            Text(
                text = buildAnnotatedString {
                    append(recentPrefix)
                    append(" ")

                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.Bold,
                            color = notificationsText
                        )
                    ) {
                        append(recentAmount)
                    }

                    append(" ")
                    append(recentSuffix)
                },
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = notificationsText,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RecentBadgeCard(badgeName: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 1.dp
    ) {
        Text(
            text = stringResource(R.string.qn_recent_badge_earned, badgeName),
            modifier = Modifier.padding(16.dp),
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = notificationsText
        )
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    name = "Notifications"
)
@Composable
private fun NotificationsPreview() {
    MaterialTheme {
        NotificationsScreen(
            uiState = NotificationsUiState(isLoading = false, isReady = true, recentLoading = false),
            onBackClick = {}
        )
    }
}
