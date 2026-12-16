package com.wendev.canalguard.assignments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardPrimaryButton
import com.wendev.canalguard.ui.components.CanalGuardSyncPill
import com.wendev.canalguard.ui.components.CanalGuardTextButton
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.components.SyncPillState
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewAssignment
import com.wendev.canalguard.ui.previews.previewAssignments
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.CanalGuardTextStyles
import com.wendev.canalguard.ui.theme.canalGuardColors

@Composable
public fun AssignmentListScreen(
    assignments: List<Assignment>,
    message: String?,
    showingCachedAssignments: Boolean,
    onRefresh: () -> Unit,
    onOpen: (Assignment) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(title = "Assigned work")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = CanalGuardSpacing.md, vertical = CanalGuardSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
        ) {
            Text(
                text = "Active assignments are cached on this device for offline use.",
                style = CanalGuardTextStyles.meta,
                color = colors.inkMuted,
            )
            if (showingCachedAssignments) {
                CanalGuardSyncPill(
                    state = SyncPillState.Offline,
                    text = "Offline · cached",
                )
                Text(
                    text = "Offline: showing the last synced assignment details.",
                    style = CanalGuardTextStyles.meta,
                    color = colors.inkMuted,
                )
            }
            CanalGuardTextButton(
                text = "Refresh assignments",
                onClick = onRefresh,
            )
            message?.let {
                Text(
                    text = it,
                    style = CanalGuardTextStyles.meta,
                    color = colors.severe,
                )
            }
            if (assignments.isEmpty()) {
                CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No assignments yet. Your supervisor will assign work.",
                        style = CanalGuardTextStyles.body,
                        color = colors.ink,
                    )
                }
            } else {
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
                            onClick = { onOpen(assignment) },
                        ) {
                            Text(
                                text = assignment.location.name,
                                style = CanalGuardTextStyles.section,
                                color = colors.ink,
                            )
                            Text(
                                text = "${assignment.location.siteType} · ${assignment.priority}",
                                style = CanalGuardTextStyles.meta,
                                color = colors.inkMuted,
                                modifier = Modifier.padding(top = CanalGuardSpacing.xxs),
                            )
                            Text(
                                text = assignment.work,
                                style = CanalGuardTextStyles.body,
                                color = colors.ink,
                                modifier = Modifier.padding(top = CanalGuardSpacing.xs),
                            )
                            Text(
                                text = assignment.location.directions,
                                style = CanalGuardTextStyles.meta,
                                color = colors.inkMuted,
                                modifier = Modifier.padding(top = CanalGuardSpacing.xxs),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
public fun AssignmentDetailScreen(assignment: Assignment, onBack: () -> Unit, onStartScan: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.canalGuardColors
    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(
            title = assignment.location.name,
            navigationIcon = {
                CanalGuardTextButton(text = "Back", onClick = onBack)
            },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
        ) {
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${assignment.location.siteType} · ${assignment.status} · ${assignment.priority}",
                    style = CanalGuardTextStyles.meta,
                    color = colors.inkMuted,
                )
                assignment.location.canalName?.let {
                    Text(
                        text = "Canal: $it",
                        style = CanalGuardTextStyles.body,
                        color = colors.ink,
                        modifier = Modifier.padding(top = CanalGuardSpacing.xs),
                    )
                }
                assignment.location.latitude?.let { latitude ->
                    assignment.location.longitude?.let { longitude ->
                        Text(
                            text = "Coordinates: $latitude, $longitude",
                            style = CanalGuardTextStyles.meta,
                            color = colors.inkMuted,
                            modifier = Modifier.padding(top = CanalGuardSpacing.xxs),
                        )
                    }
                }
            }
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Directions",
                    style = CanalGuardTextStyles.section,
                    color = colors.ink,
                )
                Text(
                    text = assignment.location.directions,
                    style = CanalGuardTextStyles.body,
                    color = colors.ink,
                    modifier = Modifier.padding(top = CanalGuardSpacing.xs),
                )
            }
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Requested work",
                    style = CanalGuardTextStyles.section,
                    color = colors.ink,
                )
                Text(
                    text = assignment.work,
                    style = CanalGuardTextStyles.body,
                    color = colors.ink,
                    modifier = Modifier.padding(top = CanalGuardSpacing.xs),
                )
                if (assignment.instructions.isNotBlank()) {
                    Text(
                        text = assignment.instructions,
                        style = CanalGuardTextStyles.meta,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(top = CanalGuardSpacing.xs),
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CanalGuardSpacing.md),
        ) {
            CanalGuardPrimaryButton(text = "Start scan", onClick = onStartScan)
        }
    }
}

@Preview(name = "Assignment list", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun AssignmentListScreenPreview() {
    PreviewSurface {
        AssignmentListScreen(
            assignments = previewAssignments(),
            message = null,
            showingCachedAssignments = true,
            onRefresh = {},
            onOpen = {},
        )
    }
}

@Preview(name = "Assignment detail", showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun AssignmentDetailScreenPreview() {
    PreviewSurface {
        AssignmentDetailScreen(
            assignment = previewAssignment(),
            onBack = {},
            onStartScan = {},
        )
    }
}
