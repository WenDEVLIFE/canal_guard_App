package com.wendev.canalguard.features.scan

import androidx.lifecycle.ViewModel
import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.worker.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CameraUiState(
    val assignment: Assignment,
)

class CameraViewModel(
    assignment: Assignment,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CameraUiState(assignment))
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    fun cancel() = navigator.backToDetail(_uiState.value.assignment)

    fun onPhotoCaptured(photoPath: String) {
        navigator.completeCapture(_uiState.value.assignment, photoPath)
    }
}
