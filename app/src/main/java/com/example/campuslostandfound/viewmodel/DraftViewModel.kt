package com.example.campuslostandfound.viewmodel

import androidx.lifecycle.ViewModel
import com.example.campuslostandfound.data.DraftRepository
import com.example.campuslostandfound.model.DraftItem
import kotlinx.coroutines.flow.StateFlow

class DraftViewModel : ViewModel() {
    private val repository = DraftRepository()

    val drafts: StateFlow<List<DraftItem>> = repository.drafts
    val cacheSize: StateFlow<String> = repository.cacheSize
    val offlineSyncStatus: StateFlow<String> = repository.offlineSyncStatus

    fun saveDraft(title: String, description: String, category: String, type: String, locationName: String = "", imageUrl: String? = null, photoUris: List<String> = emptyList()) {
        repository.saveDraft(title, description, category, type, locationName, imageUrl, photoUris)
    }

    fun deleteDraft(id: String) {
        repository.deleteDraft(id)
    }

    fun clearLocalCache() {
        repository.clearLocalCache()
    }

    fun syncOfflineData() {
        repository.syncOfflineData()
    }
}
