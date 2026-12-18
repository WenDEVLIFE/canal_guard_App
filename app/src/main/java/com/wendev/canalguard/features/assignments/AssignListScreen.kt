package com.wendev.canalguard.features.assignments

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.ui.components.CanalGuardBodyText
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardEmptyState
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardPrimaryButton
import com.wendev.canalguard.ui.components.CanalGuardSecondaryButton
import com.wendev.canalguard.ui.components.CanalGuardSectionText
import com.wendev.canalguard.ui.components.CanalGuardSyncPill
import com.wendev.canalguard.ui.components.CanalGuardTextButton
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.components.SyncPillState
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewAssignment
import com.wendev.canalguard.ui.previews.previewAssignments
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.ClipboardList
import io.github.wolfeleo2.solaricons.linear.MapPoint
import io.github.wolfeleo2.solaricons.linear.Route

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xxs),
                ) {
                    CanalGuardMetaText(
                        text = if (assignments.size == 1) {
                            "1 active assignment"
                        } else {
                            "${assignments.size} active assignments"
                        },
                        color = colors.inkMuted,
                    )
                    if (showingCachedAssignments) {
                        CanalGuardSyncPill(
                            state = SyncPillState.Offline,
                            text = "Offline · cached",
                        )
                    }
                }
                CanalGuardTextButton(
                    text = "Refresh",
                    onClick = onRefresh,
                )
            }
            message?.let {
                CanalGuardMetaText(
                    text = it,
                    color = if (it.startsWith("Showing cached")) colors.inkMuted else colors.severe,
                )
            }
            if (assignments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CanalGuardEmptyState(
                        icon = SolarIcons.Linear.ClipboardList,
                        title = "No assignments yet",
                        message = "No assigned work right now. Your supervisor will assign work; refresh when connected.",
                        actionText = "Refresh",
                        onAction = onRefresh,
                        modifier = Modifier.fillMaxWidth(),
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
                        AssignmentCard(
                            assignment = assignment,
                            onClick = { onOpen(assignment) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
public fun AssignmentDetailScreen(assignment: Assignment, onBack: () -> Unit, onStartScan: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.canalGuardColors
    val context = LocalContext.current
    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(
            title = assignment.location.name,
            onBack = onBack,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(CanalGuardRadii.control))
                            .background(colors.water.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        SolarIcon(
                            icon = SolarIcons.Linear.MapPoint,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            primaryColor = colors.waterInk,
                        )
                    }
                    Spacer(modifier = Modifier.width(CanalGuardSpacing.sm))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xxs),
                    ) {
                        CanalGuardBodyText(
                            text = assignment.location.siteType.replace('_', ' '),
                            color = colors.ink,
                        )
                        CanalGuardMetaText(
                            text = "${assignmentStatusLabel(assignment.status)} · ${assignmentPriorityLabel(assignment.priority)} priority",
                            color = colors.inkMuted,
                        )
                    }
                }
                assignment.location.canalName?.let {
                    CanalGuardBodyText(
                        text = "Canal: $it",
                        color = colors.ink,
                        modifier = Modifier.padding(top = CanalGuardSpacing.sm),
                    )
                }
                assignment.location.latitude?.let { latitude ->
                    assignment.location.longitude?.let { longitude ->
                        CanalGuardMetaText(
                            text = "Coordinates: $latitude, $longitude",
                            color = colors.inkMuted,
                            modifier = Modifier.padding(top = CanalGuardSpacing.xs),
                        )
                        CanalGuardSecondaryButton(
                            text = "Open in maps",
                            onClick = {
                                openLocationInMaps(context, latitude, longitude, assignment.location.name)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = CanalGuardSpacing.sm),
                        )
                    }
                }
            }
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(CanalGuardRadii.control))
                            .background(colors.water.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        SolarIcon(
                            icon = SolarIcons.Linear.Route,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            primaryColor = colors.waterInk,
                        )
                    }
                    Spacer(modifier = Modifier.width(CanalGuardSpacing.sm))
                    CanalGuardSectionText(
                        text = "Directions",
                        color = colors.ink,
                    )
                }
                CanalGuardBodyText(
                    text = assignment.location.directions,
                    color = colors.ink,
                    modifier = Modifier.padding(top = CanalGuardSpacing.sm),
                )
            }
            CanalGuardCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(CanalGuardRadii.control))
                            .background(colors.water.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        SolarIcon(
                            icon = SolarIcons.Linear.ClipboardList,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            primaryColor = colors.waterInk,
                        )
                    }
                    Spacer(modifier = Modifier.width(CanalGuardSpacing.sm))
                    CanalGuardSectionText(
                        text = "Requested work",
                        color = colors.ink,
                    )
                }
                CanalGuardBodyText(
                    text = assignment.work,
                    color = colors.ink,
                    modifier = Modifier.padding(top = CanalGuardSpacing.sm),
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
