package com.argos.files.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun FilePreviewDialog(file: DocumentFile, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val mime = (file.type ?: "").lowercase(java.util.Locale.ROOT)
    val isImage = mime.startsWith("image/")
    var text by remember(file.uri) { mutableStateOf<String?>(null) }
    var loading by remember(file.uri) { mutableStateOf(!isImage) }
    var errorText by remember(file.uri) { mutableStateOf<String?>(null) }

    LaunchedEffect(file.uri, isImage) {
        if (!isImage) {
            loading = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(file.uri)?.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8 * 1024)
                        var remaining = 256 * 1024
                        while (remaining > 0) {
                            val count = input.read(buffer, 0, minOf(buffer.size, remaining))
                            if (count <= 0) break
                            output.write(buffer, 0, count)
                            remaining -= count
                        }
                        output.toByteArray().toString(Charsets.UTF_8)
                    } ?: throw java.io.IOException("Unable to read this file.")
                }
            }
            result.onSuccess { text = it }.onFailure { errorText = it.message ?: "Unable to preview this file." }
            loading = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(file.name ?: "Preview", maxLines = 1) },
        text = {
            when {
                isImage -> AsyncImage(
                    model = file.uri,
                    contentDescription = file.name,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)
                )
                loading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                errorText != null -> Text(errorText!!, color = MaterialTheme.colorScheme.error)
                else -> Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                        Text(
                            text.orEmpty(),
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text("पूर्वावलोकनासाठी कमाल २५६ केबी मजकूर वाचला आहे.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("बंद करा") } }
    )
}
