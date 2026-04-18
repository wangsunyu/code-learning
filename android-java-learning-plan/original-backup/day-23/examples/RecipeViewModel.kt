package com.example.day23

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel that uses SavedStateHandle to survive process death for transient UI state.
 * Large data (recipe details) is re-fetched or cached at the Repository layer, not in the handle.
 */
class RecipeViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: RecipeRepository
) : ViewModel() {

    companion object {
        private const val KEY_RECIPE_ID = "recipeId"
        private const val KEY_CURRENT_STEP = "currentStep"
    }

    private val _uiState = MutableStateFlow(RecipeUiState())
    val uiState: StateFlow<RecipeUiState> = _uiState

    init {
        val id = savedStateHandle.get<String>(KEY_RECIPE_ID)
        val step = savedStateHandle.get<Int>(KEY_CURRENT_STEP) ?: 0
        _uiState.value = _uiState.value.copy(recipeId = id, currentStep = step)
        if (id != null) {
            loadRecipe(id)
        }
    }

    fun setRecipeId(id: String) {
        savedStateHandle[KEY_RECIPE_ID] = id
        _uiState.value = _uiState.value.copy(recipeId = id)
        loadRecipe(id)
    }

    fun setCurrentStep(step: Int) {
        savedStateHandle[KEY_CURRENT_STEP] = step
        _uiState.value = _uiState.value.copy(currentStep = step)
    }

    private fun loadRecipe(id: String) {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val recipe = repository.getRecipe(id)
                _uiState.value = _uiState.value.copy(isLoading = false, recipe = recipe)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }
}

data class RecipeUiState(
    val recipeId: String? = null,
    val currentStep: Int = 0,
    val isLoading: Boolean = false,
    val recipe: Recipe? = null,
    val error: String? = null
)

data class Recipe(val id: String, val title: String, val steps: List<String>)

interface RecipeRepository {
    suspend fun getRecipe(id: String): Recipe
}
