package com.example.campuslostandfound.data

import android.util.Log
import com.example.campuslostandfound.model.DraftItem
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DraftRepository {
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _drafts = MutableStateFlow<List<DraftItem>>(emptyList())
    val drafts: StateFlow<List<DraftItem>> = _drafts.asStateFlow()

    private val _cacheSize = MutableStateFlow("1.2 MB")
    val cacheSize: StateFlow<String> = _cacheSize.asStateFlow()

    private val _offlineSyncStatus = MutableStateFlow("Synced")
    val offlineSyncStatus: StateFlow<String> = _offlineSyncStatus.asStateFlow()

    init {
        updateSyncStatusStats()
    }

    fun updateSyncStatusStats() {
        val pendingCount = _drafts.value.count { !it.isSynced }
        if (pendingCount > 0) {
            _offlineSyncStatus.value = "Pending Sync ($pendingCount drafts)"
        } else {
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            _offlineSyncStatus.value = "Synced • Last synced: $timeStr"
        }
    }

    fun saveDraft(title: String, description: String, category: String, type: String, locationName: String, imageUrl: String?, photoUris: List<String>) {
        val newDraft = DraftItem(
            id = "d_${System.currentTimeMillis()}",
            title = title,
            description = description,
            category = category,
            type = type,
            updatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()),
            locationName = locationName,
            imageUrl = imageUrl,
            photoUris = photoUris,
            isSynced = false,
            userId = UserRepositoryInstance.currentUser.value?.studentId.orEmpty()
        )
        _drafts.value = listOf(newDraft) + _drafts.value
        updateSyncStatusStats()
    }

    fun deleteDraft(id: String) {
        _drafts.value = _drafts.value.filter { it.id != id }
        updateSyncStatusStats()
    }

    fun clearLocalCache() {
        _cacheSize.value = "0.0 MB"
    }

    fun syncOfflineData() {
        scope.launch {
            try {
                val pending = _drafts.value.filter { !it.isSynced }
                for (draft in pending) {
                    SupabaseClient.client.from("draft").insert(draft)
                }
                _drafts.value = _drafts.value.map { it.copy(isSynced = true) }
                updateSyncStatusStats()
            } catch (e: Exception) {
                Log.e("DraftRepository", "Sync offline data error: ${e.message}")
            }
        }
    }
}
