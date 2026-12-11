package com.example.campuslostandfound.screen

import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.campuslostandfound.model.AppNotification
import com.example.campuslostandfound.model.ChatMessage
import com.example.campuslostandfound.model.Conversation
import com.example.campuslostandfound.model.Item
import com.example.campuslostandfound.util.LanguageManager
import com.example.campuslostandfound.viewmodel.NotificationViewModel

sealed class MessageScreenRoute {
    object MainHub : MessageScreenRoute()
    data class Chat(val conversation: Conversation) : MessageScreenRoute()
    data class ItemDetail(val item: Item) : MessageScreenRoute()
    data class SubmitClaim(val item: Item, val claimType: String) : MessageScreenRoute()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationRoot(viewModel: NotificationViewModel = remember { NotificationViewModel() }, onTabSelected: (Int) -> Unit = {}) {
    val backStack = remember { mutableStateListOf<MessageScreenRoute>(MessageScreenRoute.MainHub) }
    var selectedTopTab by remember { mutableStateOf(0) } // 0: Chats, 1: Notifications

    val popBack: () -> Unit = {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }
    val pushRoute: (MessageScreenRoute) -> Unit = { newRoute ->
        backStack.add(newRoute)
    }

    androidx.activity.compose.BackHandler(enabled = backStack.size > 1) {
        popBack()
    }

    val conversations by viewModel.conversations.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val claimViewModel = remember { com.example.campuslostandfound.viewmodel.ClaimViewModel() }

    val currentRoute = backStack.lastOrNull() ?: MessageScreenRoute.MainHub

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (val route = currentRoute) {
            is MessageScreenRoute.MainHub -> {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text(LanguageManager.getString("messages_and_chats"), fontWeight = FontWeight.Bold) },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                        )
                    },
                    bottomBar = {
                        IndeedBottomBar(selectedTab = 2, onTabSelected = onTabSelected)
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 16.dp)
                    ) {
                        // Pill Tabs: Chats / Notifications
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Chats (${conversations.size})", "Notifications (${notifications.size})").forEachIndexed { index, tabTitle ->
                                Button(
                                    onClick = { selectedTopTab = index },
                                    shape = RoundedCornerShape(50.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selectedTopTab == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (selectedTopTab == index) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Text(tabTitle, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (selectedTopTab == 0) {
                            ConversationListScreen(
                                conversations = conversations,
                                onConversationClick = { conv ->
                                    viewModel.markConversationAsRead(conv.id, conv.studentId)
                                    pushRoute(MessageScreenRoute.Chat(conv))
                                }
                            )
                        } else {
                            NotificationsListScreen(
                                notifications = notifications,
                                onNotificationClick = { notif ->
                                    viewModel.markNotificationAsRead(notif.id)
                                    if (notif.type == "PROXIMITY_ALERT" && notif.targetItem != null) {
                                        pushRoute(MessageScreenRoute.ItemDetail(notif.targetItem))
                                    }
                                },
                                onDelete = { notifId ->
                                    viewModel.deleteNotification(notifId)
                                }
                            )
                        }
                    }
                }
            }
            is MessageScreenRoute.Chat -> {
                ChatDetailScreen(
                    conversation = route.conversation,
                    messages = messages,
                    onBack = popBack,
                    onSendMediaMessage = { text, type, media, file ->
                        viewModel.sendMediaMessage(
                            recipientId = route.conversation.studentId,
                            recipientName = route.conversation.contactName,
                            text = text,
                            itemTitle = route.conversation.itemTitle,
                            messageType = type,
                            mediaUrl = media,
                            fileName = file
                        )
                    }
                )
            }
            is MessageScreenRoute.ItemDetail -> {
                ItemDetailScreen(
                    item = route.item,
                    onBack = popBack,
                    onStartChat = { conv -> pushRoute(MessageScreenRoute.Chat(conv)) },
                    onSubmitClaim = { item, type -> pushRoute(MessageScreenRoute.SubmitClaim(item, type)) },
                    onUpdateStatus = { _, _ -> }
                )
            }
            is MessageScreenRoute.SubmitClaim -> {
                SubmitClaimScreen(
                    viewModel = claimViewModel,
                    currentUserId = com.example.campuslostandfound.data.UserRepositoryInstance.currentUser.value?.studentId.orEmpty(),
                    currentUserName = (com.example.campuslostandfound.data.UserRepositoryInstance.currentUser.value?.firstName ?: "Student"),
                    itemToClaim = route.item,
                    claimType = route.claimType,
                    onBack = popBack
                )
            }
        }
    }
}

