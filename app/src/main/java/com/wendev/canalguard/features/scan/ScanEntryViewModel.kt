package com.wendev.canalguard.features.scan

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

data class ScanEntryUiState(
    val assignments: List<Assignment> = emptyList(),
    val selectedAssignmentId: String? = null,
) {
    val selectedAssignment: Assignment?
        get() = assignments.firstOrNull { it.id == selectedAssignmentId }
}

class ScanEntryViewModel(
    private val assignmentRepository: AssignmentRepository?,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ScanEntryUiState())
    val uiState: StateFlow<ScanEntryUiState> = _uiState.asStateFlow()

    init {
        val repo = assignmentRepository
        if (repo != null) {
            viewModelScope.launch {
                runCatching { repo.loadActiveAssignments() }.onSuccess { result ->
                    _uiState.update { it.copy(assignments = result.assignments) }
                }
            }
        }
    }

    fun selectAssignment(assignment: Assignment) {
        _uiState.update { it.copy(selectedAssignmentId = assignment.id) }
    }

    fun onPhotoCaptured(photoPath: String) {
        val assignment = _uiState.value.selectedAssignment ?: return
        navigator.completeCapture(assignment, photoPath)
    }

    fun goToAssignments() = navigator.openAssignments()
}
