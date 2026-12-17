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

data class ScanContextUiState(
    val message: String? = null,
)

class ScanContextViewModel(
    private val assignment: Assignment,
    private val assignmentRepository: AssignmentRepository?,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ScanContextUiState())
    val uiState: StateFlow<ScanContextUiState> = _uiState.asStateFlow()

    fun back() = navigator.backToDetail(assignment)

    fun saveInvestigation(inspectionId: String, note: String) {
        val repo = assignmentRepository ?: return
        viewModelScope.launch {
            try {
                repo.saveInvestigation(assignment, inspectionId, note)
                navigator.openDashboard("Investigation queued with its assignment, location, and note.")
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        message = "Could not sync this investigation. Retry when connected; its ID is preserved.",
                    )
                }
            }
        }
    }
}
