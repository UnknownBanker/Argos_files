package com.argos.files.data

import android.content.ContentResolver
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.URLConnection
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import java.util.Locale

/**
 * ZIP archive operations for SAF and file-backed DocumentFile instances.
 *
 * Call from an IO dispatcher. Extraction rejects unsafe entry paths before writing
 * anything from that entry, preventing ZIP Slip path traversal.
 */
internal data class ZipArchiveEntryInfo(val index: Int, val name: String, val isDirectory: Boolean, val sizeBytes: Long)

internal object ZipArchiveOperations {
    suspend fun listArchiveEntries(resolver: ContentResolver, archive: DocumentFile): List<ZipArchiveEntryInfo> {
        require(!archive.isDirectory) { "Select a ZIP file." }
        val input = openInput(resolver, archive.uri) ?: throw IOException("Unable to open the ZIP archive.")
        val entries = mutableListOf<ZipArchiveEntryInfo>()
        ZipInputStream(BufferedInputStream(input)).use { stream ->
            var entryIndex = 0
            while (true) {
                currentCoroutineContext().ensureActive()
                val entry = stream.nextEntry ?: break
                val safeName = normalizeArchiveEntryPath(entry.name)
                var entrySize = 0L
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = stream.read(buffer)
                    if (count < 0) break
                    entrySize = saturatedAdd(entrySize, count.toLong())
                }
                entries += ZipArchiveEntryInfo(
                    entryIndex++,
                    safeName,
                    entry.isDirectory || safeName.endsWith("/"),
                    if (entry.isDirectory || safeName.endsWith("/")) 0L else entrySize
                )
                stream.closeEntry()
            }
        }
        return entries
    }

    suspend fun createArchive(
        resolver: ContentResolver,
        sources: List<DocumentFile>,
        destination: DocumentFile,
        requestedName: String,
        onProgress: (copiedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): DocumentFile {
        require(sources.isNotEmpty()) { "Select at least one item to archive." }
        require(destination.isDirectory && destination.canWrite()) {
            "The selected destination is not writable."
        }
        val cleanName = validateFileName(requestedName).let {
            if (it.endsWith(".zip", ignoreCase = true)) it else "$it.zip"
        }
        val archiveName = uniqueName(destination, cleanName)
        val archive = destination.createFile("application/zip", archiveName)
            ?: error("Unable to create the ZIP archive.")

        try {
            var totalBytes = 0L
            for (source in sources) {
                currentCoroutineContext().ensureActive()
                totalBytes = saturatedAdd(totalBytes, calculateTotalBytes(source, archive.uri))
            }
            var copiedBytes = 0L
            var lastReportedBytes = 0L
            onProgress(0L, totalBytes)
            ZipOutputStream(BufferedOutputStream(openOutput(resolver, archive.uri)
                ?: error("Unable to open the archive for writing."))).use { zip ->
                val usedNames = mutableSetOf<String>()
                for (source in sources) {
                    currentCoroutineContext().ensureActive()
                    val baseName = source.name?.takeIf { it.isNotBlank() } ?: "Unnamed item"
                    val entryName = uniqueArchiveRootName(baseName, usedNames, source.isDirectory)
                    addEntry(resolver, source, entryName, archive.uri, zip) { delta ->
                        copiedBytes = saturatedAdd(copiedBytes, delta)
                        if (copiedBytes - lastReportedBytes >= PROGRESS_INTERVAL) {
                            lastReportedBytes = copiedBytes
                            onProgress(copiedBytes, totalBytes)
                        }
                    }
                }
            }
            onProgress(copiedBytes, totalBytes)
            return archive
        } catch (cancelled: CancellationException) {
            archive.delete()
            throw cancelled
        } catch (error: Exception) {
            archive.delete()
            throw error
        }
    }

    suspend fun extractArchive(
        resolver: ContentResolver,
        archive: DocumentFile,
        destination: DocumentFile,
        selectedEntries: Set<Int>? = null,
        onFileExtracted: (entryIndex: Int, entryPath: String, file: DocumentFile) -> Unit = { _, _, _ -> },
        onProgress: (copiedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): Int {
        require(!archive.isDirectory) { "Select a ZIP file." }
        require(selectedEntries == null || selectedEntries.isNotEmpty()) {
            "Select at least one archive entry."
        }
        require(destination.isDirectory && destination.canWrite()) {
            "The selected destination is not writable."
        }

        var extractedEntries = 0
        var extractedBytes = 0L
        onProgress(0L, 0L)
        val input = openInput(resolver, archive.uri)
            ?: error("Unable to open the ZIP archive.")
        ZipInputStream(BufferedInputStream(input)).use { zip ->
            var entryIndex = 0
            while (true) {
                currentCoroutineContext().ensureActive()
                val entry = zip.nextEntry ?: break
                val currentEntryIndex = entryIndex++
                val safePath = normalizeArchiveEntryPath(entry.name)
                val isDirectoryEntry = entry.isDirectory || safePath.endsWith("/")
                val selected = selectedEntries == null || currentEntryIndex in selectedEntries
                if (!selected) {
                    zip.closeEntry()
                    continue
                }
                val segments = safePath.removeSuffix("/").split('/')
                var parent = destination
                for (directoryName in segments.dropLast(1)) {
                    parent = findOrCreateDirectory(parent, directoryName)
                }
                val leaf = segments.last()
                if (isDirectoryEntry) {
                    findOrCreateDirectory(parent, leaf)
                    extractedEntries++
                } else {
                    val mimeType = URLConnection.guessContentTypeFromName(leaf)
                        ?: "application/octet-stream"
                    val targetName = uniqueName(parent, leaf)
                    val target = parent.createFile(mimeType, targetName)
                        ?: throw IOException("Unable to create extracted file: $targetName")
                    try {
                        val output = openOutput(resolver, target.uri)
                            ?: throw IOException("Unable to write extracted file: $targetName")
                        output.use {
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val count = zip.read(buffer)
                                if (count < 0) break
                                it.write(buffer, 0, count)
                                extractedBytes = saturatedAdd(extractedBytes, count.toLong())
                                onProgress(extractedBytes, 0L)
                            }
                        }
                        extractedEntries++
                        onFileExtracted(currentEntryIndex, safePath, target)
                    } catch (cancelled: CancellationException) {
                        target.delete()
                        throw cancelled
                    } catch (error: Exception) {
                        target.delete()
                        throw error
                    }
                }
                zip.closeEntry()
            }
        }
        return extractedEntries
    }

    private suspend fun calculateTotalBytes(source: DocumentFile, excludedUri: Uri): Long {
        currentCoroutineContext().ensureActive()
        if (source.uri == excludedUri) return 0L
        if (!source.isDirectory) return source.length().coerceAtLeast(0L)
        var total = 0L
        for (child in source.listFiles()) {
            total = saturatedAdd(total, calculateTotalBytes(child, excludedUri))
        }
        return total
    }

    private suspend fun addEntry(
        resolver: ContentResolver,
        source: DocumentFile,
        entryName: String,
        excludedUri: Uri,
        zip: ZipOutputStream,
        onBytesCopied: (Long) -> Unit
    ) {
        currentCoroutineContext().ensureActive()
        if (source.uri == excludedUri) return
        if (source.isDirectory) {
            val directoryName = if (entryName.endsWith("/")) entryName else "$entryName/"
            zip.putNextEntry(ZipEntry(directoryName).apply {
                source.lastModified().takeIf { it > 0L }?.let { time = it }
            })
            zip.closeEntry()
            val usedNames = mutableSetOf<String>()
            for (child in source.listFiles()) {
                currentCoroutineContext().ensureActive()
                val childName = child.name?.takeIf { it.isNotBlank() } ?: "Unnamed item"
                val safeChildName = uniqueArchiveRootName(childName, usedNames, child.isDirectory)
                addEntry(resolver, child, "$directoryName$safeChildName", excludedUri, zip, onBytesCopied)
            }
        } else {
            zip.putNextEntry(ZipEntry(entryName).apply {
                source.lastModified().takeIf { it > 0L }?.let { time = it }
            })
            val input = openInput(resolver, source.uri)
                ?: throw IOException("Unable to read source: ${source.name.orEmpty()}")
            input.use {
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = it.read(buffer)
                    if (count < 0) break
                    zip.write(buffer, 0, count)
                    onBytesCopied(count.toLong())
                }
            }
            zip.closeEntry()
        }
    }

    private fun findOrCreateDirectory(parent: DocumentFile, requestedName: String): DocumentFile {
        val children = parent.listFiles()
        val existing = children.firstOrNull { it.name.equals(requestedName, ignoreCase = true) }
        if (existing?.isDirectory == true) return existing
        if (existing == null) {
            return parent.createDirectory(requestedName)
                ?: throw IOException("Unable to create folder: $requestedName")
        }

        var index = 1
        while (true) {
            val candidate = "$requestedName (Copy $index)"
            val collision = children.firstOrNull { it.name.equals(candidate, ignoreCase = true) }
            if (collision?.isDirectory == true) return collision
            if (collision == null) {
                return parent.createDirectory(candidate)
                    ?: throw IOException("Unable to create folder: $candidate")
            }
            index++
        }
    }

    private fun uniqueName(parent: DocumentFile, requestedName: String): String {
        val existing = parent.listFiles().mapNotNull { it.name }.toSet()
        if (existing.none { it.equals(requestedName, ignoreCase = true) }) return requestedName
        val dot = requestedName.lastIndexOf('.')
        val hasExtension = dot > 0
        val base = if (hasExtension) requestedName.substring(0, dot) else requestedName
        val extension = if (hasExtension) requestedName.substring(dot) else ""
        var index = 1
        while (true) {
            val candidate = "$base (Copy $index)$extension"
            if (existing.none { it.equals(candidate, ignoreCase = true) }) return candidate
            index++
        }
    }

    private fun uniqueArchiveRootName(
        requestedName: String,
        usedNames: MutableSet<String>,
        directory: Boolean
    ): String {
        val suffix = if (directory) "/" else ""
        val key = requestedName.removeSuffix("/").lowercase(Locale.ROOT)
        if (usedNames.add(key)) return requestedName.removeSuffix("/") + suffix
        val dot = if (directory) -1 else requestedName.lastIndexOf('.')
        val hasExtension = dot > 0
        val base = if (hasExtension) requestedName.substring(0, dot) else requestedName.removeSuffix("/")
        val extension = if (hasExtension) requestedName.substring(dot) else ""
        var index = 1
        while (true) {
            val candidate = "$base (Copy $index)$extension"
            if (usedNames.add(candidate.lowercase(Locale.ROOT))) return candidate + suffix
            index++
        }
    }

    private fun openInput(resolver: ContentResolver, uri: Uri) =
        if (uri.scheme == "file") uri.path?.let { FileInputStream(File(it)) }
        else resolver.openInputStream(uri)

    private fun openOutput(resolver: ContentResolver, uri: Uri) =
        if (uri.scheme == "file") uri.path?.let { FileOutputStream(File(it), false) }
        else resolver.openOutputStream(uri, "w")

    private fun saturatedAdd(left: Long, right: Long): Long =
        if (right > 0L && Long.MAX_VALUE - left < right) Long.MAX_VALUE else left + right

    private const val PROGRESS_INTERVAL = 256 * 1024L
}

