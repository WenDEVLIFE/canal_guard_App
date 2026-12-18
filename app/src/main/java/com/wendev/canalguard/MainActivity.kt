package com.wendev.canalguard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wendev.canalguard.di.AppContainer
import com.wendev.canalguard.features.assignments.AssignmentDetailScreen
import com.wendev.canalguard.features.assignments.AssignmentDetailViewModel
import com.wendev.canalguard.features.assignments.AssignmentListScreen
import com.wendev.canalguard.features.assignments.AssignmentsViewModel
import com.wendev.canalguard.features.auth.SignInScreen
import com.wendev.canalguard.features.auth.SignInViewModel
import com.wendev.canalguard.features.dashboard.DashboardViewModel
import com.wendev.canalguard.features.dashboard.WorkerDashboardScreen
import com.wendev.canalguard.features.records.RecordDetailScreen
import com.wendev.canalguard.features.records.RecordDetailViewModel
import com.wendev.canalguard.features.records.RecordsScreen
import com.wendev.canalguard.features.records.RecordsViewModel
import com.wendev.canalguard.features.result.ResultScreen
import com.wendev.canalguard.features.result.ResultViewModel
import com.wendev.canalguard.features.scan.CameraScreen
import com.wendev.canalguard.features.scan.CameraViewModel
import com.wendev.canalguard.features.scan.ScanContextScreen
import com.wendev.canalguard.features.scan.ScanContextViewModel
import com.wendev.canalguard.features.scan.ScanEntryScreen
import com.wendev.canalguard.features.scan.ScanEntryViewModel
import com.wendev.canalguard.features.settings.AboutScreen
import com.wendev.canalguard.features.settings.AboutViewModel
import com.wendev.canalguard.features.settings.ChangePasswordScreen
import com.wendev.canalguard.features.settings.ChangePasswordViewModel
import com.wendev.canalguard.features.settings.ProfileScreen
import com.wendev.canalguard.features.settings.ProfileViewModel
import com.wendev.canalguard.features.settings.SettingsScreen
import com.wendev.canalguard.features.settings.SettingsViewModel
import com.wendev.canalguard.ui.components.CanalGuardAlertDialog
import com.wendev.canalguard.ui.components.CanalGuardBottomNav
import com.wendev.canalguard.ui.components.CanalGuardBottomNavTab
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.CanalGuardTheme
import com.wendev.canalguard.ui.theme.canalGuardColors
import com.wendev.canalguard.worker.AppViewModel
import com.wendev.canalguard.worker.WorkerScreen
import com.wendev.canalguard.worker.screenViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val container = AppContainer(this)
        setContent {
            val appViewModel: AppViewModel = viewModel(factory = AppViewModel.factory(container))
            WorkerApp(appViewModel, container)
        }
    }
}

