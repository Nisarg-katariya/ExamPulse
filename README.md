# ExamPulse Android app

A private, offline-first exam timer for Android 8.0+ (minimum API 26; intended to work on the Vivo 1726 running Android 8.1 / API 27).

## Features
- 15-minute reading period followed automatically by a 3-hour writing countdown.
- Audible alert and vibration when reading time ends.
- Tap the large countdown display or the Finish Exam button to complete the paper.
- Marks-entry prompt after each completed exam.
- Maximum marks: Physics 70, Chemistry 70, Computer Science 70, English 80, Mathematics 80.
- Local SQLite history, score percentages, paper count, and recent completion records.
- Dark/light theme toggle. No account or internet connection required.

## Build an installable APK
This workspace does not include the Android SDK or Gradle, so an APK could not be compiled here. The complete Android Studio project is provided.

1. Install Android Studio on a computer and open this `ExamPulse` folder.
2. Allow Android Studio to install the Android SDK Platform 34 and the matching Gradle components when prompted.
3. Wait for Gradle sync, then choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. Find the APK at `app/build/outputs/apk/debug/app-debug.apk`.
5. Transfer it to the Vivo phone and open it to install. If Android asks, allow installation from that file manager/source.

For a signed personal release APK, use **Build > Generate Signed Bundle / APK > APK**. Keep the signing key safe so future updates can be installed over the existing app.

## Notes
- Exam history is stored locally in the app's private database. Clearing app data or uninstalling the app can erase that history.
- The timer uses wall-clock timestamps so it can continue counting while the app is in the background. Keep the phone's date/time set correctly.
- The app does not currently prevent accidental screen lock; for long exam sessions, set the phone's screen timeout appropriately.
