package com.wendev.canalguard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.CanalGuardTextStyles
import com.wendev.canalguard.ui.theme.canalGuardColors

/**
 * Metric tile: caption above a mono numeric value. Callers pass a localized
 * [contentDescription] such as "Coverage, 12.4 percent".
 */
@Composable
fun CanalGuardMetricTile(
    caption: String,
    value: String,
    modifier: Modifier = Modifier,
    contentDescription: String = "$caption, $value",
) {
    val colors = MaterialTheme.canalGuardColors
    val shape = RoundedCornerShape(CanalGuardRadii.control)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape)
            .clearAndSetSemantics { this.contentDescription = contentDescription }
            .heightIn(min = 96.dp)
            .padding(CanalGuardSpacing.md),
        verticalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xxs),
    ) {
        Text(
            text = caption,
            style = CanalGuardTextStyles.meta,
            color = colors.inkMuted,
            maxLines = 2,
        )
        Text(
            text = value,
            style = CanalGuardTextStyles.numericLarge,
            color = colors.ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}
