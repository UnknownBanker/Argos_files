package com.argos.files.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class LocalFileRepositoryTest {
    private lateinit var root: File
    private lateinit var repository: LocalFileRepository

    @Before
    fun setUp() {
        root = Files.createTempDirectory("argos-files-test").toFile()
        repository = LocalFileRepository(rootProvider = { root })
    }

    @After
    fun tearDown() {
        root.deleteRecursivelyForTest()
    }

    @Test
    fun listsFoldersBeforeFilesAndSortsNames() {
        File(root, "z-file.txt").writeText("z")
        File(root, "A-file.txt").writeText("a")
        File(root, "B-folder").mkdir()
        File(root, "a-folder").mkdir()

        val names = repository.list(root).map { it.name }

        assertEquals(listOf("a-folder", "B-folder", "A-file.txt", "z-file.txt"), names)
    }

    @Test
    fun largestFilesReturnsOnlyTheLargestRequestedCount() {
        File(root, "small.bin").writeBytes(ByteArray(10))
        File(root, "medium.bin").writeBytes(ByteArray(100))
        File(root, "large.bin").writeBytes(ByteArray(1000))

        val results = repository.largestFiles(root, maxResults = 2)

        assertEquals(listOf("large.bin", "medium.bin"), results.map { it.name })
    }

    @Test
    fun searchesFilesByCategoryAcrossSubfolders() {
        val nested = File(root, "pictures/holiday").apply { mkdirs() }
        File(nested, "photo.jpg").writeText("image")
        File(nested, "notes.txt").writeText("text")
        File(root, "cover.png").writeText("image")

        val results = repository.searchByExtensions(root, FileCategory.IMAGES.extensions)

        assertEquals(setOf("photo.jpg", "cover.png"), results.map { it.name }.toSet())
    }

    @Test
    fun createsEmptyFile() {
        val created = repository.createFile(root, "notes.txt")

        assertTrue(created.isFile)
        assertEquals(0L, created.length())
    }

    @Test
    fun createsAndRenamesFolder() {
        val created = repository.createFolder(root, "New folder")
        val renamed = repository.rename(created, "Renamed")

        assertFalse(created.exists())
        assertTrue(renamed.isDirectory)
        assertEquals("Renamed", renamed.name)
    }

    @Test
    fun copiesAndMovesFiles() {
        val source = File(root, "source.txt").apply { writeText("argos") }
        val destination = repository.createFolder(root, "destination")

        val copied = repository.copy(source, destination)
        assertEquals("argos", copied.readText())
        assertTrue(source.exists())

        val moveDestination = repository.createFolder(root, "move-destination")
        val moved = repository.move(source, moveDestination)
        assertEquals("argos", moved.readText())
        assertFalse(source.exists())
    }

    @Test
    fun recursivelySearchesNestedFilesAndSkipsHiddenEntries() {
        val nested = File(root, "folder/nested").apply { mkdirs() }
        File(nested, "target-report.pdf").writeText("report")
        File(nested, ".hidden-report.pdf").writeText("hidden")

        val results = repository.search(root, "report")

        assertEquals(listOf("target-report.pdf"), results.map { it.name })
        assertEquals(nested.absolutePath, results.single().file.parent)
    }

    @Test
    fun recursiveSearchHonorsResultLimit() {
        File(root, "one.txt").writeText("1")
        File(root, "two.txt").writeText("2")
        File(root, "three.txt").writeText("3")

        assertEquals(2, repository.search(root, ".txt", maxResults = 2).size)
    }

    @Test
    fun batchCopyAndMoveWorkForMultipleFiles() {
        val first = File(root, "first.txt").apply { writeText("1") }
        val second = File(root, "second.txt").apply { writeText("2") }
        val copyTarget = repository.createFolder(root, "copies")

        val copied = repository.copyAll(listOf(first, second), copyTarget)
        assertEquals(listOf("1", "2"), copied.map { it.readText() })

        val moveTarget = repository.createFolder(root, "moves")
        val moved = repository.moveAll(listOf(first, second), moveTarget)
        assertEquals(listOf("1", "2"), moved.map { it.readText() })
        assertFalse(first.exists())
        assertFalse(second.exists())
    }

    @Test
    fun copiesAndMovesBetweenMountedStorageRoots() {
        val externalRoot = Files.createTempDirectory("argos-external-test").toFile()
        try {
            val source = File(externalRoot, "external.txt").apply { writeText("external data") }
            val crossStorageRepository = LocalFileRepository({ root }, listOf(root, externalRoot))
            val copyDestination = repository.createFolder(root, "external-copy")
            val copied = crossStorageRepository.copyAll(listOf(source), copyDestination)
            assertEquals("external data", copied.single().readText())
            assertTrue(source.exists())

            val moveDestination = repository.createFolder(root, "external-move")
            val moved = crossStorageRepository.moveAll(listOf(source), moveDestination)
            assertEquals("external data", moved.single().readText())
            assertFalse(source.exists())
        } finally {
            externalRoot.deleteRecursivelyForTest()
        }
    }

    @Test
    fun nestedSelectionCopiesOnlyTheSelectedParentFolder() {
        val parent = File(root, "parent/child").apply { mkdirs() }
        File(parent, "item.txt").writeText("data")
        val destination = repository.createFolder(root, "destination")

        val copied = repository.copyAll(listOf(parent.parentFile!!, parent), destination)

        assertEquals(1, copied.size)
        assertTrue(File(destination, "parent/child/item.txt").isFile)
        assertFalse(File(destination, "child").exists())
    }

    @Test
    fun nestedSelectionDeletesOnlyTheSelectedParentFolder() {
        val child = File(root, "parent/child").apply { mkdirs() }
        File(child, "item.txt").writeText("data")

        repository.delete(listOf(child.parentFile!!, child))

        assertFalse(child.parentFile!!.exists())
    }

    @Test
    fun batchCopyRejectsDuplicateNamesBeforeWritingAnything() {
        val first = File(root, "one/same.txt").apply { parentFile!!.mkdirs(); writeText("1") }
        val second = File(root, "two/same.txt").apply { parentFile!!.mkdirs(); writeText("2") }

        val result = runCatching { repository.copyAll(listOf(first, second), root) }

        assertTrue(result.isFailure)
        assertFalse(File(root, "same.txt").exists())
    }

    @Test
    fun recursivelyDeletesSelectedDirectory() {
        val folder = File(root, "folder/child").apply { mkdirs() }
        File(folder, "data.txt").writeText("data")

        repository.delete(listOf(folder.parentFile!!))

        assertFalse(folder.parentFile!!.exists())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPathOutsideStorage() {
        repository.createFolder(root.parentFile!!, "outside")
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesToDeleteStorageRoot() {
        repository.delete(listOf(root))
    }

    @Test
    fun copyAndMoveReportMonotonicByteProgress() {
        val source = File(root, "progress.bin").apply { writeBytes(ByteArray(8192)) }
        val copyTarget = repository.createFolder(root, "progress-copy")
        val copyUpdates = mutableListOf<Pair<Long, Long>>()
        repository.copyAll(listOf(source), copyTarget) { done, total -> copyUpdates += done to total }
        assertTrue(copyUpdates.isNotEmpty())
        assertEquals(8192L, copyUpdates.last().first)
        assertTrue(copyUpdates.all { it.first in 0L..it.second })
        assertTrue(copyUpdates.zipWithNext().all { (previous, next) ->
            next.first >= previous.first && next.second == previous.second
        })

        val moveTarget = repository.createFolder(root, "progress-move")
        val moveUpdates = mutableListOf<Pair<Long, Long>>()
        repository.moveAll(listOf(source), moveTarget) { done, total -> moveUpdates += done to total }
        assertEquals(8192L, moveUpdates.last().first)
        assertTrue(moveUpdates.zipWithNext().all { (a, b) -> b.first >= a.first })
    }



    private fun File.deleteRecursivelyForTest() {
        if (isDirectory) listFiles()?.forEach { it.deleteRecursivelyForTest() }
        delete()
    }
}