@Composable
fun ConversationListScreen(
    conversations: List<Conversation>,
    onConversationClick: (Conversation) -> Unit
) {
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var searchQuery by remember { mutableStateOf("") }
    val filtered = conversations.filter {
        it.contactName.contains(searchQuery, ignoreCase = true) ||
                it.studentId.contains(searchQuery) ||
                it.lastMessage.contains(searchQuery, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize().clearFocusOnTap(focusManager)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(LanguageManager.getString("search_chats")) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(LanguageManager.getString("no_conversations"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(items = filtered, key = { it.id }) { conv ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onConversationClick(conv) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(14.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = conv.contactName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = conv.contactName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(text = conv.timestamp.replace("下午", "PM").replace("上午", "AM"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(text = "Student ID: ${conv.studentId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = conv.lastMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            if (conv.unreadCount > 0) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = conv.unreadCount.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsListScreen(
    notifications: List<AppNotification>,
    onNotificationClick: (AppNotification) -> Unit,
    onDelete: (String) -> Unit
) {
    if (notifications.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No notifications.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            items(items = notifications, key = { it.id }) { notif ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNotificationClick(notif) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (notif.isRead) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = notif.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(text = notif.timestamp.replace("下午", "PM").replace("上午", "AM"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = notif.content, style = MaterialTheme.typography.bodyMedium)

                        if (notif.type == "PROXIMITY_ALERT" && notif.targetItem != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "👉 Tap to view post details & contact",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    conversation: Conversation,
    messages: List<ChatMessage>,
    onBack: () -> Unit,
    onSendMediaMessage: (String, String, String?, String?) -> Unit
) {
    var textInput by remember { mutableStateOf("") }
    var showAttachmentPanel by remember { mutableStateOf(false) }

    val currentUserId = com.example.campuslostandfound.data.UserRepositoryInstance.currentUser.value?.studentId.orEmpty() // Current user student ID
    
    val currentChatMessages = remember(messages, conversation.studentId, currentUserId) {
        messages.filter { msg ->
            (msg.senderId == currentUserId && msg.recipientId == conversation.studentId) ||
            (msg.senderId == conversation.studentId && msg.recipientId == currentUserId)
        }
    }

    val uploadContext = androidx.compose.ui.platform.LocalContext.current
    val uploadScope = androidx.compose.runtime.rememberCoroutineScope()
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val photoTag = LanguageManager.getString("photo_tag")
            onSendMediaMessage(photoTag, "IMAGE", "content://camera_photo_${System.currentTimeMillis()}", null)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val photoTag = LanguageManager.getString("photo_tag")
            uploadScope.launch { try { val url = uploadFiles(uploadContext, listOf(uri)).first(); onSendMediaMessage(photoTag, "IMAGE", url, null) } catch (e: Exception) { android.widget.Toast.makeText(uploadContext, "Upload failed", android.widget.Toast.LENGTH_SHORT).show() } }
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = uri.lastPathSegment ?: "document.pdf"
            val fileTag = LanguageManager.getString("file_tag")
            uploadScope.launch { try { val url = uploadFiles(uploadContext, listOf(uri)).first(); onSendMediaMessage("$fileTag $fileName", "FILE", url, fileName) } catch (e: Exception) { android.widget.Toast.makeText(uploadContext, "Upload failed", android.widget.Toast.LENGTH_SHORT).show() } }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = conversation.contactName.take(1).uppercase(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(text = conversation.contactName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(text = "ID: ${conversation.studentId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // WhatsApp style (+) Attachment Panel
                if (showAttachmentPanel) {
                    Surface(
                        tonalElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    showAttachmentPanel = false
                                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }.padding(8.dp)
                            ) {
                                Text("🖼️", style = MaterialTheme.typography.headlineMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(LanguageManager.getString("photo_gallery"), style = MaterialTheme.typography.bodySmall)
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    showAttachmentPanel = false
                                    fileLauncher.launch(arrayOf("*/*"))
                                }.padding(8.dp)
                            ) {
                                Text("📄", style = MaterialTheme.typography.headlineMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(LanguageManager.getString("file_document"), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                Surface(
                    tonalElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(10.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Left: (+) attachment toggle button
                        IconButton(
                            onClick = { showAttachmentPanel = !showAttachmentPanel },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Attachment",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        // Middle: Type a message... text field
                        OutlinedTextField(
                            value = textInput,
                            onValueChange = { textInput = it.take(500) },
                            placeholder = { Text(LanguageManager.getString("type_message")) },
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f),
                            maxLines = 3
                        )

                        // Right: Camera button
                        IconButton(
                            onClick = { cameraLauncher.launch(null) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = LanguageManager.getString("camera"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        // Rightmost: Send button
                        IconButton(
                            onClick = {
                                val trimmed = textInput.trim()
                                if (trimmed.isNotBlank()) {
                                    onSendMediaMessage(trimmed, "TEXT", null, null)
                                    textInput = ""
                                }
                            },
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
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
                .background(MaterialTheme.colorScheme.surface)
                .clearFocusOnTap(androidx.compose.ui.platform.LocalFocusManager.current)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Prominent Pinned Item Banner
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = if (conversation.itemType == "LOST") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = conversation.itemType,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (conversation.itemType == "LOST") MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Discussing Item",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = conversation.itemTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (currentChatMessages.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No messages yet. Say hello!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    reverseLayout = true
                ) {
                    itemsIndexed(currentChatMessages.reversed(), key = { _, msg -> msg.id }) { index, msg ->
                        val list = currentChatMessages.reversed()
                        val isMe = msg.isFromMe
                        if (isMe) MessageActions(msg)
                        
                        val hasSameSenderAbove = if (index < list.size - 1) {
                            list[index + 1].isFromMe == isMe
                        } else false

                        val hasSameSenderBelow = if (index > 0) {
                            list[index - 1].isFromMe == isMe
                        } else false

                        val bubbleShape = when {
                            !hasSameSenderBelow && !hasSameSenderAbove -> RoundedCornerShape(20.dp)
                            !hasSameSenderBelow && hasSameSenderAbove -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = if (isMe) 20.dp else 4.dp, bottomEnd = if (isMe) 4.dp else 20.dp)
                            hasSameSenderBelow && hasSameSenderAbove -> RoundedCornerShape(topStart = if (isMe) 20.dp else 4.dp, topEnd = if (isMe) 4.dp else 20.dp, bottomStart = if (isMe) 20.dp else 4.dp, bottomEnd = if (isMe) 4.dp else 20.dp)
                            else -> RoundedCornerShape(topStart = if (isMe) 20.dp else 4.dp, topEnd = if (isMe) 4.dp else 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                        }

                        val showAvatar = !hasSameSenderAbove && !isMe

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            if (!isMe) {
                                if (showAvatar) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = conversation.contactName.take(1).uppercase(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.width(32.dp))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }

                            Surface(
                                shape = bubbleShape,
                                color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    when (msg.messageType) {
                                        "IMAGE" -> {
                                            if (!msg.mediaUrl.isNullOrBlank()) {
                                                Card(
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.fillMaxWidth().height(180.dp)
                                                ) {
                                                    AsyncImage(
                                                        model = msg.mediaUrl,
                                                        contentDescription = "Photo message",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                            }
                                        }
                                        "FILE" -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(4.dp)
                                            ) {
                                                Text("📎", style = MaterialTheme.typography.headlineSmall)
                                                Column {
                                                    Text(
                                                        text = msg.fileName ?: "Document.pdf",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "Tap to view file",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                        }
                                        else -> {
                                            Text(
                                                text = msg.message,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                        }
                                    }

                                    Text(text = msg.timestamp.replace("下午", "PM").replace("上午", "AM"), style = MaterialTheme.typography.labelSmall, color = if (isMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.End))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
