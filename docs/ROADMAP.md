# Argos Files — Roadmap

## Foundation
- [x] Create dedicated development branch.
- [x] Set Apache License 2.0.
- [x] Establish Android/Kotlin/Compose project.
- [x] Set application ID to `com.argos.files`.
- [x] Add Material 3 dynamic light/dark theme.
- [x] Add initial SAF folder picker and folder listing.
- [x] Sort folders before files and show folder loading/read-error states.
- [x] Make every workflow manual.
- [x] Isolate Debug APK generation and SHA-256 output.

## Core file management
- [x] Basic file and folder details (MIME type, size, modified time and access flags); advanced sorting/filtering remains.
- [x] Open files using safe content URI handling and read grants.
- [x] Share files using Android Sharesheet with content URI read grants.
- [x] Copy, move, rename and delete with confirmation for deletion.
- [x] SAF stream-based recursive copy and move with destination conflict-safe naming.
- [x] Multi-select, select all and confirmed batch deletion.
- [x] Batch copy/move using one destination picker for the selected items.
- [ ] Other batch operations.
- [x] Per-item transfer progress and cancellation, including cleanup of partial copied files/folders.
- [ ] Byte-level progress and detailed per-item error/conflict UI.
- [x] Search/filter within the currently open folder by name and MIME type.
- [ ] Search across folders and recent locations.
- [ ] Bookmarks, history and multi-tab navigation.

## Advanced capabilities
- [ ] Archive listing, creation and extraction.
- [ ] Text, image, PDF and APK information viewers.
- [ ] Storage usage overview.
- [ ] Optional network storage providers after license/security review.
- [ ] Optional root integration only after a dedicated threat model.

## Validation and delivery
- [ ] Complete unit, UI and integration tests.
- [x] Unit tests for filename normalization and invalid-name rejection.
- [ ] Security and dependency/license audit.
- [ ] Accessibility and localization review.
- [ ] Verify Debug APK workflow on GitHub Actions.
- [ ] Verify APK SHA-256 checksum against downloaded artifact.


## अलीकडील सुधारणा
- फाइल/फोल्डर माहिती: MIME प्रकार, आकार, शेवटची बदलण्याची वेळ आणि वाचन/लेखन परवानगी.
- SAF कॉपी/हलवा: Document ID आधारित फोल्डर-वंश तपासणी आणि स्ट्रीम सुरक्षितपणे बंद करण्याची सुधारणा.

- SAF nested-folder protection now checks provider-exposed parent relationships before using Document ID fallback.
