package com.argos.files.data

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class ZipArchivePathTest {

    @Test
    fun acceptsSafeNestedFilePath() {
        assertEquals("Documents/Reports/annual report.pdf", normalizeArchiveEntryPath("Documents/Reports/annual report.pdf"))
    }

    @Test
    fun preservesDirectoryMarker() {
        assertEquals("Pictures/2026/", normalizeArchiveEntryPath("Pictures/2026/"))
    }

    @Test
    fun acceptsUnicodeNames() {
        assertEquals("माझ्या फाइल्स/अहवाल.pdf", normalizeArchiveEntryPath("माझ्या फाइल्स/अहवाल.pdf"))
    }

    @Test
    fun rejectsParentTraversalAndDotSegments() {
        listOf("../secret.txt", "folder/../../secret.txt", "./secret.txt", "folder/./secret.txt").forEach(::assertUnsafe)
    }

    @Test
    fun rejectsAbsoluteAndDriveQualifiedPaths() {
        listOf("/etc/passwd", "\\Windows\\system.ini", "C:/Windows/system.ini").forEach(::assertUnsafe)
    }

    @Test
    fun rejectsBackslashesEmptySegmentsAndControlCharacters() {
        listOf("folder\\secret.txt", "folder//secret.txt", "bad\u0000name.txt", "folder/").dropLast(1).forEach(::assertUnsafe)
    }

    @Test
    fun selectingDirectoryExpandsToItsChildrenButNotSimilarSiblingNames() {
        val entries = listOf(
            ZipArchiveEntryInfo(0, "Photos/", true, 0),
            ZipArchiveEntryInfo(1, "Photos/2026/image.jpg", false, 10),
            ZipArchiveEntryInfo(2, "Photos-old/image.jpg", false, 10),
            ZipArchiveEntryInfo(3, "Documents/report.pdf", false, 10)
        )
        assertEquals(setOf(0, 1), expandSelectedArchiveEntryIndices(entries, setOf(0)))
    }

    @Test
    fun duplicateEntryNamesRemainIndividuallySelectable() {
        val entries = listOf(
            ZipArchiveEntryInfo(0, "report.pdf", false, 10),
            ZipArchiveEntryInfo(1, "report.pdf", false, 20)
        )
        assertEquals(setOf(1), expandSelectedArchiveEntryIndices(entries, setOf(1)))
    }

    private fun assertUnsafe(path: String) {
        try {
            normalizeArchiveEntryPath(path)
            fail("Expected unsafe ZIP path to be rejected: $path")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }
}
