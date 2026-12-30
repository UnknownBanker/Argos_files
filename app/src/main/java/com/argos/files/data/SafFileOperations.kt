package com.argos.files.data

import android.content.ContentResolver
import androidx.documentfile.provider.DocumentFile

/**
 * SAF-only file operations. These methods must run on an IO dispatcher.
 */
object SafFileOperations {

    fun rename(source: DocumentFile, requestedName: String): Boolean {
        val name = requestedName.trim()
        require(name.isNotEmpty()) { "नाव रिकामे असू शकत नाही." }
        require('/' !in name && '\\' !in name) { "नावात path separator वापरता येत नाही." }
        val siblings = source.parentFile?.listFiles().orEmpty()
        require(siblings.none {
            it.uri != source.uri && it.name.equals(name, ignoreCase = true)
        }) { "या नावाची फाइल किंवा फोल्डर आधीपासून आहे." }
        return source.renameTo(name)
    }

    fun delete(source: DocumentFile): Boolean = source.delete()

    fun copy(
        resolver: ContentResolver,
        source: DocumentFile,
        destination: DocumentFile
    ): DocumentFile {
        require(destination.isDirectory && destination.canWrite()) {
            "निवडलेल्या ठिकाणी लिहिता येत नाही."
        }
        require(destination.uri != source.uri) { "स्रोत आणि गंतव्य एकच आहेत." }
        if (source.isDirectory) {
            require(!destination.uri.toString().startsWith(source.uri.toString())) {
                "फोल्डर स्वतःच्या आत कॉपी करता येत नाही."
            }
        }
        return copyEntry(resolver, source, destination)
            ?: error("कॉपी करता आली नाही: ${source.name.orEmpty()}")
    }

    fun move(
        resolver: ContentResolver,
        source: DocumentFile,
        destination: DocumentFile
    ): DocumentFile {
        require(destination.uri != source.uri) { "स्रोत आणि गंतव्य एकच आहेत." }
        val copied = copy(resolver, source, destination)
        if (!source.delete()) {
            error("कॉपी झाली; पण मूळ आयटम हटवता आला नाही. दोन्ही प्रती तपासा.")
        }
        return copied
    }

    private fun copyEntry(
        resolver: ContentResolver,
        source: DocumentFile,
        parent: DocumentFile
    ): DocumentFile? {
        val name = uniqueName(parent, source.name ?: "नवीन आयटम", source.isDirectory)
        if (source.isDirectory) {
            val target = parent.createDirectory(name) ?: return null
            source.listFiles().forEach { child ->
                if (copyEntry(resolver, child, target) == null) {
                    deleteTree(target)
                    return null
                }
            }
            return target
        }

        val target = parent.createFile(source.type ?: "application/octet-stream", name)
            ?: return null
        val copied = runCatching {
            val input = resolver.openInputStream(source.uri) ?: error("स्रोत उघडता आला नाही.")
            val output = resolver.openOutputStream(target.uri, "w") ?: error("गंतव्य उघडता आले नाही.")
            input.use { inputStream -> output.use { outputStream -> inputStream.copyTo(outputStream) } }
        }.isSuccess
        if (!copied) {
            target.delete()
            return null
        }
        return target
    }

    private fun deleteTree(document: DocumentFile) {
        if (document.isDirectory) {
            document.listFiles().forEach { child -> deleteTree(child) }
        }
        document.delete()
    }

    private fun uniqueName(parent: DocumentFile, original: String, directory: Boolean): String {
        val existing = parent.listFiles().mapNotNull { it.name }.toSet()
        if (original !in existing) return original
        val dot = original.lastIndexOf('.')
        val hasExtension = !directory && dot > 0
        val base = if (hasExtension) original.substring(0, dot) else original
        val extension = if (hasExtension) original.substring(dot) else ""
        var index = 1
        while (true) {
            val candidate = "$base (कॉपी $index)$extension"
            if (candidate !in existing) return candidate
            index++
        }
    }
}
