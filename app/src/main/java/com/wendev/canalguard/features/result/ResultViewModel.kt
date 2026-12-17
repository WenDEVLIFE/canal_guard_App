package com.wendev.canalguard.features.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.repository.RecordRepository
import com.wendev.canalguard.repository.SaveResultOutcome
import com.wendev.canalguard.repository.SaveResultRequest
import com.wendev.canalguard.worker.AppNavigator
import com.wendev.canalguard.worker.AppUiMessenger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ResultUiState(
    val assessment: AssessmentResult? = null,
    val isAssessing: Boolean = false,
    val assessmentError: String? = null,
    val note: String = "",
    val feedbackScore: Int? = null,
    val feedbackComment: String = "",
    val isSaving: Boolean = false,
    val saveError: String? = null,
)

class ResultViewModel(
    private val assignment: Assignment,
    private val inspectionId: String,
    private val photoPath: String?,
    private val recordRepository: RecordRepository,
    private val navigator: AppNavigator,
    private val messenger: AppUiMessenger,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ResultUiState())
    val uiState: StateFlow<ResultUiState> = _uiState.asStateFlow()

    fun updateNote(note: String) {
        _uiState.update { it.copy(note = note) }
    }

    fun updateFeedbackScore(score: Int) {
        if (score !in 0..10) return
        _uiState.update { it.copy(feedbackScore = score) }
    }

    fun updateFeedbackComment(comment: String) {
        _uiState.update { it.copy(feedbackComment = comment) }
    }

    fun retake() {
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            recordRepository.discardPendingCapture(photoPath)
            navigator.retakeScan(assignment)
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isAssessing || state.assessmentError != null) return

        _uiState.update { it.copy(isSaving = true, saveError = null) }
        viewModelScope.launch {
            val outcome = recordRepository.saveResult(
                SaveResultRequest(
                    assignment = assignment,
                    inspectionId = inspectionId,
                    photoPath = photoPath,
                    assessment = state.assessment,
                    note = state.note.trim(),
                    feedbackScore = state.feedbackScore,
                    feedbackComment = state.feedbackComment.trim().ifBlank { null },
                ),
            )
            when (outcome) {
                is SaveResultOutcome.Saved -> {
                    _uiState.update { it.copy(isSaving = false) }
                    navigator.openDashboard(
                        if (outcome.pendingSync) {
                            "Result saved on this device. Sync pending."
                        } else {
                            "Result saved."
                        },
                    )
                }
                is SaveResultOutcome.Failed -> {
                    _uiState.update { it.copy(isSaving = false, saveError = outcome.message) }
                    messenger.showAlert("Could not save result", outcome.message)
                }
            }
        }
    }
}
