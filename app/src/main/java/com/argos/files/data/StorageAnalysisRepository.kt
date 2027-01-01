package com.argos.files.data

import android.os.StatFs
import java.io.File
import java.nio.file.Files

data class StorageRootUsage(
    val root: File,
    val totalBytes: Long,
    val freeBytes: Long
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
}

data class StorageCategoryUsage(
    val label: String,
    val bytes: Long,
    val fileCount: Int
)

data class StorageAnalysis(
    val roots: List<StorageRootUsage>,
    val categories: List<StorageCategoryUsage>,
    val largestFiles: List<FileEntry>,
    val scannedFiles: Int,
    val scanErrors: Int
) {
    val totalBytes: Long get() = roots.sumOf { it.totalBytes }
    val freeBytes: Long get() = roots.sumOf { it.freeBytes }
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
}

class StorageAnalysisRepository(
    private val storageStats: (File) -> Pair<Long, Long> = { root ->
        val stats = StatFs(root.absolutePath)
        stats.totalBytes to stats.availableBytes
    }
) {
    fun analyze(roots: List<File>, largestLimit: Int = 10): StorageAnalysis {
        require(largestLimit > 0) { "The largest-file limit must be positive." }
        val uniqueRoots = roots.mapNotNull { runCatching { it.canonicalFile }.getOrNull() }
            .distinctBy { it.path }
            .filter { it.isDirectory }
        val usage = uniqueRoots.mapNotNull { root ->
            runCatching {
                val (total, free) = storageStats(root)
                StorageRootUsage(root, total, free)
            }.getOrNull()
        }
        val totals = linkedMapOf<String, Pair<Long, Int>>()
        val largest = java.util.PriorityQueue<FileEntry>(compareBy { it.sizeBytes })
        var scanned = 0
        var errors = 0
        val visited = HashSet<String>()
        uniqueRoots.forEach { root ->
            val pending = ArrayDeque<File>()
            pending.add(root)
            while (pending.isNotEmpty()) {
                val directory = pending.removeLast()
                val canonical = runCatching { directory.canonicalFile }.getOrNull()
                if (canonical == null) { errors++; continue }
                if (!visited.add(canonical.path) || Files.isSymbolicLink(directory.toPath())) continue
                val children = runCatching { directory.listFiles()?.toList() }.getOrElse { errors++; null } ?: continue
                children.forEach { child ->
                    if (Files.isSymbolicLink(child.toPath())) return@forEach
                    if (child.isDirectory) pending.add(child)
                    else if (child.isFile) {
                        scanned++
                        val category = categoryFor(child.extension)
                        val previous = totals[category] ?: (0L to 0)
                        totals[category] = (previous.first + child.length()) to (previous.second + 1)
                        val entry = FileEntry(child)
                        if (largest.size < largestLimit) largest.add(entry)
                        else if (entry.sizeBytes > largest.peek().sizeBytes) {
                            largest.poll()
                            largest.add(entry)
                        }
                    }
                }
            }
        }
        val categories = totals.map { (label, values) ->
            StorageCategoryUsage(label, values.first, values.second)
        }.sortedByDescending { it.bytes }
        return StorageAnalysis(
            roots = usage,
            categories = categories,
            largestFiles = largest.toList().sortedByDescending { it.sizeBytes },
            scannedFiles = scanned,
            scanErrors = errors
        )
    }

    private fun categoryFor(extension: String): String = when (extension.lowercase()) {
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "svg" -> "Images"
        "mp4", "mkv", "mov", "webm", "avi", "3gp", "m4v" -> "Videos"
        "mp3", "m4a", "aac", "wav", "ogg", "flac", "opus", "amr", "mid", "midi" -> "Audio"
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "odt", "ods" -> "Documents"
        "zip", "rar", "7z", "tar", "gz", "bz2" -> "Archives"
        "apk", "apks", "xapk" -> "Apps"
        else -> "Other"
    }
}
