# Argos Files

A modern Android file manager built independently with Kotlin, Jetpack Compose and Material Design 3.

## Project identity

- Application: **Argos Files**
- Application ID: com.argos.files
- Development branch: rebuild/argos-files
- License: Apache License 2.0
- Minimum Android version: Android 8.0 (API 26)

## Implemented features

- Material 3 light and dark themes, with the user's appearance choice saved between launches.
- Storage Access Framework folder picker with persisted URI permissions.
- Direct internal shared-storage browsing on Android 11+ when the user grants All files access.
- Detection and browsing of mounted SD card and USB storage volumes when All files access is granted.
- Separate browsing of Argos Files app-private storage.
- SAF folder selection remains available as the privacy-friendly fallback.
- Folder browsing through Android's DocumentFile API, with folders listed before files.
- Create folders with name validation, duplicate-name checks and background IO execution.
- Breadcrumb navigation, compact list and adaptive grid layouts.
- Search by file name or MIME type through the selected folder and its subfolders, with debounce, cancellation, traversal depth and result limits.
- Sort by name, modified date, size or type, in ascending or descending order.
- Persistent folder bookmarks and recent-folder shortcuts.
- Open files through Android's document/content URI flow with read-grant handling.
- In-app image, text, JSON and first-page PDF previews; other supported formats open through compatible Android apps.
- SAF and direct-file copy, move, rename and delete operations, including recursive folder copying, cancellation cleanup, byte-level progress and safe conflict handling.
- Multi-select with select-all, confirmed batch deletion, multi-file sharing, batch copy/move and ZIP creation.
- Create ZIP archives, browse ZIP entry names and uncompressed sizes in-app, extract selected entries (including whole selected folders), and extract-and-open an individual file; extraction uses collision-safe names and ZIP Slip path validation.
- View used, free and total capacity for mounted shared-storage volumes.
- Folder loading, empty, search-progress and user-facing error states.
- Manual GitHub Actions workflows.
- Dedicated Debug APK workflow with SHA-256 checksum.
- Separate lint/unit-test and dependency-inventory workflows; neither builds an APK.

## Build environment

The project uses the stable toolchain pinned in the version catalog:

- Android Gradle Plugin 9.5.3
- Gradle 9.9.4 (SHA-256 pinned in the Gradle Wrapper configuration)
- Kotlin 2.5.0
- Jetpack Compose BOM 2026.12.00
- AndroidX Core 1.20.0
- AndroidX Lifecycle 2.11.1
- Coil 3.7.0
- JDK 25 (CI runtime)
- Android compile SDK 37.2; target SDK 37; minimum SDK 26
- Android SDK Build Tools 36.0.0

The versions are centralized in gradle/libs.versions.toml. Keep plugin, Gradle, Kotlin, Compose compiler and Android SDK compatibility verified when upgrading.

## Build locally

Install JDK 25 and Android SDK Platform 37.2 with Build Tools 36.0.0. The committed Gradle Wrapper downloads the pinned Gradle 9.9.4 distribution and verifies its SHA-256 checksum.

    ./gradlew :app:assembleDebug
    ./gradlew :app:lintDebug :app:testDebugUnitTest

On Windows PowerShell, use .\gradlew.bat instead of ./gradlew.

The Debug APK is generated at:

    app/build/outputs/apk/debug/app-debug.apk

Generate its checksum with:

    sha256sum app/build/outputs/apk/debug/app-debug.apk

## GitHub Actions

All workflows are manual (workflow_dispatch):

1. **Debug APK** — the only workflow permitted to build an APK; uploads the APK and SHA-256 file.
2. **Quality Checks** — runs lint and local unit tests only.
3. **Dependency Audit** — exports the runtime dependency inventory only.

Do not add APK-producing tasks to the quality or audit workflows.

## Storage permission and distribution

On Android 11 and newer, direct browsing of shared internal storage and mounted removable volumes uses Android's special All files access permission. Argos Files explains the request in its storage chooser and sends the user to the system settings screen; the user must grant it manually. Android still restricts access to other apps' private Android/data and Android/obb directories.

Google Play treats MANAGE_EXTERNAL_STORAGE as a restricted, high-risk permission. File managers are an eligible core-function category, but Play Console declaration and approval are required before publishing with this permission. If that approval is not obtained, remove this permission before the Play submission and ship the SAF-only storage experience.

## Reference and licensing policy

Material Files, Amaze File Manager and Fossify File Manager are GPL-3.0 projects. They are used only as feature, architecture and UX references. Their GPL-covered source code is not copied into this Apache-2.0 project. Third-party dependencies must be reviewed for license compatibility before adoption.

## Development status

Argos Files is still under active development and is not yet feature-complete. Current priorities include full build and device validation, richer file viewers, complete test coverage, accessibility review, advanced error handling, multi-tab browsing and security/dependency audits. ZIP operations and storage access also require real-device/integration testing.
