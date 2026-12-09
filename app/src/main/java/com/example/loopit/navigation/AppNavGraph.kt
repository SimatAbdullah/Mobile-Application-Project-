package com.example.loopit.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

import com.example.loopit.ui.screens.LoginScreen
import com.example.loopit.ui.screens.CreateAccountScreen
import com.example.loopit.ui.screens.ForgotPasswordScreen

import com.example.loopit.ui.screens.HomeRoute
import com.example.loopit.ui.screens.ProfileRoute
import com.example.loopit.ui.screens.EditProfileScreen
import com.example.loopit.ui.screens.YourImpactRoute
import com.example.loopit.ui.screens.IdentifyDeviceScreen
import com.example.loopit.ui.screens.DisposalGuidanceScreen
import com.example.loopit.ui.screens.PreDisposalChecklistScreen
import com.example.loopit.ui.screens.NotificationsScreen
import com.example.loopit.ui.screens.AccountSettingsScreen
import com.example.loopit.ui.screens.CollectionMapScreen
import com.example.loopit.ui.screens.CollectionPointDetailsScreen
import com.example.loopit.ui.screens.RewardsRoute

// Miad's recycling screens
import com.example.loopit.ui.screens.RecordRecyclingScreen
import com.example.loopit.ui.screens.RecyclingConfirmationScreen
import com.example.loopit.ui.screens.RecyclingConfirmationUiState
import com.example.loopit.ui.screens.RecyclingHistoryScreen
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.loopit.data.UserSessionManager
import com.example.loopit.ui.viewmodel.AuthViewModel
import com.example.loopit.ui.viewmodel.AuthViewModelFactory
import com.example.loopit.ui.screens.HomeUiState
import com.example.loopit.ui.screens.RecordRecyclingUiState
import com.example.loopit.ui.viewmodel.RecyclingViewModel
import com.example.loopit.ui.viewmodel.RecyclingViewModelFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel


import com.example.loopit.ui.viewmodel.CollectionPointViewModel
import com.example.loopit.ui.viewmodel.CollectionPointViewModelFactory

