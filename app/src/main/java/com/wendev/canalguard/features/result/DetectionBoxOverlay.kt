package com.wendev.canalguard.features.result

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.wendev.canalguard.ui.components.SeverityLevel
import com.wendev.canalguard.ui.theme.canalGuardColors
import kotlin.math.max

/**
 * Draws normalized detection boxes over an image displayed with
 * `ContentScale.Crop`: a 4dp surface halo stroke plus a 2dp severity stroke.
 * Renders nothing when there are no boxes or the image dimensions are invalid.
 */
@Composable
internal fun DetectionBoxOverlay(
    imageWidth: Int,
    imageHeight: Int,
    boxes: List<DetectionOverlay>,
    severity: SeverityLevel?,
    modifier: Modifier = Modifier,
) {
    if (boxes.isEmpty() || imageWidth <= 0 || imageHeight <= 0) return
    val colors = MaterialTheme.canalGuardColors
    val strokeColor = when (severity) {
        SeverityLevel.Severe -> colors.severe
        SeverityLevel.Moderate -> colors.moderate
        SeverityLevel.Minor -> colors.minor
        SeverityLevel.Inconclusive, null -> colors.inkMuted
    }
    Canvas(modifier = modifier) {
        val scale = max(
            size.width / imageWidth.toFloat(),
            size.height / imageHeight.toFloat(),
        )
        val displayedWidth = imageWidth.toFloat() * scale
        val displayedHeight = imageHeight.toFloat() * scale
        val offsetX = (size.width - displayedWidth) / 2f
        val offsetY = (size.height - displayedHeight) / 2f
        boxes.forEach { box ->
            val left = offsetX + box.left * displayedWidth
            val top = offsetY + box.top * displayedHeight
            val right = offsetX + box.right * displayedWidth
            val bottom = offsetY + box.bottom * displayedHeight
            val boxWidth = right - left
            val boxHeight = bottom - top
            if (boxWidth > 0f && boxHeight > 0f) {
                val topLeft = Offset(left, top)
                val boxSize = Size(boxWidth, boxHeight)
                drawRect(
                    color = colors.surface,
                    topLeft = topLeft,
                    size = boxSize,
                    style = Stroke(width = 4.dp.toPx()),
                )
                drawRect(
                    color = strokeColor,
                    topLeft = topLeft,
                    size = boxSize,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
    }
}
