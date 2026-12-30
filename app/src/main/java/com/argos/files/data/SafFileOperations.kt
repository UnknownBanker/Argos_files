package com.argos.files.data

import android.content.ContentResolver
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * SAF-only file operations. These methods must run on an IO dispatcher.
 */
object SafFileOperations {

    fun rename(source: DocumentFile, requestedName: String): Boolean {
        val name = validateFileName(requestedName)
        val siblings = source.parentFile?.listFiles().orEmpty()
        require(siblings.none { it.uri != source.uri && it.name.equals(name, ignoreCase = true) }) {
            "या नावाची फाइल किंवा फोल्डर आधीपासून आहे."
        }
        return source.renameTo(name)
    }

    fun delete(source: DocumentFile): Boolean = source.delete()

    suspend fun copy(resolver: ContentResolver, source: DocumentFile, destination: DocumentFile): DocumentFile {
        require(destination.isDirectory && destination.canWrite()) { "निवडलेल्या ठिकाणी लिहिता येत नाही." }
        require(!source.isDirectory || !isSameOrDescendant(source, destination)) {
            "फोल्डर स्वतःच्या आत कॉपी करता येत नाही."
        }
        return copyEntry(resolver, source, destination)
            ?: error("कॉपी करता आली नाही: ${source.name.orEmpty()}")
    }

    suspend fun move(resolver: ContentResolver, source: DocumentFile, destination: DocumentFile): DocumentFile {
        require(!source.isDirectory || !isSameOrDescendant(source, destination)) {
            "फोल्डर स्वतःच्या आत हलवता येत नाही."
        }
        // Moving an item into its current parent must be a no-op, not a copy-and-rename.
        if (source.parentFile?.uri == destination.uri) return source

        val copied = copy(resolver, source, destination)
        currentCoroutineContext().ensureActive()
        if (!source.delete()) error("कॉपी झाली; पण मूळ आयटम हटवता आला नाही. दोन्ही प्रती तपासा.")
        return copied
    }

    private fun isSameOrDescendant(source: DocumentFile, destination: DocumentFile): Boolean {
        if (source.uri == destination.uri) return true

        // Prefer provider-aware parent traversal; Document IDs are opaque for many SAF providers.
        var ancestor: DocumentFile? = destination
        var depth = 0
        while (ancestor != null && depth < 256) {
            val current = ancestor ?: break
            if (current.uri == source.uri) return true
            ancestor = runCatching { current.parentFile }.getOrNull()
            depth++
        }
        // Fallback for providers whose DocumentFile implementation cannot expose parents.
        return runCatching {
            fun id(uri: android.net.Uri): String = if (uri.pathSegments.contains("document")) {
                DocumentsContract.getDocumentId(uri)
            } else DocumentsContract.getTreeDocumentId(uri)
            val sourceId = id(source.uri)
            val destinationId = id(destination.uri)
            destinationId == sourceId || destinationId.startsWith("$sourceId/")
        }.getOrDefault(false)
    }

    private suspend fun copyEntry(resolver: ContentResolver, source: DocumentFile, parent: DocumentFile): DocumentFile? {
        currentCoroutineContext().ensureActive()
        val name = uniqueName(parent, source.name ?: "नवीन आयटम", source.isDirectory)
        if (source.isDirectory) {
            val target = parent.createDirectory(name) ?: return null
            val entries = runCatching { source.listFiles().toList() }.getOrElse {
                deleteTree(target)
                return null
            }
            try {
                for (child in entries) {
                    currentCoroutineContext().ensureActive()
                    if (copyEntry(resolver, child, target) == null) {
                        deleteTree(target)
                        return null
                    }
                }
            } catch (cancelled: CancellationException) {
                deleteTree(target)
                throw cancelled
            }
            return target
        }
        val target = parent.createFile(source.type ?: "application/octet-stream", name) ?: return null
        val copied = try {
            resolver.openInputStream(source.uri)?.use { input ->
                resolver.openOutputStream(target.uri, "w")?.use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                    }
                } ?: error("गंतव्य उघडता आले नाही.")
            } ?: error("स्रोत उघडता आला नाही.")
            true
        } catch (cancelled: CancellationException) {
            target.delete()
            throw cancelled
        } catch (_: Exception) {
            false
        }
        if (!copied) {
            target.delete()
            return null
        }
        return target
    }

    private fun deleteTree(document: DocumentFile) {
        if (document.isDirectory) runCatching { document.listFiles().forEach { deleteTree(it) } }
        document.delete()
    }

    private fun uniqueName(parent: DocumentFile, original: String, directory: Boolean): String {
        val existing = parent.listFiles().mapNotNull { it.name }.toSet()
        if (existing.none { it.equals(original, ignoreCase = true) }) return original
        val dot = original.lastIndexOf('.')
        val hasExtension = !directory && dot > 0
        val base = if (hasExtension) original.substring(0, dot) else original
        val extension = if (hasExtension) original.substring(dot) else ""
        var index = 1
        while (true) {
            val candidate = "$base (कॉपी $index)$extension"
            if (existing.none { it.equals(candidate, ignoreCase = true) }) return candidate
            index++
        }
    }
}

/** Validates and normalizes a user-provided file or folder name. */
internal fun validateFileName(requestedName: String): String {
    val name = requestedName.trim()
    require(name.isNotEmpty() && name != "." && name != "..") { "वैध नाव द्या." }
    require('/' !in name && '\\' !in name && name.none { it.isISOControl() }) {
        "नावात अवैध अक्षरे वापरता येत नाहीत."
    }
    return name
}
