package com.argos.files.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecursiveFileSearchTest {
    @Test
    fun matchesFileNameIgnoringCase() {
        assertTrue(matchesSearchQuery("Annual-Report.PDF", "application/pdf", "annual"))
    }

    @Test
    fun matchesMimeType() {
        assertTrue(matchesSearchQuery("photo.bin", "image/jpeg", "IMAGE"))
    }

    @Test
    fun rejectsUnmatchedQueries() {
        assertFalse(matchesSearchQuery("notes.txt", "text/plain", "spreadsheet"))
    }

    @Test
    fun rejectsBlankQueries() {
        assertFalse(matchesSearchQuery("notes.txt", "text/plain", "   "))
    }

    @Test
    fun supportsUnicodeNames() {
        assertTrue(matchesSearchQuery("रिपोर्ट.pdf", "application/pdf", "रिपोर्ट"))
    }
}
