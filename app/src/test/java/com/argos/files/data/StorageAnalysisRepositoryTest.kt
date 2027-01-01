package com.argos.files.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class StorageAnalysisRepositoryTest {
    @Test
    fun aggregatesCategoriesAndLargestFilesAcrossMountedRoots() {
        val internal = Files.createTempDirectory("argos-storage-internal").toFile()
        val removable = Files.createTempDirectory("argos-storage-removable").toFile()
        try {
            File(internal, "photo.jpg").writeBytes(ByteArray(100))
            File(internal, "document.pdf").writeBytes(ByteArray(200))
            File(removable, "movie.mp4").writeBytes(ByteArray(500))
            File(removable, "archive.zip").writeBytes(ByteArray(300))
            val repository = StorageAnalysisRepository { root ->
                if (root == internal.canonicalFile) 10_000L to 4_000L else 20_000L to 8_000L
            }

            val result = repository.analyze(listOf(internal, removable), largestLimit = 3)

            assertEquals(30_000L, result.totalBytes)
            assertEquals(12_000L, result.freeBytes)
            assertEquals(18_000L, result.usedBytes)
            assertEquals(4, result.scannedFiles)
            assertEquals(listOf("movie.mp4", "archive.zip", "document.pdf"), result.largestFiles.map { it.name })
            assertEquals(500L, result.categories.first { it.label == "Videos" }.bytes)
            assertEquals(1, result.categories.first { it.label == "Images" }.fileCount)
        } finally {
            internal.deleteRecursively()
            removable.deleteRecursively()
        }
    }

    @Test
    fun skipsSymbolicLinksDuringStorageAnalysis() {
        val root = Files.createTempDirectory("argos-storage-links").toFile()
        val outside = Files.createTempFile("argos-outside", ".jpg").toFile()
        try {
            val link = File(root, "linked.jpg")
            runCatching { Files.createSymbolicLink(link.toPath(), outside.toPath()) }
            File(root, "real.txt").writeText("real")
            val result = StorageAnalysisRepository { 1000L to 400L }.analyze(listOf(root))
            assertEquals(1, result.scannedFiles)
            assertTrue(result.largestFiles.none { it.name == "linked.jpg" })
        } finally {
            root.deleteRecursively()
            outside.delete()
        }
    }
}
