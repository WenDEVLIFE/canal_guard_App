package com.wendev.canalguard.inference

/**
 * A decoded detector box in source-photo pixel coordinates: `(cx, cy, width, height)`.
 *
 * Coordinates are center-based `(cx, cy)` plus `(width, height)` in source photo pixels
 * after undoing the letterbox transform (subtracting padding, dividing by scale, and
 * clamping to the source image bounds). [classId] is the model output class index and
 * [confidence] is the maximum per-class score for the anchor. Detections are never
 * exposed in worker UI.
 */
data class Detection(
    val cx: Float,
    val cy: Float,
    val width: Float,
    val height: Float,
    val confidence: Float,
    val classId: Int,
) {
    val left: Float get() = cx - width / 2f
    val top: Float get() = cy - height / 2f
    val right: Float get() = cx + width / 2f
    val bottom: Float get() = cy + height / 2f
}