@Composable
fun AppNavGraph() {

    val navController = rememberNavController()

    val context = LocalContext.current

    // Authentication
    val authFactory = remember(context) {
        AuthViewModelFactory(context)
    }

    val authViewModel: AuthViewModel = viewModel(
        factory = authFactory
    )

    val authUiState by authViewModel.uiState.collectAsState()

// User Session
    val userSessionManager = remember(context) {
        UserSessionManager(context)
    }


    val collectionFactory = remember(context) {
        CollectionPointViewModelFactory(context)
    }

    val collectionViewModel: CollectionPointViewModel = viewModel(
        factory = collectionFactory
    )
    LaunchedEffect(authUiState.isSuccess, authUiState.currentUserId) {
        val userId = authUiState.currentUserId

        if (authUiState.isSuccess && userId != null) {
            userSessionManager.saveUser(
                userId = userId,
                userName = authUiState.currentUserName ?: "User"
            )

            navController.navigate(Routes.HOME) {
                popUpTo(Routes.LOGIN) {
                    inclusive = true
                }
                launchSingleTop = true
            }

            authViewModel.resetState()
        }
    }

    // Bottom navigation
    fun openTab(route: String) {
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

        userSessionManager.clearSession()
        navController.navigate(Routes.LOGIN) {
            popUpTo(Routes.HOME) {
                inclusive = false
            }
            launchSingleTop = true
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

        composable(Routes.LOGIN) {
            LoginScreen(

                onLoginClick = { _, _ ->
                    // Login functionality will be added later
                onLoginClick = { email, password ->
                    authViewModel.login(
                        email = email,
                        password = password
                    )


                    // Demo login
                   /* navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }*/
                },
                onForgotPasswordClick = {
                    navController.navigate(Routes.FORGOT_PASSWORD)
                },
                onCreateAccountClick = {
                    navController.navigate(Routes.CREATE_ACCOUNT)
                }
            )
        }

        composable(Routes.CREATE_ACCOUNT) {
            CreateAccountScreen(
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

                onCreateAccountClick = { _, _, _ ->
                    // Account creation will be added later


                onCreateAccountClick = { fullName, email, password ->
                    authViewModel.createAccount(
                        fullName = fullName,
                        email = email,
                        password = password
                    )

                    // Demo account creation
                   /* navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }*/
                }
            )
        }

        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onSendResetLink = { _ ->

                    // Password reset functionality will be added later

                    pending(
                        "Demo only: Password reset is not available yet. No email was sent."
                    )
                }
            )
        }

        // 4. Home - Reem
        composable(Routes.HOME) {
            HomeRoute(

                uiState = HomeUiState(
                    userName = userSessionManager.getUserName() ?: "User",
                    recycledDevicesCount = 0,
                    pointsEarned = 0
                ),
                onNotificationsClick = {
                    navController.navigate(Routes.NOTIFICATIONS)
                },
                onIdentifyDeviceClick = {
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
            EditProfileScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onSaveClick = { _, _ ->
                    // Profile saving not implemented yet
                    navController.popBackStack()
                },
                onCancelClick = {
                    navController.popBackStack()
                }
            )
        }

        // 7. Statistics - Reem
        composable(Routes.YOUR_IMPACT) {
            YourImpactRoute(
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
                    navController.navigate(
                        "${Routes.DISPOSAL_GUIDANCE}/${Uri.encode(deviceType)}"
                    )
                }
            )
        }

        // 9. Notifications - Qunoot
        composable(Routes.NOTIFICATIONS) {
            NotificationsScreen(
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
                onHomeClick = {
                    openTab(Routes.HOME)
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
                    viewModel = collectionViewModel,
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onRecycleClick = { pointId, deviceId ->
                        navController.navigate(
                            "${Routes.RECORD_RECYCLING}/$pointId/$deviceId"
                        )
                    }
                    /*
                    onRecycleClick = { _, _ ->
                        navController.navigate(
                            Routes.RECORD_RECYCLING
                        )
                    }*/,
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

            DisposalGuidanceScreen(
                deviceName = deviceType,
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
            PreDisposalChecklistScreen(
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
        composable(
            "${Routes.RECORD_RECYCLING}/{pointId}/{deviceId}"
        ) { backStackEntry ->

            val pointId = backStackEntry.arguments
                ?.getString("pointId")
                ?.toIntOrNull()

            val deviceId = backStackEntry.arguments
                ?.getString("deviceId")
                ?.toIntOrNull()

            if (pointId != null && deviceId != null) {

                // سنربط هنا شاشة تسجيل التدوير بالـ ViewModel
                // Create Recycling ViewModel
                val recyclingFactory = remember(context) {
                    RecyclingViewModelFactory(context)
                }
                val recyclingViewModel: RecyclingViewModel = viewModel(
                    factory = recyclingFactory
                )
                val recyclingUiState by recyclingViewModel.uiState.collectAsState()
                // Load device and collection point from Room
                LaunchedEffect(pointId, deviceId) {
                    recyclingViewModel.loadRecyclingDetails(
                        collectionPointId = pointId,
                        deviceId = deviceId
                    )
                }
                // Navigate only after successful database insertion
                LaunchedEffect(recyclingUiState.saveSuccess) {

                    if (recyclingUiState.saveSuccess) {

                        val encodedDevice = Uri.encode(
                            recyclingUiState.deviceName
                        )

                        navController.navigate(
                            "${Routes.RECYCLING_CONFIRMATION}/$encodedDevice/${recyclingUiState.pointsEarned}"
                        ) {

                            popUpTo(backStackEntry.destination.id) {
                                inclusive = true
                            }

                            launchSingleTop = true
                        }
                    }
                }

                RecordRecyclingScreen(
                    uiState = RecordRecyclingUiState(
                        deviceName = recyclingUiState.deviceName,
                        collectionPoint = recyclingUiState.collectionPointName,
                        estimatedPoints = recyclingUiState.pointsEarned,
                        isLoading = recyclingUiState.isLoading,
                        isSaving = recyclingUiState.isSaving,
                        errorMessage = recyclingUiState.errorMessage
                    ),
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onConfirmRecyclingClick = {

                        // Save the recycling record in Room
                        recyclingViewModel.saveRecyclingRecord(
                            collectionPointId = pointId,
                            deviceId = deviceId
                        )
                    }
                )
            } else {
                Text("Invalid collection point or device")
            }
        }
           /* RecordRecyclingScreen(

                onBackClick = {
                    navController.popBackStack()
                },
                onConfirmRecyclingClick = {
                        deviceName, _, points ->

                    // Navigation only
                    // Room saving will be connected later

                    val encodedDevice = Uri.encode(deviceName)

                    navController.navigate(
                        "${Routes.RECYCLING_CONFIRMATION}/$encodedDevice/$points"
                    ) {
                        launchSingleTop = true
                    }
                }
            )
        }*/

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

        // 18. Recycling History - Miad
        composable(Routes.RECYCLING_HISTORY) {
            RecyclingHistoryScreen(
                onBackClick = {
                    navController.popBackStack()
                },
                onItemClick = {
                    pending(
                        "Record details are not available yet"
                    )
                }
            )
        }
        }
