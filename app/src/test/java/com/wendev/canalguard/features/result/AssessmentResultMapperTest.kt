package com.wendev.canalguard.features.result

import com.wendev.canalguard.assessment.AssessmentStatus
import com.wendev.canalguard.assessment.DetectionAssessment
import com.wendev.canalguard.assessment.DetectionAssessmentResult
import com.wendev.canalguard.assessment.MaintenanceAction
import com.wendev.canalguard.inference.Detection
import com.wendev.canalguard.inference.InferenceModel
import com.wendev.canalguard.inference.ModelAssets
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.components.SeverityLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AssessmentResultMapperTest {

    private val sourceWidth = 128
    private val sourceHeight = 72
    private val expectedCoverage = (320.0 / (sourceWidth * sourceHeight)).toFloat()

    private fun detection(
        cx: Float = 64f,
        cy: Float = 36f,
        width: Float = 20f,
        height: Float = 16f,
        confidence: Float = 0.9f,
        classId: Int = 0,
    ) = Detection(
        cx = cx,
        cy = cy,
        width = width,
        height = height,
        confidence = confidence,
        classId = classId,
    )

    private fun damageResult(
        detections: List<Detection> = listOf(detection()),
    ): DetectionAssessmentResult = DetectionAssessment.assess(
        model = InferenceModel.Damage,
        detections = detections,
        sourceWidth = sourceWidth,
        sourceHeight = sourceHeight,
    )

    private fun wasteResult(
        detections: List<Detection> = listOf(detection(confidence = 0.92f, classId = 0)),
    ): DetectionAssessmentResult = DetectionAssessment.assess(
        model = InferenceModel.Waste,
        detections = detections,
        sourceWidth = sourceWidth,
        sourceHeight = sourceHeight,
    )

    private fun toUi(
        result: DetectionAssessmentResult,
        model: InferenceModel = InferenceModel.Damage,
        modelVersion: String = ModelAssets.assetPath(model),
        appVersion: String = "1.0",
        schemaVersion: String = "1",
    ): AssessmentResult = AssessmentResultMapper.toUiResult(
        result = result,
        model = model,
        modelVersion = modelVersion,
        appVersion = appVersion,
        schemaVersion = schemaVersion,
    )

    @Test
    fun damageDetection_mapsToPopulatedUiResult() {
        val uiResult = toUi(damageResult())

        assertEquals("Possible visible structural damage detected.", uiResult.verdict)
        assertEquals(SeverityLevel.Minor, uiResult.severity)
        assertEquals("POSSIBLE_DAMAGE_DETECTED", uiResult.status)
        assertEquals(1, uiResult.detections)
        assertEquals(expectedCoverage, uiResult.coverage!!, 1e-6f)
        assertEquals(
            "Inspect visible concrete cracks. Consult a qualified infrastructure maintenance professional.",
            uiResult.recommendation,
        )
        assertEquals("STRUCTURAL_INSPECTION", uiResult.action)
        assertEquals(listOf(DetectionCategory.Damage), uiResult.categories)
        assertEquals(DetectionMode.Damage, uiResult.mode)
        assertEquals("1", uiResult.schemaVersion)
        assertEquals(ModelAssets.DAMAGE_DYNAMIC_INT8, uiResult.modelVersion)
        assertEquals("1.0", uiResult.appVersion)
    }

    @Test
    fun wasteDetection_mapsToPopulatedUiResult() {
        val uiResult = toUi(wasteResult(), model = InferenceModel.Waste)

        assertEquals("Possible waste or vegetation detected.", uiResult.verdict)
        assertEquals(SeverityLevel.Minor, uiResult.severity)
        assertEquals("POSSIBLE_WASTE_DETECTED", uiResult.status)
        assertEquals(1, uiResult.detections)
        assertEquals(expectedCoverage, uiResult.coverage!!, 1e-6f)
        assertEquals("Inspect and assess floating debris accumulation.", uiResult.recommendation)
        assertEquals("CLEANING_ASSESSMENT", uiResult.action)
        assertEquals(listOf(DetectionCategory.Waste), uiResult.categories)
        assertEquals(DetectionMode.Waste, uiResult.mode)
        assertEquals(ModelAssets.WASTE_DYNAMIC_INT8, uiResult.modelVersion)
    }

    @Test
    fun noDamageDetection_mapsNeutralVerdictAndRoutineMonitoring() {
        val uiResult = toUi(damageResult(detections = emptyList()))

        assertEquals("No damage detected in this photo.", uiResult.verdict)
        assertNull(uiResult.severity)
        assertEquals("NO_DAMAGE_DETECTED", uiResult.status)
        assertEquals(0, uiResult.detections)
        assertEquals(0f, uiResult.coverage!!, 0f)
        assertEquals(
            "Continue routine visual monitoring. Undetected or hidden conditions cannot be ruled out.",
            uiResult.recommendation,
        )
        assertEquals("ROUTINE_MONITORING", uiResult.action)
        assertEquals(emptyList<DetectionCategory>(), uiResult.categories)
        assertEquals(DetectionMode.Damage, uiResult.mode)
    }

    @Test
    fun noWasteDetection_mapsNeutralWasteVerdict() {
        val uiResult = toUi(
            wasteResult(detections = emptyList()),
            model = InferenceModel.Waste,
        )

        assertEquals("No waste detected in this photo.", uiResult.verdict)
        assertEquals("NO_WASTE_DETECTED", uiResult.status)
        assertNull(uiResult.severity)
        assertEquals(0, uiResult.detections)
        assertEquals(0f, uiResult.coverage!!, 0f)
        assertEquals("ROUTINE_MONITORING", uiResult.action)
        assertEquals(emptyList<DetectionCategory>(), uiResult.categories)
        assertEquals(DetectionMode.Waste, uiResult.mode)
    }

    @Test
    fun noTargetDefectsStatus_mapsToNeutralVerdict() {
        val base = damageResult()
        val result = base.copy(
            assessment = base.assessment.copy(
                status = AssessmentStatus.NO_TARGET_DEFECTS_DETECTED,
                message = "Engine fallback message.",
            ),
        )

        val uiResult = toUi(result)

        assertEquals("No target defect visible in this photo.", uiResult.verdict)
        assertEquals("NO_TARGET_DEFECTS_DETECTED", uiResult.status)
    }

    @Test
    fun severityStrings_mapToSeverityLevels() {
        val base = damageResult()

        fun mappedSeverity(severity: String?): SeverityLevel? = toUi(
            base.copy(assessment = base.assessment.copy(severity = severity)),
        ).severity

        assertEquals(SeverityLevel.Minor, mappedSeverity("minor"))
        assertEquals(SeverityLevel.Moderate, mappedSeverity("moderate"))
        assertEquals(SeverityLevel.Severe, mappedSeverity("severe"))
        assertEquals(SeverityLevel.Inconclusive, mappedSeverity("inconclusive"))
        assertEquals(SeverityLevel.Moderate, mappedSeverity("Moderate"))
        assertNull(mappedSeverity("unknown"))
        assertNull(mappedSeverity(null))
    }

    @Test
    fun recommendationAndActions_arePreservedVerbatim() {
        val base = damageResult()
        val result = base.copy(
            assessment = base.assessment.copy(
                recommendation = "Engine recommendation text, verbatim.",
                recommendedActions = listOf(
                    MaintenanceAction.STRUCTURAL_INSPECTION,
                    MaintenanceAction.MANUAL_REVIEW,
                ),
            ),
        )

        val uiResult = toUi(result)

        assertEquals("Engine recommendation text, verbatim.", uiResult.recommendation)
        assertEquals("STRUCTURAL_INSPECTION, MANUAL_REVIEW", uiResult.action)

        val noActions = toUi(
            base.copy(assessment = base.assessment.copy(recommendedActions = emptyList())),
        )
        assertNull(noActions.action)
    }

    @Test
    fun categories_areDerivedFromClassCountsInDamageThenWasteOrder() {
        val base = damageResult()

        fun categoriesFor(classCounts: Map<String, Int>): List<DetectionCategory> = toUi(
            base.copy(assessment = base.assessment.copy(classCounts = classCounts)),
        ).categories

        assertEquals(
            listOf(DetectionCategory.Damage, DetectionCategory.Waste),
            categoriesFor(
                linkedMapOf(
                    "vegetation" to 1,
                    "crack" to 2,
                    "spalling" to 1,
                    "floating_debris" to 1,
                ),
            ),
        )
        assertEquals(
            listOf(DetectionCategory.Damage),
            categoriesFor(
                linkedMapOf(
                    "crack" to 1,
                    "spalling" to 1,
                    "unclassified_damage" to 1,
                ),
            ),
        )
        assertEquals(
            listOf(DetectionCategory.Waste),
            categoriesFor(
                linkedMapOf(
                    "garbage" to 1,
                    "floating_debris" to 1,
                    "vegetation" to 1,
                ),
            ),
        )
        assertEquals(emptyList<DetectionCategory>(), categoriesFor(emptyMap()))
    }

    @Test
    fun versionParameters_arePropagated() {
        val uiResult = toUi(
            damageResult(),
            model = InferenceModel.Damage,
            modelVersion = "damage_dynamic_int8.tflite",
            appVersion = "2.3.4",
            schemaVersion = "7",
        )

        assertEquals("7", uiResult.schemaVersion)
        assertEquals("damage_dynamic_int8.tflite", uiResult.modelVersion)
        assertEquals("2.3.4", uiResult.appVersion)
    }
}
