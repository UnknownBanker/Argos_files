package com.argos.files.data

import android.content.ContentResolver
import android.provider.DocumentsContract
import android.net.Uri
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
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
        replaceExisting: Boolean = false,
        skipExisting: Boolean = false,
        skippedSourceUris: MutableSet<Uri>? = null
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
        val result = copyEntry(resolver, source, destination, replaceExisting, skipExisting, skippedSourceUris) { delta ->
            val updatedBytes = if (Long.MAX_VALUE - copiedBytes < delta) Long.MAX_VALUE else copiedBytes + delta
            copiedBytes = if (totalBytes > 0L) updatedBytes.coerceAtMost(totalBytes) else updatedBytes
            if (copiedBytes - lastReportedBytes >= 256 * 1024L) {
                lastReportedBytes = copiedBytes
                onProgress(copiedBytes, totalBytes)
            }
        } ?: error("Unable to copy: ${source.name.orEmpty()}")
        onProgress(if (totalBytes > 0L) totalBytes else copiedBytes, totalBytes)
        return result
    }

    suspend fun move(
        resolver: ContentResolver,
        source: DocumentFile,
        destination: DocumentFile,
        onProgress: (copiedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
        replaceExisting: Boolean = false,
        skipExisting: Boolean = false
    ): DocumentFile {
        require(!source.isDirectory || !isSameOrDescendant(source, destination)) {
            "A folder cannot be moved into itself."
        }
        if (source.parentFile?.uri == destination.uri) return source

        val skippedSourceUris = mutableSetOf<Uri>()
        val copied = copy(
            resolver, source, destination, onProgress,
            replaceExisting, skipExisting, skippedSourceUris
        )
        currentCoroutineContext().ensureActive()
        if (skipExisting) {
            pruneMovedSource(source, skippedSourceUris)
        } else if (!source.delete()) {
            error("The copy succeeded, but the original item could not be deleted: ${source.name.orEmpty()}")
        }
        return copied
    }

    /**
     * Delete only source entries that were successfully copied. Skipped entries and
     * their required parent folders remain in place, preventing data loss on moves.
     */
    private suspend fun pruneMovedSource(source: DocumentFile, skippedSourceUris: Set<Uri>) {
        currentCoroutineContext().ensureActive()
        if (source.uri in skippedSourceUris) return
        if (source.isDirectory) {
            for (child in source.listFiles()) {
                pruneMovedSource(child, skippedSourceUris)
            }
            if (source.listFiles().isEmpty() && !source.delete()) {
                error("The copy succeeded, but an empty original folder could not be deleted: ${source.name.orEmpty()}")
            }
        } else if (!source.delete()) {
            error("The copy succeeded, but the original item could not be deleted: ${source.name.orEmpty()}")
        }
    }

    private fun isSameOrDescendant(source: DocumentFile, destination: DocumentFile): Boolean {
        if (source.uri == destination.uri) return true
        var ancestor: DocumentFile? = destination
        var depth = 0
        while (ancestor != null && depth < 256) {
            val current = ancestor
            if (current.uri == source.uri) return true
            ancestor = runCatching { current.parentFile }.getOrNull()
            depth++
        }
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
        skipExisting: Boolean,
        skippedSourceUris: MutableSet<Uri>?,
        onBytesCopied: (Long) -> Unit
    ): DocumentFile? {
        currentCoroutineContext().ensureActive()
        val originalName = source.name ?: "New item"
        val collision = parent.listFiles().firstOrNull { it.name.equals(originalName, ignoreCase = true) }
        if (collision != null && skipExisting) {
            skippedSourceUris?.add(source.uri)
            return collision
        }
        val backup = if (collision != null && replaceExisting) {
            stageExistingItem(parent, collision, originalName)
        } else null
        val name = if (backup != null || collision == null) {
            originalName
        } else {
            uniqueName(parent, originalName, source.isDirectory)
        }

        if (source.isDirectory) {
            val target = try {
                parent.createDirectory(name)
            } catch (error: Exception) {
                restoreBackup(backup, originalName, "Unable to create replacement")
                throw error
            } ?: run {
                restoreBackup(backup, originalName)
                return null
            }
            try {
                for (child in source.listFiles()) {
                    currentCoroutineContext().ensureActive()
                    if (copyEntry(resolver, child, target, replaceExisting, skipExisting, skippedSourceUris, onBytesCopied) == null) {
                        error("Unable to copy item: ${child.name.orEmpty()}")
                    }
                }
            } catch (cancelled: CancellationException) {
                deleteTree(target)
                restoreBackup(backup, originalName, "Copy cancelled")
                throw cancelled
            } catch (_: Exception) {
                deleteTree(target)
                restoreBackup(backup, originalName, "Copy failed")
                return null
            }
            if (backup != null && !backup.delete()) {
                error("Replacement copied, but the previous item remains as ${backup.name}.")
            }
            return target
        }

        val target = try {
            parent.createFile(source.type ?: "application/octet-stream", name)
        } catch (error: Exception) {
            restoreBackup(backup, originalName, "Unable to create replacement")
            throw error
        } ?: run {
            restoreBackup(backup, originalName)
            return null
        }
        val copied = try {
            openInput(resolver, source.uri)?.use { input ->
                openOutput(resolver, target.uri)?.use { output ->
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
            restoreBackup(backup, originalName, "Copy cancelled")
            throw cancelled
        } catch (_: Exception) {
            false
        }
        if (!copied) {
            target.delete()
            restoreBackup(backup, originalName, "Copy failed")
            return null
        }
        if (backup != null && !backup.delete()) {
            error("Replacement copied, but the previous item remains as ${backup.name}.")
        }
        return target
    }

    /**
     * Stage the old entry before replacement. If the provider renames it but cannot
     * resolve the renamed entry, make a best-effort restoration before failing.
     */
    private fun stageExistingItem(
        parent: DocumentFile,
        collision: DocumentFile,
        originalName: String
    ): DocumentFile {
        val backupName = uniqueName(parent, "$originalName (Backup)", collision.isDirectory)
        require(collision.renameTo(backupName)) {
            "Unable to safely stage the existing item: $originalName"
        }
        return parent.findFile(backupName) ?: run {
            if (!collision.renameTo(originalName)) {
                error("Unable to locate or restore the staged item. Its backup name may be $backupName.")
            }
            error("Unable to locate the staged item; the original item was restored.")
        }
    }

    private fun restoreBackup(backup: DocumentFile?, originalName: String, reason: String = "Operation failed") {
        if (backup != null && !backup.renameTo(originalName)) {
            error("$reason; the previous item remains under the name ${backup.name}.")
        }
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

private fun openInput(resolver: ContentResolver, uri: Uri) =
    if (uri.scheme == "file") uri.path?.let { FileInputStream(File(it)) }
    else resolver.openInputStream(uri)

private fun openOutput(resolver: ContentResolver, uri: Uri) =
    if (uri.scheme == "file") uri.path?.let { FileOutputStream(File(it), false) }
    else resolver.openOutputStream(uri, "w")

/** Validates and normalizes a user-provided file or folder name. */
internal fun validateFileName(requestedName: String): String {
    val name = requestedName.trim()
    require(name.isNotEmpty() && name != "." && name != "..") { "Enter a valid name." }
    require('/' !in name && '\\' !in name && name.none { it.isISOControl() }) {
        "The name contains invalid characters."
    }
    return name
}
