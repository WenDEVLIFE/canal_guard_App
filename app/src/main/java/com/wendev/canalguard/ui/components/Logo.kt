package com.wendev.canalguard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.R
import com.wendev.canalguard.ui.theme.CanalGuardRadii
import com.wendev.canalguard.ui.theme.CanalGuardSpacing
import com.wendev.canalguard.ui.theme.CanalGuardTextStyles
import com.wendev.canalguard.ui.theme.canalGuardColors

/** App name in the `display` style, marked as a heading for TalkBack. */
@Composable
fun CanalGuardWordmark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.canalGuardColors.ink,
) {
    Text(
        text = stringResource(R.string.app_name),
        style = CanalGuardTextStyles.display,
        color = color,
        modifier = modifier.semantics { heading() },
    )
}

/**
 * Brand lockup: a 32dp ink mark with two water strokes beside the wordmark.
 * The mark is decorative; only the wordmark is exposed to accessibility.
 */
@Composable
fun CanalGuardLogo(
    modifier: Modifier = Modifier,
    showMark: Boolean = true,
) {
    val colors = MaterialTheme.canalGuardColors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CanalGuardSpacing.xs),
    ) {
        if (showMark) {
            val markModifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(CanalGuardRadii.control))
                .clearAndSetSemantics {}
            Canvas(modifier = markModifier) {
                drawRect(color = colors.ink)
                val stroke = 3.dp.toPx()
                drawLine(
                    color = colors.water,
                    start = Offset(size.width * 0.18f, size.height * 0.38f),
                    end = Offset(size.width * 0.82f, size.height * 0.38f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                val wave = Path().apply {
                    moveTo(size.width * 0.18f, size.height * 0.64f)
                    quadraticBezierTo(
                        size.width * 0.34f,
                        size.height * 0.50f,
                        size.width * 0.50f,
                        size.height * 0.64f,
                    )
                    quadraticBezierTo(
                        size.width * 0.66f,
                        size.height * 0.78f,
                        size.width * 0.82f,
                        size.height * 0.64f,
                    )
                }
                drawPath(
                    path = wave,
                    color = colors.water,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        CanalGuardWordmark()
    }
}
