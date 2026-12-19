package com.wendev.canalguard.features.result

import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.components.SeverityLevel

/** Visual encoding categories for an assessment result. */
enum class DetectionCategory { Damage, Waste, Metal }

/**
 * UI model for an assessment produced for a captured photo. Values are only
 * shown when actually recorded; null/blank fields render honest "not
 * recorded" copy instead of fabricated metrics or recommendations.
 */
data class AssessmentResult(
    val verdict: String,
    val severity: SeverityLevel? = null,
    val status: String? = null,
    val detections: Int? = null,
    val coverage: Float? = null,
    val recommendation: String? = null,
    val action: String? = null,
    val categories: List<DetectionCategory> = emptyList(),
    val mode: DetectionMode? = null,
    val schemaVersion: String? = null,
    val modelVersion: String? = null,
    val appVersion: String? = null,
)

/**
 * Normalized (0..1) detection box in source-photo space. Boxes are persisted
 * locally in Room with the scan record so Record detail can redraw them after
 * Save/restart; they are never uploaded or synced to Firestore. Still no labels
 * or confidence values.
 */
data class DetectionOverlay(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)
