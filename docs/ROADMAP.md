# Argos Files — Roadmap

## Foundation
- [x] Create dedicated development branch.
- [x] Set Apache License 2.0.
- [x] Establish Android/Kotlin/Compose project.
- [x] Set application ID to `com.argos.files`.
- [x] Keep GitHub workflows manual.
- [x] Isolate Debug APK generation and SHA-256 output.
- [x] Remove document-provider storage architecture and dependency.
- [x] Switch the browser to direct filesystem paths.

## Storage access
- [x] Check All files access when the app launches on Android 11+.
- [x] Open the app-specific system permission settings when access is missing.
- [x] Open primary shared internal storage after access is granted.
- [x] Remove folder-selection and alternate storage-permission flows.
- [ ] Validate permission denial, return-from-settings and revocation on device.
- [ ] Verify behavior on Android versions before Android 11.

## User interface
- [x] Replace the previous browser UI with a direct-filesystem baseline.
- [x] Add folder navigation, name filtering, refresh and folder creation.
- [ ] Complete the modern file-list and file-details experience.
- [ ] Add selection, rename, delete, copy and move operations.
- [ ] Add recent files, bookmarks and multi-tab navigation.
- [ ] Add accessibility and localization review.

## Advanced capabilities
- [ ] Add file previews and safe file sharing.
- [ ] Add archive creation and extraction using direct filesystem paths.
- [ ] Add storage usage overview.
- [ ] Consider network storage only after license and security review.

## Validation and delivery
- [ ] Complete unit, UI and integration tests.
- [ ] Run Android lint and dependency/license audit.
- [ ] Verify Debug APK workflow on GitHub Actions.
- [ ] Verify APK SHA-256 checksum against downloaded artifact.
- [ ] Complete real-device storage-access and file-operation validation.
