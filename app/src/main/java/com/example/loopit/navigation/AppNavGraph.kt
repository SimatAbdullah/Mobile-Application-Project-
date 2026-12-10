package com.example.loopit.navigation

import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collect
import com.example.loopit.data.local.LoopitDatabase
import com.example.loopit.data.repository.RecyclingCompletionService
import com.example.loopit.ui.notifications.LoopitNotificationSender
import com.example.loopit.ui.notifications.RecyclingReminderScheduler
import com.example.loopit.ui.notifications.RecyclingSession
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.loopit.R
import com.example.loopit.ui.screens.AccountSettingsScreen
import com.example.loopit.ui.screens.CollectionMapScreen
import com.example.loopit.ui.screens.CollectionPointDetailsScreen
import com.example.loopit.ui.screens.CreateAccountRoute
import com.example.loopit.ui.screens.DisposalGuidanceRoute
import com.example.loopit.ui.screens.EditProfileRoute
import com.example.loopit.ui.screens.ForgotPasswordRoute
import com.example.loopit.ui.screens.HomeRoute
import com.example.loopit.ui.screens.IdentifyDeviceScreen
import com.example.loopit.ui.screens.LoginRoute
import com.example.loopit.ui.screens.NotificationsRoute
import com.example.loopit.ui.screens.PreDisposalChecklistRoute
import com.example.loopit.ui.screens.ProfileRoute
import com.example.loopit.ui.screens.RecordRecyclingScreen
import com.example.loopit.ui.screens.RecordRecyclingUiState
import com.example.loopit.ui.screens.RecyclingConfirmationScreen
import com.example.loopit.ui.screens.RecyclingConfirmationUiState
import com.example.loopit.ui.screens.RecyclingHistoryScreen
import com.example.loopit.ui.screens.RecyclingHistoryUiState
import com.example.loopit.ui.screens.RecyclingRecordItem
import com.example.loopit.ui.screens.RecycledDeviceType
import com.example.loopit.ui.screens.RewardsRoute
import com.example.loopit.ui.screens.YourImpactRoute
import com.example.loopit.ui.viewmodel.CollectionPointViewModel
import com.example.loopit.ui.viewmodel.CollectionPointViewModelFactory
import com.example.loopit.ui.viewmodel.DisposalViewModel
import com.example.loopit.ui.viewmodel.DisposalViewModelFactory
import com.example.loopit.ui.viewmodel.RecyclingHistoryViewModel
import com.example.loopit.ui.viewmodel.RecyclingHistoryViewModelFactory

