package com.argos.files.domain.repository

import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.argos.files.domain.model.FileItem

/** Storage operations abstracted from Compose and Android screen lifecycle. */
interface FileRepository {
    /** Lists one directory and returns immutable metadata snapshots. */
    suspend fun list(folder: DocumentFile): List<FileItem>

    /** Resolves a previously listed SAF item while retaining its provider-specific document handle. */
    suspend fun resolve(uri: Uri): DocumentFile?

    /** Creates a directory with a collision-safe name and returns its metadata. */
    suspend fun createFolder(parent: DocumentFile, name: String): FileItem

    /** Renames an item after validating its name and checking sibling collisions. */
    suspend fun rename(item: DocumentFile, name: String): FileItem

    /** Copies an item recursively and reports byte progress. */
    suspend fun copy(source: DocumentFile, destination: DocumentFile, progress: (Long, Long) -> Unit): FileItem

    /** Moves an item using copy-then-delete semantics for provider compatibility. */
    suspend fun move(source: DocumentFile, destination: DocumentFile, progress: (Long, Long) -> Unit): FileItem

    /** Deletes an item. The caller must obtain user confirmation before invoking this method. */
    suspend fun delete(item: DocumentFile)

    /** Searches a directory; recursive mode traverses descendants and observes cancellation. */
    suspend fun search(folder: DocumentFile, query: String, recursive: Boolean): List<FileItem>
}
