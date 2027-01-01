package com.argos.files.ui

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaFileTypeTest {
    @Test
    fun recognizesCommonVideoExtensionsWithoutCaseSensitivity() {
        listOf("mp4", "MKV", "mov", "webm", "avi", "3gp", "ts", "m4v").forEach {
            assertTrue("$it should be recognized as video", isVideoFile(it))
        }
    }

    @Test
    fun recognizesCommonAudioExtensionsWithoutCaseSensitivity() {
        listOf("mp3", "M4A", "wav", "ogg", "flac", "aac", "opus", "amr", "mid", "midi").forEach {
            assertTrue("$it should be recognized as audio", isAudioFile(it))
        }
    }

    @Test
    fun rejectsUnsupportedExtensions() {
        assertFalse(isVideoFile("pdf"))
        assertFalse(isAudioFile("jpg"))
    }

    @Test
    fun onlyRegularMediaFilesArePlayable() {
        val media = File.createTempFile("argos-media", ".mp4")
        val text = File.createTempFile("argos-text", ".txt")
        try {
            assertTrue(isPlayableMediaFile(media))
            assertFalse(isPlayableMediaFile(text))
            assertFalse(isPlayableMediaFile(File(media.parentFile, "missing.mp4")))
        } finally {
            media.delete()
            text.delete()
        }
    }
}
