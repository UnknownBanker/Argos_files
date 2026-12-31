package com.argos.files.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.documentfile.provider.DocumentFile
import androidx.compose.ui.unit.dp

@Composable
internal fun FileConflictDialog(
    conflictNames: List<String>,
    onReplace: () -> Unit,
    onKeepBoth: () -> Unit,
    onSkipExisting: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Matching names found") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${conflictNames.size} item(s) already exist in the selected destination.")
                conflictNames.take(5).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                if (conflictNames.size > 5) Text("and ${conflictNames.size - 5} more…")
                Text("Choose how to handle name conflicts. Overwrite replaces the destination item; Skip existing leaves it unchanged. Keep both preserves both copies.")
            }
        },
        confirmButton = {
            TextButton(onClick = onReplace) { Text("Overwrite") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onKeepBoth) { Text("Keep both") }
                TextButton(onClick = onSkipExisting) { Text("Skip existing") }
                TextButton(onClick = onCancel) { Text("Cancel") }
            }
        }
    )
}

@Composable
internal fun FileBatchDeleteDialog(
    itemCount: Int,
    isWorking: Boolean,
    onDelete: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isWorking) onCancel() },
        title = { Text("Delete selected items?") },
        text = { Text("$itemCount item${if (itemCount == 1) "" else "s"} will be permanently deleted.") },
        confirmButton = {
            TextButton(enabled = !isWorking, onClick = onDelete) { Text("Delete") }
        },
        dismissButton = {
            TextButton(enabled = !isWorking, onClick = onCancel) { Text("Cancel") }
        }
    )
}

@Composable
internal fun FileDetailsDialog(
    file: DocumentFile?,
    onDismiss: () -> Unit
) {
    if (file == null) return
    val size = if (file.isDirectory) "Folder" else formatFileSize(file.length())
    val modified = file.lastModified().takeIf { it > 0L }?.let {
        android.text.format.DateFormat.format("dd MMM yyyy, HH:mm", it).toString()
    } ?: "Unavailable"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(file.name ?: "Item details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Type: ${if (file.isDirectory) "Folder" else file.type ?: "Unknown"}")
                Text("Size: $size")
                Text("Modified: $modified")
                Text("Readable: ${if (file.canRead()) "Yes" else "No"}")
                Text("Writable: ${if (file.canWrite()) "Yes" else "No"}")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

private fun formatFileSize(bytes: Long): String {
    if (bytes < 0L) return "Unavailable"
    if (bytes < 1024L) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = -1
    do {
        value /= 1024.0
        unit++
    } while (value >= 1024.0 && unit < units.lastIndex)
    return String.format(java.util.Locale.getDefault(), "%.1f %s", value, units[unit])
}
