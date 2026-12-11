package com.example.campuslostandfound.screen

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.campuslostandfound.data.SupabaseClient
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Uploads local files and returns their public URLs. Throws if an upload fails. */
suspend fun uploadFiles(context: Context, uris: List<Uri>): List<String> = withContext(Dispatchers.IO) {
    val bucket = SupabaseClient.client.storage.from("item-images")
    uris.map { uri ->
        if (uri.scheme == "http" || uri.scheme == "https") return@map uri.toString()
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Cannot read file")
        require(bytes.size <= 5 * 1024 * 1024) { "Each file must be 5 MB or less" }
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(context.contentResolver.getType(uri)) ?: "jpg"
        val path = "${java.util.UUID.randomUUID()}.$ext"
        bucket.upload(path, bytes)
        bucket.publicUrl(path)
    }
}

@Composable
fun ZoomDialog(model: String, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AsyncImage(model = model, contentDescription = "Photo", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
        }
    }
}

/** Square thumbnails, 3 per row. [joined] holds one URL per line. */
@Composable
fun PhotoGrid(joined: String?) {
    var zoom by remember { mutableStateOf<String?>(null) }
    val urls = joined.orEmpty().split('\n').filter { it.isNotBlank() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        urls.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { url ->
                    AsyncImage(model = url, contentDescription = "Photo", contentScale = ContentScale.Crop,
                        modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(12.dp)).clickable { zoom = url })
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    zoom?.let { ZoomDialog(it) { zoom = null } }
}
