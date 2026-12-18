package com.wendev.canalguard.features.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.features.assignments.AssignmentCard
import com.wendev.canalguard.repository.WorkerProfile
import com.wendev.canalguard.ui.components.CanalGuardEmptyState
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardMetricTile
import com.wendev.canalguard.ui.components.CanalGuardModeSegmentedControl
import com.wendev.canalguard.ui.components.CanalGuardPrimaryButton
import com.wendev.canalguard.ui.components.CanalGuardSectionText
import com.wendev.canalguard.ui.components.CanalGuardSyncPill
import com.wendev.canalguard.ui.components.CanalGuardTextButton
import com.wendev.canalguard.ui.components.CanalGuardTitleText
import com.wendev.canalguard.ui.components.CanalGuardTopAppBar
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.components.SyncPillState
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewAssignments
import com.wendev.canalguard.ui.previews.previewWorkerProfile
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.ClipboardList
import io.github.wolfeleo2.solaricons.linear.User

/**
 * Worker Home dashboard: profile hero, assignment counts, the primary scan
 * action, and a preview of the first two assigned jobs. Offline/cached state
 * and refresh live in the status row under the hero.
 */
@Composable
public fun WorkerDashboardScreen(
    profile: WorkerProfile?,
    isProfileLoading: Boolean,
    assignments: List<Assignment>,
    message: String?,
    showingCachedAssignments: Boolean,
    onRefresh: () -> Unit,
    onScan: () -> Unit,
    onViewAssignments: () -> Unit,
    onOpenAssignment: (Assignment) -> Unit,
    selectedMode: DetectionMode = DetectionMode.Damage,
    onModeChange: (DetectionMode) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val inProgressCount = remember(assignments) {
        assignments.count { it.status == "in_progress" }
    }
    val previewItems = remember(assignments) { assignments.take(2) }

    Column(modifier.fillMaxSize()) {
        CanalGuardTopAppBar(title = "Dashboard")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(CanalGuardSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.md),
        ) {
            DashboardProfileHero(
                profile = profile,
                isLoading = isProfileLoading,
            )

            Column(verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xxs)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showingCachedAssignments) {
                        CanalGuardSyncPill(
                            state = SyncPillState.Offline,
                            text = "Offline · cached",
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    CanalGuardTextButton(
                        text = "Refresh",
                        onClick = onRefresh,
                    )
                }
                if (message != null) {
                    CanalGuardMetaText(
                        text = message,
                        color = colors.inkMuted,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
            ) {
                CanalGuardMetricTile(
                    caption = "Assigned work",
                    value = assignments.size.toString(),
                    contentDescription = "Assigned work, ${assignments.size}",
                    modifier = Modifier.weight(1f),
                )
                CanalGuardMetricTile(
                    caption = "In progress",
                    value = inProgressCount.toString(),
                    contentDescription = "In progress, $inProgressCount",
                    modifier = Modifier.weight(1f),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs)) {
                CanalGuardSectionText(
                    text = "Scan mode",
                    color = colors.ink,
                )
                CanalGuardModeSegmentedControl(
                    selected = selectedMode,
                    onSelect = onModeChange,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            CanalGuardPrimaryButton(
                text = "Scan canal",
                onClick = onScan,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CanalGuardSectionText(
                    text = "Assigned work",
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                CanalGuardTextButton(
                    text = "View all",
                    onClick = onViewAssignments,
                )
            }

            if (previewItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = CanalGuardSpacing.md),
                    contentAlignment = Alignment.Center,
                ) {
                    CanalGuardEmptyState(
                        icon = SolarIcons.Linear.ClipboardList,
                        title = "No assignments yet",
                        message = "Your supervisor will assign work. Refresh when connected.",
                        actionText = "Refresh",
                        onAction = onRefresh,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                previewItems.forEach { assignment ->
                    AssignmentCard(
                        assignment = assignment,
                        onClick = { onOpenAssignment(assignment) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardProfileHero(
    profile: WorkerProfile?,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val shape = RoundedCornerShape(CanalGuardRadii.sheet)
    val title = profile?.name ?: if (isLoading) "Loading profile…" else "CanalGuard worker"
    val supporting = profile?.email ?: if (isLoading) {
        "Fetching your profile…"
    } else {
        "Field inspection workspace"
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.waterInk)
            .padding(horizontal = 20.dp, vertical = CanalGuardSpacing.lg),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    profile != null -> CanalGuardTitleText(
                        text = dashboardInitials(profile),
                        color = colors.waterInk,
                        maxLines = 1,
                        softWrap = false,
                    )
                    isLoading -> CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = colors.waterInk,
                        strokeWidth = 2.dp,
                    )
                    else -> SolarIcon(
                        icon = SolarIcons.Linear.User,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        primaryColor = colors.waterInk,
                    )
                }
            }
            Spacer(modifier = Modifier.width(CanalGuardSpacing.sm))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xxs),
            ) {
                CanalGuardMetaText(
                    text = "WORKER DASHBOARD",
                    color = colors.surface.copy(alpha = 0.85f),
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false,
                )
                CanalGuardTitleText(
                    text = title,
                    color = colors.surface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                CanalGuardMetaText(
                    text = supporting,
                    color = colors.surface.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun dashboardInitials(profile: WorkerProfile): String {
    val nameParts = profile.name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    val initials = when {
        nameParts.size >= 2 -> "${nameParts.first().first()}${nameParts[1].first()}"
        nameParts.size == 1 -> nameParts.first().take(1)
        else -> profile.email.trim().take(1)
    }
    return initials.uppercase().ifEmpty { "W" }
}

@Preview(name = "Worker dashboard", showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun WorkerDashboardScreenPreview() {
    PreviewSurface {
        WorkerDashboardScreen(
            profile = previewWorkerProfile(),
            isProfileLoading = false,
            assignments = previewAssignments(),
            message = null,
            showingCachedAssignments = false,
            onRefresh = {},
            onScan = {},
            onViewAssignments = {},
            onOpenAssignment = {},
        )
    }
}

@Preview(name = "Worker dashboard – offline empty", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun WorkerDashboardScreenOfflineEmptyPreview() {
    PreviewSurface {
        WorkerDashboardScreen(
            profile = previewWorkerProfile(),
            isProfileLoading = false,
            assignments = emptyList(),
            message = "Showing cached assignments. Reconnect to refresh.",
            showingCachedAssignments = true,
            onRefresh = {},
            onScan = {},
            onViewAssignments = {},
            onOpenAssignment = {},
        )
    }
}
