package com.argos.files.data

enum class FileCategory(
    val label: String,
    val extensions: Set<String>
) {
    DOWNLOADS("Downloads", emptySet()),
    IMAGES("Images", setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "bmp", "svg")),
    VIDEOS("Videos", setOf("mp4", "mkv", "mov", "webm", "avi", "3gp", "m4v", "ts")),
    AUDIO("Audio", setOf("mp3", "m4a", "wav", "ogg", "flac", "aac", "opus", "amr", "mid", "midi")),
    DOCUMENTS("Documents", setOf("pdf", "doc", "docx", "txt", "rtf", "xls", "xlsx", "ppt", "pptx", "csv", "md", "markdown", "log", "json", "xml", "yaml", "yml", "ini", "conf", "properties", "html", "css", "js", "kt", "java", "sh")),
    APKS("APKs", setOf("apk", "apks", "xapk"));
}
