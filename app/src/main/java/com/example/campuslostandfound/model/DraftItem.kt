package com.example.campuslostandfound.model

import kotlinx.serialization.Serializable

@Serializable
data class DraftItem(
    @kotlinx.serialization.SerialName("draft_id") val id: String,
    val title: String,
    val description: String,
    val category: String,
    val type: String, // "LOST" or "FOUND"
    @kotlinx.serialization.SerialName("updated_at") val updatedAt: String,
    @kotlinx.serialization.SerialName("location_name") val locationName: String = "",
    @kotlinx.serialization.SerialName("image_url") val imageUrl: String? = null,
    @kotlinx.serialization.SerialName("photo_uris") val photoUris: List<String> = emptyList(),
    @kotlinx.serialization.SerialName("is_synced") val isSynced: Boolean = false,
    @kotlinx.serialization.SerialName("user_id") val userId: String = ""
)
