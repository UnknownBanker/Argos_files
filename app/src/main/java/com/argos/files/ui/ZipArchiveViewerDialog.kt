package com.argos.files.ui

import android.content.ContentResolver
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(archive.name ?: "ZIP archive", fontWeight = FontWeight.SemiBold)
                if (!loading && error == null) {
                    Text(
                        "${entries.size} items in this archive",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    loading -> Text("Reading archive…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    entries.isEmpty() -> Text("This archive is empty.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${selectedIndices.size} selected",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                            TextButton(
                                onClick = {
                                    selectedIndices = if (selectedIndices.size == entries.size) emptySet()
                                    else entries.map { it.index }.toSet()
                                }
                            ) {
                                Text(if (selectedIndices.size == entries.size) "Clear" else "Select all")
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            itemsIndexed(entries, key = { _, entry -> entry.index }) { _, entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = entry.index in selectedIndices,
                                        onCheckedChange = { checked ->
                                            selectedIndices = if (checked) selectedIndices + entry.index
                                            else selectedIndices - entry.index
                                        }
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(11.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Icon(
                                            if (entry.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                                            contentDescription = null,
                                            modifier = Modifier.padding(9.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            entry.name.trimEnd('/'),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!entry.isDirectory) {
                                            Text(
                                                if (entry.sizeBytes < 0) "Size unavailable" else formatArchiveSize(entry.sizeBytes),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            Text(
                                                "Folder",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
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
                ) { Text("Extract (${selectedIndices.size})") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

private fun formatArchiveSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = -1
    do {
        value /= 1024.0
        index++
    } while (value >= 1024.0 && index < units.lastIndex)
    return String.format(java.util.Locale.ROOT, "%.1f %s", value, units[index])
}
