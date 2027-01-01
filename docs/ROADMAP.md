# Argos Files — Roadmap

## Foundation
- [x] Create dedicated development branch.
- [x] Set Apache License 2.0.
- [x] Establish Android/Kotlin/Compose project.
- [x] Set application ID to `com.argos.files`.
- [x] Add Material 3 light/dark theme with a persisted user preference.
- [x] Add initial SAF folder picker and folder listing.
- [x] Restore the last opened folder when persisted SAF access remains valid.
- [x] Sort folders before files and show folder loading/read-error states.
- [x] Make every workflow manual.
- [x] Isolate Debug APK generation and SHA-256 output.

## User interface
- [x] Refresh the file browser header and storage entry point with a compact Material 3 layout.
- [x] Replace generic storage onboarding with a clear English empty state and direct folder-picker action.
- [x] Redesign list and grid items with consistent icon surfaces, subtle outlines and clearer selection states.
- [ ] Add dedicated home, recent-files and storage-overview destinations with full navigation.
- [x] Add in-browser folder creation with name validation, collision checks and IO-thread execution.
- [x] Add a Settings dialog with persistent light/dark appearance preference and storage shortcuts.
- [x] Add a coordinated dark Material 3 color scheme.
- [x] Match edge-to-edge system bar icon contrast to the selected light/dark theme.
- [x] Standardize user-facing application strings to English across the active and reusable screens.

## Core file management
- [x] File and folder details (MIME type, size, modified time and access flags).
- [x] Open files using safe content URI handling and read grants.
- [x] Share files using Android Sharesheet with content URI read grants.
- [x] Copy, move, rename and delete with confirmation for deletion.
- [x] SAF stream-based recursive copy and move with destination conflict-safe naming.
- [x] Multi-select, select all and confirmed batch deletion.
- [x] Share multiple selected files through Android Sharesheet.
- [x] Batch copy/move using one destination picker for the selected items.
- [ ] Other batch operations.
- [x] Per-item transfer progress and cancellation, including cleanup of partial copied files/folders and recursive-copy failure cleanup.
- [x] Byte-level transfer progress with an indeterminate fallback for providers that do not report file sizes.
- [x] Automatic collision-safe copy naming that preserves the original item.
- [x] User-selectable conflict actions to replace existing items safely or keep both.
- [x] Skip existing conflicting items recursively during folder copy and move, preserving skipped source entries during moves.
- [ ] Richer per-item error UI.
- [x] Search/filter within the currently open folder and recursively through its subfolders by name and MIME type (debounced, depth-limited and result-capped).
- [x] Sort folders and files by name, modified date, size or type, in ascending or descending order.
- [x] Switch between adaptive grid and compact list file views.
- [x] Extract reusable grid/list item UI into dedicated UI components.
- [x] Centralize file/folder context actions in one reusable component.
- [x] Move folder listing, navigation stack and loading/error state into a ViewModel and repository.
- [x] Extract file details, conflict and batch-delete dialogs into reusable UI components.
- [ ] Search across bookmarked and recent locations.
- [x] Apply multi-select copy, move, share, archive and delete actions to the currently visible search results.
- [x] Persistent folder bookmarks and a recent-folder list, resolved through the persisted SAF tree grant.
- [ ] Multi-tab navigation.

## Advanced capabilities
- [x] ZIP archive creation and extraction with collision-safe naming, progress reporting, cancellation cleanup and ZIP Slip path validation (device/integration validation still required).
- [x] In-app ZIP archive entry listing with streamed uncompressed-size calculation (device/integration validation still required).
- [x] Selective ZIP extraction for files/folders and extract-and-open for individual files (device/integration validation still required).
- [ ] Encrypted archive support.
- [x] In-app image, text and JSON previews; other supported formats open through Android handlers.
- [x] Bounded in-app first-page PDF preview using Android PdfRenderer.
- [ ] APK information viewer.
- [x] Storage usage overview for mounted shared-storage volumes using Android filesystem capacity data (device validation still required).
- [ ] Optional network storage providers after license/security review.
- [ ] Optional root integration only after a dedicated threat model.

## Validation and delivery
- [ ] Complete unit, UI and integration tests.
- [x] Add unit coverage for recursive-search name/MIME matching, case folding, blank queries and Unicode names.
- [x] Surface SAF recursive-search permission/provider errors instead of silently returning an empty result.
- [x] Unit tests for filename normalization and invalid-name rejection.
- [x] Unit tests for safe ZIP entry paths, traversal rejection and selected-entry matching.
- [ ] Security and dependency/license audit.
- [x] Align stable build tooling: AGP 9.5.3, Gradle 9.9.4, Kotlin 2.5.0, Compose BOM 2026.12.00, Core 1.20.0, Lifecycle 2.11.1, compile SDK 37.2 and target SDK 37.
- [ ] Accessibility and localization review.
- [ ] Verify Debug APK workflow on GitHub Actions.
- [ ] Verify APK SHA-256 checksum against downloaded artifact.

- SAF nested-folder protection now checks provider-exposed parent relationships before using Document ID fallback.
