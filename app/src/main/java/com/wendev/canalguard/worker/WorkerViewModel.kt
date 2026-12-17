package com.wendev.canalguard.worker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.wendev.canalguard.BuildConfig
import com.wendev.canalguard.assignments.Assignment
import com.wendev.canalguard.assignments.AssignmentRepository
import com.wendev.canalguard.assignments.WorkerAccessException
import com.wendev.canalguard.assignments.WorkerProfile
import com.wendev.canalguard.features.records.AssignmentCacheStore
import com.wendev.canalguard.features.records.LocalPhotoStorageException
import com.wendev.canalguard.features.records.LocalPhotoStore
import com.wendev.canalguard.features.records.LocalRecordStore
import com.wendev.canalguard.features.records.LocalScanRecordEntity
import com.wendev.canalguard.features.records.RecordFilter
import com.wendev.canalguard.features.records.RecordRepository
import com.wendev.canalguard.features.records.RecordSyncState
import com.wendev.canalguard.features.records.ScanRecord
import com.wendev.canalguard.features.result.AssessmentResult
import com.wendev.canalguard.ui.theme.CanalGuardThemeMode
import com.wendev.canalguard.ui.theme.ThemePreferences
import java.io.IOException
import java.util.UUID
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
    data class Result(
        val assignment: Assignment,
        val inspectionId: String,
        val photoPath: String?,
    ) : WorkerScreen
    data class Scan(val assignment: Assignment) : WorkerScreen
    data class RecordDetail(
        val record: ScanRecord,
        val photoDeleted: Boolean = false,
    ) : WorkerScreen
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
    val assessment: AssessmentResult? = null,
    val isAssessingResult: Boolean = false,
    val assessmentError: String? = null,
    val resultNote: String = "",
    val feedbackScore: Int? = null,
    val feedbackComment: String = "",
    val isSavingResult: Boolean = false,
    val resultSaveError: String? = null,
)

