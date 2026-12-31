# Argos Files

A modern Android file manager built independently with Kotlin, Jetpack Compose and Material Design 3.

## Project identity

- Application: **Argos Files**
- Application ID: `com.argos.files`
- Development branch: `rebuild/argos-files`
- License: Apache License 2.0
- Minimum Android version: Android 8.0 (API 26)

## Current foundation

- Kotlin built into the Android Gradle Plugin; Compose compiler plugin aligned to Kotlin.
- Material 3 theme with Android dynamic color support and system light/dark mode.
- Storage Access Framework folder picker with persisted URI permissions.
- Direct internal shared-storage browsing on Android 11+ when the user grants All files access.
- Detection and browsing of mounted SD card and USB storage volumes when All files access is granted.
- Separate browsing of Argos Files app-private storage.
- SAF folder selection remains available as the privacy-friendly fallback.
- Folder browsing through Android's `DocumentFile` API, with folders listed before files.
- Open files through Android's document/content URI flow with read-grant handling.
- SAF and direct-file copy, move, rename and delete operations, including recursive folder copying, cancellation cleanup, byte-level progress and safe conflict handling (replace or keep both).
- File/folder details and file sharing through Android Sharesheet.
- Multi-select with select-all, confirmed batch deletion and multi-file sharing.
- Search the current folder by file name or MIME type.
- Create ZIP archives from selected files/folders, browse ZIP entry names and uncompressed sizes in-app, extract selected entries (including whole selected folders), and extract-and-open an individual file; extraction uses collision-safe names and ZIP Slip path validation.
- View used, free and total capacity for mounted shared-storage volumes.
- Folder loading indicator and user-facing read/open error messages.
- Version catalog for centralized dependency management.
- Manual GitHub Actions workflows.
- Dedicated Debug APK workflow with SHA-256 checksum.
- Separate lint/unit-test and dependency-inventory workflows; neither builds an APK.

## Build environment

The initial project configuration targets the stable toolchain available when this foundation was created:

- Android Gradle Plugin 9.4.1
- Gradle 9.8.1
- Kotlin 2.5.0 (AGP built-in Kotlin)
- Jetpack Compose BOM 2026.06.01
- Compose Material 3 (managed by the BOM)
- JDK 25 (CI runtime)
- Android compile/target SDK 36

The versions are centralized in `gradle/libs.versions.toml`. Keep plugin, Gradle, Kotlin, Compose compiler and Android SDK compatibility verified when upgrading.

## Build locally

Install JDK 25 and Android SDK 36. The committed Gradle Wrapper downloads the pinned Gradle 9.8.1 distribution automatically.

```bash
./gradlew :app:assembleDebug
./gradlew :app:lintDebug :app:testDebugUnitTest
```

On Windows PowerShell, use `.gradlew.bat` instead of `./gradlew`.

The Debug APK is generated at:

```
app/build/outputs/apk/debug/app-debug.apk
```

Generate its checksum with:

```bash
sha256sum app/build/outputs/apk/debug/app-debug.apk
```

## GitHub Actions

All workflows are manual (`workflow_dispatch`):

1. **Debug APK** — the only workflow permitted to build an APK; uploads the APK and SHA-256 file.
2. **Quality Checks** — runs lint and local unit tests only.
3. **Dependency Audit** — exports the runtime dependency inventory only.

Do not add APK-producing tasks to the quality or audit workflows.

## Storage permission and distribution

On Android 11 and newer, direct browsing of shared internal storage and mounted removable volumes uses Android's special All files access permission. Argos Files explains the request in its storage chooser and sends the user to the system settings screen; the user must grant it manually. Android still restricts access to other apps' private `Android/data` and `Android/obb` directories.

Google Play treats `MANAGE_EXTERNAL_STORAGE` as a restricted, high-risk permission. File managers are an eligible core-function category, but Play Console declaration and approval are required before publishing with this permission. If that approval is not obtained, remove this permission before the Play submission and ship the SAF-only storage experience.

## Reference and licensing policy

Material Files and Amaze File Manager are GPL-3.0 projects. They are used only as feature, architecture and UX references. Their GPL-covered source code is not copied into this Apache-2.0 project. Third-party dependencies must be reviewed for license compatibility before adoption.

## Development status

This repository contains an evolving application foundation, not a feature-complete file manager. ZIP archive creation and extraction are implemented but still require device/integration validation. Encrypted archive support, cross-folder search, tabs, network storage, root access and advanced file viewers remain planned work. In-app ZIP listing and selected-entry extraction are implemented but still require device/integration validation.
