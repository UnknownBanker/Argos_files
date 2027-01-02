# Argos Files — Roadmap

A source-based gap audit is maintained in [GAP_AUDIT.md](GAP_AUDIT.md). It separates implemented source features from work still requiring implementation or verification.

## Foundation
- [x] Integrate Argos launcher and round adaptive icons, add a VectorDrawable foreground/background resource and reference both icons from the application manifest.
- [x] Create dedicated development branch `rebuild/argos-files`.
- [x] Set Apache License 2.0.
- [x] Establish Android/Kotlin/Jetpack Compose project and application ID `com.argos.files`.
- [x] Keep all GitHub Actions workflows manual (`workflow_dispatch`).
- [x] Keep Debug APK generation in its own workflow; quality and dependency workflows do not build APKs.
- [x] Inspect uploaded Material Files, Amaze File Manager, Fossify File Manager and icon archives; record permission, UX and licensing findings in `docs/REFERENCE_AUDIT.md`.
- [x] Remove Storage Access Framework/document-provider browsing and use direct filesystem paths.
- [x] Add MVVM browser state with ViewModel and StateFlow.

## Storage access
- [x] Check Android 11+ All files access status when the app starts.
- [x] Direct the user to this app's All files access settings when permission is missing.
- [x] Open primary shared internal storage after access is granted.
- [x] Discover mounted storage locations and support browsing/copy/move across allowed roots.
- [x] Add a separate MediaStore model and read-only repository for shared images, videos and audio.
- [x] Declare Android 13 granular media permissions and Android 14 selected-visual-media permission; retain legacy read permission through Android 12L.
- [x] Add runtime media-permission requests and a media-only entry path that works without All files access.
- [x] Connect MediaStore image items to an internal sampled-bitmap preview using content URIs.
- [x] Connect MediaStore video/audio items to the in-app Media3 player using content URIs.
- [ ] Verify permission grant, denial, returning from settings and revocation on physical devices.
- [ ] Verify legacy permission behavior on Android 8 and 9.
- [ ] Verify removable SD/USB storage behavior across representative device vendors.
- [ ] Verify Android 10 scoped-storage behavior and document any unsupported cases.

## Browse experience
- [x] Direct filesystem folder navigation and breadcrumbs.
- [x] Folder-first listing, sorting, hidden-file toggle and list/grid toggle.
- [x] Search, refresh and category filtering.
- [x] Recently opened files and persistent history.
- [x] Starred items/bookmarks.
- [x] Create files/folders, rename, delete, details and multi-selection.
- [x] Copy and move operations with byte-based progress reporting.
- [x] Add a dedicated monochrome themed launcher icon.
- [ ] Verify adaptive-icon masking on representative launchers.
- [x] Add a Settings dialog with persisted hidden-file visibility, list/grid preference, default sort field and sort direction.
- [ ] Match the supplied Files by Google reference screenshot more closely: toolbar spacing, storage summary, recent tiles, category sizing, folder rows, FAB and bottom navigation.
- [ ] Capture and compare screenshots on the same device size/density; tune typography, paddings, icon sizes and system-bar insets.
- [ ] Verify browse screen on narrow, large and landscape displays.
- [ ] Accessibility pass: content descriptions, touch target sizes, contrast and TalkBack order.
- [ ] Localization review.

## Dashboards and media
- [x] Clean dashboard with multi-root storage summary, category size/count analysis and largest files.
- [x] Share dashboard backed by recent-file history and URI-granted FileProvider sharing.
- [x] Image preview and bounded UTF-8 text editor.
- [x] Local audio/video playback using AndroidX Media3.
- [x] Open unsupported file types through Android intents.
- [x] Add MediaStore image/video thumbnail previews to media rows (with legacy thumbnail fallback).
- [ ] Verify MediaStore queries with full and selected-media grants on Android 13/14+ devices, including permission revocation and re-selection.
- [ ] Verify media playback, image preview, text editing and sharing on physical devices.
- [ ] Review edge cases for large images, malformed text and unsupported media codecs.

## Archives and file safety
- [x] ZIP creation, archive browsing and selective/full extraction.
- [x] ZIP Slip/path containment checks, symbolic-link safeguards, entry-count and expanded-size limits.
- [x] Unit tests for archive round-trips, extraction progress and ZIP Slip rejection.
- [ ] Test malformed, encrypted, truncated and very large archives on device.
- [ ] Review collision handling and partial-operation cleanup for all copy/move/archive failure paths.
- [ ] Verify storage analysis performance and cancellation behavior on large volumes.

## Automated validation and delivery
- [x] Add unit tests for repository listing/search/categories, create/rename, copy/move, delete, storage analysis and archive operations.
- [x] Add separate manual Debug APK, Quality Checks and Dependency Audit workflows.
- [ ] Run Quality Checks on the latest development-branch commit.
- [ ] Run Dependency Audit on the latest development-branch commit and review license compatibility.
- [ ] Run Debug APK workflow on the latest development-branch commit.
- [ ] Download the APK and verify its SHA-256 against the generated checksum.
- [ ] Install and smoke-test the exact APK on physical Android devices.
- [ ] Update README and architecture notes after validation results are known.

## Release boundary
- No changes to `main` and no pull request/merge unless explicitly approved.
