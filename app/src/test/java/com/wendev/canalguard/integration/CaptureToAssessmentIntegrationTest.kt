package com.wendev.canalguard.integration

import com.wendev.canalguard.assessment.AssessmentStatus
import com.wendev.canalguard.assessment.DetectionAssessment
import com.wendev.canalguard.assessment.MaintenanceAction
import com.wendev.canalguard.features.result.AssessmentResultMapper
import com.wendev.canalguard.features.result.DetectionCategory
import com.wendev.canalguard.inference.ArgbImage
import com.wendev.canalguard.inference.DetectorInference
import com.wendev.canalguard.inference.DetectorModelInterpreter
import com.wendev.canalguard.inference.DetectorTensorContract
import com.wendev.canalguard.inference.ImagePreprocessor
import com.wendev.canalguard.inference.InferenceModel
import com.wendev.canalguard.inference.ModelAssets
import com.wendev.canalguard.inference.ModelInterpreter
import com.wendev.canalguard.inference.ModelInterpreterLoader
import com.wendev.canalguard.inference.ModelLifecycle
import com.wendev.canalguard.inference.PixelChannelOrder
import com.wendev.canalguard.ui.components.DetectionMode
import com.wendev.canalguard.ui.components.SeverityLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM pipeline coverage: synthetic captured pixels (BGR) -> preprocessing/letterbox
 * -> fake single-threaded LiteRT detector via ModelLifecycle/DetectorInference ->
 * assessment. No Android or native runtime is involved.
 */
class CaptureToAssessmentIntegrationTest {

    private val anchors = DetectorTensorContract.ANCHORS

    private class FakeDetectorInterpreter(
        val model: InferenceModel,
        private val outputProvider: (InferenceModel, Int) -> FloatArray,
    ) : DetectorModelInterpreter {
        var closed = false
            private set
        var runCalls = 0
            private set
        var lastInput: FloatArray? = null
            private set
        var lastOutputSize = 0
            private set

        override fun runInference(input: FloatArray, output: FloatArray) {
            val callIndex = runCalls
            runCalls++
            lastInput = input
            lastOutputSize = output.size
            val produced = outputProvider(model, callIndex)
            require(produced.size == output.size) {
                "Fake output size ${produced.size} != ${output.size}"
            }
            produced.copyInto(output)
        }

        override fun close() {
            closed = true
        }
    }

    private class FakeLoader(
        private val outputProvider: (InferenceModel, Int) -> FloatArray,
    ) : ModelInterpreterLoader {
        val interpreters = mutableListOf<FakeDetectorInterpreter>()
        var loadCount = 0
            private set

        val lastInterpreter: FakeDetectorInterpreter
            get() = interpreters.last()

        override suspend fun load(model: InferenceModel): ModelInterpreter {
            loadCount++
            return FakeDetectorInterpreter(model, outputProvider).also { interpreters += it }
        }
    }

    /** Varied opaque ARGB pixels simulating a captured camera frame. */
    private fun syntheticCapturedFrame(width: Int, height: Int): ArgbImage {
        val pixels = IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            val red = (x * 255 / maxOf(1, width - 1)) and 0xFF
            val green = (y * 255 / maxOf(1, height - 1)) and 0xFF
            val blue = ((x + y) * 3) and 0xFF
            (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
        }
        return ArgbImage(width = width, height = height, pixels = pixels)
    }

    private fun outputFor(model: InferenceModel): FloatArray =
        FloatArray(DetectorTensorContract.outputElementCount(model))

    private fun FloatArray.setBox(
        anchor: Int,
        cx: Float,
        cy: Float,
        width: Float,
        height: Float,
    ) {
        this[anchor] = cx
        this[anchors + anchor] = cy
        this[2 * anchors + anchor] = width
        this[3 * anchors + anchor] = height
    }

    private fun FloatArray.setScores(anchor: Int, vararg scores: Float) {
        scores.forEachIndexed { index, score ->
            this[(4 + index) * anchors + anchor] = score
        }
    }