class WorkerViewModel(
    private val configured: Boolean,
    private val themePreferences: ThemePreferences,
    private val assignmentCacheStore: AssignmentCacheStore? = null,
    private val repository: AssignmentRepository? =
        if (configured) AssignmentRepository(assignmentCache = assignmentCacheStore) else null,
    private val recordRepository: RecordRepository? = if (configured) RecordRepository() else null,
    private val localRecordStore: LocalRecordStore? = null,
    private val localPhotoStore: LocalPhotoStore? = null,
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
            runCatching { localRecordStore?.requestSync() }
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
            runCatching { localRecordStore?.requestSync() }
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
            runCatching { localRecordStore?.requestSync() }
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
                    lastCapturedPhotoPath = null,
                    assessment = null,
                    isAssessingResult = false,
                    assessmentError = null,
                    resultNote = "",
                    feedbackScore = null,
                    feedbackComment = "",
                    isSavingResult = false,
                    resultSaveError = null,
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
        val store = localRecordStore ?: return
        viewModelScope.launch {
            val local = runCatching { store.record(record.id) }.getOrNull() ?: return@launch
            val localPhotoPath = local.photoPath?.takeIf { it.isNotBlank() } ?: return@launch
            _uiState.update { state ->
                val screen = state.screen as? WorkerScreen.RecordDetail ?: return@update state
                if (screen.record.id != record.id) return@update state
                state.copy(
                    screen = screen.copy(
                        record = screen.record.copy(
                            photoPath = localPhotoPath,
                            hasPhoto = true,
                        ),
                    ),
                )
            }
        }
    }

    /**
     * Deletes the local photo file and clears the Room `photoPath` while keeping the scan
     * record row (sync state, feedback, assessment) and any remote Firestore record intact.
     */
    fun deleteRecordPhoto(recordId: String) {
        viewModelScope.launch {
            val store = localRecordStore
            val local = runCatching { store?.record(recordId) }.getOrNull()
            val photoPath = local?.photoPath
            if (!photoPath.isNullOrBlank()) {
                runCatching { localPhotoStore?.deleteStoredPhoto(photoPath) }
            }
            if (local != null) {
                runCatching { store?.clearPhotoPath(recordId) }
            }
            _uiState.update { state ->
                val screen = state.screen as? WorkerScreen.RecordDetail
                val message = "Photo deleted from this device. The scan record is still saved."
                if (screen != null && screen.record.id == recordId) {
                    state.copy(
                        screen = screen.copy(
                            record = screen.record.copy(photoPath = null),
                            photoDeleted = true,
                        ),
                        message = message,
                    )
                } else {
                    state.copy(message = message)
                }
            }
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
                assessment = null,
                isAssessingResult = false,
                assessmentError = null,
                resultNote = "",
                feedbackScore = null,
                feedbackComment = "",
                isSavingResult = false,
                resultSaveError = null,
                message = null,
            )
        }
    }

    fun completeCapture(assignment: Assignment, photoPath: String) {
        _uiState.update {
            it.copy(
                lastCapturedPhotoPath = photoPath,
                assessment = null,
                isAssessingResult = false,
                assessmentError = null,
                resultNote = "",
                feedbackScore = null,
                feedbackComment = "",
                isSavingResult = false,
                resultSaveError = null,
                screen = WorkerScreen.Result(
                    assignment = assignment,
                    inspectionId = UUID.randomUUID().toString(),
                    photoPath = photoPath,
                ),
                message = null,
            )
        }
    }

    fun updateResultNote(note: String) {
        _uiState.update { it.copy(resultNote = note) }
    }

    fun updateFeedbackScore(score: Int) {
        if (score !in 0..10) return
        _uiState.update { it.copy(feedbackScore = score) }
    }

    fun updateFeedbackComment(comment: String) {
        _uiState.update { it.copy(feedbackComment = comment) }
    }

    fun retakeScan(assignment: Assignment) {
        val state = _uiState.value
        if (state.isSavingResult) return
        val pendingPhotoPath = (state.screen as? WorkerScreen.Result)?.photoPath
        _uiState.update {
            it.copy(
                screen = WorkerScreen.Camera(assignment),
                assessment = null,
                isAssessingResult = false,
                assessmentError = null,
                resultNote = "",
                feedbackScore = null,
                feedbackComment = "",
                isSavingResult = false,
                resultSaveError = null,
                message = null,
            )
        }
        if (pendingPhotoPath != null) {
            viewModelScope.launch {
                runCatching { localPhotoStore?.discardPendingCapture(pendingPhotoPath) }
            }
        }
    }

    fun saveResult() {
        val state = _uiState.value
        if (state.isSavingResult) return
        val current = state.screen as? WorkerScreen.Result ?: return
        if (state.isAssessingResult || state.assessmentError != null) return

        val store = localRecordStore
        if (store == null) {
            _uiState.update {
                it.copy(
                    isSavingResult = false,
                    resultSaveError = "Could not save result. Try again.",
                    alert = WorkerAlert(
                        title = "Could not save result",
                        message = "Could not save result. Try again.",
                    ),
                )
            }
            return
        }

        val assignment = current.assignment
        val inspectionId = current.inspectionId
        val assessment = state.assessment
        val note = state.resultNote.trim()
        val feedbackComment = state.feedbackComment.trim().ifBlank { null }
        val record = LocalScanRecordEntity(
            id = inspectionId,
            assignmentId = assignment.id,
            locationId = assignment.locationId,
            canalId = assignment.location.canalId,
            canalName = assignment.location.canalName,
            locationName = assignment.location.name,
            photoPath = current.photoPath,
            verdict = assessment?.verdict?.takeIf { it.isNotBlank() } ?: "Scan captured",
            severity = assessment?.severity?.name,
            status = assessment?.status,
            mode = assessment?.mode?.name,
            detections = assessment?.detections,
            coverage = assessment?.coverage?.toDouble(),
            recommendation = assessment?.recommendation,
            action = assessment?.action,
            note = note,
            feedbackScore = state.feedbackScore,
            feedbackComment = feedbackComment,
            schemaVersion = assessment?.schemaVersion,
            modelVersion = assessment?.modelVersion,
            appVersion = assessment?.appVersion ?: BuildConfig.VERSION_NAME,
            createdAtMillis = System.currentTimeMillis(),
            syncState = "pending",
            lastError = null,
        )

        _uiState.update { it.copy(isSavingResult = true, resultSaveError = null) }
        viewModelScope.launch {
            var finalRecord = record
            if (record.photoPath != null) {
                val photoStore = localPhotoStore
                if (photoStore != null) {
                    try {
                        val storedUri = photoStore.storeCapturedPhoto(record.photoPath, record.id)
                        finalRecord = record.copy(photoPath = storedUri)
                    } catch (error: LocalPhotoStorageException) {
                        failResultSave(
                            error.message?.takeIf { it.isNotBlank() }
                                ?: "Not enough storage — free some space, then save.",
                        )
                        return@launch
                    } catch (error: IOException) {
                        failResultSave(
                            error.message?.takeIf { it.isNotBlank() }
                                ?: "Not enough storage — free some space, then save.",
                        )
                        return@launch
                    }
                }
            }

            try {
                store.save(finalRecord)
            } catch (_: Exception) {
                if (finalRecord.photoPath != record.photoPath) {
                    runCatching { localPhotoStore?.deleteStoredPhoto(finalRecord.photoPath) }
                }
                failResultSave("Could not save result. Try again.")
                return@launch
            }

            // Local Room insert succeeded; existing Firestore save is best-effort.
            var syncError: String? = null
            val repo = repository
            if (repo != null) {
                try {
                    repo.saveInvestigation(assignment, inspectionId, note)
                    runCatching { store.updateSyncState(inspectionId, "synced", null) }
                } catch (error: Exception) {
                    syncError = error.message?.takeIf { it.isNotBlank() } ?: "Could not reach the server."
                    runCatching { store.updateSyncState(inspectionId, "pending", syncError) }
                    runCatching { store.requestSync() }
                }
            } else {
                syncError = "Not signed in to a backend."
                runCatching { store.updateSyncState(inspectionId, "pending", syncError) }
                runCatching { store.requestSync() }
            }

            _uiState.update {
                it.copy(
                    isSavingResult = false,
                    screen = WorkerScreen.Dashboard,
                    assessment = null,
                    isAssessingResult = false,
                    assessmentError = null,
                    resultNote = "",
                    feedbackScore = null,
                    feedbackComment = "",
                    resultSaveError = null,
                    message = if (syncError == null) {
                        "Result saved."
                    } else {
                        "Result saved on this device. Sync pending."
                    },
                )
            }
        }
    }

    private fun failResultSave(message: String) {
        _uiState.update {
            it.copy(
                isSavingResult = false,
                resultSaveError = message,
                alert = WorkerAlert(
                    title = "Could not save result",
                    message = message,
                ),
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
            localRecordStore: LocalRecordStore? = null,
            assignmentCacheStore: AssignmentCacheStore? = null,
            localPhotoStore: LocalPhotoStore? = null,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                WorkerViewModel(
                    configured = configured,
                    themePreferences = themePreferences,
                    localRecordStore = localRecordStore,
                    assignmentCacheStore = assignmentCacheStore,
                    localPhotoStore = localPhotoStore,
                )
            }
        }
    }
}
