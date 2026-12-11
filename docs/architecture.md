# Loopit - System Architecture

![Loopit Architecture](architecture.png)

## 1. Architecture Overview

Loopit uses a layered architecture that separates UI presentation, application logic, and data storage into three main layers: UI, Domain, and Data.

The application is developed using Kotlin, Jetpack Compose, and Room Database. It follows unidirectional data flow (UDF), where user actions are handled through ViewModels and updated states are displayed by the UI.

## 2. Architecture Layers

### 2.1 UI Layer

Responsibility: Displays application screens, handles user interactions, and manages UI state.

Key Components:

- Jetpack Compose screens for authentication, device identification, disposal guidance, collection points, recycling, rewards, statistics, and account management.
- AuthViewModel
- ForgotPasswordViewModel
- HomeViewModel
- ProfileViewModel
- EditProfileViewModel
- DisposalViewModel
- CollectionPointViewModel
- RecyclingViewModel
- RecyclingHistoryViewModel
- RewardsViewModel
- YourImpactViewModel
- NotificationsViewModel

Navigation:

- MainActivity
- AppNavGraph
- Routes

ViewModels manage screen states and coordinate data operations. Compose screens display the resulting state and forward user interactions through callbacks.

### 2.2 Domain Layer

Responsibility: Defines application models, repository contracts, and collection point use cases.

Domain Models:

- UserCoordinates
- AcceptedDeviceModel
- CollectionPointWithDistance
- RecyclingHistoryItem
- RewardsData
- RewardEarningModel
- RewardBadgeModel
- RewardChallengeModel

Repository Interfaces:

- UserRepository
- DeviceRepository
- CollectionPointsRepository
- RecyclingRepository
- RewardsRepository
- ImpactRepository

Use Cases:

- GetCollectionPointsUseCase
- GetCollectionPointDetailsUseCase

The repository interfaces provide contracts for accessing application data and reduce direct dependencies between presentation and storage components.

### 2.3 Data Layer

Responsibility: Manages local data storage, database operations, repository implementations, and supporting data services.

Local Database:

- Room Database (SQLite)
- LoopitDatabase
- DatabaseSeeder

Database Entities:

- User
- Device
- CollectionPoint
- CollectionPointDevice
- RecyclingRecord
- Badge
- Challenge
- UserBadge
- UserChallenge

Data Access Objects:

- UserDao
- DeviceDao
- CollectionPointDao
- CollectionPointDeviceDao
- RecyclingRecordDao
- BadgeDao
- ChallengeDao
- UserBadgeDao
- UserChallengeDao

Repository Implementations:

- UserRepositoryImpl
- DeviceRepositoryImpl
- CollectionPointsRepositoryImpl
- RecyclingRepositoryImpl
- RewardsRepositoryImpl
- ImpactRepositoryImpl

Additional Data Components:

- NotificationsRepository
- RecyclingHistoryRepository
- RecyclingCompletionService
- PasswordHasher

Room provides persistent local storage for user accounts, devices, collection points, recycling records, and rewards-related data.

## 3. Unidirectional Data Flow (UDF)

The application follows an event-driven flow for managing screen state.

Data Flow:

User Action -> Compose Screen -> ViewModel -> Repository -> Room Database

State Flow:

Room Database -> Repository -> ViewModel -> UI State -> Compose Screen

The ViewModel handles user events, performs the required operations, and updates the UI state. Jetpack Compose observes state changes and updates the displayed content.

This approach separates presentation from data operations and supports consistent UI behavior.

## 4. Feature Walk-through: Record Recycling

### Step 1 - UI Layer

The user selects an accepted device at a collection point and confirms the recycling operation through RecordRecyclingScreen.

### Step 2 - ViewModel

RecyclingViewModel handles the confirmation event, manages the saving state, and prevents repeated submissions while the operation is in progress.

### Step 3 - Repository

RecyclingRepository defines the recycling operation, while RecyclingRepositoryImpl handles its implementation and validates the selected user, device, and collection point.

### Step 4 - Data Layer

RecyclingCompletionService completes the recycling operation using a Room transaction. The recycling record is saved with its associated user, device, collection point, timestamp, and earned points. Eligible badges are also processed.

### Step 5 - UI State Update

The operation result is returned to RecyclingViewModel. After successful completion, the application navigates to the recycling confirmation screen.

The saved record is reflected in recycling history, personal statistics, and rewards when the corresponding data is loaded.

## 5. Supporting Components

### Device Identification

TeachableMachineClassifier supports AI-assisted device identification. Users can confirm the suggested device or select the correct device manually.

### Notifications

LoopitNotificationSender handles application notifications.

RecyclingReminderWorker supports scheduled recycling reminders using WorkManager.

RecyclingSession supports active-user tracking for notification-related operations.

### Authentication and Data Isolation

Authentication is implemented using locally stored user accounts and PasswordHasher.

User-specific recycling records and rewards are associated with individual user accounts.

## 6. Architecture Benefits

- Separation of responsibilities between application layers.
- Lifecycle-aware UI state management.
- Persistent local data storage.
- Account-specific data management.
- Improved code maintainability.
- Reusable repository interfaces and UI components.
- Consistent navigation and state handling.


## Final Architecture Refinements

- Separated screen rendering from state management using Route and Screen composables.
- Added AppFlowViewModel to handle collection point updates and accepted device ID retrieval.
- Removed direct Room DAO calls from AppNavGraph.
- Used string resource IDs for collection point and rewards error states.
- Retained local UI state in routes where appropriate.
