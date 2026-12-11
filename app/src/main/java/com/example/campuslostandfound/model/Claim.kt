package com.example.campuslostandfound.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Claim(
    @SerialName("claim_id") val id: String,
    @SerialName("item_id") val itemId: String,
    @SerialName("item_title") val itemTitle: String,
    @SerialName("claimant_id") val claimantId: String,
    @SerialName("claimant_name") val claimantName: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("proof_url") val proofImageUrl: String,
    val description: String,
    val status: String, // "Pending", "Approved", "Rejected", "Cancelled", "Completed"
    @SerialName("request_date") val requestDate: String,
    val type: String = "CLAIM" // "CLAIM" or "FOUND_REPORT"
)
