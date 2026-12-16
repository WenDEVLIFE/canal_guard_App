package com.wendev.canalguard.assignments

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
public fun AssignmentListScreen(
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
public fun AssignmentDetailScreen(assignment: Assignment, onBack: () -> Unit, onStartScan: () -> Unit, modifier: Modifier = Modifier) {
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
