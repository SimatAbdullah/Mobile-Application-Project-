# Loopit - Jetpack Components and Libraries

This document describes the libraries and development tools configured in the final implementation of Loopit, based on app/build.gradle.kts and gradle/libs.versions.toml.

## 1. Jetpack Components and Core Libraries

| Library | Version | Purpose in Loopit |
| --- | --- | --- |
| Jetpack Compose | BOM 2026.02.01 | Building declarative screens and reusable UI components. |
| Material 3 | Managed by Compose BOM | Providing consistent UI components, forms, cards, buttons, and themes. |
| Material Icons Extended | Managed by Compose BOM | Providing icons for navigation and application features. |
| Activity Compose | 1.13.0 | Integrating Jetpack Compose with MainActivity and Android activity APIs. |
| Navigation Compose | 2.9.7 | Managing screen destinations, navigation arguments, bottom navigation, and back-stack behavior. |
| Lifecycle ViewModel Compose | 2.11.0 | Managing screen state and coordinating application operations. |
| Lifecycle Runtime Compose | 2.11.0 | Supporting lifecycle-aware observation of UI state. |
| Lifecycle Runtime KTX | 2.11.0 | Supporting lifecycle-related Kotlin operations. |
| Android Core KTX | 1.19.1 | Providing Kotlin extensions for Android APIs. |
| Kotlin Coroutines and Flow | 1.10.2 | Handling asynchronous operations and observable UI state. |
| Room Database | 2.8.4 | Providing persistent local storage for user accounts, devices, collection points, recycling records, and rewards. |
| WorkManager | 2.12.0 | Scheduling background recycling reminders. |

## 2. Map and Location Libraries

| Library | Version | Purpose |
| --- | --- | --- |
| Google Maps Compose | 6.12.0 | Configured dependency for Compose-based map functionality. |
| Google Play Services Location | 21.3.0 | Supporting access to user location for collection point features. |
| MapLibre Android SDK | 11.11.0 | Supporting the interactive collection point map. |

Collection point information is stored locally in Room. Distance calculations and accepted device information support collection point selection.

## 3. Device Identification Libraries

| Library | Version | Purpose |
| --- | --- | --- |
| ML Kit Image Labeling | 17.0.9 | Configured for general image labeling. |
| ML Kit Custom Image Labeling | 17.0.3 | Configured for custom image labeling. |
| LiteRT / TensorFlow Lite | 1.4.2 | Supporting machine learning model inference on the device. |

Device identification supports camera capture, gallery selection, and manual device selection.

AI-assisted suggestions require user confirmation before continuing with the recycling process.

## 4. Testing Libraries

| Library | Version | Purpose |
| --- | --- | --- |
| JUnit | 4.13.2 | Supporting local unit testing. |
| AndroidX JUnit | 1.3.0 | Supporting Android instrumented testing. |
| Espresso | 3.7.0 | Supporting Android UI testing. |
| Compose UI Test JUnit4 | Managed by Compose BOM | Supporting automated testing of Compose UI components. |

These libraries are configured in the project for testing. Their inclusion does not indicate that every feature has been covered by automated tests.

Manual functional testing was also performed using an Android emulator.

## 5. Development and Build Configuration

| Component | Version |
| --- | --- |
| Kotlin | 2.2.10 |
| Android Gradle Plugin | 9.3.3 |
| Kotlin Symbol Processing (KSP) | 2.3.10 |
| Minimum SDK | 26 |
| Compile SDK | 37 |
| Target SDK | 37 |
| Java Compatibility | 11 |
| Application Version | 1.0 |

KSP is used with the Room compiler to generate database-related implementation code. Room schema export is configured in the application build file.

## 6. Changes from the Initial Design

The initial design proposed Firebase Authentication, Cloud Firestore, JSON data sources, Preferences DataStore, and CameraX.

The final application uses Room for local account management and persistent application data, together with Android camera and gallery integration.

Firebase Authentication, Cloud Firestore, JSON serialization, Preferences DataStore, and CameraX are not declared as direct dependencies in the final application build configuration.

The final implementation reflects the libraries configured in the current Android project rather than the original planned architecture.
