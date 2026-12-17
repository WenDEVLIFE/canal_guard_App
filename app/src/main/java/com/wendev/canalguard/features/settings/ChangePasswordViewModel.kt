package com.wendev.canalguard.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.wendev.canalguard.repository.AssignmentRepository
import com.wendev.canalguard.worker.AppNavigator
import com.wendev.canalguard.worker.AppUiMessenger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChangePasswordUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
)

class ChangePasswordViewModel(
    private val assignmentRepository: AssignmentRepository?,
    private val navigator: AppNavigator,
    private val messenger: AppUiMessenger,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ChangePasswordUiState())
    val uiState: StateFlow<ChangePasswordUiState> = _uiState.asStateFlow()

    fun changePassword(currentPassword: String, newPassword: String, confirmPassword: String) {
        if (_uiState.value.isLoading) return

        val validationError = when {
            currentPassword.isBlank() -> "Enter your current password."
            newPassword.length < 12 -> "New password must be at least 12 characters."
            newPassword != confirmPassword -> "New passwords do not match."
            newPassword == currentPassword -> "New password must be different from your current password."
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(error = validationError) }
            return
        }

        val repo = assignmentRepository
        if (repo == null) {
            _uiState.update {
                it.copy(error = "Could not change password. Check your connection and try again.")
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                repo.changePassword(currentPassword, newPassword)
                _uiState.update { it.copy(isLoading = false, error = null) }
                messenger.showAlert("Password updated", "Your password has been changed.")
                navigator.backToSettings()
            } catch (_: FirebaseAuthInvalidCredentialsException) {
                _uiState.update {
                    it.copy(isLoading = false, error = "Current password is incorrect.")
                }
            } catch (_: FirebaseAuthWeakPasswordException) {
                _uiState.update {
                    it.copy(isLoading = false, error = "Use a stronger password (at least 12 characters).")
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "Could not change password. Check your connection and try again.",
                    )
                }
            }
        }
    }

    fun back() = navigator.backToSettings()
}
