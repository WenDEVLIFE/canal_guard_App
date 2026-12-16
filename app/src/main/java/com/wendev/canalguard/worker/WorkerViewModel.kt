package com.wendev.canalguard.worker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.wendev.canalguard.assignments.Assignment
import com.wendev.canalguard.assignments.AssignmentRepository
import com.wendev.canalguard.assignments.WorkerAccessException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface WorkerScreen {
    data object Loading : WorkerScreen
    data object SignIn : WorkerScreen
    data object Assignments : WorkerScreen
    data object ScanEntry : WorkerScreen
    data object Records : WorkerScreen
    data object Settings : WorkerScreen
    data class Detail(val assignment: Assignment) : WorkerScreen
    data class Scan(val assignment: Assignment) : WorkerScreen
}

data class WorkerAlert(val title: String, val message: String)

data class WorkerUiState(
    val configured: Boolean = false,
    val screen: WorkerScreen = WorkerScreen.SignIn,
    val assignments: List<Assignment> = emptyList(),
    val message: String? = null,
    val showingCachedAssignments: Boolean = false,
    val isSigningIn: Boolean = false,
    val isSigningOut: Boolean = false,
    val alert: WorkerAlert? = null,
)

class WorkerViewModel(
    private val configured: Boolean,
    private val repository: AssignmentRepository? = if (configured) AssignmentRepository() else null,
) : ViewModel() {

    private val initialScreen: WorkerScreen =
        if (repository?.hasStoredSession() == true) WorkerScreen.Loading else WorkerScreen.SignIn

    private val _uiState = MutableStateFlow(
        WorkerUiState(
            configured = configured,
            screen = initialScreen,
        ),
    )
    val uiState: StateFlow<WorkerUiState> = _uiState.asStateFlow()

    init {
        if (initialScreen is WorkerScreen.Loading) {
            viewModelScope.launch { restoreSession() }
        }
    }

    private suspend fun restoreSession() {
        val repo = repository ?: return
        try {
            repo.restoreSession()
            val result = repo.loadActiveAssignments()
            _uiState.update {
                it.copy(
                    screen = WorkerScreen.Assignments,
                    assignments = result.assignments,
                    showingCachedAssignments = result.fromCache,
                    message = if (result.fromCache) {
                        "Showing cached assignments. Reconnect to refresh."
                    } else {
                        null
                    },
                )
            }
        } catch (error: WorkerAccessException) {
            _uiState.update {
                it.copy(
                    screen = WorkerScreen.SignIn,
                    message = error.message,
                )
            }
        } catch (_: Exception) {
            _uiState.update {
                it.copy(
                    screen = WorkerScreen.Assignments,
                    message = "Could not load assignments. Try again.",
                )
            }
        }
    }

    fun signIn(email: String, password: String) {
        val state = _uiState.value
        if (state.isSigningIn) return
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank() || password.isBlank()) return
        val repo = repository ?: return

        _uiState.update { it.copy(isSigningIn = true, message = null) }
        viewModelScope.launch {
            try {
                repo.signIn(trimmedEmail, password)
            } catch (error: WorkerAccessException) {
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        message = error.message,
                    )
                }
                return@launch
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        message = "Could not sign in. Check your connection and credentials.",
                    )
                }
                return@launch
            }

            val alert = WorkerAlert("Signed in", "Your worker session is active.")
            try {
                val result = repo.loadActiveAssignments()
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        screen = WorkerScreen.Assignments,
                        assignments = result.assignments,
                        showingCachedAssignments = result.fromCache,
                        message = if (result.fromCache) {
                            "Showing cached assignments. Reconnect to refresh."
                        } else {
                            null
                        },
                        alert = alert,
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        screen = WorkerScreen.Assignments,
                        assignments = emptyList(),
                        showingCachedAssignments = false,
                        message = "Signed in, but assignments could not load. Try Refresh.",
                        alert = alert,
                    )
                }
            }
        }
    }

    fun signOut() {
        if (_uiState.value.isSigningOut) return
        val repo = repository
        _uiState.update { it.copy(isSigningOut = true) }
        viewModelScope.launch {
            val remoteReached = try {
                repo?.signOut() ?: true
            } catch (_: Exception) {
                false
            }
            _uiState.update {
                it.copy(
                    isSigningOut = false,
                    assignments = emptyList(),
                    showingCachedAssignments = false,
                    screen = WorkerScreen.SignIn,
                    message = if (remoteReached) {
                        null
                    } else {
                        "Signed out on this device. Could not reach the server to revoke this session."
                    },
                    alert = if (remoteReached) {
                        WorkerAlert("Signed out", "You have been signed out.")
                    } else {
                        WorkerAlert(
                            "Signed out on this device",
                            "You have been signed out on this device, but the server could not be reached to revoke this session.",
                        )
                    },
                )
            }
        }
    }

    fun dismissAlert() {
        _uiState.update { it.copy(alert = null) }
    }

    fun refreshAssignments() {
        val repo = repository ?: return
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
                        screen = WorkerScreen.Assignments,
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(message = "Could not load assignments. Try again.")
                }
            }
        }
    }

    fun openAssignment(assignment: Assignment) {
        _uiState.update {
            it.copy(
                screen = WorkerScreen.Detail(assignment),
                message = null,
            )
        }
    }

    fun backToAssignments() {
        _uiState.update { it.copy(screen = WorkerScreen.Assignments) }
    }

    fun openHome() {
        _uiState.update {
            it.copy(
                screen = WorkerScreen.Assignments,
                message = null,
            )
        }
    }

    fun openScanTab() {
        _uiState.update {
            it.copy(
                screen = WorkerScreen.ScanEntry,
                message = null,
            )
        }
    }

    fun openRecords() {
        _uiState.update {
            it.copy(
                screen = WorkerScreen.Records,
                message = null,
            )
        }
    }

    fun openSettings() {
        _uiState.update {
            it.copy(
                screen = WorkerScreen.Settings,
                message = null,
            )
        }
    }

    fun startScan(assignment: Assignment) {
        _uiState.update {
            it.copy(
                screen = WorkerScreen.Scan(assignment),
                message = null,
            )
        }
    }

    fun backToDetail(assignment: Assignment) {
        _uiState.update { it.copy(screen = WorkerScreen.Detail(assignment)) }
    }

    fun saveInvestigation(assignment: Assignment, inspectionId: String, note: String) {
        val repo = repository ?: return
        viewModelScope.launch {
            try {
                repo.saveInvestigation(assignment, inspectionId, note)
                _uiState.update {
                    it.copy(
                        message = "Investigation queued with its assignment, location, and note.",
                        screen = WorkerScreen.Assignments,
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(message = "Could not sync this investigation. Retry when connected; its ID is preserved.")
                }
            }
        }
    }

    companion object {
        fun factory(configured: Boolean): ViewModelProvider.Factory = viewModelFactory {
            initializer { WorkerViewModel(configured) }
        }
    }
}
