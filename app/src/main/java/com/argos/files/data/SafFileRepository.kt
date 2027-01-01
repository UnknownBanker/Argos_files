package com.argos.files.data

import android.content.ContentResolver
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.argos.files.domain.model.FileItem
import com.argos.files.domain.repository.FileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** SAF-backed repository. All provider calls and stream operations execute on Dispatchers.IO. */
class SafFileRepository(private val resolver: ContentResolver) : FileRepository {
    private val documents = ConcurrentHashMap<Uri, DocumentFile>()

    override suspend fun list(folder: DocumentFile): List<FileItem> = withContext(Dispatchers.IO) {
        ensureFolderReadable(folder)
        folder.listFiles().map { it.toFileItem() }
    }

    override suspend fun resolve(uri: Uri): DocumentFile? = withContext(Dispatchers.IO) {
        documents[uri]?.takeIf { it.exists() }
    }

    override suspend fun createFolder(parent: DocumentFile, name: String): FileItem = withContext(Dispatchers.IO) {
        ensureFolderWritable(parent)
        val safeName = validateFileName(name)
        require(parent.listFiles().none { it.name.equals(safeName, true) }) { "या नावाची फाइल किंवा फोल्डर आधीपासून आहे." }
        (parent.createDirectory(safeName) ?: error("फोल्डर तयार करता आला नाही.")).toFileItem()
    }

    override suspend fun rename(item: DocumentFile, name: String): FileItem = withContext(Dispatchers.IO) {
        val safeName = validateFileName(name)
        val parent = item.parentFile ?: error("या ठिकाणी नाव बदलता येत नाही.")
        ensureFolderWritable(parent)
        require(parent.listFiles().none { it.uri != item.uri && it.name.equals(safeName, true) }) {
            "या नावाची फाइल किंवा फोल्डर आधीपासून आहे."
        }
        check(item.renameTo(safeName)) { "नाव बदलता आले नाही. स्टोरेजची परवानगी तपासा." }
        (parent.findFile(safeName) ?: item).toFileItem()
    }

    override suspend fun copy(
        source: DocumentFile,
        destination: DocumentFile,
        progress: (Long, Long) -> Unit
    ): FileItem = withContext(Dispatchers.IO) {
        SafFileOperations.copy(resolver, source, destination, onProgress = progress).toFileItem()
    }

    override suspend fun move(
        source: DocumentFile,
        destination: DocumentFile,
        progress: (Long, Long) -> Unit
    ): FileItem = withContext(Dispatchers.IO) {
        SafFileOperations.move(resolver, source, destination, onProgress = progress).toFileItem()
    }

    override suspend fun delete(item: DocumentFile) = withContext(Dispatchers.IO) {
        check(item.delete()) { "फाइल हटवता आली नाही. स्टोरेजची परवानगी तपासा." }
        documents.remove(item.uri)
        Unit
    }

    override suspend fun search(folder: DocumentFile, query: String, recursive: Boolean): List<FileItem> =
        withContext(Dispatchers.IO) {
            ensureFolderReadable(folder)
            val needle = query.trim().lowercase(Locale.ROOT)
            if (needle.isEmpty()) return@withContext emptyList()
            val matches = mutableListOf<FileItem>()
            suspend fun visit(directory: DocumentFile) {
                currentCoroutineContext().ensureActive()
                for (child in directory.listFiles()) {
                    currentCoroutineContext().ensureActive()
                    val item = child.toFileItem()
                    if (item.name.lowercase(Locale.ROOT).contains(needle)) matches += item
                    if (recursive && child.isDirectory && child.canRead()) visit(child)
                }
            }
            visit(folder)
            matches
        }

    private fun ensureFolderReadable(folder: DocumentFile) {
        check(folder.exists() && folder.isDirectory && folder.canRead()) {
            "फोल्डर उपलब्ध नाही किंवा त्याची परवानगी रद्द झाली आहे."
        }
    }

    private fun ensureFolderWritable(folder: DocumentFile) {
        ensureFolderReadable(folder)
        check(folder.canWrite()) { "या फोल्डरमध्ये बदल करण्याची परवानगी नाही." }
    }

    private fun DocumentFile.toFileItem(): FileItem {
        documents[uri] = this
        return FileItem(
            uri = uri,
            name = name ?: "नाव नसलेली फाइल",
            mimeType = type,
            sizeBytes = if (isDirectory) 0L else length().coerceAtLeast(0L),
            lastModified = lastModified().coerceAtLeast(0L),
            isDirectory = isDirectory,
            canRead = canRead(),
            canWrite = canWrite()
        )
    }
}
