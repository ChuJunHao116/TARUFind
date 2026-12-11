package com.example.campuslostandfound.data

import android.util.Log
import com.example.campuslostandfound.model.Category
import com.example.campuslostandfound.model.Item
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

object ItemRepositoryInstance {
    private val scope = CoroutineScope(Dispatchers.IO)

    val categories = listOf(
        Category(1, "Electronics"),
        Category(2, "Books & Stationery"),
        Category(3, "ID Cards & Documents"),
        Category(4, "Keys"),
        Category(5, "Clothing & Accessories"),
        Category(6, "Others")
    )

    private val _items = MutableStateFlow<List<Item>>(emptyList())
    val items: StateFlow<List<Item>> = _items.asStateFlow()

    private val _favouriteItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val favouriteItemIds: StateFlow<Set<Long>> = _favouriteItemIds.asStateFlow()

    fun fetchItems() {
        scope.launch {
            try {
                val remoteItems = SupabaseClient.client.from("item")
                    .select {
                        order("item_id", Order.DESCENDING)
                    }
                    .decodeList<Item>()
                _items.value = remoteItems
            } catch (e: Exception) {
                Log.e("ItemRepository", "Fetch items error: ${e.message}")
            }
        }
    }

    private val _notes = MutableStateFlow<Map<Long, String>>(emptyMap())
    val notes: StateFlow<Map<Long, String>> = _notes.asStateFlow()

    @kotlinx.serialization.Serializable
    data class Favourite(val student_id: String, val item_id: Long, val note: String = "")

    private fun favouriteCall(block: suspend (String) -> Unit) {
        val me = UserRepositoryInstance.currentUser.value?.studentId ?: return
        scope.launch {
            try { block(me) } catch (e: Exception) { Log.e("ItemRepository", "Favourite error: ${e.message}") }
        }
    }

    init {
        fetchItems()
        scope.launch {
            UserRepositoryInstance.currentUser.collect { user ->
                _favouriteItemIds.value = emptySet()
                _notes.value = emptyMap()
                if (user != null) try {
                    val saved = SupabaseClient.client.from("favourite")
                        .select { filter { eq("student_id", user.studentId) } }.decodeList<Favourite>()
                    _favouriteItemIds.value = saved.map { it.item_id }.toSet()
                    _notes.value = saved.associate { it.item_id to it.note }
                } catch (e: Exception) {
                    Log.e("ItemRepository", "Load favourites error: ${e.message}")
                }
            }
        }
    }

    fun toggleFavourite(itemId: Long) {
        val remove = itemId in _favouriteItemIds.value
        _favouriteItemIds.value = if (remove) _favouriteItemIds.value - itemId else _favouriteItemIds.value + itemId
        if (remove) _notes.value = _notes.value - itemId
        favouriteCall { me ->
            val table = SupabaseClient.client.from("favourite")
            if (remove) table.delete { filter { eq("student_id", me); eq("item_id", itemId) } }
            else table.insert(Favourite(me, itemId))
        }
    }

    fun saveNote(itemId: Long, note: String) {
        _notes.value = _notes.value + (itemId to note)
        favouriteCall { me ->
            SupabaseClient.client.from("favourite").update({ set("note", note) }) {
                filter { eq("student_id", me); eq("item_id", itemId) }
            }
        }
    }

    fun getFilteredItems(query: String, categoryName: String?): List<Item> {
        val q = query.trim().lowercase()
        return _items.value.filter { item ->
            val matchesQuery = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    (item.description?.lowercase()?.contains(q) == true) ||
                    item.locationName.lowercase().contains(q)
            val matchesCategory = categoryName == null || item.categoryName == categoryName
            val notDeleted = item.status != "Deleted"
            matchesQuery && matchesCategory && notDeleted
        }
    }

    fun postItem(
        title: String,
        description: String,
        locationName: String,
        itemType: String,
        categoryName: String,
        imageUrl: String?,
        reporterStudentId: String
    ) {
        val currentUserId = UserRepositoryInstance.currentUser.value?.studentId ?: reporterStudentId.ifBlank { "1234567" }
        val newItem = Item(
            id = System.currentTimeMillis(),
            title = title,
            description = description.ifBlank { null },
            dateReported = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
            itemType = itemType,
            status = "Open",
            imageUrl = imageUrl?.ifBlank { null },
            reporterStudentId = currentUserId,
            categoryName = categoryName.ifBlank { "Others" },
            locationName = locationName
        )
        // Optimistic local update
        _items.value = listOf(newItem) + _items.value

        // Synchronize with User Activity History
        UserRepositoryInstance.addActivity(title, itemType.uppercase(), newItem.dateReported, "Active")

        scope.launch {
            try {
                SupabaseClient.client.from("item").insert(newItem)
                // Real-time fetch update from Supabase
                fetchItems()
            } catch (e: Exception) {
                Log.e("ItemRepository", "Post item Supabase error: ${e.message}")
            }
        }

        // Nearby users are notified by the database trigger
    }

    suspend fun editItem(itemId: Long, title: String, location: String, description: String, images: String) {
        SupabaseClient.client.from("item").update({
            set("title", title)
            set("location_name", location)
            set("description", description)
            set("image_url", images)
        }) { filter { eq("item_id", itemId) } }
        fetchItems()
    }

    fun setStatus(itemId: Long, status: String) {
        _items.value = _items.value.map {
            if (it.id == itemId) it.copy(status = status) else it
        }
        scope.launch {
            try {
                SupabaseClient.client.from("item").update({
                    set("status", status)
                }) {
                    filter { eq("item_id", itemId) }
                }
                fetchItems()
            } catch (e: Exception) {
                Log.e("ItemRepository", "Set status error: ${e.message}")
            }
        }
    }
}

class ItemRepository {
    val categories = ItemRepositoryInstance.categories
    val items = ItemRepositoryInstance.items
    val favouriteItemIds = ItemRepositoryInstance.favouriteItemIds

    fun fetchItems() = ItemRepositoryInstance.fetchItems()
    fun toggleFavourite(id: Long) = ItemRepositoryInstance.toggleFavourite(id)
    fun getFilteredItems(q: String, cat: String?) = ItemRepositoryInstance.getFilteredItems(q, cat)
    fun postItem(title: String, desc: String, loc: String, type: String, cat: String, img: String?, repId: String) =
        ItemRepositoryInstance.postItem(title, desc, loc, type, cat, img, repId)
    fun setStatus(id: Long, status: String) = ItemRepositoryInstance.setStatus(id, status)
}
