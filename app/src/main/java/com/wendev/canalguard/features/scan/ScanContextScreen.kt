package com.wendev.canalguard.features.scan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.assignments.Assignment
import java.util.UUID

@Composable
public fun ScanContextScreen(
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