    @Test
    fun damageCapturePipeline_preprocessesInferAndAssessesCrack() = runBlocking {
        val source = syntheticCapturedFrame(width = 128, height = 72)
        val preprocessed = ImagePreprocessor.preprocess(
            source = source,
            channelOrder = PixelChannelOrder.Bgr,
        )

        assertEquals(640, preprocessed.width)
        assertEquals(640, preprocessed.height)
        assertEquals(5f, preprocessed.scale, 1e-6f)
        assertEquals(0, preprocessed.padX)
        assertEquals(140, preprocessed.padY)
        assertEquals(128, preprocessed.sourceWidth)
        assertEquals(72, preprocessed.sourceHeight)
        assertEquals(DetectorTensorContract.INPUT_ELEMENT_COUNT, preprocessed.input.size)
        assertEquals(1_228_800, preprocessed.input.size)

        val loader = FakeLoader { _, _ ->
            outputFor(InferenceModel.Damage).apply {
                setBox(0, cx = 320f, cy = 320f, width = 100f, height = 80f)
                setScores(0, 0.9f, 0.05f)
            }
        }
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        val detectorInference = DetectorInference(lifecycle)

        val detections = detectorInference.detect(InferenceModel.Damage, preprocessed)

        assertEquals(1, detections.size)
        val detection = detections.single()
        assertEquals(64f, detection.cx, 1e-3f)
        assertEquals(36f, detection.cy, 1e-3f)
        assertEquals(20f, detection.width, 1e-3f)
        assertEquals(16f, detection.height, 1e-3f)
        assertEquals(0.9f, detection.confidence, 1e-4f)
        assertEquals(0, detection.classId)

        val interpreter = loader.lastInterpreter
        assertEquals(1, interpreter.runCalls)
        assertSame(preprocessed.input, interpreter.lastInput)
        assertEquals(1, loader.loadCount)
        assertFalse(interpreter.closed)

        val result = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = detections,
            sourceWidth = 128,
            sourceHeight = 72,
        )

        val expectedRatio = 320.0 / (128.0 * 72.0)
        val coverage = result.coverage
        assertEquals(128, coverage.imageWidth)
        assertEquals(72, coverage.imageHeight)
        assertEquals(320, coverage.totalCoveragePixels)
        assertEquals(expectedRatio, coverage.totalCoverageRatio, 1e-9)
        val damageClass = coverage.perClass.getValue(0)
        assertEquals(0, damageClass.classId)
        assertEquals("damage_0", damageClass.className)
        assertEquals(320, damageClass.coveragePixels)
        assertEquals(expectedRatio, damageClass.coverageRatio, 1e-9)

