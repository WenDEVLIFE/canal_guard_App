package com.wendev.canalguard.worker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.wendev.canalguard.assignments.Assignment
import com.wendev.canalguard.assignments.AssignmentRepository
import com.wendev.canalguard.assignments.WorkerAccessException
import com.wendev.canalguard.assignments.WorkerProfile
import com.wendev.canalguard.features.records.RecordFilter
import com.wendev.canalguard.features.records.RecordRepository
import com.wendev.canalguard.features.records.RecordSyncState
import com.wendev.canalguard.features.records.ScanRecord
import com.wendev.canalguard.ui.theme.CanalGuardThemeMode
import com.wendev.canalguard.ui.theme.ThemePreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface WorkerScreen {
    data object Loading : WorkerScreen
    data object SignIn : WorkerScreen
    data object Dashboard : WorkerScreen
    data object Assignments : WorkerScreen
    data object ScanEntry : WorkerScreen
    data object Records : WorkerScreen
    data object Settings : WorkerScreen
    data object About : WorkerScreen
    data object Profile : WorkerScreen
    data object ChangePassword : WorkerScreen
    data class Detail(val assignment: Assignment) : WorkerScreen
    data class Camera(val assignment: Assignment) : WorkerScreen
    data class Scan(val assignment: Assignment) : WorkerScreen
    data class RecordDetail(val record: ScanRecord) : WorkerScreen
}

data class WorkerAlert(val title: String, val message: String)

data class WorkerUiState(
    val configured: Boolean = false,
    val screen: WorkerScreen = WorkerScreen.SignIn,
    val assignments: List<Assignment> = emptyList(),
    val message: String? = null,
    val lastCapturedPhotoPath: String? = null,
    val showingCachedAssignments: Boolean = false,
    val isSigningIn: Boolean = false,
    val isSigningOut: Boolean = false,
    val alert: WorkerAlert? = null,
    val themeMode: CanalGuardThemeMode = CanalGuardThemeMode.System,
    val profile: WorkerProfile? = null,
    val isLoadingProfile: Boolean = false,
    val profileError: String? = null,
    val isChangingPassword: Boolean = false,
    val changePasswordError: String? = null,
    val records: List<ScanRecord> = emptyList(),
    val isLoadingRecords: Boolean = false,
    val recordsError: String? = null,
    val showingCachedRecords: Boolean = false,
    val pendingRecordCount: Int = 0,
    val recordFilter: RecordFilter = RecordFilter(),
)

