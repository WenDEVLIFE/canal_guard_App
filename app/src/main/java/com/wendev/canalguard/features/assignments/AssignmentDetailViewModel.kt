package com.wendev.canalguard.features.assignments

import androidx.lifecycle.ViewModel
import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.worker.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AssignmentDetailUiState(
    val assignment: Assignment,
)

class AssignmentDetailViewModel(
    assignment: Assignment,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AssignmentDetailUiState(assignment))
    val uiState: StateFlow<AssignmentDetailUiState> = _uiState.asStateFlow()

    fun back() = navigator.backToAssignments()

    fun startScan() = navigator.startScan(_uiState.value.assignment)
}
