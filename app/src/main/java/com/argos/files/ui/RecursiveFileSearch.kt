package com.argos.files.ui

import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.Locale

internal fun matchesSearchQuery(name: String?, mimeType: String?, query: String): Boolean {
    val needle = query.trim().lowercase(Locale.ROOT)
    if (needle.isEmpty()) return false
    return name.orEmpty().lowercase(Locale.ROOT).contains(needle) ||
        mimeType.orEmpty().lowercase(Locale.ROOT).contains(needle)
}

/**
 * Searches a SAF folder tree without blocking the main thread.
 * A depth and result cap protect against unusually large or cyclic providers.
 */
internal suspend fun searchFilesRecursively(
    root: DocumentFile,
    query: String,
    maxDepth: Int = 64,
    maxResults: Int = 500
): List<DocumentFile> = withContext(Dispatchers.IO) {
    val needle = query.trim().lowercase(Locale.ROOT)
    if (needle.isEmpty() || maxDepth < 0 || maxResults <= 0) return@withContext emptyList()

    val matches = ArrayList<DocumentFile>()
    val visited = HashSet<String>()

    suspend fun visit(folder: DocumentFile, depth: Int) {
        currentCoroutineContext().ensureActive()
        if (depth > maxDepth || matches.size >= maxResults) return
        val key = folder.uri.toString()
        if (!visited.add(key)) return

        val entries = runCatching { folder.listFiles() }.getOrDefault(emptyArray())
        for (entry in entries) {
            currentCoroutineContext().ensureActive()
            if (matches.size >= maxResults) break
            if (matchesSearchQuery(entry.name, entry.type, needle)) matches += entry
            if (entry.isDirectory && depth < maxDepth && matches.size < maxResults) {
                visit(entry, depth + 1)
            }
        }
    }

    visit(root, 0)
    matches
}
