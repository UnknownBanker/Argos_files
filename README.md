# Argos Files

An Android file manager built with Kotlin, Jetpack Compose and Material Design 3.

## Project identity

- Application: **Argos Files**
- Application ID: `com.argos.files`
- Development branch: `rebuild/argos-files`
- License: Apache License 2.0
- Minimum Android version: Android 8.0 (API 26)

## Implemented baseline

- Direct shared-filesystem browsing through `java.io.File`.
- Android 11+ all-files access status check and system-settings permission handoff.
- Folder navigation with clickable storage breadcrumbs, search, sorting, hidden-file visibility and switchable list/grid layouts.
- Direct browsing and batch transfers across discovered internal and mounted removable-storage roots.
- Real directory contents, Downloads plus recursive Images/Videos/Audio/Documents/APKs categories, persistent recent files and a Starred collection across mounted storage roots; no fabricated sample data.
- Folder-first listing, name/modified/size sorting and hidden-file visibility.
- Debounced recursive name search with hidden-file filtering and a bounded result set.
- Create empty files and folders, rename, delete, inspect properties, multi-select, copy and move.
- In-app sampled image preview, bounded UTF-8 text editor, and local audio/video playback using AndroidX Media3; PDFs and other unsupported formats open through Android intents using a configured `FileProvider`.
- Clean dashboard with live multi-volume storage usage, recursive category size/count breakdown and the largest files across mounted roots.
- Share dashboard backed by real recent-file history.
- Timestamped file history with up to 500 opened files and a clear-history action.
- Single-file and multi-file sharing through URI-granted `FileProvider` links.
- ZIP creation, archive browsing and selective/full extraction with traversal protection, entry-count and expanded-size limits.
- MVVM browser state using AndroidX ViewModel and StateFlow.
- Filesystem operations run off the main thread with byte-level determinate progress for copy, move, ZIP creation and extraction.
- Path containment checks and symbolic-link safeguards in the repository.
- Unit tests for listing, recursive search, categories, folder/file creation, rename, batch copy/move, determinate operation progress, multi-volume storage analysis, deletion, ZIP round-trips, ZIP progress, Zip Slip protection, path boundaries and media file-type detection.

## Build environment

The version catalog currently pins:

- Android Gradle Plugin 9.5.3
- Gradle 9.9.4
- Kotlin 2.5.0
- Jetpack Compose BOM 2026.12.00
- AndroidX Lifecycle 2.11.1 (ViewModel + Compose)
- AndroidX Media3 1.11.2 (local audio/video playback)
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

## Storage access notes

On Android 11 and newer, Argos Files requires Android's special **All files access** permission for broad shared-storage browsing. The app opens the system settings page; only the device user can grant this permission.

Android 10 applies scoped-storage behavior to this modern target SDK, so legacy read/write permission does not provide unrestricted filesystem access there. Android versions before Android 10 use the legacy storage permission path. Android continues to restrict other apps' private data directories.

Google Play treats `MANAGE_EXTERNAL_STORAGE` as a restricted permission. A file manager may qualify as a core use case, but the required Play Console declaration and approval must be completed before publishing with this permission.

## Reference and licensing policy

The uploaded reference-project and icon-archive findings are recorded in [`docs/REFERENCE_AUDIT.md`](docs/REFERENCE_AUDIT.md).


Material Files, Amaze File Manager and Fossify File Manager are reference projects only. Their GPL-covered source code is not copied into this Apache-2.0 project. Third-party dependencies must be reviewed for license compatibility before adoption.

## Development status

The direct-filesystem baseline, core browsing operations, storage analysis, archive operations and media tools are implemented on the development branch. The Browse UI still requires screenshot-based tuning against the supplied Files by Google reference.

The latest feature and test baseline is commit `dc97cf8`; the current README status update is a documentation-only commit on top of it. The most recent successful Debug APK workflow is for commit `ca1130f`; that APK does **not** contain the subsequent Browse UI, documentation, archive-progress, media-player and progress-test changes. No successful Debug APK build or Quality Checks run has yet been verified for `dc97cf8` or later. Dependency/license review and physical-device validation on the current development branch also remain outstanding.
