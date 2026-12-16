package com.wendev.canalguard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.canalGuardColors
import io.github.wolfeleo2.solaricons.core.SolarIcon

/**
 * Centered empty-state block: 72dp tinted icon badge, ink title, muted
 * message, and an optional secondary action capped at 240dp wide. Reused by
 * the dashboard, Assigned work, Scan entry, and Records empty states.
 */
@Composable
fun CanalGuardEmptyState(
    icon: SolarIcon,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.canalGuardColors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(colors.water.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            SolarIcon(
                icon = icon,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                primaryColor = colors.waterInk,
            )
        }
        CanalGuardTitleText(
            text = title,
            color = colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        CanalGuardBodyText(
            text = message,
            color = colors.inkMuted,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (actionText != null && onAction != null) {
            Box(
                modifier = Modifier
                    .padding(top = CanalGuardSpacing.xxs)
                    .widthIn(max = 240.dp),
            ) {
                CanalGuardSecondaryButton(
                    text = actionText,
                    onClick = onAction,
                )
            }
        }
    }
}
