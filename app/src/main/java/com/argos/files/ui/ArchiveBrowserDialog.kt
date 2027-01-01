package com.argos.files.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.argos.files.data.ArchiveEntry
import com.argos.files.data.ArchiveRepository
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ArchiveBrowserDialog(
    archive: File,
    repository: ArchiveRepository,
    onDismiss: () -> Unit,
    onExtractEntry: (String) -> Unit
) {
    val result by produceState<Result<List<ArchiveEntry>>?>(initialValue = null, archive, repository) {
        value = withContext(Dispatchers.IO) { runCatching { repository.listEntries(archive) } }
    }
    val entries = result?.getOrNull()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 680.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(archive.name, color = Color(0xFF202124), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("ZIP archive contents", color = Color(0xFF5F6368), style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close archive") }
                }
                when {
                    result == null -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    result!!.isFailure -> Text(
                        result!!.exceptionOrNull()?.message ?: "Unable to read this archive.",
                        color = androidx.compose.material3.MaterialTheme.colorScheme.error
                    )
                    entries.isNullOrEmpty() -> Text("This archive is empty.", color = Color(0xFF5F6368))
                    else -> LazyColumn(modifier = Modifier.heightIn(max = 520.dp)) {
                        items(entries, key = { it.name }) { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (entry.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                                    contentDescription = null,
                                    tint = Color(0xFF1A73E8)
                                )
                                Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
                                    Text(entry.name, color = Color(0xFF202124), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (entry.isDirectory) "Folder" else if (entry.sizeBytes >= 0) formatArchiveBytes(entry.sizeBytes) else "Size unavailable",
                                        color = Color(0xFF5F6368),
                                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (!entry.isDirectory) {
                                    TextButton(onClick = { onExtractEntry(entry.name) }) { Text("Extract") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


private fun formatArchiveBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = -1
    do {
        value /= 1024.0
        index++
    } while (value >= 1024 && index < units.lastIndex)
    return String.format(java.util.Locale.getDefault(), "%.1f %s", value, units[index])
}
