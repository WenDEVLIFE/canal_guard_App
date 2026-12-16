package com.wendev.canalguard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.CanalGuardTextStyles
import com.wendev.canalguard.ui.theme.canalGuardColors

/** Tappable label/value row with a 16dp trailing chevron; merged for TalkBack. */
@Composable
fun CanalGuardNoteRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val shape = RoundedCornerShape(CanalGuardRadii.control)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = CanalGuardSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = CanalGuardTextStyles.meta,
            color = colors.inkMuted,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(modifier = Modifier.width(CanalGuardSpacing.sm))
        Text(
            text = value,
            style = CanalGuardTextStyles.body,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(CanalGuardSpacing.xs))
        Canvas(
            modifier = Modifier
                .size(16.dp)
                .clearAndSetSemantics {},
        ) {
            val stroke = 2.dp.toPx()
            val chevron = Path().apply {
                moveTo(size.width * 0.35f, size.height * 0.18f)
                lineTo(size.width * 0.68f, size.height * 0.5f)
                lineTo(size.width * 0.35f, size.height * 0.82f)
            }
            drawPath(
                path = chevron,
                color = colors.inkMuted,
                style = Stroke(
                    width = stroke,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

/**
 * 88dp record row: canal name and severity chip on line one, timestamp and
 * sync state on line two.
 */
@Composable
fun CanalGuardRecordRow(
    canalName: String,
    timestamp: String,
    severity: SeverityLevel,
    severityLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    syncText: String? = null,
    syncState: SyncPillState = SyncPillState.Offline,
) {
    val colors = MaterialTheme.canalGuardColors
    val shape = RoundedCornerShape(CanalGuardRadii.control)
    val dotColor = when (syncState) {
        SyncPillState.Offline -> colors.inkMuted
        SyncPillState.Synced -> colors.water
        SyncPillState.Failed -> colors.severe
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(88.dp)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(
                horizontal = CanalGuardSpacing.md,
                vertical = CanalGuardSpacing.sm,
            ),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = canalName,
                style = CanalGuardTextStyles.body,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(CanalGuardSpacing.xs))
            CanalGuardSeverityChip(
                severity = severity,
                label = severityLabel,
            )
        }
        Spacer(modifier = Modifier.height(CanalGuardSpacing.xxs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = timestamp,
                style = CanalGuardTextStyles.meta,
                color = colors.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (syncText != null) {
                Spacer(modifier = Modifier.width(CanalGuardSpacing.xs))
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .clearAndSetSemantics {},
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = syncText,
                    style = CanalGuardTextStyles.meta,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
