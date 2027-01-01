# Argos Files — Architecture

## Principles

- Use direct filesystem paths for shared-storage access.
- Keep UI, file operations and storage access responsibilities separated.
- Run filesystem enumeration and I/O away from the main thread.
- Validate paths and names; handle failures without silently losing data.
- Keep dependencies minimal and license-compatible with Apache-2.0 distribution.

## Module boundaries

The project is a single Android application module:

- `ui/`: Jetpack Compose screens and Material 3 components.
- `data/`: direct filesystem access and file operations.
- `domain/`: reusable file-operation rules and models when needed.

## Storage rules

1. On Android 11+, check `Environment.isExternalStorageManager()` at launch.
2. If access is missing, open Android's All files access settings for this app.
3. After access is granted, open the primary shared-storage root directly.
4. Do not use document-tree pickers, content-tree grants or alternate folder permission flows.
5. Never claim access to other apps' private data directories.
6. Run file enumeration and I/O off the main thread.

## Quality gates

- Unit tests for path/name validation and file-operation rules.
- Compose UI tests for navigation and accessibility.
- Android lint and dependency/license review.
- Manual Debug APK workflow only for APK creation.
