package com.argos.files.ui

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import org.json.JSONArray
import org.json.JSONObject

internal data class FolderShortcut(
    val rootUri: String,
    val documentIds: List<String>,
    val name: String
)

internal object FolderShortcutStore {
    private const val PREFS = "argos_files"

    fun idsFromStack(stack: List<DocumentFile>): List<String> =
        stack.drop(1).mapNotNull { folder ->
            runCatching { DocumentsContract.getDocumentId(folder.uri) }.getOrNull()
        }

    fun fromStack(rootUri: String, stack: List<DocumentFile>): FolderShortcut? {
        if (stack.isEmpty()) return null
        val ids = idsFromStack(stack)
        if (ids.size != stack.size - 1) return null
        return FolderShortcut(rootUri, ids, stack.last().name ?: "Storage")
    }

    fun load(context: Context, key: String): List<FolderShortcut> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val ids = item.getJSONArray("ids")
                    add(
                        FolderShortcut(
                            rootUri = item.getString("root"),
                            documentIds = buildList { for (i in 0 until ids.length()) add(ids.getString(i)) },
                            name = item.getString("name")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun add(context: Context, key: String, shortcut: FolderShortcut, limit: Int): List<FolderShortcut> {
        val updated = (listOf(shortcut) + load(context, key).filterNot {
            it.rootUri == shortcut.rootUri && it.documentIds == shortcut.documentIds
        }).take(limit)
        save(context, key, updated)
        return updated
    }

    fun remove(context: Context, key: String, shortcut: FolderShortcut): List<FolderShortcut> {
        val updated = load(context, key).filterNot {
            it.rootUri == shortcut.rootUri && it.documentIds == shortcut.documentIds
        }
        save(context, key, updated)
        return updated
    }

    fun resolveStack(context: Context, shortcut: FolderShortcut): List<DocumentFile>? {
        val treeUri = Uri.parse(shortcut.rootUri)
        val hasAccess = context.contentResolver.persistedUriPermissions.any {
            it.uri == treeUri && it.isReadPermission
        }
        if (!hasAccess) return null
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return null
        if (!root.isDirectory || !root.canRead()) return null
        val stack = mutableListOf(root)
        var folder = root
        shortcut.documentIds.forEach { expectedId ->
            folder = folder.listFiles().firstOrNull { child ->
                child.isDirectory && runCatching {
                    DocumentsContract.getDocumentId(child.uri) == expectedId
                }.getOrDefault(false)
            } ?: return null
            stack += folder
        }
        return stack
    }

    private fun save(context: Context, key: String, shortcuts: List<FolderShortcut>) {
        val array = JSONArray()
        shortcuts.forEach { shortcut ->
            val ids = JSONArray()
            shortcut.documentIds.forEach(ids::put)
            array.put(
                JSONObject()
                    .put("root", shortcut.rootUri)
                    .put("ids", ids)
                    .put("name", shortcut.name)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(key, array.toString())
            .apply()
    }
}
