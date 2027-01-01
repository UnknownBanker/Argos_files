# Argos Files — Architecture

## Principles
- Use direct filesystem paths for shared-storage access; do not use Storage Access Framework/document-tree browsing.
- Keep UI, file operations and storage access responsibilities separated.
- Run filesystem enumeration and I/O away from the main thread.
- Validate paths and names; handle failures without silently losing data.
- Keep dependencies minimal and license-compatible with Apache-2.0 distribution.

## Module boundaries
The project is a single Android application module:
- `ui/`: Jetpack Compose screens, navigation and Material 3 components.
- `data/`: direct filesystem access, storage discovery, recent files, bookmarks and archive operations.
- `domain/`: introduce reusable operation rules/models here when they grow beyond the current data/UI responsibilities.

## Storage access
1. On Android 11+, check `Environment.isExternalStorageManager()`.
2. If access is missing, send the user to this app's All files access settings page; the user grants access in Android settings.
3. On Android 8–9, use the legacy runtime read/write storage permission path.
4. Browse shared storage through `java.io.File` and canonical-path containment checks.
5. Discover mounted storage roots and restrict operations to explicitly allowed roots.
6. Do not use document-tree pickers, content-tree grants or alternate SAF permission flows.
7. Do not claim access to other apps' private data directories.
8. Avoid following symbolic links during recursive traversal.
9. Run file enumeration and I/O off the main thread.

## Media access
- Use MediaStore for shared images, videos and audio; represent these items with content URIs rather than pretending they are filesystem paths.
- Request only the matching granular media permission on Android 13+, and support Android 14 selected visual-media access.
- Keep media queries read-only and separate from arbitrary file operations.
- Keep full directory browsing, rename, copy, move and delete in the direct-filesystem path guarded by All files access.
- Do not use the Storage Access Framework as a fallback.
- The MediaStore data model, query repository, category-specific runtime permission requests and a media-only Images/Videos/Audio screen are implemented. Selecting a media row delegates opening to an Android app with a temporary read grant. In-app content-URI image preview and Media3 playback remain pending.

## UI structure
- Browse: storage summary, recent files, categories, directory listing, search, selection and file actions.
- Clean: storage/category analysis and largest-file review.
- Share: recent files with URI-granted sharing.
- Preview/editor/player: image preview, bounded text editing and local Media3 playback.

## Quality gates
- Unit tests for path/name validation, file operations, archive safety and storage analysis.
- Compose UI/instrumentation tests for navigation, interaction and accessibility.
- Android lint and dependency/license review.
- Manual Debug APK workflow only for APK creation.
- Device validation for permission transitions, removable storage, media, archive operations and screenshot fidelity.
