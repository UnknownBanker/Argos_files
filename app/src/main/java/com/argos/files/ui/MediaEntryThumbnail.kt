package com.argos.files.ui

import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Image as ImageIcon
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.argos.files.data.MediaEntry
import com.argos.files.data.MediaKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun MediaEntryThumbnail(entry: MediaEntry) {
    val context = LocalContext.current
    val thumbnail by produceState<Bitmap?>(initialValue = null, entry.uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (entry.kind == MediaKind.AUDIO) return@runCatching null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(entry.uri, Size(144, 144), null)
                } else {
                    when (entry.kind) {
                        MediaKind.IMAGE -> MediaStore.Images.Thumbnails.getThumbnail(
                            context.contentResolver,
                            entry.id,
                            MediaStore.Images.Thumbnails.MINI_KIND,
                            null
                        )
                        MediaKind.VIDEO -> MediaStore.Video.Thumbnails.getThumbnail(
                            context.contentResolver,
                            entry.id,
                            MediaStore.Video.Thumbnails.MINI_KIND,
                            null
                        )
                        MediaKind.AUDIO -> null
                    }
                }
            }.getOrNull()
        }
    }

    Surface(
        color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.size(48.dp)
    ) {
        if (thumbnail != null) {
            Image(
                bitmap = thumbnail!!.asImageBitmap(),
                contentDescription = entry.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(48.dp)
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = when (entry.kind) {
                        MediaKind.IMAGE -> ImageIcon
                        MediaKind.VIDEO -> Icons.Default.VideoFile
                        MediaKind.AUDIO -> Icons.Default.AudioFile
                    },
                    contentDescription = null
                )
            }
        }
    }
}