@Composable
fun AppNavGraph() {

    val navController = rememberNavController()
    val context = LocalContext.current
    val db = remember(context) { LoopitDatabase.getDatabase(context.applicationContext) }
    val recyclingService = remember(db) { RecyclingCompletionService(db) }
    val recyclingScope = rememberCoroutineScope()
    var isSavingRecycling by remember { mutableStateOf(false) }

    // Stores the authenticated user ID for the current session
    var currentUserId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    // Detect actual newly inserted Room collection points. Do not notify for seed/demo points.
    LaunchedEffect(currentUserId) {
        val uid = currentUserId ?: return@LaunchedEffect
        val user = withContext(Dispatchers.IO) { db.userDao().getById(uid) }
        RecyclingReminderScheduler.sync(context, uid, user?.remindersEnabled == true)
        val prefs = context.getSharedPreferences("loopit_point_updates", android.content.Context.MODE_PRIVATE)
        val key = "last_seen_point_$uid"
        db.collectionPointDao().observeAll().collect { points ->
            val newest = points.maxOfOrNull { it.id } ?: 0
            if (!prefs.contains(key)) {
                prefs.edit().putInt(key, newest).apply() // Initial seed is not a new event.
            } else {
                val previous = prefs.getInt(key, 0)
                if (newest > previous) {
                    val enabled = withContext(Dispatchers.IO) {
                        db.userDao().getById(uid)?.newpointsNotifEnabled == true
                    }
                    if (enabled) points.filter { it.id > previous }.forEach {
                        LoopitNotificationSender.newCollectionPoint(context, it.name, it.id)
                    }
                    prefs.edit().putInt(key, newest).apply()
                }
            }
        }
    }


    // Preserve the selected device type throughout the recycling flow
    var selectedDeviceType by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    // Store the device selected for recycling
    var recyclingDeviceName by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    // Store the selected collection point name
    var recyclingPointName by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    // Pass real database IDs to the save service; names remain UI-only labels.
    var recyclingPointId by rememberSaveable { mutableStateOf<Int?>(null) }
    var recyclingDeviceIds by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    // Store the devices accepted by the selected collection point
    var recyclingDeviceOptions by rememberSaveable {
        mutableStateOf(arrayListOf<String>())
    }

    val collectionFactory = remember(context) {
        CollectionPointViewModelFactory(context)
    }

    val collectionViewModel: CollectionPointViewModel = viewModel(
        factory = collectionFactory
    )
    val disposalFactory = remember(context) {
        DisposalViewModelFactory(context)
    }

    val disposalViewModel: DisposalViewModel = viewModel(
        factory = disposalFactory
    )

    // Clear previous recycling selections before starting a new flow
    fun clearRecyclingSelection() {
        disposalViewModel.resetRecyclingFlow()
        selectedDeviceType = null
        recyclingDeviceName = null
        recyclingPointName = null
        recyclingPointId = null
        recyclingDeviceIds = emptyMap()
        recyclingDeviceOptions = arrayListOf()
        isSavingRecycling = false
    }

    // Bottom navigation
    fun openTab(route: String) {

        // Clear previous recycling selections when switching tabs
        clearRecyclingSelection()

        navController.navigate(route) {
            launchSingleTop = true
            restoreState = true

            popUpTo(Routes.HOME) {
                saveState = true
            }
        }
    }

    // Return to Home without restoring old screens
    fun returnToHome() {

        // Clear previous recycling data when returning to Home
        clearRecyclingSelection()

        navController.navigate(Routes.HOME) {
            popUpTo(Routes.HOME) {
                inclusive = false
                saveState = false
            }
            launchSingleTop = true
            restoreState = false
        }
    }

    fun logout() {
        // Revoke reminder permission for the previous account before cancelling its work.
        RecyclingSession.setActiveUser(context, null)
        currentUserId?.let { RecyclingReminderScheduler.sync(context, it, false) }
        // Clear notifications already shown by this app before switching accounts.
        LoopitNotificationSender.clearVisibleNotifications(context)
        currentUserId = null
        clearRecyclingSelection()

        // Remove saved tab navigation states
        navController.clearBackStack(Routes.HOME)
        navController.clearBackStack(Routes.PROFILE)
        navController.clearBackStack(Routes.REWARDS)
        navController.clearBackStack(Routes.COLLECTION_POINTS)

        // Clear the authenticated navigation stack
        navController.navigate(Routes.LOGIN) {
            popUpTo(navController.graph.id) {
                inclusive = true
                saveState = false
            }
            launchSingleTop = true
            restoreState = false
        }
    }

    fun pending(message: String) {
        Toast.makeText(
            context,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }

    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN
    ) {

        // 1. Login
        composable(Routes.LOGIN) {
            LoginRoute(
                onLoginSuccess = { userId ->
                    RecyclingSession.setActiveUser(context, userId)
                    currentUserId = userId
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                },
                onForgotPasswordClick = {
                    navController.navigate(Routes.FORGOT_PASSWORD)
                },
                onCreateAccountClick = {
                    navController.navigate(Routes.CREATE_ACCOUNT)
                }
            )
        }

        // 2. Create Account
        composable(Routes.CREATE_ACCOUNT) {
            CreateAccountRoute(
                onBackClick = {
                    navController.popBackStack()
                },
                onLoginClick = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.LOGIN) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                },
                onCreateAccountSuccess = { userId ->
                    RecyclingSession.setActiveUser(context, userId)
                    currentUserId = userId
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }
            )
        }

        // 3. Reset Password
        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordRoute(
                onBackClick = {
                    navController.popBackStack()
                },
                onSendResetLink = { _ ->
                    pending(
                        context.getString(R.string.auth_reset_unavailable)
                    )
                }
            )
        }

        // 4. Home - Reem
        composable(Routes.HOME) {
            HomeRoute(
                userId = currentUserId,
                onNotificationsClick = {
                    navController.navigate(Routes.NOTIFICATIONS)
                },
                onIdentifyDeviceClick = {

                    // Start a new recycling flow without previous selections
                    clearRecyclingSelection()

                    navController.navigate(Routes.IDENTIFY_DEVICE)
                },
                onFindCollectionPointsClick = {
                    openTab(Routes.COLLECTION_POINTS)
                },
                onViewStatisticsClick = {
                    navController.navigate(Routes.YOUR_IMPACT)
                },
                onEnvironmentalImpactClick = {
                    navController.navigate(Routes.YOUR_IMPACT)
                },
                onHomeTabClick = {},
                onMapTabClick = {
                    openTab(Routes.COLLECTION_POINTS)
                },
                onRewardsTabClick = {
                    openTab(Routes.REWARDS)
                },
                onProfileTabClick = {
                    openTab(Routes.PROFILE)
                }
            )
        }

        // 5. Profile - Reem
        composable(Routes.PROFILE) {
            ProfileRoute(
                userId = currentUserId,
                onHomeTabClick = {
                    openTab(Routes.HOME)
                },
                onMapTabClick = {
                    openTab(Routes.COLLECTION_POINTS)
                },
                onRewardsTabClick = {
                    openTab(Routes.REWARDS)
                },
                onRecyclingHistoryClick = {
                    navController.navigate(
                        Routes.RECYCLING_HISTORY
                    )
                },
                onYourImpactClick = {
                    navController.navigate(Routes.YOUR_IMPACT)
                },
                onRewardsClick = {
                    openTab(Routes.REWARDS)
                },
                onEditProfileClick = {
                    navController.navigate(Routes.EDIT_PROFILE)
                },
                onNotificationsClick = {
                    navController.navigate(Routes.NOTIFICATIONS)
                },
                onAccountSettingsClick = {
                    navController.navigate(Routes.ACCOUNT_SETTINGS)
                },
                onConfirmLogoutClick = {
                    logout()
                }
            )
        }

        // 6. Edit Profile - Dalia
        composable(Routes.EDIT_PROFILE) {
            EditProfileRoute(
                userId = currentUserId,
                onBackClick = {
                    navController.popBackStack()
                },
                onSaveSuccess = {
                    navController.popBackStack()
                }
            )
        }

        // 7. Statistics - Reem
        composable(Routes.YOUR_IMPACT) {
            YourImpactRoute(
                userId = currentUserId,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        // 8. Identify Device - Qunoot
        composable(Routes.IDENTIFY_DEVICE) {
            IdentifyDeviceScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onContinueToDisposalGuidance = { deviceType ->

                    // Store the selected device for use in the recycling flow
                    selectedDeviceType = deviceType

                    // Navigate to the disposal guidance for the selected device
                    navController.navigate(
                        "${Routes.DISPOSAL_GUIDANCE}/${Uri.encode(deviceType)}"
                    )
                }
            )
        }

        // 9. Notifications - Qunoot
        composable(Routes.NOTIFICATIONS) {
            NotificationsRoute(
                userId = currentUserId,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        // 10. Account Settings - Qunoot
        composable(Routes.ACCOUNT_SETTINGS) {
            AccountSettingsScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onEditProfileClick = {
                    navController.navigate(Routes.EDIT_PROFILE)
                },
                onChangePasswordClick = {
                    navController.navigate(Routes.FORGOT_PASSWORD)
                },
                onNotificationsClick = {
                    navController.navigate(Routes.NOTIFICATIONS)
                },
                onLogoutClick = {
                    logout()
                }
            )
        }

        // 11. Collection Points Map - Salam
        composable(Routes.COLLECTION_POINTS) {
            CollectionMapScreen(
                viewModel = collectionViewModel,
                onPointClick = { pointId ->
                    navController.navigate(
                        "${Routes.COLLECTION_POINT_DETAILS}/$pointId"
                    )
                },

                // Return to the previous screen without clearing the selected device
                onBackClick = {
                    navController.popBackStack()
                },

                // Return directly to Home and clear the recycling flow
                onHomeClick = {
                    returnToHome()
                },

                onRewardsClick = {
                    openTab(Routes.REWARDS)
                },
                onProfileClick = {
                    openTab(Routes.PROFILE)
                }
            )
        }

        // 12. Collection Point Details - Salam
        composable(
            "${Routes.COLLECTION_POINT_DETAILS}/{pointId}"
        ) { backStackEntry ->

            val pointId = backStackEntry.arguments
                ?.getString("pointId")
                ?.toIntOrNull()

            if (pointId != null) {
                CollectionPointDetailsScreen(
                    collectionPointId = pointId,

                    // Pass the previously selected device to the details screen
                    selectedDeviceType = selectedDeviceType,

                    viewModel = collectionViewModel,
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onRecycleClick = { selectedPointId, deviceId ->

                        // Retrieve the selected collection point from the ViewModel
                        val point = collectionViewModel.detailsUiState.value.collectionPoint

                        // Find the selected device among the accepted devices
                        val device = point?.acceptedDevices?.find {
                            it.id == deviceId
                        }

                        // Validate the selected collection point and device
                        if (point != null &&
                            point.id == selectedPointId &&
                            device != null
                        ) {

                            // Store the actual device and collection point names
                            recyclingDeviceName = device.name
                            recyclingPointName = point.name
                            recyclingPointId = point.id
                            recyclingDeviceIds = point.acceptedDevices.associate { it.name to it.id }

                            // Store only the devices accepted by this collection point
                            recyclingDeviceOptions = ArrayList(
                                point.acceptedDevices.map { it.name }
                            )

                            // Navigate to the recycling record screen
                            navController.navigate(
                                Routes.RECORD_RECYCLING
                            )

                        } else {

                            // Prevent navigation if the selected data is invalid
                            pending("Unable to retrieve recycling details.")
                        }
                    },
                    onDirectionsClick = { _, _ ->
                        pending(
                            "Directions are unavailable for demo locations"
                        )
                    }
                )
            } else {
                androidx.compose.material3.Text(
                    text = "Invalid collection point"
                )
            }
        }

        // 13. Disposal Guidance - Dalia
        composable(
            "${Routes.DISPOSAL_GUIDANCE}/{deviceType}"
        ) { backStackEntry ->

            val deviceType = Uri.decode(
                backStackEntry.arguments
                    ?.getString("deviceType")
                    .orEmpty()
            )

            DisposalGuidanceRoute(
                deviceIdentifier = deviceType,
                viewModel = disposalViewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onStartChecklistClick = {
                    navController.navigate(
                        Routes.PRE_DISPOSAL_CHECKLIST
                    )
                }
            )
        }

        // 14. Pre-Disposal Checklist - Dalia
        composable(Routes.PRE_DISPOSAL_CHECKLIST) {
            PreDisposalChecklistRoute(
                viewModel = disposalViewModel,
                onBackClick = {
                    navController.popBackStack()
                },
                onContinueClick = {
                    navController.navigate(
                        Routes.COLLECTION_POINTS
                    )
                }
            )
        }

        // 15. Rewards
        composable(Routes.REWARDS) {
            RewardsRoute(
                userId = currentUserId.orEmpty(),
                onHomeTabClick = {
                    returnToHome()
                },
                onMapTabClick = {
                    openTab(Routes.COLLECTION_POINTS)
                },
                onRewardsTabClick = {},
                onProfileTabClick = {
                    openTab(Routes.PROFILE)
                }
            )
        }

        // 16. Record Recycling - Miad
        composable(Routes.RECORD_RECYCLING) {
            var devicePointValues by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
            var pointsLoading by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                pointsLoading = true
                try {
                    devicePointValues = withContext(Dispatchers.IO) {
                        db.deviceDao().getAll().associate { it.name to it.pointValue }
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.e("LoopitRecycling", "Could not load device values", e)
                    pending(context.getString(R.string.qn_recycling_points_load_error))
                } finally {
                    pointsLoading = false
                }
            }
            RecordRecyclingScreen(

                // Display the selected device, collection point and accepted devices
                uiState = RecordRecyclingUiState(
                    selectedDevice = recyclingDeviceName,
                    collectionPoint = recyclingPointName.orEmpty(),
                    deviceOptions = recyclingDeviceOptions,
                    estimatedPoints = 0,
                    devicePointValues = devicePointValues,
                    isLoadingPoints = pointsLoading,
                    isSaving = isSavingRecycling
                ),

                onBackClick = {
                    navController.popBackStack()
                },

                onConfirmRecyclingClick = { deviceName, _, _ ->
                    if (!isSavingRecycling) {
                        val deviceId = recyclingDeviceIds[deviceName]
                        val pointId = recyclingPointId
                        if (deviceId == null || pointId == null) {
                            pending(context.getString(R.string.qn_recycling_invalid_selection))
                        } else {
                            isSavingRecycling = true
                            recyclingScope.launch {
                                // A failed save may be retried; a failed notification may not.
                                val saved = try {
                                    withContext(Dispatchers.IO) {
                                        recyclingService.complete(
                                            userId = currentUserId.orEmpty(),
                                            deviceId = deviceId,
                                            collectionPointId = pointId
                                        )
                                    }
                                } catch (e: kotlinx.coroutines.CancellationException) {
                                    isSavingRecycling = false
                                    throw e
                                } catch (e: Exception) {
                                    isSavingRecycling = false
                                    android.util.Log.e("LoopitRecycling", "Recycling save failed", e)
                                    pending(context.getString(R.string.qn_recycling_save_error))
                                    return@launch
                                }

                                // The record has committed: notification errors cannot undo it.
                                if (saved.pointsNotificationsEnabled) {
                                    try {
                                        LoopitNotificationSender.pointsEarned(
                                            context, saved.recordId, saved.pointsEarned, saved.deviceName
                                        )
                                    } catch (e: Exception) {
                                        android.util.Log.w("LoopitNotifications", "Points alert failed", e)
                                    }
                                    saved.newlyEarnedBadges.forEachIndexed { index, badge ->
                                        try {
                                            LoopitNotificationSender.badgeEarned(
                                                context, badge,
                                                (saved.recordId % 100000L).toInt() * 10 + index
                                            )
                                        } catch (e: Exception) {
                                            android.util.Log.w("LoopitNotifications", "Badge alert failed", e)
                                        }
                                    }
                                }
                                navController.navigate(
                                    "${Routes.RECYCLING_CONFIRMATION}/${Uri.encode(saved.deviceName)}/${saved.pointsEarned}"
                                ) { launchSingleTop = true }
                            }
                        }
                    }
                }
            )
        }

        // 17. Recycling Confirmation - Miad
        composable(
            "${Routes.RECYCLING_CONFIRMATION}/{deviceName}/{points}"
        ) { backStackEntry ->

            val deviceName = Uri.decode(
                backStackEntry.arguments
                    ?.getString("deviceName")
                    .orEmpty()
            )

            val points = backStackEntry.arguments
                ?.getString("points")
                ?.toIntOrNull() ?: 0

            RecyclingConfirmationScreen(
                uiState = RecyclingConfirmationUiState(
                    deviceName = deviceName,
                    earnedPoints = points
                ),
                onViewHistoryClick = {
                    navController.navigate(
                        Routes.RECYCLING_HISTORY
                    )
                },
                onViewRewardsClick = {
                    openTab(Routes.REWARDS)
                },
                onBackToHomeClick = {
                    // Clear the recycling flow
                    returnToHome()
                }
            )
        }

        // 18. Recycling History - Room data is loaded by a lifecycle-aware ViewModel.
        composable(Routes.RECYCLING_HISTORY) {
            val factory = remember(context) { RecyclingHistoryViewModelFactory(context) }
            val historyViewModel: RecyclingHistoryViewModel = viewModel(factory = factory)
            val history by historyViewModel.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(currentUserId) { historyViewModel.load(currentUserId) }
            RecyclingHistoryScreen(
                uiState = history,
                onBackClick = { navController.popBackStack() },
                onRetry = historyViewModel::retry,
                onItemClick = {
                    pending(context.getString(R.string.qn_history_details_unavailable))
                }
            )
        }
    }
}
