package com.wendev.canalguard.features.result

import com.wendev.canalguard.assessment.AssessmentStatus
import com.wendev.canalguard.assessment.DetectionAssessmentResult
import com.wendev.canalguard.inference.InferenceModel
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.components.SeverityLevel

/**
 * Pure mapper from the assessment engine output to the UI [AssessmentResult].
 *
 * Status, recommendation and maintenance-action strings are copied verbatim from the
 * engine; only the status-specific neutral verdicts and the severity/class-category
 * display enums are translated for [ResultScreen].
 */
object AssessmentResultMapper {

    private val DAMAGE_CATEGORY_LABELS = setOf("crack", "spalling", "unclassified_damage")
    private val WASTE_CATEGORY_LABELS = setOf("garbage", "floating_debris", "vegetation")

    fun toUiResult(
        result: DetectionAssessmentResult,
        model: InferenceModel,
        modelVersion: String,
        appVersion: String,
        schemaVersion: String = "1",
    ): AssessmentResult {
        val assessment = result.assessment
        val canonicalClasses = assessment.classCounts.keys
            .map { it.trim().lowercase() }
            .toSet()

        val categories = buildList {
            if (canonicalClasses.any { it in DAMAGE_CATEGORY_LABELS }) {
                add(DetectionCategory.Damage)
            }
            if (canonicalClasses.any { it in WASTE_CATEGORY_LABELS }) {
                add(DetectionCategory.Waste)
            }
        }

        return AssessmentResult(
            verdict = verdictFor(assessment.status, assessment.message),
            severity = severityLevelFor(assessment.severity),
            status = assessment.status.value,
            detections = assessment.totalDetections,
            coverage = result.coverage.totalCoverageRatio.toFloat(),
            recommendation = assessment.recommendation,
            action = assessment.recommendedActions
                .joinToString(", ") { it.value }
                .takeIf { it.isNotBlank() },
            categories = categories,
            mode = when (model) {
                InferenceModel.Damage -> DetectionMode.Damage
                InferenceModel.Waste -> DetectionMode.Waste
            },
            schemaVersion = schemaVersion,
            modelVersion = modelVersion,
            appVersion = appVersion,
        )
    }

    private fun verdictFor(status: AssessmentStatus, message: String): String = when (status) {
        AssessmentStatus.NO_DAMAGE_DETECTED -> "No damage detected in this photo."
        AssessmentStatus.NO_WASTE_DETECTED -> "No waste detected in this photo."
        AssessmentStatus.NO_TARGET_DEFECTS_DETECTED -> "No target defect visible in this photo."
        else -> message
    }

    private fun severityLevelFor(severity: String?): SeverityLevel? =
        when (severity?.trim()?.lowercase()) {
            "severe" -> SeverityLevel.Severe
            "moderate" -> SeverityLevel.Moderate
            "minor" -> SeverityLevel.Minor
            "inconclusive" -> SeverityLevel.Inconclusive
            else -> null
        }
}
