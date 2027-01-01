package com.argos.files.data

import android.os.Environment
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class LocalFileRepository {
    val storageRoot: File
        get() = Environment.getExternalStorageDirectory().canonicalFile

    fun list(directory: File): List<FileEntry> {
        val root = storageRoot
        val current = directory.canonicalFile
        require(current == root || current.toPath().startsWith(root.toPath())) {
            "The selected directory is outside shared storage."
        }
        require(current.exists() && current.isDirectory) { "This folder is not available." }
        return (current.listFiles() ?: throw IllegalStateException("Unable to read this folder."))
            .map(::FileEntry)
            .sortedWith(compareBy<FileEntry> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    fun createFolder(parent: File, name: String): File {
        val safeName = validateName(name)
        val destination = File(parent.canonicalFile, safeName)
        require(!destination.exists()) { "An item with this name already exists." }
        check(destination.mkdir()) { "Could not create the folder." }
        return destination
    }

    fun rename(source: File, newName: String): File {
        val safeName = validateName(newName)
        val destination = File(source.canonicalFile.parentFile ?: storageRoot, safeName)
        require(source.exists()) { "The item no longer exists." }
        require(!destination.exists()) { "An item with this name already exists." }
        check(source.renameTo(destination)) { "Could not rename this item." }
        return destination
    }

    fun delete(targets: List<File>) {
        targets.forEach { target ->
            val safe = target.canonicalFile
            require(safe != storageRoot && safe.toPath().startsWith(storageRoot.toPath())) {
                "The storage root cannot be deleted."
            }
            require(safe.exists()) { "An item no longer exists." }
            check(deleteRecursively(safe)) { "Could not delete ${safe.name}." }
        }
    }

    fun copy(source: File, destinationDirectory: File): File {
        val sourceFile = source.canonicalFile
        val destinationRoot = destinationDirectory.canonicalFile
        require(sourceFile.exists()) { "The source item no longer exists." }
        require(destinationRoot.isDirectory) { "The destination is not a folder." }
        require(destinationRoot != sourceFile && !destinationRoot.toPath().startsWith(sourceFile.toPath())) {
            "A folder cannot be copied into itself."
        }
        val destination = File(destinationRoot, sourceFile.name)
        require(!destination.exists()) { "An item with this name already exists." }
        copyRecursively(sourceFile, destination)
        return destination
    }

    fun move(source: File, destinationDirectory: File): File {
        val sourceFile = source.canonicalFile
        val destinationRoot = destinationDirectory.canonicalFile
        require(sourceFile.exists()) { "The source item no longer exists." }
        require(destinationRoot.isDirectory) { "The destination is not a folder." }
        require(destinationRoot != sourceFile && !destinationRoot.toPath().startsWith(sourceFile.toPath())) {
            "A folder cannot be moved into itself."
        }
        val destination = File(destinationRoot, sourceFile.name)
        require(!destination.exists()) { "An item with this name already exists." }
        if (!sourceFile.renameTo(destination)) {
            copyRecursively(sourceFile, destination)
            check(deleteRecursively(sourceFile)) { "Copied the item but could not remove the original." }
        }
        return destination
    }

    private fun copyRecursively(source: File, destination: File) {
        if (source.isDirectory) {
            check(destination.mkdir()) { "Could not create ${destination.name}." }
            source.listFiles()?.forEach { child ->
                copyRecursively(child, File(destination, child.name))
            } ?: throw IllegalStateException("Unable to read ${source.name}.")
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
            if (children.any { !deleteRecursively(it) }) return false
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
