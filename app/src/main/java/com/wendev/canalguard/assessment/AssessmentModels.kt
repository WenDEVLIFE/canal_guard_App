package com.wendev.canalguard.assessment

/** Assessment status values; names match the Python engine strings verbatim. */
enum class AssessmentStatus {
    NOT_ASSESSED,
    INSUFFICIENT_VISIBILITY,
    NO_DAMAGE_DETECTED,
    NO_WASTE_DETECTED,
    NO_TARGET_DEFECTS_DETECTED,
    POSSIBLE_DAMAGE_DETECTED,
    POSSIBLE_WASTE_DETECTED,
    MULTIPLE_MAINTENANCE_CONCERNS,
    UNRECOGNIZED_DETECTIONS,
    DAMAGE_TYPE_UNVERIFIED;

    val value: String get() = name
}

/** Maintenance action values; names match the Python engine strings verbatim. */
enum class MaintenanceAction {
    ROUTINE_MONITORING,
    STRUCTURAL_INSPECTION,
    REPAIR_INSPECTION,
    CLEANING_ASSESSMENT,
    VEGETATION_CLEARING,
    RESCAN_REQUIRED,
    MANUAL_REVIEW;

    val value: String get() = name
}

/** Scanning mode values; [value] matches the Python mode strings verbatim. */
enum class AssessmentMode(val value: String) {
    Damage("damage"),
    Waste("waste"),
    Combined("combined"),
}

/**
 * Detection input to the rule engine. Mirrors the Python `{class_name, confidence}`
 * detection dictionary.
 */
data class AssessmentDetection(
    val className: String,
    val confidence: Double,
)

/** A detection whose normalized label mapped to a canonical maintenance category. */
data class ClassifiedDetection(
    val className: String,
    val confidence: Double,
    val normalizedClass: String,
)

/** Confidence summary over recognized detections; all null when none are recognized. */
data class ConfidenceStatistics(
    val mean: Double?,
    val min: Double?,
    val max: Double?,
)

/** Coverage-based severity classification details. */
data class SeverityDetail(
    val severity: String?,
    val reason: String? = null,
    val coverageRatio: Double,
    val lowerBound: Double,
    val upperBound: Double,
    val margin: Double,
)

/** Output of [ConditionAssessment.classifyDetections]. */
data class ClassificationResult(
    val recognized: List<ClassifiedDetection>,
    val unrecognized: List<String>,
)

/** Standardized assessment response matching the Python engine output fields. */
data class ConditionAssessmentResult(
    val assessmentVersion: String,
    val timestamp: String,
    val mode: AssessmentMode,
    val status: AssessmentStatus,
    val message: String,
    val recommendation: String,
    val recommendedActions: List<MaintenanceAction>,
    val totalDetections: Int,
    val recognizedDetections: Int,
    val unrecognizedDetections: Int,
    val classCounts: Map<String, Int>,
    val confidenceThreshold: Double,
    val confidenceStatistics: ConfidenceStatistics,
    val unrecognizedClasses: List<String>,
    val inspectionRecommended: Boolean,
    val cleaningAssessmentRecommended: Boolean,
    val disclaimer: String,
    val severity: String? = null,
    val severityDetail: SeverityDetail? = null,
)

/** Combined independent-scan report matching Python `combine_assessments` output. */
data class CombinedAssessmentResult(
    val assessmentVersion: String,
    val timestamp: String,
    val mode: AssessmentMode,
    val status: AssessmentStatus,
    val completedModes: List<AssessmentMode>,
    val incompleteModes: List<AssessmentMode>,
    val allScansCompleted: Boolean,
    val requiresRescan: Boolean,
    val requiresManualReview: Boolean,
    val damageDetected: Boolean,
    val wasteDetected: Boolean,
    val recommendedActions: List<MaintenanceAction>,
    val recommendation: String,
    val damageAssessment: ConditionAssessmentResult?,
    val wasteAssessment: ConditionAssessmentResult?,
    val disclaimer: String,
)

/** Pixel-space bounding box for coverage aggregation. */
data class CoverageBox(
    val x1: Double,
    val y1: Double,
    val x2: Double,
    val y2: Double,
)

/** Detection input for pixel-accurate coverage aggregation. */
data class CoverageDetection(
    val classId: Int,
    val className: String,
    val confidence: Double,
    val boundingBox: CoverageBox,
)

/** Per-class coverage statistics keyed by class id in [CoverageResult.perClass]. */
data class ClassCoverage(
    val classId: Int,
    val className: String,
    val coveragePixels: Int,
    val coverageRatio: Double,
    val coveragePercentage: Double,
    val boxCount: Int,
    val maxConfidence: Double,
    val meanConfidence: Double,
)

/** Pixel-accurate coverage aggregation result. */
data class CoverageResult(
    val imageWidth: Int,
    val imageHeight: Int,
    val totalCoveragePixels: Int,
    val totalCoverageRatio: Double,
    val totalCoveragePercentage: Double,
    val perClass: Map<Int, ClassCoverage>,
)
