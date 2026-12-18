package com.wendev.canalguard.inference

import kotlin.math.max
import kotlin.math.min

/**
 * Greedy per-class non-maximum suppression over decoded [Detection]s.
 *
 * Candidates are ordered by confidence descending with a deterministic `classId`
 * ascending tie-break. A candidate is suppressed when an already-kept detection of the
 * same class has IoU strictly greater than the threshold; different classes never
 * suppress each other. Inputs are never mutated.
 */
object Nms {
    const val DEFAULT_IOU_THRESHOLD = 0.7f

    /** Returns the kept detections ordered by confidence descending, then class ID. */
    fun apply(
        detections: List<Detection>,
        iouThreshold: Float = DEFAULT_IOU_THRESHOLD,
    ): List<Detection> {
        require(iouThreshold in 0f..1f) {
            "iouThreshold must be in 0..1, was $iouThreshold"
        }
        if (detections.isEmpty()) return emptyList()

        val ordered = detections.sortedWith(
            compareByDescending<Detection> { it.confidence }.thenBy { it.classId },
        )
        val kept = ArrayList<Detection>(ordered.size)
        for (candidate in ordered) {
            var suppressed = false
            for (existing in kept) {
                if (existing.classId != candidate.classId) continue
                if (intersectionOverUnion(existing, candidate) > iouThreshold) {
                    suppressed = true
                    break
                }
            }
            if (!suppressed) kept += candidate
        }
        return kept
    }

    /** Edge-based intersection over union; returns `0f` for non-overlapping or empty boxes. */
    fun intersectionOverUnion(a: Detection, b: Detection): Float {
        val overlapLeft = max(a.left, b.left)
        val overlapTop = max(a.top, b.top)
        val overlapRight = min(a.right, b.right)
        val overlapBottom = min(a.bottom, b.bottom)
        val overlapWidth = overlapRight - overlapLeft
        val overlapHeight = overlapBottom - overlapTop
        if (overlapWidth <= 0f || overlapHeight <= 0f) return 0f

        val intersection = overlapWidth.toDouble() * overlapHeight.toDouble()
        val areaA = a.width.toDouble() * a.height.toDouble()
        val areaB = b.width.toDouble() * b.height.toDouble()
        val union = areaA + areaB - intersection
        if (union <= 0.0) return 0f
        return (intersection / union).toFloat()
    }
}
