# GUESS THE IMPOSTER BY ONIN

Offline pass-the-phone party game for 3–20 players, built with Kotlin and Jetpack Compose.

## Build APK with GitHub Actions
Every push to `main` or manual workflow dispatch runs the Android Debug APK workflow.
1. Open the **Actions** tab.
2. Select **Android Debug APK**.
3. Open the latest successful run.
4. Under **Artifacts**, download **app-debug** and extract the APK.

The workflow installs Gradle 8.9 and JDK 17, then runs `gradle assembleDebug`. The repository intentionally does not include `gradlew` or `gradle-wrapper.jar`.

## Project
- Android application ID: `com.onin.imposter`
- Minimum Android: API 24
- Compile / target SDK: 35
- Source: `app/src/main/java`
- Word database: `app/src/main/assets/words.txt`
- Database checker: `python check.py`

## Current database
The supplied ZIP contains 20 categories and 294 entries (293 unique, according to its included report). This is a starter database and is below the previously discussed target of at least 300 entries per category.

## Testing status
The supplied project reports database structure/duplicate checks only. Compilation, APK installation, and full gameplay have not yet been verified. A successful GitHub Actions build will verify compilation, not every gameplay rule.

## Known limitations in this starter version
- Player names, scores, and used-word history are not saved after the app closes.
- Manual category mode currently keeps one selected category.
- The starter word database is small and needs expansion.
