package com.wendev.canalguard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardTextStyles
import com.wendev.canalguard.ui.theme.canalGuardColors

enum class SyncPillState { Offline, Synced, Failed }

/** Compact sync state pill: state-coloured dot plus readable text label. */
@Composable
fun CanalGuardSyncPill(
    state: SyncPillState,
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val shape = RoundedCornerShape(CanalGuardRadii.pill)
    val dotColor = when (state) {
        SyncPillState.Offline -> colors.inkMuted
        SyncPillState.Synced -> colors.water
        SyncPillState.Failed -> colors.severe
    }
    Row(
        modifier = modifier
            .height(28.dp)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape)
            .clearAndSetSemantics { contentDescription = text }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = text,
            style = CanalGuardTextStyles.meta,
            color = colors.ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}
