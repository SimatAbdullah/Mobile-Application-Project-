# Loopit - Functional Testing Report

## 1. Testing Objective

Testing was performed to verify the functionality of Loopit, including screen navigation, Room database integration, user account management, recycling operations, rewards, and usability after integrating the team members' contributions.

## 2. Testing Environment

- Development environment: Android Studio
- Testing device: Small Phone API 34 Emulator
- Android version: Android 14
- Application version: 1.0
- Database: Room (SQLite)
- Testing method: Manual functional and integration testing
- Repository branch: main

## 3. Functional Test Results

| ID | Test Steps | Expected Result | Actual Result | Device | Pass? |
| --- | --- | --- | --- | --- | --- |
| T-01 | Create a new account using valid information. | A new account is created. | The account was created successfully. | Emulator | Pass |
| T-02 | Log in using valid credentials. | The Home screen opens. | Login succeeded and the Home screen opened. | Emulator | Pass |
| T-03 | Enter invalid authentication information. | Validation messages are displayed. | Appropriate validation messages appeared. | Emulator | Pass |
| T-04 | Navigate between the main application screens. | The correct screens are displayed. | The tested screens opened correctly. | Emulator | Pass |
| T-05 | Select a device manually. | The selected device is carried into the recycling flow. | The selected device was passed to the next screen. | Emulator | Pass |
| T-06 | Capture an image using the camera. | The application receives the captured image. | The camera opened and the image was received successfully. | Emulator | Pass |
| T-07 | Select an image from the gallery. | The selected image is loaded. | The image was loaded successfully. | Emulator | Pass |
| T-08 | Process a captured or selected image. | The application handles the identification result and allows manual correction. | The image identification flow worked and manual selection was available. | Emulator | Pass |
| T-09 | Continue from device identification to disposal guidance. | Relevant disposal guidance is displayed. | The disposal guidance screen opened for the selected device. | Emulator | Pass |
| T-10 | Open the collection map and use search and filters. | Collection points are displayed and filtered. | The map, search, and filters worked correctly. | Emulator | Pass |
| T-11 | Select a collection point. | Point details and accepted devices are displayed. | The selected point information and accepted devices appeared. | Emulator | Pass |
| T-12 | Select an unsupported device at a collection point. | The unsupported device is rejected. | The device acceptance restriction worked during integration testing. | Emulator | Pass |
| T-13 | Confirm a valid recycling operation. | A recycling record is saved in Room. | The recycling operation was saved successfully. | Emulator | Pass |
| T-14 | Complete a recycling operation. | Confirmation displays the correct device and earned points. | The confirmation displayed the selected device, collection point, and points. | Emulator | Pass |
| T-15 | Open recycling history after saving records. | Saved records are displayed. | Smartphone and Tablet records appeared with their corresponding points. | Emulator | Pass |
| T-16 | Recycle a Smartphone and a Tablet. | The account receives 30 and 40 points respectively. | The account displayed a total of 70 points after both operations. | Emulator | Pass |
| T-17 | Complete the required activity for the first badge. | The eligible badge is unlocked. | The first badge displayed Earned status. | Emulator | Pass |
| T-18 | Complete recycling activities and open Rewards. | Challenge progress is updated. | Challenge progress reflected the completed recycling activities. | Emulator | Pass |
| T-19 | Open Home and Profile after recycling. | Account information and recycling totals are updated. | The displayed account information and recycling totals were correct. | Emulator | Pass |
| T-20 | Open Your Impact after recycling. | Statistics reflect saved recycling records. | The statistics were updated correctly. | Emulator | Pass |
| T-21 | Force-stop and reopen the application, then log in. | Previously saved data remains available. | Saved recycling records and account data were retained. | Emulator | Pass |
| T-22 | Log in using a different account. | Data belonging to another account is not displayed. | The second account displayed its own data without showing the first account's records. | Emulator | Pass |
| T-23 | Change notification preferences and restart the application. | Notification preferences remain saved. | The updated preferences were retained. | Emulator | Pass |
| T-24 | Complete recycling with points notifications enabled. | A points notification is received. | The points notification appeared successfully. | Emulator | Pass |
| T-25 | Open Notifications after recycling. | Recent activity is displayed. | The recycling activity appeared in Recent. | Emulator | Pass |
| T-26 | Press Confirm Recycling repeatedly during submission. | Only one recycling record is saved for the tested submission. | No duplicate record or duplicate points were observed. | Emulator | Pass |
| T-27 | Increase the system font size to 130% and navigate through the tested screens. | Text remains readable and controls remain usable. | The tested screens remained readable and usable. | Emulator | Pass |

All emulator references in the table refer to the Small Phone API 34 Android emulator.

## 4. Issues Identified and Resolved

| Issue | Cause | Resolution | Final Result |
| --- | --- | --- | --- |
| Navigation integration errors | Differences between screen routes and navigation callbacks during integration. | Updated route references and navigation callbacks. | Resolved |
| Inconsistent recycling integration | Recycling functionality was implemented across separate branches. | Integrated recycling operations with Room and the shared recycling completion service. | Resolved |
| Device selection and points consistency | Device selection needed to remain consistent with the accepted device data. | Used database device IDs and validated the selected collection point and device. | Resolved |
| Account-specific data handling | Screen data needed to be associated with the authenticated user. | Updated repository queries and ViewModel integration to use the current user ID. | Resolved for the tested account flows |
| String resource merge conflict | Multiple team branches added resources to the same XML file. | Combined both sets of resources while preserving existing entries. | Resolved |

The affected features were rebuilt and tested following the integration changes.

## 5. Integration and Build Verification

Team members' contributions were reviewed and integrated through GitHub pull requests.

Integration testing focused on the connection between authentication, navigation, Room database operations, recycling records, statistics, rewards, and notifications.

The integrated application was built successfully using the following Gradle command:

    ./gradlew assembleDebug

The final application build completed successfully.

## 6. Conclusion

The completed manual tests confirmed that the tested core features of Loopit worked successfully on the Android emulator.

The application demonstrated functional navigation, persistent local storage, account-specific data management, recycling registration, rewards updates, notification handling, and usable interface behavior.

The reported results represent the manual functional and integration tests completed during development and final integration.


## Final Technical Verification

| Test | Result |
|---|---|
| Debug build | Passed |
| Android Lint | Passed |
| Login and logout | Passed |
| Collection map navigation and controls | Passed |
| Collection point details | Passed |
| Recycling record creation | Passed |
| Points and rewards | Passed |

The 12 reported Lint errors related to resource access were resolved. Full TalkBack testing was not completed.
