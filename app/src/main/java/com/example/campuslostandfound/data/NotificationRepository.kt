package com.example.campuslostandfound.data

import android.util.Log
import com.example.campuslostandfound.model.AppNotification
import com.example.campuslostandfound.model.ChatMessage
import com.example.campuslostandfound.model.Conversation
import com.example.campuslostandfound.model.Item
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NotificationRepositoryInstance {
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private var names = mapOf<String, String>()

    private fun formatAmPm(raw: String): String = raw.replace("下午", "PM").replace("上午", "AM")

    fun addNearby(id: Long, title: String, content: String) {
        _notifications.value = listOf(AppNotification("n_$id", title, content, "PROXIMITY_ALERT",
            SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date()))) + _notifications.value
    }

    init {
        startPolling()
    }

    private fun startPolling() {
        scope.launch {
            while (true) {
                fetchRemoteData()
                delay(2500L)
            }
        }
    }

    fun fetchRemoteData() {
        val currentUserId = UserRepositoryInstance.currentUser.value?.studentId.orEmpty()
        if (currentUserId.isBlank()) {
            _conversations.value = emptyList()
            _notifications.value = emptyList()
            _messages.value = emptyList()
            return
        }

        scope.launch {
            try {
                val remoteMessages = SupabaseClient.client.from("message")
                    .select {
                        filter {
                            or {
                                eq("sender_id", currentUserId)
                                eq("receiver_id", currentUserId)
                            }
                        }
                        order("message_id", Order.ASCENDING)
                    }
                    .decodeList<ChatMessage>()

                names = SupabaseClient.client.from("student")
                    .select(io.github.jan.supabase.postgrest.query.Columns.list("student_id", "first_name", "last_name"))
                    .decodeList<com.example.campuslostandfound.model.User>()
                    .associate { it.studentId to "${it.firstName} ${it.lastName}".trim() }

                _notifications.value = SupabaseClient.client.from("notification")
                    .select { filter { eq("student_id", currentUserId) }; order("id", Order.DESCENDING) }
                    .decodeList<com.example.campuslostandfound.util.NearbyRow>()
                    .map { AppNotification("n_${it.id}", it.title, it.content, "PROXIMITY_ALERT", it.createdAt.take(10), it.isRead) }

                val processedMessages = remoteMessages.map { msg ->
                    msg.copy(isFromMe = (msg.senderId == currentUserId))
                }
                _messages.value = processedMessages
                buildConversations(processedMessages, currentUserId)
            } catch (e: Exception) {
                Log.e("NotificationRepo", "Fetch remote messages error: ${e.message}")
            }
        }
    }

    private fun buildConversations(allMessages: List<ChatMessage>, currentUserId: String) {
        val partnerMap = mutableMapOf<String, ChatMessage>()
        for (msg in allMessages) {
            val partnerId = if (msg.senderId == currentUserId) msg.recipientId else if (msg.recipientId == currentUserId) msg.senderId else null
            if (partnerId != null && partnerId != currentUserId) {
                partnerMap[partnerId] = msg
            }
        }

        val convList = partnerMap.map { (partnerId, lastMsg) ->
            val contactName = names[partnerId] ?: "Student $partnerId"
            val unreadCount = allMessages.count { it.senderId == partnerId && it.recipientId == currentUserId && !it.isRead }
            Conversation(
                id = "conv_$partnerId",
                contactName = contactName,
                studentId = partnerId,
                itemTitle = lastMsg.itemTitle.ifBlank { "General Inquiry" },
                itemType = "LOST",
                lastMessage = lastMsg.message,
                timestamp = formatAmPm(lastMsg.timestamp),
                unreadCount = unreadCount
            )
        }
        _conversations.value = convList
    }

    fun getOrCreateConversation(studentId: String, contactName: String, itemTitle: String, itemType: String): Conversation {
        val existing = _conversations.value.find { it.studentId == studentId }
        if (existing != null) return existing

        val timeStr = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())
        val newConv = Conversation(
            id = "conv_$studentId",
            contactName = names[studentId] ?: contactName,
            studentId = studentId,
            itemTitle = itemTitle,
            itemType = itemType,
            lastMessage = "Started inquiry about $itemTitle",
            timestamp = timeStr,
            unreadCount = 0
        )
        _conversations.value = listOf(newConv) + _conversations.value
        return newConv
    }

    fun markConversationAsRead(conversationId: String, partnerId: String) {
        val me = UserRepositoryInstance.currentUser.value?.studentId ?: return
        scope.launch {
            try {
                SupabaseClient.client.from("message").update({ set("is_read", true) }) {
                    filter { eq("sender_id", partnerId); eq("receiver_id", me) }
                }
            } catch (e: Exception) {
                Log.e("NotificationRepo", "Mark read error: ${e.message}")
            }
        }
        _conversations.value = _conversations.value.map {
            if (it.id == conversationId || it.studentId == partnerId) it.copy(unreadCount = 0) else it
        }
    }

    private fun remote(block: suspend (String) -> Unit) {
        val me = UserRepositoryInstance.currentUser.value?.studentId ?: return
        scope.launch {
            try { block(me); fetchRemoteData() } catch (e: Exception) { Log.e("NotificationRepo", "${e.message}") }
        }
    }

    private fun noteId(id: String) = id.removePrefix("n_").toLong()

    fun markNotificationAsRead(notificationId: String) {
        _notifications.value = _notifications.value.map { if (it.id == notificationId) it.copy(isRead = true) else it }
        remote { SupabaseClient.client.from("notification").update({ set("is_read", true) }) { filter { eq("id", noteId(notificationId)) } } }
    }

    fun deleteNotification(notificationId: String) {
        _notifications.value = _notifications.value.filter { it.id != notificationId }
        remote { SupabaseClient.client.from("notification").delete { filter { eq("id", noteId(notificationId)) } } }
    }

    fun clearAllNotifications() {
        _notifications.value = emptyList()
        remote { me -> SupabaseClient.client.from("notification").delete { filter { eq("student_id", me) } } }
    }

    fun editMessage(id: String, text: String) = remote { me ->
        SupabaseClient.client.from("message").update({ set("message", text) }) { filter { eq("message_id", id); eq("sender_id", me) } }
    }

    fun deleteMessage(id: String) = remote { me ->
        SupabaseClient.client.from("message").delete { filter { eq("message_id", id); eq("sender_id", me) } }
    }

    fun sendMessage(recipientId: String, recipientName: String, text: String, itemTitle: String) {
        sendMediaMessage(recipientId, recipientName, text, itemTitle, "TEXT", null, null)
    }

    fun sendMediaMessage(recipientId: String, recipientName: String, text: String, itemTitle: String, messageType: String, mediaUrl: String?, fileName: String?) {
        val currentUserId = UserRepositoryInstance.currentUser.value?.studentId ?: ""
        val timeStr = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())
        val newMsg = ChatMessage(
            id = "m_${System.currentTimeMillis()}",
            conversationId = "conv_$recipientId",
            senderId = currentUserId,
            recipientId = recipientId,
            senderName = UserRepositoryInstance.currentUser.value?.firstName ?: "Student",
            message = text,
            timestamp = timeStr,
            isFromMe = true,
            itemTitle = itemTitle,
            messageType = messageType,
            mediaUrl = mediaUrl,
            fileName = fileName
        )
        _messages.value = _messages.value + newMsg

        val existingConv = _conversations.value.find { it.studentId == recipientId }
        if (existingConv != null) {
            _conversations.value = _conversations.value.map {
                if (it.studentId == recipientId) it.copy(lastMessage = text, timestamp = timeStr, unreadCount = 0) else it
            }
        } else {
            val newConv = Conversation(
                id = "conv_$recipientId",
                contactName = recipientName,
                studentId = recipientId,
                itemTitle = itemTitle,
                itemType = "LOST",
                lastMessage = text,
                timestamp = timeStr,
                unreadCount = 0
            )
            _conversations.value = listOf(newConv) + _conversations.value
        }

        scope.launch {
            try {
                SupabaseClient.client.from("message").insert(newMsg)
            } catch (e: Exception) {
                Log.e("NotificationRepo", "Supabase send media message error: ${e.message}")
            }
        }
    }

    fun triggerNearbyProximityAlert(item: Item) {
        val alert = AppNotification(
            id = "notif_${System.currentTimeMillis()}",
            title = "📍 Proximity Alert (Within 100m)",
            content = "New ${item.itemType} item posted near ${item.locationName}: '${item.title}'.",
            type = "PROXIMITY_ALERT",
            timestamp = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date()),
            isRead = false,
            targetItem = item
        )
        _notifications.value = listOf(alert) + _notifications.value
    }
}

