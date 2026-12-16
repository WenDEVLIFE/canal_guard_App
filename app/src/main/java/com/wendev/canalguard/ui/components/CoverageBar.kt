package com.wendev.canalguard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.CanalGuardTextStyles
import com.wendev.canalguard.ui.theme.canalGuardColors

/** Coverage bar with a non-wrapping mono percentage label. */
@Composable
fun CanalGuardCoverageBar(
    progress: Float,
    percentageText: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.canalGuardColors
    val clamped = progress.coerceIn(0f, 1f)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.sm),
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
                },
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = colors.line, cornerRadius = radius)
            if (clamped > 0f) {
                drawRoundRect(
                    color = colors.ink,
                    topLeft = Offset.Zero,
                    size = Size(size.width * clamped, size.height),
                    cornerRadius = radius,
                )
            }
        }
        Text(
            text = percentageText,
            style = CanalGuardTextStyles.numericMeta,
            color = colors.ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}
