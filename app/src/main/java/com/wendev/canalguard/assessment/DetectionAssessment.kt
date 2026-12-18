package com.wendev.canalguard.assessment

import com.wendev.canalguard.inference.Detection
import com.wendev.canalguard.inference.InferenceModel

/** Combined coverage and rule-engine output for one detector run. */
data class DetectionAssessmentResult(
    val assessment: ConditionAssessmentResult,
    val coverage: CoverageResult,
)

/**
 * Pure-Kotlin bridge from inference [Detection] output to the assessment engine.
 *
 * Model class IDs map to the Python engine's class names: Damage `0`/`1` →
 * `damage_0`/`damage_1` (mapped by the engine to `crack`/`spalling`) and Waste `0` →
 * `floater` (mapped to `floating_debris`). Unknown IDs fall through as `damage_X` or
 * `waste_X` so the engine reports `UNRECOGNIZED_DETECTIONS`.
 */
object DetectionAssessment {
    fun modelClassName(model: InferenceModel, classId: Int): String = when (model) {
        InferenceModel.Damage -> when (classId) {
            0 -> "damage_0"
            1 -> "damage_1"
            else -> "damage_$classId"
        }
        InferenceModel.Waste -> when (classId) {
            0 -> "floater"
            else -> "waste_$classId"
        }
    }

    fun assess(
        model: InferenceModel,
        detections: List<Detection>,
        sourceWidth: Int,
        sourceHeight: Int,
        visibilityAdequate: Boolean = true,
        conditionAssessment: ConditionAssessment = ConditionAssessment(),
    ): DetectionAssessmentResult {
        val coverageDetections = detections.map { detection ->
            CoverageDetection(
                classId = detection.classId,
                className = modelClassName(model, detection.classId),
                confidence = detection.confidence.toDouble(),
                boundingBox = CoverageBox(
                    x1 = detection.left.toDouble(),
                    y1 = detection.top.toDouble(),
                    x2 = detection.right.toDouble(),
                    y2 = detection.bottom.toDouble(),
                ),
            )
        }

        val coverage = CoverageCalculator.calculateDamageCoverage(
            detections = coverageDetections,
            imageWidth = sourceWidth,
            imageHeight = sourceHeight,
        )

        val assessmentDetections = detections.map { detection ->
            AssessmentDetection(
                className = modelClassName(model, detection.classId),
                confidence = detection.confidence.toDouble(),
            )
        }

        val mode = when (model) {
            InferenceModel.Damage -> AssessmentMode.Damage
            InferenceModel.Waste -> AssessmentMode.Waste
        }

        val assessment = conditionAssessment.assess(
            mode = mode,
            detections = assessmentDetections,
            visibilityAdequate = visibilityAdequate,
            coverageRatio = coverage.totalCoverageRatio,
        )

        return DetectionAssessmentResult(assessment = assessment, coverage = coverage)
    }
}