        val assessment = result.assessment
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, assessment.status)
        assertEquals("minor", assessment.severity)
        assertNotNull(assessment.severityDetail)
        assertEquals(1, assessment.totalDetections)
        assertEquals(mapOf("crack" to 1), assessment.classCounts)
        assertEquals(
            listOf(MaintenanceAction.STRUCTURAL_INSPECTION),
            assessment.recommendedActions,
        )
        assertTrue(assessment.inspectionRecommended)
        assertEquals(
            "Inspect visible concrete cracks. Consult a qualified infrastructure maintenance professional.",
            assessment.recommendation,
        )
        assertEquals("Possible visible structural damage detected.", assessment.message)

        val uiResult = AssessmentResultMapper.toUiResult(
            result = result,
            model = InferenceModel.Damage,
            modelVersion = ModelAssets.assetPath(InferenceModel.Damage),
            appVersion = "1.0",
        )
        assertEquals("POSSIBLE_DAMAGE_DETECTED", uiResult.status)
        assertEquals(SeverityLevel.Minor, uiResult.severity)
        assertEquals(1, uiResult.detections)
        assertEquals(expectedRatio.toFloat(), uiResult.coverage!!, 1e-6f)
        assertEquals("STRUCTURAL_INSPECTION", uiResult.action)
        assertEquals(listOf(DetectionCategory.Damage), uiResult.categories)
        assertEquals(DetectionMode.Damage, uiResult.mode)
    }

    @Test
    fun wastePortraitCapturePipeline_preprocessesInferAndAssessesFloatingDebris() = runBlocking {
        val source = syntheticCapturedFrame(width = 72, height = 128)
        val preprocessed = ImagePreprocessor.preprocess(
            source = source,
            channelOrder = PixelChannelOrder.Bgr,
        )

        assertEquals(640, preprocessed.width)
        assertEquals(640, preprocessed.height)
        assertEquals(5f, preprocessed.scale, 1e-6f)
        assertEquals(140, preprocessed.padX)
        assertEquals(0, preprocessed.padY)
        assertEquals(72, preprocessed.sourceWidth)
        assertEquals(128, preprocessed.sourceHeight)
        assertEquals(1_228_800, preprocessed.input.size)

        val loader = FakeLoader { _, _ ->
            outputFor(InferenceModel.Waste).apply {
                setBox(3, cx = 320f, cy = 320f, width = 100f, height = 80f)
                setScores(3, 0.92f)
            }
        }
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        val detectorInference = DetectorInference(lifecycle)

        val detections = detectorInference.detect(InferenceModel.Waste, preprocessed)

        assertEquals(1, detections.size)
        val detection = detections.single()
        assertEquals(36f, detection.cx, 1e-3f)
        assertEquals(64f, detection.cy, 1e-3f)
        assertEquals(20f, detection.width, 1e-3f)
        assertEquals(16f, detection.height, 1e-3f)
        assertEquals(0.92f, detection.confidence, 1e-4f)
        assertEquals(0, detection.classId)

        val interpreter = loader.lastInterpreter
        assertEquals(1, interpreter.runCalls)
        assertSame(preprocessed.input, interpreter.lastInput)
        assertEquals(1, loader.loadCount)

        val result = DetectionAssessment.assess(
            model = InferenceModel.Waste,
            detections = detections,
            sourceWidth = 72,
            sourceHeight = 128,
        )

        val expectedRatio = 320.0 / (72.0 * 128.0)
        val coverage = result.coverage
        assertEquals(320, coverage.totalCoveragePixels)
        assertEquals(expectedRatio, coverage.totalCoverageRatio, 1e-9)
        val wasteClass = coverage.perClass.getValue(0)
        assertEquals(0, wasteClass.classId)
        assertEquals("floater", wasteClass.className)
        assertEquals(320, wasteClass.coveragePixels)
        assertEquals(expectedRatio, wasteClass.coverageRatio, 1e-9)

        val assessment = result.assessment
        assertEquals(AssessmentStatus.POSSIBLE_WASTE_DETECTED, assessment.status)
        assertEquals("minor", assessment.severity)
        assertNotNull(assessment.severityDetail)
        assertEquals(1, assessment.totalDetections)
        assertEquals(mapOf("floating_debris" to 1), assessment.classCounts)
        assertEquals(
            listOf(MaintenanceAction.CLEANING_ASSESSMENT),
            assessment.recommendedActions,
        )
        assertEquals(
            "Inspect and assess floating debris accumulation.",
            assessment.recommendation,
        )
        assertEquals("Possible waste or vegetation detected.", assessment.message)
        assertTrue(assessment.cleaningAssessmentRecommended)
        assertFalse(assessment.inspectionRecommended)

        val uiResult = AssessmentResultMapper.toUiResult(
            result = result,
            model = InferenceModel.Waste,
            modelVersion = ModelAssets.assetPath(InferenceModel.Waste),
            appVersion = "1.0",
        )
        assertEquals("POSSIBLE_WASTE_DETECTED", uiResult.status)
        assertEquals(SeverityLevel.Minor, uiResult.severity)
        assertEquals(1, uiResult.detections)
        assertEquals(expectedRatio.toFloat(), uiResult.coverage!!, 1e-6f)
        assertEquals("CLEANING_ASSESSMENT", uiResult.action)
        assertEquals(listOf(DetectionCategory.Waste), uiResult.categories)
        assertEquals(DetectionMode.Waste, uiResult.mode)
    }

    @Test
    fun noDetectionPipeline_preprocessesInferAndAssessesRoutineMonitoring() = runBlocking {
        val source = syntheticCapturedFrame(width = 128, height = 72)
        val preprocessed = ImagePreprocessor.preprocess(
            source = source,
            channelOrder = PixelChannelOrder.Bgr,
        )

        val loader = FakeLoader { model, _ -> outputFor(model) }
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)
        val detectorInference = DetectorInference(lifecycle)

        val detections = detectorInference.detect(InferenceModel.Damage, preprocessed)

        assertTrue(detections.isEmpty())
        assertEquals(1, loader.lastInterpreter.runCalls)
        assertSame(preprocessed.input, loader.lastInterpreter.lastInput)

        val result = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = detections,
            sourceWidth = 128,
            sourceHeight = 72,
        )

        assertEquals(0, result.coverage.totalCoveragePixels)
        assertEquals(0.0, result.coverage.totalCoverageRatio, 1e-9)
        assertTrue(result.coverage.perClass.isEmpty())

        val assessment = result.assessment
        assertEquals(AssessmentStatus.NO_DAMAGE_DETECTED, assessment.status)
        assertEquals(0, assessment.totalDetections)
        assertNull(assessment.severity)
        assertNull(assessment.severityDetail)
        assertEquals(
            listOf(MaintenanceAction.ROUTINE_MONITORING),
            assessment.recommendedActions,
        )
        assertFalse(assessment.inspectionRecommended)
        assertEquals(
            "No recognized target defects were detected above the confidence threshold.",
            assessment.message,
        )
    }

    @Test
    fun damageClass1Anchor_pipelineAssessesSpallingAndRepairInspection() = runBlocking {
        val source = syntheticCapturedFrame(width = 128, height = 72)
        val preprocessed = ImagePreprocessor.preprocess(
            source = source,
            channelOrder = PixelChannelOrder.Bgr,
        )

        val loader = FakeLoader { _, _ ->
            outputFor(InferenceModel.Damage).apply {
                setBox(0, cx = 320f, cy = 320f, width = 100f, height = 80f)
                setScores(0, 0.05f, 0.85f)
            }
        }
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)

        val detections = DetectorInference(lifecycle).detect(InferenceModel.Damage, preprocessed)

        assertEquals(1, detections.size)
        val detection = detections.single()
        assertEquals(1, detection.classId)
        assertEquals(0.85f, detection.confidence, 1e-4f)
        assertEquals(1, loader.lastInterpreter.runCalls)

        val result = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = detections,
            sourceWidth = 128,
            sourceHeight = 72,
        )

        assertEquals("damage_1", result.coverage.perClass.getValue(1).className)
        assertEquals(320, result.coverage.totalCoveragePixels)

        val assessment = result.assessment
        assertEquals(AssessmentStatus.POSSIBLE_DAMAGE_DETECTED, assessment.status)
        assertEquals(mapOf("spalling" to 1), assessment.classCounts)
        assertEquals(
            listOf(MaintenanceAction.REPAIR_INSPECTION),
            assessment.recommendedActions,
        )
        assertEquals(
            "Inspect possible concrete spalling. Consult a qualified infrastructure maintenance professional.",
            assessment.recommendation,
        )
        assertTrue(assessment.inspectionRecommended)
        assertEquals("minor", assessment.severity)
    }

    @Test
    fun overlappingSameClassAnchors_areSuppressedByNmsBeforeAssessment() = runBlocking {
        val source = syntheticCapturedFrame(width = 128, height = 72)
        val preprocessed = ImagePreprocessor.preprocess(
            source = source,
            channelOrder = PixelChannelOrder.Bgr,
        )

        val loader = FakeLoader { _, _ ->
            outputFor(InferenceModel.Damage).apply {
                setBox(0, cx = 320f, cy = 320f, width = 100f, height = 80f)
                setScores(0, 0.9f, 0.05f)
                setBox(1, cx = 322f, cy = 320f, width = 100f, height = 80f)
                setScores(1, 0.8f, 0.05f)
            }
        }
        val lifecycle = ModelLifecycle(loader, Dispatchers.Unconfined)

        val detections = DetectorInference(lifecycle).detect(InferenceModel.Damage, preprocessed)

        assertEquals(1, detections.size)
        assertEquals(0.9f, detections.single().confidence, 1e-4f)
        assertEquals(1, loader.lastInterpreter.runCalls)

        val result = DetectionAssessment.assess(
            model = InferenceModel.Damage,
            detections = detections,
            sourceWidth = 128,
            sourceHeight = 72,
        )

        assertEquals(1, result.assessment.totalDetections)
        assertEquals(mapOf("crack" to 1), result.assessment.classCounts)
        assertEquals(320, result.coverage.totalCoveragePixels)
        assertEquals(320.0 / (128.0 * 72.0), result.coverage.totalCoverageRatio, 1e-9)
    }
}
