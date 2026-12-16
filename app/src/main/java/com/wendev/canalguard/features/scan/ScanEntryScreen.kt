package com.wendev.canalguard.features.scan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.wendev.canalguard.assignments.Assignment
import com.wendev.canalguard.ui.components.CanalGuardBodyText
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardSecondaryButton
import com.wendev.canalguard.ui.components.CanalGuardSectionText
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewAssignments
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors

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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(CanalGuardSpacing.md),
                verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
            ) {
                CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                    CanalGuardSectionText(
                        text = "No scan in progress",
                        color = colors.ink,
                    )
                    CanalGuardBodyText(
                        text = "Open an assignment to start a scan.",
                        color = colors.ink,
                        modifier = Modifier.padding(top = CanalGuardSpacing.xs),
                    )
                }
                CanalGuardSecondaryButton(
                    text = "Go to assignments",
                    onClick = onGoToAssignments,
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
                CanalGuardMetaText(
                    text = "Choose an assignment to scan.",
                    color = colors.inkMuted,
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = CanalGuardSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
                ) {
                    items(assignments, key = { it.id }) { assignment ->
                        CanalGuardCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onStartScan(assignment) },
                        ) {
                            CanalGuardSectionText(
                                text = assignment.location.name,
                                color = colors.ink,
                            )
                            CanalGuardMetaText(
                                text = "${assignment.location.siteType} · ${assignment.priority}",
                                color = colors.inkMuted,
                                modifier = Modifier.padding(top = CanalGuardSpacing.xxs),
                            )
                            CanalGuardBodyText(
                                text = assignment.work,
                                color = colors.ink,
                                modifier = Modifier.padding(top = CanalGuardSpacing.xs),
                            )
                            CanalGuardMetaText(
                                text = "Start scan",
                                color = colors.waterInk,
                                modifier = Modifier.padding(top = CanalGuardSpacing.xs),
                            )
                        }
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
