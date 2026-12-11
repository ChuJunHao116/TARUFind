package com.example.campuslostandfound.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Category(
    @SerialName("category_id") val id: Long,
    @SerialName("category_name") val name: String
)

@Serializable
data class Item(
    @SerialName("item_id") val id: Long,
    val title: String,
    val description: String? = null,
    @SerialName("date_reported") val dateReported: String,
    @SerialName("item_type") val itemType: String, // "Lost" or "Found"
    val status: String = "Open", // "Open", "Resolved", "Deleted"
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("reporter_student_id") val reporterStudentId: String,
    @SerialName("category_name") val categoryName: String,
    @SerialName("location_name") val locationName: String
)
