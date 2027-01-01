package com.argos.files.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.file.Files

data class RecentFileHistoryEntry(
    val file: FileEntry,
    val openedAt: Long
)

private data class StoredHistoryEntry(
    val path: String,
    val openedAt: Long
)

class RecentFilesRepository(
    context: Context,
    rootProvider: () -> File,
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
        val openedAt = System.currentTimeMillis()
        val history = loadHistoryRecords().filterNot { it.path == safe.path }.toMutableList()
        history.add(0, StoredHistoryEntry(safe.path, openedAt))
        preferences.edit()
            .putString(KEY_PATHS, JSONArray(paths.take(MAX_RECENTS)).toString())
            .putString(KEY_HISTORY, encodeHistory(history.take(MAX_HISTORY)))
            .apply()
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
        val history = loadHistoryRecords().map { entry ->
            val path = when {
                entry.path == oldPath -> newPath
                entry.path.startsWith(oldPrefix) -> newPath + entry.path.removePrefix(oldPath)
                else -> entry.path
            }
            entry.copy(path = path)
        }.distinctBy { it.path }
        preferences.edit()
            .putString(KEY_PATHS, JSONArray(paths.take(MAX_RECENTS)).toString())
            .putString(KEY_HISTORY, encodeHistory(history.take(MAX_HISTORY)))
            .apply()
    }

    fun remove(files: List<File>) {
        val removed = files.mapNotNull { runCatching { it.canonicalPath }.getOrNull() }
        fun isRemoved(path: String) = removed.any { path == it || path.startsWith(it + File.separator) }
        val paths = loadPaths().filterNot(::isRemoved)
        val history = loadHistoryRecords().filterNot { isRemoved(it.path) }
        preferences.edit()
            .putString(KEY_PATHS, JSONArray(paths).toString())
            .putString(KEY_HISTORY, encodeHistory(history))
            .apply()
    }

    fun clear() {
        preferences.edit().remove(KEY_PATHS).remove(KEY_HISTORY).apply()
    }

    fun list(): List<FileEntry> = loadPaths().mapNotNull { path ->
        resolveFile(path)?.let(::FileEntry)
    }

    fun history(): List<RecentFileHistoryEntry> = loadHistoryRecords().mapNotNull { stored ->
        resolveFile(stored.path)?.let { file ->
            RecentFileHistoryEntry(FileEntry(file), stored.openedAt)
        }
    }

    private fun resolveFile(path: String): File? = runCatching {
        val original = File(path)
        val file = original.canonicalFile
        if (isInsideStorage(file) && file.isFile && !Files.isSymbolicLink(original.toPath())) file else null
    }.getOrNull()

    private fun loadPaths(): List<String> = runCatching {
        val json = JSONArray(preferences.getString(KEY_PATHS, "[]"))
        (0 until json.length()).mapNotNull { index -> json.optString(index).takeIf { it.isNotBlank() } }
    }.getOrDefault(emptyList())

    private fun loadHistoryRecords(): List<StoredHistoryEntry> = runCatching {
        val json = JSONArray(preferences.getString(KEY_HISTORY, "[]"))
        (0 until json.length()).mapNotNull { index ->
            val item = json.optJSONObject(index) ?: return@mapNotNull null
            val path = item.optString("path").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            StoredHistoryEntry(path, item.optLong("openedAt"))
        }
    }.getOrDefault(emptyList())

    private fun encodeHistory(entries: List<StoredHistoryEntry>): String =
        JSONArray().apply {
            entries.forEach { entry ->
                put(JSONObject().put("path", entry.path).put("openedAt", entry.openedAt))
            }
        }.toString()

    private fun isInsideStorage(file: File): Boolean =
        allowedRoots.any { root ->
            val canonicalRoot = root.canonicalFile
            file == canonicalRoot || file.toPath().startsWith(canonicalRoot.toPath())
        }

    private companion object {
        const val KEY_PATHS = "paths"
        const val KEY_HISTORY = "history"
        const val MAX_RECENTS = 30
        const val MAX_HISTORY = 500
    }
}
