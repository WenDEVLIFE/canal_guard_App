package com.wendev.canalguard.worker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.wendev.canalguard.di.AppContainer
import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.repository.AssignmentRepository
import com.wendev.canalguard.repository.RecordRepository
import com.wendev.canalguard.repository.ScanRecord
import com.wendev.canalguard.repository.SettingsRepository
import com.wendev.canalguard.repository.WorkerAccessException
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.theme.CanalGuardThemeMode
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Activity-scoped app shell ViewModel: owns the current [WorkerScreen] route, session
 * restore, theme mode, and alerts. Screen-level state lives in per-route ViewModels.
 */
class AppViewModel(
    configured: Boolean,
    private val assignmentRepository: AssignmentRepository?,
    private val recordRepository: RecordRepository,
    settingsRepository: SettingsRepository,
    private val messenger: AppUiMessenger,
) : ViewModel(), AppNavigator {

    val configured: Boolean = configured

    private val initialScreen: WorkerScreen =
        if (configured && assignmentRepository?.hasStoredSession() == true) {
            WorkerScreen.Loading
        } else {
            WorkerScreen.SignIn()
        }

    private val _screen = MutableStateFlow(initialScreen)
    val screen: StateFlow<WorkerScreen> = _screen.asStateFlow()

    val themeMode: StateFlow<CanalGuardThemeMode> = settingsRepository.themeMode

    val alert: StateFlow<AppAlert?> = messenger.alert

    private val _selectedMode = MutableStateFlow(DetectionMode.Damage)
    val selectedMode: StateFlow<DetectionMode> = _selectedMode.asStateFlow()

    init {
        if (initialScreen is WorkerScreen.Loading) {
            viewModelScope.launch { restoreSession() }
        }
    }

    private suspend fun restoreSession() {
        val repo = assignmentRepository
        if (repo == null) {
            _screen.value = WorkerScreen.SignIn()
            return
        }
        try {
            repo.restoreSession()
        } catch (error: WorkerAccessException) {
            _screen.value = WorkerScreen.SignIn(error.message)
            return
        } catch (_: Exception) {
            // AssignmentRepository signs out on generic restore failures.
            _screen.value = WorkerScreen.SignIn("Could not restore your session. Sign in again.")
            return
        }
        runCatching { recordRepository.requestSync() }
        _screen.value = WorkerScreen.Dashboard()
    }

    fun dismissAlert() = messenger.dismissAlert()

    fun setSelectedMode(mode: DetectionMode) {
        _selectedMode.value = mode
    }

    override fun openSignIn(message: String?) {
        _screen.value = WorkerScreen.SignIn(message)
    }

    override fun openDashboard(message: String?) {
        _screen.value = WorkerScreen.Dashboard(message)
    }

    override fun openHome() {
        _screen.value = WorkerScreen.Dashboard()
    }

    override fun openAssignments() {
        _screen.value = WorkerScreen.Assignments
    }

    override fun openScanTab() {
        _screen.value = WorkerScreen.ScanEntry
    }

    override fun openRecords() {
        _screen.value = WorkerScreen.Records
    }

    override fun openSettings() {
        _screen.value = WorkerScreen.Settings
    }

    override fun openAbout() {
        _screen.value = WorkerScreen.About
    }

    override fun openProfile() {
        _screen.value = WorkerScreen.Profile
    }

    override fun openChangePassword() {
        _screen.value = WorkerScreen.ChangePassword
    }

    override fun backToSettings() {
        _screen.value = WorkerScreen.Settings
    }

    override fun openAssignment(assignment: Assignment) {
        _screen.value = WorkerScreen.Detail(assignment)
    }

    override fun backToAssignments() {
        _screen.value = WorkerScreen.Assignments
    }

    override fun startScan(assignment: Assignment) {
        _screen.value = WorkerScreen.Camera(assignment, _selectedMode.value)
    }

    override fun completeCapture(assignment: Assignment, photoPath: String) {
        _screen.value = WorkerScreen.Result(
            assignment = assignment,
            inspectionId = UUID.randomUUID().toString(),
            photoPath = photoPath,
            mode = _selectedMode.value,
        )
    }

    override fun retakeScan(assignment: Assignment) {
        _screen.value = WorkerScreen.Camera(assignment, _selectedMode.value)
    }

    override fun backToDetail(assignment: Assignment) {
        _screen.value = WorkerScreen.Detail(assignment)
    }

    override fun openRecord(record: ScanRecord) {
        _screen.value = WorkerScreen.RecordDetail(record)
    }

    override fun backToRecords() {
        _screen.value = WorkerScreen.Records
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = screenViewModelFactory {
            AppViewModel(
                configured = container.configured,
                assignmentRepository = container.assignmentRepository,
                recordRepository = container.recordRepository,
                settingsRepository = container.settingsRepository,
                messenger = container.messenger,
            )
        }
    }
}
