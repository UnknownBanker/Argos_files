package com.argos.files.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.argos.files.data.FileEntry
import com.argos.files.data.StorageAnalysis
import com.argos.files.data.StorageAnalysisRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

@Composable
fun CleanDashboard(
    root: File,
    storageRoots: List<File> = listOf(root),
    largeFiles: List<FileEntry>,
    isLoading: Boolean,
    error: String?,
    onBrowse: () -> Unit,
    onOpenFolder: (File) -> Unit
) {
    var analysis by remember { mutableStateOf<StorageAnalysis?>(null) }
    var analysisError by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }
    LaunchedEffect(storageRoots) {
        scanning = true
        analysisError = null
        val result = withContext(Dispatchers.IO) {
            runCatching { StorageAnalysisRepository().analyze(storageRoots) }
        }
        analysis = result.getOrNull()
        analysisError = result.exceptionOrNull()?.message
        scanning = false
    }
    val storage = analysis?.let { it.totalBytes to it.freeBytes }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text("Clean", color = Color(0xFF202124), style = androidx.compose.material3.MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        storage?.let { (total, free) ->
            val used = (total - free).coerceAtLeast(0L)
            val fraction = if (total > 0L) (used.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
            Surface(color = Color(0xFFF8F9FA), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Storage, contentDescription = null, tint = Color(0xFF1A73E8))
                        Text("Storage overview", color = Color(0xFF202124), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp))
                    }
                    Text("${formatCleanBytes(used)} used", color = Color(0xFF202124), style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
                    Box(Modifier.fillMaxWidth().height(8.dp).background(Color(0xFFE5E7EB), CircleShape)) {
                        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Color(0xFF1A73E8), CircleShape))
                    }
                    Text("${formatCleanBytes(free)} free of ${formatCleanBytes(total)}", color = Color(0xFF5F6368), style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                    analysis?.roots?.forEach { volume ->
                        Text("${volume.root.name.ifBlank { "Internal storage" }} · ${formatCleanBytes(volume.usedBytes)} used · ${formatCleanBytes(volume.freeBytes)} free", color = Color(0xFF5F6368), style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = onBrowse) { Text("Browse storage") }
                }
            }
        }
        Text("Storage breakdown", color = Color(0xFF202124), style = androidx.compose.material3.MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (scanning) CircularProgressIndicator()
        analysisError?.let { Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.error) }
        analysis?.let { Text("${it.scannedFiles} files scanned${if (it.scanErrors > 0) " · ${it.scanErrors} folders could not be read" else ""}", color = Color(0xFF5F6368), style = androidx.compose.material3.MaterialTheme.typography.labelSmall) }
        analysis?.categories?.forEach { category ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${category.label} · ${category.fileCount} files", color = Color(0xFF202124), style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                Text(formatCleanBytes(category.bytes), color = Color(0xFF5F6368), style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
            }
        }
        Text("Largest files", color = Color(0xFF202124), style = androidx.compose.material3.MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        val displayedLargeFiles = analysis?.largestFiles ?: largeFiles
        when {
            isLoading && analysis == null -> CircularProgressIndicator()
            error != null && analysis == null -> Text(error, color = androidx.compose.material3.MaterialTheme.colorScheme.error)
            displayedLargeFiles.isEmpty() -> Text("No large files found.", color = Color(0xFF5F6368))
            else -> LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(displayedLargeFiles, key = { it.path }) { entry ->
                    Surface(color = Color(0xFFF8F9FA), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.InsertDriveFile, contentDescription = null, tint = Color(0xFF5F6368), modifier = Modifier.size(22.dp))
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(entry.name, color = Color(0xFF202124), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${formatCleanBytes(entry.sizeBytes)} · ${entry.file.parent.orEmpty()}", color = Color(0xFF5F6368), style = androidx.compose.material3.MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton(onClick = { onOpenFolder(entry.file.parentFile ?: root) }) { Text("Review") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShareDashboard(
    recentFiles: List<FileEntry>,
    onShare: (File) -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Share", color = Color(0xFF202124), style = androidx.compose.material3.MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text("Recently opened files", color = Color(0xFF5F6368), style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
        if (recentFiles.isEmpty()) {
            Text("Open a file to see it here.", color = Color(0xFF5F6368))
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(recentFiles, key = { it.path }) { entry ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.name, color = Color(0xFF202124), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(entry.file.parent.orEmpty(), color = Color(0xFF5F6368), style = androidx.compose.material3.MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onShare(entry.file) }) {
                            Icon(Icons.Default.Share, contentDescription = "Share ${entry.name}", tint = Color(0xFF1A73E8))
                        }
                    }
                }
            }
        }
    }
}

private fun formatCleanBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = -1
    do { value /= 1024.0; index++ } while (value >= 1024 && index < units.lastIndex)
    return String.format(java.util.Locale.getDefault(), "%.1f %s", value, units[index])
}
