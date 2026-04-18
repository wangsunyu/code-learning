package com.example.day28

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 演示：NewsListFragment 对应的 ViewModel，使用 SavedStateHandle 恢复滚动位置
 */

sealed class UiState<out T> {
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}

class NewsViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: NewsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<Article>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<Article>>> = _uiState.asStateFlow()

    companion object {
        private const val KEY_SCROLL_POSITION = "scroll_position"
    }

    init {
        loadNews()
    }

    private fun loadNews() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                repository.observeArticles().collect { articles ->
                    _uiState.value = UiState.Success(articles)
                }
            } catch (e: Exception) {
                _uiState.value = UiState.Error(e.message ?: "未知错误")
            }
        }
    }

    fun saveScrollPosition(position: Int) {
        savedStateHandle[KEY_SCROLL_POSITION] = position
    }

    fun getScrollPosition(): Int {
        return savedStateHandle.get<Int>(KEY_SCROLL_POSITION) ?: 0
    }
}
