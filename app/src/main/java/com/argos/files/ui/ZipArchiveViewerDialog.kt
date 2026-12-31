package com.argos.files.ui

import android.content.ContentResolver
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.argos.files.data.ZipArchiveEntryInfo
import com.argos.files.data.ZipArchiveOperations
import com.argos.files.data.expandSelectedArchiveEntryIndices
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun ZipArchiveViewerDialog(
    resolver: ContentResolver,
    archive: DocumentFile,
    onDismiss: () -> Unit,
    onExtractSelected: (Set<Int>) -> Unit,
    onExtractAndOpen: (Int) -> Unit
) {
    var entries by remember(archive.uri) { mutableStateOf<List<ZipArchiveEntryInfo>>(emptyList()) }
    var loading by remember(archive.uri) { mutableStateOf(true) }
    var error by remember(archive.uri) { mutableStateOf<String?>(null) }
    var selectedIndices by remember(archive.uri) { mutableStateOf<Set<Int>>(emptySet()) }
    LaunchedEffect(archive.uri) {
        try {
            entries = withContext(Dispatchers.IO) {
                ZipArchiveOperations.listArchiveEntries(resolver, archive)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = failure.message ?: "Unable to read ZIP archive."
        } finally {
            loading = false
        }
    }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(archive.name ?: "ZIP archive") },
        text = {
            Column {
                when {
                    loading -> Text("Reading archive…")
                    error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    entries.isEmpty() -> Text("This archive is empty.")
                    else -> {
                        Text(entries.size.toString() + " entries", style = MaterialTheme.typography.labelMedium)
                        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                            itemsIndexed(entries, key = { _, entry -> entry.index }) { _, entry ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = entry.index in selectedIndices,
                                        onCheckedChange = { checked ->
                                            selectedIndices = if (checked) selectedIndices + entry.index
                                            else selectedIndices - entry.index
                                        }
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text((if (entry.isDirectory) "📁 " else "📄 ") + entry.name.trimEnd('/'))
                                        if (!entry.isDirectory) Text(
                                            if (entry.sizeBytes < 0) "Size unavailable" else entry.sizeBytes.toString() + " bytes",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }, confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val singleFile = entries.firstOrNull { it.index in selectedIndices && !it.isDirectory }
                    ?.takeIf { selectedIndices.size == 1 }
                if (singleFile != null) {
                    TextButton(
                        enabled = !loading && error == null,
                        onClick = { onExtractAndOpen(singleFile.index) }
                    ) { Text("Extract & open") }
                }
                TextButton(
                    enabled = selectedIndices.isNotEmpty() && !loading && error == null,
                    onClick = { onExtractSelected(expandSelectedArchiveEntryIndices(entries, selectedIndices)) }
                ) { Text("Extract selected (${selectedIndices.size})") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        })
}