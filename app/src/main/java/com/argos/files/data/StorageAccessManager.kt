package com.argos.files.data

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import androidx.core.content.FileProvider
import java.io.File

internal data class StorageLocation(val name: String, val root: File, val isPrimary: Boolean, val isRemovable: Boolean)

internal object StorageAccessManager {
    @Suppress("NewApi")
    fun hasAllFilesAccess(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()
    @Suppress("DEPRECATION")
    fun primarySharedStorageRoot(): File = Environment.getExternalStorageDirectory()
    fun appPrivateRoot(context: Context): File = context.filesDir

    @Suppress("NewApi")
    fun availableSharedVolumes(context: Context): List<StorageLocation> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !hasAllFilesAccess()) return emptyList()
        val manager = context.getSystemService(StorageManager::class.java) ?: return emptyList()
        return manager.storageVolumes.mapNotNull { volume ->
            val state = volume.state
            if (state != Environment.MEDIA_MOUNTED && state != Environment.MEDIA_MOUNTED_READ_ONLY) return@mapNotNull null
            val root = runCatching { volume.directory }.getOrNull() ?: return@mapNotNull null
            if (!root.exists() || !root.isDirectory || !root.canRead()) return@mapNotNull null
            StorageLocation(
                name = runCatching { volume.getDescription(context) }.getOrDefault(root.name),
                root = root,
                isPrimary = volume.isPrimary,
                isRemovable = volume.isRemovable
            )
        }.distinctBy { runCatching { it.root.canonicalPath }.getOrDefault(it.root.absolutePath) }
            .sortedWith(compareByDescending<StorageLocation> { it.isPrimary }.thenBy { it.name.lowercase() })
    }

    fun shareableUri(context: Context, uri: Uri): Uri {
        if (uri.scheme != "file") return uri
        val path = uri.path ?: error("The selected file path is unavailable.")
        return FileProvider.getUriForFile(context, context.packageName + ".fileprovider", File(path))
    }
}
