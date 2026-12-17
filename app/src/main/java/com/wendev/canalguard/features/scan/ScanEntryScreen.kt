package com.wendev.canalguard.features.scan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.features.assignments.AssignmentCard
import com.wendev.canalguard.ui.components.CanalGuardEmptyState
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardSectionText
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewAssignments
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.linear.Scanner

@Composable
public fun ScanEntryScreen(
    assignments: List<Assignment>,
    onStartScan: (Assignment) -> Unit,
    onGoToAssignments: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(title = "Scan canal")
        if (assignments.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(CanalGuardSpacing.md),
                contentAlignment = Alignment.Center,
            ) {
                CanalGuardEmptyState(
                    icon = SolarIcons.Linear.Scanner,
                    title = "No scan in progress",
                    message = "Open an assignment to start a scan.",
                    actionText = "Go to assignments",
                    onAction = onGoToAssignments,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = CanalGuardSpacing.md, vertical = CanalGuardSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xxs),
                ) {
                    CanalGuardSectionText(
                        text = "Choose an assignment",
                        color = colors.ink,
                    )
                    CanalGuardMetaText(
                        text = "Tap a job to start scanning.",
                        color = colors.inkMuted,
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = CanalGuardSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
                ) {
                    items(assignments, key = { it.id }) { assignment ->
                        AssignmentCard(
                            assignment = assignment,
                            onClick = { onStartScan(assignment) },
                            actionLabel = "Start scan",
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Scan entry – empty", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ScanEntryScreenEmptyPreview() {
    PreviewSurface {
        ScanEntryScreen(
            assignments = emptyList(),
            onStartScan = {},
            onGoToAssignments = {},
        )
    }
}

@Preview(name = "Scan entry – assignments", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun ScanEntryScreenPopulatedPreview() {
    PreviewSurface {
        ScanEntryScreen(
            assignments = previewAssignments(),
            onStartScan = {},
            onGoToAssignments = {},
        )
    }
}
