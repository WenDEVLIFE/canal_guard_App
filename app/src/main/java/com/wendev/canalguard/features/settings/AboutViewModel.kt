package com.wendev.canalguard.features.settings

import androidx.lifecycle.ViewModel
import com.wendev.canalguard.worker.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data object AboutUiState

class AboutViewModel(
    private val navigator: AppNavigator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AboutUiState)
    val uiState: StateFlow<AboutUiState> = _uiState.asStateFlow()

    fun back() = navigator.backToSettings()
}
