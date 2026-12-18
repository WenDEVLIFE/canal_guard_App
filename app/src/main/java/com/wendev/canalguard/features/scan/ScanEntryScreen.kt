package com.wendev.canalguard.features.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardModeSegmentedControl
import com.wendev.canalguard.ui.components.CanalGuardNoteRow
import com.wendev.canalguard.ui.components.CanalGuardSectionText
import com.wendev.canalguard.ui.components.CanalGuardTextButton
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewAssignments
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.Settings

@Composable
public fun ScanEntryScreen(
    assignments: List<Assignment>,
    selectedAssignment: Assignment?,
    onSelectAssignment: (Assignment) -> Unit,
    selectedMode: DetectionMode,
    onModeChange: (DetectionMode) -> Unit,
    onPhotoCaptured: (String) -> Unit,
    onGoToAssignments: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSelectionPanel by rememberSaveable { mutableStateOf(selectedAssignment == null) }
    LaunchedEffect(selectedAssignment?.id) {
        showSelectionPanel = selectedAssignment == null
    }

    val captureDisabledHint = when {
        selectedAssignment == null -> "Select an assigned task to start scanning"
        showSelectionPanel -> "Confirm your selection to enable the camera"
        else -> null
    }

    CameraScreen(
        onCancel = onGoToAssignments,
        onPhotoCaptured = onPhotoCaptured,
        modifier = modifier,
        mode = selectedMode,
        captureEnabled = selectedAssignment != null && !showSelectionPanel,
        captureDisabledHint = captureDisabledHint,
        selectionOverlay = {
            val topInset = CanalGuardSpacing.xxl + 48.dp + CanalGuardSpacing.xs
            if (showSelectionPanel) {
                ScanSelectionPanel(
                    assignments = assignments,
                    selectedAssignment = selectedAssignment,
                    selectedMode = selectedMode,
                    onModeChange = onModeChange,
                    onSelectAssignment = { assignment ->
                        onSelectAssignment(assignment)
                        showSelectionPanel = false
                    },
                    onGoToAssignments = onGoToAssignments,
                    onDone = { showSelectionPanel = false },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(
                            start = CanalGuardSpacing.md,
                            end = CanalGuardSpacing.md,
                            top = topInset,
                        ),
                )
            } else {
                ScanSelectionButton(
                    onClick = { showSelectionPanel = true },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = topInset, end = CanalGuardSpacing.md),
                )
            }
        },
    )
}

@Composable
private fun ScanSelectionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colors.paper.copy(alpha = 0.9f))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Change scan mode or assigned task" },
        contentAlignment = Alignment.Center,
    ) {
        SolarIcon(
            icon = SolarIcons.Linear.Settings,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            primaryColor = colors.ink,
        )
    }
}

@Composable
private fun ScanSelectionPanel(
    assignments: List<Assignment>,
    selectedAssignment: Assignment?,
    selectedMode: DetectionMode,
    onModeChange: (DetectionMode) -> Unit,
    onSelectAssignment: (Assignment) -> Unit,
    onGoToAssignments: () -> Unit,
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {},
) {
    val colors = MaterialTheme.canalGuardColors
    var showTaskDialog by rememberSaveable { mutableStateOf(false) }
    CanalGuardCard(modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
        ) {
            CanalGuardMetaText(
                text = "Scan mode",
                color = colors.inkMuted,
            )
            CanalGuardModeSegmentedControl(
                selected = selectedMode,
                onSelect = onModeChange,
                modifier = Modifier.fillMaxWidth(),
            )
            CanalGuardNoteRow(
                label = "Assigned task",
                value = selectedAssignment?.let { assignment ->
                    assignment.location.name.ifBlank { assignment.work }
                } ?: "Select an assigned task",
                onClick = { showTaskDialog = true },
                modifier = Modifier.padding(top = CanalGuardSpacing.xs),
            )
            if (selectedAssignment == null) {
                CanalGuardMetaText(
                    text = if (assignments.isEmpty()) {
                        "No assigned tasks available. Go to Assigned work."
                    } else {
                        "Select an assigned task to enable the camera."
                    },
                    color = colors.inkMuted,
                )
                if (assignments.isEmpty()) {
                    CanalGuardTextButton(
                        text = "Go to assignments",
                        onClick = onGoToAssignments,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (selectedAssignment != null) {
                CanalGuardTextButton(
                    text = "Done",
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showTaskDialog) {
        AlertDialog(
            onDismissRequest = { showTaskDialog = false },
            title = {
                CanalGuardSectionText(
                    text = "Choose assigned task",
                    color = colors.ink,
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
                ) {
                    if (assignments.isEmpty()) {
                        CanalGuardMetaText(
                            text = "No assigned tasks available.",
                            color = colors.inkMuted,
                        )
                    } else {
                        assignments.forEach { assignment ->
                            CanalGuardNoteRow(
                                label = assignment.location.name.ifBlank { assignment.work },
                                value = assignment.work,
                                onClick = {
                                    onSelectAssignment(assignment)
                                    showTaskDialog = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                CanalGuardTextButton(
                    text = "Cancel",
                    onClick = { showTaskDialog = false },
                )
            },
            shape = RoundedCornerShape(CanalGuardRadii.sheet),
            containerColor = colors.surface,
            titleContentColor = colors.ink,
            textContentColor = colors.ink,
            tonalElevation = 0.dp,
        )
    }
}

@Preview(name = "Scan entry – empty", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ScanEntryScreenEmptyPreview() {
    PreviewSurface {
        val colors = MaterialTheme.canalGuardColors
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.ink)
                .padding(CanalGuardSpacing.md),
        ) {
            ScanSelectionPanel(
                assignments = emptyList(),
                selectedAssignment = null,
                selectedMode = DetectionMode.Damage,
                onModeChange = {},
                onSelectAssignment = {},
                onGoToAssignments = {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "Scan entry – assignments", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ScanEntryScreenPopulatedPreview() {
    val assignments = previewAssignments()
    PreviewSurface {
        val colors = MaterialTheme.canalGuardColors
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.ink)
                .padding(CanalGuardSpacing.md),
        ) {
            ScanSelectionPanel(
                assignments = assignments,
                selectedAssignment = assignments.first(),
                selectedMode = DetectionMode.Damage,
                onModeChange = {},
                onSelectAssignment = {},
                onGoToAssignments = {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "Scan entry – waste selected", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ScanEntryScreenWastePreview() {
    val assignments = previewAssignments()
    PreviewSurface {
        val colors = MaterialTheme.canalGuardColors
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.ink)
                .padding(CanalGuardSpacing.md),
        ) {
            ScanSelectionPanel(
                assignments = assignments,
                selectedAssignment = assignments.first(),
                selectedMode = DetectionMode.Waste,
                onModeChange = {},
                onSelectAssignment = {},
                onGoToAssignments = {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
