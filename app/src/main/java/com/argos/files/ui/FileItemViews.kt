package com.argos.files.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile

@Composable
internal fun FileItemsGrid(
    files: List<DocumentFile>,
    selectedUris: Set<String>,
    selectionMode: Boolean,
    onOpen: (DocumentFile) -> Unit,
    onSelectionChange: (DocumentFile, Boolean) -> Unit,
    actions: @Composable (DocumentFile) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(files, key = { it.uri.toString() }) { file ->
            val selected = file.uri.toString() in selectedUris
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpen(file) },
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            if (file.isDirectory) Icons.Default.Folder else Icons.Default.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        if (selectionMode) {
                            Checkbox(
                                checked = selected,
                                onCheckedChange = { onSelectionChange(file, it) }
                            )
                        } else {
                            actions(file)
                        }
                    }
                    Text(
                        file.name ?: "Unnamed file",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2
                    )
                    Text(
                        if (file.isDirectory) "Folder" else file.type ?: "File",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun FileItemsList(
    files: List<DocumentFile>,
    selectedUris: Set<String>,
    selectionMode: Boolean,
    onOpen: (DocumentFile) -> Unit,
    onSelectionChange: (DocumentFile, Boolean) -> Unit,
    actions: @Composable (DocumentFile) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(files, key = { it.uri.toString() }) { file ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).clickable { onOpen(file) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        if (file.isDirectory) Icons.Default.Folder else Icons.Default.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(Modifier.weight(1f)) {
                        Text(file.name ?: "Unnamed file", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (file.isDirectory) "Folder" else file.type ?: "File",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (selectionMode) {
                    Checkbox(
                        checked = file.uri.toString() in selectedUris,
                        onCheckedChange = { onSelectionChange(file, it) }
                    )
                } else {
                    actions(file)
                }
            }
        }
    }
}

@Composable
internal fun FileItemActionButton(
    file: DocumentFile,
    expanded: Boolean,
    onExpand: () -> Unit,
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
    androidx.compose.foundation.layout.Box {
        IconButton(onClick = onExpand) {
            Icon(Icons.Default.MoreVert, contentDescription = "More options")
        }
        FileItemActionsMenu(
            file = file,
            expanded = expanded,
            onDismiss = onDismiss,
            onDetails = onDetails,
            onShare = onShare,
            onRename = onRename,
            onCopy = onCopy,
            onMove = onMove,
            onDelete = onDelete,
            onArchive = onArchive,
            onBrowseArchive = onBrowseArchive,
            onExtract = onExtract
        )
    }
}
