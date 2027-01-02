# Argos Files — Gap Audit

Audit date: 2027-01-02  
Audited branch: `rebuild/argos-files`  
Scope: source tree, manifest, resources, UI entry points, test tree, workflows, README and roadmap.

## Audit rules

- A feature is marked implemented only when corresponding source code is present.
- Source implementation is not treated as proof of a successful build or device-level behavior.
- Items requiring device, screenshot, accessibility, performance or release verification remain open.
- No changes to `main`; no pull request is created by this audit.

## 1. Confirmed implemented in source

The following functionality is present in the development-branch source and should not be re-listed as wholly missing:

- Direct filesystem browsing, folder navigation and breadcrumbs.
- Search, category filtering, sorting, hidden-file visibility and list/grid modes.
- Internal/removable storage discovery and cross-root copy/move paths.
- Create file/folder, rename, delete, details and multi-selection.
- Recent files/history and Starred/bookmarks.
- Clean/storage analysis dashboard and largest-file analysis.
- Share dashboard and FileProvider-based sharing.
- File-based image preview and bounded UTF-8 text editor.
- File-based local audio/video playback through Media3.
- ZIP creation, archive browsing, selective/full extraction and traversal/size safeguards.
- MVVM browser state using ViewModel and StateFlow.
- Background filesystem operations and progress reporting.
- MediaStore data model, category permission policy and a media-only screen.

These features still require quality and device verification; their presence in source is not a claim that every edge case works.

## 2. Confirmed gaps from source inspection

### App identity and Android resources
- Adaptive launcher and round-icon XML resources are now present and referenced by the manifest.
- The supplied folder artwork has been recreated as an Android VectorDrawable foreground with a solid teal adaptive-icon background; the original PNG/SVG files themselves are not stored in the repository.
- A dedicated monochrome themed icon layer is now included in both adaptive launcher resources; launcher rendering still needs device verification.
- No dedicated branded splash-screen implementation is present.

### MediaStore experience
- MediaStore image items now open an internal sampled-bitmap preview from their content URI.
- MediaStore video/audio items now open the Media3 player directly from their content URI.
- Media-only rows now load image/video thumbnails, with category icons as fallback; thumbnail behavior still needs device verification.
- Content-URI preview/player behavior still requires build, automated and physical-device verification.

### Settings and appearance
- A Settings dialog is now available from the file-browser overflow menu.
- Hidden-file visibility, list/grid mode, sort field and sort direction are persisted with app-private SharedPreferences.
- A dedicated full-page Settings destination is not present.
- Light and dark color schemes are defined, but `MainActivity` explicitly invokes the theme with `darkTheme = false`; no user-facing theme switch is wired. The current browser also uses several hard-coded light colors, so dark mode requires a broader color-system refactor before it can be exposed safely.
- Preferences for history retention, storage behavior and playback are not yet available.

### UI architecture and polish
- `ArgosApp.kt` is a large single Compose source file (about 1,548 lines / 85 KB at audit time) containing app entry, permission flows, media-only screen, browser state, navigation and multiple dialogs.
- The README and roadmap explicitly leave screenshot-based Browse UI comparison and tuning open.
- Narrow/large/landscape layout verification is open.
- Accessibility review (content descriptions, touch target sizes, contrast and TalkBack order) is open.
- Localization review is open.

### Automated test coverage
- The repository has unit-test source for file operations, archives, storage analysis, media permission policy and media file-type detection.
- No `app/src/androidTest` tree is present.
- The UI test directory contains only a media file-type unit test; no Compose UI/navigation/interaction tests were found.
- MediaStore query behavior, URI preview/player behavior, permission lifecycle transitions and settings-return behavior need dedicated tests where feasible.

## 3. Device and platform verification still required

- Android 8/9 legacy storage permission flow.
- Android 10 scoped-storage behavior and documented limitations.
- Android 11+ All files access grant, denial, return-from-settings and revocation.
- Android 13 granular image/video/audio permission behavior.
- Android 14+ selected visual-media grants, reselection and revocation.
- Android 15+ and newer target-SDK behavior.
- Internal storage, removable SD card and USB storage across device vendors.
- Large folders, large images, malformed files, unsupported codecs and very large archives.
- Copy/move/archive failure recovery, name collisions, cancellation and partial-output cleanup.
- Share/open intents with and without compatible receiving apps.
- Rotation, process recreation, background/foreground and low-memory behavior.

## 4. Security and data-integrity review still required

- Re-review canonical-path containment and symlink handling across every recursive operation.
- Verify copy/move rollback and partial destination cleanup under I/O failures.
- Verify delete behavior for mixed files/folders and inaccessible entries.
- Verify ZIP extraction against malformed, encrypted, truncated, duplicate-name and resource-exhaustion archives.
- Review FileProvider exposed paths and URI grants against the narrowest required scope.
- Verify text editor size limits, encoding handling and atomic-save/failure behavior.
- Review MediaStore permission checks and selected-media behavior on actual API 34+ devices.

## 5. Build, dependency and delivery gaps

- Run Quality Checks on the current development-branch head.
- Run Dependency Audit on the current development-branch head and review licenses/transitive dependencies.
- Build the Debug APK from the current development-branch head.
- Generate and verify the APK SHA-256 checksum.
- Install and smoke-test that exact APK on physical devices.
- Reconcile the Android SDK/build-tools package versions used by workflows with the project's compile SDK and validate the toolchain end-to-end.
- Verify the app's release metadata, versioning, backup policy and Play policy declarations before any publishing work.

## 6. Documentation gaps

- Keep README and ROADMAP aligned with code and verified workflow/device results.
- Add a feature/permission compatibility matrix by Android API level.
- Document known unsupported formats, storage restrictions and media permission behavior.
- Add user-facing help/privacy information explaining local file access and the All files access permission.
- Record the final icon asset provenance/license and third-party dependency license inventory.

## 7. Recommended implementation order

1. Integrate the approved Argos launcher icon and adaptive/themed icon resources; set manifest icon metadata.
2. Complete MediaStore content-URI image preview and Media3 playback; add thumbnails and proper empty/error/loading states.
3. Expand Settings preferences and refactor the color system before exposing a working light/dark theme switch.
4. Refactor the oversized `ArgosApp.kt` into focused navigation, screen, state and dialog files without behavior regressions.
5. Add Compose UI/instrumentation tests for navigation, permissions, selection and critical file actions.
6. Complete security/data-integrity test cases and platform/device verification.
7. Complete screenshot, accessibility, responsive-layout and localization reviews.
8. Run current-head CI, dependency/license audit, Debug APK build, checksum verification and physical-device smoke tests.
9. Finalize user documentation and release readiness.

## 8. Explicit status

- Launcher icon: **adaptive and round icon resources integrated in source; build/device appearance verification pending**.
- MediaStore in-app image preview and Media3 playback: **implemented in source; build/device verification pending**.
- Settings screen and user-facing theme preferences: **not implemented**.
- Existing file-browser/media/archive features: **present in source; verification outstanding**.
- Current-head successful build/test/APK: **not verified by this audit**.
- Main branch and pull requests: **not changed/created by this audit**.
