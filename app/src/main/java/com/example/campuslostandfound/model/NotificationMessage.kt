package com.example.campuslostandfound.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Conversation(
    val id: String,
    val contactName: String,
    val studentId: String, // 7 digits
    val itemTitle: String,
    val itemType: String, // "LOST" or "FOUND"
    val lastMessage: String,
    val timestamp: String,
    var unreadCount: Int = 0
)

@Serializable
data class AppNotification(
    val id: String,
    val title: String,
    val content: String,
    val type: String, // "CLAIM_REQUEST", "PROXIMITY_ALERT", "NEW_MESSAGE"
    val timestamp: String,
    var isRead: Boolean = false,
    val targetItem: Item? = null
)

@Serializable
data class ChatMessage(
    @SerialName("message_id") val id: String,
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("sender_id") val senderId: String,
    @SerialName("receiver_id") val recipientId: String,
    @SerialName("sender_name") val senderName: String,
    val message: String,
    val timestamp: String,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("is_from_me") val isFromMe: Boolean,
    @SerialName("item_title") val itemTitle: String = "",
    @SerialName("message_type") val messageType: String = "TEXT", // "TEXT", "IMAGE", "FILE"
    @SerialName("media_url") val mediaUrl: String? = null,
    @SerialName("file_name") val fileName: String? = null
)
