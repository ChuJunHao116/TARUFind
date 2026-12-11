package com.example.campuslostandfound.viewmodel

import androidx.lifecycle.ViewModel
import com.example.campuslostandfound.data.NotificationRepository
import com.example.campuslostandfound.model.AppNotification
import com.example.campuslostandfound.model.ChatMessage
import com.example.campuslostandfound.model.Conversation
import kotlinx.coroutines.flow.StateFlow

class NotificationViewModel : ViewModel() {
    private val repository = NotificationRepository()

    val conversations: StateFlow<List<Conversation>> = repository.conversations
    val notifications: StateFlow<List<AppNotification>> = repository.notifications
    val messages: StateFlow<List<ChatMessage>> = repository.messages

    fun getOrCreateConversation(studentId: String, contactName: String, itemTitle: String, itemType: String): Conversation {
        return repository.getOrCreateConversation(studentId, contactName, itemTitle, itemType)
    }

    fun markConversationAsRead(conversationId: String, partnerId: String) {
        repository.markConversationAsRead(conversationId, partnerId)
    }

    fun markNotificationAsRead(id: String) {
        repository.markNotificationAsRead(id)
    }

    fun deleteNotification(id: String) {
        repository.deleteNotification(id)
    }

    fun clearAllNotifications() {
        repository.clearAllNotifications()
    }

    fun sendMessage(recipientId: String, recipientName: String, text: String, itemTitle: String) {
        repository.sendMessage(recipientId, recipientName, text, itemTitle)
    }

    fun sendMediaMessage(recipientId: String, recipientName: String, text: String, itemTitle: String, messageType: String, mediaUrl: String?, fileName: String?) {
        repository.sendMediaMessage(recipientId, recipientName, text, itemTitle, messageType, mediaUrl, fileName)
    }
}
