package com.argos.files.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import com.argos.files.data.StorageAccessManager
import com.argos.files.domain.model.FileItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class PreviewType { IMAGE, TEXT, EXTERNAL }

/** Opens images in Coil, text/JSON in an in-app sheet, and other formats with URI read grants. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilePreviewSheet(item: FileItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    when (previewType(item)) {
        PreviewType.IMAGE -> ModalBottomSheet(onDismissRequest = onDismiss) {
            AsyncImage(
                model = item.uri,
                contentDescription = item.name,
                modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp).padding(16.dp)
            )
        }
        PreviewType.TEXT -> {
            val textState = produceState<String?>(initialValue = null, item.uri) {
                value = withContext(Dispatchers.IO) { readTextPreview(context, item.uri) }
            }
            ModalBottomSheet(onDismissRequest = onDismiss) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.name)
                    if (textState.value == null) CircularProgressIndicator()
                    else Text(textState.value!!, Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()))
                }
            }
        }
        PreviewType.EXTERNAL -> {
            val opened = runCatching { openWithExternalApp(context, item.uri, item.mimeType) }.isSuccess
            if (!opened) AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("फाइल उघडता आली नाही") },
                text = { Text("या प्रकारची फाइल उघडणारे ॲप उपलब्ध नाही.") },
                confirmButton = { TextButton(onClick = onDismiss) { Text("ठीक आहे") } }
            ) else Dialog(onDismissRequest = onDismiss) {
                Column(Modifier.padding(16.dp)) { Text("फाइल बाह्य ॲपमध्ये उघडली.") }
            }
        }
    }
}

/** Builds and launches ACTION_VIEW with a narrowly granted read URI. */
fun openWithExternalApp(context: Context, source: Uri, mimeType: String?) {
    val safeUri = StorageAccessManager.shareableUri(context, source)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(safeUri, mimeType ?: "*/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = ClipData.newUri(context.contentResolver, "Argos file", safeUri)
    }
    try {
        context.startActivity(intent)
    } catch (error: ActivityNotFoundException) {
        throw IllegalStateException("No application can open this file type.", error)
    }
}

private fun previewType(item: FileItem): PreviewType {
    val mime = item.mimeType.orEmpty().lowercase()
    val extension = item.name.substringAfterLast('.', "").lowercase()
    return when {
        mime.startsWith("image/") || extension in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic") -> PreviewType.IMAGE
        mime.startsWith("text/") || mime in setOf("application/json", "application/xml") ||
            extension in setOf("txt", "md", "json", "xml", "csv", "log", "yaml", "yml") -> PreviewType.TEXT
        else -> PreviewType.EXTERNAL
    }
}

private fun readTextPreview(context: Context, uri: Uri): String = runCatching {
    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
        val buffer = CharArray(MAX_TEXT_CHARS)
        val count = reader.read(buffer)
        if (count < 0) "फाइल रिकामी आहे." else buildString {
            append(buffer, 0, count)
            if (count == MAX_TEXT_CHARS) append("\n\n… पुढील मजकूर दाखवलेला नाही.")
        }
    } ?: "फाइल वाचता आली नाही."
}.getOrElse { "फाइल वाचता आली नाही: ${it.message.orEmpty()}" }

private const val MAX_TEXT_CHARS = 512 * 1024
