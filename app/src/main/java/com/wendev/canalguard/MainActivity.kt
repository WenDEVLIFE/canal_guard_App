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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wendev.canalguard.assignments.AssignmentDetailScreen
import com.wendev.canalguard.assignments.AssignmentListScreen
import com.wendev.canalguard.features.auth.SignInScreen
import com.wendev.canalguard.features.dashboard.WorkerDashboardScreen
import com.wendev.canalguard.features.records.AssignmentCacheStore
import com.wendev.canalguard.features.records.LocalPhotoStore
import com.wendev.canalguard.features.records.LocalRecordStore
import com.wendev.canalguard.features.records.RecordDetailScreen
import com.wendev.canalguard.features.records.RecordsScreen
import com.wendev.canalguard.features.result.ResultScreen
import com.wendev.canalguard.features.scan.CameraScreen
import com.wendev.canalguard.features.scan.ScanContextScreen
import com.wendev.canalguard.features.scan.ScanEntryScreen
import com.wendev.canalguard.features.settings.AboutScreen
import com.wendev.canalguard.features.settings.ChangePasswordScreen
import com.wendev.canalguard.features.settings.ProfileScreen
import com.wendev.canalguard.features.settings.SettingsScreen
import com.wendev.canalguard.firebase.FirebaseConfig
import com.wendev.canalguard.ui.components.CanalGuardAlertDialog
import com.wendev.canalguard.ui.components.CanalGuardBottomNav
import com.wendev.canalguard.ui.components.CanalGuardBottomNavTab
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.CanalGuardTheme
import com.wendev.canalguard.ui.theme.ThemePreferences
import com.wendev.canalguard.ui.theme.canalGuardColors
import com.wendev.canalguard.worker.WorkerScreen
import com.wendev.canalguard.worker.WorkerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val configured = FirebaseConfig.initialize(this)
        val themePreferences = ThemePreferences(applicationContext)
        val localRecordStore = LocalRecordStore(applicationContext)
        val assignmentCacheStore = AssignmentCacheStore(applicationContext)
        val localPhotoStore = LocalPhotoStore(applicationContext)
        setContent {
            val factory = remember(configured) {
                WorkerViewModel.factory(
                    configured,
                    themePreferences,
                    localRecordStore,
                    assignmentCacheStore,
                    localPhotoStore,
                )
            }
            val viewModel: WorkerViewModel = viewModel(factory = factory)
            WorkerApp(viewModel)
        }
    }
}

