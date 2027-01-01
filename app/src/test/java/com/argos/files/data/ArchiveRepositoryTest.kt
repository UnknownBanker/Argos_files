package com.argos.files.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ArchiveRepositoryTest {
    private lateinit var root: File
    private lateinit var repository: ArchiveRepository

    @Before
    fun setUp() {
        root = Files.createTempDirectory("argos-archive-test").toFile()
        repository = ArchiveRepository { root }
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun createsAndExtractsArchive() {
        val source = File(root, "payload/nested").apply { mkdirs() }
        File(source, "hello.txt").writeText("Argos Files")
        val archive = repository.createZip(listOf(source.parentFile!!), root, "backup")
        val extracted = repository.extractToNewFolder(archive)

        assertTrue(archive.isFile)
        assertEquals("Argos Files", File(extracted, "payload/nested/hello.txt").readText())
    }

    @Test
    fun listsArchiveEntriesAndExtractsOneFile() {
        val source = File(root, "payload/nested").apply { mkdirs() }
        File(source, "hello.txt").writeText("Argos Files")
        val archive = repository.createZip(listOf(source.parentFile!!), root, "selective")
        val destination = File(root, "selected").apply { mkdir() }

        val entries = repository.listEntries(archive)
        val extracted = repository.extractEntry(archive, "payload/nested/hello.txt", destination)

        assertTrue(entries.any { it.name == "payload/nested/hello.txt" && !it.isDirectory })
        assertEquals("Argos Files", extracted.readText())
    }

    @Test
    fun createsAndExtractsArchivesOnMountedExternalStorage() {
        val externalRoot = Files.createTempDirectory("argos-archive-external-test").toFile()
        try {
            val source = File(externalRoot, "external.txt").apply { writeText("external archive") }
            val externalRepository = ArchiveRepository({ root }, listOf(root, externalRoot))
            val archive = externalRepository.createZip(listOf(source), externalRoot, "external-backup")
            val extracted = externalRepository.extractToNewFolder(archive)

            assertEquals("external archive", File(extracted, "external.txt").readText())
        } finally {
            externalRoot.deleteRecursively()
        }
    }

    @Test
    fun zipCreationAndExtractionReportMonotonicByteProgress() {
        val source = File(root, "progress-source.bin").apply { writeBytes(ByteArray(4096)) }
        val zipUpdates = mutableListOf<Pair<Long, Long>>()
        val archive = repository.createZip(listOf(source), root, "progress") { done, total ->
            zipUpdates += done to total
        }
        assertTrue(zipUpdates.isNotEmpty())
        assertEquals(4096L, zipUpdates.last().first)
        assertTrue(zipUpdates.all { it.first in 0L..it.second })
        assertTrue(zipUpdates.zipWithNext().all { (previous, next) ->
            next.first >= previous.first && next.second == previous.second
        })

        val extractUpdates = mutableListOf<Pair<Long, Long>>()
        repository.extractToNewFolder(archive) { done, total -> extractUpdates += done to total }
        assertTrue(extractUpdates.isNotEmpty())
        assertEquals(extractUpdates.last().second, extractUpdates.last().first)
        assertTrue(extractUpdates.all { it.first in 0L..it.second })
        assertTrue(extractUpdates.zipWithNext().all { (previous, next) ->
            next.first >= previous.first && next.second == previous.second
        })
    }

    @Test
    fun rejectsZipSlipEntriesAndCleansPartialOutput() {
        val archive = File(root, "unsafe.zip")
        ZipOutputStream(archive.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("../outside.txt"))
            zip.write("unsafe".toByteArray())
            zip.closeEntry()
        }

        val result = runCatching { repository.extractToNewFolder(archive) }

        assertTrue(result.isFailure)
        assertFalse(File(root, "outside.txt").exists())
        assertFalse(File(root, "unsafe").exists())
    }
}