@Composable
private fun RouteViewModelScope(route: WorkerScreen, content: @Composable () -> Unit) {
    val owner = remember(route) {
        object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(owner) {
        onDispose { owner.viewModelStore.clear() }
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        content()
    }
}

@Composable
private fun WorkerApp(appViewModel: AppViewModel, container: AppContainer) {
    val screen by appViewModel.screen.collectAsStateWithLifecycle()
    val themeMode by appViewModel.themeMode.collectAsStateWithLifecycle()
    val alert by appViewModel.alert.collectAsStateWithLifecycle()
    CanalGuardTheme(themeMode = themeMode) {
        val currentTab: CanalGuardBottomNavTab? = when (screen) {
            is WorkerScreen.Dashboard -> CanalGuardBottomNavTab.Home
            WorkerScreen.Assignments -> CanalGuardBottomNavTab.Assigned
            WorkerScreen.ScanEntry -> CanalGuardBottomNavTab.Scan
            WorkerScreen.Records -> CanalGuardBottomNavTab.Records
            WorkerScreen.Settings -> CanalGuardBottomNavTab.Settings
            WorkerScreen.Loading,
            is WorkerScreen.SignIn,
            WorkerScreen.About,
            WorkerScreen.Profile,
            WorkerScreen.ChangePassword,
            is WorkerScreen.Detail,
            is WorkerScreen.Camera,
            is WorkerScreen.Result,
            is WorkerScreen.Scan,
            is WorkerScreen.RecordDetail -> null
        }

        Scaffold(
            bottomBar = {
                currentTab?.let { tab ->
                    CanalGuardBottomNav(
                        selected = tab,
                        onSelect = { selected ->
                            when (selected) {
                                CanalGuardBottomNavTab.Home -> appViewModel.openHome()
                                CanalGuardBottomNavTab.Assigned -> appViewModel.openAssignments()
                                CanalGuardBottomNavTab.Scan -> appViewModel.openScanTab()
                                CanalGuardBottomNavTab.Records -> appViewModel.openRecords()
                                CanalGuardBottomNavTab.Settings -> appViewModel.openSettings()
                            }
                        },
                    )
                }
            },
        ) { padding ->
            when (val current = screen) {
                WorkerScreen.Loading -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.canalGuardColors.waterInk)
                        CanalGuardMetaText(
                            text = "Restoring your session…",
                            color = MaterialTheme.canalGuardColors.inkMuted,
                        )
                    }
                }
                is WorkerScreen.SignIn -> RouteViewModelScope(current) {
                    val vm: SignInViewModel = viewModel(
                        factory = screenViewModelFactory {
                            SignInViewModel(
                                configured = appViewModel.configured,
                                assignmentRepository = container.assignmentRepository,
                                recordRepository = container.recordRepository,
                                networkStatusRepository = container.networkStatusRepository,
                                navigator = appViewModel,
                                messenger = container.messenger,
                                initialMessage = current.message,
                            )
                        },
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    SignInScreen(
                        configured = state.configured,
                        message = state.message,
                        onSignIn = vm::signIn,
                        modifier = Modifier.padding(padding),
                        isLoading = state.isSigningIn,
                        showOfflineBanner = state.showOfflineBanner,
                    )
                }
                is WorkerScreen.Dashboard -> RouteViewModelScope(current) {
                    val vm: DashboardViewModel = viewModel(
                        factory = screenViewModelFactory {
                            DashboardViewModel(
                                assignmentRepository = container.assignmentRepository,
                                navigator = appViewModel,
                                initialMessage = current.message,
                            )
                        },
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    val selectedMode by appViewModel.selectedMode.collectAsStateWithLifecycle()
                    WorkerDashboardScreen(
                        profile = state.profile,
                        isProfileLoading = state.isLoadingProfile,
                        assignments = state.assignments,
                        message = state.message,
                        showingCachedAssignments = state.showingCachedAssignments,
                        onRefresh = vm::refreshAssignments,
                        onScan = vm::openScan,
                        onViewAssignments = vm::openAssignments,
                        onOpenAssignment = vm::openAssignment,
                        selectedMode = selectedMode,
                        onModeChange = appViewModel::setSelectedMode,
                        modifier = Modifier.padding(padding),
                    )
                }
                WorkerScreen.Assignments -> RouteViewModelScope(current) {
                    val vm: AssignmentsViewModel = viewModel(
                        factory = screenViewModelFactory {
                            AssignmentsViewModel(
                                assignmentRepository = container.assignmentRepository,
                                navigator = appViewModel,
                            )
                        },
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    AssignmentListScreen(
                        assignments = state.assignments,
                        message = state.message,
                        showingCachedAssignments = state.showingCachedAssignments,
                        onRefresh = vm::refreshAssignments,
                        onOpen = vm::openAssignment,
                        modifier = Modifier.padding(padding),
                    )
                }
                WorkerScreen.ScanEntry -> RouteViewModelScope(current) {
                    val vm: ScanEntryViewModel = viewModel(
                        factory = screenViewModelFactory {
                            ScanEntryViewModel(
                                assignmentRepository = container.assignmentRepository,
                                navigator = appViewModel,
                            )
                        },
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    val selectedMode by appViewModel.selectedMode.collectAsStateWithLifecycle()
                    ScanEntryScreen(
                        assignments = state.assignments,
                        selectedAssignment = state.selectedAssignment,
                        onSelectAssignment = vm::selectAssignment,
                        selectedMode = selectedMode,
                        onModeChange = appViewModel::setSelectedMode,
                        onPhotoCaptured = vm::onPhotoCaptured,
                        onGoToAssignments = vm::goToAssignments,
                        modifier = Modifier.padding(padding),
                    )
                }
                WorkerScreen.Records -> RouteViewModelScope(current) {
                    val vm: RecordsViewModel = viewModel(
                        factory = screenViewModelFactory {
                            RecordsViewModel(
                                recordRepository = container.recordRepository,
                                navigator = appViewModel,
                            )
                        },
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    RecordsScreen(
                        records = state.records,
                        filter = state.filter,
                        isLoading = state.isLoading,
                        error = state.error,
                        showingCachedRecords = state.showingCachedRecords,
                        pendingRecordCount = state.pendingRecordCount,
                        onQueryChange = vm::setRecordFilterQuery,
                        onFromDateChange = vm::setRecordFilterFromDate,
                        onToDateChange = vm::setRecordFilterToDate,
                        onClearFilters = vm::clearRecordFilters,
                        onRefresh = vm::refreshRecords,
                        onRetry = vm::retryRecords,
                        onOpenRecord = vm::openRecord,
                        onScan = vm::onScan,
                        modifier = Modifier.padding(padding),
                    )
                }
                is WorkerScreen.RecordDetail -> RouteViewModelScope(current) {
                    val vm: RecordDetailViewModel = viewModel(
                        factory = screenViewModelFactory {
                            RecordDetailViewModel(
                                record = current.record,
                                recordRepository = container.recordRepository,
                                navigator = appViewModel,
                            )
                        },
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    RecordDetailScreen(
                        record = state.record,
                        onBack = vm::back,
                        modifier = Modifier.padding(padding),
                        onDeletePhoto = vm::deletePhoto,
                        photoDeleted = state.photoDeleted,
                    )
                }
                WorkerScreen.Settings -> RouteViewModelScope(current) {
                    val vm: SettingsViewModel = viewModel(
                        factory = screenViewModelFactory {
                            SettingsViewModel(
                                assignmentRepository = container.assignmentRepository,
                                settingsRepository = container.settingsRepository,
                                navigator = appViewModel,
                                messenger = container.messenger,
                            )
                        },
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    val settingsThemeMode by vm.themeMode.collectAsStateWithLifecycle()
                    SettingsScreen(
                        profile = state.profile,
                        isLoadingProfile = state.isLoadingProfile,
                        themeMode = settingsThemeMode,
                        isSigningOut = state.isSigningOut,
                        onThemeChange = vm::setThemeMode,
                        onOpenProfile = vm::openProfile,
                        onOpenChangePassword = vm::openChangePassword,
                        onOpenAbout = vm::openAbout,
                        onSignOut = vm::signOut,
                        modifier = Modifier.padding(padding),
                    )
                }
                WorkerScreen.About -> RouteViewModelScope(current) {
                    val vm: AboutViewModel = viewModel(
                        factory = screenViewModelFactory { AboutViewModel(navigator = appViewModel) },
                    )
                    AboutScreen(
                        onBack = vm::back,
                        modifier = Modifier.padding(padding),
                    )
                }
                WorkerScreen.Profile -> RouteViewModelScope(current) {
                    val vm: ProfileViewModel = viewModel(
                        factory = screenViewModelFactory {
                            ProfileViewModel(
                                assignmentRepository = container.assignmentRepository,
                                navigator = appViewModel,
                            )
                        },
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    ProfileScreen(
                        profile = state.profile,
                        isLoading = state.isLoading,
                        error = state.error,
                        onRetry = vm::retry,
                        onBack = vm::back,
                        modifier = Modifier.padding(padding),
                    )
                }
                WorkerScreen.ChangePassword -> RouteViewModelScope(current) {
                    val vm: ChangePasswordViewModel = viewModel(
                        factory = screenViewModelFactory {
                            ChangePasswordViewModel(
                                assignmentRepository = container.assignmentRepository,
                                navigator = appViewModel,
                                messenger = container.messenger,
                            )
                        },
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    ChangePasswordScreen(
                        isLoading = state.isLoading,
                        error = state.error,
                        onChangePassword = vm::changePassword,
                        onBack = vm::back,
                        modifier = Modifier.padding(padding),
                    )
                }
                is WorkerScreen.Detail -> RouteViewModelScope(current) {
                    val vm: AssignmentDetailViewModel = viewModel(
                        factory = screenViewModelFactory {
                            AssignmentDetailViewModel(
                                assignment = current.assignment,
                                navigator = appViewModel,
                            )
                        },
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    AssignmentDetailScreen(
                        assignment = state.assignment,
                        onBack = vm::back,
                        onStartScan = vm::startScan,
                        modifier = Modifier.padding(padding),
                    )
                }
                is WorkerScreen.Camera -> RouteViewModelScope(current) {
                    val vm: CameraViewModel = viewModel(
                        factory = screenViewModelFactory {
                            CameraViewModel(
                                assignment = current.assignment,
                                navigator = appViewModel,
                            )
                        },
                    )
                    CameraScreen(
                        mode = current.mode,
                        onCancel = vm::cancel,
                        onPhotoCaptured = vm::onPhotoCaptured,
                        modifier = Modifier.padding(padding),
                    )
                }
                is WorkerScreen.Result -> RouteViewModelScope(current) {
                    val vm: ResultViewModel = viewModel(
                        factory = screenViewModelFactory {
                            ResultViewModel(
                                assignment = current.assignment,
                                inspectionId = current.inspectionId,
                                photoPath = current.photoPath,
                                recordRepository = container.recordRepository,
                                navigator = appViewModel,
                                messenger = container.messenger,
                                scanSubjectGuard = container.scanSubjectGuard,
                                detectorInference = container.detectorInference,
                                mode = current.mode,
                            )
                        },
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    ResultScreen(
                        assignment = current.assignment,
                        photoPath = current.photoPath,
                        assessment = state.assessment,
                        boxes = state.boxes,
                        isAssessing = state.isAssessing,
                        assessmentError = state.assessmentError,
                        note = state.note,
                        feedbackScore = state.feedbackScore,
                        feedbackComment = state.feedbackComment,
                        isSaving = state.isSaving,
                        onNoteChange = vm::updateNote,
                        onFeedbackScoreChange = vm::updateFeedbackScore,
                        onFeedbackCommentChange = vm::updateFeedbackComment,
                        onSave = vm::save,
                        onRetake = vm::retake,
                        modifier = Modifier.padding(padding),
                    )
                }
                is WorkerScreen.Scan -> RouteViewModelScope(current) {
                    val vm: ScanContextViewModel = viewModel(
                        factory = screenViewModelFactory {
                            ScanContextViewModel(
                                assignment = current.assignment,
                                assignmentRepository = container.assignmentRepository,
                                navigator = appViewModel,
                            )
                        },
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    ScanContextScreen(
                        assignment = current.assignment,
                        message = state.message,
                        onBack = vm::back,
                        onSave = vm::saveInvestigation,
                        modifier = Modifier.padding(padding),
                    )
                }
            }
        }

        alert?.let { currentAlert ->
            CanalGuardAlertDialog(
                title = currentAlert.title,
                message = currentAlert.message,
                onDismissRequest = appViewModel::dismissAlert,
            )
        }
    }
}
