package com.argos.files.data

import android.os.Environment
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files

class LocalFileRepository(
    private val rootProvider: () -> File = { Environment.getExternalStorageDirectory() },
    private val allowedRoots: List<File> = listOf(rootProvider())
) {
    val storageRoot: File
        get() = rootProvider().canonicalFile
    private val storageRoots: List<File>
        get() = allowedRoots.map { it.canonicalFile }.distinct()

    fun list(directory: File): List<FileEntry> {
        val current = requireDirectory(directory)
        return (current.listFiles() ?: throw IllegalStateException("Unable to read this folder."))
            .filterNot { Files.isSymbolicLink(it.toPath()) }
            .map { FileEntry(it) }
            .sortedWith(compareBy<FileEntry> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    fun search(directory: File, query: String, includeHidden: Boolean = false, maxResults: Int = 500): List<FileEntry> {
        val start = requireDirectory(directory)
        val needle = query.trim()
        require(needle.isNotEmpty()) { "Enter a search term." }
        require(maxResults > 0) { "The result limit must be positive." }

        val pending = ArrayDeque<File>()
        val visited = HashSet<String>()
        val results = ArrayList<FileEntry>()
        pending.add(start)

        while (pending.isNotEmpty() && results.size < maxResults) {
            val current = pending.removeLast()
            val canonical = runCatching { current.canonicalFile }.getOrNull() ?: continue
            if (!isInsideStorage(canonical) || !visited.add(canonical.path)) continue
            val children = runCatching { current.listFiles()?.toList() }.getOrNull() ?: continue
            for (child in children) {
                if (results.size >= maxResults) break
                if (Files.isSymbolicLink(child.toPath())) continue
                if (!includeHidden && child.name.startsWith(".")) continue
                if (child.name.contains(needle, ignoreCase = true)) {
                    results.add(FileEntry(child))
                }
                if (child.isDirectory && results.size < maxResults) pending.add(child)
            }
        }
        return results.sortedWith(
            compareBy<FileEntry> { !it.isDirectory }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        )
    }

    fun searchByExtensions(
        directory: File,
        extensions: Set<String>,
        includeHidden: Boolean = false,
        maxResults: Int = 500
    ): List<FileEntry> {
        val start = requireDirectory(directory)
        require(extensions.isNotEmpty()) { "Select a file category." }
        require(maxResults > 0) { "The result limit must be positive." }
        val allowed = extensions.map { it.lowercase() }.toSet()
        val pending = ArrayDeque<File>()
        val visited = HashSet<String>()
        val results = ArrayList<FileEntry>()
        pending.add(start)

        while (pending.isNotEmpty() && results.size < maxResults) {
            val current = pending.removeLast()
            val canonical = runCatching { current.canonicalFile }.getOrNull() ?: continue
            if (!isInsideStorage(canonical) || !visited.add(canonical.path)) continue
            val children = runCatching { current.listFiles()?.toList() }.getOrNull() ?: continue
            for (child in children) {
                if (results.size >= maxResults) break
                if (Files.isSymbolicLink(child.toPath())) continue
                if (!includeHidden && child.name.startsWith(".")) continue
                if (child.isFile && child.extension.lowercase() in allowed) {
                    results.add(FileEntry(child))
                } else if (child.isDirectory) {
                    pending.add(child)
                }
            }
        }
        return results.sortedWith(compareByDescending<FileEntry> { it.modifiedAt }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    fun largestFiles(directory: File, maxResults: Int = 20, includeHidden: Boolean = false): List<FileEntry> {
        val start = requireDirectory(directory)
        require(maxResults > 0) { "The result limit must be positive." }
        val pending = ArrayDeque<File>()
        val visited = HashSet<String>()
        val largest = java.util.PriorityQueue<FileEntry>(compareBy { it.sizeBytes })
        pending.add(start)

        while (pending.isNotEmpty()) {
            val current = pending.removeLast()
            val canonical = runCatching { current.canonicalFile }.getOrNull() ?: continue
            if (!isInsideStorage(canonical) || !visited.add(canonical.path)) continue
            val children = runCatching { current.listFiles()?.toList() }.getOrNull() ?: continue
            for (child in children) {
                if (Files.isSymbolicLink(child.toPath())) continue
                if (!includeHidden && child.name.startsWith(".")) continue
                if (child.isDirectory) {
                    pending.add(child)
                } else if (child.isFile) {
                    val entry = FileEntry(child)
                    if (largest.size < maxResults) largest.add(entry)
                    else if (entry.sizeBytes > largest.peek().sizeBytes) {
                        largest.poll()
                        largest.add(entry)
                    }
                }
            }
        }
        return largest.toList().sortedWith(compareByDescending<FileEntry> { it.sizeBytes }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    fun createFolder(parent: File, name: String): File {
        val directory = requireDirectory(parent)
        val destination = File(directory, validateName(name))
        require(!destination.exists()) { "An item with this name already exists." }
        check(destination.mkdir()) { "Could not create the folder." }
        return destination
    }

    fun createFile(parent: File, name: String): File {
        val directory = requireDirectory(parent)
        val destination = File(directory, validateName(name))
        require(!destination.exists()) { "An item with this name already exists." }
        check(destination.createNewFile()) { "Could not create the file." }
        return destination
    }

    fun rename(source: File, newName: String): File {
        val original = requireItem(source)
        val safeName = validateName(newName)
        if (safeName == original.name) return original
        val destination = File(original.parentFile ?: storageRoot, safeName)
        require(!destination.exists()) { "An item with this name already exists." }
        check(original.renameTo(destination)) { "Could not rename this item." }
        return destination
    }

    fun delete(targets: List<File>) {
        require(targets.isNotEmpty()) { "Select at least one item." }
        val requested = targets.map { requireItem(it) }
        val originals = requested.filterNot { candidate ->
            requested.any { parent ->
                parent != candidate && candidate.toPath().startsWith(parent.toPath())
            }
        }
        originals.forEach { original ->
            check(deleteRecursively(original)) { "Could not delete ${original.name}." }
        }
    }

    fun copy(source: File, destinationDirectory: File): File =
        copyAll(listOf(source), destinationDirectory).single()

    fun copyAll(
        sources: List<File>,
        destinationDirectory: File,
        onProgress: (completedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): List<File> {
        val (originals, destinationRoot) = validateTransfer(sources, destinationDirectory)
        val created = ArrayList<File>()
        val totalBytes = originals.sumOf(::treeSizeBytes).coerceAtLeast(1L)
        var completedBytes = 0L
        onProgress(0L, totalBytes)
        try {
            originals.forEach { source ->
                val target = File(destinationRoot, source.name)
                created.add(target)
                completedBytes = copyRecursively(source, target, completedBytes, totalBytes, onProgress)
            }
            onProgress(totalBytes, totalBytes)
        } catch (failure: Exception) {
            created.asReversed().forEach { target -> runCatching { deleteRecursively(target) } }
            throw failure
        }
        return created
    }

    fun move(source: File, destinationDirectory: File): File =
        moveAll(listOf(source), destinationDirectory).single()

    fun moveAll(
        sources: List<File>,
        destinationDirectory: File,
        onProgress: (completedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> }
    ): List<File> {
        val (originals, destinationRoot) = validateTransfer(sources, destinationDirectory)
        val completed = ArrayList<Pair<File, File>>()
        val totalBytes = originals.sumOf(::treeSizeBytes).coerceAtLeast(1L)
        var completedBytes = 0L
        onProgress(0L, totalBytes)
        try {
            originals.forEach { source ->
                val target = File(destinationRoot, source.name)
                val progressBeforeItem = completedBytes
                if (!source.renameTo(target)) {
                    try {
                        completedBytes = copyRecursively(source, target, completedBytes, totalBytes, onProgress)
                        if (!deleteRecursively(source)) {
                            deleteRecursively(target)
                            throw IllegalStateException("Copied ${source.name} but could not remove the original.")
                        }
                    } catch (failure: Exception) {
                        if (target.exists()) deleteRecursively(target)
                        throw failure
                    }
                }
                completed.add(source to target)
                if (completedBytes == progressBeforeItem) completedBytes = (completedBytes + treeSizeBytes(target)).coerceAtMost(totalBytes)
                onProgress(completedBytes.coerceAtMost(totalBytes), totalBytes)
            }
            onProgress(totalBytes, totalBytes)
        } catch (failure: Exception) {
            completed.asReversed().forEach { (original, moved) ->
                val originalParent = original.parentFile
                if (originalParent != null && !moved.renameTo(original)) {
                    runCatching {
                        copyRecursively(moved, original)
                        deleteRecursively(moved)
                    }
                }
            }
            throw failure
        }
        return completed.map { it.second }
    }

    private fun validateTransfer(
        sources: List<File>,
        destinationDirectory: File
    ): Pair<List<File>, File> {
        require(sources.isNotEmpty()) { "Select at least one item." }
        val requested = sources.map { requireItem(it) }
        val originals = requested.filterNot { candidate ->
            requested.any { parent ->
                parent != candidate && candidate.toPath().startsWith(parent.toPath())
            }
        }
        val destinationRoot = requireDirectory(destinationDirectory)
        require(originals.map { it.name }.distinct().size == originals.size) {
            "Selected items contain duplicate names."
        }
        originals.forEach { source ->
            require(!destinationRoot.toPath().startsWith(source.toPath())) {
                "A folder cannot be copied or moved into itself."
            }
            require(!File(destinationRoot, source.name).exists()) {
                "An item named ${source.name} already exists in the destination."
            }
        }
        return originals to destinationRoot
    }

    private fun requireDirectory(directory: File): File {
        val safe = directory.canonicalFile
        require(isInsideStorage(safe)) { "The selected directory is outside shared storage." }
        require(safe.exists() && safe.isDirectory) { "This folder is not available." }
        return safe
    }

    private fun requireItem(file: File): File {
        val absolute = file.absoluteFile.toPath().normalize()
        require(storageRoots.any { absolute.startsWith(it.toPath()) }) { "The selected item is outside shared storage." }
        require(!Files.isSymbolicLink(file.toPath())) { "Symbolic links are not supported." }
        val safe = file.canonicalFile
        require(storageRoots.none { safe == it } && isInsideStorage(safe)) { "A storage root cannot be changed or deleted." }
        require(safe.exists()) { "The item no longer exists." }
        return safe
    }

    private fun isInsideStorage(file: File): Boolean =
        storageRoots.any { root -> file == root || file.toPath().startsWith(root.toPath()) }

    private fun treeSizeBytes(file: File): Long {
        if (Files.isSymbolicLink(file.toPath())) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf(::treeSizeBytes) ?: 0L
    }

    private fun copyRecursively(
        source: File,
        destination: File,
        completedBefore: Long = 0L,
        totalBytes: Long = 1L,
        onProgress: (Long, Long) -> Unit = { _, _ -> }
    ): Long {
        var completed = completedBefore
        if (source.isDirectory) {
            check(destination.mkdir()) { "Could not create ${destination.name}." }
            val children = source.listFiles() ?: throw IllegalStateException("Unable to read ${source.name}.")
            require(children.none { Files.isSymbolicLink(it.toPath()) }) {
                "This folder contains symbolic links and cannot be copied safely."
            }
            children.forEach { child ->
                completed = copyRecursively(child, File(destination, child.name), completed, totalBytes, onProgress)
            }
            destination.setLastModified(source.lastModified())
        } else {
            FileInputStream(source).use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        completed += count
                        onProgress(completed.coerceAtMost(totalBytes), totalBytes)
                    }
                }
            }
            destination.setLastModified(source.lastModified())
        }
        return completed
    }

    private fun deleteRecursively(file: File): Boolean {
        if (file.isDirectory) {
            val children = file.listFiles() ?: return false
            for (child in children) {
                if (Files.isSymbolicLink(child.toPath())) {
                    runCatching { Files.delete(child.toPath()) }.getOrElse { return false }
                } else if (!deleteRecursively(child)) {
                    return false
                }
            }
        }
        return file.delete()
    }

    private fun validateName(value: String): String {
        val name = value.trim()
        require(name.isNotEmpty() && name != "." && name != "..") { "Enter a valid name." }
        require('/' !in name && '\\' !in name && name.none { it.isISOControl() }) {
            "The name contains unsupported characters."
        }
        return name
    }
}
