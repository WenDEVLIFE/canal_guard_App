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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.wendev.canalguard.ui.components.CanalGuardBodyText
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardPrimaryButton
import com.wendev.canalguard.ui.components.CanalGuardSectionText
import com.wendev.canalguard.ui.components.CanalGuardSyncPill
import com.wendev.canalguard.ui.components.CanalGuardTextButton
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.components.SyncPillState
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewAssignment
import com.wendev.canalguard.ui.previews.previewAssignments
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors

@Composable
public fun AssignmentListScreen(
    assignments: List<Assignment>,
    message: String?,
    showingCachedAssignments: Boolean,
    onRefresh: () -> Unit,
    onOpen: (Assignment) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    isSigningOut: Boolean = false,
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
            CanalGuardMetaText(
                text = "Active assignments are cached on this device for offline use.",
                color = colors.inkMuted,
            )
            if (showingCachedAssignments) {
                CanalGuardSyncPill(
                    state = SyncPillState.Offline,
                    text = "Offline · cached",
                )
                CanalGuardMetaText(
                    text = "Offline: showing the last synced assignment details.",
                    color = colors.inkMuted,
                )
            }
            CanalGuardTextButton(
                text = "Refresh assignments",
                onClick = onRefresh,
                enabled = !isSigningOut,
            )
            CanalGuardTextButton(
                text = if (isSigningOut) "Signing out…" else "Sign out",
                onClick = onSignOut,
                enabled = !isSigningOut,
                color = colors.severe,
            )
            message?.let {
                CanalGuardMetaText(
                    text = it,
                    color = colors.severe,
                )
            }
            if (assignments.isEmpty()) {
                CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                    CanalGuardBodyText(
                        text = "No assignments yet. Your supervisor will assign work.",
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
                                text = assignment.location.directions,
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
                CanalGuardMetaText(
                    text = "${assignment.location.siteType} · ${assignment.status} · ${assignment.priority}",
                    color = colors.inkMuted,
                )
                assignment.location.canalName?.let {
                    CanalGuardBodyText(
                        text = "Canal: $it",
                        color = colors.ink,
                        modifier = Modifier.padding(top = CanalGuardSpacing.xs),
                    )
                }
                assignment.location.latitude?.let { latitude ->
                    assignment.location.longitude?.let { longitude ->
                        CanalGuardMetaText(
                            text = "Coordinates: $latitude, $longitude",
                            color = colors.inkMuted,
                            modifier = Modifier.padding(top = CanalGuardSpacing.xxs),
                        )
                    }
                }
            }
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                CanalGuardSectionText(
                    text = "Directions",
                    color = colors.ink,
                )
                CanalGuardBodyText(
                    text = assignment.location.directions,
                    color = colors.ink,
                    modifier = Modifier.padding(top = CanalGuardSpacing.xs),
                )
            }
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                CanalGuardSectionText(
                    text = "Requested work",
                    color = colors.ink,
                )
                CanalGuardBodyText(
                    text = assignment.work,
                    color = colors.ink,
                    modifier = Modifier.padding(top = CanalGuardSpacing.xs),
                )
                if (assignment.instructions.isNotBlank()) {
                    CanalGuardMetaText(
                        text = assignment.instructions,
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
            onSignOut = {},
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
