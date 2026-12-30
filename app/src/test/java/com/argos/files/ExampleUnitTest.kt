package com.argos.files

import com.argos.files.data.validateFileName
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun applicationId_isArgosFiles() {
        assertEquals("com.argos.files", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun fileName_isTrimmed() {
        assertEquals("report.pdf", validateFileName("  report.pdf  "))
    }

    @Test
    fun fileName_rejectsBlankAndDotNames() {
        listOf("", "   ", ".", "..").forEach(::assertInvalidName)
    }

    @Test
    fun fileName_rejectsSeparatorsAndControlCharacters() {
        listOf("a/b", "a\\b", "bad\nname").forEach(::assertInvalidName)
    }

    private fun assertInvalidName(name: String) {
        try {
            validateFileName(name)
            fail("Expected invalid file name to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected validation failure.
        }
    }
}
