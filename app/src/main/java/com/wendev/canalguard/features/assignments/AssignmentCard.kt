package com.wendev.canalguard.features.assignments

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.repository.Assignment
import com.wendev.canalguard.ui.components.CanalGuardBodyText
import com.wendev.canalguard.ui.components.CanalGuardCard
import com.wendev.canalguard.ui.components.CanalGuardMetaText
import com.wendev.canalguard.ui.components.CanalGuardSectionText
import com.wendev.canalguard.ui.previews.PreviewSurface
import com.wendev.canalguard.ui.previews.previewAssignment
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.SolarIcons
import io.github.wolfeleo2.solaricons.core.SolarIcon
import io.github.wolfeleo2.solaricons.linear.AltArrowRight
import io.github.wolfeleo2.solaricons.linear.ClipboardList
import io.github.wolfeleo2.solaricons.linear.MapPoint

/** Human-readable status label: snake_case becomes a capitalized sentence word. */
internal fun assignmentStatusLabel(status: String): String = status
    .replace('_', ' ')
    .trim()
    .replaceFirstChar { it.uppercase() }

/** Human-readable priority label: snake_case becomes a capitalized word. */
internal fun assignmentPriorityLabel(priority: String): String = priority
    .replace('_', ' ')
    .trim()
    .replaceFirstChar { it.uppercase() }

/**
 * Shared assignment card for the dashboard, Assigned work list, and Scan
 * assignment picker. Shows a leading clipboard icon badge, location name with
 * priority pill, site type and human status, work summary, optional directions,
 * trailing chevron, and an optional inline action label.
 */
@Composable
fun AssignmentCard(
    assignment: Assignment,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
) {
    val colors = MaterialTheme.canalGuardColors
    CanalGuardCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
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
                    icon = SolarIcons.Linear.ClipboardList,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CanalGuardSectionText(
                        text = assignment.location.name,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(CanalGuardSpacing.xs))
                    PriorityTag(priority = assignment.priority)
                }
                CanalGuardMetaText(
                    text = "${assignment.location.siteType.replace('_', ' ')} · ${assignmentStatusLabel(assignment.status)}",
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(CanalGuardSpacing.xs))
            SolarIcon(
                icon = SolarIcons.Linear.AltArrowRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                primaryColor = colors.inkMuted,
            )
        }
        CanalGuardBodyText(
            text = assignment.work,
            color = colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = CanalGuardSpacing.sm),
        )
        if (assignment.location.directions.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = CanalGuardSpacing.xs),
                verticalAlignment = Alignment.Top,
            ) {
                SolarIcon(
                    icon = SolarIcons.Linear.MapPoint,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp),
                    primaryColor = colors.inkMuted,
                )
                Spacer(modifier = Modifier.width(CanalGuardSpacing.xs))
                CanalGuardMetaText(
                    text = assignment.location.directions,
                    color = colors.inkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (actionLabel != null) {
            CanalGuardMetaText(
                text = actionLabel,
                color = colors.waterInk,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = CanalGuardSpacing.xs),
            )
        }
    }
}

@Composable
private fun PriorityTag(
    priority: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val label: String
    val tone: Color
    when (priority.lowercase()) {
        "urgent" -> {
            label = "Urgent"
            tone = colors.severe
        }
        "high" -> {
            label = "High"
            tone = colors.moderate
        }
        "normal" -> {
            label = "Normal"
            tone = colors.waterInk
        }
        "low" -> {
            label = "Low"
            tone = colors.minor
        }
        else -> {
            label = assignmentPriorityLabel(priority)
            tone = colors.inkMuted
        }
    }
    val shape = RoundedCornerShape(CanalGuardRadii.pill)
    Box(
        modifier = modifier
            .clip(shape)
            .background(tone.copy(alpha = 0.12f))
            .border(1.dp, tone.copy(alpha = 0.4f), shape)
            .padding(
                horizontal = CanalGuardSpacing.xs,
                vertical = CanalGuardSpacing.xxs,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CanalGuardMetaText(
            text = label,
            color = tone,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Preview(name = "Assignment card", showBackground = true, widthDp = 360, heightDp = 280)
@Composable
private fun AssignmentCardPreview() {
    PreviewSurface {
        AssignmentCard(
            assignment = previewAssignment(),
            onClick = {},
            actionLabel = "Start scan",
            modifier = Modifier.padding(CanalGuardSpacing.md),
        )
    }
}
