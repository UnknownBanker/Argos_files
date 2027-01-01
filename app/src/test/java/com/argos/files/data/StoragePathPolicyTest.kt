package com.argos.files.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class StoragePathPolicyTest {
    @Test fun resolvesSafeRelativePathInsideRoot() {
        val root = File("/storage/emulated/0")
        assertEquals(File("/storage/emulated/0/Documents/report.pdf"), StoragePathPolicy.resolveChild(root, "Documents/report.pdf"))
    }

    @Test fun rejectsTraversalAndAbsolutePaths() {
        val root = File("/storage/emulated/0")
        listOf("../secret", "Documents/../../secret", "/etc/passwd", "\\Windows\\system.ini", "a/./b").forEach {
            assertNull(StoragePathPolicy.resolveChild(root, it))
        }
    }
}
