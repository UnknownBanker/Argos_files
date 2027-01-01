package com.argos.files.ui

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import coil3.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.math.min

@Composable
internal fun FilePreviewDialog(file: DocumentFile, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val mime = (file.type ?: "").lowercase(java.util.Locale.ROOT)
    val name = file.name.orEmpty()
    val isImage = mime.startsWith("image/")
    val isPdf = mime == "application/pdf" || name.endsWith(".pdf", ignoreCase = true)
    var text by remember(file.uri) { mutableStateOf<String?>(null) }
    var pdfBitmap by remember(file.uri) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(file.uri) { mutableStateOf(!isImage) }
    var errorText by remember(file.uri) { mutableStateOf<String?>(null) }

    LaunchedEffect(file.uri, isImage, isPdf) {
        if (!isImage) {
            loading = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    if (isPdf) {
                        context.contentResolver.openFileDescriptor(file.uri, "r")?.use { descriptor ->
                            PdfRenderer(descriptor).use { renderer ->
                                if (renderer.pageCount == 0) throw IOException("This PDF has no pages.")
                                renderer.openPage(0).use { page ->
                                    val scale = min(1600f / page.width, 1600f / page.height).coerceAtMost(1f)
                                    val width = (page.width * scale).toInt().coerceAtLeast(1)
                                    val height = (page.height * scale).toInt().coerceAtLeast(1)
                                    Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
                                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    }
                                }
                            }
                        } ?: throw IOException("Unable to open this PDF.")
                    } else {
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
                        } ?: throw IOException("Unable to read this file.")
                    }
                }
            }
            result.onSuccess {
                if (isPdf) pdfBitmap = it as Bitmap else text = it as String
            }.onFailure { failure ->
                if (failure is CancellationException) throw failure
                errorText = failure.message ?: "Unable to preview this file."
            }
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
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    contentScale = ContentScale.Fit
                )
                loading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                errorText != null -> Text(errorText!!, color = MaterialTheme.colorScheme.error)
                isPdf -> Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pdfBitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = "First page of ${file.name}",
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentScale = ContentScale.Fit
                        )
                    }
                    Text(
                        "PDF preview · First page",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                    Text(
                        "Text preview is limited to 256 KB.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
