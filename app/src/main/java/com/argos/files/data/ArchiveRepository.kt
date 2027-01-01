package com.argos.files.data

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import java.util.zip.ZipFile

data class ArchiveEntry(
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val compressedSizeBytes: Long
)

class ArchiveRepository private constructor(
    private val rootProvider: () -> File,
    private val allowedRootsProvider: () -> List<File>
) {
    constructor(rootProvider: () -> File) : this(rootProvider, { listOf(rootProvider()) })

    constructor(rootProvider: () -> File, allowedRoots: List<File>) : this(rootProvider, { allowedRoots })

    private val root: File get() = rootProvider().canonicalFile
    private val roots: List<File> get() = allowedRootsProvider().map { it.canonicalFile }.distinct()

    fun createZip(
        sources: List<File>,
        destinationDirectory: File,
        archiveName: String,
        onProgress: (completedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): File {
        require(sources.isNotEmpty()) { "Select at least one item to compress." }
        val destination = requireDirectory(destinationDirectory)
        val safeName = validateArchiveName(archiveName)
        val archive = File(destination, if (safeName.endsWith(".zip", true)) safeName else "$safeName.zip")
        require(!archive.exists()) { "An archive with this name already exists." }

        val requested = sources.map { requireItem(it) }
        val safeSources = requested.filterNot { candidate ->
            requested.any { parent ->
                parent != candidate && candidate.toPath().startsWith(parent.toPath())
            }
        }
        require(safeSources.map { it.name }.distinct().size == safeSources.size) {
            "Selected items contain duplicate names."
        }
        safeSources.forEach { source ->
            require(!source.isDirectory || !destination.toPath().startsWith(source.toPath())) {
                "An archive cannot be created inside a selected source folder."
            }
        }

        val totalBytes = safeSources.sumOf(::treeSizeBytes).coerceAtLeast(1L)
        var completedBytes = 0L
        onProgress(0L, totalBytes)
        try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(archive))).use { zip ->
                safeSources.forEach { source ->
                    completedBytes = addToZip(zip, source, source.name, completedBytes, totalBytes, onProgress)
                }
            }
            onProgress(totalBytes, totalBytes)
        } catch (error: Exception) {
            archive.delete()
            throw error
        }
        return archive
    }

    fun listEntries(archive: File): List<ArchiveEntry> {
        val source = requireItem(archive)
        require(source.isFile && source.extension.equals("zip", ignoreCase = true)) {
            "Select a ZIP archive."
        }
        return ZipFile(source).use { zip ->
            val entries = zip.entries()
            val names = HashSet<String>()
            var count = 0
            var expandedBytes = 0L
            buildList {
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    count++
                    require(count <= MAX_ENTRIES) { "The archive contains too many entries." }
                    if (entry.size > 0) {
                        require(entry.size <= MAX_UNCOMPRESSED_BYTES - expandedBytes) {
                            "The archive is too large to browse."
                        }
                        expandedBytes += entry.size
                    }
                    if (entry.name.isNotBlank()) {
                        require(names.add(entry.name)) { "This archive contains duplicate entry names." }
                        add(ArchiveEntry(entry.name, entry.isDirectory, entry.size, entry.compressedSize))
                    }
                }
            }.sortedWith(compareBy<ArchiveEntry> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        }
    }

    fun extractEntry(
        archive: File,
        entryName: String,
        destinationDirectory: File,
        onProgress: (completedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): File {
        val source = requireItem(archive)
        require(source.isFile && source.extension.equals("zip", ignoreCase = true)) { "Select a ZIP archive." }
        val destinationRoot = requireDirectory(destinationDirectory)
        return ZipFile(source).use { zip ->
            val entry = zip.getEntry(entryName) ?: throw IllegalArgumentException("This archive entry no longer exists.")
            val output = File(destinationRoot, entry.name).canonicalFile
            require(output != destinationRoot && output.toPath().startsWith(destinationRoot.toPath())) {
                "The archive contains an unsafe file path."
            }
            require(!output.exists()) { "An item with this name already exists." }
            val totalBytes = entry.size.coerceAtLeast(1L)
            var completedBytes = 0L
            onProgress(0L, totalBytes)
            if (entry.isDirectory) {
                check(output.mkdirs()) { "Could not create the extracted folder." }
            } else {
                val parent = output.parentFile ?: throw IllegalArgumentException("Invalid archive entry.")
                check(parent.isDirectory || parent.mkdirs()) { "Could not create an extracted folder." }
                try {
                    zip.getInputStream(entry).use { input ->
                        FileOutputStream(output).use { target ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            var total = 0L
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= MAX_UNCOMPRESSED_BYTES) { "The archive entry is too large to extract." }
                                target.write(buffer, 0, count)
                                completedBytes += count
                                onProgress(completedBytes.coerceAtMost(totalBytes), totalBytes)
                            }
                        }
                    }
                } catch (failure: Exception) {
                    output.delete()
                    throw failure
                }
            }
            onProgress(totalBytes, totalBytes)
            output
        }
    }

    fun extractToNewFolder(
        archive: File,
        onProgress: (completedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): File {
        val source = requireItem(archive)
        require(source.isFile && source.extension.equals("zip", ignoreCase = true)) {
            "Select a ZIP archive."
        }
        val destination = File(source.parentFile ?: root, source.nameWithoutExtension)
        require(!destination.exists()) { "The extraction folder already exists." }
        check(destination.mkdir()) { "Could not create the extraction folder." }
        return try {
            val totalBytes = ZipFile(source).use { zip ->
                val entries = zip.entries()
                var expanded = 0L
                while (entries.hasMoreElements()) {
                    val size = entries.nextElement().size
                    if (size > 0) expanded += size
                }
                expanded
            }.coerceAtLeast(1L)
            onProgress(0L, totalBytes)
            extract(source, destination, onProgress, totalBytes)
            destination
        } catch (error: Exception) {
            destination.deleteRecursively()
            throw error
        }
    }

    private fun extract(
        archive: File,
        destination: File,
        onProgress: (Long, Long) -> Unit,
        totalBytes: Long
    ) {
        val destinationRoot = destination.canonicalFile
        var entryCount = 0
        var extractedBytes = 0L
        ZipInputStream(BufferedInputStream(FileInputStream(archive))).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entryCount++
                require(entryCount <= MAX_ENTRIES) { "The archive contains too many entries." }
                val output = File(destinationRoot, entry.name).canonicalFile
                require(output == destinationRoot || output.toPath().startsWith(destinationRoot.toPath())) {
                    "The archive contains an unsafe file path."
                }
                if (entry.isDirectory) {
                    check(output.isDirectory || output.mkdirs()) { "Could not create an extracted folder." }
                } else {
                    val parent = output.parentFile ?: throw IllegalArgumentException("Invalid archive entry.")
                    check(parent.isDirectory || parent.mkdirs()) { "Could not create an extracted folder." }
                    require(!output.exists()) { "The archive contains duplicate file names." }
                    FileOutputStream(output).use { target ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            val count = zip.read(buffer)
                            if (count < 0) break
                            extractedBytes += count
                            require(extractedBytes <= MAX_UNCOMPRESSED_BYTES) { "The archive is too large to extract." }
                            target.write(buffer, 0, count)
                            onProgress(extractedBytes.coerceAtMost(totalBytes), totalBytes)
                        }
                    }
                }
                zip.closeEntry()
            }
        }
        onProgress(totalBytes, totalBytes)
    }

    private fun treeSizeBytes(file: File): Long {
        if (java.nio.file.Files.isSymbolicLink(file.toPath())) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf(::treeSizeBytes) ?: 0L
    }

    private fun addToZip(
        zip: ZipOutputStream,
        source: File,
        entryName: String,
        completedBefore: Long,
        totalBytes: Long,
        onProgress: (Long, Long) -> Unit
    ): Long {
        var completed = completedBefore
        if (source.isDirectory) {
            val directoryName = if (entryName.endsWith("/")) entryName else "$entryName/"
            zip.putNextEntry(ZipEntry(directoryName).apply { time = source.lastModified() })
            zip.closeEntry()
            val children = source.listFiles() ?: throw IllegalStateException("Unable to read ${source.name}.")
            children.forEach { child ->
                require(!java.nio.file.Files.isSymbolicLink(child.toPath())) {
                    "Symbolic links cannot be added to ZIP archives."
                }
                completed = addToZip(zip, child, "$directoryName${child.name}", completed, totalBytes, onProgress)
            }
        } else {
            zip.putNextEntry(ZipEntry(entryName).apply { time = source.lastModified() })
            FileInputStream(source).use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    zip.write(buffer, 0, count)
                    completed += count
                    onProgress(completed.coerceAtMost(totalBytes), totalBytes)
                }
            }
            zip.closeEntry()
        }
        return completed
    }

    private fun requireDirectory(directory: File): File {
        val safe = directory.canonicalFile
        require(isInsideRoot(safe) && safe.isDirectory) { "The destination folder is not available." }
        return safe
    }

    private fun requireItem(file: File): File {
        require(!java.nio.file.Files.isSymbolicLink(file.toPath())) { "Symbolic links are not supported." }
        val safe = file.canonicalFile
        require(roots.none { safe == it } && isInsideRoot(safe) && safe.exists()) { "The selected item is not available." }
        return safe
    }

    private fun isInsideRoot(file: File): Boolean =
        roots.any { storageRoot -> file == storageRoot || file.toPath().startsWith(storageRoot.toPath()) }

    private fun validateArchiveName(value: String): String {
        val name = value.trim()
        require(name.isNotEmpty() && name != "." && name != "..") { "Enter a valid archive name." }
        require('/' !in name && '\\' !in name && name.none { it.isISOControl() }) {
            "The archive name contains unsupported characters."
        }
        return name
    }

    private companion object {
        const val MAX_ENTRIES = 10_000
        const val MAX_UNCOMPRESSED_BYTES = 2L * 1024 * 1024 * 1024
    }
}
