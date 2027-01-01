package com.argos.files.data

import java.io.File

/** Pure path validation helper for tests and file-backed storage adapters. */
object StoragePathPolicy {
    /**
     * Resolves a relative child path beneath [root].
     * Returns null for absolute paths, traversal segments, or canonical paths outside the root.
     */
    fun resolveChild(root: File, relativePath: String): File? {
        if (relativePath.isBlank() || relativePath.startsWith('/') || relativePath.startsWith('\\')) return null
        if (relativePath.split('/', '\\').any { it == ".." || it == "." || it.isEmpty() }) return null
        return runCatching {
            val canonicalRoot = root.canonicalFile
            val candidate = File(canonicalRoot, relativePath).canonicalFile
            val prefix = canonicalRoot.path.trimEnd(File.separatorChar) + File.separator
            candidate.takeIf { it.path.startsWith(prefix) }
        }.getOrNull()
    }
}
