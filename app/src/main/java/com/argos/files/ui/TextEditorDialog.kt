package com.argos.files.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.io.File
import java.nio.channels.Channels
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.OpenOption
import java.nio.file.StandardOpenOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TextEditorDialog(
    file: File,
    allowedRoots: List<File>,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    var content by remember(file) { mutableStateOf<String?>(null) }
    var loadError by remember(file) { mutableStateOf<String?>(null) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(file) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val safeFile = requireSafeEditableFile(file, allowedRoots)
                require(safeFile.length() <= MAX_EDITABLE_BYTES) { "Files larger than 2 MB cannot be edited here." }
                val readOptions: Set<OpenOption> = setOf(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)
                Files.newByteChannel(safeFile.toPath(), readOptions).use { channel ->
                    Channels.newInputStream(channel).use { input -> input.readBytes().toString(Charsets.UTF_8) }
                }
            }
        }
        result.onSuccess { content = it }.onFailure { loadError = it.message ?: "Unable to read this file." }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(file.name, style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
                when {
                    content == null && loadError == null -> CircularProgressIndicator()
                    loadError != null -> Text(loadError!!, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
                    else -> OutlinedTextField(
                        value = content.orEmpty(),
                        onValueChange = { content = it; saveError = null },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 300.dp, max = 520.dp),
                        minLines = 12,
                        maxLines = 24,
                        label = { Text("Text content") }
                    )
                }
                saveError?.let { Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") }
                    TextButton(
                        onClick = {
                            val updated = content ?: return@TextButton
                            saving = true
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val safeFile = requireSafeEditableFile(file, allowedRoots)
                                        val options: Set<OpenOption> = setOf(
                                            StandardOpenOption.WRITE,
                                            StandardOpenOption.TRUNCATE_EXISTING,
                                            LinkOption.NOFOLLOW_LINKS
                                        )
                                        Files.newByteChannel(safeFile.toPath(), options).use { channel ->
                                            Channels.newOutputStream(channel).use { output ->
                                                output.write(updated.toByteArray(Charsets.UTF_8))
                                            }
                                        }
                                    }
                                }
                                saving = false
                                result.onSuccess {
                                    onSaved()
                                    onDismiss()
                                }.onFailure {
                                    saveError = it.message ?: "Unable to save this file."
                                }
                            }
                        },
                        enabled = content != null && loadError == null && !saving
                    ) { Text(if (saving) "Saving…" else "Save") }
                }
            }
        }
    }
}

private const val MAX_EDITABLE_BYTES = 2L * 1024 * 1024


private fun requireSafeEditableFile(file: File, allowedRoots: List<File>): File {
    require(!Files.isSymbolicLink(file.toPath())) { "Symbolic links cannot be edited." }
    val canonical = file.canonicalFile
    val allowed = allowedRoots.map { it.canonicalFile.toPath() }
    require(allowed.any { canonical.toPath().startsWith(it) }) { "This file is outside shared storage." }
    require(canonical.isFile) { "This file is no longer available." }
    return canonical
}
