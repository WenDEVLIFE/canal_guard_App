package com.wendev.canalguard.assessment

import com.wendev.canalguard.inference.Detection
import com.wendev.canalguard.inference.InferenceModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class DetectionAssessmentGuardTest {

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

    private fun assertNonTarget(
        model: InferenceModel,
        classId: Int,
        expectedClasses: List<String>,
    ) {
        try {
            DetectionAssessment.assess(
                model = model,
                detections = listOf(
                    detection(cx = 64f, cy = 36f, width = 20f, height = 16f, confidence = 0.9f, classId = classId),
                ),
                sourceWidth = 128,
                sourceHeight = 72,
            )
            fail("Expected NonTargetSubjectException for $model classId=$classId")
        } catch (error: NonTargetSubjectException) {
            assertEquals(expectedClasses, error.blockedClasses)
        }
    }

    @Test
    fun damageOnlyBlockedClass_throwsNonTargetSubjectException() {
        assertNonTarget(InferenceModel.Damage, classId = 2, expectedClasses = listOf("damage_2"))
    }

    @Test
    fun wasteOnlyBlockedClass_throwsNonTargetSubjectException() {
        assertNonTarget(InferenceModel.Waste, classId = 1, expectedClasses = listOf("waste_1"))
    }

    @Test
    fun mixedDamage_assessesAllowedDetectionsOnly() {
        val allowedBox = detection(
            cx = 32f, cy = 24f, width = 20f, height = 16f, confidence = 0.9f, classId = 0,
        )
        val blockedBox = detection(
            cx = 64f, cy = 36f, width = 120f, height = 70f, confidence = 0.95f, classId = 2,
        )

        val result = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = listOf(allowedBox, blockedBox),
            sourceWidth = 128,
            sourceHeight = 72,
        )

        assertEquals(1, result.blockedDetections)
        assertEquals(listOf("damage_2"), result.blockedClasses)
        // Only the allowed 20x16 box (320 px) counts; the huge blocked box is excluded.
        assertEquals(320, result.coverage.totalCoveragePixels)
        assertEquals(320.0 / (128.0 * 72.0), result.coverage.totalCoverageRatio, 1e-9)
        assertEquals(setOf(0), result.coverage.perClass.keys)
        assertEquals("damage_0", result.coverage.perClass.getValue(0).className)
        assertEquals(1, result.coverage.perClass.getValue(0).boxCount)

        val assessment = result.assessment
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, assessment.status)
        assertEquals(mapOf("crack" to 1), assessment.classCounts)
        assertEquals(1, assessment.totalDetections)
        assertEquals(0, assessment.unrecognizedDetections)
        assertTrue(assessment.unrecognizedClasses.isEmpty())
        assertEquals("minor", assessment.severity)
        assertEquals(
            listOf(MaintenanceAction.STRUCTURAL_INSPECTION),
            assessment.recommendedActions,
        )
    }

    @Test
    fun mixedWaste_assessesAllowedDetectionsOnly() {
        val allowedBox = detection(
            cx = 32f, cy = 24f, width = 20f, height = 16f, confidence = 0.9f, classId = 0,
        )
        val blockedBox = detection(
            cx = 64f, cy = 36f, width = 120f, height = 70f, confidence = 0.95f, classId = 1,
        )

        val result = DetectionAssessment.assess(
            model = InferenceModel.Waste,
            detections = listOf(allowedBox, blockedBox),
            sourceWidth = 128,
            sourceHeight = 72,
        )

        assertEquals(1, result.blockedDetections)
        assertEquals(listOf("waste_1"), result.blockedClasses)
        assertEquals(320, result.coverage.totalCoveragePixels)
        assertEquals(320.0 / (128.0 * 72.0), result.coverage.totalCoverageRatio, 1e-9)
        assertEquals(setOf(0), result.coverage.perClass.keys)
        assertEquals("floater", result.coverage.perClass.getValue(0).className)

        val assessment = result.assessment
        assertEquals(AssessmentStatus.POSSIBLE_WASTE_DETECTED, assessment.status)
        assertEquals(mapOf("floating_debris" to 1), assessment.classCounts)
        assertEquals(1, assessment.totalDetections)
        assertEquals(0, assessment.unrecognizedDetections)
        assertEquals("minor", assessment.severity)
        assertEquals(
            listOf(MaintenanceAction.CLEANING_ASSESSMENT),
            assessment.recommendedActions,
        )
    }

    @Test
    fun emptyDetections_produceNormalNoTargetAssessment() {
        val damageResult = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = emptyList(),
            sourceWidth = 128,
            sourceHeight = 72,
        )
        assertEquals(AssessmentStatus.NO_DAMAGE_DETECTED, damageResult.assessment.status)
        assertEquals(0, damageResult.blockedDetections)
        assertTrue(damageResult.blockedClasses.isEmpty())
        assertEquals(0, damageResult.coverage.totalCoveragePixels)

        val wasteResult = DetectionAssessment.assess(
            model = InferenceModel.Waste,
            detections = emptyList(),
            sourceWidth = 128,
            sourceHeight = 72,
        )
        assertEquals(AssessmentStatus.NO_WASTE_DETECTED, wasteResult.assessment.status)
        assertEquals(0, wasteResult.blockedDetections)
        assertTrue(wasteResult.blockedClasses.isEmpty())
        assertEquals(0, wasteResult.coverage.totalCoveragePixels)
    }

    @Test
    fun allowedDamageSpalling_doesNotThrowOrReportBlocked() {
        val result = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = listOf(
                detection(cx = 64f, cy = 36f, width = 20f, height = 16f, confidence = 0.85f, classId = 1),
            ),
            sourceWidth = 128,
            sourceHeight = 72,
        )

        assertEquals(0, result.blockedDetections)
        assertTrue(result.blockedClasses.isEmpty())
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, result.assessment.status)
        assertEquals(mapOf("spalling" to 1), result.assessment.classCounts)
        assertEquals(320, result.coverage.totalCoveragePixels)
    }
}
