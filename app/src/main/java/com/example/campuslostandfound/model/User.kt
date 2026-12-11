package com.example.campuslostandfound.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class User(
    @SerialName("student_id") val studentId: String = "",
    @SerialName("first_name") val firstName: String = "",
    @SerialName("last_name") val lastName: String = "",
    val email: String? = "",
    val password: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = ""
)

@Serializable
data class ActivityRecord(
    val id: String,
    val title: String,
    val type: String, // "LOST" or "FOUND"
    val date: String,
    val status: String
)

@Serializable
data class ClaimRecord(
    val id: String,
    val itemTitle: String,
    val claimDate: String,
    val status: String
)
