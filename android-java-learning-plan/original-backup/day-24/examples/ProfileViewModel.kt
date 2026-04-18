package com.example.day24

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel exposing UI state via StateFlow and one-shot events via SharedFlow.
 * Demonstrates migration away from LiveData toward Kotlin Flow.
 */
class ProfileViewModel(
    private val repository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>(replay = 0)
    val events: SharedFlow<String> = _events.asSharedFlow()

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val profile = repository.fetchProfile()
                _uiState.value = ProfileUiState(profile = profile, isLoading = false)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
            }
        }
    }

    fun updateProfile(name: String) {
        viewModelScope.launch {
            try {
                repository.updateName(name)
                _events.emit("Profile updated")
            } catch (e: Exception) {
                _events.emit("Update failed: ${e.message}")
            }
        }
    }
}

data class ProfileUiState(
    val profile: Profile? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

data class Profile(val id: String, val name: String, val email: String)

interface ProfileRepository {
    suspend fun fetchProfile(): Profile
    suspend fun updateName(name: String)
}
