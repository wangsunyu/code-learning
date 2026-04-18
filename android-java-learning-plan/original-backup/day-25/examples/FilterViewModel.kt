package com.example.day25

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel scoped to a navigation graph so that multiple Fragments
 * (e.g., Home and Settings) can share filter state without passing bundles.
 */
class FilterViewModel : ViewModel() {

    private val _categoryFilter = MutableStateFlow("all")
    val categoryFilter: StateFlow<String> = _categoryFilter.asStateFlow()

    fun setCategory(category: String) {
        _categoryFilter.value = category
    }
}
