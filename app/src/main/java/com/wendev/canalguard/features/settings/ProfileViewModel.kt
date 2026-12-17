package com.wendev.canalguard.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wendev.canalguard.repository.AssignmentRepository
import com.wendev.canalguard.repository.WorkerProfile
import com.wendev.canalguard.worker.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val profile: WorkerProfile? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

class ProfileViewModel(
    private val assignmentRepository: AssignmentRepository?,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    private fun load() {
        val repo = assignmentRepository
        if (repo == null) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = "Could not load your profile. Try again.",
                )
            }
            return
        }
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                val profile = repo.loadProfile()
                _uiState.update {
                    it.copy(profile = profile, isLoading = false, error = null)
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "Could not load your profile. Try again.",
                    )
                }
            }
        }
    }

    fun retry() = load()

    fun back() = navigator.backToSettings()
}
