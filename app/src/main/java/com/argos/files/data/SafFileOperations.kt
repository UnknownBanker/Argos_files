package com.argos.files.data

import android.content.ContentResolver
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * SAF-only file operations. These methods must run on an IO dispatcher.
 */
object SafFileOperations {

    fun rename(source: DocumentFile, requestedName: String): Boolean {
        val name = validateFileName(requestedName)
        val siblings = source.parentFile?.listFiles().orEmpty()
        require(siblings.none { it.uri != source.uri && it.name.equals(name, ignoreCase = true) }) {
            "A file or folder with this name already exists."
        }
        return source.renameTo(name)
    }

    fun delete(source: DocumentFile): Boolean = source.delete()

    suspend fun copy(
        resolver: ContentResolver,
        source: DocumentFile,
        destination: DocumentFile,
        onProgress: (copiedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
        replaceExisting: Boolean = false
    ): DocumentFile {
        require(destination.isDirectory && destination.canWrite()) { "The selected destination is not writable." }
        require(!replaceExisting || source.parentFile?.uri != destination.uri) {
            "An item cannot replace itself in its current folder."
        }
        require(!source.isDirectory || !isSameOrDescendant(source, destination)) {
            "A folder cannot be copied into itself."
        }
        val totalBytes = calculateTotalBytes(source)
        var copiedBytes = 0L
        var lastReportedBytes = 0L
        onProgress(0L, totalBytes)
        val result = copyEntry(resolver, source, destination, replaceExisting) { delta ->
            copiedBytes = (copiedBytes + delta).coerceAtMost(totalBytes)
            if (copiedBytes - lastReportedBytes >= 256 * 1024L) {
                lastReportedBytes = copiedBytes
                onProgress(copiedBytes, totalBytes)
            }
        } ?: error("Unable to copy: ${source.name.orEmpty()}")
        onProgress(totalBytes, totalBytes)
        return result
    }

    suspend fun move(
        resolver: ContentResolver,
        source: DocumentFile,
        destination: DocumentFile,
        onProgress: (copiedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
        replaceExisting: Boolean = false
    ): DocumentFile {
        require(!source.isDirectory || !isSameOrDescendant(source, destination)) {
            "A folder cannot be moved into itself."
        }
        // Moving an item into its current parent must be a no-op, not a copy-and-rename.
        if (source.parentFile?.uri == destination.uri) return source

        val copied = copy(resolver, source, destination, onProgress, replaceExisting)
        currentCoroutineContext().ensureActive()
        if (!source.delete()) error("The copy succeeded, but the original item could not be deleted. Check both copies.")
        return copied
    }

    private fun isSameOrDescendant(source: DocumentFile, destination: DocumentFile): Boolean {
        if (source.uri == destination.uri) return true

        // Prefer provider-aware parent traversal; Document IDs are opaque for many SAF providers.
        var ancestor: DocumentFile? = destination
        var depth = 0
        while (ancestor != null && depth < 256) {
            val current = ancestor ?: break
            if (current.uri == source.uri) return true
            ancestor = runCatching { current.parentFile }.getOrNull()
            depth++
        }
        // Fallback for providers whose DocumentFile implementation cannot expose parents.
        return runCatching {
            fun id(uri: android.net.Uri): String = if (uri.pathSegments.contains("document")) {
                DocumentsContract.getDocumentId(uri)
            } else DocumentsContract.getTreeDocumentId(uri)
            val sourceId = id(source.uri)
            val destinationId = id(destination.uri)
            destinationId == sourceId || destinationId.startsWith("$sourceId/")
        }.getOrDefault(false)
    }

    private suspend fun calculateTotalBytes(source: DocumentFile): Long {
        currentCoroutineContext().ensureActive()
        if (!source.isDirectory) return source.length().coerceAtLeast(0L)
        var total = 0L
        for (child in source.listFiles()) {
            currentCoroutineContext().ensureActive()
            val childBytes = calculateTotalBytes(child)
            total = if (Long.MAX_VALUE - total < childBytes) Long.MAX_VALUE else total + childBytes
        }
        return total
    }

    private suspend fun copyEntry(
        resolver: ContentResolver,
        source: DocumentFile,
        parent: DocumentFile,
        replaceExisting: Boolean,
        onBytesCopied: (Long) -> Unit
    ): DocumentFile? {
        currentCoroutineContext().ensureActive()
        val originalName = source.name ?: "New item"
        val collision = parent.listFiles().firstOrNull { it.name.equals(originalName, ignoreCase = true) }
        val backup = if (collision != null && replaceExisting) {
            val backupName = uniqueName(parent, "$originalName (Backup)", collision.isDirectory)
            require(collision.renameTo(backupName)) { "Unable to safely stage the existing item: $originalName" }
            parent.findFile(backupName) ?: error("Unable to locate the staged backup: $backupName")
        } else null
        val name = if (backup != null || collision == null) {
            originalName
        } else {
            uniqueName(parent, originalName, source.isDirectory)
        }

        if (source.isDirectory) {
            val target = parent.createDirectory(name) ?: run {
                if (backup != null && !backup.renameTo(originalName)) {
                    error("Unable to restore the previous item: ${backup.name}")
                }
                return null
            }
            try {
                for (child in source.listFiles()) {
                    currentCoroutineContext().ensureActive()
                    if (copyEntry(resolver, child, target, replaceExisting, onBytesCopied) == null) {
                        error("Unable to copy item: ${child.name.orEmpty()}")
                    }
                }
            } catch (cancelled: CancellationException) {
                deleteTree(target)
                if (backup != null && !backup.renameTo(originalName)) {
                    error("Copy cancelled; the previous item remains under the name ${backup.name}.")
                }
                throw cancelled
            } catch (_: Exception) {
                deleteTree(target)
                if (backup != null && !backup.renameTo(originalName)) {
                    error("Copy failed; the previous item remains under the name ${backup.name}.")
                }
                return null
            }
            if (backup != null && !backup.delete()) {
                error("Replacement copied, but the previous item remains as ${backup.name}.")
            }
            return target
        }

        val target = parent.createFile(source.type ?: "application/octet-stream", name) ?: run {
            if (backup != null && !backup.renameTo(originalName)) {
                error("Unable to restore the previous item: ${backup.name}")
            }
            return null
        }
        val copied = try {
            resolver.openInputStream(source.uri)?.use { input ->
                resolver.openOutputStream(target.uri, "w")?.use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        onBytesCopied(count.toLong())
                    }
                } ?: error("Unable to open destination.")
            } ?: error("Unable to open source.")
            true
        } catch (cancelled: CancellationException) {
            target.delete()
            if (backup != null && !backup.renameTo(originalName)) {
                error("Copy cancelled; the previous item remains under the name ${backup.name}.")
            }
            throw cancelled
        } catch (_: Exception) {
            false
        }
        if (!copied) {
            target.delete()
            if (backup != null && !backup.renameTo(originalName)) {
                error("Copy failed; the previous item remains under the name ${backup.name}.")
            }
            return null
        }
        if (backup != null && !backup.delete()) {
            error("Replacement copied, but the previous item remains as ${backup.name}.")
        }
        return target
    }

    private fun deleteTree(document: DocumentFile) {
        if (document.isDirectory) runCatching { document.listFiles().forEach { deleteTree(it) } }
        document.delete()
    }

    private fun uniqueName(parent: DocumentFile, original: String, directory: Boolean): String {
        val existing = parent.listFiles().mapNotNull { it.name }.toSet()
        if (existing.none { it.equals(original, ignoreCase = true) }) return original
        val dot = original.lastIndexOf('.')
        val hasExtension = !directory && dot > 0
        val base = if (hasExtension) original.substring(0, dot) else original
        val extension = if (hasExtension) original.substring(dot) else ""
        var index = 1
        while (true) {
            val candidate = "$base (Copy $index)$extension"
            if (existing.none { it.equals(candidate, ignoreCase = true) }) return candidate
            index++
        }
    }
}

/** Validates and normalizes a user-provided file or folder name. */
internal fun validateFileName(requestedName: String): String {
    val name = requestedName.trim()
    require(name.isNotEmpty() && name != "." && name != "..") { "Enter a valid name." }
    require('/' !in name && '\\' !in name && name.none { it.isISOControl() }) {
        "The name contains invalid characters."
    }
    return name
}
