package com.wendev.canalguard.assessment

import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

/**
 * Rule-based maintenance assessment engine ported verbatim from Python
 * `src/assessment/condition_assessment.py`.
 *
 * Status, action, message, recommendation and disclaimer strings are copied from the
 * Python engine. Confidence filtering uses `>= confidenceThreshold` (inclusive), which
 * differs from the inference decoder's strict `>` filter.
 */
class ConditionAssessment(
    val confidenceThreshold: Double = DEFAULT_CONFIDENCE_THRESHOLD,
    val damageLabels: Map<String, String> = DAMAGE_LABELS,
    val wasteLabels: Map<String, String> = WASTE_LABELS,
) {
    init {
        if (!(0.0 <= confidenceThreshold && confidenceThreshold <= 1.0)) {
            throw IllegalArgumentException("Confidence threshold must be between 0 and 1.")
        }
    }

    // ========================================================
    // LABEL NORMALIZATION
    // ========================================================

    /** Normalize dataset class names. */
    fun normalizeLabel(label: String): String =
        label.trim().lowercase().replace("-", "_").replace(" ", "_")

    // ========================================================
    // DETECTION VALIDATION
    // ========================================================

    /** Validate an individual detection; throws [IllegalArgumentException] when invalid. */
    fun validateDetection(detection: AssessmentDetection): Boolean {
        val confidence = detection.confidence
        if (!confidence.isFinite() || !(0.0 <= confidence && confidence <= 1.0)) {
            throw IllegalArgumentException(
                "Detection confidence must be a finite value between 0 and 1."
            )
        }
        if (detection.className.isBlank()) {
            throw IllegalArgumentException("Detection class name cannot be empty.")
        }
        return true
    }

    // ========================================================
    // CONFIDENCE FILTERING
    // ========================================================

    /** Retain detections meeting the confidence threshold. */
    fun filterDetections(detections: List<AssessmentDetection>): List<AssessmentDetection> {
        val filtered = ArrayList<AssessmentDetection>()
        for (detection in detections) {
            validateDetection(detection)
            if (detection.confidence >= confidenceThreshold) {
                filtered.add(detection)
            }
        }
        return filtered
    }

    // ========================================================
    // DETECTION CLASSIFICATION
    // ========================================================

    /** Group detections by recognized maintenance category. */
    fun classifyDetections(
        detections: List<AssessmentDetection>,
        mode: AssessmentMode,
    ): ClassificationResult {
        if (mode != AssessmentMode.Damage && mode != AssessmentMode.Waste) {
            throw IllegalArgumentException("Unsupported assessment mode: ${mode.value}")
        }

        val labelMapping = if (mode == AssessmentMode.Damage) damageLabels else wasteLabels
        val recognized = ArrayList<ClassifiedDetection>()
        val unrecognized = ArrayList<String>()

        for (detection in detections) {
            val label = normalizeLabel(detection.className)
            val canonicalLabel = labelMapping[label]
            if (canonicalLabel == null) {
                unrecognized.add(label)
                continue
            }
            recognized.add(
                ClassifiedDetection(
                    className = detection.className,
                    confidence = detection.confidence,
                    normalizedClass = canonicalLabel,
                )
            )
        }

        return ClassificationResult(recognized = recognized, unrecognized = unrecognized)
    }

    // ========================================================
    // CONFIDENCE STATISTICS
    // ========================================================

    /** Summarize accepted detection confidence scores. */
    fun calculateConfidenceStatistics(detections: List<ClassifiedDetection>): ConfidenceStatistics {
        if (detections.isEmpty()) {
            return ConfidenceStatistics(mean = null, min = null, max = null)
        }
        val confidences = detections.map { it.confidence }
        return ConfidenceStatistics(
            mean = confidences.sum() / confidences.size,
            min = confidences.min(),
            max = confidences.max(),
        )
    }

    // ========================================================
    // RESULT TEMPLATE
    // ========================================================

    /** Create a standardized assessment response. */
    fun createResult(
        mode: AssessmentMode,
        status: AssessmentStatus,
        message: String,
        recommendation: String,
        actions: List<MaintenanceAction>,
        detections: List<ClassifiedDetection>,
        unrecognized: List<String>? = null,
    ): ConditionAssessmentResult {
        val classCounts = LinkedHashMap<String, Int>()
        for (detection in detections) {
            classCounts[detection.normalizedClass] =
                (classCounts[detection.normalizedClass] ?: 0) + 1
        }

        val unrecognizedList = unrecognized ?: emptyList()
        val unrecognizedClasses = unrecognizedList.distinct().sorted()
        val recognizedDetectionCount = detections.size
        val unrecognizedDetectionCount = unrecognizedList.size

        return ConditionAssessmentResult(
            assessmentVersion = ASSESSMENT_VERSION,
            timestamp = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
            mode = mode,
            status = status,
            message = message,
            recommendation = recommendation,
            recommendedActions = actions,
            totalDetections = recognizedDetectionCount + unrecognizedDetectionCount,
            recognizedDetections = recognizedDetectionCount,
            unrecognizedDetections = unrecognizedDetectionCount,
            classCounts = classCounts,
            confidenceThreshold = confidenceThreshold,
            confidenceStatistics = calculateConfidenceStatistics(detections),
            unrecognizedClasses = unrecognizedClasses,
            inspectionRecommended = actions.any {
                it == MaintenanceAction.STRUCTURAL_INSPECTION ||
                    it == MaintenanceAction.REPAIR_INSPECTION ||
                    it == MaintenanceAction.MANUAL_REVIEW
            },
            cleaningAssessmentRecommended = actions.any {
                it == MaintenanceAction.CLEANING_ASSESSMENT ||
                    it == MaintenanceAction.VEGETATION_CLEARING
            },
            disclaimer = DISCLAIMER,
            severity = null,
            severityDetail = null,
        )
    }

    // ========================================================
    // EMPTY OR INCONCLUSIVE ASSESSMENT
    // ========================================================

    /** Handle cases without recognized detections. */
    fun assessEmpty(
        mode: AssessmentMode,
        unrecognized: List<String>,
    ): ConditionAssessmentResult {
        if (unrecognized.isNotEmpty()) {
            return createResult(
                mode = mode,
                status = AssessmentStatus.UNRECOGNIZED_DETECTIONS,
                message = "Unrecognized detection classes found.",
                recommendation = "Review the model class mapping and inspect the canal manually.",
                actions = listOf(MaintenanceAction.MANUAL_REVIEW),
                detections = emptyList(),
                unrecognized = unrecognized,
            )
        }

        val status = if (mode == AssessmentMode.Damage) {
            AssessmentStatus.NO_DAMAGE_DETECTED
        } else {
            AssessmentStatus.NO_WASTE_DETECTED
        }

        return createResult(
            mode = mode,
            status = status,
            message = "No recognized target defects were detected above the confidence threshold.",
            recommendation = "Continue routine visual monitoring. Undetected or hidden conditions cannot be ruled out.",
            actions = listOf(MaintenanceAction.ROUTINE_MONITORING),
            detections = emptyList(),
        )
    }

    // ========================================================
    // STRUCTURAL DAMAGE ASSESSMENT
    // ========================================================

    /** Assess visible cracks and concrete deterioration. */
    fun assessDamage(
        detections: List<AssessmentDetection>,
        visibilityAdequate: Boolean = true,
    ): ConditionAssessmentResult {
        if (!visibilityAdequate) {
            return assessVisibility(AssessmentMode.Damage)
        }

        val filtered = filterDetections(detections)
        val classification = classifyDetections(filtered, AssessmentMode.Damage)
        val recognized = classification.recognized
        val unrecognized = classification.unrecognized

        if (recognized.isEmpty()) {
            return assessEmpty(AssessmentMode.Damage, unrecognized)
        }

        val detectedClasses = recognized.map { it.normalizedClass }.toSet()
        val actions = ArrayList<MaintenanceAction>()
        val recommendations = ArrayList<String>()

        // Precedence: a verified damage type always wins over the unverified placeholder.
        val hasKnownDamageType = detectedClasses.any { it == "crack" || it == "spalling" }
        val hasUnclassifiedDamage = "unclassified_damage" in detectedClasses

        if ("crack" in detectedClasses) {
            actions.add(MaintenanceAction.STRUCTURAL_INSPECTION)
            recommendations.add("Inspect visible concrete cracks.")
        }

        if ("spalling" in detectedClasses) {
            actions.add(MaintenanceAction.REPAIR_INSPECTION)
            recommendations.add("Inspect possible concrete spalling.")
        }

        // Only route to the unverified-type path when no known type is present.
        if (hasUnclassifiedDamage && !hasKnownDamageType) {
            if (MaintenanceAction.MANUAL_REVIEW !in actions) {
                actions.add(MaintenanceAction.MANUAL_REVIEW)
            }
            recommendations.add(
                "Damage was detected, but the damage type could not be verified. " +
                    "A human should confirm which damage class is present."
            )
        }

        if (unrecognized.isNotEmpty() || actions.isEmpty()) {
            if (MaintenanceAction.MANUAL_REVIEW !in actions) {
                actions.add(MaintenanceAction.MANUAL_REVIEW)
            }
            recommendations.add("Review unrecognized or unsupported detections.")
        }

        recommendations.add("Consult a qualified infrastructure maintenance professional.")

        val status: AssessmentStatus
        val message: String
        if (hasUnclassifiedDamage && !hasKnownDamageType) {
            status = AssessmentStatus.DAMAGE_TYPE_UNVERIFIED
            message = "Damage was detected, but the damage type could not be verified."
        } else {
            status = AssessmentStatus.POSSIBLE_DAMAGE_DETECTED
            message = "Possible visible structural damage detected."
        }

        return createResult(
            mode = AssessmentMode.Damage,
            status = status,
            message = message,
            recommendation = recommendations.joinToString(" "),
            actions = actions,
            detections = recognized,
            unrecognized = unrecognized,
        )
    }

    // ========================================================
    // WASTE AND VEGETATION ASSESSMENT
    // ========================================================

    /** Assess visible waste and vegetation accumulation. */
    fun assessWaste(
        detections: List<AssessmentDetection>,
        visibilityAdequate: Boolean = true,
    ): ConditionAssessmentResult {
        if (!visibilityAdequate) {
            return assessVisibility(AssessmentMode.Waste)
        }

        val filtered = filterDetections(detections)
        val classification = classifyDetections(filtered, AssessmentMode.Waste)
        val recognized = classification.recognized
        val unrecognized = classification.unrecognized

        if (recognized.isEmpty()) {
            return assessEmpty(AssessmentMode.Waste, unrecognized)
        }

        val detectedClasses = recognized.map { it.normalizedClass }.toSet()
        val actions = ArrayList<MaintenanceAction>()
        val recommendations = ArrayList<String>()

        if ("garbage" in detectedClasses) {
            actions.add(MaintenanceAction.CLEANING_ASSESSMENT)
            recommendations.add("Inspect and assess visible waste accumulation.")
        }

        if ("floating_debris" in detectedClasses) {
            // A single "floater" class can contain both litter and water plants, so the
            // action is removal; the wording stays neutral about what the debris is.
            if (MaintenanceAction.CLEANING_ASSESSMENT !in actions) {
                actions.add(MaintenanceAction.CLEANING_ASSESSMENT)
            }
            recommendations.add("Inspect and assess floating debris accumulation.")
        }

        if ("vegetation" in detectedClasses) {
            actions.add(MaintenanceAction.VEGETATION_CLEARING)
            recommendations.add("Assess whether vegetation obstructs water flow.")
        }

        if (unrecognized.isNotEmpty() || actions.isEmpty()) {
            actions.add(MaintenanceAction.MANUAL_REVIEW)
            recommendations.add("Review unrecognized or unsupported detections.")
        }

        return createResult(
            mode = AssessmentMode.Waste,
            status = AssessmentStatus.POSSIBLE_WASTE_DETECTED,
            message = "Possible waste or vegetation detected.",
            recommendation = recommendations.joinToString(" "),
            actions = actions,
            detections = recognized,
            unrecognized = unrecognized,
        )
    }

    // ========================================================
    // VISIBILITY ASSESSMENT
    // ========================================================

    /** Handle insufficient visual inspection conditions. */
    fun assessVisibility(mode: AssessmentMode): ConditionAssessmentResult =
        createResult(
            mode = mode,
            status = AssessmentStatus.INSUFFICIENT_VISIBILITY,
            message = "The available visual information is insufficient for assessment.",
            recommendation = "Rescan the visible canal surfaces from a safe position when conditions improve.",
            actions = listOf(MaintenanceAction.RESCAN_REQUIRED),
            detections = emptyList(),
        )

    // ========================================================
    // INDEPENDENT SCANNING MODE
    // ========================================================

    /**
     * Execute the assessment for the selected scanning mode.
     *
     * [coverageRatio] is optional and additive only. When valid, the result gains a
     * `severity` label and [SeverityDetail]; malformed coverage input is treated as absent
     * and never raises. A frame with no detections has no severity.
     */
    fun assess(
        mode: AssessmentMode,
        detections: List<AssessmentDetection>,
        visibilityAdequate: Boolean = true,
        coverageRatio: Double? = null,
    ): ConditionAssessmentResult {
        val result = when (mode) {
            AssessmentMode.Damage -> assessDamage(detections, visibilityAdequate)
            AssessmentMode.Waste -> assessWaste(detections, visibilityAdequate)
            else -> throw IllegalArgumentException("Unsupported assessment mode: ${mode.value}")
        }

        var severityDetail: SeverityDetail? = null
        if (coverageRatio != null) {
            severityDetail = try {
                SeverityClassifier.classifySeverity(coverageRatio)
            } catch (error: IllegalArgumentException) {
                null
            }
        }

        // The detection list is the authority on whether anything was found.
        if (result.totalDetections == 0) {
            severityDetail = null
        }

        return result.copy(
            severity = severityDetail?.severity,
            severityDetail = severityDetail,
        )
    }

    // ========================================================
    // COMBINED INSPECTION REPORT
    // ========================================================

    /** Combine previously completed independent scans. */
    fun combineAssessments(
        damageResult: ConditionAssessmentResult? = null,
        wasteResult: ConditionAssessmentResult? = null,
    ): CombinedAssessmentResult {
        val results = linkedMapOf(
            AssessmentMode.Damage to damageResult,
            AssessmentMode.Waste to wasteResult,
        )

        val completedModes = ArrayList<AssessmentMode>()
        val incompleteModes = ArrayList<AssessmentMode>()
        val actions = ArrayList<MaintenanceAction>()
        val recommendations = ArrayList<String>()

        for ((mode, result) in results) {
            if (result == null) {
                incompleteModes.add(mode)
                continue
            }

            if (result.mode != mode) {
                throw IllegalArgumentException("Invalid assessment for ${mode.value} mode.")
            }

            completedModes.add(mode)
            actions.addAll(result.recommendedActions)
            recommendations.add(result.recommendation)
        }

        val distinctActions = actions.distinct()

        val damageVerified = damageResult != null &&
            damageResult.status == AssessmentStatus.POSSIBLE_DAMAGE_DETECTED
        val damageUnverified = damageResult != null &&
            damageResult.status == AssessmentStatus.DAMAGE_TYPE_UNVERIFIED
        // An unverified damage type is still damage; never degrade it to UNRECOGNIZED.
        val damageDetected = damageVerified || damageUnverified
        val wasteDetected = wasteResult != null &&
            wasteResult.status == AssessmentStatus.POSSIBLE_WASTE_DETECTED

        val requiresRescan = MaintenanceAction.RESCAN_REQUIRED in distinctActions
        val requiresManualReview = MaintenanceAction.MANUAL_REVIEW in distinctActions

        val status = when {
            damageDetected && wasteDetected -> AssessmentStatus.MULTIPLE_MAINTENANCE_CONCERNS
            damageVerified -> AssessmentStatus.POSSIBLE_DAMAGE_DETECTED
            damageUnverified -> AssessmentStatus.DAMAGE_TYPE_UNVERIFIED
            wasteDetected -> AssessmentStatus.POSSIBLE_WASTE_DETECTED
            requiresRescan -> AssessmentStatus.INSUFFICIENT_VISIBILITY
            requiresManualReview -> AssessmentStatus.UNRECOGNIZED_DETECTIONS
            incompleteModes.isNotEmpty() -> AssessmentStatus.NOT_ASSESSED
            else -> AssessmentStatus.NO_TARGET_DEFECTS_DETECTED
        }

        // Routine monitoring must not override other maintenance recommendations.
        val finalActions = if (distinctActions.size > 1 &&
            MaintenanceAction.ROUTINE_MONITORING in distinctActions
        ) {
            distinctActions.filter { it != MaintenanceAction.ROUTINE_MONITORING }
        } else {
            distinctActions
        }

        if (incompleteModes.isNotEmpty()) {
            recommendations.add(
                "Pending scanning modes: " +
                    incompleteModes.joinToString(", ") { it.value } +
                    "."
            )
        }

        val recommendation = recommendations.joinToString(" ")
            .ifEmpty { "Perform an inspection first." }

        return CombinedAssessmentResult(
            assessmentVersion = ASSESSMENT_VERSION,
            timestamp = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
            mode = AssessmentMode.Combined,
            status = status,
            completedModes = completedModes,
            incompleteModes = incompleteModes,
            allScansCompleted = incompleteModes.isEmpty(),
            requiresRescan = requiresRescan,
            requiresManualReview = requiresManualReview,
            damageDetected = damageDetected,
            wasteDetected = wasteDetected,
            recommendedActions = finalActions,
            recommendation = recommendation,
            damageAssessment = damageResult,
            wasteAssessment = wasteResult,
            disclaimer = DISCLAIMER,
        )
    }

    companion object {
        const val DEFAULT_CONFIDENCE_THRESHOLD = 0.25
        const val ASSESSMENT_VERSION = "1.0.0"
        const val DISCLAIMER =
            "This assessment is based on visible AI detections only. " +
                "It does not certify structural safety or determine " +
                "the actual severity of damage or drainage obstruction."

        val DAMAGE_LABELS: Map<String, String> = linkedMapOf(
            "crack" to "crack",
            "cracks" to "crack",
            "concrete_crack" to "crack",
            "spalling" to "spalling",
            "spall" to "spalling",
            "concrete_spalling" to "spalling",
            // DamSegment ships integer class IDs only; figure-corroborated mapping.
            "damage_0" to "crack",
            "damage_1" to "spalling",
            // Kept so a future model can declare damage of unknown type directly.
            "unclassified_damage" to "unclassified_damage",
        )

        val WASTE_LABELS: Map<String, String> = linkedMapOf(
            "garbage" to "garbage",
            "trash" to "garbage",
            "waste" to "garbage",
            "floating_waste" to "garbage",
            "floating_garbage" to "garbage",
            "vegetation" to "vegetation",
            "aquatic_vegetation" to "vegetation",
            // IWHR_AI_Lable_Floater_V1 annotates a single class, "floater".
            "floater" to "floating_debris",
            "floating_debris" to "floating_debris",
        )
    }
}
