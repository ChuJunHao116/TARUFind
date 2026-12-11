package com.example.campuslostandfound.screen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.campuslostandfound.data.ItemRepositoryInstance
import com.example.campuslostandfound.model.Item
import com.example.campuslostandfound.util.Validators
import kotlinx.coroutines.launch

@Composable
fun EditItemDialog(item: Item, onClose: () -> Unit, onSaved: () -> Unit) {
    var title by remember { mutableStateOf(item.title) }
    var location by remember { mutableStateOf(item.locationName) }
    var description by remember { mutableStateOf(item.description.orEmpty()) }
    var photos by remember { mutableStateOf(item.imageUrl.orEmpty().split('\n').filter { it.isNotBlank() }.map { Uri.parse(it) }) }
    var error by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var zoom by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { photos = photos + it }
    zoom?.let { ZoomDialog(it) { zoom = null } }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Edit Post") },
        text = {
            Column(
                Modifier
                    .clearFocusOnTap(androidx.compose.ui.platform.LocalFocusManager.current)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(title, { title = it }, label = { Text("Item name") })
                OutlinedTextField(location, { location = it }, label = { Text("Location") })
                OutlinedTextField(description, { description = it }, label = { Text("Description") })
                photos.forEach { uri ->
                    Row {
                        TextButton(onClick = { photos = photos - uri }) { Text("✕") }
                        AsyncImage(uri, "Photo", Modifier.size(80.dp))
                        TextButton(onClick = { zoom = uri.toString() }) { Text("View") }
                    }
                }
                TextButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Add photos") }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                val problem = Validators.item(title, location, description, photos.size)
                if (problem != null) error = problem else scope.launch {
                    saving = true
                    try {
                        val urls = uploadFiles(context, photos).joinToString("\n")
                        ItemRepositoryInstance.editItem(item.id, title.trim(), location.trim(), description.trim(), urls)
                        onSaved()
                    } catch (e: Exception) {
                        error = "Save failed: ${e.message}"
                    }
                    saving = false
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}