@Composable
private fun WorkerApp(viewModel: WorkerViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CanalGuardTheme(themeMode = state.themeMode) {
        val currentTab: CanalGuardBottomNavTab? = when (state.screen) {
            WorkerScreen.Dashboard -> CanalGuardBottomNavTab.Home
            WorkerScreen.Assignments -> CanalGuardBottomNavTab.Assigned
            WorkerScreen.ScanEntry -> CanalGuardBottomNavTab.Scan
            WorkerScreen.Records -> CanalGuardBottomNavTab.Records
            WorkerScreen.Settings -> CanalGuardBottomNavTab.Settings
            WorkerScreen.Loading,
            WorkerScreen.SignIn,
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
                                CanalGuardBottomNavTab.Home -> viewModel.openHome()
                                CanalGuardBottomNavTab.Assigned -> viewModel.openAssignments()
                                CanalGuardBottomNavTab.Scan -> viewModel.openScanTab()
                                CanalGuardBottomNavTab.Records -> viewModel.openRecords()
                                CanalGuardBottomNavTab.Settings -> viewModel.openSettings()
                            }
                        },
                    )
                }
            },
        ) { padding ->
            when (val current = state.screen) {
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
                WorkerScreen.SignIn -> SignInScreen(
                    configured = state.configured,
                    message = state.message,
                    onSignIn = viewModel::signIn,
                    modifier = Modifier.padding(padding),
                    isLoading = state.isSigningIn,
                )
                WorkerScreen.Dashboard -> WorkerDashboardScreen(
                    profile = state.profile,
                    isProfileLoading = state.isLoadingProfile,
                    assignments = state.assignments,
                    message = state.message,
                    showingCachedAssignments = state.showingCachedAssignments,
                    onRefresh = viewModel::refreshAssignments,
                    onScan = viewModel::openScanTab,
                    onViewAssignments = viewModel::openAssignments,
                    onOpenAssignment = viewModel::openAssignment,
                    modifier = Modifier.padding(padding),
                )
                WorkerScreen.Assignments -> AssignmentListScreen(
                    assignments = state.assignments,
                    message = state.message,
                    showingCachedAssignments = state.showingCachedAssignments,
                    onRefresh = viewModel::refreshAssignments,
                    onOpen = viewModel::openAssignment,
                    modifier = Modifier.padding(padding),
                )
                WorkerScreen.ScanEntry -> ScanEntryScreen(
                    assignments = state.assignments,
                    onStartScan = viewModel::startScan,
                    onGoToAssignments = viewModel::openAssignments,
                    modifier = Modifier.padding(padding),
                )
                WorkerScreen.Records -> RecordsScreen(
                    records = state.records,
                    filter = state.recordFilter,
                    isLoading = state.isLoadingRecords,
                    error = state.recordsError,
                    showingCachedRecords = state.showingCachedRecords,
                    pendingRecordCount = state.pendingRecordCount,
                    onQueryChange = viewModel::setRecordFilterQuery,
                    onFromDateChange = viewModel::setRecordFilterFromDate,
                    onToDateChange = viewModel::setRecordFilterToDate,
                    onClearFilters = viewModel::clearRecordFilters,
                    onRefresh = viewModel::refreshRecords,
                    onRetry = viewModel::retryRecords,
                    onOpenRecord = viewModel::openRecord,
                    onScan = viewModel::openScanTab,
                    modifier = Modifier.padding(padding),
                )
                is WorkerScreen.RecordDetail -> RecordDetailScreen(
                    record = current.record,
                    onBack = viewModel::backToRecords,
                    modifier = Modifier.padding(padding),
                    onDeletePhoto = { viewModel.deleteRecordPhoto(current.record.id) },
                    photoDeleted = current.photoDeleted,
                )
                WorkerScreen.Settings -> SettingsScreen(
                    profile = state.profile,
                    isLoadingProfile = state.isLoadingProfile,
                    themeMode = state.themeMode,
                    isSigningOut = state.isSigningOut,
                    onThemeChange = viewModel::setThemeMode,
                    onOpenProfile = viewModel::openProfile,
                    onOpenChangePassword = viewModel::openChangePassword,
                    onOpenAbout = viewModel::openAbout,
                    onSignOut = viewModel::signOut,
                    modifier = Modifier.padding(padding),
                )
                WorkerScreen.About -> AboutScreen(
                    onBack = viewModel::backToSettings,
                    modifier = Modifier.padding(padding),
                )
                WorkerScreen.Profile -> ProfileScreen(
                    profile = state.profile,
                    isLoading = state.isLoadingProfile,
                    error = state.profileError,
                    onRetry = viewModel::retryProfile,
                    onBack = viewModel::backToSettings,
                    modifier = Modifier.padding(padding),
                )
                WorkerScreen.ChangePassword -> ChangePasswordScreen(
                    isLoading = state.isChangingPassword,
                    error = state.changePasswordError,
                    onChangePassword = viewModel::changePassword,
                    onBack = viewModel::backToSettings,
                    modifier = Modifier.padding(padding),
                )
                is WorkerScreen.Detail -> AssignmentDetailScreen(
                    assignment = current.assignment,
                    onBack = viewModel::backToAssignments,
                    onStartScan = { viewModel.startScan(current.assignment) },
                    modifier = Modifier.padding(padding),
                )
                is WorkerScreen.Camera -> CameraScreen(
                    onCancel = { viewModel.backToDetail(current.assignment) },
                    onPhotoCaptured = { path ->
                        viewModel.completeCapture(current.assignment, path)
                    },
                    modifier = Modifier.padding(padding),
                )
                is WorkerScreen.Result -> ResultScreen(
                    assignment = current.assignment,
                    photoPath = current.photoPath,
                    assessment = state.assessment,
                    isAssessing = state.isAssessingResult,
                    assessmentError = state.assessmentError,
                    note = state.resultNote,
                    feedbackScore = state.feedbackScore,
                    feedbackComment = state.feedbackComment,
                    isSaving = state.isSavingResult,
                    onNoteChange = viewModel::updateResultNote,
                    onFeedbackScoreChange = viewModel::updateFeedbackScore,
                    onFeedbackCommentChange = viewModel::updateFeedbackComment,
                    onSave = viewModel::saveResult,
                    onRetake = { viewModel.retakeScan(current.assignment) },
                    modifier = Modifier.padding(padding),
                )
                is WorkerScreen.Scan -> ScanContextScreen(
                    assignment = current.assignment,
                    message = state.message,
                    onBack = { viewModel.backToDetail(current.assignment) },
                    onSave = { inspectionId, note ->
                        viewModel.saveInvestigation(current.assignment, inspectionId, note)
                    },
                    modifier = Modifier.padding(padding),
                )
            }
        }

        state.alert?.let { alert ->
            CanalGuardAlertDialog(
                title = alert.title,
                message = alert.message,
                onDismissRequest = viewModel::dismissAlert,
            )
        }
    }
}
