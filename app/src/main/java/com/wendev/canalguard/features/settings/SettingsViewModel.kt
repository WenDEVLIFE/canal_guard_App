package com.wendev.canalguard.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wendev.canalguard.repository.AssignmentRepository
import com.wendev.canalguard.repository.SettingsRepository
import com.wendev.canalguard.repository.WorkerProfile
import com.wendev.canalguard.ui.theme.CanalGuardThemeMode
import com.wendev.canalguard.worker.AppNavigator
import com.wendev.canalguard.worker.AppUiMessenger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val profile: WorkerProfile? = null,
    val isLoadingProfile: Boolean = false,
    val isSigningOut: Boolean = false,
)

class SettingsViewModel(
    private val assignmentRepository: AssignmentRepository?,
    private val settingsRepository: SettingsRepository,
    private val navigator: AppNavigator,
    private val messenger: AppUiMessenger,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    val themeMode: StateFlow<CanalGuardThemeMode> = settingsRepository.themeMode

    init {
        loadProfile()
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

    fun setThemeMode(mode: CanalGuardThemeMode) = settingsRepository.setThemeMode(mode)

    fun openProfile() = navigator.openProfile()

    fun openChangePassword() = navigator.openChangePassword()

    fun openAbout() = navigator.openAbout()

    fun retryProfile() = loadProfile()

    fun signOut() {
        if (_uiState.value.isSigningOut) return
        val repo = assignmentRepository
        _uiState.update { it.copy(isSigningOut = true) }
        viewModelScope.launch {
            val remoteReached = try {
                repo?.signOut() ?: true
            } catch (_: Exception) {
                false
            }
            _uiState.update { it.copy(isSigningOut = false) }
            if (remoteReached) {
                messenger.showAlert("Signed out", "You have been signed out.")
            } else {
                messenger.showAlert(
                    "Signed out on this device",
                    "You have been signed out on this device, but the server could not be reached to revoke this session.",
                )
            }
            navigator.openSignIn(
                message = if (remoteReached) {
                    null
                } else {
                    "Signed out on this device. Could not reach the server to revoke this session."
                },
            )
        }
    }
}
