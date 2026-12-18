package com.wendev.canalguard.assessment

import com.wendev.canalguard.inference.Detection
import com.wendev.canalguard.inference.InferenceModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionAssessmentTest {

    private val delta = 1e-9
    private val floatDelta = 1e-6

    private fun detection(
        cx: Float,
        cy: Float,
        width: Float,
        height: Float,
        confidence: Float,
        classId: Int,
    ) = Detection(
        cx = cx,
        cy = cy,
        width = width,
        height = height,
        confidence = confidence,
        classId = classId,
    )

    @Test
    fun modelClassName_mapsModelClassIds() {
        assertEquals("damage_0", DetectionAssessment.modelClassName(InferenceModel.Damage, 0))
        assertEquals("damage_1", DetectionAssessment.modelClassName(InferenceModel.Damage, 1))
        assertEquals("damage_2", DetectionAssessment.modelClassName(InferenceModel.Damage, 2))
        assertEquals("floater", DetectionAssessment.modelClassName(InferenceModel.Waste, 0))
        assertEquals("waste_1", DetectionAssessment.modelClassName(InferenceModel.Waste, 1))
        assertEquals("waste_7", DetectionAssessment.modelClassName(InferenceModel.Waste, 7))
    }

    @Test
    fun damageClassId0_producesCrackAssessmentAndMinorSeverity() {
        val result = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = listOf(
                detection(cx = 100f, cy = 100f, width = 100f, height = 100f, confidence = 0.9f, classId = 0)
            ),
            sourceWidth = 1000,
            sourceHeight = 1000,
        )

        val coverage = result.coverage
        assertEquals(1000, coverage.imageWidth)
        assertEquals(1000, coverage.imageHeight)
        assertEquals(10000, coverage.totalCoveragePixels)
        assertEquals(0.01, coverage.totalCoverageRatio, delta)
        assertEquals(1.0, coverage.totalCoveragePercentage, delta)
        assertEquals(listOf(0), coverage.perClass.keys.toList())

        val entry = coverage.perClass.getValue(0)
        assertEquals(0, entry.classId)
        assertEquals("damage_0", entry.className)
        assertEquals(10000, entry.coveragePixels)
        assertEquals(0.01, entry.coverageRatio, delta)
        assertEquals(1.0, entry.coveragePercentage, delta)
        assertEquals(1, entry.boxCount)
        assertEquals(0.9, entry.maxConfidence, floatDelta)
        assertEquals(0.9, entry.meanConfidence, floatDelta)

        val assessment = result.assessment
        assertEquals(AssessmentMode.Damage, assessment.mode)
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, assessment.status)
        assertEquals("Possible visible structural damage detected.", assessment.message)
        assertEquals(mapOf("crack" to 1), assessment.classCounts)
        assertEquals(1, assessment.totalDetections)
        assertEquals(1, assessment.recognizedDetections)
        assertEquals(0, assessment.unrecognizedDetections)
        assertEquals(listOf(MaintenanceAction.STRUCTURAL_INSPECTION), assessment.recommendedActions)
        assertEquals(
            "Inspect visible concrete cracks. Consult a qualified infrastructure maintenance professional.",
            assessment.recommendation,
        )
        assertTrue(assessment.inspectionRecommended)
        assertFalse(assessment.cleaningAssessmentRecommended)
        assertEquals("minor", assessment.severity)

        val detail = assessment.severityDetail
        assertNotNull(detail)
        detail!!
        assertEquals("minor", detail.severity)
        assertNull(detail.reason)
        assertEquals(0.01, detail.coverageRatio, delta)
        assertEquals(0.0, detail.lowerBound, delta)
        assertEquals(0.08, detail.upperBound, delta)
        assertEquals(0.07, detail.margin, delta)
    }

    @Test
    fun damageClassId1_producesSpallingAssessment() {
        val result = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = listOf(
                detection(cx = 150f, cy = 150f, width = 100f, height = 100f, confidence = 0.85f, classId = 1)
            ),
            sourceWidth = 1000,
            sourceHeight = 1000,
        )

        assertEquals("damage_1", result.coverage.perClass.getValue(1).className)
        assertEquals(10000, result.coverage.totalCoveragePixels)
        assertEquals(0.01, result.coverage.totalCoverageRatio, delta)

        val assessment = result.assessment
        assertEquals(AssessmentMode.Damage, assessment.mode)
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, assessment.status)
        assertEquals(mapOf("spalling" to 1), assessment.classCounts)
        assertEquals(listOf(MaintenanceAction.REPAIR_INSPECTION), assessment.recommendedActions)
        assertEquals(
            "Inspect possible concrete spalling. Consult a qualified infrastructure maintenance professional.",
            assessment.recommendation,
        )
        assertTrue(assessment.inspectionRecommended)
        assertEquals("minor", assessment.severity)
    }

    @Test
    fun wasteClassId0_producesFloatingDebrisAssessment() {
        val result = DetectionAssessment.assess(
            model = InferenceModel.Waste,
            detections = listOf(
                detection(cx = 100f, cy = 100f, width = 100f, height = 100f, confidence = 0.9f, classId = 0)
            ),
            sourceWidth = 1000,
            sourceHeight = 1000,
        )

        val entry = result.coverage.perClass.getValue(0)
        assertEquals("floater", entry.className)
        assertEquals(10000, entry.coveragePixels)
        assertEquals(0.01, result.coverage.totalCoverageRatio, delta)

        val assessment = result.assessment
        assertEquals(AssessmentMode.Waste, assessment.mode)
        assertEquals(AssessmentStatus.POSSIBLE_WASTE_DETECTED, assessment.status)
        assertEquals("Possible waste or vegetation detected.", assessment.message)
        assertEquals(mapOf("floating_debris" to 1), assessment.classCounts)
        assertEquals(listOf(MaintenanceAction.CLEANING_ASSESSMENT), assessment.recommendedActions)
        assertEquals(
            "Inspect and assess floating debris accumulation.",
            assessment.recommendation,
        )
        assertFalse("garbage" in assessment.recommendation.lowercase())
        assertTrue(assessment.cleaningAssessmentRecommended)
        assertFalse(assessment.inspectionRecommended)
        assertEquals("minor", assessment.severity)
        assertNotNull(assessment.severityDetail)
    }

    @Test
    fun emptyDetections_produceNoDamageOrWasteWithZeroCoverage() {
        val damageResult = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = emptyList(),
            sourceWidth = 1000,
            sourceHeight = 1000,
        )

        assertEquals(0, damageResult.coverage.totalCoveragePixels)
        assertEquals(0.0, damageResult.coverage.totalCoverageRatio, delta)
        assertEquals(0.0, damageResult.coverage.totalCoveragePercentage, delta)
        assertTrue(damageResult.coverage.perClass.isEmpty())
        assertEquals(AssessmentStatus.NO_DAMAGE_DETECTED, damageResult.assessment.status)
        assertNull(damageResult.assessment.severity)
        assertNull(damageResult.assessment.severityDetail)
        assertEquals(0, damageResult.assessment.totalDetections)
        assertEquals(
            listOf(MaintenanceAction.ROUTINE_MONITORING),
            damageResult.assessment.recommendedActions,
        )
        assertEquals(
            "Continue routine visual monitoring. Undetected or hidden conditions cannot be ruled out.",
            damageResult.assessment.recommendation,
        )

        val wasteResult = DetectionAssessment.assess(
            model = InferenceModel.Waste,
            detections = emptyList(),
            sourceWidth = 1000,
            sourceHeight = 1000,
        )

        assertEquals(0, wasteResult.coverage.totalCoveragePixels)
        assertEquals(0.0, wasteResult.coverage.totalCoverageRatio, delta)
        assertTrue(wasteResult.coverage.perClass.isEmpty())
        assertEquals(AssessmentStatus.NO_WASTE_DETECTED, wasteResult.assessment.status)
        assertNull(wasteResult.assessment.severity)
        assertNull(wasteResult.assessment.severityDetail)
        assertEquals(0, wasteResult.assessment.totalDetections)
        assertEquals(
            listOf(MaintenanceAction.ROUTINE_MONITORING),
            wasteResult.assessment.recommendedActions,
        )
    }

    @Test
    fun unknownClassIds_fallThroughAsUnrecognizedDetections() {
        val damageResult = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = listOf(
                detection(cx = 100f, cy = 100f, width = 100f, height = 100f, confidence = 0.9f, classId = 2)
            ),
            sourceWidth = 1000,
            sourceHeight = 1000,
        )

        assertEquals("damage_2", damageResult.coverage.perClass.getValue(2).className)
        assertEquals(AssessmentStatus.UNRECOGNIZED_DETECTIONS, damageResult.assessment.status)
        assertEquals(
            listOf(MaintenanceAction.MANUAL_REVIEW),
            damageResult.assessment.recommendedActions,
        )
        assertEquals(listOf("damage_2"), damageResult.assessment.unrecognizedClasses)
        assertEquals(1, damageResult.assessment.totalDetections)
        assertEquals(0, damageResult.assessment.recognizedDetections)
        assertEquals(1, damageResult.assessment.unrecognizedDetections)
        assertTrue(damageResult.assessment.classCounts.isEmpty())
        assertTrue(damageResult.assessment.inspectionRecommended)

        val wasteResult = DetectionAssessment.assess(
            model = InferenceModel.Waste,
            detections = listOf(
                detection(cx = 100f, cy = 100f, width = 100f, height = 100f, confidence = 0.9f, classId = 1)
            ),
            sourceWidth = 1000,
            sourceHeight = 1000,
        )

        assertEquals("waste_1", wasteResult.coverage.perClass.getValue(1).className)
        assertEquals(AssessmentStatus.UNRECOGNIZED_DETECTIONS, wasteResult.assessment.status)
        assertEquals(
            listOf(MaintenanceAction.MANUAL_REVIEW),
            wasteResult.assessment.recommendedActions,
        )
        assertEquals(listOf("waste_1"), wasteResult.assessment.unrecognizedClasses)
    }

    @Test
    fun insufficientVisibility_returnsRescanAssessment() {
        val damageResult = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = listOf(
                detection(cx = 100f, cy = 100f, width = 100f, height = 100f, confidence = 0.9f, classId = 0)
            ),
            sourceWidth = 1000,
            sourceHeight = 1000,
            visibilityAdequate = false,
        )

        assertEquals(AssessmentStatus.INSUFFICIENT_VISIBILITY, damageResult.assessment.status)
        assertEquals(
            "The available visual information is insufficient for assessment.",
            damageResult.assessment.message,
        )
        assertEquals(
            "Rescan the visible canal surfaces from a safe position when conditions improve.",
            damageResult.assessment.recommendation,
        )
        assertEquals(
            listOf(MaintenanceAction.RESCAN_REQUIRED),
            damageResult.assessment.recommendedActions,
        )
        assertEquals(0, damageResult.assessment.totalDetections)
        assertNull(damageResult.assessment.severity)
        assertNull(damageResult.assessment.severityDetail)
        // Coverage still reflects the boxes that were supplied.
        assertEquals(10000, damageResult.coverage.totalCoveragePixels)
        assertEquals(0.01, damageResult.coverage.totalCoverageRatio, delta)

        val wasteResult = DetectionAssessment.assess(
            model = InferenceModel.Waste,
            detections = listOf(
                detection(cx = 100f, cy = 100f, width = 100f, height = 100f, confidence = 0.9f, classId = 0)
            ),
            sourceWidth = 1000,
            sourceHeight = 1000,
            visibilityAdequate = false,
        )

        assertEquals(AssessmentStatus.INSUFFICIENT_VISIBILITY, wasteResult.assessment.status)
        assertEquals(
            listOf(MaintenanceAction.RESCAN_REQUIRED),
            wasteResult.assessment.recommendedActions,
        )
        assertEquals(0, wasteResult.assessment.totalDetections)
        assertNull(wasteResult.assessment.severity)
        assertNull(wasteResult.assessment.severityDetail)
    }

    @Test
    fun overlappingDetections_unionCoverageAndInconclusiveSeverity() {
        val result = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = listOf(
                detection(cx = 25f, cy = 25f, width = 50f, height = 50f, confidence = 0.9f, classId = 0),
                detection(cx = 50f, cy = 50f, width = 50f, height = 50f, confidence = 0.6f, classId = 0),
            ),
            sourceWidth = 100,
            sourceHeight = 100,
        )

        // 2500 + 2500 - 625 = 4375 pixels on a 10000 pixel frame.
        val entry = result.coverage.perClass.getValue(0)
        assertEquals(4375, entry.coveragePixels)
        assertEquals(0.4375, entry.coverageRatio, delta)
        assertEquals(43.75, entry.coveragePercentage, delta)
        assertEquals(2, entry.boxCount)
        assertEquals(0.9, entry.maxConfidence, floatDelta)
        assertEquals(0.75, entry.meanConfidence, floatDelta)
        assertEquals(4375, result.coverage.totalCoveragePixels)
        assertEquals(0.4375, result.coverage.totalCoverageRatio, delta)
        assertEquals(43.75, result.coverage.totalCoveragePercentage, delta)

        val assessment = result.assessment
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, assessment.status)
        assertEquals(mapOf("crack" to 2), assessment.classCounts)
        assertEquals(2, assessment.totalDetections)
        assertEquals(2, assessment.recognizedDetections)
        assertNotNull(assessment.confidenceStatistics.mean)
        assertEquals(0.75, assessment.confidenceStatistics.mean!!, floatDelta)
        assertEquals(0.6, assessment.confidenceStatistics.min!!, floatDelta)
        assertEquals(0.9, assessment.confidenceStatistics.max!!, floatDelta)

        // 0.4375 +/- 0.07 = [0.3675 moderate, 0.5075 severe] -> inconclusive.
        assertEquals("inconclusive", assessment.severity)
        val detail = assessment.severityDetail
        assertNotNull(detail)
        detail!!
        assertEquals("inconclusive", detail.severity)
        assertEquals(0.3675, detail.lowerBound, delta)
        assertEquals(0.5075, detail.upperBound, delta)
        assertEquals(0.07, detail.margin, delta)
    }

    @Test
    fun customThreshold_refiltersDetectionsAndClearsSeverityWhenEmpty() {
        val strictEngine = ConditionAssessment(confidenceThreshold = 0.95)
        val result = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = listOf(
                detection(cx = 100f, cy = 100f, width = 100f, height = 100f, confidence = 0.9f, classId = 0)
            ),
            sourceWidth = 1000,
            sourceHeight = 1000,
            conditionAssessment = strictEngine,
        )

        assertEquals(0.01, result.coverage.totalCoverageRatio, delta)
        assertEquals(0, result.assessment.totalDetections)
        assertEquals(AssessmentStatus.NO_DAMAGE_DETECTED, result.assessment.status)
        assertNull(result.assessment.severity)
        assertNull(result.assessment.severityDetail)
        assertEquals(
            listOf(MaintenanceAction.ROUTINE_MONITORING),
            result.assessment.recommendedActions,
        )
    }

    @Test
    fun engineIncludesDetectionAtExactThreshold() {
        val result = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = listOf(
                detection(cx = 100f, cy = 100f, width = 100f, height = 100f, confidence = 0.25f, classId = 0)
            ),
            sourceWidth = 1000,
            sourceHeight = 1000,
        )

        assertEquals(1, result.assessment.totalDetections)
        assertEquals(1, result.assessment.recognizedDetections)
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, result.assessment.status)
        assertEquals(mapOf("crack" to 1), result.assessment.classCounts)
        assertEquals("minor", result.assessment.severity)
    }
}
