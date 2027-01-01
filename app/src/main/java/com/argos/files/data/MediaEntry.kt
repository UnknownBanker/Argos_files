package com.argos.files.data

import android.net.Uri

enum class MediaKind {
    IMAGE,
    VIDEO,
    AUDIO
}

data class MediaEntry(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val modifiedAtMillis: Long,
    val durationMillis: Long?,
    val kind: MediaKind
)
