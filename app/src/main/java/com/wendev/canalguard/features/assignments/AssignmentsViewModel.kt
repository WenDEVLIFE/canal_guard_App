package com.wendev.canalguard.features.assignments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.repository.AssignmentRepository
import com.wendev.canalguard.worker.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AssignmentsUiState(
    val assignments: List<Assignment> = emptyList(),
    val message: String? = null,
    val showingCachedAssignments: Boolean = false,
)

class AssignmentsViewModel(
    private val assignmentRepository: AssignmentRepository?,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AssignmentsUiState())
    val uiState: StateFlow<AssignmentsUiState> = _uiState.asStateFlow()

    init {
        refreshAssignments()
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

    fun openAssignment(assignment: Assignment) = navigator.openAssignment(assignment)
}
