package com.wendev.canalguard.features.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wendev.canalguard.repository.AssignmentRepository
import com.wendev.canalguard.repository.NetworkStatusRepository
import com.wendev.canalguard.repository.RecordRepository
import com.wendev.canalguard.repository.WorkerAccessException
import com.wendev.canalguard.worker.AppNavigator
import com.wendev.canalguard.worker.AppUiMessenger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignInUiState(
    val isSigningIn: Boolean = false,
    val message: String? = null,
    val configured: Boolean = false,
    val showOfflineBanner: Boolean = false,
)

class SignInViewModel(
    private val configured: Boolean,
    private val assignmentRepository: AssignmentRepository?,
    private val recordRepository: RecordRepository,
    private val networkStatusRepository: NetworkStatusRepository,
    private val navigator: AppNavigator,
    private val messenger: AppUiMessenger,
    initialMessage: String?,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        SignInUiState(
            message = initialMessage,
            configured = configured,
            showOfflineBanner = configured && !networkStatusRepository.isOnline(),
        ),
    )
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    fun signIn(email: String, password: String) {
        if (_uiState.value.isSigningIn) return
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank() || password.isBlank()) return
        val repo = assignmentRepository ?: return

        val online = networkStatusRepository.isOnline()
        _uiState.update {
            it.copy(
                showOfflineBanner = configured && !online,
                message = null,
            )
        }
        if (!online) return

        _uiState.update { it.copy(isSigningIn = true, message = null, showOfflineBanner = false) }
        viewModelScope.launch {
            try {
                repo.signIn(trimmedEmail, password)
            } catch (error: WorkerAccessException) {
                _uiState.update {
                    it.copy(isSigningIn = false, message = error.message)
                }
                return@launch
            } catch (_: Exception) {
                val offline = configured && !networkStatusRepository.isOnline()
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        showOfflineBanner = offline,
                        message = "Could not sign in. Check your connection and credentials.",
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(isSigningIn = false) }
            messenger.showAlert("Signed in", "Your worker session is active.")
            runCatching { recordRepository.requestSync() }
            navigator.openDashboard()
        }
    }
}
