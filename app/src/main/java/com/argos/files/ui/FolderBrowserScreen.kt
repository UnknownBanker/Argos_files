package com.argos.files.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Material3
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.argos.files.domain.model.FileItem

/** Reusable Compose browser with breadcrumbs, list/grid layout and explicit content states. */
@Composable
fun FolderBrowserScreen(
    state: FileUiState,
    onBreadcrumbClick: (Int) -> Unit,
    onItemClick: (FileItem) -> Unit,
    onSelectionChange: (FileItem) -> Unit,
    onToggleLayout: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            state.folderLabels.forEachIndexed { index, label ->
                TextButton(onClick = { onBreadcrumbClick(index) }) {
                    Text(if (index == state.folderLabels.lastIndex) label else "$label  ›")
                }
            }
            TextButton(onClick = onToggleLayout) { Text(if (state.grid) "यादी" else "ग्रिड") }
        }
        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(state.error)
                    TextButton(onClick = onRetry) { Text("पुन्हा प्रयत्न करा") }
                }
            }
            state.items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (state.searchQuery.isBlank()) "हा फोल्डर रिकामा आहे." else "काहीही सापडले नाही.")
            }
            state.grid -> LazyVerticalGrid(
                columns = GridCells.Adaptive(112.dp),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.items, key = { it.uri.toString() }) { item ->
                    FileGridItem(item, item.uri in state.selectedUris, { onItemClick(item) }, { onSelectionChange(item) })
                }
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(state.items, key = { it.uri.toString() }) { item ->
                    FileListItem(item, item.uri in state.selectedUris, { onItemClick(item) }, { onSelectionChange(item) })
                }
            }
        }
        state.progress?.let { progress ->
            androidx.compose.material3.LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun FileListItem(item: FileItem, selected: Boolean, onClick: () -> Unit, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(if (item.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile, contentDescription = null)
        Text(item.name, Modifier.weight(1f).padding(start = 12.dp))
        Checkbox(checked = selected, onCheckedChange = { onSelect() })
    }
}

@Composable
private fun FileGridItem(item: FileItem, selected: Boolean, onClick: () -> Unit, onSelect: () -> Unit) {
    Column(
        Modifier.clickable(onClick = onClick).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(if (item.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile, contentDescription = null)
        Text(item.name, maxLines = 2)
        Checkbox(checked = selected, onCheckedChange = { onSelect() })
    }
}
