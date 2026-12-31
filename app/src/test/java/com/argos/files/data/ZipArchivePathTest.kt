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

    private fun assertUnsafe(path: String) {
        try {
            normalizeArchiveEntryPath(path)
            fail("Expected unsafe ZIP path to be rejected: $path")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }
}
