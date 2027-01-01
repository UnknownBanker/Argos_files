package com.argos.files.data

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import java.io.File

data class StorageLocation(
    val root: File,
    val label: String,
    val isPrimary: Boolean
)

class StorageLocationRepository(private val context: Context) {
    fun listLocations(): List<StorageLocation> {
        val primary = Environment.getExternalStorageDirectory().canonicalFile
        val candidates = LinkedHashMap<String, File>()
        candidates[primary.path] = primary

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val manager = context.getSystemService(StorageManager::class.java)
            manager?.storageVolumes.orEmpty().forEach { volume ->
                runCatching { volume.directory?.canonicalFile }.getOrNull()?.let { root ->
                    if (root.isDirectory) candidates[root.path] = root
                }
            }
        }

        val suffix = File(
            File(File("Android"), "data"),
            File(context.packageName, "files")
        ).path
        context.getExternalFilesDirs(null).orEmpty().filterNotNull().forEach { appDirectory ->
            val path = appDirectory.absolutePath
            val marker = File.separator + suffix
            if (path.endsWith(marker)) {
                val rootPath = path.removeSuffix(marker)
                val root = File(rootPath)
                runCatching { root.canonicalFile }.getOrNull()?.let {
                    if (it.isDirectory) candidates[it.path] = it
                }
            }
        }

        return candidates.values.map { root ->
            StorageLocation(
                root = root,
                label = if (root == primary) "Internal storage" else root.name.ifBlank { "External storage" },
                isPrimary = root == primary
            )
        }.sortedWith(compareBy<StorageLocation> { !it.isPrimary }.thenBy { it.label.lowercase() })
    }
}
