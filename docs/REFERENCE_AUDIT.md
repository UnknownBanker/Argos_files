# Argos Files — Uploaded Reference Archive Audit

This document records observations from the reference archives supplied for the Argos Files project. The repositories are used for product, architecture and UX research only. Their source code is not copied into Argos Files.

## Reference projects inspected

| Archive | Project | License found in archive |
| --- | --- | --- |
| `MaterialFiles-master.zip` | Material Files | GNU GPL v3 |
| `AmazeFileManager-release-4.0.zip` | Amaze File Manager | GNU GPL v3 |
| `File-Manager-main.zip` | Fossify File Manager | GNU GPL v3 |
| `Icons.zip` | File explorer icon assets | Asset archive; no separate license file included |

## Storage permission findings

All three inspected general-purpose file-manager projects declare `android.permission.MANAGE_EXTERNAL_STORAGE` in their app manifest.

- **Material Files** declares the permission in `app/src/main/AndroidManifest.xml`. Its `FileListFragment.ensureStorageAccess()` checks `Environment.isExternalStorageManager()` and shows an explanatory rationale before opening the app-specific All files access settings page.
- **Amaze File Manager** declares the permission in `app/src/main/AndroidManifest.xml`. Its `PermissionsActivity` checks `Environment.isExternalStorageManager()` and displays a confirmation dialog before launching the settings page.
- **Fossify File Manager** declares the permission in `app/src/main/AndroidManifest.xml`. Its `SimpleActivity.handleStoragePermission()` checks the permission and presents a confirmation dialog before launching settings.

This establishes that these open-source file managers do not avoid the special permission for broad shared-storage file management. If a device does not show a prompt, the permission may already have been granted, the Android version or device policy may differ, or the user may be exercising a limited media/content-picker workflow. A manifest declaration alone does not prove that a permission is currently granted or that every feature uses it.

## Google Files APK inspection

The supplied `Files+by+Google_1.13615.1043354034.0-release_APKPure.apk` was inspected at the binary AndroidManifest level.

- Package: `com.google.android.apps.nbu.files`
- Version: `1.13615.1043354034.0-release`
- Minimum SDK: API 26
- Target SDK: API 37
- Declares `MANAGE_EXTERNAL_STORAGE`, `READ_EXTERNAL_STORAGE` and `WRITE_EXTERNAL_STORAGE`.

The manifest inspection confirms that this Google Files build also includes the All files access permission declaration. It does not establish whether the permission was pre-granted on a particular phone, granted previously by the user, or requested during a particular workflow. The installed app's live permission state and device image cannot be inferred from this APK alone.

Google Photos is a different, media-centric use case: photo/video viewing and user-selected media sharing can use Android media APIs and the system Photo Picker without granting broad file-manager access. That does not imply that a general-purpose file manager can browse and manage arbitrary shared-storage folders without broad access.

## UX and architecture observations

- **Material Files:** modular separation of navigation, file listing, providers, viewers, archive handling and settings; uses an explanatory permission rationale instead of silently jumping to settings.
- **Amaze File Manager:** explicit permission helper and confirmation step; dedicated asynchronous file-operation services and separate archive handling.
- **Fossify File Manager:** distinct storage, recent-items and item-list screens; configurable tabs, list/grid modes, favorites and archive actions; explains the storage permission before opening settings.
- **Argos Files:** keep its Kotlin/Compose/Material 3 implementation and direct filesystem policy. Use the references to guide interaction design and validation, not to transplant GPL-covered implementation code.

## Archive and media research

The supplied archives contain dedicated archive browsing/compression/extraction code and file-viewer/media handling. Argos Files already has its own ZIP repository and Media3-based local media player. The next useful comparison is behavioral testing of malformed/encrypted/large archives, media codec failures, operation cancellation and partial-failure cleanup. No reference implementation has been copied.

## Icon archive

`Icons.zip` contains `file_explorer_icon_v2.png` and `file_explorer_icon_v2.svg`, both showing a layered teal folder with colored document layers. The assets have been inspected but have not yet been integrated into the Android launcher resources.