class WorkerViewModel(
    private val configured: Boolean,
    private val themePreferences: ThemePreferences,
    private val repository: AssignmentRepository? = if (configured) AssignmentRepository() else null,
    private val recordRepository: RecordRepository? = if (configured) RecordRepository() else null,
) : ViewModel() {

    private val initialScreen: WorkerScreen =
        if (repository?.hasStoredSession() == true) WorkerScreen.Loading else WorkerScreen.SignIn

    private val _uiState = MutableStateFlow(
        WorkerUiState(
            configured = configured,
            screen = initialScreen,
            themeMode = themePreferences.themeMode,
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
                    screen = WorkerScreen.Dashboard,
                    assignments = result.assignments,
                    showingCachedAssignments = result.fromCache,
                    message = if (result.fromCache) {
                        "Showing cached assignments. Reconnect to refresh."
                    } else {
                        null
                    },
                )
            }
            loadProfileIfNeeded()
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
                    screen = WorkerScreen.Dashboard,
                    message = "Could not load assignments. Try again.",
                )
            }
            loadProfileIfNeeded()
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
                        screen = WorkerScreen.Dashboard,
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
                        screen = WorkerScreen.Dashboard,
                        assignments = emptyList(),
                        showingCachedAssignments = false,
                        message = "Signed in, but assignments could not load. Try Refresh.",
                        alert = alert,
                    )
                }
            }
            loadProfileIfNeeded()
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
                    records = emptyList(),
                    isLoadingRecords = false,
                    recordsError = null,
                    showingCachedRecords = false,
                    pendingRecordCount = 0,
                    recordFilter = RecordFilter(),
                    screen = WorkerScreen.SignIn,
                    profile = null,
                    profileError = null,
                    changePasswordError = null,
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
        val origin = _uiState.value.screen
        val destination = if (origin is WorkerScreen.Dashboard) {
            WorkerScreen.Dashboard
        } else {
            WorkerScreen.Assignments
        }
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
                        screen = destination,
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
                screen = WorkerScreen.Dashboard,
                message = null,
            )
        }
        loadProfileIfNeeded()
    }

    fun openAssignments() {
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
        loadRecords()
    }

    private fun loadRecords() {
        val repo = recordRepository
        if (repo == null) {
            _uiState.update {
                it.copy(
                    isLoadingRecords = false,
                    recordsError = "Could not load records. Try again.",
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                isLoadingRecords = true,
                recordsError = null,
            )
        }
        viewModelScope.launch {
            try {
                val result = repo.loadRecords()
                _uiState.update {
                    it.copy(
                        records = result.records,
                        isLoadingRecords = false,
                        recordsError = null,
                        showingCachedRecords = result.fromCache,
                        pendingRecordCount = result.records.count { record ->
                            record.syncState == RecordSyncState.Pending
                        },
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingRecords = false,
                        recordsError = "Could not load records. Try again.",
                    )
                }
            }
        }
    }

    fun refreshRecords() {
        loadRecords()
    }

    fun retryRecords() {
        loadRecords()
    }

    fun setRecordFilterQuery(query: String) {
        _uiState.update {
            it.copy(recordFilter = it.recordFilter.copy(query = query))
        }
    }

    fun setRecordFilterFromDate(epochDay: Long?) {
        _uiState.update {
            it.copy(recordFilter = it.recordFilter.copy(fromEpochDay = epochDay))
        }
    }

    fun setRecordFilterToDate(epochDay: Long?) {
        _uiState.update {
            it.copy(recordFilter = it.recordFilter.copy(toEpochDay = epochDay))
        }
    }

    fun clearRecordFilters() {
        _uiState.update {
            it.copy(recordFilter = RecordFilter())
        }
    }

    fun openRecord(record: ScanRecord) {
        _uiState.update {
            it.copy(
                screen = WorkerScreen.RecordDetail(record),
                message = null,
            )
        }
    }

    fun backToRecords() {
        _uiState.update { it.copy(screen = WorkerScreen.Records) }
    }

    fun openSettings() {
        _uiState.update {
            it.copy(
                screen = WorkerScreen.Settings,
                message = null,
            )
        }
        loadProfileIfNeeded()
    }

    private fun loadProfileIfNeeded() {
        val state = _uiState.value
        if (state.profile == null && !state.isLoadingProfile) {
            loadProfileData()
        }
    }

    fun setThemeMode(mode: CanalGuardThemeMode) {
        themePreferences.themeMode = mode
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun openAbout() {
        _uiState.update {
            it.copy(
                screen = WorkerScreen.About,
                message = null,
            )
        }
    }

    fun openProfile() {
        _uiState.update {
            it.copy(
                screen = WorkerScreen.Profile,
                message = null,
                profileError = null,
                profile = null,
            )
        }
        loadProfileData()
    }

    fun retryProfile() {
        loadProfileData()
    }

    private fun loadProfileData() {
        val repo = repository
        if (repo == null) {
            _uiState.update {
                it.copy(
                    isLoadingProfile = false,
                    profileError = "Could not load your profile. Try again.",
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                isLoadingProfile = true,
                profileError = null,
            )
        }
        viewModelScope.launch {
            try {
                val profile = repo.loadProfile()
                _uiState.update {
                    it.copy(
                        profile = profile,
                        isLoadingProfile = false,
                        profileError = null,
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingProfile = false,
                        profileError = "Could not load your profile. Try again.",
                    )
                }
            }
        }
    }

    fun openChangePassword() {
        _uiState.update {
            it.copy(
                screen = WorkerScreen.ChangePassword,
                message = null,
                changePasswordError = null,
            )
        }
    }

    fun backToSettings() {
        _uiState.update {
            it.copy(
                screen = WorkerScreen.Settings,
                message = null,
                changePasswordError = null,
                profileError = null,
            )
        }
    }

    fun changePassword(currentPassword: String, newPassword: String, confirmPassword: String) {
        if (_uiState.value.isChangingPassword) return

        val validationError = when {
            currentPassword.isBlank() -> "Enter your current password."
            newPassword.length < 12 -> "New password must be at least 12 characters."
            newPassword != confirmPassword -> "New passwords do not match."
            newPassword == currentPassword -> "New password must be different from your current password."
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(changePasswordError = validationError) }
            return
        }

        val repo = repository
        if (repo == null) {
            _uiState.update {
                it.copy(
                    changePasswordError = "Could not change password. Check your connection and try again.",
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isChangingPassword = true,
                changePasswordError = null,
            )
        }
        viewModelScope.launch {
            try {
                repo.changePassword(currentPassword, newPassword)
                _uiState.update {
                    it.copy(
                        isChangingPassword = false,
                        screen = WorkerScreen.Settings,
                        changePasswordError = null,
                        alert = WorkerAlert("Password updated", "Your password has been changed."),
                    )
                }
            } catch (_: FirebaseAuthInvalidCredentialsException) {
                _uiState.update {
                    it.copy(
                        isChangingPassword = false,
                        changePasswordError = "Current password is incorrect.",
                    )
                }
            } catch (_: FirebaseAuthWeakPasswordException) {
                _uiState.update {
                    it.copy(
                        isChangingPassword = false,
                        changePasswordError = "Use a stronger password (at least 12 characters).",
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isChangingPassword = false,
                        changePasswordError = "Could not change password. Check your connection and try again.",
                    )
                }
            }
        }
    }

    fun startScan(assignment: Assignment) {
        _uiState.update {
            it.copy(
                screen = WorkerScreen.Camera(assignment),
                message = null,
            )
        }
    }

    fun completeCapture(assignment: Assignment, photoPath: String) {
        _uiState.update {
            it.copy(
                lastCapturedPhotoPath = photoPath,
                screen = WorkerScreen.Scan(assignment),
                message = "Photo captured. Add a note and save the investigation.",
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
                        screen = WorkerScreen.Dashboard,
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
        fun factory(
            configured: Boolean,
            themePreferences: ThemePreferences,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { WorkerViewModel(configured, themePreferences) }
        }
    }
}
