# Argos Files

An Android file manager built with Kotlin, Jetpack Compose and Material Design 3.

## Project identity

- Application: **Argos Files**
- Application ID: `com.argos.files`
- Development branch: `rebuild/argos-files`
- License: Apache License 2.0
- Minimum Android version: Android 8.0 (API 26)

## Current implementation

- Direct filesystem access; no Storage Access Framework or document-tree picker.
- On Android 11+, checks All files access at launch and opens Android's app-specific special-access settings when permission is missing.
- After access is granted, opens the primary shared internal storage root directly.
- Lists folders before files and supports folder navigation, name filtering, refresh and folder creation.
- Opens files through Android intents using the app's FileProvider.
- Material 3 interface with light and dark theme support.
- Manual GitHub Actions workflows.
- Dedicated Debug APK workflow with SHA-256 checksum.

## Build environment

The project uses the toolchain pinned in the version catalog:

- Android Gradle Plugin 9.5.3
- Gradle 9.9.4
- Kotlin 2.5.0
- Jetpack Compose BOM 2026.12.00
- Android compile SDK 37.2; target SDK 37; minimum SDK 26

## Build locally

```bash
./gradlew :app:assembleDebug
./gradlew :app:lintDebug :app:testDebugUnitTest
```

The Debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

Generate its checksum with:

```bash
sha256sum app/build/outputs/apk/debug/app-debug.apk
```

## Storage access

On Android 11 and newer, Argos Files requires Android's special **All files access** permission for direct shared-storage browsing. The app sends the user to the system settings screen; only the user can grant the permission. Android continues to restrict other apps' private data directories.

This project intentionally does not include SAF, document-tree selection, or a SAF fallback. Android versions before Android 11 use the legacy storage permission path; their scoped-storage limitations still apply.

Google Play treats `MANAGE_EXTERNAL_STORAGE` as a restricted permission. A file manager may qualify as a core use case, but the required Play Console declaration and approval must be completed before publishing with this permission.

## Reference and licensing policy

Material Files, Amaze File Manager and Fossify File Manager are reference projects only. Their GPL-covered source code is not copied into this Apache-2.0 project. Third-party dependencies must be reviewed for license compatibility before adoption.

## Development status

The current implementation is a fresh direct-filesystem baseline. Build, runtime permission flow and real-device behavior still require validation. Further file-management features will be implemented on this direct filesystem architecture.
