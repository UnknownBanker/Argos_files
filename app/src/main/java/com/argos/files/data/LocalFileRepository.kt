package com.argos.files.data

import android.os.Environment
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.file.Files

class LocalFileRepository(
    private val rootProvider: () -> File = { Environment.getExternalStorageDirectory() }
) {
    val storageRoot: File
        get() = rootProvider().canonicalFile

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
            children.forEach { child ->
                if (Files.isSymbolicLink(child.toPath())) return@forEach
                if (!includeHidden && child.name.startsWith(".")) return@forEach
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
        targets.forEach { target ->
            val original = requireItem(target)
            check(deleteRecursively(original)) { "Could not delete ${original.name}." }
        }
    }

    fun copy(source: File, destinationDirectory: File): File {
        val original = requireItem(source)
        val destinationRoot = requireDirectory(destinationDirectory)
        require(destinationRoot != original && !destinationRoot.toPath().startsWith(original.toPath())) {
            "A folder cannot be copied into itself."
        }
        val destination = File(destinationRoot, original.name)
        require(!destination.exists()) { "An item with this name already exists." }
        copyRecursively(original, destination)
        return destination
    }

    fun move(source: File, destinationDirectory: File): File {
        val original = requireItem(source)
        val destinationRoot = requireDirectory(destinationDirectory)
        require(destinationRoot != original && !destinationRoot.toPath().startsWith(original.toPath())) {
            "A folder cannot be moved into itself."
        }
        val destination = File(destinationRoot, original.name)
        require(!destination.exists()) { "An item with this name already exists." }
        if (!original.renameTo(destination)) {
            copyRecursively(original, destination)
            check(deleteRecursively(original)) { "Copied the item but could not remove the original." }
        }
        return destination
    }

    private fun requireDirectory(directory: File): File {
        val safe = directory.canonicalFile
        require(isInsideStorage(safe)) { "The selected directory is outside shared storage." }
        require(safe.exists() && safe.isDirectory) { "This folder is not available." }
        return safe
    }

    private fun requireItem(file: File): File {
        val absolute = file.absoluteFile.toPath().normalize()
        require(absolute.startsWith(storageRoot.toPath())) { "The selected item is outside shared storage." }
        require(!Files.isSymbolicLink(file.toPath())) { "Symbolic links are not supported." }
        val safe = file.canonicalFile
        require(safe != storageRoot && isInsideStorage(safe)) { "This item cannot be changed." }
        require(safe.exists()) { "The item no longer exists." }
        return safe
    }

    private fun isInsideStorage(file: File): Boolean =
        file == storageRoot || file.toPath().startsWith(storageRoot.toPath())

    private fun copyRecursively(source: File, destination: File) {
        if (source.isDirectory) {
            check(destination.mkdir()) { "Could not create ${destination.name}." }
            val children = source.listFiles() ?: throw IllegalStateException("Unable to read ${source.name}.")
            require(children.none { Files.isSymbolicLink(it.toPath()) }) {
                "This folder contains symbolic links and cannot be copied safely."
            }
            children.forEach { child ->
                copyRecursively(child, File(destination, child.name))
            }
        } else {
            FileInputStream(source).use { input ->
                FileOutputStream(destination).use { output -> input.copyTo(output) }
            }
            destination.setLastModified(source.lastModified())
        }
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
