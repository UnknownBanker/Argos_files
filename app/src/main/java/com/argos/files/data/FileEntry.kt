package com.argos.files.data

import java.io.File

data class FileEntry(
    val file: File,
    val name: String = file.name,
    val isDirectory: Boolean = file.isDirectory,
    val sizeBytes: Long = if (file.isFile) file.length() else 0L,
    val modifiedAt: Long = file.lastModified(),
    val extension: String = file.extension.lowercase()
) {
    val path: String get() = file.absolutePath
}