/**
 * Returns a normalized ZIP entry path or throws for an unsafe path.
 * Only ZIP's forward-slash separator is accepted; absolute and parent paths are rejected.
 */
internal fun normalizeArchiveEntryPath(rawPath: String): String {
    require(rawPath.isNotEmpty()) { "The archive contains an empty entry path." }
    require(!rawPath.startsWith('/') && !rawPath.startsWith('\\')) {
        "The archive contains an absolute path."
    }
    require('\\' !in rawPath && '\u0000' !in rawPath) {
        "The archive contains an invalid path."
    }
    require(!Regex("^[A-Za-z]:").containsMatchIn(rawPath)) {
        "The archive contains a drive-qualified path."
    }
    val isDirectory = rawPath.endsWith('/')
    val segments = rawPath.removeSuffix("/").split('/')
    require(segments.isNotEmpty() && segments.all { it.isNotEmpty() && it != "." && it != ".." }) {
        "The archive contains a path traversal entry."
    }
    segments.forEach { validateFileName(it) }
    return segments.joinToString("/") + if (isDirectory) "/" else ""
}


internal fun expandSelectedArchiveEntryIndices(
    entries: List<ZipArchiveEntryInfo>,
    selectedIndices: Set<Int>
): Set<Int> {
    val selectedDirectories = entries
        .filter { it.index in selectedIndices && it.isDirectory }
        .map { it.name }
    return entries.asSequence()
        .filter { entry -> entry.index in selectedIndices || selectedDirectories.any { directory -> entry.name.startsWith(directory) } }
        .map { it.index }
        .toSet()
}
