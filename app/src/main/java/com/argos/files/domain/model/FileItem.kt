package com.argos.files.domain.model

import android.net.Uri

/** Stable, UI-safe metadata for a file or directory exposed by a storage provider. */
data class FileItem(
    val uri: Uri,
    val name: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val lastModified: Long,
    val isDirectory: Boolean,
    val canRead: Boolean,
    val canWrite: Boolean
)

/** Supported ordering modes for a folder listing. */
enum class FileSort { NAME, DATE, SIZE, TYPE }
