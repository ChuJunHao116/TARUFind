package com.example.campuslostandfound.viewmodel

import androidx.lifecycle.ViewModel
import com.example.campuslostandfound.data.ClaimRepository
import com.example.campuslostandfound.model.Claim
import kotlinx.coroutines.flow.StateFlow

class ClaimViewModel : ViewModel() {
    private val repository = ClaimRepository()

    val claims: StateFlow<List<Claim>> = repository.claims

    fun submitClaim(itemId: String, itemTitle: String, ownerId: String, proofUrl: String, description: String, claimantId: String, claimantName: String, type: String) {
        repository.submitClaim(itemId, itemTitle, ownerId, proofUrl, description, claimantId, claimantName, type)
    }

    fun approveClaim(claimId: String) {
        repository.approveClaim(claimId)
    }

    fun rejectClaim(claimId: String) {
        repository.rejectClaim(claimId)
    }

    fun cancelClaim(claimId: String) {
        repository.cancelClaim(claimId)
    }

    fun confirmCollection(claimId: String) {
        repository.confirmCollection(claimId)
    }
}
