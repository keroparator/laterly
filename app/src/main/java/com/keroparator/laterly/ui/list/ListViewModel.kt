package com.keroparator.laterly.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keroparator.laterly.data.Item
import com.keroparator.laterly.data.ItemRepository
import com.keroparator.laterly.data.SaveResult
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ListState(
    val loaded: Boolean = false,
    val queue: List<Item> = emptyList(),
    val done: List<Item> = emptyList(),
)

class ListViewModel(private val repo: ItemRepository) : ViewModel() {

    val state: StateFlow<ListState> = repo.items
        .map { items ->
            val (done, queue) = items.partition { it.isRead }
            // Okundu sekmesinde en son okunan en üstte.
            ListState(loaded = true, queue = queue, done = done.asReversed())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListState())

    fun setRead(item: Item, read: Boolean) {
        viewModelScope.launch { repo.setRead(item.id, read) }
    }

    fun delete(item: Item) {
        viewModelScope.launch { repo.delete(item) }
    }

    fun restore(item: Item) {
        viewModelScope.launch { repo.restore(item) }
    }

    fun add(text: String, onResult: (SaveResult) -> Unit) {
        viewModelScope.launch {
            onResult(runCatching { repo.save(text, null) }.getOrDefault(SaveResult.Empty))
        }
    }
}
