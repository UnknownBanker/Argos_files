package com.argos.files.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat

/**
 * Read-only access to shared media through MediaStore.
 *
 * This repository deliberately does not expose arbitrary filesystem paths and does
 * not use the Storage Access Framework. Full file management remains in
 * LocalFileRepository and continues to require the app's all-files access grant.
 */
class MediaStoreRepository(private val context: Context) {

    fun hasAccess(kind: MediaKind): Boolean =
        MediaPermissionPolicy.hasAccess(context, kind)

    fun query(kind: MediaKind, limit: Int = DEFAULT_LIMIT): List<MediaEntry> {
        require(limit in 1..MAX_LIMIT) { "The media result limit is invalid." }
        check(hasAccess(kind)) { "Media permission is required to browse this category." }

        val collection = collectionFor(kind)
        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            if (kind != MediaKind.IMAGE) add(MediaStore.MediaColumns.DURATION)
        }
        val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC, ${MediaStore.MediaColumns._ID} DESC"
        val result = ArrayList<MediaEntry>()

        context.contentResolver.query(
            collection,
            projection.toTypedArray(),
            null,
            null,
            sortOrder
        )?.use { cursor ->
            while (cursor.moveToNext() && result.size < limit) {
                result += cursor.toMediaEntry(kind)
            }
        }
        return result
    }

    fun queryAvailable(limitPerKind: Int = DEFAULT_LIMIT): List<MediaEntry> =
        MediaKind.entries
            .filter(::hasAccess)
            .flatMap { query(it, limitPerKind) }
            .sortedByDescending { it.modifiedAtMillis }

    private fun collectionFor(kind: MediaKind) = when (kind) {
        MediaKind.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        MediaKind.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        MediaKind.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }

    private fun Cursor.toMediaEntry(kind: MediaKind): MediaEntry {
        val id = getLong(getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
        val nameIndex = getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
        val mimeIndex = getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
        val sizeIndex = getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
        val modifiedIndex = getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
        val durationIndex = getColumnIndex(MediaStore.MediaColumns.DURATION)
        val baseUri = collectionFor(kind)
        return MediaEntry(
            id = id,
            uri = android.content.ContentUris.withAppendedId(baseUri, id),
            displayName = if (isNull(nameIndex)) "Unnamed media" else getString(nameIndex),
            mimeType = if (isNull(mimeIndex)) null else getString(mimeIndex),
            sizeBytes = if (isNull(sizeIndex)) 0L else getLong(sizeIndex).coerceAtLeast(0L),
            modifiedAtMillis = if (isNull(modifiedIndex)) 0L else getLong(modifiedIndex).coerceAtLeast(0L) * 1000L,
            durationMillis = if (durationIndex < 0 || isNull(durationIndex)) null else getLong(durationIndex).coerceAtLeast(0L),
            kind = kind
        )
    }

    companion object {
        const val DEFAULT_LIMIT = 500
        const val MAX_LIMIT = 2_000
    }
}

/** Centralized permission policy, also kept independently testable. */
internal object MediaPermissionPolicy {
    fun requiredPermissions(kind: MediaKind, sdkInt: Int): Set<String> {
        if (sdkInt <= Build.VERSION_CODES.S_V2) return setOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        return when (kind) {
            MediaKind.IMAGE -> if (sdkInt >= 34) {
                setOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            } else setOf(Manifest.permission.READ_MEDIA_IMAGES)
            MediaKind.VIDEO -> if (sdkInt >= 34) {
                setOf(Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            } else setOf(Manifest.permission.READ_MEDIA_VIDEO)
            MediaKind.AUDIO -> setOf(Manifest.permission.READ_MEDIA_AUDIO)
        }
    }

    fun hasAccess(context: Context, kind: MediaKind): Boolean {
        val sdk = Build.VERSION.SDK_INT
        if (sdk >= 34 && kind != MediaKind.AUDIO) {
            val fullPermission = if (kind == MediaKind.IMAGE) {
                Manifest.permission.READ_MEDIA_IMAGES
            } else Manifest.permission.READ_MEDIA_VIDEO
            return isGranted(context, fullPermission) ||
                isGranted(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        }
        return requiredPermissions(kind, sdk).all { isGranted(context, it) }
    }

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
