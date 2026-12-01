# WAVY

**Your music. Your space.**

WAVY is an offline-first Android music player built around a local music library, on-device preferences, and a deep-ocean Modern Glass design. The project uses Kotlin, Jetpack Compose, Android MediaStore, Media3, Room, and DataStore.

> The project compiles and its current local unit-test suite passes. Real-device media discovery, playback, notifications, and performance have not been independently re-tested in this development environment.

## Features in this version

- Browse device audio as songs, albums, artists, recently added tracks, and folders.
- Search and sort the local library; request/retry audio permission with explanatory states.
- Play local content URIs through Media3, with a media session, queue controls, seek, shuffle/repeat, and a sleep timer.
- Continue playback through the media service and Android media controls when the OS/device permits it.
- Store favorites, playlists, and playback history locally with Room; store preferences and resumable queue state on device.
- WAVY's original ocean-blue branding, adaptive icon, reusable Compose design system, and dark/light/system theme settings.

Unsupported device files may fail to play. Equalizer/audio effects are not implemented. No screenshots are included yet: this project environment had no connected emulator or device from which to capture a verified running application.

## Screenshots

Screenshots will be added after capturing and checking the app on a real Android device. No mockups are presented as proof of working behavior.

## Technology

- Kotlin 2.4.21 and Java 17
- Jetpack Compose and Material 3 (Compose BOM 2026.03.00)
- AndroidX Activity, Lifecycle, Core SplashScreen, and Preferences DataStore
- Android MediaStore for local audio discovery
- AndroidX Media3 ExoPlayer and MediaSessionService
- Room 2.8.5 with KSP-generated schema
- Coroutines and Flow
- Android Gradle Plugin 8.13.2; Gradle wrapper 8.14.3

The app targets/compiles against Android SDK 36 and supports Android 8.0 (API 26) and newer. Use Android Studio with JDK 17, SDK Platform 36, and Build Tools 36.0.0. Android Studio's bundled JDK is recommended.

## Architecture

WAVY uses one `:app` Gradle module with packages divided by responsibility. `core.design` owns the tokens and shared UI; `domain` holds immutable models; `data` contains MediaStore, Room, and DataStore repositories; `playback` owns the Media3 service and controller state; `feature` contains the app shell and screens. One module keeps this project's build straightforward while its code remains separated by package. See [ARCHITECTURE.md](ARCHITECTURE.md) for data flow, persistence, playback lifecycle, and build details.

## Build and install

Open the repository root in Android Studio and allow Gradle sync. On Windows PowerShell, from the project root:

```powershell
.\gradlew.bat clean
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```

The debug APK is written to `app\build\outputs\apk\debug\app-debug.apk`. Install it on a connected test phone with USB debugging enabled:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Grant WAVY audio access in the app to populate its library. Gradle requires network access to download build dependencies on first sync; the WAVY application itself does not request Internet access.

## Permissions and privacy

- `READ_MEDIA_AUDIO` on Android 13 and newer, or `READ_EXTERNAL_STORAGE` through Android 12, to display local audio the user permits.
- `POST_NOTIFICATIONS` on Android 13 and newer for visible playback notifications.
- Foreground media playback service permissions for background audio.
- No `INTERNET`, account, analytics, advertising, cloud sync, or broad `MANAGE_EXTERNAL_STORAGE` permission is requested. Some AndroidX libraries add `ACCESS_NETWORK_STATE` to the merged manifest; WAVY itself does not declare Internet access.
- Music metadata, preferences, favorites, playlists, history, and queue state remain in local app storage. MediaStore content URIs are used to open local audio.

## Tests and verification

Run JVM tests with `.\gradlew.bat :app:testDebugUnitTest`. The current suite covers preference defaults/updates, theme choice, permission-state mapping, missing-title fallback, sorting, favorite snapshots, playlist reordering, and repeat-mode transitions. These tests do not exercise Android's real MediaStore provider, device Room persistence, or actual audio output; those require instrumented/emulator or physical-device checks.

On 2026-12-01, the workspace-local JDK 17 and Android SDK were used to run `clean`, `:app:assembleDebug`, and `:app:testDebugUnitTest`; all completed successfully and the suite reported 11 tests, zero failures/errors/skips. The produced APK was checked with `apksigner` and package metadata tools. No emulator or phone was connected. Gradle emits a forward compatibility notice that Kotlin 2.5.0 will require Gradle 8.14.4; the current Kotlin 2.4.21/Gradle 8.14.3 configuration succeeds.

## Current limitations

- Device-specific discovery, playback, notification, Bluetooth/headset, and service lifecycle behavior still need physical-device verification.
- No instrumented Android tests or measured performance profile are included.
- Equalizer/audio effects are not implemented.
- The initial Room schema is version 1; future schema changes must add and test migrations.

## License

The WAVY project is licensed under the [MIT License](LICENSE). Third-party dependency licensing notes are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
