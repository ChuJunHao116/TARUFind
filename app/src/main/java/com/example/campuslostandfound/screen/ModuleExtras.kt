package com.example.campuslostandfound.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.campuslostandfound.data.ItemRepositoryInstance
import com.example.campuslostandfound.data.NotificationRepositoryInstance
import com.example.campuslostandfound.model.ChatMessage

/** Private note on a saved item (the Update part of Favourites). */
@Composable
fun FavouriteNote(itemId: Long) {
    val favourites by ItemRepositoryInstance.favouriteItemIds.collectAsState()
    val notes by ItemRepositoryInstance.notes.collectAsState()
    if (itemId !in favourites) {
        TextButton(onClick = { ItemRepositoryInstance.toggleFavourite(itemId) }) { Text("Save to favourites") }
        return
    }
    var note by remember(itemId, notes[itemId]) { mutableStateOf(notes[itemId].orEmpty()) }
    var errorMessage by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = note,
            onValueChange = {
                note = it
                if (errorMessage.isNotEmpty()) errorMessage = ""
            },
            label = { Text("My note") },
            isError = errorMessage.isNotEmpty() || note.length > 200,
            supportingText = {
                if (errorMessage.isNotEmpty()) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error)
                } else if (note.length > 200) {
                    Text("Note must be 200 characters or less.", color = MaterialTheme.colorScheme.error)
                } else {
                    Text("${note.length}/200")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Row {
            TextButton(
                onClick = {
                    if (note.trim().isBlank()) {
                        errorMessage = "Note cannot be empty."
                    } else if (note.length > 200) {
                        errorMessage = "Note must be 200 characters or less."
                    } else {
                        errorMessage = ""
                        ItemRepositoryInstance.saveNote(itemId, note.trim())
                    }
                }
            ) { Text("Save note") }
            TextButton(onClick = { ItemRepositoryInstance.toggleFavourite(itemId) }) { Text("Remove favourite") }
        }
    }
}

/** Edit or delete one of my own messages. */
@Composable
fun MessageActions(msg: ChatMessage) {
    var open by remember { mutableStateOf(false) }
    var text by remember(msg.message) { mutableStateOf(msg.message) }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        TextButton(onClick = { open = true }) { Text("⋯") }
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text("My message") },
        text = {
            if (msg.messageType == "TEXT") OutlinedTextField(text, { text = it.take(500) },
                isError = text.isBlank(), supportingText = { if (text.isBlank()) Text("Message cannot be empty.") })
        },
        confirmButton = {
            if (msg.messageType == "TEXT") TextButton(enabled = text.isNotBlank(),
                onClick = { NotificationRepositoryInstance.editMessage(msg.id, text.trim()); open = false }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = { NotificationRepositoryInstance.deleteMessage(msg.id); open = false }) { Text("Delete") }
        }
    )
}
