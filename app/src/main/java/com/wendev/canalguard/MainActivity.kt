package com.wendev.canalguard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.wendev.canalguard.assignments.Assignment
import com.wendev.canalguard.assignments.AssignmentLoad
import com.wendev.canalguard.assignments.AssignmentRepository
import com.wendev.canalguard.assignments.WrongRoleException
import com.wendev.canalguard.firebase.FirebaseConfig
import com.wendev.canalguard.ui.theme.CanalGuardTheme
import kotlinx.coroutines.launch
import com.wendev.canalguard.features.auth.SignInScreen
import com.wendev.canalguard.features.scan.ScanContextScreen
import com.wendev.canalguard.assignments.AssignmentDetailScreen
import com.wendev.canalguard.assignments.AssignmentListScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val configured = FirebaseConfig.initialize(this)
        setContent { CanalGuardTheme { WorkerApp(configured) } }
    }
}

private sealed interface AppScreen {
    data object SignIn : AppScreen
    data object Assignments : AppScreen
    data class Detail(val assignment: Assignment) : AppScreen
    data class Scan(val assignment: Assignment) : AppScreen
}

@Composable
private fun WorkerApp(configured: Boolean) {
    val repository = remember { if (configured) AssignmentRepository() else null }
    var screen by remember { mutableStateOf<AppScreen>(AppScreen.SignIn) }
    var assignments by remember { mutableStateOf<List<Assignment>>(emptyList()) }
    var message by remember { mutableStateOf<String?>(null) }
    var showingCachedAssignments by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun loadAssignments() {
        val repo = repository ?: return
        scope.launch {
            message = null
            try {
                val result: AssignmentLoad = repo.loadActiveAssignments()
                assignments = result.assignments
                showingCachedAssignments = result.fromCache
                if (result.fromCache) message = "Showing cached assignments. Reconnect to refresh."
                screen = AppScreen.Assignments
            } catch (_: Exception) {
                message = "Could not load assignments. Try again."
            }
        }
    }

    Scaffold { padding ->
        when (val current = screen) {
            AppScreen.SignIn -> SignInScreen(
                configured = configured,
                message = message,
                onSignIn = { email, password ->
                    repository?.let { repo ->
                        scope.launch {
                            message = null
                            try {
                                repo.signIn(email, password)
                                loadAssignments()
                            } catch (error: WrongRoleException) {
                                message = error.message
                            } catch (_: Exception) {
                                message = "Could not sign in. Check your connection and credentials."
                            }
                        }
                    }
                },
                modifier = Modifier.padding(padding),
            )
            AppScreen.Assignments -> AssignmentListScreen(
                assignments = assignments,
                message = message,
                showingCachedAssignments = showingCachedAssignments,
                onRefresh = ::loadAssignments,
                onOpen = { screen = AppScreen.Detail(it) },
                modifier = Modifier.padding(padding),
            )
            is AppScreen.Detail -> AssignmentDetailScreen(
                assignment = current.assignment,
                onBack = { screen = AppScreen.Assignments },
                onStartScan = { screen = AppScreen.Scan(current.assignment) },
                modifier = Modifier.padding(padding),
            )
            is AppScreen.Scan -> ScanContextScreen(
                assignment = current.assignment,
                message = message,
                onBack = { screen = AppScreen.Detail(current.assignment) },
                onSave = { inspectionId, note ->
                    repository?.let { repo ->
                        scope.launch {
                            try {
                                repo.saveInvestigation(current.assignment, inspectionId, note)
                                message = "Investigation queued with its assignment, location, and note."
                                screen = AppScreen.Assignments
                            } catch (_: Exception) {
                                message = "Could not sync this investigation. Retry when connected; its ID is preserved."
                            }
                        }
                    }
                },
                modifier = Modifier.padding(padding),
            )
        }
    }
}




