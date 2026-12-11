package com.example.campuslostandfound.data

import android.util.Log
import com.example.campuslostandfound.model.Claim
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ClaimRepository {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val _claims = MutableStateFlow<List<Claim>>(emptyList())
    val claims: StateFlow<List<Claim>> = _claims.asStateFlow()

    init {
        fetchClaims()
    }

    fun fetchClaims() {
        scope.launch {
            try {
                val remoteClaims = SupabaseClient.client.from("claim")
                    .select {
                        order("request_date", Order.DESCENDING)
                    }
                    .decodeList<Claim>()
                _claims.value = remoteClaims
            } catch (e: Exception) {
                Log.e("ClaimRepository", "Fetch claims error: ${e.message}")
            }
        }
    }

    fun submitClaim(itemId: String, itemTitle: String, ownerId: String, proofUrl: String, description: String, claimantId: String, claimantName: String, type: String) {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val newClaim = Claim(
            id = "c_${System.currentTimeMillis()}",
            itemId = itemId,
            itemTitle = itemTitle,
            claimantId = claimantId,
            claimantName = claimantName,
            ownerId = ownerId,
            proofImageUrl = proofUrl,
            description = description,
            status = "Pending",
            requestDate = dateStr,
            type = type
        )
        _claims.value = listOf(newClaim) + _claims.value

        scope.launch {
            try {
                SupabaseClient.client.from("claim").insert(newClaim)
            } catch (e: Exception) {
                Log.e("ClaimRepository", "Submit claim Supabase error: ${e.message}")
            }
        }
    }

    fun approveClaim(claimId: String) {
        updateClaimStatus(claimId, "Approved")
    }

    fun rejectClaim(claimId: String) {
        updateClaimStatus(claimId, "Rejected")
    }

    fun cancelClaim(claimId: String) {
        updateClaimStatus(claimId, "Cancelled")
    }

    fun confirmCollection(claimId: String) {
        updateClaimStatus(claimId, "Completed")
    }

    private fun updateClaimStatus(claimId: String, newStatus: String) {
        _claims.value = _claims.value.map {
            if (it.id == claimId) it.copy(status = newStatus) else it
        }
        scope.launch {
            try {
                SupabaseClient.client.from("claim").update({
                    set("status", newStatus)
                }) {
                    filter { eq("claim_id", claimId) }
                }
            } catch (e: Exception) {
                Log.e("ClaimRepository", "Update claim status error: ${e.message}")
            }
        }
    }
}
