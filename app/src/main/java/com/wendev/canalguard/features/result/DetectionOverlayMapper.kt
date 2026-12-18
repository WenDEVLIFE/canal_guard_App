package com.wendev.canalguard.features.result

import com.wendev.canalguard.assessment.DetectionAssessment
import com.wendev.canalguard.inference.Detection
import com.wendev.canalguard.inference.InferenceModel
import com.wendev.canalguard.security.AiSubjectPolicy

/**
 * Pure mapper from inference detections to normalized UI-only overlay boxes.
 *
 * Uses the same target-class allowlist as the assessment engine and converts
 * source-photo pixel boxes to clamped 0..1 coordinates. Blocked classes never
 * produce overlays; no labels or confidence values are carried.
 */
object DetectionOverlayMapper {
    fun toOverlays(
        detections: List<Detection>,
        model: InferenceModel,
        sourceWidth: Int,
        sourceHeight: Int,
    ): List<DetectionOverlay> {
        if (sourceWidth <= 0 || sourceHeight <= 0) return emptyList()
        val width = sourceWidth.toFloat()
        val height = sourceHeight.toFloat()
        val overlays = ArrayList<DetectionOverlay>(detections.size)
        for (detection in detections) {
            val className = DetectionAssessment.modelClassName(model, detection.classId)
            if (!AiSubjectPolicy.isAllowedDetectionClass(model, className)) continue
            val rawLeft = detection.left
            val rawTop = detection.top
            val rawRight = detection.right
            val rawBottom = detection.bottom
            if (
                !rawLeft.isFinite() ||
                !rawTop.isFinite() ||
                !rawRight.isFinite() ||
                !rawBottom.isFinite()
            ) {
                continue
            }
            val left = (rawLeft / width).coerceIn(0f, 1f)
            val top = (rawTop / height).coerceIn(0f, 1f)
            val right = (rawRight / width).coerceIn(0f, 1f)
            val bottom = (rawBottom / height).coerceIn(0f, 1f)
            if (right <= left || bottom <= top) continue
            overlays.add(
                DetectionOverlay(
                    left = left,
                    top = top,
                    right = right,
                    bottom = bottom,
                ),
            )
        }
        return overlays
    }
}
