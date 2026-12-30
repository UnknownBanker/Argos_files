# Argos Files — Architecture

## Principles

- Keep UI, domain rules and storage providers separated.
- Use Kotlin coroutines for I/O-bound work and cancellation.
- Prefer Android Storage Access Framework (SAF) and user-granted URI permissions.
- Avoid broad storage permissions when a scoped SAF grant is sufficient.
- Treat file operations as potentially destructive: validate, report progress, handle conflicts and surface recoverable errors.
- Keep third-party dependencies minimal and license-compatible with Apache-2.0 distribution.

## Planned module boundaries

The initial app is a single Android application module. The code should evolve toward these packages before splitting into Gradle modules:

- `ui/`: Compose screens, navigation and Material 3 components.
- `domain/`: use cases and file-operation contracts.
- `data/storage/`: SAF and local storage implementations.
- `data/remote/`: optional FTP, SFTP, SMB and WebDAV providers.
- `model/`: immutable file and operation models.

## Storage rules

1. Use SAF for user-selected folders and persist only permissions explicitly granted by the user.
2. Never assume that a filesystem path can be derived from a content URI.
3. Do not silently overwrite files; provide explicit conflict handling.
4. Run enumeration and file I/O off the main thread.
5. Handle provider failures, revoked URI grants and unavailable removable storage.

## Quality gates

- Unit tests for domain rules and path/name validation.
- Instrumented tests for SAF interactions where practical.
- Compose UI tests for navigation and accessibility.
- Android lint and dependency/license review.
- Manual Debug APK workflow only for APK creation.
