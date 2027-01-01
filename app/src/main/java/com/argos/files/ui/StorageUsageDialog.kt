package com.argos.files.ui

import android.content.Context
import android.os.StatFs
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.argos.files.data.StorageAccessManager
import com.argos.files.data.StorageLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private data class StorageUsageItem(
    val name: String,
    val totalBytes: Long,
    val availableBytes: Long,
    val isRemovable: Boolean
) {
    val usedBytes: Long get() = (totalBytes - availableBytes).coerceAtLeast(0L)
    val usedFraction: Float get() =
        if (totalBytes > 0L) (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
        else 0f
}

@Composable
internal fun StorageUsageDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<StorageUsageItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(context) {
        isLoading = true
        errorMessage = null
        val result = withContext(Dispatchers.IO) {
            runCatching { loadStorageUsage(context) }
        }
        result.onSuccess { items = it }
            .onFailure { failure ->
                if (failure is CancellationException) throw failure
                errorMessage = "Storage information is currently unavailable."
            }
        isLoading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Storage usage") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                when {
                    isLoading -> Text("Checking available storage…")
                    errorMessage != null -> Text(
                        errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error
                    )
                    items.isEmpty() -> Text("No mounted storage volumes were found.")
                    else -> items.forEach { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                item.name + if (item.isRemovable) " · Removable" else "",
                                style = MaterialTheme.typography.titleSmall
                            )
                            LinearProgressIndicator(
                                progress = { item.usedFraction },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "${formatStorageBytes(item.usedBytes)} used",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                                Text(
                                    "${formatStorageBytes(item.availableBytes)} free",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${formatStorageBytes(item.totalBytes)} total",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Text(
                    "Values are reported by Android for each mounted volume. SD card and USB volumes appear when All files access is granted. These values describe filesystem capacity, not the size of files indexed by Argos Files.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private fun loadStorageUsage(context: Context): List<StorageUsageItem> {
    val locations = buildList {
        val primary = StorageAccessManager.primarySharedStorageRoot()
        add(
            StorageLocation(
                name = "Internal shared storage",
                root = primary,
                isPrimary = true,
                isRemovable = false
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && StorageAccessManager.hasAllFilesAccess()) {
            addAll(StorageAccessManager.availableSharedVolumes(context).filterNot { it.isPrimary })
        }
    }
    return locations
        .distinctBy { runCatching { it.root.canonicalPath }.getOrDefault(it.root.absolutePath) }
        .mapNotNull { location ->
            runCatching {
                val stats = StatFs(location.root.absolutePath)
                val total = stats.totalBytes.coerceAtLeast(0L)
                val available = stats.availableBytes.coerceIn(0L, total)
                if (total <= 0L) return@mapNotNull null
                StorageUsageItem(location.name, total, available, location.isRemovable)
            }.getOrNull()
        }
}

private fun formatStorageBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB", "PB")
    var value = bytes.toDouble()
    var unitIndex = -1
    while (value >= 1024.0 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex++
    }
    return String.format(Locale.ROOT, "%.1f %s", value, units[unitIndex])
}
