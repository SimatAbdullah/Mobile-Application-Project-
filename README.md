# Loopit

Loopit is an Android mobile application designed to help users dispose of electronic waste safely and responsibly. It provides device identification, safe disposal guidance, collection point information, and a rewards system that encourages recycling.

## Main Features

* User registration, login, and profile management.
* Device identification using the camera, gallery, or manual selection.
* AI-assisted device identification with user confirmation.
* Safe disposal guidance and pre-disposal checklists.
* Interactive collection map with search and device filters.
* Collection point details and accepted device information.
* Recycling registration and recycling history.
* Personal statistics and environmental impact tracking.
* Rewards, points, badges, and challenges.
* Notifications and notification preferences.
* Persistent and account-specific data storage.

## Technologies Used

* Kotlin
* Jetpack Compose
* Material 3
* Room Database (SQLite)
* ViewModel and StateFlow
* Navigation Compose
* Kotlin Coroutines
* WorkManager
* Android Studio
* Git and GitHub

## Application Architecture

The application uses a layered architecture with unidirectional data flow.

* UI Layer: Compose screens and ViewModels.
* Domain Layer: Application models and repository contracts.
* Data Layer: Repository implementations, Room entities, and DAOs.

The application uses a single Activity with Navigation Compose to manage screen navigation.

## Database

Room is used for local data storage, including user accounts, devices, collection points, recycling records, rewards, challenges, and notification preferences.

User-specific data is associated with individual accounts and remains available after restarting the application.

## How to Run

1. Clone this repository.
2. Open the project in Android Studio.
3. Sync the Gradle files.
4. Start an Android emulator or connect an Android device.
5. Build and run the application.
6. Create an account or log in with an existing account.

Minimum supported Android version: API 26.

## Testing

The application was built and tested using an Android emulator.

Testing covered authentication, navigation, database operations, recycling records, rewards, account-specific data, data persistence, camera and gallery integration, points notifications, duplicate submission prevention, and font scaling.

## Current Limitations

* Collection point information includes demonstration data.
* AI-assisted device identification requires user confirmation.
* Account data is stored locally using Room.
* Physical-device camera testing and TalkBack testing have not been completed.
* Scheduled weekly reminders and new collection point notifications have not been fully verified.
* Live password recovery and password change services are not supported.
* Individual recycling records do not have a separate detailed view.
* The Other Devices category is available, but none of the current demonstration collection points accepts it.

## Design and Documentation

* [Original Design Prototype](https://visual-clone-crate.lovable.app)
* [Architecture Documentation](docs/architecture.md)
* [Architecture Diagram](docs/architecture.png)
* [Navigation Map](docs/navigation-map.png)
* [Style Guide](docs/Style%20Guide.md)
* [Jetpack Components](docs/jetpack-components.md)
* [Database Documentation](docs/database/)
* [Wireframes](docs/wireframes/)
* [AI Use Log](docs/ai-use-log.md)
* [Detailed System Architecture Diagram](docs/system-architecture.png)

## Academic Project

Course: CSC402 - Mobile Application Development

Team 4

Imam Abdulrahman bin Faisal University

