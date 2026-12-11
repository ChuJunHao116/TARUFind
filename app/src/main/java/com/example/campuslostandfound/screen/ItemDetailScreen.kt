package com.example.campuslostandfound.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.campuslostandfound.model.Conversation
import com.example.campuslostandfound.model.Item
import com.example.campuslostandfound.viewmodel.NotificationViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailScreen(
    item: Item?,
    onBack: () -> Unit,
    onStartChat: (Conversation) -> Unit,
    onSubmitClaim: (Item, String) -> Unit,
    onUpdateStatus: (Long, String) -> Unit
) {
    if (item == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Item Details") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Item not found or unavailable.", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onBack) { Text("Go Back") }
                }
            }
        }
        return
    }

    val scrollState = rememberScrollState()
    val notificationViewModel = remember { NotificationViewModel() }
    val currentUserId = com.example.campuslostandfound.data.UserRepositoryInstance.currentUser.value?.studentId.orEmpty() // Current logged in student ID
    val isMine = item.reporterStudentId == currentUserId

    val isFoundPost = item.itemType.equals("Found", ignoreCase = true)
    val rightButtonText = if (isFoundPost) "Submit Claim" else "Report Found"
    val claimType = if (isFoundPost) "CLAIM" else "FOUND_REPORT"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Item Details", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(16.dp)) {
                    if (isMine) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onUpdateStatus(item.id, "Resolved") },
                                shape = RoundedCornerShape(50.dp),
                                modifier = Modifier.weight(1f).height(54.dp)
                            ) {
                                Text("Mark as Returned")
                            }
                            Button(
                                onClick = { onUpdateStatus(item.id, "Deleted"); onBack() },
                                shape = RoundedCornerShape(50.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                                modifier = Modifier.weight(1f).height(54.dp)
                            ) {
                                Text("Delete Post")
                            }
                        }
                    } else {
                        // Dual buttons: Contact & Submit Claim / Report Found
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    try {
                                        val conv = notificationViewModel.getOrCreateConversation(
                                            studentId = item.reporterStudentId.ifBlank { "0000000" },
                                            contactName = "Campus Reporter",
                                            itemTitle = item.title,
                                            itemType = item.itemType
                                        )
                                        onStartChat(conv)
                                    } catch (e: Exception) {
                                        // Fallback
                                    }
                                },
                                shape = RoundedCornerShape(50.dp),
                                modifier = Modifier.weight(1f).height(54.dp)
                            ) {
                                Text("Contact", fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = { onSubmitClaim(item, claimType) },
                                shape = RoundedCornerShape(50.dp),
                                modifier = Modifier.weight(1f).height(54.dp)
                            ) {
                                Text(rightButtonText, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (item.itemType == "Lost") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = item.itemType,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (item.itemType == "Lost") MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = "Reported: ${item.dateReported}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📍", style = MaterialTheme.typography.bodyLarge)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Last seen: ${item.locationName}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📁", style = MaterialTheme.typography.bodyLarge)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Category: ${item.categoryName}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }
                }
            }

            if (!item.description.isNullOrBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = "Description", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(text = item.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            PhotoGrid(item.imageUrl)
            FavouriteNote(item.id)

            var editing by remember { mutableStateOf(false) }
            if (isMine) androidx.compose.material3.OutlinedButton(onClick = { editing = true }) { Text("Edit Post") }
            if (editing) EditItemDialog(item, onClose = { editing = false }, onSaved = { editing = false; onBack() })

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.reporterStudentId.take(1).uppercase().ifEmpty { "U" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(text = "Campus Reporter", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(text = "Student ID: ${item.reporterStudentId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
