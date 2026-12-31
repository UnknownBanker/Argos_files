package com.argos.files.ui

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.documentfile.provider.DocumentFile

/**
 * Shared contextual actions for file and folder items in both list and grid layouts.
 */
@Composable
internal fun FileItemActionsMenu(
    file: DocumentFile,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onDetails: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onArchive: () -> Unit,
    onBrowseArchive: () -> Unit,
    onExtract: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(text = { Text("Details") }, onClick = onDetails)
        if (!file.isDirectory) {
            DropdownMenuItem(text = { Text("Share") }, onClick = onShare)
        }
        DropdownMenuItem(text = { Text("Rename") }, onClick = onRename)
        DropdownMenuItem(text = { Text("Copy") }, onClick = onCopy)
        DropdownMenuItem(text = { Text("Move") }, onClick = onMove)
        DropdownMenuItem(text = { Text("Create ZIP") }, onClick = onArchive)
        if (!file.isDirectory && file.name.orEmpty().endsWith(".zip", ignoreCase = true)) {
            DropdownMenuItem(text = { Text("Browse archive") }, onClick = onBrowseArchive)
            DropdownMenuItem(text = { Text("Extract here") }, onClick = onExtract)
        }
        DropdownMenuItem(text = { Text("Delete") }, onClick = onDelete)
    }
}
