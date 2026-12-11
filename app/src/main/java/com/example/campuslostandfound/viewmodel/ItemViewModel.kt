package com.example.campuslostandfound.viewmodel

import androidx.lifecycle.ViewModel
import com.example.campuslostandfound.data.ItemRepository
import com.example.campuslostandfound.model.Category
import com.example.campuslostandfound.model.Item
import kotlinx.coroutines.flow.StateFlow

class ItemViewModel : ViewModel() {
    private val repository = ItemRepository()

    val categories: List<Category> = repository.categories
    val items: StateFlow<List<Item>> = repository.items
    val favouriteItemIds: StateFlow<Set<Long>> = repository.favouriteItemIds

    fun toggleFavourite(itemId: Long) {
        repository.toggleFavourite(itemId)
    }

    fun getFilteredItems(query: String, categoryName: String?): List<Item> {
        return repository.getFilteredItems(query, categoryName)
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
        repository.postItem(title, description, locationName, itemType, categoryName, imageUrl, reporterStudentId)
    }

    fun setStatus(itemId: Long, status: String) {
        repository.setStatus(itemId, status)
    }
}
