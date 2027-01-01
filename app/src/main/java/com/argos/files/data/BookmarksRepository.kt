package com.argos.files.data

import android.content.Context
import org.json.JSONArray
import java.io.File
import java.nio.file.Files

class BookmarksRepository(
    context: Context,
    private val rootProvider: () -> File,
    private val allowedRoots: List<File> = listOf(rootProvider())
) {
    private val preferences = context.getSharedPreferences("argos_bookmarks", Context.MODE_PRIVATE)

    fun contains(file: File): Boolean {
        val path = runCatching { file.canonicalPath }.getOrNull() ?: return false
        return loadPaths().contains(path)
    }

    fun toggle(file: File): Boolean {
        val safe = file.canonicalFile
        require(safe.exists() && allowedRoots.none { safe == it.canonicalFile } && isInsideStorage(safe)) {
            "Only items inside shared storage can be starred."
        }
        require(!Files.isSymbolicLink(file.toPath())) { "Symbolic links cannot be starred." }
        val paths = loadPaths().toMutableList()
        val added = if (safe.path in paths) {
            paths.remove(safe.path)
            false
        } else {
            paths.add(0, safe.path)
            true
        }
        preferences.edit().putString(KEY_PATHS, JSONArray(paths.distinct().take(MAX_BOOKMARKS)).toString()).apply()
        return added
    }

    fun list(): List<FileEntry> = loadPaths().mapNotNull { path ->
        runCatching {
            val original = File(path)
            val file = original.canonicalFile
            if (allowedRoots.none { file == it.canonicalFile } && isInsideStorage(file) &&
                file.exists() && !Files.isSymbolicLink(original.toPath())
            ) FileEntry(file) else null
        }.getOrNull()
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
        preferences.edit().putString(KEY_PATHS, JSONArray(paths.take(MAX_BOOKMARKS)).toString()).apply()
    }

    fun remove(files: List<File>) {
        val removed = files.mapNotNull { runCatching { it.canonicalPath }.getOrNull() }
        val paths = loadPaths().filterNot { path ->
            removed.any { path == it || path.startsWith(it + File.separator) }
        }
        preferences.edit().putString(KEY_PATHS, JSONArray(paths).toString()).apply()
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
        const val MAX_BOOKMARKS = 200
    }
}
