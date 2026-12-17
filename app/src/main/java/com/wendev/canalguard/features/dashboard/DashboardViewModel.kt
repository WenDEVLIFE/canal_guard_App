package com.wendev.canalguard.features.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.repository.AssignmentRepository
import com.wendev.canalguard.repository.WorkerProfile
import com.wendev.canalguard.worker.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val profile: WorkerProfile? = null,
    val isLoadingProfile: Boolean = false,
    val assignments: List<Assignment> = emptyList(),
    val message: String? = null,
    val showingCachedAssignments: Boolean = false,
)

class DashboardViewModel(
    private val assignmentRepository: AssignmentRepository?,
    private val navigator: AppNavigator,
    initialMessage: String?,
) : ViewModel() {
    private val _uiState = MutableStateFlow(DashboardUiState(message = initialMessage))
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadInitialAssignments()
        loadProfile()
    }

    private fun loadInitialAssignments() {
        val repo = assignmentRepository ?: return
        viewModelScope.launch {
            try {
                val result = repo.loadActiveAssignments()
                _uiState.update { state ->
                    state.copy(
                        assignments = result.assignments,
                        showingCachedAssignments = result.fromCache,
                        message = when {
                            state.message != null -> state.message
                            result.fromCache -> "Showing cached assignments. Reconnect to refresh."
                            else -> null
                        },
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(message = "Could not load assignments. Try again.")
                }
            }
        }
    }

    fun refreshAssignments() {
        val repo = assignmentRepository ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(message = null) }
            try {
                val result = repo.loadActiveAssignments()
                _uiState.update {
                    it.copy(
                        assignments = result.assignments,
                        showingCachedAssignments = result.fromCache,
                        message = if (result.fromCache) {
                            "Showing cached assignments. Reconnect to refresh."
                        } else {
                            null
                        },
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(message = "Could not load assignments. Try again.")
                }
            }
        }
    }

    private fun loadProfile() {
        val repo = assignmentRepository ?: return
        _uiState.update { it.copy(isLoadingProfile = true) }
        viewModelScope.launch {
            try {
                val profile = repo.loadProfile()
                _uiState.update {
                    it.copy(profile = profile, isLoadingProfile = false)
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoadingProfile = false) }
            }
        }
    }

    fun openScan() = navigator.openScanTab()

    fun openAssignments() = navigator.openAssignments()

    fun openAssignment(assignment: Assignment) = navigator.openAssignment(assignment)
}
