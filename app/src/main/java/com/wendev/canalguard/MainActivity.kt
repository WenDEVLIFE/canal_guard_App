package com.wendev.canalguard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.assignments.Assignment
import com.wendev.canalguard.assignments.AssignmentLoad
import com.wendev.canalguard.assignments.AssignmentRepository
import com.wendev.canalguard.assignments.WrongRoleException
import com.wendev.canalguard.firebase.FirebaseConfig
import com.wendev.canalguard.ui.theme.CanalGuardTheme
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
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

@Composable
private fun SignInScreen(
    configured: Boolean,
    message: String?,
    onSignIn: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("CanalGuard", style = MaterialTheme.typography.headlineLarge)
        Text("Worker sign in", style = MaterialTheme.typography.titleLarge)
        if (!configured) Text("Firebase is not configured for this build.", color = MaterialTheme.colorScheme.error)
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(password, { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = { onSignIn(email.trim(), password) }, enabled = configured && email.isNotBlank() && password.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text("Sign in")
        }
    }
}

@Composable
private fun AssignmentListScreen(
    assignments: List<Assignment>,
    message: String?,
    showingCachedAssignments: Boolean,
    onRefresh: () -> Unit,
    onOpen: (Assignment) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Assigned work", style = MaterialTheme.typography.headlineMedium)
        Text("Active assignments are cached on this device for offline use.")
        if (showingCachedAssignments) {
            Text("Offline: showing the last synced assignment details.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onRefresh) { Text("Refresh assignments") }
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (assignments.isEmpty()) {
            Text("No assignments yet. Your supervisor will assign work.")
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(assignments, key = { it.id }) { assignment ->
                    Card(onClick = { onOpen(assignment) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(assignment.location.name, style = MaterialTheme.typography.titleLarge)
                            Text("${assignment.location.siteType} · ${assignment.priority}")
                            Text(assignment.work)
                            Text(assignment.location.directions, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssignmentDetailScreen(assignment: Assignment, onBack: () -> Unit, onStartScan: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("Back to assignments") }
        Text(assignment.location.name, style = MaterialTheme.typography.headlineMedium)
        Text("${assignment.location.siteType} · ${assignment.status} · ${assignment.priority}")
        Text("Directions", style = MaterialTheme.typography.titleMedium)
        Text(assignment.location.directions)
        assignment.location.canalName?.let { Text("Canal: $it") }
        assignment.location.latitude?.let { latitude ->
            assignment.location.longitude?.let { longitude -> Text("Coordinates: $latitude, $longitude") }
        }
        Text("Requested work", style = MaterialTheme.typography.titleMedium)
        Text(assignment.work)
        if (assignment.instructions.isNotBlank()) Text(assignment.instructions)
        Button(onClick = onStartScan, modifier = Modifier.fillMaxWidth()) { Text("Start scan") }
    }
}

@Composable
private fun ScanContextScreen(
    assignment: Assignment,
    message: String?,
    onBack: () -> Unit,
    onSave: (inspectionId: String, note: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val inspectionId = rememberSaveable { UUID.randomUUID().toString() }
    var note by rememberSaveable { mutableStateOf("") }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = onBack) { Text("Back to assignment") }
        Text("New investigation", style = MaterialTheme.typography.headlineMedium)
        Text("Location: ${assignment.location.name}")
        Text("location_id: ${assignment.locationId}")
        Text("investigation_id: ${assignment.id}")
        Text("Camera and detector modules will attach their result to this context.")
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Worker note") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
        )
        message?.let { Text(it) }
        Button(onClick = { onSave(inspectionId, note) }, modifier = Modifier.fillMaxWidth()) { Text("Save investigation") }
    }
}
