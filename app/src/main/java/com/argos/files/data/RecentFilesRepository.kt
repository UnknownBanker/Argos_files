package com.argos.files.data

import android.content.Context
import org.json.JSONArray
import java.io.File
import java.nio.file.Files

class RecentFilesRepository(
    context: Context,
    private val rootProvider: () -> File,
    private val allowedRoots: List<File> = listOf(rootProvider())
) {
    private val preferences = context.getSharedPreferences("argos_recent_files", Context.MODE_PRIVATE)

    fun record(file: File) {
        val safe = file.canonicalFile
        require(safe.isFile && isInsideStorage(safe) && !Files.isSymbolicLink(file.toPath())) {
            "Only files inside shared storage can be added to recents."
        }
        val paths = loadPaths().filterNot { it == safe.path }.toMutableList()
        paths.add(0, safe.path)
        preferences.edit().putString(KEY_PATHS, JSONArray(paths.take(MAX_RECENTS)).toString()).apply()
    }

    fun replace(oldFile: File, newFile: File) {
        val oldPath = runCatching { oldFile.canonicalPath }.getOrNull() ?: return
        val newPath = runCatching { newFile.canonicalPath }.getOrNull() ?: return
        val oldPrefix = oldPath + File.separator
        val paths = loadPaths().map { path ->
            when {
                path == oldPath -> newPath
                path.startsWith(oldPrefix) -> newPath + path.removePrefix(oldPath)
                else -> path
            }
        }.distinct()
        preferences.edit().putString(KEY_PATHS, JSONArray(paths.take(MAX_RECENTS)).toString()).apply()
    }

    fun remove(files: List<File>) {
        val removed = files.mapNotNull { runCatching { it.canonicalPath }.getOrNull() }
        val paths = loadPaths().filterNot { path ->
            removed.any { path == it || path.startsWith(it + File.separator) }
        }
        preferences.edit().putString(KEY_PATHS, JSONArray(paths).toString()).apply()
    }

    fun list(): List<FileEntry> = loadPaths().mapNotNull { path ->
        runCatching {
            val file = File(path).canonicalFile
            if (isInsideStorage(file) && file.isFile && !Files.isSymbolicLink(File(path).toPath())) {
                FileEntry(file)
            } else null
        }.getOrNull()
    }

    private fun loadPaths(): List<String> = runCatching {
        val json = JSONArray(preferences.getString(KEY_PATHS, "[]"))
        (0 until json.length()).mapNotNull { index -> json.optString(index).takeIf { it.isNotBlank() } }
    }.getOrDefault(emptyList())

    private fun isInsideStorage(file: File): Boolean =
        allowedRoots.any { root ->
            val canonicalRoot = root.canonicalFile
            file == canonicalRoot || file.toPath().startsWith(canonicalRoot.toPath())
        }

    private companion object {
        const val KEY_PATHS = "paths"
        const val MAX_RECENTS = 30
    }
}