class NotificationRepository {
    val conversations = NotificationRepositoryInstance.conversations
    val notifications = NotificationRepositoryInstance.notifications
    val messages = NotificationRepositoryInstance.messages

    fun getOrCreateConversation(studentId: String, contactName: String, itemTitle: String, itemType: String) =
        NotificationRepositoryInstance.getOrCreateConversation(studentId, contactName, itemTitle, itemType)

    fun markConversationAsRead(conversationId: String, partnerId: String) =
        NotificationRepositoryInstance.markConversationAsRead(conversationId, partnerId)

    fun markNotificationAsRead(id: String) = NotificationRepositoryInstance.markNotificationAsRead(id)
    fun deleteNotification(id: String) = NotificationRepositoryInstance.deleteNotification(id)
    fun clearAllNotifications() = NotificationRepositoryInstance.clearAllNotifications()
    fun sendMessage(recipientId: String, recipientName: String, text: String, itemTitle: String) =
        NotificationRepositoryInstance.sendMessage(recipientId, recipientName, text, itemTitle)

    fun sendMediaMessage(recipientId: String, recipientName: String, text: String, itemTitle: String, messageType: String, mediaUrl: String?, fileName: String?) =
        NotificationRepositoryInstance.sendMediaMessage(recipientId, recipientName, text, itemTitle, messageType, mediaUrl, fileName)
}
